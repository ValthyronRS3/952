package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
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
 * Great Egg-spectations (catalogue key 349, definition 510, varbit 55285: started 5, completed 45).
 * RS3 wiki Quick guide + Transcript:Great_Egg-spectations, read 31 Oct 2026. Free to play, 0 quest points.
 *
 * <p>The cache varbit publishes only started (5) and completed (45). Recipe, stall and foil-colour
 * progress is kept in flags. Factory stations, recipe sheets, sugar sacks and the grape washing line
 * exist as definitions but are not placed on this cache's map (a full location scan found only the
 * Egg Plant sign and the Easter Bunny's cooking range), so this module spawns them at the wiki sites.
 *
 * <p><b>Approximations.</b> Cocoa Bunny does not path-follow; her lines play at each step, and a copy
 * of her stands in Lumbridge market for the tasting stall. The stall itself is that conversation
 * (no hotspot object is in the cache). The Bunny outfit's hood, top and legs go in the backpack with
 * the lamp; hands, feet and tail are included when there is room, and the unlock is also announced.
 * Previous Easter emotes are chat announcements. The post-quest factory line activity is not this quest.
 */
final class Native950QGreatEggSpectations extends Native950QuestBase {
    static final int KEY = 349, DEFINITION = 510, QUEST_VARBIT = 55285, BASE_VARP = 11654;
    static final int STARTED = 5, COCOA = 10, GATHER = 15, FACTORY = 20, MIXED = 25, MOULDED = 30;
    static final int FOILED = 35, STALL = 40, RETURN = 42, COMPLETE = 45;

    static final int BANOFFEE = 1, ROCKY = 2, FRUIT = 4, RECIPES = BANOFFEE | ROCKY | FRUIT, BUILT = 8;
    static final int FOIL_SHIFT = 4, FOIL_MASK = 3 << FOIL_SHIFT;
    static final int FLAG_ALLOW = RECIPES | BUILT | FOIL_MASK;
    static final int FOIL_PINK = 1, FOIL_YELLOW = 2, FOIL_BLUE = 3;

    static final int EASTER = 30816, COCOA_BUNNY = 30825, COCOA_SOUTH = 30844;
    static final int STEWY = 30820, GOOEY = 30821, CHEWY = 30822;
    static final int LUTHAS = 379, DROGO = 579, GHOTISTIX = 3342;

    static final int BANANA = 1963, SLICED = 3162, GRAPES = 1987, NUTS = 12130, BISCUITS = 47385, KNIFE = 946;
    static final int SUGAR = 56584, CARAMEL = 56585, DRIED = 56586, MARSHMALLOWS = 56587;
    static final int CHOC_BANOFFEE = 56588, CHOC_FRUIT = 56589, CHOC_ROCKY = 56590, LAMP = 56591;
    static final int HOOD = 56562, TOP = 56563, LEGS = 56564, HANDS = 56565, FEET = 56566, TAIL = 56567;
    static final int PLANK = 960, OAK = 8778, TEAK = 8780, MAHOGANY = 8782;
    static final int[] PLANKS = {PLANK, OAK, TEAK, MAHOGANY};
    static final int TOKENS = 51395, TOKEN_AMOUNT = 2000;

    static final int RECIPE_BANOFFEE = 129834, RECIPE_FRUIT = 129836, RECIPE_ROCKY = 129838;
    static final int SUGAR_SACKS = 129841, MIX = 129844, MOULD = 129845, FOIL = 129846, WASHING = 129843;
    static final int RANGE = 129757, RANGE_LUM = 114, RANGE_STD = 2728;
    static final int BANANA_TREE = 2073;

