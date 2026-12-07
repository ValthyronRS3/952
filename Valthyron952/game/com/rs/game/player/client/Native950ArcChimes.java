package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;

/**
 * Chimes and taijitu, the Arc's two currencies (RS3 wiki <i>Chimes</i>, <i>Taijitu</i>): both "are automatically
 * added into the currency pouch and cannot be taken out". The pouch balance lives in {@link Native950ArcState};
 * the backpack items carry the cache option "Convert" (37753 [Convert, -, -, -, Destroy], 37758 the same), which
 * moves the whole stack into the pouch. Everything the Arc pays out goes straight to the pouch.
 *
 * <p>Trade income is bounded by the daily cap ("Initially, a maximum of 20,000 chimes can be earned per day through
 * trade"; +5,000 per Waiko Reward Shop tier); contract, miniquest and ground-pile chimes are not trade and are not
 * capped.
 */
final class Native950ArcChimes {
    static final int CHIMES = 37753, TAIJITU = 37758;

    private Native950ArcChimes() { }

    static long balance(Player p) { return Native950ArcState.get(p).chimes; }
    static int taijitu(Player p) { return Native950ArcState.get(p).taijitu; }

    /** "Convert" on a backpack stack of chimes or taijitu: the stack leaves the backpack and joins the pouch. */
    static void convert(Player p, int slot, int itemId) {
        Item item = p.getInventory().getItem(slot);
        if (item == null || item.getId() != itemId || (itemId != CHIMES && itemId != TAIJITU)) return;
        int amount = item.getAmount();
        if (!Native950Skilling.exchangeSlot(p, slot, itemId, amount, new Item[0])) return;
        Native950ArcState s = Native950ArcState.get(p);
        if (itemId == CHIMES) s.chimes += amount; else s.taijitu += amount;
        s.save(p);
        p.sendMessage("You add " + format(amount) + (itemId == CHIMES ? " chimes" : " taijitu") + " to your currency pouch. You now have "
                + format(itemId == CHIMES ? s.chimes : s.taijitu) + (itemId == CHIMES ? " chimes." : " taijitu."));
    }

    /** Credits chimes that are not trade income (contracts, piles, tortle finds). */
    static void grant(Player p, long amount) {
        if (amount <= 0) return;
        Native950ArcState s = Native950ArcState.get(p);
        s.chimes += amount; s.save(p);
    }

    static void grantTaijitu(Player p, int amount) {
        if (amount <= 0) return;
        Native950ArcState s = Native950ArcState.get(p);
        s.taijitu += amount; s.save(p);
    }

    /** Takes {@code chimes} and {@code taijitu} from the pouch at once, or nothing. */
    static boolean spend(Player p, long chimes, int taijitu) {
        Native950ArcState s = Native950ArcState.get(p);
        if (s.chimes < chimes || s.taijitu < taijitu) return false;
        s.chimes -= chimes; s.taijitu -= taijitu; s.save(p);
        return true;
    }

    static String format(long v) { return String.format("%,d", v); }
}
