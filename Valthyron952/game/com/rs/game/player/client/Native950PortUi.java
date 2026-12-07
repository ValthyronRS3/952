package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.client.Native950PortData.Crew;
import com.rs.game.player.client.Native950PortData.Voyage;
import com.rs.game.player.client.Native950PortState.Captain;
import com.rs.game.player.client.Native950PortState.Member;
import com.rs.game.player.client.Native950PortState.Ship;
import com.rs.game.player.client.Native950PortVars.Selection;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.List;

/**
 * The player-owned port interfaces (RS3 wiki "Player-owned port/Interfaces"), bound to the 950 client's own screens:
 * 905 port HUD (resources, visitors, the six port buttons), 950 Voyage List, 916 Shipyard, 1276 Crew Roster,
 * 1373 Upgrade Buildings, 1379 Port Management and 944 Captain's Log. The client renders almost everything from
 * variables ({@link Native950PortVars}); this class answers the buttons, keeps the selections, sends the crew
 * containers (inventory 677 roster / 678 for hire), the client variables the screens read (varcs 2601..2684) and
 * the few texts the server owns (building options, results lines).
 *
 * <p>Component bindings (decoded from the interface definitions and scripts; see the status notes):
 * 950: 222/220 Standard/Special tabs, 15/36/56 voyage slots, 33/53/73 reroll, 83/89/95/101 ship 1..4, 85/91/97/103
 * view ship, 108 Edit Crew, 109 Edit Ship, 163 Send Voyage -> confirm 189 (193 Confirm / 194 Cancel), 170..176 use
 * an effect, 13 add five voyage rerolls, 276 adventurer reroll -> confirm 198 (272/273), 274 more special voyages.
 * 916: hotspots 104 hull, 95 deck 1, 98 deck 2, 101 rudder, 92 ram; part rows are children of 112 (slot = part);
 * 144 Buy/equip; ship seats are children of 186 (slot = roster slot) and the free crew children of 191 ("Assign");
 * 244 Get Results, 277 Close / 286 Done, 243 finish repairs, 84 Start Voyage -> 334 (341/342), 43/88 Voyage list,
 * 206 Crew Roster, 317/319 previous/next ship. 1276: roster children of 7 (op 1 Info, op 2 Dismiss -> 144: 171/172),
 * hire 16 captain / 37 / 59 / 81 (op 1 Select, op 2 Recruit), rerolls 35 (captain -> 147: 176/177) / 43 / 65 / 87,
 * 103 recruit the selected, 105 five crew rerolls, 141 dismiss the selected. 1373: options 39,36,33,30,27,24,21,18,
 * 15,12,7,4,1 (17432 = 0..12), 144/145 previous/next building, 142 Build -> 149 (53 Confirm / 52 Cancel).
 * 905: 49 Voyages, 50 Crew Roster, 51 Shipyard, 52 Port Management, 53 Upgrade Buildings, 71 Archipelago Map,
 * 0 reroll adventurers, 3 reroll the captain for hire.
 *
 * <p>LIVE CHECKS: the HUD overlay slot (1477:639, "HUD Overlays"), drag and drop of crew in the shipyard, the part
 * list child numbering, the results panels and any button the client may already handle itself.
 */
public final class Native950PortUi {
    private Native950PortUi() { }

    public static final int HUD = 905, VOYAGES = 950, SHIPYARD = 916, CREW = 1276, BUILDINGS = 1373, MANAGEMENT = 1379, LOG = 944, NAMER = 1072;
    /** Pass 2: the Ships panel (1275, "Ships": the four ships with Info/Rename and the rename pencils) in the Minigames
     *  tab, and the Archipelago Map (1377). */
    public static final int SHIPS = 1275, MAP = 1377;
    /** Gameframe slots from the cache (enum 7716 -> struct params 3503 wrapper / 3505 host): 1005 "HUD Overlays"
     *  638/640, 1007 "Central Interface" 732/735, 17 "Minigames" (the side tab) 288/290. */
    static final int ROOT = 1477, CENTRAL = 736, CENTRAL_WRAP = 733, HUD_ATTACH = 639, HUD_WRAP = 637, MINIGAME_HOST = 291, MINIGAME_WRAP = 289;
    public static final int ROSTER_INV = 677, HIRE_INV = 678;
    static final int[] SHIP_BUTTONS = {83, 89, 95, 101}, VIEW_SHIP = {85, 91, 97, 103}, VOYAGE_SLOTS = {15, 36, 56}, REROLL_SLOTS = {33, 53, 73};
    static final int[] EFFECT_BUTTONS = {170, 171, 172, 173, 174, 175, 176};
    /** Shipyard hotspot buttons by hotspot 1..5. */
    static final int[] HOTSPOT_BUTTONS = {0, 104, 95, 98, 101, 92};
    /** Building option buttons by option 0..12 and their name/bonus/cost texts. */
    static final int[] OPTION_BUTTONS = {39, 36, 33, 30, 27, 24, 21, 18, 15, 12, 7, 4, 1};
    static final int[] OPTION_PANELS = {38, 35, 32, 29, 26, 23, 20, 17, 14, 11, 6, 3, 0};
    static final int[] OPTION_TEXT = {41, 55, 62, 69, 76, 83, 90, 97, 104, 111, 118, 125, 132};
    /** Building order of the Upgrade Buildings pages (Native950PortState building slots). */
    static final int[] PAGES = {Native950PortState.B_BAR, Native950PortState.B_OFFICE, Native950PortState.B_WORKSHOP, Native950PortState.B_LODGINGS,
            Native950PortState.B_SHIPWRIGHT, Native950PortState.B_WAREHOUSE, 6, 7, 8, 9, 10, 11, 12, Native950PortState.B_PORTAL};

