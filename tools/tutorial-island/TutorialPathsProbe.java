package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.route.*;import java.nio.file.*;import java.util.concurrent.*;
public final class TutorialPathsProbe{
 public static void main(String[]args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{
  for(int r:new int[]{15170,15426,14659}){World.getRegion(r,true);Native950TutorialIsland.populateRegion(r);}
  int[][] rows={{3803,4259,25274},{3792,4244,25275},{3775,4242,25276},{3671,4326,25277},{3679,4310,25278},{3690,4317,25282},{3814,4278,25279},{3835,4276,25280},{3826,4253,25281}};
  for(int[]r:rows){NPC target=null;for(NPC n:World.getNPCs())if(n!=null&&n.getId()==r[2]&&Native950TutorialIsland.onIsland(n)){target=n;break;}
   int route=RouteFinder.findRoute(0,r[0],r[1],0,1,Native950NpcReach.strategy(target),false);if(route<0||RouteFinder.lastIsAlternative())throw new AssertionError("No continuous route from"+r[0]+","+r[1]+" to"+r[2]);System.out.println("route "+r[0]+","+r[1]+" ->"+r[2]+" segments="+route);
  }return null;
 }).get(90,TimeUnit.SECONDS);System.out.println("PASS nine actual continuous between-lesson routes");}
}
