package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

/** Regression expectations audited independently from the source recipe boxes. */
public final class Native950DyesTest {
    @Test public void allSevenBlackCapeRecipesKeepTheVial(){
        for(int cape:new int[]{1007,1023,1021,1031,1027,1029,6959}){
            Native950Dyes.Recipe r=Native950Dyes.recipe(cape,4622);
            assertNotNull(r);assertArrayEquals(new int[]{1019,229},r.output);assertEquals(2.5,r.xp,0);
        }
    }
    @Test public void noSkillWizardBoxesDoNotAwardLeftoverClothCraftingXp(){
        for(int[] row:new int[][]{{1017,1767,579},{579,4622,1017},{581,1767,577},{577,4622,581}}){
            Native950Dyes.Recipe r=Native950Dyes.recipe(row[0],row[1]);
            assertNotNull(r);assertArrayEquals(new int[]{row[2]},r.output);assertEquals(0,r.xp,0);
        }
    }
    @Test public void brownDyeHasExactlyTheThreeOppositeColourMixtures(){
        for(int[] pair:new int[][]{{1769,1767},{1763,1771},{1765,1773}}){
            Native950Dyes.Recipe r=Native950Dyes.recipe(pair[0],pair[1]);
            assertNotNull(r);assertArrayEquals(new int[]{57170},r.output);assertEquals(0,r.xp,0);
        }
        int count=0;for(Native950Dyes.Recipe r:Native950Dyes.recipes())if(r.output[0]==57170)count++;assertEquals(3,count);
    }
    @Test public void whitefishNeedsAggieAndCannotBypassHerUsingTheBackpack(){
        assertFalse(Native950Dyes.handlesPair(288,11808));
        for(Native950Dyes.Recipe r:Native950Dyes.recipes())for(int output:r.output)assertNotEquals(11791,output);
    }
    @Test public void allEightCapeColoursSupportEveryOtherPlainCape(){
        int[] capes={1007,1023,1021,1031,1027,1029,6959,1019},dyes={1763,1765,1767,1769,1771,1773,6955,4622};
        int count=0;for(int target=0;target<8;target++)for(int source=0;source<8;source++){
            Native950Dyes.Recipe r=Native950Dyes.recipe(capes[source],dyes[target]);
            if(source==target){assertNull(r);continue;}
            assertNotNull(r);assertEquals(capes[target],r.output[0]);assertEquals(2.5,r.xp,0);
            assertSame(r,Native950Dyes.recipe(dyes[target],capes[source]));count++;
        }
        assertEquals(56,count);assertEquals(74,Native950Dyes.recipes().size());
    }
    @Test public void uncataloguedPairsCannotCreateLoyaltyOrEconomicItems(){
        for(int id:new int[]{995,1038,1040,1042,1044,1046,1048})assertFalse(Native950Dyes.handlesPair(id,1763));
        assertFalse(Native950Dyes.handlesPair(1763,1763));
    }
}