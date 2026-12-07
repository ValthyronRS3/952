package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.function.BooleanSupplier;

/**
 * View Leagues opens management menu 12 (enum 7699 key 12, struct 52247).
 * Script 8288 draws the title "Leagues II: Equilibrium" and the tabs on shell 1448.
 * Overview is page 1 and the client hides it. Regions is page 3, interface 1409.
 * The visible pages are Tasks, Regions, Relics, Blessings and Rewards.
 */
public final class Native950LeaguesUi {
    private static final Object KEY = new Object();
    /** Same management shell the Hero window uses. */
    private static final int ROOT = 1477, HOST = 716, WRAPPER = 709, SHELL = 1448;
    /** Management frame title row (struct 21301 param 3506). Child 15 is the icon beside the title. */
    private static final int TITLE = 713, TITLE_ICON = 15;
    /**
     * Leagues II column 30. Script 20920 looks the icon up with league id -1 and falls back to the
     * Leagues I sprite, so the frame is repainted after script 8288.
     */
    private static final int LEAGUE_ICON = 36306, SET_CHILD_GRAPHIC = 5336;
    private static final int TABS = 715, CLOSER = 718, SLOT = 3;
    private static final int MENU = 12, MENU_BIT = 18994, PAGE_BIT = 58367;
    /** varp 12328 bit 7. Script 20270 shows the blessing copy of interface 1443 when this is 1. */
    private static final int BLESSING_VIEW = 61493;
    /**
     * Script 20263 draws the centred relic from these. Both set to 255 is the relic grid:
     * script 20253 draws it, and script 20257 swaps in the chosen-relic sprites.
     */
    private static final int SELECT_TIER = 58407, SELECT_OPTION = 58408;
    private static final int RELIC_GRID = 255;
    /** Interface 1443 component holding the Toggleable Effects checkboxes. Golden Touch's has 13 rows. */
    private static final int TOGGLES = 24, TOGGLE_SLOTS = 31, RELIC_REDRAW = 20263;
    /**
     * Dialogue component id of checkbox row 0. The client resolves resume_pausebutton against
     * interface 1443 and sends nothing when the id is past its 55 components. Card clicks use
     * ids 0-23, so a checkbox is reported as 24 plus its row.
     */
    private static final int TOGGLE_REPORT = 24;
    private static final int TASKS = 2;
    /** Page structs from struct 52247 params 3448-3453. Index 0 is unused; page numbers are 1-based. */
    private static final int[] STRUCT = {0, 52248, 52249, 52250, 52251, 3634, 52252};
    private static final int[] FACE = {0, 1424, 1479, 1409, 1443, 1443, 1442};
    private static final int[] BLESSING = {-1, -1, -1, -1, 0, 1, -1};
    private static final String[] NAME = {null, "Overview", "Tasks", "Regions", "Relics", "Blessings", "Rewards"};

    private final Player player;
    private final Channel channel;
    private final BooleanSupplier openAllowed;
    private boolean open;
    private int page;
    private int openFace;
    private long openedAt;
    /** Carousel position Activate will claim. The page opens on the next unchosen tier, option 0. */
    private int tier;
    private int option;
    /** True while the client is showing the relic grid rather than the carousel. */
    private boolean gridShown;
    /** Region id from the map click. Script 20196 stores the same id in varbit 58391. */
    private int region;

    Native950LeaguesUi(Player player, Channel channel, BooleanSupplier openAllowed) {
        this.player = player;
        this.channel = channel;
        this.openAllowed = openAllowed;
        player.getTemporaryAttributtes().put(KEY, this);
    }

    /** The relic choices were cleared. The open Relics page goes back to tier 1. */
    static boolean relicsCleared(Player player) {
        if (player == null) return false;
        Object ui = player.getTemporaryAttributtes().get(KEY);
        if (!(ui instanceof Native950LeaguesUi)) return false;
        Native950LeaguesUi view = (Native950LeaguesUi) ui;
        view.tier = Native950Leagues.relicTier(player);
        view.option = 0;
        view.gridShown = false;
        view.selection();
        return true;
    }

    boolean relicPageOpen() { return open && openFace == 1443; }

