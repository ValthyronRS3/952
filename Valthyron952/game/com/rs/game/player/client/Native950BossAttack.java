package com.rs.game.player.client;

import com.rs.game.Hit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.ToDoubleBiFunction;

/**
 * BOSSES foundation (C0, complete data class): one boss attack (FOUNDATION 2.5). Immutable; usually built by
 * {@code Native950BossAttacks} from {@code R/bosses/<key>/attacks.tsv}, where every number carries a wiki citation.
 * The damage chain ({@code Native950BossDamage}, combat-mechanics) reads it; this class only holds and validates it.
 *
 * <p>Validation ({@link Builder#build()}): {@code 0 <= min <= max <= 32,767} LP ({@code oversized()}: {@code <= 1,000,000});
 * a name; hardness required for TYPELESS and refused for every other type; prayer effectiveness in [0,1] (default 0.5
 * for melee/ranged/magic/necromancy, forced 0 for TYPELESS - an explicit non-zero value on a typeless attack is refused);
 * TYPELESS accuracy defaults to ALWAYS and a ROLLed typeless attack must name its defence type; dragonfire only on MAGIC;
 * deflect defaults to true for typed attacks and is refused on TYPELESS; the hitsplat look must agree with the type;
 * NECROMANCY attacks are refused while {@link #NECROMANCY_AFFINITY_CITED} is false (step 2 of the chain needs the
 * wiki's NPC-necromancy affinity rule first); typed effects need positive durations/amounts; splash radius >= 0 and a
 * falloff fraction only with {@link Splash#FALLOFF}.
 */
final class Native950BossAttack {
    enum Type { MELEE, RANGED, MAGIC, NECROMANCY, TYPELESS }
    /** TYPELESS only; no default: the dossier must choose (wiki "Hitsplat"). */
    enum Hardness { SOFT, HARD }
    /** TYPELESS defaults to ALWAYS; a rolled typeless attack names its defence type. */
    enum Accuracy { ROLL, ALWAYS }
    enum Splash { NONE, SAME, SPLIT_EVENLY, FALLOFF }
    /** When accuracy, roll and prayer are evaluated; LANDING unless the dossier cites otherwise. */
    enum Resolve { LANDING, LAUNCH }
    enum Bypass { LIFE_SIGNS, IMMORTALITY }
    /** Prayer effectiveness constants: the fraction of the protected damage a matching protection prayer removes. */
    static final double HALVES = 0.5, BLOCKS = 1.0, IGNORES = 0.0;
    /** Hitsplat display bound of one hit in LP; {@code oversized()} lifts the validation limit to {@link #OVERSIZED_MAX}. */
    static final int DISPLAY_MAX = 32767, OVERSIZED_MAX = 1000000;
    /**
     * Step 2 of the chain refuses necromancy-typed NPC attacks until a dossier cites the wiki's affinity rule for them
     * (combat-mechanics flips this with the citation).
     */
    static final boolean NECROMANCY_AFFINITY_CITED = true; // Affinity oldid37010736: player affinity against Necromancy is60 for all armour mixes.

    /** One typed on-land shortcut ({@code binds}, {@code stuns}, {@code drains}, {@code poisons}, ...). */
    static final class Effect {
        enum Kind { BIND, STUN, DRAIN, POISON, ADRENALINE, DEFENSIVE_RESET }
        final Kind kind; final int value, skill;
        private Effect(Kind kind, int value, int skill) { this.kind = kind; this.value = value; this.skill = skill; }
        @Override public String toString() { return kind + (kind == Kind.DRAIN ? "(" + skill + ":" + value + ")" : "(" + value + ")"); }
    }

    private final Type type;
    private final String name;
    private final int minLifePoints, maxLifePoints;
    private final boolean rangeGiven;
    private final ToDoubleBiFunction<Native950BossFight.Landing, Native950BossRandom> lifePoints;
    private final Hardness hardness;
    private final double prayer;
    private final boolean prayerModifiers;
    private final String dragonfireTier;
    private final Accuracy accuracy;
    private final int accuracyValue, defenceType;
    private final Resolve resolve;
    private final int splashRadius;
    private final Splash splash;
    private final double falloffPerTile;
    private final List<Consumer<Native950BossFight.Landing>> onLand;
    private final List<Effect> effects;
    private final Native950BossAttack onMiss;
    private final boolean instakill;
    private final Set<Bypass> bypass;
    private final boolean deflectable;
    private final List<Native950PlayerDefensives.Interaction> interactions;
    private final Hit.HitLook look;
    private final boolean blockAnimation, oversized, landsAfterDeath, allowLobby;
    private final int telegraphTicks;

