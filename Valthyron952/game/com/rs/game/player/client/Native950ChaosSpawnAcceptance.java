package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.npc.NPC;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Deterministic real-cache city-before-boss placement and world-clear regression. */
public final class Native950ChaosSpawnAcceptance {
    private static int checks;

    public static void main(String[] args) throws Exception {
        try {
            if (args.length != 1) throw new IllegalArgumentException("Expected the current flat-cache path");
            System.setProperty(Native950Cities.OVERLAY_PROPERTY, "true");
            // Invoke the real populators explicitly in production order. This removes map-loader
            // notification timing from the regression; no counters or ownership are overridden.
            System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950World world = Native950World.getInstance();
            world.manualTicksForTest(true);
            world.execute(() -> { run(world); return null; }).get(180, TimeUnit.SECONDS);
            System.out.println("PASS Native950ChaosSpawnAcceptance: " + checks
                    + " checks; real city-before-boss population, repeat loads and two world-clear cycles");
            System.exit(0);
        } catch (Throwable failure) {
            System.out.println("FAIL Native950ChaosSpawnAcceptance after " + checks + " checks");
            failure.printStackTrace(System.out);
            System.exit(1);
        }
    }

    private static void run(Native950World world) {
        check(world.nativeNpcs().isEmpty() && World.getNPCs().isEmpty(), "fresh native world");
        Native950BossModule module = Native950BossRegistry.module(Native950BChaosElemental.KEY);
        check(module instanceof Native950BChaosElemental, "production Chaos Elemental module registered");
        module.verifyCacheBindings();
        int region = Native950BChaosElemental.HOME.getRegionId();
        boolean tableRow = false;
        for (Native950Cities.Spawn row : Native950Cities.spawns())
            if (row.npcId == 3200 && row.x == 3261 && row.y == 3927 && row.plane == 0
                    && "world-6-7".equals(row.area)) tableRow = true;
        check(tableRow, "the actual wilderness overlay contains the competing current-HOME row");

        NPC previous = null;
        for (int cycle = 0; cycle < 2; cycle++) {
            int placed = Native950CityPopulations.populateRegion(region);
            check(placed > 0, "cycle " + cycle + ": real wilderness city NPCs are populated first");
            Native950BossHooks.populateRegion(region);
            // Check the real failure path first, so the old implementation fails for its spawn
            // collision rather than merely for a missing declarative standing row.
            check(Native950BossHooks.failures().isEmpty(), "cycle " + cycle
                    + ": no isolated spawn failures: " + Native950BossHooks.failures());
            NPC boss = onlyChaos(world);
            check(boss != previous, "cycle " + cycle + ": a fresh owned boss is placed");
            check(boss.getX() == 3261 && boss.getY() == 3927 && boss.getPlane() == 0,
                    "cycle " + cycle + ": boss is at its current authored HOME");
            check(boss.getMaxHitpoints() == 1725, "cycle " + cycle + ": authored 17,250 LP profile");
            Native950BossBattle battle = Native950BossBattle.of(boss);
            Native950BossFight fight = world.nativeCombat().fight(boss);
            check(battle != null && !battle.closed() && battle.owner() == module
                    && fight != null && fight.encounter() instanceof Native950BChaosElementalEncounter,
                    "cycle " + cycle + ": actual boss battle and Chaos encounter own the NPC");
            for (NPC npc : Native950Cities.placed())
                check(npc.getId() != 3200, "city roster contains no ordinary Chaos Elemental");
            check(Native950BossHooks.suppressesStanding(3200, 3261, 3927, 0)
                    && Native950BossHooks.suppressesStanding(3200, 3274, 3913, 0)
                    && !Native950BossHooks.suppressesStanding(3200, 3262, 3927, 0),
                    "exact current and legacy spawn rows are suppressed, unrelated tiles are unchanged");
            check(Native950CityPopulations.populateRegion(region) == 0,
                    "repeat city population creates no duplicate NPCs");
            check(module.populateRegion(region) == 0 && onlyChaos(world) == boss,
                    "repeat boss population keeps the same owned encounter");
            check(Native950CityPopulations.refusals().isEmpty(),
                    "no duplicate-table claims were refused: " + Native950CityPopulations.refusals());
            previous = boss;
            world.clearNativeNpcs();
            check(battle.closed() && Native950BossBattle.of(boss) == null
                    && world.nativeNpcs().isEmpty() && World.getNPCs().isEmpty(),
                    "normal world teardown closes the battle and removes every native NPC");
        }
        check(Native950BossHooks.failures().isEmpty(), "both complete lifecycles have no boss failures");
    }

    private static NPC onlyChaos(Native950World world) {
        NPC result = null;
        int count = 0;
        for (NPC npc : world.nativeNpcs()) if (npc.getId() == 3200) { result = npc; count++; }
        check(count == 1, "exactly one Chaos Elemental is present, count=" + count);
        return result;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
        System.out.println("ok " + checks + " " + message);
    }
}
