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
 * Gower Quest (catalogue key 222, definition 385, varbit 32465: started 5, completed 80).
 * RS3 wiki Quick guide + article, read 31 Oct 2026. Free to play, 1 quest point, 34 QP required.
 *
 * <p><b>Stages</b> (varbit 32465, 7 bits):
 * <pre>
 *   5 STARTED    accepted with Andrew; gather brassican amulet parts
 *  10 CRISPY     cabbagespeak amulet worn; spoke to Crispy
 *  15 DISK       brothers briefed; disk of returning received
 *  20 BLACKHOLE  black-hole puzzles solved; Gate of Lloigh-enn open
 *  25 BEHIND     in Behind the Scenes; Spiral Orb briefing done
 *  45 ALTAR      all three life-altar fragments; Life Altar portal
 *  50 TITAN3     Black Knight Titan defeated 3 times (mid cutscene)
 *  60 TITAN6     Titan defeated 6 times
 *  80 COMPLETE   rewarded by the brothers
 * </pre>
 *
 * <p>Lucien bank heist, Steve's GE pipes, and Thok/Max beta rooms run in parallel at stage BEHIND via
 * flags FRAG1/FRAG2/FRAG3. Advancement to ALTAR when all three fragments are held.
 *
 * <p><b>Approximations.</b> Behind-the-Scenes is a private tile hub with portal teleports (not a full
 * Lloigh-enn map). Black Hole objects are found by Search/Look under without cursor hunting. Pipe repair
 * and Max's three minigames are one-click completions after talking to Steve/Max. Titan scales via
 * catalogue combat profile and respawns until six kills.
 */
final class Native950QGowerQuest extends Native950QuestBase {
    static final int KEY = 222, DEFINITION = 385, QUEST_VARBIT = 32465, BASE_VARP = 6346;

    static final int STARTED = 5, CRISPY = 10, DISK = 15, BLACKHOLE = 20, BEHIND = 25,
            ALTAR = 45, TITAN3 = 50, TITAN6 = 60, COMPLETE = 80;
    static final int[] STAGES = {STARTED, CRISPY, DISK, BLACKHOLE, BEHIND, ALTAR, TITAN3, TITAN6, COMPLETE};

    // flags
    static final int GOT_ESS = 1, GOT_SPROUT = 1 << 1, GOT_MOUNT = 1 << 2, GOT_ROOT = 1 << 3;
    static final int GOT_STRING = 1 << 4, GOT_UNSTRUNG = 1 << 5, GOT_RUNE = 1 << 6, GOT_AMULET = 1 << 7;
    static final int BH_ROCK = 1 << 8, BH_ORANGE = 1 << 9, BH_KEY = 1 << 10, BH_TINDER = 1 << 11;
    static final int BH_SKULL = 1 << 12, BH_WALL = 1 << 13;
    static final int SPIRAL = 1 << 14, FRAG1 = 1 << 15, FRAG2 = 1 << 16, FRAG3 = 1 << 17;
    static final int TEA_SHIFT = 18, TEA_MASK = 7 << TEA_SHIFT; // 0..5 teas handed
    static final int GWD = 1 << 21, GUTHIX_OK = 1 << 22, VAULT_OK = 1 << 23;
    static final int IAN_LAMP = 1 << 24, PAUL_LAMP = 1 << 25, ANDREW_LAMP = 1 << 26;
    static final int PETS = 1 << 27;

    // NPCs
    static final int ANDREW = 22790, PAUL = 22794, IAN = 22798;
    static final int CRISPY_NPC = 22802, THORDUR = 22800;
    static final int LUCIEN = 22816, THOK = 22817, STEVE = 22818;
    static final int ROMEO = 22823, GUTHIX = 22826, CRUNCHY = 22829, TIM = 22832;
    static final int SPHEN = 22835, CABBAGE = 22836, ERNIE = 22838, CLAIRE = 22840;
    static final int ARTIST = 22841, MAX = 22866;
    static final int ZILY = 22851, KRIL = 22853, GRAARDOR = 22850, KREE = 22852, NEX = 22849;
    static final int TITAN_TALK = 22880, TITAN_FIGHT = 22882, BARTENDER = 22812;

