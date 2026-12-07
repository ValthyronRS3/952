package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Bank;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Original bank517 backpack Fill/Remove, authored by item51022 params1264/1265 and CS14419. */
final class Native950ConstructionPlankBoxBank {
    private static final Object BUSY = new Object();
    private Native950ConstructionPlankBoxBank() { }
    static void verify() {
        Native950QuestPinFile.verify("/native950/construction-plank-bank-950.properties");
        ItemDefinitions d = Native950CacheItems.definition(Native950ConstructionPlankBox.ITEM);
        if (!"Fill".equals(d.clientScriptData.get(1264)) || !"Remove".equals(d.clientScriptData.get(1265)))
            throw new IllegalStateException("Changed plank box bank actions");
        Native950ConstructionPlankBox.verify();
    }
    private static boolean live(Player p) {
        return p != null && p.isNative950() && p.isActive() && !p.hasFinished() && !p.isDead() && !p.isLocked()
                && p.getNextWorldTile() == null && p.getRealChannel() != null && p.getRealChannel().isActive()
                && p.getInterfaceManager().containsBankInterface() && Native950Skilling.containers(p) != null;
    }
    private static boolean plain(Item i) { return i != null && Native950ItemState.capture(i).isEmpty(); }
    /** Banking Remove returns contents to the bank; Fill takes unnoted bank stock, never backpack stock. */
    static int transfer(Player p, int boxSlot, boolean fill, BooleanSupplier current) {
        if (!live(p) || current == null || !current.getAsBoolean() || p.getTemporaryAttributtes().containsKey(BUSY)
                || boxSlot < 0 || boxSlot >= 28) return 0;
        Item box = p.getInventory().getItem(boxSlot);
        if (box == null || box.getId() != Native950ConstructionPlankBox.ITEM || box.getAmount() != 1 || !plain(box)
                || !Native950ConstructionPlankBox.validSaved(Native950FeatureState.stored(p).get(Native950ConstructionPlankBox.TAG))) return 0;
        verify(); p.getTemporaryAttributtes().put(BUSY, Boolean.TRUE);
        try {
            Native950ConstructionPlankBox.State state = Native950ConstructionPlankBox.state(p), after;
            byte[] beforeBox = state.encode();
            try { after = Native950ConstructionPlankBox.State.decode(beforeBox); } catch (java.io.IOException bad) { return 0; }
            Item[][] originalTabs = p.getBank().bankTabs;
            if (originalTabs == null || originalTabs.length != 1 || originalTabs[0] == null) return 0;
            Item[] original = originalTabs[0], identities = original.clone(), before = new Item[original.length];
            List<Item> next = new ArrayList<>();
            for (int i = 0; i < original.length; i++) { before[i] = Native950ItemState.copy(original[i]); next.add(Native950ItemState.copy(original[i])); }
            int[] moved = new int[Native950ConstructionPlankBox.PLANKS.length]; int total = 0;
            boolean placeholders = p.getBank().isLeavePlaceHolders();
            for (int n = 0; n < moved.length; n++) {
                int id = Native950ConstructionPlankBox.PLANKS[n], row = -1;
                for (int r = 0; r < next.size(); r++) if (next.get(r).getId() == id && plain(next.get(r))) { row = r; break; }
                int count = row < 0 ? 0 : next.get(row).getAmount();
                if (fill) {
                    int take = Math.min(Native950ConstructionPlankBox.CAPACITY[after.upgrades] - after.held[n], count);
                    if (take <= 0) continue;
                    after.held[n] += take; moved[n] = take;
                    if (count == take && !placeholders) next.remove(row); else next.set(row, new Item(id, count - take));
                } else {
                    int take = (int)Math.min((long)after.held[n], (long)Integer.MAX_VALUE - count);
                    if (take <= 0 || row < 0 && next.size() >= Bank.MAX_BANK_SIZE) continue;
                    after.held[n] -= take; moved[n] = take;
                    if (row < 0) next.add(new Item(id, take)); else next.set(row, new Item(id, count + take));
                }
                total += moved[n];
            }
            if (total == 0) { p.sendMessage(fill ? "There are no banked planks that fit in your plank box." : "No planks can be removed into your bank."); return 0; }
            Native950FeatureState features = Native950FeatureState.stored(p), saved;
            try { saved = features.with(Native950ConstructionPlankBox.TAG, after.encode()); } catch (IllegalArgumentException full) { return 0; }
            Native950Containers containers = Native950Skilling.containers(p);
            Native950Containers.EquipmentChange check = containers.prepareStateCheck();
            WorldTile at = new WorldTile(p); Object controller = p.getControlerManager().getControler(), channel = p.getRealChannel();
            for (int n = 0; n < moved.length; n++) if (moved[n] > 0) {
                int id = Native950ConstructionPlankBox.PLANKS[n];
                if (fill ? !p.getControlerManager().canDeleteInventoryItem(id, moved[n]) : !p.getControlerManager().canAddInventoryItem(id, moved[n])) return 0;
            }
            if (!live(p) || !current.getAsBoolean() || p.getRealChannel() != channel || controller != p.getControlerManager().getControler()
                    || !at.matches(p) || containers != Native950Skilling.containers(p) || features != Native950FeatureState.stored(p)
                    || state != Native950ConstructionPlankBox.state(p) || !Arrays.equals(beforeBox, state.encode())
                    || p.getInventory().getItem(boxSlot) != box || p.getBank().isLeavePlaceHolders() != placeholders
                    || p.getBank().bankTabs != originalTabs || originalTabs[0] != original || original.length != before.length) return 0;
            for (int r = 0; r < original.length; r++) if (original[r] != identities[r] || !Native950ItemState.same(original[r], before[r])) return 0;
            if (check.commit().moved == 0) return 0;
            p.getBank().bankTabs = new Item[][] { next.toArray(new Item[0]) };
            System.arraycopy(after.held, 0, state.held, 0, state.held.length); saved.commit(p);
            Native950ConstructionPlankBox.publish(p);
            p.sendMessage(fill ? "You fill your plank box with " + total + " banked planks." : "You remove " + total + " planks into your bank.");
            return total;
        } finally { p.getTemporaryAttributtes().remove(BUSY); }
    }
}
