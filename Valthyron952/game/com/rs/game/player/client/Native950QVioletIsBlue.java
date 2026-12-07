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
 * Violet is Blue (catalogue key 235, definition 400, varbit 5325: started 1, completed 2).
 * RS3 wiki Quick guide + article, read 31 Oct 2026. Free to play, 1 quest point. No skill/QP reqs.
 *
 * <p>The cache state var is only <b>two bits</b> (0 / 1 started / 2 complete). All mid-quest progress
 * lives in quest flags:
 * <pre>
 *  letters 0..5, HOUSE, syrup/trees/flies, adventure, heads 0..15, snowmen 0..5, ICE, sled parts 0..5
 * </pre>
 *
 * <p><b>Approximations.</b> Land of Snow is a private tile hub (not a full instance map). Snowball hill
 * dodge is skipped on portal enter. Letter fetches use Search menus on toybox/wardrobe/bed. Fireflies
 * via Catch on NPC / Shake bush. Ice maze is a short Push sequence on Violet-in-barrel. Sled build
 * collects five Investigate parts then Open space. Post-quest frozen snow implings thaw for XP.
 */
final class Native950QVioletIsBlue extends Native950QuestBase {
    static final int KEY = 235, DEFINITION = 400, QUEST_VARBIT = 5325, BASE_VARP = 8279;
    static final int STARTED = 1, COMPLETE = 2;
    static final int[] STAGES = {STARTED, COMPLETE};

    // flags
    static final int LETTER_SHIFT = 0, LETTER_MASK = 7; // 0..5
    static final int HOUSE = 1 << 3, SYRUP = 1 << 4, TREES = 1 << 5;
    static final int FLIES_SHIFT = 6, FLIES_MASK = 15 << FLIES_SHIFT; // 0..10
    static final int ADVENTURE = 1 << 10;
    static final int HEADS_SHIFT = 11, HEADS_MASK = 15 << HEADS_SHIFT; // 0..15
    static final int HEADS_DONE = 1 << 15;
    static final int SNOW_SHIFT = 16, SNOW_MASK = 7 << SNOW_SHIFT; // 0..5 snowmen
    static final int SNOW_DONE = 1 << 19, ICE = 1 << 20;
    static final int SLED_SHIFT = 21, SLED_MASK = 31 << SLED_SHIFT; // 0..5 parts
    static final int IMP1 = 1 << 26, IMP2 = 1 << 27, IMP3 = 1 << 28, IMP4 = 1 << 29;

    // NPCs (2018 Violet is Blue)
    static final int VIOLET_START = 8733, VIOLET = 8755, VIOLET_ADV = 8760, VIOLET_SNOW = 8770;
    static final int VIOLET_ICE = 8790, VIOLET_SLED = 8796, VIOLET_END = 8816;
    static final int TREVOR = 8735, TREVOR_H = 8740, TREVOR_OUT = 8765, BETTY = 8750;
    static final int VIOLET_BARREL = 8780, FIREFLY = 8785, HEADLESS = 8805;

    // objects
    static final int PORTAL_IN = 43808, PORTAL_OUT = 43809;
    static final int TOYBOX = 43810, BED = 43813, WARDROBE = 43814, DOOR_KNOCK = 43815, DOOR_EXIT = 43816;
    static final int ICY_SNOW = 43823, MAPLE = 43826, MAPLE_SPILE = 43824, MAPLE_STICKY = 43825;
    static final int BUCKET_FROZEN = 43831, BUSH = 43832, LEANING = 43835;
    static final int SNOW_PILE = 43836, CRATE_ABANDON = 43837, TREE_PRUNE = 43839;
    static final int MELTED = 43844, ICY_WATER = 43851;
    static final int OPEN_SPACE = 43872, SLED_OBJ = 43873, SIGN = 43874, CRATE_SLED = 43877;
    static final int ROTTEN = 43878, FIRE = 43879, ICE_POND = 43880;
    static final int WELL = 43864, BARREL_IMP = 43867, CART = 43870;

