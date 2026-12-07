package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * DIALOGUE-UI: the retail "Select an option" window, interface 720, for choices retail no longer asks in the
 * chatbox. Patch Notes (31 October 2016): "Various multi-option teleport jewelry have been put into a standard
 * interface, rather than dialogue options" (ring of wealth, amulet of glory, combat bracelet, necklace of
 * skills, ...); Patch Notes (28 November 2016): "Slayer and ferocious rings now use the new teleport menu".
 * The wiki's "Amulet of glory options.png", "Ring of duelling options.png", "Skills necklace options.png" and
 * "Games necklace options.png" show this window: the frame title "Select an option", a subtitle ("Where would
 * you like to teleport to?" / "Choose teleport destination.") and numbered rows, ending "Nowhere".
 *
 * <p><b>Client contract</b> (the same one {@link Native950ArchaeologyTeleportUi} proved live): the window mounts
 * in the small central slot 1007 (wrapper 1477:733, host 1477:736, {@link Native950InventionScreens#openCentral}).
 * Server script 10890 {@code (count, disabledMask, subtitle, label1, tooltip1, ..., label10, tooltip10)} numbers
 * the rows "1. " to "0. ", greys out the rows whose bit {@code 1 << row} is set (row 1 first) and sizes the window;
 * 10893(1) arms the number keys (script 10894 -> 12778, which refuses a greyed row). Rows answer as a
 * RESUME_PAUSEBUTTON on 720:1/20/23/.../44 (IF_SETEVENTS mask 1); the frame's close is 720:18 op 1.
 *
 * <p>More than ten rows are paged like the wiki's "Slayer cape options.png" ("Choose a slayer master"): nine rows
 * and a tenth, "Next page", that turns the page (and wraps to the first). Every reply re-checks that this exact window is
 * still the mounted one, on the same channel, and that the owner's guard still holds; a choice closes the
 * window before its action runs, so an action never runs twice.
 */
public final class Native950OptionSelector {
    static final int FACE = 720, CLOSE = 18, WIDTH = 512, HEIGHT = 333;
    /** Row k answers on {@code BUTTONS[k]} (720:1, then 720:20 + 3(k-1)). */
    static final int[] BUTTONS = {1, 20, 23, 26, 29, 32, 35, 38, 41, 44};
    public static final int MAX_ROWS = 10;
    public static final String MORE = "Next page";
    /** The retail subtitles. */
    public static final String WHERE = "Where would you like to teleport to?", CHOOSE = "Choose teleport destination.";
    static final String PINS = "/native950/option-selector-ui-950.properties";
    private static final Object KEY = new Object(), BUSY = new Object();

    private Native950OptionSelector() { }

    /** One row. A disabled row is drawn greyed out with its tooltip and cannot be chosen. */
    public static final class Row {
        final String label, tooltip; final boolean enabled; final Runnable action;
        private Row(String label, String tooltip, boolean enabled, Runnable action) {
            if (label == null || label.isEmpty()) throw new IllegalArgumentException("A selector row needs a label");
            this.label = label; this.tooltip = tooltip == null ? "" : tooltip; this.enabled = enabled; this.action = action;
        }
        /** A row that runs {@code action} when chosen (after the window has closed). */
        public static Row of(String label, Runnable action) { return new Row(label, "", true, action); }
        /** A greyed-out row; {@code why} is its tooltip. */
        public static Row disabled(String label, String why) { return new Row(label, why, false, null); }
        /** The retail "Nowhere" row: closes the window and does nothing else. */
        public static Row nowhere() { return new Row("Nowhere", "", true, null); }
    }

    static final class View {
        final String subtitle; final List<Row> rows; final BooleanSupplier guard; final Channel channel; final Thread owner;
        Native950InventionScreens.Central central; int page, settle = 2;
        View(Player p, String subtitle, List<Row> rows, BooleanSupplier guard) {
            this.subtitle = subtitle; this.rows = Collections.unmodifiableList(new ArrayList<>(rows)); this.guard = guard;
            channel = p.getRealChannel(); owner = Thread.currentThread();
        }
        int pages() { return rows.size() <= MAX_ROWS ? 1 : (rows.size() + MAX_ROWS - 2) / (MAX_ROWS - 1); }
        int first() { return rows.size() <= MAX_ROWS ? 0 : page * (MAX_ROWS - 1); }
        boolean lastPage() { return pages() <= 1 || page >= pages() - 1; }
        /**
         * Rows on this page. Intermediate pages reserve the last slot for {@link #MORE}; the last page
         * shows every remaining row (so a trailing "Back" is reachable instead of a dead "Next page").
         */
        int count() {
            if (rows.size() <= MAX_ROWS) return rows.size();
            int remaining = rows.size() - first();
            if (lastPage()) return Math.min(MAX_ROWS, remaining);
            return Math.min(MAX_ROWS - 1, remaining) + 1;
        }
        boolean moreRow(int shown) {
            return rows.size() > MAX_ROWS && !lastPage() && shown == count() - 1;
        }
        Row row(int shown) { return moreRow(shown) ? null : rows.get(first() + shown); }
    }

    static View view(Player p) { Object v = p == null ? null : p.getTemporaryAttributtes().get(KEY); return v instanceof View ? (View) v : null; }

    /** True while this selector owns the central 720 window. */
    public static boolean isOpen(Player p) { View v = view(p); return v != null && owns(p, v); }

    static boolean owns(Player p, View v) {
        return v.central != null && v.central == Native950InventionScreens.central(p) && Native950InventionScreens.isOpen(p, FACE);
    }

    static boolean current(Player p, View v) {
        return view(p) == v && owns(p, v) && v.owner == Thread.currentThread() && v.channel == p.getRealChannel()
                && Native950InventionScreens.live(p) && (v.guard == null || v.guard.getAsBoolean());
    }

    /** A guard for owners without a claim of their own: the player stays on the tile, under the same controller. */
    public static BooleanSupplier stationary(Player p) {
        com.rs.game.WorldTile at = new com.rs.game.WorldTile(p);
        Object controller = p.getControlerManager().getControler();
        return () -> at.matches(p) && controller == p.getControlerManager().getControler() && !p.isDead() && !p.isLocked();
    }

    /** False when the window could not be shown (no live client, or another feature holds the central slot). */
    public static boolean open(Player p, String subtitle, List<Row> rows, BooleanSupplier guard) {
        return open(p, subtitle, rows, guard, WIDTH, HEIGHT);
    }

    /** Same as {@link #open(Player, String, List, BooleanSupplier)} with a custom central window size. */
    public static boolean open(Player p, String subtitle, List<Row> rows, BooleanSupplier guard, int width, int height) {
        if (p == null || rows == null || rows.isEmpty() || !Native950InventionScreens.live(p) || p.getTemporaryAttributtes().containsKey(BUSY)) return false;
        if (!Native950InventionScreens.centralFree(p) || guard != null && !guard.getAsBoolean()) return false;
        if (width < 200 || height < 160) return false;
        verify();
        Native950InventionScreens.openCentral(p, FACE, width, height);
        View v = new View(p, subtitle == null ? "" : subtitle, rows, guard);
        v.central = Native950InventionScreens.central(p);
        p.getTemporaryAttributtes().put(KEY, v);
        for (int child : BUTTONS) send(p, Native950Packets.interfaceEvents(FACE, child, -1, -1, 1));
        send(p, Native950Packets.interfaceEvents(FACE, CLOSE, -1, -1, 2));
        render(p, v);
        return true;
    }

    static void render(Player p, View v) {
        Object[] args = new Object[23];
        int n = v.count(), mask = 0;
        args[0] = n;
        args[2] = v.subtitle;
        for (int shown = 0; shown < MAX_ROWS; shown++) {
            String label = "", tip = "";
            if (shown < n) {
                Row row = v.row(shown);
                if (row == null) label = MORE;
                else { label = row.label; tip = row.tooltip; if (!row.enabled) mask |= 1 << (shown + 1); }
            }
            args[3 + 2 * shown] = label;
            args[4 + 2 * shown] = tip;
        }
        args[1] = mask;
        send(p, Native950Packets.runClientScript(10890, args));
        send(p, Native950Packets.runClientScript(10893, 1));
    }

    /** RESUME_PAUSEBUTTON on a row. True when this selector owns interface 720. */
    public static boolean dialogue(Player p, Native950Actions.DialogueClickAction a) {
        View v = view(p);
        if (a.interfaceId() != FACE || v == null) return false;
        if (!owns(p, v)) { close(p); return false; }
        if (!current(p, v)) { close(p); return true; }
        if (a.slot() != -1 || p.getTemporaryAttributtes().containsKey(BUSY)) return true;
        int shown = -1;
        for (int i = 0; i < BUTTONS.length; i++) if (BUTTONS[i] == a.componentId()) shown = i;
        if (shown < 0 || shown >= v.count()) return true;
        p.getTemporaryAttributtes().put(BUSY, Boolean.TRUE);
        try {
            if (!p.getControlerManager().processButtonClick(FACE, a.componentId(), -1, -1, PacketRepository.ACTION_BUTTON1_PACKET) || !current(p, v)) return true;
            if (v.moreRow(shown)) {
                v.page = Math.min(v.page + 1, v.pages() - 1);
                render(p, v);
                return true;
            }
            Row row = v.row(shown);
            if (row == null) return true;
            if (!row.enabled) {
                if (row.tooltip != null && !row.tooltip.isEmpty()) p.sendMessage(row.tooltip);
                return true;
            }
            // Drop BUSY before the action so a row can open another selector (prestige shop categories).
            Runnable action = row.action;
            close(p);
            p.getTemporaryAttributtes().remove(BUSY);
            if (action != null) action.run();
            return true;
        } finally {
            p.getTemporaryAttributtes().remove(BUSY);
        }
    }

    /** The frame's close button (720:18). */
    static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        View v = view(p);
        if (a.interfaceId() != FACE || v == null) return false;
        if (!owns(p, v)) { close(p); return false; }
        if (a.componentId() == CLOSE && a.option() == 1 && a.slot() == -1 && a.itemId() == -1) close(p);
        return true;
    }

    /** Once per tick: retire a stale window; re-render once after the client settled the new window. */
    static void tick(Player p) {
        View v = view(p);
        if (v == null) return;
        if (!current(p, v)) { close(p); return; }
        if (v.settle > 0 && --v.settle == 0) render(p, v);
    }

    /**
     * Same WASD recovery as {@code Native950Interactions.closeBank}: the screen's onLoad binds
     * keyboard contexts that {@code IF_CLOSESUB} does not release, so camera WASD stays swallowed
     * until script 8841 clears them. CS10892 (pinned for interface 720) is {@code 8841(13, 1)} with
     * no unbind path; CS1364 while the central slot is visible binds modal context 18. Release both
     * first, then disarm number keys and tear down the host.
     */
    public static void close(Player p) {
        View v = view(p);
        if (v == null) return;
        p.getTemporaryAttributtes().remove(KEY);
        boolean tearDown = owns(p, v) || (Native950InventionScreens.central(p) != null
                && Native950InventionScreens.central(p).iface == FACE);
        send(p, Native950Packets.runClientScript(8841, 13, 0));
        send(p, Native950Packets.runClientScript(8841, 18, 0));
        send(p, Native950Packets.runClientScript(10893, 0));
        if (tearDown) Native950InventionScreens.closeCentral(p, FACE);
    }

    static void verify() { Native950QuestPinFile.verify(PINS); }

    static void send(Player p, Native950Packets.Packet packet) { Native950InventionScreens.send(p, packet); }
}
