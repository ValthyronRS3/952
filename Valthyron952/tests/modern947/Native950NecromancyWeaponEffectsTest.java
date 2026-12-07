package com.rs.game.player.client;

import com.rs.game.item.Item;
import org.junit.Test;
import static org.junit.Assert.*;

public class Native950NecromancyWeaponEffectsTest {
    @Test public void deathGraspAndSoulCrushUseTheirDifferentStackScaling(){
        assertArrayEquals(new int[]{885,975},Native950NecromancyWeaponSpecials.window(Native950NecromancyWeaponSpecials.DEATH_GRASP,12));
        assertArrayEquals(new int[]{810,990},Native950NecromancyWeaponSpecials.window(Native950NecromancyWeaponSpecials.SOUL_CRUSH,5));
        assertArrayEquals(new int[]{135,165},Native950NecromancyWeaponSpecials.window(Native950NecromancyWeaponSpecials.SOUL_CRUSH,0));
    }
    @Test public void deathSparkEmpowersSixthBasicAndThenBuildsAgain(){
        Native950NecromancyWeaponEffects.State s=new Native950NecromancyWeaponEffects.State();
        for(int attack=1;attack<=12;attack++)assertEquals(attack%6==0?2:1,Native950NecromancyWeaponEffects.advanceBasic(s,48396),0);
        assertEquals(0,s.spark);
    }
    @Test public void soulReaveConsumesOnFifthCastAndKeepsAHitFlagForMirrors(){
        Native950NecromancyWeaponEffects.State s=new Native950NecromancyWeaponEffects.State();
        for(int attack=1;attack<=5;attack++){assertEquals(1,Native950NecromancyWeaponEffects.advanceBasic(s,52076),0);assertEquals(attack==5,s.reaving);}
        assertEquals(0,s.reave);Native950NecromancyWeaponEffects.advanceBasic(s,52076);assertFalse(s.reaving);assertEquals(1,s.reave);
    }
    @Test public void replacingWithAnotherIdenticalOmniGuardClearsSpark(){
        Native950NecromancyWeaponEffects.State s=new Native950NecromancyWeaponEffects.State();Item guard=new Item(55480);
        Native950NecromancyWeaponEffects.observe(s,guard,null,0);for(int i=0;i<4;i++)Native950NecromancyWeaponEffects.advanceBasic(s,48396);
        Native950NecromancyWeaponEffects.observe(s,guard,null,10);assertEquals(4,s.spark);
        Native950NecromancyWeaponEffects.observe(s,new Item(55480),null,10);assertEquals(0,s.spark);
    }
    @Test public void nexusRemovalInvalidatesSummonEvenWhenSameItemIsReequipped(){
        Native950NecromancyWeaponEffects.State s=new Native950NecromancyWeaponEffects.State();Item nexus=new Item(59360);
        Native950NecromancyWeaponEffects.observe(s,null,nexus,10);long spawn=s.nexusEpoch;
        Native950NecromancyWeaponEffects.observe(s,null,nexus,25);assertEquals(spawn,s.nexusEpoch);assertEquals(10,s.nexusSince);
        Native950NecromancyWeaponEffects.observe(s,null,null,25);Native950NecromancyWeaponEffects.observe(s,null,nexus,25);
        assertTrue(s.nexusEpoch>spawn);assertEquals(25,s.nexusSince);
    }
    @Test public void inPlaceIdentityAndQuantityChangesRestartNexusWarmup(){
        Native950NecromancyWeaponEffects.State s=new Native950NecromancyWeaponEffects.State();Item nexus=new Item(56143);
        Native950NecromancyWeaponEffects.observe(s,null,nexus,0);long first=s.nexusEpoch;
        nexus.setId(59360);Native950NecromancyWeaponEffects.observe(s,null,nexus,15);assertEquals(15,s.nexusSince);assertTrue(s.nexusEpoch>first);
        nexus.setAmount(2);Native950NecromancyWeaponEffects.observe(s,null,nexus,30);long invalid=s.nexusEpoch;assertEquals(30,s.nexusSince);
        nexus.setAmount(1);Native950NecromancyWeaponEffects.observe(s,null,nexus,45);assertEquals(45,s.nexusSince);assertTrue(s.nexusEpoch>invalid);
        Native950NecromancyWeaponEffects.observe(s,null,nexus,60);assertEquals(45,s.nexusSince);
    }
}
