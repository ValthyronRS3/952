package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.List;

/**
 * SKILLS11P2 agility (29 Sep 2026): the Agility Cape of Accomplishment seller. RS3 wiki "Agility cape": "It can be purchased for
 * 99,000 coins (or 92,000 coins with a ring of charos (a) or its imbued version) alongside the Agility hood from Cap'n Izzy
 * No-Beard at the Brimhaven Agility Arena by players who have achieved level 99 in Agility"; "Agility master cape": "The cape
 * is sold by Cap'n Izzy No-Beard in Brimhaven ... for 120,000 coins" (virtual level 120). The trimmed cape is given to a player
 * with more than one 99 (Cape of Accomplishment rule, as Native950SummoningCape). Cap'n Izzy's "Talk to" opens the choices;
 * his "Pay" stays the arena fee (Native950AgilityArena). The retro-appearance toggle is not built.
 */
final class Native950AgilityCape {
    private Native950AgilityCape() { }

    static final int CAPE = 9771, CAPE_T = 9772, HOOD = 9773, MASTER_CAPE = 31277, COINS = 995;
    static final int PRICE = 99000, CHAROS_PRICE = 92000, MASTER_PRICE = 120000;
    static final int RING_OF_CHAROS_A = 6465, RING_OF_CHAROS_AI = 15016;

    static boolean handlesNpc(NPC npc, int option) {
        return npc != null && npc.getId() == Native950AgilityArena.CAPN_IZZY && "Talk to".equalsIgnoreCase(npc.getNative950MenuOption(option));
    }

    static int price(Player p) { return Native950AgilitySkills11.wearing(p, RING_OF_CHAROS_A, RING_OF_CHAROS_AI) ? CHAROS_PRICE : PRICE; }

    static boolean qualifiesMaster(Player p) {
        ItemDefinitions d = Native950CacheItems.definition(MASTER_CAPE);
        return d != null && Native950EquipmentActions.missingRequirementsFromXp(Native950EquipmentTypes.requirements(d), p.getSkills()::getXp) == null;
    }

    static void talk(Player p, Native950ProductionMenu menu) {
        List<Native950ProductionMenu.Choice> choices = new ArrayList<>();
        if (p.getSkills().getLevelForXp(Skills.AGILITY) >= 99)
            choices.add(new Native950ProductionMenu.Choice("Buy Agility cape and hood (" + String.format("%,d", price(p)) + " coins)", () -> buyCape(p)));
        if (qualifiesMaster(p)) choices.add(new Native950ProductionMenu.Choice("Buy Agility master cape (120,000 coins)", () -> buyMaster(p)));
        if (choices.isEmpty()) { p.sendMessage("Cap'n Izzy No-Beard: Come back when you've mastered Agility, and I'll sell you a cape."); return; } // local text
        choices.add(new Native950ProductionMenu.Choice("Nothing, thanks.", () -> { }));
        if (menu != null) menu.openChoices("Cap'n Izzy No-Beard", choices);
    }

    static int ninetyNines(Player p) {
        int n = 0;
        for (int skill = 0; skill < Skills.SKILL_NAME.length; skill++) if (p.getSkills().getLevelForXp(skill) >= 99) n++;
        return n;
    }

    static boolean buyCape(Player p) {
        if (p.getSkills().getLevelForXp(Skills.AGILITY) < 99) { p.sendMessage("You need level 99 Agility to buy the Agility cape."); return false; }
        int price = price(p);
        int cape = ninetyNines(p) > 1 ? CAPE_T : CAPE;
        if (p.getInventory().getAmountOf(COINS) < price) { p.sendMessage("You need " + String.format("%,d", price) + " coins to buy the Agility cape."); return false; }
        if (!Native950Skilling.exchange(p, new Item[] { new Item(COINS, price) }, new Item[] { new Item(cape, 1), new Item(HOOD, 1) })) {
            p.sendMessage("You need two free backpack spaces for the cape and hood."); return false;
        }
        p.sendMessage("Cap'n Izzy No-Beard hands you the " + Native950Production.name(cape) + " and hood.");
        return true;
    }

    static boolean buyMaster(Player p) {
        if (!qualifiesMaster(p)) { p.sendMessage("You need level 120 Agility to buy the Agility master cape."); return false; }
        if (p.getInventory().getAmountOf(COINS) < MASTER_PRICE) { p.sendMessage("You need 120,000 coins to buy the Agility master cape."); return false; }
        if (!Native950Skilling.exchange(p, new Item[] { new Item(COINS, MASTER_PRICE) }, new Item[] { new Item(MASTER_CAPE, 1) })) {
            p.sendMessage("You need a free backpack space for the cape."); return false;
        }
        p.sendMessage("Cap'n Izzy No-Beard hands you the Agility master cape.");
        return true;
    }
}
