package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.Animation;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The port workshop (RS3 wiki "Player-owned port/Rewards", "Workshop (player-owned port)", "Anvil (player-owned port)",
 * "Workbench (player-owned port)", "Scrimshaw Crafter", "Cooking Station", "Eastern scroll", "Ports Reward Shop",
 * "Tetsu equipment", "Death Lotus equipment", "Seasinger's equipment", fetched 27-28 Sep 2026).
 *
 * <p><b>Products come from the client's own Make-X menus</b> (BIG8 pass 2): every station opens the 950 production
 * interface (1370/1371, {@link Native950PortMakeX}) on its root enum, exactly the categories the client lists:
 * anvil root 7113 (names 7114: tradeable/untradeable melee gear = categories 7115/7116), workbench root 6675 (names
 * 6676: 6677/6678 magic, 6679/7112 ranged, 8331/8332 misc, 8330 thrown), scrimshaw crafter root 5773 (names 5774:
 * 5775/5776), cooking station category 6674 (soups) and the weapon upgrade kits' "Upgrade" option category 13988
 * (elite tetsu/seasinger weapons and elite darts). That is 71 products; pass 1 hand-listed 64 and missed the
 * memory-crushing/energy-gathering scrimshaws, the three superior scrimshaws of sacrifice/aggression/corruption and the
 * six superior gloves/boots.
 *
 * <p><b>Recipes are the product's own production params</b>: 2645 level, 2640 skill (enum 681), 2697 XP x10 per item,
 * 2653 items made per action (the 25 darts), 2698/2699 a second skill's XP (the elite weapons' 5,000 Crafting, the
 * tetsu/seasinger weapons' too), 2655.. inputs with 2665.. counts, 2989 the item actually given, 2646 the unlock:
 * an eastern scroll (enum 603 row: all four pieces from scroll voyages), a Ports Reward Shop scroll bought from Boni
 * (codes 149..156) or a Daemonheim Rewards scroll (codes 175..177, the superior scrimshaws of sacrifice etc.). The
 * port trade goods (items 26317.. in the params) are taken from the port's store, as the client's own Make-X script
 * 7115 counts them from the trade-good varbits; every other input comes from the backpack.
 *
 * <p>Rules (wiki): a refitted workshop or better is needed at the stations (the upgrade kits work anywhere); boosts do
 * not count; the workshop adds 5/10/15/20% XP to these items; one action takes 3 ticks (5 for the reefwalker's cape
 * and leviathan ring, wiki "ticks"). <b>Repairs</b>: superior armour and the tetsu/seasinger weapons used on the anvil
 * (tetsu) or workbench (Death Lotus, seasinger) are repaired for half their production trade goods, scaled by the
 * charge lost (wiki repair tables: superior tetsu helm 20 plate, katana 50 plate + 25 pearls). APPROXIMATIONS: the
 * elite weapons' trade-good repair cost is not published ("Need repair costs") and uses the base weapon's; the station
 * animations are the ordinary anvil (22143), crafting table (25594) and range (897) ones.
 */
public final class Native950PortWorkshop {
    private Native950PortWorkshop() { }

    public static final int ANVIL = 1, WORKBENCH = 2, SCRIMSHAW = 3, COOKING = 4, KIT = 5;
    public static final int[] ANVILS = {81724, 81725, 81726, 81727}, WORKBENCHES = {81751, 81752, 81753, 81754},
            CRAFTERS = {81728, 81729, 81730, 81731}, STOVES = {81736, 81737, 81738, 81739, 81740, 81741, 81742, 81743},
            BANK_BOXES = {81756, 81757, 81758, 81759};
    /** Weapon upgrade kits with the "Upgrade" option: Tetsu sword upgrade kit, Seasinger weapon upgrade kit, Death lotus extract. */
    public static final int[] KITS = {43071, 43073, 43070};
    /** Trade good items (production inputs) by port trade good index 1..7. */
    public static final int[] GOOD_ITEMS = {0, 26317, 26320, 26318, 26319, 26321, 30566, 30567};

