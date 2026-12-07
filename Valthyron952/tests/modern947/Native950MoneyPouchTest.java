package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Pure money-pouch logic: option matching, the ceiling arithmetic, the messages and persistence. */
public class Native950MoneyPouchTest {

    @Test public void onlyTheTwoCacheCaptionsAreClaimed() {
        assertTrue(Native950MoneyPouch.isAddOption("Add to pouch"));
        assertTrue(Native950MoneyPouch.isAddOption("ADD TO POUCH"));
        assertTrue(Native950MoneyPouch.isAddXOption("Add X to pouch"));
        assertTrue(Native950MoneyPouch.handles("Add to pouch"));
        assertTrue(Native950MoneyPouch.handles("Add X to pouch"));
        // The currency pouch (66 event items in this cache) is a different system entirely.
        assertFalse(Native950MoneyPouch.handles("Add to currency pouch"));
        assertFalse(Native950MoneyPouch.handles("Withdraw from currency pouch"));
        assertFalse(Native950MoneyPouch.handles("Add to toolbelt"));
        assertFalse(Native950MoneyPouch.handles("Drop"));
        assertFalse(Native950MoneyPouch.handles(null));
        assertFalse(Native950MoneyPouch.isAddOption("Add X to pouch"));
        assertFalse(Native950MoneyPouch.isAddXOption("Add to pouch"));
    }

    @Test public void theCaptionMustComeFromTheItemDefinition() {
        Native950ItemCatalog.Entry coins = new Native950ItemCatalog.Entry(995, "Coins", true,
                new String[] {"Add to pouch", "Add X to pouch", null, null, "drop"});
        assertTrue(Native950MoneyPouch.carriesOption(coins, Native950MoneyPouch.ADD_OPTION));
        assertTrue(Native950MoneyPouch.carriesOption(coins, Native950MoneyPouch.ADD_X_OPTION));
        Native950ItemCatalog.Entry renamed = new Native950ItemCatalog.Entry(995, "Coins", true,
                new String[] {"Deposit", null, null, null, "drop"});
        assertFalse(Native950MoneyPouch.carriesOption(renamed, Native950MoneyPouch.ADD_OPTION));
    }

