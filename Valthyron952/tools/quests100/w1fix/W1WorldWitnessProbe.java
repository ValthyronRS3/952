package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.ForceMovement;
import com.rs.game.Graphics;
import com.rs.game.Region;
import com.rs.game.WorldObject;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950NpcMasks;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950PlayerMasks;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

/**
 * Standalone real-cache acceptance for scoped world spawns and live entity mask adapters.
 * Owns an ephemeral daemon world and EmbeddedChannel only: no listening socket, authentication,
 * account load/save, legacy world thread, fake cache verifier, or copied inbound 947 vectors.
 * Checks server state and 950 output bytes; never claims client rendering or ability reachability.
 */
public final class W1WorldWitnessProbe {
    private static final int[] REGIONS={12594,12850,12851,13106};
    private static final int OUTSIDE_REGION=12852;
    private static final String SCOPE="12594,12850,12851,13106";
    // Independent September 2026 audit of staged910 rows against the selected950 cache.
    // Columns: NPC id, all source rows, rows inside REGIONS, admitted rows outside REGIONS.
    // Zero-row species are intentional: adding/removing supported types or source rows needs review.
    // Re-measured by the modern-area NPC pass (tools/npcplace/SpawnWhitelistProbe.java): the Slayer
    // branch's 73de93c added nine master rows to spawns.json and this fixture was never updated, so
    // W1WorldWitnessProbe has been RED since merge round 2 - reproduced on the unchanged
    // branch point d62ff35 before any of this pass's changes. 1598 and 8464 gained their first row,
    // 8461 and 20112 a second, and 26558 Laniakea was added at 3924,4274 - the RuneScape Wiki's
    // Anachronia DISPLAY coordinate, 1,900 tiles from the island (the frame trap documented in
    // temp/skills4/npcpass/anachronia-report.md section 2). That row is removed from spawns.json;
    // Laniakea is placed correctly at 5460,2354 by modern-area-npcs-950.tsv, which is the same
    // wiki pin with real = wiki + (1536,-1920) applied.
    private static final int[][] SKILL_SPECIES={
        {1028,2,0,1},{1029,3,0,1},{1030,4,0,4},{1031,1,0,1},{1032,3,0,1},{1033,1,0,1},
        {1034,0,0,0},{1035,1,0,1},{1597,1,0,1},{1598,1,0,1},
        {5082,36,0,35},{5083,8,0,8},{5084,6,0,6},{5085,42,0,40},
        {6053,0,0,0},{6054,0,0,0},{7780,1,0,1},{7866,0,0,0},{7903,3,0,0},
        {8461,2,1,0},{8464,1,0,1},{8466,1,0,1},{9085,4,0,4},{9712,1,0,0},
        {18150,9,0,9},{18151,5,0,5},{18153,6,0,5},{18155,6,0,6},{18157,6,0,6},
        {18159,6,0,6},{18161,6,0,6},{18163,6,0,6},{18165,6,0,6},{18167,6,0,6},
        {18169,6,0,6},{18171,6,0,6},{20112,2,0,0},
        // Fourth-pass Hunter trap and falconry creatures. Counted from data/npcs/spawns.json and
        // cross-checked against the per-creature spawn census in reports/hunter-audit.md section 5.
        {5072,27,0,24},{5073,48,0,47},{5074,7,0,7},{5075,3,0,3},{5076,14,0,14},
        {5079,22,0,21},{5080,42,0,42},{5081,9,0,9},{5086,20,0,20},{5087,10,0,10},
        {5088,42,0,40},{5089,20,0,20},{5098,7,0,7},{5099,7,0,7},{5100,3,0,3},
        {5114,5,0,5},{5116,7,0,7},{6917,3,0,3},{6921,6,0,5},{6944,5,0,5},
        {6997,1,0,1},{7010,23,0,23},{7012,24,0,24},{7031,15,0,13},{7039,10,0,9},
        {7228,5,0,5},{7229,5,0,5},{7230,5,0,4},{7231,5,0,4},{7232,5,0,5},
        {7233,5,0,5},{7234,5,0,5},{7235,5,0,5},{7236,5,0,5},{7275,2,0,1},
        {7276,2,0,2},{7285,8,0,8},{7286,5,0,5},{7287,0,0,0},{7288,5,0,5},
        {7289,2,0,2},{7290,2,0,2},{7292,2,0,2},{7309,1,0,1},{7310,1,0,1},
        {7311,1,0,0},{7312,1,0,1},{19440,18,0,18},
        {19441,19,0,19},{19442,20,0,19},{19443,22,0,22},{24807,11,0,11}
    };
    // Object id, region, public anchor X/Y. The placement hook may find a nearby clear footprint.
    private static final int[][] PUBLIC_STATIONS={{116393,13365,3363,3393},
            {117101,13365,3363,3384},{100874,11829,2970,3406}};
    private W1WorldWitnessProbe() { }

