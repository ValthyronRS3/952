package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import java.util.*;

/** Independently recharging charges. A second charge does not erase or restart the first.
 * Wiki: Backhand / Binding Shot / Impact (second charge at level 54); Double Surge/Escape
 * (codex supplies a separate independent cooldown). All deadlines use the native tick clock. */
public final class Native950AbilityCharges {
    private static final Object KEY=new Object();
    private Native950AbilityCharges(){}
    static final class Pool {
        final long[] ready={0,0};long lastCast=Long.MIN_VALUE;
        int remaining(long now,int maximum){int max=Math.max(1,Math.min(2,maximum));long first=Long.MAX_VALUE;
            for(int i=0;i<max;i++){if(ready[i]<=now)return 0;first=Math.min(first,ready[i]);}
            return (int)Math.min(Integer.MAX_VALUE,Math.max(0,first-now));}
        boolean cast(long now,int maximum,int cooldown){int max=Math.max(1,Math.min(2,maximum));
            for(int i=0;i<max;i++)if(ready[i]<=now){ready[i]=now+Math.max(0,cooldown);lastCast=now;return true;}return false;}
        int count(long now,int maximum){int n=0;for(int i=0;i<Math.max(1,Math.min(2,maximum));i++)if(ready[i]<=now)n++;return n;}
        void reset(){Arrays.fill(ready,0);lastCast=Long.MIN_VALUE;}
        int shortDelay(long now){return lastCast==Long.MIN_VALUE?0:(int)Math.max(0,2-(now-lastCast));}
    }
    private static int key(Ability a){return (a.book<<16)|a.row;}
    public static boolean handles(Ability a){return a!=null&&((a.book==Native950AbilityBook.MELEE&&a.row==3)
            ||(a.book==Native950AbilityBook.RANGED&&(a.row==2||a.row==3))
            ||(a.book==Native950AbilityBook.MAGIC&&(a.row==2||a.row==3)));}
    public static int maximum(Player p,Ability a){
        if(!handles(a))return 1;
        if(a.book==Native950AbilityBook.MAGIC&&a.row==2)return Native950AbilityUnlocks.has(p,"double_surge")?2:1;
        if(a.book==Native950AbilityBook.RANGED&&a.row==3)return Native950AbilityUnlocks.has(p,"double_escape")?2:1;
        int skill=a.book==Native950AbilityBook.MELEE?Skills.ATTACK:a.book==Native950AbilityBook.RANGED?Skills.RANGE:Skills.MAGIC;
        return p.getSkills().getLevelForXp(skill)>=54?2:1;
    }
    @SuppressWarnings("unchecked") private static Pool pool(Player p,Ability a){
        Object v=p.getTemporaryAttributtes().get(KEY);Map<Integer,Pool> pools;
        if(v instanceof Map)pools=(Map<Integer,Pool>)v;else{pools=new HashMap<>();p.getTemporaryAttributtes().put(KEY,pools);}
        Pool out=pools.get(key(a));if(out==null){out=new Pool();pools.put(key(a),out);}return out;
    }
    /** Call instead of a single deadline when displaying or checking one of the handled rows. */
    public static int remaining(Player p,Ability a,int fallback){if(!handles(a))return fallback;Pool charge=pool(p,a);long now=Native950Abilities.clock(p);int maximum=maximum(p,a);
        return Math.max(charge.remaining(now,maximum),movement(a)&&maximum==2?charge.shortDelay(now):0);}
    private static boolean movement(Ability a){return a.book==Native950AbilityBook.MAGIC&&a.row==2||a.book==Native950AbilityBook.RANGED&&a.row==3;}
    /** Commit once after successful activation, using the already-modified cooldown duration. */
    public static boolean cast(Player p,Ability a,int cooldown){if(!handles(a))return true;Pool charge=pool(p,a);long now=Native950Abilities.clock(p);int maximum=maximum(p,a);
        return (!movement(a)||maximum<2||charge.shortDelay(now)==0)&&charge.cast(now,maximum,cooldown);}
    public static int available(Player p,Ability a){return handles(a)?pool(p,a).count(Native950Abilities.clock(p),maximum(p,a)):0;}
    public static void reset(Player p){if(p!=null)p.getTemporaryAttributtes().remove(KEY);}
    /** Explicit cooldown-reset effects restore both charges. Ordinary activation must use cast. */
    public static void reset(Player p,Ability a){if(handles(a))pool(p,a).reset();}
}
