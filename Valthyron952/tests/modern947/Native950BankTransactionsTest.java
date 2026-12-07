package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Bank;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Arrays;
import org.junit.After;
import org.junit.Test;
import static org.junit.Assert.*;

public final class Native950BankTransactionsTest {
    private final EmbeddedChannel channel=new EmbeddedChannel();
    private final Player player=Player.createNative950("bank",new WorldTile(3217,3258,0),channel);
    private final Native950ItemCatalog catalog=new Native950ItemCatalog(Arrays.asList(
        new Native950ItemCatalog.Entry(80001,"Weapon",false,new String[]{null,"Wield"},3,2),
        new Native950ItemCatalog.Entry(80002,"Note",true,new String[]{null,null,null,null,"Drop"}),
        new Native950ItemCatalog.Entry(80003,"Offhand",false,new String[]{null,"Wield"},5,2),
        new Native950ItemCatalog.Entry(80004,"Ammo",true,new String[]{null,"Equip"},13,2)),
        id->new Native950ItemCatalog.Entry(id,"Resource",false,new String[]{null,null,null,null,"Drop"}));
    private final Native950Containers containers=new Native950Containers(player,catalog);
    @After public void cleanup(){channel.finishAndReleaseAll();}

    @Test public void noteCapacityUsesOutputStackAndSourceBankIdentityNeverAliases() {
        player.getBank().bankTabs=new Item[][]{{new Item(80001,50)}};
        for(int slot=0;slot<28;slot++)player.getInventory().items.set(slot,new Item(1,1));
        player.getInventory().items.set(17,null);
        assertEquals(1,containers.withdrawableAmount(0,80001,50));
        assertEquals(50,containers.withdrawableAmount(0,80001,50,80002));
        assertEquals(0,containers.withdraw(0,80002,50,80002).moved);
        assertEquals(50,containers.withdraw(0,80001,50,80002).moved);
        assertEquals(80002,player.getInventory().items.get(17).getId());
        assertEquals(50,player.getInventory().items.get(17).getAmount());
        assertEquals(0,player.getBank().bankTabs[0].length);
        assertEquals(0,containers.withdraw(0,80001,50,80002).moved);
    }
    @Test public void notesMergeIntoFullBagWithCheckedOverflowAndCorrectRemainder() {
        player.getBank().bankTabs=new Item[][]{{new Item(80001,50)}};
        for(int slot=0;slot<28;slot++)player.getInventory().items.set(slot,new Item(1,1));
        player.getInventory().items.set(17,new Item(80002,Integer.MAX_VALUE-7));
        assertEquals(7,containers.withdrawableAmount(0,80001,50,80002));
        assertEquals(7,containers.withdraw(0,80001,50,80002).moved);
        assertEquals(Integer.MAX_VALUE,player.getInventory().items.get(17).getAmount());
        assertEquals(80001,player.getBank().bankTabs[0][0].getId());
        assertEquals(43,player.getBank().bankTabs[0][0].getAmount());
        assertEquals(0,containers.withdraw(0,80001,50,80002).moved);
    }

