package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.client.Native950HunterCreatures.Reward;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS11 hunter: kebbit Tracking (RS3 wiki "Tracking", "Hunter#Tracking" and each kebbit's page).
 *
 * <p>Wiki: "Tracking requires level 1 Hunter and a noose wand [on the tool belt]. Some kebbits ... live in burrows. To hunt
 * them, search their burrows to find some tracks, which will lead away from the burrows. Search the nearby bushes, snow
 * drifts, logs, tunnels, etc., until more tracks appear. After 4-5 successful searches a message will indicate that the
 * creature is inside an object. Right-click 'Attack' while wielding a noosing wand to receive loot and experience. Each
 * player follows a unique track and does not compete with other players."
 *
 * <p>Creatures (wiki Tracking table): polar kebbit 1 / 17.5 XP (Rellekka), common kebbit 3 / 41 (Piscatoris), feldip weasel
 * 7 / 54.5 (Feldip), desert devil 13 / 93 (Uzer), razor-backed kebbit 49 / 470 (Piscatoris). Every catch pays bones, raw
 * beast meat and the kebbit's fur (long kebbit spike for the razor-backed kebbit). Jadinko tracking (Herblore Habitat)
 * belongs to the D&D jadinko code and the penguin row to the Penguin Hunter area; neither is built here.
 *
 * <p>The scene is the real one: {@code resources/native950/hunter-tracking-950.tsv} lists the placed burrows, hiding places
 * and the varbit-driven track multilocs between them, all decoded from the 950 map. A player's trail is a private path of
 * those segments; revealing a segment sets its varbit for that player only (so the tracks are drawn by the client just as
 * in retail), and every revealed segment is cleared again when the trail ends.
 * APPROX (wiki silent): the four track looks (varbit values 3..6) are not documented; value {@link #SHOWN} is used for all.
 * APPROX (wiki silent): no failure chance is published for the final noose, so a catch at the end of the trail always succeeds.
 */
public final class Native950HunterTracking {
    public static final int NOOSE_WAND = 10150;
    /** Varbit value that shows a track segment (values 3..6 are the four track looks of every segment multiloc). */
    static final int SHOWN = 3;
    /** Crouching search animation shared with the other Hunter traps (pinned sequence 5208). */
    static final int SEARCH_ANIM = 5208;

    enum Role { BURROW, SPOT, HIDE }

    static final class Spot {
        final String area; final int x, y, objectId; final Role role; final String name;
        Spot(String area, int x, int y, int objectId, Role role, String name) {
            this.area = area; this.x = x; this.y = y; this.objectId = objectId; this.role = role; this.name = name;
        }
    }
    static final class Edge {
        final int varbit; final Spot a, b;
        Edge(int varbit, Spot a, Spot b) { this.varbit = varbit; this.a = a; this.b = b; }
        Spot other(Spot s) { return s == a ? b : s == b ? a : null; }
    }
    static final class Area {
        final String id, kebbit; final int level; final double xp; final List<Reward> rewards;
        final Map<Long, Spot> spots = new LinkedHashMap<Long, Spot>();
        final List<Edge> edges = new ArrayList<Edge>();
        Area(String id, String kebbit, int level, double xp, List<Reward> rewards) {
            this.id = id; this.kebbit = kebbit; this.level = level; this.xp = xp; this.rewards = rewards;
        }
    }
    /** One player's private trail: path[0] is the burrow, path[last] the hiding place, edges[i] joins path[i]..path[i+1]. */
    static final class Trail {
        final Area area; final List<Spot> path; final List<Edge> edges; int reached;
        Trail(Area area, List<Spot> path, List<Edge> edges) { this.area = area; this.path = path; this.edges = edges; }
        boolean complete() { return reached == path.size() - 1; }
        Spot hide() { return path.get(path.size() - 1); }
    }

    private static final Map<String, Area> AREAS = load();
    private static final Map<Long, Spot> BY_TILE = index();
    private static final Map<Player, Trail> TRAILS = new WeakHashMap<Player, Trail>();
    /** Test seam: trail choice rolls. */
    static IntUnaryOperator rolls = bound -> ThreadLocalRandom.current().nextInt(bound);

    private Native950HunterTracking() { }

    static Map<String, Area> areas() { return AREAS; }
    static Trail trail(Player p) { return TRAILS.get(p); }

    private static long key(int x, int y) { return ((long) x << 20) | y; }

    /** Spot at this object, only when the object really is the placed scenery the table names. */
    static Spot spot(WorldObject object) {
        if (object == null || object.getPlane() != 0) return null;
        Spot s = BY_TILE.get(key(object.getX(), object.getY()));
        return s != null && s.objectId == object.getId() ? s : null;
    }

    private static String option(WorldObject object, int option) {
        try {
            ObjectDefinitions d = object.getDefinitions();
            if (d == null || d.options == null || option < 1 || option > d.options.length) return null;
            return d.options[option - 1];
        } catch (RuntimeException e) { return null; }
    }

    /** Router term (called from {@link Native950HunterTraps#handles}). */
    public static boolean handles(WorldObject object, int option) {
        Spot s = spot(object);
        if (s == null || !verified(s)) return false;
        String name = option(object, option);
        return "Inspect".equalsIgnoreCase(name) || "Search".equalsIgnoreCase(name) || "Attack".equalsIgnoreCase(name);
    }

    /** The scenery's 950 definition must still carry the table's name. */
    static boolean verified(Spot s) {
        try {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(s.objectId);
            return d != null && s.name.equals(d.name);
        } catch (RuntimeException e) { return false; }
    }

    public static boolean interact(Player player, WorldObject object, int option) {
        if (!handles(object, option) || !Native950ThievingHunterAssets.ready(player)) return false;
        Spot s = spot(object);
        boolean attack = "Attack".equalsIgnoreCase(option(object, option));
        return player.getActionManager().setAction(new TrackAction(s, attack));
    }

    /** True when the player holds a noose wand: wielded or on the tool belt (wiki: "included on your tool belt"). */
    static boolean hasNoose(Player p) {
        return p.getEquipment().getWeaponId() == NOOSE_WAND || Native950Toolbelt.has(p, NOOSE_WAND)
                || p.getInventory().containsItem(NOOSE_WAND, 1);
    }

    // ------------------------------------------------------------------ trail logic (world thread)

    /** Inspect a burrow: level gate, then a fresh private trail whose first segment is revealed. */
    static boolean inspectBurrow(Player p, Spot burrow) {
        Area area = AREAS.get(burrow.area);
        if (p.getSkills().getLevel(Skills.HUNTER) < area.level) {
            p.sendMessage("You need a Hunter level of " + area.level + " to track a " + area.kebbit.toLowerCase(Locale.ROOT) + ".");
            return false;
        }
        end(p);
        Trail t = plan(area, burrow, rolls);
        if (t == null) { p.sendMessage("You search the " + burrow.name.toLowerCase(Locale.ROOT) + " but find no tracks."); return false; }
        TRAILS.put(p, t);
        show(p, t.edges.get(0), true);
        p.sendMessage("You search the " + burrow.name.toLowerCase(Locale.ROOT) + " and find some tracks leading away from it.");
        return true;
    }

    /** Inspect/Search a hiding place along the trail. */
    static boolean search(Player p, Spot s) {
        Trail t = TRAILS.get(p);
        if (t == null || !t.area.id.equals(s.area)) { p.sendMessage("You search the " + s.name.toLowerCase(Locale.ROOT) + " but find nothing."); return false; }
        int index = t.path.indexOf(s);
        if (index >= 0 && index <= t.reached) {
            if (t.complete() && s == t.hide()) p.sendMessage("The " + t.area.kebbit.toLowerCase(Locale.ROOT) + " is hiding in the " + s.name.toLowerCase(Locale.ROOT) + ".");
            else p.sendMessage("You have already searched this " + s.name.toLowerCase(Locale.ROOT) + ".");
            return false;
        }
        if (index != t.reached + 1) { p.sendMessage("You search the " + s.name.toLowerCase(Locale.ROOT) + " but find nothing."); return false; }
        t.reached = index;
        if (t.complete()) {
            p.sendMessage("Something is moving around in the " + s.name.toLowerCase(Locale.ROOT) + "... it must be the "
                    + t.area.kebbit.toLowerCase(Locale.ROOT) + "!");
        } else {
            show(p, t.edges.get(index), true);
            p.sendMessage("You search the " + s.name.toLowerCase(Locale.ROOT) + " and find some more tracks.");
        }
        return true;
    }

    /** The loot a catch pays (fixed rows: bones, raw beast meat, fur/spike). */
    static Item[] loot(Area area) {
        Item[] out = new Item[area.rewards.size()];
        for (int i = 0; i < out.length; i++) out[i] = area.rewards.get(i).roll(b -> 0);
        return out;
    }

    /** Attack the hiding place with the noose wand: loot + XP, then the trail ends. */
    static boolean noose(Player p, Spot s) {
        Trail t = TRAILS.get(p);
        if (t == null || !t.complete() || t.hide() != s) { p.sendMessage("There is nothing hiding in there."); return false; }
        if (p.getSkills().getLevel(Skills.HUNTER) < t.area.level) {
            p.sendMessage("You need a Hunter level of " + t.area.level + " to catch a " + t.area.kebbit.toLowerCase(Locale.ROOT) + "."); return false;
        }
        if (!hasNoose(p)) { p.sendMessage("You need a noose wand to catch the " + t.area.kebbit.toLowerCase(Locale.ROOT) + "."); return false; }
        Item[] reward = loot(t.area);
        if (!Native950Skilling.canGiveItems(p, reward) || !Native950Skilling.giveItems(p, reward)) {
            p.sendMessage("You do not have enough space to collect that."); return false;
        }
        Native950HunterBoosts.award(p, t.area.xp);
        Native950Urns.fill(p, Skills.HUNTER, t.area.level, t.area.xp);
        p.addCreaturesCaught();
        Native950LeaguesGlobal.hunted(p);
        p.sendMessage("You catch the " + t.area.kebbit.toLowerCase(Locale.ROOT) + ".");
        end(p);
        return true;
    }

    /** Ends the player's trail and hides every revealed segment again. */
    static void end(Player p) {
        Trail t = TRAILS.remove(p);
        if (t == null) return;
        for (int i = 0; i < t.edges.size() && i <= t.reached; i++) show(p, t.edges.get(i), false);
    }

    private static void show(Player p, Edge e, boolean on) {
        int value = on ? SHOWN : 0;
        p.getVarsManager().setVarBit(e.varbit, value);
        if (p.getRealChannel() != null && p.getRealChannel().isActive())
            p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.varbitSmall(e.varbit, value));
    }

    /**
     * A private trail from a burrow: a simple path through the area's track segments that never re-enters a burrow and
     * ends in a hiding place (Bush/Snow drift/Disturbed sand). Wiki: "After 4-5 successful searches" - so a path of 3 or
     * 4 segments is preferred (burrow + intermediate searches + the final search = 4 or 5); shorter/longer paths are only
     * used where the real scene offers nothing else.
     */
    static Trail plan(Area area, Spot burrow, IntUnaryOperator rolls) {
        List<List<Edge>> found = new ArrayList<List<Edge>>();
        walk(area, burrow, new ArrayList<Spot>(Collections.singletonList(burrow)), new ArrayList<Edge>(), found, 6);
        List<List<Edge>> preferred = new ArrayList<List<Edge>>();
        for (List<Edge> path : found) if (path.size() >= 3 && path.size() <= 4) preferred.add(path);
        if (preferred.isEmpty()) for (List<Edge> path : found) if (path.size() >= 2) preferred.add(path);
        if (preferred.isEmpty()) preferred = found;
        if (preferred.isEmpty()) return null;
        List<Edge> edges = preferred.get(rolls.applyAsInt(preferred.size()));
        List<Spot> spots = new ArrayList<Spot>();
        spots.add(burrow);
        Spot at = burrow;
        for (Edge e : edges) { at = e.other(at); spots.add(at); }
        return new Trail(area, spots, edges);
    }

    private static void walk(Area area, Spot at, List<Spot> seen, List<Edge> path, List<List<Edge>> out, int maxDepth) {
        if (!path.isEmpty() && at.role == Role.HIDE) out.add(new ArrayList<Edge>(path));
        if (path.size() >= maxDepth) return;
        for (Edge e : area.edges) {
            Spot next = e.other(at);
            if (next == null || seen.contains(next) || next.role == Role.BURROW) continue;
            seen.add(next); path.add(e);
            walk(area, next, seen, path, out, maxDepth);
            seen.remove(seen.size() - 1); path.remove(path.size() - 1);
        }
    }

    // ------------------------------------------------------------------ action

    static final class TrackAction extends Action {
        private final Spot spot; private final boolean attack;
        private WorldTile origin; private Object controller; private boolean resolved;
        TrackAction(Spot spot, boolean attack) { this.spot = spot; this.attack = attack; }
        @Override public boolean start(Player p) {
            origin = new WorldTile(p); controller = p.getControlerManager().getControler();
            if (!process(p)) return false;
            if (attack && !hasNoose(p)) { p.sendMessage("You need a noose wand to catch a kebbit."); return false; }
            p.setNextFaceWorldTile(new WorldTile(spot.x, spot.y, 0));
            p.setNextAnimation(new Animation(SEARCH_ANIM));
            setActionDelay(p, 2);
            return true;
        }
        @Override public boolean process(Player p) {
            return !resolved && Native950ThievingHunterAssets.ready(p, origin, controller) && !Native950Thieving.underCombat(p);
        }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            resolved = true;
            if (attack) noose(p, spot);
            else if (spot.role == Role.BURROW) inspectBurrow(p, spot);
            else search(p, spot);
            return -1;
        }
        @Override public void stop(Player p) { if (!resolved) p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }

    // ------------------------------------------------------------------ data

    private static Map<Long, Spot> index() {
        Map<Long, Spot> out = new HashMap<Long, Spot>();
        for (Area a : AREAS.values()) out.putAll(a.spots);
        return out;
    }

    private static Map<String, Area> load() {
        Map<String, Area> areas = new LinkedHashMap<String, Area>();
        try (InputStream in = Native950HunterTracking.class.getResourceAsStream("/native950/hunter-tracking-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing 950 Hunter tracking table");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "ISO-8859-1"));
            for (String line = r.readLine(); line != null; line = r.readLine()) {
                if (line.endsWith("\r")) line = line.substring(0, line.length() - 1);
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] c = line.split("\t", -1);
                if (c[0].equals("AREA")) {
                    List<Reward> rewards = new ArrayList<Reward>();
                    for (String piece : c[5].split(";")) {
                        String[] q = piece.split(":");
                        rewards.add(new Reward(Integer.parseInt(q[0]), Integer.parseInt(q[1]), Integer.parseInt(q[2])));
                    }
                    areas.put(c[1], new Area(c[1], c[2], Integer.parseInt(c[3]), Double.parseDouble(c[4]), Collections.unmodifiableList(rewards)));
                } else if (c[0].equals("SPOT")) {
                    Area a = areas.get(c[1]);
                    int x = Integer.parseInt(c[2]), y = Integer.parseInt(c[3]);
                    a.spots.put(key(x, y), new Spot(c[1], x, y, Integer.parseInt(c[4]), Role.valueOf(c[5]), c[6]));
                } else if (c[0].equals("EDGE")) {
                    Area a = areas.get(c[1]);
                    Spot sa = a.spots.get(key(Integer.parseInt(c[3]), Integer.parseInt(c[4])));
                    Spot sb = a.spots.get(key(Integer.parseInt(c[5]), Integer.parseInt(c[6])));
                    if (sa == null || sb == null) throw new IllegalStateException("Tracking edge without spot: " + line);
                    a.edges.add(new Edge(Integer.parseInt(c[2]), sa, sb));
                } else throw new IllegalStateException("Bad tracking row: " + line);
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        return Collections.unmodifiableMap(areas);
    }
}
