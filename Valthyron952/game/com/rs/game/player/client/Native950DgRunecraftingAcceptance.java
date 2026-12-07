package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.player.*;import com.rs.game.player.actions.Action;import com.rs.game.player.controllers.Controller;import java.util.*;import io.netty.buffer.*;
/** Real generated-floor altar, native dropdown/products/quantity and encrypted Make opcode101. */
public final class Native950DgRunecraftingAcceptance {
 static int checks;static void check(boolean b,String s){if(!b)throw new AssertionError(s);System.out.println("ok "+(++checks)+" "+s);}
 public static void main(String[] args){System.setProperty("dg.only","runecraft");Native950DgPass2Acceptance.main(args);}
 static void ticks(Player p,int n){Native950DgPass2Acceptance.safe(p,n);}
 static Native950ProductionMenu menu(Player p){return p.getInterfaceManager().getNative950ProductionMenu();}
 static void make(Native950BossSeamAcceptance.Client c){ByteBuf b=Unpooled.buffer(6);b.writeInt((1370<<16)|30);b.writeByte(255);b.writeByte(127);c.send(101,b);}
 static void select(Native950BossSeamAcceptance.Client c,int id){Native950ProductionMenu m=menu(c.player);Native950DgRunecrafting.Product r=Native950DgRunecrafting.product(id);
  if(m.currentCategoryId()!=r.category()){c.button(1371,28,1,-1,-1);c.button(1477,897,1,r.category()==6850?0:r.category()==5189?1:2,-1);}
  Native950ProductionUiCatalog.Category cat=Native950ProductionUiCatalog.byId(r.category());int row=-1;for(int i=0;i<cat.displayIds.length;i++)if(cat.displayIds[i]==id)row=i;
  c.button(1371,22,1,1+row*4,id);ticks(c.player,1);check(m.isNativeOpen()&&m.currentCategoryId()==r.category()&&m.selectedDisplayId()==id,"Actual authored native row "+id);
 }
 static WorldObject altar(Native950DgFloor f){for(Native950DgLayout.Room r:f.layout.rooms())if(r.start())for(int x=0;x<16;x++)for(int y=0;y<16;y++){WorldObject o=World.getObjectWithSlot(f.tile(r,x,y),2);if(o!=null&&Native950DgRunecrafting.altar(o.getId()))return o;}return null;}
 static void open(Native950BossSeamAcceptance.Client c,WorldObject o,int op){c.object(o,op,o.getId());ticks(c.player,1);check(menu(c.player).isNativeOpen(),"Actual altar option"+op+" opens native Make-X");check(c.player.getDialogueManager().getDialogue()==null,"No skill option dialogue substituted");}
 static void reset(Native950BossSeamAcceptance.Client c,WorldObject o){c.player.getActionManager().forceStop();menu(c.player).close();c.player.getControlerManager().removeControlerWithoutCheck();c.clearInventory();Native950DgTasksAcceptance.approach(c,o);c.player.getSkills().set(Skills.RUNECRAFTING,110);}
 static int amount(Player p,int id){return p.getInventory().getAmountOf(id);}
 static void run(Native950World w,Native950BossSeamAcceptance.Client a,Native950BossSeamAcceptance.Client b)throws Exception{
  Player p=a.player;Native950KingBlackDragonAcceptance.level(p,Skills.DIVINATION,99);Native950DgTasksAcceptance.clearTasks(p);Native950DgFloor f=Native950DgTasksAcceptance.start(a,1,1,0,Collections.singletonList(p));WorldObject o=altar(f);
  for(Native950DgRunecrafting.Product r:Native950DgRunecrafting.PRODUCTS){reset(a,o);int input=r.materials[0];a.give(input,r.rune()?7:1);ticks(p,1);double rc=p.getSkills().getXp(Skills.RUNECRAFTING),magic=p.getSkills().getXp(Skills.MAGIC);
   open(a,o,1);select(a,r.id);check(menu(p).maximumQuantity()==(r.rune()?2:1),"Material-bound actions "+r.id);make(a);
   if(r.firstTicks>1){ticks(p,r.firstTicks-1);check(amount(p,r.id)==0,"No early receipt "+r.id);}ticks(p,1);
   int multi=r.rune()?1+110/r.step:1;check(amount(p,r.id)==(r.rune()?5:1)*multi,"First exact output "+r.id);
   if(r.rune()){check(amount(p,input)==2,"Five essence consumed "+r.id);ticks(p,r.ticks);check(amount(p,r.id)==7*multi&&amount(p,input)==0,"Partial final essence batch "+r.id);}
   check(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-rc-r.xp*(r.rune()?7:1))<.00001,"Wiki per-essence/weapon XP "+r.id);
   check(Math.abs(p.getSkills().getXp(Skills.MAGIC)-magic-(r.rune()?0:r.xp))<.00001,"Weapon equal Magic XP "+r.id);check(!p.getActionManager().hasSkillWorking(),"Quantity exhausts action "+r.id);
  }
  check(Native950DgTasks.done(p,583)&&Native950DgTasks.done(p,589),"Two actual altar achievements earned");
  for(int id:new int[]{27707,27957,27709,27959}){Native950DgRunecrafting.Product r=Native950DgRunecrafting.product(id);reset(a,o);a.give(r.materials[0],2);ticks(p,1);open(a,o,3);select(a,id);make(a);ticks(p,1);check(amount(p,id)==1,"Published one-tick first weapon "+id);ticks(p,7);check(amount(p,id)==1,"No early repeated weapon "+id);ticks(p,1);check(amount(p,id)==2,"Published eight-tick repeated weapon "+id);}
  check(p.getVarsManager().getBitValue(20514)==1&&p.getVarsManager().getBitValue(20520)==1,"Native achievement fields reflect actual altar receipts");
  Native950Save saved=Native950Skilling.containers(p).saveSnapshot("dg-p2-a",3217,3258,0).withSkillProgress(Native950SkillProgress.capture(p));java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
  Native950Save restored=(Native950Save)decode.invoke(null,Native950SaveStore.encode(saved),"dg-p2-a");check(saved.changedSections(restored).isEmpty(),"Character codec preserves earned altar tasks");
  byte[] restoredTasks=restored.skillProgress().features().get(Native950DgTasks.TAG);check(Native950DgTasks.validSaved(restoredTasks)&&Native950DgTasks.value(restoredTasks,583-Native950DgTasks.FIRST)==1&&Native950DgTasks.value(restoredTasks,589-Native950DgTasks.FIRST)==1,"Actual saved feature213 contains both earned altar tasks");
  for(Native950DgRunecrafting.Product r:Native950DgRunecrafting.PRODUCTS){check(Native950DaemonheimResources.isDungeonItem(r.id),"Product cannot escape dungeon purge "+r.id);for(int n:r.materials)check(Native950DaemonheimResources.isDungeonItem(n),"Material cannot escape dungeon purge "+n);}
  reset(a,o);a.give(17776,260);ticks(p,1);open(a,o,2);select(a,17780);check(menu(p).maximumQuantity()==50,"Fifty action native cap");make(a);ticks(p,100);check(amount(p,17776)==10&&amount(p,17780)==2750,"Fifty actions consume250 essence, not500");make(a);ticks(p,3);check(amount(p,17776)==10,"Stale Make cannot duplicate");
  reset(a,o);a.give(27701,1);ticks(p,1);open(a,o,3);select(a,27707);make(a);ticks(p,7);check(amount(p,27701)==0&&amount(p,27707)==1,"Higher-tier wand is accepted by pinned alternative ingredient struct");
  reset(a,o);a.give(27695,1);ticks(p,1);a.itemOnObject(27695,o);ticks(p,1);check(menu(p).isNativeOpen()&&menu(p).selectedDisplayId()==27707,"Actual wand-on-altar native route");make(a);ticks(p,7);check(amount(p,27707)==1,"Wand-on-altar produces catalytic wand");
  reset(a,o);a.give(17776,5);p.getSkills().set(Skills.RUNECRAFTING,53);ticks(p,1);open(a,o,2);select(a,17792);check(menu(p).maximumQuantity()==0,"Level53 law recipe refused");make(a);ticks(p,3);check(amount(p,17776)==5&&amount(p,17792)==0,"Refused Make consumes nothing");p.getSkills().set(Skills.RUNECRAFTING,54);menu(p).close();open(a,o,2);select(a,17792);make(a);ticks(p,2);check(amount(p,17792)==5,"Boosted54 law recipe succeeds");
  reset(a,o);a.give(17776,5);ticks(p,1);open(a,o,2);select(a,17792);p.getInventory().items.set(p.getInventory().items.lookupSlot(17776),new Item(17776,5));make(a);ticks(p,4);check(amount(p,17792)==0&&amount(p,17776)==5,"Same-ID replacement retires menu receipt");
  reset(a,o);a.give(17776,5);for(int i=0;i<27;i++)a.give(17468,1);ticks(p,1);check(p.getInventory().getFreeSlots()==0,"Full backpack verified with nonstackable cloth");open(a,o,2);select(a,17792);make(a);ticks(p,2);check(amount(p,17792)==10&&amount(p,17468)==27,"Last essence stack frees slot in full inventory");
  for(int mode=0;mode<11;mode++){reset(a,o);Native950DgTasksAcceptance.clearTasks(p);a.give(17776,5);ticks(p,1);final int policy=mode;final WorldObject source=o;
   p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(id!=17776)return true;
    if(policy==0)return false;if(policy==1)player.setLocation(new WorldTile(player).transform(1,0,0));if(policy==2)player.getInventory().items.set(player.getInventory().items.lookupSlot(17776),new Item(17776,5));
    if(policy==3)player.getSkills().set(Skills.RUNECRAFTING,53);if(policy==4)World.spawnObject(new WorldObject(source.getId(),source.getType(),source.getRotation(),source));
    if(policy==5)player.getActionManager().setAction(new Replacement());if(policy==6)player.getControlerManager().removeControlerWithoutCheck();
    if(policy==7)player.getActionManager().getAction().processWithDelay(player);if(policy==8)source.setRotation((source.getRotation()+1)%4);if(policy==9){byte[] future=Native950DgTasks.bytes(player).clone();future[0]=99;Native950FeatureState.put(player,Native950DgTasks.TAG,future);}if(policy==10){Native950InventionInfoUi.openMaterials(player);check(Native950InventionScreens.isOpen(player,1709),"Actual replacement native modal opened");}return true;}});
   double before=p.getSkills().getXp(Skills.RUNECRAFTING);open(a,o,2);select(a,17792);make(a);ticks(p,2);
   check(amount(p,17792)==(mode==7?10:0)&&amount(p,17776)==(mode==7?0:5),"Inventory callback custody "+mode);
   check(Native950DgTasks.done(p,583)==(mode==7)&&Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-before-(mode==7?.9:0))<.00001,"XP and achievement custody "+mode);
   if(mode==5)check(p.getActionManager().getAction() instanceof Replacement,"Callback replacement action retained");
   if(mode==4)o=World.getObjectWithType(source,source.getType());if(mode==8)source.setRotation((source.getRotation()+3)%4);if(mode==10)Native950InventionScreens.closeAll(p);
  }
  reset(a,o);Native950DgTasksAcceptance.clearTasks(p);a.give(17776,5);a.give(61414,5);a.give(61418,5);a.give(61419,5);a.give(61420,5);a.give(61421,5);ticks(p,1);open(a,o,2);select(a,17792);make(a);Native950Dungeoneering.exit(p,false);ticks(p,4);check(amount(p,17792)==0,"Leaving floor cancels pending receipt");
  for(int n:new int[]{61414,61418,61419,61420,61421})check(amount(p,n)==0,"Actual floor retirement purges modern dungeon material/product "+n);
  f=Native950DgTasksAcceptance.start(a,1,0,0,Collections.singletonList(p));check(altar(f)==null,"Actual low-complexity template has no functioning altar");check(!menu(p).isOpen(),"Retired high-floor menu is unavailable on low complexity");Native950DgTasksAcceptance.leave(a);
  Native950PofArcaneRunesAcceptance.run(a);
  System.out.println("PASS Native950DgRunecraftingAcceptance: "+checks+" checks");
 }
 static final class Replacement extends Action {public boolean start(Player p){return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 0;}public void stop(Player p){}}
}
