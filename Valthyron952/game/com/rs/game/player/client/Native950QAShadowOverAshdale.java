package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * A Shadow over Ashdale (catalogue key 202, definition 367, varbit 22270: started 5, completed 100).
 * RS3 wiki Quick guide + article, read 31 Oct 2026. Free to play, 1 quest point.
 *
 * <p><b>Stages</b> of varbit 22270:
 * <pre>
 *   5 STARTED   accepted; travel with Gudrik
 *  10 ISLAND    arrived Ashdale; find Lucy
 *  20 LUCY      spoke to Lucy; enter storm drain
 *  30 SEWER     sewer cleared / ladder climbed to farm
 *  40 HOUSE     architect house; inspect bust
 *  50 CAVES     down stairs; smuggler's cavern
 *  60 VALVE     water-barrel puzzle solved
 *  70 SCOUTS    barrier scouts defeated
 *  80 LEVERS    crassian warrior levers cleared
 *  90 SHIP      boarded Empress; tentacles / Agoroth
 *  95 VICTORY   Agoroth dead; return via Lucy
 * 100 COMPLETE  rewarded by Gudrik
 * </pre>
 *
 * <p><b>Approximations.</b> Scaled crassian combat uses catalogue profiles. Warrior "facing" check always
 * succeeds on lever pull (wiki: retry if seen). Agoroth water-jet / acid-floor / stern tentacles are not
 * scripted - fight uses cache combat profiles (same stance as {@link Native950DndAgoroth}). Valve ground
 * items are private floor spawns in the puzzle room. Chest loot grants the Shadow Hanging Over Me totals.
 */
final class Native950QAShadowOverAshdale extends Native950QuestBase {
    static final int KEY = 202, DEFINITION = 367, QUEST_VARBIT = 22270, BASE_VARP = 4390;

    static final int STARTED = 5, ISLAND = 10, LUCY = 20, SEWER = 30, HOUSE = 40, CAVES = 50,
            VALVE = 60, SCOUTS = 70, LEVERS = 80, SHIP = 90, VICTORY = 95, COMPLETE = 100;
    static final int[] STAGES = {STARTED, ISLAND, LUCY, SEWER, HOUSE, CAVES, VALVE, SCOUTS, LEVERS, SHIP, VICTORY, COMPLETE};

    // flags
    static final int GOT_OUTER = 1, GOT_INNER = 1 << 1, GOT_PITCH = 1 << 2, PIPE_FIXED = 1 << 3;
    static final int WHEEL_MADE = 1 << 4, SOCKET_FIXED = 1 << 5, PAGE = 1 << 6, JOURNAL = 1 << 7;
    static final int BARREL_SHIFT = 8, BARREL_MASK = 7 << BARREL_SHIFT; // 0..4
    static final int LEVER_SHIFT = 11, LEVER_MASK = 7 << LEVER_SHIFT; // 0..4
    static final int CHEST1 = 1 << 14, CHEST2 = 1 << 15, CHEST3 = 1 << 16, CHESTS_CLAIMED = 1 << 17;
    static final int PARTS = GOT_OUTER | GOT_INNER | GOT_PITCH;

    // NPCs
    static final int GUDRIK = 26661, LUCY_NPC = 19301;
    static final int SCOUT = 19313, WARRIOR = 19322, AGOROTH = 19332;
    static final int[] TENTACLES = {19326, 19327, 19328, 19329};

    // objects
    static final int DRAIN = 90882, DRAIN_B = 90883, GATE = 90884;
    static final int TABLE = 90887, BUST = 90889, STAIRS_DOWN = 90894, LADDER_UP = 90896;
    static final int SMUGGLER = 90898, PIPE = 90935, SOCKET = 90928;
    static final int VALVE_A = 90926, VALVE_B = 90927, VALVE_C = 90929, VALVE_D = 90930, VALVE_E = 90931;
    static final int LEVER = 90941, CHEST = 90946, GANGPLANK = 90948, DOOR_WATER = 90920;