    /** One station's Make-X menu: root and names enums (-1 = a single category) and the categories in root order. */
    public static final class Menu {
        public final int station, root, names; public final int[] categories; public final String title;
        Menu(int station, int root, int names, String title, int... categories) { this.station = station; this.root = root; this.names = names; this.title = title; this.categories = categories; }
    }
    static final Menu[] MENUS = {null,
        new Menu(ANVIL, 7113, 7114, "Anvil", 7115, 7116),
        new Menu(WORKBENCH, 6675, 6676, "Workbench", 6677, 6678, 6679, 7112, 8331, 8332, 8330),
        new Menu(SCRIMSHAW, 5773, 5774, "Scrimshaw Crafter", 5775, 5776),
        new Menu(COOKING, -1, -1, "Cooking Station", 6674),
        new Menu(KIT, -1, -1, "Upgrade", 13988)};
    public static Menu menu(int station) { return station >= 1 && station < MENUS.length ? MENUS[station] : null; }

    /** Unlock kinds of param 2646. */
    public static final int NONE = 0, SCROLL = 1, BONI = 2, DAEMONHEIM = 3;
    static final String[] BONI_NAMES = {"seasinger boots", "seasinger gloves", "tetsu boots", "tetsu gloves", "Death Lotus boots",
            "Death Lotus gloves", "memory-crushing scrimshaw", "energy-gathering scrimshaw"};
    static final String[] DG_NAMES = {"scrimshaw of sacrifice+", "scrimshaw of aggression+", "scrimshaw of corruption+"};

    public static final class Recipe {
        public final int product, give, amount, level, skill, secondSkill, station, ticks, animation, unlockKind, unlock, category;
        public final double xp, secondXp;
        public final int[] inputs, counts; public final String name;
        Recipe(int product, int category, int station, ItemDefinitions d) {
            this.product = product; this.category = category; this.station = station; name = d.getName();
            int made = intParam(d, 2989); give = made > 0 ? made : product;
            int batch = intParam(d, 2653); amount = batch > 0 ? batch : 1;
            level = intParam(d, 2645);
            skill = skillOf(intParam(d, 2640));
            xp = intParam(d, 2697) / 10.0 * amount;
            int second = intParam(d, 2698);
            secondSkill = second > 0 ? skillOf(second) : -1;
            secondXp = second > 0 ? intParam(d, 2699) / 10.0 * amount : 0;
            int code = intParam(d, 2646);
            int[] u = unlockOf(code); unlockKind = u[0]; unlock = u[1];
            ticks = product == 30568 || product == 30571 || product == 30576 || product == 30579 ? 5 : 3;
            animation = station == ANVIL ? 22143 : station == COOKING ? 897 : 25594;
            List<Integer> in = new ArrayList<>(), n = new ArrayList<>();
            for (int k = 0; k < 10; k++) {
                Object item = d.clientScriptData.get(2655 + k), count = d.clientScriptData.get(2665 + k);
                if (!(item instanceof Integer)) continue;
                in.add((Integer) item); n.add(count instanceof Integer ? (Integer) count : 1);
            }
            inputs = new int[in.size()]; counts = new int[n.size()];
            for (int i = 0; i < inputs.length; i++) { inputs[i] = in.get(i); counts[i] = n.get(i); }
        }
        /** The eastern scroll row (enum 603) this recipe needs, 0 when it needs none or another unlock. */
        public int scroll() { return unlockKind == SCROLL ? unlock : 0; }
        @Override public String toString() { return product + ":" + name; }
    }
    static int intParam(ItemDefinitions d, int key) { Object v = d.clientScriptData == null ? null : d.clientScriptData.get(key); return v instanceof Integer ? (Integer) v : 0; }
    /** Param 2640 is the cache's one-based skill value; enum 681 maps it to the skill id. */
    static int skillOf(int oneBased) {
        if (oneBased < 1) return Skills.CRAFTING;
        RS3ClientScriptMap m = RS3ClientScriptMap.getMap(681);
        return m == null ? Skills.CRAFTING : m.getIntValue(oneBased);
    }
    /** Param 2646 production code -> {kind, index}: eastern scroll row of enum 603 (1..34), a Boni scroll bit, a
     *  Daemonheim scroll bit, or none. */
    static int[] unlockOf(int code) {
        if (code >= 51 && code <= 60) return new int[]{SCROLL, code - 50};
        if (code >= 149 && code <= 156) return new int[]{BONI, code - 149};
        if (code >= 175 && code <= 177) return new int[]{DAEMONHEIM, code - 175};
        switch (code) {
            case 62: return new int[]{SCROLL, 12}; case 63: return new int[]{SCROLL, 13}; case 64: return new int[]{SCROLL, 14}; case 65: return new int[]{SCROLL, 15};
            case 67: return new int[]{SCROLL, 18}; case 68: return new int[]{SCROLL, 19}; case 69: return new int[]{SCROLL, 20};
            case 70: return new int[]{SCROLL, 23}; case 71: return new int[]{SCROLL, 24}; case 72: return new int[]{SCROLL, 25};
            case 88: return new int[]{SCROLL, 28}; case 89: return new int[]{SCROLL, 29}; case 90: return new int[]{SCROLL, 30};
            case 127: return new int[]{SCROLL, 31}; case 126: return new int[]{SCROLL, 32}; case 128: return new int[]{SCROLL, 33}; case 129: return new int[]{SCROLL, 34};
            default: return new int[]{NONE, 0};
        }
    }

