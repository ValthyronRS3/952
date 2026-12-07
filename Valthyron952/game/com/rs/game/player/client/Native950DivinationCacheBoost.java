package com.rs.game.player.client;
import com.rs.game.player.Player;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntSupplier;

/** Earned Cache exit reward: the existing saved gc.boost deadline keeps running offline.
 * Wiki Guthixian Cache37177947; paired struct29340 and CS4252/11073 varc4625.
 * Native950DivinationLocations applies the third benefit to existing divine trees and supported mining rocks.
 * Stored Power bottles and the other divine-location families remain separate paths.
 */
final class Native950DivinationCacheBoost {
 static final int STRUCT=29340;
 static volatile IntSupplier rolls=()->ThreadLocalRandom.current().nextInt(100);
 private Native950DivinationCacheBoost(){}
 static long expiry(Player p){return p==null?0:Native950Dnd.get(p,"gc.boost");}
 static boolean active(Player p){long left=expiry(p)-Native950Dnd.now();return p!=null&&p.isNative950()&&left>0&&left<=300000;}
 static final class Offer {
  final long until;final int[] costs;
  Offer(Player p,int units,boolean roll){until=active(p)?expiry(p):0;costs=new int[units+1];for(int i=0;i<units;i++)costs[i+1]=costs[i]+(roll&&until>0&&rolls.getAsInt()<10?0:1);}
  int cost(int units){return costs[units];}
  boolean saved(int units){return cost(units)<units;}
  boolean current(Player p,int units){return !saved(units)||expiry(p)==until&&active(p);}
  void complete(Player p,int units){if(saved(units))p.sendMessage("As you completed a Guthixian cache recently, your sign of the porter did not lose a charge.");}
 }
 static Offer prepare(Player p,int units,boolean roll){if(units<0||units>4096)throw new IllegalArgumentException("Cache porter quote size");return new Offer(p,units,roll);}
 static void tick(Player p){
  if(p==null||!p.isNative950()||!Native950BuffBar.mounted(p))return;
  if(!active(p)){Native950BuffBar.clear(p,STRUCT);return;}
  Native950QuestPinFile.verify("/native950/divination-cache-boost-950.properties");
  long ticks=(expiry(p)-Native950Dnd.now()+599)/600;
  Native950BuffBar.until(p,STRUCT,Native950Abilities.clock(p)+ticks);
 }
}
