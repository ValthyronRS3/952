package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

/**
 * A small scripted conversation for the farm: NPC, player and plain text pages, and option pages whose choices run an
 * action (paged 4 + "More..." when longer than five). It closes if the player walks more than 16 tiles away.
 */
public final class Native950PofDialogue extends Dialogue {
    static final int NPC = 0, PLAYER = 1, PLAIN = 2, OPTIONS = 3;

    public static final class Page {
        final int type, npc; final String title; final String[] text; final List<String> labels; final List<Runnable> actions;
        Page(int type, int npc, String title, String[] text, List<String> labels, List<Runnable> actions) {
            this.type = type; this.npc = npc; this.title = title; this.text = text; this.labels = labels; this.actions = actions;
        }
    }
    public static Page npcPage(int npc, String... text) { return new Page(NPC, npc, null, text, null, null); }
    public static Page playerPage(String... text) { return new Page(PLAYER, -1, null, text, null, null); }
    public static Page textPage(String... text) { return new Page(PLAIN, -1, null, text, null, null); }
    public static Page options(String title, List<String> labels, List<Runnable> actions) {
        if (labels.size() != actions.size() || labels.isEmpty()) throw new IllegalArgumentException("Bad option page");
        return new Page(OPTIONS, -1, title, null, new ArrayList<>(labels), new ArrayList<>(actions));
    }

    /** Builds an option page from alternating label/action pairs. */
    public static Page choose(String title, Object... pairs) {
        List<String> labels = new ArrayList<>(); List<Runnable> actions = new ArrayList<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) { labels.add((String) pairs[i]); actions.add((Runnable) pairs[i + 1]); }
        return options(title, labels, actions);
    }

    public static void open(Player p, Page... pages) { open(p, Arrays.asList(pages)); }
    public static void open(Player p, List<Page> pages) {
        if (p == null || pages.isEmpty()) return;
        p.getDialogueManager().startDialogue(new Native950PofDialogue(pages));
    }

    /** Test seam: the dialogue a player has open, if it is a farm dialogue. */
    public static Native950PofDialogue current(Player p) {
        Object d = p.getDialogueManager().getDialogue();
        return d instanceof Native950PofDialogue ? (Native950PofDialogue) d : null;
    }

    private final Deque<Page> pages;
    private Page shown; private int page; private WorldTile anchor;
    private Native950PofDialogue(List<Page> pages) { this.pages = new ArrayDeque<>(pages); }

    @Override public void start() { anchor = new WorldTile(player); next(); }

    private void next() {
        shown = pages.poll(); page = 0;
        if (shown == null) { end(); return; }
        show();
    }

    private void show() {
        switch (shown.type) {
            case NPC: sendNPCDialogue(shown.npc, NORMAL, shown.text); break;
            case PLAYER: sendPlayerDialogue(NORMAL, shown.text); break;
            case PLAIN: sendDialogue(shown.text); break;
            default: {
                int first = page * 4, left = shown.labels.size() - first;
                List<String> labels = new ArrayList<>();
                for (int i = 0; i < Math.min(left, left > 5 ? 4 : 5); i++) labels.add(shown.labels.get(first + i));
                if (left > 5) labels.add("More...");
                sendOptionsDialogue(shown.title, labels.toArray(new String[0]));
            }
        }
    }

    /** The labels on the option page being shown (tests), or null. */
    public List<String> shownLabels() {
        if (shown == null || shown.type != OPTIONS) return null;
        int first = page * 4, left = shown.labels.size() - first;
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < Math.min(left, left > 5 ? 4 : 5); i++) labels.add(shown.labels.get(first + i));
        if (left > 5) labels.add("More...");
        return labels;
    }
    public String[] shownText() { return shown == null ? null : shown.text; }

    /** Chooses option {@code index} (0-based on the shown page), exactly as the 1188 option buttons do. */
    public void choose(int index) { run(1188, OPTION_1 + 5 * index); }
    public void proceed() { run(1184, 15); }

    @Override public void run(int face, int component) {
        if (shown == null || player == null || anchor == null || !player.withinDistance(anchor, 16)) { end(); return; }
        if (shown.type != OPTIONS) { next(); return; }
        if (face != 1188 || component < OPTION_1 || (component - OPTION_1) % 5 != 0) return;
        int index = (component - OPTION_1) / 5, first = page * 4, left = shown.labels.size() - first;
        if (left > 5 && index == 4) { page++; show(); return; }
        if (first + index >= shown.actions.size()) { end(); return; }
        Runnable action = shown.actions.get(first + index);
        boolean more = !pages.isEmpty();
        if (!more) end();
        action.run();
        if (more && player.getDialogueManager().getDialogue() == this) next();
    }

    @Override public void finish() { }
}
