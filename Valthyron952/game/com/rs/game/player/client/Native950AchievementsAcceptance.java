package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Skills;
import com.rs.game.item.Item;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
import static com.rs.game.player.client.Native950AchievementDefinitions.*;

/** Paired-cache integration checks: every definition, earned state, history and forged UI input. */
public final class Native950AchievementsAcceptance {
    private static int checks;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    private static void catalogue(){
        Map<Integer,Definition> all=Native950AchievementDefinitions.all();
        check(all.size()==5098,"All 5098 paired-cache definitions decode");
        check(get(2).name.equals("Cook's Assistant")&&get(2).completion.get(0).ids[0]==257,"Quest references use definition ids");
        check(get(551).completion.size()==5&&get(551).completedCounts[0]==5,"Daemonheim checklist contains five distinct pieces");
        check(get(2787).completedCounts.length==22,"Mining alternatives retain all 22 groups");
        check(get(2871).completion.get(0).ids[0]==43067,"Elder rune production flags");
        check(get(3519).completion.get(4).ids[0]==55853,"Primal production flags");
        for(Definition d:all.values()){
            check(d.completedCounts.length>0,"Completion groups present for "+d.id);
            for(Condition c:d.completion)check(c.group<d.completedCounts.length,"Completion group in range for "+d.id);
            for(Condition c:d.requirements)check(c.group<d.requiredCounts.length,"Requirement group in range for "+d.id);
        }
    }
    private static void integration()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Native950Achievements.refresh(f.player);f.drain();
            check(!Native950Achievements.complete(f.player,2),"Fresh character has not completed Cook's Assistant");
            check(!Native950Achievements.complete(f.player,2228),"Fresh character lacks Agility5");
            f.player.getSkills().setXp(Skills.AGILITY,Skills.getXPForLevel(Skills.AGILITY,5));
            Native950Achievements.refresh(f.player);f.drain();
            check(Native950Achievements.complete(f.player,2228),"Earned Agility level completes native task");
            Native950Achievements.History history=Native950Achievements.decode(Native950FeatureState.stored(f.player).get(Native950Achievements.TAG));
            check(history.seen.get(2228)&&history.recent[0]==2228,"Level achievement enters recent history");
            byte[] saved=Native950FeatureState.stored(f.player).get(Native950Achievements.TAG);
            Native950Achievements.refresh(f.player);f.drain();
            check(Arrays.equals(saved,Native950FeatureState.stored(f.player).get(Native950Achievements.TAG)),"Refresh never awards twice");
            f.nativeButton(1851,40,2871,-1);f.drain();
            check(!Native950Achievements.complete(f.player,2871),"Forged achievement click never awards production credit");
            Native950CooksAssistant.setStage(f.player,Native950CooksAssistant.COMPLETE,0);
            check(Native950Achievements.complete(f.player,2),"Quest key1 satisfies quest definition257");
            Native950Achievements.refresh(f.player);f.drain();
            Native950FeatureState snapshot=Native950FeatureState.stored(f.player);
            snapshot.commit(f.player);Native950Achievements.publishHistory(f.player);f.drain();
            check(f.player.getVarsManager().getValue(9612)==2,"Quest recent history survives feature-state restore");
            Object reset=Native950FeatureState.snapshotAcrossReset(f.player);
            f.player.getTemporaryAttributtes().clear();Native950FeatureState.restoreAfterReset(f.player,reset);
            check(Native950Achievements.decode(Native950FeatureState.stored(f.player).get(Native950Achievements.TAG)).seen.get(2228),"History survives player reset");
        }
    }
    private static void outfitOwnership()throws Exception{
        check(Native950AchievementOutfits.bindings().size()==37,"35 exact outfit pieces and two charged ethereal variants");
        for(int[] set:Native950AchievementOutfits.SETS)try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            f.give(set[1],1);f.player.getBank().bankTabs[0]=new Item[]{new Item(set[2],1)};
            f.player.getEquipment().getItems().set(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(set[3]).getEquipSlot(),new Item(set[3],1));
            Native950AchievementSources.publish(f.player);
            for(int step=0;step<5;step++)check(step(f,set[0],step)==(step<3),"Only actual backpack, bank and equipped outfit pieces count "+set[0]+":"+step);
            check(!Native950Achievements.complete(f.player,set[0]),"Partial outfit stays incomplete "+set[0]);
            f.clear();f.player.getBank().bankTabs[0]=new Item[0];f.player.getEquipment().getItems().clear();
            f.give(set[4],1);f.give(set[5],1);Native950AchievementSources.publish(f.player);
            check(Native950Achievements.complete(f.player,set[0]),"Acquired outfit pieces remain recorded after leaving custody "+set[0]);
            byte[] journal=Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG);
            Native950AchievementSources.publish(f.player);
            check(Arrays.equals(journal,Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG)),"Repeated outfit scans do not duplicate progress "+set[0]);
        }
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Native950ArchaeologyState.Progress progress=Native950ArchaeologyState.progress(f.player);
            progress.qualification=Native950ArchaeologyState.GUILDMASTER;Native950ArchaeologyState.store(f.player,progress);
            check(!Native950ArchaeologyGuild.buy(f.player,49941,1,50000,5,true),"Unaffordable Archaeologist outfit purchase fails");
            Native950AchievementSources.publish(f.player);check(!step(f,2275,3),"Refused purchase cannot register outfit ownership");
            f.give(Native950ArchaeologyCollections.CHRONOTES,250000);
            for(int item:Native950ArchaeologyGuild.MASTER_OUTFIT)check(Native950ArchaeologyGuild.buy(f.player,item,1,50000,5,true),"Real paid Guild Shop purchase "+item);
            Native950AchievementSources.publish(f.player);check(Native950Achievements.complete(f.player,2275),"Five paid purchases complete Soils of the Past");
        }
    }
    private static void divinationSavedProgress()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Native950DivinationMemorial.State memorial=new Native950DivinationMemorial.State();
            memorial.collected=4095;memorial.echoes=0;
            Native950DivinationMemorial.save(f.player,memorial);Native950AchievementSources.publish(f.player);
            check(!Native950Achievements.complete(f.player,2541),"Picking up every engram is not handing them in");
            for(int i=0;i<12;i++){
                memorial.unlocked|=Native950DivinationMemorial.Engram.ofItem(39462+i).bit();
                Native950DivinationMemorial.save(f.player,memorial);Native950AchievementSources.publish(f.player);
                for(int j=0;j<12;j++)check(step(f,2541,j)==(j<=i),"Exact saved engram checklist "+i+":"+j);
                check(Native950Achievements.complete(f.player,2541)==(i==11),"All twelve hand-ins required "+i);
            }
            memorial.prestige=2;Native950DivinationMemorial.save(f.player,memorial);Native950AchievementSources.publish(f.player);
            check(!Native950Achievements.complete(f.player,2542)&&Native950Achievements.complete(f.player,2541),"Prestige preserves hand-ins but two prestiges are insufficient");
            memorial.prestige=3;Native950DivinationMemorial.save(f.player,memorial);Native950AchievementSources.publish(f.player);
            check(Native950Achievements.complete(f.player,2542),"Third saved prestige completes Memorialised More Than Once");
            Native950DivinationHall.State hall=new Native950DivinationHall.State();hall.welcomed=true;
            for(int bots=0;bots<=5;bots++){
                hall.botsDone=bots;Native950DivinationHall.save(f.player,hall);Native950AchievementSources.publish(f.player);
                for(int i=0;i<5;i++)check(step(f,2543,i)==(i<bots),"Each actual recovered bot maps to its native threshold "+bots+":"+i);
                check(Native950Achievements.complete(f.player,2543)==(bots==5),"Data Recovery requires every bot "+bots);
            }
            for(int memories=0;memories<=5;memories++){
                hall.coresSeen=(1<<memories)-1;Native950DivinationHall.save(f.player,hall);Native950AchievementSources.publish(f.player);
                check(Native950Achievements.complete(f.player,2544)==(memories==5),"All five learned memories required "+memories);
            }
            hall.backupBots=49;Native950DivinationHall.save(f.player,hall);Native950AchievementSources.publish(f.player);
            check(!Native950Achievements.complete(f.player,2545),"49 archived backup bots are insufficient");
            hall.backupBots=50;Native950DivinationHall.save(f.player,hall);Native950AchievementSources.publish(f.player);
            check(Native950Achievements.complete(f.player,2545),"50 archived backup bots complete The Archivist");
            byte[] saved=Native950DivinationHall.state(f.player).encode();
            Native950FeatureState.stored(f.player).commit(f.player);Native950AchievementSources.publish(f.player);
            check(Arrays.equals(saved,Native950FeatureState.stored(f.player).get(Native950DivinationHall.TAG))&&Native950Achievements.complete(f.player,2545),"Achievement publishing preserves saved Hall progress");
        }
    }
    private static void araxxorChallenges()throws Exception{
        Native950AchievementAraxxor.Trace boundary=new Native950AchievementAraxxor.Trace();
        check(!boundary.dry()&&!boundary.washed(),"Unobserved acid path cannot award either acid achievement");
        for(boolean duo:new boolean[]{false,true}){
            int scale=duo?2:1;
            boundary.acid(40*scale,duo);check(boundary.dry()&&!boundary.washed(),"Dry-ish exact acid threshold, duo="+duo);
            boundary.acid(40*scale-1,duo);check(!boundary.dry(),"Dry-ish rejects one acid below threshold, duo="+duo);
            boundary.acid(10*scale,duo);check(boundary.washed(),"Acid-washed exact threshold, duo="+duo);
            boundary.acid(10*scale+1,duo);check(!boundary.washed(),"Acid-washed rejects excess acid, duo="+duo);
        }
        for(boolean failed:new boolean[]{true,false})try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Native950BossInstances.Session session=speedSession(f.player);
            Native950BAraxxor module=new Native950BAraxxor();
            Native950BossBattle b=Native950BossBattle.open(module,Native950BossKey.of("araxxor"),session,null,Native950BossRandom.seeded(7));
            try{
                Native950BAraxxorEncounter e=new Native950BAraxxorEncounter(module,b,true);b.setState(e);b.roster().admit(f.player);
                for(int[] row:new int[][]{{0,1155},{4,1117},{7,1075},{3,1277}})f.player.getEquipment().getItems().set(row[0],new Item(row[1]));
                b.startClock();e.phase=4;
                check(Boolean.TRUE.equals(e.achievement.bronze.get(f.player)),"Bronze loadout captured at fight start");
                Native950BossAttack auto=Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("Araxyte auto").range(0,0).build();
                if(failed){
                    Native950Skilling.containers(f.player).unequip(0,1155);Native950Skilling.containers(f.player).equip(f.slot(1155),1155);
                    check(!e.achievement.bronze.get(f.player),"Removing and restoring bronze armour fails the whole-fight requirement");
                    Native950BossDamage.hazardHit(b,f.player,Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Cleave").range(0,0).hardness(Native950BossAttack.Hardness.HARD).build());
                    check(e.achievement.cleaveHit,"Zero-damage Cleave still records a landed attack");
                    Native950AchievementAraxxor.landed(b,f.player,auto,true);
                    check(e.achievement.wrongPrayer.contains(f.player),"Missing protection fails even if phase-four basic attack misses");
                    e.achievement.darknessFinished=true;e.achievement.lightEntered=true;
                }else{
                    f.player.getPrayer().setPrayerpoints(990);
                    java.lang.reflect.Field field=com.rs.game.player.Prayer.class.getDeclaredField("onPrayersCount");field.setAccessible(true);field.setInt(f.player.getPrayer(),1);
                    java.lang.reflect.Field on=com.rs.game.player.Prayer.class.getDeclaredField("onPrayers");on.setAccessible(true);boolean[][] flags={new boolean[22],new boolean[38]};flags[0][11]=true;on.set(f.player.getPrayer(),flags);
                    Native950AchievementAraxxor.landed(b,f.player,auto,false);
                    e.achievement.darknessFinished=true;
                }
                Native950AchievementAraxxor.completed(f.player,b);
                check(!Native950Achievements.complete(f.player,3634),"Live Araxxor fight cannot award a kill challenge");
                e.complete=true;b.setPractice(true);Native950AchievementAraxxor.completed(f.player,b);
                check(!Native950Achievements.complete(f.player,3634),"Practice Araxxor awards no challenges");
                b.setPractice(false);Native950AchievementAraxxor.completed(f.player,b);
                for(int task:new int[]{1248,3634,3636,3639})check(Native950Achievements.complete(f.player,task)!=failed,"Araxxor accepted outcome for "+task+", failed="+failed);
                check(!Native950Achievements.complete(f.player,3635)&&!Native950Achievements.complete(f.player,3638),"Darkness path cannot award acid challenges");
            }finally{b.close();Native950Instances.release(session.instance());}
        }
    }
    private static void skillMilestones()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            int count=0;
            for(Definition d:Native950AchievementDefinitions.all().values()){
                if(!d.visible()||d.completion.size()!=1||d.completion.get(0).kind!=Kind.SKILL)continue;
                Condition c=d.completion.get(0);check(c.ids.length==1,"Single earned skill for "+d.id);
                int skill=c.ids[0],xp=Skills.getXPForLevel(skill,c.target);
                check(c.target<=Skills.getLevelCap(skill),"Native level cap reaches "+d.name);
                f.player.getSkills().setXpWithoutRefresh(skill,xp-1);
                f.player.getSkills().setLevelWithoutRefresh(skill,c.target+20);
                check(!Native950Achievements.complete(f.player,d.id),"Boosted level below XP threshold cannot earn "+d.name);
                f.player.getSkills().setXpWithoutRefresh(skill,xp);
                f.player.getSkills().setLevelWithoutRefresh(skill,1);
                check(Native950Achievements.complete(f.player,d.id),"Exact XP threshold earns "+d.name+" even with drained stat");
                f.player.getSkills().setXpWithoutRefresh(skill,0);count++;
            }
            check(count==394,"All 394 actual skill milestones checked");
            for(int[] row:Native950AchievementSkills.VIRTUAL){
                int task=row[0],skill=row[1],target=get(task).completion.get(0).target,xp=Skills.getXPForLevel(skill,target);
                f.player.getSkills().setXpWithoutRefresh(skill,xp-1);Native950AchievementSkills.publish(f.player);
                check(!Native950Achievements.complete(f.player,task),"Virtual milestone rejects one XP short "+task);
                f.player.getSkills().setXpWithoutRefresh(skill,xp);Native950AchievementSkills.publish(f.player);
                check(Native950Achievements.complete(f.player,task),"Virtual milestone accepts exact earned XP "+task);
                f.player.getSkills().setXpWithoutRefresh(skill,0);Native950AchievementSkills.publish(f.player);
                check(!Native950Achievements.complete(f.player,task),"Virtual milestone reconstructs actual XP after reset "+task);
            }
            for(int skill=0;skill<Skills.SKILL_COUNT;skill++)f.player.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,99));
            Native950AchievementSources.publish(f.player);
            check(Native950Achievements.complete(f.player,1781),"All 29 earned level99 skills satisfy Max Cape");
            check(!Native950Achievements.complete(f.player,3164),"Level99 does not satisfy Master Max Cape");
            for(int skill=0;skill<Skills.SKILL_COUNT;skill++)f.player.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,120));
            Native950AchievementSources.publish(f.player);
            check(Native950Achievements.complete(f.player,3164),"All real and virtual level120 milestones satisfy Master Max Cape");
            f.player.getSkills().setXpWithoutRefresh(Skills.AGILITY,Skills.getXPForLevel(Skills.AGILITY,120)-1);
            Native950AchievementSources.publish(f.player);
            check(!Native950Achievements.complete(f.player,3164),"Master Max Cape requires every skill");
        }
    }
    private static boolean step(Native950ProductionThirdPassAcceptance.Fixture f,int task,int step){
        return Native950Achievements.evaluate(f.player).satisfied(get(task).completion.get(step));
    }
    private static void events()throws Exception{
        check(Native950AchievementEvents.rules().size()==405,"Every reviewed item binding loads against its exact cache label");
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            f.give(315,1);f.button(315,1);f.run(2);
            Native950AchievementEvents.miningSwing(f.player,2475,true);
            check(!Native950Achievements.complete(f.player,2792),"Dwarven ramhammer cannot earn Suity Level Maximum");
            Native950AchievementEvents.miningSwing(f.player,2474,false);
            check(!Native950Achievements.complete(f.player,2792),"Mining swing below 2475 cannot earn Suity Level Maximum");
            Native950AchievementEvents.miningSwing(f.player,2475,false);
            check(Native950Achievements.complete(f.player,2792),"Exact 2475 single-swing damage completes Suity Level Maximum");
            check(f.amount(315)==0&&step(f,339,1),"Eating shrimp through the encrypted backpack action records Fishy Dishes");
            check(!step(f,339,0)&&!Native950Achievements.complete(f.player,339),"One fish never grants the other fish or the whole achievement");
            byte[] journal=Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG);
            f.nativeButton(1473,5,0,315);f.run(2);
            check(Arrays.equals(journal,Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG)),"Stale food slot does not change the journal");
            f.clear();f.give(536,1);f.button(536,1);f.run(3);
            check(f.amount(536)==0&&step(f,2807,14),"Manual dragon bone burial records Bury All");
            check(!step(f,2807,1),"Dragon bone burial never grants ordinary bones");
            Native950AchievementEvents.produced(f.player,Skills.CRAFTING,new Item[]{new Item(1623)},new Item[]{new Item(1607)});
            check(step(f,2517,3)&&!step(f,2517,4),"Cutting a sapphire sets precisely its checklist bit");
            Native950AchievementEvents.produced(f.player,Skills.CRAFTING,new Item[]{new Item(1)},new Item[]{new Item(1605)});
            check(!step(f,2517,4),"Obtaining a gem without cutting its raw input gives no credit");
            Native950AchievementEvents.burned(f.player,1511);Native950AchievementEvents.burned(f.player,1515);
            check(step(f,2659,0)&&step(f,2659,10)&&!step(f,2659,1),"Multiple packed varbit checklist entries preserve siblings");
            Native950AchievementEvents.eaten(f.player,60682);
            check(step(f,339,31)&&step(f,339,1),"Fish bit31 preserves lower bits and evaluates unsigned");
            Native950AchievementEvents.runes(f.player,new Item[]{new Item(556,0)});
            check(!step(f,2824,0),"Zero successful rune output earns nothing");
            Native950AchievementEvents.runes(f.player,new Item[]{new Item(556,28)});
            check(step(f,2824,0)&&!step(f,2824,1),"Actual rune type earns its own altar entry");
            Native950AchievementEvents.mined(f.player,59205);
            check(step(f,4041,20)&&!step(f,4041,21),"Porcelain mining earns only porcelain");
            Native950AchievementEvents.mined(f.player,436);
            check(!step(f,2787,0),"Copper alone does not complete copper and tin");
            Native950AchievementEvents.mined(f.player,438);
            check(step(f,2787,0),"Both mined copper and tin complete the combined entry");
            Native950AchievementEvents.runeBatch(f.player,558,140,false);
            check(!step(f,681,0),"Pouched essence cannot complete the backpack-only rune milestone");
            Native950AchievementEvents.runeBatch(f.player,558,139,true);
            check(!step(f,681,0),"Rune batch below140 does not complete Mass Production");
            Native950AchievementEvents.runeBatch(f.player,558,140,true);
            check(step(f,681,0),"140 mind runes from backpack essence complete Mass Production");
            check(!Native950AchievementEvents.oresome(f.player),"Ore box bonus starts locked");
            int[] ores={436,438,440,453,447,449,44820,451,44822,44824,44826,44828,21778,44830,44832};
            for(int ore:ores)Native950AchievementEvents.mined(f.player,ore,100);
            check(Native950AchievementEvents.oresome(f.player)&&Native950Achievements.complete(f.player,2783),"All fifteen ore counters unlock Everything Is Oresome");
            Native950AchievementEvents.mined(f.player,436,Integer.MAX_VALUE);
            check(Native950AchievementEvents.decode(Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG)).get(2783<<16)==100,"Large quantities saturate the ore target without overflow");
            f.give(44779,1);
            check(Native950OreBox.capacity(f.player,Native950OreBox.held(f.player),Native950MiningData.boxItem(436))==120,"Completed Oresome gives twenty extra slots even before the level bonus");
            f.level(Skills.MINING,99);
            check(Native950OreBox.capacity(f.player,Native950OreBox.held(f.player),Native950MiningData.boxItem(436))==140,"Oresome stacks with the level capacity bonus");
            Native950AchievementEvents.harvested(f.player,199);Native950AchievementEvents.harvested(f.player,259);
            check(step(f,2589,0)&&step(f,2589,7)&&!step(f,2589,4),"Grimy and cape-cleaned herb harvests credit their own species");
            Native950DndJadinko.caught(f.player,"Common jadinko");
            check(step(f,2723,3)&&!step(f,2723,4),"Genuine jadinko catch hook updates its permanent checklist");
            Native950AchievementEvents.stall(f.player,"stall_zanaris_spirit");Native950AchievementEvents.stall(f.player,"seed_draynor");
            check(step(f,2908,16)&&step(f,2908,6)&&!step(f,2908,19),"Stall variants retain separate type entries");
            Native950AchievementEvents.runes(f.player,new Item[]{new Item(55339,1)});
            check(step(f,3395,0)&&!step(f,3457,0),"Necrotic rune diaries distinguish flesh from miasma");
            byte[] saved=Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG);
            check(Arrays.equals(saved,Native950AchievementEvents.encode(Native950AchievementEvents.decode(saved))),"Event journal round trips exactly");
            f.player.getVarsManager().setVar(8225,0);
            Native950AchievementEvents.publish(f.player);
            check(step(f,339,1)&&step(f,339,31),"Saved journal reconstructs progress after variable reset");
        }
    }
    private static void necromancy()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Native950AchievementNecromancy.crafted(f.player);
            check(!Native950Achievements.complete(f.player,3357),"Fresh forge history never grants equipment achievements");
            for(int item:Native950NecromancyCrafted.gated()){f.clear();f.give(item,1);Native950AchievementNecromancy.crafted(f.player);}
            Native950AchievementNecromancy.crafted(f.player);
            check(!Native950Achievements.complete(f.player,3357),"Owning bought gear never counts as crafting it");
            f.clear();
            for(int item:Native950NecromancyCrafted.gated())Native950NecromancyStorage.recordCrafted(f.player,item);
            Native950AchievementNecromancy.crafted(f.player);
            for(int task=3357;task<=3370;task++)check(Native950Achievements.complete(f.player,task),"Saved forge history restores complete tier set "+task);
            check(Native950Achievements.complete(f.player,3388)&&Native950Achievements.complete(f.player,3398),"Forged tier20 and50 pieces also satisfy the diary milestones");
            for(Native950Rituals.Ritual ritual:Native950Rituals.rituals())Native950AchievementNecromancy.completed(f.player,ritual);
            check(Native950Achievements.complete(f.player,3373)&&Native950Achievements.complete(f.player,3380),"Every core ritual maps to the corresponding UI checklist");
            check(Native950Achievements.complete(f.player,3389),"Communion with a memento records Mourning Ritual");
            Native950Rituals.State state=Native950Rituals.state(f.player);
            Native950AchievementNecromancy.disturbance(f.player);
            check(!Native950Achievements.complete(f.player,3381),"No disturbance achievement without a running ritual");
            state.active=Native950Rituals.rituals().get(0);
            Native950AchievementNecromancy.started(f.player,state);
            for(int i=0;i<5;i++)Native950AchievementNecromancy.disturbance(f.player);
            check(Native950Achievements.complete(f.player,3381)&&!Native950Achievements.complete(f.player,3461),"Five disturbances satisfy the first diary but not the six-event milestone");
            Native950AchievementNecromancy.started(f.player,state);
            Native950AchievementNecromancy.disturbance(f.player);
            check(!Native950Achievements.complete(f.player,3461),"Disturbances from separate rituals cannot be combined");
            for(int i=0;i<5;i++)Native950AchievementNecromancy.disturbance(f.player);
            check(Native950Achievements.complete(f.player,3461),"Six disturbances in one ritual complete the milestone");
            f.clear();
            check(Native950NecromancyStorage.depositAll(f.player)==0&&!step(f,3378,0),"Empty focus storage action never grants deposit credit");
            f.give(526,1);
            check(Native950NecromancyStorage.depositAll(f.player)==1&&!step(f,3378,0),"Remote focus helper preserves custody but cannot award an Um-site diary; actual site tested separately");
        }
    }
    private static void gathering()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Native950AchievementEvents.woodcut(f.player,1515,0);
            check(!step(f,920,0),"Zero logs do not count as a yew harvest");
            Native950AchievementEvents.woodcut(f.player,1515,4);
            check(!step(f,920,0),"Four yew logs remain below the five-log target");
            Native950AchievementEvents.woodcut(f.player,1515,1);
            check(step(f,920,0),"Five yew logs complete the counter");
            Native950AchievementEvents.woodcut(f.player,6333,1);
            check(step(f,752,0)&&!step(f,753,0),"Teak harvest does not count as mahogany");
            Native950AchievementEvents.fished(f.player,359,false);
            check(!step(f,722,0),"Harpooned tuna do not count as barehand catches");
            Native950AchievementEvents.fished(f.player,359,true);
            check(step(f,722,0),"Actual barehanded tuna completes Fish Fingers");
        }
    }
    private static void summoning()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            f.level(Skills.SUMMONING,99);
            List<Native950Production.Recipe> infusions=new ArrayList<>(Native950Summoning.recipes());infusions.addAll(Native950PigSummoning.recipes());
            List<String> missing=new ArrayList<>();
            for(Native950AchievementEvents.Rule rule:Native950AchievementEvents.rules())if(rule.event==Native950AchievementEvents.Event.SUMMON){
                boolean found=false;for(Native950Production.Recipe candidate:infusions)if(candidate.produced()[0].getId()==rule.item&&candidate.usesInput(rule.input))found=true;
                if(!found)missing.add(rule.label+"("+rule.item+")");
            }
            check(missing.isEmpty(),"Every achievement pouch has a working infusion recipe: "+missing);
            for(Native950AchievementEvents.Rule rule:Native950AchievementEvents.rules())if(rule.event==Native950AchievementEvents.Event.SUMMON){
                Native950Production.Recipe recipe=null;
                for(Native950Production.Recipe candidate:infusions)
                    if(candidate.produced()[0].getId()==rule.item&&candidate.usesInput(rule.input)){recipe=candidate;break;}
                check(recipe!=null,"Infusion recipe exists for "+rule.label);
                f.clear();for(Item item:recipe.consumed())f.give(item.getId(),item.getAmount());
                check(recipe.complete(f.player,99),"Real infusion transaction succeeds for "+rule.label);
                check(step(f,rule.task,rule.step),"Infusion records the precise pouch checklist entry for "+rule.label);
            }
            for(int task=2891;task<=2895;task++)check(Native950Achievements.complete(f.player,task),"All infused pouches complete charm family "+task);
            check(Native950Achievements.complete(f.player,2890),"The five pouch checklists complete Charmer Chameleon");
        }
    }
    private static void farm()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Native950PofState state=Native950PofState.of(f.player);
            state.beans=1000;Native950PofState.save(f.player,state);
            check(Native950Achievements.complete(f.player,2601)&&!Native950Achievements.complete(f.player,2602),"Committed farm earnings advance Bean Counter precisely");
            state.beans=0;Native950PofState.save(f.player,state);
            check(Native950Achievements.complete(f.player,2601),"Spending beans preserves the lifetime milestone");
            state.beans=9000;Native950PofState.save(f.player,state);Native950PofState.save(f.player,state);
            check(Native950Achievements.complete(f.player,2602)&&!Native950Achievements.complete(f.player,2603),"New earnings accumulate once across spending and repeated saves");
            state.cured=99;Native950PofState.save(f.player,state);Native950Achievements.refresh(f.player);
            check(!Native950Achievements.complete(f.player,2607),"Ninety-nine cures do not complete Animal Whisperer");
            state.cured=100;Native950PofState.save(f.player,state);Native950Achievements.refresh(f.player);
            check(Native950Achievements.complete(f.player,2607),"One hundred saved cures complete Animal Whisperer");
            Native950PofBreedingLogUi.catalogue();
            for(Native950PofBreedingLogUi.Row row:Native950PofBreedingLogUi.ROWS){for(int breed:row.breeds)state.markBred(breed);if(row.shiny)state.markShiny(row.species);}
            Native950PofState.save(f.player,state);Native950Achievements.refresh(f.player);
            for(int task:new int[]{2592,2593,2594,2595,2596,2597,2598,2599,2600,2631,2632,2633,2634,2635,2636,2637,2638,2639,2640,2641,2642,2643,2644})check(Native950Achievements.complete(f.player,task),"Saved births reconstruct the full species checklist "+task);
        }
    }
    private static void farmMilestones()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Native950PofState state=Native950PofState.of(f.player);
            state.tutorial=Native950PofTutorial.BREED;Native950PofState.save(f.player,state);Native950Achievements.refresh(f.player);
            check(!Native950Achievements.complete(f.player,2605),"Final tutorial step remains incomplete until finished");
            state.tutorial=Native950PofTutorial.DONE;state.cowsCleaned=19;state.achievementFlags=1;
            state.deeds[1]=state.deeds[2]=2;state.deeds[3]=1;state.totemsOwned=6;
            state.unlocks|=Native950PofState.U_BANK_CHEST|Native950PofState.U_NOTED|Native950PofState.U_SEASONALISER|Native950PofState.U_MULTI_SMALL|Native950PofState.U_MULTI_MEDIUM|Native950PofState.U_MULTI_LARGE;
            Native950PofState.save(f.player,state);Native950Achievements.refresh(f.player);
            check(Native950Achievements.complete(f.player,2605),"Completed farm tutorial restores achievement");
            check(Native950PofFarm.varbits(state).get(41815)==7,"Farm NPC publication preserves completed tutorial");
            check(!Native950Achievements.complete(f.player,2606),"Both large deeds are required despite duplicate cache condition ids");
            check(!Native950Achievements.complete(f.player,2618)&&Native950Achievements.complete(f.player,2619),"Adopted yak persists while nineteen cow cleanups remain incomplete");
            state.cowsCleaned=20;state.deeds[3]=2;Native950PofState.save(f.player,state);Native950Achievements.refresh(f.player);
            check(Native950Achievements.complete(f.player,2606)&&Native950Achievements.complete(f.player,2618),"All market upgrades and twenty cow cleanups complete");
            Native950PofState.Animal cow=new Native950PofState.Animal();cow.breed=41;cow.stage=Native950PofData.ADULT;
            // Select the real cow breed rather than depending on an old numeric catalogue order.
            for(Native950PofData.Breed breed:Native950PofData.BREEDS)if(breed.species==Native950PofData.COW){cow.breed=breed.index;break;}
            Native950PofState.Pen pen=state.pens[4];pen.animals.add(cow);
            Native950PofFarm.muck(pen,4,new Random(){@Override public int nextInt(int bound){return 0;}});
            check(pen.cowMuck[0],"Cow pile records its actual origin");pen.animals.clear();
            Native950PofState restored=Native950PofState.decode(state.encode());
            check(restored.pens[4].cowMuck[0]&&restored.cowsCleaned==20,"Cow origin survives removing the cow and save/reload");
            int extension=14;for(Native950PofState.Pen row:state.pens)extension+=row.cowMuck.length;
            byte[] old=Arrays.copyOf(state.encode(),state.encode().length-extension);old[0]=3;
            Native950PofState legacy=Native950PofState.decode(old);
            check(legacy.cowsCleaned==0&&!legacy.pens[4].cowMuck[0],"Legacy manure never invents cow-specific history");
        }
    }
    private static void namedFarmAnimals()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Native950PofState state=Native950PofState.of(f.player);state.tutorial=Native950PofTutorial.DONE;
            Native950PofState.Animal malcolm=new Native950PofState.Animal();malcolm.breed=Native950PofData.BREED_ROOSTER;malcolm.stage=Native950PofData.ADULT;malcolm.shiny=true;
            int named=-1;for(int i=0;i<32;i++){malcolm.name=i;if("Malcolm".equals(Native950PofObjVars.name(malcolm))){named=i;break;}}
            check(named>=0,"Malcolm resolves from the paired name enum");malcolm.name=named;
            f.player.getInventory().items.set(0,Native950PofItems.item(malcolm));
            check(!Native950Pof.lifeFoundAWay(f.player,state),"Malcolm without Chaotic is not handed in");
            malcolm.traits[0]=Native950PofData.traitId("Chaotic");f.player.getInventory().items.set(1,Native950PofItems.item(malcolm));
            check(Native950Pof.lifeFoundAWay(f.player,state),"Granny accepts the exact shiny named chicken with Chaotic");
            check(f.player.getInventory().getItem(0)!=null&&f.player.getInventory().getItem(1)==null,"Hand-in consumes only the qualifying animal");
            Native950Achievements.refresh(f.player);check(step(f,2613,0),"Malcolm hand-in persists the achievement");
            check(!Native950Pof.lifeFoundAWay(f.player,state),"Completed Malcolm hand-in cannot consume a second animal");
            for(int season=1;season<=4;season++){
                state.unlocks|=Native950PofState.U_SEASONALISER;state.season=season;Native950PofState.save(f.player,state);
                f.player.setLocation(new com.rs.game.WorldTile(2646,3357,0));
                Native950RegionMusicCatalog.Track track=Native950Pof.seasonalMusic(f.player,null);
                check(track!=null,"Farm season selects a real music track");Native950MusicPlayer.unlock(f.player,track.trackId,track.name);
            }
            Native950Achievements.refresh(f.player);check(Native950Achievements.complete(f.player,2608),"All four actual seasonal tracks complete Four Seasons");
            f.player.setLocation(new com.rs.game.WorldTile(3217,3258,0));check(Native950Pof.seasonalMusic(f.player,null)==null,"Outside the farm uses ordinary regional music");
            Native950PofState birth=new Native950PofState();birth.tutorial=Native950PofTutorial.DONE;
            Native950PofState.Animal hen=new Native950PofState.Animal(),rooster=new Native950PofState.Animal();
            hen.breed=Native950PofData.BREED_WHITE_HEN;hen.female=true;rooster.breed=Native950PofData.BREED_ROOSTER;
            hen.stage=rooster.stage=Native950PofData.ADULT;hen.health=rooster.health=hen.happiness=rooster.happiness=100;
            hen.traits[1]=rooster.traits[1]=Native950PofData.traitId("Evil");birth.pens[6].animals.add(hen);birth.pens[6].animals.add(rooster);birth.pens[6].fails=5;
            Native950PofFarm.breed(birth,6,Native950Pof.now(),new Random(){public int nextInt(int n){return 0;}public boolean nextBoolean(){return true;}public double nextDouble(){return 0.99;}},new ArrayList<Native950PofFarm.Event>());
            check((birth.achievementFlags&2)!=0,"Actual Evil-trait chicken birth records Bad Egg");Native950PofState.save(f.player,birth);Native950Achievements.refresh(f.player);check(step(f,2621,0),"Bad Egg survives the farm save");
        }
    }
    private static void divinationAndRunespan()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            f.level(Skills.DIVINATION,99);
            int[] items={29275,29239,1521},tasks={2526,2527,2530};
            for(int n=0;n<items.length;n++){
                Native950Production.Recipe recipe=Native950DivinationProducts.recipe(items[n]);f.clear();
                check(!Native950DivinationWeaving.complete(f.player,recipe)&&!step(f,tasks[n],0),"Unpaid weaving cannot award "+tasks[n]);
                for(Item input:recipe.consumed())f.give(input.getId(),input.getAmount());
                check(Native950DivinationWeaving.complete(f.player,recipe)&&step(f,tasks[n],0),"Actual weaving transaction awards "+tasks[n]);
            }
            Native950AchievementEvents.runespanNode(f.player,"Air essling");
            check(!Native950Achievements.complete(f.player,2825),"Creature names do not complete node checklist");
            for(Native950Runespan.Node node:Native950Runespan.Node.values())Native950AchievementEvents.runespanNode(f.player,node.name());
            check(Native950Achievements.complete(f.player,2825),"Every current Runespan node maps to the energy checklist");
            Native950RunespanPoints.set(f.player,Native950RunespanPoints.PORTAL_REDIRECT,true);Native950Achievements.refresh(f.player);
            check(Native950Achievements.complete(f.player,2827),"Saved portal purchase restores Rinsit Transit");
        }
    }
    private static void slayerAchievements()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Native950AchievementEvents.slayerTaskCompleted(f.player,8462);
            check(step(f,2852,0)&&!step(f,2852,1),"Spria starts the ordered Slayer checklist");
            Native950AchievementEvents.slayerTaskCompleted(f.player,1597);
            check(!step(f,2852,0),"Skipping Jacquelyn resets the consecutive sequence");
            byte[] reset=Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG);
            f.player.getVarsManager().setVarBit(37142,2047);Native950AchievementEvents.publish(f.player);
            check(!step(f,2852,0)&&Arrays.equals(reset,Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG)),"Saved reset restores zero progress without changing the journal");
            for(int master:new int[]{8461,27734,1597,8465,1598,7780,8467,9085,20112,6537,26558})Native950AchievementEvents.slayerTaskCompleted(f.player,master);
            check(Native950Achievements.complete(f.player,2852),"All eleven consecutive masters complete Order of Slayers");
            Native950AchievementEvents.slayerTaskCompleted(f.player,8462);check(Native950Achievements.complete(f.player,2852),"Later tasks retain the completed sequence");
            Native950SlayerRewards.Learn[] learns={Native950SlayerRewards.Learn.RING_CRAFTING,Native950SlayerRewards.Learn.HELM_CRAFTING,Native950SlayerRewards.Learn.QUICK_BLOWS,Native950SlayerRewards.Learn.FUSE_RINGS,Native950SlayerRewards.Learn.FEROCIOUS};
            for(Native950SlayerRewards.Learn learn:learns)Native950SlayerRewards.set(f.player,learn,true);
            Native950Achievements.refresh(f.player);check(!Native950Achievements.complete(f.player,2853),"Delivery checklist still requires broad ammunition unlock");
            f.player.setNative950FletchingUnlocks(1);Native950Achievements.refresh(f.player);
            check(Native950Achievements.complete(f.player,2853)&&Native950Achievements.complete(f.player,2851),"Saved Slayer purchases restore both unlock achievements");
        }
    }
    private static void agilityAchievements()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            f.level(Skills.AGILITY,99);
            Native950AgilityCourses.Course course=Native950AgilityCourses.course(Native950AgilityCourses.BARBARIAN);
            Native950AgilityCourses.complete(f.player,course.id,course.lastStage);
            Native950Achievements.refresh(f.player);
            check(!step(f,2241,6)&&!Native950Achievements.complete(f.player,719),"Skipping to the last Barbarian obstacle awards no lap achievement");
            for(int stage=0;stage<=course.lastStage;stage++)Native950AgilityCourses.complete(f.player,course.id,stage);
            Native950Achievements.refresh(f.player);
            check(step(f,2241,6)&&Native950Achievements.complete(f.player,719),"Ordered Barbarian lap fills only its course entry");
            check(!step(f,2241,15),"Basic course never counts as the advanced course");
            Native950AchievementAgility.IslandRun mixed=new Native950AchievementAgility.IslandRun();
            for(int i=0;i<26;i++)mixed.step(i,1000+i,1001+i);
            check(mixed.step(40,2000,2001)==0&&mixed.count==1,"A gap resets the directional island lap");
            mixed.step(39,2002,2003);mixed.step(40,2004,2005);
            check(mixed.count==1&&mixed.direction==0,"Turning around resets the directional lap");
            String priorClock=System.getProperty(com.rs.utils.Utils.TEST_CLOCK_PROPERTY);System.setProperty(com.rs.utils.Utils.TEST_CLOCK_PROPERTY,"true");
            try{
                for(int stage=0;stage<52;stage++){
                    Native950AgilityCourses.Obstacle row=Native950AgilityCourses.row(Native950AgilityCourses.ANACHRONIA,stage);
                    Native950AchievementAgility.started(f.player,row);
                    if(stage==0)com.rs.utils.Utils.advanceClockForTests(420001);
                    Native950AgilityCourses.complete(f.player,row,false);
                }
                check(step(f,1851,1)&&!step(f,1851,0)&&!Native950Achievements.complete(f.player,1849),"A slow counter-clockwise lap earns its direction but not the seven-minute achievement");
                for(int stage=51;stage>=0;stage--){
                    Native950AgilityCourses.Obstacle row=Native950AgilityCourses.row(Native950AgilityCourses.ANACHRONIA,stage);
                    Native950AchievementAgility.started(f.player,row);Native950AgilityCourses.complete(f.player,row,false);
                }
                check(Native950Achievements.complete(f.player,1851)&&Native950Achievements.complete(f.player,1849),"A fast clockwise lap completes both directions and In A Flash");
            }finally{if(priorClock==null)System.clearProperty(com.rs.utils.Utils.TEST_CLOCK_PROPERTY);else System.setProperty(com.rs.utils.Utils.TEST_CLOCK_PROPERTY,priorClock);}

            Native950AgilityProgress.recordLap(f.player,Native950AgilityCourses.BARBARIAN_ADVANCED);
            check(!Native950Achievements.complete(f.player,727),"Advanced lap without agile top awards no clothing milestone");
            f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_CHEST,new Item(14936));
            Native950AgilityProgress.recordLap(f.player,Native950AgilityCourses.BARBARIAN_ADVANCED);
            check(Native950Achievements.complete(f.player,727),"Worn agile top is checked at the completed advanced lap");
            Native950AgilityProgress.set(f.player,Native950AgilityProgress.PERFECT_GNOME_ADVANCED,249);
            Native950AgilityProgress.set(f.player,Native950AgilityProgress.PERFECT_BARBARIAN_ADVANCED,250);
            Native950Achievements.refresh(f.player);check(!Native950Achievements.complete(f.player,2240),"249 perfect Gnome laps cannot unlock both agile rewards");
            Native950AgilityProgress.set(f.player,Native950AgilityProgress.PERFECT_GNOME_ADVANCED,250);
            Native950Achievements.refresh(f.player);check(Native950Achievements.complete(f.player,2240),"Saved250 perfect laps in both courses restore the agile rewards achievement");
        }
    }
    private static void underworld()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            f.level(Skills.NECROMANCY,20);Native950Production.Recipe ink=null;
            for(Native950Production.Recipe r:Native950NecromancyAssets.inksAndCandles())for(Item item:r.produced())if(item.getId()==55595)ink=r;
            check(ink!=null,"Regular ghostly ink has a native recipe");
            f.give(55599,40);f.give(592,2);f.give(227,2);
            check(ink.complete(f.player)&&!step(f,3386,0),"Ink made outside Um does not satisfy its diary");
            f.player.setLocation(Native950Necromancy.UM_SMITHY);
            check(ink.complete(f.player)&&step(f,3386,0),"Real regular ink production in Um satisfies its diary");
            Native950AchievementEvents.produced(f.player,Skills.HERBLORE,new Item[0],new Item[]{new Item(55310)});
            check(step(f,3390,0),"Regular Necromancy potion production in Um satisfies its diary");
            Native950Necromancy.buy(f.player,55337,10,1);
            check(!step(f,3377,0),"An unaffordable Lupe purchase awards nothing");
            f.give(995,10);Native950Necromancy.buy(f.player,55337,10,1);
            check(f.amount(995)==0&&f.amount(55337)==1&&step(f,3377,0),"A committed Soul Supplies purchase records the diary");
            com.rs.game.npc.NPC troll=com.rs.game.npc.NPC.createNative950(30426,new com.rs.game.WorldTile(1180,2008,0),1);
            Native950AchievementNecromancy.killed(f.player,troll,10,Native950CombatStyles.MELEE);
            check(!step(f,3382,0),"A melee troll kill is not a Necromancy kill");
            Native950AchievementNecromancy.killed(f.player,troll,10,Native950CombatStyles.NECROMANCY);
            check(step(f,3382,0),"Necromancy credit on a Trollgrav ghostly troll satisfies the diary");
        }
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("achievement-selene",new com.rs.game.WorldTile(1147,1733,1))){
            com.rs.game.npc.NPC selene=com.rs.game.npc.NPC.createNative950Diagnostic(30340,new com.rs.game.WorldTile(1147,1732,1));
            com.rs.game.World.addNative950Npc(selene);com.rs.game.World.updateEntityRegion(selene);
            try{
                f.approachNpc(selene);f.player.getSkills().setXpWithoutRefresh(Skills.PRAYER,Skills.getXPForLevel(Skills.PRAYER,10));
                f.npcClick(selene,1);f.run(2);f.response(1188,8);f.run(2);
                check(Native950Achievements.complete(f.player,3384),"Encrypted Selene lesson completes A Prayer for the Dying");
                check(!Native950Selene.learn(f.player,0),"Repeated initial lesson gives no new unlock");
                check(!Native950Selene.learn(f.player,1),"Low Necromancy cannot learn Sanctity");
                f.player.getSkills().setXpWithoutRefresh(Skills.NECROMANCY,Skills.getXPForLevel(Skills.NECROMANCY,90));
                Native950AchievementSources.bit(f.player,11319,8);
                check(Native950Selene.learn(f.player,1)&&Native950Selene.learn(f.player,2)&&Native950Achievements.complete(f.player,3375),"Eligible Selene lessons fill all eight prayer checklist entries");
                f.give(39584,2);check(!Native950Selene.learn(f.player,3)&&f.amount(39584)==2,"Ruination refuses below95 without consuming its codex");
                f.player.getSkills().setXpWithoutRefresh(Skills.NECROMANCY,Skills.getXPForLevel(Skills.NECROMANCY,95));
                f.npcClick(selene,1);f.run(2);f.response(1188,23);f.run(2);f.response(1188,13);f.run(2);
                check(f.amount(39584)==2&&!f.player.getPrayer().hasCodexPrayer(3),"Declining Selene's codex confirmation preserves the item");
                f.npcClick(selene,1);f.run(2);f.response(1188,23);f.run(2);f.response(1188,8);f.run(2);
                check(f.amount(39584)==1&&f.player.getPrayer().hasCodexPrayer(3),"Confirmed Ruination consumes exactly one real codex");
                f.response(1188,8);f.run(2);check(f.amount(39584)==1,"Stale Selene response cannot consume a second codex");
            }finally{com.rs.game.World.removeNative950Npc(selene);}
        }
    }
    private static void abilityUnlocks()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            check(!step(f,1780,16),"Reprisal achievement starts locked");
            f.give(37630,1);f.run(2);f.button(37630,1);f.drain();
            check(f.amount(37630)==0&&step(f,1780,16),"Reading the real Reprisal codex updates server achievement input");
            check(!step(f,1780,13),"Reprisal never grants Onslaught");
            check(!Native950Achievements.complete(f.player,2220),"Ultimate Codex begins locked");
            f.give(31379,1);f.run(2);f.button(31379,1);f.drain();
            check(f.amount(31379)==0&&Native950Achievements.complete(f.player,2220),"Reading Codex Ultimatus consumes it and awards its achievement");
            check(step(f,1780,0)&&step(f,1780,1)&&step(f,1780,2),"Ultimatus unlocks all three corresponding checklist entries");
            f.level(Skills.NECROMANCY,99);
            Native950NecromancyAbilityExpansion.Talent first=Native950NecromancyAbilityExpansion.TALENTS.get(0);
            check(!Native950NecromancyAbilityExpansion.learn(f.player,first),"No souls means no learned talent");
            Native950Rituals.state(f.player).souls=35000;
            check(!Native950NecromancyAbilityExpansion.learn(f.player,first),"No talent points means no learned talent");
            Native950NecromancyAbilityExpansion.awardExperience(f.player,Native950NecromancyAbilityExpansion.xpForPoints(21)/10.0);
            for(Native950QuestCatalog.Quest quest:Native950QuestCatalog.all())
                if(quest.name.equals("Rune Mythos")||quest.name.equals("Tomes of the Warlock")||quest.name.equals("The Temple at Senntisten")){
                    int completed=0;for(int[] var:quest.varps)completed=Math.max(completed,var[2]);for(int[] var:quest.varbits)completed=Math.max(completed,var[2]);
                    Native950QuestProgress.set(f.player,quest.key,completed,0);
                }
            for(Native950NecromancyAbilityExpansion.Talent talent:Native950NecromancyAbilityExpansion.TALENTS){
                check(!Native950Achievements.complete(f.player,3376),"Partial talent tree stays incomplete before "+talent.name);
                check(Native950NecromancyAbilityExpansion.learn(f.player,talent),"Actual talent purchase succeeds "+talent.name);
            }
            Native950Achievements.refresh(f.player);
            check(Native950Achievements.complete(f.player,3376)&&Native950NecromancyAbilityExpansion.availablePoints(f.player)==0,"All 21 learned talents spend their points and complete Talented in Necromancy");
            Native950AchievementSources.bit(f.player,32628,0);Native950AbilityUnlockBindings.refresh(f.player);
            check(step(f,1780,16),"Deduplicated client publication still restores server unlock state");
        }
    }
    private static void movementAchievement()throws Exception{
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            com.rs.game.player.Player p=f.player;f.level(Skills.AGILITY,99);f.level(Skills.MAGIC,99);f.level(Skills.RANGE,99);
            Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long b){return true;}public int damage(int n){return 0;}});
            combat.attach(p);Native950Abilities.attach(p);
            Native950MeleeAbilityExpansion.Steps collision=new Native950MeleeAbilityExpansion.Steps(){
                public boolean free(int plane,int x,int y){return com.rs.game.World.isFloorFree(plane,x,y);}
                public boolean step(int plane,int x,int y,int dx,int dy){return com.rs.game.World.checkWalkStep(plane,x,y,dx,dy,1);}
            };
            com.rs.game.WorldTile origin=null;
            search:for(int y=3220;y<3270;y++)for(int x=3205;x<3265;x++){
                if(!collision.free(0,x,y))continue;com.rs.game.WorldTile start=new com.rs.game.WorldTile(x,y,0);
                com.rs.game.WorldTile end=Native950MeleeAbilityExpansion.clipped(start,new com.rs.game.WorldTile(x,y+10,0),10,collision);
                if(end!=null&&end.getY()==y+1){origin=start;break search;}
            }
            check(origin!=null,"Paired map contains a real one-tile movement corridor");
            for(int mode=0;mode<3;mode++){
                combat.stop(p);Native950Abilities.reset(p);p.setNextForceMovement(null);p.setLocation(origin);p.setNextWorldTile(null);p.resetWalkSteps();p.resetMasks();com.rs.game.World.updateEntityRegion(p);
                p.setDirection(mode==1?0:8192);String ability=mode==1?"Escape":"Surge";
                Native950ActionBar.command(p,new String[]{"1",ability});f.nativeButton(1430,66,-1,-1);f.drain();
                Native950ForceMovement.Plan plan=p.getNextNative950ForceMovement();check(plan!=null&&plan.finalTile().getY()==origin.getY()+1,"Encrypted "+ability+" clips to one tile: origin="+origin+", plan="+(plan==null?"null":plan.finalTile())+", direction="+p.getDirection()+", active="+p.isActive()+", finished="+p.hasFinished()+", locked="+p.isLocked()+", force="+p.isNative950ForceMovementActive()+", tele="+p.hasTeleported()+", mounted="+Native950ActionBar.mounted(p)+", combat="+(p.getNative950Combat()!=null)+", remain="+Native950Abilities.remaining(p,Native950AbilityBook.byName(ability)));
                check(!Native950Achievements.complete(p,2762),"Queued movement has not yet awarded I Meant To Do That");
                if(mode==0)p.setNextForceMovement(null);
                com.rs.cores.CoresManager.getNative950Scheduler().tick();com.rs.cores.CoresManager.getNative950Scheduler().tick();f.run(2);
                check(Native950Achievements.complete(p,2762)==(mode==2),"Only an arrived one-tile Surge awards the achievement (mode "+mode+")");
            }
        }
    }
    private static Native950BossInstances.Session speedSession(com.rs.game.player.Player p){
        Native950Instances.Template template=Native950Instances.Template.timed("corporeal-beast",new com.rs.game.WorldTile(30,32,0),new Native950Instances.Copy(368,544,8,8,2,0,0,0,0));
        Native950BossInstanceSpec spec=Native950BossInstanceSpec.builder("corporeal-beast").template(template).arrival(Native950BCorporealBeast.ARRIVAL).exit(new com.rs.game.WorldTile(p)).onBuilt(s->{}).build();
        Native950BossInstances.Settings settings=new Native950BossInstances.Settings();settings.maxPlayers=1;
        Native950Instances.Instance instance=Native950Instances.enter(p,template,null);
        p.setLocation(instance.entryTile());p.setNextWorldTile(null);com.rs.game.World.updateEntityRegion(p);
        return new Native950BossInstances.Session("corporeal-beast",p.getUsername(),instance,spec,settings,Native950BossClock.now());
    }
    private static void bossSpeed()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            io.netty.channel.embedded.EmbeddedChannel channel=new io.netty.channel.embedded.EmbeddedChannel();
            com.rs.game.player.Player peer=com.rs.game.player.Player.createNative950("speed-peer",new com.rs.game.WorldTile(f.player),channel);
            Native950BossInstances.Session session=speedSession(f.player);
            try{
                for(Native950AchievementBossSpeed.Rule rule:Native950AchievementBossSpeed.RULES){
                    long edge=(rule.seconds*1000L+599)/600;
                    check(!rule.within(-1)&&!rule.within(edge)&&rule.within(edge-1)&&!rule.within(Long.MAX_VALUE),"Strict speed boundary and overflow: "+rule.task);
                    Native950BossModule module=new Native950BossModule(){public String key(){return rule.boss;}};
                    Native950BossBattle b=Native950BossBattle.open(module,Native950BossKey.of(rule.boss),session,null,Native950BossRandom.seeded(7));
                    try{
                        b.setHardMode(rule.hard);b.roster().admit(f.player);
                        Native950AchievementBossSpeed.completed(f.player,b);
                        check(!step(f,rule.task,0),"Unstarted clock cannot award "+rule.task);
                        b.resumeClock(edge);Native950AchievementBossSpeed.completed(f.player,b);
                        check(!step(f,rule.task,0),"Exact time limit cannot award "+rule.task);
                        b.resumeClock(edge-1);b.setPractice(true);Native950AchievementBossSpeed.completed(f.player,b);
                        check(!step(f,rule.task,0),"Practice cannot award "+rule.task);
                        b.setPractice(false);b.setRecordTime(false);Native950AchievementBossSpeed.completed(f.player,b);
                        check(!step(f,rule.task,0),"Untimed attempt cannot award "+rule.task);
                        b.setRecordTime(true);
                        if(rule.maxParty>0){
                            for(int i=0;i<rule.maxParty;i++){
                                com.rs.game.player.Player guest=com.rs.game.player.Player.createNative950("party-"+i,new com.rs.game.WorldTile(f.player),channel);
                                b.roster().admit(guest);b.roster().release(guest);
                            }
                            for(int i=0;i<Native950BossBattle.DAMAGE_EVENT_BOUND+1;i++)b.recordDamage(f.player,1);
                            Native950AchievementBossSpeed.completed(f.player,b);
                            check(!step(f,rule.task,0)&&!b.partyAtMost(f.player,rule.maxParty),"Departed oversized team cannot earn bounded-party timer "+rule.task);
                            b.resetParticipants();b.resumeClock(edge-1);
                        }
                        if(rule.privateSolo){session.settings().maxPlayers=2;Native950AchievementBossSpeed.completed(f.player,b);check(!step(f,rule.task,0),"Group-sized instance cannot award solo timer "+rule.task);session.settings().maxPlayers=1;}
                        b.roster().admit(peer);b.roster().release(peer);
                        Native950AchievementBossSpeed.completed(f.player,b);
                        check(step(f,rule.task,0)==!rule.solo,"Departed teammate affects solo requirement only: "+rule.task);
                        b.resetParticipants();b.resumeClock(edge-1);b.recordDamage(peer,1);
                        for(int i=0;i<Native950BossBattle.DAMAGE_EVENT_BOUND+1;i++)b.recordDamage(f.player,1);
                        check(!b.soloAttempt(f.player),"Damage history eviction cannot erase teammate "+rule.task);
                        b.resetParticipants();b.resumeClock(edge-1);Native950AchievementBossSpeed.completed(f.player,b);
                        check(step(f,rule.task,0),"Valid speed award "+rule.task);
                    }finally{b.close();}
                }
            }finally{Native950Instances.release(session.instance());channel.finishAndReleaseAll();}
        }
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Native950BossModule module=new Native950BossModule(){public String key(){return "corporeal-beast";}};
            Native950BossInstances.Session session=speedSession(f.player);
            Native950BossBattle b=Native950BossBattle.open(module,Native950BossKey.of(module.key()),session,null,Native950BossRandom.seeded(7));
            try{
                b.setLootPolicy(Native950BossLoot.Policy.custom((battle,npc,kit)->{}));b.roster().admit(f.player);
                com.rs.game.npc.NPC npc=b.place(8133,Native950BCorporealBeast.ARRIVAL);npc.addReceivedDamage(f.player,100);b.resumeClock(49);
                Native950BossRewards.death(npc,f.player);check(!step(f,3644,0),"Live NPC does not complete speed achievement");
                npc.setHitpoints(0);Native950BossRewards.death(npc,f.player);
                check(step(f,3643,0)&&step(f,3644,0),"Actual accepted Corporeal Beast death awards both speed tiers");
                byte[] earned=Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG);
                Native950BossRewards.death(npc,f.player);
                check(Arrays.equals(earned,Native950FeatureState.stored(f.player).get(Native950AchievementEvents.TAG)),"Duplicate death does not rewrite speed journal");
            }finally{b.close();Native950Instances.release(session.instance());}
        }
    }
    private static void enrageSpeed()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            for(Native950AchievementBossSpeed.EnrageRule rule:Native950AchievementBossSpeed.ENRAGE_RULES){
                Native950BossModule module=new Native950BossModule(){public String key(){return rule.boss;}};
                Native950BossBattle b=Native950BossBattle.open(module,Native950BossKey.of(rule.boss),null,null,Native950BossRandom.seeded(7));
                try{
                    long edge=(rule.seconds*1000L+599)/600;b.roster().admit(f.player);b.resumeClock(edge-1);
                    Native950AchievementBossSpeed.completed(f.player,b);check(!step(f,rule.task,0),"Unknown encounter enrage cannot award "+rule.task);
                    enrageState(b,rule.enrage-1);Native950AchievementBossSpeed.completed(f.player,b);check(!step(f,rule.task,0),"Fast kill below required enrage cannot award "+rule.task);
                    enrageState(b,rule.enrage);b.resumeClock(edge);Native950AchievementBossSpeed.completed(f.player,b);check(!step(f,rule.task,0),"Required enrage at exact time cannot award "+rule.task);
                    b.resumeClock(edge-1);b.setPractice(true);Native950AchievementBossSpeed.completed(f.player,b);check(!step(f,rule.task,0),"Practice enrage speed cannot award "+rule.task);
                    b.setPractice(false);Native950AchievementBossSpeed.completed(f.player,b);check(step(f,rule.task,0),"Same-attempt enrage and speed award "+rule.task);
                }finally{b.close();}
            }
            Native950Achievements.refresh(f.player);
            check(Native950Achievements.complete(f.player,4060)&&!Native950Achievements.complete(f.player,4061),"Real Amascut enrage milestones are persisted independently of selected mode");
            Native950BossEnrage.completed(f.player,"araxxor",200);Native950BossEnrage.completed(f.player,"telos",2000);
            Native950BZamorakRewards.put(f.player,Native950BZamorakRewards.BEST_GROUP,4000);Native950BZamorakRewards.put(f.player,Native950BZamorakRewards.BEST_SOLO,500);
            Native950Achievements.refresh(f.player);
            check(Native950Achievements.complete(f.player,1249)&&Native950Achievements.complete(f.player,1250)&&!Native950Achievements.complete(f.player,1251),"Araxxi saved best awards correct enrage thresholds");
            check(Native950Achievements.complete(f.player,1416)&&!Native950Achievements.complete(f.player,1417),"Telos 2000% awards only its own high-enrage flag");
            check(Native950Achievements.complete(f.player,3142)&&step(f,3143,0)&&!Native950Achievements.complete(f.player,3144),"Zamorak group best cannot award solo high-enrage flags");
        }
    }
    private static void enrageState(Native950BossBattle b,int enrage){
        if("zamorak".equals(b.key().key))b.setState(new Native950BZamorakFight(null,null,b,Native950BZamorakRules.Mode.HARD,enrage));
        else b.setState(new Native950BAmascutEncounter(null,b,enrage));
    }
    private static void combatAchievements()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            f.player.setLocation(new com.rs.game.WorldTile(1095,579,1));
            Native950AchievementEvents.legioTrip(f.player,0);Native950AchievementEvents.legioTrip(f.player,2);
            check(f.player.getVarsManager().getBitValue(37117)==5,"I Got This publishes partial per-Legio progress");
            Native950AchievementCombat.checkLocation(f.player);check(f.player.getVarsManager().getBitValue(37117)==5,"Moving within Ascension preserves trip progress");
            Native950FeatureState saved=Native950FeatureState.stored(f.player);f.player.getTemporaryAttributtes().clear();Native950FeatureState.restoreAfterReset(f.player,saved);Native950AchievementEvents.publish(f.player);
            check(f.player.getVarsManager().getBitValue(37117)==5,"Trip progress survives feature-state restore");
            f.player.setLocation(new com.rs.game.WorldTile(2498,2886,0));Native950AchievementCombat.checkLocation(f.player);
            check(f.player.getVarsManager().getBitValue(37117)==0&&!step(f,1348,0),"Leaving the monastery clears unfinished trip progress");
            f.player.setLocation(new com.rs.game.WorldTile(1095,579,1));for(int lab=0;lab<6;lab++)Native950AchievementEvents.legioTrip(f.player,lab);
            f.player.setLocation(new com.rs.game.WorldTile(2498,2886,0));Native950AchievementCombat.checkLocation(f.player);
            f.level(Skills.SLAYER,99);check(f.player.getVarsManager().getBitValue(37117)==63&&Native950Achievements.complete(f.player,1348),"A completed six-Legio trip remains earned after leaving");
        }
        for(Native950AchievementCombat.CleanRule rule:Native950AchievementCombat.CLEAN)try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            f.level(Skills.HITPOINTS,99);f.level(Skills.SLAYER,99);
            Native950BossInstances.Session session=speedSession(f.player);
            Native950BossModule module=new Native950BossModule(){public String key(){return rule.boss;}};
            Native950BossBattle b=Native950BossBattle.open(module,Native950BossKey.of(rule.boss),session,null,Native950BossRandom.scripted(.5));
            try{
                b.roster().admit(f.player);b.startClock();
                com.rs.game.npc.NPC boss=b.place(b.key().killIds[0],Native950BCorporealBeast.ARRIVAL);boss.addReceivedDamage(f.player,100);
                Native950BossAttack attack=Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name(rule.attacks[0]).range(0,0).hardness(Native950BossAttack.Hardness.HARD).build();
                Native950BossDamage.hazardHit(b,f.player,attack);
                Native950AchievementCombat.completed(f.player,b,boss);check(!step(f,rule.task,0),"Landed zero-damage mechanic fails no-hit challenge "+rule.task);
                if("rise-of-the-six".equals(rule.boss))check(!Native950Achievements.complete(f.player,3803),"One failed mechanic prevents same-attempt perfect encounter");
                b.resetParticipants();b.startClock();boss.addReceivedDamage(f.player,100);
                Native950AchievementCombat.landed(b,null,f.player,attack,true);
                b.setPractice(true);Native950AchievementCombat.completed(f.player,b,boss);check(!step(f,rule.task,0),"Practice refuses clean mechanic award "+rule.task);b.setPractice(false);
                Native950AchievementCombat.completed(f.player,b,boss);check(step(f,rule.task,0),"Clean attempt after reset awards "+rule.task);
                if("rise-of-the-six".equals(rule.boss))check(Native950Achievements.complete(f.player,3803),"Perfect encounter publishes its own grouped variable and all seven challenge awards");
            }finally{b.close();Native950Instances.release(session.instance());}
        }
        for(String key:new String[]{"har-aken","tztok-jad"})try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Native950BossInstances.Session session=speedSession(f.player);Native950BossModule module=new Native950BossModule(){public String key(){return key;}};
            Native950BossBattle b=Native950BossBattle.open(module,Native950BossKey.of(key),session,null,Native950BossRandom.seeded(1));
            try{
                b.roster().admit(f.player);b.startClock();int clean="har-aken".equals(key)?3711:3717,adds="har-aken".equals(key)?3710:3718;
                Native950AchievementCombat.completed(f.player,b,null);check(!step(f,clean,0)&&!step(f,adds,0),"Missing wave provenance cannot award "+key);
                Native950AchievementCombat.waveStarted(f.player,key,1);
                int failure="har-aken".equals(key)?Native950AchievementCombat.CRYSTAL|Native950AchievementCombat.TENTACLE:Native950AchievementCombat.BAD_PRAYER|Native950AchievementCombat.HEALER;
                Native950AchievementCombat.waveFlag(f.player,key,failure);Native950AchievementCombat.completed(f.player,b,null);
                check(!step(f,clean,0)&&!step(f,adds,0),"Used crystals, wrong prayer and add kills invalidate applicable wave awards "+key);
                Native950FeatureState saved=Native950FeatureState.stored(f.player);f.player.getTemporaryAttributtes().clear();Native950FeatureState.restoreAfterReset(f.player,saved);
                Native950AchievementCombat.waveStarted(f.player,key,37);int flags=Native950AchievementCombat.waveFlags(f.player,key);
                check((flags&failure)==failure&&(flags&Native950AchievementCombat.WAVE_RESUMED)!=0,"Saved failures survive a new wave session "+key);
                Native950BossState.set(f.player,key,14,null);Native950AchievementCombat.waveStarted(f.player,key,1);Native950AchievementCombat.waveStarted(f.player,key,1);
                Native950AchievementCombat.completed(f.player,b,null);check(!step(f,clean,0),"Even a wave-one resume is ineligible for single-session award "+key);
                Native950BossState.set(f.player,key,14,null);Native950AchievementCombat.waveStarted(f.player,key,1);Native950AchievementCombat.completed(f.player,b,null);
                check(step(f,clean,0)&&step(f,adds,0),"New uninterrupted clean run earns wave challenges "+key);
            }finally{b.close();Native950Instances.release(session.instance());}
        }
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Native950BossInstances.Session session=speedSession(f.player);Native950BossModule module=new Native950BossModule(){public String key(){return "legiones";}};
            Native950BossBattle b=Native950BossBattle.open(module,Native950BossKey.of("legiones"),session,null,Native950BossRandom.seeded(1));
            try{
                b.roster().admit(f.player);Native950AchievementCombat.attacking(b,f.player);
                com.rs.game.WorldTile origin=new com.rs.game.WorldTile(f.player);f.player.setLocation(origin.transform(1,0,0));Native950BossHooks.afterMovement(f.player,origin.getX(),origin.getY(),origin.getPlane());f.player.setLocation(origin);b.startClock();
                com.rs.game.npc.NPC boss=b.place(17149,Native950BCorporealBeast.ARRIVAL);boss.addReceivedDamage(f.player,100);
                Native950AchievementCombat.completed(f.player,b,boss);check(!step(f,1349,0),"Movement after Attack but before first damage fails Stand Your Ground");
                for(int lab=0;lab<6;lab++){b.resetParticipants();b.startClock();boss=b.place(17149+lab,Native950BCorporealBeast.ARRIVAL);boss.addReceivedDamage(f.player,100);Native950AchievementCombat.completed(f.player,b,boss);check(step(f,1349,lab),"Stationary Legio kill records correct checklist bit "+lab);}
                f.level(Skills.SLAYER,99);check(Native950Achievements.complete(f.player,1349),"All six stationary Legiones complete Stand Your Ground");
            }finally{b.close();Native950Instances.release(session.instance());}
        }
    }
    private static void heartAchievements()throws Exception{
        for(int mode=0;mode<2;mode++)for(int faction=0;faction<4;faction++)try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            f.level(Skills.HITPOINTS,99);f.level(Skills.DEFENCE,99);f.level(Skills.PRAYER,99);
            Native950HeartRoom room=Native950HeartRoom.ALL[faction];Native950BossInstances.Session session=speedSession(f.player);
            Native950BossModule module=new Native950BossModule(){public String key(){return room.key;}};
            Native950BossBattle b=Native950BossBattle.open(module,Native950BossKey.of(room.key),session,null,Native950BossRandom.scripted(.5));
            try{
                b.setHardMode(mode==1);b.setLootPolicy(Native950BossLoot.Policy.custom((battle,npc,kit)->{}));
                int bossId=mode==1?b.key().hardModeForm(room.id):room.id;
                if(bossId<0)bossId=room.id;
                com.rs.game.npc.NPC boss=b.place(bossId,Native950BCorporealBeast.ARRIVAL);b.roster().admit(f.player);
                if(faction==1)for(int id:new int[]{32618,32619,32620,32621})f.player.getEquipment().getItems().set(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getEquipSlot(),new Item(id));
                if(faction==2){f.player.getEquipment().getItems().set(3,new Item(37090));f.player.getEquipment().getItems().set(5,new Item(37095));}
                com.rs.game.npc.NPC add=b.place(22439,Native950BCorporealBeast.ARRIVAL);
                b.startClock(add);check(b.startTick()<0&&b.achievementHeart==null,"Heart adds cannot start boss timer: "+room.key);
                b.startClock(boss);boss.addReceivedDamage(f.player,100);
                Native950AchievementHeart.Trace old=b.achievementHeart;check(old!=null,"Heart trace starts with primary boss: "+room.key);
                if(faction==0){
                    Native950AchievementHeart.landed(b,f.player,"Ranged spines",false);check(!old.rangedPrayer,"No prayer cannot satisfy ranged protection");
                    f.player.getEquipment().getItems().set(5,new Item(11284));check(!Native950AchievementHeart.dragonShield(f.player),"Uncharged dragonfire shield is excluded");
                    for(int id:new int[]{1540,30780,11283,25558,25561,55211,36421,55332}){f.player.getEquipment().getItems().set(5,new Item(id));check(Native950AchievementHeart.dragonShield(f.player),"Protective shield variant "+id);}
                    f.player.getEquipment().getItems().set(5,new Item(30630));check(!Native950AchievementHeart.dragonShield(f.player),"Replica shield is excluded");
                }else if(faction==1){
                    Native950Skilling.containers(f.player).unequip(9,32620);Native950Skilling.containers(f.player).equip(f.slot(32620),32620);
                    check(old.workerMissing,"Removing and replacing worker glove fails whole-fight requirement");
                    com.rs.game.WorldTile origin=new com.rs.game.WorldTile(f.player);f.player.setLocation(origin.transform(1,0,0));Native950BossHooks.afterMovement(f.player,origin.getX(),origin.getY(),origin.getPlane());f.player.setLocation(origin);
                    check(old.moved,"Moving out and back cannot restore stationary challenge");
                    Native950BossDamage.hazardHit(b,f.player,Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Thrash").range(0,0).hardness(Native950BossAttack.Hardness.HARD).build());
                    check((old.failed&Native950AchievementHeart.THRASH)!=0,"Zero-damage landed Thrash still fails no-hit condition");
                    Native950AchievementHeart.completed(f.player,b);check(!step(f,1711,0)&&!step(f,3969,0)&&!step(f,3967,0)&&!step(f,1712,0),"Failed Helwyr conditions and absent alphas do not award");
                }else if(faction==2){
                    Native950Skilling.containers(f.player).unequip(5,37095);Native950Skilling.containers(f.player).equip(f.slot(37095),37095);
                    check(old.bladesMissing,"Removing and replacing a Fury blade fails the attempt");
                    Native950BTwinFuries.Family family=new Native950BTwinFuries.Family(b);family.burning=true;
                    Native950AchievementHeart.damaged(b,boss,f.player,com.rs.game.Hit.HitLook.POISON_DAMAGE,5);
                    Native950AchievementHeart.damaged(b,boss,f.player,com.rs.game.Hit.HitLook.MELEE_DAMAGE,0);
                    check(!old.burnDamaged,"Poison and zero damage do not fail Burn Fury Burn");
                    Native950AchievementHeart.damaged(b,boss,f.player,com.rs.game.Hit.HitLook.MELEE_DAMAGE,5);
                    check(old.burnDamaged,"Actual personal damage during channel fails Burn Fury Burn");
                    Native950AchievementHeart.completed(f.player,b);check(!step(f,1726,0)&&!step(f,1727,0)&&!step(f,3979,0),"Missing blades, channel damage and absent blue bomb cannot award");
                }else{
                    com.rs.game.npc.NPC spirit=b.place(22450,Native950BCorporealBeast.ARRIVAL);
                    Native950AchievementHeart.damaged(b,spirit,f.player,com.rs.game.Hit.HitLook.MELEE_DAMAGE,0);check(!old.spiritDamaged,"Zero damage to a spirit is harmless");
                    Native950AchievementHeart.damaged(b,spirit,f.player,com.rs.game.Hit.HitLook.MELEE_DAMAGE,1);check(old.spiritDamaged,"Actual spirit damage is remembered");
                    old.spiritAbsorbed=true;Native950AchievementHeart.landed(b,f.player,"Glaive throw",false);
                    Native950AchievementHeart.completed(f.player,b);check(!step(f,1697,0)&&!step(f,3961,0)&&!step(f,3962,0),"Failed Gregorovic challenges do not award");
                }
                b.resetParticipants();check(b.achievementHeart==null,"Heart reset drops attempt observations");b.startClock(boss);boss.addReceivedDamage(f.player,100);
                Native950AchievementHeart.Trace trace=b.achievementHeart;check(trace!=old&&trace.failed==0&&!trace.moved,"New Heart attempt gets clean observations");
                if(faction==0){
                    f.player.getEquipment().getItems().set(5,new Item(1540));
                    java.lang.reflect.Field on=com.rs.game.player.Prayer.class.getDeclaredField("onPrayers");on.setAccessible(true);boolean[][] flags={new boolean[22],new boolean[38]};flags[0][12]=true;on.set(f.player.getPrayer(),flags);
                    java.lang.reflect.Field count=com.rs.game.player.Prayer.class.getDeclaredField("onPrayersCount");count.setAccessible(true);count.setInt(f.player.getPrayer(),1);f.player.getPrayer().setPrayerpoints(990);
                    Native950AchievementHeart.landed(b,f.player,"Ranged spines",false);check(trace.rangedPrayer,"Correct ranged protection is observed on impact");
                }else if(faction==1)trace.alphas=4;
                else if(faction==2){Native950BTwinFuries.Family family=(Native950BTwinFuries.Family)b.state(Object.class);family.burning=false;family.blueBomb=true;Native950AchievementHeart.damaged(b,boss,null,com.rs.game.Hit.HitLook.MAGIC_DAMAGE,10);family.blueBomb=false;check(trace.blueBomb,"Actual blue-bomb NPC damage is retained before lethal reward dispatch");}
                b.setPractice(true);Native950AchievementHeart.completed(f.player,b);
                int unique=faction==0?1741:faction==1?1711:faction==2?1727:1697;check(!step(f,unique,0),"Practice Heart conditions cannot award");b.setPractice(false);
                session.settings().maxPlayers=2;Native950AchievementHeart.completed(f.player,b);check(!step(f,unique,0),"Heart conditions require solo instance setting");session.settings().maxPlayers=1;
                Native950AchievementHeart.completed(f.player,b);
                int[][] expected={{1741,3984},{1711,1712,3967,3968,3969},{1727,3975,3976,3977},{1697,3961,3962}};
                for(int task:expected[faction])check(step(f,task,0),"Heart condition awarded "+task+" mode="+mode);
                if(faction==1)check(step(f,3970,0)==(mode==1),"Mushroom Explosion requires hard mode");
                if(faction==2){check(step(f,1726,0)==(mode==0),"Fury blades achievement requires normal mode");check(step(f,3979,0)==(mode==1),"Blue lava bomb achievement requires hard mode");}
            }finally{b.close();Native950Instances.release(session.instance());}
        }
    }
    private static void gwdAchievements()throws Exception{
        for(int id:new int[]{847,849,4600,6412,6414,10280,13541})check(Native950AchievementGwd1.willow(id)&&com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getEquipSlot()==3&&com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getName().startsWith("Willow"),"Willow weapon cache identity "+id);
        for(int id:new int[]{9672,9674,9676,9678})check(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getName().startsWith("Proselyte"),"Proselyte cache identity "+id);
        for(int faction=0;faction<4;faction++)try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            f.level(Skills.HITPOINTS,99);f.level(Skills.DEFENCE,99);f.level(Skills.PRAYER,99);
            Native950Gwd1Room room=Native950Gwd1Room.ALL[faction];Native950BossInstances.Session session=speedSession(f.player);
            Native950BossModule module=new Native950BossModule(){public String key(){return room.key;}};
            Native950BossBattle b=Native950BossBattle.open(module,Native950BossKey.of(room.key),session,null,Native950BossRandom.scripted(.5));
            try{
                b.setHardMode(true);b.setLootPolicy(Native950BossLoot.Policy.custom((battle,npc,kit)->{}));
                Native950Gwd1Encounter.Family family=new Native950Gwd1Encounter.Family(room,b);
                com.rs.game.npc.NPC boss=b.place(room.hard,Native950BCorporealBeast.ARRIVAL);family.npcs[0]=boss;
                b.roster().admit(f.player);
                if(faction==1){f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HAT,new Item(9672));f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_CHEST,new Item(9674));f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_LEGS,new Item(9676));}
                com.rs.game.npc.NPC guard=b.place(room.spawns[1][0],Native950BCorporealBeast.ARRIVAL);
                b.startClock(guard);check(b.startTick()<0&&!family.achievement.started,"Bodyguard damage cannot start general timer or outfit tracking");
                b.startClock(boss);boss.addReceivedDamage(f.player,100);
                if(faction==0){
                    f.give(1277,1);Native950Containers containers=Native950Skilling.containers(f.player);
                    containers.equip(f.slot(1277),1277);containers.unequip(com.rs.game.player.Equipment.SLOT_WEAPON,1277);
                    check(family.achievement.weaponWorn,"Equip then unequip in one tick permanently fails Fist Contact for this attempt");
                    Native950BossFight.Result hit=Native950BossDamage.hazardHit(b,f.player,Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Graardor smash!").range(100,100).hardness(Native950BossAttack.Hardness.HARD).build());
                    check(hit.lifePoints()>0&&(family.achievement.failed&Native950AchievementGwd1.SMASH)!=0,"Real damage resolution records Graardor Smash failure");
                    Native950AchievementGwd1.landed(b,null,f.player,"Graardor mad!",false,0);
                    Native950AchievementGwd1.landed(b,null,f.player,"Graardor protect! reflection",true,10);
                    Native950AchievementGwd1.completed(f.player,b);
                    check(!step(f,1632,0)&&!step(f,3936,0)&&step(f,3937,0)&&step(f,3938,0),"Equipment and damage failure flags remain independent; zero damage and misses pass damage-only challenges");
                    b.resetParticipants();b.startClock();boss.addReceivedDamage(f.player,100);
                    check(!family.achievement.weaponWorn&&family.achievement.failed==0,"New encounter resets all previous attempt failures");
                    for(int i=1;i<4;i++){family.npcs[i]=b.place(room.spawns[i][0],Native950BCorporealBeast.ARRIVAL);family.npcs[i].setHitpoints(0);}
                    boss.setHitpoints(0);Native950BossRewards.death(boss,f.player);
                    check(step(f,1632,0)&&step(f,3935,0)&&step(f,3936,0),"Accepted unarmed boss death with all bodyguards dead awards its own conditions");
                }else if(faction==1){
                    Native950Skilling.containers(f.player).unequip(com.rs.game.player.Equipment.SLOT_LEGS,9676);
                    Native950Skilling.containers(f.player).equip(f.slot(9676),9676);
                    Native950AchievementGwd1.completed(f.player,b);check(!step(f,1678,0),"Removing and replacing Proselyte during a fight invalidates the whole-kill outfit requirement");
                    b.resetParticipants();b.startClock();boss.addReceivedDamage(f.player,100);
                    Native950AchievementGwd1.landed(b,null,f.player,"Lightning storm",false,0);
                    Native950AchievementGwd1.completed(f.player,b);
                    check(step(f,1678,0)&&!step(f,1677,0),"Full Proselyte awards Traitorous without granting Sunshine Through the Rain");
                    // The first clean attempt above legitimately earned Lightning Rod; inspect this attempt's failure directly.
                    check((family.achievement.failed&Native950AchievementGwd1.LIGHTNING)!=0,"A landed lightning storm fails the no-hit condition even when damage is blocked");
                }else if(faction==2){
                    Native950AchievementGwd1.landed(b,null,f.player,"Whirlwind",false,1);Native950AchievementGwd1.completed(f.player,b);check(!step(f,3944,0),"Vortex damage fails Weather Forecast");
                    b.resetParticipants();b.startClock();boss.addReceivedDamage(f.player,100);Native950AchievementGwd1.completed(f.player,b);check(step(f,3944,0),"Next clean Kree attempt can earn Weather Forecast");
                    for(int role=1;role<=3;role++)Native950AchievementGwd1.guardDied(family,role);
                    Native950AchievementGwd1.guardDied(family,1);Native950AchievementGwd1.guardDied(family,2);Native950AchievementGwd1.completed(f.player,b);
                    check(!step(f,1648,0),"Five lieutenant kills cannot complete Double Swoop");
                    Native950AchievementGwd1.guardDied(family,3);Native950AchievementGwd1.completed(f.player,b);check(step(f,1648,0),"Two deaths of each lieutenant complete Double Swoop");
                }else{
                    family.achievement.prayerSmashes=2;Native950AchievementGwd1.landed(b,null,f.player,"Charge",false,1);Native950AchievementGwd1.completed(f.player,b);
                    check(!step(f,1663,0)&&!step(f,3949,0)&&!step(f,3950,0)&&step(f,3951,0),"Kril conditions require three smashes and actual Debilitate mitigation; Charge is independent of spikes");
                    family.achievement.prayerSmashes=3;Native950AchievementGwd1.completed(f.player,b);check(step(f,1663,0),"Three Prayer Destruction attacks award Kril Will Be Done");
                    check(!step(f,1662,0),"Unarmed Kril kill cannot complete willow weapon requirement");
                    f.give(849,1);Native950Skilling.containers(f.player).equip(f.slot(849),849);b.resetParticipants();b.startClock();boss.addReceivedDamage(f.player,100);
                    Native950AchievementGwd1.completed(f.player,b);check(step(f,1662,0),"A full attempt wielding a verified willow weapon completes Krilow");
                }
            }finally{b.close();Native950Instances.release(session.instance());}
        }
    }
    private static void tornadoAchievements()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Native950Gwd1Room room=Native950Gwd1Room.ALL[2];Native950BGwdGeneral module=(Native950BGwdGeneral)Native950BossRegistry.module(room.key);
            Native950BossInstanceSpec spec=module.instanceSpec();Native950Instances.Instance instance=Native950Instances.enter(f.player,spec.template(),null);
            Native950BossInstances.Settings settings=new Native950BossInstances.Settings();settings.maxPlayers=1;
            Native950BossInstances.Session session=new Native950BossInstances.Session(room.key,f.player.getUsername(),instance,spec,settings,Native950BossClock.now());
            Native950BossBattle b=Native950BossBattle.open(module,Native950BossKey.of(room.key),session,room.area,Native950BossRandom.seeded(1));
            try{
                Native950Gwd1Encounter.Family family=new Native950Gwd1Encounter.Family(room,b);b.roster().admit(f.player);
                com.rs.game.WorldTile origin=b.tile(new com.rs.game.WorldTile(2820,5297,0)),end=b.tile(new com.rs.game.WorldTile(2820,5296,0));
                f.player.setLocation(origin);f.player.setNextWorldTile(null);f.player.resetMasks();com.rs.game.World.updateEntityRegion(f.player);b.startClock();
                for(int attempt=0;attempt<2;attempt++){
                    f.player.setNextForceMovement(new com.rs.game.ForceMovement(end,1,com.rs.game.ForceMovement.SOUTH));
                    Native950AchievementGwd1.tornadoQueued(family,f.player,origin,f.player.getNextNative950ForceMovement());
                    check(!family.achievement.tornadoMoved,"Queued tornado does not count as movement");
                    if(attempt==0)f.player.setNextForceMovement(null);
                    com.rs.cores.CoresManager.getNative950Scheduler().tick();com.rs.cores.CoresManager.getNative950Scheduler().tick();f.run(2);
                    check(family.achievement.tornadoMoved==(attempt==1),"Only a current completed tornado marks movement");
                }
                check(family.achievement.allAboard,"Real paired-cache wall to adjacent corner push qualifies All Aboard");
                Native950AchievementGwd1.completed(f.player,b);
                check(step(f,1647,0)&&!step(f,3943,0),"Wall-to-wall tornado earns All Aboard and fails Tornado Warning");
                f.player.setNextWorldTile(origin);f.run(2);
                check(!family.achievement.allAboard&&family.achievement.tornadoMoved,"Voluntary movement revokes current wall-to-wall condition without erasing the tornado hit");
            }finally{b.close();Native950Instances.release(instance);}
        }
    }
    private static void bosses()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            for(int i=0;i<5;i++)Native950BossKillCount.record(f.player,Native950BossKey.of("giant-mole"),false,100);
            Native950Achievements.refresh(f.player);
            check(Native950Achievements.complete(f.player,1288)&&!Native950Achievements.complete(f.player,1294),"Normal mole kills do not count as hard mode");
            for(int i=0;i<5;i++)Native950BossKillCount.record(f.player,Native950BossKey.of("giant-mole"),true,120);
            Native950Achievements.refresh(f.player);
            check(Native950Achievements.complete(f.player,1294),"Saved hard mode mole kills publish the achievement counter");
            check(!Native950Achievements.complete(f.player,1295),"Five hard kills do not count as ten");
            for(int i=0;i<5;i++)Native950EliteDungeonRecords.record(f.player,"temple-of-aminishi",0,40570,true,120);
            Native950Achievements.refresh(f.player);
            check(Native950Achievements.complete(f.player,1455)&&Native950Achievements.complete(f.player,1449),"Solo guardian kills count in solo and combined achievements");
            check(f.player.getVarsManager().getBitValue(41050)==0,"Solo kills never change the group counter");
            Native950BossEnrage.set(f.player,"telos",1000);Native950Achievements.refresh(f.player);
            check(!Native950Achievements.complete(f.player,1415),"Selecting enrage grants no kill achievement");
            Native950BossEnrage.completed(f.player,"telos",1000);Native950Achievements.refresh(f.player);
            check(Native950Achievements.complete(f.player,1415),"Only a completed enrage record grants its milestone");
            for(int i=0;i<5;i++){Native950BossKillCount.record(f.player,Native950BossKey.of("raksha"),false,100);Native950BRaksha.recordMode(f.player,true);}
            Native950Achievements.refresh(f.player);
            check(f.player.getVarsManager().getBitValue(48687)==0&&f.player.getVarsManager().getBitValue(48688)==5,"Raksha combined history is split without double counting");
        }
    }
    private static void collectionAchievements()throws Exception{
        check(Native950AchievementCollections.logs().size()==48,"All48 paired-cache boss collection rows have task links");
        check(Native950AchievementCollections.pets().size()==50,"All50 matched boss pet ownership links load");
        check(Native950AchievementTitles.titles().size()==89,"All89 cache-derived title reward gates load");
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            for(Native950AchievementCollections.Log log:Native950AchievementCollections.logs()){
                Native950BossRecords.State state=new Native950BossRecords.State();
                for(int item:log.items)state.items.put(item,1);
                check(log.complete(state.items,false)&&log.complete(state.items,true),"Full recorded collection passes "+log.task);
                for(int missing:log.items){
                    state.items.remove(missing);
                    boolean alternate=log.log==2737&&(missing==39586||missing==39588||missing==39590||missing==39592);
                    check(log.complete(state.items,false)==alternate,"Every required item or chest alternative enforced "+log.task+":"+missing);
                    check(!log.complete(state.items,true),"Golden/full collection refuses every missing item "+log.task+":"+missing);
                    state.items.put(missing,1);
                }
                int missing=log.items[0];state.items.remove(missing);
                Native950FeatureState.put(f.player,Native950BossRecords.TAG,Native950BossRecords.encode(state));Native950Achievements.refresh(f.player);
                check(!Native950Achievements.complete(f.player,log.task),"Partial saved collection cannot award "+log.task);
                f.give(missing,1);Native950Achievements.refresh(f.player);
                check(!Native950AchievementTitles.owned(f.player,log.title),"Inventory possession cannot grant collection title "+log.task);f.clear();
                state.items.put(missing,1);Native950FeatureState.put(f.player,Native950BossRecords.TAG,Native950BossRecords.encode(state));Native950Achievements.refresh(f.player);
                check(Native950Achievements.complete(f.player,log.task)&&Native950AchievementTitles.owned(f.player,log.title),"Saved actual drop collection awards task and title "+log.task);
                if(log.log==2737){
                    check(Native950Achievements.complete(f.player,1821),"All four AOD chests award golden title achievement");
                    state.items.remove(39586);state.items.remove(39588);state.items.remove(39590);
                    Native950FeatureState.put(f.player,Native950BossRecords.TAG,Native950BossRecords.encode(state));Native950Achievements.refresh(f.player);
                    check(Native950Achievements.complete(f.player,1811)&&!Native950Achievements.complete(f.player,1821),"One AOD chest completes basic log but never the golden log");
                }
            }
            for(Native950AchievementCollections.Pet pet:Native950AchievementCollections.pets()){
                Native950BossState.set(f.player,pet.boss,14,null);Native950Achievements.refresh(f.player);
                check(!Native950Achievements.complete(f.player,pet.task),"Locked pet cannot complete achievement "+pet.task);
                Native950BossState.set(f.player,pet.boss,14,new byte[]{(byte)(1<<pet.bit)});Native950Achievements.refresh(f.player);
                check(Native950Achievements.complete(f.player,pet.task),"Actual durable pet ownership completes achievement "+pet.task);
            }
            Native950BossRecords.State mole=new Native950BossRecords.State();for(int item:Native950BossRecords.items(2725))mole.items.put(item,1);
            Native950FeatureState.put(f.player,Native950BossRecords.TAG,Native950BossRecords.encode(mole));Native950Achievements.refresh(f.player);
            f.nativeButton(1431,0,1,-1);f.nativeButton(1477,715,19,-1);f.drain();
            com.rs.cache.loaders.rs3.RS3ClientScriptMap titles=com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(5991);
            int row=-1;for(int i=0;i<titles.getSize();i++)if(titles.getIntValue(i)==1542)row=i;
            int category=com.rs.cache.loaders.GeneralRequirementMap.getMap(1542).getIntValue(2532);
            int grid=com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(5961).getIntValue(category)&65535;
            f.nativeButton(1311,grid,row*3,-1);f.nativeButton(1311,478,-1,-1);f.drain();
            int appearance=com.rs.cache.loaders.GeneralRequirementMap.getMap(1542).getIntValue(2543);
            check(f.player.getAppearence().getTitleId()==appearance,"Encrypted title Apply accepts completed Mole collection reward");
            Native950CustomizationsUi.bootstrap(f.player);
            check(f.player.getAppearence().getTitleId()==appearance,"Earned collection title survives customization restore");
            check(!Native950AchievementTitles.owned(f.player,51638),"Unfinished unorthodox Solak cannot unlock its title");
        }
    }
    private static void dagannothAchievements(){
        check(!Native950AchievementDagannoth.withinFive(new long[]{-1,0,1}),"Missing King death never counts");
        check(Native950AchievementDagannoth.withinFive(new long[]{100,108,104}),"All three Kings within4.8seconds count regardless of order");
        check(!Native950AchievementDagannoth.withinFive(new long[]{100,109,104}),"A5.4second window is too slow");
        check(!Native950AchievementDagannoth.withinFive(new long[]{0,Long.MAX_VALUE,1}),"King death window cannot overflow");
        int[] weapons={27412,27414,27413,27495};for(int i=0;i<weapons.length;i++)check(Native950AchievementDagannoth.colour(weapons[i])==i,"Balmung colour maps to correct checklist "+i);
        for(int weapon:new int[]{-1,15403,22405,36607,36608})check(Native950AchievementDagannoth.colour(weapon)==-1,"Plain and augmented Balmung do not fabricate colour "+weapon);
    }
    private static void solakAchievements(){
        Native950AchievementSolak.Trace t=new Native950AchievementSolak.Trace();
        check(t.earned().isEmpty(),"Unfinished Solak attempt awards nothing");
        t.finished=true;t.seed(true);t.coreExposures=1;t.coreKilled=true;t.stormSiphoned=true;t.stormUsed=true;
        Set<Integer> perfect=t.earned();
        check(perfect.containsAll(Arrays.asList(3808,3809,3810,3811,3812,3813,3814,3815)),"All seven same-attempt conditions complete perfect Solak");
        check(!perfect.contains(3819)&&!perfect.contains(3818)&&!perfect.contains(3824),"Perfect path does not invent opposite mechanic results");
        t.seed(false);check(!t.earned().contains(3808)&&!t.earned().contains(3815),"One missed seed fails target practice and perfect");t.seedMissed=false;
        t.rootTransformed=true;check(!t.earned().contains(3809)&&!t.earned().contains(3815),"Any rootling transformation fails perfect");t.rootTransformed=false;
        t.coreExposures=2;check(!t.earned().contains(3810)&&!t.earned().contains(3815),"Second core exposure fails single-cycle challenge");t.coreExposures=1;
        t.stormSiphoned=false;check(!t.earned().contains(3811)&&!t.earned().contains(3815),"Natural storm expiry cannot count as siphoning it");t.stormSiphoned=true;
        t.bombHit=true;check(!t.earned().contains(3812)&&!t.earned().contains(3815),"Landed ground bomb fails perfect");t.bombHit=false;
        t.siphonHit=true;check(!t.earned().contains(3813)&&!t.earned().contains(3815),"Landed siphon fails perfect");t.siphonHit=false;
        t.mindEntered=true;check(!t.earned().contains(3814)&&!t.earned().contains(3815),"Any phase-four mind entry fails perfect");
        t=new Native950AchievementSolak.Trace();t.finished=true;t.seed(false);t.liveLashers=8;t.singleSigil=true;t.healthyMind=true;
        t.eruption(100);t.eruption(102);t.eruption(105);t.eruption(110);
        check(t.earned().containsAll(Arrays.asList(3819,3820,3821,3818,3816,3817,3822,3823,3824)),"All eight same-attempt conditions complete unorthodox Solak at exact six-second boundary");
        t.lastEruption=111;check(!t.earned().contains(3821)&&!t.earned().contains(3824),"Eruptions over six seconds fail unorthodox");t.lastEruption=110;
        t.liveLashers=7;check(!t.earned().contains(3820)&&!t.earned().contains(3824),"Seven surviving lashers are insufficient");t.liveLashers=8;
        t.seedCaught=true;check(!t.earned().contains(3819)&&!t.earned().contains(3824),"One caught seed fails Green Thumb");t.seedCaught=false;
        t.cleansed=true;check(!t.earned().contains(3816)&&!t.earned().contains(3824),"Any cleansing fails unorthodox");t.cleansed=false;
        t.blessingUsed=true;check(!t.earned().contains(3817)&&!t.earned().contains(3824),"Any accepted blessing fails unorthodox");t.blessingUsed=false;
        t.stormUsed=true;check(!t.earned().contains(3818)&&!t.earned().contains(3824),"Even a non-damaging storm siphon fails unorthodox");t.stormUsed=false;
        t.singleSigil=false;check(!t.earned().contains(3822)&&!t.earned().contains(3824),"Missing sigil and health evidence fails unorthodox");t.singleSigil=true;
        t.healthyMind=false;check(!t.earned().contains(3823)&&!t.earned().contains(3824),"Low conscience health fails unorthodox");
        t=new Native950AchievementSolak.Trace();t.finished=true;check(!t.earned().contains(3819)&&!t.earned().contains(3821),"No seed or eruption events cannot fabricate positive challenges");
    }
    public static void main(String[] args)throws Exception{
        try {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        catalogue();solakAchievements();dagannothAchievements();
        Native950World.getInstance().execute(()->{integration();skillMilestones();araxxorChallenges();divinationSavedProgress();outfitOwnership();events();bosses();collectionAchievements();necromancy();gathering();summoning();farm();farmMilestones();namedFarmAnimals();divinationAndRunespan();slayerAchievements();movementAchievement();abilityUnlocks();underworld();agilityAchievements();bossSpeed();enrageSpeed();combatAchievements();heartAchievements();gwdAchievements();tornadoAchievements();return null;}).get(120,TimeUnit.SECONDS);
        System.out.println("PASS native achievement evaluation and history: "+checks+" checks.");System.exit(0);
        }catch(Throwable failure){failure.printStackTrace();System.exit(1);}
    }
}