    private static volatile List<Recipe> recipes;
    /** Every product of every station menu, in menu order. */
    public static List<Recipe> recipes() {
        List<Recipe> r = recipes;
        if (r == null) synchronized (Native950PortWorkshop.class) {
            if ((r = recipes) == null) {
                List<Recipe> out = new ArrayList<>();
                for (int station = 1; station < MENUS.length; station++) for (int category : MENUS[station].categories)
                    for (int product : categoryProducts(category)) {
                        ItemDefinitions d = ItemDefinitions.getItemDefinitions(product);
                        if (d != null && d.clientScriptData != null && intParam(d, 2645) > 0) out.add(new Recipe(product, category, station, d));
                    }
                recipes = r = Collections.unmodifiableList(out);
            }
        }
        return r;
    }
    /** The display items of a Make-X category enum, in the order the client numbers them. */
    static int[] categoryProducts(int category) {
        RS3ClientScriptMap m = RS3ClientScriptMap.getMap(category);
        if (m == null || m.getValues() == null) return new int[0];
        Map<Long, Object> sorted = new java.util.TreeMap<>(m.getValues());
        List<Integer> ids = new ArrayList<>();
        for (Object v : sorted.values()) if (v instanceof Integer && (Integer) v > 0) ids.add((Integer) v);
        int[] out = new int[ids.size()]; for (int i = 0; i < out.length; i++) out[i] = ids.get(i); return out;
    }
    public static List<Recipe> recipes(int station) { List<Recipe> out = new ArrayList<>(); for (Recipe r : recipes()) if (r.station == station) out.add(r); return out; }
    public static Recipe recipe(int product) { for (Recipe r : recipes()) if (r.product == product) return r; return null; }

    /** Scroll names (enum 603 text before the first line break). */
    public static String scrollName(int scroll) {
        Object v = RS3ClientScriptMap.getMap(603).getValue(scroll);
        if (v == null) return "eastern";
        String s = String.valueOf(v); int br = s.indexOf("<br>");
        return br > 0 ? s.substring(0, br) : s;
    }
    public static boolean scrollComplete(Native950PortState s, int scroll) { return scroll <= 0 || scroll < s.scrollPieces.length && s.scrollPieces[scroll] >= 4; }
    /** True when this recipe's unlock (eastern scroll, Boni scroll or Daemonheim scroll) is complete. */
    public static boolean unlocked(Native950PortState s, Recipe r) {
        switch (r.unlockKind) {
            case SCROLL: return scrollComplete(s, r.unlock);
            case BONI: return (s.boniScrolls & 1 << r.unlock) != 0;
            case DAEMONHEIM: return (s.dgScrolls & 1 << r.unlock) != 0;
            default: return true;
        }
    }
    static String lockedText(Recipe r) {
        switch (r.unlockKind) {
            case SCROLL: return "You need all four pieces of the " + scrollName(r.unlock) + " scroll to make this.";
            case BONI: return "You need to buy the " + BONI_NAMES[r.unlock] + " scroll from Boni's Ports Reward Shop on Waiko to make this.";
            case DAEMONHEIM: return "You need to unlock the " + DG_NAMES[r.unlock] + " scroll from the Daemonheim Rewards shop to make this.";
            default: return "You cannot make that yet.";
        }
    }
    /** Called by the Daemonheim Rewards shop when it sells a superior scrimshaw scroll (code 175..177 - 175). */
    public static void unlockDaemonheimScroll(Player p, int index) {
        if (index < 0 || index >= DG_NAMES.length) return;
        Native950PortState s = Native950Port.port(p); s.dgScrolls |= 1 << index; Native950Port.save(p);
    }

