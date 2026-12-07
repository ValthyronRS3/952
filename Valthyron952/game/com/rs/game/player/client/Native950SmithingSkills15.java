package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.*;

/**
 * SKILLS15 Smithing: the special products the 950 Smithing interface lists but the native roster could not make, and the
 * station objects that were not recognised (RS3 wiki fetched 4 Oct 2026; cache 950/2721 params via
 * temp/skills15/probes/smithing/SmithSpecialDump.java).
 *
 * <p><b>Stations.</b> Product param 7803 names the station a product needs and loc param 7803 names the station a loc is
 * (client script 7163: 0 ordinary anvil, 1 burial, 2 barbarian, 4 dragonkin, 5 Imcando). Ordinary anvils under other names
 * carry no loc param: the Tri-Anvil ("functionally identical to a standard anvil", wiki Tri-Anvil), the Fremennik Anvil
 * ("nearly functionally identical to standard anvils ... require completion of The Fremennik Trials", wiki Fremennik Anvil)
 * and the Kethsian anvil (wiki: special items only "Prior to the 2026 mid-game rebalance"); the Barbarian anvil (loc 7803=2)
 * makes only spears and hastae ("No other item can be smithed on this type of anvil", wiki Barbarian anvil).
 *
 * <p><b>Project rows</b> (smithing-recipes-skills15-950.json, roster gate 7): dart tips (The Tourist Trap), blurite items
 * (The Knight's Sword), obsidian armour (The Brink of Extinction), tuned bane equipment, spears and hastae (Tai Bwo Wannai Trio
 * + Barbarian Smithing). Non-core materials (blurite, obsidian, the bane +4 item) take no material heat bonus (Heat: "any core
 * metal item (but not masterwork)"; Smithing: "Tuned bane swords and shields are not affected").
 *
 * <p><b>Instant anvil rows</b>: godsword blade, dragon sq shield, dragonfire shield/ward/deflector/shroud, the four spirit
 * shields and malevolent armour, each with its wiki infobox tick count.
 *
 * <p>Quest gates are one predicate each: enforced when the quest is native ({@link Native950QuestRegistry#implemented}),
 * open otherwise (brief rule).
 */
public final class Native950SmithingSkills15 {
    private Native950SmithingSkills15() { }

    /** Roster gate value of the SKILLS15 rows (Native950SmithingAssets.Row.gate). */
    static final int GATE = 7;
    /** Roster station value of barbarian-anvil rows (product param 7803 = 2). */
    static final int BARBARIAN = 190;
    static final int HAMMER = 2347;

