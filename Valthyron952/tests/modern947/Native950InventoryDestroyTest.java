package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.ControlerManager;
import com.rs.game.player.Player;
import com.rs.game.player.TemporaryAttributes;
import com.rs.game.player.controllers.Controller;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Real container transactions for the backpack Destroy option. Every assertion here is about the
 * pure logic: what the confirmation is allowed to offer, what a confirmed answer removes, and what
 * a stale, forged or special-state request must leave alone. Nothing in this class may ever create
 * a floor item, which the region assertions below check directly.
 */
public final class Native950InventoryDestroyTest {
    private final WorldTile tile = new WorldTile(3212,3215,0);
    private final List<EmbeddedChannel> channels = new ArrayList<EmbeddedChannel>();
    // 2677 mirrors the real clue scroll fixture (Destroy at cache option 5, not stackable);
    // 700 is a stackable Destroy item; 526/995 keep their real ordinary Drop captions.
    private final Native950ItemCatalog catalog = new Native950ItemCatalog(Arrays.asList(
            entry(2677,false,"Read","Destroy"), entry(700,true,"Read","Destroy"),
            entry(526,false,"Bury","Drop"), entry(995,true,null,"drop"),
            entry(101,false,null,"Discard"), entry(102,false,null,null)));
    private Player player;
    private Native950Containers containers;

    @Before public void setup() {
        player = player("destroy-owner");
        containers = new Native950Containers(player,catalog);
    }
    @After public void cleanup() {
        for (EmbeddedChannel channel : channels) channel.finishAndReleaseAll();
    }

    // ---- what the confirmation may offer -------------------------------------------------

    @Test public void offerDescribesTheClickedItemAndHidesAllForASingleCopy() {
        player.getInventory().items.set(6,new Item(2677,1));
        Native950InventoryDestroy.Offer offer = offer(6,2677,"Destroy","This item cannot be reclaimed if destroyed.");
        assertNull(offer.reason);
        assertEquals(6,offer.plan.slot);
        assertEquals(2677,offer.plan.itemId);
        assertEquals("Fixture 2677",offer.plan.name);
        assertEquals(1,offer.plan.held);
        assertFalse(offer.plan.offersAll);
        assertEquals("Are you sure you want to destroy this item? This item cannot be reclaimed if destroyed.",
                offer.plan.message);
    }

    @Test public void allIsOfferedForDuplicateSlotsAndForAStack() {
        player.getInventory().items.set(3,new Item(2677,1));
        player.getInventory().items.set(9,new Item(2677,1));
        Native950InventoryDestroy.Offer duplicates = offer(3,2677,"Destroy",null);
        assertEquals(2,duplicates.plan.held);
        assertTrue(duplicates.plan.offersAll);
        assertEquals(Native950InventoryDestroy.QUESTION,duplicates.plan.message);

        containers = new Native950Containers(player = player("stack-owner"),catalog);
        player.getInventory().items.set(0,new Item(700,17));
        Native950InventoryDestroy.Offer stack = offer(0,700,"Destroy",null);
        assertEquals(17,stack.plan.held);
        assertTrue(stack.plan.offersAll);
    }

    @Test public void aWarningThatIsAlreadyAQuestionIsNotAskedTwice() {
        String authored = "Are you sure you want to destroy this item? You can reclaim it from Diango in Draynor.";
        assertEquals(authored,Native950InventoryDestroy.message(Native950InventoryDestroy.QUESTION,authored));
        assertEquals(Native950InventoryDestroy.QUESTION,
                Native950InventoryDestroy.message(Native950InventoryDestroy.QUESTION,null));
        assertEquals(Native950InventoryDestroy.QUESTION + " You cannot reclaim it.",
                Native950InventoryDestroy.message(Native950InventoryDestroy.QUESTION,"You cannot reclaim it."));
    }

    @Test public void onlyAnItemWhoseCacheMenuCarriesDestroyMayBeOffered() {
        int[] ids = {526,995,101,102};
        for (int id : ids) {
            Item held = new Item(id,1); player.getInventory().items.set(2,held);
            Native950InventoryDestroy.Offer offer = offer(2,id,"Destroy",null);
            assertNull("item " + id + " must not be destroyable",offer.plan);
            assertNotNull(offer.reason);
            assertSame(held,player.getInventory().items.get(2));
            player.getInventory().items.set(2,null);
        }
    }

