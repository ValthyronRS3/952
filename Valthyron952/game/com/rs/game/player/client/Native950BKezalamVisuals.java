package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.RenderAnimDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/**
 * BOSSES10-VIS kezalam: the presentation roles of Kezalam's fight, read from {@code R/bosses/kezalam/visuals.tsv} (role,
 * kind, id, grade, evidence, live-check command). Sequences, spot animations and the Divine Protection stack varp go out only
 * through the facade ({@link Native950BossFight#animate}, {@link Native950BossFight#tileGraphic},
 * {@link Native950BossPresentation#var}), so they are scoped to the Kezalam battle and each id is an allow-listed
 * {@code presentation.tsv} row; the three Sanctum buffs go through {@link Native950BuffBar}, whose own cache verification
 * covers their structs.
 *
 * <p>Floor telegraphs are one spot animation per square, sent once on the tick the telegraph begins: the chosen spot's own
 * sequence lasts exactly the telegraph-to-damage ticks (60/90/120 cycles = 2/3/4 ticks), so the square fades as the blast lands.
 *
 * <p>{@code ;;nxt boss kezalamfx <role>} (registered here, behind the local development gate) replays one role inside the
 * caller's Kezalam instance, so every INFERRED id can be checked in the live client.
 */
final class Native950BKezalamVisuals {
    private Native950BKezalamVisuals() { }

    static final String KEY = Native950BKezalam.KEY, FILE = "visuals.tsv";
    static final String CACHE_PROVEN = "CACHE-PROVEN", INFERRED = "INFERRED", UNBOUND = "UNBOUND";
    /** Client cycles (20 ms) in one server tick. */
    static final int CYCLES = 30;

    static final class Role {
        final String name, kind, grade, evidence, preview; final int id;
        Role(String name, String kind, int id, String grade, String evidence, String preview) {
            this.name = name; this.kind = kind; this.id = id; this.grade = grade; this.evidence = evidence; this.preview = preview;
        }
        boolean wired() { return id >= 0; }
    }

    private static final Map<String, Role> ROLES = load();

    private static Map<String, Role> load() {
        Map<String, Role> out = new LinkedHashMap<String, Role>();
        for (Map<String, String> m : Native950BossDataTable.load(KEY, FILE)) {
            String name = Native950BossDataTable.required(m, "role"), kind = Native950BossDataTable.required(m, "kind"),
                grade = Native950BossDataTable.required(m, "grade");
            int id = Native950BossDataTable.integer(m, "id");
            if (!Arrays.asList("SEQ", "SPOT", "PROJ", "BUFF", "VARP").contains(kind)) throw new IllegalArgumentException("Kezalam visual " + name + ": kind " + kind);
            if (!(CACHE_PROVEN.equals(grade) || INFERRED.equals(grade) || UNBOUND.equals(grade))) throw new IllegalArgumentException("Kezalam visual " + name + ": grade " + grade);
            if (UNBOUND.equals(grade) != (id < 0)) throw new IllegalArgumentException("Kezalam visual " + name + ": UNBOUND roles (and only they) carry id -1");
            if (out.put(name, new Role(name, kind, id, grade, Native950BossDataTable.required(m, "evidence"), Native950BossDataTable.required(m, "preview"))) != null)
                throw new IllegalArgumentException("Duplicate Kezalam visual role " + name);
        }
        return Collections.unmodifiableMap(out);
    }

    static Map<String, Role> roles() { return ROLES; }
    static Role role(String name) {
        Role r = ROLES.get(name);
        if (r == null) throw new IllegalArgumentException("Unknown Kezalam visual role " + name);
        return r;
    }
    /** The role's id, or -1 when it is UNBOUND. */
    static int id(String name) { return role(name).id; }

    // ------------------------------------------------------------------ cache facts used by the roles
    /** A sequence's length in client cycles: the keyframe-set base (opcode 26) or the sum of its legacy frame delays. */
    static int cycles(int sequence) {
        byte[] raw = Cache.STORE.getIndexes()[20].getFile(sequence >>> 7, sequence & 127);
        if (raw == null) throw new IllegalStateException("Sequence " + sequence + " is absent from the 950 cache");
        AnimationDefinitions s = AnimationDefinitions.decodeStrict947(sequence, raw, null);
        return s.modernInt25 >= 0 ? s.modernInt26b : s.getEmoteClientCycles();
    }
    /** Whole ticks a sequence occupies. */
    static int ticks(int sequence) { return (cycles(sequence) + CYCLES - 1) / CYCLES; }
    /** The skeleton (index-1 frame base) of a keyframe sequence: the u16 after the version byte of its index-56 set; -1 for legacy frames. */
    static int skeleton(int sequence) {
        byte[] raw = Cache.STORE.getIndexes()[20].getFile(sequence >>> 7, sequence & 127);
        AnimationDefinitions s = raw == null ? null : AnimationDefinitions.decodeStrict947(sequence, raw, null);
        if (s == null || s.modernInt25 < 0) return -1;
        byte[] set = Cache.STORE.getIndexes()[56].getFile(s.modernInt25, 0);
        return set == null || set.length < 3 ? -1 : ((set[1] & 255) << 8) | (set[2] & 255);
    }

