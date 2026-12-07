package com.rs.game.player.client;

import com.rs.game.WorldTile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Nakatra, Devourer Eternal - visuals (bosses10 VISUALS pass, v-nakatra). Every id below is a {@code presentation.tsv}
 * row (SHA-256 pinned, evidence a) and is graded in {@code temp/bosses10/status/v-nakatra-report.md}; the probes that
 * produced the evidence are in {@code temp/bosses10/scratch-v-nakatra/}.
 *
 * <p><b>Nakatra's own sequences (31103 / 31111, render 4754).</b> Her stand 35988 is a legacy sequence on framebase 0,
 * the shared humanoid base, so skeleton compatibility alone does not narrow anything. The binding comes from POSE IDENTITY:
 * over the whole 950 cache exactly eleven sequences start or end on a frame byte-identical to her stand's frame 0 (her
 * idle pose), all in her frame-archive block 33344-33357 with sounds 57383-57400 - 35989 35990 35991 35992 35999 36001
 * 36002 36003 36004 36054 36055 (36000 is 35999's loop frames). That makes them hers (cache-proven); which attack each one
 * plays is INFERRED from its length, shape (one-shot / channel start-loop-end / held loop) and sounds, and must be
 * checked live ({@code ;;npcanim <id> Nakatra}).
 *
 * <p><b>Floor telegraphs.</b> The Sanctum's telegraph spotanims are flat floor models (decoded bounds, model block
 * 133985-134000) animated on skeleton 5259. Their sizes are Nakatra's arena exactly - 27-tile strips 1/3/5/9 wide and
 * concentric squares 3/9/15/21/27 across, centred on a tile (odd widths) - and their sequence lengths are the wiki's
 * telegraph-to-damage delays (3 ticks soulfire, 4 ticks hieroglyphs and shockwave; 3 ticks hard-mode hieroglyphs). The
 * strips have no rotation (no spotanim rotation opcode, and the MAP_ANIM angle byte is unresearched), so a north-south
 * lane is one strip and an east-west lane is a row of squares of the same width.
 */
final class Native950BNakatraVisuals {
    private Native950BNakatraVisuals() { }

    static { try { Native950BossDevCommand.register("nakatra-step", Native950BNakatraVisuals::devStep); } catch (IllegalStateException registered) { } }
    /** Loads this class (and so registers the live-check subcommand) from the module. */
    static void init() { }

    /**
     * {@code ;;nxt boss nakatra-step <step>} (local connections only, like every {@code ;;nxt} command): Nakatra performs
     * that rotation step at her next action in the caller's fight, then her table resumes - a way to watch each attack's
     * animation, telegraph and impact live. Steps: auto, soulfire, obliterate, soulfire_scarabs, hieroglyphs2,
     * obliterate_soulfire, hieroglyphs3, nefthys, crosswave, devour, shockwave.
     */
    static String devStep(com.rs.game.player.Player p, String[] args) {
        Native950BNakatraFight f = Native950BNakatra.fightOf(p);
        if (f == null) return "Cross the gap into Nakatra's arena first.";
        if (args == null || args.length != 1) return "Usage: ;;nxt boss nakatra-step <" + java.util.Arrays.toString(Native950BNakatraFight.Step.values()).toLowerCase(java.util.Locale.ROOT) + ">";
        Native950BNakatraFight.Step step;
        try { step = Native950BNakatraFight.Step.valueOf(args[0].trim().toUpperCase(java.util.Locale.ROOT)); }
        catch (IllegalArgumentException unknown) { return "No step \"" + args[0] + "\"."; }
        if (f.phase < 1 || f.phase > 4 || f.complete) return "Nakatra is not fighting.";
        if (f.waiting) return "Nakatra is busy (Shadowsands or Shockwave); try again when it ends.";
        f.forced = step;
        f.nextAction = Math.min(f.nextAction, Native950BossClock.now() + 1);
        f.stunnedUntil = Math.min(f.stunnedUntil, Native950BossClock.now());
        return "Nakatra performs " + step.name().toLowerCase(java.util.Locale.ROOT) + " at her next action.";
    }

