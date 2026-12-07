package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class Native950PernixQuiverTest {
    private static Item filled(){return Native950PernixQuiver.copyWith(new Item(52532,1),new Native950PernixQuiver.Data(882,20000,877,170,1));}
    private static void rejects(Runnable work){try{work.run();fail("Expected bounded quiver refusal");}catch(IllegalArgumentException expected){}}
    @Test public void quiverCodecRoundTripPreservesBothStacksSelectionAndInstance(){Item original=filled();Native950ItemState state=Native950ItemState.capture(original);assertEquals(2,state.encode()[0]);
        Item restored=Native950ItemState.decode(state.encode()).materialize(52532,1);Native950PernixQuiver.Data data=Native950PernixQuiver.data(restored);
        assertEquals(882,data.id(0));assertEquals(20000,data.amount(0));assertEquals(877,data.id(1));assertEquals(170,data.amount(1));assertEquals(1,data.selected);
        assertEquals(state.instanceId(),Native950ItemState.capture(restored).instanceId());assertNotSame(original.getAttributes(),restored.getAttributes());}
    @Test public void ordinaryAndExistingChargedItemsKeepVersionOne(){assertTrue(Native950ItemState.capture(new Item(52532,1)).isEmpty());assertEquals(1,Native950ItemState.capture(new Item(1277,1,false,1)).encode()[0]);}
    @Test public void perSlotCapacityAndImpossibleShapesAreRejected(){rejects(()->new Native950PernixQuiver.Data(882,20001,-1,0,0));rejects(()->new Native950PernixQuiver.Data(882,1,882,1,0));rejects(()->new Native950PernixQuiver.Data(-1,1,-1,0,0));rejects(()->new Native950PernixQuiver.Data(882,0,-1,0,0));rejects(()->new Native950PernixQuiver.Data(-1,0,-1,0,2));}
    @Test public void unknownStateVersionAndMalformedQuiverPayloadFailClosed(){byte[] valid=Native950ItemState.capture(filled()).encode();byte[] unknown=valid.clone();unknown[0]=3;rejects(()->Native950ItemState.decode(unknown));rejects(()->Native950ItemState.decode(Arrays.copyOf(valid,valid.length-1)));rejects(()->Native950ItemState.decode(Arrays.copyOf(valid,valid.length+1)));byte[] oldFlags=valid.clone();oldFlags[0]=1;rejects(()->Native950ItemState.decode(oldFlags));}
    @Test public void quiverPayloadCannotMaterializeAsCoinsOrStackedQuiver(){Native950ItemState state=Native950ItemState.capture(filled());rejects(()->state.materialize(995,1));rejects(()->state.materialize(52532,2));}
    @Test public void immutableCopyDoesNotMutateOtherQuiverInstance(){Item original=filled();Native950PernixQuiver.Data d=Native950PernixQuiver.data(original);Item changed=Native950PernixQuiver.copyWith(original,d.with(1,877,169).select(0));assertEquals(170,Native950PernixQuiver.data(original).amount(1));assertEquals(1,Native950PernixQuiver.data(original).selected);assertEquals(169,Native950PernixQuiver.data(changed).amount(1));assertEquals(0,Native950PernixQuiver.data(changed).selected);}
    @Test public void bankAndEquipmentTransfersPreserveAmmoAndNeverStackInstances(){try(Fixture f=new Fixture()){
        Item first=filled(),second=filled();f.p.getInventory().items.set(0,first);f.p.getInventory().items.set(1,second);
        assertEquals(1,f.c.deposit(0,52532,99).moved);assertEquals(1,f.c.deposit(1,52532,99).moved);assertEquals(2,f.p.getBank().bankTabs[0].length);
        assertEquals(1,f.c.withdraw(0,52532,99).moved);assertEquals(1,f.c.equip(0,52532).moved);
        assertEquals(20000,Native950PernixQuiver.data(f.p.getEquipment().getItem(13)).amount(0));assertEquals(1,f.c.unequip(13,52532).moved);
        Native950Save saved=f.c.saveSnapshot("quiver-test",3200,3200,0);assertFalse(saved.itemStates().at(Native950ItemStates.INVENTORY,0).isEmpty());
    }}
    @Test public void fullBackpackWithdrawalDoesNotEmptyEquippedQuiver(){try(Fixture f=new Fixture()){Item q=filled();f.p.getEquipment().getItems().set(13,q);for(int i=0;i<28;i++)f.p.getInventory().items.set(i,new Item(1511,1));assertFalse(Native950PernixQuiver.withdraw(f.p,-1,q,0,true));assertSame(q,f.p.getEquipment().getItem(13));assertEquals(20000,Native950PernixQuiver.data(q).amount(0));}}
    @Test public void staleContainerPlanCannotDuplicateStoredAmmo(){try(Fixture f=new Fixture()){Item q=filled();f.p.getEquipment().getItems().set(13,q);Native950Containers.EquipmentChange plan=f.c.prepareItemExchange(new int[0],new int[0],new int[0],new Item[]{new Item(882,20000)});plan.nextEquipment[13]=Native950PernixQuiver.copyWith(q,Native950PernixQuiver.data(q).with(0,-1,0));f.p.getEquipment().getItems().set(13,Native950ItemState.copy(q));assertEquals(0,plan.commit().moved);assertTrue(f.p.getInventory().items.isEmpty());assertEquals(20000,Native950PernixQuiver.data(f.p.getEquipment().getItem(13)).amount(0));}}
    private static final class Fixture implements AutoCloseable {
        final EmbeddedChannel ch=new EmbeddedChannel();final Player p=Player.createNative950("quiver-test",new WorldTile(3200,3200,0),ch);
        final Native950Containers c=new Native950Containers(p,new Native950ItemCatalog(Arrays.asList(new Native950ItemCatalog.Entry(52532,"Pernix's quiver",false,new String[]{"Wear","Ammo"},13,1),new Native950ItemCatalog.Entry(882,"Bronze arrow",true,new String[]{"Wield"},13,1),new Native950ItemCatalog.Entry(877,"Bronze bolts",true,new String[]{"Wield"},13,1),new Native950ItemCatalog.Entry(1511,"Logs",false,new String[]{"Craft"}))));
        Fixture(){p.setActive(true);Native950Skilling.attach(p,c);}public void close(){Native950Skilling.detach(p);ch.finishAndReleaseAll();}
    }
}
