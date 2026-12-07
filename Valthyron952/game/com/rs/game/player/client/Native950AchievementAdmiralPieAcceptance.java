package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.*;import java.nio.file.Paths;import java.util.concurrent.TimeUnit;
/** Native regional fishing, planted potato harvest and the complete admiral pie preparation/bake. */
public final class Native950AchievementAdmiralPieAcceptance {
 static int checks;
 static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static boolean done(Native950QuestTestFixture f){return Native950AchievementRegionalChainsAcceptance.done(f,930);}
 static int step(Native950QuestTestFixture f,int n){return Native950AchievementRegionalChainsAcceptance.progress(f,930,n);}
 static void make(Native950QuestTestFixture f,int out){Native950AchievementProductionChainsAcceptance.make(f,Skills.COOKING,out);checks+=2;}
 static void fish(Native950QuestTestFixture f,int npc,int x,int y,int option,int tool,int bait,int out){
  NPC spot=NPC.createNative950(npc,new WorldTile(x,y,0),1);World.addNative950Npc(spot);World.updateEntityRegion(spot);try{
   f.clearInventory();f.give(tool,1);if(bait>0)f.give(bait,50);
   f.move(x,y+1,0);f.run(2);boolean approached=false;for(int dx=-1;dx<=1&&!approached;dx++)for(int dy=-1;dy<=1&&!approached;dy++)if(dx!=0||dy!=0){
    boolean floor=World.isFloorFree(0,x+dx,y+dy,1);f.move(x+dx,y+dy,0);f.run(2);int route=com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER,f.player.getX(),f.player.getY(),0,1,new com.rs.game.route.strategy.EntityStrategy(spot),false);boolean published=f.view.canInteract(f.player,spot.getIndex());if(floor&&published&&route==0&&!com.rs.game.route.RouteFinder.lastIsAlternative())approached=true;
   }check(approached,"Reachable bank-side native fishing approach "+npc);
   f.npcClick(spot,option);for(int t=0;t<1500&&f.amount(out)==0;t++)f.run(1);f.player.getActionManager().forceStop();check(f.amount(out)>0,"Actual encrypted native catch "+out);
  }finally{spot.finish();}
 }
 static WorldObject potatoPatch(){for(int rx=2784>>6;rx<=2865>>6;rx++)for(int ry=3456>>6;ry<=3480>>6;ry++)for(WorldObject o:World.getRegion(rx<<8|ry,true).getAllObjects())if(o.getPlane()==0&&o.getX()>=2784&&o.getX()<=2865&&o.getY()<=3480&&Native950Farming.family(o.getId())==Native950FarmingPatches.ALLOTMENT)return o;throw new AssertionError("Catherby allotment missing");}
 static void run()throws Exception{
  Native950QuestTestFixture f=Native950AchievementProductionChainsAcceptance.fixture("admiral-pie",3217,3258);try{
   make(f,1953);check(step(f,3)==0,"Outside pastry excluded");WorldObject range=Native950AchievementRegionalCraftAcceptance.object(45319,2796,3451,0);Native950AchievementProductionChainsAcceptance.cook(f,range,7196,7198);check(!done(f)&&step(f,6)==0,"Premature successful bake cannot bypass gathering/preparation");
   fish(f,315,2716,3530,1,309,314,331);check(step(f,0)==1,"North Seers salmon stage");fish(f,321,2844,3429,3,311,0,359);check(step(f,1)==1,"Catherby tuna stage");f=f.relog("pie-fish");
   WorldObject patch=potatoPatch();f.clearInventory();f.give(952,1);f.approach(patch);Native950AchievementFarmActionsAcceptance.mature(f,patch,Native950Farming.crop(5318));Native950AchievementRegionalSkillAcceptance.refuse(f);Native950Farming.harvest(f.player,patch);f.run(8);check(step(f,2)==0,"Refused potato excluded");f.player.getControlerManager().removeControlerWithoutCheck();check(Native950Farming.harvest(f.player,patch),"Actual Catherby potato harvest starts");f.run(8);f.player.getActionManager().forceStop();check(f.amount(1942)>0&&step(f,2)==1,"Own native potato crop stage");
   f.move(2797,3450,0);f.run(2);make(f,1953);make(f,2315);for(int out:new int[]{7192,7194,7196})make(f,out);check(step(f,5)==1&&!done(f),"All gathering and preparation still requires final bake");f=f.relog("pie-unbaked");Native950AchievementProductionChainsAcceptance.cook(f,range,7196,7198);check(done(f),"All seven local admiral pie stages complete");f=f.relog("pie-done");check(done(f),"Full pie checklist persists");
  }finally{f.close();}
 }
 public static void main(String[]a){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementAdmiralPieAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}
