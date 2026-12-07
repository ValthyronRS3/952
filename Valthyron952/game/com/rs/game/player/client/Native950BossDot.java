package com.rs.game.player.client;

import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToDoubleBiFunction;

/**
 * BOSSES foundation (C0, complete data class): one boss damage-over-time specification (FOUNDATION 2.5 "DoTs").
 * The combat-mechanics stream runs it ({@code Native950BossFight.dot}); a DoT is cleared on death, leave, logout and
 * battle close. {@code poison(p, startLp, cadenceTicks, decay)} on the facade is a preset whose parameters come from
 * {@code attacks.tsv} with citations.
 *
 * <p>Validation ({@link Builder#build()}): a key; an interval of at least one tick; a damage function; a type, with a
 * hardness for TYPELESS and none otherwise; at least one end condition ({@code maxHits > 0}, {@code untilTick > 0} or a
 * {@code clearWhen} predicate) so no DoT runs forever; non-negative bounds. Stacking defaults to
 * {@link Stacking#REPLACE} (a second application replaces the first) unless the dossier chooses otherwise.
 */
final class Native950BossDot {
    enum Stacking { REPLACE, REFRESH, STACK }
    enum Decay { NONE, LINEAR, WIKI_WEAPON_POISON }

    private final String key;
    private final int interval, maxHits;
    private final long untilTick;
    private final ToDoubleBiFunction<Native950BossFight.Landing, Native950BossRandom> lifePoints;
    private final Native950BossAttack.Type type;
    private final Native950BossAttack.Hardness hardness;
    private final Predicate<Player> clearWhen;
    private final Consumer<Native950BossFight.Landing> onTick, onExpire;
    private final Stacking stacking;
    private final String effect;
    private final boolean freedomClears;

    private Native950BossDot(Builder b) {
        key = b.key; interval = b.interval; maxHits = b.maxHits; untilTick = b.untilTick; lifePoints = b.lifePoints;
        type = b.type; hardness = b.hardness; clearWhen = b.clearWhen; onTick = b.onTick; onExpire = b.onExpire;
        stacking = b.stacking; effect = b.effect; freedomClears = b.freedomClears;
    }

    static Builder builder(String key) { return new Builder(key); }

    static final class Builder {
        private final String key;
        private int interval, maxHits;
        private long untilTick;
        private ToDoubleBiFunction<Native950BossFight.Landing, Native950BossRandom> lifePoints;
        private Native950BossAttack.Type type;
        private Native950BossAttack.Hardness hardness;
        private Predicate<Player> clearWhen;
        private Consumer<Native950BossFight.Landing> onTick, onExpire;
        private Stacking stacking = Stacking.REPLACE;
        private String effect;
        private boolean freedomClears;
        private final List<String> problems = new ArrayList<String>();

        private Builder(String key) { this.key = key; }
        Builder interval(int ticks) { this.interval = ticks; return this; }
        /** 0 = no hit limit (another end condition must exist). */
        Builder maxHits(int n) { if (n < 0) problems.add("maxHits must be >= 0: " + n); this.maxHits = n; return this; }
        /** Boss-clock tick after which no further hit lands; 0 = none. */
        Builder untilTick(long tick) { if (tick < 0) problems.add("untilTick must be >= 0: " + tick); this.untilTick = tick; return this; }
        /** Vorago bleed: -1/12 per square. */
        Builder lifePoints(ToDoubleBiFunction<Native950BossFight.Landing, Native950BossRandom> lp) { if (lp == null) problems.add("lifePoints(null)"); this.lifePoints = lp; return this; }
        Builder type(Native950BossAttack.Type t, Native950BossAttack.Hardness h) { this.type = t; this.hardness = h; return this; }
        /** Telos virus: standing in the anima stream. */
        Builder clearWhen(Predicate<Player> p) { if (p == null) problems.add("clearWhen(null)"); this.clearWhen = p; return this; }
        Builder onTick(Consumer<Native950BossFight.Landing> c) { if (c == null) problems.add("onTick(null)"); this.onTick = c; return this; }
        /** Telos: 10x base hit after 30 s. */
        Builder onExpire(Consumer<Native950BossFight.Landing> c) { if (c == null) problems.add("onExpire(null)"); this.onExpire = c; return this; }
        Builder stacking(Stacking s) { if (s == null) problems.add("stacking(null)"); this.stacking = s; return this; }
        /** Debuff icon via Native950BossStatus (FOUNDATION 2.21). */
        Builder effect(String statusKey) { if (statusKey == null || statusKey.isEmpty()) problems.add("effect key empty"); this.effect = statusKey; return this; }
        /** Recorded for the defensives layer. */
        Builder freedomClears(boolean on) { this.freedomClears = on; return this; }

        Native950BossDot build() {
            List<String> errors = new ArrayList<String>(problems);
            if (key == null || key.trim().isEmpty()) errors.add("a DoT needs a key");
            if (interval < 1) errors.add("interval must be at least one tick: " + interval);
            if (lifePoints == null) errors.add("lifePoints(...) is required");
            if (type == null) errors.add("type(...) is required");
            else if (type == Native950BossAttack.Type.TYPELESS && hardness == null) errors.add("a TYPELESS DoT needs a hardness");
            else if (type != Native950BossAttack.Type.TYPELESS && hardness != null) errors.add("hardness applies to TYPELESS only");
            if (maxHits <= 0 && untilTick <= 0 && clearWhen == null) errors.add("a DoT needs an end: maxHits, untilTick or clearWhen");
            if (!errors.isEmpty()) throw new IllegalArgumentException("Invalid boss DoT " + key + ": " + errors);
            return new Native950BossDot(this);
        }
    }

    String key() { return key; }
    int interval() { return interval; }
    int maxHits() { return maxHits; }
    long untilTick() { return untilTick; }
    ToDoubleBiFunction<Native950BossFight.Landing, Native950BossRandom> lifePoints() { return lifePoints; }
    Native950BossAttack.Type type() { return type; }
    Native950BossAttack.Hardness hardness() { return hardness; }
    Predicate<Player> clearWhen() { return clearWhen; }
    Consumer<Native950BossFight.Landing> onTick() { return onTick; }
    Consumer<Native950BossFight.Landing> onExpire() { return onExpire; }
    Stacking stacking() { return stacking; }
    String effect() { return effect; }
    boolean freedomClears() { return freedomClears; }

    @Override public String toString() { return "Native950BossDot[" + key + " every " + interval + " ticks, " + type + "]"; }
}
