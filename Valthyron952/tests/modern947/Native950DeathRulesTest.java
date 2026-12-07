package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import com.rs.game.player.Player;
import com.rs.game.player.actions.invention.InventionData;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Round 6 follow-up stream deathrules: the pure rules (no cache needed) and the escrow's save round trip.
 * Every expected value is the RS3 wiki's, fetched 22 September 2026:
 * <ul>
 * <li>Death (mechanic): "0.1% of their value, with a minimum cost of 100 coins per stack"; overflow "can hold up
 *     to 50 items. If the overflow storage becomes full, cheaper items will be permanently destroyed in
 *     priority to make room for the more expensive ones"; value = "Its Grand Exchange price, if it is
 *     available on the Grand Exchange ... degraded items using the price of their ... non-degraded
 *     counterparts ... For untradeable items: the item's value".</li>
 * <li>Items Kept on Death: overflow reclaim "costs 10 times the normal reclaim cost"; never-kept items "will
 *     immediately be lost"; drop-on-death items "will be dropped on death".</li>
 * <li>Skull (status): a skulled death in the dangerous Wilderness protects 0 items by default, one more each for
 *     Protect Item, a fury shark and the powder; Wilderness: the first two squares north of the wall are safe.</li>
 * </ul>
 */
public class Native950DeathRulesTest {
    private static final long NOW = 1_800_000_000_000L;
    private EmbeddedChannel channel;
    private Player player;
    private Native950Containers containers;
    private Native950ItemCatalog catalog;

    @Before public void setup() {
        channel = new EmbeddedChannel();
        player = Player.createNative950("death-rules", new WorldTile(3217, 3258, 0), channel);
        player.setActive(true); player.setCreationDate(NOW - 100L * 60 * 60 * 1000);
        List<Native950ItemCatalog.Entry> types = new ArrayList<Native950ItemCatalog.Entry>();
        types.add(new Native950ItemCatalog.Entry(995, "Coins", true, new String[]{"Add to pouch"}));
        for (int id = 100; id < 140; id++) types.add(new Native950ItemCatalog.Entry(id, "Test item " + id, false, new String[]{"Wear"}, -1, 0));
        catalog = new Native950ItemCatalog(types);
        containers = new Native950Containers(player, catalog);
        Native950Skilling.attach(player, containers);
        Native950DeathLedger.binding(player, true); Native950DeathLedger.acknowledge(player);
    }
    @After public void cleanup() { channel.finishAndReleaseAll(); }

    private static Native950DeathLedger.Row overflowRow(int id, long value) {
        return new Native950DeathLedger.Row(id, 1, value, Native950ItemState.EMPTY, Native950DeathLedger.FLAG_OVERFLOW);
    }

    // ------------------------------------------------------------------ fees and values

    @Test public void theFeeIsATenthOfAPercentPerStackWithAHundredCoinMinimumAndLongValues() {
        assertEquals(100, Native950DeathLedger.fee(1, 1));
        assertEquals(100, Native950DeathLedger.fee(99_999, 1));
        assertEquals(100, Native950DeathLedger.fee(100_000, 1));
        assertEquals(1_136, Native950DeathLedger.fee(1_136_737, 1));          // Sirenic mask guide price
        assertEquals(214_000_000, Native950DeathLedger.fee(214_000_000_000L, 1)); // Christmas cracker guide price
        assertEquals(Long.MAX_VALUE, Native950DeathLedger.fee(Long.MAX_VALUE / 2, 3)); // cannot overflow a long
        // A cracker stack fits the ledger; the overflow fee is ten times the ordinary one, 1% of the value.
        Native950DeathLedger.Row cracker = new Native950DeathLedger.Row(962, 1, 214_000_000_000L);
        assertEquals(214_000_000, cracker.baseFee());
        assertEquals(2_140_000_000, cracker.withFlags(Native950DeathLedger.FLAG_OVERFLOW).fee());
        // Items Kept on Death: overflow is "10 times the normal reclaim cost", so the 100-coin floor becomes 1,000.
        assertEquals(1000, new Native950DeathLedger.Row(100, 1, 1).withFlags(Native950DeathLedger.FLAG_OVERFLOW).fee());
        // A stack whose fee would exceed a coin stack cannot be stored at all (it stays carried at a death).
        try { new Native950DeathLedger.Row(962, 11, 214_000_000_000L); fail(); } catch (IllegalArgumentException expected) { }
    }