    // ------------------------------------------------------------------ Nakatra (pose-linked to stand 35988; roles INFERRED)
    /** Magic auto-attack: 5.0-tick one-shot, idle to idle (sound 57395). */
    static final int MAGIC_AUTO = 35989;
    /** Ranged auto-attack: 5.0-tick one-shot, idle to idle (sound 57400). */
    static final int RANGED_AUTO = 36004;
    /** Soulfire Waves / Soulfire Crosswave cast: 4.0-tick one-shot whose sound 57322 is the sound of the player's Soulfire special (36049). */
    static final int SOULFIRE_CAST = 35991;
    /** Sanctum Hieroglyphs cast: 5.0-tick one-shot, idle to idle (sound 57399). */
    static final int HIEROGLYPH_CAST = 35992;
    /** Charge (Obliterate, Barrage): 2-tick rise from idle then a 2-tick loop from frame 12 (sound 57387). */
    static final int CHARGE = 35999;
    /** Charge release: 2 ticks from the loop pose back to idle (sound 57386), timed to end on the damage tick. */
    static final int CHARGE_RELEASE = 36001;
    /** Summon Nefthys / Heal Nefthys: 2.0-tick call from idle (sound 57383). */
    static final int CALL = 35990;
    /** Sanctum Shockwave: 5.0-tick motion with two sounds (57388, 57391) - the attack's two bursts. */
    static final int SHOCKWAVE_CAST = 36002;
    /** Shadowsands Devour: 5.0-tick motion ending at idle (sound 57400). */
    static final int DEVOUR_CAST = 36003;
    /** Disoriented after Barrage: from idle into a loop held from frame 20 (priority 5, silent). */
    static final int STUNNED = 36054;
    /** Recovery from the disoriented loop to idle (1 tick). */
    static final int STUN_RECOVER = 36055;

    /** 12-tile emitter on Nakatra, 4 ticks (sequence 36051, sound 57397 of her block): the shockwave burst. */
    static final int SHOCKWAVE_BURST = 8210;
    /** 1x1-tile flash, 0.7 ticks (sequence 36112, sound 57392 of her block): impact on the player hit by an auto, Obliterate or Barrage. */
    static final int IMPACT = 8220;

    // ------------------------------------------------------------------ floor telegraphs (INFERRED: geometry + telegraph length)
    /** 3 x 27 strip, 3 ticks (model 133997, sequence 36150). */
    static final int STRIP_3 = 8322;
    /** 9 x 27 strip, 3 ticks (model 133999, sequence 36150). */
    static final int STRIP_9 = 8324;
    /** 3 x 3 square, 3 ticks (model 133988, sequence 36158). */
    static final int SQUARE_3_T3 = 8334;
    /** 9 x 9 square, 3 ticks (model 133989, sequence 36178). */
    static final int SQUARE_9_T3 = 8336;
    /** 9 x 9 square, 4 ticks (model 133989, sequence 36179). */
    static final int SQUARE_9_T4 = 8341;
    /** Shockwave squares 3/9/15/21/27 across, 4 ticks (models 133988 133989 133985 133986 133987). */
    static final int[] SHOCKWAVE_RINGS = {8340, 8341, 8342, 8343, 8344};

    // ------------------------------------------------------------------ minions (pose- or skeleton-linked; roles INFERRED)
    /** Nefthys (render 4758, animaya skeleton 5107 = her stand 36047): melee swipe, 2.5 ticks. */
    static final int NEFTHYS_ATTACK = 36042;
    /** Nefthys finishing a howl ("RAAR!"): 5.0 ticks, her loudest sequence (sounds 57341 57345 57357). */
    static final int NEFTHYS_HOWL = 36045;
    /** Shadowsands gorilla akh (render 3626, framebase 3060): attack 2.0 ticks, priority 20, idle to idle. */
    static final int GORILLA_ATTACK = 27686;
    /** Shadowsands feline akh (render 3625, framebase 3743): attack 1.8 ticks, priority 20, idle to idle. */
    static final int FELINE_ATTACK = 27636;
    /** Volatile scarab akh explosion: 36040, the Sanctum-block copy of scarab sequence 30698 (render 4042, framebase 4824). */
    static final int VOLATILE_EXPLODE = 36040;
    /** Avatar of Amascut devouring a player: 6.0 ticks from idle, held from frame 22 (Sanctum-era, framebase 4490). */
    static final int AVATAR_DEVOUR = 35995;
    /** Avatar of Amascut returning to idle: 4.0 ticks (Sanctum-era). */
    static final int AVATAR_RETURN = 35996;
    /**
     * Ticks before the Shadowsands instant kill that the avatar starts {@link #AVATAR_DEVOUR}: its frames 0-21 (the rise
     * before the held loop) last 83 client cycles, 2.8 ticks, so the grab lands with the kill. A solo wipe removes the
     * avatar on the kill tick, so an animation started on that tick would never reach the player's client.
     */
    static final int AVATAR_LEAD = 3;

