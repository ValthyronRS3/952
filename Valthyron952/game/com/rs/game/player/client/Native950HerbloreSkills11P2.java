package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.*;
import java.util.function.DoubleSupplier;

/**
 * SKILLS11P2 herblore: the pass-2 additions to the cache-driven Herblore table (RS3 wiki, read 29 Sep 2026).
 *
 * <p><b>Recipe completeness</b> - the wiki's Herblore recipes (Bucket {@code recipe} rows with {@code uses_skill = Herblore},
 * 565 rows) were diffed against the admitted cache records; the rows this pass admits carry their wiki gate here
 * ({@link #adjust}). Quests that are not native stay ungated, but each gate is one predicate below so it can be switched on.
 * <ul>
 * <li>Antisanguine (3) 60689 - level 15, 55 XP, "quest = Hearts of Sanguine" (wiki Antisanguine).</li>
 * <li>Super antisanguine (3) 64021 - level 55, 125 XP, "partial completion of Heralds of Crimson" (wiki Super antisanguine).</li>
 * <li>Extreme antisanguine (3) 64029 - level 85, 210 XP, "completion of Heralds of Crimson" (wiki Extreme antisanguine).</li>
 * <li>Relicym's balm (3) 4844 - level 8, 40 XP, Zogre Flesh Eaters to the point Sithik Ints explains the cure (wiki
 * Relicym's balm). Sanfew serum chain 10911 / 10919 / 10927 - level 65, 47.5 / 52.5 / 60 XP, "Partially complete: Zogre
 * Flesh Eaters" (wiki Mixture - step 1, Mixture - step 2, Sanfew serum).</li>
 * <li>Guthix balance: "Only a 3 dose restore potion may be used" (wiki Guthix balance (unfinished)) - the 1/2/4-dose cache
 * records are no longer admitted. XP stays 25 per step: the Guthix balance page contradicts itself (Creation infobox
 * skill1exp = 50, body text "Adding garlic gives the player 25 Herblore experience, and adding silver dust gives another 25")
 * and the cache record says 25, so the value corroborated by the page text and the cache is kept (coordinator review
 * 29 Sep). In Aid of the Myreque (not native) stays ungated.</li>
 * <li>Adrenaline renewal potion from an enhanced replenishment potion: 1,243 XP (Template:Adrenaline renewal potion/creation,
 * skill1exp = 1243; the cache record says 1,243.7).</li>
 * </ul>
 *
 * <p><b>Herblore master cape batches</b> (Template:Skill cape perks: "enables the batch creation of 5 overload or elder
 * overload potions for 4 sets of ingredients, alternatively 4 supreme overload potions for 3 sets of ingredients"; Herblore
 * master cape: "The xp granted and time required is multiplied based on the number of ingredients used"; Overload: "only
 * available when the Herblore master cape perk is active (worn ...)"; Overload, Creation "Batch": skill1lvl = 120,
 * skill1exp = 4000). Records 48967 / 49016 / 49041 (param 3860 = 5 / 4 / 5 outputs).</p>
 *
 * <p><b>Wasteless Herblore speed-up</b> (Scroll of cleansing): "A 1 in 8 (12.5%) chance that making a potion one tick faster
 * ... Your Wasteless Herblore trait speeds up the creation of this potion." - "it is actually the next queued potion that will
 * be mixed faster"; tars are not affected.</p>
 */
public final class Native950HerbloreSkills11P2 {
    private Native950HerbloreSkills11P2() { }

    public static final int ANTISANGUINE = 60689, SUPER_ANTISANGUINE = 64021, EXTREME_ANTISANGUINE = 64029;
    public static final int RELICYMS_BALM = 4844, MIXTURE_STEP_1 = 10911, MIXTURE_STEP_2 = 10919, SANFEW_SERUM = 10927;
    public static final int GUTHIX_BALANCE_3 = 7662;
    public static final int RENEWAL_FROM_REPLENISHMENT = 51048, RENEWAL_FROM_REPLENISHMENT_1 = 51049, RENEWAL_FROM_REPLENISHMENT_2 = 51050;
    public static final int BATCH_OVERLOAD = 48967, BATCH_SUPREME_OVERLOAD = 49016, BATCH_ELDER_OVERLOAD = 49041;
    public static final int HERBLORE_MASTER_CAPE = 31278;
    /** Tar is made with the Herblore skill but "The following are not affected by the scroll: ... tar" (Scroll of cleansing). */
    static final int[] TARS = {10142, 10143, 10144, 10145};
    public static final String SPEED_MESSAGE = "Your Wasteless Herblore trait speeds up the creation of this potion.";
    static final double SPEED_CHANCE = 1.0 / 8.0;
    /** Test seam: uniform [0,1) rolls for the speed-up. */
    static DoubleSupplier rolls = Math::random;

