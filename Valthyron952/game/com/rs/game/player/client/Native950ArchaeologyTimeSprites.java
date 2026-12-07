package com.rs.game.player.client;

import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import java.util.*;

/**
 * BIG8 Archaeology: [[Time sprite]]s and Sprite Focus (RS3 wiki, fetched 27 Sep 2026).
 *
 * <p>A sprite appears over one of the excavation spots of the hotspot the player is working (per player). Each
 * excavation attempt at the inhabited spot adds 2% focus (3% with an Archaeology cape); an attempt at an
 * uninhabited spot removes 2%; time spent not excavating removes 1% per 4 ticks; material caches change nothing.
 * At 1%+ focus hotspot XP is +10%, at 40%+ it is +20% and precision +10%; reaching 100% makes that attempt hit
 * with x2 precision (x3 at 43, x4 at 82, x5 at 101, +1 with a Brooch of the Gods) and always find a material, then
 * focus drops to 60%. Focus is lost on logout.</p>
 *
 * <p>APPROXIMATIONS: no spot-animation surface is verified for revision 950 in this port (see
 * {@link Native950Rockertunities}), so the sprite is announced in chat with its compass direction and distance, like
 * rockertunities. The wiki says the sprite "periodically" moves while it is being excavated without a rate; here it
 * moves with a 1 in 10 chance per attempt at its spot. Endless Harvest keeps it on the spot being
 * excavated instead. The 950 map places no hotspots, so each hotspot is spawned as
 * a group of spots ({@link Native950Archaeology#populateRegion}) for the sprite to move between.</p>
 */
public final class Native950ArchaeologyTimeSprites {
    private static final String KEY = "native950.archaeology.sprite";
    static final int RANGE = 16, MOVE_CHANCE = 10, TICK_MS = 600;

    static final class State { int hotspot = -1, x, y, plane; int focus, streak; long lastAttempt; }
    private Native950ArchaeologyTimeSprites() { }

    static State state(Player p) {
        Object v = p.getTemporaryAttributtes().get(KEY);
        if (v instanceof State) return (State) v;
        State s = new State(); p.getTemporaryAttributtes().put(KEY, s); return s;
    }
    public static int focus(Player p) { Object v = p.getTemporaryAttributtes().get(KEY); return v instanceof State ? ((State) v).focus : 0; }
    public static void setFocus(Player p, int focus) { State s=state(p);s.focus=Math.max(0,Math.min(100,focus));if(s.focus==0)s.streak=0; }
    public static boolean inhabits(Player p, WorldObject o) { State s = state(p); return s.hotspot == o.getId() && s.x == o.getX() && s.y == o.getY() && s.plane == o.getPlane(); }

    /** Same-id excavation spots near the player (the sprite's possible homes). */
    static List<WorldObject> spots(Player p, int id) {
        List<WorldObject> out = new ArrayList<>();
        Set<Integer> regions = new HashSet<>();
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) regions.add(((p.getX() >> 6) + dx) << 8 | ((p.getY() >> 6) + dy));
        for (int region : regions) {
            Region r = World.getRegion(region, false);
            if (r == null) continue;
            List<WorldObject> all = new ArrayList<>();
            List<WorldObject> base = r.getAllObjects(); if (base != null) all.addAll(base);
            List<WorldObject> spawned = r.getSpawnedObjects(); if (spawned != null) all.addAll(spawned);
            for (WorldObject o : all)
                if (o.getId() == id && o.getPlane() == p.getPlane() && Math.abs(o.getX() - p.getX()) <= RANGE && Math.abs(o.getY() - p.getY()) <= RANGE && !contains(out, o)) out.add(o);
        }
        return out;
    }
    private static boolean contains(List<WorldObject> list, WorldObject o) {
        for (WorldObject w : list) if (w.getX() == o.getX() && w.getY() == o.getY() && w.getPlane() == o.getPlane()) return true;
        return false;
    }
    static void place(Player p, State s, WorldObject o, List<WorldObject> spots, boolean avoidCurrent) {
        List<WorldObject> choice = new ArrayList<>(spots);
        if (avoidCurrent && choice.size() > 1) choice.removeIf(w -> w.getX() == s.x && w.getY() == s.y);
        if (choice.isEmpty()) choice.add(o);
        WorldObject pick = choice.get(Utils.random(choice.size()));
        s.hotspot = pick.getId(); s.x = pick.getX(); s.y = pick.getY(); s.plane = pick.getPlane();
    }
    /** Endless Harvest: the sprite stays on the spot the player is excavating. */
    private static void snap(State s, WorldObject o) {
        s.hotspot = o.getId(); s.x = o.getX(); s.y = o.getY(); s.plane = o.getPlane();
    }
    static String where(Player p, State s) {
        int dx = s.x - p.getX(), dy = s.y - p.getY(), d = Math.max(Math.abs(dx), Math.abs(dy));
        return d <= 1 ? "right here" : Native950ArchaeologyTetracompass.direction(dx, dy) + ", " + d + " paces away";
    }

    /**
     * One excavation attempt at a hotspot. Returns the precision multiplier for this attempt: 1, or the 100% focus
     * multiplier (the caller then also guarantees a material).
     */
    public static int attempt(Player p, WorldObject o) {
        State s = state(p);
        long now = System.currentTimeMillis();
        if (s.lastAttempt > 0) {
            long idle = now - s.lastAttempt - 4L * TICK_MS;
            if (idle > 0) s.focus = Math.max(0, s.focus - (int) (idle / (4L * TICK_MS)));
        }
        s.lastAttempt = now;
        // The streak is session-local, like focus itself. A dip is allowed; reaching zero resets it.
        if(s.focus==0)s.streak=0;
        List<WorldObject> spots = spots(p, o.getId());
        if (spots.isEmpty()) spots.add(o);
        boolean follow = Native950LeagueRelics.endlessHarvest(p);
        if (s.hotspot != o.getId() || !contains(spots, new WorldObject(o.getId(), 10, 0, s.x, s.y, s.plane))) {
            if (follow) snap(s, o);
            else place(p, s, o, spots, false);
            p.sendMessage(follow ? "A time sprite follows your excavation." : "A time sprite appears over an excavation spot " + where(p, s) + ".");
        } else if (follow && !inhabits(p, o)) snap(s, o);
        int multiplier = 1;
        if (inhabits(p, o)) {
            int gain = 2 + (Native950ArchaeologyBoosts.archaeologyCape(p) ? 1 : 0);
            if (Native950LeagueRelics.survivalist(p)) gain *= 2;
            s.focus += gain;
            if (s.focus >= 100) {
                s.focus = 60; multiplier = Native950ArchaeologyBoosts.focusMultiplier(p);
                s.streak=Math.min(5,s.streak+1);
                if(s.streak==5)Native950AchievementEvents.mark(p,2257,0);
                p.sendMessage("<col=00ff00>Your sprite focus allows you to close in on the excavation.</col>");
            }
            if (!follow && spots.size() > 1 && Utils.random(MOVE_CHANCE) == 0) {
                place(p, s, o, spots, true);
                p.sendMessage("The time sprite has moved to another location: " + where(p, s) + ".");
            }
        } else {
            s.focus = Math.max(0, s.focus - 2);
        }
        s.focus = Math.max(0, Math.min(100, s.focus));
        if(s.focus==0)s.streak=0;
        return multiplier;
    }
}
