package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QGunnarsGround.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Gunnar's Ground's antique lamp (item 19775): wiki "Antique lamp (Gunnar's Ground)" - "200 experience to a skill of choice at
 * level 5 or above". The cache carries the XP (param 58 = 2000, XP x 10) and the minimum level (param 124 = 5) but no fixed
 * skill (4242) and no choice flags, so it is not one of the framework's reward lamps ({@link Native950QuestLamps#isRewardLamp});
 * this module routes its Rub. APPROXIMATED like every quest lamp here: retail shows the lamp skill screen; the skills at level
 * 5 or above are offered as a paged dialogue menu (Invention only once it is unlocked, as for Death Plateau's lamps).
 */
final class Native950QGunnarsGroundLamp {
    private Native950QGunnarsGroundLamp() { }

    static double xp() { return ItemDefinitions.getItemDefinitions(LAMP).getCSOpcode(58, 0) / 10.0; }
    static int minimum() { return Math.max(1, ItemDefinitions.getItemDefinitions(LAMP).getCSOpcode(124, 0)); }

    static List<Integer> skills(Player p) {
        List<Integer> out = new ArrayList<>();
        boolean invention = p.getSkills().getLevelForXp(Skills.CRAFTING) >= 80 && p.getSkills().getLevelForXp(Skills.SMITHING) >= 80
                && p.getSkills().getLevelForXp(Skills.DIVINATION) >= 80 && Native950InventionTutorial.mayGainXp(p);
        for (int skill = 0; skill < Skills.SKILL_COUNT; skill++)
            if ((skill != Skills.INVENTION || invention) && p.getSkills().getLevelForXp(skill) >= minimum()) out.add(skill);
        return out;
    }

    static void rub(Native950QGunnarsGround q, Player p, int slot) {
        Item claim = p.getInventory().getItem(slot);
        if (claim == null || claim.getId() != LAMP) return;
        if (!q.at(p, COMPLETE)) { p.sendMessage(NOTHING); return; }
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so the lamp stays unrubbed."); return; }
        List<Integer> skills = skills(p);
        if (skills.isEmpty()) { p.sendMessage("You need a level of at least " + minimum() + " in a skill to use this lamp."); return; }
        // DIALOGUE-UI: the retail lamp skill screen (1263) instead of a paged chatbox list.
        Native950DndSkillChoice.open(p, slot, LAMP, "Choose a skill for " + (int) xp() + " XP", skills.stream().mapToInt(Integer::intValue).toArray(),
                skill -> grant(q, p, slot, skill));
    }

    private static List<Step> page(Native950QGunnarsGround q, Player p, int slot, List<Integer> skills, int from) {
        List<String> labels = new ArrayList<>();
        List<List<Step>> branches = new ArrayList<>();
        int room = skills.size() - from > 5 ? 4 : 5;
        for (int i = from; i < skills.size() && labels.size() < room; i++) {
            int skill = skills.get(i);
            labels.add(Skills.SKILL_NAME[skill]);
            branches.add(steps(act(() -> { p.getDialogueManager().finishDialogue(); grant(q, p, slot, skill); return steps(END); })));
        }
        if (from + labels.size() < skills.size()) {
            int next = from + labels.size();
            labels.add("More...");
            branches.add(steps(act(() -> page(q, p, slot, skills, next))));
        }
        @SuppressWarnings("unchecked") List<Step>[] array = branches.toArray(new List[0]);
        return steps(menu("Choose a skill for " + (int) xp() + " XP", labels.toArray(new String[0]), array));
    }

    /** Consumes the exact lamp in {@code slot} and grants its XP, in one exchange. */
    static boolean grant(Native950QGunnarsGround q, Player p, int slot, int skill) {
        if (skill < 0 || skill >= Skills.SKILL_COUNT || !Native950QuestReach.ready(p) || !q.at(p, COMPLETE) || !skills(p).contains(skill)) return false;
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so the lamp stays unrubbed."); return false; }
        double xp = xp();
        boolean done = Native950QuestExchange.exchangeSlot(p, slot, LAMP, new Item[0], () -> q.word(p),
                () -> !p.isXpLocked() && q.at(p, COMPLETE) && skills(p).contains(skill),
                () -> p.getSkills().addNative950RewardXp(skill, xp));
        if (done) p.sendMessage("The lamp grants you " + (int) xp + " " + Skills.SKILL_NAME[skill] + " XP.");
        return done;
    }
}
