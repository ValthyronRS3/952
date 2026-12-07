package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import static com.rs.game.player.client.Native950QTrollStronghold.*;

/** Real prerequisite, encrypted quest actions, ordinary native combat, and full character save codec. */
public final class Native950QTrollStrongholdAcceptance {
    static byte[] prerequisite, beforeDad, prisonReached, rescued;
    public static void main(String[] args){
        try {
            if(args.length<2)throw new IllegalArgumentException("usage: <cache> <disposable save directory>");
            System.setProperty(com.rs.utils.Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
            Native950QuestCatalog.verify();Native950QuestR6Pins.verify();Native950QuestCompletion.verify();Native950QuestAcceptanceKit.verifyRegistered(KEY);
            Path dir=Paths.get(args[1]);Files.createDirectories(dir);String[] result={null};
            Native950World.getInstance().execute(()->{
                if(args.length>2&&"reuse-prerequisite-for-debug".equals(args[2]))prerequisite=Files.readAllBytes(dir.resolve("actual-death-plateau.seed"));
                else try(Native950QuestAcceptanceKit dp=new Native950QuestAcceptanceKit(29,"troll113",new WorldTile(2919,3561,0))){
                    Native950QDeathPlateauAcceptance.walkthrough(dp,p->{prerequisite=save(p);});
                    dp.check(prerequisite!=null,"real Death Plateau completion produced the prerequisite save");
                    Files.write(dir.resolve("actual-death-plateau.seed"),prerequisite);
                    System.out.println("Prerequisite Death Plateau: "+dp.checks+" checks, "+dp.inputs()+" encrypted inputs");
                }
                try(Native950QuestAcceptanceKit k=new Native950QuestAcceptanceKit(KEY,"troll113",t(2919,3561,0))){
                    restore(k,prerequisite);walkthrough(k);k.tick(0);result[0]=k.checks+" checks, "+k.inputs()+" encrypted inputs, "+k.relogs+" save/relog rounds";
                    Files.write(dir.resolve("actual-troll-stronghold.save"),save(k.p()));
                }
                result[0]+="; edge branches "+edges()+" checks";
                return null;
            }).get(1200,TimeUnit.SECONDS);
            System.out.println("PASS Troll Stronghold: "+result[0]);System.exit(0);
        }catch(Throwable t){Throwable cause=t instanceof java.util.concurrent.ExecutionException&&t.getCause()!=null?t.getCause():t;System.out.println("FAIL Troll Stronghold: "+cause);cause.printStackTrace(System.out);System.exit(1);}
    }
    static byte[] save(Player p){try{Native950Save base=Native950Skilling.containers(p).saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane());return Native950SaveStore.encode(Native950PlayerBinder.capture(p,base,1234));}catch(Exception e){throw new AssertionError(e);}}
    static void restore(Native950QuestAcceptanceKit k,byte[] bytes)throws Exception{
        java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);Native950Save loaded=(Native950Save)decode.invoke(null,bytes,"troll113");
        Native950Skilling.containers(k.p()).restore(loaded);Native950PlayerBinder.restore(k.p(),loaded);k.at(DENULTH_TILE);Native950QuestRegistry.publish(k.p());k.f.drain();k.tick(0);
    }
    static void walkthrough(Native950QuestAcceptanceKit k)throws Exception{
        Native950QTrollStronghold q=module();
        k.check(Native950QuestRegistry.status(k.p(),29)==2&&Native950Achievements.complete(k.p(),31),"actual prerequisite completion survived the full saved character transfer");
        k.check(!Native950Achievements.complete(k.p(),123),"Troll achievement is incomplete before its actual quest").expectStage(0);
        k.liveWorld(DENULTH_TILE,DUNSTAN_TILE,Native950QDeathPlateau.FREDA_TILE,DAD_TILE,GODRIC_TILE,EADGAR_TILE);
        NPC denulth=k.npc(DENULTH,DENULTH_TILE),dunstan=k.npc(DUNSTAN,DUNSTAN_TILE);
        k.check(!q.handlesNpc(k.p(),denulth,1),"Denulth does not offer Troll Stronghold before the actual skill requirements");
        k.giveSkills(Skills.AGILITY,15,Skills.THIEVING,30,Skills.ATTACK,70,Skills.STRENGTH,70,Skills.DEFENCE,70,Skills.HITPOINTS,70);
        talk(k,denulth,"How goes your fight with the trolls?","Is there anything I can do to help?","Not Right Now").expectStage(0);
        talk(k,denulth,"How goes your fight with the trolls?","Is there anything I can do to help?").walkAway().rawChoose(1).expectRejected().expectStage(0);
        talk(k,denulth,"How goes your fight with the trolls?","Is there anything I can do to help?","Accept Quest").expectStage(STARTED).expectVar(VARIABLE,STARTED);
        k.replay().expectRejected().expectStage(STARTED);k.relog();
        int qp=k.questPoints();k.clearBackpack().equip(1215);
        WorldObject rock=k.object(3748,2846,3620,0);
        k.at(2848,3619,0).object(rock,"Climb").expectMessage("You'll need some climbing boots to go that way.");
        NPC freda=k.npc(Native950QDeathPlateau.FREDA,Native950QDeathPlateau.FREDA_TILE);
        k.give(995,12);Native950QDeathPlateauAcceptance.talkThrough(k,freda,"Can I buy some Climbing boots?","Buy standard boots for 12gp.");
        k.item(BOOTS,"Wear").expectWorn(BOOTS);
        k.at(2848,3619,0).object(rock,"Climb").tick(3).check(k.p().matches(t(2848,3621,0)),"climbing boots cross the actual western rocks");
        beforeDad=save(k.p());WorldObject arena=k.object(34836,2912,3609,0);cross(k,arena,t(2912,3609,0),t(2913,3609,0));
        Native950QTrollStrongholdEncounter.Run run=Native950QTrollStrongholdEncounter.RUNS.get(k.p());
        k.check(run!=null&&run.dad!=null,"entering the actual arena starts a private Dad challenge");
        NPC dad=run.npcs[0];k.check(dad!=null&&dad.getHitpoints()==2355,"Dad starts with Wiki23550 life points");
        k.check(!q.flag(k.p(),DAD_DEFEATED),"arena entry does not count as defeating Dad");
        Native950QuestTestFixture stranger=k.viewer("trollstranger",2916,3609,0);k.expectNpcVisible(stranger,dad,false);
        fightDad(k,run.dad);k.check(dad.getHitpoints()==1&&!dad.isDead()&&!q.flag(k.p(),DAD_DEFEATED),"actual lethal hit stops at one engine HP and opens surrender without quest credit");
        k.dialogue("I'll be going now.").tick(2).expectStage(STARTED,DAD_DEFEATED);k.relog();
        cross(k,k.object(34836,2927,3619,0),t(2927,3618,0),t(2927,3619,0));
        k.at(2846,3688,0).object(k.object(34395,2847,3688,0),"Enter").tick(3).check(k.p().matches(t(2837,10090,2)),"the stronghold entrance reaches its installed upper floor");
        k.at(2830,10087,2).tick(2);run=Native950QTrollStrongholdEncounter.RUNS.get(k.p());NPC general=run.npcs[1];
        k.check(general!=null&&general.getHitpoints()==1455,"general private actor has14550 life points");
        k.kill(general).tick(2);pickup(k,PRISON_KEY).expectItem(PRISON_KEY,1);
        k.at(2841,10108,2).object(k.object(3789,2842,10108,2),"Climb-down").tick(3).check(k.p().getPlane()==1,"actual stair descends to the prison entrance");
        WorldObject prison=k.object(3780,2848,10107,1);k.at(2847,10107,1).use(PRISON_KEY,prison).tick(3).expectItem(PRISON_KEY,0).expectStage(STARTED,DAD_DEFEATED|PRISON_OPEN);
        k.check(k.p().matches(t(2848,10107,1)),"consuming the prison key crosses the locked door");k.relog();
        k.at(2851,10106,1).object(k.object(3789,2852,10106,1),"Climb-down").tick(3).check(k.p().getPlane()==0,"actual stairs reach the prison cells");
        prisonReached=save(k.p());k.at(2835,10081,0).tick(2);run=Native950QTrollStrongholdEncounter.RUNS.get(k.p());NPC twig=run.npcs[4],berry=run.npcs[5];
        k.check(twig!=null&&berry!=null&&run.npcs[6]!=null&&run.npcs[7]!=null,"both guards and prisoners are private live actors in the cells");
        k.kill(twig).tick(2);pickup(k,CELL_KEY_1).expectItem(CELL_KEY_1,1);
        k.kill(berry).tick(2);pickup(k,CELL_KEY_2).expectItem(CELL_KEY_2,1);
        WorldObject godric=k.object(3767,2832,10078,0),eadgar=k.object(3765,2832,10082,0);
        k.at(2834,10078,0).use(CELL_KEY_1,godric).tick(3).expectItem(CELL_KEY_1,0).expectStage(GODRIC_FREE,DAD_DEFEATED|PRISON_OPEN);
        k.check(!Native950Achievements.complete(k.p(),123),"freeing Godric alone does not award the quest");
        talk(k,dunstan).expectStage(GODRIC_FREE,DAD_DEFEATED|PRISON_OPEN);k.relog();
        k.at(2834,10082,0).tick(2).use(CELL_KEY_2,eadgar).tick(3).expectItem(CELL_KEY_2,0).expectVarbit(10909,1).expectStage(GODRIC_FREE,DAD_DEFEATED|PRISON_OPEN|EADGAR_FREE);
        k.at(2824,10050,0).object(k.object(3761,2823,10048,0),"Open").tick(3).check(k.p().matches(t(2831,3637,0)),"the discovered secret exit leads outside");
        k.check(q.flag(k.p(),SECRET_OPEN),"using the secret exit persists its discovery");k.relog();
        rescued=save(k.p());k.mark();talk(k,dunstan).expectCompleted(qp,"1 Quest Point<br>2 lamps each giving 10,000 XP (any level 30+ skill)<br>Access to Trollheim and the troll stronghold<br>Access to God Wars Dungeon (with 60 Agility or 60 Strength)").expectStage(COMPLETE,DAD_DEFEATED|PRISON_OPEN|EADGAR_FREE|SECRET_OPEN|Native950QuestRewards.DELIVERED).expectItem(LAMP,2);
        k.check(Native950Achievements.complete(k.p(),123),"Dunstan's genuine completion awards cache achievement123");k.relog();k.check(Native950Achievements.complete(k.p(),123),"quest achievement survives character relog");
        k.mark().item(LAMP,"Rub").choose("Attack").tick(1).expectItem(LAMP,1).expectXp(Skills.ATTACK,10000);
        k.take(LAMP);talk(k,dunstan).expectItem(LAMP,1);talk(k,dunstan).expectItem(LAMP,1);
        k.mark().item(LAMP,"Rub").choose("Attack").tick(1).expectItem(LAMP,0).expectXp(Skills.ATTACK,10000);talk(k,dunstan).expectItem(LAMP,0);k.relog();
        k.check(lampsUsed(q.flags(k.p()))==2,"both lamp entitlements remain consumed across relog");
    }
    static int edges()throws Exception{
        int checks=0;
        try(Native950QuestAcceptanceKit k=new Native950QuestAcceptanceKit(KEY,"troll113",DENULTH_TILE)){
            restore(k,beforeDad);k.liveWorld(DAD_TILE);Native950QTrollStronghold q=module();
            cross(k,k.object(34836,2912,3609,0),t(2912,3609,0),t(2913,3609,0));
            Native950QTrollStrongholdEncounter.Dad first=Native950QTrollStrongholdEncounter.RUNS.get(k.p()).dad;
            first.died(first.f,k.p());k.check(!q.flag(k.p(),DAD_DEFEATED),"forged live death callback cannot defeat Dad");
            WorldObject north=k.object(34836,2927,3619,0);k.at(2927,3618,0);k.f.objectClick(north,1,north.getId());k.tick(4).check(k.p().matches(t(2927,3618,0))&&!q.flag(k.p(),DAD_DEFEATED),"north gate remains locked before actual defeat");
            fightDad(k,first);long stale=first.choiceGeneration;k.at(2912,3609,0);first.decide(stale,false);
            k.check(!q.flag(k.p(),DAD_DEFEATED)&&!World.containsNPC(first.n),"retreat retires Dad and rejects his retained surrender choice");
            cross(k,k.object(34836,2912,3609,0),t(2912,3609,0),t(2913,3609,0));
            Native950QTrollStrongholdEncounter.Dad second=Native950QTrollStrongholdEncounter.RUNS.get(k.p()).dad;
            k.check(second!=first&&second.n.getHitpoints()==2355,"re-entry starts an exact new full-health Dad");
            fightDad(k,second);long oldGeneration=second.choiceGeneration;q.onLogout(k.p());k.relog();second.decide(oldGeneration,false);
            k.check(!q.flag(k.p(),DAD_DEFEATED)&&!World.containsNPC(second.n),"logout cancels surrender and its old callback");
            k.at(2914,3609,0).tick(2);Native950QTrollStrongholdEncounter.Dad third=Native950QTrollStrongholdEncounter.RUNS.get(k.p()).dad;
            k.check(third.n.getHitpoints()==2355,"relog resets the pending Dad fight");fightDad(k,third);
            k.dialogue("I'm not done yet! Prepare to die!").check(!q.flag(k.p(),DAD_DEFEATED)&&!third.n.isDead(),"kill choice still requires the actual final hit");
            k.kill(third.n).tick(2).check(q.flag(k.p(),DAD_DEFEATED)&&third.n.isDead(),"actual final native hit completes the kill branch");
            int flags=q.flags(k.p());third.died(third.f,k.p());k.check(q.flags(k.p())==flags,"replayed Dad death is idempotent");checks+=k.checks;
        }
        try(Native950QuestAcceptanceKit k=new Native950QuestAcceptanceKit(KEY,"troll113",DENULTH_TILE)){
            restore(k,prisonReached);k.liveWorld(GODRIC_TILE,EADGAR_TILE);k.at(2835,10081,0).tick(2);Native950QTrollStronghold q=module();
            Native950QTrollStrongholdEncounter.Run run=Native950QTrollStrongholdEncounter.RUNS.get(k.p());NPC twig=run.npcs[4],berry=run.npcs[5];
            k.giveSkills(Skills.THIEVING,29).npc(twig,"Pickpocket").expectItem(CELL_KEY_1,0).expectMessage("You need level 30 Thieving to pick this guard's pocket.");
            k.giveSkills(Skills.THIEVING,30);Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(0));
            try{
                k.fill(0).npc(twig,"Pickpocket").expectItem(CELL_KEY_1,0).expectMessage("You need room in your backpack for the key.").unfill();
                k.vetoAdds(()->k.npc(twig,"Pickpocket"));k.expectItem(CELL_KEY_1,0);
                k.mark().npc(twig,"Pickpocket").expectItem(CELL_KEY_1,1).expectXp(Skills.THIEVING,0);
                k.npc(twig,"Pickpocket").expectItem(CELL_KEY_1,1).expectMessage("You pick the guard's pocket but find nothing.");
            }finally{Native950BossRandom.overrideForTests(null);}
            WorldObject godric=k.object(3767,2832,10078,0),eadgar=k.object(3765,2832,10082,0);
            k.use(CELL_KEY_1,eadgar).expectItem(CELL_KEY_1,1).expectStage(STARTED,DAD_DEFEATED|PRISON_OPEN);
            k.vetoDeletes(()->k.use(CELL_KEY_1,godric));k.expectItem(CELL_KEY_1,1).expectStage(STARTED,DAD_DEFEATED|PRISON_OPEN);
            NPC oldGodric=run.npcs[6];k.withController(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){if(id==CELL_KEY_1){Native950QuestKills.retire(k.p(),q,6);Native950QTrollStrongholdEncounter.tick(q,k.p());}return true;}},()->k.use(CELL_KEY_1,godric));
            k.expectItem(CELL_KEY_1,1).expectStage(STARTED,DAD_DEFEATED|PRISON_OPEN);k.check(run.npcs[6]!=oldGodric&&!q.freed(k.p(),GODRIC),"a same-ID prisoner replacement during the inventory callback invalidates the captured rescue");
            Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(0.999999));
            try{k.mark().npc(berry,"Pickpocket").expectItem(CELL_KEY_2,0).expectXp(Skills.THIEVING,0);k.check(berry.getId()==1127,"failed pickpocket wakes the same owned Berry actor");}finally{Native950BossRandom.overrideForTests(null);}
            k.kill(berry).tick(2);pickup(k,CELL_KEY_2);
            k.use(CELL_KEY_2,eadgar).expectStage(STARTED,DAD_DEFEATED|PRISON_OPEN|EADGAR_FREE).expectVar(VARIABLE,STARTED).expectVarbit(10909,1);
            k.relog();k.at(2834,10078,0).tick(2).use(CELL_KEY_1,godric).expectStage(GODRIC_FREE,DAD_DEFEATED|PRISON_OPEN|EADGAR_FREE);
            k.check(!Native950Achievements.complete(k.p(),123),"rescuing Eadgar first works but both rescues still wait for Dunstan");
            k.expectMalformedRows(new int[]{0,DAD_DEFEATED},new int[]{STARTED,EADGAR_FREE},new int[]{20,0},new int[]{GODRIC_FREE,DAD_DEFEATED},new int[]{COMPLETE,DAD_DEFEATED|PRISON_OPEN},new int[]{COMPLETE,DAD_DEFEATED|PRISON_OPEN|EADGAR_FREE|LAMPS_MASK});checks+=k.checks;
        }
        try(Native950QuestAcceptanceKit k=new Native950QuestAcceptanceKit(KEY,"troll113",DENULTH_TILE)){
            restore(k,rescued);k.liveWorld(DUNSTAN_TILE);Native950QTrollStronghold q=module();NPC dunstan=k.npc(DUNSTAN,DUNSTAN_TILE);int qp=k.questPoints();
            k.fill(0);talk(k,dunstan).expectStage(COMPLETE,DAD_DEFEATED|PRISON_OPEN|EADGAR_FREE|SECRET_OPEN).expectItem(LAMP,0);
            k.check(Native950QuestRewards.owed(k.p(),q)&&Native950Achievements.complete(k.p(),123)&&k.questPoints()==qp+1,"full backpack completes the genuine quest once with lamps owed");
            k.relog().unfill().fill(1);talk(k,dunstan).expectItem(LAMP,0);k.check(Native950QuestRewards.owed(k.p(),q),"one free slot cannot partially deliver two lamps");
            k.unfill();talk(k,dunstan).expectItem(LAMP,2);k.check(Native950QuestRewards.delivered(k.p(),q),"owed reward is delivered atomically after making room");
            for(int skill=0;skill<Skills.SKILL_COUNT;skill++)k.f.level(skill,29);
            k.item(LAMP,"Rub").expectItem(LAMP,2).expectMessage("You need a skill of at least level 30 to use this lamp.");
            k.giveSkills(Skills.ATTACK,30,Skills.DEFENCE,30);k.p().setXpLocked(true);k.item(LAMP,"Rub").expectItem(LAMP,2).expectMessage("Your experience is locked, so the lamp stays unrubbed.");k.p().setXpLocked(false);
            k.mark().item(LAMP,"Rub");k.p().setXpLocked(true);k.choose("Attack").expectItem(LAMP,2).expectXp(Skills.ATTACK,0);k.p().setXpLocked(false);
            k.mark().item(LAMP,"Rub");int slot=k.f.slot(LAMP);k.p().getInventory().items.set(slot,new com.rs.game.item.Item(LAMP));k.choose("Attack").expectItem(LAMP,2).expectXp(Skills.ATTACK,0);
            k.vetoDeletes(()->k.item(LAMP,"Rub").choose("Attack"));k.expectItem(LAMP,2);k.check(lampsUsed(q.flags(k.p()))==0,"refused or stale lamp choices never spend an entitlement");
            k.mark().item(LAMP,"Rub").choose("Attack").expectItem(LAMP,1).expectXp(Skills.ATTACK,10000);k.relog();
            k.take(LAMP).fill(0);talk(k,dunstan).expectItem(LAMP,0);k.unfill();talk(k,dunstan).expectItem(LAMP,1);talk(k,dunstan).expectItem(LAMP,1);
            k.check(lampsUsed(q.flags(k.p()))==1&&k.questPoints()==qp+1,"reclaims preserve consumed entitlements and never repeat quest points");checks+=k.checks;
        }
        return checks;
    }
    static Native950QuestAcceptanceKit pickup(Native950QuestAcceptanceKit k,int item){
        com.rs.game.item.floor.FloorItem dropped=k.floorItem(item);int before=k.f.amount(item);k.tryPickup(item);
        if(k.f.amount(item)==before){k.button(Native950AreaLoot.INTERFACE,Native950AreaLoot.LOOT_ALL,1,-1,-1).tick(2);}
        return k.check(k.f.amount(item)==before+dropped.getAmount()&&!World.getRegion(dropped.getTile().getRegionId()).getGroundItemsSafe().contains(dropped),"encrypted ground Take and optional Loot all collect actual quest key "+item);
    }
    static void cross(Native950QuestAcceptanceKit k,WorldObject object,WorldTile from,WorldTile to){
        k.at(from);k.f.objectClick(object,1,object.getId());k.check(k.decoded() instanceof Native950Actions.ObjectAction,"gate action traverses the encrypted client transport");k.tick(5).check(k.p().matches(to),"gate crosses from "+from+" to "+to+", actual "+k.p());
    }
    static Native950QuestAcceptanceKit talk(Native950QuestAcceptanceKit k,NPC n,Object... choices){
        k.open(n);if(k.f.dialogue()==1188&&k.menu().contains("Troll Stronghold"))k.choose("Troll Stronghold");return Native950QDeathPlateauAcceptance.through(k,choices);
    }
    static void fightDad(Native950QuestAcceptanceKit k,Native950QTrollStrongholdEncounter.Dad dad)throws Exception{
        Native950MeleeCombat combat=Native950World.getInstance().nativeCombat();combat.attach(k.p());
        try{k.f.approachNpc(dad.n);k.f.sync();k.f.npcClick(dad.n,2);k.check(k.decoded() instanceof Native950Actions.NpcAction&&((Native950Actions.NpcAction)k.decoded()).index()==dad.n.getIndex(),"encrypted Attack targets this private Dad");
            for(int i=0;i<1500&&!dad.choice;i++){World.currentTime++;com.rs.utils.Utils.advanceClockForTests(600);com.rs.cores.CoresManager.drainNativeTick();Native950BossStatus.tick();k.p().setHitpoints(k.p().getMaxHitpoints());List<NPC> roster=roster();k.f.worldTick(combat::beforeMovement,()->{for(NPC n:roster)n.processNative950Movement();combat.afterMovement();});for(NPC n:roster)n.resetMasks();}
            k.tick(0);k.check(dad.choice,"actual native combat reached Dad surrender (HP"+dad.n.getHitpoints()+",pending"+dad.pending+",closed"+dad.closed+")");
        }finally{combat.detach(k.p());}
    }
    @SuppressWarnings("unchecked")static List<NPC> roster()throws Exception{java.lang.reflect.Field f=Native950World.class.getDeclaredField("npcs");f.setAccessible(true);return new ArrayList<>((List<NPC>)f.get(Native950World.getInstance()));}
}
