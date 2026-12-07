package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.player.*;import com.rs.game.player.actions.Action;import com.rs.game.player.controllers.Controller;import java.util.*;

/** Real generated floor, original mapped wheel, native material Craft, dropdown and Make101. */
public final class Native950DgCraftingAcceptance {
 static int checks;static void check(boolean b,String s){if(!b)throw new AssertionError(s);System.out.println("ok "+(++checks)+" "+s);}
 public static void main(String[] args){System.setProperty("dg.only","crafting");Native950DgPass2Acceptance.main(args);}
 static void ticks(Player p,int n){Native950DgPass2Acceptance.safe(p,n);}
 static Native950ProductionMenu menu(Player p){return p.getInterfaceManager().getNative950ProductionMenu();}
 static int amount(Player p,int id){return p.getInventory().getAmountOf(id);}
 static void make(Native950BossSeamAcceptance.Client c){Native950DgRunecraftingAcceptance.make(c);}
 static WorldObject wheel(Native950DgFloor f){for(Native950DgLayout.Room r:f.layout.rooms())if(r.start())for(int x=0;x<16;x++)for(int y=0;y<16;y++){WorldObject o=World.getObjectWithSlot(f.tile(r,x,y),2);if(o!=null&&Native950DgCrafting.wheel(o.getId()))return o;}return null;}
 static void reset(Native950BossSeamAcceptance.Client c,WorldObject o){c.player.getActionManager().forceStop();menu(c.player).close();c.player.getControlerManager().removeControlerWithoutCheck();c.clearInventory();Native950DgTasksAcceptance.approach(c,o);c.player.getSkills().set(Skills.CRAFTING,110);ticks(c.player,1);}
 static void select(Native950BossSeamAcceptance.Client c,Native950DgCrafting.Product r){
  if(menu(c.player).currentCategoryId()!=r.category){int index=r.family()==1?r.category-6899:r.family()==2?r.category-6909:r.category==3910?0:r.category==3911?1:r.category-5179;
   c.button(1371,28,1,-1,-1);c.button(1477,897,1,index,-1);}
  int row=-1;int[] ids=Native950ProductionUiCatalog.byId(r.category).displayIds;for(int i=0;i<ids.length;i++)if(ids[i]==r.id)row=i;
  c.button(1371,22,1,1+row*4,r.id);ticks(c.player,1);check(menu(c.player).isNativeOpen()&&menu(c.player).selectedDisplayId()==r.id,"Actual native Crafting card "+r.id);
 }
 static void open(Native950BossSeamAcceptance.Client c,WorldObject wheel,Native950DgCrafting.Product r){
  if(r.spin())c.object(wheel,1,wheel.getId());else c.itemOption(c.slot(r.input),1);
  ticks(c.player,1);check(menu(c.player).isNativeOpen(),"Actual wheel/material route opens original Make-X "+r.id);
  check(c.player.getDialogueManager().getDialogue()==null,"No substitute skill dialogue "+r.id);select(c,r);
 }
 static void give(Native950BossSeamAcceptance.Client c,Native950DgCrafting.Product r,int count){c.give(r.input,r.amount*count);if(r.thread>0)c.give(r.thread,count);ticks(c.player,1);}
 static void run(Native950World w,Native950BossSeamAcceptance.Client a,Native950BossSeamAcceptance.Client b)throws Exception{
  Player p=a.player;for(int floor=1;floor<=48;floor++)Native950Dungeoneering.progress(p).complete(floor,99);Native950KingBlackDragonAcceptance.level(p,Skills.DIVINATION,99);p.getVarsManager().sendVar(1107,3);Native950DgFloor f=Native950DgTasksAcceptance.start(a,1,1,0,Collections.singletonList(p));WorldObject o=wheel(f);
  check(o!=null,"Real high-complexity start room contains its authored spinning wheel");
  check(p.getVarsManager().getBitValue(3014)==1&&p.getVarsManager().getBitValue(3013)==1&&(p.getVarsManager().getValue(1107)&3)==3,"Default needle projection preserves knife and other tool fields");
  check(!p.getInventory().containsItem(17446,1),"Default needle needs no invented backpack item");
  for(Native950DgCrafting.Product r:Native950DgCrafting.PRODUCTS){
   reset(a,o);give(a,r,2);double xp=p.getSkills().getXp(Skills.CRAFTING);open(a,o,r);check(menu(p).maximumQuantity()==2,"Material/thread bound two crafts "+r.id);make(a);
   if(r.ticks>1){ticks(p,r.ticks-1);check(amount(p,r.id)==0,"No early receipt "+r.id);}ticks(p,1);
   check(amount(p,r.id)==1&&amount(p,r.input)==r.amount,"First exact material receipt "+r.id);
   if(r.thread>0)check(amount(p,r.thread)==1,"One dungeon spool consumed per item "+r.id);
   ticks(p,r.ticks-1);check(amount(p,r.id)==1,"No early repeated receipt "+r.id);ticks(p,1);
   check(amount(p,r.id)==2&&amount(p,r.input)==0&&(r.thread==0||amount(p,r.thread)==0),"Second exact product and costs "+r.id);
   check(Math.abs(p.getSkills().getXp(Skills.CRAFTING)-xp-r.xp*2)<.00001,"Exact Crafting XP "+r.id);
   check(!p.getActionManager().hasSkillWorking(),"Requested quantity retires action "+r.id);
  }
  Native950DgCrafting.Product cloth=Native950DgCrafting.product(17468),gloves=Native950DgCrafting.product(17151),top=Native950DgCrafting.product(17217),death=Native950DgCrafting.product(61225);
  reset(a,o);give(a,gloves,1);a.give(17446,1);ticks(p,1);a.itemOnItem(17446,17468);ticks(p,1);check(menu(p).isNativeOpen(),"Needle-on-cloth actual packet opens native armour grid");select(a,gloves);make(a);ticks(p,gloves.ticks);check(amount(p,17446)==1&&amount(p,17151)==1,"Physical needle retained while thread consumed");
  reset(a,o);give(a,cloth,1);a.itemOnObject(cloth.input,o);ticks(p,1);check(menu(p).isNativeOpen()&&menu(p).selectedDisplayId()==cloth.id,"Nettles-on-wheel selects its actual product");make(a);ticks(p,cloth.ticks);check(amount(p,17468)==1,"Nettles-on-wheel exact output");
  reset(a,o);give(a,gloves,1);a.give(17486,1);ticks(p,1);open(a,o,gloves);Native950DgCrafting.Product spirit=Native950DgCrafting.product(17169);select(a,spirit);make(a);ticks(p,spirit.ticks);check(amount(p,17169)==1&&amount(p,17468)==1,"Original cloth-family dropdown chooses correct material");
  reset(a,o);a.give(17468,1);ticks(p,1);open(a,o,gloves);check(menu(p).maximumQuantity()==0,"Missing thread disables native Make");make(a);ticks(p,4);check(amount(p,17468)==1&&amount(p,17151)==0,"Default needle never supplies free thread");
  reset(a,o);a.give(61391,1);a.give(17447,1);ticks(p,1);open(a,o,death);check(menu(p).maximumQuantity()==0,"Ordinary thread cannot replace ensouled thread");make(a);ticks(p,4);check(amount(p,61225)==0&&amount(p,61391)==1,"No necromancy material shortcut");
  reset(a,o);give(a,cloth,100);open(a,o,cloth);check(menu(p).maximumQuantity()==27,"Spinning quantity respects nonstackable output capacity");make(a);ticks(p,cloth.ticks*27);check(amount(p,17468)==27&&amount(p,17448)==73,"Spinning fills remaining backpack without discarding material");
  reset(a,o);give(a,cloth,1);for(int i=0;i<27;i++)a.give(17470,1);ticks(p,1);check(p.getInventory().getFreeSlots()==0,"Verified full backpack before last-fibre test");open(a,o,cloth);make(a);ticks(p,cloth.ticks);check(amount(p,17468)==1&&amount(p,17470)==27,"Last fibre can free slot in full backpack");
  reset(a,o);give(a,cloth,2);for(int i=0;i<27;i++)a.give(17470,1);ticks(p,1);check(p.getInventory().getFreeSlots()==0,"Verified full backpack with remaining fibre stack");open(a,o,cloth);check(menu(p).maximumQuantity()==0,"Remaining fibre stack cannot hide full-backpack output overflow");make(a);ticks(p,cloth.ticks);check(amount(p,17448)==2&&amount(p,17468)==0,"Overflow consumes no fibre");
  reset(a,o);give(a,top,1);p.getSkills().set(Skills.CRAFTING,top.level-1);open(a,o,top);check(menu(p).maximumQuantity()==0,"Crafting level gate uses current level");p.getSkills().set(Skills.CRAFTING,top.level);menu(p).close();open(a,o,top);make(a);ticks(p,top.ticks);check(amount(p,top.id)==1,"Boosted exact requirement admitted");
  reset(a,o);give(a,gloves,2);open(a,o,gloves);a.button(1371,20,1,0,-1);ticks(p,1);make(a);ticks(p,gloves.ticks);check(amount(p,17151)==1&&amount(p,17468)==1&&amount(p,17447)==1,"Native quantity one makes and charges one");make(a);ticks(p,4);check(amount(p,17151)==1,"Stale Make cannot repeat");
  reset(a,o);give(a,gloves,1);open(a,o,gloves);p.getInventory().items.set(a.slot(17468),new Item(17468));make(a);ticks(p,4);check(amount(p,17151)==0&&amount(p,17447)==1,"Same-ID source replacement retires menu receipt");
  for(int mode=0;mode<13;mode++){
   reset(a,o);give(a,cloth,1);final int policy=mode;final WorldObject source=o;double xp=p.getSkills().getXp(Skills.CRAFTING);
   p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(id!=17448)return true;
    if(policy==0)return false;if(policy==1)player.setLocation(new WorldTile(player).transform(1,0,0));if(policy==2)player.getInventory().items.set(player.getInventory().items.lookupSlot(id),new Item(id));
    if(policy==3)player.getSkills().set(Skills.CRAFTING,0);if(policy==4)player.getActionManager().setAction(new Native950DgRunecraftingAcceptance.Replacement());
    if(policy==5)player.getControlerManager().removeControlerWithoutCheck();if(policy==6)player.getActionManager().getAction().processWithDelay(player);
    if(policy==7)player.lock(3);if(policy==8)Native950PofDialogue.open(player,Native950PofDialogue.textPage("Replacement"));
    if(policy==9)World.spawnObject(new WorldObject(source.getId(),source.getType(),source.getRotation(),source));
    if(policy==10)source.setRotation((source.getRotation()+1)%4);if(policy==12){Native950InventionInfoUi.openMaterials(player);check(Native950InventionScreens.isOpen(player,1709),"Actual replacement Materials modal opened");}return true;}
    public boolean canAddInventoryItem(int id,int n){return policy!=11;}});
   open(a,o,cloth);make(a);ticks(p,cloth.ticks);boolean success=mode==6;
   check(amount(p,17468)==(success?1:0)&&amount(p,17448)==(success?0:1),"Hostile callback inventory authority "+mode);
   check(Math.abs(p.getSkills().getXp(Skills.CRAFTING)-xp-(success?cloth.xp:0))<.00001,"Hostile callback XP authority "+mode);
   if(mode==4)check(p.getActionManager().getAction() instanceof Native950DgRunecraftingAcceptance.Replacement,"Replacement action survives cancellation");
   if(mode==7)ticks(p,4);if(mode==8)p.getDialogueManager().finishDialogue();if(mode==9)o=World.getObjectWithType(source,source.getType());if(mode==10)source.setRotation((source.getRotation()+3)%4);if(mode==12)Native950InventionScreens.closeAll(p);
  }
  reset(a,o);give(a,cloth,2);for(int id:new int[]{17468,17151,61370,61391,61225})a.give(id,1);ticks(p,1);open(a,o,cloth);make(a);Native950Dungeoneering.exit(p,false);ticks(p,4);
  for(int id:new int[]{17448,17468,17151,61370,61391,61225})check(amount(p,id)==0,"Floor retirement purges actual Crafting item "+id);
  check(p.getVarsManager().getBitValue(3014)==0&&p.getVarsManager().getBitValue(3013)==0&&(p.getVarsManager().getValue(1107)&3)==3,"Floor leave clears default tools and preserves unrelated fields");
  check(!Native950DgCrafting.isDungeonItem(0),"No missing-ingredient sentinel is classified as a dungeon item");
  a.give(17468,1);a.give(17447,1);ticks(p,1);a.itemOption(a.slot(17468),1);ticks(p,1);check(!menu(p).isOpen(),"Outside-dungeon materials cannot open Crafting");a.clearInventory();
  f=Native950DgTasksAcceptance.start(a,1,0,0,Collections.singletonList(p));a.give(17468,1);a.give(17447,1);ticks(p,1);a.itemOption(a.slot(17468),1);ticks(p,1);check(!menu(p).isOpen(),"Low complexity refuses armour Crafting");Native950DgTasksAcceptance.leave(a);
  for(int floor:new int[]{12,24,36,48}){f=Native950DgTasksAcceptance.start(a,floor,1,0,Collections.singletonList(p));o=wheel(f);check(o!=null,"Actual themed spinning wheel at floor "+floor);reset(a,o);give(a,cloth,1);open(a,o,cloth);make(a);ticks(p,cloth.ticks);check(amount(p,17468)==1,"Actual themed spinning receipt "+floor);Native950DgTasksAcceptance.leave(a);}
  System.out.println("PASS Native950DgCraftingAcceptance: "+checks+" checks");
 }
}
