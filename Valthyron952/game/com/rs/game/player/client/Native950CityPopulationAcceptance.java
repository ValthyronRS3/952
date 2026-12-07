package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

/**
 * Real-cache acceptance for the wiki NPC overlay population (r2/npcworld).
 *
 * <p>Proves, from <b>decoded NPC_INFO frames</b> on an embedded channel with a temporary player
 * and the real world thread, that:
 *
 * <ol>
 * <li>entering a Lumbridge region and a Varrock region publishes the wiki NPCs at their table
 *     tiles - the rows that were loaded into the build and never reached the world at
 *     {@code bf168e8}, where {@code Native950Lumbridge.populateRegion} had no caller;</li>
 * <li>a legacy {@code spawns.json} row in a region an overlay owns is suppressed, and the one
 *     documented exemption (the Cook, needed by Cook's Assistant) survives;</li>
 * <li>re-entering a region places nothing a second time, and leaving and returning republishes
 *     the same NPCs without changing the world roster;</li>
 * <li>a scripted tour of every region any table covers stays under
 *     {@code Native950World.MAX_AUTHORED_NPCS}, never throws, and reports its measured cost.</li>
 * </ol>
 *
 * <p>No listener, no authentication, no account file. Run with
 * {@code -Dvalthyron.native.verifyCache=true} and the flat 950 cache directory as the only
 * argument.
 */
public final class Native950CityPopulationAcceptance {

