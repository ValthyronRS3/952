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

/** Real seeded dungeon actors, encrypted equipment/Berserk/task input, accepted damage/death and full save/relogin.
 * Levels, inventory acquisition, travel and damage amounts are fixtures; no quest completion or room kills are forged.
 */
public final class Native950AchievementEliteDungeonKillsAcceptance {
    static int checks;
    static final int[] TASKS={1505,1506,1555,1557,1559};
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);checks++;}
    static void tick(int n){Native950BossSeamAcceptance.tick(n);}
    static boolean done(Player p,int task){Native950Achievements.refresh(p);return Native950Achievements.complete(p,task);}
    static void prepare(Native950BossSeamAcceptance.Client a){
        for(int skill=0;skill<a.player.getSkills().getLevels().length;skill++)Native950KingBlackDragonAcceptance.level(a.player,skill,99);
        a.player.setHitpoints(50000);a.player.getCombatDefinitions().setAutoRetaliate(false);
        a.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1277));
        a.player.getAppearence().generateAppearenceData();
    }
    static void clear(Native950BossSeamAcceptance.Client... clients){for(Native950BossSeamAcceptance.Client a:clients){
        Native950Abilities.reset(a.player);Native950BossStatus.clearAll(a.player);a.player.getDialogueManager().finishDialogue();
        a.clearInventory();a.player.getEquipment().getItems().set(Equipment.SLOT_HAT,null);
        a.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1277));a.player.getAppearence().generateAppearenceData();
        a.player.getNative950Slayer().clearTask();a.player.setHitpoints(50000);
        SortedMap<Integer,Integer> journal=Native950AchievementEvents.decode(Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG));
        for(int task:TASKS)journal.remove(task<<16);
        Native950FeatureState.put(a.player,Native950AchievementEvents.TAG,Native950AchievementEvents.encode(journal));
        for(int task:TASKS)Native950AchievementSources.bit(a.player,Native950AchievementDefinitions.get(task).completion.get(0).ids[0],0);
        for(int task:TASKS)check(!done(a.player,task),"Fresh achievement fixture "+task);
    }}
    static int seed(int size,int... required){for(int seed=1;seed<10000;seed++){
        List<Integer> ids=new ArrayList<>();for(int i=0;i<size;i++)ids.add(i);
        Native950BossRandom rng=Native950BossRandom.seeded(seed);
        for(int i=size-1;i>0;i--)Collections.swap(ids,i,rng.between(0,i));
        boolean all=true;for(int wanted:required)all&=ids.subList(0,4).contains(wanted);
        if(all)return seed;
    }throw new AssertionError("No production miniboss selection seed");}
    static void equip(Native950BossSeamAcceptance.Client a,int id,int slot){
        a.player.getDialogueManager().finishDialogue();a.give(id,1);tick(1);a.itemOption(a.slot(id),2);tick(2);
        check(a.player.getEquipment().getItem(slot)!=null&&a.player.getEquipment().getItem(slot).getId()==id,"Encrypted equip "+id);
    }
    static void berserk(Native950BossSeamAcceptance.Client a,NPC source){
        Native950DefensiveAcceptance.ready(a.player);a.player.setHitpoints(50000);
        Native950BossBattle.of(source).fight(source).hit(a.player,Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("Sangri fixture attack").range(100,100).accuracy(Native950BossAttack.Accuracy.ALWAYS).build());
        Native950DefensiveAcceptance.cast(a,"Berserk");List<String> messages=a.messages();check(Native950OffensiveAbilities.berserk(a.player)>0,"Encrypted Berserk activation "+a.name+" "+messages.subList(Math.max(0,messages.size()-4),messages.size()));
    }
    static Native950LaboratoryRun laboratory(Native950World w,Native950BDragonkinLaboratory module,boolean story,Native950BossSeamAcceptance.Client... clients){
        for(Native950BossSeamAcceptance.Client a:clients)Native950BossInstances.leave(a.player);tick(2);
        int seed=seed(13,8,11);Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(seed/2147483648D,.5));
        Native950BossSeamAcceptance.Client a=clients[0];a.move(new WorldTile(3367,3889,0));tick(3);
        WorldObject entry=Native950BossSeamAcceptance.objectAt(111737,module.ENTRANCE);check(entry!=null,"Real Laboratory entry");
        a.object(entry,1,111737);tick(5);Native950BossAminishiAcceptance.reply(a,story?18:13);tick(5);
        Native950LaboratoryRun run=module.of(a.player);check(run!=null&&run.progress.story==story,"Encrypted requested Laboratory mode");
        check(run.rooms.actors.get(208)!=null&&run.rooms.actors.get(211)!=null,"Production seed selected Sangri and Spyndra");
        for(int i=1;i<clients.length;i++)check(Native950BossInstances.join(clients[i].player,module.KEY,a.name),"Real Laboratory group admission");
        tick(2);return run;
    }
    static Native950ShadowReefRun reef(Native950BTheShadowReef module,boolean story,Native950BossSeamAcceptance.Client... clients){
        for(Native950BossSeamAcceptance.Client a:clients)Native950BossInstances.leave(a.player);tick(2);
        int seed=seed(16,8,11,15);Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(seed/2147483648D,.5));
        Native950BossSeamAcceptance.Client a=clients[0];a.move(module.EXIT);tick(3);
        WorldObject entry=Native950BossSeamAcceptance.objectAt(5999,module.ENTRANCE);check(entry!=null,"Real Shadow Reef entry");
        a.object(entry,1,5999);tick(10);Native950BossAminishiAcceptance.reply(a,story?18:13);tick(5);
        Native950ShadowReefRun run=module.of(a.player);check(run!=null&&run.progress.story==story,"Encrypted requested Reef mode");
        check(run.rooms.actors.get(288)!=null&&run.rooms.actors.get(291)!=null&&run.rooms.actors.get(295)!=null,"Production seed selected three required Reef minibosses");
        for(int i=1;i<clients.length;i++)check(Native950BossInstances.join(clients[i].player,module.KEY,a.name),"Real Reef group admission");
        tick(2);return run;
    }
    static void approach(NPC n,Native950BossSeamAcceptance.Client... clients){for(Native950BossSeamAcceptance.Client a:clients){
        a.player.getDialogueManager().finishDialogue();a.move(Native950BossAminishiAcceptance.adjacent(n));a.player.setHitpoints(50000);
    }tick(2);Native950BossBattle.of(n).fight(n).setNextAttack(100000);}
    static void hurt(Native950World w,Native950BossSeamAcceptance.Client a,NPC n){
        int before=n.getHitpoints();int actual=w.nativeCombat().abilityHit(a.player,n,10,false,Hit.HitLook.MELEE_DAMAGE,0);
        check(actual>0&&n.getHitpoints()<before&&!n.isDead(),"Accepted nonlethal credit "+n.getId());
    }
    static void kill(Native950World w,Native950BossSeamAcceptance.Client a,NPC n){
        Native950BossAminishiAcceptance.damage(w,a,n);check(n.isDead(),"Real credited NPC death "+n.getId());
    }
    static void assign(Native950BossSeamAcceptance.Client a,int masterId,int category){
        Native950BossInstances.leave(a.player);tick(2);a.player.getNative950Slayer().clearTask();
        // Refusal-only saved-task fixture; positive assignments below use the real Laniakea input path.
        if(masterId==6537){check(Native950SlayerAssets.assignment(masterId,category)!=null,"Real Wilderness assignment identity");a.player.getNative950Slayer().set(category,masterId,1);return;}
        Native950SlayerAssets.Master master=Native950Slayer.master(masterId);
        WorldTile at=masterId==26558?new WorldTile(5460,2354,0):new WorldTile(3091,3495,0);
        a.move(at);tick(3);NPC npc=null;for(NPC n:World.getNPCs())if(n!=null&&n.getId()==masterId&&!n.hasFinished()&&n.withinDistance(at,16)){npc=n;break;}
        check(npc!=null,"Authored Slayer master "+masterId);a.move(Native950BossAminishiAcceptance.adjacent(npc));tick(2);
        List<Native950SlayerAssets.Assignment> choices=Native950Slayer.choosable(a.player,npc);
        int total=0,chosen=-1;for(Native950SlayerAssets.Assignment row:choices){if(row.categoryId==category)chosen=total;total+=row.weight;}
        check(chosen>=0,"Task genuinely eligible under current native requirements "+masterId+"/"+category);
        final int pick=chosen,boundTotal=total;Native950Slayer.rollSource=bound->bound==boundTotal?pick:0;
        try{int option=0;for(int i=1;i<=5;i++)if(Native950Slayer.isAssignmentOption(npc.getNative950MenuOption(i)))option=i;
            check(option>0,"Verified master Get-task menu");a.npc(npc,option);tick(4);
            check(a.player.getNative950Slayer().hasTask()&&a.player.getNative950Slayer().categoryId()==category&&a.player.getNative950Slayer().masterNpcId()==masterId,"Encrypted master assignment "+category);
        }finally{Native950Slayer.rollSource=null;a.player.getDialogueManager().finishDialogue();}
    }
    static void laboratoryChecks(Native950World w,Native950BDragonkinLaboratory module,Native950BossSeamAcceptance.Client a,Native950BossSeamAcceptance.Client b,Native950BossSeamAcceptance.Client c){
        clear(a,b,c);Native950LaboratoryRun r=laboratory(w,module,true,a);NPC spider=r.rooms.actors.get(211),sangri=r.rooms.actors.get(208);
        a.give(31721,1);approach(spider,a);kill(w,a,spider);approach(sangri,a);berserk(a,sangri);kill(w,a,sangri);
        check(!done(a.player,1505)&&!done(a.player,1506),"Story mode refuses both Laboratory awards");
        clear(a,b,c);r=laboratory(w,module,false,a);spider=r.rooms.actors.get(211);sangri=r.rooms.actors.get(208);
        for(int id:new int[]{31717,31718,31719})a.give(id,1);approach(spider,a);kill(w,a,spider);
        check(!done(a.player,1505),"Three incomplete leg sections do not qualify");approach(sangri,a);kill(w,a,sangri);
        check(!done(a.player,1506),"No Berserk means no Sangri award");
        clear(a,b,c);r=laboratory(w,module,false,a,b,c);spider=r.rooms.actors.get(211);sangri=r.rooms.actors.get(208);
        a.give(31721,1);b.give(31722,1);c.give(31723,1);approach(spider,a,b,c);hurt(w,a,spider);hurt(w,b,spider);
        check(!done(a.player,1505)&&!done(b.player,1505),"Alive Spyndra does not award");kill(w,a,spider);
        check(done(a.player,1505)&&done(b.player,1505)&&!done(c.player,1505),"Both damaging recipients qualify independently; nondamaging party member excluded");
        byte[] journal=Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG);r.rooms.defeated(211,spider,true);
        check(Arrays.equals(journal,Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG)),"Duplicate room death cannot rewrite journal");
        approach(sangri,a,b,c);hurt(w,a,sangri);hurt(w,b,sangri);berserk(a,sangri);
        r.battle.fight(sangri).hit(c.player,Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("Sangri fixture attack").range(10,10).accuracy(Native950BossAttack.Accuracy.ALWAYS).build());
        berserk(c,sangri);kill(w,a,sangri);
        check(done(a.player,1506)&&!done(b.player,1506)&&!done(c.player,1506),"Live Berserk checked per credited recipient at Sangri death");
        for(int item:new int[]{31723,31724}){clear(a,b,c);r=laboratory(w,module,false,a);spider=r.rooms.actors.get(211);a.give(item,1);approach(spider,a);kill(w,a,spider);check(done(a.player,1505),"Araxxi component qualifies "+item);}
        clear(a,b,c);r=laboratory(w,module,false,a);sangri=r.rooms.actors.get(208);approach(sangri,a);berserk(a,sangri);Native950Abilities.reset(a.player);kill(w,a,sangri);
        check(!done(a.player,1506),"Cancelled Berserk cannot qualify");
    }
    static void reefChecks(Native950World w,Native950BTheShadowReef module,Native950BossSeamAcceptance.Client a,Native950BossSeamAcceptance.Client b,Native950BossSeamAcceptance.Client c){
        clear(a,b,c);assign(a,26558,121);Native950ShadowReefRun r=reef(module,true,a);
        equip(a,43053,Equipment.SLOT_WEAPON);equip(a,8901,Equipment.SLOT_HAT);
        for(int index:new int[]{288,291,295}){NPC n=r.rooms.actors.get(index);approach(n,a);kill(w,a,n);}
        for(int task:new int[]{1555,1557,1559})check(!done(a.player,task),"Story mode refuses Reef achievement "+task);
        clear(a,b,c);assign(a,6537,121);assign(b,26558,175);r=reef(module,false,a,b,c);
        NPC n=r.rooms.actors.get(295);approach(n,a,b,c);hurt(w,b,n);kill(w,a,n);
        check(!done(a.player,1555)&&!done(b.player,1555),"Wilderness and Creatures of Daemonheim assignments refused");
        a.give(43053,1);a.give(8921,1);n=r.rooms.actors.get(288);approach(n,a);kill(w,a,n);check(!done(a.player,1557),"Warspear in backpack is insufficient");
        equip(a,13263,Equipment.SLOT_HAT);n=r.rooms.actors.get(291);approach(n,a);kill(w,a,n);check(!done(a.player,1559),"Slayer helmet and backpack mask cannot substitute worn black mask");
        clear(a,b,c);assign(a,26558,121);assign(b,26558,174);assign(c,26558,121);r=reef(module,false,a,b,c);
        n=r.rooms.actors.get(295);approach(n,a,b,c);hurt(w,b,n);kill(w,a,n);
        check(done(a.player,1555)&&done(b.player,1555)&&!done(c.player,1555),"Kal'gerion and Laniakea demon cluster credit only damaging recipients");
        n=r.rooms.actors.get(288);approach(n,a,b,c);hurt(w,a,n);hurt(w,b,n);
        equip(a,43053,Equipment.SLOT_WEAPON);equip(b,43055,Equipment.SLOT_WEAPON);equip(c,43053,Equipment.SLOT_WEAPON);kill(w,a,n);
        check(done(a.player,1557)&&done(b.player,1557)&&!done(c.player,1557),"Death-time warspear switch qualifies both exact normal variants");
        equip(a,8901,Equipment.SLOT_HAT);equip(b,8921,Equipment.SLOT_HAT);equip(c,8903,Equipment.SLOT_HAT);
        n=r.rooms.actors.get(291);approach(n,a,b,c);hurt(w,b,n);kill(w,a,n);
        check(done(a.player,1559)&&done(b.player,1559)&&!done(c.player,1559),"Charged and uncharged black masks qualify; bystander does not");
        clear(a,b,c);r=reef(module,false,a,b);n=r.rooms.actors.get(288);approach(n,a,b);hurt(w,b,n);
        equip(a,43189,Equipment.SLOT_WEAPON);equip(b,43190,Equipment.SLOT_WEAPON);kill(w,a,n);
        check(done(a.player,1557)&&done(b.player,1557),"Augmented charged and uncharged warspears qualify at death");
        equip(a,8911,Equipment.SLOT_HAT);n=r.rooms.actors.get(291);approach(n,a);kill(w,a,n);check(done(a.player,1559),"Partly charged black mask qualifies");
        n=r.rooms.actors.get(295);approach(n,a);kill(w,a,n);check(!done(a.player,1555),"No assignment cannot qualify");
    }
    static void bindings(){int[][] pins={{1505,41506},{1506,41503},{1555,43513},{1557,43514},{1559,43512}};
        for(int[] pin:pins){Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(pin[0]);check(d!=null&&d.completion.size()==1,"Real achievement row "+pin[0]);Native950AchievementDefinitions.Condition c=d.completion.get(0);check(c.kind==Native950AchievementDefinitions.Kind.VARBIT&&c.ids.length==1&&c.ids[0]==pin[1]&&c.target==1,"Exact cache completion bit "+pin[0]);}
        for(int id=8901;id<=8921;id+=2)check(Native950CacheItems.definition(id).getEquipSlot()==Equipment.SLOT_HAT&&Native950CacheItems.definition(id).name.startsWith("Black mask"),"Exact cache mask variant "+id);
        for(int id:new int[]{43053,43055,43189,43190})check(Native950CacheItems.definition(id).getEquipSlot()==Equipment.SLOT_WEAPON&&Native950CacheItems.definition(id).name.contains("Masuta's warspear"),"Exact cache warspear variant "+id);
    }
    static void run(Native950World w,Native950SaveStore store)throws Exception{
        bindings();Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC banker=NPC.createNative950Diagnostic(394,new WorldTile(3217,3257,0));w.addAuthoredNpc(banker,null,0);
        Native950BossSeamAcceptance.Client a=new Native950BossSeamAcceptance.Client(w,"edmini-a",1,new int[]{17,3,8,5},new WorldTile(3217,3257,0),content,store,banker),
            b=new Native950BossSeamAcceptance.Client(w,"edmini-b",2,new int[]{19,7,9,6},new WorldTile(3217,3257,0),content,store,banker),
            c=new Native950BossSeamAcceptance.Client(w,"edmini-c",3,new int[]{23,11,13,8},new WorldTile(3217,3257,0),content,store,banker);
        for(Native950BossSeamAcceptance.Client client:Arrays.asList(a,b,c))prepare(client);
        w.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);tick(3);
        Native950BDragonkinLaboratory lab=(Native950BDragonkinLaboratory)Native950BossRegistry.module("dragonkin-laboratory");
        Native950BTheShadowReef reef=(Native950BTheShadowReef)Native950BossRegistry.module("the-shadow-reef");
        lab.verifyCacheBindings();reef.verifyCacheBindings();laboratoryChecks(w,lab,a,b,c);reefChecks(w,reef,a,b,c);
        // Finish all five naturally on one fixture before a full character checkpoint/relogin.
        assign(a,26558,121);Native950ShadowReefRun rr=reef(reef,false,a);NPC demon=rr.rooms.actors.get(295);approach(demon,a);kill(w,a,demon);
        Native950LaboratoryRun lr=laboratory(w,lab,false,a);a.give(31721,1);NPC spider=lr.rooms.actors.get(211);approach(spider,a);kill(w,a,spider);
        NPC sangri=lr.rooms.actors.get(208);approach(sangri,a);berserk(a,sangri);kill(w,a,sangri);
        for(int task:TASKS)check(done(a.player,task),"All five awarded before save "+task);
        Native950FeatureState.put(a.player,65000,new byte[]{9,5,0});Native950BossInstances.leave(a.player);tick(2);
        w.releaseForTest(a.session);a.released=true;
        a=new Native950BossSeamAcceptance.Client(w,"edmini-a",1,new int[]{29,17,11,3},new WorldTile(3217,3257,0),content,store,banker);tick(2);
        for(int task:TASKS)check(done(a.player,task),"Full save/relogin retains achievement "+task);
        check(Arrays.equals(Native950FeatureState.stored(a.player).get(65000),new byte[]{9,5,0}),"Unknown feature field survives checkpoint");
        check(Native950BossHooks.failures().isEmpty(),"No encounter hook failures "+Native950BossHooks.failures());
        for(Native950BossSeamAcceptance.Client client:Arrays.asList(a,b,c)){client.healthy("Elite Dungeon achievements");w.releaseForTest(client.session);client.released=true;}
        Native950BossRandom.overrideForTests(null);
    }
    public static void main(String[] args){try{System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World w=Native950World.getInstance();w.manualTicksForTest(true);Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-ed-miniboss-"));w.execute(()->{run(w,store);return null;}).get(900,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementEliteDungeonKillsAcceptance: "+checks+" checks for5 achievements");System.exit(0);}catch(Throwable t){System.err.println("FAIL after "+checks+" checks");t.printStackTrace();System.exit(1);}}
}
