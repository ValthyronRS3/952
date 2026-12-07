package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import java.util.function.BooleanSupplier;

/**
 * Ivar combat presentation. Melee / Bludgeon play club swing 37742. Magic auto / Shrapnel / Conk
 * keep the body on stand (no body clip - 37734 blanks; Havenhythe-adjacent proj models 9059/9060
 * sat next to the NPC models and vanished him on launch) and fire Flesh-hatcher projectiles
 * 8909/8910 instead. Telegraph 8914 + impact 8911 (APX-ivar-7/8).
 *
 * <p>Retail cues (Strategies): Bludgeon = right-hand club; Shrapnel = thrown bone;
 * Conk = blue sky blasts - not falling rocks.</p>
 */
final class Native950BIvarVisuals {
    static final int SEQ_STAND = 37737;
    static final int SEQ_CLUB = 37742;
    static final int CLUB_TICKS = 3;
    static final int SOUND_CLUB = 31810, SOUND_IMPACT = 52275, SOUND_CRUNCH = 59514, SOUND_HEAVY = 57036, SOUND_SPIT = 19362;
    static final int SPOT_TILE = 8914, SPOT_IMPACT = 8911;
    /** Flesh-hatcher projectile family (skeleton 5073) - safe MAP_PROJANIM ids (APX-ivar-8). */
    static final int PROJ_BONE = 8909, PROJ_BLAST = 8910;
    private static final Native950BossPresentation.Geometry FLIGHT =
        new Native950BossPresentation.Geometry(80, 16, 35, 41);
    private static final Native950BossPresentation.Geometry SKY =
        new Native950BossPresentation.Geometry(180, 16, 20, 35);

    private Native950BIvarVisuals() {}

    static void stand(Native950BossFight f) {
        if (f == null || f.battle() == null) return;
        Native950BossPresentation.animate(f.npc(), SEQ_STAND, f.battle());
    }

    static void clubSwing(Native950BossFight f) {
        Native950BossPresentation.animate(f.npc(), SEQ_CLUB, f.battle());
        Native950BossPresentation.sound(f.battle(), SOUND_CLUB, 12);
        Native950BossPresentation.sound(f.battle(), SOUND_CLUB, 45);
        Native950BossPresentation.sound(f.battle(), SOUND_IMPACT, 52);
        final Native950BossFight fight = f;
        f.battle().after(CLUB_TICKS, "Ivar club stand", b -> { if (live(fight)) stand(fight); });
    }

    static void meleeAuto(Native950BossFight f) {
        clubSwing(f);
    }

    /** Distant magic auto: stay visible, spit SFX + blue projectile (no body clip). */
    static void magicAuto(Native950BossFight f, com.rs.game.Entity target) {
        stand(f);
        Native950BossPresentation.sound(f.battle(), SOUND_SPIT, 39);
        if (target != null) f.projectile(target, PROJ_BLAST, FLIGHT);
    }

    static void special(Native950BossFight f, String name, WorldTile aimed, int radius, int telegraphTicks,
            BooleanSupplier stillOn) {
        if (Native950BIvarEncounter.BLUDGEON.equals(name)) bludgeon(f, aimed, radius, telegraphTicks, stillOn);
        else if (Native950BIvarEncounter.SHRAPNEL.equals(name)) shrapnel(f, aimed, radius, telegraphTicks, stillOn);
        else conk(f, aimed, radius, telegraphTicks, stillOn);
    }

    static void bludgeon(Native950BossFight f, WorldTile aimed, int radius, int telegraphTicks,
            BooleanSupplier stillOn) {
        clubSwing(f);
        telegraph(f.battle(), aimed, radius);
        impactLater(f, aimed, radius, telegraphTicks, stillOn, true);
    }

    /** Skeletal Shrapnel: stay visible, bone projectile into the 3×3. */
    static void shrapnel(Native950BossFight f, WorldTile aimed, int radius, int telegraphTicks,
            BooleanSupplier stillOn) {
        stand(f);
        Native950BossPresentation.sound(f.battle(), SOUND_CLUB, 12);
        telegraph(f.battle(), aimed, radius);
        Native950BossPresentation.memberProjectile(f.npc(), aimed, PROJ_BONE, FLIGHT);
        impactLater(f, aimed, radius, telegraphTicks, stillOn, false);
    }

    /** Conk Blast: stay visible, high blue blasts into the 3×3. */
    static void conk(Native950BossFight f, WorldTile aimed, int radius, int telegraphTicks,
            BooleanSupplier stillOn) {
        stand(f);
        Native950BossPresentation.sound(f.battle(), SOUND_SPIT, 39);
        telegraph(f.battle(), aimed, radius);
        if (aimed != null && radius >= 0) {
            for (int dx = -radius; dx <= radius; dx++)
                for (int dy = -radius; dy <= radius; dy++) {
                    if ((Math.abs(dx) + Math.abs(dy)) % 2 != 0) continue;
                    WorldTile tile = new WorldTile(aimed.getX() + dx, aimed.getY() + dy, aimed.getPlane());
                    Native950BossPresentation.memberProjectile(f.npc(), tile, PROJ_BLAST, SKY);
                }
        }
        impactLater(f, aimed, radius, telegraphTicks, stillOn, false);
    }

    static void impactLater(Native950BossFight f, WorldTile aimed, int radius, int telegraphTicks,
            BooleanSupplier stillOn, boolean club) {
        final Native950BossBattle battle = f.battle();
        battle.after(Math.max(0, telegraphTicks), "Ivar special impact", b -> {
            if (!stillOn.getAsBoolean()) return;
            Native950BossPresentation.sound(battle, club ? SOUND_HEAVY : SOUND_CRUNCH, 0);
            Native950BossPresentation.sound(battle, SOUND_IMPACT, 0);
            if (aimed == null || radius < 0) return;
            for (int dx = -radius; dx <= radius; dx++)
                for (int dy = -radius; dy <= radius; dy++)
                    Native950BossPresentation.memberTileGraphic(battle,
                        new WorldTile(aimed.getX() + dx, aimed.getY() + dy, aimed.getPlane()), SPOT_IMPACT, 0);
        });
    }

    static void telegraph(Native950BossBattle battle, WorldTile centre, int radius) {
        if (battle == null || centre == null || radius < 0) return;
        for (int dx = -radius; dx <= radius; dx++)
            for (int dy = -radius; dy <= radius; dy++)
                Native950BossPresentation.memberTileGraphic(battle,
                    new WorldTile(centre.getX() + dx, centre.getY() + dy, centre.getPlane()), SPOT_TILE, 0);
    }

    static boolean live(Native950BossFight f) {
        if (f == null || f.battle() == null || f.battle().closed()) return false;
        NPC n = f.npc();
        return n != null && !n.isDead() && !n.hasFinished() && f.state() != Native950BossFight.State.HIDDEN;
    }
}