    // ------------------------------------------------------------------ quest predicates (one each; see class comment)

    /** Hearts of Sanguine is not native: ungated until its module lands. */
    static boolean heartsOfSanguine(Player p) { return true; }
    /** Heralds of Crimson (partial for the super potion, complete for the extreme one) is not native: ungated. */
    static boolean heraldsOfCrimson(Player p, boolean complete) { return true; }
    /** Zogre Flesh Eaters (Sithik Ints' cure stage) is not native: ungated. */
    static boolean zogreFleshEaters(Player p) { return true; }
    /** In Aid of the Myreque (started) is not native: ungated. */
    static boolean inAidOfTheMyreque(Player p) { return true; }

    // ------------------------------------------------------------------ recipe adjustments (called from Native950HerbloreAssets.build)

    /** Wiki-over-cache experience values, by record. */
    static final Map<Integer, Double> WIKI_XP;
    static {
        Map<Integer, Double> xp = new HashMap<Integer, Double>();
        xp.put(RENEWAL_FROM_REPLENISHMENT, 1243.0);
        xp.put(RENEWAL_FROM_REPLENISHMENT_1, 1243.0);
        xp.put(RENEWAL_FROM_REPLENISHMENT_2, 1243.0);
        WIKI_XP = Collections.unmodifiableMap(xp);
    }
    /** Batch records: {record, sets of ingredients (time multiplier), potions made}. */
    static final int[][] BATCHES = {{BATCH_OVERLOAD, 4, 5}, {BATCH_SUPREME_OVERLOAD, 3, 4}, {BATCH_ELDER_OVERLOAD, 4, 5},
            // SKILLS15 herblore: Herblore master cape: "Overload (3) (unfinished), supreme overload (6) (unfinished), and elder
            // overload potion (6) (unfinished) can all be finished in batches, of the same amounts" (Botanist's workbench records).
            {55960, 4, 5}, {55963, 3, 4}, {55966, 4, 5}};

    static int[] batch(int record) { for (int[] b : BATCHES) if (b[0] == record) return b; return null; }
    public static boolean batch(Native950Production.Recipe r) { return r != null && BATCH_RECIPES.containsKey(r); }
    private static final Map<Native950Production.Recipe, Boolean> BATCH_RECIPES = Collections.synchronizedMap(new IdentityHashMap<Native950Production.Recipe, Boolean>());

    /** Apply the wiki's experience, gate and batch timing to one freshly built row. Never returns null. */
    static Native950Production.Recipe adjust(Native950HerbloreAssets.Row row, Native950Production.Recipe recipe) {
        Double xp = WIKI_XP.get(row.record);
        if (xp != null) recipe = recipe.withXp(xp);
        switch (row.record) {
            case ANTISANGUINE:
                return recipe.withGate(p -> heartsOfSanguine(p) ? null : "You need to complete Hearts of Sanguine to make this potion.");
            case SUPER_ANTISANGUINE:
                return recipe.withGate(p -> heraldsOfCrimson(p, false) ? null : "You need to make further progress in Heralds of Crimson to make this potion.");
            case EXTREME_ANTISANGUINE:
                return recipe.withGate(p -> heraldsOfCrimson(p, true) ? null : "You need to complete Heralds of Crimson to make this potion.");
            case RELICYMS_BALM: case MIXTURE_STEP_1: case MIXTURE_STEP_2: case SANFEW_SERUM:
                return recipe.withGate(p -> zogreFleshEaters(p) ? null : "You need to make further progress in Zogre Flesh Eaters to make this potion.");
            case 7654: case GUTHIX_BALANCE_3:
                return recipe.withGate(p -> inAidOfTheMyreque(p) ? null : "You need to have started In Aid of the Myreque to make this potion.");
            default:
        }
        int[] b = batch(row.record);
        if (b != null) {
            // "The xp granted and time required is multiplied": a single potion takes (delay + 1) ticks.
            final int record = row.record; // SKILLS15 herblore: a workbench batch also needs the tier 3 workbench
            recipe = recipe.withDelay((recipe.delay + 1) * b[1] - 1).withGate(p -> Native950HerbloreSkills15.batchRefusal(record, p));
            BATCH_RECIPES.put(recipe, Boolean.TRUE);
        }
        return recipe;
    }

