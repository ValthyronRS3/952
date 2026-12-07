package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Biohazard (catalogue key 21, definition 128): RS3 wiki <a href="https://runescape.wiki/w/Biohazard">Biohazard</a>,
 * <a href="https://runescape.wiki/w/Biohazard/Quick_guide">Biohazard/Quick guide</a> and
 * <a href="https://runescape.wiki/w/Transcript:Biohazard">Transcript:Biohazard</a>, read 3 Oct 2026.
 *
 * <p><b>Stages</b> are varp 2535's own values: the definition's var row is {started 1, completed 16}. The cache attaches
 * no multi-NPC or multiloc to varp 2535 (dossier: no morphs), so the intermediate values are chosen monotonic inside
 * [1, 16] ({@link #STARTED}..{@link #COMPLETE}); the HQ mourners, the HQ doors and Nurse Sarah are multi-NPCs/multilocs
 * on Plague's End's varp 4670/4671, whose default value 0 draws the Biohazard-era forms for everyone.
 *
 * <p><b>Flags</b> exist only at {@link #SAMPLES} and {@link #PAPER}: which vial each of the chemist's errand boys carries to
 * Varrock (2 bits each: Chancy bits 0-1, Da Vinci 2-3, Hops 4-5; 0 none, 1 ethenea, 2 liquid honey, 3 sulphuric broline).
 */
final class Native950QBiohazard extends Native950QuestBase {
    static final int KEY = 21, DEFINITION = 128, QUEST_VARP = 2535, PLAGUE_CITY = 83, PLAGUES_END = 204, UNDERGROUND_PASS = 114;

    // ---- stages (varp 2535) ------------------------------------------------------------------------------------------
    static final int STARTED = 1, JERICO_TOLD = 2, FED = 3, RELEASED = 4, CROSSED = 5, POISONED = 6, FOUND = 7, SAMPLES = 8, PAPER = 9,
            ANALYSED = 10, LATHAS = 11, COMPLETE = 16;
    // ---- flags (SAMPLES and PAPER): the vial each errand boy carries -------------------------------------------------------
    static final int CARRY_NONE = 0, CARRY_ETHENEA = 1, CARRY_HONEY = 2, CARRY_BROLINE = 3;
    static final int CHANCY_SHIFT = 0, DA_VINCI_SHIFT = 2, HOPS_SHIFT = 4, CARRY_BITS = 63;

    // ---- NPCs (dumps/npcs.txt names; pinned) -------------------------------------------------------------------------------
    static final int ELENA = 3209, JERICO = 366, OMART = 350, KILRON = 349, NURSE_SARAH = 19636, NURSE_SARAH_AMBIENT = 19610, NURSE_SARAH_MULTI = 373,
            HQ_MOURNER = 19633, HQ_MOURNER_MULTI = 370, MOURNER_STANDIN = 8953, WATCHTOWER_MOURNER = 19635, CHEMIST = 367,
            CHANCY = 338, CHANCY_VARROCK = 339, DA_VINCI = 336, DA_VINCI_VARROCK = 337, HOPS = 340, HOPS_VARROCK = 341, VARROCK_GUARD = 368,
            GUIDORS_WIFE = 342, GUIDOR = 343, KING_LATHAS = 19546, CAMP_GUARD = 344;

    // ---- items ---------------------------------------------------------------------------------------------------------------
    static final int ETHENEA = 415, LIQUID_HONEY = 416, SULPHURIC_BROLINE = 417, PLAGUE_SAMPLE = 418, TOUCH_PAPER = 419, DISTILLATOR = 420,
            BIRD_FEED = 422, CAGE_KEY = 423, PIGEON_CAGE = 424, PIGEON_CAGE_EMPTY = 425, PRIEST_GOWN_TOP = 426, PRIEST_GOWN_BOTTOM = 428,
            DOCTORS_GOWN = 430, ROTTEN_APPLE = 1984;
    /** The carried vial code (1-3) -> item. */
    static final int[] VIAL_OF = {-1, ETHENEA, LIQUID_HONEY, SULPHURIC_BROLINE};

    // ---- objects (the 950 map, tools/quests10/biohazard/BioMapProbe.java) ------------------------------------------------
    static final int CUPBOARD = 2056, CUPBOARD_OPEN = 2057, WATCHTOWER_FENCE = 2067, HQ_FENCE = 2068, CAULDRON = 2043, HQ_DOOR = 2036, HQ_DOOR_FORM = 91993,
            BOX = 2062, BOX_OPEN = 2063, CAGE_GATE_SOUTH = 2058, CAGE_GATE_NORTH = 2060, DISTILLATOR_CRATE = 2064, WALL_DOOR_SOUTH = 9738, WALL_DOOR_NORTH = 9330,
            VARROCK_GATE_SOUTH = 2050, VARROCK_GATE_NORTH = 2051, BEDROOM_DOOR = 2032, CAMP_GATE_WEST = 2039, CAMP_GATE_EAST = 2041;
    /** Generic HQ scenery on the route (ObjectNavigation owns them): the stairs up, the inner door, the upstairs door. */
    static final int HQ_STAIRS = 34548, HQ_STAIRS_DOWN = 34550, HQ_INNER_DOOR = 34811, HQ_UPSTAIRS_DOOR = 2034;
    /** Plague's End's switches (varp 4670/4671) for the forms this quest uses; nothing in this port sets them (0 = Biohazard era). */
    static final int VARBIT_HQ_DOOR = 23198, VARBIT_HQ_MOURNERS = 23226, VARBIT_NURSE = 23204;

    // ---- tiles ------------------------------------------------------------------------------------------------------------
    static final WorldTile ELENA_TILE = new WorldTile(2592, 3336, 0), NURSE_TILE = new WorldTile(2516, 3274, 0), LATHAS_TILE = new WorldTile(2577, 3298, 1),
            MOURNER_NORTH_TILE = new WorldTile(2551, 3327, 1), MOURNER_SOUTH_TILE = new WorldTile(2551, 3324, 1),
            OMART_SIDE = new WorldTile(2560, 3266, 0), KILRON_SIDE = new WorldTile(2555, 3266, 0),
            CUPBOARD_TILE = new WorldTile(2611, 3326, 0), BOX_TILE = new WorldTile(2516, 3278, 0), CAULDRON_TILE = new WorldTile(2543, 3332, 0),
            CRATE_TILE = new WorldTile(2554, 3327, 1);
    /** Doors and gates: {map tile, outside side, inside side}. A wall door's wall is on the edge between its two sides. */
    static final WorldTile[] HQ_FRONT = door(2551, 3320, 0, 2551, 3320, 2551, 3321), HQ_BACK = door(2551, 3328, 0, 2551, 3328, 2551, 3327),
            FENCE = door(2541, 3331, 0, 2541, 3331, 2542, 3331),
            CAGE_SOUTH = door(2552, 3325, 1, 2551, 3325, 2552, 3325), CAGE_NORTH = door(2552, 3326, 1, 2551, 3326, 2552, 3326),
            WALL_SOUTH = door(2558, 3299, 0, 2559, 3299, 2557, 3299), WALL_NORTH = door(2558, 3300, 0, 2559, 3300, 2557, 3300),
            VARROCK_SOUTH = door(3264, 3405, 0, 3263, 3405, 3264, 3405), VARROCK_NORTH = door(3264, 3406, 0, 3263, 3406, 3264, 3406),
            BEDROOM = door(3283, 3382, 0, 3282, 3382, 3283, 3382),
            CAMP_WEST = door(2517, 3356, 0, 2517, 3356, 2517, 3357), CAMP_EAST = door(2518, 3356, 0, 2518, 3356, 2518, 3357);
    private static WorldTile[] door(int x, int y, int plane, int ox, int oy, int ix, int iy) {
        return new WorldTile[]{new WorldTile(x, y, plane), new WorldTile(ox, oy, plane), new WorldTile(ix, iy, plane)};
    }

    /** Rewards: RS3 wiki Biohazard "Rewards" (3 QP from the definition, 1,250 Thieving XP; the gate and the camp are module unlocks). */
    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.none().xp(Skills.THIEVING, 1250);

    // ---- the upstairs mourners' combat (RS3 wiki Mourner, version "Headquarters, female": level 33, 1,200 LP, max melee 96,
    //      speed 4; cache params 641/2865/29/26/2848 of 19633, verified in verifyMore). The wiki gives no respawn time.
    static final int MOURNER_LEVEL = 33, MOURNER_LIFE_POINTS = 1200, MOURNER_MELEE_STORE = 960, MOURNER_ARMOUR = 368, MOURNER_ACCURACY = 368, MOURNER_SPEED = 4,
            MOURNER_CLASS = 1, MOURNER_WEAKNESS = 2, MOURNER_RESPAWN_TICKS = 50;

    private List<Native950QuestSpawns.Spawn> rows;
    private final Native950QBiohazardDialogue talk = new Native950QBiohazardDialogue(this);

    Native950QBiohazard() { super(KEY, DEFINITION, "Biohazard"); }

    // ================================================================================================ state
    @Override protected boolean legal(int stage, int flags) { return rows(stage, flags); }

    /** Every (stage, flags) this quest writes (DELIVERED already removed). */
    static boolean rows(int stage, int flags) {
        switch (stage) {
            case 0: case STARTED: case JERICO_TOLD: case FED: case RELEASED: case CROSSED: case POISONED: case FOUND: case ANALYSED: case LATHAS: case COMPLETE:
                return flags == 0;
            case SAMPLES: case PAPER: return flags >= 0 && (flags & ~CARRY_BITS) == 0;
            default: return false;
        }
    }

    static int carried(int flags, int shift) { return (flags >>> shift) & 3; }
    static int carrying(int flags, int shift, int vial) { return (flags & ~(3 << shift)) | ((vial & 3) << shift); }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        switch (stage) {
            case 0: return Arrays.asList("I can start this quest by speaking to Elena in her house", "in East Ardougne. I must have completed Plague City.");
            case STARTED: return Arrays.asList("The mourners confiscated Elena's distillator.", "Elena says her father's friend Jerico, who lives next to", "the chapel, may help me cross the wall.");
            case JERICO_TOLD: return Arrays.asList("Jerico's friend Omart has a rope ladder at the south end", "of the wall. First the watchtower guards must be distracted.");
            case FED: return Arrays.asList("I threw bird feed on the watchtower. Now for the pigeons.");
            case RELEASED: return Arrays.asList("The pigeons are distracting the watchtower guards.", "I should ask Omart to get me over the wall.");
            case CROSSED: return Arrays.asList("I am in West Ardougne. The distillator is in the", "mourner headquarters, but the mourners are eating.");
            case POISONED: return Arrays.asList("The mourners have food poisoning and await a doctor.", "A doctor could walk into their headquarters.");
            case FOUND: return Arrays.asList("I found Elena's distillator. I should take it to her.");
            case SAMPLES: case PAPER: {
                List<String> out = new ArrayList<>();
                out.add(stage == SAMPLES ? "I need touch paper from the chemist in Rimmington." : "I have touch paper from the chemist.");
                out.add("The chemist's errand boys can smuggle the vials into Varrock.");
                out.add("Guidor lives in the gated south-east of Varrock.");
                return out;
            }
            case ANALYSED: return Arrays.asList("Guidor says there is no plague. I should tell Elena.");
            case LATHAS: return Arrays.asList("Elena wants me to see King Lathas in Ardougne castle.");
            default: {
                List<String> out = new ArrayList<>(Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", "The plague in West Ardougne was a lie."));
                if (Native950QuestRewards.owed(p, this)) out.add("King Lathas still owes me my reward.");
                return out;
            }
        }
    }

    @Override protected String owedLine(Player p) { return "Collect your reward from King Lathas in Ardougne castle."; }

    // ================================================================================================ cache identity
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (varbit() || variable() != QUEST_VARP || started() != STARTED || completed() != COMPLETE || q.points != 3)
            throw new IllegalStateException("Biohazard var row changed: " + variable() + " " + started() + "-" + completed() + ", " + q.points + " QP");
        if (!"1,250 Thieving XP".equals(q.text(7818))
                || !"Ability to travel freely through the West Ardougne gate<br>Use of the Combat Training Camp north of Ardougne".equals(q.text(7823)))
            throw new IllegalStateException("Biohazard reward text changed");
        npc(ELENA, "Elena", "Talk to"); npc(JERICO, "Jerico", "Talk to"); npc(OMART, "Omart", "Talk to"); npc(KILRON, "Kilron", "Talk to");
        npc(NURSE_SARAH, "Nurse Sarah", "Talk to"); npc(NURSE_SARAH_AMBIENT, "Nurse Sarah", null); npc(HQ_MOURNER, "Mourner", "Talk to");
        npc(MOURNER_STANDIN, "Mourner", null); npc(WATCHTOWER_MOURNER, "Mourner", null); npc(CHEMIST, "Chemist", "Talk to");
        npc(CHANCY, "Chancy", "Talk to"); npc(CHANCY_VARROCK, "Chancy", "Talk to"); npc(DA_VINCI, "Da Vinci", "Talk to"); npc(DA_VINCI_VARROCK, "Da Vinci", "Talk to");
        npc(HOPS, "Hops", "Talk to"); npc(HOPS_VARROCK, "Hops", "Talk to"); npc(VARROCK_GUARD, "Guard", "Talk to"); npc(GUIDORS_WIFE, "Guidor's wife", "Talk to");
        npc(GUIDOR, "Guidor", "Talk to"); npc(KING_LATHAS, "King Lathas", "Talk to"); npc(CAMP_GUARD, "Guard", "Talk to");
        NPCDefinitions mourner = NPCDefinitions.getNPCDefinitions(HQ_MOURNER);
        if (!"Attack".equals(mourner.menuOptions[1]) || mourner.combatLevel != MOURNER_LEVEL || param(mourner, 641) != MOURNER_MELEE_STORE || param(mourner, 2865) != MOURNER_ARMOUR
                || param(mourner, 29) != MOURNER_ACCURACY || param(mourner, 14) != MOURNER_SPEED || param(mourner, 26) != MOURNER_CLASS || param(mourner, 2848) != MOURNER_WEAKNESS)
            throw new IllegalStateException("Biohazard HQ mourner 19633 combat definition changed");
        multiNpc(NURSE_SARAH_MULTI, VARBIT_NURSE, NURSE_SARAH); multiNpc(HQ_MOURNER_MULTI, VARBIT_HQ_MOURNERS, HQ_MOURNER);
        item(ETHENEA, "Ethenea", null); item(LIQUID_HONEY, "Liquid honey", null); item(SULPHURIC_BROLINE, "Sulphuric broline", null);
        item(PLAGUE_SAMPLE, "Plague sample", null); item(TOUCH_PAPER, "Touch paper", null); item(DISTILLATOR, "Distillator", null);
        item(BIRD_FEED, "Bird feed", null); item(CAGE_KEY, "Key", null); item(PIGEON_CAGE, "Pigeon cage", "Open"); item(PIGEON_CAGE_EMPTY, "Pigeon cage", null);
        item(PRIEST_GOWN_TOP, "Priest gown", "Wear"); item(PRIEST_GOWN_BOTTOM, "Priest gown", "Wear"); item(DOCTORS_GOWN, "Doctors' gown", "Wear"); item(ROTTEN_APPLE, "Rotten apple", "Eat");
        if (ItemDefinitions.getItemDefinitions(DOCTORS_GOWN).equipSlot != Equipment.SLOT_CHEST || ItemDefinitions.getItemDefinitions(PRIEST_GOWN_TOP).equipSlot != Equipment.SLOT_CHEST
                || ItemDefinitions.getItemDefinitions(PRIEST_GOWN_BOTTOM).equipSlot != Equipment.SLOT_LEGS)
            throw new IllegalStateException("Biohazard gown equipment slots changed");
        object(CUPBOARD, "Cupboard", "Open"); object(CUPBOARD_OPEN, "Cupboard", "Search"); object(WATCHTOWER_FENCE, "Watchtower fence", "Investigate");
        object(HQ_FENCE, "Fence", "Squeeze-through"); object(CAULDRON, "Cauldron", null); object(HQ_DOOR, null, null); object(HQ_DOOR_FORM, "Door", "Open");
        object(BOX, "Box", "Open"); object(BOX_OPEN, "Box", "Search"); object(CAGE_GATE_SOUTH, "Gate", "Open"); object(CAGE_GATE_NORTH, "Gate", "Open");
        object(DISTILLATOR_CRATE, "Crate", "Search"); object(WALL_DOOR_SOUTH, "Ardougne wall door", "Open"); object(WALL_DOOR_NORTH, "Ardougne wall door", "Open");
        object(VARROCK_GATE_SOUTH, "Gate", "Open"); object(VARROCK_GATE_NORTH, "Gate", "Open"); object(BEDROOM_DOOR, "Bedroom door", "Open");
        object(CAMP_GATE_WEST, "Gate", "Open"); object(CAMP_GATE_EAST, "Gate", "Open"); object(HQ_STAIRS, "Staircase", "Climb-up"); object(HQ_STAIRS_DOWN, "Staircase", "Climb-down");
        object(HQ_INNER_DOOR, "Door", "Open"); object(HQ_UPSTAIRS_DOOR, "Door", "Open");
        for (int id : new int[]{CUPBOARD_OPEN, BOX_OPEN}) if (!"Close".equals(ObjectDefinitions.getObjectDefinitions(id).options[1])) throw new IllegalStateException("Biohazard object " + id + " lost Close");
        for (int id : new int[]{CAMP_GATE_WEST, CAMP_GATE_EAST}) if (!"Quick open".equals(ObjectDefinitions.getObjectDefinitions(id).options[1])) throw new IllegalStateException("Biohazard gate " + id + " lost Quick open");
        ObjectDefinitions hq = ObjectDefinitions.getObjectDefinitions(HQ_DOOR);
        if (hq.configFileId != VARBIT_HQ_DOOR || hq.transforms == null || hq.transforms.length < 1 || hq.transforms[0] != HQ_DOOR_FORM)
            throw new IllegalStateException("Biohazard HQ door multiloc 2036 changed: varbit " + hq.configFileId);
    }
    private static int param(NPCDefinitions n, int key) {
        Object v = n.clientScriptData == null ? null : n.clientScriptData.get(key);
        return v instanceof Integer ? (Integer) v : Integer.MIN_VALUE;
    }
    private static void npc(int id, String name, String option1) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.name) || d.menuOptions == null || !(option1 == null ? d.menuOptions[0] == null : option1.equals(d.menuOptions[0])))
            throw new IllegalStateException("Biohazard NPC " + id + " changed: " + d.name + " " + (d.menuOptions == null ? "" : Arrays.toString(d.menuOptions)));
    }
    private static void multiNpc(int id, int varbit, int child) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (d.varbitId != varbit || d.transformTo == null || d.transformTo.length < 1 || d.transformTo[0] != child)
            throw new IllegalStateException("Biohazard multi-NPC " + id + " changed: varbit " + d.varbitId + " " + Arrays.toString(d.transformTo));
    }
    private static void item(int id, String name, String option) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        boolean ok = name.equals(d.name);
        if (ok && option != null) { ok = false; if (d.inventoryOptions != null) for (String o : d.inventoryOptions) if (option.equals(o)) ok = true; }
        if (!ok) throw new IllegalStateException("Biohazard item " + id + " changed: " + d.name);
    }
    private static void object(int id, String name, String option1) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        String got = d.name == null || "null".equals(d.name) ? null : d.name;
        String op = d.options == null ? null : d.options[0];
        if (!(name == null ? got == null : name.equals(got)) || !(option1 == null ? op == null || op.isEmpty() : option1.equals(op)))
            throw new IllegalStateException("Biohazard object " + id + " changed: " + d.name + " " + (d.options == null ? "" : Arrays.toString(d.options)));
    }

    // ================================================================================================ ids and world
    @Override public int[] npcIds() {
        return new int[]{ELENA, JERICO, OMART, KILRON, NURSE_SARAH, NURSE_SARAH_AMBIENT, HQ_MOURNER, MOURNER_STANDIN, CHEMIST, CHANCY, CHANCY_VARROCK,
                DA_VINCI, DA_VINCI_VARROCK, HOPS, HOPS_VARROCK, GUIDORS_WIFE, GUIDOR, KING_LATHAS};
    }
    @Override public int[] objectIds() {
        return new int[]{CUPBOARD, CUPBOARD_OPEN, WATCHTOWER_FENCE, HQ_FENCE, CAULDRON, HQ_DOOR, BOX, BOX_OPEN, CAGE_GATE_SOUTH, CAGE_GATE_NORTH,
                DISTILLATOR_CRATE, WALL_DOOR_SOUTH, WALL_DOOR_NORTH, VARROCK_GATE_SOUTH, VARROCK_GATE_NORTH, BEDROOM_DOOR, CAMP_GATE_WEST, CAMP_GATE_EAST};
    }
    @Override public int[] itemIds() { return new int[]{PIGEON_CAGE}; }
    @Override public WorldTile devTile() { return new WorldTile(2591, 3336, 0); }

    static Native950NpcCombatProfile mournerProfile() {
        return new Native950NpcCombatProfile(HQ_MOURNER, 1, MOURNER_LEVEL, MOURNER_LIFE_POINTS / 10, 1, 1, MOURNER_MELEE_STORE / 100, MOURNER_SPEED, 1, MOURNER_RESPAWN_TICKS,
                -1, -1, -1,
                (int) Math.round(MOURNER_ACCURACY / com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ACCURACY_RATING_DIVISOR),
                (int) Math.round(MOURNER_ARMOUR / com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ARMOUR_RATING_DIVISOR),
                "Mourner", true, true, true, 0, MOURNER_ARMOUR, MOURNER_ACCURACY, MOURNER_CLASS, MOURNER_WEAKNESS, null,
                Native950CombatStyles.MELEE, 1, false, true, Native950CombatStyles.MELEE, 641, MOURNER_MELEE_STORE / 10);
    }

    /**
     * Nurse Sarah's Talk-to form (multi-NPC 373 draws 19636 at varbit 23204 = 0; the Ardougne table stands the option-less
     * 19610 on her wiki pin, hidden in {@link #visible}); the two level-33 mourners upstairs in the headquarters (multi-NPC
     * 370 draws 19633 at varbit 23226 = 0; the live spawns place option-less 8953 stand-ins there, hidden in {@link #visible}).
     * Dedupe radius 0: the two mourner rows share an id three tiles apart.
     */
    @Override public synchronized List<Native950QuestSpawns.Spawn> spawns() {
        if (rows != null) return rows;
        Native950NpcCombatProfile profile = mournerProfile();
        rows = Collections.unmodifiableList(Arrays.asList(
                Native950QuestSpawns.at(NURSE_SARAH, NURSE_TILE.getX(), NURSE_TILE.getY(), 0),
                Native950QuestSpawns.at(HQ_MOURNER, MOURNER_SOUTH_TILE.getX(), MOURNER_SOUTH_TILE.getY(), 1, 0, 0, profile),
                Native950QuestSpawns.at(HQ_MOURNER, MOURNER_NORTH_TILE.getX(), MOURNER_NORTH_TILE.getY(), 1, 0, 0, profile)));
        return rows;
    }

    static boolean home(NPC n, int id, WorldTile tile, int radius) {
        if (n == null || n.getId() != id) return false;
        WorldTile h = n.getRespawnTile();
        if (h == null) h = n;
        return h.getPlane() == tile.getPlane() && Math.abs(h.getX() - tile.getX()) <= radius && Math.abs(h.getY() - tile.getY()) <= radius;
    }
    static boolean homeElena(NPC n) { return home(n, ELENA, ELENA_TILE, 1); }
    static boolean hqMourner(NPC n) { return home(n, HQ_MOURNER, MOURNER_SOUTH_TILE, 0) || home(n, HQ_MOURNER, MOURNER_NORTH_TILE, 0); }

    /** Per-viewer publication: the option-less stand-ins on the tiles this quest's own rows replace are never drawn. Hot path. */
    @Override public boolean visible(Player viewer, NPC n) {
        if (n == null) return true;
        switch (n.getId()) {
            case NURSE_SARAH_AMBIENT: return !home(n, NURSE_SARAH_AMBIENT, NURSE_TILE, 0);
            case MOURNER_STANDIN: return !home(n, MOURNER_STANDIN, MOURNER_SOUTH_TILE, 0) && !home(n, MOURNER_STANDIN, MOURNER_NORTH_TILE, 0);
            default: return super.visible(viewer, n);
        }
    }

    // ================================================================================================ NPCs
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (p == null || n == null || option != 1 || !"Talk to".equals(label(n, option))) return false;
        return talk.claims(p, n);
    }
    private static String label(NPC n, int option) { try { return n.getNative950MenuOption(option); } catch (RuntimeException e) { return null; } }
    /** The chemist keeps his own menu: Biohazard is one topic beside it (his transcript: "Ask about Biohazard."). */
    @Override public String topic(Player p, NPC n) { return n != null && n.getId() == CHEMIST ? "Ask about Biohazard." : null; }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        talk.open(p, n);
    }

    /** Transcript "Upon killing the mourner": the key goes straight into the backpack (on the floor beside the mourner when there is no room). */
    @Override public void onNpcDeath(Player killer, NPC n) {
        if (killer == null || !hqMourner(n) || !Native950QuestKills.creditOnce(this, killer, n, HQ_MOURNER)) return;
        if (!at(killer, POISONED) || Native950QuestExchange.owns(killer, CAGE_KEY)) return;
        killer.sendMessage("You search the mourner...");
        boolean given = Native950QuestExchange.exchange(killer, new Item[0], new Item[]{new Item(CAGE_KEY, 1)}, () -> word(killer),
                () -> at(killer, POISONED) && !Native950QuestExchange.owns(killer, CAGE_KEY), () -> { });
        if (!given) Native950QuestGroundItems.ensurePrivate(killer, CAGE_KEY, new WorldTile(n.getX(), n.getY(), n.getPlane()));
        killer.sendMessage("and find a key.");
    }

    // ================================================================================================ objects
    static boolean at(WorldObject o, int id, WorldTile t) { return o != null && o.getId() == id && o.getX() == t.getX() && o.getY() == t.getY() && o.getPlane() == t.getPlane(); }
    static boolean watchtowerFence(WorldObject o) { return o != null && o.getId() == WATCHTOWER_FENCE && Native950QuestReach.inside(o, 0, 2558, 3300, 2564, 3307); }
    /**
     * The fence (a wall on the north edge of 2559,3301) has no walkable face in the 950 map: floor decoration blocks 2559,3301
     * and 2559,3302. It is used from the open row south of it, the tile below its own.
     */
    static final WorldTile FENCE_STAND = new WorldTile(2559, 3300, 0);
    static boolean atFence(Player p, WorldObject o) {
        return watchtowerFence(o) && Native950QuestReach.ready(p) && Native950QuestReach.current(o) && (p.matches(FENCE_STAND) || Native950QuestReach.beside(p, o));
    }
    static boolean cauldron(WorldObject o) { return at(o, CAULDRON, CAULDRON_TILE); }
    static boolean cupboard(WorldObject o, int id) { return at(o, id, CUPBOARD_TILE); }
    static boolean box(WorldObject o, int id) { return at(o, id, BOX_TILE); }
    static boolean crate(WorldObject o) { return at(o, DISTILLATOR_CRATE, CRATE_TILE); }
    /** The door/gate rows this module claims, or null. */
    static WorldTile[] door(WorldObject o) {
        if (o == null) return null;
        for (WorldTile[] d : new WorldTile[][]{HQ_FRONT, HQ_BACK, FENCE, CAGE_SOUTH, CAGE_NORTH, WALL_SOUTH, WALL_NORTH, VARROCK_SOUTH, VARROCK_NORTH, BEDROOM, CAMP_WEST, CAMP_EAST})
            if (o.getX() == d[0].getX() && o.getY() == d[0].getY() && o.getPlane() == d[0].getPlane() && o.getId() == doorId(d)) return d;
        return null;
    }
    static int doorId(WorldTile[] d) {
        if (d == HQ_FRONT || d == HQ_BACK) return HQ_DOOR;
        if (d == FENCE) return HQ_FENCE;
        if (d == CAGE_SOUTH) return CAGE_GATE_SOUTH;
        if (d == CAGE_NORTH) return CAGE_GATE_NORTH;
        if (d == WALL_SOUTH) return WALL_DOOR_SOUTH;
        if (d == WALL_NORTH) return WALL_DOOR_NORTH;
        if (d == VARROCK_SOUTH) return VARROCK_GATE_SOUTH;
        if (d == VARROCK_NORTH) return VARROCK_GATE_NORTH;
        if (d == BEDROOM) return BEDROOM_DOOR;
        if (d == CAMP_WEST) return CAMP_GATE_WEST;
        return CAMP_GATE_EAST;
    }
    /** The south-east Varrock gate is a quest gate only while the samples are on their way (RS3 wiki update 20 January 2026). */
    boolean varrockGateClaimed(Player p) { return valid(p) && (stage(p) == SAMPLES || stage(p) == PAPER); }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || o == null) return false;
        WorldTile[] d = door(o);
        if (d != null) {
            if (d == VARROCK_SOUTH || d == VARROCK_NORTH) return option == 1 && varrockGateClaimed(p);
            if (d == CAMP_WEST || d == CAMP_EAST) return option == 1 || option == 2;
            return option == 1;
        }
        if (cupboard(o, CUPBOARD_OPEN) || box(o, BOX_OPEN)) return option == 1 || option == 2;
        return option == 1 && (cupboard(o, CUPBOARD) || box(o, BOX) || watchtowerFence(o) || crate(o));
    }

    @Override public WorldTile approach(Player p, WorldObject o, int option) {
        if (watchtowerFence(o)) return FENCE_STAND;
        WorldTile[] d = door(o);
        return d == null ? null : Native950QuestDoors.approach(p, d[1], d[2]);
    }
    @Override public WorldTile approachItem(Player p, WorldObject o, int itemId) { return watchtowerFence(o) ? FENCE_STAND : null; }

    /** The HQ doors are multiloc 2036, drawn as door 91993 at varbit 23198 = 0 (nothing in this port sets that varbit). */
    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        WorldTile[] d = door(o);
        return (d == HQ_FRONT || d == HQ_BACK) && clickedId == HQ_DOOR_FORM;
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!Native950QuestReach.ready(p) || !Native950QuestReach.current(o)) return;
        verifyCacheBindings();
        WorldTile[] d = door(o);
        if (d != null) { talk.door(p, o, d, option); return; }
        if (cupboard(o, CUPBOARD)) { openTemporarily(p, o, CUPBOARD_OPEN); return; }
        if (cupboard(o, CUPBOARD_OPEN)) { if (option == 2) close(o); else talk.searchCupboard(p, o); return; }
        if (box(o, BOX)) { openTemporarily(p, o, BOX_OPEN); p.sendMessage("You open the box."); return; }
        if (box(o, BOX_OPEN)) { if (option == 2) close(o); else searchBox(p, o); return; }
        if (watchtowerFence(o)) { talk.investigateFence(p, o); return; }
        if (crate(o)) searchCrate(p, o);
    }
    private static void openTemporarily(Player p, WorldObject o, int openId) {
        if (!Native950QuestReach.beside(p, o)) return;
        p.faceObject(o);
        World.spawnObjectTemporary(new WorldObject(openId, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()), 60000L);
    }
    private static void close(WorldObject o) { if (World.isSpawnedObject(o)) World.removeObject(o); }

    /** The quest's own scenery answers any item (pitfall 8): bird feed on the watchtower, the rotten apple in the stew, the key on the cage. */
    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (p == null || o == null) return false;
        WorldTile[] d = door(o);
        return d == CAGE_SOUTH || d == CAGE_NORTH || watchtowerFence(o) || cauldron(o) || crate(o) || cupboard(o, CUPBOARD) || cupboard(o, CUPBOARD_OPEN)
                || box(o, BOX) || box(o, BOX_OPEN);
    }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId || !Native950QuestReach.ready(p) || !Native950QuestReach.current(o)) return;
        verifyCacheBindings();
        WorldTile[] d = door(o);
        if (itemId == CAGE_KEY && (d == CAGE_SOUTH || d == CAGE_NORTH)) { talk.keyOnGate(p, o, d); return; }
        if (watchtowerFence(o)) { if (!atFence(p, o)) return; if (itemId == BIRD_FEED) throwFeed(p, o, slot); else p.sendMessage("Nothing interesting happens."); return; }
        if (!Native950QuestReach.beside(p, o)) return;
        if (itemId == ROTTEN_APPLE && cauldron(o)) { poison(p, o, slot); return; }
        p.sendMessage("Nothing interesting happens.");
    }

    /** Transcript "Using bird feed on the watchtower fence" (stage 2 -> 3). */
    private void throwFeed(Player p, WorldObject o, int slot) {
        if (!at(p, JERICO_TOLD)) { p.sendMessage("Nothing interesting happens."); return; }
        if (Native950QuestExchange.exchangeSlot(p, slot, BIRD_FEED, new Item[0], () -> word(p), () -> atFence(p, o) && at(p, JERICO_TOLD), () -> set(p, FED, 0))) {
            p.sendMessage("You throw a handful of seeds onto the watchtower.");
            p.sendMessage("The mourners do not seem to notice.");
        }
    }

    /** Transcript "Using a rotten apple with the cauldron" (stage 5 -> 6). */
    private void poison(Player p, WorldObject o, int slot) {
        if (!at(p, CROSSED)) { p.sendMessage("Nothing interesting happens."); return; }
        if (Native950QuestExchange.exchangeSlot(p, slot, ROTTEN_APPLE, new Item[0], () -> word(p), () -> Native950QuestReach.beside(p, o) && at(p, CROSSED), () -> set(p, POISONED, 0))) {
            p.sendMessage("You place the rotten apple in the pot...");
            p.sendMessage("and it quickly dissolves into the stew.");
            p.sendMessage("That wasn't very nice.");
        }
    }

    /** Transcript "Searching the box": a doctors' gown while the quest is under way and none is owned. */
    private void searchBox(Player p, WorldObject o) {
        if (!Native950QuestReach.beside(p, o)) return;
        p.sendMessage("You search the box...");
        int s = valid(p) ? stage(p) : 0;
        boolean gives = s >= STARTED && s < COMPLETE && !Native950QuestExchange.owns(p, DOCTORS_GOWN)
                && Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(DOCTORS_GOWN, 1)}, () -> word(p),
                        () -> Native950QuestReach.beside(p, o) && !Native950QuestExchange.owns(p, DOCTORS_GOWN), () -> { });
        if (gives) p.sendMessage("and find a doctors' gown.");
        else { if (s >= STARTED && s < COMPLETE && !Native950QuestExchange.owns(p, DOCTORS_GOWN)) noRoom(p); else p.sendMessage("but you find nothing of interest."); }
    }

    /** Transcript "Searching the crate with the distillator" (stage 6 -> 7; a lost distillator is found again at 7). */
    private void searchCrate(Player p, WorldObject o) {
        if (!Native950QuestReach.beside(p, o)) return;
        p.sendMessage("You search the crate...");
        int s = valid(p) ? stage(p) : 0;
        if ((s != POISONED && s != FOUND) || Native950QuestExchange.owns(p, DISTILLATOR)) { p.sendMessage("It's empty."); return; }
        boolean found = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(DISTILLATOR, 1)}, () -> word(p),
                () -> Native950QuestReach.beside(p, o) && at(p, s) && !Native950QuestExchange.owns(p, DISTILLATOR), () -> { if (s == POISONED) set(p, FOUND, 0); });
        if (found) p.sendMessage("and find Elena's distillator.");
        else noRoom(p);
    }

    static void noRoom(Player p) { noRoom(p, 1); }
    /** The space line when fewer than {@code needed} slots are free (a vetoed hand-over with room says nothing). */
    static void noRoom(Player p, int needed) { if (p.getInventory().getFreeSlots() < needed) p.sendMessage("You don't have enough space in your backpack."); }

    // ================================================================================================ items
    @Override public boolean handlesItem(Player p, int id, String option) { return id == PIGEON_CAGE && "Open".equals(option); }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != id || !Native950QuestReach.ready(p)) return;
        verifyCacheBindings();
        // Transcript "Opening the pigeon cage after using bird feed on the fence" (stage 3 -> 4), near the watchtower.
        if (!at(p, FED) || !nearWatchtower(p)) { p.sendMessage("Nothing interesting happens."); return; }
        if (Native950QuestExchange.exchangeSlot(p, slot, PIGEON_CAGE, new Item[]{new Item(PIGEON_CAGE_EMPTY, 1)}, () -> word(p),
                () -> at(p, FED) && nearWatchtower(p), () -> set(p, RELEASED, 0))) {
            p.sendMessage("The pigeons fly towards the watch tower.");
            p.sendMessage("The mourners are frantically trying to scare the pigeons away.");
        }
    }
    static boolean nearWatchtower(Player p) { return Native950QuestReach.inside(p, 0, 2550, 3290, 2572, 3315); }

    // ================================================================================================ teleports
    /**
     * RS3 wiki Biohazard ("Haven't given up"): "Teleporting with the plague sample in your inventory will destroy it"; the
     * wiki's table lists spells, tablets, jewellery, spirit trees and fairy rings, all of which report through
     * {@code ControlerManager.magicTeleported}. Transcript "Teleporting with the plague sample".
     */
    @Override public void afterTeleport(Player p, int type) {
        int held = p.getInventory().getNumberOf(PLAGUE_SAMPLE);
        if (held <= 0) return;
        if (Native950Skilling.consumeItem(p, PLAGUE_SAMPLE, held)) p.sendMessage("The plague sample is too delicate...it disintegrates in the crossing.");
    }

    // ================================================================================================ helpers for the dialogue
    static boolean wearingGown(Player p) { return p.getEquipment().getChestId() == DOCTORS_GOWN; }
    static boolean wearingPriestGown(Player p) { return p.getEquipment().getChestId() == PRIEST_GOWN_TOP && p.getEquipment().getLegsId() == PRIEST_GOWN_BOTTOM; }
    static boolean inBedroom(Player p) { return Native950QuestReach.inside(p, 0, 3283, 3380, 3287, 3386); }
}