    // items
    static final int SOCK = 44576, EMPTY_JAR = 44578, YOYO = 44579, TOY_LION = 44580, WITCH = 44581;
    static final int MITTENS = 44582, UNICORN = 44583, CARVING = 44584, FIGURE = 44585, SCARF = 44587;
    static final int BOOTS = 44588, JAR_EMPTY = 44589, JAR_FLIES = 44590, SPILE = 44592;
    static final int BUCKET = 44593, MAPLE_LOGS = 44594, SYRUP_BUCKET = 44595, SNOWBALL = 44596;
    static final int TOP_HAT = 44597, CARROT = 44598, COAL = 44599, BRANCH = 44600, BARREL = 44601;
    static final int FIREFLY_ITEM = 44602;
    static final int LAMP_JOY = 44603, LAMP_WONDER = 44604, LAMP_LAUGHTER = 44605;
    static final int IMP_A = 44606, IMP_B = 44607, IMP_C = 44608, IMP_D = 44609;
    static final int YETI_SIGN = 44613, BARREL_PARTS = 44614;

    static final WorldTile PORTAL_TILE = t(2848, 3497, 0), SNOW_LAND = t(4200, 7200, 0);
    static final WorldTile HOUSE_TILE = t(4205, 7205, 0), PATH = t(4210, 7210, 0);
    static final String ATTR_LETTER = "vib-letter", ATTR_SNOWBALLS = "vib-balls";

    /** Letter fetch table: letter -> item id. */
    static final int[][] LETTER_ITEMS = {
            {'C', BOOTS}, {'E', EMPTY_JAR}, {'F', UNICORN}, {'H', WITCH}, {'I', FIGURE},
            {'M', MITTENS}, {'S', SCARF}, {'S', SOCK}, {'T', TOY_LION}, {'W', CARVING}, {'W', 44577}, {'Y', YOYO}
    };

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(
            new Item(LAMP_JOY, 1), new Item(LAMP_WONDER, 1), new Item(LAMP_LAUGHTER, 1));

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<Native950QuestSpawns.Spawn>();
        rows.add(Native950QuestSpawns.at(VIOLET_START, PORTAL_TILE.getX(), PORTAL_TILE.getY() - 2, 0)
                .shownTo((v, n) -> module() != null && module().valid(v) && module().stage(v) < COMPLETE));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    final Native950QVioletIsBlueTalk talk = new Native950QVioletIsBlueTalk(this);
    final Native950QVioletIsBlueSnow snow = new Native950QVioletIsBlueSnow(this);

    Native950QVioletIsBlue() { super(KEY, DEFINITION, "Violet is Blue"); }

