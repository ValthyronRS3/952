import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.zip.CRC32;

/**
 * Helper for Import-Cache952.ps1. Run with the bundled JDK 25 in source-file mode:
 *
 *   java -cp OpenNXT\runtime\lib\* tools\Cache952Import.java <command> ...
 *
 * Commands
 *   check-cache   <cacheDir> <manifestOut>
 *       Checks the OpenRS2 flat-cache layout and writes a manifest: SHA-256 of every
 *       reference table plus the group-file count of every index folder.
 *   download-clients <clientsRoot> <configUrl> <expectedVersion> <binaryType>...
 *       Downloads the current live clients from Jagex into
 *       <clientsRoot>\<version>\<typeName>\original, but only when the live server_version
 *       equals expectedVersion. Nothing is written when the version differs.
 *   rsa-patch     <rsa.toml> <inExe> <outExe>
 *       Replaces the Jagex js5 (4096-bit) and login (1024-bit) moduli with the local ones,
 *       exactly like OpenNXT ClientPatcher / tools\patch_rsa_950.py.
 *   rsa-selftest  <rsa.toml> <originalExe> <knownPatchedExe>
 *       Patches originalExe in memory and requires the result to equal knownPatchedExe byte for byte.
 *
 * Exit code 0 = success, 2 = check failed, 1 = error.
 */
public class Cache952Import {

    public static void main(String[] args) throws Exception {
        if (args.length == 0) usage();
        try {
            switch (args[0]) {
                case "check-cache": need(args, 3); System.exit(checkCache(Paths.get(args[1]), Paths.get(args[2]))); break;
                case "download-clients": need(args, 5); System.exit(downloadClients(args)); break;
                case "rsa-patch": need(args, 4); System.exit(rsaPatch(Paths.get(args[1]), Paths.get(args[2]), Paths.get(args[3]))); break;
                case "rsa-selftest": need(args, 4); System.exit(rsaSelfTest(Paths.get(args[1]), Paths.get(args[2]), Paths.get(args[3]))); break;
                default: usage();
            }
        } catch (Exception e) {
            System.out.println("ERROR: " + e);
            System.exit(1);
        }
    }

    private static void need(String[] args, int n) { if (args.length < n) usage(); }

    private static void usage() {
        System.out.println("usage: check-cache | download-clients | rsa-patch | rsa-selftest (see source header)");
        System.exit(1);
    }

    // ------------------------------------------------------------------ cache layout

    static int checkCache(Path cache, Path manifestOut) throws Exception {
        int problems = 0;
        Path tables = cache.resolve("255");
        if (Files.isDirectory(cache.resolve("cache"))) {
            System.out.println("FAIL nested folder " + cache.resolve("cache") + " exists; move its contents up one level");
            problems++;
        }
        if (!Files.isDirectory(tables)) {
            System.out.println("FAIL no reference-table folder " + tables);
            return 2;
        }
        TreeMap<Integer, Path> refs = new TreeMap<>();
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(tables, "*.dat")) {
            for (Path p : ds) {
                String n = p.getFileName().toString().replace(".dat", "");
                if (n.matches("\\d+")) refs.put(Integer.parseInt(n), p);
            }
        }
        if (!refs.containsKey(12)) { System.out.println("FAIL reference table 255\\12.dat missing"); problems++; }

        StringBuilder json = new StringBuilder();
        json.append("{\n  \"cache\": ").append(q(cache.toAbsolutePath().toString())).append(",\n");
        json.append("  \"referenceTableCount\": ").append(refs.size()).append(",\n  \"indexes\": {\n");
        long totalFiles = 0, totalBytes = 0;
        int i = 0;
        for (Map.Entry<Integer, Path> e : refs.entrySet()) {
            int index = e.getKey();
            byte[] table = Files.readAllBytes(e.getValue());
            if (table.length < 5) { System.out.println("FAIL reference table " + index + " is truncated (" + table.length + " bytes)"); problems++; }
            Path folder = cache.resolve(Integer.toString(index));
            long files = 0, bytes = 0;
            if (Files.isDirectory(folder)) {
                try (DirectoryStream<Path> ds = Files.newDirectoryStream(folder, "*.dat")) {
                    for (Path p : ds) { files++; bytes += Files.size(p); }
                }
            } else {
                System.out.println("FAIL index " + index + " has a reference table but no folder " + folder);
                problems++;
            }
            totalFiles += files; totalBytes += bytes;
            json.append("    ").append(q(Integer.toString(index))).append(": {\"tableSha256\": ").append(q(sha256(table)))
                .append(", \"tableBytes\": ").append(table.length)
                .append(", \"groupFiles\": ").append(files).append(", \"groupBytes\": ").append(bytes).append("}")
                .append(++i < refs.size() ? ",\n" : "\n");
        }
        json.append("  },\n  \"totalGroupFiles\": ").append(totalFiles).append(",\n  \"totalGroupBytes\": ").append(totalBytes);
        String ref12 = refs.containsKey(12) ? sha256(Files.readAllBytes(refs.get(12))) : "";
        json.append(",\n  \"referenceSha256\": ").append(q(ref12.toUpperCase())).append("\n}\n");
        Files.createDirectories(manifestOut.toAbsolutePath().getParent());
        Files.write(manifestOut, json.toString().getBytes(StandardCharsets.UTF_8));

