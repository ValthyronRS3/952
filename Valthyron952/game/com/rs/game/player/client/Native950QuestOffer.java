package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;

/**
 * DIALOGUE-UI: a quest NPC's "Accept Quest / Not Right Now" offer on the retail quest accept screen - the Quest
 * Overview (interface 1500) of that quest with its accept bar - instead of a chatbox option list. Wiki
 * Transcript:Cook's Assistant: {@code {{Tact|opens=Quest Overview}}} with the options Not Right Now / Accept Quest;
 * wiki Quest Overview: "an interface shown at the start of a quest". The screen itself is {@link Native950Quests#offer}.
 *
 * <p>Every native conversation reaches its option menus through {@link Dialogue#sendOptionsDialogue}, so the offer is
 * recognised there by its two labels and the quest is resolved from the menu title (the quest name, "Start
 * &lt;name&gt;?" or "&lt;name&gt; (miniquest)"); {@link Native950QuestScript#accept} passes its quest key directly. The
 * conversation stays the player's current dialogue while the overview is up (the chatbox page is closed), and the
 * buttons answer it exactly as rows 1 and 2 of the menu it asked for would, so every quest's own state machine and
 * requirement gate run unchanged. Closing the window, or browsing to another quest, ends the conversation.
 */
public final class Native950QuestOffer {
    private Native950QuestOffer() { }

    /** An option menu that is a quest offer: exactly "Accept Quest" then "Not Right Now". */
    public static boolean isOffer(String[] options) {
        return options != null && options.length == 2 && "Accept Quest".equalsIgnoreCase(options[0]) && "Not Right Now".equalsIgnoreCase(options[1]);
    }

    /** The catalogue key a menu title names, or -1. */
    static int questKey(String title) {
        if (title == null) return -1;
        String name = title.trim();
        if (name.startsWith("Start ") && name.endsWith("?")) name = name.substring(6, name.length() - 1).trim();
        for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all()) {
            String qn = q.name;
            if (qn.equalsIgnoreCase(name) || qn.replace(" (miniquest)", "").equalsIgnoreCase(name.replace(" (miniquest)", ""))) return q.key;
        }
        return -1;
    }

    /** Presents {@code d}'s offer for the quest {@code title} names; false when it cannot (the chatbox menu remains). */
    public static boolean present(Player p, Dialogue d, String title) {
        try { return present(p, d, questKey(title), title); }
        catch (RuntimeException uncatalogued) { return false; }
    }

    private static final Object TITLE = new Object();
    /** The title of the last offer presented to this player (the menu title the conversation asked for). */
    static String title(Player p) { Object t = p == null ? null : p.getTemporaryAttributtes().get(TITLE); return t instanceof String ? (String) t : ""; }

    /** Presents {@code d}'s offer for catalogue quest {@code key}; false when the screen cannot be shown. */
    public static boolean present(Player p, Dialogue d, int key, String title) {
        if (p == null || d == null || key < 0 || !p.isNative950() || p.getDialogueManager().getDialogue() != d) return false;
        p.getTemporaryAttributtes().put(TITLE, title == null ? "" : title);
        Native950Quests quests = Native950Quests.of(p);
        if (quests == null) return false;
        boolean shown = quests.offer(key, () -> answer(p, d, Dialogue.OPTION_1), () -> answer(p, d, Dialogue.OPTION_2), () -> cancel(p, d));
        if (shown && p.getNative950Dialogues() != null) p.getNative950Dialogues().close();
        return shown;
    }

    /** The overview's button, answered to the conversation as the matching row of the menu it asked for. */
    static void answer(Player p, Dialogue d, int option) {
        if (p.getDialogueManager().getDialogue() == d) d.run(1188, option);
    }

    static void cancel(Player p, Dialogue d) {
        if (p.getDialogueManager().getDialogue() == d) p.getDialogueManager().finishDialogue();
    }

    /** True while the accept bar of a quest is up for this player. */
    public static boolean isOpen(Player p) {
        Native950Quests q = Native950Quests.of(p);
        return q != null && q.isOpen() && q.offeredQuest() >= 0;
    }

    /** The offered quest's key, or -1. */
    public static int offered(Player p) { Native950Quests q = Native950Quests.of(p); return q == null || !q.isOpen() ? -1 : q.offeredQuest(); }
}
