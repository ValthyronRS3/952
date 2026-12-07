package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual encrypted chop, shape, launch and confirmed travel, plus the existing 44-trip regression. */
public final class Native950AchievementCanoesAcceptance {
 static int checks;
 static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static boolean done(Native950QuestTestFixture f,int t){return Native950AchievementRegionalChainsAcceptance.done(f,t);}
 static void click(Native950QuestTestFixture f,int station){WorldObject o=Native950Canoes.STATIONS[station].object;int child=o.getDefinitions().transforms[Native950Canoes.state(f.player).values[station]];f.objectClick(o,1,child);}
 static void approach(Native950QuestTestFixture f,int station){WorldTile a=Native950Canoes.STATIONS[station].arrival;f.move(a.getX(),a.getY(),a.getPlane());f.run(3);check(Native950Canoes.ready(f.player,Native950Canoes.STATIONS[station].object),"Actual station reachable");}
 static void build(Native950QuestTestFixture f,int station,int type){
  approach(f,station);f.level(Skills.WOODCUTTING,99);f.give(1351,1);f.run(2);click(f,station);f.run(14);check(Native950Canoes.state(f.player).values[station]==10,"Real canoe tree cut");
  click(f,station);f.run(2);shape(f,type);f.run(14);check(Native950Canoes.state(f.player).values[station]==type+1,"Real canoe shaped");
 }
 /** DIALOGUE-UI: the canoe's Select button on "Pick a canoe" (52). */
 static void shape(Native950QuestTestFixture f,int type){check(Native950TravelMapUi.isOpen(f.player,52),"Pick a canoe window");f.button(52,Native950Canoes.SHAPE.buttons[type],1,-1,-1);}
 static void launch(Native950QuestTestFixture f,int station){click(f,station);f.run(8);check(Native950Canoes.state(f.player).values[station]>=11,"Real canoe launched");}
 static void travel(Native950QuestTestFixture f,int station,int to,boolean cancel){
  // DIALOGUE-UI: the retail destination window (53), not a chat list.
  click(f,station);f.run(2);check(Native950TravelMapUi.isOpen(f.player,53),"Actual travel window");
  check(Native950Canoes.permits(station,to,Native950Canoes.state(f.player).values[station]-11),"Actual destination admitted");f.button(53,Native950Canoes.PADDLE.buttons[to],1,-1,-1);f.run(2);
  if(to==4){check(!done(f,1013),"Wilderness warning awards nothing");f.response(1188,cancel?13:8);}
  f.run(4);
 }
 static void run()throws Exception{
  Native950CanoesAcceptance.check();
  Native950QuestTestFixture f=new Native950QuestTestFixture("edge-waka",new WorldTile(3132,3508,0));try{
   approach(f,3);f.level(Skills.WOODCUTTING,56);f.give(1351,1);click(f,3);f.run(14);click(f,3);f.run(2);shape(f,3);f.run(14);check(!done(f,986),"Underlevel waka cannot award");
   f.level(Skills.WOODCUTTING,99);click(f,3);f.run(2);shape(f,3);f.run(14);check(done(f,986),"Accepted Edgeville waka awards");f=f.relog("waka-half");check(done(f,986),"Shaping award survives temporary canoe reset");
   build(f,3,3);launch(f,3);travel(f,3,4,true);check(!done(f,1013)&&Native950Canoes.state(f.player).values[3]==14,"Cancelled warning preserves canoe without travel award");
   f.player.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(7319));travel(f,3,4,false);check(f.player.matches(Native950Canoes.WILDERNESS)&&done(f,1013)&&!done(f,347),"Edgeville arrival awards travel but not Lumbridge trip");
   f=f.relog("waka-done");check(done(f,986)&&done(f,1013),"Both waka awards persist");
  }finally{f.close();}
  for(int hat:new int[]{0,41946}){f=new Native950QuestTestFixture("lum-waka",new WorldTile(3232,3250,0));try{
   if(hat>0)f.player.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(hat));build(f,0,3);check(!done(f,986),"Lumbridge waka cannot count as Edgeville construction");launch(f,0);travel(f,0,4,false);
   check(done(f,1013)&&done(f,347)==(hat>0),"Actual Lumbridge arrival checks boater");f=f.relog("punt-done");check(done(f,347)==(hat>0),"Boater trip persists");
  }finally{f.close();}}
  f=new Native950QuestTestFixture("lost-arrival",new WorldTile(3232,3250,0));try{
   build(f,0,3);launch(f,0);click(f,0);f.run(2);f.button(53,Native950Canoes.PADDLE.buttons[4],1,-1,-1);f.run(2);f.response(1188,8);f.player.setNextWorldTile(null);f.run(4);check(!done(f,1013),"Lost scheduled arrival earns nothing");
   for(int id:new int[]{7319,7321,7323,7325,7327,41946,10758,10760,10762,10764,10766}){f.player.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(id));check(Native950AchievementCanoes.boater(f.player),"Boater and lent cache binding "+id);}
  }finally{f.close();}
 }
 public static void main(String[]a){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementCanoesAcceptance: "+checks+" checks and existing 44-trip regression");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}

