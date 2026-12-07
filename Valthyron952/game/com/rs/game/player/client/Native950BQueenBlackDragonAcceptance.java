package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Encrypted solo entrance/artefacts and native damage transitions, plus deterministic special-mechanic checks. */
public final class Native950BQueenBlackDragonAcceptance {
    static int checks;
    static void check(boolean v,String why){checks++;if(!v)throw new AssertionError(why);}
    public static void main(String[] args){try{
        System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.9));Native950World world=Native950World.getInstance();world.manualTicksForTest(true);
        Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-qbd-acceptance-"));world.execute(()->{run(world,store);return null;}).get(900,TimeUnit.SECONDS);
        System.out.println("PASS Native950BQueenBlackDragonAcceptance: "+checks+" checks");System.exit(0);
    }catch(Throwable t){t.printStackTrace();System.exit(1);}}
    static void tick(int ticks){Native950BossSeamAcceptance.tick(ticks);}
    /** BOSSAUTH zamorak: Transcript:Summoning portal - after Investigate's description box (1186 continue), "Select an Option" -> "Proceed.". */
    static void proceed(Native950BossSeamAcceptance.Client a){cont(a);tick(2);Native950BAraxxorAcceptance.reply(a,8);tick(2);}
    static void cont(Native950BossSeamAcceptance.Client a){io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(6);b.writeInt((1186<<16)|8);b.writeByte(255);b.writeByte(127);a.send(101,b);}
    static void healed(Player p,int ticks){for(int i=0;i<ticks;i++){p.setHitpoints(p.getMaxHitpoints());tick(1);}}
    static void run(Native950World world,Native950SaveStore store)throws Exception{
        Native950BossHooks.preload();world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));world.addAuthoredNpc(bank,null,0);
        Native950BossSeamAcceptance.Client a=new Native950BossSeamAcceptance.Client(world,"qbd-a",1,new int[]{17,23,29,31},Native950BQueenBlackDragon.OUTSIDE,content,store,bank);
        try{
            Native950BQueenBlackDragon m=(Native950BQueenBlackDragon)Native950BossRegistry.module("queen-black-dragon");check(m!=null,"module loaded: "+Native950BossRegistry.failures());m.verifyCacheBindings();
            WorldObject portal=Native950BossSeamAcceptance.objectAt(70812,new WorldTile(1200,6498,0));check(portal!=null,"950 portal placed");
            a.object(portal,2,70812);tick(8);check(Native950BossInstances.of(a.player)==null,"under60Summoning refused");
            for(int skill=0;skill<25;skill++)Native950KingBlackDragonAcceptance.level(a.player,skill,99);
            a.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(861,1));a.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(882,1000));a.player.getAppearence().generateAppearenceData();
            a.player.getCombatDefinitions().setAutoRetaliate(false);a.move(Native950BQueenBlackDragon.OUTSIDE);a.object(portal,2,70812);healed(a.player,12);
            Native950BossInstances.Session s=Native950BossInstances.of(a.player);check(s!=null&&s.key().equals(m.key()),"encrypted solo portal creates scene");
            Native950BQueenBlackDragonEncounter e=m.encounter(a.player);check(e!=null,"encounter built");e.nextAttack=Long.MAX_VALUE;healed(a.player,15);
            check(e.queen.getHitpoints()==2500&&e.queen.getMaxHitpoints()==2500,"first25kphase pool");check(Native950BossHud.shownStruct(a.player)==4912&&Native950BossHud.sentVarbit(a.player,53294)==100000&&Native950BossHud.sentVarbit(a.player,53292)==100000,"QBD HUD shows all four pools");
            a.npc(e.queen,2);tick(2);check(world.nativeCombat().engagedTarget(a.player)==e.queen,"encrypted Attack engages native QBD");
            int before=Native950BossKillCount.kills(a.player,m.key());
            e.queen.setHitpoints(1250);e.transform(15506);check(e.queen.getHitpoints()==1250&&e.queen.getMaxHitpoints()==2500,"form transform preserves phase health");
            Native950BossFight.Incoming magic=new Native950BossFight.Incoming(a.player,null,1000,Hit.HitLook.MAGIC_DAMAGE,2,Native950BossFight.Kind.ABILITY,"test",false,-1);e.incoming(e.fight,magic);check(magic.lifePoints()==750,"crystal resists magic25percent");
            e.transform(15507);Native950BossFight.Incoming melee=new Native950BossFight.Incoming(a.player,null,1000,Hit.HitLook.MELEE_DAMAGE,0,Native950BossFight.Kind.ABILITY,"test",false,-1);e.incoming(e.fight,melee);check(melee.lifePoints()==750,"carapace resists physical25percent");e.transform(15454);
            for(int phase=1;phase<=3;phase++){
                e.queen.setHitpoints(1);world.nativeCombat().abilityHit(a.player,e.queen,100000,false,Hit.HitLook.RANGE_DAMAGE,1);
                check(e.unguarded&&e.phase==phase&&!e.queen.isDead(),"phase"+phase+"lethal unlocksartefact");check(Native950BossKillCount.kills(a.player,m.key())==before,"noKCbeforefinalartefact");
                world.nativeCombat().stop(a.player);
                WorldObject artefact=e.artefacts[phase-1].object();a.object(artefact,1,artefact.getId());healed(a.player,30);
                check(e.phase==phase+1&&!e.unguarded&&e.queen.getHitpoints()==2500,"encrypted artefact advances phase"+phase+" hooks="+Native950BossHooks.failures());e.nextAttack=Long.MAX_VALUE;check(Native950BossHud.sentVarbit(a.player,53292)==(4-phase)*25000&&Native950BossHud.sentVarp(a.player,10949)==phase,"QBD HUD consumes completed phase pool "+phase);
                a.move(s.instance().tileOf(Native950BQueenBlackDragon.ENTRY));healed(a.player,2);a.npc(e.queen,2);healed(a.player,2);
            }
            e.souls(a.player);healed(a.player,2);long souls=e.battle.npcs().stream().filter(n->n.getId()==15510&&!n.isDead()).count();check(souls==4,"phase4summons4souls");
            e.startTimeStop(a.player);check(e.caster!=null,"timestopselectssoul");healed(a.player,18);check(Native950BossStatus.timeStopped(a.player),"timestopfreezesafterwarning");
            int hp=a.player.getHitpoints();e.hit(a.player,Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("test deferred").hardness(Native950BossAttack.Hardness.HARD).range(1000,1000).build());check(a.player.getHitpoints()==hp&&e.heldHits.size()==1,"queenhitdeferredwhilefrozen");
            WorldTile held=new WorldTile(a.player);a.walk(held.getX()+1,held.getY());tick(1);check(a.player.matches(held),"encryptedwalkrefusedduringtimestop");
            a.give(24337,1);int slot=a.player.getInventory().getItems().getThisItemSlot(24337);a.itemOption(slot,1);tick(1);check(a.player.getInventory().containsItem(24337,1),"time stop rejects item actions");
            int remaining=(int)(e.stopUntil-e.fight.now());healed(a.player,Math.max(0,remaining-1));int releaseHp=a.player.getHitpoints();tick(1);
            check(!Native950BossStatus.timeStopped(a.player)&&e.heldHits.isEmpty(),"timestopexpiresanddeliversqueuedhits");check(a.player.getHitpoints()<=releaseHp-100,"deferred1000LPhitactuallylandsonrelease");
            a.player.addSuperAntiFire(600000);e.extreme(a.player);healed(a.player,4);check(e.forgeWindow(a.player),"extremebreathforgingwindow");m.useInventory(a.player,slot,24337,"Brandish");check(a.player.getInventory().containsItem(24338,1),"royalcrossbowforgesonlyinwindow");
            healed(a.player,4);e.nextAttack=Long.MAX_VALUE;a.move(s.instance().tileOf(Native950BQueenBlackDragon.ENTRY));healed(a.player,2);a.npc(e.queen,2);healed(a.player,2);
            e.queen.setHitpoints(1);world.nativeCombat().abilityHit(a.player,e.queen,100000,false,Hit.HitLook.RANGE_DAMAGE,1);check(e.unguarded&&e.phase==4,"finalpoolunlocksfinalartefact");
            WorldObject last=e.artefacts[3].object();a.object(last,1,last.getId());healed(a.player,30);
            check(e.complete&&!e.queen.isDead()&&e.queen.getId()==15509,"finalartefactputsQueenbacktosleep");check(Native950BossHud.shownStruct(a.player)==-1,"QBD final artefact closes HUD while Queen remains alive");check(Native950BossKillCount.kills(a.player,m.key())==before+1,"onecompletedQBDkill");
            e.activate(a.player,3);check(Native950BossKillCount.kills(a.player,m.key())==before+1,"repeatfinalactivationcannotduplicateKC");
            List<Item> rewards=Native950BossRewardContainers.contents(a.player,m.key());check(!rewards.isEmpty(),"cofferhasdurablerewards");
            check(rewards.stream().anyMatch(i->i.getId()==536&&i.getAmount()==8),"guaranteed8dragonbones");check(rewards.stream().anyMatch(i->i.getId()==24368&&i.getAmount()==1),"firstjournalguaranteed");
            for(NPC n:e.battle.npcs())if(n!=e.queen)check(n.isDead()||n.hasFinished(),"allfinaladdsremoved");
            a.move(s.instance().tileOf(Native950BQueenBlackDragon.ENTRY));WorldObject stair=e.stairs.object();a.object(stair,1,70790);healed(a.player,5);check(a.player.matches(s.instance().tileOf(Native950BQueenBlackDragon.VAULT)),"encryptedstairsentercopiedvault");
            WorldObject coffer=Native950BossSeamAcceptance.objectAt(70815,s.instance().tileOf(new WorldTile(1310,6108,0)));check(coffer!=null,"coffermultilocexists");
            a.clearInventory();a.give(1277,28);int pending=rewards.stream().mapToInt(Item::getAmount).sum();a.object(coffer,1,70816);healed(a.player,14);
            check(Native950BossRewardContainers.contents(a.player,m.key()).stream().mapToInt(Item::getAmount).sum()==pending,"fullbackpackpreservescoffercontents");
            a.clearInventory();a.object(coffer,1,70817);healed(a.player,5);check(a.player.getInventory().containsItem(536,8),"cofferclaimdeliversbones");
            int claims=0;while(!Native950BossRewardContainers.contents(a.player,m.key()).isEmpty()&&claims++<20){a.clearInventory();a.object(coffer,1,70817);healed(a.player,3);}
            check(Native950BossRewardContainers.contents(a.player,m.key()).isEmpty(),"allcofferrewardscanbeclaimedwithoutloss");
            a.object(coffer,1,70817);healed(a.player,3);check(Native950BossRewardContainers.contents(a.player,m.key()).isEmpty(),"repeatclaimcannotduplicate");
            WorldObject again=Native950BossSeamAcceptance.objectAt(70813,s.instance().tileOf(new WorldTile(1319,6108,0)));check(again!=null,"vaultportalexists");
            a.object(again,2,70813);healed(a.player,14);Native950BossInstances.Session next=Native950BossInstances.of(a.player);check(next!=null&&next!=s&&m.encounter(a.player).phase==1,"encryptedvaultquickstartcreatesfreshattempt");
            check(Native950BossHooks.failures().isEmpty(),"noisolatedhooks "+Native950BossHooks.failures());a.healthy("QBD mechanics");
        }finally{world.releaseForTest(a.session);a.released=true;}
    }
}
