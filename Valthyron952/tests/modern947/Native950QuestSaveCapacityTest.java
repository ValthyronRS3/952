package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;

import static org.junit.Assert.*;

/**
 * QUESTS100 foundation save capacity (FRAMEWORK 19.5): 512 quest rows, 31-bit flags, skill-progress layout 7
 * written ONLY when a save needs it, an over-long block clamped instead of wiping the tail, and the one quest
 * sub-state feature tag ({@link Native950QuestAux}, tag 34).
 */
public final class Native950QuestSaveCapacityTest {
    /**
     * Base64 of {@code tools/quests100/QuestSaveGolden.profile().encode()} produced by master 262b5cc's classes
     * (out/base) BEFORE this change: 64 rows with 8-bit flags, money pouch, music and two feature tags.
     * SHA-256 1cf6e03efeaddf53e5f9c028e11118ff4ad2438ccc127d852e776ae14d665a26.
     */
    private static final String MASTER_NARROW = ""
            + "AAAABQAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
            + "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
            + "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
            + "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
            + "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
            + "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
            + "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
            + "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
            + "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
            + "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAEAAAACAAAAAwAAAAQAAAAAAAUAAAAALw8AAADIAAIAAATxAAAFRwA/AAAAAAAAAAAA"
            + "AAAAUkM5NQEYAAAAAAAAAAAAAAAAAAAfAAAAAAAAAAAAAAAALQAAHwAAAAAAAAAAAAAAAB0AAB8AAAAAAAAAAAAAAAAKAAAfAAAAAAAAAAAAAA"
            + "AAAAAAHwAAAAAAAAAAAAAAAAAAAB8AAAAAAA8AAwAAAAAAAAAAAAAAEgAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
            + "AAAAFAAAAAAAAAAAAAAAAAAAAAAAAAAAAP////8AAAAAAAAAAAAAAAAAAAAAAP//////////////AAAAAAAAAAAAAAD/////////////AAAAAA"
            + "AAAAAAAAAAAAAAAAAQkkAAAQAAAAEAAAYAAB7wJQALAAA930oAEAAAXM5vABUAAHu9lAAaAACarLkAHwAAuZveACQAANiKAwApAAD3eSgALgAB"
            + "FmhNADMAATVXcgA4AAFURpcAPQABczW8AEIAAZIk4QBHAAGxEwYATAAB0AIrAFEAAe7xUABWAAIN4HUAWwACLM+aAGAAAku+vwBlAAJqreQAag"
            + "ACiZwJAG8AAqiLLgB0AALHelMAeQAC5ml4AH4AAwVYnQCDAAMkR8IAiAADQzbnAI0AA2IlDACSAAOBFDEAlwADoANWAJwAA77yewChAAPd4aAA"
            + "pgAD/NDFAKsABBu/6gCwAAQ6rg8AtQAEWZ00ALoABHiMWQC/AASXe34AxAAEtmqjAMkABNVZyADOAAT0SO0A0wAFEzcSANgABTImNwDdAAVRFV"
            + "wA4gAFcASBAOcABY7zpgDsAAWt4ssA8QAFzNHwAPYABevAFQD7AAYKrzoBAAAGKZ5fAQUABkiNhAEKAAZnfKkBDwAGhmvOARQABqVa8wEZAAbE"
            + "SRgBHgAG4zg9ASMABwInYgEoAAchFocBLQAHQAWsATIAB1700QE3AAd94/YBPAAHnNIbAAIAAAA+AAABkE45NUYAAQACAAEAAAACAREAGQAAAA"
            + "MJCAc=";

    private EmbeddedChannel channel;
    private Player player;

    @Before public void login() {
        channel = new EmbeddedChannel();
        player = Player.createNative950("quest-capacity", new WorldTile(3222, 3218, 0), channel);
    }
    @After public void logout() { channel.finishAndReleaseAll(); }

    /** The exact fixture the golden was captured from (keep in step with tools/quests100/QuestSaveGolden.java). */
    static Native950SkillProgress narrowProfile() {
        int[] rows = new int[64 * 3];
        for (int i = 0; i < 64; i++) { rows[i * 3] = 1 + i * 5; rows[i * 3 + 1] = 1 + (i * 7919) % 524288; rows[i * 3 + 2] = (i * 37) & 255; }
        return profile(rows);
    }
    static Native950SkillProgress profile(int[] rows) {
        Native950SkillProgress.V5 v5 = Native950SkillProgress.V5.create().moneyPouch(4242).quests(rows).musicTracks(new int[]{62, 400})
                .features(Native950FeatureState.EMPTY.with(1, new byte[]{1, 17}).with(25, new byte[]{9, 8, 7}));
        return new Native950SkillProgress(new int[128], new int[64], Collections.<Native950Farming.Plot>emptyList(), 3, 4, false,
                new int[]{1, 2}, 5, new boolean[Native950Divination.BOON_SLOTS], new int[]{12047, 200}, new int[]{1265, 1351}, v5);
    }
    static Native950SkillProgress decode(byte[] bytes) throws Exception {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
        Native950SkillProgress decoded = Native950SkillProgress.decode(in);
        assertEquals("decode consumes exactly what encode wrote", 0, in.available());
        return decoded;
    }
    static int version(byte[] bytes) { return ((bytes[0] & 255) << 24) | ((bytes[1] & 255) << 16) | ((bytes[2] & 255) << 8) | (bytes[3] & 255); }
    static int[] wideRows(int count, int flagBase) {
        int[] rows = new int[count * 3];
        for (int i = 0; i < count; i++) { rows[i * 3] = 1 + i; rows[i * 3 + 1] = 1 + i % 1000; rows[i * 3 + 2] = flagBase + i; }
        return rows;
    }

