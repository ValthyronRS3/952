package com.rs.game.player.client;

import com.rs.game.npc.combat.NPCCombatDefinition;
import com.rs.network.protocol.modern950.Native950NpcMasks;
import com.rs.utils.data.parsers.npcs.pojos.NPCStats;
import java.io.ByteArrayOutputStream;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * TOP50 stream {@code npcanim} (round 4): the per-creature attack/block animation table and the
 * supplied combat rows. Pure - no cache, no world, no session; the cache-backed assertions live in
 * {@code Native950NpcAttackAnimationsAcceptance}.
 *
 * <p>The regression the fix exists for is {@link #aPublishedAnimationReplacesTheInheritedMinusOne}:
 * before this stream a creature's whole attack animation was the inherited 910-era
 * {@code combatDefs.json} id, which is {@code -1} for every creature in this table, so all of them
 * swung silently - which is exactly what the user reported from live play.</p>
 */
public class Native950NpcAttackAnimationsTest {

    // ------------------------------------------------------------------ the animation table

    @Test
    public void everyRowCarriesItsEvidenceAndPlausibleSequences() {
        assertFalse("The table must not be empty", Native950NpcAttackAnimations.rows().isEmpty());
        Set<String> seen = new HashSet<String>();
        for (Native950NpcAttackAnimations.Row row : Native950NpcAttackAnimations.rows().values()) {
            assertTrue("npc id " + row.npcId, row.npcId > 0);
            assertTrue("struct " + row.struct, row.struct > 0);
            assertTrue("item " + row.itemId, row.itemId > 0);
            assertTrue("attack " + row.attackSequence, row.attackSequence >= 0 && row.attackSequence <= 65535);
            assertTrue("block " + row.blockSequence, row.blockSequence >= 0 && row.blockSequence <= 65535);
            assertFalse("name", row.npcName.trim().isEmpty());
            assertFalse("item name", row.itemName.trim().isEmpty());
            assertFalse("wiki page", row.wikiPage.trim().isEmpty());
            assertTrue("A row's wiki evidence must be a real sentence, not a placeholder",
                    row.wikiEvidence.trim().length() > 12);
            assertTrue("Duplicate row for " + row.npcId, seen.add(String.valueOf(row.npcId)));
        }
    }

    @Test
    public void aCreatureWithNoRowPublishesNothing() {
        // No dark wizard carries parameter 2816, so none of them is in THIS table. Round 5 split
        // what that means: 172, 174 and 3242-3245 carry no weapon MODEL either and none of the six
        // is placed, so they still read -1; 8871-8874, the Varrock stone-circle four and the only
        // ones a player can meet, are drawn holding a staff and Native950NpcDrawnWeapons supplies
        // their sequence through this lookup's fallback. A missing row must read as -1, never 0.
        for (int wizard : new int[] {172, 174, 3242, 3243, 3244, 3245, 8871, 8872, 8873, 8874})
            assertNull("Dark wizard " + wizard + " must have no row", Native950NpcAttackAnimations.row(wizard));
        for (int wizard : new int[] {172, 174, 3242, 3243, 3244, 3245}) {
            assertEquals(-1, Native950NpcAttackAnimations.attackFor(wizard));
            assertEquals(-1, Native950NpcAttackAnimations.blockFor(wizard));
        }
        for (int wizard : new int[] {8871, 8872, 8873, 8874}) {
            assertNotNull("Dark wizard " + wizard + " should take its sequence from the staff it is drawn"
                    + " with", Native950NpcDrawnWeapons.row(wizard));
            assertEquals(Native950NpcDrawnWeapons.attackFor(wizard),
                    Native950NpcAttackAnimations.attackFor(wizard));
        }
        assertEquals(-1, Native950NpcAttackAnimations.attackFor(Integer.MAX_VALUE));
        assertEquals(-1, Native950NpcAttackAnimations.blockFor(-5));
    }

    // ------------------------------------------------------------------ profile precedence

    private static Native950NpcCombatProfile profile(int npcId, int inheritedAttack, int inheritedBlock) {
        return new Native950NpcCombatProfile(npcId, 1, 18, 100, 10, 10, 50, 5, 1, 60,
                inheritedAttack, inheritedBlock, -1, 0, 0);
    }

    /** The regression: a published sequence replaces the inherited -1 that made creatures silent. */
    @Test
    public void aPublishedAnimationReplacesTheInheritedMinusOne() {
        Native950NpcAttackAnimations.Row guard = Native950NpcAttackAnimations.row(9);
        assertNotNull("Falador guard 9 must be a shipped row", guard);
        Native950NpcCombatProfile before = profile(9, -1, -1);
        assertEquals("The inherited id is what made the creature silent", -1, before.attackAnim);
        assertEquals(guard.attackSequence, before.attackAnimation());
        assertEquals(guard.blockSequence, before.blockAnimation());
    }

    @Test
    public void aCreatureWithoutARowKeepsItsInheritedAnimation() {
        // Skeleton 92 carries an inherited 910-era attack animation and is not in this table.
        assertNull(Native950NpcAttackAnimations.row(92));
        Native950NpcCombatProfile skeleton = profile(92, 17931, 17933);
        assertEquals(17931, skeleton.attackAnimation());
        assertEquals(17933, skeleton.blockAnimation());
        // Round 5: the creature that must stay silent is one with no weapon at all. A Rat - the most
        // placed creature in this world - has neither a declared family nor a drawn weapon model.
        assertNull(Native950NpcAttackAnimations.row(47));
        assertNull(Native950NpcDrawnWeapons.row(47));
        Native950NpcCombatProfile silent = profile(47, -1, -1);
        assertEquals("A creature with no weapon must stay silent rather than be given a guess",
                -1, silent.attackAnimation());
        assertEquals(-1, silent.blockAnimation());
    }

    // ------------------------------------------------------------------ the emitted mask block

    /**
     * The block this stream causes to be emitted is exactly the one {@link Native950NpcMasks}
     * encodes for {@code new com.rs.game.Animation(id)} - four identical slots and a zero delay -
     * and its {@code smart2or4null} widths must follow the id, since every shipped sequence except
     * the 18xxx block ones is above the two-byte ceiling.
     */
    @Test
    public void theMaskBlockMatchesTheDerivedSmartEncoding() {
        for (Native950NpcAttackAnimations.Row row : Native950NpcAttackAnimations.rows().values()) {
            for (int sequence : new int[] {row.attackSequence, row.blockSequence}) {
                Native950NpcMasks.Update update = new Native950NpcMasks.Update()
                        .animation(sequence, sequence, sequence, sequence, 0);
                assertEquals("Animation must be mask bit 3 for " + sequence,
                        Native950NpcMasks.MASK_ANIMATION, update.mask() & Native950NpcMasks.MASK_ANIMATION);
                int expected = 4 * (sequence >= 0x7FFF ? 4 : 2) + 1;
                assertEquals("smart2or4null width for " + sequence, expected, block(sequence).length);
            }
        }
        // The two-byte and four-byte forms, and the null the other slots would carry.
        assertArrayEquals(new byte[] {0x47, 0x64, 0x47, 0x64, 0x47, 0x64, 0x47, 0x64, 0},
                block(18276));
        assertArrayEquals(new byte[] {(byte) 0x80, 0, (byte) 0x92, 0x09, (byte) 0x80, 0, (byte) 0x92, 0x09,
                (byte) 0x80, 0, (byte) 0x92, 0x09, (byte) 0x80, 0, (byte) 0x92, 0x09, 0}, block(37385));
    }

    private static byte[] block(int sequence) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int slot = 0; slot < 4; slot++) {
            if (sequence < 0x7FFF) {
                out.write((sequence >>> 8) & 0xFF);
                out.write(sequence & 0xFF);
            } else {
                int encoded = sequence | 0x80000000;
                out.write((encoded >>> 24) & 0xFF); out.write((encoded >>> 16) & 0xFF);
                out.write((encoded >>> 8) & 0xFF); out.write(encoded & 0xFF);
            }
        }
        out.write(0);
        return out.toByteArray();
    }

    // ------------------------------------------------------------------ supplied combat rows

    @Test
    public void suppliedRowsCarryWikiFiguresInEngineUnits() {
        assertFalse(Native950PlacedCombatRows.rows().isEmpty());
        for (Native950PlacedCombatRows.Row row : Native950PlacedCombatRows.rows().values()) {
            assertEquals("The declared cache store must be the wiki max hit times ten for " + row.npcId,
                    row.maxHitLifePoints * 10, row.param641);
            assertEquals("Engine max hit is the cache store over a hundred", row.param641 / 100, row.engineMaxHit());
            assertEquals("Engine hit points are a tenth of the displayed life points",
                    row.lifePoints / 10, row.engineHitpoints());
            assertTrue("A supplied row must be usable", row.engineMaxHit() >= 1 && row.engineHitpoints() >= 1);
            assertFalse(row.wikiPage.trim().isEmpty());
        }
        Native950PlacedCombatRows.Row wolf = Native950PlacedCombatRows.row(6050);
        assertNotNull("The live log's Desert wolf must be supplied", wolf);
        assertEquals(165, wolf.engineHitpoints());
        assertEquals(22, wolf.engineMaxHit());
        assertEquals(4, wolf.speed);
        assertTrue(wolf.aggressive);
    }

    @Test
    public void aSuppliedRowNeverOverridesAnInheritedOne() {
        NPCCombatDefinition inherited = new NPCCombatDefinition(10, 5, 6, 7, 4, 1, 60, 20,
                "MELEE", -1, -1, "PASSIVE");
        assertSame("An inherited combat row must win", inherited,
                Native950PlacedCombatRows.combat(6050, inherited));
        NPCStats stats = new NPCStats(1, 1, 1, 1, 90, 55, 55, 55);
        assertSame("An inherited stat row must win", stats, Native950PlacedCombatRows.stats(6050, stats));
        assertNull("A creature with no supplied row stays refused",
                Native950PlacedCombatRows.combat(Integer.MAX_VALUE, null));
        assertNull(Native950PlacedCombatRows.stats(Integer.MAX_VALUE, null));
    }
}
