package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
import static com.rs.game.player.client.Native950AchievementDefinitions.get;

public final class Native950AchievementArchaeologyAcceptance {
    private static int checks;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    private static void milestones()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            for(int family=0;family<3;family++)for(int id=family==0?2285:family==1?2308:2301;id<=(family==0?2294:family==1?2317:2307);id++){
                int target=(int)get(id).completion.get(0).target;
                Native950ArchaeologyState.Progress s=Native950ArchaeologyState.progress(f.player);
                if(family==0)s.excavated=target-1;else if(family==1)s.restored=target-1;else s.researchMinutes=target/100-1;
                Native950ArchaeologyState.store(f.player,s);Native950AchievementSources.publish(f.player);
                check(!Native950Achievements.complete(f.player,id),"Archaeology threshold not reached "+id);
                if(family==0)Native950ArchaeologyState.countExcavated(f.player);
                else if(family==1)Native950ArchaeologyState.countRestored(f.player);
                else{s.researchMinutes++;Native950ArchaeologyState.store(f.player,s);}
                Native950FeatureState.stored(f.player).commit(f.player);Native950AchievementSources.publish(f.player);
                check(Native950Achievements.complete(f.player,id),"Saved native counter reaches threshold "+id);
            }
        }
    }
    private static void collections()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Map<String,Native950ArchaeologyCollections.Collection> nativeRows=new HashMap<>();
            for(Native950ArchaeologyCollections.Collection c:Native950ArchaeologyCollections.all())nativeRows.put(Native950AchievementArchaeology.collectionName(c),c);
            int unique=0;
            for(Native950AchievementDefinitions.Condition condition:get(1079).completion){
                Native950ArchaeologyCollections.Collection c=nativeRows.get(condition.text);
                check(c!=null,"Every cache collection has a native collection: "+condition.text);
                f.clear();for(int item:c.artefacts)f.give(item,1);
                check(Native950ArchaeologyCollections.contribute(f.player,c,-1)==c.artefacts.length,"All collection artefacts accepted "+condition.text);
                Native950AchievementSources.publish(f.player);
                check(f.player.getVarsManager().getBitValue(condition.ids[0])==0,"Unclaimed collection does not count "+condition.text);
                check(Native950ArchaeologyCollections.claim(f.player,c),"Actual collection reward claimed "+condition.text);
                if(c.collector.equals("Chief Tess"))check(f.amount(26700)==(c.name.equals("Blingy Fings")?20:40),"Chief Tess glass reward fits as exact banknote quantity");
                unique++;Native950AchievementSources.publish(f.player);
                check(f.player.getVarsManager().getBitValue(condition.ids[0])==1,"Collection's exact cache entry publishes "+condition.text);
                for(Native950AchievementDefinitions.Definition achievement:Native950AchievementDefinitions.all().values())
                    if(achievement.completion.size()==1&&achievement.completion.get(0).kind==Native950AchievementDefinitions.Kind.VARBIT
                            &&Arrays.equals(achievement.completion.get(0).ids,condition.ids))
                        check(Native950Achievements.complete(f.player,achievement.id),"Individual collection achievement completes "+achievement.id);
                for(int id=1079;id<=1087;id++)check(Native950Achievements.complete(f.player,id)==(unique>=get(id).completedCounts[0]),"Unique collection threshold "+id+" at "+unique);
                if(unique==1){
                    f.clear();for(int item:c.artefacts)f.give(item,1);
                    check(Native950ArchaeologyCollections.handIn(f.player,c),"Repeat collection rewarded");Native950AchievementSources.publish(f.player);
                    check(!Native950Achievements.complete(f.player,1080),"Repeat collection cannot count as two unique collections");
                }
            }
            check(unique==78&&Native950Achievements.complete(f.player,1087),"All 78 achievement collections complete");
        }
    }
    private static void donations()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            WorldObject bin=f.station(115423);int item=Native950ArchaeologyCollections.all().get(0).artefacts[0];
            check(!Native950Archaeology.donate(f.player,bin,true)&&!Native950Achievements.complete(f.player,2295),"Empty museum donation awards nothing");
            for(int donated=1;donated<=250;donated++){
                f.give(item,1);check(Native950Archaeology.donate(f.player,bin,true),"Actual museum donation accepted "+donated);
                for(int id=2295;id<=2299;id++)check(Native950Achievements.complete(f.player,id)==(donated>=get(id).completion.get(0).target),"Museum donation threshold "+id+" at "+donated);
            }
            Native950FeatureState.stored(f.player).commit(f.player);Native950AchievementSources.publish(f.player);
            check(Native950Achievements.complete(f.player,2299),"250 donations survive restore");
        }
    }
    private static void relics()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Native950ArchaeologyQualificationsAcceptance.intern(f.player);
            int n=0;
            for(Native950ArchaeologyRelics.Power power:Native950ArchaeologyRelics.powers()){
                check(!Native950Achievements.complete(f.player,3272),"Partial relic ownership stays incomplete");
                f.give(power.relic,1);check(Native950ArchaeologyRelics.offer(f.player)==1,"Actual relic offering consumes one relic "+power.name);
                Native950AchievementSources.publish(f.player);n++;
            }
            check(n==33&&Native950Achievements.complete(f.player,3272),"All 33 relic powers unlock the checklist");
            check(!Native950ArchaeologyRelics.harnessInto(f.player,0,1,0),"Unfunded harnessing refuses");
            check(!Native950Achievements.complete(f.player,2258),"Unlocking powers alone is not harnessing them");
            f.give(Native950ArchaeologyCollections.CHRONOTES,100000);
            for(int i:new int[]{0,3,10})check(Native950ArchaeologyRelics.harnessInto(f.player,i,1,-1),"Paid inactive-loadout harness "+i);
            check(!Native950Achievements.complete(f.player,2258),"Three powers in an inactive loadout do not count");
            check(Native950ArchaeologyRelics.activate(f.player,1)&&Native950Achievements.complete(f.player,2258),"Activating three distinct powers awards Monolithic Power");
            Native950ArchaeologyRelics.unharnessFrom(f.player,0,1);Native950FeatureState.stored(f.player).commit(f.player);Native950AchievementSources.publish(f.player);
            check(Native950Achievements.complete(f.player,2258)&&Native950Achievements.complete(f.player,3272),"Historical harness achievement and unlock checklist survive restore");
        }
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{milestones();collections();donations();relics();return null;}).get(240,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"No failed scheduled actions");System.out.println("PASS: Archaeology achievements "+checks+" checks");System.exit(0);
    }
}
