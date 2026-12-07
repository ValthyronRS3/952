package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import static org.junit.Assert.*;

public final class Native950CombatRingsTest {
    @Test public void reaverHasFivePointsCriticalAndMultiplicativeChance(){try(Fixture f=new Fixture("reaver")){
        f.ring(Native950CombatRings.REAVER);assertEquals(.05,Native950CombatRings.criticalChance(f.p,null),0);assertEquals(.475,.5*Native950CombatRings.hitChanceMultiplier(f.p),1e-12);assertEquals(0,Native950CombatRings.criticalDamage(f.p,f.n),0);
        f.ring(51471);assertEquals(0,Native950CombatRings.criticalChance(f.p,f.n),0);assertEquals(1,Native950CombatRings.hitChanceMultiplier(f.p),0);
    }}
    @Test public void championRequiresLiveDistinctBleedsAndHasExactWarmup(){try(Fixture f=new Fixture("champion")){
        f.ring(Native950CombatRings.CHAMPION);Native950AbilityUnlocks.grant(f.p,"enchantment_of_heroism");assertEquals(0,Native950CombatRings.criticalChance(f.p,f.n),0);
        f.bleed(Native950MeleeAbilityExpansion.SLAUGHTER);f.bleed(Native950MeleeAbilityExpansion.SLAUGHTER);f.bleed(Native950MeleeAbilityExpansion.MASSACRE);
        assertEquals(2,Native950MeleeAbilityExpansion.uniqueMeleeBleeds(f.n));assertEquals(.03,Native950CombatRings.criticalChance(f.p,f.n),0);assertEquals(0,Native950CombatRings.criticalDamage(f.p,f.n),0);
        for(int i=0;i<14;i++)Native950Abilities.tick(f.p);assertEquals(.03,Native950CombatRings.criticalChance(f.p,f.n),0);
        Native950Abilities.tick(f.p);assertEquals(.04,Native950CombatRings.criticalChance(f.p,f.n),0);assertEquals(.03,Native950CombatRings.criticalDamage(f.p,f.n),0);
        f.ring(-1);f.ring(Native950CombatRings.CHAMPION);assertEquals(.03,Native950CombatRings.criticalChance(f.p,f.n),0);assertEquals(0,Native950CombatRings.criticalDamage(f.p,f.n),0);
        Native950MeleeAbilityExpansion.clearDotsOn(f.p,f.n);assertEquals(0,Native950CombatRings.criticalChance(f.p,f.n),0);
    }}
    @Test public void anotherCasterBleedsTheTargetWithoutDuplicatesAndResetRemovesOnlyTheirEffects(){try(Fixture a=new Fixture("ring-a");Fixture b=new Fixture("ring-b")){
        a.ring(Native950CombatRings.CHAMPION);b.bleedOn(a.n,Native950MeleeAbilityExpansion.SLAUGHTER);a.bleed(Native950MeleeAbilityExpansion.SLAUGHTER);b.bleedOn(a.n,Native950MeleeAbilityExpansion.MASSACRE);
        assertEquals(2,Native950MeleeAbilityExpansion.uniqueMeleeBleeds(a.n));assertEquals(.03,Native950CombatRings.criticalChance(a.p,a.n),0);assertEquals(0,Native950CombatRings.criticalChance(a.p,b.n),0);
        Native950MeleeAbilityExpansion.reset(b.p);assertEquals(1,Native950MeleeAbilityExpansion.uniqueMeleeBleeds(a.n));a.n.setHitpoints(0);assertEquals(0,Native950MeleeAbilityExpansion.uniqueMeleeBleeds(a.n));
    }}
    @Test public void necromancyDamageOverTimeDoesNotCountAsABleed(){try(Fixture f=new Fixture("ring-bloat")){
        f.ring(Native950CombatRings.CHAMPION);Native950NecromancyAbilityExpansion.afterStrike(f.p,f.n,new Native950OffensiveAbilities.Strike(Native950NecromancyAbilityExpansion.ability(10),100,-1,null,1000,1,1,0,99,null),100,null,null);
        assertEquals(0,Native950MeleeAbilityExpansion.uniqueMeleeBleeds(f.n));assertEquals(0,Native950CombatRings.criticalChance(f.p,f.n),0);
    }}
    @Test public void quantityAndInPlaceIdentityChangesCannotReuseAChargedRing(){try(Fixture f=new Fixture("ring-identity")){
        f.ring(Native950CombatRings.CHAMPION);f.bleed(Native950MeleeAbilityExpansion.MASSACRE);Native950AbilityUnlocks.grant(f.p,"enchantment_of_heroism");for(int i=0;i<15;i++)Native950Abilities.tick(f.p);
        assertEquals(.04,Native950CombatRings.criticalChance(f.p,f.n),0);Item ring=f.p.getEquipment().getItem(12);ring.setId(Native950CombatRings.REAVER);assertEquals(.05,Native950CombatRings.criticalChance(f.p,f.n),0);ring.setId(Native950CombatRings.CHAMPION);assertEquals(.03,Native950CombatRings.criticalChance(f.p,f.n),0);
        ring.setAmount(2);assertEquals(0,Native950CombatRings.criticalChance(f.p,f.n),0);ring.setId(Native950CombatRings.REAVER);assertEquals(1,Native950CombatRings.hitChanceMultiplier(f.p),0);ring.setAmount(1);assertEquals(.95,Native950CombatRings.hitChanceMultiplier(f.p),0);
    }}
    private static final class Fixture implements AutoCloseable {
        final EmbeddedChannel channel=new EmbeddedChannel();final Player p;final NPC n=NPC.createNative950(1,new WorldTile(3201,3200,0),1);
        final Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread());
        Fixture(String name){p=Player.createNative950(name,new WorldTile(3200,3200,0),channel);p.setActive(true);p.setHitpoints(990);p.setNative950Combat(combat);n.setHitpoints(10000);Native950Abilities.attach(p);}
        void ring(int id){p.getEquipment().getItems().set(12,id<0?null:new Item(id));Native950CombatRings.tick(p);}
        void bleed(Ability a){bleedOn(n,a);}
        void bleedOn(NPC target,Ability a){
            // A scheduled effect belongs to a registered target life, even in this ring-only fixture.
            if(!combat.fighters.containsKey(target))combat.fighters.put(target,new Native950MeleeCombat.Fighter(target,new Native950NpcCombatProfile(1,1,2,10000,1,1,1,4,3,3,-1,-1,-1,2,12)));
            Native950MeleeAbilityExpansion.afterStrike(p,target,new Native950OffensiveAbilities.Strike(a,0,-1,null,1000,1,1,0,99,null),0,combat,null);
        }
        public void close(){Native950MeleeAbilityExpansion.reset(p);Native950CombatRings.reset(p);Native950Abilities.close(p);combat.fighters.clear();p.setNative950Combat(null);channel.finishAndReleaseAll();}
    }
}
