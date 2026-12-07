package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.Player;

import java.util.Locale;
import java.util.function.BiPredicate;

/**
 * SKILLS11P2 necromancy: Kili's upgrade-task gate on the soul forge ([[Kili]] #Kili's tasks, fetched 29 Sep 2026).
 * <blockquote>Kili assigns the player tasks at each tier. ... Completing tasks for either deathwarden or deathdealer robe
 * armour will automatically unlock the relevant tier upgrades for Death Skull equipment. ... Tier 70 to 90 upgrades
 * require the completion of the quest The Spirit of War.</blockquote>
 * Tier 20 is the [[Kili Row]] quest; tiers 30-60 are Kili's Knowledge I-IV (tank / deathwarden line); tiers 70-90 are the
 * Kili's Knowledge tasks of the chosen line (deathwarden or deathdealer) after The Spirit of War. The task system
 * (equipment upgrade task list, soul urns) is not native, and neither quest is: per the standing rule the predicate is
 * coded and OPEN ({@link #TASKS_NATIVE} false, quest predicates true while the quests are not native), so crafting stays
 * gated on levels only until the tasks land. Flip {@link #TASKS_NATIVE} and record completions with {@link #taskDone}.
 */
public final class Native950NecromancyKili {
    private Native950NecromancyKili() { }

    /** Kili's upgrade tasks (soul urn, equipment upgrade task list) are not native yet. */
    static final boolean TASKS_NATIVE = false;
    public static final String KILI_ROW = "Kili Row", SPIRIT_OF_WAR = "The Spirit of War";
    /** Test seam: quest completion by catalogue name. */
    static BiPredicate<Player, String> questDone = Native950NecromancyTalents::questDone;
    /** Test seam: task completion (line, tier); nothing records tasks while {@link #TASKS_NATIVE} is false. */
    static TaskRecord taskDone = (p, line, tier) -> !TASKS_NATIVE;
    interface TaskRecord { boolean done(Player p, String line, int tier); }

    /** "tank" (deathwarden), "power" (deathdealer) or "skull" (Death Skull weapons, unlocked by either line). */
    static String line(int itemId) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(itemId);
        String n = d == null || d.getName() == null ? "" : d.getName().toLowerCase(Locale.ROOT);
        if (n.startsWith("deathwarden")) return "tank";
        if (n.startsWith("deathdealer")) return "power";
        return "skull";
    }
    /**
     * The tier of an upgrade output: its cache wear-requirement level (param 750 with skill param 749 - Necromancy for the
     * Death Skull pieces, Defence for the robes): tier 20 = level 20 ... tier 90 = level 90; the base tier 10 is level 1.
     */
    static int tier(int itemId) {
        ItemDefinitions d = Native950CacheItems.definition(itemId);
        return d == null ? 0 : d.getCSOpcode(750, 0);
    }

    /** Why the soul forge refuses this upgrade output, or null. */
    public static String refusal(Player p, int outputItem) {
        int tier = tier(outputItem);
        if (tier <= 10) return null;
        if (tier == 20) return questDone.test(p, KILI_ROW) ? null : "You need to complete Kili Row before Kili will teach you that upgrade.";
        if (tier >= 70 && !questDone.test(p, SPIRIT_OF_WAR)) return "Tier " + tier + " upgrades require completion of The Spirit of War.";
        String line = line(outputItem);
        boolean done = "skull".equals(line) ? taskDone.done(p, "tank", tier) || taskDone.done(p, "power", tier) : taskDone.done(p, line, tier);
        return done ? null : "Complete Kili's tier " + tier + " task before upgrading to that tier.";
    }
}
