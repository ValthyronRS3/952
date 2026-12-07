package com.rs.game.player.client;

import com.rs.game.WorldTile;
import org.junit.Test;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * SKILLS11P2 construction: the fort building benefit tables against the RS3 wiki (hermetic, no cache). Values typed from
 * "Template:Town Hall tiers", "Town Hall (Fort Forinthry)", "Template:Kitchen tiers", "Kitchen", "Template:Ranger's
 * Workroom tiers", "Ranger's Workroom", "Template:Command Centre tiers", "Template:Skill cape perks" (Construction) and
 * "Construction cape" (29 Sep 2026).
 */
public class Native950ConstructionFortBenefitsTest {
    @Test public void townHallRestedCaps() {
        // "Cap of 500 rested experience held" / "increased to 1,000" / "increased to 1,500".
        assertEquals(0, Native950ConstructionFortBenefits.cap(0));
        assertEquals(500, Native950ConstructionFortBenefits.cap(1));
        assertEquals(1000, Native950ConstructionFortBenefits.cap(2));
        assertEquals(1500, Native950ConstructionFortBenefits.cap(3));
        // "1 for every 15 minutes of being logged-out"; "1 per tier for every 3 minutes skilling" (300 ticks of 0.6 s).
        assertEquals(15L * 60 * 1000, Native950ConstructionFortBenefits.OFFLINE_MS);
        assertEquals(300, Native950ConstructionFortBenefits.SKILLING_TICKS);
    }

    @Test public void restedTradeInFormula() {
        // "RS/100, rounded down to the nearest 0.1"; "500 rested experience would be worth 5 small prismatic fallen stars".
        assertEquals(5 * 123.4, Native950ConstructionFortBenefits.bonusFor(500, 123.4), 1e-9);
        assertEquals(12.3, Native950ConstructionFortBenefits.bonusFor(10, 123.45), 1e-9);
        assertEquals(0.0, Native950ConstructionFortBenefits.bonusFor(0, 500), 1e-9);
    }

    @Test public void restedStateRoundTrip() throws Exception {
        Native950ConstructionFortBenefits.Rested r = new Native950ConstructionFortBenefits.Rested();
        r.points = 1234; r.loggedOut = 1_700_000_000_000L; r.skilling = 299;
        Native950ConstructionFortBenefits.Rested back = Native950ConstructionFortBenefits.Rested.decode(r.encode());
        assertEquals(1234, back.points); assertEquals(1_700_000_000_000L, back.loggedOut); assertEquals(299, back.skilling);
        r.points = 1501;
        assertFalse("above the tier 3 cap", Native950ConstructionFortBenefits.validSaved(r.encode()));
        assertFalse(Native950ConstructionFortBenefits.validSaved(new byte[] { 2, 0, 0 }));
        assertTrue(Native950ConstructionFortBenefits.validSaved(null));
    }

    @Test public void commandCentreVoyageBonus() {
        // "+3%", "further 3%, for a total of 6%", "further 4%, for a total of 10%".
        assertEquals(0, Native950ConstructionFortBenefits.voyageBonusForTier(0));
        assertEquals(3, Native950ConstructionFortBenefits.voyageBonusForTier(1));
        assertEquals(6, Native950ConstructionFortBenefits.voyageBonusForTier(2));
        assertEquals(10, Native950ConstructionFortBenefits.voyageBonusForTier(3));
    }

    @Test public void buildingAreas() {
        // Kitchen {{Area map|3312,3566|3319,3566|3319,3573|3312,3573}}; Ranger's Workroom {{Area map|3287,3541|3287,3532|3292,3532|3292,3541}}.
        assertTrue(Native950ConstructionFortBenefits.inKitchen(new WorldTile(3312, 3566, 0)));
        assertTrue(Native950ConstructionFortBenefits.inKitchen(new WorldTile(3319, 3573, 0)));
        assertFalse(Native950ConstructionFortBenefits.inKitchen(new WorldTile(3311, 3570, 0)));
        assertFalse(Native950ConstructionFortBenefits.inKitchen(new WorldTile(3315, 3570, 1)));
        assertTrue(Native950ConstructionFortBenefits.inWorkroom(new WorldTile(3287, 3532, 0)));
        assertTrue(Native950ConstructionFortBenefits.inWorkroom(new WorldTile(3292, 3541, 0)));
        assertFalse(Native950ConstructionFortBenefits.inWorkroom(new WorldTile(3293, 3536, 0)));
    }

    @Test public void workroomRates() {
        // Tier 1: 2% save, 1% extra shafts; tier 2: 1% extra ammo, 2% strung bows; tier 3: +5% base XP.
        assertEquals(0.02, Native950ConstructionFortBenefits.SAVE, 0);
        assertEquals(0.01, Native950ConstructionFortBenefits.EXTRA_SHAFTS, 0);
        assertEquals(0.01, Native950ConstructionFortBenefits.EXTRA_AMMO, 0);
        assertEquals(0.02, Native950ConstructionFortBenefits.STRUNG, 0);
        assertEquals(0.05, Native950ConstructionFortBenefits.XP_BONUS, 0);
    }

    @Test public void fortNpcPins() {
        // Wiki map pins: Granny Rowan 26135 @3296,3568; Copperpot 29815 @3303,3546; Aster 29809 @3302,3571.
        assertArrayEquals(new int[] { 26135, 3296, 3568 }, Native950ConstructionFortBenefits.NPCS[0]);
        assertArrayEquals(new int[] { 29815, 3303, 3546 }, Native950ConstructionFortBenefits.NPCS[1]);
        assertArrayEquals(new int[] { 29809, 3302, 3571 }, Native950ConstructionFortBenefits.NPCS[2]);
        assertTrue(Native950ConstructionFortBenefits.isAuthoredRow(29815, 3303, 3546, 0));
        assertFalse(Native950ConstructionFortBenefits.isAuthoredRow(29815, 3303, 3546, 1));
    }

    @Test public void constructionCape() {
        // "99,000 coins (or 92,000 coins with the ring of charos (a) or its imbued version)"; perk 5%, master 7%.
        assertEquals(99000, Native950ConstructionCape.PRICE);
        assertEquals(92000, Native950ConstructionCape.CHAROS_PRICE);
        assertEquals(120000, Native950ConstructionCape.MASTER_PRICE);
        assertEquals(5, Native950ConstructionCape.SAVE_PERCENT);
        assertEquals(7, Native950ConstructionCape.MASTER_SAVE_PERCENT);
        assertEquals("Your skillcape allows you to save a plank.", Native950ConstructionCape.SAVE_MESSAGE);
    }

    @Test public void amenityTable() {
        // Workshop tier 1: two anvils, two forges, furnace, inventor's workbench, archaeologist's workbench + storage, bank chest.
        for (int id : new int[] { 125049, 125050, 125048, 125044, 125045, 125046, 125047, 125239, 125023, 124899, 125195, 125198, 125720, 125721 })
            assertTrue("amenity " + id, Native950ConstructionFortAmenities.isAmenity(id));
        assertFalse("the chapel altar is Prayer's", Native950ConstructionFortAmenities.isAmenity(124893));
        assertFalse("the Workshop sawmill keeps its pass-1 route", Native950ConstructionFortAmenities.isAmenity(125240));
    }
}
