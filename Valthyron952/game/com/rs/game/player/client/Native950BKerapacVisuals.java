package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.GraphicDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.RenderAnimDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import java.util.*;

/**
 * Kerapac, the bound - what the fight looks like (BOSSES10 visuals pass, module 146). Every id below is a 950 cache id with
 * a grade; the evidence trail is {@code temp/bosses10/status/v-kerapac-report.md} and the rows of
 * {@code resources/native950/bosses/kerapac/presentation.tsv}. All effects go through the boss presentation facade, so an id
 * that is not a presentation row is refused on the wire.
 *
 * <p><b>CACHE-PROVEN</b> (the revision names the id for this boss and role): Kerapac's Beasts struct 45455 (instance struct
 * 45397 p4829; its p1347 is NPC 28069) carries p4831 = enum 16425, whose values are the ability-guide structs 45410-45417;
 * their ANIMATION-typed (ScriptVarType 6) params 4835/4836 name the Shatter (45412: 34198), Jumping slam (45413: 34193),
 * Lightning strike (45414: 34197) and Hard Mode - Overcharge (45415: 34201 for Kerapac and 34218 for its effect) sequences.
 * Spot animation 7497 is the only spot animation in the cache whose sequence is 34218.
 *
 * <p><b>INFERRED</b> (wired; each is in the live-check table): every sequence below is on Kerapac's own skeleton (the
 * index-56 animaya clip of each sequence names skeleton 5007, the same as the stand/walk of his render 4538 - checked by
 * {@link #verify()}) and inside his contiguous sequence block 34184-34201; roles come from duration, the sound effects the
 * sequences carry and the twin sequences made at the same time for the Nodon dragonkin (34224-34238).
 */
final class Native950BKerapacVisuals {
    private Native950BKerapacVisuals() { }

    /** Render 4538 (Kerapac, both echoes): stand 34184, walk 34185; skeleton (index 1 base) 5007. */
    static final int RENDER = 4538, SKELETON = 5007;

    // ---- CACHE-PROVEN (Beasts ability guide, typed ANIMATION params)
    static final int SEQ_SHATTER = 34198, SEQ_SLAM = 34193, SEQ_LIGHTNING = 34197, SEQ_OVERCHARGE = 34201;
    /** Struct 45415 p4836: the overcharge effect's own sequence; spot 7497 (model 123002) is its only carrier. */
    static final int SEQ_OVERCHARGE_EFFECT = 34218, SPOT_OVERCHARGE = 7497;

    // ---- INFERRED
    /** 90 frames (3 ticks); carries Kerapac's cast sounds 50640/50512 and the Shatter's staff sounds 10653/26211/26209. */
    static final int SEQ_AUTO = 34192;
    /** 360 frames (12 ticks); the walk cycle's wing sounds (10692/10664/10724) then landing footfalls - the leap into the arena. */
    static final int SEQ_ENTRANCE = 34186;
    /** 150 frames (5 ticks); twin of the Nodon dragonkin's 34230; dragonkin death sounds 48300/48301, then the collapse. */
    static final int SEQ_DEATH = 34189;
    /** 360 frames (12 ticks); the time sounds 49596/49597 also used by the Shatter's draw-back - communing with the Needle. */
    static final int SEQ_TRANSITION = 34199;
    /** 240 frames (8 ticks); a Needle sound (49596) then the lightning family (4978x) - taking up the Staff of Armadyl. */
    static final int SEQ_ENRAGE = 34200;
    /** 90 frames (3 ticks); twin of the Nodon melee swing 34231 (a step and a heavy footfall) - the rooted strikes. */
    static final int SEQ_ROOT_STRIKE = 34190;
    /** Model 123012 (bright flash, 2 tiles, drawn x300 = ~5 tiles, one 15-cycle frame): the slam's 7x7 impact. */
    static final int SPOT_SLAM_IMPACT = 7487;
    /**
     * The Lightning Strike wall. NPC 28071 is unnamed, has no options and is allocated inside Kerapac's own NPC block (28068
     * bound Kerapac .. 28077), with model 123005 (a 2-tile lightning bolt) and render 4574 whose only sequence is the looping
     * 34222 - the moving lightning hazard. The framework cannot place an unnamed NPC (the diagnostic creator refuses a
     * nameless definition), so the wall is drawn with spot 7500, which is exactly that model and that sequence (scale 250).
     */
    static final int NPC_LIGHTNING_BOLT = 28071, SPOT_LIGHTNING_BOLT = 7500, BOLT_MODEL = 123005, BOLT_RENDER = 4574;
    /** One bolt every {@code BOLT_SPACING} tiles along the front leaves the "visual gaps" the wiki warns about. */
    static final int BOLT_SPACING = 3;