    public static void main(String[] args) throws Exception {
        require(args.length==1,"Usage: W1WorldWitnessProbe <950-flat-cache-directory>");
        require(NativeCacheVerification.isEnforced(),"Cache pin enforcement must be ON");
        String oldScope=System.getProperty(Native950SpawnScope.PROPERTY);
        String oldSpawns=System.getProperty(Native950World.SPAWNS_PROPERTY);
        String oldLegacy=System.getProperty(Native950World.LEGACY_SPAWNS_PROPERTY);
        System.setProperty(Native950SpawnScope.PROPERTY,SCOPE);
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Native950World world=null; Bridge bridge=null;
        try {
            Cache.initFlatReadOnly(Paths.get(args[0]));
            // r2/npcworld: the roster audit below asks the eleven wiki overlay tables about every
            // authored NPC, and their first load SHA-256s roughly 1,100 pinned definitions. Doing
            // that here, off the world thread, keeps it out of the audit's own ten-second budget.
            System.out.println("[Valthyron952] "+Native950CityPopulations.warmTables()
                    +" authored wiki overlay rows warmed for the authored-source audit"
                    +" (a table load, not a check: it asserts nothing and cannot fail)");
            world=Native950World.getInstance();
            final Native950World owner=world;
            Expectation expected=world.execute(()->{
                require(World.getNPCs().isEmpty() && World.getPlayers().isEmpty(),"Acceptance needs a fresh isolated JVM");
                WorldTile cookLanding=Native950DevelopmentCommands.cookDestination();
                require(cookLanding.getX()==3208 && cookLanding.getY()==3215 && cookLanding.getPlane()==0,
                        "Cook development command must use the verified western landing");
                World.getRegion(cookLanding.getRegionId(),true);
                require(World.canMoveNPC(cookLanding,1) && World.canMoveNPC(0,3209,3215,1),
                        "Actual950 cache must keep both Cook home and command landing clear");
                require(World.checkWalkStep(0,3208,3215,1,0,1) && World.checkWalkStep(0,3209,3215,-1,0,1),
                        "Cook landing must have a clear cardinal approach in the actual950 collision map");
                System.out.println("PASS: Cook command landing3208,3215 and unchanged home3209,3215 have clear950 collision and cardinal approach");
                com.rs.utils.data.parsers.npcs.NPCWeaknessesDataParser.init();
                com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
                com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
                NPCSpawnsDataParser.init();
                require(NPCSpawnsDataParser.native947SpawnRegions()>0,"Actual staged spawn data is required");
                auditSkillSource();
                Native950IdValidity validity=Native950IdValidity.get();
                // The expectation must model the same gate the world will run, and the world
                // verifies the remap when data spawns are switched on; do it here so both sides
                // of the comparison see the same table.
                Native950NpcRemap.verifyCacheBindings();
                Expectation result=new Expectation();
                for(int region:REGIONS) {
                    World.getRegion(region,true);
                    List<NPCSpawnsDataParser.Native950Spawn> rows=
                            Native950FishingTables.withFishingSpawns(region,NPCSpawnsDataParser.native947Spawns(region));
                    if(!rows.isEmpty()) result.regions++;
                    for(NPCSpawnsDataParser.Native950Spawn row:rows) {
                        result.rows++;
                        Native950IdValidity.Verdict verdict=validity.verdict(Native950IdValidity.Kind.NPC,row.npcId);
                        int id=row.npcId;
                        if(!verdict.isSafe()&&!Native950FishingTables.pinnedSpot(row.npcId)) {
                            // The identity remap places the same creature under the id it has in
                            // THIS cache; only an id it cannot resolve is still a refusal.
                            id=Native950NpcRemap.target(row.npcId);
                            if(id==Native950NpcRemap.NONE) { result.refuse(verdict.name().toLowerCase()); continue; }
                        }
                        NPCDefinitions def=NPCDefinitions.getNPCDefinitions(id);
                        if(def==null || def.decodeFailure!=null || def.size<1 || def.size>255) result.undecodable++;
                        // npccombat (round 6): the development Turael row (8461 at 3219,3258) stands down
                        // through Native950CityPopulations.suppresses in every world, so spawnRegion counts
                        // it under that method's "wikiOverlay" verdict even with every overlay off.
                        else if(Native950SpawnSuppressions.suppresses(region,id)) result.refuse("wikiOverlay");
                        else result.safe++;
                    }
                }
                // Deterministically preload the only permitted outside-scope additions. A player's
                // 256-tile scene can otherwise discover one of these asynchronously during the check.
                for(int region=0;region<=65535;region++) {
                    if(inScope(region))continue;
                    List<NPCSpawnsDataParser.Native950Spawn> rows=
                            Native950FishingTables.withFishingSpawns(region,NPCSpawnsDataParser.native947Spawns(region));
                    boolean skillRegion=false;for(NPCSpawnsDataParser.Native950Spawn row:rows)
                        if(Native950SkillNpcPopulation.candidate(row.npcId)){skillRegion=true;break;}
                    if(!skillRegion)continue;
                    result.skillRegions.add(region);World.getRegion(region,true);result.regions++;
                    for(NPCSpawnsDataParser.Native950Spawn row:rows) {
                        if(!Native950SkillNpcPopulation.candidate(row.npcId))continue;
                        result.rows++;
                        Native950IdValidity.Verdict verdict=validity.verdict(Native950IdValidity.Kind.NPC,row.npcId);
                        int id=row.npcId;
                        if(!verdict.isSafe()&&!Native950FishingTables.pinnedSpot(row.npcId)){
                            id=Native950NpcRemap.target(row.npcId);
                            if(id==Native950NpcRemap.NONE){result.refuse(verdict.name().toLowerCase());continue;}
                        }
                        NPCDefinitions def=NPCDefinitions.getNPCDefinitions(id);
                        if(def==null||def.decodeFailure!=null||def.size<1||def.size>255){result.undecodable++;continue;}
                        if(!Native950SkillNpcPopulation.verified(id,def)
                                ||(!World.isFloorFree(row.plane,row.x,row.y)&&!fishingPopulation(id))){
                            result.refuse("unavailableSkillSpawn");continue;
                        }
                        result.safe++;
                        if(fourthPassPopulation(id)){result.fishingSafe++;increment(result.fishingSpecies,id);}
                        else{result.extraSafe++;increment(result.extraSpecies,id);}
                    }
                }
                Map<Integer,Integer> audited=auditedSkillPopulation();
                require(result.extraSafe==712 && result.extraSpecies.equals(audited),
                        "Actual950 outside-scope admissions must match the independent per-species audit: "+result.extraSpecies);
                require(result.fishingSafe>0,"Fourth-pass Fishing spots must reach the outside-scope roster");
                for(Integer id:result.fishingSpecies.keySet())
                    require(fourthPassPopulation(id.intValue()),"Non-fourth-pass id counted as a fourth-pass skill spawn: "+id);
                for(int[] station:PUBLIC_STATIONS) {
                    World.getRegion(station[1],true);
                    require(publicStations(station).isEmpty(),"Public starter fixture must be absent before region announcements: "+station[0]);
                }
                World.getRegion(OUTSIDE_REGION,true);
                require(!NPCSpawnsDataParser.native947Spawns(OUTSIDE_REGION).isEmpty(),"Outside-scope fixture needs actual rows");
                require(result.rows>0 && result.safe>0,"Scoped data needs usable native NPCs");
                // The authored 950-native population arrives through the region drain rather than
                // through spawns.json, so load its regions here: the roster check below must meet a
                // real one and hold it to the authored rule, not skip the branch entirely.
                result.authored=loadAuthoredRegions();
                require(result.authored>0,"Authored 950-native population fixture needs rows");
                owner.setDataSpawnsEnabled(true);
                return result;
            }).get(45,TimeUnit.SECONDS);
            waitFor(()->owner.spawnCounters().rows>=expected.rows,30,"Scoped spawn rows did not finish");
            world.execute(()->{checkSpawns(owner,expected,1);checkPublicStations(expected,1);return null;}).get(10,TimeUnit.SECONDS);
            int firstPopulation=world.spawnCounters().spawned;
            System.out.println("PASS: scoped 950 NPC roster, actual validity verdicts/definitions/region indexes; "+owner.spawnCounters());
            bridge=world.execute(Bridge::new).get(30,TimeUnit.SECONDS);
            final Bridge live=bridge;
            world.execute(()->{live.exercise();return null;}).get(20,TimeUnit.SECONDS);
            waitFor(()->{
                try { return owner.execute(live::arrived).get(5,TimeUnit.SECONDS); }
                catch(Exception failure) { throw new IllegalStateException(failure); }
            },5,"Native force movement did not reach the scheduled final tile");
            world.execute(()->{live.checkAfterArrival();live.checkCookCompletion();live.close();return null;}).get(10,TimeUnit.SECONDS);
            bridge=null;
            world.execute(()->{
                owner.clearNativeNpcs();
                require(World.getNPCs().isEmpty(),"Roster teardown must remove every native NPC");
                require(owner.authoredNpcCount()==0,"Roster teardown must forget the authored population too");
                for(int region:REGIONS) World.getRegion(region,true);
                for(int region:expected.skillRegions) World.getRegion(region,true);
                for(int[] station:PUBLIC_STATIONS) World.getRegion(station[1],true);
                World.getRegion(OUTSIDE_REGION,true);
                require(loadAuthoredRegions()==expected.authored,"Authored population fixture changed between passes");
                return null;
            }).get(30,TimeUnit.SECONDS);
            waitFor(()->owner.spawnCounters().rows>=expected.rows*2,30,"Scoped roster did not repopulate");
            world.execute(()->{checkSpawns(owner,expected,2);checkPublicStations(expected,2);return null;}).get(10,TimeUnit.SECONDS);
            require(world.spawnCounters().spawned==firstPopulation*2,"Teardown/reload must preserve scoped population");
            System.out.println("PASS: scoped teardown/re-announcement repopulates once; only the audited89-type skill whitelist outside scope");
            require(CoresManager.getNative950Scheduler().failed()==0,"World tick scheduler recorded a failure");
            System.out.println("PASS: native world scheduler remained healthy; no accounts or network listeners were created");
            System.out.println("LIMIT: output framing/engine state only; no client rendering, animation assets, gameplay reachability, combat, or authenticated login is claimed");
        } finally {
            if(world!=null) {
                final Native950World owner=world; final Bridge remaining=bridge;
                world.execute(()->{
                    if(remaining!=null) remaining.close();
                    owner.setDataSpawnsEnabled(false); owner.clearNativeNpcs(); return null;
                }).get(10,TimeUnit.SECONDS);
            }
            restore(Native950SpawnScope.PROPERTY,oldScope); restore(Native950World.SPAWNS_PROPERTY,oldSpawns);
            restore(Native950World.LEGACY_SPAWNS_PROPERTY,oldLegacy);
        }
    }

