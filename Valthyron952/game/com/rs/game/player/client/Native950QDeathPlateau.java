package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.utils.Utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Death Plateau (catalogue key 29, definition 140): RS3 wiki "Death Plateau", "Death Plateau/Quick guide" and
 * "Transcript:Death Plateau" (plus Transcript:Commander Denulth, Transcript:Dunstan, Transcript:Ambush Commander,
 * Supply and Demand, Reward lamp, Supplies, The Map, Sabbot's cave, Tunnel (Death Plateau)), read 23 Sep 2026.
 *
 * <p><b>Stages</b> are values of the quest varbit 10848 (bits 0-6 of varp 2337; started 5, completed 65). The
 * multi-NPC 15095 (Sabbot in his cave) is drawn only at 0, 5, 10, 15, 30, 35, 40, 45, 50, 55 and 60, and the three
 * stage multilocs 67574/67576/67578 share that table, so exactly those values are the resting stages (20 and 25 hide
 * Sabbot and are never written); 65 turns on the post-quest Sabbot 15098, the Ambush Commander 15106 and the two
 * ambush archers 15105. Sub-state the client draws: varbit 10849 (bits 7-9) is the rock wall in Sabbot's cave
 * (0 "Rock wall", 1 "Rock Wall" Mine, 2 "Gap" collapsing, 3 "Cavern" Enter) and varbit 10857 (bits 29-31) the
 * supply runs delivered after the quest (0-5, the outpost multilocs 67580-67586). Flags (server only): the rabbit
 * sandwiches handed over, the three quest lamps rubbed, the five supply runs and each run's lamps rubbed, and which
 * of the tunnel route's six crossings already paid their Agility XP.</p>
 */
final class Native950QDeathPlateau extends Native950QuestBase {
    static final int KEY = 29, DEFINITION = 140;
    static final String NAME = "Death Plateau";

    // ---- stages (varbit 10848) ---------------------------------------------------------------------------------
    static final int STARTED = 5, SABBOT_HELPED = 10, BOOTS = 15, SPIKED = 30, SURVEY = 35, SURVEY_READ = 40, WALL_MINED = 45,
            MET_MAP = 50, MAP_ANGRY = 55, MAP_KILLED = 60, COMPLETE = 65;
    static final int[] RESTING = {0, STARTED, SABBOT_HELPED, BOOTS, SPIKED, SURVEY, SURVEY_READ, WALL_MINED, MET_MAP, MAP_ANGRY, MAP_KILLED};

    // ---- flags (bits 0-16) -------------------------------------------------------------------------------------
    /** Sabbot handed over the four rabbit sandwiches (from the first entry into the cavern). */
    static final int SANDWICHES = 1;
    /** How many of the three quest reward lamps were rubbed (so a lost lamp can be replaced, never a rubbed one). */
    static final int QUEST_LAMPS_SHIFT = 1, QUEST_LAMPS_MASK = 3 << QUEST_LAMPS_SHIFT;
    /** Supply runs delivered to the Ambush Commander, 0-5 (published as varbit 10857). */
    static final int RUNS_SHIFT = 3, RUNS_MASK = 7 << RUNS_SHIFT;
    /** Lamps rubbed per supply run: two bits per run 1-5 from bit 7. */
    static final int RUN_LAMPS_SHIFT = 7, RUN_LAMPS_MASK = 0x3ff << RUN_LAMPS_SHIFT;
    static final int MAX_RUNS = 5, LAMPS_PER_RUN = 3;
    /** The six XP-paying crossings of the wiki route, each paid once (bits 17-22, from the cavern on). */
    static final int TUNNEL_SHIFT = 17, TUNNEL_CROSSINGS = 6, TUNNEL_MASK = ((1 << TUNNEL_CROSSINGS) - 1) << TUNNEL_SHIFT;

    // ---- cache ids (names checked in verifyMore, bytes pinned in quest-29-950.properties) -----------------------
    static final int QUEST_VARBIT = 10848, WALL_VARBIT = 10849, RUNS_VARBIT = 10857, BASE_VARP = 2337;
    static final int DENULTH = 1060, DUNSTAN = 1082, SABBOT_MULTI = 15095, SABBOT = 15096, SABBOT_POST_MULTI = 15097, SABBOT_POST = 15098,
            FREDA = 15099, THE_MAP = 15100, THE_MAP_ANGRY = 15101, ARCHER_MULTI_A = 15102, ARCHER_MULTI_B = 15103, AMBUSH_MULTI = 15104,
            ARCHER = 15105, AMBUSH_COMMANDER = 15106;
    static final int CLIMBING_BOOTS = 18788, SPIKED_BOOTS = 3107, SURVEY_ITEM = 23084, RABBIT_SANDWICH = 23065,
            QUEST_LAMP = 23085, FIRST_RUN_LAMP = 23086, FIRST_SUPPLIES = 23091, IRON_BAR = 2351, COINS = 995;
    /** Freda's standard climbing boots after the quest: "Buy standard boots for 12gp." (Transcript:Freda). */
    static final int BOOTS_PRICE = 12;
    /** Rabbit sandwich (wiki item page): "the sandwich itself heals 425 life points"; engine units are life points / 10. */
    static final int SANDWICH_HEAL = 425 / 10;
    /** The ordinary eat sequences (Native950Food: 18001, 18002 in combat), pinned here too. */
    static final int EAT = 18001, EAT_IN_COMBAT = 18002;
    static final int CAVE_ENTRANCE = 34395, ROCK_WALL = 67562, ROCK_WALL_PLAIN = 67563, ROCK_WALL_MINE = 67564, ROCK_WALL_GAP = 67565,
            ROCK_WALL_CAVERN = 67566, CAVERN_EXIT = 67567, CAVE_EXIT = 67568, CLIFFSIDE_HOLE = 67569, CLIFF_UP = 67570,
            TUNNEL_ENTRANCE = 67572, ROCKS = 3748, CLIFF_DOWN = 67674, GAP = 67676, CREVICE = 67678, STEPPING_STONES = 67679, ROPE_SWING = 67752;
    static final int[] WALL_FORMS = {ROCK_WALL_PLAIN, ROCK_WALL_MINE, ROCK_WALL_GAP, ROCK_WALL_CAVERN};
    static final int WALL_PLAIN = 0, WALL_MINE = 1, WALL_GAP = 2, WALL_CAVERN = 3;

    // ---- tiles (wiki map pins and the 950 map; see reports/quests100/death-plateau.md) -------------------------
    static final WorldTile DENULTH_TILE = new WorldTile(2918, 3561, 0), DUNSTAN_TILE = new WorldTile(2926, 3551, 0),
            FREDA_TILE = new WorldTile(2820, 3556, 0), SABBOT_TILE = new WorldTile(2270, 4759, 0), SABBOT_POST_TILE = new WorldTile(3403, 4284, 2),
            AMBUSH_TILE = new WorldTile(2853, 3614, 0);
    static final WorldTile CAVE_ENTRANCE_TILE = new WorldTile(2857, 3578, 0), CAVE_INSIDE = new WorldTile(2269, 4752, 0),
            CAVE_EXIT_TILE = new WorldTile(2268, 4750, 0), CAVE_OUTSIDE = new WorldTile(2859, 3576, 0),
            ROCK_WALL_TILE = new WorldTile(2265, 4758, 0), BESIDE_WALL = new WorldTile(2267, 4759, 0),
            CAVERN_EXIT_TILE = new WorldTile(3404, 4285, 2), TUNNEL_START = new WorldTile(3405, 4283, 2),
            HOLE_TILE = new WorldTile(3436, 4239, 2), TUNNEL_END = new WorldTile(3434, 4240, 2),
            TUNNEL_ENTRANCE_TILE = new WorldTile(2853, 3618, 0), ROCKS_TILE = new WorldTile(2846, 3620, 0), OVERLOOK = new WorldTile(2854, 3617, 0),
            MAP_SPAWN = new WorldTile(2856, 3615, 0), PLATEAU = new WorldTile(2858, 3596, 0);
    /**
     * The two archers beside the Ambush Commander (wiki "Archer (Burthorpe)": "One of the two archers by the Ambush
     * Commander"; no map pin): the 910 spawn file's rows for the multi-NPCs 15102 and 15103 (drawn as Archer 15105 at 65),
     * from its triple whose commander tile is not the wiki pin 2853,3614 the commander now stands on.
     */
    static final WorldTile ARCHER_A_TILE = new WorldTile(2852, 3613, 0), ARCHER_B_TILE = new WorldTile(2854, 3614, 0);

    /**
     * The tunnel's one-off obstacles (950 map: every stand tile is on the walkable side of its obstacle and the walk route
     * between two stand tiles across an obstacle is refused, so nothing can be skipped by walking). The wiki gives only
     * the total: "You also in total will receive 48 Agility experience for completing these." It is split evenly over
     * the route's six crossings (8 each, the Death Plateau cliffside shortcut's own value), each paid once, in the
     * route's direction (flag bits 17-22); the jump down, the reverse crossings and the dead-end ledge pay nothing.
     */
    static final Obstacle[] OBSTACLES = {
            new Obstacle(CLIFF_DOWN, 3406, 4281, 2, t(3406, 4282, 2), t(3406, 4279, 1), true, -1),
            new Obstacle(CLIFF_UP, 3405, 4280, 1, t(3406, 4279, 1), t(3406, 4282, 2), true, -1),
            new Obstacle(GAP, 3421, 4280, 1, t(3420, 4280, 1), t(3422, 4280, 1), false, 0),
            new Obstacle(CREVICE, 3434, 4276, 1, t(3434, 4278, 1), t(3434, 4274, 1), false, 1),
            new Obstacle(ROPE_SWING, 3432, 4261, 1, t(3435, 4261, 1), t(3429, 4261, 1), false, 2),
            new Obstacle(STEPPING_STONES, 3421, 4260, 1, t(3423, 4260, 1), t(3415, 4260, 1), true, 3),
            new Obstacle(STEPPING_STONES, 3417, 4260, 1, t(3415, 4260, 1), t(3423, 4260, 1), true, -1),
            new Obstacle(GAP, 3417, 4253, 1, t(3417, 4254, 1), t(3417, 4252, 1), false, 4),
            new Obstacle(CLIFF_UP, 3422, 4237, 1, t(3421, 4238, 1), t(3425, 4238, 2), true, 5),
            new Obstacle(CLIFF_DOWN, 3423, 4239, 2, t(3424, 4239, 2), t(3421, 4239, 1), true, -1),
            new Obstacle(CLIFF_UP, 3438, 4268, 1, t(3437, 4270, 1), t(3440, 4270, 2), true, -1),
            new Obstacle(CLIFF_DOWN, 3439, 4270, 2, t(3440, 4270, 2), t(3437, 4270, 1), true, -1),
    };
    static final double CROSSING_XP = 8;

    /** The Map (wiki infobox): 2,050 life points, attack and defence 7, melee; max hit, speed, accuracy, armour and weakness from the cache params. */
    static final int MAP_LIFE_POINTS = 2050, MAP_ATTACK = 7, MAP_DEFENCE = 7;
    /** "3x 100 XP reward lamps" (quest), "15x 180 XP" (five supply runs of three). */
    static final double QUEST_LAMP_XP = 100, RUN_LAMP_XP = 180;
    /** Supply and Demand: the n-th trip needs combat level 10, 12, 14, 16, 18. */
    static final int[] RUN_COMBAT = {10, 12, 14, 16, 18};

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(new Item(QUEST_LAMP), new Item(QUEST_LAMP), new Item(QUEST_LAMP));

    /** The cache's multi-NPC tables for the quest varbit (verified in verifyMore): which values draw which child. */
    private static final boolean[] SABBOT_SHOWN = new boolean[128], POST_SHOWN = new boolean[128];
    static {
        for (int v : RESTING) SABBOT_SHOWN[v] = true;
        POST_SHOWN[COMPLETE] = true;
    }

    private static WorldTile t(int x, int y, int plane) { return new WorldTile(x, y, plane); }

    Native950QDeathPlateau() { super(KEY, DEFINITION, NAME); }

    /** The registered module (tests and the dialogue helper reach the one instance the registry built). */
    static Native950QDeathPlateau module() {
        Native950QuestRegistry.Native950Quest q = Native950QuestRegistry.implementation(KEY);
        if (!(q instanceof Native950QDeathPlateau)) throw new IllegalStateException("Death Plateau is not registered: " + q);
        return (Native950QDeathPlateau) q;
    }

    // =================================================================================================== state
    @Override protected boolean legal(int stage, int flags) {
        switch (stage) {
            case 0: case STARTED: case SABBOT_HELPED: case BOOTS: case SPIKED: case SURVEY: case SURVEY_READ: return flags == 0;
            case WALL_MINED: case MET_MAP: case MAP_ANGRY: case MAP_KILLED: return (flags & ~(SANDWICHES | TUNNEL_MASK)) == 0;
            case COMPLETE: return completeFlags(flags);
            default: return false;
        }
    }
    static boolean completeFlags(int flags) {
        if ((flags & ~(SANDWICHES | QUEST_LAMPS_MASK | RUNS_MASK | RUN_LAMPS_MASK | TUNNEL_MASK)) != 0) return false;
        int runs = runs(flags);
        if (runs > MAX_RUNS) return false;
        for (int run = 1; run <= MAX_RUNS; run++) if (runLampsRubbed(flags, run) > 0 && run > runs) return false;
        return true;
    }
    static int runs(int flags) { return (flags & RUNS_MASK) >>> RUNS_SHIFT; }
    static int questLampsRubbed(int flags) { return (flags & QUEST_LAMPS_MASK) >>> QUEST_LAMPS_SHIFT; }
    static int runLampsRubbed(int flags, int run) { return (flags >>> (RUN_LAMPS_SHIFT + 2 * (run - 1))) & 3; }
    static int withRuns(int flags, int runs) { return (flags & ~RUNS_MASK) | (runs << RUNS_SHIFT); }
    static int withQuestLamps(int flags, int rubbed) { return (flags & ~QUEST_LAMPS_MASK) | (rubbed << QUEST_LAMPS_SHIFT); }
    static int withRunLamps(int flags, int run, int rubbed) {
        int shift = RUN_LAMPS_SHIFT + 2 * (run - 1);
        return (flags & ~(3 << shift)) | (rubbed << shift);
    }
    /** The supplies crate / reward lamp id of supply run {@code run} (1-5): the wiki's versions 1-5 of Supplies and 2-6 of Reward lamp. */
    static int supplies(int run) { return FIRST_SUPPLIES + run - 1; }
    static int runLamp(int run) { return FIRST_RUN_LAMP + run - 1; }

    /** The value the client holds for the quest varbit (the started value for a malformed row). */
    int published(Player p) { return publishedStage(p); }
    /** Rock wall form (varbit 10849) for the current row: plain until the survey is understood, Mine, then the open cavern. */
    int wallForm(Player p) {
        if (!valid(p)) return WALL_PLAIN;
        int s = stage(p);
        return s >= WALL_MINED ? WALL_CAVERN : s == SURVEY_READ ? WALL_MINE : WALL_PLAIN;
    }
    @Override protected void extraVars(Player p) {
        writeBit(p, WALL_VARBIT, wallForm(p));
        writeBit(p, RUNS_VARBIT, valid(p) && stage(p) == COMPLETE ? runs(questFlags(p)) : 0);
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        switch (stage) {
            case 0: return Arrays.asList("I can start this quest by speaking to Commander Denulth", "at the Burthorpe training camp.");
            case STARTED: return Arrays.asList("Commander Denulth needs another way up to Death Plateau.", "I should speak to Sabbot in his cave north-west of Burthorpe.");
            case SABBOT_HELPED: return Arrays.asList("Sabbot says his wife Freda has a survey of the caves.", "Her house is along the path to the west of his cave.");
            case BOOTS: return Arrays.asList("Freda wants her climbing boots re-spiked.", "Dunstan, east of Burthorpe Castle, can do it.");
            case SPIKED: return Arrays.asList("Dunstan has spiked Freda's boots.", "I should take them back to Freda.");
            case SURVEY: return Arrays.asList("Freda gave me her survey of the caves.", "I should read it, or ask Sabbot about it.");
            case SURVEY_READ: return Arrays.asList("There is a weak point in the west wall of Sabbot's cave.", "I should mine through it.");
            case WALL_MINED: return Arrays.asList("I have broken into a cavern behind Sabbot's cave.", "I should see where the tunnel leads.");
            case MET_MAP: return Arrays.asList("A troll called The Map is at the end of the tunnel.", "I should deal with him.");
            case MAP_ANGRY: return Arrays.asList("The Map is angry. I must defeat him.");
            case MAP_KILLED: return Arrays.asList("I have defeated The Map.", "I should tell Commander Denulth about the overlook.");
            default: return Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>",
                    Native950QuestRewards.owed(p, this) ? "Commander Denulth is holding my reward lamps." : "Denulth has a repeatable supply delivery task.");
        }
    }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your lamps from Commander Denulth."; }

    // =================================================================================================== cache identity
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE) throw new IllegalStateException("Death Plateau var row changed");
        if (q.points != 1 || !"3 reward lamps (100 XP each)".equals(q.text(7818)) || !"Talk to Denulth for a repeatable delivery task".equals(q.text(7823)))
            throw new IllegalStateException("Death Plateau reward text changed");
        varbitRow(QUEST_VARBIT, 0, 6); varbitRow(WALL_VARBIT, 7, 9); varbitRow(RUNS_VARBIT, 29, 31);
        npc(DENULTH, "Commander Denulth", 1, "Talk to"); npc(DUNSTAN, "Dunstan", 1, "Talk to"); npc(SABBOT, "Sabbot", 1, "Talk to");
        npc(SABBOT_POST, "Sabbot", 1, "Talk to"); npc(FREDA, "Freda", 1, "Talk to"); npc(THE_MAP, "The Map", 1, "Talk to");
        npc(THE_MAP_ANGRY, "The Map", 2, "Attack"); npc(ARCHER, "Archer", 1, "Talk to"); npc(AMBUSH_COMMANDER, "Ambush Commander", 1, "Talk to");
        item(IRON_BAR, "Iron bar", -1, null); item(COINS, "Coins", -1, null); // the eat sequences 18001/18002 are byte-pinned
        multiNpc(SABBOT_MULTI, SABBOT, SABBOT_SHOWN); multiNpc(SABBOT_POST_MULTI, SABBOT_POST, POST_SHOWN);
        multiNpc(AMBUSH_MULTI, AMBUSH_COMMANDER, POST_SHOWN); multiNpc(ARCHER_MULTI_A, ARCHER, POST_SHOWN); multiNpc(ARCHER_MULTI_B, ARCHER, POST_SHOWN);
        item(CLIMBING_BOOTS, "Climbing boots", 1, "Wear"); item(SPIKED_BOOTS, "Spiked boots", 1, "Wear"); item(SURVEY_ITEM, "Survey", 0, "Read");
        item(RABBIT_SANDWICH, "Rabbit sandwich", 0, "Eat"); item(QUEST_LAMP, "Reward lamp", 0, "Rub");
        for (int run = 1; run <= MAX_RUNS; run++) { item(runLamp(run), "Reward lamp", 0, "Rub"); item(supplies(run), "Supplies", 4, "Destroy"); }
        object(CAVE_ENTRANCE, "Cave entrance", "Enter"); object(ROCKS, "Rocks", "Climb"); object(CAVE_EXIT, "Sabbot's cave", "Exit"); object(CAVERN_EXIT, "Cavern", "Exit");
        object(CLIFFSIDE_HOLE, "Cliffside hole", "Exit"); object(TUNNEL_ENTRANCE, "Cave entrance", "Enter"); object(CLIFF_UP, "Cliffside", "Climb");
        object(CLIFF_DOWN, "Cliffside", "Jump-down"); object(GAP, "Gap", "Squeeze-through"); object(CREVICE, "Crevice", "Jump");
        object(STEPPING_STONES, "Stepping stones", "Jump"); object(ROPE_SWING, "Rope swing", "Swing-on");
        object(ROCK_WALL_PLAIN, "Rock wall", null); object(ROCK_WALL_MINE, "Rock Wall", "Mine"); object(ROCK_WALL_GAP, "Gap", null); object(ROCK_WALL_CAVERN, "Cavern", "Enter");
        ObjectDefinitions wall = ObjectDefinitions.getObjectDefinitions(ROCK_WALL);
        if (wall.configFileId != WALL_VARBIT || wall.transforms == null || wall.transforms.length != 5
                || !Arrays.equals(Arrays.copyOf(wall.transforms, 4), WALL_FORMS) || wall.transforms[4] != -1)
            throw new IllegalStateException("Rock wall multiloc 67562 changed: " + Arrays.toString(wall.transforms));
    }
    private static void varbitRow(int id, int low, int high) {
        VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(id);
        if (d.baseVar != BASE_VARP || d.startBit != low || d.endBit != high) throw new IllegalStateException("Varbit " + id + " moved: " + d.baseVar + " " + d.startBit + ".." + d.endBit);
    }
    private static void npc(int id, String name, int option, String label) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.name) || d.menuOptions == null || !label.equals(d.menuOptions[option - 1])) throw new IllegalStateException("NPC " + id + " is not " + name + "/" + label + ": " + d.name);
    }
    private static void multiNpc(int id, int child, boolean[] shown) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (d.varbitId != QUEST_VARBIT || d.transformTo == null) throw new IllegalStateException("Multi-NPC " + id + " no longer follows varbit " + QUEST_VARBIT);
        for (int v = 0; v <= COMPLETE; v++) {
            int form = v < d.transformTo.length - 1 ? d.transformTo[v] : d.transformTo[d.transformTo.length - 1];
            if ((form == child) != shown[v] || form != child && form != -1) throw new IllegalStateException("Multi-NPC " + id + " value " + v + " draws " + form);
        }
    }
    private static void item(int id, String name, int slot, String label) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (!name.equals(d.getName()) || label != null && (d.inventoryOptions == null || !label.equals(d.inventoryOptions[slot])))
            throw new IllegalStateException("Item " + id + " is not " + name + "/" + label + ": " + d.getName());
    }
    private static void object(int id, String name, String label) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        String first = d.options == null ? null : d.options[0];
        if (!name.equals(d.name) || (label == null ? first != null && !"null".equals(first) : !label.equals(first))) throw new IllegalStateException("Object " + id + " is not " + name + "/" + label + ": " + d.name);
    }

    // =================================================================================================== ids and world
    @Override public int[] npcIds() { return new int[]{DENULTH, DUNSTAN, SABBOT, SABBOT_POST, FREDA, THE_MAP, THE_MAP_ANGRY, AMBUSH_COMMANDER, ARCHER}; }
    @Override public int[] objectIds() {
        return new int[]{CAVE_ENTRANCE, CAVE_EXIT, ROCK_WALL, CAVERN_EXIT, CLIFFSIDE_HOLE, TUNNEL_ENTRANCE, ROCKS, CLIFF_UP, CLIFF_DOWN, GAP, CREVICE, STEPPING_STONES, ROPE_SWING};
    }
    @Override public int[] itemIds() {
        int[] ids = new int[4 + 1 + 2 * MAX_RUNS];
        int i = 0; ids[i++] = CLIMBING_BOOTS; ids[i++] = SPIKED_BOOTS; ids[i++] = SURVEY_ITEM; ids[i++] = RABBIT_SANDWICH; ids[i++] = QUEST_LAMP;
        for (int run = 1; run <= MAX_RUNS; run++) { ids[i++] = runLamp(run); ids[i++] = supplies(run); }
        return ids;
    }
    private static final List<Native950QuestSpawns.Spawn> SPAWNS = Collections.unmodifiableList(Arrays.asList(
            Native950QuestSpawns.at(SABBOT, SABBOT_TILE.getX(), SABBOT_TILE.getY(), 0),
            Native950QuestSpawns.at(AMBUSH_COMMANDER, AMBUSH_TILE.getX(), AMBUSH_TILE.getY(), 0),
            // two archers of one id two tiles apart: each row dedupes on its own tile only
            Native950QuestSpawns.at(ARCHER, ARCHER_A_TILE.getX(), ARCHER_A_TILE.getY(), 0, 0, 0, null),
            Native950QuestSpawns.at(ARCHER, ARCHER_B_TILE.getX(), ARCHER_B_TILE.getY(), 0, 0, 0, null)));
    /**
     * Sabbot at his cave's wiki pin (15096, 2270,4759), the Ambush Commander at his pin (2853,3614) and his two archers
     * (see {@link #ARCHER_A_TILE}); every other NPC already stands.
     */
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }
    /** This module's own population (the acceptance's populator). */
    int populate(int region) { return Native950QuestSpawns.ensure(this, region); }

    /** Sabbot in his cave (this module's row), not the 910 spawn file's copies outside it. */
    static boolean caveSabbot(NPC n) { return n != null && n.getId() == SABBOT && SABBOT_TILE.matches(n.getRespawnTile()); }
    /** The 910 spawn file's two stale 15096 rows (data/npcs/spawns.json, wander 5), by their respawn tiles. */
    static final WorldTile[] STALE_SABBOT_TILES = {new WorldTile(2858, 3577, 0), new WorldTile(2892, 10086, 0)};
    static boolean staleSabbot(NPC n) {
        if (n == null || n.getId() != SABBOT) return false;
        for (WorldTile t : STALE_SABBOT_TILES) if (t.matches(n.getRespawnTile())) return true;
        return false;
    }
    static boolean postSabbot(NPC n) { return n != null && n.getId() == SABBOT_POST && n.getPlane() == 2 && n.withinDistance(SABBOT_POST_TILE, 6); }
    static boolean denulth(NPC n) { return n != null && n.getId() == DENULTH && n.getPlane() == 0 && n.withinDistance(DENULTH_TILE, 8); }
    static boolean dunstan(NPC n) { return n != null && n.getId() == DUNSTAN && n.getPlane() == 0 && n.withinDistance(DUNSTAN_TILE, 8); }
    static boolean freda(NPC n) { return n != null && n.getId() == FREDA && n.getPlane() == 0 && n.withinDistance(FREDA_TILE, 8); }
    static boolean ambushCommander(NPC n) { return n != null && n.getId() == AMBUSH_COMMANDER && AMBUSH_TILE.matches(n.getRespawnTile()); }
    /** Which ambush archer this is: 1 (the one by the store room), 2 (the one who enjoys it), 0 for any other NPC. */
    static int ambushArcher(NPC n) {
        if (n == null || n.getId() != ARCHER) return 0;
        return ARCHER_A_TILE.matches(n.getRespawnTile()) ? 1 : ARCHER_B_TILE.matches(n.getRespawnTile()) ? 2 : 0;
    }

    /**
     * Per viewer, the cache's multi-NPC tables: cave Sabbot (15095's child) at the resting stages, the post-quest Sabbot
     * (15097), the Ambush Commander (15104) and his two archers (15102, 15103) at 65. The 910 spawn file's two other
     * Sabbot 15096 rows (2858,3577 outside the cave entrance, 2892,10086) are not where RS3 has him and are never drawn.
     * w1fix: every rule is keyed on its own row (respawn tile or box), never on the id alone: a 15096 or 15098 standing
     * anywhere else is not this quest's to hide.
     */
    @Override public boolean visible(Player viewer, NPC n) {
        if (viewer == null || n == null) return true;
        switch (n.getId()) {
            case SABBOT: return caveSabbot(n) ? SABBOT_SHOWN[shown(viewer)] : !staleSabbot(n);
            case SABBOT_POST: return !postSabbot(n) || POST_SHOWN[shown(viewer)];
            case AMBUSH_COMMANDER: return !ambushCommander(n) || POST_SHOWN[shown(viewer)];
            case ARCHER: return ambushArcher(n) == 0 || POST_SHOWN[shown(viewer)];
            default: return true;
        }
    }
    private int shown(Player viewer) { int v = published(viewer); return v < 0 || v > 127 ? 0 : v; }

    @Override public WorldTile devTile() { return new WorldTile(2919, 3561, 0); }

    // =================================================================================================== NPCs
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (option != 1 || n == null) return false;
        if (denulth(n)) return true;
        if (n.getId() == THE_MAP) return Native950QDeathPlateauEncounter.ownMap(p, n) && valid(p) && stage(p) == MET_MAP;
        if (ambushCommander(n) || ambushArcher(n) > 0) return valid(p) && stage(p) == COMPLETE;
        if (!valid(p)) return false;
        int s = stage(p);
        if (caveSabbot(n)) return s >= STARTED && s <= MAP_KILLED;
        if (freda(n)) return s >= STARTED; // after the quest: her post-quest lines and the 12-coin boots
        if (dunstan(n)) return s == BOOTS || s == SPIKED;
        return false;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        Native950QDeathPlateauTalk.talk(this, p, n);
    }
    @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) {
        if (caveSabbot(n)) return itemId == CLIMBING_BOOTS;
        if (freda(n)) return valid(p) && stage(p) >= STARTED && stage(p) <= MAP_KILLED;
        if (ambushCommander(n)) return itemId >= supplies(1) && itemId <= supplies(MAX_RUNS);
        return false;
    }
    @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        if (caveSabbot(n)) { p.sendMessage("Sabbot has no use for climbing boots, giving them to Freda would be a good idea."); return; }
        Native950FaceLock.lock(p, n);
        if (freda(n)) Native950QDeathPlateauTalk.itemOnFreda(this, p, n, itemId);
        else if (ambushCommander(n)) Native950QDeathPlateauTalk.suppliesOnCommander(this, p, n, itemId);
    }
    @Override public void onNpcDeath(Player killer, NPC n) { Native950QDeathPlateauEncounter.died(this, killer, n); }

    // =================================================================================================== items
    @Override public boolean handlesItem(Player p, int id, String option) {
        if (id == SURVEY_ITEM) return "Read".equalsIgnoreCase(option);
        // The food table (Native950Food, cooking-heal-950.tsv) has no rabbit sandwich row: until it does, the quest's own
        // food is eaten here; once the table admits it, this claim steps aside and the ordinary food owner eats it.
        if (id == RABBIT_SANDWICH) return "Eat".equalsIgnoreCase(option) && !Native950Food.supports(RABBIT_SANDWICH);
        return (id == QUEST_LAMP || id >= runLamp(1) && id <= runLamp(MAX_RUNS)) && "Rub".equalsIgnoreCase(option);
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != id) return;
        if (id == RABBIT_SANDWICH) { eatSandwich(p, slot); return; } // eating does not stop a walk: its own readiness
        if (!Native950QuestReach.ready(p)) return;
        verifyCacheBindings();
        if (id == SURVEY_ITEM) { readSurvey(p); return; }
        Native950QDeathPlateauLamps.rub(this, p, slot, id);
    }
    /**
     * "Eat" a rabbit sandwich: 425 life points (wiki "Rabbit sandwich"), with {@link Native950Food}'s rules for an
     * ordinary food - its readiness and refusal lines, the 1.8 s food delay, the eat sequence (18002 in combat), its two
     * chat lines - and the exact clicked slot consumed through the native container transaction.
     */
    void eatSandwich(Player p, int slot) {
        if (p == null || !p.isNative950() || !p.isActive() || p.hasFinished() || p.isDead() || p.isLocked() || p.closeInterfaceLocked
                || p.isNative950ForceMovementActive() || p.getNextForceMovement() != null || p.getNextWorldTile() != null || p.hasTeleported()
                || p.getEmotesManager().getNextEmoteEnd() >= Utils.currentTimeMillis()) { p.sendMessage("You cannot eat right now."); return; }
        Native950Containers c = Native950Skilling.containers(p);
        Item item = p.getInventory().getItem(slot);
        if (c == null || !c.ownsInventory(p) || item == null || item.getId() != RABBIT_SANDWICH || item.getAmount() != 1 || !Native950QuestExchange.ordinary(item)) {
            p.sendMessage("The item in that slot has changed."); return;
        }
        if (p.getFoodDelay() > Utils.currentTimeMillis()) { p.sendMessage("You need to wait a moment before eating again."); return; }
        verifyCacheBindings();
        if (!p.getControlerManager().handleItemOption1(item, RABBIT_SANDWICH, slot) || !p.getControlerManager().canDeleteInventoryItem(RABBIT_SANDWICH, 1)) {
            p.sendMessage("You cannot eat that here."); return;
        }
        if (p.getInventory().getItem(slot) != item || item.getId() != RABBIT_SANDWICH || item.getAmount() != 1 || Native950Skilling.containers(p) != c) {
            p.sendMessage("The item in that slot has changed."); return;
        }
        Native950Containers.EquipmentChange plan;
        try {
            plan = c.prepareItemExchange(new int[]{slot}, new int[]{RABBIT_SANDWICH}, new int[]{1}, new Item[0]);
            if (plan == null || plan.result.moved == 0 || plan.commit().moved == 0) return;
        } catch (IllegalArgumentException | IllegalStateException refused) { return; }
        int before = p.getHitpoints();
        p.heal(SANDWICH_HEAL, 0);
        p.addFoodDelay(1800);
        p.getActionManager().setActionDelay(1800 / 1000 + 3);
        p.setNextAnimationForce(new Animation(p.isUnderCombat() ? EAT_IN_COMBAT : EAT));
        p.getPackets().sendGameMessage("You eat the rabbit sandwich.", true);
        if (p.getHitpoints() > before) p.getPackets().sendGameMessage("It heals some health.", true);
    }
    /** "I see...I think I know where to dig now!" APPROXIMATED: the survey's own interface is not decoded, so its picture is not shown. */
    void readSurvey(Player p) {
        if (!valid(p) || stage(p) < SURVEY) { p.sendMessage("Nothing interesting happens."); return; }
        if (at(p, SURVEY)) set(p, SURVEY_READ, 0);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(me("I see...I think I know where to dig now!")), () -> Native950QuestReach.ready(p)));
    }
    /** Climbing boots "cannot be equipped before completing" the quest (wiki "Climbing boots"): worn freely afterwards. */
    @Override public String equipRefusal(Player p, int itemId) {
        if (itemId == CLIMBING_BOOTS && (!valid(p) || stage(p) < COMPLETE)) return "The sherpa's feet must be very small. I can't get them on.";
        if (itemId == SPIKED_BOOTS && valid(p) && stage(p) >= BOOTS && stage(p) < SURVEY) return "Trying to walk in these would be difficult. I'll carry them for now.";
        return null;
    }

    // =================================================================================================== objects
    static Obstacle obstacle(WorldObject o) {
        if (o == null) return null;
        for (Obstacle row : OBSTACLES) if (row.id == o.getId() && row.x == o.getX() && row.y == o.getY() && row.plane == o.getPlane()) return row;
        return null;
    }
    static boolean at(WorldObject o, int id, WorldTile tile) { return o != null && o.getId() == id && tile.matches(o); }
    /** The tunnel's top entrance: the real one, or its copy inside the player's own Map encounter. */
    static boolean tunnelEntrance(Player p, WorldObject o) {
        return o != null && o.getId() == TUNNEL_ENTRANCE && (TUNNEL_ENTRANCE_TILE.matches(o) || Native950QDeathPlateauEncounter.inOwnInstance(p, o));
    }
    /**
     * The rocks up to Troll Country beside the overlook (the real ones and the overlook instance's copy): claimed until
     * Denulth is told (stages 0-60); after the quest the climb belongs to whatever owns the Troll Country route.
     */
    boolean overlookRocks(Player p, WorldObject o) {
        return o != null && o.getId() == ROCKS && (ROCKS_TILE.matches(o) || Native950QDeathPlateauEncounter.inOwnInstance(p, o)) && valid(p) && stage(p) <= MAP_KILLED;
    }
    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (option != 1 || o == null) return false;
        return overlookRocks(p, o) || at(o, CAVE_ENTRANCE, CAVE_ENTRANCE_TILE) || at(o, CAVE_EXIT, CAVE_EXIT_TILE) || at(o, ROCK_WALL, ROCK_WALL_TILE)
                || at(o, CAVERN_EXIT, CAVERN_EXIT_TILE) || at(o, CLIFFSIDE_HOLE, HOLE_TILE) || tunnelEntrance(p, o) || obstacle(o) != null;
    }
    /** The rock wall is drawn by varbit 10849: only the form this player's client draws is accepted. */
    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        return at(o, ROCK_WALL, ROCK_WALL_TILE) && p != null && clickedId == WALL_FORMS[Math.max(0, Math.min(3, p.getVarsManager().getBitValue(WALL_VARBIT)))];
    }
    /** An obstacle is used from the stand tile on the player's side (the nearer one; one-way obstacles from their start). */
    @Override public WorldTile approach(Player p, WorldObject o, int option) {
        Obstacle row = obstacle(o);
        return row == null ? null : row.from(p);
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.ready(p)) return;
        verifyCacheBindings();
        Obstacle row = obstacle(o);
        if (row != null) { cross(p, o, row); return; }
        if (!Native950QuestReach.beside(p, o)) return;
        if (overlookRocks(p, o)) {
            // Transcript: "Attempting to climb over the rocks next to the cave" (before), "Climb rocks" (Finishing up; its
            // warning pop-up is not a verified 950 interface, so only the red game message is sent)
            if (stage(p) == MAP_KILLED) p.sendMessage("<col=eb2f2f>You think you'll be better off trying to get back down to town through the tunnel you came through.</col>");
            else p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(me("That looks dangerous. I'll need a good reason before I venture that way.")),
                    () -> Native950QuestReach.ready(p)));
        }
        else if (at(o, CAVE_ENTRANCE, CAVE_ENTRANCE_TILE)) move(p, CAVE_INSIDE);
        else if (at(o, CAVE_EXIT, CAVE_EXIT_TILE)) move(p, CAVE_OUTSIDE);
        else if (at(o, CAVERN_EXIT, CAVERN_EXIT_TILE)) move(p, BESIDE_WALL);
        else if (at(o, ROCK_WALL, ROCK_WALL_TILE)) rockWall(p, o);
        else if (at(o, CLIFFSIDE_HOLE, HOLE_TILE)) Native950QDeathPlateauEncounter.exitHole(this, p);
        else if (tunnelEntrance(p, o)) {
            if (!valid(p) || stage(p) < MET_MAP) p.sendMessage("It is cold and dark in there. You have no reason to go in.");
            else move(p, TUNNEL_END);
        }
    }
    static void move(Player p, WorldTile to) { p.resetWalkSteps(); p.setNextWorldTile(new WorldTile(to)); }

    /** Sabbot's west wall: Mine (varbit 10849 = 1) at stage 40, Enter the cavern (3) from stage 45. */
    private void rockWall(Player p, WorldObject o) {
        int form = p.getVarsManager().getBitValue(WALL_VARBIT);
        if (form == WALL_CAVERN && valid(p) && stage(p) >= WALL_MINED) { Native950QDeathPlateauTalk.enterCavern(this, p, o); return; }
        if (form != WALL_MINE || !at(p, SURVEY_READ)) { p.sendMessage("Nothing interesting happens."); return; }
        Native950Mining.PickaxeDef pick = Native950Mining.bestPickaxe(p);
        int animation = pick == null ? -1 : Native950Mining.animation(pick);
        if (pick == null || animation < 0) { p.sendMessage("You need a pickaxe to mine this rock."); return; }
        p.getActionManager().setAction(new MineWall(o, animation));
    }

    /** Mining through the wall: the player's own pickaxe swing (a verified 950 sequence), then the collapse. */
    private final class MineWall extends Action {
        final WorldObject wall; final int animation; int ticks;
        MineWall(WorldObject wall, int animation) { this.wall = wall; this.animation = animation; }
        @Override public boolean start(Player p) {
            if (!at(p, SURVEY_READ) || !Native950QuestReach.beside(p, wall)) return false;
            p.setNextFaceWorldTile(new WorldTile(wall.getX(), wall.getY() + 1, wall.getPlane()));
            p.setNextAnimation(new Animation(animation));
            setActionDelay(p, 1);
            return true;
        }
        @Override public boolean process(Player p) { return at(p, SURVEY_READ) && Native950QuestReach.current(wall) && Native950Mining.inReach(p, wall); }
        @Override public int processWithDelay(Player p) {
            if (++ticks < 3) { p.setNextAnimation(new Animation(animation)); return 1; }
            if (!at(p, SURVEY_READ)) return -1;
            set(p, WALL_MINED, 0);
            writeBit(p, WALL_VARBIT, WALL_GAP); // the cache's collapsing form (its own loc animation 16022) before the open cavern
            p.setNextAnimation(new Animation(-1));
            Native950QDeathPlateauTalk.wallCollapsed(Native950QDeathPlateau.this, p);
            return -1;
        }
        @Override public void stop(Player p) { }
    }
    /** After the collapse the cavern form is shown (a relog republishes it from the row anyway). */
    void cavernOpen(Player p) { if (valid(p) && stage(p) >= WALL_MINED && p.getVarsManager().getBitValue(WALL_VARBIT) == WALL_GAP) writeBit(p, WALL_VARBIT, WALL_CAVERN); }

    private void cross(Player p, WorldObject o, Obstacle row) {
        WorldTile from = row.from(p);
        if (from == null || !from.matches(p)) return;
        p.getActionManager().setAction(new Crossing(o, row, from, row.to(from)));
    }
    /**
     * The route crossing's Agility XP, once per crossing and only in the route's direction (from {@code a}): the flag bit
     * and the XP together. An XP-locked player keeps the bit clear, so the XP can still be earned later.
     */
    void payCrossing(Player p, Obstacle row, WorldTile from) {
        if (row.route < 0 || !from.matches(row.a) || !valid(p) || p.isXpLocked()) return;
        int s = stage(p), f = flags(p), bit = 1 << (TUNNEL_SHIFT + row.route);
        if (s < WALL_MINED || (f & bit) != 0 || !legalRow(s, f | bit)) return;
        set(p, s, f | bit);
        p.getSkills().addXp(Skills.AGILITY, CROSSING_XP);
    }
    /**
     * One obstacle: the player faces the far side and is moved there on the next tick, then paid. APPROXIMATED: the
     * 950 sequences of these one-off obstacles are not known, so no animation is played (never a guessed id).
     */
    private final class Crossing extends Action {
        final WorldObject object; final Obstacle row; final WorldTile from, to; boolean moved;
        Crossing(WorldObject object, Obstacle row, WorldTile from, WorldTile to) { this.object = object; this.row = row; this.from = new WorldTile(from); this.to = new WorldTile(to); }
        @Override public boolean start(Player p) {
            if (!from.matches(p) || p.hasWalkSteps()) return false;
            p.setNextFaceWorldTile(to); setActionDelay(p, 1);
            return true;
        }
        @Override public boolean process(Player p) { return Native950QuestReach.current(object) && (from.matches(p) || moved && to.matches(p)); }
        @Override public int processWithDelay(Player p) {
            if (!moved) { moved = true; p.setNextWorldTile(to); return 1; }
            if (to.matches(p)) payCrossing(p, row, from);
            return -1;
        }
        @Override public void stop(Player p) { }
    }

    /** A tunnel obstacle: its object, the two stand tiles, whether it only works from {@code a}, and its route crossing (0-5, -1 none). */
    static final class Obstacle {
        final int id, x, y, plane, route; final WorldTile a, b; final boolean oneWay; final double xp;
        Obstacle(int id, int x, int y, int plane, WorldTile a, WorldTile b, boolean oneWay, int route) {
            this.id = id; this.x = x; this.y = y; this.plane = plane; this.a = a; this.b = b; this.oneWay = oneWay; this.route = route;
            this.xp = route >= 0 ? CROSSING_XP : 0;
        }
        /** The stand tile to use it from: its start for a one-way obstacle, else the side nearer the player. */
        WorldTile from(Player p) {
            if (oneWay) return a;
            if (p.getPlane() != a.getPlane()) return a;
            return distance(p, a) <= distance(p, b) ? a : b;
        }
        WorldTile to(WorldTile from) { return from.matches(a) ? b : a; }
        private static int distance(WorldTile p, WorldTile t) { return Math.max(Math.abs(p.getX() - t.getX()), Math.abs(p.getY() - t.getY())); }
    }

    // =================================================================================================== lifecycle
    @Override public void playerTick(Player p) { Native950QDeathPlateauEncounter.playerTick(this, p); }
    @Override public void onLogin(Player p) {
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }
    @Override public void onLogout(Player p) {
        Native950QDeathPlateauEncounter.forget(p);
        Native950QuestGuide.clearIfOwned(p, KEY);
    }
    @Override public void onPlayerDeath(Player p) { Native950QDeathPlateauEncounter.ownerDied(p); }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p);
        switch (s) {
            case STARTED:
                return Native950QuestGuide.Target.object(CAVE_ENTRANCE_TILE, CAVE_ENTRANCE,
                        "Enter Sabbot's cave and talk to him.");
            case SABBOT_HELPED:
                return Native950QuestGuide.Target.npc(FREDA_TILE, "Ask Freda for her cave survey.", FREDA);
            case BOOTS:
                return Native950QuestGuide.Target.npc(DUNSTAN_TILE, "Ask Dunstan to re-spike Freda's climbing boots.", DUNSTAN);
            case SPIKED:
                return Native950QuestGuide.Target.npc(FREDA_TILE, "Return the spiked boots to Freda.", FREDA);
            case SURVEY:
                return Native950QuestExchange.owns(p, SURVEY_ITEM)
                        ? Native950QuestGuide.Target.npc(SABBOT_TILE, "Read Freda's survey or ask Sabbot about it.", SABBOT)
                        : Native950QuestGuide.Target.npc(FREDA_TILE, "Collect Freda's survey from her house.", FREDA);
            case SURVEY_READ:
                return Native950QuestGuide.Target.object(ROCK_WALL_TILE, ROCK_WALL_MINE, "Mine through the weak rock wall in Sabbot's cave.");
            case WALL_MINED:
                return Native950QuestGuide.Target.object(CAVERN_EXIT_TILE, CAVERN_EXIT, "Follow the tunnel from Sabbot's cavern.");
            case MET_MAP: case MAP_ANGRY:
                return Native950QuestGuide.Target.npc(MAP_SPAWN, "Deal with The Map at the tunnel's end.", THE_MAP, THE_MAP_ANGRY);
            case MAP_KILLED:
                return Native950QuestGuide.Target.npc(DENULTH_TILE, "Tell Commander Denulth about the Death Plateau overlook.", DENULTH);
            default:
                return null;
        }
    }

    // =================================================================================================== helpers
    /** Units of {@code id} held in the backpack, worn and banked. */
    static long ownedCount(Player p, int id) {
        long n = 0;
        for (Item i : p.getInventory().items.getItems()) if (i != null && i.getId() == id) n += i.getAmount();
        for (Item i : p.getEquipment().getItems().getItems()) if (i != null && i.getId() == id) n += i.getAmount();
        if (p.getBank() != null && p.getBank().bankTabs != null)
            for (Item[] tab : p.getBank().bankTabs) if (tab != null) for (Item i : tab) if (i != null && i.getId() == id) n += i.getAmount();
        return n;
    }
    static int held(Player p, int id) { return p.getInventory().items.getNumberOf(id); }
    static Item[] copies(int id, int n) { Item[] out = new Item[n]; for (int i = 0; i < n; i++) out[i] = new Item(id); return out; }
    static List<Integer> list(int... v) { List<Integer> out = new ArrayList<>(); for (int i : v) out.add(i); return out; }
}
