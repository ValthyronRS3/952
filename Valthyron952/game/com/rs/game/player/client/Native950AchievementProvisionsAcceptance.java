package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementProvisionsAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static int count(Player p){return Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301)).getOrDefault(3609<<16,0);}
    private static boolean done(Player p,int id){Native950Achievements.refresh(p);return Native950Achievements.complete(p,id);}
    private static void seed(Player p,int n){TreeMap<Integer,Integer> state=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301));state.put(3609<<16,n);Native950FeatureState.put(p,301,Native950AchievementEvents.encode(state));}
    private static void run()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            f.level(Skills.MINING,99);Native950Toolbelt.state(f.player).clear();
            WorldObject rock=f.station(113146);
            for(int id=3604;id<=3609;id++){
                int target=(int)Native950AchievementDefinitions.get(id).completion.get(0).target;seed(f.player,target-1);f.clear();f.give(45467,1);
                check(!done(f.player,id),"One below provisions milestone "+id);
                f.object(rock,1);for(int t=0;t<200&&f.amount(436)==0;t++)f.run(1);f.input.walking();
                check(f.amount(436)>0&&done(f.player,id),"Actual mine crosses provisions milestone "+id);
                Native950FeatureState.capture(f.player).commit(f.player);check(done(f.player,id),"Saved milestone "+id);
            }
            seed(f.player,19999);Native950AchievementEvents.resources(f.player,Integer.MAX_VALUE);check(count(f.player)==20000,"Positive counter saturates without overflow");
            Native950AchievementEvents.resources(f.player,-1);check(count(f.player)==20000,"Negative quantity ignored");
            seed(f.player,1);Native950AchievementEvents.woodcut(f.player,-1,1);Native950AchievementEvents.woodcut(f.player,1511,0);
            Native950AchievementEvents.excavatedResources(f.player,new Item[]{new Item(995,100),new Item(1511,1)});
            check(count(f.player)==1,"Ivy, zero yield and nonmaterial outputs do not inflate gathered total");
            Native950AchievementEvents.mined(f.player,436,2);Native950AchievementEvents.fished(f.player,317,false,3);Native950AchievementEvents.woodcut(f.player,1511,4);
            Native950AchievementEvents.excavatedResources(f.player,new Item[]{new Item(Native950Archaeology.materialIds()[0],5)});
            check(count(f.player)==15,"Mixed skills sum delivered quantities once");
        }
        for(int kind=0;kind<4;kind++)try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            f.level(Skills.FISHING,99);f.level(Skills.WOODCUTTING,99);f.level(Skills.ARCHAEOLOGY,120);NPC spot=null;WorldObject object=null;
            try{
                if(kind==0){f.give(311,1);spot=NPC.createNative950(322,f.player.transform(1,0,0),1);World.addNative950Npc(spot);World.updateEntityRegion(spot);}
                if(kind==1){f.give(1359,1);object=f.station(1276);}
                if(kind==2){f.give(49564,1);object=f.station(116393);}
                if(kind==3){f.give(49564,1);object=f.station(Native950ArchaeologyData.caches().iterator().next().object);}
                seed(f.player,499);for(int slot=0;slot<28;slot++)if(f.player.getInventory().getItem(slot)==null)f.player.getInventory().items.set(slot,new Item(1511));
                if(kind==0)Native950Fishing.start(f.player,spot,3);else f.object(object,1);f.run(20);f.input.walking();
                check(!done(f.player,3604)&&count(f.player)==499,"Full backpack cannot add gathered resource "+kind);
                f.clear();f.give(kind==0?311:kind==1?1359:49564,1);
                if(kind==0)check(Native950Fishing.start(f.player,spot,3),"Real fishing starts");else f.object(object,1);
                for(int t=0;t<500&&count(f.player)==499;t++)f.run(1);f.input.walking();
                check(count(f.player)>499&&done(f.player,3604),"Actual source increments shared total "+kind);
            }finally{if(spot!=null)World.removeNative950Npc(spot);}
        }
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS: Six Provisions Officer achievements, "+checks+" threshold, action, failure and save checks");System.exit(0);
    }
}