    @Test public void valuesComeFromTheGuidePriceOfTheBaseFormElseNothingWithoutACache() {
        // Economy's pinned Module:GEPrices table first.
        assertEquals(Native950GuidePrices.price(4151), Native950DeathRules.unitValueOf(4151));
        assertTrue(Native950DeathRules.unitValueOf(4151) > 0);
        assertEquals(214_000_000_000L, Native950DeathRules.unitValueOf(962));
        // Rune platebody 1127 is not on the Exchange table: its cache value, when a cache is readable here.
        assertEquals(-1, Native950GuidePrices.price(1127));
        com.rs.cache.loaders.ItemDefinitions rune = null;
        try { rune = Native950CacheItems.definition(1127); } catch (RuntimeException noCache) { }
        assertEquals(rune == null || rune.getValue() < 1 ? -1 : rune.getValue(), Native950DeathRules.unitValueOf(1127));
        // An augmented whip is valued as the whip it was made from; a degraded helm as its original.
        Item augmented = new Item(36621, 1);
        InventionData data = new InventionData(0); data.setOriginalItemId(4151); augmented.setInventionData(data);
        assertEquals(4151, Native950DeathRules.valueId(augmented));
        assertEquals(Native950GuidePrices.price(4151), Native950DeathRules.unitValue(augmented));
        Item helm = new Item(4976, 1); helm.setChargesData(new ChargesData(4753, 4976, 4980, 1000, 600));
        assertEquals(4753, Native950DeathRules.valueId(helm));
        assertEquals(Native950GuidePrices.price(4753), Native950DeathRules.unitValue(helm));
    }

    // ------------------------------------------------------------------ the per-item rule

    @Test public void everyWikiRuleMapsToOneDisposition() {
        assertEquals(Native950DeathRules.Disposition.KEPT_FREE, Native950DeathRules.disposition(Native950KeptOnDeath.Rule.ALWAYS, false));
        assertEquals(Native950DeathRules.Disposition.CANDIDATE, Native950DeathRules.disposition(Native950KeptOnDeath.Rule.ALWAYS, true));
        for (boolean wild : new boolean[]{false, true}) {
            assertEquals(Native950DeathRules.Disposition.KEPT_FREE, Native950DeathRules.disposition(Native950KeptOnDeath.Rule.ALWAYS_INCL_WILD, wild));
            assertEquals(Native950DeathRules.Disposition.KEPT_FREE, Native950DeathRules.disposition(Native950KeptOnDeath.Rule.SAFE, wild));
            assertEquals(Native950DeathRules.Disposition.NEVER, Native950DeathRules.disposition(Native950KeptOnDeath.Rule.NEVER, wild));
            assertEquals(Native950DeathRules.Disposition.DROPPED, Native950DeathRules.disposition(Native950KeptOnDeath.Rule.DROPPED, wild));
            assertEquals(Native950DeathRules.Disposition.CANDIDATE, Native950DeathRules.disposition(Native950KeptOnDeath.Rule.RECLAIMABLE, wild));
        }
        assertNull(Native950DeathRules.disposition(null, false));
    }

