package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/**
 * BOSSES10-VIS amascut: the presentation roles of the fight, read from {@code R/bosses/amascut/visuals.tsv} (role, kind, id,
 * grade, evidence, live-check command). Every wired id is also an allow-listed {@code presentation.tsv} row; effects go out
 * only through the facade ({@link Native950BossFight#animate}, {@link Native950BossFight#graphic},
 * {@link Native950BossFight#projectile}) or {@link Native950BossPresentation}, so they are scoped to the Amascut battle.
 *
 * <p>Projectiles are visual only: the damage keeps its own tick (attacks.tsv telegraph) and {@link #geometry} picks a launch
 * delay and speed whose client end time falls inside that tick, so the orb arrives on the damage tick.
 *
 * <p>{@code ;;nxt boss amascutfx <role>} (registered here, local development gate) replays one role inside the caller's Amascut
 * instance, so every INFERRED id can be checked in the live client.
 */
final class Native950BAmascutVisuals {
    private Native950BAmascutVisuals() { }

    static final String FILE = "visuals.tsv";
    static final String CACHE_PROVEN = "CACHE-PROVEN", INFERRED = "INFERRED", UNBOUND = "UNBOUND";

    static final class Role {
        final String name, kind, grade, evidence, preview; final int id;
        Role(String name, String kind, int id, String grade, String evidence, String preview) {
            this.name = name; this.kind = kind; this.id = id; this.grade = grade; this.evidence = evidence; this.preview = preview;
        }
        boolean wired() { return id >= 0; }
    }

    private static final Map<String, Role> ROLES = load();

    private static Map<String, Role> load() {
        Map<String, Role> out = new LinkedHashMap<>();
        for (Map<String, String> m : Native950BossDataTable.load(Native950BAmascut.KEY, FILE)) {
            String name = Native950BossDataTable.required(m, "role"), kind = Native950BossDataTable.required(m, "kind"),
                grade = Native950BossDataTable.required(m, "grade");
            int id = Native950BossDataTable.integer(m, "id");
            if (!("SEQ".equals(kind) || "SPOT".equals(kind) || "PROJ".equals(kind))) throw new IllegalArgumentException("Amascut visual " + name + ": kind " + kind);
            if (!(CACHE_PROVEN.equals(grade) || INFERRED.equals(grade) || UNBOUND.equals(grade))) throw new IllegalArgumentException("Amascut visual " + name + ": grade " + grade);
            if (UNBOUND.equals(grade) != (id < 0)) throw new IllegalArgumentException("Amascut visual " + name + ": UNBOUND roles (and only they) carry id -1");
            if (out.put(name, new Role(name, kind, id, grade, Native950BossDataTable.required(m, "evidence"), Native950BossDataTable.required(m, "preview"))) != null)
                throw new IllegalArgumentException("Duplicate Amascut visual role " + name);
        }
        return Collections.unmodifiableMap(out);
    }

    static Map<String, Role> roles() { return ROLES; }
    static Role role(String name) {
        Role r = ROLES.get(name);
        if (r == null) throw new IllegalArgumentException("Unknown Amascut visual role " + name);
        return r;
    }
    /** The role's id, or -1 when it is UNBOUND. */
    static int id(String name) { return role(name).id; }

    /**
     * Every wired role must be allow-listed (presentation.tsv, verified against the cache pins); profile-played sequences must
     * agree with profiles.tsv. The defeated stand is played by the client from render 4808 and needs no row.
     */
    static void verify() {
        for (Role r : ROLES.values()) {
            if (!r.wired() || "-".equals(r.preview)) continue;
            if (!Native950BossPresentation.allows(Native950BAmascut.KEY, r.kind, r.id))
                throw new IllegalStateException("Amascut visual " + r.name + " " + r.kind + " " + r.id + " has no presentation.tsv row");
        }
        profile(Native950BAmascut.AMASCUT, "deathAnim", "boss.death");
        profile(22680, "attackAnim", "feline.attack");
        profile(22680, "deathAnim", "feline.death");
        profile(22684, "deathAnim", "crocodile.death");
        profile(22690, "attackAnim", "devoured.ranger.attack");
    }
    private static void profile(int npc, String column, String roleName) {
        Native950BossProfiles.Row row = Native950BossProfiles.row(Native950BAmascut.KEY, npc);
        int value = "deathAnim".equals(column) ? row.deathAnim : row.attackAnim;
        if (value != id(roleName)) throw new IllegalStateException("profiles.tsv " + npc + " " + column + "=" + value + " disagrees with visual " + roleName + "=" + id(roleName));
    }

    // ------------------------------------------------------------------ playing roles through the facade
    static void animate(Native950BossFight f, String name) {
        int id = id(name);
        if (f != null && id >= 0) f.animate(id);
    }
    static void graphic(Native950BossFight f, Entity on, String name) {
        int id = id(name);
        if (f != null && on != null && id >= 0) f.graphic(on, id);
    }

    /** Client cycles (20 ms) in one server tick. */
    static final int CYCLES = 30;