    public static int stationOf(int objectId) {
        for (int id : ANVILS) if (id == objectId) return ANVIL;
        for (int id : WORKBENCHES) if (id == objectId) return WORKBENCH;
        for (int id : CRAFTERS) if (id == objectId) return SCRIMSHAW;
        for (int id : STOVES) if (id == objectId) return COOKING;
        return 0;
    }
    public static boolean isBankBox(int objectId) { for (int id : BANK_BOXES) if (id == objectId) return true; return false; }
    public static int kitIndex(int item) { for (int i = 0; i < KITS.length; i++) if (KITS[i] == item) return i; return -1; }
    static int goodIndex(int item) { for (int i = 1; i < GOOD_ITEMS.length; i++) if (GOOD_ITEMS[i] == item) return i; return 0; }
    static int workshopPercent(int level) { return level <= 0 ? 0 : Math.min(20, level * 5); }

    /** How many of an input the player holds: the port store for a trade good, else the backpack. */
    static long held(Player p, Native950PortState s, int item) {
        int good = goodIndex(item);
        return good > 0 ? s.goods[good] : p.getInventory().getAmountOf(item);
    }
    /** Actions the player's materials allow (0..60, the Make-X bar's range). */
    public static int maximum(Player p, Recipe r) {
        if (p == null || r == null) return 0;
        Native950PortState s = Native950Port.port(p);
        long most = 60;
        for (int i = 0; i < r.inputs.length; i++) most = Math.min(most, held(p, s, r.inputs[i]) / Math.max(1, r.counts[i]));
        return (int) Math.max(0, most);
    }

    /** Why this recipe cannot be made now (null = it can). {@code atStation} false for the upgrade kits. */
    public static String cannotMake(Player p, Native950PortState s, Recipe r) {
        if (r.station != KIT && s.buildings[Native950PortState.B_WORKSHOP] < 1) return "You need to build a refitted workshop first.";
        if (!unlocked(s, r)) return lockedText(r);
        if (p.getSkills().getLevelForXp(r.skill) < r.level) return "You need level " + r.level + " " + Skills.SKILL_NAME[r.skill] + " to make this. Boosts will not work.";
        for (int i = 0; i < r.inputs.length; i++) {
            int good = goodIndex(r.inputs[i]);
            if (good > 0) { if (s.goods[good] < r.counts[i]) return "You need " + r.counts[i] + " " + Native950PortData.GOODS_NAMES[good].toLowerCase() + " to make this."; }
            else {
                if (p.getInventory().getAmountOf(r.inputs[i]) < r.counts[i]) return "You need " + r.counts[i] + " x " + ItemDefinitions.getItemDefinitions(r.inputs[i]).getName() + " to make this.";
                if (!plain(p, r.inputs[i])) return "The " + ItemDefinitions.getItemDefinitions(r.inputs[i]).getName() + " must be fully repaired and unaugmented to be upgraded.";
            }
        }
        if (!roomFor(p, r)) return "You need a free backpack slot.";
        return null;
    }
    /** Every backpack copy of {@code item} is a plain item (no charges used, no augmentation). */
    static boolean plain(Player p, int item) {
        for (Item it : p.getInventory().getItems().getItems())
            if (it != null && it.getId() == item && (it.getAttributes() != null || it.getCharges() != 0 || it.getInventionData() != null)) return false;
        return true;
    }
    /** A slot for the product: a free slot, the stack it joins, or a backpack input the action uses up. */
    static boolean roomFor(Player p, Recipe r) {
        ItemDefinitions out = ItemDefinitions.getItemDefinitions(r.give);
        if (out.isStackable() && p.getInventory().containsItem(r.give, 1)) return true;
        if (p.getInventory().getFreeSlots() > 0) return true;
        for (int i = 0; i < r.inputs.length; i++) {
            if (goodIndex(r.inputs[i]) > 0) continue;
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(r.inputs[i]);
            if (!d.isStackable() || p.getInventory().getAmountOf(r.inputs[i]) == r.counts[i]) return true;
        }
        return false;
    }

