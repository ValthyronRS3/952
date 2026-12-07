package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.*;

/**
 * BIG8 Archaeology travel (RS3 wiki Archaeology#Travel, [[Archaeology journal]], [[Archaeology teleport]],
 * [[Dig sites map]]; fetched 27 Sep 2026):
 * <ul>
 * <li>Archaeology journal "Teleport": to the Archaeology Campus.</li>
 * <li>Dig sites map (Archaeology Guild) "View": free fast travel to any dig site.</li>
 * <li>Archaeology teleport (single use): a dig site or a collector.</li>
 * </ul>
 * Historical hotspot anchors below remain in use by mystery reachability checks. Actual travel uses the separately
 * verified Native950ArchaeologyDestinations entrance arrivals. Guild map667 and item/outfit selector720 are
 * distinct native interfaces. Saved quick-destination ordinals retain their historical meaning.
 */
public final class Native950ArchaeologyTravel {
    public static final int JOURNAL = 49429, TELEPORT = 49935, DIG_SITES_MAP = 116436;
    static final Object[][] DIG_SITES = {
            {"Archaeology Campus", 3336, 3378, 0}, {"Kharid-et Dig Site", 0, 0, 0}, {"Infernal Source Dig Site", 0, 0, 0},
            {"Everlight Dig Site", 0, 0, 0}, {"Senntisten Dig Site", 0, 0, 0}, {"Stormguard Citadel Dig Site", 0, 0, 0},
            {"Warforge Dig Site", 0, 0, 0}, {"Orthen Dig Site", 0, 0, 0}, {"Daemonheim Dig Site", 0, 0, 0}, {"Moonrise Dig Site", 0, 0, 0}};
    static final Object[][] COLLECTORS = {
            {"Velucia", 3342, 3385, 0}, {"Soran, Emissary of Zaros", 3183, 3417, 0}, {"Sir Atcha", 2961, 3346, 0}, {"Isaura", 2923, 9701, 0},
            {"Lowse", 2991, 700, 2}, {"Chief Tess", 2547, 2852, 0}, {"Eblis", 3213, 2957, 0}, {"Artiefax", 2893, 3417, 0},
            {"Wise Old Man", 3088, 3254, 0}, {"Sharrigan", 5456, 2349, 0}, {"Giles", 5464, 2335, 0}, {"Art Critic Jacques", 3257, 3454, 2},
            {"Generals Bentnoze & Wartface", 2957, 3511, 0}};
    private Native950ArchaeologyTravel() { }

    /** Dig-site anchor: the first placement of that dig site outside the Campus teaching plots. */
    static WorldTile site(String name) {
        for (Object[] row : DIG_SITES) if (row[0].equals(name) && (Integer) row[1] > 0) return new WorldTile((Integer) row[1], (Integer) row[2], (Integer) row[3]);
        for (int region = 0; region < 65536; region++) for (Native950ArchaeologyData.Placement p : Native950ArchaeologyData.placements(region))
            if (region != 13365 && name.equals(digsite(p.object))) return new WorldTile(p.x, p.y, p.plane);
        return null;
    }
    static String digsite(int object) { Native950ArchaeologyData.Hotspot h = Native950ArchaeologyData.hotspot(object); return h == null ? null : h.digsite; }
    static WorldTile landing(WorldTile at) {
        World.getRegion(at.getRegionId(), true);
        for (int r = 0; r <= 8; r++) for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
            if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
            if (World.isFloorFree(at.getPlane(), at.getX() + dx, at.getY() + dy, 1)) return new WorldTile(at.getX() + dx, at.getY() + dy, at.getPlane());
        }
        return at;
    }
    public static boolean teleport(Player p, WorldTile at, String name) {
        if (p == null || at == null) return false;
        if (Native950Thieving.underCombat(p)) { p.sendMessage("You cannot teleport while you are in combat."); return false; }
        WorldTile to = landing(at);
        if (!p.getControlerManager().processItemTeleport(to)) return false;
        p.stopAll(); p.resetWalkSteps(); p.setRouteEvent(null); p.setNextWorldTile(to);
        p.getControlerManager().magicTeleported(com.rs.game.player.content.Magic.ITEM_TELEPORT);
        p.sendMessage("You teleport to " + name + ".");
        return true;
    }
    public static boolean handlesItem(int itemId, String option) {
        return "Teleport".equals(option) && (itemId == JOURNAL || itemId == TELEPORT);
    }
    public static boolean item(Player p, int itemId) { return item(p,itemId==TELEPORT?p.getInventory().items.lookupSlot(TELEPORT):-1,itemId); }
    public static boolean item(Player p,int slot,int itemId) {
        if(itemId==JOURNAL)return teleport(p,site("Archaeology Campus"),"the Archaeology Campus");
        return itemId==TELEPORT&&Native950ArchaeologyTeleportUi.open(p,Native950ArchaeologyTeleportUi.TOKEN,slot);
    }
    public static boolean isDigSitesMap(WorldObject o) { return o != null && o.getId() == DIG_SITES_MAP && "Dig sites map".equals(o.getDefinitions().name); }
    public static void map(Player p, Native950ProductionMenu menu) {
        Native950ArchaeologyMapUi.open(p, Native950ArchaeologyMapUi.FREE);
    }
}
