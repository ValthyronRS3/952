package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.Hit;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class Native950MeleeWeaponSpecialsTest {
    @Test public void powerstabUsesPlayerFootprintSquareAndTwentyFiveTotalVictims(){try(Encounter f=new Encounter()){
        NPC large=f.add(3193,3200,0,6),corner=f.add(3202,3202,0,1),outside=f.add(3203,3200,0,1),otherPlane=f.add(3200,3200,1,1);
        Native950MeleeWeaponSpecials.afterStrike(f.p,f.n,f.strike(Native950MeleeWeaponSpecials.POWERSTAB,1,1),f.combat,f.rolls);
        assertEquals(9710,large.getHitpoints());assertEquals(9710,corner.getHitpoints());assertEquals(10000,outside.getHitpoints());assertEquals(10000,otherPlane.getHitpoints());assertEquals(10000,f.n.getHitpoints());
        assertEquals(1,large.getNextHits().size());assertEquals(1,corner.getNextHits().size());
        java.util.List<NPC> crowded=new java.util.ArrayList<>();for(int i=0;i<28;i++)crowded.add(f.add(3201,3200,0,1));
        large.setHitpoints(0);corner.setHitpoints(0);
        Native950MeleeWeaponSpecials.afterStrike(f.p,f.n,f.strike(Native950MeleeWeaponSpecials.POWERSTAB,1,1),f.combat,f.rolls);
        int count=0;for(NPC n:crowded)if(n.getHitpoints()<10000){count++;assertEquals(1,n.getNextHits().size());}assertEquals(24,count);
    }}
    @Test public void powerstabPreservesSingleCombatOwnershipAndAdmitsSharedMulticombat(){try(Encounter f=new Encounter()){
        EmbeddedChannel otherChannel=new EmbeddedChannel();Player other=Player.createNative950("powerstab-other",new WorldTile(f.p),otherChannel);other.setActive(true);
        try{
            NPC claimed=f.add(3201,3201,0,1);f.combat.fighters.get(claimed).target=other;
            Native950MeleeWeaponSpecials.afterStrike(f.p,f.n,f.strike(Native950MeleeWeaponSpecials.POWERSTAB,1,1),f.combat,f.rolls);assertEquals(10000,claimed.getHitpoints());
            f.p.setAtMultiArea(true);claimed.setAtMultiArea(true);
            Native950MeleeWeaponSpecials.afterStrike(f.p,f.n,f.strike(Native950MeleeWeaponSpecials.POWERSTAB,1,1),f.combat,f.rolls);assertEquals(10000,claimed.getHitpoints());
            other.setAtMultiArea(true);
            Native950MeleeWeaponSpecials.afterStrike(f.p,f.n,f.strike(Native950MeleeWeaponSpecials.POWERSTAB,1,1),f.combat,f.rolls);assertEquals(9710,claimed.getHitpoints());assertSame(other,f.combat.fighters.get(claimed).target);
        }finally{otherChannel.finishAndReleaseAll();}
    }}
    @Test public void rampageDrainsFiveCurrentStatsAndDoesNotStackVisibleStrengthBoosts(){try(Encounter f=new Encounter()){
        for(int skill:new int[]{com.rs.game.player.Skills.ATTACK,com.rs.game.player.Skills.RANGE,com.rs.game.player.Skills.MAGIC,com.rs.game.player.Skills.NECROMANCY})level(f.p,skill,50);
        level(f.p,com.rs.game.player.Skills.DEFENCE,99);f.p.getSkills().set(com.rs.game.player.Skills.DEFENCE,116);level(f.p,com.rs.game.player.Skills.STRENGTH,99);
        assertTrue(Native950MeleeWeaponSpecials.self(f.p,Native950MeleeWeaponSpecials.RAMPAGE));
        for(int skill:new int[]{com.rs.game.player.Skills.ATTACK,com.rs.game.player.Skills.RANGE,com.rs.game.player.Skills.MAGIC,com.rs.game.player.Skills.NECROMANCY})assertEquals(45,f.p.getSkills().getLevel(skill));
        assertEquals(105,f.p.getSkills().getLevel(com.rs.game.player.Skills.DEFENCE));assertEquals(116,f.p.getSkills().getLevel(com.rs.game.player.Skills.STRENGTH));
        Native950MeleeWeaponSpecials.self(f.p,Native950MeleeWeaponSpecials.RAMPAGE);assertEquals(116,f.p.getSkills().getLevel(com.rs.game.player.Skills.STRENGTH));
        f.p.getSkills().set(com.rs.game.player.Skills.STRENGTH,130);Native950MeleeWeaponSpecials.self(f.p,Native950MeleeWeaponSpecials.RAMPAGE);assertEquals(130,f.p.getSkills().getLevel(com.rs.game.player.Skills.STRENGTH));
    }}
    @Test public void rampageExpiresExactlyAtOneMinuteWithoutChangingVisibleBoostAgain(){try(Encounter f=new Encounter()){
        for(int skill:new int[]{com.rs.game.player.Skills.ATTACK,com.rs.game.player.Skills.DEFENCE,com.rs.game.player.Skills.RANGE,com.rs.game.player.Skills.MAGIC,com.rs.game.player.Skills.NECROMANCY})level(f.p,skill,1);
        level(f.p,com.rs.game.player.Skills.STRENGTH,99);Native950MeleeWeaponSpecials.self(f.p,Native950MeleeWeaponSpecials.RAMPAGE);
        assertEquals(100,Native950MeleeWeaponSpecials.rampageRemaining(f.p));assertEquals(.9,Native950MeleeWeaponSpecials.rampageHitChance(f.p),0);
        assertEquals(1.2,Native950MeleeWeaponSpecials.rampageDamage(f.p,Native950CombatStyles.MELEE,false),0);
        assertEquals(1,Native950MeleeWeaponSpecials.rampageDamage(f.p,Native950CombatStyles.MELEE,true),0);
        for(int style=1;style<=3;style++)assertEquals(1,Native950MeleeWeaponSpecials.rampageDamage(f.p,style,false),0);
        for(int i=0;i<99;i++)f.tick();assertEquals(1,Native950MeleeWeaponSpecials.rampageRemaining(f.p));f.tick();
        assertEquals(0,Native950MeleeWeaponSpecials.rampageRemaining(f.p));assertEquals(1,Native950MeleeWeaponSpecials.rampageHitChance(f.p),0);assertEquals(109,f.p.getSkills().getLevel(com.rs.game.player.Skills.STRENGTH));
        Native950MeleeWeaponSpecials.self(f.p,Native950MeleeWeaponSpecials.RAMPAGE);Native950MeleeWeaponSpecials.reset(f.p);assertEquals(0,Native950MeleeWeaponSpecials.rampageRemaining(f.p));
    }}
    private static void level(Player p,int skill,int value){p.getSkills().setXpWithoutRefresh(skill,com.rs.game.player.Skills.getXPForLevel(skill,value));p.getSkills().set(skill,value);}
    @Test public void cleaveAndHealingBladeAreSingleHitsAndUseCurrentWindows(){try(Encounter f=new Encounter()){
        for(Ability a:new Ability[]{Native950MeleeWeaponSpecials.DRACONIC_CLEAVE,Native950MeleeWeaponSpecials.HEALING_BLADE,Native950MeleeWeaponSpecials.DRACONIC_BLOW,Native950MeleeWeaponSpecials.ARMADYLS_JUDGEMENT}){
            Native950MeleeWeaponSpecials.afterStrike(f.p,f.n,f.strike(a,1,1),f.combat,f.rolls);f.tick();
            assertEquals(10000,f.n.getHitpoints());assertTrue(f.n.getNextHits().isEmpty());
        }
        assertArrayEquals(new int[]{275,315},Native950MeleeWeaponSpecials.window(Native950MeleeWeaponSpecials.DRACONIC_CLEAVE,0));
        assertArrayEquals(new int[]{185,215},Native950MeleeWeaponSpecials.window(Native950MeleeWeaponSpecials.HEALING_BLADE,0));
        assertArrayEquals(new int[]{240,280},Native950MeleeWeaponSpecials.window(Native950MeleeWeaponSpecials.DRACONIC_BLOW,0));
        assertArrayEquals(new int[]{400,480},Native950MeleeWeaponSpecials.window(Native950MeleeWeaponSpecials.ARMADYLS_JUDGEMENT,0));
        assertSame(Native950MeleeWeaponSpecials.HEALING_BLADE,Native950MeleeWeaponSpecials.byName("Healing Blade"));assertNull(Native950MeleeWeaponSpecials.byName(null));
    }}
    @Test public void healingBladeRestoresFromRawDamagePastHitCapAndOverkill(){try(Encounter f=new Encounter()){
        for(int skill:new int[]{com.rs.game.player.Skills.HITPOINTS,com.rs.game.player.Skills.PRAYER}){f.p.getSkills().setXpWithoutRefresh(skill,com.rs.game.player.Skills.getXPForLevel(skill,99));f.p.getSkills().set(skill,99);}
        f.p.setHitpoints(100);f.p.getPrayer().setPrayerpoints(0);
        Native950MeleeWeaponSpecials.afterPersonalHit(f.p,f.n,Native950MeleeWeaponSpecials.HEALING_BLADE,3200,1);
        assertEquals(990,f.p.getHitpoints());assertEquals(800,f.p.getPrayer().getPrayerpoints());
        f.p.setHitpoints(100);f.p.getPrayer().setPrayerpoints(0);
        Native950MeleeWeaponSpecials.afterPersonalHit(f.p,f.n,Native950MeleeWeaponSpecials.HEALING_BLADE,500,1);
        assertEquals(350,f.p.getHitpoints());assertEquals(125,f.p.getPrayer().getPrayerpoints());
        Native950MeleeWeaponSpecials.afterPersonalHit(f.p,f.n,Native950MeleeWeaponSpecials.HEALING_BLADE,3200,0);
        assertEquals(350,f.p.getHitpoints());assertEquals(125,f.p.getPrayer().getPrayerpoints());
    }}
    @Test public void daggerAccuracyMultipliesAndCapsRatherThanAddingPercentagePoints(){
        assertEquals(.575,Native950MeleeWeaponSpecials.chance(Native950MeleeWeaponSpecials.DRACONIC_PUNCTURE,.5),1e-12);
        assertEquals(1,Native950MeleeWeaponSpecials.chance(Native950MeleeWeaponSpecials.DRACONIC_PUNCTURE,.95),0);
        assertEquals(.5,Native950MeleeWeaponSpecials.chance(Native950MeleeWeaponSpecials.SLICE_AND_DICE,.5),0);
        assertEquals(.625,Native950MeleeWeaponSpecials.chance(Native950MeleeWeaponSpecials.DRACONIC_BLOW,.5),0);
        assertEquals(1,Native950MeleeWeaponSpecials.chance(Native950MeleeWeaponSpecials.DRACONIC_BLOW,.9),0);
    }
    @Test public void daggerSecondHitUsesCastDamageAndItsOwnCriticalRoll(){try(Encounter f=new Encounter()){
        Ability a=Native950MeleeWeaponSpecials.DRACONIC_PUNCTURE;
        Native950OffensiveAbilities.Strike st=f.strike(a,.5,2);st.critical=false;
        f.rolls.critical=0;
        Native950MeleeWeaponSpecials.afterStrike(f.p,f.n,st,f.combat,f.rolls);
        assertEquals(10000-241,f.n.getHitpoints()); //140%*2000LP*.575*1.5, then engine rounding
        assertTrue(f.n.getNextHits().get(0).isCriticalHit());
        assertFalse(Native950AbilityExpansion.channelling(f.p));
        assertFalse(Native950OffensiveAbilities.channelling(f.p));
    }}
    @Test public void clawFollowupsKeepCastBonusesAndAreNotAChannel(){try(Encounter f=new Encounter()){
        Ability a=Native950MeleeWeaponSpecials.SLICE_AND_DICE;
        Native950MeleeWeaponSpecials.afterStrike(f.p,f.n,f.strike(a,1,2),f.combat,f.rolls);
        assertEquals(9800,f.n.getHitpoints());assertEquals(1,f.n.getNextHits().size());
        assertFalse(Native950OffensiveAbilities.channelling(f.p));
        Native950MeleeWeaponSpecials.tick(f.p,f.combat,f.rolls);assertEquals(9800,f.n.getHitpoints());
        f.tick();assertEquals(9600,f.n.getHitpoints());assertEquals(3,f.n.getNextHits().size());
        Native950MeleeWeaponSpecials.tick(f.p,f.combat,f.rolls);assertEquals(9600,f.n.getHitpoints());
        f.tick();assertEquals(9600,f.n.getHitpoints());
    }}
    @Test public void resetOrTargetDeathCancelsOnlyRemainingClawHits(){for(boolean reset:new boolean[]{true,false})try(Encounter f=new Encounter()){
        Native950MeleeWeaponSpecials.afterStrike(f.p,f.n,f.strike(Native950MeleeWeaponSpecials.SLICE_AND_DICE,1,1),f.combat,f.rolls);
        if(reset)Native950MeleeWeaponSpecials.reset(f.p);else f.n.setHitpoints(0);
        int before=f.n.getHitpoints();f.tick();f.tick();assertEquals(before,f.n.getHitpoints());assertEquals(1,f.n.getNextHits().size());
    }}
    @Test public void laterClawHitsKeepIndependentCriticalFlags(){try(Encounter f=new Encounter()){
        f.rolls.critical=0;Native950MeleeWeaponSpecials.afterStrike(f.p,f.n,f.strike(Native950MeleeWeaponSpecials.SLICE_AND_DICE,1,1),f.combat,f.rolls);
        assertTrue(f.n.getNextHits().get(0).isCriticalHit());
        f.rolls.critical=1;f.tick();assertFalse(f.n.getNextHits().get(1).isCriticalHit());assertFalse(f.n.getNextHits().get(2).isCriticalHit());
        assertEquals(9750,f.n.getHitpoints());
    }}
    private static final class Rolls implements Native950MeleeCombat.Rolls {
        double critical=.5;int position;
        public boolean accurate(long a,long d){return true;}public int damage(int maximum){return maximum;}
        public double unit(){return position++%2==0?.5:critical;}public double round(){return 1;}
    }
    private static final class Encounter implements AutoCloseable {
        final EmbeddedChannel channel=new EmbeddedChannel();
        final Player p=Player.createNative950("melee-special-contract",new WorldTile(3200,3200,0),channel);
        final NPC n=NPC.createNative950(12353,new WorldTile(3201,3200,0),1);
        final java.util.Set<NPC> actors=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<NPC,Boolean>());
        final Rolls rolls=new Rolls();final Native950MeleeCombat combat;
        Encounter(){p.setActive(true);p.setIndex(1);n.setIndex(1);actors.add(n);Native950Abilities.attach(p);
            combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Access(){
                public void activate(NPC npc){}public boolean player(Player player){return player==p;}public boolean npc(NPC npc){return actors.contains(npc);}
                public boolean clear(WorldTile tile){return true;}public boolean reach(Entity a,Entity b){return true;}
                public boolean approach(Player player,NPC npc){return true;}public boolean follow(NPC npc,WorldTile tile){return true;}
                public Iterable<Player> players(){return Collections.singleton(p);}
            },rolls,player->new Native950MeleeCombat.Loadout(0,0,0,4,-1,-1),new Native950MeleeCombat.Rewards(){
                public void hit(Player player,NPC npc,int damage){}public void death(NPC npc,Player player){}public void kill(Player player,NPC npc,int max,int damage,int style){}
            });combat.attach(p);combat.register(n,new Native950NpcCombatProfile(12353,1,2,10000,8,8,0,5,3,63,-1,-1,-1,2,12));
        }
        Native950OffensiveAbilities.Strike strike(Ability a,double chance,double prayer){return new Native950OffensiveAbilities.Strike(a,0,-1,null,1000,chance,prayer,.1,99,null);}
        NPC add(int x,int y,int plane,int size){NPC extra=NPC.createNative950(12353,new WorldTile(x,y,plane),size);extra.setIndex(actors.size()+1);actors.add(extra);combat.register(extra,new Native950NpcCombatProfile(12353,size,2,10000,8,8,0,5,3,63,-1,-1,-1,2,12));return extra;}
        void tick(){Native950Abilities.tick(p);Native950MeleeWeaponSpecials.tick(p,combat,rolls);}
        public void close(){Native950EclipsedSoul.takeCriticals();combat.clear();Native950Abilities.close(p);channel.finishAndReleaseAll();}
    }
}
