package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.actions.Action;
import com.rs.game.player.actions.divination.DivinationConvert;
import com.rs.game.player.actions.divination.DivinationConvert.ConvertMode;
import com.rs.game.player.actions.divination.MemoryInfo;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

public final class Native950DivinationCacheBoostAcceptance {
 static int checks,inputs;static long now=1800000000000L;static WorldObject rift;
 static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 static boolean eq(double a,double b){return Math.abs(a-b)<.005;}
 static void reset(Native950QuestTestFixture f){
  f.player.getControlerManager().removeControlerWithoutCheck();f.input.walking();f.player.getActionManager().forceStop();f.player.getDialogueManager().finishDialogue();f.player.unlock();
  f.clearInventory();for(int i=0;i<f.player.getEquipment().getItems().getItems().length;i++)f.player.getEquipment().getItems().set(i,null);
  f.player.getBank().bankTabs=new Item[][]{new Item[0]};Native950FeatureState.put(f.player,90,null);Native950FeatureState.put(f.player,156,null);
  Native950ArchaeologyState.storeRelics(f.player,new Native950ArchaeologyState.Relics());Native950Divination.restoreBoons(f.player,new boolean[13]);
  Native950DivinationMemorial.random=()->1;Native950DivinationCacheBoost.rolls=()->0;f.level(Skills.DIVINATION,99);f.approach(rift);f.run(2);
 }
 static void boost(Native950QuestTestFixture f){Native950Dnd.put(f.player,"gc.boost",now+300000);}
 static void porter(Native950QuestTestFixture f,boolean backpack,int n){if(backpack)f.give(29276,1);else f.player.getEquipment().getItems().set(Equipment.SLOT_POCKET,new Item(29276));Native950DivinationPorter.save(f.player,0,n);}
 static int bank(Native950QuestTestFixture f,int id){Item i=f.player.getBank().getItem(id);return i==null?0:i.getAmount();}
 static final class Hold extends Action {public boolean start(Player p){return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 100;}public void stop(Player p){}}
 public static void main(String[] a)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));
  Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
  System.out.println("PASS earned Cache boost: "+checks+" checks / "+inputs+" encrypted inputs; real-time native timer, ten-percent rolls, all conversion modes and guarded porter paths.");System.exit(0);
 }
 static void run()throws Exception{
  Native950Dnd.clock=()->now;Native950Divination.Colony c=Native950Divination.colony("flickering");rift=c.rift();World.getRegion(rift.getRegionId(),true);World.spawnObject(rift);
  Native950QuestTestFixture f=new Native950QuestTestFixture("cachebenefit",c.standing());try{
   reset(f);for(int points:new int[]{0,1,20,99,100}){Native950Dnd.put(f.player,"gc.boost",0);Native950DndGuthixianCache gc=new Native950DndGuthixianCache();gc.random=Native950BossRandom.scripted(.99);gc.reward(f.player,points);check(Native950DivinationCacheBoost.expiry(f.player)==(points==0?0:now+points*3000),"Earned reward duration "+points);}
   reset(f);boost(f);int saves=0;for(int roll=0;roll<100;roll++){final int n=roll;Native950DivinationCacheBoost.rolls=()->n;Native950DivinationCacheBoost.Offer q=Native950DivinationCacheBoost.prepare(f.player,1,true);check(q.cost(1)==(roll<10?0:1),"Exact10/100 probability boundary "+roll);if(q.saved(1))saves++;}check(saves==10,"Ten eligible outcomes of one hundred");
   Native950DivinationCacheBoost.rolls=()->{throw new AssertionError("Preview must not roll");};check(Native950DivinationCacheBoost.prepare(f.player,3,false).cost(3)==3,"Preview is conservative and has no random effect");Native950DivinationCacheBoost.rolls=()->0;
   long deadline=Native950DivinationCacheBoost.expiry(f.player);Native950DivinationCacheBoost.Offer old=Native950DivinationCacheBoost.prepare(f.player,1,true);now=deadline;check(!old.current(f.player,1)&&!Native950DivinationCacheBoost.active(f.player),"Exact wall-clock expiry invalidates pending bonus");now-=300000;
   conversions(f);porters(f);spirits(f);
   reset(f);List<Native950Packets.Packet> ps=packets(f);Native950BuffBar.attach(f.player);Native950BuffBar.bootstrap(f.player);check(Native950BuffBar.mounted(f.player),"Native buff bar mounted");boost(f);ps.clear();Native950DivinationHall.tick(f.player);
   check(has(ps,Native950Packets.runClientScript(4252,29340,500))&&has(ps,Native950Packets.runClientScript(10624,29340,1)),"Verified native icon and five-minute timer");
   byte[] raw=Native950FeatureState.stored(f.player).get(90);now+=60000;inputs+=f.inputs;f=f.relog("cacheoffline");ps=packets(f);Native950BuffBar.attach(f.player);Native950BuffBar.bootstrap(f.player);Native950DivinationHall.tick(f.player);
   check(has(ps,Native950Packets.runClientScript(4252,29340,400))&&Arrays.equals(raw,Native950FeatureState.stored(f.player).get(90)),"Actual relog subtracts offline minute without rewriting saved deadline");
   ps.clear();now+=240000;Native950DivinationHall.tick(f.player);check(has(ps,Native950Packets.runClientScript(10624,29340,0))&&Native950BuffBar.shown(f.player,29340)<0,"Expiry removes native icon");
   Native950FeatureState.put(f.player,90,new byte[]{7,1,2,3});ps.clear();Native950DivinationHall.tick(f.player);check(!Native950DivinationCacheBoost.active(f.player)&&Arrays.equals(new byte[]{7,1,2,3},Native950FeatureState.stored(f.player).get(90)),"Unknown future state is preserved and grants no effect");
  }finally{inputs+=f.inputs;f.close();Native950Dnd.clock=System::currentTimeMillis;Native950DivinationCacheBoost.rolls=()->java.util.concurrent.ThreadLocalRandom.current().nextInt(100);Native950DivinationMemorial.random=Math::random;}
 }
 static void conversions(Native950QuestTestFixture f){
  MemoryInfo memory=MemoryInfo.FLICKERING;
  for(ConvertMode mode:ConvertMode.values())for(boolean proc:new boolean[]{false,true}){
   reset(f);boost(f);Native950DivinationCacheBoost.rolls=()->proc?9:10;f.give(memory.getMemoryId(),2);f.give(memory.getEnrichedMemoryId(),2);f.give(memory.getEnergyId(),30);
   Native950FeatureState.put(f.player,208,new byte[]{1,(byte)(mode==ConvertMode.CONVERT_TO_ENERGY?2:mode==ConvertMode.CONVERT_TO_MORE_XP?1:0)});double xp=f.xp(Skills.DIVINATION);
   f.objectClick(rift,1,rift.getId());for(int tick=0;tick<8&&f.amount(memory.getMemoryId())+f.amount(memory.getEnrichedMemoryId())==4;tick++)f.run(1);int remaining=f.amount(memory.getMemoryId())+f.amount(memory.getEnrichedMemoryId());
   check(remaining==(proc?0:3),"Actual rift "+mode+" proc="+proc+" remaining="+remaining);
   if(proc){double expected=2*DivinationConvert.ordinaryXp(memory,false,mode,mode==ConvertMode.CONVERT_TO_MORE_XP,false)+2*DivinationConvert.ordinaryXp(memory,true,mode,mode==ConvertMode.CONVERT_TO_MORE_XP,false);check(eq(f.xp(Skills.DIVINATION)-xp,expected),"Exact mixed-memory XP "+mode);check(Native950DndGuthixianCache.counter(f.player)==4,"All four converted memories count toward next Cache");if(mode==ConvertMode.CONVERT_TO_MORE_XP)check(f.amount(memory.getEnergyId())==0,"Enhanced proc still consumes thirty energy");else if(mode==ConvertMode.CONVERT_TO_XP)check(f.amount(memory.getEnergyId())==30,"Normal XP keeps energy");else check(f.amount(memory.getEnergyId())>30,"Energy mode delivers every converted memory");}
  }
  reset(f);boost(f);f.give(memory.getMemoryId(),2);f.give(memory.getEnrichedMemoryId(),2);f.give(memory.getEnergyId(),10);double xp=f.xp(Skills.DIVINATION);check(Native950Divination.startConvert(f.player,rift,ConvertMode.CONVERT_TO_MORE_XP),"Enhanced mixed fallback action starts");f.run(2);
  check(f.amount(memory.getEnergyId())==0&&f.amount(memory.getMemoryId())==0&&f.amount(memory.getEnrichedMemoryId())==0,"Insufficient enhanced energy retains normal-XP fallback for rest");check(eq(f.xp(Skills.DIVINATION)-xp,memory.getXp()*6.5),"One enriched paid, one enriched and two ordinary base XP");
  for(int scenario=0;scenario<8;scenario++){
   reset(f);boost(f);f.give(memory.getMemoryId(),2);final int test=scenario;Hold replacement=new Hold();
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(test==0)return false;if(test==1)player.getInventory().items.set(player.getInventory().items.lookupSlot(id),new Item(id));if(test==2)Native950Dnd.put(player,"gc.boost",0);if(test==3)player.getActionManager().setAction(replacement);if(test==4){World.removeObject(rift);World.spawnObject(new WorldObject(rift));}if(test==5)now+=300000;if(test==6)player.getSkills().setLevelWithoutRefresh(Skills.DIVINATION,70);if(test==7){boolean[] b=new boolean[13];b[memory.ordinal()]=true;Native950Divination.restoreBoons(player,b);}return true;}});
   xp=f.xp(Skills.DIVINATION);check(Native950Divination.startConvert(f.player,rift,ConvertMode.CONVERT_TO_XP),"Callback action starts "+test);f.run(2);check(f.amount(memory.getMemoryId())==2&&eq(f.xp(Skills.DIVINATION),xp),"Late callback refuses conversion without loss "+test);if(test==3)check(f.player.getActionManager().getAction()==replacement,"Replacement action retained");
   if(test==4){WorldObject current=World.getObjectWithType(rift,rift.getType());World.removeObject(current);World.spawnObject(rift);}if(test==5)now-=300000;
  }
 }
 static void porters(Native950QuestTestFixture f){
  for(boolean backpack:new boolean[]{false,true})for(int roll:new int[]{0,9,10,99}){
   reset(f);boost(f);porter(f,backpack,1);final int chance=roll;Native950DivinationCacheBoost.rolls=()->chance;f.player.getActionManager().setAction(new Hold());
   Item[] kept=Native950DivinationPorter.bank(f.player,new Item[]{new Item(1511)});check(kept.length==0&&bank(f,1511)==1,"Exactly one log banked, including zero charge cost");check(Native950DivinationPorter.charges(f.player)==(roll<10?1:0),"Exact porter probability and last charge "+roll);check((backpack?f.amount(29276)>0:f.player.getEquipment().getItem(Equipment.SLOT_POCKET)!=null)==(roll<10),"Sign expires only after actual debit");
  }
  reset(f);porter(f,false,1);f.player.getActionManager().setAction(new Hold());Native950DivinationCacheBoost.rolls=()->0;Item[] kept=Native950DivinationPorter.bank(f.player,new Item[]{new Item(1511)});check(kept.length==0&&Native950DivinationPorter.charges(f.player)==0,"No earned boost means ordinary cost");
  reset(f);boost(f);porter(f,false,1);f.player.getBank().addItem(new Item(1511,Integer.MAX_VALUE),false);f.player.getActionManager().setAction(new Hold());kept=Native950DivinationPorter.bank(f.player,new Item[]{new Item(1511)});check(kept.length==1&&bank(f,1511)==Integer.MAX_VALUE&&Native950DivinationPorter.charges(f.player)==1,"Overflow refuses porter delivery without free duplication or debit");
  reset(f);boost(f);f.give(1751,1);porter(f,false,1);check(Native950DivinationPorter.pickedUp(f.player,1751,1)==1&&f.amount(1751)==0&&bank(f,1751)==1&&Native950DivinationPorter.charges(f.player)==1,"Other-category pickup supports saved charge");
  for(int scenario=0;scenario<5;scenario++){reset(f);boost(f);f.give(1751,1);porter(f,false,1);final int test=scenario;Hold replacement=new Hold();f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(test==0)return false;if(test==1)player.getInventory().items.set(player.getInventory().items.lookupSlot(id),new Item(id));if(test==2)Native950Dnd.put(player,"gc.boost",0);if(test==3)player.getBank().bankTabs=new Item[][]{new Item[0]};if(test==4)player.getActionManager().setAction(replacement);return true;}});
   check(Native950DivinationPorter.pickedUp(f.player,1751,1)==0&&f.amount(1751)==1&&bank(f,1751)==0&&Native950DivinationPorter.charges(f.player)==1,"Pickup late callback retains source and charge "+test);if(test==4)check(f.player.getActionManager().getAction()==replacement,"Pickup preserves callback action");}
 }
 static void spirits(Native950QuestTestFixture f){
  for(boolean mining:new boolean[]{false,true})for(boolean backpack:new boolean[]{false,true}){
   reset(f);boost(f);int spirit=mining?44804:54916,id=mining?436:1521;f.give(spirit,2);porter(f,backpack,1);f.player.getActionManager().setAction(new Hold());
   if(mining){Native950MiningSpirits.Result r=Native950MiningSpirits.receive(f.player,id,spirit,1,0);check(r!=null&&r.total==2&&r.banked==2,"Mining spirit pair banked on one nominal charge");check(Native950MetalBank.balances(f.player).getOrDefault(id,0)>=2,"Mining porter retains metal-bank destination");}
   else check(Native950WoodcuttingSpirits.receive(f.player,id,1,null)==2&&bank(f,id)==2,"Wood spirit primary/extra bank together");
   check(f.amount(spirit)==1&&Native950DivinationPorter.charges(f.player)==1,"Spirit consumed while final porter charge saved");
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int output,int n){Native950Dnd.put(player,"gc.boost",0);return true;}});
   if(mining)check(Native950MiningSpirits.receive(f.player,id,spirit,1,0)==null,"Mining callback revokes pending free charge");else check(Native950WoodcuttingSpirits.receive(f.player,id,1,null)<0,"Wood callback revokes pending free charge");check(f.amount(spirit)==1&&Native950DivinationPorter.charges(f.player)==1,"Rejected callback conserves spirit and charge");
  }
 }
 static List<Native950Packets.Packet> packets(Native950QuestTestFixture f){List<Native950Packets.Packet> ps=new ArrayList<>();f.channel.pipeline().addLast("cache-buff",new ChannelOutboundHandlerAdapter(){public void write(ChannelHandlerContext c,Object o,ChannelPromise p)throws Exception{if(o instanceof Native950Packets.Packet)ps.add((Native950Packets.Packet)o);super.write(c,o,p);}});return ps;}
 static boolean has(List<Native950Packets.Packet> ps,Native950Packets.Packet e){for(Native950Packets.Packet p:ps)if(p.type()==e.type()&&Arrays.equals(p.payload(),e.payload()))return true;return false;}
}