    /** A never-kept item is destroyed and is not one of the protected three, even when it is the dearest. */
    @Test public void neverKeptItemsAreDestroyedUnprotectedAndDroppedItemsLeaveTheBackpack() {
        for (int i = 0; i < 5; i++) player.getInventory().items.set(i, new Item(100 + i, 1));
        player.getInventory().items.set(5, new Item(139, 1));   // the dearest item, but "never kept"
        Native950DeathLedger.Policy rules = new Native950DeathLedger.Policy() {
            public long unitValue(Item item) { return Native950DeathLedger.baseId(item) * 1000; }
            public Native950DeathRules.Disposition disposition(Item item, boolean wilderness) {
                return item.getId() == 139 ? Native950DeathRules.Disposition.NEVER : Native950DeathRules.Disposition.CANDIDATE;
            }
        };
        String message = Native950DeathLedger.onDeath(player, rules, NOW, new Runnable() { public void run() { } });
        assertTrue(message, message.contains("2 item stacks"));
        assertNull(player.getInventory().getItem(5));                       // gone, not kept, not held
        for (int i = 2; i < 5; i++) assertEquals(100 + i, player.getInventory().getItem(i).getId()); // the three dearest others
        List<Native950DeathLedger.Row> rows = Native950DeathLedger.rows(player);
        assertEquals(2, rows.size());
        for (Native950DeathLedger.Row row : rows) assertTrue(row.id != 139);
        // A death that only destroys a never-kept item escrows nothing, so it owes no office (wiki "Spawning").
        player.getInventory().items.set(10, new Item(139, 1));
        Native950DeathLedger.Outcome outcome = Native950DeathLedger.death(player, rules, NOW, new Runnable() { public void run() { } });
        assertEquals(0, outcome.escrowed);
        assertNull(player.getInventory().getItem(10));
        assertEquals(2, Native950DeathLedger.rows(player).size());
    }

    // ------------------------------------------------------------------ overflow storage

    @Test public void overflowPromotesEverythingAndDestroysTheCheapestBeyondFifty() {
        List<Native950DeathLedger.Row> held = new ArrayList<Native950DeathLedger.Row>();
        for (int i = 0; i < 45; i++) held.add(overflowRow(100, 1000 + i));        // older overflow rows, 1,000-1,044
        for (int i = 0; i < 8; i++) held.add(new Native950DeathLedger.Row(110, 1, 500 + 1000 * i)); // last death's 8 rows
        Native950DeathRules.Overflow result = Native950DeathRules.overflow(held);
        assertEquals(8, result.moved);
        assertEquals(50, result.kept.size());
        assertEquals(3, result.destroyed.size());
        // The three cheapest of all 53 went: the 500- and 1,000-coin rows and the 1,001-coin row.
        assertEquals(Arrays.asList(500L, 1000L, 1001L), sortedValues(result.destroyed));
        for (Native950DeathLedger.Row row : result.kept) assertTrue(row.overflow());
        for (Native950DeathLedger.Row row : result.destroyed) assertTrue(row.overflow());
        // Under the cap nothing is destroyed and the stored order is kept.
        Native950DeathRules.Overflow small = Native950DeathRules.overflow(held.subList(0, 50));
        assertTrue(small.destroyed.isEmpty());
        assertEquals(5, small.moved);
        for (int i = 0; i < 50; i++) assertEquals(held.get(i).withFlags(Native950DeathLedger.FLAG_OVERFLOW), small.kept.get(i));
        assertTrue(Native950DeathRules.overflow(Collections.<Native950DeathLedger.Row>emptyList()).kept.isEmpty());
    }

    @Test public void equalValuesKeepTheEarlierStoredRow() {
        List<Native950DeathLedger.Row> held = new ArrayList<Native950DeathLedger.Row>();
        for (int i = 0; i < 52; i++) held.add(overflowRow(100 + i % 40, 5000));
        Native950DeathRules.Overflow result = Native950DeathRules.overflow(held);
        assertEquals(held.subList(0, 50), result.kept);
        assertEquals(held.subList(50, 52), result.destroyed);
    }

