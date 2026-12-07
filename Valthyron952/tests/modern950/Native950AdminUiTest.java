package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.embedded.EmbeddedChannel;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Decoded native interface buttons, mounted central window and embedded input ownership. */
public class Native950AdminUiTest {
    private static final Charset CP1252 = Charset.forName("windows-1252");
    private String previous;
    private EmbeddedChannel channel;
    private Player player;
    private Native950Dialogues dialogues;
    private Native950AdminUi ui;
    private long now = 1000000000L;
    private int inputVerifications, windowVerifications;
    private final List<String> executed = new ArrayList<>();

    @Before public void setup() {
        previous = System.getProperty(Native950DevelopmentCommands.PROPERTY);
        System.setProperty(Native950DevelopmentCommands.PROPERTY, "true");
        channel = new EmbeddedChannel() {
            @Override protected SocketAddress remoteAddress0() {
                return new InetSocketAddress("127.0.0.2", 43650);
            }
        };
        player = Player.createNative950("admin-ui-test", new WorldTile(3217, 3258, 0), channel);
        player.setActive(true);
        dialogues = new Native950Dialogues(player, channel, () -> { }, () -> { });
        player.setNative950Dialogues(dialogues);
        ui = new Native950AdminUi(player, channel, () -> windowVerifications++,
                () -> inputVerifications++, () -> now,
                (p, c, id, value) -> { executed.add(id + ":" + value); return "Completed " + id; });
    }

    @After public void cleanup() {
        ui.close();
        Native950InventionScreens.closeAll(player);
        channel.finishAndReleaseAll();
        if (previous == null) System.clearProperty(Native950DevelopmentCommands.PROPERTY);
        else System.setProperty(Native950DevelopmentCommands.PROPERTY, previous);
    }

    @Test public void onlyExactPanelAliasesAreIntercepted() {
        for (String command : new String[]{";;admin", "::DEVTOOLS", ";;devpanel", "::nxt admin", ";;nxt  panel"})
            assertTrue(command, Native950AdminUi.isCommand(command));
        for (String command : new String[]{null, "admin", "hello ;;admin", ";;adminother", ";;admin password", "::nxt item"})
            assertFalse(command, Native950AdminUi.isCommand(command));
    }

    @Test public void panelMountsCentralInterfaceWithoutDialogue() {
        ui.open();
        assertTrue(ui.isOpen());
        assertTrue(Native950InventionScreens.isOpen(player, Native950AdminWindow.FACE));
        assertFalse(dialogues.isOpen());
        assertEquals(-1, player.getInterfaceManager().getInterfaceParentId(1188));
        assertEquals(-1, player.getInterfaceManager().getInterfaceParentId(1418));
        assertEquals(1, windowVerifications);
        String text = output();
        assertTrue(text.contains("ADMIN / DEVELOPER WORKBENCH"));
        assertTrue(text.contains("Search tools"));
        assertTrue(text.contains("TOOL DETAILS / EXECUTION"));
    }

    @Test public void searchFavouritesAndRecentToolsNavigateAndExecute() {
        Native950AdminActions.Action action = noInput(false);
        select(action);
        click(Native950AdminWindow.FAVOURITE);
        assertTrue(output().contains("Unfavourite"));
        click(Native950AdminWindow.CATEGORY_BASE + Native950AdminActions.categories().size() + 1);
        assertTrue(output().contains(action.label));
        click(Native950AdminWindow.TOOL_BASE);
        click(Native950AdminWindow.RUN);
        assertEquals(1, executed.size());
        assertEquals(action.id + ":", executed.get(0));
        assertTrue(output().contains("Completed " + action.id));
        click(Native950AdminWindow.CATEGORY_BASE + Native950AdminActions.categories().size() + 2);
        assertTrue(output().contains(action.label));
        assertEquals(1, executed.size());
        assertEquals(1, inputVerifications);
        assertFalse(dialogues.isOpen());
    }

    @Test public void toolPagesNavigateBothDirections() {
        ui.open();
        List<Native950AdminActions.Action> all = Native950AdminActions.all();
        assertTrue(all.size() > Native950AdminWindow.TOOL_COUNT);
        output();
        click(Native950AdminWindow.NEXT);
        assertTrue(output().contains(all.get(Native950AdminWindow.TOOL_COUNT).label));
        click(Native950AdminWindow.PREVIOUS);
        assertTrue(output().contains(all.get(0).label));
        assertTrue(executed.isEmpty());
    }

