package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QDeathPlateau.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Death Plateau's reward lamps (items 23085-23090, "Reward lamp" versions 1-6): the three quest lamps give 100 XP and the
 * fifteen supply-run lamps 180 XP, "in any skill" (wiki Reward lamp). The cache carries no XP or skill params for them
 * (the RS3 server script decides), so they are not generic quest lamps; this module routes their Rub. Version 1 is taken
 * as the quest's lamp and versions 2-6 as runs 1-5 (the wiki's order; the definitions are otherwise identical).
 *
 * <p>APPROXIMATED like every quest lamp here: retail shows the lamp skill screen; the skills are offered as a paged
 * dialogue menu. Invention is offered only once it is unlocked (80 Crafting, Smithing and Divination). Each rub is
 * counted in the quest flags so a lost lamp can be replaced by Denulth or the Ambush Commander, never a rubbed one.</p>
 */
final class Native950QDeathPlateauLamps {
    private Native950QDeathPlateauLamps() { }

    /** 0 = the quest's lamp, 1-5 = the supply run a lamp came from. */
    static int run(int lampId) { return lampId == QUEST_LAMP ? 0 : lampId - runLamp(1) + 1; }
    static double xp(int lampId) { return run(lampId) == 0 ? QUEST_LAMP_XP : RUN_LAMP_XP; }

    /** A lamp this character earned and has not yet rubbed all of. */
    static boolean rubbable(Native950QDeathPlateau q, Player p, int lampId) {
        if (!q.at(p, COMPLETE)) return false;
        int flags = q.questFlags(p), run = run(lampId);
        if (run == 0) return Native950QuestRewards.delivered(p, q) && questLampsRubbed(flags) < LAMPS_PER_RUN;
        return run >= 1 && run <= runs(flags) && runLampsRubbed(flags, run) < LAMPS_PER_RUN;
    }
    static List<Integer> skills(Player p) {
        List<Integer> out = new ArrayList<>();
        boolean invention = p.getSkills().getLevelForXp(Skills.CRAFTING) >= 80 && p.getSkills().getLevelForXp(Skills.SMITHING) >= 80
                && p.getSkills().getLevelForXp(Skills.DIVINATION) >= 80 && Native950InventionTutorial.mayGainXp(p);
        for (int skill = 0; skill < Skills.SKILL_COUNT; skill++) if (skill != Skills.INVENTION || invention) out.add(skill);
        return out;
    }

    static void rub(Native950QDeathPlateau q, Player p, int slot, int lampId) {
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so the lamp stays unrubbed."); return; }
        if (!rubbable(q, p, lampId)) { p.sendMessage("Nothing interesting happens."); return; }
        Item claim = p.getInventory().getItem(slot);
        List<Integer> skills = skills(p);
        // DIALOGUE-UI: the retail lamp skill screen (1263) instead of a paged chatbox list.
        Native950DndSkillChoice.open(p, slot, lampId, "Choose a skill for " + (int) xp(lampId) + " XP", skills.stream().mapToInt(Integer::intValue).toArray(),
                skill -> grant(q, p, slot, lampId, skill));
    }
    private static List<Step> page(Native950QDeathPlateau q, Player p, int slot, int lampId, List<Integer> skills, int from) {
        List<String> labels = new ArrayList<>();
        List<List<Step>> branches = new ArrayList<>();
        int room = skills.size() - from > 5 ? 4 : 5;
        for (int i = from; i < skills.size() && labels.size() < room; i++) {
            int skill = skills.get(i);
            labels.add(Skills.SKILL_NAME[skill]);
            branches.add(steps(act(() -> { p.getDialogueManager().finishDialogue(); grant(q, p, slot, lampId, skill); return steps(END); })));
        }
        if (from + labels.size() < skills.size()) {
            int next = from + labels.size();
            labels.add("More...");
            branches.add(steps(act(() -> page(q, p, slot, lampId, skills, next))));
        }
        @SuppressWarnings("unchecked") List<Step>[] array = branches.toArray(new List[0]);
        return steps(menu("Choose a skill for " + (int) xp(lampId) + " XP", labels.toArray(new String[0]), array));
    }

    /** Consumes the exact lamp in {@code slot}, grants the XP and counts the rub, in one exchange. */
    static boolean grant(Native950QDeathPlateau q, Player p, int slot, int lampId, int skill) {
        if (skill < 0 || skill >= Skills.SKILL_COUNT || !skills(p).contains(skill) || !Native950QuestReach.ready(p)) return false;
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so the lamp stays unrubbed."); return false; }
        if (!rubbable(q, p, lampId)) return false;
        int flags = q.flags(p), run = run(lampId);
        int next = run == 0 ? withQuestLamps(flags, questLampsRubbed(flags) + 1) : withRunLamps(flags, run, runLampsRubbed(flags, run) + 1);
        if (!q.legalRow(COMPLETE, next)) return false;
        double xp = xp(lampId);
        boolean done = Native950QuestExchange.exchangeSlot(p, slot, lampId, new Item[0], () -> q.word(p),
                () -> !p.isXpLocked() && rubbable(q, p, lampId) && q.flags(p) == flags,
                () -> { q.set(p, COMPLETE, next); p.getSkills().addNative950RewardXp(skill, xp); });
        if (done) p.sendMessage("The lamp grants you " + (int) xp + " " + Skills.SKILL_NAME[skill] + " XP.");
        return done;
    }
}
