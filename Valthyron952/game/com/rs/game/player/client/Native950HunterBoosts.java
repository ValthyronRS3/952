package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Worn Hunter modifiers from the current RS3 wiki (Hunter "Useful items", the outfit and item pages; fetched 26 Sep 2026
 * into temp/hunter/wiki):
 *
 * <ul>
 *   <li>Ring of Vitur: "+5% Hunter success chance".</li>
 *   <li>Desert / jungle / arctic trapper outfit (full set, pieces of those three may be mixed): "5% increase success
 *       chance while Hunting". Volcanic trapper outfit (all five volcanic pieces): "7% increase success chance", "10%
 *       chance of double loot (experience is also awarded for the extra catch)", "Can deploy an extra trap (maximum of
 *       6, doesn't increase limit of deadfall traps)".</li>
 *   <li>Hunter's outfit: "Each piece equipped grants 1% additional Hunter experience. Wearing the full set grants 6%".
 *       The trapper outfits apply it "if owned"; the complete trapper set inherits only owned base pieces in its
 *       Hunter's-outfit slot. Enhanced yaktwee stick: "2% extra experience in any Hunter activity" (stacks).</li>
 * </ul>
 * The wiki publishes no Hunter catch formula, so the success bonuses are added as percentage points to the port's
 * declared capture chance. Every id is checked against its 950 cache name before it counts.
 */
public final class Native950HunterBoosts {
    private Native950HunterBoosts() { }

    static final int RING_OF_VITUR = 59954, ENHANCED_YAKTWEE_STICK = 28084;
    static final int RING_OF_WHISPERS = 39431, HUNTER_CATALYST = 39434, COMBINED_CATALYST = 39437;
    /** head, chest, legguards, arms, boots for desert, jungle, arctic, volcanic. */
    static final int[][] TRAPPER = {{41008, 41009, 41010, 41011, 41012}, {41013, 41014, 41015, 41016, 41017},
            {41018, 41019, 41020, 41021, 41022}, {41023, 41024, 41025, 41026, 41027}};
    static final String[] TRAPPER_NAME = {"Desert", "Jungle", "Arctic", "Volcanic"};
    static final String[] TRAPPER_PART = {"head", "chest", "legguards", "arms", "boots"};
    /** Hunter's outfit headwear, chestpiece, legwear, gloves, boots (same slot order as the trapper parts). */
    static final int[] HUNTERS = {38821, 38820, 38819, 38818, 38817};
    static final String[] HUNTERS_NAME = {"Hunter's headwear", "Hunter's chestpiece", "Hunter's legwear", "Hunter's gloves", "Hunter's boots"};

    private static final Map<Integer, String> NAMES = new HashMap<>();
    static {
        NAMES.put(RING_OF_WHISPERS, "Ring of Whispers");
        NAMES.put(HUNTER_CATALYST, "Hunter's Catalyst fragment"); NAMES.put(COMBINED_CATALYST, "Combined Catalyst fragment");
        NAMES.put(RING_OF_VITUR, "Ring of Vitur"); NAMES.put(ENHANCED_YAKTWEE_STICK, "Enhanced yaktwee stick");
        for (int v = 0; v < 4; v++) for (int p = 0; p < 5; p++) NAMES.put(TRAPPER[v][p], TRAPPER_NAME[v] + " trapper " + TRAPPER_PART[p]);
        for (int i = 0; i < 5; i++) NAMES.put(HUNTERS[i], HUNTERS_NAME[i]);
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

    static boolean wearing(Player p, int id) {
        if (p == null || p.getEquipment() == null || !named(id)) return false;
        for (Item item : p.getEquipment().getItems().getItems()) if (item != null && item.getId() == id) return true;
        return false;
    }

    /** 0 none, 1 a full desert/jungle/arctic set (mixable), 2 the full volcanic set. */
    static int trapperSet(Player p) {
        boolean volcanic = true, basic = true;
        for (int part = 0; part < 5; part++) {
            if (!wearing(p, TRAPPER[3][part])) volcanic = false;
            boolean any = false;
            for (int v = 0; v < 3; v++) any |= wearing(p, TRAPPER[v][part]);
            if (!any) basic = false;
        }
        return volcanic ? 2 : basic ? 1 : 0;
    }

    /** Invisible levels improve catch rolls, never unlock a creature or increase the trap allowance. */
    public static int effectiveLevel(Player p) {
        return p.getSkills().getLevel(com.rs.game.player.Skills.HUNTER)
                + Native950FamiliarPassives.invisibleLevels(p, com.rs.game.player.Skills.HUNTER)
                + (wearing(p, RING_OF_WHISPERS) ? 3 : 0);
    }

    /** Hunter training / Combined Catalyst fragment: only these failed trap families are automatically reset. */
    static boolean catalystResets(Player p, Native950HunterCreatures.Trap trap) {
        switch (trap) {
            case SNARE: case BOX: case MAGIC_BOX: case TORTLE: case MARASAMAW: break;
            default: return false;
        }
        if (wearing(p, HUNTER_CATALYST) || wearing(p, COMBINED_CATALYST)) return true;
        return trapperSet(p) == 2 && (owns(p, HUNTER_CATALYST) || owns(p, COMBINED_CATALYST));
    }

    private static boolean owns(Player p, int id) {
        return p != null && named(id) && (wearing(p, id)
                || p.getInventory() != null && p.getInventory().containsItem(id, 1)
                || p.getBank() != null && p.getBank().containsItem(id, 1));
    }

    /** Percentage points added to a catch chance. */
    public static int successBonus(Player p) {
        int set = trapperSet(p);
        return (wearing(p, RING_OF_VITUR) ? 5 : 0) + (set == 2 ? 7 : set == 1 ? 5 : 0);
    }

    /** Extra traps beyond the level table (never for a deadfall). */
    public static int extraTraps(Player p) { return trapperSet(p) == 2 ? 1 : 0; }

    /** Volcanic trapper outfit: 10% chance of double loot, with experience for the extra catch. */
    public static boolean doubleLoot(Player p, int percentRoll) { return trapperSet(p) == 2 && percentRoll < 10; }

    /** Base outfit experience, inherited by a full trapper set only for owned pieces, plus yaktwee 2%. */
    public static int experiencePercent(Player p) {
        Native950SkillingOutfitHistory.recordWorn(p);
        boolean inherit = trapperSet(p) > 0;
        int pieces = 0;
        for (int slot = 0; slot < 5; slot++)
            if (wearing(p, HUNTERS[slot]) || (inherit && Native950SkillingOutfitHistory.wasOwned(p, HUNTERS[slot]))) pieces++;
        return pieces + (pieces == 5 ? 1 : 0) + (wearing(p, ENHANCED_YAKTWEE_STICK) ? 2 : 0);
    }

    public static double award(Player p,double base){return Native950ProductionGloves.award(p,com.rs.game.player.Skills.HUNTER,experience(p,base));}

    public static double experience(Player p, double base) { return base * (1.0 + experiencePercent(p) / 100.0); }
}
