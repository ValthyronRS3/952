package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.*;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.utils.data.parsers.misc.ShopsDataParser;
import com.rs.utils.data.parsers.misc.pojos.ShopItem;
import io.netty.buffer.*;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Current-cache controls, real ISAAC inputs, authoritative inventory/ground transactions and saved preferences. */
public final class Native950DropSocialSettingsAcceptance {
 private static int checks,inputs;
 private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{ShopsDataParser.init();try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){run(f);}return null;}).get(300,TimeUnit.SECONDS);
  System.out.println("PASS Item Drops / Chat & Social: "+checks+" checks, "+inputs+" encrypted settings/dialogue inputs; actual custom/radius/single loot, clue choices, recipient aid, ownership, eating/drinking/decant containers, auto-urn, PIN gate, shop confirmation and persistence.");
 }
 private static void click(Native950ProductionThirdPassAcceptance.Fixture f,int face,int component,int slot){
  int h=face<<16|component;ByteBuf b=Unpooled.buffer(10);b.writeByte((18+f.clientCipher.getAsInt())&255);b.writeMedium(-1);b.writeByte(h>>>16);b.writeByte(h>>>24);b.writeByte(h);b.writeByte(h>>>8);b.writeShort(slot);f.send(b);inputs++;f.drain();
 }
 private static void select(Native950ProductionThirdPassAcceptance.Fixture f,int row,int value){
  ByteBuf b=Unpooled.buffer(12);b.writeByte((124+f.clientCipher.getAsInt())&255);b.writeByte(value>>>8);b.writeByte(value);b.writeByte(value>>>24);b.writeByte(value>>>16);b.writeShort(row);b.writeIntLE(365<<16|19);b.writeByte(127);
  // Native950Session owns component-value dispatch, above the fixture's Interactions-only adapter.
  f.channel.writeInbound(b);f.channel.runPendingTasks();check(f.transport.drainActions(action->f.player.getInterfaceManager().handleNative950SettingValue((com.rs.network.protocol.modern950.Native950ComponentValueActions.Selection)action))==1,"encrypted component selection delivered");inputs++;f.drain();
 }
 private static void set(Player p,int id,int value){check(Native950GameSettings.set(p,id,value),"setting accepted "+id+"="+value);}
 private static void run(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception{
  Player p=f.player;Native950Containers containers=Native950Skilling.containers(p);
  click(f,1477,9,-1);click(f,1477,715,3);
  check(Native950GameSettings.get(p,41545)==1&&Native950GameSettings.get(p,41546)==1,"migrated area-loot defaults");
  click(f,365,19,15104);check(Native950GameSettings.get(p,41545)==0,"encrypted multiple-loot checkbox");
  click(f,365,19,15105);check(Native950GameSettings.get(p,44944)==0,"disabled parent prevents single-loot edit");
  click(f,365,19,15104);click(f,365,19,15105);check(Native950GameSettings.get(p,44944)==1,"single-loot checkbox");
  select(f,15109,5);check(Native950GameSettings.get(p,41549)==5,"native monetary threshold selection is enum index");
  click(f,365,19,15616);check(!Native950DropSocialSettings.receivesClue(p,42006),"inverse easy clue preference blocks random sealed clue");
  check(Native950DropSocialSettings.receivesClue(p,42007)&&Native950DropSocialSettings.receivesClue(p,2677),"other tiers and existing open clue are unaffected");
  click(f,365,19,15616);check(Native950DropSocialSettings.receivesClue(p,42006),"clue preference re-enabled");
  select(f,14340,2);select(f,14339,0);check(Native950GameSettings.get(p,41707)==2&&Native950GameSettings.get(p,41706)==0,"Lunar and teleport permissions independent");
  EmbeddedChannel otherChannel=new EmbeddedChannel();Player other=Player.createNative950("aid-sender",new WorldTile(p),otherChannel);other.setActive(true);
  try{
   check(!Native950DropSocialSettings.accepts(p,other,41707)&&Native950DropSocialSettings.accepts(p,other,41706),"recipient mode governs incoming aid");
   set(p,41707,1);check(!Native950DropSocialSettings.accepts(p,other,41707),"nonfriend denied Friends and Clan");
   Native950FeatureState.put(other,15,new Native950SocialState(Collections.singletonList(p.getUsername()),Collections.emptyList(),0).encode());
   check(!Native950DropSocialSettings.accepts(p,other,41707),"sender friending recipient grants no permission");
   Native950FeatureState.put(p,15,new Native950SocialState(Collections.singletonList(other.getUsername()),Collections.emptyList(),0).encode());
   check(Native950DropSocialSettings.accepts(p,other,41707),"recipient friend accepted");
   Native950FeatureState.put(other,240,Native950GameSettings.raw(p));check(Native950GameSettings.get(other,41549)==5&&Native950GameSettings.get(other,41707)==1,"versioned preference block restored independently");
  }finally{otherChannel.finishAndReleaseAll();}
  check(!Native950GameSettings.set(p,41699,1)&&p.getVarsManager().getBitValue(26407)==0,"locked Christmas style cannot be selected or unlocked");
  p.getVarsManager().setVarBit(26407,1);set(p,41699,1);check(Native950GameSettings.get(p,41698)==1,"default beam selected before Turn Off");
  byte[] prior=Native950GameSettings.raw(p),corrupt={99,0,0};Native950FeatureState.put(p,240,corrupt);click(f,365,19,15378);
  check(Arrays.equals(Native950GameSettings.raw(p),corrupt)&&p.getVarsManager().getBitValue(38957)==1,"corrupt preference block prevents any partial beam-off mutation");
  Native950FeatureState.put(p,240,prior);click(f,365,19,15378);
  for(int style:new int[]{41698,41699,41700,41701,41702,41703,41704,6805,49585,19434,41547,52278,382,52564,52565})check(Native950GameSettings.get(p,style)==0,"Turn Off clears style "+style);
  check(p.getVarsManager().getBitValue(26407)==1,"Turn Off preserves cosmetic ownership");
  set(p,41545,0);check(Native950GameSettings.set(p,41547,0),"Frozen cosmetic not incorrectly child-gated by multiple loot");set(p,41545,1);
  p.closeInterfaces();f.drain();
  EmbeddedChannel ui=new EmbeddedChannel();Native950AreaLoot loot=new Native950AreaLoot(p,ui,containers);
  WorldTile at=new WorldTile(p);FloorItem bones=Native950AreaLootAcceptance.drop(p,526,1,at),runes=Native950AreaLootAcceptance.drop(p,554,30,at),coins=Native950AreaLootAcceptance.drop(p,995,100,at.transform(2,0,0));
  set(p,41554,1);check(loot.offer(bones),"loot window opens");
  loot.handle(Native950AreaLootAcceptance.click(1622,29,-1));check(f.amount(554)==30&&f.amount(526)==0&&f.amount(995)==0,"Loot custom takes only selected runes");
  check(Native950AreaLootAcceptance.stillThere(bones)&&Native950AreaLootAcceptance.stillThere(coins),"unselected loot preserved");
  set(p,41546,0);check(!loot.isOpen(),"radius change closes stale loot window");check(loot.offer(bones)&&loot.rows().size()==1,"area off lists clicked tile only; single enabled");
  loot.handle(Native950AreaLootAcceptance.click(1622,21,-1));check(f.amount(526)==1&&Native950AreaLootAcceptance.stillThere(coins),"area off cannot take remote coin pile");
  set(p,41546,1);set(p,41548,1);set(p,41549,1);check(!Native950DropSocialSettings.customLoot(p,coins),"below chosen monetary value excluded");
  set(p,41549,0);check(Native950DropSocialSettings.customLoot(p,coins),"zero monetary threshold includes coin pile");
  set(p,41555,1);
  check(Native950DropSocialSettings.customLoot(p,new FloorItem(new Item(536,1),at,p,false,true)),"prayer remains filter");
  for(int setting:new int[]{41560,41561,41562,41563,41564,41565,41566,41567,41568,39206})set(p,setting,1);
  check(Native950DropSocialSettings.discard(p,41563,229)&&!Native950DropSocialSettings.discard(p,41566,229),"vial and beer controls independent");
  Item[] outputs=Native950DropSocialSettings.productionOutputs(p,Skills.COOKING,new Item[]{new Item(1927,1)},new Item[]{new Item(1925,1),new Item(1891,1)});
  check(outputs.length==1&&outputs[0].getId()==1891,"only empty cooking byproduct destroyed");
  f.clear();f.give(2003,1);p.addFoodDelay(-com.rs.utils.Utils.currentTimeMillis());
  check(Native950Food.eat(p,containers,f.slot(2003),2003).accepted&&f.amount(2003)==0&&f.amount(1923)==0,"eating final stew destroys empty bowl");
  set(p,41562,0);f.clear();f.give(2003,1);p.addFoodDelay(-com.rs.utils.Utils.currentTimeMillis());
  check(Native950Food.eat(p,containers,f.slot(2003),2003).accepted&&f.amount(1923)==1,"bowl preference off preserves eating byproduct");
  f.clear();f.give(125,1);p.addPotDelay(-com.rs.utils.Utils.currentTimeMillis());
  check(Native950Potions.drink(p,containers,f.slot(125),125).accepted&&f.amount(125)==0&&f.amount(229)==0,"drinking final attack-potion dose destroys empty vial");
  set(p,41563,0);f.clear();f.give(125,1);p.addPotDelay(-com.rs.utils.Utils.currentTimeMillis());
  check(Native950Potions.drink(p,containers,f.slot(125),125).accepted&&f.amount(229)==1,"final-dose preference off preserves empty vial");
  f.clear();f.give(135,2);check(Native950HerbloreDoses.use(p,135,135).accepted&&f.amount(2432)==1&&f.amount(229)==0,"real potion decant destroys only emptied vial");
  set(p,41565,0);f.clear();f.give(135,2);check(Native950HerbloreDoses.use(p,135,135).accepted&&f.amount(229)==1,"decant setting off returns empty vial");
  f.clear();set(p,41748,1);f.give(20383,1);Item urn=p.getInventory().getItem(f.slot(20383));urn.setCharges(4374);double xp=f.xp(Skills.MINING);
  Native950Urns.fill(p,Skills.MINING,1,0.1);check(f.amount(20384)==0&&f.xp(Skills.MINING)>xp,"filled current urn automatically teleports and awards XP");
  set(p,41748,0);f.give(20383,1);p.getInventory().getItem(f.slot(20383)).setCharges(4374);Native950Urns.fill(p,Skills.MINING,1,0.1);check(f.amount(20384)==1,"auto-urn off preserves full urn");
  f.clear();set(p,41570,1);f.give(995,500001);Native950BankPin.State pin=Native950BankPin.state(p);pin.status=Native950BankPin.ACTIVE;pin.pin=1234;pin.derived=true;pin.unlocked=false;
  Native950InventoryDrop.Result drop=Native950InventoryDrop.drop(p,containers,f.slot(995),995);check(drop.moved==0&&f.amount(995)==500001&&p.getInterfaceManager().containsInterface(13),"high-value drop opens native PIN without consuming item");
  pin.unlocked=true;pin.unlockedAt=Native950BankPin.now();p.closeInterfaces();drop=Native950InventoryDrop.drop(p,containers,f.slot(995),995);check(drop.moved==500001,"entered session PIN allows retried drop");pin.status=Native950BankPin.NONE;
  shops(f);loot.close();ui.finishAndReleaseAll();
 }
 private static void shops(Native950ProductionThirdPassAcceptance.Fixture f){
  Player p=f.player;f.clear();f.give(995,1000000);set(p,41749,100000);set(p,41750,30000);
  check(ShopsDataParser.openShop(p,1),"open ordinary coin shop");ShopViewer shop=Native950ShopUi.viewing(p);int slot=0;
  shop.nativeSetStock(p,slot,new ShopItem(562,5000,Native950ShopPrices.buy(562),false));
  int q=2000;long cost=(long)Native950ShopPrices.buy(562)*q;check(cost>100000,"fixture quote above buy warning");
  check(Native950ShopTransactions.buy(p,shop,slot,q)&&f.amount(562)==0&&p.getDialogueManager().getDialogue()!=null,"above-limit purchase awaits confirmation");
  f.response(1188,13);inputs++;check(f.amount(562)==0&&f.amount(995)==1000000,"No leaves stock and coins unchanged");
  Native950ShopTransactions.buy(p,shop,slot,q);f.response(1188,8);inputs++;check(f.amount(562)==q&&f.amount(995)==1000000-cost,"Yes commits exact revalidated purchase once items="+f.amount(562)+" coins="+f.amount(995)+" cost="+cost+" available="+Native950ShopTransactions.available(p,shop)+" dialogue="+p.getDialogueManager().getDialogue());
  long proceeds=(long)Native950ShopPrices.sell(562)*q;check(proceeds>30000,"fixture sale above warning");
  Native950ShopTransactions.sell(p,shop,f.slot(562),q);check(f.amount(562)==q,"above-limit sale awaits confirmation");f.response(1188,8);inputs++;
  check(f.amount(562)==0&&f.amount(995)+p.getMoneyPouchValue()==1000000-cost+proceeds,"confirmed sale commits quoted proceeds");
  Native950ShopTransactions.buy(p,shop,slot,q);f.give(554,1);f.response(1188,8);inputs++;check(f.amount(562)==0,"inventory change rejects stale confirmation");
  p.closeInterfaces();f.drain();
 }
}
