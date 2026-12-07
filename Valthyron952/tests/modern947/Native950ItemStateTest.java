package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.TemporaryAttributes.Key;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.game.player.actions.invention.InventionData.Gizmo;
import com.rs.game.player.actions.invention.InventionData.Perk;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import static org.junit.Assert.*;

public class Native950ItemStateTest {
 @Rule public TemporaryFolder temporary=new TemporaryFolder();
 private final EmbeddedChannel channel=new EmbeddedChannel();
 private final Player player=Player.createNative950("itemstate",new WorldTile(3222,3222,0),channel);
 private final Native950ItemCatalog catalog=new Native950ItemCatalog(Arrays.asList(
  new Native950ItemCatalog.Entry(1277,"Bronze sword",false,new String[]{"Wield"},3,1),
  new Native950ItemCatalog.Entry(995,"Coins",true,new String[]{"Add to pouch"}),
  new Native950ItemCatalog.Entry(1511,"Logs",false,new String[]{"Craft"})));
 private final Native950Containers containers=new Native950Containers(player,catalog);
 @After public void close(){channel.finishAndReleaseAll();}
 static Item modified(int id,double xp){
  Item item=new Item(id,1,false,70);InventionData invention=new InventionData(xp);invention.setOriginalItemId(id);
  Perk perk=new Perk(4,2);perk.setIncreasedChance(true);
  invention.setGizmos(new Gizmo[]{new Gizmo(new Perk[]{perk,null},new int[][]{{3,5},{-1,-1}}),null});
  item.setInventionData(invention);
  item.getAttributes().put(Key.ITEM_CHARGES_DATA,new ChargesData(id,id,id,100,40));
  return item;
 }
 private Native950Save snapshot(){return containers.saveSnapshot("itemstate",3222,3222,0);}
 private static void rejects(Runnable action){try{action.run();fail("Expected item-state refusal");}catch(IllegalArgumentException|IllegalStateException expected){}}
 @Test public void codecRoundTripOwnsAllNestedMutableObjects(){
  Item source=modified(1277,123.25);Native950ItemState state=Native950ItemState.capture(source);
  Item first=state.materialize(1277,1),second=Native950ItemState.copy(first);
  assertEquals(state,Native950ItemState.capture(first));assertEquals(state,Native950ItemState.capture(second));
  assertNotSame(source.getAttributes(),first.getAttributes());
  assertNotSame(first.getInventionData(),second.getInventionData());
  assertNotSame(first.getInventionData().getGizmos()[0],second.getInventionData().getGizmos()[0]);
  first.getInventionData().setXp(999);first.getInventionData().getGizmos()[0].getMaterialsUsed()[0][1]=1;
  first.getInventionData().getGizmos()[0].getPerks()[0].setIncreasedChance(false);
  ((ChargesData)first.getAttributes().get(Key.ITEM_CHARGES_DATA)).setChargesLeft(1);
  assertEquals(state,Native950ItemState.capture(source));assertEquals(state,Native950ItemState.capture(second));
 }
 @Test public void codecRejectsUnknownAttributeAndWrongTypedPayload(){
  Item item=modified(1277,1);item.getAttributes().put(Key.ITEM_INVENTION_DATA,"invalid");
  assertFalse(Native950ItemState.supported(item));rejects(()->Native950ItemState.capture(item));
  Item other=modified(1277,1);Key unknown=null;for(Key key:Key.values())if(key!=Key.ITEM_UUID&&key!=Key.ITEM_INVENTION_DATA&&key!=Key.ITEM_CHARGES_DATA){unknown=key;break;}
  other.getAttributes().put(unknown,"not persisted");assertFalse(Native950ItemState.supported(other));
 }
 @Test public void hybridGizmoShellSurvivesCopiesAndSaveContainers()throws Exception{
  Item item=modified(1277,21);item.getInventionData().getGizmos()[0].setNativeGizmoKind(2);
  Native950ItemState state=Native950ItemState.capture(item);assertEquals(3,state.encode()[0]);
  Item copy=state.materialize(1277,1);assertEquals(2,copy.getInventionData().getGizmos()[0].getNativeGizmoKind());
  copy.getInventionData().getGizmos()[0].setNativeGizmoKind(1);assertNotEquals(state,Native950ItemState.capture(copy));
  player.getInventory().items.set(0,item);containers.deposit(0,1277,1);
  Native950Save saved=snapshot();Native950SaveStore store=new Native950SaveStore(temporary.newFolder().toPath());store.save(saved);
  Native950Save loaded=store.load("itemstate");assertTrue(loaded.changedSections(saved).isEmpty());
  EmbeddedChannel reloadedChannel=new EmbeddedChannel();try{
   Player reloaded=Player.createNative950("itemstate",new WorldTile(3222,3222,0),reloadedChannel);
   Native950Containers restored=new Native950Containers(reloaded,catalog);restored.restore(loaded);restored.withdraw(0,1277,1);
   assertEquals(2,reloaded.getInventory().items.get(0).getInventionData().getGizmos()[0].getNativeGizmoKind());
  }finally{reloadedChannel.finishAndReleaseAll();}
 }
 @Test public void oldGizmoRecordsKeepVersionOneAndUnknownType(){
  Item item=modified(1277,10);Native950ItemState state=Native950ItemState.capture(item);
  assertEquals(1,state.encode()[0]);assertEquals(0,state.materialize(1277,1).getInventionData().getGizmos()[0].getNativeGizmoKind());
 }
 @Test public void typedGizmoPayloadRejectsUnknownOrNoncanonicalShell(){
  Item item=modified(1277,10);item.getInventionData().getGizmos()[0].setNativeGizmoKind(1);
  byte[] bytes=Native950ItemState.capture(item).encode();bytes[35]=4;
  rejects(()->Native950ItemState.decode(bytes));bytes[35]=0;
  rejects(()->Native950ItemState.decode(bytes));
 }
 @Test public void codecRejectsInvalidVersionFlagsTrailingAndStackedMetadata(){
  byte[] valid=Native950ItemState.capture(modified(1277,1)).encode();
  byte[] wrong=valid.clone();wrong[0]=2;rejects(()->Native950ItemState.decode(wrong));
  byte[] flags=valid.clone();flags[21]=4;rejects(()->Native950ItemState.decode(flags));
  rejects(()->Native950ItemState.decode(Arrays.copyOf(valid,valid.length+1)));
  Item stacked=modified(1277,1);stacked.setAmount(2);rejects(()->Native950ItemState.capture(stacked));
 }
 @Test public void codecRejectsNonFiniteXpAndBadMaterialShape(){
  Item item=modified(1277,1);item.getInventionData().setXp(Double.NaN);rejects(()->Native950ItemState.capture(item));
  Item other=modified(1277,1);other.getInventionData().getGizmos()[0].getMaterialsUsed()[0][1]=0;rejects(()->Native950ItemState.capture(other));
 }
 @Test public void chargesOnlyAndEmptyStatesRoundTrip(){
  Item charged=new Item(1277,1,false,35);
  assertEquals(35,Native950ItemState.copy(charged).getCharges());
  assertFalse(Native950ItemState.capture(charged).isEmpty());
  assertTrue(Native950ItemState.capture(new Item(1277,1)).isEmpty());
  assertEquals(0,Native950ItemStates.EMPTY.encode()[2]);
 }
 @Test public void depositsKeepSameIdInstancesDistinctFromOrdinaryStack(){
  Item first=modified(1277,10),second=modified(1277,20);
  player.getInventory().items.set(0,first);player.getInventory().items.set(1,second);player.getInventory().items.set(2,new Item(1277,1));
  assertEquals(1,containers.deposit(0,1277,Integer.MAX_VALUE).moved);
  assertNotNull(player.getInventory().items.get(1));assertNotNull(player.getInventory().items.get(2));
  assertEquals(1,containers.deposit(1,1277,Integer.MAX_VALUE).moved);
  assertEquals(1,containers.deposit(2,1277,Integer.MAX_VALUE).moved);
  assertEquals(3,player.getBank().bankTabs[0].length);
  assertTrue(Native950ItemState.same(first,player.getBank().bankTabs[0][0]));
  assertTrue(Native950ItemState.same(second,player.getBank().bankTabs[0][1]));
  assertNotSame(first,player.getBank().bankTabs[0][0]);snapshot();
 }
 @Test public void ordinaryDepositNeverConsumesModifiedCopy(){
  player.getInventory().items.set(0,new Item(1277,1));Item modified=modified(1277,20);player.getInventory().items.set(1,modified);
  assertEquals(1,containers.deposit(0,1277,Integer.MAX_VALUE).moved);assertSame(modified,player.getInventory().items.get(1));
 }
 @Test public void modifiedWithdrawalIsSingleLosslessAndCannotBecomeNote(){
  Item item=modified(1277,20);player.getBank().bankTabs=new Item[][]{{item}};
  assertEquals(0,containers.withdrawableAmount(0,1277,100,1511));
  assertEquals(0,containers.withdraw(0,1277,100,1511).moved);
  assertEquals(1,containers.withdraw(0,1277,100).moved);
  assertTrue(Native950ItemState.same(item,player.getInventory().items.get(0)));assertNotSame(item,player.getInventory().items.get(0));
  assertEquals(0,containers.withdraw(0,1277,1).moved);
 }
 @Test public void modifiedDepositRefillsPlaceholderAndWithdrawalDoesNotDuplicatePlainRow(){
  Item item=modified(1277,20);player.getInventory().items.set(0,item);
  player.getBank().bankTabs=new Item[][]{{new Item(1277,0),new Item(1511,5)}};
  assertEquals(1,containers.deposit(0,1277,99).moved);assertEquals(2,player.getBank().bankTabs[0].length);
  assertEquals(1,containers.withdraw(0,1277,1,1277,true).moved);assertEquals(0,player.getBank().bankTabs[0][0].getAmount());
  containers.deposit(0,1277,1);player.getBank().bankTabs=new Item[][]{ {player.getBank().bankTabs[0][0],new Item(1277,3)} };
  assertEquals(1,containers.withdraw(0,1277,1,1277,true).moved);assertEquals(1,player.getBank().bankTabs[0].length);
  assertEquals(3,player.getBank().bankTabs[0][0].getAmount());snapshot();
 }
 @Test public void fullBackpackRefusesWithoutTouchingMetadata(){
  Item item=modified(1277,20);player.getBank().bankTabs=new Item[][]{{item}};
  for(int i=0;i<28;i++)player.getInventory().items.set(i,new Item(1511,1));
  assertEquals(0,containers.withdraw(0,1277,1).moved);assertSame(item,player.getBank().bankTabs[0][0]);
 }
 @Test public void equipUnequipAndWornDepositKeepStateAndRejectReplay(){
  Item item=modified(1277,20);player.getInventory().items.set(0,item);
  Native950Containers.EquipmentChange change=containers.prepareEquip(0,1277,new int[0]);
  assertEquals(1,change.commit().moved);assertEquals(0,change.commit().moved);
  assertTrue(Native950ItemState.same(item,player.getEquipment().getItems().get(3)));
  assertEquals(1,containers.unequip(3,1277).moved);assertTrue(Native950ItemState.same(item,player.getInventory().items.get(0)));
  containers.equip(0,1277);Native950Containers.EquipmentBankChange bank=containers.prepareEquipmentDeposit();
  assertEquals(1,bank.include(3).moved);assertEquals(1,bank.commit().moved);assertEquals(0,bank.commit().moved);
  assertTrue(Native950ItemState.same(item,player.getBank().bankTabs[0][0]));
 }
 @Test public void nestedMutationAfterPreparationRejectsWithoutRevertingMutation(){
  Item item=modified(1277,20);player.getInventory().items.set(0,item);
  Native950Containers.EquipmentChange change=containers.prepareEquip(0,1277,new int[0]);
  item.getInventionData().getGizmos()[0].getMaterialsUsed()[0][1]=2;
  assertEquals(0,change.commit().moved);assertSame(item,player.getInventory().items.get(0));assertNull(player.getEquipment().getItems().get(3));
 }
 @Test public void wornDepositDetectsXpMutationAndStateSnapshotsNoticeIt(){
  Item item=modified(1277,20);player.getEquipment().getItems().set(3,item);
  Native950Containers.Snapshot before=containers.equipmentSnapshot();Native950Save saved=snapshot();
  Native950Containers.EquipmentBankChange change=containers.prepareEquipmentDeposit();change.include(3);
  item.getInventionData().setXp(21);
  assertEquals(0,change.commit().moved);assertFalse(before.same(containers.equipmentSnapshot()));
  assertEquals(EnumSet.of(Native950Save.Section.EQUIPMENT,Native950Save.Section.ITEM_STATES),snapshot().changedSections(saved));
 }
 @Test public void ordinaryRecipesNeverConsumeModifiedItemsAndPreserveOtherInstances(){
  Item item=modified(1277,20);player.getInventory().items.set(0,item);player.getInventory().items.set(1,new Item(1511,1));
  assertFalse(containers.consumeItem(1277,1));
  assertFalse(containers.exchangeItems(new Item[]{new Item(1277,1)},new Item[]{new Item(1511,1)}));
  assertTrue(containers.exchangeItems(new Item[]{new Item(1511,1)},new Item[]{new Item(995,2)}));
  assertSame(item,player.getInventory().items.get(0));
 }
 @Test public void duplicateUuidAndStackableMetadataFailBeforeTransfer(){
  Item item=modified(1277,20);player.getInventory().items.set(0,item);player.getInventory().items.set(1,Native950ItemState.copy(item));
  rejects(()->containers.deposit(0,1277,1));assertSame(item,player.getInventory().items.get(0));
  player.getInventory().items.set(1,null);player.getInventory().items.set(0,modified(995,1));rejects(()->containers.deposit(0,995,1));
 }
 @Test public void realStoreRoundTripAndRestorePreserveEveryContainer()throws Exception{
  Item inventory=modified(1277,11),bank=modified(1277,22),equipment=modified(1277,33);
  player.getInventory().items.set(0,inventory);player.getBank().bankTabs=new Item[][]{{bank,modified(1277,44),new Item(1511,0)}};
  player.getEquipment().getItems().set(3,equipment);
  Native950Save original=snapshot();Native950SaveStore store=new Native950SaveStore(temporary.newFolder().toPath());store.save(original);
  Native950Save loaded=store.load("itemstate");assertTrue(loaded.changedSections(original).isEmpty());
  assertEquals(original.itemStates(),loaded.withSkillProgress(Native950SkillProgress.EMPTY).withSections(null,null,null,null,null).itemStates());
  EmbeddedChannel otherChannel=new EmbeddedChannel();try{
   Player other=Player.createNative950("itemstate",new WorldTile(3222,3222,0),otherChannel);Native950Containers restored=new Native950Containers(other,catalog);restored.restore(loaded);
   assertTrue(Native950ItemState.same(inventory,other.getInventory().items.get(0)));
   assertTrue(Native950ItemState.same(bank,other.getBank().bankTabs[0][0]));
   assertTrue(Native950ItemState.same(equipment,other.getEquipment().getItems().get(3)));
   assertNotSame(inventory.getInventionData(),other.getInventory().items.get(0).getInventionData());
  }finally{otherChannel.finishAndReleaseAll();}
 }
 @Test public void corruptMetadataRefusesLoadAndOverwriteWithoutErasingOriginal()throws Exception{
  player.getInventory().items.set(0,modified(1277,11));Native950Save save=snapshot();
  Path directory=temporary.newFolder().toPath();Native950SaveStore store=new Native950SaveStore(directory);store.save(save);
  Path file;try(java.util.stream.Stream<Path> files=Files.list(directory)){file=files.filter(p->p.toString().endsWith(".950")).findFirst().get();}
  byte[] bytes=Files.readAllBytes(file);int countOffset=sectionsOffset(bytes);ByteBuffer b=ByteBuffer.wrap(bytes);int at=countOffset+4;
  for(int i=0;i<6;i++)at+=8+b.getInt(at+4);assertEquals(7,b.getInt(at));bytes[at+8]=99;redigest(bytes);Files.write(file,bytes);
  try{store.load("itemstate");fail("Corrupt metadata was discarded");}catch(IOException expected){}
  try{store.save(save);fail("Corrupt escrow was overwritten");}catch(IOException expected){}
  assertArrayEquals(bytes,Files.readAllBytes(file));
 }
 @Test public void schemaFourStillLoadsAndCannotImpersonateSchemaFive()throws Exception{
  player.getInventory().items.set(0,new Item(1511,1));Native950Save save=snapshot();byte[] current=Native950SaveStore.encode(save);
  int countOffset=sectionsOffset(current),at=countOffset+4;ByteBuffer view=ByteBuffer.wrap(current);
  for(int i=0;i<6;i++)at+=8+view.getInt(at+4);
  byte[] previous=Arrays.copyOf(current,at+32);ByteBuffer.wrap(previous).putInt(8,4).putInt(countOffset,6);redigest(previous);
  java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
  Native950Save loaded=(Native950Save)decode.invoke(null,previous,"itemstate");assertEquals(Native950ItemStates.EMPTY,loaded.itemStates());
  assertArrayEquals(save.inventoryIds(),loaded.inventoryIds());
  ByteBuffer.wrap(current).putInt(8,4);redigest(current);
  try{decode.invoke(null,current,"itemstate");fail("Schema4 accepted schema5 body");}catch(java.lang.reflect.InvocationTargetException expected){assertTrue(expected.getCause() instanceof IOException);}
 }
 @Test public void sparseRowsRejectWrongIdentityAndDuplicateUuid(){
  Item item=modified(1277,1);Item[] inventory=new Item[28];inventory[0]=item;
  Native950ItemStates states=Native950ItemStates.capture(inventory,new Item[0],new Item[19]);
  int[] ids=new int[28],amounts=new int[28];Arrays.fill(ids,-1);ids[0]=1511;amounts[0]=1;
  rejects(()->states.validate(new int[][]{ids,new int[0],new int[19]},new int[][]{amounts,new int[0],new int[19]}));
  inventory[1]=Native950ItemState.copy(item);Native950ItemStates duplicated=Native950ItemStates.capture(inventory,new Item[0],new Item[19]);
  ids[0]=1277;ids[1]=1277;amounts[1]=1;
  rejects(()->duplicated.validate(new int[][]{ids,new int[0],new int[19]},new int[][]{amounts,new int[0],new int[19]}));
 }
 @Test public void returnedBytesCannotMutateFrozenState(){
  Native950ItemState state=Native950ItemState.capture(modified(1277,1));byte[] original=state.encode();byte[] bytes=state.encode();bytes[0]=99;
  assertArrayEquals(original,state.encode());Item decoded=state.materialize(1277,1);decoded.getInventionData().setXp(2);
  assertArrayEquals(original,state.encode());
 }
 @Test public void delayedQuantityReplyRejectsChangedMetadataAndRetiresPrompt(){
  player.getBank().bankTabs=new Item[][]{{modified(1277,11)}};
  Native950QuantityInput input=new Native950QuantityInput(()->{});
  assertTrue(input.beginWithdraw(3,0,1277,containers.bankSnapshot()));
  player.getBank().bankTabs[0][0].getInventionData().setXp(12);
  assertNull(input.consume(99,3,containers.bankSnapshot(),(slot,count)->count));
  assertFalse(input.active());assertNull(input.consume(99,3,containers.bankSnapshot(),(slot,count)->count));
 }
 @Test public void depositQuantityCountsOnlySelectedModifiedInstance(){
  player.getInventory().items.set(0,modified(1277,11));player.getInventory().items.set(1,modified(1277,12));player.getInventory().items.set(2,new Item(1277,1));
  Native950QuantityInput input=new Native950QuantityInput(()->{});
  assertTrue(input.beginDeposit(3,0,1277,containers.inventorySnapshot()));
  Native950QuantityInput.Accepted accepted=input.consume(99,3,containers.inventorySnapshot(),(slot,count)->count);
  assertNotNull(accepted);assertEquals(1,accepted.amount);assertEquals(1,accepted.requested);
  assertTrue(input.beginDeposit(3,2,1277,containers.inventorySnapshot()));
  assertEquals(1,input.consume(99,3,containers.inventorySnapshot(),(slot,count)->count).amount);
 }
 @Test public void maximumBoundedSectionFitsAndRoundTripsAboveOldFileCeiling()throws Exception{
  Item[][] items={new Item[Native950Save.INVENTORY_SIZE],new Item[Native950Save.BANK_CAPACITY],new Item[Native950Save.EQUIPMENT_SIZE]};
  int[][] ids={new int[items[0].length],new int[items[1].length],new int[items[2].length]},amounts={new int[items[0].length],new int[items[1].length],new int[items[2].length]};
  for(int c=0;c<3;c++)for(int slot=0;slot<items[c].length;slot++){
   Item item=modified(1277,123);Gizmo gizmo=new Gizmo(new Perk[]{new Perk(4,2),new Perk(5,3)},new int[][]{{1,5},{2,5},{3,5},{4,5},{5,5},{6,5},{7,5},{8,5},{9,5}});
   gizmo.setNativeGizmoKind(3);
   item.getInventionData().setGizmos(new Gizmo[]{gizmo,gizmo});items[c][slot]=item;ids[c][slot]=1277;amounts[c][slot]=1;
  }
  Native950Save save=new Native950Save("itemstate",3222,3222,0,ids[0],amounts[0],ids[1],amounts[1],ids[2],amounts[2],false,
          null,null,null,null,null,Native950SkillProgress.EMPTY,Native950ItemStates.capture(items[0],items[1],items[2]));
  assertTrue(save.itemStates().encode().length>131072);
  byte[] encoded=Native950SaveStore.encode(save);assertTrue(encoded.length>65536);assertTrue(encoded.length<=Native950SaveStore.MAX_FILE_SIZE);
  java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
  assertTrue(((Native950Save)decode.invoke(null,encoded,"itemstate")).changedSections(save).isEmpty());
 }
 @Test public void fullModifiedBankRoundTripsAndLastSlotMetadataMarksBankDirty()throws Exception{
  Item[] bank=new Item[Native950Save.BANK_CAPACITY];
  for(int slot=0;slot<bank.length;slot++)bank[slot]=modified(1277,slot);
  player.getBank().bankTabs=new Item[][]{bank};
  for(int slot=0;slot<Native950Save.INVENTORY_SIZE;slot++)player.getInventory().items.set(slot,modified(1277,1000+slot));
  player.getEquipment().getItems().set(3,modified(1277,2000));
  Native950Save before=snapshot();
  bank[bank.length-1].getInventionData().setXp(3000);
  Native950Save after=snapshot();
  assertEquals(EnumSet.of(Native950Save.Section.BANK,Native950Save.Section.ITEM_STATES),after.changedSections(before));
  Native950SaveStore store=new Native950SaveStore(temporary.newFolder().toPath());store.save(after);
  Native950Save loaded=store.load("itemstate");assertTrue(loaded.changedSections(after).isEmpty());
  EmbeddedChannel reloadedChannel=new EmbeddedChannel();try{
   Player reloaded=Player.createNative950("itemstate",new WorldTile(3222,3222,0),reloadedChannel);
   Native950Containers restored=new Native950Containers(reloaded,catalog);restored.restore(loaded);
   assertEquals(bank.length,reloaded.getBank().bankTabs[0].length);
   for(int slot=0;slot<bank.length;slot++)assertTrue(Native950ItemState.same(bank[slot],reloaded.getBank().bankTabs[0][slot]));
   for(int slot=0;slot<Native950Save.INVENTORY_SIZE;slot++)assertTrue(Native950ItemState.same(player.getInventory().items.get(slot),reloaded.getInventory().items.get(slot)));
   assertTrue(Native950ItemState.same(player.getEquipment().getItems().get(3),reloaded.getEquipment().getItems().get(3)));
  }finally{reloadedChannel.finishAndReleaseAll();}
 }
 @Test public void degradationDustSentinelIsPreservedButOtherNegativeIdsAreRejected(){
  Item item=modified(1277,1);ChargesData charges=(ChargesData)item.getAttributes().get(Key.ITEM_CHARGES_DATA);
  charges.setBrokenId(-1);Item restored=Native950ItemState.copy(item);assertEquals(-1,restored.getChargesData().getBrokenId());
  charges.setBrokenId(-2);rejects(()->Native950ItemState.capture(item));
 }
 @Test public void typedExactExchangeTransformsSelectedObjectOnceAndPreservesUntouchedClaims(){
  Item plain=new Item(1277,1),untouched=new Item(1277,1);player.getInventory().items.set(0,untouched);player.getInventory().items.set(1,plain);
  player.getInventory().items.set(2,new Item(995,2));Item output=modified(1277,12);
  Native950Containers.EquipmentChange tx=containers.prepareItemExchange(new int[]{1,2},new int[]{1277,995},new int[]{1,1},new Item[]{output});
  assertEquals(1,tx.commit().moved);assertEquals(0,tx.commit().moved);assertSame(untouched,player.getInventory().items.get(0));
  assertTrue(Native950ItemState.same(output,player.getInventory().items.get(1)));assertEquals(1,player.getInventory().items.get(2).getAmount());
 }
 @Test public void typedExchangeRejectsDuplicateUuidAndControllerReplacement(){
  Item original=modified(1277,1);player.getInventory().items.set(0,original);player.getInventory().items.set(1,new Item(1511,1));
  Native950Containers.EquipmentChange duplicate=containers.prepareItemExchange(new int[]{1},new int[]{1511},new int[]{1},new Item[]{original});
  assertEquals(0,duplicate.commit().moved);assertSame(original,player.getInventory().items.get(0));
  Item output=Native950ItemState.copy(original);output.getInventionData().setXp(2);
  Native950Containers.EquipmentChange tx=containers.prepareItemExchange(new int[]{0},new int[]{1277},new int[]{1},new Item[]{output});
  original.getInventionData().setXp(3);assertEquals(0,tx.commit().moved);assertEquals(3,original.getInventionData().getXp(),0);
 }
 @Test public void externalTypedOutputStagesWithoutInputsAndPreservesUntouchedInstances(){
  Item untouched=new Item(1511,1);player.getInventory().items.set(0,untouched);Item output=modified(1277,321.25);
  Native950Containers.EquipmentChange tx=containers.prepareItemExchange(new int[0],new int[0],new int[0],new Item[]{output});
  assertEquals(1,tx.result.moved);assertNull(player.getInventory().getItem(1));
  output.getInventionData().setXp(999);
  assertEquals(1,tx.commit().moved);assertSame(untouched,player.getInventory().getItem(0));
  assertEquals(321.25,player.getInventory().getItem(1).getInventionData().getXp(),0);assertEquals(0,tx.commit().moved);
 }
 @Test public void externalOutputFullInventoryCannotPartiallyDeliver(){
  for(int i=0;i<27;i++)player.getInventory().items.set(i,new Item(1511,1));
  Native950Containers.EquipmentChange tx=containers.prepareItemExchange(new int[0],new int[0],new int[0],new Item[]{new Item(1277,1),new Item(1511,1)});
  assertEquals(0,tx.result.moved);assertEquals(0,tx.commit().moved);assertNull(player.getInventory().getItem(27));
  player.getInventory().items.set(27,new Item(995,5));
  tx=containers.prepareItemExchange(new int[0],new int[0],new int[0],new Item[]{new Item(995,7)});
  assertEquals(1,tx.commit().moved);assertEquals(12,player.getInventory().getItem(27).getAmount());
 }
 @Test public void externalOutputRechecksWholeStateBeforeCommit(){
  Item current=modified(1277,1);player.getInventory().items.set(0,current);
  Native950Containers.EquipmentChange tx=containers.prepareItemExchange(new int[0],new int[0],new int[0],new Item[]{new Item(1511,1)});
  current.getInventionData().setXp(2);assertEquals(0,tx.commit().moved);assertNull(player.getInventory().getItem(1));
  tx=containers.prepareItemExchange(new int[0],new int[0],new int[0],new Item[]{new Item(1511,1)});
  Item replacement=Native950ItemState.copy(current);player.getInventory().items.set(0,replacement);
  assertEquals(0,tx.commit().moved);assertSame(replacement,player.getInventory().getItem(0));assertNull(player.getInventory().getItem(1));
 }
 @Test public void externalOutputRejectsDuplicateIdentityAndEmptyTransfer(){
  Item current=modified(1277,1);player.getInventory().items.set(0,current);
  assertEquals(0,containers.prepareItemExchange(new int[0],new int[0],new int[0],new Item[]{current}).commit().moved);
  assertEquals(0,containers.prepareItemExchange(new int[0],new int[0],new int[0],new Item[0]).commit().moved);
 }
 @Test public void externalStackOutputNeverErasesExistingOrCallbackAddedMetadata(){
  Item coins=modified(995,123);player.getInventory().items.set(0,coins);
  rejects(()->containers.prepareItemExchange(new int[0],new int[0],new int[0],new Item[]{new Item(995,2)}));
  assertSame(coins,player.getInventory().getItem(0));assertEquals(123,coins.getInventionData().getXp(),0);assertNull(player.getInventory().getItem(1));
  coins=new Item(995,1);player.getInventory().items.set(0,coins);
  Native950Containers.EquipmentChange tx=containers.prepareItemExchange(new int[0],new int[0],new int[0],new Item[]{new Item(995,2)});
  coins.setInventionData(new InventionData(456));assertEquals(0,tx.commit().moved);assertSame(coins,player.getInventory().getItem(0));assertEquals(1,coins.getAmount());assertEquals(456,coins.getInventionData().getXp(),0);
 }
 @Test public void stateOnlyClaimRechecksIdentityAndCannotReplay(){
  Item current=new Item(1511,1);player.getInventory().items.set(0,current);
  Native950Containers.EquipmentChange tx=containers.prepareStateCheck();assertEquals(1,tx.commit().moved);assertEquals(0,tx.commit().moved);assertSame(current,player.getInventory().getItem(0));
  tx=containers.prepareStateCheck();Item replacement=new Item(1511,1);player.getInventory().items.set(0,replacement);
  assertEquals(0,tx.commit().moved);assertSame(replacement,player.getInventory().getItem(0));
 }
 private static int sectionsOffset(byte[] bytes){
  ByteBuffer b=ByteBuffer.wrap(bytes);int at=20+b.getInt(16)+12;
  for(int i=0;i<3;i++)at+=4+b.getInt(at)*8;
  return at+1;
 }
 private static void redigest(byte[] bytes)throws Exception{
  byte[] hash=MessageDigest.getInstance("SHA-256").digest(Arrays.copyOf(bytes,bytes.length-32));System.arraycopy(hash,0,bytes,bytes.length-32,32);
 }
}
