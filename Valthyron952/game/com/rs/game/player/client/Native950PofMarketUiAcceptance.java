package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Native market buttons, complete card roster, actual quantity purchase transactions and character save. */
public final class Native950PofMarketUiAcceptance {
 static int checks;static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 public static void main(String[]args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS native Farmers' Market1594: "+checks+" checks;3 native shops/100cards, tutorial,4tabs, quantity controls, farm upgrades, blueprint, save and atomic currency/item guards");System.exit(0);}
 static Native950PofState farm(Native950QuestTestFixture f){return Native950PofState.of(f.player);}
 static void click(Native950QuestTestFixture f,int c,int op,int slot){f.run(1);f.button(1594,c,op,slot,-1);f.run(1);}
 static void open(Native950QuestTestFixture f,NPC n,int shop){f.approachNpc(n);f.npcClick(n,3);f.run(5);check(Native950PofMarketUi.view(f.player)!=null&&Native950PofMarketUi.view(f.player).shop==shop,"Native market open failed "+shop+" "+f.messages());check(f.opened(1477,736,1594)&&!f.player.getNative950Dialogues().isOpen(1188),"Market still uses chat menu");}
 static void request(Native950QuestTestFixture f,int struct,int op){Native950PofMarketUi.View v=Native950PofMarketUi.view(f.player);Native950PofMarketUi.Row r=Native950PofMarketUi.row(v.shop,struct);if(v.tab!=r.tab)click(f,r.tab,1,-1);click(f,Native950PofMarketUi.CARDS[r.tab]+1,op,r.slot);}
 static void buy(Native950QuestTestFixture f,int struct,int op){request(f,struct,op);Native950PofMarketUi.View v=Native950PofMarketUi.view(f.player);check(v.pending!=null&&v.pending.struct==struct,"Missing confirmation "+struct+" "+f.messages());click(f,58,1,-1);}
 static void reset(Native950QuestTestFixture f,int beans){Native950PofMarketUi.close(f.player);f.player.getControlerManager().forceStop();f.clearInventory();f.player.getBank().bankTabs=new Item[][]{new Item[0]};Native950Toolbelt.state(f.player).clear();Native950FeatureState.put(f.player,48,null);Native950FeatureState.put(f.player,70,null);Native950PofState.forget(f.player);Native950PofState s=farm(f);s.tutorial=Native950PofTutorial.DONE;s.beans=beans;f.level(Skills.FARMING,120);f.level(Skills.INVENTION,120);f.level(Skills.HERBLORE,99);f.level(Skills.DUNGEONEERING,99);Native950PofState.save(f.player,s);f.run(2);}
 static void cards(Native950QuestTestFixture f,int shop){int n=0;for(Native950PofMarketUi.Row r:Native950PofMarketUi.rows())if(r.shop==shop){int c=Native950PofMarketUi.CARDS[r.tab];check(Native950HunterMarkShopAcceptance.script(f,3412,shop,r.struct,1594<<16|c,1594<<16|c+1,1594<<16|c+2,4,r.slot),"Missing authored card "+shop+"/"+r.struct);n++;}check(n==(shop==41288?3:shop==41334?57:40),"Wrong authored card count");}
 static void run()throws Exception{
  Native950PofMarketUi.verify();Native950QuestTestFixture f=new Native950QuestTestFixture("farm-market",new WorldTile(2645,3357,0));
  try{NPC granny=NPC.createNative950Diagnostic(25839,new WorldTile(2646,3357,0));Native950World.getInstance().addAuthoredNpc(granny,null,0);
   reset(f,500);farm(f).tutorial=Native950PofTutorial.BUILD_PEN;Native950PofState.save(f.player,farm(f));open(f,granny,41288);cards(f,41288);buy(f,41289,1);buy(f,41290,1);buy(f,41291,1);check(farm(f).deeds[1]==1&&f.amount(43961)==1&&f.amount(43958)==1&&f.amount(43959)==1&&farm(f).beans==380,"Native tutorial purchases lost materials/rabbits or price");
   farm(f).tutorial=Native950PofTutorial.DONE;Native950PofState.save(f.player,farm(f));f.run(2);check(Native950PofMarketUi.view(f.player)==null,"Tutorial shop survived completed tutorial");f.clearInventory();farm(f).beans=1000000;Native950PofState.save(f.player,farm(f));open(f,granny,41334);cards(f,41334);
   Native950PofMarketUi.Row bank=Native950PofMarketUi.row(41334,41347);click(f,23,1,bank.slot);check(Native950HunterMarkShopAcceptance.script(f,1365,41347),"Native detail panel missing");click(f,118,1,-1);check(Native950HunterMarkShopAcceptance.script(f,11092,41334,41347,1,300,0),"Detail purchase confirmation wrong");click(f,49,1,-1);check(farm(f).beans==1000000&&!farm(f).has(Native950PofState.U_BANK_CHEST),"Cancel spent beans");buy(f,41347,1);check(farm(f).has(Native950PofState.U_BANK_CHEST)&&farm(f).beans==999700,"Bank chest purchase");request(f,41347,1);check(Native950PofMarketUi.view(f.player).pending==null,"Unique upgrade confirmed twice");
   buy(f,41335,2);check(f.amount(Native950PofData.CHICKEN_EGG_UNCHECKED)==5&&farm(f).beans==999575,"Buy5 chickens");f.clearInventory();f.run(2);buy(f,41359,4);check(f.amount(44044)==25&&farm(f).beans==998325,"Buy25 name re-rollers");click(f,2,1,-1);check(f.player.getVarsManager().getBitValue(27175)==3,"Misc tab variable");buy(f,41352,1);check(Native950FarmingBlueprint.owned(f.player)&&!Native950InventionDiscovery.discoveredId(f.player,139),"Blueprint purchase does not preserve discovery separation");
   f.clearInventory();f.run(2);buy(f,4236,1);check((farm(f).farmhands&1)!=0,"Native fourth-tab Thing hire");request(f,4236,2);check(Native950PofMarketUi.view(f.player).pending==null,"Forged unsupported quantity hired farmhand");
   for(int struct:new int[]{41353,41357,41365,4235}){Native950PofMarketUi.Row r=Native950PofMarketUi.row(41334,struct);check(Native950PofMarketUi.status(f.player,r)==2,"Unavailable reward enabled "+struct);request(f,struct,1);check(Native950PofMarketUi.view(f.player).pending==null,"Unavailable reward confirms "+struct);}
   guards(f,granny);
   reset(f,10000);f.move(5199,2374,0);NPC ranch=NPC.createNative950Diagnostic(Native950PofData.PREHISTORIC_POTTERINGTON,f.player.transform(1,0,0));Native950World.getInstance().addAuthoredNpc(ranch,null,0);open(f,ranch,37029);cards(f,37029);buy(f,37044,1);buy(f,37048,2);check(Native950PofRanch.hasDeed(farm(f),7)&&f.amount(48776)==5&&farm(f).beans==9400,"Ranch deed+5frogs");f.clearInventory();f.run(2);buy(f,41364,2);check(f.amount(44027)==5&&farm(f).beans==4400,"Ranch common native potion row not delivered");
   buy(f,41352,1);Native950FeatureState.put(f.player,60002,new byte[]{4,8});f=f.relog("farm-m-save");check(Native950FarmingBlueprint.owned(f.player)&&Native950PofRanch.hasDeed(farm(f),7)&&farm(f).beans==3400&&f.amount(44027)==5,"Character save lost market state/items");check(Arrays.equals(new byte[]{4,8},Native950FeatureState.stored(f.player).get(60002)),"Unrelated feature lost");granny.finish();ranch.finish();
  }finally{f.close();}
 }
 static void guards(Native950QuestTestFixture f,NPC n){
  reset(f,0);f.give(43968,50);f.give(1925,27);f.run(2);open(f,n,41334);buy(f,41359,1);check(f.amount(43968)==0&&f.amount(44044)==1&&f.amount(1925)==27,"Exact last bean stack did not free output slot");
  reset(f,50);f.give(1925,28);f.run(2);open(f,n,41334);buy(f,41359,1);check(farm(f).beans==50&&f.amount(44044)==0,"Full backpack lost pouch currency");
  reset(f,0);f.give(43968,51);f.give(1925,27);f.run(2);open(f,n,41334);buy(f,41359,1);check(f.amount(43968)==51&&f.amount(44044)==0,"Full backpack partial bean spend lost payment");
  reset(f,50);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int count){return false;}});open(f,n,41334);buy(f,41359,1);check(farm(f).beans==50&&f.amount(44044)==0,"Output veto lost beans");
  reset(f,0);f.give(43968,50);f.run(2);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int count){Native950PofMarketUi.close(player);return true;}});open(f,n,41334);buy(f,41359,1);check(f.amount(43968)==50&&f.amount(44044)==0&&Native950PofMarketUi.view(f.player)==null,"Closed view callback still purchased");
  reset(f,50);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int count){Native950PofState.of(player).beans=49;return true;}});open(f,n,41334);buy(f,41359,1);check(farm(f).beans==49&&f.amount(44044)==0,"Farm mutation callback spent beans");
  reset(f,0);f.give(43968,50);f.run(2);final int slot=f.slot(43968);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int count){player.getInventory().items.set(slot,new Item(id,count));return true;}});open(f,n,41334);buy(f,41359,1);check(f.amount(43968)==50&&f.amount(44044)==0,"Equivalent bean replacement kept stale purchase");
  reset(f,20000);f.give(19675,1);f.give(43968,5000);f.run(2);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int count){Native950PofMarketUi.close(player);return true;}});open(f,n,41334);buy(f,41356,1);check(farm(f).beans==20000&&f.amount(43968)==5000&&!Native950Herbicide.upgraded(f.player),"Closed view collector purchase lost beans");
  reset(f,25000);f.give(19675,1);f.run(2);open(f,n,41334);buy(f,41356,1);check(Native950Herbicide.upgraded(f.player)&&farm(f).beans==0,"Native collector buy failed");
  reset(f,100);open(f,n,41334);request(f,41359,1);f.player.getVarsManager().setVar(5148,3440);click(f,58,1,-1);check(farm(f).beans==100,"Foreign1594 owner accepted farm confirm");
  open(f,n,41334);request(f,41359,1);f.input.walking();click(f,58,1,-1);check(farm(f).beans==100&&Native950PofMarketUi.view(f.player)==null,"Walking retained confirmation");
  open(f,n,41334);request(f,41359,1);click(f,64,1,-1);click(f,58,1,-1);check(farm(f).beans==100&&Native950PofMarketUi.view(f.player)==null,"Native Close retained purchase");
  open(f,n,41334);request(f,41359,1);f.run(20);click(f,58,1,-1);check(farm(f).beans==50&&f.amount(44044)==1,"Normal farm clock invalidated confirmation");
 }
}