    static final WorldTile HOUSE = new WorldTile(3810, 4984, 0);
    static final WorldTile COCOA_HILL = new WorldTile(3831, 4900, 0);
    static final WorldTile COCOA_NEAR = new WorldTile(3815, 5004, 0);
    static final WorldTile STEWY_TILE = new WorldTile(3745, 4942, 0);
    static final WorldTile GOOEY_TILE = new WorldTile(3745, 4947, 0);
    static final WorldTile CHEWY_TILE = new WorldTile(3745, 4951, 0);
    static final WorldTile BANOFFEE_TILE = new WorldTile(2941, 3154, 0);
    static final WorldTile ROCKY_TILE = new WorldTile(3038, 9846, 0);
    static final WorldTile FRUIT_TILE = new WorldTile(3332, 3312, 0);
    static final WorldTile WASH_TILE = new WorldTile(3336, 3304, 0);
    static final WorldTile SUGAR_TILE = new WorldTile(3743, 4940, 0);
    static final WorldTile MIX_TILE = new WorldTile(3746, 4942, 0);
    static final WorldTile MOULD_TILE = new WorldTile(3746, 4947, 0);
    static final WorldTile FOIL_TILE = new WorldTile(3746, 4951, 0);
    static final WorldTile RANGE_TILE = new WorldTile(3818, 5003, 0);
    static final WorldTile BANANA_TILE = new WorldTile(2924, 3155, 0);
    static final WorldTile NUT_SHOP = new WorldTile(2932, 3433, 0);
    static final WorldTile MARKET = new WorldTile(3212, 3258, 0);
    static final WorldTile LUTHAS_TILE = new WorldTile(2939, 3154, 0);
    static final WorldTile DROGO_TILE = new WorldTile(3036, 9846, 0);
    static final WorldTile DRUID_TILE = new WorldTile(3326, 3293, 0);

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(
            new Item(LAMP, 1), new Item(HOOD, 1), new Item(TOP, 1), new Item(LEGS, 1));

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<Native950QuestSpawns.Spawn>();
        rows.add(Native950QuestSpawns.at(EASTER, HOUSE.getX(), HOUSE.getY(), 0));
        rows.add(Native950QuestSpawns.at(COCOA_BUNNY, MARKET.getX(), MARKET.getY(), 0)
                .shownTo((v, n) -> {
                    Native950QGreatEggSpectations m = module();
                    return m != null && m.valid(v) && (m.stage(v) == STALL || m.stage(v) == RETURN);
                }));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    private boolean scenery;

    final Native950QGreatEggSpectationsTalk talk = new Native950QGreatEggSpectationsTalk(this);

    Native950QGreatEggSpectations() { super(KEY, DEFINITION, "Great Egg-spectations"); }