    @Test public void aClickOnAnyOtherCaptionIsRefused() {
        player.getInventory().items.set(2,new Item(2677,1));
        for (String option : new String[]{"Drop","Read","Discard",null,""})
            assertNull(offer(2,2677,option,null).plan);
        assertEquals(2677,player.getInventory().items.get(2).getId());
    }

    // ---- what a confirmed answer removes -------------------------------------------------

    @Test public void yesRemovesExactlyTheClickedSlotAndNothingElse() {
        Item first = new Item(2677,1), selected = new Item(2677,1);
        player.getInventory().items.set(2,first);
        player.getInventory().items.set(17,selected);
        Native950InventoryDestroy.Plan plan = offer(17,2677,"Destroy",null).plan;
        Native950InventoryDestroy.Result result = Native950InventoryDestroy.destroy(player,containers,plan,false);
        assertEquals(1,result.destroyed);
        assertNull(result.reason);
        assertSame(first,player.getInventory().items.get(2));
        assertNull(player.getInventory().items.get(17));
        assertTrue(ground().isEmpty());
    }

    @Test public void yesOnAStackRemovesOneAndWritesTheRemainderBackIntoTheSameSlot() {
        player.getInventory().items.set(5,new Item(700,17));
        Native950InventoryDestroy.Plan plan = offer(5,700,"Destroy",null).plan;
        assertEquals(1,Native950InventoryDestroy.destroy(player,containers,plan,false).destroyed);
        Item left = player.getInventory().items.get(5);
        assertNotNull(left);
        assertEquals(700,left.getId());
        assertEquals(16,left.getAmount());
        assertNull(player.getInventory().items.get(6));
        assertTrue(ground().isEmpty());
    }

    @Test public void allRemovesEveryCopyCarriedIncludingWholeStacks() {
        player.getInventory().items.set(1,new Item(2677,1));
        player.getInventory().items.set(4,new Item(2677,1));
        player.getInventory().items.set(20,new Item(2677,1));
        player.getInventory().items.set(21,new Item(526,1));
        Native950InventoryDestroy.Plan plan = offer(4,2677,"Destroy",null).plan;
        assertEquals(3,Native950InventoryDestroy.destroy(player,containers,plan,true).destroyed);
        for (int slot : new int[]{1,4,20}) assertNull(player.getInventory().items.get(slot));
        assertEquals(526,player.getInventory().items.get(21).getId());

        containers = new Native950Containers(player = player("stack-all"),catalog);
        player.getInventory().items.set(0,new Item(700,9));
        player.getInventory().items.set(1,new Item(700,4));
        Native950InventoryDestroy.Plan stacks = offer(0,700,"Destroy",null).plan;
        assertEquals(13,Native950InventoryDestroy.destroy(player,containers,stacks,true).destroyed);
        assertNull(player.getInventory().items.get(0));
        assertNull(player.getInventory().items.get(1));
        assertTrue(ground().isEmpty());
    }

    @Test public void allIsRefusedWhenTheBoxNeverOfferedIt() {
        player.getInventory().items.set(2,new Item(2677,1));
        Native950InventoryDestroy.Plan plan = offer(2,2677,"Destroy",null).plan;
        assertFalse(plan.offersAll);
        Native950InventoryDestroy.Result result = Native950InventoryDestroy.destroy(player,containers,plan,true);
        assertEquals(0,result.destroyed);
        assertNotNull(result.reason);
        assertEquals(2677,player.getInventory().items.get(2).getId());
    }

    // ---- stale, forged and special-state requests ----------------------------------------

    @Test public void aSlotEmptiedBetweenTheClickAndTheAnswerDestroysNothing() {
        player.getInventory().items.set(2,new Item(2677,1));
        Native950InventoryDestroy.Plan plan = offer(2,2677,"Destroy",null).plan;
        player.getInventory().items.set(2,null);
        assertEquals(0,Native950InventoryDestroy.destroy(player,containers,plan,false).destroyed);
        assertNull(player.getInventory().items.get(2));
    }

    @Test public void anEqualReplacementInTheSameSlotIsNotTheItemThatWasConfirmed() {
        player.getInventory().items.set(2,new Item(2677,1));
        Native950InventoryDestroy.Plan plan = offer(2,2677,"Destroy",null).plan;
        Item replacement = new Item(2677,1);
        player.getInventory().items.set(2,replacement);
        Native950InventoryDestroy.Result result = Native950InventoryDestroy.destroy(player,containers,plan,false);
        assertEquals(0,result.destroyed);
        assertSame(replacement,player.getInventory().items.get(2));
    }

