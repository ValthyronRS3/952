package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.TemporaryAttributes.Key;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.game.player.actions.invention.InventionData.Gizmo;
import com.rs.game.player.actions.invention.InventionData.Perk;
import com.rs.game.player.controllers.Controller;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.*;
import java.lang.reflect.Field;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

/** Real native containers, ordinary and typed escrow, the safe-death table, degradation math and the same character checkpoint; no account files. */
public class Native950DeathLedgerTest {
    private static final long NOW=1_800_000_000_000L;
    private EmbeddedChannel channel;
    private Player player;
    private Native950Containers containers;
    private Native950ItemCatalog catalog;
    private final Native950DeathLedger.Policy values=item->Native950DeathLedger.baseId(item)*1000;
    @Before public void setup() {
        channel=new EmbeddedChannel();
        player=Player.createNative950("death-ledger",new WorldTile(3217,3258,0),channel);
        player.setActive(true);player.setCreationDate(NOW-100L*60*60*1000);
        List<Native950ItemCatalog.Entry> types=new ArrayList<>();
        types.add(new Native950ItemCatalog.Entry(995,"Coins",true,new String[]{"Add to pouch"}));
        for(int id=100;id<140;id++)types.add(new Native950ItemCatalog.Entry(id,"Test item "+id,id==139,new String[]{"Wear"},id==100?0:-1,id==100?1:0));
        catalog=new Native950ItemCatalog(types);
        containers=new Native950Containers(player,catalog);Native950Skilling.attach(player,containers);
        Native950DeathLedger.binding(player,true);Native950DeathLedger.acknowledge(player);
    }
    @After public void cleanup(){channel.finishAndReleaseAll();}
    private void fill(int count){for(int i=0;i<count;i++)player.getInventory().items.set(i,new Item(100+i,1));}
    private String die(){return Native950DeathLedger.onDeath(player,values,NOW,()->{});}
    private int carried(){return player.getInventory().items.getUsedSlots()+player.getEquipment().getItems().getUsedSlots();}
    private void state(List<Native950DeathLedger.Row> rows){Native950FeatureState.put(player,2,Native950DeathLedger.encode(new Native950DeathLedger.State(true,rows)));}
    /** A degradable item with a real charge record and the instance UUID the state layer requires. */
    private static Item charged(int id,int max,int left){Item item=new Item(id,1);item.setChargesData(new ChargesData(id,id,-1,max,left));item.generateUUID();return item;}
    private static Item augmented(int id,int original){Item item=new Item(id,1);InventionData data=new InventionData(0);data.setOriginalItemId(original);item.setInventionData(data);item.generateUUID();return item;}
    private static UUID uuid(Item item){return Native950ItemState.capture(item).instanceId();}

