package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * Adversarial verifier probe (foundation-v-routing, never merged). Doric (284) is the easy-clue NPC step
 * "Speak to Doric" (Native950Clues.STEPS[1]) and the start NPC of What's Mine is Yours (table row). A module that
 * claims Doric's Talk to (as that quest's module would) is dispatched by processNpcSkillApproach BEFORE
 * Native950Clues; Native950QuestHooks.npcClaim consults only the pre-foundation quest adapters.
 * Run twice in one JVM: without the module (control) and with it.
 */
public final class VerifyDoricClueProbe {
    static final class DoricModule implements Native950QuestModule {
        int talks;
        public int key() { return 29; } // any catalogue key with no landed module
        public int status(Player p) { return 0; }
        public boolean start(Player p) { return false; }
        public int[] npcIds() { return new int[]{284, 15946}; }
        public boolean handlesNpc(Player p, NPC n, int option) { return option == 1 && "Talk to".equals(n.getNative950MenuOption(option)); }
        public void interactNpc(Player p, NPC n, int option) { talks++; p.sendMessage("DORIC MODULE TALK"); }
    }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { trial(false); trial(true); return null; }).get(300, TimeUnit.SECONDS);
        System.exit(0);
    }

    private static void trial(boolean withModule) throws Exception {
        Native950Clues.Step step = Native950Clues.STEPS[1];
        int region = step.tile().getRegionId();
        World.getRegion(region, true);
        Native950Clues.populateRegion(region);
        NPC doric = null;
        for (NPC n : World.getNPCs()) if (n != null && n.getId() == 284 && n.withinDistance(step.tile(), 8)) doric = n;
        DoricModule module = new DoricModule();
        if (withModule) Native950QuestRegistry.registerTestModule(module);
        try (Native950QuestTestFixture f = new Native950QuestTestFixture(withModule ? "vr-doric-b" : "vr-doric-a", new WorldTile(2959, 3437, 0))) {
            Player p = f.player;
            f.give(Native950Clues.SEALED, 1);
            int slot = -1; for (int i = 0; i < 28; i++) if (p.getInventory().getItem(i) != null && p.getInventory().getItem(i).getId() == Native950Clues.SEALED) slot = i;
            boolean started = Native950Clues.start(p, slot, bound -> bound == Native950Clues.STEPS.length ? 1 : 0);
            Native950Clues.State s0 = Native950Clues.read(p);
            f.approachNpc(doric); f.sync();
            f.npcClick(doric, 1); f.run(4);
            Native950Clues.State s1 = Native950Clues.read(p);
            System.out.println("RESULT " + (withModule ? "WITH module claiming Doric" : "CONTROL no module") + ": doric=" + (doric == null ? null : doric.getId())
                    + " clue started=" + started + " step index " + s0.index + " done " + s0.done + " -> done " + s1.done + " phase " + s1.phase
                    + "; module talks " + module.talks + "; clue item 2698 held=" + f.amount(2698) + "; said module line=" + f.said("DORIC MODULE TALK"));
        } finally { if (withModule) Native950QuestRegistry.unregisterTestModule(module); }
    }
}
