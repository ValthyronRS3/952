package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.npc.combat.NPCCombatDefinition;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.data.parsers.npcs.pojos.NPCStats;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** TOP50 combatdata: max-hit unit declaration (#11), catalogue sources and aggression rules (#10); pure, no cache. */
public class Native950CombatDataTest {
    private EmbeddedChannel channel;
    private Player player;
    private FakeAccess access;
    private Native950MeleeCombat combat;

    @Before public void setup() {
        channel = new EmbeddedChannel();
        player = Player.createNative950("combatdata-test", new WorldTile(3217, 3258, 0), channel);
        player.setIndex(1); player.setActive(true);
        access = new FakeAccess(); access.players.add(player);
        combat = new Native950MeleeCombat(Thread.currentThread(), access, new Native950MeleeCombat.Rolls() {
            public boolean accurate(long attack, long defence) { return true; }
            public int damage(int maximum) { return maximum; }
        }, p -> new Native950MeleeCombat.Loadout(0, 0, 0, 4, -1, -1));
        combat.attach(player);
        // Enough life to absorb a thousand ticks of pinned hits: a death would respawn the player
        // with a pending tile, which rightly blocks acquisition and would hide what is under test.
        player.setHitpoints(100000);
    }
    @After public void cleanup() { combat.clear(); channel.finishAndReleaseAll(); }

    // ------------------------------------------------------------------ declared rows

    @Test public void declaredRowTableIsWellFormedAndFloorsToTheEngineUnit() {
        Map<Integer, Native950CombatDataRows.Row> rows = Native950CombatDataRows.rows();
        assertEquals(28, rows.size());
        Native950CombatDataRows.Row feral = rows.get(26559);
        assertEquals("Feral Dinosaur", feral.name);
        assertEquals(Native950CombatStyles.MELEE, feral.style);
        assertTrue(feral.fromCache()); assertEquals(641, feral.sourceParam);
        assertEquals("12240 / 100 floors to 122 engine HP", 122, feral.engineMaxHit());
        assertEquals("shown as 1,220 life points, never above the wiki 1,224", 1220, feral.displayedMaxHit());
        Native950CombatDataRows.Row snaggler = rows.get(26566);
        assertEquals("cache 12960 wins over the wiki 2300 and is recorded", 129, snaggler.engineMaxHit());
        assertEquals(2300, snaggler.wikiMaxHit);
        Native950CombatDataRows.Row troop = rows.get(479);
        assertFalse("479's cache ranged param is unusable, so the wiki figure applies", troop.fromCache());
        assertEquals(12, troop.engineMaxHit());
        for (Native950CombatDataRows.Row row : rows.values()) {
            assertTrue(row.npcId + " must have a positive engine max hit", row.engineMaxHit() >= 1);
            assertTrue(row.npcId + " must not exceed its retail figure", row.displayedMaxHit() <= (row.fromCache() ? row.paramValue / 10 : row.authoredLifePoints));
            assertEquals(row.npcId + " style param", row.style == Native950CombatStyles.MELEE ? 641 : row.style == Native950CombatStyles.RANGED ? 643 : 965,
                    row.fromCache() ? row.sourceParam : (row.style == Native950CombatStyles.MELEE ? 641 : row.style == Native950CombatStyles.RANGED ? 643 : 965));
        }
        assertFalse("legacy goblin is not a life-point row", Native950CombatDataRows.isDeclared(12353));
        assertFalse("the warlock adapter is not a life-point row", Native950CombatDataRows.isDeclared(459));
    }

    @Test public void catalogueNormalisesADeclaredRowFromTheCacheParamAndFlagsIt() {
        byte[] feral = definition("Feral Dinosaur", 3, 160, 1, params(14, 4, 26, 1, 29, 2178, 641, 12240, 2865, 1924), false);
        NPCCombatDefinition row = new NPCCombatDefinition(4500, -1, -1, -1, 4, 4, 50, 1224, "MELEE", -1, -1, "PASSIVE");
        Native950NpcCombatCatalog.Resolution result = resolve(26559, feral, row, stats(85, 1, 1, 80));
        assertNull(result.reason); assertNotNull(result.profile);
        assertEquals("1224 life points -> 122 engine HP from param 641", 122, result.profile.maxHit);
        assertTrue(result.profile.exactMaxHit);
        assertEquals(4500, result.profile.hp);
        assertEquals(4, result.profile.attackSpeed);
    }

    @Test public void aDeclaredRowWhoseJsonOrCacheDriftedIsRefusedNotGuessed() {
        byte[] feral = definition("Feral Dinosaur", 3, 160, 1, params(14, 4, 26, 1, 641, 12240), false);
        NPCCombatDefinition drifted = new NPCCombatDefinition(4500, -1, -1, -1, 4, 4, 50, 122, "MELEE", -1, -1, "PASSIVE");
        assertEquals("declared life-point row disagrees with the authored row or cache", resolve(26559, feral, drifted, stats(85, 1, 1, 80)).reason);
        byte[] changed = definition("Feral Dinosaur", 3, 160, 1, params(14, 4, 26, 1, 641, 9999), false);
        NPCCombatDefinition row = new NPCCombatDefinition(4500, -1, -1, -1, 4, 4, 50, 1224, "MELEE", -1, -1, "PASSIVE");
        assertEquals("declared life-point row disagrees with the authored row or cache", resolve(26559, changed, row, stats(85, 1, 1, 80)).reason);
        NPCCombatDefinition restyled = new NPCCombatDefinition(4500, -1, -1, -1, 4, 4, 50, 1224, "RANGE", -1, -1, "PASSIVE");
        assertEquals("declared life-point row disagrees with the authored row or cache", resolve(26559, feral, restyled, stats(85, 85, 1, 80)).reason);
    }

    @Test public void undeclaredRangedAndMagicRowsTakeTheirStyleParamWhilePlainRowsKeepEngineUnits() {
        NPCCombatDefinition ranged = new NPCCombatDefinition(50, -1, -1, -1, 4, 1, 60, 160, "RANGE", -1, -1, "AGGRESSIVE");
        Native950NpcCombatProfile archer = resolve(688, definition("Tower Archer", 1, 14, 1, params(14, 4, 26, 2, 641, 300, 643, 400), false), ranged, stats(7, 10, 0, 10)).profile;
        assertNotNull(archer);
        assertEquals("ranged rows read param 643 (400 = 40 life points) never 641", 4, archer.maxHit);
        assertTrue(archer.exactMaxHit);
        NPCCombatDefinition magic = new NPCCombatDefinition(140, -1, -1, -1, 4, 1, 60, 40, "MAGE", -1, -1, "PASSIVE");
        Native950NpcCombatProfile wizard = resolve(13, definition("Wizard", 1, 18, 1, params(14, 4, 26, 3, 965, 1040), false), magic, stats(1, 1, 13, 13)).profile;
        assertNotNull(wizard);
        assertEquals("magic rows read param 965 (1040 = 104 life points)", 10, wizard.maxHit);
        assertTrue(wizard.exactMaxHit);
        Native950NpcCombatProfile noParam = resolve(9001, definition("Archer", 1, 14, 1, params(14, 4), false), ranged, stats(7, 10, 0, 10)).profile;
        assertNotNull(noParam);
        assertEquals("without a style param the authored engine figure stays", 160, noParam.maxHit);
        assertFalse(noParam.exactMaxHit);
        NPCCombatDefinition melee = new NPCCombatDefinition(50, -1, -1, -1, 4, 1, 60, 16, "MELEE", -1, -1, "PASSIVE");
        Native950NpcCombatProfile goblin = resolve(12353, definition("Goblin", 1, 2, 1, params(14, 4, 641, 160), false), melee, stats(8, 1, 1, 2)).profile;
        assertNotNull(goblin);
        assertEquals("legacy melee rows are untouched even when the cache carries 641", 16, goblin.maxHit);
        assertFalse(goblin.exactMaxHit);
        assertEquals("a malformed style param is a refusal, not a fallback", "invalid cache combat parameter",
                resolve(9002, definition("Archer", 1, 14, 1, params(14, 4, 643, "bad"), false), ranged, stats(7, 10, 0, 10)).reason);
        // A style param below 100 is less than one engine HP, so taking it would show a zero hit
        // for ever and silently disarm the creature. It is unusable, exactly like an absent param,
        // and the authored figure with the classic roll stays. Live examples in this cache:
        // Black demon 677 and the six Ogre shamans 5176..5193 carry 965 = 0 (authored 300 -> 3,000
        // life points) and Glophren 8724 carries 965 = 50 (authored 120 -> 1,200 life points).
        NPCCombatDefinition shaman = new NPCCombatDefinition(1300, -1, -1, -1, 4, 1, 60, 300, "MAGE", -1, -1, "AGGRESSIVE");
        Native950NpcCombatProfile zeroParam = resolve(5176, definition("Ogre shaman", 1, 91, 1, params(14, 4, 26, 3, 965, 0), false),
                shaman, stats(1, 1, 60, 60)).profile;
        assertNotNull(zeroParam);
        assertEquals("a zero style param must not disarm the creature", 300, zeroParam.maxHit);
        assertFalse(zeroParam.exactMaxHit);
        Native950NpcCombatProfile tinyParam = resolve(8724, definition("Glophren", 1, 119, 1, params(14, 4, 26, 3, 965, 50), false),
                shaman, stats(1, 1, 60, 60)).profile;
        assertNotNull(tinyParam);
        assertEquals("a style param below one engine HP is unusable, so the authored figure stays", 300, tinyParam.maxHit);
        assertFalse(tinyParam.exactMaxHit);
        Native950NpcCombatProfile justUsable = resolve(9003, definition("Archer", 1, 14, 1, params(14, 4, 26, 2, 643, 100), false),
                ranged, stats(7, 10, 0, 10)).profile;
        assertNotNull(justUsable);
        assertEquals("100 is the first usable param: one engine HP, ten life points", 1, justUsable.maxHit);
        assertTrue(justUsable.exactMaxHit);
    }

    // ------------------------------------------------------------------ the roll

    @Test public void exactAndLegacyMaxHitsRetainEngineHpResolutionAtImpact() {
        NPC feral = npc(2); access.npcs.add(feral);
        combat.register(feral, profile(2, 122, true, false, 160));
        assertNull(combat.attack(player, feral)); step(feral);
        assertEquals("launch has no incoming hit",-1,damageFrom(feral));
        for(int i=0;i<Native950CombatProjectiles.ticks(feral,player);i++)step(feral);
        assertEquals("1220 LP reduced by base Defence 1 and pinned engine flooring", 121, damageFrom(feral));
        combat.clear(); access.npcs.clear();
        NPC goblin = npc(3); access.npcs.add(goblin);
        combat.register(goblin, profile(3, 16, false, false, 2));
        player.setHitpoints(1000);
        assertNull(combat.attack(player, goblin)); step(goblin);
        assertEquals("launch has no incoming hit",-1,damageFrom(goblin));
        for(int i=0;i<Native950CombatProjectiles.ticks(goblin,player);i++)step(goblin);
        assertEquals("160 LP reduced by base Defence 1 and pinned engine flooring", 15, damageFrom(goblin));
        combat.clear(); access.npcs.clear();
        NPC oldStyle = npc(4); access.npcs.add(oldStyle);
        combat.register(oldStyle, profile(4, 1224, false, false, 160));
        player.setHitpoints(2000);
        assertNull(combat.attack(player, oldStyle)); step(oldStyle);
        assertEquals("launch has no incoming hit",-1,damageFrom(oldStyle));
        for(int i=0;i<Native950CombatProjectiles.ticks(oldStyle,player);i++)step(oldStyle);
        assertEquals("12240 LP reduced by base Defence 1 and pinned engine flooring", 1222, damageFrom(oldStyle));
    }

    // ------------------------------------------------------------------ aggression

    @Test public void aggressiveCreatureAttacksAtExactlyDoubleItsLevelButNotAbove() {
        levels(57, 57); assertEquals(29, player.getSkills().getCombatLevelWithSummoning());
        NPC archer = npc(5); access.npcs.add(archer);
        combat.register(archer, profile(5, 4, true, true, 14));
        for (int i = 0; i < 5; i++) step(archer);
        assertFalse("level 29 is 2x14+1: docile", archer.isNative950CombatEngaged());
        levels(55, 55); assertEquals(28, player.getSkills().getCombatLevelWithSummoning());
        step(archer);
        assertTrue("level 28 is exactly double: still attacked", archer.isNative950CombatEngaged());
        assertEquals("aggression launches before impact",-1,damageFrom(archer));
        for(int i=0;i<Native950CombatProjectiles.ticks(archer,player);i++)step(archer);
        assertEquals(3, damageFrom(archer));
    }

    @Test public void residenceToleranceGatesNewAggressionAndResetsOnLeavingTheRegion() {
        NPC archer = npc(6); access.npcs.add(archer);
        // Out of the one-tile radius for 1000 ticks: the stay is counted from arrival, not adjacency.
        player.setLocation(new WorldTile(3225, 3258, 0));
        combat.register(archer, profile(6, 4, true, true, 14));
        for (int i = 0; i < 1000; i++) step(archer);
        assertFalse(archer.isNative950CombatEngaged());
        player.setLocation(new WorldTile(3217, 3258, 0));
        int hp = player.getHitpoints();
        for (int i = 0; i < 5; i++) step(archer);
        assertFalse("ten minutes in the region: tolerated", archer.isNative950CombatEngaged());
        assertEquals(hp, player.getHitpoints());
        player.setLocation(new WorldTile(3217 + 64, 3258, 0)); step(archer);
        player.setLocation(new WorldTile(3217, 3258, 0)); step(archer);
        assertTrue("a fresh arrival is attacked again", archer.isNative950CombatEngaged());
        assertEquals("fresh aggression has only launched",hp,player.getHitpoints());
        int flightTicks=Native950CombatProjectiles.ticks(archer,player);
        for(int i=0;i<flightTicks;i++)step(archer);
        assertTrue(player.getHitpoints() < hp);
        // The stay restarted on the tick of the return. 997 ticks later a released player is still
        // acquired again; once the thousandth tick has passed a released player is left alone.
        NPC second = npc(7); access.npcs.add(second);
        combat.register(second, profile(7, 4, true, true, 14));
        for (int i = 0; i < 996-flightTicks; i++) step(archer);
        combat.stop(player);
        step(archer);
        assertTrue("997 ticks is not yet tolerance", archer.isNative950CombatEngaged() || second.isNative950CombatEngaged());
        for (int i = 0; i < 3; i++) step(archer);
        assertTrue("a live encounter runs on past the threshold", archer.isNative950CombatEngaged() || second.isNative950CombatEngaged());
        combat.stop(player);
        step(archer);
        assertFalse("but a released player is tolerated after the thousandth tick", archer.isNative950CombatEngaged() || second.isNative950CombatEngaged());
    }

    @Test public void toleranceOnlyGatesAcquisitionAndDetachForgetsTheStay() {
        NPC archer = npc(8); access.npcs.add(archer);
        combat.register(archer, profile(8, 4, true, true, 14));
        step(archer);
        assertTrue(archer.isNative950CombatEngaged());
        int hp = player.getHitpoints();
        for (int i = 0; i < 1200; i++) step(archer);
        assertTrue("a live encounter never becomes docile", player.getHitpoints() < hp);
        combat.detach(player); combat.attach(player);
        NPC fresh = npc(9); access.npcs.add(fresh);
        combat.register(fresh, profile(9, 4, true, true, 14));
        step(fresh);
        // Either registered creature may win the acquisition (the fighter map is an IdentityHashMap,
        // so its order is the identity hash order); the point under test is that one of them does.
        assertTrue("detach forgets the residence, so a re-attached player is threatened again",
                fresh.isNative950CombatEngaged() || archer.isNative950CombatEngaged());
    }

    // ------------------------------------------------------------------ helpers

    private void levels(int defence, int constitution) {
        player.getSkills().setXpWithoutRefresh(Skills.DEFENCE, Skills.getXPForLevel(Skills.DEFENCE, defence));
        player.getSkills().setLevelWithoutRefresh(Skills.DEFENCE, defence);
        player.getSkills().setXpWithoutRefresh(Skills.HITPOINTS, Skills.getXPForLevel(Skills.HITPOINTS, constitution));
        player.getSkills().setLevelWithoutRefresh(Skills.HITPOINTS, constitution);
        player.setHitpoints(constitution * 10);
    }
    private int damageFrom(NPC npc) {
        for (com.rs.game.Hit hit : player.getNextHits()) if (hit.getSource() == npc) return hit.getDamage();
        return -1;
    }
    private void step(NPC npc) { player.resetMasks(); npc.resetMasks(); combat.beforeMovement(); combat.afterMovement(); }
    private static NPC npc(int index) { NPC n = NPC.createNative950(12353, new WorldTile(3218, 3258, 0), 1); n.setIndex(index); return n; }
    private static Native950NpcCombatProfile profile(int index, int maxHit, boolean exact, boolean aggressive, int level) {
        return new Native950NpcCombatProfile(12353, 1, level, 5000, 8, 8, maxHit, 4, 3, 50, -1, -1, -1, 2, 12,
                "test", true, false, false, 0, 0, 0, 2, -1, new int[] {-1, -1, -1, -1}, Native950CombatStyles.RANGED, 7, aggressive, exact);
    }
    private static Native950NpcCombatCatalog.Resolution resolve(int id, byte[] raw, NPCCombatDefinition combat, NPCStats stats) {
        return Native950NpcCombatCatalog.resolve(id, raw, true, combat, stats, sequence -> 60);
    }
    private static NPCStats stats(int attack, int ranged, int magic, int defence) { return new NPCStats(attack, ranged, magic, defence, 90, 55, 45, 65); }
    private static Map<Integer, Object> params(Object... pairs) {
        Map<Integer, Object> values = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) values.put((Integer) pairs[i], pairs[i + 1]);
        return values;
    }
    /** Minimal independent NpcType encoding (name, size, level, Attack slot, params), as in Native950NpcCombatProfileTest. */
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
    private static final class FakeAccess implements Native950MeleeCombat.Access {
        final Set<Player> players = Collections.newSetFromMap(new IdentityHashMap<Player, Boolean>());
        final Set<NPC> npcs = Collections.newSetFromMap(new IdentityHashMap<NPC, Boolean>());
        public void activate(NPC npc) { }
        public boolean player(Player p) { return players.contains(p); }
        public boolean npc(NPC n) { return npcs.contains(n); }
        public boolean clear(WorldTile tile) { return true; }
        public boolean reach(Entity a, Entity b) { return a.getPlane() == b.getPlane(); }
        public boolean approach(Player p, NPC n) { return true; }
        public boolean follow(NPC npc, WorldTile target) { return true; }
        public boolean npcRangedReach(NPC from, Player to, int range) {
            return from.getPlane() == to.getPlane() && Native950MeleeCombat.distanceToFootprint(to, from, from.getSize()) <= range;
        }
        public Iterable<Player> players() { return players; }
    }
}
