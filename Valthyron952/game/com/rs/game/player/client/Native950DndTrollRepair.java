package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * BIG8P2 "dnd": Troll Invasion's repair mode ("Start-repairing"); see {@link Native950DndTrollInvasion} for the wiki
 * sources and the approximations. One run per player; the gatehouse parts are world objects the run swaps between their
 * intact and broken forms (the arena is shared, as in combat mode).
 */
final class Native950DndTrollRepair implements Native950BossModule {
    static final String KEY = "dnd:troll-repair";
    static final int HAMMER = 20931, TINDERBOX = 20932, OIL = 20933, EMPTY_OIL = 20934, BROKEN_BARRICADE = 9257;
    static final int OIL_DRUM = 9573, OIL_WELL = 9575, BALLISTA = 10241;
    static final WorldTile BALLISTA_TILE = new WorldTile(1771, 4124, 0), WELL_TILE = new WorldTile(1782, 4114, 0);
    static final int RUN_TICKS = 1000, TROLL_GOAL = 1500, BREAK_TICKS = 20, DRAIN_TICKS = 10, SPECIAL_TICKS = 150, SPECIAL_LENGTH = 50, BUCKETS = 5;
    /** {intact id, x, y, broken id}: the arena's wall pieces. */
    static final int[][] WALLS = {{9747, 1770, 4113, 9576}, {9747, 1770, 4125, 9576}, {9768, 1771, 4116, 9578}, {9768, 1771, 4121, 9578},
            {9770, 1770, 4112, 9580}, {9770, 1770, 4124, 9580}, {9981, 1773, 4112, 9583}, {9981, 1773, 4123, 9583}, {9982, 1770, 4114, 9583},
            {9983, 1773, 4114, 9592}, {9983, 1773, 4125, 9592}, {9984, 1773, 4113, 9592}, {9984, 1773, 4124, 9592}, {9985, 1770, 4111, 9576}};
    /** {intact id, x, y}: the arena's barricades (broken form 9257). */
    static final int[][] BARRICADES = {{9074, 1768, 4108}, {9074, 1768, 4110}, {9074, 1768, 4114}, {9074, 1768, 4122}, {9075, 1768, 4112},
            {9075, 1768, 4124}, {9075, 1768, 4127}, {9244, 1770, 4120}, {9245, 1769, 4117}};
    /** Wiki "Module:Skilling success chart/trollinvasion": {low below 30, high below 30, low 30+, high 30+} per regime. */
    static final int[][] CHART = {{103, 746, 84, 359}, {96, 688, 8, 416}, {95, 483, -17, 390}};
    /** Retail status HUD (interface 500, script 4697) and its client vars. */
    static final int HUD = 500, HUD_PARENT = 1477, HUD_SLOT = 639, HUD_WRAPPER = 637;
    static final int VARC_BALLISTA = 1540, VARC_OIL = 1541, VARC_BARRICADES = 1542, VARC_WALLS = 1543, VARC_TROLLS = 1544, VARC_HEALTH = 1545, VARC_MINUTES = 1546, VARC_ATTACK = 1547;
    static final String[] ATTACKS = {null, "Clobbering Time!", "Slow-mo", "No Well", "Oil Spill", "Fire in the Hole!", "Armoured Trolls"};

    /** One part of the gatehouse. */
    static final class Part {
        final boolean wall; final int intact, broken, x, y; int type = 10, rot; boolean isBroken;
        Part(boolean wall, int intact, int broken, int x, int y) { this.wall = wall; this.intact = intact; this.broken = broken; this.x = x; this.y = y; }
        WorldTile tile() { return new WorldTile(x, y, 0); }
    }

    static final class Run {
        long started, endsAt; int kills; double health = 100; int ballista = 0, oil = 0; int attack; long attackUntil, nextBreak, nextDrain, nextSpecial;
        final List<Part> parts = new ArrayList<>();
        int broken(boolean wall) { int n = 0; for (Part p : parts) if (p.wall == wall && p.isBroken) n++; return n; }
    }

