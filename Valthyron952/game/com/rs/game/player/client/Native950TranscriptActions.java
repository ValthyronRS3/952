package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import io.netty.channel.Channel;
import java.util.ArrayList;
import java.util.List;

/**
 * Round 6 (stream {@code dialogue}): the wiki {@code {{Tact}}} actions a transcript may perform.
 *
 * <p><b>{@code shop}</b> - "Yes please. What are you selling?" / {@code {{Tact|opens=<the NPC's own
 * store>}}}: the clicked NPC's own store, opened through its existing native owner
 * {@link Native950Shops#interact} with that NPC's own Trade slot, so every gate the Trade option has
 * (reach, controller, account mode, shop verification) applies unchanged. An NPC with no routed store
 * gets an honest refusal instead.
 *
 * <p><b>{@code buy:<price>:<item>x<n>}</b> - a fixed coin price for one item ({@code {{Tact|removes=1
 * coin}} {{Tact|receives=[[kebab]]}}} on Transcript:Karim). The whole exchange is staged through
 * {@link Native950Containers#prepareItemExchange} before any controller callback, spends backpack
 * coins first and the money pouch for the rest (what {@code ShopViewer.buy} and the transcript's own
 * {@code money=} guard both count), and after the callbacks re-checks the session, controller,
 * dialogue, position, pouch value and every backpack slot's identity before committing, so a callback
 * that walks, swaps an item or spends coins cancels the purchase with nothing consumed or produced.
 * A per-player busy token refuses re-entry.
 *
 * <p><b>{@code trade:<pay>x<a>:<item>x<n>}</b> - an atomic backpack swap (Ned's four balls of wool for
 * one rope). Ned's wool trade is owned by {@link Native950NedRope} so the Draynor league row finishes.
 */
final class Native950TranscriptActions {
    private static final Object BUSY = new Object();
    static final int COINS = 995;

    private Native950TranscriptActions() { }

    /** Opens the NPC's own routed store; false (with a message) when it has none or it did not open. */
    static boolean shop(Player p, NPC npc) {
        int slot = Native950Shops.option(npc.getId());
        if (slot < 1 || !Native950Shops.handles(npc, slot) || Native950Shops.shopId(npc.getId()) == -1) {
            p.sendMessage(npc.getName() + "'s shop is not available yet.");
            return false;
        }
        String questRefusal = Native950QuestHooks.shopRefusal(p, npc); // QUESTS100: said once here; Native950Shops.interact applies the same gate
        if (questRefusal != null) { p.sendMessage(questRefusal); return false; }
        Native950Shops.interact(p, npc, slot);
        if (Native950ShopUi.viewing(p) == null) {
            p.sendMessage("You need to be standing next to " + npc.getName() + " to trade.");
            return false;
        }
        return true;
    }

    private static boolean ready(Player p) {
        return p != null && p.isNative950() && p.isActive() && !p.hasFinished() && !p.isDead() && !p.isLocked()
                && p.getNextWorldTile() == null && p.getRealChannel() != null && p.getRealChannel().isActive();
    }

    private static boolean ordinary(Item i) {
        return i != null && i.getAmount() > 0 && Native950ItemState.supported(i) && Native950ItemState.capture(i).isEmpty();
    }

    /** Coins in the backpack, or -1 when any coin stack carries typed state. */
    private static int cash(Player p) {
        long total = 0;
        for (Item i : p.getInventory().items.getItems())
            if (i != null && i.getId() == COINS) { if (!ordinary(i)) return -1; total += i.getAmount(); }
        return total > Integer.MAX_VALUE ? -1 : (int) total;
    }