    static void dismiss(Player player) {
        if (player == null) return;
        Object ui = player.getTemporaryAttributtes().get(KEY);
        if (ui instanceof Native950LeaguesUi) ((Native950LeaguesUi) ui).close();
    }

    /** The window X. An echo in the first moment after opening is ignored, the same way the wealth window treats it. */
    static boolean closeModal(Player player) {
        if (player == null) return false;
        Object ui = player.getTemporaryAttributtes().get(KEY);
        if (!(ui instanceof Native950LeaguesUi)) return false;
        Native950LeaguesUi leagues = (Native950LeaguesUi) ui;
        if (!leagues.open) return false;
        if (System.nanoTime() - leagues.openedAt < 800_000_000L) return true;
        leagues.close();
        return true;
    }

    /**
     * Interface 1361 component 24. Script 16554 builds one child per enum 9334 key.
     * Key 0 (overview) is not drawn. 1 tasks, 2 relics, 3 blessings, 4 regions, 5 ranks, 6 hiscores.
     */
    private static final int TRACKER = 1361, STRIP = 24;
    /** Script 2828 opens its string argument in the browser. */
    private static final int OPEN_URL = 2828;
    private static final String HISCORES_URL = "https://valthyron.co.uk/hiscores/?board=leagues";

    /** Lets the icon strip send its clicks. The children are created by the client's onLoad script. */
    static void armTracker(Channel channel) {
        if (channel == null || !channel.isActive()) return;
        channel.write(Native950Packets.interfaceEvents(TRACKER, STRIP, 0, 6, 2));
    }

    /**
     * Enum 9334 key for a tracker icon, or null when the click is not one of those six.
     * Hiscores is not a league page.
     */
    static String trackerTarget(int slot) {
        switch (slot) {
            case 1: return "tasks";
            case 2: return "relics";
            case 3: return "blessings";
            case 4: return "regions";
            case 5: return "rewards";
            case 6: return "hiscores";
            default: return null;
        }
    }

    private boolean tracker(InterfaceAction action) {
        if (action.componentId() != STRIP) return true;
        String target = trackerTarget(action.slot());
        if (target == null) return true;
        if ("hiscores".equals(target)) {
            channel.write(Native950Packets.runClientScript(OPEN_URL, HISCORES_URL));
            return true;
        }
        if (!open && !openAllowed.getAsBoolean()) return true;
        show(pageNamed(target));
        return true;
    }

    /** {@code ;;nxt leagues tasks|regions|relics|blessings|rewards}. */
    static boolean openPage(Player player, String name) {
        int page = pageNamed(name);
        if (page < 0 || player == null) return false;
        Object ui = player.getTemporaryAttributtes().get(KEY);
        return ui instanceof Native950LeaguesUi && ((Native950LeaguesUi) ui).openNamed(page);
    }

    static int pageNamed(String name) {
        if (name == null) return -1;
        for (int i = TASKS; i < NAME.length; i++) if (NAME[i].equalsIgnoreCase(name)) return i;
        return -1;
    }

    boolean handle(InterfaceAction action) {
        if (!Native950Leagues.enabled()) return false;
        if (viewButton(action)) {
            if (open) close();
            else if (openAllowed.getAsBoolean()) show(TASKS);
            return true;
        }
        if (action.interfaceId() == 1361) return tracker(action);
        if (!open) return false;
        if (action.interfaceId() == ROOT && action.option() == 1 && action.itemId() == -1) {
            if (action.componentId() == CLOSER && action.slot() == 1 || action.componentId() == 9 && action.slot() == -1) {
                close();
                return true;
            }
            int slot = action.slot();
            if (action.componentId() == TABS && slot >= 3 && slot <= 23 && (slot + 1) % 4 == 0) {
                int number = (slot + 1) / 4;
                if (number >= TASKS && number < FACE.length) show(number);
                return true;
            }
        }
        int face = action.interfaceId();
        if (face == 1443) return relicClick(action);
        if (face == 1409) return regionClick(action);
        return face == 1479 || face == 1442 || face == 1424;
    }

