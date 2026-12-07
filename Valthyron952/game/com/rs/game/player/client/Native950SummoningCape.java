package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.List;
import java.util.Map;

/**
 * SKILLS11 summoning: the Summoning cape of accomplishment.
 * <ul>
 *   <li>Sale ([[Summoning cape]], [[Pikkupstix]]): "It can be purchased for 99,000 coins ... alongside the Summoning hood
 *       from Pikkupstix in Taverley by players who have achieved level 99 Summoning ... gains a gold trim if the player has
 *       more than one level 99 skill." The master cape ([[Summoning master cape]]) is sold by Pikkupstix at 120 for
 *       120,000 (the cache's own param 4244 master-cape price, {@link Native950ShopPrices#MASTER_CAPE_PRICE}).</li>
 *   <li>Perk ({{Skill cape perks|Summoning}}): "provides a 2% chance not to consume a charm when infusing Summoning pouches
 *       (but not making binding contracts)". Like every other cape perk here it applies while the cape is worn.</li>
 * </ul>
 * SKILLS11P2 summoning: "or 92,000 coins with the ring of charos (a) or its imbued version" ([[Summoning cape]], 29 Sep 2026):
 * worn ring of charos (a) 6465 or ring of charos (a)(i) 15016 (dumps/items.txt).
 */
final class Native950SummoningCape {
    private Native950SummoningCape() { }

    static final int CAPE = 12169, CAPE_T = 12170, HOOD = 12171, MASTER_CAPE = 31292;
    /** Every Summoning cape variant: param 277 = Summoning and a 99/120 Summoning requirement (checked in the test). */
    static final int[] FAMILY = {12169, 12170, 12524, 31292, 34296, 34297};
    static final int PRICE = 99000, MASTER_PRICE = 120000, COINS = 995;
    static final int PERK_PERCENT = 2;
    static final int CHAROS_PRICE = 92000, RING_OF_CHAROS_A = 6465, RING_OF_CHAROS_AI = 15016;
    /** The cape-and-hood price: 92,000 while a ring of charos (a) or (a)(i) is worn, else 99,000. */
    static int price(Player p) {
        Item ring = p == null || p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_RING);
        return ring != null && (ring.getId() == RING_OF_CHAROS_A || ring.getId() == RING_OF_CHAROS_AI) ? CHAROS_PRICE : PRICE;
    }
    static String coins(int amount) { return String.format(java.util.Locale.ROOT, "%,d", amount); }
    static java.util.function.IntUnaryOperator rolls = com.rs.utils.Utils::random;

    static boolean worn(Player p) {
        if (p == null || p.getEquipment() == null) return false;
        Item cape = p.getEquipment().getItem(Equipment.SLOT_CAPE);
        if (cape == null) return false;
        for (int id : FAMILY) if (cape.getId() == id) return p.getSkills().getLevelForXp(Skills.SUMMONING) >= 99;
        return false;
    }

    /** After one pouch infusion: 2% while the cape is worn, the charm the recipe used comes back. */
    static void afterInfusion(Player p, Native950Production.Recipe r) {
        if (!worn(p) || r == null || r.produced()[0].getAmount() != 1) return;
        int charm = -1;
        for (Item i : r.consumed()) {
            int id = i.getId();
            if (id == Native950Summoning.GOLD_CHARM || id == Native950Summoning.GREEN_CHARM || id == Native950Summoning.CRIMSON_CHARM
                    || id == Native950Summoning.BLUE_CHARM || id == Native950Summoning.ELDER_CHARM) charm = id;
        }
        // "but not making binding contracts": the Ancient binding contract is not a pouch.
        ItemDefinitions made = ItemDefinitions.getItemDefinitions(r.produced()[0].getId());
        if (charm < 0 || made == null || made.name == null || !made.name.toLowerCase(java.util.Locale.ROOT).contains("pouch")) return;
        if (rolls.applyAsInt(100) >= PERK_PERCENT) return;
        if (Native950Skilling.giveItems(p, new Item[] {new Item(charm, 1)})) p.sendMessage("Your Summoning cape saves you a charm.");
    }

    /** The cache's own wear requirement (120 = virtual level, judged from experience like the equipment path does). */
    static boolean qualifies(Player p, int id) {
        ItemDefinitions d = Native950CacheItems.definition(id);
        return d != null && Native950EquipmentActions.missingRequirementsFromXp(Native950EquipmentTypes.requirements(d), p.getSkills()::getXp) == null;
    }

    static int ninetyNines(Player p) {
        int n = 0;
        for (int skill = 0; skill < Skills.SKILL_NAME.length; skill++) if (p.getSkills().getLevelForXp(skill) >= 99) n++;
        return n;
    }

    /** Pikkupstix's Trade list gains the cape rows the player qualifies for. */
    static void choices(Player p, List<Native950ProductionMenu.Choice> list) {
        int summoning = p.getSkills().getLevelForXp(Skills.SUMMONING);
        if (summoning >= 99) list.add(new Native950ProductionMenu.Choice("Buy Summoning cape and hood (" + coins(price(p)) + " coins)", n -> buyCape(p)));
        if (qualifies(p, MASTER_CAPE)) list.add(new Native950ProductionMenu.Choice("Buy Summoning master cape (120,000 coins)", n -> buyMaster(p)));
    }

    static boolean buyCape(Player p) {
        if (p.getSkills().getLevelForXp(Skills.SUMMONING) < 99) { p.sendMessage("You need level 99 Summoning to buy the Summoning cape."); return false; }
        int cape = ninetyNines(p) > 1 ? CAPE_T : CAPE;
        int price = price(p);
        if (p.getInventory().getAmountOf(COINS) < price) { p.sendMessage("You need " + coins(price) + " coins to buy the Summoning cape."); return false; }
        if (!Native950Skilling.exchange(p, new Item[] {new Item(COINS, price)}, new Item[] {new Item(cape, 1), new Item(HOOD, 1)})) {
            p.sendMessage("You need two free backpack spaces for the cape and hood."); return false;
        }
        p.sendMessage("Pikkupstix hands you the " + Native950Production.name(cape) + " and hood.");
        return true;
    }

    static boolean buyMaster(Player p) {
        if (!qualifies(p, MASTER_CAPE)) { p.sendMessage("You need level 120 Summoning to buy the Summoning master cape."); return false; }
        if (p.getInventory().getAmountOf(COINS) < MASTER_PRICE) { p.sendMessage("You need 120,000 coins to buy the Summoning master cape."); return false; }
        if (!Native950Skilling.exchange(p, new Item[] {new Item(COINS, MASTER_PRICE)}, new Item[] {new Item(MASTER_CAPE, 1)})) {
            p.sendMessage("You need a free backpack space for the cape."); return false;
        }
        p.sendMessage("Pikkupstix hands you the Summoning master cape.");
        return true;
    }

    /** For the test: the cache confirms each family member is a Summoning cape with a 99 or 120 requirement. */
    static boolean verified(int id) {
        ItemDefinitions d = Native950CacheItems.definition(id);
        Map<Integer, Integer> req = d == null ? null : Native950EquipmentTypes.requirements(d);
        return d != null && d.getCSOpcode(277, -1) == Skills.SUMMONING && d.equipSlot == Equipment.SLOT_CAPE && req != null
                && (Integer.valueOf(id == MASTER_CAPE ? 120 : 99).equals(req.get(Skills.SUMMONING)));
    }
}
