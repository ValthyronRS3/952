package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.ForceTalk;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Plague City (catalogue key 83, definition 58): RS3 wiki <a href="https://runescape.wiki/w/Plague_City">Plague City</a>,
 * <a href="https://runescape.wiki/w/Plague_City/Quick_guide">Plague City/Quick guide</a> and
 * <a href="https://runescape.wiki/w/Transcript:Plague_City">Transcript:Plague City</a>, read 23 Sep 2026.
 *
 * <p><b>Stages</b> are varp 2386's own values: the definition's var row is {started 1, completed 29}; the cache attaches
 * no multi-NPC or multiloc to varp 2386, so the intermediate values are chosen monotonic inside [1, 29] (see
 * {@link #STARTED}..{@link #COMPLETE}). The quest's visible sub-state lives on varp 2387 (no other quest's state variable),
 * whose varbits the cache's own multi-NPCs and multilocs read, and {@link #extraVars} publishes them from the stage:
 * <ul>
 *   <li>11264 (bit 0): 0 = Edmond in his garden (multi-NPC 3213 -&gt; 714), 1 = Edmond in the sewer (3214 -&gt; 714);</li>
 *   <li>11265 (bit 1): 0 = Elena in the plague-house cell (715 -&gt; 3215), 1 = Elena at home (335 -&gt; 3209);</li>
 *   <li>11266 (bit 2): the garden multiloc 2532: 0 = mud patch 11418, 1 = dug hole 11417;</li>
 *   <li>11268 (bits 4-5): the sewer grill multiloc 11422 (0, 1 = grill 11423; 2 = gone) and the ropes 11419-11421
 *       (1 = the rope tied to the grill).</li>
 * </ul>
 *
 * <p><b>Flags</b>: stage 8 may carry {@link #GRILL_TRIED} (the player tried the grill or the pipe, which switches Edmond to
 * his rope line); the completed stage may carry {@link #SCROLL_READ} (A magic scroll read: the Ardougne Teleport unlock).
 */
final class Native950QPlagueCity extends Native950QuestBase {
    static final int KEY = 83, DEFINITION = 58, QUEST_VARP = 2386, SUB_VARP = 2387;
    static final int VARBIT_EDMOND_BELOW = 11264, VARBIT_ELENA_FREED = 11265, VARBIT_HOLE_DUG = 11266, VARBIT_GRILL = 11268;

    // ---- stages (varp 2386) ----------------------------------------------------------------------------------------
    static final int STARTED = 1, MASK = 2, SOFTEN = 3, SOFT = 7, SEWER = 8, ROPE = 9, GRILL_OFF = 10, CITY = 11, BOOK = 12,
            RETURNED = 13, PARENTS = 14, MILLI_TOLD = 15, DOOR_TRIED = 16, ANNOUNCED = 17, NOTE = 18, CURED = 19, WARRANT = 20,
            INSIDE = 21, UNLOCKED = 22, FREED = 23, COMPLETE = 29;
    /** Stage 8 flag: the grill (or the pipe behind it) was tried. */
    static final int GRILL_TRIED = 1;
    /** Completed-stage flag: A magic scroll was read (Ardougne Teleport learnt). */
    static final int SCROLL_READ = 2;

    // ---- NPCs (dumps/npcs.txt names; pinned) ------------------------------------------------------------------------
    static final int EDMOND = 714, ALRENA = 710, JETHICK = 19644, TED = 19642, MARTHA = 19643, MILLI = 724, BILLY = 723, CLERK = 713,
            BRAVEK = 711, ELENA_CELL = 3215, ELENA_HOME = 3209, MOURNER = 8953;
    /** The option-less ambient forms the Ardougne city table stands on the wiki pins of the multi-NPCs 721/722/725. */
    static final int AMBIENT_TED = 19606, AMBIENT_MARTHA = 19607, AMBIENT_JETHICK = 19608;
    /** Multi-NPCs whose tables are verified: Edmond garden/sewer, Elena cell/home, and the Rehnisons/Jethick. */
    static final int MULTI_EDMOND_GARDEN = 3213, MULTI_EDMOND_SEWER = 3214, MULTI_ELENA_CELL = 715, MULTI_ELENA_HOME = 335,
            MULTI_TED = 721, MULTI_MARTHA = 722, MULTI_JETHICK = 725;
    /**
     * Plague's End's Elenas (RS3 wiki Elena map "During Plague's End": 19596 at 2529,3292 and 19603 at 2549,3317): the
     * multi-NPCs draw Elena 3209 only at varbit 23201 = 1 / 2 (varp 4670 bits 11-12), which nothing in this port sets.
     */
    static final int MULTI_ELENA_PLAGUES_END_A = 19596, MULTI_ELENA_PLAGUES_END_B = 19603, VARBIT_PLAGUES_END_ELENA = 23201;
    /** Biohazard (catalogue key 21): after it, West Ardougne no longer needs a gas mask (RS3 wiki Gas mask). */
    static final int BIOHAZARD_KEY = 21;

    // ---- items ------------------------------------------------------------------------------------------------------
    static final int DWELLBERRIES = 2126, GAS_MASK = 1506, PICTURE = 1510, BUCKET = 1925, BUCKET_OF_WATER = 1929, SPADE = 952, ROPE_ITEM = 954,
            BOOK_ITEM = 1509, SCRUFFY_NOTE = 1508, CHOCOLATE_DUST = 1975, BUCKET_OF_MILK = 1927, CHOCOLATEY_MILK = 1977, SNAPE_GRASS = 231,
            HANGOVER_CURE = 1504, WARRANT_ITEM = 1503, SMALL_KEY = 1507, MAGIC_SCROLL = 1505, PESTLE_AND_MORTAR = 233, ASHES = 592;

    // ---- objects (the 950 map, tools/quests100/PlagueCityMapProbe.java) -----------------------------------------------
    static final int MUD_PATCH = 2531, PATCH_MULTI = 2532, PATCH_FORM = 11418, DUG_HOLE = 11417, MUD_PILE = 2533, PIPE = 2542,
            GRILL_MULTI = 11422, GRILL = 11423, ROPE_A = 11419, ROPE_B = 11420, ROPE_C = 11421, MANHOLE = 2543, MANHOLE_OPEN = 2544,
            WARDROBE = 2524, WARDROBE_OPEN = 2525, REHNISON_DOOR = 2537, BRAVEK_DOOR = 2528, PLAGUE_DOOR = 35991, BARREL = 2530,
            CELL_DOOR = 2526, SPOOKY_STAIRS_DOWN = 2522, SPOOKY_STAIRS_UP = 2523;
    /** The route's generic scenery (ObjectNavigation owns them): the Rehnisons' ladder, the Civic Office door and staircase. */
    static final int REHNISON_LADDER = 34394, REHNISON_LADDER_DOWN = 34396, CIVIC_DOOR = 2548, CIVIC_STAIRS = 34498;

    // ---- tiles -------------------------------------------------------------------------------------------------------
    static final WorldTile EDMOND_TILE = new WorldTile(2568, 3334, 0), EDMOND_DUPLICATE = new WorldTile(2566, 3334, 0),
            ALRENA_TILE = new WorldTile(2573, 3333, 0), SEWER_EDMOND_TILE = new WorldTile(2517, 9757, 0),
            JETHICK_TILE = new WorldTile(2540, 3305, 0), TED_TILE = new WorldTile(2531, 3331, 0), MARTHA_TILE = new WorldTile(2531, 3333, 0),
            MILLI_TILE = new WorldTile(2531, 3330, 1), CLERK_TILE = new WorldTile(2526, 3319, 0), BRAVEK_TILE = new WorldTile(2536, 3314, 1),
            BRAVEK_DUPLICATE = new WorldTile(2535, 3314, 1),
            ELENA_CELL_TILE = new WorldTile(2541, 9672, 0), ELENA_SURFACE_PIN = new WorldTile(2536, 3270, 0), ELENA_HOME_TILE = new WorldTile(2592, 3336, 0),
            ELENA_PLAGUES_END_A = new WorldTile(2529, 3292, 0), ELENA_PLAGUES_END_B = new WorldTile(2549, 3317, 0);
    static final WorldTile LANDING = new WorldTile(2518, 9759, 0), PIPE_BELOW = new WorldTile(2514, 9740, 0), CITY_SQUARE = new WorldTile(2529, 3304, 0),
            GARDEN_EXIT = new WorldTile(2567, 3332, 0);
    static final WorldTile MUD_PATCH_NORTH = new WorldTile(2566, 3333, 0), MUD_PATCH_SOUTH = new WorldTile(2566, 3331, 0), PATCH_TILE = new WorldTile(2566, 3332, 0),
            GRILL_TILE = new WorldTile(2514, 9739, 0), PIPE_TILE = new WorldTile(2514, 9737, 0), MUD_PILE_TILE = new WorldTile(2519, 9759, 0),
            WARDROBE_TILE = new WorldTile(2574, 3335, 0), BARREL_TILE = new WorldTile(2534, 3268, 0),
            MANHOLE_SQUARE = new WorldTile(2529, 3303, 0), MANHOLE_NORTH_WEST = new WorldTile(2516, 3322, 0);
    /** Doors: {map tile, outside side, inside side}. A door's wall is on the edge between its two sides. */
    static final WorldTile[] REHNISON = {new WorldTile(2531, 3328, 0), new WorldTile(2531, 3328, 0), new WorldTile(2531, 3329, 0)},
            BRAVEKS = {new WorldTile(2533, 3315, 1), new WorldTile(2532, 3315, 1), new WorldTile(2533, 3315, 1)},
            PLAGUE_WEST = {new WorldTile(2533, 3273, 0), new WorldTile(2533, 3273, 0), new WorldTile(2533, 3272, 0)},
            PLAGUE_EAST = {new WorldTile(2540, 3273, 0), new WorldTile(2540, 3273, 0), new WorldTile(2540, 3272, 0)},
            CELL = {new WorldTile(2539, 9672, 0), new WorldTile(2539, 9672, 0), new WorldTile(2540, 9672, 0)};

    /** RS3 wiki Plague City "Rewards", music: the track unlocked during the quest (cache enum 1345 name, track 342). */
    static final String MUSIC_TRACK = "The Cellar Dwellers";
    static final int MUSIC_TRACK_ID = 342;

    /** Rewards: RS3 wiki Plague City "Rewards" (2,425 Mining XP, A magic scroll; the gas mask is the player's already). */
    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(new Item(MAGIC_SCROLL, 1)).xp(Skills.MINING, 2425);

    private static final List<Native950QuestSpawns.Spawn> SPAWNS = Collections.unmodifiableList(Arrays.asList(
            // The multi-NPCs 725/721/722 draw these Talk-to children at varbit 0 (wiki pins of the multi-NPCs).
            Native950QuestSpawns.at(JETHICK, JETHICK_TILE.getX(), JETHICK_TILE.getY(), 0),
            Native950QuestSpawns.at(TED, TED_TILE.getX(), TED_TILE.getY(), 0),
            Native950QuestSpawns.at(MARTHA, MARTHA_TILE.getX(), MARTHA_TILE.getY(), 0),
            // 3214 -> 714 at varbit 11264 = 1: Edmond after he followed the player down the hole.
            Native950QuestSpawns.at(EDMOND, SEWER_EDMOND_TILE.getX(), SEWER_EDMOND_TILE.getY(), 0).shownTo((viewer, n) -> edmondBelow(viewer)),
            // 715 -> 3215 at varbit 11265 = 0: Elena in the basement cell (wiki map "Basement" pin 2541,9672).
            Native950QuestSpawns.at(ELENA_CELL, ELENA_CELL_TILE.getX(), ELENA_CELL_TILE.getY(), 0).shownTo((viewer, n) -> !elenaFreed(viewer))));

    private final Native950QPlagueCityDialogue talk = new Native950QPlagueCityDialogue(this);

    Native950QPlagueCity() { super(KEY, DEFINITION, "Plague City"); }

    // ================================================================================================ state
    @Override protected boolean legal(int stage, int flags) { return rows(stage, flags); }

    /** Every (stage, flags) this quest writes (DELIVERED already removed). Static so the per-viewer hot path can use it. */
    static boolean rows(int stage, int flags) {
        switch (stage) {
            case 0: case STARTED: case MASK: case SOFTEN: case 4: case 5: case 6: case SOFT: return flags == 0;
            case SEWER: return flags == 0 || flags == GRILL_TRIED;
            case ROPE: case GRILL_OFF: case CITY: case BOOK: case RETURNED: case PARENTS: case MILLI_TOLD: case DOOR_TRIED: case ANNOUNCED:
            case NOTE: case CURED: case WARRANT: case INSIDE: case UNLOCKED: case FREED: return flags == 0;
            case COMPLETE: return flags == 0 || flags == SCROLL_READ;
            default: return false;
        }
    }

    /**
     * The stage the client is shown for this player's row (what {@link #publishedStage} publishes): the stage itself, or the
     * started value for a malformed row. Static and O(1): {@link #visible} and the spawn rows call it per viewer per tick.
     */
    static int shown(Player p) {
        int s = Native950QuestProgress.stage(p, KEY), raw = Native950QuestProgress.flags(p, KEY);
        boolean delivered = (raw & Native950QuestRewards.DELIVERED) != 0;
        boolean legal = raw >= 0 && !(delivered && s < COMPLETE) && rows(s, raw & ~Native950QuestRewards.DELIVERED);
        return legal ? s : Native950QuestStates.unsupportedPublished(s, STARTED);
    }
    static int edmondBelowValue(int shown) { return shown >= SEWER && shown < COMPLETE ? 1 : 0; }
    static int elenaFreedValue(int shown) { return shown >= FREED ? 1 : 0; }
    static int holeDugValue(int shown) { return shown >= SEWER ? 1 : 0; }
    static int grillValue(int shown) { return shown >= GRILL_OFF ? 2 : shown == ROPE ? 1 : 0; }
    static boolean edmondBelow(Player p) { return edmondBelowValue(shown(p)) == 1; }
    static boolean elenaFreed(Player p) { return elenaFreedValue(shown(p)) == 1; }

    @Override protected void extraVars(Player p) {
        int s = shown(p);
        writeBit(p, VARBIT_EDMOND_BELOW, edmondBelowValue(s));
        writeBit(p, VARBIT_ELENA_FREED, elenaFreedValue(s));
        writeBit(p, VARBIT_HOLE_DUG, holeDugValue(s));
        writeBit(p, VARBIT_GRILL, grillValue(s));
    }

    /** True once A magic scroll has been read (for a spellbook gate; the spellbook itself is not gated by this module). */
    static boolean ardougneTeleportUnlocked(Player p) {
        return Native950QuestProgress.stage(p, KEY) == COMPLETE && (Native950QuestProgress.flags(p, KEY) & SCROLL_READ) != 0;
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        switch (stage) {
            case 0: return Arrays.asList("I can start this quest by speaking to Edmond in his", "garden, north of the Flying Horse Inn in East Ardougne.");
            case STARTED: return Arrays.asList("Edmond's daughter Elena has gone missing in West Ardougne.", "His wife Alrena needs dwellberries to finish a gas mask.",
                    "Edmond says they grow in McGrubor's Wood.");
            case MASK: return Arrays.asList("Alrena made me a gas mask. I should speak to Edmond.");
            case SOFTEN: case 4: case 5: case 6: return Arrays.asList("Edmond wants the mud patch in his garden softened",
                    "with four buckets of water (" + (stage - SOFTEN) + " of 4 poured).");
            case SOFT: return Arrays.asList("The soil is soft enough. I should dig through it with a spade.");
            case SEWER: return (flags & GRILL_TRIED) != 0 ? Arrays.asList("A grill blocks the pipe up to West Ardougne.", "Edmond suggests tying a rope to it.")
                    : Arrays.asList("Edmond followed me into the sewer. The pipe to the south", "comes up in West Ardougne.");
            case ROPE: return Arrays.asList("I tied a rope to the grill. Edmond can help me pull it off.");
            case GRILL_OFF: return Arrays.asList("The grill is off. I must wear my gas mask to climb the pipe.");
            case CITY: return Arrays.asList("I am in West Ardougne. Edmond's friend Jethick may help.");
            case BOOK: return Arrays.asList("Jethick thinks Elena stayed with the Rehnisons, north of", "the square. I am returning their book.");
            case RETURNED: return Arrays.asList("I should ask the Rehnisons about Elena.");
            case PARENTS: return Arrays.asList("The Rehnisons' daughter Milli, upstairs, saw what happened.");
            case MILLI_TOLD: return Arrays.asList("Milli saw Elena dragged into a boarded-up house", "in the south-east of West Ardougne.");
            case DOOR_TRIED: return Arrays.asList("The mourners want clearance from the head mourner", "or Bravek, the city warder.");
            case ANNOUNCED: return Arrays.asList("The clerk says Bravek will see me upstairs.");
            case NOTE: return Arrays.asList("Bravek needs a hangover cure: chocolate dust in milk,", "then snape grass.");
            case CURED: return Arrays.asList("Bravek feels better. I should ask him for permission.");
            case WARRANT: return Arrays.asList("Bravek gave me a warrant for the plague house.");
            case INSIDE: return Arrays.asList("I am in the plague house. Elena is locked in the basement.");
            case UNLOCKED: return Arrays.asList("I unlocked Elena's cell. I should speak to her.");
            case FREED: return Arrays.asList("Elena is free. I should tell Edmond in the sewer.");
            default:
                List<String> out = new ArrayList<>(Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", "I rescued Elena from West Ardougne."));
                if (Native950QuestRewards.owed(p, this)) out.add("Edmond, in his garden, is holding my reward.");
                else if ((flags & SCROLL_READ) == 0) out.add("Reading the magic scroll teaches Ardougne Teleport.");
                return out;
        }
    }

    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your reward from Edmond in his garden."; }

    // ================================================================================================ cache identity
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (varbit() || variable() != QUEST_VARP || started() != STARTED || completed() != COMPLETE || q.points != 1)
            throw new IllegalStateException("Plague City var row changed: " + variable() + " " + started() + "-" + completed() + ", " + q.points + " QP");
        if (!"2,425 Mining XP".equals(q.text(7818)) || !"Ardougne Teleport spell<br>Access to West Ardougne<br>Gas mask".equals(q.text(7823)))
            throw new IllegalStateException("Plague City reward text changed");
        npc(EDMOND, "Edmond", "Talk to"); npc(ALRENA, "Alrena", "Talk to"); npc(JETHICK, "Jethick", "Talk to"); npc(TED, "Ted Rehnison", "Talk to");
        npc(MARTHA, "Martha Rehnison", "Talk to"); npc(MILLI, "Milli Rehnison", "Talk to"); npc(BILLY, "Billy Rehnison", "Talk to"); npc(CLERK, "Clerk", "Talk to");
        npc(BRAVEK, "Bravek", "Talk to"); npc(ELENA_CELL, "Elena", "Talk to"); npc(ELENA_HOME, "Elena", "Talk to"); npc(MOURNER, "Mourner", null);
        npc(AMBIENT_TED, "Ted Rehnison", null); npc(AMBIENT_MARTHA, "Martha Rehnison", null); npc(AMBIENT_JETHICK, "Jethick", null);
        multiNpc(MULTI_EDMOND_GARDEN, VARBIT_EDMOND_BELOW, 0, EDMOND); multiNpc(MULTI_EDMOND_GARDEN, VARBIT_EDMOND_BELOW, 1, -1);
        multiNpc(MULTI_EDMOND_SEWER, VARBIT_EDMOND_BELOW, 0, -1); multiNpc(MULTI_EDMOND_SEWER, VARBIT_EDMOND_BELOW, 1, EDMOND);
        multiNpc(MULTI_ELENA_CELL, VARBIT_ELENA_FREED, 0, ELENA_CELL); multiNpc(MULTI_ELENA_CELL, VARBIT_ELENA_FREED, 1, -1);
        multiNpc(MULTI_ELENA_HOME, VARBIT_ELENA_FREED, 0, -1); multiNpc(MULTI_ELENA_HOME, VARBIT_ELENA_FREED, 1, ELENA_HOME);
        multiNpc(MULTI_TED, 23203, 0, TED); multiNpc(MULTI_MARTHA, 23203, 0, MARTHA); multiNpc(MULTI_JETHICK, 23205, 0, JETHICK);
        multiNpc(MULTI_ELENA_PLAGUES_END_A, VARBIT_PLAGUES_END_ELENA, 0, -1); multiNpc(MULTI_ELENA_PLAGUES_END_A, VARBIT_PLAGUES_END_ELENA, 1, ELENA_HOME);
        multiNpc(MULTI_ELENA_PLAGUES_END_B, VARBIT_PLAGUES_END_ELENA, 0, -1); multiNpc(MULTI_ELENA_PLAGUES_END_B, VARBIT_PLAGUES_END_ELENA, 2, ELENA_HOME);
        varbitBits(VARBIT_EDMOND_BELOW, 0, 0); varbitBits(VARBIT_ELENA_FREED, 1, 1); varbitBits(VARBIT_HOLE_DUG, 2, 2); varbitBits(VARBIT_GRILL, 4, 5);
        item(DWELLBERRIES, "Dwellberries", null); item(GAS_MASK, "Gas mask", "Wear"); item(PICTURE, "Picture", null); item(BUCKET, "Bucket", null);
        item(BUCKET_OF_WATER, "Bucket of water", null); item(SPADE, "Spade", "Dig"); item(ROPE_ITEM, "Rope", null); item(BOOK_ITEM, "Book", null);
        item(SCRUFFY_NOTE, "A scruffy note", "Read"); item(CHOCOLATE_DUST, "Chocolate dust", null); item(BUCKET_OF_MILK, "Bucket of milk", null);
        item(CHOCOLATEY_MILK, "Chocolatey milk", null); item(SNAPE_GRASS, "Snape grass", null); item(HANGOVER_CURE, "Hangover cure", null);
        item(WARRANT_ITEM, "Warrant", null); item(SMALL_KEY, "A small key", null); item(MAGIC_SCROLL, "A magic scroll", "Read");
        item(PESTLE_AND_MORTAR, "Pestle and mortar", null); item(ASHES, "Ashes", null);
        if (ItemDefinitions.getItemDefinitions(GAS_MASK).equipSlot != 0) throw new IllegalStateException("Gas mask is no longer head gear");
        object(MUD_PATCH, "Mud patch", "Dig"); object(PATCH_FORM, "Mud patch", null); object(DUG_HOLE, "Dug hole", "Climb-down"); object(MUD_PILE, "Mud pile", "Climb");
        object(PIPE, "Pipe", "Climb-up"); object(GRILL, "Grill", "Open"); object(ROPE_A, null, null); object(ROPE_B, null, null); object(ROPE_C, null, null);
        object(MANHOLE, "Manhole", "Open"); object(MANHOLE_OPEN, "Manhole", "Climb-down"); object(WARDROBE, "Wardrobe", "Open");
        object(WARDROBE_OPEN, "Wardrobe", "Search"); object(REHNISON_DOOR, "Door", "Open"); object(BRAVEK_DOOR, "Door", "Open"); object(PLAGUE_DOOR, "Door", "Open");
        object(BARREL, "Barrel", "Search"); object(CELL_DOOR, "Door", "Open"); object(SPOOKY_STAIRS_DOWN, "Spooky stairs", "Walk-down");
        object(SPOOKY_STAIRS_UP, "Spooky stairs", "Walk-up"); object(REHNISON_LADDER, "Ladder", "Climb-up"); object(CIVIC_DOOR, "Door", "Open");
        object(CIVIC_STAIRS, "Staircase", "Climb-up"); object(REHNISON_LADDER_DOWN, "Ladder", "Climb-down");
        if (!"Close".equals(ObjectDefinitions.getObjectDefinitions(WARDROBE_OPEN).options[1])) throw new IllegalStateException("Wardrobe 2525 option 2 changed");
        if (Native950QuestPresentation.trackId(MUSIC_TRACK) != MUSIC_TRACK_ID) throw new IllegalStateException("Music track " + MUSIC_TRACK + " moved");
        multiloc(PATCH_MULTI, VARBIT_HOLE_DUG, new int[]{PATCH_FORM, DUG_HOLE, -1});
        multiloc(GRILL_MULTI, VARBIT_GRILL, new int[]{GRILL, GRILL, -1});
        multiloc(ROPE_A, VARBIT_GRILL, new int[]{-1, 11415, -1}); multiloc(ROPE_B, VARBIT_GRILL, new int[]{-1, 11411, -1});
        multiloc(ROPE_C, VARBIT_GRILL, new int[]{34899, 11413, 34899, -1});
    }
    private static void npc(int id, String name, String option1) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.name) || d.menuOptions == null || !(option1 == null ? d.menuOptions[0] == null : option1.equals(d.menuOptions[0])))
            throw new IllegalStateException("Plague City NPC " + id + " changed: " + d.name + " " + (d.menuOptions == null ? "" : Arrays.toString(d.menuOptions)));
    }
    private static void multiNpc(int id, int varbit, int value, int child) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        int got = d.transformTo == null ? -2 : value < d.transformTo.length ? d.transformTo[value] : -2;
        if (d.varbitId != varbit || got != child) throw new IllegalStateException("Plague City multi-NPC " + id + " changed: varbit " + d.varbitId + " " + Arrays.toString(d.transformTo));
    }
    private static void varbitBits(int varbit, int low, int high) {
        VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(varbit);
        if (d.baseVar != SUB_VARP || d.startBit != low || d.endBit != high) throw new IllegalStateException("Plague City varbit " + varbit + " moved");
    }
    private static void item(int id, String name, String option) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        boolean ok = name.equals(d.name);
        if (ok && option != null) { ok = false; if (d.inventoryOptions != null) for (String o : d.inventoryOptions) if (option.equals(o)) ok = true; }
        if (!ok) throw new IllegalStateException("Plague City item " + id + " changed: " + d.name);
    }
    private static void object(int id, String name, String option1) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        String got = d.name == null || "null".equals(d.name) ? null : d.name;
        String op = d.options == null ? null : d.options[0];
        if (!(name == null ? got == null : name.equals(got)) || !(option1 == null ? op == null || op.isEmpty() : option1.equals(op)))
            throw new IllegalStateException("Plague City object " + id + " changed: " + d.name + " " + (d.options == null ? "" : Arrays.toString(d.options)));
    }
    private static void multiloc(int id, int varbit, int[] transforms) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (d.configFileId != varbit || !Arrays.equals(d.transforms, transforms))
            throw new IllegalStateException("Plague City multiloc " + id + " changed: varbit " + d.configFileId + " " + Arrays.toString(d.transforms));
    }

    // ================================================================================================ ids and world
    @Override public int[] npcIds() {
        return new int[]{EDMOND, ALRENA, JETHICK, TED, MARTHA, MILLI, BILLY, CLERK, BRAVEK, ELENA_CELL, ELENA_HOME, MOURNER, AMBIENT_TED, AMBIENT_MARTHA, AMBIENT_JETHICK};
    }
    @Override public int[] objectIds() {
        return new int[]{MUD_PATCH, PATCH_MULTI, MUD_PILE, PIPE, GRILL_MULTI, MANHOLE, MANHOLE_OPEN, WARDROBE, WARDROBE_OPEN, REHNISON_DOOR, BRAVEK_DOOR,
                PLAGUE_DOOR, BARREL, CELL_DOOR};
    }
    @Override public int[] itemIds() { return new int[]{SPADE, MAGIC_SCROLL, SCRUFFY_NOTE, CHOCOLATE_DUST, BUCKET_OF_MILK, CHOCOLATEY_MILK, SNAPE_GRASS}; }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }
    @Override public WorldTile devTile() { return new WorldTile(2567, 3334, 0); }

    static boolean home(NPC n, int id, WorldTile tile, int radius) {
        if (n == null || n.getId() != id) return false;
        WorldTile h = n.getRespawnTile();
        if (h == null) h = n;
        return h.getPlane() == tile.getPlane() && Math.abs(h.getX() - tile.getX()) <= radius && Math.abs(h.getY() - tile.getY()) <= radius;
    }
    static boolean gardenEdmond(NPC n) { return home(n, EDMOND, EDMOND_TILE, 6) && !home(n, EDMOND, EDMOND_DUPLICATE, 0); }
    static boolean sewerEdmond(NPC n) { return home(n, EDMOND, SEWER_EDMOND_TILE, 4); }

    /** Per-viewer publication: the cache's multi-NPC tables for Edmond and Elena, and the option-less stand-ins hidden. Hot path. */
    @Override public boolean visible(Player viewer, NPC n) {
        if (viewer == null || n == null) return true;
        switch (n.getId()) {
            case EDMOND:
                if (home(n, EDMOND, EDMOND_DUPLICATE, 0)) return false; // the second copy of the garden Edmond (two wiki pins, one NPC)
                if (gardenEdmond(n)) return !edmondBelow(viewer);
                return super.visible(viewer, n);
            case ELENA_CELL:
                if (home(n, ELENA_CELL, ELENA_SURFACE_PIN, 1)) return false; // the basement NPC mis-mapped onto the surface stairs
                return super.visible(viewer, n);
            case ELENA_HOME:
                if (home(n, ELENA_HOME, ELENA_HOME_TILE, 1)) return elenaFreed(viewer);
                // Plague's End's pins (multi-NPCs 19596/19603): drawn only at varbit 23201 = 1/2, never set in this port.
                return !home(n, ELENA_HOME, ELENA_PLAGUES_END_A, 1) && !home(n, ELENA_HOME, ELENA_PLAGUES_END_B, 1);
            case BRAVEK: return !home(n, BRAVEK, BRAVEK_DUPLICATE, 0); // the second copy (two wiki pins, one NPC)
            case AMBIENT_TED: return !home(n, AMBIENT_TED, TED_TILE, 2);
            case AMBIENT_MARTHA: return !home(n, AMBIENT_MARTHA, MARTHA_TILE, 2);
            case AMBIENT_JETHICK: return !home(n, AMBIENT_JETHICK, JETHICK_TILE, 2);
            default: return super.visible(viewer, n);
        }
    }

    // ================================================================================================ NPCs
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (p == null || n == null || option != 1 || !"Talk to".equals(label(n, option))) return false;
        return talk.claims(p, n);
    }
    private static String label(NPC n, int option) { try { return n.getNative950MenuOption(option); } catch (RuntimeException e) { return null; } }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        talk.open(p, n);
    }
    @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) { return talk.acceptsItem(p, n, itemId); }
    @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        talk.useItem(p, n, itemId);
    }

    // ================================================================================================ objects
    static boolean at(WorldObject o, int id, WorldTile t) { return o != null && o.getId() == id && o.getX() == t.getX() && o.getY() == t.getY() && o.getPlane() == t.getPlane(); }
    static boolean mudPatch(WorldObject o) { return at(o, MUD_PATCH, MUD_PATCH_NORTH) || at(o, MUD_PATCH, MUD_PATCH_SOUTH); }
    static boolean patch(WorldObject o) { return at(o, PATCH_MULTI, PATCH_TILE); }
    static boolean grill(WorldObject o) { return at(o, GRILL_MULTI, GRILL_TILE); }
    static boolean pipe(WorldObject o) { return at(o, PIPE, PIPE_TILE); }
    static boolean mudPile(WorldObject o) { return at(o, MUD_PILE, MUD_PILE_TILE); }
    static boolean manhole(WorldObject o, int id) { return at(o, id, MANHOLE_SQUARE) || at(o, id, MANHOLE_NORTH_WEST); }
    static boolean wardrobe(WorldObject o, int id) { return at(o, id, WARDROBE_TILE); }
    static boolean barrel(WorldObject o) { return at(o, BARREL, BARREL_TILE); }
    static WorldTile[] door(WorldObject o) {
        if (o == null) return null;
        if (o.getId() == REHNISON_DOOR && at(o, REHNISON_DOOR, REHNISON[0])) return REHNISON;
        if (o.getId() == BRAVEK_DOOR && at(o, BRAVEK_DOOR, BRAVEKS[0])) return BRAVEKS;
        if (o.getId() == PLAGUE_DOOR && at(o, PLAGUE_DOOR, PLAGUE_WEST[0])) return PLAGUE_WEST;
        if (o.getId() == PLAGUE_DOOR && at(o, PLAGUE_DOOR, PLAGUE_EAST[0])) return PLAGUE_EAST;
        if (o.getId() == CELL_DOOR && at(o, CELL_DOOR, CELL[0])) return CELL;
        return null;
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || o == null) return false;
        if (option == 1) {
            if (mudPatch(o) || pipe(o) || mudPile(o) || barrel(o) || door(o) != null || manhole(o, MANHOLE) || manhole(o, MANHOLE_OPEN) || wardrobe(o, WARDROBE)
                    || wardrobe(o, WARDROBE_OPEN)) return true;
            if (patch(o)) return holeDugValue(shown(p)) == 1;          // only the dug hole (11417) has an option
            if (grill(o)) return grillValue(shown(p)) < 2;             // the grill is gone at 2
        }
        return option == 2 && wardrobe(o, WARDROBE_OPEN);
    }

    @Override public WorldTile approach(Player p, WorldObject o, int option) {
        WorldTile[] d = door(o);
        if (d != null) return Native950QuestDoors.approach(p, d[1], d[2]);
        if (grill(o)) return GRILL_TILE; // a wall decoration is used from its own tile
        return null;
    }

    /** The multiloc forms THIS player's client draws: 2532 as the mud patch or the dug hole, 11422 as the grill. */
    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        if (patch(o)) return clickedId == (holeDugValue(shown(p)) == 1 ? DUG_HOLE : PATCH_FORM);
        if (grill(o)) return clickedId == GRILL && grillValue(shown(p)) < 2;
        return false;
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!Native950QuestReach.ready(p) || !Native950QuestReach.current(o)) return;
        verifyCacheBindings();
        WorldTile[] d = door(o);
        if (d != null) { talk.door(p, o, d); return; }
        if (mudPatch(o)) { dig(p); return; }
        if (patch(o)) { if (holeDugValue(shown(p)) == 1 && Native950QuestReach.beside(p, o)) p.useStairs(-1, LANDING, 0, 1); return; }
        if (mudPile(o)) { if (Native950QuestReach.beside(p, o)) p.useStairs(-1, GARDEN_EXIT, 0, 1); return; }
        if (grill(o)) { tryGrill(p, false); return; }
        if (pipe(o)) { climbPipe(p, o); return; }
        if (manhole(o, MANHOLE)) {
            p.faceObject(o);
            World.spawnObjectTemporary(new WorldObject(MANHOLE_OPEN, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()), 60000L);
            return;
        }
        if (manhole(o, MANHOLE_OPEN)) { if (Native950QuestReach.beside(p, o)) p.useStairs(-1, PIPE_BELOW, 0, 1); return; }
        if (wardrobe(o, WARDROBE)) {
            p.faceObject(o);
            World.spawnObjectTemporary(new WorldObject(WARDROBE_OPEN, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()), 60000L);
            return;
        }
        if (wardrobe(o, WARDROBE_OPEN)) {
            if (option == 2) { if (World.isSpawnedObject(o)) World.removeObject(o); return; }
            searchWardrobe(p, o);
            return;
        }
        if (barrel(o)) searchBarrel(p, o);
    }

    /**
     * The quest's own scenery answers any item (pitfall 8): water and a spade on the mud patch, a rope on the grill or on the
     * pipe behind it (RS3 wiki Plague City: "use a rope on the pipe"), anything else "Nothing interesting happens.". The
     * grill is claimed only while this player's client draws it.
     */
    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (p == null || o == null) return false;
        if (grill(o)) return grillValue(shown(p)) < 2;
        return mudPatch(o) || patch(o) || pipe(o) || mudPile(o) || barrel(o) || wardrobe(o, WARDROBE) || wardrobe(o, WARDROBE_OPEN)
                || manhole(o, MANHOLE) || manhole(o, MANHOLE_OPEN);
    }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId || !Native950QuestReach.beside(p, o)) return;
        verifyCacheBindings();
        boolean soil = mudPatch(o) || patch(o) && holeDugValue(shown(p)) == 0;
        if (itemId == ROPE_ITEM && (grill(o) || pipe(o))) tieRope(p, o, slot);
        else if (itemId == SPADE && soil) dig(p);
        else if (itemId == BUCKET_OF_WATER && soil) pourWater(p, o, slot);
        else p.sendMessage("Nothing interesting happens.");
    }

    // ---- the garden ------------------------------------------------------------------------------------------------
    static boolean nearPatch(Player p) {
        return p.getPlane() == 0 && Math.abs(p.getX() - PATCH_TILE.getX()) <= 1 && Math.abs(p.getY() - PATCH_TILE.getY()) <= 2;
    }
    static boolean inGarden(Player p) { return Native950QuestReach.inside(p, 0, 2560, 3326, 2580, 3340); }
    static boolean inSewer(Player p) { return Native950QuestReach.inside(p, 0, 2505, 9730, 2525, 9765); }
    /** The refusal when a hand-over failed only because the backpack is full (a stale or vetoed exchange says nothing). */
    static void noRoom(Player p) { if (p.getInventory().getFreeSlots() == 0) p.sendMessage("You don't have enough space in your backpack."); }
    static boolean hasSpade(Player p) { return p.getInventory().containsItem(SPADE, 1) || Native950Toolbelt.has(p, SPADE); }

    /** Transcript "Digging": hard soil before the four buckets; at stage 7 the soil crumbles into the sewer. */
    void dig(Player p) {
        if (!nearPatch(p)) return;
        if (!hasSpade(p)) { p.sendMessage("You need a spade in your backpack or tool belt."); return; }
        if (valid(p) && stage(p) >= SEWER) { p.useStairs(-1, LANDING, 0, 1); return; }
        talk.dig(p);
    }

    /** Transcript "Using a bucket of water on the mud patch". */
    private void pourWater(Player p, WorldObject o, int slot) {
        if (!valid(p) || stage(p) < SOFTEN || stage(p) >= SOFT) { p.sendMessage("You see no reason to do that at the moment."); return; }
        int from = stage(p), to = from + 1;
        boolean done = Native950QuestExchange.exchangeSlot(p, slot, BUCKET_OF_WATER, new Item[]{new Item(BUCKET, 1)}, () -> word(p),
                () -> Native950QuestReach.beside(p, o) && at(p, from), () -> set(p, to, 0));
        if (!done) return;
        p.sendMessage("You pour water onto the soil.");
        p.sendMessage(to == SOFT ? "The soil is now soft enough to dig into." : "The soil softens slightly.");
    }

    private void searchWardrobe(Player p, WorldObject o) {
        if (!Native950QuestReach.beside(p, o)) return;
        if (!valid(p) || stage(p) < MASK || Native950QuestExchange.owns(p, GAS_MASK)) { p.sendMessage("Nothing interesting happens."); return; }
        int s = stage(p), f = flags(p);
        // APPROXIMATED: Alrena's spare mask ("I'll hide it in the wardrobe"); the wiki quotes no search line.
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(GAS_MASK, 1)}, () -> word(p),
                () -> Native950QuestReach.beside(p, o) && stage(p) == s && flags(p) == f && !Native950QuestExchange.owns(p, GAS_MASK), () -> { }))
            p.sendMessage("You find a gas mask.");
        else noRoom(p);
    }

    // ---- the sewer ---------------------------------------------------------------------------------------------------
    /** Transcript: "The grill is too secure. You can't pull it off alone." / "There is a grill blocking your way." */
    private void tryGrill(Player p, boolean viaPipe) {
        p.sendMessage(viaPipe ? "There is a grill blocking your way." : "The grill is too secure. You can't pull it off alone.");
        if (at(p, SEWER) && questFlags(p) == 0) set(p, SEWER, GRILL_TRIED);
    }
    private void tieRope(Player p, WorldObject o, int slot) {
        if (!at(p, SEWER)) { p.sendMessage("Nothing interesting happens."); return; }
        talk.tieRope(p, o, slot);
    }
    private void climbPipe(Player p, WorldObject o) {
        int s = valid(p) ? stage(p) : 0;
        if (grillValue(shown(p)) < 2) { tryGrill(p, true); return; }
        if (p.getEquipment().getHatId() != GAS_MASK) {
            if (s < COMPLETE) { talk.maskRefusal(p); return; }
            // RS3 wiki Pipe (Plague City): the mask must be worn to climb; Gas mask: not after Biohazard. Edmond has gone home,
            // so the refusal is a plain line (APPROXIMATED: the wiki quotes none for a completed player).
            if (Native950QuestRegistry.status(p, BIOHAZARD_KEY) != 2) { p.sendMessage("You need to wear a gas mask to enter West Ardougne."); return; }
        }
        if (!Native950QuestReach.beside(p, o)) return;
        p.sendMessage("You climb up through the sewer pipe.");
        if (at(p, GRILL_OFF)) set(p, CITY, 0);
        p.useStairs(-1, CITY_SQUARE, 0, 1); // APPROXIMATED: the wiki's fade out/in is not verified on this client
    }

    // ---- the plague house ------------------------------------------------------------------------------------------
    /** Transcript "Searching a barrel upstairs": "You find a small key in the barrel." */
    private void searchBarrel(Player p, WorldObject o) {
        if (!Native950QuestReach.beside(p, o)) return;
        if (!at(p, INSIDE) || Native950QuestExchange.owns(p, SMALL_KEY)) { p.sendMessage("Nothing interesting happens."); return; }
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(SMALL_KEY, 1)}, () -> word(p),
                () -> Native950QuestReach.beside(p, o) && at(p, INSIDE) && !Native950QuestExchange.owns(p, SMALL_KEY), () -> { }))
            p.sendMessage("You find a small key in the barrel.");
        else noRoom(p);
    }

    // ================================================================================================ items
    @Override public boolean handlesPair(Player p, int a, int b) {
        return a == CHOCOLATE_DUST && b == BUCKET_OF_MILK || a == BUCKET_OF_MILK && b == CHOCOLATE_DUST
                || a == CHOCOLATEY_MILK && b == SNAPE_GRASS || a == SNAPE_GRASS && b == CHOCOLATEY_MILK;
    }
    /** RS3 wiki Chocolatey milk (Cooking 4, 0 XP) and Hangover cure (Cooking 1): one item from two, atomically. */
    @Override public boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        boolean milk = idA == CHOCOLATE_DUST || idB == CHOCOLATE_DUST;
        if (milk && p.getSkills().getLevel(Skills.COOKING) < 4) { p.sendMessage("You need a Cooking level of 4 to make that."); return false; }
        Item[] in = milk ? new Item[]{new Item(CHOCOLATE_DUST, 1), new Item(BUCKET_OF_MILK, 1)} : new Item[]{new Item(CHOCOLATEY_MILK, 1), new Item(SNAPE_GRASS, 1)};
        Item out = new Item(milk ? CHOCOLATEY_MILK : HANGOVER_CURE, 1);
        return Native950QuestExchange.exchange(p, in, new Item[]{out}, () -> word(p), () -> true, () -> { });
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (id == SPADE) return "Dig".equals(option) && p != null && inGarden(p) && nearPatch(p);
        return (id == MAGIC_SCROLL || id == SCRUFFY_NOTE) && "Read".equals(option);
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != id || !Native950QuestReach.ready(p)) return;
        verifyCacheBindings();
        if (id == SPADE) { dig(p); return; }
        if (id == SCRUFFY_NOTE) { talk.readNote(p); return; }
        readScroll(p, slot);
    }

    /**
     * A magic scroll (RS3 wiki): reading it teaches Ardougne Teleport; a second scroll read after that explodes into ashes.
     * The two lines follow the RS3 wiki's quote of the Watchtower "Spell scroll" (APPROXIMATED for Ardougne).
     */
    private void readScroll(Player p, int slot) {
        if (!valid(p) || stage(p) != COMPLETE) { p.sendMessage("Nothing interesting happens."); return; }
        int flags = flags(p);
        if ((flags & SCROLL_READ) != 0) {
            if (Native950QuestExchange.exchangeSlot(p, slot, MAGIC_SCROLL, new Item[]{new Item(ASHES, 1)}, () -> word(p), () -> true, () -> { }))
                p.sendMessage("The scroll explodes, leaving behind a pile of ashes.");
            return;
        }
        if (Native950QuestExchange.exchangeSlot(p, slot, MAGIC_SCROLL, new Item[0], () -> word(p), () -> at(p, COMPLETE) && flags(p) == flags,
                () -> set(p, COMPLETE, flags | SCROLL_READ))) {
            p.sendMessage("You memorise what is written on the scroll.");
            p.sendMessage("You can now cast the Ardougne teleport spell... ...Provided you have the required runes and magic level.");
        }
    }

    // ================================================================================================ the grill scene
    private static final Object PULL = new Object();
    /** A running grill pull: its first tick and the last beat played. */
    static final class Pull { final long start; final NPC edmond; int beat; Pull(long start, NPC edmond) { this.start = start; this.edmond = edmond; } }

    /**
     * Transcript "Talking to Edmond" after the rope: "1...", "2...", "3...", "Pull!" (the player's overhead chat), the grill
     * comes off (varbit 11268 = 2), "Whew!" from Edmond, then his directions. APPROXIMATED: the fade out/in around it is
     * not verified on this client and is omitted; the scene holds the player still for its six ticks.
     */
    void startPull(Player p, NPC edmond) {
        Native950QuestScene.begin(p, 10);
        p.getTemporaryAttributtes().put(PULL, new Pull(Native950QuestNpcs.tick(), edmond));
    }

    @Override public void playerTick(Player p) {
        Object value = p.getTemporaryAttributtes().get(PULL);
        if (!(value instanceof Pull)) return;
        Pull pull = (Pull) value;
        if (!Native950QuestScene.active(p) || !inSewer(p)) { p.getTemporaryAttributtes().remove(PULL); Native950QuestScene.end(p); return; }
        long t = Native950QuestNpcs.tick() - pull.start;
        if (t <= pull.beat) return;
        pull.beat = (int) t;
        switch (pull.beat) {
            case 1: p.setNextForceTalk(new ForceTalk("1...")); break;
            case 2: p.setNextForceTalk(new ForceTalk("2...")); break;
            case 3: p.setNextForceTalk(new ForceTalk("3...")); break;
            case 4:
                p.setNextForceTalk(new ForceTalk("Pull!"));
                if (at(p, ROPE)) set(p, GRILL_OFF, 0);
                break;
            case 5: if (pull.edmond != null && World.containsNPC(pull.edmond)) pull.edmond.setNextForceTalk(new ForceTalk("Whew!")); break;
            default:
                p.getTemporaryAttributtes().remove(PULL);
                Native950QuestScene.end(p);
                if (at(p, GRILL_OFF)) talk.afterPull(p, pull.edmond);
        }
    }
    static boolean pulling(Player p) { return p != null && p.getTemporaryAttributtes().get(PULL) instanceof Pull; }
}
