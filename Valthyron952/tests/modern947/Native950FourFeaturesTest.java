package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.Arrays;

public class Native950FourFeaturesTest {
    @Test public void siphoningUsesTwoLevelPenaltyAndTierScaling(){
        assertEquals(0,Native950EquipmentSiphon.experience(3,80),0);
        assertEquals(9000,Native950EquipmentSiphon.experience(4,80),0);
        assertEquals(198000,Native950EquipmentSiphon.experience(9,80),0);
        assertEquals(540000,Native950EquipmentSiphon.experience(12,80),0);
        assertEquals(621000,Native950EquipmentSiphon.experience(20,90),0);
        assertEquals(459000,Native950EquipmentSiphon.experience(12,70),0);
        assertEquals(378000,Native950EquipmentSiphon.experience(12,60),0);
        assertEquals(0,Native950EquipmentSiphon.experience(12,0),0);
    }
    @Test public void siphonSavingHasExactLevelBoundaries(){
        assertTrue(Native950EquipmentSiphon.consumes(12,.99));
        assertTrue(Native950EquipmentSiphon.consumes(13,.4999));
        assertFalse(Native950EquipmentSiphon.consumes(13,.5));
        assertFalse(Native950EquipmentSiphon.consumes(15,.99));
        assertFalse(Native950EquipmentSiphon.consumes(16,0));
    }
    @Test public void namedPresetsRoundTripEverySlotAndModeWithoutAliasing(){
        Native950AbilityPresets.Entry[] rows=Native950AbilityPresets.decode(null);
        byte[] bar=Native950ActionBar.encode(new int[14],new int[14],1,8,7);
        rows[9]=new Native950AbilityPresets.Entry("Boss ranged",bar);bar[0]=99;
        Native950AbilityPresets.Entry[] restored=Native950AbilityPresets.decode(Native950AbilityPresets.encode(rows));
        assertEquals("Boss ranged",restored[9].name);assertNull(restored[0].bar);
        assertArrayEquals(new int[]{1,8,7},Native950ActionBar.decode(restored[9].bar)[2]);
    }
    @Test public void presetNamesRejectMarkupAndUnboundedInput(){
        assertTrue(Native950AbilityPresets.validName("Slayer Mage-1"));
        for(String s:new String[]{""," x","x ","<col=red>x","line\nbreak","abcdefghijklmnopqrstuvwxyz"})
            assertFalse(s,Native950AbilityPresets.validName(s));
    }
    @Test public void invalidPresetDataIsRejectedRatherThanErased(){
        byte[] data=Native950AbilityPresets.encode(Native950AbilityPresets.decode(null));
        for(byte[] bad:new byte[][]{new byte[]{2,10},Arrays.copyOf(data,data.length-1),Arrays.copyOf(data,data.length+1)}){
            try{Native950AbilityPresets.decode(bad);fail("Accepted corrupt preset payload");}catch(IllegalArgumentException expected){}
        }
    }
    @Test public void basicAndFullHelmetsHaveDifferentStyleCoverage(){
        assertTrue(Native950SlayerHelmet.supports(13263,0));
        assertFalse(Native950SlayerHelmet.supports(13263,1));
        assertFalse(Native950SlayerHelmet.supports(13277,0));
        for(int style=0;style<3;style++)assertTrue(Native950SlayerHelmet.supports(15492,style));
        assertFalse(Native950SlayerHelmet.supports(15492,3));
    }
    @Test public void helmetAccuracyCapsAndCrossesDamagePotentialFloor(){
        assertEquals(.5625,Native950SlayerHelmet.chance(.5,1.125),0);
        assertEquals(1,Native950SlayerHelmet.chance(.95,1.125),0);
        assertEquals(0,Native950MeleeFormulas.damagePotential(.009),0);
        assertTrue(Native950MeleeFormulas.damagePotential(Native950SlayerHelmet.chance(.009,1.125))>0);
    }
}
