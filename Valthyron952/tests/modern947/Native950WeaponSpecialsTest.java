package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import static org.junit.Assert.*;

/** Current Wiki Ring of vigour: special discounts differ from flat ultimate retention. */
public class Native950WeaponSpecialsTest {
    @Test public void vigourDiscountsSpecialsButLeavesUltimateAdmissionUnchanged(){
        EmbeddedChannel channel=new EmbeddedChannel();try{
            Player p=Player.createNative950("vigour-cost",new WorldTile(3217,3258,0),channel);
            p.setActive(true);Native950Abilities.attach(p);
            Native950AbilityBook.Ability special=Native950NecromancyWeaponSpecials.DEATH_GRASP;
            assertEquals(250,Native950WeaponSpecials.cost(p,special,250));
            p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(19669));
            assertEquals(225,Native950WeaponSpecials.cost(p,special,250));
            assertEquals(270,Native950WeaponSpecials.cost(p,special,300));
            Native950AbilityBook.Ability ultimate=Native950AbilityBook.byName("Overpower");
            assertEquals(600,Native950WeaponSpecials.cost(p,ultimate,600));
            Native950Abilities.setAdrenaline(p,400);Native950WeaponSpecials.afterAbility(p,ultimate);
            assertEquals(500,Native950Abilities.adrenaline(p));
            Native950WeaponSpecials.afterAbility(p,special);assertEquals(500,Native950Abilities.adrenaline(p));
        }finally{channel.finishAndReleaseAll();}
    }
    @Test public void permanentVigourDoesNotStackWithTheRing(){
        EmbeddedChannel channel=new EmbeddedChannel();try{
            Player p=Player.createNative950("vigour-passive",new WorldTile(3217,3258,0),channel);
            p.setActive(true);Native950Abilities.attach(p);Native950AbilityUnlocks.grant(p,"ring_of_vigour");
            assertEquals(450,Native950WeaponSpecials.cost(p,Native950NecromancyWeaponSpecials.DEATH_GRASP,500));
            p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(19669));
            assertEquals(450,Native950WeaponSpecials.cost(p,Native950NecromancyWeaponSpecials.DEATH_GRASP,500));
            Native950Abilities.setAdrenaline(p,0);Native950WeaponSpecials.afterAbility(p,Native950AbilityBook.byName("Overpower"));
            assertEquals(100,Native950Abilities.adrenaline(p));
        }finally{channel.finishAndReleaseAll();}
    }
}
