package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.actions.invention.InventionData;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
public final class Native950SmithingBowEssenceAcceptance {
 static int checks;static void check(boolean ok,String text){checks++;if(!ok)throw new AssertionError(text);}
 static Item used(int[] row,int charges){Item i=new Item(row[1]);i.generateUUID();i.setChargesData(new ChargesData(row[0],row[1],row[2],60000,charges));return i;}
 static Item augmented(int[] row){Item i=new Item(row[3]);InventionData d=new InventionData(12345);d.setOriginalItemId(row[0]);d.getGizmos()[0]=new InventionData.Gizmo(new InventionData.Perk[]{new InventionData.Perk(1,1),null},new int[][]{{0,5}});i.setInventionData(d);return i;}
 static void reset(Native950ProductionUiAcceptance.Fixture f,WorldTile origin,Item item){f.clear();f.player.getControlerManager().removeControlerWithoutCheck();f.player.setLocation(origin);f.player.resetMasks();f.level(Skills.SMITHING,99);f.player.getInventory().items.set(0,item);f.run(2);}
 static void open(Native950ProductionUiAcceptance.Fixture f,WorldObject anvil,int id){f.useObject(id,f.slot(id),1473<<16|5,anvil);f.run(2);check(f.player.getInterfaceManager().containsInterface(1189),"Actual weapon-on-dragonkin question");f.response(1189,20);check(f.player.getInterfaceManager().containsInterface(1188),"Documented Yes/No chooser");}
 public static void main(String[]args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950SmithingBowEssence.verify();
 Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
  WorldObject anvil=f.station(40200);WorldTile origin=new WorldTile(f.player);
  for(int[] row:Native950SmithingBowEssence.ROWS){
   for(int mode=0;mode<7;mode++){Item source=mode==0?new Item(row[0]):mode==6?augmented(row):used(row,new int[]{60000,30000,29999,1,0}[mode-1]);int expected=mode==3||mode==4?1:mode==5?0:2;reset(f,origin,source);check(Native950SmithingBowEssence.amount(source)==expected,"Condition boundary/family "+row[0]+":"+mode);double smith=f.xp(Skills.SMITHING),invention=f.xp(Skills.INVENTION);
    if(expected==0){f.useObject(source.getId(),0,1473<<16|5,anvil);f.run(2);check(!f.player.getDialogueManager().hasDialogue()&&f.player.getInventory().getItem(0)==source,"Depleted weapon refuses unchanged");continue;}
    open(f,anvil,source.getId());f.response(1188,8);check(f.amount(row[4])==expected&&f.amount(source.getId())==0,"Exact weapon destroyed, exact ordinary essence "+mode);check(f.xp(Skills.SMITHING)==smith&&f.xp(Skills.INVENTION)==invention,"No Smithing or Invention XP/refund");for(Item i:f.player.getInventory().items.getItems())if(i!=null)check(Native950ItemState.capture(i).isEmpty(),"Output does not inherit gizmos/charges");f.response(1188,8);check(f.amount(row[4])==expected,"Duplicate confirm cannot repeat");
   }
   check(!Native950SmithingBowEssence.accepts(anvil,row[2]),"Broken family refused");
  }
  int[] row=Native950SmithingBowEssence.ROWS[2];reset(f,origin,new Item(row[0]));open(f,anvil,row[0]);f.response(1188,9);check(f.amount(row[0])==1&&f.amount(row[4])==0,"No preserves weapon");
  reset(f,origin,new Item(row[0]));for(int i=0;i<27;i++)f.give(1511,1);f.run(2);f.useObject(row[0],0,1473<<16|5,anvil);f.run(2);f.response(1189,20);check(!f.player.getInterfaceManager().containsInterface(1188)&&f.amount(row[0])==1,"Two essence requires one free backpack slot");f.response(1188,8);check(f.amount(row[4])==0,"Forged Yes cannot bypass space message");
  reset(f,origin,new Item(row[0]));for(int i=0;i<26;i++)f.give(1511,1);f.run(2);open(f,anvil,row[0]);f.response(1188,8);check(f.amount(row[4])==2&&f.player.getInventory().getFreeSlots()==0,"Exactly one free slot fits two ordinary outputs");
  reset(f,origin,used(row,29999));for(int i=0;i<27;i++)f.give(1511,1);f.run(2);open(f,anvil,row[1]);f.response(1188,8);check(f.amount(row[4])==1&&f.amount(1511)==27,"Single essence replaces source in full backpack");
  for(int mode=0;mode<8;mode++){reset(f,origin,used(row,60000));final int m=mode;f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){if(m==0)return false;if(m==1)player.getInventory().items.set(0,used(row,60000));if(m==2)player.getInventory().getItem(0).getChargesData().setChargesLeft(20000);if(m==3)player.getSkills().setLevelWithoutRefresh(Skills.SMITHING,98);if(m==4)player.setLocation(new WorldTile(player.getX()+1,player.getY(),player.getPlane()));if(m==5)player.getDialogueManager().finishDialogue();if(m==6)player.getActionManager().setAction(new Native950CraftingBowProjectsAcceptance.Replacement());if(m==7)World.removeObject(anvil);return true;}});open(f,anvil,row[1]);f.response(1188,8);check(f.amount(row[1])==1&&f.amount(row[4])==0,"Callback refusal preserves exact weapon/essence "+mode);if(mode==6)check(f.player.getActionManager().getAction() instanceof Native950CraftingBowProjectsAcceptance.Replacement,"Replacement action survives old dialogue");if(mode==7)World.spawnObject(anvil);}
  reset(f,origin,new Item(row[0]));f.useObject(row[0],0,1473<<16|5,anvil);f.player.getInventory().items.set(0,new Item(row[0]));f.run(2);check(!f.player.getDialogueManager().hasDialogue()&&f.amount(row[0])==1,"Route retains original item identity before approach");
  reset(f,origin,new Item(row[0]));f.level(Skills.SMITHING,98);f.useObject(row[0],0,1473<<16|5,anvil);f.run(2);check(!f.player.getDialogueManager().hasDialogue(),"Smithing below99 refuses");f.player.getSkills().setLevelWithoutRefresh(Skills.SMITHING,99);open(f,anvil,row[0]);f.response(1188,8);check(f.amount(row[4])==2,"Boosted99 accepted without FletchQuest requirement");
  for(int bad:new int[]{31728,33330,33331,33332,28438,36714})check(!Native950SmithingBowEssence.accepts(anvil,bad),"Broken/dyed/noted/other reject "+bad);
  reset(f,origin,augmented(row));f.player.getInventory().getItem(0).getInventionData().setOriginalItemId(31729);check(Native950SmithingBowEssence.amount(f.player.getInventory().getItem(0))==0,"Mismatched augmented original rejects");
  Item legacy=new Item(row[1]);legacy.generateUUID();legacy.setCharges(29999);check(Native950SmithingBowEssence.amount(legacy)==1,"Supported legacy raw charge below half");legacy.setCharges(30000);check(Native950SmithingBowEssence.amount(legacy)==2,"Legacy exact half gives two");legacy.setCharges(60001);check(Native950SmithingBowEssence.amount(legacy)==0,"Excess legacy charge fails closed");check(Native950SmithingBowEssence.amount(new Item(row[3]))==0,"Augmented ID without valid Invention state refuses");
  World.getRegion(new WorldTile(1747,5286,1).getRegionId()).quickLoad();check(World.getObjectWithId(new WorldTile(1747,5286,1),40200)!=null,"Actual published dragonkin anvil map placement exists");
  WorldObject actual=null;boolean reached=false;f.clear();
  for(int ax=1747;ax<=1755&&!reached;ax++)for(int ay=5284;ay<=5289&&!reached;ay++){WorldObject candidate=World.getObjectWithId(new WorldTile(ax,ay,1),40200);if(candidate==null)continue;
   for(int x=ax-1;x<=ax+candidate.getDefinitions().sizeX&&!reached;x++)for(int y=ay-1;y<=ay+candidate.getDefinitions().sizeY&&!reached;y++){if(!World.isFloorFree(1,x,y,1))continue;f.player.setLocation(new WorldTile(x,y,1));World.updateEntityRegion(f.player);f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();f.player.resetMasks();f.run(2);if(Native950Mining.inReach(f.player,candidate)){actual=candidate;reached=true;}}
  }
  if(!reached){for(int x=1746;x<=1756;x++){String line="MAP "+x;for(int y=5283;y<=5290;y++)line+=" "+Integer.toHexString(World.getMask(1,x,y));System.out.println(line);}}
  check(reached,"Real authored anvil has a reachable adjacent tile");f.give(row[0],1);f.run(2);open(f,actual,row[0]);f.response(1188,8);check(f.amount(row[4])==2,"Actual mapped Dragonkin anvil completes native conversion");
 }return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" exact bow weapon essence native confirmation/condition/custody checks");}
}
