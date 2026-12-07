package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

/**
 * SKILLS15 Fletching pass (4 Oct 2026): boosts, tools, transcript lines, knife-variant sequences and unlocks the RS3 wiki
 * documents and the earlier native Fletching paths did not carry. Every number cites its wiki page; every id is pinned in
 * {@code fletching-fourthpass-950.properties} and checked by name against dumps/items.txt.
 *
 * <ul>
 *   <li><b>Fletcher's outfit</b> (wiki "Fletcher's outfit"): "Each piece equipped provides a 1% experience boost to
 *       Fletching. When all five pieces are worn there is an additional 1% set bonus which gives a total experience boost
 *       of 6%." Native addXp has no outfit hook, so ordinary Fletching gave none (the protean path had its own).</li>
 *   <li><b>Amulet of Offerings</b> 57527 (wiki "Amulet of Offerings"): "providing a 3% bonus to any Crafting and
 *       Fletching experience gained, which stacks with the ... fletcher's outfit".</li>
 *   <li><b>Amulet of Fletcher's Offerings</b> 57532 (wiki): "Players receive 10% more base Fletching experience when
 *       fletching items, with one charge used for each Fletching action"; "Fletched results are automatically sacrificed";
 *       "starting with 1,000 charges"; recharged "with moonstone dust at a rate of 10 charges per dust", a moonstone
 *       "will fill the amulet to 1,000 charges". Exceptions (protean logs, scrimshaws, martial items) use other paths.</li>
 *   <li><b>Fenshell knife</b> 63901 (wiki "Fenshell knife"): a fletching knife; "When wielded, it provides a 7% chance to
 *       save resources when fletching", message "Your Fenshell Knife saves you some resources." Cache param 9495 = 1 is the
 *       same flag the crystal knife carries.</li>
 *   <li><b>Transcript:Fletching</b>: "You add a string to the bow." / "You attach the stock to the limbs and create an
 *       unstrung crossbow."</li>
 *   <li><b>Black stone arrows</b> (wiki): "must first be purchased for 350,000 Dungeoneering tokens from the Daemonheim
 *       Rewards shop" - saved as bit 0 of feature tag {@link #TAG} (this skill's reserved range 365-369).</li>
 *   <li><b>Knife variants</b>: the cache holds the crystal knife and fenshell knife versions of the carving sequences
 *       (same 70 frames and frame sounds 17197/57730, the special knife model held): crystal 25184 (logs) 25185 (magic logs)
 *       36443 (eternal magic logs) 25188 (no log) 25187; fenshell 38225 38228 38229 38226 38227. CACHE-PROVEN by held item.</li>
 * </ul>
 */
public final class Native950FletchingSkills15 {
    public static final int TAG = 365;
    public static final int BLACK_STONE_ARROWS = 1;
    public static final int BLACK_STONE_ARROWS_ITEM = 47501, BLACK_STONE_COST = 350000;
    public static final int KNIFE = 946, FENSHELL_KNIFE = 63901;
    public static final int AMULET_OF_OFFERINGS = 57527, FLETCHERS_OFFERINGS = 57532, MOONSTONE_DUST = 57546, MOONSTONE = 56400;
    public static final int OFFERING_CHARGES = 1000, DUST_CHARGES = 10;
    /** Fletcher's headwear, chestpiece, legwear, gloves, boots (dumps/items.txt 36899, 36898, 36897, 36896, 36895). */
    static final int[][] OUTFIT = {{Equipment.SLOT_HAT, 36899}, {Equipment.SLOT_CHEST, 36898}, {Equipment.SLOT_LEGS, 36897},
            {Equipment.SLOT_HANDS, 36896}, {Equipment.SLOT_FEET, 36895}};
    static final String FENSHELL_SAVE = "Your Fenshell Knife saves you some resources.";
    static final String STRING_BOW = "You add a string to the bow.";
    static final String JOIN_CROSSBOW = "You attach the stock to the limbs and create an unstrung crossbow.";
    static DoubleSupplier random = () -> ThreadLocalRandom.current().nextDouble();
    private static final Object CONTEXT = new Object();

    private Native950FletchingSkills15() { }

