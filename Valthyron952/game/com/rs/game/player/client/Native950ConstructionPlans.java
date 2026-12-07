package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.util.Set;
import java.util.TreeSet;

/**
 * Learned furniture plans. "Furniture plans: ..." items carry a cache "Learn" inventory option; learning
 * one consumes it and permanently unlocks its furniture, and a specific plan can only be learned once
 * (RS3 wiki, Furniture plans). The learned set is the only Construction state that has to survive a
 * logout, and it is saved as a bounded, sorted list of pinned plan item ids inside the version-5
 * {@link Native950SkillProgress} block.
 */
public final class Native950ConstructionPlans {
    /** Hard bound on the saved list; the cache holds 56 unnoted "Furniture plans: ..." items. */
    public static final int MAX_PLANS = 128;
    private static final Object KEY = new Object();

    private Native950ConstructionPlans() { }

    @SuppressWarnings("unchecked")
    private static Set<Integer> state(Player p) {
        Object existing = p.getTemporaryAttributtes().get(KEY);
        if (existing instanceof Set) return (Set<Integer>) existing;
        Set<Integer> learned = new TreeSet<Integer>();
        p.getTemporaryAttributtes().put(KEY, learned);
        return learned;
    }

    public static boolean learned(Player p, int planItemId) {
        return p != null && state(p).contains(planItemId);
    }

    public static boolean learn(Player p, int planItemId) {
        if (p == null || !Native950ConstructionTables.allPlans().contains(planItemId)) return false;
        Set<Integer> learned = state(p);
        return learned.size() < MAX_PLANS && learned.add(planItemId);
    }

    /** Ascending, duplicate-free snapshot for the save file. */
    public static int[] snapshot(Player p) {
        if (p == null) return new int[0];
        Set<Integer> learned = state(p);
        int[] result = new int[learned.size()];
        int i = 0;
        for (int id : learned) result[i++] = id;
        return result;
    }

    /**
     * Validates a decoded snapshot: bounded length, strictly ascending, and every id a known plan item.
     * An unknown id would be a cache change or a tampered save, so the whole block is rejected.
     */
    public static int[] validateSnapshot(int[] values) {
        if (values == null || values.length > MAX_PLANS) throw new IllegalArgumentException("Invalid learned plan count");
        int previous = -1;
        for (int id : values) {
            if (id <= previous) throw new IllegalArgumentException("Unsorted or duplicate learned plan " + id);
            previous = id;
        }
        return values.clone();
    }

    public static void restore(Player p, int[] values) {
        int[] copy = validateSnapshot(values);
        Set<Integer> learned = new TreeSet<Integer>();
        Set<Integer> known = Native950ConstructionTables.allPlans();
        for (int id : copy) if (known.isEmpty() || known.contains(id)) learned.add(id);
        p.getTemporaryAttributtes().put(KEY, learned);
    }
}
