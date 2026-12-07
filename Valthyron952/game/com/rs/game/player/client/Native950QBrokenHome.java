package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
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
 * Broken Home (catalogue key 205, definition 369, varbit 25561: started 5, completed 50).
 * RS3 wiki Quick guide + article, read 31 Oct 2026. Free to play, 1 quest point. Safe deaths.
 *
 * <p><b>Stages</b> (varbit 25561, 8 bits):
 * <pre>
 *   5 STARTED    accepted with Maria; enter mansion empty-handed
 *   8 RAVEN      raven key + clock hands
 *  10 CLOCK      grandfather clock + book sort (eye gems)
 *  12 STATUES    statue push puzzle
 *  15 SPIDER     spider key from research notes
 *  18 STATUE_K   statue key from faceless servant
 *  20 SCYTHE     scythe key from statue hall
 *  22 SHRINE     skull + piano keys from shrine
 *  25 SKULL      scribblings + piano + scorched skeleton
 *  28 KNIVES     cleaver key + knives corridor
 *  30 ALKALI     alkaline concoction opens door
 *  32 DOLL       doll / snake / tusks keys
 *  35 HAIR       mother's hairbrush + thief
 *  38 NOOSE      emaciated spirit -> noose key
 *  40 BASEMENT   cupboard -> hidden basement
 *  42 ANCIENT    ancient door / asylum dagger key
 *  45 CURSE      break-curse scroll assembled
 *  48 BANISHED   scroll used on Senecianus; spoke to Lenian
 *  50 COMPLETE   rewarded by Maria
 * </pre>
 *
 * <p><b>Instance.</b> Enter opens a private one-room mansion ({@link Native950QBrokenHomeInstance})
 * driven by the wiki door graph ({@link Native950QBrokenHomeRooms}). Each Open swaps doors/fixtures
 * for the next room. Ormod smoke: Peek then Open. Safe rooms checkpoint. Temporal chests and
 * weekly/challenge replays are post-quest Maria dialogues.
 */
final class Native950QBrokenHome extends Native950QuestBase {
    static final int KEY = 205, DEFINITION = 369, QUEST_VARBIT = 25561, BASE_VARP = 4854;

    static final int STARTED = 5, RAVEN = 8, CLOCK = 10, STATUES = 12, SPIDER = 15, STATUE_K = 18,
            SCYTHE = 20, SHRINE = 22, SKULL = 25, KNIVES = 28, ALKALI = 30, DOLL = 32, HAIR = 35,
            NOOSE = 38, BASEMENT = 40, ANCIENT = 42, CURSE = 45, BANISHED = 48, COMPLETE = 50;
    static final int[] STAGES = {STARTED, RAVEN, CLOCK, STATUES, SPIDER, STATUE_K, SCYTHE, SHRINE, SKULL,
            KNIVES, ALKALI, DOLL, HAIR, NOOSE, BASEMENT, ANCIENT, CURSE, BANISHED, COMPLETE};

    // flags (quest bits; DELIVERED is framework bit 30)
    static final int PATH_SHIFT = 0, PATH_MASK = 15; // 0..15 section path
    static final int BOOK_SHIFT = 4, BOOK_MASK = 7 << BOOK_SHIFT; // 0..5 book swaps
    static final int STATUE_SHIFT = 7, STATUE_MASK = 15 << STATUE_SHIFT; // 0..8 pushes
    static final int FRAG1 = 1 << 11, FRAG2 = 1 << 12, FRAG3 = 1 << 13;
    static final int MEAT1 = 1 << 14, PIPETTE = 1 << 15, BILE = 1 << 16, ASHES = 1 << 17, BREW = 1 << 18;
    static final int CHALLENGE_NODEATH = 1 << 19, CHALLENGE_MEAT = 1 << 20, CHALLENGE_TIME = 1 << 21;
    static final int WEEKLY_CLAIMED = 1 << 22, CHESTS_HINT = 1 << 23;