    @Test public void aNarrowSaveStaysByteIdenticalToMaster() throws Exception {
        byte[] master = Base64.getDecoder().decode(MASTER_NARROW);
        byte[] now = narrowProfile().encode();
        assertEquals("layout 5 is still chosen for 64 rows with 8-bit flags", 5, version(now));
        assertArrayEquals("the foundation encoder reproduces master's bytes exactly", master, now);
        Native950SkillProgress decoded = decode(master);
        assertArrayEquals(narrowProfile().quests(), decoded.quests());
        assertArrayEquals(new int[]{62, 400}, decoded.v5().musicTracks);
        assertArrayEquals(new byte[]{9, 8, 7}, decoded.features().get(25));
    }

    @Test public void layoutSevenRoundTripsMoreRowsAndWideFlags() throws Exception {
        int[] rows = wideRows(300, 1 << 20);
        Native950SkillProgress progress = profile(rows);
        byte[] bytes = progress.encode();
        assertEquals(7, version(bytes));
        Native950SkillProgress decoded = decode(bytes);
        assertArrayEquals(rows, decoded.quests());
        assertArrayEquals(new int[]{62, 400}, decoded.v5().musicTracks);
        assertArrayEquals("the feature tail after the quest block survives", new byte[]{1, 17}, decoded.features().get(1));
        assertEquals(4242, decoded.moneyPouch());
        assertEquals(progress, decoded);
        // one wide flag alone (still <= 64 rows) also selects layout 7
        int[] one = {5, 3, Integer.MAX_VALUE};
        byte[] single = profile(one).encode();
        assertEquals(7, version(single));
        assertArrayEquals(one, decode(single).quests());
    }

    @Test public void aMasterSaveUpgradesToLayoutSevenOnlyWhenItGrows() throws Exception {
        Native950SkillProgress old = decode(Base64.getDecoder().decode(MASTER_NARROW));
        Native950QuestProgress.restore(player, old.quests());
        assertEquals(64, Native950QuestProgress.snapshot(player).length / Native950QuestProgress.ROW);
        // the 65th started quest used to throw "Too many started quests"
        Native950QuestProgress.set(player, 60000, 1, 0);
        int[] grown = Native950QuestProgress.snapshot(player);
        assertEquals(65, grown.length / Native950QuestProgress.ROW);
        byte[] upgraded = profile(grown).encode();
        assertEquals(7, version(upgraded));
        assertArrayEquals(grown, decode(upgraded).quests());
        // clearing it again returns to the narrow layout, byte-identical with master
        Native950QuestProgress.clear(player, 60000);
        assertArrayEquals(Base64.getDecoder().decode(MASTER_NARROW), profile(Native950QuestProgress.snapshot(player)).encode());
    }

    @Test public void theRowCapIsFiveHundredTwelveAndNeverWipes() {
        for (int key = 1; key <= Native950QuestProgress.MAX_QUESTS; key++) Native950QuestProgress.set(player, key, 1, key);
        assertEquals(Native950QuestProgress.MAX_QUESTS, Native950QuestProgress.snapshot(player).length / Native950QuestProgress.ROW);
        try { Native950QuestProgress.set(player, 600, 1, 0); fail("row 513 accepted"); } catch (IllegalStateException expected) { }
        assertEquals("a refused row changes nothing", Native950QuestProgress.MAX_QUESTS, Native950QuestProgress.snapshot(player).length / Native950QuestProgress.ROW);
        Native950QuestProgress.set(player, 7, 2, Integer.MAX_VALUE);
        assertEquals(Integer.MAX_VALUE, Native950QuestProgress.flags(player, 7));
        try { Native950QuestProgress.set(player, 7, 2, -1); fail("negative flags accepted"); } catch (IllegalArgumentException expected) { }
    }

    @Test public void anOverLongSavedBlockIsClampedAndTheTailSurvives() throws Exception {
        Native950SkillProgress.V5 v5 = profile(new int[0]).v5();
        v5.quests = wideRows(600, 0); // bypasses validateSnapshot: what a newer or corrupt writer could leave behind
        Native950SkillProgress raw = new Native950SkillProgress(new int[128], new int[64], Collections.<Native950Farming.Plot>emptyList(), 3, 4, false,
                new int[]{1, 2}, 5, new boolean[Native950Divination.BOON_SLOTS], new int[]{12047, 200}, new int[]{1265, 1351}, v5);
        byte[] bytes = raw.encode();
        assertEquals(7, version(bytes));
        Native950SkillProgress decoded = decode(bytes);
        assertEquals(Native950QuestProgress.MAX_QUESTS * 3, decoded.quests().length);
        assertArrayEquals(Arrays.copyOf(wideRows(600, 0), Native950QuestProgress.MAX_QUESTS * 3), decoded.quests());
        assertArrayEquals("music after the clamped block is read", new int[]{62, 400}, decoded.v5().musicTracks);
        assertArrayEquals("features after the clamped block are read", new byte[]{9, 8, 7}, decoded.features().get(25));
    }

