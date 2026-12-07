package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SKILLS15 mining: the Mining system module (module id 200, the mining agent's reserved id; save budget 0 - state lives
 * in feature tag 320, not tag 40). It owns the Lava Flow Mine world: the Keldagrim Entrance / mine Exit pair (both listed
 * as unrouted in reports/probes/navigation-remaining-attribution-950.tsv), the 64 steam gauges (multi-loc 57033 ->
 * 57034/57035 "Check"), broken boilers (57187 "Repair"/"Inspect"), Foreman Jaak (13395 at the wiki pin 2179,5664) and
 * the per-player Liquid Gold Nymph (npc 14, drawn for its owner only). The logic is in {@link Native950MiningLavaFlow}.
 */
final class Native950BSysMining implements Native950BossModule {
    static final String KEY = "sys:mining";

    @Override public String key() { return KEY; }

    @Override public void verifyCacheBindings() {
        Native950Dnd.requireNpc(Native950MiningLavaFlow.JAAK, "Foreman Jaak");
        Native950Dnd.requireNpc(Native950MiningLavaFlow.NYMPH, "Liquid Gold Nymph");
        Native950Dnd.requireObject(Native950MiningLavaFlow.ENTRANCE, "Entrance");
        Native950Dnd.requireObject(Native950MiningLavaFlow.EXIT, "Exit");
        Native950Dnd.requireObject(Native950MiningLavaFlow.GAUGE_A, "Steam gauge");
        Native950Dnd.requireObject(Native950MiningLavaFlow.BOILER_BROKEN, "Boiler");
    }

    @Override public int[] npcIds() { return new int[]{Native950MiningLavaFlow.JAAK, Native950MiningLavaFlow.NYMPH}; }

    @Override public int[] objectIds() {
        return new int[]{Native950MiningLavaFlow.ENTRANCE, Native950MiningLavaFlow.EXIT, Native950MiningLavaFlow.GAUGE, Native950MiningLavaFlow.BOILER_BROKEN};
    }

    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        return o != null && o.getId() == Native950MiningLavaFlow.GAUGE
                && (clickedId == Native950MiningLavaFlow.GAUGE_A || clickedId == Native950MiningLavaFlow.GAUGE_B);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null) return false;
        switch (o.getId()) {
            case Native950MiningLavaFlow.ENTRANCE: return option == 1 && o.getX() == 2940 && o.getY() == 10196;
            case Native950MiningLavaFlow.EXIT: return option == 1 && Native950MiningLavaFlow.inMine(o);
            case Native950MiningLavaFlow.GAUGE: return option == 1 && Native950MiningLavaFlow.inMine(o);
            case Native950MiningLavaFlow.BOILER_BROKEN: return (option == 1 || option == 2) && Native950MiningLavaFlow.inMine(o);
            default: return false;
        }
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        switch (o.getId()) {
            case Native950MiningLavaFlow.ENTRANCE: Native950MiningLavaFlow.travel(p, true); break;
            case Native950MiningLavaFlow.EXIT: Native950MiningLavaFlow.travel(p, false); break;
            case Native950MiningLavaFlow.GAUGE: Native950MiningLavaFlow.checkGauge(p, o); break;
            case Native950MiningLavaFlow.BOILER_BROKEN:
                if (option == 1) Native950MiningLavaFlowBoilers.repair(p, o); else Native950MiningLavaFlowBoilers.inspect(p, o);
                break;
            default:
        }
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null || option != 1) return false;
        if (n.getId() == Native950MiningLavaFlow.JAAK) return Native950MiningLavaFlow.inMine(n);
        return n.getId() == Native950MiningLavaFlow.NYMPH && Native950MiningLavaFlow.owns(n, p);
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        if (n.getId() == Native950MiningLavaFlow.JAAK) Native950MiningLavaFlow.talkJaak(p, n);
        else Native950MiningLavaFlow.talkNymph(p, n);
    }

    @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) {
        if (n == null) return false;
        if (n.getId() == Native950MiningLavaFlow.NYMPH) return Native950MiningLavaFlow.owns(n, p);
        return n.getId() == Native950MiningLavaFlow.JAAK && Native950MiningLavaFlow.inMine(n) && Native950MiningLavaFlow.ungilded(itemId) >= 0;
    }

    @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        if (!acceptsItemOnNpc(p, n, itemId)) return;
        if (n.getId() == Native950MiningLavaFlow.NYMPH) Native950MiningLavaFlow.itemOnNymph(p, n, slot, itemId);
        else Native950MiningLavaFlow.itemOnJaak(p, n, slot, itemId);
    }

    /** The nymph "only appears to one player at a time" (Liquid Gold Nymph). */
    @Override public boolean visible(Player viewer, NPC n) {
        return n == null || n.getId() != Native950MiningLavaFlow.NYMPH || !Native950MiningLavaFlow.isNymph(n) || Native950MiningLavaFlow.owns(n, viewer);
    }

    private final Map<Integer, List<NPC>> placed = new HashMap<Integer, List<NPC>>();

    @Override public int populateRegion(int region) {
        if (placed.containsKey(region) || Native950MiningLavaFlow.JAAK_TILE.getRegionId() != region) return 0;
        List<NPC> list = new ArrayList<NPC>();
        list.add(Native950Dnd.spawnNpc(Native950MiningLavaFlow.JAAK, Native950MiningLavaFlow.JAAK_TILE, 0));
        placed.put(region, list);
        return 1;
    }

    @Override public boolean isAuthoredRow(int id, int x, int y, int plane) {
        WorldTile t = Native950MiningLavaFlow.JAAK_TILE;
        return id == Native950MiningLavaFlow.JAAK && x == t.getX() && y == t.getY() && plane == t.getPlane();
    }

    @Override public void worldTick() { Native950MiningLavaFlow.worldTick(); }

    @Override public void worldCleared() { placed.clear(); Native950MiningLavaFlow.worldCleared(); }

    /** "Even if the 5 minutes aren't up, she will disappear upon logout and disconnection." */
    @Override public void onLogout(Player p) { Native950MiningLavaFlow.dismiss(p); Native950Rockertunities.clear(p); }

    @Override public WorldTile devTile() { return Native950MiningLavaFlow.INSIDE; }

    @Override public String describe(Player p) {
        Native950MiningLavaFlow.ensureFlow();
        return "Lava Flow Mine: blockage in channel " + Native950MiningLavaFlow.channelLetter(Native950MiningLavaFlow.blockedChannel)
                + " segment " + (Native950MiningLavaFlow.blockedSegment + 1) + "; crust progress " + Native950MiningLavaFlow.storedProgress(p) + "/65000";
    }
}