    private Native950BossAttack(Builder b) {
        type = b.type; name = b.name; minLifePoints = b.min; maxLifePoints = b.max; rangeGiven = b.rangeGiven; lifePoints = b.lifePoints;
        hardness = b.hardness; prayer = b.prayer; prayerModifiers = b.prayerModifiers; dragonfireTier = b.dragonfireTier;
        accuracy = b.accuracy; accuracyValue = b.accuracyValue; defenceType = b.defenceType; resolve = b.resolve;
        splashRadius = b.splashRadius; splash = b.splash; falloffPerTile = b.falloffPerTile;
        onLand = Collections.unmodifiableList(new ArrayList<Consumer<Native950BossFight.Landing>>(b.onLand));
        effects = Collections.unmodifiableList(new ArrayList<Effect>(b.effects));
        onMiss = b.onMiss; instakill = b.instakill;
        bypass = Collections.unmodifiableSet(b.bypass.isEmpty() ? EnumSet.noneOf(Bypass.class) : EnumSet.copyOf(b.bypass));
        deflectable = b.deflectable; interactions = Collections.unmodifiableList(new ArrayList<Native950PlayerDefensives.Interaction>(b.interactions));
        look = b.look; blockAnimation = b.blockAnimation; oversized = b.oversized; landsAfterDeath = b.landsAfterDeath; allowLobby = b.allowLobby;
        telegraphTicks = b.telegraphTicks;
    }

    static Builder of(Type type) { return new Builder(type); }

    static final class Builder {
        private final Type type;
        private String name;
        private int min, max;
        private boolean rangeGiven;
        private ToDoubleBiFunction<Native950BossFight.Landing, Native950BossRandom> lifePoints;
        private Hardness hardness;
        private Double prayerSet;
        private double prayer;
        private boolean prayerModifiers = true;
        private String dragonfireTier;
        private Accuracy accuracy;
        private int accuracyValue = -1, defenceType = -1;
        private Resolve resolve = Resolve.LANDING;
        private int splashRadius;
        private Splash splash = Splash.NONE;
        private double falloffPerTile;
        private final List<Consumer<Native950BossFight.Landing>> onLand = new ArrayList<Consumer<Native950BossFight.Landing>>();
        private final List<Effect> effects = new ArrayList<Effect>();
        private Native950BossAttack onMiss;
        private boolean instakill;
        private final Set<Bypass> bypass = EnumSet.noneOf(Bypass.class);
        private Boolean deflectableSet;
        private boolean deflectable;
        private final List<Native950PlayerDefensives.Interaction> interactions = new ArrayList<Native950PlayerDefensives.Interaction>();
        private Hit.HitLook look;
        private boolean blockAnimation = true, oversized, landsAfterDeath, allowLobby;
        private int telegraphTicks;
        private final List<String> problems = new ArrayList<String>();

