package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.utils.Utils;

/**
 * The Mage of Zamorak north of Edgeville, the way into the Abyss (RS3 wiki "Abyss", "Mage of Zamorak").
 *
 * The Wilderness mage is multi-NPC 2257 (varbit 47422) at 3106,3558,0; its default form 24241 has
 * [Talk to, null, Trade, Teleport, Configure]. "Teleport" sends the player to the Abyss unless they are teleport blocked, and
 * "players who enter the Abyss will have their prayer points drained to 0". Enter the Abyss (miniquest) has no native
 * implementation, so it is not enforced (project rule: ungated until the quest exists).
 *
 * SKILLS15: the outer-ring obstacles are placed multilocs (7142..7153) after all; the mage now lands the player in the outer
 * ring (Native950RunecraftingSkills15Abyss.plan) and casts his teleother (INFERRED 1979 + spot 4). The Configure option
 * (left-click Teleport) is not implemented.
 */
final class Native950RunecraftingAbyssMage {
    static final int MAGE = 2257, MAGE_FORM = 24241, TELEPORT_OPTION = 4;
    static final WorldTile HOME = new WorldTile(3106, 3558, 0), INNER_RING = new WorldTile(3038, 4834, 0);

    private Native950RunecraftingAbyssMage() { }

    static boolean verified() {
        return Native950RunecraftingWikiPassAssets.verified("npc", MAGE) && Native950RunecraftingWikiPassAssets.verified("npc", MAGE_FORM);
    }

    /** Places the mage once when his region loads. */
    static synchronized void populateRegion(int region) {
        if (region != HOME.getRegionId() || !verified()) return;
        for (NPC existing : World.getNPCs())
            if (existing != null && existing.getId() == MAGE && existing.matches(HOME)) return;
        NPC npc = NPC.createNative950(MAGE, new WorldTile(HOME), 1);
        World.addNative950Npc(npc);
        try { World.updateEntityRegion(npc); } catch (RuntimeException failure) { World.removeNative950Npc(npc); throw failure; }
    }

    static boolean handles(NPC npc, int option) { return npc != null && npc.getId() == MAGE && option == TELEPORT_OPTION && verified(); }

    static boolean teleport(Player p, NPC npc) {
        if (p == null || !p.isNative950() || !handles(npc, TELEPORT_OPTION)) return false;
        if (p.getTeleBlockDelay() > Utils.currentTimeMillis()) { p.sendMessage("You cannot be teleported while teleport blocked."); return false; }
        WorldTile landing = Native950RunecraftingSkills15Abyss.plan(p, Native950BossRandom.live()); // SKILLS15 runecrafting: the outer ring, not the centre
        World.getRegion(landing.getRegionId(), true);
        if (!World.isFloorFree(landing.getPlane(), landing.getX(), landing.getY()) || !p.getControlerManager().processObjectTeleport(landing)) return false;
        p.getActionManager().forceStop(); if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);
        if (p.getPrayer() != null) p.getPrayer().drainPrayer(p.getPrayer().getPrayerpoints(), true);
        p.resetWalkSteps(); p.setRouteEvent(null); p.setNextWorldTile(landing); Native950RunecraftingSkills15Abyss.mageCast(npc);
        p.sendMessage("The Mage of Zamorak teleports you into the Abyss; your prayer is drained.");
        return true;
    }
}