    // ---------------------------------------------------------------- boosts

    /** Fletcher's outfit: 1% per piece, +1% with all five (6%). */
    static double outfit(Player p) {
        if (p == null || p.getEquipment() == null) return 0;
        int pieces = 0;
        for (int[] row : OUTFIT) { Item item = p.getEquipment().getItem(row[0]); if (item != null && item.getId() == row[1]) pieces++; }
        return (pieces + (pieces == OUTFIT.length ? 1 : 0)) / 100.0;
    }

    static Item amulet(Player p) { return p == null || p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_AMULET); }

    /** Remaining Fletcher's Offerings charges on the worn amulet (0 = inert until charged). */
    public static int offeringCharges(Item item) {
        if (item == null || item.getId() != FLETCHERS_OFFERINGS || item.getAmount() != 1) return 0;
        int n = item.getCharges();
        return n > 0 && n <= OFFERING_CHARGES ? n : 0;
    }

    /** The additive XP bonus the worn gear grants an ordinary Fletching completion. */
    public static double bonus(Player p) {
        Item neck = amulet(p);
        return passiveBonus(p) + (offeringCharges(neck) > 0 ? 0.10 : 0);
    }

    /**
     * Outfit and Amulet of Offerings only: paths that are not ordinary item completions (unfinished projects, shavings,
     * draconic shards) never consume Fletcher's Offerings charges, so they never get its +10% either (wiki exceptions:
     * "no charges are consumed, the fletching results (if any) are not consumed, and fletching xp is not increased").
     */
    public static double passiveBonus(Player p) {
        Item neck = amulet(p);
        return outfit(p) + (neck != null && neck.getId() == AMULET_OF_OFFERINGS ? 0.03 : 0);
    }

    // ---------------------------------------------------------------- one completion

    /** What one Recipe.complete exchanged; read back by {@link #produced} right after it. */
    private static final class Context {
        final Native950Production.Recipe recipe; final Item[] inputs; final int batches; final int outputId, baseline; final boolean offering;
        Context(Native950Production.Recipe recipe, Item[] inputs, int batches, int outputId, int baseline, boolean offering) {
            this.recipe = recipe; this.inputs = inputs; this.batches = batches; this.outputId = outputId; this.baseline = baseline; this.offering = offering;
        }
    }

    /**
     * Called by Native950Production.Recipe.complete after its material exchange for a Fletching recipe, before XP.
     * Returns the XP to award (base x (1 + outfit + amulet)), and remembers the exchange for {@link #produced}.
     */
    public static double completed(Player p, Native950Production.Recipe r, Item[] inputs, int batches, double base) {
        if (p == null || r == null || r.skill != Skills.FLETCHING) return base;
        int output = r.produced().length > 0 ? r.produced()[0].getId() : -1;
        int made = r.produced().length > 0 ? r.produced()[0].getAmount() * Math.max(1, batches) : 0;
        int baseline = output < 0 ? 0 : Math.max(0, p.getInventory().items.getNumberOf(output) - made);
        boolean offering = offeringCharges(amulet(p)) > 0 && output > 0;
        p.getTemporaryAttributtes().put(CONTEXT, new Context(r, inputs == null ? new Item[0] : inputs.clone(), Math.max(1, batches), output, baseline, offering));
        return base * (1 + bonus(p));
    }

    /** After the batch (Native950FletchingPerks.produced): transcript lines, fenshell save, offerings sacrifice. */
    static void produced(Player p, Native950Production.Recipe r) {
        Object stored = p.getTemporaryAttributtes().remove(CONTEXT);
        Context c = stored instanceof Context && ((Context) stored).recipe == r ? (Context) stored : null;
        String product = Native950FletchingPerks.name(r.produced()[0].getId()).toLowerCase(Locale.ROOT);
        if (Native950FletchingPerks.unstrungBowInput(r)) p.sendMessage(STRING_BOW);
        else if (product.endsWith("crossbow (unstrung)")) p.sendMessage(JOIN_CROSSBOW);
        if (c == null) return;
        if (wieldsFenshell(p) && c.inputs.length > 0 && random.getAsDouble() < 0.07) {
            Item[] refund = new Item[c.inputs.length];
            for (int i = 0; i < refund.length; i++) refund[i] = new Item(c.inputs[i].getId(), c.inputs[i].getAmount());
            if (Native950Skilling.giveItems(p, refund)) p.sendMessage(FENSHELL_SAVE, true);
        }
        if (c.offering) sacrifice(p, c);
    }

    /**
     * Knife on logs (Transcript:Crystal knife, the ordinary lines that precede its effects): "You carefully cut the wood
     * into [number] arrow shafts." for shafts, otherwise "You carefully cut the wood into: [Item]."
     */
    static void cut(Player p, Native950Production.Recipe r) {
        if (p == null || r == null || r.produced().length == 0) return;
        boolean knife = false, logs = false;
        for (int tool : r.tools()) knife |= tool == KNIFE;
        for (Item in : r.consumed()) logs |= Native950FletchingPerks.isLogs(in.getId());
        if (!knife || !logs) return;
        Item out = r.produced()[0];
        String name = Native950FletchingPerks.name(out.getId());
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith("shaft") && !lower.contains("headless")) p.sendMessage("You carefully cut the wood into " + out.getAmount() + " arrow shafts.", true);
        else p.sendMessage("You carefully cut the wood into: " + name + ".", true);
    }

    /** "Fletched results are automatically sacrificed"; one charge per Fletching action. */
    private static void sacrifice(Player p, Context c) {
        Item neck = amulet(p);
        int charges = offeringCharges(neck);
        if (charges < 1) return;
        int extra = p.getInventory().items.getNumberOf(c.outputId) - c.baseline;
        if (extra > 0) p.getInventory().deleteItem(c.outputId, extra);
        Item next = recharged(neck, charges - 1);
        p.getEquipment().getItems().set(Equipment.SLOT_AMULET, next);
        p.getEquipment().refresh(Equipment.SLOT_AMULET);
        // Transcript:Amulet of Fletcher's Offerings, "Fletching items" (colour #00FFFF) and "Running out of charges" (#FF0000).
        p.sendMessage("<col=00ffff>Your Amulet of Fletcher's Offerings accepts your offering, increasing your XP in return.</col>", true);
        if (charges - 1 == 0) p.sendMessage("<col=ff0000>Your Amulet of Fletcher's Offerings has run out of charges.</col>");
    }

    static Item recharged(Item source, int charges) {
        Item item = Native950ItemState.capture(source).materialize(FLETCHERS_OFFERINGS, 1);
        item.setCharges(Math.max(0, Math.min(OFFERING_CHARGES, charges)));
        item.generateUUID();
        return item;
    }

    // ---------------------------------------------------------------- tools and sequences

    public static boolean wieldsFenshell(Player p) {
        Item weapon = p == null || p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        return weapon != null && weapon.getId() == FENSHELL_KNIFE;
    }

    /** Fenshell knife carried or wielded stands in for a knife. */
    static boolean fenshell(Player p) {
        return wieldsFenshell(p) || p != null && p.getInventory() != null && p.getInventory().containsItem(FENSHELL_KNIFE, 1);
    }

    private static final int[][] CRYSTAL = {{24938, 25184}, {24943, 25184}, {24939, 25185}, {36442, 36443}, {24942, 25188}, {24941, 25187}};
    private static final int[][] FENSHELL = {{24938, 38225}, {24943, 38225}, {24939, 38228}, {36442, 38229}, {24942, 38226}, {24941, 38227}};

    /** The sequence a completed batch plays: the special knife's own variant where the cache has one. */
    public static int animation(Player p, Native950Production.Recipe r) {
        if (r == null || r.animation < 0 || r.skill != Skills.FLETCHING) return r == null ? -1 : r.animation;
        boolean knife = false;
        for (int tool : r.tools()) knife |= tool == KNIFE;
        if (!knife || p == null) return r.animation;
        int[][] table = wieldsFenshell(p) ? FENSHELL : Native950FletchingKnife.active(p) != null ? CRYSTAL : fenshell(p) ? FENSHELL : null;
        if (table == null) return r.animation;
        for (int[] row : table) if (row[0] == r.animation && Native950FletchingAssets.pin("sequence", row[1], 20, 7)) return row[1];
        return r.animation;
    }

    // ---------------------------------------------------------------- beaver familiar

    /**
     * Wiki Fletching, "Materials used": "The beaver acts as a knife (for fletching only). To fletch with a beaver you use
     * your log on your beaver." True while the player's own summoned familiar is the beaver.
     */
    static boolean beaver(Player p) {
        com.rs.game.npc.NPC npc = Native950Familiars.activeNpc(p);
        return npc != null && !npc.hasFinished() && "Beaver".equals(npc.getName());
    }

    /** Logs used on your own beaver open the knife-on-logs Make-X window. */
    public static boolean beaverKnife(Player p, com.rs.game.npc.NPC target, int itemId, Native950ProductionMenu menu) {
        if (p == null || target == null || menu == null || Native950Familiars.activeNpc(p) != target || !beaver(p)
                || !Native950FletchingPerks.isLogs(itemId)) return false;
        java.util.List<Native950Production.Recipe> recipes = Native950Production.pair(KNIFE, itemId);
        if (recipes.isEmpty()) return false;
        menu.open("Choose what to make", recipes);
        return true;
    }

    // ---------------------------------------------------------------- backpack options

    /**
     * The cache's own backpack options for the dinarrow chain: "'Flight'" on Tempered fungal shaft / Dinosaur 'propellant'
     * (wiki Headless dinarrow: "They can also be 'flighted'") and "Charge" on Dinarrow and the resonant anima (wiki Dinarrow
     * tooltip "Charge dinarrows with resonant anima"). Fungal bowstrings are spun at a spinning wheel, never flighted.
     */
    public static boolean optionAdmits(Native950Production.Recipe r, String option) {
        if (r == null || r.skill != Skills.FLETCHING || r.produced().length == 0) return false;
        String product = Native950FletchingPerks.name(r.produced()[0].getId()).toLowerCase(Locale.ROOT);
        if ("'flight'".equals(option)) return product.equals("headless dinarrow");
        if ("charge".equals(option)) return product.endsWith("arrow") && !product.equals("dinarrow") && !product.contains("headless");
        return false;
    }

    // ---------------------------------------------------------------- unlocks (feature tag 365)

    public static int unlocks(Player p) {
        byte[] data = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        return data == null || data.length != 1 ? 0 : data[0] & BLACK_STONE_ARROWS;
    }

    public static boolean unlocked(Player p, int bit) { return (unlocks(p) & bit) != 0; }

    static void unlock(Player p, int bit) {
        int bits = (unlocks(p) | bit) & BLACK_STONE_ARROWS;
        Native950FeatureState.put(p, TAG, bits == 0 ? null : new byte[]{(byte) bits});
    }

    /** Requirement 62/202 on record 47501. */
    static String blackStoneRefusal(Player p) {
        return unlocked(p, BLACK_STONE_ARROWS) ? null
                : "You need to buy the ability to fletch black stone arrows from the Daemonheim Rewards shop.";
    }

    /**
     * Daemonheim Rewards "Black stone arrows" row: the purchase is the recipe, not an arrow (wiki Black stone arrows).
     * Tokens are debited only after every check passes; refusals leave tokens and the unlock unchanged.
     */
    static String buyBlackStoneArrows(Player p, int price, java.util.function.BooleanSupplier current) {
        if (p == null || current == null || !current.getAsBoolean()) return "That reward purchase is no longer available.";
        if (unlocked(p, BLACK_STONE_ARROWS)) return "You have already unlocked the ability to fletch black stone arrows.";
        int tokens = Native950Dungeoneering.tokens(p);
        if (tokens < price) return "You need " + price + " Dungeoneering tokens to buy the Black stone arrows; you have " + tokens + ".";
        if (!Native950Dungeoneering.changeTokens(p, -price)) return "You cannot buy a reward right now.";
        unlock(p, BLACK_STONE_ARROWS);
        return "You can now fletch black stone arrows. Tokens left: " + Native950Dungeoneering.tokens(p) + ".";
    }

    /** Development grant for tests (never spends tokens). */
    static void grantBlackStoneArrows(Player p) { unlock(p, BLACK_STONE_ARROWS); }
}
