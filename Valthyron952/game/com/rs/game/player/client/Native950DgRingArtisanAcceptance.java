package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.npc.NPC;import com.rs.game.player.*;import com.rs.game.player.actions.Action;import com.rs.game.player.controllers.Controller;
import com.rs.game.player.client.ui.Native950Bindings;import com.rs.utils.Utils;import java.nio.file.*;import java.util.*;import java.util.concurrent.TimeUnit;import io.netty.buffer.*;
/** Actual generated-floor station, native category/card/quantity and encrypted Make requests. */
public final class Native950DgRingArtisanAcceptance {
 static int checks;static void check(boolean b,String s){if(!b)throw new AssertionError(s);System.out.println("ok "+(++checks)+" "+s);}
 static void ticks(Player p,int n){Native950DgPass2Acceptance.safe(p,n);}
 static Native950ProductionMenu menu(Player p){return p.getInterfaceManager().getNative950ProductionMenu();}
 static int amount(Player p,int id){return p.getInventory().getAmountOf(id);}
 static void make(Native950BossSeamAcceptance.Client c){ByteBuf b=Unpooled.buffer(6);b.writeInt((1370<<16)|30);b.writeByte(255);b.writeByte(127);c.send(101,b);}
 static void select(Native950BossSeamAcceptance.Client c,int id){Native950ProductionMenu m=menu(c.player);Native950DgSmithing.Row r=Native950DgSmithing.row(id);
  if(m.currentCategoryId()!=r.category){c.button(1371,28,1,-1,-1);c.button(1477,897,1,r.category-6922,-1);}
  int[] ids=Native950ProductionUiCatalog.byId(r.category).displayIds;int row=-1;for(int n=0;n<ids.length;n++)if(ids[n]==id)row=n;
  c.button(1371,22,1,1+row*4,id);ticks(c.player,1);check(m.isNativeOpen()&&m.currentCategoryId()==r.category&&m.selectedDisplayId()==id,"Authored native product "+id);
 }
 static WorldObject station(Native950DgFloor f,boolean smelt){for(Native950DgLayout.Room r:f.layout.rooms())if(r.start())for(int x=0;x<16;x++)for(int y=0;y<16;y++){
  WorldObject o=World.getObjectWithSlot(f.tile(r,x,y),2);if(o!=null&&(smelt?Native950DgSmithing.furnace(o.getId()):Native950DgSmithing.anvil(o.getId())))return o;}return null;}
 static void open(Native950BossSeamAcceptance.Client c,WorldObject o){c.object(o,1,o.getId());ticks(c.player,1);check(menu(c.player).isNativeOpen(),"Actual station opens native1370/1371");check(c.player.getDialogueManager().getDialogue()==null,"No substituted skill dialogue");}
 static void reset(Native950BossSeamAcceptance.Client c,WorldObject o){c.player.getActionManager().forceStop();menu(c.player).close();Native950InventionScreens.closeAll(c.player);c.player.getDialogueManager().finishDialogue();c.player.getControlerManager().removeControlerWithoutCheck();c.clearInventory();Native950DgTasksAcceptance.approach(c,o);c.player.getSkills().set(Skills.SMITHING,110);}
 public static void main(String[] args){try{
  System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty("native950.dungeoneering.seed","20260928");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
  Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(0));Native950World w=Native950World.getInstance();w.manualTicksForTest(true);Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-dg-smithing-"));
  w.execute(()->{Native950BossHooks.preload();w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));w.addAuthoredNpc(bank,null,0);
   Native950BossSeamAcceptance.Client c=new Native950BossSeamAcceptance.Client(w,"dg-artisan78",1,new int[]{71,73,79,83},Native950Dungeoneering.outside(),content,store,bank);
   try{for(int sk=0;sk<25;sk++)Native950KingBlackDragonAcceptance.level(c.player,sk,99);Native950KingBlackDragonAcceptance.level(c.player,Skills.DIVINATION,99);c.player.getCombatDefinitions().setAutoRetaliate(false);for(int f=1;f<=48;f++)Native950Dungeoneering.progress(c.player).complete(f,99);run(c);c.healthy("Artisan receipts");}
   finally{Native950DgTasksAcceptance.leave(c);if(!c.released){w.releaseForTest(c.session);c.released=true;}}return null;
  }).get(900,TimeUnit.SECONDS);System.out.println("PASS Native950DgRingArtisanAcceptance: "+checks+" checks");System.exit(0);
 }catch(Throwable t){t.printStackTrace();System.exit(1);}}
 static void run(Native950BossSeamAcceptance.Client c)throws Exception{
  Player p=c.player;c.clearInventory();c.give(15707,1);Native950Dungeoneering.changeTokens(p,168332);ticks(p,1);c.itemOption(c.slot(15707),7);ticks(p,2);
  check(Native950DgRing.view(p)!=null,"Actual ring option opens native upgrade interface");c.button(993,39,1,-1,-1);c.button(993,19,2,-1,-1);c.button(993,143,1,-1,-1);ticks(p,1);
  check(Native950DgRing.tier(p,14)==10&&Native950Dungeoneering.tokens(p)==0,"Artisan tier10 earned through Fully upgrade with exact168332 tokens");Native950DgRing.close(p);
  check(Native950DgRing.passiveTier(p,14)==0,"Saved Artisan is inactive on surface");Native950DgRingArtisan.rolls=()->0;
  Native950DgFloor f=Native950DgTasksAcceptance.start(c,1,1,0,Collections.singletonList(p));WorldObject anvil=station(f,false),altar=Native950DgRunecraftingAcceptance.altar(f),wheel=Native950DgCraftingAcceptance.wheel(f);
  check(Native950DgRing.passiveTier(p,14)==10,"Earned Artisan is active in actual generated floor");
  byte[] earned=Native950DgRing.bytes(p);int[] percentages={0,20,23,27,30,33,37,40,43,47,50};
  for(int tier=0;tier<=10;tier++){byte[] b=earned.clone();b[15]=(byte)tier;Native950FeatureState.put(p,216,b);for(int roll=0;roll<100;roll++){final int sampled=roll;Native950DgRingArtisan.rolls=()->sampled;Native950DgRingArtisan.Claim claim=new Native950DgRingArtisan.Claim(p,true);check(claim.cost(5)==(roll<percentages[tier]?3:5)&&claim.cost(1)==1,"Exact threshold and floor-half math "+tier+":"+roll);}}Native950FeatureState.put(p,216,earned);Native950DgRingArtisan.rolls=()->0;
  reset(c,anvil);c.give(17668,5);c.give(17883,1);ticks(p,1);double xp=p.getSkills().getXp(Skills.SMITHING);open(c,anvil);select(c,17257);make(c);ticks(p,2);
  check(amount(p,17257)==1&&amount(p,17668)==2,"Native Smithing retains floor(5/2) bars");check(Math.abs(p.getSkills().getXp(Skills.SMITHING)-xp-477.5)<.00001,"Retention preserves full item XP");
  Native950DgCrafting.Product top=Native950DgCrafting.product(17217);Native950DgCraftingAcceptance.reset(c,wheel);Native950DgCraftingAcceptance.give(c,top,1);Native950DgCraftingAcceptance.open(c,wheel,top);make(c);ticks(p,top.ticks);
  check(amount(p,top.id)==1&&amount(p,top.input)==top.amount/2&&amount(p,top.thread)==0,"Native cloth craft retains half cloth and consumes one thread");
  Native950DgFletching.Product arrows=Native950DgFletching.product(16427);Native950DgFletchingAcceptance.reset(c);Native950DgFletchingAcceptance.give(c,arrows,15);Native950DgFletchingAcceptance.open(c,arrows);make(c);ticks(p,arrows.single);
  check(amount(p,arrows.id)==15&&amount(p,arrows.input)==7&&amount(p,arrows.second)==7,"Native15-arrow set retains7 of each required resource");
  Native950DgRunecraftingAcceptance.reset(c,altar);p.getSkills().set(Skills.RUNECRAFTING,99);c.give(17776,5);ticks(p,1);xp=p.getSkills().getXp(Skills.RUNECRAFTING);Native950DgRunecraftingAcceptance.open(c,altar,1);Native950DgRunecraftingAcceptance.select(c,17780);make(c);ticks(p,2);
  check(amount(p,17780)==50&&amount(p,17776)==0,"Effective109 RC does not cross next air multiple110");check(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-xp-.5)<.00001,"Bonus level never multiplies per-essence XP");
  Native950DgRunecraftingAcceptance.reset(c,altar);p.getSkills().set(Skills.RUNECRAFTING,100);c.give(17776,5);ticks(p,1);Native950DgRunecraftingAcceptance.open(c,altar,1);Native950DgRunecraftingAcceptance.select(c,17780);make(c);ticks(p,2);check(amount(p,17780)==55&&amount(p,17776)==0,"Effective110 RC crosses air multiple without conserving essence");
  Native950DgRunecraftingAcceptance.reset(c,altar);p.getSkills().set(Skills.RUNECRAFTING,45);c.give(27695,1);ticks(p,1);Native950DgRunecraftingAcceptance.open(c,altar,3);Native950DgRunecraftingAcceptance.select(c,27707);check(menu(p).maximumQuantity()==0,"Artisan cannot bypass level50 weapon requirement");
  for(int role=0;role<4;role++){reset(c,anvil);final int branch=role;final byte[] original=Native950DgRing.bytes(p);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int count){byte[] changed=Native950DgRing.bytes(player);changed[15]=9;Native950FeatureState.put(player,216,changed);return true;}});
   int material,output,delay,skill;double before;
   if(role==0){c.give(17668,5);c.give(17883,1);ticks(p,1);open(c,anvil);select(c,17257);material=17668;output=17257;delay=2;skill=Skills.SMITHING;}
   else if(role==1){Native950DgTasksAcceptance.approach(c,wheel);p.getSkills().set(Skills.CRAFTING,110);Native950DgCraftingAcceptance.give(c,top,1);Native950DgCraftingAcceptance.open(c,wheel,top);material=top.input;output=top.id;delay=top.ticks;skill=Skills.CRAFTING;}
   else if(role==2){p.getSkills().set(Skills.FLETCHING,110);Native950DgFletchingAcceptance.give(c,arrows,15);Native950DgFletchingAcceptance.open(c,arrows);material=arrows.input;output=arrows.id;delay=arrows.single;skill=Skills.FLETCHING;}
   else{Native950DgTasksAcceptance.approach(c,altar);p.getSkills().set(Skills.RUNECRAFTING,100);c.give(17776,5);ticks(p,1);Native950DgRunecraftingAcceptance.open(c,altar,1);Native950DgRunecraftingAcceptance.select(c,17780);material=17776;output=17780;delay=2;skill=Skills.RUNECRAFTING;}
   int held=amount(p,material);before=p.getSkills().getXp(skill);make(c);ticks(p,delay);check(amount(p,output)==0&&amount(p,material)==held&&p.getSkills().getXp(skill)==before,"Callback tier replacement refuses entire receipt "+branch);Native950FeatureState.put(p,216,original);
  }
  Native950DgFletchingAcceptance.reset(c);Native950DgFletchingAcceptance.give(c,arrows,15);for(int n=0;n<26;n++)c.give(17468,1);ticks(p,1);check(p.getInventory().getFreeSlots()==0,"Verified full backpack before retained-input receipt");Native950DgFletchingAcceptance.open(c,arrows);make(c);ticks(p,arrows.single);check(amount(p,arrows.id)==0&&amount(p,arrows.input)==15&&amount(p,arrows.second)==15,"Retained ingredient stacks cannot discard output when backpack is full");
  Native950DgTasksAcceptance.leave(c);check(Native950DgRing.tier(p,14)==10&&Native950DgRing.passiveTier(p,14)==0,"Dungeon exit keeps purchased tier while deactivating effect");
 }
}
