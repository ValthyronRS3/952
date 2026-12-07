package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

/**
 * Round 2 of TOP50 #7: the pure arithmetic and the bounded feature-tag-20 record behind overflow
 * storage, gravestone tiers, item protection and Death's deal. No cache, no account files.
 *
 * <p>Every number here is the RS3 wiki's:
 * <ul>
 * <li>"Reclaiming items from Death after dying costs 0.1% of their value, with a minimum cost of 100 coins
 *     per stack of items" and "they will be moved into overflow storage where they will cost 1% of their
 *     value to reclaim instead. The overflow storage can hold up to 50 items." (Death (mechanic))</li>
 * <li>"Several gravestones can reduce the cost of reclaiming items by 1% and up to 5%." (Death (mechanic))</li>
 * <li>"the cost to reclaim items from death, or the degradation of degradable armour and weapons will be
 *     reduced by 50%" (Death's deal)</li>
 * <li>"10% for level 90 equipment and 20% for lesser level equipment ... an item with 3% charge will only
 *     lose 3% instead of 20%" (Death (mechanic))</li>
 * <li>"a hard cap of being able to protect a maximum of 5 items on death" (Fury shark)</li>
 * </ul>
 */
public class Native950DeathExtrasTest {
    private static final long NOW = 1_800_000_000_000L;
    private EmbeddedChannel channel;
    private Player player;
    private Native950Containers containers;
    private final Native950DeathLedger.Policy values = item -> Native950DeathLedger.baseId(item) * 1000;

    @Before public void setup() {
        channel = new EmbeddedChannel();
        player = Player.createNative950("death-extras", new WorldTile(3217, 3258, 0), channel);
        player.setActive(true); player.setCreationDate(NOW - 100L * 60 * 60 * 1000);
        List<Native950ItemCatalog.Entry> types = new ArrayList<Native950ItemCatalog.Entry>();
        types.add(new Native950ItemCatalog.Entry(995, "Coins", true, new String[]{"Add to pouch"}));
        for (int id = 100; id < 140; id++)
            types.add(new Native950ItemCatalog.Entry(id, "Test item " + id, false, new String[]{"Wear"}, -1, 0));
        // The container store must be able to encode the protection items the plan reads and consumes.
        types.add(new Native950ItemCatalog.Entry(Native950DeathProtection.SIGN, "Sign of item protection", false, new String[]{"Wear"}, Equipment.SLOT_POCKET, 1));
        types.add(new Native950ItemCatalog.Entry(Native950DeathProtection.PORTENT, "Portent of item protection", false, new String[]{"Wear"}, -1, 0));
        types.add(new Native950ItemCatalog.Entry(Native950DeathProtection.RESPITE_II, "Sign of respite II", false, new String[]{"Wear"}, Equipment.SLOT_POCKET, 1));
        containers = new Native950Containers(player, new Native950ItemCatalog(types));
        Native950Skilling.attach(player, containers);
        Native950DeathLedger.binding(player, true); Native950DeathLedger.acknowledge(player);
    }
    @After public void cleanup() { channel.finishAndReleaseAll(); }

    private void fill(int count) { for (int i = 0; i < count; i++) player.getInventory().items.set(i, new Item(100 + i, 1)); }
    private String die() { return Native950DeathLedger.onDeath(player, values, NOW, new Runnable() { public void run() { } }); }
    private int carried() { return player.getInventory().items.getUsedSlots() + player.getEquipment().getItems().getUsedSlots(); }

    // ------------------------------------------------------------------ overflow storage

