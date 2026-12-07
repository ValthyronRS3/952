package com.rs.game.player.client;

import com.rs.game.npc.combat.NPCCombatDefinition;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Round 6 stream npccombat: pure-logic cover (no cache, no packets) for the native wiki combat rows,
 * the catalogue's native-row branch, maxHitLifePoints(), the abyssal-demon Slayer credit and the
 * development Turael stand-down. The cache-bound half is Native950StarterCombatAcceptance.
 */
public final class Native950NpcCombatNativeRowsTest {

    @Test public void everyNativeRowIsAWikiLineWithACachedMaximumAndAnEngineFloorOfOne() {
        assertTrue("rows " + Native950NativeCombatRows.rows().size(), Native950NativeCombatRows.rows().size() >= 60);
        for (Native950NativeCombatRows.Row row : Native950NativeCombatRows.rows().values()) {
            assertEquals(row.npcId + " life points in whole engine units", 0, row.lifePoints % 10);
            assertEquals(row.npcId + " engine max", Math.max(1, row.maxHitLifePoints / 10), row.engineMaxHit());
            assertEquals(row.npcId + " store for the damage type",
                    row.damage == Native950CombatStyles.MELEE ? 641 : row.damage == Native950CombatStyles.RANGED ? 643 : 965, row.maxStore);
            assertFalse(row.wikiPage.isEmpty());
        }
        // Lumbridge Man (1): RS3 wiki 100 LP, max_melee 8 -> one engine unit (10 LP) until the LP roll.
        Native950NativeCombatRows.Row man = Native950NativeCombatRows.row(7873);
        assertEquals(100, man.lifePoints); assertEquals(8, man.maxHitLifePoints); assertEquals(1, man.engineMaxHit());
        assertEquals(2, man.attack); assertEquals(2, man.defence);
        // Goblin (Lumbridge)#2 - the live capture's refused east-field goblin.
        Native950NativeCombatRows.Row goblin = Native950NativeCombatRows.row(11234);
        assertEquals(550, goblin.lifePoints); assertEquals(40, goblin.maxHitLifePoints); assertEquals(4, goblin.engineMaxHit());
        // Spider (Common): ranged-typed damage from a one-tile reach, 4 LP.
        Native950NativeCombatRows.Row spider = Native950NativeCombatRows.row(61);
        assertEquals(Native950CombatStyles.MELEE, spider.reach); assertEquals(Native950CombatStyles.RANGED, spider.damage);
        assertEquals(1, spider.engineMaxHit());
        Native950NativeCombatRows.Row monk = Native950NativeCombatRows.row(7727);
        assertEquals(600, monk.lifePoints);
        assertEquals(48, monk.maxHitLifePoints);
        assertEquals(12, monk.attack);
        assertEquals(12, monk.defence);
        NPCCombatDefinition monkCombat = monk.combat(null);
        assertEquals(422, monkCombat.getAttackAnim());
        assertEquals(425, monkCombat.getDefenceAnim());
        assertEquals(836, monkCombat.getDeathAnim());
        Native950NativeCombatRows.Row karamja = Native950NativeCombatRows.row(128);
        assertEquals(200, karamja.lifePoints);
        assertEquals(16, karamja.maxHitLifePoints);
        assertEquals(4, karamja.attack);
        assertEquals(4, karamja.defence);
        NPCCombatDefinition bite = karamja.combat(null);
        assertEquals(275, bite.getAttackAnim());
        assertEquals(276, bite.getDefenceAnim());
        assertEquals(278, bite.getDeathAnim());
        Native950NativeCombatRows.Row ape = Native950NativeCombatRows.row(1479);
        assertEquals(Native950CombatStyles.MELEE, ape.reach);
        assertEquals(Native950CombatStyles.RANGED, ape.damage);
        assertEquals(28, ape.maxHitLifePoints);
        assertEquals(350, ape.lifePoints);
        assertEquals(250, Native950NativeCombatRows.row(4343).lifePoints);
        assertEquals(15, Native950NativeCombatRows.row(4343).maxHitLifePoints);
        // Not attackable in the 950 cache, or no wiki combat line: deliberately absent.
        for (int id : new int[]{32424, 32425, 32426, 32433, 32434, 32435, 32436, 30877, 8874})
            assertNull("no native row for " + id, Native950NativeCombatRows.row(id));
        // verify-fix: 5909 is the RS3 wiki's "Barbarian#Blue Moon Inn (historical)", an NPC the wiki says
        // was removed; R6-BRIEF (user decision) says historical content is not offered as live content.
        assertNull("no native row for the removed Blue Moon Inn barbarian 5909", Native950NativeCombatRows.row(5909));
    }

