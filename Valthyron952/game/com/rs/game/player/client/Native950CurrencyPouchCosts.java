package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Atomic payments from loose currency and the pouch, including purchases with saved unlocks. */
final class Native950CurrencyPouchCosts {
    private Native950CurrencyPouchCosts() { }
    static boolean uses(Player p, Item[] consumed) {
        if (p == null || !p.isNative950() || consumed == null) return false;
        for (Item item : consumed) if (item != null && Native950CurrencyPouch.shopBalance(p, item.getId()) > 0) return true;
        return false;
    }
    static final class Plan {
        final Item[] loose;
        final Native950FeatureState before, after;
        Plan(Item[] loose, Native950FeatureState before, Native950FeatureState after) {
            this.loose = loose; this.before = before; this.after = after;
        }
    }
    static Plan plan(Player p, Item[] consumed, int tag, byte[] data) {
        if (consumed == null) return null;
        Map<Integer, Long> needs = new LinkedHashMap<>();
        for (Item item : consumed) {
            if (item == null || item.getAmount() <= 0 || !Native950QuestExchange.ordinary(item)) return null;
            needs.put(item.getId(), needs.getOrDefault(item.getId(), 0L) + item.getAmount());
        }
        Native950CurrencyPouch.State next = Native950CurrencyPouch.copy(Native950CurrencyPouch.state(p));
        List<Item> loose = new ArrayList<>();
        for (Map.Entry<Integer, Long> entry : needs.entrySet()) {
            int item = entry.getKey(); long need = entry.getValue();
            int carried = (int)Math.min(need, p.getInventory().getAmountOf(item));
            if (carried > 0) loose.add(new Item(item, carried));
            long debit = need - carried;
            if (debit == 0) continue;
            Native950CurrencyPouch.Row row = Native950CurrencyPouch.byObject(item);
            if (row == null || !row.held()) return null;
            long stored = Native950CurrencyPouch.balance(p, row);
            if (stored < debit) return null;
            Native950CurrencyPouch.set(next, row, stored - debit);
        }
        Native950FeatureState before = Native950FeatureState.stored(p);
        Native950FeatureState after = Native950CurrencyPouch.staged(p, before, next);
        if (after == null) return null;
        if (tag > 0) {
            try { after = after.with(tag, data); }
            catch (IllegalArgumentException full) { return null; }
            if (!Native950FarmingPlanterPurchase.saveFits(p, after, Native950CurrencyPouch.TAG, tag)) return null;
        }
        return new Plan(loose.toArray(new Item[0]), before, after);
    }
    static boolean canExchange(Player p, Item[] consumed, Item[] produced) {
        Plan plan = plan(p, consumed, 0, null); Native950Containers c = Native950Skilling.containers(p);
        return plan != null && c != null && (plan.loose.length == 0
                ? produced.length == 0 || c.canReceiveItems(produced) : c.canExchangeItems(plan.loose, produced));
    }
    static boolean exchange(Player p, Item[] consumed, Item[] produced) {
        return exchange(p, consumed, produced, () -> true, 0, null);
    }
    static boolean exchange(Player p, Item[] consumed, Item[] produced, BooleanSupplier guard, int tag, byte[] data) {
        Plan plan = plan(p, consumed, tag, data); if (plan == null) return false;
        boolean paid = Native950QuestExchange.exchange(p, plan.loose, produced, () -> 0,
                () -> Native950FeatureState.stored(p) == plan.before && guard.getAsBoolean(), () -> plan.after.commit(p),
                () -> p.getControlerManager().processMoneyPouch());
        if (paid) Native950CurrencyPouch.publish(p, false);
        return paid;
    }
}