    /**
     * The bottom Activate button is interface 1443 component 38. Its client hook, script 20270,
     * opens the warning and starts the countdown on component 45. That click does not claim.
     * Component 45 is the warning's own Activate, after the countdown. It claims the card varbits
     * 58407 and 58408 are showing, then hides the warning. Script 20263 hides that layer only while
     * drawing the carousel; the grid path does not, so a successful claim has to hide it itself.
     * A card's click is client script 20262, which writes the card into varbits 58407 and 58408 on
     * the client alone; the served copy reports it, see {@link #relicCard}.
     * Tier Selection's client hook writes 255 into both selection varbits and draws the grid.
     * Varp 12333 then transmits, and script 20253 keeps the grid only while both values stay 255.
     */
    private boolean relicClick(InterfaceAction action) {
        int component = action.componentId();
        int slot = action.slot();
        if (component == 39) {
            grid();
            return true;
        }
        if (component == 48) return true;
        if (component == 38) return true;
        if (component == TOGGLES) {
            // Patched script 20265 both arms a "Toggle" IF option and reports via 20262(row, 4096)
            // as a dialogue click (see relicCard). Handling both flips the varbit twice in one
            // click (enable then disable). The dialogue report is the source of truth.
            armTogglesLater();
            return true;
        }
        if (component == 14 || component == 18 || component == 20 || component == 40) {
            int count = page == 5 ? 3 : Native950Leagues.relicOptions(tier);
            int picked = carouselOption(component, slot, count, option);
            if (picked != option || gridShown) {
                option = picked;
                selection();
            }
            return true;
        }
        if (component == 45) {
            int shownTier = player.getVarsManager().getBitValue(SELECT_TIER);
            int shownOption = player.getVarsManager().getBitValue(SELECT_OPTION);
            int tiers = page == 5 ? Native950Leagues.BLESSING_TIERS : Native950Leagues.RELIC_TIERS;
            if (shownTier >= 0 && shownTier < tiers) {
                int count = page == 5 ? 3 : Native950Leagues.relicOptions(shownTier);
                if (shownOption >= 0 && shownOption < count) {
                    tier = shownTier;
                    option = shownOption;
                }
            }
            String message = page == 5
                    ? Native950Leagues.claimBlessing(player, tier, option)
                    : Native950Leagues.claimRelic(player, tier, option);
            player.sendMessage(message);
            // Component 27 is the warning column script 20270 showed. Hide it either way, so the
            // button cannot sit there taking clicks after the choice was recorded or refused.
            channel.write(Native950Packets.hideInterface(1443, 27, true));
            if (message.indexOf("This choice is permanent.") >= 0) {
                tier = page == 5 ? Native950Leagues.blessingTier(player) : Native950Leagues.relicTier(player);
                option = 0;
                grid();
            } else {
                channel.write(Native950Packets.hideInterface(1443, 26, false));
                selection();
            }
        }
        return true;
    }

    /**
     * The served script 20262 reports a card click as the dialogue click 1443:(tier * 3 + option).
     * A checkbox click is the same script with option 4096, reported as 1443:(24 + row).
     * The client has already written both selection varbits for a card, so only the server copy is updated.
     * After one pause click the client holds every later one until an IF_CLOSESUB arrives (950
     * parser 0x140107b00 clears the pending pause component even when nothing is attached there).
     * Native950GameTransport closes component 20, the carousel widget, as soon as the report is
     * decoded, which releases the next card or checkbox click without waiting for this tick.
     */
    boolean relicCard(Native950Actions.DialogueClickAction action) {
        if (!relicPageOpen() || action.interfaceId() != 1443) return false;
        if (action.componentId() >= TOGGLE_REPORT) {
            // Column row from patched 20265 -> 20262(row, 4096). Only this path toggles.
            toggle(action.componentId() - TOGGLE_REPORT);
            armTogglesLater();
            return true;
        }
        int shownTier = action.componentId() / 3, shownOption = action.componentId() % 3;
        int tiers = page == 5 ? Native950Leagues.BLESSING_TIERS : Native950Leagues.RELIC_TIERS;
        int count = page == 5 ? 3 : shownTier < tiers ? Native950Leagues.relicOptions(shownTier) : 0;
        System.out.println("[Valthyron952] Relic card shown tier=" + shownTier + " option=" + shownOption
                + (page == 5 ? " (blessings)" : ""));
        if (shownTier >= tiers || shownOption >= count) return true;
        tier = shownTier;
        option = shownOption;
        gridShown = false;
        try {
            player.getVarsManager().setVarBit(SELECT_TIER, tier);
            player.getVarsManager().setVarBit(SELECT_OPTION, option);
        } catch (RuntimeException ignored) { }
        // The card script redraws the effect list on the client before this packet arrives, and
        // that redraw clears the checkbox click mask.
        armTogglesLater();
        return true;
    }