    private static void checkSpawns(Native950World world,Expectation expected,int passes) {
        Native950World.SpawnCounters counters=world.spawnCounters();
        require(counters.rows==expected.rows*passes && counters.regions==expected.regions*passes,
                "Original region scope plus exact skill whitelist must gate source rows and regions: "+counters);
        require(counters.spawned==expected.safe*passes && counters.undecodable==expected.undecodable*passes
                && counters.failures==0,"Spawn outcomes must match actual definitions: "+counters);
        Map<String,Integer> refused=new TreeMap<String,Integer>();
        for(Map.Entry<String,Integer> row:expected.refused.entrySet()) refused.put(row.getKey(),row.getValue()*passes);
        require(refused.equals(counters.refusedByVerdict),"Validity refusals must match source rows exactly");
        require(counters.spawned+counters.refused()+counters.undecodable==counters.rows,"Every source row must be accounted for");
        int live=0,extraLive=0,fishingLive=0,authoredLive=0,tableAuthored=0;Map<Integer,Integer> liveSpecies=new TreeMap<>();
        for(NPC npc:World.getNPCs()) {
            if(npc==null) continue;
            // An authored 950-native population is a different channel, held to a different and
            // stricter rule (checkAuthored). Everything else must still pass the validity gate,
            // widened by Fishing's pinned-spot allow-list. Merge round 2: BOTH channels survive.
            if(world.isAuthoredNpc(npc)) { authoredLive++; if(fixtureTableRow(npc)) tableAuthored++; checkAuthored(npc); continue; }
            live++;
            boolean fishing=fourthPassPopulation(npc.getId());
            require(Native950IdValidity.get().isSafe(Native950IdValidity.Kind.NPC,npc.getId())
                    ||Native950FishingTables.pinnedSpot(npc.getId())
                    // A remapped creature reaches the roster on the remap table's own and stricter
                    // evidence - a wiki infobox naming the id plus its pinned 950 definition -
                    // exactly as a pinned Fishing spot does.
                    ||Native950NpcRemap.isTarget(npc.getId()),"Unsafe NPC reached roster");
            if(!inScope(npc.getRespawnTile().getRegionId())) {
                if(fishing)fishingLive++;else{extraLive++;increment(liveSpecies,npc.getId());}
                require(Native950SkillNpcPopulation.candidate(npc.getId())
                        &&Native950SkillNpcPopulation.verified(npc.getId(),NPCDefinitions.getNPCDefinitions(npc.getId())),
                        "Unrelated/unverified NPC escaped original region scope: "+npc.getId());
                WorldTile home=npc.getRespawnTile();
                require(fishingPopulation(npc.getId())||World.isFloorFree(home.getPlane(),home.getX(),home.getY()),
                        "Outside skill NPC home is blocked in950");
                boolean source=false;
                for(NPCSpawnsDataParser.Native950Spawn row:Native950FishingTables.withFishingSpawns(
                        home.getRegionId(),NPCSpawnsDataParser.native947Spawns(home.getRegionId())))
                    if(row.npcId==npc.getId()&&row.x==home.getX()&&row.y==home.getY()&&row.plane==home.getPlane())source=true;
                require(source,"Outside skill NPC has no exact original source spawn row");
            }
            List<Integer> indices=World.getRegion(npc.getRegionId()).getNPCsIndexes();
            require(indices!=null && indices.contains(npc.getIndex()),"NPC lacks its live region registration");
        }
        require(UNACCOUNTED.isEmpty(),"Authored population NPCs have no authored source row: "+UNACCOUNTED);
        require(live==expected.safe&&extraLive==expected.extraSafe&&fishingLive==expected.fishingSafe,
                "World roster must equal exact scoped plus safe skill population");
        require(liveSpecies.equals(auditedSkillPopulation()),"Live outside-scope roster must match every audited species: "+liveSpecies);
        // The authored population is a live set, not a cumulative counter, so it does not multiply
        // with the pass number: the same rows must be back after the teardown, and no more.
        require(tableAuthored==expected.authored&&authoredLive==world.authoredNpcCount(),
                "Authored 950-native population must be exactly its authored table: "+tableAuthored
                        +" table rows live, "+authoredLive+" authored in all, "+world.authoredNpcCount()
                        +" recorded, "+expected.authored+" expected");
    }

