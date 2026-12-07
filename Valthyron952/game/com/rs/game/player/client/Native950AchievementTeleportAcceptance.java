package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Encrypted spellbook clicks, committed rune costs, refusal paths and save/relog. */
public final class Native950AchievementTeleportAcceptance {
 static int checks;
 static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 static boolean done(Native950QuestTestFixture f,int task){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,task);}
 static void hud(Native950QuestTestFixture f){Native950Abilities.attach(f.player);f.player.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950Abilities.bootstrap(f.player);Native950PowersUi.bootstrap(f.player);f.drain();}
 static void reset(Native950QuestTestFixture f,Native950Magic.Spell s){
  f.player.getActionManager().forceStop();f.player.unlock();f.clearInventory();
  f.player.setNextWorldTile(new WorldTile(3217,3258,0));f.run(3);
  Native950MagicBooks.setBook(f.player,s.book);f.run(1);
 }
 static void runes(Native950QuestTestFixture f,Native950Magic.Spell s){int[] amounts=s.runes();for(int i=0;i<amounts.length;i++)if(amounts[i]>0)f.give(Native950Magic.RUNE_IDS[i],amounts[i]);}
 static void click(Native950QuestTestFixture f,Native950Magic.Spell s){f.button(1461,1,1,Native950MagicSkills11Acceptance.slot(s.struct),-1);}
 static void run()throws Exception{
  Native950QuestTestFixture f=new Native950QuestTestFixture("tele-diary",new WorldTile(3217,3258,0));
  int[][] rows={{14753,967},{14756,826},{14768,476},{14773,497},{14833,491}};
  try{
   f.level(Skills.MAGIC,99);hud(f);
   for(int[] row:rows){
    Native950Magic.Spell s=Native950Magic.spell(row[0]);int task=row[1];reset(f,s);
    click(f,s);f.run(8);check(!done(f,task)&&f.player.getX()==3217,"Missing runes refuses "+task);
    runes(f,s);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processMagicTeleport(WorldTile tile){return false;}});
    click(f,s);f.run(8);check(!done(f,task)&&f.player.getX()==3217,"Controller refusal earns nothing "+task);
    f.player.getControlerManager().removeControlerWithoutCheck();
    click(f,s);check(!done(f,task),"Starting animation earns nothing "+task);f.clearInventory();f.run(8);
    check(!done(f,task)&&f.player.getX()==3217,"Lost runes during departure earns nothing "+task);
    reset(f,s);runes(f,s);click(f,s);f.run(10);
    check(f.player.getX()==s.x&&f.player.getY()==s.y&&f.player.getPlane()==s.plane,"Actual arrival "+s.name);
    check(done(f,task),"Successful cast earns "+task);
    for(int id:Native950Magic.RUNE_IDS)check(f.amount(id)==0,"Runes consumed "+s.name);
    f=f.relog("tele-save");hud(f);check(done(f,task),"Spell diary survives relog "+task);
   }
   for(int[] row:rows)check(done(f,row[1]),"All spell achievements persist together");
  }finally{f.close();}
  System.out.println("PASS Native950AchievementTeleportAcceptance: "+checks+" checks");
 }
 public static void main(String[] args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}
