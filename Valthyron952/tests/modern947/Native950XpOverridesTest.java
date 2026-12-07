package modern947;

import com.rs.game.player.client.Native950XpOverrides;
import org.junit.Test;

import static org.junit.Assert.*;

/** The wiki XP override table: production rows where the cache's figure disagrees. */
public final class Native950XpOverridesTest {

    @Test
    public void theTableIsLoaded() {
        assertTrue("expected hundreds of wiki overrides, got " + Native950XpOverrides.size(),
                Native950XpOverrides.size() > 400);
    }

    @Test
    public void multiOutputRecipesPayTheWikiPerActionTotal() {
        // adamant arrow: cache stores 10.0 per arrow, the wiki documents 150.0 for the 15-arrow action.
        assertEquals(150.0, Native950XpOverrides.xp(9, 890, 10.0), 0.001);
        // adamant bolts: 7.0 per bolt, 70.0 per 10-bolt action.
        assertEquals(70.0, Native950XpOverrides.xp(9, 9143, 7.0), 0.001);
    }

    @Test
    public void aRecipeWithNoOverrideKeepsItsCacheValue() {
        assertEquals(5.0, Native950XpOverrides.xp(0, 4151, 5.0), 0.001);
        assertEquals(12.5, Native950XpOverrides.xp(7, 65533, 12.5), 0.001);
    }
}