    @Test public void anItemMovedToAnotherSlotIsNotDestroyedFromItsOldOne() {
        Item held = new Item(2677,1);
        player.getInventory().items.set(2,held);
        Native950InventoryDestroy.Plan plan = offer(2,2677,"Destroy",null).plan;
        player.getInventory().items.set(2,null);
        player.getInventory().items.set(11,held);
        assertEquals(0,Native950InventoryDestroy.destroy(player,containers,plan,false).destroyed);
        assertSame(held,player.getInventory().items.get(11));
    }

    @Test public void aForgedSlotOrItemIdIsRefusedAtClickTime() {
        Item held = new Item(2677,1); player.getInventory().items.set(2,held);
        for (int[] request : new int[][]{{-1,2677},{28,2677},{2,700},{1,2677}}) {
            Native950InventoryDestroy.Offer offer = offer(request[0],request[1],"Destroy",null);
            assertNull(offer.plan);
            assertNotNull(offer.reason);
        }
        assertSame(held,player.getInventory().items.get(2));
    }

    @Test public void aStackThatGrewBeforeTheAnswerStillLosesExactlyOne() {
        Item stack = new Item(700,4);
        player.getInventory().items.set(2,stack);
        Native950InventoryDestroy.Plan plan = offer(2,700,"Destroy",null).plan;
        assertEquals(4,plan.held);
        stack.setAmount(9); // another action added to the stack while the box was open
        assertEquals(1,Native950InventoryDestroy.destroy(player,containers,plan,false).destroyed);
        assertEquals(8,player.getInventory().items.get(2).getAmount());
    }

    @Test public void chargedAttributedAndAugmentedItemsAreRefusedOutright() {
        Item charged = new Item(2677,1,10); player.getInventory().items.set(2,charged);
        assertNull(offer(2,2677,"Destroy",null).plan);
        assertSame(charged,player.getInventory().items.get(2));

        Item attributed = new Item(2677,1);
        ConcurrentHashMap<TemporaryAttributes.Key,Object> attributes = new ConcurrentHashMap<>();
        attributes.put(TemporaryAttributes.Key.ITEM_INVENTION_DATA,"fixture");
        attributed.setAttributes(attributes);
        player.getInventory().items.set(2,attributed);
        assertNull(offer(2,2677,"Destroy",null).plan);
        assertSame(attributed,player.getInventory().items.get(2));

        Item augmented = new Item(2677,1);
        augmented.setInventionData(new com.rs.game.player.actions.invention.InventionData(4321.5));
        player.getInventory().items.set(2,augmented);
        Native950InventoryDestroy.Offer offer = offer(2,2677,"Destroy",null);
        assertNull(offer.plan);
        assertTrue(offer.reason.contains("special state"));
        assertSame(augmented,player.getInventory().items.get(2));
    }

    @Test public void aSpecialStateCopyElsewhereWithdrawsAllAndAbortsIt() {
        player.getInventory().items.set(2,new Item(2677,1));
        player.getInventory().items.set(7,new Item(2677,1));
        Native950InventoryDestroy.Plan plan = offer(2,2677,"Destroy",null).plan;
        assertTrue(plan.offersAll);
        player.getInventory().items.get(7).setInventionData(
                new com.rs.game.player.actions.invention.InventionData(12.5));
        Native950InventoryDestroy.Result result = Native950InventoryDestroy.destroy(player,containers,plan,true);
        assertEquals(0,result.destroyed);
        assertTrue(result.reason.contains("special state"));
        assertNotNull(player.getInventory().items.get(2));
        assertNotNull(player.getInventory().items.get(7));
    }

    @Test public void deadLockedInactiveAndTeleportingPlayersNeitherOfferNorDestroy() {
        player.getInventory().items.set(2,new Item(2677,1));
        Native950InventoryDestroy.Plan plan = offer(2,2677,"Destroy",null).plan;
        assertNotNull(plan);
        player.setHitpoints(0); assertBlocked(plan);   player.setHitpoints(100);
        player.lock(20);        assertBlocked(plan);   player.unlock();
        player.setActive(false); assertBlocked(plan);  player.setActive(true);
        player.setNextWorldTile(new WorldTile(3213,3215,0)); assertBlocked(plan);
        player.setNextWorldTile(null);
        player.getTemporaryAttributtes().put("teleporting",true); assertBlocked(plan);
        player.getTemporaryAttributtes().remove("teleporting");
        assertEquals(1,Native950InventoryDestroy.destroy(player,containers,plan,false).destroyed);
    }

