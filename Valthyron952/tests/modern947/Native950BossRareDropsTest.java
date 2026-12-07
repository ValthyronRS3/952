package com.rs.game.player.client;
import com.rs.game.item.Item;
import org.junit.*;
import static org.junit.Assert.*;
public class Native950BossRareDropsTest {
 @Test public void weightsAreExactPublishedTables(){assertEquals(128,Native950BossRareDrops.TABLES.get("rare").stream().mapToInt(r->r.weight).sum());assertEquals(1280,Native950BossRareDrops.TABLES.get("super").stream().mapToInt(r->r.weight).sum());}
 @Test public void boundariesChooseFirstAndLastSuperSlots(){Item a=Native950BossRareDrops.choose(Native950BossRandom.scripted(0));assertEquals(1631,a.getId());Item b=Native950BossRareDrops.choose(Native950BossRandom.scripted(.99999,0));assertEquals(2259,b.getId());Item c=Native950BossRareDrops.choose(Native950BossRandom.scripted(.99999));assertEquals(995,c.getId());assertEquals(12500,c.getAmount());}
 @Test public void everyRareWeightHasExactlyItsPublishedSlots(){java.util.Map<Integer,Integer> count=new java.util.HashMap<>();for(int i=0;i<120;i++){Item item=Native950BossRareDrops.choose(Native950BossRandom.scripted((i+.5)/128));count.merge(item.getId(),1,Integer::sum);}assertEquals(Integer.valueOf(16),count.get(1631));assertEquals(Integer.valueOf(12),count.get(987));assertEquals(Integer.valueOf(1),count.get(1305));}
}
