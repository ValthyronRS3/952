package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Bank;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Bank-to-destination drags, following client 3714 -> 3968 -> 6794/5786 actor prediction. */
final class Native950BankDrag {
    private Native950BankDrag() { }
    private static final String STALE = "The item in that slot has changed.";

    static String drag(Player p, Native950Actions.DragAction d) {
        Native950Containers c = Native950Skilling.containers(p);
        if (!ready(p, c)) return "You cannot use that bank right now.";
        Item[] bank = p.getBank().bankTabs[0];
        if (d.sourceSlot() < 0 || d.sourceSlot() >= bank.length) return STALE;
        Item source = bank[d.sourceSlot()];
        if (source == null || source.getAmount() <= 0) return "That is a bank placeholder; deposit the item to fill it.";
        switch (d.targetComponentId()) {
            case Native950BankExtras.BACKPACK: return backpack(p, c, d, source);
            case Native950BankExtras.WORN_VIEW:
            case Native950BankExtras.DEST_WORN: return worn(p, d, source);
            case Native950BankExtras.BOB_GRID: return familiar(p, c, d, source);
            default: return "You cannot place an item there.";
        }
    }

    private static String backpack(Player p, Native950Containers c, Native950Actions.DragAction d, Item source) {
        int at = d.targetSlot();
        if (at < 0 || at >= Native950Containers.INVENTORY_SIZE) return STALE;
        com.rs.game.WorldTile position = new com.rs.game.WorldTile(p);
        int outputId = Native950Banking.withdrawnItemId(p, source);
        Native950ItemCatalog.Entry output = c.itemType(outputId);
        if (output == null) return "That item is missing from the current cache.";
        int destination = at;
        Item[] inventory = p.getInventory().items.getItems();
        if (output.stackable) for (int i = 0; i < inventory.length; i++)
            if (inventory[i] != null && inventory[i].getId() == outputId && Native950ItemState.capture(inventory[i]).isEmpty()) { destination = i; break; }
        Item target = inventory[destination];
        boolean exchange = target != null && !(output.stackable && target.getId() == outputId && Native950ItemState.capture(target).isEmpty());
        Native950Containers.BankInventoryChange change;
        int bankedId = -1, tab = Native950BankTabs.tabOf(p, source);
        Item[] before = p.getBank().bankTabs[0];
        boolean existed = false;
        if (exchange) {
            bankedId = Native950BankExtras.depositId(target, c);
            if (bankedId < 0) return "The item in that backpack slot cannot be banked.";
            if (bankedId == source.getId() && Native950ItemState.capture(target).isEmpty() && Native950ItemState.capture(source).isEmpty())
                return d.sourceItemId() == source.getId() && d.targetItemId() == target.getId() ? null : STALE;
            for (Item row : before) if (row.getId() == bankedId && (row.getAmount() == 0
                    || Native950ItemState.capture(row).equals(Native950ItemState.capture(target)))) { existed = true; break; }
            change = c.prepareBankInventoryExchange(d.sourceSlot(), source.getId(), destination, target.getId(), bankedId, outputId);
        } else change = c.prepareBankInventoryWithdrawal(d.sourceSlot(), source.getId(), destination, target == null ? -1 : target.getId(), outputId);
        if (change.result.moved == 0) return change.result.reason;
        if (d.sourceItemId() != change.predictedBankId(d.sourceSlot()) || d.targetItemId() != change.predictedInventoryId(at)) return STALE;
        if (exchange && !p.getControlerManager().canDeleteInventoryItem(target.getId(), change.deposited)) return "You cannot bank that item here.";
        if (!p.getControlerManager().canAddInventoryItem(outputId, change.withdrawn)) return "You cannot withdraw that item here.";
        if (!ready(p, c) || !position.matches(p) || Native950Banking.withdrawnItemId(p, source) != outputId) return STALE;
        Native950Containers.Result result = change.commit();
        if (result.moved == 0) return result.reason;
        if (exchange && !existed) {
            Item[] after = p.getBank().bankTabs[0];
            Native950ItemState state = Native950ItemState.capture(target);
            for (int i = 0; i < after.length; i++) if (after[i].getId() == bankedId && Native950ItemState.capture(after[i]).equals(state)) {
                Native950BankTabs.place(p, i, i, tab); break;
            }
        }
        p.getInventory().refresh();
        return null;
    }

