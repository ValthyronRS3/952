package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import io.netty.channel.Channel;

/** Reprisal37076158: actual damage recording and a fixed return to the original NPC life.
 * The published minimum repeat delay has no number: one tick is an explicit conservative policy.
 * An initially targetless cast remains targetless; subsequent binding is not documented by the Wiki.
 */
public final class Native950Reprisal {
    private static final Object KEY=new Object();
    private Native950Reprisal() { }
    private static final class State {
        final Channel owner;long started,until,damage;Native950MeleeCombat combat;
        NPC target;Native950MeleeCombat.Fighter fighter;int life,style;
        State(Player p){owner=p.getRealChannel();}
    }
    private static State state(Player p){Object s=p==null?null:p.getTemporaryAttributtes().get(KEY);return s instanceof State?(State)s:null;}
    private static boolean live(Player p,State s){return s!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()
            &&s.owner!=null&&s.owner==p.getRealChannel()&&s.owner.isActive();}
    static void attach(Player p){reset(p);p.getTemporaryAttributtes().put(KEY,new State(p));}
    static void close(Player p){reset(p);p.getTemporaryAttributtes().remove(KEY);}
    static void reset(Player p){State s=state(p);if(s!=null){s.started=s.until=s.damage=0;s.target=null;s.fighter=null;s.combat=null;}Native950BuffBar.clear(p,33650);}
    static boolean active(Player p){State s=state(p);return live(p,s)&&s.until>Native950Abilities.clock(p);}
    static int storedDamage(Player p){State s=state(p);return active(p)?(int)Math.min(Integer.MAX_VALUE,s.damage):0;}
    static String recastRefusal(Player p){State s=state(p);return !active(p)?"Reprisal is not active.":Native950Abilities.clock(p)<=s.started?"Wait a moment before releasing Reprisal.":null;}
    static void start(Player p){
        State s=state(p);if(!live(p,s))return;verify();
        s.combat=p.getNative950Combat();s.target=s.combat==null?null:s.combat.engagedTarget(p);
        s.fighter=s.target==null?null:s.combat.fighters.get(s.target);s.life=s.fighter==null?0:s.fighter.life;
        Item main=p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        s.style=main==null?Native950CombatStyles.MELEE:Native950CombatStyles.classify(Native950CacheItems.definition(main.getId()));
        if(s.style<0)s.style=Native950CombatStyles.MELEE;
        s.started=Native950Abilities.clock(p);s.until=s.started+10;s.damage=0;
        // The accepted ActionBar.started6570 sets varc5492 to clock+10ticks. Re-sending a
        // timer on later ticks would incorrectly restart it, so only toggle this authored entry.
        Native950BuffBar.show(p,33650,0);
    }
    /** Only accepted HP damage belongs here, never requested damage or an equipment HP clamp. */
    public static void damageResolved(Player p,int actual){
        State s=state(p);if(s==null)return;if(!live(p,s)){reset(p);return;}
        if(actual>0&&s.until>Native950Abilities.clock(p))s.damage=Math.min(Integer.MAX_VALUE,s.damage+(long)actual);
    }
    private static boolean targetValid(State s){return s.target!=null&&s.combat!=null&&!s.target.isDead()&&!s.target.hasFinished()
            &&s.combat.fighters.get(s.target)==s.fighter&&s.fighter!=null&&s.fighter.life==s.life&&s.fighter.respawnAt==0;}
    static void release(Player p){
        State s=state(p);if(!live(p,s)||s.until==0){reset(p);return;}
        Native950MeleeCombat c=s.combat;NPC n=s.target;int damage=(int)Math.min(Integer.MAX_VALUE,s.damage),style=s.style;
        boolean valid=p.getNative950Combat()==c&&targetValid(s);
        // Clear before a return can trigger encounter callbacks, death or another damage source.
        reset(p);if(valid&&damage>0)c.reprisalHit(p,n,damage,style);
    }
    static void tick(Player p){
        State s=state(p);if(s==null)return;if(!live(p,s)){reset(p);return;}if(s.until==0)return;
        if(p.getNative950Combat()!=s.combat||s.target!=null&&!targetValid(s)){reset(p);return;}
        if(Native950Abilities.clock(p)>=s.until)release(p);
        else Native950BuffBar.show(p,33650,0);
    }
    public static void verify(){Native950AbilityBook.pins("/native950/reprisal-950.properties");}
}
