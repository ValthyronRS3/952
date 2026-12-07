package com.rs.game.player.client;

import com.rs.game.player.dialogue.Dialogue;
import io.netty.channel.Channel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * A transcript-shaped conversation for the round-6 quests (Ernest the Chicken, Gertrude's Cat): a list of
 * speech lines, message boxes, option menus and actions, played one page per Continue exactly as the wiki
 * {@code Transcript:} pages lay them out, instead of a hand-numbered page switch per NPC.
 *
 * <p>Every page is re-checked before it renders and before any reply is acted on: the dialogue must still
 * be the player's current one, on the same channel, and the owner's {@code guard} (reach to the NPC, the
 * quest stage the conversation was opened for) must still hold. A stale, walked-away or replayed reply ends
 * the conversation; an action never runs twice because the reply is consumed before it is acted on.</p>
 */
final class Native950QuestScript extends Dialogue {
    /** One step of a script. */
    interface Step { }

    /** A speech page: an NPC chathead ({@code npc >= 0}), the player ({@code npc == PLAYER}) or a message box ({@code npc == BOX}). */
    static final class Say implements Step {
        final int npc; final String text; final Runnable presented;
        Say(int npc, String text) { this(npc, text, null); }
        Say(int npc, String text, Runnable presented) { this.npc = npc; this.text = text; this.presented = presented; }
    }
    /** An option menu; branch {@code i} runs when option {@code i} is picked, then the script continues after the menu. */
    static final class Menu implements Step {
        final String title; final String[] labels; final List<List<Step>> branches;
        /** DIALOGUE-UI: the catalogue quest an {@link #accept} menu offers (its Quest Overview accept screen), else -1. */
        final int offerKey;
        Menu(String title, String[] labels, List<List<Step>> branches) { this(title, labels, branches, -1); }
        Menu(String title, String[] labels, List<List<Step>> branches, int offerKey) { this.title = title; this.labels = labels; this.branches = branches; this.offerKey = offerKey; }
    }
    /** An action run when reached. It returns the steps to play next (spliced in), or null to continue. */
    static final class Act implements Step {
        final Supplier<List<Step>> action;
        Act(Supplier<List<Step>> action) { this.action = action; }
    }
    /** The chatbox item box (interface 1189): the item's model beside {@code text}, one Continue. */
    static final class ItemBox implements Step {
        final int item; final String text;
        ItemBox(int item, String text) { this.item = item; this.text = text; }
    }
    /** Ends the conversation. */
    static final Step END = new Step() { };
    static final int PLAYER = -1, BOX = -2;

    static Step say(int id, String text) { return new Say(id, text); }
    /** A localized owner receipt after this NPC page is actually presented. */
    static Step say(int id, String text, Runnable presented) { return new Say(id, text, presented); }
    static Step me(String text) { return new Say(PLAYER, text); }
    static Step box(String text) { return new Say(BOX, text); }
    /** quests100: "You find a key" with the key's model (Native950QuestPresentation.itemDialogue). */
    static Step item(int itemId, String text) { return new ItemBox(itemId, text); }
    static Step act(Supplier<List<Step>> action) { return new Act(action); }
    static Step perform(Runnable action) { return new Act(() -> { action.run(); return null; }); }
    static List<Step> steps(Step... steps) { return new ArrayList<>(Arrays.asList(steps)); }
    static List<Step> join(List<Step> first, List<Step> then) { List<Step> out = new ArrayList<>(first); out.addAll(then); return out; }
    @SafeVarargs static Step menu(String title, String[] labels, List<Step>... branches) {
        if (labels.length != branches.length || labels.length < 1 || labels.length > 5) throw new IllegalArgumentException("menu shape");
        return new Menu(title, labels, Collections.unmodifiableList(Arrays.asList(branches)));
    }
    static String[] labels(String... labels) { return labels; }

    /**
     * QUESTS100: the standard quest-start menu. "Accept Quest" runs {@link Native950QuestRegistry#start} (the cache
     * requirement gate, then the quest's own start) and continues with {@code accepted} only when it started;
     * "Not Right Now" plays {@code declined}. DIALOGUE-UI: presented as retail does, on the quest's Quest Overview
     * with its accept bar (1500:408/410 Accept Quest, 405/407 Not Right Now; {@link Native950QuestOffer}); the chatbox
     * menu remains only for a session that cannot show the overview.
     */
    static Step accept(com.rs.game.player.Player p, int key, String title, List<Step> accepted, List<Step> declined) {
        Menu menu = (Menu) menu(title, labels("Accept Quest", "Not Right Now"),
                join(steps(act(() -> Native950QuestRegistry.start(p, key) ? null : steps(END))), accepted), declined);
        return new Menu(menu.title, menu.labels, menu.branches, key);
    }

    private static final class Frame { final List<Step> steps; int at; Frame(List<Step> steps) { this.steps = steps; } }

    private final Supplier<List<Step>> script;
    private final BooleanSupplier guard;
    private final Deque<Frame> stack = new ArrayDeque<>();
    private Menu pending;
    private int waitingFace = -1;
    private Channel owner;

    /**
     * @param script built when the conversation starts, so it reads the stage at that moment
     * @param guard  re-checked before every page and reply (reach, the stage the page belongs to)
     */
    Native950QuestScript(Supplier<List<Step>> script, BooleanSupplier guard) { this.script = script; this.guard = guard; }

    private boolean alive() {
        return player.getDialogueManager().getDialogue() == this && owner == player.getRealChannel() && guard.getAsBoolean();
    }
    private void closeOwned() { if (player.getDialogueManager().getDialogue() == this) end(); }

    @Override public void start() {
        owner = player.getRealChannel();
        if (!alive()) { closeOwned(); return; }
        List<Step> steps = script.get();
        if (steps == null || steps.isEmpty()) { closeOwned(); return; }
        stack.push(new Frame(steps));
        advance();
    }

    @Override public void run(int interfaceId, int componentId) {
        if (!alive()) { closeOwned(); return; }
        if (pending != null) {
            if (interfaceId != 1188 || componentId < OPTION_1 || (componentId - OPTION_1) % 5 != 0) return;
            int choice = (componentId - OPTION_1) / 5;
            if (choice >= pending.labels.length) return;
            Menu menu = pending; pending = null;
            stack.push(new Frame(menu.branches.get(choice)));
            advance();
            return;
        }
        if (interfaceId != waitingFace || componentId != (interfaceId == 1186 ? 8 : interfaceId == 1189 ? 20 : 15)) return;
        waitingFace = -1;
        advance();
    }

    private void advance() {
        while (true) {
            if (!alive()) { closeOwned(); return; }
            Frame frame = stack.peek();
            if (frame == null) { end(); return; }
            if (frame.at >= frame.steps.size()) { stack.pop(); continue; }
            if (stack.size() > 64) { end(); return; } // menus that lead back to each other cannot grow the stack without bound
            Step step = frame.steps.get(frame.at++);
            if (step == END) { end(); return; }
            if (step instanceof Act) {
                List<Step> next = ((Act) step).action.get();
                if (player.getDialogueManager().getDialogue() != this) return; // the action ended or replaced the conversation
                if (next != null && !next.isEmpty()) stack.push(new Frame(next));
                continue;
            }
            if (step instanceof Menu) {
                pending = (Menu) step;
                if (pending.offerKey >= 0 && Native950QuestOffer.present(player, this, pending.offerKey, pending.title)) return; // DIALOGUE-UI
                sendOptionsDialogue(pending.title, pending.labels);
                return;
            }
            if (step instanceof ItemBox) {
                ItemBox box = (ItemBox) step;
                if (!Native950QuestPresentation.itemDialogue(player, box.item, box.text)) { end(); return; }
                waitingFace = 1189;
                return;
            }
            Say say = (Say) step;
            if (say.npc == PLAYER) { sendPlayerDialogue(NORMAL, say.text); waitingFace = 1191; }
            else if (say.npc == BOX) { sendDialogue(say.text); waitingFace = 1186; }
            else { sendNPCDialogue(say.npc, NORMAL, say.text); waitingFace = 1184; if (say.presented != null && alive()) say.presented.run(); }
            return;
        }
    }

    @Override public void finish() { stack.clear(); pending = null; }
}
