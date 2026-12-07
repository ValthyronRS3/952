package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.utils.data.parsers.npcs.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** The real Ourania anchors and standing spawn loader, with a deterministic catch roll. */
public final class Native950AchievementHunterPopulationAcceptance {
 static int checks;
 static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 public static void main(String[] args){try{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
  System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{
   NPCWeaknessesDataParser.init();NPCCombatDefinitionsDataParser.init();NPCStatsDataParser.init();NPCSpawnsDataParser.init();
   int[][] trees={{2472,3238},{2448,3223}};
   for(int[] xy:trees){
    WorldTile tile=new WorldTile(xy[0],xy[1],0);World.getRegion(tile.getRegionId(),true);
    WorldObject tree=World.getObjectWithId(tile,19663);check(tree!=null,"Real Ourania young tree exists");
   }
   try(Native950HunterTrapsAcceptance.Fixture f=new Native950HunterTrapsAcceptance.Fixture()){
    f.level(Skills.HUNTER,99);
    for(int[] xy:trees){
     WorldTile tile=new WorldTile(xy[0],xy[1],0);Native950World.getInstance().spawnRegion(tile.getRegionId());
     NPC found=null;for(NPC n:Native950World.getInstance().nativeNpcs())if(n.getId()==5115&&n.getPlane()==0&&Math.abs(n.getX()-xy[0])<=3&&Math.abs(n.getY()-xy[1])<=3)found=n;
     check(found!=null,"Loader supplies a red salamander at each real hunting patch");
     check(World.isFloorFree(found.getPlane(),found.getX(),found.getY()),"Standing creature is on walkable floor");
     f.player.setNextWorldTile(new WorldTile(found));f.ticks(2);f.player.setNextWorldTile(null);f.ticks(1);f.give(954,1);f.give(303,1);
     WorldObject tree=World.getObjectWithId(tile,19663);check(Native950HunterTraps.interact(f.player,tree,1),"Real young tree accepts trap");f.ticks(5);
     Native950HunterTraps.Laid laid=Native950HunterTraps.at(tile);check(laid!=null,"Net trap placed on real anchor");
     Native950HunterTraps.spring(laid,found,f.row("Red salamander"),b->0);check(laid.caught!=null,"Standing creature caught");
     WorldObject caught=World.getObjectWithId(tile,laid.currentId);
     check(caught!=null,"Caught morph replaces the real map anchor");
     check(Native950HunterTraps.interact(f.player,caught,1),"Caught trap collect");f.ticks(4);
     Native950Achievements.refresh(f.player);check(Native950Achievements.complete(f.player,499),"Ourania diary awarded by actual collection");
     check(World.getObjectWithId(tile,19663)!=null,"Collection restores the original young tree");
     f.clear();
    }
   }
   return null;
  }).get(300,TimeUnit.SECONDS);
  System.out.println("PASS Native950AchievementHunterPopulationAcceptance: "+checks+" checks");System.exit(0);
 }catch(Throwable e){e.printStackTrace();System.exit(1);}}
}
