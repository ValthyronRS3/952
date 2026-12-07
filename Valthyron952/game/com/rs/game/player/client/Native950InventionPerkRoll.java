package com.rs.game.player.client;

import com.rs.game.player.actions.invention.InventionData.Perk;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * One gizmo build, exactly as the RS3 wiki "Calculator:Perks#Perk generation" describes it.
 *
 * <ol>
 * <li>Invent budget = sum of 5 rolls (6 for an ancient gizmo) of random(0, floor(level/2)+20); raised to the
 *     Invention level when it falls below it (boosted level counts).</li>
 * <li>For each slot in order middle, top, left, right, bottom (then top-left, top-right, bottom-left,
 *     bottom-right on an ancient gizmo) each perk the material can give adds base + random(0, roll) to that
 *     perk's value; at most 20 distinct perks are tracked. A non-ancient material in an ancient gizmo has its
 *     base and roll scaled by 80% (floored).</li>
 * <li>Each perk's rank is the highest threshold the value reaches (ancient-only ranks only in an ancient
 *     gizmo); below the lowest threshold it is rank 0 with cost 0 but stays in the array.</li>
 * <li>The array is sorted by rank cost with the game's modified quicksort, then walked backwards: a perk whose
 *     cost is strictly below the remaining budget is taken and its cost subtracted; stop at two perks.</li>
 * <li>A two-slot perk (Enhanced Devoted / Enhanced Efficient) clears the other perk. No perk = failure (nothing
 *     is consumed).</li>
 * </ol>
 * {@code random(x, y)} is an integer in [x, y-1].
 */
public final class Native950InventionPerkRoll {
    public static final int STANDARD_SLOTS = 5, ANCIENT_SLOTS = 9, MAX_TRACKED = 20;

    private Native950InventionPerkRoll() {}

    static final class Entry {
        final int perk, rank, cost;
        Entry(int perk, int rank, int cost) { this.perk = perk; this.rank = rank; this.cost = cost; }
    }

    static int random(Random random, int bound) { return bound <= 0 ? 0 : random.nextInt(bound); }

    public static int budget(int level, boolean ancient, Random random) {
        int total = 0, rolls = ancient ? 6 : 5, bound = level / 2 + 20;
        for (int i = 0; i < rolls; i++) total += random(random, bound);
        return Math.max(total, level);
    }

