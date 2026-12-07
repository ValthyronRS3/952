package com.rs.game.player.client;
import com.rs.game.WorldTile;import com.rs.game.item.Item;import com.rs.game.player.Player;import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;import java.util.function.IntUnaryOperator;import org.junit.*;import static org.junit.Assert.*;

/** Temporary real containers, typed metadata and reference-only preset state; no account files. */
public class Native950BankPresetsTest {
 private EmbeddedChannel channel;private Player p;private Native950Containers c;
 private final IntUnaryOperator identity=id->id,notes=id->id==1512?1511:id;
 @Before public void setup(){
  channel=new EmbeddedChannel();p=Player.createNative950("preset-test",new WorldTile(3222,3222,0),channel);p.setActive(true);
  List<Native950ItemCatalog.Entry> types=new ArrayList<>();
  types.add(new Native950ItemCatalog.Entry(1277,"Sword",false,new String[]{"Wield"},3,1));
  types.add(new Native950ItemCatalog.Entry(1139,"Helmet",false,new String[]{"Wear"},0,1));
  types.add(new Native950ItemCatalog.Entry(995,"Coins",true,new String[5]));
  types.add(new Native950ItemCatalog.Entry(1511,"Logs",false,new String[5]));
  types.add(new Native950ItemCatalog.Entry(1512,"Noted logs",true,new String[5]));
  types.add(new Native950ItemCatalog.Entry(60001,"Prayer potion (4)",false,new String[5]));types.add(new Native950ItemCatalog.Entry(60002,"Prayer potion (3)",false,new String[5])); // BIG8P2 bankui
  for(int id=2000;id<2000+com.rs.game.player.Bank.MAX_BANK_SIZE;id++)types.add(new Native950ItemCatalog.Entry(id,"Resource"+id,false,new String[5]));
  c=new Native950Containers(p,new Native950ItemCatalog(types));Native950Skilling.attach(p,c);
 }
 @After public void close(){Native950Skilling.detach(p);channel.finishAndReleaseAll();}
 private Native950Containers.PresetItem[] inv(){return new Native950Containers.PresetItem[28];}
 private Native950Containers.PresetItem[] eq(){return new Native950Containers.PresetItem[19];}
 private Native950Containers.PresetItem ordinary(int id,int amount){return new Native950Containers.PresetItem(id,amount,null);}
 private Native950Containers.PresetItem exact(Item item){return new Native950Containers.PresetItem(item.getId(),1,Native950ItemState.capture(item).instanceId());}
 private Native950Containers.PresetChange plan(Native950Containers.PresetItem[] inv,Native950Containers.PresetItem[] eq,boolean i,boolean e){return c.preparePresetLoad(inv,eq,i,e,notes);}
 @Test public void ownOccupiedSlotIsValidButTwoHandedOffhandConflictsRemainSymmetric(){
  com.rs.cache.loaders.ItemDefinitions sword=com.rs.cache.loaders.ItemDefinitions.decodeStrict947(1277,new byte[]{2,'S',0,13,3,36,'W','i','e','l','d',0,0},null);
  com.rs.cache.loaders.ItemDefinitions shield=com.rs.cache.loaders.ItemDefinitions.decodeStrict947(1173,new byte[]{2,'S',0,13,5,36,'W','i','e','l','d',0,0},null);
  Native950EquipmentTypes.Type[] types=new Native950EquipmentTypes.Type[19];
  types[3]=Native950EquipmentTypes.fromDefinition(sword,id->true,(d,combat)->2699);
  types[5]=Native950EquipmentTypes.fromDefinition(shield,id->true,(d,combat)->2699);
  assertArrayEquals(new int[]{3},types[3].conflictSlots());assertNull(Native950BankPresets.equipmentConflicts(types));
  sword.equipType=5;types[3]=Native950EquipmentTypes.fromDefinition(sword,id->true,(d,combat)->2699);
  assertNotNull(Native950BankPresets.equipmentConflicts(types));types[5]=null;assertNull(Native950BankPresets.equipmentConflicts(types));
  sword.equipType=-1;shield.equipType=3;types[3]=Native950EquipmentTypes.fromDefinition(sword,id->true,(d,combat)->2699);
  types[5]=Native950EquipmentTypes.fromDefinition(shield,id->true,(d,combat)->2699);assertNotNull(Native950BankPresets.equipmentConflicts(types));
 }
 @Test public void allThreeContainersSwapAtomicallyAndUnchangedItemsRetainIdentity(){
  Item sword=new Item(1277),helmet=new Item(1139),coins=new Item(995,30),logs=new Item(1511,5);
  p.getInventory().items.set(5,sword);p.getInventory().items.set(8,coins);p.getEquipment().getItems().set(0,helmet);p.getBank().bankTabs=new Item[][]{{logs}};
  Native950Containers.PresetItem[] inventory=inv(),equipment=eq();inventory[0]=ordinary(1511,1);inventory[8]=ordinary(995,30);equipment[3]=ordinary(1277,1);
  Native950Containers.PresetChange change=plan(inventory,equipment,true,true);assertEquals(1,change.result.moved);
  assertSame(sword,p.getInventory().getItem(5));assertSame(helmet,p.getEquipment().getItems().get(0));assertEquals(1,change.commit().moved);
  assertEquals(1511,p.getInventory().getItem(0).getId());assertSame(coins,p.getInventory().getItem(8));assertNull(p.getInventory().getItem(5));assertNull(p.getEquipment().getItems().get(0));
  assertEquals(1277,p.getEquipment().getItems().get(3).getId());assertEquals(4,p.getBank().bankTabs[0][0].getAmount());assertEquals(1139,p.getBank().bankTabs[0][1].getId());
  assertEquals(0,change.commit().moved);
 }
 @Test public void fullBankFinalSwapSucceedsWithoutRequiringAnIntermediateEmptySlot(){
  Item[] bank=new Item[com.rs.game.player.Bank.MAX_BANK_SIZE];for(int i=0;i<bank.length;i++)bank[i]=new Item(2000+i);p.getBank().bankTabs=new Item[][]{bank};p.getInventory().items.set(0,new Item(1511));
  Native950Containers.PresetItem[] inventory=inv();inventory[3]=ordinary(2000,1);Native950Containers.PresetChange change=plan(inventory,eq(),true,false);
  assertEquals(1,change.commit().moved);assertEquals(com.rs.game.player.Bank.MAX_BANK_SIZE,p.getBank().bankTabs[0].length);assertEquals(2000,p.getInventory().getItem(3).getId());
  assertSame(bank[1],p.getBank().bankTabs[0][0]);assertEquals(1511,p.getBank().bankTabs[0][com.rs.game.player.Bank.MAX_BANK_SIZE-1].getId());
 }
 @Test public void modifiedReturnRefillsAnExistingZeroPlaceholderEvenWithAFullBank(){
  Item modified=Native950ItemStateTest.modified(1277,10);p.getInventory().items.set(0,modified);
  Item[] bank=new Item[com.rs.game.player.Bank.MAX_BANK_SIZE];bank[0]=new Item(1277,0);for(int i=1;i<com.rs.game.player.Bank.MAX_BANK_SIZE;i++)bank[i]=new Item(2000+i);
  p.getBank().bankTabs=new Item[][]{bank};Native950Containers.PresetChange change=plan(inv(),eq(),true,false);
  assertEquals(1,change.commit().moved);assertNull(p.getInventory().getItem(0));assertEquals(com.rs.game.player.Bank.MAX_BANK_SIZE,p.getBank().bankTabs[0].length);
  assertEquals(Native950ItemState.capture(modified),Native950ItemState.capture(p.getBank().bankTabs[0][0]));assertSame(bank[1],p.getBank().bankTabs[0][1]);
 }
 @Test public void genuinelyFullBankRefusesEveryChange(){
  Item[] bank=new Item[com.rs.game.player.Bank.MAX_BANK_SIZE];for(int i=0;i<com.rs.game.player.Bank.MAX_BANK_SIZE;i++)bank[i]=new Item(2000+i);p.getBank().bankTabs=new Item[][]{bank};Item log=new Item(1511);p.getInventory().items.set(0,log);
  Native950Containers.PresetChange change=plan(inv(),eq(),true,false);assertEquals(0,change.result.moved);assertEquals(0,change.commit().moved);
  assertSame(log,p.getInventory().getItem(0));assertSame(bank,p.getBank().bankTabs[0]);
 }
 @Test public void savedUuidSelectsLatestMetadataAndNeverAnotherSameId(){
  Item first=Native950ItemStateTest.modified(1277,10),second=Native950ItemStateTest.modified(1277,50);p.getBank().bankTabs=new Item[][]{{first,second}};
  Native950Containers.PresetItem saved=exact(first);first.getInventionData().setXp(99);
  Native950Containers.PresetItem[] equipment=eq();equipment[3]=saved;Native950Containers.PresetChange change=plan(inv(),equipment,false,true);
  assertEquals(1,change.commit().moved);assertEquals(99,p.getEquipment().getItems().get(3).getInventionData().getXp(),0);
  assertEquals(Native950ItemState.capture(first),Native950ItemState.capture(p.getEquipment().getItems().get(3)));assertSame(second,p.getBank().bankTabs[0][0]);
 }
 @Test public void missingUuidAndOrdinarySelectorCannotConsumeModifiedSameId(){
  // BIG8P2 bankui: a missing item is reported (partial load), and still never satisfied by a modified same-id item.
  Item modified=Native950ItemStateTest.modified(1277,10);p.getBank().bankTabs=new Item[][]{{modified}};
  Native950Containers.PresetItem[] equipment=eq();equipment[3]=ordinary(1277,1);Native950Containers.PresetChange change=plan(inv(),equipment,false,true);
  assertEquals(1,change.missing.size());assertNull(change.nextEquipment[3]);
  equipment[3]=new Native950Containers.PresetItem(1277,1,UUID.randomUUID());change=plan(inv(),equipment,false,true);
  assertEquals(1,change.missing.size());assertNull(change.nextEquipment[3]);assertEquals(1,change.commit().moved);
  assertSame(modified,p.getBank().bankTabs[0][0]);assertNull(p.getEquipment().getItems().get(3));
 }
 @Test public void duplicateUuidRequestCannotCloneAnItem(){
  // BIG8P2 bankui: the second request for the same identity is missing, never a copy.
  Item modified=Native950ItemStateTest.modified(1277,10);p.getBank().bankTabs=new Item[][]{{modified}};
  Native950Containers.PresetItem[] inventory=inv(),equipment=eq();inventory[0]=exact(modified);equipment[3]=exact(modified);
  Native950Containers.PresetChange change=plan(inventory,equipment,true,true);assertEquals(1,change.missing.size());assertEquals(1,change.commit().moved);
  int copies=0;for(Item i:p.getInventory().items.getItems())if(i!=null&&i.getId()==1277)copies++;
  for(Item i:p.getEquipment().getItems().getItems())if(i!=null&&i.getId()==1277)copies++;for(Item i:p.getBank().bankTabs[0])if(i.getId()==1277&&i.getAmount()>0)copies++;
  assertEquals(1,copies);
 }
 @Test public void everyContainerIdentityAndNestedMetadataMutationMakesTheWholePlanStale(){
  for(int mode=0;mode<4;mode++){
   Item modified=Native950ItemStateTest.modified(1277,10),coins=new Item(995,4),helmet=new Item(1139);
   p.getInventory().items.set(0,coins);p.getEquipment().getItems().set(0,helmet);p.getBank().bankTabs=new Item[][]{{modified}};
   Native950Containers.PresetItem[] equipment=eq();equipment[3]=exact(modified);Native950Containers.PresetChange change=plan(inv(),equipment,true,true);
   if(mode==0)p.getInventory().items.set(0,new Item(995,4));
   if(mode==1)p.getEquipment().getItems().set(0,new Item(1139));
   if(mode==2)p.getBank().bankTabs[0][0]=Native950ItemState.copy(modified);
   if(mode==3)modified.getInventionData().getGizmos()[0].getMaterialsUsed()[0][1]++;
   assertEquals(0,change.commit().moved);assertNull(p.getEquipment().getItems().get(3));assertNotNull(p.getInventory().getItem(0));
  }
 }
 @Test public void notesUseAuthoredBasePoolAndKeepTheSavedOutputIdentity(){
  p.getInventory().items.set(0,new Item(1512,20));p.getBank().bankTabs=new Item[][]{{new Item(1511,10)}};
  Native950Containers.PresetItem[] inventory=inv();inventory[3]=ordinary(1512,28);inventory[4]=ordinary(1511,1);
  assertEquals(1,plan(inventory,eq(),true,false).commit().moved);assertEquals(1512,p.getInventory().getItem(3).getId());assertEquals(28,p.getInventory().getItem(3).getAmount());
  assertEquals(1511,p.getInventory().getItem(4).getId());assertEquals(1,p.getBank().bankTabs[0][0].getAmount());
 }
 @Test public void aTemporaryOverflowCanBeResolvedByTheFinalWithdrawal(){
  p.getInventory().items.set(0,new Item(995,10));p.getBank().bankTabs=new Item[][]{{new Item(995,Integer.MAX_VALUE)}};
  Native950Containers.PresetItem[] inventory=inv();inventory[0]=ordinary(995,10);assertEquals(1,plan(inventory,eq(),true,false).commit().moved);
  assertEquals(Integer.MAX_VALUE,p.getBank().bankTabs[0][0].getAmount());assertEquals(0,plan(inv(),eq(),true,false).result.moved);
 }
 @Test public void disabledPartsAreNotUsedAsHiddenFunding(){
  Item sword=new Item(1277);p.getInventory().items.set(0,sword);Native950Containers.PresetItem[] equipment=eq();equipment[3]=ordinary(1277,1);
  Native950Containers.PresetChange missing=plan(inv(),equipment,false,true);assertEquals(1,missing.missing.size());assertNull(missing.nextEquipment[3]);assertSame(sword,p.getInventory().getItem(0)); // BIG8P2 bankui: reported, not funded
  p.getBank().bankTabs=new Item[][]{{new Item(1277)}};assertEquals(1,plan(inv(),equipment,false,true).commit().moved);assertSame(sword,p.getInventory().getItem(0));
 }
 @Test public void partialStackableTakesWhatThereIsAndLeavesAPlaceholder(){ // BIG8P2 bankui: wiki "Bank preset"
  p.getBank().restoreNativePlaceholders(false);p.getBank().bankTabs=new Item[][]{{new Item(995,50),new Item(1511,1)}};
  Native950Containers.PresetItem[] inventory=inv();inventory[0]=ordinary(995,100);inventory[1]=ordinary(1511,1);inventory[2]=ordinary(1511,1);
  Native950Containers.PresetChange change=plan(inventory,eq(),true,false);assertEquals(1,change.commit().moved);
  assertEquals(50,p.getInventory().getItem(0).getAmount());assertEquals(1511,p.getInventory().getItem(1).getId());assertNull(p.getInventory().getItem(2));
  assertEquals(2,change.missing.size());assertEquals(50,change.missing.get(0).amount);assertEquals(1511,change.missing.get(1).id);
  assertEquals(995,p.getBank().bankTabs[0][0].getId());assertEquals(0,p.getBank().bankTabs[0][0].getAmount());
 }
 @Test public void exactMatchingOffLoadsAnotherModifiedItemOfTheSameId(){ // BIG8P2 bankui: wiki "Bank", Exact Matching
  Item other=Native950ItemStateTest.modified(1277,10);p.getBank().bankTabs=new Item[][]{{other}};
  Native950Containers.PresetItem[] equipment=eq();equipment[3]=new Native950Containers.PresetItem(1277,1,UUID.randomUUID());
  Native950Containers.PresetChange strict=c.preparePresetLoad(inv(),equipment,false,true,notes,id->new int[0],true);
  assertNull(strict.nextEquipment[3]);assertEquals(1,strict.missing.size());
  Native950Containers.PresetChange loose=c.preparePresetLoad(inv(),equipment,false,true,notes,id->new int[0],false);
  assertEquals(1,loose.commit().moved);assertEquals(Native950ItemState.capture(other),Native950ItemState.capture(p.getEquipment().getItems().get(3)));
  assertTrue(loose.missing.isEmpty());
 }
 @Test public void aMissingPotionLoadsAnotherDose(){ // BIG8P2 bankui: "a similar item (such as a different dose potion)"
  p.getBank().bankTabs=new Item[][]{{new Item(60002,2)}};Native950Containers.PresetItem[] inventory=inv();inventory[0]=ordinary(60001,1);inventory[1]=ordinary(60001,1);inventory[2]=ordinary(60001,1);
  Native950Containers.PresetChange change=c.preparePresetLoad(inventory,eq(),true,false,notes,id->id==60001?new int[]{60001,60002}:new int[0]);
  assertEquals(1,change.commit().moved);assertEquals(60002,p.getInventory().getItem(0).getId());assertEquals(60002,p.getInventory().getItem(1).getId());
  assertNull(p.getInventory().getItem(2));assertEquals(1,change.missing.size());assertEquals(60001,change.missing.get(0).id);
 }
 @Test public void withdrawalsPreserveOrRefillZeroPlaceholdersWithoutDuplicatingOrdinaryRows(){
  p.getBank().restoreNativePlaceholders(true);p.getBank().bankTabs=new Item[][]{{new Item(1511,1),new Item(995,0)}};
  Native950Containers.PresetItem[] inventory=inv();inventory[0]=ordinary(1511,1);assertEquals(1,plan(inventory,eq(),true,false).commit().moved);
  assertEquals(2,p.getBank().bankTabs[0].length);assertEquals(0,p.getBank().bankTabs[0][0].getAmount());
  assertEquals(1,plan(inv(),eq(),true,false).commit().moved);assertEquals(2,p.getBank().bankTabs[0].length);assertEquals(1,p.getBank().bankTabs[0][0].getAmount());
 }
 @Test public void forgedFutureStateCannotCreateValueAndClosedSessionsCannotCommit(){
  p.getBank().bankTabs=new Item[][]{{new Item(995,10)}};Native950Containers.PresetItem[] inventory=inv();inventory[0]=ordinary(995,10);
  Native950Containers.PresetChange changed=plan(inventory,eq(),true,false);changed.nextInventory[0]=new Item(995,11);assertEquals(0,changed.commit().moved);
  changed=plan(inventory,eq(),true,false);channel.close();assertEquals(0,changed.commit().moved);assertEquals(10,p.getBank().bankTabs[0][0].getAmount());
 }
 @Test public void savedViewsAreDetachedAndFeatureRoundtripPreservesOnlySelectors(){
  Item modified=Native950ItemStateTest.modified(1277,123.25);p.getInventory().items.set(4,modified);p.getInventory().items.set(8,new Item(995,123));assertNull(Native950BankPresets.save(p,17));
  Native950BankPresets.View view=Native950BankPresets.view(p,17);assertTrue(view.saved);assertEquals(1277,view.inventoryIds[4]);assertEquals(123,view.inventoryAmounts[8]);
  view.inventoryIds[4]=995;assertEquals(1277,Native950BankPresets.view(p,17).inventoryIds[4]);
  byte[] data=Native950FeatureState.stored(p).get(13);assertTrue(data.length<100);assertNull(Native950BankPresets.toggleInventory(p,17));assertFalse(Native950BankPresets.view(p,17).inventoryEnabled);
  Native950FeatureState.put(p,13,data);assertTrue(Native950BankPresets.view(p,17).inventoryEnabled);
  assertNotNull(Native950BankPresets.remove(p,17,false,4,995));assertNull(Native950BankPresets.remove(p,17,false,4,1277));assertEquals(-1,Native950BankPresets.view(p,17).inventoryIds[4]);assertSame(modified,p.getInventory().getItem(4));
  assertNull(Native950BankPresets.reset(p,17));assertFalse(Native950BankPresets.view(p,17).saved);assertSame(modified,p.getInventory().getItem(4));
 }
 @Test public void malformedFeatureAndStorageCapacityFailWithoutMutatingItemsOrOldPresets(){
  Item item=new Item(995,5);p.getInventory().items.set(0,item);assertNull(Native950BankPresets.save(p,0));byte[] good=Native950FeatureState.stored(p).get(13);
  for(byte[] bad:new byte[][]{new byte[0],new byte[]{1},Arrays.copyOf(good,good.length+1),Arrays.copyOf(good,good.length-1)}){
   Native950FeatureState.put(p,13,bad);assertFalse(Native950BankPresets.view(p,0).saved);assertNotNull(Native950BankPresets.save(p,1));assertSame(item,p.getInventory().getItem(0));
  }
  Native950FeatureState.put(p,13,good);Native950FeatureCapacityTestSupport.fill(p,16);
  for(int i=0;i<28;i++)p.getInventory().items.set(i,new Item(2000+i));
  assertNotNull(Native950BankPresets.save(p,1));assertArrayEquals(good,Native950FeatureState.stored(p).get(13));
 }
 @Test public void familiarPresetGapsAndFinalSlotRoundTripWithoutShiftingSelectors(){
  Native950BankFamiliarPreset.State state=new Native950BankFamiliarPreset.State();state.saved=true;
  state.rows.add(new Item(1511,1));while(state.rows.size()<31)state.rows.add(null);state.rows.add(new Item(995,25));
  Native950BankFamiliarPreset.write(p,state);
  assertNull(Native950BankFamiliarPreset.remove(p,0,1511));
  int[][] view=Native950BankFamiliarPreset.view(p);assertEquals(-1,view[0][0]);assertEquals(995,view[0][31]);assertEquals(25,view[1][31]);
  byte[] saved=Native950FeatureState.stored(p).get(Native950BankFamiliarPreset.TAG);
  assertNotNull(Native950BankFamiliarPreset.remove(p,31,1511));assertArrayEquals(saved,Native950FeatureState.stored(p).get(Native950BankFamiliarPreset.TAG));
  assertNull(Native950BankFamiliarPreset.remove(p,31,995));assertTrue(Native950BankFamiliarPreset.saved(p));
  assertEquals(0,Native950BankFamiliarPreset.read(p).rows.size());
 }
 @Test public void familiarPresetVersionOneStillLoadsAndBadGapEncodingIsRejected(){
  java.nio.ByteBuffer legacy=java.nio.ByteBuffer.allocate(15);legacy.put((byte)1).put((byte)1).putInt(1).put((byte)1).putInt(995).putInt(25);
  Native950FeatureState.put(p,Native950BankFamiliarPreset.TAG,legacy.array());
  assertTrue(Native950BankFamiliarPreset.saved(p));assertEquals(25,Native950BankFamiliarPreset.view(p)[1][0]);
  assertNull(Native950BankFamiliarPreset.toggleExact(p));assertFalse(Native950BankFamiliarPreset.exactMatching(p));assertEquals(25,Native950BankFamiliarPreset.view(p)[1][0]);
  byte[] malformed=legacy.array().clone();malformed[0]=2;java.nio.ByteBuffer.wrap(malformed).putInt(7,-1);
  Native950FeatureState.put(p,Native950BankFamiliarPreset.TAG,malformed);assertFalse(Native950BankFamiliarPreset.saved(p));
 }
 @Test public void familiarPresetPreferenceStorageFailureKeepsPreviousFeatureData(){
  Native950FeatureCapacityTestSupport.fill(p,0);
  assertNotNull(Native950BankFamiliarPreset.toggleExact(p));assertTrue(Native950BankFamiliarPreset.exactMatching(p));
  assertNotNull(Native950BankFamiliarPreset.toggle(p,0));assertFalse(Native950BankFamiliarPreset.enabled(p,0));
 }
}
