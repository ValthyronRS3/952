package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import io.netty.channel.Channel;
import java.util.*;

/** Storm Shards37136157/Shatter37136152. Stored LP belong to one caster session and NPC life.
 * Per-caster ownership and proportional damage when odd stacks halve are explicit inferences;
 * the Wiki states the stack cap and phase counts but does not publish their internal storage. */
public final class Native950StormShards {
    private static final Object OWNER=new Object(),TARGET=new Object();
    private Native950StormShards(){}
    private static final class State {final Channel channel;final Set<NPC> targets=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());State(Player p){channel=p.getRealChannel();}}
    private static final class Stack {final State owner;final Native950MeleeCombat combat;final Native950MeleeCombat.Fighter fighter;final int life;int count;double total;
        Stack(State owner,Native950MeleeCombat combat,NPC n){this.owner=owner;this.combat=combat;fighter=combat.fighters.get(n);life=fighter.life;}}
    private static State state(Player p){Object s=p==null?null:p.getTemporaryAttributtes().get(OWNER);return s instanceof State?(State)s:null;}
    private static boolean live(Player p,State s){return s!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&s.channel!=null&&s.channel==p.getRealChannel()&&s.channel.isActive();}
    @SuppressWarnings("unchecked") private static Map<Player,Stack> stacks(NPC n,boolean create){
        Object o=n==null?null:n.getTemporaryAttributtes().get(TARGET);if(o instanceof Map)return (Map<Player,Stack>)o;
        if(!create||n==null)return Collections.emptyMap();Map<Player,Stack> map=new IdentityHashMap<>();n.getTemporaryAttributtes().put(TARGET,map);return map;
    }
    private static boolean valid(Player p,NPC n,Stack s){return s!=null&&live(p,s.owner)&&state(p)==s.owner&&p.getNative950Combat()==s.combat&&!n.isDead()&&!n.hasFinished()
        &&s.combat.fighters.get(n)==s.fighter&&s.fighter.life==s.life&&s.fighter.respawnAt==0;}
    static void attach(Player p){reset(p);p.getTemporaryAttributtes().put(OWNER,new State(p));}
    static void close(Player p){reset(p);p.getTemporaryAttributtes().remove(OWNER);}
    static void reset(Player p){State s=state(p);if(s==null)return;for(NPC n:new ArrayList<>(s.targets))remove(p,n);}
    static void tick(Player p){State s=state(p);if(!live(p,s)||!Native950Abilities.inCombatStance(p)){reset(p);return;}
        for(NPC n:new ArrayList<>(s.targets))if(!valid(p,n,stacks(n,false).get(p)))remove(p,n);
    }
    private static Stack get(Player p,NPC n){Stack s=stacks(n,false).get(p);if(s!=null&&!valid(p,n,s)){remove(p,n);return null;}return s;}
    public static int count(Player p,NPC n){Stack s=get(p,n);return s==null?0:s.count;}
    static double stored(Player p,NPC n){Stack s=get(p,n);return s==null?0:s.total;}
    static boolean add(Player p,NPC n,double lifePoints){
        State state=state(p);Native950MeleeCombat combat=p.getNative950Combat();if(!live(p,state)||combat==null||!combat.fighters.containsKey(n)||n.isDead()||!Double.isFinite(lifePoints)||lifePoints<=0)return false;
        Stack s=get(p,n);if(s==null){s=new Stack(state,combat,n);stacks(n,true).put(p,s);state.targets.add(n);}if(s.count>=10)return false;
        s.count++;s.total+=lifePoints;return true;
    }
    static double take(Player p,NPC n){Stack s=get(p,n);double total=s==null?0:s.total;remove(p,n);return total;}
    private static void remove(Player p,NPC n){Map<Player,Stack> map=stacks(n,false);Stack s=map.get(p);if(s==null)return;map.remove(p);s.owner.targets.remove(n);if(map.isEmpty())n.getTemporaryAttributtes().remove(TARGET);}
    /** Ordinary death/Nex/Vorago phase reset; no stale stack can enter a respawned fighter life. */
    public static void clear(NPC n){for(Player p:new ArrayList<>(stacks(n,false).keySet()))remove(p,n);}
    /** Called with the replacement fighter registered, before old-life cleanup. Same-NPC phases work too.
     * Araxxi and TelosP5 halve the count down; other persistent phase transitions keep all stored LP. */
    public static void phase(NPC from,NPC to,boolean halve){
        if(from==null||to==null)return;
        Map<Player,Stack> old=new IdentityHashMap<>(stacks(from,false));
        for(Map.Entry<Player,Stack> e:old.entrySet()){
            Player p=e.getKey();Stack prior=e.getValue();remove(p,from);int count=halve?prior.count/2:prior.count;
            if(count==0||!live(p,prior.owner)||state(p)!=prior.owner||p.getNative950Combat()!=prior.combat||!prior.combat.fighters.containsKey(to))continue;
            remove(p,to);Stack next=new Stack(prior.owner,prior.combat,to);next.count=count;next.total=prior.total*count/prior.count;
            stacks(to,true).put(p,next);prior.owner.targets.add(to);
        }
    }
}