    /**
     * Column row of the checkbox the player actually clicked. Script 20265 skips a row whose
     * toggle flag is off, so the first box is the first toggleable effect, not column row 0.
     */
    private int effectRow(int slot) {
        int shownTier = player.getVarsManager().getBitValue(SELECT_TIER);
        int shownOption = player.getVarsManager().getBitValue(SELECT_OPTION);
        Native950Leagues.Effect[] rows = Native950Leagues.relicRows(shownTier, shownOption);
        if (rows == null || slot < 0) return slot;
        int seen = 0;
        for (int row = 0; row < rows.length; row++) {
            if (!rows[row].toggleable) continue;
            if (seen == slot) return row;
            seen++;
        }
        return slot;
    }

    /**
     * A checkbox under Toggleable Effects. The hook on script 20265 is what makes the click leave
     * the client. This row is the column row, and script 20263 redraws the box from its varbit.
     */
    /** Same checkbox reported twice in one tick (dialogue + IF) must not flip twice. */
    private int lastToggleRow = -1;
    private long lastToggleAt;

    private void toggle(int slot) {
        int shownTier = player.getVarsManager().getBitValue(SELECT_TIER);
        int shownOption = player.getVarsManager().getBitValue(SELECT_OPTION);
        System.out.println("[Valthyron952] Relic toggle clicked tier=" + shownTier + " option=" + shownOption
                + " row=" + slot + (page == 5 ? " (blessings)" : ""));
        if (page != 4 || shownTier == RELIC_GRID) return;
        long now = System.currentTimeMillis();
        if (slot == lastToggleRow && now - lastToggleAt < 250L) return;
        lastToggleRow = slot;
        lastToggleAt = now;
        String message = Native950Leagues.toggleRelicEffect(player, shownTier, shownOption, slot);
        if (message != null) player.sendMessage(message);
        // Script 20263 is the card redraw. It redraws every box from its varbit, so a refused click
        // shows the stored state again.
        channel.write(Native950Packets.runClientScript(RELIC_REDRAW));
    }

    /**
     * Script 20264 builds the three cards on component 20. It hooks the child it has just created,
     * then creates the next one, so slot 0 is the left card, slot 1 is the centred card and slot 2
     * is the right card. The arrows are components 14 and 18. A click that is not one of those
     * leaves the current card.
     */
    static int carouselOption(int component, int slot, int count, int current) {
        if (count <= 0) return current;
        if (component == 18 || component == 40 || (component == 20 && slot == 2)) return (current + 1) % count;
        if (component == 14 || (component == 20 && slot == 0)) return (current + count - 1) % count;
        return current;
    }

    /** The grid drawn by script 20254. Chosen relics use their selected sprites, so the column reads as a path. */
    private void grid() {
        gridShown = true;
        bit(SELECT_TIER, RELIC_GRID);
        bit(SELECT_OPTION, RELIC_GRID);
    }

    private void selection() {
        gridShown = false;
        bit(SELECT_TIER, tier);
        bit(SELECT_OPTION, option);
    }

    private boolean openNamed(int page) {
        if (!open && !openAllowed.getAsBoolean()) return false;
        return show(page);
    }

