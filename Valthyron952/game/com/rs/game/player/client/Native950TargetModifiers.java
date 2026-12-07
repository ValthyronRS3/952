package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.utils.Utils;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.LongSupplier;

/**
 * SKILLS11P2 magic - SHARED CAPABILITY: ONE per-target modifier API for creatures (hexes and other debuffs).
 *
 * <p>Three statistics can be modified on a creature, each read by one marked hook in Native950MeleeCombat:
 * <ul>
 *   <li>{@link Stat#HIT_CHANCE} - the creature's chance to hit a player (the npc swing's accuracy roll);</li>
 *   <li>{@link Stat#DAMAGE_DEALT} - the damage the creature deals (scriptedNpcHit, before prayers' reflection);</li>
 *   <li>{@link Stat#DAMAGE_TAKEN} - the damage the creature receives from every source (Native950MeleeCombat.damage).</li>
 * </ul>
 * Effects belong to a <b>family</b>. Within a family only the strongest active member applies (wiki <i>Stagger</i>: "It
 * does not stack with Confuse, although a target may suffer from both at the same time"; <i>Vulnerability</i>: "the two
 * spells do not stack; Vulnerability has the higher priority"; <i>Weaken</i> patch 31 Oct 2022: "Now only the most powerful
 * debuff will be applied"); recasting a member refreshes its own timer ("It can be cast again on the same target at any time
 * to refresh the duration"). Different families multiply (APPROX (wiki silent): e.g. Smoke Rush's 5% and Confuse's 5%).
 * Boss-framework encounters read the same effects. Spell-specific refusal rules are owned by {@link Native950Hexes}.
 *
 * <p>Other skills may READ this API; nobody adds a second debuff mechanism (AGENT-BRIEF ownership matrix).
 */
public final class Native950TargetModifiers {
    private Native950TargetModifiers() { }

    public enum Stat { HIT_CHANCE, DAMAGE_DEALT, DAMAGE_TAKEN, CRITICAL_DAMAGE }

    /** Hex families (standard spellbook) and the two Ancient debuff families. */
    public static final String HEX_ACCURACY = "hex-accuracy", HEX_DAMAGE = "hex-damage", HEX_VULNERABILITY = "hex-vulnerability",
            ANCIENT_SMOKE = "ancient-smoke", ANCIENT_SHADOW = "ancient-shadow", SMOKE_CLOUD = "smoke-cloud";

    static final class Effect {
        final Stat stat; final double factor; final long until;
        Effect(Stat stat, double factor, long until) { this.stat = stat; this.factor = factor; this.until = until; }
    }

    /** family -> member -> effect, per creature; weak so a despawned creature's row goes with it. */
    private static final Map<NPC, Map<String, Map<String, Effect>>> EFFECTS = new WeakHashMap<NPC, Map<String, Map<String, Effect>>>();
    /** Wall clock in milliseconds (the pass-1 Ancient debuffs' clock); acceptance programs may pin it. */
    static volatile LongSupplier clock = Utils::currentTimeMillis;
    static long now() { return clock.getAsLong(); }

    /** Applies (or refreshes) one member of a family on a creature for {@code millis}. */
    public static synchronized void apply(NPC npc, String family, String member, Stat stat, double factor, long millis) {
        if (npc == null || npc.isDead() || npc.hasFinished() || millis <= 0) return;
        Map<String, Map<String, Effect>> families = EFFECTS.get(npc);
        if (families == null) EFFECTS.put(npc, families = new HashMap<String, Map<String, Effect>>());
        Map<String, Effect> members = families.get(family);
        if (members == null) families.put(family, members = new HashMap<String, Effect>());
        members.put(member, new Effect(stat, factor, now() + millis));
    }

    /** True while {@code member} of {@code family} is active on the creature. */
    public static synchronized boolean active(NPC npc, String family, String member) {
        Effect e = effect(npc, family, member);
        return e != null && e.until > now() && live(npc);
    }
    /** True while any member of {@code family} is active. */
    public static synchronized boolean active(NPC npc, String family) {
        Map<String, Map<String, Effect>> families = live(npc) ? EFFECTS.get(npc) : null;
        Map<String, Effect> members = families == null ? null : families.get(family);
        if (members == null) return false;
        long t = now();
        for (Effect e : members.values()) if (e.until > t) return true;
        return false;
    }
    /** Milliseconds left on one member, 0 when inactive. */
    public static synchronized long remaining(NPC npc, String family, String member) {
        Effect e = effect(npc, family, member);
        return e == null || !live(npc) ? 0 : Math.max(0, e.until - now());
    }
    private static Effect effect(NPC npc, String family, String member) {
        Map<String, Map<String, Effect>> families = live(npc) ? EFFECTS.get(npc) : null;
        Map<String, Effect> members = families == null ? null : families.get(family);
        return members == null ? null : members.get(member);
    }

    /** The combined factor of one statistic: the strongest active member of each family, families multiplied. */
    public static synchronized double factor(NPC npc, Stat stat) {
        Map<String, Map<String, Effect>> families = live(npc) ? EFFECTS.get(npc) : null;
        if (families == null) return 1D;
        long t = now();
        double product = 1D;
        for (Map<String, Effect> members : families.values()) {
            double best = 1D;
            for (Effect e : members.values()) {
                if (e.stat != stat || e.until <= t) continue;
                if (Math.abs(e.factor - 1D) > Math.abs(best - 1D)) best = e.factor;
            }
            product *= best;
        }
        return product;
    }

    public static synchronized void clear(NPC npc) { EFFECTS.remove(npc); }

    /** A dead or removed creature cannot retain debuffs when its entity is later reused. */
    private static boolean live(NPC npc) {
        if (npc == null) return false;
        if (!npc.isDead() && !npc.hasFinished()) return true;
        EFFECTS.remove(npc); return false;
    }

    // ------------------------------------------------------------------ Native950MeleeCombat hooks

    /** A creature's chance to hit a player, after its debuffs. */
    public static double hitChance(NPC npc, double chance) { return chance * factor(npc, Stat.HIT_CHANCE); }
    /** Damage a creature deals (engine units), floored, after its debuffs. */
    public static int damageDealt(NPC npc, int damage) {
        if (damage <= 0) return damage;
        double f = factor(npc, Stat.DAMAGE_DEALT);
        return f == 1D ? damage : (int) Math.floor(damage * f);
    }
    /** Damage a creature receives (engine units), after its debuffs. APPROX (wiki silent): rounded half up to the engine unit. */
    public static int damageTaken(NPC npc, int damage) {
        if (damage <= 0 || npc == null) return damage;
        double f = factor(npc, Stat.DAMAGE_TAKEN);
        return f == 1D ? damage : (int) Math.min(Integer.MAX_VALUE, Math.round(damage * f));
    }
}