    private static String worn(Player p, Native950Actions.DragAction d, Item source) {
        Native950EquipmentTypes.Type type = Native950EquipmentTypes.resolve(source.getId());
        if (type == null || type.equipOptions().length == 0) return "You cannot wear that item.";
        Item[] worn = p.getEquipment().getItems().getItems();
        boolean panel = d.targetComponentId() == Native950BankExtras.DEST_WORN;
        if (panel ? d.targetSlot() != -1 || d.targetItemId() != -1 : d.targetSlot() < 0 || d.targetSlot() >= worn.length) return STALE;
        if (!panel) {
            int actor = d.targetSlot() == type.slot ? source.getId() : worn[d.targetSlot()] == null ? -1 : worn[d.targetSlot()].getId();
            if (d.targetItemId() != actor) return STALE;
        }
        int amount = type.stackable && Native950ItemState.capture(source).isEmpty() ? source.getAmount() : 1;
        Item existing = worn[type.slot];
        if (existing != null && existing.getId() == source.getId() && type.stackable)
            amount = (int) Math.min(amount, (long) Integer.MAX_VALUE - existing.getAmount());
        if (amount <= 0) return "You cannot wear any more of that item.";
        int expected = bankActor(p, source, amount);
        boolean claimed = d.sourceItemId() == expected;
        // 6796 deposits conflicting worn items through 5786; a displaced item can occupy the held source actor.
        if (!claimed && amount >= source.getAmount()) for (int slot = 0; slot < worn.length; slot++) {
            Item item = worn[slot];
            if (item == null) continue;
            boolean conflict = slot == type.slot;
            for (int occupied : type.conflictSlots()) conflict |= occupied == slot;
            Native950EquipmentTypes.Type other = Native950EquipmentTypes.resolve(item.getId());
            if (other != null) for (int occupied : other.conflictSlots()) conflict |= occupied == type.slot;
            if (conflict && d.sourceItemId() == item.getId()) { claimed = true; break; }
        }
        if (!claimed) return STALE;
        return Native950BankExtras.equipFromBank(p, d.sourceSlot(), amount);
    }

