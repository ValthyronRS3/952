package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Worn Mining modifiers from the current RS3 wiki (Mining, "Mining boosts and bonuses / Equipment, items, and other
 * boosts", and the item pages; fetched 26 Sep 2026 into temp/mining/wiki):
 *
 * <ul>
 *   <li>Golden mining suit: 1% Mining experience per piece and 1% more for all five (6%); a Varrock armour counts as
 *       the top ("The Varrock platebody is now correctly considered a part of the Golden mining suit set").</li>
 *   <li>Varrock armour 1-4: +4% double ore on copper/tin/iron/coal, +3% mithril/adamantite/luminite (2+), +2%
 *       runite/orichalcite/drakolith/necrite/phasmatite (3+), +1% banite/light and dark animica (4). The "medium New
 *       Varrock tasks" doubling needs an achievement system this port lacks.</li>
 *   <li>All matching golem outfits: +5% critical swing chance; full magic also adds +1 rockertunity multiplier.
 *       Earned golden-suit / Varrock inheritance uses persistent wear history and retained golden clothing.</li>
 *   <li>Tagga's corehammer: +10% critical chance and +35 critical damage.</li>
 *   <li>Ring of Whispers: +3 Mining damage per swing. Brooch of the Gods: +1 rockertunity multiplier.</li>
 *   <li>Amulet of glory: +1% geode chance. Collector's insignia: +2% charged / +1% uncharged.</li>
 *   <li>Ring of Wealth and higher luck rings: metamorphic geode instead of igneous 2% instead of 1%.</li>
 * </ul>
 * Every id is checked against its 950 cache name before it counts.
 */
public final class Native950MiningBoosts {
    private Native950MiningBoosts() { }

    static final int TAGGAS_COREHAMMER = 52242, RING_OF_WHISPERS = 39431, BROOCH_OF_THE_GODS = 50462, COLLECTORS_INSIGNIA = 31924;
    /** Golden mining helmet (two ids), top, trousers, gloves, boots. */
    static final int[][] GOLDEN = {{20789, 20792}, {20791}, {20790}, {20787}, {20788}};
    /** Varrock armour ids by tier (1-4); the second set are the later-issued copies of the same armour. */
    static final int[][] VARROCK = {{11756, 42485}, {11757, 42486}, {11758, 42487}, {19757, 42488}};
    static final int[][] GOLEM = {{31575,31576,31577,31578,31579},{31580,31581,31582,31583,31584},
            {31585,31586,31587,31588,31589},{31590,31591,31592,31593,31594}};
    static final int[] MAGIC_GOLEM = GOLEM[3];
    static final int[] GLORY = {1704, 1706, 1708, 1710, 1712, 8283, 10354, 10356, 10358, 10360, 10362, 10719, 41067, 62111};
    static final int[] LUCK_RINGS = {2572, 20653, 20655, 20657, 20659, 41069, 39808, 44558, 39812, 39814, 47831};

    private static final Map<Integer, String> NAMES = new HashMap<>();
    static {
        NAMES.put(TAGGAS_COREHAMMER, "Tagga's corehammer"); NAMES.put(RING_OF_WHISPERS, "Ring of Whispers");
        NAMES.put(BROOCH_OF_THE_GODS, "Brooch of the Gods"); NAMES.put(COLLECTORS_INSIGNIA, "Collector's insignia");
        String[] golden = {"Golden mining helmet", "Golden mining top", "Golden mining trousers", "Golden mining gloves", "Golden mining boots"};
        for (int i = 0; i < GOLDEN.length; i++) for (int id : GOLDEN[i]) NAMES.put(id, golden[i]);
        for (int t = 0; t < 4; t++) for (int id : VARROCK[t]) NAMES.put(id, "Varrock armour " + (t + 1));
        String[] golem = {"Magic golem head", "Magic golem torso", "Magic golem legs", "Magic golem gloves", "Magic golem boots"};
        for (int v = 0; v < 4; v++) for (int i = 0; i < 5; i++)
            NAMES.put(GOLEM[v][i], golem[i].replace("Magic", new String[]{"Sapphire","Emerald","Ruby","Magic"}[v]));
        for (int id : GLORY) NAMES.put(id, "Amulet of glory*");
        String[] rings = {"Ring of Wealth*", "Ring of Wealth*", "Ring of Wealth*", "Ring of Wealth*", "Ring of Wealth*", "Ring of Wealth*",
                "Ring of Fortune", "Ring of fortune (i)", "Luck of the Dwarves", "Hazelmere's signet ring", "Hazelmere's signet ring"};
        for (int i = 0; i < LUCK_RINGS.length; i++) NAMES.put(LUCK_RINGS[i], rings[i]);
    }
    private static final Map<Integer, Boolean> CHECKED = new HashMap<>();

    /** The id is still the named item; a trailing '*' accepts any charge suffix of that name. */
    static synchronized boolean named(int id) {
        Boolean known = CHECKED.get(id);
        if (known != null) return known;
        String expected = NAMES.get(id);
        boolean ok = false;
        try {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            String name = d == null ? null : d.getName();
            ok = expected != null && name != null && (expected.endsWith("*")
                    ? name.startsWith(expected.substring(0, expected.length() - 1)) : expected.equals(name));
        } catch (RuntimeException unavailable) { ok = false; }
        CHECKED.put(id, ok);
        return ok;
    }

    static java.util.List<Integer> drifted() {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        for (int id : new java.util.TreeSet<>(NAMES.keySet())) if (!named(id)) out.add(id);
        return out;
    }

    static Item worn(Player p, int id) {
        if (p == null || p.getEquipment() == null || !named(id)) return null;
        for (Item item : p.getEquipment().getItems().getItems()) if (item != null && item.getId() == id) return item;
        return null;
    }

    static boolean wearing(Player p, int... ids) { for (int id : ids) if (worn(p, id) != null) return true; return false; }

    /** Highest Varrock armour tier worn (0 = none). */
    static int varrockTier(Player p) {
        for (int t = 3; t >= 0; t--) if (wearing(p, VARROCK[t])) return t + 1;
        return 0;
    }

    /** A matching base golem set accepts magic pieces, but two different base colours never combine. */
    static int golemSet(Player p) {
        int base = -1;
        boolean magic = true;
        for (int part = 0; part < 5; part++) {
            int variant = -1;
            for (int v = 0; v < 4; v++) if (wearing(p,GOLEM[v][part])) { variant = v; break; }
            if (variant < 0) return 0;
            if (variant == 3) continue;
            magic = false;
            if (base >= 0 && base != variant) return 0;
            base = variant;
        }
        return magic ? 2 : 1;
    }
    static boolean magicGolem(Player p) { return golemSet(p) == 2; }
    private static boolean owns(Player p, int... ids) {
        if (p == null) return false;
        for (int id : ids) if (named(id) && (wearing(p,id)
                || p.getInventory() != null && p.getInventory().containsItem(id,1)
                || p.getBank() != null && p.getBank().containsItem(id,1))) return true;
        return false;
    }
    /** Golden suit retained in backpack/bank: destroyed pieces cannot keep the golem XP bonus. */
    private static int retainedGoldenPercent(Player p) {
        int count = 0;
        for (int[] ids : GOLDEN) if (owns(p,ids)) count++;
        return count + (count == 5 ? 1 : 0);
    }
    /** Golden mining suit experience in whole percent (0-6), including earned golem inheritance. */
    public static int experiencePercent(Player p) {
        Native950SkillingOutfitHistory.recordWorn(p);
        int pieces = 0;
        for (int slot = 0; slot < GOLDEN.length; slot++) {
            boolean on = wearing(p, GOLDEN[slot]);
            if (slot == 1 && !on) on = varrockTier(p) > 0;
            if (on) pieces++;
        }
        int direct = pieces + (pieces == 5 ? 1 : 0);
        if (golemSet(p) == 0) return direct;
        return Math.max(direct,Math.min(Native950SkillingOutfitHistory.goldenPeak(p),retainedGoldenPercent(p)));
    }
    /** Extra double-ore percent from Varrock armour for this rock family. */
    public static int doubleOrePercent(Player p, String rockKey) {
        Native950SkillingOutfitHistory.recordWorn(p);
        int tier = varrockTier(p);
        if (golemSet(p) > 0) tier = Math.max(tier,Native950SkillingOutfitHistory.varrockTier(p));
        if (tier == 0 || rockKey == null) return 0;
        switch (rockKey) {
            case "copper": case "tin": case "iron": case "coal": return 4;
            case "mithril": case "adamantite": case "luminite": return tier >= 2 ? 3 : 0;
            case "runite": case "orichalcite": case "drakolith": case "necrite": case "phasmatite": return tier >= 3 ? 2 : 0;
            case "banite": case "light_animica": case "dark_animica": return tier >= 4 ? 1 : 0;
            default: return 0;
        }
    }

    /** Added critical swing chance (0.05 golem outfit, 0.10 corehammer). */
    public static double criticalChance(Player p) {
        return (golemSet(p) > 0 ? 0.05 : 0) + (wearing(p, TAGGAS_COREHAMMER) ? 0.10 : 0);
    }

    public static int criticalDamage(Player p) { return wearing(p, TAGGAS_COREHAMMER) ? 35 : 0; }

    public static int swingDamage(Player p) { return (wearing(p, RING_OF_WHISPERS) ? 3 : 0) + Native950FamiliarPassives.miningDamage(p); } // SKILLS11 summoning: familiar Mining damage

    public static int rockertunityBonus(Player p) {
        return (magicGolem(p) ? 1 : 0) + (wearing(p, BROOCH_OF_THE_GODS) ? 1 : 0);
    }

    /** Added geode percent: glory +1, collector's insignia +2 charged / +1 uncharged. */
    public static int geodePercent(Player p) {
        int bonus = wearing(p, GLORY) ? 1 : 0;
        bonus += Native950CollectorsInsignia.geodePercent(p);
        return bonus;
    }

    /** Percent of igneous geodes replaced by metamorphic ones: 2 with a luck ring, else 1. */
    public static double metamorphicPercent(Player p) { return 1D + 0.5D * Native950SerenSpirit.luckTier(p); } // Wiki Luck: tiers0..4 give1%,1.5%,2%,2.5%,3%.
}
