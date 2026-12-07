package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.ForceTalk;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.Arrays;

import static com.rs.game.player.client.Native950QElementalWorkshopI.*;

/**
 * Elemental Workshop I's workshop (level 1 of the Elemental Workshop under Seers' Village): the water controls and the
 * wheel's lever (north room), the bellows and their lever (east room), the lava troughs and the furnace (south room),
 * the crates and boxes, the workbenches (central room) and the elemental rocks with their earth elementals (west room).
 * Every line is Transcript:Elemental Workshop I or Transcript:Storage (Elemental Workshop I) unless marked APPROXIMATED.
 * Map ids and tiles: EwObjectsProbe over the 950 map (2690-2750 x 9870-9920, plane 0), names and options pinned.
 */
final class Native950QElementalWorkshopIRooms {
    private Native950QElementalWorkshopIRooms() { }

    // ---- multilocs driven by varp 2675 ----
    static final int CONTROL_WEST = 3404, CONTROL_EAST = 3403, CONTROL_OFF = 18509, CONTROL_ON = 18510;
    static final int WHEEL = 3405, WHEEL_STILL = 18512, WHEEL_TURNING = 18511, MACHINERY = 3411, MACHINERY_STILL = 18587, MACHINERY_TURNING = 18530;
    static final int BELLOWS = 3407, BELLOWS_BROKEN = 18516, BELLOWS_FIXED = 18515;
    static final int FURNACE = 3410, FURNACE_COLD = 18525, FURNACE_LIT = 18526, FURNACE_FIRE = 18524, FIRE = 11669;
    static final int WHEEL_PART_A = 18513, WHEEL_PART_A_FORM = 2016, WHEEL_PART_B = 18514, WHEEL_PART_B_FORM = 2018;
    // ---- plain locs ----
    static final int WHEEL_LEVER = 3406, BELLOWS_LEVER = 3409, WORKBENCH = 3402, BOXES = 3397;
    static final int CRATE_LEATHER = 3394, CRATE_NEEDLE = 3395, CRATE_3398 = 3398, CRATE_3399 = 3399, CRATE_3400 = 3400, CRATE_3401 = 3401;
    static final int[] TROUGHS = {18519, 18520, 18521, 18522, 18523};
    static final WorldTile CONTROL_WEST_TILE = new WorldTile(2713, 9908, 0), CONTROL_EAST_TILE = new WorldTile(2726, 9908, 0),
            WHEEL_TILE = new WorldTile(2719, 9907, 0), WHEEL_LEVER_TILE = new WorldTile(2722, 9906, 0),
            BELLOWS_TILE = new WorldTile(2734, 9882, 0), BELLOWS_LEVER_TILE = new WorldTile(2734, 9887, 0), FURNACE_TILE = new WorldTile(2725, 9874, 0),
            WORKBENCH_WEST_TILE = new WorldTile(2717, 9887, 0), WORKBENCH_EAST_TILE = new WorldTile(2722, 9887, 0), BOXES_TILE = new WorldTile(2724, 9894, 0),
            CRATE_LEATHER_TILE = new WorldTile(2717, 9894, 0), CRATE_NEEDLE_TILE = new WorldTile(2700, 9887, 0);
    /** Crates that hold nothing during Elemental Workshop I (wiki "Crate (Elemental Workshop I)": 3398, 3399, 3401 nothing; 3400 a needle only from Elemental Workshop II). */
    static final Object[][] EMPTY_CRATES = {{CRATE_3398, new WorldTile(2739, 9896, 0)}, {CRATE_3399, new WorldTile(2727, 9904, 0)},
            {CRATE_3400, new WorldTile(2713, 9898, 0)}, {CRATE_3401, new WorldTile(2709, 9880, 0)}};
    /** The private earth elemental's local tag ({@link Native950QuestKills#tag}). */
    static final int ELEMENTAL_TAG = 0;
    private static final Object RISEN_ROCK = new Object();

