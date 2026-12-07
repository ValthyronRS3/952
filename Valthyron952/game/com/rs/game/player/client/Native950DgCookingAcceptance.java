package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.npc.NPC;import com.rs.game.player.*;import com.rs.game.player.actions.Action;import com.rs.game.player.controllers.Controller;
import com.rs.game.player.client.ui.Native950Bindings;import com.rs.utils.Utils;import java.nio.file.*;import java.util.*;import java.util.concurrent.TimeUnit;import io.netty.buffer.*;
/** Original station/card/quantity inputs on a genuinely constructed, fuelled dungeon range. */
public final class Native950DgCookingAcceptance {
 static int checks;static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static void ticks(Player p,int n){Native950DgPass2Acceptance.safe(p,n);}
 static Native950ProductionMenu menu(Player p){return p.getInterfaceManager().getNative950ProductionMenu();}
 static int amount(Player p,int id){return p.getInventory().getAmountOf(id);}
 static void make(Native950BossSeamAcceptance.Client c){ByteBuf b=Unpooled.buffer(6);b.writeInt((1370<<16)|30);b.writeByte(255);b.writeByte(127);c.send(101,b);}
 static void select(Native950BossSeamAcceptance.Client c,Native950DgCooking.Product r){Native950ProductionMenu m=menu(c.player);
  if(m.currentCategoryId()!=r.category){c.button(1371,28,1,-1,-1);c.button(1477,897,1,r.category-6856,-1);}
  int[] ids=Native950ProductionUiCatalog.byId(r.category).displayIds;int row=-1;for(int n=0;n<ids.length;n++)if(ids[n]==r.id)row=n;
  c.button(1371,22,1,1+row*4,r.id);ticks(c.player,1);check(m.isNativeOpen()&&m.currentCategoryId()==r.category&&m.selectedDisplayId()==r.id,"Authored Cooking card "+r.id);
 }
 static void open(Native950BossSeamAcceptance.Client c,WorldObject o){c.object(o,1,o.getId());ticks(c.player,1);check(menu(c.player).isNativeOpen(),"Real lit range opens1370/1371");check(!c.player.getDialogueManager().hasDialogue(),"No substitute Cooking dialogue");}
 static void reset(Native950BossSeamAcceptance.Client c,WorldObject o){c.player.getActionManager().forceStop();menu(c.player).close();Native950InventionScreens.closeAll(c.player);c.player.getDialogueManager().finishDialogue();c.player.getControlerManager().removeControlerWithoutCheck();c.clearInventory();Native950DgTasksAcceptance.approach(c,o);c.player.getSkills().set(Skills.COOKING,110);Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(0));}
 public static void main(String[] args){try{
  System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty("native950.dungeoneering.seed","20260928");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
  Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(0));Native950World w=Native950World.getInstance();w.manualTicksForTest(true);Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-dg-cooking-"));
  w.execute(()->{Native950BossHooks.preload();w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));w.addAuthoredNpc(bank,null,0);
   Native950BossSeamAcceptance.Client c=new Native950BossSeamAcceptance.Client(w,"dg-cook82",1,new int[]{71,73,79,83},Native950Dungeoneering.outside(),content,store,bank);
   try{for(int sk=0;sk<25;sk++)Native950KingBlackDragonAcceptance.level(c.player,sk,99);Native950KingBlackDragonAcceptance.level(c.player,Skills.DIVINATION,99);Native950KingBlackDragonAcceptance.level(c.player,Skills.INVENTION,99);c.player.getCombatDefinitions().setAutoRetaliate(false);for(int f=1;f<=48;f++)Native950Dungeoneering.progress(c.player).complete(f,99);run(c);c.healthy("Daemonheim Cooking");}
   finally{Native950DgTasksAcceptance.leave(c);if(!c.released){w.releaseForTest(c.session);c.released=true;}}return null;
  }).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950DgCookingAcceptance: "+checks+" checks");System.exit(0);
 }catch(Throwable t){t.printStackTrace();System.exit(1);}}
 static WorldObject build(Native950BossSeamAcceptance.Client c,Native950DgFloor f){
  Native950DgConstruction.Facility facility=Native950DgConstruction.facility(f);check(facility!=null,"Genuine generated-floor portal is available");WorldObject o=facility.current();reset(c,o);
  c.give(17883,1);c.give(17688,5);c.give(17656,5);ticks(c.player,1);c.object(o,5,o.getId());ticks(c.player,1);
  check(Native950InventionScreens.isOpen(c.player,995),"Portal Modify opens actual995");c.button(995,60,1,-1,-1);ticks(c.player,2);o=facility.current();check(facility.kind==Native950DgConstruction.RANGE,"Native range construction completed");
  reset(c,o);c.give(17700,1);ticks(c.player,1);c.itemOnObject(17700,o);ticks(c.player,2);o=facility.current();check(facility.fuel==9&&facility.life==0,"Actual item-on-range fuels highest tier");
  reset(c,o);c.give(17678,1);ticks(c.player,1);c.object(o,1,o.getId());ticks(c.player,2);o=facility.current();check(Native950DgConstruction.lit(c.player,o)&&Native950DgConstruction.rangeTier(o)==9,"Original range lights and exposes exact tier");return o;
 }
 static void run(Native950BossSeamAcceptance.Client c){
  Native950DgCooking.verify();Player p=c.player;Native950DgFloor f=Native950DgTasksAcceptance.start(c,1,1,0,Collections.singletonList(p));WorldObject o=build(c,f);
  for(Native950DgCooking.Product r:Native950DgCooking.PRODUCTS){
   reset(c,o);c.give(r.raw,2);ticks(p,1);double xp=p.getSkills().getXp(Skills.COOKING);open(c,o);select(c,r);check(menu(p).maximumQuantity()==2,"Resource-bound Cooking maximum: "+menu(p).maximumQuantity()+" amount="+amount(p,r.raw)+" free="+p.getInventory().getFreeSlots());make(c);
   ticks(p,1);check(amount(p,r.id)==0,"No early first Cooking receipt");ticks(p,1);check(amount(p,r.id)==1&&amount(p,r.raw)==1,"First exact two-tick receipt");
   check(Math.abs(p.getSkills().getXp(Skills.COOKING)-xp-r.xp)<.00001,"First exact Wiki XP");ticks(p,1);check(amount(p,r.id)==1,"No early repeat receipt");ticks(p,1);
   check(amount(p,r.id)==2&&amount(p,r.raw)==0,"Repeated exact two-tick receipt");check(Math.abs(p.getSkills().getXp(Skills.COOKING)-xp-r.xp*2)<.00001,"Both Wiki XP awards");
   make(c);ticks(p,2);check(amount(p,r.id)==2,"Retired Make replay cannot cook");
  }
  reset(c,o);c.give(17797,1);c.give(17815,1);ticks(p,1);open(c,o);select(c,Native950DgCooking.PRODUCTS[0]);make(c);ticks(p,2);check(amount(p,18159)==1&&amount(p,17815)==1,"Player can choose lower fish with higher fish held");
  reset(c,o);c.give(17817,1);ticks(p,1);c.itemOnObject(17817,o);ticks(p,1);check(menu(p).isNativeOpen()&&menu(p).selectedDisplayId()==18093,"Raw potato-on-range selects actual native potato card");make(c);ticks(p,2);check(amount(p,18093)==1,"Actual potato-on-range receipt");
  reset(c,o);c.give(17817,28);ticks(p,1);check(p.getInventory().getFreeSlots()==0,"Verified actual full backpack");open(c,o);select(c,Native950DgCooking.PRODUCTS[10]);make(c);ticks(p,56);check(amount(p,18093)==28&&amount(p,17817)==0&&p.getInventory().getFreeSlots()==0,"Full backpack batch replaces each exact source slot");
  reset(c,o);c.give(17797,2);c.give(17468,27);ticks(p,1);check(p.getInventory().getFreeSlots()==0,"Raw stack plus27 nonstackable cloth fills backpack");open(c,o);select(c,Native950DgCooking.PRODUCTS[0]);make(c);ticks(p,4);check(amount(p,17797)==2&&amount(p,18159)==0,"Retained raw stack refuses output when no slot exists");
  reset(c,o);c.give(17797,1);c.give(17468,27);ticks(p,1);open(c,o);select(c,Native950DgCooking.PRODUCTS[0]);make(c);ticks(p,2);check(amount(p,17797)==0&&amount(p,18159)==1&&p.getInventory().getFreeSlots()==0,"Last raw-stack unit supplies its output slot");
  reset(c,o);c.give(17797,70);ticks(p,1);open(c,o);select(c,Native950DgCooking.PRODUCTS[0]);check(menu(p).maximumQuantity()==60,"Native action count is bounded to60");c.button(1371,20,1,59,-1);make(c);ticks(p,120);check(amount(p,18159)==27&&amount(p,17797)==43&&p.getInventory().getFreeSlots()==0,"Batch stops atomically at cooked-food capacity");
  reset(c,o);c.give(17815,1);p.getSkills().set(Skills.COOKING,89);ticks(p,1);open(c,o);select(c,Native950DgCooking.PRODUCTS[9]);check(menu(p).maximumQuantity()==0,"Current level89 blocks moray");make(c);ticks(p,2);check(amount(p,17815)==1,"Level refusal conserves raw fish");
  reset(c,o);c.give(17797,1);p.getSkills().set(Skills.COOKING,1);Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.999));ticks(p,1);double xp=p.getSkills().getXp(Skills.COOKING);open(c,o);select(c,Native950DgCooking.PRODUCTS[0]);make(c);ticks(p,2);check(amount(p,18179)==1&&amount(p,17797)==0&&p.getSkills().getXp(Skills.COOKING)==xp,"Retained burn policy yields burnt fish and zero XP");
  reset(c,o);c.give(17797,1);ticks(p,1);open(c,o);p.getInventory().items.set(p.getInventory().items.lookupSlot(17797),new Item(17797));make(c);ticks(p,2);check(amount(p,18159)==0&&amount(p,17797)==1,"Equal-copy ingredient after menu refused");
  reset(c,o);c.give(17797,1);ticks(p,1);open(c,o);select(c,Native950DgCooking.PRODUCTS[0]);make(c);p.setLocation(new WorldTile(p).transform(1,0,0));ticks(p,2);check(amount(p,17797)==1&&amount(p,18159)==0,"Movement cancels pending receipt");
  for(int phase=0;phase<2;phase++)for(int mode=0;mode<10;mode++){
   reset(c,o);c.give(17797,1);ticks(p,1);final int policy=mode,callback=phase;final WorldObject range=o;final Native950DgConstruction.Facility facility=Native950DgConstruction.facility(f);final Replacement replacement=new Replacement();final boolean[] called={false};
   p.getControlerManager().startControler(new Controller(){public void start(){}boolean decide(){if(called[0])return true;called[0]=true;if(policy==0)return false;
    if(policy==1)player.getInventory().items.set(player.getInventory().items.lookupSlot(17797),new Item(17797));if(policy==2)player.setLocation(new WorldTile(player).transform(1,0,0));
    if(policy==3)player.getControlerManager().removeControlerWithoutCheck();if(policy==4)player.getActionManager().setAction(replacement);if(policy==5)Native950InventionInfoUi.openMaterials(player);
    if(policy==6)facility.life=0;if(policy==7)player.getActionManager().getAction().processWithDelay(player);if(policy==8)player.getActionManager().forceStop();if(policy==9)player.getInventory().getItem(player.getInventory().items.lookupSlot(17797)).setCharges(1);return true;}
    public boolean canDeleteInventoryItem(int id,int n){return callback==0?decide():true;}public boolean canAddInventoryItem(int id,int n){return callback==1?decide():true;}});
   xp=p.getSkills().getXp(Skills.COOKING);open(c,o);select(c,Native950DgCooking.PRODUCTS[0]);make(c);if(policy==9){ticks(p,1);p.getActionManager().getAction().processWithDelay(p);}else ticks(p,2);check(called[0],"Actual Cooking callback reached");
   check(amount(p,18159)==(policy==7?1:0)&&amount(p,17797)==(policy==7?0:1),"Callback exact item custody "+phase+"/"+mode+" raw="+amount(p,17797)+" made="+amount(p,18159));check(Math.abs(p.getSkills().getXp(Skills.COOKING)-xp-(policy==7?22:0))<.00001,"Callback XP custody");
   if(policy==4)check(p.getActionManager().getAction()==replacement&&replacement.stops==0,"Replacement action remains active");if(policy==5)check(Native950InventionScreens.isOpen(p,1709),"Foreign modal preserved");if(policy==6)facility.life=2000;if(policy==9)p.getInventory().getItem(p.getInventory().items.lookupSlot(17797)).setCharges(0);
  }
  approachCases(c,f,o);
  reset(c,o);c.give(17797,1);ticks(p,1);open(c,o);select(c,Native950DgCooking.PRODUCTS[0]);make(c);Native950Dungeoneering.exit(p,false);ticks(p,2);check(amount(p,17797)==0&&amount(p,18159)==0,"Dungeon exit cancels and purges pending food");
 }
 static void onObject(Native950BossSeamAcceptance.Client c,int slot,WorldObject o){int item=c.player.getInventory().getItem(slot).getId(),hash=(1473<<16)|5;ByteBuf b=Unpooled.buffer(18);
  b.writeByte(0);b.writeByte(o.getX()>>>8);b.writeByte(o.getX()+128);b.writeShort(slot);b.writeByte(o.getY()+128);b.writeByte(o.getY()>>>8);b.writeMediumLE(item);b.writeIntLE(o.getId());
  b.writeByte(hash>>>8);b.writeByte(hash);b.writeByte(hash>>>24);b.writeByte(hash>>>16);c.send(90,b);
 }
 static void approachCases(Native950BossSeamAcceptance.Client c,Native950DgFloor f,WorldObject o){Player p=c.player;
  reset(c,o);c.give(17817,2);ticks(p,1);Item first=p.getInventory().getItem(0);onObject(c,1,o);ticks(p,1);check(menu(p).isNativeOpen(),"Exact second potato opens native Make-X");make(c);ticks(p,2);check(p.getInventory().getItem(0)==first&&amount(p,18093)==1,"Selected potato consumed before equal unselected item");
  for(int mode=0;mode<4;mode++){
   reset(c,o);c.give(17797,2);ticks(p,1);final int policy=mode;final Replacement replacement=new Replacement();final boolean[] called={false};
   p.getControlerManager().startControler(new Controller(){public void start(){}public boolean handleItemOnObject(WorldObject target,Item item){called[0]=true;
    if(policy==0)player.getActionManager().setAction(replacement);if(policy==1)Native950InventionInfoUi.openMaterials(player);if(policy==2)player.getDialogueManager().startDialogue(new com.rs.game.player.dialogue.Dialogue(){public void start(){sendOptionsDialogue("Replacement","Keep");}public void run(int i,int c){}public void finish(){}});
    if(policy==3)player.getInventory().items.set(player.getInventory().items.lookupSlot(17797),new Item(17797,2));return true;}});
   c.itemOnObject(17797,o);ticks(p,2);check(called[0]&&!menu(p).isOpen()&&amount(p,17797)==2,"Item-on-object callback replacement refuses native cooking "+mode);
   if(mode==0)check(p.getActionManager().getAction()==replacement&&replacement.stops==0,"Approach replacement action preserved");if(mode==1)check(Native950InventionScreens.isOpen(p,1709),"Approach replacement native screen preserved");if(mode==2)check(p.getDialogueManager().hasDialogue(),"Approach replacement dialogue preserved");
  }
  for(int mode=0;mode<2;mode++){
   reset(c,o);c.give(17797,1);ticks(p,1);final int policy=mode;final Replacement replacement=new Replacement();final boolean[] called={false};
   p.getControlerManager().startControler(new Controller(){public void start(){}public boolean processObjectClick1(WorldObject target){called[0]=true;if(policy==0)player.getActionManager().setAction(replacement);else Native950InventionInfoUi.openMaterials(player);return true;}});
   c.object(o,1,o.getId());ticks(p,2);check(called[0]&&!menu(p).isOpen()&&amount(p,17797)==1,"Cook-at callback cannot replace current action or screen");
   check(mode==0?p.getActionManager().getAction()==replacement&&replacement.stops==0:Native950InventionScreens.isOpen(p,1709),"Cook-at preserves replacement owner");
  }
  reset(c,o);c.give(17797,2);ticks(p,1);p.setLocation(f.tile(f.layout.start(),8,8));p.resetWalkSteps();ticks(p,1);check(!Native950Mining.inReach(p,o),"Approach fixture starts outside range reach");
  c.itemOnObject(17797,o);ticks(p,1);check(!menu(p).isOpen(),"Long approach does not open prematurely");p.getInventory().items.set(p.getInventory().items.lookupSlot(17797),new Item(17797,2));ticks(p,20);check(!menu(p).isOpen()&&amount(p,17797)==2,"Equal replacement during approach cannot inherit captured use");
 }
 static final class Replacement extends Action {int stops;public boolean start(Player p){setActionDelay(p,50);return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 50;}public void stop(Player p){stops++;}}
}
