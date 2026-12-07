package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class Native950RunePouchesTest {
    private static final Item[] NONE=new Item[0];
    static Item pouch(int id,int... values){int count=Native950RunePouches.row(id)[2];int[] ids=new int[count],amounts=new int[count];Arrays.fill(ids,-1);for(int i=0;i<values.length;i+=2){ids[i/2]=values[i];amounts[i/2]=values[i+1];}return Native950RunePouches.with(new Item(id),new Native950RunePouches.Data(ids,amounts));}
    private static void rejects(Runnable r){try{r.run();fail("Expected invalid pouch rejection");}catch(IllegalArgumentException expected){}}
    @Test public void currentCapacityRoundTripsAndContentsHavePhysicalIdentity(){Item p=pouch(52215,554,Integer.MAX_VALUE,555,2,565,3,9075,4);Native950ItemState state=Native950ItemState.capture(p);assertEquals(4,state.encode()[0]);Item restored=Native950ItemState.decode(state.encode()).materialize(52217,1);assertEquals(Integer.MAX_VALUE,Native950RunePouches.data(restored).amount(0));assertEquals(state,Native950ItemState.capture(restored));assertNotNull(state.instanceId());assertNotEquals(state.instanceId(),Native950ItemState.capture(pouch(52215,554,Integer.MAX_VALUE,555,2,565,3,9075,4)).instanceId());}
    @Test public void rejectsInvalidRunesDuplicatesCapacitiesAndMetadataDestinations(){rejects(()->new Native950RunePouches.Data(new int[]{995,-1},new int[]{1,0}));rejects(()->new Native950RunePouches.Data(new int[]{554,554},new int[]{1,1}));rejects(()->new Native950RunePouches.Data(new int[]{554,-1},new int[]{0,0}));rejects(()->new Native950RunePouches.Data(new int[]{554},new int[]{1}));Native950ItemState s=Native950ItemState.capture(pouch(38450,554,100));rejects(()->s.materialize(995,1));rejects(()->s.materialize(38453,1));rejects(()->s.materialize(38451,2));rejects(()->Native950ItemState.decode(Arrays.copyOf(s.encode(),s.encode().length-1)));}
    @Test public void immutableUpdatesPreserveOriginalContents(){Item old=pouch(38450,554,5);Item next=Native950RunePouches.with(old,Native950RunePouches.data(old).with(0,554,4));assertEquals(5,Native950RunePouches.data(old).amount(0));assertEquals(4,Native950RunePouches.data(next).amount(0));assertEquals(Native950ItemState.capture(old).instanceId(),Native950ItemState.capture(next).instanceId());}
    @Test public void usingRunesUnsealsExactPouchAndSupportsHugeStacks(){try(Fixture f=new Fixture()){f.set(0,new Item(38450));f.set(1,new Item(554,Integer.MAX_VALUE));assertTrue(Native950RunePouches.use(f.p,0,38450,1,554));assertNull(f.item(1));assertEquals(38451,f.item(0).getId());assertEquals(Integer.MAX_VALUE,Native950RunePouches.data(f.item(0)).amount(0));}}
    @Test public void fillCapsWithoutOverflowAndLeavesExcess(){try(Fixture f=new Fixture()){f.set(0,pouch(38450,554,Integer.MAX_VALUE-2));f.set(1,new Item(554,10));assertTrue(Native950RunePouches.use(f.p,1,554,0,38451));assertEquals(8,f.item(1).getAmount());assertEquals(Integer.MAX_VALUE,Native950RunePouches.data(f.item(0)).amount(0));}}
    @Test public void cannotFillThirdSmallPouchTypeOrWrongLevel(){try(Fixture f=new Fixture()){Item old=pouch(38450,554,2,555,2);f.set(0,old);f.set(1,new Item(565,4));assertFalse(Native950RunePouches.use(f.p,0,38451,1,565));assertSame(old,f.item(0));f.set(0,new Item(38452));f.p.getSkills().set(Skills.MAGIC,65);assertFalse(Native950RunePouches.use(f.p,0,38452,1,565));assertEquals(4,f.item(1).getAmount());}}
    @Test public void fullBackpackCanRetrieveIntoExistingRuneStack(){try(Fixture f=new Fixture()){f.fill();f.set(0,pouch(38450,554,10));f.set(1,new Item(554,20));assertTrue(Native950RunePouches.withdraw(f.p,0,false));assertEquals(30,f.item(1).getAmount());assertEquals(38450,f.item(0).getId());}}
    @Test public void fullBackpackCannotDestroyStoredRunes(){try(Fixture f=new Fixture()){f.fill();Item old=pouch(38450,554,10);f.set(0,old);assertFalse(Native950RunePouches.withdraw(f.p,0,false));assertSame(old,f.item(0));}}
    @Test public void partialRetrieveKeepsRunesThatCannotFit(){try(Fixture f=new Fixture()){f.fill();f.set(0,pouch(38450,554,10,555,20));f.set(1,new Item(554,Integer.MAX_VALUE-3));assertTrue(Native950RunePouches.withdraw(f.p,0,false));assertEquals(Integer.MAX_VALUE,f.item(1).getAmount());assertEquals(7,Native950RunePouches.data(f.item(0)).amount(0));assertEquals(20,Native950RunePouches.data(f.item(0)).amount(1));}}
    @Test public void emptiedEquippedPouchReturnsToBackpack(){try(Fixture f=new Fixture()){f.p.getEquipment().getItems().set(13,pouch(38452,554,10));assertTrue(Native950RunePouches.withdraw(f.p,13,true));assertNull(f.p.getEquipment().getItem(13));assertEquals(10,f.p.getInventory().getAmountOf(554));assertEquals(1,f.p.getInventory().getAmountOf(38452));}}
    @Test public void emptiedEquippedPouchStaysEquippedWhenFull(){try(Fixture f=new Fixture()){f.fill();f.set(0,new Item(554,10));f.p.getEquipment().getItems().set(13,pouch(38452,554,10));assertTrue(Native950RunePouches.withdraw(f.p,13,true));assertEquals(38452,f.p.getEquipment().getItem(13).getId());assertEquals(20,f.item(0).getAmount());}}
    @Test public void costsPreferLargeThenSmallThenBackpack(){try(Fixture f=new Fixture()){f.set(0,pouch(38450,554,10));f.set(1,pouch(38452,554,4));f.set(2,new Item(554,20));assertTrue(Native950Skilling.exchange(f.p,new Item[]{new Item(554,8)},NONE));assertEquals(38452,f.item(1).getId());assertEquals(6,Native950RunePouches.data(f.item(0)).amount(0));assertEquals(20,f.item(2).getAmount());}}
    @Test public void oneBillCanSpanEquipmentPouchesAndLooseRunes(){try(Fixture f=new Fixture()){f.p.getEquipment().getItems().set(13,pouch(52215,554,2));f.set(0,pouch(38450,554,3));f.set(1,new Item(554,4));assertTrue(Native950Skilling.exchange(f.p,new Item[]{new Item(554,8)},NONE));assertEquals(1,f.p.getInventory().getAmountOf(554));assertEquals(0,Native950RunePouches.stored(f.p,554));}}
    @Test public void missingRuneRollsBackEverySource(){try(Fixture f=new Fixture()){Item p=pouch(38450,554,10);f.set(0,p);assertFalse(Native950Skilling.exchange(f.p,new Item[]{new Item(554,5),new Item(565,1)},NONE));assertSame(p,f.item(0));assertEquals(10,Native950RunePouches.stored(f.p,554));}}
    @Test public void outputCapacityFailureKeepsAllIngredients(){try(Fixture f=new Fixture()){f.fill();Item p=pouch(38450,554,10);f.set(0,p);assertFalse(Native950Skilling.exchange(f.p,new Item[]{new Item(554,1)},new Item[]{new Item(555,1)}));assertSame(p,f.item(0));}}
    @Test public void recipesConsumeLooseTargetAndPouchRunesAtomically(){try(Fixture f=new Fixture()){f.fill();f.set(0,pouch(38450,554,10));f.set(1,new Item(1511));assertTrue(Native950Skilling.exchange(f.p,new Item[]{new Item(554,1),new Item(1511)},new Item[]{new Item(555,1)}));assertEquals(9,Native950RunePouches.stored(f.p,554));assertEquals(1,f.p.getInventory().getAmountOf(555));}}
    @Test public void stalePlanAndRepeatedCommitCannotDuplicateResources(){try(Fixture f=new Fixture()){f.set(0,pouch(38450,554,10));Native950Containers.EquipmentChange plan=Native950RunePouchCosts.plan(f.p,new Item[]{new Item(554,5)},NONE);f.set(0,Native950ItemState.copy(f.item(0)));assertEquals(0,plan.commit().moved);assertEquals(10,Native950RunePouches.stored(f.p,554));plan=Native950RunePouchCosts.plan(f.p,new Item[]{new Item(554,5)},NONE);assertEquals(1,plan.commit().moved);assertEquals(0,plan.commit().moved);assertEquals(5,Native950RunePouches.stored(f.p,554));}}
    @Test public void bankCustodyRetainsSeparatePouchesAndCannotSupplySpells(){try(Fixture f=new Fixture()){f.set(0,pouch(38450,554,10));f.set(1,pouch(38450,554,20));assertEquals(1,f.c.deposit(0,38451,1).moved);assertEquals(1,f.c.deposit(1,38451,1).moved);assertEquals(2,f.p.getBank().bankTabs[0].length);assertEquals(0,Native950RunePouches.stored(f.p,554));assertEquals(1,f.c.withdraw(0,38451,1).moved);assertEquals(10,Native950RunePouches.stored(f.p,554));Native950Save save=f.c.saveSnapshot("pouch-test",3200,3200,0);assertEquals(4,save.itemStates().at(Native950ItemStates.INVENTORY,0).encode()[0]);}}
    @Test public void noMagicLevelAndUnfilledGraspingGiveNoPassive(){try(Fixture f=new Fixture()){f.p.getEquipment().getItems().set(13,pouch(52215,554,10));assertTrue(Native950RunePouches.graspingEquipped(f.p));f.p.getSkills().set(Skills.MAGIC,84);assertFalse(Native950RunePouches.graspingEquipped(f.p));assertEquals(0,Native950RunePouches.stored(f.p,554));f.p.getSkills().set(Skills.MAGIC,99);f.p.getEquipment().getItems().set(13,new Item(52217));assertFalse(Native950RunePouches.graspingEquipped(f.p));}}
    @Test public void controllerVetoCannotSpendStoredOrLooseRunes(){try(Fixture f=new Fixture()){f.set(0,pouch(38450,554,10));f.set(1,new Item(565,10));f.p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return id!=565;}});assertFalse(Native950Skilling.exchange(f.p,new Item[]{new Item(554,5),new Item(565,1)},NONE));assertEquals(10,Native950RunePouches.stored(f.p,554));assertEquals(10,f.item(1).getAmount());}}
    @Test public void callbackReplacingPouchInvalidatesPreparedBill(){try(Fixture f=new Fixture()){f.set(0,pouch(38450,554,10));f.p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){f.set(0,Native950ItemState.copy(f.item(0)));return true;}});assertFalse(Native950Skilling.exchange(f.p,new Item[]{new Item(554,5)},NONE));assertEquals(10,Native950RunePouches.stored(f.p,554));}}
    @Test public void callbackRemovingMagicRequirementRefusesWholeBill(){try(Fixture f=new Fixture()){f.set(0,pouch(38452,554,10));f.p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){f.p.getSkills().set(Skills.MAGIC,1);return true;}});assertFalse(Native950Skilling.exchange(f.p,new Item[]{new Item(554,5)},NONE));assertEquals(10,Native950RunePouches.data(f.item(0)).amount(0));}}
    @Test public void emptyEquippedPouchCanStillBeSavedAndRemoved(){try(Fixture f=new Fixture()){f.fill();f.set(0,new Item(554,10));f.p.getEquipment().getItems().set(13,pouch(38452,554,10));assertTrue(Native950RunePouches.withdraw(f.p,13,true));Native950Save save=f.c.saveSnapshot("pouch-test",3200,3200,0);assertEquals(38452,save.equipmentIds()[13]);f.set(1,null);assertEquals(1,f.c.unequip(13,38452).moved);}}
    @Test public void changingColourOrUpgradingPreservesContentsAndIdentity(){Item large=pouch(38452,554,Integer.MAX_VALUE,555,30,565,50);Item red=Native950RunePouchCrafting.transform(large,44391);assertEquals(44393,red.getId());assertEquals(Native950ItemState.capture(large).instanceId(),Native950ItemState.capture(red).instanceId());Item upgraded=Native950RunePouchCrafting.transform(red,52236);assertEquals(52238,upgraded.getId());assertEquals(4,Native950RunePouches.data(upgraded).size());assertEquals(Integer.MAX_VALUE,Native950RunePouches.data(upgraded).amount(0));assertEquals(50,Native950RunePouches.data(upgraded).amount(2));assertEquals(Native950ItemState.capture(large).instanceId(),Native950ItemState.capture(upgraded).instanceId());}
    @Test public void clothOnlyRemovesGraspingColourAndUpgradeRetainsColour(){assertEquals(-1,Native950RunePouchCrafting.colourTarget(44393,3188));assertEquals(52215,Native950RunePouchCrafting.colourTarget(52238,3188));assertEquals(52236,Native950RunePouchCrafting.upgradeId(44393));assertEquals(52221,Native950RunePouchCrafting.upgradeId(44423));assertEquals(-1,Native950RunePouchCrafting.upgradeId(38451));assertEquals(-1,Native950RunePouchCrafting.colourTarget(44393,1763));}
    @Test public void droppedPouchRetainsContentsOnOwnerPickup(){try(Fixture f=new Fixture()){
        Item source=pouch(38452,554,Integer.MAX_VALUE,565,20);f.set(0,source);
        java.util.List<com.rs.game.item.floor.FloorItem> pile=new ArrayList<>();
        Native950InventoryDrop.Result dropped=Native950InventoryDrop.drop(f.p,f.c,0,38453,t->pile,i->false,i->{});
        assertEquals(1,dropped.moved);assertNull(f.item(0));assertTrue(Native950ItemState.same(source,dropped.groundItem));
        assertEquals(1,Native950GroundPickup.take(f.p,f.c,dropped.groundItem,pile).moved);
        assertTrue(pile.isEmpty());assertTrue(Native950ItemState.same(source,f.item(0)));
        assertEquals(0,Native950GroundPickup.take(f.p,f.c,dropped.groundItem,pile).moved);
    }}
    @Test public void failedGroundPublicationRestoresExactPouch(){try(Fixture f=new Fixture()){
        Item source=pouch(38452,554,40);f.set(0,source);java.util.List<com.rs.game.item.floor.FloorItem> pile=new ArrayList<>();
        assertEquals(0,Native950InventoryDrop.drop(f.p,f.c,0,38453,t->pile,i->false,i->{throw new IllegalStateException("publisher");}).moved);
        assertSame(source,f.item(0));assertTrue(pile.isEmpty());assertEquals(40,Native950RunePouches.stored(f.p,554));
    }}
    @Test public void fullBackpackPickupLeavesPouchOnGround(){try(Fixture f=new Fixture()){
        Item source=pouch(38452,554,40);com.rs.game.item.floor.FloorItem floor=new com.rs.game.item.floor.FloorItem(source,new WorldTile(f.p),f.p,false,true);
        java.util.List<com.rs.game.item.floor.FloorItem> pile=new ArrayList<>();pile.add(floor);f.fill();
        assertEquals(0,Native950GroundPickup.take(f.p,f.c,floor,pile).moved);assertSame(floor,pile.get(0));assertTrue(Native950ItemState.same(source,floor));
    }}
    @Test public void smallPouchDestroyRequiresConfirmationAndRemovesContents(){try(Fixture f=new Fixture()){
        f.set(0,pouch(38450,554,40));f.set(1,pouch(38450,554,80));
        Native950InventoryDestroy.Offer offer=Native950InventoryDestroy.offer(f.p,f.c,0,38451,"Destroy","Runes will be lost.");
        assertNotNull(offer.plan);assertFalse(offer.plan.offersAll);assertEquals(120,Native950RunePouches.stored(f.p,554));
        assertEquals(1,Native950InventoryDestroy.destroy(f.p,f.c,offer.plan,false).destroyed);
        assertNull(f.item(0));assertEquals(80,Native950RunePouches.stored(f.p,554));
        assertEquals(0,Native950InventoryDestroy.destroy(f.p,f.c,offer.plan,false).destroyed);
    }}
    @Test public void changedPouchContentsInvalidateDestroyConfirmation(){try(Fixture f=new Fixture()){
        Item source=pouch(38450,554,40);f.set(0,source);
        Native950InventoryDestroy.Offer offer=Native950InventoryDestroy.offer(f.p,f.c,0,38451,"Destroy",null);
        source.getAttributes().put(com.rs.game.player.TemporaryAttributes.Key.ITEM_RUNE_POUCH_DATA,Native950RunePouches.data(source).with(0,554,80));
        assertEquals(0,Native950InventoryDestroy.destroy(f.p,f.c,offer.plan,false).destroyed);assertEquals(80,Native950RunePouches.stored(f.p,554));
    }}
    static final class Fixture implements AutoCloseable {
        final EmbeddedChannel ch=new EmbeddedChannel();final Player p=Player.createNative950("pouch-test",new WorldTile(3200,3200,0),ch);final Native950Containers c;
        Fixture(){List<Native950ItemCatalog.Entry> entries=new ArrayList<>();for(int id:new int[]{38450,38451,38452,38453,52215,52217})entries.add(new Native950ItemCatalog.Entry(id,"Rune pouch",false,new String[]{"Wear","Check runes","Retrieve runes",null,id==38450||id==38451?"Destroy":"Drop"},id==38453||id==52217?13:-1,id==38453||id==52217?1:0));for(int id:new int[]{554,555,565,9075})entries.add(new Native950ItemCatalog.Entry(id,"Rune",true,new String[]{"Use"}));entries.add(new Native950ItemCatalog.Entry(1511,"Logs",false,new String[]{"Craft"}));c=new Native950Containers(p,new Native950ItemCatalog(entries));p.setActive(true);p.getSkills().set(Skills.MAGIC,99);Native950Skilling.attach(p,c);}
        void set(int slot,Item item){p.getInventory().items.set(slot,item);}Item item(int slot){return p.getInventory().getItem(slot);}void fill(){for(int i=0;i<28;i++)set(i,new Item(1511));}
        public void close(){p.getControlerManager().forceStop();Native950Skilling.detach(p);ch.finishAndReleaseAll();}
    }
}