    // items
    static final int OUTER = 31253, INNER = 31254, PITCH = 31255, WHEEL = 31252;
    static final int JOURNAL_PAGE = 31250, SMUGGLER_JOURNAL = 31251;
    static final int LAMP_ATT = 31256, LAMP_STR = 31257, LAMP_DEF = 31258, LAMP_HP = 31259;
    static final int PEARL = 31260, MINNOW = 30075;
    static final int SAPPHIRE = 1623, EMERALD = 1621, COINS = 995;

    // tiles
    static final WorldTile GUDRIK_TILE = t(3014, 3218, 0), ASHDALE_LAND = t(2474, 2709, 0);
    static final WorldTile LUCY_TILE = t(2478, 2714, 0), FARM_LAND = t(2465, 2695, 0);
    static final WorldTile HOUSE_TILE = t(2488, 2685, 0), CAVES_LAND = t(3855, 6820, 0);
    static final WorldTile VALVE_ROOM = t(3865, 6835, 0), DECK = t(3873, 6813, 0);
    static final WorldTile AGOROTH_TILE = t(3872, 6820, 0);
    static final int[][] TENT_TILES = {{3869, 6816}, {3877, 6816}, {3869, 6821}, {3877, 6821}};

    static final String ATTR_SCOUT_KILLS = "soa-scouts", ATTR_PARTS = "soa-parts";

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(
            new Item(LAMP_ATT, 1), new Item(LAMP_STR, 1), new Item(LAMP_DEF, 1), new Item(LAMP_HP, 1),
            new Item(PEARL, 3));

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<Native950QuestSpawns.Spawn>();
        rows.add(Native950QuestSpawns.at(GUDRIK, GUDRIK_TILE.getX(), GUDRIK_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v)));
        rows.add(Native950QuestSpawns.at(LUCY_NPC, LUCY_TILE.getX(), LUCY_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v)
                        && module().stage(v) >= ISLAND && module().stage(v) < COMPLETE));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    final Native950QAShadowOverAshdaleTalk talk = new Native950QAShadowOverAshdaleTalk(this);
    final Native950QAShadowOverAshdaleCaves caves = new Native950QAShadowOverAshdaleCaves(this);

    Native950QAShadowOverAshdale() { super(KEY, DEFINITION, "A Shadow over Ashdale"); }

    static Native950QAShadowOverAshdale module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QAShadowOverAshdale ? (Native950QAShadowOverAshdale) m : null;
    }
    static WorldTile t(int x, int y, int z) { return new WorldTile(x, y, z); }
    static boolean isStage(int s) { for (int v : STAGES) if (v == s) return true; return false; }

    boolean flag(Player p, int mask) { return valid(p) && (questFlags(p) & mask) == mask; }
    static int barrel(int f) { return (f & BARREL_MASK) >>> BARREL_SHIFT; }
    static int withBarrel(int f, int n) { return (f & ~BARREL_MASK) | ((n & 7) << BARREL_SHIFT); }
    static int levers(int f) { return (f & LEVER_MASK) >>> LEVER_SHIFT; }
    static int withLevers(int f, int n) { return (f & ~LEVER_MASK) | ((n & 7) << LEVER_SHIFT); }

    boolean advance(Player p, int from, int to) { return advance(p, from, to, 0); }
    boolean advance(Player p, int from, int to, int add) {
        if (!at(p, from)) return false;
        int next = questFlags(p) | add;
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

    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0) return flags == 0;
        if (!isStage(stage)) return false;
        if (barrel(flags) > 4 || levers(flags) > 4) return false;
        int allow = PARTS | PIPE_FIXED | WHEEL_MADE | SOCKET_FIXED | PAGE | JOURNAL | BARREL_MASK | LEVER_MASK
                | CHEST1 | CHEST2 | CHEST3 | CHESTS_CLAIMED;
        if ((flags & ~allow) != 0) return false;
        if (stage >= VALVE && (flags & SOCKET_FIXED) == 0) return false;
        if (stage >= VALVE && barrel(flags) < 4) return false;
        if (stage >= LEVERS && levers(flags) < 1 && stage > SCOUTS) { /* levers accumulate during LEVERS */ }
        if (stage > LEVERS && levers(flags) < 4) return false;
        return true;
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        switch (stage) {
            case STARTED: return Collections.singletonList("Speak to Gudrik again to sail to Ashdale by night.");
            case ISLAND: return Collections.singletonList("Find Lucy in her house to the north.");
            case LUCY: return Collections.singletonList("Enter the storm drain west of Lucy's house.");
            case SEWER: return Collections.singletonList("Navigate the sewers and climb the ladder at the end.");
            case HOUSE: return Collections.singletonList("Reach the southern house, search the table, and inspect the bust.");
            case CAVES: return Collections.singletonList("Search the dead smuggler, then solve the water-barrel puzzle.");
            case VALVE: return Collections.singletonList("Defeat the crassian scouts to drop the barrier.");
            case SCOUTS: return Collections.singletonList("Pull the levers while the warriors look away.");
            case LEVERS: return Collections.singletonList("Board the ship and defeat Agoroth's tentacles, then Agoroth.");
            case SHIP: return Collections.singletonList("Defeat Agoroth.");
            case VICTORY: return Collections.singletonList("Speak to Lucy, then claim your reward from Gudrik.");
            default: return Collections.emptyList();
        }
    }
    @Override protected String owedLine(Player p) { return "Make room in your backpack (7 spaces), then collect your reward from Gudrik."; }
    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(GUDRIK_TILE); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("A Shadow over Ashdale state var changed");
        if (q.members || q.points != 1 || !q.skills.isEmpty() || !q.prerequisites.isEmpty())
            throw new IllegalStateException("A Shadow over Ashdale requirements changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 6)
            throw new IllegalStateException("Varbit 22270 layout changed");
        if (!q.text(7814).contains("Gudrik")) throw new IllegalStateException("Start text changed");
        npc(GUDRIK, "Gudrik", "Talk to"); npc(LUCY_NPC, "Lucy", "Talk to");
        pinItem(OUTER, "Valve outer wheel"); pinItem(INNER, "Valve inner wheel"); pinItem(PITCH, "Pitch");
        pinItem(WHEEL, "Valve wheel"); pinItem(LAMP_ATT, "Attack XP lamp"); pinItem(PEARL, "Black pearl");
        ItemDefinitions att = ItemDefinitions.getItemDefinitions(LAMP_ATT);
        if (att.getCSOpcode(58) != 3000 || att.getCSOpcode(4242, -1) != Skills.ATTACK)
            throw new IllegalStateException("Attack lamp params changed");
        pinObject(DRAIN, "Storm drain", "Enter"); pinObject(BUST, "Bust", "Inspect");
        pinObject(PIPE, "Pipe", "Repair"); pinObject(SOCKET, "Socket", "Repair");
        pinObject(LEVER, "Lever", "Pull"); pinObject(GANGPLANK, "Gangplank", "Board");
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

    @Override public int[] npcIds() {
        return new int[]{GUDRIK, LUCY_NPC, SCOUT, WARRIOR, AGOROTH,
                TENTACLES[0], TENTACLES[1], TENTACLES[2], TENTACLES[3]};
    }
    @Override public int[] objectIds() {
        return new int[]{DRAIN, DRAIN_B, GATE, TABLE, BUST, STAIRS_DOWN, LADDER_UP, SMUGGLER,
                PIPE, SOCKET, VALVE_A, VALVE_B, VALVE_C, VALVE_D, VALVE_E, LEVER, CHEST, GANGPLANK, DOOR_WATER};
    }
    @Override public int[] itemIds() {
        return new int[]{OUTER, INNER, PITCH, WHEEL, JOURNAL_PAGE, SMUGGLER_JOURNAL,
                LAMP_ATT, LAMP_STR, LAMP_DEF, LAMP_HP, PEARL, MINNOW};
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || n == null) return false;
        int id = n.getId();
        if (id == GUDRIK && (option == 1 || option == 3)) return true;
        if (id == LUCY_NPC && option == 1) return true;
        return false;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (n.getId() == GUDRIK) {
            if (option == 3) talk.travel(p, n);
            else talk.gudrik(p, n);
        } else if (n.getId() == LUCY_NPC) talk.lucy(p, n);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!valid(p) || o == null || option != 1) return false;
        int id = o.getId(), s = stage(p);
        if (id == DRAIN || id == DRAIN_B) return s >= LUCY && s < VICTORY;
        if (id == LADDER_UP) return s >= LUCY && s <= SEWER;
        if (id == GATE) return s >= SEWER && s <= HOUSE;
        if (id == TABLE || id == BUST) return s >= SEWER && s <= HOUSE;
        if (id == STAIRS_DOWN) return s >= HOUSE && s < SHIP;
        if (id == SMUGGLER) return s >= CAVES;
        if (id == PIPE || id == SOCKET || id == VALVE_A || id == VALVE_B || id == VALVE_C || id == VALVE_D || id == VALVE_E || id == DOOR_WATER)
            return s >= CAVES && s <= VALVE;
        if (id == LEVER) return s == SCOUTS || s == LEVERS;
        if (id == CHEST) return s >= SCOUTS;
        if (id == GANGPLANK) return s >= LEVERS && s <= SHIP;
        return false;
    }
    @Override public void useObject(Player p, WorldObject o, int option) { caves.useObject(p, o, option); }

    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (!valid(p) || o == null) return false;
        int id = o.getId(), s = stage(p);
        if (s < CAVES || s > VALVE) return false;
        if (id == PIPE && itemId == PITCH) return true;
        if (id == SOCKET && itemId == WHEEL) return true;
        return false;
    }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        caves.useItemOnObject(p, o, slot, itemId);
    }

    @Override public boolean handlesPair(Player p, int a, int b) {
        if (!valid(p)) return false;
        return (a == OUTER && b == INNER) || (a == INNER && b == OUTER);
    }
    @Override public boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        if (!handlesPair(p, idA, idB)) return false;
        if (flag(p, WHEEL_MADE) || Native950QuestExchange.owns(p, WHEEL)) {
            p.sendMessage("You already have a valve wheel.");
            return false;
        }
        if (!p.getInventory().hasFreeSlots() && !Native950QuestExchange.owns(p, OUTER)) return false;
        boolean ok = Native950QuestExchange.exchange(p,
                new Item[]{new Item(OUTER, 1), new Item(INNER, 1)},
                new Item[]{new Item(WHEEL, 1)},
                () -> word(p),
                () -> valid(p) && Native950QuestExchange.owns(p, OUTER) && Native950QuestExchange.owns(p, INNER),
                () -> addFlag(p, WHEEL_MADE));
        if (ok) p.sendMessage("You combine the outer and inner wheels into a valve wheel.");
        return ok;
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (!valid(p)) return false;
        if ((id == JOURNAL_PAGE || id == SMUGGLER_JOURNAL) && "Read".equalsIgnoreCase(option)) return true;
        if ((id == LAMP_ATT || id == LAMP_STR || id == LAMP_DEF || id == LAMP_HP) && "Rub".equalsIgnoreCase(option))
            return stage(p) >= COMPLETE;
        if (id == PEARL && "Crack".equalsIgnoreCase(option)) return stage(p) >= COMPLETE;
        if (id == MINNOW && "Eat".equalsIgnoreCase(option)) return true;
        return false;
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (id == JOURNAL_PAGE) {
            p.sendMessage("Ogden Plainview built this house atop a seastack with a hidden entrance to caverns below.");
            return;
        }
        if (id == SMUGGLER_JOURNAL) {
            p.sendMessage("Smugglers stirred a nest of creatures. Their captain was taken; the rest were killed.");
            return;
        }
        if (id == LAMP_ATT || id == LAMP_STR || id == LAMP_DEF || id == LAMP_HP) {
            Native950QuestLamps.use(p, slot, id);
            return;
        }
        if (id == PEARL) {
            crackPearl(p, slot);
            return;
        }
        if (id == MINNOW) {
            if (p.getHitpoints() >= p.getMaxHitpoints()) { p.sendMessage("You are already at full health."); return; }
            boolean done = Native950QuestExchange.exchangeSlot(p, slot, id, new Item[0], () -> 0,
                    () -> true, () -> p.heal(150));
            if (done) p.sendMessage("You eat the minnow. It heals you.");
        }
    }

    private void crackPearl(Player p, int slot) {
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked."); return; }
        // Large fallen star XP via medium-lamp * higher factor - use DndAgoroth pearlXp * 2 approx for large
        int[] skills = new int[Skills.SKILL_COUNT];
        int n = 0;
        for (int s = 0; s < Skills.SKILL_COUNT; s++) skills[n++] = s;
        Native950DndSkillChoice.open(p, slot, PEARL, "Crack the black pearl for bonus XP",
                Arrays.copyOf(skills, n),
                skill -> {
                    double xp = Math.floor(Native950XpLamps.reward(skill, p.getSkills().getLevelForXp(skill), 2) * 10) / 10.0;
                    boolean ok = Native950QuestExchange.exchangeSlot(p, slot, PEARL, new Item[0], () -> word(p),
                            () -> !p.isXpLocked(),
                            () -> p.getSkills().addNative950RewardXp(skill, xp));
                    if (ok) p.sendMessage("The pearl cracks, granting " + (long) xp + " " + Skills.SKILL_NAME[skill] + " XP.");
                });
    }

    @Override public void taken(Player p, FloorItem item) {
        if (!valid(p) || item == null) return;
        int id = item.getId();
        if (id == OUTER) addFlag(p, GOT_OUTER);
        else if (id == INNER) addFlag(p, GOT_INNER);
        else if (id == PITCH) addFlag(p, GOT_PITCH);
    }

    @Override public int damage(Player p, NPC n, int requested, Hit.HitLook look) { return caves.damage(p, n, requested); }
    @Override public void onNpcDeath(Player killer, NPC n) { caves.onNpcDeath(killer, n); }
    @Override public void onLogin(Player p) {
        caves.clear(p);
        if (!valid(p)) return;
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }

    @Override public void onLogout(Player p) {
        caves.clear(p);
        Native950QuestGuide.clearIfOwned(p, KEY);
    }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p);
        switch (s) {
            case STARTED:
                return Native950QuestGuide.Target.npc(GUDRIK_TILE, "Sail to Ashdale with Gudrik (Talk-to travel).", GUDRIK);
            case ISLAND:
                return Native950QuestGuide.Target.npc(LUCY_TILE, "Find Lucy in her house.", LUCY_NPC);
            case LUCY:
                return Native950QuestGuide.Target.object(LUCY_TILE, DRAIN, "Enter the storm drain west of Lucy's house.");
            case SEWER:
                return Native950QuestGuide.Target.object(FARM_LAND, LADDER_UP, "Climb the ladder at the end of the sewers.");
            case HOUSE:
                return Native950QuestGuide.Target.object(HOUSE_TILE, BUST, "Search the table and inspect the bust.");
            case CAVES:
                if (!flag(p, SOCKET_FIXED))
                    return Native950QuestGuide.Target.object(CAVES_LAND, SMUGGLER, "Search the smuggler, then fix the water puzzle.");
                return Native950QuestGuide.Target.object(VALVE_ROOM, VALVE_A, "Finish the water-barrel puzzle.");
            case VALVE:
                return Native950QuestGuide.Target.tile(VALVE_ROOM, "Defeat the crassian scouts to drop the barrier.");
            case SCOUTS:
                return Native950QuestGuide.Target.object(VALVE_ROOM, LEVER, "Pull the levers while the warriors look away.");
            case LEVERS:
                return Native950QuestGuide.Target.object(DECK, GANGPLANK, "Board the Empress and fight Agoroth's tentacles.");
            case SHIP:
                return Native950QuestGuide.Target.npc(AGOROTH_TILE, "Defeat Agoroth.", AGOROTH);
            case VICTORY:
                return Native950QuestGuide.Target.npc(LUCY_TILE, "Speak to Lucy, then claim your reward from Gudrik.", LUCY_NPC);
            default:
                return null;
        }
    }
}
