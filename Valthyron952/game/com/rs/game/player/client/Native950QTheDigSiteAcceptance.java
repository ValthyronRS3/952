package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.util.*;
import static com.rs.game.player.client.Native950QTheDigSite.*;

/** Encrypted, real-map quest walkthrough and pendant/museum action boundaries. No live saves. */
public final class Native950QTheDigSiteAcceptance {
    public static void main(String[]args){Native950QuestAcceptanceKit.main(args,"The Dig Site and museum pendants",KEY,new WorldTile(3351,3344,0),k->{walkthrough(k);save(k.p(),"actual-dig-site.save");museum(k);save(k.p(),"actual-dig-site-museum.save");boundaries(k);k.check(Native950QuestHooks.failures().isEmpty(),"Clean quest hook ledger");});}
    static byte[] save(Player p,String name)throws Exception {Native950Save base=Native950Skilling.containers(p).saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane());byte[] data=Native950SaveStore.encode(Native950PlayerBinder.capture(p,base,1234));java.nio.file.Path dir=java.nio.file.Paths.get("temp/achievements-iteration3-20261002/dig-site/saves");java.nio.file.Files.createDirectories(dir);java.nio.file.Files.write(dir.resolve(name),data);return data;}
    static void finishDialog(Native950QuestAcceptanceKit k){for(int i=0;i<80&&k.f.player.getDialogueManager().hasDialogue();i++){int face=k.f.dialogue();if(face==1188)break;k.f.cont();k.f.run(1);}}
    static NPC near(Native950QuestAcceptanceKit k,int id,int x,int y){return k.npc(id,x,y,0);}
    static WorldObject object(int id,int x,int y){for(WorldObject o:World.getRegion(new WorldTile(x,y,0).getRegionId(),true).getAllObjects())if(o.getId()==id&&o.getX()==x&&o.getY()==y&&Native950QuestReach.current(o))return o;for(WorldObject o:World.getRegion(new WorldTile(x,y,0).getRegionId()).getSpawnedObjects())if(o.getId()==id&&o.getX()==x&&o.getY()==y&&Native950QuestReach.current(o))return o;throw new AssertionError("Missing actual object "+id+" at "+x+","+y);}
    static void rollTo(int n){testRolls=bound->Math.min(n,bound-1);}
    static void walkthrough(Native950QuestAcceptanceKit k)throws Exception {
        Native950QTheDigSite q=quest();q.verifyCacheBindings();
        k.liveWorld(new WorldTile(3351,3345,0),new WorldTile(3377,3444,0),EAST_IN,new WorldTile(3351,9755,0),new WorldTile(3261,3445,0));
        NPC examiner=near(k,618,3351,3345),seth=near(k,26380,3328,3383),guide=near(k,620,3375,3371),terry=near(k,619,3363,3346);
        NPC[] students={near(k,615,3335,3411),near(k,616,3377,3402),near(k,617,3357,3426)};
        WorldObject teddy=object(2358,3350,3383),pan=object(2363,3382,3371),grid=object(89767,3380,3401),east=object(2350,3377,3444),west=object(2351,3356,3433);
        k.expectPlacedOnce(618,new WorldTile(3351,3345,0)).expectPlacedOnce(614,new WorldTile(3351,9819,0));
        k.object(grid,"Dig").expectStage(0);k.check(!Native950Achievements.complete(k.p(),34),"Fresh quest achievement incomplete");
        k.talk(examiner,"Not Right Now").expectStage(0);k.talk(examiner,"Accept Quest").expectStage(0);
        k.give(11195,1).use(11195,near(k,5934,3259,3443)).expectItem(11195,1);k.check(!Native950DigSiteMuseum.unlocked(k.p()),"Unfinished quest cannot identify necklace");
        enchant(k);k.take(11194);
        k.give(1660,1).give(8018,1).use(8018,1660).expectItem(11194,0).expectItem(8018,1).clearBackpack();
        k.level(Skills.THIEVING,99).level(Skills.AGILITY,10).level(Skills.HERBLORE,10);
        k.give(1205,28).talk(examiner,"Accept Quest").expectStage(0).expectItem(682,0).clearBackpack();
        k.talk(examiner,"Accept Quest").expectStage(1).expectItem(682,1).relog();
        k.talk(seth).expectItem(682,0).expectItem(683,1).relog();
        k.talk(examiner).expectStage(2);k.closeModal();k.talk(students[0]);k.check(!q.flag(k.p(),learned(1,0))&&!q.flag(k.p(),STAMP),"Aborted initial attempt cannot learn answers");k.talk(examiner,1,1,1).expectStage(2).relog();
        k.object(teddy,"Search").expectItem(673,1);
        k.at(3373,3370,0).pickup(677).expectItem(677,1);
        k.object(pan,"Pan").tick(5).expectItem(679,0);
        k.give(712,1).talk(guide).expectItem(712,0);rollTo(200);
        k.object(pan,"Pan").tick(5).expectItem(679,1);k.item(679,"Search").expectItem(672,1).expectItem(677,1);
        NPC workman=near(k,613,3376,3442);int tries=0;while(k.f.amount(671)==0&&tries++<120){k.p().unlock();k.npc(workman,"Pickpocket").tick(6);}
        k.check(k.f.amount(671)>0,"Actual workman pickpocket acquired animal skull");
        k.use(671,students[0]);int skullSlot=k.f.slot(671);k.p().getInventory().items.set(skullSlot,new Item(671));k.dialogue();k.check(!q.flag(k.p(),learned(1,0))&&k.f.amount(671)>0,"Replaced exact item-on-NPC claim cannot consume replacement");
        for(NPC n:students)k.talk(n);k.expectItem(671,0).expectItem(672,0).expectItem(673,0);
        k.talk(examiner,"Take the exam",2,3,2).expectStage(2);
        k.talk(examiner,"Take the exam",1,3,2).expectStage(3).expectItem(691,1).expectItem(676,1).relog();
        for(NPC n:students)k.talk(n);k.talk(examiner,"Take the exam",3,1,2).expectStage(4).expectItem(692,1).expectItem(675,1).relog();
        rollTo(130);k.object(pan,"Pan").tick(5).item(679,"Search").expectItem(1625,1);
        for(NPC n:students)k.talk(n);k.expectItem(1625,0).take(670);k.talk(examiner,"Take the exam",1,1,3).expectStage(5).expectItem(693,1).expectItem(669,1).expectItem(670,1).relog();
        for(int level=1;level<=3;level++)k.talk(seth).expectItem(690+level,0);k.talk(seth,"Chocolate cake").expectItem(1897,1);k.talk(seth).expectItem(1897,1);k.check(q.flag(k.p(),CERT_REWARD),"Actual certificate deposits and optional one-time reward");
        rollTo(4);k.object(grid,"Dig").tick(5).expectStage(6).expectItem(681,1).relog();
        k.talk(terry);finishDialog(k);k.expectStage(7).expectItem(681,0).expectItem(696,1).relog();
        k.take(954).give(954,2);k.object(east,"Operate").expectItem(696,0);k.object(east,"Operate").expectItem(954,1);k.object(east,"Operate").tick(3);k.check(k.p().matches(EAST_IN),"Eastern winch reaches actual pre-explosion cavern");
        WorldObject brick=object(2362,3378,9824);k.object(brick,"Search");finishDialog(k);k.choose("Rock pick").dialogue();k.check(q.flag(k.p(),BRICK),"Actual blocked brick examined");
        k.object(object(2352,3369,9826),"Climb up").tick(3);k.check(k.p().matches(EAST_OUT),"Actual rope exit");
        k.object(west,"Operate").expectItem(954,0);k.object(west,"Operate").tick(3);k.check(k.p().matches(WEST_IN),"Western winch reaches Doug");
        k.talk(near(k,614,3351,9819)).expectItem(709,1);k.object(object(2353,3352,9816),"Climb up").tick(3);
        k.object(east,"Operate").tick(3);WorldObject chest=object(2361,3383,9845);k.object(chest,"Open").expectItem(709,0);k.object(object(2360,3383,9845),"Search").expectItem(701,1);
        k.at(3384,9844,0).tick(3).pickup(708).expectItem(708,1);
        WorldObject barrel=object(2359,3389,9847);k.give(229,1).object(barrel,"Open").dialogue("Trowel").expectVarbit(9921,1);k.object(barrel,"Search").dialogue("Vial").expectItem(703,1).expectVarbit(9921,0);
        k.object(object(2355,3389,9850),"Search").expectItem(973,1).item(973,"Grind").expectItem(704,1);
        k.mark();k.use(701,703).expectItem(705,1).expectXp(Skills.HERBLORE,2.5).use(704,705).expectItem(706,1).expectXp(Skills.HERBLORE,5).use(708,706).expectItem(707,1).expectXp(Skills.HERBLORE,12.5); // SKILLS15 herblore: Mixed chemicals (step 1)/(step 2) "skill1exp = 2.5", Chemical compound 7.5
        k.object(brick,"Search").dialogue("Chemical compound").expectItem(707,0).expectStage(7).relog();
        k.object(brick,"Search").dialogue("Tinderbox").tick(3).expectStage(8).relog();
        k.check(k.p().getY()<9800,"Explosion changes to mapped open-temple copy");WorldObject tablet=object(17369,3373,9746);k.object(tablet,"Take").expectItem(699,1).relog();
        while(k.p().getInventory().getFreeSlots()>0)k.f.give(1205,1);k.tick(2);
        k.mark();k.use(699,terry).dialogue();k.expectStage(9).expectItem(699,0).expectItem(2357,0).expectXp(Skills.MINING,0).expectXp(Skills.HERBLORE,0);
        k.check(Native950QuestRewards.owed(k.p(),q),"Full backpack preserves fixed reward debt");k.relog();k.take(1205).mark();k.talk(terry).expectItem(2357,2).expectXp(Skills.MINING,15300).expectXp(Skills.HERBLORE,2000);k.talk(terry).expectItem(2357,2);k.check(Native950Achievements.complete(k.p(),34),"Actual quest completion achievement");
        k.check(Native950QuestRewards.delivered(k.p(),q),"Quest fixed rewards delivered once");k.relog();testRolls=null;
    }
    static void museum(Native950QuestAcceptanceKit k)throws Exception {
        k.clearBackpack().at(3261,3447,0);WorldObject gate=object(24536,3261,3446);k.f.objectClick(gate,1,24536);k.tick(6);k.check(k.p().matches(Native950DigSiteMuseum.IN),"Museum gate entrance after quest");
        WorldObject tools=object(24535,3262,3442);for(String name:new String[]{"Trowel","Rock pick","Specimen brush","Leather gloves","Leather boots"}){k.at(tools);k.f.objectClick(tools,1,tools.getId());k.tick(3).dialogue(name);}
        k.expectItem(676,1).expectItem(675,1).expectItem(670,1);k.item(1059,"Wear").item(1061,"Wear");WorldObject rocks=object(125040,3264,3446),table=object(24556,3259,3445);
        // First RNG is crumble (99), second is the 1/51 necklace row (12).
        testRolls=bound->bound==100?99:bound==51?12:0;
        k.object(rocks,"Take").expectItem(11175,1);k.worn(1059,"Remove").use(11175,table).tick(5).expectItem(11175,1).expectItem(11195,0);k.item(1059,"Wear");
        k.use(11175,table);k.p().getActionManager().forceStop();k.tick(5).expectItem(11175,1).expectItem(11195,0);
        k.use(11175,table).tick(5).expectItem(11195,1);k.check(!Native950DigSiteMuseum.unlocked(k.p()),"Cleaning alone has not learned enchantment");
        NPC archaeologist=near(k,5934,3259,3443);
        Native950FeatureState pre=Native950FeatureState.stored(k.p());TreeMap<Integer,Integer> full=new TreeMap<>();for(int i=0;i<Native950AchievementEvents.MAX_ENTRIES;i++)full.put(0x60000000+i,1);pre.with(Native950AchievementEvents.TAG,Native950AchievementEvents.encode(full)).commit(k.p());
        k.use(11195,archaeologist).expectItem(11195,1);k.check(!Native950DigSiteMuseum.unlocked(k.p()),"Full saved event journal retains necklace and no unlock");pre.commit(k.p());k.tick(2);
        k.use(11195,archaeologist).expectItem(11195,0);k.check(Native950Achievements.complete(k.p(),2168)&&Native950DigSiteMuseum.unlocked(k.p()),"Real specimen identification unlocks pendant");k.relog();
        exhibits(k,rocks,table,archaeologist);enchant(k);k.take(11194);
        k.give(1660,1).give(8018,1).use(8018,1660).expectItem(11194,1).expectItem(8018,0);k.level(Skills.MAGIC,49);
        k.at(3260,3444,0).item(11194,"Rub").dialogue("Varrock Dig Site").tick(3).expectItem(11193,1);k.check(k.p().matches(Native950DigSiteMuseum.DEST[0])&&Native950Achievements.complete(k.p(),964),"Accepted pendant teleport reaches Dig Site and awards964");k.relog();
        k.item(11193,"Wear").worn(11193,"Exam Centre").tick(3);k.check(k.p().matches(Native950DigSiteMuseum.DEST[2])&&k.p().getEquipment().getItem(2).getId()==11192,"Worn exact pendant charge use");testRolls=null;
    }
    static void useDisplay(Native950QuestAcceptanceKit k,int id,WorldObject base){k.f.approach(base);WorldObject drawn=new WorldObject(k.clientForm(base),base.getType(),base.getRotation(),base.getX(),base.getY(),base.getPlane());k.f.useItemOnObject(id,drawn);k.tick(4);}
    static void exhibits(Native950QuestAcceptanceKit k,WorldObject rocks,WorldObject table,NPC archaeologist)throws Exception {
        int[] x={3262,3262,3259,3259,3259},y={3448,3450,3452,3450,3448},rolls={0,3,13,9,6};
        for(int i=0;i<5;i++){final int target=rolls[i];testRolls=bound->bound==100?99:bound==51?target:0;int id=Native950DigSiteMuseum.FINDS[i];WorldObject display=object(Native950DigSiteMuseum.CASES[i],x[i],y[i]);
            k.object(rocks,"Take").use(11175,table).tick(5).expectItem(id,1);useDisplay(k,id,display);k.expectItem(id,1);k.check(!Native950DigSiteMuseum.shown(quest(),k.p(),i),"Unidentified specimen cannot be displayed");
            k.use(id,archaeologist);int wrong=(i+1)%5;useDisplay(k,id,object(Native950DigSiteMuseum.CASES[wrong],x[wrong],y[wrong]));k.expectItem(id,1);useDisplay(k,id,display);k.expectItem(id,0).expectVarbit(Native950DigSiteMuseum.BITS[i],1);k.check(Native950DigSiteMuseum.kudos(quest(),k.p())==(i+1)*10,"Actual exhibit increments only specimen Kudos");
        }
        k.relog();k.check(Native950DigSiteMuseum.kudos(quest(),k.p())==50,"Five actual displays persist");testRolls=bound->bound==100?99:0;k.object(rocks,"Take").use(11175,table).tick(5).expectItem(11182,0).expectItem(687,1);
    }
    static void enchant(Native950QuestAcceptanceKit k)throws Exception {
        boolean allowed=Native950DigSiteMuseum.unlocked(k.p());k.level(Skills.MAGIC,49).give(1660,1).give(554,5).give(564,1).use(564,1660);
        java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("productionMenu");field.setAccessible(true);Native950ProductionMenu menu=(Native950ProductionMenu)field.get(k.f.input);
        k.check(menu.isNativeOpen(),"Cosmic rune on ruby necklace opens real native enchant Make-X");Native950ProductionUiCatalog.Category category=Native950ProductionUiCatalog.byId(menu.currentCategoryId());int ordinal=-1;
        for(int i=0;i<category.displayIds.length;i++)if(Native950ProductionUiCatalog.outputId(category.displayIds[i])==11194)ordinal=i;
        k.check(ordinal>=0,"Cache category offers Dig Site pendant output");k.button(1371,22,1,1+4*ordinal,11194).button(1371,20,1,0,-1).respond(1370,30,-1).tick(8).expectItem(11194,allowed?1:0).expectItem(1660,allowed?0:1).expectItem(554,allowed?0:5).expectItem(564,allowed?0:1);menu.close();
    }
    static void boundaries(Native950QuestAcceptanceKit k)throws Exception {
        k.clearBackpack().give(11194,1).at(3260,3444,0);int before=k.f.amount(11194);k.p().getControlerManager().startControler(new Controller(){public void start(){}public boolean processItemTeleport(WorldTile to){return false;}});
        k.item(11194,"Rub").dialogue("Varrock Dig Site").tick(3).expectItem(11194,before);k.check(k.p().getX()==3260,"Controller refusal preserves charge and location");k.p().getControlerManager().forceStop();
        k.p().getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int count){if(id==11194){int slot=k.f.slot(id);k.p().getInventory().items.set(slot,new Item(id));}return true;}});
        k.item(11194,"Rub").dialogue("Varrock Dig Site").tick(3).expectItem(11194,before);k.check(k.p().getX()==3260,"Same-ID item replacement cancels exact teleport claim");k.p().getControlerManager().forceStop();
        arrivalBoundaries(k);
        long word=quest().word(k.p());k.p().getVarsManager().setVar(2205,0);k.check(quest().word(k.p())==word&&quest().status(k.p())==2,"Client variable does not alter durable quest state");quest().publish(k.p());
    }
    static void resetArrival(Player p){Native950FeatureState state=Native950FeatureState.stored(p);TreeMap<Integer,Integer> map=Native950AchievementEvents.decode(state.get(Native950AchievementEvents.TAG));map.remove(964<<16);p.getVarsManager().setVarBit(15592,0);state.with(Native950AchievementEvents.TAG,Native950AchievementEvents.encode(map)).commit(p);Native950AchievementEvents.publish(p);}
    static void pending(Native950QuestAcceptanceKit k,WorldTile origin){k.clearBackpack().give(11194,1).at(origin);resetArrival(k.p());k.item(11194,"Rub").dialogue("Varrock Dig Site");k.check(k.p().getNextWorldTile()!=null,"Pendant scheduled before world movement");k.check(!Native950Achievements.complete(k.p(),964),"Departure has no arrival credit");Native950DigSiteMuseum.arrived(k.p());k.check(!Native950Achievements.complete(k.p(),964),"Player tick before movement has no arrival credit");}
    static void arrivalBoundaries(Native950QuestAcceptanceKit k)throws Exception {
        WorldTile start=new WorldTile(3260,3444,0),dest=Native950DigSiteMuseum.DEST[0];
        pending(k,start);k.p().setNextWorldTile(null);k.tick(2);k.check(!Native950Achievements.complete(k.p(),964),"Cancelled pending teleport has no credit");
        pending(k,start);k.p().setNextWorldTile(new WorldTile(dest));k.tick(2);k.check(k.p().matches(dest)&&!Native950Achievements.complete(k.p(),964),"Replacement teleport to same target does not redeem original receipt");
        pending(k,start);k.p().setNextWorldTile(new WorldTile(3351,3344,0));k.tick(2);k.check(!Native950Achievements.complete(k.p(),964),"Unrelated teleport does not redeem receipt");
        pending(k,start);quest().onLogout(k.p());k.relog().tick(2);k.check(!Native950Achievements.complete(k.p(),964),"Logout/relog expires pending arrival");
        pending(k,start);k.p().getControlerManager().startControler(new Controller(){public void start(){}});k.tick(2);k.check(!Native950Achievements.complete(k.p(),964),"Controller replacement before arrival has no credit");k.p().getControlerManager().forceStop();
        pending(k,dest);long generation=k.p().getNative950TeleportArrivalGeneration();k.check(k.p().matches(dest)&&!Native950Achievements.complete(k.p(),964),"Standing at destination alone has no credit");k.tick(2);k.check(k.p().getNative950TeleportArrivalGeneration()==generation+1&&Native950Achievements.complete(k.p(),964),"Actual same-tile teleport earns credit");k.relog();
        k.clearBackpack().give(11194,1).at(start);resetArrival(k.p());k.p().getControlerManager().startControler(new Controller(){public void start(){}public void magicTeleported(int type){k.p().setNextWorldTile(new WorldTile(dest));}});
        k.item(11194,"Rub").dialogue("Varrock Dig Site").tick(2);k.check(!Native950Achievements.complete(k.p(),964),"Post-cast callback replacement invalidates receipt");k.p().getControlerManager().forceStop();
        k.clearBackpack().give(11194,1).at(start);k.p().getControlerManager().startControler(new Controller(){public void start(){}public boolean processItemTeleport(WorldTile to){to.setLocation(new WorldTile(3351,3344,0));return true;}});
        k.item(11194,"Rub").dialogue("Varrock Dig Site").tick(2);k.check(k.p().matches(dest)&&Native950Achievements.complete(k.p(),964),"Controller cannot mutate canonical pendant destination");k.p().getControlerManager().forceStop();
        k.clearBackpack().give(11190,1).at(start);k.item(11190,"Rub").dialogue("Exam Centre").tick(2).expectItem(11190,0);k.check(k.p().matches(Native950DigSiteMuseum.DEST[2]),"Last charge crumbles on accepted arrival");
    }
}