    /** One action: inputs out, product in, experience (+ the workshop's percentage). Returns null or the refusal. */
    public static String makeOnce(Player p, Recipe r) {
        Native950PortState s = Native950Port.port(p);
        String why = cannotMake(p, s, r);
        if (why != null) return why;
        byte[] before = s.encode();
        List<Item> consumed = new ArrayList<>();
        for (int i = 0; i < r.inputs.length; i++) {
            if (goodIndex(r.inputs[i]) == 0) consumed.add(new Item(r.inputs[i], r.counts[i]));
        }
        // Commit inventory before spending trade goods; callbacks cannot change the port state,
        // consume an upgrade item or refuse the output and still buy experience/achievement credit.
        if (!Native950QuestExchange.exchange(p, consumed.toArray(new Item[consumed.size()]),
                new Item[]{new Item(r.give, r.amount)}, () -> r.product,
                () -> Native950Port.port(p) == s && java.util.Arrays.equals(before, s.encode()) && cannotMake(p,s,r) == null,
                () -> { for (int i=0;i<r.inputs.length;i++) { int good=goodIndex(r.inputs[i]); if(good>0)s.goods[good]-=r.counts[i]; } }))
            return "Your materials changed or the item could not be made. Please try again.";
        double boost = (100 + workshopPercent(r.station == KIT ? 0 : s.buildings[Native950PortState.B_WORKSHOP])) / 100.0;
        p.getSkills().addXp(r.skill, r.xp * boost);
        if (r.secondSkill >= 0 && r.secondXp > 0) p.getSkills().addXp(r.secondSkill, r.secondXp * boost);
        Native950Port.save(p);
        Native950AchievementPorts.made(p,r.give);
        return null;
    }
    /** Pass-1 entry point kept for callers and tests: one action of {@code product}. */
    public static String make(Player p, int product) {
        Recipe r = recipe(product);
        return r == null ? "You cannot make that here." : makeOnce(p, r);
    }

    /** The Make-X loop: one action per {@link Recipe#ticks} ticks until {@code count} are made or something runs out. */
    static final class MakeAction extends Action {
        final Recipe recipe; int remaining; boolean reported;
        MakeAction(Recipe recipe, int count) { this.recipe = recipe; this.remaining = Math.max(1, Math.min(60, count)); }
        @Override public boolean start(Player p) {
            String why = cannotMake(p, Native950Port.port(p), recipe);
            if (why != null) { p.sendMessage(why); return false; }
            setActionDelay(p, 1); return true;
        }
        @Override public boolean process(Player p) { return remaining > 0; }
        @Override public int processWithDelay(Player p) {
            if (remaining <= 0) return -1;
            String why = makeOnce(p, recipe);
            if (why != null) { if (!reported) { p.sendMessage(why); reported = true; } return -1; }
            remaining--;
            p.sendMessage("You make " + (recipe.amount > 1 ? recipe.amount + " x " : "a ") + ItemDefinitions.getItemDefinitions(recipe.give).getName() + ".", true);
            if (recipe.animation >= 0) p.setNextAnimation(new Animation(recipe.animation));
            Native950PortUi.refreshVars(p);
            return remaining > 0 ? Native950Skilling.cadence(recipe.ticks) : -1;
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }
    static void start(Player p, Recipe r, int count) { p.getActionManager().setAction(new MakeAction(r, count)); }

    // ------------------------------------------------------------------ repairs