    @Test public void aSecondDeathMovesTheEarlierStacksToOverflowAtTenTimesTheFee() {
        fill(5); die();
        List<Native950DeathLedger.Row> first = Native950DeathLedger.rows(player);
        assertEquals(2, first.size());
        for (Native950DeathLedger.Row row : first) { assertFalse(row.overflow()); assertEquals(row.baseFee(), row.fee()); }
        int ordinary = first.get(0).fee();
        fill(5); die();
        List<Native950DeathLedger.Row> both = Native950DeathLedger.rows(player);
        assertEquals(4, both.size());
        for (int i = 0; i < 2; i++) {
            assertTrue(both.get(i).overflow());
            assertEquals(both.get(i).baseFee() * Native950DeathLedger.OVERFLOW_MULTIPLIER, both.get(i).fee());
        }
        assertEquals(ordinary * Native950DeathLedger.OVERFLOW_MULTIPLIER, both.get(0).fee());
        for (int i = 2; i < 4; i++) assertFalse(both.get(i).overflow());
        // A third death promotes the second death's rows too, and the first death's rows stay put.
        fill(5); die();
        for (int i = 0; i < 4; i++) assertTrue(Native950DeathLedger.rows(player).get(i).overflow());
    }

    /**
     * r6 deathrules (user decision: the wiki replaces round 2's refusal). Wiki "Death (mechanic)": "The overflow
     * storage can hold up to 50 items. If the overflow storage becomes full, cheaper items will be permanently
     * destroyed in priority to make room for the more expensive ones." Wiki "Items Kept on Death": "the cheapest
     * items are permanently deleted and cannot be reclaimed". Was
     * overflowIsCappedAtFiftyStacksAndTheDeathIsRefusedRatherThanDestroyingItems.
     */
    @Test public void aFullOverflowStorageDestroysTheCheapestToMakeRoomForTheDearer() {
        List<Native950DeathLedger.Row> held = new ArrayList<Native950DeathLedger.Row>();
        // Fifty 1,000-coin stacks already in overflow, and one 2,000-coin stack from the last death still held.
        for (int i = 0; i < Native950DeathLedger.MAX_OVERFLOW_ROWS; i++)
            held.add(new Native950DeathLedger.Row(100 + i % 3, 1, 1000, Native950ItemState.EMPTY, Native950DeathLedger.FLAG_OVERFLOW));
        held.add(new Native950DeathLedger.Row(120, 1, 2000));
        Native950FeatureState.put(player, Native950DeathLedger.TAG,
                Native950DeathLedger.encode(new Native950DeathLedger.State(true, held)));
        fill(5);
        String message = die();
        assertTrue(message, message.contains("Death holds 2 item stacks"));
        assertEquals(3, carried());
        List<Native950DeathLedger.Row> rows = Native950DeathLedger.rows(player);
        assertEquals(Native950DeathLedger.MAX_OVERFLOW_ROWS + 2, rows.size());
        // The dearer moved stack displaced exactly one 1,000-coin stack: the last stored one (equal values keep
        // the earlier row). The kept overflow rows stay in stored order, then this death's two new rows.
        List<Native950DeathLedger.Row> expected = new ArrayList<Native950DeathLedger.Row>(held.subList(0, Native950DeathLedger.MAX_OVERFLOW_ROWS - 1));
        expected.add(held.get(Native950DeathLedger.MAX_OVERFLOW_ROWS).withFlags(Native950DeathLedger.FLAG_OVERFLOW));
        assertEquals(expected, rows.subList(0, Native950DeathLedger.MAX_OVERFLOW_ROWS));
        assertFalse(rows.get(Native950DeathLedger.MAX_OVERFLOW_ROWS).overflow());
        assertFalse(rows.get(Native950DeathLedger.MAX_OVERFLOW_ROWS + 1).overflow());
        // Exactly at the cap nothing is destroyed: fifty overflow rows stay and the new stacks join them.
        held.remove(held.size() - 1);
        Native950FeatureState.put(player, Native950DeathLedger.TAG,
                Native950DeathLedger.encode(new Native950DeathLedger.State(true, held)));
        fill(5);
        assertTrue(die().contains("Death holds"));
        assertEquals(Native950DeathLedger.MAX_OVERFLOW_ROWS + 2, Native950DeathLedger.rows(player).size());
        assertEquals(held, Native950DeathLedger.rows(player).subList(0, Native950DeathLedger.MAX_OVERFLOW_ROWS));
    }

