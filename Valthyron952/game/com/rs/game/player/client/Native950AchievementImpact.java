package com.rs.game.player.client;

import java.util.*;
import java.util.function.Supplier;

/** Finishes hit receipts before owner cleanup and accepted achievement-completion callbacks. */
final class Native950AchievementImpact {
    private static final class Pending {
        final Native950BossFight fight;final List<Runnable> achievements=new ArrayList<>();
        int depth;boolean failed,draining;Runnable death;
        Pending(Native950BossFight fight){this.fight=fight;}
    }
    private static final class Context {
        final Map<Native950BossFight,Pending> active=new IdentityHashMap<>();
        final List<Pending> order=new ArrayList<>();
    }
    private static final ThreadLocal<Context> ACTIVE=new ThreadLocal<>();
    static <T>T resolve(Native950BossFight fight,Supplier<T> body){
        if(fight==null)return body.get();
        Context context=ACTIVE.get();if(context==null){context=new Context();ACTIVE.set(context);}
        Pending pending=context.active.get(fight);
        if(pending==null){pending=new Pending(fight);context.active.put(fight,pending);context.order.add(pending);}pending.depth++;
        boolean completed=false;
        try{T result=body.get();completed=true;return result;}
        finally{
            if(!completed)fail(context,pending);
            if(--pending.depth==0&&!pending.draining){
                pending.draining=true;
                try{
                    if(pending.death!=null){Runnable death=pending.death;pending.death=null;Native950BossCombat.deferredDeath(fight,death);}
                    for(int i=0;!pending.failed&&i<pending.achievements.size();i++)
                        if(!Native950BossCombat.deferredAchievement(fight,pending.achievements.get(i)))fail(context,pending);
                }finally{context.active.remove(fight);context.order.remove(pending);if(context.active.isEmpty())ACTIVE.remove();}
            }
        }
    }
    private static void fail(Context context,Pending pending){
        pending.failed=true;
        if(pending.fight.battle()!=null)for(Pending outer:context.order)if(outer.fight.battle()==pending.fight.battle())outer.failed=true;
    }
    static boolean deferDeath(Native950BossFight fight,Runnable death){
        Context context=ACTIVE.get();Pending pending=context==null?null:context.active.get(fight);
        if(pending==null||pending.depth==0)return false;
        if(pending.death==null)pending.death=death;return true;
    }
    /** Battle scope also covers manual paired-boss completions whose killed actor is null. */
    static boolean afterReceipts(Native950BossBattle battle,Runnable achievement){
        Context context=ACTIVE.get();if(context==null||battle==null)return false;
        for(Pending pending:context.order)if(pending.fight.battle()==battle&&(pending.depth>0||pending.draining)){
            if(pending.achievements.size()>=4096)throw new IllegalStateException("Too many deferred achievement completions");
            pending.achievements.add(achievement);return true;
        }
        return false;
    }
    static boolean failed(Native950BossFight fight){Context context=ACTIVE.get();Pending pending=context==null?null:context.active.get(fight);return pending!=null&&pending.failed;}
    private Native950AchievementImpact(){}
}
