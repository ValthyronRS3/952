package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.io.*;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
/** Real sewing actions and the existing character feature envelope preserve a partial thread spool. */
public final class Native950CraftingThreadAcceptance {
 static int checks;static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static void reset(Native950ProductionUiAcceptance.Fixture f){Native950ProductionJujuAcceptance.reset(f);Native950FeatureState.put(f.player,203,null);f.player.getTemporaryAttributtes().remove(Native950CraftingAction.THREAD_KEY);f.level(Skills.CRAFTING,99);}
 static Native950Production.Recipe recipe(int id){for(Native950Production.Recipe r:Native950Crafting.recipes())if(r.produced().length>0&&r.produced()[0].getId()==id&&Native950CraftingFourthPass.usesThread(r))return r;throw new AssertionError("No sewing recipe "+id);}
 static void make(Native950ProductionUiAcceptance.Fixture f,Native950Production.Recipe r,int n){check(Native950Crafting.startInventory(f.player,r,n),"Real sewing starts "+r.productName());f.run(50);}
 static void resume(Native950ProductionUiAcceptance.Fixture f)throws Exception{byte[] old=Native950FeatureState.stored(f.player).get(203);ByteArrayOutputStream bytes=new ByteArrayOutputStream();Native950FeatureState.stored(f.player).encode(new DataOutputStream(bytes));Native950FeatureState saved=Native950FeatureState.decodeSaved(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));Native950FeatureState.put(f.player,203,null);f.player.getTemporaryAttributtes().remove(Native950CraftingAction.THREAD_KEY);Native950FeatureState.put(f.player,203,saved.get(203));check(Arrays.equals(old,saved.get(203)),"Checkpoint preserves exact spool bytes");}
 public static void main(String[] a)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" Crafting thread checks: five/four-use real sewing, save/resume, migration, final reel cost, cape exemption, malformed/oversized state and veto conservation");}
 static void run(Native950ProductionUiAcceptance.Fixture f)throws Exception{
  Native950Production.Recipe leather=recipe(1065),hard=recipe(1131);
  for(Native950Production.Recipe r:new Native950Production.Recipe[]{leather,hard}){
   reset(f);int uses=Native950CraftingFourthPass.threadUses(r);f.give(1733,1);f.give(1734,1);for(Item input:r.consumed())f.give(input.getId(),input.getAmount()*(uses+1));make(f,r,2);
   check(f.amount(r.produced()[0].getId())==2&&f.amount(1734)==1&&Native950CraftingAction.threadLeft(f.player)==uses-2,"Two real crafts retain exact partial spool "+uses);resume(f);make(f,r,uses-2);
   check(f.amount(r.produced()[0].getId())==uses&&f.amount(1734)==0&&Native950CraftingAction.threadLeft(f.player)==0&&Native950FeatureState.stored(f.player).get(203)==null,"Saved partial consumes reel on exact last use "+uses);
   double xp=f.xp(Skills.CRAFTING);check(!Native950Crafting.startInventory(f.player,r,1)&&f.xp(Skills.CRAFTING)==xp,"No free sixth/fifth craft after restore "+uses);
  }
  reset(f);f.player.getTemporaryAttributtes().put(Native950CraftingAction.THREAD_KEY,2);check(Native950CraftingAction.threadLeft(f.player)==2&&Arrays.equals(new byte[]{1,2},Native950FeatureState.stored(f.player).get(203))&&!f.player.getTemporaryAttributtes().containsKey(Native950CraftingAction.THREAD_KEY),"Existing live session migrates once into saved field");resume(f);check(Native950CraftingAction.threadLeft(f.player)==2,"Migrated partial resumes unchanged");
  f.give(1733,1);f.give(1745,1);f.player.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(9780));make(f,leather,1);check(f.amount(1065)==1&&Native950CraftingAction.threadLeft(f.player)==2&&f.amount(1734)==0,"Crafting cape bypasses thread without advancing saved partial");
  reset(f);byte[] bad={2,5};Native950FeatureState.put(f.player,203,bad);f.give(1733,1);f.give(1734,1);f.give(1745,1);check(!Native950Crafting.startInventory(f.player,leather,1)&&f.amount(1745)==1&&f.amount(1734)==1&&Arrays.equals(bad,Native950FeatureState.stored(f.player).get(203)),"Unknown spool version refuses sewing and preserves custody");
  for(byte[] badShape:new byte[][]{new byte[0],new byte[]{1},new byte[]{1,6},new byte[]{1,1,0}})check(!Native950CraftingAction.validThreadSaved(badShape),"Reject malformed saved spool shape/value");
  reset(f);Native950CraftingAction.setThreadLeft(f.player,1);f.give(1733,1);f.give(1734,1);f.give(1745,1);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});double xp=f.xp(Skills.CRAFTING);make(f,leather,1);check(f.amount(1745)==1&&f.amount(1734)==1&&f.amount(1065)==0&&Native950CraftingAction.threadLeft(f.player)==1&&f.xp(Skills.CRAFTING)==xp,"Failed final-spool delivery preserves reel, materials, XP and counter");
  reset(f);f.give(1733,1);f.give(1734,1);f.give(1745,1);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){for(int i=0;i<129;i++){try{Native950FeatureState.put(player,60000+i,new byte[]{1});}catch(IllegalArgumentException full){break;}}return true;}});make(f,leather,1);check(f.amount(1065)==1&&f.amount(1734)==1&&Native950CraftingAction.threadLeft(f.player)==4,"Spool field reserved before callbacks fill other checkpoint fields");
  reset(f);for(int i=0;i<129;i++){try{Native950FeatureState.put(f.player,60000+i,new byte[]{1});}catch(IllegalArgumentException full){break;}}f.give(1733,1);f.give(1734,1);f.give(1745,1);check(!Native950Crafting.startInventory(f.player,leather,1)&&f.amount(1745)==1&&f.amount(1734)==1,"Full checkpoint field capacity refuses before material use");
 }
}
