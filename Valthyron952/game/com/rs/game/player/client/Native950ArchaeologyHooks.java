package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/**
 * BIG8 Archaeology: the single entry point the shared {@code Native950Interactions} calls (one line per surface), so
 * the branch merges with minimal shared-file churn. NPCs: collectors' "Archaeology collection", Reiniger's
 * "Check qualifications", Ezreal's "Shop". Objects: the mysterious monolith and the research notes. Backpack items:
 * soil box, consumables, relics, tetracompass and ancient casket.
 */
public final class Native950ArchaeologyHooks {
    private Native950ArchaeologyHooks() { }

    public static boolean handlesNpc(NPC npc, int option) {
        return npc != null && npc.isNative950() && (Native950ArchaeologyTutorial.handles(npc, option) || Native950ArchaeologyCollections.handles(npc, option) || Native950ArchaeologyGuild.handles(npc, option)
                || Native950ArchaeologyMysteries.handles(npc, option)); // BIG8P2: dig site managers' "Mysteries"
    }
    public static void interactNpc(Player p, NPC npc, int option, Native950ProductionMenu menu) {
        if (p == null || !handlesNpc(npc, option)) return;
        if (Native950ArchaeologyTutorial.npc(p,npc,option,menu)) return;
        if (Native950ArchaeologyCollections.handles(npc, option)) Native950ArchaeologyCollections.open(p, npc, menu);
        else if (Native950ArchaeologyMysteries.handles(npc, option)) Native950ArchaeologyMysteries.interact(p, npc, menu);
        else Native950ArchaeologyGuild.interact(p, npc, option, menu);
    }
    public static boolean handlesItem(int itemId, String option) { return Native950ArchaeologyItems.handles(itemId, option); }
    /** BIG8P2: item on item - cup of soil tea, relic combinations. */
    public static boolean handlesUse(int a, int b) { return Native950ArchaeologyDevices.handlesUse(a, b) || Native950ArchaeologyRelicSources.handlesUse(a, b); }
    public static boolean use(Player p, int a, int b) {
        if (Native950ArchaeologyDevices.handlesUse(a, b)) return Native950ArchaeologyDevices.brew(p);
        return Native950ArchaeologyRelicSources.use(p, a, b);
    }
    /** BIG8P2: worn options - master hat teleports, Archaeology cape relic powers at banks, journal teleport. */
    public static boolean handlesWorn(int itemId, String option) { return Native950ArchaeologyWorn.handles(itemId, option); }
    public static boolean worn(Player p, int itemId, String option) { return Native950ArchaeologyWorn.worn(p, itemId, option); }
    public static boolean item(Player p, int slot, int itemId, String option) { return Native950ArchaeologyItems.item(p, slot, itemId, option); }
    /** Monolith and research notes; false for every other Archaeology object (the existing branch handles those). */
    public static boolean object(Player p, WorldObject o, String option, Native950ProductionMenu menu) {
        if (p == null || o == null) return false;
        if (Native950ArchaeologyTutorial.object(p,o,option,menu)) return true;
        if (Native950ArchaeologyRelics.isMonolith(o)) { Native950ArchaeologyRelics.object(p, o, option, menu); return true; }
        if (Native950ArchaeologyResearch.isNotes(o)) { Native950ArchaeologyResearch.object(p, o, menu); return true; }
        if (Native950ArchaeologyTravel.isDigSitesMap(o)) { Native950ArchaeologyTravel.map(p, menu); return true; }
        if (Native950ArchaeologyCart.isCart(o)) { Native950ArchaeologyCart.deposit(p); return true; }
        if (Native950ArchaeologyResearchData.isStudy(o)) return Native950ArchaeologyResearch.study(p, o); // BIG8P2: special research scenery
        if (Native950ArchaeologyMysterySteps.handlesObject(o)) return Native950ArchaeologyMysterySteps.object(p, o); // BIG8P2: puzzle mysteries
        return false;
    }
}
