package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.*;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS11 summoning: forager familiars ([[Forager]]: "Foragers can collect and hold up to 30 items before having a full
 * inventory ... they will drop whatever items they have collected when they disappear"; passive foragers "generate items
 * completely on their own the entire time" they are out). Items per familiar are the wiki's [[Forager]] table and each
 * familiar page; ids are checked by name in dumps/items.txt. The foraged items live in the familiar's carrying slots
 * (cache param 379 = 30 for every forager) and come back through its Withdraw option.
 *
 * <p>APPROX (wiki silent on every forage rate): each forager rolls once per minute (100 ticks) with a chance of
 * 1 in {@link Forager#meanMinutes}; the means come from the wiki's qualitative statements quoted per row.
 *
 * <p>Store restrictions ([[Beasts of Burden]]): a forager is not a beast of burden and accepts nothing from the player;
 * abyssal familiars "can only carry essence"; the jackalope carries only Archaeology soils; the nightmare muspah only
 * Divination memories and energy.
 */
final class Native950FamiliarForaging {
    private Native950FamiliarForaging() { }

    static IntUnaryOperator rolls = com.rs.utils.Utils::random;
    static final int ROLL_TICKS = 100;

    static final class Forager {
        final int pouch; final boolean whileFishing; final int meanMinutes; final int[][] items; final String source;
        Forager(int pouch, boolean whileFishing, int meanMinutes, String source, int[]... items) {
            this.pouch = pouch; this.whileFishing = whileFishing; this.meanMinutes = meanMinutes; this.items = items; this.source = source;
        }
        int total() { int t = 0; for (int[] row : items) t += row[1]; return t; }
    }

    /** {item, weight, fishingXpTimes10}. Weights are APPROX (wiki lists items only). */
    static final Map<Integer, Forager> FORAGERS = foragers();
    private static Map<Integer, Forager> foragers() {
        Map<Integer, Forager> m = new LinkedHashMap<Integer, Forager>();
        // Spirit spider: "a random chance to forage for red spider eggs on its own".
        put(m, new Forager(12059, false, 4, "Spirit spider", new int[] {223, 1, 0}));
        // Granite crab: "While the player is fishing ... raw cod, raw pike, seaweed, and oysters ... 5.5 Fishing experience is granted for each fish (cod or pike)".
        put(m, new Forager(12009, true, 3, "Granite crab", new int[] {341, 35, 55}, new int[] {349, 35, 55}, new int[] {401, 20, 0}, new int[] {407, 10, 0}));
        // Beaver: "regular logs up to yew logs, as well as regular planks and oak planks".
        put(m, new Forager(12021, false, 3, "Beaver", new int[] {1511, 30, 0}, new int[] {1521, 25, 0}, new int[] {1519, 20, 0},
                new int[] {1517, 10, 0}, new int[] {1515, 5, 0}, new int[] {960, 7, 0}, new int[] {8778, 3, 0}));
        // Void ravager: "Clay, iron ore, silver ore, coal, gold ore and mithril ore".
        put(m, new Forager(12818, false, 3, "Void ravager", new int[] {434, 25, 0}, new int[] {440, 25, 0}, new int[] {442, 10, 0},
                new int[] {453, 20, 0}, new int[] {444, 10, 0}, new int[] {447, 10, 0}));
        // Macaw: herbs, "rarely spawns more than 1 herb per pouch" (32 minutes) -> one in 30 minutes.
        put(m, new Forager(12071, false, 30, "Macaw", new int[] {199, 30, 0}, new int[] {201, 25, 0}, new int[] {203, 20, 0},
                new int[] {205, 15, 0}, new int[] {211, 5, 0}, new int[] {207, 5, 0}));
        // Evil turnip: "2/3 evil turnips"; "these are infrequent".
        put(m, new Forager(12051, false, 10, "Evil turnip (familiar)", new int[] {12136, 1, 0}));
        // The seven spirit cockatrice variants: "Forages Cockatrice eggs".
        for (int pouch : new int[] {12095, 12097, 12099, 12101, 12103, 12105, 12107})
            put(m, new Forager(pouch, false, 5, "Spirit cockatrice", new int[] {12109, 1, 0}));
        // Magpie: "uncut gems and rings (both enchanted and unenchanted) ... from sapphire to diamond".
        put(m, new Forager(12041, false, 5, "Magpie", new int[] {1623, 25, 0}, new int[] {1621, 20, 0}, new int[] {1619, 15, 0}, new int[] {1617, 5, 0},
                new int[] {1637, 10, 0}, new int[] {1639, 8, 0}, new int[] {1641, 6, 0}, new int[] {1643, 3, 0},
                new int[] {2550, 4, 0}, new int[] {2568, 2, 0}, new int[] {2570, 2, 0}));
        // Ibis: "While the player is fishing, the Ibis will forage raw tuna and raw swordfish ... Each time the ibis catches a swordfish, players gain 10 Fishing experience."
        put(m, new Forager(12531, true, 3, "Ibis", new int[] {359, 60, 0}, new int[] {371, 40, 100}));
        // Stranger plant: "a random chance to forage for strange fruit".
        put(m, new Forager(12045, false, 5, "Stranger plant", new int[] {464, 1, 0}));
        // Fruit bat (passive): "Strawberries, watermelons, pineapples, papayas, coconuts, strawberry seeds, and watermelon seeds".
        put(m, new Forager(12033, false, 2, "Fruit bat", new int[] {5504, 25, 0}, new int[] {5982, 15, 0}, new int[] {2114, 15, 0},
                new int[] {5972, 15, 0}, new int[] {5974, 15, 0}, new int[] {5323, 8, 0}, new int[] {5321, 7, 0}));
        // Granite lobster: "forage for raw swordfish and raw sharks ... 10 experience for each swordfish and 11 experience for each shark".
        put(m, new Forager(12069, true, 3, "Granite lobster", new int[] {371, 50, 100}, new int[] {383, 50, 110}));
        // Giant ent: "a random chance to forage for oak logs".
        put(m, new Forager(12013, false, 3, "Giant ent", new int[] {1521, 1, 0}));
        // Compost mound: "Compost, supercompost" (Generate Compost's 10% supercompost chance reused; seeds not built).
        put(m, new Forager(12091, false, 5, "Compost mound", new int[] {6032, 90, 0}, new int[] {6034, 10, 0}));
        return Collections.unmodifiableMap(m);
    }
    private static void put(Map<Integer, Forager> m, Forager f) { if (m.put(f.pouch, f) != null) throw new IllegalStateException("Duplicate forager " + f.pouch); }

    static final int JACKALOPE = 60472, MUSPAH = 31328;
    static final int[] SOILS = {49517, 49519, 49521, 49523, 49525, 50696};

    /** Extra carrying restrictions on top of the ordinary beast-of-burden checks; null when the item may be stored. */
    static String storeRefusal(Native950Familiars.Profile f, int id) {
        if (f == null) return null;
        if (Native950FamiliarStorage.abyssalPouch(f.pouchId)) {
            for (int essence : Native950FamiliarStorage.ESSENCE) if (essence == id) return null;
            return "Your abyssal familiar will only carry essence.";
        }
        if (f.pouchId == JACKALOPE) {
            for (int soil : SOILS) if (soil == id) return null;
            return "Your jackalope will only carry Archaeology soil.";
        }
        if (f.pouchId == MUSPAH) {
            if (id >= 29313 && id <= 29324 || id == 31312 || id >= 29384 && id <= 29406) return null;
            return "Your nightmare muspah will only carry divine memories and energy.";
        }
        if (!f.isBeastOfBurden()) return "Your familiar only carries what it forages itself.";
        return null;
    }

    private static final Object KEY = new Object();
    static final class State { int ticks; }
    private static State state(Player p) {
        Object found = p.getTemporaryAttributtes().get(KEY);
        if (found instanceof State) return (State) found;
        State made = new State(); p.getTemporaryAttributtes().put(KEY, made); return made;
    }

    static boolean fishing(Player p) {
        return p.getActionManager() != null && p.getActionManager().getAction() instanceof com.rs.game.player.actions.Fishing;
    }

    /** One world tick while the familiar is out and beside its owner (called from the familiar lifecycle). */
    static void tick(Player p, Native950Familiars.Profile f) {
        Forager forager = f == null ? null : FORAGERS.get(f.pouchId);
        if (forager == null) return;
        if (forager.whileFishing && !fishing(p)) return;
        State s = state(p);
        if (++s.ticks < ROLL_TICKS) return;
        s.ticks = 0;
        if (Native950FamiliarStorage.used(p) >= Native950FamiliarStorage.capacity(p)) return;
        if (rolls.applyAsInt(forager.meanMinutes) != 0) return;
        int roll = rolls.applyAsInt(forager.total());
        for (int[] row : forager.items) {
            if (roll >= row[1]) { roll -= row[1]; continue; }
            if (Native950FamiliarStorage.forage(p, row[0], 1) == 1 && row[2] > 0) p.getSkills().addXp(Skills.FISHING, row[2] / 10.0);
            return;
        }
    }

    /** Resets the per-familiar clock when a familiar is summoned or dismissed. */
    static void reset(Player p) { if (p != null) p.getTemporaryAttributtes().remove(KEY); }
}