    /** Materials by slot (-1 empty). Returns the generated perks (0, 1 or 2); empty = the build failed. */
    public static List<Perk> generate(int level, int gizmoType, int[] slots, boolean ancient, Random random) {
        if (gizmoType < 0 || gizmoType > 2 || slots == null || slots.length > (ancient ? ANCIENT_SLOTS : STANDARD_SLOTS))
            throw new IllegalArgumentException("Invalid gizmo board");
        Map<Integer, Integer> values = new LinkedHashMap<>();
        for (int material : slots) {
            if (material < 0) continue;
            Native950InventionPerkData.MaterialDef def = Native950InventionPerkData.material(material);
            if (def == null) throw new IllegalArgumentException("Unknown material " + material);
            if (def.ancientOnly() && !ancient) throw new IllegalArgumentException("Ancient material in a normal gizmo");
            boolean scale = ancient && !def.ancientOnly();
            for (Native950InventionPerkData.Contribution c : def.contributions(gizmoType)) {
                if (!values.containsKey(c.perkId) && values.size() >= MAX_TRACKED) continue;
                int base = scale ? (int) Math.floor(c.base * 0.8) : c.base, roll = scale ? (int) Math.floor(c.roll * 0.8) : c.roll;
                int value = base + random(random, roll);
                Integer prior = values.get(c.perkId);
                values.put(c.perkId, prior == null ? value : prior + value);
            }
        }
        // The budget roll comes after the perk values in the wiki's ordering; both are independent.
        int budget = budget(level, ancient, random);
        List<Entry> entries = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : values.entrySet()) entries.add(rank(e.getKey(), e.getValue(), ancient));
        return select(entries, budget);
    }

    /**
     * BIG8P2 invention: the perks this board can possibly produce, for the retail board's "Possible perks include:"
     * list (client script 12188). Each row is {perkId, lowestRank, highestRank}: a rank is listed when some value in the
     * perk's reachable range [sum of base, sum of base + roll - 1] lands on it and its cost is below the largest
     * possible budget (the selection needs budget > cost). Rank-0 / zero-cost outcomes are never listed. Rows keep the
     * order in which the board's slots first name the perk.
     */
    public static List<int[]> possible(int level, int gizmoType, int[] slots, boolean ancient) {
        Map<Integer, int[]> range = new LinkedHashMap<>();
        for (int material : slots) {
            if (material < 0) continue;
            Native950InventionPerkData.MaterialDef def = Native950InventionPerkData.material(material);
            if (def == null || def.ancientOnly() && !ancient) continue;
            boolean scale = ancient && !def.ancientOnly();
            for (Native950InventionPerkData.Contribution c : def.contributions(gizmoType)) {
                if (!range.containsKey(c.perkId) && range.size() >= MAX_TRACKED) continue;
                int base = scale ? (int) Math.floor(c.base * 0.8) : c.base, roll = scale ? (int) Math.floor(c.roll * 0.8) : c.roll;
                int[] r = range.get(c.perkId);
                if (r == null) range.put(c.perkId, r = new int[2]);
                r[0] += base;
                r[1] += base + Math.max(0, roll - 1);
            }
        }
        int maxBudget = Math.max(level, (ancient ? 6 : 5) * Math.max(0, level / 2 + 20 - 1));
        List<int[]> out = new ArrayList<>();
        for (Map.Entry<Integer, int[]> e : range.entrySet()) {
            Native950InventionPerkData.PerkDef def = Native950InventionPerkData.perk(e.getKey());
            if (def == null) continue;
            int lo = e.getValue()[0], hi = e.getValue()[1], min = 0, max = 0;
            List<Native950InventionPerkData.Rank> allowed = new ArrayList<>();
            for (Native950InventionPerkData.Rank r : def.ranks) if (!r.ancientOnly || ancient) allowed.add(r);
            allowed.sort((a, b) -> Integer.compare(a.threshold, b.threshold));
            for (int i = 0; i < allowed.size(); i++) {
                Native950InventionPerkData.Rank r = allowed.get(i);
                int top = i + 1 < allowed.size() ? allowed.get(i + 1).threshold - 1 : Integer.MAX_VALUE;
                if (r.rank <= 0 || r.cost <= 0 || r.cost >= maxBudget || hi < r.threshold || lo > top) continue;
                if (min == 0 || r.rank < min) min = r.rank;
                if (r.rank > max) max = r.rank;
            }
            if (max > 0) out.add(new int[]{def.id, min, max});
        }
        return out;
    }

    static Entry rank(int perkId, int value, boolean ancient) {
        Native950InventionPerkData.PerkDef def = Native950InventionPerkData.perk(perkId);
        int rank = 0, cost = 0, best = -1;
        for (Native950InventionPerkData.Rank r : def.ranks) {
            if (r.ancientOnly && !ancient) continue;
            if (value >= r.threshold && r.threshold > best) { best = r.threshold; rank = r.rank; cost = r.cost; }
        }
        return new Entry(perkId, rank, cost);
    }

    static List<Perk> select(List<Entry> entries, int budget) {
        Entry[] sorted = entries.toArray(new Entry[0]);
        if (sorted.length > 1) quicksort(0, sorted.length - 1, sorted);
        List<Perk> out = new ArrayList<>();
        boolean twoSlot = false;
        for (int i = sorted.length - 1; i >= 0 && out.size() < 2; i--) {
            Entry e = sorted[i];
            if (e.cost == 0) continue;
            if (budget > e.cost) {
                out.add(new Perk(e.perk, e.rank));
                budget -= e.cost;
                twoSlot |= Native950InventionPerkData.perk(e.perk).twoSlot;
            }
        }
        if (twoSlot && out.size() > 1) out.remove(1);
        return out;
    }

    /** The game's quicksort (wiki JS transcription): the comparison alternates between {@code < 0} and {@code <= 0}. */
    static void quicksort(int low, int high, Entry[] arr) {
        int pivotIndex = (low + high) / 2;
        Entry pivot = arr[pivotIndex];
        arr[pivotIndex] = arr[high];
        arr[high] = pivot;
        int counter = low;
        for (int loop = low; loop < high; loop++) {
            if (arr[loop].cost - pivot.cost < (loop & 1)) {
                Entry tmp = arr[loop]; arr[loop] = arr[counter]; arr[counter] = tmp;
                counter++;
            }
        }
        arr[high] = arr[counter];
        arr[counter] = pivot;
        if (low < counter - 1) quicksort(low, counter - 1, arr);
        if (counter + 1 < high) quicksort(counter + 1, high, arr);
    }
}
