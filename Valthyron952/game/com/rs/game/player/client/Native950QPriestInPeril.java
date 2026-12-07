package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Priest in Peril (catalogue key 84, definition 276): RS3 wiki "Priest in Peril", "Priest in Peril/Quick guide" and
 * "Transcript:Priest in Peril", read 23 Sep 2026.
 *
 * <p><b>Stages</b> (varp 2171, started 1, completed 60). The cache pins three of them through multi-NPC 15255 (the
 * temple guardian): 0-1 shows the unattackable Cerberus 15256, exactly 2 the attackable Cerberus 7711, 3-59 nothing,
 * 60-61 Lycurgus 15257. The rest are chosen monotonic values inside [1, 60]:
 * <pre>
 *  1  STARTED        King Roald sent the player to Paterdomus
 *  2  KILL_DOG       'Drezel' at the temple door asked for the dog to be killed (cache: Cerberus attackable)
 *  3  DOG_KILLED     Cerberus is dead (cache: guardian gone)
 *  4  RETURN         King Roald sent the player back: the temple door opens, monks drop the golden key
 *  5  CELL_OPEN      the iron key unlocked Drezel's cell
 *  6  COFFIN_SEALED  the blessed water sealed the vampyre's coffin; Drezel waits in the mausoleum
 * 10..59 ESSENCE     Drezel asked for 50 rune essence; the value is 10 + the essence handed in so far
 * 60 COMPLETE        the river is purified (cache: Lycurgus guards the gate)
 * </pre>
 * Flags (server-only): the cell conversation, the monument swaps, Drezel's first post-rescue line and the first
 * post-quest talk. Everything else (keys, buckets, essence) is the player's own items.
 */
final class Native950QPriestInPeril extends Native950QuestBase {
    static final int KEY = 84, DEFINITION = 276;
    static final int STARTED = 1, KILL_DOG = 2, DOG_KILLED = 3, RETURN = 4, CELL_OPEN = 5, COFFIN_SEALED = 6, ESSENCE = 10, COMPLETE = 60;
    static final int ESSENCE_NEEDED = 50;

    // ---- flags (bits 0-9; bit 30 is the framework's DELIVERED) ----
    static final int CELL_TALKED = 1, KEY_SWAPPED = 1 << 1, DREZEL_TOLD = 1 << 8, POST_TALKED = 1 << 9;
    static final int GOLD_SHIFT = 2, GOLD_MASK = 0x3f << GOLD_SHIFT;

    // ---- NPCs (dumps/npcs.txt names; pinned in quest-84-950.properties) ----
    static final int KING_ROALD = 648, DREZEL = 7707, CERBERUS = 7711, CERBERUS_MULTI = 15255, CERBERUS_GUARD = 15256, LYCURGUS = 15257;
    static final int MONK = 22546, OTHER_MONK = 22547, FAKE_DREZEL = 22548;
    static final int[] MONKS = {MONK, OTHER_MONK, FAKE_DREZEL}, MONK_MULTIS = {1044, 1045, 1046};
    static final int DREZEL_CELL_MULTI = 1047, DREZEL_MAUSOLEUM_MULTI = 1049;

    // ---- items ----
    static final int GOLDEN_KEY = 2944, IRON_KEY = 2945, BUCKET = 1925, BUCKET_OF_WATER = 1929, MURKY_WATER = 2953, BLESSED_WATER = 2954;
    static final int RUNE_ESSENCE = 1436, PURE_ESSENCE = 7936, WOLFBANE = 2952, LAMP = 41363;
    static final int GOLDEN_TINDERBOX = 2946, GOLDEN_CANDLE = 2947, GOLDEN_POT = 2948, GOLDEN_HAMMER = 2949, GOLDEN_FEATHER = 2950, GOLDEN_NEEDLE = 2951;
    static final int WHITE_CANDLE = 36, FEATHER = 314, TINDERBOX = 590, NEEDLE = 1733, EMPTY_POT = 1931, HAMMER = 2347;
    /**
     * The monks' ordinary drops (RS3 wiki "Monk of Zamorak (Paterdomus)", Drops): Bones always; one main roll of
     * Zamorak robe (top) 1035 at 1/22 and Zamorak robe (bottom) 1033 at 1/22. The children 22546-22548 have no row in
     * the engine's drop tables (the r6 harvest never placed them; the 910 fallback is empty for them), so the module
     * that places them drops these itself. The tertiary crumpled note (1/25) is not dropped: see the report.
     */
    static final int BONES = 526, ZAMORAK_ROBE_TOP = 1035, ZAMORAK_ROBE_BOTTOM = 1033, MONK_MAIN_ROLL = 22;
    /** Param 58 = 14062: the lamp grants 1,406.2 XP (the wiki and the reward text round it to 1,406); since July 2018 no Prayer level is required (param 124 = 1). */
    static final double LAMP_XP = 1406.2;

    // ---- objects (950 map placements, tools/quests100/priestinperil/PipObjectsProbe) ----
    static final int LARGE_DOOR_SOUTH = 30708, LARGE_DOOR_NORTH = 30707, CELL_DOOR = 3463, COFFIN = 30728, WELL = 3485;
    static final int MAUSOLEUM = 30571, LADDER = 30575, GATE = 3444, DREZEL_GATE = 3445;
    /**
     * The temple's upper staircases. Workaround: the 950 map flags the tiles touching them as blocked floor (terrain flag
     * 0x1 -> clip 0x40000: 3406,3483 and 3407,3482 beside 102045) or the router's object route to them is only an
     * "alternative" one (102046/102047 on the first floor), so the generic navigation owner refuses every one of them
     * ("You cannot reach that object"): a player could climb to the first floor and never reach Drezel's cell nor come
     * back down. The quest claims these four pieces; each is used from one free stand tile the router reaches (or from
     * beside it) and lands on a free tile beside the other end. The ground-floor "Climb up" pieces work generically.
     * {object, x, y, plane, stand x, stand y (-1: any adjacent tile), arrival x, arrival y, arrival plane}.
     */
    static final int STAIRS_UP = 102045, STAIRS_DOWN = 102048, STAIRS_FIRST_SOUTH = 102047, STAIRS_FIRST_NORTH = 102046;
    static final int[][] STAIRS = {
        {STAIRS_UP, 3406, 3482, 1, 3407, 3483, 3408, 3483, 2},
        {STAIRS_DOWN, 3407, 3483, 2, -1, -1, 3408, 3483, 1},
        {STAIRS_FIRST_SOUTH, 3414, 3480, 1, 3414, 3482, 3414, 3482, 0},
        {STAIRS_FIRST_NORTH, 3414, 3490, 1, 3414, 3489, 3414, 3489, 0},
    };
    static final WorldTile TOP_FLOOR_ARRIVAL = new WorldTile(3408, 3483, 2), FIRST_FLOOR_ARRIVAL = new WorldTile(3408, 3483, 1);

