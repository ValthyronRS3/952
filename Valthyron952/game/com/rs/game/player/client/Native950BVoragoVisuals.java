package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.RenderAnimDefinitions;
import com.rs.game.Entity;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;

/**
 * Vorago's presentation (BOSS AV pass, av-vorago, 28 Sep 2026): every role of {@code vorago/fx.properties} bound to a
 * 950 id, the flight geometry that makes each projectile land on its damage tick, the cache checks that keep every bound
 * sequence on its actor's own skeleton, and the {@code ;;nxt boss voragofx} live-check previews.
 *
 * <p>Evidence per id: the fx.properties comments, presentation.tsv rows and status/av-vorago-report.md. The first-pass
 * encounter already queued a handful of these ids; what made the fight look bare was (1) profiles.tsv giving Vorago the
 * player-skeleton sequence 20338 as his block animation, which every damaging hit played over his own attack sequences,
 * (2) the launch/impact/phase visuals never being queued and (3) projectiles landing seconds before their damage.
 */
final class Native950BVoragoVisuals {
    static final String KEY = Native950BVorago.KEY;
    /** fx.properties: presentation role -> 950 id (-1 sends nothing), plus the projectile geometry numbers. */
    static final Properties FX = new Properties();
    static {
        try (InputStream in = Native950BVoragoVisuals.class.getResourceAsStream(Native950BossDataTable.path(KEY, "fx.properties"))) {
            if (in != null) FX.load(in);
        } catch (IOException e) { throw new IllegalStateException(e); }
    }
    static int fx(String role) { return Integer.parseInt(FX.getProperty(role, "-1").trim()); }

    /** Skeletons (frame bases) of the actors: Vorago, Scopulus/Vitalis, the player body the stone clones copy. */
    static final int VORAGO_SKELETON = 3855, ADD_SKELETON = 3856, PLAYER_SKELETON = 0;
    static final int VORAGO_RENDER = 2871, FACE_RENDER = 2875, SCOPULUS_RENDER = 2872, VITALIS_RENDER = 2873;

    static final List<String> VORAGO_SEQ = Arrays.asList("melee", "magic", "explosive", "destroyTank", "targetLink", "jump", "land",
            "ceiling", "vitalis", "charge", "blast", "bringDown", "pulledDown", "getUp", "jumpedOn", "maulDeath", "hardMaul",
            "theEnd", "theEndSlam", "theEndLeftArm", "theEndLeftHold", "theEndRightArm", "theEndRightHold", "theEndRelease", "faceTalk");
    static final List<String> PLAYER_SEQ = Arrays.asList("knockback", "fall", "fallLand", "jumpOn", "maul", "hardMaulPlayer",
            "bringDown0", "bringDown1", "bringDown2", "bringDown3", "bringDown4", "bringDown5", "letGo", "cheer"); // BOSSAUTH vorago: cheer
    static final List<String> ADD_SEQ = Arrays.asList("scopulusEnrage", "vitalisSpawn", "cloneSpawn", "scopulusRise");
    static final List<String> ADD_GFX = Arrays.asList("scopulusRiseGfx");
    static final List<String> SELF_GFX = Arrays.asList("magicLaunch", "explosiveLaunch", "destroyTankGfx", "targetLinkGfx", "jumpGfx",
            "landGfx", "ceilingGfx", "vitalisLaunch", "greenLaunch", "blastGfx", "gravityImpact", "jumpedOnGfx", "deathGfx");
    static final List<String> PLAYER_GFX = Arrays.asList("magicImpact", "explosiveImpact", "greenImpact", "vitalisImpact", "linkedGfx", "maulGfx");
    static final List<String> TILE_GFX = Arrays.asList("ceilingShadow", "jumpShadow", "explosion", "edgeFall");
    static final List<String> PROJECTILES = Arrays.asList("magicProjectile", "explosiveProjectile", "greenProjectile", "purpleProjectile",
            "vitalisProjectile", "gravityProjectile");
    static final List<String> LOCS = Arrays.asList("crackCentre", "crackEdge", "crackCorner", "fallingRock");

    final Native950BVoragoEncounter e;
    Native950BVoragoVisuals(Native950BVoragoEncounter e) { this.e = e; }