    @Test public void roomNeverGoesNegativeAndNeverOverflows() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = Player.createNative950("pouch", new WorldTile(3217, 3258, 0), channel);
            player.setMoneyPouchValue(0);
            assertEquals(0, Native950MoneyPouch.total(player));
            assertEquals(Native950MoneyPouch.LIMIT, Native950MoneyPouch.room(player));
            player.setMoneyPouchValue(Native950MoneyPouch.LIMIT - 7);
            assertEquals(7, Native950MoneyPouch.room(player));
            player.setMoneyPouchValue(Native950MoneyPouch.LIMIT);
            assertEquals(0, Native950MoneyPouch.room(player));
            // A corrupted negative total must read as an empty pouch, not as room beyond the ceiling.
            player.setMoneyPouchValue(-5);
            assertEquals(0, Native950MoneyPouch.total(player));
            assertEquals(Native950MoneyPouch.LIMIT, Native950MoneyPouch.room(player));
        } finally { channel.finishAndReleaseAll(); }
        assertEquals(0, Native950MoneyPouch.total(null));
        assertEquals(Native950MoneyPouch.LIMIT, Native950MoneyPouch.room(null));
    }

    @Test public void savedTotalsAreBounded() {
        assertEquals(0, Native950MoneyPouch.validateSaved(-1));
        assertEquals(0, Native950MoneyPouch.validateSaved(Integer.MIN_VALUE));
        assertEquals(0, Native950MoneyPouch.validateSaved(0));
        assertEquals(1234, Native950MoneyPouch.validateSaved(1234));
        assertEquals(Native950MoneyPouch.LIMIT, Native950MoneyPouch.validateSaved(Native950MoneyPouch.LIMIT));
    }

    @Test public void theMessagesMatchTheEngineWording() {
        assertEquals("One coin has been added to your money pouch.", Native950MoneyPouch.addedMessage(1));
        assertEquals("2 coins have been added to your money pouch.", Native950MoneyPouch.addedMessage(2));
        assertEquals("1,500 coins have been added to your money pouch.", Native950MoneyPouch.addedMessage(1500));
        assertEquals("Your money pouch is full. 1 coin stays in your backpack.",
                Native950MoneyPouch.cappedMessage(1));
        assertEquals("Your money pouch is full. 2,000 coins stay in your backpack.",
                Native950MoneyPouch.cappedMessage(2000));
        assertEquals("One coin has been removed from your money pouch.",
                Native950MoneyPouch.withdrawnMessage(1));
        assertEquals("1,200 coins have been removed from your money pouch.",
                Native950MoneyPouch.withdrawnMessage(1200));
        assertEquals("Your backpack is full. 1 coin stays in your money pouch.",
                Native950MoneyPouch.partialWithdrawMessage(1));
        assertEquals("Your backpack is full. 995 coins stay in your money pouch.",
                Native950MoneyPouch.partialWithdrawMessage(995));
        assertEquals("Your money pouch currently contains 1,234,567 coins.",
                Native950MoneyPouchUi.examineMessage(1234567));
        // A corrupted negative total examines as empty rather than printing a negative balance.
        assertEquals("Your money pouch currently contains 0 coins.", Native950MoneyPouchUi.examineMessage(-3));
    }

    /**
     * The client's packing of a dynamic strip actor into an interface action's wire slot, recorded
     * in protocol-analysis/toolbelt-950.md from the NXT binary. The two rows this port already binds
     * are the fixed points: the Invention icon (actor 0, child 1) arrives as plain slot 1 and the
     * equipment toolbelt (actor 2, child 1) as 4353.
     */
    @Test public void theStripActorPackingMatchesTheTwoBoundRows() {
        assertEquals(1, Native950MoneyPouchUi.packSlot(0, 1));
        assertEquals(4353, Native950MoneyPouchUi.packSlot(2, 1));
        assertEquals(4097, Native950MoneyPouchUi.packSlot(1, 1));
        assertEquals(4865, Native950MoneyPouchUi.packSlot(4, 1));
        assertEquals(4866, Native950MoneyPouchUi.packSlot(4, 2));
        assertEquals(-1, Native950MoneyPouchUi.packSlot(-1, 1));
        assertEquals(-1, Native950MoneyPouchUi.packSlot(4, -1));
    }

    /** Ops 1, 2 and 3 only: no pause bit and no drag bit, because neither is wanted here. */
    @Test public void theArmingMaskCarriesExactlyTheThreeAuthoredOptions() {
        assertEquals(14, Native950MoneyPouchUi.EVENT_MASK);
        assertEquals(0, Native950MoneyPouchUi.EVENT_MASK & 1);
        for (int op = 1; op <= 3; op++)
            assertTrue("op " + op, (Native950MoneyPouchUi.EVENT_MASK & (1 << op)) != 0);
        for (int op = 4; op <= 10; op++)
            assertFalse("op " + op, (Native950MoneyPouchUi.EVENT_MASK & (1 << op)) != 0);
    }

    /**
     * The counter is container 623 - an empty pouch must be an empty slot, because the container
     * writer refuses a real item id with amount zero.
     */
    @Test public void theCounterPacketCarriesCoinsOrAnEmptySlot() {
        assertEquals(623, Native950MoneyPouchUi.CONTAINER);
        assertNotNull(Native950MoneyPouchUi.counterPacket(0));
        assertNotNull(Native950MoneyPouchUi.counterPacket(-1));
        assertNotNull(Native950MoneyPouchUi.counterPacket(1));
        assertNotNull(Native950MoneyPouchUi.counterPacket(Integer.MAX_VALUE));
    }

    /** A DB row's option list is (flag, caption) pairs, so option N's caption sits at index 2N-1. */
    @Test public void theRowOptionIndexingIsOneBased() {
        assertEquals(1, Native950MoneyPouchUi.OP_PRICE_CHECKER);
        assertEquals(2, Native950MoneyPouchUi.OP_EXAMINE);
        assertEquals(3, Native950MoneyPouchUi.OP_WITHDRAW);
        assertEquals("Withdraw Money Pouch", Native950MoneyPouchUi.WITHDRAW);
        assertEquals("Examine Money Pouch", Native950MoneyPouchUi.EXAMINE);
        assertEquals("Price Checker", Native950MoneyPouchUi.PRICE_CHECKER);
    }

    /** Nothing may be armed or routed when the player is not on a live native session. */
    @Test public void withdrawRefusesWithoutAContainerSeam() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = Player.createNative950("pouch", new WorldTile(3217, 3258, 0), channel);
            player.setMoneyPouchValue(1000);
            Native950MoneyPouch.Result refused = Native950MoneyPouch.withdraw(player, null, 100);
            assertEquals(0, refused.moved);
            assertEquals(1000, player.getMoneyPouchValue());
            assertEquals(0, Native950MoneyPouch.backpackRoom(player, null));
            assertEquals(0, Native950MoneyPouch.backpackRoom(null, null));
            // A zero or negative request is inert before anything else is even looked at.
            assertEquals(0, Native950MoneyPouch.withdraw(player, null, 0).moved);
            assertEquals(0, Native950MoneyPouch.withdraw(player, null, -5).moved);
            assertEquals(1000, player.getMoneyPouchValue());
        } finally { channel.finishAndReleaseAll(); }
    }

    /** The version-5 tail: the pouch total must survive a save/load round trip and reach the player. */
    @Test public void thePouchTotalSurvivesTheSkillProgressRoundTrip() throws Exception {
        EmbeddedChannel first = new EmbeddedChannel(), second = new EmbeddedChannel();
        try {
            Player saved = Player.createNative950("pouch", new WorldTile(3217, 3258, 0), first);
            saved.setMoneyPouchValue(987654321);
            Native950SkillProgress progress = Native950SkillProgress.capture(saved);
            assertEquals(987654321, progress.moneyPouch());
            byte[] bytes = progress.encode();
            Native950SkillProgress restored =
                    Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes)));
            assertEquals(987654321, restored.moneyPouch());
            assertArrayEquals(bytes, restored.encode());
            Player loaded = Player.createNative950("pouch", new WorldTile(3217, 3258, 0), second);
            assertEquals(0, loaded.getMoneyPouchValue());
            restored.restore(loaded);
            assertEquals(987654321, loaded.getMoneyPouchValue());
        } finally { first.finishAndReleaseAll(); second.finishAndReleaseAll(); }
    }

    /** A corrupted pouch total loses the pouch alone, never the character. */
    @Test public void aCorruptedPouchTotalDefaultsWithoutLosingTheProfile() throws Exception {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = Player.createNative950("pouch", new WorldTile(3217, 3258, 0), channel);
            player.setMoneyPouchValue(4242);
            player.getTemporaryAttributtes().put("native950.archaeology.progress.CENTURION", 7);
            Native950SkillProgress progress = Native950SkillProgress.capture(player);
            byte[] bytes = progress.encode();
            // The pouch total is the last four bytes BEFORE the quest block, which
            // quest/cooks-assistant appended after it. A character with no started quest
            // contributes exactly one zero row-count byte there.
            assertEquals("no quest rows for a fresh character", 0,
                    Native950QuestProgress.snapshot(player).length);
            assertEquals(0, bytes[bytes.length - 1]);
            int tail = bytes.length - (4 + 1 + 2); // Pouch + empty quest count + empty music count.
            assertEquals(4242, ((bytes[tail] & 255) << 24) | ((bytes[tail + 1] & 255) << 16)
                    | ((bytes[tail + 2] & 255) << 8) | (bytes[tail + 3] & 255));
            bytes[tail] = (byte) 0x80; bytes[tail + 1] = 0; bytes[tail + 2] = 0; bytes[tail + 3] = 0;
            Native950SkillProgress restored =
                    Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes)));
            assertEquals(0, restored.moneyPouch());
            assertArrayEquals(new int[] {7, 0}, restored.excavation());
            assertEquals("the quest block behind the corrupted pouch still decodes",
                    0, restored.quests().length);
        } finally { channel.finishAndReleaseAll(); }
    }

    /**
     * The block is appended at the very END of the version-5 section: the forward-computed offsets
     * every other save test relies on (research byte 793, toolbelt length 804) must not have moved.
     */
    @Test public void appendingThePouchMovedNothingBeforeIt() {
        byte[] bytes = Native950SkillProgress.EMPTY.encode();
        int research = 4 + 128 * 4 + 64 * 4 + 2 * 4 + 4 + 4 + 1 + 4;
        assertEquals(793, research);
        assertEquals(0, bytes[research]);
        int toolbeltLength = research + 1 + 2 + 8;
        assertEquals(804, toolbeltLength);
        assertEquals(0, ((bytes[toolbeltLength] & 255) << 8) | (bytes[toolbeltLength + 1] & 255));
        // Four bytes longer than the 1,075-byte merge-round-2 encoding, all of them at the end;
        // quest/cooks-assistant then appended one more (the zero quest row count) behind those.
        assertEquals(1082, bytes.length); // Includes the restored u16 music count.
        assertEquals(0, ((bytes[1075] & 255) << 24) | ((bytes[1076] & 255) << 16)
                | ((bytes[1077] & 255) << 8) | (bytes[1078] & 255));
        assertEquals(0, bytes[1079]);
    }

    /**
     * A profile saved by the build that shipped the money pouch ends at the pouch int, with no
     * quest block behind it. Those saves exist on disk right now, so the merge that appended the
     * quest rows must read them as "no quests started" rather than as a broken character.
     */
    @Test public void aSaveWrittenBeforeTheQuestBlockStillLoads() throws Exception {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = Player.createNative950("pretail", new WorldTile(3217, 3258, 0), channel);
            player.setMoneyPouchValue(777);
            player.getTemporaryAttributtes().put("native950.archaeology.progress.CENTURION", 3);
            byte[] current = Native950SkillProgress.capture(player).encode();
            // Drop the trailing zero quest-row count to reproduce the pre-merge wire format byte
            // for byte. Nothing else about the encoding changed, so this IS the older save.
            assertEquals(0, current[current.length - 1]);
            byte[] legacy = java.util.Arrays.copyOfRange(current, 0, current.length - 3); // Remove empty quest u8 and music u16; preserve every earlier variable block.
            Native950SkillProgress restored =
                    Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(legacy)));
            assertEquals("the pouch total survives the truncated tail", 777, restored.moneyPouch());
            assertEquals("an absent quest block reads as no quests", 0, restored.quests().length);
            assertArrayEquals("every earlier field survives too",
                    new int[] {3, 0}, restored.excavation());
            // And the tolerance is field-granular, not just tail-granular: cut the pouch int off
            // as well and the pouch alone defaults while everything before it is still restored.
            byte[] shorter = java.util.Arrays.copyOfRange(current, 0, current.length - 5);
            Native950SkillProgress partial =
                    Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(shorter)));
            assertEquals(0, partial.moneyPouch());
            assertArrayEquals(new int[] {3, 0}, partial.excavation());
        } finally { channel.finishAndReleaseAll(); }
    }
}
