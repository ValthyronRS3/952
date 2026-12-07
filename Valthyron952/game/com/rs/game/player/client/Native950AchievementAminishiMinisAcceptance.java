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

/** Actual seeded actors, encrypted admission/equipment/Pulverise, committed HP and real Death's office.
 * Levels, travel, inventory, damage magnitudes and the implemented quest's endpoint are explicit fixtures. */
public final class Native950AchievementAminishiMinisAcceptance {
    static Native950World world;static Native950BTempleOfAminishi module;static Native950SaveStore store;
    static Native950Content content;static NPC banker;static Native950BossSeamAcceptance.Client[] cs;static int checks;
    static final int[] TASKS={1443,1444,1445,1446,1447,1477};
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);System.out.println("ok "+(++checks)+" "+message);}
    static void tick(int n){Native950BossSeamAcceptance.tick(n);}
    static void safe(int n){for(int i=0;i<n;i++){for(Native950BossSeamAcceptance.Client c:cs)if(!c.player.isDead())c.player.setHitpoints(50000);tick(1);}}
    static boolean done(Player p,int task){Native950Achievements.refresh(p);return Native950Achievements.complete(p,task);}
    static void clear(int... tasks){for(Native950BossSeamAcceptance.Client c:cs){Player p=c.player;TreeMap<Integer,Integer> data=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG));
        for(int task:tasks){Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(task);for(int i=0;i<d.completion.size();i++){data.remove((task<<16)|i);Native950AchievementSources.bit(p,d.completion.get(i).ids[0],0);}}
        Native950FeatureState.put(p,Native950AchievementEvents.TAG,Native950AchievementEvents.encode(data));Native950Achievements.refresh(p);
        Native950Abilities.reset(p);Native950BossStatus.clearAll(p);p.getPrayer().closeAllPrayers();p.getDialogueManager().finishDialogue();}}
    static int seed(int wanted){for(int s=1;s<10000;s++){List<Integer> a=new ArrayList<>();for(int i=0;i<13;i++)a.add(i);Collections.shuffle(a,new Random(s));if(a.subList(0,4).contains(wanted))return s;}throw new AssertionError();}
    static Native950AminishiRun start(boolean story,boolean group,int wanted){
        for(Native950BossSeamAcceptance.Client c:cs){Native950BossInstances.leave(c.player);Native950Abilities.reset(c.player);c.player.getDialogueManager().finishDialogue();}safe(2);
        int seed=seed(wanted);Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(seed/2147483648D,.5));
        cs[0].move(module.EXIT);safe(2);WorldObject entry=Native950BossSeamAcceptance.objectAt(103952,module.ENTRANCE);check(entry!=null,"Actual entrance object");
        cs[0].object(entry,1,103952);safe(8);Native950BossAminishiAcceptance.reply(cs[0],story?18:13);safe(5);
        Native950AminishiRun r=module.of(cs[0].player);check(r!=null&&r.progress.story==story,"Encrypted entry selects Story="+story);
        check(r.actors.get(280+wanted)!=null,"Production seed selected requested mini "+wanted);
        if(group)for(int i=1;i<cs.length;i++)check(Native950BossInstances.join(cs[i].player,module.KEY,cs[0].name),"Real group admission "+i);
        safe(2);return r;
    }
    static void equip(int member,int id,int slot){Native950AchievementEliteDungeonKillsAcceptance.equip(cs[member],id,slot);check(cs[member].player.getEquipment().getItem(slot).getId()==id,"Actual encrypted equip "+id);}
    static void ham(int member){int[] ids={4302,4298,4300,4308,4310,4304},slots={Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS,Equipment.SLOT_FEET,Equipment.SLOT_CAPE};for(int i=0;i<ids.length;i++)equip(member,ids[i],slots[i]);}
    static void approach(NPC n,int... members){for(int i:members){cs[i].player.getDialogueManager().finishDialogue();cs[i].move(near(n));}safe(2);Native950BossBattle.of(n).fight(n).setNextAttack(100000);}
    static WorldTile near(NPC n){for(int radius=1;radius<=7;radius++)for(int dx=-radius;dx<=n.getSize()+radius;dx++)for(int dy=-radius;dy<=n.getSize()+radius;dy++){WorldTile t=new WorldTile(n.getX()+dx,n.getY()+dy,n.getPlane());if((dx<0||dx>=n.getSize()||dy<0||dy>=n.getSize())&&Native950BossAreas.floorFree(t,1))return t;}throw new AssertionError("No ranged approach "+n.getId());}
    static int hit(int member,NPC n,int amount,int style){int before=n.getHitpoints();int actual=world.nativeCombat().abilityHit(cs[member].player,n,amount,false,style==1?Hit.HitLook.RANGE_DAMAGE:Hit.HitLook.MELEE_DAMAGE,style);check(actual>0&&before-n.getHitpoints()==actual,"Committed NPC damage "+n.getId()+"="+actual);return actual;}
    static void kill(int member,NPC n){Native950BossAminishiAcceptance.damage(world,cs[member],n);check(n.isDead(),"Actual actor death "+n.getId());}
    static void entrance(){
        clear(TASKS);start(true,false,0);check(!done(cs[0].player,1445),"No H.A.M. outfit no entry award");ham(0);check(!done(cs[0].player,1445),"Dressing inside does not award entry");
        Native950BossInstances.leave(cs[0].player);safe(2);check(Native950BossInstances.rejoin(cs[0].player,module.KEY),"Real resume admission");safe(2);check(done(cs[0].player,1445),"Six H.A.M. pieces, no logo, Story resume awards");
        for(int slot:new int[]{Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS,Equipment.SLOT_FEET,Equipment.SLOT_CAPE}){
            clear(1445);Item piece=cs[0].player.getEquipment().getItem(slot);cs[0].player.getEquipment().getItems().set(slot,null);start(false,false,0);
            check(!done(cs[0].player,1445),"Missing outfit slot refuses "+slot);cs[0].player.getEquipment().getItems().set(slot,piece);
        }
        clear(1445);start(false,true,0);check(done(cs[0].player,1445),"Full outfit new normal entry awards");check(!done(cs[1].player,1445),"Undressed group member excluded");
        clear(1445);Native950BossInstances.leave(cs[0].player);safe(2);Native950AminishiRun r=module.of(cs[1].player);check(Native950BossInstances.rejoin(cs[0].player,module.KEY),"Pending re-entry accepted");
        cs[0].player.getEquipment().getItems().set(Equipment.SLOT_HAT,null);safe(2);check(!done(cs[0].player,1445),"Outfit removed before physical arrival refuses");ham(0);Native950BossInstances.leave(cs[0].player);safe(2);check(Native950BossInstances.rejoin(cs[0].player,module.KEY),"Final dressed re-entry");safe(2);roundtripUnchecked(1445);
    }
    static void checklist()throws Exception{
        clear(1443);Set<Integer> seen=new HashSet<>();
        while(seen.size()<13){int wanted=0;while(seen.contains(Native950AminishiRun.MINIS[wanted][0]))wanted++;
            Native950AminishiRun r=start((seen.size()&1)==0,true,wanted);
            for(int i=0;i<13;i++){NPC n=r.actors.get(280+i);if(n==null||seen.contains(n.getId()))continue;
                Native950AminishiMob m=(Native950AminishiMob)r.battle.fight(n).encounter();m.died(m.f,cs[0].player);check(!r.progress.done(280+i),"Living callback cannot forge miniboss progress");
                approach(n,0,1,2);hit(1,n,10,0);kill(0,n);seen.add(n.getId());
                int bit=41013+n.getId()-25619;check(cs[0].player.getVarsManager().getBitValue(bit)==1&&cs[1].player.getVarsManager().getBitValue(bit)==1,"Correct checklist entry credited to contributors "+n.getId());
                check(cs[2].player.getVarsManager().getBitValue(bit)==0,"Bystander excluded from checklist "+n.getId());
                byte[] journal=Native950FeatureState.stored(cs[0].player).get(Native950AchievementEvents.TAG);m.died(m.f,cs[0].player);check(Arrays.equals(journal,Native950FeatureState.stored(cs[0].player).get(Native950AchievementEvents.TAG)),"Duplicate callback preserves journal");
            }
        }
        check(done(cs[0].player,1443)&&done(cs[1].player,1443)&&!done(cs[2].player,1443),"All thirteen actual randomized mini deaths complete checklist");roundtrip(1443);
    }
    static void darts(){
        int violet=10;
        for(int mode=0;mode<5;mode++){
            clear(1446);Native950AminishiRun r=start(mode==0,true,violet);NPC n=r.actors.get(280+violet);approach(n,0,1,2);
            equip(0,mode==2?43068:30574,Equipment.SLOT_WEAPON);equip(1,mode==1?30574:43068,Equipment.SLOT_WEAPON);approach(n,0,1,2);
            while(n.getHitpoints()>5)hit(0,n,n.getHitpoints()-5,1);check(!done(cs[0].player,1446),"No Purple Dart while Lotus lives");
            if(mode==4)r.battle.setPractice(true);
            if(mode==2)hit(1,n,1000,0);else hit(1,n,1000,1);
            boolean expected=mode==3;check(done(cs[0].player,1446)==expected&&done(cs[1].player,1446)==expected&&!done(cs[2].player,1446),"Final-hit dart checks mode "+mode+", maximum-damage killer is another player");
        }
        clear(1446);Native950AminishiRun r=start(false,true,violet);NPC n=r.actors.get(290);approach(n,0,1,2);equip(1,43068,Equipment.SLOT_WEAPON);approach(n,0,1,2);while(n.getHitpoints()>5)hit(0,n,n.getHitpoints()-5,1);hit(1,n,1000,1);roundtripUnchecked(1446);
    }
    static void goku(){
        clear(1447);Native950AminishiRun r=start(true,false,11);NPC n=r.actors.get(291);approach(n,0);
        hit(0,n,899,0);check(!done(cs[0].player,1447),"8990LP below threshold");hit(0,n,900,0);check(!done(cs[0].player,1447),"Exactly9000LP and cumulative damage do not count");
        hit(0,n,901,0);check(done(cs[0].player,1447),"Single committed9010LP hit counts in Story");
        clear(1447);r=start(false,false,11);n=r.actors.get(291);approach(n,0);n.setHitpoints(900);hit(0,n,2000,0);check(!done(cs[0].player,1447),"Overkill request uses actual loss, not requested damage");
        r=start(false,false,11);n=r.actors.get(291);approach(n,0);r.battle.setPractice(true);hit(0,n,901,0);check(!done(cs[0].player,1447),"Practice refuses Goku award");
        r=start(false,false,0);n=r.actors.get(280);approach(n,0);hit(0,n,901,0);check(!done(cs[0].player,1447),"Other mini cannot substitute for Goku");
        r=start(false,false,11);n=r.actors.get(291);approach(n,0);hit(0,n,901,0);check(done(cs[0].player,1447),"Normal Goku single hit awards");
    }
    static Native950AminishiMasuta masuta(){Native950AminishiRun r=start(true,false,0);r.progress.bosses=1;cs[0].move(r.tile(new WorldTile(4639,9245,1)));safe(1);cs[0].npc(r.masuta.f.npc(),2);safe(3);r.masuta.f.setNextAttack(100000);world.nativeCombat().cancelAttack(cs[0].player);check(r.masuta.started&&r.masuta.phase==1,"Actual Masuta phase1 started");cs[0].move(Native950BossAminishiAcceptance.adjacent(r.masuta.f.npc()));safe(1);equip(0,1307,Equipment.SLOT_WEAPON);return r.masuta;}
    static void castPulverise(Native950AminishiMasuta m){Native950DefensiveAcceptance.ready(cs[0].player);world.nativeCombat().attack(cs[0].player,m.f.npc());Native950ActionBar.command(cs[0].player,new String[]{"1","Pulverise"});cs[0].button(1430,66,1,-1,-1);tick(1);world.nativeCombat().cancelAttack(cs[0].player);}
    static void pulverise(){
        clear(1477);Native950AminishiMasuta m=masuta();int hp=m.f.npc().getHitpoints();castPulverise(m);check(m.f.npc().getHitpoints()<hp&&Native950OffensiveAbilities.remaining(cs[0].player,Native950MeleeAbilityExpansion.PULVERISE)>0,"Encrypted Pulverise commits player hit and spends cooldown");check(!done(cs[0].player,1477),"Player Pulverise alone does not award");
        safe(1);m.cone(new WorldTile(m.f.npc()),new WorldTile(cs[0].player),Native950BossAttack.Type.MELEE,4000);check(!done(cs[0].player,1477),"Different tick boss Pulverise does not award");
        clear(1477);m=masuta();m.pulverise(cs[0].player);safe(1);castPulverise(m);check(done(cs[0].player,1477),"Real delayed boss cone and encrypted player Pulverise land same tick");
        clear(1477);m=masuta();m.pulverise(cs[0].player);safe(2);world.nativeCombat().abilityHit(cs[0].player,m.f.npc(),10,false,Hit.HitLook.MELEE_DAMAGE,0,Native950MeleeAbilityExpansion.PULVERISE);check(done(cs[0].player,1477),"Reverse callback order on same tick awards");
        roundtripUnchecked(1477);clear(1477);m.resetFight();m.begin(cs[0].player);m.f.setNextAttack(100000);world.nativeCombat().abilityHit(cs[0].player,m.f.npc(),10,false,Hit.HitLook.MELEE_DAMAGE,0,Native950MeleeAbilityExpansion.PULVERISE);check(!done(cs[0].player,1477),"Prior attempt timing cannot carry into reset");
        m.phase=3;m.cone(new WorldTile(m.f.npc()),new WorldTile(cs[0].player),Native950BossAttack.Type.MELEE,4000);world.nativeCombat().abilityHit(cs[0].player,m.f.npc(),10,false,Hit.HitLook.MELEE_DAMAGE,0,Native950MeleeAbilityExpansion.PULVERISE);check(!done(cs[0].player,1477),"Phase3 refuses same-tick fabricated Pulverise");
    }
    static void extraGuards(){
        clear(1477);Native950AminishiMasuta m=masuta();m.run.battle.setPractice(true);m.cone(new WorldTile(m.f.npc()),new WorldTile(cs[0].player),Native950BossAttack.Type.MELEE,4000);world.nativeCombat().abilityHit(cs[0].player,m.f.npc(),10,false,Hit.HitLook.MELEE_DAMAGE,0,Native950MeleeAbilityExpansion.PULVERISE);check(!done(cs[0].player,1477),"Practice same-tick Pulverise refuses");
        Native950AminishiRun r=start(false,true,0);NPC n=r.actors.get(280);approach(n,2);Native950AminishiMob owner=(Native950AminishiMob)r.battle.fight(n).encounter();owner.died(r.guardian.f,cs[0].player);check(!r.progress.done(280),"Foreign fight callback cannot commit mini progress");r.battle.setPractice(true);kill(2,n);check(cs[2].player.getVarsManager().getBitValue(41013)==0,"Practice death cannot add checklist step");
    }
    static NPC sellsword(Native950AminishiRun r){for(NPC n:r.actors.values())if(n.getId()==25608||n.getId()==25609)return n;throw new AssertionError("No Hanto sellsword");}
    static void sellswordHit(Native950BossFight f){check(f.lineOfSight(cs[0].player,1),"Real sellsword melee reach");for(int i=0;i<4&&cs[0].player.getHitpoints()==1;i++){f.setTarget(cs[0].player);f.setNextAttack(0);f.encounter().tick(f);Native950BossDamage.tickPending(f);}}
    static void noOffice(){
        clear(1444);Native950AminishiRun r=start(false,false,0);NPC n=null;for(NPC candidate:r.actors.values())if(candidate.getId()==25609){n=candidate;break;}check(n!=null,"Second actual Hanto sellsword variant");approach(n,0);Native950BossFight f=r.battle.fight(n);
        for(NPC mob:r.actors.values()){Native950BossFight mf=r.battle.fight(mob);mf.setNextAttack(100000);Native950BossDamage.cancelAll(mf);}cs[0].clearInventory();for(int i=0;i<cs[0].player.getEquipment().getItems().getItems().length;i++)cs[0].player.getEquipment().getItems().set(i,null);
        Native950Abilities.reset(cs[0].player);cs[0].player.setCreationDate(Utils.currentTimeMillis()-100L*60*60*1000);Native950DeathLedger.acknowledge(cs[0].player);cs[0].player.setHitpoints(1);sellswordHit(f);check(cs[0].player.isDead()&&!Native950Death.officePending(cs[0].player),"Actual Hanto kill with no risk owes no office");tick(22);
        check(!cs[0].player.isDead()&&Native950DeathsOffice.officeOf(cs[0].player)==null&&!done(cs[0].player,1444),"Hub respawn without office refuses Blade");
    }
    static void death(){
        clear(1444);Native950AminishiRun r=start(true,false,0);NPC n=sellsword(r);approach(n,0);Native950BossFight f=r.battle.fight(n);
        equip(0,1277,Equipment.SLOT_WEAPON);equip(0,1173,Equipment.SLOT_SHIELD);for(NPC mob:r.actors.values()){Native950BossFight mf=r.battle.fight(mob);mf.setNextAttack(100000);Native950BossDamage.cancelAll(mf);}Native950DefensiveAcceptance.ready(cs[0].player);Native950DefensiveAcceptance.cast(cs[0],"immortality");cs[0].player.setHitpoints(1);
        sellswordHit(f);check(!cs[0].player.isDead()&&cs[0].player.getHitpoints()>1,"Actual sellsword lethal revived through Immortality");check(!done(cs[0].player,1444),"Revival never awards Blade");
        safe(4);Native950Abilities.reset(cs[0].player);cs[0].player.setCreationDate(Utils.currentTimeMillis()-100L*60*60*1000);Native950DeathLedger.acknowledge(cs[0].player);cs[0].clearInventory();for(int id:new int[]{4151,4153,385,391,379,1513})cs[0].give(id,1);safe(1);
        check(Native950DeathLedger.durable(cs[0].player),"Real session has durable save store");check(Native950DeathPolicy.safeDeathReason(cs[0].player,Utils.currentTimeMillis())==null,"Actual unsafe death policy");cs[0].player.setHitpoints(1);sellswordHit(f);check(cs[0].player.isDead(),"Actual authored Hanto sellsword attack kills");check(!done(cs[0].player,1444),"Lethal alone waits for actual office arrival");
        tick(22);check(!cs[0].player.isDead()&&Native950DeathsOffice.officeOf(cs[0].player)!=null,"Death lifecycle enters actual office");check(done(cs[0].player,1444),"Actual office arrival awards Blade");
        Native950Instances.Instance office=Native950DeathsOffice.officeOf(cs[0].player);WorldObject portal=null;for(WorldObject o:office.region().getAllObjects())if(o.getId()==Native950DeathsOffice.WARS_PORTAL_ID)portal=o;
        check(portal!=null,"Actual office exit");cs[0].object(portal,1,portal.getId());safe(35);check(Native950DeathsOffice.officeOf(cs[0].player)==null,"Encrypted office exit returns to surface");
    }
    static void roundtripUnchecked(int... ids){try{roundtrip(ids);}catch(Exception e){throw new RuntimeException(e);}}
    static void roundtrip(int... ids)throws Exception{Player p=cs[0].player;Native950FeatureState.put(p,65000,new byte[]{9,5,0});
        Native950Save base=Native950Skilling.containers(p).saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane());Native950Save saved=Native950PlayerBinder.capture(p,base,1234);
        java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);Native950Save loaded=(Native950Save)decode.invoke(null,Native950SaveStore.encode(saved),saved.username());
        Native950FeatureState.put(p,Native950AchievementEvents.TAG,null);Native950FeatureState.put(p,65000,null);Native950PlayerBinder.restore(p,loaded);for(int id:ids)check(done(p,id),"Full codec preserves "+id);
        check(Arrays.equals(Native950FeatureState.stored(p).get(65000),new byte[]{9,5,0}),"Full codec preserves unknown tag");}
    static void run(Native950World w,Native950SaveStore saves)throws Exception{
        world=w;store=saves;module=(Native950BTempleOfAminishi)Native950BossRegistry.module("temple-of-aminishi");content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());banker=NPC.createNative950Diagnostic(394,new WorldTile(3217,3257,0));w.addAuthoredNpc(banker,null,0);
        cs=new Native950BossSeamAcceptance.Client[3];for(int i=0;i<3;i++){cs[i]=new Native950BossSeamAcceptance.Client(w,"aminimini"+i,i+1,new int[]{131+i,3,8,5},module.EXIT,content,store,banker);Native950BossAminishiAcceptance.prepare(cs[i].player);for(int s=0;s<25;s++)Native950KingBlackDragonAcceptance.level(cs[i].player,s,99);}
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.5));w.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);module.verifyCacheBindings();safe(2);
        entrance();checklist();darts();goku();pulverise();extraGuards();noOffice();death();roundtrip(1443,1444,1447);
        check(Native950BossHooks.failures().isEmpty(),"Clean native callback ledger "+Native950BossHooks.failures());
        for(Native950BossSeamAcceptance.Client c:cs){c.healthy("Aminishi minis");Native950BossInstances.leave(c.player);w.releaseForTest(c.session);c.released=true;}Native950BossRandom.overrideForTests(null);
    }
    public static void main(String[] args){try{System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");System.setProperty("aminishi.test.output",args[1]);Cache.initFlatReadOnly(Paths.get(args[0]));Native950World w=Native950World.getInstance();w.manualTicksForTest(true);Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory(Paths.get(args[1]),"save-"));w.execute(()->{run(w,store);return null;}).get(900,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementAminishiMinisAcceptance "+checks+" checks");System.exit(0);}catch(Throwable t){System.out.println("FAIL after "+checks);t.printStackTrace();System.exit(1);}}
}
