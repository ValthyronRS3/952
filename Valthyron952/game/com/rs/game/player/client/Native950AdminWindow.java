package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.Objects;

/** A central, three-column workbench built from the current client's native UI primitives. */
public final class Native950AdminWindow {
    public static final int FACE = 1312, CANVAS = 0, BACKGROUND = 2, INPUT_HOST = 7;
    private static final int SHIELD_PARENT = 3, CLICK_SHIELD = 4;
    public static final int WIDTH = 800, HEIGHT = 540, CATEGORY_COUNT = 14, TOOL_COUNT = 10;
    public static final int CATEGORY_BASE = 0, TOOL_BASE = 20;
    public static final int RUN = 120, FAVOURITE = 121, SEARCH = 122, PREVIOUS = 123,
            NEXT = 124, CLOSE = 125, ARGUMENT = 126, REFRESH = 127, CLEAR = 128;
    private static final int FONT = 27, GOLD = 0xe1c481, LIGHT = 0xd9e7ee, MUTED = 0x94a9b5, CYAN = 0x64e4ed;
    private final Player player;
    private final Channel channel;
    private final Runnable verifier;
    private Native950InventionScreens.Central token;
    private final boolean[] enabled = new boolean[33];

    public static final class Model {
        public String[] categories = new String[0], tools = new String[0];
        public int selectedCategory = -1, selectedTool = -1, page, pages = 1;
        public String heading = "Select a tool", details = "", status = "", runLabel = "Run tool",
                favoriteLabel = "Add favourite", argumentLabel = "Set arguments";
        public boolean runEnabled, argumentEnabled, inputOpen, favoriteEnabled = true;
    }

