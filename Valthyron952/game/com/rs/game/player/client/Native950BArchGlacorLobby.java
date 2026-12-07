package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;

/**
 * BOSSAUTH fronts: the Glacor Front lobby as the 950 cache builds it (wiki "Arch-Glacor" 37193665 Mechanics: "Mechanics can be
 * toggled either from the user interface or by speaking to the mage responsible"; "/Strategies" 37180168: "talk with the
 * relevant mage who handles the mechanic, or click the buttons on the overhead panel").
 * <ul>
 *   <li><b>The overhead panel</b> is interface 865 "Arch-Glacor Setup", whose frame (comp 16 onLoad 8420 ... 1005) names layout
 *       slot key 1005 = enum 7716 -> struct 21302 "HUD Overlays" (wrapper 1477:637, host 1477:639). Its script 16051
 *       (onVarpTransmit on varps 10171/10173) draws everything from varbits: 50129 Flurry (icon 8 / box 1), 50132 Pillars of Ice
 *       (9/2), 50128 Exposed Core (10/3), 50130 Frost Cannon (11/4), 50131 Glacyte Minions (12/5) - value 1 = enabled (gold
 *       tick 15172, else 15173); 50136 hard mode unlocked ("Enable Hardmode:", else "Hardmode locked"); 50127 hard mode on
 *       (box 22: 15168 / 15166); 50178 the enrage ("n% Enrage" in 13 when above 0), else 50143 = "n Active Mechanic(s)".
 *       Every icon and box carries the cache op "Toggle".</li>
 *   <li><b>The channellers</b> are cache multi-NPCs on the same varbits: 28262 Ariane (50131), 28256 Arianwyn (50129), 28265
 *       Akthanakos (50132), 28259 Charos (50130), 28253 Enakhra (50128), 28250 Azzanadra (50127, "Toggle hardmode"); value 1
 *       draws the first child of transformTo, 0 the second (2 nothing). Both children stand on the wiki map pin (Bucket
 *       coordinates) and each viewer sees the one its own varbit selects - the per-viewer multi-NPC pattern of
 *       {@link Native950ErnestTheChicken}. Op 3 ("Toggle mechanic" / "Toggle hardmode") toggles; "Talk to" is not built.</li>
 * </ul>
 * The choices persist in the boss save (slot 0 int 0: bits 0-4 mechanics, bit 5 hard mode on, bit 6 + bits 8-19 the last custom
 * enrage), so the varbits are re-sent on login and on entering the lobby.
 */
final class Native950BArchGlacorLobby {
    private Native950BArchGlacorLobby() { }
    static final String KEY = Native950BArchGlacor.KEY;
    /** Mechanic index (module bit order: minions, flurry, pillars, cannon, core) -> its varbit / panel icon / panel box. */
    static final int[] VARBIT = {50131, 50129, 50132, 50130, 50128}, ICON = {12, 8, 9, 11, 10}, BOX = {5, 1, 2, 4, 3};
    static final int HARD_ON = 50127, HARD_UNLOCKED = 50136, ACTIVE_COUNT = 50143, ENRAGE = 50178, HARD_BOX = 22;
    static final int PANEL = 865, ROOT = 1477, WRAPPER = 637, HOST = 639;
    /** Channeller children: {value-1 form, value-0 form, x, y} per mechanic index, then Azzanadra (hard mode). Wiki map pins. */
    static final int[][] MAGES = {
        {28263, 28264, 1756, 1107},   // Ariane - Glacyte Minions
        {28257, 28258, 1768, 1110},   // Arianwyn - Flurry
        {28266, 28267, 1765, 1108},   // Akthanakos - Pillars of Ice (2x2)
        {28260, 28261, 1759, 1107},   // Charos - Frost Cannon
        {28254, 28255, 1762, 1107},   // Enakhra - Exposed Core (2x2)
        {28251, 28252, 1758, 1112}};  // Azzanadra (Hardmode)
    /** The lobby between the Aqueduct Portal and the Superheat barrier (APPROXIMATED: the panel's retail trigger area is unpublished). */
    static final Native950BossAreas.Area LOBBY = Native950BossAreas.rect(1744, 1096, 1775, 1119, 0);
    static final Native950BossAreas.Watch WATCH = new Native950BossAreas.Watch(LOBBY, (p, inside) -> { if (inside) open(p); else close(p); });

    // ------------------------------------------------------------------ saved choices
    static int row(Player p) { return Native950BossState.getInt(p, KEY, 0, 0); }
    static boolean write(Player p, int value) { return Native950BossState.setInt(p, KEY, 0, 0, value); }
    static int mask(Player p) { return row(p) & 31; }
    static boolean hardOn(Player p) { return (row(p) & 32) != 0 && Native950BArchGlacor.unlocked(p); }
    /** The last enrage chosen at the hard-mode prompt, or -1 ("Use last custom enrage"). */
    static int lastCustom(Player p) { int r = row(p); return (r & 64) == 0 ? -1 : (r >>> 8) & 4095; }
    static boolean rememberCustom(Player p, int enrage) {
        if (enrage < 0 || enrage > 4000) return false;
        return write(p, (row(p) & 63) | 64 | (enrage << 8));
    }
    static boolean setMask(Player p, int mask) { return write(p, (row(p) & ~31) | (mask & 31)); }
    static boolean setHard(Player p, boolean on) { return write(p, on ? row(p) | 32 : row(p) & ~32); }