        private Builder(Type type) {
            if (type == null) throw new IllegalArgumentException("A boss attack needs a type");
            this.type = type;
        }
        Builder name(String wikiAttackName) { this.name = wikiAttackName; return this; }
        /** Wiki LP; uniform unless {@link #lifePoints} is given. */
        Builder range(int minLifePoints, int maxLifePoints) { this.min = minLifePoints; this.max = maxLifePoints; this.rangeGiven = true; return this; }
        /** Player/landing-aware LP. */
        Builder lifePoints(ToDoubleBiFunction<Native950BossFight.Landing, Native950BossRandom> lp) {
            if (lp == null) problems.add("lifePoints(null)");
            this.lifePoints = lp; return this; }
        /** Required for TYPELESS. */
        Builder hardness(Hardness h) { if (h == null) problems.add("hardness(null)"); this.hardness = h; return this; }
        /** 0.0..1.0 of the protected damage; default 0.5 for melee/ranged/magic/necromancy, forced 0.0 for TYPELESS. */
        Builder prayer(double effectiveness) { this.prayerSet = effectiveness; return this; }
        /** +10 % items (Amulet of souls, Essence of Finality, Powder of protection), Devotion; default true. */
        Builder prayerModifiers(boolean on) { this.prayerModifiers = on; return this; }
        /** MAGIC only: {@code Native950Dragonfire} resolves protection (FOUNDATION 2.19). */
        Builder dragonfire(String tier) {
            if (tier == null || tier.trim().isEmpty()) problems.add("dragonfire tier must be named");
            this.dragonfireTier = tier; return this; }
        Builder accuracy(Accuracy mode) { if (mode == null) problems.add("accuracy(null)"); this.accuracy = mode; return this; }
        /** Overrides the profile's typed accuracy. */
        Builder accuracyValue(int accuracy) { if (accuracy <= 0) problems.add("accuracyValue must be positive: " + accuracy); this.accuracyValue = accuracy; return this; }
        /** The defence (style 0..3) a rolled TYPELESS attack is checked against. */
        Builder defenceType(int style) { if (style < 0 || style > 3) problems.add("defenceType must be 0..3: " + style); this.defenceType = style; return this; }
        Builder resolveAt(Resolve when) { if (when == null) problems.add("resolveAt(null)"); this.resolve = when; return this; }
        /** Other players around the landing tile. */
        Builder splash(int radius, Splash rule, double falloffPerTile) {
            if (rule == null) problems.add("splash rule null");
            this.splashRadius = radius; this.splash = rule; this.falloffPerTile = falloffPerTile; return this; }
        /** Runs only when the hit applied. */
        Builder onLand(Consumer<Native950BossFight.Landing> effect) { if (effect == null) problems.add("onLand(null)"); else onLand.add(effect); return this; }
        Builder binds(int ticks) { return effect(Effect.Kind.BIND, ticks, -1, "binds"); }
        Builder stuns(int ticks) { return effect(Effect.Kind.STUN, ticks, -1, "stuns"); }
        Builder drains(int skill, int levels) {
            if (skill < 0) problems.add("drains: skill must be >= 0: " + skill);
            return effect(Effect.Kind.DRAIN, levels, skill, "drains"); }
        Builder poisons(int startLp) { return effect(Effect.Kind.POISON, startLp, -1, "poisons"); }
        /** Adrenaline change in tenths (1000 = 100 %); may be negative, never zero. */
        Builder adrenaline(int tenthsDelta) {
            if (tenthsDelta == 0) problems.add("adrenaline delta 0");
            effects.add(new Effect(Effect.Kind.ADRENALINE, tenthsDelta, -1)); return this; }
        Builder defensiveReset(int cooldownTicks) { return effect(Effect.Kind.DEFENSIVE_RESET, cooldownTicks, -1, "defensiveReset"); }
        /** Telos barrage / Vorago blue bomb: a second, unavoidable hit when this one missed. */
        Builder onMiss(Native950BossAttack followUp) { if (followUp == null) problems.add("onMiss(null)"); this.onMiss = followUp; return this; }
        Builder instakill() { this.instakill = true; return this; }
        /** LIFE_SIGNS, IMMORTALITY (AoD Mark, Telos 1000 %). */
        Builder bypass(Bypass... b) {
            if (b == null) { problems.add("bypass(null)"); return this; }
            for (Bypass one : b) { if (one == null) problems.add("bypass null element"); else bypass.add(one); }
            return this; }
        /** Default true for M/R/M/N, false for TYPELESS. */
        Builder deflectable(boolean on) { this.deflectableSet = on; return this; }
        Builder interactions(Native950PlayerDefensives.Interaction... rules) {
            if (rules == null) { problems.add("interactions(null)"); return this; }
            for (Native950PlayerDefensives.Interaction r : rules) { if (r == null) problems.add("interaction null element"); else interactions.add(r); }
            return this; }
        /** Must agree with Type (source-rules test); display kind follows Type. */
        Builder look(Hit.HitLook look) { if (look == null) problems.add("look(null)"); this.look = look; return this; }
        Builder blockAnimation(boolean on) { this.blockAnimation = on; return this; }
        /** Allows max > 32,767 LP (display clamp is then an enumerated refusal reason). */
        Builder oversized() { this.oversized = true; return this; }
        /** Telegraph -> damage, asserted by obligation T. */
        Builder telegraphTicks(int ticks) { if (ticks < 0) problems.add("telegraphTicks must be >= 0: " + ticks); this.telegraphTicks = ticks; return this; }
        /**
         * A pending hit of this attack still lands when its NPC died before landing (FOUNDATION 2.5 "Delayed hits");
         * default false; a dossier citation is required to set it.
         */
        Builder landsAfterDeath(boolean on) { this.landsAfterDeath = on; return this; }
        /** Authored bounces may reach current members of the same live instance lobby. */
        Builder allowLobby(boolean on) { this.allowLobby = on; return this; }