    @Test public void theOverflowMultiplierNeverOverflowsAnIntegerFee() {
        Native950DeathLedger.Row huge = new Native950DeathLedger.Row(100, 1, Integer.MAX_VALUE, Native950ItemState.EMPTY,
                Native950DeathLedger.FLAG_OVERFLOW);
        assertEquals(Integer.MAX_VALUE / 1000, huge.baseFee());
        assertEquals(huge.baseFee() * 10, huge.fee());
        assertTrue(huge.fee() > 0);
    }

    // ------------------------------------------------------------------ fees, tiers and Death's deal

    @Test public void theClaimReductionAndDeathsDealBothCutTheReclaimFee() {
        assertEquals(100, Native950GravestoneTiers.reduce(100, 0));
        assertEquals(99, Native950GravestoneTiers.reduce(100, 1));
        assertEquals(95, Native950GravestoneTiers.reduce(100, 5));
        assertEquals(0, Native950GravestoneTiers.reduce(0, 5));
        try { Native950GravestoneTiers.reduce(-1, 5); fail(); } catch (IllegalArgumentException expected) { }
        try { Native950GravestoneTiers.reduce(100, 101); fail(); } catch (IllegalArgumentException expected) { }
        // Without a cache there is no tier table, so only Death's deal applies; the fee is still exact.
        Native950DeathLedger.Row plain = new Native950DeathLedger.Row(100, 1, 1000000);
        assertEquals(1000, plain.baseFee());
        assertEquals(1000, Native950DeathLedger.reclaimFee(player, plain));
        assertEquals(500, Native950DeathLedger.reclaimFee(player, plain.withFlags(Native950DeathLedger.FLAG_DEATHS_DEAL)));
        assertEquals(10000, Native950DeathLedger.reclaimFee(player, plain.withFlags(Native950DeathLedger.FLAG_OVERFLOW)));
        assertEquals(5000, Native950DeathLedger.reclaimFee(player,
                plain.withFlags(Native950DeathLedger.FLAG_OVERFLOW | Native950DeathLedger.FLAG_DEATHS_DEAL)));
    }

    @Test public void anArmedDeathsDealCoversExactlyOneDeathAndHalvesItsDegradation() {
        Native950DeathExtras.write(player, Native950DeathExtras.DEFAULT.withDeal(true));
        assertTrue(Native950DeathExtras.read(player).dealArmed());
        fill(5); die();
        assertFalse("the charge must be spent by the death it covers", Native950DeathExtras.read(player).dealArmed());
        for (Native950DeathLedger.Row row : Native950DeathLedger.rows(player)) assertTrue(row.deathsDeal());
        fill(5); die();
        List<Native950DeathLedger.Row> rows = Native950DeathLedger.rows(player);
        assertTrue(rows.get(0).deathsDeal());
        assertFalse("the next death is not covered", rows.get(rows.size() - 1).deathsDeal());
        // Wiki: 20% for lesser equipment, 10% for level 90; Death's deal halves both.
        assertEquals(20, Native950DeathPolicy.degradePercent(70));
        assertEquals(10, Native950DeathPolicy.degradePercent(90));
        assertEquals(10, Native950DeathPolicy.degradePercent(70, true));
        assertEquals(5, Native950DeathPolicy.degradePercent(90, true));
        ChargesData full = new ChargesData(100, 100, -1, 1000, 1000);
        assertEquals(800, Native950DeathPolicy.degraded(full, 70).getChargesLeft());
        assertEquals(900, Native950DeathPolicy.degraded(full, 70, true).getChargesLeft());
        // "an item with 3% charge will only lose 3% instead of 20%" still holds under the deal.
        ChargesData nearlyEmpty = new ChargesData(100, 100, -1, 1000, 30);
        assertEquals(0, Native950DeathPolicy.degraded(nearlyEmpty, 70).getChargesLeft());
        assertEquals(0, Native950DeathPolicy.degraded(nearlyEmpty, 70, true).getChargesLeft());
    }

    // ------------------------------------------------------------------ keep counts

