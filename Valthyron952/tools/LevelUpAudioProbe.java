package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.ClientScriptMap;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class LevelUpAudioProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]).toAbsolutePath().normalize());
        ClientScriptMap names = ClientScriptMap.getMap(1345);
        ClientScriptMap archives = ClientScriptMap.getMap(1351);
        List<String> rows = new ArrayList<String>();
        Index audio = Cache.STORE.getIndexes()[40];
        for (Map.Entry<Long, Object> e : names.getValues().entrySet()) {
            int track = (int) (long) e.getKey();
            Object arch = archives.getValue(track);
            rows.add(track + "\t" + e.getValue() + "\t" + (arch instanceof Integer ? arch : "-"));
        }
        Collections.sort(rows);
        Files.write(Paths.get(args[1]), rows, StandardCharsets.UTF_8);
        System.out.println("wrote " + rows.size() + " named tracks to " + args[1]);
        // index-40 archive census
        int last = audio.getLastArchiveId();
        int present = 0, named = 0;
        java.util.Set<Integer> namedArchives = new java.util.HashSet<Integer>();
        for (Object v : archives.getValues().values()) if (v instanceof Integer) namedArchives.add((Integer) v);
        List<Integer> unnamed = new ArrayList<Integer>();
        for (int a = 0; a <= last; a++) {
            if (!audio.archiveExists(a)) continue;
            present++;
            if (namedArchives.contains(a)) named++; else unnamed.add(a);
        }
        System.out.println("index40 lastArchive=" + last + " present=" + present
                + " referencedByEnum1351=" + named + " unreferenced=" + unnamed.size());
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < Math.min(unnamed.size(), 80); i++) s.append(unnamed.get(i)).append(' ');
        System.out.println("first unreferenced archives: " + s);
    }
}
