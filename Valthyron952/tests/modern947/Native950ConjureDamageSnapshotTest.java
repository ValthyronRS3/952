package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

/** Ghost healing follows admitted damage before target caps, with positive target bonuses. */
public class Native950ConjureDamageSnapshotTest {
    @Test public void lethalOverkillReturnsFullPersonalDamageButCreditsOnlyRemovedHealth(){try(Encounter f=new Encounter()){
        f.target.setHitpoints(20);
        assertEquals(100,f.combat.conjureStrike(f.player,f.target,100));
        assertEquals(0,f.target.getHitpoints());assertEquals(20,f.credited);
    }}
    @Test public void hauntedAndVulnerabilityIncreaseTheHealingSnapshot(){try(Encounter f=new Encounter()){
        Native950NecromancyAbilityExpansion.haunt(f.player,f.target,1000);
        Native950TargetModifiers.apply(f.target,Native950TargetModifiers.HEX_VULNERABILITY,"vulnerability",Native950TargetModifiers.Stat.DAMAGE_TAKEN,1.1,60000);
        // Ability damage37193225:100*1.1 + stored10Haunted; the bonus is not amplified.
        assertEquals(120,f.combat.conjureStrike(f.player,f.target,100));
        assertEquals(9880,f.target.getHitpoints());
    }}
    @Test public void rejectedTargetDoesNotReturnHealingDamage(){try(Encounter f=new Encounter()){
        f.player.setActive(false);
        assertEquals(0,f.combat.conjureStrike(f.player,f.target,100));assertEquals(10000,f.target.getHitpoints());
    }}
    private static final class Encounter implements AutoCloseable {
        final EmbeddedChannel channel=new EmbeddedChannel();
        final Player player=Player.createNative950("conjure-snapshot",new WorldTile(3200,3200,0),channel);
        final NPC target=NPC.createNative950(12353,new WorldTile(3201,3200,0),1);
        final Native950MeleeCombat combat;int credited;
        Encounter(){
            player.setActive(true);player.setIndex(1);target.setIndex(1);Native950Abilities.attach(player);
            Native950MeleeCombat.Access access=new Native950MeleeCombat.Access(){
                public void activate(NPC n){}public boolean player(Player p){return p==player;}public boolean npc(NPC n){return n==target;}
                public boolean clear(WorldTile t){return true;}public boolean reach(Entity a,Entity b){return true;}
                public boolean approach(Player p,NPC n){return true;}public Iterable<Player> players(){return Collections.singleton(player);}
            };
            combat=new Native950MeleeCombat(Thread.currentThread(),access,new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int maximum){return maximum;}},
                p->new Native950MeleeCombat.Loadout(0,0,0,4,-1,-1),new Native950MeleeCombat.Rewards(){
                    public void hit(Player p,NPC n,int damage){}public void death(NPC n,Player p){}
                    public void kill(Player p,NPC n,int max,int damage,int style){credited+=damage;}
                });
            combat.attach(player);combat.register(target,new Native950NpcCombatProfile(12353,1,2,10000,8,8,0,5,3,63,-1,-1,-1,2,12));
            assertNull(combat.attack(player,target));
        }
        public void close(){Native950TargetModifiers.clear(target);combat.clear();Native950Abilities.close(player);channel.finishAndReleaseAll();}
    }
}
