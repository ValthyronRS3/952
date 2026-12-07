package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.Map;

/**
 * SKILLS11P2 construction: the Construction cape of accomplishment.
 * <ul>
 *   <li>Sale ([[Construction cape]]): "It can be purchased for 99,000 coins (or 92,000 coins with the ring of charos (a)
 *       or its imbued version) alongside the Construction hood from any Estate agent by players who have achieved level 99
 *       in the Construction skill ... Should a player achieve skill mastery in a second skill after Construction, the
 *       Construction cape will turn into a Construction cape (t)". The master cape costs the cache's master-cape price
 *       (120,000, {@link Native950ShopPrices#MASTER_CAPE_PRICE}) at 120 (the cache's own wear requirement).</li>
 *   <li>Perk (Template:Skill cape perks, Construction): "has a 5% chance to save any plank type when building. This perk
 *       will activate during Construction Contracts, and while using a furniture workbench and a portable workbench. Only
 *       one plank per action can be saved by the cape when it triggers." Chat line (Construction Contracts, "Material and
 *       plank types"): "Your skillcape allows you to save a plank."</li>
 *   <li>Master perk (Construction master): "causes planks to be crafted in 1 tick instead of the usual 2 ticks, and
 *       provides a 7% chance to save planks when constructing furniture." APPROX (wiki silent on how the two stack): the
 *       master cape's 7% replaces the 5% wherever the cape saves a plank.</li>
 * </ul>
 * Kept out of {@code skillcape-perks-950.tsv} (fixed 72-row catalogue) per the pass-2 contract.
 */
public final class Native950ConstructionCape {
    private Native950ConstructionCape() { }

    static final int CAPE = 9789, CAPE_T = 9790, HOOD = 9791, MASTER_CAPE = 31275, COINS = 995;
    /** Every wearable Construction cape (param 277 = Construction and a 99 / 120 Construction requirement, checked in the test). */
    static final int[] FAMILY = { 9789, 9790, 34276, 34277, 34615, 34616, 34617, 34618, 31275, 53775, 53811, 53840 };
    static final int[] MASTER_FAMILY = { 31275, 53775 };
    static final int PRICE = 99000, CHAROS_PRICE = 92000, MASTER_PRICE = 120000;
    static final int RING_OF_CHAROS_A = 6465, RING_OF_CHAROS_AI = 15016;
    static final int SAVE_PERCENT = 5, MASTER_SAVE_PERCENT = 7;
    static final String SAVE_MESSAGE = "Your skillcape allows you to save a plank.";
    /** Test seam: a roll in [0, 100). */
    static java.util.function.IntUnaryOperator rolls = com.rs.utils.Utils::random;

    private static boolean in(int id, int[] ids) { for (int i : ids) if (i == id) return true; return false; }

    /** The worn cape item id when it is a Construction cape the player may wear (cache requirement met), else -1. */
    static int worn(Player p) {
        if (p == null || p.getEquipment() == null || p.getSkills() == null) return -1;
        Item cape = p.getEquipment().getItem(Equipment.SLOT_CAPE);
        if (cape == null || !in(cape.getId(), FAMILY)) return -1;
        return qualifies(p, cape.getId()) ? cape.getId() : -1;
    }
    public static boolean wearing(Player p) { return worn(p) > 0; }
    public static boolean wearingMaster(Player p) { int id = worn(p); return id > 0 && in(id, MASTER_FAMILY); }

    /** Save chance in percent while the cape is worn (0 without it). */
    static int saveChance(Player p) { return wearingMaster(p) ? MASTER_SAVE_PERCENT : wearing(p) ? SAVE_PERCENT : 0; }

    /** One roll per action: true when the cape saves one plank ("Only one plank per action"). The caller sends {@link #SAVE_MESSAGE}. */
    static boolean savesPlank(Player p) {
        int chance = saveChance(p);
        return chance > 0 && rolls.applyAsInt(100) < chance;
    }

