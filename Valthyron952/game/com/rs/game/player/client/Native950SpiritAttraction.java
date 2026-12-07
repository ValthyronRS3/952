package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/**
 * The spirit attraction potion's collection hook ("Spirit attraction potion").
 *
 * <p>"The potion will automatically collect various spirits when they spawn. When this occurs, the
 * message <i>Your spirit attraction potion allows you to catch the spirit as it spawns.</i> will be
 * sent after the spirit's spawn message". The page lists twelve spirits; of those only the
 * <b>fire spirit</b> has a native spawner in this tree ({@link Native950FireSpirit}), so this hook
 * covers the fire spirit and nothing else. The eleven that have no native spawner are listed in the
 * report as out of reach rather than faked, and the potion is still admitted because the fire spirit
 * alone gives the dose a real effect.
 *
 * <p>The wiki's two exclusions are respected for free: "Spirits that are already spawned when the
 * potion is consumed" are never touched (this runs only on a spawn) and the Scriptures of Elidinis
 * do not exist here.
 */
public final class Native950SpiritAttraction {

    private Native950SpiritAttraction() { }

    /**
     * Collects a just-spawned fire spirit for its owner when the potion is active. Returns true when
     * the spirit was collected, in which case the caller must not schedule its one-minute lifetime.
     */
    public static boolean collect(Player player, NPC spirit) {
        if (player == null || spirit == null || !player.isNative950()) return false;
        if (!Native950PotionBuffs.spiritAttractionActive(player)) return false;
        int option = collectOption(spirit);
        if (option == 0) return false;
        // Native950FireSpirit.collect answers true WITHOUT despawning when the owner is on another
        // plane or further than three tiles away, and the caller skips the one-minute lifetime on
        // true - which would leave the spirit in the world for ever and claim a catch that did not
        // happen. Check its own precondition first, so a spirit this hook cannot take is left to the
        // ordinary lifetime instead.
        if (player.getPlane() != spirit.getPlane() || !player.withinDistance(spirit, 3)) return false;
        player.getPackets().sendGameMessage(Native950PotionBuffs.SPIRIT_ATTRACTION_CAUGHT);
        // Native950FireSpirit.collect owns the reward, the despawn and the experience boost.
        return Native950FireSpirit.collect(player, spirit, option);
    }

    /** The spirit's own "Collect reward" menu slot, or 0 when the cached NPC no longer offers one. */
    static int collectOption(NPC spirit) {
        for (int option = 1; option <= 5; option++) if (Native950FireSpirit.handles(spirit, option)) return option;
        return 0;
    }
}
