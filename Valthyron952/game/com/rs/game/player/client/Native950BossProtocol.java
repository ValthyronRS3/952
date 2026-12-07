package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950NpcMasks;

/**
 * BOSSES foundation (C0 skeleton; protocol-research fills): the protocol research items R1-R5, R8, R9 (FOUNDATION
 * 2.24) - NPC head icons, the combat target panel, camera shake, NPC view beyond 15 tiles, projectile lock-on, angle and
 * slope units, NPC force-movement clock. Every new block stays behind a verified flag until its derivation report AND a
 * LIVE-LEDGER entry exist.
 *
 * <p><b>C0 behaviour ("extraNpcMasks false").</b> Every verified flag is off and no block is emitted.
 */
final class Native950BossProtocol {
    /** R1 step 1: the NPC_INFO head-icon block (only if a boss prays without an iconned form). */
    static final boolean HEAD_ICONS_VERIFIED = false;
    /** R3: CAM_SHAKE. */
    static final boolean CAMERA_SHAKE_VERIFIED = false;
    /** R4: NPC_INFO beyond 15 tiles. */
    static final boolean LARGE_VIEW_VERIFIED = false;
    /** R5: projectile lock-on entity reference. */
    static final boolean PROJECTILE_LOCK_ON_VERIFIED = false;
    /** R9: NPC force movement. */
    static final boolean NPC_FORCE_MOVEMENT_VERIFIED = false;

    private Native950BossProtocol() { }

    /** H36 (protocol part): head icons and other derived NPC blocks. */
    static boolean extraNpcMasks(NPC npc, Native950NpcMasks.Update update, Player viewer) { return false; }
}
