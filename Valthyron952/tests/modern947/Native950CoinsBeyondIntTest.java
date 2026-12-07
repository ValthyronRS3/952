package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * COINS64: coins above 2,147,483,647 as the current RS3 wiki has them (Max Cash Update, 12 June 2023).
 *
 * <p>Wiki values asserted here (runescape.wiki <i>Coins</i> "Stacking" and "Maximum limits", <i>Stackable items</i>
 * "Truncation convention", <i>Money pouch</i>): the pouch / GE / trade maximum 2,147,483,649,147,483,647 =
 * (2^31-1) x 10^9 + (2^31-1); backpack and bank stacks 2,147,483,647; the six stack colours and their "From" bounds -
 * yellow 1, white 100,000, green 10,000,000, blue 10,000,000,000, purple 10,000,000,000,000, orange
 * 10,000,000,000,000,000 - and the K/M/B/T/Q labels, always rounded down (15.9M shows as 15M).
 */
public class Native950CoinsBeyondIntTest {

    @Rule public TemporaryFolder temp = new TemporaryFolder();

    // ---- wiki values -------------------------------------------------------------------------------------------------

    @Test public void theMaximumIsTheWikiValueAndIsTwoIntStacks() {
        assertEquals(2_147_483_649_147_483_647L, Native950Coins.MAX);
        assertEquals((long) Integer.MAX_VALUE * 1_000_000_000L + Integer.MAX_VALUE, Native950Coins.MAX);
        assertEquals("2,147,483,649,147,483,647", Native950Coins.MAX_TEXT);
        assertEquals(Native950Coins.MAX_TEXT, Native950Coins.exact(Native950Coins.MAX));
        assertEquals(Integer.MAX_VALUE, Native950Coins.STACK_MAX);
        assertEquals(Native950Coins.MAX, Native950MoneyPouch.LIMIT);
        assertEquals(Native950Coins.MAX, Native950GrandExchangeBook.MONEY_MAX);
        assertEquals(Native950Coins.MAX, Native950GrandExchangeCatalog.MAX_MONEY);
        assertEquals(995, Native950Coins.COINS);
        assertEquals(54830, Native950Coins.BILLION_COIN);
    }

    @Test public void theColourTiersAndBoundsAreTheWikiTable() {
        long[][] rows = {
            {1L, 99_999L, 0xFFFF00},
            {100_000L, 9_999_999L, 0xFFFFFF},
            {10_000_000L, 9_999_999_999L, 0x1EFF00},
            {10_000_000_000L, 9_999_999_999_999L, 0x6698FF},
            {10_000_000_000_000L, 9_999_999_999_999_999L, 0xA335EE},
            {10_000_000_000_000_000L, Native950Coins.MAX, 0xFF8000},
        };
        String[] names = {"yellow", "white", "green", "blue", "purple", "orange"};
        for (int i = 0; i < rows.length; i++) {
            assertEquals(names[i] + " from", rows[i][2], Native950Coins.colour(rows[i][0]));
            assertEquals(names[i] + " to", rows[i][2], Native950Coins.colour(rows[i][1]));
            assertEquals(names[i], Native950Coins.colourName(rows[i][0]));
            if (i > 0) assertEquals("the tier below ends one coin earlier", rows[i - 1][2], Native950Coins.colour(rows[i][0] - 1));
        }
        // An int stack can only ever be yellow, white or green - which is why the three new tiers need the long pouch.
        assertEquals(0x1EFF00, Native950Coins.colour(Integer.MAX_VALUE));
    }

    @Test public void theLabelsFollowTheWikiTruncationConvention() {
        assertEquals("<col=FFFF00>99999</col>", Native950Coins.stackLabel(99_999L));
        assertEquals("<col=FFFFFF>100K</col>", Native950Coins.stackLabel(100_000L));
        assertEquals("<col=FFFFFF>9999K</col>", Native950Coins.stackLabel(9_999_999L));
        assertEquals("<col=1EFF00>999M</col>", Native950Coins.stackLabel(999_999_999L));
        assertEquals("<col=1EFF00>15M</col>", Native950Coins.stackLabel(15_900_000L)); // "15.9M is shown as 15M"
        assertEquals("<col=6698FF>999B</col>", Native950Coins.stackLabel(999_999_999_999L));
        assertEquals("<col=A335EE>999T</col>", Native950Coins.stackLabel(999_999_999_999_999L));
        assertEquals("<col=FF8000>999Q</col>", Native950Coins.stackLabel(999_999_999_999_999_999L));
        assertEquals("<col=FF8000>2147Q</col>", Native950Coins.stackLabel(Native950Coins.MAX));
    }

