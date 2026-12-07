package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * SKILLS11P2 slayer: the Slayer cape of accomplishment sale and the Slayer master cape perk.
 * <ul>
 *   <li>[[Slayer cape]] (29 Sep 2026): "It can be purchased for 99,000 coins (or 92,000 coins with the ring of charos (a)
 *       or its imbued version) alongside the Slayer hood from Kuradal ... by players who have achieved level 99 Slayer.
 *       Slayer capes ... will have a red trim if the player has more than one level 99 skill."</li>
 *   <li>[[Slayer master cape]]: "sold by Kuradal or in the Max Guild by Elen Anterth for 120,000 coins" (level 120).</li>
 *   <li>{{Skill cape perks|Slayer master}}: "gives a 20% chance to choose what a new task will be when obtaining a new
 *       Slayer assignment. This effect does not work for co-op slayer." Patch 25 March 2024: the choice lists the
 *       master's tasks "in alphabetical order".</li>
 * </ul>
 * Ids (cache 2721, dumps/items.txt): Slayer cape 9786, Slayer cape (t) 9787, Slayer hood 9788, Slayer master cape 31282,
 * ring of charos (a) 6465, ring of charos (a)(i) 15016, coins 995; Kuradal 9085.
 */
public final class Native950SlayerCape {
    private Native950SlayerCape() { }

    public static final int CAPE = 9786, CAPE_T = 9787, HOOD = 9788, MASTER_CAPE = 31282, COINS = 995,
            CHAROS_A = 6465, CHAROS_AI = 15016, KURADAL = 9085;
    public static final int PRICE = 99000, CHAROS_PRICE = 92000, MASTER_PRICE = 120000, CHOICE_PERCENT = 20;
    /** Acceptance seam: returns 0..99; null = production random. */
    static volatile java.util.function.IntUnaryOperator rolls;

    static boolean seller(NPC npc) { return npc != null && npc.getId() == KURADAL; }

    static int price(Player p) {
        Item ring = p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_RING);
        return ring != null && (ring.getId() == CHAROS_A || ring.getId() == CHAROS_AI) ? CHAROS_PRICE : PRICE;
    }
    static int ninetyNines(Player p) {
        int n = 0;
        for (int skill = 0; skill < Skills.SKILL_NAME.length; skill++) if (p.getSkills().getLevelForXp(skill) >= 99) n++;
        return n;
    }
    /** 120 Slayer = the virtual level from experience (104,273,167 XP). */
    static boolean master(Player p) { return p.getSkills().getXp(Skills.SLAYER) >= 104273167; }

    static String buyCape(Player p) {
        if (p.getSkills().getLevelForXp(Skills.SLAYER) < 99) return "You need level 99 Slayer to buy the Slayer cape.";
        int price = price(p), cape = ninetyNines(p) > 1 ? CAPE_T : CAPE;
        if (p.getInventory().getAmountOf(COINS) < price) return "The Slayer cape and hood cost " + String.format("%,d", price) + " coins.";
        if (!Native950Skilling.exchange(p, new Item[] {new Item(COINS, price)}, new Item[] {new Item(cape, 1), new Item(HOOD, 1)}))
            return "You need two free backpack spaces for the cape and hood.";
        return "Kuradal sells you the " + Native950Production.name(cape) + " and hood for " + String.format("%,d", price) + " coins.";
    }
    static String buyMasterCape(Player p) {
        if (!master(p)) return "You need level 120 Slayer to buy the Slayer master cape.";
        if (p.getInventory().getAmountOf(COINS) < MASTER_PRICE) return "The Slayer master cape costs 120,000 coins.";
        if (!Native950Skilling.exchange(p, new Item[] {new Item(COINS, MASTER_PRICE)}, new Item[] {new Item(MASTER_CAPE, 1)}))
            return "You need a free backpack space for the cape.";
        return "Kuradal sells you the Slayer master cape for 120,000 coins.";
    }

    // ------------------------------------------------------------------------------------------ master cape perk
    static boolean wearsMasterCape(Player p) {
        Item cape = p == null || p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_CAPE);
        return cape != null && cape.getId() == MASTER_CAPE;
    }
    /** The 20% roll, made once when an assignment is requested. */
    static boolean choiceRolled(Player p) {
        if (!wearsMasterCape(p)) return false;
        java.util.function.IntUnaryOperator r = rolls;
        int roll = r != null ? r.applyAsInt(100) : java.util.concurrent.ThreadLocalRandom.current().nextInt(100);
        return roll < CHOICE_PERCENT;
    }
    /** The assignments the player may choose from, alphabetical (patch 25 March 2024). */
    static List<Native950SlayerAssets.Assignment> choices(Player p, NPC npc) {
        List<Native950SlayerAssets.Assignment> rows = Native950Slayer.choosable(p, npc);
        List<Native950SlayerAssets.Assignment> out = new ArrayList<>(rows);
        Collections.sort(out, (a, b) -> Native950Slayer.categoryLabel(a.categoryId).compareToIgnoreCase(Native950Slayer.categoryLabel(b.categoryId)));
        return out;
    }
}
