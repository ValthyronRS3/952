package com.rs.tools;

import com.opennxt.filesystem.Archive;
import com.opennxt.filesystem.Container;
import com.opennxt.filesystem.ReferenceTable;
import com.opennxt.filesystem.flat.FlatFilesystem;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;

/**
 * Copies whole indexes from the local flat cache into the client's own cache databases, so the
 * client does not have to fetch them one group at a time from the local server before login.
 *
 * Two row formats, both read back from rows the 952 client wrote itself:
 *   plain  - re-packed "ZLB" blob, CRC column = group CRC + 1 (same as PrepareClientCache).
 *   raw    - the JS5 container exactly as it is in the flat cache, CRC column = group CRC + 2.
 *            The client keeps models (47) and textures (8) this way and discards plain rows there.
 *   pixels - index 54 only (mipped PNG textures). The client's texture loader reads this index as
 *            decoded pixels: u8 mipCount, u32 size, u32 size, then RGBA8 per level (size>>level
 *            squared), six faces in a row for a cube map. PNG bytes stored here are read as that
 *            header and crash the client on world entry, so "54:pixels" decodes them first.
 * Pass an index as "47:raw" to use the raw format. Groups the client already holds with a matching version and CRC are skipped,
 * so a run that is stopped part-way resumes. The client must be closed while this runs.
 *
 * Prints "PROGRESS index doneInIndex totalInIndex doneOverall totalOverall" for the launcher window.
 */
public final class Seed952ClientCache {
    private Seed952ClientCache() { }

    private static final class Job {
        final int index, group, version, crc, files;
        final boolean raw, pixels;
        Job(int index, int group, int version, int crc, int files, boolean raw, boolean pixels) {
            this.index = index; this.group = group; this.version = version; this.crc = crc; this.files = files; this.raw = raw; this.pixels = pixels;
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 3) throw new IllegalArgumentException("Usage: Seed952ClientCache <flat-cache> <client RuneScape folder> <index,index,...>");
        Path source = Paths.get(args[0]).toRealPath();
        Path destination = Paths.get(args[1]).toRealPath();
        List<Integer> indexes = new ArrayList<Integer>();
        java.util.Set<Integer> rawIndexes = new java.util.HashSet<Integer>();
        java.util.Set<Integer> pixelIndexes = new java.util.HashSet<Integer>();
        for (String part : args[2].split(",")) {
            String spec = part.trim();
            if (spec.isEmpty()) continue;
            boolean raw = spec.endsWith(":raw");
            boolean pixels = spec.endsWith(":pixels");
            int index = Integer.parseInt(spec.contains(":") ? spec.substring(0, spec.indexOf(':')) : spec);
            indexes.add(index);
            if (raw) rawIndexes.add(index);
            if (pixels) pixelIndexes.add(index);
        }