    // NPCs
    static final int MARIA = 20205, ORMOD = 20209, SENEC = 20221, LENIAN = 20214, SPIRIT = 20213;

    // objects (Silvarea exterior: Enter door 93766 @3363,3470; bank deposit 90261 @3361,3479)
    static final int ENTER = 93766, DEPOSIT = 90261, DOOR = 93922, DOOR_PLAIN = 93807, DOOR_SIMPLE = 93925;
    static final int STAIRS_D = 93943, STAIRS_A = 93833, STAIRS_A0 = 93830, STAIRS_A2 = 93831;
    static final int STAIRS_D1 = 93939, STAIRS_D2 = 93940, STAIRS_USE = 93937, STAIRS_D3 = 93938;
    static final int LADDER = 93716;
    static final int CLOCK_OBJ = 93584, BOOKS = 93587, STATUE = 93593, NOTES = 93675;
    static final int DEAD_SERVANT = 93676, CURTAIN = 93678, FACELESS = 93682, SHRINE_OBJ = 93687;
    static final int PIANO = 93608, SCRIBBLINGS = 93693, SKELETON = 93696, BUTLER = 93698;
    static final int DRAWERS = 93610, PIG = 93612, FURNACE = 93613, CAULDRON = 93615;
    static final int FROZEN = 93723, THIEF = 93697, SHRINE_SON = 93703, CUPBOARD = 93719;
    static final int ANCIENT_DOOR = 93935, RANTINGS = 93706, GEAR = 93720, ROPE = 93721;
    static final int CHEST_MEAT = 93730, TEMPORAL = 93741, PEEPHOLE = 93707, TRAP = 93624;
    static final int PRESSURE = 93640;

    // items
    static final int KEY_RAVEN = 32480, KEY_SPIDER = 32481, KEY_SCYTHE = 32482, KEY_SKULL = 32483;
    static final int KEY_NOOSE = 32484, KEY_DOLL = 32485, KEY_STATUE = 32486, KEY_TUSKS = 32487;
    static final int KEY_DAGGER = 32488, KEY_CLEAVER = 32489, KEY_CHAINS = 32490, KEY_PIANO = 32491;
    static final int KEY_SNAKE = 32479;
    static final int CLOCK_HANDS = 32497, EYE = 32498, MEAT = 32496;
    static final int PIPETTE_EMPTY = 32492, PIPETTE_BILE = 32493, HUMAN_ASHES = 32494, ALKALINE = 32495;
    static final int FRAG_A = 32506, FRAG_B = 32507, FRAG_C = 32508, HAIRBRUSH = 32509;
    static final int NABOR = 32510, SCROLL = 32511, RING_DOC = 32524, RING_SURGEON = 32525;
    static final int LAMP_SMALL = 38961, LAMP_T1 = 32514, ROWENA = 32512;
    static final int[] TEMPORAL_LAMPS = {32514, 32515, 32516, 32517, 32518, 32519, 32520, 32521, 32522};

    // Exterior (Silvarea). Playable mansion is a private room-graph instance.
    static final WorldTile MARIA_TILE = t(3360, 3481, 0);
    static final WorldTile DEPOSIT_TILE = t(3361, 3479, 0), ENTER_TILE = t(3363, 3470, 0);
    /** Walkable tile by Maria / the mansion path — Enter object tile itself is solid for ::nextstep. */
    static final WorldTile ENTER_APPROACH = t(3362, 3480, 0);
    /** Exterior fallback when the helper has no interior tile (never the solid Enter object). */
    static final WorldTile HOUSE_LAND = ENTER_APPROACH;

