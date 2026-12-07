package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.TimeUnit;
public final class Native950FletchingNativeSelectionAcceptance {
 private static int checks;
 public static void main(String[] args)throws Exception {
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS: native Fletching selection "+checks+" checks");
 }
 private static void run(Native950ProductionUiAcceptance.Fixture f)throws Exception {
  f.level(Skills.FLETCHING,110);f.level(Skills.CRAFTING,99);f.level(Skills.FIREMAKING,99);
  int[] logs={1511,1521,1519,1517,1515,1513,29556,58250},categories={6947,6949,6950,6952,6954,6955,7994,6533};
  for(int i=0;i<logs.length;i++){
   f.clear();f.give(946,1);f.give(logs[i],5);f.run(2);f.button(logs[i],1);Native950FletchingLogCardsAcceptance.knife(f); // SKILLS15 fletching: a log's Craft opens the retail Choose a tool first (wiki Fire/Bonfire); the Knife card leads to the grid
   check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==categories[i],"Craft log "+logs[i]+" reaches its genuine native wood grid through the chooser's Knife card");
   f.response(1188,8);check(f.menu().isNativeOpen(),"Obsolete chat choice cannot submit native Craft");
  }
  f.clear();f.give(946,1);f.give(1511,5);f.run(2);f.button(1511,1);Native950FletchingLogCardsAcceptance.knife(f);select(f,50);f.nativeButton(1371,20,1,-1);f.response(1370,30);f.run(15);
  check(f.amount(50)==2&&f.amount(1511)==3,"Craft window creates exactly requested shortbows");
  f.clear();f.give(946,1);f.give(1511,6);f.run(2);f.button(1511,1);Native950FletchingLogCardsAcceptance.knife(f);int incense=group(f.menu(),3531);
  f.nativeButton(1371,14,-1,-1);check(f.menu().isToolSelectionOpen()&&!f.menu().isNativeOpen(),"Native Change Selected Tool opens1179");
  f.response(1370,30);check(f.amount(1511)==6&&f.menu().isToolSelectionOpen(),"Stale Make cannot submit from tool chooser");
  f.nativeButton(1179,12+5*incense,-1,-1);check(f.menu().isToolSelectionOpen(),"Tool card requires its actual pause response");
  f.response(1179,13+5*incense);check(f.menu().isToolSelectionOpen(),"Forged tool component ignored");
  f.response(1179,12+5*incense);check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==3531,"Incense remains reachable on actual native category");
  select(f,47685);f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(12);check(f.amount(47685)==1&&f.amount(1511)==4,"Native incense uses original Firemaking transaction");
  f.clear();f.give(946,1);f.give(1733,1);f.give(1734,10);f.give(3224,4);f.give(1511,2);f.run(2);f.button(1511,1);Native950FletchingLogCardsAcceptance.knife(f);
  int wizard=group(f.menu(),13219);f.nativeButton(1371,14,-1,-1);f.response(1179,12+5*wizard);
  check(f.menu().isNativeOpen(),"Wand recipe retained through genuine native tool selection");select(f,25646);f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(15);
  check(f.amount(25646)==1&&f.amount(1511)==1,"Native wand retains Crafting callback and log input");
  f.clear();f.give(946,1);f.give(1513,5);f.run(2);f.button(1513,1);Native950FletchingLogCardsAcceptance.knife(f);int croesus=group(f.menu(),16549);f.nativeButton(1371,14,-1,-1);f.response(1179,12+5*croesus);
  check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==16549,"Fyrtorch stays available in its native Croesus category");select(f,52246);check(f.menu().maximumQuantity()==0,"Missing fyrtorch materials produce zero allowed quantity");f.response(1370,30);check(f.menu().isNativeOpen()&&f.amount(52246)==0,"Missing materials cannot manufacture from native card");
  f.nativeButton(1371,14,-1,-1);f.nativeButton(1179,100,-1,-1);check(!f.menu().isOpen()&&!f.menu().isToolSelectionOpen(),"Native tool chooser Close relinquishes all ownership");f.response(1179,12);check(!f.menu().isOpen(),"Stale tool response cannot reopen cancelled session");
  f.clear();f.give(946,1);f.give(1511,3);f.run(2);f.button(1511,1);Native950FletchingLogCardsAcceptance.knife(f);f.nativeButton(1371,14,-1,-1);f.input.walking();f.response(1179,12);check(!f.menu().isOpen(),"Movement cancels native tool selector");
  WorldObject bench=f.station(131892);
  for(int option=1;option<=4;option++){
   f.clear();f.give(946,1);f.give(1511,4);f.give(58064,1);f.give(58250,8);f.give(52,60);f.give(314,60);f.give(50,1);f.give(1777,1);f.run(2);f.object(bench,option);f.run(3);
   check(f.menu().isNativeOpen(),"Workbench option "+option+" opens native production rather than chat");
  }
 }
 private static int group(Native950ProductionMenu m,int cat)throws Exception {
  Field gf=m.getClass().getDeclaredField("groups");gf.setAccessible(true);List<?> groups=(List<?>)gf.get(m);
  int offset=0;try{Field cf=m.getClass().getDeclaredField("cards");cf.setAccessible(true);for(Object card:(List<?>)cf.get(m)){Field ff=card.getClass().getDeclaredField("first");ff.setAccessible(true);if(ff.getBoolean(card))offset++;}}catch(NoSuchFieldException none){} // SKILLS15 fletching: cards flagged first (Tinderbox) precede the production pages in the chooser
  for(int i=0;i<groups.size();i++){Object g=groups.get(i);Field c=g.getClass().getDeclaredField("category");c.setAccessible(true);if(((Native950ProductionUiCatalog.Category)c.get(g)).id==cat)return offset+i;}
  throw new AssertionError("No native group for "+cat);
 }
 private static void select(Native950ProductionUiAcceptance.Fixture f,int output){Native950ProductionUiCatalog.Category c=Native950ProductionUiCatalog.byId(f.menu().currentCategoryId());for(int i=0;i<c.displayIds.length;i++)if(Native950ProductionUiCatalog.outputId(c.displayIds[i])==output){f.nativeButton(1371,22,1+4*i,c.displayIds[i]);check(Native950ProductionUiCatalog.outputId(f.menu().selectedDisplayId())==output,"Selected output "+output);return;}throw new AssertionError("Category lacks "+output);}
 private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
}
