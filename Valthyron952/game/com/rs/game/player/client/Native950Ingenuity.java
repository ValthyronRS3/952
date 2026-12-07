package com.rs.game.player.client;

import com.rs.game.player.Player;
import io.netty.channel.Channel;

/** Ingenuity37076130; Ability queueing36959942 excludes the visible buff's final tick.
 * Queries never spend the effect. Only a successfully admitted ability/spell calls consume.
 */
public final class Native950Ingenuity {
    private static final Object KEY=new Object();
    private static final int BUFF=37216;
    private Native950Ingenuity(){}
    private static final class State {final Channel owner;long until;State(Player p){owner=p.getRealChannel();}}
    private static State state(Player p){Object s=p==null?null:p.getTemporaryAttributtes().get(KEY);return s instanceof State?(State)s:null;}
    private static boolean live(Player p,State s){return s!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&s.owner!=null&&s.owner==p.getRealChannel()&&s.owner.isActive();}
    static void attach(Player p){p.getTemporaryAttributtes().put(KEY,new State(p));}
    static void close(Player p){reset(p);p.getTemporaryAttributtes().remove(KEY);}
    static void reset(Player p){State s=state(p);if(s!=null)s.until=0;Native950BuffBar.clear(p,BUFF);}
    static void activate(Player p){State s=state(p);if(!live(p,s))return;s.until=Native950Abilities.clock(p)+10;Native950BuffBar.until(p,BUFF,s.until);}
    static void tick(Player p){State s=state(p);if(!live(p,s)){reset(p);return;}Native950BuffBar.until(p,BUFF,s.until);}
    public static boolean active(Player p){State s=state(p);return live(p,s)&&s.until>Native950Abilities.clock(p)+1;}
    /** Returns the captured accuracy entitlement, then retires even a final-tick visible icon. */
    public static boolean consume(Player p){boolean boost=active(p);reset(p);return boost;}
}
