package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Audits achievement definition IDs against implemented quests' canonical completed states.
 * Includes cache alternatives to historical quest variables and the housing feature owner.
 * This verifies tracking, not each quest's dialogue/combat walkthrough. */
public final class Native950AchievementQuestsAcceptance {
    private static int checks;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    private static void clear(Player p,int key){
        if(key==Native950HousingTutorial.QUEST)Native950HousingState.get(p).withTutorial(0).commit(p);
        Native950QuestProgress.clear(p,key);
        Native950QuestRegistry.implementation(key).publish(p);
    }
    private static Native950AchievementDefinitions.Condition questCondition(Native950AchievementDefinitions.Definition task){
        Native950AchievementDefinitions.Condition found=null;
        for(Native950AchievementDefinitions.Condition condition:task.completion)if(condition.kind==Native950AchievementDefinitions.Kind.QUEST){
            if(found!=null)return null;found=condition;
        }
        return found;
    }
    /** These are OR alternatives in the paired cache, not a request to write old quest variables. */
    private static void alternatives(Player p,Native950AchievementDefinitions.Definition task,int key){
        if(task.completion.size()==1)return;
        int variable=task.id==18?2695:task.id==31?2339:task.id==141?12349:-1;
        int target=task.id==18?4:task.id==31?80:110;
        check(variable>=0&&task.completion.size()==2&&Arrays.equals(task.completedCounts,new int[]{1})&&task.completedGroups==-1,
                "Exact native quest alternative groups "+task.id);
        Native950AchievementDefinitions.Condition legacy=task.completion.get(0);
        check(legacy.group==0&&legacy.target==target&&Arrays.equals(legacy.ids,new int[]{variable})&&
                legacy.kind==(task.id==141?Native950AchievementDefinitions.Kind.VARBIT:Native950AchievementDefinitions.Kind.VARP),
                "Historical completion variable stays a separate cache alternative "+task.id);
        check((task.id==141?p.getVarsManager().getBitValue(variable):p.getVarsManager().getValue(variable))==0,
                "Native quest publication does not fabricate historical completion "+task.id);
        if(Native950QuestRegistry.status(p,key)==0){
            int stage=task.id==18?9:task.id==31?66:36;
            Native950QuestProgress.set(p,key,stage,0);Native950QuestRegistry.implementation(key).publish(p);
            check(Native950QuestRegistry.status(p,key)!=2&&!Native950Achievements.complete(p,task.id),
                    "Malformed native row cannot satisfy either completion alternative "+task.id);
            clear(p,key);
        }
    }
    private static void run()throws Exception{
        Map<Integer,Native950QuestModule> owners=new HashMap<>();
        for(Native950QuestModule module:Native950QuestRegistry.modules())owners.put(module.key(),module);
        Map<Integer,Native950QuestCatalog.Quest> catalogue=new HashMap<>();
        for(Native950QuestCatalog.Quest quest:Native950QuestCatalog.all())catalogue.put(quest.id,quest);
        Set<Integer> audited=new TreeSet<>();List<String> skipped=new ArrayList<>();
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Player p=f.player;
            for(Native950AchievementDefinitions.Definition task:Native950AchievementDefinitions.all().values()){
                Native950AchievementDefinitions.Condition condition=questCondition(task);
                if(!task.visible()||condition==null||!("Complete this quest.".equals(task.description)||"Complete this miniquest.".equals(task.description)))continue;
                int definition=condition.ids[0];Native950QuestCatalog.Quest quest=catalogue.get(definition);
                if(quest==null||!owners.containsKey(quest.key))continue;
                Native950QuestModule module=owners.get(quest.key);
                if(module.completedState()==null&&quest.key!=Native950HousingTutorial.QUEST){skipped.add(task.id+":"+task.name);continue;}
                clear(p,quest.key);
                check(Native950QuestRegistry.status(p,quest.key)!=2&&!Native950Achievements.complete(p,task.id),"Uncompleted native quest does not award "+task.id+" "+task.name);
                if(task.id==18||task.id==31||task.id==141||task.id==5010){
                    Native950AchievementsUi browser=new Native950AchievementsUi(p,p.getRealChannel());browser.opened(0,4);
                    check(!Native950Achievements.complete(p,task.id),"Opening the native achievement browser does not complete the quest "+task.id);
                    browser.closed(0,4);
                }
                alternatives(p,task,quest.key);
                for(int[] variable:quest.varps)Native950ArchaeologyUi.varp(p,variable[0],variable[2]);
                for(int[] variable:quest.varbits)Native950ArchaeologyUi.varbit(p,variable[0],variable[2]);
                check(!Native950Achievements.complete(p,task.id),"Current quest presentation vars cannot fabricate canonical completion "+task.id);
                Native950QuestRegistry.implementation(quest.key).publish(p);Native950Achievements.refresh(p);
                check(!Native950Achievements.complete(p,task.id),"Publication and achievement refresh do not advance a native quest "+task.id);
                check(module.devComplete(p)&&Native950QuestRegistry.status(p,quest.key)==2,"Module's own completed state is valid "+task.id+" "+task.name);
                Native950Achievements.refresh(p);check(Native950Achievements.complete(p,task.id),"Native quest completion reaches exact achievement definition "+task.id);
                alternatives(p,task,quest.key);
                byte[] saved=Native950SkillProgress.capture(p).encode();
                clear(p,quest.key);check(!Native950Achievements.complete(p,task.id),"Achievement follows cleared canonical quest state "+task.id);
                Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(saved))).restore(p);
                check(Native950Achievements.complete(p,task.id),"Actual skill/quest save round trip preserves achievement "+task.id);
                alternatives(p,task,quest.key);
                audited.add(task.id);
            }
        }
        System.out.println("AUDITED_QUEST_IDS="+audited);System.out.println("QUESTS_WITHOUT_COMPLETION_FIXTURE="+skipped);
        check(audited.containsAll(Arrays.asList(18,31,32,34,123,141,227,5010)),"Mixed quest definitions and feature-backed housing are audited");
        check(audited.size()==36&&skipped.isEmpty(),/* QUESTS10: 26 + the ten new native quests */"Expected implemented quest achievement coverage: "+audited.size()+" skipped "+skipped);
        System.out.println("PASS: "+audited.size()+" quest achievement mappings, "+checks+" canonical-state/persistence checks");
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);System.exit(0);
    }
}
