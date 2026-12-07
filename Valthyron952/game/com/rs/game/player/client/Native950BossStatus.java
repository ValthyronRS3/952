package com.rs.game.player.client;

import com.rs.game.player.Player;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Player status deadlines and stackable effects on the boss clock, mirrored to native action gates. */
final class Native950BossStatus {
    private Native950BossStatus() { }

    static void stun(Player p, int ticks) { applyStatus(p,ticks,true); }
    static void bind(Player p, int ticks) { applyStatus(p,ticks,false); }
    /** Scripted time stop: unlike a combat stun, immunity cannot prevent it. */
    static void freeze(Player p, int ticks) {
        if(p==null||ticks<=0||p.isDead()||p.hasFinished())return;
        long[] s=STATUS.computeIfAbsent(p,ignored->new long[6]);
        s[2]=Math.max(s[2],Native950BossClock.now()+ticks);
        s[3]=Math.max(s[3],com.rs.utils.Utils.currentTimeMillis()+ticks*600L);
        p.setStunDelay(Math.max(p.getStunDelay(),s[3]));
        p.resetWalkSteps();p.setRouteEvent(null);
        Native950OffensiveAbilities.cancelForWalking(p);
    }
    static boolean timeStopped(Player p){long[] s=STATUS.get(p);return s!=null&&Native950BossClock.now()<s[2];}
    static void endFreeze(Player p){long[] s=STATUS.get(p);if(s==null||s[2]==0)return;s[2]=0;
        if(Native950BossClock.now()>=s[0]&&p.getStunDelay()<=s[3])p.setStunDelay(0);s[3]=0;}


    /**
     * C0 test seam (FOUNDATION 3.1, the seam acceptance's "walk-refusing test status" for H19/H41): a refusal the
     * acceptance installs, asked first by {@link #walkRefusal}; null (the default) installs nothing. Refused unless
     * {@code -Dvalthyron952.testClock=true} (the kit's test property, as {@code Utils.advanceClockForTests}), so no
     * production path can hold a player. player-effects keeps this seam when it fills the statuses.
     */
    private static volatile java.util.function.Function<Player, String> testWalkRefusal;
    static void walkRefusalForTests(java.util.function.Function<Player, String> refusal) {
        if (refusal != null && !Boolean.getBoolean(com.rs.utils.Utils.TEST_CLOCK_PROPERTY))
            throw new IllegalStateException("Native950BossStatus.walkRefusalForTests needs -D" + com.rs.utils.Utils.TEST_CLOCK_PROPERTY + "=true");
        testWalkRefusal = refusal;
    }

    static String walkRefusal(Player p) {
        java.util.function.Function<Player, String> test = testWalkRefusal;
        String refused = test == null ? null : test.apply(p);
        if (refused != null) return refused;
        long[] until = STATUS.get(p);
        return until != null && Native950BossClock.now() < Math.max(Math.max(until[0],until[1]),until[2]) ? "You cannot move while stunned or bound." : effectRefusal(p,0);
    }
    static String eatRefusal(Player p) { return stunned(p) ? "You are stunned." : null; }
    static String teleportRefusal(Player p) { return stunned(p) ? "You are stunned." : null; }
    static String attackRefusal(Player p) { return stunned(p) ? "You are stunned." : effectRefusal(p,1); }
    /** Stun: no eating, teleporting, spells, keybind prayer/equipment (wiki "Stun"). */
    static String actionBarRefusal(Player p) { return stunned(p) ? "You are stunned." : null; }

    /** Abilities only: selective locks must not gate food, potions or prayer bindings. */
    static String abilityRefusal(Player p,Native950BossPlayer.AbilityClass kind) {
        String all=effectRefusal(p,2);if(all!=null)return all;
        return kind==Native950BossPlayer.AbilityClass.MOBILITY?effectRefusal(p,0):kind==Native950BossPlayer.AbilityClass.ALL?effectRefusal(p,1):null;
    }
    private static String effectRefusal(Player p,int action){
        java.util.Map<String,Active> row=EFFECTS.get(p);if(row==null)return null;long now=Native950BossClock.now();
        for(Active a:row.values())if(!a.ended&&now<a.until&&(action==0?a.spec.walkLocked:action==1?a.spec.attackLocked:a.spec.abilitiesLocked))return a.spec.refusal;
        return null;
    }
    /** The ability owner calls this only after an actual successful Freedom activation. */
    static void freedom(Player p){
        long[] s=STATUS.get(p);if(s!=null){s[0]=0;s[1]=0;p.unFreeze();if(Native950BossClock.now()>=s[2])p.setStunDelay(0);}
        java.util.Map<String,Active> row=EFFECTS.get(p);if(row!=null)for(Active a:new java.util.ArrayList<>(row.values()))if(a.spec.freedomClears())a.clear();
    }

