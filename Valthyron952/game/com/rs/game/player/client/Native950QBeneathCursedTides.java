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
 * Beneath Cursed Tides (catalogue key 218, definition 381, varbit 30071: started 5, completed 200).
 * RS3 wiki Quick guide + article, read 31 Oct 2026. Free to play, 1 quest point.
 * Requirements: 30 Attack, Strength, Magic, Cooking, Firemaking, Mining, Smithing, Woodcutting.
 *
 * <p><b>Stages</b> (varbit 30071, 9 bits):
 * <pre>
 *   5 STARTED   accepted with Wizard Myrtle
 *  10 VANNAKA   spoke to Vannaka in Edgeville
 *  15 READY     returned to Myrtle; ready to dive at Mudskipper Point
 *  20 DIVED     underwater; bottle read / door open
 *  25 SURVIVAL  Brynna's shrimp/seaweed/boulder task done
 *  30 CHEF      Lev's salad prepared
 *  35 SMITH     bronzish dagger smithing done
 *  40 COMBAT    Vannaka's blindfolded training done
 *  45 BANK      vault heist complete
 *  50 BRACE     Brother Brace's prayer book returned
 *  55 MAGIC     Terrova chicken cast; Hector interrupts
 *  60 SHOWDOWN  Hector Vivian bubbled / defeated
 *  65 SURFACE   returned to Mudskipper Point
 * 200 COMPLETE  rewarded by Myrtle
 * </pre>
 *
 * <p><b>Approximations.</b> Sunken Tutorial Island is not a full multi-room instance map: Dive teleports
 * into a private underwater path of tiles; gates/doors advance sections. Music-box handle order and the
 * three salad recipes use dialogue menus. Furnace is a short state machine (ores -> close -> pump -> light
 * -> take bar -> smith). Combat training and the Myrtle/Hector showdown use click counters (bubbles/rats,
 * channel/repel/finish). Giant Oyster monthly DnD is a post-quest Feed/Check on the oyster object.
 */
final class Native950QBeneathCursedTides extends Native950QuestBase {
    static final int KEY = 218, DEFINITION = 381, QUEST_VARBIT = 30071, BASE_VARP = 5952;

    static final int STARTED = 5, VANNAKA = 10, READY = 15, DIVED = 20, SURVIVAL = 25, CHEF = 30,
            SMITH = 35, COMBAT = 40, BANK = 45, BRACE = 50, MAGIC = 55, SHOWDOWN = 60, SURFACE = 65,
            COMPLETE = 200;
    static final int[] STAGES = {STARTED, VANNAKA, READY, DIVED, SURVIVAL, CHEF, SMITH, COMBAT, BANK,
            BRACE, MAGIC, SHOWDOWN, SURFACE, COMPLETE};

    // flags
    static final int BOTTLE = 1, DOOR_OPEN = 1 << 1;
    static final int RAW1 = 1 << 2, RAW2 = 1 << 3, SEAWEED = 1 << 4, BRANCH = 1 << 5, BOULDER = 1 << 6;
    static final int BOILED = 1 << 7, BURNT = 1 << 8;
    static final int MUSIC = 1 << 9, TASTY = 1 << 10, SALAD = 1 << 11; // salad count uses SALAD_SHIFT
    static final int SALAD_SHIFT = 12, SALAD_MASK = 3 << SALAD_SHIFT; // 0..3
    static final int COPPER = 1 << 14, TIN = 1 << 15, ORES_IN = 1 << 16, CLOSED = 1 << 17;
    static final int PUMPED = 1 << 18, LIT = 1 << 19, BAR = 1 << 20, KNIFE = 1 << 21;
    static final int TRAIN = 1 << 22, VAULT = 1 << 23, LIST_READ = 1 << 24, BOOK = 1 << 25;
    static final int CHICKEN = 1 << 26, OYSTER_CLAIMED = 1 << 27;

