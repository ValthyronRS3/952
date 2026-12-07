package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.Utils;
import java.util.*;

/** Boss effects reuse native resource owners; all duration arguments are boss ticks. */
final class Native950BossPlayer {
    enum AbilityClass { MOBILITY, DEFENSIVE, ALL }
    private static final Map<Player,long[]> LOCKS=new IdentityHashMap<>();
    private static final Map<Player,Long> PRAYER_LOCKS=new IdentityHashMap<>();
    private Native950BossPlayer() { }
    static void clear(Player p){LOCKS.remove(p);PRAYER_LOCKS.remove(p);}
    static void worldCleared(){LOCKS.clear();PRAYER_LOCKS.clear();}
    static void addAdrenaline(Player p,int tenths){if(p==null)return;if(tenths>0)Native950Abilities.gainAdrenaline(p,tenths);else Native950Abilities.setAdrenaline(p,(int)Math.max(0,(long)Native950Abilities.adrenaline(p)+tenths));}
    static void scaleAdrenaline(Player p,double f){if(!Double.isFinite(f)||f<0)throw new IllegalArgumentException("adrenaline factor");if(p!=null)Native950Abilities.setAdrenaline(p,(int)Math.min(1000,Math.floor(Native950Abilities.adrenaline(p)*f)));}
    static void drainAdrenaline(Player p,int tenths){if(tenths<0)throw new IllegalArgumentException("negative drain");addAdrenaline(p,-tenths);}
    static void drainSummoning(Player p,int points){drainSkill(p,Skills.SUMMONING,points);}
    static void disablePrayers(Player p,int ticks){if(p==null||ticks<=0)return;p.setPrayerDelay(ticks*600L);}
    // BOSSAUTH telos: protection-only variant (Player.setPrayerDelay closes EVERY prayer): closes the overhead protection prayers/deflect curses and blocks re-activating them for the ticks; used by Telos's stomp only
    static void disableProtectionPrayers(Player p,int ticks){if(p==null||ticks<=0)return;p.getTemporaryAttributtes().put("PrayerBlocked",ticks*600L+Utils.currentTimeMillis());p.getPrayer().closeProtectionPrayers();}
    /** All prayer and curse activations, independently of the protection-only prayer delay. */
    static void lockPrayers(Player p,int ticks){if(p==null||ticks<=0)return;p.getPrayer().closeAllPrayers();long until=Native950BossClock.now()+ticks;Long old=PRAYER_LOCKS.get(p);PRAYER_LOCKS.put(p,old==null?until:Math.max(old,until));}
    static int prayerLockRemaining(Player p){Long until=PRAYER_LOCKS.get(p);if(until==null)return 0;long remaining=until-Native950BossClock.now();if(remaining<=0){PRAYER_LOCKS.remove(p);return 0;}return (int)Math.min(Integer.MAX_VALUE,remaining);}
    static void drainRunEnergy(Player p,int percent){if(p!=null&&percent>0)p.setRunEnergy(Math.max(0,p.getRunEnergy()-percent));}
    static void drainPotionTimers(Player p,int ticks){
        if(p==null||ticks<=0)return;long now=Utils.currentTimeMillis(),delta=ticks*600L;
        p.addFireImmune(Math.max(0,p.getFireImmune()-now-delta));p.addSuperAntiFire(Math.max(0,p.getSuperAntiFire()-now-delta));
        p.setPoisonImmune(Math.max(now,p.getPoisonImmune()-delta));
        p.setOverloadDelay(Math.max(0,p.getOverloadDelay()-ticks));p.setPrayerRenewalDelay(Math.max(0,p.getPrayerRenewalDelay()-ticks));
    }
    static void resetPotionEffects(Player p){
        if(p==null)return;drainPotionTimers(p,Integer.MAX_VALUE);
        for(int skill=0;skill<Skills.SKILL_COUNT;skill++){int base=p.getSkills().getLevelForXp(skill);if(p.getSkills().getLevel(skill)>base)p.getSkills().set(skill,base);}
    }
    static void defensiveReset(Player p,int ticks){Native950Abilities.clearDefensiveEffects(p);lockAbilities(p,AbilityClass.DEFENSIVE,ticks);}
    static void lockAbilities(Player p,AbilityClass type,int ticks){
        if(p==null||type==null||ticks<=0)return;long[] locks=LOCKS.computeIfAbsent(p,ignored->new long[3]);locks[type.ordinal()]=Math.max(locks[type.ordinal()],Native950BossClock.now()+ticks);
    }
    static String abilityRefusal(Player p,AbilityClass type){String status=Native950BossStatus.abilityRefusal(p,type);if(status!=null)return status;long[] locks=LOCKS.get(p);long now=Native950BossClock.now();return locks!=null&&(locks[AbilityClass.ALL.ordinal()]>now||locks[type.ordinal()]>now)?"That ability is disabled by the encounter.":null;}
    static boolean protecting(Player p,int style){return Native950CombatPrayer.protecting(p,style);}
    static void clearDotsOn(NPC npc){if(npc!=null)Native950BossCombat.clearDots(npc);}
    static boolean inCombat(Player p){return p!=null&&Native950Abilities.inCombatStance(p);}
    static void drainSkill(Player p,int skill,int levels){if(p==null||levels<=0||skill<0||skill>=Skills.SKILL_COUNT)return;int floor=skill==Skills.SUMMONING?0:1;p.getSkills().set(skill,Math.max(floor,p.getSkills().getLevel(skill)-levels));}
    static void drainPrayer(Player p,int points){if(p!=null&&points>0)p.getPrayer().drainPrayer(points,true);}
}