    @Test public void theControllerDeleteVetoStopsTheWholeTransaction() throws Exception {
        player.getInventory().items.set(2,new Item(2677,1));
        player.getInventory().items.set(8,new Item(2677,1));
        Native950InventoryDestroy.Plan plan = offer(2,2677,"Destroy",null).plan;
        install(new Controller() { public void start(){} @Override public boolean canDeleteInventoryItem(int id,int amount) {
            assertEquals(2677,id); assertEquals(2,amount); return false;
        } });
        Native950InventoryDestroy.Result result = Native950InventoryDestroy.destroy(player,containers,plan,true);
        assertEquals(0,result.destroyed);
        assertNotNull(player.getInventory().items.get(2));
        assertNotNull(player.getInventory().items.get(8));
    }

    @Test public void anotherPlayersContainerCannotDestroyThisBackpack() {
        player.getInventory().items.set(2,new Item(2677,1));
        Native950InventoryDestroy.Plan plan = offer(2,2677,"Destroy",null).plan;
        Player other = player("other");
        Native950Containers otherContainers = new Native950Containers(other,catalog);
        assertNull(Native950InventoryDestroy.offer(player,otherContainers,2,2677,"Destroy",null).plan);
        assertEquals(0,Native950InventoryDestroy.destroy(player,otherContainers,plan,false).destroyed);
        assertEquals(2677,player.getInventory().items.get(2).getId());
    }

    @Test public void destroyRequiresTheContainersOwnerThread() throws Exception {
        player.getInventory().items.set(2,new Item(2677,1));
        Native950InventoryDestroy.Plan plan = offer(2,2677,"Destroy",null).plan;
        AtomicReference<Throwable> failure = new AtomicReference<Throwable>();
        Thread thread = new Thread(() -> {
            try { Native950InventoryDestroy.destroy(player,containers,plan,false); }
            catch (Throwable problem) { failure.set(problem); }
        });
        thread.start(); thread.join(5000);
        assertFalse(thread.isAlive());
        assertTrue(failure.get() instanceof IllegalStateException);
        assertEquals(2677,player.getInventory().items.get(2).getId());
    }

    // ---- the Destroy-is-not-Drop guarantee ------------------------------------------------

    @Test public void destroyNeverPutsAnythingOnTheGroundAndDropStillRefusesDestroyItems() {
        List<FloorItem> region = ground();
        int before = region.size();
        player.getInventory().items.set(2,new Item(2677,1));
        // The Drop transaction must keep refusing a Destroy item outright.
        Native950InventoryDrop.Result dropped = Native950InventoryDrop.drop(player,containers,2,2677);
        assertEquals(0,dropped.moved);
        assertNull(dropped.groundItem);
        assertEquals(2677,player.getInventory().items.get(2).getId());
        // The Destroy transaction removes it without creating any floor item.
        Native950InventoryDestroy.Plan plan = offer(2,2677,"Destroy",null).plan;
        assertEquals(1,Native950InventoryDestroy.destroy(player,containers,plan,false).destroyed);
        assertNull(player.getInventory().items.get(2));
        assertEquals(before,ground().size());
    }

    // ---- helpers ---------------------------------------------------------------------------

    private void assertBlocked(Native950InventoryDestroy.Plan plan) {
        Native950InventoryDestroy.Result result = Native950InventoryDestroy.destroy(player,containers,plan,false);
        assertEquals(0,result.destroyed);
        assertNotNull(result.reason);
        assertNotNull(player.getInventory().items.get(2));
    }
    private Native950InventoryDestroy.Offer offer(int slot,int id,String option,String warning) {
        return Native950InventoryDestroy.offer(player,containers,slot,id,option,warning);
    }
    private List<FloorItem> ground() { return World.getRegion(tile.getRegionId()).getGroundItemsSafe(); }
    private static Native950ItemCatalog.Entry entry(int id,boolean stackable,String first,String last) {
        return new Native950ItemCatalog.Entry(id,"Fixture "+id,stackable,new String[]{first,null,null,null,last});
    }
    private Player player(String name) {
        EmbeddedChannel channel = new EmbeddedChannel(); channels.add(channel);
        Player result = Player.createNative950(name,tile,channel); result.setActive(true); return result;
    }
    private void install(Controller controller) throws Exception {
        controller.setPlayer(player);
        Field field = ControlerManager.class.getDeclaredField("controler"); field.setAccessible(true);
        field.set(player.getControlerManager(),controller);
        field = ControlerManager.class.getDeclaredField("inited"); field.setAccessible(true);
        field.setBoolean(player.getControlerManager(),true);
    }
}