    static final int BEASTS_STRUCT = 45455, PARAM_BEASTS_NPC = 1347, PARAM_GUIDE_ENUM = 4831, PARAM_GUIDE_NAME = 4832,
            PARAM_GUIDE_ANIM = 4835, PARAM_GUIDE_ANIM2 = 4836;

    // ---- BOSSAUTH fronts: voice-overs (VORBIS_SPEECH_SOUND, index-14 archives). Evidence (c): each wiki File page carries
    // {{Voice license|Kerapac|id=N}}; Transcript:Nodon Front 36867275 "Kerapac battle" names the take that plays in game (the
    // others are marked cache-only). Revids of the File pages are in presentation.tsv.
    static final int VOICE_START = 50460, VOICE_DEVOTION = 50491, VOICE_SHATTER = 50455, VOICE_PLACE = 50438, VOICE_BREAK = 50486,
            VOICE_LIGHTNING = 50476, VOICE_CONTROL = 50461, VOICE_SPLIT = 50468, VOICE_CONTAIN = 50440, VOICE_NEEDLE = 50449,
            VOICE_FRACTURED = 50457, VOICE_DIE = 50463, VOICE_INEVITABLE = 50456, VOICE_FREE = 50472;
    /** Both takes of these two lines are listed as in-game (no cache-only mark): one is picked per line. */
    static final int[] VOICE_PITIFUL = {50465, 50466}, VOICE_TIMELINE = {50493, 50494};
    /** Every voice id this boss plays (SOUND rows of presentation.tsv, pinned). */
    static int[] voices() {
        return new int[]{VOICE_START, VOICE_DEVOTION, VOICE_SHATTER, VOICE_PLACE, VOICE_BREAK, VOICE_LIGHTNING, VOICE_CONTROL, VOICE_SPLIT,
                VOICE_CONTAIN, VOICE_NEEDLE, VOICE_FRACTURED, VOICE_DIE, VOICE_INEVITABLE, VOICE_FREE, VOICE_PITIFUL[0], VOICE_PITIFUL[1],
                VOICE_TIMELINE[0], VOICE_TIMELINE[1]};
    }
    /** BOSSAUTH fronts: Warp Time's own buff-bar entry (struct 45399, 2794 "Warp Time: Takes a snapshot ...", 8112 countdown). */
    static final int BUFF_WARP_TIME = 45399;
    /** Transcript:Nodon Front colours: the speaker label #DEC510, the line #99FF99 ("seen as both chat and overhead message"). */
    static String chat(String text) { return "<col=dec510>Kerapac:</col> <col=99ff99>" + text + "</col>"; }

    /** Every sequence the fight plays on Kerapac or an echo (all must be on skeleton 5007). */
    static int[] npcSequences() {
        return new int[]{SEQ_SHATTER, SEQ_SLAM, SEQ_LIGHTNING, SEQ_OVERCHARGE, SEQ_AUTO, SEQ_ENTRANCE, SEQ_DEATH, SEQ_TRANSITION, SEQ_ENRAGE, SEQ_ROOT_STRIKE};
    }

    // ------------------------------------------------------------------ facade helpers

    /** These sequence bytes are pinned by this boss; they are not members of the generic NPC-auto catalogue. */
    static int sequenceTicks(int sequence) {
        byte[] raw = Cache.STORE.getIndexes()[20].getFile(sequence >>> 7, sequence & 127);
        if (raw == null) throw new IllegalStateException("Missing Kerapac sequence " + sequence);
        AnimationDefinitions d = AnimationDefinitions.decodeStrict947(sequence, raw, null);
        int cycles = d.modernInt26b;
        if (d.anIntArray2153 != null) for (int frame : d.anIntArray2153) cycles += frame;
        if (cycles <= 0) throw new IllegalStateException("Kerapac sequence has no duration: " + sequence);
        return (cycles + 29) / 30;
    }

    static void animate(Native950BossBattle b, NPC npc, int sequence) {
        if (b == null || npc == null || npc.hasFinished() || Native950BossBattle.of(npc) != b) return;
        Native950BossPresentation.animate(npc, sequence, b);
    }
    static void graphic(Native950BossBattle b, NPC npc, int spot) {
        if (b == null || npc == null || npc.hasFinished() || Native950BossBattle.of(npc) != b) return;
        Native950BossPresentation.graphic(npc, spot, b);
    }

    // ------------------------------------------------------------------ cache self-check (module verifyCacheBindings)