    // ------------------------------------------------------------------ stations
    /** Ordinary anvils with their own names and no loc param 7803: Fremennik Anvil, Tri-Anvil, Kethsian anvil. */
    static final int FREMENNIK_ANVIL = 113271, TRI_ANVIL = 22725, KETHSIAN_ANVIL = 112739;
    /** Their forges: Fremennik Forge, Kethsian forge. */
    static final int FREMENNIK_FORGE = 113272, KETHSIAN_FORGE = 112740;
    /** Barbarian anvil and forge (loc param 7803 = 2). */
    static final int BARBARIAN_ANVIL = 113269, BARBARIAN_FORGE = 113270;
    /** Dragonkin anvil (loc param 7803 = 4; the Dragon Forge in the Ancient Cavern) and its station kind (product param 2646 = 193). */
    static final int DRAGONKIN_ANVIL = 40200, DRAGONKIN = 193;
    private static final Map<Integer, String> STATIONS = new LinkedHashMap<>();
    static {
        STATIONS.put(FREMENNIK_ANVIL, "Fremennik Anvil|Smith"); STATIONS.put(TRI_ANVIL, "Tri-Anvil|Smith"); STATIONS.put(KETHSIAN_ANVIL, "Kethsian anvil|Smith");
        STATIONS.put(FREMENNIK_FORGE, "Fremennik Forge|Heat"); STATIONS.put(KETHSIAN_FORGE, "Kethsian forge|Heat");
        STATIONS.put(BARBARIAN_ANVIL, "Barbarian anvil|Smith"); STATIONS.put(BARBARIAN_FORGE, "Barbarian forge|Heat");
        STATIONS.put(DRAGONKIN_ANVIL, "Dragonkin anvil|Smith");
    }
    /** True for a SKILLS15 station id whose cache name and first option still match. */
    static boolean station(int id) {
        String want = STATIONS.get(id);
        if (want == null || !Native950SmithingAssets.object(id)) return false;
        com.rs.cache.loaders.ObjectDefinitions d = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(id);
        String[] v = want.split("\\|");
        return d != null && v[0].equals(d.name) && d.options != null && d.options.length > 0 && v[1].equals(d.options[0]);
    }
    /** Anvil kind for a SKILLS15 anvil: ordinary roster or barbarian roster; 0 otherwise. */
    static int anvilKind(int id) {
        if (!station(id)) return 0;
        if (id == FREMENNIK_ANVIL || id == TRI_ANVIL || id == KETHSIAN_ANVIL) return Native950SmithingAssets.ANVIL;
        return id == BARBARIAN_ANVIL ? BARBARIAN : id == DRAGONKIN_ANVIL ? DRAGONKIN : 0;
    }
    /** Forge kind for a SKILLS15 forge: ordinary or barbarian; 0 otherwise. */
    static int forgeKind(int id) {
        if (!station(id)) return 0;
        if (id == FREMENNIK_FORGE || id == KETHSIAN_FORGE) return Native950SmithingAssets.ANVIL;
        return id == BARBARIAN_FORGE ? BARBARIAN : 0;
    }
    /** Fremennik Anvil/Forge: "they require completion of The Fremennik Trials to use" (wiki Fremennik Anvil). */
    static String stationRefusal(Player p, WorldObject o) {
        // Dragonkin anvil: "Use of these anvils requires completion of the Relight My Fire achievement" (wiki Dragonkin anvil), a
        // While Guthix Sleeps post-quest achievement: one predicate, enforced once While Guthix Sleeps is native.
        if (o != null && o.getId() == DRAGONKIN_ANVIL) {
            int key = questKey("While Guthix Sleeps");
            if (key < 0 || !Native950QuestRegistry.implemented(key)) return null;
            return Native950Achievements.complete(p, 2201) ? null : "You need to complete the Relight My Fire achievement to use the dragonkin anvils.";
        }
        if (o == null || (o.getId() != FREMENNIK_ANVIL && o.getId() != FREMENNIK_FORGE)) return null;
        return quest(p, "The Fremennik Trials", "use the Fremennik anvils");
    }

