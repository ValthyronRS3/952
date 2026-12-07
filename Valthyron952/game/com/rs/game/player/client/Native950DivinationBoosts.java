package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Divination modifiers from the current RS3 wiki (Divination "Memory Overflow" / "Critical chance and enriched memories",
 * the outfit pages and Template:Skill cape perks; fetched 26 Sep 2026 into temp/divination/wiki):
 *
 * <ul>
 *   <li>Memory Overflow (when a rift is fully charged, to players near it, 10 minutes, re-charging resets the timer):
 *       "+1 base energy from deposited memories", "5% more XP from deposited memories", "10% higher critical chance when
 *       siphoning from nearby springs".</li>
 *   <li>Divination energy / memory / chronicle outfit (full set): "5% chance to temporarily gain +100% enriched memory drop
 *       chance" and "5% chance to get 2 chronicle fragments". Elder divination outfit: the same at 7%, plus "5% chance of
 *       gathering five times the energy while harvesting wisps". "Temporarily" is unquantified, so the +100% is applied
 *       to the harvest that rolls it.</li>
 *   <li>Diviner's outfit: 1% experience per piece, 1% set bonus (6%); the divination outfits inherit it "if owned" -
 *       bank/backpack ownership and recorded base-outfit wear are checked before inheriting the bonus.</li>
 * </ul>
 * Every id is checked against its 950 cache name before it counts.
 */
public final class Native950DivinationBoosts {
    private Native950DivinationBoosts() { }

    public static final long OVERFLOW_MILLIS = 10 * 60 * 1000L;
    public static final int OVERFLOW_RADIUS = 16;
    static java.util.function.LongSupplier clock = com.rs.utils.Utils::currentTimeMillis;
    private static final Object OVERFLOW_DISPLAY = new Object();
    static final String OVERFLOW_KEY = "native950.divination.memoryOverflow";

    /** head, body, legs, hands, feet for energy, chronicle, memory, elder. */
    static final int[][] OUTFIT = {{35963, 35964, 35965, 35966, 35967}, {35968, 35969, 35970, 35971, 35972},
            {35973, 35974, 35975, 35976, 35977}, {35978, 35979, 35980, 35981, 35982}};
    static final String[] OUTFIT_NAME = {"Divination energy", "Divination chronicle", "Divination memory", "Elder divination"};
    static final String[] PART = {"head", "body", "legs", "hands", "feet"};
    static final int[] DIVINER = {29865, 29866, 29867, 29869, 29868};
    static final String[] DIVINER_NAME = {"Diviner's headwear", "Diviner's robe", "Diviner's legwear", "Diviner's handwear", "Diviner's footwear"};

    private static final Map<Integer, String> NAMES = new HashMap<>();
    static {
        for (int v = 0; v < 4; v++) for (int p = 0; p < 5; p++) NAMES.put(OUTFIT[v][p], OUTFIT_NAME[v] + " " + PART[p]);
        for (int i = 0; i < 5; i++) NAMES.put(DIVINER[i], DIVINER_NAME[i]);
        NAMES.put(32279, "Modified diviner's headwear");
    }
    private static final Map<Integer, Boolean> CHECKED = new HashMap<>();

    static synchronized boolean named(int id) {
        Boolean known = CHECKED.get(id);
        if (known != null) return known;
        boolean ok = false;
        try {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            ok = d != null && NAMES.get(id) != null && NAMES.get(id).equals(d.getName());
        } catch (RuntimeException unavailable) { ok = false; }
        CHECKED.put(id, ok);
        return ok;
    }

    static java.util.List<Integer> drifted() {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        for (int id : new java.util.TreeSet<>(NAMES.keySet())) if (!named(id)) out.add(id);
        return out;
    }

    static boolean wearing(Player p, int id) {
        if (p == null || p.getEquipment() == null || !named(id)) return false;
        for (Item item : p.getEquipment().getItems().getItems()) if (item != null && item.getId() == id) return true;
        return false;
    }

    /** 0 none, 1 a full energy/chronicle/memory set (each one outfit), 2 the full elder divination outfit. */
    static int outfitSet(Player p) {
        for (int v = 3; v >= 0; v--) {
            boolean all = true;
            for (int part = 0; part < 5 && all; part++) all = wearing(p, OUTFIT[v][part]) || (v < 3 && wearing(p, OUTFIT[3][part]));
            if (all) return v == 3 ? 2 : 1;
        }
        return 0;
    }

    /** Percent chance of the outfit's +100% critical proc / double chronicle (5, elder 7). */
    public static int outfitProcPercent(Player p) { int set = outfitSet(p); return set == 2 ? 7 : set == 1 ? 5 : 0; }

    /** Elder divination outfit: 5% chance of five times the harvested energy. */
    public static boolean fiveTimesEnergy(Player p, int percentRoll) { return outfitSet(p) == 2 && percentRoll < 5; }

    /** Base outfit pieces worn, or owned pieces inherited by a complete divination set. */
    public static int experiencePercent(Player p) {
        Native950SkillingOutfitHistory.recordWorn(p);
        boolean inherit = outfitSet(p) > 0;
        int pieces = 0;
        for (int slot = 0; slot < 5; slot++) {
            boolean on = wearing(p, DIVINER[slot]) || (slot == 0 && wearing(p, 32279));
            if (on || (inherit && Native950SkillingOutfitHistory.wasOwned(p, DIVINER[slot]))) pieces++;
        }
        return pieces + (pieces == 5 ? 1 : 0);
    }

    public static double experience(Player p, double base) {
        Native950DivinationMemorial.gatherStrands(p); // SKILLS11P2: memory strands come with Divination experience (Memory strand#Gathering)
        Native950DivinationSkills15.gatherFragments(p); // SKILLS15 divination: Divination fragments every 5 minutes from level 70
        return base * (1.0 + experiencePercent(p) / 100.0);
    }

    // ------------------------------------------------------------------ Memory Overflow buff

    public static void grantOverflow(Player p) {
        if (p == null) return;
        p.getTemporaryAttributtes().put(OVERFLOW_KEY, clock.getAsLong() + OVERFLOW_MILLIS);
        refreshOverflow(p);
    }

    public static boolean overflow(Player p) {
        Object until = p == null ? null : p.getTemporaryAttributtes().get(OVERFLOW_KEY);
        if (!(until instanceof Long)) return false;
        if ((Long) until > clock.getAsLong()) return true;
        p.getTemporaryAttributtes().remove(OVERFLOW_KEY);
        return false;
    }
    /** Paired native buff32590; its client script owns the countdown, while the existing wall clock owns effects. */
    static void refreshOverflow(Player p) {
        if (p == null || !p.isNative950()) return;
        if (!overflow(p)) {
            p.getTemporaryAttributtes().remove(OVERFLOW_DISPLAY);
            Native950BuffBar.clear(p, Native950BuffBar.MEMORY_OVERFLOW);
            return;
        }
        long until = (Long) p.getTemporaryAttributtes().get(OVERFLOW_KEY);
        Object shown = p.getTemporaryAttributtes().get(OVERFLOW_DISPLAY);
        if (Long.valueOf(until).equals(shown) && Native950BuffBar.shown(p, Native950BuffBar.MEMORY_OVERFLOW) >= 0) return;
        int ticks = (int) Math.max(1, Math.min(1000, (until - clock.getAsLong() + 599) / 600));
        Native950BuffBar.until(p, Native950BuffBar.MEMORY_OVERFLOW, Native950Abilities.clock(p) + ticks);
        p.getTemporaryAttributtes().put(OVERFLOW_DISPLAY, until);
    }
}