    @Test public void theKeepCountStopsAtTheWikisFiveItemCap() {
        assertEquals(3, Native950DeathLedger.keepCount(false, false, 0));
        assertEquals(4, Native950DeathLedger.keepCount(false, true, 0));
        assertEquals(4, Native950DeathLedger.keepCount(false, false, 1));
        assertEquals(5, Native950DeathLedger.keepCount(false, true, 1));
        assertEquals(5, Native950DeathLedger.keepCount(false, true, 2));
        assertEquals(5, Native950DeathLedger.keepCount(false, false, 9));
        assertEquals(Native950DeathProtection.MAX_KEPT, Native950DeathLedger.keepCount(false, true, 99));
        assertEquals(1, Native950DeathLedger.keepCount(true, true, 0));
        try { Native950DeathLedger.keepCount(false, false, -1); fail(); } catch (IllegalArgumentException expected) { }
    }

    @Test public void thePreviewNamesExactlyTheStacksTheNextDeathWouldTake() {
        fill(6);
        int keep = Native950DeathLedger.keepCount(false, false, 0);
        Native950DeathLedger.Preview preview = Native950DeathLedger.preview(player, keep, values);
        assertEquals(3, preview.rows.size());
        long total = 0;
        for (Native950DeathLedger.Row row : preview.rows) total += Native950DeathLedger.reclaimFee(player, row);
        assertEquals(total, preview.totalFee);
        die();
        assertEquals(preview.rows.size(), Native950DeathLedger.rows(player).size());
        for (int i = 0; i < preview.rows.size(); i++)
            assertEquals(preview.rows.get(i).id, Native950DeathLedger.rows(player).get(i).id);
    }

    // ------------------------------------------------------------------ feature tag 20

    @Test public void theExtrasRecordRoundTripsAndRejectsEveryOutOfRangeField() {
        assertNull("an all-default record writes no bytes at all", Native950DeathExtras.encode(Native950DeathExtras.DEFAULT));
        assertEquals(Native950DeathExtras.DEFAULT.tier, Native950DeathExtras.decode(null).tier);
        Native950DeathExtras.State state = new Native950DeathExtras.State(3, Native950DeathExtras.DEAL_ARMED, NOW + 1800000, NOW + 60000);
        byte[] encoded = Native950DeathExtras.encode(state);
        assertEquals(19, encoded.length);
        Native950DeathExtras.State back = Native950DeathExtras.decode(encoded);
        assertEquals(3, back.tier); assertTrue(back.dealArmed());
        assertEquals(NOW + 1800000, back.powderDeadline); assertEquals(NOW + 60000, back.furyDeadline);
        try { new Native950DeathExtras.State(Native950GravestoneTiers.MAX_TIER + 1, 0, 0, 0); fail(); } catch (IllegalArgumentException expected) { }
        try { new Native950DeathExtras.State(0, 2, 0, 0); fail(); } catch (IllegalArgumentException expected) { }
        try { new Native950DeathExtras.State(0, 0, -1, 0); fail(); } catch (IllegalArgumentException expected) { }
        try { new Native950DeathExtras.State(0, 0, 0, 253402300800000L); fail(); } catch (IllegalArgumentException expected) { }
        for (byte[] bad : new byte[][]{ new byte[18], new byte[20], { 2, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0 } })
            try { Native950DeathExtras.decode(bad); fail(Arrays.toString(bad)); } catch (IllegalArgumentException expected) { }
        // A corrupt record is reported, never silently treated as "no effects" by the writing path.
        Native950FeatureState.put(player, Native950DeathExtras.TAG, new byte[18]);
        try { Native950DeathExtras.read(player); fail(); } catch (IllegalArgumentException expected) { }
        assertEquals(0, Native950DeathExtras.readSafely(player).tier);
    }

    @Test public void theExtrasRecordSurvivesTheCharacterCheckpoint() {
        Native950DeathExtras.write(player, new Native950DeathExtras.State(2, Native950DeathExtras.DEAL_ARMED, NOW + 5, NOW + 6));
        Native950FeatureState captured = Native950FeatureState.capture(player);
        Native950FeatureState reloaded = Native950FeatureState.EMPTY.with(Native950DeathExtras.TAG, captured.get(Native950DeathExtras.TAG));
        Native950DeathExtras.State back = Native950DeathExtras.decode(reloaded.get(Native950DeathExtras.TAG));
        assertEquals(2, back.tier); assertTrue(back.dealArmed());
        assertEquals(NOW + 5, back.powderDeadline); assertEquals(NOW + 6, back.furyDeadline);
    }

