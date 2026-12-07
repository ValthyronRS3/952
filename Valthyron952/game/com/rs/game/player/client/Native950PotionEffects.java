package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.utils.Utils;

/**
 * Wiki-audited potion mechanics shared by {@code Pots} and the native Drink route.
 *
 * <p>Every number here is cited in {@code reports/top50-potions-audit-2026-09-20.md}. The pure
 * formulas are static and player-free so {@code Native950PotionFormulasTest} can pin them without a
 * cache; the player-facing helpers own the small pieces of state the legacy {@code Player} timers
 * never carried (overload tier, renewal dose total, adrenaline cooldown).
 *
 * <ul>
 * <li>Boosts are {@code floor(base x percent) + flat} on the BASE level ("Temporary skill boost":
 * the boost rounds down; every "Combat Potion Boost Table" is indexed by base level). A boost never
 * lowers a higher active boost ("only the higher boost counts").</li>
 * <li>Restores raise a drained level by the same shape, never above the base.</li>
 * <li>Timed effects run 6 minutes (600 ticks); overload variants reapply every 15 s (25 ticks); the
 * "about to wear off" warning is 15 s before expiry (Overload, Antifire, Super antipoison).</li>
 * <li>Drinking is one potion per 3 ticks ("Tick manipulation": "Food and potions can normally be
 * consumed once every 3 ticks"). The gate is wall-clock: 1,500 ms refuses the second tick after a
 * sip (1,200 ms) and accepts the third (1,800 ms) regardless of scheduler jitter.</li>
 * <li>Adrenaline potions share one 120 s cooldown and are refused at full adrenaline.</li>
 * <li>Persistent effects survive death ("Potions", 13 November 2023) and log-out ("Prayer renewal":
 * "The effect timer depletes while logged out").</li>
 * </ul>
 */
public final class Native950PotionEffects {

    public static final long DRINK_DELAY_MILLIS = 1500;
    /** Six minutes. The Player tick decrements after applying, so the field starts at +1. */
    public static final int EFFECT_TICKS = 600;
    /** Arcane cauldron 60 minutes plus up to 2 minutes from incense. */
    public static final int MAX_TIMER_TICKS = 6201;
    public static final int OVERLOAD_REAPPLY_TICKS = 25;
    public static final int WARNING_TICKS = 25;
    public static final long ADRENALINE_COOLDOWN_MILLIS = 120_000;
    public static final long MINUTE = 60_000;
    public static final int EXTREME_SKILLING_XP_STEP = 150_000, EXTREME_SKILLING_MAX = 17;

    public static final int OVERLOAD = 0, SUPREME = 1, ELDER = 2;
    private static final int[] OVERLOAD_PERCENT = {15, 16, 17};
    private static final int[] OVERLOAD_FLAT = {3, 4, 5};
    public static final int[] OVERLOAD_SKILLS =
            {Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.RANGE, Skills.MAGIC, Skills.NECROMANCY};
    /** "Restore potion": Defence, Attack, Strength, Magic, Constitution, Ranged and Necromancy. */
    public static final int[] RESTORE_SKILLS = {Skills.ATTACK, Skills.DEFENCE, Skills.STRENGTH, Skills.HITPOINTS,
            Skills.RANGE, Skills.MAGIC, Skills.NECROMANCY};
    /** "Super restore": all stats (life points are separate and untouched). */
    public static final int[] ALL_SKILLS = allSkills();

    private static final String OVERLOAD_TIER = "n950.overloadTier", RENEWAL_TOTAL = "n950.renewalTotal",
            ADRENALINE_COOLDOWN = "n950.adrenalineCooldown", GUTHIX_COOLDOWN = "n950.guthixRestCooldown";

