package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.Channel;
import java.util.IdentityHashMap;
import java.util.Map;

/** Ice Asylum37076805: anchored square rings, six pulses, and a shared actual-healing budget. */
public final class Native950IceAsylum {
    private static final Object KEY=new Object();
    private static final int BUFF=28179;
    private Native950IceAsylum(){}
    private static final class State {
        final Channel owner;final Map<Player,Double> carry=new IdentityHashMap<>();
        WorldTile centre;long next;int pulses;long capacity;
        State(Player p){owner=p.getRealChannel();}
    }
    private static State state(Player p){Object s=p==null?null:p.getTemporaryAttributtes().get(KEY);return s instanceof State?(State)s:null;}
    private static boolean live(Player p,State s){return s!=null&&eligible(p)&&s.owner==p.getRealChannel();}
    private static boolean eligible(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    static void attach(Player p){reset(p);p.getTemporaryAttributtes().put(KEY,new State(p));}
    static void close(Player p){reset(p);p.getTemporaryAttributtes().remove(KEY);}
    static void reset(Player p){State s=state(p);if(s!=null){s.centre=null;s.next=0;s.pulses=0;s.capacity=0;s.carry.clear();}Native950BuffBar.clear(p,BUFF);}
    static boolean active(Player p){State s=state(p);return live(p,s)&&s.pulses>0&&s.capacity>0;}
    static long capacity(Player p){State s=state(p);return s==null?0:s.capacity;}
    static boolean unlocked(Player p){return Native950AbilityUnlocks.has(p,"ice_asylum")||Native950AbilityUnlocks.has(p,"shadow_tendrils")||Native950AbilityUnlocks.has(p,"smoke_tendrils");}
    static void start(Player p){
        State s=state(p);if(!live(p,s))return;
        s.centre=new WorldTile(p);s.next=Native950Abilities.clock(p)+6;s.pulses=6;s.carry.clear();
        // The source gives300% of the caster's maxHP; snapshotting at creation is explicit.
        s.capacity=3L*p.getMaxHitpoints();Native950BuffBar.show(p,BUFF,36);
    }
    static void tick(Player p){
        State s=state(p);if(s==null)return;if(!live(p,s)){reset(p);return;}
        long now=Native950Abilities.clock(p);
        if(s.pulses<=0||s.capacity<=0||now<s.next)return;
        // World iteration is stable. Full-health recipients consume no shared capacity.
        boolean ownerSeen=false;
        for(Player recipient:World.getPlayers()){
            if(recipient==p)ownerSeen=true;
            pulse(p,s,recipient);
        }
        if(!ownerSeen)pulse(p,s,p);
        s.pulses--;s.next+=6;
        if(s.pulses==0||s.capacity==0)reset(p);
    }
    private static void pulse(Player caster,State s,Player recipient){
        if(s.capacity<=0||!eligible(recipient)||recipient.getPlane()!=s.centre.getPlane()||recipient!=caster&&recipient.isATypeOfIronman())return;
        int distance=Math.max(Math.abs(recipient.getX()-s.centre.getX()),Math.abs(recipient.getY()-s.centre.getY()));
        if(distance>7)return;
        int missing=recipient.getMaxHitpoints()-recipient.getHitpoints();if(missing<=0){s.carry.remove(recipient);return;}
        // Explicit square rings in the live article: centre/adjacent7%, then6% down to1%.
        double pending=recipient.getMaxHitpoints()*(8-Math.max(1,distance))*.01+s.carry.getOrDefault(recipient,0.0);
        int units=(int)Math.min(Math.min(s.capacity,missing),Math.floor(pending+1e-9));
        int before=recipient.getHitpoints();Native950DefensiveAbilities.heal(recipient,units);
        int actual=Math.max(0,recipient.getHitpoints()-before);s.capacity-=actual;
        // Only fractional quantisation carries; blocked healing cannot be banked for later.
        s.carry.put(recipient,actual==units&&actual<missing?pending-Math.floor(pending+1e-9):0.0);
    }
}
