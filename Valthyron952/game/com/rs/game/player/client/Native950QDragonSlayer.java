package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import com.rs.utils.Utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Dragon Slayer (catalogue key 4, definition 66): RS3 wiki <a href="https://runescape.wiki/w/Dragon_Slayer">Dragon Slayer</a>,
 * its Quick guide, <a href="https://runescape.wiki/w/Transcript:Dragon_Slayer">Transcript:Dragon Slayer</a> and the pages of
 * every NPC, item and object used here, read 23 Sep 2026. The conversations are in {@link Native950QDragonSlayerTalk}.
 *
 * <p><b>Stages are varp 2268's own values</b> (started 1, completed 10). The cache pins three of them: multi-NPC 748 shows
 * Cabin boy Jenkins on the Lady Lumbridge at 0-7, 6082 shows Ned on the ship at 7-10 and 6083 shows Ned on Crandor at 8-10.
 * So 7 = Ned has the map and waits on the ship, 8 = shipwrecked on Crandor (Jenkins died), and the rest are chosen
 * monotonic inside [1, 10]: 1 accepted, 2 Oziach set the task, 3 the Guildmaster explained the map, ship and shield,
 * 4 bought the Lady Lumbridge, 5 repaired her deck, 6 Ned agreed and asked for the map, 9 Elvarg slain, 10 complete. The
 * map parts, the shield and the ship can be done in any order from stage 3, so they are items and flags, not stages.
 *
 * <p><b>Melzar's Maze</b> was moved underground on 19 January 2026 (wiki update history); the 950 map holds the reworked
 * floors at x 2890-2913, y 9573-9595 (planes 0-2) and the unchanged basement at x 2921-2941, y 9639-9659. The floors are the
 * old surface floors shifted by (-30, +6335): the old pins of the maze monsters and the old ground-floor ladders line up
 * with the reworked scenery under that shift, which is how the floors' cross-links to the basement are placed here.
 */
final class Native950QDragonSlayer extends Native950QuestBase {
    static final int KEY = 4, DEFINITION = 66, VARP = 2268, DECK_VARBIT = 10415;
    static final int STARTED = 1, OZIACH_TASK = 2, BRIEFED = 3, SHIP_BOUGHT = 4, SHIP_REPAIRED = 5, NED_WAITING = 6, NED_ABOARD = 7,
            ON_CRANDOR = 8, SLAIN = 9, COMPLETE = 10;
    // ---- flags (bits 0-12; bit 30 is the framework's DELIVERED) ----
    static final int TOLD_MELZAR = 1, TOLD_THALZAR = 1 << 1, TOLD_LOZAR = 1 << 2, TOLD_SHIP = 1 << 3, TOLD_SHIELD = 1 << 4, ORACLE = 1 << 5,
            DOOR_BOMB = 1 << 6, DOOR_SILK = 1 << 7, DOOR_CAGE = 1 << 8, DOOR_BOWL = 1 << 9, NED_ASKED = 1 << 10, REPAIRED_AGAIN = 1 << 11, SECRET_DOOR = 1 << 12;
    static final int DOOR_ITEMS = DOOR_BOMB | DOOR_SILK | DOOR_CAGE | DOOR_BOWL;
    static final int EARLY = TOLD_MELZAR | TOLD_THALZAR | TOLD_LOZAR | TOLD_SHIP | TOLD_SHIELD | ORACLE | DOOR_ITEMS | NED_ASKED;

    // ---- NPCs (dumps/npcs.txt names; pinned) ----
    static final int GUILDMASTER = 198, OZIACH = 747, DUKE = 741, ORACLE_NPC = 746, KLARENSE = 744, WORMBRAIN = 745, NED = 918, SHIP_NED = 4475,
            SHIP_NED_MULTI = 6082, CRANDOR_NED_MULTI = 6083, JENKINS_MULTI = 748, CAPTAIN_NED = 6084, JENKINS = 6085, ELVARG = 742,
            MELZAR = 753, RAT_KEY = 6088, RAT_LARGE = 6089, RAT_CUT = 6090, SKELETON_KEY = 6091, SKELETON_SQUARE = 6092, SKELETON_PLAIN = 6093,
            GHOST_KEY = 6094, GHOST_CAPE = 6095, GHOST_HAIR = 6096, GHOST_FLOAT = 6097, GHOST_VEIL = 6098, ZOMBIE_KEY = 6099, ZOMBIE_STRONG = 6100,
            LESSER_DEMON = 6101, BENTNOZE = 4493, WARTFACE = 4494;
    // ---- items ----
    static final int MAP_MELZAR = 1535, MAP_LOZAR = 1536, MAP_THALZAR = 1537, CRANDOR_MAP = 1538, STEEL_NAILS = 1539, SHIELD = 1540, MAZE_KEY = 1542,
            KEY_RED = 1543, KEY_ORANGE = 1544, KEY_YELLOW = 1545, KEY_BLUE = 1546, KEY_MAGENTA = 1547, KEY_GREEN = 1548,
            UNFIRED_BOWL = 1791, MIND_BOMB = 1907, LOBSTER_POT = 301, CRAYFISH_CAGE = 13431, SILK = 950, PLANK = 960, HAMMER = 2347,
            ELVARG_HEAD = 11279, RUNE_PLATEBODY = 45543, STRENGTH_LAMP = 41350, DEFENCE_LAMP = 41351, COINS = 995;
    static final int SHIP_PRICE = 2000, WORMBRAIN_PRICE = 10000, PLANKS = 3, NAILS = 90, LAMP_XP = 18650;
    // ---- objects ----
    static final int TOWER_ENTRANCE = 135620, STONE_STAIRS = 135619, MAZE_DOOR = 2595, RED_DOOR = 2596, ORANGE_DOOR = 2597, YELLOW_DOOR = 2598,
            BLUE_DOOR = 2599, MAGENTA_DOOR = 2600, GREEN_DOOR = 2601, EXIT_DOOR = 2602, BASEMENT_EXIT_DOOR = 32968, MELZAR_CHEST = 2603,
            MELZAR_CHEST_OPEN = 2604, BASEMENT_LADDER_DOWN = 2605, FLOOR_LADDER_DOWN = 1754, TRAPDOOR = 25214, BASEMENT_LADDER = 32015,
            BASEMENT_LADDER_NW = 25038, MAGIC_DOOR = 25115, THALZAR_CHEST = 2587, THALZAR_CHEST_OPEN = 2588, DECK = 103732, DAMAGED_DECK = 102904,
            REPAIRED_DECK = 102907, LOW_WALL = 25161, SECRET_WALL = 2606, BROKEN_LADDER = 1752, PLAIN_DOOR = 1530;
    /** The ladder climb emote Native950ObjectNavigation plays (sequence 828, SHA-pinned there and here). */
    static final int LADDER_SEQUENCE = 828;
    static final int ELVARG_TAG = 0;

    static final WorldTile GUILDMASTER_TILE = new WorldTile(3191, 3362, 0), OZIACH_TILE = new WorldTile(3068, 3516, 0), DUKE_TILE = new WorldTile(3212, 3220, 1),
            ORACLE_TILE = new WorldTile(3013, 3501, 0), KLARENSE_TILE = new WorldTile(3047, 3204, 0), WORMBRAIN_TILE = new WorldTile(3014, 3189, 0),
            DRAYNOR_NED_TILE = new WorldTile(3100, 3257, 0), SHIP_NED_TILE = new WorldTile(3050, 3208, 0), JENKINS_TILE = new WorldTile(3048, 3208, 0),
            CRANDOR_NED_TILE = new WorldTile(2849, 3236, 0), CRANDOR_BEACH = new WorldTile(2850, 3238, 0), SHIP_DOCK = new WorldTile(3048, 3203, 0),
            ELVARG_TILE = new WorldTile(2851, 9634, 0), MAZE_CORRIDOR = new WorldTile(2924, 9584, 0), TOWER_OUTSIDE = new WorldTile(2938, 3246, 0);

