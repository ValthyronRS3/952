package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS15 mining: Lava Flow Mine boiler breakages (wiki Boiler (Lava Flow Mine) and Lava Flow Mine "Boiler breakages"):
 * "Repairing them takes a random Smithing level (70 to 90, boosts may be used) and a hammer (tool belt works) ... they
 * will gain Smithing experience based on the required level ... The players can only repair one boiler per hour" and the
 * experience is "150 x L - 7500". The seven boilers are the placed 57186 objects; a broken one is the cache's 57187
 * ("Repair", "Inspect"). APPROX (wiki silent): the break rate (mean 4,200 ticks = the page's uncited "about every 1 hour
 * and 10 minutes"), the chat texts, the 3-tick repair time; no repair animation is published (LIMIT).
 */
public final class Native950MiningLavaFlowBoilers {
    private Native950MiningLavaFlowBoilers() { }

    static final int MEAN_TICKS = 4200, MIN_LEVEL = 70, LEVEL_SPREAD = 21;
    /** "one boiler per hour" is wall-clock (survives logout and restarts): epoch milliseconds in tag 320. */
    static final long HOUR_MS = 3_600_000L;
    static IntUnaryOperator random = bound -> java.util.concurrent.ThreadLocalRandom.current().nextInt(bound);
    /** Broken boiler (its 57187 object) -> required Smithing level. */
    static final Map<WorldObject, Integer> BROKEN = new HashMap<WorldObject, Integer>();

    static List<WorldObject> intact() {
        List<WorldObject> out = new ArrayList<WorldObject>();
        for (int x = 2176; x <= 2216; x += 64) for (int y = 5632; y <= 5696; y += 64) {
            List<WorldObject> all;
            try { all = World.getRegion(((x >> 6) << 8) | (y >> 6), true).getAllObjects(); } catch (RuntimeException e) { continue; }
            if (all != null) for (WorldObject o : all)
                if (o != null && o.getId() == Native950MiningLavaFlow.BOILER && Native950MiningLavaFlow.inMine(o) && Native950Mining.current(o)) out.add(o);
        }
        return out;
    }

    public static int experience(int level) { return 150 * level - 7500; }

    static void worldTick(long now) {
        boolean anyone = false;
        for (Player p : World.getPlayers()) if (p != null && !p.hasFinished() && p.isNative950() && Native950MiningLavaFlow.inMine(p)) { anyone = true; break; }
        if (!anyone || random.applyAsInt(MEAN_TICKS) != 0) return;
        breakOne();
    }

    /** Breaks one intact boiler (returns the broken object, or null). */
    static WorldObject breakOne() {
        List<WorldObject> boilers = intact();
        if (boilers.isEmpty()) return null;
        WorldObject old = boilers.get(random.applyAsInt(boilers.size()));
        WorldObject broken = new WorldObject(Native950MiningLavaFlow.BOILER_BROKEN, old.getType(), old.getRotation(), old.getX(), old.getY(), old.getPlane());
        World.spawnObject(broken);
        BROKEN.put(broken, MIN_LEVEL + random.applyAsInt(LEVEL_SPREAD));
        for (Player p : World.getPlayers())
            if (p != null && !p.hasFinished() && p.isNative950() && Native950MiningLavaFlow.inMine(p))
                p.sendMessage("<col=ff0000>One of the boilers has broken down!</col>"); // APPROX text (wiki: "a red message")
        return broken;
    }

    static Integer level(WorldObject o) {
        for (Map.Entry<WorldObject, Integer> e : BROKEN.entrySet())
            if (e.getKey().getX() == o.getX() && e.getKey().getY() == o.getY() && e.getKey().getPlane() == o.getPlane()) return e.getValue();
        return null;
    }

    static void inspect(Player p, WorldObject o) {
        Integer level = level(o);
        if (level != null) p.sendMessage("This boiler needs a Smithing level of " + level + " to repair."); // APPROX text
    }

    static boolean hasHammer(Player p) { return p.getInventory().containsItem(Native950MiningLavaFlow.HAMMER, 1) || Native950Toolbelt.has(p, Native950MiningLavaFlow.HAMMER); }

    /** Repair: level (boostable), hammer, one repair per hour; 150L - 7500 Smithing XP and the boiler is whole again. */
    static boolean repair(Player p, WorldObject o) {
        Integer level = level(o);
        if (level == null || !Native950Mining.current(o)) return false;
        if (p.getSkills().getLevel(Skills.SMITHING) < level) { p.sendMessage("You need a Smithing level of " + level + " to repair this boiler."); return false; }
        if (!hasHammer(p)) { p.sendMessage("You need a hammer to repair this boiler."); return false; }
        long now = Native950BossClock.utcMillis(), last = Native950MiningLavaFlow.lastRepair(p);
        if (last > 0 && now - last < HOUR_MS && now >= last) { p.sendMessage("You can only repair one boiler per hour."); return false; }
        for (WorldObject key : new ArrayList<WorldObject>(BROKEN.keySet()))
            if (key.getX() == o.getX() && key.getY() == o.getY() && key.getPlane() == o.getPlane()) BROKEN.remove(key);
        World.spawnObject(new WorldObject(Native950MiningLavaFlow.BOILER, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()));
        Native950MiningLavaFlow.storeRepair(p, now);
        p.getSkills().addXp(Skills.SMITHING, experience(level));
        p.sendMessage("You repair the boiler."); // APPROX text
        return true;
    }

    static void worldCleared() { BROKEN.clear(); }

    static WorldTile tile(WorldObject o) { return new WorldTile(o.getX(), o.getY(), o.getPlane()); }
}
