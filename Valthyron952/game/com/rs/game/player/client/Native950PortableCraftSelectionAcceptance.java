package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.WorldObject;import com.rs.game.item.Item;import com.rs.game.player.Skills;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
/** Real encrypted left-click portable crafting and preserved explicit specialty selection. */
public final class Native950PortableCraftSelectionAcceptance {
 private static int checks;
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(120,TimeUnit.SECONDS);System.out.println("PASS: portable Craft native selection "+checks+" checks");}
 private static void run(Native950ProductionUiAcceptance.Fixture f)throws Exception{
  f.level(Skills.CRAFTING,110);WorldObject portable=f.station(106594);java.util.function.IntSupplier old=Native950PortableCrafter.rolls;Native950PortableCrafter.rolls=()->100;
  try{
   int[][] cases={{1741,1059,6991},{1745,1065,6993},{1775,1919,6977}};
   for(int[] row:cases){f.clear();f.give(row[0],4);f.give(1733,1);f.give(1734,5);f.give(1785,1);f.run(2);Native950Production.Recipe r=find(row[1]);double xp=f.xp(Skills.CRAFTING);f.object(portable,1);f.run(2);
    check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==row[2],"Actual Craft opens exact native material category "+row[0]);
    for(Native950ProductionMenu.Choice choice:choices(f))check(choice.recipe()!=null&&choice.recipe().consumed()[0].getId()==row[0],"Common thread does not add another material family");
    select(f,row[1]);check(f.menu().maximumQuantity()==4,"Native quantity uses primary materials");f.response(1188,8);check(f.menu().isNativeOpen(),"Obsolete chat answer cannot craft native selection");
    f.nativeButton(1371,20,1,-1);f.response(1370,30);f.run(20);check(f.amount(row[1])==2&&f.amount(row[0])==2,"Exact selected quantity and material conservation");
    check(Math.abs(f.xp(Skills.CRAFTING)-xp-2*r.xp*1.1)<0.001,"Portable bonus applied once to actual recipe");
    check(f.amount(1733)==1&&f.amount(1785)==1,"Tools retained");
   }
   f.clear();f.give(1741,2);f.give(1733,1);f.give(1734,3);f.run(2);f.object(portable,1);f.run(2);select(f,1059);f.input.walking();f.response(1370,30);f.run(20);check(f.amount(1741)==2&&f.amount(1059)==0,"Walking retires portable native selection");
   f.object(portable,1);f.run(2);select(f,1059);f.player.getInventory().items.set(f.slot(1741),null);f.player.getInventory().items.set(f.slot(1741),null);f.response(1370,30);f.run(20);check(f.amount(1059)==0,"Missing primary refuses stale Make");
   f.clear();f.give(1733,1);f.give(1734,5);f.run(2);f.object(portable,1);f.run(2);check(!f.menu().isOpen(),"Needle and thread alone do not summon unrelated specialty recipes");
   f.clear();f.give(22452,1);f.give(22451,500);f.give(1734,1);f.give(1733,1);f.run(2);double xp=f.xp(Skills.CRAFTING);f.useObject(22452,f.slot(22452),1473<<16|5,portable);f.run(2);
   check(f.menu().isOpen(),"Explicit mycelium-on-crafter remains available");List<Native950ProductionMenu.Choice> specialty=choices(f);int index=-1;for(int n=0;n<specialty.size();n++)if(specialty.get(n).recipe()!=null&&specialty.get(n).recipe().produced()[0].getId()==22482)index=n;
   check(index>=0,"Explicit specialty retains actual Ganodermic recipe");f.choose(index);f.choose(0);f.run(20);check(f.amount(22482)==1&&f.amount(22452)==0&&f.amount(22451)==0,"Specialty still completes exact output/materials");check(Math.abs(f.xp(Skills.CRAFTING)-xp-110)<0.001,"Specialty portable bonus remains unchanged");
  }finally{Native950PortableCrafter.rolls=old;}
 }
 private static Native950Production.Recipe find(int product){for(Native950Production.Recipe r:Native950Crafting.recipes())if(r.produced()[0].getId()==product)return r;throw new AssertionError("Missing recipe "+product);}
 @SuppressWarnings("unchecked") private static List<Native950ProductionMenu.Choice> choices(Native950ProductionUiAcceptance.Fixture f)throws Exception{java.lang.reflect.Field field=Native950ProductionMenu.class.getDeclaredField("choices");field.setAccessible(true);return (List<Native950ProductionMenu.Choice>)field.get(f.menu());}
 private static void select(Native950ProductionUiAcceptance.Fixture f,int product){Native950ProductionUiCatalog.Category c=Native950ProductionUiCatalog.byId(f.menu().currentCategoryId());for(int n=0;n<c.displayIds.length;n++)if(Native950ProductionUiCatalog.outputId(c.displayIds[n])==product){f.nativeButton(1371,22,1+4*n,c.displayIds[n]);check(Native950ProductionUiCatalog.outputId(f.menu().selectedDisplayId())==product,"Native card selected");return;}throw new AssertionError("Missing card "+product);}
 private static void check(boolean v,String text){checks++;if(!v)throw new AssertionError(text);}
}
