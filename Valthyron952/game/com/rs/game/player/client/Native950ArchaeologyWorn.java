package com.rs.game.player.client;

import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/**
 * BIG8 PASS 2 Archaeology worn/backpack options (RS3 wiki, fetched 28 Sep 2026):
 * <ul>
 * <li>[[Master archaeologist's hat]] (worn) "Teleport", "Quick teleport", "Configure": "Unlimited teleports with full
 *     master archaeologist's outfit equipped to archaeological dig sites and collectors, through either an interface or
 *     a configurable single-click quick teleport". Teleport opens the standalone destination selector (720); Configure picks the
 *     quick-teleport destination (dig site or collector, saved in tag 80 flags bits 8-15).</li>
 * <li>[[Archaeology cape]] / master cape "Relic powers" (worn or carried): "allows the player to modify their relic
 *     powers at banks" - the Relic Powers window opens within 8 squares of a bank booth, chest or banker.</li>
 * <li>[[Archaeology journal]] (worn) "Teleport": to the Archaeology Campus, as from the backpack.</li>
 * </ul>
 */
public final class Native950ArchaeologyWorn {
    public static final int HAT = 49941, JOURNAL = 49429;
    static final int[] CAPES = {49396, 49397, 49401};
    private Native950ArchaeologyWorn() { }

    static boolean cape(int id) { for (int c : CAPES) if (c == id) return true; return false; }
    public static boolean handles(int itemId, String option) {
        if (option == null) return false;
        if (itemId == HAT) return option.equals("Teleport") || option.equals("Quick teleport") || option.equals("Configure");
        if (cape(itemId)) return option.equals("Relic powers");
        if (itemId == JOURNAL) return option.equals("Teleport") || Native950ArchaeologyJournalUi.handles(itemId, option);
        return false;
    }
    /** One routed worn option (the router proved the exact item is worn). */
    public static boolean worn(Player p, int itemId, String option) {
        if (p == null || !handles(itemId, option)) return false;
        if (cape(itemId)) return relicPowersAtBank(p);
        if (itemId == JOURNAL) return "Teleport".equals(option) ? Native950ArchaeologyTravel.item(p, JOURNAL) : Native950ArchaeologyJournalUi.item(p, option);
        if (!Native950ArchaeologyBoosts.fullMaster(p)) { p.sendMessage("The hat's teleports need the full master archaeologist's outfit."); return false; }
        if (option.equals("Teleport")) return Native950ArchaeologyTeleportUi.open(p,Native950ArchaeologyTeleportUi.HAT,-1);
        if (option.equals("Configure")) return Native950ArchaeologyTeleportUi.open(p,Native950ArchaeologyTeleportUi.CONFIGURE,-1);
        return Native950ArchaeologyTeleportUi.quick(p);
    }

    // ------------------------------------------------------------------ cape
    static boolean relicPowersAtBank(Player p) {
        if (!nearBank(p)) { p.sendMessage("You can change your relic powers with the cape at a bank."); return false; }
        return Native950ArchaeologyRelicsUi.open(p);
    }
    /** A bank booth, chest or banker within 8 squares. */
    static boolean nearBank(Player p) {
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
            int region = ((p.getX() >> 6) + dx) << 8 | ((p.getY() >> 6) + dy);
            Region r = World.getRegion(region, false);
            if (r == null) continue;
            List<WorldObject> objects = new ArrayList<>();
            if (r.getAllObjects() != null) objects.addAll(r.getAllObjects());
            if (r.getSpawnedObjects() != null) objects.addAll(r.getSpawnedObjects());
            for (WorldObject o : objects) if (o != null && o.getPlane() == p.getPlane() && Math.abs(o.getX() - p.getX()) <= 8 && Math.abs(o.getY() - p.getY()) <= 8 && Native950Bankers.isBankObject(o)) return true;
            List<Integer> npcs = r.getNPCsIndexes();
            if (npcs != null) for (int i : new ArrayList<>(npcs)) {
                NPC n = World.getNPCs().get(i);
                if (n != null && n.getPlane() == p.getPlane() && Math.abs(n.getX() - p.getX()) <= 8 && Math.abs(n.getY() - p.getY()) <= 8 && Native950Bankers.isBanker(n)) return true;
            }
        }
        return false;
    }
}