    @Test public void theCatalogueResolvesANativeRowAndPublishesTheLifePointMaximum() {
        Native950NativeCombatRows.Row row = Native950NativeCombatRows.row(11234);
        byte[] goblin = definition("Goblin", 1, 2, 1, params(14, 4, 26, 1, 29, 20, 641, 400, 2865, 120));
        Native950NpcCombatProfile p = Native950NpcCombatCatalog.resolve(11234, goblin, true, row.combat(null), row.stats(),
                sequence -> 60, (d, s) -> true, row).profile;
        assertNotNull(p);
        assertEquals(55, p.hp); assertEquals(4, p.maxHit); assertTrue(p.exactMaxHit);
        assertEquals(40, p.maxHitLifePoints()); assertEquals(641, p.maxHitParam);
        assertEquals(2, p.attackLevel); assertEquals(2, p.defenceLevel); assertFalse(p.aggressive);
        assertEquals("no animation is invented for a creature with no inherited row", -1, p.attackAnim);
        // A cache whose store moved away from the wiki line refuses rather than fights with it.
        byte[] drifted = definition("Goblin", 1, 2, 1, params(14, 4, 26, 1, 29, 20, 641, 800, 2865, 120));
        Native950NpcCombatCatalog.Resolution refused = Native950NpcCombatCatalog.resolve(11234, drifted, true,
                row.combat(null), row.stats(), sequence -> 60, (d, s) -> true, row);
        assertNull(refused.profile);
        assertEquals("native combat row disagrees with the cache max-hit store", refused.reason);
    }

    @Test public void aNativeRowKeepsTheInheritedAnimationsOfASafeIdentityButNotItsNumbers() {
        Native950NativeCombatRows.Row row = Native950NativeCombatRows.row(7873);
        NPCCombatDefinition inherited = new NPCCombatDefinition(70, 422, 425, 836, 5, 1, 60, 10, "MELEE", -1, -1, "PASSIVE");
        NPCCombatDefinition combat = row.combat(inherited);
        assertEquals(422, combat.getAttackAnim()); assertEquals(425, combat.getDefenceAnim()); assertEquals(836, combat.getDeathAnim());
        assertEquals("the wiki's 100 LP, not the authored 700", 10, combat.getHitpoints());
        assertEquals("cache param 14, not the authored 5", 4, combat.getAttackDelay());
        byte[] man = definition("Man", 1, 2, 1, params(14, 4, 26, 1, 29, 120, 641, 80, 2865, 120));
        Native950NpcCombatProfile p = Native950NpcCombatCatalog.resolve(7873, man, true, combat, row.stats(),
                sequence -> 60, (d, s) -> true, row).profile;
        assertNotNull(p);
        assertEquals("one engine unit: a Man lands 10 LP at most, never 100", 1, p.maxHit);
        assertTrue(p.exactMaxHit); assertEquals(8, p.maxHitLifePoints()); assertEquals(422, p.attackAnim);
    }

    @Test public void aRangedTypedBiterTakesItsRangedStoreAndLevel() {
        Native950NativeCombatRows.Row row = Native950NativeCombatRows.row(61);
        byte[] spider = definition("Spider", 1, 1, 1, params(4, 110, 14, 4, 26, 2, 29, 110, 641, 40, 643, 40, 2865, 110));
        Native950NpcCombatProfile p = Native950NpcCombatCatalog.resolve(61, spider, true, row.combat(null), row.stats(),
                sequence -> 60, (d, s) -> true, row).profile;
        assertNotNull(p);
        assertEquals(Native950CombatStyles.MELEE, p.attackStyle); assertEquals(1, p.attackRange);
        assertEquals(Native950CombatStyles.RANGED, p.damageType); assertEquals(643, p.maxHitParam);
        assertEquals("the wiki Ranged level 1, not the Attack 0 that made the 910 row invalid", 1, p.attackLevel);
        assertEquals(4, p.maxHitLifePoints()); assertEquals(1, p.maxHit);
    }

    @Test public void profilesBuiltWithoutASourceReportAnUnknownLifePointMaximum() {
        Native950NpcCombatProfile legacy = new Native950NpcCombatProfile(12353, 1, 2, 55, 8, 8, 16, 5, 1, 60, -1, -1, -1, 2, 12);
        assertEquals(-1, legacy.maxHitLifePoints());
    }

