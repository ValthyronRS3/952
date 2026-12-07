package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * SKILLS11P2 necromancy: Lupe's "Collect free supplies" ([[Lupe]] #Underworld achievement rewards, fetched 29 Sep 2026).
 * <blockquote>After having claimed an Underworld Grimoire, players can collect free supplies from Lupe weekly (reset every
 * Wednesday at 00:00 game time). The supplies given depend on the highest Underworld Grimoire unlocked. ... after having
 * unlocked Underworld Grimoire 4, all of the free supplies will be sent to the bank (ritual candles and ink) or focus
 * storage (bones) provided that there is space for them instead of the backpack.</blockquote>
 * The tables (cumulative): G1 60 bones (noted); G2 + 20 baby dragon bones (noted), 20 regular ritual candles, 20 regular
 * ghostly ink; G3 + 20 dragon bones (noted), 12 greater ritual candles, 12 greater ghostly ink; G4 + 8 powerful ghostly ink.
 * Also: "after having unlocked Underworld Grimoire 3, Soul Supplies stocks 10 buckets of slime" ([[Soul Supplies]]: 100
 * coins each).
 *
 * <p>Wiki disagreement noted: [[Rituals#Beneficial ritual items]] still lists the pre-overhaul DAILY amounts (15 bones ...);
 * the Lupe page (Dailyscape Overhaul, 16 March 2026) gives the current weekly amounts, exactly four times the daily ones.
 * The Lupe page wins. APPROX (no Underworld achievements are native): a grimoire counts as "unlocked" when the player owns
 * it (worn, carried or banked).</p>
 */
public final class Native950NecromancyLupe {
    private Native950NecromancyLupe() { }

    public static final int LUPE = 30306;
    public static final int[] GRIMOIRES = {55675, 55676, 55677, 55678};
    public static final int BONES_NOTED = 527, BABY_DRAGON_BONES_NOTED = 535, DRAGON_BONES_NOTED = 537;
    public static final int REGULAR_CANDLE = 55635, GREATER_CANDLE = 55636;
    public static final int REGULAR_INK = 55595, GREATER_INK = 55596, POWERFUL_INK = 55597;
    public static final int BUCKET_OF_SLIME = 4286, SLIME_PRICE = 100;
    /** {grimoire tier, item, amount} (Lupe: Easy / Medium / Hard / Elite). */
    static final int[][] SUPPLIES = {
            {1, BONES_NOTED, 60},
            {2, BABY_DRAGON_BONES_NOTED, 20}, {2, REGULAR_CANDLE, 20}, {2, REGULAR_INK, 20},
            {3, DRAGON_BONES_NOTED, 20}, {3, GREATER_CANDLE, 12}, {3, GREATER_INK, 12},
            {4, POWERFUL_INK, 8}};

    /** The highest Underworld Grimoire the player owns, 0 for none. */
    public static int grimoireTier(Player p) {
        int best = 0;
        for (int i = 0; i < GRIMOIRES.length; i++) {
            int id = GRIMOIRES[i];
            boolean owned = p.getInventory().containsItem(id, 1) || p.getEquipment().getItems().containsOne(new Item(id, 1));
            if (!owned) try { owned = p.getBank() != null && p.getBank().containsItem(id, 1); } catch (RuntimeException noBank) { owned = false; }
            if (owned) best = i + 1;
        }
        return best;
    }

    static long week() { return Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, Native950Dnd.now()); }

    public static boolean collectedThisWeek(Player p) { return Native950NecromancyStorage.lupeWeek(p) == week(); }

    /** The supplies the tier gives, in the wiki's order. */
    public static List<Item> supplies(int tier) {
        List<Item> out = new ArrayList<Item>();
        for (int[] row : SUPPLIES) if (row[0] <= tier) out.add(new Item(row[1], row[2]));
        return out;
    }

    /** "Collect free supplies". Returns true when the week's supplies were handed over. */
    public static boolean collect(Player p) {
        int tier = grimoireTier(p);
        if (tier == 0) { p.sendMessage("Lupe only gives free supplies to those who have claimed an Underworld Grimoire."); return false; }
        if (collectedThisWeek(p)) { p.sendMessage("You have already collected your free supplies from Lupe this week."); return false; }
        List<Item> backpack = new ArrayList<Item>();
        for (Item item : supplies(tier)) {
            if (tier >= 4 && elsewhere(p, item)) continue;
            backpack.add(item);
        }
        if (!backpack.isEmpty() && !Native950Skilling.giveItems(p, backpack.toArray(new Item[backpack.size()]))) {
            p.sendMessage("You need more free backpack space to collect your supplies.");
            return false;
        }
        Native950NecromancyStorage.setLupeWeek(p, week());
        p.sendMessage(tier >= 4 ? "Lupe sends your free supplies on ahead." : "Lupe hands you your free supplies for the week.");
        return true;
    }

    /** Grimoire 4: bones to the focus storage, candles and ink to the bank, while there is space. */
    static boolean elsewhere(Player p, Item item) {
        int id = item.getId();
        if (id == BONES_NOTED || id == BABY_DRAGON_BONES_NOTED || id == DRAGON_BONES_NOTED)
            return Native950NecromancyStorage.storeDirect(p, id, item.getAmount());
        try {
            if (p.getBank() == null || !(p.getBank().containsItem(id, 1) || p.getBank().hasBankSpace())) return false;
            p.getBank().addItem(new Item(id, item.getAmount()), false);
            return true;
        } catch (RuntimeException unavailable) { return false; }
    }

    /** Soul Supplies' Grimoire-3 stock line. */
    static void shopChoices(final Player p, List<Native950ProductionMenu.Choice> list) {
        if (grimoireTier(p) < 3) return;
        list.add(new Native950ProductionMenu.Choice("Bucket of slime (" + SLIME_PRICE + " coins)",
                new java.util.function.IntConsumer() { public void accept(int amount) { Native950Necromancy.buy(p, BUCKET_OF_SLIME, SLIME_PRICE, amount); } }));
    }
}
