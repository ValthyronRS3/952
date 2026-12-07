package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import io.netty.channel.Channel;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;

/**
 * Atomic quest inventory transactions shared by the stream-quests owners (Goblin Diplomacy, Vampyre
 * Slayer, the dye makers). The whole exchange is staged before any controller callback; afterwards the
 * session, controller, dialogue, position, container ownership, quest state word and every backpack
 * slot's identity, quantity and typed item state are rechecked, so a callback that walks, locks,
 * replaces an item with the same id or mutates quest progress cancels the exchange without consuming
 * or producing anything. A per-player busy token refuses re-entry.
 */
final class Native950QuestExchange {
    private static final Object BUSY = new Object();
    private Native950QuestExchange() { }

    static boolean ready(Player p) { return Native950SheepShearer.ready(p); }
    /** An unmodified item: no typed state, no charges, no Invention data. */
    static boolean ordinary(Item i) { return i != null && Native950ItemState.supported(i) && Native950ItemState.capture(i).isEmpty(); }
    /** True when at least {@code amount} units of {@code id} are carried and every carried unit is ordinary. */
    static boolean ordinaryHeld(Player p, int id, int amount) {
        long count = 0;
        for (Item i : p.getInventory().items.getItems()) if (i != null && i.getId() == id) { if (!ordinary(i)) return false; count += i.getAmount(); }
        return count >= amount;
    }
    /** Backpack slot of the first ordinary single item with this id, or -1. */
    static int findOrdinary(Player p, int id) {
        for (int s = 0; s < 28; s++) { Item i = p.getInventory().getItem(s); if (i != null && i.getId() == id && i.getAmount() == 1 && ordinary(i)) return s; }
        return -1;
    }
    /** Backpack, worn equipment or bank hold at least one unit with this id. */
    static boolean owns(Player p, int id) {
        for (Item i : p.getInventory().items.getItems()) if (i != null && i.getId() == id && i.getAmount() > 0) return true;
        for (Item i : p.getEquipment().getItems().getItems()) if (i != null && i.getId() == id && i.getAmount() > 0) return true;
        if (p.getBank() != null && p.getBank().bankTabs != null)
            for (Item[] tab : p.getBank().bankTabs) if (tab != null) for (Item i : tab) if (i != null && i.getId() == id && i.getAmount() > 0) return true;
        return false;
    }

    /**
     * Consumes exact ordinary quantities by id and produces {@code produced} in one step; {@code state}
     * is the quest owner's stage/flags word and must not change under a callback. With nothing consumed and
     * nothing produced (an XP-only reward, a money-pouch payment) no container is touched, but the same guards,
     * busy token and full re-check run before {@code commit}.
     */
    static boolean exchange(Player p, Item[] consumed, Item[] produced, IntSupplier state, BooleanSupplier guard, Runnable commit) {
        return exchange(p, consumed, produced, (LongSupplier) state::getAsInt, guard, commit);
    }

