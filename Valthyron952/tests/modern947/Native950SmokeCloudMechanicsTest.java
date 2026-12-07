package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import java.util.function.LongSupplier;
import org.junit.Test;
import static org.junit.Assert.*;

/** Current Smoke Cloud is an additive critical modifier, separate from Vulnerability. */
public class Native950SmokeCloudMechanicsTest {
    @Test public void cloudAddsFifteenOrSixPointsWithoutBoostingOrdinaryDamage(){try(Target f=new Target()){
        Native950Hexes.apply(null,f.npc,Native950Magic.spell(Native950Hexes.SMOKE_CLOUD));
        assertEquals(120000,Native950TargetModifiers.remaining(f.npc,Native950TargetModifiers.SMOKE_CLOUD,"smoke-cloud"));
        assertEquals(.15,Native950Hexes.criticalDamageBonus(f.npc,Native950CombatStyles.MAGIC),1e-12);
        for(int style:new int[]{Native950CombatStyles.MELEE,Native950CombatStyles.RANGED,Native950CombatStyles.NECROMANCY})
            assertEquals(.06,Native950Hexes.criticalDamageBonus(f.npc,style),1e-12);
        assertEquals(0,Native950Hexes.criticalDamageBonus(f.npc,-1),0);
        assertEquals(100,Native950TargetModifiers.damageTaken(f.npc,100));
        assertEquals(100,Native950TargetModifiers.damageDealt(f.npc,100));
        assertEquals(.8,Native950TargetModifiers.hitChance(f.npc,.8),0);
    }}
    @Test public void vulnerabilityExpiresIndependentlyAndCloudRefreshDoesNotStack(){try(Target f=new Target()){
        Native950Hexes.apply(null,f.npc,Native950Magic.spell(Native950Hexes.SMOKE_CLOUD));
        Native950Hexes.apply(null,f.npc,Native950Magic.spell(14784));
        assertEquals(110,Native950TargetModifiers.damageTaken(f.npc,100));
        f.now+=60000;
        assertEquals(100,Native950TargetModifiers.damageTaken(f.npc,100));
        assertEquals(.15,Native950Hexes.criticalDamageBonus(f.npc,Native950CombatStyles.MAGIC),1e-12);
        Native950Hexes.apply(null,f.npc,Native950Magic.spell(Native950Hexes.SMOKE_CLOUD));
        assertEquals(120000,Native950TargetModifiers.remaining(f.npc,Native950TargetModifiers.SMOKE_CLOUD,"smoke-cloud"));
        f.now+=119999;
        assertEquals(.15,Native950Hexes.criticalDamageBonus(f.npc,Native950CombatStyles.MAGIC),1e-12);
        f.now++;
        assertEquals(0,Native950Hexes.criticalDamageBonus(f.npc,Native950CombatStyles.MAGIC),0);
    }}
    @Test public void deadTargetsLoseTheirTimerBeforeTheEntityCanRespawn(){try(Target f=new Target()){
        Native950Hexes.apply(null,f.npc,Native950Magic.spell(Native950Hexes.SMOKE_CLOUD));
        f.npc.setHitpoints(0);
        assertEquals(0,Native950TargetModifiers.remaining(f.npc,Native950TargetModifiers.SMOKE_CLOUD,"smoke-cloud"));
        f.npc.setHitpoints(1000);
        assertEquals(0,Native950Hexes.criticalDamageBonus(f.npc,Native950CombatStyles.MAGIC),0);
    }}
    @Test public void unverifiedCleanseCadenceIsConfinedToItsActualBossAndSpell(){
        for(int spell:new int[]{14784,14792,Native950Hexes.SMOKE_CLOUD}){
            assertTrue(Native950Hexes.cleansedWithoutKnownTiming(17182,true,false,spell));
            assertFalse(Native950Hexes.cleansedWithoutKnownTiming(17182,true,true,spell));
            assertFalse(Native950Hexes.cleansedWithoutKnownTiming(17185,false,false,spell));
        }
        assertFalse(Native950Hexes.cleansedWithoutKnownTiming(17182,true,false,14787));
        for(int id:new int[]{19457,19462,19463,19464,19465,19466,19467,18538,18551})
            assertTrue(Native950Hexes.cleansedWithoutKnownTiming(id,false,false,14784));
        for(int id:new int[]{19458,19459,19460,19468,18552,24454,25230})
            assertFalse(Native950Hexes.cleansedWithoutKnownTiming(id,false,false,14784));
        assertFalse(Native950Hexes.cleansedWithoutKnownTiming(19464,false,false,14787));
    }
    @Test public void sinisterFragmentsRefuseDebuffSpellsBeforeApplication(){
        NPC n=NPC.createNative950(26064,new WorldTile(3200,3200,0),1);n.setHitpoints(100);
        assertNotNull(Native950Hexes.refusal(n,14784));
        assertNotNull(Native950Hexes.refusal(n,Native950Hexes.SMOKE_CLOUD));
        assertNull(Native950Hexes.refusal(n,14750));
    }
    private static final class Target implements AutoCloseable {
        final NPC npc=NPC.createNative950(12353,new WorldTile(3200,3200,0),1);
        final LongSupplier previous=Native950TargetModifiers.clock;long now=1000000;
        Target(){npc.setHitpoints(1000);Native950TargetModifiers.clock=()->now;}
        public void close(){Native950TargetModifiers.clear(npc);Native950TargetModifiers.clock=previous;}
    }
}
