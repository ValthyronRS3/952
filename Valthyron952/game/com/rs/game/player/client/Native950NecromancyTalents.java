package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.util.Locale;

/**
 * SKILLS11 necromancy: per-talent requirements from the wiki talent tree (Template:Talents, used by
 * Talents and Well of Souls) that sit on top of the tier's level and soul count, which
 * {@link Native950NecromancyAbilityExpansion} already enforces.
 *
 * <p>Levels ("with Necromancy N"): Conjure Skeleton Warrior 2, Threads of Fate 44, Spectral Scythe 62,
 * Greater Bone Shield 73, Life Transfer 76, Darkness 86, Split Soul 92, Conjure Undead Army 99.
 * Quests: Threads of Fate needs Rune Mythos (the tier 3 "incantations" note); Greater Bone Shield, Life
 * Transfer, Darkness and Invoke Death need Tomes of the Warlock; Split Soul needs The Temple at
 * Senntisten. A quest gate is enforced only when that quest is native on this server (standing rule:
 * non-native quests stay ungated, the predicate is in place).</p>
 */
public final class Native950NecromancyTalents {
    private Native950NecromancyTalents() { }

    public static int level(String key) {
        switch (key) {
            case "skeleton": return 2;
            case "threads": return 44;
            case "scythe": return 62;
            case "greater_shield": return 73;
            case "life_transfer": return 76;
            case "darkness": return 86;
            case "split_soul": return 92;
            case "army": return 99;
            default: return 0;
        }
    }

    public static String quest(String key) {
        switch (key) {
            case "threads": return "Rune Mythos";
            case "greater_shield": case "life_transfer": case "darkness": case "invoke_death": return "Tomes of the Warlock";
            case "split_soul": return "The Temple at Senntisten";
            default: return null;
        }
    }

    /** Completion of a quest by catalogue name; true when the quest is not native (ungated). */
    public static boolean questDone(Player player, String name) {
        if (name == null) return true;
        java.util.Collection<Native950QuestCatalog.Quest> all;
        try { all = Native950QuestCatalog.all(); } catch (RuntimeException noCatalogue) { return true; }
        for (Native950QuestCatalog.Quest quest : all) {
            if (quest.name == null || !quest.name.trim().toLowerCase(Locale.ROOT).equals(name.toLowerCase(Locale.ROOT))) continue;
            if (!Native950QuestRegistry.implemented(quest.key)) return true;
            return Native950QuestRegistry.status(player, quest.key) == 2;
        }
        return true;
    }

    /** Refusal text for a talent's own level/quest gate, or null. */
    public static String refusal(Player player, String key) {
        int need = level(key);
        if (player.getSkills().getLevelForXp(com.rs.game.player.Skills.NECROMANCY) < need)
            return "This talent requires Necromancy " + need + ".";
        String quest = quest(key);
        if (quest != null && !questDone(player, quest)) return "This talent requires completion of " + quest + ".";
        return null;
    }
}