    private static String familiar(Player p, Native950Containers c, Native950Actions.DragAction d, Item source) {
        int capacity = Native950FamiliarStorage.capacity(p), at = d.targetSlot();
        if (Native950Familiars.activeNpc(p) == null || capacity <= 0) return "You need a beast of burden with you to withdraw items to it.";
        if (at < 0 || at >= capacity) return STALE;
        int outputId = Native950Banking.withdrawnItemId(p, source);
        String refusal = Native950FamiliarStorage.refusal(p, new Item(outputId, 1));
        if (refusal != null) return refusal;
        if (!Native950ItemState.capture(source).isEmpty()) return "Your familiar will not carry a modified item.";
        Native950ItemCatalog.Entry output = c.itemType(outputId);
        if (output == null) return "That item is missing from the current cache.";
        List<Item> held = Native950FamiliarStorage.live(p);
        Item[] originalHeld = held.toArray(new Item[0]);
        Item[] heldValues = new Item[originalHeld.length];
        for (int i = 0; i < originalHeld.length; i++) {
            if (!Native950Familiars.ordinary(originalHeld[i])) return "Your familiar's stored item state cannot be moved here.";
            heldValues[i] = new Item(originalHeld[i].getId(), originalHeld[i].getAmount());
        }
        int[] heldSnapshot = Native950FamiliarStorage.snapshot(p);
        Native950Containers.Snapshot bankSnapshot = c.bankSnapshot(), inventorySnapshot = c.inventorySnapshot(), equipmentSnapshot = c.equipmentSnapshot();
        Item[] originalBank = p.getBank().bankTabs[0];
        Item[] bankReferences = originalBank.clone();
        boolean leavePlaceholders=p.getBank().isLeavePlaceHolders();
        com.rs.game.WorldTile position = new com.rs.game.WorldTile(p);
        Object familiar = Native950Familiars.activeNpc(p);
        List<Item> nextHeld = new ArrayList<>(held), nextBank = new ArrayList<>(Arrays.asList(originalBank));
        int destination = at;
        if (output.stackable) for (int i = 0; i < held.size(); i++) if (held.get(i).getId() == outputId) { destination = i; break; }
        Item target = destination < held.size() ? held.get(destination) : null;
        boolean merge = target != null && output.stackable && target.getId() == outputId;
        boolean exchange = target != null && !merge;
        int moved = output.stackable ? source.getAmount() : 1;
        if (merge) moved = (int) Math.min(moved, (long) Integer.MAX_VALUE - target.getAmount());
        if (moved < 1 || target == null && held.size() >= capacity) return "Your familiar cannot carry any more.";
        int depositedId = exchange ? Native950BankExtras.depositId(target, c) : -1;
        if (exchange && depositedId < 0) return "That familiar item cannot be banked.";
        if (exchange && depositedId == source.getId()) return d.sourceItemId() == source.getId() && d.targetItemId() == outputId ? null : STALE;
        int remaining = source.getAmount() - moved, actor = bankActor(p, source, moved);
        nextBank.set(d.sourceSlot(), remaining > 0 || leavePlaceholders ? new Item(source.getId(), remaining) : null);
        boolean created = false;
        if (exchange) {
            int existing = -1;
            for (int i = 0; i < nextBank.size(); i++) if (nextBank.get(i) != null && nextBank.get(i).getId() == depositedId
                    && Native950ItemState.capture(nextBank.get(i)).isEmpty()) { existing = i; break; }
            if (existing >= 0) {
                long total = (long) nextBank.get(existing).getAmount() + target.getAmount();
                if (total > Integer.MAX_VALUE) return "Your bank cannot hold any more of that familiar item.";
                nextBank.set(existing, new Item(depositedId, (int) total));
            } else {
                Item returned = new Item(depositedId, target.getAmount()); created = true;
                if (nextBank.get(d.sourceSlot()) == null) { nextBank.set(d.sourceSlot(), returned); actor = depositedId; }
                else nextBank.add(d.sourceSlot() + 1, returned);
            }
        }
        nextBank.removeIf(java.util.Objects::isNull);
        if (nextBank.size() > Bank.MAX_BANK_SIZE) return "Your bank has no room for that familiar item.";
        Item received = new Item(outputId, moved + (merge ? target.getAmount() : 0));
        if (target != null) nextHeld.set(destination, received); else nextHeld.add(Math.min(destination, nextHeld.size()), received);
        int targetActor = destination == at ? outputId : at < held.size() ? held.get(at).getId() : -1;
        if (d.sourceItemId() != actor || d.targetItemId() != targetActor) return STALE;
        if (exchange && !p.getControlerManager().canDeleteInventoryItem(target.getId(), target.getAmount())) return "You cannot bank that familiar item here.";
        if (!p.getControlerManager().canAddInventoryItem(outputId, moved)) return "You cannot withdraw that item here.";
        if (!ready(p, c) || !position.matches(p) || Native950Familiars.activeNpc(p) != familiar || Native950FamiliarStorage.capacity(p) != capacity
                || p.getBank().isLeavePlaceHolders()!=leavePlaceholders || Native950Banking.withdrawnItemId(p,source)!=outputId
                || p.getBank().bankTabs[0] != originalBank || !bankSnapshot.same(c.bankSnapshot())
                || !inventorySnapshot.same(c.inventorySnapshot()) || !equipmentSnapshot.same(c.equipmentSnapshot())
                || Native950FamiliarStorage.live(p) != held || !sameHeld(originalHeld, held) || !sameOrdinaryHeld(heldValues, held)
                || !sameHeld(bankReferences, Arrays.asList(p.getBank().bankTabs[0]))
                || !Arrays.equals(heldSnapshot, Native950FamiliarStorage.snapshot(p))) return STALE;
        int tab = Native950BankTabs.tabOf(p, source);
        p.getBank().bankTabs = new Item[][]{nextBank.toArray(new Item[0])};
        held.clear(); held.addAll(nextHeld);
        if (created) for (int i = 0; i < nextBank.size(); i++) if (nextBank.get(i).getId() == depositedId
                && Native950ItemState.capture(nextBank.get(i)).isEmpty()) { Native950BankTabs.place(p, i, i, tab); break; }
        return null;
    }

    private static boolean sameHeld(Item[] before, List<Item> held) {
        if (before.length != held.size()) return false;
        for (int i = 0; i < before.length; i++) if (before[i] != held.get(i)) return false;
        return true;
    }
    private static boolean sameOrdinaryHeld(Item[] before, List<Item> held) {
        if (before.length != held.size()) return false;
        for (int i = 0; i < before.length; i++) {
            Item item = held.get(i);
            if (!Native950Familiars.ordinary(item) || before[i].getId() != item.getId() || before[i].getAmount() != item.getAmount()) return false;
        }
        return true;
    }
    private static int bankActor(Player p, Item source, int moved) {
        return moved < source.getAmount() || p.getBank().isLeavePlaceHolders() ? source.getId() : Native950BankExtras.EMPTY_ACTOR;
    }
    private static boolean ready(Player p, Native950Containers c) {
        return p != null && c != null && c == Native950Skilling.containers(p) && c.ownedBy(p) && p.isActive()
                && !p.hasFinished() && !p.isDead() && !p.isLocked() && !p.hasTeleported() && p.getNextWorldTile() == null
                && !p.isNative950ForceMovementActive() && !Boolean.TRUE.equals(p.getTemporaryAttributtes().get("teleporting"))
                && p.getRealChannel() != null && p.getRealChannel().isActive();
    }
}