    /** Every sequence and spotanim this class names (the acceptance and JUnit check each one is a presentation row). */
    static final int[] SEQUENCES = {MAGIC_AUTO, RANGED_AUTO, SOULFIRE_CAST, HIEROGLYPH_CAST, CHARGE, CHARGE_RELEASE, CALL, SHOCKWAVE_CAST,
        DEVOUR_CAST, STUNNED, STUN_RECOVER, NEFTHYS_ATTACK, NEFTHYS_HOWL, GORILLA_ATTACK, FELINE_ATTACK, VOLATILE_EXPLODE, AVATAR_DEVOUR, AVATAR_RETURN};
    static final int[] SPOTANIMS = {SHOCKWAVE_BURST, IMPACT, STRIP_3, STRIP_9, SQUARE_3_T3, SQUARE_9_T3, SQUARE_9_T4,
        8340, 8342, 8343, 8344};

    /** One tile graphic: a spotanim drawn centred on a SOURCE tile. */
    static final class Mark {
        final WorldTile tile; final int spot;
        Mark(WorldTile tile, int spot) { this.tile = tile; this.spot = spot; }
        @Override public String toString() { return spot + "@" + tile.getX() + "," + tile.getY(); }
    }

    private static WorldTile at(int x, int y) { return new WorldTile(x, y, Native950BNakatraGeometry.PLANE); }

    /**
     * Soulfire Waves telegraph for the lanes of {@link Native950BNakatraGeometry#soulfireTiles}: a north-south lane
     * (the wave travels north/south) is one strip at the lane's centre column; an east-west lane is a row of squares of
     * the lane's width (three 9x9, or nine 3x3).
     */
    static List<Mark> soulfireMarks(boolean centreVariant, boolean travelAlongX) {
        List<Mark> out = new ArrayList<Mark>();
        int x0 = Native950BNakatraGeometry.X0, y0 = Native950BNakatraGeometry.Y0;
        for (int[] lane : Native950BNakatraGeometry.soulfireLanes(centreVariant)) {
            int width = lane[1] - lane[0] + 1, mid = (lane[0] + lane[1]) / 2;
            if (width != 9 && width != 3) throw new IllegalStateException("no telegraph model for a lane " + width + " wide");
            if (!travelAlongX) out.add(new Mark(at(x0 + mid, Native950BNakatraGeometry.CY), width == 9 ? STRIP_9 : STRIP_3));
            else for (int along = width / 2; along < Native950BNakatraGeometry.SIZE; along += width)
                out.add(new Mark(at(x0 + along, y0 + mid), width == 9 ? SQUARE_9_T3 : SQUARE_3_T3));
        }
        return out;
    }

    /** Sanctum Hieroglyphs telegraph: a 9x9 square on every square that explodes (3-tick model in hard mode). */
    static List<Mark> hieroglyphMarks(Set<Integer> safeSquares, boolean hard) {
        List<Mark> out = new ArrayList<Mark>();
        for (int s = 0; s < 9; s++) if (!safeSquares.contains(s))
            out.add(new Mark(at(Native950BNakatraGeometry.X0 + (s % 3) * 9 + 4, Native950BNakatraGeometry.Y0 + (s / 3) * 9 + 4), hard ? SQUARE_9_T3 : SQUARE_9_T4));
        return out;
    }

    /** Sanctum Shockwave ring {@code ring} (0..4): the concentric square of that size, centred on the arena centre. */
    static Mark shockwaveMark(int ring) {
        return new Mark(at(Native950BNakatraGeometry.CX, Native950BNakatraGeometry.CY), SHOCKWAVE_RINGS[ring]);
    }

    /** Soulfire Crosswave telegraph: the 3x3 squares of {@link Native950BNakatraGeometry#crosswaveCentres()}. */
    static List<Mark> crosswaveMarks() {
        List<Mark> out = new ArrayList<Mark>();
        for (WorldTile c : Native950BNakatraGeometry.crosswaveCentres()) out.add(new Mark(c, SQUARE_3_T3));
        return Collections.unmodifiableList(out);
    }
}
