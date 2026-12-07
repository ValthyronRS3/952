package com.rs.cache.modern;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.zip.CRC32;
import java.util.zip.GZIPOutputStream;

/**
 * Patches dbtable 328/329 league relic point thresholds in cache index 2 group 41
 * so the Relic Unlocks tooltip matches Native950Leagues.TIER_POINTS test values.
 * Usage: java ... PatchLeagueThresholds &lt;cache-root&gt;
 */
public class PatchLeagueThresholds {
  static final int[] ROWS = {19890, 19891, 19892, 19893, 19894, 19895, 19896};
  static final int[] OLD = {10, 750, 1750, 3500, 6000, 12000, 20000};
  static final int[] NEXT = {10, 500, 1000, 1500, 2000, 2500, 3000};

  public static void main(String[] a) throws Exception {
    Path root = Paths.get(a[0]);
    FlatCacheRepository repo = new FlatCacheRepository(root);
    byte[] data = repo.readDecodedContainer(2, 41);
    Map<Integer, byte[]> files = repo.readGroup(2, 41);
    int changed = 0;
    for (int i = 0; i < ROWS.length; i++) {
      if (OLD[i] == NEXT[i]) { System.out.println("row "+ROWS[i]+": unchanged"); continue; }
      byte[] file = files.get(ROWS[i]);
      int at = indexOf(data, file);
      if (at < 0) throw new IllegalStateException("Cannot locate row "+ROWS[i]+" in payload");
      int hits = replaceIntInRange(data, at, file.length, OLD[i], NEXT[i]);
      if (hits != 1) throw new IllegalStateException("row "+ROWS[i]+" hits="+hits);
      // keep map in sync for verify
      replaceIntInRange(file, 0, file.length, OLD[i], NEXT[i]);
      changed++;
      System.out.println("row "+ROWS[i]+": "+OLD[i]+" -> "+NEXT[i]+" at "+at);
    }
    byte[] league = files.get(19883);
    if (league != null) {
      int at = indexOf(data, league);
      if (at >= 0) {
        int hits = replaceIntInRange(data, at, league.length, 20000, 3000);
        if (hits == 1) { changed++; System.out.println("row 19883: 20000 -> 3000 at "+at); }
        else System.out.println("row 19883 hits for 20000="+hits);
      }
    }
    byte[] container = gzipContainer(data);
    int crc = crc(container, container.length);
    Path target = root.resolve("2").resolve("41.dat");
    Path backup = root.resolve("2").resolve("41.dat.bak-thresholds");
    if (!Files.exists(backup)) Files.copy(target, backup);
    byte[] previous = Files.readAllBytes(target);
    int prevLen = FlatCacheRepository.containerLength(previous);
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    out.write(container);
    if (previous.length == prevLen + 2) { out.write(previous[prevLen]); out.write(previous[prevLen + 1]); }
    Files.write(target, out.toByteArray());
    patchIndexCrc(root, 2, 41, crc);
    System.out.println("Wrote "+target+" changed="+changed);

    FlatCacheRepository check = new FlatCacheRepository(root);
    Map<Integer, byte[]> again = check.readGroup(2, 41);
    for (int i = 0; i < ROWS.length; i++) {
      byte[] b = again.get(ROWS[i]);
      boolean ok = containsInt(b, NEXT[i]);
      System.out.println("verify "+ROWS[i]+" has "+NEXT[i]+": "+ok);
    }
  }

  static boolean containsInt(byte[] b, int v) {
    for (int i = 0; i + 4 <= b.length; i++) if (ByteBuffer.wrap(b).getInt(i) == v) return true;
    return false;
  }
  static int indexOf(byte[] hay, byte[] needle) {
    outer: for (int i = 0; i + needle.length <= hay.length; i++) {
      for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer;
      return i;
    }
    return -1;
  }
  static int replaceIntInRange(byte[] data, int offset, int length, int from, int to) {
    byte[] needle = ByteBuffer.allocate(4).putInt(from).array();
    byte[] nextVal = ByteBuffer.allocate(4).putInt(to).array();
    int hits = 0, end = offset + length;
    for (int i = offset; i + 4 <= end; i++) {
      if (data[i]==needle[0]&&data[i+1]==needle[1]&&data[i+2]==needle[2]&&data[i+3]==needle[3]) {
        System.arraycopy(nextVal, 0, data, i, 4); hits++;
      }
    }
    return hits;
  }
  static byte[] gzipContainer(byte[] payload) throws Exception {
    ByteArrayOutputStream gz = new ByteArrayOutputStream();
    try (GZIPOutputStream stream = new GZIPOutputStream(gz)) { stream.write(payload); }
    byte[] compressed = gz.toByteArray();
    ByteBuffer buf = ByteBuffer.allocate(9 + compressed.length);
    buf.put((byte) 2); buf.putInt(compressed.length); buf.putInt(payload.length); buf.put(compressed);
    return buf.array();
  }
  static int crc(byte[] data, int length) { CRC32 c = new CRC32(); c.update(data, 0, length); return (int) c.getValue(); }
  static void patchIndexCrc(Path root, int indexId, int groupId, int newCrc) throws Exception {
    Path refPath = root.resolve("255").resolve(indexId + ".dat");
    Path refBackup = root.resolve("255").resolve(indexId + ".dat.bak-thresholds");
    if (!Files.exists(refBackup)) Files.copy(refPath, refBackup);
    byte[] raw = Files.readAllBytes(refPath);
    int end = FlatCacheRepository.containerLength(raw);
    byte[] decoded = FlatCacheRepository.decodeContainer(raw);
    ByteBuffer buffer = ByteBuffer.wrap(decoded.clone());
    int format = buffer.get() & 255;
    if (format >= 6) buffer.getInt();
    int flags = buffer.get() & 255;
    int count = readCount(buffer, format);
    int[] groupIds = new int[count];
    int gid = 0;
    for (int i = 0; i < count; i++) { gid += readCount(buffer, format); groupIds[i] = gid; }
    if ((flags & 1) != 0) buffer.position(buffer.position() + 4 * count);
    int crcStart = buffer.position();
    int slot = -1;
    for (int i = 0; i < count; i++) if (groupIds[i] == groupId) slot = i;
    if (slot < 0) throw new IllegalStateException("group missing");
    buffer.putInt(crcStart + 4 * slot, newCrc);
    byte[] newContainer = gzipContainer(buffer.array());
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    out.write(newContainer);
    if (raw.length == end + 2) { out.write(raw[end]); out.write(raw[end + 1]); }
    Files.write(refPath, out.toByteArray());
    System.out.println("Updated reference CRC");
  }
  static int readCount(ByteBuffer buffer, int format) {
    return format >= 7 && buffer.get(buffer.position()) < 0 ? buffer.getInt() & 0x7fffffff : buffer.getShort() & 65535;
  }
}