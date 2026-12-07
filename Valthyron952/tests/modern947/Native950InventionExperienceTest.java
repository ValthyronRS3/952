package com.rs.game.player.client;
import com.rs.game.Hit;
import org.junit.Test;
import static org.junit.Assert.*;
public class Native950InventionExperienceTest {
 @Test public void currentAbyssalDemonExample(){assertEquals(19.125,xp(850,850,0,false,0),1e-10);assertEquals(38.25,xp(850,850,0,true,0),1e-10);}
 @Test public void hitsKeepFractionalProgressAndSumToTheFullKill(){double total=0;for(int i=0;i<850;i++)total+=xp(850,1,0,false,0);assertEquals(19.125,total,1e-9);assertEquals(3.825,xp(850,170,0,false,0),1e-10);}
 @Test public void publishedMonsterXpOverridesHpFormulaAndOverkillClamps(){assertEquals(225*.045,xp(390,390,225,false,0),1e-10);assertEquals(225*.045,xp(390,Integer.MAX_VALUE,225,false,0),1e-10);}
 @Test public void enlightenedMultipliesOnlyItsItemAndAllowsCurrentRankFour(){assertEquals(38.25*1.12,xp(850,850,0,true,4),1e-10);assertEquals(19.125*1.06,xp(850,850,0,false,2),1e-10);}
 @Test public void zeroDamageAndInvalidHealthAwardNothing(){assertEquals(0,xp(850,0,0,false,0),0);assertEquals(0,xp(0,50,0,false,0),0);assertEquals(0,xp(850,-1,0,false,0),0);}
 @Test public void maximumXpClampsWithoutResettingFractionalState(){assertEquals(1000000,Native950InventionExperience.accumulate(999999.95,.1),0);assertEquals(.0675,Native950InventionExperience.accumulate(.045,.0225),1e-10);}
 @Test public void onlyDirectStylesAreEligible(){assertTrue(Native950InventionExperience.direct(Hit.HitLook.MELEE_DAMAGE));assertTrue(Native950InventionExperience.direct(Hit.HitLook.RANGE_DAMAGE));assertTrue(Native950InventionExperience.direct(Hit.HitLook.MAGIC_DAMAGE));assertFalse(Native950InventionExperience.direct(Hit.HitLook.REFLECTED_DAMAGE));assertFalse(Native950InventionExperience.direct(null));}
 @Test(expected=IllegalArgumentException.class)public void impossibleRankDoesNotInflateXp(){xp(850,850,0,false,255);}
 @Test(expected=IllegalArgumentException.class)public void nonfiniteXpCannotPoisonSave(){Native950InventionExperience.accumulate(1,Double.NaN);}
 @Test public void gatheringUsesBaseExperienceWithPublishedFloorAndPerItemEnlightened(){
  assertEquals(2.95,Native950InventionExperience.skillXp(com.rs.game.player.Skills.WOODCUTTING,25,0),1e-10);
  assertEquals(2.622*1.06,Native950InventionExperience.skillXp(com.rs.game.player.Skills.MINING,22.225,2),1e-10);
  assertEquals(0,Native950InventionExperience.skillXp(com.rs.game.player.Skills.INVENTION,1000,0),0);
 }
 private static double xp(int max,int damage,double published,boolean twoHanded,int rank){return Native950InventionExperience.combatXp(max,damage,published,twoHanded,rank);}
}