    /** The Hero Summary text is client script 17372(pouch, 9, colourise): exact up to ten digits, then K/M/B... */
    @Test public void theHeroSummaryTextMirrorsClientScript17372() {
        assertEquals("7,000", Native950Coins.stackText(7_000L, 9, false));
        assertEquals("<col=ffff00>7,000</col>", Native950Coins.stackText(7_000L, 9, true));
        assertEquals("<col=1eff00>2,147,483,647</col>", Native950Coins.stackText(Integer.MAX_VALUE, 9, true));
        assertEquals("<col=1eff00>9,999,999,999</col>", Native950Coins.stackText(9_999_999_999L, 9, true));
        assertEquals("<col=6698ff>10,000,000K</col>", Native950Coins.stackText(10_000_000_000L, 9, true));
        assertEquals("<col=6698ff>999,999,999K</col>", Native950Coins.stackText(999_999_999_999L, 9, true));
        assertEquals("<col=ff8000>2,147,483,649B</col>", Native950Coins.stackText(Native950Coins.MAX, 9, true));
        assertEquals("an invalid width falls back to 3, as the script does", "2,147M", Native950Coins.stackText(Integer.MAX_VALUE, 4, false));
    }

    @Test public void splitAndJoinAreExactInverses() {
        assertArrayEquals(new int[] {0, 0}, Native950Coins.split(0));
        assertArrayEquals(new int[] {0, 0}, Native950Coins.split(-5));
        assertArrayEquals(new int[] {999_999_999, 0}, Native950Coins.split(999_999_999L));
        assertArrayEquals(new int[] {0, 1}, Native950Coins.split(1_000_000_000L));
        assertArrayEquals(new int[] {147_483_647, 2}, Native950Coins.split(Integer.MAX_VALUE));
        assertArrayEquals(new int[] {147_483_648, 2}, Native950Coins.split(Integer.MAX_VALUE + 1L));
        assertArrayEquals(new int[] {Integer.MAX_VALUE, Integer.MAX_VALUE}, Native950Coins.split(Native950Coins.MAX));
        assertArrayEquals(new int[] {Integer.MAX_VALUE, Integer.MAX_VALUE}, Native950Coins.split(Long.MAX_VALUE));
        for (long v : new long[] {1, 999, Integer.MAX_VALUE, Integer.MAX_VALUE + 1L, 5_000_000_123L, 123_456_789_012_345L,
                Native950Coins.MAX - 1, Native950Coins.MAX}) {
            int[] s = Native950Coins.split(v);
            assertEquals(v, Native950Coins.join(s[0], s[1]));
        }
    }

    @Test public void additionSaturatesAndNeverOverflows() {
        assertEquals(Integer.MAX_VALUE + 1L, Native950Coins.add(Integer.MAX_VALUE, 1));
        assertEquals(Native950Coins.MAX, Native950Coins.add(Native950Coins.MAX - 5, 10));
        assertEquals(Native950Coins.MAX, Native950Coins.add(Long.MAX_VALUE, Long.MAX_VALUE));
        assertEquals(0, Native950Coins.room(Native950Coins.MAX));
        assertEquals(Native950Coins.MAX, Native950Coins.room(-1));
    }

    // ---- the pouch ---------------------------------------------------------------------------------------------------