    public static final String OVERLOAD_WARNING = "<col=EB2F2F>The effects of overload are about to wear off.";
    public static final String OVERLOAD_EXPIRED = "<col=EB2F2F>The effects of overload have worn off, and you feel normal again.";
    public static final String ANTIFIRE_WARNING = "<col=EB2F2F>Your resistance to dragonfire is about to run out.";
    public static final String ANTIFIRE_EXPIRED = "<col=EB2F2F>Your resistance to dragonfire has run out.";
    /** "Antipoison++": "If your antipoison is about to run out, you'll get the message: ...". */
    public static final String ANTIPOISON_WARNING = "Your immunity to poison is about to expire.";
    /** The wiki records no expiry line for antipoison; this keeps the 910 server's wording. */
    public static final String ANTIPOISON_EXPIRED = "Your immunity to poison has expired.";

    private Native950PotionEffects() { }

    private static int[] allSkills() {
        int[] skills = new int[Skills.SKILL_COUNT];
        for (int i = 0; i < skills.length; i++) skills[i] = i;
        return skills;
    }

    // ------------------------------------------------------------------ pure formulas

    /** {@code floor(base x percent/100) + flat}; the wiki's boost, drain and restore amount. */
    public static int amount(int base, int percent, int flat) {
        return Math.max(0, base) * percent / 100 + flat;
    }

    /** New level after a boost: the base plus the boost, never below the level already held. */
    public static int boost(int current, int base, int percent, int flat) {
        int boosted = Math.min(current, base) + amount(base, percent, flat);
        return Math.max(current, boosted);
    }

    /** New level after a drain of {@code percent/flat} of the base level, floored at 0. */
    public static int drain(int current, int base, int percent, int flat) {
        return Math.max(0, current - amount(base, percent, flat));
    }

    /** New level after a restore: up by the amount, never above the base, never down. */
    public static int restore(int current, int base, int percent, int flat) {
        if (current >= base) return current;
        return Math.min(base, current + amount(base, percent, flat));
    }

    /**
     * Extreme skilling potions (hunter, divination, invention, runecrafting) are indexed by total
     * skill XP, not by level: "Every 150,000 XP increases the boost by 1 level", to "+17 boost at
     * 2,550,000 XP" ("Template:Extreme Skilling Potion Boost Table" and its elite-skill sibling,
     * rendered by every extreme skilling potion page). The same XP step drives extreme cooking; all
     * five now run on {@link Native950PotionBuffs}'s timed non-combat boost, which holds the boost
     * for six minutes and then resets it to the base level.
     */
    public static int extremeSkillingBoost(double totalXp) {
        return (int) Math.max(0, Math.min(EXTREME_SKILLING_MAX, (long) (totalXp / EXTREME_SKILLING_XP_STEP)));
    }

    /**
     * The {@code HERBIVORE} donation perk: "Increases Herblore experience 25% and extends potion
     * timers 200%." The 910 effects doubled {@code addFireImmune}/{@code addPoisonImmune} and the
     * aggression timer; the rewritten wiki-accurate effects dropped it, so a paying player's perk
     * silently stopped working on antifire, antipoison and Guthix rest. It is reinstated here as one
     * central multiplier over the wall-clock immunities and the buffs added this round.
     *
     * <p>Overload and prayer renewal are deliberately NOT doubled: their reapplication cadence and
     * the renewal's no-drift restore schedule are keyed to the six-minute (600-tick) dose, and
     * lengthening them would need the dose length carried in the save envelope. Stated in the report.
     */
    public static long duration(Player p, long millis) {
        return (p != null && herbivore(p) ? millis * 2 : millis) + (p == null ? 0 : Native950FiremakingIncense.potionExtensionTicks(p, (int) Math.min(Integer.MAX_VALUE, millis / 600)) * 600L); // SKILLS15 firemaking: lantadyme incense +30 s per potency on potions of 6 minutes or more
    }

    /** {@link #duration(Player, long)} for a tick count. */
    public static int durationTicks(Player p, int ticks) {
        return (p != null && herbivore(p) ? ticks * 2 : ticks) + (p == null ? 0 : Native950FiremakingIncense.potionExtensionTicks(p, ticks)); // SKILLS15 firemaking: lantadyme incense
    }

