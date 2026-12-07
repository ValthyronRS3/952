package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementMysteriesAcceptance {
    private static int checks;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    private static void verifyMystery(Player p,Native950ArchaeologyMysteries.Mystery m,boolean complete){
        Native950AchievementSources.publish(p);
        int varp=m.index<32?9302:9303,shift=m.index%32;
        check((((p.getVarsManager().getValue(varp)>>>shift)&1)!=0)==complete,"Exact mystery completion flag "+m.name);
        boolean matched=false;
        for(Native950AchievementDefinitions.Definition task:Native950AchievementDefinitions.all().values()){
            if(task.completion.size()!=1)continue;Native950AchievementDefinitions.Condition c=task.completion.get(0);
            boolean same=c.kind==Native950AchievementDefinitions.Kind.VARP_BITS&&c.ids[0]==varp&&c.shift==shift&&c.width==1;
            if(c.kind==Native950AchievementDefinitions.Kind.VARBIT&&c.ids.length==1){
                com.rs.cache.loaders.VarBitDefinitions bit=com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(c.ids[0]);
                same=bit.baseVar==varp&&bit.startBit==shift&&bit.endBit==shift;
            }
            if(same){
                check(Native950Achievements.complete(p,task.id)==complete,"Individual mystery achievement "+task.id);matched=true;
            }
        }
        check(matched,"Every mystery has an individual achievement "+m.name);
    }
    private static void playable()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Player p=f.player;int solved=0;
            for(Native950ArchaeologyMysteries.Mystery m:Native950ArchaeologyMysteries.mysteries()){
                if(m.kind==Native950ArchaeologyMysteries.Kind.VAR)continue;
                f.clear();f.level(Skills.ARCHAEOLOGY,120);verifyMystery(p,m,false);
                check(!Native950ArchaeologyMysteries.solve(p,m),"Missing evidence refuses solving "+m.name);
                if(m.kind==Native950ArchaeologyMysteries.Kind.RESEARCH){
                    Native950ArchaeologyState.Progress s=Native950ArchaeologyState.progress(p);s.complete(Native950ArchaeologyResearch.MONOLITH_FIRST);Native950ArchaeologyState.store(p,s);
                }else if(m.kind==Native950ArchaeologyMysteries.Kind.WRITINGS){
                    Native950ArchaeologyState.Progress s=Native950ArchaeologyState.progress(p);
                    for(int i=0;i<5;i++)s.complete(Native950ArchaeologyResearchData.WRITING_RESEARCH+i);Native950ArchaeologyState.store(p,s);
                    for(int i=0;i<5;i++)Native950ArchaeologyMysteries.writing(p,i,true);
                }else{
                    for(int bit:m.finds){Native950ArchaeologyMysteries.Find found=Native950ArchaeologyMysteries.find(m.memory(),bit);check(found!=null,"Mystery evidence exists");f.give(found.item,1);Native950ArchaeologyMysteries.found(p,found.item);}
                    if(m.memory())check(Native950ArchaeologyMysteries.handIn(p)==m.finds.length,"Skaldrun accepts every carried memory");
                }
                // Writings solves on its last study; the others require the manager's solve operation.
                if(!Native950ArchaeologyMysteries.solved(p,m.row)){
                    if(m.level>1){f.level(Skills.ARCHAEOLOGY,m.level-1);check(!Native950ArchaeologyMysteries.solve(p,m),"Underlevel solution refused");verifyMystery(p,m,false);}
                    f.level(Skills.ARCHAEOLOGY,120);check(Native950ArchaeologyMysteries.solve(p,m),"Actual mystery solution commits "+m.name);
                }
                solved++;verifyMystery(p,m,true);check(!Native950ArchaeologyMysteries.solve(p,m),"Solved mystery cannot reward twice");
                for(int id=2260;id<=2267;id++)check(Native950Achievements.complete(p,id)==(solved>=Native950AchievementDefinitions.get(id).completedCounts[0]),"Mystery solver threshold "+id);
            }
            check(solved==25,"All 25 non-puzzle mysteries have actual completion paths");
            check(Native950Achievements.complete(p,2259),"Both Guild mysteries complete");
            Native950FeatureState.capture(p).commit(p);Native950AchievementSources.publish(p);
            check(Native950Achievements.complete(p,2266)&&!Native950Achievements.complete(p,2267),"25 solved survive restore, 30 remains incomplete");
        }
        try(Native950ArchaeologyPass2Acceptance.Fixture f=new Native950ArchaeologyPass2Acceptance.Fixture()){
            Native950ArchaeologyPass2Acceptance.puzzles(f);
            verifyMystery(f.p,Native950ArchaeologyMysteries.byName("Breaking the Seal"),true);
            verifyMystery(f.p,Native950ArchaeologyMysteries.byName("Fallen Angels"),true);
        }
    }
    private static void allSavedFlags()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Player p=f.player;Native950ArchaeologyState.Progress state=Native950ArchaeologyState.progress(p);
            int count=0;
            for(Native950ArchaeologyMysteries.Mystery m:Native950ArchaeologyMysteries.mysteries()){
                state.mysteries|=1L<<m.index;Native950ArchaeologyState.store(p,state);verifyMystery(p,m,true);count++;
                for(int id=2260;id<=2267;id++)check(Native950Achievements.complete(p,id)==(count>=Native950AchievementDefinitions.get(id).completedCounts[0]),"Saved solver boundary "+id+" at "+count);
            }
            check(count==52,"All 52 saved mystery flags mapped; this does not implement missing puzzle gameplay");
            Native950ArchaeologyState.store(p,new Native950ArchaeologyState.Progress());Native950AchievementSources.publish(p);
            check(!Native950Achievements.complete(p,2260),"Reset owner state clears stale mystery achievement bits");
        }
    }
    private static void dreamTeam()throws Exception{
        for(boolean special:new boolean[]{false,true})try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Player p=f.player;f.level(Skills.ARCHAEOLOGY,120);Native950ArchaeologyState.Progress s=Native950ArchaeologyState.progress(p);
            s.qualification=Native950ArchaeologyState.GUILDMASTER;s.team=new int[]{16,17,18,19,20};Native950ArchaeologyState.store(p,s);
            if(!special)check(!Native950ArchaeologyResearch.startGeneral(p,0,1),"Unfunded consultant expedition refused");
            check(!Native950Achievements.complete(p,2256),"Unfunded dream team does not award");
            f.give(Native950ArchaeologyCollections.CHRONOTES,1000000);
            if(!special){
                for(int[] team:new int[][]{{16,17,18,19},{16,17,18,19,1},{16,16,18,19,20}}){
                    s.team=team;Native950ArchaeologyState.store(p,s);check(Native950ArchaeologyResearch.startGeneral(p,0,1),"Partial/mixed team may research");
                    check(!Native950Achievements.complete(p,2256),"Partial, mixed or duplicate consultants cannot earn Dream Team");Native950ArchaeologyResearch.terminate(p);
                }
                s.team=new int[]{16,17,18,19,20};Native950ArchaeologyState.store(p,s);
            }
            check(special?Native950ArchaeologyResearch.startSpecial(p,0):Native950ArchaeologyResearch.startGeneral(p,0,1),"Consultant research starts (first Monolith study is free and instant)");
            check(Native950Achievements.complete(p,2256),"Five distinct consultant contract awards Dream Team, special="+special);
            Native950ArchaeologyResearch.terminate(p);Native950FeatureState.capture(p).commit(p);Native950AchievementSources.publish(p);
            check(Native950Achievements.complete(p,2256),"Dream Team persists after contract ends");
        }
    }
    private static void researchChecklists()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Player p=f.player;f.level(Skills.ARCHAEOLOGY,120);int groups=0,studies=0;
            for(Native950AchievementDefinitions.Definition task:Native950AchievementDefinitions.all().values()){
                if(!task.name.startsWith("Research - "))continue;
                groups++;int completed=0;
                for(Native950AchievementDefinitions.Condition c:task.completion){
                    check(c.kind==Native950AchievementDefinitions.Kind.VARBIT&&c.ids.length==1,"Research checklist uses saved single bit");
                    com.rs.cache.loaders.VarBitDefinitions bit=com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(c.ids[0]);int index=-1;
                    for(int word=0;word<Native950ArchaeologyResearchUi.VARPS.length;word++)if(bit.baseVar==Native950ArchaeologyResearchUi.VARPS[word])index=word*32+bit.startBit;
                    Native950ArchaeologyResearchData.Research r=Native950ArchaeologyResearchData.byIndex(index);
                    check(r!=null&&!r.general&&bit.startBit==bit.endBit,"Every research achievement entry has a special research owner: "+c.text);
                    Native950ArchaeologyState.Progress s=Native950ArchaeologyState.progress(p);s.qualification=Native950ArchaeologyState.GUILDMASTER;s.discover(index);Native950ArchaeologyState.store(p,s);
                    Native950AchievementSources.publish(p);check(!Native950Achievements.complete(p,task.id),"Research group is incomplete before last report");
                    f.clear();f.give(Native950ArchaeologyCollections.CHRONOTES,1000000);
                    check(Native950ArchaeologyResearch.startResearch(p,r),"Actual special research dispatch: "+r.name);
                    if(index!=Native950ArchaeologyResearch.MONOLITH_FIRST){
                        Native950AchievementSources.publish(p);check(p.getVarsManager().getBitValue(c.ids[0])==0,"Research in flight is not completed");
                        Native950ArchaeologyState.Field field=Native950ArchaeologyState.field(p);field.researchEnd=0;Native950ArchaeologyState.storeField(p,field);
                        check(Native950ArchaeologyResearch.collect(p),"Finished research report collected: "+r.name);
                    }
                    completed++;studies++;Native950AchievementSources.publish(p);
                    check(p.getVarsManager().getBitValue(c.ids[0])==1,"Actual report advances exact achievement bit");
                    check(Native950Achievements.complete(p,task.id)==(completed==task.completion.size()),"Research checklist completes on final report "+task.id);
                    check(!Native950ArchaeologyResearch.startResearch(p,r),"Completed special study cannot be repeated");
                }
                Native950FeatureState.capture(p).commit(p);Native950AchievementSources.publish(p);check(Native950Achievements.complete(p,task.id),"Research group persists after restore");
            }
            check(groups==10,"All ten research checklists audited");System.out.println("Research achievement groups="+groups+", studies="+studies);
        }
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{playable();allSavedFlags();dreamTeam();researchChecklists();return null;}).get(240,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"No scheduled action failures");System.out.println("PASS: Archaeology mystery achievements "+checks+" checks");System.exit(0);
    }
}
