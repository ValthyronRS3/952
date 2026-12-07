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

/** Actual ordinary native combat deaths at authored Wilderness creature pins; no direct success callbacks. */
public final class Native950AchievementWildernessDemonsAcceptance {
    private static int checks;
    private static final Native950MeleeCombat.Rolls ROLLS=new Native950MeleeCombat.Rolls(){
        public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}public double unit(){return .5;}
    };
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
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
    private static int count(Player p){return Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG)).getOrDefault(3158<<16,0);}
    private static void creatureKill(Native950QuestTestFixture f,int id,int x,int y,boolean qualifies){
        Native950MeleeCombat c=combat(f.player);NPC n=creature(f,c,id,x,y,0);int previous=count(f.player);
        try{
            Native950AchievementRegionalKills.killed(f.player,n);check(count(f.player)==previous,"Live creature cannot count");
            kill(f,c,n);check(count(f.player)==Math.min(144,previous+(qualifies?1:0)),"Only one credited Wilderness demon counts: "+id);
            c.npcDied(c.fighters.get(n),f.player);check(count(f.player)==Math.min(144,previous+(qualifies?1:0)),"Replayed death cannot count twice");
        }finally{c.detach(f.player);remove(c,n);}
    }
    private static void credit()throws Exception{
        try(Native950QuestTestFixture a=new Native950QuestTestFixture("demon-owner",new WorldTile(3117,3674,0),1);
            Native950QuestTestFixture b=new Native950QuestTestFixture("demon-last",new WorldTile(3118,3674,0),2)){
            levels(a.player);levels(b.player);Native950MeleeCombat c=combat(a.player);c.attach(b.player);NPC n=creature(a,c,49,3117,3674,0);
            try{
                b.move(a.player.getX(),a.player.getY(),0);c.attach(b.player);a.player.setAtMultiArea(true);b.player.setAtMultiArea(true);n.setAtMultiArea(true);
                int hp=n.getHitpoints();check(c.executionHit(a.player,n,hp-1)==hp-1,"Most-damage player deals all butfinalHP");
                check(c.executionHit(b.player,n,1)==1&&n.isDead(),"Different player lands finalhit");
                check(count(a.player)==1&&count(b.player)==0,"Only authoritative most-damage killrecipient gains one demon");
            }finally{c.detach(a.player);c.detach(b.player);remove(c,n);}
        }
    }
    private static void run()throws Exception{
        credit();
        Native950AchievementDefinitions.Condition rule=Native950AchievementDefinitions.get(3158).completion.get(0);
        check(rule.target==144&&rule.ids.length==1&&rule.ids[0]==51681,"Cache pins144demons to actual counter51681");
        Native950QuestTestFixture f=new Native950QuestTestFixture("wild-demons",new WorldTile(3117,3674,0));
        try{
            levels(f.player);f.player.getControlerManager().removeControlerWithoutCheck();
            creatureKill(f,49,3117,3674,true);creatureKill(f,82,3096,3703,true);creatureKill(f,83,3172,3709,true);
            creatureKill(f,84,3288,3829,true);creatureKill(f,5361,3362,3642,true);
            check(Native950SlayerTaskCredit.credits(174,13477)&&!Native950InventionCombatPerks.slayerKinds().get(13477).contains("demon"),"Revenant demon explicitly admitted despite undead-perk family");
            check(Native950SlayerTaskCredit.credits(174,1610),"Wiki-listed gargoyle admitted despite special finishing gate");
            creatureKill(f,49,3218,3258,false);creatureKill(f,133,3117,3674,false);
            check(!done(f.player,3158),"Partial total cannot complete");
            f=f.relog("wild-demons");levels(f.player);check(count(f.player)==5,"Partial actual kill total survives fullsave");
            while(count(f.player)<143)creatureKill(f,49,3117,3674,true);
            check(!done(f.player,3158),"143 is below144threshold");creatureKill(f,49,3117,3674,true);
            check(done(f.player,3158),"144distinctactualdeaths complete");creatureKill(f,49,3117,3674,true);
            check(count(f.player)==144,"Counter capsat144");f=f.relog("wild-demons");check(done(f.player,3158)&&count(f.player)==144,"Completion and total survive fullsave");
        }finally{f.close();}
    }
    public static void main(String[]a){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementWildernessDemonsAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}