    /** How a stackable effect behaves; a fluent value object. */
    static final class Spec {
        private int icon = -1, maxStacks = 1;
        private double armourReduction;
        private boolean refreshOnStack = true, freedomClears;
        private boolean walkLocked,attackLocked,abilitiesLocked;
        private String refusal="That action is prevented by the encounter.";
        private BiConsumer<Player, Integer> onChange;
        private Consumer<Player> onExpire;

        Spec lockWalk(boolean on){walkLocked=on;return this;}
        Spec lockAttack(boolean on){attackLocked=on;return this;}
        Spec lockAbilities(boolean on){abilitiesLocked=on;return this;}
        Spec refusal(String text){if(text==null||text.trim().isEmpty())throw new IllegalArgumentException("status refusal text required");refusal=text;return this;}
        Spec armourReduction(double perStack) { if (!Double.isFinite(perStack)||perStack<0||perStack>1) throw new IllegalArgumentException("armour reduction outside0..1"); armourReduction=perStack; return this; }
        Spec icon(int buffStruct) { this.icon = buffStruct; return this; }
        Spec maxStacks(int n) { if (n < 1) throw new IllegalArgumentException("maxStacks must be >= 1: " + n); this.maxStacks = n; return this; }
        Spec refreshOnStack(boolean on) { this.refreshOnStack = on; return this; }
        Spec onChange(BiConsumer<Player, Integer> c) { this.onChange = c; return this; }
        Spec onExpire(Consumer<Player> c) { this.onExpire = c; return this; }
        Spec freedomClears(boolean on) { this.freedomClears = on; return this; }

        int icon() { return icon; }
        int maxStacks() { return maxStacks; }
        boolean refreshOnStack() { return refreshOnStack; }
        BiConsumer<Player, Integer> onChange() { return onChange; }
        Consumer<Player> onExpire() { return onExpire; }
        boolean freedomClears() { return freedomClears; }
    }

    interface Effect { int stacks(); void add(int n); void refresh(int ticks); void clear(); }

    /** One named effect per player, with bounded stacking and a verified optional buff icon. */
    static Effect apply(Player p, String key, int stacks, int durationTicks, Spec spec) {
        if(p==null||key==null||key.isEmpty()||durationTicks<=0||stacks<=0||spec==null)throw new IllegalArgumentException("invalid boss effect");
        java.util.Map<String, Active> effects=EFFECTS.computeIfAbsent(p, ignored->new java.util.HashMap<>());
        Active active=effects.get(key);
        if(active!=null){active.add(stacks);if(spec.refreshOnStack())active.refresh(durationTicks);return active;}
        active=new Active(p,key,stacks,durationTicks,spec);effects.put(key,active);active.changed();
        if(spec.walkLocked){p.resetWalkSteps();p.setRouteEvent(null);}
        if(spec.abilitiesLocked||spec.attackLocked)Native950OffensiveAbilities.cancelForWalking(p);
        if(spec.attackLocked&&p.getNative950Combat()!=null)p.getNative950Combat().cancelAttack(p);
        return active;
    }
    static int stacks(Player p, String key) { tick(); java.util.Map<String,Active> e=EFFECTS.get(p); Active a=e==null?null:e.get(key); return a==null?0:a.stacks(); }
    /** Multiplicative reduction of total armour rating; does not alter style affinity or skill levels. */
    static double armourFactor(Player p) {
        java.util.Map<String,Active> row=EFFECTS.get(p);if(row==null)return 1;
        long now=Native950BossClock.now();double factor=1;
        for(Active a:row.values())if(!a.ended&&now<a.until)factor*=Math.max(0,1-a.count*a.spec.armourReduction);
        return factor;
    }
    static void clear(Player p, String key) { java.util.Map<String,Active> e=EFFECTS.get(p); Active a=e==null?null:e.get(key); if(a!=null)a.clear(); }
    /** Death, leave, logout. */
    static void clearAll(Player p) {
        long[] status=STATUS.remove(p);
        if(status!=null&&p!=null){
            if((status[0]>0||status[2]>0)&&p.getStunDelay()<=Math.max(status[3],status[4]))p.setStunDelay(0);
            if(status[1]>0&&p.getFreezeDelay()<=status[5])p.unFreeze();
        }
        java.util.Map<String,Active> e=EFFECTS.remove(p);
        if(e!=null)for(Active a:new java.util.ArrayList<>(e.values()))a.clear();
        Native950BossPlayer.clear(p);
    }