    /**
     * Every wired role must be allow-listed (presentation.tsv, verified against the cache pins) or a driven buff; Kezalam's
     * sequences must share her stand's skeleton (render 4760 -> 36025 -> skeleton 5194); profile-played sequences must agree
     * with profiles.tsv; the telegraph spots' sequences must last exactly their telegraph ticks.
     */
    static void verify() {
        for (Role r : ROLES.values()) {
            if (!r.wired()) continue;
            if ("BUFF".equals(r.kind)) { if (!Native950BuffBar.driven(r.id)) throw new IllegalStateException("Kezalam buff " + r.name + " struct " + r.id + " is not driven by the buff bar"); continue; }
            if (!Native950BossPresentation.allows(KEY, r.kind, r.id)) throw new IllegalStateException("Kezalam visual " + r.name + " " + r.kind + " " + r.id + " has no presentation.tsv row");
        }
        byte[] render = Cache.STORE.getIndexes()[2].getFile(32, 4760);
        int stand = RenderAnimDefinitions.decodeStrict947(4760, render, null).standAnimation, rig = skeleton(stand);
        if (rig < 0) throw new IllegalStateException("Kezalam's stand " + stand + " is not a keyframe sequence");
        for (Role r : ROLES.values())
            if (r.wired() && "SEQ".equals(r.kind) && r.name.startsWith("boss.") && (skeleton(r.id) != rig || !Native950NpcCombatAnimations.compatibleWithRender(4760, r.id)))
                throw new IllegalStateException("Kezalam visual " + r.name + " " + r.id + " is not on her skeleton " + rig);
        for (Role r : ROLES.values()) {
            if (!r.wired() || !r.name.startsWith("tele.")) continue;
            int wanted = Integer.parseInt(r.name.substring(r.name.lastIndexOf('.') + 1)) * CYCLES;
            int seq = com.rs.cache.loaders.GraphicDefinitions.getGraphicDefinitions(r.id).emoteId;
            if (cycles(seq) != wanted) throw new IllegalStateException("Telegraph " + r.name + " spot " + r.id + " lasts " + cycles(seq) + " cycles, not " + wanted);
        }
        if (id("buff.divine") != 50063 || id("buff.divine.stacks") != 11774) throw new IllegalStateException("Divine Protection is Native950BuffBar.divineProtection's struct 50063 / varp 11774");
        profile(Native950BKezalam.KEZALAM, "deathAnim", "boss.death");
        profile(Native950BKezalam.SCARAB, "deathAnim", "scarab.death");
        profile(Native950BKezalam.SCARAB, "blockAnim", "scarab.block");
        profile(Native950BKezalam.OBELISK_N, "deathAnim", "obelisk.death");
        profile(Native950BKezalam.OBELISK_S, "deathAnim", "obelisk.death");
    }
    private static void profile(int npc, String column, String roleName) {
        Native950BossProfiles.Row row = Native950BossProfiles.row(KEY, npc);
        int value = "deathAnim".equals(column) ? row.deathAnim : row.blockAnim;
        if (value != id(roleName)) throw new IllegalStateException("profiles.tsv " + npc + " " + column + "=" + value + " disagrees with visual " + roleName + "=" + id(roleName));
    }

    // ------------------------------------------------------------------ playing roles through the facade
    static void animate(Native950BossFight f, String name) {
        int id = id(name);
        if (f != null && id >= 0) f.animate(id);
    }
    /** The telegraph spot for a square of {@code size} tiles that lands {@code ticks} after it appears, or -1. */
    static int telegraph(int size, int ticks) {
        Role r = ROLES.get("tele." + size + "." + ticks);
        return r == null ? -1 : r.id;
    }
    /** One telegraph square centred on {@code centre} (world tile); nothing when no spot fits. */
    static void telegraph(Native950BossFight f, WorldTile centre, int size, int ticks) {
        int spot = telegraph(size, ticks);
        if (f != null && centre != null && spot >= 0) f.tileGraphic(centre, spot);
    }

