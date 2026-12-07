package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * SKILLS15 woodcutting: bloodwood trees (RS3 wiki "Bloodwood tree" and "Bloodwood logs", fetched 4 Oct 2026).
 * <ul>
 *   <li>Nine per-player multilocs in the 950.1 map (varbit 0/1 = tree, 2 = felled): "Bloodwood trees, similar to Farming
 *       trees, are instanced for the player to chop"; "Upon being cut down, there is a six hour waiting period before the
 *       tree regrows" (wall clock, saved in tag 347 - APPROX whether offline time counts: the wiki compares them to Farming).</li>
 *   <li>"each log gained having a 25% chance to fell the tree" (TreeData fell 64/256).</li>
 *   <li>Requirements per tree, each one predicate: three Wilderness trees none; Ritual of the Mahjarrat, Nomad's Requiem,
 *       The Branches of Darkmeyer, Plague's End + 95 Dungeoneering, Heralds of Crimson (partial), 225,000 Farming
 *       reputation (no native reputation: ungated, LIMIT). Non-native quests are ungated (brief).</li>
 *   <li>"if the player walks too far from the tree, generally just a few steps away, the logs will disintegrate": "The wood of
 *       the bloodwood tree crumbles to sawdust without the magic of the tree to sustain it." APPROX distance 10 tiles.</li>
 * </ul>
 */
public final class Native950WoodcuttingSkills15Bloodwood {
    private Native950WoodcuttingSkills15Bloodwood() { }

    public static final int LOGS = 24121, TAG = 347, CRUMBLE_DISTANCE = 10;
    public static final long REGROW_MILLIS = 6L * 60 * 60 * 1000;
    static LongSupplier wallClock = System::currentTimeMillis;

    /** parent loc, varbit, x, y, plane (the 950.1 placement), requirement (wiki "Locations"). */
    static final Object[][] TREES = {
        {70001, 1701, 3052, 3912, 0, null},
        {70002, 1702, 3321, 3898, 0, null},
        {70003, 1703, 3226, 3612, 0, null},
        {70004, 1704, 2882, 3846, 0, "Ritual of the Mahjarrat"},
        {70005, 1705, 1900, 3172, 0, "Nomad's Requiem"},
        {70006, 1706, 3623, 3357, 0, "The Branches of Darkmeyer"},
        {94314, 25865, 1316, 4652, 0, "Plague's End|dg95"},
        {114334, 45318, 2663, 3362, 0, "farming-reputation-225000"},
        {141107, 62012, 3963, 1393, 0, "Heralds of Crimson|partial"},
    };

    static Object[] tree(int parent) { for (Object[] t : TREES) if ((Integer) t[0] == parent) return t; return null; }

    public static boolean isParent(int id) { return tree(id) != null; }

    /** One predicate per tree requirement. */
    public static boolean gateOpen(Player p, int parent) {
        Object[] t = tree(parent);
        if (t == null) return false;
        String req = (String) t[5];
        if (req == null || req.startsWith("farming-reputation")) return true; // reputation: not native -> ungated (LIMIT)
        boolean partial = req.endsWith("|partial");
        String quest = req.split("\\|")[0];
        if (req.endsWith("|dg95") && p.getSkills().getLevelForXp(Skills.DUNGEONEERING) < 95) return false;
        return Native950WoodcuttingSkills15.questGate(p, quest, partial);
    }

    // ------------------------------------------------------------------ saved felled timers

    static Map<Integer, Long> felled(Player p) {
        Map<Integer, Long> out = new LinkedHashMap<>();
        byte[] b = Native950FeatureState.stored(p).get(TAG);
        if (b == null || b.length < 2 || b[0] != 1) return out;
        ByteBuffer in = ByteBuffer.wrap(b); in.get(); int n = in.get() & 255;
        if (b.length != 2 + n * 12) return out;
        for (int i = 0; i < n; i++) { int id = in.getInt(); long until = in.getLong(); if (isParent(id)) out.put(id, until); }
        return out;
    }

    static void save(Player p, Map<Integer, Long> map) {
        if (map.isEmpty()) { Native950FeatureState.put(p, TAG, null); return; }
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(); DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(1); out.writeByte(map.size());
            for (Map.Entry<Integer, Long> e : map.entrySet()) { out.writeInt(e.getKey()); out.writeLong(e.getValue()); }
            Native950FeatureState.put(p, TAG, bytes.toByteArray());
        } catch (IOException impossible) { throw new IllegalStateException(impossible); }
    }

    public static boolean isFelled(Player p, int parent) {
        Long until = felled(p).get(parent);
        return until != null && until > wallClock.getAsLong();
    }

    /** Felling: the player's own tree becomes its felled form for six hours. */
    public static boolean fell(Player p, WorldObject parent) {
        if (p == null || parent == null || !isParent(parent.getId())) return false;
        Map<Integer, Long> map = felled(p);
        map.put(parent.getId(), wallClock.getAsLong() + REGROW_MILLIS);
        save(p, map);
        publish(p, parent.getId());
        return true;
    }

    static void publish(Player p, int parent) {
        Object[] t = tree(parent);
        int varbit = (Integer) t[1];
        if (p.getVarsManager() == null || !Native950WoodcuttingAssets.pin("varbit", varbit)) return;
        p.getVarsManager().sendVarBit(varbit, isFelled(p, parent) ? 2 : gateOpen(p, parent) ? 1 : 0);
    }

    /** Login: every tree's current form for this player. */
    static void publishAll(Player p) {
        if (p == null || !p.isNative950()) return;
        for (Object[] t : TREES) publish(p, (Integer) t[0]);
    }

    /** Every tick: regrowth and the crumbling logs. */
    static void tick(Player p) {
        if (p == null || !p.isNative950()) return;
        Map<Integer, Long> map = felled(p);
        if (!map.isEmpty()) {
            long now = wallClock.getAsLong(); boolean changed = false;
            for (Integer id : new java.util.ArrayList<>(map.keySet())) if (map.get(id) <= now) { map.remove(id); changed = true; publish(p, id); }
            if (changed) save(p, map);
        }
        if (p.getInventory().containsItem(LOGS, 1) && !nearTree(p)) {
            int n = p.getInventory().items.getNumberOf(LOGS);
            if (n > 0 && Native950Skilling.consumeItem(p, LOGS, n))
                p.sendMessage("The wood of the bloodwood tree crumbles to sawdust without the magic of the tree to sustain it.");
        }
    }

    static boolean nearTree(Player p) {
        for (Object[] t : TREES) {
            WorldTile at = new WorldTile((Integer) t[2], (Integer) t[3], (Integer) t[4]);
            if (at.getPlane() == p.getPlane() && Math.abs(at.getX() - p.getX()) <= CRUMBLE_DISTANCE + 1 && Math.abs(at.getY() - p.getY()) <= CRUMBLE_DISTANCE + 1) return true;
        }
        return false;
    }
}
