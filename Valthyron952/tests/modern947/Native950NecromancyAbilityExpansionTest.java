package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class Native950NecromancyAbilityExpansionTest {
    @Test public void classicExceptionContainsOnlyCanonicalIncantationRows(){for(Ability a:Native950NecromancyAbilityExpansion.abilities())assertEquals(a.row>=101&&a.row<=110,Native950NecromancyAbilityExpansion.incantation(a));assertFalse(Native950NecromancyAbilityExpansion.incantation(null));for(Ability a:new Ability[]{Native950NecromancyWeaponSpecials.DEATH_GRASP,Native950NecromancyWeaponSpecials.DEATH_ESSENCE,Native950NecromancyWeaponSpecials.SOUL_CRUSH})assertFalse(Native950NecromancyAbilityExpansion.incantation(a));}
    @Test public void allCacheRowsHaveOneIdentity(){Set<Integer> rows=new HashSet<Integer>();for(Ability a:Native950NecromancyAbilityExpansion.abilities()){assertEquals(29,a.book);assertTrue(rows.add(a.row));assertEquals(Native950AbilityBook.Effect.EXTERNAL,a.effect);}assertEquals(26,rows.size());assertTrue(rows.contains(110));}
    @Test public void fingerConsumesAtMostSixAndNeverGeneratesAdrenaline(){assertEquals(600,Native950NecromancyAbilityExpansion.fingerCost(0));assertEquals(100,Native950NecromancyAbilityExpansion.fingerCost(5));assertEquals(0,Native950NecromancyAbilityExpansion.fingerCost(6));assertEquals(0,Native950NecromancyAbilityExpansion.fingerCost(12));}
    @Test public void executeRequiresBothStrictThresholds(){assertTrue(Native950NecromancyAbilityExpansion.executeEligible(1999,10000));assertFalse(Native950NecromancyAbilityExpansion.executeEligible(2000,10000));assertFalse(Native950NecromancyAbilityExpansion.executeEligible(3000,50000));assertFalse(Native950NecromancyAbilityExpansion.executeEligible(0,10000));}
    @Test public void phantomCapsReductionAtTenPercentAbilityDamage(){assertEquals(950,Native950Conjures.phantomReduction(1000,10000));assertEquals(99900,Native950Conjures.phantomReduction(100000,10000));assertEquals(0,Native950Conjures.phantomReduction(0,10000));}
    @Test public void talentThresholdsUseCombatXpAndExactCumulativeCurve(){assertEquals(800,Native950NecromancyAbilityExpansion.xpForPoints(1));assertEquals(20800,Native950NecromancyAbilityExpansion.xpForPoints(2));assertEquals(100800,Native950NecromancyAbilityExpansion.xpForPoints(3));assertEquals(0,Native950NecromancyAbilityExpansion.pointsForXp(799));assertEquals(1,Native950NecromancyAbilityExpansion.pointsForXp(800));assertEquals(21,Native950NecromancyAbilityExpansion.pointsForXp(Long.MAX_VALUE));}
    @Test public void scytheMissingLifeBonusIsBounded(){assertEquals(1,Native950NecromancyAbilityExpansion.missingHealthMultiplier(100,100),0);assertEquals(1.5,Native950NecromancyAbilityExpansion.missingHealthMultiplier(50,100),0);assertEquals(2,Native950NecromancyAbilityExpansion.missingHealthMultiplier(0,100),0);}
    @Test public void livingDeathAmplifiesFingerAndBasicsBuildPersistentNecrosis(){try(Fixture f=new Fixture()){Native950NecromancyAbilityExpansion.self(f.p,a(14));Native950NecromancyAbilityExpansion.basicAttack(f.p);assertEquals(2,Native950NecromancyAbilityExpansion.necrosis(f.p));assertEquals(1.5,Native950NecromancyAbilityExpansion.multiplier(f.p,a(3),null),0);Native950NecromancyAbilityExpansion.gainNecrosis(f.p,20);Native950NecromancyAbilityExpansion.activated(f.p,a(3),null);assertEquals(6,Native950NecromancyAbilityExpansion.necrosis(f.p));}}
    @Test public void boneshieldTogglePersistsAndDeactivationIsFree(){try(Fixture f=new Fixture()){f.p.getSkills().setXpWithoutRefresh(Skills.NECROMANCY,Skills.getXPForLevel(Skills.NECROMANCY,120));Native950NecromancyAbilityExpansion.self(f.p,a(103));assertEquals(30,Native950NecromancyAbilityExpansion.boneShieldTier(f.p));Native950NecromancyAbilityExpansion.reset(f.p);assertEquals(30,Native950NecromancyAbilityExpansion.boneShieldTier(f.p));assertNull(Native950NecromancyAbilityExpansion.refusal(f.p,a(103)));assertTrue(Native950NecromancyAbilityExpansion.spendCost(f.p,a(103)));Native950NecromancyAbilityExpansion.self(f.p,a(103));assertEquals(0,Native950NecromancyAbilityExpansion.boneShieldTier(f.p));}}
    private static Ability a(int row){return Native950NecromancyAbilityExpansion.ability(row);}
    private static class Fixture implements AutoCloseable {final EmbeddedChannel channel=new EmbeddedChannel();final Player p=Player.createNative950("necro-ability-test",new WorldTile(3200,3200,0),channel);Fixture(){p.setActive(true);Native950Abilities.attach(p);}public void close(){Native950Abilities.close(p);channel.finishAndReleaseAll();}}
}