    // ------------------------------------------------------------------ item protection, without a cache

    @Test public void protectionAndRespiteAreReadFromTheCarriedItemsAndNeverInTheWilderness() {
        fill(6);
        player.getEquipment().getItems().set(Equipment.SLOT_POCKET, new Item(Native950DeathProtection.SIGN, 1));
        player.getInventory().items.set(6, new Item(Native950DeathProtection.PORTENT, 1));
        Native950DeathProtection.Plan plan = Native950DeathProtection.plan(player, NOW);
        assertEquals(2, plan.extraKept);
        assertEquals(0, plan.respiteTicks);
        assertTrue(plan.consumesEquipment(Equipment.SLOT_POCKET));
        assertTrue(plan.consumesBackpack(6));
        assertFalse(plan.consumesBackpack(0));
        assertTrue(plan.note(), plan.note().contains("sign of item protection") && plan.note().contains("portent"));
        // A worn respite sign replaces the item-protection sign in the shared pocket slot.
        player.getEquipment().getItems().set(Equipment.SLOT_POCKET, new Item(Native950DeathProtection.RESPITE_II, 1));
        Native950DeathProtection.Plan respite = Native950DeathProtection.plan(player, NOW);
        assertEquals(1, respite.extraKept);
        assertEquals(Native950DeathProtection.RESPITE_II_TICKS, respite.respiteTicks);
        assertEquals(20, Native950DeathProtection.respiteTicks(Native950DeathProtection.RESPITE_I));
        assertEquals(35, Native950DeathProtection.respiteTicks(Native950DeathProtection.RESPITE_II));
        assertEquals(50, Native950DeathProtection.respiteTicks(Native950DeathProtection.RESPITE_III));
        assertEquals(0, Native950DeathProtection.respiteTicks(Native950DeathProtection.SIGN));
        // Roadmap #30 owns PvP death: this stream contributes nothing there.
        player.setCanPvp(true);
        assertEquals(0, Native950DeathProtection.plan(player, NOW).extraKept);
        assertEquals(0, Native950DeathProtection.plan(player, NOW).respiteTicks);
        player.setCanPvp(false);
    }

    @Test public void theTimedBuffsOnlyCountWhileTheyAreStillRunning() {
        Native950DeathExtras.write(player, Native950DeathExtras.DEFAULT.withPowder(NOW + 1).withFury(NOW + 1));
        assertTrue(Native950DeathProtection.powderActive(player, NOW));
        assertTrue(Native950DeathProtection.furyActive(player, NOW));
        assertFalse(Native950DeathProtection.powderActive(player, NOW + 1));
        assertFalse(Native950DeathProtection.furyActive(player, NOW + 1));
        // The powder needs the Protect Item prayer; the shark does not.
        fill(6);
        assertEquals(1, Native950DeathProtection.plan(player, NOW).extraKept);
        Native950DeathExtras.write(player, Native950DeathExtras.DEFAULT.withPowder(NOW + 1));
        assertEquals("the powder alone does nothing without Protect Item", 0, Native950DeathProtection.plan(player, NOW).extraKept);
    }

    @Test public void consumedProtectionItemsNeverEnterEscrowAndOnlyGoWhenTheySavedSomething() {
        // Four carried stacks and a worn sign: the sign raises the keep count to four, so nothing is lost
        // and the sign is spent (wiki: "After death, this item will disappear").
        fill(4);
        player.getEquipment().getItems().set(Equipment.SLOT_POCKET, new Item(Native950DeathProtection.SIGN, 1));
        assertTrue(die().contains("Protected by"));
        assertNull(player.getEquipment().getItems().get(Equipment.SLOT_POCKET));
        assertEquals(4, player.getInventory().items.getUsedSlots());
        assertTrue(Native950DeathLedger.rows(player).isEmpty());
        // Three carried stacks and a worn sign: the base keep count already covers them, so nothing is spent.
        player.getEquipment().getItems().set(Equipment.SLOT_POCKET, new Item(Native950DeathProtection.SIGN, 1));
        for (int i = 0; i < 28; i++) player.getInventory().items.set(i, null);
        fill(3);
        assertEquals("Your items have been kept.", die());
        assertNotNull(player.getEquipment().getItems().get(Equipment.SLOT_POCKET));
    }
    // ------------------------------------------------------------------ inscriptions (wiki Text column)

