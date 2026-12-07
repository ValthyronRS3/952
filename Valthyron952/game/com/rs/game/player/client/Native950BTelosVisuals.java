package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/**
 * BOSSAV av-telos: the presentation of the Telos fight, read from {@code R/bosses/telos/visuals.tsv} (role, kind, id, grade,
 * evidence, preview) plus the retail HUD and buff-bar glue. Every wired id is an allow-listed {@code presentation.tsv} row and
 * goes out only through the facade / {@link Native950BossPresentation} / {@link Native950BossHud}, scoped to the Telos battle.
 *
 * <ul>
 *   <li>HUD: the retail boss bar (interface 1181) with Telos's own boss structs - 21174 in phases 1-4 (400,000 base life points,
 *       phase marks 75/50/25) and 31380 in phase 5 - and, because both structs name interface 1770 in param 8865, the Telos HUD
 *       1770 in the HUD-overlay slot: varbit 32639 = the anima bar / the phase-3 marker (0..100, script 12565; the red end zones are 12564(enrage)), 32640 = phase index (12568 "Phase:
 *       n"), 32626 = enrage (12569 "Enrage: n%").</li>
 *   <li>Buff bar: the stream the player stands in (33652 green, 33653 black, 33654 red), the virus (33655/33656/33657) and
 *       Armour Break 33651 with its stack number (11077 case -> varbit 32623).</li>
 * </ul>
 * {@code ;;nxt boss telosfx <role|list>} (registered here, local development gate) replays one role inside the caller's Telos
 * instance so every INFERRED id can be checked in the live client.
 */
final class Native950BTelosVisuals {
    private Native950BTelosVisuals() { }

    static final String FILE = "visuals.tsv";
    static final String CACHE_PROVEN = "CACHE-PROVEN", INFERRED = "INFERRED", UNBOUND = "UNBOUND";
    static final int HUD_MAIN = 21174, HUD_FINAL = 31380, HUD_OVERLAY = 1770;
    static final int VARBIT_ANIMA = 32639, VARBIT_PHASE = 32640, VARBIT_ENRAGE = 32626, VARBIT_ARMOUR_STACKS = 32623;
    static final int ARMOUR_BREAK = 33651;
    /** Stream / virus colour index (0 green, 1 black, 2 red; P1 green, P2 black, P3 red) -> buff struct. */
    static final int[] STREAM_BUFF = {33652, 33653, 33654}, VIRUS_BUFF = {33655, 33656, 33657};
    /** BOSSAUTH telos: colourblind mode "replaces the green stream with the blue stream and the green virus with the blue virus" (wiki Roots (Telos, the Warden)): buff structs 27829 "Blue stream - ..." and 28853 "A blue virus is affecting you..." (cache names; wiki Infobox Buff ids). The blue stream locs are not identified in the cache (LIMIT). */
    static final int BLUE_STREAM = 27829, BLUE_VIRUS = 28853, PRAYERS_DISABLED = 37423;
    static boolean colourblind(Player p) { return p != null && Native950BTelos.state(p, 2) == 1; }
    static int streamBuff(Player p, int colour) { return colour == 0 && colourblind(p) ? BLUE_STREAM : STREAM_BUFF[colour]; }
    static int virusBuff(Player p, int colour) { return colour == 0 && colourblind(p) ? BLUE_VIRUS : VIRUS_BUFF[colour]; }
    static final String[] COLOUR = {"green", "black", "red"}, BOMB = {"pure", "corrupt", "volcanic"};

