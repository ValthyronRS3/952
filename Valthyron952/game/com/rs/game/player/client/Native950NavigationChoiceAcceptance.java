package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTasksManager;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Current-cache regression for native Climb choices and the boss-owned chasm crossing. */
public final class Native950NavigationChoiceAcceptance {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            Native950ObjectDestinations.verifyCacheBindings();
            try (Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture()) {
                // These are alternate, cache-proven reachable sides of the real middle stairs.
                // Starting on the canonical landing would hide the old same-tile fallback bug.
                choice(f, 36774, 3204, 3207, 3205, 3209, true, 3206, 3208, 2);
                choice(f, 36774, 3204, 3207, 3205, 3209, false, 3206, 3208, 0);
                choice(f, 36777, 3204, 3229, 3205, 3228, true, 3206, 3229, 2);
                choice(f, 36777, 3204, 3229, 3205, 3228, false, 3206, 3229, 0);
                cancelledChoice(f);
                miningGuildBoost(f);
                chasm(f);
            }
            return null;
        }).get(120, TimeUnit.SECONDS);
        System.out.println("PASS: four real-map Climb dialogue directions use the explicit stair landing; "
                + "cancel remains still; Mining Guild accepts a visible boost; boss-owned chasm rejects boosted entry and returns at level 1 to a free bank.");
    }

    private static void choice(Native950ProductionUiAcceptance.Fixture f, int id, int x, int y,
            int startX, int startY, boolean up, int endX, int endY, int endPlane) {
        WorldObject stairs = Native950ObjectDestinationsAcceptance.object(id, x, y, 1);
        require(stairs != null && "Climb".equals(stairs.getDefinitions().options[0]), "Middle staircase changed: " + id);
        move(f, startX, startY, 1);
        require(Native950Mining.inReach(f.player, stairs), "Alternate approach does not reach staircase " + id);
        f.object(stairs, 1); f.run(3);
        require(f.player.getNative950Dialogues().interfaceId() == 1188, "Climb did not open choices");
        f.response(1188, up ? 8 : 13);
        settle(f);
        require(f.player.matches(new WorldTile(endX, endY, endPlane)),
                "Climb choice bypassed verified landing: " + id + " " + (up ? "up" : "down") + " got " + f.player);
        require(!f.player.getDialogueManager().hasDialogue(), "Climb choice did not close dialogue");
        System.out.println("PASS: " + id + " " + (up ? "up" : "down") + " from alternate side -> " + endX + "," + endY + "," + endPlane);
    }

    private static void cancelledChoice(Native950ProductionUiAcceptance.Fixture f) {
        WorldObject stairs = Native950ObjectDestinationsAcceptance.object(36774, 3204, 3207, 1);
        move(f, 3205, 3209, 1);
        f.object(stairs, 1); f.run(3); f.response(1188, 18); settle(f);
        require(f.player.matches(new WorldTile(3205, 3209, 1)) && f.player.getNextWorldTile() == null,
                "Cancelling Climb moved the player");
    }

    private static void chasm(Native950ProductionUiAcceptance.Fixture f) {
        WorldObject chasm = Native950ObjectDestinationsAcceptance.object(75463, 2872, 5276, 0);
        require(chasm != null && "Cross".equals(chasm.getDefinitions().options[0]), "Chasm cache placement changed");
        require(!World.isFloorFree(0, 2872, 5278, 1), "Old chasm return is no longer blocked");
        require(World.isFloorFree(0, 2872, 5280, 1) && World.isFloorFree(0, 2872, 5272, 1), "Verified chasm banks are blocked");
        f.level(Skills.RANGE, 69);
        f.player.getSkills().setLevelWithoutRefresh(Skills.RANGE, 99);
        move(f, 2872, 5280, 0);
        f.object(chasm, 1); settle(f);
        require(f.player.matches(new WorldTile(2872, 5280, 0)), "Boost bypassed chasm entry requirement");
        f.level(Skills.RANGE, 70);
        move(f, 2872, 5280, 0);
        f.object(chasm, 1); settle(f);
        require(f.player.matches(new WorldTile(2872, 5272, 0)), "Chasm did not enter at base level 70");
        f.level(Skills.RANGE, 1);
        // The fixture advances ticks without wall-clock time; clear the completed climb's timed lock.
        move(f, 2872, 5272, 0);
        f.object(chasm, 1); settle(f);
        require(f.player.matches(new WorldTile(2872, 5280, 0)), "Boss-owned chasm return is still blocked");
    }

    private static void miningGuildBoost(Native950ProductionUiAcceptance.Fixture f) {
        WorldObject ladder = Native950ObjectDestinationsAcceptance.object(2113, 3020, 3339, 0);
        require(ladder != null, "Mining Guild entrance ladder changed");
        f.level(Skills.MINING, 59);
        move(f, 3021, 3339, 0);
        f.object(ladder, 1); settle(f);
        require(f.player.matches(new WorldTile(3021, 3339, 0)), "Mining Guild admitted level 59 without a boost");
        f.player.getSkills().setLevelWithoutRefresh(Skills.MINING, 60);
        move(f, 3021, 3339, 0);
        f.object(ladder, 1); settle(f);
        require(f.player.matches(new WorldTile(3021, 9739, 0)), "Mining Guild rejected the RS3 visible Mining boost");
        require(f.player.getSkills().getLevelForXp(Skills.MINING) == 59, "Fixture changed the base Mining level");
        int boosted = 0;
        for (Native950ObjectDestinations.Row row : Native950ObjectDestinations.table().rows())
            if (row.requirement.toString().startsWith("boostedskill:")) {
                require(row.id == 2113 && "boostedskill:mining:60".equals(row.requirement.toString()),
                        "Unreviewed passage was made boostable");
                boosted++;
            }
        require(boosted == 4, "The four Mining Guild ladders must share the same boostable gate");
        System.out.println("PASS: Mining Guild refuses visible 59, accepts base59/current60; all four ladders retain Mining60 requirement");
    }

    private static void settle(Native950ProductionUiAcceptance.Fixture f) {
        for (int i = 0; i < 4; i++) { WorldTasksManager.processTasks(); f.run(1); }
    }

    private static void move(Native950ProductionUiAcceptance.Fixture f, int x, int y, int plane) {
        WorldTile tile = new WorldTile(x, y, plane);
        World.getRegion(tile.getRegionId(), true);
        require(World.isFloorFree(plane, x, y, 1), "Fixture approach blocked: " + tile);
        f.input.walking(); f.player.resetWalkSteps(); f.player.unlock(); f.player.setNextWorldTile(null);
        f.player.setLocation(tile); World.updateEntityRegion(f.player); f.player.loadMapRegions();
        f.player.setClientHasLoadedMapRegion(); f.player.resetMasks(); f.run(2);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
