package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QDeathOfChivalry.*;

/**
 * Quest lamps 28928 (combat, p58=5000) and 28929 (Prayer 250 XP hardcoded - cache has no p58),
 * plus ancient 28930 (p58=35000) and 28932 (Prayer 60000 hardcoded).
 */
final class Native950QDeathOfChivalryLamps {
    private Native950QDeathOfChivalryLamps() { }

    static void rub(Native950QDeathOfChivalry q, Player p, int slot, int id) {
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so the lamp stays unrubbed."); return; }
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != id) return;
        if (id == LAMP_COMBAT) { rubCombat(q, p, slot); return; }
        if (id == LAMP_PRAYER) { rubPrayer(q, p, slot, 250); return; }
        if (id == LAMP_ANCIENT) { rubAncientCombat(q, p, slot); return; }
        if (id == LAMP_ANCIENT_PRAYER) {
            if (p.getSkills().getLevelForXp(Skills.PRAYER) < 65 || p.getSkills().getLevelForXp(Skills.STRENGTH) < 80) {
                p.sendMessage("You need 80 Strength and 65 Prayer to use this lamp."); return;
            }
            rubPrayer(q, p, slot, 60000);
        }
    }

    private static void rubCombat(Native950QDeathOfChivalry q, Player p, int slot) {
        if (q.valid(p) && q.flag(p, LAMP_COMBAT_RUBBED)) { p.sendMessage("Nothing interesting happens."); return; }
        List<Integer> skills = combatSkills(p, LAMP_COMBAT);
        if (skills.isEmpty()) { p.sendMessage("You need a level of at least 1 in a combat skill."); return; }
        double xp = ItemDefinitions.getItemDefinitions(LAMP_COMBAT).getCSOpcode(58, 0) / 10.0;
        Native950DndSkillChoice.open(p, slot, LAMP_COMBAT, "Choose a skill for " + (int) xp + " XP",
                skills.stream().mapToInt(Integer::intValue).toArray(),
                skill -> grantCombat(q, p, slot, skill, xp));
    }

    private static void rubAncientCombat(Native950QDeathOfChivalry q, Player p, int slot) {
        if (p.getSkills().getLevelForXp(Skills.STRENGTH) < 40) {
            p.sendMessage("You need 40 Strength to use this lamp."); return;
        }
        List<Integer> skills = combatSkills(p, LAMP_ANCIENT);
        skills.removeIf(s -> p.getSkills().getLevelForXp(s) < 40);
        if (skills.isEmpty()) { p.sendMessage("You need level 40 in a listed skill."); return; }
        double xp = ItemDefinitions.getItemDefinitions(LAMP_ANCIENT).getCSOpcode(58, 0) / 10.0;
        Native950DndSkillChoice.open(p, slot, LAMP_ANCIENT, "Choose a skill for " + (int) xp + " XP",
                skills.stream().mapToInt(Integer::intValue).toArray(),
                skill -> grantSimple(p, slot, LAMP_ANCIENT, skill, xp));
    }

    private static List<Integer> combatSkills(Player p, int lampId) {
        List<Integer> out = new ArrayList<Integer>();
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(lampId);
        int[][] rows = {{Skills.ATTACK, 4018}, {Skills.STRENGTH, 4019}, {Skills.DEFENCE, 4020}, {Skills.HITPOINTS, 4021},
                {Skills.RANGE, 4022}, {Skills.MAGIC, 4023}, {Skills.PRAYER, 4024}, {Skills.SUMMONING, 4025}, {Skills.NECROMANCY, 7946}};
        int min = Math.max(1, d.getCSOpcode(124, 1));
        for (int[] row : rows) {
            if (d.getCSOpcode(row[1], 0) == 1 && p.getSkills().getLevelForXp(row[0]) >= min) out.add(row[0]);
        }
        return out;
    }

    private static boolean grantCombat(Native950QDeathOfChivalry q, Player p, int slot, int skill, double xp) {
        if (!Native950QuestReach.ready(p) || p.isXpLocked()) return false;
        boolean ok = Native950QuestExchange.exchangeSlot(p, slot, LAMP_COMBAT, new Item[0], () -> q.word(p),
                () -> q.valid(p) && q.stage(p) >= COMPLETE && !q.flag(p, LAMP_COMBAT_RUBBED) && !p.isXpLocked(),
                () -> {
                    q.set(p, COMPLETE, q.flags(p) | LAMP_COMBAT_RUBBED);
                    p.getSkills().addNative950RewardXp(skill, xp);
                });
        if (ok) p.sendMessage("The lamp grants you " + (int) xp + " " + Skills.SKILL_NAME[skill] + " XP.");
        return ok;
    }

    private static boolean grantSimple(Player p, int slot, int lampId, int skill, double xp) {
        if (!Native950QuestReach.ready(p) || p.isXpLocked()) return false;
        boolean ok = Native950QuestExchange.exchangeSlot(p, slot, lampId, new Item[0], () -> 0L,
                () -> !p.isXpLocked() && p.getInventory().getItem(slot) != null && p.getInventory().getItem(slot).getId() == lampId,
                () -> p.getSkills().addNative950RewardXp(skill, xp));
        if (ok) p.sendMessage("The lamp grants you " + (int) xp + " " + Skills.SKILL_NAME[skill] + " XP.");
        return ok;
    }

    private static void rubPrayer(Native950QDeathOfChivalry q, Player p, int slot, double xp) {
        int id = p.getInventory().getItem(slot).getId();
        boolean questLamp = id == LAMP_PRAYER;
        boolean ok = Native950QuestExchange.exchangeSlot(p, slot, id, new Item[0],
                () -> questLamp ? q.word(p) : 0L,
                () -> !p.isXpLocked() && Native950QuestReach.ready(p)
                        && (!questLamp || (q.valid(p) && q.stage(p) >= COMPLETE)),
                () -> p.getSkills().addNative950RewardXp(Skills.PRAYER, xp));
        if (ok) p.sendMessage("The lamp grants you " + (int) xp + " Prayer XP.");
    }

    /** Replace an unowned, unrubbed quest reward lamp. */
    static void replace(Native950QDeathOfChivalry q, Player p, int lampId) {
        if (!q.valid(p) || q.stage(p) < COMPLETE || !Native950QuestRewards.delivered(p, q)) {
            p.sendMessage("Nothing interesting happens."); return;
        }
        if (Native950QuestExchange.owns(p, lampId)) { p.sendMessage("You already have that lamp."); return; }
        if (lampId == LAMP_COMBAT && q.flag(p, LAMP_COMBAT_RUBBED)) {
            p.sendMessage("You have already rubbed that lamp."); return;
        }
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(lampId)}, () -> q.word(p),
                () -> q.valid(p) && q.stage(p) >= COMPLETE && !Native950QuestExchange.owns(p, lampId)
                        && (lampId != LAMP_COMBAT || !q.flag(p, LAMP_COMBAT_RUBBED)),
                () -> { });
        if (ok) p.sendMessage("Saradomin replaces your lamp.");
        else p.sendMessage("You need backpack space.");
    }
}