    static final class Role {
        final String name, kind, grade, evidence, preview; final int id;
        Role(String name, String kind, int id, String grade, String evidence, String preview) { this.name = name; this.kind = kind; this.id = id; this.grade = grade; this.evidence = evidence; this.preview = preview; }
        boolean wired() { return id >= 0; }
    }
    private static final Map<String, Role> ROLES = load();
    private static Map<String, Role> load() {
        Map<String, Role> out = new LinkedHashMap<>();
        for (Map<String, String> m : Native950BossDataTable.load(Native950BTelos.KEY, FILE)) {
            String name = Native950BossDataTable.required(m, "role"), kind = Native950BossDataTable.required(m, "kind"), grade = Native950BossDataTable.required(m, "grade");
            int id = Native950BossDataTable.integer(m, "id");
            if (!Arrays.asList("SEQ", "SPOT", "PROJ", "LOC", "LOCSEQ").contains(kind)) throw new IllegalArgumentException("Telos visual " + name + ": kind " + kind);
            if (!(CACHE_PROVEN.equals(grade) || INFERRED.equals(grade) || UNBOUND.equals(grade))) throw new IllegalArgumentException("Telos visual " + name + ": grade " + grade);
            if (UNBOUND.equals(grade) != (id < 0)) throw new IllegalArgumentException("Telos visual " + name + ": UNBOUND roles (and only they) carry id -1");
            if (out.put(name, new Role(name, kind, id, grade, Native950BossDataTable.required(m, "evidence"), Native950BossDataTable.required(m, "preview"))) != null)
                throw new IllegalArgumentException("Duplicate Telos visual role " + name);
        }
        return Collections.unmodifiableMap(out);
    }
    static Map<String, Role> roles() { return ROLES; }
    static Role role(String name) { Role r = ROLES.get(name); if (r == null) throw new IllegalArgumentException("Unknown Telos visual role " + name); return r; }
    static int id(String name) { return role(name).id; }

    /** Every wired role is allow-listed; profile-played sequences agree with profiles.tsv; the HUD/buff rows exist. */
    static void verify() {
        for (Role r : ROLES.values()) if (r.wired() && !Native950BossPresentation.allows(Native950BTelos.KEY, r.kind, r.id))
            throw new IllegalStateException("Telos visual " + r.name + " " + r.kind + " " + r.id + " has no presentation.tsv row");
        profile(22891, "attackAnim", "boss.melee"); profile(22891, "deathAnim", "boss.fall");
        profile(22908, "attackAnim", "boss.p5.magic"); profile(22908, "deathAnim", "boss.death.p5");
        for (int golem : new int[]{22905, 22906, 22907, 22918}) { profile(golem, "attackAnim", "golem.attack"); profile(golem, "deathAnim", "golem.death"); }
        for (int s : new int[]{HUD_MAIN, HUD_FINAL}) if (!Native950BossPresentation.allows(Native950BTelos.KEY, "HUD", s)) throw new IllegalStateException("Telos HUD struct " + s + " is not a HUD row");
        if (!Native950BossPresentation.allows(Native950BTelos.KEY, "IFACE", HUD_OVERLAY)) throw new IllegalStateException("Telos HUD 1770 is not an IFACE row");
        for (int v : new int[]{VARBIT_ANIMA, VARBIT_PHASE, VARBIT_ENRAGE, VARBIT_ARMOUR_STACKS}) if (!Native950BossPresentation.allows(Native950BTelos.KEY, "VARBIT", v)) throw new IllegalStateException("Telos varbit " + v + " is not a VARBIT row");
        List<Integer> buffs = new ArrayList<>(); buffs.add(ARMOUR_BREAK); for (int s : STREAM_BUFF) buffs.add(s); for (int s : VIRUS_BUFF) buffs.add(s);
        buffs.add(BLUE_STREAM); buffs.add(BLUE_VIRUS); buffs.add(PRAYERS_DISABLED); // BOSSAUTH telos
        for (int s : buffs) if (!Native950BossPresentation.allows(Native950BTelos.KEY, "BUFF", s) || !Native950BuffBar.driven(s)) throw new IllegalStateException("Telos buff " + s + " is not a driven BUFF row");
    }
    private static void profile(int npc, String column, String roleName) {
        Native950BossProfiles.Row row = Native950BossProfiles.row(Native950BTelos.KEY, npc);
        int value = "deathAnim".equals(column) ? row.deathAnim : row.attackAnim;
        if (value != id(roleName)) throw new IllegalStateException("profiles.tsv " + npc + " " + column + "=" + value + " disagrees with visual " + roleName + "=" + id(roleName));
    }