    public Native950AdminWindow(Player player, Channel channel) {
        this(player, channel, Native950AdminWindow::verify);
    }
    Native950AdminWindow(Player player, Channel channel, Runnable verifier) {
        this.player = Objects.requireNonNull(player); this.channel = Objects.requireNonNull(channel);
        this.verifier = Objects.requireNonNull(verifier);
    }
    public void open() {
        verifier.run();
        Native950InventionScreens.openCentral(player, FACE, WIDTH, HEIGHT);
        token = Native950InventionScreens.central(player);
        // The stock motto content is confined to these descendants. The unhooked root and
        // its full-size child are retained as separate hit/text and decoration layers.
        for (int child = 3; child <= 11; child++) {
            send(Native950Packets.hideInterface(FACE, child, true));
            send(Native950Packets.interfaceEvents(FACE, child, -1, 65534, 0));
        }
        // Component 4's authored noClickThrough flag blocks walking through blank parts
        // of this window. Its old motto rows are removed; the hidden scrollbar at 5
        // retains its children because the stock wheel hook still references them.
        send(Native950Packets.runClientScript(11, hash(CLICK_SHIELD)));
        relayout();
    }
    public boolean owns() {
        return token != null && token == Native950InventionScreens.central(player)
                && token.channel == channel && Native950InventionScreens.isOpen(player, FACE);
    }
    public void close() {
        boolean owned = owns(); token = null;
        java.util.Arrays.fill(enabled, false);
        if (owned) Native950InventionScreens.closeCentral(player, FACE);
    }
    public static boolean claims(Native950Actions.InterfaceAction action) {
        return action != null && action.interfaceId() == FACE;
    }
    /** Converts stable logical controls to the contiguous native CC_CREATE child indices. */
    public static int physicalSlot(int logical) {
        if (logical >= 0 && logical < CATEGORY_COUNT) return logical;
        if (logical >= TOOL_BASE && logical < TOOL_BASE + TOOL_COUNT) return logical - TOOL_BASE + 14;
        return logical >= RUN && logical <= CLEAR ? logical - RUN + 24 : -1;
    }
    public int clickedSlot(Native950Actions.InterfaceAction action) {
        if (!owns() || !claims(action) || action.componentId() != CANVAS || action.option() != 1
                || action.itemId() != -1 || action.slot() < 0 || action.slot() >= enabled.length
                || !enabled[action.slot()]) return -1;
        int slot = action.slot();
        return slot < 14 ? slot : slot < 24 ? slot - 14 + TOOL_BASE : slot - 24 + RUN;
    }
    public void render(Model model) {
        if (!owns()) return;
        Objects.requireNonNull(model);
        relayout();
        // Also clear after the settling render in case queued stock on-load work
        // populated the original content after our first open packet batch.
        send(Native950Packets.runClientScript(11, hash(CLICK_SHIELD)));
        send(Native950Packets.runClientScript(11, hash(CANVAS)));
        send(Native950Packets.runClientScript(11, hash(BACKGROUND)));
        send(Native950Packets.interfaceEvents(FACE, CANVAS, -1, 65534, 0));
        send(Native950Packets.interfaceEvents(FACE, BACKGROUND, -1, 65534, 0));
        java.util.Arrays.fill(enabled, false);

        backdrop(0, 0, WIDTH, HEIGHT, false);
        backdrop(12, 80, 169, 400, false);
        backdrop(186, 80, 271, 400, false);
        backdrop(462, 80, 326, 400, false);

        // Create all actors first, in order: no sparse CC_CREATE indices. Decorations have
        // their own parent; later text has no operations or click-through barrier.
        for (int i = 0; i < CATEGORY_COUNT; i++) {
            String label = at(model.categories, i);
            actor(i, 19, 95 + i * 27, 154, 25, label, !label.isEmpty());
            if (i == model.selectedCategory) backdrop(18, 94 + i * 27, 156, 27, true);
        }
        for (int i = 0; i < TOOL_COUNT; i++) {
            String label = at(model.tools, i);
            actor(14 + i, 193, 94 + i * 32, 257, 30, label, !label.isEmpty());
            if (!label.isEmpty()) backdrop(192, 93 + i * 32, 259, 32, i == model.selectedTool);
        }
        button(24, 480, 437, 139, 31, model.runLabel, model.runEnabled);
        button(25, 628, 437, 145, 31, model.favoriteLabel, model.selectedTool >= 0 && model.favoriteEnabled);
        button(26, 192, 42, 145, 31, "Search tools", true);
        button(27, 196, 435, 104, 30, "Previous", model.page > 0);
        button(28, 343, 435, 104, 30, "Next", model.page + 1 < Math.max(1, model.pages));
        button(29, 752, 14, 28, 27, "X", true);
        button(30, 480, 393, 293, 31, model.argumentLabel, model.argumentEnabled);
        button(31, 648, 14, 94, 27, "Refresh", true);
        button(32, 344, 42, 106, 31, "Clear filter", true);

        // Text is appended only after the final actor. A text append between actors would
        // consume the next child's index and be replaced by the next CC_CREATE call.
        buttonText(480, 437, 139, 31, model.runLabel, model.runEnabled);
        buttonText(628, 437, 145, 31, model.favoriteLabel, model.selectedTool >= 0 && model.favoriteEnabled);
        buttonText(192, 42, 145, 31, "Search tools", true);
        buttonText(196, 435, 104, 30, "Previous", model.page > 0);
        buttonText(343, 435, 104, 30, "Next", model.page + 1 < Math.max(1, model.pages));
        buttonText(752, 14, 28, 27, "X", true);
        buttonText(480, 393, 293, 31, model.argumentLabel, model.argumentEnabled);
        buttonText(648, 14, 94, 27, "Refresh", true);
        buttonText(344, 42, 106, 31, "Clear filter", true);
        text(22, 15, 615, 24, GOLD, "ADMIN / DEVELOPER WORKBENCH");
        text(22, 47, 165, 23, MUTED, "Categories / saved tools");
        for (int i = 0; i < CATEGORY_COUNT; i++)
            text(26, 99 + i * 27, 144, 22, i == model.selectedCategory ? CYAN : LIGHT, at(model.categories, i));
        for (int i = 0; i < TOOL_COUNT; i++)
            text(202, 101 + i * 32, 240, 23, i == model.selectedTool ? CYAN : LIGHT, at(model.tools, i));
        text(477, 47, 298, 24, MUTED, "TOOL DETAILS / EXECUTION");
        text(480, 99, 291, 48, GOLD, model.heading);
        text(480, 153, 291, model.inputOpen ? 110 : 229, LIGHT, model.details);
        text(304, 442, 36, 23, MUTED, (model.page + 1) + "/" + Math.max(1, model.pages));
        text(23, 489, 754, 40, MUTED, model.status);
        inputVisible(model.inputOpen);
    }
    public void inputVisible(boolean visible) {
        if (!owns()) return;
        if (visible) {
            send(Native950Packets.runClientScript(13268, 480, 267, 0, 0, hash(INPUT_HOST)));
            // 1418 and 1469 consume 34 pixels in combined insets. CS2026 needs at
            // least 80 remaining pixels to fit both its title and 20-pixel input line.
            send(Native950Packets.runClientScript(11145, 293, 120, 0, 0, hash(INPUT_HOST)));
        }
        send(Native950Packets.hideInterface(FACE, INPUT_HOST, !visible));
    }
    /** Restores the central clipping rectangle after the client reapplies its default layout. */
    public void relayout() {
        if (!owns()) return;
        maintainBounds();
        geometry();
    }
    /** Reasserts ancestor bounds without rebuilding controls or disturbing active text entry. */
    public void maintainBounds() {
        if (!owns()) return;
        // Root resize scripts restore the retail 512x352 central host independently of
        // this interface's own dimensions. Reassert both ancestors before its children.
        // These are size/visibility updates only: no remount, global layout script or
        // viewport mutation that could create a WINDOW_REPORT/CLOSE_MODAL feedback loop.
        send(Native950Packets.runClientScript(11145, WIDTH, HEIGHT + 16, 0, 0,
                (Native950InventionScreens.ROOT << 16) | Native950InventionScreens.WRAPPER));
        send(Native950Packets.runClientScript(11145, WIDTH, HEIGHT, 0, 0,
                (Native950InventionScreens.ROOT << 16) | Native950InventionScreens.HOST));
        send(Native950Packets.hideInterface(Native950InventionScreens.ROOT,
                Native950InventionScreens.WRAPPER, false));
    }
    private void geometry() {
        for (int child : new int[] {CANVAS, 1, BACKGROUND, SHIELD_PARENT, CLICK_SHIELD}) {
            send(Native950Packets.runClientScript(13268, 0, 0, 0, 0, hash(child)));
            send(Native950Packets.runClientScript(11145, WIDTH, HEIGHT, 0, 0, hash(child)));
            send(Native950Packets.hideInterface(FACE, child, false));
        }
    }
    private void actor(int slot, int x, int y, int width, int height, String label, boolean active) {
        enabled[slot] = active;
        send(Native950Packets.runClientScript(11627, hash(CANVAS), active ? 1 : 0, slot,
                x, y, width, height, clean(label), "", ""));
        send(Native950Packets.interfaceEvents(FACE, CANVAS, slot, slot, active ? 2 : 0));
    }
    private void button(int slot, int x, int y, int width, int height, String label, boolean active) {
        actor(slot, x, y, width, height, label, active);
        backdrop(x, y, width, height, false);
    }
    private void buttonText(int x, int y, int width, int height, String label, boolean active) {
        text(x + 9, y + 7, width - 15, height - 5, active ? GOLD : MUTED, label);
    }
    private void backdrop(int x, int y, int width, int height, boolean selected) {
        send(Native950Packets.runClientScript(10410, hash(BACKGROUND), -1, 4206,
                x, y, width, height, 0, selected ? 1 : 0, ""));
    }
    private void text(int x, int y, int width, int height, int colour, String value) {
        send(Native950Packets.runClientScript(152, hash(CANVAS), width, height, x, y, FONT, colour, clean(value)));
    }
    private static String at(String[] values, int index) {
        return values != null && index < values.length && values[index] != null ? values[index] : "";
    }
    private static String clean(String value) {
        if (value == null) return "";
        StringBuilder result = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch == '<') result.append("<lt>");
            else if (ch == '>') result.append("<gt>");
            else if (ch == '\n') result.append("<br>");
            else if (ch != '\r') result.append(ch);
        }
        return result.toString();
    }
    private static int hash(int component) { return (FACE << 16) | component; }
    private void send(Native950Packets.Packet packet) { channel.write(packet); }
    public static void verify() { Native950QuestPinFile.verify("/native950/admin-window-950.properties"); }
}
