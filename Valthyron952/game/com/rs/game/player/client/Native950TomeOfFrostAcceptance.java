package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.npc.NPC;import com.rs.game.player.*;
import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
/** Exact worn water supply, real full-price enchanting and combat admission/payment. */
public final class Native950TomeOfFrostAcceptance {
 private static int checks;private static double unit;
 private static final Native950MeleeCombat.Rolls ROLLS=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public boolean hits(double c){return true;}public int damage(int m){return 0;}public double unit(){return unit;}public double round(){return 1;}};
 private static void check(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
 private static int amount(Item[] bill,int id){if(bill==null)return -1;for(Item i:bill)if(i.getId()==id)return i.getAmount();return 0;}
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS Native950TomeOfFrostAcceptance: "+checks+" rune-source, atomic multiplier, full-price and real combat checks");System.exit(0);}
 private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
  Player p=f.player;f.level(Skills.MAGIC,99);f.level(Skills.DEFENCE,99);f.level(Skills.HITPOINTS,99);Native950Magic.verifyCacheBindings();
  Native950MagicBooks.setBook(p,0);Native950Magic.Spell water=Native950Magic.spell(14752),enchant=Native950Magic.spell(14742);
  p.getInventory().items.clear();p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1381));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(18346));
  check(Native950Magic.cost(p,water).length==0,"Air staff and worn Tome supply both elements of Water Bolt");
  check(Native950Magic.wornElementSupply(p)==3,"distinct hand supplies combine without discarding either element");
  p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);f.give(18346,1);check(Native950Magic.cost(p,water)==null,"backpack Tome cannot provide worn water");
  p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(18346));check(Native950Magic.wornElementSupply(p)==0,"Tome forced into mainhand cannot provide offhand water");
  p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1381));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(18346,2));check(Native950Magic.cost(p,water)==null,"invalid stacked offhand has no supply");
  p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(18346,1,false,1));check(Native950Magic.cost(p,water)==null,"forged charge state has no nondegrading Tome supply");
  p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(18347));check(Native950Magic.cost(p,water)==null,"adjacent unrelated cache item cannot supply water");
  p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(18346));p.getInventory().items.clear();f.give(564,20);
  Item[] five=Native950Magic.cost(p,enchant,5);check(five.length==1&&amount(five,564)==5,"multicast supplies water but charges all five catalytic runes");
  check(Native950Magic.cost(p,enchant,0)==null&&Native950Magic.cost(p,enchant,-1)==null&&Native950Magic.cost(p,water,Integer.MAX_VALUE)==null,"invalid and overflowing multipliers refuse before payment");
  p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,null);p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);p.getInventory().items.clear();f.give(4695,10);
  five=Native950Magic.cost(p,water,5);check(five.length==1&&amount(five,4695)==10,"five Water Bolts allocate ten mist runes once across both elements");
  p.getInventory().items.clear();f.give(564,20);f.give(1637,1);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1381));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(18346));
  List<Native950ProductionMenu.Choice> choices=Native950MagicUtility.spellOnItem(p,enchant,1637);check(choices.size()==1,"actual enchant chooser admits offhand-supplied water without backpack water");choices.get(0).start(1);f.run(8);check(f.amount(2550)==1&&f.amount(564)==19,"actual manual enchant always pays full cosmic cost and produces ring of recoil");
  f.give(1637,1);choices=Native950MagicUtility.spellOnItem(p,enchant,1637);p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);choices.get(0).start(1);f.run(8);check(f.amount(2550)==1&&f.amount(564)==19&&f.amount(1637)==1,"removing Tome invalidates a previously priced enchant before consuming or producing");
  p.getActionManager().forceStop();p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(18346));
  Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),ROLLS);NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
  try{c.attach(p);c.register(n,new Native950NpcCombatProfile(12353,1,99,50000,1,1,0,3,3,100,-1,-1,-1,0,0,"Tome fixture",true,true,true,0,0,0,1,-1,null));Native950Abilities.attach(p);Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);Native950GameSettings.set(p,41504,0);Native950GameSettings.set(p,49438,1);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);p.getInventory().items.clear();Native950Abilities.setAdrenaline(p,1000);
   check(Native950Magic.setAutocast(p,14752),"Water Bolt selected with zero rune inventory and two real sources");check(c.attack(p,n)==null,"real Tome combat target admitted");unit=0;Native950ActionBar.command(p,new String[]{"1","Impact"});f.nativeButton(1430,66,-1,-1);f.drain();for(int i=0;i<10&&n.getHitpoints()==50000;i++){Native950Abilities.tick(p);c.beforeMovement();c.afterMovement();f.drain();}check(n.getHitpoints()<50000,"encrypted Impact with a fully supplied empty bill deals actual damage on debit roll");
   Native950CombatRuneCost.Bill bill=Native950CombatRuneCost.capture(p,water);unit=.99;check(bill!=null&&bill.pay(p,ROLLS),"fully supplied spell also admits no-debit boundary");check(!bill.pay(p,ROLLS),"empty bill still cannot be replayed");f.drain();check(f.transport.terminalFailure()==null,"native transport healthy");
  }finally{Native950Abilities.close(p);c.detach(p);c.clear();World.removeNative950Npc(n);}
 }}
}
