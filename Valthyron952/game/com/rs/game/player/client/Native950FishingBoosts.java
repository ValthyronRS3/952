package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Fishing modifiers from the current RS3 wiki (Fishing "Mechanics / Buffs" and the outfit pages; fetched 26 Sep 2026
 * into temp/fishing/wiki). The tool multipliers (rod-o-matics, crystal rod, dragon harpoon, Tavia's rod) and the
 * Fishing cape perk already live in {@link Native950FishingTables} / {@link Native950SkillcapeBoost}.
 *
 * <ul>
 *   <li>Shark, tiger shark and burnt shark outfits (full set, upgraded pieces may replace one matching base set): high chance x1.05; the full fury
 *       shark outfit x1.07, plus "+10% chance to catch an extra fish", with Fishing experience for the extra catch
 *       and "A 50-60% chance to save bait on each catch".</li>
 *   <li>Familiars: granite crab x1.01 and 1 invisible level, ibis x1.02 and 3, granite lobster x1.03 and 4.</li>
 *   <li>Ring of Whispers: +3 invisible Fishing levels (Ring of Whispers page; Fishing "Additions").</li>
 *   <li>Invisible levels add {@code floor(boost * floor(10 * (high - low) / 98) / 10)} to both chances, after the
 *       multipliers.</li>
 *   <li>Fishing outfit: 1% experience per piece (hat, jacket, waders, boots) and 1% for the set (5%); the shark outfits
 *       inherit it only after the matching base piece has been worn and recorded in the character checkpoint.</li>
 * </ul>
 * Every item id is checked against its 950 cache name before it counts.
 */
public final class Native950FishingBoosts {
    private Native950FishingBoosts() { }

    static final int RING_OF_WHISPERS = 39431, SHARK_TOOTH_NECKLACE = 21526;
    static final int GRANITE_CRAB = 6796, IBIS = 6991, GRANITE_LOBSTER = 6849;
    /** head, body, legs, hands, feet for shark, tiger shark, burnt shark, fury shark. */
    static final int[][] SHARK = {{34200, 34201, 34202, 34203, 34204}, {34205, 34206, 34207, 34208, 34209},
            {34210, 34211, 34212, 34213, 34214}, {34215, 34216, 34217, 34218, 34219}};
    static final String[] SHARK_NAME = {"Shark", "Tiger shark", "Burnt shark", "Fury shark"};
    static final String[] SHARK_PART = {"head", "body", "legs", "hands", "feet"};
    /** Fishing outfit hat, jacket, waders, boots (two id sets); the shark part standing in for each. */
    static final int[][] OUTFIT = {{24423, 24427}, {24424, 24428}, {24425, 24429}, {24426, 24430}};
    static final String[] OUTFIT_NAME = {"Fishing hat", "Fishing jacket", "Fishing waders", "Fishing boots"};
    static final int[] SHARK_FOR_OUTFIT = {0, 1, 2, 4};

    private static final Map<Integer, String> NAMES = new HashMap<>();
    static {
        NAMES.put(RING_OF_WHISPERS, "Ring of Whispers");
        NAMES.put(SHARK_TOOTH_NECKLACE, "Shark's tooth necklace");
        for (int v = 0; v < 4; v++) for (int p = 0; p < 5; p++) NAMES.put(SHARK[v][p], SHARK_NAME[v] + " " + SHARK_PART[p]);
        for (int s = 0; s < 4; s++) for (int id : OUTFIT[s]) NAMES.put(id, OUTFIT_NAME[s]);
    }
    private static final Map<Integer, Boolean> CHECKED = new HashMap<>();

    static synchronized boolean named(int id) {
        Boolean known = CHECKED.get(id);
        if (known != null) return known;
        boolean ok = false;
        try {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            ok = d != null && NAMES.get(id) != null && NAMES.get(id).equals(d.getName());
        } catch (RuntimeException unavailable) { ok = false; }
        CHECKED.put(id, ok);
        return ok;
    }

    static java.util.List<Integer> drifted() {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        for (int id : new java.util.TreeSet<>(NAMES.keySet())) if (!named(id)) out.add(id);
        return out;
    }

    static boolean wearing(Player p, int... ids) {
        if (p == null || p.getEquipment() == null) return false;
        for (Item item : p.getEquipment().getItems().getItems())
            if (item != null) for (int id : ids) if (item.getId() == id && named(id)) return true;
        return false;
    }

    /** 0 none, 1 one matching base set with optional fury pieces, 2 the full fury set. */
    static int sharkSet(Player p) {
        int variant = -1;
        boolean fury = true;
        for (int part = 0; part < 5; part++) {
            int worn = -1;
            for (int v = 0; v < 4; v++) if (wearing(p, SHARK[v][part])) { worn = v; break; }
            if (worn < 0) return 0;
            if (worn == 3) continue;
            fury = false;
            if (variant >= 0 && variant != worn) return 0;
            variant = worn;
        }
        return fury ? 2 : 1;
    }
    static int familiar(Player p) {
        NPC npc = Native950Familiars.activeNpc(p);
        return npc == null || npc.hasFinished() ? -1 : npc.getId();
    }

    /** High-chance multipliers in 1/1000 (outfit, familiar), applied after the tool's, each followed by a floor. */
    static int[] highMultipliers(Player p) {
        int set = sharkSet(p), fam = familiar(p);
        int[] out = new int[3]; int n = 0;
        if (set == 2) out[n++] = 1070; else if (set == 1) out[n++] = 1050;
        if (Native950HerbloreJuju.perfectFishing(p)) out[n++] = Native950HerbloreJuju.PERFECT_FISHING_MULTIPLIER; // SKILLS11 herblore: perfect juju fishing +10%
        if (fam == GRANITE_CRAB) out[n++] = 1010; else if (fam == IBIS) out[n++] = 1020; else if (fam == GRANITE_LOBSTER) out[n++] = 1030;
        return java.util.Arrays.copyOf(out, n);
    }

    static int invisibleLevels(Player p) {
        int fam = familiar(p);
        int levels = fam == GRANITE_CRAB ? 1 : fam == IBIS ? 3 : fam == GRANITE_LOBSTER ? 4 : 0;
        return levels + (wearing(p, RING_OF_WHISPERS) ? 3 : 0);
    }

    /** {low, high} after the tool multiplier, the other multipliers and the invisible-level addition. */
    public static int[] chances(Player p, int low, int high, double toolBonus) { return chances(p, low, high, toolBonus, null); } /** SKILLS15 fishing: plus Native950FishingSkills15.multipliers for this spot (skillchompa 1.01-1.05, Deep Sea Fishing catch rate 1.1, swift/calm sailfish). Fishing#Buffs: "Order of boosts does matter, but only slightly (and we haven't had confirmation of order)" - APPROX order: tool, outfit, juju, familiar, skillchompa, Deep Sea Fishing, spot. */ public static int[] chances(Player p, int low, int high, double toolBonus, Native950FishingTables.Spot spot) {
        long h = toolBonus == 1.0 ? high : (long) Math.floor(high * toolBonus);
        for (int m : highMultipliers(p)) h = Math.floorDiv(h * m, 1000L); if (spot != null) for (int m : Native950FishingSkills15.multipliers(p, spot)) h = Math.floorDiv(h * m, 1000L);
        long l = low;
        int levels = invisibleLevels(p);
        if (levels > 0) {
            long buff = Math.floorDiv(levels * Math.floorDiv(10L * (h - l), 98L), 10L);
            l += buff; h += buff;
        }
        return new int[]{(int) l, (int) h};
    }

    /** Shark's tooth necklace increases base XP, before outfit bonuses and Invention item XP. */
    public static double baseExperience(Player p,int fish,double xp) {
        return (fish==383 || fish==19947 || fish==34727 || fish==37768) && wearing(p,SHARK_TOOTH_NECKLACE) ? xp*1.05 : xp;
    }

    /** Fishing outfit experience in whole percent (0-5). */
    public static int experiencePercent(Player p) {
        Native950SkillingOutfitHistory.recordWorn(p);
        int pieces = 0;
        for (int slot = 0; slot < 4; slot++) {
            boolean on = wearing(p, OUTFIT[slot]);
            if (Native950SkillingOutfitHistory.wasWorn(p, OUTFIT[slot][0]))
                for (int v = 0; v < 4 && !on; v++) on = wearing(p, SHARK[v][SHARK_FOR_OUTFIT[slot]]);
            if (on) pieces++;
        }
        return pieces + (pieces == 4 ? 1 : 0);
    }

    public static boolean furyExtraFish(Player p, double roll) { return sharkSet(p) == 2 && roll < 0.10; }

    /** "A 50-60% chance to save bait": the chance itself is drawn uniformly from 50-60% each catch. */
    public static boolean furySavesBait(Player p, double chanceRoll, double roll) {
        return sharkSet(p) == 2 && roll < 0.50 + 0.10 * chanceRoll;
    }
}