    /** Superior armour and the tetsu/seasinger weapons repaired with trade goods: original item -> {station, good, count, good2, count2}
     *  (half the production goods, wiki repair tables). */
    static final Map<Integer, int[]> REPAIRS = repairs();
    private static Map<Integer, int[]> repairs() {
        Map<Integer, int[]> m = new LinkedHashMap<>();
        int plate = 2, lacquer = 4, chi = 5, pearls = 6, koi = 7;
        // Superior tetsu (anvil): helm 20, body 50, legs 30, kote 10, kogake 10 plate.
        m.put(26322, new int[]{ANVIL, plate, 20, 0, 0}); m.put(26323, new int[]{ANVIL, plate, 50, 0, 0}); m.put(26324, new int[]{ANVIL, plate, 30, 0, 0});
        m.put(38812, new int[]{ANVIL, plate, 10, 0, 0}); m.put(38806, new int[]{ANVIL, plate, 10, 0, 0});
        // Superior Death Lotus (workbench): hood 20, chest 50, chaps 30, tekoh 10, tabi 10 lacquer.
        m.put(26352, new int[]{WORKBENCH, lacquer, 20, 0, 0}); m.put(26353, new int[]{WORKBENCH, lacquer, 50, 0, 0}); m.put(26354, new int[]{WORKBENCH, lacquer, 30, 0, 0});
        m.put(38813, new int[]{WORKBENCH, lacquer, 10, 0, 0}); m.put(38807, new int[]{WORKBENCH, lacquer, 10, 0, 0});
        // Superior seasinger (workbench): hood 20, top 50, bottom 30, aonori 10, asari 10 chi.
        m.put(26334, new int[]{WORKBENCH, chi, 20, 0, 0}); m.put(26335, new int[]{WORKBENCH, chi, 50, 0, 0}); m.put(26336, new int[]{WORKBENCH, chi, 30, 0, 0});
        m.put(38811, new int[]{WORKBENCH, chi, 10, 0, 0}); m.put(38805, new int[]{WORKBENCH, chi, 10, 0, 0});
        // Weapons: katana 50 plate + 25 pearls, wakizashi 25 plate + 12 pearls (wiki); kiba/makigai half their cache
        // production goods likewise (100 chi + 50 koi scales / 50 chi + 25 koi scales -> 50 + 25 / 25 + 12).
        m.put(33879, new int[]{ANVIL, plate, 50, pearls, 25}); m.put(33882, new int[]{ANVIL, plate, 25, pearls, 12});
        m.put(33886, new int[]{WORKBENCH, chi, 50, koi, 25}); m.put(33889, new int[]{WORKBENCH, chi, 25, koi, 12});
        // APPROXIMATION (costs unpublished): the elite weapons as their base weapon.
        m.put(43075, m.get(33879)); m.put(43078, m.get(33882)); m.put(43081, m.get(33886)); m.put(43084, m.get(33889));
        return Collections.unmodifiableMap(m);
    }
    /** The original (repaired) id of a repairable item, or -1. */
    static int repairOriginal(int itemId) {
        if (REPAIRS.containsKey(itemId)) return itemId;
        Integer[] data = ItemDefinitions.getItemDefinitions(itemId).getRepairData();
        if (data != null && data.length > 0 && REPAIRS.containsKey(data[0])) return data[0];
        // Worn/broken ids that the degrade table does not list: the base id by name.
        String name = ItemDefinitions.getItemDefinitions(itemId).getName();
        if (name == null) return -1;
        String base = name.replace(" (broken)", "");
        for (int id : REPAIRS.keySet()) if (base.equals(ItemDefinitions.getItemDefinitions(id).getName()) && Math.abs(id - itemId) <= 12) return id;
        return -1;
    }
    public static boolean repairable(int itemId, int station) { int o = repairOriginal(itemId); return o > 0 && REPAIRS.get(o)[0] == station; }
    /** Fraction of the item's charges used (1 = broken). */
    static double wear(Player p, Item item, int original) {
        ItemDefinitions od = ItemDefinitions.getItemDefinitions(original);
        String name = item.getName() == null ? "" : item.getName().toLowerCase();
        if (name.contains("broken")) return 1;
        int max = od.getMaxCharges();
        if (max <= 0) return item.getId() == original ? 0 : 1;
        int left = item.getChargesData() == null ? max : item.getChargesData().getChargesLeft();
        return Math.max(0, Math.min(1, 1 - (double) left / max));
    }
    /** Repairs the item in backpack slot {@code slot} with trade goods at {@code station}; returns the message. */
    public static String repair(Player p, int slot, int station) {
        Native950PortState s = Native950Port.port(p);
        Item item = p.getInventory().getItem(slot);
        if (item == null) return "You have nothing to repair.";
        int original = repairOriginal(item.getId());
        if (original < 0) return "You cannot repair that here.";
        int[] cost = REPAIRS.get(original);
        if (cost[0] != station) return "That is repaired at the port's " + (cost[0] == ANVIL ? "anvil" : "workbench") + ".";
        if (s.buildings[Native950PortState.B_WORKSHOP] < 1) return "You need to build a refitted workshop first.";
        double wear = wear(p, item, original);
        int need1 = (int) Math.ceil(cost[2] * wear), need2 = cost[3] > 0 ? (int) Math.ceil(cost[4] * wear) : 0;
        if (need1 <= 0 && need2 <= 0) {
            if (item.getId() != original || item.getChargesData() != null) { item.setId(original); item.setChargesData(null); p.getInventory().refresh(slot); }
            return "Your " + ItemDefinitions.getItemDefinitions(original).getName() + " does not need repairing.";
        }
        if (s.goods[cost[1]] < need1 || cost[3] > 0 && s.goods[cost[3]] < need2)
            return "You need " + need1 + " " + Native950PortData.GOODS_NAMES[cost[1]].toLowerCase() + (need2 > 0 ? " and " + need2 + " " + Native950PortData.GOODS_NAMES[cost[3]].toLowerCase() : "") + " to repair that.";
        s.goods[cost[1]] -= need1; if (cost[3] > 0) s.goods[cost[3]] -= need2;
        item.setId(original); item.setChargesData(null); p.getInventory().refresh(slot);
        Native950Port.save(p);
        Native950PortUi.refreshVars(p);
        return "You repair your " + ItemDefinitions.getItemDefinitions(original).getName() + " with " + need1 + " " + Native950PortData.GOODS_NAMES[cost[1]].toLowerCase()
                + (need2 > 0 ? " and " + need2 + " " + Native950PortData.GOODS_NAMES[cost[3]].toLowerCase() : "") + ".";
    }

