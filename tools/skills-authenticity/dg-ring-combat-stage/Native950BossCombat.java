package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Entity;
import com.rs.game.ForceMovement;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** World-thread encounter branch. NPC identity is never compared by its tile. */
final class Native950BossCombat {
    private static final Map<NPC, Entry> FIGHTS = new IdentityHashMap<NPC, Entry>();
    private static final List<Entry> ORDER = new ArrayList<Entry>();
    private static final ArrayDeque<Runnable> REENTRANT = new ArrayDeque<Runnable>();
    private static final Map<Player, Boolean> SWITCHING = new IdentityHashMap<Player, Boolean>();
    private static int damageCallbacks;
    private Native950BossCombat() { }
    static Native950MeleeCombat worldCombat() { return Native950World.getInstance().nativeCombat(); }
    static Native950MeleeCombat owner(Native950BossFight f) { Entry e=entry(f);return e==null?null:e.core; }
    static Native950BossFight fight(NPC npc) { Entry e=FIGHTS.get(npc);return e==null?null:e.f; }
    private static Entry entry(Native950BossFight f) { return f==null?null:FIGHTS.get(f.npc()); }
    private static List<Entry> entries(Native950MeleeCombat c) {
        List<Entry> out=new ArrayList<Entry>();for(Entry e:new ArrayList<Entry>(ORDER))if(e.core==c)out.add(e);return out;
    }
    static Native950BossFight attach(Native950MeleeCombat c,NPC npc,Native950NpcCombatProfile profile,Native950BossEncounter encounter,Native950BossBattle battle) {
        if(c==null||npc==null||profile==null||encounter==null)throw new IllegalArgumentException("Incomplete boss encounter");
        if(FIGHTS.containsKey(npc))throw new IllegalStateException("NPC already has an encounter");
        boolean scripted=encounter.allowsBlockedHome()&&Native950BossBattle.of(npc)==battle&&scriptedHome(battle,npc);
        c.register(npc,profile,scripted);Native950MeleeCombat.Fighter fighter=c.fighters.get(npc);
        if(fighter==null)throw new IllegalStateException("Boss footprint is not admitted to combat");
        npc.replaceNative950CombatProfile(profile);npc.setHitpoints(profile.hp);fighter.profile=profile;
        Native950BossFight f=new Native950BossFight(npc,profile,battle,encounter);
        fighter.fight=f;Entry e=new Entry(c,fighter,f);FIGHTS.put(npc,e);ORDER.add(e);npc.setNative950RegenerationSuppressed(true);
        if(battle!=null&&battle.key()!=null&&Native950BossProfiles.hasData(battle.key().key))f.setDefences(Native950BossProfiles.defences(battle.key().key,npc.getId()));
        invoke(e,"attached",()->{encounter.attached(f);return null;},null);return f;
    }
    private static boolean scriptedHome(Native950BossBattle battle,WorldTile tile){return battle!=null&&!battle.closed()&&battle.arena()!=null&&battle.arena().contains(tile)&&(battle.instance()==null||battle.instance().containsTile(tile));}
    static Native950BossFight adopt(Native950MeleeCombat c,NPC n,Native950NpcCombatProfile p,Native950BossEncounter script,Native950BossBattle b) { return attach(c,n,p,script,b); }
    static void detach(NPC n) {
        Entry e=FIGHTS.get(n);if(e==null)return;
        for(Player p:members(e))leave(e.f,p,Native950BossFight.Leave.DESPAWN);
        Native950BossDamage.cancelAll(e.f);Native950BossBlocking.set(n,false);FIGHTS.remove(n);ORDER.remove(e);
        e.core.fighters.remove(n);e.fighter.fight=null;n.setNative950RegenerationSuppressed(false);
    }
    static void clear(Native950MeleeCombat c) { for(Entry e:entries(c))detach(e.f.npc());REENTRANT.clear(); }
    static void worldCleared() { for(Entry e:new ArrayList<Entry>(ORDER))detach(e.f.npc());REENTRANT.clear(); }
    static boolean kill(Native950BossBattle b,NPC n,boolean animation) {
        Entry e=FIGHTS.get(n);if(e==null||e.f.battle()!=b)return false;
        n.setHitpoints(0);npcDied(e.core,e.fighter,null,false);if(!animation)e.fighter.hideAt=e.core.tick;return true;
    }
    static List<Player> engaged(Native950BossFight f) {
        Entry e=entry(f);if(e==null)return Collections.emptyList();List<Player> out=new ArrayList<Player>();
        for(Engagement g:e.people)if(g.attacking&&e.core.targets.get(g.p)==e.fighter)out.add(g.p);return out;
    }
    private static List<Player> members(Entry e) { List<Player> out=new ArrayList<Player>();for(Engagement g:e.people)out.add(g.p);return out; }
    private static Engagement engagement(Entry e,Player p,boolean create) {
        for(Engagement g:e.people)if(g.p==p)return g;
        if(!create||p==null||e.people.size()>=200)return null;
        Engagement g=new Engagement(p,e.f.now());e.people.add(g);e.activated=true;return g;
    }
    static boolean scriptedPlacement(NPC npc){Native950BossFight f=fight(npc);return f!=null&&f.encounter().allowsBlockedHome()&&Native950BossBattle.of(npc)==f.battle()&&scriptedHome(f.battle(),npc);}
    static boolean attacking(Native950BossFight f,Player p) {
        Entry e=entry(f);if(e==null)return false;Engagement g=engagement(e,p,false);
        return !Native950DefensiveAbilities.ceasing(p)&&g!=null&&g.attacking&&e.core.targets.get(p)==e.fighter&&!f.npc().isDead()&&!f.npc().hasFinished();
    }
    static void outOfSupplies(Native950BossFight f,Player p) { Entry e=entry(f);if(e!=null){Engagement g=engagement(e,p,false);if(g!=null)g.outOfSupplies=true;} }
    private static boolean inside(Entry e,Player p) {
        if(p==null||p.getPlane()!=e.f.npc().getPlane()||Native950MeleeCombat.distanceToFootprint(p,e.f.home(),e.f.profile().size)>64)return false;
        Native950BossAreas.Area a=invoke(e,"arena",()->e.f.encounter().arena(e.f),null);
        return a==null?Native950MeleeCombat.distanceToFootprint(p,e.f.home(),e.f.profile().size)<=16:a.contains(p);
    }
    private static boolean live(Entry e,Player p) {
        return p!=null&&p.isNative950()&&p.isActive()&&!p.isDead()&&!p.hasFinished()&&e.core.access.player(p)
                &&e.core.access.npc(e.f.npc())&&!e.f.npc().hasFinished()&&inside(e,p)&&Native950QuestNpcs.visible(p,e.f.npc());
    }
    static List<Player> eligible(Native950BossFight f) {
        Entry e=entry(f);if(e==null)return Collections.emptyList();List<Player> out=new ArrayList<Player>();
        for(Player p:e.core.access.players())if(live(e,p)&&!p.getAppearence().isHidden()&&!p.isNative950ForceMovementActive()&&!p.hasTeleported()&&p.getNextWorldTile()==null)out.add(p);
        out.sort((a,b)->Integer.compare(a.getIndex(),b.getIndex()));return out;
    }
    static boolean admits(Native950BossFight f,Player p) { Entry e=entry(f);return e!=null&&!f.untargetable()&&!e.dead&&live(e,p); }
    static boolean ready(Native950MeleeCombat c,Native950MeleeCombat.Fighter fighter,Player p) {
        Entry e=entry(fighter.fight);return e!=null&&admits(e.f,p)&&p.getNative950Combat()==c&&!p.isLocked()&&!p.isNative950ForceMovementActive()&&!p.hasTeleported()&&p.getNextWorldTile()==null&&refusal(e,p,false)==null;
    }
    private static String refusal(Entry e,Player p,boolean requested) {
        String s=Native950Dungeoneering.attackRefusal(p,e.f.npc());if(s==null)s=Native950Slayer.attackRefusal(p,e.f.npc());
        if(s==null)s=Native950WarriorsGuild.attackRefusal(p,e.f.npc());if(s==null)s=Native950ChargePack.combatRefusal(p);
        if(s==null)s=Native950QuestHooks.attackRefusal(p,e.f.npc());if(s==null)s=Native950BossHooks.attackRefusal(p,e.f.npc());
        if(s==null&&requested)s=invoke(e,"attackRequested",()->e.f.encounter().attackRequested(e.f,p),"The encounter is unavailable.");
        if(s==null)s=invoke(e,"attackRefusal",()->e.f.encounter().attackRefusal(e.f,p),"The encounter is unavailable.");return s;
    }
    static String attack(Native950MeleeCombat c,Native950MeleeCombat.Fighter fighter,Player p) {
        Entry e=entry(fighter.fight);
        if(e==null||!admits(e.f,p)||p.isLocked()||p.isNative950ForceMovementActive()||p.getNextWorldTile()!=null)return "You cannot attack that creature right now.";
        String refusal=refusal(e,p,true);if(refusal!=null)return refusal;
        if(!p.getControlerManager().canHit(e.f.npc())||!admits(e.f,p))return "That encounter is no longer available.";
        try {String cost=c.loadouts.get(p).costRefusal(p);if(cost!=null)return cost;}catch(IllegalArgumentException bad){return bad.getMessage();}
        if(!invoke(e,"multi",()->e.f.encounter().multi(),false)&&!e.people.isEmpty()&&e.people.get(0).p!=p)return "That creature is already fighting someone else.";
        Engagement g=engagement(e,p,true);if(g==null)return "That encounter is full.";
        if(c.targets.get(p)!=fighter){releaseSlot(c,p);p.getActionManager().forceStop();c.targets.put(p,fighter);Native950MeleeAbilityExpansion.targetChanged(p,fighter.npc);}
        g.attacking=true;g.outOfSupplies=false;g.approachTicks=0;fighter.npc.setNative950CombatEngaged(true);
        p.setRouteEvent(null);p.resetWalkSteps();p.setNextFaceEntity(fighter.npc);p.setAttackedBy(fighter.npc);fighter.npc.setAttackedBy(p);return null;
    }
    static String attackOrdinary(Native950MeleeCombat c,Player p,NPC npc) {
        Native950MeleeCombat.Fighter old=c.targets.get(p);Entry prior=old==null?null:entry(old.fight);
        Engagement g=prior==null?null:engagement(prior,p,false);boolean was=g!=null&&g.attacking;
        c.targets.remove(p);if(g!=null)g.attacking=false;SWITCHING.put(p,true);
        String refusal;
        try {refusal=c.attack(p,npc);}finally{SWITCHING.remove(p);}
        if(refusal!=null){c.targets.put(p,old);if(g!=null)g.attacking=was;}
        return refusal;
    }
    static void releaseSlot(Native950MeleeCombat c,Player p) {
        Native950MeleeCombat.Fighter old=c.targets.get(p);if(old==null)return;if(old.fight==null){SWITCHING.put(p,true);try{c.stop(p);}finally{SWITCHING.remove(p);}return;}
        Entry e=entry(old.fight);Engagement g=e==null?null:engagement(e,p,false);if(g!=null)g.attacking=false;
        c.targets.remove(p);Native950OffensiveAbilities.cancel(p);Native950MeleeAbilityExpansion.targetChanged(p,null);
    }
    static String provoke(Native950MeleeCombat c,Native950MeleeCombat.Fighter fighter,Player p) {
        Entry e=entry(fighter.fight);if(e==null||!ready(c,fighter,p))return "That creature cannot attack you right now.";
        String refusal=refusal(e,p,true);if(refusal!=null)return refusal;
        if(!invoke(e,"provokable",()->e.f.encounter().provokable(e.f,p),false))return "That creature cannot be provoked.";
        Engagement g=engagement(e,p,true);if(g==null)return "That encounter is full.";g.provoke=true;aggress(e.f,p);return null;
    }
    static void cancelAttack(Native950MeleeCombat c,Native950MeleeCombat.Fighter fighter,Player p) {
        Entry e=entry(fighter.fight);if(e==null)return;Engagement g=engagement(e,p,false);if(g!=null){g.attacking=false;g.approachTicks=0;}
        Native950MeleeAbilityExpansion.targetChanged(p,null);p.resetWalkSteps();p.setNextFaceEntity(null);
    }
    static void disengage(Native950BossFight f){Entry e=entry(f);if(e==null)return;e.activated=false;for(Player p:members(e))leave(f,p,Native950BossFight.Leave.LEASH);e.activated=false;f.setTarget(null);e.fighter.target=null;f.npc().resetWalkSteps();f.npc().setNextFaceEntity(null);f.npc().setNative950CombatEngaged(false);}
    static boolean stop(Native950MeleeCombat c,Player p,Native950BossFight.Leave why) {
        if(SWITCHING.containsKey(p))return false;
        boolean own=c.targets.get(p)!=null&&c.targets.get(p).fight!=null;for(Entry e:entries(c))if(engagement(e,p,false)!=null)leave(e.f,p,why);return own;
    }
    static void leave(Native950BossFight f,Player p,Native950BossFight.Leave why) {
        Entry e=entry(f);if(e==null||p==null)return;Engagement g=engagement(e,p,false);if(g==null)return;
        e.people.remove(g);if(why==Native950BossFight.Leave.DESPAWN&&e.dead)Native950BossDamage.cancelOnSourceDeath(f,p);else Native950BossDamage.cancel(f,p);
        if(e.core.targets.get(p)==e.fighter){e.core.targets.remove(p);Native950OffensiveAbilities.cancel(p);Native950MeleeAbilityExpansion.targetChanged(p,null);p.resetWalkSteps();p.setNextFaceEntity(null);p.setAttackedBy(null);}
        if(f.target()==p)f.setTarget(null);invoke(e,"left",()->{f.encounter().left(f,p,why);return null;},null);if(!e.dead)resetIfEmpty(e);
    }
    private static void resetIfEmpty(Entry e) {
        if(!e.activated||!e.people.isEmpty()||rostered(e))return;
        e.activated=false;e.f.setTarget(null);e.fighter.target=null;e.f.npc().resetWalkSteps();e.f.npc().setNextFaceEntity(null);e.f.npc().setNative950CombatEngaged(false);
        Native950BossDamage.cancelAll(e.f);e.fighter.creditedDamage.clear();e.f.npc().resetReceivedDamage();invoke(e,"reset",()->{e.f.encounter().reset(e.f);return null;},null);
        Native950BossBattle b=e.f.battle();if(b!=null){boolean other=false;for(Entry s:ORDER)if(s!=e&&s.f.battle()==b&&(!s.people.isEmpty()||rostered(s))){other=true;break;}if(!other)b.resetParticipants();}
    }
    private static boolean rostered(Entry e) {if(e.f.battle()==null)return false;for(Player p:e.f.battle().roster().members())if(live(e,p))return true;return false;}
    static void aggress(Native950BossFight f,Player p) {Entry e=entry(f);if(e==null||!admits(f,p))return;engagement(e,p,true);f.setTarget(p);e.fighter.target=p;f.npc().setNative950CombatEngaged(true);f.npc().setNextFaceEntity(p);}
    static Native950BossFight.Threat threat(Native950BossFight f) {
        return new Native950BossFight.Threat() {
            public int damageSince(Player p,long mark) {if(f.battle()==null)return 0;Integer n=f.battle().participantsSince(mark).get(p);return n==null?0:n;}
            public boolean provokeRequested(Player p) {Entry e=entry(f);Engagement g=e==null?null:engagement(e,p,false);if(g==null||!g.provoke)return false;g.provoke=false;return true;}
            public long aggressionTicks(Player p) {Entry e=entry(f);Engagement g=e==null?null:engagement(e,p,false);return g==null?0:g.aggressionTicks;}
        };
    }
    static boolean lineOfSight(Native950BossFight f,Player p,int range) {Entry e=entry(f);return e!=null&&p!=null&&e.core.access.npcRangedReach(f.npc(),p,range);}
    static void beforeMovement(Native950MeleeCombat c) {
        Native950BossBattle.beginPass();try {for(Entry e:entries(c))invoke(e,"movement pass",()->{move(e);return null;},null);}finally{Native950BossBattle.endPass();}
    }
    private static void move(Entry e) {
        Native950BossFight f=e.f;NPC npc=f.npc();Native950MeleeCombat c=e.core;if(!c.access.npc(npc)){detach(npc);return;}
        if(e.dead){if(c.tick>=e.fighter.hideAt){npc.setNative950DeathVisible(false);f.setHidden(true);}
            if(f.respawnPolicy()==Native950BossFight.Respawn.ENGINE&&c.tick>=e.fighter.respawnAt)respawn(f);
            else if(f.respawnPolicy()==Native950BossFight.Respawn.NEVER&&c.tick>=e.fighter.hideAt){retire(f);return;}}
        for(Player p:members(e)) {
            Engagement g=engagement(e,p,false);boolean moved=g!=null&&g.relocatingUntil>=c.tick;
            if(!live(e,p)){leave(f,p,p.isDead()?Native950BossFight.Leave.DEATH:!c.access.player(p)?Native950BossFight.Leave.LOGOUT:Native950BossFight.Leave.LEASH);continue;}
            if(!moved&&(p.hasTeleported()||p.getNextWorldTile()!=null)){leave(f,p,Native950BossFight.Leave.TELEPORT);continue;}}
        List<Player> eligible=eligible(f);Player current=f.target();if(current!=null&&!live(e,current))current=null;
        boolean aggressive=invoke(e,"aggressive",()->f.encounter().aggressive(f),false);
        if(!aggressive)eligible.removeIf(p->engagement(e,p,false)==null);
        if(!e.dead&&(current!=null||!e.people.isEmpty()||aggressive)) {final Player before=current;
            Player selected=invoke(e,"selectTarget",()->f.encounter().selectTarget(f,eligible,before,threat(f)),null);
            if(selected!=null&&live(e,selected)){engagement(e,selected,true);f.setTarget(selected);}else f.setTarget(null);}
        e.fighter.target=f.target();if(f.target()!=null){Engagement g=engagement(e,f.target(),true);if(g!=null)g.aggressionTicks++;if(f.battle()!=null)f.battle().recordAggressionTick(f.target());}
        boolean active=!e.people.isEmpty()||rostered(e)||e.dead||invoke(e,"wantsIdleTicks",()->f.encounter().wantsIdleTicks(f),false);
        boolean held=active&&invoke(e,"move",()->f.encounter().move(f),true);
        boolean engineFollow=false;
        if(!e.dead&&f.target()!=null&&!held){
            if(c.npcReach(e.fighter,f.target()))npc.resetWalkSteps();
            else if(!npc.isStunned()&&!npc.isFrozen()&&!f.untargetable()){c.access.follow(npc,f.target());engineFollow=true;}
        }
        for(Player p:members(e)) {
            if(!attacking(f,p)||f.untargetable()||p.isLocked()||p.isNative950ForceMovementActive())continue;Engagement g=engagement(e,p,false);
            try {Native950MeleeCombat.Loadout gear=c.loadouts.get(p);if(c.playerReach(p,npc,gear)){g.approachTicks=0;p.resetWalkSteps();}
                else if(++g.approachTicks>25||!c.access.approach(p,npc)){p.sendMessage("You cannot reach that creature.");c.cancelAttack(p);}}
            catch(IllegalArgumentException bad){p.sendMessage(bad.getMessage());c.cancelAttack(p);}}
        if(engineFollow&&attacking(f,f.target()))Native950CombatApproach.reserveContact(npc,f.target());
        resetIfEmpty(e);
    }
    static void afterMovement(Native950MeleeCombat c) {
        Native950BossBattle.beginPass();try {for(Entry e:entries(c))invoke(e,"damage pass",()->{step(e);return null;},null);drainReentrant();for(Native950BossBattle battle:Native950BossBattle.live())if(!battle.closed()&&battle.combatOwner()==c)battle.runCombatStep();drainReentrant();}finally{Native950BossBattle.endPass();}
        try{Native950BossHud.refreshAll();}catch(RuntimeException hud){Native950BossHooks.failed("Native950BossHud","refreshAll",hud);} // BOSSAV av-telos: boss HUD open/diff/close once per combat pass
    }
    private static void step(Entry e) {
        Native950BossFight f=e.f;Native950MeleeCombat c=e.core;NPC n=f.npc();if(entry(f)!=e)return;Native950BossDamage.tickPending(f);
        for(Player p:members(e)) {Engagement g=engagement(e,p,false);boolean moved=g!=null&&g.relocatingUntil>=c.tick;
            if(!live(e,p)||!moved&&(p.hasTeleported()||p.getNextWorldTile()!=null)){leave(f,p,Native950BossFight.Leave.LEASH);continue;}
            if(!e.dead&&!f.untargetable()&&attacking(f,p)&&c.available(p,n))c.bossPlayerSwing(e.fighter,p);}
        drainReentrant();boolean active=e.dead||!e.people.isEmpty()||rostered(e)||invoke(e,"wantsIdleTicks",()->f.encounter().wantsIdleTicks(f),false);
        boolean swing=active&&invoke(e,"tick",()->f.encounter().tick(f),false);Player target=f.target();e.fighter.target=target;
        if(!swing||e.dead||f.untargetable()||target==null||!live(e,target)||n.isStunned()||f.now()<f.nextAttackTick()||!c.npcReach(e.fighter,target))return;
        f.setNextAttack(f.profile().attackSpeed);n.setNextFaceEntity(target);if(f.profile().attackAnimation()>=0)n.setNextAnimation(new Animation(f.profile().attackAnimation()));
        if(f.profile().attackProjectile()>0)Native950Projectiles.emit(n,target,f.profile().attackProjectile());
        int damage=c.rolls.hits(Native950CombatUnits.npcHitChance(target,n,f.profile()))?Native950CombatUnits.engine(c.rolls.damage(Native950CombatUnits.npcMaxHitLifePoints(f.profile())),c.rolls.round()):0;
        c.scriptedNpcHit(n,target,damage,f.profile().damageType,true,Native950MeleeCombat.attackLook(f.profile().damageType),true);c.swings++;autoRetaliate(c,n,target);
    }
    /** Native ability status application with the existing no-refresh Entity rule and encounter callbacks. */
    static boolean applyStatus(Player source,NPC npc,Native950BossFight.StatusKind kind,int ticks) {
        if(npc==null||kind==null||ticks<=0||npc.isDead()||npc.hasFinished())return false;
        Entry e=FIGHTS.get(npc);boolean stun=kind==Native950BossFight.StatusKind.STUN;
        if(stun?npc.isStunImmune():npc.isFreezeImmune()) {
            if(e!=null)invoke(e,"statusResisted",()->{e.f.encounter().statusResisted(e.f,source,kind);return null;},null);
            return false;
        }
        if(stun?npc.isStunned():npc.isFrozen())return false;
        if(stun)npc.addStunDelay(ticks*600L,true);else npc.addFreezeDelay(ticks*600L,true);
        boolean applied=stun?npc.isStunned():npc.isFrozen();
        if(applied&&e!=null)invoke(e,"statusApplied",()->{e.f.encounter().statusApplied(e.f,source,kind,ticks);return null;},null);
        return applied;
    }
    static void autoRetaliate(Native950MeleeCombat c,NPC n,Player p) {
        Entry e=FIGHTS.get(n);if(e==null||!admits(e.f,p))return;Engagement g=engagement(e,p,true);if(g==null||g.attacking||g.outOfSupplies)return;
        Native950MeleeCombat.Fighter old=c.targets.get(p);if(old!=null&&(old.fight!=null?attacking(old.fight,p):old.attacking))return;
        if(p.getCombatDefinitions().isAutoRetaliate()&&!p.getActionManager().hasSkillWorking()&&!p.hasWalkSteps()&&p.getRouteEvent()==null&&!Native950QuestScene.active(p)) {
            releaseSlot(c,p);c.targets.put(p,e.fighter);g.attacking=true;Native950MeleeAbilityExpansion.targetChanged(p,n);}
    }
    private static void drainReentrant() {int count=0;while(!REENTRANT.isEmpty()&&count++<256)REENTRANT.removeFirst().run();if(!REENTRANT.isEmpty()){REENTRANT.clear();throw new IllegalStateException("Boss reentrant damage limit");}}
    static int ringDot(Native950MeleeCombat c,Player p,NPC n,int damage){return damageEncounter(c,p,n,damage,Hit.HitLook.MAGIC_DAMAGE,false,Native950CombatStyles.MAGIC,Native950BossFight.Kind.DOT,"Blazer");}
    static int primaryDamage(Native950MeleeCombat c,Native950MeleeCombat.Fighter f,Player p,int damage,Hit.HitLook look,int style,Native950AbilityBook.Ability ability) {
        boolean dot=ability!=null&&Native950MeleeCombat.dot(ability);Native950AbilityLoadout l=dot?null:c.abilityLoadout(p,f.npc);
        damage=Native950RangedMagicAbilityExpansion.outgoing(p,f.npc,style,l==null?0:l.base,damage,false,dot);damage=Native950NecromancyAbilityExpansion.haunted(p,f.npc,damage);
        if(!dot&&Native950SlayerHelmet.applies(p,f.npc.getId(),style))damage=Native950SlayerHelmet.damage(p,f.npc.getId(),style,damage,false,c.rolls.round());
        return damageEncounter(c,p,f.npc,damage,look,true,style,dot?Native950BossFight.Kind.DOT:ability==null?Native950BossFight.Kind.BASIC:Native950BossFight.Kind.ABILITY,ability==null?null:ability.name);
    }
    static int playerAttackRange(Player p,NPC n){Entry e=FIGHTS.get(n);return e==null?-1:invoke(e,"playerAttackRange",()->e.f.encounter().playerAttackRange(e.f,p),-1);}
    static boolean playerCombatStep(Native950BossFight f,Player p){Entry e=entry(f);return e!=null&&invoke(e,"playerCombatStep",()->f.encounter().playerCombatStep(f,p),true);}
    static int scriptedPlayerAuto(Native950BossFight f,Player p,int damage,int style){Entry e=entry(f);if(e==null||!admits(f,p)||!p.getControlerManager().canHit(f.npc()))return 0;int actual=damageEncounter(e.core,p,f.npc(),damage,Native950MeleeCombat.attackLook(style),true,style,Native950BossFight.Kind.BASIC,null);if(actual>0)e.fighter.credit(p,style,actual);if(f.npc().isDead())npcDied(e.core,e.fighter,p,true);return actual;}
    static void clearBleeds(NPC npc){Entry e=FIGHTS.get(npc);if(e==null)return;for(Player p:e.core.access.players()){Native950DgRingCombat.clearOn(p,npc);Native950OffensiveAbilities.clearBleedsOn(p,npc);Native950MeleeAbilityExpansion.clearDotsOn(p,npc);Native950RangedMagicAbilityExpansion.clearDotsOn(p,npc);Native950NecromancyAbilityExpansion.clearDotsOn(p,npc);}}
    static void clearDots(NPC npc){Entry e=FIGHTS.get(npc);if(e==null)return;for(Player p:e.core.access.players()){
        Native950DgRingCombat.clearOn(p,npc);Native950OffensiveAbilities.clearDotsOn(p,npc);Native950MeleeAbilityExpansion.clearDotsOn(p,npc);
        Native950RangedMagicAbilityExpansion.clearDotsOn(p,npc);Native950NecromancyAbilityExpansion.clearDotsOn(p,npc);
    }}
    static int abilityHit(Native950MeleeCombat c,Native950MeleeCombat.Fighter f,Player p,int damage,Hit.HitLook look,int style,boolean dot,boolean primary,String ability) {
        if(primary&&!attacking(f.fight,p))return 0;
        if(!admits(f.fight,p)||!p.getControlerManager().canHit(f.npc))return 0;
        Native950AbilityLoadout l=dot?null:c.abilityLoadout(p,f.npc);damage=Native950RangedMagicAbilityExpansion.outgoing(p,f.npc,style,l==null?0:l.base,damage,false,dot);damage=Native950NecromancyAbilityExpansion.haunted(p,f.npc,damage);
        int actual=damageEncounter(c,p,f.npc,damage,look,true,style,dot?Native950BossFight.Kind.DOT:Native950BossFight.Kind.ABILITY,ability);c.swings++;
        if(actual>0){f.credit(p,style,actual);Native950CombatPrayer.outgoing(p,f.npc,actual,style,f.npc.getHitpoints()+actual);}
        Native950NecromancyAbilityExpansion.onDamage(p,f.npc,actual,c);engagement(entry(f.fight),p,true);
        if(!dot)Native950DgRingCombat.onHit(p,f.npc,actual,style,c);
        if(!dot)Native950WeaponPoison.onHit(p,f.npc,actual,c); // SKILLS11P2 herblore: ability hits on a boss proc weapon poison
        if(f.npc.isDead())npcDied(c,f,p,true);return actual;
    }
    static void conjureStrike(Native950MeleeCombat c,Native950MeleeCombat.Fighter f,Player p,int damage) {
        if(!admits(f.fight,p)||!attacking(f.fight,p)||damage<=0||!p.getControlerManager().canHit(f.npc))return;
        int actual=damageEncounter(c,p,f.npc,Native950NecromancyAbilityExpansion.haunted(p,f.npc,damage),Hit.HitLook.MAGIC_DAMAGE,false,3,Native950BossFight.Kind.CONJURE,null);
        if(actual>0)f.credit(p,3,actual);Native950NecromancyAbilityExpansion.onDamage(p,f.npc,actual,c);if(f.npc.isDead())npcDied(c,f,p,true);
    }
    static boolean familiarReady(Native950MeleeCombat c,Native950MeleeCombat.Fighter f,Player p,NPC familiar) {
        return p!=null&&familiar!=null&&ready(c,f,p)&&(attacking(f.fight,p)||f.fight.target()==p)
                &&Native950Familiars.owner(familiar)==p&&Native950Familiars.activeNpc(p)==familiar&&!familiar.isDead()&&!familiar.hasFinished()&&!familiar.isStunned()&&World.containsNPC(familiar)
                &&familiar.getNextWorldTile()==null&&familiar.getPlane()==p.getPlane()&&Math.max(Math.abs(familiar.getX()-p.getX()),Math.abs(familiar.getY()-p.getY()))<=12;
    }
    static int familiarStrike(Native950MeleeCombat c,Native950MeleeCombat.Fighter f,Player p,NPC familiar,int damage,int style) {
        if(style<0||style>2||damage<0||!familiarReady(c,f,p,familiar)||!Native950FamiliarCombat.reach(familiar,f.npc,style))return 0;
        int actual=damageEncounter(c,familiar,f.npc,damage,Native950MeleeCombat.attackLook(style),false,style,Native950BossFight.Kind.FAMILIAR,null);c.swings++;
        if(actual>0)f.credit(p,style,actual);if(f.npc.isDead())npcDied(c,f,p,true);return actual;
    }
    static int damageEncounter(Native950MeleeCombat c,Entity source,NPC n,int requested,Hit.HitLook look,boolean direct) {
        int style=look==Hit.HitLook.MELEE_DAMAGE?0:look==Hit.HitLook.RANGE_DAMAGE?1:look==Hit.HitLook.MAGIC_DAMAGE?2:-1;
        Native950BossFight.Kind kind=look==Hit.HitLook.REFLECTED_DAMAGE?Native950BossFight.Kind.REFLECTED:source instanceof NPC?Native950BossFight.Kind.NPC:look==Hit.HitLook.REGULAR_DAMAGE?Native950BossFight.Kind.RETRIBUTION:Native950BossFight.Kind.BASIC;
        return damageEncounter(c,source,n,requested,look,direct,style,kind,null);
    }
    static int reflected(Native950BossFight f,Player defender,double lifePoints) {
        Entry e=entry(f);if(e==null||defender==null)return 0;
        int requested=Native950CombatUnits.engine(lifePoints,e.core.rolls.round());
        int actual=damageEncounter(e.core,defender,f.npc(),requested,Hit.HitLook.REFLECTED_DAMAGE,false,-1,Native950BossFight.Kind.REFLECTED,null);
        if(f.npc().isDead())npcDied(e.core,e.fighter,defender,true);
        return actual;
    }
    static int damageNpc(Native950BossFight source,NPC other,double lifePoints,Hit.HitLook look) {
        Entry e=FIGHTS.get(other);if(e==null||source==null||source.battle()!=e.f.battle())return 0;
        int damage=Native950CombatUnits.engine(lifePoints,e.core.rolls.round());int actual=damageEncounter(e.core,source.npc(),other,damage,look,false,-1,Native950BossFight.Kind.NPC,null);
        if(other.isDead())npcDied(e.core,e.fighter,null,true);return actual;
    }
    private static int damageEncounter(Native950MeleeCombat c,Entity source,NPC n,int requested,Hit.HitLook look,boolean direct,int style,Native950BossFight.Kind kind,String ability) {
        Entry e=FIGHTS.get(n);if(e==null||e.dead||n.isDead()||n.hasFinished()||e.f.untargetable())return 0;
        if(damageCallbacks>0){if(REENTRANT.size()>=256)throw new IllegalStateException("Boss reentrant damage limit");REENTRANT.add(()->{int actual=damageEncounter(c,source,n,requested,look,direct,style,kind,ability);if(source instanceof Player&&actual>0)e.fighter.credit((Player)source,style,actual);if(n.isDead())npcDied(c,e.fighter,source instanceof Player?(Player)source:null,source instanceof Player||kind==Native950BossFight.Kind.NPC);});return 0;}
        Player p=source instanceof Player?(Player)source:source instanceof NPC?Native950Familiars.owner((NPC)source):null;int damage=requested;
        if(source instanceof Player&&(kind==Native950BossFight.Kind.BASIC||kind==Native950BossFight.Kind.ABILITY||kind==Native950BossFight.Kind.DOT))
            damage=(int)Math.min(Integer.MAX_VALUE,Math.floor(damage*Native950DefensiveAbilities.revengeMultiplier(p)));
        if(p!=null){if(!Native950WarriorsGuild.allowsDamage(p,n,look)||!Native950ChargePack.combatUse(p))return 0;damage=Native950QuestHooks.damage(p,n,damage,look);damage=Native950GodMode.scaleOutgoing(p,damage);} // ;;god dmg: before defences/caps
        Native950BossFight f=e.f;Native950BossFight.Incoming hit=new Native950BossFight.Incoming(p,source instanceof NPC?(NPC)source:null,Math.max(0,damage)*10.0,look,style,kind,ability,false,p==null?-1:p.getEquipment().getWeaponId());
        hit.setLifePoints(f.invulnerable()?0:f.defences().beforeIncoming(hit));damageCallbacks++;
        try {invoke(e,"incoming",()->{f.encounter().incoming(f,hit);return null;},null);}finally{damageCallbacks--;}
        if(entry(f)!=e)return 0;double lp=f.invulnerable()?0:f.defences().afterIncoming(hit.lifePoints());
        int resolved=Native950CombatUnits.engine(lp,c.rolls.round());int before=n.getHitpoints();boolean rescued=false;int floor=f.defences().threshold()==0?0:(int)Math.ceil(n.getMaxHitpoints()*f.defences().threshold()/100.0);
        if(!hit.absorbed()&&resolved>=before&&floor==0){damageCallbacks++;try{final int survive=invoke(e,"lethal",()->f.encounter().lethal(f,hit),10);if(survive>0){floor=Math.min(n.getMaxHitpoints(),Math.max(1,(survive+9)/10));rescued=true;}}finally{damageCallbacks--;}before=n.getHitpoints();}
        int actual=hit.absorbed()?Math.min(before,resolved):Math.max(0,Math.min(resolved,before-floor));if(!hit.absorbed())n.setHitpoints(rescued?Math.max(floor,before-actual):before-actual);
        Hit splat=new Hit(source,actual,look,0);Native950BossHitDisplay.mark(splat,actual==0?Native950BossHitDisplay.Kind.BLOCKED:style==0?Native950BossHitDisplay.Kind.MELEE:style==1?Native950BossHitDisplay.Kind.RANGED:style==2?Native950BossHitDisplay.Kind.MAGIC:style==3?Native950BossHitDisplay.Kind.NECROMANCY:Native950BossHitDisplay.Kind.TYPELESS);
        n.getNextHits().add(splat);n.addHitBars();n.setAttackedBy(source);n.setAttackedByDelay(Utils.currentTimeMillis()+6000);if(source!=null)source.setAttackingDelay(Utils.currentTimeMillis());
        if(p!=null){Native950Abilities.combatMark(p);if(actual>0){n.addReceivedDamage(p,actual);Native950RuneMetrics.damage(p,actual);engagement(e,p,true);if(f.battle()!=null){f.battle().startClock();f.battle().recordDamage(p,actual*10);}if(direct)Native950InventionExperience.combat(p,n,f.profile().hp,actual,look);}}
        if(actual>0)c.hits++;return actual;
    }
    static void npcDied(Native950MeleeCombat c,Native950MeleeCombat.Fighter fighter,Player killer,boolean rewards) {
        Entry e=entry(fighter.fight);if(e==null||e.dead)return;e.dead=true;Native950BossFight f=e.f;NPC n=f.npc();f.setDying(true);
        Native950NecromancyAbilityExpansion.resetNpc(n);Native950BossDamage.cancelOnSourceDeath(f);
        if(f.battle()==null||!f.battle().practice()&&f.battle().addRewards(n.getId())!=Native950BossBattle.AddRewards.NONE)for(Map.Entry<Player,int[]> credit:fighter.creditedDamage.entrySet())for(int style=0;style<credit.getValue().length;style++)if(credit.getValue()[style]>0)c.rewards.kill(credit.getKey(),n,fighter.profile.hp,credit.getValue()[style],style);
        fighter.creditedDamage.clear();Player credited=rewards?n.getMostDamageReceivedSourcePlayer():null;
        damageCallbacks++;try{invoke(e,"died",()->{f.encounter().died(f,credited);return null;},null);}finally{damageCallbacks--;}
        for(Player p:members(e))leave(f,p,Native950BossFight.Leave.DESPAWN);
        f.setTarget(null);fighter.target=null;fighter.attacking=false;fighter.retaliating=false;n.resetWalkSteps();n.setNative950CombatEngaged(true);n.setNative950DeathVisible(true);
        if(fighter.profile.deathAnim>=0)n.setNextAnimation(new Animation(fighter.profile.deathAnim));
        fighter.hideAt=c.tick+Math.max(fighter.profile.deathTicks,fighter.profile.deathAnimationTicks);fighter.respawnAt=fighter.hideAt+fighter.profile.respawnTicks;c.kills++;
        if(credited!=null){Native950DefensiveAbilities.killed(credited);Native950InventionCombatPerks.onNpcDeath(credited,n);c.rewards.death(n,credited);} /* BIG8 invention: Ruthless/Looting/Scavenging */if(killer!=null)killer.sendMessage("You defeat the "+fighter.profile.name+".");
    }
    static void respawn(Native950BossFight f) {
        Entry e=entry(f);if(e==null||!e.dead||f.battle()!=null&&f.battle().session()!=null&&f.battle().session().expired()||!(f.encounter().allowsBlockedHome()&&scriptedHome(f.battle(),f.home()))&&!e.core.access.clear(f.home(),f.profile().size))return;
        Native950BossDamage.cancelAll(f);NPC n=f.npc();n.setHitpoints(f.profile().hp);n.resetReceivedHits();n.resetReceivedDamage();Native950BossRewards.respawned(n);n.setNextAnimation(new Animation(-1));n.setNative950DeathVisible(false);n.setNative950CombatEngaged(false);n.setNextWorldTile(f.home());
        e.dead=false;e.activated=false;f.setDying(false);f.setHidden(false);f.setTarget(null);e.fighter.hideAt=0;e.fighter.respawnAt=0;e.fighter.creditedDamage.clear();e.core.respawns++;
        if(f.battle()!=null&&f.battle().npcs().size()==1)f.battle().resetParticipants();invoke(e,"respawned",()->{f.encounter().respawned(f);return null;},null);
    }
    static void retire(Native950BossFight f) {if(f.battle()!=null)f.battle().remove(f.npc());else detach(f.npc());}
    static void setProfile(Native950BossFight f,Native950NpcCombatProfile profile,boolean keepPercent) {
        Entry e=entry(f);if(e==null||profile==null)throw new IllegalArgumentException("Missing fight/profile");
        int old=f.npc().getMaxHitpoints(),hp=f.npc().getHitpoints();f.npc().replaceNative950CombatProfile(profile);e.fighter.profile=profile;f.replaceProfile(profile);
        f.npc().setHitpoints(keepPercent?Math.min(profile.hp,Math.max(hp>0?1:0,(int)((long)hp*profile.hp/Math.max(1,old)))):profile.hp);
    }
    static void transform(Native950BossFight f,int id,boolean keepLifePoints) {
        if(f.battle()==null)throw new IllegalStateException("Transformation needs a boss identity");
        Native950NpcCombatProfile profile=Native950BossProfiles.profile(f.battle().key().key,id);
        if(profile.size!=f.profile().size){Entry e=entry(f);if(e==null||!scriptedHome(f.battle(),f.npc())||!e.core.access.clear(f.npc(),profile.size))throw new IllegalArgumentException("Resized boss footprint is obstructed or outside its battle");f.npc().resetWalkSteps();}
        Native950BossPresentation.transform(f.npc(),id,f.battle());if(f.npc().getId()!=id)throw new IllegalStateException("Boss presentation refused transformation "+id);
        int previousLife=f.npc().getHitpoints();setProfile(f,profile,false);if(keepLifePoints)f.npc().setHitpoints(Math.min(profile.hp,previousLife));f.setDefences(Native950BossProfiles.defences(f.battle().key().key,id));
    }
    static void teleport(Native950BossFight f,WorldTile tile) {Entry e=entry(f);if(e==null||tile==null||!e.core.access.clear(tile,f.profile().size))throw new IllegalArgumentException("Blocked boss destination");f.npc().resetWalkSteps();f.npc().setNextWorldTile(new WorldTile(tile));}
    static void teleportScripted(Native950BossFight f,WorldTile tile) {
        Entry e=entry(f);Native950BossBattle b=f==null?null:f.battle();
        if(e==null||tile==null||b==null||b.closed()||b.arena()==null||!b.arena().contains(tile)||b.instance()!=null&&!b.instance().containsTile(tile))throw new IllegalArgumentException("Scripted boss destination lies outside its live arena");
        f.npc().resetWalkSteps();f.npc().setNextWorldTile(new WorldTile(tile));
    }
    static void setRun(Native950BossFight f,boolean running) {f.npc().setRun(running);}
    static boolean setBlocksTiles(Native950BossFight f,boolean on) {Entry e=entry(f);if(e==null||f.npc().hasFinished())return false;Native950BossBlocking.set(f.npc(),on);return true;}
    static void relocate(Native950BossFight f,Player p,WorldTile to,Native950BossFight.Relocate how) {
        Entry e=entry(f);if(e==null||p==null||to==null||how==null||!e.core.access.clear(to))throw new IllegalArgumentException("Invalid boss relocation");
        Engagement g=engagement(e,p,true);if(g==null)return;g.relocatingUntil=e.core.tick+2;p.resetWalkSteps();p.setRouteEvent(null);
        if(how==Native950BossFight.Relocate.TELEPORT)p.setNextWorldTile(new WorldTile(to));else {g.relocatingUntil=e.core.tick+32;p.addWalkSteps(to.getX(),to.getY(),32,true);}
    }
    static void knockback(Native950BossFight f,Player p,WorldTile to,int ticks) {
        if(ticks<1)throw new IllegalArgumentException("knockback ticks must be positive");Entry e=entry(f);if(e==null||p==null||to==null||!e.core.access.clear(to))return;
        Engagement g=engagement(e,p,true);if(g==null)return;g.relocatingUntil=e.core.tick+ticks+1;p.resetWalkSteps();p.setRouteEvent(null);
        int dx=to.getX()-p.getX(),dy=to.getY()-p.getY();int direction=Math.abs(dx)>Math.abs(dy)?dx>0?ForceMovement.EAST:ForceMovement.WEST:dy>0?ForceMovement.NORTH:ForceMovement.SOUTH;
        p.setNextForceMovement(new ForceMovement(new WorldTile(to),ticks,direction));
    }
    static void playerRevived(Player p) {for(Entry e:new ArrayList<Entry>(ORDER))if(engagement(e,p,false)!=null||e.f.battle()!=null&&e.f.battle().roster().contains(p))invoke(e,"playerRevived",()->{e.f.encounter().playerRevived(e.f,p);return null;},null);}
    static void playerDied(Player p) {notifyLeave(p,Native950BossFight.Leave.DEATH,true);}
    static void playerLogout(Player p) {notifyLeave(p,Native950BossFight.Leave.LOGOUT,false);}
    private static void notifyLeave(Player p,Native950BossFight.Leave why,boolean died) {
        for(Entry e:new ArrayList<Entry>(ORDER))if(engagement(e,p,false)!=null||e.f.battle()!=null&&e.f.battle().roster().contains(p)) {
            if(died)invoke(e,"playerDied",()->{e.f.encounter().playerDied(e.f,p);return null;},null);if(e.f.battle()!=null)e.f.battle().roster().release(p);
            if(engagement(e,p,false)==null){Native950BossDamage.cancel(e.f,p);invoke(e,"left",()->{e.f.encounter().left(e.f,p,why);return null;},null);}else leave(e.f,p,why);
        }
    }
    private static <T>T invoke(Entry e,String name,Supplier<T> call,T fallback) {
        try {T result=call.get();if(e.f.battle()!=null)e.f.battle().callbackSucceeded();return result;}
        catch(Throwable failure){if(!Native950BossBattle.isolated(failure))throw failure;
            if(e.f.battle()!=null)e.f.battle().callbackFailed(e.f.encounter(),name,failure);else Native950BossHooks.failed(e.f.encounter(),name,failure);return fallback;}
    }
    private static final class Entry {
        final Native950MeleeCombat core;final Native950MeleeCombat.Fighter fighter;final Native950BossFight f;final List<Engagement> people=new ArrayList<Engagement>();boolean dead,activated;
        Entry(Native950MeleeCombat c,Native950MeleeCombat.Fighter fighter,Native950BossFight f){core=c;this.fighter=fighter;this.f=f;}
    }
    private static final class Engagement {
        final Player p;final long since;boolean attacking,outOfSupplies,provoke;int approachTicks;long aggressionTicks,relocatingUntil=-1;
        Engagement(Player p,long since){this.p=p;this.since=since;}
    }
}