    static int[] objectIds() {
        return new int[]{BOOKCASE, WALL_EAST, WALL_WEST, CONTROL_WEST, CONTROL_EAST, WHEEL_LEVER, BELLOWS, BELLOWS_LEVER, FURNACE, WORKBENCH, BOXES,
                CRATE_LEATHER, CRATE_NEEDLE, CRATE_3398, CRATE_3399, CRATE_3400, CRATE_3401, 18519, 18520, 18521, 18522, 18523};
    }

    // ================================================================= identity
    /** Level 1 of the workshop (the five rooms and their passages), plane 0. */
    static boolean inWorkshop(WorldTile t) { return Native950QuestReach.inside(t, 0, 2685, 9860, 2745, 9920); }
    static boolean at(WorldObject o, int id, WorldTile t) { return o != null && o.getId() == id && t.matches(o); }
    static boolean trough(WorldObject o) {
        if (o == null || !inWorkshop(o)) return false;
        for (int id : TROUGHS) if (o.getId() == id) return true;
        return false;
    }
    static boolean workbench(WorldObject o) { return at(o, WORKBENCH, WORKBENCH_WEST_TILE) || at(o, WORKBENCH, WORKBENCH_EAST_TILE); }
    static boolean emptyCrate(WorldObject o) {
        for (Object[] c : EMPTY_CRATES) if (at(o, (Integer) c[0], (WorldTile) c[1])) return true;
        return false;
    }
    static boolean control(WorldObject o) { return at(o, CONTROL_WEST, CONTROL_WEST_TILE) || at(o, CONTROL_EAST, CONTROL_EAST_TILE); }
    static boolean bellows(WorldObject o) { return at(o, BELLOWS, BELLOWS_TILE); }
    static boolean furnace(WorldObject o) { return at(o, FURNACE, FURNACE_TILE); }
    static boolean rock(NPC n) { return n != null && n.getId() == ELEMENTAL_ROCK && inWorkshop(n); }

    /** Option 1 of these locs is this quest's (Turn, Pull, Fix, Search, Smith). */
    static boolean claimsOption(WorldObject o) {
        return control(o) || at(o, WHEEL_LEVER, WHEEL_LEVER_TILE) || bellows(o) || at(o, BELLOWS_LEVER, BELLOWS_LEVER_TILE) || workbench(o)
                || at(o, BOXES, BOXES_TILE) || at(o, CRATE_LEATHER, CRATE_LEATHER_TILE) || at(o, CRATE_NEEDLE, CRATE_NEEDLE_TILE) || emptyCrate(o);
    }
    /** Every item used on these locs is answered here (the wrong ones in-game, never by the router's "not ported"). */
    static boolean claimsItem(WorldObject o) { return trough(o) || furnace(o) || bellows(o) || workbench(o); }

    /** The multiloc child this player's client draws (the VarsManager mirror of the published varp: O(1)). */
    static int drawn(Player p, int base, int varbit) {
        int[] t = ObjectDefinitions.getObjectDefinitions(base).transforms;
        int v = p == null || p.getVarsManager() == null ? 0 : p.getVarsManager().getBitValue(varbit);
        return t == null || v < 0 || v >= t.length ? -1 : t[v];
    }
    static boolean matches(WorldObject o, int clickedId, Player p) {
        if (control(o)) return clickedId == drawn(p, o.getId(), o.getId() == CONTROL_WEST ? VB_CONTROL_WEST : VB_CONTROL_EAST);
        if (bellows(o)) return clickedId == drawn(p, BELLOWS, VB_BELLOWS);
        if (furnace(o)) return clickedId == drawn(p, FURNACE, VB_FURNACE);
        return false;
    }

