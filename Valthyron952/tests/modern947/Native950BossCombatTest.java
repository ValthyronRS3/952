package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Actual production before/after movement, admission and damage entry points with deterministic world access. */
public class Native950BossCombatTest {
    private Native950MeleeCombat combat;
    private Access access;
    private Player a,b;
    private NPC npc;
    private Native950BossFight fight;
    private Script script;
    private final List<EmbeddedChannel> channels=new ArrayList<EmbeddedChannel>();
    private int deaths,killXp;
    @Before public void setup() {
        access=new Access();combat=new Native950MeleeCombat(Thread.currentThread(),access,new Rolls(),p->new Native950MeleeCombat.Loadout(0,0,0,4,-1,-1),new Native950MeleeCombat.Rewards(){
            public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){deaths++;}public void kill(Player p,NPC n,int max,int d,int style){killXp+=d;}
        });
        a=player("boss-a",1,3217,3258);b=player("boss-b",2,3218,3257);npc=npc(1,3218,3258);script=new Script();
        fight=combat.attachEncounter(npc,profile(100),script,null);
    }
    @After public void cleanup(){combat.clear();for(EmbeddedChannel c:channels)c.finishAndReleaseAll();}
    private Player player(String name,int id,int x,int y){EmbeddedChannel c=new EmbeddedChannel();channels.add(c);Player p=Player.createNative950(name,new WorldTile(x,y,0),c);p.setIndex(id);p.setActive(true);access.ps.add(p);combat.attach(p);return p;}
    private NPC npc(int index,int x,int y){NPC n=NPC.createNative950(12353,new WorldTile(x,y,0),1);n.setIndex(index);access.ns.add(n);return n;}
    private static Native950NpcCombatProfile profile(int hp){return new Native950NpcCombatProfile(12353,1,2,hp,8,8,10,5,3,3,-1,-1,-1,2,12);}
    private void tick(){World.currentTime++;for(Player p:access.ps)p.resetMasks();for(NPC n:access.ns)n.resetMasks();combat.beforeMovement();combat.afterMovement();}
    @Test public void blockingFootprintFollowsIdentityAndNeverMutatesBaseCollision(){
        assertTrue(fight.setBlocksTiles(true));assertFalse(Native950BossBlocking.canStep(a,3217,3258,3218,3258));
        int[][] clip=new int[8][8];clip[4][4]=8;Native950BossBlocking.overlay(clip,0,3216,3256,3217,3258,1);
        assertEquals(com.rs.game.route.Flags.OBJ,clip[2][2]);assertEquals(8,clip[4][4]);
        npc.setLocation(new WorldTile(3220,3258,0));assertTrue(Native950BossBlocking.canStep(a,3217,3258,3218,3258));assertFalse(Native950BossBlocking.canStep(a,3219,3258,3220,3258));
        assertTrue(Native950BossBlocking.canStep(a,3220,3258,3221,3258));fight.setHidden(true);assertTrue(Native950BossBlocking.canStep(a,3219,3258,3220,3258));fight.setHidden(false);
        Native950BossCombat.detach(npc);assertTrue(Native950BossBlocking.canStep(a,3219,3258,3220,3258));
    }
    @Test public void provokeRequestIsConsumedOnce(){combat.attack(a,npc);combat.attack(b,npc);assertNull(combat.provoke(b,npc));assertTrue(fight.threat().provokeRequested(b));assertFalse(fight.threat().provokeRequested(b));}
    @Test public void twoPlayersAttackSameBossThroughOwnerAndStopIndependently(){
        assertEquals(1,script.attached);assertNull(combat.attack(a,npc));assertNull(combat.attack(b,npc));tick();
        assertEquals(80,npc.getHitpoints());assertEquals(2,fight.engaged().size());assertSame(npc,combat.engagedTarget(a));
        combat.stop(a);assertEquals(1,fight.engaged().size());assertSame(npc,combat.engagedTarget(b));assertEquals(0,script.resets);
        for(int i=0;i<4;i++)tick();assertEquals(70,npc.getHitpoints());combat.stop(b);assertEquals(1,script.resets);
    }
    @Test public void acceptedStatusNotifiesOnceAndDoesNotStopEncounterClock(){
        combat.attack(a,npc);npc.setStunDelay(0);npc.setFreezeDelay(0);
        assertTrue(Native950BossCombat.applyStatus(a,npc,Native950BossFight.StatusKind.STUN,5));assertEquals(1,script.applied);
        assertFalse(Native950BossCombat.applyStatus(a,npc,Native950BossFight.StatusKind.STUN,5));assertEquals(1,script.applied);
        tick();tick();assertEquals(2,script.ticks);assertSame(a,script.statusSource);assertEquals(5,script.statusTicks);
        npc.setStunDelay(0);assertTrue(Native950BossCombat.applyStatus(b,npc,Native950BossFight.StatusKind.STUN,2));assertEquals(2,script.applied);
        fight.setDefences(Native950BossDefences.builder().bindImmune(true).build());assertFalse(Native950BossCombat.applyStatus(a,npc,Native950BossFight.StatusKind.BIND,5));assertEquals(1,script.resisted);
    }
    @Test public void scriptedDisengagePreservesDamageAndHealthWithoutReset(){
        combat.attack(a,npc);combat.attack(b,npc);tick();int hp=npc.getHitpoints();int damage=npc.getReceivedDamage().get(a);
        fight.disengage();assertNull(combat.engagedTarget(a));assertNull(combat.engagedTarget(b));assertTrue(fight.engaged().isEmpty());assertNull(fight.target());assertEquals(hp,npc.getHitpoints());assertEquals(damage,(int)npc.getReceivedDamage().get(a));assertEquals(0,script.resets);
    }
    @Test public void lethalSurvivalMayRestoreMoreLifeThanRemainedWithoutInventingDamageCredit(){
        combat.attack(a,npc);npc.setHitpoints(1);script.survive=350;
        assertEquals(0,combat.abilityHit(a,npc,100,false));assertEquals(35,npc.getHitpoints());assertFalse(npc.isDead());assertEquals(0,deaths);assertFalse(npc.getReceivedDamage().containsKey(a));
        script.survive=50000;npc.setHitpoints(1);combat.abilityHit(a,npc,100,false);assertEquals(100,npc.getHitpoints());
    }
    @Test public void switchingBossPreservesOtherParticipantsAndOneAttackSlot(){
        NPC add=npc(2,3218,3258);Script addScript=new Script();Native950BossFight other=combat.attachEncounter(add,profile(100),addScript,null);
        assertNull(combat.attack(a,npc));assertNull(combat.attack(b,npc));assertNull(combat.attack(a,add));tick();
        assertEquals(90,npc.getHitpoints());assertEquals(90,add.getHitpoints());assertSame(add,combat.engagedTarget(a));assertEquals(1,fight.engaged().size());assertEquals(1,other.engaged().size());
    }
    @Test public void cancellationAndFailedApproachArePerPlayer(){
        combat.attack(a,npc);combat.attack(b,npc);access.cannotReach=a;access.routePossible=false;tick();
        assertEquals(90,npc.getHitpoints());assertNull(combat.engagedTarget(a));assertSame(npc,combat.engagedTarget(b));assertEquals(0,script.resets);
    }
    @Test public void areaAndConjureDamageAdmitSecondPlayerWithoutStealingNpcTarget(){
        combat.attack(a,npc);combat.attack(b,npc);fight.setTarget(a);
        assertEquals(7,combat.abilityHit(b,npc,7,false,Hit.HitLook.MAGIC_DAMAGE,2));assertSame(a,fight.target());
        combat.conjureStrike(b,npc,9);assertEquals(84,npc.getHitpoints());assertEquals(Native950BossFight.Kind.CONJURE,script.kind);assertEquals(3,script.style);assertSame(a,fight.target());
    }
    @Test public void untargetableAndInvulnerableKeepEveryTickCallbacksAndEngagement(){
        combat.attack(a,npc);fight.setUntargetable(true);tick();tick();assertEquals(100,npc.getHitpoints());assertEquals(2,script.moves);assertEquals(2,script.ticks);assertSame(npc,combat.engagedTarget(a));
        fight.setUntargetable(false);fight.setInvulnerable(true);tick();assertEquals(100,npc.getHitpoints());assertEquals(0,npc.getNextHits().get(0).getDamage());assertEquals(3,script.ticks);
    }
    @Test public void immunityCapsAbsorptionAndLethalInterceptionUseRealDamageChain(){
        combat.attack(a,npc);fight.setDefences(Native950BossDefences.builder().immune(2).hardCap(30).build());
        assertEquals(0,combat.abilityHit(a,npc,100,false,Hit.HitLook.MAGIC_DAMAGE,2));assertEquals(3,combat.abilityHit(a,npc,100,false));assertEquals(97,npc.getHitpoints());
        script.absorb=true;assertEquals(3,combat.abilityHit(a,npc,50,false));assertEquals(97,npc.getHitpoints());script.absorb=false;
        // Lethal is probed on every damaging hit so phase floors can clamp mid-fight; the hard-cap
        // hit above and this rescue both call it (immune/absorb do not).
        fight.setDefences(Native950BossDefences.NOTHING);script.survive=10;assertEquals(96,combat.abilityHit(a,npc,500,false));assertEquals(1,npc.getHitpoints());assertEquals(0,deaths);assertEquals(2,script.lethals);
        script.survive=0;assertEquals(1,combat.abilityHit(a,npc,500,false));assertEquals(1,script.died);assertEquals(1,deaths);assertNull(combat.engagedTarget(a));
    }
    @Test public void profileReplacementChangesMaxHpWithoutLosingPercentageOrRegenerating(){
        npc.setHitpoints(25);fight.setProfile(profile(200),true);assertEquals(200,npc.getMaxHitpoints());assertEquals(50,npc.getHitpoints());
        assertFalse(npc.restoreHitPoints());assertEquals(50,npc.getHitpoints());fight.setProfile(profile(300),false);assertEquals(300,npc.getHitpoints());
    }
    @Test public void moduleRespawnDoesNotResumeAttacksAndCallbacksContinueWhileDead(){
        fight.setRespawn(Native950BossFight.Respawn.MODULE);combat.attack(a,npc);combat.attack(b,npc);combat.abilityHit(a,npc,1000,false);assertEquals(1,script.died);
        for(int i=0;i<10;i++)tick();assertTrue(npc.isDead());assertFalse(npc.isNative950DeathVisible());assertTrue(script.ticks>=10);
        fight.respawn();assertEquals(100,npc.getHitpoints());assertEquals(1,script.respawned);assertNull(combat.engagedTarget(a));assertNull(combat.engagedTarget(b));
    }
    @Test public void bossRelocationRetainsAttackButOrdinaryTeleportLeaves(){
        combat.attack(a,npc);fight.relocate(a,new WorldTile(3216,3258,0),Native950BossFight.Relocate.TELEPORT);tick();assertSame(npc,combat.engagedTarget(a));assertEquals(0,script.left);
        a.setNextWorldTile(null);for(int i=0;i<3;i++)tick();a.setNextWorldTile(new WorldTile(3215,3258,0));tick();assertNull(combat.engagedTarget(a));assertEquals(1,script.left);
    }
    @Test public void callbacksThrowingDoNotCloseEitherNativeSession(){
        script.throwTick=true;combat.attack(a,npc);combat.attack(b,npc);for(int i=0;i<4;i++)tick();
        assertTrue(a.getRealChannel().isActive());assertTrue(b.getRealChannel().isActive());assertEquals(4,script.ticks);
    }
    @Test public void resetCanRegisterAnAddDuringSnapshotPass(){
        combat.attack(a,npc);script.spawnOnReset=true;a.setLocation(new WorldTile(3300,3300,0));tick();
        assertNotNull(script.add);assertTrue(combat.supports(script.add));assertEquals(1,script.resets);tick();assertTrue(a.getRealChannel().isActive());
    }
    @Test public void reentrantNpcDamageLandsAfterInitialPlayerHitWithoutRecursion(){
        NPC add=npc(2,3218,3258);Script second=new Script();combat.attachEncounter(add,profile(100),second,null);script.redirect=add;
        combat.attack(a,npc);tick();assertEquals(90,npc.getHitpoints());assertEquals(98,add.getHitpoints());assertEquals(Native950BossFight.Kind.NPC,second.kind);
    }
    @Test public void deathAndLogoutCallbacksReachEachParticipatingEncounter(){
        combat.attack(a,npc);combat.attack(b,npc);Native950BossCombat.playerDied(a);assertEquals(1,script.playerDeaths);assertSame(npc,combat.engagedTarget(b));
        Native950BossCombat.playerLogout(b);assertEquals(2,script.left);assertEquals(1,script.resets);
    }
    @Test public void reflectedLethalHitCreditsDefenderAndRewardsWithoutCombatXp(){
        npc.setHitpoints(1);assertEquals(1,Native950BossCombat.reflected(fight,a,10));
        assertEquals(Native950BossFight.Kind.REFLECTED,script.kind);assertEquals(1,deaths);assertEquals(0,killXp);
        assertSame(a,npc.getMostDamageReceivedSourcePlayer());assertEquals(1,script.died);
    }
    @Test public void npcLethalPreservesOnlyActualPlayerContributionCredit(){
        combat.abilityHit(a,npc,10,false);assertEquals(90,npc.getHitpoints());fight.damageNpc(npc,900,Hit.HitLook.REGULAR_DAMAGE);
        assertEquals(1,deaths);assertEquals(10,killXp);assertSame(a,script.credited);assertEquals(Native950BossFight.Kind.NPC,script.kind);
        NPC untouched=npc(9,3219,3258);Script empty=new Script();Native950BossFight untouchedFight=combat.attachEncounter(untouched,profile(100),empty,null);
        untouchedFight.damageNpc(untouched,1000,Hit.HitLook.REGULAR_DAMAGE);assertEquals(1,deaths);assertEquals(10,killXp);assertNull(empty.credited);
    }
    @Test public void revivalNotifiesAllEngagedFightsWithoutLeaving(){
        combat.attack(a,npc);Native950BossCombat.playerRevived(a);assertEquals(1,script.revives);assertEquals(0,script.playerDeaths);assertEquals(0,script.left);assertSame(npc,combat.engagedTarget(a));
    }
    @Test public void sourceLessHazardUsesRealPlayerDamageWithoutAnNpc(){
        int hp=a.getHitpoints();assertEquals(2,combat.bossPlayerHit(null,a,2,Hit.HitLook.REGULAR_DAMAGE,false));
        assertEquals(hp-2,a.getHitpoints());assertEquals(Native950BossHitDisplay.Kind.TYPELESS,Native950BossHitDisplay.kind(a.getNextHits().get(0)));
    }
    @Test public void battleTimelineRunsOnceAfterFightersAndWhileNoFightersRemain(){
        Native950BossBattle battle=Native950BossBattle.forTests(combat,null,Native950BossRandom.scripted(0));final List<String> events=new ArrayList<>();
        NPC first=npc(6,3219,3258),second=npc(7,3220,3258);Native950BossEncounter actor=new Native950BossEncounter(){public boolean wantsIdleTicks(Native950BossFight f){return true;}public boolean tick(Native950BossFight f){events.add("fighter");return false;}};
        combat.attachEncounter(first,profile(100),actor,battle);combat.attachEncounter(second,profile(100),actor,battle);
        battle.after(1,"after actors",b->events.add("timer"));tick();assertEquals(java.util.Arrays.asList("fighter","fighter","timer"),events);
        combat.detachEncounter(first);combat.detachEncounter(second);battle.after(1,"empty arena",b->events.add("empty"));tick();assertEquals("empty",events.get(3));assertEquals(4,events.size());
        battle.after(1,"cancelled on close",b->events.add("wrong"));battle.close();tick();assertEquals(4,events.size());
    }
    @Test public void namedSecondaryAbilityAndDotPreserveCombatMetadata(){
        Native950AbilityBook.Ability ultimate=null;for(Native950AbilityBook.Ability row:Native950AbilityBook.all())if(row.kind==Native950AbilityBook.ULTIMATE&&!row.targetless){ultimate=row;break;}
        assertNotNull(ultimate);combat.abilityHit(a,npc,2,false,Hit.HitLook.MELEE_DAMAGE,0,ultimate);
        assertEquals(ultimate.name,script.ability);assertEquals(Native950BossFight.Kind.ABILITY,script.kind);
        combat.abilityDotHit(a,npc,2,false,Hit.HitLook.MELEE_DAMAGE,0,ultimate);assertEquals(ultimate.name,script.ability);assertEquals(Native950BossFight.Kind.DOT,script.kind);
    }
    @Test public void targetEffectsSurviveProfileChangesButNotActualRespawn(){
        Native950TargetLife original=new Native950TargetLife(combat,npc);
        Native950BossCombat.setProfile(fight,profile(200),true);
        assertTrue("A phase profile change preserves the current target life",original.matches(combat));
        combat.attack(a,npc);combat.executionHit(a,npc,npc.getHitpoints());assertTrue(npc.isDead());
        fight.respawn();assertFalse(npc.isDead());
        assertFalse("Effects captured before death cannot reach the respawn",original.matches(combat));
        Native950TargetLife fresh=new Native950TargetLife(combat,npc);fight.respawn();
        assertTrue("A refused respawn of a living boss preserves fresh effects",fresh.matches(combat));
    }
    @Test public void cleanseCancelsBothAttackersBleedsOnlyOnThisNpc()throws Exception{
        Native950OffensiveAbilities.attach(a);Native950OffensiveAbilities.attach(b);
        Native950AbilityBook.Ability bleed=null;for(Native950AbilityBook.Ability row:Native950AbilityBook.all())if(row.effect==Native950AbilityBook.Effect.BLEED){bleed=row;break;}
        assertNotNull(bleed);NPC other=npc(4,3219,3259);combat.attachEncounter(other,profile(100),new Script(),null);
        Native950OffensiveAbilities.Bleed one=new Native950OffensiveAbilities.Bleed(a,bleed,npc,100,5,0,Hit.HitLook.MELEE_DAMAGE,3,0);
        Native950OffensiveAbilities.Bleed two=new Native950OffensiveAbilities.Bleed(b,bleed,npc,100,5,0,Hit.HitLook.MELEE_DAMAGE,3,0);
        Native950OffensiveAbilities.Bleed keep=new Native950OffensiveAbilities.Bleed(a,bleed,other,100,5,0,Hit.HitLook.MELEE_DAMAGE,3,0);
        bleedList(a).add(one);bleedList(a).add(keep);bleedList(b).add(two);fight.clearPlayerDots();
        assertEquals(0,one.hitsLeft);assertEquals(0,two.hitsLeft);assertEquals(3,keep.hitsLeft);
        Native950OffensiveAbilities.tickBleeds(a,npc,combat,new Rolls());Native950OffensiveAbilities.tickBleeds(b,npc,combat,new Rolls());assertEquals(100,npc.getHitpoints());
        combat.attack(a,other);Native950OffensiveAbilities.tickBleeds(a,other,combat,new Rolls());assertEquals(95,other.getHitpoints());
    }
    @Test public void cleanseFromInsideBleedCallbackIsIteratorSafe()throws Exception{
        Native950OffensiveAbilities.attach(a);Native950AbilityBook.Ability bleed=null;for(Native950AbilityBook.Ability row:Native950AbilityBook.all())if(row.effect==Native950AbilityBook.Effect.BLEED){bleed=row;break;}
        bleedList(a).add(new Native950OffensiveAbilities.Bleed(a,bleed,npc,100,5,0,Hit.HitLook.MELEE_DAMAGE,3,0));
        bleedList(a).add(new Native950OffensiveAbilities.Bleed(a,bleed,npc,100,5,0,Hit.HitLook.MELEE_DAMAGE,3,0));script.cleanse=true;combat.attack(a,npc);
        Native950OffensiveAbilities.tickBleeds(a,npc,combat,new Rolls());assertEquals(95,npc.getHitpoints());assertTrue(bleedList(a).isEmpty());
    }
    @SuppressWarnings("unchecked") private static List<Native950OffensiveAbilities.Bleed> bleedList(Player p)throws Exception{
        java.lang.reflect.Method method=Native950OffensiveAbilities.class.getDeclaredMethod("state",Player.class);method.setAccessible(true);Object state=method.invoke(null,p);
        java.lang.reflect.Field field=state.getClass().getDeclaredField("bleeds");field.setAccessible(true);return (List<Native950OffensiveAbilities.Bleed>)field.get(state);
    }
    private final class Script implements Native950BossEncounter {
        int applied,resisted,statusTicks,revives;Player statusSource,credited;
        public void statusApplied(Native950BossFight f,Player p,Native950BossFight.StatusKind k,int ticks){applied++;statusSource=p;statusTicks=ticks;}
        public void statusResisted(Native950BossFight f,Player p,Native950BossFight.StatusKind k){resisted++;}
        int attached,moves,ticks,resets,left,died,respawned,playerDeaths,lethals,survive;boolean absorb,throwTick,spawnOnReset,cleanse;String ability;NPC add,redirect;Native950BossFight.Kind kind;int style;
        public void attached(Native950BossFight f){attached++;}
        public boolean move(Native950BossFight f){moves++;return true;}
        public boolean tick(Native950BossFight f){ticks++;if(throwTick)throw new AssertionError("test tick");return false;}
        public void incoming(Native950BossFight f,Native950BossFight.Incoming h){kind=h.kind();style=h.style();ability=h.ability();if(cleanse)f.clearPlayerDots();if(absorb)h.absorb();if(redirect!=null)f.damageNpc(redirect,20,Hit.HitLook.REGULAR_DAMAGE);}
        public int lethal(Native950BossFight f,Native950BossFight.Incoming h){lethals++;return survive;}
        public void died(Native950BossFight f,Player p){died++;credited=p;}
        public void respawned(Native950BossFight f){respawned++;}
        public void playerDied(Native950BossFight f,Player p){playerDeaths++;}
        public void playerRevived(Native950BossFight f,Player p){revives++;}
        public void left(Native950BossFight f,Player p,Native950BossFight.Leave why){left++;}
        public void reset(Native950BossFight f){resets++;if(spawnOnReset){add=npc(3,3219,3258);combat.attachEncounter(add,profile(100),new Script(),null);}}
    }
    private static final class Rolls implements Native950MeleeCombat.Rolls {public boolean accurate(long a,long d){return true;}public int damage(int maximum){return maximum;}}
    private static final class Access implements Native950MeleeCombat.Access {
        final List<Player> ps=new ArrayList<Player>();final Set<NPC> ns=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());Player cannotReach;boolean routePossible=true;
        public void activate(NPC n){}public boolean player(Player p){return ps.contains(p);}public boolean npc(NPC n){return ns.contains(n);}public boolean clear(WorldTile t){return true;}
        public boolean reach(Entity a,Entity b){return a!=cannotReach&&a.getPlane()==b.getPlane();}public boolean approach(Player p,NPC n){return routePossible;}public boolean follow(NPC n,WorldTile t){return true;}public Iterable<Player> players(){return ps;}
    }
}