    // ------------------------------------------------------------------ playing roles through the facade
    static void animate(Native950BossFight f, String name) { int id = id(name); if (f != null && id >= 0) f.animate(id); }
    static void graphic(Native950BossFight f, Entity on, String name) { int id = id(name); if (f != null && on != null && id >= 0) f.graphic(on, id); }
    static void tile(Native950BossFight f, WorldTile t, String name) { int id = id(name); if (f != null && t != null && id >= 0) f.tileGraphic(t, id); }
    static void projectile(Native950BossFight f, Entity to, String name) { int id = id(name); if (f != null && to != null && id >= 0) f.projectile(to, id, Native950BossPresentation.Geometry.DEFAULT); }
    /** Client cycles (20 ms) per server tick. */
    static final int CYCLES = 30;
    /**
     * A projectile from the fighter to {@code to} whose client end time falls inside the tick {@code ticks} after launch - the tick
     * its damage (or effect) lands - leaving the hand at {@code release} cycles (the sequence's release frame) when the flight
     * allows it. The facade's end time is {@code delay + distance * 30 / (speed / 10)}.
     */
    static int projectile(Native950BossFight f, Entity to, int graphic, int ticks, int release) {
        if (f == null || to == null || graphic < 0) return 0;
        NPC from = f.npc(); int size = Math.max(1, from.getSize());
        int dx = to.getX() - from.getCoordFaceX(size), dy = to.getY() - from.getCoordFaceY(size);
        return f.projectile(to, graphic, landing((int) Math.sqrt((double) dx * dx + (double) dy * dy), ticks, release));
    }
    static Native950BossPresentation.Geometry landing(int distance, int ticks, int release) {
        if (ticks < 1) throw new IllegalArgumentException("A projectile needs at least one tick of flight");
        int lo = CYCLES * (ticks - 1) + 1, hi = CYCLES * ticks;
        int delay = Math.max(0, Math.min(release, hi - 1));
        int d = Math.max(0, distance);
        int speed10 = d == 0 ? 1 : Math.max(1, (d * CYCLES + (hi - delay) - 1) / (hi - delay));
        int end = delay + d * CYCLES / speed10;
        if (end < lo) delay += lo - end;
        return new Native950BossPresentation.Geometry(Native950BossPresentation.Geometry.DEFAULT.startHeight, Native950BossPresentation.Geometry.DEFAULT.endHeight, delay, speed10 * 10);
    }
    /** The centre tile of an NPC's footprint (where a map effect over the boss is anchored). */
    static WorldTile centre(NPC n) { int s = Math.max(1, n.getSize()); return new WorldTile(n.getX() + s / 2, n.getY() + s / 2, n.getPlane()); }

    // ------------------------------------------------------------------ HUD and buff bar (per encounter state)
    static final class Hud {
        int anima = -1, phase = -1, enrage = -1, stream = -1, virus = -1, armour = -1;
    }
    /** Telos woke (or the phase-5 form arrived): the retail bar tracks it, the 1770 HUD shows phase/enrage/anima. */
    static void start(Native950BTelosEncounter e) {
        if (e.npc == null || e.fight == null) return;
        Native950BossHud.track(e.battle, e.npc, e.phase == 5 ? HUD_FINAL : HUD_MAIN);
        Hud h = e.hud; if (h != null) h.anima = h.phase = h.enrage = -1;     // a (re)started bar gets every value again
        tick(e);
    }
    /** Once per battle tick and on every phase change: diffs of the HUD varbits and the buff-bar entries. */
    static void tick(Native950BTelosEncounter e) {
        Hud h = e.hud; Player p = e.player;
        if (p == null || h == null || e.complete || !e.awake) return;
        int phaseIndex = Math.max(0, Math.min(4, e.phase - 1));
        if (h.phase != phaseIndex) { h.phase = phaseIndex; Native950BossHud.phase(e.battle, phaseIndex); Native950BossPresentation.var(p, VARBIT_PHASE, phaseIndex, true); }
        int enrage = Math.max(0, Math.min(4000, e.enrage));
        if (h.enrage != enrage) { h.enrage = enrage; Native950BossPresentation.var(p, VARBIT_ENRAGE, enrage, true); }
        // phase 3 replaces the anima bar with the marker bar (wiki Strategies#Phase 3; 1770 draws the marker at varbit 32639 %)
        int anima = Math.max(0, Math.min(100, e.phase == 3 ? e.mechanics.marker : e.mechanics.anima));
        if (h.anima != anima) { h.anima = anima; Native950BossPresentation.var(p, VARBIT_ANIMA, anima, true); }
        int stream = e.mechanics.playerStream;
        if (h.stream != stream) {
            if (h.stream >= 0 && h.stream < 3) Native950BossPresentation.clearBuff(p, streamBuff(p, h.stream));
            if (stream >= 0 && stream < 3) Native950BossPresentation.buff(p, streamBuff(p, stream), 0);
            h.stream = stream;
        }
        int virus = e.mechanics.virus;
        if (h.virus != virus) {
            if (h.virus >= 0 && h.virus < 3) Native950BossPresentation.clearBuff(p, virusBuff(p, h.virus));
            if (virus >= 0 && virus < 3) Native950BossPresentation.buff(p, virusBuff(p, virus), 0);
            h.virus = virus;
        }
    }
    /** Armour Break stacks (Native950BossStatus onChange): the entry's stack number is varbit 32623 (11077 case 33651). */
    static void armourStacks(Player p, int stacks) {
        int v = Math.max(0, Math.min(100, stacks));
        Native950BossPresentation.var(p, VARBIT_ARMOUR_STACKS, v, true);
    }
    /** The kill: the bar and the HUD overlay close (the trove remains). */
    static void finished(Native950BTelosEncounter e) {
        Native950BossHud.untrack(e.battle, e.npc);
        Hud h = e.hud; Player p = e.player;
        if (h == null || p == null) return;
        if (h.stream >= 0 && h.stream < 3) Native950BossPresentation.clearBuff(p, streamBuff(p, h.stream));
        if (h.virus >= 0 && h.virus < 3) Native950BossPresentation.clearBuff(p, virusBuff(p, h.virus));
        h.stream = h.virus = -1;
    }