    // NPCs (quest variants)
    static final int MYRTLE = 22063, MYRTLE_DIVE = 22064, MYRTLE_SHOW = 22103, MYRTLE_DONE = 22103;
    static final int VANNAKA_EDGE = 1597, VANNAKA_Q = 22067, VANNAKA_ISLAND = 22071;
    static final int BRYNNA = 22077, CHEF_NPC = 22079, JELLY = 22083, SHRIMP_NPC = 22085;
    static final int MINER = 22075, ADVISOR = 22073, BRACE_NPC = 22089;
    static final int FISH_A = 22090, FISH_B = 22091, FISH_C = 22092, FISH_D = 22093, FISH_E = 22094;
    static final int TERROVA = 22081, CHICKEN_NPC = 22101;
    static final int HECTOR = 22096, HECTOR_BEAM = 22097, HECTOR_FINISH = 22098, CRASSIAN = 22099;

    // objects
    static final int SURFACE_OBJ = 100619, BOTTLE_OBJ = 100620, DOOR = 100621;
    static final int VAULT_HEIST = 100624, VAULT_ENTER = 100625, CALENDAR = 100627;
    static final int STEAM = 100629, STEAM_B = 100630, BOULDER_OBJ = 100635, TREE = 100637;
    static final int SEAWEED_OBJ = 100638, TASTY_OBJ = 100639, TABLE = 100641, TABLE_B = 100644;
    static final int CORAL = 100647, ANCHOR = 100650, CANNON = 100653;
    static final int STAIRS_DOWN = 100654, PUMP = 100657, ANVIL = 100658;
    static final int GATE = 100659, GATE_B = 100661, TRAINING = 100669;
    static final int OYSTER = 100672, OYSTER_CHECK = 100673;
    static final int DIARY = 100678, MEMO = 100679;
    static final int FURNACE = 100682, FURNACE_LIT = 100683, FURNACE_DONE = 100684;
    static final int SPELL_OBJ = 100724, LADDER_DOWN = 100725, LADDER_UP = 100726;
    static final int DOOR_WEST = 100734, CHURCH = 100745;
    static final int ROCK_CU = 112887, ROCK_SN = 112888;

    // items
    static final int RAW = 36222, BOILED_SHRIMP = 36224, BURNT_SHRIMP = 36226, SOGGY_BRANCH = 36228;
    static final int STRONG_SEAWEED = 36231, TASTY_SEAWEED = 36233, MUSIC_BOX = 36235;
    static final int FRIEND_LIST = 36236, PRAYER_BOOK = 36237;
    static final int ORE_CU = 36238, ORE_SN = 36239, BAR_ITEM = 36240, KNIFE_ITEM = 36241;
    static final int CUCUMBER = 36242, MUSIC_OLD = 36252, SWORD = 36253;
    static final int LAMP_FISH = 36254, LAMP_COOK = 36255, LAMP_COMBAT = 36256;

    // tiles
    static final WorldTile MYRTLE_TILE = t(3109, 3163, 0), VANNAKA_TILE = t(3094, 3471, 0);
    // 2982,3112 is occupied (OBJ clip); stand on the free tile beside it.
    static final WorldTile MUD_TILE = t(2983, 3112, 0), UNDER_START = t(3920, 7050, 0);
    static final WorldTile SURVIVAL_TILE = t(3922, 7045, 0), CHEF_TILE = t(3915, 7040, 0);
    static final WorldTile MINE_TILE = t(3910, 7035, 0), COMBAT_TILE = t(3918, 7030, 0);
    static final WorldTile BANK_TILE = t(3925, 7025, 0), CHURCH_TILE = t(3930, 7020, 0);
    static final WorldTile MAGIC_TILE = t(3935, 7015, 0), SHOW_TILE = t(3935, 7010, 0);

