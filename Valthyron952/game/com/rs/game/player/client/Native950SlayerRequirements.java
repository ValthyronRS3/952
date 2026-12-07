package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * SKILLS11 slayer: the "other" requirements of each master's assignment rows (RS3 wiki
 * {@code Module:Slayer assignments/<Master>} {@code reqs.other}; table {@code slayer-assignment-reqs-950.tsv}) and the
 * masters' own quest requirements ([[Slayer Masters]]).
 *
 * <ul>
 *   <li>A Slayer Rewards "Learn" toggle (aquanites, muspah, nihil, glacors, tormented demons, nightmare creatures) is
 *       always enforced: without it the row is not rolled ([[Slayer Rewards]] Learn tab).</li>
 *   <li>Ice strykewyrms: own a fire cape, TokHaar-Kal or Igneous Kal (worn, backpack or bank) or have bought the
 *       2,000-point technique - always enforced.</li>
 *   <li>Quests follow the standing rule: one predicate per quest, enforced only when this server implements the quest
 *       natively ({@link Native950QuestRegistry#implemented}); a quest that is not native stays ungated.</li>
 * </ul>
 */
public final class Native950SlayerRequirements {
    private Native950SlayerRequirements() { }

    static final String TABLE = "/native950/slayer-assignment-reqs-950.tsv";

    static final class Row {
        final int master, category;
        final String unlock;
        final List<String> quests;
        final boolean anyOf;
        Row(int master, int category, String unlock, List<String> quests, boolean anyOf) {
            this.master = master; this.category = category; this.unlock = unlock; this.quests = quests; this.anyOf = anyOf;
        }
    }
    private static final Map<Long, Row> ROWS = load();

    /** [[Slayer Masters]]: the quest each master requires before assigning (Sumona's Smoking Kills is the points rule). */
    private static final Map<Integer, String> MASTER_QUEST = new HashMap<>();
    static {
        MASTER_QUEST.put(1598, "Lost City");            // Chaeldar
        MASTER_QUEST.put(8466, "Shilo Village");        // Duradel
        MASTER_QUEST.put(8467, "Shilo Village");        // Lapalok
        MASTER_QUEST.put(9085, "partial:Barbarian Training"); // Kuradal (Ancient Cavern: pyre ship firemaking)
        MASTER_QUEST.put(20112, "Plague's End");        // Morvran (Prifddinas)
    }

    private static long key(int master, int category) { return ((long) master << 32) | (category & 0xffffffffL); }

    static Row row(int master, int category) { return ROWS.get(key(master, category)); }
    static int size() { return ROWS.size(); }

    /**
     * Categories this master may not roll for this player right now. {@code questSource}/{@code unlockSource} are the
     * acceptance seams (null in production).
     */
    public static Set<Integer> locked(Player player, Native950SlayerAssets.Master master) {
        Set<Integer> out = new HashSet<>();
        if (player == null || master == null) return out;
        for (Native950SlayerAssets.Assignment a : Native950SlayerAssets.assignments(master.npcId))
            if (refusal(player, master.npcId, a.categoryId) != null) out.add(a.categoryId);
        return out;
    }

    /** Why this row cannot be assigned, or null. */
    static String refusal(Player player, int master, int category) {
        Row r = row(master, category);
        if (r == null) return null;
        if ("ICE_WYRM".equals(r.unlock)) {
            if (!Native950SlayerRewards.learned(player, Native950SlayerRewards.Learn.ICE_WYRM) && !ownsFireCape(player))
                return "a fire cape, TokHaar-Kal or Igneous Kal, or the ice strykewyrm technique";
        } else if (!"-".equals(r.unlock)) {
            Native950SlayerRewards.Learn toggle;
            try { toggle = Native950SlayerRewards.Learn.valueOf(r.unlock); } catch (IllegalArgumentException bad) { toggle = null; }
            if (toggle != null && !Native950SlayerRewards.learned(player, toggle)) return "the " + toggle.label + " unlock";
        }
        if (!r.quests.isEmpty()) {
            boolean any = false, all = true;
            for (String q : r.quests) { boolean done = questDone(player, q); any |= done; all &= done; }
            if (r.anyOf ? !any : !all) return "the quest requirement";
        }
        return null;
    }

    /** The master's own quest gate (coded; enforced only when the quest is native). */
    static String masterRefusal(Player player, Native950SlayerAssets.Master master) {
        if (master == null) return null;
        String quest = MASTER_QUEST.get(master.npcId);
        if (quest == null || questDone(player, quest)) return null;
        return "You need to complete " + quest.replace("partial:", "part of ") + " before I will assign you tasks.";
    }

    /** Acceptance seam: when set, answers every quest question (name -> done). */
    static volatile java.util.function.Predicate<String> questSource;

    /** Standing rule: a quest this server does not implement natively is ungated (true). */
    static boolean questDone(Player player, String spec) {
        boolean partial = spec.startsWith("partial:");
        String name = partial ? spec.substring(8) : spec;
        java.util.function.Predicate<String> seam = questSource;
        if (seam != null) return seam.test(name);
        Integer key = questKey(name);
        if (key == null || !Native950QuestRegistry.implemented(key)) return true;
        int status = Native950QuestRegistry.status(player, key);
        return partial ? status >= 1 : status == 2;
    }

    private static Map<String, Integer> questKeys;
    static synchronized Integer questKey(String name) {
        if (questKeys == null) {
            Map<String, Integer> keys = new HashMap<>();
            try {
                for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all())
                    if (q.name != null) keys.put(q.name.toLowerCase(Locale.ROOT), q.key);
            } catch (RuntimeException unavailable) { return null; }
            questKeys = keys;
        }
        return questKeys.get(name.toLowerCase(Locale.ROOT));
    }

    /** [[Ice strykewyrms (Slayer assignment)]]: fire cape, TokHaar-Kal or Igneous Kal, worn, carried or banked. */
    static boolean ownsFireCape(Player player) {
        if (player == null) return false;
        try {
            if (player.getEquipment() != null) for (Item i : player.getEquipment().getItems().getItems()) if (fireCape(i)) return true;
            if (player.getInventory() != null) for (Item i : player.getInventory().getItems().getItems()) if (fireCape(i)) return true;
            if (player.getBank() != null) for (Item i : player.getBank().getContainerCopy()) if (fireCape(i)) return true;
        } catch (RuntimeException unavailable) { return false; }
        return false;
    }
    static boolean fireCape(Item item) {
        if (item == null) return false;
        ItemDefinitions d = Native950CacheItems.definition(item.getId());
        if (d == null || d.name == null) return false;
        return "Fire cape".equals(d.name) || d.name.startsWith("TokHaar-Kal-") || d.name.startsWith("Igneous Kal-");
    }

    private static Map<Long, Row> load() {
        Map<Long, Row> rows = new HashMap<>();
        try (InputStream in = Native950SlayerRequirements.class.getResourceAsStream(TABLE)) {
            if (in == null) throw new IllegalStateException("Missing 950 Slayer assignment requirement table");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] p = line.split("\t", -1);
                if (p.length != 5) throw new IllegalStateException("Malformed Slayer requirement row: " + line);
                boolean anyOf = p[3].contains("|");
                List<String> quests = new ArrayList<>();
                if (!"-".equals(p[3])) for (String q : p[3].split(anyOf ? "\\|" : ";")) if (!q.isEmpty()) quests.add(q);
                Row r = new Row(Integer.parseInt(p[0]), Integer.parseInt(p[1]), p[2], Collections.unmodifiableList(quests), anyOf);
                rows.put(key(r.master, r.category), r);
            }
        } catch (IOException broken) { throw new IllegalStateException(broken); }
        return Collections.unmodifiableMap(rows);
    }
}
