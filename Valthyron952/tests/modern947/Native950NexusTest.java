package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public final class Native950NexusTest {
    private static final Item[] NONE=new Item[0];
    @Test public void boundedSaveRoundTripAndCorruptionRejection() {
        int[] counts={Integer.MAX_VALUE,0,1,90000,400};assertArrayEquals(counts,Native950Nexus.decode(Native950Nexus.encode(counts)));
        assertFalse(Native950Nexus.validSaved(new byte[20]));byte[] invalid=Native950Nexus.encode(counts);invalid[1]=(byte)255;assertFalse(Native950Nexus.validSaved(invalid));
        invalid=Native950Nexus.encode(counts);invalid[0]=2;assertFalse(Native950Nexus.validSaved(invalid));
    }
    @Test public void fillAllFiveKindsAndShareAcrossDifferentNexuses(){try(Fixture f=new Fixture()){
        f.set(0,new Item(56142));for(int i=0;i<5;i++)f.set(i+1,new Item(55336+i,100+i));assertTrue(Native950Nexus.fill(f.p,-1));
        for(int i=0;i<5;i++){assertNull(f.item(i+1));assertEquals(100+i,Native950Nexus.stored(f.p,55336+i));}
        f.set(0,new Item(56143));f.set(1,new Item(59360));assertEquals(104,Native950Nexus.stored(f.p,55340));
        assertTrue(Native950Nexus.withdraw(f.p));for(int i=0;i<5;i++)assertEquals(100+i,f.p.getInventory().getAmountOf(55336+i));
        assertArrayEquals(new int[5],Native950Nexus.contents(f.p));
    }}
    @Test public void unattunedAndBankedNexusesCannotSupplyResources(){try(Fixture f=new Fixture()){
        f.store(20,10,0,0,0);f.set(0,new Item(56141));assertEquals(0,Native950Nexus.stored(f.p,55336));
        f.set(0,new Item(59358));assertEquals(0,Native950Nexus.stored(f.p,55336));
        f.set(0,new Item(56142));assertEquals(1,f.c.deposit(0,56142,1).moved);assertEquals(0,Native950Nexus.stored(f.p,55336));
        assertEquals(20,Native950Nexus.contents(f.p)[0]);assertEquals(1,f.c.withdraw(0,56142,1).moved);assertEquals(20,Native950Nexus.stored(f.p,55336));
    }}
    @Test public void storageSurvivesLossOfEveryNexus(){try(Fixture f=new Fixture()){
        f.store(20,30,40,50,60);f.set(0,new Item(56143));f.set(0,null);assertEquals(0,Native950Nexus.stored(f.p,55336));
        f.set(0,new Item(56142));assertEquals(20,Native950Nexus.stored(f.p,55336));assertEquals(60,Native950Nexus.stored(f.p,55340));
    }}
    @Test public void twoCharactersNeverShareNexusContents(){try(Fixture a=new Fixture();Fixture b=new Fixture()){
        a.set(0,new Item(56142));b.set(0,new Item(56142));a.store(7,8,9,10,11);assertEquals(7,Native950Nexus.stored(a.p,55336));assertEquals(0,Native950Nexus.stored(b.p,55336));
    }}
    @Test public void overflowRemainsInBackpack(){try(Fixture f=new Fixture()){
        f.set(0,new Item(56142));f.store(Integer.MAX_VALUE-2,0,0,0,0);f.set(1,new Item(55336,10));assertTrue(Native950Nexus.fill(f.p,-1));
        assertEquals(Integer.MAX_VALUE,Native950Nexus.contents(f.p)[0]);assertEquals(8,f.item(1).getAmount());
    }}
    @Test public void partialRetrievalOnlyMovesWhatFits(){try(Fixture f=new Fixture()){
        f.fill();f.set(0,new Item(56142));f.set(1,new Item(55336,Integer.MAX_VALUE-3));f.store(10,20,0,0,0);assertTrue(Native950Nexus.withdraw(f.p));
        assertEquals(Integer.MAX_VALUE,f.item(1).getAmount());assertEquals(7,Native950Nexus.contents(f.p)[0]);assertEquals(20,Native950Nexus.contents(f.p)[1]);
    }}
    @Test public void paymentsSpanSharedStoreAndBackpack(){try(Fixture f=new Fixture()){
        f.set(0,new Item(56142));f.store(0,3,2,0,0);f.set(1,new Item(55337,7));f.set(2,new Item(55338,8));
        assertTrue(Native950Skilling.exchange(f.p,new Item[]{new Item(55337,5),new Item(55338,5)},NONE));
        assertArrayEquals(new int[5],Native950Nexus.contents(f.p));assertEquals(5,f.p.getInventory().getAmountOf(55337));assertEquals(5,f.p.getInventory().getAmountOf(55338));
    }}
    @Test public void equippedEmptyNexusStaysEquippedWithoutResettingIdentity(){try(Fixture f=new Fixture()){
        Item nexus=new Item(56143);f.p.getEquipment().getItems().set(13,nexus);f.store(1,0,0,0,0);
        assertTrue(Native950Skilling.exchange(f.p,new Item[]{new Item(55336)},NONE));assertSame(nexus,f.p.getEquipment().getItem(13));
    }}
    @Test public void missingRuneAndFullOutputAreBothAtomic(){try(Fixture f=new Fixture()){
        f.fill();f.set(0,new Item(56142));f.store(0,10,0,0,0);
        assertFalse(Native950Skilling.exchange(f.p,new Item[]{new Item(55337,5),new Item(55338)},NONE));
        assertFalse(Native950Skilling.exchange(f.p,new Item[]{new Item(55337,5)},new Item[]{new Item(55338)}));assertEquals(10,Native950Nexus.contents(f.p)[1]);
    }}
    @Test public void duplicateBillRowsCannotOverdrawStore(){try(Fixture f=new Fixture()){
        f.set(0,new Item(56142));f.store(0,10,0,0,0);assertFalse(Native950Skilling.exchange(f.p,new Item[]{new Item(55337,6),new Item(55337,6)},NONE));assertEquals(10,Native950Nexus.contents(f.p)[1]);
    }}
    @Test public void controllerVetoAndRemovalOfAccessKeepSharedStore(){try(Fixture f=new Fixture()){
        f.set(0,new Item(56142));f.store(0,10,0,0,0);
        f.p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}});
        assertFalse(Native950Skilling.exchange(f.p,new Item[]{new Item(55337,5)},NONE));assertEquals(10,Native950Nexus.contents(f.p)[1]);
        f.p.getControlerManager().forceStop();f.p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){f.set(0,null);return true;}});
        assertFalse(Native950Skilling.exchange(f.p,new Item[]{new Item(55337,5)},NONE));assertEquals(10,Native950Nexus.contents(f.p)[1]);
    }}
    @Test public void changedSharedStateInvalidatesPreparedPayment(){try(Fixture f=new Fixture()){
        f.set(0,new Item(56142));f.store(0,10,0,0,0);
        f.p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){f.store(0,20,0,0,0);return true;}});
        assertFalse(Native950Skilling.exchange(f.p,new Item[]{new Item(55337,5)},NONE));assertEquals(20,Native950Nexus.contents(f.p)[1]);
    }}
    @Test public void savedFeatureStateCarriesContentsWithoutAnyNexus() throws Exception {try(Fixture f=new Fixture()){
        f.store(Integer.MAX_VALUE,2,3,4,5);java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();Native950FeatureState.stored(f.p).encode(new java.io.DataOutputStream(bytes));
        Native950FeatureState loaded=Native950FeatureState.decodeSaved(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray())));
        assertArrayEquals(new int[]{Integer.MAX_VALUE,2,3,4,5},Native950Nexus.decode(loaded.get(Native950Nexus.TAG)));
    }}
    static final class Fixture implements AutoCloseable {
        final EmbeddedChannel channel=new EmbeddedChannel();final Player p=Player.createNative950("nexus-test",new WorldTile(3200,3200,0),channel);final Native950Containers c;
        Fixture(){List<Native950ItemCatalog.Entry> entries=new ArrayList<>();for(int id:new int[]{56141,56142,56143,59358,59360})entries.add(new Native950ItemCatalog.Entry(id,"Nexus",false,new String[]{"Fill","Wear","Check contents","Retrieve contents","Destroy"},Native950Nexus.nexus(id)?13:-1,Native950Nexus.nexus(id)?2:0));
            for(int id:Native950Nexus.IDS)entries.add(new Native950ItemCatalog.Entry(id,"Resource",true,new String[]{"Use"}));entries.add(new Native950ItemCatalog.Entry(1511,"Logs",false,new String[]{"Craft"}));
            c=new Native950Containers(p,new Native950ItemCatalog(entries));p.setActive(true);p.getSkills().set(Skills.NECROMANCY,99);Native950Skilling.attach(p,c);}
        void set(int slot,Item item){p.getInventory().items.set(slot,item);}Item item(int slot){return p.getInventory().getItem(slot);}
        void fill(){for(int i=0;i<28;i++)set(i,new Item(1511));}void store(int...counts){Native950FeatureState.put(p,Native950Nexus.TAG,Native950Nexus.encode(counts));}
        public void close(){p.getControlerManager().forceStop();Native950Skilling.detach(p);channel.finishAndReleaseAll();}
    }
}
