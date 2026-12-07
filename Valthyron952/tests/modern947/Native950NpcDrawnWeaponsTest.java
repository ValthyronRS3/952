package com.rs.game.player.client;

import java.util.HashSet;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * TOP50 stream {@code npcanim2} (round 5): the drawn-weapon animation table and the precedence it
 * takes with the round-4 table. Pure - no cache, no world, no session; every cache-backed assertion
 * lives in {@code Native950NpcDrawnWeaponsAcceptance}.
 *
 * <p>The regression these tests exist for is the user's second report: the Varrock guards and the
 * elemental wizards had no row of any kind, so {@code attackAnimation()} returned the inherited
 * {@code -1} and they damaged the player standing still.</p>
 */
public class Native950NpcDrawnWeaponsTest {

    private static Native950NpcCombatProfile profile(int npcId, int inheritedAttack, int inheritedBlock) {
        return new Native950NpcCombatProfile(npcId, 1, 25, 100, 10, 10, 50, 4, 1, 60,
                inheritedAttack, inheritedBlock, -1, 0, 0);
    }

    @Test
    public void everyRowIsWellFormedAndCarriesItsEvidence() {
        Set<String> seen = new HashSet<String>();
        for (Native950NpcDrawnWeapons.Row row : Native950NpcDrawnWeapons.rows().values()) {
            assertTrue("Row " + row.npcId + " has no creature id", row.npcId > 0);
            assertTrue("Row " + row.npcId + " has no struct", row.struct > 0);
            assertTrue("Row " + row.npcId + " has no attack sequence", row.attackSequence > 0);
            assertTrue("Row " + row.npcId + " has no block sequence", row.blockSequence > 0);
            assertTrue("Row " + row.npcId + " has no carrier item", row.itemId > 0);
            assertTrue("Row " + row.npcId + " has no drawn model", row.model >= 0);
            assertTrue("Row " + row.npcId + " has an unknown evidence class " + row.evidence,
                    "A".equals(row.evidence) || "B".equals(row.evidence) || "C".equals(row.evidence));
            assertTrue("Row " + row.npcId + " has no wiki evidence", row.wikiEvidence.trim().length() > 20);
            assertFalse("Row " + row.npcId + " has no wiki page", row.wikiPage.trim().isEmpty());
            // Only a class B row may claim the creature declares the struct itself.
            assertEquals("Row " + row.npcId + " mixes its evidence class and its route",
                    "B".equals(row.evidence), row.declaresStruct());
            assertTrue("Duplicate row for " + row.npcId, seen.add(String.valueOf(row.npcId)));
        }
        assertFalse("The drawn-weapon table must not be empty", Native950NpcDrawnWeapons.rows().isEmpty());
    }

    /** The two tables must never both claim a creature: the declared family always wins. */
    @Test
    public void theTwoAnimationTablesNeverOverlap() {
        for (Native950NpcDrawnWeapons.Row row : Native950NpcDrawnWeapons.rows().values())
            assertNull("Creature " + row.npcId + " is in both animation tables",
                    Native950NpcAttackAnimations.row(row.npcId));
        for (Native950NpcAttackAnimations.Row row : Native950NpcAttackAnimations.rows().values())
            assertNull("Creature " + row.npcId + " is in both animation tables",
                    Native950NpcDrawnWeapons.row(row.npcId));
    }

    /** The creatures the user named, by number, so a renumbered row cannot pass unnoticed. */
    @Test
    public void theCreaturesTheUserNamedAreCovered() {
        for (int guard : new int[] {5919, 5920, 9234}) {
            Native950NpcDrawnWeapons.Row row = Native950NpcDrawnWeapons.row(guard);
            assertNotNull("Varrock guard " + guard + " has no row", row);
            assertEquals(14922, row.struct);
            assertEquals(37378, row.attackSequence);
            assertEquals(18292, row.blockSequence);
            assertEquals(1277, row.itemId);
            assertEquals("Bronze sword", row.itemName);
        }
        for (int wizard : new int[] {2709, 2710, 2711, 2712}) {
            Native950NpcDrawnWeapons.Row row = Native950NpcDrawnWeapons.row(wizard);
            assertNotNull("Elemental wizard " + wizard + " has no row", row);
            assertEquals(14937, row.struct);
            assertEquals(18321, row.attackSequence);
            assertEquals("Magic staff", row.itemName);
        }
    }

    /** The regression: before this table these creatures carried the inherited -1 and were silent. */
    @Test
    public void aDrawnWeaponSequenceReplacesTheInheritedMinusOne() {
        Native950NpcDrawnWeapons.Row guard = Native950NpcDrawnWeapons.row(5919);
        assertNotNull(guard);
        Native950NpcCombatProfile before = profile(5919, -1, -1);
        assertEquals("The inherited id is what made the Varrock guard silent", -1, before.attackAnim);
        assertEquals(guard.attackSequence, before.attackAnimation());
    }

    /** A creature with no row of either kind keeps whatever the inherited row said. */
    @Test
    public void aCreatureWithNoRowPublishesNothing() {
        for (int id : new int[] {47, 62, 46, 1994, 81}) {           // rat, spider, duck, jackal, cow
            assertNull("Animal " + id + " must have no drawn-weapon row", Native950NpcDrawnWeapons.row(id));
            assertEquals(-1, Native950NpcDrawnWeapons.attackFor(id));
            assertEquals(-1, Native950NpcDrawnWeapons.blockFor(id));
            assertEquals(-1, Native950NpcAttackAnimations.attackFor(id));
        }
        assertEquals(-1, Native950NpcDrawnWeapons.attackFor(Integer.MAX_VALUE));
        assertEquals(-1, Native950NpcDrawnWeapons.blockFor(-5));
        Native950NpcCombatProfile inherited = profile(47, 17931, 17933);
        assertEquals(17931, inherited.attackAnimation());
        assertEquals(17933, inherited.blockAnimation());
    }

    /**
     * The block sequence is withheld until the render gate has been checked against a running
     * cache. Without one - which is exactly this test - {@code blockFor} must report -1 and the
     * profile must fall back to the inherited id rather than emit an unchecked sequence.
     */
    @Test
    public void theBlockSequenceIsWithheldUntilTheCacheHasBeenChecked() {
        assertEquals(37378, Native950NpcDrawnWeapons.attackFor(5919));
        assertEquals("A block sequence must not be published before the render gate has run",
                -1, Native950NpcDrawnWeapons.blockFor(5919));
        assertEquals(-1, Native950NpcAttackAnimations.blockFor(5919));
        assertEquals("The profile falls back to the inherited block, not to a guess",
                18220, profile(5919, -1, 18220).blockAnimation());
        assertEquals(0, Native950NpcDrawnWeapons.acceptedBlockCount());
    }

    /** The round-4 lookup is the single seam; every drawn row must be reachable through it. */
    @Test
    public void theRoundFourLookupFallsThroughToTheDrawnTable() {
        for (Native950NpcDrawnWeapons.Row row : Native950NpcDrawnWeapons.rows().values())
            assertEquals("Row " + row.npcId + " is not reached through the round-4 lookup",
                    row.attackSequence, Native950NpcAttackAnimations.attackFor(row.npcId));
    }
}
