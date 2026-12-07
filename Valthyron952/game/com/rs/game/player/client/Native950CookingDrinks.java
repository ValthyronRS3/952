package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.Utils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * SKILLS15 cooking: drinking the brewed ales (glasses and calquat kegs) and the gnome cocktails. Every value is the item page's
 * own (RS3 wiki, fetched 4 Oct 2026), e.g. Asgarnian ale: "It heals 240 life points and temporarily boosts the Strength skill
 * by 2 + 1% (2 levels) and decreases the Attack skill by 2 + 5% (2-6 levels) when drunk"; a keg "has the exact same effects
 * as drinking a glass" (Cider (keg)). "x + y%" is x plus y% of the skill's base level (floored): a boost lifts the skill to at
 * most base + boost, a drain lowers the current level (never below 0).
 *
 * <p>APPROX (wiki silent): the drink message, an empty beer glass after a glass of ale (the legacy beer's own leftover), an
 * empty calquat keg after a keg's last pint and an empty cocktail glass after a cocktail; Wizard's mind bomb (m) heals the
 * Brewing table's 370 (its item page says 240, the Brewing and Cooking tables 370); Pigswill's "restores 30 summoning points"
 * is not modelled (LIMIT: no native summoning-point restore hook here).
 */
public final class Native950CookingDrinks {
    private Native950CookingDrinks() { }

    static final int BEER_GLASS = 1919, CALQUAT_KEG = 5769, COCKTAIL_GLASS = 2026;
    static final int DRINK = 18000, DRINK_COMBAT = 18003;

    static final class Drink {
        final String name; final int healLp; final int[][] boosts, drains; final int leftover;
        Drink(String name, int healLp, int[][] boosts, int[][] drains, int leftover) {
            this.name = name; this.healLp = healLp; this.boosts = boosts; this.drains = drains; this.leftover = leftover;
        }
    }

    private static final Map<Integer, Drink> DRINKS = new HashMap<Integer, Drink>();
    private static final int A = Skills.ATTACK, S = Skills.STRENGTH, D = Skills.DEFENCE;

    private static int[][] b(int... v) { int[][] out = new int[v.length / 3][]; for (int i = 0; i < out.length; i++) out[i] = new int[]{v[i * 3], v[i * 3 + 1], v[i * 3 + 2]}; return out; }

    /** An ale: its glass, its first keg (n-dose kegs are firstKeg + 2(n-1)), heal, boosts, drains. */
    private static void ale(String name, int glass, int firstKeg, int heal, int[][] boosts, int[][] drains) {
        DRINKS.put(glass, new Drink(name, heal, boosts, drains, BEER_GLASS));
        for (int n = 1; n <= 4; n++) DRINKS.put(firstKeg + 2 * (n - 1), new Drink(name, heal, boosts, drains, n == 1 ? CALQUAT_KEG : firstKeg + 2 * (n - 2)));
    }

    static {
        ale("cider", 5763, 5843, 140, b(Skills.FARMING, 1, 0), b(A, 2, 2, S, 2, 2));
        ale("mature cider", 5765, 5923, 170, b(Skills.FARMING, 2, 0), b(A, 3, 2, S, 3, 2));
        ale("dwarven stout", 1913, 5771, 190, b(Skills.MINING, 1, 1, Skills.SMITHING, 1, 1), b(A, 2, 4, S, 2, 4, D, 2, 4));
        ale("mature dwarven stout", 5747, 5851, 220, b(Skills.MINING, 2, 1, Skills.SMITHING, 2, 1), b(A, 3, 4, S, 3, 4, D, 3, 4));
        ale("Asgarnian ale", 1905, 5779, 240, b(S, 2, 1), b(A, 2, 5));
        ale("mature Asgarnian ale", 5739, 5859, 270, b(S, 3, 1), b(A, 3, 5));
        ale("Greenman's ale", 1909, 5787, 290, b(Skills.HERBLORE, 1, 0), b(A, 2, 4, D, 2, 4, S, 2, 4));
        ale("mature Greenman's ale", 5743, 5867, 320, b(Skills.HERBLORE, 2, 0), b(A, 3, 4, D, 3, 4, S, 3, 4));
        ale("Wizard's mind bomb", 1907, 5795, 340, b(Skills.MAGIC, 2, 2), b(A, 1, 5, D, 1, 5, S, 1, 5));
        ale("mature Wizard's mind bomb", 5741, 5875, 370, b(Skills.MAGIC, 3, 2), b(A, 2, 5, D, 2, 5, S, 2, 5));
        ale("dragon bitter", 1911, 5803, 390, b(S, 2, 1), b(A, 2, 5));
        ale("mature dragon bitter", 5745, 5883, 420, b(S, 3, 1), b(A, 3, 5));
        ale("moonlight mead", 2955, 5811, 440, b(), b());
        ale("mature moonlight mead", 5749, 5891, 470, b(), b());
        ale("Axeman's folly", 5751, 5819, 490, b(Skills.WOODCUTTING, 1, 1), b(A, 2, 2, S, 2, 2));
        ale("mature Axeman's folly", 5753, 5899, 520, b(Skills.WOODCUTTING, 2, 1), b(A, 3, 2, S, 3, 2));
        ale("Chef's delight", 5755, 5827, 540, b(Skills.COOKING, 1, 5), b(A, 2, 5, S, 2, 5));
        ale("mature Chef's delight", 5757, 5907, 570, b(Skills.COOKING, 2, 5), b(A, 3, 5, S, 3, 5));
        ale("Slayer's respite", 5759, 5835, 590, b(Skills.SLAYER, 2, 0), b(A, 2, 2, S, 2, 2));
        ale("mature Slayer's respite", 5761, 5915, 620, b(Skills.SLAYER, 4, 0), b(A, 3, 2, S, 3, 2));
        ale("pigswill", 28659, 28667, 1100, b(Skills.FARMING, 3, 0), b(A, 3, 0, S, 3, 0));
        ale("mature pigswill", 28661, 28675, 1100, b(Skills.FARMING, 4, 0), b(A, 3, 0, S, 3, 0));
        ale("mead", 60508, 60484, 160, b(Skills.AGILITY, 1, 1), b(D, 2, 2));
        ale("mature mead", 60510, 60500, 190, b(Skills.AGILITY, 2, 1), b(D, 3, 2));
        ale("Wendlewick ale", 60512, 60476, 270, b(Skills.PRAYER, 2, 1), b(S, 2, 4));
        ale("mature Wendlewick ale", 60514, 60492, 300, b(Skills.PRAYER, 3, 1), b(S, 3, 4));
        DRINKS.put(2084, new Drink("Fruit Blast", 150, b(), b(), COCKTAIL_GLASS));
        DRINKS.put(2048, new Drink("Pineapple Punch", 200, b(), b(), COCKTAIL_GLASS));
        DRINKS.put(2054, new Drink("Wizard Blizzard", 450, b(S, 1, 6), b(A, 3, 2), COCKTAIL_GLASS));
        DRINKS.put(2080, new Drink("Short Green Guy", 400, b(S, 1, 5), b(A, 3, 2), COCKTAIL_GLASS));
        DRINKS.put(2092, new Drink("Drunk Dragon", 800, b(S, 1, 7), b(A, 3, 2), COCKTAIL_GLASS));
        DRINKS.put(2074, new Drink("Chocolate Saturday", 825, b(S, 1, 7), b(A, 3, 2), COCKTAIL_GLASS));
        DRINKS.put(2064, new Drink("Blurberry Special", 925, b(S, 1, 7), b(A, 3, 2), COCKTAIL_GLASS));
    }

    public static boolean handles(int itemId, String option) {
        return option != null && "Drink".equalsIgnoreCase(option.trim()) && DRINKS.containsKey(itemId) && Native950CookingAssets.item(itemId);
    }

    static int[] ids() {
        int[] out = new int[DRINKS.size()]; int i = 0;
        for (Integer id : new java.util.TreeSet<Integer>(DRINKS.keySet())) out[i++] = id;
        return out;
    }

    static Drink drink(int id) { return DRINKS.get(id); }

    /** Drinks one glass/pint/cocktail: heal, boosts, drains, leftover container, drink sequence and delay. */
    public static String drink(Player p, int slot, int itemId) {
        Drink d = DRINKS.get(itemId);
        if (p == null || d == null || slot < 0 || slot >= 28) return "You cannot drink that.";
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId || held.getAmount() != 1) return "The item in that slot has changed.";
        if (p.isDead() || p.isLocked()) return "You cannot drink right now.";
        if (p.getFoodDelay() > Utils.currentTimeMillis()) return "You need to wait a moment before drinking again.";
        Item[] left = d.leftover > 0 && Native950CookingAssets.item(d.leftover) ? new Item[]{new Item(d.leftover, 1)} : new Item[0];
        if (!Native950Skilling.exchangeSlot(p, slot, itemId, 1, left)) return "You cannot drink that right now.";
        p.heal(d.healLp / 10);
        for (int[] row : d.boosts) {
            int base = p.getSkills().getLevelForXp(row[0]), target = base + row[1] + base * row[2] / 100;
            if (p.getSkills().getLevel(row[0]) < target) p.getSkills().set(row[0], target);
        }
        for (int[] row : d.drains) {
            int base = p.getSkills().getLevelForXp(row[0]), drain = row[1] + base * row[2] / 100;
            p.getSkills().set(row[0], Math.max(0, p.getSkills().getLevel(row[0]) - drain));
        }
        p.addFoodDelay(1800);
        int sequence = p.isUnderCombat() ? DRINK_COMBAT : DRINK;
        if (Native950CookingAssets.sequence(sequence)) p.setNextAnimationForce(new Animation(sequence)); // the potions' own drink sequences
        p.getPackets().sendGameMessage("You drink the " + d.name + ".", true); // APPROX (wiki silent): the eat path's wording
        return null;
    }

    /** Every drink as (id, name) for the name check. */
    static List<Object[]> rows() {
        List<Object[]> out = new ArrayList<Object[]>();
        for (Map.Entry<Integer, Drink> e : DRINKS.entrySet()) out.add(new Object[]{e.getKey(), e.getValue().name.toLowerCase(Locale.ROOT)});
        return out;
    }
}
