package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import com.rs.game.route.strategy.EntityStrategy;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.*;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Actual950 scene, encrypted dummy/gate/Kamfreena/item-on-NPC/loot routes and real combat guard. */
public final class Native950WarriorsGuildAcceptance {
 public static void main(String[]a)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(a[0]));com.rs.utils.DataPaths.install(Paths.get("data"));
  com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
  Native950World.getInstance().execute(()->{check();return null;}).get(120,TimeUnit.SECONDS);
  System.out.println("PASS:36 cache pins;8 actual dummy anchors and paired stab popup;5-point/15-base-XP delayed award, wrong weapon/stale/movement/cap refusal; durable five-count state; native guild and both enclosure doors; base levels/200-entry/20-per-minute/one-minute grace/logout/death ownership; Kamfreena manual lower and bank exclusion; fixed visit targets across bronze-through-dragon; exact1/50 roll; real owned floor loot and encrypted pickup; melee-only central damage guard; six modern Cyclops profiles and idempotent actual-map population.");
  System.out.println("LIMIT: Attack-point dummy activity and its single payment mode; no other four activities, all-point bonuses, Cyclossus, curses restriction or retail points overlay. Visibility cadence is the local14-tick/10-tick window. RNG branches are injected in the drop acceptance; no live-client visual test.");
 }
 static void check()throws Exception{
  Native950WarriorsGuild.verifyCacheBindings();boolean rejected=false;try{Native950WarriorsGuild.encode(new int[]{0,0,65536,0,0});}catch(IllegalArgumentException yes){rejected=true;}require(rejected&&Native950WarriorsGuild.decode(new byte[]{1})==null,"Bad saved points accepted");
  try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   WorldTile centre=new WorldTile(2857,3546,0);World.getRegion(centre.getRegionId(),true);
   require(Native950WarriorsGuild.populateRegion(centre.getRegionId())==8&&Native950WarriorsGuild.populateRegion(centre.getRegionId())==0,"Guild population missing or duplicated");
   List<NPC> spawned=new ArrayList<>();for(NPC n:World.getNPCs())if(n!=null&&Native950WarriorsGuild.guild(n))spawned.add(n);
   Native950NpcView view=new Native950NpcView(null,null);java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("npcView");field.setAccessible(true);field.set(f.input,view);
   Native950GroundItemsView ground=new Native950GroundItemsView(Thread.currentThread(),p->f.channel.write(p));f.input.attachGroundItems(ground);
   try{
    f.level(Skills.ATTACK,65);f.level(Skills.STRENGTH,65);dummies(f);checkpoint(f);
    WorldObject entrance=object(15653,2877,3542,0,0),south=object(66601,2846,3535,2,0),north=object(66599,2846,3536,2,0);
    f.level(Skills.ATTACK,64);f.level(Skills.STRENGTH,65);f.player.getSkills().setLevelWithoutRefresh(Skills.ATTACK,99);
    locate(f,2878,3542,0);f.object(entrance,1);f.run(5);require(f.player.getX()>=2877,"Boosted base levels bypassed guild entry");
    f.level(Skills.ATTACK,99);f.level(Skills.STRENGTH,1);f.object(entrance,1);f.run(5);require(f.player.getX()==2876,"A base99 skill did not allow guild entry");
    f.player.unlock();f.object(entrance,1);f.run(5);require(f.player.getX()==2878,"Guild exit failed");f.level(Skills.STRENGTH,99);
    put(f,199);locate(f,2845,3535,2);f.object(south,1);f.run(5);require(!Native950WarriorsGuild.inEnclosure(f.player)&&Native950WarriorsGuild.attackPoints(f.player)==199,"Under200 entry spent points or entered");
    put(f,200);locate(f,2845,3535,2);f.player.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean processObjectClick1(WorldObject o){f.player.lock();return true;}});
    f.object(south,1);f.run(4);require(!Native950WarriorsGuild.inEnclosure(f.player)&&Native950WarriorsGuild.attackPoints(f.player)==200,"Controller's post-click lock spent entry points");f.player.getControlerManager().forceStop();f.player.unlock();
    enter(f,south);require(Native950WarriorsGuild.attackPoints(f.player)==180,"Entry did not charge exactly20");
    for(int i=0;i<99;i++)Native950WarriorsGuild.tick(f.player);require(Native950WarriorsGuild.attackPoints(f.player)==180,"Minute charged early");Native950WarriorsGuild.tick(f.player);require(Native950WarriorsGuild.attackPoints(f.player)==160,"Minute did not charge20");
    put(f,0);Native950WarriorsGuild.visit(f.player).remaining=1;Native950WarriorsGuild.tick(f.player);require(Native950WarriorsGuild.visit(f.player).exhausted,"No published warning grace");
    for(int i=0;i<99;i++)Native950WarriorsGuild.tick(f.player);require(f.player.getNextWorldTile()==null,"Grace ejected early");Native950WarriorsGuild.tick(f.player);f.run(3);require(!Native950WarriorsGuild.inEnclosure(f.player),"Expired visit retained room access");
    NPC kam=spawned.stream().filter(n->n.getId()==4289).findFirst().get(),cyclops=spawned.stream().filter(n->n.getId()==4291).findFirst().get();
    approachNpc(f,kam);publish(f,view);npc(f,kam,1);f.run(3);require(f.player.getDialogueManager().getDialogue() instanceof Native950WarriorsGuild.Guide,"Encrypted Kamfreena talk failed");f.response(1188,8);f.response(1188,23);
    f.clear();f.player.getEquipment().getItems().set(5,new Item(20072,1));f.give(8844,1);approachNpc(f,kam);publish(f,view);use(f,kam,f.slot(8844),8844);f.run(2);
    put(f,500);enter(f,north);require(Native950WarriorsGuild.visit(f.player).target==8845,"Manual bronze did not override worn dragon");
    f.give(8846,1);require(Native950WarriorsGuild.roll(cyclops,f.player,bound->{require(bound==50,"Wrong defender roll denominator");return 0;}).getId()==8845,"Mid-visit pickup changed target tier");
    f.player.getInventory().items.set(f.slot(8844),null);require(Native950WarriorsGuild.roll(cyclops,f.player,b->0)==null,"Missing shown defender retained progression");
    leave(f,north);require(!Native950WarriorsGuild.inEnclosure(f.player),"Northern enclosure leaf failed to exit");
    f.clear();f.player.getEquipment().getItems().set(5,null);f.player.getBank().addItem(new Item(20072,1),true);put(f,200);enter(f,south);require(Native950WarriorsGuild.visit(f.player).target==8844,"Banked defender advanced tier");leave(f,south);
    // Every actual defender tier can be earned. Force each discrete RNG branch while preserving the real floor-item path.
    f.clear();for(int tier=0;tier<Native950Defenders.CHAIN.length;tier++){
     if(tier>0)require(f.amount(Native950Defenders.CHAIN[tier-1])==1,"Previous earned defender missing");put(f,500);enter(f,(tier&1)==0?south:north);
     require(Native950WarriorsGuild.visit(f.player).target==Native950Defenders.CHAIN[tier],"Wrong target at tier"+tier);
     int successes=0;for(int sample=0;sample<50;sample++){final int roll=sample;Item got=Native950WarriorsGuild.roll(cyclops,f.player,b->{require(b==50,"Wrong chance bound");return roll;});if(got!=null){successes++;require(got.getId()==Native950Defenders.CHAIN[tier],"Wrong metal roll");}}
     require(successes==1,"Chance is not exactly1/50");cyclops.setHitpoints(0);FloorItem dropped=Native950WarriorsGuild.onDeath(f.player,cyclops,b->0);
     require(dropped!=null&&dropped.isNative950()&&dropped.isInvisible()&&!dropped.isPublicTransferAllowed()&&f.player.getUsername().equals(dropped.getOwner()),"Defender did not use owned nontransferable floor loot");
     require(Native950WarriorsGuild.onDeath(f.player,cyclops,b->0)==null,"Death paid two defenders");
     locate(f,dropped.getTile().getX(),dropped.getTile().getY(),2);ground.refresh(f.player);f.drain();take(f,dropped);f.run(3);require(f.amount(Native950Defenders.CHAIN[tier])==1,"Encrypted defender pickup failed at tier"+tier);
     cyclops.setHitpoints(410);Native950WarriorsGuild.worldTick();leave(f,(tier&1)==0?south:north);
    }
    put(f,200);enter(f,south);require(Native950WarriorsGuild.visit(f.player).target==20072,"Dragon holder could not repeat dragon");
    NPC foreign=NPC.createNative950Diagnostic(4291,new WorldTile(2792,3488,2));World.addNative950Npc(foreign);try{require(!Native950WarriorsGuild.isCyclops(foreign)&&Native950WarriorsGuild.roll(foreign,f.player,b->0)==null,"Legacy foreign Cyclops paid a defender");}finally{World.removeNative950Npc(foreign);}
    combat(f,cyclops,view);
    Native950WarriorsGuild.onLogout(f.player);require(!Native950WarriorsGuild.inEnclosure(f.player)&&Native950WarriorsGuild.visit(f.player)==null,"Logout checkpoint retained room admission");
    locate(f,2848,3535,2);Native950WarriorsGuild.tick(f.player);f.run(2);require(!Native950WarriorsGuild.inEnclosure(f.player),"Restored room tile without Visit retained admission");
    locate(f,2848,3535,2);f.player.setHitpoints(0);WorldTile deathTarget=new WorldTile(3212,3215,0);f.player.setNextWorldTile(deathTarget);Native950WarriorsGuild.tick(f.player);Native950WarriorsGuild.onLogout(f.player);require(f.player.getNextWorldTile()==deathTarget,"Guild replaced death recovery destination");f.player.setNextWorldTile(null);f.player.setHitpoints(100);
   }finally{Native950WarriorsGuild.lowerAll();view.close();for(NPC n:spawned){Native950World.getInstance().removeAuthoredNpc(n);if(!n.hasFinished())World.removeNative950Npc(n);}}
  }
 }
 static void dummies(Native950ProductionUiAcceptance.Fixture f){
  Native950WarriorsGuild.lowerAll();Native950WarriorsGuild.worldTick();int visible=0;int[][] anchors={{2860,3549},{2860,3547},{2859,3545},{2857,3545},{2855,3546},{2855,3548},{2856,3550},{2858,3550}};
  for(int[] a:anchors){int id=World.getObjectWithSlot(new WorldTile(a[0],a[1],0),2).getId();if(id>=15624&&id<=15630)visible++;}require(visible>=1&&visible<=2,"World tick failed to raise a bounded dummy group");
  for(int t=0;t<10;t++)Native950WarriorsGuild.worldTick();for(int[] a:anchors){int id=World.getObjectWithSlot(new WorldTile(a[0],a[1],0),2).getId();require(id>=15631&&id<=15637,"Expired dummy was not restored");}
  Native950WarriorsGuild.lowerAll();Native950WarriorsGuild.raise(2);WorldObject crush=object(15628,2859,3545,0,2);approach(f,crush);
  f.player.getEquipment().getItems().set(3,new Item(1277,1));double xp=f.xp(Skills.ATTACK);f.object(crush,1);f.run(4);require(Native950WarriorsGuild.attackPoints(f.player)==0&&f.xp(Skills.ATTACK)==xp,"Wrong attack style earned points");
  f.player.getEquipment().getItems().set(3,null);f.object(crush,1);f.run(4);require(Native950WarriorsGuild.attackPoints(f.player)==5&&f.xp(Skills.ATTACK)>xp&&World.getObjectWithSlot(crush,2).getId()==15635,"Correct crush hit failed or original hole not restored");
  f.object(crush,1);f.run(3);require(Native950WarriorsGuild.attackPoints(f.player)==5,"Stale dummy duplicated award");
  Native950WarriorsGuild.raise(1);require(object(15627,2860,3547,0,2)!=null&&object(15627,2855,3548,0,2)!=null,"Paired stab dummy missing");Native950WarriorsGuild.lowerAll();
  Native950WarriorsGuild.raise(2);crush=object(15628,2859,3545,0,2);approach(f,crush);f.object(crush,1);f.run(1);f.player.getEquipment().getItems().set(3,new Item(1277,1));f.run(3);require(Native950WarriorsGuild.attackPoints(f.player)==5,"Delayed weapon switch paid wrong style");
  Native950WarriorsGuild.lowerAll();Native950WarriorsGuild.raise(2);crush=object(15628,2859,3545,0,2);approach(f,crush);f.player.getEquipment().getItems().set(3,null);f.object(crush,1);f.run(1);f.input.walking();f.run(3);require(Native950WarriorsGuild.attackPoints(f.player)==5,"Walking failed to cancel delayed dummy reward");
  Native950WarriorsGuild.lowerAll();Native950WarriorsGuild.raise(2);crush=object(15628,2859,3545,0,2);approach(f,crush);put(f,65533);f.object(crush,1);f.run(4);require(Native950WarriorsGuild.attackPoints(f.player)==65533,"Point cap overflowed");Native950WarriorsGuild.lowerAll();put(f,0);
 }
 static void checkpoint(Native950ProductionUiAcceptance.Fixture f)throws Exception{int[] values={1,2,200,4,65535};Native950FeatureState.put(f.player,7,Native950WarriorsGuild.encode(values));ByteArrayOutputStream b=new ByteArrayOutputStream();Native950FeatureState.capture(f.player).encode(new DataOutputStream(b));Native950FeatureState.put(f.player,7,null);Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(b.toByteArray()))).restore(f.player);require(Arrays.equals(values,Native950WarriorsGuild.points(f.player)),"Points checkpoint lost a category");}
 static void combat(Native950ProductionUiAcceptance.Fixture f,NPC n,Native950NpcView view)throws Exception{
  for(int id:new int[]{4291,4292,6078,6079,6080,6081}){Native950NpcCombatProfile p=Native950NpcCombatCatalog.fromRunningCache(id);boolean female=id==4292||id==6079||id==6081;require(p!=null&&p.hp==(female?490:410)&&p.attackLevel==(female?49:41)&&p.defenceLevel==p.attackLevel&&p.maxHit==(female?25:21)&&!p.aggressive&&p.deathAnim==30271,"Stale guild combat stats"+id);}
  Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return max;}});combat.attach(f.player);combat.register(n,n.getNative950CombatProfile());
  try{approachNpc(f,n);publish(f,view);f.player.getEquipment().getItems().set(3,new Item(841,1));npc(f,n,2);f.run(1);require(combat.engagedTarget(f.player)==null,"Encrypted ranged attack entered guild fight");
   f.player.getEquipment().getItems().set(3,new Item(1277,1));publish(f,view);npc(f,n,2);f.run(1);require(combat.engagedTarget(f.player)==n,"Encrypted melee attack did not engage guild Cyclops");
   java.lang.reflect.Method damage=Native950MeleeCombat.class.getDeclaredMethod("damage",Entity.class,Entity.class,int.class,Hit.HitLook.class);damage.setAccessible(true);int hp=n.getHitpoints();
   for(Hit.HitLook look:new Hit.HitLook[]{Hit.HitLook.RANGE_DAMAGE,Hit.HitLook.MAGIC_DAMAGE}){require((Integer)damage.invoke(combat,f.player,n,10,look)==0&&n.getHitpoints()==hp,"Central damage bypassed guild style immunity");}
   require((Integer)damage.invoke(combat,f.player,n,10,Hit.HitLook.MELEE_DAMAGE)==10&&n.getHitpoints()==hp-10,"Paid melee damage was rejected");
  }finally{combat.detach(f.player);}
 }
 static void put(Native950ProductionUiAcceptance.Fixture f,int points){Native950FeatureState.put(f.player,7,Native950WarriorsGuild.encode(new int[]{0,0,points,0,0}));}
 static WorldObject object(int id,int x,int y,int plane,int slot){WorldTile tile=new WorldTile(x,y,plane);World.getRegion(tile.getRegionId(),true);WorldObject o=World.getObjectWithSlot(tile,slot);require(o!=null&&o.getId()==id,"Missing actual-map object"+id+" at "+x+","+y);return o;}
 static void locate(Native950ProductionUiAcceptance.Fixture f,int x,int y,int plane){f.input.walking();f.player.resetWalkSteps();f.player.unlock();f.player.setNextWorldTile(null);f.player.setLocation(new WorldTile(x,y,plane));World.updateEntityRegion(f.player);f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();f.player.resetMasks();f.run(3);}
 static void approach(Native950ProductionUiAcceptance.Fixture f,WorldObject o){for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++){int x=o.getX()+dx,y=o.getY()+dy;if(!World.isFloorFree(o.getPlane(),x,y,1))continue;locate(f,x,y,o.getPlane());if(Native950Mining.inReach(f.player,o))return;}throw new IllegalStateException("No actual object approach");}
 static void approachNpc(Native950ProductionUiAcceptance.Fixture f,NPC n){for(int dx=-1;dx<=n.getSize();dx++)for(int dy=-1;dy<=n.getSize();dy++){int x=n.getX()+dx,y=n.getY()+dy;if(!World.isFloorFree(n.getPlane(),x,y,1))continue;locate(f,x,y,n.getPlane());if(RouteFinder.findRoute(0,x,y,n.getPlane(),1,new EntityStrategy(n),false)==0&&!RouteFinder.lastIsAlternative())return;}throw new IllegalStateException("No actual NPC approach");}
 static void enter(Native950ProductionUiAcceptance.Fixture f,WorldObject gate){locate(f,2845,gate.getY(),2);f.object(gate,1);f.run(6);require(Native950WarriorsGuild.inEnclosure(f.player)&&Native950WarriorsGuild.visit(f.player)!=null,"Encrypted room entry failed for"+gate.getId());}
 static void leave(Native950ProductionUiAcceptance.Fixture f,WorldObject gate){locate(f,2847,gate.getY(),2);f.object(gate,1);f.run(6);require(!Native950WarriorsGuild.inEnclosure(f.player),"Encrypted room exit failed for"+gate.getId());}
 static void publish(Native950ProductionUiAcceptance.Fixture f,Native950NpcView view){view.synchronize(f.player,f.channel,15,true);f.drain();}
 static void npc(Native950ProductionUiAcceptance.Fixture f,NPC n,int option){ByteBuf b=Unpooled.buffer(4);b.writeByte(((option==1?60:92)+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(n.getIndex()>>>8);b.writeByte(n.getIndex()+128);f.send(b);}
 static void use(Native950ProductionUiAcceptance.Fixture f,NPC n,int slot,int id){ByteBuf b=Unpooled.buffer(13);b.writeByte((19+f.clientCipher.getAsInt())&255);b.writeShort(n.getIndex());b.writeMediumLE(id);b.writeByte(0);b.writeShortLE(slot);b.writeInt((1473<<16)|5);f.send(b);}
 static void take(Native950ProductionUiAcceptance.Fixture f,FloorItem floor){ByteBuf b=Unpooled.buffer(9);b.writeByte((22+f.clientCipher.getAsInt())&255);b.writeByte(128);b.writeShort(floor.getTile().getX());b.writeShort(floor.getTile().getY());b.writeMedium(floor.getId());f.send(b);}
 static void require(boolean b,String message){if(!b)throw new IllegalStateException(message);}
}