package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.item.Item;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Encrypted-input regression for bank view stability and quantity/drag lifecycle. */
public final class Native950BankQualityAcceptance {
    public static void main(String[] args) throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("Usage: Native950BankQualityAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.cache.loaders.BodyDefinitions.init();
        Native950World.getInstance().execute(()->{
            try(Native950BankAcceptance.Fixture f=new Native950BankAcceptance.Fixture()) {
                f.seed(0,new Item(1511,10),new Item(1521,20),new Item(1519,30));
                Native950BankUiReviewAcceptance.drag(f,201,f.bankSlot(1511),1511,169,2,-1);
                Native950BankUiReviewAcceptance.drag(f,201,f.bankSlot(1521),1521,169,3,-1);
                f.button(169,2,-1,1);
                require(Native950BankTabs.viewing(f.player)==1,"Selected tab lost");
                require(!f.hasContainer(95)&&!f.hasContainer(93),"Selecting a tab rebuilt item actors");
                require(f.hasPacket(Native950Packets.varbitLarge(45141,2)),"Tab selection not synchronised");
                f.button(169,2,-1,3);
                require(!f.hasContainer(95),"Opening tab customisation rebuilt item actors");
                f.button(225,0,-1,1);
                require(!f.hasContainer(95),"Changing a tab icon rebuilt item actors");
                f.button(165,-1,-1,2);
                require(!f.hasContainer(95),"Moving the tab bar rebuilt item actors");

                // Reopen without clearing the saved tab. The recipe sets 45141=1;
                // the final packet must restore the server's selected custom tab.
                reopen(f);
                require(f.input.snapshot().bankOpen&&Native950BankTabs.viewing(f.player)==1,"Reopen lost selected tab");
                int restored=f.lastPacketIndex(Native950Packets.varbitLarge(45141,2));
                int reset=f.lastPacketIndex(Native950Packets.varbitSmall(45141,1));
                require(restored>reset&&reset>=0,"Opening recipe overwrote the saved visible tab");

                // The first deposit after reopening must have a baseline for automatic switching.
                // Merely restoring the view varbit after forgetSent leaves amounts null without normalize.
                f.player.getInventory().items.set(0,new Item(1521,1));f.nextTick();f.nextTick();
                f.button(15,0,-1,7);
                require(f.bankAmount(1521)==21&&Native950BankTabs.viewing(f.player)==2,
                        "First deposit after reopen did not switch to the existing stack's tab");
                f.control(51);
                require(!Native950BankTabs.autoSwitch(f.player),"Automatic switching was not disabled");
                reopen(f);
                require(Native950BankTabs.viewing(f.player)==2&&!Native950BankTabs.autoSwitch(f.player),
                        "Reopen lost the disabled automatic-switch preference");
                f.player.getInventory().items.set(0,new Item(1511,1));f.nextTick();f.nextTick();
                f.button(15,0,-1,7);
                require(f.bankAmount(1511)==11&&Native950BankTabs.viewing(f.player)==2,
                        "First deposit after reopen ignored disabled automatic switching");
                f.control(51);f.button(169,2,-1,1);

                // A drag retires the old X request even if the source stack remains
                // in the same slot (moving the first tab's item back to that tab).
                f.nextTick();f.button(f.bankSlot(1511),1511,6);
                Native950BankUiReviewAcceptance.drag(f,201,f.bankSlot(1511),1511,169,2,-1);
                f.count(3);
                require(f.amount(1511)==0&&f.bankAmount(1511)==11,"Retired quantity prompt withdrew after a drag");

                // A failed optimistic drag still republishes authoritative contents.
                long before=f.input.snapshot().transactions;
                f.nextTick(); f.button(f.bankSlot(1511),1511,6);
                Native950BankUiReviewAcceptance.drag(f,201,f.bankSlot(1511),1511,0,-1,-1);
                require(f.hasContainer(95)&&f.hasContainer(93),"Background drop did not repair client state");
                f.count(3);
                require(f.amount(1511)==0&&f.input.snapshot().transactions==before,
                        "Background drop moved items or left an outstanding quantity request");
                Native950BankUiReviewAcceptance.drag(f,201,0,999,169,2,-1);
                require(f.input.snapshot().transactions==before,"Rejected drag counted as a transfer");
                require(f.hasContainer(95)&&f.hasContainer(93),"Rejected drag did not repair client state");

                // Item IDs alone cannot distinguish two charged instances. The per-tick changed-slot
                // guard must reject a duplicate encrypted packet instead of swapping them back.
                Native950BankTabs.state(f.player).tabOf.clear();Native950BankTabs.state(f.player).viewing=0;
                Item first=new Item(1277,1,false,35),second=new Item(1277,1,false,70);
                Native950ItemState firstState=Native950ItemState.capture(first),secondState=Native950ItemState.capture(second);
                f.seed(0,first,second);
                Native950BankUiReviewAcceptance.drag(f,201,0,1277,201,1,1277);
                require(f.player.getBank().bankTabs[0][0]==second&&f.player.getBank().bankTabs[0][1]==first,
                        "Same-ID charged item swap did not preserve the selected instances");
                before=f.input.snapshot().transactions;
                Native950BankUiReviewAcceptance.drag(f,201,0,1277,201,1,1277);
                require(f.input.snapshot().transactions==before&&f.player.getBank().bankTabs[0][0]==second
                        &&f.player.getBank().bankTabs[0][1]==first,"Same-tick replay reversed a modified-item swap");
                require(secondState.equals(Native950ItemState.capture(f.player.getBank().bankTabs[0][0]))
                        &&firstState.equals(Native950ItemState.capture(f.player.getBank().bankTabs[0][1])),
                        "Modified-item swap changed item state");
                require(f.input.snapshot().handlerFailures==0,"Handler failure: "+f.input.snapshot().routerReport);
            }
            return null;
        }).get(180,TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed()==0,"Native scheduler failed");
        System.out.println("PASS: bank quality - tab selection/icon/orientation avoid full containers; reopen restores saved visible tab and first-deposit automatic switching; drags retire X requests; rejected drags repair state without counting transfers; same-tick modified-item drag replay rejected");
    }
    private static void reopen(Native950BankAcceptance.Fixture f) {
        f.input.walking();f.nextTick();f.output.clear();
        ByteBuf open=Unpooled.buffer(10);
        open.writeByte((48+f.clientCipher.getAsInt())&255);
        open.writeByte(f.chest.getY()+128);open.writeByte(f.chest.getY()>>>8);open.writeInt(f.chest.getId());
        open.writeByte(f.chest.getX()>>>8);open.writeByte(f.chest.getX()+128);open.writeByte(0);
        f.send(open);
        for(int i=0;i<20&&!f.input.snapshot().bankOpen;i++)f.nextTick();
        require(f.input.snapshot().bankOpen,"Bank did not reopen");
    }
    private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
