package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import static org.junit.Assert.*;

/** Cacheless native players still receive their intrinsic reduction; gear requires real cache evidence. */
public class Native950TankArmourTest {
    @Test public void emptyNativeEquipmentKeepsBaseDefenceAndTypelessExemption() {
        EmbeddedChannel channel=new EmbeddedChannel();
        try {
            Player p=Player.createNative950("tank-base-test",new WorldTile(3217,3258,0),channel);
            assertEquals(0,Native950TankArmour.tankReduction(p),0);
            assertEquals(0,Native950TankArmour.shieldReduction(p),0);
            for(int style=0;style<4;style++)assertEquals(.999,Native950TankArmour.primaryMultiplier(p,style),1e-12);
            p.getSkills().setXp(Skills.DEFENCE,Skills.getXPForLevel(Skills.DEFENCE,99));
            p.getSkills().set(Skills.DEFENCE,120);
            assertEquals(.901,Native950TankArmour.primaryMultiplier(p,0),1e-12);
            assertEquals(1,Native950TankArmour.primaryMultiplier(p,-1),0);
            assertEquals(1,Native950TankArmour.primaryMultiplier(null,0),0);
        } finally {channel.finishAndReleaseAll();}
    }
}