    /** Checks the cache still says what the workshop assumes (menus, a few recipes). */
    public static void verifyCacheBindings() {
        RS3ClientScriptMap anvil = RS3ClientScriptMap.getMap(7113), names = RS3ClientScriptMap.getMap(7114);
        if (anvil == null || anvil.getIntValue(0) != 7115 || anvil.getIntValue(1) != 7116 || names == null || !"Tradeable Melee Gear".equals(names.getStringValue(0)))
            throw new IllegalStateException("Ports anvil Make-X enums 7113/7114 changed");
        RS3ClientScriptMap bench = RS3ClientScriptMap.getMap(6675);
        if (bench == null || bench.getSize() != 7 || bench.getIntValue(0) != 6677 || bench.getIntValue(6) != 8330) throw new IllegalStateException("Ports workbench Make-X enum 6675 changed");
        RS3ClientScriptMap crafter = RS3ClientScriptMap.getMap(5773);
        if (crafter == null || crafter.getIntValue(0) != 5775 || crafter.getIntValue(1) != 5776) throw new IllegalStateException("Ports scrimshaw Make-X enum 5773 changed");
        Recipe kote = recipe(38812), helm = recipe(26325), dart = recipe(30574);
        if (kote == null || kote.unlockKind != BONI || kote.unlock != 3 || kote.counts[0] != 20 || kote.skill != Skills.SMITHING)
            throw new IllegalStateException("Ports superior tetsu kote recipe changed");
        if (helm == null || helm.scroll() != 13 || helm.counts[0] != 30 || dart == null || dart.amount != 25 || dart.xp != 250)
            throw new IllegalStateException("Ports workshop recipes changed");
    }
}