    /** Coloured door rows: {object id, x, y, plane, rotation, key item}. The key opens the door in both directions and is used up. */
    static final int[][] COLOURED_DOORS = {
            {RED_DOOR, 2897, 9580, 0, 0, KEY_RED}, {RED_DOOR, 2897, 9584, 0, 0, KEY_RED}, {RED_DOOR, 2897, 9589, 0, 0, KEY_RED},
            {ORANGE_DOOR, 2902, 9583, 1, 0, KEY_ORANGE}, {ORANGE_DOOR, 2902, 9586, 1, 0, KEY_ORANGE}, {ORANGE_DOOR, 2902, 9589, 1, 0, KEY_ORANGE}, {ORANGE_DOOR, 2902, 9592, 1, 0, KEY_ORANGE},
            {YELLOW_DOOR, 2895, 9585, 2, 1, KEY_YELLOW}, {YELLOW_DOOR, 2899, 9585, 2, 1, KEY_YELLOW}, {YELLOW_DOOR, 2902, 9585, 2, 1, KEY_YELLOW}, {YELLOW_DOOR, 2907, 9592, 2, 0, KEY_YELLOW},
            {BLUE_DOOR, 2931, 9644, 0, 0, KEY_BLUE}, {MAGENTA_DOOR, 2929, 9652, 0, 3, KEY_MAGENTA}, {GREEN_DOOR, 2936, 9655, 0, 1, KEY_GREEN}};
    /** One-way exit doors: {object id, x, y, plane, rotation}; the door's own tile is the inner side. */
    static final int[][] EXIT_DOORS = {{EXIT_DOOR, 2909, 9588, 0, 0}, {BASEMENT_EXIT_DOOR, 2931, 9640, 0, 0}, {BASEMENT_EXIT_DOOR, 2927, 9649, 0, 0}, {BASEMENT_EXIT_DOOR, 2924, 9654, 0, 0}};
    /**
     * Climbs between the reworked floors and the basement: {object id, x, y, plane, destX, destY, destPlane, up(1)/down(0)}.
     * The cache stores no destination for these; each lands beside its partner under the (-30, +6335) rework shift. The
     * outside trapdoor (25214 on the walkway around the maze) is NOT a way down: "That trapdoor can only be opened from
     * below." (Transcript:Dragon Slayer, "Outside of Melzar's maze"). Its partner, the basement ladder 25038 in the corridor
     * behind the brown exit doors, climbs up beside it onto that walkway (the wiki's "brown escape door ... to get out of the
     * building"); 2899,9594 itself is the trapdoor's blocked tile, so it lands one tile north.
     */
    static final int[][] CLIMBS = {
            {BASEMENT_LADDER_DOWN, 2903, 9576, 0, 2933, 9641, 0, 0}, {FLOOR_LADDER_DOWN, 2895, 9586, 0, 2925, 9650, 0, 0}, {FLOOR_LADDER_DOWN, 2910, 9593, 0, 2938, 9657, 0, 0},
            {BASEMENT_LADDER, 2924, 9650, 0, 2895, 9585, 0, 1}, {BASEMENT_LADDER_NW, 2928, 9658, 0, 2899, 9595, 0, 1},
            {BASEMENT_LADDER, 2939, 9657, 0, 2910, 9592, 0, 1}};
    static final WorldTile MAGIC_DOOR_OUT = new WorldTile(3049, 9840, 0), MAGIC_DOOR_IN = new WorldTile(3051, 9840, 0);
    /** Key-carrying maze creatures and their key (wiki drop tables: "Always", the marked variant only). */
    static final int[][] KEY_DROPS = {{RAT_KEY, KEY_RED}, {GHOST_KEY, KEY_ORANGE}, {SKELETON_KEY, KEY_YELLOW}, {ZOMBIE_KEY, KEY_BLUE}, {MELZAR, KEY_MAGENTA}, {LESSER_DEMON, KEY_GREEN}};

