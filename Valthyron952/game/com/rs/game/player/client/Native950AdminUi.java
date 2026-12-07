package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.nio.charset.Charset;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/** Session-owned controller for the clickable central admin workbench. */
public final class Native950AdminUi {
    private static final long TIMEOUT = 120000000000L, CLICK_DELAY = 250000000L;
    private static final int FRAME = 1418, INPUT = 1469;
    private final Player player;
    private final Channel channel;
    private final Native950AdminWindow window;
    private final Runnable inputVerifier;
    private final LongSupplier clock;
    interface Executor { String run(Player p, Channel c, String id, String input); }
    private final Executor executor;
    private final Thread owner = Thread.currentThread();
    private final LinkedHashSet<String> favourites = new LinkedHashSet<>();
    private final LinkedList<String> recent = new LinkedList<>();
    private final String[] categories;
    private List<Native950AdminActions.Action> results = Collections.emptyList();
    private List<String> report;
    private String query = "", parameters = "", status = "Select a category, then a tool. Search matches names and descriptions.";
    private int category, page, reportPage, settle;
    private boolean open, inputOpen, confirming;
    private long touched, mounted, acceptedAt = Long.MIN_VALUE;
    private WorldTile origin;
    private Object controller;
    private Consumer<String> inputCallback;
    private Native950AdminActions.Action selected;