    /** QUESTS100: the same exchange with a 64-bit state word ({@code Native950QuestBase.word}: stage above 31-bit flags). */
    static boolean exchange(Player p, Item[] consumed, Item[] produced, LongSupplier state, BooleanSupplier guard, Runnable commit) {
        return exchange(p, consumed, produced, state, guard, commit, () -> true);
    }
    /** Additional non-inventory permission runs under the same re-entry and stale-state guards. */
    static boolean exchange(Player p, Item[] consumed, Item[] produced, LongSupplier state, BooleanSupplier guard, Runnable commit, BooleanSupplier permission) {
        if (!ready(p) || p.getTemporaryAttributtes().containsKey(BUSY) || !guard.getAsBoolean()) return false;
        Native950Containers c = Native950Skilling.containers(p);
        if (c == null || !c.ownsInventory(p)) return false;
        for (Item i : consumed) if (!ordinaryHeld(p, i.getId(), i.getAmount())) return false;
        Channel owner = p.getRealChannel(); Object controller = p.getControlerManager().getControler(), dialogue = p.getDialogueManager().getDialogue();
        WorldTile origin = new WorldTile(p); long word = state.getAsLong();
        Item[] before = p.getInventory().items.getItems().clone(); int[] ids = new int[28], amounts = new int[28]; Native950ItemState[] states = new Native950ItemState[28];
        for (int i = 0; i < 28; i++) if (before[i] != null) { if (!Native950ItemState.supported(before[i])) return false; ids[i] = before[i].getId(); amounts[i] = before[i].getAmount(); states[i] = Native950ItemState.capture(before[i]); }
        boolean nothingMoves = consumed.length == 0 && produced.length == 0; // QUESTS100: the containers refuse an empty reward list
        if (!(nothingMoves || (consumed.length == 0 ? c.canReceiveItems(produced) : c.canExchangeItems(consumed, produced)))) return false;
        p.getTemporaryAttributtes().put(BUSY, Boolean.TRUE);
        try {
            if (!permission.getAsBoolean()) return false;
            for (Item i : consumed) if (!p.getControlerManager().canDeleteInventoryItem(i.getId(), i.getAmount())) return false;
            for (Item i : produced) if (!p.getControlerManager().canAddInventoryItem(i.getId(), i.getAmount())) return false;
            if (!ready(p) || p.getRealChannel() != owner || p.getControlerManager().getControler() != controller || p.getDialogueManager().getDialogue() != dialogue
                    || !origin.matches(p) || Native950Skilling.containers(p) != c || !c.ownsInventory(p) || state.getAsLong() != word || !guard.getAsBoolean()) return false;
            for (int i = 0; i < 28; i++) if (p.getInventory().getItem(i) != before[i] || before[i] != null && (before[i].getId() != ids[i] || before[i].getAmount() != amounts[i]
                    || !Native950ItemState.supported(before[i]) || !Native950ItemState.capture(before[i]).equals(states[i]))) return false;
            if (!(nothingMoves || (consumed.length == 0 ? c.receiveItems(produced) : c.exchangeItems(consumed, produced)))) return false;
            commit.run(); return true;
        } finally { p.getTemporaryAttributtes().remove(BUSY); }
    }

    /** Exact-slot variant: the consumed item must be the very ordinary instance found at {@code slot} now and after the callbacks. */
    static boolean exchangeSlot(Player p, int slot, int id, Item[] produced, IntSupplier state, BooleanSupplier guard, Runnable commit) {
        return exchangeSlot(p, slot, id, produced, (LongSupplier) state::getAsInt, guard, commit);
    }

    /** QUESTS100: {@link #exchangeSlot(Player, int, int, Item[], IntSupplier, BooleanSupplier, Runnable)} with a 64-bit state word. */
    static boolean exchangeSlot(Player p, int slot, int id, Item[] produced, LongSupplier state, BooleanSupplier guard, Runnable commit) {
        if (!ready(p) || p.getTemporaryAttributtes().containsKey(BUSY) || slot < 0 || slot >= 28 || !guard.getAsBoolean()) return false;
        Native950Containers c = Native950Skilling.containers(p);
        if (c == null || !c.ownsInventory(p)) return false;
        Item item = p.getInventory().getItem(slot);
        if (item == null || item.getId() != id || item.getAmount() != 1 || !ordinary(item)) return false;
        Channel owner = p.getRealChannel(); Object controller = p.getControlerManager().getControler(), dialogue = p.getDialogueManager().getDialogue();
        WorldTile origin = new WorldTile(p); long word = state.getAsLong();
        Native950Containers.EquipmentChange plan;
        try { plan = c.prepareItemExchange(new int[] {slot}, new int[] {id}, new int[] {1}, produced); }
        catch (IllegalArgumentException | IllegalStateException bad) { return false; }
        if (plan == null || plan.result.moved == 0) return false;
        p.getTemporaryAttributtes().put(BUSY, Boolean.TRUE);
        try {
            if (!p.getControlerManager().canDeleteInventoryItem(id, 1)) return false;
            for (Item product : produced) if (!p.getControlerManager().canAddInventoryItem(product.getId(), product.getAmount())) return false;
            if (!ready(p) || p.getRealChannel() != owner || p.getControlerManager().getControler() != controller || p.getDialogueManager().getDialogue() != dialogue
                    || !origin.matches(p) || Native950Skilling.containers(p) != c || !c.ownsInventory(p) || state.getAsLong() != word
                    || p.getInventory().getItem(slot) != item || item.getId() != id || item.getAmount() != 1 || !ordinary(item) || !guard.getAsBoolean()) return false;
            try { if (plan.commit().moved == 0) return false; } catch (IllegalArgumentException | IllegalStateException bad) { return false; }
            commit.run(); return true;
        } finally { p.getTemporaryAttributtes().remove(BUSY); }
    }
}
