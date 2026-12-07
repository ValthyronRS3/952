package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.client.Native950HunterCreatures.Reward;
import com.rs.game.player.client.Native950HunterTracking.Area;
import com.rs.game.player.client.Native950HunterTracking.Edge;
import com.rs.game.player.client.Native950HunterTracking.Role;
import com.rs.game.player.client.Native950HunterTracking.Spot;
import com.rs.game.player.client.Native950HunterTracking.Trail;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS15 hunter: penguin Tracking (wiki "Penguin (Hunter)": Hunter info version Tracking - level 45, 250 XP, noose wand;
 * "Success chance - tracking": "The chance to successfully catch a penguin at the end of the tracking the ice depends on your
 * Hunter level. You need a noose wand equipped or toolbelted to catch the penguin." Skilling success chart low 236 high 984;
 * Loot 74/100 penguin, 26/100 Kgp agent). The kebbit machinery of {@link Native950HunterTracking} (trail planning over the real
 * scene graph, private varbit-drawn track segments) is reused on the plane-1 Penguin Hunter area graph in
 * {@code resources/native950/hunter-penguin-tracking-950.tsv}.
 * <ul>
 *   <li>The 950 penguin track multilocs have four forms ([-1, a, b, -1]); value {@link #SHOWN} = 1 draws a segment.
 *       APPROX (wiki silent): which of the two drawn looks retail uses.</li>
 *   <li>The snowdrifts publish only Inspect (no Attack, unlike kebbit hiding places), so the trail's last snowdrift is
 *       inspected once to find the penguin and a second time to noose it. APPROX (wiki silent) and the chat lines are the
 *       kebbit tracking lines with "penguin".</li>
 *   <li>Quest gate: the same single predicate as the traps ({@link Native950HunterPenguins#unlocked}).</li>
 * </ul>
 */
final class Native950HunterSkills15PenguinTracking {
    static final int SHOWN = 1, PLANE = 1, LOW = 236, HIGH = 984, NOOSE = Native950HunterTracking.NOOSE_WAND, SEARCH_ANIM = 5208;
    static final Area AREA = load();
    private static final Map<Player, Trail> TRAILS = new WeakHashMap<>();
    static IntUnaryOperator rolls = b -> ThreadLocalRandom.current().nextInt(b);
    private Native950HunterSkills15PenguinTracking() { }

    static Trail trail(Player p) { return TRAILS.get(p); }

    static Spot spot(WorldObject o) {
        if (o == null || o.getPlane() != PLANE || AREA == null) return null;
        for (Spot s : AREA.spots.values()) if (s.x == o.getX() && s.y == o.getY() && s.objectId == o.getId()) return s;
        return null;
    }

    static boolean handles(WorldObject o, int option) {
        if (option != 1) return false;
        Spot s = spot(o);
        return s != null && Native950HunterAssets.verified("object", s.objectId);
    }

    static boolean interact(Player p, WorldObject o, int option) {
        if (!handles(o, option) || !Native950ThievingHunterAssets.ready(p)) return false;
        return p.getActionManager().setAction(new Track(spot(o)));
    }

    static boolean inspect(Player p, Spot s) {
        if (!Native950HunterPenguins.unlocked(p)) { p.sendMessage("You must complete Hunt for Red Raktuber to hunt here."); return false; }
        if (s.role == Role.BURROW) {
            if (p.getSkills().getLevel(Skills.HUNTER) < AREA.level) { p.sendMessage("You need a Hunter level of " + AREA.level + " to track a penguin."); return false; }
            end(p);
            Trail t = Native950HunterTracking.plan(AREA, s, rolls);
            if (t == null) { p.sendMessage("You search the burrow but find no tracks."); return false; }
            TRAILS.put(p, t);
            show(p, t.edges.get(0), true);
            p.sendMessage("You search the burrow and find some tracks leading away from it.");
            return true;
        }
        Trail t = TRAILS.get(p);
        if (t == null) { p.sendMessage("You search the snowdrift but find nothing."); return false; }
        if (t.complete() && s == t.hide()) return noose(p, t);
        int index = t.path.indexOf(s);
        if (index >= 0 && index <= t.reached) { p.sendMessage("You have already searched this snowdrift."); return false; }
        if (index != t.reached + 1) { p.sendMessage("You search the snowdrift but find nothing."); return false; }
        t.reached = index;
        if (t.complete()) p.sendMessage("Something is moving around in the snowdrift... it must be the penguin!");
        else { show(p, t.edges.get(index), true); p.sendMessage("You search the snowdrift and find some more tracks."); }
        return true;
    }

    /** The catch at the end of the trail: noose wand, then the wiki success chart (low 236, high 984 out of 256). */
    static boolean noose(Player p, Trail t) {
        if (!Native950HunterTracking.hasNoose(p)) { p.sendMessage("You need a noose wand to catch the penguin."); return false; }
        if (p.getSkills().getLevel(Skills.HUNTER) < AREA.level) { p.sendMessage("You need a Hunter level of " + AREA.level + " to catch a penguin."); return false; }
        Item reward = Native950HunterPenguins.reward(rolls);
        if (rolls.applyAsInt(256) >= Native950HunterChance.interpolate(LOW, HIGH, Native950HunterBoosts.effectiveLevel(p))) {
            p.sendMessage("The penguin slips out of your noose."); // APPROX wording (wiki silent)
            end(p);
            return false;
        }
        if (!Native950Skilling.canGiveItems(p, new Item[]{reward}) || !Native950Skilling.giveItems(p, new Item[]{reward})) {
            p.sendMessage("You do not have enough space to collect that."); return false;
        }
        Native950HunterBoosts.award(p, AREA.xp);
        Native950Urns.fill(p, Skills.HUNTER, AREA.level, AREA.xp);
        p.addCreaturesCaught();
        Native950LeaguesGlobal.hunted(p);
        p.sendMessage("You catch the penguin.");
        end(p);
        return true;
    }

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

    static final class Track extends Action {
        final Spot spot; WorldTile origin; Object controller; boolean resolved;
        Track(Spot spot) { this.spot = spot; }
        @Override public boolean start(Player p) {
            origin = new WorldTile(p); controller = p.getControlerManager().getControler();
            if (!process(p)) return false;
            p.setNextFaceWorldTile(new WorldTile(spot.x, spot.y, PLANE));
            p.setNextAnimation(new Animation(SEARCH_ANIM));
            setActionDelay(p, 2);
            return true;
        }
        @Override public boolean process(Player p) { return !resolved && Native950ThievingHunterAssets.ready(p, origin, controller) && !Native950Thieving.underCombat(p); }
        @Override public int processWithDelay(Player p) { if (!process(p)) return -1; resolved = true; inspect(p, spot); return -1; }
        @Override public void stop(Player p) { if (!resolved) p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }

    private static Area load() {
        try (InputStream in = Native950HunterSkills15PenguinTracking.class.getResourceAsStream("/native950/hunter-penguin-tracking-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing 950 penguin tracking table");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "ISO-8859-1"));
            Area area = null;
            for (String line = r.readLine(); line != null; line = r.readLine()) {
                if (line.endsWith("\r")) line = line.substring(0, line.length() - 1);
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] c = line.split("\t", -1);
                if (c[0].equals("AREA")) {
                    List<Reward> rewards = new ArrayList<>();
                    for (String piece : c[5].split(";")) { String[] q = piece.split(":"); rewards.add(new Reward(Integer.parseInt(q[0]), Integer.parseInt(q[1]), Integer.parseInt(q[2]))); }
                    area = new Area(c[1], c[2], Integer.parseInt(c[3]), Double.parseDouble(c[4]), Collections.unmodifiableList(rewards));
                } else if (c[0].equals("SPOT")) {
                    int x = Integer.parseInt(c[2]), y = Integer.parseInt(c[3]);
                    area.spots.put(((long) x << 20) | y, new Spot(c[1], x, y, Integer.parseInt(c[4]), Role.valueOf(c[5]), c[6]));
                } else if (c[0].equals("EDGE")) {
                    Spot sa = area.spots.get(((long) Integer.parseInt(c[3]) << 20) | Integer.parseInt(c[4]));
                    Spot sb = area.spots.get(((long) Integer.parseInt(c[5]) << 20) | Integer.parseInt(c[6]));
                    if (sa == null || sb == null) throw new IllegalStateException("Penguin tracking edge without spot: " + line);
                    area.edges.add(new Edge(Integer.parseInt(c[2]), sa, sb));
                } else throw new IllegalStateException("Bad penguin tracking row: " + line);
            }
            return area;
        } catch (IOException e) { throw new IllegalStateException(e); }
    }
}
