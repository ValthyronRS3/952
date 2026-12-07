package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.*;

/**
 * Charm drops. The wiki's per-monster charm log ("Charms" -> Drop rates) is the source of truth; every row was
 * resolved to pinned 950 NPC identities by temp/skills4/out/summoning-probe-src/SummoningPinProbe.java into
 * resources/native950/summoning-charms-950.tsv. Charms roll independently of the monster's own drop table, so
 * this sits beside Native950NpcDrops rather than inside it. One roll picks at most one charm (wiki "Charms":
 * "monsters will only drop one charm at a time"); only rows whose logged rates exceed 100% roll each colour.
 */
public final class Native950SummoningCharms {
    /** Chances are stored in 1/10000 so the table needs no floating point. */
    public static final int SCALE = 10000;
    static final int[] CHARM_IDS = { Native950Summoning.GOLD_CHARM, Native950Summoning.GREEN_CHARM,
            Native950Summoning.CRIMSON_CHARM, Native950Summoning.BLUE_CHARM };
    private static final Map<Integer, Row> TABLE = load();
    private static Object verifiedStore;

    private Native950SummoningCharms() { }

    public static final class Row {
        public final int npcId;
        public final String name, source;
        private final int[] chances;
        Row(int npcId, String name, String source, int[] chances) {
            this.npcId = npcId; this.name = name; this.source = source; this.chances = chances.clone();
        }
        public int chance(int colour) { return chances[colour]; }
        public int[] chances() { return chances.clone(); }
    }

    private static Map<Integer, Row> load() {
        Map<Integer, Row> rows = new TreeMap<Integer, Row>();
        try (InputStream in = Native950SummoningCharms.class.getResourceAsStream("/native950/summoning-charms-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing950 Summoning charm table");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, "ISO-8859-1"));
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] f = line.split("\t");
                if (f.length < 7) throw new IllegalStateException("Malformed charm row: " + line);
                int npcId = Integer.parseInt(f[0].trim());
                int[] chances = new int[4];
                for (int i = 0; i < 4; i++) {
                    chances[i] = Integer.parseInt(f[3 + i].trim());
                    if (chances[i] < 0 || chances[i] > SCALE) throw new IllegalStateException("Charm chance out of range: " + line);
                }
                if (npcId < 1 || npcId > 65534 || rows.containsKey(npcId)) throw new IllegalStateException("Invalid or duplicate charm row: " + line);
                rows.put(npcId, new Row(npcId, f[1].trim(), f[2].trim(), chances));
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        if (rows.size() < 400) throw new IllegalStateException("Charm table truncated: " + rows.size());
        return Collections.unmodifiableMap(rows);
    }

    public static Collection<Row> rows() { return TABLE.values(); }
    public static Row row(int npcId) { return TABLE.get(npcId); }
    public static int size() { return TABLE.size(); }

    /** Every listed monster must still hash to the pinned definition and still be an attackable, non-familiar NPC. */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return;
        if (verifiedStore == Cache.STORE) return;
        for (Row row : TABLE.values()) {
            if (!Native950SummoningAssets.npc(row.npcId)) throw new IllegalStateException("Changed950 charm monster: " + row.npcId);
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(row.npcId);
            if (d == null || d.name == null || d.transformTo != null || d.combatLevel <= 0 || !d.hasOption("Attack")
                    || (d.clientScriptData != null && d.clientScriptData.get(75) != null))
                throw new IllegalStateException("Charm monster is not an ordinary monster: " + row.npcId);
        }
        verifiedStore = Cache.STORE;
    }

    /** True when the row's logged colour rates fit one roll (sum at most 100%): the wiki's one-charm-per-kill rule. */
    public static boolean singleCharm(Row row) {
        int total = 0;
        for (int colour = 0; colour < CHARM_IDS.length; colour++) total += row.chance(colour);
        return total <= SCALE;
    }

    /** One charm per kill (wiki "Charms"), except rows whose logged rates exceed 100%, which roll each colour. */
    public static List<Item> roll(int npcId, Random random) {
        return roll(npcId, random, 0);
    }

    /**
     * {@code extra} is the charming potion's "increases the base number of charms dropped by a
     * monster by 1" ("Charming potion"): it adds to the size of a charm drop that already happened
     * and never changes whether one happens.
     */
    public static List<Item> roll(int npcId, Random random, int extra) {
        Row row = TABLE.get(npcId);
        if (row == null || random == null) return Collections.emptyList();
        int bonus = Math.max(0, Math.min(10, extra));
        List<Item> charms = new ArrayList<Item>();
        if (singleCharm(row)) {
            // "With a few exceptions, monsters will only drop one charm at a time" (runescape.wiki/w/Charms,
            // Drop quantities): one roll over the logged per-colour rates; the unassigned remainder is no charm.
            int u = random.nextInt(SCALE), cumulative = 0;
            for (int colour = 0; colour < CHARM_IDS.length; colour++) {
                cumulative += row.chance(colour);
                if (u < cumulative) { charms.add(new Item(CHARM_IDS[colour], 1 + bonus)); break; }
            }
            return charms;
        }
        // The wiki's logged rates for this monster add up to more than 100%, which one charm per kill cannot
        // produce: it is one of the page's multiple-charm exceptions, so each colour keeps its own roll.
        for (int colour = 0; colour < CHARM_IDS.length; colour++) {
            int chance = row.chance(colour);
            if (chance > 0 && random.nextInt(SCALE) < chance) charms.add(new Item(CHARM_IDS[colour], 1 + bonus));
        }
        return charms;
    }

    /** Hook used by the native drop path: charms are appended to a monster's ordinary loot, never replacing it. */
    public static List<Item> roll(NPC npc, Player owner) {
        if (npc == null || owner == null || !npc.isNative950() || !owner.isNative950()) return Collections.emptyList();
        if (Native950Familiars.isFamiliar(npc)) return Collections.emptyList();
        // A 950-only identity the charm log lists (e.g. Cow 14999) is admitted on the row's own SHA-256 pin.
        if (!Native950IdValidity.get().isSafe(Native950IdValidity.Kind.NPC, npc.getId())
                && !(TABLE.containsKey(npc.getId()) && Native950SummoningAssets.npc(npc.getId()))) return Collections.emptyList();
        java.util.List<Item> charms = roll(npc.getId(), java.util.concurrent.ThreadLocalRandom.current(), Native950PotionBuffs.extraCharms(owner));
        if (!Native950LeagueRelics.divineDruid(owner) || charms.isEmpty()) return charms;
        java.util.List<Item> more = new java.util.ArrayList<Item>(charms.size());
        for (Item charm : charms) more.add(new Item(charm.getId(), charm.getAmount() * 6));
        return more;
    }
}