    /**
     * The authored 950-native population rule. {@link Native950IdValidity} is not asked, because it
     * answers only "does this id still mean what the 910 data meant?" and this content has no 910
     * meaning: it is written directly against the installed 950 cache. What is demanded instead is
     * stronger than the gate it replaces, and unreachable for a data spawn:
     *
     * <ul>
     * <li>the entity must be decoded from the exact installed 950 file
     *     ({@code isNative950DiagnosticDefinition}); {@code spawnDataNpc} builds its NPCs with
     *     {@code NPC.createNative950} from 910 rows and can never satisfy this, so a repurposed
     *     910 id cannot reach the roster by claiming to be authored content;</li>
     * <li>its home tile must be one an authored table names, exactly;</li>
     * <li>its 950 definition must still be usable, and it must hold its live region registration
     *     like every other NPC.</li>
     * </ul>
     */
    /** Authored NPCs no checked-in source table accounted for; reported once, with all of them. */
    private static final List<String> UNACCOUNTED=new ArrayList<String>();

    /**
     * The closed list of {@code drainSpawnRegions} populators that own a checked-in, pin-verified
     * authored population. {@code dataSpawns} is deliberately absent (it is the 910 channel and
     * never reaches addAuthoredNpc) and so is {@code worldSpawns} (it places ground items).
     */
    private static final Set<String> PINNED_POPULATORS=new java.util.LinkedHashSet<String>(Arrays.asList(
            "archaeology","invention","divination","agilityCourses","necromancy","modernAreas",
            "cityPopulations","objectEditor","ingredientGuides","transports","tutorial","clues",
            "sheepShearer","witchsPotion","restlessGhost","vampyreSlayer","warriorsGuild"));

    private static void checkAuthored(NPC npc) {
        require(npc.isNative950DiagnosticDefinition(),
                "Authored population NPC is not the installed 950 definition: "+npc.getId());
        WorldTile home=npc.getRespawnTile();
        // Every authored owner answers at once through Native950AuthoredSources. This used to
        // enumerate three owners inline and went red the moment a fourth merged (the transport
        // piers' NPC 14889 in Taverley); adding the next owner is now a change to that class.
        require(Native950AuthoredSources.accounts(npc),"Authored population NPC has no authored source row: "
                +npc.getId()+" at "+home.getX()+","+home.getY()+","+home.getPlane());
        NPCDefinitions def=NPCDefinitions.getNPCDefinitions(npc.getId());
        require(def!=null&&def.decodeFailure==null&&def.size>=1&&def.size<=255,
                "Authored population NPC has no usable 950 definition: "+npc.getId());
        List<Integer> indices=World.getRegion(npc.getRegionId()).getNPCsIndexes();
        require(indices!=null&&indices.contains(npc.getIndex()),"Authored population NPC lacks its live region registration");
    }

    /**
     * True when this authored NPC is a row of the two tables {@link #loadAuthoredRegions}
     * predicts in full. The other authored owners - transport piers, canoe instructors, clue
     * targets, quest NPCs - place on demand in whatever regions this fixture happens to load,
     * so they are counted, never predicted; checkAuthored still holds every one of them to an
     * authored source row.
     */
    private static boolean fixtureTableRow(NPC npc) {
        WorldTile home=npc.getRespawnTile();
        for(Native950Necromancy.Spawn row:Native950Necromancy.spawns())
            if(row.npcId==npc.getId()&&row.x==home.getX()&&row.y==home.getY()&&row.plane==home.getPlane())return true;
        return Native950ModernAreas.isAuthoredRow(npc.getId(),home.getX(),home.getY(),home.getPlane());
    }