    /**
     * The maze creatures in the reworked maze (old wiki pins moved by the rework shift; the basement is unchanged) and Ned on
     * Crandor (6083's pin 2849,3235 is a wreck tile: moved one tile north). The three square-shield skeletons (6092) are not
     * placed: the native combat catalogue has no row for them ("missing authored combat row"), so they could not be fought.
     */
    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<>();
        int[][] monsters = {{RAT_KEY, 2900, 9587, 0}, {RAT_LARGE, 2898, 9579, 0}, {RAT_LARGE, 2904, 9589, 0}, {RAT_CUT, 2895, 9591, 0}, {RAT_CUT, 2902, 9585, 0},
                {GHOST_KEY, 2899, 9584, 1}, {GHOST_CAPE, 2896, 9589, 1}, {GHOST_HAIR, 2897, 9586, 1}, {GHOST_FLOAT, 2900, 9588, 1}, {GHOST_VEIL, 2895, 9590, 1},
                {SKELETON_KEY, 2894, 9586, 2}, {SKELETON_PLAIN, 2898, 9588, 2}, {SKELETON_PLAIN, 2903, 9591, 2},
                {ZOMBIE_KEY, 2932, 9642, 0}, {ZOMBIE_STRONG, 2933, 9640, 0}, {MELZAR, 2929, 9649, 0}, {LESSER_DEMON, 2936, 9650, 0}};
        for (int[] m : monsters) rows.add(Native950QuestSpawns.at(m[0], m[1], m[2], m[3], m[0] == MELZAR || m[0] == LESSER_DEMON || m[0] == ZOMBIE_KEY || m[0] == ZOMBIE_STRONG ? 1 : 3, 3, null));
        rows.add(Native950QuestSpawns.at(SHIP_NED, CRANDOR_NED_TILE.getX(), CRANDOR_NED_TILE.getY(), 0).shownTo((viewer, n) -> crandorNedShown(viewer)));
        SPAWNS = Collections.unmodifiableList(rows);
    }
    static Native950QDragonSlayer instance;

    Native950QDragonSlayer() { super(KEY, DEFINITION, "Dragon Slayer"); instance = this; }

    // ================================================================================================ state
    @Override protected boolean legal(int stage, int flags) {
        if (flags < 0) return false;
        switch (stage) {
            case 0: case STARTED: case OZIACH_TASK: return flags == 0;
            case BRIEFED: case SHIP_BOUGHT: case SHIP_REPAIRED: case NED_WAITING: case NED_ABOARD: return (flags & ~EARLY) == 0;
            // from the crash on, the ship washes up damaged: a repair (REPAIRED_AGAIN) sails again unless the secret passage was found
            // (Crandor page, "Getting there": the Lady Lumbridge "is only available if the player has not unlocked the secret passage")
            case ON_CRANDOR: case SLAIN: case COMPLETE:
                return (flags & ~(EARLY | REPAIRED_AGAIN | SECRET_DOOR)) == 0 && !((flags & REPAIRED_AGAIN) != 0 && (flags & SECRET_DOOR) != 0);
            default: return false;
        }
    }
    boolean between(Player p, int lo, int hi) { if (p == null || !valid(p)) return false; int s = stage(p); return s >= lo && s <= hi; }
    boolean has(Player p, int flag) { return (questFlags(p) & flag) == flag; }
    /** Adds flag bits at the current stage when the row stays legal (never throws). */
    boolean flag(Player p, int bits) {
        if (!valid(p)) return false;
        int s = stage(p), f = questFlags(p) | bits;
        if (f == questFlags(p)) return true;
        if (!legalRow(s, f | (flags(p) & Native950QuestRewards.DELIVERED))) return false;
        set(p, s, f | (flags(p) & Native950QuestRewards.DELIVERED));
        return true;
    }
    /** The value the client holds for varp 2268 (a malformed row is published as the started value). */
    int shown(Player viewer) { return viewer == null ? 0 : publishedStage(viewer); }
    static boolean crandorNedShown(Player viewer) { Native950QDragonSlayer q = instance; int v = q == null ? 0 : q.shown(viewer); return v >= ON_CRANDOR && v <= COMPLETE; }
    /** Varbit 10415 (varp 2269 bit 10): the Lady Lumbridge's deck multiloc 103732, 0 damaged (102904) or 1 repaired (102907). */
    int deck(Player p) {
        if (p == null || !valid(p)) return 0;
        int s = stage(p);
        return s == SHIP_REPAIRED || s == NED_WAITING || s == NED_ABOARD || s >= ON_CRANDOR && has(p, REPAIRED_AGAIN) ? 1 : 0;
    }
    @Override protected void extraVars(Player p) { writeBit(p, DECK_VARBIT, deck(p)); }
    /** A map piece counts as held when it (or the finished map) is owned anywhere, or the map is already Ned's. */
    boolean holdsPart(Player p, int part) {
        return Native950QuestExchange.owns(p, part) || Native950QuestExchange.owns(p, CRANDOR_MAP) || between(p, NED_ABOARD, COMPLETE);
    }
    /** Map pieces are hunted from the Guildmaster's briefing until the map is handed to Ned. */
    boolean hunting(Player p) { return between(p, BRIEFED, NED_WAITING); }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        switch (stage) {
            case 0: return Arrays.asList("I can start this quest by talking to the Guildmaster in the Champions' Guild,", "south of Varrock. I need 33 quest points.");
            case STARTED: return Arrays.asList("The Guildmaster told me to talk to Oziach, who lives in a hut", "by the cliffs west of Edgeville.");
            case OZIACH_TASK: return Arrays.asList("Oziach will sell me rune platemail if I slay the dragon of Crandor.", "I should ask the Guildmaster how to defeat the dragon.");
            case BRIEFED: case SHIP_BOUGHT: case SHIP_REPAIRED: case NED_WAITING: {
                List<String> l = new ArrayList<>();
                l.add("I need the three pieces of the Crandor map, a ship and a captain,");
                l.add("and protection from the dragon's breath.");
                l.add(stage == BRIEFED ? "Klarense in Port Sarim is selling the Lady Lumbridge." : stage == SHIP_BOUGHT ? "My ship's deck needs 3 planks and 90 steel nails." : "My ship is seaworthy.");
                if (stage == NED_WAITING) l.add("Ned in Draynor Village will sail as soon as I show him the map.");
                return l;
            }
            case NED_ABOARD: return Arrays.asList("Ned is waiting for me on the Lady Lumbridge in Port Sarim.", "I should prepare to face Elvarg before we sail.");
            case ON_CRANDOR: return Arrays.asList("I was shipwrecked on Crandor. Elvarg's lair is in the volcano.", "I must slay her. An anti-dragon shield will protect me.");
            case SLAIN: return Arrays.asList("I have slain Elvarg! I should tell Oziach in Edgeville.");
            default: return Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", "Oziach will now sell me rune platebodies.");
        }
    }
    @Override protected String owedLine(Player p) { return "Oziach in Edgeville is holding your reward: make room in your backpack and talk to him."; }
    static Native950QuestRewards.Reward reward() { return Native950QuestRewards.Reward.of(new Item(STRENGTH_LAMP), new Item(DEFENCE_LAMP), new Item(RUNE_PLATEBODY)); }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (q.points != 2 || q.members || q.pointRequirement != 33 || !q.prerequisites.isEmpty() || !q.skills.isEmpty() || varbit() || variable() != VARP || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Dragon Slayer definition changed");
        if (!"18,650 Strength XP lamp".equals(q.text(7818)) || !"18,650 Defence XP lamp".equals(q.text(7819))
                || !"A rune platebody<br>Anti-dragon shield<br>Access to Crandor, Melzar's Maze and the dragon crest on herald capes".equals(q.text(7823)))
            throw new IllegalStateException("Dragon Slayer reward text changed");
        npc(GUILDMASTER, "Guildmaster"); npc(OZIACH, "Oziach"); npc(DUKE, "Duke Horacio"); npc(ORACLE_NPC, "Oracle"); npc(KLARENSE, "Klarense"); npc(WORMBRAIN, "Wormbrain");
        npc(NED, "Ned"); npc(SHIP_NED, "Ned"); npc(CAPTAIN_NED, "Captain Ned"); npc(JENKINS, "Cabin boy Jenkins"); npc(ELVARG, "Elvarg"); npc(MELZAR, "Melzar the Mad");
        npc(RAT_KEY, "Zombie rat"); npc(RAT_LARGE, "Zombie rat"); npc(RAT_CUT, "Zombie rat"); npc(SKELETON_KEY, "Skeleton"); npc(SKELETON_PLAIN, "Skeleton");
        for (int g = GHOST_KEY; g <= GHOST_VEIL; g++) npc(g, "Ghost");
        npc(ZOMBIE_KEY, "Zombie"); npc(ZOMBIE_STRONG, "Zombie"); npc(LESSER_DEMON, "Lesser demon"); npc(BENTNOZE, "General Bentnoze"); npc(WARTFACE, "General Wartface");
        // the three stage-bearing multi-NPCs on varp 2268
        multi(SHIP_NED_MULTI, new int[]{-1, -1, -1, -1, -1, -1, -1, SHIP_NED, SHIP_NED, SHIP_NED, SHIP_NED, -1});
        multi(CRANDOR_NED_MULTI, new int[]{-1, -1, -1, -1, -1, -1, -1, -1, SHIP_NED, SHIP_NED, SHIP_NED, -1});
        multi(JENKINS_MULTI, new int[]{JENKINS, JENKINS, JENKINS, JENKINS, JENKINS, JENKINS, JENKINS, JENKINS, -1});
        if (!"Attack".equals(NPCDefinitions.getNPCDefinitions(ELVARG).menuOptions[1]) || NPCDefinitions.getNPCDefinitions(ELVARG).size != 4 || NPCDefinitions.getNPCDefinitions(ELVARG).combatLevel != 63)
            throw new IllegalStateException("Elvarg changed");
        int[] items = {MAP_MELZAR, MAP_LOZAR, MAP_THALZAR, CRANDOR_MAP, STEEL_NAILS, SHIELD, MAZE_KEY, KEY_RED, KEY_ORANGE, KEY_YELLOW, KEY_BLUE, KEY_MAGENTA, KEY_GREEN,
                UNFIRED_BOWL, MIND_BOMB, LOBSTER_POT, CRAYFISH_CAGE, SILK, PLANK, HAMMER, ELVARG_HEAD, RUNE_PLATEBODY, STRENGTH_LAMP, DEFENCE_LAMP, COINS};
        String[] names = {"Map part", "Map part", "Map part", "Crandor map", "Steel nails", "Anti-dragon shield", "Maze key", "Key", "Key", "Key", "Key", "Key", "Key",
                "Bowl (unfired)", "Wizard's mind bomb", "Lobster pot", "Crayfish cage", "Silk", "Plank", "Hammer", "Elvarg's head", "Rune platebody", "Strength XP lamp", "Defence XP lamp", "Coins"};
        for (int i = 0; i < items.length; i++)
            if (!names[i].equals(Native950CacheItems.definition(items[i]).getName()) || Native950CacheItems.definition(items[i]).noted)
                throw new IllegalStateException("Dragon Slayer item changed " + items[i]);
        for (int lamp : new int[]{STRENGTH_LAMP, DEFENCE_LAMP})
            if (Native950CacheItems.definition(lamp).getCSOpcode(58) != LAMP_XP * 10 || Native950CacheItems.definition(lamp).getCSOpcode(124) != 40)
                throw new IllegalStateException("Dragon Slayer lamp changed " + lamp);
        if (Native950CacheItems.definition(STRENGTH_LAMP).getCSOpcode(4242) != Skills.STRENGTH || Native950CacheItems.definition(DEFENCE_LAMP).getCSOpcode(4242) != Skills.DEFENCE)
            throw new IllegalStateException("Dragon Slayer lamp skills changed");
        object(TOWER_ENTRANCE, "Tower entrance", "Enter"); object(STONE_STAIRS, "Stone stairs", "Climb"); object(MAZE_DOOR, "Door", "Open");
        object(RED_DOOR, "Red door", "Open"); object(ORANGE_DOOR, "Orange door", "Open"); object(YELLOW_DOOR, "Yellow door", "Open"); object(BLUE_DOOR, "Blue door", "Open");
        object(MAGENTA_DOOR, "Magenta door", "Open"); object(GREEN_DOOR, "Green door", "Open"); object(EXIT_DOOR, "Exit door", "Open"); object(BASEMENT_EXIT_DOOR, "Exit door", "Open");
        object(MELZAR_CHEST, "Chest", "Open"); object(MELZAR_CHEST_OPEN, "Chest", "Search"); object(BASEMENT_LADDER_DOWN, "Ladder", "Climb-down");
        object(FLOOR_LADDER_DOWN, "Ladder", "Climb down"); object(TRAPDOOR, "Trapdoor", "Open"); object(BASEMENT_LADDER, "Ladder", "Climb-up"); object(BASEMENT_LADDER_NW, "Ladder", "Climb-up");
        object(MAGIC_DOOR, "Magic door", "Open"); object(THALZAR_CHEST, "Chest", "Open"); object(THALZAR_CHEST_OPEN, "Chest", "Search");
        object(DAMAGED_DECK, "Damaged deck", "Repair"); object(LOW_WALL, "Wall", "Climb-over"); object(SECRET_WALL, "Wall", "Open"); object(BROKEN_LADDER, "Ladder", "Climb up");
        object(PLAIN_DOOR, "Door", "Open");
        if (!"Repaired deck".equals(ObjectDefinitions.getObjectDefinitions(REPAIRED_DECK).name)) throw new IllegalStateException("Repaired deck changed");
        ObjectDefinitions deck = ObjectDefinitions.getObjectDefinitions(DECK);
        if (deck.configFileId != DECK_VARBIT || !Arrays.equals(deck.transforms, new int[]{DAMAGED_DECK, REPAIRED_DECK, -1})) throw new IllegalStateException("Lady Lumbridge deck multiloc changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(DECK_VARBIT);
        if (bit.baseVar != 2269 || bit.startBit != 10 || bit.endBit != 10) throw new IllegalStateException("Deck varbit changed");
        if (!"Close".equals(ObjectDefinitions.getObjectDefinitions(MELZAR_CHEST_OPEN).options[1]) || !"Close".equals(ObjectDefinitions.getObjectDefinitions(THALZAR_CHEST_OPEN).options[1]))
            throw new IllegalStateException("Open chests changed");
    }
    private static void npc(int id, String name) { if (!name.equals(NPCDefinitions.getNPCDefinitions(id).name)) throw new IllegalStateException("Dragon Slayer NPC changed " + id); }
    private static void multi(int id, int[] forms) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (d.varId != VARP || !Arrays.equals(d.transformTo, forms)) throw new IllegalStateException("Dragon Slayer multi-NPC changed " + id);
    }
    private static void object(int id, String name, String option) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (!name.equals(d.name) || d.options == null || !option.equals(d.options[0])) throw new IllegalStateException("Dragon Slayer object changed " + id);
    }

    // ================================================================================================ ids
    @Override public int[] npcIds() {
        return new int[]{GUILDMASTER, OZIACH, DUKE, ORACLE_NPC, KLARENSE, WORMBRAIN, NED, SHIP_NED, JENKINS, ELVARG, BENTNOZE, WARTFACE,
                RAT_KEY, RAT_LARGE, RAT_CUT, SKELETON_KEY, SKELETON_PLAIN, GHOST_KEY, GHOST_CAPE, GHOST_HAIR, GHOST_FLOAT, GHOST_VEIL, ZOMBIE_KEY, ZOMBIE_STRONG, MELZAR, LESSER_DEMON};
    }
    @Override public int[] objectIds() {
        return new int[]{TOWER_ENTRANCE, STONE_STAIRS, MAZE_DOOR, RED_DOOR, ORANGE_DOOR, YELLOW_DOOR, BLUE_DOOR, MAGENTA_DOOR, GREEN_DOOR, EXIT_DOOR, BASEMENT_EXIT_DOOR,
                MELZAR_CHEST, MELZAR_CHEST_OPEN, BASEMENT_LADDER_DOWN, FLOOR_LADDER_DOWN, TRAPDOOR, BASEMENT_LADDER, BASEMENT_LADDER_NW, MAGIC_DOOR, THALZAR_CHEST, THALZAR_CHEST_OPEN,
                DECK, LOW_WALL, SECRET_WALL, BROKEN_LADDER, PLAIN_DOOR};
    }
    @Override public int[] itemIds() {
        return new int[]{MAP_MELZAR, MAP_LOZAR, MAP_THALZAR, MAZE_KEY, KEY_RED, KEY_ORANGE, KEY_YELLOW, KEY_BLUE, KEY_MAGENTA, KEY_GREEN, MIND_BOMB, SILK, LOBSTER_POT, CRAYFISH_CAGE, UNFIRED_BOWL};
    }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }
    @Override public WorldTile devTile() { return new WorldTile(3190, 3362, 0); }

    // ================================================================================================ NPC identity
    static boolean at(NPC n, int id, WorldTile home, int radius) { return n != null && n.getId() == id && n.getPlane() == home.getPlane() && n.withinDistance(home, radius); }
    static boolean guildmaster(NPC n) { return at(n, GUILDMASTER, GUILDMASTER_TILE, 6); }
    static boolean oziach(NPC n) { return at(n, OZIACH, OZIACH_TILE, 6); }
    static boolean duke(NPC n) { return at(n, DUKE, DUKE_TILE, 8); }
    static boolean oracle(NPC n) { return at(n, ORACLE_NPC, ORACLE_TILE, 8); }
    static boolean klarense(NPC n) { return at(n, KLARENSE, KLARENSE_TILE, 6); }
    static boolean wormbrain(NPC n) { return at(n, WORMBRAIN, WORMBRAIN_TILE, 8); }
    static boolean draynorNed(NPC n) { return at(n, NED, DRAYNOR_NED_TILE, 6); }
    /** The city population's Ned on the Lady Lumbridge stands in for multi-NPC 6082 (shown at varp 2268 = 7-10). */
    static boolean shipNed(NPC n) { return n != null && n.getId() == NED && Native950QuestReach.inside(n, 0, 3042, 3206, 3055, 3212); }
    /** Cabin boy Jenkins on the ship: multi-NPC 748's child (shown at 0-7). */
    static boolean shipJenkins(NPC n) { return n != null && n.getId() == JENKINS && Native950QuestReach.inside(n, 0, 3042, 3206, 3055, 3212); }
    static boolean crandorNed(NPC n) { return at(n, SHIP_NED, CRANDOR_NED_TILE, 6); }
    static boolean general(NPC n) { return n != null && (n.getId() == BENTNOZE || n.getId() == WARTFACE) && n.getPlane() == 0 && n.withinDistance(new WorldTile(2957, 3512, 0), 10); }

    /**
     * The world-5-6 table still places the maze's zombie rats, ghosts and skeletons at their pre-rework surface pins beside the
     * tower entrance (planes 1-2 floating over open ground since the maze moved underground on 19 January 2026); the maze's
     * creatures are this module's underground spawns, so those stale surface rows are hidden (and so neither targets nor attackers).
     */
    static boolean staleSurfaceMazeCreature(NPC n) {
        int id = n.getId();
        return id >= RAT_KEY && id <= GHOST_VEIL && n.getX() >= 2915 && n.getX() <= 2945 && n.getY() >= 3235 && n.getY() <= 3265;
    }
    @Override public boolean visible(Player viewer, NPC n) {
        if (viewer == null || n == null) return true;
        if (n.getId() == ELVARG) return Native950QuestNpcs.owner(n) != null; // the lair's data-spawn Elvarg is replaced by the owner's private one
        if (staleSurfaceMazeCreature(n)) return false;
        if (shipNed(n)) { int v = shown(viewer); return v >= NED_ABOARD && v <= COMPLETE; }
        if (shipJenkins(n)) return shown(viewer) <= NED_ABOARD;
        return super.visible(viewer, n);
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null || option != 1 || !"Talk to".equals(n.getNative950MenuOption(1)) || !valid(p)) return false;
        int s = stage(p);
        if (guildmaster(n) || oziach(n)) return true;
        if (duke(n)) return s >= BRIEFED && s <= SLAIN && has(p, TOLD_SHIELD) || s == COMPLETE;
        if (oracle(n)) return hunting(p) && has(p, TOLD_THALZAR) && !holdsPart(p, MAP_THALZAR);
        if (wormbrain(n)) return hunting(p) && !holdsPart(p, MAP_LOZAR);
        if (general(n)) return hunting(p) && has(p, TOLD_LOZAR) && !holdsPart(p, MAP_LOZAR);
        if (klarense(n)) return s == BRIEFED && has(p, TOLD_SHIP) || s >= SHIP_BOUGHT;
        if (draynorNed(n)) return s >= BRIEFED && s <= NED_ABOARD || s == COMPLETE;
        if (shipNed(n)) return s >= NED_ABOARD;
        if (shipJenkins(n)) return s >= SHIP_BOUGHT && s <= NED_ABOARD;
        if (crandorNed(n)) return s >= ON_CRANDOR;
        return false;
    }
    @Override public String topic(Player p, NPC n) {
        if (duke(n)) return "I seek a shield that will protect me from dragonbreath.";
        if (oracle(n)) return "I seek a piece of the map to the island of Crandor.";
        if (general(n)) return "I've heard that one of your number has got hold of part of a map.";
        if (draynorNed(n)) return at(p, COMPLETE) ? "How did you get back from Crandor?"
                : has(p, NED_ASKED) || between(p, NED_WAITING, NED_ABOARD) ? "Will you take me to Crandor now, then?" : "You're a sailor? Could you take me to the island of Crandor?";
        return null;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> Native950QDragonSlayerTalk.script(this, p, n), () -> Native950QuestReach.nearNpc(p, n)));
    }
    @Override public String shopRefusal(Player p, NPC merchant) {
        if (!oziach(merchant) || status(p) == 2) return null;
        return stage(p) >= OZIACH_TASK ? "I'm not sellin' ye anything till you've slayed that dragon! Now be off wi' ye." : "I ain't got nothing to sell ye, adventurer. Leave me be!";
    }

    // ================================================================================================ combat
    @Override public String attackRefusal(Player p, NPC n) {
        if (n != null && n.getId() == ELVARG && Native950QuestNpcs.owner(n) != p) return "You can't attack that.";
        return null;
    }
    @Override public void onNpcDeath(Player killer, NPC n) {
        if (n == null || killer == null) return;
        if (n.getId() == ELVARG) {
            if (!Native950QuestKills.ownedKill(killer, n, this, ELVARG_TAG) || !Native950QuestKills.creditOnce(this, killer, n, ELVARG) || !at(killer, ON_CRANDOR)) return;
            set(killer, SLAIN, questFlags(killer)); // a repaired ship stays repaired (REPAIRED_AGAIN is legal from 8 to 10)
            killer.getTemporaryAttributtes().put(HEAD_PENDING, new WorldTile(n));
            return;
        }
        if (n.getId() == WORMBRAIN) {
            // "Attack Wormbrain ... which will cause the piece to drop on the floor" (wiki; "Only dropped during the quest")
            if (!Native950QuestKills.creditOnce(this, killer, n, WORMBRAIN) || !hunting(killer) || holdsPart(killer, MAP_LOZAR) || dropped(killer, MAP_LOZAR, n)) return;
            if (Native950QuestGroundItems.spawnPrivate(killer, MAP_LOZAR, 1, new WorldTile(n.getX(), n.getY(), n.getPlane())) != null) killer.sendMessage("Wormbrain drops a map piece on the floor.");
            return;
        }
        for (int[] row : KEY_DROPS) {
            if (n.getId() != row[0]) continue;
            if (!Native950QuestKills.creditOnce(this, killer, n, row[0]) || dropped(killer, row[1], n)) return;
            Native950QuestGroundItems.spawnPrivate(killer, row[1], 1, new WorldTile(n.getX(), n.getY(), n.getPlane()));
            return;
        }
    }
    /**
     * True when the death drop already left this key for the killer: drops-950.tsv (the wiki drop tables) carries the red,
     * orange and yellow keys as ALWAYS rows and runs before the quest hook, so the quest only adds a key the table lacks.
     */
    static boolean dropped(Player killer, int item, NPC n) {
        for (com.rs.game.item.floor.FloorItem f : World.getRegion(n.getRegionId()).getGroundItemsSafe())
            if (f != null && f.getId() == item && f.getTile() != null && f.getTile().getPlane() == n.getPlane() && f.getTile().withinDistance(n, Math.max(1, n.getSize()))
                    && (!f.hasOwner() || killer.getUsername().equalsIgnoreCase(f.getOwner()))) return true;
        return false;
    }
    static final Object HEAD_PENDING = new Object(), BREATH = new Object(), VOYAGE = new Object(), SUMMON_TRY = new Object(), THANKS = new Object(), LAIR_SEEN = new Object();
    /** Oziach's menu after the completion scroll ("Can I buy a rune platebody now, please?" / "Thank you."), offered once the scroll closes. */
    static final class Thanks { final NPC oziach; final long at; Thanks(NPC oziach, long at) { this.oziach = oziach; this.at = at; } }
    static boolean inLair(Player p) { return Native950QuestReach.inside(p, 0, 2820, 9600, 2880, 9670); }
    /** Where the Crandor hole (25154) lands in the lair: "Entering the dungeon" (Transcript:Dragon Slayer). */
    static boolean lairEntry(Player p) { return Native950QuestReach.inside(p, 0, 2826, 9650, 2842, 9664); }
    NPC elvarg(Player p) { NPC e = Native950QuestKills.find(p, this, ELVARG_TAG); return e == null || e.hasFinished() || !World.containsNPC(e) ? null : e; }
    /** Elvarg's quest profile: the cache's own combat params (641 max hit 7200 = 720 life points), the wiki's 21,000 life points, attack/defence 45. */
    static Native950NpcCombatProfile elvargProfile() { return Native950QuestKills.bossProfile(ELVARG, 21000, 45, 45, Native950CombatStyles.MELEE, 1); }
    NPC summonElvarg(Player p) {
        NPC e = elvarg(p);
        if (e != null && !e.isDead()) return e;
        if (e != null) Native950QuestKills.retire(p, this, ELVARG_TAG);
        return Native950QuestKills.summonBoss(p, this, ELVARG_TAG, ELVARG, ELVARG_TILE, elvargProfile());
    }
    static boolean inArena(Player p) { return Native950QuestReach.inside(p, 0, 2847, 9620, 2866, 9650); }

    /**
     * Elvarg's dragonfire (APPROXIMATED cadence): while the owner fights her private Elvarg in the arena, she breathes every
     * eighth tick, every fourth when the player keeps out of melee range (the wiki: staying in melee range reduces its
     * frequency). Damage and messages from the wiki: up to 1,000 life points with an anti-dragon shield ("You manage to resist
     * some of the dragonfire."), up to 1,500 without ("You are horribly burned by the dragonfire!") plus a combat-stat and
     * prayer drain; an antifire potion with the shield, or a super antifire, protects fully; Protect from Magic with the
     * shield lowers it to at most 499.
     */
    void dragonfire(Player p, NPC e) {
        long now = Native950QuestNpcs.tick();
        Object last = p.getTemporaryAttributtes().get(BREATH);
        boolean melee = Utils.getDistance(p.getX(), p.getY(), e.getX() + 1, e.getY() + 1) <= 3;
        long every = melee ? 8 : 4;
        if (last instanceof Long && now - (Long) last < every) return;
        p.getTemporaryAttributtes().put(BREATH, now);
        if (!(last instanceof Long)) return; // the first tick of the fight only starts the clock
        Item off = p.getEquipment().getItem(Equipment.SLOT_SHIELD);
        boolean shield = off != null && off.getId() == SHIELD;
        long millis = Utils.currentTimeMillis();
        boolean superAntifire = p.getSuperAntiFire() > millis, antifire = p.getFireImmune() > millis;
        int lifePoints; String message;
        if (superAntifire || antifire && shield) { lifePoints = 0; message = shield ? "Your potion and shield fully protect you from the heat of the dragon's breath." : "Your potion fully protects you from the heat of the dragon's breath."; }
        else if (shield && p.getPrayer() != null && p.getPrayer().isMageProtecting()) { lifePoints = Utils.random(500); message = "Your prayers resist some of the dragonfire."; }
        else if (shield) { lifePoints = Utils.random(1001); message = "You manage to resist some of the dragonfire."; }
        else if (antifire) { lifePoints = Utils.random(901); message = "Your potion slightly protects you from the heat of the dragon's breath."; }
        else { lifePoints = Utils.random(1501); message = "You are horribly burned by the dragonfire!"; drain(p); }
        p.sendMessage(message);
        int engine = lifePoints / Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP;
        if (engine > 0) p.applyHit(new Hit(e, engine, Hit.HitLook.MAGIC_DAMAGE));
    }
    /** Unprotected dragonfire lowers every combat stat and prayer (wiki: "very swiftly until they are 1 and 0"): a tenth of each base level per breath. */
    static void drain(Player p) {
        for (int skill : new int[]{Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.RANGE, Skills.MAGIC}) {
            int base = p.getSkills().getLevelForXp(skill), now = p.getSkills().getLevel(skill);
            p.getSkills().set(skill, Math.max(1, now - Math.max(1, base / 10)));
        }
        if (p.getPrayer() != null) p.getPrayer().drainPrayer(Math.max(1, p.getSkills().getLevelForXp(Skills.PRAYER)));
    }

    @Override public void playerTick(Player p) {
        if (p == null || !p.isNative950()) return;
        Object voyage = p.getTemporaryAttributtes().get(VOYAGE);
        if (voyage != null && !(p.getDialogueManager().getDialogue() instanceof Native950QuestScript)) { p.getTemporaryAttributtes().remove(VOYAGE); Native950QuestScene.end(p); }
        Object head = p.getTemporaryAttributtes().get(HEAD_PENDING);
        if (head instanceof WorldTile && Native950QuestReach.ready(p)) { p.getTemporaryAttributtes().remove(HEAD_PENDING); deliverHead(p, (WorldTile) head); }
        Object thanks = p.getTemporaryAttributtes().get(THANKS);
        if (thanks instanceof Thanks && !Native950QuestCompletion.isOpen(p)) {
            Thanks t = (Thanks) thanks;
            if (Native950QuestNpcs.tick() - t.at > 200) p.getTemporaryAttributtes().remove(THANKS);
            else if (Native950QuestReach.ready(p) && !p.getDialogueManager().hasDialogue()) {
                p.getTemporaryAttributtes().remove(THANKS);
                if (at(p, COMPLETE) && Native950QuestReach.nearNpc(p, t.oziach)) {
                    Native950FaceLock.lock(p, t.oziach);
                    p.getDialogueManager().startDialogue(new Native950QuestScript(() -> Native950QDragonSlayerTalk.thanks(this, p, t.oziach), () -> Native950QuestReach.nearNpc(p, t.oziach)));
                }
            }
        }
        if (inLair(p)) {
            // "Entering the dungeon: Camera shows Elvarg moving forward." - narrated (the lair's Elvarg is the owner's private one, raised at the wall)
            if (lairEntry(p) && !p.getTemporaryAttributtes().containsKey(LAIR_SEEN) && at(p, ON_CRANDOR) && Native950QuestReach.ready(p) && !p.getDialogueManager().hasDialogue()) {
                p.getTemporaryAttributtes().put(LAIR_SEEN, Boolean.TRUE);
                boxLine(p, "Elvarg moves forward.");
            }
        } else p.getTemporaryAttributtes().remove(LAIR_SEEN);
        NPC e = elvarg(p);
        if (e == null && inArena(p) && at(p, ON_CRANDOR) && Native950QuestReach.ready(p)) {
            // back in the arena without her (a relog or a death retired the private Elvarg): she rises again, at most every 10 ticks
            Object tried = p.getTemporaryAttributtes().get(SUMMON_TRY);
            long now = Native950QuestNpcs.tick();
            if (!(tried instanceof Long) || now - (Long) tried >= 10) { p.getTemporaryAttributtes().put(SUMMON_TRY, now); e = summonElvarg(p); }
        }
        if (e != null && !e.isDead() && !p.isDead() && at(p, ON_CRANDOR) && inArena(p) && p.getPlane() == e.getPlane()) dragonfire(p, e);
        else p.getTemporaryAttributtes().remove(BREATH);
    }
    /** "You cut off Elvarg's head as proof of your victory!" - into the backpack, or at the owner's feet when it is full. */
    void deliverHead(Player p, WorldTile corpse) {
        if (!at(p, SLAIN)) return;
        p.sendMessage("You cut off Elvarg's head as proof of your victory!");
        if (Native950QuestExchange.owns(p, ELVARG_HEAD)) return;
        if (!Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(ELVARG_HEAD)}, () -> word(p), () -> at(p, SLAIN), () -> { }))
            Native950QuestGroundItems.spawnPrivate(p, ELVARG_HEAD, 1, new WorldTile(p));
    }
    /**
     * Elvarg's head "disappears after the Dragon Slayer quest" (wiki, Elvarg's head, update of 7 March 2022), also "from the
     * bank" when it was banked instead of shown to Oziach: every head in the backpack and the bank is removed once the quest
     * is complete (at completion and at login). The backpack goes through the inventory owner; the modern bank is one compact
     * tab (Native950Containers' shape), rebuilt without the head the way its placeholder sweep rebuilds it. Returns how many.
     */
    int discardHeads(Player p) {
        if (!at(p, COMPLETE)) return 0;
        int removed = 0;
        for (int i = 0; i < 28 && Native950QuestExchange.ordinaryHeld(p, ELVARG_HEAD, 1) && Native950Skilling.consumeItem(p, ELVARG_HEAD, 1); i++) removed++;
        com.rs.game.player.Bank bank = p.getBank();
        if (bank != null && bank.bankTabs != null && bank.bankTabs.length == 1 && bank.bankTabs[0] != null) {
            Item[] tab = bank.bankTabs[0];
            int kept = 0;
            for (Item i : tab) if (i == null || i.getId() != ELVARG_HEAD) kept++; else removed += i.getAmount();
            if (kept != tab.length) {
                Item[] next = new Item[kept]; int at = 0;
                for (Item i : tab) if (i == null || i.getId() != ELVARG_HEAD) next[at++] = i;
                bank.bankTabs[0] = next;
            }
        }
        return removed;
    }
    @Override public void onLogin(Player p) {
        if (p != null && p.isNative950() && at(p, COMPLETE)) discardHeads(p);
        if (p != null && valid(p)) {
            int s = stage(p);
            if (s >= STARTED && s < COMPLETE) refreshGuide(p);
        }
    }

    @Override public void onLogout(Player p) { Native950QuestGuide.clearIfOwned(p, KEY); }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p);
        switch (s) {
            case STARTED:
                return Native950QuestGuide.Target.npc(OZIACH_TILE, "Talk to Oziach west of Edgeville.", OZIACH);
            case OZIACH_TASK:
                return Native950QuestGuide.Target.npc(GUILDMASTER_TILE, "Ask the Guildmaster how to slay the dragon.", GUILDMASTER);
            case BRIEFED:
            case SHIP_BOUGHT:
            case SHIP_REPAIRED:
            case NED_WAITING:
                if (hunting(p)) {
                    if (!holdsPart(p, MAP_MELZAR))
                        return Native950QuestGuide.Target.object(TOWER_OUTSIDE, TOWER_ENTRANCE, "Enter Melzar's Maze for the first map piece.");
                    if (!holdsPart(p, MAP_THALZAR))
                        return has(p, TOLD_THALZAR)
                                ? Native950QuestGuide.Target.npc(ORACLE_TILE, "Ask the Oracle for the second map piece.", ORACLE_NPC)
                                : Native950QuestGuide.Target.npc(GUILDMASTER_TILE, "Ask the Guildmaster where to find the second map piece.", GUILDMASTER);
                    if (!holdsPart(p, MAP_LOZAR))
                        return Native950QuestGuide.Target.npc(WORMBRAIN_TILE, "Get the third map piece from Wormbrain in the Port Sarim jail.", WORMBRAIN);
                    Item offHand = p.getEquipment().getItem(Equipment.SLOT_SHIELD);
                    boolean hasShield = Native950QuestExchange.owns(p, SHIELD)
                            || p.getInventory().containsItem(SHIELD, 1) || (offHand != null && offHand.getId() == SHIELD);
                    if (!hasShield)
                        return has(p, TOLD_SHIELD)
                                ? Native950QuestGuide.Target.npc(DUKE_TILE, "Collect an anti-dragon shield from Duke Horacio.", DUKE)
                                : Native950QuestGuide.Target.npc(GUILDMASTER_TILE, "Ask how to protect yourself from dragonfire.", GUILDMASTER);
                }
                if (s == BRIEFED)
                    return Native950QuestGuide.Target.npc(KLARENSE_TILE, "Buy the Lady Lumbridge from Klarense in Port Sarim.", KLARENSE);
                if (s == SHIP_BOUGHT)
                    return Native950QuestGuide.Target.object(SHIP_DOCK, DECK, "Repair the ship's deck (3 planks, 90 steel nails).");
                if (s == SHIP_REPAIRED)
                    return Native950QuestGuide.Target.npc(DRAYNOR_NED_TILE, "Ask Ned in Draynor Village to be your captain.", NED);
                return Native950QuestGuide.Target.npc(DRAYNOR_NED_TILE, "Give Ned the complete Crandor map.", NED);
            case NED_ABOARD:
                return Native950QuestGuide.Target.npc(SHIP_NED_TILE, "Board the Lady Lumbridge and prepare to face Elvarg.", SHIP_NED);
            case ON_CRANDOR:
                return Native950QuestGuide.Target.npc(ELVARG_TILE, "Slay Elvarg in the volcano (wear an anti-dragon shield).", ELVARG);
            case SLAIN:
                return Native950QuestGuide.Target.npc(OZIACH_TILE, "Tell Oziach you slayed Elvarg.", OZIACH);
            default:
                return null;
        }
    }
    @Override public void onPlayerDeath(Player p) { p.getTemporaryAttributtes().remove(BREATH); }

    // ================================================================================================ objects
    static int[] row(int[][] table, WorldObject o) {
        if (o == null) return null;
        for (int[] r : table) if (o.getId() == r[0] && o.getX() == r[1] && o.getY() == r[2] && o.getPlane() == r[3]) return r;
        return null;
    }
    /** The tile across a wall door's edge (rotation 0 west, 1 north, 2 east, 3 south). */
    static WorldTile across(int x, int y, int plane, int rotation) {
        switch (rotation & 3) { case 0: return new WorldTile(x - 1, y, plane); case 1: return new WorldTile(x, y + 1, plane); case 2: return new WorldTile(x + 1, y, plane); default: return new WorldTile(x, y - 1, plane); }
    }
    static WorldTile[] sides(int[] r) { return new WorldTile[]{new WorldTile(r[1], r[2], r[3]), across(r[1], r[2], r[3], r[4])}; }
    static boolean mazeDoor(WorldObject o) { return o != null && o.getId() == MAZE_DOOR && o.getX() == 2912 && o.getY() == 9584 && o.getPlane() == 0; }
    static final WorldTile MAZE_DOOR_OUT = new WorldTile(2912, 9584, 0), MAZE_DOOR_IN = new WorldTile(2911, 9584, 0);
    static boolean tower(WorldObject o) { return o != null && o.getId() == TOWER_ENTRANCE && o.getX() == 2937 && o.getY() == 3246 && o.getPlane() == 0; }
    static boolean stairs(WorldObject o) { return o != null && o.getId() == STONE_STAIRS && o.getX() == 2925 && o.getY() == 9584 && o.getPlane() == 0; }
    static boolean melzarChest(WorldObject o) { return o != null && (o.getId() == MELZAR_CHEST || o.getId() == MELZAR_CHEST_OPEN) && o.getX() == 2935 && o.getY() == 9657 && o.getPlane() == 0; }
    static boolean thalzarChest(WorldObject o) { return o != null && (o.getId() == THALZAR_CHEST || o.getId() == THALZAR_CHEST_OPEN) && o.getX() == 3057 && o.getY() == 9841 && o.getPlane() == 0; }
    static boolean magicDoor(WorldObject o) { return o != null && o.getId() == MAGIC_DOOR && o.getX() == 3050 && o.getY() == 9839 && o.getPlane() == 0; }
    static boolean deck(WorldObject o) { return o != null && o.getId() == DECK && o.getX() == 3048 && o.getY() == 3210 && o.getPlane() == 0; }
    static boolean lowWall(WorldObject o) { return o != null && o.getId() == LOW_WALL && o.getX() == 2846 && (o.getY() == 9635 || o.getY() == 9636) && o.getPlane() == 0; }
    static boolean secretWall(WorldObject o) { return o != null && o.getId() == SECRET_WALL && o.getX() == 2836 && o.getY() == 9600 && o.getPlane() == 0; }
    static final WorldTile SECRET_LAIR_SIDE = new WorldTile(2836, 9600, 0), SECRET_KARAMJA_SIDE = new WorldTile(2836, 9599, 0);
    static WorldTile[] wallSides(WorldObject o) { return new WorldTile[]{new WorldTile(2845, o.getY(), 0), new WorldTile(2847, o.getY(), 0)}; }
    /** The trapdoor on the walkway outside the maze's walls ("Outside of Melzar's maze"). */
    static boolean outsideTrapdoor(WorldObject o) { return o != null && o.getId() == TRAPDOOR && o.getX() == 2899 && o.getY() == 9594 && o.getPlane() == 0; }
    /** The reworked maze's floors and the walkway around them (x 2886-2915, y 9570-9597, planes 0-2). */
    static boolean mazeFloors(WorldObject o) { return o.getX() >= 2886 && o.getX() <= 2915 && o.getY() >= 9570 && o.getY() <= 9597 && o.getPlane() >= 0 && o.getPlane() <= 2; }
    /**
     * Every Ladder 1752 in the maze is the broken ladder (verification round 2): the outside one on the walkway ("The ladder is
     * broken. You can't climb it.", Transcript:Dragon Slayer, "Attempting to climb the outside ladder") and the eight inside,
     * the same loc type, each standing under a Climb-down ladder (1746) of the floor above - the landing of a one-way descent
     * (2900,9576 and 2908,9576 on the ground floor; 2901,9594, 2900,9581, 2911,9576, 2905,9579, 2909,9591 and 2908,9583 on the
     * first). Left to the generic same-tile climb they led back up past the orange and yellow doors (the ghost room's north
     * room and south-west landing reached the skeleton room without an orange key); broken, every wrong door and every
     * descent leads back the way the wiki says ("Only one door leads players to the next floor; the rest will send them back").
     */
    static boolean brokenLadder(WorldObject o) { return o != null && o.getId() == BROKEN_LADDER && mazeFloors(o); }
    /**
     * The ordinary door (1530 at 2906,9592 on the first floor) between the corridor behind the northernmost orange door and the
     * room behind the second one, the room whose ladder climbs to the skeletons. Opened by the generic door owner it made the
     * northernmost orange door (and, over the second floor's hub room, every other orange door) lead to the next floor; the wiki
     * says only one does ("the rest will send them back"), so it stays locked from both sides - the maze door's own refusal
     * "This door is securely locked." (no transcript line exists for this door; see the report's Limitations).
     */
    static boolean lockedDoor(WorldObject o) { return o != null && o.getId() == PLAIN_DOOR && o.getX() == 2906 && o.getY() == 9592 && o.getPlane() == 1; }
    boolean ours(WorldObject o) {
        return row(COLOURED_DOORS, o) != null || row(EXIT_DOORS, o) != null || row(CLIMBS, o) != null || mazeDoor(o) || tower(o) || stairs(o) || melzarChest(o) || thalzarChest(o)
                || magicDoor(o) || deck(o) || lowWall(o) || secretWall(o) || outsideTrapdoor(o) || brokenLadder(o) || lockedDoor(o);
    }
    /**
     * The side of a two-sided door the player stands on ({@code inner} or {@code outer}), or null. Besides the two side tiles
     * themselves it accepts every tile the router's item-on-object walk ({@code ObjectStrategy}, Native950Interactions'
     * itemOnObject) can end on beside the door - e.g. the tile along a wall door's edge (2897,9588 for the north-west red
     * door), or the tiles beside the 3-tile magic door - and names the side by which half of the door that tile lies in.
     */
    static WorldTile sideOf(Player p, WorldObject o, WorldTile inner, WorldTile outer) {
        if (p.matches(inner)) return inner;
        if (p.matches(outer)) return outer;
        if (o == null || p.getPlane() != o.getPlane() || p.getPlane() != inner.getPlane()) return null;
        int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), p.getSize(), new ObjectStrategy(o), false);
        if (steps != 0 || RouteFinder.lastIsAlternative()) return null; // not a tile the door is used from
        int half = inner.getX() != outer.getX() ? (2 * p.getX() - inner.getX() - outer.getX()) * Integer.signum(inner.getX() - outer.getX())
                : (2 * p.getY() - inner.getY() - outer.getY()) * Integer.signum(inner.getY() - outer.getY());
        WorldTile side = half > 0 ? inner : half < 0 ? outer : null;
        return side != null && Math.max(Math.abs(p.getX() - side.getX()), Math.abs(p.getY() - side.getY())) <= 1 ? side : null;
    }

    @Override public boolean matches(WorldObject o, int clickedId, Player p) { return deck(o) && clickedId == (deck(p) == 1 ? REPAIRED_DECK : DAMAGED_DECK); }
    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!ours(o)) return false;
        if (melzarChest(o) || thalzarChest(o)) return option == 1 || option == 2 && (o.getId() == MELZAR_CHEST_OPEN || o.getId() == THALZAR_CHEST_OPEN);
        if (deck(o)) return option == 1 && deck(p) == 0;
        return option == 1;
    }
    @Override public WorldTile approach(Player p, WorldObject o, int option) {
        int[] r = row(COLOURED_DOORS, o);
        if (r == null) r = row(EXIT_DOORS, o);
        if (r != null) { WorldTile[] s = sides(r); return Native950QuestDoors.approach(p, s[0], s[1]); }
        if (mazeDoor(o)) return Native950QuestDoors.approach(p, MAZE_DOOR_OUT, MAZE_DOOR_IN);
        if (magicDoor(o)) return Native950QuestDoors.approach(p, MAGIC_DOOR_OUT, MAGIC_DOOR_IN);
        if (secretWall(o)) return Native950QuestDoors.approach(p, SECRET_LAIR_SIDE, SECRET_KARAMJA_SIDE);
        if (lowWall(o)) { WorldTile[] s = wallSides(o); return Native950QuestDoors.approach(p, s[0], s[1]); }
        return null;
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.ready(p)) return;
        verifyCacheBindings();
        int[] r;
        if ((r = row(COLOURED_DOORS, o)) != null) { colouredDoor(p, o, r, Native950QuestExchange.findOrdinary(p, r[5])); return; }
        if ((r = row(EXIT_DOORS, o)) != null) { exitDoor(p, o, r); return; }
        if ((r = row(CLIMBS, o)) != null) { climb(p, o, r); return; }
        if (mazeDoor(o)) { mazeDoor(p, o, Native950QuestExchange.ordinaryHeld(p, MAZE_KEY, 1)); return; }
        if (tower(o)) { if (Native950QuestReach.beside(p, o)) p.useStairs(-1, new WorldTile(MAZE_CORRIDOR), 0, 1); return; }
        if (stairs(o)) { if (Native950QuestReach.beside(p, o)) p.useStairs(-1, new WorldTile(TOWER_OUTSIDE), 0, 1); return; }
        if (melzarChest(o) || thalzarChest(o)) { chest(p, o, option); return; }
        if (magicDoor(o)) { magicDoorOpen(p, o); return; }
        if (deck(o)) { repair(p, o); return; }
        if (lowWall(o)) { lowWall(p, o); return; }
        if (secretWall(o)) { secretWall(p, o); return; }
        if (outsideTrapdoor(o)) { if (Native950QuestReach.beside(p, o)) p.sendMessage("That trapdoor can only be opened from below."); return; }
        if (brokenLadder(o)) { if (Native950QuestReach.beside(p, o)) p.sendMessage("The ladder is broken. You can't climb it."); return; }
        if (lockedDoor(o) && Native950QuestReach.beside(p, o)) p.sendMessage("This door is securely locked.");
    }
    static void boxLine(Player p, String text) { p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(box(text)), () -> true)); }
    static void npcLine(Player p, int npc, String text) { p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(say(npc, text)), () -> true)); }

    /** A coloured maze door: the matching key (in the backpack slot {@code slot}) takes the player through and disintegrates. */
    void colouredDoor(Player p, WorldObject o, int[] r, int slot) {
        WorldTile[] s = sides(r);
        WorldTile from = sideOf(p, o, s[0], s[1]);
        if (from == null) return;
        if (slot < 0) { p.sendMessage("This door is securely locked."); return; }
        WorldTile dest = new WorldTile(from == s[0] ? s[1] : s[0]);
        if (Native950QuestExchange.exchangeSlot(p, slot, r[5], new Item[0], () -> word(p), () -> sideOf(p, o, s[0], s[1]) == from && Native950QuestReach.current(o),
                () -> p.useStairs(-1, dest, 0, 1)))
            p.sendMessage("The key disintegrates as it unlocks the door.");
    }
    void exitDoor(Player p, WorldObject o, int[] r) {
        WorldTile[] s = sides(r);
        if (p.matches(s[0]) && Native950QuestReach.current(o)) p.useStairs(-1, new WorldTile(s[1]), 0, 1);
        else if (p.matches(s[1])) p.sendMessage("This door is securely locked.");
    }
    void mazeDoor(Player p, WorldObject o, boolean key) {
        WorldTile side = sideOf(p, o, MAZE_DOOR_IN, MAZE_DOOR_OUT);
        if (side == MAZE_DOOR_IN) { if (Native950QuestReach.current(o)) p.useStairs(-1, new WorldTile(MAZE_DOOR_OUT), 0, 1); return; }
        if (side != MAZE_DOOR_OUT) return;
        if (!key) { p.sendMessage("This door is securely locked."); return; }
        if (Native950QuestReach.current(o)) { p.sendMessage("You use the key and the door opens."); p.useStairs(-1, new WorldTile(MAZE_DOOR_IN), 0, 1); }
    }
    void climb(Player p, WorldObject o, int[] r) {
        if (!Native950QuestReach.beside(p, o)) return;
        WorldTile dest = new WorldTile(r[4], r[5], r[6]);
        World.getRegion(dest.getRegionId(), true);
        boolean ladder = o.getId() != TRAPDOOR && Native950ObjectNavigation.verifySequence();
        p.useStairs(ladder ? LADDER_SEQUENCE : -1, dest, ladder ? 1 : 0, ladder ? 2 : 1);
        p.sendMessage(r[7] == 1 ? "You climb up the ladder." : "You climb down the ladder.");
    }
    void chest(Player p, WorldObject o, int option) {
        if (!Native950QuestReach.beside(p, o)) return;
        boolean melzar = melzarChest(o);
        int open = melzar ? MELZAR_CHEST_OPEN : THALZAR_CHEST_OPEN, part = melzar ? MAP_MELZAR : MAP_THALZAR;
        if (o.getId() != open) { // Open
            if (World.isSpawnedObject(o)) return;
            p.faceObject(o);
            World.spawnObjectTemporary(new WorldObject(open, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()), 60000);
            p.sendMessage("You open the chest.");
            if (!melzar) boxLine(p, THALZAR_INSCRIPTION);
            return;
        }
        if (option == 2) { if (World.isSpawnedObject(o)) World.removeObject(o); return; } // Close
        if (!hunting(p) || holdsPart(p, part)) { p.sendMessage("You search the chest but find nothing of interest."); return; }
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(part)}, () -> word(p), () -> hunting(p) && !holdsPart(p, part) && Native950QuestReach.beside(p, o), () -> { }))
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(item(part, "You find a map piece in the chest.")), () -> true));
        else p.sendMessage("You do not have enough space in your backpack.");
    }
    static final String THALZAR_INSCRIPTION = "As you open the chest, you notice an inscription on the lid:<br><br>Here I rest the map to my beloved home. To whoever finds it, I beg of you, let it be. "
            + "I was honour-bound not to destroy the map piece, but I have used all my magical skill to keep it from being recovered. This map leads to the lair of the beast that destroyed my home, "
            + "devoured my family, and burned to a cinder all that I love. But revenge would not benefit me now, and to disturb this beast is to risk bringing its wrath down upon another land. "
            + "I cannot stop you from taking this map piece now, but think on this: if you can slay the Dragon of Crandor, you are a greater hero now than my land ever produced. There is no shame in backing out now.";

    void magicDoorOpen(Player p, WorldObject o) {
        if (p.matches(MAGIC_DOOR_IN)) { if (Native950QuestReach.current(o)) p.useStairs(-1, new WorldTile(MAGIC_DOOR_OUT), 0, 1); return; }
        if (!p.matches(MAGIC_DOOR_OUT)) return;
        if (!valid(p) || (questFlags(p) & DOOR_ITEMS) != DOOR_ITEMS) { p.sendMessage("You can't see any way to open the door."); return; }
        p.sendMessage("The door opens...");
        p.useStairs(-1, new WorldTile(MAGIC_DOOR_IN), 0, 1);
    }
    void repair(Player p, WorldObject o) {
        if (!Native950QuestReach.beside(p, o) || !valid(p)) return;
        int s = stage(p);
        if (s < SHIP_BOUGHT) { npcLine(p, KLARENSE, "Hey, stay off my ship! That's private property!"); return; }
        if (has(p, SECRET_DOOR)) { boxLine(p, "You don't need to mess about with broken ships now that you have found the secret passage from Karamja."); return; }
        // the first repair (stage 4), or again after the wreck - during the quest or after it, while the passage is not open
        // (wiki: "If this passage is not unlocked, you will have to repair the Lady Lumbridge again"; Crandor, "Getting there")
        boolean first = s == SHIP_BOUGHT, again = s >= ON_CRANDOR && !has(p, REPAIRED_AGAIN);
        if (!first && !again) { p.sendMessage("Nothing interesting happens."); return; }
        if (!Native950QuestExchange.ordinaryHeld(p, PLANK, PLANKS) || !Native950QuestExchange.ordinaryHeld(p, STEEL_NAILS, NAILS)
                || !Native950QuestExchange.ordinaryHeld(p, HAMMER, 1) && !Native950Toolbelt.has(p, HAMMER)) {
            p.sendMessage("You need three planks, 90 steel nails and a hammer to repair the deck."); return;
        }
        int keep = flags(p) & Native950QuestRewards.DELIVERED; // a completed quest keeps its delivered rewards bit
        int next = first ? SHIP_REPAIRED : s, nextFlags = first ? questFlags(p) : questFlags(p) | REPAIRED_AGAIN | keep;
        if (!legalRow(next, nextFlags)) return;
        if (Native950QuestExchange.exchange(p, new Item[]{new Item(PLANK, PLANKS), new Item(STEEL_NAILS, NAILS)}, new Item[0], () -> word(p),
                () -> Native950QuestReach.beside(p, o) && at(p, s) && (Native950QuestExchange.ordinaryHeld(p, HAMMER, 1) || Native950Toolbelt.has(p, HAMMER)), () -> set(p, next, nextFlags)))
            boxLine(p, "You nail a final plank over the hole. You have successfully patched the hole in the deck.");
    }
    void lowWall(Player p, WorldObject o) {
        WorldTile[] s = wallSides(o);
        WorldTile to = Native950QuestDoors.other(p, s[0], s[1]);
        if (to == null) return;
        if (!at(p, ON_CRANDOR)) { p.sendMessage("Nothing interesting happens."); return; }
        p.sendMessage("You climb over the low wall.");
        p.useStairs(-1, new WorldTile(to), 0, 1);
        if (to.getX() > o.getX()) summonElvarg(p);
    }
    void secretWall(Player p, WorldObject o) {
        WorldTile to = Native950QuestDoors.other(p, SECRET_LAIR_SIDE, SECRET_KARAMJA_SIDE);
        if (to == null || !valid(p)) return;
        if (!has(p, SECRET_DOOR)) {
            if (!p.matches(SECRET_LAIR_SIDE) || !between(p, ON_CRANDOR, COMPLETE)) { p.sendMessage("Nothing interesting happens."); return; }
            int next = (questFlags(p) | SECRET_DOOR) & ~REPAIRED_AGAIN; // the passage replaces a second voyage
            if (!legalRow(stage(p), next | (flags(p) & Native950QuestRewards.DELIVERED))) return;
            set(p, stage(p), next | (flags(p) & Native950QuestRewards.DELIVERED));
            p.sendMessage("You found a secret door.");
            p.sendMessage("You remember where the secret door is for future reference.");
        }
        p.useStairs(-1, new WorldTile(to), 0, 1);
    }

    // ================================================================================================ items on objects
    static boolean doorItem(int id) { return id == MIND_BOMB || id == SILK || id == LOBSTER_POT || id == CRAYFISH_CAGE || id == UNFIRED_BOWL; }
    static int keyFor(int[] r) { return r[5]; }
    static boolean colouredKey(int id) { return id >= KEY_RED && id <= KEY_GREEN; }
    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (magicDoor(o)) return doorItem(itemId);
        if (mazeDoor(o)) return itemId == MAZE_KEY || colouredKey(itemId);
        if (row(COLOURED_DOORS, o) != null) return colouredKey(itemId) || itemId == MAZE_KEY;
        return false;
    }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (!acceptsItemOnObject(p, o, itemId) || !Native950QuestReach.ready(p)) return;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return;
        verifyCacheBindings();
        int[] r = row(COLOURED_DOORS, o);
        if (r != null) {
            if (itemId != keyFor(r)) { p.sendMessage("Nothing interesting happens."); return; }
            colouredDoor(p, o, r, slot); return;
        }
        if (mazeDoor(o)) { if (itemId == MAZE_KEY) mazeDoor(p, o, true); else p.sendMessage("Nothing interesting happens."); return; }
        if (magicDoor(o)) magicDoorItem(p, o, slot, itemId);
    }
    void magicDoorItem(Player p, WorldObject o, int slot, int itemId) {
        if (sideOf(p, o, MAGIC_DOOR_IN, MAGIC_DOOR_OUT) != MAGIC_DOOR_OUT || !hunting(p)) { p.sendMessage("Nothing interesting happens."); return; }
        int bit = itemId == MIND_BOMB ? DOOR_BOMB : itemId == SILK ? DOOR_SILK : itemId == UNFIRED_BOWL ? DOOR_BOWL : DOOR_CAGE;
        if (has(p, bit)) { p.sendMessage("Nothing interesting happens."); return; }
        String text = itemId == MIND_BOMB ? "You pour the Wizard's Mind Bomb into the opening in the door." : itemId == SILK ? "You put the silk into the opening in the door."
                : itemId == UNFIRED_BOWL ? "You put the unfired bowl into the opening in the door." : "You put the small crustacean cage into the opening in the door.";
        int s = stage(p), next = questFlags(p) | bit;
        if (!legalRow(s, next)) return;
        if (!Native950QuestExchange.exchangeSlot(p, slot, itemId, new Item[0], () -> word(p), () -> sideOf(p, o, MAGIC_DOOR_IN, MAGIC_DOOR_OUT) == MAGIC_DOOR_OUT && at(p, s) && !has(p, bit),
                () -> set(p, s, next))) return;
        p.sendMessage(text);
        if ((next & DOOR_ITEMS) == DOOR_ITEMS) { p.sendMessage("The door opens..."); p.useStairs(-1, new WorldTile(MAGIC_DOOR_IN), 0, 1); }
    }

    // ================================================================================================ items
    static boolean part(int id) { return id == MAP_MELZAR || id == MAP_LOZAR || id == MAP_THALZAR; }
    @Override public boolean handlesPair(Player p, int a, int b) { return part(a) && part(b) && a != b; }
    @Override public boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        if (!handlesPair(p, idA, idB)) return false;
        verifyCacheBindings();
        if (!Native950QuestExchange.ordinaryHeld(p, MAP_MELZAR, 1) || !Native950QuestExchange.ordinaryHeld(p, MAP_LOZAR, 1) || !Native950QuestExchange.ordinaryHeld(p, MAP_THALZAR, 1)) {
            p.sendMessage("You still need one more piece of map."); return false;
        }
        if (!Native950QuestExchange.exchange(p, new Item[]{new Item(MAP_MELZAR), new Item(MAP_LOZAR), new Item(MAP_THALZAR)}, new Item[]{new Item(CRANDOR_MAP)}, () -> word(p), () -> true, () -> { }))
            return false;
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(item(CRANDOR_MAP, "You put the three pieces together and assemble a map that shows the route through the reefs to Crandor.")), () -> true));
        return true;
    }

    // ================================================================================================ the voyage
    /**
     * Ned sails the Lady Lumbridge to Crandor: a narrated scene (the retail cutscene's camera and Elvarg's flight are not
     * verified on this revision) with the transcript's own lines; the {{Qact}} stage directions become box lines. The crash
     * commits stage 8 and puts the player on Crandor's beach beside the wreck. Walking away is impossible during the scene;
     * an interrupted voyage leaves the stage unchanged.
     */
    List<Step> voyage(Player p, int from) {
        final int CN = CAPTAIN_NED;
        return steps(perform(() -> { Native950QuestScene.begin(p, Native950QuestScene.MAX_TICKS); p.getTemporaryAttributtes().put(VOYAGE, Boolean.TRUE); }),
                box("The ship begins to set sail."),
                say(CN, "Ah, it's good to feel the salt spray on my face once again!"),
                say(CN, "And this is a mighty fine ship. She don't look much, but she handles like a dream."),
                me("How much longer until we reach Crandor?"),
                say(CN, "Not long now! According to the chart, we'd be able to see Crandor if it wasn't for the clouds on the horizon."),
                box("Clouds surround the ship."),
                say(JENKINS, "Looks like there's a storm coming up, cap'n. Soon we won't be able to see anything!"),
                say(CN, "Oh, well. The weather had been so good up until now."),
                box("Elvarg appears, flying above the ship."),
                me("Did you see that?"),
                say(CN, "See what?"),
                me("I thought I saw something up above us."),
                box("Elvarg flies over the ship in circles and sets it on fire."),
                say(CN, "It's the dragon!"),
                box("Jenkins panics and catches fire."),
                say(CN, "We're going to sink!"),
                me("Look! Land ahead!"),
                say(CN, "We're going to crash!"),
                box("CRASH!"),
                act(() -> {
                    if (!at(p, from) || from >= ON_CRANDOR && !has(p, REPAIRED_AGAIN)) { Native950QuestScene.end(p); return steps(END); }
                    // the first voyage wrecks the ship at stage 8; a later one (8, 9 or 10) keeps the stage and uses up the repair
                    set(p, from == NED_ABOARD ? ON_CRANDOR : from, (questFlags(p) & ~REPAIRED_AGAIN) | (flags(p) & Native950QuestRewards.DELIVERED));
                    p.setNextWorldTile(new WorldTile(CRANDOR_BEACH));
                    return null;
                }),
                box("You are knocked unconscious and later awake on an ash-strewn beach."),
                perform(() -> { p.getTemporaryAttributtes().remove(VOYAGE); Native950QuestScene.end(p); }));
    }

    // ================================================================================================ tooling
    @Override public String describe(Player p) {
        return super.describe(p) + ", deck " + deck(p) + (elvarg(p) != null ? ", Elvarg summoned" : "");
    }
}
