package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import java.util.*;

/** Current Wiki Template:Abyssal Parasite36958784; exact950 identities are pinned separately.
 * Multiplayer proportional damage ownership is an explicit bounded inference: the Wiki does not
 * resolve it. A shared50-stack cap never lets another caster replace an existing damage ledger. */
public final class Native950AbyssalParasite {
    private static final Object KEY=new Object();
    private static final Map<Native950MeleeCombat,Engine> ENGINES=new IdentityHashMap<>();
    private Native950AbyssalParasite(){}
    static final class Ledger {
        static final class Part {final Object owner;final long added;int count;Part(Object p,int n,long t){owner=p;count=n;added=t;}}
        final List<Part> parts=new ArrayList<>();long next,until;boolean started;
        int count(){int n=0;for(Part p:parts)n+=p.count;return n;}
        void add(Object owner,int amount,long tick){
            if(amount<=0)return;if(started&&tick>until){parts.clear();started=false;}
            if(!started){next=tick+3;started=true;}until=tick+15;
            amount=Math.min(amount,50-count());if(amount>0)parts.add(new Part(owner,amount,tick));
        }
        void remove(Object owner){for(Iterator<Part> it=parts.iterator();it.hasNext();)if(it.next().owner==owner)it.remove();}
        LinkedHashMap<Object,Integer> due(long tick){
            LinkedHashMap<Object,Integer> out=new LinkedHashMap<>();
            if(!started||tick<next||tick>until)return out;
            // One scheduled hit per engine tick; a paused clock never retroactively bursts damage.
            next=tick+3;for(Part p:parts)if(p.added<tick)out.put(p.owner,out.getOrDefault(p.owner,0)+p.count);return out;
        }
    }
    private static final class Owner {final Player player;final Object channel;Owner(Player p){player=p;channel=p.getRealChannel();}}
    private static final class Effect {final NPC target;final Engine engine;final long visibleAt;final Ledger ledger=new Ledger();final Map<Player,Owner> owners=new IdentityHashMap<>();Effect(Engine e,NPC n){engine=e;target=n;visibleAt=now(e)+4;}}
    private static final class Engine {final Native950MeleeCombat combat;long processed=Long.MIN_VALUE,epoch;final Map<NPC,Effect> effects=new IdentityHashMap<>();Engine(Native950MeleeCombat c){combat=c;epoch=c.currentTick();}}
    private static Engine engine(Native950MeleeCombat c){Engine e=ENGINES.get(c);if(e==null){e=new Engine(c);ENGINES.put(c,e);}return e;}
    private static long now(Engine e){return Math.max(e.epoch,e.combat.currentTick());}
    private static boolean live(Owner o,Engine e){Player p=o.player;return p!=null&&p.isNative950()&&p.isActive()&&!p.isDead()&&!p.hasFinished()&&p.getRealChannel()==o.channel&&p.getNative950Combat()==e.combat;}
    static boolean scourge(Player p){
        if(p==null||!p.isNative950()||Cache.STORE==null||!Cache.isFlatReadOnly())return false;
        Item item=p.getEquipment().getItem(Equipment.SLOT_WEAPON);if(item==null||item.getAmount()!=1||item.getChargesData()!=null&&item.getChargesData().getChargesLeft()<=0)return false;
        ItemDefinitions d=Native950CacheItems.definition(item.getId());
        if(d==null||!d.loaded||d.isNoted()||d.equipSlot!=Equipment.SLOT_WEAPON||d.getCSOpcode(2825,0)!=1||d.getCSOpcode(3793,0)==1||d.getCSOpcode(6186,0)!=3695)return false;
        if(d.inventoryOptions==null)return false;for(String option:d.inventoryOptions)if("Wield".equalsIgnoreCase(option)){verify();return true;}return false;
    }
    public static void onMeleeDamage(Player p,NPC n,int actual){if(actual>0&&scourge(p))apply(p,n,1);}
    public static void onSpikeDamage(Player p,NPC n,int actual){if(actual>0)apply(p,n,1);}
    static void apply(Player p,NPC n,int stacks){
        if(p==null||!p.isNative950()||p.isDead()||p.hasFinished()||!p.isActive()||n==null||n.hasFinished()||stacks<=0)return;
        Native950MeleeCombat c=p.getNative950Combat();if(c==null||!c.supports(n)||p.getPlane()!=n.getPlane())return;
        Engine e=engine(c);Effect effect=e.effects.get(n);
        if(effect==null||now(e)>effect.ledger.until){clear(n);effect=new Effect(e,n);e.effects.put(n,effect);n.getTemporaryAttributtes().put(KEY,effect);}
        Owner owner=effect.owners.get(p);if(owner==null||owner.channel!=p.getRealChannel()){if(owner!=null)effect.ledger.remove(owner);owner=new Owner(p);effect.owners.put(p,owner);}
        effect.ledger.add(owner,stacks,now(e));
    }
    public static int count(NPC n){return count(n,false);}
    /** Wiki: icon appears one tick after the first three-tick-delayed bleed hit. */
    public static int visibleCount(NPC n){Object raw=n==null?null:n.getTemporaryAttributtes().get(KEY);return raw instanceof Effect&&now(((Effect)raw).engine)>=((Effect)raw).visibleAt?count(n):0;}
    static int count(NPC n,boolean killingHit){
        if(n==null||!killingHit&&n.isDead()||n.hasFinished())return 0;Object raw=n.getTemporaryAttributtes().get(KEY);if(!(raw instanceof Effect))return 0;
        Effect effect=(Effect)raw;if(now(effect.engine)>effect.ledger.until)return 0;int count=0;for(Ledger.Part part:effect.ledger.parts)if(live((Owner)part.owner,effect.engine))count+=part.count;return Math.min(50,count);
    }
    static int lifePoints(int stacks,double roll){return Math.max(0,(int)Math.floor((937+625*Math.max(0,Math.min(1,roll)))*Math.max(0,Math.min(50,stacks))/50));}
    /** Deterministic largest-remainder split preserves the exact one-hit engine damage total. */
    static int[] shares(int total,int[] weights){
        int[] result=new int[weights.length];long weight=0;for(int w:weights)weight+=Math.max(0,w);if(total<=0||weight==0)return result;
        long[] remainder=new long[weights.length];int used=0;for(int i=0;i<weights.length;i++){long product=(long)total*Math.max(0,weights[i]);result[i]=(int)(product/weight);remainder[i]=product%weight;used+=result[i];}
        for(int n=used;n<total;n++){int best=-1;for(int i=0;i<weights.length;i++)if(weights[i]>0&&(best<0||remainder[i]>remainder[best]))best=i;result[best]++;remainder[best]=-1;}return result;
    }
    public static void preInput(Native950MeleeCombat c){if(c!=null)process(engine(c),c.currentTick()+1);}
    public static void tick(Native950MeleeCombat c){if(c!=null)process(engine(c),c.currentTick());}
    private static void process(Engine e,long tick){
        if(tick<=e.processed)return;e.processed=tick;e.epoch=tick;
        for(Effect effect:new ArrayList<>(e.effects.values())){
            NPC n=effect.target;if(n.hasFinished()||n.isDead()||tick>effect.ledger.until||!e.combat.supports(n)){clear(n);continue;}
            for(Iterator<Map.Entry<Player,Owner>> it=effect.owners.entrySet().iterator();it.hasNext();){Owner owner=it.next().getValue();if(!live(owner,e)){effect.ledger.remove(owner);it.remove();}}
            if(effect.ledger.count()==0){clear(n);continue;}
            LinkedHashMap<Object,Integer> due=effect.ledger.due(tick);if(due.isEmpty())continue;
            List<Owner> owners=new ArrayList<>();int[] weights=new int[due.size()];int count=0,index=0;
            for(Map.Entry<Object,Integer> part:due.entrySet()){owners.add((Owner)part.getKey());weights[index++]=part.getValue();count+=part.getValue();}
            int damage=Native950CombatUnits.engine(lifePoints(count,e.combat.rolls.unit()),e.combat.rolls.round());int[] portions=shares(damage,weights);
            for(int i=0;i<owners.size()&&!n.isDead()&&!n.hasFinished();i++)if(portions[i]>0)e.combat.parasiteHit(owners.get(i).player,n,portions[i]);
            if(tick>=effect.ledger.until&&n.getTemporaryAttributtes().get(KEY)==effect)clear(n);
        }
    }
    public static void onDeath(Native950MeleeCombat c,NPC n){
        Object raw=n==null?null:n.getTemporaryAttributtes().get(KEY);if(!(raw instanceof Effect))return;Effect effect=(Effect)raw;
        if(effect.engine.combat!=c||now(effect.engine)>effect.ledger.until){clear(n);return;}
        List<Owner> owners=new ArrayList<>();List<Integer> contributions=new ArrayList<>();int total=0;
        LinkedHashMap<Owner,Integer> ordered=new LinkedHashMap<>();for(Ledger.Part part:effect.ledger.parts){Owner owner=(Owner)part.owner;if(live(owner,effect.engine))ordered.put(owner,ordered.getOrDefault(owner,0)+part.count);}
        for(Map.Entry<Owner,Integer> entry:ordered.entrySet()){owners.add(entry.getKey());contributions.add(entry.getValue());total+=entry.getValue();}
        int[] weights=new int[contributions.size()];for(int i=0;i<weights.length;i++)weights[i]=contributions.get(i);int[] portions=shares(total/2,weights);clear(n);
        for(int i=0;i<owners.size();i++)if(portions[i]>0){Player p=owners.get(i).player;for(NPC target:c.chainTargets(p,n,Integer.MAX_VALUE-1,2))if(target!=n)apply(p,target,portions[i]);}
    }
    public static void reset(Player p){if(p==null)return;for(Engine e:new ArrayList<>(ENGINES.values()))for(Effect effect:new ArrayList<>(e.effects.values())){Owner owner=effect.owners.remove(p);if(owner!=null)effect.ledger.remove(owner);if(effect.ledger.count()==0)clear(effect.target);}}
    public static void clear(NPC n){if(n==null)return;Object raw=n.getTemporaryAttributtes().remove(KEY);if(raw instanceof Effect){Effect e=(Effect)raw;e.engine.effects.remove(n);}}
    public static void clear(Native950MeleeCombat c){Engine e=ENGINES.remove(c);if(e!=null)for(NPC n:new ArrayList<>(e.effects.keySet()))clear(n);}
    public static void verify(){Native950QuestPinFile.verify("/native950/abyssal-parasite-950.properties");}
}