    /**
     * Re-derives the CACHE-PROVEN chain and the skeleton of every wired sequence from the running cache; any drift is a startup
     * failure rather than a silently wrong animation.
     */
    static void verify() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("Kerapac visuals need the 950 cache");
        RS3GeneralRequirementMap beasts = RS3GeneralRequirementMap.getMap(BEASTS_STRUCT);
        if (beasts == null || !Integer.valueOf(28069).equals(beasts.getValues().get((long) PARAM_BEASTS_NPC)))
            throw new IllegalStateException("Beasts struct 45455 no longer names Kerapac 28069");
        Object e = beasts.getValues().get((long) PARAM_GUIDE_ENUM);
        RS3ClientScriptMap guides = e instanceof Integer ? RS3ClientScriptMap.getMap((Integer) e) : null;
        if (guides == null || guides.getValues() == null) throw new IllegalStateException("Kerapac ability-guide enum missing");
        Map<String, int[]> byName = new HashMap<String, int[]>();
        for (Object v : guides.getValues().values()) {
            if (!(v instanceof Integer)) continue;
            RS3GeneralRequirementMap s = RS3GeneralRequirementMap.getMap((Integer) v);
            if (s == null || s.getValues() == null) continue;
            Object name = s.getValues().get((long) PARAM_GUIDE_NAME), a1 = s.getValues().get((long) PARAM_GUIDE_ANIM), a2 = s.getValues().get((long) PARAM_GUIDE_ANIM2);
            if (name instanceof String) byName.put((String) name, new int[]{a1 instanceof Integer ? (Integer) a1 : -1, a2 instanceof Integer ? (Integer) a2 : -1});
        }
        expect(byName, "Shatter", SEQ_SHATTER, -1);
        expect(byName, "Jumping slam", SEQ_SLAM, -1);
        expect(byName, "Lightning strike", SEQ_LIGHTNING, -1);
        expect(byName, "Hard Mode - Overcharge", SEQ_OVERCHARGE, SEQ_OVERCHARGE_EFFECT);
        GraphicDefinitions spot = GraphicDefinitions.getGraphicDefinitions(SPOT_OVERCHARGE);
        if (spot == null || spot.emoteId != SEQ_OVERCHARGE_EFFECT) throw new IllegalStateException("Spot 7497 no longer plays 34218");
        int stand = standOf(RENDER);
        if (skeleton(stand) != SKELETON) throw new IllegalStateException("Kerapac render 4538 stand is no longer on skeleton 5007");
        for (int seq : npcSequences())
            if (skeleton(seq) != SKELETON || !Native950NpcCombatAnimations.compatibleWithRender(RENDER, seq))
                throw new IllegalStateException("Kerapac sequence " + seq + " is not on his skeleton 5007");
        NPCDefinitions bolt = NPCDefinitions.getNPCDefinitions(NPC_LIGHTNING_BOLT);
        if (bolt == null || bolt.models == null || bolt.models.length != 1 || bolt.models[0] != BOLT_MODEL || bolt.renderEmote != BOLT_RENDER)
            throw new IllegalStateException("NPC 28071 is no longer the lightning bolt (model 123005, render 4574)");
        GraphicDefinitions wall = GraphicDefinitions.getGraphicDefinitions(SPOT_LIGHTNING_BOLT);
        if (wall == null || wall.modelId != BOLT_MODEL || wall.emoteId != standOf(BOLT_RENDER))
            throw new IllegalStateException("Spot 7500 is no longer NPC 28071's bolt (model 123005 with render 4574's sequence)");
        GraphicDefinitions flash = GraphicDefinitions.getGraphicDefinitions(SPOT_SLAM_IMPACT);
        if (flash == null || flash.modelId != 123012) throw new IllegalStateException("Spot 7487 is no longer model 123012");
    }
    private static void expect(Map<String, int[]> guides, String name, int anim, int anim2) {
        int[] got = guides.get(name);
        if (got == null || got[0] != anim || got[1] != anim2)
            throw new IllegalStateException("Kerapac ability guide \"" + name + "\" no longer names " + anim + "/" + anim2 + ": " + Arrays.toString(got));
    }
    static int standOf(int render) {
        byte[] raw = Cache.STORE.getIndexes()[2].getFile(32, render);
        if (raw == null) return -1;
        return RenderAnimDefinitions.decodeStrict947(render, raw, null).standAnimation;
    }
    /**
     * The skeleton an animaya sequence plays on: its opcode-25 key names the index-56 clip, whose bytes 1-2 are the index-1
     * base id. -1 when the sequence is absent or not animaya.
     */
    static int skeleton(int sequence) {
        if (sequence < 0) return -1;
        byte[] raw = Cache.STORE.getIndexes()[20].getFile(sequence >>> 7, sequence & 127);
        if (raw == null) return -1;
        AnimationDefinitions d = AnimationDefinitions.decodeStrict947(sequence, raw, null);
        if (d.modernInt25 < 0 || Cache.STORE.getIndexes().length <= 56 || Cache.STORE.getIndexes()[56] == null) return -1;
        byte[] clip = Cache.STORE.getIndexes()[56].getFile(d.modernInt25, 0);
        return clip == null || clip.length < 3 ? -1 : ((clip[1] & 255) << 8) | (clip[2] & 255);
    }

    // ------------------------------------------------------------------ live preview (;;nxt boss kerapacfx ...)

    private static final java.util.concurrent.atomic.AtomicBoolean PREVIEW = new java.util.concurrent.atomic.AtomicBoolean();
    static final String PREVIEW_COMMAND = "kerapacfx";

    /**
     * {@code ;;nxt boss kerapacfx auto|shatter|slam|lightning|phase} (local connections only, like every {@code ;;nxt boss}
     * command): starts that attack now in the caller's own Kerapac fight, so every wired visual can be checked in the client
     * without waiting for the rotation. {@code phase} ends the current phase (transition animation; phase 4 = the enrage or,
     * in hard mode, the Overcharge).
     */
    static void registerPreview(Native950BKerapac module) {
        if (!PREVIEW.compareAndSet(false, true)) return;
        try {
            Native950BossDevCommand.register(PREVIEW_COMMAND, (p, args) -> {
                Native950BossModule live = Native950BossRegistry.module(Native950BKerapac.KEY);
                return preview(live instanceof Native950BKerapac ? (Native950BKerapac) live : module, p, args);
            });
        }
        catch (RuntimeException alreadyThere) { /* a second registry in the same JVM (tests) */ }
    }
    static String preview(Native950BKerapac module, com.rs.game.player.Player p, String[] args) {
        String usage = "Usage: ;;nxt boss " + PREVIEW_COMMAND + " auto|shatter|slam|lightning|phase (inside your Kerapac fight).";
        if (args == null || args.length != 1) return usage;
        Native950BKerapacEncounter e = module.encounter(p);
        if (e == null || e.fight == null || e.npc == null || e.complete) return "Start a Kerapac fight first (run to the drain).";
        if (e.transition) return "Kerapac is between phases; try again in a few ticks.";
        String what = args[0].trim().toLowerCase(Locale.ROOT);
        switch (what) {
            case "auto": { com.rs.game.player.Player t = e.victim(); if (t == null) return "No target in the arena."; e.auto(t); return "Kerapac auto-attack (seq " + SEQ_AUTO + ")."; }
            case "shatter": if (e.phase > 3 || e.slam > 0) return "Shatter only in phases 1-3, outside a slam."; e.shatter(); return "Shatter (seq " + SEQ_SHATTER + ").";
            case "slam": if (e.phase > 3 || e.slam > 0) return "Jumping Slam only in phases 1-3, outside a slam."; e.startSlams(); return "Jumping Slam (seq " + SEQ_SLAM + ", impact spot " + SPOT_SLAM_IMPACT + ", rooted strikes seq " + SEQ_ROOT_STRIKE + ").";
            case "lightning": if (e.phase > 3 || e.slam > 0) return "Lightning Strike only in phases 1-3, outside a slam."; e.lightning(); return "Lightning Strike (seq " + SEQ_LIGHTNING + ", wall bolts spot " + SPOT_LIGHTNING_BOLT + ").";
            case "phase": if (e.phase > 3) return "Already in phase 4."; e.startTransition(); return "Phase " + (e.phase + 1) + " transition (seq " + (e.phase < 3 ? SEQ_TRANSITION : e.hard ? SEQ_OVERCHARGE : SEQ_ENRAGE) + (e.phase == 3 && e.hard ? ", spot " + SPOT_OVERCHARGE : "") + ").";
            default: return usage;
        }
    }

    // ------------------------------------------------------------------ Lightning Strike walls

    /** Where a wall's front stands after {@code advanced} steps (the same line {@code Native950BKerapacMechanics.inWall} uses). */
    static int front(int side, int advanced, int minX, int minY, int maxX, int maxY) {
        switch (side) {
            case 0: return maxY - advanced;
            case 1: return maxX - advanced;
            case 2: return minY + advanced;
            default: return minX + advanced;
        }
    }
    /** Lanes across the arena for a wall entering from {@code side}: x for north/south walls, y for east/west walls. */
    static List<Integer> lanes(int side, int minX, int minY, int maxX, int maxY) {
        List<Integer> out = new ArrayList<Integer>();
        int lo = side == 0 || side == 2 ? minX : minY, hi = side == 0 || side == 2 ? maxX : maxY;
        for (int v = lo + 1; v <= hi; v += BOLT_SPACING) out.add(v);
        return out;
    }
    static int[] boltTile(int side, int lane, int front) { return side == 0 || side == 2 ? new int[]{lane, front} : new int[]{front, lane}; }
    static WorldTile tile(Native950BossBattle b, int[] xy) { return b.tile(new WorldTile(xy[0], xy[1], 0)); }
}
