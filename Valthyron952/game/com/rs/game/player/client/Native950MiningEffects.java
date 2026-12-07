package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;

/**
 * SKILLS15 mining: the rock particle effects of RS3 Mining, sent as MAP_ANIM spot animations on the rock's tile through
 * the coordinator's zone-effect route (ids admitted by rows of {@code zone-effects-950.tsv}).
 *
 * <p>Evidence (graded INFERRED: the ids are found by their cache content, not named by the wiki; preview with
 * {@code ;;nxt mining fx}):</p>
 * <ul>
 *   <li>Every candidate spot model (74199/74202/74206/74208/74210/74211) is a 205-byte particle-emitter carrier; its
 *       emitter (index 27 group 0) gives the colour: 3885/3886 pale yellow ffff99 (dense), 3887 near-white 99ffff/ccffff,
 *       3888 green 00cc33/00ff00. The "A" carriers (74199/74206/74210) hold 1x1 offsets, the "B" carriers
 *       (74202/74208/74211) 2x2 offsets, matching the rocks' own 1x1/2x2 idle sequences 32535/32536.</li>
 *   <li>wiki File:Rockertunity.gif: a dense pale-yellow particle cloud with white glints stays on the rockertunity rock
 *       -> spot 7164 (1x1) / 7165 (2x2), sequence 32534 (1,250 ms), re-sent every two ticks while the rockertunity lasts.
 *       It is drawn for its owner only ("Rockertunities ... are exclusive to each player", Mining#Rockertunities).</li>
 *   <li>wiki File:Full stamina.gif shows green sparks on every swing, File:1 - 99 percent stamina.gif white sparks
 *       -> 7168/7169 (green, full stamina) and 7166/7167 (near-white, partial stamina), sequence 32537 (300 ms).
 *       The legacy 910 Mining action sent 7168/7169 on the rock. No empty-stamina effect is identified (LIMIT).</li>
 * </ul>
 */
public final class Native950MiningEffects {
    public static final int ROCKERTUNITY_SMALL = 7164, ROCKERTUNITY_LARGE = 7165;
    public static final int SWING_PARTIAL_SMALL = 7166, SWING_PARTIAL_LARGE = 7167;
    public static final int SWING_FULL_SMALL = 7168, SWING_FULL_LARGE = 7169;
    /** The cloud's sequence lasts 1,250 ms; a re-send every two ticks keeps it continuous. */
    public static final int ROCKERTUNITY_REFRESH_TICKS = 2;

    private Native950MiningEffects() { }

    /** 2x2 (or larger) rocks use the "B" emitter carriers. */
    static boolean large(WorldObject rock) {
        ObjectDefinitions d = rock == null ? null : rock.getDefinitions();
        return d != null && Math.max(d.sizeX, d.sizeY) >= 2;
    }

    /** The swing spark for this swing's stamina band: green at full, near-white at partial, none when empty. */
    public static int swingSpot(WorldObject rock, boolean fullStamina, boolean emptyStamina) {
        if (emptyStamina) return -1;
        boolean large = large(rock);
        return fullStamina ? (large ? SWING_FULL_LARGE : SWING_FULL_SMALL) : (large ? SWING_PARTIAL_LARGE : SWING_PARTIAL_SMALL);
    }

    /** World-visible: every player near the rock sees the swing sparks. */
    public static int swing(WorldObject rock, boolean fullStamina, boolean emptyStamina) {
        int spot = swingSpot(rock, fullStamina, emptyStamina);
        if (spot >= 0 && rock != null) World.sendGraphics(null, new Graphics(spot), new WorldTile(rock.getX(), rock.getY(), rock.getPlane()));
        return spot;
    }

    public static int rockertunitySpot(WorldObject rock) { return large(rock) ? ROCKERTUNITY_LARGE : ROCKERTUNITY_SMALL; }

    /** Owner-only rockertunity cloud on the rock's tile. */
    public static boolean rockertunity(Player owner, WorldObject rock) {
        return spot(owner, rock, rock == null ? -1 : rockertunitySpot(rock));
    }

    /**
     * Takes the cloud off that rock. MAP_ANIM -1 is the client's remove branch; stopping the refresh
     * is not enough, because the last spot stays on the tile until something replaces it.
     */
    public static boolean clearRockertunity(Player owner, WorldObject rock) {
        if (owner == null || rock == null || !owner.isNative950() || owner.hasFinished()) return false;
        return Native950ZoneEffects.tileGraphicAnyPlane(owner, new WorldTile(rock.getX(), rock.getY(), rock.getPlane()), -1, 0, 0);
    }

    private static boolean spot(Player owner, WorldObject rock, int graphic) {
        if (owner == null || rock == null || !owner.isNative950() || owner.hasFinished()) return false;
        owner.getPackets().sendGraphics(new Graphics(graphic), new WorldTile(rock.getX(), rock.getY(), rock.getPlane()));
        return true;
    }
}
