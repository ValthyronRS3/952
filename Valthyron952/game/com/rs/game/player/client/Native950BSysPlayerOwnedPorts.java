package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * BIG8 pass 2 ports: the player-owned port's seam into the boss framework's shared hooks, so the pass-2 surfaces
 * (workshop repairs by item-on-station, the Bank Box refusal before the workshop is built, ...) need no new line in
 * {@code Native950Interactions}. System row {@code {153, "sys:player-owned-ports", "Native950BSysPlayerOwnedPorts", 0}}
 * (153 = the ports row the pass-2 brief reserved; save budget 0 - the port keeps its own feature-state tag 60). The
 * pass-1 hooks (portals, staff, HUD, screens, Captain's Log) stay where pass 1 put them. The class holds no state.
 */
final class Native950BSysPlayerOwnedPorts implements Native950BossModule {
    static final String KEY = "sys:player-owned-ports";

    public String key() { return KEY; }
    public void verifyCacheBindings() { Native950PortWorkshop.verifyCacheBindings(); }

    public int[] objectIds() {
        Set<Integer> ids = new LinkedHashSet<>();
        for (int[] group : new int[][]{Native950PortWorkshop.ANVILS, Native950PortWorkshop.WORKBENCHES, Native950PortWorkshop.BANK_BOXES}) for (int id : group) ids.add(id);
        ids.add(Native950PortVisitors.MAP_TABLE); ids.add(Native950PortScenes.BAR_COUNTER); ids.add(Native950PortScenes.BARREL);
        ids.add(FORT_TABLE); ids.add(HOUSE_TABLE);
        for (int id = Native950PortScenes.CONTAINER_FIRST; id <= Native950PortScenes.CONTAINER_LAST; id++) ids.add(id); // Helping Hand storehouse
        int[] out = new int[ids.size()]; int i = 0; for (int id : ids) out[i++] = id; return out;
    }
    public int[] npcIds() {
        java.util.List<Integer> ids = new java.util.ArrayList<>(Native950PortVisitors.npcIds()); ids.add(Native950PortMeg.MEG);
        for (int id : Native950PortScenes.npcIds()) ids.add(id);
        for (int id : Native950PortArea.STAFF_IDS) ids.add(id); // examine only (the staff's clicks stay with Native950PortArea)
        int[] out = new int[ids.size()]; for (int i = 0; i < out.length; i++) out[i] = ids.get(i); return out;
    }

    // ---- NPCs: the day's visiting adventurers in the bar and Meg (per-viewer visibility on the shared port square)
    public boolean visible(Player viewer, NPC n) {
        if (n.getId() == Native950PortMeg.MEG) return Native950PortMeg.visible(viewer, n);
        return Native950PortScenes.visible(viewer, n) && Native950PortVisitors.visible(viewer, n);
    }
    public boolean handlesNpc(Player p, NPC n, int option) {
        return Native950PortArea.inPort(p) && (Native950PortVisitors.handles(n, option) || Native950PortMeg.handles(n, option) || Native950PortScenes.owns(p, n));
    }
    public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        if (n.getId() == Native950PortMeg.MEG) { Native950PortMeg.talk(p, n, option); return; }
        if (Native950PortScenes.owns(p, n)) {
            String m = n.getId() == Native950PortScenes.PATRON ? Native950PortScenes.serve(p, n)
                    : n.getId() == Native950PortScenes.STRANGER ? Native950PortScenes.identify(p, n)
                    : n.getId() == Native950PortScenes.ASSASSIN ? Native950PortScenes.talkNinja(p, n)
                    : n.getId() == Native950PortScenes.WORKER ? Native950PortScenes.talkWorker(p, n) : null;
            if (m != null) p.sendMessage(m);
            return;
        }
        Native950PortVisitors.talk(p, n, option);
    }
    public String examineNpc(Player p, NPC n) { String s = Native950PortScenes.examine(p, n); return s != null ? s : Native950PortArea.examine(n); }
    public void onLogin(Player p) { Native950PortNotices.login(p); Native950PortMeg.login(p); }

    // ---- objects
    /** The Bank Box before a refitted workshop: claimed only to refuse (the built one opens the bank through the router's
     *  chest path). */
    /** The Ports Table in Fort Forinthry's Command Centre: multiloc 124906 (3322,3540; varbit 52504 = the Command Centre
     *  tier, forms 124915..124917 [Manage, Teleport]) and the player-owned house Ports table 138491 [Manage, Teleport,
     *  Move] (wiki "Ports Table": the Manage option opens the same interface as reading the Captain's Log, and Teleport
     *  gives the same teleport as the log). Fort Forinthry's building state is not native yet, so the fort's table shows
     *  only once whatever builds the Command Centre sets varbit 52504. */
    static final int FORT_TABLE = 124906, HOUSE_TABLE = 138491;
    static boolean portsTable(WorldObject o) { return o != null && (o.getId() == FORT_TABLE || o.getId() == HOUSE_TABLE); }

    /** The bar counter's Last Orders form (81218 "Get beer" over the map's 81216, varbit 17436 = 2 for this player), and the
     *  Fort Forinthry Ports Table's built forms. */
    public boolean matches(WorldObject o, int clickedId, Player p) {
        if (o != null && o.getId() == FORT_TABLE) return clickedId >= 124915 && clickedId <= 124917;
        return o != null && o.getId() == Native950PortScenes.BAR_COUNTER && clickedId == Native950PortScenes.BAR_TAP && Native950PortScenes.active(p);
    }
    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (portsTable(o)) return option == 1 || option == 2;
        if (o == null || !Native950PortArea.inPort(p)) return false;
        if (o.getId() == Native950PortVisitors.MAP_TABLE) return option == 1;
        if (o.getId() == Native950PortScenes.BAR_COUNTER) return option == 1 && Native950PortScenes.active(p);
        if (Native950PortScenes.isStoreContainer(o)) return option == 1; // Helping Hand's storehouse (any time: "nothing of interest" outside the event)
        if (o.getId() == Native950PortScenes.BARREL) return option == 1 && Native950PortScenes.isEventBarrel(p, o);
        return Native950PortWorkshop.isBankBox(o.getId()) && !Native950PortArea.bankBoxUsable(p, o.getId());
    }
    public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        if (portsTable(o)) { if (option == 1) Native950PortLog.openLog(p); else Native950PortArea.logTeleport(p); return; }
        if (o.getId() == Native950PortVisitors.MAP_TABLE) { p.sendMessage(Native950PortVisitors.investigate(p)); return; }
        if (o.getId() == Native950PortScenes.BAR_COUNTER) { p.sendMessage(Native950PortScenes.getBeer(p)); return; }
        if (Native950PortScenes.isStoreContainer(o)) { p.sendMessage(Native950PortScenes.searchContainer(p, o)); return; }
        if (o.getId() == Native950PortScenes.BARREL) { p.sendMessage(Native950PortScenes.searchBarrel(p, o)); return; }
        p.sendMessage(option == 2 ? "The Bank Box is part of the workshop; build a refitted workshop to use it." : "The Bank Box can only be used once the workshop has been refitted.");
    }
    /** Superior armour and the port weapons used on the anvil (tetsu) or workbench (Death Lotus, seasinger). */
    public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        int station = o == null ? 0 : Native950PortWorkshop.stationOf(o.getId());
        return station != 0 && Native950PortArea.inPort(p) && Native950PortWorkshop.repairable(itemId, station);
    }
    public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (!acceptsItemOnObject(p, o, itemId)) return;
        p.sendMessage(Native950PortWorkshop.repair(p, slot, Native950PortWorkshop.stationOf(o.getId())));
    }

    // ---- lifecycle
    public void onLogout(Player p) { Native950PortMakeX.close(p); Native950PortScenes.lose(p, null); }

    public boolean handleButton(Player p, Native950Actions.InterfaceAction action) { return false; }
    public String describe(Player p) { return Native950Port.started(p) ? "port distance " + Native950Port.port(p).distance : "no port"; }
}
