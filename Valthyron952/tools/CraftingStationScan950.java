package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Lists the real 950 scene's Crafting stations and tanner NPC spawns near the named regions. */
public class CraftingStationScan950 {
    public static void main(String[] a)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        final int[] centres={3217,3258, 3272,3188, 3188,3407, 3087,3410, 2933,3286, 3031,3294};
        Native950World.getInstance().execute(()->{
            for(int c=0;c<centres.length;c+=2){
                int cx=centres[c],cy=centres[c+1];
                System.out.println("--- around "+cx+","+cy+" ---");
                Set<Integer> regions=new LinkedHashSet<>();
                for(int dx=-40;dx<=40;dx+=32)for(int dy=-40;dy<=40;dy+=32)
                    regions.add((((cx+dx)>>6)<<8)+((cy+dy)>>6));
                for(int region:regions){
                    Region r=World.getRegion(region,true);
                    List<WorldObject> objects=r.getAllObjects();
                    if(objects==null)continue;
                    for(WorldObject o:objects){
                        if(!Native950Crafting.isStation(o))continue;
                        System.out.println("  station "+o.getId()+" '"+o.getDefinitions().name+"' "+Arrays.toString(o.getDefinitions().options)
                            +" at "+o.getX()+","+o.getY()+","+o.getPlane()+" type="+o.getType()+" rot="+o.getRotation());
                    }
                }
            }
            // A free tile that keeps every Crafting Guild station within a short walk.
            for(int y=3286;y>=3272;y--){
                StringBuilder row=new StringBuilder("y="+y+" ");
                for(int x=2926;x<=2942;x++)row.append(World.isFloorFree(0,x,y,1)?'.':'#');
                System.out.println(row);
            }
            return null;
        }).get(600,TimeUnit.SECONDS);
        System.exit(0);
    }
}
