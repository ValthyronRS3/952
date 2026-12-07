package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.IntUnaryOperator;

/** Crystal geode37128444: single reward; rare seed/fragment outcomes precede the weighted gem table. */
public final class Native950CrystalGeodes {
 static final int ITEM=29558;
 static IntUnaryOperator random=com.rs.utils.Utils::random;
 private static final Object PENDING=new Object();
 private Native950CrystalGeodes(){}
 static boolean handles(int id,String option){return id==ITEM&&("Shatter".equalsIgnoreCase(option)||"Shatter-all".equalsIgnoreCase(option));}
 static int fragment(Player p){for(int id=28547;id<=28549;id++)if(!p.getInventory().containsItem(id,1)&&!p.getBank().containsItem(id,1))return id;return 28547;}
 static int reward(Player p,int rare,int gem){if(rare<0||rare>=1000||gem<0||gem>=20)throw new IllegalArgumentException();if(rare<2)return 32206;if(rare<7)return fragment(p);return gem<3?1623:gem<6?1621:gem<12?1619:gem<18?1617:1631;}
 @SuppressWarnings("unchecked") static Map<Item,Integer> pending(Player p){Object data=p.getTemporaryAttributtes().get(PENDING);if(data instanceof Map)return (Map<Item,Integer>)data;Map<Item,Integer> map=new IdentityHashMap<>();p.getTemporaryAttributtes().put(PENDING,map);return map;}
 /** All four cache achievements share one counter; reserve its durable journal before consuming the geode. */
 private static Native950FeatureState achievementState(Player p,Native950FeatureState before){
  Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(2932).completion.get(0);
  if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=25||c.ids.length!=1||c.ids[0]!=42420)throw new IllegalStateException("Changed crystal geode achievement binding");
  TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(before.get(Native950AchievementEvents.TAG));int key=2932<<16,previous=journal.getOrDefault(key,0);
  if(previous>=c.target)return before;
  journal.put(key,previous+1);
  return Native950FeatureState.capture(p).with(Native950AchievementEvents.TAG,Native950AchievementEvents.encode(journal));
 }
 static boolean open(Player p,int slot,BooleanSupplier available){
  if(!Native950RunePouches.live(p)||slot<0||slot>=28||!available.getAsBoolean())return false;
  Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=ITEM||item.getAmount()!=1||!Native950Nexus.ordinary(item))return false;
  Native950CrystalTrees.verify();Map<Item,Integer> rolls=pending(p);Set<Item> held=Collections.newSetFromMap(new IdentityHashMap<Item,Boolean>());Collections.addAll(held,p.getInventory().items.getItems());rolls.keySet().retainAll(held);
  Integer result=rolls.get(item);if(result==null){result=reward(p,random.applyAsInt(1000),random.applyAsInt(20));rolls.put(item,result);}
  Item output=new Item(result);Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
  Native950Containers.EquipmentChange plan=c.prepareItemExchange(new int[]{slot},new int[]{ITEM},new int[]{1},new Item[]{output});
  Native950FeatureState before=Native950FeatureState.stored(p),after;
  try{after=achievementState(p,before);}catch(IllegalArgumentException full){p.sendMessage("Your achievement progress could not be saved. Please try again later.");return false;}
  if(!Native950GraceOfTheElves.commit(p,plan,before,after,new Item[]{new Item(ITEM)},new Item[]{output},()->available.getAsBoolean()&&p.getInventory().getItem(slot)==item,()->Native950AchievementEvents.publish(p)))return false;
  rolls.remove(item);p.sendMessage("You shatter the crystal geode and find "+Native950Production.name(result)+".");return true;
 }
 static void item(Player p,int slot,String option){if(!handles(ITEM,option))return;if("Shatter".equalsIgnoreCase(option)){open(p,slot,()->true);return;}
  List<Item> targets=new ArrayList<>();for(Item i:p.getInventory().items.getItems())if(i!=null&&i.getId()==ITEM&&Native950Nexus.ordinary(i))targets.add(i);
  p.getActionManager().setAction(new Action(){int index;final WorldTile origin=new WorldTile(p);final Object owner=p.getRealChannel();
   public boolean start(Player player){return !targets.isEmpty()&&process(player);}
   public boolean process(Player player){return Native950RunePouches.live(player)&&player.getRealChannel()==owner&&origin.matches(player);}
   public int processWithDelay(Player player){if(!process(player)||index>=targets.size())return -1;Item expected=targets.get(index++);int slot=-1;for(int i=0;i<28;i++)if(player.getInventory().getItem(i)==expected){slot=i;break;}return slot>=0&&open(player,slot,()->process(player))&&index<targets.size()?1:-1;}
   public void stop(Player player){}
  });
 }
}
