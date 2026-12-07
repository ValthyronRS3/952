package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * SKILLS15 Smithing: a small transcript-shaped conversation (wiki "Transcript:" pages) rendered with the real native dialogue
 * pages (NPC chathead, player chathead, message box, option list). A script is an ordered list of steps with anchors:
 * <ul>
 *   <li>{@code npc}/{@code player}/{@code message} show one page and continue with the next step;</li>
 *   <li>{@code options} shows the option page; each option names the anchor it jumps to;</li>
 *   <li>{@code action} runs server work (purchase, interface) and continues; {@code jump} picks the next anchor (or ends);</li>
 *   <li>{@code end} closes the conversation.</li>
 * </ul>
 * Every page re-checks that the player is still beside the NPC, so walking away ends the conversation.
 */
final class Native950SmithingSkills15Talk extends Dialogue {
    static final class Step {
        final char kind; final String[] text; final String[] targets; final Consumer<Player> action; final Function<Player, String> jump; final int emote;
        Step(char kind, int emote, String[] text, String[] targets, Consumer<Player> action, Function<Player, String> jump) {
            this.kind = kind; this.emote = emote; this.text = text; this.targets = targets; this.action = action; this.jump = jump;
        }
    }
    /** Builder of one conversation. */
    static final class Script {
        final List<Step> steps = new ArrayList<>(); final Map<String, Integer> anchors = new HashMap<>();
        Script anchor(String name) { if (anchors.put(name, steps.size()) != null) throw new IllegalStateException("Duplicate anchor " + name); return this; }
        Script npc(String... lines) { return npc(NORMAL, lines); }
        Script npc(int emote, String... lines) { steps.add(new Step('N', emote, lines, null, null, null)); return this; }
        Script player(String... lines) { steps.add(new Step('P', NORMAL, lines, null, null, null)); return this; }
        Script message(String... lines) { steps.add(new Step('M', 0, lines, null, null, null)); return this; }
        /** {@code pairs} = label, anchor, label, anchor, ... (title first). */
        Script options(String title, String... pairs) {
            if (pairs.length % 2 != 0 || pairs.length < 4 || pairs.length > 10) throw new IllegalArgumentException("Option pairs");
            String[] labels = new String[pairs.length / 2 + 1], targets = new String[pairs.length / 2];
            labels[0] = title; for (int i = 0; i < targets.length; i++) { labels[i + 1] = pairs[2 * i]; targets[i] = pairs[2 * i + 1]; }
            steps.add(new Step('O', 0, labels, targets, null, null)); return this;
        }
        Script action(Consumer<Player> action) { steps.add(new Step('A', 0, null, null, action, null)); return this; }
        /** Continue at the anchor the function returns; null ends the conversation. */
        Script jump(Function<Player, String> jump) { steps.add(new Step('J', 0, null, null, null, jump)); return this; }
        Script go(String anchor) { return jump(p -> anchor); }
        Script end() { return jump(p -> null); }
    }

    private final NPC npc; private final int chathead; private final Script script; private int at = -1;
    /** Each option page's targets as shown (option pages may be built with conditional labels). */
    Native950SmithingSkills15Talk(NPC npc, int chathead, Script script) { this.npc = npc; this.chathead = chathead; this.script = script; }

    private boolean alive() {
        return player != null && !player.hasFinished() && !player.isDead() && (npc == null || !npc.hasFinished() && player.withinDistance(npc, 6));
    }
    @Override public void start() { show(0); }
    @Override public void run(int interfaceId, int componentId) {
        if (!alive() || at < 0 || at >= script.steps.size()) { end(); return; }
        Step s = script.steps.get(at);
        if (s.kind == 'O') {
            int[] ids = {OPTION_1, OPTION_2, OPTION_3, OPTION_4, OPTION_5};
            for (int i = 0; i < s.targets.length; i++) if (componentId == ids[i]) { go(s.targets[i]); return; }
            end(); return;
        }
        show(at + 1);
    }
    private void go(String anchor) {
        Integer i = anchor == null ? null : script.anchors.get(anchor);
        if (i == null) { end(); return; }
        show(i);
    }
    private void show(int index) {
        for (int guard = 0; guard < 64; guard++) {
            if (!alive() || index < 0 || index >= script.steps.size()) { end(); return; }
            at = index; Step s = script.steps.get(index);
            switch (s.kind) {
                case 'N': sendNPCDialogue(chathead, s.emote, s.text); return;
                case 'P': sendPlayerDialogue(s.emote, s.text); return;
                case 'M': sendDialogue(s.text); return;
                case 'O': sendOptionsDialogue(s.text[0], Arrays.copyOfRange(s.text, 1, s.text.length)); return;
                case 'A': s.action.accept(player); if (player.getDialogueManager().getDialogue() != this) return; index++; continue; // an action may start the next conversation
                case 'J': { String target = s.jump.apply(player); Integer i = target == null ? null : script.anchors.get(target); if (i == null) { end(); return; } index = i; continue; }
                default: end(); return;
            }
        }
        end();
    }
    @Override public void finish() { }
    /** The step index shown (acceptance surface). */
    int at() { return at; }
}
