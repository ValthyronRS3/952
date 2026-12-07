package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Test;
import static org.junit.Assert.*;

/** Independent tab membership for separate modified items with the same cache ID. */
public class Native950BankInstanceTabsTest {
    private final EmbeddedChannel channel = new EmbeddedChannel();
    private final Player player = Player.createNative950("instance-tabs-test", new WorldTile(3222,3222,0), channel);
    @After public void close(){channel.finishAndReleaseAll();}

    @Test public void movingOneModifiedItemToATabDoesNotMoveItsSameIdSibling(){
        Item first=Native950ItemStateTest.modified(1277,10), second=Native950ItemStateTest.modified(1277,50);
        player.getBank().bankTabs=new Item[][]{{first,second}};
        Native950BankTabs.normalize(player);
        assertNull(Native950BankTabs.placeInTab(player,0,1));
        assertEquals("Only the selected instance belongs to the custom tab",1,Native950BankTabs.sizes(player)[1]);
        assertEquals(1,Native950BankTabs.sizes(player)[0]);
        assertSame(first,player.getBank().bankTabs[0][0]);assertSame(second,player.getBank().bankTabs[0][1]);
    }
    @Test public void twoSameIdInstancesCanOccupyDifferentTabsAndSwapIndependently(){
        Item first=modified(10),second=modified(50);seed(first,second);
        place(first,1);place(second,2);
        assertEquals(1,Native950BankTabs.tabOf(player,first));assertEquals(2,Native950BankTabs.tabOf(player,second));
        assertNull(Native950BankTabs.drag(player,Native950BankTabsAcceptance.drag(0,1277,201,1,1277)));
        assertSame(second,rows()[0]);assertSame(first,rows()[1]);
        assertEquals(1,Native950BankTabs.tabOf(player,second));assertEquals(2,Native950BankTabs.tabOf(player,first));
    }
    @Test public void movingAnOrdinarySameIdRowNeverMovesAModifiedSibling(){
        Item first=modified(10),ordinary=new Item(1277,3);seed(first,ordinary);
        place(first,1);place(ordinary,2);
        assertEquals(1,Native950BankTabs.tabOf(player,first));assertEquals(2,Native950BankTabs.tabOf(player,ordinary));
        place(ordinary,0);
        assertEquals(1,Native950BankTabs.tabOf(player,first));assertEquals(0,Native950BankTabs.tabOf(player,ordinary));
        assertEquals(1,Native950BankTabs.sizes(player)[1]);
    }
    @Test public void aModifiedWithdrawalPlaceholderAndRefillRetainOnlyTheAffectedTab(){
        Item first=modified(10),second=modified(50);seed(first,second);place(first,1);place(second,2);
        Item placeholder=new Item(1277,0);rows()[0]=placeholder;Native950BankTabs.normalize(player);
        assertEquals(1,Native950BankTabs.tabOf(player,placeholder));assertEquals(2,Native950BankTabs.tabOf(player,second));
        Item replacement=modified(75);rows()[0]=replacement;Native950BankTabs.state(player).viewing=2;Native950BankTabs.normalize(player);
        assertEquals(1,Native950BankTabs.tabOf(player,replacement));assertEquals(2,Native950BankTabs.tabOf(player,second));
        assertEquals("Refilling a stored placeholder follows automatic tab switching",1,Native950BankTabs.viewing(player));
        assertEquals(2,Native950BankTabs.state(player).instances.size());
        assertFalse(Native950BankTabs.state(player).instances.containsKey(Native950ItemState.capture(first).instanceId()));
        assertTrue(Native950BankTabs.state(player).tabOf.isEmpty());
    }
    @Test public void mainTabPlaceholderDoesNotMoveIntoTheViewedTab(){
        Item first=modified(10),second=modified(50);seed(first,second);place(second,1);
        Native950BankTabs.state(player).viewing=1;
        rows()[1]=new Item(1277,0);Native950BankTabs.normalize(player);
        assertEquals(0,Native950BankTabs.tabOf(player,rows()[1]));assertEquals(1,Native950BankTabs.tabOf(player,second));
    }
    @Test public void bulkModifiedDepositConsumesAPlaceholderOnlyOnceAndHonoursDisabledAutoSwitch(){
        Item placeholder=new Item(1277,0),marker=new Item(995,1);seed(placeholder,marker);place(placeholder,1);place(marker,2);
        Native950BankTabs.state(player).viewing=2;Native950BankTabs.state(player).autoSwitchOff=true;
        Item first=modified(10),second=modified(50);player.getBank().bankTabs=new Item[][]{{first,marker,second}};Native950BankTabs.normalize(player);
        assertEquals(1,Native950BankTabs.tabOf(player,first));assertEquals(2,Native950BankTabs.tabOf(player,second));
        assertEquals(2,Native950BankTabs.viewing(player));
    }
    @Test public void newModifiedDepositUsesTheViewedTabWithoutMovingExistingSameIdItems(){
        Item first=modified(10),second=modified(50),marker=new Item(995,1);seed(first,marker);place(marker,1);
        Native950BankTabs.state(player).viewing=1;player.getBank().bankTabs=new Item[][]{{marker,first,second}};Native950BankTabs.normalize(player);
        assertEquals(0,Native950BankTabs.tabOf(player,first));assertEquals(1,Native950BankTabs.tabOf(player,second));
    }
    @Test public void collapsingAndReorderingTabsKeepUuidMembershipAndMetadataTogether(){
        Item first=modified(10),second=modified(50);seed(first,second);place(first,1);place(second,2);
        Native950BankTabs.state(player).icon[1]=44;
        assertNull(Native950BankTabs.drag(player,Native950BankTabsAcceptance.drag(170,2,-1,169,3,-1)));
        assertEquals(2,Native950BankTabs.tabOf(player,first));assertEquals(1,Native950BankTabs.tabOf(player,second));
        assertEquals(44,Native950BankTabs.icon(player,2));
        Native950BankTabs.button(player,Native950BankTabsAcceptance.click(169,2,2));
        assertEquals(1,Native950BankTabs.tabOf(player,first));assertEquals(0,Native950BankTabs.tabOf(player,second));assertEquals(44,Native950BankTabs.icon(player,1));
    }
    @Test public void legacyIdMembershipMigratesToEveryExistingUuidAndThenSeparates(){
        Item first=modified(10),second=modified(50);player.getBank().bankTabs=new Item[][]{{first,second}};
        java.nio.ByteBuffer legacy=java.nio.ByteBuffer.allocate(8);legacy.put((byte)1).put((byte)1).putShort((short)1).putShort((short)1277).put((byte)0).put((byte)1);
        Native950FeatureState.put(player,Native950BankTabs.TAG,legacy.array());Native950BankTabs.normalize(player);
        assertEquals(1,Native950BankTabs.tabOf(player,first));assertEquals(1,Native950BankTabs.tabOf(player,second));
        place(first,0);assertEquals(0,Native950BankTabs.tabOf(player,first));assertEquals(1,Native950BankTabs.tabOf(player,second));
        assertEquals(2,Native950FeatureState.stored(player).get(Native950BankTabs.TAG)[0]);
    }
    @Test public void versionTwoRoundTripsMainAndCustomSameIdInstancesWithoutItemChanges(){
        Item first=modified(10),second=modified(50);seed(first,second);place(first,1);
        byte[] state=Native950BankTabs.encode(Native950BankTabs.state(player));
        EmbeddedChannel otherChannel=new EmbeddedChannel();try{
            Player other=Player.createNative950("instance-tabs-reload",new WorldTile(3222,3222,0),otherChannel);
            other.getBank().bankTabs=new Item[][]{{Native950ItemState.copy(first),Native950ItemState.copy(second)}};
            Native950FeatureState.put(other,Native950BankTabs.TAG,state);Native950BankTabs.normalize(other);
            assertEquals(1,Native950BankTabs.tabOf(other,other.getBank().bankTabs[0][0]));assertEquals(0,Native950BankTabs.tabOf(other,other.getBank().bankTabs[0][1]));
            assertEquals(Native950ItemState.capture(first),Native950ItemState.capture(other.getBank().bankTabs[0][0]));
            assertArrayEquals(state,Native950BankTabs.encode(Native950BankTabs.state(other)));
        }finally{otherChannel.finishAndReleaseAll();}
    }
    @Test public void maximumBankOfModifiedItemsFitsTheExistingFeatureFieldLimit(){
        Item[] rows=new Item[com.rs.game.player.Bank.MAX_BANK_SIZE];for(int i=0;i<rows.length;i++)rows[i]=modified(i);
        seed(rows);byte[] encoded=Native950BankTabs.encode(Native950BankTabs.state(player));
        assertTrue(encoded.length<=Native950FeatureState.MAX_FIELD_BYTES);
        assertEquals(rows.length,Native950BankTabs.restore(encoded).instances.size());
    }
    private Item modified(int xp){return Native950ItemStateTest.modified(1277,xp);}
    private void seed(Item... rows){player.getBank().bankTabs=new Item[][]{rows};Native950BankTabs.normalize(player);}
    private Item[] rows(){return player.getBank().bankTabs[0];}
    private void place(Item item,int tab){for(int i=0;i<rows().length;i++)if(rows()[i]==item){assertNull(Native950BankTabs.placeInTab(player,i,tab));return;}fail("Missing test item");}
}
