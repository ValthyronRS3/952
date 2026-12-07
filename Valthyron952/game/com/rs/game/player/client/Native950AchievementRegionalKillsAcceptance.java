package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Real catalogue profiles, damage, most-damage credit, ordinary death rewards and in-memory save/relogin.
 * Spawn/travel fixtures use existing population tiles; this is not an end-to-end traversal or rendering test.
 */
public final class Native950AchievementRegionalKillsAcceptance {
    private static int checks;
    private static final Native950MeleeCombat.Rolls ROLLS=new Native950MeleeCombat.Rolls(){
        public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}public double unit(){return .5;}
    };
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    private static void bindings(){
        int[][] rows={{464,15835},{661,15773},{662,15774},{696,15711},{697,15712},{705,15720},{717,15732},{724,15739},{744,15971},{773,16019}};
        for(int[] row:rows){
            Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(row[0]);
            check(d!=null&&d.visible()&&d.completion.size()==1,"Single real regional completion input "+row[0]);
            Native950AchievementDefinitions.Condition c=d.completion.get(0);
            check(c.kind==Native950AchievementDefinitions.Kind.VARBIT&&c.target==1&&c.ids.length==1&&c.ids[0]==row[1],"Exact paired-cache regional completion bit "+row[0]);
        }
    }
    private static boolean done(Player p,int task){Native950Achievements.refresh(p);return Native950Achievements.complete(p,task);}
    private static void levels(Player p){
        for(int skill=0;skill<p.getSkills().getLevels().length;skill++){
            p.getSkills().setXp(skill,Skills.getXPForLevel(skill,99));p.getSkills().set(skill,99);
        }
        p.setHitpoints(p.getMaxHitpoints());p.getEquipment().getItems().set(3,new Item(1381));
        p.getCombatDefinitions().setAutoRetaliate(false);
    }
    private static Native950MeleeCombat combat(Player p){Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),ROLLS);c.attach(p);return c;}
    private static NPC creature(Native950QuestTestFixture f,Native950MeleeCombat c,int id,int x,int y,int plane){
        Native950NpcCombatCatalog.Resolution r=Native950NpcCombatCatalog.inspectRunningCache(id);
        check(r.profile!=null,"Existing combat profile "+id+": "+r.reason);
        f.move(x,y,plane);
        // Some published NPC pins sit on collision. A free nearby tile is a fixture placement only;
        // no production placement, collision, combat admission or NPC statistics are overridden.
        WorldTile tile=null;
        for(int radius=0;radius<=10&&tile==null;radius++)for(int dx=-radius;dx<=radius&&tile==null;dx++)for(int dy=-radius;dy<=radius;dy++){
            if(Math.max(Math.abs(dx),Math.abs(dy))!=radius)continue;
            if(World.isFloorFree(plane,x+dx,y+dy,r.profile.size)){tile=new WorldTile(x+dx,y+dy,plane);break;}
        }
        check(tile!=null,"Real map has a legal creature footprint "+id+" at "+x+","+y);
        if(tile.getX()!=x||tile.getY()!=y)System.out.println("FIXTURE placement npc="+id+" pin="+x+","+y+" free="+tile.getX()+","+tile.getY());
        NPC n=NPC.createNative950(id,tile,r.profile.size);World.addNative950Npc(n);World.updateEntityRegion(n);c.register(n);
        check(c.fighters.containsKey(n),"Native combat admits real profile/footprint "+id);
        WorldTile beside=null;
        for(int dx=-1;dx<=r.profile.size&&beside==null;dx++)for(int dy=-1;dy<=r.profile.size;dy++){
            if(dx>=0&&dx<r.profile.size&&dy>=0&&dy<r.profile.size)continue;
            if(World.isFloorFree(plane,tile.getX()+dx,tile.getY()+dy,1)){beside=new WorldTile(tile.getX()+dx,tile.getY()+dy,plane);break;}
        }
        check(beside!=null,"Player can stand beside creature "+id);f.move(beside.getX(),beside.getY(),plane);c.attach(f.player);
        f.player.setNextWorldTile(null);f.player.resetMasks();return n;
    }
    private static void kill(Native950QuestTestFixture f,Native950MeleeCombat c,NPC n){
        String refusal=c.attack(f.player,n);check(refusal==null,"Actual attack admitted "+n.getId()+": "+refusal);
        int hp=n.getHitpoints();check(c.executionHit(f.player,n,hp)>0&&n.isDead(),"Actual damage commits a death "+n.getId());f.drain();
    }
    private static void remove(Native950MeleeCombat c,NPC n){c.clear();if(World.containsNPC(n))World.removeNative950Npc(n);}
    private static void single(int task,int id,int x,int y)throws Exception{
        single(task,id,x,y,0);
    }
    private static void single(int task,int id,int x,int y,int plane)throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture("region-kill",new WorldTile(x,y,plane));Native950MeleeCombat c=null;NPC n=null;
        try{
            levels(f.player);c=combat(f.player);n=creature(f,c,id,x,y,plane);
            check(!done(f.player,task),"Unearned regional task "+task);
            Native950AchievementRegionalKills.killed(f.player,n);check(!done(f.player,task),"Live target cannot award "+task);
            check(c.executionHit(f.player,n,1)==1&&!n.isDead(),"Nonlethal damage stays nonlethal "+task);
            check(!done(f.player,task),"Nonlethal hit cannot award "+task);
            kill(f,c,n);check(done(f.player,task),"Credited regional kill awards "+task);
            byte[] journal=Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG);
            c.npcDied(c.fighters.get(n),f.player);check(Arrays.equals(journal,Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG)),"Death replay is idempotent "+task);
            c.detach(f.player);remove(c,n);n=null;c=null;f=f.relog("region-reload");
            check(done(f.player,task),"Real save codec retains task "+task);
        }finally{if(c!=null){c.detach(f.player);if(n!=null)remove(c,n);else c.clear();}f.close();}
    }
    private static void refusedLocation(int task,int id,int plane)throws Exception{
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("wrong-place",new WorldTile(3217,3258,plane))){
            levels(f.player);Native950MeleeCombat c=combat(f.player);NPC n=creature(f,c,id,3218,3258,plane);
            try{kill(f,c,n);check(!done(f.player,task),"Wrong region/plane refuses task "+task);
                if(task==697)check(Native950AchievementRegionalKills.crabCount(f.player)==0,"Wrong-region crab never enters the private counter");
            }finally{c.detach(f.player);remove(c,n);}
        }
    }
    private static void speciesAndSlayer()throws Exception{
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("wrong-npc",new WorldTile(2990,3379,0))){
            levels(f.player);Native950MeleeCombat c=combat(f.player);NPC n=creature(f,c,133,2990,3379,0);
            try{kill(f,c,n);check(!done(f.player,661)&&done(f.player,705),"Wrong species in the park cannot count as a duck; adult black unicorn remains location-independent");}
            finally{c.detach(f.player);remove(c,n);}
        }
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("slayer-gate",new WorldTile(2794,9998,0))){
            levels(f.player);Native950MeleeCombat c=combat(f.player);NPC n=creature(f,c,1600,2794,9998,0);
            try{
                f.player.getSkills().setXp(Skills.SLAYER,Skills.getXPForLevel(Skills.SLAYER,9));f.player.getSkills().set(Skills.SLAYER,9);
                int hp=n.getHitpoints();check(c.attack(f.player,n)!=null,"Existing Slayer 10 attack requirement refuses level 9");
                check(n.getHitpoints()==hp&&!done(f.player,696),"Refused Slayer attack cannot award the diary");
                f.player.getSkills().setXp(Skills.SLAYER,Skills.getXPForLevel(Skills.SLAYER,10));f.player.getSkills().set(Skills.SLAYER,10);
                kill(f,c,n);check(done(f.player,696),"Existing Slayer gate permits the exact required level");
            }finally{c.detach(f.player);remove(c,n);}
        }
    }
    private static void crabs()throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture("crab-count",new WorldTile(2663,3716,0));Native950MeleeCombat c=null;NPC n=null;
        try{
            levels(f.player);Native950FeatureState.put(f.player,65000,new byte[]{4,8,15});
            for(int count=1;count<=6;count++){
                c=combat(f.player);n=creature(f,c,1265,2663,3716,0);kill(f,c,n);
                check(Native950AchievementRegionalKills.crabCount(f.player)==Math.min(5,count),"Each credited crab counts exactly once "+count);
                check(done(f.player,697)==(count>=5),"Five crab threshold "+count);
                c.npcDied(c.fighters.get(n),f.player);check(Native950AchievementRegionalKills.crabCount(f.player)==Math.min(5,count),"Replayed crab death never counts twice");
                c.detach(f.player);remove(c,n);c=null;n=null;
                if(count==3||count==5){f=f.relog("crab-reload");levels(f.player);check(Native950AchievementRegionalKills.crabCount(f.player)==count,"Partial/final crab count survives real save codec");}
            }
            check(Arrays.equals(new byte[]{4,8,15},Native950FeatureState.stored(f.player).get(65000)),"Kill journal preserves unrelated feature state");
        }finally{if(c!=null){c.detach(f.player);if(n!=null)remove(c,n);else c.clear();}f.close();}
    }
    private static void credit()throws Exception{
        try(Native950QuestTestFixture a=new Native950QuestTestFixture("kill-owner",new WorldTile(2708,3672,0),1);
            Native950QuestTestFixture b=new Native950QuestTestFixture("last-hitter",new WorldTile(2709,3672,0),2)){
            levels(a.player);levels(b.player);Native950MeleeCombat c=combat(a.player);c.attach(b.player);NPC n=creature(a,c,133,2708,3672,0);
            try{
                b.move(a.player.getX(),a.player.getY(),0);c.attach(b.player);a.player.setAtMultiArea(true);b.player.setAtMultiArea(true);n.setAtMultiArea(true);
                int hp=n.getHitpoints();check(c.executionHit(a.player,n,hp-1)==hp-1,"Most-damage player deals all but final HP");
                check(c.executionHit(b.player,n,1)==1&&n.isDead(),"Other player deals the last hit");
                check(done(a.player,705)&&!done(b.player,705),"Only authoritative most-damage recipient gets regional kill");
            }finally{c.detach(a.player);c.detach(b.player);remove(c,n);}
        }
    }
    private static void dagannoths()throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture("dag-count",new WorldTile(2499,10125,0));Native950MeleeCombat c=null;NPC n=null;
        try{
            levels(f.player);
            for(int count=1;count<=4;count++){
                c=combat(f.player);n=creature(f,c,2456,2499,10125,0);kill(f,c,n);
                check(Native950AchievementRegionalKills.count(f.player,717)==Math.min(3,count),"Each first-layer dagannoth counts once "+count);
                check(done(f.player,717)==(count>=3),"Three dagannoth threshold "+count);
                c.npcDied(c.fighters.get(n),f.player);check(Native950AchievementRegionalKills.count(f.player,717)==Math.min(3,count),"Replayed dagannoth death never counts twice");
                c.detach(f.player);remove(c,n);c=null;n=null;
                if(count==2||count==3){f=f.relog("dag-reload");levels(f.player);check(Native950AchievementRegionalKills.count(f.player,717)==count,"Partial/final dagannoth count survives real save codec");}
            }
            check(Native950AchievementRegionalKills.crabCount(f.player)==0,"Dagannoth counter never changes crab count");
        }finally{if(c!=null){c.detach(f.player);if(n!=null)remove(c,n);else c.clear();}f.close();}
        // Same NPC identity in an actual deeper Waterbirth floor must not enter the first-layer count.
        try(Native950QuestTestFixture deep=new Native950QuestTestFixture("deep-dag",new WorldTile(1812,4402,2))){
            levels(deep.player);Native950MeleeCombat combat=combat(deep.player);NPC npc=creature(deep,combat,2456,1812,4402,2);
            try{kill(deep,combat,npc);check(Native950AchievementRegionalKills.count(deep.player,717)==0&&!done(deep.player,717),"Deeper Waterbirth kill refuses first-layer counter");}
            finally{combat.detach(deep.player);remove(combat,npc);}
        }
    }
    public static void main(String[] args)throws Exception{
        try{
            System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
            Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950World.getInstance().execute(()->{
                bindings();
                single(464,2245,2518,3255);single(661,6113,2990,3379);single(662,7443,3049,3276);
                single(696,1600,2794,9998);single(705,133,2708,3672);single(744,113,2826,9517);single(773,1590,2731,9482);
                single(724,5363,1780,5341,1);
                for(int[] row:new int[][]{{464,2245},{661,6113},{662,7443},{696,1600},{697,1265},{744,113},{773,1590}})refusedLocation(row[0],row[1],0);
                crabs();dagannoths();credit();speciesAndSlayer();return null;
            }).get(240,TimeUnit.SECONDS);
            System.out.println("PASS: 10 regional kill achievements, "+checks+" real-profile death, credit, refusal, replay and save checks. Travel and rendered UI are not asserted.");System.exit(0);
        }catch(Throwable failure){failure.printStackTrace();System.exit(1);}
    }
}
