package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.npc.NPC;import com.rs.game.player.*;import com.rs.game.player.controllers.Controller;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
/** Actual1594 encrypted reward tabs, confirmations, permanent upgrades and canonical toolbelt custody. */
public final class Native950SafecrackingShopAcceptance {
 static long tick;static int checks,inputs;static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 public static void main(String[]args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS Safecracking shop: "+checks+" checks, "+inputs+" encrypted inputs; native1594 two tabs,13 rows, custody, saved upgrades, callback/full/stale refusals");System.exit(0);}
 static void click(Native950QuestTestFixture f,int c,int op,int slot){tick++;f.run(1);f.button(1594,c,op,slot,-1);f.run(1);}
 static void buy(Native950QuestTestFixture f,int row,int op){int tab=row<10?1:2;if(Native950SafecrackingShop.view(f.player).tab!=tab)click(f,tab-1,1,-1);click(f,tab==1?22:19,op,row<10?row:row-10);check(Native950SafecrackingShop.view(f.player).pending==row,"Native confirmation row "+row);click(f,58,1,-1);}
 static void open(Native950QuestTestFixture f,NPC n){f.approachNpc(n);f.npcClick(n,4);f.run(5);check(Native950SafecrackingShop.opened(f.player),"Actual Derek Rewards option4 opens1594: "+f.messages());}
 static Native950Safecracking.State state(Native950QuestTestFixture f){return Native950Safecracking.state(f.player);}
 static void run()throws Exception{Native950Safecracking.clock=()->tick;Native950SafecrackingShop.verify();Native950QuestTestFixture f=new Native950QuestTestFixture("safe-shop-a",new WorldTile(4746,5786,0));try{
  NPC n=NPC.createNative950Diagnostic(11298,new WorldTile(4746,5787,0));Native950World.getInstance().addAuthoredNpc(n,null,0);check(!Native950SafecrackingShop.handles(n,3)&&Native950SafecrackingShop.handles(n,4),"Trade remains ordinary shop; Rewards native menu");
  f.approachNpc(n);f.npcClick(n,4);f.run(3);check(Native950SafecrackingShop.view(f.player)==null,"Guild quest gate");Native950QuestProgress.set(f.player,282,40,0);
  Native950Safecracking.State s=new Native950Safecracking.State();s.points=60000;s.trained=true;s.loot=23;s.remaining[0]=500;Native950Safecracking.save(f.player,s);f.give(42611,1);open(f,n);
  check(f.opened(1477,736,1594),"Real native central mount");check(f.player.getVarsManager().getValue(5148)==24379&&f.player.getVarsManager().getValue(5149)==60000,"Actual shop and points vars");
  check(Native950HunterMarkShopAcceptance.script(f,3412,24379,28617,1594<<16|21,1594<<16|22,1594<<16|23,4,0),"Upgrade card script");
  check(Native950HunterMarkShopAcceptance.script(f,3412,24379,28610,1594<<16|18,1594<<16|19,1594<<16|20,4,0),"Consumable card separate container");
  check(Native950SafecrackingShop.status(f.player,1)==2&&Native950SafecrackingShop.status(f.player,6)==2,"Sequential bag/finger gates");
  click(f,23,1,0);check(Native950SafecrackingShop.view(f.player).selected==0&&Native950HunterMarkShopAcceptance.script(f,1365,28617),"Native detail selection");click(f,118,1,-1);check(Native950HunterMarkShopAcceptance.script(f,11092,24379,28617,1,500,0),"Exact native confirmation");click(f,49,1,-1);check(state(f).points==60000&&f.amount(42611)==1,"Cancel preserves points and bag");
  buy(f,0,1);check(f.amount(42611)==0&&f.amount(42612)==1&&state(f).tier==1&&state(f).loot==23&&state(f).points==59500,"500 upgrade atomic, contents retained");check(state(f).remaining[0]>0&&state(f).remaining[0]<500,"Shop survives ticking cooldown without resetting it");
  click(f,58,1,-1);click(f,22,1,0);check(state(f).points==59500,"Replay cannot repeat permanent purchase");
  buy(f,1,1);buy(f,2,1);check(f.amount(42614)==1&&state(f).tier==3&&state(f).points==52500&&state(f).loot==23,"Actual large/huge item IDs, sequential permanent tiers");
  buy(f,3,1);buy(f,4,1);check(f.amount(42617)==1&&f.amount(42618)==1&&state(f).points==47500,"Master tools2500 each");
  for(int i=5;i<10;i++){buy(f,i,1);check(state(f).fingers==i-4&&Native950SafecrackingShop.successBonus(f.player)==(i-4)*2,"Sequential fingers +2 each");}
  check(state(f).points==42500&&Native950ThievingBoosts.globalBonus(f.player)==10,"Permanent10 percent applied to actual Thieving bonus");
  buy(f,10,2);buy(f,11,3);buy(f,12,4);check(f.amount(42615)==5&&f.amount(42616)==10&&f.amount(42619)==50&&state(f).points==39950,"Exact1/5/10/50 native bulk amounts");
  click(f,22,1,0);check(Native950SafecrackingShop.view(f.player).pending==-1,"Hidden other tab cannot be forged");
  Native950SafecrackingShop.close(f.player);f.itemOption(f.slot(42617),7);f.run(2);f.itemOption(f.slot(42618),7);f.run(2);
  check(f.amount(42617)==0&&f.amount(42618)==0&&Native950Toolbelt.has(f.player,42617)&&Native950Toolbelt.has(f.player,42618),"Existing native toolbelt consumes each exact item");
  check(Native950Safecracking.stethoscope(f.player)&&Native950ThievingDoors.hasLockpick(f.player)&&Native950ThievingChests.lockpickBonus(f.player)==7,"Belt tools actually satisfy safe, door and chest mechanics");check(state(f).toolbelt==0,"No duplicate safe-specific toolbelt flags");
  open(f,n);check(Native950SafecrackingShop.status(f.player,3)==1&&Native950SafecrackingShop.status(f.player,4)==1,"Belt ownership blocks duplicate purchase");
  click(f,1,1,-1);f.clearInventory();f.give(1351,28);click(f,19,1,0);click(f,58,1,-1);check(state(f).points==39950&&f.amount(42615)==0&&Native950SafecrackingShop.view(f.player).pending==10,"Full inventory preserves points and pending request");f.player.getInventory().items.set(0,null);click(f,58,1,-1);check(state(f).points==39940&&f.amount(42615)==1,"Retry after room created");
  click(f,19,1,0);s=state(f);s.points--;Native950Safecracking.save(f.player,s);click(f,58,1,-1);check(state(f).points==39939&&f.amount(42615)==1&&Native950SafecrackingShop.view(f.player).pending==-1,"Stale currency confirmation refused");
  click(f,19,1,0);f.move(4737,5787,0);click(f,58,1,-1);check(Native950SafecrackingShop.view(f.player)==null&&state(f).points==39939,"Walk-away invalidates exact view");
  f.clearInventory();f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int count){return false;}});open(f,n);click(f,1,1,-1);click(f,19,1,0);click(f,58,1,-1);check(state(f).points==39939&&f.amount(42615)==0,"Controller refusal leaves both sides");f.player.getControlerManager().forceStop();Native950SafecrackingShop.close(f.player);
  f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int count){Native950FeatureState.put(player,60000,new byte[]{7});return true;}});open(f,n);click(f,1,1,-1);click(f,19,1,0);click(f,58,1,-1);check(state(f).points==39939&&f.amount(42615)==0&&Native950FeatureState.stored(f.player).get(60000)[0]==7,"Reentrant feature mutation preserved without purchase");f.player.getControlerManager().forceStop();Native950SafecrackingShop.close(f.player);
  inputs+=f.inputs;f=f.relog("safe-shop-b");check(state(f).points==39939&&state(f).fingers==5&&state(f).tier==3&&state(f).loot==23,"Real save roundtrip retains earned economy");check(Native950Toolbelt.has(f.player,42617)&&Native950Toolbelt.has(f.player,42618)&&Native950Safecracking.stethoscope(f.player),"Canonical toolbelt survives real save");
  byte[] unknown={2,5};Native950FeatureState.put(f.player,204,unknown);openRefused(f,n);check(Arrays.equals(unknown,Native950FeatureState.stored(f.player).get(204)),"Future state retained byte-exact");
 }finally{inputs+=f.inputs;f.close();}}
 static void openRefused(Native950QuestTestFixture f,NPC n){f.approachNpc(n);Native950SafecrackingShop.open(f.player,n);check(Native950SafecrackingShop.view(f.player)==null,"Unknown saved state shop refusal");}
}