    boolean shows() { return e.fight != null && e.npc != null && !e.battle.closed(); }
    /** A Vorago sequence (the fight's own NPC). */
    void anim(String role) { int id = fx(role); if (id >= 0 && shows()) e.fight.animate(id); }
    /** A spot animation on Vorago. */
    void gfx(String role) { int id = fx(role); if (id >= 0 && shows()) e.fight.graphic(id); }
    /** A spot animation on a participant or an add of this battle. */
    void gfxOn(Entity on, String role) { int id = fx(role); if (id >= 0 && on != null && !e.battle.closed()) Native950BossPresentation.graphic(on, id, e.battle); }
    /** A player sequence on a participant of this battle. */
    void playerAnim(Player p, String role) { int id = fx(role); if (id >= 0 && p != null && !e.battle.closed()) Native950BossPresentation.animate(p, id, e.battle); }
    /** A sequence on one of the battle's adds (Scopulus, Vitalis, stone clones). */
    void addAnim(Native950BossFight add, String role) { int id = fx(role); if (id >= 0 && add != null && !e.battle.closed()) add.animate(id); }
    /** A tile graphic (MAP_ANIM) on an instance tile. */
    void tile(WorldTile t, String role) { int id = fx(role); if (id >= 0 && t != null && !e.battle.closed()) Native950BossPresentation.tileGraphic(t, id); }
    /** The centre of Vorago's 5x5 body (the face coordinate projectiles leave from). */
    WorldTile centre() { NPC n = e.npc; int size = Math.max(1, n.getSize()); return new WorldTile(n.getCoordFaceX(size), n.getCoordFaceY(size), n.getPlane()); }
    /** A projectile from Vorago's centre that lands on {@code to} exactly {@code ticks} ticks from now. */
    void shoot(String role, WorldTile to, int ticks, String heights) { if (shows() && to != null) shootFrom(centre(), role, to, ticks, heights); }
    /** A projectile between two instance tiles (green bomb bounces, gravity field) landing {@code ticks} ticks from now. */
    void shootFrom(WorldTile from, String role, WorldTile to, int ticks, String heights) {
        int id = fx(role);
        if (id < 0 || from == null || to == null || e.battle.closed()) return;
        Native950BossPresentation.projectile(from, new WorldTile(to), id, landing(from, to, ticks, fx(heights + "StartHeight"), fx(heights + "EndHeight"), fx("launchDelay")));
    }
    /**
     * Geometry that lands exactly {@code ticks} ticks after the tick it is sent (the hit's damage tick), with the
     * presentation's own duration formula {@code launchDelay + distance*30/(speed/10)} on the same floored Euclidean
     * distance. The shot leaves after at least {@code minDelay} cycles (the launch spot) and is in the air for the rest.
     */
    static Native950BossPresentation.Geometry landing(WorldTile from, WorldTile to, int ticks, int startHeight, int endHeight, int minDelay) {
        int dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), distance = (int) Math.sqrt((double) dx * dx + (double) dy * dy);
        int total = Math.max(1, ticks) * 30;
        if (distance < 1) return new Native950BossPresentation.Geometry(startHeight, endHeight, total, 10);
        int wanted = Math.max(1, total - Math.max(0, minDelay));
        int perTile = Math.max(1, (distance * 30 + wanted - 1) / wanted);
        int flight = distance * 30 / perTile;
        return new Native950BossPresentation.Geometry(startHeight, endHeight, total - flight, perTile * 10);
    }
    /** One of Vorago's floor objects whose own loc sequence is the visual (floor crack, falling rock). */
    Native950BossObjects.Handle loc(String role, int type, int rotation, WorldTile source, int lifetimeTicks) {
        int id = fx(role);
        if (id < 0 || e.battle.closed()) return null;
        return e.battle.placeObject(id, type, rotation, source, lifetimeTicks);
    }

    // ------------------------------------------------------------------ UI: the retail "Bring him down!" bar

    /**
     * Interface 1413 (component 4 "Bring him down!"): its onLoad/onTimer scripts 7726/7727 read varc 2770 (the 950 script
     * var reference 0x020AD200 = domain 2 client var, id 2770) and scale 0..200 onto a 445-pixel bar. It mounts in the
     * HUD Overlays slot through the foundation's IFACE rows (Native950BossPresentation.overlay).
     */
    static final int BRING_DOWN_IFACE = 1413, BRING_DOWN_VARC = 2770, BRING_DOWN_FULL = 200;
    static final String BRING_DOWN_SCRIPT_LOAD = "deda5300579e4b261dd8632f314c4d5a91c0c4160ca3ad8cd9e5fab72faded1a",
            BRING_DOWN_SCRIPT_TIMER = "0e66efe3d598a7cc47a5b652af8444d81c7ce3d5ab0d438dfa243c5acad6d176";
    void openBringDown(Player p) { if (bringDownBar(p, 0)) Native950BossPresentation.overlay(p, BRING_DOWN_IFACE, true); }
    void closeBringDown(Player p) { if (p != null) Native950BossPresentation.overlay(p, BRING_DOWN_IFACE, false); }
    /** The shared progress, 0..200, on one member's client (varc 2770). */
    boolean bringDownBar(Player p, int progress) {
        if (p == null || e.battle.closed() || !e.accepted.contains(p) || !p.isNative950() || !Native950PacketDispatcher.isTransportAttached(p.getRealChannel())) return false;
        p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.varc(BRING_DOWN_VARC, Math.max(0, Math.min(BRING_DOWN_FULL, progress))));
        return true;
    }

    // ------------------------------------------------------------------ cache checks (verifyCacheBindings)

    /** The skeleton a sequence animates: legacy frames (index 48, bytes 1-2 of the first frame) or animaya (index 56). */
    static int skeleton(int sequence) {
        byte[] raw = Cache.STORE.getIndexes()[20].getFile(sequence >>> 7, sequence & 127);
        if (raw == null) return -1;
        AnimationDefinitions d = AnimationDefinitions.decodeStrict947(sequence, raw, null);
        if (d.anIntArray2153 != null && d.anIntArray2153.length > 0 && d.anIntArray2139 != null && d.anIntArray2139.length > 0) {
            int frame = d.anIntArray2139[0];
            byte[] f = Cache.STORE.getIndexes()[48].getFile(frame >>> 16, frame & 0xffff);
            return f == null || f.length < 3 ? -1 : ((f[1] & 255) << 8) | (f[2] & 255);
        }
        if (d.modernInt25 >= 0) {
            byte[] k = Cache.STORE.getIndexes()[56].getFile(d.modernInt25, 0);
            return k == null || k.length < 3 ? -1 : ((k[1] & 255) << 8) | (k[2] & 255);
        }
        return -1;
    }
    static int standOf(int render) {
        return RenderAnimDefinitions.decodeStrict947(render, Cache.STORE.getIndexes()[2].getFile(32, render), null).standAnimation;
    }
    /** Client cycles of a sequence (frame delays), or -1. */
    static int cycles(int sequence) {
        byte[] raw = Cache.STORE.getIndexes()[20].getFile(sequence >>> 7, sequence & 127);
        if (raw == null) return -1;
        AnimationDefinitions d = AnimationDefinitions.decodeStrict947(sequence, raw, null);
        int c = d.modernInt26b;
        if (d.anIntArray2153 != null) for (int x : d.anIntArray2153) c += x;
        return c;
    }
    static String kind(String role) {
        if (VORAGO_SEQ.contains(role) || PLAYER_SEQ.contains(role) || ADD_SEQ.contains(role)) return "SEQ";
        if (SELF_GFX.contains(role) || PLAYER_GFX.contains(role) || TILE_GFX.contains(role) || ADD_GFX.contains(role)) return "SPOT";
        if (PROJECTILES.contains(role)) return "PROJ";
        if (LOCS.contains(role)) return "LOC";
        return null;
    }
    /**
     * Every bound role is a presentation.tsv row of its kind; every sequence runs on its actor's skeleton; every Vorago
     * form's profile sequences are Vorago's own (the first pass's player-skeleton block animation 20338 fails here).
     */
    static void verify() {
        int vorago = skeleton(standOf(VORAGO_RENDER)), face = skeleton(standOf(FACE_RENDER)), scopulus = skeleton(standOf(SCOPULUS_RENDER)),
                vitalis = skeleton(standOf(VITALIS_RENDER));
        if (vorago != VORAGO_SKELETON || face != VORAGO_SKELETON || scopulus != ADD_SKELETON || vitalis != ADD_SKELETON)
            throw new IllegalStateException("Vorago fx skeletons changed: " + vorago + "/" + face + "/" + scopulus + "/" + vitalis);
        for (String role : FX.stringPropertyNames()) {
            int id = fx(role);
            if (id < 0 || role.endsWith("Height") || "launchDelay".equals(role)) continue;
            String kind = kind(role);
            if (kind == null) throw new IllegalStateException("Vorago fx role without a kind: " + role);
            if (!Native950BossPresentation.allows(KEY, kind, id)) throw new IllegalStateException("Vorago fx " + role + "=" + id + " is not a presentation.tsv " + kind + " row");
            int want = VORAGO_SEQ.contains(role) ? VORAGO_SKELETON : PLAYER_SEQ.contains(role) || "cloneSpawn".equals(role) ? PLAYER_SKELETON
                    : ADD_SEQ.contains(role) ? ADD_SKELETON : -2;
            if (want != -2 && skeleton(id) != want) throw new IllegalStateException("Vorago fx " + role + "=" + id + " is not on its actor's skeleton " + want + " (" + skeleton(id) + ")");
        }
        for (int form : new int[]{17182, 17183, 17184, 14416}) {
            Native950BossProfiles.Row r = Native950BossProfiles.row(KEY, form);
            for (int seq : new int[]{r.attackAnim, r.blockAnim, r.deathAnim})
                if (seq >= 0 && skeleton(seq) != VORAGO_SKELETON) throw new IllegalStateException("Vorago " + form + " profile sequence " + seq + " is not on Vorago's skeleton");
        }
        for (int add : new int[]{17185, 17157}) {
            Native950BossProfiles.Row r = Native950BossProfiles.row(KEY, add);
            for (int seq : new int[]{r.attackAnim, r.blockAnim, r.deathAnim})
                if (seq >= 0 && skeleton(seq) != ADD_SKELETON) throw new IllegalStateException("Vorago add " + add + " profile sequence " + seq + " is not on its skeleton");
        }
        // UI: the bar interface and the two scripts that read varc 2770 are unchanged
        com.rs.cache.loaders.IComponentDefinitions[] bar = com.rs.cache.loaders.IComponentDefinitions.getInterface(BRING_DOWN_IFACE);
        if (bar == null || bar.length < 5 || bar[4] == null || !"Bring him down!".equals(bar[4].text) || bar[4].onLoadHook == null || bar[4].onTimerHook == null
                || !Integer.valueOf(7726).equals(bar[4].onLoadHook[0]) || !Integer.valueOf(7727).equals(bar[4].onTimerHook[0])
                || !BRING_DOWN_SCRIPT_LOAD.equals(Native950QuestPinFile.sha(Native950QuestPinFile.raw("12.7726.0")))
                || !BRING_DOWN_SCRIPT_TIMER.equals(Native950QuestPinFile.sha(Native950QuestPinFile.raw("12.7727.0")))
                || !Native950BossPresentation.allows(KEY, "IFACE", BRING_DOWN_IFACE))
            throw new IllegalStateException("Vorago's Bring him down! bar (interface 1413, scripts 7726/7727, varc 2770) changed");
        // TIME: the maul death keeps Vorago until its sequence ends; the ceiling shadow lasts exactly the falling rock's fall.
        if (cycles(fx("maulDeath")) < 600 || cycles(3522) < 0) throw new IllegalStateException("Vorago death timing changed");
    }
    /** Ticks a sequence plays (rounded up), for keeping an actor until its animation ends. */
    static int ticksOf(String role) { int c = cycles(fx(role)); return c <= 0 ? 1 : (c + 29) / 30; }

    // ------------------------------------------------------------------ live-check previews (;;nxt boss voragofx)

    static void register() {
        try { Native950BossDevCommand.register("voragofx", Native950BVoragoVisuals::command); }
        catch (IllegalStateException alreadyRegistered) { }
    }
    static final String USAGE = "Usage: ;;nxt boss voragofx <role> | list | seq <id> | spot <id> | clear";
    /** {@code ;;nxt boss voragofx <role>|list|seq <id>|spot <id>|clear}: plays one fx.properties role (visual only). */
    static String command(Player p, String[] args) {
        if (args == null || args.length == 0 || "list".equalsIgnoreCase(args[0].trim())) {
            TreeSet<String> roles = new TreeSet<String>();
            for (String r : FX.stringPropertyNames()) if (kind(r) != null) roles.add(r);
            return "Vorago fx roles: " + roles + ". " + USAGE;
        }
        Native950BossModule m = Native950BossRegistry.module(KEY);
        Native950BVoragoEncounter e = m instanceof Native950BVorago ? ((Native950BVorago) m).encounter(p) : null;
        if (e == null) return "Enter a Vorago encounter first (;;nxt boss vorago tp, then the Cave entrance).";
        String first = args[0].trim().toLowerCase(Locale.ROOT);
        if (("seq".equals(first) || "spot".equals(first)) && args.length > 1) {
            try { return e.fx.previewRaw(p, "seq".equals(first), Integer.parseInt(args[1].trim())); }
            catch (NumberFormatException bad) { return "The id must be an integer."; }
        }
        return e.fx.preview(p, args[0].trim());
    }
    String preview(Player p, String role) {
        if ("clear".equals(role)) { if (shows()) e.fight.graphic(-1); return "Cleared Vorago's first spot slot."; }
        String kind = kind(role);
        int id = fx(role);
        if (kind == null || id < 0) return "Unknown or unbound role \"" + role + "\". Try ;;nxt boss voragofx list";
        if ("faceTalk".equals(role)) { if (e.face == null) return "No lobby face."; Native950BossPresentation.animate(e.face, id, e.battle); return "Played faceTalk = " + id + " on the lobby face."; }
        if (PLAYER_SEQ.contains(role)) { playerAnim(p, role); return "Played " + role + " = " + id + " on you."; }
        if (PLAYER_GFX.contains(role)) { gfxOn(p, role); return "Played " + role + " = " + id + " on you."; }
        if (TILE_GFX.contains(role)) { tile(new WorldTile(p), role); return "Played " + role + " = " + id + " on your tile."; }
        if (LOCS.contains(role)) {
            WorldTile s = e.source(p);
            try { loc(role, 10, 0, new WorldTile(s.getX() + 1, s.getY() + 1, s.getPlane()), 10); }
            catch (RuntimeException outside) { return "Cannot place " + role + " here: " + outside.getMessage(); }
            return "Placed " + role + " = " + id + " next to you for 10 ticks.";
        }
        if (ADD_SEQ.contains(role)) {
            int want = "scopulusEnrage".equals(role) || "scopulusRise".equals(role) ? 17185 : "vitalisSpawn".equals(role) ? 17157 : -1;
            for (Native950BVoragoMechanics.Add a : e.mechanics.adds)
                if (!a.dead && a.fight != null && (want < 0 ? a.id >= 17158 && a.id <= 17160 : a.id == want)) { addAnim(a.fight, role); return "Played " + role + " = " + id + " on " + a.npc.getName() + "."; }
            return "No live " + (want == 17185 ? "Scopulus" : want == 17157 ? "Vitalis" : "stone clone") + " in this encounter.";
        }
        if (ADD_GFX.contains(role)) {
            for (Native950BVoragoMechanics.Add a : e.mechanics.adds) if (!a.dead && a.fight != null && a.id == 17185) { gfxOn(a.npc, role); return "Played " + role + " = " + id + " on " + a.npc.getName() + "."; }
            return "No live Scopulus in this encounter.";
        }
        if (!shows()) return "No live Vorago in your encounter (challenge him first).";
        if (VORAGO_SEQ.contains(role)) { e.fight.animate(id); return "Played " + role + " = " + id + " on Vorago."; }
        if (SELF_GFX.contains(role)) { gfx(role); return "Played " + role + " = " + id + " on Vorago."; }
        if (PROJECTILES.contains(role)) {
            String h = role.startsWith("magic") ? "magic" : role.startsWith("explosive") ? "explosive" : role.startsWith("green") ? "green"
                    : role.startsWith("purple") ? "purple" : role.startsWith("vitalis") ? "vitalis" : "gravity";
            shoot(role, new WorldTile(p), 3, h);
            return "Fired " + role + " = " + id + " at your tile (lands in 3 ticks).";
        }
        return USAGE;
    }
    /** A raw allow-listed id (presentation.tsv), for checking the UNBOUND candidates live. */
    String previewRaw(Player p, boolean sequence, int id) {
        if (!Native950BossPresentation.allows(KEY, sequence ? "SEQ" : "SPOT", id)) return (sequence ? "Sequence " : "Spot animation ") + id + " is not a Vorago presentation.tsv row.";
        int skeleton = sequence ? skeleton(id) : -1;
        if (sequence && skeleton == PLAYER_SKELETON) { Native950BossPresentation.animate(p, id, e.battle); return "Played player sequence " + id + " on you."; }
        if (!shows()) return "No live Vorago in your encounter (challenge him first).";
        if (sequence) {
            if (skeleton == ADD_SKELETON) {
                for (Native950BVoragoMechanics.Add a : e.mechanics.adds) if (!a.dead && a.fight != null && (a.id == 17185 || a.id == 17157)) { a.fight.animate(id); return "Played sequence " + id + " on " + a.npc.getName() + "."; }
                return "Sequence " + id + " is on the Scopulus/Vitalis skeleton; no live Scopulus or Vitalis.";
            }
            e.fight.animate(id);
            return "Played sequence " + id + " on Vorago.";
        }
        e.fight.graphic(id);
        return "Played spot animation " + id + " on Vorago.";
    }
    static Map<String, Integer> refusals(Native950BossBattle b) { return Native950BossPresentation.refusalReasons(b); }
}
