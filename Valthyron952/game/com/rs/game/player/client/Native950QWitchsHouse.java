package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.ForceTalk;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.route.Flags;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * Witch's House (catalogue key 109, definition 263; free-to-play since the 11 September 2017 makeover): RS3 wiki
 * <a href="https://runescape.wiki/w/Witch%27s_House">Witch's House</a>, its Quick guide,
 * <a href="https://runescape.wiki/w/Transcript:Witch%27s_House">Transcript:Witch's House</a> and the pages of Harvey,
 * Nora T. Hagg, Witch's experiment, Mouse, Hedge, Crate/Cupboard/Gate/Fountain/Potted plant (Witch's House), Ball, House
 * key, Magnet and Shed key (Witch's House), read 3 Oct 2026.
 *
 * <p><b>Stages.</b> The definition declares varp 2276 {started 1, completed 7}; the only thing it drives is Harvey
 * (multi-NPC 24812: 0-6 = 895 "unhappy", 7 = 24813 "with ball"). The values in between are this module's, monotonic in
 * the Quick guide's order: 1 started, 2 the garden door unlocked (magnet on the mouse), 3 the shed unlocked (shed key),
 * 4 the shapeshifter fight ({@code flags} = the live form 0-3), 5 the shapeshifter defeated, 6 the ball taken, 7 complete.
 * The mouse hole (multiloc 2870, varbit 13627) and the witch glyph (24879, varbit 13637) sit on varp 2727, which is
 * Grim Tales' variable space: this quest never writes them, so both are drawn in their default form.
 *
 * <p><b>The garden.</b> The cache map makes the garden a lane (y 3362-3364) between two hedge rows (y 3361 and 3365)
 * whose gaps are flower beds a player cannot walk on (floor-decoration clip) but can be seen through (no projectile
 * clip). Nora T. Hagg (the Taverley table's 896 at 2898,3363) patrols that lane end to end; players walk the paths
 * around it (y 3360, x 2925, y 3366) to the fountain and back to the shed. She sees a player in the garden when the
 * player is in front of her (the side she is walking towards) and the straight line between them crosses no tile that
 * blocks projectiles (the hedges, the statues): standing behind the middle of a hedge hides you, a corner may not.
 * When she sees you: "Stop! Thief!", "Klarata, sepptento, valkan!" and you are teleported outside the house. Per the
 * Quick guide (edited 17 Jan 2024, "you'll keep the ball") the ball is kept; per the main page a shed key carried before
 * the shed is unlocked is lost ("you will need to repeat this process to collect another one").
 *
 * <p>Helper: {@link Native950QWitchsHouseDialogue} (Harvey, the item boxes and the transcript's message lines).
 */
final class Native950QWitchsHouse extends Native950QuestBase {
    static final int KEY = 109, DEFINITION = 263, QUEST_VARP = 2276;
    static final int STARTED = 1, GARDEN_OPEN = 2, SHED_OPEN = 3, FIGHTING = 4, DEFEATED = 5, BALL_TAKEN = 6, COMPLETE = 7;
    // ---- NPCs (dumps/npcs.txt, pinned) ----
    static final int HARVEY = 895, HARVEY_BALL = 24813, HARVEY_MULTI = 24812, NORA = 896;
    /** The Witch's House mouse: the wiki's Mouse infobox (Witch's House version) names 25860. */
    static final int MOUSE = 25860;
    /** Witch's experiment, first to fourth form (chicken 16, spider 23, bear 37, wolf 49). */
    static final int[] EXPERIMENT = {897, 898, 899, 900};
    /** Wiki life points (2,000 / 4,000 / 6,000 / 8,000) and Attack = Defence levels per form. */
    static final int[] EXPERIMENT_LP = {2000, 4000, 6000, 8000}, EXPERIMENT_LEVELS = {12, 17, 27, 35};
    static final String[] FORM_NAMES = {"chicken", "spider", "bear", "wolf"};
    // ---- items ----
    static final int BALL = 2407, HOUSE_KEY = 2409, MAGNET = 2410, SHED_KEY = 2411, CHEESE = 1985, LEATHER_GLOVES = 1059,
            CABBAGE = 1965, LEATHER_BOOTS = 1061, NEEDLE = 1733, THREAD = 1734;
    // ---- locs ----
    static final int FRONT_DOOR = 2861, GARDEN_DOOR = 2862, SHED_DOOR = 2863, FOUNTAIN = 2864, GATE_NORTH = 2865, GATE_SOUTH = 2866,
            POTTED_PLANT = 2867, CUPBOARD = 2868, CUPBOARD_OPEN = 2869, MOUSE_HOLE = 2870, MOUSE_HOLE_FORM = 15518, MOUSE_HOLE_FORM_2 = 15519,
            STAIRS_UP = 24717, STAIRS_DOWN = 24718, CRATE = 109580, CRATE_2 = 109581;
    static final int MOUSE_HOLE_VARBIT = 13627, GRIM_TALES_VARP = 2727;
    // ---- tiles (cache map: tools/quests10/witchs-house/WhMapProbe, WhMaskProbe) ----
    static final WorldTile HARVEY_TILE = new WorldTile(2925, 3355, 0);
    static final WorldTile FRONT_DOOR_TILE = new WorldTile(2893, 3373, 0), FRONT_OUT = new WorldTile(2892, 3373, 0), FRONT_IN = new WorldTile(2893, 3373, 0);
    static final WorldTile PLANT_TILE = new WorldTile(2892, 3374, 0);
    static final WorldTile STAIRS_DOWN_TILE = new WorldTile(2899, 3375, 0), HOUSE_ARRIVAL = new WorldTile(2898, 3375, 0);
    static final WorldTile STAIRS_UP_TILE = new WorldTile(2774, 9759, 0), CELLAR_ARRIVAL = new WorldTile(2774, 9758, 0);
    static final WorldTile GATE_NORTH_TILE = new WorldTile(2770, 9757, 0), GATE_SOUTH_TILE = new WorldTile(2770, 9756, 0);
    static final WorldTile CUPBOARD_TILE = new WorldTile(2765, 9756, 0);
    static final WorldTile GARDEN_DOOR_TILE = new WorldTile(2894, 3365, 0), PORCH = new WorldTile(2894, 3366, 0), GARDEN_STEP = new WorldTile(2894, 3365, 0);
    static final WorldTile MOUSE_HOLE_TILE = new WorldTile(2895, 3366, 0);
    static final WorldTile FOUNTAIN_TILE = new WorldTile(2900, 3369, 0);
    static final WorldTile SHED_DOOR_TILE = new WorldTile(2926, 3364, 0), SHED_OUT = new WorldTile(2926, 3364, 0), SHED_IN = new WorldTile(2927, 3364, 0);
    static final WorldTile BALL_TILE = new WorldTile(2928, 3361, 0), EXPERIMENT_TILE = new WorldTile(2928, 3363, 0);
    /** Where Nora's spell puts a player she catches: outside the front door. */
    static final WorldTile OUTSIDE = new WorldTile(2891, 3373, 0);
    /** Nora's patrol: the lane between the hedges, from the west statue to the east statue. */
    static final int LANE_Y = 3363, WEST_END = 2898, EAST_END = 2922;
    static final int MOUSE_TAG = 8, MOUSE_TICKS = 100;
    static final int[] MOUSE_TILES = {2895, 3366, 2895, 3367, 2894, 3367, 2894, 3366};
    static final double REWARD_XP = 6325;
    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.none().xp(Skills.HITPOINTS, REWARD_XP);
    /** Gloves that do not conduct the gate's charge (main page, "Safety first"). */
    static final List<String> INSULATING = Collections.unmodifiableList(Arrays.asList("Leather gloves", "Flame gloves", "Safety gloves",
            "Void knight gloves", "Ghostly gloves", "Penance gloves", "Bandos gloves"));

    /**
     * Crate search table (Crate (Witch's House), "Search": Nothing, Cabbage, Leather boots, Needle, Thread common, Leather gloves
     * uncommon; a full backpack always finds nothing). The wiki gives rarities, not rates: each common row weighs 4, the
     * uncommon gloves 2 (APPROXIMATED). {@link #roll} is the RNG, replaceable for tests.
     */
    static final int[] CRATE_LOOT = {-1, CABBAGE, LEATHER_BOOTS, NEEDLE, THREAD, LEATHER_GLOVES};
    static final int[] CRATE_WEIGHTS = {4, 4, 4, 4, 4, 2};
    static IntUnaryOperator roll = bound -> ThreadLocalRandom.current().nextInt(bound);

    private static final Object CAUGHT = new Object(), NEXT_FORM = new Object();

    private static final List<Native950QuestSpawns.Spawn> SPAWNS = Collections.singletonList(
            Native950QuestSpawns.at(HARVEY_BALL, HARVEY_TILE.getX(), HARVEY_TILE.getY(), 0).shownTo((v, n) -> drawnStage(v) >= COMPLETE));

    // ---- Nora's patrol (world thread) ----
    private NPC nora;
    private int noraDirection = 1;
    private long noraScan = -100;

    Native950QWitchsHouse() { super(KEY, DEFINITION, "Witch's House"); }

    static Native950QWitchsHouse module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QWitchsHouse ? (Native950QWitchsHouse) m : null;
    }

    // ================================================================= state
    @Override protected boolean legal(int stage, int flags) {
        if (stage == FIGHTING) return flags >= 0 && flags <= 3;
        return stage >= 0 && stage <= COMPLETE && flags == 0;
    }
    /** Started and not complete (a legal row). */
    boolean during(Player p) { return valid(p) && stage(p) >= STARTED && stage(p) < COMPLETE; }
    /** The quest value this viewer's client holds (the VarsManager mirror of varp 2276): O(1), for hot paths. */
    static int drawnStage(Player viewer) { return viewer == null || viewer.getVarsManager() == null ? 0 : viewer.getVarsManager().getValue(QUEST_VARP); }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814), q.text(7815), q.text(7816));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this) ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        List<String> lines = new ArrayList<>();
        lines.add("<str>Harvey has kicked his ball into the witch's garden.</str>");
        if (stage == STARTED) {
            lines.add("I need to get into the house and find a way into the garden.");
            lines.add("A potted plant by the front door might hide the house key.");
        } else if (stage == GARDEN_OPEN) {
            lines.add("<str>The garden door is unlocked.</str>");
            lines.add("The shed is locked. The fountain may hide its key.");
            lines.add("I must not let the witch see me in her garden.");
        } else if (stage == SHED_OPEN || stage == FIGHTING) {
            lines.add("<str>The garden door is unlocked.</str>");
            lines.add("<str>The shed is unlocked.</str>");
            lines.add("I need to take the ball from the shed.");
            if (stage == FIGHTING) lines.add("A shapeshifter guards the ball. I must defeat all of its forms.");
        } else {
            lines.add("<str>The garden door is unlocked.</str>");
            lines.add("<str>The shed is unlocked.</str>");
            lines.add("<str>I defeated the shapeshifter.</str>");
            lines.add(stage == DEFEATED || !Native950QuestExchange.owns(p, BALL) ? "I should take the ball from the shed." : "I should return the ball to Harvey.");
        }
        return lines;
    }
    @Override protected String owedLine(Player p) { return "Your reward is waiting: talk to Harvey to collect it."; }

    // ================================================================= ids
    @Override public int[] npcIds() { return new int[]{HARVEY, HARVEY_BALL, MOUSE, EXPERIMENT[0], EXPERIMENT[1], EXPERIMENT[2], EXPERIMENT[3]}; }
    @Override public int[] objectIds() {
        return new int[]{FRONT_DOOR, GARDEN_DOOR, SHED_DOOR, FOUNTAIN, GATE_NORTH, GATE_SOUTH, POTTED_PLANT, CUPBOARD, CUPBOARD_OPEN, MOUSE_HOLE,
                STAIRS_UP, STAIRS_DOWN, CRATE, CRATE_2};
    }
    @Override public int[] itemIds() { return new int[]{BALL}; }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }
    @Override public WorldTile devTile() { return new WorldTile(2924, 3355, 0); }

    // ================================================================= Harvey
    static boolean harvey(NPC n) { return n != null && (n.getId() == HARVEY || n.getId() == HARVEY_BALL) && n.getPlane() == 0 && n.withinDistance(HARVEY_TILE, 4); }
    @Override public boolean visible(Player viewer, NPC n) {
        if (viewer != null && n != null && n.getId() == HARVEY && harvey(n)) return drawnStage(viewer) < COMPLETE;
        return super.visible(viewer, n);
    }
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        return p != null && option == 1 && harvey(n) && "Talk to".equals(n.getNative950MenuOption(1)) && Native950QuestNpcs.visible(p, n);
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        Native950QWitchsHouseDialogue.harvey(this, p, n);
    }

    /** Harvey takes his ball: the ball out and the XP in, in one exchange (XP locked: the stage commits, the XP is owed). */
    boolean finish(Player p, NPC n) {
        java.util.function.BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n) && at(p, BALL_TAKEN) && p.getInventory().containsItem(BALL, 1);
        if (!guard.getAsBoolean()) return false;
        final boolean pay = !p.isXpLocked();
        boolean done = Native950QuestExchange.exchange(p, new Item[]{new Item(BALL)}, new Item[0], () -> word(p),
                () -> guard.getAsBoolean() && (!pay || !p.isXpLocked()),
                () -> {
                    set(p, COMPLETE, pay ? Native950QuestRewards.DELIVERED : 0);
                    if (pay) p.getSkills().addNative950RewardXp(Skills.HITPOINTS, REWARD_XP);
                });
        if (!done) return false;
        if (!pay) p.sendMessage("Your experience is locked, so your quest reward waits until it is unlocked.");
        p.getDialogueManager().finishDialogue();
        Native950QuestRegistry.complete(p, KEY);
        Native950LeaguesGlobal.witchsHouse(p);
        return true;
    }

    // ================================================================= objects
    static boolean is(WorldObject o, int id, WorldTile t) { return o != null && o.getId() == id && t.matches(o); }
    static boolean cellar(WorldTile t) { return Native950QuestReach.inside(t, 0, 2765, 9750, 2777, 9761); }
    static boolean crate(WorldObject o) { return o != null && (o.getId() == CRATE || o.getId() == CRATE_2) && cellar(o); }
    static boolean gate(WorldObject o) { return is(o, GATE_NORTH, GATE_NORTH_TILE) || is(o, GATE_SOUTH, GATE_SOUTH_TILE); }
    static boolean cupboard(WorldObject o) { return o != null && (o.getId() == CUPBOARD || o.getId() == CUPBOARD_OPEN) && CUPBOARD_TILE.matches(o); }
    static boolean mouseHole(WorldObject o) { return is(o, MOUSE_HOLE, MOUSE_HOLE_TILE); }
    /** Quest scenery that answers any item used on it ("Nothing interesting happens." unless it is the right one). */
    static boolean scenery(WorldObject o) {
        return is(o, FRONT_DOOR, FRONT_DOOR_TILE) || is(o, GARDEN_DOOR, GARDEN_DOOR_TILE) || is(o, SHED_DOOR, SHED_DOOR_TILE) || is(o, FOUNTAIN, FOUNTAIN_TILE)
                || gate(o) || is(o, POTTED_PLANT, PLANT_TILE) || cupboard(o) || mouseHole(o);
    }
    /** The two sides of a door/gate leaf: {outside or east, inside or west}. */
    static WorldTile[] sides(WorldObject o) {
        if (is(o, FRONT_DOOR, FRONT_DOOR_TILE)) return new WorldTile[]{FRONT_OUT, FRONT_IN};
        if (is(o, GARDEN_DOOR, GARDEN_DOOR_TILE)) return new WorldTile[]{PORCH, GARDEN_STEP};
        if (is(o, SHED_DOOR, SHED_DOOR_TILE)) return new WorldTile[]{SHED_OUT, SHED_IN};
        if (gate(o)) return new WorldTile[]{new WorldTile(o.getX() + 1, o.getY(), 0), new WorldTile(o.getX(), o.getY(), 0)};
        return null;
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || p == null) return false;
        if (sides(o) != null || is(o, POTTED_PLANT, PLANT_TILE) || is(o, STAIRS_DOWN, STAIRS_DOWN_TILE) || is(o, STAIRS_UP, STAIRS_UP_TILE) || crate(o)) return option == 1;
        if (is(o, FOUNTAIN, FOUNTAIN_TILE)) return option == 2;
        if (cupboard(o)) return option == 1 || option == 2 && o.getId() == CUPBOARD_OPEN;
        return false;
    }
    @Override public WorldTile approach(Player p, WorldObject o, int option) {
        WorldTile[] s = sides(o);
        return s == null ? null : Native950QuestDoors.approach(p, s[0], s[1]);
    }
    /** The mouse hole is a multiloc on Grim Tales' varbit 13627: this player's client draws 15518 (0) or 15519 (1). */
    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        if (!mouseHole(o) || p == null || p.getVarsManager() == null) return false;
        return clickedId == (p.getVarsManager().getBitValue(MOUSE_HOLE_VARBIT) == 1 ? MOUSE_HOLE_FORM_2 : MOUSE_HOLE_FORM);
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        verifyCacheBindings();
        if (is(o, FRONT_DOOR, FRONT_DOOR_TILE)) { frontDoor(p, o); return; }
        if (is(o, GARDEN_DOOR, GARDEN_DOOR_TILE)) { gardenDoor(p, o); return; }
        if (is(o, SHED_DOOR, SHED_DOOR_TILE)) { shedDoor(p, o); return; }
        if (gate(o)) { gate(p, o); return; }
        if (!Native950QuestReach.beside(p, o)) return;
        if (is(o, POTTED_PLANT, PLANT_TILE)) { lookUnder(p, o); return; }
        if (is(o, STAIRS_DOWN, STAIRS_DOWN_TILE)) { p.useStairs(-1, new WorldTile(CELLAR_ARRIVAL), 0, 1); return; }
        if (is(o, STAIRS_UP, STAIRS_UP_TILE)) { p.useStairs(-1, new WorldTile(HOUSE_ARRIVAL), 0, 1); return; }
        if (crate(o)) { searchCrate(p, o); return; }
        if (is(o, FOUNTAIN, FOUNTAIN_TILE)) { checkFountain(p, o); return; }
        if (cupboard(o)) cupboard(p, o, option);
    }

    // ---- the front door: the house key while the quest runs; leaving always works ----
    void frontDoor(Player p, WorldObject o) {
        if (p.matches(FRONT_IN)) { Native950QuestDoors.pass(p, o, FRONT_OUT, FRONT_IN, null, null); return; }
        if (!p.matches(FRONT_OUT)) return;
        if (valid(p) && stage(p) >= COMPLETE) { Native950QWitchsHouseDialogue.thought(this, p, o, "It would be rude to break into this house."); return; }
        Native950QuestDoors.pass(p, o, FRONT_OUT, FRONT_IN, pl -> during(pl) && pl.getInventory().containsItem(HOUSE_KEY, 1), "This door is locked.");
    }
    // ---- the garden door: opened by the mouse mechanism; the way back in is always open ----
    void gardenDoor(Player p, WorldObject o) {
        if (p.matches(GARDEN_STEP)) { Native950QuestDoors.pass(p, o, PORCH, GARDEN_STEP, null, null); return; }
        if (!p.matches(PORCH)) return;
        if (valid(p) && stage(p) >= GARDEN_OPEN && stage(p) < COMPLETE) { Native950QuestDoors.pass(p, o, PORCH, GARDEN_STEP, null, null); return; }
        Native950QWitchsHouseDialogue.thought(this, p, o, valid(p) && stage(p) >= COMPLETE ? "That's strange, the witch must have installed a new security measure."
                : "That's strange, I can't see any kind of lock or handle to open this door.");
    }
    // ---- the shed door: the shed key unlocks it for good ----
    void shedDoor(Player p, WorldObject o) {
        if (p.matches(SHED_IN)) { Native950QuestDoors.pass(p, o, SHED_OUT, SHED_IN, null, null); return; }
        if (!p.matches(SHED_OUT) || !Native950QuestReach.ready(p)) return;
        if (valid(p) && stage(p) >= SHED_OPEN && stage(p) < COMPLETE) {
            if (someoneFighting(p)) { p.sendMessage("I'd better not go in there yet... I think I can hear someone inside!"); return; }
            Native950QuestDoors.pass(p, o, SHED_OUT, SHED_IN, null, null);
            return;
        }
        if (at(p, GARDEN_OPEN) && p.getInventory().containsItem(SHED_KEY, 1)) {
            if (someoneFighting(p)) { p.sendMessage("I'd better not go in there yet... I think I can hear someone inside!"); return; }
            set(p, SHED_OPEN, 0);
            Native950QuestDoors.pass(p, o, SHED_OUT, SHED_IN, null, null);
            return;
        }
        p.sendMessage("The shed door is locked.");
    }
    /** Another player inside the shed is fighting their shapeshifter (Witch's House trivia line). */
    boolean someoneFighting(Player p) {
        for (Player other : World.getPlayers()) {
            if (other == null || other == p || !other.isActive() || !shed(other)) continue;
            if (liveExperiment(other) != null) return true;
        }
        return false;
    }
    static boolean shed(WorldTile t) { return Native950QuestReach.inside(t, 0, 2927, 3358, 2930, 3366); }

    // ---- the electrified gate in the cellar ----
    void gate(Player p, WorldObject o) {
        WorldTile[] s = sides(o);
        WorldTile to = Native950QuestDoors.other(p, s[0], s[1]);
        if (to == null || !Native950QuestReach.ready(p) || !Native950QuestReach.current(o)) return;
        Item gloves = p.getEquipment().getItem(Equipment.SLOT_HANDS);
        String name = gloves == null ? null : Native950CacheItems.definition(gloves.getId()).getName();
        if (name != null && INSULATING.contains(name)) { Native950QuestDoors.pass(p, o, s[0], s[1], null, null); return; }
        int damage;
        if (name == null) {
            damage = Math.max(1, p.getMaxHitpoints() / 5);
            p.sendMessage("<col=eb2f2f>As your bare hands touch the gate you feel a shock.</col>");
        } else {
            damage = "Ice gloves".equals(name) ? 190 : "Lunar gloves".equals(name) ? 150 : 120;
            p.sendMessage("<col=eb2f2f>As your armoured hands touch the gate you feel a shock.</col>");
            p.sendMessage("<col=ff0000>You should find some gloves that don't conduct electricity.</col>");
        }
        p.applyHit(new Hit(p, damage, Hit.HitLook.REGULAR_DAMAGE));
    }

    // ---- the potted plant ----
    void lookUnder(Player p, WorldObject o) {
        if (p.getInventory().containsItem(HOUSE_KEY, 1)) { p.sendMessage("You're already carrying the front door key."); return; }
        if (!during(p) || Native950QuestExchange.owns(p, HOUSE_KEY)) { p.sendMessage("You didn't find anything interesting."); return; }
        boolean given = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(HOUSE_KEY)}, () -> word(p),
                () -> Native950QuestReach.beside(p, o) && during(p) && !Native950QuestExchange.owns(p, HOUSE_KEY), () -> { });
        if (!given) { Native950QWitchsHouseDialogue.noRoom(p); return; }
        Native950QWitchsHouseDialogue.found(this, p, o, HOUSE_KEY, "You find a key hidden under the flower pot.");
    }
    // ---- the crates in the cellar ----
    void searchCrate(Player p, WorldObject o) {
        int total = 0;
        for (int w : CRATE_WEIGHTS) total += w;
        int r = roll.applyAsInt(total), pick = 0;
        while (r >= CRATE_WEIGHTS[pick]) r -= CRATE_WEIGHTS[pick++];
        final int loot = CRATE_LOOT[pick];
        if (loot < 0 || p.getInventory().getFreeSlots() == 0) { p.sendMessage("You search the boxes but find nothing."); return; }
        boolean found = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(loot)}, () -> word(p), () -> Native950QuestReach.beside(p, o), () -> { });
        if (!found) { p.sendMessage("You search the boxes but find nothing."); return; }
        p.sendMessage(loot == CABBAGE ? "You find an old cabbage in the bottom of one of the boxes!"
                : loot == LEATHER_BOOTS ? "You find a pair of leather boots in the bottom of one of the boxes!"
                : loot == NEEDLE ? "You find a sewing needle in the bottom of one of the boxes!"
                : loot == THREAD ? "You find some sewing thread in the bottom of one of the boxes!"
                : "You find a pair of leather gloves in the bottom of one of the boxes!");
    }
    // ---- the cupboard behind the gate ----
    void cupboard(Player p, WorldObject o, int option) {
        if (o.getId() == CUPBOARD) {
            p.faceObject(o);
            World.spawnObjectTemporary(new WorldObject(CUPBOARD_OPEN, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()), 60000L);
            return;
        }
        if (option == 2) { if (World.isSpawnedObject(o)) World.removeObject(o); return; }
        if (!at(p, STARTED) || Native950QuestExchange.owns(p, MAGNET)) { p.sendMessage("You don't find anything interesting."); return; }
        boolean given = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(MAGNET)}, () -> word(p),
                () -> Native950QuestReach.beside(p, o) && at(p, STARTED) && !Native950QuestExchange.owns(p, MAGNET), () -> { });
        if (!given) { Native950QWitchsHouseDialogue.noRoom(p); return; }
        Native950QWitchsHouseDialogue.found(this, p, o, MAGNET, "You find a magnet in the cupboard.");
    }
    // ---- the fountain ----
    void checkFountain(Player p, WorldObject o) {
        if (!valid(p) || stage(p) < GARDEN_OPEN || stage(p) >= COMPLETE) { p.sendMessage("Nothing interesting happens."); return; }
        if (stage(p) > GARDEN_OPEN || Native950QuestExchange.owns(p, SHED_KEY)) {
            p.sendMessage("You've already retrieved the shed key from here. There is nothing else in the fountain.");
            return;
        }
        boolean given = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(SHED_KEY)}, () -> word(p),
                () -> Native950QuestReach.beside(p, o) && at(p, GARDEN_OPEN) && !Native950QuestExchange.owns(p, SHED_KEY), () -> { });
        if (!given) { Native950QWitchsHouseDialogue.noRoom(p); return; }
        Native950QWitchsHouseDialogue.found(this, p, o, SHED_KEY, "You discover a secret compartment with a small key inside, which you take.");
    }

    // ================================================================= items on the quest's scenery
    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) { return p != null && scenery(o); }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (!scenery(o)) return;
        Item held = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return;
        verifyCacheBindings();
        if (itemId == HOUSE_KEY && is(o, FRONT_DOOR, FRONT_DOOR_TILE)) { frontDoor(p, o); return; }
        if (itemId == SHED_KEY && is(o, SHED_DOOR, SHED_DOOR_TILE)) { shedDoor(p, o); return; }
        if (itemId == CHEESE && mouseHole(o)) { cheese(p, o, slot); return; }
        p.sendMessage("Nothing interesting happens.");
    }
    /** Cheese by the mouse hole lures the mouse out (a private NPC for this player). */
    void cheese(Player p, WorldObject o, int slot) {
        if (!at(p, STARTED) || mouse(p) != null || !Native950QuestReach.beside(p, o)) { p.sendMessage("Nothing interesting happens."); return; }
        WorldTile tile = mouseTile(p);
        if (tile == null) { p.sendMessage("Nothing interesting happens."); return; }
        boolean used = Native950QuestExchange.exchangeSlot(p, slot, CHEESE, new Item[0], () -> word(p),
                () -> Native950QuestReach.beside(p, o) && at(p, STARTED) && mouse(p) == null, () -> { });
        if (!used) return;
        NPC m = Native950QuestKills.summon(p, this, MOUSE_TAG, MOUSE, tile, MOUSE_TICKS);
        if (m == null) { p.sendMessage("Nothing stirs. Try again in a moment."); return; }
        m.setNextFaceWorldTile(p);
        Native950QWitchsHouseDialogue.narrate(this, p, "A mouse runs out of a hole.", () -> Native950QuestReach.ready(p) && p.withinDistance(MOUSE_HOLE_TILE, 3));
    }
    static WorldTile mouseTile(Player p) {
        for (int i = 0; i < MOUSE_TILES.length; i += 2) {
            WorldTile t = new WorldTile(MOUSE_TILES[i], MOUSE_TILES[i + 1], 0);
            if (!p.matches(t) && World.isFloorFree(0, t.getX(), t.getY(), 1)) return t;
        }
        return null;
    }
    NPC mouse(Player p) {
        NPC m = Native950QuestKills.find(p, this, MOUSE_TAG);
        return m != null && World.containsNPC(m) && !m.hasFinished() ? m : null;
    }

    // ================================================================= the magnet on the mouse
    @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) {
        return p != null && n != null && n.getId() == MOUSE && Native950QuestNpcs.owner(n) == p;
    }
    @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        if (!acceptsItemOnNpc(p, n, itemId) || !Native950QuestReach.nearNpc(p, n)) return;
        Item held = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return;
        verifyCacheBindings();
        if (itemId != MAGNET || !at(p, STARTED) || mouse(p) != n) { p.sendMessage("Nothing interesting happens."); return; }
        boolean done = Native950QuestExchange.exchangeSlot(p, slot, MAGNET, new Item[0], () -> word(p),
                () -> Native950QuestReach.nearNpc(p, n) && at(p, STARTED) && mouse(p) == n, () -> set(p, GARDEN_OPEN, 0));
        if (!done) return;
        Native950QuestKills.retire(p, this, MOUSE_TAG);
        Native950QWitchsHouseDialogue.narrate(this, p, "You attach the magnet to the mouse's harness. The mouse finishes the cheese and runs back into its hole. "
                + "You hear some odd noises inside the walls. There is a strange whirring noise from above the door frame.", () -> Native950QuestReach.ready(p));
    }

    // ================================================================= the ball and the shapeshifter
    static boolean shedBall(FloorItem item) { return item != null && item.getId() == BALL && item.getTile() != null && BALL_TILE.matches(item.getTile()); }
    @Override public boolean canTake(Player p, FloorItem item) {
        if (item == null || item.getId() != BALL || !shedBall(item)) return true;
        if (p.getInventory().containsItem(BALL, 1) || Native950QuestExchange.owns(p, BALL)) { p.sendMessage("You already have Harvey's ball."); return false; }
        if (!valid(p)) return false;
        int s = stage(p);
        if (s == DEFEATED || s == BALL_TAKEN) return true;
        if (s == SHED_OPEN || s == FIGHTING && liveExperiment(p) == null && p.getTemporaryAttributtes().get(NEXT_FORM) == null) { appear(p); return false; }
        if (s == FIGHTING) { glare(p); return false; }
        p.sendMessage("Nothing interesting happens.");
        return false;
    }
    @Override public void taken(Player p, FloorItem item) {
        if (shedBall(item) && at(p, DEFEATED)) set(p, BALL_TAKEN, 0);
    }
    /** The live private form for this player's current stage, or null. */
    NPC liveExperiment(Player p) {
        if (!at(p, FIGHTING)) return null;
        NPC n = Native950QuestKills.find(p, this, questFlags(p));
        return n != null && World.containsNPC(n) && !n.hasFinished() && !n.isDead() ? n : null;
    }
    /** "A shapeshifter appears and knocks you back from the ball!": the first form rises (the fight restarts from it). */
    void appear(Player p) {
        if (!Native950QuestReach.ready(p) || !(at(p, SHED_OPEN) || at(p, FIGHTING))) return;
        retireForms(p);
        NPC n = Native950QuestKills.summonBoss(p, this, 0, EXPERIMENT[0], EXPERIMENT_TILE, profile(0));
        if (n == null) return;
        set(p, FIGHTING, 0);
        p.sendMessage("<col=eb2f2f>A shapeshifter appears and knocks you back from the ball!</col>");
    }
    /** Reaching for the ball mid-fight: "The shapeshifter glares at you. You feel slightly weakened." */
    void glare(Player p) {
        p.sendMessage("<col=eb2f2f>The shapeshifter glares at you. You feel slightly weakened.</col>");
        // APPROXIMATED: the wiki says the combat stats are decreased but not by how much; each drops one level (never below 1).
        for (int skill : new int[]{Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.RANGE, Skills.MAGIC}) {
            int level = p.getSkills().getLevel(skill);
            if (level > 1) p.getSkills().set(skill, level - 1);
        }
    }
    /** Cache combat params (641, 14, 29, 2865, 26, 2848 = water weakness); wiki life points, Attack/Defence levels, melee. */
    static Native950NpcCombatProfile profile(int form) {
        return Native950QuestKills.bossProfile(EXPERIMENT[form], EXPERIMENT_LP[form], EXPERIMENT_LEVELS[form], EXPERIMENT_LEVELS[form], Native950CombatStyles.MELEE, 1);
    }
    void retireForms(Player p) { for (int t = 0; t < EXPERIMENT.length; t++) Native950QuestKills.retire(p, this, t); p.getTemporaryAttributtes().remove(NEXT_FORM); }
    static int form(NPC n) { if (n != null) for (int i = 0; i < EXPERIMENT.length; i++) if (n.getId() == EXPERIMENT[i]) return i; return -1; }

    @Override public void onNpcDeath(Player killer, NPC n) {
        int f = form(n);
        if (f < 0 || killer == null || !Native950QuestKills.ownedKill(killer, n, this, f) || !Native950QuestKills.creditOnce(this, killer, n, EXPERIMENT[f])) return;
        if (!at(killer, FIGHTING) || questFlags(killer) != f) return;
        if (f == EXPERIMENT.length - 1) {
            set(killer, DEFEATED, 0);
            killer.sendMessage("You finally defeat the shapeshifter.");
            return;
        }
        set(killer, FIGHTING, f + 1);
        killer.sendMessage(f == 0 ? "The shapeshifter's body begins to deform..." : f == 1 ? "The shapeshifter's body begins to twist..." : "The shapeshifter's body pulses...");
        killer.getTemporaryAttributtes().put(NEXT_FORM, new WorldTile(n.getX(), n.getY(), n.getPlane()));
    }
    /** The next form rises where the last one fell, on the tick after its death (no NPC is added inside the combat tick). */
    private void nextForm(Player p) {
        Object where = p.getTemporaryAttributtes().get(NEXT_FORM);
        if (!(where instanceof WorldTile)) return;
        p.getTemporaryAttributtes().remove(NEXT_FORM);
        if (!at(p, FIGHTING) || !shed(p) || p.isDead()) return;
        int f = questFlags(p);
        WorldTile tile = World.isFloorFree(0, ((WorldTile) where).getX(), ((WorldTile) where).getY(), 2) ? (WorldTile) where : EXPERIMENT_TILE;
        NPC n = Native950QuestKills.summonBoss(p, this, f, EXPERIMENT[f], tile, profile(f));
        if (n == null) return;
        p.sendMessage("<col=eb2f2f>The shapeshifter turns into a " + FORM_NAMES[f] + "!</col>");
    }

    // ================================================================= Nora T. Hagg and the garden
    /** A tile of the garden paths, the porch yard and the fountain court (not the house, not the lane, not the shed). */
    static boolean garden(WorldTile t) {
        if (!Native950QuestReach.inside(t, 0, 2893, 3359, 2925, 3376)) return false;
        if (t.getX() <= 2899 && t.getY() >= 3366) return false;                       // the house and its back porch
        return !Native950QuestReach.inside(t, 0, 2897, 3362, 2923, 3364);             // the lane itself
    }
    static boolean lane(NPC n) { return Native950QuestReach.npcIn(n, NORA, 0, 2896, 3361, 2924, 3365); }
    /** Nora as the Taverley table placed her (896, the lane), found from her region at most every 25 ticks. */
    NPC nora() {
        if (nora != null && World.containsNPC(nora) && !nora.hasFinished() && lane(nora)) return nora;
        nora = null;
        long now = Native950QuestNpcs.tick();
        if (now - noraScan < 25) return null;
        noraScan = now;
        java.util.List<Integer> indexes = World.getRegion(new WorldTile(WEST_END, LANE_Y, 0).getRegionId()).getNPCsIndexes();
        if (indexes == null) return null;                                         // Taverley not loaded (no NPCs registered yet)
        for (int index : indexes) {
            NPC n = World.getNPCs().get(index);
            if (n != null && !n.hasFinished() && lane(n)) { nora = n; break; }
        }
        return nora;
    }
    int noraDirection() { return noraDirection; }
    /** Patrol: end to end along the lane, turning at each statue. */
    @Override public void worldTick() {
        NPC n = nora();
        if (n == null || n.isDead()) return;
        if (!n.isNative950Movable()) {
            try { n.enableNative950Movement(); } catch (RuntimeException e) { return; }
        }
        if (n.hasWalkSteps()) return;
        if (n.getX() >= EAST_END) noraDirection = -1;
        else if (n.getX() <= WEST_END) noraDirection = 1;
        n.addWalkSteps(noraDirection > 0 ? EAST_END : WEST_END, LANE_Y, EAST_END - WEST_END + 1, true);
    }
    /**
     * Nora sees {@code p}: they are on a garden tile, in front of her (the side she walks towards, or level with her),
     * and the straight line between them crosses no tile that blocks projectiles (hedges, statues). The flower beds in
     * the hedge rows block walking only, so they do not hide anyone.
     */
    boolean sees(NPC witch, Player p) {
        if (witch == null || p == null || witch.isDead() || p.getPlane() != 0 || !garden(p)) return false;
        if ((p.getX() - witch.getX()) * noraDirection < 0) return false;
        return clearLine(witch.getX(), witch.getY(), p.getX(), p.getY());
    }
    /** Bresenham line between two tiles; true when no tile strictly between them blocks projectiles. */
    static boolean clearLine(int x0, int y0, int x1, int y1) {
        int dx = Math.abs(x1 - x0), dy = Math.abs(y1 - y0), sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1, err = dx - dy, x = x0, y = y0;
        while (true) {
            if (x == x1 && y == y1) return true;
            int e2 = 2 * err;
            if (e2 > -dy) { err -= dy; x += sx; }
            if (e2 < dx) { err += dx; y += sy; }
            if (x == x1 && y == y1) return true;
            int mask = World.getMask(0, x, y);
            if (mask == -1 || (mask & (Flags.OBJ_BLOCKSFLY | Flags.FLOOR_BLOCKSWALK)) != 0) return false;
        }
    }
    @Override public void playerTick(Player p) {
        if (p == null || p.getPlane() != 0) return;
        if (p.getTemporaryAttributtes().get(NEXT_FORM) != null) nextForm(p);
        Object caught = p.getTemporaryAttributtes().get(CAUGHT);
        if (caught instanceof Long) { spell(p, (Long) caught); return; }
        if (!garden(p) || p.isDead()) return;
        NPC witch = nora();
        if (sees(witch, p)) catchPlayer(p, witch);
    }
    /** "Stop! Thief!": the player is held where they stand; the spell follows next tick. */
    void catchPlayer(Player p, NPC witch) {
        p.getTemporaryAttributtes().put(CAUGHT, Native950QuestNpcs.tick() + 1);
        Native950QuestScene.begin(p, 4);
        witch.setNextFaceEntity(p);
        witch.setNextForceTalk(new ForceTalk("Stop! Thief!"));
    }
    private void spell(Player p, long due) {
        if (Native950QuestNpcs.tick() < due) return;
        NPC witch = nora();
        if (witch != null) witch.setNextForceTalk(new ForceTalk("Klarata, sepptento, valkan!"));
        teleportOut(p);
    }
    /** Klarata, sepptento, valkan: outside the front door; a shed key carried before the shed is unlocked is lost. */
    void teleportOut(Player p) {
        p.getTemporaryAttributtes().remove(CAUGHT);
        Native950QuestScene.end(p);
        if (at(p, GARDEN_OPEN) && p.getInventory().containsItem(SHED_KEY, 1))
            Native950QuestExchange.exchange(p, new Item[]{new Item(SHED_KEY)}, new Item[0], () -> word(p), () -> at(p, GARDEN_OPEN), () -> { });
        p.resetWalkSteps();
        p.setNextWorldTile(new WorldTile(OUTSIDE));
    }

    // ================================================================= player lifecycle
    @Override public void onLogin(Player p) {
        if (at(p, STARTED)) Native950QuestKills.retire(p, this, MOUSE_TAG);
        int s = stage(p);
        if (s > 0 && s < COMPLETE) refreshGuide(p);
    }
    @Override public void onLogout(Player p) {
        if (p.getTemporaryAttributtes().get(CAUGHT) != null) teleportOut(p);
        retireForms(p);
        Native950QuestKills.retire(p, this, MOUSE_TAG);
        Native950QuestGuide.clearIfOwned(p, KEY);
    }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p);
        if (s == STARTED) {
            if (!carries(p, HOUSE_KEY))
                return Native950QuestGuide.Target.object(PLANT_TILE, POTTED_PLANT, "Look under the potted plant for the house key.");
            if (!carries(p, MAGNET))
                return Native950QuestGuide.Target.object(CUPBOARD_TILE, CUPBOARD,
                        "Enter with the house key, reach the cellar cupboard, and take the magnet.");
            if (mouse(p) != null)
                return Native950QuestGuide.Target.npc(MOUSE_HOLE_TILE, "Use the magnet on the mouse.", MOUSE);
            return Native950QuestGuide.Target.object(MOUSE_HOLE_TILE, MOUSE_HOLE,
                    "Lure the mouse with cheese, then attach the magnet.");
        }
        if (s == GARDEN_OPEN) {
            if (!carries(p, SHED_KEY))
                return Native950QuestGuide.Target.object(FOUNTAIN_TILE, FOUNTAIN, "Check the fountain for the shed key.");
            return Native950QuestGuide.Target.object(SHED_DOOR_TILE, SHED_DOOR, "Unlock the shed with the shed key.");
        }
        if (s == SHED_OPEN || s == FIGHTING) {
            if (s == FIGHTING && liveExperiment(p) != null)
                return Native950QuestGuide.Target.npc(EXPERIMENT_TILE, "Defeat every form of the shapeshifter.", EXPERIMENT[questFlags(p)]);
            return Native950QuestGuide.Target.tile(BALL_TILE, "Take Harvey's ball from the shed.");
        }
        if (s == DEFEATED || s == BALL_TAKEN) {
            if (!carries(p, BALL) && !Native950QuestExchange.owns(p, BALL))
                return Native950QuestGuide.Target.tile(BALL_TILE, "Pick up Harvey's ball in the shed.");
            return Native950QuestGuide.Target.npc(HARVEY_TILE, "Return the ball to Harvey west of Falador.", HARVEY, HARVEY_BALL);
        }
        return null;
    }

    static boolean carries(Player p, int itemId) {
        return p.getInventory().containsItem(itemId, 1) || Native950QuestExchange.owns(p, itemId);
    }
    @Override public void onPlayerDeath(Player p) {
        p.getTemporaryAttributtes().remove(CAUGHT);
        retireForms(p);
    }

    // ================================================================= cache
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (q.points != 4 || q.members || !q.prerequisites.isEmpty() || !q.skills.isEmpty() || q.pointRequirement != 0 || variable() != QUEST_VARP || varbit()
                || started() != STARTED || completed() != COMPLETE || !"6,325 Constitution XP".equals(q.text(7818))
                || !"Talk to Harvey, the crying boy west of Falador.".equals(q.text(7814))
                || !"A little boy has lost his ball in the garden of an unpleasant local witch.".equals(q.text(5968)))
            throw new IllegalStateException("Witch's House definition/reward text changed");
        int[] npcs = {HARVEY, HARVEY_BALL, NORA, MOUSE, EXPERIMENT[0], EXPERIMENT[1], EXPERIMENT[2], EXPERIMENT[3]};
        String[] names = {"Harvey", "Harvey", "Nora T. Hagg", "Mouse", "Witch's experiment", "Witch's experiment (second form)",
                "Witch's experiment (third form)", "Witch's experiment (fourth form)"};
        for (int i = 0; i < npcs.length; i++) if (!names[i].equals(NPCDefinitions.getNPCDefinitions(npcs[i]).name)) throw new IllegalStateException("Witch's House NPC changed " + npcs[i]);
        if (!"Talk to".equals(NPCDefinitions.getNPCDefinitions(HARVEY).menuOptions[0]) || !"Talk to".equals(NPCDefinitions.getNPCDefinitions(HARVEY_BALL).menuOptions[0]))
            throw new IllegalStateException("Harvey's menu changed");
        int[] levels = {16, 23, 37, 49};
        for (int i = 0; i < EXPERIMENT.length; i++) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(EXPERIMENT[i]);
            if (d.combatLevel != levels[i] || !"Attack".equals(d.menuOptions[1]) || d.size != 2) throw new IllegalStateException("Witch's experiment changed " + EXPERIMENT[i]);
        }
        NPCDefinitions multi = NPCDefinitions.getNPCDefinitions(HARVEY_MULTI);
        if (multi.varId != QUEST_VARP || !Arrays.equals(multi.transformTo, new int[]{HARVEY, HARVEY, HARVEY, HARVEY, HARVEY, HARVEY, HARVEY, HARVEY_BALL, -1}))
            throw new IllegalStateException("Harvey multi-NPC changed");
        int[] items = {BALL, HOUSE_KEY, MAGNET, SHED_KEY, CHEESE, LEATHER_GLOVES, CABBAGE, LEATHER_BOOTS, NEEDLE, THREAD};
        String[] itemNames = {"Ball", "House key", "Magnet", "Shed key", "Cheese", "Leather gloves", "Cabbage", "Leather boots", "Needle", "Thread"};
        for (int i = 0; i < items.length; i++) if (!itemNames[i].equals(Native950CacheItems.definition(items[i]).getName()) || Native950CacheItems.definition(items[i]).noted)
            throw new IllegalStateException("Witch's House item changed " + items[i]);
        Object[][] locs = {{FRONT_DOOR, "Door", "Open"}, {GARDEN_DOOR, "Door", "Open"}, {SHED_DOOR, "Door", "Open"}, {GATE_NORTH, "Gate", "Open"},
                {GATE_SOUTH, "Gate", "Open"}, {POTTED_PLANT, "Potted plant", "Look under"}, {CUPBOARD, "Cupboard", "Open"}, {CUPBOARD_OPEN, "Cupboard", "Search"},
                {STAIRS_UP, "Stairs", "Climb up"}, {STAIRS_DOWN, "Stairs", "Climb down"}, {CRATE, "Crate", "Search"}, {CRATE_2, "Crate", "Search"}};
        for (Object[] l : locs) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions((Integer) l[0]);
            if (!l[1].equals(d.name) || d.options == null || !l[2].equals(d.options[0])) throw new IllegalStateException("Witch's House loc changed " + l[0]);
        }
        ObjectDefinitions open = ObjectDefinitions.getObjectDefinitions(CUPBOARD_OPEN), fountain = ObjectDefinitions.getObjectDefinitions(FOUNTAIN);
        if (!"Shut".equals(open.options[1]) || !"Fountain".equals(fountain.name) || !"Check".equals(fountain.options[1])) throw new IllegalStateException("Cupboard/fountain changed");
        ObjectDefinitions hole = ObjectDefinitions.getObjectDefinitions(MOUSE_HOLE);
        if (hole.configFileId != MOUSE_HOLE_VARBIT || !Arrays.equals(hole.transforms, new int[]{MOUSE_HOLE_FORM, MOUSE_HOLE_FORM_2, -1})
                || !"Mouse hole".equals(ObjectDefinitions.getObjectDefinitions(MOUSE_HOLE_FORM).name) || !"Mouse hole".equals(ObjectDefinitions.getObjectDefinitions(MOUSE_HOLE_FORM_2).name))
            throw new IllegalStateException("Mouse hole multiloc changed");
        if (VarBitDefinitions.getClientVarpBitDefinitions(MOUSE_HOLE_VARBIT).baseVar != GRIM_TALES_VARP) throw new IllegalStateException("Mouse hole varbit moved");
    }
}