        private Builder effect(Effect.Kind kind, int value, int skill, String what) {
            if (value <= 0) problems.add(what + " needs a positive amount: " + value);
            effects.add(new Effect(kind, value, skill));
            return this;
        }

        /** Validates and freezes the attack; throws IllegalArgumentException listing every problem (IllegalStateException for NECROMANCY). */
        Native950BossAttack build() {
            List<String> errors = new ArrayList<String>(problems);
            boolean typeless = type == Type.TYPELESS;
            if (name == null || name.trim().isEmpty()) errors.add("a boss attack needs its wiki name");
            if (!rangeGiven && lifePoints == null && !instakill) errors.add("range(...) or lifePoints(...) is required");
            int ceiling = oversized ? OVERSIZED_MAX : DISPLAY_MAX;
            if (rangeGiven && (min < 0 || min > max || max > ceiling))
                errors.add("range must satisfy 0 <= min <= max <= " + ceiling + ": " + min + ".." + max);
            if (typeless && hardness == null) errors.add("TYPELESS needs a hardness (wiki \"Hitsplat\")");
            if (!typeless && hardness != null) errors.add("hardness applies to TYPELESS only");
            if (prayerSet != null && !(prayerSet >= 0.0D && prayerSet <= 1.0D)) errors.add("prayer effectiveness must be in [0,1]: " + prayerSet);
            if (typeless && prayerSet != null && prayerSet != 0.0D) errors.add("prayer effectiveness is forced to 0 for TYPELESS");
            prayer = typeless ? IGNORES : prayerSet == null ? HALVES : prayerSet;
            if (accuracy == null) accuracy = typeless ? Accuracy.ALWAYS : Accuracy.ROLL;
            if (typeless && accuracy == Accuracy.ROLL && defenceType < 0) errors.add("a rolled TYPELESS attack must name its defenceType");
            if (dragonfireTier != null && type != Type.MAGIC) errors.add("dragonfire is MAGIC only (wiki \"Dragonfire\")");
            if (deflectableSet != null && deflectableSet && typeless) errors.add("TYPELESS damage cannot be deflected");
            deflectable = deflectableSet == null ? !typeless : deflectableSet;
            if (splash != null) {
                if (splashRadius < 0) errors.add("splash radius must be >= 0: " + splashRadius);
                if (splash == Splash.NONE && splashRadius != 0) errors.add("splash NONE takes radius 0");
                if (splash != Splash.NONE && splashRadius == 0) errors.add("splash " + splash + " needs a radius");
                if (splash == Splash.FALLOFF ? !(falloffPerTile > 0.0D && falloffPerTile <= 1.0D) : falloffPerTile != 0.0D)
                    errors.add("falloffPerTile is (0,1] with FALLOFF and 0 otherwise: " + falloffPerTile);
            }
            if (look == null) look = defaultLook(type);
            else if (!looksAgree(type, look)) errors.add("look " + look + " contradicts type " + type);
            if (!bypass.isEmpty() && !instakill && !rangeGiven && lifePoints == null) errors.add("bypass needs a damaging attack");
            if (!errors.isEmpty()) throw new IllegalArgumentException("Invalid boss attack " + name + ": " + errors);
            if (type == Type.NECROMANCY && !NECROMANCY_AFFINITY_CITED)
                throw new IllegalStateException("Necromancy-typed boss attacks are refused until the NPC necromancy affinity rule is cited (FOUNDATION 2.5 step 2): " + name);
            return new Native950BossAttack(this);
        }
    }

