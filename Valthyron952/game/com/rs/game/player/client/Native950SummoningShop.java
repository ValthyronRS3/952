package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The Summoning supply counter and Bogrog's shard swap.
 *
 * There is no native shop interface in this port, so the shopkeepers' own cache options ("Trade", "Swap") open
 * the already-bound production Make-X menu instead, which supplies the quantity input. Prices and swap values
 * are cache numbers, not invented ones: spirit shards cost their item value of 25 coins, matching "Players can
 * purchase spirit shards from Pikkupstix in Taverley for 25 coins each" ([[Spirit shards]]), and a swap pays the
 * item's own parameter 457 -- 117 shards for a granite lobster pouch, exactly the wiki's worked example of
 * "70% of the spirit shards required to make that pouch" ([[Bogrog]]).
 */
public final class Native950SummoningShop {
    /** Pikkupstix (Taverley, and the obelisk-side instance), Bogrog, Lord Amlodd. */
    static final int[] SHOPKEEPERS = { 6970, 6988, 4472, 20229 };
    static final int[] SWAPPERS = { 4472, 20229 };
    static final int COINS = 995;
    /** Everything on sale at a Summoning shop that this port can supply. */
    static final int[] STOCK = { Native950Summoning.SHARDS, Native950Summoning.EMPTY_POUCH };
    static final int MAX_BATCH = 30000;

    private Native950SummoningShop() { }

    private static boolean listed(int npcId, int[] ids) { for (int id : ids) if (id == npcId) return true; return false; }

    public static boolean handles(NPC npc, int option) {
        if (npc == null || option < 1 || option > 5) return false;
        if (!listed(npc.getId(), SHOPKEEPERS) || !Native950SummoningAssets.npc(npc.getId())) return false;
        String name = npc.getNative950MenuOption(option);
        if ("Trade".equalsIgnoreCase(name)) return true;
        return "Swap".equalsIgnoreCase(name) && listed(npc.getId(), SWAPPERS);
    }

    public static List<Native950ProductionMenu.Choice> choices(Player p, NPC npc, int option) {
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        if (!handles(npc, option) || p == null) return list;
        if ("Swap".equalsIgnoreCase(npc.getNative950MenuOption(option))) {
            for (final int id : swappable(p)) {
                final int value = swapValue(id);
                list.add(new Native950ProductionMenu.Choice(
                        "Swap " + Native950Production.name(id) + " (" + value + " spirit shards each)",
                        n -> swap(p, id, n)));
            }
            if (list.isEmpty()) p.sendMessage("Bring Summoning pouches or scrolls to swap them for spirit shards.");
            return list;
        }
        for (final int id : STOCK) {
            final int price = price(id);
            if (price < 1) continue;
            list.add(new Native950ProductionMenu.Choice(
                    "Buy " + Native950Production.name(id) + " (" + price + " coin" + (price == 1 ? "" : "s") + " each)",
                    n -> buy(p, id, n)));
        }
        if (npc.getId() == 6970 || npc.getId() == 6988) Native950SummoningCape.choices(p, list); // SKILLS11 summoning: Pikkupstix sells the Summoning cape
        return list;
    }

    /** The shop price is the item's own cache value; no markup is invented. */
    static int price(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        return d == null || !d.loaded ? -1 : d.getValue();
    }

    static boolean buy(Player p, int id, int quantity) {
        if (p == null || quantity < 1 || !Native950Familiars.ready(p)) return false;
        boolean stocked = false;
        for (int candidate : STOCK) stocked |= candidate == id;
        int price = price(id);
        if (!stocked || price < 1) return false;
        int affordable = p.getInventory().getAmountOf(COINS) / price;
        int wanted = Math.min(Math.min(quantity, MAX_BATCH), affordable);
        if (wanted < 1) { p.sendMessage("You cannot afford that."); return false; }
        if (!Native950Skilling.exchange(p, new Item[] { new Item(COINS, wanted * price) }, new Item[] { new Item(id, wanted) })) {
            p.sendMessage("You do not have room for that."); return false;
        }
        p.sendMessage("You buy " + wanted + " x " + Native950Production.name(id) + " for " + (wanted * price) + " coins.");
        return true;
    }

    /** Every distinct backpack item that the obelisk menu produces and that carries a swap value. */
    static List<Integer> swappable(Player p) {
        List<Integer> ids = new ArrayList<Integer>();
        Set<Integer> seen = new LinkedHashSet<Integer>();
        for (int slot = 0; slot < 28; slot++) {
            Item item = p.getInventory().getItem(slot);
            if (item == null || !Native950Familiars.ordinary(item) || !seen.add(item.getId())) continue;
            if (swapValue(item.getId()) > 0) ids.add(item.getId());
        }
        return ids;
    }

    /** Parameter 457 is the retail swap payout; only obelisk products may be swapped. */
    static int swapValue(int id) {
        boolean product = false;
        for (Native950Production.Recipe r : Native950Summoning.recipes()) if (r.produced()[0].getId() == id) { product = true; break; }
        if (!product) return 0;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        int value = d == null ? -1 : d.getCSOpcode(457, -1);
        return value < 1 || value > 100000 ? 0 : value;
    }

    /** Parameters 770/771 carry the skill gate the shopkeeper enforces before he will take an item. */
    static int requiredLevel(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (d == null || d.getCSOpcode(770, -1) != Skills.SUMMONING) return 1;
        int level = d.getCSOpcode(771, -1);
        return level < 1 || level > 120 ? 1 : level;
    }

    static boolean swap(Player p, int id, int quantity) {
        if (p == null || quantity < 1 || !Native950Familiars.ready(p)) return false;
        int value = swapValue(id);
        if (value < 1) return false;
        int required = requiredLevel(id);
        if (p.getSkills().getLevelForXp(Skills.SUMMONING) < required) {
            p.sendMessage("You need Summoning level " + required + " before he will take that."); return false;
        }
        int held = p.getInventory().getAmountOf(id);
        int wanted = Math.min(Math.min(quantity, MAX_BATCH), held);
        if (wanted < 1) { p.sendMessage("You have none of those to swap."); return false; }
        long payout = (long) wanted * value;
        if (payout > Integer.MAX_VALUE) { p.sendMessage("That is too many to swap at once."); return false; }
        if (!Native950Skilling.exchange(p, new Item[] { new Item(id, wanted) }, new Item[] { new Item(Native950Summoning.SHARDS, (int) payout) })) {
            p.sendMessage("You do not have room for the shards."); return false;
        }
        p.sendMessage("You swap " + wanted + " x " + Native950Production.name(id) + " for " + payout + " spirit shards.");
        return true;
    }
}
