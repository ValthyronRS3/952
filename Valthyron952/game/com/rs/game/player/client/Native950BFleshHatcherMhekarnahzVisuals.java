package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * BOSSES10 VISUALS pass (mhekarnahz): what Flesh-hatcher Mhekarnahz, its warped flesh sacs and Warped Seekers show on the
 * wire. Every id is a {@code presentation.tsv} row with evidence (a); the report {@code status/v-mhekarnahz-report.md} has
 * the grade and the live-check command of each one.
 *
 * <p><b>Sequences (skeleton 5202).</b> A 950 animaya sequence (SeqType opcode 25) names a keyframe set in cache index 56
 * whose header is {@code [version][u16 framebase][u32 end cycle]}. The boss render 4834 (walk 35086 / run 35085, also used
 * by the Warped Seeker 32509, same model 138070) and the defeated render 4835 (stand 37207) are all on framebase 5202; the
 * sequences allocated with the boss release are 37205-37213 (keyframe sets 2397-2405, contiguous with the telegraph fills
 * 2406-2408 below). Roles are INFERRED from duration and sound frames (sound ids 59013-59066, the release's block):
 * the auto cast {@link #SEQ_CAST} (2 ticks, release sound at cycle 29), the marker throw {@link #SEQ_MARK} (2 ticks, cycle
 * 28-33), the fireball throw {@link #SEQ_THROW} (3 ticks, cycle 27), the slam {@link #SEQ_SLAM} (5 ticks, impact sound at
 * cycle 83), the summon {@link #SEQ_SUMMON} (3 ticks, four one-off sounds) and the death 37209 (6 ticks, five successive
 * impacts; profiles.tsv deathAnim, played by the framework).
 *
 * <p><b>Spot animations (block 8908-8919, models 138069 and 138186-138195 contiguous with the arena locs 138176-138185).</b>
 * Projectiles {@link #PROJ_ORB} / {@link #PROJ_MARKER} use sequence 37001 (framebase 5073), the sequence of the
 * spotanims other sequences name as their projectile (parameter 2940: 8849, 8851-8853); the impact {@link #SPOT_ORB_HIT}
 * uses 35451, the sequence of the spotanims named as impact graphics (parameter 2933: 7854, 7858, 8407-8417...). The floor
 * telegraphs are framebase-5259 fills (the generic telegraph family 8227-8344); their model bounds (OB3 vertices, 512 units
 * per tile) give the zones: {@link #SPOT_INNER} model 138191 is an 11x11 ring around a 5x5 hole (the footprint),
 * {@link #SPOT_MIDDLE} 138192 a 17x17 ring around an 11x11 hole, {@link #SPOT_EDGE_WE}/{@link #SPOT_EDGE_NS} 138193/138194
 * 3x17 strips (the arena sides between its corner blocks), {@link #SPOT_TILE} the generic 1x1 model 134002; all fill in
 * 150 cycles = 5 ticks. {@link #SPOT_HATCH} is the sac model (138069, bounds of sac model 123742) on the Croesus
 * energy-fungus burst sequence 34446.
 *
 * <p>Delivery is members-only ({@link Native950BossPresentation#memberTileGraphic} / {@link
 * Native950BossPresentation#memberProjectile}): several solo-together battles share one arena, so a telegraph is drawn only
 * for the player whose copy fires it.
 */
final class Native950BFleshHatcherMhekarnahzVisuals {
    static final int SEQ_CAST = 37211, SEQ_MARK = 37213, SEQ_THROW = 37208, SEQ_SLAM = 37210, SEQ_SUMMON = 37206, SEQ_DEATH = 37209;
    static final int PROJ_ORB = 8909, PROJ_MARKER = 8910;
    static final int SPOT_HATCH = 8908, SPOT_BLAST = 8911, SPOT_ORB_HIT = 8912, SPOT_TILE = 8914, SPOT_EDGE_WE = 8916,
        SPOT_EDGE_NS = 8917, SPOT_INNER = 8918, SPOT_MIDDLE = 8919;

    /** Client cycles (20 ms) per 600 ms tick. */
    static final int CYCLES_PER_TICK = 30;
    /** Release frames (the first sound frame after the wind-up) of the cast, marker throw and fireball throw sequences. */
    static final int CAST_RELEASE = 29, MARK_RELEASE = 28, THROW_RELEASE = 27;
    /** The slam's impact sound frame is cycle 83 of 150: the third tick of the sequence. */
    static final int SLAM_IMPACT_TICKS = 3;
    /** The fireball throw starts this many ticks before the square lands (release at cycle 27, 2-tick flight); the marker
     *  projectile flies for the same 2 ticks. */
    static final int THROW_LEAD_TICKS = 2;
    /** MAP_ANIM angle byte in pi/4 steps: a quarter turn lays a 3x17 strip east-west. */
    static final int QUARTER_TURN = 2;
    /** Strip centre from the boss's centre tile: half the footprint (2) + the middle ring (6) + the strip's middle tile (2). */
    static final int EDGE_OFFSET = 10;
    static final int FOOTPRINT_HALF = 2;

    private Native950BFleshHatcherMhekarnahzVisuals() { }

    /**
     * Geometry that draws the projectile from the release frame to exactly {@code arrivalTicks} after launch: the client
     * flies it from cycle {@code delay} to {@code delay + distance * 30 / (speed / 10)} (Native950BossPresentation).
     */
    static Native950BossPresentation.Geometry timed(NPC from, WorldTile to, int releaseCycles, int arrivalTicks) {
        int size = Math.max(1, from.getSize());
        int dx = to.getX() - from.getCoordFaceX(size), dy = to.getY() - from.getCoordFaceY(size);
        int distance = (int) Math.sqrt((double) dx * dx + (double) dy * dy);
        int flight = Math.max(1, arrivalTicks * CYCLES_PER_TICK - releaseCycles);
        int perTile = Math.max(1, (distance * CYCLES_PER_TICK + flight - 1) / flight);
        Native950BossPresentation.Geometry d = Native950BossPresentation.Geometry.DEFAULT;
        return new Native950BossPresentation.Geometry(d.startHeight, d.endHeight, releaseCycles, perTile * 10);
    }

    /** The boss's centre tile (south-west tile + 2 of the 5x5 footprint). */
    static WorldTile centre(NPC boss) { return new WorldTile(boss.getX() + FOOTPRINT_HALF, boss.getY() + FOOTPRINT_HALF, boss.getPlane()); }

    /** One floor telegraph: the tile, spot animation and MAP_ANIM angle of each piece of a zone. */
    static final class Piece {
        final WorldTile tile; final int spot, angle;
        Piece(WorldTile tile, int spot, int angle) { this.tile = tile; this.spot = spot; this.angle = angle; }
    }

    /** The telegraph pieces of one zone around {@code boss}. */
    static List<Piece> zonePieces(String zone, NPC boss) {
        WorldTile c = centre(boss);
        List<Piece> out = new ArrayList<Piece>();
        if (Native950BFleshHatcherMhekarnahzEncounter.INNER.equals(zone)) out.add(new Piece(c, SPOT_INNER, 0));
        else if (Native950BFleshHatcherMhekarnahzEncounter.MIDDLE.equals(zone)) out.add(new Piece(c, SPOT_MIDDLE, 0));
        else if (Native950BFleshHatcherMhekarnahzEncounter.OUTER.equals(zone)) {
            out.add(new Piece(new WorldTile(c.getX() - EDGE_OFFSET, c.getY(), c.getPlane()), SPOT_EDGE_WE, 0));
            out.add(new Piece(new WorldTile(c.getX() + EDGE_OFFSET, c.getY(), c.getPlane()), SPOT_EDGE_WE, 0));
            out.add(new Piece(new WorldTile(c.getX(), c.getY() - EDGE_OFFSET, c.getPlane()), SPOT_EDGE_NS, QUARTER_TURN));
            out.add(new Piece(new WorldTile(c.getX(), c.getY() + EDGE_OFFSET, c.getPlane()), SPOT_EDGE_NS, QUARTER_TURN));
        }
        return out;
    }

    // ------------------------------------------------------------------ actions (called by the encounter scripts)

    /** Auto-attack (boss or Warped Seeker): cast, orb landing on the damage tick, impact on the player that tick. */
    static void cast(Native950BossFight f, Native950BossBattle battle, Player target, int landingTicks, java.util.function.BooleanSupplier stillOn) {
        f.face(target);
        f.animate(SEQ_CAST);
        WorldTile at = new WorldTile(target);
        Native950BossPresentation.memberProjectile(f.npc(), at, PROJ_ORB, timed(f.npc(), at, CAST_RELEASE, landingTicks));
        battle.after(landingTicks, "Mhekarnahz orb impact", b -> {
            if (stillOn.getAsBoolean() && Native950BossBattle.ofMember(target) == battle) f.graphic(target, SPOT_ORB_HIT);
        });
    }

    /** Square telegraph: marker throw + a 1x1 fill on each tile now; the fireball throw lands on the damage tick with a blast. */
    static void square(Native950BossFight f, Native950BossBattle battle, WorldTile centre, List<WorldTile> tiles, int landingTicks,
                       java.util.function.BooleanSupplier stillOn) {
        f.faceTile(centre);
        f.animate(SEQ_MARK);
        Native950BossPresentation.memberProjectile(f.npc(), centre, PROJ_MARKER, timed(f.npc(), centre, MARK_RELEASE, THROW_LEAD_TICKS));
        for (WorldTile t : tiles) Native950BossPresentation.memberTileGraphic(battle, t, SPOT_TILE, 0);
        battle.after(Math.max(0, landingTicks - THROW_LEAD_TICKS), "Mhekarnahz fireball", b -> {
            if (!stillOn.getAsBoolean()) return;
            f.faceTile(centre);
            f.animate(SEQ_THROW);
            Native950BossPresentation.memberProjectile(f.npc(), centre, PROJ_ORB, timed(f.npc(), centre, THROW_RELEASE, THROW_LEAD_TICKS));
        });
        battle.after(landingTicks, "Mhekarnahz blast", b -> { if (stillOn.getAsBoolean()) Native950BossPresentation.memberTileGraphic(battle, centre, SPOT_BLAST, 0); });
    }

    /** A zone of the telegraph series: its floor fill now, the slam timed so its impact frame falls on the damage tick. */
    static void zone(Native950BossFight f, Native950BossBattle battle, String zone, int landingTicks, java.util.function.BooleanSupplier stillOn) {
        for (Piece p : zonePieces(zone, f.npc())) Native950BossPresentation.memberTileGraphic(battle, p.tile, p.spot, p.angle);
        battle.after(Math.max(0, landingTicks - SLAM_IMPACT_TICKS), "Mhekarnahz slam", b -> { if (stillOn.getAsBoolean()) f.animate(SEQ_SLAM); });
    }
}
