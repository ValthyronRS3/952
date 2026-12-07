package com.rs.game.player.client;
import com.rs.cache.loaders.ItemDefinitions;
import java.util.HashMap;
import org.junit.Test;
import static org.junit.Assert.*;
public class Native950MagicAbilityEquipmentTest {
    private static ItemDefinitions item(int slot){ItemDefinitions d=ItemDefinitions.decodeStrict947(123456,new byte[]{13,(byte)slot,0},null);d.clientScriptData=new HashMap<Integer,Object>();return d;}
    @Test public void magicOffhandUsesCurrentWeaponClassAndAccuracyTier(){ItemDefinitions d=item(5);d.clientScriptData.put(2827,1);d.clientScriptData.put(3,1924);assertEquals(80,Native950AbilityLoadout.magicOffhandTier(d));d.clientScriptData.put(3,2458);assertEquals(90,Native950AbilityLoadout.magicOffhandTier(d));d.clientScriptData.put(23,85);assertEquals(85,Native950AbilityLoadout.magicOffhandTier(d));}
    @Test public void shieldsWrongClassAndNotesCannotAddOffhandWeaponDamage(){ItemDefinitions d=item(5);d.clientScriptData.put(3,1924);assertEquals(0,Native950AbilityLoadout.magicOffhandTier(d));d.clientScriptData.put(2827,1);d.certTemplateId=799;assertEquals(0,Native950AbilityLoadout.magicOffhandTier(d));d.certTemplateId=-1;d.equipSlot=3;assertEquals(0,Native950AbilityLoadout.magicOffhandTier(d));}
    @Test public void wornMagicBonusIs965AndExcludesWeaponContributions(){ItemDefinitions d=item(4);d.clientScriptData.put(965,300);d.clientScriptData.put(641,990);d.clientScriptData.put(643,990);assertEquals(30,Native950AbilityLoadout.magicWornBonus(4,d),0);assertEquals(0,Native950AbilityLoadout.magicWornBonus(3,d),0);d.equipSlot=5;assertEquals(30,Native950AbilityLoadout.magicWornBonus(5,d),0);d.clientScriptData.put(2827,1);assertEquals(0,Native950AbilityLoadout.magicWornBonus(5,d),0);}
    @Test public void higherTierOffhandIsNotCappedByLowerTierWand(){double correct=Native950OffensiveAbilities.baseDamage(99,50,90,false,30,99);double incorrectlyCapped=Native950OffensiveAbilities.baseDamage(99,50,90,false,30,50);assertEquals(192,correct-incorrectlyCapped,0);assertTrue(correct>Native950OffensiveAbilities.baseDamage(99,50,0,false,30,99));}
}
