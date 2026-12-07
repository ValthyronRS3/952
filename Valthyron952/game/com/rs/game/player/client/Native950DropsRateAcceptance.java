package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * r6 drops: large-sample loot probe through the production roll ({@link Native950NpcDrops#roll(NPC, Player)},
 * which also appends charms) for the six proof creatures, against rates transcribed by hand from the RS3 wiki
 * pages (members world; revision ids below). It deliberately uses only APIs that exist on the 029136b baseline,
 * so the same program shows the baseline failing. Each item's per-kill presence must lie within 4.5 standard
 * errors of the wiki rate, every observed item and quantity must be on the page, at most one main-table stack
 * and at most one charm may drop per kill, and the two beginner weapons never drop together.
 * Usage: t5_run r6-drops com.rs.game.player.client.Native950DropsRateAcceptance [kills]
 */
public final class Native950DropsRateAcceptance {
    private static int checks;
    static final Set<Integer> CHARMS = new HashSet<Integer>(java.util.Arrays.asList(12158, 12159, 12160, 12163));

    private Native950DropsRateAcceptance() { }

    /** Expected loot of one creature: per-item presence probability, allowed quantities, main-table members. */
    static final class Spec {
        final String name, citation; final int[] npcs;
        final Map<Integer, Double> presence = new LinkedHashMap<Integer, Double>();
        final Map<Integer, List<int[]>> quantities = new HashMap<Integer, List<int[]>>();
        final Set<Integer> main = new HashSet<Integer>();
        double charmTotal = -1;
        Spec(String name, String citation, int... npcs) { this.name = name; this.citation = citation; this.npcs = npcs; }
        Spec always(int id, int q) { return add(id, 1.0, q, q, false); }
        Spec main(int id, double p, int lo, int hi) { return add(id, p, lo, hi, true); }
        Spec tert(int id, double p) { return add(id, p, 1, 1, false); }
        Spec add(int id, double p, int lo, int hi, boolean inMain) {
            Double old = presence.get(id);
            presence.put(id, old == null ? p : old + p);
            List<int[]> q = quantities.get(id);
            if (q == null) quantities.put(id, q = new ArrayList<int[]>());
            q.add(new int[]{lo, hi});
            if (inMain) main.add(id);
            return this;
        }
        /** Sealed easy clue chance (tertiary on the page), dropped by the clue owner's own death hook. */
        double clue;
        Spec clue(double p) { clue = p; return this; }
        /** Charm colours come from the pinned charm log (summoning-charms-950.tsv) for identities it lists. */
        Spec forNpc(int npcId) {
            Spec copy = new Spec(name, citation, npcId);
            copy.presence.putAll(presence); copy.quantities.putAll(quantities); copy.main.addAll(main); copy.clue = clue;
            Native950SummoningCharms.Row row = Native950SummoningCharms.row(npcId);
            if (row != null) {
                int[] ids = {12158, 12159, 12160, 12163};
                copy.charmTotal = 0;
                for (int i = 0; i < 4; i++) if (row.chance(i) > 0) { copy.tert(ids[i], row.chance(i) / 10000.0); copy.charmTotal += row.chance(i) / 10000.0; }
            }
            return copy;
        }
    }

    static List<Spec> specs() {
        List<Spec> s = new ArrayList<Spec>();
        double b = 1 / 128.0;
        // runescape.wiki/w/Cow rev 37142844: 100% bones, cowhide, raw beef; tertiary {{BeginnerWeaponsDropLines}}
        // (chargebow, staff of air 1/200 each) and {{DropsLineSpiritGems}} (5/2000, 3/2000, 2/2000). No main table.
        s.add(new Spec("Cow", "Cow rev 37142844", 81, 14999).always(526, 1).always(1739, 1).always(2132, 1)
                .tert(19830, 1 / 200.0).tert(1381, 1 / 200.0).tert(30447, 5 / 2000.0).tert(30448, 3 / 2000.0).tert(30449, 2 / 2000.0));
        // runescape.wiki/w/Goblin_(Lumbridge) rev 37143270 (members: bronze spear, not the F2P daggers).
        Spec g = new Spec("Goblin (Lumbridge)", "Goblin (Lumbridge) rev 37143270", 12353, 11234).always(526, 1)
                .main(54915, 9 * b, 1, 1).main(54916, 3 * b, 1, 1).main(1237, 4 * b, 1, 1).main(1189, b, 1, 1)
                .main(555, 6 * b, 6, 6).main(559, 5 * b, 7, 7).main(558, 3 * b, 13, 19).main(877, 3 * b, 8, 8)
                .main(557, 3 * b, 4, 4).main(556, 3 * b, 2, 7).main(882, b, 16, 16)
                .main(995, 28 * b, 5, 5).main(995, 11 * b, 5, 10).main(995, 3 * b, 15, 15).main(995, 2 * b, 20, 20).main(995, b, 1, 1)
                .main(1965, 14 * b, 1, 1).main(2307, 10 * b, 1, 1).main(288, 5 * b, 1, 1).main(1987, 3 * b, 3, 3)
                .main(1949, 3 * b, 1, 1).main(1917, 2 * b, 1, 1).main(10999, 2 * b, 1, 1).main(1009, b, 1, 1).main(1438, b, 1, 1)
                .tert(45431, b).tert(19830, 1 / 200.0).tert(1381, 1 / 200.0)
                .tert(30447, 5 / 2000.0).tert(30448, 3 / 2000.0).tert(30449, 2 / 2000.0).clue(b);
        s.add(g);
        // runescape.wiki/w/Man rev 37156803: herbs via {{HerbDropTable|23/128}} (weights 32,24,18,14,11,8,6,5,4,3,3 of 128).
        Spec m = new Spec("Man", "Man rev 37156803", 7873, 1).always(526, 1)
                .main(558, 2 * b, 9, 9).main(557, 2 * b, 4, 4).main(554, 2 * b, 6, 6).main(562, b, 2, 2).main(882, 3 * b, 7, 7)
                .main(877, 22 * b, 2, 12).main(1139, 2 * b, 1, 1).main(1203, b / 2, 1, 1).main(25694, b / 2, 1, 1)
                .main(995, 38 * b, 3, 3).main(995, 9 * b, 5, 5).main(995, 4 * b, 15, 15).main(995, b, 25, 25)
                .main(313, 5 * b, 1, 1).main(436, 2 * b, 1, 1).main(1440, 2 * b, 1, 1).main(1965, b, 1, 1)
                .tert(19830, 1 / 200.0).tert(1381, 1 / 200.0).clue(b);
        int[] herbs = {199, 201, 203, 205, 207, 209, 211, 213, 215, 2485, 217}, w = {32, 24, 18, 14, 11, 8, 6, 5, 4, 3, 3};
        for (int i = 0; i < herbs.length; i++) m.main(herbs[i], 23 * b * w[i] / 128.0, 1, 1);
        s.add(m);
        // runescape.wiki/w/Chicken rev 37142047: bones, raw chicken; Other: feather x5 64/128, x15 32/128, nothing 32/128.
        s.add(new Spec("Chicken", "Chicken rev 37142047", 41, 1017).always(526, 1).always(2138, 1)
                .main(314, 64 * b, 5, 5).main(314, 32 * b, 15, 15).tert(14537, b));
        // runescape.wiki/w/Giant_rat rev 37153107: bones and raw rat meat only (quest-only rows excluded).
        s.add(new Spec("Giant rat", "Giant rat rev 37153107", 86, 20500).always(526, 1).always(2134, 1));
        // runescape.wiki/w/Imp rev 37152452: beads 4x5/128, wizard table 30/128 (8 equal), junk 60/128 (8 equal), other 18/128.
        Spec imp = new Spec("Imp", "Imp rev 37152452", 708).always(20264, 1).always(25545, 1)
                .main(1474, 5 * b, 1, 1).main(1470, 5 * b, 1, 1).main(1476, 5 * b, 1, 1).main(1472, 5 * b, 1, 1)
                .main(2309, 6 * b, 2, 2).main(434, 6 * b, 2, 2).main(199, 6 * b, 1, 1);
        for (int id : new int[]{556, 558, 555, 557, 554, 559}) imp.main(id, 30 * b / 8, 5, 5);
        for (int id : new int[]{577, 1011}) imp.main(id, 30 * b / 8, 1, 1);
        for (int id : new int[]{579, 2146, 1965, 592, 195, 1949, 956, 1947}) imp.main(id, 60 * b / 8, 1, 1);
        s.add(imp);
        return s;
    }

    public static void main(String[] args) throws Exception {
        require(args.length >= 1, "Usage: Native950DropsRateAcceptance <950-flat-cache-directory> [kills]");
        final int kills = args.length > 1 ? Integer.parseInt(args[1]) : 20000;
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        final List<String> failures = new ArrayList<String>();
        Native950World.getInstance().execute(() -> {
            com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
            EmbeddedChannel channel = new EmbeddedChannel();
            Player player = Player.createNative950("droprates", new WorldTile(3222, 3218, 0), channel);
            try {
                for (Spec spec : specs()) for (int npcId : spec.npcs) {
                    probe(spec.forNpc(npcId), npcId, player, kills, failures);
                    clues(spec, npcId, player, kills, failures);
                }
            } finally { channel.finishAndReleaseAll(); }
            return null;
        }).get(600, TimeUnit.SECONDS);
        if (!failures.isEmpty()) {
            for (String f : failures) System.out.println("FAIL: " + f);
            throw new AssertionError(failures.size() + " drop-rate check(s) failed; " + checks + " checks run");
        }
        System.out.println("PASS: " + checks + " drop-rate checks over " + kills + " kills per identity (production Native950NpcDrops.roll)");
    }

    static void probe(Spec spec, int npcId, Player player, int kills, List<String> failures) {
        NPC npc = NPC.createNative950(npcId, new WorldTile(3222, 3219, 0), 1);
        Map<Integer, Integer> seen = new HashMap<Integer, Integer>();
        int multiMain = 0, multiCharm = 0, bothWeapons = 0, badQuantity = 0, unexpectedKills = 0;
        Set<Integer> unexpected = new HashSet<Integer>();
        for (int k = 0; k < kills; k++) {
            List<Item> loot = Native950NpcDrops.roll(npc, player);
            Set<Integer> present = new HashSet<Integer>();
            int mains = 0, charms = 0; boolean odd = false;
            for (Item item : loot) {
                int id = item.getId();
                if (!spec.presence.containsKey(id) && !(CHARMS.contains(id) && spec.charmTotal < 0)) { unexpected.add(id); odd = true; continue; }
                present.add(id);
                if (spec.main.contains(id)) mains++;
                if (CHARMS.contains(id)) charms++;
                boolean ok = false;
                List<int[]> qs = spec.quantities.get(id);
                if (qs == null) ok = CHARMS.contains(id);
                else for (int[] q : qs) if (item.getAmount() >= q[0] && item.getAmount() <= q[1]) ok = true;
                if (!ok) badQuantity++;
            }
            if (odd) unexpectedKills++;
            if (mains > 1) multiMain++;
            if (charms > 1) multiCharm++;
            if (present.contains(1381) && present.contains(19830)) bothWeapons++;
            for (int id : present) seen.put(id, seen.containsKey(id) ? seen.get(id) + 1 : 1);
        }
        String who = spec.name + " " + npcId;
        StringBuilder line = new StringBuilder();
        check(failures, unexpected.isEmpty(), who + ": items not on the wiki page " + unexpected + " in " + unexpectedKills + " kills");
        check(failures, multiMain == 0, who + ": " + multiMain + " kills dropped more than one main-table stack (wiki: one main roll)");
        check(failures, multiCharm == 0, who + ": " + multiCharm + " kills dropped more than one charm (wiki Charms: one at a time)");
        check(failures, bothWeapons == 0, who + ": " + bothWeapons + " kills dropped both beginner weapons");
        check(failures, badQuantity == 0, who + ": " + badQuantity + " stacks with a quantity the page does not list");
        for (Map.Entry<Integer, Double> e : spec.presence.entrySet()) {
            int id = e.getKey(); double p = Math.min(1.0, e.getValue());
            int obs = seen.containsKey(id) ? seen.get(id) : 0;
            double mean = kills * p, sd = Math.sqrt(kills * p * (1 - p));
            boolean ok = p >= 1.0 ? obs == kills : Math.abs(obs - mean) <= 4.5 * sd + 1;
            check(failures, ok, who + ": item " + id + " dropped in " + obs + "/" + kills + " kills, wiki " + String.format("%.5f", p)
                    + " expects " + String.format("%.1f +/- %.1f", mean, 4.5 * sd));
            if (p >= 0.004 || p == 1.0) line.append(' ').append(id).append('=').append(obs);
        }
        System.out.println((failures.isEmpty() ? "PASS" : "....") + ": " + who + " (" + spec.citation + ") " + kills + " kills;" + line);
    }

    /**
     * The easy clue is dropped by Native950Clues' own death hook (soft cap 25): the same NPC dies {@code kills}
     * times on its real region, each clue floor item is cleared so the cap never binds, and the observed rate
     * must match the page's tertiary rate (0 when the page lists no easy clue).
     */
    static void clues(Spec spec, int npcId, Player player, int kills, List<String> failures) {
        WorldTile tile = new WorldTile(3222, 3219, 0);
        com.rs.game.World.getRegion(tile.getRegionId(), true);
        NPC npc = NPC.createNative950(npcId, tile, 1);
        com.rs.game.World.addNative950Npc(npc);
        com.rs.game.World.updateEntityRegion(npc);
        int got = 0;
        try {
            for (int k = 0; k < kills; k++) {
                npc.setHitpoints(1); Native950Clues.worldTick(); npc.setHitpoints(0);
                com.rs.game.item.floor.FloorItem clue = Native950Clues.onDeath(player, npc, bound -> java.util.concurrent.ThreadLocalRandom.current().nextInt(bound));
                if (clue != null) {
                    got++;
                    com.rs.game.World.getRegion(clue.getTile().getRegionId()).getGroundItemsSafe().removeIf(f -> f == clue);
                }
            }
        } finally { com.rs.game.World.removeNative950Npc(npc); Native950Clues.worldTick(); }
        double p = spec.clue, mean = kills * p, sd = Math.sqrt(kills * p * (1 - p));
        check(failures, p == 0 ? got == 0 : Math.abs(got - mean) <= 4.5 * sd + 1, spec.name + " " + npcId + ": " + got + "/" + kills
                + " easy clues, wiki " + String.format("%.5f", p) + " expects " + String.format("%.1f +/- %.1f", mean, 4.5 * sd));
        System.out.println("      " + spec.name + " " + npcId + ": sealed easy clue " + got + "/" + kills + " (wiki " + String.format("%.5f", p) + ")");
    }

    private static void check(List<String> failures, boolean ok, String message) { checks++; if (!ok) failures.add(message); }
    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