        System.out.println("reference tables: " + refs.size() + " " + refs.keySet());
        System.out.println("group files: " + totalFiles + " (" + (totalBytes / (1024L * 1024L)) + " MB)");
        System.out.println("REFERENCE_SHA256=" + ref12.toUpperCase());
        System.out.println(problems == 0 ? "PASS cache layout" : "FAIL cache layout (" + problems + " problem(s))");
        return problems == 0 ? 0 : 2;
    }

    // ------------------------------------------------------------------ client download

    static final Map<Integer, String> TYPE_NAMES = new LinkedHashMap<>();
    static {
        TYPE_NAMES.put(0, "winxp"); TYPE_NAMES.put(1, "win32"); TYPE_NAMES.put(2, "win64");
        TYPE_NAMES.put(3, "macosx"); TYPE_NAMES.put(4, "linux"); TYPE_NAMES.put(5, "win32c");
        TYPE_NAMES.put(6, "win64c"); TYPE_NAMES.put(7, "mobile"); TYPE_NAMES.put(9, "bt9");
        TYPE_NAMES.put(10, "bt10");
    }

    static int downloadClients(String[] args) throws Exception {
        Path root = Paths.get(args[1]);
        String base = args[2];
        int expected = Integer.parseInt(args[3]);
        List<Integer> types = new ArrayList<>();
        for (int i = 4; i < args.length; i++) types.add(Integer.parseInt(args[i]));

        // Fetch every config first, so a version mismatch writes nothing at all.
        Map<Integer, Map<String, String>> configs = new LinkedHashMap<>();
        Map<Integer, String> rawConfigs = new LinkedHashMap<>();
        for (int type : types) {
            String url = base + (base.contains("?") ? "&" : "?") + "binaryType=" + type;
            System.out.println("config " + url);
            String text = new String(get(url), StandardCharsets.ISO_8859_1);
            Map<String, String> cfg = parseConfig(text);
            String v = cfg.get("server_version");
            if (v == null) { System.out.println("FAIL no server_version in config for binaryType " + type); return 2; }
            int version = Integer.parseInt(v.trim());
            System.out.println("  binaryType " + type + " server_version=" + version);
            if (version != expected) {
                System.out.println("FAIL Jagex is serving version " + version + ", not " + expected
                    + ". The live client no longer matches this cache; nothing was downloaded.");
                return 2;
            }
            configs.put(type, cfg);
            rawConfigs.put(type, text);
        }

        for (int type : types) {
            Map<String, String> cfg = configs.get(type);
            String name = TYPE_NAMES.getOrDefault(type, "bt" + type);
            Path dir = root.resolve(Integer.toString(expected)).resolve(name).resolve("original");
            Path tmp = root.resolve(Integer.toString(expected)).resolve(name).resolve("original.partial");
            if (Files.isDirectory(dir)) { System.out.println("  keep existing " + dir); continue; }
            deleteTree(tmp);
            Files.createDirectories(tmp);
            Files.write(tmp.resolve("jav_config.ws"), rawConfigs.get(type).getBytes(StandardCharsets.ISO_8859_1));
            String codebase = cfg.get("codebase");
            for (int n = 0; cfg.containsKey("download_name_" + n); n++) {
                String file = cfg.get("download_name_" + n);
                long crc = Long.parseLong(cfg.get("download_crc_" + n).trim());
                if (file.contains("/") || file.contains("\\") || file.contains("..")) throw new IOException("unsafe file name " + file);
                String url = codebase + "client?binaryType=" + type + "&fileName=" + file + "&crc=" + crc;
                System.out.println("  " + name + "/" + file);
                byte[] packed = get(url);
                byte[] data = lzma(packed);
                long c1 = crc32(packed) & 0xffffffffL, c2 = crc32(data) & 0xffffffffL, want = crc & 0xffffffffL;
                if (c1 != want && c2 != want) {
                    System.out.println("FAIL CRC mismatch for " + file + " (config " + want + ", got " + c1 + "/" + c2 + ")");
                    return 2;
                }
                Files.write(tmp.resolve(file), data);
                System.out.println("    " + data.length + " bytes, sha256 " + sha256(data));
            }
            Files.move(tmp, dir, StandardCopyOption.ATOMIC_MOVE);
        }
        System.out.println("CLIENT_VERSION=" + expected);
        System.out.println("PASS clients downloaded");
        return 0;
    }

    static Map<String, String> parseConfig(String text) {
        Map<String, String> m = new LinkedHashMap<>();
        for (String line : text.split("\n")) {
            line = line.replace("\r", "");
            if (line.trim().isEmpty() || !line.contains("=")) continue;
            String[] b = line.split("=", 2);
            if ((b[0].equals("msg") || b[0].equals("param")) && b[1].contains("=")) {
                String[] c = line.split("=", 3);
                m.put(c[0] + "=" + c[1], c[2]);
            } else m.put(b[0], b[1]);
        }
        return m;
    }

    static byte[] lzma(byte[] raw) throws IOException {
        try (InputStream in = new lzma.streams.LzmaInputStream(new ByteArrayInputStream(raw), new lzma.sdk.lzma.Decoder())) {
            return readAll(in);
        }
    }

    static byte[] get(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(120000);
        c.setRequestProperty("User-Agent", "Mozilla/5.0");
        int code = c.getResponseCode();
        if (code != 200) throw new IOException("HTTP " + code + " for " + url);
        try (InputStream in = c.getInputStream()) { return readAll(in); }
    }

    // ------------------------------------------------------------------ RSA patch

    static Map<String, String> loadModuli(Path toml) throws IOException {
        Map<String, String> out = new LinkedHashMap<>();
        String section = null;
        for (String line : Files.readAllLines(toml, StandardCharsets.UTF_8)) {
            line = line.trim();
            if (line.startsWith("[") && line.endsWith("]")) section = line.substring(1, line.length() - 1);
            else if (line.startsWith("modulus") && section != null)
                out.put(section, line.split("=", 2)[1].trim().replace("\"", ""));
        }
        if (!out.containsKey("js5") || !out.containsKey("login")) throw new IOException("rsa.toml lacks [js5]/[login] modulus");
        return out;
    }

    static final Pattern HEX = Pattern.compile("[0-9a-fA-F]+");

    /** RSAUtil.findRSAKey: an ASCII hex run of bits/4 chars with one NUL before and two NULs after. */
    static int findKey(byte[] d, int bits) {
        int size = bits / 4;
        outer:
        for (int i = 1; i < d.length - size - 2; i++) {
            if (d[i] == 0 || d[i - 1] != 0) continue;
            if (d[i + size + 1] != 0 || d[i + size + 2] != 0) continue;
            for (int k = 0; k < size; k++) {
                byte b = d[i + k];
                boolean hex = (b >= '0' && b <= '9') || (b >= 'a' && b <= 'f') || (b >= 'A' && b <= 'F');
                if (!hex) continue outer;
            }
            return i;
        }
        return -1;
    }

    static byte[] patch(byte[] raw, Map<String, String> moduli) throws IOException {
        byte[] d = raw.clone();
        String[][] keys = {{"js5", "4096"}, {"login", "1024"}};
        for (String[] k : keys) {
            int bits = Integer.parseInt(k[1]);
            int off = findKey(d, bits);
            if (off < 0) throw new IOException("could not locate the " + bits + "-bit " + k[0] + " key");
            String now = new String(d, off, bits / 4, StandardCharsets.US_ASCII);
            String repl = moduli.get(k[0]);
            if (repl.length() != now.length()) throw new IOException(k[0] + " modulus length " + repl.length() + " != " + now.length());
            System.out.println("  " + k[0] + " key at 0x" + Integer.toHexString(off) + "  " + now.substring(0, 16) + "... -> " + repl.substring(0, 16) + "...");
            System.arraycopy(repl.getBytes(StandardCharsets.US_ASCII), 0, d, off, repl.length());
        }
        return d;
    }

    static int rsaPatch(Path toml, Path in, Path out) throws Exception {
        byte[] raw = Files.readAllBytes(in);
        byte[] patched = patch(raw, loadModuli(toml));
        Files.createDirectories(out.toAbsolutePath().getParent());
        Files.write(out, patched);
        System.out.println("  in  sha256 " + sha256(raw));
        System.out.println("  out sha256 " + sha256(patched));
        System.out.println("PASS rsa-patch " + out);
        return 0;
    }

    static int rsaSelfTest(Path toml, Path original, Path known) throws Exception {
        byte[] produced = patch(Files.readAllBytes(original), loadModuli(toml));
        byte[] expected = Files.readAllBytes(known);
        boolean same = java.util.Arrays.equals(produced, expected);
        System.out.println((same ? "PASS" : "FAIL") + " rsa-selftest reproduces " + known + " byte for byte: " + same);
        return same ? 0 : 2;
    }

    // ------------------------------------------------------------------ util

    static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        return bo.toByteArray();
    }

    static long crc32(byte[] d) { CRC32 c = new CRC32(); c.update(d); return c.getValue(); }

    static String sha256(byte[] d) throws Exception {
        StringBuilder sb = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(d)) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    static String q(String s) { return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""; }

    static void deleteTree(Path p) throws IOException {
        if (!Files.exists(p)) return;
        try (java.util.stream.Stream<Path> s = Files.walk(p)) {
            s.sorted(java.util.Comparator.reverseOrder()).forEach(x -> { try { Files.delete(x); } catch (IOException e) { throw new RuntimeException(e); } });
        }
    }
}
