package com.rs.game.player.client;
import com.rs.game.player.actions.Fishing.Fish;
import com.rs.game.player.actions.Fishing.FishingSpots;
import org.junit.Test;
import static org.junit.Assert.*;
public final class Native950FishingCookingTest {
    /**
     * Fourth pass: the curve itself is unchanged (it is algebraically the wiki's jagexInterpolation), but the
     * cap moved from 255 to 256. Module:Fishing chance calculator clamps the resulting chance to [0,1], so a
     * fish whose interpolation reaches 256 is a certainty; capping at 255 left a 1-in-256 failure retail has not.
     */
    @Test public void ordinaryCatchCurveKeepsOriginalLevelEndpointsAndCaps(){
        assertEquals(48,Native950Fishing.catchRoll(1,Fish.SHRIMP));
        assertEquals(256,Native950Fishing.catchRoll(99,Fish.SHRIMP));
        assertEquals(256,Native950Fishing.catchRoll(120,Fish.SHRIMP));
        assertEquals(32,Native950Fishing.catchRoll(1,Fish.TROUT));
        assertEquals(192,Native950Fishing.catchRoll(99,Fish.TROUT));
        assertTrue(Native950Fishing.catchRoll(50,Fish.SHARK)>Native950Fishing.catchRoll(1,Fish.SHARK));
    }
    @Test public void originalFishingCadenceRemainsFourOrFiveTicks(){
        assertEquals(4,Native950Fishing.delay(FishingSpots.NET));
        assertEquals(4,Native950Fishing.delay(FishingSpots.LURE));
        assertEquals(5,Native950Fishing.delay(FishingSpots.HARPOON));
        assertEquals(5,Native950Fishing.delay(FishingSpots.ROCKTAIL_SHOAL));
    }
    // Fourth pass: the burn curve is driven by the wiki burn-stop level of that exact station,
    // so these rows mirror resources/native950/cooking-foods-950.tsv instead of the 910 enum.
    private static Native950CookingTable.Row row(int level,int stopRange,int stopGauntlets,int stopFire,int stopFireGauntlets,int stopLumbridge,int burnt,int ticks){
        return new Native950CookingTable.Row(1,2,burnt,2,level,1,Native950CookingTable.Station.ANY,ticks,
                stopRange,stopGauntlets,stopFire,stopFireGauntlets,stopLumbridge,new int[0],"test");
    }
    @Test public void burnCurveDistinguishesFireAndRangeAndStopsAtTheWikiThreshold(){
        Native950CookingTable.Row shrimps=row(1,34,34,34,34,30,7954,4);
        assertEquals(55,Native950CookingTable.burnChance(shrimps,1,Native950CookingTable.Kind.FIRE,false,false),0.001);
        assertEquals(50,Native950CookingTable.burnChance(shrimps,1,Native950CookingTable.Kind.RANGE,false,false),0.001);
        assertEquals(0,Native950CookingTable.burnChance(shrimps,34,Native950CookingTable.Kind.FIRE,false,false),0.001);
        assertEquals(0,Native950CookingTable.burnChance(shrimps,30,Native950CookingTable.Kind.LUMBRIDGE,false,false),0.001);
        assertTrue(Native950CookingTable.burnChance(shrimps,30,Native950CookingTable.Kind.RANGE,false,false)>0);
        Native950CookingTable.Row lavaEel=row(53,0,0,0,0,0,0,4);
        assertEquals(0,Native950CookingTable.burnChance(lavaEel,53,Native950CookingTable.Kind.FIRE,false,false),0.001);
        Native950CookingTable.Row shark=row(80,0,94,0,94,0,387,4);
        assertTrue(Native950CookingTable.burnChance(shark,87,Native950CookingTable.Kind.FIRE,false,false)
                <Native950CookingTable.burnChance(shark,80,Native950CookingTable.Kind.FIRE,false,false));
        assertTrue(Native950CookingTable.burnChance(shark,99,Native950CookingTable.Kind.RANGE,false,false)>0);
        assertEquals(0,Native950CookingTable.burnChance(shark,94,Native950CookingTable.Kind.RANGE,true,false),0.001);
        assertEquals(0,Native950CookingTable.burnChance(shark,80,Native950CookingTable.Kind.RANGE,false,true),0.001);
        Native950CookingTable.Row lobster=row(40,74,64,74,64,73,381,4);
        assertEquals(0,Native950CookingTable.burnChance(lobster,64,Native950CookingTable.Kind.RANGE,true,false),0.001);
        assertTrue(Native950CookingTable.burnChance(lobster,64,Native950CookingTable.Kind.RANGE,false,false)>0);
        assertEquals(0,Native950CookingTable.burnChance(lobster,73,Native950CookingTable.Kind.LUMBRIDGE,false,false),0.001);
    }
    @Test public void cookingCadenceUsesTheWikiTickValue(){
        assertEquals(4,row(1,34,34,34,34,30,7954,4).ticks);
        assertEquals(5,row(30,99,93,99,93,0,3148,5).ticks);
        assertEquals(3,row(50,40,40,44,44,0,2345,3).ticks);
    }
    @Test public void exactCookingMenuNamesCannotTreatLightingOrBonfireAsCooking(){
        assertTrue(Native950Cooking.isCookOption("Cook"));assertTrue(Native950Cooking.isCookOption("Cook-at"));
        assertTrue(Native950Cooking.isCookOption("Cook at"));assertTrue(Native950Cooking.isCookOption("Cook on"));
        assertTrue(Native950Cooking.isCookOption("Cook-on"));
        assertFalse(Native950Cooking.isCookOption("Light"));assertFalse(Native950Cooking.isCookOption("Use"));assertFalse(Native950Cooking.isCookOption(null));
        assertFalse(Native950Cooking.isCookOption("Cook something"));
    }
}
