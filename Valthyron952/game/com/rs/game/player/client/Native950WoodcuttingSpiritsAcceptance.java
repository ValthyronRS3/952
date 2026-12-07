package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.content.Pots;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import java.util.function.DoubleSupplier;

/** Actual tree action plus adversarial spirit, porter and chainaxe custody boundaries. */
public final class Native950WoodcuttingSpiritsAcceptance {
 static int checks;
 static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static boolean near(double a,double b){return Math.abs(a-b)<.001;}
 public static void main(String[] args)throws Exception {
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS: "+checks+" bottled wood spirit checks: actual chops, eleven types, no extra XP, chainaxe, Seer's headband, juju, full backpack, paired porter and rejected/stale transactions");
 }
 static void reset(Native950WoodcuttingAcceptance.Fixture f){
  f.p.getActionManager().forceStop();f.clear();Native950WoodcuttingOutfitAcceptance.wear(f.p);f.level(120);f.p.getBank().bankTabs=new Item[][]{new Item[0]};
  f.p.getControlerManager().removeControlerWithoutCheck();Native950FeatureState.put(f.p,196,null);Native950FeatureState.put(f.p,Native950DivinationPorter.TAG,null);
  Native950ArchaeologyState.storeRelics(f.p,new Native950ArchaeologyState.Relics());Native950WoodcuttingOutfit.select(f.p,false);
  f.p.jujuPotions=new com.rs.game.player.content.jujupotions.JujuPotionManager();f.p.jujuPotions.setPlayer(f.p);
  f.p.getInventory().items.set(0,new Item(58247));
 }
 static double chop(Native950WoodcuttingAcceptance.Fixture f,int loc){
  WorldObject tree=f.spawnReachable(loc,10);double xp=f.p.getSkills().getXp(Skills.WOODCUTTING);int before=f.p.getLogsChopped();
  check(Native950Woodcutting.start(f.p,tree),"Original tree action starts");
  for(int tick=0;tick<1200&&f.p.getActionManager().getAction()!=null&&f.p.getLogsChopped()==before&&near(xp,f.p.getSkills().getXp(Skills.WOODCUTTING));tick++)f.tick();
  if(f.p.getLogsChopped()==before&&near(xp,f.p.getSkills().getXp(Skills.WOODCUTTING)))throw new AssertionError("Chop stopped: treeCurrent="+Native950Woodcutting.current(tree)+" action="+f.p.getActionManager().getAction()+" canReceive="+Native950WoodcuttingSpirits.canReceive(f.p,1521,2,Native950GatheringDwarvenTools.claim(f.p,0)));
  f.p.getActionManager().forceStop();f.despawn(tree);return f.p.getSkills().getXp(Skills.WOODCUTTING)-xp;
 }
 static void spirit(Native950WoodcuttingAcceptance.Fixture f,int id,int n){f.p.getInventory().items.set(1,new Item(id,n));}
 static void porter(Native950WoodcuttingAcceptance.Fixture f,boolean worn){if(worn)f.p.getEquipment().getItems().set(17,new Item(29276));else f.p.getInventory().items.set(3,new Item(29276));Native950DivinationPorter.save(f.p,0,1);}
 static int bank(Native950WoodcuttingAcceptance.Fixture f,int id){Item i=f.p.getBank().getItem(id);return i==null?0:i.getAmount();}
 static void run()throws Exception{
  DoubleSupplier previous=Native950GatheringDwarvenTools.jujuRolls;
  try(Native950WoodcuttingAcceptance.Fixture f=new Native950WoodcuttingAcceptance.Fixture()){
   Native950WoodcuttingSpirits.verify();Native950GatheringDwarvenTools.jujuRolls=()->1;
   int[] logs={1511,1521,1519,6333,1517,40285,6332,1515,1513,29556,58250},spirits={54915,54916,54917,54918,54919,54920,54921,54922,54923,54924,58255};
   for(int i=0;i<logs.length;i++){reset(f);spirit(f,spirits[i],2);check(Native950WoodcuttingSpirits.spirit(logs[i])==spirits[i],"Exact spirit family mapping");check(Native950WoodcuttingSpirits.receive(f.p,logs[i],1,null)==2&&f.amount(logs[i])==2&&f.amount(spirits[i])==1,"Core log pair delivered with exactly one spirit");}
   reset(f);spirit(f,54916,2);check(near(chop(f,38731),37.5)&&f.amount(1521)==2&&f.amount(54916)==1,"Actual oak awards normal XP and two logs");
   reset(f);spirit(f,54917,2);check(near(chop(f,38731),37.5)&&f.amount(1521)==1&&f.amount(54917)==2,"Wrong spirit is retained");
   reset(f);spirit(f,54916,1);for(int i=2;i<27;i++)f.p.getInventory().items.set(i,new Item(1511));check(Native950WoodcuttingSpirits.receive(f.p,1521,1,null)==2&&f.p.getInventory().getFreeSlots()==0&&f.amount(54916)==0,"Consumed last spirit frees second output slot");
   reset(f);spirit(f,54916,2);for(int i=2;i<27;i++)f.p.getInventory().items.set(i,new Item(1511));check(Native950WoodcuttingSpirits.receive(f.p,1521,1,null)==1&&f.amount(54916)==2,"Bonus does not spend spirit when only primary fits");
   for(boolean worn:new boolean[]{false,true}){reset(f);spirit(f,54916,2);porter(f,worn);for(int i=2;i<28;i++)if(f.p.getInventory().getItem(i)==null)f.p.getInventory().items.set(i,new Item(1511));
    check(near(chop(f,38731),37.5)&&bank(f,1521)==2&&f.amount(1521)==0&&f.amount(54916)==1,"Full backpack banks primary and extra together");
    check(Native950DivinationPorter.charges(f.p)==0&&f.amount(29276)==0&&f.p.getEquipment().getItem(17)==null,"Last porter charge expires after paired output");}
   for(boolean resource:new boolean[]{false,true}){reset(f);spirit(f,54916,4);f.p.getInventory().items.set(2,new Item(34518,1,3));Native950FeatureState.put(f.p,196,new byte[]{1,(byte)(resource?1:0)});
    double xp=chop(f,38731);check(near(xp,resource?0:75)&&f.amount(1521)==(resource?4:0)&&f.amount(54916)==(resource?2:4),"Chainaxe resource="+resource+" xp="+xp+" logs="+f.amount(1521)+" spirits="+f.amount(54916));check(f.p.getInventory().getItem(f.p.getInventory().items.lookupSlot(34518)).getCharges()==2,"One chainaxe charge per actual chop");}
   reset(f);spirit(f,54916,4);f.p.getInventory().items.set(2,new Item(34518,1,3));Native950FeatureState.put(f.p,196,new byte[]{1,1});porter(f,false);
   check(near(chop(f,38731),0)&&bank(f,1521)==2&&f.amount(1521)==2&&f.amount(54916)==2&&Native950DivinationPorter.charges(f.p)==0,"One porter charge banks one chainaxe pair, keeps other pair");
   int normal=Native950WoodcuttingTables.trees().stream().filter(t->"tree".equals(t.familyName)).findFirst().get().objectId;
   for(int band:new int[]{14631,14662}){reset(f);spirit(f,54915,4);f.p.getEquipment().getItems().set(0,new Item(band));double xp=chop(f,normal);check(f.amount(1511)==4&&f.amount(54915)==2&&near(xp,band==14631?25:50),"Seer's second base log consumes its own spirit without spirit XP");}
   reset(f);spirit(f,54916,4);f.p.jujuPotions.addActive(Pots.Effects.PERFECT_WOODCUTTING_JUJU,0,6);Native950GatheringDwarvenTools.jujuRolls=()->0;
   check(near(chop(f,38731),75)&&f.amount(1521)==4&&f.amount(54916)==2,"Perfect juju base pair receives two spirit logs without extra XP");Native950GatheringDwarvenTools.jujuRolls=()->1;
   reset(f);spirit(f,54916,2);porter(f,false);f.p.getControlerManager().startControler(new Controller(){public void start(){}@Override public boolean canAddInventoryItem(int id,int n){return false;}});
   check(Native950WoodcuttingSpirits.receive(f.p,1521,1,null)<0&&f.amount(54916)==2&&bank(f,1521)==0&&Native950DivinationPorter.charges(f.p)==1,"Controller veto retains spirit and porter custody");
   reset(f);spirit(f,54916,2);porter(f,false);f.p.getControlerManager().startControler(new Controller(){public void start(){}@Override public boolean canAddInventoryItem(int id,int n){f.p.getBank().bankTabs=new Item[][]{new Item[0]};return true;}});
   check(Native950WoodcuttingSpirits.receive(f.p,1521,1,null)<0&&f.amount(54916)==2&&bank(f,1521)==0&&Native950DivinationPorter.charges(f.p)==1,"Reentrant bank replacement invalidates whole transaction");
   reset(f);spirit(f,54916,2);porter(f,false);f.p.getControlerManager().startControler(new Controller(){public void start(){}@Override public boolean canDeleteInventoryItem(int id,int n){f.p.getInventory().items.set(1,new Item(54916,7));return true;}});
   check(Native950WoodcuttingSpirits.receive(f.p,1521,1,null)<0&&f.amount(54916)==7&&bank(f,1521)==0&&Native950DivinationPorter.charges(f.p)==1,"Reentrant spirit replacement cannot grant output or debit porter");
   reset(f);spirit(f,54916,2);porter(f,false);f.p.getBank().bankTabs=new Item[][]{{new Item(1521,Integer.MAX_VALUE)}};
   check(Native950WoodcuttingSpirits.receive(f.p,1521,1,null)==2&&f.amount(1521)==2&&bank(f,1521)==Integer.MAX_VALUE&&Native950DivinationPorter.charges(f.p)==1,"Overflowing bank falls back to backpack without spending sign");
   reset(f);spirit(f,54916,2);check(Native950WoodcuttingSpirits.receive(f.p,1519,1521,1,null)==2&&f.amount(1519)==2&&f.amount(54916)==1,"Polished logs consume source tree spirit");f.tick();
  }finally{Native950GatheringDwarvenTools.jujuRolls=previous;}
 }
}