    @Test public void anAbyssalDemonCreditsTheMastersAbyssalDemonsTask() {
        assertTrue(Native950SlayerAssets.credits(180, 42));
        assertTrue(Native950SlayerAssets.credits(180, 180));
        assertFalse("the alias is one way", Native950SlayerAssets.credits(42, 180));
        assertEquals(2, Native950SlayerAssets.creditingCategories(180).size());
        assertEquals(42, Native950SlayerAssets.monster(1615).categoryId);
        Native950Slayer.State state = new Native950Slayer.State();
        state.set(180, 8466, 5);
        // Native950Slayer.onDeath credits state.categoryId() once credits(task, family) holds.
        assertTrue(state.killed(state.categoryId(), Native950SlayerAssets.baseXp(1615)).matched);
        assertEquals(4, state.remaining());
    }

    @Test public void theRegeneratedSlayerTableCarriesRangedMagicAndTablePlacedFamilies() {
        assertEquals("Goblin (Lumbridge)#2", 2, Native950SlayerAssets.monster(11234).categoryId);
        assertEquals("Goblin (Lumbridge): slayxp 19", 190, Native950SlayerAssets.monster(11234).baseXpTimes10);
        assertEquals("ranged-typed giant spider", 4, Native950SlayerAssets.monster(20499).categoryId);
        assertEquals("magic-typed Lesser demon (Wizards' Tower)", 28, Native950SlayerAssets.monster(16207).categoryId);
        assertEquals("swamp frog -> Frogs, Jacquelyn's family", 162, Native950SlayerAssets.monster(27733).categoryId);
        assertTrue(Native950SlayerAssets.master(27734).enabled);
        assertNotNull(Native950SlayerAssets.assignment(27734, 162));
    }

    @Test public void theDevelopmentSlayerTaskRouteOnlyAssignsARetailFamily() {
        io.netty.channel.embedded.EmbeddedChannel channel = new io.netty.channel.embedded.EmbeddedChannel();
        try {
            com.rs.game.player.Player player = com.rs.game.player.Player.createNative950("slayertask",
                    new com.rs.game.WorldTile(3222, 3221, 0), channel);
            String reply = Native950Slayer.developmentTask(player, new String[]{"nxt", "slayertask", "4", "3"});
            assertTrue(reply, player.getNative950Slayer().hasTask());
            assertEquals("Spiders", 4, player.getNative950Slayer().categoryId());
            assertEquals("Jacquelyn assigns Spiders", 27734, player.getNative950Slayer().masterNpcId());
            assertEquals(3, player.getNative950Slayer().remaining());
            player.getNative950Slayer().clearTask();
            assertEquals("No enabled Slayer master assigns category 65535.",
                    Native950Slayer.developmentTask(player, new String[]{"nxt", "slayertask", "65535"}));
            assertFalse(player.getNative950Slayer().hasTask());
        } finally { channel.finishAndReleaseAll(); }
    }

    @Test public void onlyTheDevelopmentTuraelRowStandsDown() {
        assertTrue(Native950SpawnSuppressions.suppresses(12850, 8461));
        assertNotNull(Native950SpawnSuppressions.reason(12850, 8461));
        assertFalse("Burthorpe's Turael stays", Native950SpawnSuppressions.suppresses(11575, 8461));
        assertFalse("the Cook exemption is untouched", Native950SpawnSuppressions.suppresses(12850, 278));
        // NPCSPAWNS prifddinas-lletya: + 3 Prifddinas legacy rows (Surgeon General Tafani, a duplicate Haf, a fifth
        // Manifest shadow) that stand where the RS3 wiki places no such NPC.
        assertEquals(4, Native950SpawnSuppressions.rows().size());
    }

    // ------------------------------------------------------------------ helpers (Native950CombatRowCorrectionsTest's layout)

    private static Map<Integer, Object> params(Object... pairs) {
        Map<Integer, Object> values = new LinkedHashMap<Integer, Object>();
        for (int i = 0; i < pairs.length; i += 2) values.put((Integer) pairs[i], pairs[i + 1]);
        return values;
    }
    private static byte[] definition(String name, int size, int level, int attackSlot, Map<Integer, Object> params) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(); DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(2); out.writeBytes(name); out.writeByte(0);
            out.writeByte(12); out.writeByte(size);
            if (level >= 0) { out.writeByte(95); out.writeShort(level); }
            if (attackSlot >= 0) { out.writeByte(30 + attackSlot); out.writeBytes("Attack"); out.writeByte(0); }
            if (!params.isEmpty()) {
                out.writeByte(249); out.writeByte(params.size());
                for (Map.Entry<Integer, Object> entry : params.entrySet()) {
                    out.writeByte(0);
                    int key = entry.getKey(); out.writeByte(key >>> 16); out.writeShort(key);
                    out.writeInt((Integer) entry.getValue());
                }
            }
            out.writeByte(0); return bytes.toByteArray();
        } catch (IOException impossible) { throw new AssertionError(impossible); }
    }
}
