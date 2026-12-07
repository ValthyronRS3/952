package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** SKILLS11P2 prayer: table-level cover (no cache) for the multi-child altar rows, chapel tiers, forms, attuned charges. */
public class Native950PrayerSkills11P2Test {
    private EmbeddedChannel channel;
    private Player player;

    @Before public void setup() {
        channel = new EmbeddedChannel();
        player = Player.createNative950("prayer-p2-test", new WorldTile(3217, 3258, 0), channel);
        player.setActive(true);
    }
    @After public void cleanup() { channel.finishAndReleaseAll(); }

    /** "Altar (Fort Forinthry)" ids 124844 / 114831 / 112124-112128 / 125889 / 131053 under parent 124893, varbit 52503. */
    @Test public void fortChapelParentMapsEveryVarbitValueToItsChild() {
        Native950PrayerAltars.Multi multi = Native950PrayerAltars.multi(124893);
        assertNotNull(multi);
        assertEquals(52503, multi.varbit);
        assertEquals("chapel", multi.fortSite);
        assertArrayEquals(new int[]{-1, 124844, 114831, 112124, 112125, 112126, 112127, 112128, 125889, 131053}, multi.children);
        for (int i = 1; i < multi.children.length; i++) assertNotNull(Native950PrayerAltars.table(multi.children[i]));
    }

    /** Template:Chapel tiers: 200/250/300% offering; Offer Bones 2, Offer Ashes 3, Swap Prayers 4 from tier 3. */
    @Test public void chapelTierRowsCarryTheWikiPercentagesAndOptions() {
        int[][] rows = {{124844, 1, 200, 0}, {114831, 2, 250, 0}, {112124, 3, 300, 4}, {131053, 3, 300, 4}};
        for (int[] r : rows) {
            Native950PrayerAltars.Altar a = Native950PrayerAltars.table(r[0]);
            assertEquals(r[1], a.chapelTier); assertEquals(r[2], a.offerPercent); assertEquals(r[3], a.swapOption);
            assertEquals(1, a.prayOption); assertEquals(2, a.offerOption); assertEquals(3, a.ashOption);
        }
        assertEquals(0, Native950PrayerAltars.table(409).chapelTier);
        assertEquals(0, Native950PrayerAltars.table(409).ashOption);
    }

    /** Chapel Burner: 15/18/21 s a herb, 3/6/10% save, 168 h cap. */
    @Test public void chapelBurnerTable() {
        assertArrayEquals(new int[]{0, 15, 18, 21}, Native950PrayerChapel.SECONDS_PER_HERB);
        assertArrayEquals(new int[]{0, 3, 6, 10}, Native950PrayerChapel.SAVE_PERCENT);
        assertEquals(168L * 3600000L, Native950PrayerChapel.MAX_MILLIS);
        assertEquals(19, Native950PrayerChapel.HERBS.length);
        assertEquals("1 hour, 1 minute, 1 second", Native950PrayerChapel.duration(3661000L));
    }

    /** Light Form 32273 / Dark Form 32274: engine curses 20 / 21, 80 Prayer, 0.2 s a point; grace of the elves halves Light Form. */
    @Test public void formsAndTheirDrain() {
        assertEquals(20, Native950PrayerForms.LIGHT_FORM);
        assertEquals(21, Native950PrayerForms.DARK_FORM);
        assertEquals(1000, Native950PrayerForms.drainInterval(player, 1, 20, 1000));
        player.getEquipment().getItems().set(Equipment.SLOT_AMULET, new Item(44548));
        assertEquals(2000, Native950PrayerForms.drainInterval(player, 1, 20, 1000));
        assertEquals(1000, Native950PrayerForms.drainInterval(player, 1, 21, 1000)); // Dark Form is not halved
        assertEquals(1000, Native950PrayerForms.drainInterval(player, 0, 20, 1000)); // the normal book is untouched
    }

    @Test public void attunedChargeBlockIsBoundedAndVersioned() {
        assertTrue(Native950PrayerAttuned.validSaved(new byte[]{1, 0, 0, 0x13, (byte) 0x91})); // 5,009
        assertFalse(Native950PrayerAttuned.validSaved(new byte[]{1, 0, 0, 0x13, (byte) 0x92})); // 5,010
        assertFalse(Native950PrayerAttuned.validSaved(new byte[]{2, 0, 0, 0, 1}));
        assertFalse(Native950PrayerAttuned.validSaved(new byte[]{1, 0, 0, 1}));
        assertEquals(15.0, Native950PrayerAttuned.ghostXp("Ghost"), 0);
        assertEquals(72.0, Native950PrayerAttuned.ghostXp("Aberrant spectre"), 0);
        assertEquals(0.0, Native950PrayerAttuned.ghostXp("Goblin"), 0);
        assertEquals(150, Native950PrayerAttuned.ashPoints(34159));
        assertEquals(50, Native950PrayerAttuned.ashPoints(20264));
    }

    @Test public void firstAgeOutfitPercentages() {
        assertEquals(0, Native950PrayerOutfit.percent(player));
        player.getEquipment().getItems().set(Equipment.SLOT_HAT, new Item(Native950PrayerOutfit.MODIFIED_TIARA));
        player.getEquipment().getItems().set(Equipment.SLOT_AMULET, new Item(Native950PrayerOutfit.AMULET));
        assertEquals(2, Native950PrayerOutfit.percent(player));
        player.getEquipment().getItems().set(Equipment.SLOT_CAPE, new Item(Native950PrayerOutfit.CAPE));
        player.getEquipment().getItems().set(Equipment.SLOT_HANDS, new Item(Native950PrayerOutfit.BRACELET));
        player.getEquipment().getItems().set(Equipment.SLOT_RING, new Item(Native950PrayerOutfit.RING));
        assertEquals(6, Native950PrayerOutfit.percent(player));
        assertEquals(1.06, Native950PrayerOutfit.multiplier(player), 1e-12);
    }
}