    @Test public void stackValueNotUnitValueDecidesWhatIsCheaper() {
        List<Native950DeathLedger.Row> held = new ArrayList<Native950DeathLedger.Row>();
        for (int i = 0; i < 50; i++) held.add(overflowRow(100, 2000));
        held.add(new Native950DeathLedger.Row(139, 1000, 3, Native950ItemState.EMPTY, 0)); // 3,000 coins as a stack
        Native950DeathRules.Overflow result = Native950DeathRules.overflow(held);
        assertEquals(1, result.destroyed.size());
        assertEquals(2000, result.destroyed.get(0).unitValue);
        assertEquals(139, result.kept.get(49).id);
    }

    // ------------------------------------------------------------------ the Wilderness

    @Test public void onlyTheDangerousWildernessMakesASkullMatter() {
        assertFalse(Native950DeathRules.dangerous(new WorldTile(3100, 3522, 0)));  // the wall row
        assertFalse(Native950DeathRules.dangerous(new WorldTile(3100, 3523, 0)));  // safe strip
        assertFalse(Native950DeathRules.dangerous(new WorldTile(3100, 3524, 0)));  // safe strip
        assertTrue(Native950DeathRules.dangerous(new WorldTile(3100, 3525, 0)));
        assertTrue(Native950DeathRules.inWilderness(new WorldTile(3100, 3523, 0)));
        assertFalse(Native950DeathRules.inWilderness(Native950DeathRules.EDGEVILLE));
        player.setSkullInfiniteDelay(0);
        assertFalse(Native950DeathRules.skulledDeath(player));
        player.setLocation(new WorldTile(3100, 3524, 0));
        assertFalse(Native950DeathRules.skulledDeath(player));
        player.setLocation(new WorldTile(3100, 3600, 0));
        assertTrue(Native950DeathRules.skulledDeath(player));
        player.removeSkull();
        assertFalse(Native950DeathRules.skulledDeath(player));
    }

    @Test public void aSkulledWildernessDeathProtectsAtMostThree() {
        assertEquals(0, Native950DeathLedger.keepCount(true, false, 0));
        assertEquals(1, Native950DeathLedger.keepCount(true, true, 0));
        assertEquals(2, Native950DeathLedger.keepCount(true, false, 2));   // fury shark + powder need Protect Item for the powder
        assertEquals(3, Native950DeathLedger.keepCount(true, true, 2));    // Protect Item + fury shark + powder
    }

    @Test public void skulledLossesFollowTradeability() {
        // Abyssal whip: on the Grand Exchange, so it lies on the ground for anyone.
        Native950DeathRules.Loss whip = Native950DeathRules.skulledLoss(new Item(4151, 1));
        assertNotNull(whip.ground); assertTrue(whip.publicly); assertEquals(4151, whip.ground.getId());
        // An augmented whip is untradeable whatever it was made from: it disappears (no killer to pay).
        Item augmented = new Item(36621, 1);
        InventionData data = new InventionData(0); data.setOriginalItemId(4151); augmented.setInventionData(data);
        assertNull(Native950DeathRules.skulledLoss(augmented).ground);
        // A tradeable degradable "will fully break upon being dropped": its broken form, or nothing.
        Item helm = new Item(4976, 1); helm.setChargesData(new ChargesData(4753, 4976, 4980, 1000, 600));
        Native950DeathRules.Loss broken = Native950DeathRules.skulledLoss(helm);
        assertEquals(4980, broken.ground.getId()); assertTrue(broken.publicly);
        Item dust = new Item(4976, 1); dust.setChargesData(new ChargesData(4753, 4976, -1, 1000, 600));
        assertNull(Native950DeathRules.skulledLoss(dust).ground);
    }

    /** Verify-fix: wiki "Fury shark": "any carried fury sharks upon death in PvP are dropped as regular shark instead, for both players". */
    @Test public void aFurySharkLostInASkulledDeathDropsAsAnOrdinaryShark() {
        Native950DeathRules.Loss fury = Native950DeathRules.skulledLoss(new Item(20429, 1));
        assertNotNull(fury.ground); assertEquals(385, fury.ground.getId()); assertEquals(1, fury.ground.getAmount()); assertTrue(fury.publicly);
    }

