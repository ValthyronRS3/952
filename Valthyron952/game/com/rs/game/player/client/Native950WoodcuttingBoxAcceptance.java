package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.io.*;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Shared stock, Grove unlocks, saved migration, exact custody and native spirit consumption. */
public final class Native950WoodcuttingBoxAcceptance {
 static int checks;static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" shared wood box checks: migration, Grove gates, capacity, notes, direct spirit consumption, bank paths, collection, saved custody and controller/stale refusal");}
 static void reset(Native950WoodcuttingAcceptance.Fixture f,int grove){Native950WoodcuttingSpiritsAcceptance.reset(f);Native950WoodcuttingItems.restore(f.p,new int[0]);Native950ConstructionFort.state(f.p).built.put("grove",grove);f.p.getInventory().items.set(0,new Item(54895));}
 static int held(Native950WoodcuttingAcceptance.Fixture f,int id){return Native950WoodcuttingItems.stored(f.p,54895,id);}
 static void fill(Native950WoodcuttingAcceptance.Fixture f,int id,int n){f.p.getInventory().items.set(1,new Item(id,n));check(Native950WoodcuttingItems.fill(f.p,54895),"Fill route claimed");}
 static int bank(Native950WoodcuttingAcceptance.Fixture f,int id){Item i=f.p.getBank().getItem(id);return i==null?0:i.getAmount();}
 static void run()throws Exception{
  try(Native950WoodcuttingAcceptance.Fixture f=new Native950WoodcuttingAcceptance.Fixture()){
   reset(f,0);fill(f,54916,500);check(held(f,54916)==0&&f.amount(54916)==500,"No Grove refuses spirit storage");
   reset(f,1);fill(f,54916,2000000);check(held(f,54916)==2000000&&f.amount(54916)==0,"Tier1 spirits exceed ordinary log capacity");fill(f,5073,1);check(held(f,5073)==0&&f.amount(5073)==1,"Tier1 refuses nest storage");
   reset(f,2);fill(f,5073,1);fill(f,29558,1);check(held(f,5073)==1&&held(f,29558)==1,"Tier2 stores occupied nests and geodes");fill(f,5075,1);check(held(f,5075)==0&&f.amount(5075)==1,"Empty nests are not new storage inputs");
   reset(f,1);f.p.getInventory().items.set(1,new Item(1512,300));check(Native950WoodcuttingItems.fill(f.p,54895)&&held(f,1511)==0,"Fill does not silently consume noted logs");
   check(Native950WoodcuttingBox.use(f.p,0,1)&&held(f,1511)==180&&f.amount(1512)==120,"Use noted logs observes basic-box capacity");
   f.p.getInventory().items.set(0,new Item(58253));check(Native950WoodcuttingItems.stored(f.p,58253,1511)==180,"Higher tier sees same stock");check(Native950WoodcuttingBox.use(f.p,0,1)&&held(f,1511)==280&&f.amount(1512)==20,"Higher tier extends shared capacity");
   f.clear();f.p.getInventory().items.set(0,new Item(54895));check(held(f,1511)==280,"Losing/replacing box retains previous custody above lower-tier capacity");
   Native950WoodcuttingItems.restore(f.p,new int[]{54895,1,1511,170,54897,2,1511,180,1521,80});check(held(f,1511)==350&&held(f,1521)==80,"Old independent boxes merge without loss");
   int[] state=Native950WoodcuttingItems.snapshot(f.p);check(state[0]==-1&&state[1]==1&&state[2]==2,"Shared format is explicit and bounded");
   Native950SkillProgress save=Native950SkillProgress.capture(f.p);Native950SkillProgress decoded=Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(save.encode())));check(save.equals(decoded),"Actual skill-progress codec preserves shared payload");Native950WoodcuttingItems.restore(f.p,new int[0]);decoded.restore(f.p);check(held(f,1511)==350&&held(f,1521)==80,"Actual restore retains merged old custody");
   for(int[] bad:new int[][]{{-1,2,1,1511,1},{-1,1,1,995,1},{-1,1,1,1511,3081},{-1,1,1,54916,0},{-1,1,2,1511,1},{54895,1,1511,181}}){boolean rejected=false;try{Native950WoodcuttingItems.validateSnapshot(bad);}catch(IllegalArgumentException expected){rejected=true;}check(rejected,"Malformed or impossible saved box refuses");}
   reset(f,1);fill(f,54916,5);f.p.getInventory().items.set(1,new Item(58247));check(Native950WoodcuttingSpirits.receive(f.p,1521,1,null)==2&&held(f,54916)==4&&f.amount(1521)==2,"Stored spirit participates in ordinary reward transaction");
   f.p.getInventory().items.set(0,null);check(Native950WoodcuttingSpirits.receive(f.p,1521,1,null)==1&&held(f,54916)==4,"Banked/lost box cannot supply spirits");
   reset(f,1);fill(f,54916,5);f.p.getInventory().items.set(1,new Item(54916,1));f.p.getInventory().items.set(2,new Item(34518,1,3));Native950FeatureState.put(f.p,196,new byte[]{1,1});
   check(Native950WoodcuttingSpirits.receive(f.p,1521,2,Native950GatheringDwarvenTools.claim(f.p,0))==4&&held(f,54916)==4&&f.amount(54916)==0&&f.amount(1521)==4,"Chainaxe combines one carried and one stored spirit atomically");
   reset(f,1);fill(f,54916,5);f.p.getInventory().items.set(2,new Item(58247));double xp=Native950WoodcuttingSpiritsAcceptance.chop(f,38731);check(Math.abs(xp-37.5)<.001&&held(f,54916)==4&&f.amount(1521)==2,"Real oak action consumes stored spirit with ordinary XP");
   reset(f,1);fill(f,54916,5);f.p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});check(Native950WoodcuttingSpirits.receive(f.p,1521,1,null)<0&&held(f,54916)==5&&f.amount(1521)==0,"Stored-spirit delivery veto is atomic");
   reset(f,1);fill(f,54916,5);f.p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){f.p.getInventory().items.set(0,new Item(54895));return true;}});check(Native950WoodcuttingSpirits.receive(f.p,1521,1,null)<0&&held(f,54916)==5,"Replaced box identity cannot fund pending log reward");
   reset(f,2);fill(f,54916,1000);f.p.getInventory().items.set(1,new Item(1512,10));Native950WoodcuttingBox.use(f.p,0,1);fill(f,5073,1);
   check(Native950WoodcuttingBox.empty(f.p,54895,true,false)&&held(f,54916)==1000&&held(f,1511)==0&&bank(f,1511)==10&&bank(f,5073)==1,"Logs/nests empty preserves spirits");
   check(Native950WoodcuttingBox.empty(f.p,54895,true,true)&&held(f,54916)==0&&bank(f,54916)==1000,"Spirit-only bank operation empties spirits");
   reset(f,1);fill(f,54916,1000);f.p.getInventory().items.set(1,new Item(1512,10));Native950WoodcuttingBox.use(f.p,0,1);check(Native950Skilling.containers(f.p).deposit(0,54895,1).moved==1&&bank(f,54895)==1&&bank(f,1511)==10&&held(f,54916)==1000,"Depositing a box automatically banks logs, preserves spirits");
   reset(f,1);f.p.getInventory().items.set(1,new Item(1512,10));Native950WoodcuttingBox.use(f.p,0,1);f.p.getBank().bankTabs=new Item[][]{{new Item(1511,Integer.MAX_VALUE)}};
   check(Native950WoodcuttingBox.empty(f.p,54895,true,false)&&held(f,1511)==10&&bank(f,1511)==Integer.MAX_VALUE,"Full integer bank stack retains all logs in box");
   reset(f,1);f.p.getInventory().items.set(1,new Item(1512,10));Native950WoodcuttingBox.use(f.p,0,1);f.p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){f.p.getBank().bankTabs=new Item[][]{{new Item(995,1)}};return true;}});
   check(!Native950WoodcuttingBox.empty(f.p,54895,true,false)&&held(f,1511)==10&&bank(f,1511)==0,"Reentrant bank replacement prevents box debit");
   reset(f,1);check(Native950WoodcuttingBox.collect(f.p,5073)&&f.amount(5073)==1&&held(f,5073)==0,"Tier1 receives nests in backpack");
   reset(f,2);for(int i=1;i<28;i++)f.p.getInventory().items.set(i,new Item(1511));check(Native950WoodcuttingBox.collect(f.p,5073)&&held(f,5073)==1&&f.amount(5073)==0,"Tier2 receives nests in box despite full backpack");
   check(Native950WoodcuttingBox.collect(f.p,29558)&&held(f,29558)==1,"Tier2 geode uses same store");
   reset(f,2);Native950WoodcuttingItems.drop(f.p,5073);check(held(f,5073)==1&&f.amount(5073)==0,"Actual nest reward invokes Grove auto-collection");
   f.tick();
  }
  try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   f.clear();Native950WoodcuttingItems.restore(f.player,new int[0]);Native950ConstructionFort.state(f.player).built.put("grove",1);f.level(Skills.WOODCUTTING,120);
   f.give(54895,1);f.give(1512,10);f.run(2);long rejected=f.input.snapshot().rejectedActions;f.use(1512,54895);f.run(2);
   check(f.input.snapshot().rejectedActions==rejected&&f.amount(1512)==0&&Native950WoodcuttingItems.stored(f.player,54895,1511)==10,"Encrypted noted-log-on-box route fills exact selected resource");
   f.give(1512,11);f.run(2);f.use(54895,1512);f.run(2);check(f.amount(1512)==0&&Native950WoodcuttingItems.stored(f.player,54895,1511)==21,"Encrypted reverse noted pair also fills shared stock");
  }
  try(Native950BankAcceptance.Fixture f=new Native950BankAcceptance.Fixture()){
   f.seed(0,new Item(995,1));f.player.getInventory().items.set(0,new Item(54895));Native950WoodcuttingItems.restore(f.player,new int[]{-1,1,2,1511,10,54916,500});f.nextTick();f.nextTick();long rejected=f.input.snapshot().rejectedActions;
   f.button(15,0,54895,8);f.nextTick();check(f.input.snapshot().rejectedActions==rejected&&Native950WoodcuttingItems.stored(f.player,54895,1511)==0&&Native950WoodcuttingItems.stored(f.player,54895,54916)==500&&f.player.getInventory().getItem(0).getId()==54895,"Encrypted bank op8 empties logs and keeps box/spirits");
   f.button(15,0,54895,9);f.nextTick();check(f.input.snapshot().rejectedActions==rejected&&Native950WoodcuttingItems.storedTypes(f.player,54895)==0&&f.player.getBank().getItem(54916).getAmount()==500&&f.player.getInventory().getItem(0).getId()==54895,"Encrypted bank op9 empties spirits without depositing box");
  }
 }
}
