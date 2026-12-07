package modern947;

import com.rs.game.player.Skills;
import com.rs.game.player.content.SkillingPets;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The skilling-pet table must name the 950 unlock items, not the 910 rows (which now resolve to
 * ability codexes and Golden Linza equipment).
 */
public final class Native950SkillingPetsTest {

    @Test
    public void everySkillHasAPetAndTheCountIsTheFullTwentyNine() {
        assertEquals(29, SkillingPets.PetData.values().length);
        assertEquals(29, SkillingPets.PetData.getPetForSkill().size());
        assertTrue(SkillingPets.PetData.getPetForSkill().containsKey(Skills.ARCHAEOLOGY));
        assertTrue(SkillingPets.PetData.getPetForSkill().containsKey(Skills.NECROMANCY));
    }

    @Test
    public void petItemsAreTheCacheVerifiedUnlockItems() {
        assertPet(Skills.AGILITY, 38113);        // Dojo Mojo
        assertPet(Skills.COOKING, 38115);        // Ramsay
        assertPet(Skills.FARMING, 38119);        // Brains
        assertPet(Skills.MINING, 38126);         // Rocky
        assertPet(Skills.RUNECRAFTING, 38127);   // Rue
        assertPet(Skills.SLAYER, 38128);         // Crabbe
        assertPet(Skills.WOODCUTTING, 38131);    // Woody
        assertPet(Skills.ATTACK, 41422);         // Sifu
        assertPet(Skills.HITPOINTS, 41425);      // Morty
        assertPet(Skills.PRAYER, 41427);         // Ghostly
        assertPet(Skills.SUMMONING, 41429);      // Shamini
        assertPet(Skills.ARCHAEOLOGY, 50150);    // Archie
        assertPet(Skills.NECROMANCY, 55307);     // Omen
    }

    @Test
    public void stale910RowsAreNoLongerPetItems() {
        for (int stale : new int[] { 38075, 38077, 48340, 48342, 48344, 48346, 48348, 48350, 48352, 48354 })
            assertFalse("Stale 910 pet id " + stale, isPet(stale));
    }

    private static void assertPet(int skill, int itemId) {
        assertEquals(itemId, SkillingPets.PetData.getPetForSkill().get(skill).getPet().getId());
    }

    private static boolean isPet(int itemId) {
        for (SkillingPets.PetData pet : SkillingPets.PetData.values())
            if (pet.getPet().getId() == itemId) return true;
        return false;
    }
}
