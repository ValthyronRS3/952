package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QMythsOfTheWhiteLands.*;

/**
 * Antique lamp 13446, shared by Myths of the White Lands and the Lumbridge beginner tasks. The cache carries the XP
 * (param 58 = 5000, so 500 XP) and the minimum level (param 124 = 1) and no fixed skill, so Rub opens the lamp skill
 * screen. Rub is not gated on this quest: a lamp from the beginner tasks uses the same item.
 */
final class Native950QMythsOfTheWhiteLandsLamp {
    private Native950QMythsOfTheWhiteLandsLamp() { }

    static double xp() { return ItemDefinitions.getItemDefinitions(LAMP).getCSOpcode(58, 0) / 10.0; }
    static int minimum() { return Math.max(1, ItemDefinitions.getItemDefinitions(LAMP).getCSOpcode(124, 0)); }

    static List<Integer> skills(Player p) {
        List<Integer> out = new ArrayList<Integer>();
        boolean invention = p.getSkills().getLevelForXp(Skills.CRAFTING) >= 80 && p.getSkills().getLevelForXp(Skills.SMITHING) >= 80
                && p.getSkills().getLevelForXp(Skills.DIVINATION) >= 80 && Native950InventionTutorial.mayGainXp(p);
        for (int skill = 0; skill < Skills.SKILL_COUNT; skill++)
            if ((skill != Skills.INVENTION || invention) && p.getSkills().getLevelForXp(skill) >= minimum()) out.add(skill);
        return out;
    }

    static void rub(Native950QMythsOfTheWhiteLands q, Player p, int slot) {
        Item claim = p.getInventory().getItem(slot);
        if (claim == null || claim.getId() != LAMP) return;
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so the lamp stays unrubbed."); return; }
        List<Integer> known = skills(p);
        if (known.isEmpty()) { p.sendMessage("You need a level of at least " + minimum() + " in a skill to use this lamp."); return; }
        Native950DndSkillChoice.open(p, slot, LAMP, "Choose a skill for " + (int) xp() + " XP", known.stream().mapToInt(Integer::intValue).toArray(),
                skill -> grant(q, p, slot, skill));
    }

    static boolean grant(Native950QMythsOfTheWhiteLands q, Player p, int slot, int skill) {
        if (skill < 0 || skill >= Skills.SKILL_COUNT || !Native950QuestReach.ready(p) || !skills(p).contains(skill)) return false;
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so the lamp stays unrubbed."); return false; }
        double amount = xp();
        boolean done = Native950QuestExchange.exchangeSlot(p, slot, LAMP, new Item[0], () -> q.word(p),
                () -> !p.isXpLocked() && skills(p).contains(skill),
                () -> p.getSkills().addNative950RewardXp(skill, amount));
        if (done) p.sendMessage("The lamp grants you " + (int) amount + " " + Skills.SKILL_NAME[skill] + " XP.");
        return done;
    }
}
