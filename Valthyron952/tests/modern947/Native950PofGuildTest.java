package modern947;

import com.rs.game.player.client.Native950PofData;
import com.rs.game.player.client.Native950PofFarm;
import com.rs.game.player.client.Native950PofGuild;
import com.rs.game.player.client.Native950PofRequests;
import com.rs.game.player.client.Native950PofRequests.Request;
import com.rs.game.player.client.Native950PofState;
import org.junit.Test;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Arrays;

import static org.junit.Assert.*;

/**
 * Pass-2 player-owned farm rules that need no cache: the Farming requests rotation (the wiki module's own generator, rows
 * of the wiki's rendered Farming requests/Future table), the request periods, Farming Guild rank rewards, the guild and farm
 * (version 2) save codecs.
 */
public final class Native950PofGuildTest {

    @Test
    public void rotationMatchesTheWikiTable() {
        // Farming requests/Future (RS3 wiki, rendered 28 Sep 2026)
        Request easy = Native950PofRequests.request(Native950PofRequests.EASY, 8979);
        assertEquals("Ulifed", easy.npc);
        assertEquals("Rosemary seed", easy.item1Name); assertEquals(15, easy.item1Amount);
        assertEquals(Native950PofData.RABBIT, easy.species);
        Request medium = Native950PofRequests.request(Native950PofRequests.MEDIUM, 8979);
        assertEquals("Ifaba", medium.npc);
        assertEquals("Banana tree seed", medium.item1Name); assertEquals("Sweetcorn", medium.item2Name);
        assertEquals(Arrays.asList("Fever spider", "Corpse spider", "Giant spider"), medium.breeds);
        Request hard = Native950PofRequests.request(Native950PofRequests.HARD, 8979);
        assertEquals(8974, hard.date);
        assertEquals("Sensei Hakase", hard.npc);
        assertEquals("Torstol seed", hard.item1Name); assertEquals("Jangerberries", hard.item2Name);
        assertEquals(Arrays.asList("Azure chinchompa", "Grey chinchompa"), hard.breeds);
        Request later = Native950PofRequests.request(Native950PofRequests.MEDIUM, 8982);
        assertEquals("TzHaar-Mej-Jal", later.npc);
        assertEquals(Arrays.asList("Springsheared sheep", "Fallfaced sheep", "Black sheep", "Winterwold sheep"), later.breeds);
    }

    @Test
    public void runeDatesAndPeriods() {
        long noon = ZonedDateTime.of(2026, 9, 28, 12, 0, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli();
        assertEquals(8979, Native950PofRequests.runeDate(noon));
        assertEquals(0, Native950PofRequests.runeDate(ZonedDateTime.of(2002, 2, 27, 0, 0, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli()));
        assertEquals(12 * 3_600_000L, Native950PofRequests.remaining(Native950PofRequests.EASY, noon));
        assertEquals(8979, Native950PofRequests.issued(Native950PofRequests.MEDIUM, 8980));
        assertEquals(8981, Native950PofRequests.issued(Native950PofRequests.HARD, 8987));
    }

    @Test
    public void rankRewards() {
        assertEquals(2, Native950PofGuild.quotaMultiplier(Native950PofGuild.EXPERT, 1));
        assertEquals(1, Native950PofGuild.quotaMultiplier(Native950PofGuild.EXPERT, 3));
        assertEquals(10, Native950PofGuild.salePercent(Native950PofGuild.COMPETENT, true));
        assertEquals(10, Native950PofGuild.salePercent(Native950PofGuild.GRANDMASTER, false));
        assertEquals(1.05, Native950PofGuild.shinyFactor(Native950PofGuild.SENIOR), 1e-9);
        assertEquals(1.0, Native950PofGuild.shinyFactor(Native950PofGuild.MASTER), 1e-9);
        // The farm clock refills a buyer with the rank's quota.
        Native950PofState s = new Native950PofState(); s.guildRank = Native950PofGuild.SENIOR;
        Native950PofFarm.refreshBuyers(s, 1_000_000_000_000L, new java.util.Random(3));
        assertEquals(24, s.buyerLeft[0]); assertEquals(16, s.buyerLeft[1]); assertEquals(12, s.buyerLeft[2]);
    }

    @Test
    public void savesRoundTrip() throws Exception {
        Native950PofGuild.State g = new Native950PofGuild.State();
        g.tenths = 2_250_000; g.done[0] = 8979; g.completed[2] = 7;
        Native950PofGuild.State back = Native950PofGuild.State.decode(g.encode());
        assertEquals(2_250_000, back.tenths); assertEquals(8979, back.done[0]); assertEquals(7, back.completed[2]);
        assertFalse(Native950PofGuild.validSaved(new byte[]{1, 0x7f, 0, 0, 0}));
        Native950PofState farm = new Native950PofState();
        farm.hands[0][2] = 7; farm.hands[Native950PofData.BREEDING_PEN][0] = 9; farm.unlocks = Native950PofState.U_ROOT_BARN | Native950PofState.U_EVER_SO_CLEVER;
        Native950PofState again = Native950PofState.decode(farm.encode());
        assertEquals(7, again.hands[0][2]); assertEquals(9, again.hands[Native950PofData.BREEDING_PEN][0]);
        assertTrue(again.has(Native950PofState.U_EVER_SO_CLEVER));
    }
}