        Map<Integer, List<Job>> pending = new HashMap<Integer, List<Job>>();
        long overallTotal = 0;
        try (FlatFilesystem filesystem = new FlatFilesystem(source)) {
            for (int index : indexes) {
                Path database = destination.resolve("js5-" + index + ".jcache");
                if (!Files.isRegularFile(database)) throw new IllegalStateException("Missing client cache database: " + database);
                byte[] rawReference = Files.readAllBytes(source.resolve("255").resolve(index + ".dat"));
                ReferenceTable table = new ReferenceTable(filesystem, index);
                table.decode(ByteBuffer.wrap(Container.Companion.decode(ByteBuffer.wrap(rawReference)).getData()));
                Map<Integer, long[]> existing = new HashMap<Integer, long[]>();
                try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database);
                     Statement statement = connection.createStatement();
                     ResultSet rows = statement.executeQuery("SELECT KEY,VERSION,CRC FROM cache")) {
                    while (rows.next()) existing.put(rows.getInt(1), new long[] { rows.getInt(2), rows.getInt(3) });
                } catch (java.sql.SQLException damaged) {
                    // A client that was killed mid-write leaves an unreadable database; start that index again.
                    if (System.getProperty("planOnly") != null) throw damaged;
                    System.out.println("REBUILD " + index + " " + damaged.getMessage());
                    existing.clear();
                    for (String suffix : new String[] { "", "-journal", "-wal", "-shm" })
                        Files.deleteIfExists(destination.resolve("js5-" + index + ".jcache" + suffix));
                    try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database);
                         Statement statement = connection.createStatement()) {
                        statement.execute("CREATE TABLE cache(KEY INTEGER PRIMARY KEY, DATA BLOB, VERSION INTEGER, CRC INTEGER)");
                        statement.execute("CREATE TABLE cache_index(KEY INTEGER PRIMARY KEY, DATA BLOB, VERSION INTEGER, CRC INTEGER)");
                    }
                }
                if (System.getProperty("planOnly") != null) {
                    // Reports how the client itself stored rows in this index (CRC column offset per count).
                    Map<Long, Integer> deltas = new java.util.TreeMap<Long, Integer>();
                    for (Map.Entry<Integer, Archive> entry : table.getArchives$OpenNXT().entrySet()) {
                        long[] have = existing.get(entry.getKey());
                        if (have != null) deltas.merge(have[1] - entry.getValue().getCrc(), 1, Integer::sum);
                    }
                    System.out.println("FORMAT " + index + " groups=" + table.getArchives$OpenNXT().size() + " rows=" + existing.size() + " crcDelta=" + deltas);
                    continue;
                }
                List<Job> jobs = new ArrayList<Job>();
                for (Map.Entry<Integer, Archive> entry : table.getArchives$OpenNXT().entrySet()) {
                    Archive archive = entry.getValue();
                    long[] have = existing.get(entry.getKey());
                    boolean raw = rawIndexes.contains(index);
                    if (have != null && have[0] == archive.getVersion() && have[1] == archive.getCrc() + (raw ? 2 : 1)) continue;
                    jobs.add(new Job(index, entry.getKey(), archive.getVersion(), archive.getCrc(), archive.getFiles$OpenNXT().size(), raw, pixelIndexes.contains(index)));
                }
                pending.put(index, jobs);
                overallTotal += jobs.size();
                System.out.println("PLAN " + index + " groups=" + table.getArchives$OpenNXT().size() + " missing=" + jobs.size());
            }
        }
        if (System.getProperty("planOnly") != null) return;
        System.out.println("PROGRESS 0 0 0 0 " + overallTotal);

        int threads = Math.max(2, Math.min(8, Runtime.getRuntime().availableProcessors() - 2));
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        long overallDone = 0;
        long lastPrint = 0;
        try {
            for (int index : indexes) {
                List<Job> jobs = pending.get(index);
                if (jobs.isEmpty()) continue;
                final Path folder = source.resolve(Integer.toString(index));
                try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + destination.resolve("js5-" + index + ".jcache"))) {
                    try (Statement statement = connection.createStatement()) {
                        statement.execute("PRAGMA busy_timeout=2000");
                        statement.execute("PRAGMA synchronous=NORMAL");
                    }
                    connection.setAutoCommit(false);
                    try (PreparedStatement insert = connection.prepareStatement(
                            "INSERT INTO cache(KEY,DATA,VERSION,CRC) VALUES(?,?,?,?) "
                            + "ON CONFLICT(KEY) DO UPDATE SET DATA=excluded.DATA,VERSION=excluded.VERSION,CRC=excluded.CRC")) {
                        final int window = 512;
                        int done = 0;
                        for (int start = 0; start < jobs.size(); start += window) {
                            List<Job> slice = jobs.subList(start, Math.min(jobs.size(), start + window));
                            List<Future<byte[]>> results = new ArrayList<Future<byte[]>>(slice.size());
                            for (final Job job : slice) results.add(pool.submit(() -> encode(folder, job)));
                            for (int i = 0; i < slice.size(); i++) {
                                Job job = slice.get(i);
                                insert.setInt(1, job.group);
                                insert.setBytes(2, results.get(i).get());
                                insert.setInt(3, job.version);
                                insert.setInt(4, job.crc + (job.raw ? 2 : 1));
                                insert.addBatch();
                            }
                            insert.executeBatch();
                            // Committed per window so a stopped run keeps everything written so far.
                            connection.commit();
                            done += slice.size();
                            overallDone += slice.size();
                            long now = System.currentTimeMillis();
                            if (now - lastPrint >= 200 || done == jobs.size()) {
                                lastPrint = now;
                                System.out.println("PROGRESS " + index + " " + done + " " + jobs.size() + " " + overallDone + " " + overallTotal);
                            }
                        }
                    }
                }
            }
        } finally {
            pool.shutdownNow();
        }
        System.out.println("DONE " + overallDone);
    }

    private static byte[] encode(Path folder, Job job) throws Exception {
        Path file = folder.resolve(job.group + ".dat");
        byte[] raw = readWithRetry(file);
        int end = containerEnd(raw, file);
        CRC32 crc = new CRC32();
        crc.update(raw, 0, end);
        if ((int) crc.getValue() != job.crc) throw new IllegalStateException("CRC mismatch in flat cache group " + file);
        if (job.raw) return raw;
        byte[] decoded = Container.Companion.decode(ByteBuffer.wrap(raw)).getData();
        if (job.pixels) return nativeBlob(texturePixels(decoded, file));
        return nativeBlob(nativeGroupPayload(decoded, job.files));
    }

    /** Mipped PNG texture file -> the decoded form the client's loader reads (see the class comment). */
    static byte[] texturePixels(byte[] file, Path source) throws Exception {
        int faces = file[0] & 0xff;
        if (faces != 1 && faces != 6) throw new IllegalStateException("Unknown texture layout " + faces + " in " + source);
        ByteBuffer in = ByteBuffer.wrap(file);
        in.position(1);
        ByteArrayOutputStream out = null;
        int size = 0, mips = 0;
        for (int face = 0; face < faces; face++) {
            int count = in.get() & 0xff;
            if (face == 0) mips = count;
            else if (count != mips) throw new IllegalStateException("Cube faces differ in " + source);
            for (int level = 0; level < count; level++) {
                byte[] png = new byte[in.getInt()];
                in.get(png);
                java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(png));
                if (image == null) throw new IllegalStateException("Unreadable texture level in " + source);
                if (out == null) {
                    size = image.getWidth();
                    if (image.getHeight() != size) throw new IllegalStateException("Texture is not square in " + source);
                    out = new ByteArrayOutputStream(9 + size * size * 6);
                    out.write(mips);
                    out.write(ByteBuffer.allocate(8).putInt(size).putInt(size).array());
                }
                int side = size >> level;
                if (side < 1) throw new IllegalStateException("Too many texture levels in " + source);
                if (image.getWidth() != side || image.getHeight() != side) {
                    java.awt.image.BufferedImage scaled = new java.awt.image.BufferedImage(side, side, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                    java.awt.Graphics2D g = scaled.createGraphics();
                    g.setComposite(java.awt.AlphaComposite.Src);
                    g.drawImage(image, 0, 0, side, side, null);
                    g.dispose();
                    image = scaled;
                }
                int[] argb = image.getRGB(0, 0, side, side, null, 0, side);
                byte[] rgba = new byte[argb.length * 4];
                for (int i = 0, o = 0; i < argb.length; i++) {
                    int p = argb[i];
                    rgba[o++] = (byte) (p >> 16); rgba[o++] = (byte) (p >> 8); rgba[o++] = (byte) p; rgba[o++] = (byte) (p >>> 24);
                }
                out.write(rgba);
            }
        }
        if (in.hasRemaining() || out == null) throw new IllegalStateException("Unexpected texture length in " + source);
        return out.toByteArray();
    }

    /** Windows can refuse a read with "Insufficient system resources" when memory is tight; it passes. */
    private static byte[] readWithRetry(Path file) throws Exception {
        java.io.IOException last = null;
        for (int attempt = 0; attempt < 8; attempt++) {
            try {
                return Files.readAllBytes(file);
            } catch (java.nio.file.NoSuchFileException missing) {
                throw missing;
            } catch (java.io.IOException failure) {
                last = failure;
                Thread.sleep(250L * (attempt + 1));
            }
        }
        throw last;
    }

    private static int containerEnd(byte[] raw, Path file) {
        if (raw.length < 5 || raw[0] < 0 || raw[0] > 3) throw new IllegalStateException("Invalid JS5 container: " + file);
        int size = ByteBuffer.wrap(raw, 1, 4).getInt();
        int header = raw[0] == 0 ? 5 : 9;
        long end = (long) header + size;
        if (size < 0 || raw.length < header || (raw.length != end && raw.length != end + 2))
            throw new IllegalStateException("Invalid JS5 container length: " + file);
        return (int) end;
    }

    private static byte[] nativeBlob(byte[] decoded) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream(decoded.length / 2 + 16);
        output.write(new byte[] { 0x5a, 0x4c, 0x42, 0x01 });
        output.write(ByteBuffer.allocate(4).putInt(decoded.length).array());
        Deflater deflater = new Deflater(Deflater.BEST_SPEED);
        try (DeflaterOutputStream stream = new DeflaterOutputStream(output, deflater)) {
            stream.write(decoded);
        } finally {
            deflater.end();
        }
        return output.toByteArray();
    }

    /** Multi-file groups are stored by the client with an offset table instead of the JS5 chunk trailer. */
    private static byte[] nativeGroupPayload(byte[] decoded, int fileCount) {
        if (fileCount <= 1) return decoded;
        if (decoded.length == 0) throw new IllegalStateException("Empty multi-file group");
        int chunks = decoded[decoded.length - 1] & 0xff;
        long tableBytes = (long) chunks * fileCount * 4;
        if (chunks <= 0 || tableBytes >= decoded.length) throw new IllegalStateException("Invalid multi-file chunk directory");
        int tableStart = decoded.length - 1 - (int) tableBytes;
        ByteBuffer input = ByteBuffer.wrap(decoded);
        input.position(tableStart);
        int[] sizes = new int[fileCount];
        int[] chunkSizes = new int[chunks * fileCount];
        for (int chunk = 0; chunk < chunks; chunk++) {
            int chunkSize = 0;
            for (int file = 0; file < fileCount; file++) {
                chunkSize = Math.addExact(chunkSize, input.getInt());
                if (chunkSize < 0) throw new IllegalStateException("Invalid multi-file chunk size");
                chunkSizes[chunk * fileCount + file] = chunkSize;
                sizes[file] = Math.addExact(sizes[file], chunkSize);
            }
        }
        long covered = 0;
        for (int size : sizes) covered += size;
        if (covered != tableStart) throw new IllegalStateException("Multi-file chunk lengths do not cover the group");
        int header = Math.addExact(5, Math.multiplyExact(4, fileCount));
        ByteBuffer output = ByteBuffer.allocate(Math.addExact(header, tableStart));
        output.put((byte) 1);
        int[] offsets = new int[fileCount];
        int offset = header;
        for (int file = 0; file < fileCount; file++) {
            offsets[file] = offset;
            output.putInt(offset);
            offset += sizes[file];
        }
        output.putInt(offset);
        int sourceOffset = 0;
        for (int chunk = 0; chunk < chunks; chunk++) {
            for (int file = 0; file < fileCount; file++) {
                int size = chunkSizes[chunk * fileCount + file];
                System.arraycopy(decoded, sourceOffset, output.array(), offsets[file], size);
                sourceOffset += size;
                offsets[file] += size;
            }
        }
        return output.array();
    }
}
