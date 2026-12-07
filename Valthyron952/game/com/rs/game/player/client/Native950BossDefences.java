package com.rs.game.player.client;

import java.util.ArrayList;
import java.util.List;

/**
 * BOSSES foundation (C0, complete data class + pure apply): the defences of one boss NPC form (FOUNDATION 2.7).
 * Immutable; scripts swap it with {@code fight.setDefences} on every form change.
 *
 * <p><b>Order</b> for a player -> boss hit ({@code Native950BossCombat.damageEncounter}, combat-mechanics):
 * {@code Native950QuestHooks.damage} -> <b>style immunity</b> -> <b>NPC prayer</b> -> {@code encounter.incoming} (may
 * absorb) -> <b>soft cap</b> -> <b>hard cap</b> -> shared-HP routing -> {@code lethal} interception -> HP. The bold steps are
 * this class: {@link #beforeIncoming} (immunity, familiars, prayer), {@link #afterIncoming} (soft cap, then hard cap),
 * and {@link #apply} = both in order when no encounter adjusts the hit in between. Everything here is in LP (double)
 * and pure: nothing mutates the hit, the NPC or the player.
 *
 * <p>{@link #threshold()} is not applied by {@code apply}: it is {@code lethal()} semantics on the NPC's current HP
 * ("HP cannot drop below percent until cleared"), which the chain owns. Stun/bind/poison/drain/deflect immunities are
 * flags the chain and the combat owner read ({@code Entity.setStunImmune/setFreezeImmune} at attach, the curse and
 * deflect checks of {@code Native950CombatPrayer}).
 */
final class Native950BossDefences {
    /** Styles as {@code Native950BossFight.Incoming.style()}: 0 melee, 1 ranged, 2 magic, 3 necromancy. */
    static final int MELEE = 0, RANGED = 1, MAGIC = 2, NECROMANCY = 3, NONE = -1;
    /** Defences with nothing set. */
    static final Native950BossDefences NOTHING = builder().build();

    private final boolean[] immune;
    private final boolean immuneToFamiliars;
    private final int prayer;
    private final int hardCap, softCapThreshold;
    private final double softCapExcess;
    private final boolean stunImmune, bindImmune, poisonImmune, drainImmune, deflectImmune;
    private final int threshold;

    private Native950BossDefences(Builder b) {
        immune = b.immune.clone(); immuneToFamiliars = b.immuneToFamiliars; prayer = b.prayer;
        hardCap = b.hardCap; softCapThreshold = b.softCapThreshold; softCapExcess = b.softCapExcess;
        stunImmune = b.stunImmune; bindImmune = b.bindImmune; poisonImmune = b.poisonImmune; drainImmune = b.drainImmune;
        deflectImmune = b.deflectImmune; threshold = b.threshold;
    }

    static Builder builder() { return new Builder(); }

    static final class Builder {
        private final boolean[] immune = new boolean[4];
        private boolean immuneToFamiliars;
        private int prayer = NONE;
        private int hardCap, softCapThreshold;
        private double softCapExcess = 1.0D;
        private boolean stunImmune, bindImmune, poisonImmune, drainImmune, deflectImmune;
        private int threshold;
        private final List<String> problems = new ArrayList<String>();

