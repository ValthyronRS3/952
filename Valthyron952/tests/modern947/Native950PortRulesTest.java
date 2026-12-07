package modern947;

import com.rs.game.player.client.Native950Port;
import com.rs.game.player.client.Native950PortBuildings;
import com.rs.game.player.client.Native950PortState;
import org.junit.Test;

import static org.junit.Assert.*;

/** Player-owned port rules that need no cache: crew levels, adversity bars, building tiers, save rejection. */
public final class Native950PortRulesTest {

    @Test
    public void crewLevelsFollowTheClientThresholds() {
        // Client script 7317: 7, 21, 50, 100, 200, 400, 800, 1500, 2300, 4000.
        assertEquals(0, Native950Port.level(0));
        assertEquals(0, Native950Port.level(6));
        assertEquals(1, Native950Port.level(7));
        assertEquals(3, Native950Port.level(96)); // "a level 0 crew member will gain 3 levels on one trip to the Bowl"
        assertEquals(9, Native950Port.level(3999));
        assertEquals(10, Native950Port.level(4000));
        assertEquals(10, Native950Port.level(8191));
    }

    @Test
    public void successIsTheLeastFilledBar() {
        assertEquals(100, Native950Port.barChance(0, 0));
        assertEquals(50, Native950Port.barChance(250, 500));
        assertEquals(100, Native950Port.barChance(9000, 500));
        assertEquals(56, Native950Port.overall(new int[]{100, 56, 100}));
    }

    @Test
    public void buildingTiersMatchTheWikiTables() {
        // Bar: Sinister/Nautical/Luxurious share a tier, then Opulent, then Malevolent/Maritime/Ostentatious.
        assertEquals(4, Native950PortBuildings.tier(Native950PortState.B_BAR, 4));
        assertEquals(4, Native950PortBuildings.tier(Native950PortState.B_BAR, 6));
        assertEquals(5, Native950PortBuildings.tier(Native950PortState.B_BAR, 7));
        assertEquals(6, Native950PortBuildings.tier(Native950PortState.B_BAR, 10));
        assertEquals(3, Native950PortBuildings.tier(Native950PortState.B_OFFICE, 3));
        assertEquals(8, Native950PortBuildings.tier(Native950PortState.B_WAREHOUSE, 8));
        assertEquals("Refurbished office", Native950PortBuildings.name(Native950PortState.B_OFFICE, 3));
    }

    @Test
    public void officeShipsAreOnePlusTheUpgradesUpToFour() {
        Native950PortState s = new Native950PortState();
        assertEquals(1, s.officeShips());
        s.buildings[Native950PortState.B_OFFICE] = 3;
        assertEquals(4, s.officeShips());
    }

    @Test
    public void unknownOrDamagedSavesStartAFreshPort() {
        assertNull(Native950PortState.decode(null));
        assertNull(Native950PortState.decode(new byte[0]));
        assertNull(Native950PortState.decode(new byte[]{9, 1, 2}));
        assertNull(Native950PortState.decode(new byte[]{1, 63, 0}));
    }

    @Test
    public void memberWordKeepsTheClientBitLayout() {
        Native950PortState.Member m = new Native950PortState.Member();
        m.setXp(4000); m.setTag(3);
        assertEquals(4000, m.xp());
        assertEquals(3, m.tag());
        m.word |= 5 << 16; // morale bonus bits 16-18
        assertEquals(5, m.bonus(0));
        m.setXp(99999);
        assertEquals(0x1fff, m.xp());
        assertEquals(3, m.tag());
    }
}