    final Map<String, Run> runs = new HashMap<>();
    long tick;
    Native950BossRandom random;
    private Native950BossRandom random() { return random != null ? random : Native950BossRandom.live(); }
    static Native950DndTrollRepair live() { return Native950BSysDistractions.activity(Native950DndTrollRepair.class); }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireItem(HAMMER, "Hammer"); Native950Dnd.requireItem(TINDERBOX, "Tinderbox"); Native950Dnd.requireItem(OIL, "Bucket of oil"); Native950Dnd.requireItem(EMPTY_OIL, "Empty oil bucket");
        Native950Dnd.requireObject(BROKEN_BARRICADE, "Broken barricade"); Native950Dnd.requireObject(OIL_DRUM, "Oil Drum"); Native950Dnd.requireObject(OIL_WELL, "Oil well"); Native950Dnd.requireObject(BALLISTA, "Ballista");
        for (int[] w : WALLS) { Native950Dnd.requireObject(w[0], "Wall"); Native950Dnd.requireObject(w[3], "Broken wall"); }
        for (int[] b : BARRICADES) Native950Dnd.requireObject(b[0], "Barricade");
    }

    public int[] objectIds() {
        List<Integer> ids = new ArrayList<>(); ids.add(BROKEN_BARRICADE); ids.add(OIL_DRUM); ids.add(OIL_WELL); ids.add(BALLISTA);
        for (int[] w : WALLS) if (!ids.contains(w[3])) ids.add(w[3]);
        int[] out = new int[ids.size()]; for (int i = 0; i < out.length; i++) out[i] = ids.get(i); return out;
    }
    public int[] itemIds() { return new int[]{HAMMER, TINDERBOX, OIL, EMPTY_OIL}; }

    /** Wiki success chance for a repair or kill roll at {@code level}, {@code ticksIn} ticks into the run. */
    static double chance(int level, long ticksIn) {
        int[] r = CHART[ticksIn >= 900 ? 2 : ticksIn >= 400 ? 1 : 0];
        int low = level < 30 ? r[0] : r[2], high = level < 30 ? r[1] : r[3];
        int l = Math.max(1, Math.min(99, level));
        double v = (Math.floor(low * (99.0 - l) / 98.0) + Math.floor(high * (l - 1.0) / 98.0)) * 10000.0 / 2550001.0;
        return Math.max(0, Math.min(1, v));
    }

    // ------------------------------------------------------------------ run lifecycle

    boolean start(Player p) {
        Native950DndTrollInvasion ti = Native950DndTrollInvasion.live();
        if (runs.containsKey(p.getUsername()) || ti != null && ti.runs.containsKey(p.getUsername())) return false;
        Run r = new Run();
        r.started = tick; r.endsAt = tick + RUN_TICKS; r.nextBreak = tick + BREAK_TICKS; r.nextDrain = tick + DRAIN_TICKS; r.nextSpecial = tick + SPECIAL_TICKS;
        World.getRegion(Native950DndTrollInvasion.START.getRegionId(), true);
        for (int[] w : WALLS) r.parts.add(part(true, w[0], w[3], w[1], w[2]));
        for (int[] b : BARRICADES) r.parts.add(part(false, b[0], BROKEN_BARRICADE, b[1], b[2]));
        runs.put(p.getUsername(), r);
        Native950Dnd.use(p, Native950DndTrollInvasion.DND, Native950Dnd.Period.MONTHLY);
        Native950Dnd.put(p, "troll.playMonth", Native950Dnd.periodIndex(Native950Dnd.Period.MONTHLY, Native950Dnd.now()));
        p.getActionManager().forceStop(); p.resetWalkSteps();
        p.setNextWorldTile(new WorldTile(Native950DndTrollInvasion.START));
        Native950Dnd.give(p, HAMMER, 1); Native950Dnd.give(p, TINDERBOX, 1);
        for (int i = 0; i < BUCKETS; i++) Native950Dnd.give(p, EMPTY_OIL, 1);
        openHud(p); hud(p, r);
        p.sendMessage("Keep the gatehouse repaired for ten minutes! A hammer, a tinderbox and oil buckets are provided.");
        return true;
    }

    static Part part(boolean wall, int intact, int broken, int x, int y) {
        Part pt = new Part(wall, intact, broken, x, y);
        WorldObject o = World.getObjectWithType(pt.tile(), 10);
        if (o != null) { pt.type = o.getType(); pt.rot = o.getRotation(); }
        return pt;
    }

    public void worldTick() {
        tick++;
        if (runs.isEmpty()) return;
        for (Map.Entry<String, Run> e : new ArrayList<>(runs.entrySet())) {
            Player p = Native950DndEvilTree.online(e.getKey());
            Run r = e.getValue();
            if (p == null) { end(null, e.getKey(), r, false); continue; }
            step(p, r);
        }
    }

    void step(Player p, Run r) {
        if (r.attack != 0 && tick >= r.attackUntil) r.attack = 0;
        if (tick >= r.nextSpecial) { special(p, r, random().between(1, 6)); r.nextSpecial = tick + SPECIAL_TICKS; }
        if (tick >= r.nextBreak) { breakSomething(p, r); r.nextBreak = tick + BREAK_TICKS; hud(p, r); }
        if (tick >= r.nextDrain) {
            int damaged = r.broken(true) + r.broken(false) + (r.ballista < 5 ? 1 : 0) + (r.oil < 5 ? 1 : 0);
            r.health = Math.max(0, r.health - damaged * (r.attack == 5 ? 2 : 1));
            r.nextDrain = tick + DRAIN_TICKS;
        }
        if (tick % 5 == 0) hud(p, r);
        if (r.health <= 0) { p.sendMessage("The gatehouse has fallen! The trolls pour into Burthorpe."); finish(p, r); return; }
        if (tick >= r.endsAt || r.kills >= TROLL_GOAL) { p.sendMessage("The trolls give up and depart. You have kept the gatehouse standing!"); finish(p, r); }
    }

    void breakSomething(Player p, Run r) {
        int pick = random().between(0, r.parts.size() + 1);
        if (pick == r.parts.size()) { if (r.ballista > 0) r.ballista = Math.max(0, r.ballista - 2); return; }
        if (pick == r.parts.size() + 1) { r.oil = Math.max(0, r.oil - 3); return; }
        Part pt = r.parts.get(pick);
        if (pt.isBroken) return;
        pt.isBroken = true;
        World.spawnObject(new WorldObject(pt.broken, pt.type, pt.rot, pt.x, pt.y, 0));
    }

    void special(Player p, Run r, int kind) {
        r.attack = kind; r.attackUntil = tick + SPECIAL_LENGTH;
        p.sendMessage("<col=ff0000>The trolls use " + ATTACKS[kind] + "</col>");
        if (kind == 1) for (int i = 0; i < 3; i++) breakSomething(p, r);
        if (kind == 2 || kind == 4) p.setRunEnergy(0);
    }

    void finish(Player p, Run r) {
        int frac = (int) Math.min(1000, r.kills * 1000L / TROLL_GOAL);
        long month = Native950Dnd.periodIndex(Native950Dnd.Period.MONTHLY, Native950Dnd.now());
        if (Native950Dnd.get(p, "troll.bestMonth", Long.MIN_VALUE) != month) { Native950Dnd.put(p, "troll.bestMonth", month); Native950Dnd.put(p, "troll.best", 0); }
        if (frac > Native950Dnd.get(p, "troll.best")) Native950Dnd.put(p, "troll.best", frac);
        end(p, p.getUsername(), r, true);
    }

    void end(Player p, String name, Run r, boolean leave) {
        runs.remove(name);
        for (Part pt : r.parts) if (pt.isBroken) { pt.isBroken = false; World.spawnObject(new WorldObject(pt.intact, pt.type, pt.rot, pt.x, pt.y, 0)); }
        if (p == null) return;
        for (int id : itemIds()) { int n = Native950Dnd.carried(p, id); if (n > 0) p.getInventory().deleteItem(id, n); }
        closeHud(p);
        if (leave) { p.getActionManager().forceStop(); p.setNextWorldTile(new WorldTile(Native950DndTrollInvasion.OUTSIDE)); }
    }

    // ------------------------------------------------------------------ the HUD

    static void openHud(Player p) {
        io.netty.channel.Channel c = p.getRealChannel();
        if (c == null) return;
        c.write(Native950Packets.openSub(HUD_PARENT, HUD_SLOT, HUD, true));
        c.write(Native950Packets.hideInterface(HUD_PARENT, HUD_WRAPPER, false));
        p.getInterfaceManager().registerNativeOpen(HUD, HUD_PARENT, HUD_SLOT);
    }

    static void closeHud(Player p) {
        io.netty.channel.Channel c = p.getRealChannel();
        if (c == null) return;
        if (p.getInterfaceManager().getInterfaceParentId(HUD) == ((HUD_PARENT << 16) | HUD_SLOT)) {
            c.write(Native950Packets.closeSub(HUD_PARENT, HUD_SLOT));
            c.write(Native950Packets.hideInterface(HUD_PARENT, HUD_WRAPPER, true));
            p.getInterfaceManager().unregisterNativeOpen(HUD);
        }
    }

    /** Script 4697's inputs: ballista 0-5, oil 0-10, broken barricades/walls, trolls / 10, gate health x 2, minutes left, attack. */
    void hud(Player p, Run r) {
        io.netty.channel.Channel c = p.getRealChannel();
        if (c == null) return;
        int[][] vars = {{VARC_BALLISTA, r.ballista}, {VARC_OIL, r.oil}, {VARC_BARRICADES, r.broken(false)}, {VARC_WALLS, r.broken(true)},
                {VARC_TROLLS, r.kills / 10}, {VARC_HEALTH, (int) Math.round(r.health * 2)}, {VARC_MINUTES, (int) Math.max(0, (r.endsAt - tick + 99) / 100)}, {VARC_ATTACK, r.attack}};
        for (int[] v : vars) c.write(Native950Packets.varc(v[0], v[1]));
    }

    // ------------------------------------------------------------------ actions

    Run run(Player p) { return runs.get(p.getUsername()); }

    /** A repair roll; on success heals the gate and rolls Defence for 10 trolls (20 are never granted: morale boosts are not bound). */
    boolean repair(Player p, Run r, int skill, double heal, double xp, String what) {
        p.setNextAnimation(new Animation(898));
        long in = tick - r.started;
        if (!random().chance(chance(p.getSkills().getLevelForXp(skill), in))) { p.sendMessage("You fail to " + what + "."); return false; }
        r.health = Math.min(100, r.health + heal);
        Native950Dnd.xp(p, skill, xp);
        if (r.attack != 6 && random().chance(chance(p.getSkills().getLevelForXp(Skills.DEFENCE), in))) r.kills += 10;
        hud(p, r);
        return true;
    }

    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || option != 1 || run(p) == null) return false;
        int id = o.getId();
        if (id == OIL_WELL || id == OIL_DRUM) return Native950DndTrollInvasion.inArena(o);
        return (id == BROKEN_BARRICADE || isBrokenWall(id)) && partAt(run(p), o) != null;
    }

    static boolean isBrokenWall(int id) { for (int[] w : WALLS) if (w[3] == id) return true; return false; }
    static Part partAt(Run r, WorldObject o) { if (r == null) return null; for (Part pt : r.parts) if (pt.x == o.getX() && pt.y == o.getY()) return pt; return null; }

    public void useObject(Player p, WorldObject o, int option) {
        Run r = run(p);
        if (r == null) return;
        int id = o.getId();
        if (id == OIL_WELL) {
            if (r.attack == 3) { p.sendMessage("The oil well has stopped producing oil."); return; }
            int n = Native950Dnd.carried(p, EMPTY_OIL);
            if (n == 0) { p.sendMessage("You have no empty oil buckets."); return; }
            p.getInventory().deleteItem(EMPTY_OIL, n); Native950Dnd.give(p, OIL, n);
            p.setNextAnimation(new Animation(832)); p.sendMessage("You fill your buckets with oil.");
            return;
        }
        if (id == OIL_DRUM) {
            if (Native950Dnd.carried(p, OIL) == 0) { p.sendMessage("You need a bucket of oil."); return; }
            Native950Dnd.take(p, OIL, 1); Native950Dnd.give(p, EMPTY_OIL, 1);
            if (!random().chance(chance(p.getSkills().getLevelForXp(Skills.STRENGTH), tick - r.started))) { p.sendMessage("You stumble and spill the oil."); return; }
            r.oil = Math.min(10, r.oil + 2); p.setNextAnimation(new Animation(832)); p.sendMessage("You pour the oil into the drum."); hud(p, r);
            return;
        }
        Part pt = partAt(r, o);
        if (pt == null || !pt.isBroken) return;
        if (Native950Dnd.carried(p, HAMMER) == 0) { p.sendMessage("You need a hammer."); return; }
        if (repair(p, r, pt.wall ? Skills.CONSTRUCTION : Skills.CRAFTING, 6, 10, pt.wall ? "repair the wall" : "repair the barricade")) {
            pt.isBroken = false;
            World.spawnObject(new WorldObject(pt.intact, pt.type, pt.rot, pt.x, pt.y, 0));
            p.sendMessage(pt.wall ? "You repair the wall." : "You repair the barricade.");
            hud(p, r);
        }
    }

    public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        return o != null && o.getId() == BALLISTA && (itemId == HAMMER || itemId == TINDERBOX) && run(p) != null && o.matches(BALLISTA_TILE);
    }

    public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        Run r = run(p);
        if (r == null) return;
        if (itemId == HAMMER) {
            if (r.ballista >= 2) { p.sendMessage("The ballista doesn't need repairing."); return; }
            if (repair(p, r, Skills.CONSTRUCTION, 5, 10, "repair the ballista")) { r.ballista = 2; p.sendMessage("You repair the ballista."); hud(p, r); }
            return;
        }
        if (r.ballista < 2) { p.sendMessage("The ballista must be repaired first."); return; }
        if (r.ballista >= 5) { p.sendMessage("The ballista's ammunition is already alight."); return; }
        if (repair(p, r, Skills.FIREMAKING, 5, 10, "light the ammunition")) { r.ballista = 5; p.sendMessage("You light the ballista's ammunition."); hud(p, r); }
    }

    public void onLogout(Player p) { Run r = run(p); if (r != null) end(p, p.getUsername(), r, false); }
    public void onPlayerDeath(Player p) { Run r = run(p); if (r != null) { end(p, p.getUsername(), r, false); p.sendMessage("Captain Jute's men drag you to safety."); } }
    public void worldCleared() { runs.clear(); }

    public String describe(Player p) { Run r = p == null ? null : run(p); return r == null ? "" : "Troll repair: gate " + (int) r.health + "%, trolls " + r.kills + ", ballista " + r.ballista + ", oil " + r.oil; }
}