    // ------------------------------------------------------------------ ;;nxt boss telosfx <role> (live checks)
    private static boolean registered;
    static synchronized void registerPreview() {
        if (registered) return;
        registered = true;
        try { Native950BossDevCommand.register("telosfx", Native950BTelosVisuals::preview); }
        catch (IllegalStateException alreadyRegistered) { /* another module instance registered it */ }
    }
    static String preview(Player p, String[] args) {
        if (args == null || args.length == 0 || "list".equalsIgnoreCase(args[0])) {
            StringBuilder s = new StringBuilder("Telos visual roles:");
            for (Role r : ROLES.values()) if (r.wired() && !"LOC".equals(r.kind)) s.append(' ').append(r.name).append('=').append(r.id);
            return s.append(". Usage: ;;nxt boss telosfx <role> inside a Telos instance (the Telos HUD shows by itself once Telos wakes).").toString();
        }
        Role r = ROLES.get(args[0].trim());
        if (r == null) return "No Telos visual role \"" + args[0] + "\" (;;nxt boss telosfx list).";
        if (!r.wired()) return r.name + " is UNBOUND: " + r.evidence;
        Native950BTelosEncounter e = Native950BTelos.of(p);
        if (e == null || e.fight == null || !e.live()) return "Enter a Telos instance first (the effect is scoped to your battle).";
        Native950BossFight actor = r.name.startsWith("golem.") ? golem(e) : e.fight;
        if (actor == null) return r.name + ": no live anima-golem in your battle to play it on.";
        String where;
        switch (r.kind) {
            case "SEQ":
                if (r.name.startsWith("player.")) { Native950BossPresentation.animate(p, r.id, e.battle); where = "on you"; }
                else { actor.animate(r.id); where = "on " + actor.npc().getName(); }
                break;
            case "SPOT":
                if (r.name.endsWith(".tile") || r.name.startsWith("rocks.") || r.name.startsWith("bomb.orb") || "fall.splash".equals(r.name) || "font.shield".equals(r.name)) { actor.tileGraphic(new WorldTile(p), r.id); where = "on your tile"; }
                else if (r.name.startsWith("boss.") || r.name.startsWith("bomb.charge") || "shockwave.spot".equals(r.name)) { actor.graphic(r.id); where = "on " + actor.npc().getName(); }
                else { actor.graphic(p, r.id); where = "on you"; }
                break;
            case "PROJ": actor.projectile(p, r.id, Native950BossPresentation.Geometry.DEFAULT); where = "from " + actor.npc().getName() + " to you"; break;
            case "LOCSEQ": return r.name + " animates the tendrils loc: trigger it with the grip (it plays when the tendrils release).";
            default: return r.name + " (" + r.kind + ") has no preview.";
        }
        return "Played " + r.kind + " " + r.id + " (" + r.name + ", " + r.grade + ") " + where + ". Evidence: " + r.evidence;
    }
    private static Native950BossFight golem(Native950BTelosEncounter e) {
        for (Native950BTelosMechanics.Add a : e.mechanics.adds) if (!a.dead && a.fight != null) return a.fight;
        return null;
    }
}