    private static int checks;
    private static void require(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    /** The scene's offset width, the same one every other native acceptance drives. */
    private static final int NPC_BITS = 7;

    public static void main(String[] args) throws Exception {
        require(args.length >= 1, "Usage: Native950CityPopulationAcceptance <950-flat-cache-directory>");
        require(NativeCacheVerification.isEnforced(), "Cache pin enforcement must be ON");
        for (String property : new String[] {
                Native950Cities.OVERLAY_PROPERTY, Native950Lumbridge.OVERLAY_PROPERTY,
                Native950Ardougne.OVERLAY_PROPERTY, Native950Falador.OVERLAY_PROPERTY,
                Native950Varrock.OVERLAY_PROPERTY, Native950Havenhythe.OVERLAY_PROPERTY,
                Native950Rellekka.OVERLAY_PROPERTY, Native950Yanille.OVERLAY_PROPERTY,
                Native950Taverley.OVERLAY_PROPERTY, Native950AlKharid.OVERLAY_PROPERTY,
                Native950Edgeville.OVERLAY_PROPERTY })
            System.setProperty(property, "true");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
        System.clearProperty(Native950SpawnScope.PROPERTY); // the live server's "all regions" scope

        Cache.initFlatReadOnly(Paths.get(args[0]));
        final Native950World world = Native950World.getInstance();
        // The cold table load, timed on the world thread, because that is where the live server
        // pays it: the first covered region to finish loading reaches the tables from inside one
        // drainSpawnRegions call. At bf168e8 Native950Cities.npc() re-read all 34 area pin files
        // and cleared its own digest cache once per row, so this took 32.7 s - a one-off stall of
        // 54 ticks. It is now the 0.45 s that fits inside a single 600 ms tick.
        long warmMillis = world.execute(() -> {
            long start = System.nanoTime();
            int rows = Native950CityPopulations.warmTables();
            long millis = (System.nanoTime() - start) / 1000000L;
            require(rows >= 4500, "The eleven tables must carry the whole corpus, not " + rows + " rows");
            return Long.valueOf(millis);
        }).get(600, TimeUnit.SECONDS).longValue();
        require(warmMillis <= 5000, "The eleven overlay tables took " + warmMillis
                + " ms to load on the world thread; a region-load drain cannot carry that");
        System.out.println("PASS: the eleven tables load cold on the world thread in " + warmMillis
                + " ms (32,716 ms at bf168e8, where the bulk loader re-read its pins once per row)");
        world.execute(() -> {
            require(World.getNPCs().isEmpty() && World.getPlayers().isEmpty(),
                    "This acceptance needs a fresh isolated JVM");
            com.rs.utils.data.parsers.npcs.NPCWeaknessesDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            NPCSpawnsDataParser.init();
            require(NPCSpawnsDataParser.native947SpawnRegions() > 0, "Staged 910 spawn data is required");
            Native950CityPopulations.verifyCacheBindings();
            return null;
        }).get(600, TimeUnit.SECONDS);
        System.out.println("PASS: all eleven wiki overlay tables verify their pins against the installed 950 cache");

        int lumbridge = busiest(Native950Lumbridge.regions(), Native950CityPopulationAcceptance::lumbridgeRows);
        int varrock = busiest(Native950Varrock.regions(), Native950CityPopulationAcceptance::varrockRows);
        publication(world, "Lumbridge", lumbridge, lumbridgeRows(lumbridge));
        publication(world, "Varrock", varrock, varrockRows(varrock));
        takeover(world, lumbridge);
        trade();
        stability(world, lumbridge, lumbridgeRows(lumbridge));
        tour(world);

        System.out.println("PASS Native950CityPopulationAcceptance: " + checks
                + " checks. The eleven wiki overlays reach the world through the real region-load"
                + " hook, publish through decoded NPC_INFO at their table tiles, take over the legacy"
                + " rows in the regions they own, survive re-entry and a leave/return, and a"
                + " full-corpus tour stays inside the authored ceiling.");
    }

    // ------------------------------------------------------------------ table access

    /** One overlay row flattened to the four numbers this program needs. */
    private static final class Row {
        final int npcId, x, y, plane;
        final String name;
        Row(int npcId, int x, int y, int plane, String name) {
            this.npcId = npcId; this.x = x; this.y = y; this.plane = plane; this.name = name;
        }
    }

    private static List<Row> lumbridgeRows(int regionId) {
        List<Row> rows = new ArrayList<Row>();
        for (Native950Lumbridge.Spawn row : Native950Lumbridge.rows(regionId))
            rows.add(new Row(row.npcId, row.x, row.y, row.plane, row.name));
        return rows;
    }

    private static List<Row> varrockRows(int regionId) {
        List<Row> rows = new ArrayList<Row>();
        for (Native950Varrock.Spawn row : Native950Varrock.rows(regionId))
            rows.add(new Row(row.npcId, row.x, row.y, row.plane, row.name));
        return rows;
    }

    private static int busiest(Set<Integer> regions, java.util.function.IntFunction<List<Row>> rows) {
        int best = -1, bestCount = -1;
        for (Integer region : regions) {
            int count = rows.apply(region.intValue()).size();
            if (count > bestCount) { bestCount = count; best = region.intValue(); }
        }
        require(best >= 0 && bestCount > 0, "The overlay covers no region with rows");
        return best;
    }

    // ------------------------------------------------------------------ phase 1/2: publication

    /**
     * Announces one real region, lets the real world thread drain it, and asserts from the decoded
     * NPC_INFO frame that the table's rows are published to a viewer standing among them.
     *
     * <p>This is the regression. At {@code bf168e8} the eleven overlays had no production caller,
     * so this same announcement placed nothing and the frame carried zero of these NPCs; measured
     * on the baseline build by {@code tools/npcplace/BaselineCityProbe.java}.
     */
    private static void publication(Native950World world, String label, int regionId, List<Row> rows)
            throws Exception {
        require(!rows.isEmpty(), label + " must have rows to publish");
        long before = tickNow();
        world.execute(() -> { World.getRegion(regionId, true); return null; }).get(300, TimeUnit.SECONDS);
        waitTicks(before + 3, 120, label + " region never drained");

        final WorldTile anchor = densestTile(rows);
        // The snapshot and the frame are taken inside ONE world command, so no tick can move a
        // wandering NPC between "where the world says it is" and "where the frame published it".
        Object[] taken = world.execute(() -> {
            List<int[]> live = new ArrayList<int[]>();
            for (NPC npc : World.getNPCs()) {
                if (npc == null || npc.hasFinished() || !Native950World.getInstance().isAuthoredNpc(npc)) continue;
                WorldTile home = npc.getRespawnTile();
                if (home == null || (((home.getX() >> 6) << 8) + (home.getY() >> 6)) != regionId) continue;
                live.add(new int[] { npc.getId(), home.getX(), home.getY(), home.getPlane(),
                        npc.getX(), npc.getY(), npc.getPlane() });
            }
            Fixture fixture = new Fixture(anchor);
            try { return new Object[] { live, fixture.publish() }; } finally { fixture.close(); }
        }).get(300, TimeUnit.SECONDS);
        @SuppressWarnings("unchecked") List<int[]> live = (List<int[]>) taken[0];
        Published published = (Published) taken[1];

        // (a) Every table row became an authored NPC standing on the tile its row names.
        List<String> unplaced = new ArrayList<String>();
        for (Row row : rows) {
            boolean found = false;
            for (int[] npc : live)
                if (npc[0] == row.npcId && npc[1] == row.x && npc[2] == row.y && npc[3] == row.plane) { found = true; break; }
            if (!found && unplaced.size() < 10)
                unplaced.add(row.name + " (" + row.npcId + ") at " + row.x + "," + row.y + "," + row.plane);
        }
        require(unplaced.isEmpty(), label + ": " + unplaced.size() + "+ table rows never became an NPC at their"
                + " own tile: " + unplaced);
        require(live.size() >= rows.size(), label + ": the region holds " + live.size()
                + " authored NPCs for " + rows.size() + " table rows");

        // (b) Every one of them inside the viewer's box was published by NPC_INFO at its live tile.
        int expected = 0, matched = 0;
        List<String> missing = new ArrayList<String>();
        for (int[] npc : live) {
            if (npc[6] != anchor.getPlane()) continue;
            int dx = npc[4] - anchor.getX(), dy = npc[5] - anchor.getY();
            if (Math.abs(dx) > 15 || Math.abs(dy) > 15) continue;
            expected++;
            if (published.contains(npc[0], dx, dy, npc[6])) matched++;
            else if (missing.size() < 10) missing.add(npc[0] + " at " + npc[4] + "," + npc[5]
                    + " (table tile " + npc[1] + "," + npc[2] + ")");
        }
        require(expected >= 10, label + " anchor must sit among at least ten authored NPCs, not " + expected);
        require(matched == expected,
                label + ": only " + matched + " of " + expected + " reached NPC_INFO; missing " + missing);
        require(published.additions >= matched, label + ": decoded fewer additions than matches");
        System.out.println("PASS: " + label + " region " + regionId + " - all " + rows.size()
                + " table rows placed at their own tiles through the real region-load hook; all " + matched
                + " authored NPCs inside the viewer's 15-tile box decoded out of the encrypted NPC_INFO frame"
                + " at their exact live offsets (" + published.additions + " additions in the frame)");
    }

    /** The tile inside the region with the most rows within a 15-tile box, preferring plane 0. */
    private static WorldTile densestTile(List<Row> rows) {
        int bestCount = -1;
        Row best = null;
        for (Row centre : rows) {
            int count = 0;
            for (Row row : rows)
                if (row.plane == centre.plane && Math.abs(row.x - centre.x) <= 15 && Math.abs(row.y - centre.y) <= 15)
                    count++;
            if (centre.plane == 0) count += 1000; // plane 0 wins any tie; the ground floor is the real case
            if (count > bestCount) { bestCount = count; best = centre; }
        }
        require(best != null, "No anchor row");
        return new WorldTile(best.x, best.y, best.plane);
    }

    // ------------------------------------------------------------------ phase 3: takeover

    /**
     * The hybrid takeover, both halves of it.
     *
     * <p>A legacy {@code spawns.json} row whose identity a wiki table re-places in this region is
     * the duplicate the takeover exists to remove and must be gone. A legacy row whose identity no
     * table names here - the monsters, fishing spots, wisps and Hunter creatures the wiki's
     * <em>named-NPC</em> maps never carry - must still be standing, because deleting it is exactly
     * the regression this stream was opened for. The one documented exemption (the Cook) survives
     * either way.
     */
    private static void takeover(Native950World world, int regionId) throws Exception {
        Native950World.SpawnCounters counters = world.execute(() -> Native950World.getInstance().spawnCounters())
                .get(60, TimeUnit.SECONDS);
        int suppressed = counters.refusedByVerdict.containsKey("wikiOverlay")
                ? counters.refusedByVerdict.get("wikiOverlay").intValue() : 0;
        require(suppressed > 0, "The legacy channel never stood down for a wiki overlay region");

        List<NPCSpawnsDataParser.Native950Spawn> legacy = NPCSpawnsDataParser.native947Spawns(regionId);
        require(!legacy.isEmpty(), "Region " + regionId + " must carry legacy rows for the takeover to mean anything");
        Native950IdValidity validity = Native950IdValidity.get();
        int replaced = 0, replacedGone = 0, kept = 0, keptStanding = 0, devRows = 0;
        List<String> duplicates = new ArrayList<String>(), deleted = new ArrayList<String>();
        for (NPCSpawnsDataParser.Native950Spawn row : legacy) {
            if (row.npcId == 278) continue; // the documented Cook exemption, checked below
            if (!wouldHaveSpawned(validity, row.npcId)) continue;
            final NPCSpawnsDataParser.Native950Spawn target = row;
            boolean present = world.execute(() -> {
                for (NPC npc : World.getNPCs())
                    if (npc != null && !npc.hasFinished() && npc.getId() == target.npcId
                            && !Native950World.getInstance().isAuthoredNpc(npc)
                            && npc.getRespawnTile() != null && npc.getRespawnTile().getX() == target.x
                            && npc.getRespawnTile().getY() == target.y
                            && npc.getRespawnTile().getPlane() == target.plane) return Boolean.TRUE;
                return Boolean.FALSE;
            }).get(60, TimeUnit.SECONDS).booleanValue();
            // npccombat (round 6): a row Native950SpawnSuppressions names (the development Turael at
            // 3219,3258) stands down for its stated reason and must be ABSENT, not "kept".
            if (Native950SpawnSuppressions.suppresses(regionId, row.npcId)) {
                devRows++;
                require(!present, "Suppressed development row " + row.npcId + " at " + row.x + "," + row.y + " is still standing");
                continue;
            }
            if (Native950CityPopulations.replaces(regionId, row.npcId)) {
                replaced++;
                if (present) { if (duplicates.size() < 10) duplicates.add(row.npcId + " at " + row.x + "," + row.y); }
                else replacedGone++;
            } else {
                kept++;
                if (present) keptStanding++;
                else if (deleted.size() < 10) deleted.add(row.npcId + " at " + row.x + "," + row.y);
            }
        }
        require(replaced > 0, "Region " + regionId
                + " must hold at least one legacy row whose identity a wiki table re-places");
        require(replacedGone == replaced, "The takeover left " + (replaced - replacedGone) + " of " + replaced
                + " duplicated legacy rows standing in region " + regionId + ": " + duplicates);
        require(kept > 0, "Region " + regionId + " must hold at least one creature no wiki table re-places,"
                + " or the hybrid rule proves nothing here");
        require(keptStanding == kept, "The takeover DELETED " + (kept - keptStanding) + " of " + kept
                + " creatures no wiki table re-places in region " + regionId + ": " + deleted);

        require(!Native950CityPopulations.suppresses(regionId, 278),
                "The Cook (278) exemption Cook's Assistant depends on must survive the Lumbridge takeover");
        require(Native950CityPopulations.covered(regionId), "Region " + regionId + " must be an owned region");
        require(!Native950CityPopulations.strictTakeover(), "This program proves the shipped hybrid rule");
        System.out.println("PASS: hybrid wiki takeover - " + suppressed + " duplicated legacy rows refused as"
                + " wikiOverlay world-wide; in region " + regionId + " all " + replaced + " legacy rows whose"
                + " identity a table re-places are gone, all " + kept + " creatures no table re-places are still"
                + " standing, " + devRows + " suppressed development row(s) are gone, and the documented Cook exemption is preserved");
    }

    /**
     * The whole-corpus arithmetic of the two rules, measured from the checked-in tables and the
     * checked-in {@code spawns.json} rather than extrapolated: how many legacy NPCs each rule
     * removes from the 197 covered regions, and what the hybrid rule therefore puts back.
     *
     * <p>The five totals are pinned. They are a property of three checked-in inputs - the 44 TSVs,
     * {@code npcs/spawns.json} and {@code Native950IdValidity} - so a table regenerated or a
     * validity verdict changed must move them, and that is a number a human should look at rather
     * than a drift to absorb.
     */
    private static void trade() {
        Native950IdValidity validity = Native950IdValidity.get();
        int legacyReal = 0, strictDeleted = 0, hybridDeleted = 0, restored = 0;
        Set<Integer> restoredIds = new TreeSet<Integer>(), restoredRegions = new TreeSet<Integer>();
        for (Integer region : coveredRegions()) {
            int regionId = region.intValue();
            for (NPCSpawnsDataParser.Native950Spawn row : NPCSpawnsDataParser.native947Spawns(regionId)) {
                if (!wouldHaveSpawned(validity, row.npcId)) continue;
                legacyReal++;
                boolean exempt = row.npcId == 278;
                boolean strict = !exempt;
                boolean hybrid = !exempt && Native950CityPopulations.replaces(regionId, row.npcId);
                if (strict) strictDeleted++;
                if (hybrid) hybridDeleted++;
                else if (strict) {
                    restored++;
                    restoredIds.add(Integer.valueOf(row.npcId));
                    restoredRegions.add(region);
                }
            }
        }
        require(legacyReal == 2507, "The legacy rows that really spawn in covered regions changed: " + legacyReal);
        require(strictDeleted == 2506, "The whole-region rule's deletion count changed: " + strictDeleted);
        // Merge round 2: these three counts are corpus-dependent and were re-measured after
        // r2/npcwiki merged its 8,373 countryside rows into Native950Cities. More identities are
        // now re-placed by a wiki table of their own, so the hybrid rule suppresses more legacy
        // rows (1,521 -> 1,911) and needs to rescue fewer (985 -> 595): the 390 that moved are
        // not lost, they come back as wiki rows instead. The invariant below is what actually
        // matters and is unchanged: strictDeleted == hybridDeleted + restored.
        require(hybridDeleted == 1911, "The hybrid rule's deletion count changed: " + hybridDeleted);
        require(restored == 595, "The placements the hybrid rule restores changed: " + restored);
        require(restoredIds.size() == 290 && restoredRegions.size() == 89,
                "The restored identity/region spread changed: " + restoredIds.size() + " ids across "
                        + restoredRegions.size() + " regions");
        require(strictDeleted == hybridDeleted + restored, "The two rules' arithmetic does not close");
        System.out.println("PASS: the hybrid rule restores " + restored + " creature placements the whole-region"
                + " rule deleted (" + restoredIds.size() + " identities across " + restoredRegions.size()
                + " of the 197 covered regions); it still removes the " + hybridDeleted
                + " legacy rows a table re-places, so the covered regions go from " + legacyReal
                + " legacy NPCs to " + (legacyReal - hybridDeleted) + " legacy + "
                + Native950CityPopulations.overlayRowCount() + " wiki rows, a net +"
                + (Native950CityPopulations.overlayRowCount() - hybridDeleted));
    }

    /** Every region any of the eleven enabled overlays covers. */
    private static Set<Integer> coveredRegions() {
        Set<Integer> regions = new TreeSet<Integer>();
        regions.addAll(Native950Lumbridge.regions());
        regions.addAll(Native950Varrock.regions());
        regions.addAll(Native950Falador.regions());
        regions.addAll(Native950Ardougne.regions());
        regions.addAll(Native950AlKharid.regions());
        regions.addAll(Native950Edgeville.regions());
        regions.addAll(Native950Taverley.regions());
        regions.addAll(Native950Yanille.regions());
        regions.addAll(Native950Rellekka.regions());
        regions.addAll(Native950Havenhythe.regions());
        regions.addAll(Native950Cities.regions());
        require(regions.size() == 197, "The eleven overlays cover 197 regions, not " + regions.size());
        return regions;
    }

    /** The same gate {@code Native950World.spawnRegion} applies before a legacy row becomes an NPC. */
    private static boolean wouldHaveSpawned(Native950IdValidity validity, int npcId) {
        if (!validity.verdict(Native950IdValidity.Kind.NPC, npcId).isSafe()
                && !Native950FishingTables.pinnedSpot(npcId)) return false;
        com.rs.cache.loaders.NPCDefinitions definition =
                com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(npcId);
        return definition != null && definition.decodeFailure == null
                && definition.size >= 1 && definition.size <= 255;
    }

    // ------------------------------------------------------------------ phase 4: stability

    /** Re-entry must place nothing twice, and a leave/return must republish the same NPCs. */
    private static void stability(Native950World world, int regionId, List<Row> rows) throws Exception {
        int before = settle(world);
        int replaced = world.execute(() -> Integer.valueOf(Native950CityPopulations.populateRegion(regionId)))
                .get(300, TimeUnit.SECONDS).intValue();
        int after = world.execute(() -> Integer.valueOf(Native950World.getInstance().authoredNpcCount()))
                .get(60, TimeUnit.SECONDS).intValue();
        require(replaced == 0, "A second populateRegion placed " + replaced + " duplicate NPCs");
        require(after == before, "A second populateRegion changed the authored roster " + before + " -> " + after);

        // A real re-announcement of exactly this region: the same listener call Region makes when
        // a map finishes loading, drained by the real drainSpawnRegions on the next tick. (A
        // global Region.rearmNative950Spawns would re-announce every region in the world and
        // measure something else entirely.)
        long tick = tickNow();
        world.execute(() -> {
            Region.Native950SpawnListener listener = Region.getNative950SpawnListener();
            require(listener != null, "The data-spawn listener must be installed");
            listener.regionLoaded(regionId);
            return null;
        }).get(60, TimeUnit.SECONDS);
        waitTicks(tick + 3, 120, "The re-announced region never drained");
        int reannounced = settle(world);
        require(reannounced == before,
                "Re-announcing the region changed the authored roster " + before + " -> " + reannounced);

        final WorldTile anchor = densestTile(rows);
        final WorldTile away = new WorldTile(anchor.getX(), anchor.getY() + 200, anchor.getPlane());
        int[] result = world.execute(() -> {
            Fixture fixture = new Fixture(anchor);
            try {
                Published home = fixture.publish();
                fixture.moveTo(away);
                Published gone = fixture.publish();
                fixture.moveTo(anchor);
                Published back = fixture.publish();
                return new int[] { home.retained, home.additions, gone.retained, gone.removals,
                        gone.additions, back.retained, back.additions };
            } finally { fixture.close(); }
        }).get(300, TimeUnit.SECONDS);
        require(result[0] == 0 && result[1] > 0, "The first frame must add the viewer's NPCs, not retain them");
        require(result[2] == result[1], "The away frame must retain the " + result[1]
                + " NPCs the client held, not " + result[2]);
        require(result[3] == result[1], "Walking 200 tiles away must remove all " + result[1]
                + " NPCs, not " + result[3]);
        require(result[5] == result[4], "Returning must retain exactly what the away frame added");
        require(result[6] == result[1], "Returning must re-add exactly the same " + result[1]
                + " NPCs, not " + result[6]);
        int homeAfter = world.execute(() -> Integer.valueOf(authoredIn(regionId))).get(60, TimeUnit.SECONDS).intValue();
        int homeBefore = rows.size();
        require(homeAfter >= homeBefore, "A leave/return lost authored NPCs in region " + regionId
                + ": " + homeAfter + " < " + homeBefore);
        System.out.println("PASS: re-entry places nothing twice (" + before + " authored NPCs before and after a"
                + " second populateRegion and a real re-announcement), and a 200-tile leave/return republishes"
                + " exactly " + result[1] + " NPCs with the world roster unchanged");
    }

    // ------------------------------------------------------------------ phase 5: the cap

    /** Every region any table covers, entered for real, with the ceiling and the cost measured. */
    private static void tour(Native950World world) throws Exception {
        Set<Integer> regions = new LinkedHashSet<Integer>();
        regions.addAll(Native950Lumbridge.regions());
        regions.addAll(Native950Varrock.regions());
        regions.addAll(Native950Falador.regions());
        regions.addAll(Native950Ardougne.regions());
        regions.addAll(Native950AlKharid.regions());
        regions.addAll(Native950Edgeville.regions());
        regions.addAll(Native950Taverley.regions());
        regions.addAll(Native950Yanille.regions());
        regions.addAll(Native950Rellekka.regions());
        regions.addAll(Native950Havenhythe.regions());
        regions.addAll(Native950Cities.regions());
        regions.addAll(Native950ModernAreas.regions());
        require(regions.size() > 250, "The tour must cover the whole authored corpus, not " + regions.size());

        long heapBefore = usedHeap();
        final List<Integer> batch = new ArrayList<Integer>(regions);
        int step = 16;
        for (int index = 0; index < batch.size(); index += step) {
            final List<Integer> slice = batch.subList(index, Math.min(batch.size(), index + step));
            long tick = tickNow();
            world.execute(() -> {
                for (Integer region : slice) World.getRegion(region.intValue(), true);
                return null;
            }).get(600, TimeUnit.SECONDS);
            waitTicks(tick + 3, 300, "A tour batch never drained");
        }
        // The tick budget with the whole corpus standing in the world. worldTick copies the roster
        // and runs processNative950Movement over every NPC every tick, so a corpus this size has
        // to be shown to fit inside the 600 ms tick rather than assumed to.
        long tickStart = tickNow(), nanos = System.nanoTime();
        waitTicks(tickStart + 30, 180, "The world stopped ticking under the full corpus");
        long elapsed = (System.nanoTime() - nanos) / 1000000L;
        long ticks = World.currentTime - tickStart;
        long perTick = elapsed / Math.max(1L, ticks);
        long heapAfter = usedHeap();

        int authored = world.execute(() -> Integer.valueOf(Native950World.getInstance().authoredNpcCount()))
                .get(60, TimeUnit.SECONDS).intValue();
        require(perTick <= 750, "The world fell behind its 600 ms tick with the full authored corpus: "
                + perTick + " ms/tick over " + ticks + " ticks");
        Map<String, Integer> placed = Native950CityPopulations.placedByArea();
        Map<String, Integer> refused = Native950CityPopulations.refusals();
        int failures = 0;
        for (Map.Entry<String, Integer> entry : refused.entrySet())
            if (entry.getKey().startsWith("populatorFailure:")) failures += entry.getValue().intValue();

        require(authored <= Native950World.MAX_AUTHORED_NPCS,
                "The tour exceeded the authored ceiling: " + authored + " > " + Native950World.MAX_AUTHORED_NPCS);
        require(authored >= 5000, "The tour must actually populate the world, not " + authored + " NPCs");
        require(failures == 0, "A populator threw during the tour: " + refused);
        require(Native950CityPopulations.placedCount() >= 4000,
                "The overlays placed only " + Native950CityPopulations.placedCount() + " NPCs on the tour");
        int duplicates = refused.containsKey("duplicateTableRow")
                ? refused.get("duplicateTableRow").intValue() : 0;
        require(duplicates <= 15, "More cross-table duplicates than the corpus holds: " + duplicates);
        System.out.println("PASS: scripted tour of " + regions.size() + " regions -> " + authored
                + " authored NPCs (ceiling " + Native950World.MAX_AUTHORED_NPCS + ", headroom "
                + (Native950World.MAX_AUTHORED_NPCS - authored) + "), " + Native950CityPopulations.placedCount()
                + " of them placed by the eleven overlays, " + duplicates
                + " cross-table duplicate tiles refused, 0 populator failures.");
        Native950World.SpawnCounters legacy = world.execute(
                () -> Native950World.getInstance().spawnCounters().copy()).get(60, TimeUnit.SECONDS);
        System.out.println("      per area: " + placed);
        System.out.println("      refusals: " + refused);
        System.out.println("      legacy spawns.json channel over the same tour: regions=" + legacy.regions
                + " rows=" + legacy.rows + " spawned=" + legacy.spawned + " undecodable=" + legacy.undecodable
                + " refused=" + legacy.refused() + " byVerdict=" + legacy.refusedByVerdict);
        System.out.println("      tick budget with the whole corpus in the world: " + ticks
                + " ticks in " + elapsed + " ms = " + perTick + " ms/tick against the 600 ms cadence");
        System.out.println("      retained heap over the tour: " + ((heapAfter - heapBefore) / (1024 * 1024))
                + " MB for " + authored + " authored NPCs plus " + regions.size() + " loaded region maps ("
                + ((heapAfter - heapBefore) / Math.max(1, authored) / 1024) + " KB per authored NPC, region maps included)");
    }

    private static long usedHeap() {
        Runtime runtime = Runtime.getRuntime();
        for (int pass = 0; pass < 4; pass++) { runtime.gc(); try { Thread.sleep(120); } catch (InterruptedException ignored) { } }
        return runtime.totalMemory() - runtime.freeMemory();
    }

    // ------------------------------------------------------------------ the viewer

    /** One decoded NPC_INFO body: the retained header, the removals and the addition records. */
    private static final class Published {
        final int retained, removals, additions;
        final List<int[]> records; // {typeId, dx, dy, plane} of this frame's additions
        Published(int retained, int removals, List<int[]> records) {
            this.retained = retained; this.removals = removals;
            this.additions = records.size(); this.records = records;
        }
        boolean contains(int npcId, int dx, int dy, int plane) {
            for (int[] record : records)
                if (record[0] == npcId && record[1] == dx && record[2] == dy && record[3] == plane) return true;
            return false;
        }
    }

    /** A temporary native viewer on an embedded channel. Constructed on the world thread only. */
    private static final class Fixture implements AutoCloseable {
        private final Native950Isaac outgoing = new Native950Isaac(new int[] { 59, 55, 50, 53 });
        private final Native950GameTransport transport = new Native950GameTransport(
                new Native950Isaac(new int[] { 9, 5, 0, 3 }), new Native950Isaac(new int[] { 59, 55, 50, 53 }),
                Thread.currentThread());
        private final EmbeddedChannel channel = new EmbeddedChannel(transport);
        private final Native950NpcViewport viewport = new Native950NpcViewport();
        private final Player player;

        Fixture(WorldTile tile) {
            player = Player.createNative950("citypop", new WorldTile(tile), channel);
            player.setActive(true);
            player.setRunning(false);
            World.addNative950Player(player, 1);
            World.updateEntityRegion(player);
            player.loadMapRegions();
            player.setClientHasLoadedMapRegion();
        }

        void moveTo(WorldTile tile) {
            player.setLocation(new WorldTile(tile));
            World.updateEntityRegion(player);
            player.loadMapRegions();
            player.resetMasks();
        }

        /** Builds one real NPC_INFO frame through the production viewport and decodes it. */
        Published publish() {
            viewport.synchronize(player, channel, NPC_BITS, false);
            channel.flush();
            channel.runPendingTasks();
            byte[] body = null;
            Object value;
            while ((value = channel.readOutbound()) != null) try {
                if (!(value instanceof ByteBuf)) throw new AssertionError("Native frames must reach byte transport");
                ByteBuf bytes = (ByteBuf) value;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - outgoing.getAsInt()) & 255;
                    if (opcode >= 128)
                        opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - outgoing.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) kind = row;
                    if (kind == null) throw new AssertionError("Unknown native output/cipher mismatch " + opcode);
                    int length = kind.size();
                    if (length == -1) length = bytes.readUnsignedByte();
                    else if (length == -2) length = bytes.readUnsignedShort();
                    if (length < 0 || length > bytes.readableBytes())
                        throw new AssertionError("Invalid framed length for " + kind);
                    byte[] frame = new byte[length];
                    bytes.readBytes(frame);
                    if (kind == ServerPacket.NPC_INFO) body = frame;
                }
            } finally { ReferenceCountUtil.release(value); }
            channel.checkException();
            if (body == null) throw new AssertionError("No encrypted NPC_INFO frame was emitted");
            return decode(body, player.getX(), player.getY(), player.getPlane());
        }

        @Override public void close() {
            for (Integer region : new ArrayList<Integer>(player.getMapRegionsIds()))
                World.getRegion(region.intValue()).removePlayerIndex(player.getIndex());
            World.removeNative950Player(player);
            viewport.close();
            channel.finishAndReleaseAll();
        }
    }

    /**
     * Reads one NPC_INFO body exactly as the client does: the 8-bit retained count, one entry per
     * retained NPC, then the addition records
     * {@code index16, dy[npcBits], immediate1, facing3, type16, plane2, mask1, dx[npcBits]}
     * until the 65535 terminator or fewer than sixteen bits remain.
     */
    private static Published decode(byte[] body, int viewerX, int viewerY, int viewerPlane) {
        BitReader in = new BitReader(body);
        int retained = in.bits(8);
        int removals = 0;
        for (int slot = 0; slot < retained; slot++) {
            if (in.bits(1) == 0) continue;                       // unchanged
            int selector = in.bits(2);
            if (selector == 0) continue;                         // mask only
            if (selector == 1) { in.bits(3); in.bits(1); continue; } // walk
            if (selector == 2) {
                if (in.bits(1) == 1) { in.bits(3); in.bits(3); } else in.bits(3);
                in.bits(1); continue;                            // step / run
            }
            removals++;                                          // selector 3: removal
        }
        List<int[]> records = new ArrayList<int[]>();
        while (in.remaining() >= 16) {
            int index = in.bits(16);
            if (index == 65535) break;
            int dy = signed(in.bits(NPC_BITS), NPC_BITS);
            in.bits(1);                     // immediate-position flag
            in.bits(3);                     // facing
            int type = in.bits(16);
            int plane = in.bits(2);
            in.bits(1);                     // pending-mask flag
            int dx = signed(in.bits(NPC_BITS), NPC_BITS);
            records.add(new int[] { type, dx, dy, plane });
        }
        // Retained entries carry no identity on the wire, so the decoded record list is this
        // frame's additions; the 8-bit header says how many the client already held, and the
        // removal selectors say how many of those this frame takes away.
        return new Published(retained, removals, Collections.unmodifiableList(records));
    }

    private static int signed(int value, int width) {
        int sign = 1 << (width - 1);
        return (value & (sign - 1)) - (value & sign);
    }

    /** MSB-first bit reader over one packet body. */
    private static final class BitReader {
        private final byte[] data;
        private int position;
        BitReader(byte[] data) { this.data = data; }
        int bits(int count) {
            int value = 0;
            for (int bit = 0; bit < count; bit++, position++) {
                if ((position >>> 3) >= data.length) throw new AssertionError("NPC_INFO body ended early");
                value = (value << 1) | ((data[position >>> 3] >>> (7 - (position & 7))) & 1);
            }
            return value;
        }
        int remaining() { return data.length * 8 - position; }
    }

    // ------------------------------------------------------------------ ticks

    /** Authored NPCs whose table tile lies in this region. World thread only. */
    private static int authoredIn(int regionId) {
        int count = 0;
        for (NPC npc : World.getNPCs()) {
            if (npc == null || npc.hasFinished() || !Native950World.getInstance().isAuthoredNpc(npc)) continue;
            WorldTile home = npc.getRespawnTile();
            if (home != null && (((home.getX() >> 6) << 8) + (home.getY() >> 6)) == regionId) count++;
        }
        return count;
    }

    /**
     * Waits until the authored roster stops growing for three consecutive ticks and returns its
     * size. Earlier phases leave regions queued behind them; a measurement taken while those are
     * still draining would compare two different worlds.
     */
    private static int settle(Native950World world) throws Exception {
        int last = -1;
        for (int attempt = 0; attempt < 200; attempt++) {
            long tick = tickNow();
            waitTicks(tick + 3, 120, "The world stopped ticking");
            int now = world.execute(() -> Integer.valueOf(Native950World.getInstance().authoredNpcCount()))
                    .get(60, TimeUnit.SECONDS).intValue();
            if (now == last) return now;
            last = now;
        }
        throw new AssertionError("The authored roster never settled");
    }

    private static long tickNow() { return World.currentTime; }

    private static void waitTicks(long target, int seconds, String message) throws InterruptedException {
        waitFor(() -> World.currentTime >= target, seconds, message);
    }

    private static void waitFor(BooleanSupplier done, int seconds, String message) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds);
        while (!done.getAsBoolean()) {
            if (System.nanoTime() >= deadline) throw new AssertionError(message);
            Thread.sleep(25);
        }
    }

    private Native950CityPopulationAcceptance() { }
}