    static Native950QGreatEggSpectations module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QGreatEggSpectations ? (Native950QGreatEggSpectations) m : null;
    }

    static int foilOf(int flags) { return (flags & FOIL_MASK) >>> FOIL_SHIFT; }
    static int withFoil(int flags, int color) { return (flags & ~FOIL_MASK) | ((color & 3) << FOIL_SHIFT); }
    static String foilName(int color) {
        if (color == FOIL_YELLOW) return "yellow";
        if (color == FOIL_BLUE) return "blue";
        return "pink";
    }

    boolean flag(Player p, int mask) { return valid(p) && (questFlags(p) & mask) == mask; }
    int foil(Player p) { return foilOf(questFlags(p)); }
    boolean holding(Player p, int id) { return p.getInventory().containsItem(id, 1); }
    int free(Player p) { return p.getInventory().getFreeSlots(); }

    boolean advanceTo(Player p, int next) {
        if (!valid(p) || next <= stage(p) || !legalRow(next, questFlags(p))) return false;
        set(p, next, questFlags(p));
        refreshGuide(p);
        return true;
    }
    void setFlags(Player p, int next) {
        if (!valid(p) || !legalRow(stage(p), next)) return;
        set(p, stage(p), next);
        refreshGuide(p);
    }

    boolean ingredients(Player p) {
        return holding(p, SLICED) && holding(p, CARAMEL) && holding(p, DRIED)
                && holding(p, NUTS) && holding(p, BISCUITS) && holding(p, MARSHMALLOWS);
    }
    boolean chocolates(Player p) {
        return holding(p, CHOC_BANOFFEE) && holding(p, CHOC_FRUIT) && holding(p, CHOC_ROCKY);
    }
    int chocolatesMissing(Player p) {
        int n = 0;
        if (!holding(p, CHOC_BANOFFEE)) n++;
        if (!holding(p, CHOC_FRUIT)) n++;
        if (!holding(p, CHOC_ROCKY)) n++;
        return n;
    }
    int plankCount(Player p) {
        int n = 0;
        for (int id : PLANKS) n += p.getInventory().getItems().getNumberOf(id);
        return n;
    }

    static boolean opt(NPC n, int option, String label) {
        if (n == null) return false;
        String got = n.getNative950MenuOption(option);
        return got != null && got.equalsIgnoreCase(label);
    }
    static boolean cocoa(int id) { return id == COCOA_BUNNY || id == COCOA_SOUTH; }
    static boolean stationObject(int id) { return id == MIX || id == MOULD || id == FOIL; }
    static boolean recipeObject(int id) { return id == RECIPE_BANOFFEE || id == RECIPE_FRUIT || id == RECIPE_ROCKY; }
    static boolean range(int id) { return id == RANGE || id == RANGE_LUM || id == RANGE_STD; }

    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0) return flags == 0;
        if (stage != STARTED && stage != COCOA && stage != GATHER && stage != FACTORY && stage != MIXED
                && stage != MOULDED && stage != FOILED && stage != STALL && stage != RETURN && stage != COMPLETE)
            return false;
        return (flags & ~FLAG_ALLOW) == 0;
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest def = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(def.text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        List<String> lines = new ArrayList<String>();
        lines.add(strike(stage >= COCOA, "Talk to Cocoa Bunny on the south-east hill."));
        lines.add(strike((flags & BANOFFEE) != 0, "Eavesdrop on the banoffee recipe by Luthas."));
        lines.add(strike((flags & ROCKY) != 0, "Eavesdrop on the rocky road recipe in Drogo's shop."));
        lines.add(strike((flags & FRUIT) != 0, "Eavesdrop on the fruit and nut recipe in the Garden of Kharid."));
        lines.add(strike(stage >= FACTORY, "Gather sliced banana, caramel, dried grapes, nuts, biscuits, marshmallows."));
        lines.add(strike(stage >= MIXED, "Mix the chocolate at the Egg Plant."));
        lines.add(strike(stage >= MOULDED, "Mould the chocolate into bars."));
        lines.add(strike(stage >= FOILED, "Foil the chocolate and take the samples."));
        lines.add(strike(stage >= STALL, "Show the samples to the Easter Bunny."));
        lines.add(strike(stage >= RETURN, "Build a tasting stall in Lumbridge market (2 planks) and hand out samples."));
        if (stage == STARTED) lines.add("Cocoa is on the hill in the south-east of the burrow.");
        else if (stage == COCOA) lines.add("Recipes found: " + Integer.bitCount(flags & RECIPES) + "/3.");
        else if (stage == GATHER) lines.add(ingredientTip(p));
        else if (stage == FACTORY) lines.add("The mixing station is beside Stewy Bunny.");
        else if (stage == MIXED) lines.add("The moulding station is beside Gooey Bunny.");
        else if (stage == MOULDED) lines.add("The foiling station is beside Chewy Bunny.");
        else if (stage == FOILED) lines.add("Return to the Easter Bunny with the three bars.");
        else if (stage == STALL) lines.add(flag(p, BUILT)
                ? "Hand out the samples with Cocoa Bunny, north of the Lumbridge market."
                : "Bring 2 planks to Cocoa Bunny in Lumbridge market.");
        else if (stage == RETURN) lines.add("Tell the Easter Bunny the tasting went well.");
        return lines;
    }

    private String ingredientTip(Player p) {
        if (!holding(p, SLICED)) return holding(p, BANANA) ? "Slice the banana." : "Pick a banana at the Musa Point plantation and slice it.";
        if (!holding(p, CARAMEL)) return holding(p, SUGAR) ? "Cook the sugar on the Easter Bunny's range." : "Take sugar from the sacks in the Egg Plant.";
        if (!holding(p, DRIED)) return "Dry grapes on the washing line in the Garden of Kharid.";
        if (!holding(p, MARSHMALLOWS)) return "Ask Gooey Bunny in the Egg Plant for marshmallows.";
        if (!holding(p, NUTS)) return "Buy nuts from the Taverley pet shop.";
        if (!holding(p, BISCUITS)) return "Cook biscuits (flour and butter, 32 Cooking, after Chef's Assistant).";
        return "Bring everything to the Easter Bunny.";
    }

    private static String strike(boolean done, String text) { return done ? "<str>" + text + "</str>" : text; }

    @Override protected String owedLine(Player p) {
        return "Make room for the Cooking lamp and bunny outfit, then collect them from the Easter Bunny.";
    }
    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(HOUSE); }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Great Egg-spectations state var changed");
        if (q.members || q.points != 0 || q.pointRequirement != 0 || !q.skills.isEmpty() || !q.prerequisites.isEmpty())
            throw new IllegalStateException("Great Egg-spectations requirements changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 7)
            throw new IllegalStateException("Varbit 55285 layout changed");
        npc(EASTER, "Easter Bunny", "Talk to");
        npc(COCOA_BUNNY, "Cocoa Bunny", "Talk to");
        npc(GOOEY, "Gooey Bunny", "Talk to");
        npc(STEWY, "Stewy Bunny", "Talk to");
        npc(CHEWY, "Chewy Bunny", "Talk to");
        npc(LUTHAS, "Luthas", "Talk to");
        npc(DROGO, "Drogo dwarf", "Talk to");
        npc(GHOTISTIX, "Ghotistix", "Talk to");
        pinItem(SUGAR, "Sugar");
        pinItem(CARAMEL, "Bottle of caramel");
        pinItem(DRIED, "Dried grapes");
        pinItem(MARSHMALLOWS, "Marshmallows");
        pinItem(CHOC_BANOFFEE, "Banoffee chocolate");
        pinItem(CHOC_FRUIT, "Fruit and nut chocolate");
        pinItem(CHOC_ROCKY, "Rocky road chocolate");
        pinItem(LAMP, "Cooking XP lamp");
        pinItem(HOOD, "Bunny hood");
        pinItem(TOP, "Bunny top");
        pinItem(LEGS, "Bunny legs");
        pinItem(NUTS, "Nuts");
        pinItem(SLICED, "Sliced banana");
        pinItem(BISCUITS, "Biscuits");
        ItemDefinitions lamp = ItemDefinitions.getItemDefinitions(LAMP);
        if (lamp.getCSOpcode(58) != 50000 || lamp.getCSOpcode(4242) != Skills.COOKING)
            throw new IllegalStateException("Cooking XP lamp params changed");
        pinObject(RECIPE_BANOFFEE, "Banoffee chocolate recipe", "Eavesdrop");
        pinObject(RECIPE_FRUIT, "Fruit and nut chocolate recipe", "Eavesdrop");
        pinObject(RECIPE_ROCKY, "Rocky road chocolate recipe", "Eavesdrop");
        pinObject(SUGAR_SACKS, "Sugar sacks", "Take from");
        pinObject(MIX, "Mixing station", "Mix chocolate");
        pinObject(MOULD, "Moulding station", "Mould chocolate");
        pinObject(FOIL, "Foiling station", "Foil chocolate");
        pinObject(WASHING, "Washing line", "Dry grapes");
        pinObject(RANGE, "Cooking range", "Cook at");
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
        return new int[]{EASTER, COCOA_BUNNY, COCOA_SOUTH, STEWY, GOOEY, CHEWY, LUTHAS, DROGO, GHOTISTIX};
    }
    @Override public int[] objectIds() {
        return new int[]{RECIPE_BANOFFEE, RECIPE_FRUIT, RECIPE_ROCKY, SUGAR_SACKS, MIX, MOULD, FOIL, WASHING,
                RANGE, RANGE_LUM, RANGE_STD, BANANA_TREE};
    }
    @Override public int[] itemIds() {
        return new int[]{BANANA, SLICED, SUGAR, CARAMEL, DRIED, MARSHMALLOWS, CHOC_BANOFFEE, CHOC_FRUIT, CHOC_ROCKY,
                LAMP, HOOD, TOP, LEGS, HANDS, FEET, TAIL, NUTS, BISCUITS, GRAPES};
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || n == null || !opt(n, option, "Talk to")) return false;
        int id = n.getId();
        int s = stage(p);
        if (id == EASTER) return true;
        if (cocoa(id)) return s > 0;
        if (id == GOOEY) return s >= GATHER;
        if (id == STEWY || id == CHEWY) return s >= FACTORY;
        if (id == LUTHAS || id == DROGO || id == GHOTISTIX) return s == COCOA;
        return false;
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        int id = n.getId();
        if (id == EASTER) talk.easter(p, n);
        else if (cocoa(id)) talk.cocoa(p, n);
        else if (id == GOOEY || id == STEWY || id == CHEWY) talk.factoryBunny(p, n);
        else talk.rival(p, n);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!valid(p) || o == null || option != 1) return false;
        int id = o.getId();
        if (recipeObject(id) || id == SUGAR_SACKS || stationObject(id) || id == WASHING) return stage(p) > 0;
        return false;
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (o == null || !Native950QuestReach.beside(p, o)) return;
        int id = o.getId();
        if (recipeObject(id)) talk.eavesdrop(p, id);
        else if (id == SUGAR_SACKS) takeSugar(p);
        else if (id == WASHING) dryGrapes(p);
        else if (id == MIX) talk.mix(p);
        else if (id == MOULD) talk.mould(p);
        else if (id == FOIL) talk.foil(p);
    }

    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        return valid(p) && o != null && itemId == SUGAR && range(o.getId()) && stage(p) == GATHER && !holding(p, CARAMEL);
    }

    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (!acceptsItemOnObject(p, o, itemId) || !Native950QuestReach.beside(p, o)) return;
        cookCaramel(p);
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        return valid(p) && id == BANANA && "Slice".equalsIgnoreCase(option) && stage(p) >= COCOA && stage(p) <= GATHER;
    }

    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (!holding(p, KNIFE) && !Native950Toolbelt.has(p, KNIFE)) {
            p.sendMessage("You need a knife to slice the banana.");
            return;
        }
        if (holding(p, SLICED)) { p.sendMessage("You already have sliced banana."); return; }
        if (Native950QuestExchange.exchangeSlot(p, slot, BANANA, new Item[]{new Item(SLICED, 1)},
                () -> word(p), () -> stage(p) >= COCOA && stage(p) <= GATHER, () -> { })) {
            refreshGuide(p);
            p.sendMessage("You slice the banana.");
        }
    }

    void learn(Player p, int bit) {
        if (!at(p, COCOA) || flag(p, bit)) return;
        int next = questFlags(p) | bit;
        set(p, (next & RECIPES) == RECIPES ? GATHER : COCOA, next);
        refreshGuide(p);
    }

    void takeSugar(Player p) {
        if (stage(p) != GATHER) { p.sendMessage("You don't need sugar right now."); return; }
        if (holding(p, CARAMEL)) { p.sendMessage("I already have some caramel, I don't need to make more."); return; }
        if (holding(p, SUGAR)) { p.sendMessage("I already have some sugar."); return; }
        if (free(p) < 1) { p.sendMessage("I have no space in my backpack."); return; }
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(SUGAR, 1)},
                () -> word(p), () -> at(p, GATHER) && !holding(p, SUGAR) && !holding(p, CARAMEL), () -> { })) {
            refreshGuide(p);
            p.sendMessage("You reach into the sack and pick out some cubes of sugar.");
        }
    }

    void cookCaramel(Player p) {
        if (!at(p, GATHER) || !holding(p, SUGAR) || holding(p, CARAMEL)) return;
        if (Native950QuestExchange.exchange(p, new Item[]{new Item(SUGAR, 1)}, new Item[]{new Item(CARAMEL, 1)},
                () -> word(p), () -> at(p, GATHER) && holding(p, SUGAR), () -> { })) {
            refreshGuide(p);
            p.sendMessage("You successfully caramelize the sugar.");
        }
    }

    void dryGrapes(Player p) {
        if (stage(p) != GATHER) { p.sendMessage("You don't need to dry grapes right now."); return; }
        if (!flag(p, BANOFFEE) || !flag(p, ROCKY)) {
            p.sendMessage("You should eavesdrop on the other chocolate recipes before drying grapes.");
            return;
        }
        if (holding(p, DRIED)) { p.sendMessage("I already have some dried grapes."); return; }
        if (!holding(p, GRAPES)) { p.sendMessage("I don't have any grapes to dry."); return; }
        if (Native950QuestExchange.exchange(p, new Item[]{new Item(GRAPES, 1)}, new Item[]{new Item(DRIED, 1)},
                () -> word(p), () -> at(p, GATHER) && holding(p, GRAPES) && !holding(p, DRIED), () -> { })) {
            refreshGuide(p);
            p.sendMessage("You clip the grapes to the washing line, then pick off the dried grapes.");
        }
    }

    boolean giveMarshmallows(Player p) {
        if (!at(p, GATHER) || holding(p, MARSHMALLOWS) || free(p) < 1) return false;
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(MARSHMALLOWS, 1)},
                () -> word(p), () -> at(p, GATHER) && !holding(p, MARSHMALLOWS), () -> { });
        if (ok) refreshGuide(p);
        return ok;
    }

    boolean handIngredients(Player p) {
        if (!at(p, GATHER) || !ingredients(p)) return false;
        Item[] cost = {new Item(SLICED, 1), new Item(CARAMEL, 1), new Item(DRIED, 1),
                new Item(NUTS, 1), new Item(BISCUITS, 1), new Item(MARSHMALLOWS, 1)};
        boolean ok = Native950QuestExchange.exchange(p, cost, new Item[0], () -> word(p),
                () -> at(p, GATHER) && ingredients(p), () -> set(p, FACTORY, questFlags(p)));
        if (ok) refreshGuide(p);
        return ok;
    }

    boolean markMixed(Player p) { return advanceTo(p, MIXED); }
    boolean markMoulded(Player p) { return at(p, MIXED) && advanceTo(p, MOULDED); }

    boolean grantChocolates(Player p, int color) {
        if (!at(p, MOULDED) || free(p) < 3) return false;
        int next = withFoil(questFlags(p), color);
        if (!legalRow(FOILED, next)) return false;
        boolean ok = Native950QuestExchange.exchange(p,
                new Item[0],
                new Item[]{new Item(CHOC_BANOFFEE, 1), new Item(CHOC_FRUIT, 1), new Item(CHOC_ROCKY, 1)},
                () -> word(p), () -> at(p, MOULDED) && free(p) >= 3,
                () -> set(p, FOILED, next));
        if (ok) refreshGuide(p);
        return ok;
    }

    boolean replaceChocolates(Player p) {
        if (!valid(p) || (stage(p) != FOILED && stage(p) != STALL) || chocolatesMissing(p) == 0) return false;
        if (chocolatesMissing(p) > free(p)) return false;
        List<Item> produced = new ArrayList<Item>();
        if (!holding(p, CHOC_BANOFFEE)) produced.add(new Item(CHOC_BANOFFEE, 1));
        if (!holding(p, CHOC_FRUIT)) produced.add(new Item(CHOC_FRUIT, 1));
        if (!holding(p, CHOC_ROCKY)) produced.add(new Item(CHOC_ROCKY, 1));
        return Native950QuestExchange.exchange(p, new Item[0], produced.toArray(new Item[produced.size()]),
                () -> word(p), () -> stage(p) == FOILED || stage(p) == STALL, () -> { });
    }

    boolean takeChocolates(Player p) {
        if (!at(p, FOILED) || !chocolates(p)) return false;
        Item[] cost = {new Item(CHOC_BANOFFEE, 1), new Item(CHOC_FRUIT, 1), new Item(CHOC_ROCKY, 1)};
        boolean ok = Native950QuestExchange.exchange(p, cost, new Item[0], () -> word(p),
                () -> at(p, FOILED) && chocolates(p), () -> set(p, STALL, questFlags(p)));
        if (ok) refreshGuide(p);
        return ok;
    }

    boolean buildStall(Player p) {
        if (!at(p, STALL) || flag(p, BUILT) || plankCount(p) < 2) return flag(p, BUILT) && at(p, STALL);
        List<Item> cost = new ArrayList<Item>();
        int need = 2;
        for (int id : PLANKS) {
            if (need == 0) break;
            int have = p.getInventory().getItems().getNumberOf(id);
            int take = Math.min(have, need);
            if (take > 0) { cost.add(new Item(id, take)); need -= take; }
        }
        if (need != 0) return false;
        int next = questFlags(p) | BUILT;
        boolean ok = Native950QuestExchange.exchange(p, cost.toArray(new Item[cost.size()]), new Item[0],
                () -> word(p), () -> at(p, STALL) && !flag(p, BUILT) && plankCount(p) >= 2,
                () -> set(p, STALL, next));
        if (ok) refreshGuide(p);
        return ok;
    }

    void finishHandout(Player p) {
        if (at(p, STALL) && flag(p, BUILT)) advanceTo(p, RETURN);
    }

    void finish(Player p) {
        if (!at(p, RETURN)) return;
        Native950QuestGuide.clear(p);
        Native950QuestRewards.complete(p, this, RETURN, questFlags(p) & ~Native950QuestRewards.DELIVERED, REWARD,
                () -> at(p, RETURN));
        if (stage(p) >= COMPLETE) {
            giveExtraOutfit(p);
            Native950CurrencyPouch.credit(p, TOKENS, TOKEN_AMOUNT);
            p.sendMessage("The following has been added to your currency pouch: 2,000 x Spring tokens.");
            p.sendMessage("Congratulations! You've unlocked the Bunny Outfit.");
            p.sendMessage("You have unlocked the Egg Juggler, Bunny-hop, Invoke Spring and Around the World in Eggty Days emotes.");
        }
    }

    private void giveExtraOutfit(Player p) {
        int[] extra = {HANDS, FEET, TAIL};
        for (int id : extra) {
            if (holding(p, id) || free(p) < 1) continue;
            p.getInventory().addItem(new Item(id, 1));
        }
    }

    @Override public void onLogin(Player p) {
        ensureScenery();
        if (!valid(p) || stage(p) <= 0 || stage(p) >= COMPLETE) return;
        refreshGuide(p);
    }

    @Override public void worldTick() { ensureScenery(); }

    private void ensureScenery() {
        if (scenery) return;
        place(RECIPE_BANOFFEE, BANOFFEE_TILE);
        place(RECIPE_ROCKY, ROCKY_TILE);
        place(RECIPE_FRUIT, FRUIT_TILE);
        place(WASHING, WASH_TILE);
        place(SUGAR_SACKS, SUGAR_TILE);
        place(MIX, MIX_TILE);
        place(MOULD, MOULD_TILE);
        place(FOIL, FOIL_TILE);
        scenery = true;
    }

    private static void place(int id, WorldTile t) {
        if (World.getObjectWithId(t, id) != null) return;
        World.spawnObject(new WorldObject(id, 10, 0, t.getX(), t.getY(), t.getPlane()));
    }

    void refreshGuide(Player p) {
        if (p == null || !valid(p)) return;
        int s = stage(p);
        if (s <= 0 || s >= COMPLETE) { Native950QuestGuide.clear(p); return; }
        Native950QuestGuide.aimResolved(p, KEY, this::guideTarget);
    }

    Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p);
        int f = questFlags(p);
        if (s == STARTED)
            return Native950QuestGuide.Target.npc(COCOA_HILL,
                    "Talk to Cocoa Bunny on the hill in the south-east of the Blooming Burrow.",
                    COCOA_SOUTH, COCOA_BUNNY);
        if (s == COCOA) {
            if ((f & BANOFFEE) == 0)
                return Native950QuestGuide.Target.object(BANOFFEE_TILE, RECIPE_BANOFFEE,
                        "Eavesdrop on the banoffee recipe on the table by Luthas (Musa Point).");
            if ((f & ROCKY) == 0)
                return Native950QuestGuide.Target.object(ROCKY_TILE, RECIPE_ROCKY,
                        "Eavesdrop on the rocky road recipe in Drogo's Mining Emporium.");
            return Native950QuestGuide.Target.object(FRUIT_TILE, RECIPE_FRUIT,
                    "Eavesdrop on the fruit and nut recipe in the north-eastern hut of the Garden of Kharid.");
        }
        if (s == GATHER) {
            if (!holding(p, SLICED))
                return Native950QuestGuide.Target.object(BANANA_TILE, BANANA_TREE,
                        holding(p, BANANA) ? "Slice the banana." : "Pick a banana from the plantation by Luthas, then slice it.");
            if (!holding(p, CARAMEL)) {
                if (!holding(p, SUGAR))
                    return Native950QuestGuide.Target.object(SUGAR_TILE, SUGAR_SACKS, "Take sugar from the sacks in the Egg Plant.");
                return Native950QuestGuide.Target.object(RANGE_TILE, RANGE, "Cook the sugar on the range in the Easter Bunny's house.");
            }
            if (!holding(p, DRIED))
                return Native950QuestGuide.Target.object(WASH_TILE, WASHING, "Use grapes on the washing line in the Garden of Kharid.");
            if (!holding(p, MARSHMALLOWS))
                return Native950QuestGuide.Target.npc(GOOEY_TILE, "Ask Gooey Bunny for marshmallows.", GOOEY);
            if (!holding(p, NUTS))
                return Native950QuestGuide.Target.npc(NUT_SHOP, "Buy nuts from the Taverley pet shop.", 6893);
            if (!holding(p, BISCUITS))
                return Native950QuestGuide.Target.tile(RANGE_TILE, "Cook biscuits: flour and butter on a range (32 Cooking, after Chef's Assistant).");
            return Native950QuestGuide.Target.npc(HOUSE, "Bring the ingredients to the Easter Bunny.", EASTER);
        }
        if (s == FACTORY)
            return Native950QuestGuide.Target.object(MIX_TILE, MIX, "Mix chocolate at the mixing station beside Stewy Bunny.");
        if (s == MIXED)
            return Native950QuestGuide.Target.object(MOULD_TILE, MOULD, "Mould chocolate at the moulding station beside Gooey Bunny.");
        if (s == MOULDED)
            return Native950QuestGuide.Target.object(FOIL_TILE, FOIL, "Foil chocolate at the foiling station beside Chewy Bunny.");
        if (s == FOILED)
            return Native950QuestGuide.Target.npc(HOUSE, "Show the three chocolate samples to the Easter Bunny.", EASTER);
        if (s == STALL)
            return Native950QuestGuide.Target.npc(MARKET,
                    flag(p, BUILT) ? "Hand out chocolate samples with Cocoa Bunny."
                            : "Bring 2 planks and talk to Cocoa Bunny just north of Lumbridge market.",
                    COCOA_BUNNY);
        if (s == RETURN)
            return Native950QuestGuide.Target.npc(HOUSE, "Tell the Easter Bunny how the tasting went.", EASTER);
        return null;
    }
}