    // ------------------------------------------------------------------ the Sanctum buffs (normal mode)
    static int divineStruct() { return id("buff.divine"); }
    static int resurrectedStruct() { return id("buff.resurrected"); }
    static int sicknessStruct() { return id("buff.sickness"); }
    /**
     * Divine Protection with its stack count (client script 11077 reads varp 11774); gone at zero stacks. The varp goes out
     * with the entry through the buff bar (as Bloodlust's does): the facade's var() route only reaches varps declared in the
     * UI binding table.
     */
    static void divine(Player p, int stacks) {
        if (p == null) return;
        if (divineStruct() >= 0) Native950BuffBar.divineProtection(p, stacks);
    }
    /** Recently Resurrected and Resurrection Sickness restart their countdowns on every revive. */
    static void revived(Player p, int stacks, int immunityTicks, int sicknessTicks) {
        if (p == null) return;
        divine(p, stacks);
        Native950BuffBar.clear(p, resurrectedStruct()); Native950BuffBar.show(p, resurrectedStruct(), immunityTicks);
        Native950BuffBar.clear(p, sicknessStruct()); Native950BuffBar.show(p, sicknessStruct(), sicknessTicks);
    }
    /** Takes an expired countdown off the bar (the client stops at zero; the entry itself is the server's). */
    static void expire(Player p, boolean immune, boolean sick) {
        if (p == null) return;
        if (!immune && Native950BuffBar.shown(p, resurrectedStruct()) >= 0) Native950BuffBar.clear(p, resurrectedStruct());
        if (!sick && Native950BuffBar.shown(p, sicknessStruct()) >= 0) Native950BuffBar.clear(p, sicknessStruct());
    }
    /** Leaving the attempt (rescue, logout, clear): every Sanctum entry comes off the bar. */
    static void clearBuffs(Player p) {
        if (p == null) return;
        if (Native950BuffBar.shown(p, divineStruct()) >= 0) Native950BuffBar.divineProtection(p, 0);
        Native950BuffBar.clear(p, resurrectedStruct()); Native950BuffBar.clear(p, sicknessStruct());
    }

    // ------------------------------------------------------------------ ;;nxt boss kezalamfx <role> (live checks)
    private static boolean registered;
    static synchronized void registerPreview() {
        if (registered) return;
        registered = true;
        try { Native950BossDevCommand.register("kezalamfx", Native950BKezalamVisuals::preview); }
        catch (IllegalStateException alreadyRegistered) { /* a second module instance */ }
    }

    static String preview(Player p, String[] args) {
        if (args == null || args.length == 0 || "list".equalsIgnoreCase(args[0])) {
            StringBuilder s = new StringBuilder("Kezalam visual roles:");
            for (Role r : ROLES.values()) s.append(' ').append(r.name).append('=').append(r.id);
            return s.append(". Usage: ;;nxt boss kezalamfx <role> inside a Kezalam instance.").toString();
        }
        Role r = ROLES.get(args[0].trim());
        if (r == null) return "No Kezalam visual role \"" + args[0] + "\" (;;nxt boss kezalamfx list).";
        if (!r.wired()) return r.name + " is UNBOUND: " + r.evidence;
        Native950BossModule m = Native950BossRegistry.module(KEY);
        Native950BKezalamEncounter e = m instanceof Native950BKezalam ? ((Native950BKezalam) m).encounter(p) : null;
        if (e == null || e.fight == null || e.kezalam == null || e.defeated) return "Enter a Kezalam instance first (the effect is scoped to your battle).";
        switch (r.kind) {
            case "SEQ": {
                Native950BossFight actor = actor(e, r.name);
                if (actor == null) return r.name + ": no live " + r.name.substring(0, r.name.indexOf('.')) + " in your battle to play it on.";
                actor.animate(r.id);
                return "Played SEQ " + r.id + " (" + r.name + ", " + r.grade + ", " + cycles(r.id) + " cycles) on " + actor.npc().getName() + ". Evidence: " + r.evidence;
            }
            case "SPOT": {
                int size = Integer.parseInt(r.name.split("\\.")[1]);
                e.fight.tileGraphic(new WorldTile(p), r.id);
                return "Played the " + size + "-tile telegraph spot " + r.id + " (" + r.grade + ") centred on your tile. Evidence: " + r.evidence;
            }
            case "BUFF": case "VARP":
                if (r.name.startsWith("buff.divine")) {
                    int stacks = Math.max(1, Native950BKezalamSanctum.stacks(p));
                    divine(p, stacks);
                    return "Showed Divine Protection (" + stacks + " stacks) on your buff bar. Evidence: " + r.evidence;
                }
                return r.name + " (" + r.id + ") appears when Divine Protection revives you in normal mode (it leaves when the timer ends). Evidence: " + r.evidence;
            default:
                return r.name + ": nothing to preview.";
        }
    }
    private static Native950BossFight actor(Native950BKezalamEncounter e, String role) {
        if (role.startsWith("boss.")) return e.fight;
        int lo = role.startsWith("scarab.") ? Native950BKezalam.SCARAB : Native950BKezalam.OBELISK_N;
        int hi = role.startsWith("scarab.") ? Native950BKezalam.SCARAB : Native950BKezalam.OBELISK_S;
        for (NPC n : e.battle.npcs())
            if (n.getId() >= lo && n.getId() <= hi && !n.isDead() && !n.hasFinished()) { Native950BossFight f = e.battle.fight(n); if (f != null) return f; }
        return null;
    }
}
