package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.player.Player;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real encrypted plant-root admission, applied native scene movement and complete character saves. */
public final class Native950AchievementMoleEntryAcceptance {
    static int checks,inputs;
    static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    static boolean marked(Player p){return Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301)).containsKey(657<<16);}
    static WorldObject roots(){WorldObject o=Native950BossSeamAcceptance.objectAt(89158,Native950BGiantMole.ROOTS);check(o!=null,"Actual mapped plant roots");return o;}
    static void menu(Native950QuestTestFixture f){f.objectClick(roots(),1,89158);f.run(2);inputs++;check(Native950BossInstanceWindow.isOpen(f.player),"Encrypted Crawl down opens the 1591 instance window");check(!marked(f.player),"Menu does not award entry");}
    /** DIALOGUE-UI: the 1591 window - mode 0/1 normal/hard solo, 2/3 normal/hard group of 16 (typed), 4 Close. */
    static void choose(Native950QuestTestFixture f,int mode){
        if(mode==4){f.button(1591,51,1,-1,-1);inputs++;return;}
        if(mode%2==1){f.button(1591,4,1,-1,-1);inputs++;}
        f.button(1591,68,1,-1,-1);f.count(mode>=2?16:1);f.button(1591,56,1,-1,-1);inputs+=3;
    }
    static void clear(Player p){TreeMap<Integer,Integer> m=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301));m.remove(657<<16);Native950FeatureState.put(p,301,Native950AchievementEvents.encode(m));Native950AchievementEvents.publish(p);}
    static void run()throws Exception{
        Native950AchievementMoleEntry.verify();Native950BossRegistry.module("giant-mole").verifyCacheBindings();
        for(int mode=0;mode<4;mode++){
            Native950QuestTestFixture f=new Native950QuestTestFixture("entrymole",Native950BGiantMole.OUTSIDE);
            try{
                menu(f);choose(f,mode);check(Native950BossInstances.of(f.player)!=null,"Selected actual native instance created");check(!marked(f.player),"Queued admission is not arrival");
                f.run(3);Native950BossInstances.Session s=Native950BossInstances.of(f.player);check(s!=null&&s.settings().hardMode==(mode%2==1)&&s.settings().maxPlayers==(mode>=2?16:1),"All four choices preserve selected mode");
                check(s.instance().tileOf(Native950BGiantMole.ARRIVAL).matches(f.player)&&marked(f.player)&&Native950Achievements.complete(f.player,657),"Actual mapped lair arrival awards657");
                Native950FeatureState after=Native950FeatureState.stored(f.player);f.run(4);check(after==Native950FeatureState.stored(f.player),"Later ticks do not recommit completed receipt");
                Native950BossInstances.leave(f.player);f.run(3);Native950Instances.sweep(f.player);f=f.relog("entrymole");check(marked(f.player)&&Native950Achievements.complete(f.player,657),"Complete save/relog retains entry");
                clear(f.player);f.objectClick(roots(),3,89158);inputs++;f.run(4);check(marked(f.player),"Actual rejoin arrival also satisfies entry session="+Native950BossInstances.of(f.player)+"tile="+f.player+"messages="+f.messages());
            }finally{Native950BossInstances.leave(f.player);f.run(2);Native950Instances.sweep(f.player);f.close();}
        }
        for(int mode=0;mode<9;mode++){
            try(Native950QuestTestFixture f=new Native950QuestTestFixture("molebad",Native950BGiantMole.OUTSIDE)){
                menu(f);
                if(mode==0)choose(f,4);
                else if(mode==1){f.player.getControlerManager().startControler(new Controller(){public void start(){}});choose(f,0);}
                else if(mode==2){f.move(2986,3382,0);choose(f,0);}
                else{
                    if(mode==6){TreeMap<Integer,Integer> full=new TreeMap<>();for(int i=0;i<Native950AchievementEvents.MAX_ENTRIES;i++)full.put(i+1,1);Native950FeatureState.put(f.player,301,Native950AchievementEvents.encode(full));}
                    if(mode==8){Native950FeatureState base=Native950FeatureState.stored(f.player);f.player.addFireImmune(600000);Native950FeatureState captured=Native950FeatureState.capture(f.player);base=captured.with(Native950PotionTimers.TAG,null);int timerBytes=size(captured)-size(base);TreeMap<Integer,Integer> rows=Native950AchievementEvents.decode(base.get(301));rows.put(657<<16,1);int growth=size(base.with(301,Native950AchievementEvents.encode(rows)))-size(base);check(timerBytes>0&&growth>0,"Live potion timer and achievement need saved bytes");fill(base,timerBytes+growth-1).commit(f.player);}
                    choose(f,0);check(Native950BossInstances.of(f.player)!=null,"Boundary fixture has genuine admitted scene");
                    if(mode==3)f.player.setNextWorldTile(new WorldTile(f.player.getNextWorldTile()));
                    if(mode==4)f.player.setNextWorldTile(null);
                    if(mode==5)f.player.getControlerManager().startControler(new Controller(){public void start(){}});
                    if(mode==7)Native950BossInstances.leave(f.player);
                }
                f.run(3);check(!marked(f.player),"Cancel/stale controller/move/replaced request/cancelled movement/controller/full journal/leave must not grant: "+mode);
                f.player.getControlerManager().forceStop();Native950BossInstances.leave(f.player);f.run(2);Native950Instances.sweep(f.player);
            }
        }
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("molefake",Native950BGiantMole.ARRIVAL)){
            f.run(3);check(!marked(f.player),"Unrelated world movement to public source coordinates cannot grant");
        }
        Native950QuestTestFixture pending=new Native950QuestTestFixture("molelogout",Native950BGiantMole.OUTSIDE);
        try{menu(pending);choose(pending,0);pending=pending.relog("molelogout");pending.run(3);check(!marked(pending.player),"Logout before applied arrival never persists an unearned task");}finally{Native950Instances.onLogout(pending.player);pending.close();}
        System.out.println("PASS Native950AchievementMoleEntryAcceptance "+checks+" checks,"+inputs+" encrypted inputs,four full-codec relogs,normal/hard solo/group and genuine rejoin");
    }
    static int size(Native950FeatureState s)throws java.io.IOException{java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();s.encode(new java.io.DataOutputStream(out));return out.size();}
    static Native950FeatureState fill(Native950FeatureState s,int spare)throws java.io.IOException{int left=Native950FeatureState.MAX_BYTES-size(s)-spare,tag=61000;while(left>0){check(left>=6,"Feature padding representable");int n=Math.min(16384,left-6);s=s.with(tag++,new byte[n]);left-=n+6;}return s;}
    public static void main(String[]args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(600,TimeUnit.SECONDS);System.exit(0);}catch(Throwable t){t.printStackTrace();System.exit(1);}}
}