    // ------------------------------------------------------------------ codec and save round trip

    @Test public void codecFiveStoresLongValuesAndEarlierVersionsStillDecode() throws Exception {
        Native950DeathLedger.Row cracker = new Native950DeathLedger.Row(962, 1, 214_000_000_000L);
        Native950DeathLedger.Row flagged = overflowRow(110, 110000).withFlags(Native950DeathLedger.FLAG_OVERFLOW | Native950DeathLedger.FLAG_DEATHS_DEAL);
        byte[] encoded = Native950DeathLedger.encode(new Native950DeathLedger.State(true, Arrays.asList(cracker, flagged)));
        assertEquals(5, encoded[0]);
        byte[] versionFour=encoded.clone();versionFour[0]=4;
        assertEquals(Arrays.asList(cracker,flagged),Native950DeathLedger.decode(versionFour).rows);
        Native950DeathLedger.State decoded = Native950DeathLedger.decode(encoded);
        assertEquals(Arrays.asList(cracker, flagged), decoded.rows);
        ByteArrayOutputStream three = new ByteArrayOutputStream(); DataOutputStream out = new DataOutputStream(three);
        out.writeByte(3); out.writeBoolean(true); out.writeShort(1);
        out.writeInt(110); out.writeInt(1); out.writeInt(110000); out.writeByte(Native950DeathLedger.FLAG_OVERFLOW); out.writeByte(0); out.close();
        assertEquals(overflowRow(110, 110000), Native950DeathLedger.decode(three.toByteArray()).rows.get(0));
    }

    /** The full character checkpoint (the .950 save path) keeps overflow rows and a value above 2^31. */
    @Test public void aCheckpointRoundTripKeepsOverflowRowsAndGuidePriceValues() throws Exception {
        List<Native950DeathLedger.Row> held = new ArrayList<Native950DeathLedger.Row>();
        for (int i = 0; i < 50; i++) held.add(overflowRow(100 + i % 30, 1000 + i));
        held.add(new Native950DeathLedger.Row(130, 1, 3_000_000_000L));
        Native950FeatureState.put(player, Native950DeathLedger.TAG, Native950DeathLedger.encode(new Native950DeathLedger.State(true, held)));
        Native950Save snapshot = containers.saveSnapshot("death-rules", 3217, 3258, 0).withSkillProgress(Native950SkillProgress.capture(player));
        byte[] bytes = Native950SaveStore.encode(snapshot);
        java.lang.reflect.Method decode = Native950SaveStore.class.getDeclaredMethod("decode", byte[].class, String.class);
        decode.setAccessible(true);
        Native950Save loaded = (Native950Save) decode.invoke(null, bytes, "death-rules");
        EmbeddedChannel restoredChannel = new EmbeddedChannel();
        try {
            Player restored = Player.createNative950("death-rules", new WorldTile(3217, 3258, 0), restoredChannel);
            restored.setActive(true);
            Native950Containers restoredItems = new Native950Containers(restored, catalog);
            restoredItems.restore(loaded);
            Native950Skilling.attach(restored, restoredItems);
            loaded.skillProgress().restore(restored);
            Native950DeathLedger.binding(restored, true);
            assertEquals(held, Native950DeathLedger.rows(restored));
            assertEquals(3_000_000_000L, Native950DeathLedger.rows(restored).get(50).unitValue);
        } finally { restoredChannel.finishAndReleaseAll(); }
    }

    private static List<Long> sortedValues(List<Native950DeathLedger.Row> rows) {
        List<Long> values = new ArrayList<Long>();
        for (Native950DeathLedger.Row row : rows) values.add(row.unitValue);
        Collections.sort(values);
        return values;
    }
}
