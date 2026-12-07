package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * SKILLS15 woodcutting: the Woodcutting system module (module id 205, the woodcutting agent's reserved id; save budget 0 -
 * state lives in feature tags 345-349, not tag 40). It only publishes per-player tree multilocs at login and runs their
 * timers: the Blisterwood Tree (varbit 11039: 0 unhealthy, 1 healthy/choppable, 2 repairing) and the nine bloodwood trees
 * (six-hour regrowth, crumbling logs).
 */
final class Native950BSysWoodcutting implements Native950BossModule {
    static final String KEY = "sys:woodcutting";

    @Override public String key() { return KEY; }
    @Override public void onLogin(Player p) { Native950WoodcuttingSkills15.publishBlisterwood(p); Native950WoodcuttingSkills15Bloodwood.publishAll(p); }
    @Override public void playerTick(Player p) { Native950WoodcuttingSkills15.blisterwoodTick(p); Native950WoodcuttingSkills15Bloodwood.tick(p); }
}