    // ------------------------------------------------------------------ varbits (the panel and the channellers)
    static void publish(Player p) {
        if (p == null || !p.isNative950() || p.getRealChannel() == null) return;
        int mask = mask(p);
        for (int i = 0; i < 5; i++) bit(p, VARBIT[i], (mask >> i) & 1);
        boolean unlocked = Native950BArchGlacor.unlocked(p), hard = hardOn(p);
        bit(p, HARD_UNLOCKED, unlocked ? 1 : 0);
        bit(p, HARD_ON, hard ? 1 : 0);
        bit(p, ACTIVE_COUNT, Integer.bitCount(mask));
        bit(p, ENRAGE, hard ? Math.max(0, Math.min(4000, Native950BArchGlacorHardRewards.enrage(p))) : 0);
    }
    /** Login: the channellers need the varbits wherever the player is; a player who logs in inside the lobby gets the panel. */
    static void login(Player p) { publish(p); if (p != null && LOBBY.contains(p)) open(p); }
    static void bit(Player p, int id, int value) { p.getVarsManager().setVarBit(id, value); p.getRealChannel().write(Native950Packets.varbitLarge(id, value)); }

    // ------------------------------------------------------------------ the panel (interface 865 in the HUD Overlays slot)
    static boolean shown(Player p) { return p != null && p.isNative950() && p.getInterfaceManager().getInterfaceParentId(PANEL) == ((ROOT << 16) | HOST); }
    static void open(Player p) {
        if (p == null || !p.isNative950() || p.getRealChannel() == null || Native950Instances.of(p) != null) return;
        publish(p);
        if (shown(p)) return;
        p.getRealChannel().write(Native950Packets.openSub(ROOT, HOST, PANEL, true));
        p.getInterfaceManager().registerNativeOpen(PANEL, ROOT, HOST);
        p.getRealChannel().write(Native950Packets.hideInterface(ROOT, WRAPPER, false));
        p.getRealChannel().write(Native950Packets.hideInterface(ROOT, HOST, false));
        for (int c : new int[]{1, 2, 3, 4, 5, 8, 9, 10, 11, 12, HARD_BOX}) p.getRealChannel().write(Native950Packets.interfaceEvents(PANEL, c, -1, -1, 2));
    }
    static void close(Player p) {
        if (!shown(p)) return;
        p.getRealChannel().write(Native950Packets.closeSub(ROOT, HOST));
        p.getInterfaceManager().unregisterNativeOpen(PANEL);
    }
    /** A click on the panel: the icons and their boxes toggle a mechanic, box 22 hard mode. */
    static boolean handleButton(Player p, Native950Actions.InterfaceAction a) {
        if (a == null || a.interfaceId() != PANEL) return false;
        if (!shown(p) || !LOBBY.contains(p) || a.option() != 1) return true;
        int c = a.componentId();
        if (c == HARD_BOX) { toggleHard(p); return true; }
        for (int i = 0; i < 5; i++) if (c == ICON[i] || c == BOX[i]) { toggle(p, i); return true; }
        return true;
    }
    static void toggle(Player p, int index) {
        if (index < 0 || index > 4) return;
        if (setMask(p, mask(p) ^ (1 << index))) publish(p);
    }
    static void toggleHard(Player p) {
        if (!Native950BArchGlacor.unlocked(p)) { publish(p); return; } // the panel reads "Hardmode locked"
        if (setHard(p, !hardOn(p))) publish(p);
    }

    // ------------------------------------------------------------------ the channellers
    static int mage(int id) { for (int i = 0; i < MAGES.length; i++) if (id == MAGES[i][0] || id == MAGES[i][1]) return i; return -1; }
    static boolean lobbyMage(NPC n) {
        int i = n == null ? -1 : mage(n.getId());
        return i >= 0 && n.getPlane() == 0 && n.getX() == MAGES[i][2] && n.getY() == MAGES[i][3];
    }
    /** The form the viewer's own varbit draws (value 1 -> first child, 0 -> second). */
    static boolean visible(Player viewer, NPC n) {
        if (viewer == null || !lobbyMage(n)) return true;
        int i = mage(n.getId());
        boolean on = i == 5 ? hardOn(viewer) : ((mask(viewer) >> i) & 1) == 1;
        return n.getId() == (on ? MAGES[i][0] : MAGES[i][1]);
    }
    static boolean handlesNpc(Player p, NPC n, int option) { return option == 3 && lobbyMage(n) && visible(p, n) && Native950Instances.of(p) == null; }
    static void interact(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        int i = mage(n.getId());
        if (i == 5) toggleHard(p); else toggle(p, i);
    }
    static int populateRegion(int region) {
        int placed = 0;
        for (int[] m : MAGES) for (int form = 0; form < 2; form++) {
            WorldTile tile = new WorldTile(m[2], m[3], 0);
            if (region != tile.getRegionId()) continue;
            boolean exists = false;
            for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == m[form] && n.matches(tile)) { exists = true; break; }
            if (exists) continue;
            NPC npc = NPC.createNative950Diagnostic(m[form], tile);
            if (Native950AuthoredSources.placeAuthored(npc, null, 0, "archGlacorLobby")) placed++;
        }
        return placed;
    }
    static boolean isAuthoredRow(int id, int x, int y, int plane) {
        int i = mage(id);
        return i >= 0 && plane == 0 && x == MAGES[i][2] && y == MAGES[i][3];
    }
}