    // ------------------------------------------------------------------ quest predicates
    private static final Map<String, Integer> QUEST_KEYS = new HashMap<>();
    /** Native catalogue key of a quest by its exact name (enum 2252), or -1. */
    static synchronized int questKey(String name) {
        Integer cached = QUEST_KEYS.get(name);
        if (cached != null) return cached;
        int key = -1;
        try { for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all()) if (name.equals(q.name)) { key = q.key; break; } }
        catch (RuntimeException unavailable) { return -1; }
        QUEST_KEYS.put(name, key);
        return key;
    }
    /** One quest gate: enforced only when the quest is native; the refusal text is APPROX (wiki silent). */
    static String quest(Player p, String name, String what) {
        int key = questKey(name);
        if (key < 0 || !Native950QuestRegistry.implemented(key)) return null;
        return Native950QuestRegistry.status(p, key) == 2 ? null : "You need to complete " + name + " to " + what + ".";
    }

    // ------------------------------------------------------------------ project rows (roster gate 7)
    /** Quest that gates a roster row, by its product (wiki infobox "quest" field; cache param 2642=61 value 2647). */
    // Dart tip levels (SKILLS15 fix round, 5 Oct 2026): the wiki contradicts itself. The "Dart tip" overview table gives Bronze 1 /
    // Iron 10 / Steel 20 / Mithril 30 / Adamant 40 / Rune 50 (= cache param 2645 of items 819-824), while the item pages' Infobox Recipe
    // say "skill1lvl = 20" for bronze AND iron AND steel ("Bronze dart tips are made from a bronze bar at level 20 Smithing") - that 20
    // is The Tourist Trap's own requirement ("{{Skillreq|Smithing|20}}") folded into the recipe. Per the brief the Dart tip table value
    // wins: the rows keep 1/10/20/30/40/50 and the quest gate below (one predicate) carries the 20 once the quest is native.
    static String questFor(int product) {
        if (product >= 819 && product <= 824) return "The Tourist Trap";            // Bronze dart tip: "must complete the The Tourist Trap quest"
        if (product == 667 || product == 34825 || product == 9422 || product == 9376) return "The Knight's Sword"; // Blurite sword: "Completed The Knight's Sword"
        if (product >= 26124 && product <= 26140) return "The Brink of Extinction"; // cache 2647=196 -> enum 2252 key 196
        if (product >= 1237 && product <= 1247 || product >= 11367 && product <= 11377) return "Tai Bwo Wannai Trio"; // Bronze spear infobox
        return null;
    }
    static String refusal(Player p, Native950SmithingAssets.Row row) {
        if (row == null || row.gate != GATE) return null;
        String q = questFor(row.id);
        return q == null ? null : quest(p, q, "smith that");
    }
    /** Cache cross-check of a SKILLS15 roster row: name, level, XP, progress, quantity, tool, station (param 7803), inputs. */
    static boolean validRow(Native950SmithingAssets.Row r) {
        if (r == null || r.gate != GATE || !Native950SmithingAssets.item(r.id) || !Native950SmithingAssets.item(r.bar) || r.burial || r.set || r.metalBank) return false;
        if (r.station != Native950SmithingAssets.ANVIL && r.station != BARBARIAN) return false;
        if (r.quantity < 1 || r.quantity > 1000 || r.progress < 1 || r.progress > 100000 || r.inputs == null || r.inputs.length == 0) return false;
        if (r.tool != HAMMER || !Native950SmithingAssets.item(r.tool)) return false;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(r.id);
        if (d.getCSOpcode(2640, 0) != 14 || d.getCSOpcode(2641, 0) != 62 || d.getCSOpcode(2645, 0) != r.level || d.getCSOpcode(7801, 0) != r.progress
                || d.getCSOpcode(2653, 1) != r.quantity || d.getCSOpcode(2697, -1) / 10.0 != r.xp || d.getCSOpcode(2650, 0) != r.tool || !d.name.equals(r.name)) return false;
        if (d.getCSOpcode(7803, 0) != (r.station == BARBARIAN ? 2 : 0)) return false;
        Map<Integer, Integer> actual = new TreeMap<>(), expected = new TreeMap<>();
        for (int i = 0; i < 10; i++) { int id = d.getCSOpcode(2655 + i, 0), n = d.getCSOpcode(2665 + i, 0); if (id > 0) actual.merge(id, n, Integer::sum); }
        for (int i = 0; i < 10; i++) {
            int st = d.getCSOpcode(2675 + i, 0); if (st <= 0) continue;
            if (!Native950SmithingAssets.pin("struct." + st)) return false;
            RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(st);
            actual.merge(m.getIntValue(2656), m.getIntValue(2666), Integer::sum);
        }
        for (Native950SmithingAssets.Ingredient i : r.inputs) { if (!Native950SmithingAssets.item(i.id) || i.amount < 1) return false; expected.merge(i.id, i.amount, Integer::sum); }
        return actual.equals(expected);
    }
    /** Revenant bane rows: the cache structs accept any corrupt Statius/Vesta weapon (43384/43385) or armour piece (43386). */
    static final int[] CORRUPT_WEAPONS = {13929, 13926, 13923}, CORRUPT_ARMOUR = {13908, 13920, 13914, 13911, 13917};
    static Native950Production.Recipe decorate(Native950Production.Recipe recipe, Native950SmithingAssets.Row row) {
        if (row == null || row.gate != GATE) return recipe;
        for (Native950SmithingAssets.Ingredient in : row.inputs) {
            if (in.id == CORRUPT_WEAPONS[0]) recipe = recipe.withAlternatives(CORRUPT_WEAPONS[0], Arrays.copyOfRange(CORRUPT_WEAPONS, 1, CORRUPT_WEAPONS.length));
            if (in.id == CORRUPT_ARMOUR[0]) recipe = recipe.withAlternatives(CORRUPT_ARMOUR[0], Arrays.copyOfRange(CORRUPT_ARMOUR, 1, CORRUPT_ARMOUR.length));
        }
        final Native950SmithingAssets.Row gated = row;
        return recipe.withGate(pl -> refusal(pl, gated));
    }

    // ------------------------------------------------------------------ instant anvil rows
    /**
     * {product, ticks, quest index (-1 none), extra requirement skill (-1 none), its level}. Level, XP and inputs come from
     * the cache (2645/2697/2655..); ticks from each item's wiki creation infobox: Godsword blade "ticks = 2", Dragon sq shield
     * "ticks = 5", Dragonfire shield "ticks = 8" (ward/deflector/shroud share the anvil recipe), Divine spirit shield "ticks = 6"
     * ("This process requires level 90 Prayer and 85 Smithing"), malevolent armour (wiki silent on ticks: APPROX 2, the
     * shortest published combine cadence).
     */
    static final int[][] INSTANT = {
            {11690, 2, -1, -1, 0},
            {1187, 5, 0, -1, 0},
            {11284, 8, -1, -1, 0}, {25559, 8, -1, -1, 0}, {25562, 8, -1, -1, 0}, {55212, 8, -1, -1, 0},
            {13738, 6, 1, Skills.PRAYER, 90}, {13740, 6, 1, Skills.PRAYER, 90}, {13742, 6, 1, Skills.PRAYER, 90}, {13744, 6, 1, Skills.PRAYER, 90},
            {30005, 2, -1, -1, 0}, {30008, 2, -1, -1, 0}, {30011, 2, -1, -1, 0},
    };
    static final String[] INSTANT_QUESTS = {"Legends' Quest", "Summer's End"};
    /**
     * Dragonkin anvil rows (wiki infoboxes, "facility = Dragonkin anvil"): dragon platebody (90 Smithing, 2,000 XP, the three
     * ruined parts and a blast fusion hammer, While Guthix Sleeps; "Creating one requires three hammer strikes": APPROX 6 ticks),
     * pickaxe of earth and song (90, 900 XP, imcando + crystal pickaxe + blast fusion hammer, "ticks = 1"; Birthright of the
     * Dwarves, Plague's End, While Guthix Sleeps) and hatchet of ember and glade (90, imcando + crystal hatchet + Shard of the
     * Lumberjack, "ticks = 0", "skill1exp = 0" - the wiki's 0 XP wins over the cache record's 900; same three quests).
     * {product, ticks, xp override x10 (-1 = cache)}; the plain imcando/crystal tools only (augmented inputs: LIMIT).
     */
    static final int[][] DRAGONKIN_ROWS = {{14479, 6, -1}, {44834, 1, -1}, {58244, 1, 0}};
    static final String[][] DRAGONKIN_QUESTS = {{"While Guthix Sleeps"}, {"Birthright of the Dwarves", "Plague's End", "While Guthix Sleeps"}, {"Birthright of the Dwarves", "Plague's End", "While Guthix Sleeps"}};
    /** The plain tool each cache struct names canonically (7763): imcando/crystal pickaxe and hatchet. */
    static final Map<Integer, Integer> CANONICAL = new HashMap<>();
    static { CANONICAL.put(43390, 29522); CANONICAL.put(43389, 32646); CANONICAL.put(29042, 54890); CANONICAL.put(29041, 32645); }
    private static List<Native950Production.Recipe> dragonkin;
    static synchronized List<Native950Production.Recipe> dragonkinRecipes() {
        if (dragonkin != null) return dragonkin;
        List<Native950Production.Recipe> list = new ArrayList<>();
        for (int r = 0; r < DRAGONKIN_ROWS.length; r++) {
            int id = DRAGONKIN_ROWS[r][0];
            if (!Native950SmithingAssets.item(id)) return Collections.emptyList();
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            if (d.getCSOpcode(2646, 0) != DRAGONKIN || d.getCSOpcode(2640, 0) != 14) return Collections.emptyList();
            List<Item> inputs = new ArrayList<>();
            for (int i = 0; i < 10; i++) { int in = d.getCSOpcode(2655 + i, 0), n = d.getCSOpcode(2665 + i, 0); if (in > 0) { if (!Native950SmithingAssets.item(in)) return Collections.emptyList(); inputs.add(new Item(in, n)); } }
            for (int i = 0; i < 10; i++) { int st = d.getCSOpcode(2675 + i, -1); if (st < 0) continue; Integer tool = CANONICAL.get(st); if (tool == null || !Native950SmithingAssets.item(tool)) return Collections.emptyList(); inputs.add(new Item(tool, 1)); }
            int xp = DRAGONKIN_ROWS[r][2] >= 0 ? DRAGONKIN_ROWS[r][2] : d.getCSOpcode(2697, -1), tool = d.getCSOpcode(2650, 0);
            Native950Production.Recipe recipe = new Native950Production.Recipe(d.name, Skills.SMITHING, d.getCSOpcode(2645, 0), xp / 10.0, 22143, DRAGONKIN_ROWS[r][1],
                    inputs.toArray(new Item[0]), new Item[]{new Item(id, 1)}, tool > 0 ? new int[]{tool} : new int[0]);
            final String[] qs = DRAGONKIN_QUESTS[r];
            recipe = recipe.withGate(pl -> { for (String q : qs) { String why = quest(pl, q, "smith that"); if (why != null) return why; } return null; });
            list.add(recipe);
        }
        dragonkin = Collections.unmodifiableList(list);
        return dragonkin;
    }
    /** Extra choices an ordinary anvil offers: the 31 anvil roster rows (43 minus 12 barbarian) and the 13 instant rows. */
    static final int ANVIL_CHOICES = 31 + 13;
    private static List<Native950Production.Recipe> instant;
    /** The instant rows built from the cache records; empty when an id is not pinned. */
    static synchronized List<Native950Production.Recipe> instantRecipes() {
        if (instant != null) return instant;
        List<Native950Production.Recipe> list = new ArrayList<>();
        for (int[] spec : INSTANT) {
            int id = spec[0];
            if (!Native950SmithingAssets.item(id)) return Collections.emptyList();
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            List<Item> inputs = new ArrayList<>();
            for (int i = 0; i < 10; i++) { int in = d.getCSOpcode(2655 + i, 0), n = d.getCSOpcode(2665 + i, 0); if (in > 0) { if (!Native950SmithingAssets.item(in) || n < 1) return Collections.emptyList(); inputs.add(new Item(in, n)); } }
            int tool = d.getCSOpcode(2650, 0), level = d.getCSOpcode(2645, 0), xp = d.getCSOpcode(2697, -1);
            if (inputs.isEmpty() || level < 1 || xp < 0 || d.getCSOpcode(2640, 0) != 14) return Collections.emptyList();
            Native950Production.Recipe r = new Native950Production.Recipe(d.name, Skills.SMITHING, level, xp / 10.0, 22143, spec[1],
                    inputs.toArray(new Item[0]), new Item[]{new Item(id, 1)}, tool > 0 ? new int[]{tool} : new int[0]);
            if (spec[3] >= 0) r = r.withRequirement(spec[3], spec[4]);
            if (spec[2] >= 0) { final String q = INSTANT_QUESTS[spec[2]]; r = r.withGate(pl -> quest(pl, q, "smith that")); }
            list.add(r);
        }
        instant = Collections.unmodifiableList(list);
        return instant;
    }
    /** Anvil menu choices for the instant rows: the ordinary anvil's or the dragonkin anvil's. */
    static List<Native950ProductionMenu.Choice> anvilChoices(Player p, WorldObject anvil) {
        List<Native950ProductionMenu.Choice> list = new ArrayList<>();
        int kind = Native950Smithing.stationKind(anvil);
        for (Native950Production.Recipe recipe : kind == DRAGONKIN ? dragonkinRecipes() : kind == Native950SmithingAssets.ANVIL ? instantRecipes() : Collections.<Native950Production.Recipe>emptyList()) {
            final WorldObject captured = new WorldObject(anvil);
            list.add(new Native950ProductionMenu.Choice(recipe.productName() + " (level " + recipe.level + ")", recipe, n -> {
                if (!Native950Smithing.inReach(p, captured)) return;
                p.setNextFaceWorldTile(captured);
                p.getActionManager().setAction(new Native950ProductionAction(recipe, n) {
                    @Override protected boolean environment(Player player) { return Native950Smithing.inReach(player, captured); }
                });
            }));
        }
        return list;
    }

    // ------------------------------------------------------------------ furnace rows
    /**
     * Blurite bar (wiki Blurite bar: furnace, level 10, 2 XP, "ticks = 4", The Knight's Sword) and obsidian bar (wiki Obsidian
     * bar: furnace, level 80, 50 XP, "ticks = 2", The Brink of Extinction, 12 obsidian shards). Levels/XP/inputs read from the
     * cache records (2645/2697/2655..).
     */
    static final int[][] FURNACE = {{9467, 4}, {26123, 2}};
    static final String[] FURNACE_QUESTS = {"The Knight's Sword", "The Brink of Extinction"};
    private static List<Native950Production.Recipe> furnace;
    static synchronized List<Native950Production.Recipe> furnaceRecipes() {
        if (furnace != null) return furnace;
        List<Native950Production.Recipe> list = new ArrayList<>();
        for (int i = 0; i < FURNACE.length; i++) {
            int id = FURNACE[i][0];
            if (!Native950SmithingAssets.item(id)) return Collections.emptyList();
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            int in = d.getCSOpcode(2655, 0), n = d.getCSOpcode(2665, 0), level = d.getCSOpcode(2645, 0), xp = d.getCSOpcode(2697, -1);
            if (d.getCSOpcode(2641, 0) != 61 || in < 1 || n < 1 || !Native950SmithingAssets.item(in) || level < 1 || xp < 0) return Collections.emptyList();
            final String q = FURNACE_QUESTS[i];
            list.add(new Native950Production.Recipe(d.name, Skills.SMITHING, level, xp / 10.0, 32626, FURNACE[i][1],
                    new Item[]{new Item(in, n)}, new Item[]{new Item(id, 1)}).withMetalBank().withGate(pl -> quest(pl, q, "smelt that")));
        }
        furnace = Collections.unmodifiableList(list);
        return furnace;
    }
    // ------------------------------------------------------------------ achievements
    /**
     * Work on Your Artisan (2875: Quick Repairs 328, Repair Expert 327, Solemn Smith tiers on varbit 43051, Ceremonial Swordsmith
     * I-V 334-338, Golden 332, Royale 333, Restocking 28413, Sword Orders 28414) and Work on Your Artisan II (2876: varp 8228
     * bits 18/20/22 for the three outfits) - the cache's own completion variables, fed from the tag-147 unlock bits.
     * Called from Native950AchievementSources' smithing sync.
     */
    static void achievements(Player p) {
        int u = Native950SmithingWorkshop.saved(p)[1];
        Native950AchievementSources.value(p, 2875, 0, (u & Native950SmithingWorkshop.UNLOCK_QUICK) != 0 ? 1 : 0);
        Native950AchievementSources.value(p, 2875, 1, (u & Native950SmithingWorkshop.UNLOCK_EXPERT) != 0 ? 1 : 0);
        Native950AchievementSources.value(p, 2875, 2, Native950SmithingWorkshop.solemnTiers(p));
        for (int t = 0; t < 5; t++) Native950AchievementSources.value(p, 2875, 7 + t, (u >>> (Native950SmithingWorkshop.SWORDSMITH_SHIFT + t) & 1));
        Native950AchievementSources.value(p, 2875, 12, (u & Native950SmithingWorkshop.GOLDEN_CANNON) != 0 ? 1 : 0);
        Native950AchievementSources.value(p, 2875, 13, (u & Native950SmithingWorkshop.ROYALE_CANNON) != 0 ? 1 : 0);
        Native950AchievementSources.value(p, 2875, 14, (u & Native950SmithingWorkshop.RESTOCKING_CANNON) != 0 ? 1 : 0);
        Native950AchievementSources.value(p, 2875, 15, (u & Native950SmithingWorkshop.SWORD_ORDERS) != 0 ? 1 : 0);
        Native950AchievementSources.value(p, 2876, 0, (u & Native950SmithingWorkshop.NECTURION) != 0 ? 1 : 0);
        Native950AchievementSources.value(p, 2876, 1, (u & Native950SmithingWorkshop.INVICTUM) != 0 ? 1 : 0);
        Native950AchievementSources.value(p, 2876, 2, (u & Native950SmithingWorkshop.AETHERIUM_OUTFIT) != 0 ? 1 : 0);
    }
    /** Ritual of the Murderbat (2872): "Tune a bane sword or two-handed sword." - any tuned bane sword/2h (not the shields). */
    static final Set<Integer> TUNED_SWORDS = new HashSet<>(Arrays.asList(45321, 45328, 45335, 45349, 45356, 45363, 45377, 45384, 45391));
    /** Anvil-project completion hook (Native950SmithingAction.finish). */
    static void completed(Player p, Native950SmithingAssets.Row row) {
        if (p != null && row != null && TUNED_SWORDS.contains(row.id)) Native950AchievementEvents.mark(p, 2872, 0);
        Native950SmithingSkills15Swords.completed(p, row);
    }

    /** Fixed smelting duration of a SKILLS15 furnace row, or -1. */
    static int smeltingTicks(int bar) { for (int[] f : FURNACE) if (f[0] == bar) return f[1]; return -1; }
}
