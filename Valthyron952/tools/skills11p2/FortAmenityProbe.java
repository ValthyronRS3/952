package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ObjectDefinitions;import com.rs.game.*;import java.nio.file.*;import java.util.*;
/** SKILLS11P2 construction: prints the fort amenity children's definitions and which existing handler claims them. Read-only. */
public final class FortAmenityProbe {
 public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
  int[][] rows={{125049,3280,3560},{125050,3283,3561},{125048,3277,3558},{125044,3277,3555},{125045,3277,3556},{125046,3277,3550},{125047,3279,3550},{125239,3283,3555},{125023,3299,3567},{124899,3322,3559},{125198,3316,3572},{125195,3317,3570},{125196,3317,3567},{125197,3314,3571},{125720,3290,3536},{125716,3290,3538},{125721,3290,3535},{125723,3280,3543},{127675,3294,3568},{125570,3354,3537},{125510,3355,3536},{125530,3369,3544},{125568,3337,3555},{125499,3347,3540},{124993,3297,3525}};
  for(int[] r:rows){WorldObject base=null;Region reg=World.getRegion(((r[1]>>6)<<8)|(r[2]>>6),true);for(int i=0;i<200&&reg.getLoadMapStage()!=2;i++)Thread.sleep(50);
   for(WorldObject o:reg.getAllObjects())if(o.getId()==r[0]&&o.getX()==r[1]&&o.getY()==r[2])base=o;
   ObjectDefinitions bd=ObjectDefinitions.getObjectDefinitions(r[0]);System.out.println("== "+r[0]+" at "+r[1]+","+r[2]+" found="+(base!=null)+" size="+bd.sizeX+"x"+bd.sizeY+" varbit="+bd.configFileId+" "+Arrays.toString(bd.transforms));
   Set<Integer> seen=new LinkedHashSet<>();for(int t:bd.transforms)if(t>0)seen.add(t);
   for(int c:seen){ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(c);WorldObject v=base==null?null:new WorldObject(c,base.getType(),base.getRotation(),base.getX(),base.getY(),base.getPlane());
    StringBuilder sb=new StringBuilder("   "+c+" "+d.name+" size="+d.sizeX+"x"+d.sizeY+" ops="+Arrays.toString(d.options)+" tr="+(d.transforms!=null));
    if(v!=null){for(int op=1;op<=5;op++){List<String> h=new ArrayList<>();
      try{if(Native950Smithing.accepts(v,op))h.add("smithing");}catch(Throwable e){h.add("smithing!"+e);}
      try{if(Native950Smelting.isFurnace(v))h.add("furnace");}catch(Throwable e){h.add("furnace!"+e);}
      try{if(Native950Invention.accepts(v,op))h.add("invention");}catch(Throwable e){h.add("inv!"+e);}
      try{if(Native950Archaeology.accepts(v,op))h.add("arch");}catch(Throwable e){h.add("arch!"+e);}
      try{if(Native950Cooking.isCookingObject(v))h.add("cooking");}catch(Throwable e){h.add("cook!"+e);}
      try{if(Native950Crafting.accepts(v,op))h.add("crafting");}catch(Throwable e){h.add("craft!"+e);}
      try{if(Native950Woodcutting.isTree(null,v))h.add("tree");}catch(Throwable e){h.add("tree!"+e.getClass().getSimpleName());}
      try{if(Native950Bankers.isBankObject(v))h.add("bankobj");}catch(Throwable e){h.add("bank!"+e);}
      try{if(Native950FairyRings.accepts(null,v,op))h.add("fairy");}catch(Throwable e){h.add("fairy!"+e.getClass().getSimpleName());}
      if(!h.isEmpty())sb.append(" op").append(op).append(h);}}
    System.out.println(sb);}}
  System.exit(0);}
}
