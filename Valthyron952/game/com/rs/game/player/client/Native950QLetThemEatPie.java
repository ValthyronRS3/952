package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.ForceTalk;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Let Them Eat Pie (catalogue key 188, definition 350): RS3 wiki <a href="https://runescape.wiki/w/Let_Them_Eat_Pie">Let Them
 * Eat Pie</a>, its Quick guide, Transcript:Let Them Eat Pie and the Map:Let Them Eat Pie page, read 23 Sep 2026.
 *
 * <p><b>Stages</b> are varbit 13240's own values. The cache pins twelve of them: Kepple's multi-NPC 14917 is drawn only at
 * 0, 5, 6, 9, 10, 11, 13, 15, 20 (form 14918) and 25, 30, 35, 40 (form 14919, the traumatised Kepple), Rolo's multi-NPC 15081
 * gives way to the heavily reinforced chair from 25, and the bait barrel 114182 is searchable at 5-13 (the wiki: "can no longer
 * be searched after serving the pie to Rolo"). Each value is one conversation milestone, in the wiki's order:
 * <pre>
 *  5 STARTED  make maggoty flour (flags HOPPER / MILLED: the watermill's sub-steps; MILLED drives the flour bin, varbit 16630)
 *  6 SHELL    Nails made the maggoty pie shell: bury a raw crayfish in a field
 *  9 POTATO   Nails saw the manky crayfish: fetch a stinking potato   (flags ASSEMBLED / COOKED: the pie, made at 9 or 10)
 * 10 BAKE     Nails heard about the potato: make and cook the terrible pie
 * 11 SPICES   Nails saw the cooked pie: pickpocket Foppish Pierre
 * 13 STOLEN   the spices are lifted (flag SPICED: the mouth-watering pie is made) - the last value the barrel answers
 * 15 SERVED   the pie is on Rolo's table (the serving talk up to the name menu)
 * 20 EATING   the pie has a name (flags 1-3) and Rolo is eating it: the vomit scene, resumable from Rolo if interrupted
 *             (Rolo and the arrogant Kepple are still drawn at 20 - the cache's last value before the illness)
 * 25 SEAL     Rolo carted away (the chair and the traumatised Kepple are drawn from 25): flag CARTED = not yet reported to
 *             Nails; then steal the seal (flags SEAL_FOUND / CHEST_OPEN, CHEST_OPEN drives varbit 13242)
 * 30 LETTER   Nails stamped the forged letter: deliver it to Pierre
 * 35 TOLD     Pierre read it: tell Nails
 * 40 COMPLETE (flags 0-5: meat pies Nails still holds for a player whose backpack was full)
 * </pre>
 */
final class Native950QLetThemEatPie extends Native950QuestBase {
    static final int QUEST_KEY = 188, DEFINITION = 350;
    static final int STARTED = 5, SHELL = 6, POTATO = 9, BAKE = 10, SPICES = 11, STOLEN = 13, SERVED = 15, EATING = 20, SEAL = 25,
            LETTER = 30, TOLD = 35, COMPLETE = 40;
    /** Stage 5 flags. */
    static final int HOPPER = 1, MILLED = 2;
    /** Stages 9-10 flags. */
    static final int ASSEMBLED = 1, COOKED = 2;
    /** Stage 13 flag. */
    static final int SPICED = 1;
    /** Stage 20: the pie's name (1 squishy crust belly filler, 2 crayfish a la manque, 3 pomme de kebbit pie). */
    static final int NAME_MASK = 3;
    /** Stage 25 flags: CARTED alone = Rolo carted away, not yet reported to Nails; then the chest's. */
    static final int CHEST_OPEN = 1, SEAL_FOUND = 2, CARTED = 4;
    /** The wiki item page: "an extra 50 life points restored for every piece of food eaten" (engine units = life points / 10). */
    static final int SPICE_BONUS = 50 / 10;
    /** Stage 40: meat pies still owed. */
    static final int PIES_MASK = 7, PIES = 5;

    // ---- NPCs (dumps/npcs.txt, pinned) ----------------------------------------------------------------------------------------
    static final int NAILS = 15085, ROLO_MULTI = 15081, ROLO = 15082, CHAIR = 15083, KEPPLE_MULTI = 14917, KEPPLE = 14918, KEPPLE_AFTER = 14919, PIERRE = 15086;
    // ---- items (dumps/items.txt, pinned) ----------------------------------------------------------------------------------------
    static final int BAIT = 313, POT = 1931, RAW_POTATO = 1942, WHEAT = 1947, MEAT_PIE = 2327, RAW_CRAYFISH = 13435, MAGGOTY_FLOUR = 23071,
            PIE_SHELL = 23072, MANKY_CRAYFISH = 23073, STINKING_POTATO = 23074, UNCOOKED_PIE = 23075, TERRIBLE_PIE = 23076, QUEST_SPICES = 23077,
            SPICED_PIE = 23078, SEAL_ITEM = 23079, FORGED_LETTER = 23080, REWARD_SPICES = 23081;
    // ---- objects (dumps/objects.txt + the 950 map, pinned) ------------------------------------------------------------------------
    static final int FLOUR_BIN = 67770, BIN_EMPTY = 67771, BIN_FULL = 67772, HOPPER_OBJECT = 67774, CONTROLS = 67775, BARREL = 114182,
            BARREL_INERT = 114180, BARREL_SEARCH = 114181, CHEST = 67552, CHEST_SHUT = 67550, CHEST_OPENED = 67551, HOLE_NORTH = 66473,
            HOLE_SOUTH = 66474, OVEN = 67060, OVEN_WEST = 67061;
    static final int FLOUR_BIN_VARBIT = 16630, CHEST_VARBIT = 13242;
    static final WorldTile NAILS_TILE = new WorldTile(2881, 3444, 0), BEFORE_NAILS = new WorldTile(2882, 3444, 0), PIERRE_TILE = new WorldTile(2882, 3423, 0),
            ROLO_TILE = new WorldTile(2896, 3443, 1), KEPPLE_TILE = new WorldTile(2894, 3445, 1), HOPPER_TILE = new WorldTile(2893, 3426, 1),
            CONTROLS_TILE = new WorldTile(2894, 3425, 1), BIN_TILE = new WorldTile(2893, 3424, 0), BARREL_TILE = new WorldTile(2907, 3411, 0),
            CHEST_TILE = new WorldTile(2895, 3443, 1), HOLE_NORTH_TILE = new WorldTile(2873, 3488, 0), HOLE_SOUTH_TILE = new WorldTile(2868, 3475, 0),
            OVEN_TILE = new WorldTile(2897, 3443, 0), OVEN_WEST_TILE = new WorldTile(2897, 3440, 0),
            // "showing the player downstairs": the Pick and Lute's ground floor at the foot of the spiral stairs (free floor, PieFloorMap)
            PUB_DOWNSTAIRS = new WorldTile(2888, 3445, 0);
    /**
     * "You can also cook it on any other range": every object definition the Cooking skill treats as a range - loaded, not a
     * multiloc, a Cook/Cook-at/Cook-on option, not a fire (Native950Cooking.isCookingObject minus Native950CookingTable's FIRE
     * kind); tools/quests100/pie/PieRangeScan.java over all 140,252 definitions. Pinned, and re-checked in {@link #verifyMore}.
     */
    static final int[] RANGES = {114, 2727, 2728, 4267, 5275, 9682, 10377, 12269, 14919, 16702, 16703, 17131, 21285, 21302, 22713, 22714, 24283, 24284,
            24313, 25730, 33500, 34495, 34546, 34565, 36973, 37629, 40110, 41264, 43081, 44078, 45319, 49035, 49961, 49962, 49963, 49964, 49965, 49966,
            49967, 49968, 49969, 49970, 49982, 49983, 49984, 49985, 49986, 49987, 49988, 49989, 49990, 49991, 50003, 50004, 50005, 50006, 50007, 50008,
            50009, 50010, 50011, 50012, 50024, 50025, 50026, 50027, 50028, 50029, 50030, 50031, 50032, 50033, 52576, 53295, 53296, 53297, 53298, 53299,
            53300, 53301, 53302, 53303, 53304, 53316, 53317, 53318, 53319, 53320, 53321, 53322, 53323, 53324, 53325, 53337, 53338, 53339, 53340, 53341,
            53342, 53343, 53344, 53345, 53346, 53358, 53359, 53360, 53361, 53362, 53363, 53364, 53365, 53366, 53367, 53834, 53835, 53836, 53837, 53838,
            53839, 53840, 53841, 53842, 53843, 55657, 55658, 55659, 55660, 55661, 55662, 55663, 55664, 55665, 55666, 56552, 56553, 56554, 56555, 56556,
            56557, 56558, 56559, 56560, 56561, 61333, 63209, 65602, 65844, 67057, 67058, 67059, 67060, 67061, 69020, 71899, 73286, 76295, 79168, 81736,
            81737, 81738, 81739, 81740, 81741, 81742, 81743, 85656, 89768, 91162, 91260, 94064, 99813, 100197, 100372, 100629, 100630, 102521, 103705,
            104003, 107867, 107910, 107960, 108014, 110944, 114163, 114249, 119469, 125205, 126486, 129757, 134321, 136195, 138104, 138105, 138106};
    /** Map:Let Them Eat Pie "Crayfish burying area" polygons: the animal pen, the flax field and the wheat field (x0, y0, x1, y1). */
    static final int[][] BURIAL_AREAS = {{2881, 3482, 2890, 3493}, {2881, 3470, 2890, 3475}, {2890, 3393, 2901, 3403}};
    /**
     * "With potatoes growing in the nearby patch" (Transcript, both potato talks): the Taverley potato patch beside Head Farmer Jones
     * and the flax field (wiki "Potato patch": potato-only, released with this quest; multiloc 66572 on varbit 150, forms 66576-66573
     * "Potato patch"), read from the Farming skill's saved patch rows. Head Farmer Jones (14860) is the NPC Nails names; his store
     * 2072 gives the free raw potato from its Free! section (resources/native950/shop-free-samples-950.tsv).
     */
    static final int POTATO_PATCH = 66572, POTATO_PATCH_CLEAN = 66573, POTATO_SEED = 5318, HEAD_FARMER_JONES = 14860;

    /** Multi-NPC 15081's transform list (varbit 13240), checked against the cache in {@link #verifyMore}. */
    static final int[] ROLO_FORMS = {ROLO, CHAIR, CHAIR, CHAIR, CHAIR, ROLO, ROLO, CHAIR, CHAIR, ROLO, ROLO, ROLO, ROLO, ROLO, CHAIR, ROLO, CHAIR, CHAIR, CHAIR, CHAIR, ROLO, CHAIR};
    /** Multi-NPC 14917's transform list (varbit 13240). */
    static final int[] KEPPLE_FORMS = {KEPPLE, -1, -1, -1, -1, KEPPLE, KEPPLE, -1, -1, KEPPLE, KEPPLE, KEPPLE, -1, KEPPLE, -1, KEPPLE, -1, -1, -1, -1, KEPPLE,
            -1, -1, -1, -1, KEPPLE_AFTER, -1, -1, -1, -1, KEPPLE_AFTER, -1, -1, -1, -1, KEPPLE_AFTER, -1, -1, -1, -1, KEPPLE_AFTER, -1};
    /** Multiloc 114182 (varbit 13240): searchable at 5-13. */
    static final int[] BARREL_FORMS = {BARREL_INERT, BARREL_INERT, BARREL_INERT, BARREL_INERT, BARREL_INERT, BARREL_SEARCH, BARREL_SEARCH, BARREL_SEARCH,
            BARREL_SEARCH, BARREL_SEARCH, BARREL_SEARCH, BARREL_SEARCH, BARREL_SEARCH, BARREL_SEARCH, BARREL_INERT};

    /** Wiki rewards: 100 Cooking XP, 150 Thieving XP, the pouch of expensive spices and five meat pies (six backpack slots). */
    static Native950QuestRewards.Reward fullReward() {
        return Native950QuestRewards.Reward.of(new Item(REWARD_SPICES, 1), new Item(MEAT_PIE, 1), new Item(MEAT_PIE, 1), new Item(MEAT_PIE, 1),
                new Item(MEAT_PIE, 1), new Item(MEAT_PIE, 1)).xp(Skills.COOKING, 100).xp(Skills.THIEVING, 150);
    }
    /** The XP Nails gives even when the backpack has no room for the items ("receives Thieving and Cooking XP" before the space check). */
    static Native950QuestRewards.Reward xpReward() { return Native950QuestRewards.Reward.none().xp(Skills.COOKING, 100).xp(Skills.THIEVING, 150); }

    private final List<Native950QuestSpawns.Spawn> rows;

    Native950QLetThemEatPie() {
        super(QUEST_KEY, DEFINITION, "Let Them Eat Pie");
        // Kepple is not in any city table: the wiki map pin (plane 1, 2894,3445), one row per child of multi-NPC 14917, each drawn
        // exactly when the multi-NPC's table picks it for the viewer's own quest value.
        rows = Collections.unmodifiableList(Arrays.asList(
                Native950QuestSpawns.at(KEPPLE, KEPPLE_TILE.getX(), KEPPLE_TILE.getY(), 1).shownTo((viewer, n) -> form(KEPPLE_FORMS, publishedStage(viewer)) == KEPPLE),
                Native950QuestSpawns.at(KEPPLE_AFTER, KEPPLE_TILE.getX(), KEPPLE_TILE.getY(), 1).shownTo((viewer, n) -> form(KEPPLE_FORMS, publishedStage(viewer)) == KEPPLE_AFTER)));
        // The reward pouch: "+50 lifepoints from all food when worn or carried" (the Cooking food path's quest heal-bonus hook).
        Native950FoodHealBonuses.register("Let Them Eat Pie: expensive spices", Native950QLetThemEatPie::spiceBonus);
    }

    /** The pouch of expensive spices (23081) in the backpack or worn: +50 life points on every bite of food. */
    static int spiceBonus(Player p) {
        if (p == null) return 0;
        boolean carried = p.getInventory() != null && p.getInventory().containsItem(REWARD_SPICES, 1);
        boolean worn = p.getEquipment() != null && p.getEquipment().containsOneItem(REWARD_SPICES);
        return carried || worn ? SPICE_BONUS : 0;
    }

    /** A potato crop (growing or ready, not dead) in the Taverley potato patch, from the player's saved Farming rows. */
    static boolean potatoesGrowing(Player p) { return p != null && potatoesGrowing(Native950Farming.snapshot(p)); }
    static boolean potatoesGrowing(List<Native950Farming.Plot> plots) {
        if (plots != null) for (Native950Farming.Plot r : plots)
            if (r != null && r.objectId == POTATO_PATCH && r.seedId == POTATO_SEED && !r.dead()) return true;
        return false;
    }

    // ================================================================================================ state
    @Override protected boolean legal(int stage, int flags) {
        switch (stage) {
            case 0: return flags == 0;
            case STARTED: return flags == 0 || flags == HOPPER || flags == MILLED;
            case SHELL: case SPICES: case SERVED: case LETTER: case TOLD: return flags == 0;
            case POTATO: case BAKE: return flags == 0 || flags == ASSEMBLED || flags == (ASSEMBLED | COOKED);
            case STOLEN: return flags == 0 || flags == SPICED;
            case EATING: return flags >= 1 && flags <= NAME_MASK;
            case SEAL: return flags == CARTED || flags == 0 || flags == SEAL_FOUND || flags == (SEAL_FOUND | CHEST_OPEN);
            case COMPLETE: return flags >= 0 && flags <= PIES;
            default: return false;
        }
    }

    /** The multi table's form for a quest value (the client takes the last entry for a value past the table). */
    static int form(int[] table, int value) { return value < 0 || value >= table.length - 1 ? table[table.length - 1] : table[value]; }

    /** Flour bin (varbit 16630) and Rolo's chest (varbit 13242), both only while their step is live. */
    @Override protected void extraVars(Player p) {
        boolean ok = legalRow(stage(p), flags(p));
        writeBit(p, FLOUR_BIN_VARBIT, ok && stage(p) == STARTED && (questFlags(p) & MILLED) != 0 ? 1 : 0);
        writeBit(p, CHEST_VARBIT, ok && stage(p) == SEAL && (questFlags(p) & CHEST_OPEN) != 0 ? 1 : 0);
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        switch (stage) {
            case 0: return Arrays.asList("I can start this quest by speaking to Nails Newton", "outside the Pick and Lute tavern in Taverley.");
            case STARTED:
                if ((flags & MILLED) != 0) return Arrays.asList("Nails Newton wants a pie to make Rolo the Stout ill.", "The maggoty flour is in the flour bin downstairs.");
                if ((flags & HOPPER) != 0) return Arrays.asList("Nails Newton wants a pie to make Rolo the Stout ill.", "Wheat and fishing bait are in the hopper;", "I should operate the hopper controls.");
                return Arrays.asList("Nails Newton wants a pie to make Rolo the Stout ill.", "I must put wheat and fishing bait in the watermill's hopper,", "then bring the maggoty flour to Nails.");
            case SHELL: return Arrays.asList("Nails made a maggoty pie shell.", "I must bury a raw crayfish in the flax field,", "the wheat field or the animal pen, then show Nails.");
            case POTATO: return Arrays.asList("Nails liked the manky crayfish.", "I must push a raw potato down a kebbit hole", "in the snowy hunting area and tell Nails.");
            case BAKE: return Arrays.asList("I must fill the pie shell with the crayfish and potato,", "cook it on a range and show Nails.");
            case SPICES: return Arrays.asList("The terrible pie stinks.", "I must pickpocket Foppish Pierre for his expensive spices.");
            case STOLEN: return (flags & SPICED) != 0 ? Arrays.asList("I must serve the mouth-watering pie to Rolo the Stout,", "upstairs in the Pick and Lute.")
                    : Arrays.asList("I stole the expensive spices.", "I must add them to the terrible pie.");
            case SERVED: return Arrays.asList("I put the pie on Rolo the Stout's table.", "I should talk to him again to see what happens.");
            case EATING: return Arrays.asList("Rolo the Stout is eating the pie.", "I should talk to him again to see what happens.");
            case SEAL: return (flags & CARTED) != 0 ? Arrays.asList("Rolo the Stout ate the pie. I should tell Nails Newton.")
                    : Arrays.asList("I must steal Rolo's seal from his chest upstairs", "and bring it to Nails Newton.");
            case LETTER: return Arrays.asList("I must take the forged letter to Foppish Pierre.");
            case TOLD: return Arrays.asList("Pierre read the letter. I should tell Nails Newton.");
            default:
                return Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", Native950QuestRewards.owed(p, this) || (flags & PIES_MASK) != 0
                        ? "Nails Newton is holding part of my reward." : "The food stores are open to the refugees.");
        }
    }

    @Override public String rewards(Player p) {
        String lines = super.rewards(p);
        if (p != null && valid(p) && stage(p) >= COMPLETE && (questFlags(p) & PIES_MASK) != 0 && !Native950QuestRewards.owed(p, this))
            lines += "<br>" + owedLine(p);
        return lines;
    }
    @Override protected String owedLine(Player p) { return "Nails Newton holds the rest of your reward: make room, then talk to him."; }

    // ================================================================================================ cache
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (q.points != 1 || q.members || q.difficulty != Native950QuestR6Pins.NOVICE || !q.skills.isEmpty() || !q.prerequisites.isEmpty() || q.pointRequirement != 0
                || !varbit() || variable() != 13240 || started() != STARTED || completed() != COMPLETE
                || !"100 Cooking XP<br>150 Thieving XP".equals(q.text(7818))
                || !"Pouch of expensive spices (+50 lifepoints from all food when worn or carried)<br>5 meat pies".equals(q.text(7823)))
            throw new IllegalStateException("Let Them Eat Pie definition or reward text changed");
        name(NPCDefinitions.getNPCDefinitions(NAILS).name, "Nails Newton");
        name(NPCDefinitions.getNPCDefinitions(ROLO).name, "Rolo the Stout");
        name(NPCDefinitions.getNPCDefinitions(CHAIR).name, "Heavily reinforced chair");
        name(NPCDefinitions.getNPCDefinitions(KEPPLE).name, "Kepple");
        name(NPCDefinitions.getNPCDefinitions(KEPPLE_AFTER).name, "Kepple");
        name(NPCDefinitions.getNPCDefinitions(PIERRE).name, "Foppish Pierre");
        name(NPCDefinitions.getNPCDefinitions(PIERRE).getOption(2), "Pickpocket");
        for (int id : new int[]{NAILS, ROLO, KEPPLE, KEPPLE_AFTER, PIERRE}) name(NPCDefinitions.getNPCDefinitions(id).getOption(0), "Talk to");
        NPCDefinitions rolo = NPCDefinitions.getNPCDefinitions(ROLO_MULTI), kepple = NPCDefinitions.getNPCDefinitions(KEPPLE_MULTI);
        if (rolo.varbitId != 13240 || !Arrays.equals(rolo.transformTo, ROLO_FORMS) || kepple.varbitId != 13240 || !Arrays.equals(kepple.transformTo, KEPPLE_FORMS))
            throw new IllegalStateException("Let Them Eat Pie multi-NPCs changed");
        ObjectDefinitions barrel = ObjectDefinitions.getObjectDefinitions(BARREL), bin = ObjectDefinitions.getObjectDefinitions(FLOUR_BIN), chest = ObjectDefinitions.getObjectDefinitions(CHEST);
        if (barrel.configFileId != 13240 || !Arrays.equals(barrel.transforms, BARREL_FORMS) || bin.configFileId != FLOUR_BIN_VARBIT || bin.transforms == null
                || bin.transforms.length != 32 || bin.transforms[0] != BIN_EMPTY || bin.transforms[1] != BIN_FULL
                || chest.configFileId != CHEST_VARBIT || !Arrays.equals(chest.transforms, new int[]{CHEST_SHUT, CHEST_OPENED, -1}))
            throw new IllegalStateException("Let Them Eat Pie multilocs changed");
        option(BARREL_SEARCH, 0, "Search", "Bait barrel"); option(BIN_FULL, 0, "Take-flour", "Flour bin"); option(HOPPER_OBJECT, 0, "Investigate", "Hopper");
        option(CONTROLS, 0, "Operate", "Hopper controls"); option(CHEST_SHUT, 0, "Open", "Chest"); option(CHEST_OPENED, 0, "Search", "Chest");
        option(CHEST_OPENED, 1, "Close", "Chest"); option(HOLE_NORTH, 0, "Inspect", "Hole"); option(HOLE_SOUTH, 0, "Inspect", "Hole");
        option(OVEN, 0, "Cook-at", "Oven"); option(OVEN_WEST, 0, "Cook-at", "Oven");
        for (int id : RANGES) { // every listed range still reads as one to the Cooking skill (Native950Cooking.isCookingObject, not a fire)
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            boolean cook = false;
            if (d.options != null) for (String o : d.options) cook |= Native950Cooking.isCookOption(o);
            String n = d.name == null ? "" : d.name.toLowerCase(java.util.Locale.ROOT);
            if (!d.loaded || d.transforms != null || !cook || n.isEmpty() || "null".equals(n) || n.contains("fire") || n.contains("sulphur") || n.contains("pyre"))
                throw new IllegalStateException("Let Them Eat Pie range " + id + " is no longer a range");
        }
        name(ObjectDefinitions.getObjectDefinitions(BIN_EMPTY).name, "Flour bin"); name(ObjectDefinitions.getObjectDefinitions(BARREL_INERT).name, "Bait barrel");
        name(NPCDefinitions.getNPCDefinitions(HEAD_FARMER_JONES).name, "Head Farmer Jones"); name(NPCDefinitions.getNPCDefinitions(HEAD_FARMER_JONES).getOption(4), "Trade");
        ObjectDefinitions patch = ObjectDefinitions.getObjectDefinitions(POTATO_PATCH);
        if (patch.configFileId != 150 || patch.transforms == null || patch.transforms.length < 4 || patch.transforms[3] != POTATO_PATCH_CLEAN)
            throw new IllegalStateException("Let Them Eat Pie potato patch changed");
        name(ObjectDefinitions.getObjectDefinitions(POTATO_PATCH_CLEAN).name, "Potato patch");
        VarBitDefinitions binBit = VarBitDefinitions.getClientVarpBitDefinitions(FLOUR_BIN_VARBIT), chestBit = VarBitDefinitions.getClientVarpBitDefinitions(CHEST_VARBIT);
        if (binBit.baseVar != 3259 || binBit.startBit != 1 || binBit.endBit != 5 || chestBit.baseVar != 2674 || chestBit.startBit != 9 || chestBit.endBit != 9)
            throw new IllegalStateException("Let Them Eat Pie varbits changed");
        int[] items = {BAIT, POT, RAW_POTATO, WHEAT, MEAT_PIE, RAW_CRAYFISH, MAGGOTY_FLOUR, PIE_SHELL, MANKY_CRAYFISH, STINKING_POTATO, UNCOOKED_PIE, TERRIBLE_PIE,
                QUEST_SPICES, SPICED_PIE, SEAL_ITEM, FORGED_LETTER, REWARD_SPICES, POTATO_SEED};
        String[] names = {"Fishing bait", "Empty pot", "Raw potato", "Wheat", "Meat pie", "Raw crayfish", "Maggoty flour", "Maggoty pie shell", "Manky crayfish",
                "Stinking potato", "Terrible pie (uncooked)", "Terrible pie", "Expensive spices", "Mouth-watering pie", "Seal", "Forged letter", "Expensive spices", "Potato seed"};
        for (int i = 0; i < items.length; i++) if (Native950CacheItems.definition(items[i]).noted) throw new IllegalStateException("Let Them Eat Pie item noted " + items[i]);
        for (int i = 0; i < items.length; i++) name(Native950CacheItems.definition(items[i]).getName(), names[i]);
        name(Native950CacheItems.definition(FORGED_LETTER).inventoryOptions[0], "Read");
        name(Native950CacheItems.definition(REWARD_SPICES).inventoryOptions[1], "Wear");
    }
    private static void name(String actual, String expected) { if (!expected.equals(actual)) throw new IllegalStateException("Let Them Eat Pie expected '" + expected + "', cache has '" + actual + "'"); }
    private static void option(int object, int slot, String option, String objectName) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(object);
        name(d.name, objectName); name(d.options == null || d.options.length <= slot ? null : d.options[slot], option);
    }

    // ================================================================================================ ids, placement, visibility
    @Override public int[] npcIds() { return new int[]{NAILS, ROLO, CHAIR, KEPPLE, KEPPLE_AFTER, PIERRE}; }
    @Override public int[] objectIds() {
        int[] own = {FLOUR_BIN, HOPPER_OBJECT, CONTROLS, BARREL, CHEST, HOLE_NORTH, HOLE_SOUTH}; // the pub's ovens are in RANGES
        int[] all = Arrays.copyOf(own, own.length + RANGES.length);
        System.arraycopy(RANGES, 0, all, own.length, RANGES.length);
        return all;
    }
    @Override public int[] itemIds() { return new int[]{PIE_SHELL, MANKY_CRAYFISH, STINKING_POTATO, TERRIBLE_PIE, QUEST_SPICES, FORGED_LETTER}; }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return rows; }

    static boolean nails(NPC n) { return n != null && n.getId() == NAILS && n.getPlane() == 0 && n.withinDistance(NAILS_TILE, 4); }
    static boolean pierre(NPC n) { return n != null && n.getId() == PIERRE && n.getPlane() == 0 && n.withinDistance(PIERRE_TILE, 8); }
    static boolean seat(NPC n) { return n != null && (n.getId() == ROLO || n.getId() == CHAIR) && n.getPlane() == 1 && n.withinDistance(ROLO_TILE, 3); }
    static boolean kepple(NPC n) { return n != null && (n.getId() == KEPPLE || n.getId() == KEPPLE_AFTER) && n.getPlane() == 1 && n.withinDistance(KEPPLE_TILE, 4); }

    /**
     * Rolo and his chair stand on one tile in the Taverley city table (both children of multi-NPC 15081): each viewer is shown
     * exactly the child the multi-NPC's table picks for their own quest value, as the client would draw 15081.
     */
    @Override public boolean visible(Player viewer, NPC n) {
        if (seat(n)) return viewer == null || form(ROLO_FORMS, publishedStage(viewer)) == n.getId();
        return super.visible(viewer, n);
    }

    @Override public WorldTile devTile() { return BEFORE_NAILS; }

    // ================================================================================================ NPCs
    private static boolean talk(NPC n, int option) { return option == 1 && "Talk to".equalsIgnoreCase(n.getNative950MenuOption(option)); }
    /** Pierre's pocket holds the quest's spices while Nails wants them, and again if they were lost before the pie was spiced. */
    boolean pickpocketWindow(Player p) {
        return at(p, SPICES) || at(p, STOLEN) && (questFlags(p) & SPICED) == 0 && !Native950QuestExchange.owns(p, QUEST_SPICES) && !spicesLying(p);
    }
    /** The owner's private floor copy of the quest spices (dropped by a full-backpack lift) anywhere in the 3x3 map regions around them. */
    static boolean spicesLying(Player p) {
        if (p == null || p.getUsername() == null) return false;
        int rx = p.getX() >> 6, ry = p.getY() >> 6;
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
            Region region = World.getRegion(((rx + dx) << 8) | (ry + dy));
            if (region == null) continue;
            for (FloorItem f : region.getGroundItemsSafe())
                if (f != null && f.getId() == QUEST_SPICES && f.hasOwner() && p.getUsername().equalsIgnoreCase(f.getOwner())) return true;
        }
        return false;
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null) return false;
        if (option == 3 && pierre(n)) return "Pickpocket".equalsIgnoreCase(n.getNative950MenuOption(3)) && pickpocketWindow(p);
        if (!talk(n, option)) return false;
        return nails(n) || pierre(n) || n.getId() == ROLO && seat(n) || kepple(n);
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        verifyCacheBindings();
        if (option == 3) { liftStart(p, n); return; }
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        if (nails(n)) { p.getDialogueManager().startDialogue(new Native950QuestScript(() -> Native950QLetThemEatPieDialogue.nails(this, p, n), guard)); return; }
        if (pierre(n)) { p.getDialogueManager().startDialogue(new Native950QuestScript(() -> Native950QLetThemEatPieDialogue.pierre(this, p, n), guard)); return; }
        if (n.getId() == ROLO) { p.getDialogueManager().startDialogue(new Native950QuestScript(() -> Native950QLetThemEatPieDialogue.rolo(this, p, n), guard)); return; }
        if (kepple(n)) p.getDialogueManager().startDialogue(new Native950QuestScript(() -> Native950QLetThemEatPieDialogue.kepple(this, p, n), guard));
    }

    // ---- the pickpocket: the native Thieving attempt (chance, stun, XP, coins) with the quest's spices on its success ------------------
    private void liftStart(Player p, NPC n) {
        Native950ThievingTables.Target data = Native950Thieving.target(n, 3);
        if (data == null) { p.sendMessage("Nothing interesting happens."); return; }
        p.getActionManager().setAction(new Lift(this, n, new Native950Thieving.Journey(n, 3, data)));
    }
    /** Wraps the Thieving skill's own pickpocket journey; the first successful pick lifts the spices and ends the action. */
    static final class Lift extends Action {
        private final Native950QLetThemEatPie quest; private final NPC pierre; private final Native950Thieving.Journey journey; private int stolenBefore;
        Lift(Native950QLetThemEatPie quest, NPC pierre, Native950Thieving.Journey journey) { this.quest = quest; this.pierre = pierre; this.journey = journey; }
        @Override public boolean start(Player p) { stolenBefore = p.getTimesStolen(); return journey.start(p); }
        @Override public boolean process(Player p) { return journey.process(p); }
        @Override public int processWithDelay(Player p) {
            int next = journey.finish(p);
            if (p.getTimesStolen() > stolenBefore) { quest.lift(p, pierre); return -1; }
            return next;
        }
        @Override public void stop(Player p) { journey.stop(p); }
    }
    /** "You manage to lift the container of spices from Pierre's pocket." - into the backpack, or onto the floor when it is full. */
    void lift(Player p, NPC n) {
        if (!pickpocketWindow(p)) return;
        int from = stage(p);
        Runnable advance = () -> { if (at(p, from) && from == SPICES) set(p, STOLEN, 0); };
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(QUEST_SPICES, 1)}, () -> word(p), () -> pickpocketWindow(p) && stage(p) == from, advance)) {
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(item(QUEST_SPICES, "You manage to lift the container of spices from Pierre's pocket.")),
                    () -> Native950QuestReach.ready(p)));
            return;
        }
        if (p.getInventory().getFreeSlots() > 0 || !Native950QuestReach.ready(p)) return;
        Native950QuestGroundItems.spawnPrivate(p, QUEST_SPICES, 1, new WorldTile(p));
        advance.run();
        p.sendMessage("The expensive spices fall to the floor.");
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(item(QUEST_SPICES, "You manage to lift the container of spices from Pierre's pocket.")),
                () -> Native950QuestReach.ready(p)));
    }

    // ================================================================================================ objects
    static boolean is(WorldObject o, int id, WorldTile t) { return o != null && o.getId() == id && o.getX() == t.getX() && o.getY() == t.getY() && o.getPlane() == t.getPlane(); }
    static boolean oven(WorldObject o) { return is(o, OVEN, OVEN_TILE) || is(o, OVEN_WEST, OVEN_WEST_TILE); }
    /** The Pick and Lute's ovens or "any other range": a listed id the Cooking skill still treats as a range (not a fire). */
    static boolean range(WorldObject o) {
        return oven(o) || o != null && Arrays.binarySearch(RANGES, o.getId()) >= 0 && Native950Cooking.isCookingObject(o)
                && Native950CookingTable.kind(o) != Native950CookingTable.Kind.FIRE;
    }
    /** The holes' Inspect is the quest's only while it has a line for it (5-10); otherwise it stays with the Hunter tracking owner. */
    boolean holeQuestStage(Player p) { return valid(p) && stage(p) >= STARTED && stage(p) <= BAKE; }
    static boolean hole(WorldObject o) { return is(o, HOLE_NORTH, HOLE_NORTH_TILE) || is(o, HOLE_SOUTH, HOLE_SOUTH_TILE); }
    int binForm(Player p) { return extraOk(p) && stage(p) == STARTED && (questFlags(p) & MILLED) != 0 ? BIN_FULL : BIN_EMPTY; }
    int chestForm(Player p) { return extraOk(p) && stage(p) == SEAL && (questFlags(p) & CHEST_OPEN) != 0 ? CHEST_OPENED : CHEST_SHUT; }
    int barrelForm(Player p) { return form(BARREL_FORMS, publishedStage(p)); }
    private boolean extraOk(Player p) { return legalRow(stage(p), flags(p)); }

    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        if (is(o, FLOUR_BIN, BIN_TILE)) return clickedId == binForm(p);
        if (is(o, BARREL, BARREL_TILE)) return clickedId == barrelForm(p);
        if (is(o, CHEST, CHEST_TILE)) return clickedId == chestForm(p);
        return false;
    }
    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (option == 1) return is(o, HOPPER_OBJECT, HOPPER_TILE) || is(o, CONTROLS, CONTROLS_TILE) || is(o, FLOUR_BIN, BIN_TILE) || is(o, BARREL, BARREL_TILE)
                || is(o, CHEST, CHEST_TILE) || hole(o) && holeQuestStage(p);
        return option == 2 && is(o, CHEST, CHEST_TILE) && chestForm(p) == CHEST_OPENED;
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.beside(p, o)) return;
        verifyCacheBindings();
        if (is(o, HOPPER_OBJECT, HOPPER_TILE)) hopper(p, o, -1, -1);
        else if (is(o, CONTROLS, CONTROLS_TILE)) controls(p, o);
        else if (is(o, FLOUR_BIN, BIN_TILE)) takeFlour(p, o);
        else if (is(o, BARREL, BARREL_TILE)) searchBarrel(p, o);
        else if (is(o, CHEST, CHEST_TILE)) chest(p, o, option);
        else if (hole(o)) hole(p, o, -1);
    }
    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (is(o, HOPPER_OBJECT, HOPPER_TILE)) return true;
        if (hole(o)) return itemId == RAW_POTATO;
        return (itemId == UNCOOKED_PIE || itemId == TERRIBLE_PIE || itemId == SPICED_PIE) && range(o);
    }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (!acceptsItemOnObject(p, o, itemId) || !Native950QuestReach.beside(p, o) || slot < 0 || slot >= 28) return;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return;
        verifyCacheBindings();
        if (is(o, HOPPER_OBJECT, HOPPER_TILE)) hopper(p, o, slot, itemId);
        else if (hole(o)) hole(p, o, slot);
        else if (range(o)) oven(p, o, slot, itemId);
    }

    private void show(Player p, WorldObject o, List<Step> steps) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps, () -> Native950QuestReach.beside(p, o)));
    }
    private static boolean holds(Player p, int id) { return p.getInventory().containsItem(id, 1); }

    /** Hopper (Investigate, wheat or bait on it): both go in together; the transcript's lines for each case. */
    private void hopper(Player p, WorldObject o, int slot, int itemId) {
        int f = questFlags(p);
        if (!at(p, STARTED) || (f & MILLED) != 0 || Native950QuestExchange.owns(p, MAGGOTY_FLOUR)) {
            p.sendMessage(stage(p) >= STARTED && valid(p) ? "You don't need any more maggoty flour right now." : "Nothing interesting happens."); return;
        }
        if ((f & HOPPER) != 0) { show(p, o, steps(box("There are enough maggots in there for now."))); return; }
        if (itemId != -1 && itemId != WHEAT && itemId != BAIT) { p.sendMessage("Nothing interesting happens."); return; }
        if (!holds(p, WHEAT)) { show(p, o, steps(box("You should add some wheat to the hopper first."))); return; }
        if (!holds(p, BAIT)) { p.sendMessage("Nothing interesting happens."); return; }
        if (!Native950QuestExchange.exchange(p, new Item[]{new Item(WHEAT, 1), new Item(BAIT, 1)}, new Item[0], () -> word(p),
                () -> at(p, STARTED) && questFlags(p) == 0 && Native950QuestReach.beside(p, o), () -> set(p, STARTED, HOPPER))) return;
        p.sendMessage("You put the wheat in the hopper.");
        p.sendMessage("You put the fishing bait in the hopper.");
        show(p, o, steps(item(BAIT, "You put the fishing bait in the hopper."), me("Well, I'd best pull that lever and mush this stuff before anyone notices.")));
    }
    private void controls(Player p, WorldObject o) {
        if (at(p, STARTED) && (questFlags(p) & MILLED) != 0) {
            show(p, o, steps(box("You don't want this mess contaminating the flour downstairs. Empty the bin, then pull the lever."))); return;
        }
        if (!at(p, STARTED) || questFlags(p) != HOPPER) { p.sendMessage("Nothing interesting happens."); return; }
        set(p, STARTED, MILLED);
        p.sendMessage("You operate the hopper. The wheat slides down the chute.");
        show(p, o, steps(me("I hope nobody down there has worked out what I am up to. I should get down there and grab the flour with an empty pot before it crawls away.")));
    }
    /** The wiki: "you don't need to have an empty pot" - the bin fills a pot of its own. */
    private void takeFlour(Player p, WorldObject o) {
        if (!at(p, STARTED) || questFlags(p) != MILLED) { p.sendMessage("Nothing interesting happens."); return; }
        if (!Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(MAGGOTY_FLOUR, 1)}, () -> word(p),
                () -> at(p, STARTED) && questFlags(p) == MILLED && Native950QuestReach.beside(p, o), () -> set(p, STARTED, 0))) {
            p.sendMessage("You don't have enough inventory space."); return;
        }
        show(p, o, steps(item(MAGGOTY_FLOUR, "You fill a pot with the disgusting mix of shredded maggots and flour.")));
    }
    private void searchBarrel(Player p, WorldObject o) {
        if (barrelForm(p) != BARREL_SEARCH) { p.sendMessage("Nothing interesting happens."); return; }
        if (holds(p, BAIT)) { show(p, o, steps(box("You already have enough fishing bait in your inventory to make maggoty flour. You don't need any more."))); return; }
        int stage = stage(p);
        if (!Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(BAIT, 1)}, () -> word(p),
                () -> stage(p) == stage && barrelForm(p) == BARREL_SEARCH && !holds(p, BAIT) && Native950QuestReach.beside(p, o), () -> { })) {
            p.sendMessage("You don't have enough inventory space."); return;
        }
        show(p, o, steps(item(BAIT, "You gather some fishing bait from the bait barrel.")));
    }
    /** Rolo's chest: locked while he sits there; picked once at stage 25 (the seal); searched for a replacement; closed again. */
    private void chest(Player p, WorldObject o, int option) {
        if (!valid(p) || stage(p) < SEAL) { show(p, o, steps(me("I don't want to get caught by Rolo stealing his stuff. I'd better wait for a better opportunity."))); return; }
        if (stage(p) > SEAL) { p.sendMessage("The chest is empty."); return; }
        int f = questFlags(p);
        // "After talking to Nails, go back upstairs and steal the seal": until then the player's own line from the end of the scene
        if (f == CARTED) { show(p, o, steps(me("I should check back with Nails and let him know, while they cart Rolo away and clean up."))); return; }
        if (option == 2) { if ((f & CHEST_OPEN) != 0) set(p, SEAL, SEAL_FOUND); return; }
        boolean first = (f & SEAL_FOUND) == 0;
        if (first) {
            int next = SEAL_FOUND | CHEST_OPEN;
            if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(SEAL_ITEM, 1)}, () -> word(p),
                    () -> at(p, SEAL) && questFlags(p) == 0 && Native950QuestReach.beside(p, o), () -> set(p, SEAL, next))) {
                show(p, o, steps(item(SEAL_ITEM, "You pick the lock on the chest and take the seal from the chest."))); return;
            }
            if (!at(p, SEAL) || questFlags(p) != 0 || p.getInventory().getFreeSlots() > 0) return;
            set(p, SEAL, next);
            show(p, o, steps(box("You pick the lock on the chest and find a seal, but you need some free space to take it."))); return;
        }
        if ((f & CHEST_OPEN) == 0) set(p, SEAL, f | CHEST_OPEN); // the shut chest opens again (its lock is already picked)
        if (Native950QuestExchange.owns(p, SEAL_ITEM)) { p.sendMessage("The chest is empty."); return; }
        if (p.getInventory().getFreeSlots() == 0) { p.sendMessage("You have found a replacement seal, but you need some free space to take it."); return; }
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(SEAL_ITEM, 1)}, () -> word(p),
                () -> at(p, SEAL) && !Native950QuestExchange.owns(p, SEAL_ITEM) && Native950QuestReach.beside(p, o), () -> { }))
            show(p, o, steps(item(SEAL_ITEM, "You take the seal from the chest.")));
    }
    /** A kebbit hole in the snowy hunting area: the raw potato goes in, the stinking potato comes out. */
    private void hole(Player p, WorldObject o, int slot) {
        boolean pieStage = at(p, POTATO) || at(p, BAKE);
        if (!valid(p) || stage(p) < POTATO) { p.sendMessage("You don't need a stinking potato right now."); return; }
        if (!pieStage || (questFlags(p) & ASSEMBLED) != 0 || Native950QuestExchange.owns(p, STINKING_POTATO)) { p.sendMessage("You don't need any more stinking potatoes right now."); return; }
        if (!holds(p, RAW_POTATO)) { p.sendMessage("Nothing interesting happens."); return; }
        int stage = stage(p), flags = questFlags(p);
        BooleanSupplier guard = () -> at(p, stage) && questFlags(p) == flags && !Native950QuestExchange.owns(p, STINKING_POTATO) && Native950QuestReach.beside(p, o);
        boolean done = slot >= 0 ? Native950QuestExchange.exchangeSlot(p, slot, RAW_POTATO, new Item[]{new Item(STINKING_POTATO, 1)}, () -> word(p), guard, () -> { })
                : Native950QuestExchange.exchange(p, new Item[]{new Item(RAW_POTATO, 1)}, new Item[]{new Item(STINKING_POTATO, 1)}, () -> word(p), guard, () -> { });
        if (!done) return;
        show(p, o, steps(item(STINKING_POTATO, "With great reluctance you push the poor, innocent potato in the hole, and pull the filthy and stinking result back out."),
                me("I don't think my hands will ever feel clean again..."), me("Wait, this is the last item I need, I suppose I could try making the pie myself and cook it."),
                me("Or I could go see Nails for more information maybe...")));
    }
    /** The pub's ovens or any other range: the uncooked terrible pie goes in once; a cooked pie is not put back. */
    private void oven(Player p, WorldObject o, int slot, int itemId) {
        if (!Native950CooksAssistant.mayUseStation(p, o)) { p.sendMessage(Native950CooksAssistant.STATION_REFUSAL); return; } // the Cook-o-matic 25
        if (itemId == TERRIBLE_PIE || itemId == SPICED_PIE) {
            show(p, o, steps(item(itemId, "While you don't need this pie to be perfect for your scheme, there is no point in burning it by putting it back in the oven."))); return;
        }
        int stage = stage(p);
        if (!(at(p, POTATO) || at(p, BAKE)) || questFlags(p) != ASSEMBLED) { p.sendMessage("Nothing interesting happens."); return; }
        if (!Native950QuestExchange.exchangeSlot(p, slot, UNCOOKED_PIE, new Item[]{new Item(TERRIBLE_PIE, 1)}, () -> word(p),
                () -> at(p, stage) && questFlags(p) == ASSEMBLED && Native950QuestReach.beside(p, o), () -> set(p, stage, ASSEMBLED | COOKED))) return;
        show(p, o, steps(item(TERRIBLE_PIE, "You recover the terrible pie from the oven. The stench of it is nauseating.")));
    }

    // ================================================================================================ items
    private static boolean ingredient(int id) { return id == PIE_SHELL || id == MANKY_CRAYFISH || id == STINKING_POTATO; }
    @Override public boolean handlesPair(Player p, int a, int b) {
        return ingredient(a) && ingredient(b) && a != b || a == QUEST_SPICES && b == TERRIBLE_PIE || a == TERRIBLE_PIE && b == QUEST_SPICES;
    }
    @Override public boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        if (!handlesPair(p, idA, idB) || !Native950QuestReach.ready(p)) return false;
        verifyCacheBindings();
        BooleanSupplier ready = () -> Native950QuestReach.ready(p);
        if (ingredient(idA)) {
            int stage = stage(p);
            if (!(at(p, POTATO) || at(p, BAKE)) || questFlags(p) != 0 || !holds(p, PIE_SHELL) || !holds(p, MANKY_CRAYFISH) || !holds(p, STINKING_POTATO)) {
                p.sendMessage("You don't need to make a terrible pie right now."); return false;
            }
            if (!Native950QuestExchange.exchange(p, new Item[]{new Item(PIE_SHELL, 1), new Item(MANKY_CRAYFISH, 1), new Item(STINKING_POTATO, 1)}, new Item[]{new Item(UNCOOKED_PIE, 1)},
                    () -> word(p), () -> at(p, stage) && questFlags(p) == 0, () -> set(p, stage, ASSEMBLED))) return false;
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(item(UNCOOKED_PIE, "You squish the crayfish and the potato into the pie crust and force the top on.")), ready));
            return true;
        }
        if (!at(p, STOLEN) || questFlags(p) != 0) { p.sendMessage("Nothing interesting happens."); return false; }
        if (!Native950QuestExchange.exchange(p, new Item[]{new Item(QUEST_SPICES, 1), new Item(TERRIBLE_PIE, 1)}, new Item[]{new Item(SPICED_PIE, 1)},
                () -> word(p), () -> at(p, STOLEN) && questFlags(p) == 0, () -> set(p, STOLEN, SPICED))) return false;
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(item(SPICED_PIE, "With a few dashes of spice, the pie seems a lot more appealing.")), ready));
        return true;
    }
    @Override public boolean handlesItem(Player p, int id, String option) { return id == FORGED_LETTER && "Read".equalsIgnoreCase(option); }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (!handlesItem(p, id, option)) return;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != id) return;
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(item(FORGED_LETTER,
                "You can't open this letter to read it without breaking the seal. Besides, you already know it will tell Foppish Pierre to release Rolo's stockpiled food.")),
                () -> Native950QuestReach.ready(p)));
    }

    // ================================================================================================ movement
    static boolean burialArea(WorldTile t) {
        for (int[] a : BURIAL_AREAS) if (Native950QuestReach.inside(t, 0, a[0], a[1], a[2], a[3])) return true;
        return false;
    }
    static boolean pubUpstairs(WorldTile t) { return Native950QuestReach.inside(t, 1, 2885, 3436, 2902, 3450); }
    /** The Pick and Lute's ground floor (the downstairs half of Rolo's scene plays here). */
    static boolean pubGround(WorldTile t) { return Native950QuestReach.inside(t, 0, 2885, 3436, 2902, 3450); }

    /**
     * Walking into the flax field, the wheat field or the animal pen with a raw crayfish at stage 6 buries it and digs it up again
     * (the wiki's short cutscene: the fades are narrated, the transcript's lines are shown). "Urgh...that smell!" on climbing to the
     * Pick and Lute's upper floor while the seal is to be stolen.
     */
    @Override public void afterMovement(Player p, int fromX, int fromY, int fromPlane) {
        if (p == null || !p.isNative950()) return;
        if (fromPlane == 0 && p.getPlane() == 1 && pubUpstairs(p) && at(p, SEAL)) { p.setNextForceTalk(new ForceTalk("Urgh...that smell!")); return; }
        if (!burialArea(p) || !at(p, SHELL) || !holds(p, RAW_CRAYFISH) || Native950QuestExchange.owns(p, MANKY_CRAYFISH)
                || p.getDialogueManager().getDialogue() != null || Native950QuestScene.active(p) || p.getNextWorldTile() != null) return;
        verifyCacheBindings();
        Native950QuestScene.begin(p, 3);
        if (!Native950QuestExchange.exchange(p, new Item[]{new Item(RAW_CRAYFISH, 1)}, new Item[]{new Item(MANKY_CRAYFISH, 1)}, () -> word(p),
                () -> at(p, SHELL) && burialArea(p) && !Native950QuestExchange.owns(p, MANKY_CRAYFISH), () -> { })) { Native950QuestScene.end(p); return; }
        p.sendMessage("Some time passes...");
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(box("Some time passes..."),
                item(MANKY_CRAYFISH, "You dig up the crayfish a while later, and find it disgustingly moist with decay."),
                perform(() -> Native950QuestScene.end(p))), () -> burialArea(p) && p.isActive()));
    }

    @Override public void onLogin(Player p) {
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }
    @Override public void onLogout(Player p) { Native950QuestGuide.clearIfOwned(p, QUEST_KEY); }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p), f = questFlags(p);
        switch (s) {
            case STARTED:
                if ((f & MILLED) != 0)
                    return Native950QuestGuide.Target.object(BIN_TILE, BIN_FULL, "Take the maggoty flour from the bin.");
                if ((f & HOPPER) != 0)
                    return Native950QuestGuide.Target.object(CONTROLS_TILE, CONTROLS, "Operate the hopper controls.");
                return Native950QuestGuide.Target.object(HOPPER_TILE, HOPPER_OBJECT, "Put wheat and bait in the watermill hopper.");
            case SHELL:
                return Native950QuestGuide.Target.tile(HOLE_NORTH_TILE, "Bury a raw crayfish in a field, then tell Nails.");
            case POTATO:
                return Native950QuestGuide.Target.object(HOLE_NORTH_TILE, HOLE_NORTH, "Push a potato down a kebbit hole and tell Nails.");
            case BAKE:
                return Native950QuestGuide.Target.object(OVEN_TILE, OVEN, "Cook the terrible pie on a range.");
            case SPICES:
                return Native950QuestGuide.Target.npc(PIERRE_TILE, "Pickpocket Foppish Pierre for his spices.", PIERRE);
            case STOLEN:
                if ((f & SPICED) == 0)
                    return Native950QuestGuide.Target.npc(NAILS_TILE, "Add the spices to the terrible pie.", NAILS);
                return Native950QuestGuide.Target.npc(ROLO_TILE, "Serve the pie to Rolo upstairs.", ROLO);
            case SERVED:
            case EATING:
                return Native950QuestGuide.Target.npc(ROLO_TILE, "Talk to Rolo the Stout again.", ROLO);
            case SEAL:
                if ((f & CARTED) != 0)
                    return Native950QuestGuide.Target.npc(NAILS_TILE, "Tell Nails that Rolo ate the pie.", NAILS);
                return Native950QuestGuide.Target.object(CHEST_TILE, CHEST, "Steal Rolo's seal from his chest.");
            case LETTER:
                return Native950QuestGuide.Target.npc(PIERRE_TILE, "Deliver the forged letter to Foppish Pierre.", PIERRE);
            case TOLD:
                return Native950QuestGuide.Target.npc(NAILS_TILE, "Tell Nails that Pierre read the letter.", NAILS);
            default:
                return null;
        }
    }
}
