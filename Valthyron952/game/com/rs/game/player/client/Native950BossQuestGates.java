package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Wiki quest requirements; AUTO enforces only quests that actually have a native implementation. */
final class Native950BossQuestGates {
    enum Mode { SATISFIED, ENFORCED, AUTO }
    private static final String TABLE = "/native950/bosses/quest-gates-950.tsv";
    private static final Map<Integer, Row> ROWS = load();
    private static final Set<Integer> UNKNOWN = Collections.synchronizedSet(new LinkedHashSet<Integer>());
    private static final class Row {
        final int key; final String name; final Mode mode;
        Row(int key, String name, Mode mode) { this.key=key; this.name=name; this.mode=mode; }
    }
    private Native950BossQuestGates() { }
    static String refusal(Player p, int questKey, String activity) {
        if (satisfied(p, questKey)) return null;
        Row row=ROWS.get(questKey);
        return "You must complete " + row.name + " before you can " + (activity == null || activity.trim().isEmpty() ? "enter this encounter" : activity) + ".";
    }
    static boolean satisfied(Player p, int questKey) {
        return mode(questKey) == Mode.SATISFIED || (p != null && Native950QuestRegistry.status(p,questKey) == 2);
    }
    static Mode mode(int questKey) {
        Row row=ROWS.get(questKey);
        if (row == null) {
            if (UNKNOWN.size() < 128 && UNKNOWN.add(questKey)) System.err.println("[Valthyron952] unknown boss quest gate " + questKey + "; treated as satisfied");
            return Mode.SATISFIED;
        }
        return row.mode == Mode.AUTO ? (Native950QuestRegistry.implemented(questKey) ? Mode.ENFORCED : Mode.SATISFIED) : row.mode;
    }
    static Set<Integer> unknownKeys() { synchronized (UNKNOWN) { return Collections.unmodifiableSet(new LinkedHashSet<Integer>(UNKNOWN)); } }
    static void verify() {
        for (Row row:ROWS.values()) {
            Native950QuestCatalog.Quest quest=Native950QuestCatalog.get(row.key);
            if (quest == null || !quest.name.equals(row.name)) throw new IllegalStateException("Boss quest gate identity changed: " + row.key + " " + row.name);
            if (row.mode == Mode.ENFORCED && !Native950QuestRegistry.implemented(row.key))
                throw new IllegalStateException("Cannot enforce an unimplemented boss quest gate: " + row.name);
        }
    }
    private static Map<Integer,Row> load() {
        Map<Integer,Row> rows=new LinkedHashMap<Integer,Row>();
        try (InputStream in=Native950BossQuestGates.class.getResourceAsStream(TABLE)) {
            if (in == null) throw new IllegalStateException("Missing boss quest gate table");
            BufferedReader reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8));
            for(String line; (line=reader.readLine()) != null;) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] cells=line.split("\t",-1);
                if(cells.length != 4 || cells[1].isEmpty() || !cells[3].startsWith("https://runescape.wiki/")) throw new IllegalStateException("Invalid boss quest gate: " + line);
                int key=Integer.parseInt(cells[0]);
                if(key<0 || key>65534 || rows.put(key,new Row(key,cells[1],Mode.valueOf(cells[2]))) != null) throw new IllegalStateException("Duplicate or invalid quest key: " + key);
            }
        } catch(java.io.IOException failure) { throw new IllegalStateException(failure); }
        return Collections.unmodifiableMap(rows);
    }
}