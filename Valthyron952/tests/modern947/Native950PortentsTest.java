package modern947;

import com.rs.game.player.client.Native950Portents;
import org.junit.Test;

import static org.junit.Assert.*;

/** The restoration-portent table: 950 item ids with the RS3 wiki heal amounts. */
public final class Native950PortentsTest {

    @Test
    public void ordinaryPortentsHealTheirWikiAmounts() {
        int[] ids = { 29239, 29241, 29243, 29245, 29247, 29249, 29251, 29253, 29255, 29257 };
        int[] heals = { 150, 280, 465, 560, 900, 1050, 1200, 1500, 1650, 1725 };
        for (int tier = 0; tier < ids.length; tier++)
            assertEquals("Portent tier " + (tier + 1), heals[tier], Native950Portents.healFor(ids[tier]));
    }

    @Test
    public void attunedPortentsHealTheirWikiAmounts() {
        int[] ids = { 29259, 29260, 29261, 29262, 29263, 29264, 29265, 29266, 29267, 29268 };
        int[] heals = { 200, 375, 625, 750, 1200, 1400, 1600, 2000, 2200, 2300 };
        for (int tier = 0; tier < ids.length; tier++)
            assertEquals("Attuned portent tier " + (tier + 1), heals[tier], Native950Portents.healFor(ids[tier]));
    }

    @Test
    public void attunedAlwaysHealsAtLeastAsMuchAsItsOrdinaryTier() {
        int[] ordinary = { 29239, 29241, 29243, 29245, 29247, 29249, 29251, 29253, 29255, 29257 };
        int[] attuned = { 29259, 29260, 29261, 29262, 29263, 29264, 29265, 29266, 29267, 29268 };
        for (int tier = 0; tier < ordinary.length; tier++)
            assertTrue(Native950Portents.healFor(attuned[tier]) >= Native950Portents.healFor(ordinary[tier]));
    }

    @Test
    public void unrelatedItemsAreNotPortents() {
        assertEquals(0, Native950Portents.healFor(29240));
        assertEquals(0, Native950Portents.healFor(0));
        assertEquals(0, Native950Portents.healFor(1));
    }
}