    /** Master perk: planks are crafted in 1 tick instead of the usual 2. */
    static int plankTicks(Player p, int ticks) { return wearingMaster(p) && ticks == 2 ? 1 : ticks; }

    /** The cache's own wear requirement (99, or 120 for the master cape, judged from experience). */
    static boolean qualifies(Player p, int id) {
        ItemDefinitions d = Native950CacheItems.definition(id);
        return d != null && Native950EquipmentActions.missingRequirementsFromXp(Native950EquipmentTypes.requirements(d), p.getSkills()::getXp) == null;
    }
    /** For the test: the cache confirms each family member is a Construction cape (param 277) with a 99 or 120 requirement. */
    static boolean verified(int id) {
        ItemDefinitions d = Native950CacheItems.definition(id);
        Map<Integer, Integer> req = d == null ? null : Native950EquipmentTypes.requirements(d);
        return d != null && d.getCSOpcode(277, -1) == Skills.CONSTRUCTION && d.equipSlot == Equipment.SLOT_CAPE && req != null
                && Integer.valueOf(in(id, MASTER_FAMILY) ? 120 : 99).equals(req.get(Skills.CONSTRUCTION));
    }

    static int ninetyNines(Player p) {
        int n = 0;
        for (int skill = 0; skill < Skills.SKILL_NAME.length; skill++) if (p.getSkills().getLevelForXp(skill) >= 99) n++;
        return n;
    }
    static boolean charos(Player p) {
        Item ring = p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_RING);
        return ring != null && (ring.getId() == RING_OF_CHAROS_A || ring.getId() == RING_OF_CHAROS_AI);
    }
    static int price(Player p) { return charos(p) ? CHAROS_PRICE : PRICE; }

    /** Estate agent shop rows the player qualifies for (labels, actions appended in place). */
    static void rows(Player p, java.util.List<String> labels, java.util.List<Runnable> actions) {
        if (p.getSkills().getLevelForXp(Skills.CONSTRUCTION) >= 99) {
            labels.add("Construction cape and hood (" + String.format("%,d", price(p)) + " coins)"); actions.add(() -> buyCape(p));
        }
        if (qualifies(p, MASTER_CAPE)) { labels.add("Construction master cape (120,000 coins)"); actions.add(() -> buyMaster(p)); }
    }

    static boolean buyCape(Player p) {
        if (p.getSkills().getLevelForXp(Skills.CONSTRUCTION) < 99) { p.sendMessage("You need level 99 Construction to buy the Construction cape."); return false; }
        int cost = price(p), cape = ninetyNines(p) > 1 ? CAPE_T : CAPE;
        if (p.getInventory().getAmountOf(COINS) < cost) { p.sendMessage("You need " + String.format("%,d", cost) + " coins to buy the Construction cape."); return false; }
        if (!Native950Skilling.exchange(p, new Item[] { new Item(COINS, cost) }, new Item[] { new Item(cape, 1), new Item(HOOD, 1) })) {
            p.sendMessage("You need two free backpack spaces for the cape and hood."); return false;
        }
        p.sendMessage("The estate agent hands you the " + Native950Production.name(cape) + " and hood.");
        return true;
    }

    static boolean buyMaster(Player p) {
        if (!qualifies(p, MASTER_CAPE)) { p.sendMessage("You need level 120 Construction to buy the Construction master cape."); return false; }
        if (p.getInventory().getAmountOf(COINS) < MASTER_PRICE) { p.sendMessage("You need 120,000 coins to buy the Construction master cape."); return false; }
        if (!Native950Skilling.exchange(p, new Item[] { new Item(COINS, MASTER_PRICE) }, new Item[] { new Item(MASTER_CAPE, 1) })) {
            p.sendMessage("You need a free backpack space for the cape."); return false;
        }
        p.sendMessage("The estate agent hands you the Construction master cape.");
        return true;
    }
}