    // ================================================================= options
    static final String NOTHING = "Nothing interesting happens.", HANDLE = "Your turn the handle.", LEVER = "You pull the lever.",
            WHEEL_STARTS = "You hear the sound of a water wheel starting up.", GATES_RESET = "You hear the sound of the flow gates resetting.",
            BELLOWS_RESET = "Nothing happens, the lever resets itself.", BELLOWS_HOLE = "The bellows pump air out of the hole.",
            BELLOWS_NEED_FIX = "Looks like they need fixing. You reset the lever.", BELLOWS_PUMP = "The bellows pump air down the pipe.",
            FIX_NEEDS = "You need a piece of leather, some thread and a needle to fix this.", FIXED = "You stitch the leather over the hole in the bellows.",
            ALREADY_FIXED = "The bellows already look fixed to you.", EMPTY = "It's empty.", FOUND_NEEDLE = "You find a needle.",
            FOUND_THREAD = "You find some thread.", FOUND_BOWL = "You find a stone bowl.", FOUND_LEATHER = "You find some leather.",
            NO_SPACE = "Not enough space in your backpack.";

    static void option(Native950QElementalWorkshopI m, Player p, WorldObject o) {
        if (control(o)) { turn(m, p, o); return; }
        if (at(o, WHEEL_LEVER, WHEEL_LEVER_TILE)) { wheelLever(m, p); return; }
        if (bellows(o)) { fix(m, p, o); return; }
        if (at(o, BELLOWS_LEVER, BELLOWS_LEVER_TILE)) { bellowsLever(m, p); return; }
        if (workbench(o)) { smith(m, p, o); return; }
        search(m, p, o);
    }

    /** "Turning water controls": each control toggles between its two forms (bit 3 west, bit 4 east). */
    static void turn(Native950QElementalWorkshopI m, Player p, WorldObject o) {
        if (!m.begun(p)) { p.sendMessage(NOTHING); return; }
        int bit = o.getId() == CONTROL_WEST ? B_CONTROL_WEST : B_CONTROL_EAST;
        if (m.has(p, bit)) m.change(p, 0, bit, 0); else m.change(p, bit, 0, 0);
        p.sendMessage(HANDLE);
    }
    /** "Pulling the lever" by the wheel: both controls turned start the wheel (bit 5); otherwise the flow gates reset (both controls back). */
    static void wheelLever(Native950QElementalWorkshopI m, Player p) {
        if (!m.begun(p)) { p.sendMessage(NOTHING); return; }
        p.sendMessage(LEVER);
        if (m.has(p, B_CONTROL_WEST) && m.has(p, B_CONTROL_EAST)) { m.change(p, B_WHEEL, 0, 0); p.sendMessage(WHEEL_STARTS); }
        else { m.change(p, 0, B_CONTROL_WEST | B_CONTROL_EAST, 0); p.sendMessage(GATES_RESET); }
    }
    /** "Fixing the bellows": leather and thread in the backpack, a needle in the backpack or on the tool belt. */
    static void fix(Native950QElementalWorkshopI m, Player p, WorldObject o) {
        if (!m.begun(p)) { p.sendMessage(NOTHING); return; }
        if (m.has(p, B_BELLOWS)) { p.sendMessage(ALREADY_FIXED); return; }
        boolean needle = p.getInventory().containsItem(NEEDLE, 1) || Native950Toolbelt.has(p, NEEDLE);
        if (!needle || !p.getInventory().containsItem(LEATHER, 1) || !p.getInventory().containsItem(THREAD, 1)) { p.sendMessage(FIX_NEEDS); return; }
        int stage = m.stage(p);
        if (Native950QuestExchange.exchange(p, new Item[]{new Item(LEATHER), new Item(THREAD)}, new Item[0], () -> m.word(p),
                () -> Native950QuestReach.beside(p, o) && m.begun(p) && m.stage(p) == stage && (p.getInventory().containsItem(NEEDLE, 1) || Native950Toolbelt.has(p, NEEDLE)),
                () -> { m.change(p, B_BELLOWS, 0, 0); p.sendMessage(FIXED); })) return;
        p.sendMessage(FIX_NEEDS);
    }
    /** "Pulling the lever" by the bellows: pumping needs the wheel running and the bellows fixed (server flag). */
    static void bellowsLever(Native950QElementalWorkshopI m, Player p) {
        if (!m.begun(p)) { p.sendMessage(NOTHING); return; }
        p.sendMessage(LEVER);
        if (!m.has(p, B_WHEEL)) { p.sendMessage(BELLOWS_RESET); return; }
        if (!m.has(p, B_BELLOWS)) { p.sendMessage(BELLOWS_HOLE); p.sendMessage(BELLOWS_NEED_FIX); return; }
        if (!m.flag(p, F_PUMPING)) m.change(p, 0, 0, F_PUMPING);
        p.sendMessage(BELLOWS_PUMP);
    }

