package com.rs.game.player.client;

import com.rs.game.player.dialogue.Dialogue;

/**
 * Chatbox settings for a drop cleaner ({@link Native950DropCleaners}): the categories in pages of four,
 * each marked on/off, then "Select all", "Clear all" and "Done" on the last page. Every pick applies at
 * once and redraws the same page.
 */
public final class Native950DropCleanerDialogue extends Dialogue {
    private static final int PER_PAGE = 4;
    private final Native950DropCleaners.Kind kind;
    private int page;
    public Native950DropCleanerDialogue(Native950DropCleaners.Kind kind) { this.kind = kind; }

    /** Categories followed by the two bulk actions. */
    private int entries() { return kind.categories() + 2; }
    private int pages() { return (entries() + PER_PAGE - 1) / PER_PAGE; }

    @Override public void start() { page = 0; send(); }

    private String label(int entry) {
        if (entry == kind.categories()) return "Select all.";
        if (entry == kind.categories() + 1) return "Clear all.";
        return kind.labels[entry] + ": " + (Native950DropCleaners.selected(player, kind, entry) ? "ON" : "off");
    }

    private void send() {
        int first = page * PER_PAGE, last = Math.min(entries(), first + PER_PAGE);
        String[] options = new String[last - first + 1];
        for (int i = first; i < last; i++) options[i - first] = label(i);
        options[options.length - 1] = page + 1 < pages() ? "More options." : "Done.";
        sendOptionsDialogue(kind.name + " settings", options);
    }

    @Override public void run(int interfaceId, int componentId) {
        int index = componentId == OPTION_1 ? 0 : componentId == OPTION_2 ? 1 : componentId == OPTION_3 ? 2
                : componentId == OPTION_4 ? 3 : componentId == OPTION_5 ? 4 : -1;
        int first = page * PER_PAGE, count = Math.min(entries(), first + PER_PAGE) - first;
        if (index < 0 || index > count) { end(); return; }
        if (index == count) {
            if (page + 1 < pages()) { page++; send(); return; }
            end(); return;
        }
        int entry = first + index;
        if (entry == kind.categories()) Native950DropCleaners.selectAll(player, kind, true);
        else if (entry == kind.categories() + 1) Native950DropCleaners.selectAll(player, kind, false);
        else Native950DropCleaners.toggle(player, kind, entry);
        send();
    }

    @Override public void finish() { }
}
