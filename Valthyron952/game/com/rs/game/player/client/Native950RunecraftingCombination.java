package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.Utils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Combination runes.
 *
 * RS3 wiki, Combination runes: "players need to bring equal amounts of pure essence and one type of
 * elemental runes, a talisman for the same type of rune, and a talisman, tiara, or the wicked hood
 * ... to enter the altar for the opposite type of rune ... The players must use the runes or
 * talisman on the runecrafting altar. The pure essence, elemental runes, and talisman will be
 * consumed ... each individual combination rune has only a 50% chance of being successfully
 * created; any failed runes are simply destroyed with no experience being given. A binding necklace
 * raises this chance to 100%, although the necklace is destroyed after 15 uses."
 *
 * Experience is per altar: the "Low rune" column is the lower-level of the two altars and the
 * "High rune" column the higher-level one. Output is always one rune per essence - the multiple-rune
 * table never applies. A tiara does not work as the consumed ingredient, and neither does the
 * elemental talisman.
 */
public final class Native950RunecraftingCombination {
    public static final int BINDING_NECKLACE = 5521, NECKLACE_CHARGES = 15;
    private static final Object KEY = new Object();

    private Native950RunecraftingCombination() { }

    /** lowRune/highRune are the runes of the lower- and higher-level of the two altars. */
    public enum Recipe {
        MIST (4695,  6, 556, 555, 8.0, 8.5),
        DUST (4696, 10, 556, 557, 8.3, 9.0),
        MUD  (4698, 13, 555, 557, 9.3, 9.5),
        SMOKE(4697, 15, 556, 554, 8.5, 9.5),
        STEAM(4694, 19, 555, 554, 9.3, 10.0),
        LAVA (4699, 23, 557, 554, 10.0, 10.5);
        public final int product, level, lowRune, highRune;
        public final double lowXp, highXp;
        Recipe(int product, int level, int lowRune, int highRune, double lowXp, double highXp) {
            this.product = product; this.level = level; this.lowRune = lowRune;
            this.highRune = highRune; this.lowXp = lowXp; this.highXp = highXp;
        }
        /** XP for one rune crafted at the altar whose own rune is altarRune. */
        public double xpAt(int altarRune) { return altarRune == lowRune ? lowXp : highXp; }
        /** The elemental rune that must be supplied at the altar whose own rune is altarRune. */
        public int ingredientAt(int altarRune) { return altarRune == lowRune ? highRune : lowRune; }
    }

    /** Elemental talisman for air/water/earth/fire; the elemental talisman 5516 is not accepted. */
    public static int talismanFor(int elementalRune) {
        switch (elementalRune) {
            case 556: return 1438; // air
            case 555: return 1444; // water
            case 557: return 1440; // earth
            case 554: return 1442; // fire
            default: return 0;
        }
    }

    public static boolean isElementalAltarRune(int rune) { return talismanFor(rune) != 0; }

    /** The recipe made at an altar from a supplied elemental rune (or its talisman). */
    public static Recipe recipe(int altarRune, int suppliedRune) {
        if (!isElementalAltarRune(altarRune) || !isElementalAltarRune(suppliedRune) || altarRune == suppliedRune) return null;
        for (Recipe recipe : Recipe.values())
            if ((recipe.lowRune == altarRune && recipe.highRune == suppliedRune)
                    || (recipe.highRune == altarRune && recipe.lowRune == suppliedRune)) return recipe;
        return null;
    }

    /** True when itemId is an elemental rune or its talisman that this altar can bind. */
    public static Recipe forItem(Native950Runecrafting.Altar altar, int itemId) {
        if (altar == null || !isElementalAltarRune(altar.rune)) return null;
        for (int rune : new int[]{554, 555, 556, 557})
            if (itemId == rune || itemId == talismanFor(rune)) return recipe(altar.rune, rune);
        return null;
    }

    public static int charges(Player p) {
        Object value = p.getTemporaryAttributtes().get(KEY);
        return value instanceof Integer ? (Integer) value : NECKLACE_CHARGES;
    }

    public static int validateCharges(int charges) {
        if (charges < 0 || charges > NECKLACE_CHARGES) throw new IllegalArgumentException("Invalid binding necklace charges");
        return charges;
    }

    public static void restoreCharges(Player p, int charges) {
        if (p != null) p.getTemporaryAttributtes().put(KEY, validateCharges(charges));
    }