    /** The seven monuments around the well: object, x, y, the item it holds, the item that swaps for it, the flag bit, the inscription. */
    static final class Monument {
        final int object, x, y, held, swap, bit; final String inscription, heldName, swapName, noun;
        Monument(int object, int x, int y, int held, int swap, int bit, String noun, String inscription) {
            this.object = object; this.x = x; this.y = y; this.held = held; this.swap = swap; this.bit = bit; this.noun = noun; this.inscription = inscription;
            this.heldName = held == IRON_KEY ? "iron key" : "golden " + noun; this.swapName = held == IRON_KEY ? "golden key" : noun;
        }
    }
    /** Positions: RS3 wiki "Monument (Paterdomus)" (west = iron key ... south = golden pot); inscriptions: Transcript "Study monument". */
    static final Monument[] MONUMENTS = {
        new Monument(3493, 3417, 9890, IRON_KEY, GOLDEN_KEY, KEY_SWAPPED, "key", "Saradomin is the key that unlocks the mysteries of life."),
        new Monument(3499, 3418, 9894, GOLDEN_NEEDLE, NEEDLE, 1 << GOLD_SHIFT, "needle", "Saradomin is the needle that binds our lives together."),
        new Monument(3494, 3423, 9895, GOLDEN_TINDERBOX, TINDERBOX, 1 << (GOLD_SHIFT + 1), "tinderbox", "Saradomin is the spark that lights the fire in our hearts."),
        new Monument(3497, 3427, 9894, GOLDEN_HAMMER, HAMMER, 1 << (GOLD_SHIFT + 2), "hammer", "Saradomin is the hammer that crushes evil everywhere."),
        new Monument(3495, 3428, 9890, GOLDEN_CANDLE, WHITE_CANDLE, 1 << (GOLD_SHIFT + 3), "candle", "Saradomin is the light that shines throughout our lives."),
        new Monument(3498, 3427, 9885, GOLDEN_FEATHER, FEATHER, 1 << (GOLD_SHIFT + 4), "feather", "Saradomin is the delicate touch that brushes us with love."),
        new Monument(3496, 3423, 9884, GOLDEN_POT, EMPTY_POT, 1 << (GOLD_SHIFT + 5), "pot", "Saradomin is the vessel that keeps us safe from harm."),
    };

    // ---- tiles ----
    /** King Roald (Varrock city overlay, npc-spawn-index: 648 at 3222,3476,0). */
    static final WorldTile ROALD_TILE = new WorldTile(3222, 3476, 0);
    /** The temple doors: a wall on the east edge of x 3404 (rotation 2), so x 3404 is outside and x 3405 inside. */
    static final WorldTile DOOR_SOUTH_OUT = new WorldTile(3404, 3485, 0), DOOR_SOUTH_IN = new WorldTile(3405, 3485, 0),
            DOOR_NORTH_OUT = new WorldTile(3404, 3486, 0), DOOR_NORTH_IN = new WorldTile(3405, 3486, 0);
    /** The cell door: a wall on the east edge of 3412,3484 (rotation 2); the cell is x 3413-3415, y 3482-3489 on the top floor. */
    static final WorldTile CELL_OUT = new WorldTile(3412, 3484, 2), CELL_IN = new WorldTile(3413, 3484, 2);
    /** Drezel in his cell (no wiki pin; a free tile inside the cell) and in the mausoleum (wiki pin of 1049 at 3440,9895). */
    static final WorldTile DREZEL_CELL_TILE = new WorldTile(3414, 3486, 2), DREZEL_MAUSOLEUM_TILE = new WorldTile(3440, 9895, 0);
    /** The temple guardian (wiki pin of multi-NPC 15255, also the spawns.json tile of the standing 7711). */
    static final WorldTile GUARDIAN_TILE = new WorldTile(3405, 9902, 0);
    static final WorldTile COFFIN_TILE = new WorldTile(3410, 3485, 2), WELL_TILE = new WorldTile(3422, 9889, 0);
    /** Monk of Zamorak (Paterdomus) LocLine pins: {child id, x, y, plane} (1044 -> 22546, 1045 -> 22547, 1046 -> 22548). */
    static final int[][] MONK_ROWS = {
        {MONK, 3407, 3482, 0}, {MONK, 3407, 3489, 0}, {FAKE_DREZEL, 3408, 3486, 0}, {FAKE_DREZEL, 3412, 3482, 0}, {OTHER_MONK, 3412, 3486, 0},
        {OTHER_MONK, 3408, 3482, 1}, {MONK, 3409, 3486, 1}, {MONK, 3411, 3484, 1}, {OTHER_MONK, 3412, 3486, 1}, {FAKE_DREZEL, 3413, 3488, 1},
    };
    /** Monks respawn after 60 ticks: the legacy 910 combat row of the same monk (data/npcs/combatDefs.json, npc 1044). */
    static final int MONK_RESPAWN_TICKS = 60, MONK_WANDER = 5;
    /**
     * The monks' combat numbers. The cache's (verifyMore checks every one on the parents 1044-1046, which carry them for
     * their children): level 23, magic max-hit store 965 = 1632 (the wiki's 163.2), armour 2865 = 280, magic accuracy
     * 3 = 280, speed 14 = 4, combat class 26 = 3 (magic), weakness 2848 = 8 (arrows). The wiki's: 4,250 life points,
     * Attack and Magic 1. Constants, so spawns() never reads the cache.
     */
    static final int MONK_LEVEL = 23, MONK_MAGIC_STORE = 1632, MONK_ARMOUR = 280, MONK_ACCURACY = 280, MONK_SPEED = 4, MONK_CLASS = 3, MONK_WEAKNESS = 8, MONK_LIFE_POINTS = 4250;

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(new Item(LAMP, 1), new Item(WOLFBANE, 1));

