package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real encrypted entrances/settings, actual native boss deaths and isolated full character saves.
 * Gear, levels, faction KC, harmless rolls and large registered ability hits are test fixtures;
 * no Session, roster, solo provenance, achievement trace or achievement receipt is fabricated. */
public final class Native950AchievementSoloEntryAcceptance {
    private static int checks;
    private static Native950World world;
    private static Native950Content content;
    private static Native950SaveStore saves;
    private static NPC banker;
    private static final List<Native950BossSeamAcceptance.Client> clients=new ArrayList<>();
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    private static void ticks(int n){for(int i=0;i<n;i++){for(Native950BossSeamAcceptance.Client c:clients)if(!c.player.isDead())c.player.setHitpoints(c.player.getMaxHitpoints());Native950BossSeamAcceptance.tick(1);}}
    private static Native950BossSeamAcceptance.Client login(String name,int index,WorldTile start)throws Exception{
        Native950BossSeamAcceptance.Client c=new Native950BossSeamAcceptance.Client(world,name,index,new int[]{index+91,37,71,29},start,content,saves,banker);
        Native950BossAminishiAcceptance.prepare(c.player);Native950KingBlackDragonAcceptance.level(c.player,Skills.AGILITY,99);clients.add(c);ticks(2);return c;
    }
    private static void close(Native950BossSeamAcceptance.Client c){world.releaseForTest(c.session);c.released=true;c.channel.finishAndReleaseAll();clients.remove(c);}
    private static void reply(Native950BossSeamAcceptance.Client c,int option){Native950BossAminishiAcceptance.reply(c,3+5*option);ticks(1);}
    private static void wear(Player p,int slot,int id){p.getEquipment().getItems().set(slot,id<0?null:new Item(id));p.getAppearence().generateAppearenceData();}
    private static WorldObject object(int id,WorldTile at){WorldObject o=Native950BossSeamAcceptance.objectAt(id,at);check(o!=null,"Actual cache entrance "+id+" at "+at);return o;}
    private static void menu(Native950BossSeamAcceptance.Client c,WorldObject o,int clicked){c.object(o,3,clicked);ticks(15);check(c.player.getNative950Dialogues().isOpen(1188)&&Native950BossInstances.of(c.player)==null,"Encrypted private entrance waits for native choices");}
    private static Native950BossInstances.Session admitted(Native950BossSeamAcceptance.Client c,String key,int capacity,boolean hard,boolean practice){
        ticks(3);Native950BossInstances.Session s=Native950BossInstances.of(c.player);
        check(s!=null&&key.equals(s.key()),"Encrypted final choice creates "+key);
        check(s.settings().maxPlayers==capacity&&s.settings().hardMode==hard&&s.settings().practice==practice,"Requested capacity and mode survive instance validation");
        check(s.battle()!=null&&s.battle().roster().contains(c.player),"Actual scene spawn admits creator to battle roster");return s;
    }
    private static List<Integer> tasks(String key,boolean hard){List<Integer> out=new ArrayList<>();for(Native950AchievementBossSpeed.Rule r:Native950AchievementBossSpeed.RULES)if(r.boss.equals(key)&&r.hard==hard)out.add(r.task);return out;}
    private static void awards(Player p,List<Integer> ids,boolean expected){Native950Achievements.refresh(p);for(int id:ids)check(Native950Achievements.complete(p,id)==expected,"Speed achievement "+id+" completion="+expected);}
    private static WorldTile contact(NPC npc,Native950BossBattle b){int size=npc.getSize();if("kree-arra".equals(b.key().key)){WorldTile east=npc.transform(size,size/2,0);if(b.arena().contains(east)&&Native950BossAreas.floorFree(east,1))return east;}for(int x=-1;x<=size;x++)for(int y=-1;y<=size;y++){if(x>=0&&x<size&&y>=0&&y<size)continue;WorldTile t=npc.transform(x,y,0);if(b.arena().contains(t)&&Native950BossAreas.floorFree(t,1))return t;}throw new AssertionError("No boss contact tile");}
    private static void attack(Native950BossSeamAcceptance.Client c,NPC boss,Native950BossBattle b){
        for(NPC n:b.npcs()){Native950BossFight f=world.nativeCombat().fight(n);if(f!=null)f.setNextAttack(100000);}
        c.move(contact(boss,b));ticks(2);c.npc(boss,2);ticks(1);
        check(world.nativeCombat().engagedTarget(c.player)==boss,"Encrypted Attack reaches the actual private boss");world.nativeCombat().stop(c.player);
    }
    private static void damage(Native950BossSeamAcceptance.Client c,NPC boss,int style){for(int i=0;i<100&&!boss.isDead();i++)if(world.nativeCombat().abilityHit(c.player,boss,1000000,false,style==0?Hit.HitLook.MELEE_DAMAGE:Hit.HitLook.RANGE_DAMAGE,style)==0)break;}
    private static void gwdEquipment(Player p,Native950Gwd1Room r){
        if(r.faction==0){wear(p,Equipment.SLOT_WEAPON,-1);wear(p,Equipment.SLOT_SHIELD,-1);}
        if(r.faction==1){wear(p,Equipment.SLOT_HAT,9672);wear(p,Equipment.SLOT_CHEST,9674);wear(p,Equipment.SLOT_LEGS,9676);}
        if(r.faction==3)wear(p,Equipment.SLOT_WEAPON,849);
    }
    private static void joined(Native950BossSeamAcceptance.Client guest,WorldObject entrance,int clicked,String owner,Native950BossInstances.Session s,boolean expected){
        guest.object(entrance,4,clicked);ticks(15);check(guest.player.getInterfaceManager().getInterfaceParentId(1469)!=-1,"Encrypted Join opens the native name prompt");guest.text(owner);ticks(4);
        check((Native950BossInstances.of(guest.player)==s)==expected,"Encrypted Join respects selected capacity: admitted="+expected);
        if(expected){Native950BossInstances.leave(guest.player);ticks(2);}
    }
    private static void gwdCase(int faction,boolean hard,boolean group,boolean practice)throws Exception{
        Native950Gwd1Room r=Native950Gwd1Room.ALL[faction];String name="solg"+faction+(hard?"h":"n")+(group?"g":practice?"p":"s");
        Native950BossSeamAcceptance.Client c=login(name,1,r.lobby),guest=null;
        try{
            Native950BSysGwd1Dungeon.setCount(c.player,faction,120);gwdEquipment(c.player,r);WorldObject door=object(r.door,r.doorTile);menu(c,door,r.door);
            reply(c,(practice?3:1)+(hard?1:0));check(Native950BossInstances.of(c.player)==null,"Mode selection alone cannot create or charge the encounter");check(Native950BSysGwd1Dungeon.count(c.player,faction)==120,"No faction cost before size acceptance");reply(c,group?2:1);
            Native950BossInstances.Session s=admitted(c,r.key,group?200:1,hard,practice);check(Native950BSysGwd1Dungeon.count(c.player,faction)==80,"Accepted entry consumes exactly forty faction kills");
            Native950Gwd1Encounter.Family family=s.battle().state(Native950Gwd1Encounter.Family.class);NPC boss=family.npcs[0];check(boss.getId()==(hard?r.hard:r.id),"Requested normal/hard boss actor exists");
            awards(c.player,tasks(r.key,hard),false);attack(c,boss,s.battle());
            if(faction==0)for(int i=1;i<4;i++)damage(c,family.npcs[i],0);
            int before=hard?Native950BossKillCount.hardModeKills(c.player,r.key):Native950BossKillCount.kills(c.player,r.key);damage(c,boss,faction==0?0:1);
            if(faction==1&&hard){check(!boss.isDead()&&world.nativeCombat().fight(boss).invulnerable(),"Hard Zilyana first lethal preserves native transition");ticks(17);check(boss.getId()==17084&&!world.nativeCombat().fight(boss).invulnerable(),"Real world ticks begin hard Zilyana second phase");damage(c,boss,1);ticks(1);check(boss.getId()==17085&&!boss.isDead(),"Second lethal produces actual collapsed form");Native950AbilityBook.Ability ultimate=null;for(Native950AbilityBook.Ability a:Native950AbilityBook.all())if(a.kind==Native950AbilityBook.ULTIMATE&&!a.targetless){ultimate=a;break;}world.nativeCombat().abilityHit(c.player,boss,1000000,false,Hit.HitLook.RANGE_DAMAGE,1,ultimate);}
            check(boss.isDead(),"Actual registered damage completes "+r.key+" hard="+hard);ticks(2);check((hard?Native950BossKillCount.hardModeKills(c.player,r.key):Native950BossKillCount.kills(c.player,r.key))==before+(practice?0:1),"Real completed kill credits once, practice remains unrewarded");
            awards(c.player,tasks(r.key,hard),!group&&!practice);
            int easy=new int[]{1632,1678,3943,1662}[faction];check(Native950Achievements.complete(c.player,easy)==(!group&&!practice),"Equipment/no-push mechanic "+easy+" uses the same real solo route");
            if(faction==0)check(Native950Achievements.complete(c.player,3935)==(!group&&!practice),"Actually dead bodyguards unlock 3935 only in rewarded solo");
            int[] clean=faction==0?new int[]{3936,3937,3938}:faction==1?new int[]{3956}:faction==2?new int[]{3944}:new int[]{3950,3951};
            if(hard)for(int id:clean)check(Native950Achievements.complete(c.player,id)==(!group&&!practice),"Hard-mode clean mechanic "+id+" has correct route eligibility");
            if(!practice){guest=login(name+"b",2,r.lobby);Native950BSysGwd1Dungeon.setCount(guest.player,faction,80);joined(guest,door,r.door,name,s,group);check(Native950BSysGwd1Dungeon.count(guest.player,faction)==(group?40:80),"Rejected solo guest pays nothing; admitted group guest pays once");close(guest);guest=null;}
            byte[] journal=Native950FeatureState.stored(c.player).get(Native950AchievementEvents.TAG);ticks(2);check(Arrays.equals(journal,Native950FeatureState.stored(c.player).get(Native950AchievementEvents.TAG)),"Subsequent death ticks do not repeat achievement commits");
            c.healthy(name);Native950BossInstances.leave(c.player);ticks(2);close(c);c=login(name,1,r.lobby);awards(c.player,tasks(r.key,hard),!group&&!practice);
        }finally{if(guest!=null&&clients.contains(guest))close(guest);if(clients.contains(c))close(c);}
    }
    private static WorldTile sharedOutside(int which){return which==0?Native950BCorporealBeast.OUTSIDE:which==1?new WorldTile(3051,3520,0):new WorldTile(3446,9496,0);}
    private static WorldObject sharedDoor(int which){return which==0?object(38811,Native950BCorporealBeast.PASSAGE):which==1?object(77834,new WorldTile(3051,3521,0)):object(48803,new WorldTile(3445,9497,0));}
    private static String sharedKey(int which){return which==0?"corporeal-beast":which==1?"king-black-dragon":"kalphite-queen";}
    private static int clicked(int which){return which==0?38811:which==1?77834:23610;}
    private static void rope(Native950BossSeamAcceptance.Client c,WorldObject door){c.give(954,1);ticks(2);c.itemOnObject(954,door);ticks(4);check(Native950BossLairState.value(c.player,16281)==1&&c.amount(954)==0,"Encrypted Use rope installs and consumes the actual boss-room rope");}
    private static void sharedCase(int which,boolean group)throws Exception{
        String name="solb"+which+(group?"g":"s"),key=sharedKey(which);Native950BossSeamAcceptance.Client c=login(name,1,sharedOutside(which)),guest=null;
        try{
            WorldObject door=sharedDoor(which);if(which==2)rope(c,door);if(which==0)wear(c.player,Equipment.SLOT_WEAPON,11716);
            menu(c,door,clicked(which));reply(c,group?2:1);Native950BossInstances.Session s=admitted(c,key,group?200:1,false,false);
            NPC boss=null;for(NPC n:s.battle().npcs())if(n.getId()==(which==0?8133:which==1?50:1158))boss=n;check(boss!=null,"Actual private boss is populated");awards(c.player,tasks(key,false),false);attack(c,boss,s.battle());int before=Native950BossKillCount.kills(c.player,key);
            damage(c,boss,which==2?0:1);if(which==2){check(!boss.isDead()&&world.nativeCombat().fight(boss).untargetable(),"First Queen form does not fake a completed kill");awards(c.player,tasks(key,false),false);ticks(10);check(boss.getId()==1160&&!world.nativeCombat().fight(boss).untargetable(),"Actual Queen moult finishes before second-form combat");damage(c,boss,1);}
            check(boss.isDead()&&Native950BossKillCount.kills(c.player,key)==before+1,"Actual final combat death awards one kill for "+key);awards(c.player,tasks(key,false),!group);ticks(2);check(Native950BossKillCount.kills(c.player,key)==before+1,"Later ticks cannot duplicate completed kill");
            guest=login(name+"b",2,sharedOutside(which));if(which==2)rope(guest,door);joined(guest,door,clicked(which),name,s,group);close(guest);guest=null;
            c.healthy(name);Native950BossInstances.leave(c.player);ticks(2);close(c);c=login(name,1,sharedOutside(which));awards(c.player,tasks(key,false),!group);
        }finally{if(guest!=null&&clients.contains(guest))close(guest);if(clients.contains(c))close(c);}
    }
    private static void invalidMenus()throws Exception{
        Native950Gwd1Room r=Native950Gwd1Room.ALL[0];Native950BossSeamAcceptance.Client c=login("solinvalid",1,r.lobby);
        try{
            WorldObject door=object(r.door,r.doorTile);Native950BSysGwd1Dungeon.setCount(c.player,0,120);
            menu(c,door,r.door);reply(c,5);check(Native950BossInstances.of(c.player)==null,"Cancelled GWD mode creates no encounter");
            menu(c,door,r.door);reply(c,1);reply(c,3);check(Native950BossInstances.of(c.player)==null,"Cancelled GWD size creates no encounter");
            menu(c,door,r.door);reply(c,2);Native950BSysGwd1Dungeon.setCount(c.player,0,39);reply(c,1);check(Native950BossInstances.of(c.player)==null&&Native950BSysGwd1Dungeon.count(c.player,0)==39,"Final GWD choice rechecks faction requirement without spending");Native950BSysGwd1Dungeon.setCount(c.player,0,120);
            menu(c,door,r.door);reply(c,1);Native950KingBlackDragonAcceptance.level(c.player,Skills.STRENGTH,69);reply(c,1);check(Native950BossInstances.of(c.player)==null&&Native950BSysGwd1Dungeon.count(c.player,0)==120,"Final GWD choice rechecks skill requirement");Native950KingBlackDragonAcceptance.level(c.player,Skills.STRENGTH,99);
            menu(c,door,r.door);reply(c,1);ticks(201);reply(c,1);check(Native950BossInstances.of(c.player)==null,"Expired GWD size choice cannot create encounter");
            c.move(r.lobby);ticks(2);menu(c,door,r.door);reply(c,1);c.move(new WorldTile(3219,3257,0));ticks(2);reply(c,1);check(Native950BossInstances.of(c.player)==null,"Moved-away GWD size choice cannot teleport back into boss room");
            for(int which=0;which<3;which++){
                c.move(sharedOutside(which));ticks(2);door=sharedDoor(which);if(which==2)rope(c,door);
                menu(c,door,clicked(which));reply(c,3);check(Native950BossInstances.of(c.player)==null,"Cancelled shared size selection "+sharedKey(which));
                menu(c,door,clicked(which));ticks(201);reply(c,1);check(Native950BossInstances.of(c.player)==null,"Expired shared size selection "+sharedKey(which));
                c.move(sharedOutside(which));ticks(2);menu(c,door,clicked(which));c.move(new WorldTile(3219,3257,0));ticks(2);reply(c,1);check(Native950BossInstances.of(c.player)==null,"Moved-away shared size selection "+sharedKey(which));
            }
            c.move(sharedOutside(1));ticks(2);door=sharedDoor(1);menu(c,door,clicked(1));c.player.setTeleBlockDelay(Utils.currentTimeMillis()+60000);reply(c,1);check(Native950BossInstances.of(c.player)==null&&c.said("teleport blocked"),"KBD rechecks a newly applied teleport block at final choice");c.player.setTeleBlockDelay(0);
            c.move(sharedOutside(2));ticks(2);door=sharedDoor(2);menu(c,door,clicked(2));Native950BossLairState.set(c.player,16281,0);reply(c,1);check(Native950BossInstances.of(c.player)==null,"KQ rechecks current rope ownership before delayed admission");
            awards(c.player,tasks("general-graardor",false),false);awards(c.player,tasks("king-black-dragon",false),false);c.healthy("invalid menus");
        }finally{close(c);}
    }
    private static void wildExit(Native950BossSeamAcceptance.Client c,Native950BossInstances.Session s){
        WorldTile arrival=s==null?Native950BKingBlackDragon.ARRIVAL:s.instance().tileOf(Native950BKingBlackDragon.ARRIVAL),exitTile=s==null?Native950BKingBlackDragon.EXIT:s.instance().tileOf(Native950BKingBlackDragon.EXIT);
        c.move(arrival);ticks(2);WorldObject exit=object(1817,exitTile);c.object(exit,1,1817);ticks(4);
        check(c.player.matches(Native950KingBlackDragon.LAVA_MAZE_RETURN)&&Native950BossInstances.of(c.player)==null,"Actual KBD exit retains Wilderness return route");
        check(!Boolean.TRUE.equals(c.player.getTemporaryAttributtes().get(Native950KingBlackDragon.BONUS_KEY)),"Leaving clears Wilderness bonus");
    }
    private static void wildernessRoute()throws Exception{
        Native950BossSeamAcceptance.Client c=login("solwild",1,Native950KingBlackDragon.BOULDER_CORRIDOR);
        try{
            WorldObject door=object(1816,new WorldTile(3069,10249,0)),boulder=object(101305,new WorldTile(3069,10251,0));
            check(door.getType()==10&&door.getRotation()==1&&door.getDefinitions().getSizeX()==2&&door.getDefinitions().getSizeY()==1,"Pinned1816 visual rectangle is rotated2x1 over the safe square");
            check(Native950BossAreas.floorFree(Native950KingBlackDragon.LAVA_MAZE_RETURN,1)&&!Native950BossAreas.floorFree(new WorldTile(3068,10250,0),1)&&!Native950BossAreas.floorFree(new WorldTile(3070,10250,0),1),"Cache collision has exactly the documented narrow safe contact tile");
            c.object(door,3,1816);ticks(15);check(!c.player.getNative950Dialogues().isOpen(1188)&&Native950BossInstances.of(c.player)==null&&c.player.matches(Native950KingBlackDragon.BOULDER_CORRIDOR),"Pinned approach cannot walk through the boulder from its wrong side");
            c.object(boulder,1,101305);ticks(5);check(c.player.matches(Native950KingBlackDragon.LAVA_MAZE_RETURN),"Encrypted boulder crossing reaches the real one-tile safe area");
            c.player.setTeleBlockDelay(Utils.currentTimeMillis()+60000);c.object(door,2,1816);ticks(5);check(c.player.matches(Native950KingBlackDragon.LAVA_MAZE_RETURN)&&c.said("teleport blocked"),"Public Wilderness entry preserves teleport-block gate");c.player.setTeleBlockDelay(0);
            for(int option:new int[]{1,2}){c.object(door,option,1816);ticks(5);check(c.player.matches(Native950BKingBlackDragon.ARRIVAL)&&Native950BossInstances.of(c.player)==null&&Boolean.TRUE.equals(c.player.getTemporaryAttributtes().get(Native950KingBlackDragon.BONUS_KEY)),"Actual Wilderness public option"+option+" enters with damage bonus");wildExit(c,null);}
            menu(c,door,1816);c.player.setTeleBlockDelay(Utils.currentTimeMillis()+60000);reply(c,1);check(Native950BossInstances.of(c.player)==null&&c.player.matches(Native950KingBlackDragon.LAVA_MAZE_RETURN),"Private Wilderness final choice rechecks late teleport block");c.player.setTeleBlockDelay(0);
            menu(c,door,1816);c.object(boulder,1,101305);ticks(5);reply(c,1);check(Native950BossInstances.of(c.player)==null&&c.player.matches(Native950KingBlackDragon.BOULDER_CORRIDOR),"Leaving the pinned approach tile cancels delayed private entry across the boulder");c.object(boulder,1,101305);ticks(5);
            menu(c,door,1816);ticks(10);reply(c,1);Native950BossInstances.Session s=admitted(c,"king-black-dragon",1,false,false);check(Boolean.TRUE.equals(c.player.getTemporaryAttributtes().get(Native950KingBlackDragon.BONUS_KEY)),"Delayed solo entry retains actual Wilderness KBD damage bonus");wildExit(c,s);
            c.object(door,5,1816);ticks(5);check(Native950BossInstances.of(c.player)==s&&Boolean.TRUE.equals(c.player.getTemporaryAttributtes().get(Native950KingBlackDragon.BONUS_KEY)),"Encrypted Wilderness Rejoin preserves original live scene and route bonus");wildExit(c,s);
            Native950BossModule module=Native950BossRegistry.module("king-black-dragon");check(module.approach(c.player,new WorldObject(1816,10,1,3068,10249,0),3)==null&&module.approach(c.player,door,6)==null,"Pinned approach does not claim other placements or Examine");
            c.object(boulder,1,101305);ticks(5);check(c.player.matches(Native950KingBlackDragon.BOULDER_CORRIDOR),"Encrypted boulder exit still returns to corridor");c.healthy("Wilderness KBD routes");
        }finally{close(c);}
    }
    private static void run(Path root,boolean routeOnly)throws Exception{
        Files.createDirectories(root);saves=new Native950SaveStore(Files.createTempDirectory(root,"test-save-"));content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());banker=NPC.createNative950Diagnostic(394,new WorldTile(3217,3257,0));world.addAuthoredNpc(banker,null,0);
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.1));world.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);
        Native950BossSeamAcceptance.Client anchor=login("solanchor",3,new WorldTile(3219,3257,0));
        try{if(routeOnly){wildernessRoute();return;}invalidMenus();for(int faction=0;faction<4;faction++){gwdCase(faction,false,false,false);gwdCase(faction,true,false,false);gwdCase(faction,false,true,false);gwdCase(faction,true,false,true);}for(int which=0;which<3;which++){sharedCase(which,false);sharedCase(which,true);}wildernessRoute();check(Native950BossHooks.failures().isEmpty(),"Native callback failure ledger remains empty: "+Native950BossHooks.failures());}finally{close(anchor);}
    }
    public static void main(String[] args){try{
        System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();world=Native950World.getInstance();world.manualTicksForTest(true);world.execute(()->{run(Paths.get(args[1]),args.length>2&&"wilderness".equals(args[2]));return null;}).get(900,TimeUnit.SECONDS);
        System.out.println("PASS Native950AchievementSoloEntryAcceptance: "+checks+" checks");System.exit(0);
    }catch(Throwable t){System.out.println("FAIL after "+checks);t.printStackTrace();System.exit(1);}}
}