    private static final Object KEY = new Object();

    static final class View {
        int modal; long openedAt; boolean hud, ships, remote; com.rs.game.WorldTile openedAt_tile;
        final Selection sel = new Selection();
        int page; boolean confirmBuild;
        Native950Port.Result result;
        final int[] sentVarc = new int[100]; final boolean[] varcSent = new boolean[100];
    }
    static View view(Player p) {
        Object o = p.getTemporaryAttributtes().get(KEY);
        if (o instanceof View) return (View) o;
        View v = new View(); p.getTemporaryAttributtes().put(KEY, v); return v;
    }
    static View existing(Player p) { Object o = p.getTemporaryAttributtes().get(KEY); return o instanceof View ? (View) o : null; }

    // ------------------------------------------------------------------ packets

    static void send(Player p, Native950Packets.Packet packet) { if (p.getRealChannel() != null) p.getRealChannel().write(packet); }
    static void text(Player p, int iface, int comp, String s) { send(p, Native950Packets.interfaceText(iface, comp, s == null ? "" : s)); }
    static void hide(Player p, int iface, int comp, boolean hidden) { send(p, Native950Packets.hideInterface(iface, comp, hidden)); }
    static void events(Player p, int iface, int comp, int from, int to, int mask) { send(p, Native950Packets.interfaceEvents(iface, comp, from, to, mask)); }
    static void varc(Player p, int id, int value) {
        View v = view(p); int i = id - 2600;
        if (i >= 0 && i < v.sentVarc.length) { if (v.varcSent[i] && v.sentVarc[i] == value) return; v.varcSent[i] = true; v.sentVarc[i] = value; }
        send(p, Native950Packets.varc(id, value));
    }
    static void varcStr(Player p, int id, String s) { send(p, Native950Packets.varcString(id, s == null ? "" : s)); }

    // ------------------------------------------------------------------ opening and closing

    public static boolean inPort(Player p) { return Native950PortArea.inPort(p); }

    /** The port HUD (905) is shown while the player stands in the port. */
    public static void openHud(Player p) {
        View v = view(p);
        if (v.hud) return;
        v.hud = true;
        send(p, Native950Packets.openSub(ROOT, HUD_ATTACH, HUD, true));
        p.getInterfaceManager().registerNativeOpen(HUD, ROOT, HUD_ATTACH);
        hide(p, ROOT, HUD_WRAP, false);
        for (int c : new int[]{0, 3, 9, 12, 49, 50, 51, 52, 53, 71}) events(p, HUD, c, -1, -1, 2);
        openShips(p, v);
        refresh(p);
    }
    /** The Ships panel in the Minigames tab (wiki: the ship names with the rename pencil "in the minigame window"; patch
     *  7 Sep 2020 "The Minigames tab will now appear when teleporting directly to a player-owned port"). */
    static void openShips(Player p, View v) {
        if (v.ships || p.getInterfaceManager().containsInterfaceAtParent(ROOT, MINIGAME_HOST)) return;
        v.ships = true;
        send(p, Native950Packets.openSub(ROOT, MINIGAME_HOST, SHIPS, true));
        p.getInterfaceManager().registerNativeOpen(SHIPS, ROOT, MINIGAME_HOST);
        hide(p, ROOT, MINIGAME_WRAP, false);
        for (int c : new int[]{9, 16, 22, 28}) events(p, SHIPS, c, -1, -1, 2 | 4);
        for (int c : new int[]{35, 38, 41, 44}) events(p, SHIPS, c, -1, -1, 2);
    }
    static void closeShips(Player p, View v) {
        if (!v.ships) return;
        v.ships = false;
        if (p.getInterfaceManager().getInterfaceParentId(SHIPS) == ((ROOT << 16) | MINIGAME_HOST)) {
            send(p, Native950Packets.closeSub(ROOT, MINIGAME_HOST)); p.getInterfaceManager().unregisterNativeOpen(SHIPS);
            hide(p, ROOT, MINIGAME_WRAP, true);
        }
    }
    public static void closeHud(Player p) {
        View v = existing(p);
        if (v == null || !v.hud) return;
        v.hud = false;
        closeShips(p, v);
        if (p.getInterfaceManager().getInterfaceParentId(HUD) == ((ROOT << 16) | HUD_ATTACH)) {
            send(p, Native950Packets.closeSub(ROOT, HUD_ATTACH)); p.getInterfaceManager().unregisterNativeOpen(HUD);
            hide(p, ROOT, HUD_WRAP, true);
        }
    }

