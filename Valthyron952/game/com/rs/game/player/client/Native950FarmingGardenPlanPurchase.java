package com.rs.game.player.client;
import com.rs.game.WorldTile;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import java.util.Arrays;import java.util.function.BooleanSupplier;
/** Sydekix's four furniture plans are permanent learned rewards, not backpack items. */
final class Native950FarmingGardenPlanPurchase {
 private Native950FarmingGardenPlanPurchase(){}
 static boolean buy(Player p,NPC npc,int row,BooleanSupplier live){
  if(row<19||row>22||!Native950FarmingGarden.ready(p,npc)||!live.getAsBoolean())return false;Native950FarmingGarden.State s=Native950FarmingGarden.state(p);if(Native950FarmingGarden.refused(p,s,row)!=null)return false;
  int id=63180+row-19;int[] old=Native950ConstructionPlans.snapshot(p);if(old.length>=Native950ConstructionPlans.MAX_PLANS||!Native950ConstructionTables.allPlans().contains(id))return false;
  int[] learned=Arrays.copyOf(old,old.length+1);learned[old.length]=id;Arrays.sort(learned);try{Native950ConstructionPlans.validateSnapshot(learned);}catch(IllegalArgumentException bad){return false;}
  Native950FeatureState before=Native950FeatureState.stored(p),after;Native950FarmingGarden.State next=s.copy();next.favour-=Native950FarmingGarden.cost(row);
  try{after=before.with(Native950FarmingGarden.TAG,Native950FarmingGarden.encode(next));if(!Native950FarmingPlanterPurchase.saveFits(p,after,192))return false;}catch(IllegalArgumentException full){return false;}
  Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return false;Native950Containers.EquipmentChange tx=c.prepareStateCheck();Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();WorldTile at=new WorldTile(p);
  if(!live.getAsBoolean()||!Native950FarmingGarden.ready(p,npc)||p.getControlerManager().getControler()!=controller||p.getRealChannel()!=channel||!at.matches(p)||Native950FeatureState.stored(p)!=before||!Arrays.equals(old,Native950ConstructionPlans.snapshot(p))||Native950FarmingGarden.refused(p,Native950FarmingGarden.state(p),row)!=null||!Native950FarmingPlanterPurchase.saveFits(p,after,192))return false;
  if(tx==null||tx.commit().moved==0)return false;Native950ConstructionPlans.restore(p,learned);after.commit(p);p.sendMessage("You unlock "+Native950FarmingGarden.label(row)+" for "+Native950FarmingGarden.cost(row)+" Crux Eqal favour.");return true;
 }
}
