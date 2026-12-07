package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/**
 * SKILLS15 crafting: the Crafting system module (module id 208, the crafting agent's reserved id; save budget 0 - it keeps
 * no state). It exists for the player-aware NPC claim the module hooks give: the Master Crafter's "Talk to" becomes the
 * Crafting cape sale once the player has 99 Crafting ({@link Native950CraftingCape}); below that his harvested transcript
 * keeps running through the ordinary transcript owner.
 */
final class Native950BSysCrafting implements Native950BossModule {
    static final String KEY = "sys:crafting";

    @Override public String key() { return KEY; }
    @Override public int[] npcIds() { return new int[] {Native950CraftingCape.MASTER_CRAFTER}; }
    @Override public boolean handlesNpc(Player p, NPC n, int option) { return Native950CraftingCape.handlesNpc(p, n, option); }
    @Override public void interactNpc(Player p, NPC n, int option) { if (Native950CraftingCape.handlesNpc(p, n, option)) Native950CraftingCape.talk(p, n); }

}