    /** Opens one of the port's central screens (the port interfaces "can only be viewed while standing inside the port"). */
    public static void open(Player p, int iface) {
        View v = view(p);
        v.remote = !inPort(p); // pass 2: the Captain's Log opens the voyages and shipyard from anywhere (wiki, 26 January 2015)
        Native950Port.reset(p); Native950Port.arrivals(p);
        if (v.modal != 0 && v.modal != iface) closeCentral(p, v);
        if (v.modal != iface) {
            send(p, Native950Packets.openSub(ROOT, CENTRAL, iface, false));
            p.getInterfaceManager().registerNativeOpen(iface, ROOT, CENTRAL);
            hide(p, ROOT, CENTRAL_WRAP, false);
        }
        v.modal = iface; v.openedAt = System.nanoTime(); v.confirmBuild = false; v.openedAt_tile = new com.rs.game.WorldTile(p);
        bindEvents(p, iface);
        if (iface == NAMER) Native950PortNamer.bindEvents(p);
        Native950PortShops.bindEvents(p, iface);
        if (iface == MAP) events(p, MAP, 179, -1, -1, 2);
        if (iface == SHIPYARD) prepareShipyard(p, v);
        refresh(p);
    }
    static void closeCentral(Player p, View v) {
        int iface = v.modal; v.modal = 0;
        finishResults(p, v);
        if (iface != 0 && p.getInterfaceManager().getInterfaceParentId(iface) == ((ROOT << 16) | CENTRAL)) {
            send(p, Native950Packets.closeSub(ROOT, CENTRAL)); p.getInterfaceManager().unregisterNativeOpen(iface);
            hide(p, ROOT, CENTRAL_WRAP, true);
        }
    }
    /** Closes the open port screen (walking away, teleporting, logging out). */
    public static void close(Player p) { View v = existing(p); if (v != null && v.modal != 0) closeCentral(p, v); }
    /** The client's close request; a request arriving within 0.8 s of an open is the open settling, not the player's X. */
    public static boolean closeModal(Player p) {
        if (Native950PortMakeX.closeModal(p)) return true;
        View v = existing(p);
        if (v == null || v.modal == 0) return false;
        if (System.nanoTime() - v.openedAt < 800_000_000L) return true;
        closeCentral(p, v); return true;
    }

    static void bindEvents(Player p, int iface) {
        switch (iface) {
            case VOYAGES:
                for (int c : new int[]{2, 13, 15, 33, 36, 53, 56, 73, 83, 85, 89, 91, 95, 97, 101, 103, 106, 108, 109, 110, 163, 170, 171, 172, 173, 174, 175, 176,
                        178, 193, 194, 220, 222, 272, 273, 274, 276}) events(p, VOYAGES, c, -1, -1, 2);
                break;
            case SHIPYARD:
                for (int c : new int[]{6, 35, 43, 84, 88, 92, 95, 98, 101, 104, 109, 144, 206, 243, 244, 277, 286, 317, 319, 321, 322, 341, 342, 381})
                    events(p, SHIPYARD, c, -1, -1, 2);
                events(p, SHIPYARD, 112, 0, 40, 2 | 4 | 8);
                events(p, SHIPYARD, 186, 0, 29, 2 | 4 | 8 | Native950ActionBarEvents.DROP_TARGET);
                events(p, SHIPYARD, 191, 0, 29, 2 | 4 | 8 | Native950ActionBarEvents.DRAG_SOURCE);
                break;
            case CREW:
                for (int c : new int[]{16, 35, 37, 43, 59, 65, 81, 87, 103, 105, 141, 171, 172, 176, 177}) events(p, CREW, c, -1, -1, 2 | 4);
                events(p, CREW, 7, 0, 29, 2 | 4);
                break;
            case BUILDINGS:
                for (int c : OPTION_BUTTONS) events(p, BUILDINGS, c, -1, -1, 2);
                for (int c : new int[]{52, 53, 142, 144, 145}) events(p, BUILDINGS, c, -1, -1, 2);
                break;
            default:
        }
    }

    // ------------------------------------------------------------------ refresh

    /** Re-sends the port variables (trade goods for the Make-X, resources) without touching the open screen. */
    public static void refreshVars(Player p) {
        if (p == null) return;
        Native950PortVars.sync(p, view(p).sel);
    }

    public static void refresh(Player p) {
        View v = view(p);
        Native950PortState s = Native950Port.port(p);
        Native950PortVars.sync(p, v.sel);
        hudVars(p, s);
        if (v.modal == CREW || v.modal == SHIPYARD) containers(p, s);
        if (v.modal == SHIPYARD) shipyardVarcs(p, s, v);
        if (v.modal == CREW) crewVarcs(p, s, v);
        if (v.modal == VOYAGES) voyageVarcs(p, s, v);
        if (v.modal == BUILDINGS) buildingTexts(p, s, v);
        if (v.modal == Native950PortShops.BLACK_MARKET) Native950PortShops.refresh(p, s, v.modal);
    }

    /** Visitors panel of the HUD (7333): the adventurer states travel with the port varps; the traders here. */
    static void hudVars(Player p, Native950PortState s) { Native950PortTraders.hudVars(p, s); }

    static void containers(Player p, Native950PortState s) {
        int[] ids = new int[Native950PortState.ROSTER], amounts = new int[Native950PortState.ROSTER];
        for (int i = 0; i < ids.length; i++) { int item = s.roster[i].item; ids[i] = item == 0 ? -1 : item; amounts[i] = item == 0 ? 0 : 1; }
        send(p, Native950Packets.inventoryFull(ROSTER_INV, false, ids, amounts));
        int[] hire = new int[Native950PortState.HIRE], hireAmounts = new int[Native950PortState.HIRE];
        for (int i = 0; i < hire.length; i++) { hire[i] = s.hire[i] == 0 ? -1 : s.hire[i]; hireAmounts[i] = s.hire[i] == 0 ? 0 : 1; }
        send(p, Native950Packets.inventoryFull(HIRE_INV, false, hire, hireAmounts));
        for (int i = 0; i < Native950PortState.ROSTER; i++) varc(p, 2655 + i, Native950PortVars.crewWord(s.roster[i]));
        // Hire descriptions (varcstr 2651 captain, 2652..2654 crew; enum 2180 flavour lines).
        varcStr(p, 2651, s.hire[3] == 0 ? "" : flavour(s.hireWord[3]));
        for (int i = 0; i < 3; i++) varcStr(p, 2652 + i, s.hire[i] == 0 ? "" : flavour(s.hireWord[i] ^ (i * 7919)));
    }
    static String flavour(int seed) {
        com.rs.cache.loaders.rs3.RS3ClientScriptMap m = com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(2180);
        int n = Math.max(1, m.getSize());
        Object o = m.getValue(Math.floorMod(seed, n));
        return o == null ? "" : String.valueOf(o);
    }

