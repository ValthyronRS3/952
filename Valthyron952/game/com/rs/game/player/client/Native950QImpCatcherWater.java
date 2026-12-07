package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Imp Catcher's bowl of hot water (Quick guide: "filling a bowl at a water source, then using it on a Cooking range ...
 * You may also light a fire and use a bowl of water on it"). Before this quest the 950 port routed neither step: a bowl
 * used on a water source or a bowl of water used on a range answered "has not been ported yet" (only vials fill,
 * {@link Native950HerbloreWater}; the cooking table has no bowl rows). This helper routes exactly those two uses through
 * the port's ordinary production loop ({@link Native950ProductionAction}), with the cache's own conversion records:
 * <ul>
 *   <li>{@code Bowl of water} (1921): Cooking-category record (param 2640 = 16), input {@code Bowl} (2655 = 1923), level
 *       from 2645, no experience (no 2697). Wiki "Bowl of water": water source, Cooking 1, 0 XP, 3 ticks.</li>
 *   <li>{@code Bowl of hot water} (4456): Cooking-category record, input {@code Bowl of water} (2655 = 1921), level from
 *       2645, no experience. Wiki "Bowl of hot water": range or fire, Cooking 1, 0 XP, 4 ticks. The animation is the one
 *       every range/fire recipe of this port plays (sequence 897, {@code Native950Cooking}).</li>
 * </ul>
 * Water sources are the port's pinned census ({@link Native950HerbloreWater#isSource}); heat is anything the cooking
 * router cooks on ({@link Native950Cooking#isCookingObject}: every range, oven and fire, and every player-lit fire), the
 * Lumbridge Castle range keeping Cook's Assistant's gate ({@link Native950CooksAssistant#mayUseStation}). The quest hooks
 * are indexed by object id, so {@link #HEAT_STATIONS} is the whole-cache census of the definitions that predicate accepts
 * (tools/quests100/imp-catcher/ImpCatcherHeatCensusProbe.java, 260 ids, pinned in quest-7-950.properties and re-checked
 * by {@link #verify}). APPROXIMATED: retail opens a Make-X for these; here
 * every bowl in the backpack is processed one after another, like the production loop's "all" choice.
 */
final class Native950QImpCatcherWater {
    /**
     * Every object definition in the 950 cache that {@link Native950Cooking#isCookingObject} accepts (named, not a multiloc,
     * a Cook / Cook-at / Cook-on option): 41 Range, 110 Cooking range (lit), 35 Fire, 10 Bonfire, 9 Oven ... (the census
     * probe prints the name histogram). Includes 114 (Lumbridge Castle), 45319 (south-east Lumbridge house), 24283/24284
     * (Varrock) and 76295.
     */
    static final int[] HEAT_STATIONS = {
            114, 2724, 2725, 2726, 2727, 2728, 2732, 4265, 4266, 4267, 4766, 5275, 5499, 8712, 9072, 9374, 9439, 9682, 10377, 10433,
            11404, 11405, 11406, 12269, 12286, 14919, 16702, 16703, 17131, 20000, 20001, 21285, 21302, 22713, 22714, 24283, 24284, 24313, 25465, 25730,
            27297, 28486, 29139, 32099, 33498, 33500, 34495, 34546, 34565, 36973, 37629, 40110, 40195, 41264, 43081, 43897, 43898, 44078, 45319, 49035,
            49940, 49941, 49942, 49943, 49944, 49945, 49946, 49947, 49948, 49949, 49961, 49962, 49963, 49964, 49965, 49966, 49967, 49968, 49969, 49970,
            49982, 49983, 49984, 49985, 49986, 49987, 49988, 49989, 49990, 49991, 50003, 50004, 50005, 50006, 50007, 50008, 50009, 50010, 50011, 50012,
            50024, 50025, 50026, 50027, 50028, 50029, 50030, 50031, 50032, 50033, 52576, 53295, 53296, 53297, 53298, 53299, 53300, 53301, 53302, 53303,
            53304, 53316, 53317, 53318, 53319, 53320, 53321, 53322, 53323, 53324, 53325, 53337, 53338, 53339, 53340, 53341, 53342, 53343, 53344, 53345,
            53346, 53358, 53359, 53360, 53361, 53362, 53363, 53364, 53365, 53366, 53367, 53834, 53835, 53836, 53837, 53838, 53839, 53840, 53841, 53842,
            53843, 55657, 55658, 55659, 55660, 55661, 55662, 55663, 55664, 55665, 55666, 56552, 56553, 56554, 56555, 56556, 56557, 56558, 56559, 56560,
            56561, 61333, 63209, 65602, 65844, 66892, 67057, 67058, 67059, 67060, 67061, 67635, 67992, 69020, 70855, 71899, 73286, 73485, 76295, 77906,
            79168, 81736, 81737, 81738, 81739, 81740, 81741, 81742, 81743, 85656, 89768, 91162, 91260, 94064, 99813, 100197, 100372, 100629, 100630, 102521,
            103705, 104003, 104004, 104440, 107867, 107910, 107960, 108014, 110269, 110270, 110271, 110272, 110273, 110274, 110275, 110276, 110277, 110278, 110279, 110280,
            110944, 114163, 114188, 114249, 119469, 125205, 126486, 129134, 129757, 132110, 134321, 136195, 136974, 136975, 138101, 138102, 138103, 138104, 138105, 138106
    };
    static final int COOKING_ANIMATION = 897;
    private static Native950Production.Recipe fill, heat;
    private static Object store;
    private Native950QImpCatcherWater() { }

    /** The object ids the module must list: its bead piles, every pinned water source, every cooking station and every player-lit fire. */
    static int[] objectIds(int[] beadLocs) {
        Set<Integer> ids = new LinkedHashSet<>();
        for (int id : beadLocs) ids.add(id);
        // the water-source census is another stream's table: if it cannot load, the bead piles must still be indexed
        try { for (Native950HerbloreWater.Source s : Native950HerbloreWater.sources()) ids.add(s.id); }
        catch (RuntimeException missingCensus) { System.err.println("[Valthyron952] Imp Catcher: no water-source census, bowls cannot be filled: " + missingCensus); }
        for (int id : HEAT_STATIONS) ids.add(id);
        for (com.rs.game.player.actions.firemaking.defs.Log log : com.rs.game.player.actions.firemaking.defs.Log.VALUES) ids.add(log.getFireId());
        int[] out = new int[ids.size()]; int i = 0;
        for (int id : ids) out[i++] = id;
        return out;
    }

    static boolean waterSource(WorldObject o) { return Native950HerbloreWater.isSource(o); }
    /** The cooking router's own predicate: a bowl of water heats wherever raw food would cook. */
    static boolean heatSource(WorldObject o) { return o != null && Native950Cooking.isCookingObject(o); }
    /**
     * Round 2: filling and heating a bowl are general skilling, not quest steps, and the quest hooks are consulted before
     * the skilling modes (Native950Interactions.itemOnObjectMode: the quest mode ahead of the water-source mode 12 and the
     * cooking mode 1). So this helper claims a use only while the skilling layer itself does not route it: the moment a
     * bowl row lands beside the vial ({@link Native950HerbloreWater#acceptsItem}) or a bowl-of-water row in the cooking
     * table ({@link Native950Cooking#supportsRaw}), the helper steps aside by itself (and can then be deleted).
     * Package-visible so the acceptance can prove the yield through a real encrypted use.
     */
    static java.util.function.BiPredicate<WorldObject, Integer> skilling = Native950QImpCatcherWater::skillingRoutes;
    static boolean skillingRoutes(WorldObject o, Integer itemId) {
        try {
            return itemId == Native950QImpCatcher.BOWL && Native950HerbloreWater.acceptsItem(o, itemId)
                    || itemId == Native950QImpCatcher.BOWL_OF_WATER && heatSource(o) && Native950Cooking.supportsRaw(itemId);
        } catch (RuntimeException missingTable) { return false; }   // a table that cannot load routes nothing
    }
    static boolean accepts(Player p, WorldObject o, int itemId) {
        return (itemId == Native950QImpCatcher.BOWL && waterSource(o) || itemId == Native950QImpCatcher.BOWL_OF_WATER && heatSource(o))
                && !skilling.test(o, itemId);
    }

    static void use(Player p, WorldObject o, int slot, int itemId) {
        if (p == null || !accepts(p, o, itemId) || !Native950Mining.inReach(p, o)) return;
        Item held = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return;
        boolean filling = itemId == Native950QImpCatcher.BOWL;
        if (!filling && !Native950CooksAssistant.mayUseStation(p, o)) { p.sendMessage(Native950CooksAssistant.STATION_REFUSAL); return; }
        Native950Production.Recipe recipe = filling ? fill() : heat();
        if (recipe == null) { p.sendMessage("That cannot be made here right now."); return; }
        int amount = p.getInventory().getAmountOf(itemId);
        if (amount < 1) return;
        p.getActionManager().setAction(new Native950ProductionAction(recipe, Math.min(amount, 28)) {
            @Override protected boolean environment(Player player) {
                return Native950QuestReach.current(o) && Native950Mining.inReach(player, o) && (filling ? waterSource(o) : heatSource(o));
            }
        });
    }

    static synchronized Native950Production.Recipe fill() { load(); return fill; }
    static synchronized Native950Production.Recipe heat() { load(); return heat; }
    private static void load() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly() || store == Cache.STORE) return;
        store = Cache.STORE;
        fill = record(Native950QImpCatcher.BOWL_OF_WATER, Native950QImpCatcher.BOWL, -1, 2);
        heat = record(Native950QImpCatcher.HOT_WATER, Native950QImpCatcher.BOWL_OF_WATER, COOKING_ANIMATION, 3);
    }
    /** One cache conversion record: product {@code product} from one {@code input}; the delay makes 3 (fill) / 4 (heat) ticks per bowl. */
    private static Native950Production.Recipe record(int product, int input, int animation, int delay) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(product);
        if (d.getCSOpcode(2640, 0) != 16 || d.getCSOpcode(2655, 0) != input || d.getCSOpcode(2665, 0) != 1 || d.getCSOpcode(2697, 0) != 0) return null;
        int level = d.getCSOpcode(2645, 0);
        if (level < 1 || level > 120) return null;
        String label = product == Native950QImpCatcher.HOT_WATER ? "Heat the bowl of water" : "Fill the bowl with water";
        return new Native950Production.Recipe(label, Skills.COOKING, level, 0, animation, delay, new Item[]{new Item(input, 1)}, new Item[]{new Item(product, 1)});
    }

    /** Part of the module's verifyMore: both records still read as documented, and every listed station still cooks. */
    static void verify() {
        if (fill() == null || heat() == null || fill().level != 1 || heat().level != 1) throw new IllegalStateException("Bowl of water / bowl of hot water records changed");
        for (int id : HEAT_STATIONS) {
            com.rs.cache.loaders.ObjectDefinitions d = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(id);
            boolean cook = false;
            if (d != null && d.options != null) for (String option : d.options) if (Native950Cooking.isCookOption(option)) cook = true;
            if (!cook || d.transforms != null || d.name == null || "null".equalsIgnoreCase(d.name)) throw new IllegalStateException("Cooking station changed " + id);
        }
    }
}
