package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.GraphicDefinitions;
import com.rs.game.Entity;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Zemouregal & Vorkath presentation (bosses10 visuals pass). Every id the fight emits is a {@code presentation.tsv} row whose
 * note starts with {@code role=<name>;} and carries its cache evidence (render skeleton, animaya clip motion, sound table,
 * allocation block); the scripts ask for roles, never for literal ids. Only facade calls are used ({@code f.animate},
 * {@code f.graphic}, {@code f.projectile}, {@code f.tileGraphic}, {@code Native950BossPresentation}), so the allow-list still
 * admits the ids for this battle's NPCs and participants only.
 *
 * <p>Live check: {@code ;;nxt boss zvvis} lists the roles; {@code ;;nxt boss zvvis <role>} replays one on the live battle;
 * {@code ;;nxt boss zvvis spot <id> [vorkath|zemouregal|me|tile]} shows any listed spot (also the preview-only candidates).
 */
final class Native950BZemouregalVorkathVisuals {
    static final String SUBCOMMAND = "zvvis";
    /** Projectile launch point inside the cast (client cycles) and heights (the facade's default launch height, chest-high landing). */
    static final int LAUNCH_DELAY = 20, START_HEIGHT = 41, END_HEIGHT = 31;
    private static final String ROLE = "role=";
    private static volatile Map<String, Integer> roles;
    private static volatile Map<String, String> kinds;
    private static final Map<Integer, Integer> SPOT_TICKS = new HashMap<Integer, Integer>();

    private Native950BZemouregalVorkathVisuals() { }

    // ------------------------------------------------------------------ roles (presentation.tsv notes)
    static Map<String, Integer> roles() {
        Map<String, Integer> r = roles;
        if (r != null) return r;
        Map<String, Integer> out = new LinkedHashMap<String, Integer>();
        Map<String, String> k = new LinkedHashMap<String, String>();
        for (Map<String, String> row : Native950BossDataTable.load(Native950BZemouregalVorkath.KEY, "presentation.tsv")) {
            String note = row.get("note");
            if (note == null || !note.startsWith(ROLE)) continue;
            int end = note.indexOf(';');
            String role = (end < 0 ? note.substring(ROLE.length()) : note.substring(ROLE.length(), end)).trim();
            if (out.put(role, Native950BossDataTable.integer(row, "id")) != null) throw new IllegalStateException("Duplicate presentation role " + role);
            k.put(role, Native950BossDataTable.required(row, "kind"));
        }
        kinds = Collections.unmodifiableMap(k);
        roles = r = Collections.unmodifiableMap(out);
        return r;
    }
    static int id(String role) { Integer id = roles().get(role); return id == null ? -1 : id; }
    static String kind(String role) { roles(); return kinds.get(role); }

    // ------------------------------------------------------------------ facade shortcuts
    static void animate(Native950BossFight f, String role) { int id = id(role); if (f != null && id >= 0) f.animate(id); }
    static void graphic(Native950BossFight f, Entity on, String role) { int id = id(role); if (f != null && on != null && id >= 0) f.graphic(on, id); }
    static void tile(Native950BossFight f, WorldTile t, String role) { int id = id(role); if (f != null && t != null && id >= 0) f.tileGraphic(t, id); }
    static void tiles(Native950BossFight f, List<WorldTile> ts, String role) { if (ts != null) for (WorldTile t : ts) tile(f, t, role); }

    /** A projectile timed to land {@code landTicks} after launch (never later than the damage tick). Returns its flight in ticks. */
    static int projectile(Native950BossFight f, Entity to, String role, int landTicks) {
        int id = id(role);
        if (f == null || to == null || id < 0) return 0;
        NPC n = f.npc();
        int size = Math.max(1, n.getSize());
        return f.projectile(to, id, geometry(to.getX() - n.getCoordFaceX(size), to.getY() - n.getCoordFaceY(size), landTicks));
    }
    /** Tile to tile (Death Skulls bouncing between players). */
    static int projectile(WorldTile from, WorldTile to, String role, int landTicks) {
        int id = id(role);
        if (from == null || to == null || id < 0) return 0;
        return Native950BossPresentation.projectile(from, to, id, geometry(to.getX() - from.getX(), to.getY() - from.getY(), landTicks));
    }
    /** The facade's flight is {@code delay + distance*30/(speed/10)} client cycles; pick the slowest speed that lands in time. */
    static Native950BossPresentation.Geometry geometry(int dx, int dy, int landTicks) {
        int distance = (int) Math.sqrt((double) dx * dx + (double) dy * dy);
        int budget = Math.max(1, Math.max(1, landTicks) * 30 - LAUNCH_DELAY);
        int per = distance == 0 ? 1 : (distance * 30 + budget - 1) / budget;
        return new Native950BossPresentation.Geometry(START_HEIGHT, END_HEIGHT, LAUNCH_DELAY, per * 10);
    }

    /** The same attack with one more landing consumer (an impact spotanim only on a hit that lands). */
    static Native950BossAttack withLanding(Native950BossAttack a, Consumer<Native950BossFight.Landing> extra) {
        Native950BossAttack.Builder b = Native950BossAttack.of(a.type()).name(a.name()).range(a.minLifePoints(), a.maxLifePoints()).accuracy(a.accuracy())
                .telegraphTicks(a.telegraphTicks()).resolveAt(a.resolve());
        if (a.type() == Native950BossAttack.Type.TYPELESS) b.hardness(a.hardness()); else if (a.dragonfire()) b.dragonfire(a.dragonfireTier()); else b.prayer(a.prayer());
        if (a.accuracyValue() > 0) b.accuracyValue(a.accuracyValue());
        if (a.maxLifePoints() > Native950BossAttack.DISPLAY_MAX) b.oversized();
        for (Consumer<Native950BossFight.Landing> land : a.onLand()) b.onLand(land);
        for (Native950BossAttack.Effect e : a.effects()) {
            if (e.kind == Native950BossAttack.Effect.Kind.STUN) b.stuns(e.value);
            else if (e.kind == Native950BossAttack.Effect.Kind.BIND) b.binds(e.value);
        }
        b.onLand(extra);
        return b.build();
    }
    /** {@code attack} whose landing shows {@code role} on the struck player. */
    static Native950BossAttack impact(Native950BossFight f, Native950BossAttack attack, String role) {
        if (f == null || id(role) < 0) return attack;
        return withLanding(attack, l -> { if (l.target() != null) graphic(f, l.target(), role); });
    }

