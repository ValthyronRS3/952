package com.rs.game.player.client;
import com.rs.game.WorldTile;import com.rs.game.item.Item;import com.rs.game.player.Player;import io.netty.channel.embedded.EmbeddedChannel;import java.util.*;import org.junit.*;import static org.junit.Assert.*;
/** Both character inventories commit together or neither changes; no packets or policy callbacks are emitted. */
public class Native950BilateralTransferTest {
 private final EmbeddedChannel firstChannel=new EmbeddedChannel(),secondChannel=new EmbeddedChannel();
 private final Player first=Player.createNative950("transfer-a",new WorldTile(3222,3222,0),firstChannel),second=Player.createNative950("transfer-b",new WorldTile(3223,3222,0),secondChannel);
 private final Native950ItemCatalog catalog=new Native950ItemCatalog(Arrays.asList(new Native950ItemCatalog.Entry(1277,"Sword",false,new String[]{"Wield"},3,1),new Native950ItemCatalog.Entry(1511,"Logs",false,new String[5]),new Native950ItemCatalog.Entry(995,"Coins",true,new String[5])));
 private final Native950Containers left=new Native950Containers(first,catalog),right=new Native950Containers(second,catalog);
 @Before public void active(){first.setActive(true);second.setActive(true);}
 @After public void close(){firstChannel.finishAndReleaseAll();secondChannel.finishAndReleaseAll();}
 private Native950Containers.EquipmentChange plan(Native950Containers c,Item source,Item output){return c.prepareItemExchange(new int[]{0},new int[]{source.getId()},new int[]{source.getAmount()},new Item[]{output});}
 @Test public void modifiedSwapPreservesUuidPerksAndXpExactlyOnce(){
  Item a=Native950ItemStateTest.modified(1277,123.25),b=Native950ItemStateTest.modified(1277,456.5);first.getInventory().items.set(0,a);second.getInventory().items.set(0,b);
  Native950Containers.EquipmentChange x=plan(left,a,b),y=plan(right,b,a);assertTrue(Native950Containers.commitTogether(x,y));
  assertTrue(Native950ItemState.same(b,first.getInventory().getItem(0)));assertTrue(Native950ItemState.same(a,second.getInventory().getItem(0)));
  assertNotSame(a.getInventionData(),second.getInventory().getItem(0).getInventionData());assertFalse(Native950Containers.commitTogether(x,y));assertEquals(0,x.commit().moved);assertEquals(0,y.commit().moved);
 }
 @Test public void eitherStaleSideLeavesBothPlayersUntouched(){
  for(boolean staleFirst:new boolean[]{true,false}){Item a=new Item(995,5),b=new Item(1511,1);first.getInventory().items.set(0,a);second.getInventory().items.set(0,b);
   Native950Containers.EquipmentChange x=plan(left,a,b),y=plan(right,b,a);Item replacement=new Item(staleFirst?995:1511,staleFirst?5:1);
   (staleFirst?first:second).getInventory().items.set(0,replacement);assertFalse(Native950Containers.commitTogether(x,y));
   assertSame(staleFirst?replacement:a,first.getInventory().getItem(0));assertSame(staleFirst?b:replacement,second.getInventory().getItem(0));
  }
 }
 @Test public void eitherNestedMetadataMutationLeavesOtherSideUntouched(){
  Item a=Native950ItemStateTest.modified(1277,1),b=Native950ItemStateTest.modified(1277,2);first.getInventory().items.set(0,a);second.getInventory().items.set(0,b);
  Native950Containers.EquipmentChange x=plan(left,a,b),y=plan(right,b,a);b.getInventionData().getGizmos()[0].getMaterialsUsed()[0][1]=6;
  assertFalse(Native950Containers.commitTogether(x,y));assertSame(a,first.getInventory().getItem(0));assertSame(b,second.getInventory().getItem(0));
 }
 @Test public void duplicateUuidAcrossCharactersBanksPreventsAnyCommit(){
  Item state=Native950ItemStateTest.modified(1277,1);first.getBank().bankTabs=new Item[][]{{state}};second.getBank().bankTabs=new Item[][]{{Native950ItemState.copy(state)}};
  Item a=new Item(995,5),b=new Item(1511,1);first.getInventory().items.set(0,a);second.getInventory().items.set(0,b);
  assertFalse(Native950Containers.commitTogether(plan(left,a,b),plan(right,b,a)));assertSame(a,first.getInventory().getItem(0));assertSame(b,second.getInventory().getItem(0));
 }
 @Test public void unmatchedAmountsOrModifiedPayloadCannotCreateOrDestroyValue(){
  Item a=new Item(995,5),b=Native950ItemStateTest.modified(1277,1);first.getInventory().items.set(0,a);second.getInventory().items.set(0,b);
  assertFalse(Native950Containers.commitTogether(plan(left,a,b),plan(right,b,new Item(995,6))));
  Item changed=Native950ItemState.copy(b);changed.getInventionData().setXp(999);
  assertFalse(Native950Containers.commitTogether(plan(left,a,changed),plan(right,b,a)));assertSame(a,first.getInventory().getItem(0));assertSame(b,second.getInventory().getItem(0));
 }
 @Test public void fullOrClosedDestinationNeverConsumesSource(){
  Item a=new Item(995,5),b=new Item(1511,1);first.getInventory().items.set(0,a);second.getInventory().items.set(0,b);for(int i=1;i<28;i++)second.getInventory().items.set(i,new Item(1511,1));
  Native950Containers.EquipmentChange x=plan(left,a,b),y=right.prepareItemExchange(new int[0],new int[0],new int[0],new Item[]{a});
  assertFalse(Native950Containers.commitTogether(x,y));assertSame(a,first.getInventory().getItem(0));
  y=plan(right,b,a);secondChannel.close();assertFalse(Native950Containers.commitTogether(x,y));assertSame(a,first.getInventory().getItem(0));assertSame(b,second.getInventory().getItem(0));
 }
 @Test public void samePlayerDifferentContainersAndWrongThreadAreRejected()throws Exception{
  Item a=new Item(995,5),b=new Item(1511,1);first.getInventory().items.set(0,a);second.getInventory().items.set(0,b);
  Native950Containers.EquipmentChange x=plan(left,a,b),y=plan(right,b,a);
  assertFalse(Native950Containers.commitTogether(x,x));Native950Containers same=new Native950Containers(first,catalog);assertFalse(Native950Containers.commitTogether(x,plan(same,a,b)));
  java.util.concurrent.atomic.AtomicBoolean result=new java.util.concurrent.atomic.AtomicBoolean(true);Thread thread=new Thread(()->result.set(Native950Containers.commitTogether(x,y)));thread.start();thread.join();assertFalse(result.get());
  assertSame(a,first.getInventory().getItem(0));assertSame(b,second.getInventory().getItem(0));
 }
 @Test public void preflightAndPreviewAreDetachedAndDoNotPublish(){
  Item a=Native950ItemStateTest.modified(1277,23.5),b=new Item(995,7);first.getInventory().items.set(0,a);second.getInventory().items.set(0,b);
  first.getBank().bankTabs=new Item[][]{{new Item(1511,3)}};
  Native950Containers.EquipmentChange x=plan(left,a,b),y=plan(right,b,a);
  Native950Save base=left.saveSnapshot("transfer-a",3200,3201,2);
  Native950Save future=x.previewSave(base),other=y.previewSave(right.saveSnapshot("transfer-b",3202,3203,1));
  assertTrue(Native950Containers.canCommitTogether(x,y));assertSame(a,first.getInventory().getItem(0));assertSame(b,second.getInventory().getItem(0));
  assertEquals(995,future.inventoryIds()[0]);assertEquals(7,future.inventoryAmounts()[0]);assertEquals(3,future.bankAmounts()[0]);assertEquals(3200,future.x());assertEquals(2,future.plane());
  assertEquals(base.skills(),future.skills());assertEquals(base.skillProgress(),future.skillProgress());
  assertEquals(Native950ItemState.capture(a),other.itemStates().at(Native950ItemStates.INVENTORY,0));
  a.getInventionData().setXp(99);assertEquals(23.5,other.itemStates().at(Native950ItemStates.INVENTORY,0).materialize(1277,1).getInventionData().getXp(),0);
  assertNull(x.previewSave(base));assertFalse(Native950Containers.canCommitTogether(x,y));
 }
 @Test public void wrongOwnerOrRetiredPlanHasNoFutureSave(){
  Item a=new Item(995,5),b=new Item(1511,1);first.getInventory().items.set(0,a);second.getInventory().items.set(0,b);
  Native950Containers.EquipmentChange x=plan(left,a,b),y=plan(right,b,a);
  Native950Save base=left.saveSnapshot("transfer-a",3222,3222,0),wrong=right.saveSnapshot("transfer-b",3223,3222,0);
  assertNull(x.previewSave(wrong));assertTrue(Native950Containers.commitTogether(x,y));assertNull(x.previewSave(base));assertFalse(Native950Containers.canCommitTogether(x,y));
 }
 @Test public void balancedGiftCanHaveOnlyOneOfferingPlayer(){
  Item a=new Item(995,5);first.getInventory().items.set(0,a);
  Native950Containers.EquipmentChange x=left.prepareItemExchange(new int[]{0},new int[]{995},new int[]{5},new Item[0]),y=right.prepareItemExchange(new int[0],new int[0],new int[0],new Item[]{a});
  assertTrue(Native950Containers.commitTogether(x,y));assertNull(first.getInventory().getItem(0));assertEquals(5,second.getInventory().getItem(0).getAmount());
 }
}