        private Builder() { }
        /** 0..3: damage of that style becomes 0 (KQ form 1: ranged+magic). */
        Builder immune(int... styles) {
            if (styles == null) { problems.add("immune(null)"); return this; }
            for (int s : styles) { if (s < 0 || s > 3) problems.add("immune style must be 0..3: " + s); else immune[s] = true; }
            return this;
        }
        Builder immuneToFamiliars(boolean on) { this.immuneToFamiliars = on; return this; }
        /** NPC protection prayer, 100 % of that style; must equal the form's head icon (R1) when it has one. */
        Builder prayer(int style) { if (style < NONE || style > 3) problems.add("prayer style must be -1..3: " + style); this.prayer = style; return this; }
        /** Per-hit cap after all modifiers (wiki "Damage cap"). */
        Builder hardCap(int lifePoints) { if (lifePoints <= 0) problems.add("hardCap must be positive: " + lifePoints); this.hardCap = lifePoints; return this; }
        Builder softCap(int thresholdLifePoints, double excessMultiplier) {
            if (thresholdLifePoints <= 0) problems.add("softCap threshold must be positive: " + thresholdLifePoints);
            if (!(excessMultiplier >= 0.0D && excessMultiplier < 1.0D)) problems.add("softCap excess multiplier must be in [0,1): " + excessMultiplier);
            this.softCapThreshold = thresholdLifePoints; this.softCapExcess = excessMultiplier; return this;
        }
        Builder stunImmune(boolean on) { this.stunImmune = on; return this; }
        Builder bindImmune(boolean on) { this.bindImmune = on; return this; }
        Builder poisonImmune(boolean on) { this.poisonImmune = on; return this; }
        Builder drainImmune(boolean on) { this.drainImmune = on; return this; }
        Builder deflectImmune(boolean on) { this.deflectImmune = on; return this; }
        /** HP cannot drop below percent until cleared; lethal() semantics. */
        Builder threshold(int percent) { if (percent < 1 || percent > 99) problems.add("threshold percent must be 1..99: " + percent); this.threshold = percent; return this; }

        Native950BossDefences build() {
            List<String> errors = new ArrayList<String>(problems);
            if (hardCap > 0 && softCapThreshold > 0 && softCapThreshold >= hardCap) errors.add("softCap threshold " + softCapThreshold + " must be below hardCap " + hardCap);
            if (!errors.isEmpty()) throw new IllegalArgumentException("Invalid boss defences: " + errors);
            return new Native950BossDefences(this);
        }
    }

    /**
     * The pure defence order in LP, as if the encounter left the hit unchanged: immunity (style, familiars) -> NPC prayer
     * -> soft cap -> hard cap. Never negative.
     */
    double apply(Native950BossFight.Incoming hit) { return afterIncoming(beforeIncoming(hit)); }

    /** Style immunity, familiar immunity and the NPC's protection prayer, before {@code encounter.incoming}. */
    double beforeIncoming(Native950BossFight.Incoming hit) {
        if (hit == null) throw new IllegalArgumentException("null hit");
        double lp = Math.max(0.0D, hit.lifePoints());
        int style = hit.style();
        if (style >= 0 && style <= 3 && immune[style]) return 0.0D;
        if (immuneToFamiliars && hit.kind() == Native950BossFight.Kind.FAMILIAR) return 0.0D;
        if (prayer != NONE && style == prayer) return 0.0D;
        return lp;
    }

    /** Soft cap, then hard cap, after {@code encounter.incoming}. */
    double afterIncoming(double lifePoints) {
        double lp = Math.max(0.0D, lifePoints);
        if (softCapThreshold > 0 && lp > softCapThreshold) lp = softCapThreshold + (lp - softCapThreshold) * softCapExcess;
        if (hardCap > 0 && lp > hardCap) lp = hardCap;
        return lp;
    }

    boolean immune(int style) { return style >= 0 && style <= 3 && immune[style]; }
    boolean immuneToFamiliars() { return immuneToFamiliars; }
    /** The protected style, or -1. */
    int prayer() { return prayer; }
    /** 0 = none. */
    int hardCap() { return hardCap; }
    /** 0 = none. */
    int softCapThreshold() { return softCapThreshold; }
    double softCapExcess() { return softCapExcess; }
    boolean stunImmune() { return stunImmune; }
    boolean bindImmune() { return bindImmune; }
    boolean poisonImmune() { return poisonImmune; }
    boolean drainImmune() { return drainImmune; }
    boolean deflectImmune() { return deflectImmune; }
    /** Percent, 0 = none. */
    int threshold() { return threshold; }
}
