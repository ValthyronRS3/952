package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.TimeUnit;
public final class Native950FletchingUiAudit {
 public static void main(String[] args)throws Exception {
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   for(int id:new int[]{1511,1521,1519,1517,1515,1513,29556,58250}) {
    f.clear();f.level(Skills.FLETCHING,110);f.give(946,1);f.give(id,20);f.run(2);f.button(id,1);
    Native950ProductionMenu menu=f.menu();System.out.println("LOG "+id+" native="+menu.isNativeOpen()+" category="+menu.currentCategoryId());
    Field field=Native950ProductionMenu.class.getDeclaredField("choices");field.setAccessible(true);
    for(Object value:(List<?>)field.get(menu)) {
     Native950ProductionMenu.Choice c=(Native950ProductionMenu.Choice)value;Native950Production.Recipe r=c.recipe();if(r==null){System.out.println("NONRECIPE "+c.label);continue;}
     System.out.print("  "+r.skill+" "+r.label+" => "+r.produced()[0].getId()+" cats:");
     for(Native950ProductionUiCatalog.Category cat:Native950ProductionUiCatalog.forProduct(r.produced()[0].getId()))System.out.print(" "+cat.id+"/"+cat.rootId+"/"+cat.namesId);
     System.out.println();
    }
   }
  }return null;}).get(180,TimeUnit.SECONDS);
 }
}