    /**
     * Launch delay and speed so that the facade's end time {@code delay + distance*30/(speed/10)} falls inside the tick
     * {@code ticks} after launch: end in (30*(ticks-1), 30*ticks]. {@code release} is the launch delay the animation wants
     * (its release frame), shortened when the flight would not fit.
     */
    static Native950BossPresentation.Geometry geometry(int distance, int ticks, int release, int startHeight, int endHeight) {
        if (ticks < 1) throw new IllegalArgumentException("A projectile needs at least one tick of flight");
        int lo = CYCLES * (ticks - 1) + 1, hi = CYCLES * ticks;
        int delay = Math.max(0, Math.min(release, hi - 1));
        int d = Math.max(0, distance);
        int speed10 = d == 0 ? 1 : Math.max(1, (d * CYCLES + (hi - delay) - 1) / (hi - delay));
        int end = delay + d * CYCLES / speed10;
        if (end < lo) delay += lo - end;
        return new Native950BossPresentation.Geometry(startHeight, endHeight, delay, speed10 * 10);
    }
    /** Tiles between the facade's projectile start (the NPC's face coordinate) and a target, as the facade measures them. */
    static int distance(NPC from, WorldTile to) {
        int size = Math.max(1, from.getSize());
        int dx = to.getX() - from.getCoordFaceX(size), dy = to.getY() - from.getCoordFaceY(size);
        return (int) Math.sqrt((double) dx * dx + (double) dy * dy);
    }
    static int distance(WorldTile from, WorldTile to) {
        int dx = to.getX() - from.getX(), dy = to.getY() - from.getY();
        return (int) Math.sqrt((double) dx * dx + (double) dy * dy);
    }

    /** The role's projectile from the fighter to {@code to}, arriving in the tick {@code ticks} after now; 0 when unbound. */
    static int projectile(Native950BossFight f, Entity to, String name, int ticks, int release, int startHeight, int endHeight) {
        int id = id(name);
        if (f == null || to == null || id < 0) return 0;
        return f.projectile(to, id, geometry(distance(f.npc(), new WorldTile(to)), ticks, release, startHeight, endHeight));
    }
    /** The role's projectile between two arena tiles (the ricochet spike leaves the main target). */
    static int projectile(WorldTile from, WorldTile to, String name, int ticks, int release, int startHeight, int endHeight) {
        int id = id(name);
        if (from == null || to == null || id < 0) return 0;
        return Native950BossPresentation.projectile(from, to, id, geometry(distance(from, to), ticks, release, startHeight, endHeight));
    }

    // ------------------------------------------------------------------ ;;nxt boss amascutfx <role> (live checks)
    private static boolean registered;
    static synchronized void registerPreview() {
        if (registered) return;
        registered = true;
        try { Native950BossDevCommand.register("amascutfx", Native950BAmascutVisuals::preview); }
        catch (IllegalStateException alreadyRegistered) { /* another module instance registered it */ }
    }

    static String preview(Player p, String[] args) {
        if (args == null || args.length == 0 || "list".equalsIgnoreCase(args[0])) {
            StringBuilder s = new StringBuilder("Amascut visual roles:");
            for (Role r : ROLES.values()) if (r.wired()) s.append(' ').append(r.name).append('=').append(r.id);
            return s.append(". Usage: ;;nxt boss amascutfx <role> inside an Amascut instance.").toString();
        }
        Role r = ROLES.get(args[0].trim());
        if (r == null) return "No Amascut visual role \"" + args[0] + "\" (;;nxt boss amascutfx list).";
        if (!r.wired()) return r.name + " is UNBOUND: " + r.evidence;
        Native950BossModule m = Native950BossRegistry.module(Native950BAmascut.KEY);
        Native950BAmascutEncounter e = m instanceof Native950BAmascut ? ((Native950BAmascut) m).encounter(p) : null;
        if (e == null || e.fight == null || !e.live()) return "Enter an Amascut instance first (the effect is scoped to your battle).";
        Native950BossFight actor = actor(e, r.name);
        if (actor == null) return r.name + ": no live " + r.name.substring(0, r.name.indexOf('.')) + " in your battle to play it on.";
        switch (r.kind) {
            case "SEQ": actor.animate(r.id); break;
            case "SPOT": actor.graphic(p, r.id); break;
            default: projectile(actor, p, r.name, 2, 0, 90, 30); break;
        }
        String where = "SEQ".equals(r.kind) ? "on " + actor.npc().getName() : "SPOT".equals(r.kind) ? "on you" : "from " + actor.npc().getName() + " to you";
        return "Played " + r.kind + " " + r.id + " (" + r.name + ", " + r.grade + ") " + where + ". Evidence: " + r.evidence;
    }
    private static Native950BossFight actor(Native950BAmascutEncounter e, String role) {
        String owner = role.substring(0, role.indexOf('.'));
        Native950BAmascutAdd.Kind kind = null;
        switch (owner) {
            case "boss": return e.fight;
            case "shadow": kind = Native950BAmascutAdd.Kind.SHADOW; break;
            case "feline": kind = Native950BAmascutAdd.Kind.FELINE; break;
            case "scarab": kind = Native950BAmascutAdd.Kind.EXPLOSIVE; break;
            case "crocodile": kind = Native950BAmascutAdd.Kind.CROCODILE; break;
            case "devoured": kind = Native950BAmascutAdd.Kind.DEVOURED; break;
            default: return null;
        }
        for (Native950BAmascutAdd a : e.adds(kind)) if (a.fight != null && !a.dead) return a.fight;
        return null;
    }
}
