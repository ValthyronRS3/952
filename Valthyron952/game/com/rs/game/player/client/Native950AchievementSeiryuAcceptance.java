package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real encrypted encounter/feather routes, actual damage and death receipts, full native save codec. */
public final class Native950AchievementSeiryuAcceptance {
    static int checks;static Native950World world;static Native950Content content;static Native950SaveStore saves;static NPC banker;
    static Native950BossSeamAcceptance.Client a,b;static Native950BTempleOfAminishi module;
    static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    static void tick(int n){for(int i=0;i<n;i++){for(Native950BossSeamAcceptance.Client c:Arrays.asList(a,b))if(c!=null&&!c.player.isDead())c.player.setHitpoints(50000);Native950BossSeamAcceptance.tick(1);}}
    static Native950BossSeamAcceptance.Client login(String name,int index)throws Exception{
        Native950BossSeamAcceptance.Client c=new Native950BossSeamAcceptance.Client(world,name,index,new int[]{19+index,31,43,59},Native950BTempleOfAminishi.EXIT,content,saves,banker);
        Native950BossAminishiAcceptance.prepare(c.player);return c;
    }
    static void clear(Player p){TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG));
        for(int[] task:Native950AchievementSeiryu.TASKS){journal.remove(task[0]<<16);Native950AchievementSources.bit(p,task[1],0);}
        Native950FeatureState.put(p,Native950AchievementEvents.TAG,Native950AchievementEvents.encode(journal));Native950Abilities.reset(p);Native950BossStatus.clearAll(p);p.getPrayer().closeAllPrayers();}
    static boolean complete(Player p,int id){Native950Achievements.refresh(p);return Native950Achievements.complete(p,id);}
    static void awards(Player p,boolean arc,boolean enigma,boolean sneeze,boolean hands,boolean hop){
        boolean[] want={arc,enigma,sneeze,hands,hop};for(int i=0;i<want.length;i++)check(complete(p,Native950AchievementSeiryu.TASKS[i][0])==want[i],p.getUsername()+" task"+Native950AchievementSeiryu.TASKS[i][0]+"="+want[i]);}
    static void halt(Native950AminishiSeiryu s){s.f.setNextAttack(1000000);world.nativeCombat().cancelAttack(a.player);world.nativeCombat().cancelAttack(b.player);}
    static void move(Native950BossSeamAcceptance.Client c,Native950AminishiSeiryu s,int x,int y){c.move(s.run.tile(new WorldTile(x,y,1)));}
    static Native950AminishiSeiryu fresh(boolean story,boolean group){
        Native950BossInstances.leave(a.player);Native950BossInstances.leave(b.player);tick(2);clear(a.player);clear(b.player);
        a.move(Native950BTempleOfAminishi.EXIT);tick(3);WorldObject door=Native950BossSeamAcceptance.objectAt(103952,Native950BTempleOfAminishi.ENTRANCE);
        check(door!=null,"Real cache Aminishi entrance");a.object(door,1,103952);tick(6);Native950BossAminishiAcceptance.reply(a,story?18:13);tick(5);
        Native950AminishiRun run=module.of(a.player);check(run!=null&&run.progress.story==story,"Encrypted mode selection Story="+story);
        if(group)check(Native950BossInstances.join(b.player,run.KEY,a.name),"Real group admission");
        Native950AminishiSeiryu s=run.seiryu;move(a,s,4743,9008);if(group)move(b,s,4745,9008);tick(2);a.npc(s.f.npc(),2);tick(4);halt(s);
        check(s.started&&!s.done,"Encrypted Attack starts Seiryu");check(world.nativeCombat().abilityHit(a.player,s.f.npc(),100,false)>0,"Real primary contribution");
        if(group)check(world.nativeCombat().abilityHit(b.player,s.f.npc(),100,false)>0,"Real guest contribution");return s;
    }
    static void collapse(Native950AminishiSeiryu s){Native950BossAminishiAcceptance.damage(world,a,s.f.npc());tick(2);halt(s);check(s.down,"Actual phase damage collapses Seiryu");}
    static void jump(Native950AminishiSeiryu s,boolean up){WorldObject shackle=Native950BossSeamAcceptance.objectAt(111439,s.run.tile(new WorldTile(4733,8990,1)));
        check(shackle!=null,"Real cache shackle");move(a,s,4734,up?8995:8985);tick(2);a.object(shackle,1,111439);tick(10);halt(s);
        check(s.run.source(a.player).getY()==(up?8985:8995),"Encrypted shackle travel "+(up?"onto collar":"to platform"));}
    static void crystals(Native950AminishiSeiryu s){
        for(int i=0;i<3;i++){NPC n=s.crystals[i];if(n.isDead())continue;a.move(Native950BossAminishiAcceptance.adjacent(n));tick(2);a.npc(n,2);tick(2);halt(s);
            Native950BossFight cf=s.run.battle.fight(n);int before=s.crystalsDead;cf.encounter().died(cf,a.player);check(s.crystalsDead==before,"Living crystal callback refuses receipt");
            Native950BossAminishiAcceptance.damage(world,a,n);check(n.isDead()&&s.crystalsDead==i+1,"Actual crystal death "+i);cf.encounter().died(cf,a.player);check(s.crystalsDead==i+1,"Duplicate crystal receipt ignored");tick(2);
        }check(s.done&&(s.run.progress.bosses&4)!=0&&s.f.npc().getId()==25595,"Actual three crystals free Seiryu");
    }
    static void finish(Native950AminishiSeiryu s){if(!s.down)collapse(s);jump(s,true);crystals(s);}
    static void hazard(Native950AminishiSeiryu s,Native950BossSeamAcceptance.Client target,boolean hand,boolean blocked){
        halt(s);move(target,s,4743,9008);tick(2);
        if(blocked){target.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON,new Item(1277));target.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_SHIELD,new Item(1173));Native950DefensiveAcceptance.ready(target.player);Native950DefensiveAcceptance.cast(target,"barricade");}
        int before=target.player.getHitpoints();s.pools.add(new Native950AminishiSeiryu.Pool(new WorldTile(target.player),s.f.now(),s.f.now()+1,hand));s.world();
        check(blocked?target.player.getHitpoints()==before:target.player.getHitpoints()<before,"Actual "+(hand?"hand":"tendril")+" receipt blocked="+blocked);s.pools.clear();Native950Abilities.reset(target.player);
    }
    static void completionChecks()throws Exception{
        Native950AminishiSeiryu s=fresh(false,false);s.finish();awards(a.player,false,false,false,false,false);finish(s);awards(a.player,true,false,false,true,true);Native950AchievementAminishiMasteryAcceptance.roundtrip(a.player,1494,3884,3885);
        s=fresh(false,false);hazard(s,a,false,false);finish(s);awards(a.player,false,false,false,true,true);
        s=fresh(false,false);hazard(s,a,true,true);finish(s);awards(a.player,true,false,false,false,true);
        s=fresh(false,false);hazard(s,a,true,false);finish(s);awards(a.player,false,false,false,false,true);
        s=fresh(false,true);hazard(s,b,true,false);Native950BossInstances.leave(b.player);tick(2);finish(s);awards(a.player,false,false,false,false,false);
        s=fresh(false,false);collapse(s);jump(s,true);jump(s,false);jump(s,true);crystals(s);awards(a.player,true,false,false,true,false);
        s=fresh(true,false);finish(s);awards(a.player,false,false,false,false,false);
        s=fresh(false,false);s.run.battle.setPractice(true);finish(s);awards(a.player,false,false,false,false,false);
        s=fresh(false,true);s.playerRevived(s.f,a.player);finish(s);awards(a.player,false,false,false,false,false);awards(b.player,true,false,false,true,false);
        s=fresh(false,false);hazard(s,a,true,false);s.resetFight();s.begin(a.player);halt(s);check(world.nativeCombat().abilityHit(a.player,s.f.npc(),100,false)>0,"New attempt has real contribution");finish(s);awards(a.player,true,false,false,true,true);
    }
    static List<NPC> gather(Native950AminishiSeiryu s){collapse(s);move(a,s,4742,9016);move(b,s,4744,9016);tick(2);
        Set<NPC> seen=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());
        for(int i=0;i<132;i++){tick(1);for(NPC n:new ArrayList<>(s.enigmas))if(seen.add(n)){
            // A real low-damage provocation retains the add on the lower platform, as the Wiki strategy specifies.
            check(world.nativeCombat().abilityHit(a.player,n,10,false)>0,"Real provocation holds owned enigma");world.nativeCombat().cancelAttack(a.player);
        }}
        List<NPC> living=new ArrayList<>();for(NPC n:s.enigmas)if(!n.isDead()&&!n.hasFinished())living.add(n);
        check(seen.size()==24&&living.size()==24,"Two authentic all-platform group waves contain24 living enigmas");return living;
    }
    static void killEnigma(Native950AminishiSeiryu s,NPC n,int member){Native950BossSeamAcceptance.Client c=member==0?a:b;Native950BossFight f=s.run.battle.fight(n);
        Native950BossAminishiAcceptance.damage(world,c,n);check(n.isDead(),"Real enigma death");f.encounter().died(f,c.player);}
    static void enigmaChecks()throws Exception{
        for(int delay:new int[]{0,10,11}){Native950AminishiSeiryu s=fresh(delay==10,true);List<NPC> adds=gather(s);
            Native950BossFight living=s.run.battle.fight(adds.get(0));for(int i=0;i<18;i++)living.encounter().died(living,a.player);awards(a.player,false,false,false,false,false);
            for(int i=0;i<17;i++)killEnigma(s,adds.get(i),i%2);check(!complete(a.player,1495)&&!complete(b.player,1495),"17 real kills cannot award");
            tick(delay);killEnigma(s,adds.get(17),1);check(complete(a.player,1495)==(delay<=10)&&complete(b.player,1495)==(delay<=10),"18th real shared kill at"+delay+" ticks");
            check(!s.done,"Enigma award is immediate before encounter completion");if(delay==10)Native950AchievementAminishiMasteryAcceptance.roundtrip(a.player,1495);
        }
        Native950AminishiSeiryu s=fresh(false,false);collapse(s);move(a,s,4742,9016);tick(2);Set<NPC> seen=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());
        for(int i=0;i<132;i++){tick(1);for(NPC n:s.enigmas)if(seen.add(n))world.nativeCombat().abilityHit(a.player,n,10,false);}check(seen.size()==12,"Solo remains12 enigmas total");awards(a.player,false,false,false,false,false);
    }
    static void featherChecks()throws Exception{
        Native950AminishiSeiryu s=fresh(false,false);a.give(314,5);check(!s.acceptsTreat(a.player,s.f.npc(),314),"Unfreed serpent refuses feather");finish(s);
        s.treat(a.player,s.f.npc(),a.slot(314),314);check(!complete(a.player,1496),"Direct treat callback lacks clicked claim");
        a.move(Native950BossAminishiAcceptance.adjacent(s.f.npc()));tick(3);int feathers=a.player.getInventory().getNumberOf(314),frames=a.frames.size();a.itemOnNpc(314,s.f.npc());tick(4);
        check(complete(a.player,1496)&&a.player.getInventory().getNumberOf(314)==feathers,"Encrypted feather tickle awards and preserves feather");Native950AchievementAminishiMasteryAcceptance.roundtrip(a.player,1496);
        boolean said=false;for(int i=frames;i<a.frames.size();i++)if(new String(a.frames.get(i).body,java.nio.charset.StandardCharsets.ISO_8859_1).contains("ACHOOOO!"))said=true;check(said,"Sneeze force-talk reaches actual decrypted native frame");
        s=fresh(true,false);a.give(314,5);finish(s);a.move(Native950BossAminishiAcceptance.adjacent(s.f.npc()));tick(3);a.itemOnNpc(314,s.f.npc());tick(4);awards(a.player,false,false,true,false,false);
        // The completed run is saved and rebuilt with a real noncombat Seiryu owner.
        Native950EliteDungeonProgress progress=Native950EliteDungeonProgress.decode(s.run.progress.encode());Native950BossInstances.leave(a.player);tick(2);
        Native950Instances.release(s.run.session.instance());
        clear(a.player);Native950BossState.set(a.player,module.KEY,0,progress.encode());module.create(a.player,true,true);tick(3);s=module.of(a.player).seiryu;
        check(s!=null&&s.done&&s.f.npc().getId()==25595,"Saved completed run rebuilds owned freed serpent");a.move(Native950BossAminishiAcceptance.adjacent(s.f.npc()));tick(3);a.itemOnNpc(314,s.f.npc());tick(4);check(complete(a.player,1496),"Restored freed serpent can sneeze");
    }
    static Native950SeiryuFeather.Claim claim()throws Exception{java.lang.reflect.Field f=Native950SeiryuFeather.class.getDeclaredField("KEY");f.setAccessible(true);return (Native950SeiryuFeather.Claim)a.player.getTemporaryAttributtes().get(f.get(null));}
    static void featherGuards()throws Exception{
        Native950AminishiSeiryu s=fresh(false,false);a.give(314,5);finish(s);final NPC n=s.f.npc();final WorldTile home=new WorldTile(n);
        for(int i=0;i<5;i++){clear(a.player);a.move(Native950BossAminishiAcceptance.adjacent(n));tick(3);final int mode=i,slot=a.slot(314);final int[] called={0};
            a.player.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean processItemOnNPC(NPC target,Item item){called[0]++;
                if(mode==0)return false;if(mode==1)a.player.getInventory().items.set(slot,new Item(314,5));
                if(mode==2){target.setLocation(home.transform(1,0,0));World.updateEntityRegion(target);}
                if(mode==3)a.player.getControlerManager().removeControlerWithoutCheck();
                if(mode==4)a.player.setNextWorldTile(new WorldTile(a.player));return true;}});
            a.itemOnNpc(314,n);tick(4);check(called[0]==1&&!complete(a.player,1496),"Controller veto/replacement/movement blocks sneeze "+mode);
            a.player.getControlerManager().removeControlerWithoutCheck();n.setLocation(home);World.updateEntityRegion(n);tick(2);
        }
        for(int i=0;i<3;i++){clear(a.player);a.move(Native950BossAminishiAcceptance.adjacent(n));tick(3);final int mode=i,slot=a.slot(314);final int[] stopped={0};
            a.player.getActionManager().setAction(new com.rs.game.player.actions.Action(){public boolean start(Player p){return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 1;}public void stop(Player p){stopped[0]++;
                if(mode==0)p.getInventory().items.set(slot,new Item(314,5));if(mode==1){n.setLocation(home.transform(1,0,0));World.updateEntityRegion(n);}if(mode==2)p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}});}});
            a.itemOnNpc(314,n);tick(4);check(stopped[0]==1&&!complete(a.player,1496),"Click claim precedes action-stop mutation "+mode);
            a.player.getControlerManager().removeControlerWithoutCheck();n.setLocation(home);World.updateEntityRegion(n);tick(2);
        }
        for(int i=0;i<4;i++){clear(a.player);move(a,s,4743,9010);tick(3);a.itemOnNpc(314,n);tick(1);Native950SeiryuFeather.Claim c=claim();check(c!=null&&!complete(a.player,1496),"Encrypted distant feather begins walked claim "+i);
            if(i==0)a.player.getInventory().items.set(a.slot(314),new Item(314,5));
            if(i==1)a.player.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}});
            if(i==2){java.lang.reflect.Field created=c.getClass().getDeclaredField("created");created.setAccessible(true);created.setLong(c,System.nanoTime()-61000000000L);}
            if(i==3)n.setCantInteract(true);tick(30);check(!complete(a.player,1496),"Stale walked feather refuses "+i);
            a.player.getControlerManager().removeControlerWithoutCheck();n.setCantInteract(false);
        }
        clear(a.player);a.move(Native950BossAminishiAcceptance.adjacent(n));tick(3);TreeMap<Integer,Integer> journal=new TreeMap<>();for(int i=1;i<=Native950AchievementEvents.MAX_ENTRIES;i++)journal.put(i,1);Native950FeatureState.put(a.player,301,Native950AchievementEvents.encode(journal));
        byte[] before=Native950FeatureState.stored(a.player).get(301);a.itemOnNpc(314,n);tick(4);check(!complete(a.player,1496)&&Arrays.equals(before,Native950FeatureState.stored(a.player).get(301)),"Full journal refuses sneeze award without corrupting progress");Native950FeatureState.put(a.player,301,null);
    }
    static void continuity()throws Exception{
        Native950AminishiSeiryu s=fresh(false,true);Native950BossInstances.leave(a.player);tick(2);check(Native950BossInstances.rejoin(a.player,s.run.KEY),"Same player re-enters active attempt");move(a,s,4743,9008);tick(2);halt(s);world.nativeCombat().abilityHit(a.player,s.f.npc(),100,false);finish(s);awards(a.player,false,false,false,false,false);awards(b.player,true,false,false,true,false);
        s=fresh(false,true);Native950BossSeamAcceptance.Client old=a;Native950BossInstances.leave(a.player);world.releaseForTest(a.session);old.released=true;a=login("seiryumaster",1);check(Native950BossInstances.rejoin(a.player,s.run.KEY),"New session re-enters active attempt");move(a,s,4743,9008);tick(2);world.nativeCombat().abilityHit(a.player,s.f.npc(),100,false);finish(s);awards(a.player,false,false,false,false,false);
        s=fresh(false,false);finish(s);a.give(314,1);a.move(Native950BossAminishiAcceptance.adjacent(s.f.npc()));tick(3);a.itemOnNpc(314,s.f.npc());tick(4);awards(a.player,true,false,true,true,true);
        old=a;Native950BossInstances.leave(a.player);world.releaseForTest(a.session);old.released=true;a=login("seiryumaster",1);awards(a.player,true,false,true,true,true);
        // Enigma progress also survives actual character-store release and login.
        s=fresh(true,true);List<NPC> adds=gather(s);for(int i=0;i<18;i++)killEnigma(s,adds.get(i),i%2);check(complete(a.player,1495),"Earn Enigmas before relog");
        old=a;Native950BossInstances.leave(a.player);world.releaseForTest(a.session);old.released=true;a=login("seiryumaster",1);check(complete(a.player,1495),"Enigmas persists through actual character-store relog");
    }
    static void run()throws Exception{
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.5));world.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);
        tick(1000);content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());banker=NPC.createNative950Diagnostic(3418,new WorldTile(3215,3255,0));
        module=(Native950BTempleOfAminishi)Native950BossRegistry.module(Native950BTempleOfAminishi.KEY);a=login("seiryumaster",1);b=login("seiryuguest",2);Native950AchievementSeiryu.verify();
        completionChecks();enigmaChecks();featherChecks();featherGuards();continuity();check(Native950BossHooks.failures().isEmpty(),"No boss hook failures "+Native950BossHooks.failures());
        for(Native950BossSeamAcceptance.Client c:Arrays.asList(a,b)){Native950BossInstances.leave(c.player);world.releaseForTest(c.session);c.released=true;}
    }
    public static void main(String[]args){try{
        System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        world=Native950World.getInstance();world.manualTicksForTest(true);saves=new Native950SaveStore(Files.createTempDirectory("950-seiryu-mastery-"));world.execute(()->{run();return null;}).get(900,TimeUnit.SECONDS);
        System.out.println("PASS Native950AchievementSeiryuAcceptance: "+checks+" checks, five achievements");System.exit(0);
    }catch(Throwable t){System.out.println("FAIL after "+checks);t.printStackTrace();System.exit(1);}}
}
