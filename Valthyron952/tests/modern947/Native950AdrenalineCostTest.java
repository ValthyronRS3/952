package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.*;

public class Native950AdrenalineCostTest {
    @Test public void asylumSavesPercentagePointsAndSwappingRingsCannotResetItsCooldown(){
        EmbeddedChannel channel=new EmbeddedChannel();Random previous=Native950InventionCombatPerks.random;
        try{
            Player p=Player.createNative950("asylum-cost",new WorldTile(3217,3258,0),channel);p.setActive(true);Native950Abilities.attach(p);
            Native950InventionCombatPerks.random=new Random(){@Override public double nextDouble(){return 0;}};
            p.getEquipment().getItems().set(12,new Item(32525));Native950Abilities.setAdrenaline(p,600);
            Native950AbilityBook.Ability a=Native950AbilityBook.byName("Hurricane");
            assertEquals(250,Native950AbilityExpansion.cost(p,a));Native950AbilityExpansion.pay(p,a);
            assertEquals(500,Native950Abilities.adrenaline(p));assertEquals(50,Native950AdrenalineCost.remaining(p));
            p.getEquipment().getItems().set(12,new Item(44564));Native950AbilityExpansion.pay(p,a);
            assertEquals(250,Native950Abilities.adrenaline(p));assertEquals(50,Native950AdrenalineCost.remaining(p));
        }finally{Native950InventionCombatPerks.random=previous;channel.finishAndReleaseAll();}
    }
    @Test public void asylumDoesNotApplyTheRemovedSpecialAttackEffect(){
        EmbeddedChannel channel=new EmbeddedChannel();Random previous=Native950InventionCombatPerks.random;
        try{
            Player p=Player.createNative950("asylum-special",new WorldTile(3217,3258,0),channel);p.setActive(true);Native950Abilities.attach(p);
            p.getEquipment().getItems().set(12,new Item(32525));Native950InventionCombatPerks.random=new Random(){@Override public double nextDouble(){return 0;}};
            assertEquals(250,Native950AdrenalineCost.cost(p,Native950NecromancyWeaponSpecials.DEATH_GRASP,250));assertEquals(0,Native950AdrenalineCost.remaining(p));
        }finally{Native950InventionCombatPerks.random=previous;channel.finishAndReleaseAll();}
    }
}
