package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.RenderAnimDefinitions;
import com.rs.game.Entity;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/**
 * BOSSAV av-gwd2: the presentation roles of the four Heart of Gielinor generals (Vindicta &amp; Gorvek, Helwyr, the Twin
 * Furies, Gregorovic), read from {@code R/bosses/<key>/visuals.tsv}: {@code role kind actor id grade evidence}.
 *
 * <ul>
 *   <li>{@code SEQ} - a sequence on an NPC; {@code actor} is the NPC id whose render (BAS) the sequence must animate: the
 *       sequence's skeleton (legacy frame base, index 48 bytes 1-2; or animaya clip base, index 56 bytes 1-2) must equal
 *       the skeleton of that render's stand/loop sequence ({@link #verify}).</li>
 *   <li>{@code SPOT} - a spot animation on an entity; {@code TILE} - a spot animation on a tile (MAP_ANIM);
 *       {@code PSEQ} - a sequence on a participant (player skeleton {@value #PLAYER_SKELETON}); {@code PROJ} - a projectile graphic; {@code LOCSEQ} - a loc animation on the loc {@code actor}; {@code HUD} - the
 *       retail boss bar struct ({@link Native950BossHud}); {@code BUFF} - a buff/debuff bar struct.</li>
 *   <li>grade {@code CACHE-PROVEN} (a typed cache param names it: the 950 boss-guide structs p4835/p4836, an NPC render
 *       slot or a loc definition), {@code INFERRED} (skeleton + allocation + timing, the 910 id where it agrees) or
 *       {@code UNBOUND} (a candidate the fight never plays; {@code ;;nxt boss <key>fx} can preview it).</li>
 * </ul>
 * Every id goes out through the facade ({@link Native950BossPresentation}), so it is scoped to the general's battle and must
 * also be a pinned {@code presentation.tsv} row of the same kind ({@code TILE} = a {@code SPOT} row).
 *
 * <p>{@code ;;nxt boss <key>fx <role|list|seq N|spot N|tile N|proj N>} (registered once per general, local development gate)
 * replays one role inside the caller's instance so every INFERRED id can be checked in the live client.
 */
final class Native950BHeartVisuals {
    private Native950BHeartVisuals() { }

    static final String CACHE_PROVEN = "CACHE-PROVEN", INFERRED = "INFERRED", UNBOUND = "UNBOUND", FILE = "visuals.tsv";
    static final List<String> KINDS = Arrays.asList("SEQ", "PSEQ", "SPOT", "TILE", "PROJ", "LOCSEQ", "HUD", "BUFF", "JINGLE", "BAR"); // BOSSAUTH heart: JINGLE, BAR
    /** The frame base every player (human) sequence animates. */
    static final int PLAYER_SKELETON = 0;
    /** Client cycles (20 ms) per server tick. */
    static final int CYCLES = 30;
    /** Projectile heights (the 950 MAP_PROJANIM signed-byte units): launch at chest height, land at the target's chest. */
    static final int START_HEIGHT = 40, END_HEIGHT = 30, GROUND = 0;
    /**
     * Ticks from a boss's {@code teleport} call to the first frame that shows it again. The teleport is applied in the next
     * tick's movement phase; NPC_INFO has no retained teleport form, so that frame removes the NPC (every mask queued on
     * that tick is lost) and the index is quarantined for one tick ({@code Native950NpcInfo}, "fail closed"); the frame after
     * re-adds it with its masks. A sequence meant to be seen at the destination must be queued on this tick.
     */
    static final int REAPPEAR = 2;

    static final class Role {
        final String key, name, kind, grade, evidence; final int actor, id;
        Role(String key, String name, String kind, int actor, int id, String grade, String evidence) {
            this.key = key; this.name = name; this.kind = kind; this.actor = actor; this.id = id; this.grade = grade; this.evidence = evidence;
        }
        boolean wired() { return !UNBOUND.equals(grade); }
        /** The presentation.tsv kind that admits this role. */
        String presentationKind() { return "TILE".equals(kind) ? "SPOT" : "PSEQ".equals(kind) ? "SEQ" : kind; }
    }

