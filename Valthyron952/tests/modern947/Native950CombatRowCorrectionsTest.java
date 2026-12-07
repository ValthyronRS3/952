package com.rs.game.player.client;

import com.rs.game.npc.combat.NPCCombatDefinition;
import com.rs.utils.data.parsers.npcs.pojos.NPCStats;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * TOP50 stream combat2: the per-row RS3 wiki corrections. Pure - no cache, no world, no session.
 *
 * <p>The regressions that fail before the fix are
 * {@link #theCatalogueTakesACorrectedMeleeMaxHitFromTheCacheStore} (the authored engine figure went
 * through the classic old-HP roll, so Goblin 12353 hit for 10 life points instead of its retail
 * 40), {@link #theCatalogueTakesTheWikiLifePointsAndAggressionFlag} and
 * {@link #aRangedRowTheWikiCallsMeleeIsDemotedAndLosesTheSevenTileReach}.</p>
 */
public class Native950CombatRowCorrectionsTest {

    // ------------------------------------------------------------------ the table itself

    @Test public void everyRowIsGuardedCitedAndInternallyConsistent() {
        Map<Integer, Native950CombatRowCorrections.Row> rows = Native950CombatRowCorrections.rows();
        assertTrue("the correction table should not have shrunk", rows.size() > 1500);
        int life = 0, melee = 0, aggression = 0, style = 0, tolerance = 0, unguarded = 0;
        for (Native950CombatRowCorrections.Row row : rows.values()) {
            assertTrue(row.npcId + " must be named", !row.name.isEmpty());
            if (row.neverTolerant()) {
                tolerance++;
                assertTrue(row.npcId + " must cite the page that places it in the set",
                        row.tolerancePage.startsWith("Aggressiveness") || row.tolerancePage.equals("Ape Atoll"));
                assertTrue(Native950CombatRowCorrections.neverTolerant(row.npcId));
            }
            if (row.armour < 0) {
                // A never-tolerant-only row: nothing to guard, so it must carry no combat field.
                unguarded++;
                assertEquals(0, row.lifePoints); assertEquals(-1, row.style);
                assertNull(row.aggressive); assertEquals(0, row.param641);
                assertTrue(row.neverTolerant());
                continue;
            }
            assertTrue(row.npcId + " must cite a wiki page", !row.wikiPage.isEmpty() && !row.wikiPage.equals("-"));
            if (row.lifePoints > 0) { life++; assertTrue(row.engineHitpoints() >= 1); }
            if (row.style >= 0) {
                style++;
                assertEquals("only demotions to melee are applied", Native950CombatStyles.MELEE, row.style);
            }
            if (row.aggressive != null) aggression++;
            if (row.param641 > 0) {
                melee++;
                assertTrue(row.npcId + " must carry the wiki figure too", row.meleeMaxHit > 0);
                assertTrue(row.npcId + " wiki max hit must corroborate param 641",
                        row.meleeMaxHit == row.param641 / 10 || row.meleeMaxHit == (row.param641 + 5) / 10);
                assertTrue(row.npcId + " must keep at least one engine HP", row.engineMaxHit() >= 1);
                assertTrue(row.npcId + " must never exceed the retail figure",
                        row.engineMaxHit() * 10 <= row.meleeMaxHit);
            } else {
                assertEquals(row.npcId + " must not carry a wiki figure with no cache store", 0, row.meleeMaxHit);
            }
        }
        assertTrue("life=" + life, life > 1300);
        assertTrue("melee=" + melee, melee > 1000);
        assertTrue("aggression=" + aggression, aggression > 380);
        assertTrue("style=" + style, style > 30);
        assertTrue("tolerance=" + tolerance, tolerance > 40);
        assertTrue("unguarded rows exist only for the tolerance flag", unguarded < tolerance);
    }

    @Test public void theNeverTolerantSetIsTheWikisAndNotEveryCreature() {
        assertTrue("Edimmu: \"That never become tolerant\"", Native950CombatRowCorrections.neverTolerant(10704));
        assertTrue("Warped terrorbird", Native950CombatRowCorrections.neverTolerant(6285));
        assertTrue("Vyrelady: never tolerant without a Darkmeyer outfit", Native950CombatRowCorrections.neverTolerant(4810));
        assertTrue("Monkey Guard: Ape Atoll, never tolerant without a greegree", Native950CombatRowCorrections.neverTolerant(1459));
        assertFalse("Tower Archer is an ordinary creature", Native950CombatRowCorrections.neverTolerant(688));
        assertFalse("Goblin is an ordinary creature", Native950CombatRowCorrections.neverTolerant(12353));
        assertFalse("an id with no row at all", Native950CombatRowCorrections.neverTolerant(999999));
        // verify-fix: the "With items" paragraph ends "Without the required items, all monsters
        // listed here will never become tolerant of a player after a period of time, EXCEPT FOR
        // LIVING ROCK CREATURES". They are the one family the wiki singles out, so they must stay
        // on the ordinary timer. This assertion fails before the fix (both were flagged).
        assertFalse("Living rock protector is the wiki's own exception to \"With items\"",
                Native950CombatRowCorrections.neverTolerant(8832));
        assertFalse("Living rock patriarch is the wiki's own exception to \"With items\"",
                Native950CombatRowCorrections.neverTolerant(8834));
        // Their combat corrections are untouched: only the tolerance flag was wrong.
        Native950CombatRowCorrections.Row protector = Native950CombatRowCorrections.row(8832);
        assertNotNull(protector);
        assertEquals("wiki Living rock protector life points", 5500, protector.lifePoints);
        assertEquals("wiki Living rock protector melee max hit", 500, protector.meleeMaxHit);
    }

    // ------------------------------------------------------------------ the runtime guard

    @Test public void aDriftedDefinitionFallsBackToTheAuthoredRowAndIsCounted() {
        Native950CombatRowCorrections.Row row = Native950CombatRowCorrections.row(12353);
        assertNotNull(row);
        assertTrue(row.armour > 0);
        int before = Native950CombatRowCorrections.staleMatches();
        assertSame(row, Native950CombatRowCorrections.match(12353, Integer.valueOf(row.armour), row.combatLevel));
        assertEquals("a matching definition is not drift", before, Native950CombatRowCorrections.staleMatches());
        assertNull(Native950CombatRowCorrections.match(12353, Integer.valueOf(row.armour + 1), row.combatLevel));
        assertNull(Native950CombatRowCorrections.match(12353, null, row.combatLevel));
        assertNull(Native950CombatRowCorrections.match(12353, Integer.valueOf(row.armour), row.combatLevel + 1));
        assertEquals("every refusal is counted, none thrown", before + 3, Native950CombatRowCorrections.staleMatches());
        assertNull("an id with no row is not drift", Native950CombatRowCorrections.match(999999, Integer.valueOf(1), 1));
        assertEquals(before + 3, Native950CombatRowCorrections.staleMatches());
    }

    // ------------------------------------------------------------------ the catalogue

    @Test public void theCatalogueTakesACorrectedMeleeMaxHitFromTheCacheStore() {
        Native950CombatRowCorrections.Row row = Native950CombatRowCorrections.row(12353);
        assertNotNull(row);
        assertEquals(400, row.param641);
        assertEquals(40, row.meleeMaxHit);
        byte[] goblin = definition("Goblin", 1, row.combatLevel, 1,
                params(14, 4, 26, 1, 641, row.param641, 2865, row.armour), false);
        NPCCombatDefinition authored = new NPCCombatDefinition(55, -1, -1, -1, 4, 1, 60, 16, "MELEE", -1, -1, "PASSIVE");
        Native950NpcCombatProfile p = resolve(12353, goblin, authored, stats(8, 1, 1, 2)).profile;
        assertNotNull(p);
        assertTrue("the corrected melee row rolls exactly", p.exactMaxHit);
        assertEquals("400 / 100 = 4 engine HP = 40 life points, the wiki figure", 4, p.maxHit);

        // Drift the cache store away from the pinned value: the correction must not apply and the
        // authored engine figure with the classic old-HP roll comes back.
        byte[] drifted = definition("Goblin", 1, row.combatLevel, 1,
                params(14, 4, 26, 1, 641, 9999, 2865, row.armour), false);
        Native950NpcCombatProfile fallback = resolve(12353, drifted, authored, stats(8, 1, 1, 2)).profile;
        assertNotNull(fallback);
        assertFalse(fallback.exactMaxHit);
        assertEquals(16, fallback.maxHit);
    }

    @Test public void theCatalogueTakesTheWikiLifePointsAndAggressionFlag() {
        Native950CombatRowCorrections.Row row = Native950CombatRowCorrections.row(7873);
        assertNotNull(row);
        assertEquals("Man#Lumbridge (1): 100 life points", 100, row.lifePoints);
        byte[] man = definition("Man", 1, row.combatLevel, 1, params(14, 4, 26, 1, 2865, row.armour), false);
        NPCCombatDefinition authored = new NPCCombatDefinition(70, -1, -1, -1, 4, 1, 60, 10, "MELEE", -1, -1, "PASSIVE");
        Native950NpcCombatProfile p = resolve(7873, man, authored, stats(3, 1, 1, 3)).profile;
        assertNotNull(p);
        assertEquals("the authored 700 life points are replaced by the wiki's 100", 10, p.hp);
        assertFalse("no melee store on this definition, so the authored max hit stays", p.exactMaxHit);

        // The same definition without the pinned armour rating keeps every authored value.
        byte[] unguarded = definition("Man", 1, row.combatLevel, 1, params(14, 4, 26, 1), false);
        Native950NpcCombatProfile fallback = resolve(7873, unguarded, authored, stats(3, 1, 1, 3)).profile;
        assertNotNull(fallback);
        assertEquals(70, fallback.hp);
    }

    @Test public void aRangedRowTheWikiCallsMeleeIsDemotedAndLosesTheSevenTileReach() {
        int demoted = -1;
        for (Native950CombatRowCorrections.Row row : Native950CombatRowCorrections.rows().values())
            if (row.style == Native950CombatStyles.MELEE && row.armour > 0) { demoted = row.npcId; break; }
        assertTrue("the table must carry at least one demotion", demoted > 0);
        Native950CombatRowCorrections.Row row = Native950CombatRowCorrections.row(demoted);
        byte[] raw = definition(row.name, 1, row.combatLevel, 1, params(14, 4, 26, 1, 2865, row.armour), false);
        NPCCombatDefinition authored = new NPCCombatDefinition(200, -1, -1, -1, 4, 1, 60, 10, "RANGE", -1, -1, "PASSIVE");
        Native950NpcCombatProfile p = resolve(demoted, raw, authored, stats(5, 7, 3, 4)).profile;
        assertNotNull(p);
        assertEquals(Native950CombatStyles.MELEE, p.attackStyle);
        assertEquals("a melee creature reaches one tile, not seven", 1, p.attackRange);
        assertEquals("a melee row reads the Attack level, not the Ranged level", 5, p.attackLevel);

        // Without the pinned armour rating the authored RANGE row stands, reach and all.
        byte[] unguarded = definition(row.name, 1, row.combatLevel, 1, params(14, 4, 26, 1), false);
        Native950NpcCombatProfile fallback = resolve(demoted, unguarded, authored, stats(5, 7, 3, 4)).profile;
        assertNotNull(fallback);
        assertEquals(Native950CombatStyles.RANGED, fallback.attackStyle);
        assertEquals(7, fallback.attackRange);
        assertEquals(7, fallback.attackLevel);
    }

    // ------------------------------------------- the damage type / reach split (round 2)

    /**
     * The round 2 regression. Before the split a melee-reach row the wiki types Ranged was simply
     * refused, so the creature dealt Melee-typed damage and took its maximum from the melee store
     * (param 641). Blanking the table's {@code damageType}/{@code combatClass} columns restores that
     * behaviour and this test fails on the damage type, the attack level and the max-hit store.
     */
    @Test public void aMeleeRowTheWikiAndTheCacheTypeRangedKeepsItsReachAndChangesItsDamage() {
        Native950CombatRowCorrections.Row row = firstRetyped(Native950CombatStyles.RANGED);
        assertNotNull("the table must carry a ranged retype of a melee-reach row", row);
        Map<Integer, Object> cache = params(14, 4, 26, row.combatClass, 2865, row.armour,
                641, row.param641, 643, 2500);
        NPCCombatDefinition authored = new NPCCombatDefinition(200, -1, -1, -1, 4, 1, 60, 10, "MELEE", -1, -1, "PASSIVE");
        Native950NpcCombatProfile p = resolve(row.npcId,
                definition(row.name, 1, row.combatLevel, 1, cache, false), authored, stats(5, 7, 3, 4)).profile;
        assertNotNull(p);
        assertEquals("the reach class must not move", Native950CombatStyles.MELEE, p.attackStyle);
        assertEquals("a retyped creature still bites from one tile", 1, p.attackRange);
        assertEquals("the damage is typed Ranged", Native950CombatStyles.RANGED, p.damageType);
        assertEquals("it attacks with the Ranged level, not the Attack level", 7, p.attackLevel);
        assertEquals("the maximum comes from the ranged store", 643, p.maxHitParam);
        assertTrue(p.exactMaxHit);
        assertEquals(25, p.maxHit);

        // Two sources or nothing: without the cache combat class that corroborated the wiki row the
        // creature keeps its melee damage, its Attack level and the melee max-hit store.
        Map<Integer, Object> drifted = params(14, 4, 26, 1, 2865, row.armour, 641, row.param641, 643, 2500);
        Native950NpcCombatProfile fallback = resolve(row.npcId,
                definition(row.name, 1, row.combatLevel, 1, drifted, false), authored, stats(5, 7, 3, 4)).profile;
        assertNotNull(fallback);
        assertEquals(Native950CombatStyles.MELEE, fallback.damageType);
        assertEquals(5, fallback.attackLevel);
        assertEquals(641, fallback.maxHitParam);
        assertEquals(row.engineMaxHit(), fallback.maxHit);
    }

    /**
     * A promotion must never cost a creature its combat row: when the authored table gives it no
     * level for the promoted damage type the whole promotion is dropped, the creature keeps its
     * melee damage and it still resolves. Without this guard the level-zero check in the catalogue
     * would refuse it as "invalid authored combat stats" and the creature would vanish from the
     * catalogue the moment the sibling npcworld stream placed it.
     */
    @Test public void aPromotionIsDroppedRatherThanCostingTheCreatureItsCombatRow() {
        Native950CombatRowCorrections.Row row = firstRetyped(Native950CombatStyles.RANGED);
        assertNotNull(row);
        Map<Integer, Object> cache = params(14, 4, 26, row.combatClass, 2865, row.armour,
                641, row.param641, 643, 2500);
        NPCCombatDefinition authored = new NPCCombatDefinition(200, -1, -1, -1, 4, 1, 60, 10, "MELEE", -1, -1, "PASSIVE");
        Native950NpcCombatCatalog.Resolution resolution = resolve(row.npcId,
                definition(row.name, 1, row.combatLevel, 1, cache, false), authored, stats(5, 0, 3, 4));
        assertNotNull("a creature with no Ranged level must still resolve", resolution.profile);
        assertEquals(Native950CombatStyles.MELEE, resolution.profile.damageType);
        assertEquals(5, resolution.profile.attackLevel);
        assertEquals(641, resolution.profile.maxHitParam);
    }

    /** Every promotion in the table is a ranged or magic damage type backed by its own param 26. */
    @Test public void everyDamageTypeCorrectionCarriesTheCacheClassThatCorroboratesIt() {
        int retyped = 0, meleeReach = 0;
        for (Native950CombatRowCorrections.Row row : Native950CombatRowCorrections.rows().values()) {
            if (row.damageType < 0) { assertEquals(-1, row.combatClass); continue; }
            retyped++;
            assertTrue(row.npcId + " must be a ranged or magic damage type",
                    row.damageType == Native950CombatStyles.RANGED || row.damageType == Native950CombatStyles.MAGIC);
            assertEquals(row.npcId + " must carry the param 26 that corroborates it",
                    Native950CombatRowCorrections.cacheCombatClass(row.damageType), row.combatClass);
            assertTrue(row.npcId + " must be guarded", row.armour > 0);
            assertEquals(row.npcId + " must not also demote the style", -1, row.style);
            assertEquals(row.npcId + " keeps the reach its authored style gives it",
                    row.authoredStyle == Native950CombatStyles.MELEE ? 1 : 7, row.reach());
            if (row.authoredStyle == Native950CombatStyles.MELEE) meleeReach++;
        }
        assertTrue("the wiki types far more damage ranged/magic than the rows admit: " + retyped, retyped > 200);
        assertTrue("most retypes are melee-reach creatures: " + meleeReach, meleeReach > 200);
    }

    private static Native950CombatRowCorrections.Row firstRetyped(int damageType) {
        for (Native950CombatRowCorrections.Row row : Native950CombatRowCorrections.rows().values())
            if (row.damageType == damageType && row.authoredStyle == Native950CombatStyles.MELEE
                    && row.armour > 0 && row.param641 > 0) return row;
        return null;
    }

    // ------------------------------------------------------------------ helpers (as Native950CombatDataTest)

    private static Native950NpcCombatCatalog.Resolution resolve(int id, byte[] raw, NPCCombatDefinition combat, NPCStats stats) {
        return Native950NpcCombatCatalog.resolve(id, raw, true, combat, stats, sequence -> 60);
    }
    private static NPCStats stats(int attack, int ranged, int magic, int defence) {
        return new NPCStats(attack, ranged, magic, defence, 90, 55, 45, 65);
    }
    private static Map<Integer, Object> params(Object... pairs) {
        Map<Integer, Object> values = new LinkedHashMap<Integer, Object>();
        for (int i = 0; i < pairs.length; i += 2) values.put((Integer) pairs[i], pairs[i + 1]);
        return values;
    }
    private static byte[] definition(String name, int size, int level, int attackSlot, Map<Integer, Object> params, boolean transform) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(); DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(2); out.writeBytes(name); out.writeByte(0);
            out.writeByte(12); out.writeByte(size);
            if (level >= 0) { out.writeByte(95); out.writeShort(level); }
            if (attackSlot >= 0) { out.writeByte(30 + attackSlot); out.writeBytes("Attack"); out.writeByte(0); }
            if (transform) { out.writeByte(106); out.writeShort(65535); out.writeShort(65535); out.writeByte(0); out.writeShort(1); }
            if (!params.isEmpty()) {
                out.writeByte(249); out.writeByte(params.size());
                for (Map.Entry<Integer, Object> entry : params.entrySet()) {
                    boolean string = entry.getValue() instanceof String; out.writeByte(string ? 1 : 0);
                    int key = entry.getKey(); out.writeByte(key >>> 16); out.writeShort(key);
                    if (string) { out.writeBytes((String) entry.getValue()); out.writeByte(0); } else out.writeInt((Integer) entry.getValue());
                }
            }
            out.writeByte(0); return bytes.toByteArray();
        } catch (IOException impossible) { throw new AssertionError(impossible); }
    }
}