    /**
     * Loads every region an authored 950-native row stands in and returns how many rows those
     * regions carry. Nothing is spawned here: the region drain places them once data spawns are on.
     */
    private static int loadAuthoredRegions() {
        java.util.Set<Integer> regions=new java.util.TreeSet<Integer>();
        for(Native950Necromancy.Spawn row:Native950Necromancy.spawns()) regions.add(((row.x>>6)<<8)+(row.y>>6));
        for(Integer region:regions) {
            require(!inScope(region.intValue()),"Authored population must not sit inside the scoped fixture: "+region);
            require(NPCSpawnsDataParser.native947Spawns(region.intValue()).isEmpty(),
                    "Authored population region must carry no 910 spawn rows: "+region);
            World.getRegion(region.intValue(),true);
        }
        // Merge round 2: Agility's sixth Hefin obstacle is authored 950-native content too, but it
        // stands in Prifddinas, which DOES carry 910 spawn rows for unrelated NPCs. Loading that
        // region here would drag those rows into this fixture's scoped spawn counters, so this
        // program does not exercise it; Native950AgilityFourthPassAcceptance drives that NPC end to
        // end instead. checkAuthored below still knows the row, so if a future fixture does load the
        // region the creature is held to the authored rule rather than waived.
        //
        // The modern-area table is loaded in full instead of skipped, because one of its regions
        // (13365, the Archaeology Campus) is already a PUBLIC_STATIONS region: leaving the rest out
        // would make the live authored count depend on which regions the rest of the fixture
        // happens to touch. Its regions DO carry 910 spawn rows, which the Necromancy loop above
        // forbids, but that cannot disturb the scoped counters: none of them is in SCOPE, so
        // spawnRegion returns before it counts anything unless the region also carries a
        // skill-whitelist id - and every such region is already loaded by the sweep above.
        for(Integer region:Native950ModernAreas.regions()) {
            require(!inScope(region.intValue()),
                    "Modern-area population must not sit inside the scoped fixture: "+region);
            World.getRegion(region.intValue(),true);
        }
        return Native950Necromancy.spawns().size()+Native950ModernAreas.spawns().size();
    }

    private static final class Expectation {
        int rows,regions,safe,undecodable,extraSafe;final java.util.Set<Integer> skillRegions=new java.util.TreeSet<>(); final Map<String,Integer> refused=new TreeMap<String,Integer>();
        final Map<Integer,Integer> extraSpecies=new TreeMap<>();final List<WorldObject> publicObjects=new ArrayList<>();
        /** Fourth-pass Fishing spots, audited by Native950FishingCookingAcceptance instead of the fixture below. */
        int fishingSafe;final Map<Integer,Integer> fishingSpecies=new TreeMap<>();
        /** Rows of the authored 950-native population; a live set, so it does not scale with passes. */
        int authored;
        void refuse(String verdict) { Integer count=refused.get(verdict);refused.put(verdict,count==null?1:count+1); }
    }

    /**
     * The fourth-pass Fishing spot roster. These escape the region scope like the wisps and implings do, but
     * they are pinned and menu-checked by Native950FishingTables and audited by Native950FishingCookingAcceptance,
     * and they stand in water, so the clear-tile and 910-name rules the fixture below applies do not describe them.
     */
    private static boolean fishingPopulation(int npcId) {
        return Native950FishingTables.spotCandidate(npcId)||npcId==Native950FishingTables.OTTO_NPC;
    }

    /**
     * Merge round 2: the Fishing spot, Thieving pickpocket and Crafting tanner tables are audited by their
     * own acceptance programs rather than by the SKILL_SPECIES fixture below - each is a large,
     * wiki-attributed table owned by one skill, and restating its hundreds of ids here would only
     * duplicate it. The Hunter creatures ARE in the fixture, because that
     * branch enumerated them there.
     */
    private static boolean fourthPassPopulation(int npcId) {
        return fishingPopulation(npcId)||Native950Thieving.pickpocketIds().contains(npcId)
                ||Native950CraftingFourthPass.tannerCandidate(npcId);
    }

    private static void increment(Map<Integer,Integer> counts,int id) {
        Integer count=counts.get(id);counts.put(id,count==null?1:count+1);
    }
    private static void increment(Map<String,Integer> counts,String key) {
        Integer count=counts.get(key);counts.put(key,count==null?1:count+1);
    }
    private static Map<Integer,Integer> auditedSkillPopulation() {
        Map<Integer,Integer> expected=new TreeMap<>();
        for(int[] row:SKILL_SPECIES)if(row[3]>0)expected.put(row[0],row[3]);
        return expected;
    }
    private static void auditSkillSource() {
        Map<Integer,int[]> expected=new TreeMap<>();Map<Integer,Integer> all=new TreeMap<>(),inside=new TreeMap<>();
        for(int[] row:SKILL_SPECIES) {
            require(expected.put(row[0],row)==null,"Duplicate species in audit");
            require(Native950SkillNpcPopulation.candidate(row[0]),"Audited species no longer recognized: "+row[0]);
        }
        for(int id:NPCSpawnsDataParser.native947SpawnIds())
            require(Native950SkillNpcPopulation.candidate(id)==(expected.containsKey(id)||fourthPassPopulation(id)),
                    "Spawn whitelist differs from independent species fixture: "+id);
        for(int region=0;region<=65535;region++)
            for(NPCSpawnsDataParser.Native950Spawn row:NPCSpawnsDataParser.native947Spawns(region))if(expected.containsKey(row.npcId)) {
                increment(all,row.npcId);if(inScope(region))increment(inside,row.npcId);
            }
        for(int[] row:SKILL_SPECIES) {
            int total=all.containsKey(row[0])?all.get(row[0]):0,scoped=inside.containsKey(row[0])?inside.get(row[0]):0;
            require(total==row[1] && scoped==row[2],"Original source rows changed for NPC "+row[0]+": total="+total+", scoped="+scoped);
        }
        System.out.println("PASS: independent89-species source audit; expected outside roster162 wisps/butterflies +10 implings +9 Slayer masters +531 Hunter trap/falconry creatures; blocked tutor remains refused");
    }
    private static List<WorldObject> publicStations(int[] fixture) {
        Region region=World.getRegion(fixture[1]);List<WorldObject> objects=new ArrayList<>(region.getAllObjects());
        objects.addAll(region.getSpawnedObjects());List<WorldObject> found=new ArrayList<>();
        for(WorldObject object:objects)if(object.getId()==fixture[0] && object.getPlane()==0
                && Math.abs(object.getX()-fixture[2])<=12 && Math.abs(object.getY()-fixture[3])<=12)found.add(object);
        return found;
    }
    private static void checkPublicStations(Expectation expected,int pass) {
        for(int index=0;index<PUBLIC_STATIONS.length;index++) {
            int[] fixture=PUBLIC_STATIONS[index];List<WorldObject> found=publicStations(fixture);
            require(found.size()==1,"Region announcements must populate each public skill station exactly once: "+fixture[0]+" count="+found.size());
            WorldObject object=found.get(0);
            require(object.getType()==10 && World.getObjectWithSlot(object,Region.OBJECT_SLOT_FLOOR)==object,
                    "Public station must be the authoritative interactable region object: "+fixture[0]);
            require(object.getId()==100874?Native950Invention.isStation(object):Native950Archaeology.isExcavation(object),
                    "Public object must pass its current950 skill identity gate: "+fixture[0]);
            boolean option=false;for(String label:object.getDefinitions().options)
                if(object.getId()==100874?"Manufacture".equals(label):"Excavate".equals(label))option=true;
            require(option,"Public station lacks its current950 interaction menu: "+fixture[0]);
            int x=object.getX(),y=object.getY(),sx=object.getDefinitions().sizeX,sy=object.getDefinitions().sizeY;
            for(int dx=-1;dx<=sx;dx++)for(int dy=-1;dy<=sy;dy++)
                if(dx<0||dx==sx||dy<0||dy==sy)require(World.isFloorFree(0,x+dx,y+dy,1),
                        "Public skill station lost its clear perimeter: "+fixture[0]);
            if(pass==1)expected.publicObjects.add(object);
            else require(expected.publicObjects.get(index)==object,"Region re-announcement must preserve the original public object: "+fixture[0]);
        }
        System.out.println("PASS: actual region-loading hook "+(pass==1?"placed":"preserved without duplicates")
                +" both public Archaeology plots and Falador Invention workbench with current950 menus and clear approaches");
    }