    @Test public void questSubStateRoundTripsInItsOwnFeatureTag() throws Exception {
        assertNull(Native950QuestAux.get(player, 2));
        assertTrue(Native950QuestAux.set(player, 2, new byte[]{1, 2, 3}));
        assertTrue(Native950QuestAux.set(player, 400, new byte[Native950QuestAux.MAX_VALUE_BYTES]));
        byte[] copy = Native950QuestAux.get(player, 2); copy[0] = 99;
        assertArrayEquals("callers get a copy", new byte[]{1, 2, 3}, Native950QuestAux.get(player, 2));
        Native950FeatureState state = Native950FeatureState.stored(player);
        assertNotNull(state.get(Native950QuestAux.TAG));
        Native950SkillProgress.V5 v5 = Native950SkillProgress.V5.create().features(state);
        Native950SkillProgress progress = new Native950SkillProgress(new int[128], new int[64], Collections.<Native950Farming.Plot>emptyList(), 0, 0, false,
                new int[2], 0, new boolean[Native950Divination.BOON_SLOTS], new int[2], new int[0], v5);
        Native950SkillProgress decoded = decode(progress.encode());
        EmbeddedChannel other = new EmbeddedChannel();
        try {
            Player next = Player.createNative950("quest-capacity-2", new WorldTile(3222, 3218, 0), other);
            decoded.features().commit(next);
            assertArrayEquals(new byte[]{1, 2, 3}, Native950QuestAux.get(next, 2));
            assertEquals(Native950QuestAux.MAX_VALUE_BYTES, Native950QuestAux.get(next, 400).length);
        } finally { other.finishAndReleaseAll(); }
        Native950QuestAux.clear(player, 2);
        assertNull(Native950QuestAux.get(player, 2));
        assertNotNull(Native950QuestAux.get(player, 400));
    }

    @Test public void questSubStateIsBoundedAndPreparedBeforeMutation() {
        try { Native950QuestAux.prepare(player, 2, new byte[Native950QuestAux.MAX_VALUE_BYTES + 1]); fail("over-long value accepted"); }
        catch (IllegalArgumentException expected) { }
        try { Native950QuestAux.prepare(player, -1, new byte[]{1}); fail("bad key accepted"); } catch (IllegalArgumentException expected) { }
        // an envelope that is already full refuses the write and leaves the player's state untouched
        Native950FeatureState full = Native950FeatureState.EMPTY;
        int remaining = Native950FeatureState.MAX_BYTES - 8, tag = 50001;
        for (; remaining > 6 + Native950FeatureState.MAX_FIELD_BYTES; remaining -= 6 + Native950FeatureState.MAX_FIELD_BYTES)
            full = full.with(tag++, new byte[Native950FeatureState.MAX_FIELD_BYTES]);
        full = full.with(tag, new byte[remaining - 26]); // leaves 20 bytes: too few for a sub-state write
        full.commit(player);
        assertFalse(Native950QuestAux.set(player, 2, new byte[Native950QuestAux.MAX_VALUE_BYTES]));
        assertSame(full, Native950FeatureState.stored(player));
        assertNull(Native950QuestAux.get(player, 2));
    }

    @Test public void aCorruptSubStateFieldIsDroppedAloneOnLoad() throws Exception {
        byte[] corrupt = {1, 0, 2, 0, 5, 1, 7, 0, 3, 1, 8}; // descending keys 5 then 3
        assertFalse(Native950QuestAux.validSaved(corrupt));
        assertTrue(Native950QuestAux.validSaved(new byte[]{1, 0, 1, 0, 5, 1, 7}));
        Native950FeatureState state = Native950FeatureState.EMPTY.with(Native950QuestAux.TAG, corrupt).with(25, new byte[]{4});
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        state.encode(new java.io.DataOutputStream(bytes));
        Native950FeatureState loaded = Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
        assertNull(loaded.get(Native950QuestAux.TAG));
        assertArrayEquals(new byte[]{4}, loaded.get(25));
    }

    @Test public void questRowsAreCarriedAcrossTheDeathReset() {
        Native950QuestProgress.set(player, 52, 3, 0);
        Object[] kept = Native950PotionEffects.snapshotAcrossReset(player);
        player.getTemporaryAttributtes().clear(); // what Entity.reset(true) does to temporary attributes
        assertEquals(0, Native950QuestProgress.stage(player, 52));
        Native950PotionEffects.restoreAfterReset(player, kept);
        assertEquals(3, Native950QuestProgress.stage(player, 52));
    }
}
