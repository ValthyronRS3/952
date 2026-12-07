package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;

/**
 * BIG8 Archaeology: [[Materials cart]] "Deposit materials" (RS3 wiki, fetched 27 Sep 2026): excavated materials, noted
 * or not, go straight to the player's material storage; types that do not fit the storage capacity go to the bank.
 */
public final class Native950ArchaeologyCart {
    private Native950ArchaeologyCart() { }

    public static boolean isCart(WorldObject o) { return o != null && "Materials cart".equals(o.getDefinitions().name); }

    /** Returns the number of materials moved (storage + bank). */
    public static int deposit(Player p) {
        int[] stock = Native950Archaeology.materials(p);
        int stored = 0, banked = 0;
        for (int slot = 0; slot < p.getInventory().getItems().getSize(); slot++) {
            Item item = p.getInventory().getItems().get(slot);
            if (item == null) continue;
            int id = item.getId();
            ItemDefinitions d = Native950CacheItems.definition(id);
            int base = d != null && d.certTemplateId >= 0 ? d.certId : id;
            int saved = Native950Archaeology.materialSlot(base);
            if (saved < 0) continue;
            int n = item.getAmount();
            if (!Native950ArchaeologyGuild.capacityFull(p, stock, saved)) {
                if (!Native950Skilling.exchange(p, new Item[]{new Item(id, n)}, new Item[0])) continue;
                stock[saved] = (int) Math.min(Integer.MAX_VALUE, (long) stock[saved] + n); stored += n;
            } else {
                com.rs.game.player.Bank bank = p.getBank();
                ItemDefinitions type = Native950CacheItems.definition(base);
                if (bank == null || type == null || !Native950Banking.bankable(type) || (bank.getItem(base) == null && !bank.hasBankSpace())) continue;
                if (!Native950Skilling.exchange(p, new Item[]{new Item(id, n)}, new Item[0])) continue;
                bank.addItem(new Item(base, n), false); banked += n;
            }
        }
        if (stored > 0) Native950Archaeology.restoreMaterials(p, stock);
        if (stored + banked == 0) p.sendMessage("You have no excavated materials to deposit.");
        else p.sendMessage("You deposit " + stored + " material" + (stored == 1 ? "" : "s") + " into your material storage"
                + (banked > 0 ? " and send " + banked + " to your bank (storage full)" : "") + ".");
        return stored + banked;
    }
}