    @Test public void configuredPresetPackCapacityAcceptsAndSavesAll770Slots() throws Exception {
        // Current CS5777 and the preset-pack flag24930 published by this server display770.
        assertEquals(770,Bank.MAX_BANK_SIZE);
        Item[] rows=new Item[770];for(int slot=0;slot<rows.length;slot++)rows[slot]=new Item(slot+1,1);
        player.getBank().bankTabs=new Item[][]{rows};
        Item carried=new Item(80001,1);player.getInventory().items.set(0,carried);
        assertEquals(0,containers.deposit(0,80001,1).moved);
        assertSame(carried,player.getInventory().items.get(0));
        player.getBank().bankTabs[0][769]=new Item(80001,0);
        assertEquals(1,containers.deposit(0,80001,1).moved);
        assertEquals(770,player.getBank().bankTabs[0].length);
        assertEquals(80001,player.getBank().bankTabs[0][769].getId());
        Native950Save saved=containers.saveSnapshot("bankcapacity",3217,3258,0);
        assertEquals(770,saved.bankIds().length);
        java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);
        decode.setAccessible(true);
        Native950Save restored=(Native950Save)decode.invoke(null,Native950SaveStore.encode(saved),saved.username());
        assertArrayEquals(saved.bankIds(),restored.bankIds());
        assertArrayEquals(saved.bankAmounts(),restored.bankAmounts());
    }
    @Test public void equipmentSubsetCommitsOnceAndKeepsSkippedSlotIdentity() {
        Item weapon=new Item(80001,1),shield=new Item(80003,1),ammo=new Item(80004,800);
        player.getEquipment().getItems().set(3,weapon);player.getEquipment().getItems().set(5,shield);player.getEquipment().getItems().set(13,ammo);
        Native950Containers.EquipmentBankChange change=containers.prepareEquipmentDeposit();
        assertEquals(1,change.include(3).moved);assertEquals(800,change.include(13).moved);
        assertSame(weapon,player.getEquipment().getItems().get(3));assertEquals(0,player.getBank().bankTabs[0].length);
        assertEquals(2,change.commit().moved);assertEquals(0,change.commit().moved);
        assertNull(player.getEquipment().getItems().get(3));assertNull(player.getEquipment().getItems().get(13));
        assertSame(shield,player.getEquipment().getItems().get(5));
        assertEquals(1,bankCount(80001));assertEquals(800,bankCount(80004));
    }
    @Test public void fullBankStillMergesGearAndNeverLosesUnfittingSlotsOrStacks() {
        Item[] bank=new Item[com.rs.game.player.Bank.MAX_BANK_SIZE];for(int slot=0;slot<com.rs.game.player.Bank.MAX_BANK_SIZE;slot++)bank[slot]=new Item(slot+1,1);
        bank[0]=new Item(80001,2);player.getBank().bankTabs=new Item[][]{bank};
        Item shield=new Item(80003,1);player.getEquipment().getItems().set(3,new Item(80001,1));player.getEquipment().getItems().set(5,shield);
        Native950Containers.EquipmentBankChange change=containers.prepareEquipmentDeposit();
        assertEquals(1,change.include(3).moved);assertEquals(0,change.include(5).moved);assertEquals(1,change.commit().moved);
        assertEquals(3,bankCount(80001));assertSame(shield,player.getEquipment().getItems().get(5));
        player.getEquipment().getItems().set(13,new Item(80004,20));player.getBank().bankTabs[0][1]=new Item(80004,Integer.MAX_VALUE-19);
        change=containers.prepareEquipmentDeposit();assertEquals(0,change.include(13).moved);assertEquals(0,change.commit().moved);
        assertEquals(20,player.getEquipment().getItems().get(13).getAmount());assertEquals(Integer.MAX_VALUE-19,bankCount(80004));
    }
    @Test public void equipmentBankCommitRejectsEqualIdentityReplacementAndBankMutation() {
        player.getEquipment().getItems().set(3,new Item(80001,1));
        Native950Containers.EquipmentBankChange change=containers.prepareEquipmentDeposit();change.include(3);
        Item replacement=new Item(80001,1);player.getEquipment().getItems().set(3,replacement);
        assertEquals(0,change.commit().moved);assertSame(replacement,player.getEquipment().getItems().get(3));
        change=containers.prepareEquipmentDeposit();change.include(3);player.getBank().bankTabs=new Item[][]{{new Item(1,1)}};
        assertEquals(0,change.commit().moved);assertSame(replacement,player.getEquipment().getItems().get(3));assertEquals(1,bankCount(1));
    }
    @Test public void nativeBankQuantityQueriesUseTheActiveBankAfterDepositsAndWithdrawals() {
        assertNotNull(player.getBanks());assertTrue(player.getBanks().isEmpty());
        player.getInventory().items.set(17,new Item(80002,20));
        assertEquals(20,containers.deposit(17,80002,20).moved);
        assertEquals(20,bankCount(80002));
        assertEquals(20,player.getBank().getNumberOf(80002));
        assertEquals(20,player.getBank().getNumberOf(new Item(80002,1)));
        assertEquals(0,player.getBank().getNumberOf(80004));
        assertTrue(player.getBank().containsItem(80002,20));
        assertTrue(player.getBank().containsItem(new Item(80002,20)));
        assertFalse(player.getBank().containsItem(80002,21));
        assertFalse(player.getBank().containsItem(80001,1)); // A stored note never proves ownership of an unnoted base.
        assertEquals(7,containers.withdraw(0,80002,7).moved);
        assertEquals(13,player.getBank().getNumberOf(80002));assertEquals(13,bankCount(80002));
        assertTrue(player.getBank().containsItem(80002,13));assertFalse(player.getBank().containsItem(80002,14));
        assertEquals(13,containers.withdraw(0,80002,Integer.MAX_VALUE).moved);
        assertEquals(0,player.getBank().getNumberOf(80002));assertEquals(0,bankCount(80002));
        assertFalse(player.getBank().containsItem(80002,1));
    }

    @Test public void unrelatedBankActorsKeepTheirIdentityThroughDepositWithdrawalAndCompaction() {
        Item ordinary=new Item(80004,12),modified=new Item(80003,1,false,70);
        player.getBank().bankTabs=new Item[][]{{new Item(80002,5),ordinary,modified}};
        player.getInventory().items.set(0,new Item(80001,1));
        assertEquals(1,containers.deposit(0,80001,1).moved);
        assertSame(ordinary,player.getBank().bankTabs[0][1]);assertSame(modified,player.getBank().bankTabs[0][2]);
        assertEquals(2,containers.withdraw(0,80002,2).moved);
        assertSame(ordinary,player.getBank().bankTabs[0][1]);assertSame(modified,player.getBank().bankTabs[0][2]);
        assertEquals(3,containers.withdraw(0,80002,3).moved);
        assertSame(ordinary,player.getBank().bankTabs[0][0]);assertSame(modified,player.getBank().bankTabs[0][1]);
    }

    @Test public void equipmentDepositAndRewardBatchPreserveUnrelatedBankActors() {
        Item untouched=new Item(80003,1,false,70);
        player.getBank().bankTabs=new Item[][]{{untouched}};
        player.getEquipment().getItems().set(3,new Item(80001,1));
        Native950Containers.EquipmentBankChange change=containers.prepareEquipmentDeposit();
        assertEquals(1,change.include(3).moved);assertEquals(1,change.commit().moved);
        assertSame(untouched,player.getBank().bankTabs[0][0]);
        assertEquals(9,containers.receiveBankItems(new Item[]{new Item(80002,9)}).moved);
        assertSame(untouched,player.getBank().bankTabs[0][0]);
    }

    @Test public void modifiedDepositRefillsItsSlotWithoutReplacingOtherActors() {
        Item untouched=new Item(80004,12),modified=new Item(80001,1,false,70);
        player.getBank().bankTabs=new Item[][]{{new Item(80001,0),untouched}};
        player.getInventory().items.set(0,modified);
        assertEquals(1,containers.deposit(0,80001,1).moved);
        assertEquals(2,player.getBank().bankTabs[0].length);
        assertSame(untouched,player.getBank().bankTabs[0][1]);
        assertTrue(Native950ItemState.same(modified,player.getBank().bankTabs[0][0]));
    }

    @Test public void modifiedWithdrawalsLeaveOnlyOneMetadataFreePlaceholderAndRefillItsPosition() {
        Item first=new Item(80001,1,false,35),second=new Item(80001,1,false,70),untouched=new Item(80004,12);
        Native950ItemState firstState=Native950ItemState.capture(first),secondState=Native950ItemState.capture(second);
        player.getBank().bankTabs=new Item[][]{{first,second,untouched}};
        assertEquals(1,containers.withdraw(0,80001,1,80001,true).moved);
        assertEquals(0,player.getBank().bankTabs[0][0].getAmount());
        assertTrue(Native950ItemState.capture(player.getBank().bankTabs[0][0]).isEmpty());
        assertEquals(1,containers.withdraw(1,80001,1,80001,true).moved);
        assertEquals(2,player.getBank().bankTabs[0].length);
        assertSame(untouched,player.getBank().bankTabs[0][1]);
        assertEquals(firstState,Native950ItemState.capture(player.getInventory().items.get(0)));
        assertEquals(secondState,Native950ItemState.capture(player.getInventory().items.get(1)));
        assertEquals(0,containers.withdraw(0,80001,1,80001,true).moved);
        assertEquals(1,containers.deposit(1,80001,1).moved);
        assertEquals(secondState,Native950ItemState.capture(player.getBank().bankTabs[0][0]));
        assertSame(untouched,player.getBank().bankTabs[0][1]);
    }

    @Test public void delayedBankDepositRequiresOriginalItemAndCapturedMetadata() {
        Item selected=new Item(80001,1,false,35),before=Native950ItemState.copy(selected);
        assertTrue(Native950BankHooks.sameSelection(selected,selected,before));
        assertFalse(Native950BankHooks.sameSelection(Native950ItemState.copy(selected),selected,before));
        selected.setCharges(70);
        assertFalse(Native950BankHooks.sameSelection(selected,selected,before));
        assertFalse(Native950BankHooks.sameSelection(null,selected,before));
    }

    @Test public void unrelatedPresetRetainsStoredPlaceholderBesideSameIdModifiedBankItem() {
        player.setActive(true);
        Item placeholder=new Item(80001,0),stored=new Item(80001,1,false,35);
        player.getBank().bankTabs=new Item[][]{{placeholder,stored,new Item(80003,1)}};
        Native950Containers.PresetItem[] carried=new Native950Containers.PresetItem[28];
        carried[0]=new Native950Containers.PresetItem(80003,1,null);
        Native950Containers.PresetChange change=containers.preparePresetLoad(carried,new Native950Containers.PresetItem[19],true,false,id->id);
        assertEquals(1,change.commit().moved);
        assertEquals(2,player.getBank().bankTabs[0].length);
        assertSame(placeholder,player.getBank().bankTabs[0][0]);
        assertSame(stored,player.getBank().bankTabs[0][1]);
        assertEquals(80003,player.getInventory().items.get(0).getId());
    }

    @Test public void presetReturnRefillsPlaceholderWithIncomingModifiedItemWithoutMovingStoredInstance() {
        player.setActive(true);
        Item stored=new Item(80001,1,false,35),incoming=new Item(80001,1,false,70);
        Native950ItemState incomingState=Native950ItemState.capture(incoming);
        player.getBank().bankTabs=new Item[][]{{new Item(80001,0),stored,new Item(80003,1)}};
        player.getInventory().items.set(4,incoming);
        Native950Containers.PresetItem[] carried=new Native950Containers.PresetItem[28];
        carried[0]=new Native950Containers.PresetItem(80003,1,null);
        Native950Containers.PresetChange change=containers.preparePresetLoad(carried,new Native950Containers.PresetItem[19],true,false,id->id);
        assertEquals(1,change.commit().moved);
        assertEquals(2,player.getBank().bankTabs[0].length);
        assertEquals(incomingState,Native950ItemState.capture(player.getBank().bankTabs[0][0]));
        assertSame(stored,player.getBank().bankTabs[0][1]);
        assertNull(player.getInventory().items.get(4));
    }

    @Test public void nativeContainerReadsFollowDirectTransactionsWithoutAnInterfaceRefresh() {
        Bank bank=player.getBank();
        assertEquals(0,bank.getContainerCopy().length);
        player.getInventory().items.set(0,new Item(80002,9));
        assertEquals(9,containers.deposit(0,80002,9).moved);
        assertEquals(9,bank.getContainerCopy()[0].getAmount());
        Item[] sent=bank.getContainerCopy();bank.lastContainerCopy=sent;
        assertEquals(4,containers.withdraw(0,80002,4).moved);
        assertEquals(5,bank.getContainerCopy()[0].getAmount());
        assertSame(sent,bank.lastContainerCopy);assertEquals(9,bank.lastContainerCopy[0].getAmount());
        assertEquals(5,containers.withdraw(0,80002,5).moved);
        assertEquals(0,bank.getContainerCopy().length);
    }

    @Test public void nativeCoreRemovalRejectsInvalidSlotsAndQuantitiesWithoutChangingItems() {
        Bank bank=player.getBank();Item source=new Item(80002,9);
        bank.bankTabs=new Item[][]{{source}};
        assertNull(bank.getRealSlot(-1));assertNull(bank.getItem(new int[]{0,-1}));
        assertFalse(bank.removeItem(-1,1,false,Bank.LEAVE_EMPTY_SLOT));
        assertFalse(bank.removeItem(new int[]{0,1},1,false,Bank.LEAVE_EMPTY_SLOT));
        assertFalse(bank.removeItem(new int[]{0},1,false,Bank.LEAVE_EMPTY_SLOT));
        assertFalse(bank.removeItem(0,-1,false,Bank.LEAVE_EMPTY_SLOT));
        assertFalse(bank.removeItem(0,0,false,Bank.LEAVE_EMPTY_SLOT));
        assertSame(source,bank.bankTabs[0][0]);assertEquals(9,source.getAmount());
    }

    @Test public void nativeCoreRemovalCompactsAndCreatesMetadataFreePlaceholders() {
        Bank bank=player.getBank();Item modified=new Item(80001,1,false,70),untouched=new Item(80004,12);
        bank.bankTabs=new Item[][]{{modified,untouched}};
        bank.removeItem(0,1,false,Bank.LEAVE_PLACE_HOLDER);
        assertEquals(0,bank.bankTabs[0][0].getAmount());
        assertTrue(Native950ItemState.capture(bank.bankTabs[0][0]).isEmpty());
        bank.removeItem(0,0,false,Bank.LEAVE_EMPTY_SLOT);
        assertEquals(1,bank.bankTabs[0].length);assertSame(untouched,bank.bankTabs[0][0]);
        assertEquals(1,containers.withdraw(0,80004,1).moved);
        assertEquals(11,bank.bankTabs[0][0].getAmount());
    }

    @Test public void nativeCorePlaceholderRemovalDoesNotDuplicateOrdinaryRows() {
        Bank bank=player.getBank();Item ordinary=new Item(80001,4);
        bank.bankTabs=new Item[][]{{new Item(80001,1,false,70),ordinary}};
        bank.removeItem(0,1,false,Bank.LEAVE_PLACE_HOLDER);
        assertEquals(1,bank.bankTabs[0].length);assertSame(ordinary,bank.bankTabs[0][0]);
        assertEquals(1,containers.withdraw(0,80001,1).moved);
    }

    @Test public void removeAllNativePlaceholdersLeavesCompactUsableBankAndRetainsActors() {
        Bank bank=player.getBank();Item modified=new Item(80001,1,false,70),ordinary=new Item(80004,12);
        bank.bankTabs=new Item[][]{{new Item(80002,0),modified,new Item(80003,0),ordinary}};
        bank.removeAllPlaceHolders(false);
        assertEquals(2,bank.bankTabs[0].length);assertSame(modified,bank.bankTabs[0][0]);assertSame(ordinary,bank.bankTabs[0][1]);
        assertEquals(1,containers.withdraw(0,80001,1).moved);
        assertSame(ordinary,bank.bankTabs[0][0]);
    }

    @Test public void occupiedGridExchangeUsesFreedBackpackSlotAndRetainsBankRemainder() {
        for(int slot=0;slot<28;slot++)player.getInventory().items.set(slot,new Item(1,1));
        player.getInventory().items.set(9,new Item(80001,1));
        Item untouched=new Item(80004,20);player.getBank().bankTabs=new Item[][]{{new Item(80003,5),untouched}};
        Native950Containers.BankInventoryChange change=exchange(0,80003,9,80001,80001,80003);
        assertEquals(1,change.deposited);assertEquals(1,change.withdrawn);
        assertEquals(80003,change.predictedInventoryId(9));assertEquals(80003,change.predictedBankId(0));
        assertEquals(1,change.commit().moved);assertEquals(0,change.commit().moved);
        assertEquals(80003,player.getInventory().items.get(9).getId());
        assertEquals(4,bankCount(80003));assertEquals(1,bankCount(80001));
        assertSame(untouched,player.getBank().bankTabs[0][2]);
    }

    @Test public void gridExchangeNormalizesDepositedNotesAndWithdrawsNotedTargetAtomically() {
        for(int slot=0;slot<28;slot++)player.getInventory().items.set(slot,new Item(1,1));
        player.getInventory().items.set(9,new Item(80002,7));
        player.getBank().bankTabs=new Item[][]{{new Item(80003,50)}};
        Native950Containers.BankInventoryChange change=exchange(0,80003,9,80002,80001,80004);
        assertEquals(7,change.deposited);assertEquals(50,change.withdrawn);
        assertEquals(80004,change.predictedInventoryId(9));assertEquals(80001,change.predictedBankId(0));
        assertEquals(50,change.commit().moved);
        assertEquals(50,player.getInventory().items.get(9).getAmount());
        assertEquals(7,bankCount(80001));assertEquals(0,bankCount(80003));
        assertEquals(1,player.getBank().bankTabs[0].length);
    }

    @Test public void gridExchangeWithdrawsOnlyOneUnnotedNonStackableEvenWithEmptyBackpack() {
        player.getInventory().items.set(9,new Item(80001,1));
        player.getBank().bankTabs=new Item[][]{{new Item(80003,5)}};
        Native950Containers.BankInventoryChange change=exchange(0,80003,9,80001,80001,80003);
        assertEquals(1,change.withdrawn);assertEquals(1,change.commit().moved);
        assertEquals(4,bankCount(80003));assertEquals(80003,player.getInventory().items.get(9).getId());
        assertEquals(27,player.getInventory().getFreeSlots());
    }

    @Test public void gridExchangeDepositsOnlyDraggedSlotAndKeepsOtherIdenticalBackpackCopies() {
        Item other=new Item(80001,1);player.getInventory().items.set(0,other);
        player.getInventory().items.set(9,new Item(80001,1));
        player.getBank().bankTabs=new Item[][]{{new Item(80002,20)}};
        Native950Containers.BankInventoryChange change=exchange(0,80002,9,80001,80001,80002);
        assertEquals(20,change.commit().moved);assertSame(other,player.getInventory().items.get(0));
        assertEquals(1,bankCount(80001));assertEquals(20,player.getInventory().items.get(9).getAmount());
    }

    @Test public void gridExchangeRetainsModifiedInstancesAndRefillsExistingDepositPlaceholder() {
        Item source=new Item(80001,1,false,70),target=new Item(80003,1,false,55),untouched=new Item(80004,20);
        player.getInventory().items.set(4,source);
        player.getBank().bankTabs=new Item[][]{{target,untouched,new Item(80001,0)}};
        Native950Containers.BankInventoryChange change=exchange(0,80003,4,80001,80001,80003);
        assertEquals(48447,change.predictedBankId(0));
        assertEquals(1,change.commit().moved);
        assertTrue(Native950ItemState.same(target,player.getInventory().items.get(4)));
        assertTrue(Native950ItemState.same(source,player.getBank().bankTabs[0][1]));
        assertSame(untouched,player.getBank().bankTabs[0][0]);assertEquals(2,player.getBank().bankTabs[0].length);
    }

    @Test public void gridExchangeRefusesFullBankWithoutPartialDepositOrWithdrawal() {
        Item[] rows=new Item[Bank.MAX_BANK_SIZE];for(int slot=0;slot<rows.length;slot++)rows[slot]=new Item(slot+1,1);
        Item target=new Item(80003,2),source=new Item(80001,1);rows[0]=target;player.getBank().bankTabs=new Item[][]{rows};
        for(int slot=0;slot<28;slot++)player.getInventory().items.set(slot,new Item(1,1));
        player.getInventory().items.set(9,source);
        Native950Containers.BankInventoryChange change=exchange(0,80003,9,80001,80001,80003);
        assertEquals(0,change.result.moved);assertEquals(0,change.commit().moved);
        assertSame(source,player.getInventory().items.get(9));assertSame(target,player.getBank().bankTabs[0][0]);
        rows[0]=new Item(80002,2);
        change=exchange(0,80002,9,80001,80001,80002);
        assertEquals(2,change.commit().moved);assertEquals(Bank.MAX_BANK_SIZE,player.getBank().bankTabs[0].length);
        assertEquals(80001,player.getBank().bankTabs[0][0].getId());
    }

    @Test public void gridExchangeHonorsPlaceholdersAndExistingStackHeadroom() {
        player.getBank().restoreNativePlaceholders(true);
        player.getInventory().items.set(2,new Item(80001,1));
        player.getInventory().items.set(5,new Item(80002,Integer.MAX_VALUE-3));
        player.getBank().bankTabs=new Item[][]{{new Item(80002,10),new Item(80001,4)}};
        Native950Containers.BankInventoryChange change=exchange(0,80002,2,80001,80001,80002);
        assertEquals(3,change.withdrawn);assertEquals(-1,change.predictedInventoryId(2));assertEquals(3,change.commit().moved);
        assertEquals(7,bankCount(80002));assertEquals(5,bankCount(80001));
        player.getInventory().items.set(2,new Item(80001,1));
        Item source=player.getInventory().items.get(2);
        change=exchange(0,80002,2,80001,80001,80002);
        assertEquals(0,change.commit().moved);assertSame(source,player.getInventory().items.get(2));assertEquals(5,bankCount(80001));
        player.getInventory().items.set(5,null);
        change=exchange(0,80002,2,80001,80001,80002);
        assertEquals(7,change.commit().moved);assertEquals(0,player.getBank().bankTabs[0][0].getAmount());
        assertEquals(6,bankCount(80001));
    }

    @Test public void gridExchangeRejectsControllerMutationAndDuplicateCommit() {
        player.getInventory().items.set(2,new Item(80001,1));
        player.getBank().bankTabs=new Item[][]{{new Item(80002,10)}};
        Native950Containers.BankInventoryChange change=exchange(0,80002,2,80001,80001,80002);
        Item replacement=new Item(80001,1);player.getInventory().items.set(2,replacement);
        assertEquals(0,change.commit().moved);assertSame(replacement,player.getInventory().items.get(2));assertEquals(10,bankCount(80002));
        change=exchange(0,80002,2,80001,80001,80002);
        player.getBank().bankTabs[0][0].setAmount(11);
        assertEquals(0,change.commit().moved);assertSame(replacement,player.getInventory().items.get(2));assertEquals(11,bankCount(80002));
    }

    @Test public void bankDragPlacesOneUnnotedItemInExactChosenEmptySlot() {
        Item untouched=new Item(80004,30);
        player.getBank().bankTabs=new Item[][]{{new Item(80001,5),untouched}};
        Native950Containers.BankInventoryChange change=targetedWithdrawal(0,80001,17,-1,80001);
        assertEquals(1,change.withdrawn);assertEquals(0,change.deposited);
        assertEquals(80001,change.predictedInventoryId(17));assertEquals(80001,change.predictedBankId(0));
        assertEquals(1,change.commit().moved);assertNull(player.getInventory().items.get(0));
        assertEquals(80001,player.getInventory().items.get(17).getId());assertEquals(4,bankCount(80001));
        assertSame(untouched,player.getBank().bankTabs[0][1]);
    }

    @Test public void bankDragMergesNotedOutputWithCheckedHeadroomAndKeepsOtherTargetsUntouched() {
        Item hovered=new Item(80003,1);player.getInventory().items.set(6,hovered);
        player.getInventory().items.set(17,new Item(80002,Integer.MAX_VALUE-2));
        player.getBank().bankTabs=new Item[][]{{new Item(80001,5)}};
        Native950Containers.BankInventoryChange change=targetedWithdrawal(0,80001,17,80002,80002);
        assertEquals(2,change.withdrawn);assertEquals(80003,change.predictedInventoryId(6));
        assertEquals(2,change.commit().moved);assertSame(hovered,player.getInventory().items.get(6));
        assertEquals(Integer.MAX_VALUE,player.getInventory().items.get(17).getAmount());assertEquals(3,bankCount(80001));
        change=targetedWithdrawal(0,80001,17,80002,80002);
        assertEquals(0,change.commit().moved);assertEquals(3,bankCount(80001));
    }

    @Test public void bankDragPreservesModifiedStateAndReportsClearedActorBeforeBankCompaction() {
        Item source=new Item(80001,1,false,70),untouched=new Item(80004,30);
        player.getBank().bankTabs=new Item[][]{{source,untouched}};
        Native950Containers.BankInventoryChange change=targetedWithdrawal(0,80001,17,-1,80001);
        assertEquals(48447,change.predictedBankId(0));assertEquals(1,change.commit().moved);
        assertTrue(Native950ItemState.same(source,player.getInventory().items.get(17)));
        assertSame(untouched,player.getBank().bankTabs[0][0]);assertEquals(0,change.commit().moved);
        player.getInventory().items.set(17,null);player.getBank().bankTabs=new Item[][]{{source}};
        player.getBank().restoreNativePlaceholders(true);
        change=targetedWithdrawal(0,80001,17,-1,80001);
        assertEquals(80001,change.predictedBankId(0));assertEquals(1,change.commit().moved);
        assertEquals(0,player.getBank().bankTabs[0][0].getAmount());assertTrue(Native950ItemState.capture(player.getBank().bankTabs[0][0]).isEmpty());
    }

    @Test public void bankDragRefusesOccupiedIncompatibleTargetAndDuplicateStackWithoutMutation() {
        Item source=new Item(80002,5),target=new Item(80003,1);
        player.getBank().bankTabs=new Item[][]{{source}};player.getInventory().items.set(17,target);
        assertEquals(0,targetedWithdrawal(0,80002,17,80003,80002).commit().moved);
        assertSame(source,player.getBank().bankTabs[0][0]);assertSame(target,player.getInventory().items.get(17));
        player.getInventory().items.set(9,new Item(80002,1));
        assertEquals(0,targetedWithdrawal(0,80002,3,-1,80002).commit().moved);
        assertNull(player.getInventory().items.get(3));assertEquals(5,bankCount(80002));
    }

    @Test public void bankDragRejectsTargetChangedByControllerAfterPreparation() {
        Item source=new Item(80002,5);player.getBank().bankTabs=new Item[][]{{source}};
        Native950Containers.BankInventoryChange change=targetedWithdrawal(0,80002,17,-1,80002);
        Item intervening=new Item(80003,1);player.getInventory().items.set(17,intervening);
        assertEquals(0,change.commit().moved);assertSame(intervening,player.getInventory().items.get(17));
        assertSame(source,player.getBank().bankTabs[0][0]);
    }

    @Test public void modifiedWithdrawalPlaceholderActorSurvivesCanonicalDuplicateRemoval() {
        Item modified=new Item(80001,1,false,70),ordinary=new Item(80001,4);
        player.getBank().bankTabs=new Item[][]{{modified,ordinary}};
        player.getBank().restoreNativePlaceholders(true);
        Native950Containers.BankInventoryChange change=targetedWithdrawal(0,80001,17,-1,80001);
        assertEquals(80001,change.predictedBankId(0));assertEquals(1,change.commit().moved);
        assertTrue(Native950ItemState.same(modified,player.getInventory().items.get(17)));
        assertEquals(1,player.getBank().bankTabs[0].length);assertSame(ordinary,player.getBank().bankTabs[0][0]);
    }

    @Test public void modifiedExchangePlaceholderActorSurvivesDedupWithExistingIncomingStack() {
        Item modified=new Item(80001,1,false,70),ordinary=new Item(80001,4);
        player.getBank().bankTabs=new Item[][]{{modified,ordinary,new Item(80002,7)}};
        player.getBank().restoreNativePlaceholders(true);player.getInventory().items.set(17,new Item(80002,2));
        Native950Containers.BankInventoryChange change=exchange(0,80001,17,80002,80002,80001);
        assertEquals(80001,change.predictedBankId(0));assertEquals(1,change.commit().moved);
        assertTrue(Native950ItemState.same(modified,player.getInventory().items.get(17)));
        assertEquals(2,player.getBank().bankTabs[0].length);assertSame(ordinary,player.getBank().bankTabs[0][0]);
        assertEquals(9,bankCount(80002));
    }

    @Test public void modifiedExchangePlaceholderActorSurvivesDedupWithNewIncomingItem() {
        Item modified=new Item(80001,1,false,70),ordinary=new Item(80001,4);
        player.getBank().bankTabs=new Item[][]{{modified,ordinary}};
        player.getBank().restoreNativePlaceholders(true);player.getInventory().items.set(17,new Item(80003,1));
        Native950Containers.BankInventoryChange change=exchange(0,80001,17,80003,80003,80001);
        assertEquals(80001,change.predictedBankId(0));assertEquals(1,change.commit().moved);
        assertTrue(Native950ItemState.same(modified,player.getInventory().items.get(17)));
        assertEquals(2,player.getBank().bankTabs[0].length);assertEquals(80003,player.getBank().bankTabs[0][0].getId());
        assertSame(ordinary,player.getBank().bankTabs[0][1]);
    }

    private Native950Containers.BankInventoryChange targetedWithdrawal(int bankSlot,int bankId,int inventorySlot,int inventoryId,int withdrawnId) {
        player.setActive(true);
        return containers.prepareBankInventoryWithdrawal(bankSlot,bankId,inventorySlot,inventoryId,withdrawnId);
    }
    private Native950Containers.BankInventoryChange exchange(int bankSlot,int bankId,int inventorySlot,int inventoryId,int depositedId,int withdrawnId) {
        player.setActive(true);
        return containers.prepareBankInventoryExchange(bankSlot,bankId,inventorySlot,inventoryId,depositedId,withdrawnId);
    }
    private int bankCount(int id){for(Item item:player.getBank().bankTabs[0])if(item.getId()==id)return item.getAmount();return 0;}
}