    /**
     * Wiki "Gravestone" #Types of gravestones, Text column. The previous round branched on the two
     * literal marker ids 6565/6568, which silently mislabels every tier above 3; this is the table.
     */
    @Test public void inscriptionsFollowTheWikiTextColumn() {
        assertEquals("In memory of Zezima, who died here.",
                Native950GravestoneTiers.inscription(0, "Memorial plaque", "Zezima", 4, true));
        assertEquals("In memory of Zezima, who died here.",
                Native950GravestoneTiers.inscription(1, "Flag", "Zezima", 4, true));
        assertEquals("In loving memory of our dear friend Zezima, who died in this place 2 minutes ago.",
                Native950GravestoneTiers.inscription(2, "Small gravestone", "Zezima", 2, true));
        assertEquals("In loving memory of our dear friend Zezima, who died in this place 1 minute ago.",
                Native950GravestoneTiers.inscription(3, "Ornate gravestone", "Zezima", 1, false));
        assertEquals("In your travels, pause awhile to remember Zezima, who passed away at this spot.",
                Native950GravestoneTiers.inscription(4, "Font of Life", "Zezima", 9, true));
        assertEquals("Zezima, an enlightened servant of Saradomin, perished in this place.",
                Native950GravestoneTiers.inscription(6, "Symbol of Saradomin", "Zezima", 9, true));
        assertEquals("Zezima, servant of the Unknown Power, perished in this place.",
                Native950GravestoneTiers.inscription(11, "Ancient symbol", "Zezima", 9, true));
        assertTrue(Native950GravestoneTiers.inscription(12, "Angel of Death", "Zezima", 9, true).startsWith("Ye frail mortals"));
        // The royal dwarven row is the only one that needs the character's own possessive.
        assertTrue(Native950GravestoneTiers.inscription(13, "Royal dwarven gravestone", "Zezima", 9, true).contains("His name lives on"));
        assertTrue(Native950GravestoneTiers.inscription(13, "Royal dwarven gravestone", "Zezima", 9, false).contains("Her name lives on"));
    }

    /** No row is invented: the Halloween statues and any unknown key read as the default plaque. */
    @Test public void undocumentedTiersReadAsTheDefaultPlaque() {
        assertEquals(14, Native950GravestoneTiers.inscriptionRows());
        assertEquals("In memory of Zezima, who died here.",
                Native950GravestoneTiers.inscription(14, "Icthlarin statue", "Zezima", 3, true));
        assertEquals("In memory of Zezima, who died here.",
                Native950GravestoneTiers.inscription(15, "Amascut statue", "Zezima", 3, true));
        assertEquals("In memory of Zezima, who died here.",
                Native950GravestoneTiers.inscription(99, "Nonexistent", "Zezima", 3, true));
        // A tier whose cache name stops matching this table reads as the default rather than as a neighbour.
        assertEquals("In memory of Zezima, who died here.",
                Native950GravestoneTiers.inscription(12, "Renamed in a later cache", "Zezima", 3, true));
        // Negative elapsed minutes can never reach the text.
        assertEquals("In loving memory of our dear friend Zezima, who died in this place 0 minutes ago.",
                Native950GravestoneTiers.inscription(2, "Small gravestone", "Zezima", -5, true));
    }

    // ------------------------------------------------------------------ the gravestone timer HUD

