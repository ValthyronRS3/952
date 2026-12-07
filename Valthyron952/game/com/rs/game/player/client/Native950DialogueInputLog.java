package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.player.dialogue.impl.Native950TranscriptD;
import com.rs.network.protocol.modern950.Native950Actions;

/**
 * Round 7 (stream {@code dialogfix}): one server-log line for every dialogue Continue / option click
 * the server receives, with what it did or why it was refused.
 *
 * <p>The round-6 live session (22 September) could not answer "did Hans's option click arrive?":
 * {@code Native950Interactions.dialogue} refused silently ({@code rejectedActions++}) and logged
 * nothing when it accepted. Every line now reads, for example,
 * {@code Dialogue input 1188:13 slot=-1 -> option 2 of 5 (Hans node 1)} or
 * {@code Dialogue input 1188:18 slot=-1 refused: option row 3 is not shown (this page has 2 options)}.
 */
public final class Native950DialogueInputLog {
    private static final java.util.concurrent.atomic.AtomicLong LINES = new java.util.concurrent.atomic.AtomicLong();

    private Native950DialogueInputLog() { }

    /** "Dialogue input 1188:13 slot=-1": what the client sent, before anything reads it. */
    public static String heard(Native950Actions.DialogueClickAction action) {
        return "Dialogue input " + action.interfaceId() + ":" + action.componentId() + " slot=" + action.slot();
    }

    public static void log(String heard, String outcome) {
        LINES.incrementAndGet();
        System.out.println("[Valthyron952] " + heard + " " + outcome);
    }

    /** Lines written since the JVM began; the acceptance proves each input logs exactly once. */
    public static long lines() { return LINES.get(); }

    /** Why a conversation input cannot be answered at all (the conversation is then closed). */
    static String unavailable(Player player) {
        if (player.isLocked()) return "the player is locked";
        if (player.closeInterfaceLocked) return "interfaces are locked";
        return "the conversation's NPC is gone or out of reach";
    }

    /** " (Hans node 1)" for a transcript, " (SomeDialogue)" for any other dialogue, "" for none. */
    static String context(Player player) {
        Dialogue dialogue = player.getDialogueManager().getDialogue();
        if (dialogue == null) return "";
        if (dialogue instanceof Native950TranscriptD) {
            Native950TranscriptD transcript = (Native950TranscriptD) dialogue;
            String name = transcript.conversationName();
            return " (" + (name == null ? "transcript" : name) + " node " + transcript.node() + ")";
        }
        return " (" + dialogue.getClass().getSimpleName() + ")";
    }
}