    @Test public void thePouchHoldsMoreThanAnIntAndTheOneBillionCoinIsWorthABillion() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player p = Player.createNative950("coins64", new WorldTile(3217, 3258, 0), channel);
            p.setMoneyPouchValue(Integer.MAX_VALUE);
            assertEquals(Integer.MAX_VALUE, Native950MoneyPouch.total(p));
            assertEquals(Native950Coins.MAX - Integer.MAX_VALUE, Native950MoneyPouch.room(p));
            assertEquals("a backpack stack is still an int", Integer.MAX_VALUE, Native950MoneyPouch.roomFor(p, 995));
            assertEquals(1L, Native950MoneyPouch.unit(995));
            assertEquals(1_000_000_000L, Native950MoneyPouch.unit(54830));
            assertEquals(0L, Native950MoneyPouch.unit(526));
            p.setMoneyPouchValue(Native950Coins.MAX - 5_500_000_000L);
            assertEquals(5, Native950MoneyPouch.roomFor(p, 54830));
            assertEquals(Integer.MAX_VALUE, Native950MoneyPouch.roomFor(p, 995));
            p.setMoneyPouchValue(Native950Coins.MAX - 7);
            assertEquals(7, Native950MoneyPouch.roomFor(p, 995));
            assertEquals(0, Native950MoneyPouch.roomFor(p, 54830));
            // The legacy 910 view: a saturated int for single-stack spending, the long for read-modify-write.
            p.setMoneyPouchValue(5_000_000_000L);
            assertEquals(Integer.MAX_VALUE, p.getMoneyPouch().getIntTotal());
            assertEquals(5_000_000_000L, p.getMoneyPouch().getTotal());
            assertEquals("Your money pouch currently contains 5,000,000,000 coins.", Native950MoneyPouchUi.examineMessage(5_000_000_000L));
            assertEquals("5,000,000,000 coins have been added to your money pouch.", Native950MoneyPouch.addedMessage(5_000_000_000L));
        } finally { channel.finishAndReleaseAll(); }
    }

    /** Container 623 is two stacks: [995 x units, 54830 x billions] - what client script 5567 sums. */
    @Test public void theCounterPacketCarriesTheTwoStacks() {
        assertStacks(Native950MoneyPouchUi.counterPacket(0), -1, 0, -1, 0);
        assertStacks(Native950MoneyPouchUi.counterPacket(7_000), 995, 7_000, -1, 0);
        assertStacks(Native950MoneyPouchUi.counterPacket(2_000_000_000L), -1, 0, 54830, 2);
        assertStacks(Native950MoneyPouchUi.counterPacket(5_000_000_123L), 995, 123, 54830, 5);
        assertStacks(Native950MoneyPouchUi.counterPacket(Native950Coins.MAX), 995, Integer.MAX_VALUE, 54830, Integer.MAX_VALUE);
    }

    private static void assertStacks(com.rs.network.protocol.modern950.Native950Packets.Packet packet, int id0, int n0, int id1, int n1) {
        byte[] b = packet.payload();
        assertEquals(623, ((b[0] & 255) << 8) | (b[1] & 255));
        assertEquals(0, b[2]);
        assertEquals("inv 623 has 2 slots", 2, ((b[3] & 255) << 8) | (b[4] & 255));
        int at = 5; int[] ids = new int[2], amounts = new int[2];
        for (int s = 0; s < 2; s++) {
            ids[s] = (((b[at] & 255) << 16) | ((b[at + 1] & 255) << 8) | (b[at + 2] & 255)) - 1; at += 3;
            int amount = b[at++] & 255;
            if (amount == 255) { amount = ((b[at] & 255) << 24) | ((b[at + 1] & 255) << 16) | ((b[at + 2] & 255) << 8) | (b[at + 3] & 255); at += 4; }
            amounts[s] = amount;
        }
        assertEquals(b.length, at);
        assertArrayEquals(new int[] {id0, id1}, ids);
        assertArrayEquals(new int[] {n0, n1}, amounts);
    }

    @Test public void theFigureScriptTakesTheLongDelta() {
        byte[] b = Native950MoneyPouchUi.figurePacket(-3_000_000_000L).payload();
        // types "li" then NUL; values written last-argument-first: i32 flag, i64 delta; then the script id.
        assertEquals('l', b[0]); assertEquals('i', b[1]); assertEquals(0, b[2]);
        assertEquals(0, ((b[3] & 255) << 24) | ((b[4] & 255) << 16) | ((b[5] & 255) << 8) | (b[6] & 255));
        long delta = 0; for (int i = 7; i < 15; i++) delta = (delta << 8) | (b[i] & 255L);
        assertEquals(-3_000_000_000L, delta);
        assertEquals(20907, ((b[15] & 255) << 24) | ((b[16] & 255) << 16) | ((b[17] & 255) << 8) | (b[18] & 255));
    }

    /** "Withdraw money pouch" may ask for more than an int; the backpack (an int stack) decides how much moves. */
    @Test public void aPouchWithdrawalReplyMayExceedAnInt() {
        Native950QuantityInput input = new Native950QuantityInput(() -> { });
        Native950Containers.Snapshot empty = emptyBackpack();
        assertTrue(input.beginPouchWithdraw(1, 5_000_000_000L, empty));
        Native950QuantityInput.Accepted accepted = input.consume(4_000_000_000L, 1, empty, (slot, amount) -> amount);
        assertEquals(4_000_000_000L, accepted.requested);
        assertEquals(Integer.MAX_VALUE, accepted.amount);
        assertTrue(input.beginPouchWithdraw(1, 5_000_000_000L, empty));
        accepted = input.consume(Long.MAX_VALUE, 1, empty, (slot, amount) -> 100);
        assertEquals("typing more than the pouch holds asks for all of it", 5_000_000_000L, accepted.requested);
        assertEquals(100, accepted.amount);
    }

    private static Native950Containers.Snapshot emptyBackpack() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player p = Player.createNative950("coins64q", new WorldTile(3217, 3258, 0), channel);
            for (int slot = 0; slot < 28; slot++) p.getInventory().items.set(slot, null);
            Native950ItemCatalog catalog = new Native950ItemCatalog(Arrays.asList(
                    new Native950ItemCatalog.Entry(995, "Coins", true, new String[] {"Add to pouch", "Add X to pouch"})));
            return new Native950Containers(p, catalog).inventorySnapshot();
        } finally { channel.finishAndReleaseAll(); }
    }

    /** An old Java-serialized 910 profile carried the pouch in the int field; readResolve moves it exactly once. */
    @Test public void aLegacySerializedIntPouchMigratesIntoTheLongField() throws Exception {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player p = Player.createNative950("coins64l", new WorldTile(3217, 3258, 0), channel);
            p.setMoneyPouchValue(0);
            p.money = 123_456;
            java.lang.reflect.Method resolve = Player.class.getDeclaredMethod("readResolve");
            resolve.setAccessible(true);
            resolve.invoke(p);
            assertEquals(123_456L, p.getMoneyPouchValue());
            assertEquals(0, p.money);
            resolve.invoke(p);
            assertEquals("a second resolve does not add it again", 123_456L, p.getMoneyPouchValue());
        } finally { channel.finishAndReleaseAll(); }
    }

    // ---- saves -------------------------------------------------------------------------------------------------------

    @Test public void aPouchBeyondAnIntSurvivesTheSaveRoundTrip() throws Exception {
        for (long total : new long[] {Integer.MAX_VALUE + 1L, 5_000_000_000L, 123_456_789_012_345_678L, Native950Coins.MAX}) {
            EmbeddedChannel first = new EmbeddedChannel(), second = new EmbeddedChannel();
            try {
                Player saved = Player.createNative950("coins64s", new WorldTile(3217, 3258, 0), first);
                saved.setMoneyPouchValue(total);
                Native950SkillProgress progress = Native950SkillProgress.capture(saved);
                assertEquals(total, progress.moneyPouch());
                byte[] bytes = progress.encode();
                Native950SkillProgress restored = Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes)));
                assertEquals(total, restored.moneyPouch());
                assertNull("the tag is folded back into the long, not left in the feature map",
                        restored.features().get(Native950MoneyPouch.SAVE_TAG));
                assertArrayEquals(bytes, restored.encode());
                Player loaded = Player.createNative950("coins64s", new WorldTile(3217, 3258, 0), second);
                restored.restore(loaded);
                assertEquals(total, loaded.getMoneyPouchValue());
            } finally { first.finishAndReleaseAll(); second.finishAndReleaseAll(); }
        }
    }

    /** At or below 2^31-1 the section is byte-for-byte the pre-COINS64 format: no tag, no envelope. */
    @Test public void anIntPouchWritesTheOldFormatExactly() throws Exception {
        byte[] zero = Native950SkillProgress.EMPTY.withMoneyPouch(0).encode();
        byte[] full = Native950SkillProgress.EMPTY.withMoneyPouch(Integer.MAX_VALUE).encode();
        assertEquals(1082, zero.length);
        assertEquals(1082, full.length);
        assertArrayEquals(Base64.getDecoder().decode(OLD_PROGRESS_2B),
                Native950SkillProgress.EMPTY.withMoneyPouch(2_000_000_000L).encode());
        byte[] big = Native950SkillProgress.EMPTY.withMoneyPouch(Integer.MAX_VALUE + 1L).encode();
        assertEquals("s32 slot + 8-byte feature envelope + one 6+9-byte field", 1082 + 8 + 6 + 9, big.length);
        assertArrayEquals("the s32 slot saturates", Arrays.copyOfRange(full, 0, 1082), Arrays.copyOfRange(big, 0, 1082));
    }

    /** A skill-progress section written by the untouched baseline build loads with its pouch intact. */
    @Test public void aSectionWrittenBeforeCoins64Loads() throws Exception {
        byte[] old = Base64.getDecoder().decode(OLD_PROGRESS_2B);
        Native950SkillProgress restored = Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(old)));
        assertEquals(2_000_000_000L, restored.moneyPouch());
        assertArrayEquals("re-encoding an old save changes nothing", old, restored.encode());
    }

    /** A whole character file written by the untouched baseline Native950SaveStore loads with backpack and pouch. */
    @Test public void aCharacterFileWrittenBeforeCoins64Loads() throws Exception {
        Path dir = temp.newFolder().toPath();
        Files.write(dir.resolve(OLD_FILE_NAME), Base64.getDecoder().decode(OLD_FILE));
        Native950Save loaded = new Native950SaveStore(dir).load("goldpouch");
        assertEquals(Integer.MAX_VALUE, loaded.skillProgress().moneyPouch());
        assertEquals(995, loaded.inventoryIds()[0]);
        assertEquals(1000, loaded.inventoryAmounts()[0]);
        // ... and a pouch beyond an int then saves and loads through the same store.
        Native950SaveStore store = new Native950SaveStore(dir);
        store.save(loaded.withSkillProgress(loaded.skillProgress().withMoneyPouch(Native950Coins.MAX)));
        Native950Save again = new Native950SaveStore(dir).load("goldpouch");
        assertEquals(Native950Coins.MAX, again.skillProgress().moneyPouch());
        assertEquals(1000, again.inventoryAmounts()[0]);
    }

    /** An older build that saw a full int pouch and spent from it: the tag total drops by exactly what it spent. */
    @Test public void aTagWithALowerIntSlotMeansAnOlderBuildSpentCoins() {
        byte[] tag = Native950MoneyPouch.savedHigh(5_000_000_000L);
        assertTrue(Native950MoneyPouch.validSavedHigh(tag));
        assertEquals(Integer.MAX_VALUE, Native950MoneyPouch.savedLow(5_000_000_000L));
        assertEquals(5_000_000_000L, Native950MoneyPouch.restoreSaved(Integer.MAX_VALUE, tag));
        assertEquals(5_000_000_000L - 1_000, Native950MoneyPouch.restoreSaved(Integer.MAX_VALUE - 1_000, tag));
        assertEquals(5_000_000_000L - Integer.MAX_VALUE, Native950MoneyPouch.restoreSaved(0, tag));
        assertNull("no tag at or below an int", Native950MoneyPouch.savedHigh(Integer.MAX_VALUE));
        assertEquals(1, Native950MoneyPouch.savedLow(1));
    }

    /** Coins are custody: a malformed tag refuses the load (the original file stays), it is never zeroed. */
    @Test public void aMalformedPouchTagRefusesTheLoad() throws Exception {
        assertFalse(Native950MoneyPouch.validSavedHigh(new byte[] {1, 0, 0, 0, 0, 0, 0, 0, 5})); // <= int: never written
        assertFalse(Native950MoneyPouch.validSavedHigh(new byte[] {2, 0, 0, 0, 1, 0, 0, 0, 0})); // unknown version
        assertFalse(Native950MoneyPouch.validSavedHigh(new byte[] {1, 0x7f, -1, -1, -1, -1, -1, -1, -1})); // above MAX
        assertFalse(Native950MoneyPouch.validSavedHigh(new byte[8]));
        byte[] good = Native950SkillProgress.EMPTY.withMoneyPouch(5_000_000_000L).encode();
        byte[] bad = good.clone();
        bad[bad.length - 9] = 9; // the tag's version byte
        try {
            Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bad)));
            fail("a malformed money-pouch tag must not load");
        } catch (IOException expected) {
            assertTrue(expected.getMessage(), expected.getMessage().contains("feature") || expected.getMessage().contains("money pouch"));
        }
        assertEquals(5_000_000_000L, Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(good))).moneyPouch());
    }

    /** The GE / trade future-profile seam keeps a long pouch and every other byte. */
    @Test public void theFutureProfileSeamCarriesALongPouch() throws Exception {
        Native950SkillProgress next = Native950SkillProgress.EMPTY.withMoneyPouch(9_000_000_000L);
        assertEquals(9_000_000_000L, next.moneyPouch());
        assertEquals(0, next.withMoneyPouch(0).moneyPouch());
        assertArrayEquals(Native950SkillProgress.EMPTY.encode(), next.withMoneyPouch(0).encode());
    }

    /** Pre-COINS64 skill-progress section (baseline build f15ca7d): EMPTY with an int pouch of 2,000,000,000. */
    static final String OLD_PROGRESS_2B =
            "AAAABQAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAPwAAAAAAAAAAAAAAAFJDOTUB" +
            "GAAAAAAAAAAAAAAAAAAAHwAAAAAAAAAAAAAAAC0AAB8AAAAAAAAAAAAAAAAdAAAfAAAAAAAAAAAAAAAACgAAHwAAAAAAAAAAAAAAAAAAAB8AAA" +
            "AAAAAAAAAAAAAAAAAfAAAAAAAPAAMAAAAAAAAAAAAAABIAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAABQAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAD/////AAAAAAAAAAAAAAAAAAAAAAD//////////////wAAAAAAAAAAAAAA/////////////wAAAAAAAAAAAAAAAA" +
            "AAAHc1lAAAAAA=";
    /** Pre-COINS64 character file written by the baseline Native950SaveStore: 1,000 backpack coins, pouch 2,147,483,647. */
    static final String OLD_FILE_NAME = "043161e37dc915dc3bb3e59c003243394139cf9368893f069e4b8307a2786e77.950";
    static final String OLD_FILE =
            "QU5YVDk1MAoAAAAFAAADtgAAAAlnb2xkcG91Y2gAAAyWAAAMlgAAAAAAAAAcAAAD4wAAA+j/////AAAAAP////8AAAAA/////wAAAAD/////AA" +
            "AAAP////8AAAAA/////wAAAAD/////AAAAAP////8AAAAA/////wAAAAD/////AAAAAP////8AAAAA/////wAAAAD/////AAAAAP////8AAAAA" +
            "/////wAAAAD/////AAAAAP////8AAAAA/////wAAAAD/////AAAAAP////8AAAAA/////wAAAAD/////AAAAAP////8AAAAA/////wAAAAD///" +
            "//AAAAAP////8AAAAA/////wAAAAAAAAAAAAAAE/////8AAAAA/////wAAAAD/////AAAAAP////8AAAAA/////wAAAAD/////AAAAAP////8A" +
            "AAAA/////wAAAAD/////AAAAAP////8AAAAA/////wAAAAD/////AAAAAP////8AAAAA/////wAAAAD/////AAAAAP////8AAAAA/////wAAAA" +
            "D/////AAAAAP////8AAAAAAAAAAAcAAAABAAABIx0AAQAAAAAAAAAAAAEAAAAAAAAAAAABAAAAAAAAAAAACkCSDAAAAAAAAAEAAAAAAAAAAAAB" +
            "AAAAAAAAAAAAAQAAAAAAAAAAAAEAAAAAAAAAAAABAAAAAAAAAAAAAQAAAAAAAAAAAAEAAAAAAAAAAAABAAAAAAAAAAAAAQAAAAAAAAAAAAEAAA" +
            "AAAAAAAAABAAAAAAAAAAAAAQAAAAAAAAAAAAEAAAAAAAAAAAABAAAAAAAAAAAAAQAAAAAAAAAAAAEAAAAAAAAAAAABAAAAAAAAAAAAAQAAAAAA" +
            "AAAAAAEAAAAAAAAAAAABAAAAAAAAAAAAAQAAAAAAAAAAAAEAAAAAAAAAAAABAAAAAAAAAAAAAQAAAAAAAAAAAAEAAAAAAAAAAAAAAAIAAAANAA" +
            "AAZAAAAAoAAABkAAAAAAMAAAAEAAAAAAAAAAQAAAAnAQMQEAAAAAAAAAAAAAADAAAADgAAABIAAAAaAAAAIgAAACYAAAAqAAAABQAAAB0AAAAJ" +
            "Z29sZHBvdWNoAAAAAAAAAAAAAAAAAAAAAAAAAAYAAAQ6AAAABQAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAPwAAAAAAAAAAAAAAAFJDOTUBGAAAAAAAAAAAAAAAAAAAHwAAAAAAAAAAAAAAAC0AAB8AAAAAAAAAAAAAAAAdAAAfAA" +
            "AAAAAAAAAAAAAACgAAHwAAAAAAAAAAAAAAAAAAAB8AAAAAAAAAAAAAAAAAAAAfAAAAAAAPAAMAAAAAAAAAAAAAABIAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAABQAAAAAAAAAAAAAAAAAAAAAAAAAAAD/////AAAAAAAAAAAAAAAAAAAAAAD//////////////w" +
            "AAAAAAAAAAAAAA/////////////wAAAAAAAAAAAAAAAAAAAH////8AAAAAAAAHAAAAAwEAAMxygwmvdnH9y9r7v5uRCrDWJeL36oQcRSc4IJhh" +
            "0ppq";
}
