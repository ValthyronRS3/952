package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.Equipment;
import java.util.HashMap;
import org.junit.Test;
import static org.junit.Assert.*;

/** Cross-style matrix from current Wiki Hit chance revision37172355, independent of game caches. */
public final class Native950ArmourClassAuthenticityTest {
    private static ItemDefinitions armour(int classParam){
        ItemDefinitions item=ItemDefinitions.decodeStrict947(123456,new byte[]{13,0,0},null);
        item.clientScriptData=new HashMap<Integer,Object>();
        item.clientScriptData.put(2870,1000); // 100 armour rating, stored in tenths.
        if(classParam>0)item.clientScriptData.put(classParam,1);
        return item;
    }
    @Test public void fullAttackVersusArmourMatrixIncludesNecromancy(){
        int[] classes={1,2,3,4};int[] params={2821,2822,2823,8897};
        double[][] expected={{0,150,80,80},{80,0,150,80},{150,80,0,80},{150,150,150,0}};
        for(int a=0;a<4;a++)for(int d=0;d<4;d++)
            assertEquals("attack="+classes[a]+" armour="+classes[d],expected[a][d],
                    Native950MeleeGear.wrongClassPenalty(Equipment.SLOT_CHEST,armour(params[d]),classes[a]),0);
    }
    @Test public void hybridAndClasslessArmourNeverPenaliseAnyStyle(){
        for(int attack=1;attack<=4;attack++)for(int param:new int[]{0,2824})
            assertEquals(0,Native950MeleeGear.wrongClassPenalty(Equipment.SLOT_CHEST,armour(param),attack),0);
    }
    @Test public void onlySpecifiedEquipmentSlotsPenaliseAccuracy(){
        ItemDefinitions foreign=armour(8897);
        for(int slot:new int[]{Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_FEET,Equipment.SLOT_HANDS,Equipment.SLOT_SHIELD})
            assertEquals(80,Native950MeleeGear.wrongClassPenalty(slot,foreign,1),0);
        for(int slot:new int[]{Equipment.SLOT_CAPE,Equipment.SLOT_AMULET,Equipment.SLOT_RING,Equipment.SLOT_WEAPON,Equipment.SLOT_ARROWS})
            assertEquals(0,Native950MeleeGear.wrongClassPenalty(slot,foreign,1),0);
    }
}