    private boolean show(int page) {
        if (page < 1 || page >= FACE.length) return false;
        boolean ownsShell = open && player.getInterfaceManager().getInterfaceParentId(SHELL) == ((ROOT << 16) | HOST);
        if (!ownsShell && player.getInterfaceManager().containsInterfaceAtParent(ROOT, HOST)) {
            player.sendMessage("Close the window that is already open.");
            return false;
        }
        int face = FACE[page];
        if (ownsShell && this.page == page && openFace == face) {
            if (gridShown && (page == 4 || page == 5)) selection();
            else settle();
            return true;
        }
        boolean first = !ownsShell;
        if (first) {
            open = false;
            openFace = 0;
            openShell();
            this.openedAt = System.nanoTime();
            // Script 189 reads varp 8745 as a database row and returns on -1. The client's
            // default 0 is what used to kill the client on the Regions tab.
            channel.write(Native950Packets.varp(8745, -1));
            bit(MENU_BIT, MENU);
            channel.write(Native950Packets.varcLarge(2911, MENU));
            channel.write(Native950Packets.hideInterface(ROOT, TABS, false));
            channel.write(Native950Packets.runClientScript(8288, MENU));
            // Component 1477:708 runs script 8286 when varc 2911 changes, and that calls 8288
            // again after this batch, which puts the Leagues I gem back. settle() and the next tick repaint it.
            leagueIcon();
            channel.write(Native950Packets.runClientScript(8193));
            WorldTasksManager.schedule(new WorldTask() {
                @Override public void run() {
                    if (!open || !player.isActive() || player.hasFinished()) return;
                    if (player.getInterfaceManager().getInterfaceParentId(SHELL) != ((ROOT << 16) | HOST)) return;
                    leagueIcon();
                }
            }, 1);
            for (int number = TASKS; number < FACE.length; number++)
                channel.write(Native950Packets.interfaceEvents(ROOT, TABS, number * 4 - 1, number * 4 - 1, 2));
            channel.write(Native950Packets.interfaceEvents(ROOT, CLOSER, 1, 1, 2));
            channel.write(Native950Packets.hideInterface(SHELL, 1, true));
            channel.write(Native950Packets.hideInterface(ROOT, WRAPPER, false));
        }
        // Relics and Blessings are both interface 1443. Script 20243 reads varbit 61493
        // when that interface loads. A later copy of the bit does not repaint it, so the
        // previous page stayed on screen. The bit is sent first, then 1443 is opened again.
        // The tab strip is left alone: rebuilding it is what used to swap the two pages.
        bit(PAGE_BIT, page);
        boolean modeChange = BLESSING[page] >= 0 && (this.page <= 0 || BLESSING[this.page] != BLESSING[page]);
        if (BLESSING[page] >= 0) bit(BLESSING_VIEW, BLESSING[page]);
        if ((page == 4 || page == 5) && this.page != page) {
            tier = page == 5 ? Native950Leagues.blessingTier(player) : Native950Leagues.relicTier(player);
            option = 0;
            selection();
        }
        boolean mounted = openFace == face
                && player.getInterfaceManager().getInterfaceParentId(face) == ((SHELL << 16) | SLOT);
        // Relics to Blessings (or back) reuses interface 1443 in the same slot. Closing and opening it in
        // one batch let the client draw the new copy before it had taken the new mode, so one page showed
        // the other's cards. The old copy is closed now and the new one opens on the next tick.
        boolean swap = modeChange && face == 1443 && openFace == 1443;
        if (!mounted || modeChange) {
            if (openFace != 0 && (openFace != face || modeChange)) clearFace();
            if (BLESSING[page] >= 0) bit(BLESSING_VIEW, BLESSING[page]);
            if (!swap) {
                if (face == 1409) {
                    this.page = page;
                    this.open = true;
                    openRegionsLater();
                    settle();
                    return true;
                }
                mount(face);
                if (face == 1443) armRelics();
            }
        }
        this.page = page;
        this.open = true;
        if (swap) {
            final int target = page;
            channel.write(Native950Packets.hideInterface(SHELL, SLOT, true));
            WorldTasksManager.schedule(new WorldTask() {
                @Override public void run() { reopen(target); }
            }, 1);
            settle();
            return true;
        }
        finish(page);
        return true;
    }

    /** Page script, mode bit and visibility for the page that is now mounted. */
    private void finish(int page) {
        channel.write(Native950Packets.runClientScript(8283, STRUCT[page], 0));
        if (BLESSING[page] >= 0) bit(BLESSING_VIEW, BLESSING[page]);
        channel.write(Native950Packets.hideInterface(SHELL, SLOT, false));
        settle();
        if (page == 4 || page == 5) armTogglesLater();
    }

