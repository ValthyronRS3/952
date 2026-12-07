package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * big8 PASS 2 (arc): the Waiko Reward Shop's XP lamps (RS3 wiki <i>Small / Medium / Large / Huge XP lamp (The Arc)</i>).
 *
 * <ul>
 *   <li><b>Skill-choice lamps</b> 37831-37834 [Rub]: "It can be used on your choice any of the following skills (all of
 *       which are associated with Player-owned ports)" - Agility, Herblore, Fishing, Thieving, Cooking, Prayer,
 *       Runecrafting, Slayer, Construction, Hunter, Dungeoneering, Divination - for {@code LampXP} x2 / x3 / x4 / x8
 *       (the wiki pages' multipliers), the standard lamp curve of {@link Native950XpLamps}. APPROXIMATION: the skill
 *       is chosen in the chatbox (the lamp window 1263 is owned by {@link Native950XpLamps}, whose catalogue these
 *       four items are not in); the cache flags the same twelve skills on the items (params 4762-4788).</li>
 *   <li><b>Random-skill lamps</b> (shop rows 33831-33834, shown with a "Small XP lamp (Agility)" icon): "A small XP lamp in a
 *       random Ports skill". The purchase draws one of the twelve skills and hands over that skill's ordinary lamp,
 *       which the native lamp window rubs: small = the skill's medium lamp (x2), large = large (x4), huge = huge (x8);
 *       a medium (x3) has no single ordinary lamp, so it is that skill's small (x1) and medium (x2) lamps together.</li>
 * </ul>
 */
final class Native950ArcLamps {
    static final int SMALL = 37831, MEDIUM = 37832, LARGE = 37833, HUGE = 37834;
    static final int[] MULTIPLIER = {2, 3, 4, 8};
    static final int[] PORTS_SKILLS = {Skills.AGILITY, Skills.HERBLORE, Skills.FISHING, Skills.THIEVING, Skills.COOKING, Skills.PRAYER,
            Skills.RUNECRAFTING, Skills.SLAYER, Skills.CONSTRUCTION, Skills.HUNTER, Skills.DUNGEONEERING, Skills.DIVINATION};

    private Native950ArcLamps() { }

    static boolean isLamp(int id) { return id >= SMALL && id <= HUGE; }

    /** Fixed-reward lamps: Sensei Seaworth's Hunter XP lamp (38771) and Ani's Farming XP lamp (39004), 50,000 XP each. */
    static final int HUNTER_LAMP = 38771, FARMING_LAMP = 39004, FIXED_XP = 50_000;
    static boolean isFixed(int id) { return id == HUNTER_LAMP || id == FARMING_LAMP; }

    /** "Rub" on a fixed lamp: "grants 50,000 Hunter experience when rubbed, destroying the lamp ... after a confirmation prompt". */
    static void rubFixed(Player p, int slot, int id) {
        int skill = id == HUNTER_LAMP ? Skills.HUNTER : Skills.FARMING;
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                menu("Gain " + String.format("%,d", FIXED_XP) + " " + Skills.SKILL_NAME[skill] + " XP from this lamp?", labels("Yes.", "No."),
                        steps(perform(() -> {
                            if (!Native950Skilling.exchangeSlot(p, slot, id, 1, new Item[0])) return;
                            double awarded = p.getSkills().addNative950RewardXp(skill, FIXED_XP);
                            p.sendMessage(String.format(java.util.Locale.ROOT, "You receive %.1f %s XP from the lamp.", awarded, Skills.SKILL_NAME[skill]));
                        })), steps(END))), () -> true));
    }

    static int size(int id) { return id - SMALL; }

    /** The XP a size-{@code size} Arc lamp gives in {@code skill} at {@code level}: the lamp curve times x2/x3/x4/x8. */
    static double xp(int skill, int level, int size) {
        return Math.floor(Native950XpLamps.reward(skill, level, 0) * MULTIPLIER[size] * 10.0 + 1e-6) / 10.0;
    }

    /** "Rub": the twelve Ports skills on the retail lamp skill screen (1263; DIALOGUE-UI, formerly three chatbox pages). */
    static void rub(Player p, int slot, int id) {
        if (!isLamp(id)) return;
        Native950DndSkillChoice.open(p, slot, id, "Choose a skill for this XP lamp.", PORTS_SKILLS, skill -> apply(p, slot, id, skill));
    }

    private static List<Step> page(Player p, int slot, int id, int from) {
        int shown = Math.min(4, PORTS_SKILLS.length - from);
        boolean more = from + shown < PORTS_SKILLS.length;
        String[] labels = new String[shown + (more ? 1 : 0)];
        @SuppressWarnings("unchecked") List<Step>[] branches = new List[labels.length];
        for (int i = 0; i < shown; i++) {
            int skill = PORTS_SKILLS[from + i];
            labels[i] = Skills.SKILL_NAME[skill];
            branches[i] = steps(perform(() -> apply(p, slot, id, skill)));
        }
        if (more) { labels[shown] = "More skills..."; branches[shown] = steps(act(() -> page(p, slot, id, from + 4))); }
        return steps(menu("Choose a skill for this XP lamp.", labels, branches));
    }

    /** Rubs the lamp in backpack {@code slot} on {@code skill}; true when the XP was given. */
    static boolean apply(Player p, int slot, int id, int skill) {
        boolean allowed = false;
        for (int s : PORTS_SKILLS) allowed |= s == skill;
        if (!allowed || !isLamp(id)) return false;
        if (p.isXpLocked()) { p.sendMessage("Unlock your experience gains before using a lamp."); return false; }
        if (p.getSkills().getXp(skill) >= Skills.MAXIMUM_EXP) { p.sendMessage("You already have the maximum XP in this skill."); return false; }
        double xp = xp(skill, p.getSkills().getLevelForXp(skill), size(id));
        if (!Native950Skilling.exchangeSlot(p, slot, id, 1, new Item[0])) return false;
        double awarded = p.getSkills().addNative950RewardXp(skill, xp);
        p.sendMessage(String.format(java.util.Locale.ROOT, "You receive %.1f %s XP from the lamp.", awarded, Skills.SKILL_NAME[skill]));
        return true;
    }

    /** The ordinary lamp of {@code skill} at size 0-3, or -1. */
    static int ordinaryLamp(int skill, int size) {
        for (Native950XpLamps.Lamp l : Native950XpLamps.lamps()) if (l.skill == skill && l.size == size) return l.id;
        return -1;
    }

    /** Backpack spaces one purchase of shop row {@code struct} needs. */
    static int shopLampItems(int struct) { return struct == 33832 ? 2 : 1; }

    /** Hands over one lamp bought from shop row {@code struct} (33831-33838). */
    static boolean giveShopLamp(Player p, int struct) {
        if (struct >= 33835 && struct <= 33838) return Native950Skilling.giveItem(p, SMALL + (struct - 33835), 1);
        int skill = PORTS_SKILLS[Native950ArcGathering.random.applyAsInt(PORTS_SKILLS.length)];
        int[] sizes = struct == 33831 ? new int[]{1} : struct == 33832 ? new int[]{0, 1} : struct == 33833 ? new int[]{2} : new int[]{3};
        boolean all = true;
        for (int size : sizes) { int lamp = ordinaryLamp(skill, size); all &= lamp > 0 && Native950Skilling.giveItem(p, lamp, 1); }
        return all;
    }
}