    /** Voyage List: the selected ship's stats for the difficulty icons (1711 varcs 2621..2623) and speed (1124: 2603/2604). */
    static void voyageVarcs(Player p, Native950PortState s, View v) {
        int ship = v.sel.ship - 1;
        boolean ok = ship >= 0 && ship < s.officeShips();
        varc(p, 2621, ok ? Native950Port.shipStat(s, ship, 0, 0) : 0);
        varc(p, 2622, ok ? Native950Port.shipStat(s, ship, 1, 0) : 0);
        varc(p, 2623, ok ? Native950Port.shipStat(s, ship, 2, 0) : 0);
        varc(p, 2603, ok ? Native950Port.shipStat(s, ship, 3, 0) : 0);
        varc(p, 2604, 0);
    }

    /** Shipyard ship panel (6184): 2601 name, 2603 speed, 2607 morale, 2605 combat, 2609 seafaring; 2611 results mode. */
    static void shipyardVarcs(Player p, Native950PortState s, View v) {
        int ship = v.sel.yardShip - 1;
        boolean ok = ship >= 0 && ship < s.officeShips();
        varcStr(p, 2601, ok ? shipName(s, ship) : "No Ship");
        varc(p, 2603, ok ? Native950Port.shipStat(s, ship, 3, s.ships[ship].effectMask()) : 0);
        varc(p, 2607, ok ? Native950Port.shipStat(s, ship, 0, s.ships[ship].effectMask()) : 0);
        varc(p, 2605, ok ? Native950Port.shipStat(s, ship, 1, s.ships[ship].effectMask()) : 0);
        varc(p, 2609, ok ? Native950Port.shipStat(s, ship, 2, s.ships[ship].effectMask()) : 0);
        varc(p, 2611, v.sel.resultMode);
        if (ok && s.ships[ship].drydock != 0) Native950PortVars.send(p, 3417, (int) Math.max(1, (s.ships[ship].drydockUntil - Native950Port.now() + Native950Port.HOUR - 1) / Native950Port.HOUR));
    }
    /** Ship name from the three name enums (prefix 1014, first 1015, second 1018), as script 2020 builds it. */
    static String shipName(Native950PortState s, int ship) {
        Ship sh = s.ships[ship];
        return (enumString(1014, sh.namePrefix) + enumString(1015, sh.name1) + enumString(1018, sh.name2)).trim();
    }
    static String enumString(int e, int key) {
        com.rs.cache.loaders.rs3.RS3ClientScriptMap m = com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(e);
        Object o = m.getValue(key); return o == null ? m.getDefaultStringValue() == null || "null".equals(m.getDefaultStringValue()) ? "" : m.getDefaultStringValue() : String.valueOf(o);
    }

    /** Crew Roster detail panel (7304): the selected member's item, name, stats, level and traits. */
    static void crewVarcs(Player p, Native950PortState s, View v) {
        int slot = v.sel.crewSlot;
        Member m = slot >= 0 && slot < Native950PortState.ROSTER ? s.roster[slot] : null;
        if (m == null || m.item == 0) { varc(p, 2626, -1); varcStr(p, 2627, "No crewman"); return; }
        Crew c = Native950PortData.crew(m.item);
        varc(p, 2626, m.item);
        varcStr(p, 2627, Native950Port.nameOf(s, m).replace("Your ", ""));
        varcStr(p, 2628, c == null ? "" : c.captain ? "A captain of the eastern seas." : "");
        StringBuilder traits = new StringBuilder();
        for (int t : Native950Port.traitsOf(s, m)) { Native950PortData.Trait tr = Native950PortData.trait(t); if (tr != null) { if (traits.length() > 0) traits.append(", "); traits.append(tr.name); } }
        varcStr(p, 2629, traits.toString());
        varcStr(p, 2630, traits.length() == 0 ? "" : traits.toString());
        varc(p, 2632, Native950Port.memberStat(s, m, 3)); varc(p, 2638, Native950Port.memberStat(s, m, 0));
        varc(p, 2634, Native950Port.memberStat(s, m, 1)); varc(p, 2640, Native950Port.memberStat(s, m, 2));
        varc(p, 2642, Native950Port.level(m.xp()));
        int ship = Native950Port.shipOfSlot(slot);
        varc(p, 2643, ship >= 0 && m.assigned ? ship + 1 : 0);
        varc(p, 2650, c != null && c.captain ? m.tag() : 0);
    }

    // ------------------------------------------------------------------ buttons