    private static final Map<String, Map<String, Role>> TABLES = new HashMap<String, Map<String, Role>>();

    static synchronized Map<String, Role> roles(String key) {
        Map<String, Role> t = TABLES.get(key);
        if (t != null) return t;
        t = new LinkedHashMap<String, Role>();
        for (Map<String, String> m : Native950BossDataTable.load(key, FILE)) {
            String name = Native950BossDataTable.required(m, "role"), kind = Native950BossDataTable.required(m, "kind"), grade = Native950BossDataTable.required(m, "grade");
            int actor = Native950BossDataTable.integer(m, "actor"), id = Native950BossDataTable.integer(m, "id");
            if (!KINDS.contains(kind)) throw new IllegalArgumentException(key + " visual " + name + ": kind " + kind);
            if (!(CACHE_PROVEN.equals(grade) || INFERRED.equals(grade) || UNBOUND.equals(grade))) throw new IllegalArgumentException(key + " visual " + name + ": grade " + grade);
            if (id < 0) throw new IllegalArgumentException(key + " visual " + name + ": every role carries its (candidate) id");
            if (("SEQ".equals(kind) || "LOCSEQ".equals(kind)) && actor <= 0) throw new IllegalArgumentException(key + " visual " + name + ": a sequence names its actor");
            if (t.put(name, new Role(key, name, kind, actor, id, grade, Native950BossDataTable.required(m, "evidence"))) != null)
                throw new IllegalArgumentException("Duplicate " + key + " visual role " + name);
        }
        t = Collections.unmodifiableMap(t);
        TABLES.put(key, t);
        return t;
    }

    static Role role(String key, String name) {
        Role r = roles(key).get(name);
        if (r == null) throw new IllegalArgumentException("Unknown " + key + " visual role " + name);
        return r;
    }
    /** The role's id, or -1 when it is UNBOUND. */
    static int id(String key, String name) { Role r = role(key, name); return r.wired() ? r.id : -1; }
    private static String key(Native950BossFight f) { return f == null || f.battle() == null ? null : f.battle().owner().key(); }