    /** Constructed and used exclusively on the actual native world thread. */
    private static final class Bridge {
        final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(new int[]{9,5,0,1}),
                new Native950Isaac(new int[]{59,55,50,51}),Thread.currentThread());
        final Native950Isaac output=new Native950Isaac(new int[]{59,55,50,51});
        final EmbeddedChannel channel=new EmbeddedChannel(transport);
        final Native950EntityFrames frames=new Native950EntityFrames();
        final Native950NpcViewport npcView=new Native950NpcViewport();
        final List<Frame> outputFrames=new ArrayList<Frame>();
        final Player player; final NPC witness; final WorldTile destination;
        long forceGeneration;
        Bridge() {
            NPC found=null;
            for(NPC npc:World.getNPCs()) if(npc!=null && npc.getSize()==1 && inScope(npc.getRespawnTile().getRegionId())) {found=npc;break;}
            require(found!=null,"Need one real scoped NPC of size1"); witness=found;
            player=Player.createNative950("worldprobe",new WorldTile(witness),channel);
            player.setIndex(1); player.setActive(true); player.setRunning(true);
            player.loadMapRegions(); // actual movement phase needs the scene's loaded-region baseline
            destination=new WorldTile(player.getX()+1,player.getY(),player.getPlane());
            player.getAppearence().generateAppearenceData();
            require(player.getAppearence().getAppeareanceData()!=null,"Real cache must produce native appearance");
            List<Player> roster=Collections.singletonList(player);
            Native950World.SceneConfig scene=new Native950World.SceneConfig(player.getX(),player.getY(),player.getPlane(),1,7,0,0,0);
            for(Native950Packets.Packet packet:frames.admit(player,scene,roster)) channel.write(packet);
            npcView.synchronize(player,channel,7,false,npcs());
            drain();
            { int shown=0,hidden=0,near=0; System.out.println("W1PROBE witness id="+witness.getId()+" name="+witness.getName()+" tile="+witness.getX()+","+witness.getY()+","+witness.getPlane()+" idx="+witness.getIndex()+" snapshot="+npcView.snapshot().indices.length);
              for(NPC n:World.getNPCs()){ if(n==null||n.getPlane()!=player.getPlane()||!n.withinDistance(player,15))continue; near++;
                boolean q=Native950QuestHooks.visible(player,n), qn=Native950QuestNpcs.visible(player,n), rg=Native950RestlessGhost.visible(player,n);
                if(q&&qn&&rg)shown++;else hidden++;
                System.out.println("W1PROBE near id="+n.getId()+" "+n.getName()+" @"+n.getX()+","+n.getY()+","+n.getPlane()+" idx="+n.getIndex()+" hooks="+q+" questNpcs="+qn+" ghost="+rg+" finished="+n.hasFinished());
                for(Native950QuestModule m:Native950QuestHooks.modules()){boolean mine=false;int[] ids=m.npcIds();if(ids!=null)for(int id:ids)if(id==n.getId())mine=true;if(mine||!m.visible(player,n))System.out.println("W1PROBE   module "+m.getClass().getSimpleName()+" claims="+mine+" visible="+m.visible(player,n));} }
              System.out.println("W1PROBE near="+near+" shown="+shown+" hidden="+hidden);
              int scoped=0,hid=0; for(NPC n:World.getNPCs()){ if(n==null||!inScope(n.getRespawnTile().getRegionId()))continue; scoped++;
                if(!Native950QuestNpcs.visible(player,n)||!Native950RestlessGhost.visible(player,n)){hid++;WorldTile h=n.getRespawnTile();System.out.println("W1PROBE hiddenScoped id="+n.getId()+" "+n.getName()+" size="+n.getSize()+" home="+h.getX()+","+h.getY()+","+h.getPlane()+" idx="+n.getIndex()+" questRow="+Native950QuestHooks.isAuthoredRow(n.getId(),h.getX(),h.getY(),h.getPlane())+" authored="+Native950World.getInstance().isAuthoredNpc(n));} }
              System.out.println("W1PROBE scoped="+scoped+" hiddenScoped="+hid);
              int c=0; for(NPC n:World.getNPCs()){ if(n==null||n.getSize()!=1||!inScope(n.getRespawnTile().getRegionId()))continue; if(c++>=6)break; System.out.println("W1PROBE candidate#"+c+" id="+n.getId()+" "+n.getName()+" @"+n.getX()+","+n.getY()+","+n.getPlane()+" idx="+n.getIndex()+" visible="+Native950QuestNpcs.visible(player,n)+" authored="+Native950World.getInstance().isAuthoredNpc(n)); } }
            require(npcView.snapshot().indices.length>0,"Regional NPCs must enter the actual native viewport");
            player.resetMasks(); outputFrames.clear();
        }
        void exercise() {
            player.setHitpoints(50); require(player.getMaxHitpoints()==100,"Fixture expects native starter maximum100");
            player.addHitBars();
            player.setNextGraphics(new Graphics(94,17,100,0)); // exact910=950 effect config, live SHA verification
            player.setNextForceMovement(new ForceMovement(player,0,destination,1,ForceMovement.EAST));
            forceGeneration=player.getNative950ForceMaskGeneration();
            require(forceGeneration>0 && player.getNative950ForceArrivalGeneration()==0,
                    "Original force mask must carry a fresh generation before any terminal arrival");
            Native950PlayerMasks.Builder built=Native950EntityMasks.playerMasks(player);
            require(built!=null,"Real player bridge must source queued effects/force/bar");
            byte[] expected=hex("51 80 04 04 00 01 80 de00 11006400 00 fffb1f"
                    +" 80 ff 00 00 00 81 00" // no hits; one standard half-full bar, percent127 negated
                    +" 80 00 ff 80 00 80 0000 001e 0030");
            require(Arrays.equals(expected,Native950PlayerMasks.encode(built.build())),"Real combined player bridge differs from independent950 fixture");
            witness.resetMasks(); witness.setHitpoints(witness.getMaxHitpoints()); witness.addHitBars();
            byte[] npcExpected=hex("0000 20 00 01 00 00 00 7f 00");
            require(Arrays.equals(npcExpected,Native950NpcMasks.maskBlock(Native950EntityMasks.npcMasks(witness,false))),
                    "Real NPC HP-bar bridge differs from independent950 fixture");
            List<Player> roster=Collections.singletonList(player);
            frames.beginFrames(roster);
            frames.encode(new Native950Frames.Frame(player,channel,roster,npcs(),null,false,7,
                    player.getX(),player.getY(),player.getPlane()));
            npcView.synchronize(player,channel,7,false,npcs());
            channel.write(Native950Packets.tickEnd()); drain();
            Frame playerFrame=last(ServerPacket.PLAYER_INFO), npcFrame=last(ServerPacket.NPC_INFO);
            require(playerFrame!=null && npcFrame!=null,"Actual entity encoders must emit both native frames");
            // Publication appends finalXY at ordinary queued WALK speed2 before the mask,
            // retaining the physical render origin. The original source-basis builder above
            // is unchanged; PlayerInfo rebases its immutable force block exactly once.
            byte[] publishedMask=hex("51 80 04 04 00 01 80 de00 11006400 00 fffb1f"
                    +" 80 ff 00 00 00 81 00"
                    +" 81 00 00 80 00 80 0000 001e 0030"); // origin is now dx=-1; final dx=0
            // Local1/mask1/form11/short0 + packed0x2020(speed2,dx1,dy0,plane0),
            // pad tobyte; then external pass7ff4 and two skipped mask bytes.
            require(Arrays.equals(concat(hex("f2 02 00 7f f4 00 00"),publishedMask),playerFrame.body),
                    "PLAYER_INFO must publish finalXY with queued speed2 and the independently rebased force mask");
            require(player.getX()==destination.getX()-1 && player.getY()==destination.getY()
                    && player.getPlane()==destination.getPlane() && player.getNextWorldTile()==null,
                    "Publishing client finalXY must preserve the authoritative origin until its scheduled arrival");
            require(endsWith(npcFrame.body,npcExpected),"NPC_INFO must carry the actual NPC bar mask");
            require(outputFrames.indexOf(playerFrame)<outputFrames.indexOf(npcFrame),"Player update must precede relative NPC update");
            player.resetMasks(); require(player.getNextNative950ForceMovement()==null,"Mask reset must retire its snapshot");
            healthy();
            System.out.println("PASS: actual regional NPC viewport + player/NPC frames through950 ISAAC transport");
            System.out.println("PASS: live-cache effect94 and HP bars share950 mask ordering; queued finalXY publication rebases force exactly once while server remains at its origin");
        }
        boolean arrived() {
            WorldTile tile=player.getNextWorldTile();
            return tile!=null && tile.getX()==destination.getX() && tile.getY()==destination.getY() && tile.getPlane()==destination.getPlane();
        }
        void checkAfterArrival() {
            require(arrived(),"Final endpoint must survive mask reset");
            require(player.getNative950ForceArrivalGeneration()==forceGeneration
                    && !player.isNative950ForceMovementActive(),
                    "Real world scheduler must tag the matching terminal generation and finish activity");
            int preX=player.getX(),preY=player.getY(),prePlane=player.getPlane();
            player.processMovement(); // consume the actual queued endpoint exactly as the world movement phase does
            require(player.getX()==destination.getX() && player.getY()==destination.getY()
                    && player.getPlane()==destination.getPlane() && player.getNextWorldTile()==null,
                    "Actual movement phase must commit the force destination before entity frames");
            require(player.hasTeleported() && player.getNative950ForceArrivalGeneration()==forceGeneration,
                    "Terminal movement must remain tagged through the ordinary entity movement phase");
            outputFrames.clear();
            List<Player> roster=Collections.singletonList(player);
            frames.beginFrames(roster);
            frames.encode(new Native950Frames.Frame(player,channel,roster,npcs(),null,false,7,preX,preY,prePlane));
            channel.write(Native950Packets.tickEnd());drain();
            Frame terminal=last(ServerPacket.PLAYER_INFO);
            // Independently pinned950 stationary single-player body: local no-update/skip0,
            // then2046 empty external slots. This viewer received the original force block;
            // sending the ordinary relative endpoint now would move its path base a second time.
            require(terminal!=null && Arrays.equals(hex("00 7f f4"),terminal.body),
                    "Viewer that received force must get a stationary terminal frame, not duplicate movement");
            player.resetMasks();
            require(player.getNative950ForceArrivalGeneration()==0,"Terminal generation must retire after its frame");
            healthy();
            System.out.println("PASS: native world scheduler -> actual movement -> entity frames ->950 transport commits force endpoint without duplicate movement to its recipient");
        }
        void checkCookCompletion() {
            int x=player.getX(),y=player.getY(),plane=player.getPlane(),count=World.getNPCs().size();
            require(!player.hasTalkedtoCook(),"Probe must start without legacy Cook progress");
            Native950Dialogues dialogue=new Native950Dialogues(player,channel,()->{});
            player.setNative950Dialogues(dialogue);
            player.getDialogueManager().startDialogue(new com.rs.game.player.dialogue.impl.Cook(),278);
            outputFrames.clear();
            int replies=0;
            while(player.getDialogueManager().hasDialogue()) {
                require(++replies<=12,"Cook completion must close without an unbounded dialogue loop");
                int panel=dialogue.interfaceId(),component=panel==1188?8:15;
                require(dialogue.consumeResponse(panel,component,-1),"Cook reply must belong to the rendered native page");
                player.getDialogueManager().continueDialogue(panel,component);
                drain();
            }
            require(replies==9 && !dialogue.isOpen(),"Full Cook Yes path must end after its unavailable-adventure page");
            boolean notice=false;
            for(Frame frame:outputFrames) if(frame.kind==ServerPacket.IF_SETTEXT
                    && new String(frame.body,java.nio.charset.StandardCharsets.ISO_8859_1).contains("That adventure is not available yet")) notice=true;
            require(notice,"The safe ending must reach actual950 framed dialogue output");
            require(!player.hasTalkedtoCook() && player.getControlerManager().getControler()==null
                    && player.getControlerManager().getLastControler()==null,
                    "Unavailable Cook encounter must not mutate progress or install a controller");
            require(player.getX()==x && player.getY()==y && player.getPlane()==plane
                    && player.getNextWorldTile()==null && !player.isLocked() && World.getNPCs().size()==count,
                    "Full Cook dialogue must preserve world position, movement ownership and native NPC roster");
            for(NPC npc:World.getNPCs()) require(npc==null||npc.isNative950(),"Cook must never insert a legacy NPC");
            player.getDialogueManager().startDialogue(new com.rs.game.player.dialogue.impl.Cook(),278);
            require(dialogue.isOpen(1184),"Cook dialogue must reopen after completing the safe ending");
            player.getDialogueManager().finishDialogue();drain();healthy();
            System.out.println("PASS: actual-cache full Cook Yes dialogue through native presentation and950 transport closes safely, reopens, preserves progress/location and spawns no legacy instance");
        }
        void close() {
            player.setNextForceMovement(null);
            if(player.getLastRegionId()>=0) World.getRegion(player.getLastRegionId()).removePlayerIndex(player.getIndex());
            player.setLastRegionId(-1);
            frames.release(player);npcView.close();channel.finishAndReleaseAll();
        }
        void healthy() {channel.checkException();require(channel.isActive() && transport.terminalFailure()==null,"Transport failed: "+transport.terminalFailure());}
        Frame last(ServerPacket kind) {for(int i=outputFrames.size()-1;i>=0;i--)if(outputFrames.get(i).kind==kind)return outputFrames.get(i);return null;}
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object value;
            while((value=channel.readOutbound())!=null) try {
                require(value instanceof ByteBuf,"Native frames must reach byte transport"); ByteBuf bytes=(ByteBuf)value;
                while(bytes.isReadable()) {
                    int opcode=(bytes.readUnsignedByte()-output.getAsInt())&255;
                    if(opcode>=128)opcode=((opcode-128)<<8)|((bytes.readUnsignedByte()-output.getAsInt())&255);
                    ServerPacket kind=null;for(ServerPacket row:ServerPacket.values())if(row.opcode()==opcode)kind=row;
                    require(kind!=null,"Unknown native output/cipher mismatch "+opcode);
                    int length=kind.size();if(length==-1)length=bytes.readUnsignedByte();else if(length==-2)length=bytes.readUnsignedShort();
                    require(length>=0 && length<=bytes.readableBytes(),"Invalid framed length for "+kind);
                    byte[] body=new byte[length];bytes.readBytes(body);outputFrames.add(new Frame(kind,body));
                }
            } finally {ReferenceCountUtil.release(value);}
            healthy();
        }
    }
    private static final class Frame {final ServerPacket kind;final byte[] body;Frame(ServerPacket kind,byte[] body){this.kind=kind;this.body=body;}}
    private static List<NPC> npcs() {List<NPC> list=new ArrayList<NPC>();for(NPC npc:World.getNPCs())if(npc!=null)list.add(npc);return list;}
    private static boolean inScope(int region) {for(int allowed:REGIONS)if(region==allowed)return true;return false;}
    private static boolean endsWith(byte[] data,byte[] tail) {if(data.length<tail.length)return false;for(int i=0;i<tail.length;i++)if(data[data.length-tail.length+i]!=tail[i])return false;return true;}
    private static byte[] concat(byte[] a,byte[] b) {byte[] both=Arrays.copyOf(a,a.length+b.length);System.arraycopy(b,0,both,a.length,b.length);return both;}
    private static byte[] hex(String text) {String s=text.replace(" ","");byte[] b=new byte[s.length()/2];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(s.substring(2*i,2*i+2),16);return b;}
    private static void waitFor(BooleanSupplier done,int seconds,String message) throws InterruptedException {
        long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(seconds);
        while(!done.getAsBoolean()) {if(System.nanoTime()>=deadline)throw new AssertionError(message);Thread.sleep(50);}
    }
    private static void restore(String key,String old) {if(old==null)System.clearProperty(key);else System.setProperty(key,old);}
    private static void require(boolean condition,String message) {if(!condition)throw new AssertionError(message);}
}