    /**
     * Bind one batch. Essence and elemental runes are consumed one-for-one and a single talisman is
     * spent for the batch, matching the binding necklace's "One charge is used per batch ... instead
     * of ... for each rune crafted".
     */
    public static boolean craft(Player p, WorldObject object, int usedItemId) {
        Native950Runecrafting.Altar altar = Native950Runecrafting.definition(object);
        Recipe recipe = forItem(altar, usedItemId);
        if (p == null || !p.isNative950() || altar == null || recipe == null) return false;
        if (!Native950Runecrafting.stationary(p) || p.getNextWalkDirection() != -1 || p.hasTeleported()
                || !Native950Mining.current(object) || !Native950Mining.inReach(p, object)) return false;
        if (p.getSkills().getLevel(Skills.RUNECRAFTING) < recipe.level) {
            p.sendMessage("You need a Runecrafting level of " + recipe.level + " to bind these runes.");
            return false;
        }
        int ingredient = recipe.ingredientAt(altar.rune), talisman = talismanFor(ingredient);
        if (Native950Runecrafting.verifiedItem(recipe.product) == null
                || Native950Runecrafting.verifiedItem(ingredient) == null
                || Native950Runecrafting.verifiedItem(talisman) == null) return false;
        boolean imbued = Native950LunarSpells.imbued(p); // SKILLS11 magic: Magic Imbue - no talisman for 12 seconds
        if (!imbued && !p.getInventory().containsItem(talisman, 1)) {
            p.sendMessage("You need a " + Native950Skilling.itemType(p, talisman).name.toLowerCase(Locale.ROOT)
                    + " to bind these runes.");
            return false;
        }
        int essence = p.getInventory().getAmountOf(Native950RunecraftingPouches.PURE_ESSENCE);
        int pouched = Native950RunecraftingPouches.available(p, Native950RunecraftingPouches.PURE_ESSENCE);
        int runes = p.getInventory().getAmountOf(ingredient);
        int batch = Math.min(essence + pouched, runes);
        if (batch <= 0) {
            p.sendMessage("You need pure essence and an equal number of "
                    + Native950Skilling.itemType(p, ingredient).name.toLowerCase(Locale.ROOT) + "s.");
            return false;
        }
        boolean guaranteed = p.getEquipment().getAmuletId() == BINDING_NECKLACE
                && Native950Runecrafting.verifiedItem(BINDING_NECKLACE) != null && charges(p) > 0;
        int made = 0;
        for (int i = 0; i < batch; i++) if (guaranteed || Utils.random(2) == 0) made++;

        int fromBackpack = Math.min(batch, essence);
        List<Item> consumed = new ArrayList<>();
        if (fromBackpack > 0) consumed.add(new Item(Native950RunecraftingPouches.PURE_ESSENCE, fromBackpack));
        consumed.add(new Item(ingredient, batch));
        if (!imbued) consumed.add(new Item(talisman, 1)); // SKILLS11 magic: Magic Imbue
        Item[] produced = made > 0 ? new Item[]{new Item(recipe.product, made)} : new Item[0];
        if (!Native950RunecraftingPouchTxn.exchange(p,consumed.toArray(new Item[0]),produced,batch-fromBackpack,0,0)) {
            p.sendMessage("Your backpack cannot hold the bound runes."); return false;
        }
        if (made > 0) {
            Native950AchievementEvents.runes(p,produced);
            double xp = recipe.xpAt(altar.rune) * made * Native950Runecrafting.savvyMultiplier(p);
            p.getSkills().addXp(Skills.RUNECRAFTING, xp);
            // Runecrafting urns do not collect remnants from combination runes (wiki, Runecrafting urns).
            p.addRunesMade(made);
        }
        p.setNextAnimation(new Animation(791)); p.setNextGraphics(new Graphics(186, 0, 110));
        String product = Native950Skilling.itemType(p, recipe.product).name.toLowerCase(Locale.ROOT);
        Native950RunecraftingProgress.crafted(p, batch, batch, Native950BossRandom.live());
        p.sendMessage(guaranteed ? "You bind the temple's power into " + made + " " + product + "s."
                : "You attempt to bind the runes; " + made + " of " + batch + " " + product + "s survive.");
        if (guaranteed) spendCharge(p);
        return true;
    }

    /**
     * "One charge is used per batch of combination runes crafted ... tracked by player instead of by
     * item". This port cannot consume a worn item from inside a skill action, so a spent necklace
     * stays equipped but inert instead of being destroyed - see reports/runecrafting.md.
     */
    private static void spendCharge(Player p) {
        int left = charges(p) - 1;
        restoreCharges(p, Math.max(0, left));
        if (left <= 0) p.sendMessage("Your binding necklace crumbles; remove it and wear another to keep binding every rune.");
    }

    public static List<Native950ItemCatalog.Entry> itemEntries() {
        List<Native950ItemCatalog.Entry> entries = new ArrayList<>();
        java.util.LinkedHashSet<Integer> ids = new java.util.LinkedHashSet<>();
        for (Recipe recipe : Recipe.values()) ids.add(recipe.product);
        for (int rune : new int[]{554, 555, 556, 557}) { ids.add(rune); ids.add(talismanFor(rune)); }
        ids.add(BINDING_NECKLACE);
        for (int id : ids) {
            Native950ItemCatalog.Entry entry = Native950Runecrafting.verifiedItem(id);
            if (entry != null) entries.add(entry);
        }
        return entries;
    }

    public static void verifyCacheBindings() {
        for (Recipe recipe : Recipe.values()) {
            if (Native950Runecrafting.verifiedItem(recipe.product) == null)
                throw new IllegalStateException("Unverified 950 combination rune " + recipe.product);
            if (recipe(recipe.lowRune, recipe.highRune) != recipe || recipe(recipe.highRune, recipe.lowRune) != recipe)
                throw new IllegalStateException("Combination table is not symmetric for " + recipe);
        }
        if (Native950Runecrafting.verifiedItem(BINDING_NECKLACE) == null)
            throw new IllegalStateException("Unverified 950 binding necklace");
    }
}
