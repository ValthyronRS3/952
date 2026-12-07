package com.rs.game.player.client;
import com.rs.game.WorldTile;import com.rs.game.item.Item;import com.rs.game.player.Player;import java.io.*;import java.util.*;import java.util.function.BooleanSupplier;
/** The four Farmers' Market plans grant learned furniture directly (individual Wiki plan pages). */
final class Native950FarmingPlanterPurchase {
 private Native950FarmingPlanterPurchase(){}
 static boolean plan(int id){return id>=63131&&id<=63134;}
 static String buy(Player p,Native950PofState farm,Native950PofMarket.Entry e,int count,BooleanSupplier live){
  if(count!=1)return "You can only unlock these furniture plans once.";String reason=e.locked(p,farm);if(reason!=null)return reason;
  if(!Native950Production.Recipe.ready(p)||!live.getAsBoolean())return "You cannot purchase that right now.";
  int[] oldPlans=Native950ConstructionPlans.snapshot(p);if(oldPlans.length>=Native950ConstructionPlans.MAX_PLANS||!Native950ConstructionTables.allPlans().contains(e.output))return "Your furniture plans are unavailable.";
  int[] nextPlans=Arrays.copyOf(oldPlans,oldPlans.length+1);nextPlans[oldPlans.length]=e.output;Arrays.sort(nextPlans);try{Native950ConstructionPlans.validateSnapshot(nextPlans);}catch(IllegalArgumentException bad){return "You have already learned those furniture plans.";}
  Native950FeatureState before=Native950FeatureState.stored(p),after;byte[] saved=before.get(70),farmBytes=farm.encode();Native950PofState next;
  try{if(saved!=null)Native950PofState.decode(saved);next=Native950PofState.decode(farmBytes);}catch(Exception bad){return "Your farm progress is unavailable.";}
  int pouch=Math.min(e.price,farm.beans),left=e.price-pouch;List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();
  for(int slot=0;slot<28&&left>0;slot++){Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=Native950PofData.BEANS||item.getAmount()<1||!Native950ItemState.capture(item).isEmpty())continue;int amount=Math.min(left,item.getAmount());slots.add(slot);ids.add(item.getId());amounts.add(amount);left-=amount;}
  if(left>0)return "You need "+e.price+" beans to buy that.";next.beans-=pouch;
  try{after=before.with(70,next.encode());if(!saveFits(p,after,70))return "Your character cannot save this purchase right now.";}catch(IllegalArgumentException full){return "Your character cannot save this purchase right now.";}
  Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return "Your backpack is unavailable.";
  Native950Containers.EquipmentChange tx=slots.isEmpty()?c.prepareStateCheck():c.prepareItemExchange(Native950PofMarketPurchase.ints(slots),Native950PofMarketPurchase.ints(ids),Native950PofMarketPurchase.ints(amounts),new Item[0]);if(tx==null)return "Your beans have changed.";
  Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();WorldTile origin=new WorldTile(p);
  for(int amount:amounts)if(!p.getControlerManager().canDeleteInventoryItem(Native950PofData.BEANS,amount))return "You cannot spend these beans here.";
  if(!Native950Production.Recipe.ready(p)||!live.getAsBoolean()||p.getControlerManager().getControler()!=controller||p.getRealChannel()!=channel||!origin.matches(p)||Native950FeatureState.stored(p)!=before||!Arrays.equals(farmBytes,farm.encode())||!Arrays.equals(oldPlans,Native950ConstructionPlans.snapshot(p))||e.locked(p,farm)!=null)return "Your purchase has changed; try again.";
  if(!saveFits(p,after,70))return "Your character cannot save this purchase right now.";
  if(tx.commit().moved==0)return "Your beans changed before the purchase completed.";
  Native950ConstructionPlans.restore(p,nextPlans);farm.beans=next.beans;Native950PofState.save(p,farm);return "You unlock "+e.label+" for "+e.price+" beans.";
 }
 /** One new int in the existing bounded plan list; farm changes only currency. Account for a newly inserted farm tag as well. */
 static boolean saveFits(Player p,Native950FeatureState after,int... tags){try{Native950SkillProgress progress=Native950SkillProgress.capture(p);Native950FeatureState merged=progress.features();for(int tag:tags)merged=merged.with(tag,after.get(tag));return (long)progress.encode().length+4+featureBytes(merged)-featureBytes(progress.features())<=Native950SkillProgress.MAX_BYTES;}catch(RuntimeException bad){return false;}}
 private static int featureBytes(Native950FeatureState state){try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);state.encode(out);out.flush();return bytes.size();}catch(IOException impossible){throw new IllegalStateException(impossible);}}
}
