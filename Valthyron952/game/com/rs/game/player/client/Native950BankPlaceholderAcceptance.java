package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.item.Item;
import com.rs.game.player.ControlerManager;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Packets;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Current-cache regressions for one-off placeholders, capacity, notes and mutable policy callbacks. */
public final class Native950BankPlaceholderAcceptance {
    private Native950BankPlaceholderAcceptance() { }

    public static void main(String[] args) throws Exception {
        require(args.length==1,"Usage: Native950BankPlaceholderAcceptance <950-flat-cache-directory>");
        require(NativeCacheVerification.isEnforced(),"Cache verification must remain enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.cache.loaders.BodyDefinitions.init();
        Native950World.getInstance().execute(()->{
            try(Native950BankAcceptance.Fixture f=new Native950BankAcceptance.Fixture()) {
                oneOff(f); notesAndCapacity(f); modifiedItems(f); changedPolicy(f);
                familiarDeposits(f); depositBoxSelection(f);
                require(f.input.snapshot().handlerFailures==0,"Bank handler failed: "+f.input.snapshot().routerReport);
            }
            return null;
        }).get(90,TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed()==0,"Owner scheduler failed");
        System.out.println("PASS: one-off placeholder entrypoint and encrypted option8 preserve the saved toggle; notes and partial/full capacity conserve quantities; modified item state and callback guards survive withdrawals; full-bank familiar and essence transfers preserve refused stacks; deposit-box X rejects replaced or changed source items");
    }

    private static void oneOff(Native950BankAcceptance.Fixture f) {
        f.player.getBank().restoreNativePreferences(false,1,1);
        f.player.getBank().restoreNativePlaceholders(false);
        f.seed(0,new Item(1511,3),new Item(199,1));
        require(com.rs.game.player.Bank.MAX_BANK_SIZE==770,"Server capacity disagrees with current-cache members/email/preset-pack capacity");
        require(f.player.getBank().withdrawItemPlaceHolder(0),"Original one-off placeholder entrypoint refused the transfer");
        f.nextTick();
        require(f.amount(1511)==3,"One-off placeholder entrypoint did not withdraw all logs");
        f.bank(new int[]{1511,199},new int[]{0,1});
        require(!f.player.getBank().isLeavePlaceHolders(),"One-off entrypoint changed the saved preference");
        require(!f.hasPacket(Native950Packets.varbitSmall(45190,1)),"One-off entrypoint published a temporary enabled preference");
        require(!f.player.getBank().withdrawItemPlaceHolder(0)&&f.amount(1511)==3,"Empty placeholder manufactured items");

        f.seed(0,new Item(1511,3),new Item(199,1));
        f.button(0,1511,8);
        require(f.amount(1511)==3,"Encrypted Withdraw-Placeholder did not transfer the logs");
        f.bank(new int[]{1511,199},new int[]{0,1});
        require(!f.player.getBank().isLeavePlaceHolders(),"Encrypted one-off placeholder changed the saved preference");
        require(!f.hasPacket(Native950Packets.varbitSmall(45190,1)),"Encrypted one-off placeholder published a temporary enabled preference");
    }

    private static void notesAndCapacity(Native950BankAcceptance.Fixture f) {
        f.player.getBank().restoreNativePreferences(false,1,1);
        f.player.getBank().restoreNativePlaceholders(true);
        f.seed(27,new Item(1511,3),new Item(199,1));
        require(f.player.getBank().withdrawItem(0,Integer.MAX_VALUE),"Partial placeholder withdrawal failed");
        require(f.amount(1511)==1,"Partial placeholder withdrawal ignored backpack capacity");
        f.bank(new int[]{1511,199},new int[]{2,1});
        require(!f.player.getBank().withdrawItem(0,Integer.MAX_VALUE),"Full backpack accepted another withdrawal");
        f.bank(new int[]{1511,199},new int[]{2,1});

        f.player.getBank().restoreNativePreferences(true,1,1);
        f.seed(27,new Item(1511,5),new Item(199,1));
        f.button(0,1511,7);
        require(f.amount(1512)==5,"Encrypted Withdraw-All with placeholders enabled rejected its retained actor or note output");
        f.bank(new int[]{1511,199},new int[]{0,1});
        f.seed(28,new Item(1511,5),new Item(199,1));
        f.player.getInventory().items.set(7,new Item(1512,Integer.MAX_VALUE-2));
        require(f.player.getBank().withdrawItem(0,Integer.MAX_VALUE),"Placeholder notes did not merge into a full backpack");
        require(f.amount(1512)==Integer.MAX_VALUE,"Placeholder note stack exceeded its exact headroom");
        f.bank(new int[]{1511,199},new int[]{3,1});
        f.player.getInventory().items.set(7,new Item(1512,1));
        require(f.player.getBank().withdrawItem(0,Integer.MAX_VALUE),"Final notes did not leave a base-item placeholder");
        require(f.amount(1512)==4,"Final note quantity changed");
        f.bank(new int[]{1511,199},new int[]{0,1});
        require(f.player.getBank().depositItem(7,4,false),"Note deposit did not refill its base-item placeholder");
        f.bank(new int[]{1511,199},new int[]{4,1});
    }

    private static void modifiedItems(Native950BankAcceptance.Fixture f) {
        f.player.getBank().restoreNativePreferences(true,1,1);
        f.player.getBank().restoreNativePlaceholders(true);
        Item first=new Item(1277,1,false,35),second=new Item(1277,1,false,70);
        Native950ItemState firstState=Native950ItemState.capture(first),secondState=Native950ItemState.capture(second);
        f.seed(0,first,second,new Item(199,1));
        require(f.player.getBank().withdrawItem(0,1),"Charged item could not leave a placeholder");
        require(firstState.equals(Native950ItemState.capture(f.player.getInventory().items.get(0))),"Placeholder withdrawal changed charged item state");
        require(f.player.getBank().withdrawItem(1,1),"Second charged instance could not withdraw beside a placeholder");
        require(secondState.equals(Native950ItemState.capture(f.player.getInventory().items.get(1))),"Second charged item state changed");
        f.bank(new int[]{1277,199},new int[]{0,1});
        require(f.player.getBank().depositItem(1,1,false),"Charged item did not refill the placeholder");
        require(secondState.equals(Native950ItemState.capture(f.player.getBank().bankTabs[0][0])),"Refilling the placeholder changed charged item state");
        Native950Save saved=f.input.saveSnapshot();
        require(saved.bankIds()[0]==1277&&saved.bankAmounts()[0]==1,"Refilled charged placeholder was not checkpointable");
    }

    private static void changedPolicy(Native950BankAcceptance.Fixture f) throws Exception {
        f.player.getBank().restoreNativePreferences(false,1,1);
        f.player.getBank().restoreNativePlaceholders(false);
        f.seed(0,new Item(1511,3));
        Controller changed=new Controller() {
            public void start() { }
            @Override public boolean canAddInventoryItem(int id,int amount) {
                f.player.getBank().restoreNativePlaceholders(true);
                return true;
            }
        };
        changed.setPlayer(f.player);
        Field controller=ControlerManager.class.getDeclaredField("controler");controller.setAccessible(true);
        Field initialized=ControlerManager.class.getDeclaredField("inited");initialized.setAccessible(true);
        controller.set(f.player.getControlerManager(),changed);initialized.setBoolean(f.player.getControlerManager(),true);
        try {
            require(!f.player.getBank().withdrawItem(0,3),"Policy callback changed the placeholder mode after prediction");
            require(f.amount(1511)==0&&f.bankAmount(1511)==3,"Policy callback caused a partial transaction");
        } finally {
            controller.set(f.player.getControlerManager(),null);
        }
    }

    private static void familiarDeposits(Native950BankAcceptance.Fixture f) {
        f.seed(0,new Item(995,Integer.MAX_VALUE),new Item(1511,0),new Item(1436,Integer.MAX_VALUE));
        java.util.List<Item> rows=new java.util.ArrayList<Item>(java.util.Arrays.asList(f.player.getBank().bankTabs[0]));
        for(int id=1;rows.size()<com.rs.game.player.Bank.MAX_BANK_SIZE;id++) {
            if(id==995||id==1511||id==1436||id==1521)continue;
            if(Native950Skilling.containers(f.player).itemType(id)!=null)rows.add(new Item(id,1));
        }
        f.player.getBank().bankTabs=new Item[][]{rows.toArray(new Item[rows.size()])};
        Item overflowing=new Item(995,1),noSlot=new Item(1521,1),essence=new Item(1436,1);
        java.util.List<Item> held=Native950FamiliarStorage.live(f.player);held.clear();
        held.add(overflowing);held.add(noSlot);held.add(new Item(1512,5));held.add(essence);
        require(Native950FamiliarStorage.depositToBank(f.player)==1,"Full bank refused a matching note/placeholder deposit");
        require(held.size()==3&&held.get(0)==overflowing&&held.get(1)==noSlot&&held.get(2)==essence,
                "Familiar deposit discarded a stack the bank could not receive");
        require(f.bankAmount(995)==Integer.MAX_VALUE&&f.bankAmount(1511)==5&&f.bankAmount(1436)==Integer.MAX_VALUE,
                "Familiar deposit overflowed quantities or retained a bank note");
        require(f.player.getBank().bankTabs[0].length==com.rs.game.player.Bank.MAX_BANK_SIZE,"Placeholder refill added a bank row");
        Item carried=new Item(1436,1);f.player.getInventory().items.set(7,carried);
        require(Native950FamiliarStorage.bankEssence(f.player)==0,"Overflowing essence shipment reported a transfer");
        require(f.player.getInventory().items.get(7)==carried&&held.contains(essence),"Overflowing essence shipment destroyed carried essence");
        int slot=f.bankSlot(1436);f.player.getBank().bankTabs[0][slot]=new Item(1436,Integer.MAX_VALUE-1);
        require(Native950FamiliarStorage.bankEssence(f.player)==1,"Essence could not merge into a full bank with stack headroom");
        require(f.player.getInventory().items.get(7)==null&&held.contains(essence)&&f.bankAmount(1436)==Integer.MAX_VALUE,
                "Essence shipment lost its refused familiar remainder");
        held.clear();
    }

    private static void depositBoxSelection(Native950BankAcceptance.Fixture f) {
        f.seed(0,new Item(1511,0));f.closeModal();
        com.rs.game.WorldObject box=Native950BankUiPass2Acceptance.placeBox(f);
        try {
            f.player.getInventory().items.set(0,new Item(995,20));
            Native950BankUiPass2Acceptance.objectClick(f,box,1);
            Native950BankUiPass2Acceptance.waitFor(f,()->Native950BankDepositBox.isOpen(f.player));
            f.faceButton(11,19,0,995,5);
            Item replacement=new Item(995,20);f.player.getInventory().items.set(0,replacement);
            f.count(5);
            require(f.player.getInventory().items.get(0)==replacement&&f.bankAmount(995)==0,
                    "Deposit-box X consumed a same-ID replacement");
            f.nextTick();f.faceButton(11,19,0,995,5);
            replacement.setAmount(19);f.count(5);
            require(f.amount(995)==19&&f.bankAmount(995)==0,"Deposit-box X consumed changed source quantity");
            f.nextTick();f.faceButton(11,19,0,995,5);f.count(5);
            require(f.amount(995)==14&&f.bankAmount(995)==5,"Fresh deposit-box X could not deposit after a stale refusal");
        } finally {
            Native950BankDepositBox.close(f.player);com.rs.game.World.removeObject(box);
        }
    }

    private static void require(boolean condition,String message) { if(!condition)throw new AssertionError(message); }
}