    /** Second half of a Relics/Blessings switch, unless the window moved on or closed in the meantime. */
    private void reopen(int target) {
        if (!open || this.page != target || openFace != 0 || !player.isActive() || player.hasFinished()) return;
        if (player.getInterfaceManager().getInterfaceParentId(SHELL) != ((ROOT << 16) | HOST)) return;
        bit(PAGE_BIT, target);
        bit(BLESSING_VIEW, BLESSING[target]);
        selection();
        mount(FACE[target]);
        armRelics();
        finish(target);
    }

    /**
     * Every tab click runs the client's page script (10068), which shows the shell's loading ring
     * (1448:1) and leaves it for the server to remove. This runs last on every page change, so the
     * ring and its caption are hidden again, and the tab events are armed again in case the client
     * rebuilt the strip.
     */
    private void settle() {
        channel.write(Native950Packets.varp(8745, -1));
        channel.write(Native950Packets.hideInterface(SHELL, 1, true));
        channel.write(Native950Packets.hideInterface(SHELL, 14, true));
        for (int number = TASKS; number < FACE.length; number++)
            channel.write(Native950Packets.interfaceEvents(ROOT, TABS, number * 4 - 1, number * 4 - 1, 2));
        channel.write(Native950Packets.interfaceEvents(ROOT, CLOSER, 1, 1, 2));
        leagueIcon();
    }

    /** Child 15 of the management title is the gem. Script 20920 always returns the Leagues I sprite. */
    private void leagueIcon() {
        channel.write(Native950Packets.runClientScript(SET_CHILD_GRAPHIC, (ROOT << 16) | TITLE, TITLE_ICON, LEAGUE_ICON));
    }

    /** Lets Activate, the tier button and the arrows reach the server. Mask 2 is option 1. */
    private void armRelics() {
        for (int component : new int[] {14, 18, 38, 39, 45, 48})
            channel.write(Native950Packets.interfaceEvents(1443, component, -1, -1, 2));
        armToggles();
    }

    /**
     * Script 20263 deletes every child of the effect list and builds the checkboxes again. That
     * drops the click mask armed when the page opened, so an untick stays on the client. The mask
     * is sent again on the next tick, after that rebuild has been applied.
     */
    private void armToggles() {
        channel.write(Native950Packets.interfaceEvents(1443, TOGGLES, -1, -1, 2));
        channel.write(Native950Packets.interfaceEvents(1443, TOGGLES, 0, TOGGLE_SLOTS, 2));
    }

