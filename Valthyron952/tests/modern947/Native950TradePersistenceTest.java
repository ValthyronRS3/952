package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.modern.Native950GameTransport;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

/** Real session checkpoints cannot overwrite either half of a durable trade. */
public final class Native950TradePersistenceTest {
    @Rule public final TemporaryFolder temporary = new TemporaryFolder();
    private static final Native950ItemCatalog CATALOG = new Native950ItemCatalog(Arrays.asList(
        new Native950ItemCatalog.Entry(1277,"Sword",false,new String[]{"Wield"},3,1),
        new Native950ItemCatalog.Entry(1511,"Logs",false,new String[5]),
        new Native950ItemCatalog.Entry(995,"Coins",true,new String[5])));

    @Test public void durableSwapUpdatesBothSessionBaselinesAndCannotReplay() throws Exception {
        Path dir=temporary.newFolder().toPath();
        try (Fixture a=new Fixture("trade-a",new Native950SaveStore(dir)); Fixture b=new Fixture("trade-b",new Native950SaveStore(dir))) {
            Item sword=Native950ItemStateTest.modified(1277,321.5);
            a.player.getInventory().items.set(0,sword);b.player.getInventory().items.set(0,new Item(995,17));
            a.player.getBank().bankTabs=new Item[][]{{new Item(1511,9)}};
            a.checkpoint();b.checkpoint();
            Native950Containers.EquipmentChange[] plans=swap(a,b);
            assertTrue(Native950TradePersistence.available(a.player));
            assertTrue(Native950TradePersistence.commit(a.player,b.player,plans[0],plans[1]));
            assertEquals(995,a.player.getInventory().getItem(0).getId());
            assertTrue(Native950ItemState.same(sword,b.player.getInventory().getItem(0)));
            Native950Save futureA=a.store.load("trade-a"),futureB=b.store.load("trade-b");
            assertEquals(17,futureA.inventoryAmounts()[0]);assertEquals(9,futureA.bankAmounts()[0]);
            assertEquals(Native950ItemState.capture(sword),futureB.itemStates().at(Native950ItemStates.INVENTORY,0));
            assertTrue(futureA.changedSections((Native950Save)field(a.session,"lastSaved")).isEmpty());
            assertTrue(futureB.changedSections((Native950Save)field(b.session,"lastSaved")).isEmpty());
            long checkpoints=(Long)field(a.session,"checkpoints");a.checkpoint();b.checkpoint();
            assertEquals(checkpoints,field(a.session,"checkpoints"));
            assertFalse(Native950TradePersistence.commit(a.player,b.player,plans[0],plans[1]));
            assertTrue(a.channel.isActive());assertTrue(b.channel.isActive());
        }
    }
    @Test public void interruptionAtEveryDiskStageFencesBothOrdinaryAndLogoutCheckpoints() throws Exception {
        for(String stage:new String[]{"before-intent","after-intent","before-first","after-first","before-second","after-second","before-retire"}) {
            Path dir=temporary.newFolder().toPath();
            Native950SaveStore failing=new Native950SaveStore(dir,at->{if(at.equals(stage))throw new IOException("Injected "+stage);});
            try(Fixture a=new Fixture("trade-a",failing);Fixture b=new Fixture("trade-b",new Native950SaveStore(dir))) {
                a.player.getInventory().items.set(0,new Item(995,7));b.player.getInventory().items.set(0,new Item(1511,1));
                a.checkpoint();b.checkpoint();Native950Containers.EquipmentChange[] plans=swap(a,b);
                assertFalse(stage,Native950TradePersistence.commit(a.player,b.player,plans[0],plans[1]));
                assertFalse(a.channel.isActive());assertFalse(b.channel.isActive());
                assertTrue((Boolean)field(a.session,"checkpointsSuppressed"));assertTrue((Boolean)field(b.session,"checkpointsSuppressed"));
                assertEquals(995,a.player.getInventory().getItem(0).getId());assertEquals(1511,b.player.getInventory().getItem(0).getId());
                a.checkpoint();b.checkpoint();a.session.close();b.session.close();
                Native950SaveStore recovered=new Native950SaveStore(dir);
                assertEquals(stage,stage.equals("before-intent")?995:1511,recovered.load("trade-a").inventoryIds()[0]);
                assertEquals(stage,stage.equals("before-intent")?1511:995,recovered.load("trade-b").inventoryIds()[0]);
                assertFalse(Native950TradePersistence.available(a.player));
            }
        }
    }
    @Test public void socketClosingAfterDurableWriteUsesSavedFutureOnReconnect() throws Exception {
        Path dir=temporary.newFolder().toPath();Fixture[] participants=new Fixture[2];
        Native950SaveStore interrupted=new Native950SaveStore(dir,at->{if(at.equals("after-second"))participants[1].channel.close();});
        try(Fixture a=new Fixture("trade-a",interrupted);Fixture b=new Fixture("trade-b",new Native950SaveStore(dir))) {
            participants[0]=a;participants[1]=b;
            a.player.getInventory().items.set(0,new Item(995,13));b.player.getInventory().items.set(0,new Item(1511,1));
            a.checkpoint();b.checkpoint();Native950Containers.EquipmentChange[] plans=swap(a,b);
            assertFalse(Native950TradePersistence.commit(a.player,b.player,plans[0],plans[1]));
            assertFalse(a.channel.isActive());assertTrue((Boolean)field(a.session,"checkpointsSuppressed"));
            a.checkpoint();b.checkpoint();a.session.close();b.session.close();
            assertEquals(1511,new Native950SaveStore(dir).load("trade-a").inventoryIds()[0]);
            assertEquals(13,new Native950SaveStore(dir).load("trade-b").inventoryAmounts()[0]);
        }
    }
    @Test public void changedPlansWrongOwnersAndDifferentStoresDoNotWriteOrDisconnect() throws Exception {
        Path dir=temporary.newFolder().toPath();
        try(Fixture a=new Fixture("trade-a",new Native950SaveStore(dir));Fixture b=new Fixture("trade-b",new Native950SaveStore(dir));Fixture c=new Fixture("trade-c",new Native950SaveStore(temporary.newFolder().toPath()))) {
            a.player.getInventory().items.set(0,new Item(995,5));b.player.getInventory().items.set(0,new Item(1511,1));c.player.getInventory().items.set(0,new Item(1511,1));
            a.checkpoint();b.checkpoint();c.checkpoint();Native950Containers.EquipmentChange[] plans=swap(a,b);
            assertFalse(Native950TradePersistence.commit(b.player,a.player,plans[0],plans[1]));
            Native950Containers.EquipmentChange[] other=swap(a,c);
            assertFalse(Native950TradePersistence.commit(a.player,c.player,other[0],other[1]));
            b.player.getInventory().items.set(0,new Item(1511,1));
            assertFalse(Native950TradePersistence.commit(a.player,b.player,plans[0],plans[1]));
            assertEquals(995,a.store.load("trade-a").inventoryIds()[0]);assertEquals(1511,b.store.load("trade-b").inventoryIds()[0]);
            assertTrue(a.channel.isActive());assertTrue(b.channel.isActive());assertTrue(c.channel.isActive());
        }
    }
    @Test public void unboundAndWrongThreadRequestsCannotReachPersistence() throws Exception {
        Path dir=temporary.newFolder().toPath();
        try(Fixture a=new Fixture("trade-a",new Native950SaveStore(dir));Fixture b=new Fixture("trade-b",new Native950SaveStore(dir))) {
            a.player.getInventory().items.set(0,new Item(995,5));b.player.getInventory().items.set(0,new Item(1511,1));
            Native950Containers.EquipmentChange[] plans=swap(a,b);
            java.util.concurrent.atomic.AtomicBoolean accepted=new java.util.concurrent.atomic.AtomicBoolean(true);
            Thread other=new Thread(()->accepted.set(Native950TradePersistence.commit(a.player,b.player,plans[0],plans[1])));other.start();other.join();
            assertFalse(accepted.get());
            Native950TradePersistence.unbind(b.player,(Native950TradePersistence.Endpoint)field(b.session,"tradePersistence"));
            assertFalse(Native950TradePersistence.commit(a.player,b.player,plans[0],plans[1]));
            assertEquals(995,a.player.getInventory().getItem(0).getId());
        }
    }
    private static Native950Containers.EquipmentChange[] swap(Fixture a,Fixture b) {
        Item x=a.player.getInventory().getItem(0),y=b.player.getInventory().getItem(0);
        return new Native950Containers.EquipmentChange[]{a.containers.prepareItemExchange(new int[]{0},new int[]{x.getId()},new int[]{x.getAmount()},new Item[]{y}),
            b.containers.prepareItemExchange(new int[]{0},new int[]{y.getId()},new int[]{y.getAmount()},new Item[]{x})};
    }
    private static Object field(Object object,String name)throws Exception {Field f=object.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(object);}
    private static final class Fixture implements AutoCloseable {
        final Native950GameTransport transport=new Native950GameTransport(()->0,()->0,Thread.currentThread(),8,8);
        final EmbeddedChannel channel=new EmbeddedChannel(transport);
        final Player player;final Native950SaveStore store;final Native950Session session;final Native950Containers containers;
        Fixture(String name,Native950SaveStore store)throws Exception {
            this.store=store;player=Player.createNative950(name,new WorldTile(3222,3222,0),channel);
            Native950Containers initial=new Native950Containers(player,CATALOG);
            Native950Save saved=initial.saveSnapshot(name,3222,3222,0);store.save(saved);
            Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
            session=new Native950Session(player,channel,transport,new Native950World.SceneConfig(3222,3222,0,1,5,0,0,0),new Native950Content(CATALOG,bank),store,saved,null);
            containers=Native950Skilling.containers(player);player.setActive(true);
            Field ready=Native950Session.class.getDeclaredField("ready");ready.setAccessible(true);ready.setBoolean(session,true);
        }
        void checkpoint()throws Exception {Method method=Native950Session.class.getDeclaredMethod("checkpoint");method.setAccessible(true);method.invoke(session);}
        @Override public void close(){session.close();channel.finishAndReleaseAll();}
    }
}