    static Native950QVioletIsBlue module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QVioletIsBlue ? (Native950QVioletIsBlue) m : null;
    }
    static WorldTile t(int x, int y, int z) { return new WorldTile(x, y, z); }
    static boolean isStage(int s) { return s == STARTED || s == COMPLETE; }

    boolean flag(Player p, int mask) { return valid(p) && (questFlags(p) & mask) == mask; }
    static int letters(int f) { return f & LETTER_MASK; }
    static int withLetters(int f, int n) { return (f & ~LETTER_MASK) | (n & 7); }
    static int flies(int f) { return (f & FLIES_MASK) >>> FLIES_SHIFT; }
    static int withFlies(int f, int n) { return (f & ~FLIES_MASK) | ((n & 15) << FLIES_SHIFT); }
    static int heads(int f) { return (f & HEADS_MASK) >>> HEADS_SHIFT; }
    static int withHeads(int f, int n) { return (f & ~HEADS_MASK) | ((n & 15) << HEADS_SHIFT); }
    static int snowmen(int f) { return (f & SNOW_MASK) >>> SNOW_SHIFT; }
    static int withSnowmen(int f, int n) { return (f & ~SNOW_MASK) | ((n & 7) << SNOW_SHIFT); }
    static int sled(int f) { return (f & SLED_MASK) >>> SLED_SHIFT; }
    static int withSled(int f, int n) { return (f & ~SLED_MASK) | ((n & 31) << SLED_SHIFT); }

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

    char currentLetter(Player p) {
        Object o = p.getTemporaryAttributtes().get(ATTR_LETTER);
        if (o instanceof Character) return (Character) o;
        // deterministic cycle by letters delivered
        char[] cycle = {'C', 'E', 'F', 'H', 'I'};
        int n = letters(questFlags(p));
        return cycle[Math.min(n, cycle.length - 1)];
    }

    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0) return flags == 0;
        if (!isStage(stage)) return false;
        if (letters(flags) > 5 || flies(flags) > 10 || heads(flags) > 15 || snowmen(flags) > 5 || sled(flags) > 5)
            return false;
        int allow = LETTER_MASK | HOUSE | SYRUP | TREES | FLIES_MASK | ADVENTURE | HEADS_MASK | HEADS_DONE
                | SNOW_MASK | SNOW_DONE | ICE | SLED_MASK | IMP1 | IMP2 | IMP3 | IMP4;
        return (flags & ~allow) == 0;
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        if (sled(flags) >= 5) return Collections.singletonList("Talk to Violet to name the sled and finish.");
        if (flag(p, ICE)) return Collections.singletonList("Investigate ice, fire, barrel, crate, and chop the Yeti sign; build the sled.");
        if (flag(p, SNOW_DONE)) return Collections.singletonList("Push Violet across the ice maze.");
        if (flag(p, HEADS_DONE)) return Collections.singletonList("Build the melted snowmen with snow, coal, hats, carrots, and branches.");
        if (flag(p, ADVENTURE)) return Collections.singletonList("Take icy snow and put heads on the headless golems.");
        if (flies(flags) >= 10) return Collections.singletonList("Talk to Violet - adventure time!");
        if (flag(p, SYRUP) && flag(p, TREES)) return Collections.singletonList("Get a firefly jar from Trevor and catch 10 fireflies.");
        if (letters(flags) >= 5) return Collections.singletonList("Talk to Trevor/Betty, then gather syrup and check leaning trees.");
        if (flag(p, HOUSE)) return Collections.singletonList("Fetch five letter items for Violet from the toybox, wardrobe, and bed.");
        return Collections.singletonList("Enter the Land of Snow portal, reach Violet's house, and knock.");
    }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your lamps from Violet."; }
    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(PORTAL_TILE); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Violet is Blue state var changed");
        if (q.members || q.points != 1 || !q.skills.isEmpty() || !q.prerequisites.isEmpty() || q.pointRequirement != 0)
            throw new IllegalStateException("Violet is Blue requirements changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 1)
            throw new IllegalStateException("Varbit 5325 layout changed");
        if (!q.text(7814).contains("Land of Snow")) throw new IllegalStateException("Start text changed");
        npc(VIOLET_START, "Violet", "Talk to"); npc(TREVOR, "Trevor", "Talk to"); npc(BETTY, "Betty", "Talk to");
        pinItem(LAMP_JOY, "Lamp of joy"); pinItem(LAMP_WONDER, "Lamp of wonder"); pinItem(LAMP_LAUGHTER, "Lamp of laughter");
        if (ItemDefinitions.getItemDefinitions(LAMP_JOY).getCSOpcode(58) != 10000)
            throw new IllegalStateException("Lamp of joy XP param changed");
        pinItem(SPILE, "Spile"); pinItem(SYRUP_BUCKET, "Bucket of syrup"); pinItem(JAR_FLIES, "Jar of fireflies");
        pinObject(PORTAL_IN, "Land of Snow portal", "Enter"); pinObject(DOOR_KNOCK, "Door", "Knock");
        pinObject(ICY_SNOW, "Icy snow", "Take"); pinObject(MELTED, "Melted snowman", "Build");
        pinObject(OPEN_SPACE, "Open space", "Investigate");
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
        return new int[]{VIOLET_START, VIOLET, VIOLET_ADV, VIOLET_SNOW, VIOLET_ICE, VIOLET_SLED, VIOLET_END,
                TREVOR, TREVOR_H, TREVOR_OUT, BETTY, VIOLET_BARREL, FIREFLY, HEADLESS};
    }
    @Override public int[] objectIds() {
        return new int[]{PORTAL_IN, PORTAL_OUT, TOYBOX, BED, WARDROBE, DOOR_KNOCK, DOOR_EXIT, ICY_SNOW, MAPLE,
                MAPLE_SPILE, MAPLE_STICKY, BUCKET_FROZEN, BUSH, LEANING, SNOW_PILE, CRATE_ABANDON, TREE_PRUNE,
                MELTED, ICY_WATER, OPEN_SPACE, SLED_OBJ, SIGN, CRATE_SLED, ROTTEN, FIRE, ICE_POND, WELL, BARREL_IMP, CART};
    }
    @Override public int[] itemIds() {
        return new int[]{SOCK, EMPTY_JAR, YOYO, TOY_LION, WITCH, MITTENS, UNICORN, CARVING, FIGURE, SCARF, BOOTS,
                JAR_EMPTY, JAR_FLIES, SPILE, BUCKET, MAPLE_LOGS, SYRUP_BUCKET, SNOWBALL, TOP_HAT, CARROT, COAL,
                BRANCH, BARREL, FIREFLY_ITEM, LAMP_JOY, LAMP_WONDER, LAMP_LAUGHTER, IMP_A, IMP_B, IMP_C, IMP_D,
                YETI_SIGN, BARREL_PARTS, 44577};
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || n == null) return false;
        int id = n.getId();
        if (id == FIREFLY) return option == 1;
        if (id == VIOLET_BARREL) return option == 1 || option == 3;
        if (option != 1) return false;
        return id == VIOLET_START || id == VIOLET || id == VIOLET_ADV || id == VIOLET_SNOW || id == VIOLET_ICE
                || id == VIOLET_SLED || id == VIOLET_END || id == TREVOR || id == TREVOR_H || id == TREVOR_OUT || id == BETTY;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        int id = n.getId();
        if (id == FIREFLY) { snow.catchFirefly(p); return; }
        if (id == VIOLET_BARREL) { snow.pushViolet(p, option); return; }
        if (id == VIOLET_START || id == VIOLET || id == VIOLET_ADV || id == VIOLET_SNOW || id == VIOLET_ICE
                || id == VIOLET_SLED || id == VIOLET_END) talk.violet(p, n);
        else if (id == TREVOR || id == TREVOR_H || id == TREVOR_OUT) talk.trevor(p, n);
        else if (id == BETTY) talk.betty(p, n);
    }

    @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) {
        return valid(p) && n != null && n.getId() == HEADLESS && itemId == SNOWBALL && stage(p) == STARTED && flag(p, ADVENTURE);
    }
    @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        if (n != null && n.getId() == HEADLESS && itemId == SNOWBALL) snow.putHead(p);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!valid(p) || o == null) return false;
        int id = o.getId(), s = stage(p);
        if (id == PORTAL_IN) {
            if (Native950QVioletIsBlueToo.ownsPortal(p)) return false;
            return s == 0 || s == STARTED || s >= COMPLETE;
        }
        if (id == PORTAL_OUT) {
            if (Native950QVioletIsBlueToo.ownsPortal(p)) return false;
            return s >= STARTED;
        }
        if (s < STARTED || s >= COMPLETE) {
            if (s >= COMPLETE && (id == WELL || id == BARREL_IMP || id == CART || id == CRATE_ABANDON)) return true;
            return false;
        }
        if (id == DOOR_KNOCK || id == DOOR_EXIT || id == TOYBOX || id == BED || id == WARDROBE) return true;
        if (id == BUCKET_FROZEN || id == MAPLE || id == MAPLE_SPILE || id == MAPLE_STICKY || id == LEANING || id == BUSH)
            return letters(questFlags(p)) >= 5;
        if (id == ICY_SNOW || id == MELTED || id == SNOW_PILE || id == CRATE_ABANDON || id == TREE_PRUNE)
            return flag(p, ADVENTURE);
        if (id == ICY_WATER) return flag(p, SNOW_DONE);
        if (id == OPEN_SPACE || id == SLED_OBJ || id == SIGN || id == CRATE_SLED || id == ROTTEN || id == FIRE || id == ICE_POND)
            return flag(p, ICE);
        if (id == WELL || id == BARREL_IMP || id == CART) return true;
        return false;
    }
    @Override public void useObject(Player p, WorldObject o, int option) { snow.useObject(p, o, option); }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (!valid(p)) return false;
        if ((id == LAMP_JOY || id == LAMP_WONDER || id == LAMP_LAUGHTER) && "Rub".equalsIgnoreCase(option))
            return stage(p) >= COMPLETE;
        if ((id == IMP_A || id == IMP_B || id == IMP_C || id == IMP_D) && "Thaw".equalsIgnoreCase(option))
            return stage(p) >= COMPLETE;
        if (id == MAPLE_LOGS && "Investigate".equalsIgnoreCase(option)) return stage(p) == STARTED;
        return false;
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (id == LAMP_JOY || id == LAMP_WONDER || id == LAMP_LAUGHTER) { snow.rubLamp(p, slot, id); return; }
        if (id == IMP_A || id == IMP_B || id == IMP_C || id == IMP_D) { snow.thawImp(p, slot, id); return; }
        if (id == MAPLE_LOGS) {
            if (Native950QuestExchange.exchangeSlot(p, slot, MAPLE_LOGS, new Item[]{new Item(SPILE, 1)},
                    () -> word(p), () -> true, () -> {}))
                p.sendMessage("You whittle the maple logs into a spile.");
        }
    }

    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (!valid(p) || o == null || stage(p) != STARTED) return false;
        int id = o.getId();
        if ((id == MAPLE || id == MAPLE_SPILE) && itemId == SPILE) return true;
        if ((id == MAPLE_SPILE || id == MAPLE_STICKY) && itemId == BUCKET) return true;
        return false;
    }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        snow.useItemOnObject(p, o, slot, itemId);
    }

    @Override public void onLogout(Player p) {
        super.onLogout(p);
        if (valid(p) && stage(p) == STARTED) p.setNextWorldTile(PORTAL_TILE);
    }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int f = questFlags(p);
        if (!flag(p, HOUSE))
            return Native950QuestGuide.Target.object(PORTAL_TILE, PORTAL_IN, "Enter the Land of Snow portal and knock on Violet's door.")
                    .area(SNOW_LAND, 12, 12);
        if (letters(f) < 5)
            return Native950QuestGuide.Target.object(HOUSE_TILE, TOYBOX, "Search the toybox, wardrobe and bed for Violet's letter items.")
                    .area(HOUSE_TILE, 8, 8);
        if (!flag(p, SYRUP) || !flag(p, TREES))
            return Native950QuestGuide.Target.npc(HOUSE_TILE, "Talk to Trevor or Betty, then gather syrup and check leaning trees.", TREVOR, TREVOR_H, BETTY)
                    .area(PATH, 10, 10);
        if (flies(f) < 10)
            return Native950QuestGuide.Target.npc(PATH, "Catch ten fireflies with Trevor's jar.", TREVOR, TREVOR_OUT, FIREFLY)
                    .area(PATH, 12, 12);
        if (!flag(p, ADVENTURE))
            return Native950QuestGuide.Target.npc(PATH, "Talk to Violet - adventure time!", VIOLET, VIOLET_ADV, VIOLET_SNOW)
                    .area(PATH, 10, 10);
        if (!flag(p, HEADS_DONE))
            return Native950QuestGuide.Target.object(PATH, ICY_SNOW, "Take icy snow and put snowball heads on the headless golems.")
                    .area(PATH, 12, 12);
        if (!flag(p, SNOW_DONE))
            return Native950QuestGuide.Target.object(PATH, MELTED, "Build the melted snowmen, then push Violet through the ice maze.")
                    .area(PATH, 12, 12);
        if (!flag(p, ICE))
            return Native950QuestGuide.Target.npc(PATH, "Push Violet across the ice maze.", VIOLET_BARREL)
                    .area(PATH, 10, 10);
        if (sled(f) < 5)
            return Native950QuestGuide.Target.object(PATH, OPEN_SPACE, "Investigate ice, fire, barrel, crate and Yeti sign; build the sled.")
                    .area(PATH, 14, 14);
        return Native950QuestGuide.Target.npc(HOUSE_TILE, "Talk to Violet to name the sled and finish.", VIOLET, VIOLET_SLED, VIOLET_END)
                .area(HOUSE_TILE, 8, 8);
    }
}
