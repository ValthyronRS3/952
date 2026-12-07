package com.rs.game.player.client;
import com.rs.game.player.Player;
import java.nio.ByteBuffer;
/** Three independent normal(group)/solo counters and personal bests per dungeon. */
final class Native950EliteDungeonRecords {
 static int count(Player p,String key,int boss,boolean solo){check(boss);return Native950BossState.getInt(p,key,10+boss,solo?1:0);}
 static long best(Player p,String key,int boss,boolean solo){check(boss);int n=Native950BossState.getInt(p,key,10+boss,solo?3:2);return n==0?-1:n-1L;}
 static boolean record(Player p,String key,int boss,int structure,boolean solo,long elapsed){
  check(boss);Native950BossRecords.Boss binding=Native950BossRecords.BOSSES.get(structure);if(binding==null)throw new IllegalArgumentException("Unknown dungeon boss structure");
  int[] f=new int[4];for(int i=0;i<4;i++)f[i]=Native950BossState.getInt(p,key,10+boss,i);int c=solo?1:0,t=solo?3:2;f[c]=(int)Math.min(Integer.MAX_VALUE,(long)f[c]+1);if(elapsed>=0&&elapsed<Integer.MAX_VALUE){int v=(int)elapsed+1;if(f[t]==0||v<f[t])f[t]=v;}
  ByteBuffer b=ByteBuffer.allocate(16);for(int n:f)b.putInt(n);
  try{Native950BossState.Prepared progress=Native950BossState.prepare(p,key,10+boss,b.array());Native950FeatureState next=progress.next;
   if(!solo){Native950BossRecords.State records=Native950BossRecords.read(p);records.kills.put(structure,f[c]);next=next.with(Native950BossRecords.TAG,Native950BossRecords.encode(records));}
   next.commit(p);if(!solo&&p.getRealChannel()!=null)Native950BossRecords.publishBit(p,p.getRealChannel(),binding.killsBit,f[c]);p.sendMessage("Your "+com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(binding.npc).name+" "+(solo?"solo":"group")+" kill count is: "+f[c]+".");return true;
  }catch(IllegalArgumentException full){p.sendMessage("Your Elite Dungeon record could not be saved.");return false;}
 }
 private static void check(int boss){if(boss<0||boss>2)throw new IllegalArgumentException("Dungeon boss must be0..2");}
 private Native950EliteDungeonRecords(){}
}