    /**
     * One atomic purchase. Returns null when it happened, otherwise the refusal to show; nothing is
     * consumed or produced on any refusal.
     */
    static String buy(Player p, NPC npc, int price, int itemId, int amount) {
        if (!ready(p) || p.getTemporaryAttributtes().containsKey(BUSY)) return "You cannot do that right now.";
        if (price < 1 || amount < 1 || amount > 28) return "That purchase is not available.";
        Native950Containers c = Native950Skilling.containers(p);
        if (c == null || !c.ownsInventory(p)) return "You cannot do that right now.";
        int cash = cash(p); long pouch = p.getMoneyPouchValue(); // COINS64: long pouch
        if (cash < 0 || pouch < 0) return "Modified coins cannot be used for that.";
        if ((long) cash + pouch < price) return "You don't have enough coins.";
        boolean stackable = Native950CacheItems.definition(itemId).isStackable();
        Item[] products;
        if (stackable) products = new Item[] { new Item(itemId, amount) };
        else {
            products = new Item[amount];
            for (int i = 0; i < amount; i++) products[i] = new Item(itemId, 1);
        }
        int debit = Math.min(cash, price), pouchDebit = price - debit;
        List<Integer> slots = new ArrayList<Integer>(), amounts = new ArrayList<Integer>();
        int left = debit;
        for (int slot = 0; slot < 28 && left > 0; slot++) {
            Item item = p.getInventory().getItem(slot);
            if (item == null || item.getId() != COINS) continue;
            int take = Math.min(left, item.getAmount());
            slots.add(slot); amounts.add(take); left -= take;
        }
        if (left != 0) return "You don't have enough coins.";
        int[] ss = new int[slots.size()], ids = new int[slots.size()], aa = new int[slots.size()];
        for (int i = 0; i < ss.length; i++) { ss[i] = slots.get(i); ids[i] = COINS; aa[i] = amounts.get(i); }
        Native950Containers.EquipmentChange change = c.prepareItemExchange(ss, ids, aa, products);
        if (change == null || change.result.moved == 0) return "You don't have enough inventory space.";
        Native950AchievementFaladorSocial.Receipt social = Native950AchievementFaladorSocial.purchase(p, npc, price, itemId, amount);
        if (social != null && social.plan() == null) return "You cannot save that achievement right now.";
        Channel owner = p.getRealChannel();
        Object controller = p.getControlerManager().getControler(), dialogue = p.getDialogueManager().getDialogue();
        WorldTile origin = new WorldTile(p);
        p.getTemporaryAttributtes().put(BUSY, Boolean.TRUE);
        try {
            if (debit > 0 && !p.getControlerManager().canDeleteInventoryItem(COINS, debit)) return "You cannot do that right now.";
            if (pouchDebit > 0 && !p.getControlerManager().processMoneyPouch()) return "You cannot do that right now.";
            if (!p.getControlerManager().canAddInventoryItem(itemId, amount)) return "You cannot do that right now.";
            if (!ready(p) || p.getRealChannel() != owner || p.getControlerManager().getControler() != controller
                    || p.getDialogueManager().getDialogue() != dialogue || !origin.matches(p)
                    || Native950Skilling.containers(p) != c || !c.ownsInventory(p)
                    || p.getMoneyPouchValue() != pouch || cash(p) != cash) return "You cannot do that right now.";
            Native950FeatureState socialPlan = social == null ? null : social.plan();
            if (social != null && socialPlan == null) return "You cannot do that right now.";
            if (change.commit().moved == 0) return "You cannot do that right now.";
            if (pouchDebit > 0) p.setMoneyPouchValue(pouch - pouchDebit);
            if (social != null) social.commit(socialPlan);
            return null;
        } finally {
            p.getTemporaryAttributtes().remove(BUSY);
        }
    }

    /**
     * One atomic item-for-item trade. Returns null when it happened, otherwise the refusal to show;
     * nothing is consumed or produced on any refusal. Ned's wool->rope swap goes through
     * {@link Native950NedRope#makeRope(Player)}.
     */
    static String trade(Player p, NPC npc, int costId, int costAmount, int itemId, int amount) {
        if (!ready(p) || p.getTemporaryAttributtes().containsKey(BUSY)) return "You cannot do that right now.";
        if (costId < 0 || costAmount < 1 || costAmount > 28 || amount < 1 || amount > 28)
            return "That trade is not available.";
        if (costId == Native950NedRope.WOOL && costAmount == Native950NedRope.WOOL_COST
                && itemId == Native950NedRope.ROPE && amount == 1) {
            if (!p.getInventory().containsItem(Native950NedRope.WOOL, Native950NedRope.WOOL_COST))
                return "Ned needs four balls of wool to make a rope.";
            return Native950NedRope.makeRope(p, false) ? null : "You don't have enough inventory space.";
        }
        Native950Containers c = Native950Skilling.containers(p);
        if (c == null || !c.ownsInventory(p)) return "You cannot do that right now.";
        Item[] consumed = { new Item(costId, costAmount) };
        Item[] products;
        if (Native950CacheItems.definition(itemId).isStackable()) products = new Item[] { new Item(itemId, amount) };
        else {
            products = new Item[amount];
            for (int i = 0; i < amount; i++) products[i] = new Item(itemId, 1);
        }
        if (!Native950QuestExchange.ordinaryHeld(p, costId, costAmount)) return "You don't have the required items.";
        if (!c.canExchangeItems(consumed, products)) return "You don't have enough inventory space.";
        Channel owner = p.getRealChannel();
        Object controller = p.getControlerManager().getControler(), dialogue = p.getDialogueManager().getDialogue();
        WorldTile origin = new WorldTile(p);
        p.getTemporaryAttributtes().put(BUSY, Boolean.TRUE);
        try {
            if (!p.getControlerManager().canDeleteInventoryItem(costId, costAmount)) return "You cannot do that right now.";
            if (!p.getControlerManager().canAddInventoryItem(itemId, amount)) return "You cannot do that right now.";
            if (!ready(p) || p.getRealChannel() != owner || p.getControlerManager().getControler() != controller
                    || p.getDialogueManager().getDialogue() != dialogue || !origin.matches(p)
                    || Native950Skilling.containers(p) != c || !c.ownsInventory(p)
                    || !Native950QuestExchange.ordinaryHeld(p, costId, costAmount)) return "You cannot do that right now.";
            if (!c.exchangeItems(consumed, products)) return "You cannot do that right now.";
            return null;
        } finally {
            p.getTemporaryAttributtes().remove(BUSY);
        }
    }
}
