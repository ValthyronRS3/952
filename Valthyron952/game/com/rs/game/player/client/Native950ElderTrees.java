package com.rs.game.player.client;

import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Elder trees are per-character in the current game: the map only places an unnamed transform
 * parent whose child is chosen by one varbit per tree (varp 3881, bits 0-9). State 0 is the full
 * tree (loc 87508), state 1 the branchless one (loc 87509).
 *
 * The wiki (Elder tree) describes a five-minute active window per player followed by a ten-minute
 * regrow that "is tracked through in-game time", i.e. it only runs while the player is logged in.
 * The timers therefore live in the player's temporary attributes and reset on logout, exactly as
 * the third-pass implementation did; nothing elder-related is persisted.
 */
public final class Native950ElderTrees {
    public static final long ACTIVE_MILLIS = 5 * 60 * 1000L;
    public static final long REGROW_MILLIS = 10 * 60 * 1000L;
    private static final String KEY = "native950.woodcutting.elder";

    private Native950ElderTrees() { }

    private static final class Cycle {
        long activeUntil, regrowUntil;
    }

    @SuppressWarnings("unchecked")
    private static Map<Integer, Cycle> state(Player player) {
        Object existing = player.getTemporaryAttributtes().get(KEY);
        if (existing instanceof Map) return (Map<Integer, Cycle>) existing;
        Map<Integer, Cycle> fresh = new LinkedHashMap<>();
        player.getTemporaryAttributtes().put(KEY, fresh);
        return fresh;
    }

    public static Native950WoodcuttingTables.Elder elder(WorldObject object) {
        return object == null ? null : Native950WoodcuttingTables.elder(object.getId());
    }

    /** 0 = full tree (choppable), 1 = branchless. Expired regrow windows are cleared here. */
    public static int value(Player player, WorldObject object) {
        Native950WoodcuttingTables.Elder elder = elder(object);
        if (elder == null || player == null) return 0;
        Cycle cycle = state(player).get(elder.parentId);
        if (cycle == null) return 0;
        long now = System.currentTimeMillis();
        if (cycle.regrowUntil > now) return 1;
        if (cycle.regrowUntil != 0L) { state(player).remove(elder.parentId); publish(player, elder, 0); }
        return 0;
    }

    public static boolean regrowing(Player player, WorldObject object) { return value(player, object) == 1; }

    /** Opens the five-minute window the first time this character chops this elder tree. */
    public static void begin(Player player, WorldObject object) {
        Native950WoodcuttingTables.Elder elder = elder(object);
        if (elder == null || regrowing(player, object)) return;
        // Only the very first log opens the window; an expired one must deplete, not restart.
        if (state(player).containsKey(elder.parentId)) return;
        Cycle cycle = new Cycle();
        cycle.activeUntil = System.currentTimeMillis() + ACTIVE_MILLIS;
        state(player).put(elder.parentId, cycle);
    }

    /** True once the active window has closed; flips the tree to its branchless child. */
    public static boolean deplete(Player player, WorldObject object) {
        Native950WoodcuttingTables.Elder elder = elder(object);
        if (elder == null) return false;
        Cycle cycle = state(player).get(elder.parentId);
        long now = System.currentTimeMillis();
        if (cycle == null) return false;
        if (cycle.regrowUntil > now) return true;
        if (cycle.activeUntil == 0L || cycle.activeUntil > now) return false;
        cycle.activeUntil = 0L;
        cycle.regrowUntil = now + REGROW_MILLIS;
        publish(player, elder, 1);
        player.sendMessage("This elder tree has been depleted and needs time to regrow.");
        return true;
    }

    /** Re-sends every non-default elder varbit, for a login or a region refresh. */
    public static void refresh(Player player) {
        if (player == null || !player.isNative950()) return;
        for (Native950WoodcuttingTables.Elder elder : Native950WoodcuttingTables.elders()) {
            if (elder.shared()) continue; // SKILLS15 woodcutting: the fort publishes the Grove elder's form at login
            Cycle cycle = state(player).get(elder.parentId);
            publish(player, elder, cycle != null && cycle.regrowUntil > System.currentTimeMillis() ? 1 : 0);
        }
    }

    private static void publish(Player player, Native950WoodcuttingTables.Elder elder, int value) {
        if (player.getVarsManager() == null || !Native950WoodcuttingAssets.pin("varbit", elder.varbit)) return;
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(elder.varbit);
        if (bit == null || !Native950WoodcuttingAssets.pin("varp", bit.baseVar)) return;
        int form = value == 0 ? elder.fullValue : elder.depletedValue; // SKILLS15 woodcutting: Grove elder forms 3/4
        // SKILLS15 woodcutting: the Grove elder's varp 10897 is not in the legacy binding table (sendVarBit's writer drops it, the
        // client would keep the full tree); the fort publishes this varbit through its direct varp route, so the cycle does too.
        if (elder.shared()) { Native950ConstructionFort.varbit(player, elder.varbit, form); return; }
        player.getVarsManager().sendVarBit(elder.varbit, form);
    }

    /** Seconds left before this character may chop the tree again; 0 when it is ready. */
    public static int regrowSeconds(Player player, WorldObject object) {
        Native950WoodcuttingTables.Elder elder = elder(object);
        if (elder == null) return 0;
        Cycle cycle = state(player).get(elder.parentId);
        if (cycle == null) return 0;
        long remaining = cycle.regrowUntil - System.currentTimeMillis();
        return remaining <= 0 ? 0 : (int) ((remaining + 999L) / 1000L);
    }

    /** Test hook: forces the active window to end on the next attempt. */
    public static void expireActiveWindow(Player player, WorldObject object) {
        Native950WoodcuttingTables.Elder elder = elder(object);
        if (elder == null) return;
        Cycle cycle = state(player).get(elder.parentId);
        if (cycle == null) { cycle = new Cycle(); state(player).put(elder.parentId, cycle); }
        cycle.activeUntil = System.currentTimeMillis() - 1L;
    }

    /** Test hook: ends the regrow window immediately. */
    public static void expireRegrowWindow(Player player, WorldObject object) {
        Native950WoodcuttingTables.Elder elder = elder(object);
        if (elder == null) return;
        Cycle cycle = state(player).get(elder.parentId);
        if (cycle != null) cycle.regrowUntil = System.currentTimeMillis() - 1L;
    }
}
