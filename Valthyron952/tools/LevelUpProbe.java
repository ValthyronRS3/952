package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.ClientScriptMap;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Read-only survey of the 950 level-up assets: jingles (index 40 via enums 1345/1351),
 *  spotanims 199/1765 (index 21) and the legacy level-up interface 1216 (index 3). */
public final class LevelUpProbe {
    static Index idx(int i) {
        Index[] all = Cache.STORE.getIndexes();
        return i >= 0 && i < all.length ? all[i] : null;
    }
    static String sha(byte[] b) throws Exception {
        if (b == null) return "missing";
        StringBuilder s = new StringBuilder();
        for (byte v : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", v & 255));
        return s.toString();
    }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]).toAbsolutePath().normalize());
        System.out.println("indexes=" + Cache.STORE.getIndexes().length);

        // --- 1. music track names enum 1345, archive enum 1351 ---
        ClientScriptMap names = ClientScriptMap.getMap(1345);
        ClientScriptMap archives = ClientScriptMap.getMap(1351);
        System.out.println("enum1345 size=" + (names == null ? -1 : names.getSize())
                + " enum1351 size=" + (archives == null ? -1 : archives.getSize()));
        Index audio = idx(40);
        Map<String, String> hits = new TreeMap<String, String>();
        if (names != null && names.getValues() != null) {
            for (Map.Entry<Long, Object> e : names.getValues().entrySet()) {
                Object v = e.getValue();
                if (!(v instanceof String)) continue;
                String n = (String) v;
                String lower = n.toLowerCase();
                if (lower.contains("level up") || lower.contains("level-up") || lower.contains("levelup")
                        || lower.contains("mastery") || lower.contains("milestone") || lower.contains("max level")
                        || lower.contains("max combat")) {
                    int track = (int) (long) e.getKey();
                    Object arch = archives == null ? null : archives.getValue(track);
                    int archive = arch instanceof Integer ? (Integer) arch : -1;
                    boolean exists = audio != null && archive >= 0 && audio.archiveExists(archive);
                    byte[] root = exists ? audio.getMainFile().getArchiveData(archive) : null;
                    hits.put(String.format("%-40s", n), "track=" + track + " archive=" + archive
                            + " exists=" + exists + " rootBytes=" + (root == null ? -1 : root.length));
                }
            }
        }
        System.out.println("--- level-up related music tracks: " + hits.size());
        for (Map.Entry<String, String> e : hits.entrySet()) System.out.println("  " + e.getKey() + " " + e.getValue());

        // --- 2. spotanims ---
        Index spot = idx(21);
        System.out.println("--- spotanim index21 groups=" + (spot == null ? -1 : spot.getLastArchiveId()));
        for (int id : new int[] {199, 1765, 1764, 1766, 198, 200}) {
            byte[] def = spot == null ? null : spot.getFile(id >>> 8, id & 255);
            System.out.println("  spotanim " + id + " bytes=" + (def == null ? -1 : def.length)
                    + " sha=" + sha(def) + " raw=" + hex(def));
        }

        // --- 3. legacy level-up interface 1216 and neighbours ---
        Index ifs = idx(3);
        for (int g : new int[] {740, 1216, 1215, 1214, 1213, 1217, 1218, 1219}) {
            System.out.println("  interface " + g + " exists=" + (ifs != null && ifs.archiveExists(g))
                    + " files=" + (ifs == null ? -1 : ifs.getValidFilesCount(g)));
        }
    }
    static String hex(byte[] b) {
        if (b == null) return "";
        StringBuilder s = new StringBuilder();
        for (byte v : b) s.append(String.format("%02x", v & 255));
        return s.toString();
    }
}