    /** Length of a listed spotanim's own sequence, in ticks (cache: spot -> sequence -> frame durations). */
    static int spotTicks(String role) {
        int id = id(role);
        if (id < 0 || Cache.STORE == null) return 1;
        synchronized (SPOT_TICKS) {
            Integer known = SPOT_TICKS.get(id);
            if (known != null) return known;
            int ticks = 1;
            try {
                int seq = GraphicDefinitions.getGraphicDefinitions(id).emoteId;
                byte[] raw = seq < 0 ? null : Cache.STORE.getIndexes()[20].getFile(seq >>> 7, seq & 127);
                if (raw != null) {
                    AnimationDefinitions d = AnimationDefinitions.decodeStrict947(seq, raw, null);
                    int cycles = d.modernInt26b;
                    if (d.anIntArray2153 != null) for (int c : d.anIntArray2153) cycles += c;
                    ticks = Math.max(1, (cycles + 29) / 30);
                }
            } catch (RuntimeException unreadable) { ticks = 1; }
            SPOT_TICKS.put(id, ticks);
            return ticks;
        }
    }

    // ------------------------------------------------------------------ live check (;;nxt boss zvvis ...)
    static void registerDevCommand() {
        try { Native950BossDevCommand.register(SUBCOMMAND, Native950BZemouregalVorkathVisuals::devCommand); }
        catch (IllegalStateException alreadyRegistered) { /* the registry built the module again (tests) */ }
    }

    static String devCommand(Player p, String[] args) {
        String usage = "Usage: ;;nxt boss " + SUBCOMMAND + " <role> | spot <id> [vorkath|zemouregal|me|tile]. Roles: " + roles().keySet()
                + ". Sequences of any id: ;;npcanim <seq> Vorkath|Zemouregal.";
        if (args == null || args.length == 0) return usage;
        Native950BZemouregalVorkathFight fight = Native950BZemouregalVorkath.of(p);
        if (fight == null || fight.stage != Native950BZemouregalVorkathFight.Stage.BOSS) return "Start a Zemouregal & Vorkath battle and reach the boss phase first. " + usage;
        Native950BossFight v = fight.vorkath == null || fight.vorkathGone ? null : fight.battle.fight(fight.vorkath);
        Native950BossFight z = fight.zemouregal == null ? null : fight.battle.fight(fight.zemouregal);
        String first = args[0].trim().toLowerCase(Locale.ROOT);
        if ("spot".equals(first)) {
            if (args.length < 2) return usage;
            int id;
            try { id = Integer.parseInt(args[1].trim()); } catch (NumberFormatException bad) { return usage; }
            String where = args.length > 2 ? args[2].trim().toLowerCase(Locale.ROOT) : "me";
            if ("tile".equals(where)) { Native950BossPresentation.tileGraphic(new WorldTile(p), id); return "Spot " + id + " on your tile (refused unless listed in presentation.tsv)."; }
            Entity on = "vorkath".equals(where) ? (v == null ? null : v.npc()) : "zemouregal".equals(where) ? (z == null ? null : z.npc()) : p;
            if (on == null) return "That boss is not in the arena.";
            Native950BossPresentation.graphic(on, id, fight.battle);
            return "Spot " + id + " on " + where + " (refused unless listed in presentation.tsv).";
        }
        String role = first;
        if (id(role) < 0) return "Unknown role \"" + role + "\". " + usage;
        String kind = kind(role);
        if ("SEQ".equals(kind)) {
            Native950BossFight target = role.startsWith("vorkath.") ? v : role.startsWith("zemouregal.") ? z : minion(fight, role);
            if (target == null) return "No live NPC for " + role + ".";
            animate(target, role);
            return "Played " + role + " = sequence " + id(role) + " on " + target.npc().getName() + ".";
        }
        if ("PROJ".equals(kind)) {
            if (z == null) return "Zemouregal is not in the arena.";
            return "Projectile " + role + " = " + id(role) + " (" + projectile(z, p, role, 2) + " ticks).";
        }
        if (role.startsWith("vorkath.") || role.contains("bonespikes")) {
            tile(v != null ? v : z, new WorldTile(p), role);
            return "Tile spot " + role + " = " + id(role) + " on your tile.";
        }
        if (role.endsWith(".impact")) { graphic(z, p, role); return "Spot " + role + " = " + id(role) + " on you."; }
        graphic(z, z == null ? null : z.npc(), role);
        return "Spot " + role + " = " + id(role) + " on Zemouregal.";
    }

    private static Native950BossFight minion(Native950BZemouregalVorkathFight fight, String role) {
        String family = role.substring(0, role.indexOf('.'));
        for (NPC n : fight.battle.npcs()) {
            if (n.isDead() || n.hasFinished() || n.getName() == null) continue;
            String name = n.getName().toLowerCase(Locale.ROOT);
            if (name.contains(family)) return fight.battle.fight(n);
        }
        return null;
    }
}