    private List<Native950QuestSpawns.Spawn> rows;
    private final Native950QPriestInPerilDialogue talk = new Native950QPriestInPerilDialogue(this);

    Native950QPriestInPeril() { super(KEY, DEFINITION, "Priest in Peril"); }

    // =============================================================================================== state
    /** Flags a stage may carry. */
    static int allowed(int stage) {
        if (stage == 0) return 0;
        int f = GOLD_MASK;
        if (stage >= RETURN) f |= CELL_TALKED | KEY_SWAPPED;
        if (stage >= COFFIN_SEALED) f |= DREZEL_TOLD;
        if (stage == COMPLETE) f |= POST_TALKED;
        return f;
    }
    static boolean legalStage(int stage) { return stage >= 0 && stage <= COFFIN_SEALED || stage >= ESSENCE && stage <= COMPLETE; }
    @Override protected boolean legal(int stage, int flags) { return legalStage(stage) && flags >= 0 && (flags & ~allowed(stage)) == 0; }

    /** The stage this player's client is shown (the started value for a malformed row): per-viewer NPC forms use it. */
    int shown(Player p) { return publishedStage(p); }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        if (stage == 0) return Arrays.asList("I can start this quest by speaking to King Roald in Varrock Palace.");
        if (stage == STARTED) return Arrays.asList("King Roald asked me to find out what has happened to Drezel,", "the priest of the temple on the river Salve, east of Varrock.");
        if (stage == KILL_DOG) return Arrays.asList("A voice claiming to be Drezel asked me to kill the dog", "in the mausoleum north of the temple.");
        if (stage == DOG_KILLED) return Arrays.asList("I killed the dog. I should tell King Roald what happened.");
        if (stage == RETURN) {
            if (Native950QuestExchange.owns(p, IRON_KEY)) return Arrays.asList("I found an iron key in the monuments under the temple.", "I should try it on Drezel's cell door on the top floor.");
            if ((flags & CELL_TALKED) != 0) return Arrays.asList("Drezel is locked in a cell on the top floor of the temple.", "I need to find the key to his cell.");
            return Arrays.asList("The dog was a guardian. King Roald ordered me back to the", "temple to find out what is really going on.");
        }
        if (stage == CELL_OPEN) return Arrays.asList("I unlocked Drezel's cell, but a vampyre in a coffin stops him", "leaving. Water from the Salve, blessed, might hold it at bay.");
        if (stage == COFFIN_SEALED) return Arrays.asList("I sealed the vampyre in its coffin with blessed water.", "Drezel will meet me by the monuments under the temple.");
        if (stage >= ESSENCE && stage < COMPLETE) return Arrays.asList("Drezel needs 50 rune essence (or 25 pure essence) to purify", "the river Salve. He still needs " + (ESSENCE_NEEDED - (stage - ESSENCE)) + " more.");
        return Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", Native950QuestRewards.owed(p, this) ? "Drezel is holding my reward." : "I helped Drezel purify the river Salve.");
    }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your reward from Drezel in the mausoleum."; }

    // =============================================================================================== cache
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (varbit() || variable() != 2171 || started() != STARTED || completed() != COMPLETE || q.points != 1)
            throw new IllegalStateException("Priest in Peril var row changed: " + variable() + " " + started() + ".." + completed());
        npc(KING_ROALD, "King Roald", "Talk to"); npc(DREZEL, "Drezel", "Talk to"); npc(CERBERUS, "Cerberus", null);
        if (NPCDefinitions.getNPCDefinitions(CERBERUS).combatLevel != 33 || !"Attack".equals(NPCDefinitions.getNPCDefinitions(CERBERUS).menuOptions[1]))
            throw new IllegalStateException("Cerberus 7711 is no longer the level 33 guardian with Attack at option 2");
        npc(CERBERUS_GUARD, "Cerberus", null); npc(LYCURGUS, "Lycurgus", null);
        for (int id : MONKS) {
            npc(id, "Monk of Zamorak", null);
            if (!"Attack".equals(NPCDefinitions.getNPCDefinitions(id).menuOptions[1])) throw new IllegalStateException("Monk " + id + " lost Attack");
        }
        // The temple guardian multi-NPC: 0-1 -> 15256, 2 -> 7711, 3-59 hidden, 60-61 -> 15257 on this quest's varp.
        NPCDefinitions guardian = NPCDefinitions.getNPCDefinitions(CERBERUS_MULTI);
        if (guardian.transformTo == null || guardian.varId != 2171 || guardian.transformTo.length < 62) throw new IllegalStateException("Multi-NPC 15255 no longer follows varp 2171");
        for (int v = 0; v <= 61; v++) {
            int want = v <= 1 ? CERBERUS_GUARD : v == 2 ? CERBERUS : v < 60 ? -1 : LYCURGUS;
            if (guardian.transformTo[v] != want) throw new IllegalStateException("Multi-NPC 15255 value " + v + " -> " + guardian.transformTo[v] + ", expected " + want);
        }
        // The monks' parents carry their combat parameters (the children carry none): level 23, magic class 3, speed 4,
        // armour/magic accuracy 280, magic max-hit store 1632 (= the wiki's 163.2), weakness 8 (arrows).
        for (int i = 0; i < MONK_MULTIS.length; i++) {
            NPCDefinitions m = NPCDefinitions.getNPCDefinitions(MONK_MULTIS[i]);
            if (m.transformTo == null || m.transformTo[0] != MONKS[i] || m.combatLevel != MONK_LEVEL || param(m, 965) != MONK_MAGIC_STORE || param(m, 2865) != MONK_ARMOUR
                    || param(m, 3) != MONK_ACCURACY || param(m, 14) != MONK_SPEED || param(m, 26) != MONK_CLASS || param(m, 2848) != MONK_WEAKNESS)
                throw new IllegalStateException("Monk multi-NPC " + MONK_MULTIS[i] + " changed");
        }
        for (int multi : new int[]{DREZEL_CELL_MULTI, DREZEL_MAUSOLEUM_MULTI}) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(multi);
            if (d.transformTo == null || d.transformTo[0] != DREZEL) throw new IllegalStateException("Drezel multi-NPC " + multi + " no longer shows 7707");
        }
        item(GOLDEN_KEY, "Golden key"); item(IRON_KEY, "Iron key"); item(BUCKET, "Bucket"); item(BUCKET_OF_WATER, "Bucket of water");
        item(MURKY_WATER, "Bucket of murky water"); item(BLESSED_WATER, "Bucket of blessed water"); item(RUNE_ESSENCE, "Rune essence");
        item(PURE_ESSENCE, "Pure essence"); item(WOLFBANE, "Wolfbane"); item(LAMP, "Prayer XP lamp");
        item(GOLDEN_TINDERBOX, "Golden tinderbox"); item(GOLDEN_CANDLE, "Golden candle"); item(GOLDEN_POT, "Golden pot"); item(GOLDEN_HAMMER, "Golden hammer");
        item(GOLDEN_FEATHER, "Golden feather"); item(GOLDEN_NEEDLE, "Golden needle"); item(WHITE_CANDLE, "White candle"); item(FEATHER, "Feather");
        item(TINDERBOX, "Tinderbox"); item(NEEDLE, "Needle"); item(EMPTY_POT, "Empty pot"); item(HAMMER, "Hammer");
        item(BONES, "Bones"); item(ZAMORAK_ROBE_TOP, "Zamorak robe"); item(ZAMORAK_ROBE_BOTTOM, "Zamorak robe");
        // The wiki's two Zamorak robe pages: (top) is 1035 and (bottom) 1033; the cache names both "Zamorak robe" and the top is the body-slot piece.
        if (ItemDefinitions.getItemDefinitions(ZAMORAK_ROBE_TOP).equipSlot != com.rs.game.player.Equipment.SLOT_CHEST
                || ItemDefinitions.getItemDefinitions(ZAMORAK_ROBE_BOTTOM).equipSlot != com.rs.game.player.Equipment.SLOT_LEGS)
            throw new IllegalStateException("Zamorak robe 1035/1033 are no longer the top/bottom pieces");
        if (ItemDefinitions.getItemDefinitions(RUNE_ESSENCE).isNoted() || ItemDefinitions.getItemDefinitions(PURE_ESSENCE).isNoted()) throw new IllegalStateException("essence ids are noted");
        if (!Native950QuestLamps.isLamp(LAMP) || Native950QuestLamps.skill(LAMP) != Skills.PRAYER || Native950QuestLamps.xp(LAMP) != LAMP_XP || Native950QuestLamps.minimumLevel(LAMP) != 1)
            throw new IllegalStateException("Prayer XP lamp 41363 is no longer 1,406.2 Prayer XP with no level requirement");
        object(LARGE_DOOR_SOUTH, "Large door", "Enter"); object(LARGE_DOOR_NORTH, "Large door", "Enter"); object(CELL_DOOR, "Cell door", "Interact");
        object(COFFIN, "Morytania coffin", "Interact"); object(WELL, "Well", "Search"); object(MAUSOLEUM, "Mausoleum", "Enter"); object(LADDER, "Ladder", "Climb-up");
        object(GATE, "Gate", "Open"); object(DREZEL_GATE, "Gate", "Open"); object(STAIRS_UP, "Staircase", "Climb up");
        object(STAIRS_DOWN, "Staircase", "Climb down"); object(STAIRS_FIRST_SOUTH, "Staircase", "Climb down"); object(STAIRS_FIRST_NORTH, "Staircase", "Climb down");
        for (Monument m : MONUMENTS) {
            object(m.object, "Monument", "Study");
            if (!"Take-from".equals(ObjectDefinitions.getObjectDefinitions(m.object).options[1])) throw new IllegalStateException("Monument " + m.object + " lost Take-from");
        }
        if (!"1,406 Prayer XP lamp".equals(q.text(7821)) || !"The blessed wolfbane dagger<br>5 kudos from Historian Minas at the Varrock Museum".equals(q.text(7823)))
            throw new IllegalStateException("Priest in Peril reward text changed: " + q.text(7821) + " / " + q.text(7823));
    }
    private static int param(NPCDefinitions d, int key) {
        Object v = d.clientScriptData == null ? null : d.clientScriptData.get(key);
        return v instanceof Integer ? (Integer) v : -1;
    }
    private static void npc(int id, String name, String option1) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.name) || option1 != null && (d.menuOptions == null || !option1.equals(d.menuOptions[0]))) throw new IllegalStateException("NPC " + id + " is no longer " + name);
    }
    private static void item(int id, String name) {
        if (!name.equals(ItemDefinitions.getItemDefinitions(id).getName())) throw new IllegalStateException("Item " + id + " is no longer " + name);
    }
    private static void object(int id, String name, String option1) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (!name.equals(d.name) || d.options == null || !option1.equals(d.options[0])) throw new IllegalStateException("Object " + id + " is no longer " + name + " / " + option1);
    }

    // =============================================================================================== world
    /**
     * The magic-style monk profile. The children 22546-22548 carry no combat parameters; their parents 1044-1046 do
     * (verifyMore pins them): level 23, speed 4, armour and magic accuracy 280, magic max-hit store 1632, class 3,
     * weakness 8. Life points 4,250 and Attack/Magic 1 are the RS3 wiki infobox's; no animations are guessed.
     */
    static Native950NpcCombatProfile monkProfile(int npcId) {
        return new Native950NpcCombatProfile(npcId, 1, MONK_LEVEL, MONK_LIFE_POINTS / 10, 1, 1, MONK_MAGIC_STORE / 100, MONK_SPEED, 1, MONK_RESPAWN_TICKS, -1, -1, -1,
                (int) Math.round(MONK_ACCURACY / com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ACCURACY_RATING_DIVISOR),
                (int) Math.round(MONK_ARMOUR / com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ARMOUR_RATING_DIVISOR),
                "Monk of Zamorak", true, true, true, 0, MONK_ARMOUR, MONK_ACCURACY, MONK_CLASS, MONK_WEAKNESS, null,
                Native950CombatStyles.MAGIC, 7, false, true, Native950CombatStyles.MAGIC, 965, MONK_MAGIC_STORE / 10);
    }

    @Override public synchronized List<Native950QuestSpawns.Spawn> spawns() {
        if (rows != null) return rows;
        List<Native950QuestSpawns.Spawn> out = new java.util.ArrayList<>();
        // Drezel: the cell's multi-NPC 1047 shows 7707 until he leaves; the mausoleum's 1049 shows 7707 (RoB varbit 31173
        // 0-45). Their own switches are not this quest's variable, so each is reproduced per viewer from this quest's row.
        out.add(Native950QuestSpawns.at(DREZEL, DREZEL_CELL_TILE.getX(), DREZEL_CELL_TILE.getY(), 2).shownTo((viewer, n) -> shown(viewer) < ESSENCE));
        out.add(Native950QuestSpawns.at(DREZEL, DREZEL_MAUSOLEUM_TILE.getX(), DREZEL_MAUSOLEUM_TILE.getY(), 0).shownTo((viewer, n) -> shown(viewer) >= COFFIN_SEALED));
        // The temple guardian 15255 on varp 2171: 15256 at 0-1, 15257 at 60-61 (7711 at 2 is the standing spawns.json one, see visible()).
        out.add(Native950QuestSpawns.at(CERBERUS_GUARD, GUARDIAN_TILE.getX(), GUARDIAN_TILE.getY(), 0).shownTo((viewer, n) -> shown(viewer) <= STARTED));
        out.add(Native950QuestSpawns.at(LYCURGUS, GUARDIAN_TILE.getX(), GUARDIAN_TILE.getY(), 0).shownTo((viewer, n) -> shown(viewer) >= COMPLETE));
        // The monks of Zamorak (1044-1046 -> 22546-22548 until River of Blood); dedupe radius 0: several rows share an id.
        for (int[] r : MONK_ROWS) out.add(Native950QuestSpawns.at(r[0], r[1], r[2], r[3], MONK_WANDER, 0, monkProfile(r[0])));
        rows = Collections.unmodifiableList(out);
        return rows;
    }

    /** The standing Cerberus 7711 (spawns.json, 3405,9902) is the multi-NPC's value-2 child: drawn only while this viewer is at stage 2. */
    static boolean guardian(NPC n) { return n != null && n.getId() == CERBERUS && Native950QuestReach.inside(n, 0, 3395, 9890, 3415, 9912); }
    @Override public boolean visible(Player viewer, NPC n) {
        if (viewer != null && guardian(n)) return shown(viewer) == KILL_DOG;
        return super.visible(viewer, n);
    }

    static boolean cellDrezel(NPC n) { return n != null && n.getId() == DREZEL && Native950QuestReach.inside(n, 2, 3413, 3482, 3415, 3489); }
    static boolean mausoleumDrezel(NPC n) { return n != null && n.getId() == DREZEL && Native950QuestReach.inside(n, 0, 3434, 9884, 3444, 9900); }
    static boolean roald(NPC n) { return n != null && n.getId() == KING_ROALD && Native950QuestReach.inside(n, 0, 3212, 3466, 3230, 3482); }
    static boolean templeMonk(NPC n) {
        if (n == null) return false;
        for (int id : MONKS) if (n.getId() == id) return Native950QuestReach.inside(n, n.getPlane(), 3398, 3476, 3424, 3495) && n.getPlane() <= 1;
        return false;
    }

    @Override public int[] npcIds() { return new int[]{KING_ROALD, DREZEL, CERBERUS, CERBERUS_GUARD, LYCURGUS, MONK, OTHER_MONK, FAKE_DREZEL}; }
    @Override public int[] objectIds() {
        int[] ids = new int[5 + STAIRS.length + MONUMENTS.length];
        ids[0] = LARGE_DOOR_SOUTH; ids[1] = LARGE_DOOR_NORTH; ids[2] = CELL_DOOR; ids[3] = COFFIN; ids[4] = WELL;
        for (int i = 0; i < STAIRS.length; i++) ids[5 + i] = STAIRS[i][0];
        for (int i = 0; i < MONUMENTS.length; i++) ids[5 + STAIRS.length + i] = MONUMENTS[i].object;
        return ids;
    }
    @Override public int[] itemIds() { return new int[]{GOLDEN_KEY, IRON_KEY, MURKY_WATER, BLESSED_WATER, WOLFBANE}; }

    // =============================================================================================== NPCs
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (option != 1 || p == null || !valid(p)) return false;
        int s = stage(p);
        if (roald(n)) return s < COMPLETE;
        if (cellDrezel(n)) return s >= CELL_OPEN && s < ESSENCE;
        if (mausoleumDrezel(n)) return s >= COFFIN_SEALED;
        return false;
    }
    @Override public String topic(Player p, NPC n) {
        if (roald(n)) return stage(p) == 0 ? "Greet the king." : "Talk about Priest in Peril.";
        return null;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (option != 1 || !handlesNpc(p, n, option)) return;
        if (roald(n)) talk.roald(p, n);
        else if (cellDrezel(n)) talk.cellDrezel(p, n);
        else if (mausoleumDrezel(n)) talk.mausoleumDrezel(p, n);
    }
    @Override public String examineNpc(Player p, NPC n) {
        if (n == null) return null;
        if (guardian(n)) return "Looks like a big ugly dog.";
        if (n.getId() == CERBERUS_GUARD) return "This seems to be guarding the nearby gate.";
        if (n.getId() == LYCURGUS) return "Looks like they've replaced the guard dog.";
        if (templeMonk(n)) return "A Zamorakian human cleric.";
        if (cellDrezel(n) || mausoleumDrezel(n)) return "A holy man.";
        return null;
    }

    @Override public void onNpcDeath(Player killer, NPC n) {
        if (guardian(n)) {
            if (Native950QuestKills.creditOnce(this, killer, n, CERBERUS) && at(killer, KILL_DOG)) set(killer, DOG_KILLED, questFlags(killer));
            return;
        }
        if (!templeMonk(n) || !Native950QuestKills.creditOnce(this, killer, n, MONKS)) return;
        WorldTile tile = new WorldTile(n.getX(), n.getY(), n.getPlane());
        dropLoot(killer, tile, monkLoot(java.util.concurrent.ThreadLocalRandom.current().nextInt(MONK_MAIN_ROLL)));
        // "Head back downstairs and kill one of the monks of Zamorak to get a golden key". The wiki's drop note: "Only
        // during Priest in Peril when the player doesn't have one in their inventory already"; its trivia: after the
        // swap for the iron key "another golden key is dropped". So: at the one stage the key is used, whenever the
        // backpack holds none (an iron key, or a golden key left in the bank, does not stop it).
        if (at(killer, RETURN) && !holds(killer, GOLDEN_KEY) && Native950QuestGroundItems.lying(killer, GOLDEN_KEY, tile) == null)
            Native950QuestGroundItems.spawnPrivate(killer, GOLDEN_KEY, 1, tile);
    }
    /** One kill's ordinary loot for a main-table roll {@code roll} in [0, 22): Bones, plus a robe piece on 0 (top) or 1 (bottom). */
    static int[] monkLoot(int roll) {
        if (roll == 0) return new int[]{BONES, ZAMORAK_ROBE_TOP};
        if (roll == 1) return new int[]{BONES, ZAMORAK_ROBE_BOTTOM};
        return new int[]{BONES};
    }
    /** Ordinary loot as {@code Native950Loot} places it: the killer's for 60 s, then public when tradeable. */
    static void dropLoot(Player killer, WorldTile tile, int[] ids) {
        for (int id : ids) {
            if (Native950NpcDrops.metadata(id) == null) continue;   // the drop system's own item check (cache + id validity)
            Item item = new Item(id, 1);
            com.rs.game.item.floor.FloorItem floor = com.rs.game.World.addGroundItem(item, new WorldTile(tile), killer, true,
                    Native950Loot.PRIVATE_SECONDS, 2, Native950Loot.PUBLIC_SECONDS, false);
            if (floor != null) floor.setPublicTransferAllowed(com.rs.game.player.content.ItemConstants.isTradeable(item));
        }
    }

    // =============================================================================================== objects
    static Monument monument(WorldObject o) {
        if (o == null || o.getPlane() != 0) return null;
        for (Monument m : MONUMENTS) if (o.getId() == m.object && o.getX() == m.x && o.getY() == m.y) return m;
        return null;
    }
    static boolean largeDoor(WorldObject o) { return o != null && o.getPlane() == 0 && o.getX() == 3404 && (o.getId() == LARGE_DOOR_SOUTH && o.getY() == 3485 || o.getId() == LARGE_DOOR_NORTH && o.getY() == 3486); }
    static boolean cellDoor(WorldObject o) { return o != null && o.getId() == CELL_DOOR && CELL_OUT.matches(o); }
    static boolean coffin(WorldObject o) { return o != null && o.getId() == COFFIN && COFFIN_TILE.matches(o); }
    static boolean well(WorldObject o) { return o != null && o.getId() == WELL && WELL_TILE.matches(o); }
    static int[] stairs(WorldObject o) {
        if (o == null) return null;
        for (int[] r : STAIRS) if (o.getId() == r[0] && o.getX() == r[1] && o.getY() == r[2] && o.getPlane() == r[3]) return r;
        return null;
    }
    static WorldTile doorOut(WorldObject o) { return o.getId() == LARGE_DOOR_SOUTH ? DOOR_SOUTH_OUT : DOOR_NORTH_OUT; }
    static WorldTile doorIn(WorldObject o) { return o.getId() == LARGE_DOOR_SOUTH ? DOOR_SOUTH_IN : DOOR_NORTH_IN; }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (option == 1 && (largeDoor(o) || cellDoor(o) || coffin(o) || well(o) || stairs(o) != null)) return true;
        return (option == 1 || option == 2) && monument(o) != null;
    }
    @Override public WorldTile approach(Player p, WorldObject o, int option) {
        if (largeDoor(o)) return Native950QuestDoors.approach(p, doorOut(o), doorIn(o));
        if (cellDoor(o)) return Native950QuestDoors.approach(p, CELL_OUT, CELL_IN);
        int[] st = stairs(o);
        return st != null && st[4] >= 0 ? new WorldTile(st[4], st[5], st[3]) : null;
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        if (largeDoor(o)) talk.largeDoor(p, o);
        else if (cellDoor(o)) talk.cellDoor(p, o);
        else if (coffin(o)) coffinInteract(p, o);
        else if (well(o)) talk.searchWell(p, o);
        else if (stairs(o) != null) climb(p, o, stairs(o));
        else { Monument m = monument(o); if (m != null) { if (option == 1) talk.study(p, o, m); else takeFrom(p, o, m); } }
    }
    @Override public String examineObject(Player p, WorldObject o) {
        if (monument(o) != null) return "A monument to a fallen priest.";
        if (well(o)) return "An ornately carved well that draws water from the river Salve.";
        if (coffin(o)) return "A coffin with a Saradomin star as decoration.";
        return null;
    }
    /**
     * Only the items this quest answers: the well, the coffin and the monuments are shared Paterdomus scenery (In Aid of
     * the Myreque, River of Blood and Azzanadra's Quest use the well with their own items), so anything else falls
     * through to the next owner. The bucket and essence lines on the well are claimed only at the stages that have them.
     */
    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (cellDoor(o)) return itemId == IRON_KEY || itemId == GOLDEN_KEY;
        if (coffin(o)) return itemId == BLESSED_WATER || itemId == MURKY_WATER || itemId == BUCKET_OF_WATER;
        if (well(o)) {
            int s = p != null && valid(p) ? stage(p) : -1;
            return itemId == BUCKET && (s == RETURN || s == CELL_OPEN) || (itemId == RUNE_ESSENCE || itemId == PURE_ESSENCE) && s >= STARTED && s < COMPLETE;
        }
        Monument m = monument(o);
        return m != null && (itemId == m.held || itemId == m.swap);
    }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (!Native950QuestReach.ready(p)) return;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return;
        if (cellDoor(o)) itemOnCellDoor(p, o, itemId);
        else if (coffin(o)) itemOnCoffin(p, o, slot, itemId);
        else if (well(o)) itemOnWell(p, o, slot, itemId);
        else { Monument m = monument(o); if (m != null) itemOnMonument(p, o, m, slot, itemId); }
    }

    /** The staircase workaround: from beside the piece (or its stand tile) to the fixed arrival; no animation, as the generic staircases. */
    static void climb(Player p, WorldObject o, int[] st) {
        if (!Native950QuestReach.ready(p) || !Native950QuestReach.current(o) || p.getPlane() != o.getPlane()) return;
        boolean near = st[4] >= 0 ? p.getX() == st[4] && p.getY() == st[5] : Native950QuestReach.beside(p, o);
        if (!near) { p.sendMessage("You cannot reach that object."); return; }
        p.useStairs(-1, new WorldTile(st[6], st[7], st[8]), 0, 1);
    }

    static boolean atLargeDoor(Player p) {
        return Native950QuestReach.ready(p) && (p.matches(DOOR_SOUTH_OUT) || p.matches(DOOR_SOUTH_IN) || p.matches(DOOR_NORTH_OUT) || p.matches(DOOR_NORTH_IN));
    }
    static boolean atCellDoor(Player p) { return Native950QuestReach.ready(p) && (p.matches(CELL_OUT) || p.matches(CELL_IN)); }
    /**
     * Outside the cell by its door: the door's own tile, or a tile beside it that the router's object route accepts for an
     * item used on the door (no approach hook for item-on-object: the key can be used from 3412,3483, for example).
     */
    static boolean outsideCellDoor(Player p) {
        return Native950QuestReach.ready(p) && p.getPlane() == 2 && p.getX() >= CELL_OUT.getX() - 1 && p.getX() <= CELL_OUT.getX() && Math.abs(p.getY() - CELL_OUT.getY()) <= 1;
    }
    static boolean holds(Player p, int id) { return p.getInventory().containsItem(id, 1); }

    /** The iron key opens the cell (Interact with the key carried, or the key used on the door): "You unlock the cell door." */
    void unlockCell(Player p, WorldObject door) {
        if (!at(p, RETURN) || !holds(p, IRON_KEY) || !outsideCellDoor(p) || !Native950QuestReach.current(door)) return;
        set(p, CELL_OPEN, questFlags(p));
        p.sendMessage("You unlock the cell door.");
        talk.unlocked(p, door);
    }
    void itemOnCellDoor(Player p, WorldObject o, int itemId) {
        if (itemId == IRON_KEY && at(p, RETURN)) { unlockCell(p, o); return; }
        if (itemId == GOLDEN_KEY) { p.sendMessage("The key is a similar size to the lock, but does not fit."); return; }
        p.sendMessage("Nothing interesting happens.");
    }

    /** Interact: with the right bucket in the backpack it is used on the coffin (the October 2022 behaviour). */
    void coffinInteract(Player p, WorldObject o) {
        int slot = Native950QuestExchange.findOrdinary(p, BLESSED_WATER);
        if (slot >= 0 && at(p, CELL_OPEN)) { pour(p, o, slot); return; }
        if (holds(p, MURKY_WATER)) { talk.line(p, o, "This water doesn't look particularly holy to me... I think I'd better check with the priest first."); return; }
        if (holds(p, BUCKET_OF_WATER)) { talk.line(p, o, "I don't think pouring normal water on the coffin is going to help..."); return; }
        talk.line(p, o, "It sounds like there's something alive inside it. I don't think it would be a very good idea to open it...");
    }
    void itemOnCoffin(Player p, WorldObject o, int slot, int itemId) {
        if (itemId == BLESSED_WATER && at(p, CELL_OPEN)) { pour(p, o, slot); return; }
        if (itemId == MURKY_WATER) { talk.line(p, o, "This water doesn't look particularly holy to me... I think I'd better check with the priest first."); return; }
        if (itemId == BUCKET_OF_WATER) { talk.line(p, o, "I don't think pouring normal water on the coffin is going to help..."); return; }
        p.sendMessage("Nothing interesting happens.");
    }
    /** "You pour the blessed water over the coffin...": blessed water -> bucket, stage 5 -> 6 in one exchange. */
    void pour(Player p, WorldObject o, int slot) {
        int next = questFlags(p);
        if (!legalRow(COFFIN_SEALED, next)) return;
        if (Native950QuestExchange.exchangeSlot(p, slot, BLESSED_WATER, new Item[]{new Item(BUCKET, 1)}, () -> word(p),
                () -> at(p, CELL_OPEN) && Native950QuestReach.beside(p, o), () -> set(p, COFFIN_SEALED, next)))
            p.sendMessage("You pour the blessed water over the coffin...");
        else p.sendMessage("Nothing interesting happens.");
    }

    void itemOnWell(Player p, WorldObject o, int slot, int itemId) {
        if (itemId == BUCKET) {
            int s = stage(p);
            if (!valid(p) || s != RETURN && s != CELL_OPEN) { p.sendMessage("Nothing interesting happens."); return; }
            if (Native950QuestExchange.exchangeSlot(p, slot, BUCKET, new Item[]{new Item(MURKY_WATER, 1)}, () -> word(p),
                    () -> valid(p) && stage(p) == s && Native950QuestReach.beside(p, o), () -> { }))
                p.sendMessage("You fill the bucket from the well.");
            return;
        }
        // Transcript "Cleansing the river / Use rune essence on well": the essence goes to Drezel, before and during his request.
        if ((itemId == RUNE_ESSENCE || itemId == PURE_ESSENCE) && valid(p) && stage(p) >= STARTED && stage(p) < COMPLETE) { talk.line(p, o, "I should talk to Drezel first."); return; }
        p.sendMessage("Nothing interesting happens.");
    }

    /** Swaps one item on a monument: the golden key for the iron key, or an ordinary tool for its golden replica. */
    void itemOnMonument(Player p, WorldObject o, Monument m, int slot, int itemId) {
        if (!valid(p)) { p.sendMessage("Nothing interesting happens."); return; }
        int s = stage(p), f = questFlags(p);
        if (m.held == IRON_KEY) {
            if (itemId == GOLDEN_KEY) {
                if (Native950QuestExchange.owns(p, IRON_KEY)) { p.sendMessage("You have already swapped the golden key for the iron key."); return; }
                if (s != RETURN) { p.sendMessage("Nothing interesting happens."); return; }
                // "If the key is lost it can be re-obtained by ... using the golden key on the monument even though there is already a golden key inside."
                swap(p, o, slot, GOLDEN_KEY, IRON_KEY, RETURN, f | KEY_SWAPPED, "You swap the Golden key for the Iron key.");
                return;
            }
            if (itemId == IRON_KEY) { talk.line(p, o, "I think this key is more useful to me right now than the Golden Key is."); return; }
            p.sendMessage("Nothing interesting happens.");
            return;
        }
        if (itemId == m.held) { talk.line(p, o, "You know... I think I'd rather keep the valuable solid gold " + m.noun + "."); return; }
        if (itemId != m.swap || s < STARTED || s >= ESSENCE) { p.sendMessage("Nothing interesting happens."); return; }
        if ((f & m.bit) != 0) { p.sendMessage("You have already taken the golden " + m.noun + "."); return; }
        swap(p, o, slot, m.swap, m.held, s, f | m.bit, "You swap your " + m.noun + " for the golden " + m.noun + ".");
    }
    private void swap(Player p, WorldObject o, int slot, int from, int to, int s, int nextFlags, String message) {
        if (!legalRow(s, nextFlags)) return;
        if (Native950QuestExchange.exchangeSlot(p, slot, from, new Item[]{new Item(to, 1)}, () -> word(p),
                () -> at(p, s) && Native950QuestReach.beside(p, o), () -> set(p, s, nextFlags)))
            p.sendMessage(message);
    }

    /** "A holy power prevents you from stealing from the monumnet!" and 10% of the current life points (never lethal). */
    void takeFrom(Player p, WorldObject o, Monument m) {
        if (!Native950QuestReach.beside(p, o)) return;
        if (valid(p) && stage(p) >= COMPLETE) { p.sendMessage("It would be wrong to dishonour this monument."); return; }
        p.sendMessage("You try and take the " + currentName(p, m) + " from the monumnet...");
        p.sendMessage("A holy power prevents you from stealing from the monumnet!");
        int damage = p.getHitpoints() / 10;
        if (damage > 0 && damage < p.getHitpoints()) p.applyHit(new Hit(p, damage, Hit.HitLook.REGULAR_DAMAGE));
    }
    /** What this player's monument holds now: its original item, or what they swapped into it. */
    int currentItem(Player p, Monument m) { return valid(p) && (questFlags(p) & m.bit) != 0 ? m.swap : m.held; }
    String currentName(Player p, Monument m) { return currentItem(p, m) == m.held ? m.heldName : m.swapName; }

    // =============================================================================================== essence
    static int carried(Player p, int id) {
        int n = 0;
        for (Item i : p.getInventory().items.getItems()) if (i != null && i.getId() == id) n += i.getAmount();
        return n;
    }
    /** Rune essence counts one, pure essence two ("50 rune essence or 25 pure essence"); only ordinary un-noted units. */
    static int units(Player p) {
        int rune = Native950QuestExchange.ordinaryHeld(p, RUNE_ESSENCE, 1) ? carried(p, RUNE_ESSENCE) : 0;
        int pure = Native950QuestExchange.ordinaryHeld(p, PURE_ESSENCE, 1) ? carried(p, PURE_ESSENCE) : 0;
        return rune + 2 * pure;
    }
    /** The essence that covers {@code needed} units: rune essence first, then pure essence (a pure essence may round one over). */
    static Item[] essenceFor(Player p, int needed) {
        int rune = Native950QuestExchange.ordinaryHeld(p, RUNE_ESSENCE, 1) ? Math.min(carried(p, RUNE_ESSENCE), needed) : 0;
        int pure = Math.min(Native950QuestExchange.ordinaryHeld(p, PURE_ESSENCE, 1) ? carried(p, PURE_ESSENCE) : 0, (needed - rune + 1) / 2);
        List<Item> out = new java.util.ArrayList<>();
        if (rune > 0) out.add(new Item(RUNE_ESSENCE, rune));
        if (pure > 0) out.add(new Item(PURE_ESSENCE, pure));
        return out.toArray(new Item[0]);
    }
    static int value(Item[] essence) { int n = 0; for (Item i : essence) n += i.getId() == PURE_ESSENCE ? 2 * i.getAmount() : i.getAmount(); return n; }

    // =============================================================================================== guide
    @Override public void onLogin(Player p) {
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }
    @Override public void onLogout(Player p) { Native950QuestGuide.clearIfOwned(p, KEY); }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p), f = questFlags(p);
        switch (s) {
            case STARTED:
                return Native950QuestGuide.Target.object(DOOR_SOUTH_OUT, LARGE_DOOR_SOUTH,
                        "Investigate Paterdomus temple east of Varrock.");
            case KILL_DOG:
                return Native950QuestGuide.Target.npc(GUARDIAN_TILE, "Kill the temple guardian in the mausoleum.", CERBERUS, CERBERUS_GUARD);
            case DOG_KILLED:
                return Native950QuestGuide.Target.npc(ROALD_TILE, "Report to King Roald.", KING_ROALD);
            case RETURN:
                if (Native950QuestExchange.owns(p, IRON_KEY))
                    return Native950QuestGuide.Target.object(CELL_OUT, CELL_DOOR, "Use the iron key on Drezel's cell door.");
                if ((f & CELL_TALKED) != 0)
                    return Native950QuestGuide.Target.tile(WELL_TILE, "Find Drezel's cell key in the temple monuments.");
                return Native950QuestGuide.Target.object(DOOR_SOUTH_OUT, LARGE_DOOR_SOUTH, "Return to Paterdomus temple.");
            case CELL_OPEN:
                return Native950QuestGuide.Target.object(WELL_TILE, WELL, "Bless water at the well and seal the vampyre's coffin.");
            case COFFIN_SEALED:
                return Native950QuestGuide.Target.npc(DREZEL_MAUSOLEUM_TILE, "Meet Drezel by the monuments under the temple.", DREZEL);
            default:
                if (s >= ESSENCE && s < COMPLETE)
                    return Native950QuestGuide.Target.npc(DREZEL_MAUSOLEUM_TILE,
                            "Bring rune essence to Drezel (" + (ESSENCE_NEEDED - (s - ESSENCE)) + " left).", DREZEL);
                if (s >= COMPLETE && Native950QuestRewards.owed(p, this))
                    return Native950QuestGuide.Target.npc(DREZEL_MAUSOLEUM_TILE, "Collect your reward from Drezel.", DREZEL);
                return null;
        }
    }

    // =============================================================================================== tooling
    @Override public WorldTile devTile() { return new WorldTile(3221, 3472, 0); }
}
