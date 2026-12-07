package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.io.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
public final class Native950FletchQuestAcceptance {
 static int checks;
 static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 static Native950Production.Recipe recipe(int id){for(Native950Production.Recipe r:Native950FletchingRecipes.rows())if(r.produced()[0].getId()==id)return r;throw new AssertionError("No actual recipe "+id);}
 /** Used by the gathering acceptance: earns all ten steps through real production actions. */
 public static void earned(Native950ProductionUiAcceptance.Fixture f){
  f.level(Skills.FLETCHING,110);f.level(Skills.SMITHING,110);f.level(Skills.FIREMAKING,110);
  Native950FeatureState.put(f.player,205,null);
  for(int product:Native950FletchingMasterwork.STEPS){
   f.clear();f.run(2);
   Native950FletchingProjects.Row project=Native950FletchingProjects.row(product);
   if(project!=null){
    WorldObject bench=f.station(131892);f.give(project.predecessor,1);
    f.give(58253,1);Native950WoodcuttingItems.restore(f.player,new int[]{58253,1,58250,project.logs});
    check(Native950FletchingProjects.start(f.player,bench,project,1),"Actual Mk.5 start "+product);
    for(int ticks=0;ticks<3000&&f.amount(product)==0;ticks++){
     if(!f.player.getActionManager().hasSkillWorking()&&Native950FletchingUnfinished.first(f.player)>=0)check(Native950FletchingProjects.resume(f.player,bench),"Resume Mk.5 project");
     f.run(1);
    }
   }else if(product==58088){
    Native950Production.Recipe r=Native950Smithing.recipeFor(product);check(r!=null,"Primal limbs have real Smithing row");
    for(Item input:r.consumed())f.give(input.getId(),input.getAmount());f.give(2347,1);
    check(Native950Smithing.startStation(f.player,f.station(113262),r,1),"Actual primal limb Smithing starts");f.run(1600);
   }else{
    Native950Production.Recipe r=recipe(product);for(Item input:r.consumed())f.give(input.getId(),input.getAmount());for(int tool:r.tools())f.give(tool,1);
    check(f.player.getActionManager().setAction(new Native950ProductionAction(r,1)),"Actual ordinary Fletching starts "+product);f.run(15);
   }
   check(f.amount(product)==1,"Actual earned product exists "+product);
   check((Native950FletchingMasterwork.bits(f.player)&Native950FletchingMasterwork.bit(product))!=0,"Only successful production records step "+product);
  }
  check(Native950FletchingMasterwork.progress(f.player)==10&&Native950FletchingMasterwork.unlocked(f.player),"Ten actual steps unlock masterwork bows");
 }
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   for(int id:Native950FletchingMasterwork.STEPS)f.give(id,1);
   check(!Native950FletchingMasterwork.unlocked(f.player)&&Native950FletchingMasterwork.progress(f.player)==0,"Possession cannot grant earned achievement");
   earned(f);
   byte[] state=Native950FeatureState.stored(f.player).get(205);ByteArrayOutputStream data=new ByteArrayOutputStream();Native950FeatureState.stored(f.player).encode(new DataOutputStream(data));
   Native950FeatureState saved=Native950FeatureState.decodeSaved(new DataInputStream(new ByteArrayInputStream(data.toByteArray())));
   check(java.util.Arrays.equals(state,saved.get(205)),"Achievement survives real feature checkpoint");
   Native950FletchingMasterwork.completed(f.player,58070);check(java.util.Arrays.equals(state,Native950FeatureState.stored(f.player).get(205)),"Repeated completion is idempotent");
   java.util.function.DoubleSupplier knife=Native950FletchingPerks.random,fort=Native950ConstructionFortBenefits.random;
   try {
    for(boolean workroom:new boolean[]{false,true}) {
     f.clear();Native950FeatureState.put(f.player,205,null);f.give(58250,1);f.give(workroom?946:32635,1);
     Native950FletchingPerks.random=()->workroom?.99:0;
     Native950ConstructionFortBenefits.random=()->0;
     if(workroom){f.player.setLocation(new com.rs.game.WorldTile(3289,3536,0));com.rs.game.World.updateEntityRegion(f.player);Native950ConstructionSkills11P2Acceptance.fort(f.player,"ranger",2);}
     f.run(2);check(f.player.getActionManager().setAction(new Native950ProductionAction(recipe(58099),1)),"Actual auto-string action "+workroom);f.run(15);
     check(f.amount(58064)==1&&f.amount(58099)==0&&Native950FletchingMasterwork.progress(f.player)==2,"Auto-string credits both actual creation steps "+workroom);
    }
   }finally{Native950FletchingPerks.random=knife;Native950ConstructionFortBenefits.random=fort;}
   f.clear();Native950FeatureState.put(f.player,205,new byte[]{2,3,-1});f.give(58250,1);f.give(946,1);
   Native950Production.Recipe r=recipe(58099);check(f.player.getActionManager().setAction(new Native950ProductionAction(r,1)),"Invalid state action reaches completion guard");f.run(15);
   check(f.amount(58250)==1&&f.amount(58099)==0,"Malformed achievement refuses before material debit");
  }return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS: "+checks+" Fletch Quest checks: all ten earned actions, Mk.5 resumes, primal Smithing, possession refusal, checkpoint and malformed-state conservation");
 }
}
