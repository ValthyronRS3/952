package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;

/**
 * big8 arc pass: The Arc's seam into the router, world and session. It is a system row of the boss module table
 * ({@code {65, "sys:the-arc", "Native950BSysTheArc", 0}}; id 65 is the arc agent's reserved number, save budget 0 -
 * the Arc keeps its own feature-state tag 65), because that table already gives a module every hook the Arc needs
 * (NPC, object and item options, interface buttons, region population, ticks) through the shared router lines the
 * BOSSES pass installed. Every method delegates to {@link Native950Arc}; the class holds no state.
 */
final class Native950BSysTheArc implements Native950BossModule {
    static final String KEY = "sys:the-arc";

    public String key() { return KEY; }
    public void verifyCacheBindings() { Native950Arc.verifyCacheBindings(); }
    public int[] npcIds() { return Native950Arc.npcIds(); }
    public int[] objectIds() { return Native950Arc.objectIds(); }
    public int[] itemIds() { return Native950Arc.itemIds(); }

    public boolean handlesNpc(Player p, NPC n, int option) { return Native950Arc.handlesNpc(p, n, option); }
    public void interactNpc(Player p, NPC n, int option) { Native950Arc.interactNpc(p, n, option); }
    public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) { return Native950ArcGathering.acceptsItemOnNpc(p, n, itemId); }
    public void useItemOnNpc(Player p, NPC n, int slot, int itemId) { Native950ArcGathering.useItemOnNpc(p, n, slot, itemId); }
    public void onNpcDeath(Player credited, NPC n) { Native950ArcContracts.onKill(credited, n); }

    public boolean acceptsObject(Player p, WorldObject o, int option) { return Native950Arc.acceptsObject(p, o, option); }
    public void useObject(Player p, WorldObject o, int option) { Native950Arc.useObject(p, o, option); }

    public boolean handlesItem(Player p, int id, String option) { return Native950Arc.handlesItem(p, id, option); }
    public void useInventory(Player p, int slot, int id, String option) { Native950Arc.useInventory(p, slot, id, option); }
    public boolean handlesPair(Player p, int a, int b) { return Native950ArcGathering.handlesPair(p, a, b) || Native950ArcJournal.handlesPair(a, b); }
    public boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        if (Native950ArcJournal.handlesPair(idA, idB)) return Native950ArcJournal.combine(p, idA, idB);
        return Native950ArcGathering.combine(p, slotA, idA, slotB, idB);
    }


    public boolean handleButton(Player p, Native950Actions.InterfaceAction action) { return Native950Arc.handleButton(p, action); }
    public void playerTick(Player p) { Native950Arc.playerTick(p); }
    public void onLogout(Player p) { Native950ArcTravel.closeMap(p); }
    public void onLogin(Player p) {
        Native950ArcVars.forget(p); Native950ArcVars.publish(p, true); Native950ArcCurrencyPouch.arm(p); Native950ArcPortals.publish(p); Native950ArcBerries.publish(p);
        Native950ArcCastaways.forget(p); Native950ArcCastaways.publish(p, true); // PASS 2: the bottle varbits
    }


    public boolean matches(WorldObject o, int clickedId, Player p) { return Native950ArcPortals.matches(o, clickedId) || Native950ArcBerries.matches(o, clickedId) || Native950ArcCastaways.matches(o, clickedId); }
    public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) { return Native950ArcBerries.acceptsItemOnObject(p, o, itemId); }
    public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) { if (Native950ArcBerries.acceptsItemOnObject(p, o, itemId)) Native950ArcBerries.plant(p, o, slot, itemId); }

    public int populateRegion(int region) { return Native950ArcPopulation.populateRegion(region) + Native950ArcKami.populateRegion(region) + Native950ArcEntity.populateRegion(region); }
    public boolean isAuthoredRow(int npcId, int x, int y, int plane) { return Native950ArcPopulation.isAuthoredRow(npcId, x, y, plane); }
    public void worldTick() { Native950ArcGathering.worldTick(); Native950ArcEntity.worldTick(); Native950ArcBirds.worldTick(); }
    public void worldCleared() { Native950ArcPopulation.worldCleared(); Native950ArcGathering.worldCleared(); Native950ArcKami.worldCleared(); Native950ArcEntity.worldCleared(); Native950ArcBirds.worldCleared(); }

    /** PASS 2: Goshima's malignant entity kills safely and wakes the player on the Goshima docks (wiki Jiangshi). */
    public String safeDeath(Player p) { return Native950ArcEntity.safeDeath(p); }
    public WorldTile respawnTile(Player p) { return Native950ArcEntity.respawnTile(p); }

    public WorldTile devTile() { return Native950Arc.devTile(); }
    public String describe(Player p) { return Native950ArcContracts.describe(Native950ArcState.get(p)); }
}
