package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import static org.junit.Assert.*;

/** Exercises the real Combust calculation against the current PvM damage-potential contract. */
public class Native950MagicDamagePotentialAuthenticityTest {
    private static final Native950MeleeCombat.Rolls ROLLS=new Native950MeleeCombat.Rolls(){
        public boolean accurate(long a,long d){return true;}
        public int damage(int maximum){return 0;}
        public double unit(){return .5;}
    };

    @Test public void combustScalesEverySnapshottedTickWithTargetDamagePotential(){
        EmbeddedChannel channel=new EmbeddedChannel();
        Player p=Player.createNative950("combust-potential",new WorldTile(3200,3200,0),channel);
        p.setActive(true);Native950Abilities.attach(p);
        try {
            Ability combust=Native950AbilityBook.byRow(Native950AbilityBook.MAGIC,5);
            assertNotNull(combust);
            assertEquals(30,damage(p,combust,1));
            assertEquals(15,damage(p,combust,.5));
            assertEquals(3,damage(p,combust,.1));
            assertEquals(0,damage(p,combust,.009));
            assertEquals(0,damage(p,combust,0));
            assertEquals(30,damage(p,combust,1.5));
        } finally {Native950Abilities.close(p);channel.finishAndReleaseAll();}
    }

    private static int damage(Player p,Ability combust,double chance){
        return Native950RangedMagicAbilityExpansion.primaryDamage(p,combust,null,1000,chance,1,0,99,ROLLS);
    }
}