    /**
     * The HUD's own pin block, checked from the resource: {@code verifyCacheBindings()} requires exactly
     * 11 interface files plus the struct, the slot enum, the varbit and the four scripts, so a pin lost
     * in a merge must fail the count here too.
     */
    @Test public void hudPinsAreComplete() throws Exception {
        java.util.Properties pins = new java.util.Properties();
        try (java.io.InputStream in = Native950GraveTimerHud.class.getResourceAsStream("/native950/death2-950.properties")) {
            assertNotNull("death2 pin file on the classpath", in);
            pins.load(in);
        }
        int components = 0, others = 0;
        for (String key : pins.stringPropertyNames()) {
            int split = key.indexOf('.');
            if (split < 0) continue;
            String kind = key.substring(0, split);
            if (!Native950GraveTimerHud.ownsPin(kind)) continue;
            if ("iface".equals(kind)) components++; else others++;
            assertEquals("64-character sha256 for " + key, 64, pins.getProperty(key).length());
        }
        assertEquals(11, components);
        assertEquals(7, others);
        assertNotNull(pins.getProperty("iface.1483.0"));
        assertNotNull(pins.getProperty("struct.21312"));
        assertNotNull(pins.getProperty("slotenum.7716"));
        assertNotNull(pins.getProperty("varbit.52412"));
        assertNotNull(pins.getProperty("script.17112"));
        assertFalse(Native950GraveTimerHud.ownsPin("npc"));
        assertFalse(Native950GraveTimerHud.ownsPin("item"));
        assertFalse(Native950GraveTimerHud.ownsPin("enum"));
    }

    /** The timer is the grave's remaining ticks and must fit the 11-bit varbit the client reads. */
    @Test public void hudTimerFitsItsVarbit() {
        assertEquals(2047, Native950GraveTimerHud.TIMER_MAX);
        assertEquals(10748, Native950GraveTimerHud.TIMER_VARP);
        assertEquals(52412, Native950GraveTimerHud.TIMER_VARBIT);
        assertEquals(21, Native950GraveTimerHud.TIMER_START_BIT);
        assertEquals(31, Native950GraveTimerHud.TIMER_END_BIT);
        // Five minutes of blessing is the longest a grave can ever hold.
        assertTrue(Native950Gravestones.BLESS_TICKS <= Native950GraveTimerHud.TIMER_MAX);
        // varbit * 30 / 50 is the client's own seconds arithmetic (scripts 17112 and 17114).
        assertEquals(Native950Gravestones.BLESS_TICKS * 3 / 5, Native950Gravestones.BLESS_TICKS * 30 / 50);
    }

    /** The router takes the fury-shark branch from the predicate, not from a "handled" return. */
    @Test public void furySharkRoutingIsSeparateFromConsumption() {
        assertTrue(Native950DeathProtection.handlesFood(Native950DeathProtection.FURY_SHARK));
        assertFalse(Native950DeathProtection.handlesFood(385));
        assertFalse(Native950DeathProtection.handlesFood(Native950DeathProtection.POWDER));
        // A refusal reports "nothing was consumed" so no transaction is counted for it.
        assertFalse(Native950DeathProtection.eatFuryShark(null, null, 0, Native950DeathProtection.FURY_SHARK));
        assertFalse(Native950DeathProtection.scatter(null, null, 0, Native950DeathProtection.POWDER));
    }
    @Test public void spotlightDiscountSurvivesSaveAndCombinesWithExistingDeal(){
        Native950DeathLedger.Row row=new Native950DeathLedger.Row(100,1,1000000L,Native950ItemState.EMPTY,Native950DeathLedger.FLAG_ED_SPOTLIGHT);
        Native950DeathLedger.State restored=Native950DeathLedger.decode(Native950DeathLedger.encode(new Native950DeathLedger.State(true,Collections.singletonList(row))));
        assertTrue(restored.rows.get(0).eliteDungeonSpotlight());assertEquals(800,Native950DeathLedger.reclaimFee(player,restored.rows.get(0)));
        assertEquals(400,Native950DeathLedger.reclaimFee(player,row.withFlags(row.flags|Native950DeathLedger.FLAG_DEATHS_DEAL)));
        assertEquals(8000,Native950DeathLedger.reclaimFee(player,row.withFlags(row.flags|Native950DeathLedger.FLAG_OVERFLOW)));
        assertEquals(1000,Native950DeathLedger.reclaimFee(player,row.withFlags(0)));
    }
}