    @Test public void nativeWindowResizeReassertsCentralSizeAndPreservesConfirmation() {
        select(noInput(true));
        click(Native950AdminWindow.RUN);
        ui.tick(); ui.tick();
        output();
        Native950Actions.Action resize = Native950Actions.decode(9, new byte[]{3, 3, 88, 1, (byte)254, 0});
        assertTrue(resize instanceof Native950Actions.WindowReportAction);
        ui.handle(resize); // 856x510 client window restores the stock central-host dimensions.
        assertTrue(ui.isOpen());
        assertTrue(assertCentralSizingSent().contains("Confirm action"));
        ui.tick(); ui.tick();
        assertTrue(assertCentralSizingSent().contains("Confirm action"));
        assertTrue(Native950InventionScreens.isOpen(player, Native950AdminWindow.FACE));
        assertTrue(executed.isEmpty());
    }

    @Test public void ticksRepairCentralBoundsWithoutResubmittingOrResettingInlineInput() {
        select(Native950AdminActions.find("self_damage"));
        click(Native950AdminWindow.ARGUMENT);
        assertTrue(ui.handle(text(17, "7")));
        ui.tick(); ui.tick(); // Finish the initial client-layout settling pass.
        click(Native950AdminWindow.ARGUMENT);
        output();
        int frameParent = player.getInterfaceManager().getInterfaceParentId(1418);
        int inputParent = player.getInterfaceManager().getInterfaceParentId(1469);
        for (int tick = 0; tick < 3; tick++) {
            now += 600000000L;
            ui.tick(); // Native dragging/resizing can omit WindowReport entirely.
            assertTrue(ui.isOpen());
            assertCentralSizingSent(true);
            assertEquals(frameParent, player.getInterfaceManager().getInterfaceParentId(1418));
            assertEquals(inputParent, player.getInterfaceManager().getInterfaceParentId(1469));
        }
        assertTrue(ui.handle(text(17, "19"))); // The outstanding field can still submit normally.
        click(Native950AdminWindow.RUN);
        click(Native950AdminWindow.FAVOURITE);
        assertEquals(1, executed.size());
        assertEquals("self_damage:19", executed.get(0));
    }

    @Test public void confirmationRequiresDistinctConfirmAndCannotReplay() {
        Native950AdminActions.Action action = noInput(true);
        select(action);
        click(Native950AdminWindow.RUN);
        assertTrue(output().contains("Confirm action"));
        assertTrue(ui.handle(button(Native950AdminWindow.RUN))); // Duplicate in same packet batch.
        assertTrue(executed.isEmpty());
        click(Native950AdminWindow.RUN); // A later duplicate cancels; it cannot become Confirm.
        assertTrue(executed.isEmpty());
        click(Native950AdminWindow.RUN);
        click(Native950AdminWindow.FAVOURITE);
        assertEquals(1, executed.size());
        assertTrue(ui.handle(button(Native950AdminWindow.FAVOURITE)));
        assertEquals(1, executed.size());
        click(Native950AdminWindow.FAVOURITE);
        assertEquals(1, executed.size());
    }

    @Test public void selectingAnotherToolRetiresOldConfirmation() {
        select(noInput(true));
        click(Native950AdminWindow.RUN);
        click(Native950AdminWindow.CLEAR);
        click(Native950AdminWindow.FAVOURITE);
        assertTrue(executed.isEmpty());
    }

    @Test public void savingParametersRequiresSeparateRunAndConfirmation() {
        Native950AdminActions.Action action = Native950AdminActions.find("self_damage");
        select(action);
        click(Native950AdminWindow.ARGUMENT);
        assertTrue(ui.handle(text(17, "7")));
        assertTrue(output().contains("Parameters saved"));
        assertTrue(executed.isEmpty());
        click(Native950AdminWindow.RUN);
        assertTrue(output().contains("Confirm action"));
        assertTrue(executed.isEmpty());
        click(Native950AdminWindow.FAVOURITE);
        assertEquals(1, executed.size());
        assertEquals("self_damage:7", executed.get(0));
    }

    @Test public void revokingDevelopmentAccessRetiresOutstandingTool() {
        select(noInput(false));
        System.setProperty(Native950DevelopmentCommands.PROPERTY, "false");
        click(Native950AdminWindow.RUN);
        assertFalse(ui.isOpen());
        assertFalse(Native950InventionScreens.isOpen(player, Native950AdminWindow.FACE));
        assertTrue(executed.isEmpty());
        ui.open();
        assertFalse(ui.isOpen());
    }

