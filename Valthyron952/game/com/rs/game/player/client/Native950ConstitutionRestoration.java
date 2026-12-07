package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.player.Player;
import io.netty.channel.Channel;

/** Transfigure37076180: actual damage taken, selective action lock, then capped healing.
 * The tooltip incorrectly promises damage immunity; the live mechanic grants none.
 */
public final class Native950ConstitutionRestoration {
    private static final Object KEY=new Object();
    private static final String LOCK="constitution-transfigure";
    private static final int IMMUNITY_BUFF=35749;
    private Native950ConstitutionRestoration(){}
    private static final class State {
        final Channel owner;long until,immuneUntil,damage;
        State(Player p){owner=p.getRealChannel();}
    }
    private static State state(Player p){Object s=p==null?null:p.getTemporaryAttributtes().get(KEY);return s instanceof State?(State)s:null;}
    private static boolean live(Player p,State s){return s!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&s.owner!=null&&s.owner==p.getRealChannel()&&s.owner.isActive();}
    static void attach(Player p){reset(p);p.getTemporaryAttributtes().put(KEY,new State(p));}
    static void close(Player p){reset(p);p.getTemporaryAttributtes().remove(KEY);}
    static void reset(Player p){State s=state(p);if(s!=null){s.until=s.immuneUntil=s.damage=0;}Native950BossStatus.clear(p,LOCK);Native950BuffBar.clear(p,IMMUNITY_BUFF);Native950BuffBar.transfigure(p,0);}
    static void start(Player p){
        State s=state(p);if(!live(p,s))return;
        s.damage=0;s.until=Native950Abilities.clock(p)+10;s.immuneUntil=0;
        Native950BuffBar.transfigure(p,0);
        // This is a selective bind/ability lock, not the ordinary stun which also refuses food.
        Native950BossStatus.apply(p,LOCK,1,10,new Native950BossStatus.Spec()
                .lockWalk(true).lockAttack(true).lockAbilities(true)
                .refusal("You may not try and escape this stun early!"));
    }
    static boolean charging(Player p){State s=state(p);return live(p,s)&&s.until>Native950Abilities.clock(p);}
    static int storedDamage(Player p){State s=state(p);return live(p,s)?(int)Math.min(Integer.MAX_VALUE,s.damage):0;}
    public static boolean stunBindImmune(Player p){State s=state(p);return live(p,s)&&s.immuneUntil>Native950Abilities.clock(p);}
    /** Called after the HP commit with its accepted damage, including self-inflicted damage.
     * Do not infer this from before/after HP: a portent may heal during the same resolution.
     * Never call for equipment HP clamps, net HP transfers, or merely requested damage.
     */
    public static void damageResolved(Player p,int actual,Entity source){
        State s=state(p);if(s==null)return;
        if(!live(p,s)){reset(p);return;}
        if(actual>0&&s.until>Native950Abilities.clock(p)){s.damage=Math.min(Integer.MAX_VALUE,s.damage+(long)actual);publish(p,s);}
    }
    static void tick(Player p){
        State s=state(p);if(s==null)return;if(!live(p,s)){reset(p);return;}
        long now=Native950Abilities.clock(p);
        if(s.until>0&&now>=s.until){
            double heal=Math.min(s.damage*2.5,p.getMaxHitpoints()*.75);
            s.until=0;s.damage=0;Native950BossStatus.clear(p,LOCK);
            Native950BuffBar.transfigure(p,0);
            s.immuneUntil=now+25;
            Native950MeleeCombat c=p.getNative950Combat();
            Native950DefensiveAbilities.heal(p,Native950CombatUnits.engine(heal*10,c==null?1:c.rolls.round()));
        }
        if(s.until>now)publish(p,s);
        Native950BuffBar.until(p,IMMUNITY_BUFF,s.immuneUntil);
    }
    private static void publish(Player p,State s){Native950BuffBar.transfigure(p,(int)Math.min(Integer.MAX_VALUE,Math.floor(Math.min(s.damage*2.5,p.getMaxHitpoints()*.75)*10)));}
}