    private static boolean herbivore(Player p) {
        try {
            return p.getPerkManager() != null
                    && p.getPerkManager().hasPerkActive(com.rs.game.player.PerkManager.DonationPerk.HERBIVORE);
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    public static int overloadPercent(int tier) { return OVERLOAD_PERCENT[tier]; }
    public static int overloadFlat(int tier) { return OVERLOAD_FLAT[tier]; }

    /** Prayer or Summoning points: {@code floor(level x perLevel + flat)} (Module:Prayer restore comparison). */
    public static int points(int level, double perLevel, double flat) {
        return (int) Math.floor(level * perLevel + flat);
    }

    /** Prayer renewal (4.3L + 120) or super prayer renewal (4.7L + 130.5) points over six minutes. */
    public static int renewalTotal(int prayerLevel, boolean superRenewal) {
        return superRenewal ? points(prayerLevel, 4.7, 130.5) : points(prayerLevel, 4.3, 120);
    }

    /**
     * Points due on the tick where {@code remaining} ticks are left (EFFECT_TICKS+1 down to 2): the
     * cumulative schedule {@code floor(total x elapsed / 600)} stepped once, so the whole dose lands
     * exactly once over the six minutes with no drift.
     */
    public static int renewalDue(int total, int remaining) {
        int elapsed = EFFECT_TICKS + 2 - remaining;
        if (total <= 0 || elapsed < 1 || elapsed > EFFECT_TICKS) return 0;
        return (int) ((long) total * elapsed / EFFECT_TICKS - (long) total * (elapsed - 1) / EFFECT_TICKS);
    }

    // ------------------------------------------------------------------ overload

    public static int overloadTier(Player p) {
        Object tier = p.getTemporaryAttributtes().get(OVERLOAD_TIER);
        return tier instanceof Integer ? Math.max(OVERLOAD, Math.min(ELDER, (Integer) tier)) : OVERLOAD;
    }

    /** Starts (or refreshes: the latest dose wins) a six-minute overload of the given tier. */
    public static void startOverload(Player p, int tier) {
        p.getTemporaryAttributtes().put(OVERLOAD_TIER, tier);
        p.setOverloadDelay(EFFECT_TICKS + 1);
    }

    /** Restores a running overload with {@code remaining} ticks left (relogin). */
    public static void resumeOverload(Player p, int tier, int remaining) {
        p.getTemporaryAttributtes().put(OVERLOAD_TIER, tier);
        p.setOverloadDelay(Math.max(1, Math.min(MAX_TIMER_TICKS, remaining)));
    }

    /** The 15-second reapplication: every combat stat to base + boost, a higher boost kept. */
    public static void applyOverload(Player p) {
        int tier = overloadTier(p);
        for (int skill : OVERLOAD_SKILLS) {
            int current = p.getSkills().getLevel(skill), base = p.getSkills().getLevelForXp(skill);
            p.getSkills().set(skill, boost(current, base, overloadPercent(tier), overloadFlat(tier)));
        }
    }

    /** Expiry: boosts removed completely ("Once the overload wears off, the boosts are completely removed"). */
    public static void endOverload(Player p) {
        if (!p.isDead())
            for (int skill : OVERLOAD_SKILLS) {
                int current = p.getSkills().getLevel(skill), base = p.getSkills().getLevelForXp(skill);
                if (current > base) p.getSkills().set(skill, base);
            }
        p.getTemporaryAttributtes().remove(OVERLOAD_TIER);
        p.setOverloadDelay(0);
    }

    // ------------------------------------------------------------------ prayer renewal

    public static void startRenewal(Player p, boolean superRenewal) {
        resumeRenewal(p, renewalTotal(p.getSkills().getLevelForXp(Skills.PRAYER), superRenewal), EFFECT_TICKS + 1);
    }

    public static void resumeRenewal(Player p, int total, int remaining) {
        p.getTemporaryAttributtes().put(RENEWAL_TOTAL, total);
        p.setPrayerRenewalDelay(Math.max(1, Math.min(MAX_TIMER_TICKS, remaining)));
    }

    public static int renewalTotal(Player p) {
        Object total = p.getTemporaryAttributtes().get(RENEWAL_TOTAL);
        return total instanceof Integer ? (Integer) total : 0;
    }

    /** What the Player tick restores this tick; a legacy dose without a recorded total keeps 1/tick. */
    /** Consecutive six-minute doses retain the same point-per-tick rate throughout a cauldron timer. */
    public static int renewalDueExtended(int total, int remaining) {
        if (remaining < 2 || remaining > MAX_TIMER_TICKS) return 0;
        int withinDose = 2 + (remaining - 2) % EFFECT_TICKS;
        return renewalDue(total, withinDose);
    }

    public static int renewalDue(Player p) {
        int total = renewalTotal(p);
        return total <= 0 ? 1 : renewalDueExtended(total, p.getPrayerRenewalDelay());
    }

    public static void endRenewal(Player p) {
        p.getTemporaryAttributtes().remove(RENEWAL_TOTAL);
        p.setPrayerRenewalDelay(0);
    }

    // ------------------------------------------------------------------ adrenaline

    public static long adrenalineCooldownExpiry(Player p) {
        Object expiry = p.getTemporaryAttributtes().get(ADRENALINE_COOLDOWN);
        return expiry instanceof Long ? (Long) expiry : 0;
    }

    public static void setAdrenalineCooldownExpiry(Player p, long expiry) {
        if (expiry <= Utils.currentTimeMillis()) p.getTemporaryAttributtes().remove(ADRENALINE_COOLDOWN);
        else p.getTemporaryAttributtes().put(ADRENALINE_COOLDOWN, expiry);
    }

    /** Native adrenaline in tenths of a percent, or the legacy special bar for a 910 player. */
    public static int adrenalineTenths(Player p) {
        return p.isNative950() ? Native950Abilities.adrenaline(p) : p.getCombatDefinitions().getSpecialAttackPercentage() * 10;
    }

    /** Why an adrenaline potion cannot be drunk now, or null. */
    public static String adrenalineRefusal(Player p) {
        long remaining = adrenalineCooldownExpiry(p) - Utils.currentTimeMillis();
        if (remaining > 0) return "You may only drink an adrenaline potion once every two minutes (" + ((remaining + 999) / 1000) + "s left).";
        if (adrenalineTenths(p) >= 1000) return "You already have full adrenaline.";
        return null;
    }

    /** Adds {@code percent} adrenaline and starts the shared two-minute cooldown. */
    public static void drinkAdrenaline(Player p, int percent) {
        addAdrenaline(p, percent);
        setAdrenalineCooldownExpiry(p, Utils.currentTimeMillis() + ADRENALINE_COOLDOWN_MILLIS);
    }

    public static void addAdrenaline(Player p, int percent) {
        if (p.isNative950()) Native950Abilities.setAdrenaline(p, Native950Abilities.adrenaline(p) + percent * 10);
        else p.getCombatDefinitions().restoreSpecialAttack(percent);
    }

    /** Adrenaline renewal: 4% per tick for 10 ticks (40% in all), stopping early on logout. */
    public static void adrenalineRenewal(final Player p) {
        setAdrenalineCooldownExpiry(p, Utils.currentTimeMillis() + ADRENALINE_COOLDOWN_MILLIS);
        WorldTasksManager.schedule(new WorldTask() {
            int ticks = 10;
            @Override public void run() {
                if (ticks-- <= 0 || p.hasFinished() || !p.isActive()) { stop(); return; }
                addAdrenaline(p, 4);
            }
        }, 0, 0);
    }

    // ------------------------------------------------------------------ Guthix rest

    public static long guthixCooldownExpiry(Player p) {
        Object expiry = p.getTemporaryAttributtes().get(GUTHIX_COOLDOWN);
        return expiry instanceof Long ? (Long) expiry : 0;
    }

    public static void startGuthixCooldown(Player p, long millis) {
        p.getTemporaryAttributtes().put(GUTHIX_COOLDOWN, Utils.currentTimeMillis() + millis);
    }

    /** Guthix rest's "about 30 seconds" of poison immunity, doubled by the HERBIVORE perk. */
    public static void guthixRestImmunity(Player p) {
        poisonImmunity(p, 30_000, false);
    }

    // ------------------------------------------------------------------ immunities

    /**
     * Cures poison and extends immunity to {@code now + millis}, never shortening a longer one
     * ("Can no longer apply a weaker anti-poison effect if a stronger effect is already active").
     */
    public static void poisonImmunity(final Player p, long requested, boolean warn) {
        p.getPoison().reset();
        final long millis = duration(p, requested);
        final long expiry = Utils.currentTimeMillis() + millis;
        if (expiry <= p.getPoisonImmune()) return;
        p.setPoisonImmune(expiry);
        if (warn) warn(p, millis, ANTIPOISON_WARNING, ANTIPOISON_EXPIRED, new Expiry() {
            public long get() { return p.getPoisonImmune(); } });
    }

    /** Antifire (partial) or super antifire (full) for {@code millis}; the latest dose wins. */
    public static void antifire(final Player p, long requested, boolean full) {
        final long millis = duration(p, requested);
        final long expiry = Utils.currentTimeMillis() + millis;
        if (full) p.addSuperAntiFire(millis); else p.addFireImmune(millis);
        Expiry field = full ? new Expiry() { public long get() { return p.getSuperAntiFire(); } }
                : new Expiry() { public long get() { return p.getFireImmune(); } };
        if (Math.abs(field.get() - expiry) > 50) return; // another source owns the field
        warn(p, millis, ANTIFIRE_WARNING, ANTIFIRE_EXPIRED, field);
    }

    interface Expiry { long get(); }

    /**
     * Relogin: {@link Native950PotionTimers} restored the antifire, super antifire and poison
     * immunity expiries correctly, but their "about to run out" lines are ordinary scheduled tasks
     * that do not survive a logout, so a player who logged back in mid-effect got no warning at all.
     * Called once at the end of the tag-19 restore.
     */
    public static void rearmWarnings(final Player p) {
        if (p == null) return;
        long now = Utils.currentTimeMillis();
        if (p.getFireImmune() > now)
            warn(p, p.getFireImmune() - now, ANTIFIRE_WARNING, ANTIFIRE_EXPIRED, new Expiry() {
                public long get() { return p.getFireImmune(); } });
        if (p.getSuperAntiFire() > now)
            warn(p, p.getSuperAntiFire() - now, ANTIFIRE_WARNING, ANTIFIRE_EXPIRED, new Expiry() {
                public long get() { return p.getSuperAntiFire(); } });
        if (p.getPoisonImmune() > now)
            warn(p, p.getPoisonImmune() - now, ANTIPOISON_WARNING, ANTIPOISON_EXPIRED, new Expiry() {
                public long get() { return p.getPoisonImmune(); } });
    }

    /**
     * Warns 15 s before the captured expiry and again at it, unless a newer dose moved the field.
     * {@code WorldTasksManager} runs a delay-D task on the (D+1)th tick and a period-P task every
     * P+1 ticks, so the warning is scheduled at {@code ticks - 26} with period 24: it lands on tick
     * {@code ticks - 25} and the expiry line on tick {@code ticks}.
     */
    private static void warn(final Player p, long millis, final String about, final String expired, final Expiry field) {
        final long expiry = field.get();
        int ticks = (int) (millis / 600);
        if (ticks <= WARNING_TICKS) return;
        WorldTasksManager.schedule(new WorldTask() {
            boolean warned;
            @Override public void run() {
                if (p.hasFinished() || Math.abs(field.get() - expiry) > 50) { stop(); return; }
                if (!warned) { p.sendMessage(about); warned = true; return; }
                p.sendMessage(expired); stop();
            }
        }, ticks - WARNING_TICKS - 1, WARNING_TICKS - 1);
    }

    // ------------------------------------------------------------------ death

    /** Native players keep persistent potion effects through death ("Potions", 13 Nov 2023). */
    public static boolean persistsThroughDeath(Player p) {
        return p != null && p.isNative950();
    }

    /**
     * {@code Entity.reset(true)} empties the temporary attributes, which is where the overload tier,
     * the renewal dose total and the two cooldowns live, while the {@code Player} timers themselves
     * are plain fields that survive. Without this the effects that "no longer clear on death" came
     * back downgraded: an elder overload reapplied as a plain one (15% + 3 instead of 17% + 5), a
     * renewal fell back to the legacy one point per tick, and dying cleared the adrenaline cooldown.
     */
    public static Object[] snapshotAcrossReset(Player p) {
        if (!persistsThroughDeath(p)) return null;
        // Slots 0..3 are this class's own state; slot 4 is the whole Native950PotionBuffs block,
        // whose timers live in the same temporary attributes and are just as persistent.
        return new Object[] {p.getTemporaryAttributtes().get(OVERLOAD_TIER), p.getTemporaryAttributtes().get(RENEWAL_TOTAL),
                p.getTemporaryAttributtes().get(ADRENALINE_COOLDOWN), p.getTemporaryAttributtes().get(GUTHIX_COOLDOWN),
                Native950PotionBuffs.snapshot(p), Native950FeatureState.snapshotAcrossReset(p), Native950QuestProgress.snapshotAcrossReset(p),
                Native950QuestIngredients.snapshotAcrossReset(p)};
    }

    /** Puts back what {@link #snapshotAcrossReset} kept, for the timers that are still running. */
    public static void restoreAfterReset(Player p, Object[] kept) {
        try { restoreAfterResetKept(p, kept); } finally { Native950WeaponPoison.afterReset(p); } // SKILLS11P2 herblore: death clears the weapon poison timer
    }
    private static void restoreAfterResetKept(Player p, Object[] kept) {
        if (kept == null) return;
        if (kept[0] instanceof Integer && p.getOverloadDelay() > 0) p.getTemporaryAttributtes().put(OVERLOAD_TIER, kept[0]);
        if (kept[1] instanceof Integer && p.getPrayerRenewalDelay() > 0) p.getTemporaryAttributtes().put(RENEWAL_TOTAL, kept[1]);
        if (kept[2] instanceof Long) setAdrenalineCooldownExpiry(p, (Long) kept[2]);
        if (kept[3] instanceof Long && (Long) kept[3] > Utils.currentTimeMillis()) p.getTemporaryAttributtes().put(GUTHIX_COOLDOWN, kept[3]);
        if (kept.length > 4 && kept[4] instanceof Object[]) Native950PotionBuffs.restoreSnapshot(p, (Object[]) kept[4]);
        // Every other stream's saved feature tags live in the same cleared map; carry them too.
        if (kept.length > 5) Native950FeatureState.restoreAfterReset(p, kept[5]);
        // QUESTS100 (FRAMEWORK P14): the quest rows live in the same cleared map; a legacy death path must not checkpoint zero rows.
        if (kept.length > 6) Native950QuestProgress.restoreAfterReset(p, kept[6]);
        // QUESTS100: Cook's Assistant's hopper/flour bin (the saved MILL field is rebuilt from it at every capture).
        if (kept.length > 7) Native950QuestIngredients.restoreAfterReset(p, kept[7]);
    }
}
