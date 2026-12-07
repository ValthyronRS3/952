package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.player.Player;import java.util.*;
/** Source rooms and exact published NPC variants. Missing Wiki LP variants are excluded, never invented. */
final class Native950DgBossData {
 static final String KEY="dungeoneering-floor-bosses";static final List<Room> ROOMS=new ArrayList<>();
 static{for(Map<String,String> m:Native950BossDataTable.load(KEY,"rooms.tsv"))ROOMS.add(new Room(m));}
 static final class Room{
  final String key,name;final int minFloor,maxFloor,baseNpc,cx,cy,x,y,entryX,entryY;final int[] ids;
  Room(Map<String,String> m){key=m.get("key");name=m.get("name");minFloor=i(m,"minFloor");maxFloor=i(m,"maxFloor");baseNpc=i(m,"baseNpc");cx=i(m,"chunkX");cy=i(m,"chunkY");x=i(m,"x");y=i(m,"y");entryX=i(m,"entryX");entryY=i(m,"entryY");ids=Arrays.stream(m.get("npcIds").split(",")).mapToInt(Integer::parseInt).toArray();}
  WorldTile source(int x,int y){return new WorldTile(cx*8+x,cy*8+y,0);}WorldTile arrival(){return source(entryX,entryY);}WorldTile home(){return source(x,y);}
  boolean eligible(int floor){return floor>=minFloor&&floor<=maxFloor&&(!(minFloor>=12&&maxFloor==35)||floor<=17||floor>=30);}
  int npc(Player p){int level=p.getSkills().getCombatLevelWithSummoning(),best=ids[0],gap=Integer.MAX_VALUE;for(int id:ids){int n=Math.abs(Native950BossProfiles.row(KEY,id).level-level);if(n<gap){gap=n;best=id;}}return best;}
  Native950BossAreas.Area area(){return Native950BossAreas.rect(cx*8,cy*8,cx*8+15,cy*8+15,0);}
 }
 static Room room(String key){for(Room r:ROOMS)if(r.key.equals(key))return r;throw new IllegalArgumentException(key);}
 static Room select(int floor,Native950BossRandom rng){List<Room> eligible=new ArrayList<>();for(Room r:ROOMS)if(r.eligible(floor))eligible.add(r);if(eligible.isEmpty())throw new IllegalStateException("No boss for floor"+floor);return rng.pick(eligible);}
 static int i(Map<String,String> m,String k){return Integer.parseInt(m.get(k));}
 private Native950DgBossData(){}
}
