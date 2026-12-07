package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Real950 asset/scene and native entity lifecycle acceptance, without a live account or client. */
public final class Native950DungeoneeringAcceptance {
    private Native950DungeoneeringAcceptance() { }
    public static void main(String[] args) throws Exception {System.setProperty("native950.dungeoneering.chambers","true"); /* big8: the reserved-chamber fixture; play uses generated floors */ 
        require(args.length >= 1,"Provide the selected950 flat cache path (and optionally a data root)");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        // Optional second argument: the data root whose npcs/*.json to read. The default is whatever
        // -Dvalthyron952.data names, so this program passes against the installed tree and against
        // this branch's own data/ (which carries the wiki-cited Daemonheim combat rows).
        if (args.length >= 2) com.rs.utils.DataPaths.install(Paths.get(args[1]));
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init(); NPCStatsDataParser.init();
        Native950Dungeoneering.verifyCacheBindings();
        verifyFloorTable();
        verifyMonsterTable();
        verifyRewardMath();
        verifySceneAreas();
        Native950World.getInstance().execute(() -> { verifyResourceDungeonPlacements(); run(); return null; }).get(90,TimeUnit.SECONDS);
        System.out.println("PASS: actual950 ring/entrance/exit pins, sixty-floor table, Daemonheim guardian ladder, wiki floor XP/token math, all four room footprints, registered native guardians, solo ownership, credited objectives, exactly-once completion, floor buffs, death penalty, resource dungeons, save round-trip, abort/death/logout cleanup.");
        System.out.println("LIMIT: death notifications are injected after native HP/death-state commit; this does not prove live client controls, rendering, or combat RNG.");
    }

    /** Sixty floors, six themes, level = 2*floor-1, F2P cap at floor 35 (Dungeoneering floors). */
    static void verifyFloorTable() {
        List<Native950DungeoneeringData.Floor> floors = Native950DungeoneeringData.floors();
        require(floors.size() == 60,"Floor table must hold sixty floors");
        require(Native950DungeoneeringData.themeCount() == 6,"Six Daemonheim themes are documented");
        int members = 0;
        for (Native950DungeoneeringData.Floor f : floors) {
            require(f.levelRequired == f.floor * 2 - 1,"Floor " + f.floor + " level gate must be 2*floor-1");
            require(f.levelRequired == Native950DungeoneeringRewards.levelForFloor(f.floor),"Reward table disagrees with the floor table");
            if (f.members) members++;
        }
        require(members == 25,"Floors 36-60 are the members-only Occult and Warped themes");
        require("Frozen".equals(Native950DungeoneeringData.floor(1).theme)
                && "Frozen".equals(Native950DungeoneeringData.floor(11).theme)
                && "Abandoned 1".equals(Native950DungeoneeringData.floor(12).theme)
                && "Furnished".equals(Native950DungeoneeringData.floor(18).theme)
                && "Abandoned 2".equals(Native950DungeoneeringData.floor(30).theme)
                && "Occult".equals(Native950DungeoneeringData.floor(36).theme)
                && "Warped".equals(Native950DungeoneeringData.floor(48).theme),"Theme band edges do not match the wiki");
        require(Native950DungeoneeringData.floor(11).themeTokens == 15000
                && Native950DungeoneeringData.floor(17).themeTokens == 30000
                && Native950DungeoneeringData.floor(29).themeTokens == 45000
                && Native950DungeoneeringData.floor(35).themeTokens == 60000
                && Native950DungeoneeringData.floor(47).themeTokens == 75000
                && Native950DungeoneeringData.floor(60).themeTokens == 90000,"Theme completion token bonuses do not match the wiki");
        System.out.println("PASS: sixty floors, six themes, level=2*floor-1, published theme token bonuses.");
    }