    /** Herblore master cape perk active: the cape is worn (Overload: "worn, present in max cape, or on the skillcape rack"). */
    public static boolean masterCape(Player p) {
        if (p == null || p.getEquipment() == null) return false;
        Item cape = p.getEquipment().getItem(Equipment.SLOT_CAPE);
        return cape != null && cape.getId() == HERBLORE_MASTER_CAPE;
    }
    static String batchRefusal(Player p) {
        if (p.getSkills().getLevelForXp(Skills.HERBLORE) < 120) return "You need level 120 Herblore to make potions in batches.";
        if (!masterCape(p)) return "You need to wear the Herblore master cape to make potions in batches.";
        return null;
    }
    /** A "Batch of ..." make-X display (cache record) shows only a batch row, and a batch row only a batch display. */
    public static boolean displayMismatch(Native950Production.Recipe r, int display) {
        if (r == null || r.skill != Skills.HERBLORE) return false;
        ItemDefinitions d = Native950CacheItems.definition(display);
        boolean batchDisplay = d != null && d.name != null && d.name.startsWith("Batch of ");
        return batchDisplay != batch(r);
    }
    /** The make-X menu only lists a batch recipe while the perk is active ("access to a new recipe in the make-X interface"). */
    public static boolean offered(Player p, Native950Production.Recipe r) { return !batch(r) || batchRefusal(p) == null; }

    /**
     * The wiki's first ingredient where the cache record lists it after the secondary (a struct-borne base potion is
     * appended last): Mixture - step 2 (mat1 = Mixture - step 1 (3)), Sanfew serum (mat1 = Mixture - step 2 (3)). "The
     * first ingredient of a potion's recipe cannot be saved" (Scroll of cleansing).
     */
    static boolean primaryInput(Native950Production.Recipe r, int id) {
        if (r == null || r.produced().length == 0) return false;
        int out = r.produced()[0].getId();
        return (out == MIXTURE_STEP_2 && id == MIXTURE_STEP_1) || (out == SANFEW_SERUM && id == MIXTURE_STEP_2);
    }

    // ------------------------------------------------------------------ Wasteless Herblore speed-up

    static boolean tar(Native950Production.Recipe r) {
        if (r == null || r.produced().length == 0) return false;
        int out = r.produced()[0].getId();
        for (int t : TARS) if (t == out) return true;
        return false;
    }
    /** A potion row the scroll of cleansing applies to: mixed (not cleaned/ground) and not tar. */
    public static boolean cleansingApplies(Native950Production.Recipe r) {
        return r != null && r.skill == Skills.HERBLORE && Native950HerbloreBoosts.potion(r) && !tar(r)
                && !Native950HerbloreSkills15.bench(r); // SKILLS15 herblore: "The scroll of cleansing and other ingredient-saving bonuses have no effect"
    }

    /**
     * SKILLS11P2 herblore hook (Native950ProductionAction.delay): the ticks until the NEXT queued potion. With Wasteless
     * Herblore a 1-in-8 roll takes one tick off it.
     */
    public static int delay(Player p, Native950Production.Recipe r, int base) {
        if (base < 1 || !cleansingApplies(r) || !Native950HerbloreBoosts.wasteless(p)) return base;
        if (rolls.getAsDouble() >= SPEED_CHANCE) return base;
        p.sendMessage(SPEED_MESSAGE);
        return base - 1;
    }

    /** Brooch of the Gods (both cache ids) worn: the portable well's extra-potion chance is doubled (Portable well). */
    public static final int[] BROOCH_OF_THE_GODS = {50462, 50464};
    public static boolean broochOfTheGods(Player p) {
        if (p == null || p.getEquipment() == null) return false;
        for (Item worn : p.getEquipment().getItems().getItems()) if (worn != null) for (int id : BROOCH_OF_THE_GODS) if (worn.getId() == id) return true;
        return false;
    }

    // ------------------------------------------------------------------ juju cooking potion

    /** Juju cooking potion (4)..(1), the juju vial, baked potato, strange potato, tuna and corn, juju gumbo. */
    public static final int[] JUJU_COOKING = {20010, 20009, 20008, 20007};
    public static final int JUJU_VIAL = 19996, BAKED_POTATO = 6701, STRANGE_POTATO = 19950, TUNA_AND_CORN = 7068, JUJU_GUMBO = 19949;

