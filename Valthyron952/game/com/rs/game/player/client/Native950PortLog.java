package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;

/**
 * The Captain's Log (interface 944, item 26358) and Port Management (interface 1379), RS3 wiki "Captain's Log",
 * "Player-owned port/Interfaces#Port Management". Both screens draw everything from the port variables; this class
 * only answers their buttons.
 *
 * <p>Port Management (decoded 7368/7372): region focus buttons 83, 87, 91, 95, 99, 103, 107, 111 for the Arc..the
 * Shield (varbit 17496); scroll focus buttons per eastern scroll (enum 603 row, varbit 17497), from script 7372.
 * The "Next"/"Previous" page buttons are client-side. Captain's Log: "View ship" 54/59/64/69 and the Voyages (74) /
 * Shipyard (75) buttons open the port screens while the player is in the port.
 */
public final class Native950PortLog {
    private Native950PortLog() { }

    public static final int LOG_ITEM = 26358;
    static final int[] REGION_BUTTONS = {83, 87, 91, 95, 99, 103, 107, 111};
    /** Scroll focus button component -> enum 603 row. */
    static final int[][] SCROLL_BUTTONS = {{21, 1}, {26, 2}, {29, 3}, {32, 4}, {35, 5}, {38, 6}, {41, 7}, {44, 8}, {47, 9}, {50, 10},
            {11, 12}, {9, 13}, {119, 14}, {122, 15}, {7, 18}, {130, 19}, {133, 20}, {5, 23}, {141, 24}, {144, 25},
            {14, 28}, {17, 29}, {136, 30}, {125, 31}, {147, 32}, {53, 33}, {56, 34}};

    static String managementButton(Player p, Native950Actions.InterfaceAction a) {
        Native950PortState s = Native950Port.port(p);
        int c = a.componentId();
        for (int i = 0; i < REGION_BUTTONS.length; i++) if (c == REGION_BUTTONS[i]) {
            int region = i + 1;
            if (region > Native950Port.unlockedRegion(s)) return "Your ships have not charted that region yet.";
            s.focusRegion = region; Native950Port.save(p);
            return "Your captains will focus on " + Native950PortData.REGION_NAMES[region] + ".";
        }
        for (int[] b : SCROLL_BUTTONS) if (c == b[0]) {
            s.focusScroll = b[1]; Native950Port.save(p);
            return Native950PortWorkshop.scrollComplete(s, b[1]) ? "You have already completed that scroll." : "Your crews will seek the " + Native950PortWorkshop.scrollName(b[1]) + " scroll.";
        }
        if (c == 3 || c == 160 || c == 167) Native950PortUi.close(p);
        return null;
    }

    static void button(Player p, Native950Actions.InterfaceAction a) {
        int c = a.componentId();
        if (c == 140) { closeLog(p); return; }
        int[] view = {54, 59, 64, 69};
        // Pass 2: "As of 26 January 2015 the log also allows sending out voyages and checking results from outside of
        // the port" (wiki "Captain's Log"): View ship and the Voyages/Shipyard buttons open those screens anywhere.
        for (int i = 0; i < view.length; i++) if (c == view[i]) {
            if (i >= Native950Port.port(p).officeShips()) { p.sendMessage(Native950Port.shipStatus(p, i)); return; }
            closeLog(p); Native950PortUi.View v = Native950PortUi.view(p); v.sel.yardShip = i + 1; v.sel.ship = i + 1; Native950PortUi.open(p, Native950PortUi.SHIPYARD); return;
        }
        if (c == 74 || c == 75) { closeLog(p); Native950PortUi.open(p, c == 74 ? Native950PortUi.VOYAGES : Native950PortUi.SHIPYARD); }
    }

    /** Captain's Log "Read": the log screen, anywhere (wiki: check progress when not in the port). */
    public static void openLog(Player p) {
        if (!Native950Port.started(p)) { p.sendMessage("You have not started a port yet. Visit the port portal in Port Sarim."); return; }
        Native950Port.reset(p); Native950Port.arrivals(p);
        Native950PortUi.View v = Native950PortUi.view(p);
        if (v.modal != 0) Native950PortUi.close(p);
        Native950PortUi.send(p, com.rs.network.protocol.modern950.Native950Packets.openSub(Native950PortUi.ROOT, Native950PortUi.CENTRAL, Native950PortUi.LOG, false));
        p.getInterfaceManager().registerNativeOpen(Native950PortUi.LOG, Native950PortUi.ROOT, Native950PortUi.CENTRAL);
        Native950PortUi.hide(p, Native950PortUi.ROOT, Native950PortUi.CENTRAL_WRAP, false);
        v.modal = Native950PortUi.LOG; v.openedAt = System.nanoTime(); v.openedAt_tile = new com.rs.game.WorldTile(p);
        for (int c : new int[]{54, 59, 64, 69, 74, 75, 140}) Native950PortUi.events(p, Native950PortUi.LOG, c, -1, -1, 2);
        Native950PortVars.sync(p, v.sel);
        Native950PortUi.hudVars(p, Native950Port.port(p));
    }
    static void closeLog(Player p) { Native950PortUi.close(p); }
}
