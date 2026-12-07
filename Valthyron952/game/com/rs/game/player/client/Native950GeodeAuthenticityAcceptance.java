package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
public final class Native950GeodeAuthenticityAcceptance {
 static int checks;static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));try{Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);}catch(Throwable e){e.printStackTrace();System.exit(1);return;}System.out.println("PASS Native950GeodeAuthenticityAcceptance: "+checks+" exact probabilities, rewards, cadence, bank and custody checks");System.exit(0);}
 static void run(){try{
  Map<Integer,Integer> weights=new HashMap<>();for(int i=0;i<33600;i++){Native950MiningData.Drop row=Native950Geodes.row(44818,i);weights.merge(row.itemId,1,Integer::sum);check(Native950MiningData.verifiedItem(row.itemId),"Every possible main reward is cache pinned");}
  check(weights.size()==39&&weights.get(42009)==2376&&weights.get(42010)==24&&weights.get(6571)==240&&weights.get(42954)==2160,"Exact nested clue/onyx probabilities");check(weights.get(11335)==100&&weights.get(29537)==100&&weights.get(45985)==2400&&weights.get(44819)==2400,"Dragon and ordinary category weights");
  try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   Player p=f.player;f.level(Skills.MINING,99);Native950MiningData.Rock rock=Native950MiningData.rockByKey("orichalcite");
   int[] rings={-1,39818,2572,39808,39812};for(int tier=0;tier<=4;tier++){p.getEquipment().getItems().set(Equipment.SLOT_RING,tier==0?null:new Item(rings[tier]));int meta=0;for(int sample=0;sample<200;sample++)if(Native950Geodes.result(p,rock,0,sample/2D).item==44818)meta++;check(meta==tier+2&&Native950MiningBoosts.metamorphicPercent(p)==1+tier*0.5,"Exact half-percent luck tier "+tier);}
   check(Native950MagicUtility.alchemisable(44819,true)&&Native950MagicUtility.alchemyCoins(44819,true)==1000000&&Native950MagicUtility.alchemyCoins(44819,false)==666666,"First Age coin is alchemisable at current wiki values");
   Native950Geodes.random=n->0;f.give(44816,2);f.give(44817,2);f.give(44818,2);f.run(2);f.button(44816,2);check(f.amount(44816)+f.amount(44817)+f.amount(44818)==6,"Open-all starts an action without synchronous mass opening");f.run(1);check(f.amount(44816)+f.amount(44817)+f.amount(44818)==5,"First tick opens one geode");f.run(1);check(f.amount(44816)+f.amount(44817)+f.amount(44818)==5,"Next tick waits");f.run(1);check(f.amount(44816)+f.amount(44817)+f.amount(44818)==4,"Second opening occurs two ticks later");f.run(12);check(f.amount(44816)+f.amount(44817)+f.amount(44818)==0&&f.amount(18778)==2&&f.amount(12183)==4,"Open-all includes all three geode types");
   f.clear();f.give(44816,4);f.run(2);f.button(44816,2);f.run(1);f.input.walking();int left=f.amount(44816);f.run(5);check(left>0&&f.amount(44816)==left,"Walking cancels remaining openings");
   f.clear();for(int i=0;i<28;i++)p.getInventory().items.set(i,new Item(526));p.getInventory().items.set(0,new Item(44818,2));check(!Native950Geodes.open(p,0,44818,()->true)&&f.amount(44818)==2,"Full backpack retains stack and rolled reward");Native950Geodes.random=n->n-1;p.getInventory().items.set(1,null);check(Native950Geodes.open(p,0,44818,()->true)&&f.amount(18778)==1,"Retry receives original effigy rather than rerolling rare reward");
   f.clear();p.getInventory().items.set(0,new Item(44818));for(int i=1;i<28;i++)p.getInventory().items.set(i,new Item(526));check(Native950Geodes.open(p,0,44818,()->true)&&f.amount(29537)==1&&f.amount(44818)==0,"Last geode frees its own slot for nonstackable reward");
   f.clear();f.give(28547,1);p.getBank().bankTabs=new Item[][]{new Item[]{new Item(28548)}};Native950Geodes.random=n->n==33600?7200:0;check(Native950Geodes.reward(p,44818).getId()==28549,"Triskelion resolves next missing across backpack and bank");
   f.drain();check(f.transport.terminalFailure()==null,"Native encrypted inventory transport remains healthy");
  }
  Native950Geodes.random=n->0;try(Native950BankAcceptance.Fixture f=new Native950BankAcceptance.Fixture()){
   f.seed(28,new Item(995));f.player.getInventory().items.set(0,new Item(44818));f.nextTick();f.nextTick();f.button(15,0,44818,8);f.nextTick();check(f.amount(44818)==0&&f.amount(18778)==1,"Actual bank backpack Open operation8 delivers one reward");check(f.transport.terminalFailure()==null,"Bank geode transport healthy");
  }
  for(int mode=0;mode<3;mode++)try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   Player p=f.player;f.give(44818,1);final int m=mode;p.getControlerManager().startControler(new Controller(){boolean used;public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(!used){used=true;if(m==0)return false;if(m==1)p.getInventory().items.set(f.slot(44818),new Item(44818));if(m==2)Native950Geodes.open(p,f.slot(44818),44818,()->true);}return true;}});boolean moved=Native950Geodes.open(p,f.slot(44818),44818,()->true);check(mode==2?moved&&f.amount(44818)==0&&f.amount(18778)==1:!moved&&f.amount(44818)==1&&f.amount(18778)==0,"Exact source/reward survive callback "+mode);
  }
 }finally{Native950Geodes.random=com.rs.utils.Utils::random;}}
}
