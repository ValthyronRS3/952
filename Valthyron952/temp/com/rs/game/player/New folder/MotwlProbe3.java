package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import com.rs.game.*;import java.lang.reflect.Field;import java.nio.file.Paths;import java.util.*;
public class MotwlProbe3 {
  static Object field(Object o,String n){try{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}catch(Exception e){return null;}}
  static void item(int id){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println("item "+id+" \""+d.getName()+"\" inv="+Arrays.toString((String[])field(d,"inventoryOptions"))+" p58="+d.getCSOpcode(58)+" p124="+d.getCSOpcode(124,-1)+" p4242="+d.getCSOpcode(4242,-1));}
  static void npc(int id){NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);Object opts=field(d,"options"); if(opts==null)opts=field(d,"actions");System.out.println("npc "+id+" \""+d.getName()+"\" opts="+Arrays.deepToString(opts instanceof Object[]?(Object[])opts:new Object[]{opts}));}
  static void snowFloor(int x1,int y1,int x2,int y2,int p){
    int snow=0; Set<Integer> ids=new TreeSet<>();
    for(int x=x1;x<=x2;x++)for(int y=y1;y<=y2;y++){
      Region r=World.getRegion(new WorldTile(x,y,p).getRegionId(),true);
      for(int s=0;s<4;s++){WorldObject o=r.getObjectWithSlot(p,x&63,y&63,s); if(o==null)continue;
        ids.add(o.getId()); if(o.getId()==41579||o.getId()==41580)snow++;}
    }
    System.out.println("snowTiles="+snow+" sampleIds="+ids.stream().limit(40).toList());
  }
  public static void main(String[]a)throws Exception{
    Cache.initFlatReadOnly(Paths.get(a[0]));
    npc(16175); npc(7969); npc(8536); npc(8537); npc(8538); npc(8541); npc(6739);
    npc(8515); npc(8516); npc(8866);
    for(int id:new int[]{14597,14598}) item(id);
    for(int id=14590;id<=14630;id++){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id); if(d!=null&&d.getName()!=null&&!d.getName().equals("null")&&(d.getName().toLowerCase().contains("lamp")||d.getName().toLowerCase().contains("stone")||d.getName().toLowerCase().contains("root")||d.getName().toLowerCase().contains("yeti"))) item(id);}
    for(int id=11130;id<=11150;id++){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id); if(d!=null&&d.getName()!=null&&d.getName().toLowerCase().contains("lamp")) item(id);}
    for(int id=19770;id<=19790;id++){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id); if(d!=null&&d.getName()!=null&&d.getName().toLowerCase().contains("lamp")) item(id);}
    // scan antique lamps by name
    System.out.println("--- antique lamp scan ---");
    for(int id=0;id<50000;id++){try{ItemDefinitions d=ItemDefinitions.getItemDefinitions(id); if(d==null||d.getName()==null)continue; String n=d.getName(); if(n.equals("Antique lamp")||n.equals("500 XP lamp")){int xp=d.getCSOpcode(58); if(xp==5000||xp==500) item(id);}}catch(Exception e){}}
    System.out.println("--- ice floor interior ---");
    snowFloor(1984,5696,2045,5737,0);
    System.out.println("--- overworld ---");
    snowFloor(2065,5780,2105,5815,0);
    // dump key objects with options
    for(int id:new int[]{41664,41665,41667,41668,41669,41670,41671,41672,41673,41674,41675,41676,41677,41679,41681,41683,41684,41579,41580}){
      ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
      System.out.println("obj "+id+" \""+d.name+"\" opts="+Arrays.toString(d.options)+" size="+d.sizeX+"x"+d.sizeY);
    }
  }
}