    private static final java.util.Map<Player,long[]> STATUS=new java.util.IdentityHashMap<>();
    private static final java.util.Map<Player,java.util.Map<String,Active>> EFFECTS=new java.util.IdentityHashMap<>();
    private static boolean stunned(Player p){long[] s=STATUS.get(p);return s!=null&&Native950BossClock.now()<Math.max(s[0],s[2]);}
    private static void applyStatus(Player p,int ticks,boolean stun){
        if(p==null||ticks<=0||p.isDead()||p.hasFinished())return;
        if(stun&&(p.isStunImmune()||Native950Abilities.stunImmune(p)))return;
        if(!stun&&p.isFreezeImmune())return;
        long[] s=STATUS.computeIfAbsent(p,ignored->new long[6]);
        int slot=stun?0:1;s[slot]=Math.max(s[slot],Native950BossClock.now()+ticks);
        long mirror=com.rs.utils.Utils.currentTimeMillis()+ticks*600L;
        if(stun){s[4]=Math.max(s[4],mirror);p.addStunDelay(ticks*600L,false);p.setStunDelay(Math.max(p.getStunDelay(),s[4]));}
        else {s[5]=Math.max(s[5],mirror);p.addFreezeDelay(ticks*600L,false);}
        p.resetWalkSteps();p.setRouteEvent(null);
    }
    static void tick(){
        long now=Native950BossClock.now();
        STATUS.entrySet().removeIf(e->e.getKey().hasFinished()||e.getKey().isDead()||now>=Math.max(Math.max(e.getValue()[0],e.getValue()[1]),e.getValue()[2]));
        for(java.util.Map<String,Active> row:new java.util.ArrayList<>(EFFECTS.values()))
            for(Active active:new java.util.ArrayList<>(row.values()))if(active.p.hasFinished()||active.p.isDead())active.clear();
            else if(now>=active.until){active.clear();if(active.spec.onExpire()!=null)active.spec.onExpire().accept(active.p);}
    }
    static void worldCleared(){
        java.util.Set<Player> affected=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Player,Boolean>());
        affected.addAll(STATUS.keySet());affected.addAll(EFFECTS.keySet());
        for(Player p:affected)clearAll(p);
        Native950BossPlayer.worldCleared();
    }
    private static final class Active implements Effect{
        final Player p;final String key;final Spec spec;int count;long until;boolean ended;
        Active(Player p,String key,int stacks,int ticks,Spec spec){this.p=p;this.key=key;this.spec=spec;count=Math.min(stacks,spec.maxStacks());until=Native950BossClock.now()+ticks;}
        public int stacks(){return ended?0:count;}
        public void add(int n){if(ended)return;count=(int)Math.max(0,Math.min(spec.maxStacks(),(long)count+n));if(count==0)clear();else changed();}
        public void refresh(int ticks){if(!ended&&ticks>0){until=Native950BossClock.now()+ticks;changed();}}
        public void clear(){if(ended)return;ended=true;count=0;java.util.Map<String,Active> e=EFFECTS.get(p);if(e!=null){e.remove(key);if(e.isEmpty())EFFECTS.remove(p);}changed();}
        void changed(){if(spec.onChange()!=null)spec.onChange().accept(p,count);
            if(spec.icon()>=0&&Native950BuffBar.driven(spec.icon())){if(ended)Native950BuffBar.clear(p,spec.icon());else Native950BuffBar.show(p,spec.icon(),(int)Math.max(0,until-Native950BossClock.now()));}} // BOSSAV av-telos: an ended effect removes its icon (it used to be re-shown with no countdown)
    }

}