    private void armTogglesLater() {
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                if (!open || openFace != 1443 || !channel.isActive() || !player.isActive() || player.hasFinished()) return;
                armToggles();
            }
        }, 1);
    }

    /**
     * Script 20193 sets varbit 58391 to 0 while interface 1409 loads. Enum 9053 has an entry for 0,
     * so a change to 0 runs script 21047, and script 21067 then reads database row -1. That read
     * closes the client. The bit is cleared on the previous tick, while 1409 is not open, so the
     * load script writes the same 0 and does not run the detail script. A map click stores a real
     * region after the page is up. Varp 8745 stays -1: script 189 reads it on the tab click.
     */
    private void prepareRegions() {
        channel.write(Native950Packets.varp(8745, -1));
        region = 0;
        // VARP_LARGE of the parent, so the client is already on selection 0 before 1409 loads.
        // Script 20193 writes 0 again. That is not a change, so script 21047 does not run and
        // does not read database row -1.
        Native950ArchaeologyUi.varbit(player, 58391, 0);
    }

    /** Opens the map once the cleared selection has already been applied. */
    private void openRegionsLater() {
        prepareRegions();
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                if (!open || page != 3 || openFace != 0 || !player.isActive() || player.hasFinished()) return;
                if (player.getInterfaceManager().getInterfaceParentId(SHELL) != ((ROOT << 16) | HOST)) return;
                mount(1409);
                armRegionsLater();
                finish(3);
            }
        }, 1);
    }

    /** Map icons, Unlock and its confirm. Their client hooks draw the page; the choice is recorded here. */
    private void armRegions() {
        for (int component : new int[] {39, 44, 49, 54, 59, 64, 69, 74, 79, 84, 89, 128, 148, 151})
            channel.write(Native950Packets.interfaceEvents(1409, component, -1, -1, 2));
    }

    /** After the load scripts, so the events packet is not applied while those scripts are still reading the buttons. */
    private void armRegionsLater() {
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                if (!open || page != 3 || openFace != 1409 || !player.isActive() || player.hasFinished()) return;
                armRegions();
            }
        }, 1);
    }

    /**
     * A map icon is the region named on it. Unlock is component 128. Component 148 is the confirm
     * button after the client's five-second countdown, which does not have to finish.
     */
    private boolean regionClick(InterfaceAction action) {
        int component = action.componentId();
        int chosen = regionOf(component);
        if (chosen != 0) {
            region = chosen;
            bit(58391, chosen);
            return true;
        }
        if (component == 151) return true;
        if (component == 128 || component == 148) {
            if (region == 0) {
                player.sendMessage("Choose a region on the map first.");
                return true;
            }
            String message = Native950Leagues.unlockRegion(player, region);
            player.sendMessage(message);
            if (message.indexOf("is unlocked.") >= 0) {
                clearFace();
                openRegionsLater();
            }
        }
        return true;
    }

    /** Interface 1409 component to region id, from enum 9079. */
    private static int regionOf(int component) {
        switch (component) {
            case 39: return 1;
            case 44: return 2;
            case 49: return 3;
            case 54: return 4;
            case 89: return 5;
            case 59: return 6;
            case 64: return 7;
            case 69: return 8;
            case 74: return 9;
            case 79: return 10;
            case 84: return 11;
            default: return 0;
        }
    }

    private void bit(int id, int value) {
        try { player.getVarsManager().setVarBit(id, value); } catch (RuntimeException ignored) { }
        channel.write(Native950Packets.varbitSmall(id, value));
    }

    private void openShell() {
        channel.write(Native950Packets.runClientScript(8179));
        channel.write(Native950Packets.runClientScript(8180, 1, 1));
        channel.write(Native950Packets.interfaceEvents(ROOT, 9, -1, -1, 252));
        channel.write(Native950Packets.openSub(ROOT, HOST, SHELL, true));
        player.getInterfaceManager().registerNativeOpen(SHELL, ROOT, HOST);
        for (int bit : new int[] {19029, 19031, 19032, 19033, 47565, 60056, 19004})
            channel.write(Native950Packets.varbitSmall(bit, 0));
    }

    private void mount(int face) {
        int previous = player.getInterfaceManager().getInterfaceParentId(face);
        if (previous != -1) {
            channel.write(Native950Packets.closeSub(previous >>> 16, previous & 65535));
            player.getInterfaceManager().unregisterNativeOpen(face);
        }
        channel.write(Native950Packets.openSub(SHELL, SLOT, face, true));
        player.getInterfaceManager().registerNativeOpen(face, SHELL, SLOT);
        openFace = face;
    }

    private void clearFace() {
        if (openFace == 0) return;
        int face = openFace;
        openFace = 0;
        if (player.getInterfaceManager().getInterfaceParentId(face) != ((SHELL << 16) | SLOT)) return;
        channel.write(Native950Packets.closeSub(SHELL, SLOT));
        player.getInterfaceManager().unregisterNativeOpen(face);
    }

    private void close() {
        if (!open) return;
        open = false;
        clearFace();
        if (player.getInterfaceManager().getInterfaceParentId(SHELL) != ((ROOT << 16) | HOST)) return;
        channel.write(Native950Packets.runClientScript(8179));
        channel.write(Native950Packets.runClientScript(8180, 1, 1));
        channel.write(Native950Packets.varcLarge(2911, -1));
        channel.write(Native950Packets.runClientScript(8290, 1));
        channel.write(Native950Packets.closeSub(ROOT, HOST));
        player.getInterfaceManager().unregisterNativeOpen(SHELL);
        channel.write(Native950Packets.hideInterface(ROOT, WRAPPER, true));
        channel.write(Native950Packets.interfaceEvents(ROOT, 9, -1, -1, 254));
    }

    private static boolean viewButton(InterfaceAction action) {
        if (action.option() != 1 || action.slot() != -1 || action.itemId() != -1) return false;
        int face = action.interfaceId(), component = action.componentId();
        return face == 1431 && component == 11 || face == 1465 && component == 9
                || face == 1920 && component == 35 || face == 1319 && component == 13;
    }
}
