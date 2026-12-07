package com.rs.game.player.dialogue.impl;

import com.rs.game.npc.NPC;
import com.rs.game.player.client.Native950AchievementFaladorEasy;
import com.rs.game.player.client.Native950LeaguesLumbridge;
import com.rs.game.player.client.Native950MonasteryHeal;
import com.rs.game.player.client.Native950Transcripts;
import com.rs.game.player.client.Native950TranscriptText;
import com.rs.game.player.dialogue.Dialogue;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Plays one NPC's wiki transcript: the current node's lines one chatbox page each, then its
 * option page (the same 1188 surface the Slayer and Cook conversations use), then the chosen
 * branch, until a node with nothing left ends the conversation. Started only by
 * {@link Native950Transcripts#start} with parameters {@code (NPC, Conversation, View)}; every page
 * re-checks {@link Native950Transcripts#near} so a moved, dead, replaced or out-of-reach NPC ends
 * the conversation instead of letting a stale page continue.
 *
 * <p>The {@code View} is the conversation resolved for THIS player: {@code {{Tcond}}} alternatives
 * were decided once, when the conversation started, so a quest that completes or an item that is
 * dropped halfway through a conversation cannot reshuffle the page the player is reading.
 *
 * <p>A third speaker (an NPC interjecting) gets its own head when the speaker name resolves to a
 * placed 950 identity ({@link Native950Transcripts#speakerNpc}); otherwise it keeps the plain
 * message box, which is honest, rather than borrowing the wrong head.
 */
public class Native950TranscriptD extends Dialogue {
    private NPC npc;
    private Native950Transcripts.Conversation conversation;
    private Native950Transcripts.View view;
    private int node, index, depth;
    private boolean choosing;
    private Object socialReceipt;

    @Override
    public void start() {
        npc = parameters != null && parameters.length > 0 && parameters[0] instanceof NPC ? (NPC) parameters[0] : null;
        conversation = parameters != null && parameters.length > 1
                && parameters[1] instanceof Native950Transcripts.Conversation
                ? (Native950Transcripts.Conversation) parameters[1] : null;
        view = parameters != null && parameters.length > 2 && parameters[2] instanceof Native950Transcripts.View
                ? (Native950Transcripts.View) parameters[2] : null;
        if (view == null && conversation != null)
            view = conversation.resolve(new Native950Transcripts.PlayerState(player));
        node = 0; index = 0; depth = 0; choosing = false;
        if (conversation == null || view == null || view.silent()
                || !Native950Transcripts.near(player, npc)) { end(); return; }
        socialReceipt = Native950Transcripts.socialTalkReceipt(player, npc, this);
        show();
    }

    @Override
    public void run(int interfaceId, int componentId) {
        if (conversation == null || view == null || !Native950Transcripts.near(player, npc)) { end(); return; }
        Native950Transcripts.Page current = view.node(node);
        if (choosing) {
            choosing = false;
            int choice = interfaceId == 1188 ? componentAsIndex(componentId) : -1;
            if (choice < 0 || choice >= current.options.size()) { end(); return; }
            node = current.options.get(choice).target;
            index = 0;
            depth++;
            show();
            return;
        }
        index++;
        show();
    }

    private void show() {
        Native950Transcripts.Page current = view.node(node);
        if (index < current.lines.size()) {
            Native950Transcripts.Line line = current.lines.get(index);
            if (line.action != null) { act(line.action); return; }
            render(line);
            return;
        }
        if (!current.options.isEmpty() && depth < Native950Transcripts.MAX_DEPTH) {
            List<Native950Transcripts.Option> options = current.options;
            if (options.size() == 1 && advancesWithoutAsking(options.get(0))) {
                // Round 7: the client has no one-row menu (script 3882 draws five rows for a count
                // of 1), and RS3 never offers a one-row choice: go on as if it had been chosen.
                node = options.get(0).target;
                index = 0;
                depth++;
                ADVANCED.incrementAndGet();
                show();
                return;
            }
            // The loader proves no resolution exceeds interface 1188's five option rows; clamp
            // anyway so a table defect can never throw out of Native950Dialogues.options.
            int shown = Math.min(options.size(), Native950Transcripts.MAX_OPTIONS);
            String[] labels = new String[shown];
            for (int i = 0; i < labels.length; i++) labels[i] = personalise(options.get(i).label);
            choosing = true;
            sendOptionsDialogue(current.prompt == null ? Native950Transcripts.DEFAULT_PROMPT : personalise(current.prompt), labels);
            return;
        }
        end();
    }

    /**
     * Round 7: a page that resolves to ONE option. The client cannot draw a one-row menu (script
     * 3882) and RS3 never offers one, so the option is either passed straight through, as if it had
     * been chosen, or said: drawn as the player's own line
     * ({@link com.rs.game.player.client.Native950Dialogues#options} with one option), whose Continue
     * arrives here as the click on row 1. Which one follows how the wiki writes the choice:
     * <ol>
     * <li>a branch that starts by opening a store or buying something is said - the player still
     *     chooses to spend with a click;</li>
     * <li>a menu TOPIC ("Talk about something else.", "Ask about the Mountain Camp.", "[More...]")
     *     is passed through: it is a menu label, not words anyone says;</li>
     * <li>a branch that is an ending is said ("Farewell."): the label is all that is left;</li>
     * <li>a branch whose first line is the Player's is passed through: the wiki writes the player's
     *     own words there;</li>
     * <li>anything else is said, because the NPC's first line answers it ("Do you have anything of
     *     value which I can have?" - "Are you asking for free stuff?").</li>
     * </ol>
     */
    public static boolean advancesWithoutAsking(Native950Transcripts.View view, Native950Transcripts.Option option) {
        Native950Transcripts.Page target = view.node(option.target);
        if (!target.lines.isEmpty() && target.lines.get(0).action != null) return false;
        if (MENU_TOPIC.matcher(option.label.trim()).find()) return true;
        if (target.isEnd()) return false;
        return !target.lines.isEmpty() && Native950Transcripts.PLAYER.equalsIgnoreCase(target.lines.get(0).speaker);
    }

    /** A menu label that names a topic or an action rather than words the player says. */
    private static final Pattern MENU_TOPIC = Pattern.compile(
            "^(?:(?:talk|ask|chat|speak|enquire|inquire)\\b[^.?!]*?\\babout\\b|about\\b|find out about\\b|general chat\\b"
                    + "|other things\\b|select an option\\b|\\[)", Pattern.CASE_INSENSITIVE);

    private boolean advancesWithoutAsking(Native950Transcripts.Option option) { return advancesWithoutAsking(view, option); }

    private static final java.util.concurrent.atomic.AtomicLong ADVANCED = new java.util.concurrent.atomic.AtomicLong();

    /** One-option pages passed without a menu since the JVM began (the acceptance reads it). */
    public static long advancedWithoutMenu() { return ADVANCED.get(); }

    /**
     * Round 6: a wiki {@code {{Tact}}} the transcript performs. A store opens in place of the
     * conversation (the conversation ends first, so the shop's own dialogue gate sees none); a
     * purchase that happens continues with the page after it ("You buy a kebab."), and a refused one
     * ends the conversation with the refusal the player has just been sent.
     */
    private void act(Native950Transcripts.Action action) {
        if (action.kind == Native950Transcripts.Action.Kind.SHOP) {
            NPC target = npc;
            end();
            Native950Transcripts.perform(player, target, action);
            return;
        }
        if (!Native950Transcripts.perform(player, npc, action)) { end(); return; }
        index++;
        show();
    }

    private void render(Native950Transcripts.Line line) {
        String text = personalise(line.text);
        if (Native950Transcripts.PLAYER.equalsIgnoreCase(line.speaker)) { sendPlayerDialogue(NORMAL, text); return; }
        if (Native950Transcripts.MESSAGE.equals(line.speaker)) { sendDialogue(text); return; }
        if (line.speaker.equalsIgnoreCase(conversation.name) || line.speaker.equalsIgnoreCase(npc.getName())
                || ownShortName(line.speaker)) {
            sendNPCDialogue(npc.getId(), NORMAL, text);
            Native950Transcripts.socialSpoken(socialReceipt, text);
            Native950MonasteryHeal.onSpoken(player, npc, conversation.name, node, text);
            Native950AchievementFaladorEasy.crestSpoken(player, npc, text);
            return;
        }
        int speaker = Native950Transcripts.speakerNpc(line.speaker);
        // The chatbox title comes from the id's own 950 definition, so a head is only lent when
        // the cache still calls that id by this speaker's name (checked at startup).
        if (speaker >= 0) sendNPCDialogue(speaker, NORMAL, text);
        else sendDialogue(line.speaker + ": " + text); // No head to lend, so a plain box.
    }

    /**
     * Round 6: the wiki often names the conversation's own NPC by the last word of its name
     * ("Clerk:" on Transcript:Grand Exchange clerk, "Tutor:") or with a variant suffix ("Sophanem
     * guard (male/female):"). Those lines are the NPC's own and get its head, not a plain box.
     */
    private boolean ownShortName(String speaker) {
        String name = npc.getName() == null ? "" : npc.getName().toLowerCase(java.util.Locale.ROOT);
        String said = speaker.trim().toLowerCase(java.util.Locale.ROOT);
        return !name.isEmpty() && said.length() >= 3
                && (name.endsWith(" " + said) || said.startsWith(name + " ("));
    }

    /** Resolve supported gender pairs in either source order; preserve unrelated state choices. */
    private String personalise(String text) {
        boolean male = player.getAppearence() == null || player.getAppearence().isMale();
        return Native950LeaguesLumbridge.age(player, npc, Native950TranscriptText.personalise(text, male, player.getDisplayName()));
    }

    /** Where the conversation is; the acceptance reads it to prove the branch that was taken. */
    public int node() { return node; }
    /** The table key this conversation was loaded under ("Hans", "id:7873"), for the input log. */
    public String conversationName() { return conversation == null ? null : conversation.name; }
    public int depth() { return depth; }
    public boolean choosing() { return choosing; }
    /** This player's resolved conversation, so a test can assert which variant survived. */
    public Native950Transcripts.View view() { return view; }

    @Override
    public void finish() { choosing = false; }
}