    // objects
    static final int CRATE = 103191, TROUGH = 103192, BARREL = 103194, SCARECROW = 103195;
    static final int RESET_CRATE = 103197, TABLE = 103198, WALL = 103199;
    static final int BUMPY = 103202, WISPY = 103203, SHAPE = 103204, GATE = 103206;
    static final int SPIRAL_OBJ = 103213, LIFE_ALTAR = 103215;
    static final int EXIT = 103219, UNICORN = 103225, PIPES = 103226;
    static final int ISLAND = 103223, BUBBLES = 103224, JETTY = 103222;
    static final int VAULT_LOCKED = 103260, VAULT_OPEN = 103261;
    static final int SAFETY = 103267, SAFETY_OPEN = 103268;
    static final int PORTAL_BANK = 103457, PORTAL_BETA = 103458, PORTAL_ALTAR = 103459, PORTAL_GE = 103460;
    static final int SPIN_WHEEL = 4309;

    // items
    static final int ROOT = 37581, MOUNT = 37582, SPROUT = 37583, ESSENCE = 37584, LIFE_RUNE = 37585;
    static final int STRING = 37586, UNSTRUNG = 37587, BRASSICAN = 37588, CABBAGE_AMULET = 37589;
    static final int CRISPY_PET = 37591, DISK_ITEM = 37592, ORANGE = 37593, ROCK = 37594;
    static final int SMALL_KEY = 37595, SKULL = 37596, TINDERBOX = 37597;
    static final int FRAG_1 = 37598, FRAG_2 = 37599, FRAG_3 = 37600;
    static final int GODSWORD = 37602, OUTFIT = 37603, LAMP_IAN = 37611, LAMP_PAUL = 37612, LAMP_ANDREW = 37613;
    static final int TEA = 712, COINS = 995;

    static final int TAG_TITAN = 0;
    static final String ATTR_KILLS = "gq-titan", ATTR_GWD = "gq-gwd";

    // tiles
    static final WorldTile FARM = t(3227, 3295, 0), MINE = t(2990, 9810, 0);
    static final WorldTile BLACK_TILE = t(4000, 7100, 0), BEHIND_TILE = t(4010, 7110, 0);
    static final WorldTile BANK_TILE = t(4020, 7120, 0), GE_TILE = t(4030, 7130, 0);
    static final WorldTile BETA_TILE = t(4040, 7140, 0), ALTAR_TILE = t(4050, 7150, 0);

