package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementRewardToolsAcceptance {
 static int checks;
 static void check(boolean ok,String s){if(!ok)throw new AssertionError(s);checks++;}
 static boolean done(Native950QuestTestFixture f){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,570);}
 static void clear(Native950QuestTestFixture f){Native950DgTasksAcceptance.clearTasks(f.player);}
 static void run()throws Exception{
  Native950QuestTestFixture f=new Native950QuestTestFixture("rewardtools",new WorldTile(3217,3258,0));
  try{
   f.level(Skills.HERBLORE,99);f.level(Skills.SMITHING,99);f.level(Skills.FIREMAKING,99);
   clear(f);f.give(18337,1);Native950DropCleaners.selectAll(f.player,Native950DropCleaners.Kind.BONE,false);
   check(!Native950DropCleaners.consume(f.player,new Item(526))&&!done(f),"Disabled bonecrusher leaves progress unchanged");
   Native950DropCleaners.selectAll(f.player,Native950DropCleaners.Kind.BONE,true);
   check(Native950DropCleaners.consume(f.player,new Item(526))&&done(f),"Actual bone crushing earns reward-tool task");
   clear(f);f.clearInventory();f.give(19675,1);Native950DropCleaners.selectAll(f.player,Native950DropCleaners.Kind.HERB,false);
   check(!Native950DropCleaners.consume(f.player,new Item(199))&&!done(f),"Disabled herbicide cannot award");
   Native950DropCleaners.selectAll(f.player,Native950DropCleaners.Kind.HERB,true);
   check(Native950DropCleaners.consume(f.player,new Item(199))&&done(f),"Actual herb burning earns task");
   clear(f);f.clearInventory();f.give(18338,1);f.give(1623,1);
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}});
   check(Native950CraftingGemBags.fill(new Native950CraftingGemBags.Anchor(f.player,f.slot(18338)),-1)==0&&!done(f),"Refused gem storage cannot award");
   f.player.getControlerManager().removeControlerWithoutCheck();
   check(Native950CraftingGemBags.fill(new Native950CraftingGemBags.Anchor(f.player,f.slot(18338)),-1)==1&&done(f),"Committed gem storage earns task");
   clear(f);f.clearInventory();f.player.getInventory().addItem(Native950SmithingUnfinished.create(45779,0));f.give(47069,1);Native950SmithingProject project=Native950SmithingProject.of(f.player);
   check(!Native950SmithingBoosts.autoheat(f.player,project)&&!done(f),"Autoheater without coal cannot award");f.give(453,5);
   check(Native950SmithingBoosts.autoheat(f.player,project)&&f.amount(453)==0&&done(f),"Paid autoheat earns task");project.save(f.player);
   f=f.relog("tools-save");check(done(f),"Earned tool task persists across actual relog");
   clear(f);f.clearInventory();f.give(31188,1);Native950DropCleaners.selectAll(f.player,Native950DropCleaners.Kind.SEED,true);
   check(Native950DropCleaners.consume(f.player,new Item(5318))&&!done(f),"Seedicide is not one of this task's qualifying tools");
  }finally{f.close();}
  System.out.println("PASS Native950AchievementRewardToolsAcceptance: "+checks+" checks");
 }
 public static void main(String[] args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}
