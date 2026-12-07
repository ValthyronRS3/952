package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Evaluates a quest's entry requirements from the 950 cache definition.
 *
 * <p>The journal already read all three kinds out of the definition to DRAW them - prerequisite
 * quests (opcode 13), skill levels (opcode 14) and a quest-point total (opcode 15) - and coloured
 * each green or red. Nothing checked them, so a quest could be started with every requirement unmet
 * and the red text was decoration.
 *
 * <p>This is that same evaluation, lifted out so there is ONE answer: the journal renders from it
 * and {@link Native950QuestRegistry.Native950Quest#start} refuses from it. A requirement is never
 * described in one place and enforced in another.
 *
 * <p>Quest points come from completed quest state, never the display-only varp 1297, and a prerequisite's state comes
 * from {@link Native950QuestRegistry}, so an unimplemented prerequisite reports the same coarse 910
 * state the journal shows rather than silently counting as complete.
 */
public final class Native950QuestRequirements {

    /** Quest points total. The journal writes it; requirements read it. */
    static final int QUEST_POINTS_VARP = 1297;

    /** One requirement line: what it is, and whether this player meets it. */
    public static final class Requirement {
        public final String text;
        public final boolean met;
        Requirement(String text, boolean met) { this.text = text; this.met = met; }
        @Override public String toString() { return text + (met ? " (met)" : " (NOT met)"); }
    }

    private Native950QuestRequirements() { }

    /**
     * Every entry requirement the cache states for this quest, in the order the journal lists them:
     * prerequisite quests, then skill levels, then quest points.
     */
    public static List<Requirement> evaluate(Player player, Native950QuestCatalog.Quest quest) {
        if (player == null || quest == null) return Collections.singletonList(new Requirement("Verified quest requirements",false));
        List<Requirement> out = new ArrayList<Requirement>();

        for (Integer definitionId : quest.prerequisites) {
            Native950QuestCatalog.Quest required = Native950QuestCatalog.byDefinition(definitionId);
            // A prerequisite the catalogue cannot resolve used to be skipped, and skipping it
            // SATISFIED it: met() saw one requirement fewer and the start path opened. Everything
            // else unknown in this class fails closed - an out-of-range skill id reports NOT met -
            // and the one place that is a gate must not be the one place that fails open. Measured
            // on this cache it is unreachable: 234 of the 363 quests state prerequisites, 399 links
            // in all, and every one resolves; Native950CooksAssistantAcceptance asserts that zero,
            // so a cache that introduces a dangling link is caught rather than silently admitted.
            if (required == null) { out.add(new Requirement("Quest " + definitionId, false)); continue; }
            out.add(new Requirement(required.name, Native950QuestRegistry.status(player, required.key) == 2));
        }

        for (int[] requirement : quest.skills) {
            int skill = requirement[0], level = requirement[1];
            boolean known = skill >= 0 && skill < Skills.SKILL_NAME.length;
            String name = known ? Skills.SKILL_NAME[skill] : "Skill " + skill;
            // Level for xp, not the boosted level: a requirement is not met by a potion.
            boolean met = known && player.getSkills() != null
                    && player.getSkills().getLevelForXp(skill) >= level;
            out.add(new Requirement(level + " " + name, met));
        }

        if (quest.pointRequirement > 0)
            out.add(new Requirement(quest.pointRequirement + " Quest Points", questPoints(player) >= quest.pointRequirement));

        return out;
    }

    /** True when every stated requirement is met, so the quest may begin. */
    public static boolean met(Player player, Native950QuestCatalog.Quest quest) {
        for (Requirement requirement : evaluate(player, quest)) if (!requirement.met) return false;
        return true;
    }

    /** Just the unmet ones, for a refusal message. */
    public static List<Requirement> unmet(Player player, Native950QuestCatalog.Quest quest) {
        List<Requirement> out = new ArrayList<Requirement>();
        for (Requirement requirement : evaluate(player, quest)) if (!requirement.met) out.add(requirement);
        return out;
    }

    /**
     * A refusal naming what is missing, or null when the quest may start. Kept short enough for a
     * chat line, because that is where a refused start is reported.
     */
    public static String refusal(Player player, Native950QuestCatalog.Quest quest) {
        if(player==null||quest==null)return "This quest is unavailable because its requirements could not be verified.";
        List<Requirement> missing = unmet(player, quest);
        if (missing.isEmpty()) return null;
        StringBuilder text = new StringBuilder("You need ");
        for (int i = 0; i < missing.size(); i++) {
            if (i > 0) text.append(i == missing.size() - 1 ? " and " : ", ");
            text.append(missing.get(i).text);
        }
        return text.append(" before you can start ").append(quest.name).append('.').toString();
    }

    /** No cache means unavailable; malformed paired-cache definitions must never open the gate. */
    public static Native950QuestCatalog.Quest definition(int questKey) {
        if(com.rs.cache.Cache.STORE==null)return null;
        return Native950QuestCatalog.get(questKey);
    }

    /** {@link #refusal} for a catalogue key, resolving the definition defensively. */
    public static String refusalFor(Player player, int questKey) {
        return refusal(player, definition(questKey));
    }

    static int questPoints(Player player) {
        return Native950QuestRegistry.questPoints(player);
    }
}
