package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.*;
import java.util.*;
import static org.junit.Assert.*;
public class Native950ItemPairTest {
 private final EmbeddedChannel channel=new EmbeddedChannel();
 private final Player p=Player.createNative950("pairtest",new WorldTile(3217,3258,0),channel);
 private final Native950Containers c=new Native950Containers(p,new Native950ItemCatalog(Arrays.asList(
  new Native950ItemCatalog.Entry(1511,"Logs",false,new String[]{"Craft"}),new Native950ItemCatalog.Entry(590,"Tinderbox",false,new String[]{"Use"}),
  new Native950ItemCatalog.Entry(995,"Coins",true,new String[]{"Add to pouch"}))));
 private final Item[] output={new Item(995,1)};
 @After public void close(){channel.finishAndReleaseAll();}
 private Item put(int slot,int id){Item item=new Item(id,1);p.getInventory().items.set(slot,item);return item;}
 @Test public void selectedDuplicatesAreConsumedWhileEarlierIdenticalItemsStayPut(){
  Item earlier=put(0,1511),a=put(7,1511),b=put(8,590);
  assertTrue(c.exchangePairSlots(7,a,1511,1,8,b,590,1,output));assertSame(earlier,p.getInventory().getItem(0));
  assertEquals(1,p.getInventory().getNumberOf(1511));assertEquals(1,p.getInventory().getNumberOf(995));assertEquals(0,p.getInventory().getNumberOf(590));
 }
 @Test public void changedSameIdObjectAndSameObjectAmountAreStale(){
  Item a=put(7,1511),b=put(8,590);put(7,1511);assertFalse(c.exchangePairSlots(7,a,1511,1,8,b,590,1,output));
  p.getInventory().items.set(7,a);a.setAmount(2);assertFalse(c.exchangePairSlots(7,a,1511,1,8,b,590,1,output));assertSame(b,p.getInventory().getItem(8));
 }
 @Test public void modifiedSourceCannotBeFlattenedIntoOrdinaryOutput(){
  Item a=put(7,1511),b=put(8,590);a.setCharges(10);assertFalse(c.exchangePairSlots(7,a,1511,1,8,b,590,1,output));
  assertSame(a,p.getInventory().getItem(7));assertEquals(10,a.getCharges());assertSame(b,p.getInventory().getItem(8));
 }
 @Test public void failedOutputCapacityLeavesBothInputsAndEveryOtherSlotUntouched(){
  for(int i=0;i<28;i++)put(i,1511);Item a=p.getInventory().getItem(7),b=put(8,590);
  assertFalse(c.exchangePairSlots(7,a,1511,1,8,b,590,1,new Item[]{new Item(590,3)}));
  assertSame(a,p.getInventory().getItem(7));assertSame(b,p.getInventory().getItem(8));assertEquals(27,p.getInventory().getNumberOf(1511));
 }
}