    static final String ATTR_CP = "bh-cp", ATTR_ROOM_CP = "bh-room-cp", ATTR_HP_SAVE = "bh-hp", ATTR_SMOKE = "bh-smoke";
    static final String ATTR_CHASE = "bh-chase", ATTR_REPLAY = "bh-replay", ATTR_START_MS = "bh-start";
    static final String ATTR_DEATHS = "bh-deaths", ATTR_MEATS_USED = "bh-meats";
    /** Ancient-door statue moves completed (need 3) and whether the middle plate is held. */
    static final String ATTR_ANCIENT_STATUES = "bh-ancient-statues", ATTR_ANCIENT_OPEN = "bh-ancient-open";

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(
            new Item(LAMP_SMALL, 1), new Item(RING_DOC, 1));

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<Native950QuestSpawns.Spawn>();
        rows.add(Native950QuestSpawns.at(MARIA, MARIA_TILE.getX(), MARIA_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v)));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    final Native950QBrokenHomeTalk talk = new Native950QBrokenHomeTalk(this);
    final Native950QBrokenHomeHouse house = new Native950QBrokenHomeHouse(this);

    Native950QBrokenHome() { super(KEY, DEFINITION, "Broken Home"); }

    static Native950QBrokenHome module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QBrokenHome ? (Native950QBrokenHome) m : null;
    }
    static WorldTile t(int x, int y, int z) { return new WorldTile(x, y, z); }
    static boolean isStage(int s) { for (int v : STAGES) if (v == s) return true; return false; }

    boolean flag(Player p, int mask) { return valid(p) && (questFlags(p) & mask) == mask; }
    static int path(int f) { return f & PATH_MASK; }
    static int withPath(int f, int n) { return (f & ~PATH_MASK) | (n & 15); }
    static int books(int f) { return (f & BOOK_MASK) >>> BOOK_SHIFT; }
    static int withBooks(int f, int n) { return (f & ~BOOK_MASK) | ((n & 7) << BOOK_SHIFT); }
    static int statues(int f) { return (f & STATUE_MASK) >>> STATUE_SHIFT; }
    static int withStatues(int f, int n) { return (f & ~STATUE_MASK) | ((n & 15) << STATUE_SHIFT); }

    boolean advance(Player p, int from, int to) { return advance(p, from, to, 0); }
    boolean advance(Player p, int from, int to, int add) {
        if (!at(p, from)) return false;
        int next = withPath(questFlags(p) | add, 0);
        if (!legalRow(to, next)) return false;
        set(p, to, next);
        return true;
    }
    boolean setFlags(Player p, int next) {
        if (!valid(p) || !legalRow(stage(p), next)) return false;
        set(p, stage(p), next);
        return true;
    }
    void addFlag(Player p, int bit) {
        if (!valid(p) || (questFlags(p) & bit) != 0) return;
        setFlags(p, questFlags(p) | bit);
    }
    void give(Player p, int id, String msg) {
        if (!Native950QuestExchange.owns(p, id)) {
            if (!p.getInventory().hasFreeSlots()) { p.sendMessage("You need inventory space."); return; }
            p.getInventory().addItem(new Item(id, 1));
        }
        p.sendMessage(msg);
    }
    /** Silent progress snapshot (stage + HP). Does not print the safe-room line. */
    void checkpoint(Player p) {
        p.getTemporaryAttributtes().put(ATTR_CP, stage(p));
        p.getTemporaryAttributtes().put(ATTR_HP_SAVE, p.getHitpoints());
    }

    /** Safe-room save: stores the room-graph id separately from {@link #ATTR_CP} (quest stage). */
    void saveSafeRoom(Player p, int roomId) {
        checkpoint(p);
        p.getTemporaryAttributtes().put(ATTR_ROOM_CP, roomId);
        p.sendMessage("This room feels safe. Your progress is saved.");
    }

    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0) return flags == 0;
        if (!isStage(stage)) return false;
        if (path(flags) > 15 || books(flags) > 5 || statues(flags) > 10) return false;
        int allow = PATH_MASK | BOOK_MASK | STATUE_MASK | FRAG1 | FRAG2 | FRAG3 | MEAT1 | PIPETTE | BILE | ASHES
                | BREW | CHALLENGE_NODEATH | CHALLENGE_MEAT | CHALLENGE_TIME | WEEKLY_CLAIMED | CHESTS_HINT;
        return (flags & ~allow) == 0;
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        switch (stage) {
            case STARTED: return Collections.singletonList("Deposit your gear and enter the mansion.");
            case RAVEN: return Collections.singletonList("Repair the grandfather clock with the clock hands.");
            case CLOCK: return Collections.singletonList("Sort the pile of books, then solve the statue puzzle.");
            case STATUES: return Collections.singletonList("Find the spider key upstairs in Ingram's notes.");
            case SPIDER: return Collections.singletonList("Find the statue key from the faceless servant.");
            case STATUE_K: return Collections.singletonList("Investigate the statues and take the scythe key.");
            case SCYTHE: return Collections.singletonList("Investigate the Saradomin shrine for the skull and piano keys.");
            case SHRINE: return Collections.singletonList("Search scribblings, play the piano, search the scorched skeleton.");
            case SKULL: return Collections.singletonList("Search the butler for the cleaver key and cross the knives.");
            case KNIVES: return Collections.singletonList("Brew the alkaline concoction and open the sealed door.");
            case ALKALI: return Collections.singletonList("Collect the doll, snake, and tusks keys.");
            case DOLL: return Collections.singletonList("Take mother's hairbrush and search the thief.");
            case HAIR: return Collections.singletonList("Speak to the emaciated spirit for the noose key.");
            case NOOSE: return Collections.singletonList("Reach the cupboard and enter the hidden basement.");
            case BASEMENT: return Collections.singletonList("Solve the ancient door and find the dagger key.");
            case ANCIENT: return Collections.singletonList("Return upstairs; assemble the Break Curse scroll.");
            case CURSE: return Collections.singletonList("Use the Break Curse scroll on Senecianus, then speak to Lenian.");
            case BANISHED: return Collections.singletonList("Exit the mansion and claim your reward from Maria.");
            default: return Collections.emptyList();
        }
    }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your reward from Maria."; }
    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(MARIA_TILE); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Broken Home state var changed");
        if (q.members || q.points != 1 || !q.skills.isEmpty() || !q.prerequisites.isEmpty())
            throw new IllegalStateException("Broken Home requirements changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 7)
            throw new IllegalStateException("Varbit 25561 layout changed");
        if (!q.text(7814).contains("Maria")) throw new IllegalStateException("Start text changed");
        npc(MARIA, "Maria", "Talk to"); npc(ORMOD, "Ormod", "Talk to"); npc(LENIAN, "Lenian", "Talk to");
        pinItem(KEY_RAVEN, "Raven key"); pinItem(CLOCK_HANDS, "Clock hands"); pinItem(SCROLL, "Break Curse scroll");
        pinItem(RING_DOC, "Asylum doctor's ring"); pinItem(MEAT, "Mystery meat");
        pinObject(ENTER, "Door", "Enter"); pinObject(DEPOSIT, "Bank deposit box", "Deposit");
        pinObject(CLOCK_OBJ, "Grandfather clock", "Check");
        pinObject(BOOKS, "Pile of books", "Sort"); pinObject(DOOR, "Door", "Open");
    }
    private static void npc(int id, String name, String opt) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("NPC " + id + " name: " + d.getName());
        boolean found = false;
        if (d.menuOptions != null) for (String o : d.menuOptions) if (opt.equals(o)) found = true;
        if (!found) throw new IllegalStateException("NPC " + id + " missing " + opt);
    }
    private static void pinItem(int id, String name) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("Item " + id + " name: " + d.getName());
    }
    private static void pinObject(int id, String name, String opt) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (!name.equals(d.name)) throw new IllegalStateException("Object " + id + " name: " + d.name);
        boolean found = false;
        if (d.options != null) for (String o : d.options) if (opt.equals(o)) found = true;
        if (!found) throw new IllegalStateException("Object " + id + " missing " + opt);
    }

    @Override public int[] npcIds() { return new int[]{MARIA, ORMOD, SENEC, LENIAN, SPIRIT}; }
    @Override public int[] objectIds() {
        return new int[]{ENTER, DEPOSIT, DOOR, DOOR_PLAIN, DOOR_SIMPLE, STAIRS_D, STAIRS_A, STAIRS_A0, STAIRS_A2,
                STAIRS_D1, STAIRS_D2, STAIRS_USE, STAIRS_D3, LADDER, CLOCK_OBJ, BOOKS, STATUE,
                93594, 93595, 93597, 93598, 93599, 93601, 93602, 93603, 93605, 93606, 93607,
                NOTES, DEAD_SERVANT,
                CURTAIN, FACELESS, SHRINE_OBJ, PIANO, SCRIBBLINGS, SKELETON, BUTLER, DRAWERS, PIG, FURNACE,
                CAULDRON, FROZEN, THIEF, SHRINE_SON, CUPBOARD, ANCIENT_DOOR, RANTINGS, GEAR, ROPE, CHEST_MEAT,
                TEMPORAL, PEEPHOLE, TRAP, PRESSURE};
    }
    @Override public int[] itemIds() {
        return new int[]{KEY_RAVEN, KEY_SPIDER, KEY_SCYTHE, KEY_SKULL, KEY_NOOSE, KEY_DOLL, KEY_STATUE, KEY_TUSKS,
                KEY_DAGGER, KEY_CLEAVER, KEY_CHAINS, KEY_PIANO, KEY_SNAKE, CLOCK_HANDS, EYE, MEAT, PIPETTE_EMPTY,
                PIPETTE_BILE, HUMAN_ASHES, ALKALINE, FRAG_A, FRAG_B, FRAG_C, HAIRBRUSH, NABOR, SCROLL, RING_DOC,
                RING_SURGEON, LAMP_SMALL, LAMP_T1, 32515, 32516, 32517, 32518, 32519, 32520, 32521, 32522, ROWENA};
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || n == null || option != 1) return false;
        int id = n.getId();
        return id == MARIA || id == ORMOD || id == SENEC || id == LENIAN || id == SPIRIT;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        int id = n.getId();
        if (id == MARIA) talk.maria(p, n);
        else if (id == ORMOD || id == SENEC) talk.ormod(p, n);
        else if (id == LENIAN) talk.lenian(p, n);
        else if (id == SPIRIT) talk.spirit(p, n);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!valid(p) || o == null) return false;
        int id = o.getId(), s = stage(p);
        if (id == DEPOSIT) return true;
        if (id == ENTER) return s >= STARTED && s < COMPLETE;
        if (s < STARTED || s >= COMPLETE) return false;
        Native950QBrokenHomeInstance session = Native950QBrokenHomeInstance.of(p);
        if (session != null && session.isSpawnedDoor(o)) return true;
        if (id == DOOR || id == DOOR_PLAIN || id == DOOR_SIMPLE) return session != null;
        if (id == STAIRS_D || id == STAIRS_A || id == STAIRS_A0 || id == STAIRS_A2 || id == STAIRS_D1
                || id == STAIRS_D2 || id == STAIRS_USE || id == STAIRS_D3 || id == LADDER)
            return session != null;
        if (id == CLOCK_OBJ) return s >= RAVEN && s <= CLOCK;
        if (id == BOOKS) return s == CLOCK || s == RAVEN;
        // Hall-of-armour / eye-gem statues, plus asylum pressure-plate statues (Investigate = Move).
        if (id == STATUE || id == 93594 || id == 93595 || id == 93597 || id == 93598 || id == 93599
                || id == 93601 || id == 93602 || id == 93603 || id == 93605 || id == 93606 || id == 93607)
            return (s >= CLOCK && s <= SCYTHE)
                    || (session != null && s >= BASEMENT && s <= ANCIENT);
        if (id == NOTES) return s >= STATUES && s <= SPIDER;
        if (id == DEAD_SERVANT || id == CURTAIN || id == FACELESS) return s >= SPIDER && s <= STATUE_K;
        if (id == SHRINE_OBJ) return s >= SCYTHE && s <= SHRINE;
        if (id == PIANO || id == SCRIBBLINGS || id == SKELETON) return s >= SHRINE && s <= SKULL;
        if (id == BUTLER) return s >= SKULL && s <= KNIVES;
        if (id == DRAWERS || id == PIG || id == FURNACE || id == CAULDRON) return s >= KNIVES && s <= ALKALI;
        if (id == FROZEN || id == THIEF || id == SHRINE_SON || id == TRAP) return s >= ALKALI && s <= HAIR;
        if (id == CUPBOARD || id == PEEPHOLE) return s >= NOOSE && s <= BASEMENT;
        if (id == ANCIENT_DOOR || id == PRESSURE || id == GEAR || id == ROPE)
            return session != null && s >= BASEMENT && s <= ANCIENT;
        if (id == RANTINGS) return s >= ANCIENT && s <= CURSE;
        if (id == CHEST_MEAT || id == TEMPORAL) return s >= STARTED;
        return false;
    }
    @Override public void useObject(Player p, WorldObject o, int option) { house.useObject(p, o, option); }

    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (!valid(p) || o == null) return false;
        int id = o.getId();
        if (id == CLOCK_OBJ && itemId == CLOCK_HANDS) return stage(p) >= RAVEN;
        if (id == CAULDRON && (itemId == PIPETTE_BILE || itemId == HUMAN_ASHES || itemId == PIPETTE_EMPTY)) return stage(p) >= KNIVES;
        if ((id == DOOR || id == DOOR_PLAIN || id == DOOR_SIMPLE) && itemId == ALKALINE) return stage(p) == ALKALI || stage(p) == KNIVES;
        if (id == PIANO && itemId == KEY_PIANO) return stage(p) >= SHRINE;
        if (itemId == SCROLL && (id == DOOR || id == DOOR_PLAIN || id == DOOR_SIMPLE)) return stage(p) == CURSE;
        return false;
    }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        house.useItemOnObject(p, o, slot, itemId);
    }

    @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) {
        return valid(p) && n != null && itemId == SCROLL && (n.getId() == SENEC || n.getId() == ORMOD) && stage(p) == CURSE;
    }
    @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        if (itemId != SCROLL) return;
        if (!Native950QuestExchange.owns(p, SCROLL)) return;
        p.getInventory().deleteItem(SCROLL, 1);
        if (at(p, CURSE)) advance(p, CURSE, BANISHED);
        p.sendMessage("You break the curse. Speak to the calmed spirit - and to Lenian.");
        talk.ormodAfter(p);
    }

    @Override public boolean handlesPair(Player p, int a, int b) {
        if (!valid(p)) return false;
        // fragments + nabor -> scroll
        boolean frag = a == FRAG_A || a == FRAG_B || a == FRAG_C || b == FRAG_A || b == FRAG_B || b == FRAG_C;
        boolean nabor = a == NABOR || b == NABOR;
        boolean frags = (a == FRAG_A || a == FRAG_B || a == FRAG_C) && (b == FRAG_A || b == FRAG_B || b == FRAG_C);
        return (frag && nabor) || frags;
    }
    @Override public boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        if (!handlesPair(p, idA, idB)) return false;
        if (Native950QuestExchange.owns(p, SCROLL)) { p.sendMessage("You already have the Break Curse scroll."); return false; }
        boolean hasA = Native950QuestExchange.owns(p, FRAG_A);
        boolean hasB = Native950QuestExchange.owns(p, FRAG_B);
        boolean hasC = Native950QuestExchange.owns(p, FRAG_C);
        boolean hasN = Native950QuestExchange.owns(p, NABOR);
        if (hasA && hasB && hasC && hasN) {
            List<Item> take = new ArrayList<Item>();
            take.add(new Item(FRAG_A, 1)); take.add(new Item(FRAG_B, 1)); take.add(new Item(FRAG_C, 1)); take.add(new Item(NABOR, 1));
            boolean ok = Native950QuestExchange.exchange(p, take.toArray(new Item[0]), new Item[]{new Item(SCROLL, 1)},
                    () -> word(p),
                    () -> Native950QuestExchange.owns(p, FRAG_A) && Native950QuestExchange.owns(p, FRAG_B)
                            && Native950QuestExchange.owns(p, FRAG_C) && Native950QuestExchange.owns(p, NABOR),
                    () -> { if (at(p, ANCIENT)) advance(p, ANCIENT, CURSE); });
            if (ok) p.sendMessage("You assemble a Break Curse scroll.");
            return ok;
        }
        p.sendMessage("You still need all three scroll fragments and Nabor's notes.");
        return false;
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (!valid(p)) return false;
        if (id == MEAT && "Eat".equalsIgnoreCase(option)) return true;
        if (id == LAMP_SMALL && "Rub".equalsIgnoreCase(option)) return stage(p) >= COMPLETE;
        if (id >= LAMP_T1 && id <= 32522 && "Rub".equalsIgnoreCase(option)) return stage(p) >= COMPLETE;
        if ((id == NABOR || id == FRAG_A || id == FRAG_B || id == FRAG_C) && "Combine".equalsIgnoreCase(option)) return true;
        return false;
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (id == MEAT) {
            boolean done = Native950QuestExchange.exchangeSlot(p, slot, id, new Item[0], () -> 0,
                    () -> true, () -> {
                        p.heal(p.getMaxHitpoints());
                        Object m = p.getTemporaryAttributtes().get(ATTR_MEATS_USED);
                        p.getTemporaryAttributtes().put(ATTR_MEATS_USED, (m instanceof Integer ? (Integer) m : 0) + 1);
                    });
            if (done) p.sendMessage("The mystery meat restores you fully.");
            return;
        }
        if (id == LAMP_SMALL || (id >= LAMP_T1 && id <= 32522)) {
            rubLamp(p, slot, id);
            return;
        }
        if ("Combine".equalsIgnoreCase(option))
            p.sendMessage("Use the fragments with each other and Nabor's notes.");
    }

    void rubLamp(Player p, int slot, int id) {
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked."); return; }
        double xp;
        if (id == LAMP_SMALL) xp = 1000;
        else {
            int tier = id - LAMP_T1 + 1;
            int[] amounts = {1000, 2000, 4000, 8000, 16000, 32000, 48000, 64000, 96000};
            xp = amounts[Math.min(tier, amounts.length) - 1];
        }
        int[] ok = new int[Skills.SKILL_COUNT];
        int n = 0;
        for (int s = 0; s < Skills.SKILL_COUNT; s++) ok[n++] = s;
        final double amount = xp;
        Native950DndSkillChoice.open(p, slot, id, "Choose a skill for " + (int) amount + " XP",
                Arrays.copyOf(ok, n),
                skill -> {
                    boolean done = Native950QuestExchange.exchangeSlot(p, slot, id, new Item[0], () -> word(p),
                            () -> !p.isXpLocked(),
                            () -> p.getSkills().addNative950RewardXp(skill, amount));
                    if (done) p.sendMessage("The lamp grants you " + (long) amount + " " + Skills.SKILL_NAME[skill] + " XP.");
                });
    }

    @Override public void afterMovement(Player p, int fromX, int fromY, int fromPlane) {
        house.afterMovement(p);
    }
    @Override public void onPlayerDeath(Player p) { house.onDeath(p); }
    @Override public void onLogin(Player p) {
        if (!valid(p)) return;
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }

    @Override public void onLogout(Player p) {
        Native950QuestGuide.clearIfOwned(p, KEY);
        if (Native950QBrokenHomeInstance.inMansion(p))
            Native950QBrokenHomeInstance.leaveToMaria(p);
        else if (valid(p) && stage(p) >= STARTED && stage(p) < COMPLETE && stage(p) > STARTED)
            p.setNextWorldTile(MARIA_TILE);
    }

    private WorldTile here(Player p) {
        Native950QBrokenHomeInstance s = Native950QBrokenHomeInstance.of(p);
        return s != null ? s.guideTile() : null;
    }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p), f = questFlags(p);
        WorldTile at = here(p);
        // Outside the instance: stand on a walkable approach tile (Enter object tile is solid).
        if (at == null && s >= RAVEN && s < BANISHED)
            return Native950QuestGuide.Target.tile(ENTER_APPROACH, "Enter Gulvas Mansion to continue.");
        if (at == null) at = ENTER_APPROACH;
        switch (s) {
            case STARTED:
                return Native950QuestGuide.Target.object(DEPOSIT_TILE, DEPOSIT,
                        "Deposit your gear at the bank deposit box, then Enter the mansion door.");
            case RAVEN:
                return Native950QuestGuide.Target.object(at, CLOCK_OBJ, "Repair the grandfather clock with the clock hands.");
            case CLOCK:
                if (books(f) < 5)
                    return Native950QuestGuide.Target.object(at, BOOKS, "Sort the pile of books.");
                return Native950QuestGuide.Target.object(at, STATUE, "Solve the statue push puzzle.");
            case STATUES:
                return Native950QuestGuide.Target.object(at, NOTES, "Find the spider key in Ingram's notes.");
            case SPIDER:
                return Native950QuestGuide.Target.object(at, FACELESS, "Get the statue key from the faceless servant.");
            case STATUE_K:
                return Native950QuestGuide.Target.object(at, STATUE, "Investigate the statues and take the scythe key.");
            case SCYTHE:
                return Native950QuestGuide.Target.object(at, SHRINE_OBJ, "Investigate the Saradomin shrine.");
            case SHRINE:
                return Native950QuestGuide.Target.object(at, PIANO, "Search scribblings, play the piano, search the skeleton.");
            case SKULL:
                return Native950QuestGuide.Target.object(at, BUTLER, "Search the butler for the cleaver key.");
            case KNIVES:
                if (!flag(p, BREW))
                    return Native950QuestGuide.Target.object(at, CAULDRON, "Brew the alkaline concoction.");
                return Native950QuestGuide.Target.object(at, DOOR, "Use the alkaline concoction on the sealed door.");
            case ALKALI:
                return Native950QuestGuide.Target.tile(at, "Collect the doll, snake, and tusks keys.");
            case DOLL:
                return Native950QuestGuide.Target.object(at, THIEF, "Take mother's hairbrush and search the thief.");
            case HAIR:
                return Native950QuestGuide.Target.npc(at, "Speak to the emaciated spirit for the noose key.", SPIRIT);
            case NOOSE:
                return Native950QuestGuide.Target.object(at, CUPBOARD, "Reach the cupboard and enter the hidden basement.");
            case BASEMENT:
                return Native950QuestGuide.Target.tile(at, "Open doors to the ancient door, then Descend the stairs.");
            case ANCIENT:
                if (!Native950QuestExchange.owns(p, SCROLL))
                    return Native950QuestGuide.Target.object(at, RANTINGS, "Assemble the Break Curse scroll upstairs.");
                return Native950QuestGuide.Target.npc(at, "Use the scroll on Senecianus, then speak to Lenian.", SENEC);
            case CURSE:
                return Native950QuestGuide.Target.npc(at, "Use the Break Curse scroll on Senecianus.", SENEC);
            case BANISHED:
                return Native950QuestGuide.Target.npc(MARIA_TILE, "Exit the mansion and claim your reward from Maria.", MARIA);
            default:
                return null;
        }
    }
}
