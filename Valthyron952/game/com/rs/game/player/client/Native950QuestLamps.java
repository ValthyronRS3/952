package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * The standard quest XP lamps, ids 41350-41396 (43 lamps; 41375-41378 in that range are not lamps), routed
 * once for every quest: "Rub" on any of them is answered here after the quest modules and the pre-foundation
 * quests' own lamp hooks (Gertrude's 41352, the Restless Ghost's, Goblin Diplomacy's, Vampyre Slayer's 41374
 * keep theirs). None of them is in the 116-row generic table {@code xp-lamps-950.tsv}.
 *
 * <p><b>Cache facts</b> (probe {@code tools/quests100/LampProbe.java}, 23 Sep 2026): param 58 = XP x 10,
 * 124 = minimum level, 4242 = the fixed skill in engine numbering (41352 Cooking = 7, 41361 Constitution = 3,
 * 41380 Runecrafting = 20, 41392 Hunter = 21). A skill-choice lamp (41374 "Combat XP lamp") has no fixed skill
 * and instead carries flag params. <b>The flag -> skill mapping is the client's own</b>: script 6035 (the lamp
 * validator, decoded with {@code Valthyron952/tools/death2/cs2_decode_950.py} + {@code cs2_switch_950.py})
 * switches on the skill and reads exactly one param per case: Attack 4018, Strength 4019, Defence 4020,
 * Constitution 4021, Ranged 4022, Magic 4023, Prayer 4024, Summoning 4025, Herblore 4026, Slayer 4027,
 * Necromancy 7946 (a skill whose param is not 1 is refused). {@code resources/native950/quest-lamps-950.properties}
 * pins every lamp and script 6035.
 *
 * <p><b>Reward lamps outside the range</b> (Imp Catcher's 39841, The Grand Tree's 42924/42926, ...): a module that
 * lists the lamp's id in {@code itemIds()} gets its Rub routed here too ({@link #handlesDeclared}), when the cache
 * marks it as a reward lamp ({@link #isRewardLamp}: Rub at option 1, param 58 &gt; 0, and a fixed skill in param
 * 4242 or a choice flag). A missing 4242 is never read as 0 (Attack).
 *
 * <p>DIALOGUE-UI: a choice lamp opens the retail lamp skill screen (interface 1263, {@link Native950DndSkillChoice})
 * limited to the eligible skills, as retail does. XP is the lamp's fixed amount, granted through
 * {@code addNative950RewardXp}; an XP-locked player keeps the lamp.
 */
final class Native950QuestLamps {
    static final int FIRST = 41350, LAST = 41396, LAMP_COUNT = 43;
    static final String PINS = "/native950/quest-lamps-950.properties";
    /** {skill, param} rows of the client's lamp validator (script 6035), in the menu order. */
    static final int[][] CHOICE_PARAMS = {{Skills.ATTACK, 4018}, {Skills.STRENGTH, 4019}, {Skills.DEFENCE, 4020}, {Skills.HITPOINTS, 4021},
            {Skills.RANGE, 4022}, {Skills.MAGIC, 4023}, {Skills.PRAYER, 4024}, {Skills.SUMMONING, 4025}, {Skills.HERBLORE, 4026},
            {Skills.SLAYER, 4027}, {Skills.NECROMANCY, 7946}};
    private static Object verifiedStore;
    private Native950QuestLamps() { }

    private static ItemDefinitions definition(int id) { return Cache.STORE == null ? null : ItemDefinitions.getItemDefinitions(id); }

    /** A quest lamp: in range, "Rub" at option 1, a positive XP param, and a fixed skill or at least one choice flag. */
    static boolean isLamp(int id) {
        if (id < FIRST || id > LAST) return false;
        ItemDefinitions d = definition(id);
        if (d == null || d.inventoryOptions == null || d.inventoryOptions.length == 0 || !"Rub".equalsIgnoreCase(d.inventoryOptions[0])) return false;
        if (d.getCSOpcode(58) <= 0) return false;
        return !choices(id).isEmpty() || d.getName() != null && d.getName().endsWith("XP lamp");
    }

    static boolean handles(int id, String option) {
        if (!"Rub".equalsIgnoreCase(option) || id < FIRST || id > LAST) return false;
        for (Native950XpLamps.Lamp generic : Native950XpLamps.lamps()) if (generic.id == id) return false;
        return isLamp(id);
    }

    /**
     * A quest reward lamp anywhere in the cache: "Rub" at option 1, a positive XP param (58), and a fixed skill
     * (param 4242 present and a real skill) or at least one choice flag; never a lamp of the generic table.
     */
    static boolean isRewardLamp(int id) {
        ItemDefinitions d = definition(id);
        if (d == null || d.inventoryOptions == null || d.inventoryOptions.length == 0 || !"Rub".equalsIgnoreCase(d.inventoryOptions[0]) || d.getCSOpcode(58) <= 0) return false;
        if (Native950XpLamps.handles(id, "Rub")) return false;
        int fixed = d.getCSOpcode(4242, -1);
        return fixed >= 0 && fixed < Skills.SKILL_NAME.length || !choices(id).isEmpty();
    }

    /** Rub on a reward lamp a registered module lists in {@code itemIds()} ({@link Native950QuestHooks} checks the listing). */
    static boolean handlesDeclared(int id, String option) { return "Rub".equalsIgnoreCase(option) && isRewardLamp(id); }

    /** The fixed skill (param 4242), or -1 for a choice lamp or an item that names no skill (never read as Attack). */
    static int skill(int id) { return choices(id).isEmpty() ? definition(id).getCSOpcode(4242, -1) : -1; }
    static double xp(int id) { return definition(id).getCSOpcode(58) / 10.0; }
    static int minimumLevel(int id) { return Math.max(1, definition(id).getCSOpcode(124)); }
    /** The skills a choice lamp allows (empty for a fixed lamp). */
    static List<Integer> choices(int id) {
        List<Integer> out = new ArrayList<>();
        ItemDefinitions d = definition(id);
        if (d == null) return out;
        for (int[] row : CHOICE_PARAMS) if (d.getCSOpcode(row[1]) == 1) out.add(row[0]);
        return out;
    }

    /** Rub: a fixed lamp grants now; a choice lamp opens the skill menu. Any reward lamp ({@link #isRewardLamp}). */
    static void use(Player p, int slot, int id) {
        if (p == null || !isRewardLamp(id)) return;
        verifyCacheBindings();
        Item held = slot >= 0 && slot < 28 ? p.getInventory().getItem(slot) : null;
        if (held == null || held.getId() != id) return;
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so the lamp stays unrubbed."); return; }
        if (skill(id) >= 0) { rub(p, slot, id, skill(id)); return; }
        if (!choices(id).isEmpty()) choose(p, slot, id, held);
    }

    /** Grants the lamp's XP in {@code skill}, consuming the exact lamp in {@code slot}; false (with a message) when refused. */
    static boolean rub(Player p, int slot, int id, int skill) {
        if (skill < 0 || skill >= Skills.SKILL_NAME.length || !isRewardLamp(id) || !Native950QuestReach.ready(p)) return false;
        if (skill(id) >= 0 ? skill(id) != skill : !choices(id).contains(skill)) return false;
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so the lamp stays unrubbed."); return false; }
        int minimum = minimumLevel(id);
        if (p.getSkills().getLevelForXp(skill) < minimum) {
            p.sendMessage("You need a " + Skills.SKILL_NAME[skill] + " level of at least " + minimum + " to use this lamp on that skill.");
            return false;
        }
        double xp = xp(id);
        boolean done = Native950QuestExchange.exchangeSlot(p, slot, id, new Item[0], () -> 0,
                () -> !p.isXpLocked() && p.getSkills().getLevelForXp(skill) >= minimum,
                () -> p.getSkills().addNative950RewardXp(skill, xp));
        if (done) p.sendMessage("The lamp grants you " + amount(xp) + " " + Skills.SKILL_NAME[skill] + " XP.");
        return done;
    }

    private static String amount(double xp) {
        return xp == Math.rint(xp) ? String.format("%,d", (long) xp) : String.format("%,.1f", xp);
    }

    /** The choice menu (paged by five): only skills this lamp allows at or above its minimum level are offered. */
    static void choose(Player p, int slot, int id, Item claim) {
        List<Integer> eligible = new ArrayList<>();
        for (int skill : choices(id)) if (p.getSkills().getLevelForXp(skill) >= minimumLevel(id)) eligible.add(skill);
        if (eligible.isEmpty()) { p.sendMessage("You need a level of at least " + minimumLevel(id) + " in one of this lamp's skills to use it."); return; }
        // DIALOGUE-UI: the retail lamp skill screen (1263; script 785 draws the lamp's own skills from its params).
        Native950DndSkillChoice.open(p, slot, id, "Choose a skill for " + amount(xp(id)) + " XP", eligible.stream().mapToInt(Integer::intValue).toArray(),
                skill -> rub(p, slot, id, skill));
    }

    private static List<Step> page(Player p, int slot, int id, List<Integer> skills, int from) {
        List<String> labels = new ArrayList<>();
        List<List<Step>> branches = new ArrayList<>();
        int room = skills.size() - from > 5 ? 4 : 5;
        for (int i = from; i < skills.size() && labels.size() < room; i++) {
            int skill = skills.get(i);
            labels.add(Skills.SKILL_NAME[skill]);
            branches.add(steps(act(() -> { p.getDialogueManager().finishDialogue(); rub(p, slot, id, skill); return steps(END); })));
        }
        if (from + labels.size() < skills.size()) {
            int next = from + labels.size();
            labels.add("More...");
            branches.add(steps(act(() -> page(p, slot, id, skills, next))));
        }
        @SuppressWarnings("unchecked") List<Step>[] array = branches.toArray(new List[0]);
        return steps(menu("Choose a skill for " + amount(xp(id)) + " XP", labels.toArray(new String[0]), array));
    }

    /** Pins every lamp (and the validator script 6035) and re-checks the facts this class relies on. */
    static synchronized void verifyCacheBindings() {
        if (verifiedStore == Cache.STORE && verifiedStore != null) return;
        Native950QuestPinFile.verify(PINS);
        int lamps = 0;
        for (int id = FIRST; id <= LAST; id++) if (isLamp(id)) lamps++;
        if (lamps != LAMP_COUNT) throw new IllegalStateException("Quest lamp range changed: " + lamps + " lamps");
        if (!choices(41374).equals(java.util.Arrays.asList(Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.HITPOINTS, Skills.RANGE, Skills.MAGIC, Skills.NECROMANCY))
                || xp(41374) != 4825 || minimumLevel(41374) != 10)
            throw new IllegalStateException("Combat XP lamp 41374 changed");
        if (skill(41352) != Skills.COOKING || xp(41352) != 1525) throw new IllegalStateException("Cooking XP lamp 41352 changed");
        verifiedStore = Cache.STORE;
    }
}
