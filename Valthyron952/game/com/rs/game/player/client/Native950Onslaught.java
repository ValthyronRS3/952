package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import io.netty.channel.Channel;

/** Onslaught37167706:26 attacks, each2ticks, per-hit adrenaline or increasing health payment. */
public final class Native950Onslaught {
    private static final Object KEY=new Object();
    private static final Object PULSE=new Object();
    private Native950Onslaught() { }
    private static final class State {
        final Channel owner;final Native950MeleeCombat combat;final NPC target;final Ability ability;
        final Native950MeleeCombat.Loadout gear;final Native950AbilityLoadout loadout;
        final Item main,off;final int animation;final int x,y,plane;
        long next;int hits,personal=-1;boolean resolving,primaryDied;NPC pulseTarget;
        State(Player p,Native950MeleeCombat c,NPC n,Ability a,Native950MeleeCombat.Loadout g,Native950AbilityLoadout l,int animation){
            owner=p.getRealChannel();combat=c;target=n;ability=a;gear=g;loadout=l;this.animation=animation;
            main=p.getEquipment().getItem(Equipment.SLOT_WEAPON);off=offhandWeapon(p);
            x=p.getX();y=p.getY();plane=p.getPlane();next=Native950Abilities.clock(p);
        }
    }
    private static State state(Player p){Object s=p==null?null:p.getTemporaryAttributtes().get(KEY);return s instanceof State?(State)s:null;}
    public static boolean active(Player p){State s=state(p);return s!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&s.owner==p.getRealChannel()&&s.owner.isActive();}
    static int hits(Player p){State s=state(p);return s==null?0:s.hits;}
    static int remaining(Player p){State s=state(p);return active(p)?(int)Math.max(0,s.next+Math.max(0,25-s.hits)*2-Native950Abilities.clock(p)):0;}
    /** Explicit per-pulse context; unrelated/reentrant hits cannot overwrite the payment snapshot. */
    static void personalDamage(Player p,NPC target,int engineDamage){Object pulse=p==null?null:p.getTemporaryAttributtes().get(PULSE);State s=pulse instanceof State?(State)pulse:state(p);if(s!=null&&s.resolving&&s.pulseTarget==target)s.personal=Math.max(0,Math.min(3000,engineDamage));}
    /** Only the admitted primary's death permits its already-resolved splash volley to finish. */
    static void targetDied(Player p,NPC target){Object pulse=p==null?null:p.getTemporaryAttributtes().get(PULSE);if(pulse instanceof State){State s=(State)pulse;if(s.resolving&&s.target==target)s.primaryDied=true;}}
    private static Item offhandWeapon(Player p){Item i=p.getEquipment().getItem(Equipment.SLOT_SHIELD);return i!=null&&!Native950CacheItems.definition(i.getId()).isShield()?i:null;}
    public static void cancel(Player p){if(p!=null&&p.getTemporaryAttributtes().remove(KEY)!=null)Native950ChannelBar.endIfLabel(p,"Onslaught",Native950ChannelBar.CANCELLED);}
    static String refusal(Player p){
        if(!Native950AbilityUnlocks.has(p,"onslaught"))return "Read an Onslaught or Mazcab ability codex to unlock Onslaught.";
        if(Native950Abilities.adrenaline(p)<1000)return "You need 100% adrenaline to use Onslaught.";
        Native950MeleeCombat c=p.getNative950Combat();NPC n=c==null?null:c.engagedTarget(p);
        if(n==null||n.isDead()||!c.available(p,n)||!c.abilityReach(p,n)||!c.spellTargetable(p,n,16)||!p.getControlerManager().canHit(n))return "Select a living target in weapon range first.";
        try{Native950MeleeCombat.Loadout g=c.loadouts.get(p);return Native950UtilityAbilities.sacrificeLoadout(p,g,n)==null?"Your equipment cannot use Onslaught.":g.costRefusal(p);}
        catch(IllegalArgumentException invalid){return invalid.getMessage();}
    }
    static boolean start(Player p,Ability a){
        String denied=refusal(p);if(denied!=null){p.sendMessage(denied);return false;}
        Native950MeleeCombat c=p.getNative950Combat();NPC n=c.engagedTarget(p);Native950MeleeCombat.Loadout gear;
        try{gear=c.loadouts.get(p);}catch(IllegalArgumentException invalid){return false;}
        Native950AbilityLoadout l=Native950UtilityAbilities.sacrificeLoadout(p,gear,n);if(l==null)return false;
        verify();if(!c.canCommitTargetEffect(p,n,gear))return false;
        if(!Native950DefensiveAbilities.payStrike(p,c,n,gear)){p.sendMessage("You cannot supply the ammunition or runes for Onslaught.");return false;}
        if(!c.commitTargetEffect(p,n,gear))return false;
        Native950OffensiveAbilities.cancel(p);
        if(Native950Ingenuity.consume(p))l=l.withIngenuity();
        State s=new State(p,c,n,a,gear,l,Native950OffensiveAbilities.animation(a,l.animationKey));
        p.getTemporaryAttributtes().put(KEY,s);Native950Abilities.startGlobal(p);Native950Abilities.combatMark(p);
        Native950ChannelBar.start(p,a,a.struct,50);pulse(p,s);return true;
    }
    static void tick(Player p){
        State s=state(p);if(s==null)return;
        if(!active(p)||p.isStunned()||p.hasTeleported()||p.getNextWorldTile()!=null||p.getX()!=s.x||p.getY()!=s.y||p.getPlane()!=s.plane
                ||p.getEquipment().getItem(Equipment.SLOT_WEAPON)!=s.main||offhandWeapon(p)!=s.off
                ||p.getNative950Combat()!=s.combat||s.target.isDead()||s.target.hasFinished()||s.combat.selectedTarget(p)!=s.target
                ||!s.combat.available(p,s.target)||!s.combat.spellTargetable(p,s.target,16)||!s.combat.abilityReach(p,s.target,s.gear)||!p.getControlerManager().canHit(s.target)){
            cancel(p);return;
        }
        if(Native950Abilities.clock(p)>=s.next)pulse(p,s);
    }
    private static void pulse(Player p,State s){
        int index=s.hits;Native950MeleeCombat c=s.combat;
        if(index==0){if(s.animation>0)p.setNextAnimation(new Animation(s.animation));Native950AbilityPresentation.cast(p,s.ability,s.target,s.animation);}
        else Native950AbilityPresentation.projectile(p,s.ability,s.target,s.animation);
        // Chinchompa(weapon)37124831: primary plus at most nine other targets.
        java.util.List<NPC> targets=s.gear.ranged!=null&&s.gear.ranged.main.family==Native950RangedFormulas.FAMILY_CHINCHOMPA
                ?c.chainTargets(p,s.target,9,1):java.util.Collections.singletonList(s.target);
        p.getTemporaryAttributtes().put(PULSE,s);
        try{for(NPC n:targets){if(p.isDead()||!p.isActive()||p.hasFinished()||s.owner!=p.getRealChannel()||!s.owner.isActive()||p.getNative950Combat()!=s.combat
                ||p.hasTeleported()||p.getNextWorldTile()!=null||p.getX()!=s.x||p.getY()!=s.y||p.getPlane()!=s.plane||state(p)!=s&&!s.primaryDied)break;if(!n.isDead()&&!n.hasFinished())hit(p,s,n,index);}}
        finally{p.getTemporaryAttributtes().remove(PULSE);}
        Native950ChannelBar.pulse(p);s.hits++;s.next=Native950Abilities.clock(p)+2;
        if(state(p)==s&&(s.hits>=26||p.isDead()||s.target.isDead()||s.target.hasFinished())){
            p.getTemporaryAttributtes().remove(KEY);Native950ChannelBar.end(p,s.hits>=26?Native950ChannelBar.COMPLETE:Native950ChannelBar.INTERRUPTED);
        }
    }
    private static void hit(Player p,State s,NPC target,int index){
        Native950AbilityLoadout l=s.loadout;Native950MeleeCombat c=s.combat;
        Native950EclipsedSoul.takeCriticals();
        double bonus=Native950Hexes.criticalDamageBonus(target,l.style)+Native950RangedMagicAbilityExpansion.criticalDamageBonus(p,l.style)+Native950CombatRings.criticalDamage(p,target);
        // Precise and Berserk/Sunshine/Death's Swiftness explicitly do not affect this ability.
        double raw=Native950OffensiveAbilities.hitLifePoints(l.base,c.hitChance(p,target,l),c.rolls.unit(),c.rolls.unit(),Native950OffensiveAbilities.basicCritChance(p,l.style,target),l.critLevel,
                100+18*index,120+22*index,1,l.prayer,bonus,0);
        int criticals=Native950EclipsedSoul.takeCriticals(),energy=Native950Abilities.adrenaline(p);
        int damage=Native950CombatUnits.engine(raw,c.rolls.round());
        s.personal=-1;s.resolving=true;s.pulseTarget=target;int actual;
        try{actual=c.abilityHit(p,target,damage,false,l.look(),l.style,s.ability,criticals>0,l.spell,target==s.target);}
        finally{s.resolving=false;}
        Native950AbilityPresentation.impact(p,s.ability,target,s.animation);
        // A valid pre-target hit pays even when a target modifier makes actual damage zero.
        // Misses still advance the ramp. No ultimate refunds, Relentless or Asylum discount apply.
        // Positive modern-LP damage can round to zero engine HP; it is still an admitted hit.
        if(raw>0&&s.personal>=0){
            Native950Abilities.setAdrenaline(p,Math.max(0,energy-250));
            if(actual>0&&criticals>0){
                Native950EclipsedSoul.criticalStrike(p);
                // The current Wiki marks the recoil-phase critical-adrenaline rule as uncited.
                if(energy>=250)Native950RangedMagicAbilityExpansion.critical(p,l.style,criticals);
            }
            if(energy<250)c.onslaughtSelfHit(p,Native950CombatUnits.engine(recoil(s.personal*10.0,index+1),c.rolls.round()));
        }
    }
    static double recoil(double cappedPersonalLifePoints,int hitNumber){return Math.max(0,cappedPersonalLifePoints)*.25+Math.max(0,hitNumber-10)*1000.0;}
    static void verify(){Native950QuestPinFile.verify("/native950/onslaught-mechanics-950.properties");}
}
