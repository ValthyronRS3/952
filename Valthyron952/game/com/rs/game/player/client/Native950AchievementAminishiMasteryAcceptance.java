package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Encrypted entrance/attacks and real mechanic/death receipts. Earlier quest and phase endpoints are fixtures. */
public final class Native950AchievementAminishiMasteryAcceptance {
    static int checks;
    static Native950World world;static Native950BTempleOfAminishi module;
    static Native950BossSeamAcceptance.Client[] cs;
    static Native950Content content;static Native950SaveStore store;static NPC banker;
    static final int[][] TASKS={{1461,41032},{1462,41033},{1463,41034},{3877,57599},{1478,41029},{1479,41030},{1480,41031}};
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);System.out.println("ok "+(++checks)+" "+message);}
    static boolean done(Player p,int id){return Native950Achievements.complete(p,id);}
    static void tick(int n){for(int i=0;i<n;i++){for(Native950BossSeamAcceptance.Client c:cs)if(!c.player.isDead())c.player.setHitpoints(50000);Native950BossSeamAcceptance.tick(1);}}
    static void clean(Player p){TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG));
        for(int[] task:TASKS){journal.remove(task[0]<<16);Native950AchievementSources.bit(p,task[1],0);}Native950FeatureState.put(p,Native950AchievementEvents.TAG,Native950AchievementEvents.encode(journal));
        Native950Achievements.refresh(p);Native950Abilities.reset(p);Native950BossStatus.clearAll(p);p.getPrayer().closeAllPrayers();}
    static void halt(Native950AminishiRun r){if(r.guardian!=null)r.guardian.f.setNextAttack(1000000);if(r.masuta!=null){r.masuta.f.setNextAttack(1000000);r.masuta.nextWater=Long.MAX_VALUE;}
        for(Native950BossSeamAcceptance.Client c:cs)world.nativeCombat().cancelAttack(c.player);}
    static void move(int p,Native950AminishiRun r,int x,int y){cs[p].move(r.tile(new WorldTile(x,y,1)));}
    static Native950AminishiRun start(int index,boolean story,boolean group){
        for(Native950BossSeamAcceptance.Client c:cs){Native950BossInstances.leave(c.player);clean(c.player);}tick(2);
        cs[0].move(module.EXIT);tick(2);WorldObject entrance=Native950BossSeamAcceptance.objectAt(103952,module.ENTRANCE);check(entrance!=null,"Actual Aminishi entrance");
        cs[0].object(entrance,1,103952);tick(8);Native950BossAminishiAcceptance.reply(cs[0],story?18:13);tick(4);
        Native950AminishiRun r=module.of(cs[0].player);check(r!=null&&r.progress.story==story,"Encrypted entrance selects Story="+story);
        if(group)for(int i=1;i<cs.length;i++)check(Native950BossInstances.join(cs[i].player,module.KEY,cs[0].name),"Accepted group admission "+i);
        r.progress.bosses=index==0?0:1;
        for(int i=0;i<(group?cs.length:1);i++)move(i,r,index==0?4743:4639,index==0?9146:9245);tick(1);
        Native950BossFight f=index==0?r.guardian.f:r.masuta.f;cs[0].npc(f.npc(),2);tick(3);halt(r);
        check(index==0?r.guardian.started:r.masuta.started,"Encrypted Attack starts owner "+index);
        world.nativeCombat().abilityHit(cs[0].player,f.npc(),100,false);if(group)world.nativeCombat().abilityHit(cs[1].player,f.npc(),100,false);
        if(group){move(1,r,index==0?4728:4627,index==0?9148:9245);move(2,r,index==0?4757:4650,index==0?9149:9245);}tick(2);halt(r);return r;
    }
    static void kill(Native950AminishiRun r,int index){halt(r);Native950BossFight f=index==0?r.guardian.f:r.masuta.f;
        Native950BossAminishiAcceptance.damage(world,cs[0],f.npc());tick(2);check(f.npc().isDead()&&(r.progress.bosses&(1<<index))!=0,"Actual owner death commits boss "+index);}
    static void awards(int member,boolean... expected){for(int i=0;i<expected.length;i++)check(done(cs[member].player,TASKS[i][0])==expected[i],"Member"+member+" task"+TASKS[i][0]+"="+expected[i]);}
    static void guardianAwards(int member,boolean handle,boolean flames,boolean adds,boolean spout){awards(member,handle,flames,adds,spout);}
    static void masutaAwards(int member,boolean zero,boolean high,boolean adds){check(done(cs[member].player,1478)==zero,"Member"+member+" calm zero="+zero);check(done(cs[member].player,1479)==high,"Member"+member+" calm65="+high);check(done(cs[member].player,1480)==adds,"Member"+member+" living7="+adds);}
    static void spouts(Native950AminishiGuardian g,int member,int count,boolean blocked){
        for(int left=count;left>0;left-=2){
            move(member,g.run,4743,9147);tick(1);
            if(blocked){Native950DefensiveAcceptance.ready(cs[member].player);Native950DefensiveAcceptance.cast(cs[member],"barricade");}
            g.spout();halt(g.run);int before=cs[member].player.getHitpoints();Native950BossSeamAcceptance.tick(1);
            check(blocked?cs[member].player.getHitpoints()==before:cs[member].player.getHitpoints()<before,"Actual Water Spout "+(blocked?"blocked accepted":"damaging accepted")+" first receipt");
            if(left==1){move(member,g.run,4728,9148);tick(8);}else tick(8);halt(g.run);
        }
        move(member,g.run,4728,9148);tick(1);
    }
    static void guardianBoundaries()throws Exception{
        for(int n:new int[]{9,10,11}){Native950AminishiRun r=start(0,false,true);spouts(r.guardian,0,n,false);kill(r,0);guardianAwards(0,n>=10,true,false,false);guardianAwards(1,false,true,false,false);guardianAwards(2,false,false,false,false);if(n==10)roundtrip(cs[0].player,1461,1462);}
        Native950AminishiRun r=start(0,false,false);spouts(r.guardian,0,10,true);kill(r,0);guardianAwards(0,true,true,false,false);
        r=start(0,false,true);spouts(r.guardian,2,1,false);Native950BossInstances.leave(cs[2].player);tick(2);kill(r,0);guardianAwards(0,false,true,false,false);guardianAwards(1,false,true,false,false);
        r=start(0,false,true);r.guardian.flames(cs[2].player);tick(12);check(!r.guardian.flames.isEmpty(),"Actual persistent flame exists");Native950BossInstances.leave(cs[2].player);tick(2);kill(r,0);guardianAwards(0,false,false,false,true);guardianAwards(1,false,false,false,true);
        r=start(0,false,false);Native950DefensiveAcceptance.ready(cs[0].player);Native950DefensiveAcceptance.cast(cs[0],"barricade");r.guardian.flames.add(new Native950AminishiGuardian.Flame(new WorldTile(cs[0].player),r.guardian.f.now(),r.guardian.f.now()+1));int before=cs[0].player.getHitpoints();r.guardian.world();check(cs[0].player.getHitpoints()==before,"Actual flame under Barricade deals zero");kill(r,0);guardianAwards(0,false,true,false,true);
        for(int n:new int[]{9,10,11}){r=start(0,false,true);for(int i=0;i<6;i++){r.guardian.spouts=3;r.guardian.spout();}halt(r);while(r.guardian.adds.size()>n){NPC add=r.guardian.adds.remove(r.guardian.adds.size()-1);r.battle.remove(add);}check(r.guardian.adds.size()==n,"Actual spawned Crassian boundary "+n);kill(r,0);guardianAwards(0,false,true,n==10,true);guardianAwards(1,false,true,n==10,true);if(n==10)roundtrip(cs[0].player,1463,3877);}
        r=start(0,false,false);for(int i=0;i<5;i++){r.guardian.spouts=3;r.guardian.spout();}r.guardian.adds.add(r.guardian.adds.get(0));halt(r);kill(r,0);guardianAwards(0,false,true,true,true);
    }
    static NPC water(Native950AminishiMasuta m,int stacks){m.waters=stacks==2?14:13;m.spawnWater();NPC n=m.adds.get(m.adds.size()-1);check(n.getId()==25592,"Actual owned Thrashing Water");return n;}
    static void waterKill(Native950AminishiMasuta m,int member,int stacks,boolean duplicate){NPC n=water(m,stacks);Native950BossFight wf=m.run.battle.fight(n);
        int previous=m.calm.getOrDefault(cs[member].player,0);wf.encounter().died(wf,cs[member].player);check(!n.isDead()&&m.calm.getOrDefault(cs[member].player,0)==previous,"Forged living water callback refuses Calm Waters");
        cs[member].move(Native950BossAminishiAcceptance.adjacent(n));tick(1);halt(m.run);Native950BossAminishiAcceptance.damage(world,cs[member],n);
        check(n.isDead()&&m.calm.getOrDefault(cs[member].player,0)==Math.min(20,previous+stacks),"Actual water death grants "+(stacks*5)+" percent");
        if(duplicate){wf.encounter().died(wf,cs[member].player);check(m.calm.getOrDefault(cs[member].player,0)==Math.min(20,previous+stacks),"Duplicate dead-water callback cannot grant again");}}
    static void masutaBoundaries()throws Exception{
        for(int n:new int[]{0,12,13}){Native950AminishiRun r=start(1,false,true);for(int i=0;i<n;i++)waterKill(r.masuta,0,1,i==0);kill(r,1);masutaAwards(0,n==0,n>=13,false);masutaAwards(2,false,false,false);if(n==13)roundtrip(cs[0].player,1479);}
        Native950AminishiRun r=start(1,false,true);for(int i=0;i<6;i++)waterKill(r.masuta,0,2,false);check(r.masuta.calm.get(cs[0].player)==12,"Six group 10-percent waters total60 percent");waterKill(r.masuta,0,1,true);kill(r,1);masutaAwards(0,false,true,false);
        for(int n:new int[]{6,7,8}){r=start(1,false,true);for(int i=0;i<n;i++)water(r.masuta,1);kill(r,1);masutaAwards(0,true,false,n>=7);masutaAwards(1,true,false,n>=7);if(n==7)roundtrip(cs[0].player,1478,1480);}
        r=start(1,false,true);NPC n=water(r.masuta,1);WorldTile at=new WorldTile(n);cs[0].move(at.transform(3,0,0));cs[1].move(at.transform(4,0,0));tick(1);Native950BossAminishiAcceptance.damage(world,cs[0],n);check(r.masuta.calm.getOrDefault(cs[0].player,0)==1&&r.masuta.calm.getOrDefault(cs[1].player,0)==0,"Water grants at radius3 but not radius4");kill(r,1);masutaAwards(0,false,false,false);masutaAwards(1,true,false,false);
        r=start(1,false,false);for(int i=0;i<6;i++)water(r.masuta,1);NPC foreign=r.spawn(-1,25592,new WorldTile(4638,9245,1),new Native950AminishiMasuta.Idle());r.masuta.adds.add(foreign);kill(r,1);masutaAwards(0,true,false,false);
    }
    static void guards()throws Exception{
        for(int index=0;index<2;index++){
            Native950AminishiRun r=start(index,true,false);if(index==0)spouts(r.guardian,0,10,false);else for(int i=0;i<7;i++)water(r.masuta,1);kill(r,index);awards(0,false,false,false,false,false,false,false);
            r=start(index,false,false);r.battle.setPractice(true);kill(r,index);awards(0,false,false,false,false,false,false,false);
            r=start(index,false,false);Native950BossFight f=index==0?r.guardian.f:r.masuta.f;f.encounter().died(f,cs[0].player);check(!f.npc().isDead()&&(index==0?!r.guardian.done:!r.masuta.done),"Forged living boss death does not complete owner "+index);awards(0,false,false,false,false,false,false,false);
            kill(r,index);byte[] before=Native950FeatureState.stored(cs[0].player).get(Native950AchievementEvents.TAG);f.encounter().died(f,cs[0].player);check(Arrays.equals(before,Native950FeatureState.stored(cs[0].player).get(Native950AchievementEvents.TAG)),"Duplicate owner death preserves journal "+index);
            r=start(index,false,true);WorldTile back=new WorldTile(cs[0].player);move(0,r,index==0?4743:4623,index==0?9168:9242);tick(2);cs[0].move(back);tick(2);halt(r);kill(r,index);awards(0,false,false,false,false,false,false,false);if(index==0)guardianAwards(1,false,true,false,true);else masutaAwards(1,true,false,false);
            r=start(index,false,true);f=index==0?r.guardian.f:r.masuta.f;f.encounter().playerRevived(f,cs[0].player);kill(r,index);awards(0,false,false,false,false,false,false,false);
        }
        Native950AminishiRun r=start(0,false,false);spouts(r.guardian,0,1,false);r.guardian.resetFight();r.guardian.begin(cs[0].player);halt(r);kill(r,0);guardianAwards(0,false,true,false,true);
        r=start(1,false,false);waterKill(r.masuta,0,1,false);r.masuta.resetFight();r.masuta.begin(cs[0].player);halt(r);kill(r,1);masutaAwards(0,true,false,false);
    }
    static void treats()throws Exception{
        for(int hits:new int[]{9,10}){Native950AminishiRun r=start(0,false,false);spouts(r.guardian,0,hits,false);cs[0].give(43067,1);cs[0].move(Native950BossAminishiAcceptance.adjacent(r.guardian.f.npc()));tick(1);cs[0].itemOnNpc(43067,r.guardian.f.npc());tick(12);check(r.guardian.done,"Encrypted fishy treat completes Guardian after"+hits+" hits");guardianAwards(0,hits>=10,false,false,false);}
        Native950AminishiRun r=start(0,false,false);spouts(r.guardian,0,10,false);r.guardian.treat(cs[0].player,27);check(!r.guardian.done&&!done(cs[0].player,1461),"Empty/stale treat slot cannot finish or award");
        Native950BossInstances.leave(cs[0].player);tick(1);cs[0].give(43067,1);int slot=cs[0].player.getInventory().getItems().getThisItemSlot(43067);r.guardian.treat(cs[0].player,slot);check(!r.guardian.done&&!done(cs[0].player,1461),"Foreign run treat callback cannot award");
    }
    static void retaliation(){
        for(boolean spout:new boolean[]{false,true}){Native950AminishiRun r=start(0,false,false);if(spout)spouts(r.guardian,0,9,false);
            move(0,r,4743,9147);tick(1);halt(r);Native950DefensiveAcceptance.ready(cs[0].player);Native950DefensiveAcceptance.cast(cs[0],"reflect");r.guardian.f.npc().setHitpoints(1);
            if(spout){r.guardian.spout();halt(r);tick(1);}else{r.guardian.flames.add(new Native950AminishiGuardian.Flame(new WorldTile(cs[0].player),r.guardian.f.now(),r.guardian.f.now()+2));tick(1);}
            if(spout)check(r.guardian.done&&r.guardian.f.npc().isDead(),"Actual final tenth spout Reflect kill");else{check(!r.guardian.done,"Hard typeless flame does not trigger Reflect");kill(r,0);}guardianAwards(0,spout,spout,false,!spout);
        }
    }
    static void receiptGuards()throws Exception{
        Native950AminishiRun r=start(0,false,false);Native950BossAttack attack=r.attack("Water Spout receipt refusal",Native950BossAttack.Type.TYPELESS,100,100).build();
        for(int i=0;i<10;i++)check(!r.guardian.achievement.impact(cs[1].player,true,attack).applied(),"Foreign target rejects hit receipt "+i);
        Native950BossAttack miss=r.attack("Water Spout receipt miss",Native950BossAttack.Type.TYPELESS,100,100).accuracy(Native950BossAttack.Accuracy.ROLL).accuracyValue(1).defenceType(0).build();
        for(int i=0;i<10;i++)check(r.guardian.achievement.impact(cs[0].player,true,miss).missed(),"Real missed hit is not accepted spout evidence "+i);
        kill(r,0);guardianAwards(0,false,true,false,true);
        for(boolean caught:new boolean[]{false,true}){
            final Native950AminishiRun run=start(0,false,false);IllegalStateException expected=new IllegalStateException("test interrupted Aminishi receipt");
            java.util.function.Supplier<Void> body=()->{Native950BossAminishiAcceptance.damage(world,cs[0],run.guardian.f.npc());check(run.guardian.f.npc().isDead()&&!run.guardian.done,"Death waits for pending receipt");throw expected;};
            try{Native950AchievementImpact.resolve(run.guardian.f,()->{if(!caught)return body.get();try{Native950AchievementImpact.resolve(run.guardian.f,body);}catch(IllegalStateException failure){check(failure==expected,"Nested receipt preserves failure");}return null;});check(caught,"Uncaught failure must propagate");}
            catch(IllegalStateException failure){check(!caught&&failure==expected,"Original failed receipt propagates after cleanup");}
            check(run.guardian.done&&(run.progress.bosses&1)!=0,"Failed receipt still cleans up actual owner death");guardianAwards(0,false,false,false,false);
        }
        r=start(0,false,false);Player p=cs[0].player;java.io.ByteArrayOutputStream encoded=new java.io.ByteArrayOutputStream();Native950FeatureState.stored(p).encode(new java.io.DataOutputStream(encoded));
        int remaining=Native950FeatureState.MAX_BYTES-encoded.size(),tag=64000;List<Integer> fillers=new ArrayList<>();
        while(remaining>=6){int length=Math.min(Native950FeatureState.MAX_FIELD_BYTES,remaining-6),residual=remaining-6-length;if(residual>0&&residual<6)length-=6-residual;Native950FeatureState.put(p,tag,new byte[length]);fillers.add(tag++);remaining-=length+6;}
        check(remaining==0,"Exact full optional feature envelope");kill(r,0);guardianAwards(0,false,false,false,false);check(cs[0].said("achievement progress could not be saved"),"Failed completion storage reports failure");for(int filler:fillers)Native950FeatureState.put(p,filler,null);
        r=start(0,false,false);kill(r,0);guardianAwards(0,false,true,false,true);
    }
    static void roundtrip(Player p,int... tasks)throws Exception{Native950Save base=Native950Skilling.containers(p).saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane());Native950Save saved=Native950PlayerBinder.capture(p,base,1234);
        java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);Native950Save loaded=(Native950Save)decode.invoke(null,Native950SaveStore.encode(saved),saved.username());
        Native950FeatureState.put(p,Native950AchievementEvents.TAG,null);Native950PlayerBinder.restore(p,loaded);for(int task:tasks)check(Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG)).getOrDefault(task<<16,0)==1&&done(p,task),"Full native save codec restores"+task);}
    static void relog()throws Exception{
        Native950AminishiRun r=start(0,false,true);spouts(r.guardian,0,10,false);Native950BossSeamAcceptance.Client old=cs[0];Native950BossInstances.leave(old.player);world.releaseForTest(old.session);old.released=true;
        cs[0]=new Native950BossSeamAcceptance.Client(world,old.name,old.index,new int[]{88,3,8,5},module.EXIT,content,store,banker);check(Native950BossInstances.rejoin(cs[0].player,module.KEY),"New session rejoins same live attempt");move(0,r,4743,9147);tick(2);world.nativeCombat().abilityHit(cs[0].player,r.guardian.f.npc(),100,false);kill(r,0);guardianAwards(0,false,false,false,false);guardianAwards(1,false,true,false,false);
        r=start(0,false,false);kill(r,0);old=cs[0];Native950BossInstances.leave(old.player);world.releaseForTest(old.session);old.released=true;cs[0]=new Native950BossSeamAcceptance.Client(world,old.name,old.index,new int[]{89,3,8,5},module.EXIT,content,store,banker);guardianAwards(0,false,true,false,true);
    }
    static void run(Native950World w,Native950SaveStore saves)throws Exception{
        world=w;store=saves;module=(Native950BTempleOfAminishi)Native950BossRegistry.module("temple-of-aminishi");content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());banker=NPC.createNative950Diagnostic(394,new WorldTile(3217,3257,0));w.addAuthoredNpc(banker,null,0);
        cs=new Native950BossSeamAcceptance.Client[3];for(int i=0;i<3;i++){cs[i]=new Native950BossSeamAcceptance.Client(w,"aminimast"+i,i+1,new int[]{77+i,3,8,5},module.EXIT,content,store,banker);Native950BossAminishiAcceptance.prepare(cs[i].player);for(int s=0;s<25;s++)Native950KingBlackDragonAcceptance.level(cs[i].player,s,99);cs[i].player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1277));cs[i].player.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));cs[i].player.getCombatDefinitions().setAutoRetaliate(false);}
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.5));w.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);tick(2);
        for(int[] row:TASKS){Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(row[0]).completion.get(0);check(c.kind==Native950AchievementDefinitions.Kind.VARBIT&&c.ids[0]==row[1]&&c.target==1,"Cache binding "+row[0]+" -> "+row[1]);}
        guardianBoundaries();masutaBoundaries();guards();treats();retaliation();receiptGuards();relog();
        check(Native950BossHooks.failures().isEmpty(),"Clean callback ledger "+Native950BossHooks.failures());for(Native950BossSeamAcceptance.Client c:cs){c.healthy("Aminishi mastery");Native950BossInstances.leave(c.player);w.releaseForTest(c.session);c.released=true;}Native950BossRandom.overrideForTests(null);
    }
    public static void main(String[] args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World w=Native950World.getInstance();w.manualTicksForTest(true);Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-ach-aminishi-mastery-"));w.execute(()->{run(w,store);return null;}).get(900,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementAminishiMasteryAcceptance "+checks+" checks");System.exit(0);}catch(Throwable t){System.out.println("FAIL after "+checks);t.printStackTrace();System.exit(1);}}
}
