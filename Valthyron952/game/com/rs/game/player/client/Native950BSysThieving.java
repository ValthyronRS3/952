package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/**
 * SKILLS15 thieving: the Thieving system module (module id 214, the thieving agent's reserved id; save budget 0 - state
 * lives in feature tag 390, {@link Native950ThievingSkills15State}). It routes the content the module hooks give for free:
 * Pyramid Plunder ({@link Native950ThievingPyramidPlunder}: the Sophanem entrance doors, the guardian mummy placed in his
 * lobby, every per-player multiloc in the eight rooms, the spear traps' movement trigger, the five-minute clock and the
 * HUD), the Thieves' Guild training floor ({@link Native950ThievingSkills15Guild}), the pickpocketing lock-outs
 * ({@link Native950ThievingSkills15LockOut}) and the wiki-pinned pickpocket targets the world never placed
 * ({@link Native950ThievingSkills15Spawns}).
 */
final class Native950BSysThieving implements Native950BossModule {
    static final String KEY = "sys:thieving";

    @Override public String key() { return KEY; }

    @Override public void verifyCacheBindings() {
        Native950ThievingPyramidPlunder.verifyCacheBindings();
        Native950ThievingSkills15Guild.verifyCacheBindings();
        Native950ThievingSkills15LockOut.verifyCacheBindings();
        Native950ThievingSkills15Spawns.verifyCacheBindings();
    }

    @Override public int[] npcIds() {
        int[] guild = Native950ThievingSkills15Guild.npcIds();
        int[] out = java.util.Arrays.copyOf(guild, guild.length + 1);
        out[guild.length] = Native950ThievingPyramidPlunder.GUARDIAN_MUMMY;
        return out;
    }
    @Override public int[] objectIds() {
        java.util.List<Integer> ids = new java.util.ArrayList<>();
        for (int id = Native950ThievingPyramidPlunder.URN_FIRST; id <= Native950ThievingPyramidPlunder.URN_LAST; id++) ids.add(id);
        for (int id : Native950ThievingPyramidPlunder.DOOR_PARENTS) ids.add(id);
        for (int id = Native950ThievingPyramidPlunder.ANONYMOUS_FIRST; id <= Native950ThievingPyramidPlunder.ANONYMOUS_LAST; id++) ids.add(id);
        for (int id : new int[]{Native950ThievingPyramidPlunder.HIDDEN_A, Native950ThievingPyramidPlunder.HIDDEN_B, Native950ThievingPyramidPlunder.CHEST,
                Native950ThievingPyramidPlunder.SARCOPHAGUS, Native950ThievingPyramidPlunder.ENGRAVED, Native950ThievingPyramidPlunder.EXIT_DOOR,
                Native950ThievingPyramidPlunder.LOBBY_EXIT, Native950ThievingPyramidPlunder.TRAP_A, Native950ThievingPyramidPlunder.TRAP_B}) ids.add(id);
        for (int id : Native950ThievingSkills15Guild.objectIds()) ids.add(id);
        int[] out = new int[ids.size()];
        for (int i = 0; i < out.length; i++) out[i] = ids.get(i);
        return out;
    }

    @Override public int[] itemIds() { return new int[]{Native950ThievingSkills15LockOut.RESET_TOKEN}; }
    @Override public boolean handlesItem(Player p, int id, String option) { return Native950ThievingSkills15LockOut.handlesItem(id, option); }
    @Override public void useInventory(Player p, int slot, int id, String option) { if (Native950ThievingSkills15LockOut.handlesItem(id, option)) Native950ThievingSkills15LockOut.activate(p); }

    // ------------------------------------------------------------------ objects
    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        return Native950ThievingPyramidPlunder.accepts(p, o, option) || Native950ThievingSkills15Guild.acceptsObject(p, o, option);
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        if (Native950ThievingPyramidPlunder.accepts(p, o, option)) Native950ThievingPyramidPlunder.use(p, o, option);
        else if (Native950ThievingSkills15Guild.acceptsObject(p, o, option)) Native950ThievingSkills15Guild.useObject(p, o, option);
    }
    @Override public WorldTile approach(Player p, WorldObject o, int option) {
        WorldTile t = Native950ThievingPyramidPlunder.approach(p, o, option);
        return t != null ? t : Native950ThievingSkills15Guild.approach(p, o, option);
    }
    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        return Native950ThievingPyramidPlunder.matches(o, clickedId, p) || Native950ThievingSkills15Guild.matches(o, clickedId, p);
    }

    // ------------------------------------------------------------------ NPCs
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        return Native950ThievingPyramidPlunder.handlesNpc(n, option) || Native950ThievingSkills15Guild.handlesNpc(p, n, option);
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (Native950ThievingPyramidPlunder.handlesNpc(n, option)) Native950ThievingPyramidPlunder.interactNpc(p, n, option);
        else if (Native950ThievingSkills15Guild.handlesNpc(p, n, option)) Native950ThievingSkills15Guild.interactNpc(p, n, option);
    }
    @Override public boolean visible(Player viewer, NPC n) { return Native950ThievingSkills15LockOut.visible(viewer, n); }

    // ------------------------------------------------------------------ population
    @Override public int populateRegion(int region) {
        return Native950ThievingPyramidPlunder.populate(region) + Native950ThievingSkills15LockOut.populate(region) + Native950ThievingSkills15Guild.populate(region)
                + Native950ThievingSkills15Spawns.populate(region);
    }
    @Override public boolean isAuthoredRow(int id, int x, int y, int plane) {
        return Native950ThievingPyramidPlunder.authoredRow(id, x, y, plane) || Native950ThievingSkills15LockOut.authoredRow(id, x, y, plane) || Native950ThievingSkills15Guild.authoredRow(id, x, y, plane)
                || Native950ThievingSkills15Spawns.authoredRow(id, x, y, plane);
    }
    @Override public void worldCleared() { Native950ThievingPyramidPlunder.worldCleared(); Native950ThievingSkills15LockOut.worldCleared(); Native950ThievingSkills15Guild.worldCleared(); Native950ThievingSkills15Spawns.worldCleared(); }

    // ------------------------------------------------------------------ player hooks
    @Override public void afterMovement(Player p, int fromX, int fromY, int fromPlane) { Native950ThievingPyramidPlunder.moved(p, fromX, fromY, fromPlane); Native950ThievingSkills15Guild.moved(p, fromX, fromY, fromPlane); }
    @Override public void playerTick(Player p) { Native950ThievingPyramidPlunder.tick(p); Native950ThievingSkills15LockOut.tick(p); Native950ThievingSkills15Guild.tick(p); }
    @Override public void onLogin(Player p) {
        // A round never survives a session: a player saved inside the pyramid starts outside its northern entrance.
        if (Native950ThievingPyramidPlunder.inPyramid(p) || Native950ThievingPyramidPlunder.inLobby(p)) p.setNextWorldTile(new WorldTile(Native950ThievingPyramidPlunder.OUTSIDE));
        Native950ThievingPyramidPlunder.clearVars(p);
        Native950ThievingSkills15Guild.onLogin(p); // hanky points to the currency pouch's varbit; the practice chests/doors when saved inside the guild
    }
    @Override public void onLogout(Player p) { Native950ThievingPyramidPlunder.end(p); }
    @Override public void onPlayerDeath(Player p) { Native950ThievingPyramidPlunder.end(p); }
    @Override public WorldTile devTile() { return new WorldTile(Native950ThievingPyramidPlunder.OUTSIDE); }
}