    // ------------------------------------------------------------------ playing roles through the facade
    /** Plays a sequence role on the fight's NPC. */
    static void seq(Native950BossFight f, String name) { String k = key(f); int id = k == null ? -1 : id(k, name); if (id >= 0) f.animate(id); }
    /** Plays a player-sequence role on a participant of the fight's battle. */
    static void pseq(Native950BossFight f, Player p, String name) { String k = key(f); int id = k == null ? -1 : id(k, name); if (id >= 0 && p != null) Native950BossPresentation.animate(p, id, f.battle()); }
    /** Plays a spot role on the fight's NPC. */
    static void spot(Native950BossFight f, String name) { spot(f, f == null ? null : f.npc(), name); }
    /** Plays a spot role on an entity of the fight's battle (NPC or participant). */
    static void spot(Native950BossFight f, Entity on, String name) { String k = key(f); int id = k == null ? -1 : id(k, name); if (id >= 0 && on != null) f.graphic(on, id); }
    /** A tile role (MAP_ANIM) on a battle tile. */
    static void tile(Native950BossFight f, WorldTile t, String name) { String k = key(f); int id = k == null ? -1 : id(k, name); if (id >= 0 && t != null) f.tileGraphic(t, id); }
    /** A projectile role from the fight's NPC to an entity, shaped to land {@code ticks} ticks from now; returns its flight ticks (0 if unsent). */
    static int proj(Native950BossFight f, Entity to, String name, int ticks) {
        String k = key(f); int id = k == null ? -1 : id(k, name); if (id < 0 || to == null) return 0;
        return f.projectile(to, id, landing(mouth(f.npc()), new WorldTile(to), ticks, START_HEIGHT, END_HEIGHT));
    }
    /** A projectile role between two battle tiles (bounces, falling bombs), landing {@code ticks} ticks from now. */
    static int proj(Native950BossFight f, WorldTile from, WorldTile to, String name, int ticks, int startHeight, int endHeight) {
        String k = key(f); int id = k == null ? -1 : id(k, name); if (id < 0 || from == null || to == null) return 0;
        return Native950BossPresentation.projectile(from, to, id, landing(from, to, ticks, startHeight, endHeight));
    }
    /** A hit carried by a projectile role: the damage lands on the projectile's landing tick (one tick if the role is unbound). */
    static Native950BossFight.Pending projectileHit(Native950BossFight f, Player p, Native950BossAttack a, String name) {
        String k = key(f); int id = k == null ? -1 : id(k, name);
        return id >= 0 ? f.projectileHit(p, a, id, timed(mouth(f.npc()), new WorldTile(p))) : f.hitLater(p, a, 1);
    }
    /**
     * The ordinary flight (speed 40 = 7.5 cycles a tile, as {@link Native950BossPresentation.Geometry#DEFAULT}), with the
     * launch delay stretched so the projectile ends exactly on a tick boundary: {@link Native950BossFight#projectileHit}
     * lands the damage on {@code ceil(end/30)}, which is then the very cycle the projectile arrives.
     */
    static Native950BossPresentation.Geometry timed(WorldTile from, WorldTile to) {
        int dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), distance = (int) Math.sqrt((double) dx * dx + (double) dy * dy);
        int flight = distance * CYCLES / 4, ticks = Math.max(1, (35 + flight + CYCLES - 1) / CYCLES);
        return new Native950BossPresentation.Geometry(START_HEIGHT, END_HEIGHT, ticks * CYCLES - flight, 40);
    }
    /**
     * The retail boss bar (interface 1181) for this battle: the HUD role's struct over the fight's NPC, mode 1 Normal /
     * 2 Hard (the Heart structs use 17553's default case, varp 10950) and the 0-based phase ("Phase: n").
     */
    static void hud(Native950BossFight f, String name, boolean hard, int phase) {
        String k = key(f); int id = k == null ? -1 : id(k, name); if (id < 0) return;
        Native950BossHud.track(f.battle(), f.npc(), id);
        Native950BossHud.mode(f.battle(), hard ? 2 : 1);
        Native950BossHud.phase(f.battle(), phase);
    }
    static void hudPhase(Native950BossFight f, int phase) { if (f != null && f.battle() != null) Native950BossHud.phase(f.battle(), phase); }
    static void hudOff(Native950BossFight f) { if (f != null && f.battle() != null) Native950BossHud.untrack(f.battle(), f.npc()); }
    /** A timed buff/debuff role on a participant's bar, taken off again when its time is up. */
    static void buff(Native950BossFight f, Player p, String name, int ticks) {
        String k = key(f); int id = k == null ? -1 : id(k, name); if (id < 0 || p == null || ticks <= 0) return;
        if (Native950BossPresentation.buff(p, id, ticks)) f.battle().after(ticks, "buff " + name + " ends", b -> Native950BossPresentation.clearBuff(p, id));
    }
    /** BOSSAUTH heart: a jingle role (an index-40 archive the wiki names) played to every member of the fight's battle. */
    static void jingle(Native950BossFight f, String name) { String k = key(f); int id = k == null ? -1 : id(k, name); if (id >= 0) Native950BossPresentation.jingle(f.battle(), id); }
    /** BOSSAUTH heart: a headbar role (config 2/72) over an entity of the fight's battle, filled 0..255. */
    static void bar(Native950BossFight f, Entity on, String name, int fill) { String k = key(f); int id = k == null ? -1 : id(k, name); if (id >= 0 && on != null) Native950BossPresentation.bar(on, id, Math.max(0, Math.min(255, fill))); }
    /** A loc animation role on a loc of the battle's arena. */
    static void loc(Native950BossFight f, WorldObject o, String name) { String k = key(f); int id = k == null ? -1 : id(k, name); if (id >= 0 && o != null) Native950BossPresentation.locAnim(o, id); }

    static WorldTile mouth(NPC n) { int size = Math.max(1, n.getSize()); return new WorldTile(n.getCoordFaceX(size), n.getCoordFaceY(size), n.getPlane()); }
    /**
     * Geometry that lands exactly {@code ticks} ticks after the tick it is sent: the projectile leaves {@code ticks-1} ticks
     * later and flies one tick, using the presentation's own duration {@code launchDelay + distance*30/(speed/10)} with the
     * same floored Euclidean distance.
     */
    static Native950BossPresentation.Geometry landing(WorldTile from, WorldTile to, int ticks, int startHeight, int endHeight) {
        int dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), distance = (int) Math.sqrt((double) dx * dx + (double) dy * dy), total = Math.max(1, ticks) * CYCLES;
        return distance < 1 ? new Native950BossPresentation.Geometry(startHeight, endHeight, total, 10)
            : new Native950BossPresentation.Geometry(startHeight, endHeight, total - CYCLES, distance * 10);
    }

    // ------------------------------------------------------------------ cache facts
    static AnimationDefinitions sequence(int id) {
        byte[] raw = Cache.STORE.getIndexes()[20].getFile(id >>> 7, id & 127);
        if (raw == null) throw new IllegalStateException("Sequence " + id + " is absent from the 950 cache");
        return AnimationDefinitions.decodeStrict947(id, raw, null);
    }
    /** Client cycles a sequence lasts (legacy frame delays, or the animaya clip length). */
    static int cycles(int id) {
        AnimationDefinitions d = sequence(id);
        int cycles = d.modernInt26b; if (d.anIntArray2153 != null) for (int c : d.anIntArray2153) cycles += c;
        return cycles;
    }
    /** The skeleton (frame base) a sequence animates: legacy first frame (index 48) or animaya clip (index 56), bytes 1-2. */
    static int skeleton(int id) {
        AnimationDefinitions d = sequence(id);
        boolean legacy = d.anIntArray2153 != null && d.anIntArray2153.length > 0;
        byte[] r = legacy ? Cache.STORE.getIndexes()[48].getFile(d.anIntArray2139[0] >>> 16, d.anIntArray2139[0] & 0xffff)
            : d.modernInt25 >= 0 ? Cache.STORE.getIndexes()[56].getFile(d.modernInt25, 0) : null;
        return r == null || r.length < 3 ? -1 : ((r[1] & 255) << 8) | (r[2] & 255);
    }
    /** The skeleton of an NPC's render: its stand, else its first idle loop, else its walk. */
    static int actorSkeleton(int npcId) {
        int render = NPCDefinitions.getNPCDefinitions(npcId).renderEmote;
        byte[] raw = Cache.STORE.getIndexes()[2].getFile(32, render);
        if (raw == null) throw new IllegalStateException("Render " + render + " of NPC " + npcId + " is absent");
        RenderAnimDefinitions r = RenderAnimDefinitions.decodeStrict947(render, raw, null);
        int seq = r.standAnimation >= 0 ? r.standAnimation : r.loopAnimations != null && r.loopAnimations.length > 0 ? r.loopAnimations[0] : r.walkAnimation;
        if (seq < 0) throw new IllegalStateException("Render " + render + " of NPC " + npcId + " has no sequence");
        return skeleton(seq);
    }

    /**
     * Every role is a pinned presentation.tsv row of its kind (so the facade admits it and the cache is the one the row was
     * pinned against), and every NPC sequence animates its actor's own skeleton.
     */
    static void verify(String key) {
        for (Role r : roles(key).values()) {
            if (!Native950BossPresentation.allows(key, r.presentationKind(), r.id))
                throw new IllegalStateException(key + " visual " + r.name + " (" + r.kind + " " + r.id + ") is not a presentation.tsv " + r.presentationKind() + " row");
            if ("LOCSEQ".equals(r.kind) && !Native950BossPresentation.allows(key, "LOC", r.actor))
                throw new IllegalStateException(key + " visual " + r.name + ": loc " + r.actor + " is not a presentation.tsv LOC row");
            if ("PSEQ".equals(r.kind) && skeleton(r.id) != PLAYER_SKELETON)
                throw new IllegalStateException(key + " visual " + r.name + " " + r.id + " is not a player sequence (skeleton " + skeleton(r.id) + ")");
            if ("SEQ".equals(r.kind)) {
                int own = skeleton(r.id), rig = actorSkeleton(r.actor);
                if (own < 0 || own != rig) throw new IllegalStateException(key + " visual " + r.name + " " + r.id + " animates skeleton " + own + ", not NPC " + r.actor + "'s " + rig);
            }
        }
    }

    // ------------------------------------------------------------------ ;;nxt boss <key>fx (live checks)
    private static final Set<String> REGISTERED = new HashSet<String>();

    static synchronized void registerPreview(final String key) {
        if (!REGISTERED.add(key)) return;
        try { Native950BossDevCommand.register(key + "fx", (p, args) -> preview(key, p, args)); }
        catch (IllegalStateException alreadyRegistered) { /* a second module instance */ }
    }

    static String preview(String key, Player p, String[] args) {
        String cmd = ";;nxt boss " + key + "fx";
        if (args == null || args.length == 0 || "list".equalsIgnoreCase(args[0])) {
            StringBuilder s = new StringBuilder(key).append(" visual roles:");
            for (Role r : roles(key).values()) s.append(' ').append(r.name).append('=').append(r.id).append(r.wired() ? "" : "(unbound)");
            return s.append(". Usage: ").append(cmd).append(" <role> | seq|spot|tile|proj <id>, inside the instance.").toString();
        }
        Native950BossBattle b = Native950BossBattle.ofMember(p);
        if (b == null || b.closed() || !key.equals(b.owner().key())) return "Enter a " + key + " instance first (the effect is scoped to your battle).";
        Role r;
        if (args.length >= 2 && Arrays.asList("seq", "spot", "tile", "proj").contains(args[0].toLowerCase(Locale.ROOT))) {
            int id;
            try { id = Integer.parseInt(args[1].trim()); } catch (NumberFormatException bad) { return "Usage: " + cmd + " " + args[0] + " <id>"; }
            String kind = args[0].toUpperCase(Locale.ROOT);
            r = null;
            for (Role x : roles(key).values()) if (x.id == id && x.kind.equals(kind)) { r = x; break; }
            if (r == null) {
                if (!Native950BossPresentation.allows(key, "TILE".equals(kind) ? "SPOT" : kind, id)) return kind + " " + id + " is not in " + key + "'s presentation.tsv.";
                r = new Role(key, kind.toLowerCase(Locale.ROOT) + " " + id, kind, 0, id, UNBOUND, "raw id preview");
            }
        } else {
            r = roles(key).get(args[0].trim());
            if (r == null) return "No " + key + " visual role \"" + args[0] + "\" (" + cmd + " list).";
        }
        NPC actor = actor(b, r.actor);
        switch (r.kind) {
            case "SEQ": {
                if (actor == null) return r.name + ": no live NPC of " + r.actor + "'s render in your battle to play it on.";
                Native950BossPresentation.animate(actor, r.id, b);
                return "Played SEQ " + r.id + " (" + r.name + ", " + r.grade + ", " + cycles(r.id) + " cycles) on " + actor.getName() + ". Evidence: " + r.evidence;
            }
            case "PSEQ":
                Native950BossPresentation.animate(p, r.id, b);
                return "Played SEQ " + r.id + " (" + r.name + ", " + r.grade + ", " + cycles(r.id) + " cycles) on you. Evidence: " + r.evidence;
            case "SPOT": {
                Entity on = actor != null ? actor : p;
                Native950BossPresentation.graphic(on, r.id, b);
                return "Played SPOT " + r.id + " (" + r.name + ", " + r.grade + ") on " + (on == p ? "you" : actor.getName()) + ". Evidence: " + r.evidence;
            }
            case "TILE":
                Native950BossPresentation.tileGraphic(new WorldTile(p), r.id);
                return "Played SPOT " + r.id + " (" + r.name + ", " + r.grade + ") on your tile. Evidence: " + r.evidence;
            case "PROJ": {
                NPC from = actor != null ? actor : first(b);
                if (from == null) return r.name + ": no live NPC in your battle to launch it from.";
                Native950BossPresentation.projectile(from, p, r.id, landing(mouth(from), new WorldTile(p), 2, START_HEIGHT, END_HEIGHT));
                return "Launched PROJ " + r.id + " (" + r.name + ", " + r.grade + ") from " + from.getName() + " at you (2 ticks). Evidence: " + r.evidence;
            }
            case "HUD": {
                NPC on = first(b);
                if (on == null) return r.name + ": no live NPC in your battle to track.";
                Native950BossHud.track(b, on, r.id);
                return "Tracking " + on.getName() + " on the boss bar with struct " + r.id + " (" + r.name + ", " + r.grade + "). Evidence: " + r.evidence;
            }
            case "BAR": { // BOSSAUTH heart
                NPC on = first(b);
                if (on == null) return r.name + ": no live NPC in your battle to show it on.";
                Native950BossPresentation.bar(on, r.id, 255);
                return "Showed headbar " + r.id + " (" + r.name + ", " + r.grade + ") full over " + on.getName() + ". Evidence: " + r.evidence;
            }
            case "JINGLE": // BOSSAUTH heart
                return Native950BossPresentation.jingle(b, r.id) > 0 ? "Played JINGLE " + r.id + " (" + r.name + ", " + r.grade + ") to your battle. Evidence: " + r.evidence
                    : r.name + ": the jingle " + r.id + " was refused.";
            case "BUFF":
                return Native950BossPresentation.buff(p, r.id, 10) ? "Showed buff struct " + r.id + " (" + r.name + ") on your bar for 10 ticks. Evidence: " + r.evidence
                    : r.name + ": the buff bar refused struct " + r.id + ".";
            case "LOCSEQ": {
                WorldObject o = nearestLoc(p, r.actor);
                if (o == null) return r.name + ": no loc " + r.actor + " within 12 tiles.";
                Native950BossPresentation.locAnim(o, r.id);
                return "Played LOCSEQ " + r.id + " (" + r.name + ", " + r.grade + ") on loc " + r.actor + " at " + o.getX() + "," + o.getY() + ". Evidence: " + r.evidence;
            }
            default: return r.name + ": nothing to preview.";
        }
    }

    /** A live NPC of the battle that shares the actor's render (so hard-mode and mounted forms qualify). */
    private static NPC actor(Native950BossBattle b, int actorId) {
        if (actorId <= 0) return null;
        int render = NPCDefinitions.getNPCDefinitions(actorId).renderEmote;
        for (NPC n : b.npcs()) if (!n.isDead() && !n.hasFinished() && (n.getId() == actorId || NPCDefinitions.getNPCDefinitions(n.getId()).renderEmote == render)) return n;
        return null;
    }
    private static NPC first(Native950BossBattle b) { for (NPC n : b.npcs()) if (!n.isDead() && !n.hasFinished()) return n; return null; }
    private static WorldObject nearestLoc(Player p, int id) {
        WorldObject best = null; int bestD = Integer.MAX_VALUE;
        for (int dx = -12; dx <= 12; dx++) for (int dy = -12; dy <= 12; dy++) {
            WorldTile t = new WorldTile(p.getX() + dx, p.getY() + dy, p.getPlane());
            for (int type = 10; type <= 11; type++) {
                WorldObject o = com.rs.game.World.getObjectWithType(t, type);
                if (o != null && o.getId() == id && Math.max(Math.abs(dx), Math.abs(dy)) < bestD) { best = o; bestD = Math.max(Math.abs(dx), Math.abs(dy)); }
            }
        }
        return best;
    }
}
