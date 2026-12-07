package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QSweptAway.*;

/**
 * Ten lifetime portions, counted when a bowl is filled (bits 16-19). Drinking spends that bowl:
 * XP is 10 times the boosted current level, or 5 times for Invention. A destroyed bowl is not refunded.
 */
final class Native950QSweptAwayGoulash {
    private Native950QSweptAwayGoulash() { }

    static void fill(Native950QSweptAway q, Player p, int slot) {
        if (!q.valid(p) || q.stage(p) < COMPLETE) { p.sendMessage("The cauldron isn't ready to serve yet."); return; }
        int flags = q.flags(p);
        int taken = portions(flags);
        if (taken >= PORTION_CAP) { p.sendMessage("The cauldron is empty."); return; }
        int bowl = bowlSlot(p, slot);
        if (bowl < 0) { p.sendMessage("You need a bowl to fill from the cauldron."); return; }
        final int next = withPortions(flags, taken + 1);
        if (!q.legalRow(COMPLETE, next)) return;
        boolean ok = Native950QuestExchange.exchangeSlot(p, bowl, BOWL, new Item[]{new Item(GOULASH, 1)}, () -> q.word(p),
                () -> q.at(p, COMPLETE) && q.flags(p) == flags && portions(flags) < PORTION_CAP, () -> q.set(p, COMPLETE, next));
        if (ok) p.sendMessage("You fill the bowl with Maggie's goulash. Portions taken: " + (taken + 1) + "/" + PORTION_CAP + ".");
        else p.sendMessage("You can't fill a bowl from the cauldron just now.");
    }

    static void drink(Native950QSweptAway q, Player p, int slot) {
        Item item = p.getInventory().getItem(slot);
        if (item == null || item.getId() != GOULASH) return;
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so the goulash stays in the bowl."); return; }
        int[] allowed = skills(p);
        if (allowed.length == 0) { p.sendMessage("There is no skill that goulash can improve for you."); return; }
        Native950DndSkillChoice.open(p, slot, GOULASH, "Choose a skill for Maggie's goulash", allowed, skill -> grant(q, p, slot, skill));
    }

    private static boolean grant(Native950QSweptAway q, Player p, int slot, int skill) {
        if (skill < 0 || skill >= Skills.SKILL_COUNT || !Native950QuestReach.ready(p) || p.isXpLocked()) return false;
        if (!allowed(p, skill)) return false;
        int level = p.getSkills().getLevel(skill);
        int amount = (skill == Skills.INVENTION ? 5 : 10) * level;
        boolean done = Native950QuestExchange.exchangeSlot(p, slot, GOULASH, new Item[0], () -> q.word(p),
                () -> !p.isXpLocked() && allowed(p, skill) && p.getSkills().getLevel(skill) == level, () -> p.getSkills().addNative950RewardXp(skill, amount));
        if (done) p.sendMessage("The goulash grants you " + amount + " " + Skills.SKILL_NAME[skill] + " XP.");
        return done;
    }

    private static int[] skills(Player p) {
        List<Integer> out = new ArrayList<Integer>();
        for (int skill = 0; skill < Skills.SKILL_COUNT; skill++) if (allowed(p, skill)) out.add(skill);
        int[] ids = new int[out.size()];
        for (int i = 0; i < out.size(); i++) ids[i] = out.get(i);
        return ids;
    }

    private static boolean allowed(Player p, int skill) {
        return skill != Skills.INVENTION || Native950InventionTutorial.mayGainXp(p);
    }

    private static int bowlSlot(Player p, int slot) {
        if (slot >= 0 && slot < 28) {
            Item item = p.getInventory().getItem(slot);
            if (item != null && item.getId() == BOWL && item.getAmount() == 1 && Native950QuestExchange.ordinary(item)) return slot;
        }
        for (int s = 0; s < 28; s++) {
            Item item = p.getInventory().getItem(s);
            if (item != null && item.getId() == BOWL && item.getAmount() == 1 && Native950QuestExchange.ordinary(item)) return s;
        }
        return -1;
    }
}
