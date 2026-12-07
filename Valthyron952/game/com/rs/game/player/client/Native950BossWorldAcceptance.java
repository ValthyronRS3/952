package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Cache-backed world foundation checks; encrypted hook coverage remains in BossSeamAcceptance. */
public final class Native950BossWorldAcceptance {
    private static int checks;
    public static void main(String[] args) throws Exception {
        try {
            if(args.length!=1)throw new IllegalArgumentException("950 cache directory required");
            System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950World world=Native950World.getInstance();world.manualTicksForTest(true);
            world.execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);
            System.out.println("PASS Native950BossWorldAcceptance: "+checks+" cache/state checks: verified standing identities, order-independent remapped placements, registry-generation invalidation, pinned arena replacement/expiry/close/deferred cancellation, region-loaded footprint and quest identities.");
            System.exit(0);
        }catch(Throwable failure){failure.printStackTrace();System.exit(1);}
    }
    private static void check(boolean condition,String what){checks++;if(!condition)throw new AssertionError(what);}
    private static boolean contains(List<Native950PlacedCreatureIndex.Placement> rows,int id,int x,int y){
        for(Native950PlacedCreatureIndex.Placement row:rows)if(row.npcId==id&&row.x==x&&row.y==y&&row.plane==0)return true;
        return false;
    }
    private static void run(){
        NPCSpawnsDataParser.init();
        Native950BSysStanding standing=new Native950BSysStanding();standing.verifyCacheBindings();
        List<Native950PlacedCreatureIndex.Placement> original=Native950PlacedCreatureIndex.placements();
        // NPCSPAWNS merge: the Lumbridge 910 lamb row (3205,3263) was replaced by the wiki pin in Fred's pen; use the other remapped Li'l lamb row.
        check(contains(original,32642,2931,3319),"Li'l lamb remap included even before spawn initialization");
        for(Native950BossStanding.Row row:standing.standing())check(!contains(original,row.npcId,row.x,row.y),"suppressed "+row);
        check(contains(original,26435,5665,2340),"authentic Anachronia Corbicula rex kept");
        Native950BossModule module=new Native950BossModule(){
            public String key(){return "test:placement-generation";}
            public List<Native950BossStanding.Row> standing(){return Collections.singletonList(new Native950BossStanding.Row(32642,2931,3319,0,Native950BossStanding.Action.SUPPRESS,key(),"test generation"));}
        };
        Native950BossRegistry.registerTestModule(module);
        check(!contains(Native950PlacedCreatureIndex.placements(),32642,2931,3319),"new registry generation rebuilds suppression");
        Native950BossRegistry.unregisterTestModule(module);
        check(contains(Native950PlacedCreatureIndex.placements(),32642,2931,3319),"unregister restores placement");
        Native950BossQuestGates.verify();check(Native950BossQuestGates.mode(4)==Native950BossQuestGates.Mode.ENFORCED,"native Dragon Slayer enforced");
        Native950BossModule objectOwner=new Native950BossModule(){public String key(){return "test-boss-world";}};
        Native950BossAreas.Area arena=Native950BossAreas.rect(3230,3219,3232,3221,0);
        Native950BossBattle battle=Native950BossBattle.open(objectOwner,null,null,arena,Native950BossRandom.seeded(1));
        WorldTile tile=new WorldTile(3231,3220,0);World.getRegion(tile.getRegionId(),true);
        WorldObject mapObject=World.getObjectWithSlot(tile,2);
        check(mapObject!=null&&mapObject.getId()==36749,"pinned map statue present");
        try {
            try {battle.placeObject(36749,10,0,new WorldTile(3233,3220,0),0);throw new AssertionError("out-of-arena object accepted");}
            catch(IllegalArgumentException expected){check(expected.getMessage().contains("outside its live battle"),"out-of-arena anchor refused");}
            Native950BossObjects.Handle first=battle.placeObject(36749,10,0,tile,2);
            check(first.live(),"placed owned object live");
            first.replace(45283);check(first.live()&&first.object().getId()==45283,"pinned replacement owns same slot");
            long saved=World.currentTime;
            try {World.currentTime=saved+1;battle.runCombatStep();check(first.live(),"not expired before deadline");World.currentTime=saved+2;battle.runCombatStep();check(!first.live(),"expires exactly on deadline");}
            finally{World.currentTime=saved;}
            check(World.getObjectWithSlot(tile,2)==mapObject,"expiry restores original map object");
            Native950BossObjects.Handle close=battle.placeObject(36749,10,0,tile,0);
            check(close.live(),"indefinite object live before battle close");battle.close();
            check(!close.live()&&World.getObjectWithSlot(tile,2)==mapObject,"close restores map and handle dead");
        }finally{battle.close();}
        Native950BossBattle cancelled=Native950BossBattle.open(objectOwner,null,null,arena,Native950BossRandom.seeded(1));
        Native950BossBattle.beginPass();
        try {
            Native950BossObjects.Handle pending=cancelled.placeObject(36749,10,0,tile,0);check(!pending.live(),"deferred object not published during pass");cancelled.close();
        }finally{Native950BossBattle.endPass();cancelled.close();}
        check(World.getObjectWithSlot(tile,2)==mapObject,"close before deferred install does not leak object");
        WorldTile free=new WorldTile(3222,3218,0);check(Native950BossAreas.floorFree(free,1),"known free footprint loads region");
    }
}