    /** The hitsplat look a type shows by default. */
    static Hit.HitLook defaultLook(Type type) {
        switch (type) {
            case MELEE: return Hit.HitLook.MELEE_DAMAGE;
            case RANGED: return Hit.HitLook.RANGE_DAMAGE;
            case MAGIC: return Hit.HitLook.MAGIC_DAMAGE;
            case NECROMANCY: return Hit.HitLook.MAGIC_DAMAGE; // the engine has no necromancy look; conjures use MAGIC_DAMAGE (C/Native950MeleeCombat.java:117)
            default: return Hit.HitLook.REGULAR_DAMAGE;
        }
    }

    /** True when a look is one a hit of this type may carry. */
    static boolean looksAgree(Type type, Hit.HitLook look) {
        if (look == null || type == null) return false;
        switch (type) {
            case MELEE: return look == Hit.HitLook.MELEE_DAMAGE;
            case RANGED: return look == Hit.HitLook.RANGE_DAMAGE;
            case MAGIC: return look == Hit.HitLook.MAGIC_DAMAGE || look == Hit.HitLook.UNBLOCKABLE_MAGIC_DAMAGE;
            case NECROMANCY: return look == Hit.HitLook.MAGIC_DAMAGE;
            default: return look == Hit.HitLook.REGULAR_DAMAGE || look == Hit.HitLook.UNBLOCKABLE_REGULAR_DAMAGE;
        }
    }

    // ---- accessors
    boolean allowLobby() { return allowLobby; }
    Type type() { return type; }
    String name() { return name; }
    int minLifePoints() { return minLifePoints; }
    int maxLifePoints() { return maxLifePoints; }
    boolean rangeGiven() { return rangeGiven; }
    ToDoubleBiFunction<Native950BossFight.Landing, Native950BossRandom> lifePointsFunction() { return lifePoints; }
    Hardness hardness() { return hardness; }
    double prayer() { return prayer; }
    boolean prayerModifiers() { return prayerModifiers; }
    String dragonfireTier() { return dragonfireTier; }
    boolean dragonfire() { return dragonfireTier != null; }
    Accuracy accuracy() { return accuracy; }
    /** The accuracy override, or -1 for the profile's typed wiki accuracy. */
    int accuracyValue() { return accuracyValue; }
    /** The defence style of a rolled typeless attack, or -1. */
    int defenceType() { return defenceType; }
    Resolve resolve() { return resolve; }
    int splashRadius() { return splashRadius; }
    Splash splash() { return splash; }
    double falloffPerTile() { return falloffPerTile; }
    List<Consumer<Native950BossFight.Landing>> onLand() { return onLand; }
    List<Effect> effects() { return effects; }
    Native950BossAttack onMiss() { return onMiss; }
    boolean instakill() { return instakill; }
    Set<Bypass> bypasses() { return bypass; }
    boolean bypasses(Bypass b) { return bypass.contains(b); }
    boolean deflectable() { return deflectable; }
    List<Native950PlayerDefensives.Interaction> interactions() { return interactions; }
    Hit.HitLook look() { return look; }
    boolean blockAnimation() { return blockAnimation; }
    boolean oversized() { return oversized; }
    boolean landsAfterDeath() { return landsAfterDeath; }
    int telegraphTicks() { return telegraphTicks; }
    boolean typeless() { return type == Type.TYPELESS; }
    /** The protection style this attack's type is protected by (0 melee, 1 ranged, 2 magic, 3 necromancy), -1 for typeless. */
    int style() { return type == Type.MELEE ? 0 : type == Type.RANGED ? 1 : type == Type.MAGIC ? 2 : type == Type.NECROMANCY ? 3 : -1; }

    /**
     * The rolled LP of chain step 3: the attack's {@code lifePoints} function when it has one, else a uniform integer in
     * {@code [min, max]} drawn from {@code random} (no draw when {@code min == max}).
     */
    double roll(Native950BossFight.Landing landing, Native950BossRandom random) {
        if (lifePoints != null) return lifePoints.applyAsDouble(landing, random);
        return random.between(minLifePoints, maxLifePoints);
    }

    @Override public String toString() {
        return "Native950BossAttack[" + name + " " + type + (hardness == null ? "" : "/" + hardness)
                + (rangeGiven ? " " + minLifePoints + ".." + maxLifePoints + " LP" : "") + " prayer " + prayer + "]";
    }
}