    /** Free-to-play combat/production skills for post-quest lamps (wiki: F2P skill choice). */
    static final int[] F2P_SKILLS = {
            Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.HITPOINTS, Skills.RANGE,
            Skills.PRAYER, Skills.MAGIC, Skills.COOKING, Skills.WOODCUTTING, Skills.FLETCHING,
            Skills.FISHING, Skills.FIREMAKING, Skills.CRAFTING, Skills.SMITHING, Skills.MINING,
            Skills.RUNECRAFTING, Skills.DUNGEONEERING
    };

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(
            new Item(COINS, 15), new Item(GODSWORD, 1), new Item(OUTFIT, 1), new Item(CRISPY_PET, 1));

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<Native950QuestSpawns.Spawn>();
        rows.add(Native950QuestSpawns.at(ANDREW, FARM.getX(), FARM.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v)));
        rows.add(Native950QuestSpawns.at(PAUL, FARM.getX() + 1, FARM.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v)));
        rows.add(Native950QuestSpawns.at(IAN, FARM.getX() + 2, FARM.getY(), 0)
                .shownTo((v, n) -> module() != null && module().valid(v)));
        rows.add(Native950QuestSpawns.at(CRISPY_NPC, FARM.getX() - 3, FARM.getY() - 2, 0)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) >= STARTED));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    final Native950QGowerQuestTalk talk = new Native950QGowerQuestTalk(this);
    final Native950QGowerQuestScenes scenes = new Native950QGowerQuestScenes(this);

    Native950QGowerQuest() { super(KEY, DEFINITION, "Gower Quest"); }

    static Native950QGowerQuest module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QGowerQuest ? (Native950QGowerQuest) m : null;
    }
    static WorldTile t(int x, int y, int z) { return new WorldTile(x, y, z); }
    static boolean isStage(int s) { for (int v : STAGES) if (v == s) return true; return false; }

    boolean flag(Player p, int mask) { return valid(p) && (questFlags(p) & mask) == mask; }
    static int teas(int f) { return (f & TEA_MASK) >>> TEA_SHIFT; }
    static int withTeas(int f, int n) { return (f & ~TEA_MASK) | ((n & 7) << TEA_SHIFT); }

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
    void tryFragmentsDone(Player p) {
        if (stage(p) != BEHIND) return;
        if (flag(p, FRAG1) && flag(p, FRAG2) && flag(p, FRAG3)
                && Native950QuestExchange.owns(p, FRAG_1) && Native950QuestExchange.owns(p, FRAG_2)
                && Native950QuestExchange.owns(p, FRAG_3)) {
            advance(p, BEHIND, ALTAR);
            p.sendMessage("All three life altar fragments are ready. Enter the Life Altar Portal.");
        }
    }

    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0) return flags == 0;
        if (!isStage(stage)) return false;
        if (teas(flags) > 5) return false;
        int allow = GOT_ESS | GOT_SPROUT | GOT_MOUNT | GOT_ROOT | GOT_STRING | GOT_UNSTRUNG | GOT_RUNE | GOT_AMULET
                | BH_ROCK | BH_ORANGE | BH_KEY | BH_TINDER | BH_SKULL | BH_WALL | SPIRAL
                | FRAG1 | FRAG2 | FRAG3 | TEA_MASK | GWD | GUTHIX_OK | VAULT_OK
                | IAN_LAMP | PAUL_LAMP | ANDREW_LAMP | PETS;
        return (flags & ~allow) == 0;
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        switch (stage) {
            case STARTED: return Collections.singletonList("Assemble a cabbagespeak amulet and talk to Crispy.");
            case CRISPY: return Collections.singletonList("Speak to the Gower brothers, then Crispy again, then Andrew for the disk.");
            case DISK: return Collections.singletonList("Scan the disk of returning in the Dwarven Mines near Boot.");
            case BLACKHOLE: return Collections.singletonList("Solve the Black Hole room and enter The Gate of Lloigh-enn.");
            case BEHIND: return Collections.singletonList("Gather three life altar fragments via Lucien, Steve, and Thok.");
            case ALTAR: return Collections.singletonList("Investigate the Life Altar and defeat the Black Knight Titan (3 of 6).");
            case TITAN3: return Collections.singletonList("Defeat the Black Knight Titan three more times.");
            case TITAN6: return Collections.singletonList("Talk to the Gower brothers to finish.");
            default: return Collections.emptyList();
        }
    }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your reward from Andrew."; }
    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(FARM); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Gower Quest state var changed");
        if (q.members || q.points != 1 || !q.skills.isEmpty() || !q.prerequisites.isEmpty() || q.pointRequirement != 34)
            throw new IllegalStateException("Gower Quest requirements changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 6)
            throw new IllegalStateException("Varbit 32465 layout changed");
        if (!q.text(7814).contains("Andrew Gower")) throw new IllegalStateException("Start text changed");
        npc(ANDREW, "Andrew Gower", "Talk to"); npc(CRISPY_NPC, "Crispy the Cabbage", "Talk to");
        npc(TITAN_FIGHT, "Black Knight Titan", "Attack");
        pinItem(CABBAGE_AMULET, "Cabbagespeak amulet"); pinItem(DISK_ITEM, "Disk of returning");
        pinItem(FRAG_1, "Life altar fragment 1"); pinItem(GODSWORD, "Brassica prime godsword");
        pinItem(LAMP_ANDREW, "Andrew's lamp");
        if (ItemDefinitions.getItemDefinitions(LAMP_ANDREW).getCSOpcode(58) != 120000)
            throw new IllegalStateException("Andrew lamp XP param changed");
        if (ItemDefinitions.getItemDefinitions(LAMP_IAN).getCSOpcode(58) != 2500)
            throw new IllegalStateException("Ian lamp XP param changed");
        if (ItemDefinitions.getItemDefinitions(LAMP_PAUL).getCSOpcode(58) != 15000)
            throw new IllegalStateException("Paul lamp XP param changed");
        pinObject(CRATE, "Crate", "Search"); pinObject(GATE, "The Gate of Lloigh-enn", "Enter");
        pinObject(PIPES, "Grand Exchange pipes", "Repair"); pinObject(LIFE_ALTAR, "Life altar", "Investigate");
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
        return new int[]{ANDREW, PAUL, IAN, CRISPY_NPC, THORDUR, LUCIEN, THOK, STEVE, ROMEO, GUTHIX,
                CRUNCHY, TIM, SPHEN, CABBAGE, ERNIE, CLAIRE, ARTIST, MAX, ZILY, KRIL, GRAARDOR, KREE, NEX,
                TITAN_TALK, TITAN_FIGHT, BARTENDER};
    }
    @Override public int[] objectIds() {
        return new int[]{CRATE, TROUGH, BARREL, SCARECROW, RESET_CRATE, TABLE, WALL, BUMPY, WISPY, SHAPE,
                GATE, SPIRAL_OBJ, LIFE_ALTAR, EXIT, UNICORN, PIPES, ISLAND, BUBBLES, JETTY, VAULT_LOCKED,
                VAULT_OPEN, SAFETY, SAFETY_OPEN, PORTAL_BANK, PORTAL_BETA, PORTAL_ALTAR, PORTAL_GE, SPIN_WHEEL};
    }
    @Override public int[] itemIds() {
        return new int[]{ROOT, MOUNT, SPROUT, ESSENCE, LIFE_RUNE, STRING, UNSTRUNG, BRASSICAN, CABBAGE_AMULET,
                CRISPY_PET, DISK_ITEM, ORANGE, ROCK, SMALL_KEY, SKULL, TINDERBOX, FRAG_1, FRAG_2, FRAG_3,
                GODSWORD, OUTFIT, LAMP_IAN, LAMP_PAUL, LAMP_ANDREW, TEA};
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || n == null) return false;
        int id = n.getId();
        if (id == TITAN_FIGHT) return option == 1 || option == 2;
        if (option != 1) return false;
        return id == ANDREW || id == PAUL || id == IAN || id == CRISPY_NPC || id == THORDUR
                || id == LUCIEN || id == THOK || id == STEVE || id == ROMEO || id == GUTHIX
                || id == CRUNCHY || id == TIM || id == SPHEN || id == CABBAGE || id == ERNIE || id == CLAIRE
                || id == ARTIST || id == MAX || id == ZILY || id == KRIL || id == GRAARDOR || id == KREE || id == NEX
                || id == TITAN_TALK || id == BARTENDER;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        int id = n.getId();
        if (id == TITAN_FIGHT) { scenes.fightTitan(p); return; }
        if (id == ANDREW || id == PAUL || id == IAN) talk.brother(p, n);
        else if (id == CRISPY_NPC) talk.crispy(p, n);
        else if (id == THORDUR) talk.thordur(p, n);
        else if (id == LUCIEN) talk.lucien(p, n);
        else if (id == STEVE) talk.steve(p, n);
        else if (id == THOK) talk.thok(p, n);
        else if (id == MAX) talk.max(p, n);
        else if (id == CLAIRE || id == ERNIE) talk.bankStaff(p, n);
        else if (id == SPHEN) talk.sphen(p, n);
        else if (id == TIM || id == CRUNCHY) talk.timCrunchy(p, n);
        else if (id == BARTENDER) talk.bartender(p, n);
        else if (id == ARTIST) talk.artist(p, n);
        else if (id == ROMEO) talk.romeo(p, n);
        else if (id == ZILY || id == KRIL || id == GRAARDOR || id == KREE || id == NEX) talk.gwd(p, n);
        else if (id == GUTHIX) talk.guthix(p, n);
        else if (id == CABBAGE) talk.cabbage(p, n);
        else if (id == TITAN_TALK) talk.titan(p, n);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!valid(p) || o == null) return false;
        int id = o.getId(), s = stage(p);
        if (id == RESET_CRATE) return s >= COMPLETE;
        if (id == CRATE || id == TROUGH || id == BARREL || id == SCARECROW || id == SPIN_WHEEL)
            return s == STARTED || s == CRISPY;
        if (id == TABLE || id == WALL || id == BUMPY || id == WISPY || id == SHAPE || id == GATE)
            return s == DISK || s == BLACKHOLE;
        if (id == SPIRAL_OBJ || id == PORTAL_BANK || id == PORTAL_BETA || id == PORTAL_GE || id == PORTAL_ALTAR
                || id == EXIT || id == PIPES || id == VAULT_LOCKED || id == VAULT_OPEN || id == SAFETY
                || id == SAFETY_OPEN || id == UNICORN || id == ISLAND || id == BUBBLES || id == JETTY)
            return s >= BLACKHOLE && s < COMPLETE;
        if (id == LIFE_ALTAR) return s >= ALTAR && s < COMPLETE;
        return false;
    }
    @Override public void useObject(Player p, WorldObject o, int option) { scenes.useObject(p, o, option); }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (!valid(p)) return false;
        if (id == ESSENCE && "Flip".equalsIgnoreCase(option)) return stage(p) == STARTED || stage(p) == CRISPY;
        if (id == DISK_ITEM && "Scan".equalsIgnoreCase(option)) return stage(p) >= DISK && stage(p) < BEHIND;
        if (id == ORANGE && "Eat".equalsIgnoreCase(option)) return stage(p) == DISK || stage(p) == BLACKHOLE;
        if ((id == LAMP_IAN || id == LAMP_PAUL || id == LAMP_ANDREW) && "Rub".equalsIgnoreCase(option))
            return stage(p) >= COMPLETE;
        return false;
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (id == ESSENCE) {
            if (Native950QuestExchange.exchangeSlot(p, slot, ESSENCE, new Item[]{new Item(LIFE_RUNE, 1)},
                    () -> word(p), () -> true, () -> addFlag(p, GOT_RUNE)))
                p.sendMessage("You flip the pure essence into a life rune.");
            return;
        }
        if (id == DISK_ITEM) {
            p.setNextWorldTile(BLACK_TILE);
            if (at(p, DISK)) advance(p, DISK, BLACKHOLE);
            p.sendMessage("The disk scans... You arrive in the Black Hole Experience.");
            return;
        }
        if (id == ORANGE) {
            if (Native950QuestExchange.exchangeSlot(p, slot, ORANGE, new Item[]{new Item(SMALL_KEY, 1)},
                    () -> word(p), () -> true, () -> addFlag(p, BH_KEY)))
                p.sendMessage("Inside the orange you find a small key!");
            return;
        }
        if (id == LAMP_IAN || id == LAMP_PAUL || id == LAMP_ANDREW) scenes.rubLamp(p, slot, id);
    }

    @Override public boolean handlesPair(Player p, int a, int b) {
        if (!valid(p) || stage(p) > CRISPY) return false;
        return pair(a, b, SPROUT, MOUNT) || pair(a, b, STRING, UNSTRUNG) || pair(a, b, LIFE_RUNE, BRASSICAN);
    }
    private static boolean pair(int a, int b, int x, int y) { return (a == x && b == y) || (a == y && b == x); }

    @Override public boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        if (pair(idA, idB, SPROUT, MOUNT)) {
            boolean ok = Native950QuestExchange.exchange(p, new Item[]{new Item(SPROUT, 1), new Item(MOUNT, 1)},
                    new Item[]{new Item(UNSTRUNG, 1)}, () -> word(p), () -> true, () -> addFlag(p, GOT_UNSTRUNG));
            if (ok) p.sendMessage("You make an unstrung brassican amulet.");
            return ok;
        }
        if (pair(idA, idB, STRING, UNSTRUNG)) {
            boolean ok = Native950QuestExchange.exchange(p, new Item[]{new Item(STRING, 1), new Item(UNSTRUNG, 1)},
                    new Item[]{new Item(BRASSICAN, 1)}, () -> word(p), () -> true, () -> {});
            if (ok) p.sendMessage("You string the brassican amulet.");
            return ok;
        }
        if (pair(idA, idB, LIFE_RUNE, BRASSICAN)) {
            boolean ok = Native950QuestExchange.exchange(p, new Item[]{new Item(LIFE_RUNE, 1), new Item(BRASSICAN, 1)},
                    new Item[]{new Item(CABBAGE_AMULET, 1)}, () -> word(p), () -> true, () -> addFlag(p, GOT_AMULET));
            if (ok) p.sendMessage("You enchant a cabbagespeak amulet.");
            return ok;
        }
        return false;
    }

    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (!valid(p) || o == null) return false;
        int id = o.getId();
        if (id == SPIN_WHEEL && itemId == ROOT) return stage(p) == STARTED || stage(p) == CRISPY;
        if (id == WALL && itemId == ROCK) return stage(p) == DISK || stage(p) == BLACKHOLE;
        if (id == BUMPY && itemId == SMALL_KEY) return stage(p) == DISK || stage(p) == BLACKHOLE;
        if (id == WISPY && itemId == TINDERBOX) return stage(p) == DISK || stage(p) == BLACKHOLE;
        if (id == SHAPE && itemId == SKULL) return stage(p) == DISK || stage(p) == BLACKHOLE;
        return false;
    }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        scenes.useItemOnObject(p, o, slot, itemId);
    }

    @Override public void onNpcDeath(Player killer, NPC n) {
        if (killer == null || n == null || !valid(killer)) return;
        if (n.getId() != TITAN_FIGHT) return;
        scenes.onTitanDeath(killer);
    }

    @Override public void onLogin(Player p) {
        if (!valid(p)) return;
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }

    @Override public void onLogout(Player p) {
        Native950QuestGuide.clearIfOwned(p, KEY);
        if (valid(p) && stage(p) >= BLACKHOLE && stage(p) < COMPLETE)
            p.setNextWorldTile(FARM);
    }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p);
        switch (s) {
            case STARTED:
                if (!flag(p, GOT_AMULET))
                    return Native950QuestGuide.Target.object(FARM, CRATE, "Assemble a cabbagespeak amulet on the farm.");
                return Native950QuestGuide.Target.npc(FARM, "Talk to Crispy the Cabbage.", CRISPY_NPC);
            case CRISPY:
                return Native950QuestGuide.Target.npc(FARM, "Speak to the Gower brothers, then Andrew for the disk.", ANDREW, PAUL, IAN);
            case DISK:
                return Native950QuestGuide.Target.tile(MINE, "Scan the disk of returning in the Dwarven Mines.");
            case BLACKHOLE:
                return Native950QuestGuide.Target.object(BLACK_TILE, GATE, "Solve the Black Hole room and enter the gate.");
            case BEHIND:
                if (!flag(p, FRAG1))
                    return Native950QuestGuide.Target.object(BANK_TILE, PORTAL_BANK, "Get a life altar fragment from Lucien's bank heist.");
                if (!flag(p, FRAG2))
                    return Native950QuestGuide.Target.object(GE_TILE, PORTAL_GE, "Get a fragment by repairing Steve's GE pipes.");
                if (!flag(p, FRAG3))
                    return Native950QuestGuide.Target.object(BETA_TILE, PORTAL_BETA, "Get a fragment from Thok and Max's beta room.");
                return Native950QuestGuide.Target.object(BEHIND_TILE, SPIRAL_OBJ, "Listen to the Spiral Orb briefing.");
            case ALTAR:
            case TITAN3:
                return Native950QuestGuide.Target.npc(ALTAR_TILE, "Defeat the Black Knight Titan at the Life Altar.", TITAN_FIGHT, TITAN_TALK);
            case TITAN6:
                return Native950QuestGuide.Target.npc(FARM, "Talk to the Gower brothers to finish.", ANDREW, PAUL, IAN);
            default:
                return null;
        }
    }
}
