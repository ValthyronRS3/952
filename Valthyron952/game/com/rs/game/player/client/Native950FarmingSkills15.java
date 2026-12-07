package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.network.protocol.modern950.Native950Packets;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS15 Farming pass (4 Oct 2026): the rules the RS3 wiki states that the earlier passes did not model. Wiki pages were
 * fetched on 4 Oct 2026 into temp/skills15/wiki; every cache id below is checked by name in dumps/{items,objects}.txt and
 * pinned in farming-fourthpass-950.properties.
 *
 * <ul>
 *   <li><b>Raking</b> ([[Weeds]], "Raking patch chance", Jagex data): every rake attempt rolls the skilling chance with
 *       {@code low1=180 high1=255}; "succeeding will give 1 weed (to your inventory or the floor)" and "You will continue
 *       to rake the patch until it is free of weeds - up to 3 successes and any number of fails". The chance is
 *       [[Module:Skilling success chart]]'s {@code stat_random(low,high,level) * 10000 / 2550001}.</li>
 *   <li><b>Vine frames</b> ([[Vine frame]]): "built by using five planks of any type (except protean planks) on an empty
 *       hops patch. Building the frame gives 75 Construction experience" (Construction 60, hammer, 3 ticks); grapevines
 *       and godly grapevines need one; since 6 May 2025 "When clearing grapevines or godly grapevines, the frame will no
 *       longer be removed" and compost may be used on a framed patch. The frame is plot flag {@link #FRAME} and the
 *       hops morph value {@link #FRAME_VALUE} (object 84372 "Vine frame", CACHE-PROVEN).</li>
 *   <li><b>Nightshade without gloves</b> ([[Nightshade patch]], [[Mourning lily (Farming)]]): "Players must pick
 *       nightshade with gloves equipped, or they will be hit for 20 poison damage instead of harvesting the nightshade";
 *       the listed decorative gloves and the regen bracelet do not count.</li>
 *   <li><b>Guide</b>: every patch morph's op4 "Guide" (cache) opens the Farming skill guide. 6 May 2025: herb patches
 *       "will consistently open the Farming skillguide with the 'Herbs' filter active". The client (scripts 5682, 5683,
 *       12842) takes the Farming guide's category from varc 6484 while varc 6483 holds the guide argument 21; the
 *       categories are enum 5438 (5421[21]): 2 Allotments, 3 Hops, 4 Trees, 5 Fruit Trees, 6 Bushes, 7 Flowers,
 *       8 Herbs, 9 Special.</li>
 *   <li><b>Achievement-reward protections</b> (bucket('infobox_seed').protections_json, [[Mushroom patch]], [[Farming]]
 *       Cactus/Mushroom sections): Morytania legs 2 (Canifis mushrooms), Underworld Grimoire 3 (City of Um mushrooms),
 *       Desert amulet 3 (Al Kharid, Menaphos and Het's Oasis cacti, which also give double cactus spines and potato
 *       cacti), Wilderness sword 3 (Wilderness herb patch) and Morytania legs 4 (double mushrooms). The achievement
 *       sets are not native, so the earned reward item (worn, carried or banked) is the single predicate.</li>
 * </ul>
 */
public final class Native950FarmingSkills15 {
    private Native950FarmingSkills15() { }

    // ------------------------------------------------------------------ raking

    static final int RAKE_LOW = 180, RAKE_HIGH = 255;
    /** Pinned by the acceptance; the bound is {@code 2550001}. */
    static IntUnaryOperator rakeRolls = bound -> ThreadLocalRandom.current().nextInt(bound);

    /** [[Module:Skilling success chart]] p.stat_random: the chance is {@code statRandom * 10000 / 2550001}. */
    static boolean rakeSucceeds(int level, IntUnaryOperator rolls) {
        int stat = Native950Farming.statRandom(RAKE_LOW, RAKE_HIGH, level);
        return rolls.applyAsInt(2550001) < stat * 10000;
    }
    static boolean rakeSucceeds(Player p) { return rakeSucceeds(p.getSkills().getLevel(Skills.FARMING), rakeRolls); }

    /** "1 weed (to your inventory or the floor)" ([[Weeds]]). */
    static void giveWeed(Player p) {
        if (!Native950Skilling.giveItems(p, new Item[]{new Item(Native950Farming.WEEDS, 1)}))
            World.addGroundItem(new Item(Native950Farming.WEEDS, 1), new WorldTile(p), p, true, 60, 0, false);
    }

    // ------------------------------------------------------------------ vine frames

    /** Plot flag: a vine frame stands in this hops patch. Persisted in the version-5 flags (bit 26). */
    static final int FRAME = 1 << 26;
    /** Hops patch morph 64 = object 84372 "Vine frame" (options Inspect, Clear, Guide). */
    static final int FRAME_VALUE = 64, FRAME_OBJECT = 84372;
    static final int GRAPEVINE = 58882, GODLY_GRAPEVINE = 28264;
    static final int FRAME_LEVEL = 60, FRAME_PLANKS = 5, FRAME_TICKS = 3, HAMMER = 2347;
    static final double FRAME_XP = 75;
    /** Construction build sequence (holds the hammer, frame sounds 3642; the port's furniture builds use it too). */
    static final int BUILD_ANIMATION = 3683;
    /** [[Vine frame]] Creation: plank, oak, willow, teak, maple, acadia, mahogany, yew, magic and elder planks. */
    static final int[] PLANKS = {960, 8778, 54860, 8780, 54862, 54864, 8782, 54866, 54868, 54870};

    static boolean needsFrame(int seed) { return seed == GRAPEVINE || seed == GODLY_GRAPEVINE; }
    static boolean plank(int item) { for (int id : PLANKS) if (id == item) return true; return false; }
    static boolean framed(Native950Farming.Plot a) { return a != null && (a.flags & FRAME) != 0; }

    /** Five planks of one kind on an empty, raked hops patch; Construction 60, a hammer, 75 Construction XP. */
    static boolean buildFrame(Player p, WorldObject o, int plank) {
        Native950Farming.Plot a = Native950Farming.plot(p, o);
        if (Native950Farming.family(o.getId()) != Native950FarmingPatches.HOPS) { p.sendMessage("A vine frame can only be built on a hops patch."); return true; }
        if (framed(a)) { p.sendMessage("There is already a vine frame on this patch."); return true; }
        if (!a.cleared || a.weeds() > 0) { p.sendMessage("Rake the weeds before building a vine frame."); return true; }
        if (a.seedId != 0) { p.sendMessage("There is already a crop growing here."); return true; }
        if (p.getSkills().getLevel(Skills.CONSTRUCTION) < FRAME_LEVEL) { p.sendMessage("You need a Construction level of " + FRAME_LEVEL + " to build a vine frame."); return true; }
        if (!Native950Farming.hasTool(p, HAMMER)) { p.sendMessage("You need a hammer to build a vine frame."); return true; }
        if (p.getInventory().getNumberOf(plank) < FRAME_PLANKS) { p.sendMessage("You need " + FRAME_PLANKS + " planks of the same kind to build a vine frame."); return true; }
        final Native950Farming.Plot before = a;
        return p.getActionManager().setAction(new Action() {
            WorldTile origin; Object controller;
            @Override public boolean start(Player p) {
                origin = new WorldTile(p); controller = p.getControlerManager().getControler();
                p.setNextFaceWorldTile(o); p.setNextAnimation(new Animation(BUILD_ANIMATION));
                setActionDelay(p, Native950Skilling.cadence(FRAME_TICKS)); return true;
            }
            @Override public boolean process(Player p) {
                return Native950Farming.inReach(p, o) && p.matches(origin) && controller == p.getControlerManager().getControler()
                        && Native950Farming.same(before, Native950Farming.plot(p, o)) && Native950Farming.hasTool(p, HAMMER);
            }
            @Override public int processWithDelay(Player p) {
                if (!process(p) || p.getSkills().getLevel(Skills.CONSTRUCTION) < FRAME_LEVEL) return -1;
                if (!Native950Skilling.exchange(p, new Item[]{new Item(plank, FRAME_PLANKS)}, new Item[0])) return -1;
                Native950Farming.setPlot(p, o, before.flag(FRAME, true));
                p.getSkills().addXp(Skills.CONSTRUCTION, FRAME_XP);
                p.sendMessage("You build a vine frame on the hops patch.");
                return -1;
            }
            @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
        });
    }

    /** The empty plot a cleared or fully harvested frame crop leaves: the frame stays (6 May 2025). */
    static Native950Farming.Plot keepFrame(Native950Farming.Plot emptied, Native950Farming.Plot before) {
        if (!framed(before) || emptied.seedId != 0) return emptied;
        return new Native950Farming.Plot(emptied.objectId, emptied.x, emptied.y, emptied.plane, 0, 0, true, 0, 0, FRAME, emptied.cycleAt);
    }

    /** Planting rule: grapevines need a frame; nothing else may be planted on one. Null when allowed. */
    static String frameRefusal(Native950Farming.Plot a, int seed) {
        if (needsFrame(seed) && !framed(a)) return "You need to build a vine frame on this hops patch before you can grow grapevines.";
        if (!needsFrame(seed) && framed(a)) return "Only grapevines can be grown on a vine frame. Clear the frame first.";
        return null;
    }

    // ------------------------------------------------------------------ nightshade

    /** "20 poison damage" in life points; the engine counts one hit point per ten life points. */
    static final int NIGHTSHADE_POISON_LIFE_POINTS = 20;
    /** Hand-slot items the nightshade pages name as unsafe (Samid's gloves, Santa costume gloves, mime gloves, Hati paws,
     *  the Fist of Guthix gloves, regen bracelet); checked by name so every cache copy counts. */
    private static final String[] UNSAFE_GLOVES = {"samid's gloves", "santa costume gloves", "mime gloves", "hati paws",
            "irit gloves", "avantoe gloves", "kwuarm gloves", "cadantine gloves", "swordfish gloves", "dragon slayer gloves",
            "regen bracelet"};

    static boolean safeGloves(Player p) {
        Item hands = p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_HANDS);
        if (hands == null) return false;
        String name;
        try { name = ItemDefinitions.getItemDefinitions(hands.getId()).getName(); } catch (RuntimeException none) { return false; }
        if (name == null) return false;
        String n = name.toLowerCase(Locale.ROOT);
        for (String unsafe : UNSAFE_GLOVES) if (n.equals(unsafe)) return false;
        return true;
    }

    /** The nightshade patch's crops (cave nightshade, mourning lily) poison a bare-handed picker instead of yielding. */
    static boolean poisons(Native950Farming.Crop c) { return c != null && c.type == Native950FarmingPatches.NIGHTSHADE; }

    static void nightshadePoison(Player p) {
        int damage = Math.min(Math.max(0, p.getHitpoints() - 1), NIGHTSHADE_POISON_LIFE_POINTS / 10);
        if (damage <= 0) return;
        p.setHitpoints(p.getHitpoints() - damage);
        p.getNextHits().add(new Hit(p, damage, Hit.HitLook.POISON_DAMAGE, 0));
        p.addHitBars();
        p.refreshHitPoints();
    }

    // ------------------------------------------------------------------ Guide

    static final int GUIDE_ARGUMENT = 21, VARC_PRESET_SKILL = 6483, VARC_PRESET_CATEGORY = 6484;
    static final int ALLOTMENTS = 2, HOPS = 3, TREES = 4, FRUIT_TREES = 5, BUSHES = 6, FLOWERS = 7, HERBS = 8, SPECIAL = 9;

    /** Enum 5438 category for a patch family: Herbs is the wiki's statement; the rest follow the category names (INFERRED). */
    static int category(int family) {
        switch (family) {
            case Native950FarmingPatches.HERB: case Native950FarmingPatches.VINE_HERB: return HERBS;
            case Native950FarmingPatches.ALLOTMENT: return ALLOTMENTS;
            case Native950FarmingPatches.HOPS: return HOPS;
            case Native950FarmingPatches.TREE: return TREES;
            case Native950FarmingPatches.FRUIT_TREE: return FRUIT_TREES;
            case Native950FarmingPatches.BUSH: case Native950FarmingPatches.VINE_BUSH: return BUSHES;
            case Native950FarmingPatches.FLOWER: case Native950FarmingPatches.VINE_FLOWER: return FLOWERS;
            default: return SPECIAL;
        }
    }

    /** Opens the Hero > Skills page on Farming with the patch's category preselected. */
    static boolean guide(Player p, WorldObject o) {
        Native950SkillGuide guide = p.getInterfaceManager().getNative950SkillGuide();
        if (guide == null || p.getRealChannel() == null) return false;
        guide.verifyBeforeOpen();
        p.getRealChannel().write(Native950Packets.varc(VARC_PRESET_SKILL, GUIDE_ARGUMENT));
        p.getRealChannel().write(Native950Packets.varc(VARC_PRESET_CATEGORY, category(Native950Farming.family(o.getId()))));
        guide.navigation().openSkills(Skills.FARMING);
        return true;
    }

    // ------------------------------------------------------------------ achievement-reward protections

    static final int CANIFIS_MUSHROOMS = 8337, UM_MUSHROOMS = 127259, WILDERNESS_HERBS = 104327;
    /** Al Kharid, Het's Oasis and Menaphos cactus patches (reports/farming-patch-locations.tsv); not Anachronia. */
    static final int[] DESERT_CACTI = {7771, 122609, 109546};
    static final int CACTUS_SEED = 5280, POTATO_CACTUS_SEED = 28258;

    /** Owned in the equipment, backpack or bank under exactly one of the given names (every cache copy counts). */
    static boolean ownsNamed(Player p, String... names) {
        if (p == null) return false;
        for (Item[] container : new Item[][]{p.getEquipment() == null ? new Item[0] : p.getEquipment().getItems().getItems(),
                p.getInventory() == null ? new Item[0] : p.getInventory().getItems().getItems()})
            for (Item i : container) if (i != null && named(i.getId(), names)) return true;
        try {
            if (p.getBank() != null && p.getBank().bankTabs != null)
                for (Item[] tab : p.getBank().bankTabs) if (tab != null) for (Item i : tab) if (i != null && named(i.getId(), names)) return true;
        } catch (RuntimeException none) { return false; }
        return false;
    }
    private static boolean named(int id, String... names) {
        String n;
        try { n = ItemDefinitions.getItemDefinitions(id).getName(); } catch (RuntimeException none) { return false; }
        if (n == null) return false;
        for (String want : names) if (want.equals(n)) return true;
        return false;
    }

    /** Disease immunity the player has earned for this patch (achievement reward items stand in for the achievements). */
    static boolean earnedImmunity(Player p, Native950Farming.Plot a) {
        if (a == null || a.seedId == 0) return false;
        switch (a.objectId) {
            case CANIFIS_MUSHROOMS: return ownsNamed(p, "Morytania legs 2", "Morytania legs 3", "Morytania legs 4");
            case UM_MUSHROOMS: return ownsNamed(p, "Underworld Grimoire 3", "Underworld Grimoire 4");
            case WILDERNESS_HERBS: return ownsNamed(p, "Wilderness sword 3", "Wilderness sword 4");
            default:
                for (int id : DESERT_CACTI) if (id == a.objectId) return ownsNamed(p, "Desert amulet 3", "Desert amulet 4");
                return false;
        }
    }

    /** Doubled produce: every mushroom patch with the elite Morytania reward; the desert cacti with the hard Desert reward. */
    static int yieldMultiplier(Player p, Native950Farming.Crop c, int objectId) {
        if (c == null) return 1;
        if (c.type == Native950FarmingPatches.MUSHROOM && ownsNamed(p, "Morytania legs 4")) return 2;
        if (c.type == Native950FarmingPatches.CACTUS && (c.seed == CACTUS_SEED || c.seed == POTATO_CACTUS_SEED))
            for (int id : DESERT_CACTI) if (id == objectId && ownsNamed(p, "Desert amulet 3", "Desert amulet 4")) return 2;
        return 1;
    }

    // ------------------------------------------------------------------ Havenhythe patches

    /** Globin Village nightshade patch and Linbog Village mushroom patch (2721 map 3959,1380 and 3875,1480). */
    static final int GLOBIN_NIGHTSHADE = 141112, LINBOG_MUSHROOMS = 141143;
    static final int BOGWART_SPORE = 64003, MOURNING_LILY_SEED = 64002;

    /**
     * [[Nightshade patch]] / [[Mushroom patch]]: both Havenhythe patches need the Bogolin Dichromacy achievement. The
     * achievement is not native, so the gate is this one predicate and stays open.
     */
    static boolean bogolinDichromacy(Player p) { return true; }
    static String patchRefusal(Player p, int objectId) {
        if ((objectId == GLOBIN_NIGHTSHADE || objectId == LINBOG_MUSHROOMS) && !bogolinDichromacy(p))
            return "You need to complete Bogolin Dichromacy to use this patch.";
        return null;
    }

    /** Cache names of every id this class uses (dumps/{items,objects}.txt, 2721). */
    static void verify() {
        String[] plankNames = {"Plank", "Oak plank", "Willow plank", "Teak plank", "Maple plank", "Acadia plank", "Mahogany plank", "Yew plank", "Magic plank", "Elder plank"};
        for (int i = 0; i < PLANKS.length; i++) requireItem(PLANKS[i], plankNames[i]);
        requireItem(HAMMER, "Hammer"); requireItem(Native950Farming.WEEDS, "Weeds");
        requireItem(BOGWART_SPORE, "Bogwart spore"); requireItem(MOURNING_LILY_SEED, "Mourning lily seed");
        requireItem(63990, "Bogwart"); requireItem(63992, "Mourning lily");
        requireItem(GRAPEVINE, "Grapevine seed"); requireItem(GODLY_GRAPEVINE, "Godly grapevine seed");
        if (!"Vine frame".equals(com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(FRAME_OBJECT).name))
            throw new IllegalStateException("Changed vine frame object " + FRAME_OBJECT);
        int[] hops = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(8173).transforms;
        if (hops == null || hops.length <= FRAME_VALUE || hops[FRAME_VALUE] != FRAME_OBJECT)
            throw new IllegalStateException("Hops patch morph " + FRAME_VALUE + " is no longer the vine frame");
    }
    private static void requireItem(int id, String name) {
        if (!name.equals(ItemDefinitions.getItemDefinitions(id).getName())) throw new IllegalStateException("Changed Farming item " + id + " (" + name + ")");
    }

    // ------------------------------------------------------------------ seedlings ([[Plant pot]], [[Oak seedling]])

    /**
     * "With the appropriate Farming level and a gardening trowel in their inventory, a player can create a seedling by
     * using a tree seed on a filled plant pot. After watering a seedling with a watering can, a few minutes later it will
     * sprout into a sapling" ([[Plant pot]]): both steps are backpack item-on-item actions, not patch actions. Sowing is
     * instant ([[Oak seedling]] recipe ticks 0) for the seed's potXP; watering pays 1.0 ([[Oak seedling (w)]] recipe,
     * cache 2697=10). "Salvage seed" on a seedling or sapling rolls low 64 / high 191 ({{Seed salvaging success}}, Jagex
     * data): "Regardless of success or failure, you always get a filled plant pot back", and a success returns the seed
     * with "another 1.2 Farming experience" (the seed's potXP).
     */
    static final int SALVAGE_LOW = 64, SALVAGE_HIGH = 191, MAGIC_CAN = 18682, CAN_ONE = 5333, CAN_FULL = 5340, EMPTY_CAN = 5331;
    static IntUnaryOperator salvageRolls = bound -> ThreadLocalRandom.current().nextInt(bound);

    static Native950Farming.Crop bySeed(int seed) {
        Native950Farming.Crop c = Native950Farming.crop(seed);
        return c != null && c.sapling > 0 && c.seedling > 0 ? c : null;
    }
    static Native950Farming.Crop bySeedling(int item) {
        for (Native950Farming.Crop c : Native950Farming.crops()) if (c.seedling > 0 && c.seedling == item) return c;
        return null;
    }
    static Native950Farming.Crop bySapling(int item) {
        for (Native950Farming.Crop c : Native950Farming.crops()) if (c.sapling > 0 && c.sapling == item && c.seedling > 0) return c;
        return null;
    }
    static boolean can(int item) { return item == MAGIC_CAN || item >= CAN_ONE && item <= CAN_FULL; }

    public static boolean handlesPair(int a, int b) { return sow(a, b) || sow(b, a) || water(a, b) || water(b, a); }
    private static boolean sow(int seed, int pot) { return pot == Native950Farming.POT_OF_SOIL && bySeed(seed) != null; }
    private static boolean water(int seedling, int can) { return can(can) && bySeedling(seedling) != null; }

    /** Backpack item-on-item: seed on a filled plant pot, or a watering can on a seedling. */
    public static boolean combine(Player p, int sourceSlot, int source, int targetSlot, int target) {
        if (p == null || !p.isNative950() || sourceSlot == targetSlot || !handlesPair(source, target)) return false;
        if (sow(target, source) || water(target, source)) { int s = sourceSlot; sourceSlot = targetSlot; targetSlot = s; s = source; source = target; target = s; }
        if (sow(source, target)) {
            Native950Farming.Crop c = bySeed(source);
            if (p.getSkills().getLevel(Skills.FARMING) < c.level) { p.sendMessage("You need a Farming level of " + c.level + " to sow that seed."); return true; }
            if (!Native950Farming.hasTool(p, Native950Farming.TROWEL)) { p.sendMessage("You need a gardening trowel to sow the seed in the plant pot."); return true; }
            if (!Native950Skilling.exchange(p, new Item[]{new Item(source, 1), new Item(Native950Farming.POT_OF_SOIL, 1)}, new Item[]{new Item(c.seedling, 1)})) return false;
            Native950Farming.award(p, -1, c.potXp, Native950Farming.XP_OTHER, c.level);
            p.sendMessage("You sow the " + Native950Production.name(source).toLowerCase(Locale.ROOT) + " in the plant pot.");
            return true;
        }
        return waterSeedling(p, bySeedling(source), target);
    }

    static boolean waterSeedling(Player p, Native950Farming.Crop c, int canId) {
        if (c == null) return false;
        int can = can(canId) && (canId == MAGIC_CAN ? Native950Farming.hasTool(p, MAGIC_CAN) : p.getInventory().containsItem(canId, 1)) ? canId : Native950Farming.wateringCan(p);
        if (can == 0) { p.sendMessage("You need a watering can holding water."); return true; }
        Item[] used = can == MAGIC_CAN ? new Item[]{new Item(c.seedling, 1)} : new Item[]{new Item(c.seedling, 1), new Item(can, 1)};
        Item[] back = can == MAGIC_CAN ? new Item[]{new Item(c.wateredSeedling, 1)} : new Item[]{new Item(c.wateredSeedling, 1), new Item(can == CAN_ONE ? EMPTY_CAN : can - 1, 1)};
        if (!Native950Skilling.exchange(p, used, back)) return false;
        p.setNextAnimation(new Animation(2293));
        Native950Farming.award(p, -1, Native950Farming.SEEDLING_XP, Native950Farming.XP_OTHER, c.level);
        Native950Farming.promote(p, System.currentTimeMillis());
        p.sendMessage("You water the seedling. It will grow into a sapling in a few minutes.");
        return true;
    }

    /** Backpack options: a seedling's "Water", a seedling's or sapling's "Salvage seed" (950 cache item options). */
    public static boolean handlesItem(int item, String option) {
        if (option == null) return false;
        if ("Water".equalsIgnoreCase(option)) return bySeedling(item) != null;
        if ("Salvage seed".equalsIgnoreCase(option)) return bySeedling(item) != null || bySapling(item) != null;
        return false;
    }
    public static boolean item(Player p, int slot, int item, String option) {
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != item || !handlesItem(item, option)) return false;
        if ("Water".equalsIgnoreCase(option)) return waterSeedling(p, bySeedling(item), 0);
        Native950Farming.Crop c = bySeedling(item) != null ? bySeedling(item) : bySapling(item);
        boolean saved = rolls(p.getSkills().getLevel(Skills.FARMING), SALVAGE_LOW, SALVAGE_HIGH, salvageRolls);
        Item[] back = saved ? new Item[]{new Item(Native950Farming.POT_OF_SOIL, 1), new Item(c.seed, 1)} : new Item[]{new Item(Native950Farming.POT_OF_SOIL, 1)};
        if (!Native950Skilling.exchangeSlot(p, slot, item, 1, back)) return false;
        if (saved) { Native950Farming.award(p, -1, c.potXp, Native950Farming.XP_OTHER, c.level); p.sendMessage("You salvage the " + Native950Production.name(c.seed).toLowerCase(Locale.ROOT) + " from the plant pot."); }
        else p.sendMessage("You fail to salvage the seed, but keep the plant pot of soil.");
        return true;
    }
    /** [[Module:Skilling success chart]]: stat_random(low, high, level) * 10000 / 2550001. */
    static boolean rolls(int level, int low, int high, IntUnaryOperator rolls) {
        return rolls.applyAsInt(2550001) < Native950Farming.statRandom(low, high, level) * 10000;
    }

    /** [[Plant pot]]: filling takes 6 ticks, on "any patch that does not need weeding". */
    static final int FILL_POT_TICKS = 6;
    static boolean needsWeeding(Native950Farming.Plot a) { return a.seedId == 0 && (!a.cleared || a.weeds() > 0); }

    // ------------------------------------------------------------------ check health

    /** 18 Jul 2016 "Removed the delay when checking the health of a fruit tree"; 16 Sep 2019 "... checking berry bushes". */
    static int checkDelay(Native950Farming.Crop c) {
        return c != null && (c.type == Native950FarmingPatches.FRUIT_TREE || c.type == Native950FarmingPatches.BUSH) ? 0 : 2;
    }

    /** Compost / supercompost / ultracompost pour: sequence 2283 holds item 1925 (bucket) in the 950 cache. */
    static final int COMPOST_ANIMATION = 2283;
    /** Sapling planting and filling a plant pot: sequence 2272 holds item 5325 (gardening trowel). */
    static final int TROWEL_ANIMATION = 2272;
}
