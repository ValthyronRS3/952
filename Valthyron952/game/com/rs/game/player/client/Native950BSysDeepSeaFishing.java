package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/**
 * SKILLS15 fishing: the Deep Sea Fishing hub's seam into the router, world and session - system row 202 of the boss module
 * table ({@code {202, "sys:deep-sea-fishing", "Native950BSysDeepSeaFishing", 0}}; 202 is the fishing agent's reserved
 * module id, save budget 0: state lives in feature tags 330/331). The table gives a module the NPC, object and item
 * options, region population and ticks through the shared router lines, so no router line was added for the hub.
 * Every method delegates; the class holds no state.
 */
final class Native950BSysDeepSeaFishing implements Native950BossModule {
    static final String KEY = "sys:deep-sea-fishing";

    public String key() { return KEY; }
    public void verifyCacheBindings() { Native950FishingDeepSea.verifyCacheBindings(); }
    public int[] npcIds() { return new int[]{Native950FishingDeepSea.GOOMAH, Native950FishingDeepSea.MISTY, Native950FishingDeepSea.JUDD, Native950FishingDeepSea.GREGG}; }
    public int[] objectIds() { return new int[]{Native950FishingDeepSeaPeople.ROWBOAT, Native950FishingDeepSeaPeople.BANK_BOAT, Native950FishingDeepSeaPeople.MAGICAL_NET, Native950FishingDeepSeaPeople.LADDER}; }
    public int[] itemIds() {
        return new int[]{Native950FishingDeepSea.MINNOWS, Native950FishingDeepSea.BARREL, Native950FishingDeepSea.BROKEN_ROD, Native950FishingDeepSea.FISHBOWL,
                Native950FishingDeepSea.BOTTLE, Native950FishingDeepSea.NOTES};
    }

    public boolean handlesNpc(Player p, NPC n, int option) { return Native950FishingDeepSeaPeople.handlesNpc(p, n, option); }
    public void interactNpc(Player p, NPC n, int option) { Native950FishingDeepSeaPeople.interactNpc(p, n, option); }

    public boolean acceptsObject(Player p, WorldObject o, int option) { return Native950FishingDeepSeaPeople.acceptsObject(p, o, option); }
    public void useObject(Player p, WorldObject o, int option) { Native950FishingDeepSeaPeople.useObject(p, o, option); }

    public boolean handlesItem(Player p, int id, String option) { return Native950FishingDeepSeaPeople.handlesItem(p, id, option); }
    public void useInventory(Player p, int slot, int id, String option) { Native950FishingDeepSeaPeople.useInventory(p, slot, id, option); }

    public void playerTick(Player p) { Native950FishingDeepSea.playerTick(p); }
    public void onLogin(Player p) { Native950FishingSkills15.publish(p); }
    public void onLogout(Player p) { Native950FishingDeepSea.onLogout(p); }

    public int populateRegion(int region) { return Native950FishingDeepSea.populateRegion(region) + Native950FishingDeepSeaPeople.populateRegion(region); }
    public boolean isAuthoredRow(int npcId, int x, int y, int plane) { return Native950FishingDeepSeaPeople.isAuthoredRow(npcId, x, y, plane); }
    public void worldTick() { Native950FishingDeepSea.worldTick(); Native950FishingDeepSeaEvents.worldTick(); Native950FishingSpotMovement.worldTick(); }
    public void worldCleared() { Native950FishingDeepSea.worldCleared(); Native950FishingDeepSeaPeople.worldCleared(); Native950FishingDeepSeaEvents.worldCleared(); Native950FishingSpotMovement.worldCleared(); }

    public WorldTile devTile() { return new WorldTile(Native950FishingDeepSeaPeople.HUB_ARRIVAL); }
    public String describe(Player p) { return "boosts=" + java.util.Arrays.toString(Native950FishingSkills15.boosts(p)) + " ring=" + Native950FishingDeepSeaPeople.ringReturned(p); }
}