    /**
     * Juju cooking potion: "can be used on a baked potato to make a strange potato. Tuna and sweetcorn can then be added to make
     * juju gumbo ... One dose is used per potato." Strange potato: Cooking 1, 1 XP (wiki Infobox Recipe; cache record 19950
     * 2645=1, 2697=10). Juju gumbo: Cooking 68, 50 XP (wiki; cache record 19949 2645=68, 2697=500). The last dose leaves the
     * juju vial (Juju vial). Cadence: APPROX (wiki silent) one tick like other item-on-item cooking.
     */
    static void appendExtras(List<Native950Production.Recipe> rows) {
        if (!jujuCookingBound()) return;
        for (int dose = 1; dose <= 4; dose++) {
            int potion = JUJU_COOKING[dose - 1], left = dose == 1 ? JUJU_VIAL : JUJU_COOKING[dose - 2];
            rows.add(new Native950Production.Recipe("Make Strange potato", Skills.COOKING, 1, 1.0, Native950HerbloreAssets.MIX_ANIMATION, 1,
                    new Item[]{new Item(BAKED_POTATO, 1), new Item(potion, 1)}, new Item[]{new Item(STRANGE_POTATO, 1), new Item(left, 1)}));
        }
        rows.add(new Native950Production.Recipe("Make Juju gumbo", Skills.COOKING, 68, 50.0, Native950HerbloreAssets.MIX_ANIMATION, 1,
                new Item[]{new Item(STRANGE_POTATO, 1), new Item(TUNA_AND_CORN, 1)}, new Item[]{new Item(JUJU_GUMBO, 1)}));
    }
    private static boolean jujuCookingBound() {
        try {
            ItemDefinitions potato = Native950CacheItems.definition(STRANGE_POTATO), gumbo = Native950CacheItems.definition(JUJU_GUMBO);
            return potato != null && "Strange potato".equals(potato.name) && potato.getCSOpcode(2645, 0) == 1 && potato.getCSOpcode(2697, -1) == 10
                    && gumbo != null && "Juju gumbo".equals(gumbo.name) && gumbo.getCSOpcode(2645, 0) == 68 && gumbo.getCSOpcode(2697, -1) == 500;
        } catch (RuntimeException absent) { return false; }
    }

    // ------------------------------------------------------------------ cache verification

    public static void verifyCacheBindings() {
        name(ANTISANGUINE, "Antisanguine (3)"); name(SUPER_ANTISANGUINE, "Super antisanguine (3)"); name(EXTREME_ANTISANGUINE, "Extreme antisanguine (3)");
        name(RELICYMS_BALM, "Relicym's balm (3)"); name(MIXTURE_STEP_1, "Mixture - step 1 (3)"); name(MIXTURE_STEP_2, "Mixture - step 2 (3)");
        name(SANFEW_SERUM, "Sanfew serum (3)"); name(GUTHIX_BALANCE_3, "Guthix balance (3)"); name(HERBLORE_MASTER_CAPE, "Herblore master cape");
        name(BATCH_OVERLOAD, "Batch of overload (3)"); name(BATCH_SUPREME_OVERLOAD, "Batch of supreme overload potion (6)");
        name(BATCH_ELDER_OVERLOAD, "Batch of elder overload potion (6)");
        Native950HerbloreSkills11P2Decanting.verifyCacheBindings();
        if (!jujuCookingBound()) throw new IllegalStateException("Changed 950 juju cooking records");
        for (int d = 1; d <= 4; d++) name(JUJU_COOKING[d - 1], "Juju cooking potion (" + d + ")");
        name(BROOCH_OF_THE_GODS[0], "Brooch of the Gods"); name(BROOCH_OF_THE_GODS[1], "Brooch of the Gods");
        name(JUJU_VIAL, "Juju vial"); name(BAKED_POTATO, "Baked potato"); name(TUNA_AND_CORN, "Tuna and corn");
        for (int[] b : BATCHES) {
            ItemDefinitions d = Native950CacheItems.definition(b[0]);
            if (d.getCSOpcode(3860, 0) != b[2]) throw new IllegalStateException("Changed 950 Herblore batch output count " + b[0]);
        }
    }
    private static void name(int id, String name) {
        ItemDefinitions d = Native950CacheItems.definition(id);
        if (d == null || !name.equals(d.name)) throw new IllegalStateException("Changed 950 Herblore pass-2 item " + id + " (" + name + ")");
    }
}