    public static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        if (a == null) return false;
        if (Native950PortMakeX.handleButton(p, a)) return true; // pass 2: the workshop's Make-X
        View v = existing(p);
        if (a.interfaceId() == 1477 && a.componentId() == 897) return v != null && v.modal == NAMER && Native950PortNamer.handle(p, a);
        int iface = a.interfaceId();
        if (iface != HUD && iface != VOYAGES && iface != SHIPYARD && iface != CREW && iface != BUILDINGS && iface != MANAGEMENT && iface != LOG && iface != NAMER
                && iface != SHIPS && iface != MAP && iface != Native950PortShops.BLACK_MARKET && iface != Native950PortShops.TRADER && iface != Native950PortEvents.HELP) return false;
        if (v == null) return true;
        if (iface == HUD) { if (v.hud) hudButton(p, v, a); return true; }
        if (iface == SHIPS) { if (v.ships) shipsButton(p, v, a); return true; }
        if (iface == LOG) { Native950PortLog.button(p, a); return true; }
        if (v.modal != iface) return true;
        if (iface == MAP) { if (a.componentId() == 179) close(p); return true; }
        if (iface == Native950PortEvents.HELP) { Native950PortEvents.helpButton(p, a.componentId()); return true; }
        if (iface == NAMER) { Native950PortNamer.handle(p, a); return true; }
        if (!inPort(p) && !(v.remote && (iface == VOYAGES || iface == SHIPYARD))) { close(p); return true; }
        String message = null;
        switch (iface) {
            case VOYAGES: message = voyageButton(p, v, a); break;
            case SHIPYARD: message = shipyardButton(p, v, a); break;
            case CREW: message = crewButton(p, v, a); break;
            case BUILDINGS: message = buildingButton(p, v, a); break;
            case MANAGEMENT: message = Native950PortLog.managementButton(p, a); break;
            case Native950PortShops.BLACK_MARKET: case Native950PortShops.TRADER: message = Native950PortShops.button(p, iface, a); break;
            default:
        }
        if (message != null) p.sendMessage(message);
        if (v.modal != 0) refresh(p);
        return true;
    }

    static void hudButton(Player p, View v, Native950Actions.InterfaceAction a) {
        switch (a.componentId()) {
            case 49: open(p, VOYAGES); break;
            case 50: open(p, CREW); break;
            case 51: open(p, SHIPYARD); break;
            case 52: open(p, MANAGEMENT); break;
            case 53: open(p, BUILDINGS); break;
            case 71: open(p, MAP); break; // pass 2: the Archipelago Map screen (1377; the client draws it from distance 17458)
            case 0: { String m = Native950PortTraders.rerollAdventurers(p); if (m != null) p.sendMessage(m); refresh(p); break; }
            case 3: { String m = Native950Port.rerollCaptain(p); if (m != null) p.sendMessage(m); refresh(p); break; }
            default:
        }
    }

    /** Ships panel 1275: 9/16/22/28 ship 1..4 (op 1 Info: that ship in the shipyard; op 2 Rename), 35/38/41/44 the
     *  rename pencils (Ship Name Creator 1072). */
    static void shipsButton(Player p, View v, Native950Actions.InterfaceAction a) {
        int[] ships = {9, 16, 22, 28}, pencils = {35, 38, 41, 44};
        for (int i = 0; i < 4; i++) {
            if (a.componentId() == pencils[i] || a.componentId() == ships[i] && a.option() == 2) { Native950PortNamer.open(p, i + 1); return; }
            if (a.componentId() == ships[i]) {
                Native950PortState s = Native950Port.port(p);
                if (i >= s.officeShips()) { p.sendMessage("You do not have a ship in this port bay yet. Upgrade the office to unlock it."); return; }
                p.sendMessage(Native950Port.shipStatus(p, i));
                v.sel.yardShip = i + 1; v.sel.ship = i + 1; open(p, SHIPYARD); return;
            }
        }
    }

    static String voyageButton(Player p, View v, Native950Actions.InterfaceAction a) {
        Selection sel = v.sel;
        int c = a.componentId();
        for (int i = 0; i < 3; i++) {
            if (c == VOYAGE_SLOTS[i]) { sel.voyageSlot = i + 1; return null; }
            if (c == REROLL_SLOTS[i]) { if (sel.tab == 1) return "Special voyages cannot be rerolled."; String m = Native950Port.rerollStandard(p, i); if (m == null) sel.voyageSlot = i + 1; return m; }
        }
        for (int i = 0; i < 4; i++) {
            if (c == SHIP_BUTTONS[i]) { sel.ship = i + 1; return null; }
            if (c == VIEW_SHIP[i]) { sel.ship = i + 1; sel.yardShip = i + 1; open(p, SHIPYARD); return null; }
        }
        for (int i = 0; i < EFFECT_BUTTONS.length; i++) if (c == EFFECT_BUTTONS[i]) return Native950Port.useEffect(p, sel.ship - 1, i);
        switch (c) {
            case 2: case 106: { // pass 2: Next / Prev ship (op 1 / op 2; the arrow keys)
                int ships = Native950Port.port(p).officeShips();
                sel.ship = a.option() == 2 ? (sel.ship <= 1 ? ships : sel.ship - 1) : (sel.ship >= ships ? 1 : sel.ship + 1);
                return null;
            }
            case 222: sel.tab = 0; sel.voyageSlot = 0; return null;
            case 220: sel.tab = 1; sel.voyageSlot = 0; return null;
            case 274: sel.specialPage = sel.specialPage == 0 ? 1 : 0; sel.voyageSlot = 0; return null;
            case 108: case 109: sel.yardShip = Math.max(1, sel.ship); open(p, SHIPYARD); return null;
            case 13: return Native950Port.useVoyageRerollItem(p);
            case 163: {
                String why = sendProblem(p, v);
                if (why != null) return why;
                hide(p, VOYAGES, 189, false); return null;
            }
            case 194: hide(p, VOYAGES, 189, true); return null;
            case 193: {
                hide(p, VOYAGES, 189, true);
                return sendSelected(p, v, sel.ship - 1);
            }
            case 276: hide(p, VOYAGES, 198, false); return null;
            case 273: hide(p, VOYAGES, 198, true); return null;
            case 272: hide(p, VOYAGES, 198, true); return Native950PortTraders.rerollAdventurers(p);
            default: return null;
        }
    }
    static String sendProblem(Player p, View v) {
        Native950PortState s = Native950Port.port(p);
        if (v.sel.voyageSlot < 1) return "You currently have no chosen voyage.";
        Voyage voyage = Native950Port.slotVoyage(s, v.sel.tab == 1, (v.sel.tab == 1 ? v.sel.specialPage * 3 : 0) + v.sel.voyageSlot - 1);
        if (voyage == null) return "You currently have no chosen voyage.";
        if (!Native950Port.meetsRequirement(p)) return "You need level 90 in one of the port's twelve adventurer skills to send ships on voyages.";
        return Native950Port.cannotSail(s, v.sel.ship - 1);
    }
    static String sendSelected(Player p, View v, int ship) {
        int slot = (v.sel.tab == 1 ? v.sel.specialPage * 3 : 0) + v.sel.voyageSlot - 1;
        String m = Native950Port.send(p, ship, v.sel.tab == 1, slot);
        if (m == null) { v.sel.voyageSlot = 0; p.sendMessage("Your ship sets sail."); }
        return m;
    }

    // Shipyard.
    static void prepareShipyard(Player p, View v) {
        Native950PortState s = Native950Port.port(p);
        int ship = v.sel.yardShip - 1;
        if (ship < 0 || ship >= s.officeShips()) v.sel.yardShip = 1;
        v.sel.part = -1; v.sel.seat = -1;
    }
    static String shipyardButton(Player p, View v, Native950Actions.InterfaceAction a) {
        Native950PortState s = Native950Port.port(p);
        Selection sel = v.sel;
        int c = a.componentId(), ship = sel.yardShip - 1;
        for (int h = 1; h <= 5; h++) if (c == HOTSPOT_BUTTONS[h]) { sel.hotspot = h; sel.part = ship >= 0 && ship < 4 ? s.ships[ship].parts[h] : -1; return null; }
        switch (c) {
            case 112: case 113: case 114: case 115: case 116:
                if (a.slot() >= 0 && sel.hotspot > 0 && Native950PortData.part(sel.hotspot, a.slot()) != null) sel.part = a.slot();
                return null;
            case 144: {
                if (sel.hotspot < 1 || sel.part < 0) return "Select a ship part first.";
                if (!Native950Port.partUnlocked(s, sel.hotspot, sel.part)) return Native950Port.unlockPart(p, sel.hotspot, sel.part);
                return Native950Port.equipPart(p, ship, sel.hotspot, sel.part);
            }
            case 317: sel.yardShip = sel.yardShip <= 1 ? s.officeShips() : sel.yardShip - 1; sel.seat = -1; return null;
            case 319: sel.yardShip = sel.yardShip >= s.officeShips() ? 1 : sel.yardShip + 1; sel.seat = -1; return null;
            case 186: // a seat of this ship (slot = roster slot)
                if (a.slot() >= 0 && a.slot() < 30) sel.seat = a.slot();
                return null;
            case 191: { // a crew member to put on the selected seat
                if (a.slot() < 0 || a.slot() >= 30) return null;
                return assignToSeat(p, v, a.slot());
            }
            case 244: return results(p, v);
            case 277: case 286: finishResults(p, v); return null;
            case 243: return Native950PortTraders.finishRepairs(p, ship);
            case 35: { // pass 2: "Hide obsolete ship parts" (varbit 23248, read by the parts list script 7032)
                Native950PortState st = Native950Port.port(p); st.hideObsolete = !st.hideObsolete; Native950Port.save(p); return null;
            }
            case 84: {
                if (sel.voyageSlot < 1) return "You currently have no chosen voyage.";
                sel.ship = sel.yardShip;
                String why = sendProblem(p, v);
                if (why != null) return why;
                hide(p, SHIPYARD, 334, false); return null;
            }
            case 342: hide(p, SHIPYARD, 334, true); return null;
            case 341: hide(p, SHIPYARD, 334, true); return sendSelected(p, v, ship);
            case 43: case 88: open(p, VOYAGES); return null;
            case 206: open(p, CREW); return null;
            case 381: case 343: close(p); return null;
            default: return null;
        }
    }
    /** Puts roster slot {@code from} on the selected seat (varp 3393), or on the ship's first free seat. */
    static String assignToSeat(Player p, View v, int from) {
        Native950PortState s = Native950Port.port(p);
        int ship = v.sel.yardShip - 1;
        Member m = s.roster[from];
        if (m.item == 0) return null;
        boolean captain = Native950Port.isCaptain(m.item);
        int seat = v.sel.seat >= 0 && Native950Port.shipOfSlot(v.sel.seat) == ship ? v.sel.seat % 6 : -1;
        if (seat < 0) {
            if (captain) seat = 0;
            else for (int i = 1; i < 6 && seat < 0; i++) if (s.roster[Native950Port.seat(ship) + i].item == 0 || !s.roster[Native950Port.seat(ship) + i].assigned) seat = i;
        }
        if (seat < 0) return "This ship's crew is full.";
        String m2 = Native950Port.assign(p, from, ship, seat);
        if (m2 == null) v.sel.seat = -1;
        return m2;
    }
    public static boolean drag(Player p, Native950Actions.DragAction a) {
        if (a == null || a.sourceInterfaceId() != SHIPYARD || a.targetInterfaceId() != SHIPYARD) return false;
        View v = existing(p);
        if (v == null || v.modal != SHIPYARD) return true;
        if (a.sourceComponentId() == 191 && a.targetComponentId() == 186 && a.sourceSlot() >= 0 && a.targetSlot() >= 0) {
            v.sel.seat = a.targetSlot();
            String m = assignToSeat(p, v, a.sourceSlot());
            if (m != null) p.sendMessage(m);
        } else if (a.sourceComponentId() == 186 && a.targetComponentId() == 191 && a.sourceSlot() >= 0) {
            String m = Native950Port.assign(p, a.sourceSlot(), -1, 0);
            if (m != null) p.sendMessage(m);
        }
        refresh(p);
        return true;
    }
    static String results(Player p, View v) {
        Native950PortState s = Native950Port.port(p);
        int ship = v.sel.yardShip - 1;
        Native950Port.arrivals(p);
        if (ship < 0 || ship >= Native950PortState.SHIPS || !s.ships[ship].returned) return "This ship has not returned yet.";
        int voyage = s.ships[ship].voyage;
        Voyage sailed = Native950PortData.voyage(voyage);
        // Patch notes 13 January 2020: story voyage results are claimed in the port, not through the Captain's Log.
        if (v.remote && !inPort(p) && sailed != null && sailed.type == Native950PortData.T_STORY) return "<col=eb2f2f>Please return to port to get the results of this voyage.</col>"; // pass 2: transcript wording
        List<Member> before = Native950Port.aboard(s, ship);
        int[] levels = new int[before.size()]; for (int i = 0; i < levels.length; i++) levels[i] = Native950Port.level(before.get(i).xp());
        Native950Port.Result r = Native950Port.collect(p, ship);
        if (r == null) return "This ship has not returned yet.";
        v.result = r; v.sel.resultShip = ship; v.sel.resultVoyage = voyage; v.sel.resultMode = r.success ? 1 : 2;
        if (!r.success) {
            text(p, SHIPYARD, 284, r.lines.size() > 1 ? r.lines.get(1) : "");
            text(p, SHIPYARD, 285, r.lines.size() > 2 ? r.lines.get(2) : "");
        }
        // Crew results (287): one row per member who levelled.
        int[] rows = {290, 294, 298, 302, 306, 310}, levelText = {293, 296, 301, 304, 308, 312};
        int shown = 0;
        for (int i = 0; i < before.size() && shown < rows.length; i++) {
            int now = Native950Port.level(before.get(i).xp());
            if (now > levels[i]) { hide(p, SHIPYARD, rows[shown], false); text(p, SHIPYARD, levelText[shown], "Level up: " + now); shown++; }
        }
        for (int i = shown; i < rows.length; i++) hide(p, SHIPYARD, rows[i], true);
        hide(p, SHIPYARD, 287, shown == 0);
        for (String line : r.lines) p.sendMessage(line);
        return null;
    }
    static void finishResults(Player p, View v) {
        if (v.sel.resultShip < 0) return;
        v.sel.resultShip = -1; v.sel.resultVoyage = 0; v.sel.resultMode = 0; v.result = null;
        hide(p, SHIPYARD, 287, true);
    }

    // Crew roster.
    static String crewButton(Player p, View v, Native950Actions.InterfaceAction a) {
        Native950PortState s = Native950Port.port(p);
        Selection sel = v.sel;
        int c = a.componentId(), op = a.option();
        switch (c) {
            case 7:
                if (a.slot() < 0 || a.slot() >= Native950PortState.ROSTER) return null;
                sel.crewSlot = a.slot();
                if (op == 2) hide(p, CREW, 144, false);
                return null;
            case 141: if (sel.crewSlot >= 0) hide(p, CREW, 144, false); return null;
            case 172: hide(p, CREW, 144, true); return null;
            case 171: { hide(p, CREW, 144, true); String m = Native950Port.dismiss(p, sel.crewSlot); if (m == null) sel.crewSlot = -1; return m; }
            case 16: sel.hireSlot = 3; return op == 2 ? recruit(p, v, 3) : null;
            case 37: sel.hireSlot = 0; return op == 2 ? recruit(p, v, 0) : null;
            case 59: sel.hireSlot = 1; return op == 2 ? recruit(p, v, 1) : null;
            case 81: sel.hireSlot = 2; return op == 2 ? recruit(p, v, 2) : null;
            case 103: return sel.hireSlot < 0 ? "Select a crewman to recruit first." : recruit(p, v, sel.hireSlot);
            case 43: return Native950Port.rerollHire(p, 0);
            case 65: return Native950Port.rerollHire(p, 1);
            case 87: return Native950Port.rerollHire(p, 2);
            case 35: hide(p, CREW, 147, false); return null;
            case 177: hide(p, CREW, 147, true); return null;
            case 176: hide(p, CREW, 147, true); return Native950Port.rerollCaptain(p);
            case 105: return Native950Port.useCrewRerollItem(p);
            default: return null;
        }
    }
    static String recruit(Player p, View v, int slot) {
        String m = Native950Port.recruit(p, slot);
        if (m == null) { v.sel.hireSlot = -1; p.sendMessage("You recruit a new " + (slot == 3 ? "captain" : "crewman") + "."); }
        return m;
    }

    // Buildings.
    static String buildingButton(Player p, View v, Native950Actions.InterfaceAction a) {
        int c = a.componentId();
        for (int i = 0; i < OPTION_BUTTONS.length; i++) if (c == OPTION_BUTTONS[i]) { v.sel.buildingOption = i; v.confirmBuild = false; hide(p, BUILDINGS, 149, true); return null; }
        switch (c) {
            case 144: v.page = (v.page + PAGES.length - 1) % PAGES.length; v.sel.buildingOption = 0; return null;
            case 145: v.page = (v.page + 1) % PAGES.length; v.sel.buildingOption = 0; return null;
            case 142: {
                String why = Native950PortBuildings.cannotBuild(p, Native950Port.port(p), PAGES[v.page], optionRow(v));
                if (why != null) return why;
                v.confirmBuild = true; hide(p, BUILDINGS, 149, false); return null;
            }
            case 52: v.confirmBuild = false; hide(p, BUILDINGS, 149, true); return null;
            case 53: {
                if (!v.confirmBuild) return null;
                v.confirmBuild = false; hide(p, BUILDINGS, 149, true);
                String m = Native950PortBuildings.build(p, PAGES[v.page], optionRow(v));
                if (m == null) p.sendMessage("You build the " + Native950PortBuildings.name(PAGES[v.page], optionRow(v)).toLowerCase() + ".");
                return m;
            }
            default: return null;
        }
    }
    /** Building row shown in option slot k: totems/icons skip their "empty" row 0. */
    static int optionRow(View v) {
        int b = PAGES[v.page];
        boolean hotspot = b >= Native950PortState.B_TOTEM1 && b <= Native950PortState.B_ICON3;
        return v.sel.buildingOption + (hotspot ? 1 : 0);
    }
    static void buildingTexts(Player p, Native950PortState s, View v) {
        int b = PAGES[v.page];
        String title;
        String[] names, effects; int[][] costs;
        if (b >= Native950PortState.B_TOTEM1 && b <= Native950PortState.B_TOTEM4) {
            title = "Totem hotspot " + (b - Native950PortState.B_TOTEM1 + 1);
            names = java.util.Arrays.copyOfRange(Native950PortBuildings.TOTEMS, 1, Native950PortBuildings.TOTEMS.length);
            effects = java.util.Arrays.copyOfRange(Native950PortBuildings.TOTEM_EFFECTS, 1, Native950PortBuildings.TOTEM_EFFECTS.length);
            costs = new int[names.length][]; for (int i = 0; i < names.length; i++) costs[i] = new int[]{6, 3000, 5, 2000};
        } else if (b >= Native950PortState.B_ICON1 && b <= Native950PortState.B_ICON3) {
            title = "Icon hotspot " + (b - Native950PortState.B_ICON1 + 1);
            names = java.util.Arrays.copyOfRange(Native950PortBuildings.ICONS, 1, Native950PortBuildings.ICONS.length);
            effects = new String[names.length]; costs = new int[names.length][];
            for (int i = 0; i < names.length; i++) { effects[i] = "Attracts the " + Native950PortData.ADVENTURERS[i + 1] + "."; costs[i] = new int[]{1, 1000, 0, 0}; }
        } else {
            Native950PortBuildings.Row[] rows = Native950PortBuildings.rows(b);
            title = "Upgrade " + rows[0].name.replace("Dilapidated ", "").replace("Standard ", "");
            names = new String[rows.length]; effects = new String[rows.length]; costs = new int[rows.length][];
            for (int i = 0; i < rows.length; i++) { names[i] = rows[i].name; effects[i] = rows[i].effect; costs[i] = new int[]{rows[i].type1, rows[i].cost1, rows[i].type2, rows[i].cost2}; }
        }
        text(p, BUILDINGS, 147, title);
        int current = s.buildings[b];
        boolean hotspot = b >= Native950PortState.B_TOTEM1 && b <= Native950PortState.B_ICON3;
        for (int k = 0; k < OPTION_PANELS.length; k++) {
            boolean shown = k < names.length;
            hide(p, BUILDINGS, OPTION_PANELS[k], !shown);
            if (!shown) continue;
            int row = hotspot ? k + 1 : k;
            int t = OPTION_TEXT[k];
            text(p, BUILDINGS, t, names[k] + (row == current ? " (built)" : ""));
            text(p, BUILDINGS, t + 1, "Bonus:<br>" + effects[k]);
            int[] cost = costs[k];
            text(p, BUILDINGS, t + 4, cost[1] > 0 ? String.format("%,d %s", cost[1], Native950PortData.RESOURCE_NAMES[cost[0]].toLowerCase()) : "Free");
            text(p, BUILDINGS, t + 6, cost[3] > 0 ? String.format("%,d %s", cost[3], Native950PortData.RESOURCE_NAMES[cost[2]].toLowerCase()) : "");
            hide(p, BUILDINGS, t + 3, true); hide(p, BUILDINGS, t + 5, true);
        }
    }

    /** Called every tick from the interactions loop: HUD on/off with the port, arrivals, and the reset. */
    public static void tick(Player p) {
        boolean in = inPort(p);
        View v = existing(p);
        // Walking away closes a port screen (the central-interface convention of the other native screens).
        if (v != null && v.modal != 0 && v.openedAt_tile != null && !v.openedAt_tile.matches(p)) close(p);
        if (in && (v == null || !v.hud)) { Native950Port.reset(p); openHud(p); }
        else if (!in && v != null && v.hud) { if (!v.remote) close(p); closeHud(p); }
        if (in && Native950Port.arrivals(p) > 0) refresh(p);
    }
}
