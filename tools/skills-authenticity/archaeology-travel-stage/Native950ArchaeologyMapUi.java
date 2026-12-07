package com.rs.game.player.client;

import com.rs.cache.loaders.DBRow;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;

/**
 * BIG8 PASS 2 Archaeology: the retail "Archaeological Dig Sites" map (interface 667, 576x360 like the lodestone
 * network's 560x320 map) for the Guild's free dig sites map. The hat and single-use token use their separate
 * original720 destination selector. Arrivals are the Wiki entrance locations mapped through this cache.
 *
 * <p>Decoded (28 Sep 2026): the server runs script 14794(current dig-site row) after mounting; it lists enum 14057's
 * nine dig sites (DB table 86: column 2 name, 6 level) as 667:11 children with op 1 "Info" and op 2 "Fast travel";
 * the info panel's own "Fast travel" button is 667:22; 667:27 closes.</p>
 */
public final class Native950ArchaeologyMapUi implements Native950ArchaeologyUi.Screen {
    public static final int FACE = 667, SITES = 11, TRAVEL = 22, CLOSE = 27, ENUM = 14057, SCRIPT = 14794;
    public static final int FREE = 0, TOKEN = 1;
    final int mode;
    Native950ArchaeologyMapUi(int mode) { this.mode = mode; }
    public int face() { return FACE; }
    public int width() { return 576; }
    public int height() { return 360; }
    public int closeComponent() { return CLOSE; }

    /** Dig site i of the map: {row, level}, name via {@link #name}. */
    static int count() { return RS3ClientScriptMap.getMap(ENUM).getSize(); }
    static int row(int slot) { Object v = RS3ClientScriptMap.getMap(ENUM).getValue(slot); return v instanceof Integer ? (Integer) v : -1; }
    static String name(int slot) {
        int row = row(slot); if (row < 0) return null;
        DBRow r = DBRow.getDBRow(row);
        return r == null || r.data == null || r.data.length < 3 || r.data[2] == null ? null : String.valueOf(r.data[2][0]);
    }
    static int level(int slot) {
        int row = row(slot); if (row < 0) return 1;
        DBRow r = DBRow.getDBRow(row);
        return r == null || r.data == null || r.data.length < 7 || r.data[6] == null ? 1 : (Integer) r.data[6][0];
    }
    static WorldTile landing(int slot) { String n = name(slot); return n == null ? null : Native950ArchaeologyDestinations.site(n + " Dig Site"); }
    /** The dig site the player stands in (within 64 tiles of its landing), for "You are here"; -1 elsewhere. */
    static int here(Player p) {
        for (int i = 0; i < count(); i++) { WorldTile t = landing(i); if (t != null && t.getPlane() == p.getPlane() && Math.abs(t.getX() - p.getX()) <= 64 && Math.abs(t.getY() - p.getY()) <= 64) return row(i); }
        return -1;
    }

    public static boolean open(Player p, int mode) { return mode==TOKEN?Native950ArchaeologyTeleportUi.open(p,Native950ArchaeologyTeleportUi.TOKEN,p.getInventory().items.lookupSlot(Native950ArchaeologyTravel.TELEPORT)):Native950ArchaeologyUi.open(p, new Native950ArchaeologyMapUi(FREE)); }
    public void publish(Player p, Native950ArchaeologyUi.View v) {
        v.write(Native950Packets.runClientScript(SCRIPT, here(p)));
        v.write(Native950Packets.interfaceEvents(FACE, SITES, 0, Math.max(0, count() - 1), 2 | 4));
        v.write(Native950Packets.interfaceEvents(FACE, TRAVEL, -1, -1, 2));
    }
    public boolean button(Player p, Native950ArchaeologyUi.View v, Native950Actions.InterfaceAction a) {
        if (a.componentId() == SITES && a.slot() >= 0 && a.slot() < count()) {
            v.selected = a.slot();
            if (a.option() == 2) travel(p, a.slot());
            return true;
        }
        if (a.componentId() == TRAVEL && v.selected >= 0) travel(p, v.selected);
        return true;
    }
    boolean travel(Player p, int slot) {
        String n = name(slot); WorldTile t = landing(slot);
        if (n == null || t == null) { p.sendMessage("That dig site cannot be reached yet."); return false; }
        if (p.getSkills().getLevelForXp(Skills.ARCHAEOLOGY) < level(slot)) { p.sendMessage("You need level " + level(slot) + " Archaeology to travel to " + n + "."); return false; }
        Native950ArchaeologyUi.close(p);
        return Native950ArchaeologyTravel.teleport(p, t, n + " Dig Site");
    }
}