    @Test public void timeoutRetiresTextOwnershipAndLateReplyDoesNothing() {
        searchPrompt();
        now += 121000000000L;
        ui.tick();
        assertFalse(ui.isOpen());
        assertEquals(-1, player.getInterfaceManager().getInterfaceParentId(1469));
        assertFalse(ui.handle(text(17, "heal")));
        assertTrue(executed.isEmpty());
    }

    @Test public void movementRetiresConfirmationBeforeItCanMutate() {
        select(noInput(true));
        click(Native950AdminWindow.RUN);
        player.setLocation(player.getX() + 1, player.getY(), player.getPlane());
        click(Native950AdminWindow.FAVOURITE);
        assertFalse(ui.isOpen());
        assertTrue(executed.isEmpty());
    }

    @Test public void replacementCentralWindowIsPreservedWhenOwnershipIsLost() {
        ui.open();
        Native950InventionScreens.openCentral(player, 500, 300, 200);
        ui.tick();
        assertFalse(ui.isOpen());
        assertTrue(Native950InventionScreens.isOpen(player, 500));
        assertTrue(executed.isEmpty());
    }

    @Test public void sameInterfaceReplacementIsNotClosedByOldOwner() {
        ui.open();
        Native950InventionScreens.openCentral(player, Native950AdminWindow.FACE, 800, 540);
        Native950InventionScreens.Central replacement = Native950InventionScreens.central(player);
        ui.tick();
        assertFalse(ui.isOpen());
        assertSame(replacement, Native950InventionScreens.central(player));
        assertTrue(Native950InventionScreens.isOpen(player, Native950AdminWindow.FACE));
    }

    @Test public void replacementCentralWindowRetiresOnlyOldEmbeddedInput() {
        searchPrompt();
        Native950InventionScreens.openCentral(player, 500, 300, 200);
        ui.tick();
        assertFalse(ui.isOpen());
        assertTrue(Native950InventionScreens.isOpen(player, 500));
        assertEquals(-1, player.getInterfaceManager().getInterfaceParentId(1418));
        assertEquals(-1, player.getInterfaceManager().getInterfaceParentId(1469));
        searchPrompt(); // Stale ownership must not permanently block later admin input.
        assertEquals(2, inputVerifications);
    }

    @Test public void reportPagesKeepEveryLineAndEscapeClientMarkup() {
        StringBuilder report = new StringBuilder();
        for (int i = 0; i < 40; i++) report.append("Player ").append(i).append(" at 3217,3258,0\n");
        report.append("<img=1> final row");
        List<String> pages = Native950AdminUi.reportPages(report.toString());
        assertTrue(pages.size() >= 3);
        String joined = String.join("\n", pages);
        for (int i = 0; i < 40; i++) assertTrue(joined.contains("Player " + i + " at 3217,3258,0"));
        assertTrue(joined.contains("[img=1] final row"));
        assertFalse(joined.contains("<"));
    }

    @Test public void malformedInterfaceButtonsNeverSelectOrRunTools() {
        ui.open();
        int runSlot = Native950AdminWindow.physicalSlot(Native950AdminWindow.RUN);
        for (Native950Actions.Action action : new Native950Actions.Action[]{
                interfaceButton(18, Native950AdminWindow.FACE, Native950AdminWindow.BACKGROUND, runSlot, -1),
                interfaceButton(122, Native950AdminWindow.FACE, Native950AdminWindow.CANVAS, runSlot, -1),
                interfaceButton(18, Native950AdminWindow.FACE, Native950AdminWindow.CANVAS, runSlot, 1),
                interfaceButton(18, Native950AdminWindow.FACE, Native950AdminWindow.CANVAS, -1, -1),
                interfaceButton(18, Native950AdminWindow.FACE, Native950AdminWindow.CANVAS, 1000, -1),
                button(Native950AdminWindow.RUN), // Disabled until a tool is selected.
                text(17, "tele 3217 3258")}) assertTrue(ui.handle(action));
        assertTrue(ui.isOpen());
        assertTrue(executed.isEmpty());
        assertEquals(0, inputVerifications);
        click(Native950AdminWindow.SEARCH);
        assertEquals(1, inputVerifications);
    }

    @Test public void legacyDialogueClickCannotActivateWindowControl() {
        select(noInput(false));
        int hash = (1188 << 16) | 8;
        ui.handle(Native950Actions.decode(101, new byte[]{(byte)(hash >>> 24), (byte)(hash >>> 16),
                (byte)(hash >>> 8), (byte)hash, (byte)255, (byte)127}));
        assertTrue(executed.isEmpty());
        assertFalse(dialogues.isOpen());
    }

