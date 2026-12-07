package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/** Current 2026 pre-roll rates; reputation no longer changes unique rates. */
final class Native950HeartLoot {
 static final int[] SEALS={37100,37103,37102,37101},SIGILS={37615,37617,37616,37618};
 static Native950BossLoot.Policy policy(int faction){return Native950BossLoot.Policy.custom((b,killed,kit)->{
  List<Player> ranked=new ArrayList<>(kit.ranking().keySet());if(ranked.isEmpty())return;Player winner=ranked.get(0);List<Item> loot=new ArrayList<>(kit.roll("main"));int uniqueCount=faction==0?5:6,denominator=b.hardMode()?179:faction==0?255:256;
  if(kit.random().chance((double)uniqueCount/denominator))loot.addAll(kit.roll("unique"));else if(kit.random().chance(1D/(b.hardMode()?44:64)))loot.addAll(kit.always("essence"));else loot.addAll(kit.roll("common"));
  WorldTile tile=killed==null&&!b.npcs().isEmpty()?new WorldTile(b.npcs().get(0)):killed==null?new WorldTile(winner):new WorldTile(killed);kit.awardAt(winner,tile,loot);
  for(int rank=0;rank<ranked.size();rank++){if(b.hardMode()&&rank>=4)break;Player p=ranked.get(rank);if(sealsNeeded(p,faction))kit.dropAt(p,tile,Collections.singletonList(new Item(SEALS[faction],b.hardMode()?3:kit.random().between(1,2))));}
 });}
 static boolean sealsNeeded(Player p,int faction){for(int f=0;f<4;f++)if(f!=faction&&Native950BSysHeartOfGielinor.reputation(p,f)<2000)return true;return false;}
 /** Sigils are the wiki's explicit exception to practice-mode loot suppression. */
 static void completed(Native950BossFight f,int faction){Native950BossBattle b=f.battle();Map<Player,Integer> ranked=Native950BossLoot.ranking(b,b.manualCredit()?null:f.npc());if(ranked.isEmpty())return;Player winner=ranked.keySet().iterator().next();Native950BossLoot.dropAuthored(b.key().key,winner,new WorldTile(f.npc()),new Item(SIGILS[faction],1));
  if(!b.practice())for(Player p:ranked.keySet()){int flag=1<<(faction+(b.hardMode()?4:0)),old=Native950BossState.getInt(p,Native950BSysHeartOfGielinor.KEY,0,8);if((old&flag)!=0)continue;if(!Native950BossState.setInt(p,Native950BSysHeartOfGielinor.KEY,0,8,old|flag))throw new IllegalStateException("Heart first kill could not be saved");for(int other=0;other<4;other++)if(other!=faction)Native950BSysHeartOfGielinor.addReputation(p,other,b.hardMode()?100:50);}
 }
}
