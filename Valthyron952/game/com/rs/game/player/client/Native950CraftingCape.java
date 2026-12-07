package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.List;

/**
 * SKILLS15 crafting: the Crafting Cape of Accomplishment seller. RS3 wiki "Master Crafter": "he sells the Crafting cape and
 * hood to members who achieve level 99 in Crafting for 99,000 coins (or at 'half price' of only 92,000 coins while wearing
 * the ring of charos (a) or its imbued version), as well as the Crafting master cape for 120,000 coins to members who achieve
 * true skill mastery by reaching virtual level 120 (equivalent to 104,273,167 experience) in Crafting". "Crafting cape":
 * "Should a player achieve skill mastery in a second skill after Crafting, the Crafting cape will turn into a Crafting cape
 * (t)". The Master Crafter's harvested transcript (npc-transcripts-950.tsv) has no purchase branch, so at 99 Crafting his
 * "Talk to" opens the sale choices with the ordinary conversation as the last choice (same pattern as the Agility,
 * Construction and Necromancy sellers). The retro-appearance toggle is not built.
 */
public final class Native950CraftingCape {
    private Native950CraftingCape() { }

    public static final int MASTER_CRAFTER = 805;
    static final int CAPE = 9780, CAPE_T = 9781, HOOD = 9782, MASTER_CAPE = 31280, COINS = 995;
    static final int PRICE = 99000, CHAROS_PRICE = 92000, MASTER_PRICE = 120000;
    static final int RING_OF_CHAROS_A = 6465, RING_OF_CHAROS_AI = 15016;

    static boolean wearing(Player p, int... ids) {
        if (p == null || p.getEquipment() == null) return false;
        for (int id : ids) for (int slot = 0; slot < 19; slot++) {
            Item item = p.getEquipment().getItem(slot);
            if (item != null && item.getId() == id) return true;
        }
        return false;
    }
    static int price(Player p) { return wearing(p, RING_OF_CHAROS_A, RING_OF_CHAROS_AI) ? CHAROS_PRICE : PRICE; }
    static boolean qualifiesCape(Player p) { return p != null && p.getSkills() != null && p.getSkills().getLevelForXp(Skills.CRAFTING) >= 99; }
    static boolean qualifiesMaster(Player p) {
        ItemDefinitions d = Native950CacheItems.definition(MASTER_CAPE);
        return p != null && d != null && Native950EquipmentActions.missingRequirementsFromXp(Native950EquipmentTypes.requirements(d), p.getSkills()::getXp) == null;
    }
    static int ninetyNines(Player p) {
        int n = 0;
        for (int skill = 0; skill < Skills.SKILL_NAME.length; skill++) if (p.getSkills().getLevelForXp(skill) >= 99) n++;
        return n;
    }

    /** The Master Crafter's "Talk to" is claimed only once a cape is for sale; below 99 his transcript runs unchanged. */
    static boolean handlesNpc(Player p, NPC n, int option) {
        return p != null && n != null && n.getId() == MASTER_CRAFTER && "Talk to".equalsIgnoreCase(n.getNative950MenuOption(option))
                && qualifiesCape(p);
    }

    static List<Native950ProductionMenu.Choice> choices(Player p, NPC n) {
        List<Native950ProductionMenu.Choice> choices = new ArrayList<>();
        if (qualifiesCape(p))
            choices.add(new Native950ProductionMenu.Choice("Buy a Crafting cape and hood (" + String.format("%,d", price(p)) + " coins)", () -> buyCape(p)));
        if (qualifiesMaster(p))
            choices.add(new Native950ProductionMenu.Choice("Buy a Crafting master cape (120,000 coins)", () -> buyMaster(p)));
        choices.add(new Native950ProductionMenu.Choice("Talk about the Crafting Guild.", () -> Native950Transcripts.talk(p, n)));
        return choices;
    }

    static boolean talk(Player p, NPC n) {
        Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();
        if (menu == null) return false;
        Native950FaceLock.lock(p, n);
        menu.openChoices("Master Crafter", choices(p, n));
        return true;
    }

    static boolean buyCape(Player p) {
        if (!qualifiesCape(p)) { p.sendMessage("You need level 99 Crafting to buy the Crafting cape."); return false; } // local text
        int price = price(p), cape = ninetyNines(p) > 1 ? CAPE_T : CAPE;
        if (p.getInventory().getAmountOf(COINS) < price) { p.sendMessage("You need " + String.format("%,d", price) + " coins to buy the Crafting cape."); return false; }
        if (!Native950Skilling.exchange(p, new Item[] {new Item(COINS, price)}, new Item[] {new Item(cape, 1), new Item(HOOD, 1)})) {
            p.sendMessage("You need two free backpack spaces for the cape and hood."); return false;
        }
        p.sendMessage("The Master Crafter hands you the " + Native950Production.name(cape) + " and hood."); // local text
        return true;
    }

    static boolean buyMaster(Player p) {
        if (!qualifiesMaster(p)) { p.sendMessage("You need level 120 Crafting to buy the Crafting master cape."); return false; }
        if (p.getInventory().getAmountOf(COINS) < MASTER_PRICE) { p.sendMessage("You need 120,000 coins to buy the Crafting master cape."); return false; }
        if (!Native950Skilling.exchange(p, new Item[] {new Item(COINS, MASTER_PRICE)}, new Item[] {new Item(MASTER_CAPE, 1)})) {
            p.sendMessage("You need a free backpack space for the cape."); return false;
        }
        p.sendMessage("The Master Crafter hands you the Crafting master cape."); // local text
        return true;
    }
}