    static final String ATTR_TRAIN = "bct-train", ATTR_CHANNEL = "bct-channel", ATTR_REPEL = "bct-repel";
    static final String ATTR_HINT = "bct-hint", ATTR_OYSTER_MS = "bct-oyster-ms";

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(
            new Item(LAMP_COMBAT, 1), new Item(LAMP_FISH, 1), new Item(LAMP_COOK, 1),
            new Item(SWORD, 1), new Item(MUSIC_OLD, 1));

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<Native950QuestSpawns.Spawn>();
        rows.add(Native950QuestSpawns.at(MYRTLE, MYRTLE_TILE.getX(), MYRTLE_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) < READY));
        rows.add(Native950QuestSpawns.at(MYRTLE_DIVE, MUD_TILE.getX(), MUD_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v)
                        && module().stage(v) >= READY && module().stage(v) < COMPLETE));
        rows.add(Native950QuestSpawns.at(VANNAKA_Q, VANNAKA_TILE.getX(), VANNAKA_TILE.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v)
                        && module().stage(v) >= STARTED && module().stage(v) < READY));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    final Native950QBeneathCursedTidesTalk talk = new Native950QBeneathCursedTidesTalk(this);
    final Native950QBeneathCursedTidesIsland island = new Native950QBeneathCursedTidesIsland(this);

    Native950QBeneathCursedTides() { super(KEY, DEFINITION, "Beneath Cursed Tides"); }

    static Native950QBeneathCursedTides module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QBeneathCursedTides ? (Native950QBeneathCursedTides) m : null;
    }
    static WorldTile t(int x, int y, int z) { return new WorldTile(x, y, z); }
    static boolean isStage(int s) { for (int v : STAGES) if (v == s) return true; return false; }

    boolean flag(Player p, int mask) { return valid(p) && (questFlags(p) & mask) == mask; }
    static int salad(int f) { return (f & SALAD_MASK) >>> SALAD_SHIFT; }
    static int withSalad(int f, int n) { return (f & ~SALAD_MASK) | ((n & 3) << SALAD_SHIFT); }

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
        if (salad(flags) > 3) return false;
        int allow = BOTTLE | DOOR_OPEN | RAW1 | RAW2 | SEAWEED | BRANCH | BOULDER | BOILED | BURNT
                | MUSIC | TASTY | SALAD_MASK | COPPER | TIN | ORES_IN | CLOSED | PUMPED | LIT | BAR | KNIFE
                | TRAIN | VAULT | LIST_READ | BOOK | CHICKEN | OYSTER_CLAIMED;
        return (flags & ~allow) == 0;
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        switch (stage) {
            case STARTED: return Collections.singletonList("Talk to Vannaka south of Edgeville bank.");
            case VANNAKA: return Collections.singletonList("Return to Wizard Myrtle at the Wizards' Tower.");
            case READY: return Collections.singletonList("Meet Myrtle at Mudskipper Point and dive to Tutorial Island.");
            case DIVED: return Collections.singletonList("Talk to Brynna and complete her survival tasks.");
            case SURVIVAL: return Collections.singletonList("Help the Master Chef with tasty seaweed and a salad.");
            case CHEF: return Collections.singletonList("Climb down to the mines; smith a bronze butter knife.");
            case SMITH: return Collections.singletonList("Train with Vannaka using the two-handed sword.");
            case COMBAT: return Collections.singletonList("Help the Financial Advisor open the bank vault (code 139).");
            case BANK: return Collections.singletonList("Find Brother Brace's prayer book with help from his fish friends.");
            case BRACE: return Collections.singletonList("Prove your magic to Wizard Terrova on his chickens.");
            case MAGIC: return Collections.singletonList("Channel Myrtle's spell, repel Crassians, and finish Hector Vivian.");
            case SHOWDOWN: return Collections.singletonList("Swim to the surface and speak to Wizard Myrtle.");
            case SURFACE: return Collections.singletonList("Talk to Wizard Myrtle to claim your reward.");
            default: return Collections.emptyList();
        }
    }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your reward from Wizard Myrtle."; }
    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(MYRTLE_TILE); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Beneath Cursed Tides state var changed");
        if (q.members || q.points != 1 || q.skills.size() != 8 || !q.prerequisites.isEmpty())
            throw new IllegalStateException("Beneath Cursed Tides requirements changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 8)
            throw new IllegalStateException("Varbit 30071 layout changed");
        if (!q.text(7814).contains("Wizard Myrtle")) throw new IllegalStateException("Start text changed");
        npc(MYRTLE, "Wizard Myrtle", "Talk to"); npc(BRYNNA, "Brynna", "Talk to");
        npc(CHEF_NPC, "Master Chef", "Talk to"); npc(HECTOR_FINISH, "Hector Vivian", "Finish him");
        pinItem(RAW, "Raw shrimp"); pinItem(MUSIC_BOX, "Levs music box"); pinItem(SWORD, "Vannaka's Sword");
        pinItem(LAMP_COMBAT, "Combat lamp"); pinItem(LAMP_FISH, "Fishing lamp"); pinItem(LAMP_COOK, "Cooking lamp");
        ItemDefinitions combat = ItemDefinitions.getItemDefinitions(LAMP_COMBAT);
        if (combat.getCSOpcode(58) != 100000) throw new IllegalStateException("Combat lamp XP param changed");
        if (ItemDefinitions.getItemDefinitions(LAMP_FISH).getCSOpcode(58) != 50000)
            throw new IllegalStateException("Fishing lamp XP param changed");
        if (ItemDefinitions.getItemDefinitions(LAMP_COOK).getCSOpcode(58) != 50000)
            throw new IllegalStateException("Cooking lamp XP param changed");
        pinObject(BOTTLE_OBJ, "Message in a bottle", "Read"); pinObject(STEAM, "Steam vent", "Cook");
        pinObject(TABLE, "Large table", "Prepare"); pinObject(VAULT_HEIST, "Vault door", "Perform heist");
        pinObject(OYSTER, "Oyster", "Feed");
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
        return new int[]{MYRTLE, MYRTLE_DIVE, MYRTLE_SHOW, VANNAKA_EDGE, VANNAKA_Q, VANNAKA_ISLAND,
                BRYNNA, CHEF_NPC, JELLY, SHRIMP_NPC, MINER, ADVISOR, BRACE_NPC,
                FISH_A, FISH_B, FISH_C, FISH_D, FISH_E, TERROVA, CHICKEN_NPC,
                HECTOR, HECTOR_BEAM, HECTOR_FINISH, CRASSIAN};
    }
    @Override public int[] objectIds() {
        return new int[]{SURFACE_OBJ, BOTTLE_OBJ, DOOR, VAULT_HEIST, VAULT_ENTER, CALENDAR, STEAM, STEAM_B,
                BOULDER_OBJ, TREE, SEAWEED_OBJ, TASTY_OBJ, TABLE, TABLE_B, CORAL, ANCHOR, CANNON,
                STAIRS_DOWN, PUMP, ANVIL, GATE, GATE_B, TRAINING, OYSTER, OYSTER_CHECK, DIARY, MEMO,
                FURNACE, FURNACE_LIT, FURNACE_DONE, SPELL_OBJ, LADDER_DOWN, LADDER_UP, DOOR_WEST, CHURCH,
                ROCK_CU, ROCK_SN};
    }
    @Override public int[] itemIds() {
        return new int[]{RAW, BOILED_SHRIMP, BURNT_SHRIMP, SOGGY_BRANCH, STRONG_SEAWEED, TASTY_SEAWEED,
                MUSIC_BOX, FRIEND_LIST, PRAYER_BOOK, ORE_CU, ORE_SN, BAR_ITEM, KNIFE_ITEM, CUCUMBER,
                MUSIC_OLD, SWORD, LAMP_FISH, LAMP_COOK, LAMP_COMBAT};
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || n == null) return false;
        int id = n.getId();
        if (id == SHRIMP_NPC) return option == 1;
        if (id == CHICKEN_NPC) return option == 1;
        if (id == CRASSIAN) return option == 1;
        if (id == HECTOR_BEAM || id == HECTOR_FINISH) return option == 1;
        if (id == MYRTLE_SHOW) return option == 1 || option == 3;
        if (option != 1) return false;
        return id == MYRTLE || id == MYRTLE_DIVE || id == VANNAKA_EDGE || id == VANNAKA_Q || id == VANNAKA_ISLAND
                || id == BRYNNA || id == CHEF_NPC || id == JELLY || id == MINER || id == ADVISOR
                || id == BRACE_NPC || id == FISH_A || id == FISH_B || id == FISH_C || id == FISH_D || id == FISH_E
                || id == TERROVA || id == HECTOR;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        int id = n.getId();
        if (id == SHRIMP_NPC) { island.catchShrimp(p); return; }
        if (id == CHICKEN_NPC) { island.attackChicken(p); return; }
        if (id == CRASSIAN) { island.repel(p); return; }
        if (id == HECTOR_BEAM) { island.pushBeam(p); return; }
        if (id == HECTOR_FINISH) { island.finishHector(p); return; }
        if (id == MYRTLE_SHOW) {
            if (option == 3) { p.setNextWorldTile(MUD_TILE); p.sendMessage("You leave the showdown."); return; }
            island.channel(p); return;
        }
        if (id == MYRTLE || id == MYRTLE_DIVE) talk.myrtle(p, n);
        else if (id == VANNAKA_EDGE || id == VANNAKA_Q || id == VANNAKA_ISLAND) talk.vannaka(p, n);
        else if (id == BRYNNA) talk.brynna(p, n);
        else if (id == CHEF_NPC) talk.chef(p, n);
        else if (id == JELLY) talk.jelly(p, n);
        else if (id == MINER) talk.miner(p, n);
        else if (id == ADVISOR) talk.advisor(p, n);
        else if (id == BRACE_NPC) talk.brace(p, n);
        else if (id == FISH_A || id == FISH_B || id == FISH_C || id == FISH_D || id == FISH_E) talk.fish(p, n);
        else if (id == TERROVA) talk.terrova(p, n);
        else if (id == HECTOR) talk.hector(p, n);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!valid(p) || o == null) return false;
        int id = o.getId(), s = stage(p);
        if (id == SURFACE_OBJ) return s >= SHOWDOWN && s < COMPLETE;
        if (s < DIVED || s >= SURFACE) {
            if ((id == OYSTER || id == OYSTER_CHECK) && s >= COMPLETE) return true;
            return false;
        }
        if (id == BOTTLE_OBJ || id == DOOR || id == DOOR_WEST) return s >= DIVED;
        if (id == STEAM || id == STEAM_B || id == TREE || id == SEAWEED_OBJ || id == BOULDER_OBJ) return s == DIVED || s == SURVIVAL;
        if (id == TASTY_OBJ || id == TABLE || id == TABLE_B) return s == SURVIVAL || s == CHEF;
        if (id == STAIRS_DOWN || id == LADDER_DOWN || id == LADDER_UP || id == GATE || id == GATE_B) return s >= CHEF && s <= COMBAT;
        if (id == ROCK_CU || id == ROCK_SN || id == PUMP || id == ANVIL || id == FURNACE || id == FURNACE_LIT || id == FURNACE_DONE)
            return s == CHEF || s == SMITH;
        if (id == TRAINING) return s == SMITH || s == COMBAT;
        if (id == MEMO || id == DIARY || id == CALENDAR || id == VAULT_HEIST || id == VAULT_ENTER) return s == COMBAT || s == BANK;
        if (id == CORAL || id == ANCHOR || id == CANNON || id == CHURCH) return s == BANK || s == BRACE;
        if (id == SPELL_OBJ) return s == MAGIC || s == SHOWDOWN;
        if (id == OYSTER || id == OYSTER_CHECK) return s >= COMPLETE;
        return false;
    }
    @Override public void useObject(Player p, WorldObject o, int option) { island.useObject(p, o, option); }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (!valid(p)) return false;
        if ((id == LAMP_COMBAT || id == LAMP_FISH || id == LAMP_COOK) && "Rub".equalsIgnoreCase(option))
            return stage(p) >= COMPLETE;
        if (id == MUSIC_BOX && "Play".equalsIgnoreCase(option)) return stage(p) >= SURVIVAL;
        if (id == MUSIC_OLD && "Play".equalsIgnoreCase(option)) return stage(p) >= COMPLETE;
        if (id == FRIEND_LIST && "Read".equalsIgnoreCase(option)) return stage(p) >= BANK;
        return false;
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (id == LAMP_COMBAT || id == LAMP_FISH || id == LAMP_COOK) {
            Native950QuestLamps.use(p, slot, id);
            return;
        }
        if (id == MUSIC_BOX) { island.playMusicBox(p); return; }
        if (id == MUSIC_OLD) {
            p.getInventory().deleteItem(MUSIC_OLD, 1);
            p.sendMessage("Lev's old music box crumbles to dust. You unlock Newbie Melody (original).");
            return;
        }
        if (id == FRIEND_LIST) {
            addFlag(p, LIST_READ);
            p.sendMessage("Brother Brace's friends: Dory, Nemo, Maggie Karp... and a few nervous fish.");
        }
    }

    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (!valid(p) || o == null) return false;
        if ((o.getId() == OYSTER || o.getId() == OYSTER_CHECK) && itemId == CUCUMBER && stage(p) >= COMPLETE) return true;
        if ((o.getId() == STEAM || o.getId() == STEAM_B) && (itemId == RAW || itemId == BOILED_SHRIMP)) return stage(p) == DIVED || stage(p) == SURVIVAL;
        if ((o.getId() == TABLE || o.getId() == TABLE_B) && itemId == TASTY_SEAWEED) return stage(p) == SURVIVAL || stage(p) == CHEF;
        if ((o.getId() == FURNACE || o.getId() == FURNACE_LIT) && (itemId == ORE_CU || itemId == ORE_SN)) return stage(p) == CHEF || stage(p) == SMITH;
        return false;
    }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        island.useItemOnObject(p, o, slot, itemId);
    }

    @Override public void onLogin(Player p) {
        if (!valid(p)) return;
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }

    @Override public void onLogout(Player p) {
        Native950QuestGuide.clearIfOwned(p, KEY);
        if (valid(p) && stage(p) >= DIVED && stage(p) < SURFACE)
            p.setNextWorldTile(MUD_TILE);
    }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p);
        switch (s) {
            case STARTED:
                return Native950QuestGuide.Target.npc(VANNAKA_TILE, "Talk to Vannaka south of Edgeville bank.", VANNAKA_Q, VANNAKA_EDGE);
            case VANNAKA:
                return Native950QuestGuide.Target.npc(MYRTLE_TILE, "Return to Wizard Myrtle at the Wizards' Tower.", MYRTLE);
            case READY:
                return Native950QuestGuide.Target.npc(MUD_TILE, "Meet Myrtle at Mudskipper Point and dive.", MYRTLE_DIVE);
            case DIVED:
                return Native950QuestGuide.Target.npc(SURVIVAL_TILE, "Talk to Brynna and complete her survival tasks.", BRYNNA);
            case SURVIVAL:
                return Native950QuestGuide.Target.npc(CHEF_TILE, "Help the Master Chef with tasty seaweed and a salad.", CHEF_NPC);
            case CHEF:
                return Native950QuestGuide.Target.object(MINE_TILE, STAIRS_DOWN, "Climb down to the mines and smith a butter knife.");
            case SMITH:
                return Native950QuestGuide.Target.object(COMBAT_TILE, TRAINING, "Train with Vannaka using the two-handed sword.");
            case COMBAT:
                return Native950QuestGuide.Target.object(BANK_TILE, VAULT_HEIST, "Perform the bank vault heist (code 139).");
            case BANK:
                return Native950QuestGuide.Target.npc(CHURCH_TILE, "Find Brother Brace's prayer book with his fish friends.", BRACE_NPC);
            case BRACE:
                return Native950QuestGuide.Target.npc(MAGIC_TILE, "Prove your magic to Wizard Terrova on his chickens.", TERROVA);
            case MAGIC:
                return Native950QuestGuide.Target.npc(SHOW_TILE, "Channel Myrtle's spell and finish Hector Vivian.", MYRTLE_SHOW, HECTOR_FINISH);
            case SHOWDOWN:
                return Native950QuestGuide.Target.object(MUD_TILE, SURFACE_OBJ, "Swim to the surface at Mudskipper Point.");
            case SURFACE:
                return Native950QuestGuide.Target.npc(MUD_TILE, "Talk to Wizard Myrtle to claim your reward.", MYRTLE_DIVE);
            default:
                return null;
        }
    }
}
