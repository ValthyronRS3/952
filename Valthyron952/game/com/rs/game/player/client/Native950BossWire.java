package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * BOSSES foundation (C0 skeleton; the kit stream fills, then protocol-research extends - sequential ownership): the
 * acceptance kit's independent wire decoders (FOUNDATION 2.23), transcribed from the client parser order, never from the
 * encoders. Stateful per viewer: PLAYER_INFO / NPC_INFO (local lists, bit section, every derived mask block),
 * UPDATE_ZONE_PARTIAL_FOLLOWS + MAP_PROJANIM, MAP_ANIM, LOC_ANIM, LOC_ADD/DEL, HINT_ARROW, VORBIS_SOUND, CAM_*,
 * MESSAGE_GAME, VARP/VARBIT/VARBIT_LARGE, IF_OPENSUB/IF_SETHIDE/IF_SETEVENTS/RUNCLIENTSCRIPT, OBJ_ADD/OBJ_DEL,
 * REBUILD_REGION palette. Decoder sources: {@code protocol-analysis/npc-masks-950-derived.md} (SAY -> COLOUR_TINT ->
 * TRANSFORM -> FORCE_MOVEMENT -> NAME -> FACE_ENTITY -> FACE_COORD -> SPOTANIMS -> ANIMATION -> HITS; extension markers
 * 4/13/23/27), {@code player-masks-950-derived.md}, {@code hitbars-hitmarks-950.md}.
 *
 * <p><b>C0 behaviour ("methods throw kit not landed").</b> FOUNDATION section 2 fixes no signature here; C0 declares the
 * per-viewer entry point only.
 */
final class Native950BossWire {
    private Native950BossWire() { }

    /** A stateful decoder for one viewer's frames. */
    static Native950BossWire forViewer(Player viewer) { throw new IllegalStateException("kit not landed"); }
}
