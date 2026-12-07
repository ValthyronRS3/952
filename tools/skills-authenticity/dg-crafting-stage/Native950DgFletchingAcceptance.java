package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.player.*;import com.rs.game.player.actions.Action;import com.rs.game.player.controllers.Controller;import java.util.*;

/** Real generated dungeon, native inventory/item-on-item, dropdown, quantity and encrypted Make101. */
public final class Native950DgFletchingAcceptance {
 static int checks;static void check(boolean b,String s){if(!b)throw new AssertionError(s);System.out.println("ok "+(++checks)+" "+s);}
 public static void main(String[] args){System.setProperty("dg.only","fletching");Native950DgPass2Acceptance.main(args);}
 static void ticks(Player p,int n){Native950DgPass2Acceptance.safe(p,n);}
 static Native950ProductionMenu menu(Player p){return p.getInterfaceManager().getNative950ProductionMenu();}
 static int amount(Player p,int id){return p.getInventory().getAmountOf(id);}
 static void make(Native950BossSeamAcceptance.Client c){Native950DgRunecraftingAcceptance.make(c);}
 static void reset(Native950BossSeamAcceptance.Client c){c.player.getActionManager().forceStop();menu(c.player).close();c.player.getControlerManager().removeControlerWithoutCheck();c.clearInventory();c.player.getSkills().set(Skills.FLETCHING,110);ticks(c.player,1);}
 static void select(Native950BossSeamAcceptance.Client c,Native950DgFletching.Product r){
  if(menu(c.player).currentCategoryId()!=r.category){c.button(1371,28,1,-1,-1);c.button(1477,897,1,r.category-(r.branch()?6881:6891),-1);}
  int row=-1;int[] ids=Native950ProductionUiCatalog.byId(r.category).displayIds;for(int i=0;i<ids.length;i++)if(ids[i]==r.display)row=i;
  c.button(1371,22,1,1+row*4,r.display);ticks(c.player,1);check(menu(c.player).isNativeOpen()&&menu(c.player).selectedDisplayId()==r.display,"Native authored product "+r.display);
 }
 static void open(Native950BossSeamAcceptance.Client c,Native950DgFletching.Product r){
  if(r.branch())c.itemOption(c.slot(r.input),1);else c.itemOnItem(r.input,r.second);
  ticks(c.player,1);check(menu(c.player).isNativeOpen(),"Actual inventory route opens original Make-X "+r.display);
  check(c.player.getDialogueManager().getDialogue()==null,"No dialogue substitute "+r.display);select(c,r);
 }
 static void give(Native950BossSeamAcceptance.Client c,Native950DgFletching.Product r,int n){c.give(r.input,n);if(r.second>0)c.give(r.second,n);ticks(c.player,1);}
 static void run(Native950World w,Native950BossSeamAcceptance.Client a,Native950BossSeamAcceptance.Client b)throws Exception{
  Player p=a.player;Native950KingBlackDragonAcceptance.level(p,Skills.DIVINATION,99);p.getVarsManager().sendVar(1107,3);Native950DgFloor f=Native950DgTasksAcceptance.start(a,1,1,0,Collections.singletonList(p));
  check(p.getVarsManager().getBitValue(3013)==1&&(p.getVarsManager().getValue(1107)&3)==3,"Floor bootstrap projects default knife and preserves sibling bits");
  check(!p.getInventory().containsItem(17754,1),"Default knife requires no backpack item");
  for(Native950DgFletching.Product r:Native950DgFletching.PRODUCTS){
   reset(a);int n=r.arrows()?17:2;give(a,r,n);double xp=p.getSkills().getXp(Skills.FLETCHING);open(a,r);
   check(menu(p).maximumQuantity()==2,"Material-bound batch count "+r.display);make(a);
   if(r.first>1){ticks(p,r.first-1);check(amount(p,r.id)==0,"No early first receipt "+r.display);}ticks(p,1);
   int initial=r.arrows()?15:r.amount;check(amount(p,r.id)==initial,"Correct first quantity "+r.display);
   ticks(p,r.ticks-1);check(amount(p,r.id)==initial,"No early second receipt "+r.display);ticks(p,1);
   check(amount(p,r.id)==(r.arrows()?17:2*r.amount)&&amount(p,r.input)==0,"Exact repeated and partial quantity "+r.display);
   check(Math.abs(p.getSkills().getXp(Skills.FLETCHING)-xp-(r.arrows()?r.xp*17/15:r.xp*2))<.00001,"Exact Wiki XP "+r.display);
   check(!p.getActionManager().hasSkillWorking(),"Action finishes "+r.display);
   if(r.display!=r.id)check(amount(p,r.display)==0,"Shaft proxy never enters inventory "+r.display);
   reset(a);give(a,r,r.arrows()?15:1);open(a,r);make(a);
   if(r.single>1){ticks(p,r.single-1);check(amount(p,r.id)==0,"No early single receipt "+r.display);}ticks(p,1);
   check(amount(p,r.id)==(r.arrows()?15:r.amount),"Single-item timing differs from first where published "+r.display);
  }
  Native950DgFletching.Product shafts=Native950DgFletching.product(17742),bow=Native950DgFletching.product(17702),arrow=Native950DgFletching.product(16427);
  reset(a);give(a,shafts,1);a.give(17754,1);ticks(p,1);a.itemOnItem(17754,17682);ticks(p,1);check(menu(p).isNativeOpen(),"Actual knife-on-branch opens native grid");select(a,bow);make(a);ticks(p,1);check(amount(p,17702)==1&&amount(p,17754)==1,"Knife is retained after branch fletching");
  reset(a);a.give(17682,1);a.give(17700,1);ticks(p,1);open(a,shafts);Native950DgFletching.Product grave=Native950DgFletching.product(25990);select(a,grave);make(a);ticks(p,1);check(amount(p,17742)==65&&amount(p,17682)==1,"Native wood dropdown retains exact shaft material alias");
  reset(a);give(a,arrow,901);open(a,arrow);check(menu(p).maximumQuantity()==60,"Sixty batch cap");make(a);ticks(p,120);check(amount(p,16427)==900&&amount(p,17747)==1&&amount(p,17885)==1,"Sixty exact arrow sets");make(a);ticks(p,3);check(amount(p,16427)==900,"Stale make cannot produce again");
  reset(a);give(a,bow,2);open(a,bow);a.button(1371,20,1,0,-1);ticks(p,1);check(menu(p).selectedQuantity()==1,"Native quantity one");make(a);ticks(p,1);check(amount(p,17702)==1&&amount(p,17682)==1,"Selected single uses one-tick timing despite two available");
  reset(a);give(a,bow,1);open(a,bow);p.getInventory().items.set(a.slot(17682),new Item(17682,1));make(a);ticks(p,8);check(amount(p,17702)==0&&amount(p,17682)==1,"Same-ID menu source replacement refused");
  Native950DgFletching.Product end=Native950DgFletching.product(16472);reset(a);give(a,end,15);p.getSkills().set(Skills.FLETCHING,98);open(a,end);check(menu(p).maximumQuantity()==0,"Level98 cannot make level99 arrows");make(a);ticks(p,3);check(amount(p,end.id)==0,"Underlevel native Make consumes nothing");
  p.getSkills().set(Skills.FLETCHING,99);open(a,end);make(a);ticks(p,end.single);check(amount(p,end.id)==15,"Boosted99 Fletching succeeds");
  reset(a);give(a,shafts,1);for(int i=0;i<27;i++)a.give(17468,1);ticks(p,1);check(p.getInventory().getFreeSlots()==0,"Full backpack verified with nonstackable cloth");open(a,shafts);make(a);ticks(p,1);check(amount(p,17742)==15&&amount(p,17468)==27,"Consumed branch frees full backpack slot");
  for(int mode=0;mode<10;mode++){
   reset(a);give(a,bow,1);final int policy=mode;double before=p.getSkills().getXp(Skills.FLETCHING);
   p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(id!=17682)return true;
    if(policy==0)return false;if(policy==1)player.setLocation(new WorldTile(player).transform(1,0,0));
    if(policy==2)player.getInventory().items.set(player.getInventory().items.lookupSlot(id),new Item(id,1));
    if(policy==3)player.getSkills().set(Skills.FLETCHING,0);if(policy==4)player.getActionManager().setAction(new Native950DgRunecraftingAcceptance.Replacement());
    if(policy==5)player.getControlerManager().removeControlerWithoutCheck();if(policy==6)player.getActionManager().getAction().processWithDelay(player);
    if(policy==7)player.lock(2);if(policy==8)Native950PofDialogue.open(player,Native950PofDialogue.textPage("Changed context"));if(policy==9){Native950InventionInfoUi.openMaterials(player);check(Native950InventionScreens.isOpen(player,1709),"Actual replacement native modal opened");}return true;}});
   open(a,bow);make(a);ticks(p,1);check(amount(p,bow.id)==(mode==6?1:0)&&amount(p,bow.input)==(mode==6?0:1),"Hostile callback input/output custody "+mode);
   check(Math.abs(p.getSkills().getXp(Skills.FLETCHING)-before-(mode==6?bow.xp:0))<.00001,"Hostile callback XP custody "+mode);
   if(mode==4)check(p.getActionManager().getAction() instanceof Native950DgRunecraftingAcceptance.Replacement,"Callback replacement action survives");
   if(mode==7)ticks(p,3);if(mode==8)p.getDialogueManager().finishDialogue();if(mode==9)Native950InventionScreens.closeAll(p);
  }
  reset(a);give(a,bow,2);for(int id:new int[]{17742,17747,17722,17756,17754})a.give(id,1);ticks(p,1);open(a,bow);make(a);Native950Dungeoneering.exit(p,false);ticks(p,8);check(amount(p,bow.id)==0,"Leaving dungeon retires pending recipe");
  for(int id:new int[]{17742,17747,17722,17756,17754})check(amount(p,id)==0,"Actual floor exit purges Fletching material/product "+id);
  check(p.getVarsManager().getBitValue(3013)==0&&(p.getVarsManager().getValue(1107)&3)==3,"Floor leave clears knife projection without changing sibling bits");
  for(Native950DgFletching.Product r:Native950DgFletching.PRODUCTS)check(Native950DaemonheimResources.isDungeonItem(r.id)&&Native950DaemonheimResources.isDungeonItem(r.input)&&(r.second==0||Native950DaemonheimResources.isDungeonItem(r.second)),"All outputs/materials are purge-owned "+r.display);
  a.give(17682,1);ticks(p,1);a.itemOption(a.slot(17682),1);ticks(p,1);check(!menu(p).isOpen(),"Outside-dungeon branch cannot open production");a.clearInventory();
  f=Native950DgTasksAcceptance.start(a,1,0,0,Collections.singletonList(p));a.give(17682,1);ticks(p,1);a.itemOption(a.slot(17682),1);ticks(p,1);check(!menu(p).isOpen(),"Low complexity refuses Fletching");Native950DgTasksAcceptance.leave(a);
  System.out.println("PASS Native950DgFletchingAcceptance: "+checks+" checks");
 }
}
