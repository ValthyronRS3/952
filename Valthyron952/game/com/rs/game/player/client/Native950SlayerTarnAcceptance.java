package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTasksManager;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Paired-cache terror-dog population, encrypted ring/passage clicks, and real beginTick drain. */
public final class Native950SlayerTarnAcceptance {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(() -> {
            Native950SlayerTarn.verifyCacheBindings();
            Native950SlayerSpawns.verifyCacheBindings();
            try (Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture()) {
                check(f);
            } finally { Native950SlayerRequirements.questSource = null; }
            return null;
        }).get(120, TimeUnit.SECONDS);
        System.out.println("PASS: nine pinned terror dogs with combat profiles; encrypted ring Rub/fourth choice and two passages; quest and charge guards; beginTick Prayer drain, zero floor, exit reset.");
    }
    private static void check(Native950ProductionUiAcceptance.Fixture f) {
        f.level(Skills.PRAYER, 99);
        f.give(13281, 1);
        Native950SlayerHelmetFusing.store(f.player, 2, 0);
        Native950SlayerRequirements.questSource = name -> false;
        require(!Native950SlayerTeleports.ringTeleport(f.player, 3), "Incomplete Haunted Mine admitted ring teleport");
        require(f.amount(13281) == 1, "Refused ring teleport consumed charge");
        require(!Native950SlayerHelmetFusing.teleport(f.player, true, 3), "Fused ring bypassed quest requirement");
        require(Native950SlayerHelmetFusing.charges(f.player)[0] == 2, "Refused fused ring consumed charge");
        Native950SlayerRequirements.questSource = name -> true;
        // CS6468 swaps cache options 1/2: operation2 is Kills-left, not Rub.
        f.button(13281, 2); f.response(1188, 23);
        require(f.amount(13281) == 1 && f.player.getNextWorldTile() == null, "Unsupported ring option invoked teleport");
        int rub = -1;
        String[] options = ItemDefinitions.getItemDefinitions(13281).inventoryOptions;
        for (int i = 0; i < options.length; i++) if ("Rub".equals(options[i])) rub = i + 1;
        require(rub > 0, "Cache no longer offers ring Rub");
        f.button(13281, rub); f.response(Native950OptionSelector.FACE, Native950OptionSelector.BUTTONS[3]); f.run(2); // DIALOGUE-UI: Rub is the 720 window; row 4 Tarn's Lair
        require(f.player.matches(Native950SlayerTarn.RING), "Encrypted ring choice did not reach exact Wiki arrival");
        require(f.amount(13282) == 1 && f.amount(13281) == 0, "Ring did not consume exactly one charge");
        f.player.getPrayer().setPrayerpoints(100); f.run(6);
        require(f.player.getPrayer().getPrayerpoints() == 100, "Ring arrival room drained Prayer");
        WorldObject enter = Native950ObjectDestinationsAcceptance.object(20871, 3185, 4602, 0);
        WorldObject exit = Native950ObjectDestinationsAcceptance.object(20466, 3149, 4643, 0);
        require(enter != null && exit != null, "Pinned Tarn passages absent from map");
        require(!Native950SlayerTarn.accepts(new WorldObject(20871, 10, 3, 3186, 4602, 0), 1), "Unverified passage placement accepted");
        require(!Native950SlayerTarn.accepts(enter, 2), "Wrong passage option accepted");
        Native950SlayerRequirements.questSource = name -> !"Lair of Tarn Razorlor".equals(name);
        move(f, Native950SlayerTarn.OUTSIDE); f.object(enter, 1); travel(f);
        require(f.player.matches(Native950SlayerTarn.OUTSIDE), "Incomplete miniquest admitted terror dog chamber");
        Native950SlayerRequirements.questSource = name -> true;
        move(f, Native950SlayerTarn.RING); f.object(enter, 1); travel(f);
        require(f.player.matches(Native950SlayerTarn.INSIDE), "Ordinary ring room passage click did not enter chamber");
        Native950SlayerRequirements.questSource = name -> false;
        // useStairs uses a wall-clock lock; the fixture's ten accelerated ticks take less than its 600 ms.
        f.player.unlock();
        f.object(exit, 1); travel(f);
        require(f.player.matches(Native950SlayerTarn.OUTSIDE), "Chamber exit trapped player when quest predicate changed");
        Native950SlayerRequirements.questSource = name -> true;
        // Drive the production Interactions.beginTick hook, with no prayers selected.
        f.player.getPrayer().closeAllPrayers(); f.player.getPrayer().setPrayerpoints(100);
        move(f, Native950SlayerTarn.INSIDE);
        f.run(1); require(f.player.getPrayer().getPrayerpoints() == 100, "Tarn drained before two ticks");
        f.run(1); require(f.player.getPrayer().getPrayerpoints() == 90, "Tarn did not drain ten points at tick two");
        f.run(2); require(f.player.getPrayer().getPrayerpoints() == 80, "Tarn drain did not repeat every two ticks");
        f.player.getPrayer().setPrayerpoints(5); f.run(4);
        require(f.player.getPrayer().getPrayerpoints() == 0, "Tarn drain went below zero");
        f.player.getPrayer().setPrayerpoints(100); f.run(1);
        move(f, Native950SlayerTarn.OUTSIDE); f.run(1);
        require(f.player.getPrayer().getPrayerpoints() == 100, "Tarn continued drain outside chamber");
        move(f, Native950SlayerTarn.INSIDE); f.run(1);
        require(f.player.getPrayer().getPrayerpoints() == 100, "Leaving chamber failed to reset drain cadence");
        f.run(1); require(f.player.getPrayer().getPrayerpoints() == 90, "Reentered chamber never resumed drain");
        move(f, Native950SlayerTarn.RING); f.run(2);
        f.give(30641, 1);
        // CS6468 swaps the helm's raw Teleport options(1) and Wear(2): real teleport is operation2.
        Native950SlayerRequirements.questSource = name -> false;
        f.button(30641, 2); f.response(Native950OptionSelector.FACE, Native950OptionSelector.BUTTONS[3]);
        require(Native950SlayerHelmetFusing.charges(f.player)[0] == 2, "Encrypted fused ring bypassed quest charge guard");
        f.run(1); // Clear inventory-change marks from the first menu's observation of the newly given helm.
        Native950SlayerRequirements.questSource = name -> true;
        f.button(30641, 2); f.response(Native950OptionSelector.FACE, Native950OptionSelector.BUTTONS[3]); f.run(2);
        require(f.player.matches(Native950SlayerTarn.RING), "Encrypted fused ring Tarn destination refused");
        require(Native950SlayerHelmetFusing.charges(f.player)[0] == 1, "Fused ring did not consume exactly one charge");
        int count = 0;
        for (Native950SlayerSpawns.Spawn row : Native950SlayerSpawns.spawns()) if (row.npcId == 5417 || row.npcId == 5418) {
            World.getRegion(row.regionId(), true);
            require(World.isFloorFree(row.plane, row.x, row.y, NPCDefinitions.getNPCDefinitions(row.npcId).size), "Terror dog footprint blocked");
            require(Native950PlacedCreatureIndex.resolution(row.npcId).profile != null, "Terror dog lacks supported combat");
            count++;
        }
        require(count == 9, "Expected nine exact Wiki terror-dog pins");
        require(Native950SlayerSpawns.populateRegion(Native950SlayerTarn.INSIDE.getRegionId()) == 9, "Terror dogs failed actual authored spawning");
        require(Native950SlayerSpawns.populateRegion(Native950SlayerTarn.INSIDE.getRegionId()) == 0, "Region reload duplicated terror dogs");
        count = 0;
        for (NPC npc : Native950SlayerSpawns.placed()) if (npc.getId() == 5417 || npc.getId() == 5418) {
            require(Native950World.getInstance().nativeCombat().supports(npc), "Placed terror dog not admitted by native combat"); count++;
        }
        require(count == 9, "Authored terror-dog roster incomplete");
    }
    private static void travel(Native950ProductionUiAcceptance.Fixture f) {
        for (int i = 0; i < 10; i++) { WorldTasksManager.processTasks(); f.run(1); }
    }
    private static void move(Native950ProductionUiAcceptance.Fixture f, WorldTile tile) {
        f.input.walking(); f.player.resetWalkSteps(); f.player.unlock(); f.player.setNextWorldTile(null);
        f.player.setLocation(tile); World.updateEntityRegion(f.player); f.player.loadMapRegions();
        f.player.setClientHasLoadedMapRegion(); f.player.resetMasks();
    }
    private static void require(boolean ok, String message) { if (!ok) throw new IllegalStateException(message); }
}
