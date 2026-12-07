package com.rs.game.player.client;
import java.time.LocalDate;
import com.rs.game.player.Player;
/** Current RS Wiki Module:Rotations/js rev37168688: daily ED1, ED2, ED3 from 2025-08-24 UTC. */
final class Native950EliteDungeonSpotlight {
 static final long ANCHOR=LocalDate.parse("2025-08-24").toEpochDay();
 static int dungeon(long utcMillis){return 1+(int)Math.floorMod(Math.floorDiv(utcMillis,86400000L)-ANCHOR,3);}
 static boolean active(int dungeon){return dungeon(Native950BossClock.utcMillis())==dungeon;}
 static boolean deathDiscount(Player player){
  Native950BossInstances.Session session=Native950BossInstances.of(player);
  if(session==null||!session.instance().containsTile(player))return false;
  String key=session.key();int number="temple-of-aminishi".equals(key)?1:"dragonkin-laboratory".equals(key)?2:"the-shadow-reef".equals(key)?3:0;
  return number>0&&active(number);
 }
 private Native950EliteDungeonSpotlight(){}
}
