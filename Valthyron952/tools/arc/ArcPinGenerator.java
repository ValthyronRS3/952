import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/** Writes resources/native950/arc/arc-npcs-950.properties: SHA-256 of every table id's raw index-18 file, and
 *  checks each row's cache name. Usage: ArcPinGenerator <cache> <tsv> <out.properties> */
public final class ArcPinGenerator {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        TreeMap<Integer, String> pins = new TreeMap<>();
        int rows = 0;
        for (String line : Files.readAllLines(Paths.get(args[1]), java.nio.charset.StandardCharsets.UTF_8)) {
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] c = line.split("\t"); int id = Integer.parseInt(c[0]); rows++;
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            if (d == null || !c[5].equals(d.name)) throw new IllegalStateException("name drift " + line + " cache=" + (d == null ? null : d.name));
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
            pins.put(id, hex.toString());
        }
        try (PrintWriter w = new PrintWriter(new OutputStreamWriter(new FileOutputStream(args[2]), "UTF-8"))) {
            w.print("# SHA-256 of the raw index-18 file of every NPC identity the Arc population places\n");
            w.print("# (tools/arc/ArcPinGenerator.java against the installed 950 cache). Verified at load.\n");
            w.print("revision=950\n");
            for (Map.Entry<Integer, String> e : pins.entrySet()) w.print("npc." + e.getKey() + "=" + e.getValue() + "\n");
        }
        System.out.println(rows + " rows, " + pins.size() + " pinned ids");
    }
}