    @Test public void nameReplyCannotCompleteAFreeTextPrompt() {
        searchPrompt();
        assertTrue(ui.handle(text(53, "heal")));
        assertFalse(ui.isOpen());
        assertTrue(executed.isEmpty());
        assertEquals(-1, player.getInterfaceManager().getInterfaceParentId(1469));
    }

    @Test public void trailingNativeInputCheckmarkKeepsSearchResultsOpen() {
        searchPrompt();
        assertTrue(ui.handle(text(17, "self_heal")));
        assertTrue(ui.handle(interfaceButton(18, 1469, 2, -1, -1)));
        assertTrue(ui.isOpen());
        assertTrue(output().contains("Heal life points"));
        assertTrue(executed.isEmpty());
    }

    @Test public void dismissAndInvalidTextKeepWindowWithoutMutation() {
        searchPrompt();
        assertTrue(ui.handle(Native950Actions.decode(11, new byte[0])));
        assertTrue(ui.isOpen());
        assertTrue(output().contains("Search tools"));
        click(Native950AdminWindow.SEARCH);
        assertTrue(ui.handle(text(17, "<col=ff0000>heal")));
        assertTrue(ui.isOpen());
        assertTrue(output().contains("plain-text"));
        assertTrue(executed.isEmpty());
        assertEquals(-1, player.getInterfaceManager().getInterfaceParentId(1469));
    }

    @Test public void replacingInputParentDoesNotCloseForeignOwner() {
        searchPrompt();
        player.getInterfaceManager().registerNativeOpen(1469, 999, 2);
        ui.tick();
        assertFalse(ui.isOpen());
        assertEquals((999 << 16) | 2, player.getInterfaceManager().getInterfaceParentId(1469));
        assertTrue(executed.isEmpty());
    }

    @Test public void closeClearsInputAndIgnoresLateInterfaceClicks() {
        searchPrompt();
        ui.close();
        assertFalse(ui.handle(button(Native950AdminWindow.RUN)));
        assertFalse(ui.handle(text(17, "heal")));
        assertTrue(executed.isEmpty());
        assertEquals(-1, player.getInterfaceManager().getInterfaceParentId(Native950AdminWindow.FACE));
        assertEquals(-1, player.getInterfaceManager().getInterfaceParentId(1418));
        assertEquals(-1, player.getInterfaceManager().getInterfaceParentId(1469));
    }

    @Test public void closeButtonRetiresWindowImmediately() {
        ui.open();
        click(Native950AdminWindow.CLOSE);
        assertFalse(ui.isOpen());
        assertFalse(Native950InventionScreens.isOpen(player, Native950AdminWindow.FACE));
    }

    @Test public void inputPolicyRejectsControlsMarkupAndOverlongStrings() {
        assertTrue(Native950AdminUi.plainText("tele 3217 3258 0"));
        for (String value : new String[]{null, "", "bad\ninput", "bad\rinput", "bad\u007finput", "<img=1>", "emoji \ud83d\ude00"})
            assertFalse(Native950AdminUi.plainText(value));
        StringBuilder value = new StringBuilder();
        for (int i = 0; i <= Native950AdminActions.MAX_INPUT; i++) value.append('a');
        assertFalse(Native950AdminUi.plainText(value.toString()));
    }

    private void searchPrompt() {
        ui.open();
        assertTrue(ui.isOpen());
        click(Native950AdminWindow.SEARCH);
        assertTrue(Native950InventionScreens.isOpen(player, Native950AdminWindow.FACE));
        assertEquals((Native950AdminWindow.FACE << 16) | Native950AdminWindow.INPUT_HOST,
                player.getInterfaceManager().getInterfaceParentId(1418));
        assertEquals((1418 << 16) | 2, player.getInterfaceManager().getInterfaceParentId(1469));
        assertFalse(dialogues.isOpen());
    }

    private Native950AdminActions.Action noInput(boolean confirmation) {
        for (Native950AdminActions.Action a : Native950AdminActions.all())
            if (a.confirmation == confirmation && !a.opensUi && (a.prompt == null || a.prompt.isEmpty())) return a;
        throw new AssertionError("Registry requires a no-input tool with confirmation=" + confirmation);
    }