    @Test public void ordinaryDeathKeepsThreeMostValuableAndMovesOnlyOtherStacks() {
        fill(6);Item best=player.getInventory().getItem(5);
        assertTrue(die().contains("3 item stacks"));assertEquals(3,carried());
        assertSame(best,player.getInventory().getItem(5));
        assertEquals(3,Native950DeathLedger.rows(player).size());
        assertEquals(102,Native950DeathLedger.rows(player).get(0).id);
        assertEquals(100,Native950DeathLedger.rows(player).get(2).id);
    }
    @Test public void protectItemIsSampledBeforeDeathClosesPrayersAndNeedsPoints()throws Exception {
        protect();fill(6);die();assertEquals(4,carried());assertEquals(2,Native950DeathLedger.rows(player).size());
        player.getPrayer().setPrayerpoints(0);fill(6);die();assertEquals(3,carried());
    }
    /**
     * r6 deathrules, wiki "Skull (status)": "Death in the dangerous area of the Wilderness works differently if the
     * player is skulled"; the skulled-anywhere keep count of zero is in the page's Historical gameplay section.
     * Was skulledDeathKeepsZeroOrOneWithProtectItem (0 kept, then 1 with Protect Item, at Lumbridge).
     */
    @Test public void aSkullOutsideTheDangerousWildernessKeepsTheOrdinaryThreeOrFour()throws Exception {
        player.setSkullInfiniteDelay(0);assertTrue(player.hasSkull());assertFalse(Native950DeathRules.skulledDeath(player));
        fill(6);die();assertEquals(3,carried());
        protect();fill(6);die();assertEquals(4,carried());assertEquals(5,Native950DeathLedger.rows(player).size());
        // The skulled keep count itself is unchanged: zero, one with Protect Item (it applies in the dangerous Wilderness).
        assertEquals(0,Native950DeathLedger.keepCount(true,false));assertEquals(1,Native950DeathLedger.keepCount(true,true));
    }
    @Test public void equipmentAndBackpackAreOneRankedSet() {
        fill(6);player.getInventory().items.set(0,null);player.getEquipment().getItems().set(0,new Item(100));
        die();assertNull(player.getEquipment().getItem(0));assertEquals(3,carried());assertEquals(3,Native950DeathLedger.rows(player).size());
    }
    @Test public void noDurableStoreWarningOrGraceNeverMovesItems() {
        fill(6);Native950DeathLedger.binding(player,false);die();assertEquals(6,carried());
        Native950DeathLedger.binding(player,true);
        Native950FeatureState.put(player,2,null);die();assertEquals(6,carried());
        Native950DeathLedger.acknowledge(player);player.setCreationDate(NOW);die();assertEquals(6,carried());
        player.setCreationDate(0);die();assertEquals(6,carried());assertTrue(Native950DeathLedger.rows(player).isEmpty());
    }
    @Test public void dungeonLocationKeepsAllWithoutTouchingExistingLedger() {
        fill(6);state(Collections.singletonList(new Native950DeathLedger.Row(110,1,110000)));
        player.setLocation(Native950Dungeoneering.entry(0));assertTrue(die().contains("dungeon"));
        assertEquals(6,carried());assertEquals(1,Native950DeathLedger.rows(player).size());
    }
    /** The single policy point: every safe-death source keeps everything and writes no row. */
    @Test public void safeDeathPolicyTableCoversEverySourceAndNothingElse() {
        assertNull(Native950DeathPolicy.safeDeathReason(player,NOW));
        fill(6);
        player.getControlerManager().startControler(new SafeController());
        assertTrue(Native950DeathPolicy.safeDeathReason(player,NOW).contains("safe area"));assertTrue(die().contains("safe area"));assertEquals(6,carried());
        player.getControlerManager().forceStop();
        player.getTemporaryAttributtes().put("safedeath",Boolean.TRUE);
        assertTrue(die().contains("safe area"));assertEquals(6,carried());player.getTemporaryAttributtes().remove("safedeath");
        // Player.sendDeath consumes the attribute before its task runs and passes the flag instead.
        assertEquals(Native950DeathPolicy.SAFE_AREA,Native950DeathLedger.onDeath(player,true));assertEquals(6,carried());
        Native950FeatureState.put(player,Native950Tutorial.FEATURE_TAG,new byte[]{1,1,0,0});
        assertTrue(die().contains("tutorial"));assertEquals(6,carried());Native950FeatureState.put(player,Native950Tutorial.FEATURE_TAG,null);
        player.setLocation(Native950Dungeoneering.entry(0));assertTrue(die().contains("dungeon"));player.setLocation(new WorldTile(3217,3258,0));
        Native950DeathLedger.binding(player,false);assertEquals("Your items have been kept.",die());Native950DeathLedger.binding(player,true);
        Native950FeatureState.put(player,2,null);assertTrue(die().contains("Speak to Death"));Native950DeathLedger.acknowledge(player);
        player.setCreationDate(NOW-Native950DeathPolicy.FREE_MILLIS+1);assertTrue(die().contains("free-death"));
        player.setCreationDate(NOW-Native950DeathPolicy.FREE_MILLIS);assertNull(Native950DeathPolicy.safeDeathReason(player,NOW));
        assertEquals(6,carried());assertTrue(Native950DeathLedger.rows(player).isEmpty());
        assertTrue(die().contains("3 item stacks"));assertEquals(3,carried());
    }
    private static final class SafeController extends Controller implements Native950DeathPolicy.SafeDeath { @Override public void start(){} }
    /**
     * r6 deathrules (user decision: the wiki replaces the refusal). Wiki "Death (mechanic)": earlier holdings move
     * to overflow storage, which "can hold up to 50 items. If the overflow storage becomes full, cheaper items will
     * be permanently destroyed in priority to make room for the more expensive ones." Was
     * repeatedDeathsPreserveEarlierEscrowAndOverflowKeepsAllNewItems (a full ledger refused the death).
     */
    @Test public void repeatedDeathsMoveEarlierEscrowToOverflowAndDestroyTheCheapestBeyondFifty() {
        fill(6);die();fill(6);die();
        List<Native950DeathLedger.Row> rows=Native950DeathLedger.rows(player);assertEquals(6,rows.size());
        for(int i=0;i<3;i++){assertTrue(rows.get(i).overflow());assertFalse(rows.get(i+3).overflow());}
        List<Native950DeathLedger.Row> full=new ArrayList<>();
        for(int i=0;i<Native950DeathLedger.MAX_ROWS;i++)full.add(new Native950DeathLedger.Row(110,1,110000));
        state(full);fill(6);assertTrue(die().contains("3 item stacks"));assertEquals(3,carried());
        rows=Native950DeathLedger.rows(player);
        assertEquals(Native950DeathLedger.MAX_OVERFLOW_ROWS+3,rows.size());
        int overflow=0;for(Native950DeathLedger.Row row:rows)if(row.overflow())overflow++;
        assertEquals(Native950DeathLedger.MAX_OVERFLOW_ROWS,overflow);
    }
    /** Metadata outside the whitelist cannot be saved, so the whole loadout is retained; nothing is written. */
    @Test public void unsupportedMetadataRetainsTheWholeLoadoutAndWritesNothing() {
        fill(6);Item odd=player.getInventory().getItem(0);
        java.util.concurrent.ConcurrentHashMap<Key,Object> attributes=new java.util.concurrent.ConcurrentHashMap<>();attributes.put(Key.BANK_TOTAL,Integer.valueOf(1));odd.setAttributes(attributes);
        assertTrue(die().contains("cannot be saved safely"));assertEquals(6,carried());assertSame(odd,player.getInventory().getItem(0));
        assertTrue(Native950DeathLedger.rows(player).isEmpty());
    }
    /** A bare charge count is supported state now: it is ranked, escrowed with its charges and reclaimed intact. */
    @Test public void bareChargeCountIsEscrowedWithChargesPreserved() {
        fill(6);Item charged=player.getInventory().getItem(0);charged.setCharges(12);UUID id=uuid(charged);
        die();assertEquals(3,carried());assertNull(player.getInventory().getItem(0));
        Native950DeathLedger.Row row=null;for(Native950DeathLedger.Row r:Native950DeathLedger.rows(player))if(r.id==100)row=r;
        assertNotNull(row);assertTrue(row.typed());assertEquals(12,row.state.materialize(100,1).getCharges());assertEquals(id,row.state.instanceId());
    }
    /** Charged, degradable and augmented items are one ranked set with ordinary items, valued by their base item. */
    @Test public void typedItemsRankLikeOrdinaryItemsByBaseValueAndKeepMetadataThroughEscrow() {
        Item helm=charged(100,1000,750),whip=augmented(101,138);
        player.getInventory().items.set(0,helm);player.getInventory().items.set(1,whip);
        for(int i=2;i<6;i++)player.getInventory().items.set(i,new Item(108+i,1));
        UUID helmId=uuid(helm),whipId=uuid(whip);
        assertTrue(die().contains("3 item stacks"));
        // The augmented item is valued as its base item 138 (dearest), so it is kept; the helm (100) is lost.
        assertSame(whip,player.getInventory().getItem(1));assertNull(player.getInventory().getItem(0));
        List<Native950DeathLedger.Row> rows=Native950DeathLedger.rows(player);
        assertEquals(3,rows.size());assertEquals(111,rows.get(0).id);assertEquals(110,rows.get(1).id);assertEquals(100,rows.get(2).id);
        assertTrue(rows.get(2).typed());assertFalse(rows.get(0).typed());
        Item back=rows.get(2).state.materialize(100,1);
        assertEquals(750,back.getChargesData().getChargesLeft());assertEquals(1000,back.getChargesData().getMaxCharges());assertEquals(helmId,uuid(back));
        assertEquals(whipId,uuid(player.getInventory().getItem(1)));
        // Three dearer stacks push the augmented whip out of the protected three; its state survives the round trip.
        // (r6 deathrules: this used a skull at Lumbridge to seize everything, which the wiki now treats as an
        // ordinary death - a skull matters only in the dangerous Wilderness.)
        for(int i=6;i<9;i++)player.getInventory().items.set(i,new Item(114+i,1));
        Native950DeathLedger.onDeath(player,item->item.getId()==101?values.unitValue(item):values.unitValue(item)*10,NOW,()->{});
        assertEquals(3,carried());assertNull(player.getInventory().getItem(1));
        Native950DeathLedger.Row whipRow=null;for(Native950DeathLedger.Row r:Native950DeathLedger.rows(player))if(r.id==101)whipRow=r;
        assertNotNull(whipRow);assertEquals(138,whipRow.state.materialize(101,1).getInventionData().getOriginalItemId());assertEquals(whipId,whipRow.state.instanceId());
        assertEquals(138000,whipRow.unitValue);
    }
    @Test public void typedRowCodecRoundTripsAndLegacyVersionOneStillDecodes()throws Exception {
        Item helm=charged(100,1000,750);
        Native950DeathLedger.Row typed=new Native950DeathLedger.Row(100,1,100000,Native950ItemState.capture(helm)),plain=new Native950DeathLedger.Row(110,5,110000);
        byte[] encoded=Native950DeathLedger.encode(new Native950DeathLedger.State(true,Arrays.asList(typed,plain)));
        assertEquals(5,encoded[0]); // codec5 persists the Elite Dungeon spotlight flag
        Native950DeathLedger.State decoded=Native950DeathLedger.decode(encoded);
        assertTrue(decoded.warned);assertEquals(typed,decoded.rows.get(0));assertEquals(plain,decoded.rows.get(1));
        assertEquals(750,decoded.rows.get(0).state.materialize(100,1).getChargesData().getChargesLeft());
        ByteArrayOutputStream legacy=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(legacy);
        out.writeByte(1);out.writeBoolean(true);out.writeShort(1);out.writeInt(110);out.writeInt(5);out.writeInt(110000);out.close();
        Native950DeathLedger.State old=Native950DeathLedger.decode(legacy.toByteArray());
        assertEquals(plain,old.rows.get(0));assertFalse(old.rows.get(0).typed());
        // Version 2 (typed rows, no flag byte) still decodes, as every pre-round-2 profile carries.
        ByteArrayOutputStream two=new ByteArrayOutputStream();DataOutputStream v2=new DataOutputStream(two);
        v2.writeByte(2);v2.writeBoolean(true);v2.writeShort(1);v2.writeInt(110);v2.writeInt(5);v2.writeInt(110000);v2.writeByte(0);v2.close();
        Native950DeathLedger.State second=Native950DeathLedger.decode(two.toByteArray());
        assertEquals(plain,second.rows.get(0));assertFalse(second.rows.get(0).overflow());assertFalse(second.rows.get(0).deathsDeal());
        // Version 3 flags round trip and reject anything outside the two defined bits.
        Native950DeathLedger.Row flagged=plain.withFlags(Native950DeathLedger.FLAG_OVERFLOW|Native950DeathLedger.FLAG_DEATHS_DEAL);
        assertEquals(flagged,Native950DeathLedger.decode(Native950DeathLedger.encode(
                new Native950DeathLedger.State(false,Arrays.asList(flagged)))).rows.get(0));
        assertTrue(flagged.overflow()&&flagged.deathsDeal()&&!plain.overflow());
        try{new Native950DeathLedger.Row(110,5,110000,Native950ItemState.EMPTY,8);fail();}catch(IllegalArgumentException expected){}
        try{new Native950DeathLedger.Row(100,2,100,Native950ItemState.capture(helm));fail();}catch(IllegalArgumentException expected){}
    }
    /** The escrow field is bounded in bytes, not only rows: typed rows cannot exceed the 16,384-byte field. */
    @Test public void escrowCapacityIsBoundedByFieldBytesAndKeepsItemsWhenExceeded() {
        Item big=augmented(101,138);Gizmo[] gizmos=new Gizmo[2];
        for(int g=0;g<2;g++){Perk[] perks={new Perk(1,1),new Perk(2,2)};int[][] materials=new int[9][];for(int m=0;m<9;m++)materials[m]=new int[]{m+1,3};gizmos[g]=new Gizmo(perks,materials);}
        big.getInventionData().setGizmos(gizmos);
        Native950DeathLedger.Row row=new Native950DeathLedger.Row(101,1,101000,Native950ItemState.capture(big));
        assertTrue(row.encodedSize()>100);
        int fit=(Native950DeathLedger.MAX_BYTES-4)/row.encodedSize();
        List<Native950DeathLedger.Row> rows=new ArrayList<>();for(int i=0;i<fit;i++)rows.add(row);
        state(rows);assertEquals(fit,Native950DeathLedger.rows(player).size());
        rows.add(row);try{new Native950DeathLedger.State(true,rows);fail();}catch(IllegalArgumentException expected){}
        // r6 deathrules: with more stacks held than the wiki's 50-item overflow storage can take, a further death
        // destroys the cheapest to make room (was: the death was refused and every carried item kept).
        assertTrue(fit>Native950DeathLedger.MAX_OVERFLOW_ROWS);
        fill(7);
        String message=die();
        assertTrue(message,message.contains("4 item stacks"));
        assertEquals(3,carried());assertEquals(Native950DeathLedger.MAX_OVERFLOW_ROWS+4,Native950DeathLedger.rows(player).size());
    }
    @Test public void coinsAreAlwaysRetainedAndUnsupportedPolicyKeepsItsOriginalItem() {
        fill(6);player.getInventory().items.set(6,new Item(995,10000));
        Item special=player.getInventory().getItem(0);
        Native950DeathLedger.onDeath(player,item->item.getId()==100?-1:values.unitValue(item),NOW,()->{});
        assertSame(special,player.getInventory().getItem(0));assertEquals(10000,player.getInventory().getItem(6).getAmount());
        assertEquals(2,Native950DeathLedger.rows(player).size());
    }
    @Test public void malformedLedgerIsPreservedAndNoNewItemsAreRemoved() {
        fill(6);byte[] invalid={9,0,0,0};Native950FeatureState.put(player,2,invalid);
        assertTrue(die().contains("repair"));assertEquals(6,carried());
        assertArrayEquals(invalid,Native950FeatureState.stored(player).get(2));
        assertTrue(Native950DeathLedger.reclaim(player,0,null).contains("repair"));
    }
    @Test public void featureCapacityFailureRetainsEveryItemBeforeAnyMutation() {
        fill(6);Native950FeatureCapacityTestSupport.fill(player,0);
        assertTrue(die().contains("unavailable"));assertEquals(6,carried());assertTrue(Native950DeathLedger.rows(player).isEmpty());
    }
    @Test public void reclaimCommitsCoinsOutputAndRowTogetherAndRejectsStaleRepeat() {
        Native950DeathLedger.Row row=new Native950DeathLedger.Row(110,1,110000);state(Collections.singletonList(row));
        player.getInventory().items.set(0,new Item(995,200));
        assertTrue(Native950DeathLedger.reclaim(player,0,row,()->{}).startsWith("You reclaim"));
        assertEquals(90,player.getInventory().getItem(0).getAmount());assertEquals(110,player.getInventory().getItem(1).getId());
        assertTrue(Native950DeathLedger.rows(player).isEmpty());
        assertTrue(Native950DeathLedger.reclaim(player,0,row,()->{}).contains("changed"));assertEquals(90,player.getInventory().getItem(0).getAmount());
    }
    /** Death returns typed items exactly as held: no degradation, same UUID, fee paid, atomic. */
    @Test public void reclaimTypedRowFromDeathRestoresMetadataWithoutDegradation() {
        Item helm=charged(100,1000,750);UUID id=uuid(helm);
        Native950DeathLedger.Row row=new Native950DeathLedger.Row(100,1,100000,Native950ItemState.capture(helm));state(Collections.singletonList(row));
        player.getInventory().items.set(0,new Item(995,90));
        assertTrue(Native950DeathLedger.reclaim(player,0,row,()->{}).contains("need"));assertEquals(90,player.getInventory().getItem(0).getAmount());
        player.getInventory().items.set(0,new Item(995,200));
        assertTrue(Native950DeathLedger.reclaim(player,0,row,()->{}).startsWith("You reclaim"));
        assertEquals(100,player.getInventory().getItem(0).getAmount());
        Item back=player.getInventory().getItem(1);assertEquals(100,back.getId());assertEquals(750,back.getChargesData().getChargesLeft());assertEquals(id,uuid(back));
        assertTrue(Native950DeathLedger.rows(player).isEmpty());
        assertTrue(Native950DeathLedger.reclaim(player,0,row,()->{}).contains("changed"));
    }
    /** Gravestone retrieval: free, the exact row leaves and the caller's degraded copy lands, or nothing moves. */
    @Test public void releaseIsFreeAtomicAndRefusesMismatchedOrFullBackpack() {
        Item helm=charged(100,1000,750);UUID id=uuid(helm);
        Native950DeathLedger.Row row=new Native950DeathLedger.Row(100,1,100000,Native950ItemState.capture(helm)),other=new Native950DeathLedger.Row(110,1,110000);
        state(Arrays.asList(other,row));
        Item degraded=Native950ItemState.copy(helm);degraded.setChargesData(Native950DeathPolicy.degraded(helm.getChargesData(),70));
        assertTrue(Native950DeathLedger.release(player,row,new Item(101,1),()->{}).contains("changed"));
        for(int i=0;i<28;i++)player.getInventory().items.set(i,new Item(120));
        assertTrue(Native950DeathLedger.release(player,row,degraded,()->{}).contains("space"));assertEquals(2,Native950DeathLedger.rows(player).size());
        player.getInventory().items.set(0,null);
        assertTrue(Native950DeathLedger.release(player,row,degraded,()->{}).startsWith("You retrieve"));
        Item back=player.getInventory().getItem(0);assertEquals(550,back.getChargesData().getChargesLeft());assertEquals(id,uuid(back));
        assertEquals(Collections.singletonList(other),Native950DeathLedger.rows(player));
        assertTrue(Native950DeathLedger.release(player,row,degraded,()->{}).contains("no longer"));
    }
    @Test public void degradationMathFollowsTheWikiPercentagesAndCaps() {
        assertEquals(10,Native950DeathPolicy.degradePercent(90));assertEquals(10,Native950DeathPolicy.degradePercent(92));assertEquals(20,Native950DeathPolicy.degradePercent(89));assertEquals(20,Native950DeathPolicy.degradePercent(0));
        assertEquals(200,Native950DeathPolicy.chargesLost(1000,1000,20));assertEquals(100,Native950DeathPolicy.chargesLost(1000,1000,10));
        assertEquals(30,Native950DeathPolicy.chargesLost(1000,30,20)); // "an item with 3% charge will only lose 3%"
        assertEquals(0,Native950DeathPolicy.chargesLost(1000,0,20));assertEquals(100,Native950DeathPolicy.chargesLost(999,999,10));
        ChargesData after=Native950DeathPolicy.degraded(new ChargesData(1,2,3,60000,60000),90);
        assertEquals(54000,after.getChargesLeft());assertEquals(60000,after.getMaxCharges());assertEquals(3,after.getBrokenId());
        assertEquals(7200L*Native950ChargePack.UNIT,Native950DeathPolicy.augmentedDrainUnits(1.0,Long.MAX_VALUE));
        assertEquals(Math.round(0.875*7200*Native950ChargePack.UNIT),Native950DeathPolicy.augmentedDrainUnits(0.875,Long.MAX_VALUE));
        assertEquals(5000,Native950DeathPolicy.augmentedDrainUnits(1.0,5000));assertEquals(0,Native950DeathPolicy.augmentedDrainUnits(0,5000));
        try{Native950DeathPolicy.chargesLost(0,0,20);fail();}catch(IllegalArgumentException expected){}
        try{Native950DeathPolicy.augmentedDrainUnits(-1,5);fail();}catch(IllegalArgumentException expected){}
    }
    @Test public void insufficientCoinsAndFullBackpackAreNoOpButSpentCoinSlotCanBeUsed() {
        Native950DeathLedger.Row row=new Native950DeathLedger.Row(110,1,110000);state(Collections.singletonList(row));
        player.getInventory().items.set(0,new Item(995,109));
        assertTrue(Native950DeathLedger.reclaim(player,0,row,()->{}).contains("need"));assertEquals(109,player.getInventory().getItem(0).getAmount());
        for(int i=1;i<28;i++)player.getInventory().items.set(i,new Item(120));
        player.getInventory().items.set(0,new Item(995,200));
        assertTrue(Native950DeathLedger.reclaim(player,0,row,()->{}).contains("space"));assertEquals(200,player.getInventory().getItem(0).getAmount());
        player.getInventory().items.set(0,new Item(995,110));
        assertTrue(Native950DeathLedger.reclaim(player,0,row,()->{}).startsWith("You reclaim"));assertEquals(110,player.getInventory().getItem(0).getId());
        assertTrue(Native950DeathLedger.rows(player).isEmpty());
    }
    @Test public void deadLockedAndUnboundPlayersCannotReclaim() {
        Native950DeathLedger.Row row=new Native950DeathLedger.Row(110,1,110000);state(Collections.singletonList(row));
        player.getInventory().items.set(0,new Item(995,110));
        player.setHitpoints(0);assertTrue(Native950DeathLedger.reclaim(player,0,row,()->{}).contains("cannot"));
        player.setHitpoints(100);player.lock();assertTrue(Native950DeathLedger.reclaim(player,0,row,()->{}).contains("cannot"));player.unlock();
        Native950DeathLedger.binding(player,false);assertTrue(Native950DeathLedger.reclaim(player,0,row,()->{}).contains("cannot"));
        assertEquals(1,Native950DeathLedger.rows(player).size());assertEquals(995,player.getInventory().getItem(0).getId());
    }
    @Test public void codecRejectsInvalidRowsVersionLengthAndOverflow() {
        assertEquals(100,Native950DeathLedger.fee(1,1));assertEquals(1000,Native950DeathLedger.fee(10000,100));
        assertEquals(3,Native950DeathLedger.keepCount(false,false));assertEquals(4,Native950DeathLedger.keepCount(false,true));
        assertEquals(0,Native950DeathLedger.keepCount(true,false));assertEquals(1,Native950DeathLedger.keepCount(true,true));
        for(byte[] bad:new byte[][]{new byte[0],{1,0,0,1},{1,2,0,0},{6,0,0,0},{1,0,0,0,1},{2,0,0,1},{2,0,0,0,1},
                {2,0,0,1,0,0,0,100,0,0,0,1,0,0,0,1,5},{2,0,0,1,0,0,0,100,0,0,0,1,0,0,0,1,1,7},
                {3,0,0,1,0,0,0,100,0,0,0,1,0,0,0,1,4,0},  // flag byte outside FLAG_MASK
                {3,0,0,1,0,0,0,100,0,0,0,1,0,0,0,1,0},  // version 3 row missing its state length
                {4,0,0,1,0,0,0,100,0,0,0,1,0,0,0,0,0,0,0,1,4,0},  // version 4: flag byte outside FLAG_MASK
                {4,0,0,1,0,0,0,100,0,0,0,1,0,0,0,0,0,0,0,0,0,0}, // version 4: unit value 0
                {4,0,0,1,0,0,0,100,0,0,0,1,0,0,0,1,0,0}}) {      // version 4 row with an int value (truncated long)
            try{Native950DeathLedger.decode(bad);fail(Arrays.toString(bad));}catch(IllegalArgumentException expected){}
        }
        assertTrue(Native950DeathLedger.decode(new byte[]{2,0,0,0}).rows.isEmpty());
        assertTrue(Native950DeathLedger.decode(new byte[]{3,0,0,0}).rows.isEmpty());
        assertTrue(Native950DeathLedger.decode(new byte[]{4,0,0,0}).rows.isEmpty());
        try{new Native950DeathLedger.Row(995,1,1);fail();}catch(IllegalArgumentException expected){}
        try{new Native950DeathLedger.Row(100,Integer.MAX_VALUE,Integer.MAX_VALUE);fail();}catch(IllegalArgumentException expected){}
    }
    @Test public void completeCharacterCheckpointRestoresEscrowAndInventoryWithoutDuplication()throws Exception {
        fill(6);player.getInventory().items.set(0,charged(100,1000,750));die();player.getInventory().items.set(0,new Item(995,1000));
        Native950Save snapshot=containers.saveSnapshot("death-ledger",3217,3258,0).withSkillProgress(Native950SkillProgress.capture(player));
        byte[] encoded=Native950SaveStore.encode(snapshot);
        java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
        Native950Save loaded=(Native950Save)decode.invoke(null,encoded,"death-ledger");
        EmbeddedChannel restoredChannel=new EmbeddedChannel();
        try {
            Player restored=Player.createNative950("death-ledger",new WorldTile(3217,3258,0),restoredChannel);restored.setActive(true);
            Native950Containers restoredItems=new Native950Containers(restored,catalog);restoredItems.restore(loaded);
            Native950Skilling.attach(restored,restoredItems);loaded.skillProgress().restore(restored);Native950DeathLedger.binding(restored,true);
            assertEquals(3,Native950DeathLedger.rows(restored).size());assertEquals(4,restored.getInventory().items.getUsedSlots());
            assertTrue(Native950DeathLedger.warned(restored));
            Native950DeathLedger.Row row=Native950DeathLedger.rows(restored).get(2);assertTrue(row.typed());
            assertTrue(Native950DeathLedger.reclaim(restored,2,row,()->{}).startsWith("You reclaim"));
            assertEquals(2,Native950DeathLedger.rows(restored).size());assertEquals(5,restored.getInventory().items.getUsedSlots());
            assertEquals(750,restored.getInventory().getItem(1).getChargesData().getChargesLeft());
        }finally{restoredChannel.finishAndReleaseAll();}
    }
    private void protect()throws Exception {
        Prayer prayer=player.getPrayer();boolean[][] flags={new boolean[22],new boolean[38]};flags[0][9]=true;
        Field field=Prayer.class.getDeclaredField("onPrayers");field.setAccessible(true);field.set(prayer,flags);
        field=Prayer.class.getDeclaredField("onPrayersCount");field.setAccessible(true);field.setInt(prayer,1);
        prayer.setPrayerpoints(100);
    }
}
