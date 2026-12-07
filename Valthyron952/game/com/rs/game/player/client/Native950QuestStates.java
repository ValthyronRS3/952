package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.util.logging.Logger;

/**
 * Shared policy for a saved quest row the implementation does not recognise (a stage it never
 * writes, flags outside the bits it defines, flags on a stage that carries none).
 *
 * <p>Such a row is reported as <b>in progress</b> when any stage was saved and never as complete;
 * the client is sent the quest's started value so its own list cannot show it finished; every
 * transition and every reward requires an exact legal state so nothing is awarded; {@code start}
 * refuses because the stage is not zero; and the row itself is never rewritten, so whatever
 * produced it can still be inspected or repaired. One warning per player, quest and session.</p>
 */
final class Native950QuestStates {
    private static final Logger LOG = Logger.getLogger(Native950QuestStates.class.getName());
    private Native950QuestStates() { }

    /** Logs once per player, quest and session; safe to call from every reader. */
    static void warnOnce(Player player, int key, int stage, int flags) {
        if (player == null || player.getTemporaryAttributtes() == null) return;
        String attribute = "native950.quest.unsupported." + key;
        if (player.getTemporaryAttributtes().putIfAbsent(attribute, Boolean.TRUE) != null) return;
        LOG.warning("Unsupported saved quest state for " + player.getUsername() + ": key " + key + " stage " + stage
                + " flags " + flags + " - reported in progress, never complete, nothing awarded, row preserved");
    }

    /** 0/1/2 for a malformed row: in progress when any stage was saved, never complete. */
    static int unsupportedStatus(int stage) { return stage > 0 ? 1 : 0; }

    /** The value published for a malformed row: the quest's started value, or 0 when no stage was saved. */
    static int unsupportedPublished(int stage, int started) { return stage > 0 ? started : 0; }
}