    public Native950AdminUi(Player player, Channel channel, Native950Dialogues unused) {
        this(player, channel, Native950AdminWindow::verify, Native950NotesUi::verify,
                System::nanoTime, Native950AdminActions::execute);
    }
    Native950AdminUi(Player player, Channel channel, Runnable windowVerifier,
                     Runnable inputVerifier, LongSupplier clock, Executor executor) {
        this.player = Objects.requireNonNull(player); this.channel = Objects.requireNonNull(channel);
        this.window = new Native950AdminWindow(player, channel, windowVerifier);
        this.inputVerifier = Objects.requireNonNull(inputVerifier);
        this.clock = Objects.requireNonNull(clock); this.executor = Objects.requireNonNull(executor);
        List<String> labels = new ArrayList<>(); labels.add("All tools");
        labels.addAll(Native950AdminActions.categories());
        labels.add("Favourites"); labels.add("Recent tools"); labels.add("Audit log");
        categories = labels.toArray(new String[0]);
    }
    public static boolean isCommand(String text) {
        if (text == null || !(text.startsWith(";;") || text.startsWith("::"))) return false;
        String key = text.substring(2).trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        return key.equals("admin") || key.equals("devpanel") || key.equals("devtools")
                || key.equals("nxt admin") || key.equals("nxt panel");
    }
    public boolean isOpen() { return open; }
    public void open() {
        checkOwner(); close();
        if (!Native950AdminAccess.ready(player, channel)) {
            message("Admin tools require an enabled local 950 development connection and an active character."); return;
        }
        if (Native950QuestScene.active(player) || player.getNextWorldTile() != null
                || player.isNative950ForceMovementActive() || player.getNextForceMovement() != null) {
            message("Finish the current scene before opening admin tools."); return;
        }
        player.resetWalkSteps(); player.setRouteEvent(null);
        window.open(); open = true; origin = new WorldTile(player);
        controller = player.getControlerManager().getControler();
        touched = mounted = clock.getAsLong(); acceptedAt = Long.MIN_VALUE; settle = 2;
        category = page = 0; query = "";
        status = Native950AdminActions.all().size() + " tools. Select a category, then a tool.";
        Native950AdminAudit.record(player, "panel.open", "", "opened"); filter(); render();
    }
    private boolean valid() {
        return open && window.owns() && Native950AdminAccess.ready(player, channel)
                && !Native950QuestScene.active(player) && origin.matches(player)
                && !player.hasWalkSteps() && player.getNextWorldTile() == null
                && player.getNextForceMovement() == null && !player.isNative950ForceMovementActive()
                && controller == player.getControlerManager().getControler()
                && clock.getAsLong() - touched <= TIMEOUT;
    }
    public void tick() {
        checkOwner();
        if (!open) return;
        if (!valid() || (inputOpen && !ownsInput())) { close(); return; }
        // Retail window resizing does not reliably publish WINDOW_REPORT. Keep only the
        // ancestor bounds alive; rebuilding controls here would erase in-progress typing.
        window.maintainBounds();
        if (inputOpen) channel.write(Native950Packets.runClientScript(8841, 10, 1));
        // Stock on-load layout runs once; reassert our geometry after it has settled.
        if (settle > 0 && --settle == 0) render();
    }
    public boolean handle(Native950Actions.Action action) {
        checkOwner(); if (!open) return false;
        boolean panelClick = action instanceof Native950Actions.InterfaceAction
                && Native950AdminWindow.claims((Native950Actions.InterfaceAction) action);
        if (!valid()) { close(); return panelClick || isResponse(action); }
        if (action instanceof Native950Actions.WindowReportAction) {
            // The client's viewport layout restores its default central dimensions on resize.
            // Reassert this window now and once its native layout scripts have settled.
            settle = 2; render(); return true;
        }
        if (action instanceof Native950Actions.StringDialogueAction) {
            if (!inputOpen) return true;
            Native950Actions.StringDialogueAction reply = (Native950Actions.StringDialogueAction) action;
            boolean owns = ownsInput(); Consumer<String> callback = inputCallback;
            cancelInput();
            if (!owns || reply.isNameDialogue()) { close(); return true; }
            String value = reply.text() == null ? "" : reply.text().trim(); touched = clock.getAsLong();
            if (value.isEmpty() || value.equalsIgnoreCase("cancel")) { status = "Input cancelled."; render(); return true; }
            if (!plainText(value)) { status = "Enter up to 120 plain-text characters."; render(); return true; }
            callback.accept(value); render(); return true;
        }
        if (action instanceof Native950Actions.PauseButtonAction) {
            if (inputOpen) { cancelInput(); status = "Input cancelled."; render(); } else close(); return true;
        }
        if (action instanceof Native950Actions.DialogueClickAction || action instanceof Native950Actions.CountDialogueAction)
            return true; // Dialogue responses cannot select or execute window controls.
        if (action instanceof Native950Actions.InterfaceAction) {
            Native950Actions.InterfaceAction click = (Native950Actions.InterfaceAction) action;
            // The input's checkmark submits text in its client hook, followed by an ordinary
            // button packet. That trailing packet must not retire the workbench.
            if (click.interfaceId() == INPUT && click.componentId() == 2) return true;
        }
        if (panelClick) {
            int slot = window.clickedSlot((Native950Actions.InterfaceAction) action);
            long now = clock.getAsLong();
            if (slot < 0 || (acceptedAt != Long.MIN_VALUE && now - acceptedAt < CLICK_DELAY)) return true;
            acceptedAt = touched = now; click(slot); return true;
        }
        if (action instanceof Native950Actions.InterfaceAction || action instanceof Native950Actions.ObjectAction
                || action instanceof Native950Actions.NpcAction || action instanceof Native950Actions.PlayerAction
                || action instanceof Native950Actions.GroundItemAction || action instanceof Native950Actions.ItemOnItemAction
                || action instanceof Native950Actions.ItemOnObjectAction || action instanceof Native950Actions.ItemOnNpcAction
                || action instanceof Native950Actions.ItemOnGroundItemAction || action instanceof Native950Actions.ItemOnPlayerAction
                || action instanceof Native950Actions.DragAction) close();
        return false;
    }
    private static boolean isResponse(Native950Actions.Action action) {
        return action instanceof Native950Actions.DialogueClickAction || action instanceof Native950Actions.StringDialogueAction
                || action instanceof Native950Actions.CountDialogueAction || action instanceof Native950Actions.PauseButtonAction;
    }
    public boolean closeModal() {
        checkOwner(); if (!open) return false;
        if (clock.getAsLong() - mounted >= 1500000000L) close();
        return true;
    }
    public void close() {
        checkOwner(); cancelInput(); open = false; confirming = false;
        selected = null; parameters = ""; report = null; window.close();
    }
    private void resetSelection() { selected = null; parameters = ""; confirming = false; report = null; reportPage = 0; }
    private void click(int slot) {
        if (slot >= 0 && slot < categories.length) {
            cancelInput(); category = slot; page = 0; query = ""; resetSelection(); filter();
            if (auditCategory()) showAudit(); else status = results.size() + " matching tools.";
        } else if (slot >= 20 && slot < 30) {
            int index = page * 10 + slot - 20;
            if (index < results.size()) { cancelInput(); resetSelection(); selected = results.get(index); status = "Review tool details before running."; }
        } else switch (slot) {
            case Native950AdminWindow.RUN:
                if (confirming) { confirming = false; status = "Action cancelled."; }
                else if (selected != null) {
                    if (needsInput(selected) && parameters.isEmpty()) editParameters(); else prepare();
                }
                break;
            case Native950AdminWindow.FAVOURITE:
                if (selected == null) break;
                if (confirming) execute();
                else { if (!favourites.remove(selected.id)) {
                    if (favourites.size() >= 30) { status = "You can keep 30 favourites per session."; break; }
                    favourites.add(selected.id);
                } status = "Favourites updated."; filter(); }
                break;
            case Native950AdminWindow.SEARCH:
                confirming = false;
                prompt("Search tool name, category or description:", query, value -> {
                    query = value; category = 0; page = 0; resetSelection(); filter(); status = results.size() + " matching tools.";
                }); break;
            case Native950AdminWindow.PREVIOUS:
            case Native950AdminWindow.NEXT:
                cancelInput(); confirming = false;
                int delta = slot == Native950AdminWindow.NEXT ? 1 : -1;
                if (report != null) reportPage = Math.max(0, Math.min(report.size()-1, reportPage + delta));
                else { page = Math.max(0, Math.min(pages()-1, page + delta)); resetSelection(); }
                break;
            case Native950AdminWindow.CLOSE: close(); return;
            case Native950AdminWindow.ARGUMENT: if (selected != null && needsInput(selected) && !confirming) editParameters(); break;
            case Native950AdminWindow.REFRESH:
                cancelInput(); confirming = false;
                if (auditCategory()) showAudit(); else { report = null; filter(); status = "Tool list refreshed."; } break;
            case Native950AdminWindow.CLEAR:
                cancelInput(); query = ""; page = 0; resetSelection(); filter();
                if (auditCategory()) showAudit(); else status = "Search filter cleared."; break;
            default: return;
        }
        if (open) render();
    }
    private void editParameters() {
        final Native950AdminActions.Action action = selected; report = null;
        prompt(action.prompt, parameters, value -> {
            if (selected != action) return;
            try { parameters = Native950AdminActions.validate(action, value); status = "Parameters saved. Click Run tool to proceed."; }
            catch (IllegalArgumentException invalid) { status = invalid.getMessage(); }
        });
    }
    private void prepare() {
        try { parameters = Native950AdminActions.validate(selected, parameters); }
        catch (IllegalArgumentException invalid) { status = invalid.getMessage(); return; }
        report = null;
        if (selected.confirmation) { confirming = true; status = "Review the action and parameters. Confirm action applies this change."; }
        else execute();
    }
    private void execute() {
        if (!valid() || selected == null) { close(); return; }
        Native950AdminActions.Action action = selected; String value = parameters;
        confirming = false; cancelInput();
        if (action.opensUi) close();
        String feedback;
        Native950AdminAudit.record(player, action.id, value, "requested");
        try { feedback = executor.run(player, channel, action.id, value);
            Native950AdminAudit.record(player, action.id, "", "completed: " + feedback);
        } catch (RuntimeException failure) {
            feedback = "Tool could not complete (" + failure.getClass().getSimpleName() + "). See the server log.";
            Native950AdminAudit.record(player, action.id, "", "failed: " + failure.getClass().getSimpleName());
            System.err.println("[Native950Admin] " + action.id + " failed: " + failure);
        }
        recent.remove(action.id); recent.addFirst(action.id); while (recent.size() > 20) recent.removeLast();
        if (feedback == null) feedback = "Tool completed.";
        if (action.opensUi || !valid()) { message(feedback); close(); return; }
        report = reportPages(feedback); reportPage = 0; status = "Result: " + action.label;
        filter();
    }
    private boolean auditCategory() { return category == categories.length - 1; }
    private void showAudit() {
        List<String> entries = Native950AdminAudit.recent();
        report = reportPages(entries.isEmpty() ? "No admin actions recorded during this server run." : String.join("\n\n", entries));
        reportPage = 0; status = "Latest 100 audit entries. Previous / Next turns result pages.";
    }
    private void filter() {
        List<Native950AdminActions.Action> source = Native950AdminActions.search(query);
        if (category == categories.length - 3 || category == categories.length - 2) {
            Collection<String> ids = category == categories.length - 3 ? favourites : recent;
            List<Native950AdminActions.Action> ordered = new ArrayList<>();
            for (String id : ids) for (Native950AdminActions.Action a : source) if (a.id.equals(id)) ordered.add(a);
            source = ordered;
        }
        results = new ArrayList<>();
        for (Native950AdminActions.Action a : source)
            if (!auditCategory() && (category == 0 || category >= categories.length - 3 || a.category.equals(categories[category]))) results.add(a);
        page = Math.max(0, Math.min(page, pages()-1));
        if (selected != null && !results.contains(selected)) resetSelection();
    }
    private int pages() { return Math.max(1, (results.size()+9)/10); }
    private static boolean needsInput(Native950AdminActions.Action a) { return a.prompt != null && !a.prompt.isEmpty(); }
    private void render() {
        if (!valid()) { close(); return; }
        Native950AdminWindow.Model m = new Native950AdminWindow.Model();
        m.categories = categories; m.selectedCategory = category;
        List<String> labels = new ArrayList<>();
        for (int i = page*10; i < Math.min(results.size(), page*10+10); i++) {
            Native950AdminActions.Action a = results.get(i); labels.add((favourites.contains(a.id) ? "* " : "") + a.label);
            if (a == selected) m.selectedTool = i - page*10;
        }
        m.tools = labels.toArray(new String[0]);
        m.heading = selected == null ? categories[category] : (confirming ? "Confirm: " : "") + selected.label;
        m.details = report != null ? report.get(reportPage) : selected == null
                ? results.size() + " matching tools.\n\nSelect a tool to view its description and controls.\n\nFavourites and recent tools last for this login."
                : selected.description + (needsInput(selected) ? "\n\nFormat: " + selected.prompt + "\n\nParameters: " + (parameters.isEmpty() ? "Not set" : parameters) : "")
                    + (confirming ? "\n\nConfirm action will apply this change." : "");
        m.status = (query.isEmpty() ? "" : "Filter: " + query + " | ") + status;
        m.runLabel = confirming ? "Cancel" : selected != null && needsInput(selected) && parameters.isEmpty() ? "Enter parameters" : "Run tool";
        m.favoriteLabel = confirming ? "Confirm action" : selected != null && favourites.contains(selected.id) ? "Unfavourite" : "Favourite";
        m.argumentLabel = parameters.isEmpty() ? "Set parameters" : "Edit parameters";
        m.runEnabled = m.favoriteEnabled = selected != null && !inputOpen && !auditCategory();
        m.argumentEnabled = selected != null && needsInput(selected) && !confirming && !inputOpen && !auditCategory();
        m.page = report == null ? page : reportPage; m.pages = report == null ? pages() : report.size(); m.inputOpen = inputOpen;
        if (inputOpen) { m.heading = "Enter text"; m.details = "Type in the field below. Press Enter or click its checkmark to save.\n\nEnter cancel to return. Saving parameters does not run the tool."; }
        window.render(m);
        if (inputOpen) channel.write(Native950Packets.runClientScript(8841, 10, 1));
    }
    private void prompt(String title, String initial, Consumer<String> callback) {
        if (!valid()) { close(); return; }
        if (inputOpen) cancelInput();
        if (player.getInterfaceManager().getInterfaceParentId(FRAME) != -1
                || player.getInterfaceManager().getInterfaceParentId(INPUT) != -1) {
            status = "Finish the other text or quantity input first."; return;
        }
        inputVerifier.run(); inputOpen = true; inputCallback = callback; mounted = touched = clock.getAsLong();
        render();
        channel.write(Native950Packets.openSub(Native950AdminWindow.FACE, Native950AdminWindow.INPUT_HOST, FRAME, true));
        channel.write(Native950Packets.openSub(FRAME, 2, INPUT, true));
        player.getInterfaceManager().registerNativeOpen(FRAME, Native950AdminWindow.FACE, Native950AdminWindow.INPUT_HOST);
        player.getInterfaceManager().registerNativeOpen(INPUT, FRAME, 2);
        channel.write(Native950Packets.varcString(2510, initial));
        channel.write(Native950Packets.runClientScript(110, title));
        channel.write(Native950Packets.runClientScript(8841, 10, 1));
    }
    private boolean ownsInput() {
        return window.owns() && player.getInterfaceManager().getInterfaceParentId(FRAME)
                == ((Native950AdminWindow.FACE << 16) | Native950AdminWindow.INPUT_HOST)
                && player.getInterfaceManager().getInterfaceParentId(INPUT) == ((FRAME << 16) | 2);
    }
    private void cancelInput() {
        if (!inputOpen) return;
        boolean frameOwned = player.getInterfaceManager().getInterfaceParentId(FRAME)
                == ((Native950AdminWindow.FACE << 16) | Native950AdminWindow.INPUT_HOST);
        boolean inputOwned = frameOwned && player.getInterfaceManager().getInterfaceParentId(INPUT) == ((FRAME << 16) | 2);
        inputOpen = false; inputCallback = null;
        if (inputOwned) {
            channel.write(Native950Packets.runClientScript(1548, 9));
            channel.write(Native950Packets.closeSub(FRAME, 2));
            player.getInterfaceManager().unregisterNativeOpen(INPUT);
        }
        if (frameOwned) {
            channel.write(Native950Packets.closeSub(Native950AdminWindow.FACE, Native950AdminWindow.INPUT_HOST));
            player.getInterfaceManager().unregisterNativeOpen(FRAME);
        }
        if (!frameOwned && !inputOwned) return;
        window.inputVisible(false); channel.write(Native950Packets.runClientScript(1364));
    }
    /** Wrap and paginate long inspection/audit output without silently discarding it. */
    static List<String> reportPages(String text) {
        List<String> lines = new ArrayList<>();
        for (String raw : text.replace('<', '[').replace('>', ']').replace("\r", "").split("\n", -1)) {
            String rest = raw;
            while (rest.length() > 38) {
                int at = rest.lastIndexOf(' ', 38); if (at <= 0) at = 38;
                lines.add(rest.substring(0, at)); rest = rest.substring(at).trim();
            }
            lines.add(rest);
        }
        List<String> pages = new ArrayList<>();
        for (int i = 0; i < lines.size(); i += 14) pages.add(String.join("\n", lines.subList(i, Math.min(lines.size(), i+14))));
        return pages;
    }
    static boolean plainText(String value) {
        if (value == null || value.isEmpty() || value.length() > Native950AdminActions.MAX_INPUT) return false;
        for (int i = 0; i < value.length(); i++) { char c = value.charAt(i); if (c < ' ' || c == 127 || c == '<' || c == '>') return false; }
        return Charset.forName("windows-1252").newEncoder().canEncode(value);
    }
    private void message(String value) {
        if (value == null) return;
        String clean = value.replace('<', '[').replace('>', ']').replace('\r', ' ');
        for (String line : clean.split("\n")) for (int at = 0; at < line.length(); at += 220)
            channel.write(Native950Packets.gameMessage(0, line.substring(at, Math.min(line.length(), at+220))));
    }
    private void checkOwner() { if (Thread.currentThread() != owner) throw new IllegalStateException("Admin UI belongs to the world thread"); }
}