    /** Every Daemonheim guardian id decodes, is pinned, matches its authored combat row and is melee. */
    static void verifyMonsterTable() {
        List<Native950DungeoneeringData.Monster> monsters = Native950DungeoneeringData.monsters();
        require(monsters.size() >= 37,"Expected the four melee Daemonheim families");
        int admitted = 0;
        StringBuilder refused = new StringBuilder();
        for (Native950DungeoneeringData.Monster m : monsters) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(m.npcId);
            require(d != null && m.name.equals(d.name),"NPC " + m.npcId + " is not " + m.name + " in this cache");
            require(d.combatLevel == m.combatLevel,"NPC " + m.npcId + " combat level " + d.combatLevel + " != table " + m.combatLevel);
            require(d.size == m.size,"NPC " + m.npcId + " size mismatch");
            require(Native950DungeoneeringData.pin("npc",m.npcId),"NPC " + m.npcId + " is not pinned");
            Native950NpcCombatCatalog.Resolution r = Native950NpcCombatCatalog.inspectRunningCache(m.npcId);
            if (r.profile != null) admitted++;
            else refused.append(' ').append(m.npcId).append('(').append(r.reason).append(')');
        }
        // Every floor must resolve a usable guardian, whichever data root supplied the combat rows.
        int previous = 0;
        for (int floor = 1; floor <= 60; floor++) {
            Native950DungeoneeringData.Monster m = Native950Dungeoneering.guardianFor(floor);
            require(m != null,"Floor " + floor + " resolves no admissible guardian");
            require(m.onTheme(Native950DungeoneeringData.floor(floor).themeIndex),"Floor " + floor + " guardian is off-theme");
            require(m.combatLevel >= previous,"Guardian combat level fell between floors at " + floor);
            require(Native950NpcCombatCatalog.fromRunningCache(m.npcId) != null,"Floor " + floor + " guardian is not melee-admitted");
            previous = m.combatLevel;
        }
        require(NPCDefinitions.getNPCDefinitions(Native950Dungeoneering.guardianId(1)).combatLevel
                < NPCDefinitions.getNPCDefinitions(Native950Dungeoneering.guardianId(60)).combatLevel,
                "The guardian ladder must rise with the floor");
        System.out.println("PASS: " + monsters.size() + " Daemonheim guardians decode against the cache, are pinned, and every one of the sixty floors resolves a melee-admitted guardian that never weakens.");
        if (admitted == monsters.size())
            System.out.println("PASS: this data root authors a melee combat row for all " + monsters.size() + " Daemonheim guardian versions.");
        else
            System.out.println("LIMIT: this data root authors combat rows for " + admitted + "/" + monsters.size()
                    + " guardian versions; the floor ladder fell back to the strongest admitted version. Refused:" + refused);
    }

    /** The published Level-XP rows, the 20% token rule and the complexity/death penalties. */
    static void verifyRewardMath() {
        // Rows of the published Level XP table on Dungeoneering#Ending a dungeon (all 120 of its rows were
        // re-derived against ceil(60*e^(0.05*level)) during verification; these 21 are asserted here).
        int[][] published = {{1,64},{2,67},{3,70},{4,74},{5,78},{10,99},{20,164},{30,269},{31,283},
                {40,444},{50,731},{60,1206},{61,1267},{70,1987},{80,3276},{90,5402},{91,5678},
                {99,8471},{100,8905},{110,14682},{120,24206}};
        for (int[] row : published)
            require(Native950DungeoneeringRewards.levelXp(row[0]) == row[1],
                    "Level-XP curve wrong at level " + row[0] + ": " + Native950DungeoneeringRewards.levelXp(row[0]) + " != " + row[1]);
        require(Native950DungeoneeringRewards.floorXp(35) == 3500,"Floor XP must be floor*100");
        require(Native950DungeoneeringRewards.baseXp(1,1) == 164,"Floor 1 at level 1 base XP");
        require(Native950DungeoneeringRewards.complexityFactor(Native950DungeoneeringRewards.COMPLEXITY_LOW) == 0.25,"Low complexity is -75%");
        require(Native950DungeoneeringRewards.complexityFactor(Native950DungeoneeringRewards.COMPLEXITY_HIGH) == 1.0,"High complexity is unmodified");
        require(Math.abs(Native950DungeoneeringRewards.deathFactor(4) - 0.76) < 1e-9,"Four deaths are -24%");
        require(Native950DungeoneeringRewards.deathFactor(9) == Native950DungeoneeringRewards.deathFactor(4),"At most four deaths count");
        // Original950 scripts3267/3276 apply complexity then deaths; the main Wiki summed algebra conflicts.
        // Low plus four deaths therefore leaves 0.25 * 0.76 = 19%.
        require(Math.abs(Native950DungeoneeringRewards.penaltyFactor(Native950DungeoneeringRewards.COMPLEXITY_LOW,4) - 0.19) < 1e-9,
                "Low complexity with four deaths must leave 19%, got " + Native950DungeoneeringRewards.penaltyFactor(Native950DungeoneeringRewards.COMPLEXITY_LOW,4));
        require(Math.abs(Native950DungeoneeringRewards.penaltyFactor(Native950DungeoneeringRewards.COMPLEXITY_LOW,0) - 0.25) < 1e-9,"Low complexity alone is -75%");
        require(Math.abs(Native950DungeoneeringRewards.penaltyFactor(Native950DungeoneeringRewards.COMPLEXITY_HIGH,4) - 0.76) < 1e-9,"Four deaths alone are -24%");
        require(Native950DungeoneeringRewards.tokens(1000) == 200 && Native950DungeoneeringRewards.tokens(999) == 199,"Tokens are floor(20% of XP)");
        int clean = Native950DungeoneeringRewards.finalXp(1,1,Native950DungeoneeringRewards.SMALL,
                Native950DungeoneeringRewards.COMPLEXITY_LOW,0,0,0,3,3,0);
        require(clean == 75,"Floor 1, level 1, small, low complexity, all mobs must pay 75 XP, got " + clean);
        require(Native950DungeoneeringRewards.tokens(clean) == 15,"That floor must pay 15 tokens");
        // base 164 x (1 + 0.00 size + 0.75 solo difficulty + 0.10 mobs) = 303.4 at high complexity.
        int high = Native950DungeoneeringRewards.finalXp(1,1,Native950DungeoneeringRewards.SMALL,
                Native950DungeoneeringRewards.COMPLEXITY_HIGH,0,0,0,3,3,0);
        require(high == 303,"Floor 1, level 1, small, high complexity must pay 303 XP, got " + high);
        require(clean == (int) Math.floor(164 * 1.85 * 0.25),"Low complexity must be a quarter before flooring");
        int large = Native950DungeoneeringRewards.finalXp(1,1,Native950DungeoneeringRewards.LARGE,
                Native950DungeoneeringRewards.COMPLEXITY_HIGH,0,0,0,9,9,0);
        // 164 x (1 + 5.00 size + 3.00 solo difficulty + 0.30 mobs) = 164 x 9.30 = 1525.2
        require(large == 1525,"A large floor must add +500% size and +300% solo difficulty, got " + large);
        int boosted = Native950DungeoneeringRewards.finalXp(1,1,Native950DungeoneeringRewards.LARGE,
                Native950DungeoneeringRewards.COMPLEXITY_HIGH,0,0,0,9,9,99);
        require(boosted == Native950DungeoneeringRewards.finalXp(1,1,Native950DungeoneeringRewards.LARGE,
                Native950DungeoneeringRewards.COMPLEXITY_HIGH,0,0,0,9,9,12),"Floor XP Boost must cap at +300%");
        System.out.println("PASS: 21/21 sampled published Level-XP rows, floor*100 base, 20% tokens, and successive -75% complexity / -6%-per-death penalties.");
    }

    /** Verify source membership, not merely collision: all sixteen room chunks require area115. */
    static void verifySceneAreas() {
        Native950MapAreas.verify();
        for (int y : Native950Dungeoneering.ROOM_Y) for (int dx : new int[]{0,8}) for (int dy : new int[]{0,8}) {
            int x = 112 + dx, chunkY = y + dy;
            require(Native950MapAreas.resolvedAreaType(x, chunkY) == 115,
                    "Frozen room chunk lacks actual950 area115 membership: " + x + "," + chunkY);
            require(Native950MapAreas.areaTypeFor(x, chunkY, 0) == 115,
                    "Scene rebuild would use the mainland fallback for a frozen room");
        }
        System.out.println("PASS: all16 frozen room chunks resolve area115; index23/3 membership and config2/83 area identities match the selected950 cache.");
    }

    /** Every resource dungeon row must name a real "Mysterious entrance" standing at that exact tile. */
    static void verifyResourceDungeonPlacements() {
        List<Native950DungeoneeringData.ResourceDungeon> all = Native950DungeoneeringData.resourceDungeons();
        require(all.size() == 19,"Nineteen resource dungeons award one-time experience");
        long total = 0; int previousLevel = 0;
        for (Native950DungeoneeringData.ResourceDungeon d : all) {
            require(d.levelRequired > previousLevel,"Resource dungeons must be listed in level order");
            previousLevel = d.levelRequired;
            total += d.oneTimeXp;
            ObjectDefinitions definition = ObjectDefinitions.getObjectDefinitions(d.objectId);
            require(definition != null && "Mysterious entrance".equals(definition.name),
                    "Object " + d.objectId + " is not a Mysterious entrance");
            require(definition.options != null && "Enter".equals(definition.options[0]),
                    "Object " + d.objectId + " has no Enter option");
            require(Native950DungeoneeringData.pin("object",d.objectId),"Resource dungeon object " + d.objectId + " is not pinned");
            World.getRegion(new WorldTile(d.x,d.y,d.plane).getRegionId(),true);
            WorldObject[] placed = World.getRegion(new WorldTile(d.x,d.y,d.plane).getRegionId())
                    .getAllObjects(d.plane,d.x & 63,d.y & 63);
            boolean found = false;
            if (placed != null) for (WorldObject o : placed) if (o != null && o.getId() == d.objectId) found = true;
            require(found,"No " + d.name + " entrance stands at " + d.x + "," + d.y + "," + d.plane);
            require(Native950Dungeoneering.handlesObject(new WorldObject(d.objectId,10,0,d.x,d.y,d.plane),1),
                    "Resource dungeon entrance is not routed");
            require(!Native950Dungeoneering.handlesObject(new WorldObject(d.objectId,10,0,d.x + 5,d.y,d.plane),1),
                    "Resource dungeon route accepted a foreign placement of the same object");
        }
        require(total == 282600,"Resource dungeon XP must total the published 282,600, got " + total);
        System.out.println("PASS: 19 resource dungeon entrances stand at their pinned tiles and total the published 282,600 XP.");
    }

    private static void run() {
        require(World.getNPCs().isEmpty() && World.getPlayers().isEmpty(),"Disposable empty world required");
        for (int i = 0; i < 4; i++) Native950Dungeoneering.verifyRoom(i,2);
        for (WorldTile tile : new WorldTile[]{Native950Dungeoneering.outside(),Native950Dungeoneering.ringDestination()}) {
            World.getRegion(tile.getRegionId(),true);
            require(World.isFloorFree(tile.getPlane(),tile.getX(),tile.getY(),1),"Outside arrival is blocked");
        }
        EmbeddedChannel channel = new EmbeddedChannel(), otherChannel = new EmbeddedChannel();
        Player p = Player.createNative950("dungprobe",Native950Dungeoneering.outside(),channel);
        Player other = Player.createNative950("dungother",Native950Dungeoneering.outside(),otherChannel);
        Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread());
        try {
            p.setActive(true); other.setActive(true);
            World.addNative950Player(p,1); World.updateEntityRegion(p); World.addNative950Player(other,2); World.updateEntityRegion(other);
            combat.attach(p); combat.attach(other);
            // Match native admission's container boundary; Player.createNative950 alone does not
            // attach it. Entry now transactionally installs the saved (possibly empty) loadout.
            Native950ItemCatalog catalog = new Native950ItemCatalog(java.util.Collections.emptyList()).withLegacyDrops();
            Native950Skilling.attach(p,new Native950Containers(p,catalog));
            Native950Skilling.attach(other,new Native950Containers(other,catalog));
            checkSelectionGates(p);
            checkResourceDungeons(p);
            double before = p.getSkills().getXp(Skills.DUNGEONEERING);
            int guardianId = Native950Dungeoneering.guardianId(1);
            String first = Native950Dungeoneering.start(p);
            require(Native950Dungeoneering.interrupted(p),"Start did not admit a room: "+first);
            require(first.contains("Frozen") && first.contains("low complexity"),"Start did not report floor and complexity: "+first);
            p.setLocation(Native950Dungeoneering.entry(0)); p.resetWalkSteps();
            List<NPC> guardians = new ArrayList<>();
            for (NPC n : World.getNPCs()) if (n.getId() == guardianId) guardians.add(n);
            require(guardians.size()==3,"Expected three native floor-1 guardians of id "+guardianId);
            for (NPC n : guardians) {
                require(combat.supports(n),"Native combat did not register guardian");
                require(Native950Dungeoneering.attackRefusal(other,n)!=null,"Other player can claim solo guardian");
                require(Native950Dungeoneering.attackRefusal(p,n)==null,"Owner cannot fight guardian");
                Native950Dungeoneering.onNpcDeath(p,n);
                require(Native950Dungeoneering.state(p).claim()==null,"Living guardian awarded completion");
                n.setHitpoints(0); n.setNative950DeathVisible(true);
                Native950Dungeoneering.onNpcDeath(other,n); Native950Dungeoneering.onNpcDeath(p,n); Native950Dungeoneering.onNpcDeath(p,n);
            }
            bossGateFixture(p);
            p.setLocation(113,4994,0);
            WorldObject exit=World.getRegion(p.getRegionId()).getObjectWithType(0,112&63,4994&63,10);
            require(Native950Dungeoneering.object(p,exit,1),"Actual dungeon exit was not routed");
            require(Native950Dungeoneering.completed(p)==1 && Native950Dungeoneering.tokens(p)==15,
                    "Floor-1 completion must pay 15 tokens (20% of the 75 base XP), got "+Native950Dungeoneering.tokens(p));
            require(p.getSkills().getXp(Skills.DUNGEONEERING)>before,"Completion awarded no XP");
            require(Native950Dungeoneering.progress(p).highestUnlocked()==2,"Completing floor 1 must unlock floor 2");
            require(Native950Dungeoneering.progress(p).highComplexityUnlocked(),"One completion must unlock high complexity");
            double after=p.getSkills().getXp(Skills.DUNGEONEERING);
            Native950Dungeoneering.object(p,exit,1);
            require(Native950Dungeoneering.tokens(p)==15 && p.getSkills().getXp(Skills.DUNGEONEERING)==after,"Exit replay duplicated reward");
            require(World.getNPCs().isEmpty(),"Completion leaked guardians");
            checkSizesAndBuffs(p);
            checkDeathPenalty(p);
            checkSaveRoundTrip(p);
            p.setLocation(Native950Dungeoneering.outside());
            Native950Dungeoneering.start(p); require(!World.getNPCs().isEmpty(),"Repeat run failed");
            Native950Dungeoneering.onLogout(p); require(!Native950Dungeoneering.interrupted(p),"Logout retained room claim");
            require(Native950Dungeoneering.outside().matches(p),"Logout saved an abandoned chamber position");
            require(World.getNPCs().isEmpty(),"Logout leaked guardians");
        } finally {
            Native950Dungeoneering.onLogout(p); Native950Dungeoneering.onLogout(other);
            combat.detach(p); combat.detach(other); combat.clear();
            Native950Skilling.detach(p); Native950Skilling.detach(other);
            World.removeNative950Player(p); World.removeNative950Player(other);
            channel.finishAndReleaseAll(); otherChannel.finishAndReleaseAll();
        }
    }

    /** Level gate, unlock-in-order and the high-complexity gate all refuse before anything is spawned. */
    private static void checkSelectionGates(Player p) {
        p.setLocation(Native950Dungeoneering.outside());
        require(Native950Dungeoneering.start(p,2,Native950DungeoneeringRewards.COMPLEXITY_LOW,0)
                .contains("level 3"),"Floor 2 must be refused below Dungeoneering level 3");
        require(Native950Dungeoneering.start(p,0,Native950DungeoneeringRewards.COMPLEXITY_LOW,0)
                .contains("not a Daemonheim floor"),"Floor 0 must be refused");
        require(Native950Dungeoneering.start(p,61,Native950DungeoneeringRewards.COMPLEXITY_LOW,0)
                .contains("not a Daemonheim floor"),"Floor 61 must be refused");
        require(Native950Dungeoneering.start(p,1,Native950DungeoneeringRewards.COMPLEXITY_HIGH,0)
                .contains("high complexity"),"High complexity must be refused before the first completion");
        setLevel(p,120);
        require(Native950Dungeoneering.start(p,2,Native950DungeoneeringRewards.COMPLEXITY_LOW,0)
                .contains("complete floor 1"),"Floor 2 must be refused until floor 1 is completed");
        require(Native950Dungeoneering.start(p,1,Native950DungeoneeringRewards.COMPLEXITY_LOW,Native950DungeoneeringRewards.MEDIUM)
                .contains("high complexity"),"A medium low-complexity floor must be refused");
        require(Native950Dungeoneering.start(p,1,Native950DungeoneeringRewards.COMPLEXITY_LOW,Native950DungeoneeringRewards.LARGE)
                .contains("high complexity"),"A large low-complexity floor must be refused");
        setLevel(p,1);
        require(!Native950Dungeoneering.interrupted(p) && World.getNPCs().isEmpty(),"A refused selection reserved a chamber");
        System.out.println("PASS: level gate, unlock-in-order, floor bounds, the high-complexity gate and the medium/large high-complexity rule refuse without reserving a chamber.");
    }

    /** One-time resource dungeon experience: level-gated, paid once, and surviving a save round-trip. */
    private static void checkResourceDungeons(Player p) {
        List<Native950DungeoneeringData.ResourceDungeon> all = Native950DungeoneeringData.resourceDungeons();
        Native950DungeoneeringData.ResourceDungeon first = all.get(0);
        setLevel(p,first.levelRequired - 1);
        double before = p.getSkills().getXp(Skills.DUNGEONEERING);
        require(Native950Dungeoneering.enterResourceDungeon(p,0).contains("level " + first.levelRequired),
                "Resource dungeon must refuse below its level");
        require(p.getSkills().getXp(Skills.DUNGEONEERING) == before,"Refused resource dungeon paid experience");
        require(!Native950Dungeoneering.progress(p).resourceDungeonClaimed(0),"Refused resource dungeon was marked claimed");
        setLevel(p,first.levelRequired);
        Native950DgResourceDungeons.Row row=Native950DgResourceDungeons.rows().get(0);
        WorldTile approach=Native950DgResourceDungeons.landing(row.outside),arrival=Native950DgResourceDungeons.landing(row.inside);
        p.setNextWorldTile(null);p.resetWalkSteps();p.setLocation(approach);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();
        double entryXp=p.getSkills().getXp(Skills.DUNGEONEERING);
        require(Native950Dungeoneering.enterResourceDungeon(p,0)==null&&p.getNextWorldTile()!=null,"Resource entrance did not queue real travel");
        require(!Native950Dungeoneering.progress(p).resourceDungeonClaimed(0)&&p.getSkills().getXp(Skills.DUNGEONEERING)==entryXp,"Resource click granted XP before arrival");
        p.processEntityUpdate();Native950DgResourceDungeons.tick(p);
        require(arrival.matches(p)&&p.getSkills().getXp(Skills.DUNGEONEERING)>=entryXp+first.oneTimeXp,"Resource entry did not arrive and pay its reward");
        double paid=p.getSkills().getXp(Skills.DUNGEONEERING);
        p.setNextWorldTile(null);p.resetWalkSteps();p.setLocation(approach);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();
        require(Native950Dungeoneering.enterResourceDungeon(p,0)==null,"Repeat entry must still travel");p.processEntityUpdate();Native950DgResourceDungeons.tick(p);
        require(arrival.matches(p)&&p.getSkills().getXp(Skills.DUNGEONEERING)==paid,"Repeat resource entry paid twice");
        require(Native950Dungeoneering.enterResourceDungeon(p,all.size()).contains("nowhere"),"Out-of-range index was accepted");
        p.setNextWorldTile(null);p.resetWalkSteps();p.setLocation(Native950Dungeoneering.outside());World.updateEntityRegion(p);
        int[] snapshot = Native950Dungeoneering.progressSnapshot(p);
        Native950DungeoneeringProgress restored = new Native950DungeoneeringProgress();
        restored.restore(snapshot);
        require(restored.resourceDungeonClaimed(0) && !restored.resourceDungeonClaimed(1),"Resource dungeon mask did not round-trip");
        setLevel(p,1);
        p.getSkills().setXpWithoutRefresh(Skills.DUNGEONEERING,0);
        System.out.println("PASS: resource dungeon entry is level-gated, paid exactly once, and survives a snapshot round-trip.");
    }

    /** Guardian/math fixture only; real boss entry/death/exit is exercised by Native950DgBossAcceptance. */
    static void bossGateFixture(Player p) {
        require(Native950Dungeoneering.state(p).claim()==null,"Guardians alone must not pay floor rewards");
        Native950Dungeoneering.run(p).bossDefeated=true;
    }

    /** Medium and large floors spawn six and nine guardians in waves, and the buff cycle advances. */
    private static void checkSizesAndBuffs(Player p) {
        setLevel(p,120);
        Native950DungeoneeringProgress progress = Native950Dungeoneering.progress(p);
        int[] expectedBuffs = new int[Native950DungeoneeringProgress.BUFF_COUNT];
        for (int i = 0; i < 5; i++) {
            int floor = progress.highestUnlocked();
            int size = i % 3;
            p.setLocation(Native950Dungeoneering.outside());
            String message = Native950Dungeoneering.start(p,floor,Native950DungeoneeringRewards.COMPLEXITY_HIGH,size);
            require(Native950Dungeoneering.interrupted(p),"Sized run refused: " + message);
            require(Native950Dungeoneering.run(p).targets.size() == 3,"Every wave spawns exactly three guardians");
            Native950Dungeoneering.Run run = Native950Dungeoneering.run(p);
            require(run.objectives.total == Native950Dungeoneering.objectivesFor(size),
                    "Size " + size + " must set " + Native950Dungeoneering.objectivesFor(size) + " objectives");
            p.setLocation(Native950Dungeoneering.entry(run.room)); p.resetWalkSteps();
            clearRun(p,run); bossGateFixture(p);
            p.setLocation(113,Native950Dungeoneering.ROOM_Y[run.room]+2,0);
            WorldObject exit = World.getRegion(p.getRegionId()).getObjectWithType(0,112&63,(Native950Dungeoneering.ROOM_Y[run.room]+2)&63,10);
            int slot = i % Native950DungeoneeringProgress.BUFF_COUNT;
            expectedBuffs[slot]++;
            Native950Dungeoneering.object(p,exit,1);
            require(progress.highestUnlocked() == floor + 1,"Completing floor " + floor + " must unlock the next floor");
        }
        require(progress.currentProgress() == 5,"Five completed floors must leave five ticks");
        require(progress.buffStacks(Native950DungeoneeringProgress.BUFF_LARGE_FLOOR_XP) == 1,
                "The fifth floor completed must award the Large Floor XP Boost");
        require(progress.largeFloorXpStacks() == 1,"Large Floor XP Boost must be one stack after five floors");
        for (int slot = 0; slot < Native950DungeoneeringProgress.BUFF_COUNT; slot++)
            require(progress.buffStacks(slot) == expectedBuffs[slot],"Buff cycle order is wrong at slot " + slot);
        System.out.println("PASS: small/medium/large objective counts, unlock-in-order and the five-buff cycle (Large Floor XP Boost on the fifth floor).");
    }

    /** A death applies the earned mitigation and returns the player to the chamber; it never voids the run. */
    private static void checkDeathPenalty(Player p) {
        setLevel(p,120);
        int floor = 1;
        p.setLocation(Native950Dungeoneering.outside());
        String message = Native950Dungeoneering.start(p,floor,Native950DungeoneeringRewards.COMPLEXITY_HIGH,Native950DungeoneeringRewards.SMALL);
        require(Native950Dungeoneering.interrupted(p),"Death-penalty run refused: " + message);
        Native950Dungeoneering.Run run = Native950Dungeoneering.run(p);
        p.setLocation(Native950Dungeoneering.entry(run.room)); p.resetWalkSteps();
        int clean = run.previewXp();
        Native950Dungeoneering.onPlayerDeath(p);
        require(Native950Dungeoneering.run(p) == run,"A death must not void the run");
        require(run.deaths == 1,"The death was not counted");
        require(!World.getNPCs().isEmpty(),"A death must not despawn the guardians");
        Native950Dungeoneering.onPlayerDeath(p);
        require(run.deaths == 1,"A repeated death notification counted twice inside the grace window");
        p.setLocation(Native950Dungeoneering.outside()); p.setNextWorldTile(null);
        Native950Dungeoneering.tick(p);
        require(Native950Dungeoneering.entry(run.room).matches(p.getNextWorldTile()),"The tick did not return the player to the chamber");
        p.setLocation(Native950Dungeoneering.entry(run.room)); p.setNextWorldTile(null); p.resetWalkSteps();
        clearRun(p,run); bossGateFixture(p);
        p.setLocation(113,Native950Dungeoneering.ROOM_Y[run.room]+2,0);
        WorldObject exit = World.getRegion(p.getRegionId()).getObjectWithType(0,112&63,(Native950Dungeoneering.ROOM_Y[run.room]+2)&63,10);
        int expected = Native950DungeoneeringRewards.finalXp(run.floor,120,run.size,run.complexity,1,
                0,0,run.objectives.total,run.objectives.total,run.floorXpStacks,1,1,run.deathReductionStacks);
        require(run.finalXp() == expected,"The run's reward did not apply the death penalty");
        require(expected < clean,"One death must reduce the floor reward");
        require(run.deathReductionStacks == 1,"Earlier completed floors must supply the earned mitigation snapshot");
        require(Math.abs((double) expected / clean - 0.95) < 0.002,
                "One death with one earned mitigation stack must cost about 5%: " + expected + " of a clean " + clean);
        int tokensBefore = Native950Dungeoneering.tokens(p);
        Native950Dungeoneering.object(p,exit,1);
        require(Native950Dungeoneering.tokens(p) - tokensBefore == Native950DungeoneeringRewards.tokens(expected),
                "The exit did not pay 20% of the death-penalised floor experience");
        System.out.println("PASS: a death costs 5% after earned mitigation (" + expected + " of a clean " + clean
                + "), keeps the guardians and returns the owner to the chamber.");
    }

    /** The schema-5 blob round-trips, and a corrupt Dungeoneering block is rejected, not clamped. */
    private static void checkSaveRoundTrip(Player p) {
        Native950SkillProgress captured = Native950SkillProgress.capture(p);
        byte[] encoded = captured.encode();
        try {
            Native950SkillProgress decoded = Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(encoded)));
            require(decoded.equals(captured),"Schema-5 Dungeoneering block did not round-trip");
            require(Arrays.equals(decoded.dungeon(),Native950Dungeoneering.progressSnapshot(p)),"Decoded Dungeoneering snapshot differs");
        } catch (Exception failure) { throw new AssertionError("Schema-5 decode failed: " + failure); }
        int[] corrupt = Native950Dungeoneering.progressSnapshot(p).clone();
        corrupt[0] = 61;
        boolean rejected = false;
        try { Native950DungeoneeringProgress.validateSnapshot(corrupt); } catch (IllegalArgumentException expected) { rejected = true; }
        require(rejected,"A 61st floor must be rejected, not clamped");
        System.out.println("PASS: schema-5 Dungeoneering block round-trips and rejects out-of-range values.");
    }

    private static void clearRun(Player p, Native950Dungeoneering.Run run) {
        for (int guard = 0; guard < 40 && run.objectives.remaining() > 0; guard++) {
            for (NPC n : new ArrayList<>(run.targets.keySet())) {
                if (n.isDead()) continue;
                n.setHitpoints(0); n.setNative950DeathVisible(true);
                Native950Dungeoneering.onNpcDeath(p,n);
            }
            if (run.objectives.remaining() > 0) for (int t = 0; t < 12; t++) Native950Dungeoneering.tick(p);
        }
        require(run.objectives.remaining() == 0,"Could not clear every wave of the run");
    }
    private static void setLevel(Player p, int level) {
        p.getSkills().setXpWithoutRefresh(Skills.DUNGEONEERING,Skills.getXPForLevel(Skills.DUNGEONEERING,level));
        p.getSkills().setLevelWithoutRefresh(Skills.DUNGEONEERING,level);
    }
    private static void require(boolean condition,String message) { if (!condition) throw new AssertionError(message); }
}