    private void select(Native950AdminActions.Action action) {
        searchPrompt();
        List<Native950AdminActions.Action> matches = Native950AdminActions.search(action.id);
        int index = matches.indexOf(action);
        assertTrue("Search must include " + action.id, index >= 0);
        assertTrue(ui.handle(text(17, action.id)));
        for (int i = 0; i < index / Native950AdminWindow.TOOL_COUNT; i++) click(Native950AdminWindow.NEXT);
        click(Native950AdminWindow.TOOL_BASE + index % Native950AdminWindow.TOOL_COUNT);
        assertTrue(output().contains(action.label));
    }

    private void click(int logical) {
        now += 300000000L;
        assertTrue(ui.handle(button(logical)));
    }

    private static Native950Actions.Action button(int logical) {
        return interfaceButton(18, Native950AdminWindow.FACE, Native950AdminWindow.CANVAS,
                Native950AdminWindow.physicalSlot(logical), -1);
    }

    private static Native950Actions.Action interfaceButton(int opcode, int face, int component, int slot, int item) {
        int hash = (face << 16) | component;
        Native950Actions.Action action = Native950Actions.decode(opcode, new byte[]{
                (byte)(item >>> 16), (byte)(item >>> 8), (byte)item,
                (byte)(hash >>> 16), (byte)(hash >>> 24), (byte)hash, (byte)(hash >>> 8),
                (byte)(slot >>> 8), (byte)slot});
        assertTrue(action instanceof Native950Actions.InterfaceAction);
        return action;
    }

    private static Native950Actions.Action text(int opcode, String value) {
        byte[] raw = value.getBytes(CP1252);
        byte[] payload = new byte[raw.length + 1];
        System.arraycopy(raw, 0, payload, 0, raw.length);
        return Native950Actions.decode(opcode, payload);
    }

    private String output() {
        channel.flush();
        StringBuilder result = new StringBuilder();
        Object message;
        while ((message = channel.readOutbound()) != null) {
            assertTrue(message instanceof Native950Packets.Packet);
            result.append(new String(((Native950Packets.Packet) message).payload(), CP1252)).append('\n');
        }
        return result.toString();
    }

    private String assertCentralSizingSent() {
        return assertCentralSizingSent(false);
    }

    private String assertCentralSizingSent(boolean preserveInput) {
        Native950Packets.Packet expectedHost = Native950Packets.runClientScript(11145,
                Native950AdminWindow.WIDTH, Native950AdminWindow.HEIGHT, 0, 0,
                (Native950InventionScreens.ROOT << 16) | Native950InventionScreens.HOST);
        Native950Packets.Packet expectedWrapper = Native950Packets.runClientScript(11145,
                Native950AdminWindow.WIDTH, Native950AdminWindow.HEIGHT + 16, 0, 0,
                (Native950InventionScreens.ROOT << 16) | Native950InventionScreens.WRAPPER);
        Native950Packets.Packet expectedFocus = Native950Packets.runClientScript(8841, 10, 1);
        boolean host = false, wrapper = false, focus = false;
        StringBuilder text = new StringBuilder();
        channel.flush();
        Object message;
        while ((message = channel.readOutbound()) != null) {
            assertTrue(message instanceof Native950Packets.Packet);
            Native950Packets.Packet packet = (Native950Packets.Packet) message;
            if (preserveInput) {
                assertNotEquals("Bounds maintenance must not remount the input", Native950Packets.openSub(1418, 2, 1469, true).type(), packet.type());
                assertNotEquals("Bounds maintenance must not close the input", Native950Packets.closeSub(1418, 2).type(), packet.type());
                assertNotEquals("Bounds maintenance must not overwrite typed text", Native950Packets.varcString(2510, "").type(), packet.type());
                if (packet.type() == expectedHost.type()) {
                    byte[] payload = packet.payload();
                    int length = payload.length;
                    int script = (payload[length-4] & 255) << 24 | (payload[length-3] & 255) << 16
                            | (payload[length-2] & 255) << 8 | payload[length-1] & 255;
                    assertNotEquals("Bounds maintenance must not restart the text-entry script", 110, script);
                }
            }
            if (packet.type() == expectedHost.type()) {
                host |= Arrays.equals(expectedHost.payload(), packet.payload());
                wrapper |= Arrays.equals(expectedWrapper.payload(), packet.payload());
                focus |= Arrays.equals(expectedFocus.payload(), packet.payload());
            }
            text.append(new String(packet.payload(), CP1252));
        }
        assertTrue("Resize must restore the full admin central-host width and height", host);
        assertTrue("Resize must restore the surrounding wrapper width and height", wrapper);
        if (preserveInput) assertTrue("Bounds maintenance must restore the embedded text-entry focus", focus);
        return text.toString();
    }
}