    /**
     * Searching the storage (wiki "Crate (Elemental Workshop I)" and Transcript:Storage): crate 3394 leather once during the
     * quest (only without leather in the backpack), a stone bowl after it; crate 3395 a needle during the quest, thread after
     * it; the boxes a stone bowl; each only when the backpack holds none; the other crates nothing.
     */
    static void search(Native950QElementalWorkshopI m, Player p, WorldObject o) {
        int item = -1; String found = null; int flag = 0;
        boolean during = m.inProgress(p), after = m.complete(p);
        if (at(o, BOXES, BOXES_TILE) && (during || after)) { item = STONE_BOWL; found = FOUND_BOWL; }
        else if (at(o, CRATE_LEATHER, CRATE_LEATHER_TILE)) {
            if (during && !m.flag(p, F_LEATHER)) { item = LEATHER; found = FOUND_LEATHER; flag = F_LEATHER; }
            else if (after) { item = STONE_BOWL; found = FOUND_BOWL; }
        } else if (at(o, CRATE_NEEDLE, CRATE_NEEDLE_TILE)) {
            if (during) { item = NEEDLE; found = FOUND_NEEDLE; } else if (after) { item = THREAD; found = FOUND_THREAD; }
        }
        if (item < 0 || p.getInventory().containsItem(item, 1)) { p.sendMessage(EMPTY); return; }
        final int give = item, setFlag = flag; final String line = found; final int stage = m.stage(p), flags = m.flags(p);
        boolean taken = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(give)}, () -> m.word(p),
                () -> Native950QuestReach.beside(p, o) && m.valid(p) && m.stage(p) == stage && m.flags(p) == flags && !p.getInventory().containsItem(give, 1),
                () -> { if (setFlag != 0) m.change(p, 0, 0, setFlag); p.sendMessage(line); });
        if (!taken) p.sendMessage(NO_SPACE);
    }

    // ================================================================= items on the troughs, furnace, bellows, workbench
    static final String LAVA_FILLED = "You fill the bowl with hot lava.", LAVA_EMPTIED = "You empty the lava into the furnace.",
            FURNACE_BURSTS = "The furnace bursts to life.", FURNACE_ALREADY = "The lava makes little difference to the furnace's searing heat.",
            FURNACE_COLD_LINE = "This furnace is cold and useless for anything.", COAL_TOO_HOT = "The furnace is too hot and would ruin this metal.",
            NOT_HOT_ENOUGH = "The furnace needs to be hotter to be of any use.", NEED_COAL = "You need four heaps of coal to smelt elemental ore.",
            ORE_PLACED = "You place the elemental ore and four heaps of coal into the furnace.", BAR_TAKEN = "You retrieve a bar of elemental metal.",
            SHIELD_MADE = "Following the instructions in the book you make an elemental shield.";

    static void itemOn(Native950QElementalWorkshopI m, Player p, WorldObject o, int itemId) {
        if (trough(o)) { trough(m, p, o, itemId); return; }
        if (furnace(o)) { furnace(m, p, o, itemId); return; }
        if (bellows(o)) { if (itemId == LEATHER || itemId == THREAD) fix(m, p, o); else p.sendMessage(m.begun(p) && m.has(p, B_BELLOWS) ? ALREADY_FIXED : NOTHING); return; }
        if (workbench(o)) { if (itemId == BAR) smith(m, p, o); else p.sendMessage(NOTHING); }
    }
    /** "Using a stone bowl on a lava trough". */
    static void trough(Native950QElementalWorkshopI m, Player p, WorldObject o, int itemId) {
        if (itemId != STONE_BOWL || !m.begun(p)) { p.sendMessage(NOTHING); return; }
        Native950QuestExchange.exchange(p, new Item[]{new Item(STONE_BOWL)}, new Item[]{new Item(LAVA_BOWL)}, () -> m.word(p),
                () -> Native950QuestReach.beside(p, o) && m.begun(p), () -> p.sendMessage(LAVA_FILLED));
    }
    /** The furnace: lava lights it (bit 7); lit, it smelts the elemental ore with four coal once the wheel turns and the bellows pump. */
    static void furnace(Native950QElementalWorkshopI m, Player p, WorldObject o, int itemId) {
        if (!m.begun(p)) { p.sendMessage(NOTHING); return; }
        boolean lit = m.has(p, B_FURNACE);
        if (itemId == LAVA_BOWL) {
            int stage = m.stage(p);
            Native950QuestExchange.exchange(p, new Item[]{new Item(LAVA_BOWL)}, new Item[]{new Item(STONE_BOWL)}, () -> m.word(p),
                    () -> Native950QuestReach.beside(p, o) && m.begun(p) && m.stage(p) == stage,
                    () -> { p.sendMessage(LAVA_EMPTIED); if (lit) p.sendMessage(FURNACE_ALREADY); else { m.change(p, B_FURNACE, 0, 0); p.sendMessage(FURNACE_BURSTS); } });
            return;
        }
        if (!lit) { p.sendMessage(FURNACE_COLD_LINE); return; }
        if (itemId == COAL) { itemBox(p, COAL, COAL_TOO_HOT); return; }
        if (itemId != ORE) { p.sendMessage(NOTHING); return; }
        if (!m.has(p, B_WHEEL) || !m.flag(p, F_PUMPING)) { p.sendMessage(NOT_HOT_ENOUGH); return; }
        if (!Native950QuestExchange.ordinaryHeld(p, COAL, 4)) { p.sendMessage(NEED_COAL); return; }
        int stage = m.stage(p), flags = m.flags(p);
        Native950QuestExchange.exchange(p, new Item[]{new Item(ORE), new Item(COAL, 4)}, new Item[]{new Item(BAR)}, () -> m.word(p),
                () -> Native950QuestReach.beside(p, o) && m.stage(p) == stage && m.flags(p) == flags,
                () -> { p.sendMessage(ORE_PLACED); p.sendMessage(BAR_TAKEN); p.getSkills().addXp(Skills.SMITHING, barXp()); });
    }
    /** 7.5 Smithing XP (cache param 2697 of the elemental bar, x10; wiki "Elemental bar" Creation). */
    static double barXp() { return Native950CacheItems.definition(BAR).getCSOpcode(2697) / 10.0; }
    /** 20 Smithing XP (cache param 2697 of the elemental shield, x10; wiki "Elemental shield" Creation). */
    static double shieldXp() { return Native950CacheItems.definition(SHIELD).getCSOpcode(2697) / 10.0; }

    static final String NEED_BAR = "You need an elemental bar to make an elemental shield.", NEED_HAMMER = "You need a hammer in your backpack or tool belt.",
            NEED_BOOK = "You need the book of the elemental shield with you to follow its instructions.";
    /**
     * "Making an elemental shield" at a workbench (Smith, or the bar used on it): an elemental bar and a hammer (backpack or
     * tool belt); during the quest a battered or slashed book in the backpack too (wiki "Elemental Workshop"), and making it
     * completes the quest. APPROXIMATED: retail opens the Make-X interface; here one shield is made per use, and the three
     * refusal lines ({@link #NEED_BAR}, {@link #NEED_HAMMER}, {@link #NEED_BOOK}) are the server's own wording.
     */
    static void smith(Native950QElementalWorkshopI m, Player p, WorldObject o) {
        if (!m.begun(p)) { p.sendMessage(NOTHING); return; }
        if (!p.getInventory().containsItem(BAR, 1)) { p.sendMessage(NEED_BAR); return; }
        if (!Native950SmithingHammer.available(p)) { p.sendMessage(NEED_HAMMER); return; }
        java.util.function.BooleanSupplier near = () -> Native950QuestReach.beside(p, o) && Native950SmithingHammer.available(p);
        if (m.inProgress(p)) {
            if (!p.getInventory().containsItem(BATTERED_BOOK, 1) && !p.getInventory().containsItem(SLASHED_BOOK, 1)) { p.sendMessage(NEED_BOOK); return; }
            m.completeWithShield(p, () -> near.getAsBoolean() && (p.getInventory().containsItem(BATTERED_BOOK, 1) || p.getInventory().containsItem(SLASHED_BOOK, 1)), shieldXp());
            return;
        }
        int stage = m.stage(p);
        Native950QuestExchange.exchange(p, new Item[]{new Item(BAR)}, new Item[]{new Item(SHIELD)}, () -> m.word(p),
                () -> near.getAsBoolean() && m.complete(p) && m.stage(p) == stage,
                () -> { p.sendMessage(SHIELD_MADE); p.getSkills().addXp(Skills.SMITHING, shieldXp()); });
    }

    // ================================================================= the elemental rocks
    static final String ELEMENTAL_SHOUT = "Grr... Ge'roff us!";
    /**
     * "Attempting to mine an elemental rock": the rock becomes this player's private level-44 earth elemental (the
     * cache's own combat row), which shouts and attacks; the rock is not drawn for that player while it fights. During and
     * after the quest (wiki "Elemental rock"); one elemental at a time per player.
     */
    static void mine(Native950QElementalWorkshopI m, Player p, NPC rock) {
        if (!m.begun(p) || elemental(m, p) != null) { p.sendMessage(NOTHING); return; }
        WorldTile tile = freeTileAt(rock);
        if (tile == null) { p.sendMessage(NOTHING); return; }
        Native950NpcCombatProfile profile = Native950QuestKills.catalogProfile(EARTH_ELEMENTAL);
        NPC risen = Native950QuestKills.summonBoss(p, m, ELEMENTAL_TAG, EARTH_ELEMENTAL, tile, profile);
        if (risen == null) return;
        p.getTemporaryAttributtes().put(RISEN_ROCK, rock);
        risen.setNextForceTalk(new ForceTalk(ELEMENTAL_SHOUT));
    }
    static NPC elemental(Native950QElementalWorkshopI m, Player p) {
        NPC n = Native950QuestKills.find(p, m, ELEMENTAL_TAG);
        return n == null || n.hasFinished() || n.isDead() || !World.containsNPC(n) ? null : n;
    }
    /** The rock's own tile, else the first free neighbour (the rock NPC stands on its tile). */
    static WorldTile freeTileAt(NPC rock) {
        int[][] around = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}};
        for (int[] d : around) if (World.isFloorFree(rock.getPlane(), rock.getX() + d[0], rock.getY() + d[1], 1)) return new WorldTile(rock.getX() + d[0], rock.getY() + d[1], rock.getPlane());
        return null;
    }
    /** O(1) per viewer: this rock rose as the viewer's earth elemental and that elemental is still summoned. */
    static boolean risen(Native950QElementalWorkshopI m, Player viewer, NPC rock) {
        return viewer != null && viewer.getTemporaryAttributtes().get(RISEN_ROCK) == rock && Native950QuestKills.find(viewer, m, ELEMENTAL_TAG) != null;
    }
    /** The ore elemental's drops (wiki "Earth elemental", Ore variant: Rock (ore) and Elemental ore, both Always), for its owner only. */
    static void died(Native950QElementalWorkshopI m, Player killer, NPC n) {
        if (n == null || n.getId() != EARTH_ELEMENTAL || killer == null) return;
        if (!Native950QuestKills.ownedKill(killer, n, m, ELEMENTAL_TAG) || !Native950QuestKills.creditOnce(m, killer, n, EARTH_ELEMENTAL)) return;
        WorldTile at = new WorldTile(n.getX(), n.getY(), n.getPlane());
        Native950QuestGroundItems.spawnPrivate(killer, ROCK, 1, at);
        Native950QuestGroundItems.spawnPrivate(killer, ORE, 1, at);
    }
    static void forget(Player p) { if (p != null) p.getTemporaryAttributtes().remove(RISEN_ROCK); }
    static void retire(Native950QElementalWorkshopI m, Player p) { Native950QuestKills.retire(p, m, ELEMENTAL_TAG); forget(p); }

    // ================================================================= cache
    static void verify() {
        Object[][] multis = {
                {CONTROL_WEST, VB_CONTROL_WEST, new int[]{CONTROL_OFF, CONTROL_ON, -1}}, {CONTROL_EAST, VB_CONTROL_EAST, new int[]{CONTROL_OFF, CONTROL_ON, -1}},
                {WHEEL, VB_WHEEL, new int[]{WHEEL_STILL, WHEEL_TURNING, -1}}, {MACHINERY, VB_WHEEL, new int[]{MACHINERY_STILL, MACHINERY_TURNING, -1}},
                {WHEEL_PART_A, VB_WHEEL, new int[]{-1, WHEEL_PART_A_FORM, -1}}, {WHEEL_PART_B, VB_WHEEL, new int[]{-1, WHEEL_PART_B_FORM, -1}},
                {BELLOWS, VB_BELLOWS, new int[]{BELLOWS_BROKEN, BELLOWS_FIXED, -1}}, {FURNACE, VB_FURNACE, new int[]{FURNACE_COLD, FURNACE_LIT, -1}},
                {FURNACE_FIRE, VB_FURNACE, new int[]{-1, FIRE, -1}}};
        for (Object[] row : multis) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions((Integer) row[0]);
            if (d.configFileId != (Integer) row[1] || !Arrays.equals(d.transforms, (int[]) row[2])) throw new IllegalStateException("Elemental Workshop multiloc changed " + row[0]);
        }
        String[][] named = {{"" + CONTROL_OFF, "Water controls", "Turn"}, {"" + CONTROL_ON, "Water controls", "Turn"}, {"" + WHEEL_STILL, "Water wheel", null},
                {"" + WHEEL_TURNING, "Water wheel", null}, {"" + BELLOWS_BROKEN, "Bellows", "Fix"}, {"" + BELLOWS_FIXED, "Bellows", null},
                {"" + FURNACE_COLD, "Furnace", null}, {"" + FURNACE_LIT, "Furnace", null}, {"" + MACHINERY_STILL, "Machinery", null}, {"" + MACHINERY_TURNING, "Machinery", null},
                {"" + WHEEL_LEVER, "Lever", "Pull"}, {"" + BELLOWS_LEVER, "Lever", "Pull"}, {"" + WORKBENCH, "Workbench", "Smith"}, {"" + BOXES, "Boxes", "Search"},
                {"" + CRATE_LEATHER, "Crate", "Search"}, {"" + CRATE_NEEDLE, "Crate", "Search"}, {"" + CRATE_3398, "Crate", "Search"}, {"" + CRATE_3399, "Crate", "Search"},
                {"" + CRATE_3400, "Crate", "Search"}, {"" + CRATE_3401, "Crate", "Search"}};
        for (String[] row : named) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(Integer.parseInt(row[0]));
            String first = d.options == null ? null : d.options[0];
            if (!row[1].equals(d.name) || (row[2] == null ? first != null : !row[2].equals(first))) throw new IllegalStateException("Elemental Workshop loc changed " + row[0]);
        }
        for (int id : TROUGHS) if (!"Lava trough".equals(ObjectDefinitions.getObjectDefinitions(id).name)) throw new IllegalStateException("Lava trough changed " + id);
    }
}
