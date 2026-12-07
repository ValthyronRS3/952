package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.utils.Utils;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Powerburst potions (RS3 wiki "Powerburst potions" and each potion page, fetched 27 Sep 2026). Drinking one
 * triggers the global two-minute powerburst cooldown ([[Powerburst potion cooldown]], debuff struct 920) and:
 * <ul>
 * <li>vitality: current and maximum life points doubled for 6 s (10 ticks), then both halved;</li>
 * <li>acceleration: Surge, Dive and Bladed Dive cooldowns reset and held at 2 ticks for 6 s;</li>
 * <li>sorcery: the next rune craft within 10 s gets a doubled runes-per-essence multiplier;</li>
 * <li>feats: familiar special moves cost no special move points for 10 s (the scroll is still used);</li>
 * <li>masterstroke: Smithing progress x10 for the next four hammer swings within 30 s;</li>
 * <li>opportunity: rockertunity multipliers doubled for 15 s.</li>
 * </ul>
 * APPROXIMATIONS/LIMITS: the last dose leaves a powerburst vial (the pages do not say); opportunity's time-sprite
 * half is not modelled because native Archaeology has no time sprites; Bladed Dive keeps its damage during
 * acceleration; timers are in-session (not saved across logout).
 */
public final class Native950Powerbursts {
    public static final int VIAL = 48960, COOLDOWN_STRUCT = 920;
    static final long TICK_MS = 600, COOLDOWN_MS = 120_000;
    public enum Kind { VITALITY(10), ACCELERATION(10), SORCERY(17), FEATS(17), MASTERSTROKE(50), OPPORTUNITY(25);
        final int ticks; Kind(int ticks) { this.ticks = ticks; } }
    /** Dose item -> {kind ordinal, doses}. Four doses, highest first, from the paired 950 cache names. */
    private static final Map<Integer, int[]> DOSES = new HashMap<>();
    private static final Map<Kind, int[]> IDS = new HashMap<>();
    static {
        ids(Kind.ACCELERATION, 49055, 49057, 49059, 49061); ids(Kind.SORCERY, 49063, 49065, 49067, 49069);
        ids(Kind.FEATS, 49071, 49073, 49075, 49077); ids(Kind.MASTERSTROKE, 49087, 49089, 49091, 49093);
        ids(Kind.VITALITY, 49095, 49097, 49099, 49101); ids(Kind.OPPORTUNITY, 50880, 50882, 50884, 50886);
    }
    private static void ids(Kind k, int... fourToOne) {
        IDS.put(k, fourToOne);
        for (int i = 0; i < 4; i++) DOSES.put(fourToOne[i], new int[]{k.ordinal(), 4 - i});
    }
    private static final Object KEY = new Object();
    private Native950Powerbursts() { }

    static final class State { long cooldownUntil; final long[] until = new long[Kind.values().length];
        int masterstrokeSwings, vitalityBonus; }
    static State state(Player p) {
        Object s = p.getTemporaryAttributtes().get(KEY);
        if (s instanceof State) return (State) s;
        State fresh = new State(); p.getTemporaryAttributtes().put(KEY, fresh); return fresh;
    }
    public static Map<Kind, int[]> families() { return Collections.unmodifiableMap(IDS); }
    public static boolean handles(int itemId) { return DOSES.containsKey(itemId); }
    static long now() { return Utils.currentTimeMillis(); }
    public static boolean active(Player p, Kind k) { return p != null && state(p).until[k.ordinal()] > now(); }
    public static long cooldownRemainingMs(Player p) { return Math.max(0, state(p).cooldownUntil - now()); }

    /** Cache identity: each dose id must still carry its powerburst name and a Drink option. */
    public static void verifyCacheBindings() {
        String[] names = {"Powerburst of vitality", "Powerburst of acceleration", "Powerburst of sorcery", "Powerburst of feats",
                "Powerburst of masterstroke", "Powerburst of opportunity"};
        for (Map.Entry<Integer, int[]> e : DOSES.entrySet()) {
            com.rs.cache.loaders.ItemDefinitions d = Native950CacheItems.definition(e.getKey());
            String want = names[e.getValue()[0]] + " (" + e.getValue()[1] + ")";
            if (d == null || !want.equals(d.name) || d.inventoryOptions == null || !"Drink".equals(d.inventoryOptions[0]))
                throw new IllegalStateException("Changed 950 powerburst " + e.getKey());
        }
        com.rs.cache.loaders.ItemDefinitions vial = Native950CacheItems.definition(VIAL);
        if (vial == null || !"Powerburst vial".equals(vial.name)) throw new IllegalStateException("Changed 950 powerburst vial");
    }

    /** The backpack "Drink" option. Returns null on success or the refusal. */
    public static String drink(Player p, int slot, int id) {
        int[] dose = DOSES.get(id);
        if (p == null || dose == null) return "That is not a powerburst.";
        if (p.isDead() || p.isLocked() || p.hasFinished()) return "You cannot drink right now.";
        Item held = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (held == null || held.getId() != id || held.getAmount() != 1) return "The item in that slot has changed.";
        State s = state(p);
        long left = s.cooldownUntil - now();
        if (left > 0) return "You must wait another " + (left + 999) / 1000 + " seconds before drinking another powerburst.";
        if (p.getPotDelay() > now()) return "You need to wait a moment before drinking again.";
        Kind k = Kind.values()[dose[0]];
        int remaining = dose[1] - 1;
        Item next = new Item(remaining > 0 ? IDS.get(k)[4 - remaining] : VIAL, 1);
        p.getInventory().getItems().set(slot, next);
        p.getInventory().refresh(slot);
        p.addPotDelay(Native950PotionEffects.DRINK_DELAY_MILLIS);
        if (!p.isCantDoDefenceEmote()) p.setNextAnimationForce(new Animation(p.isUnderCombat() ? 18003 : 18000));
        p.getPackets().sendSound(4580, 0, 1);
        s.cooldownUntil = now() + COOLDOWN_MS;
        s.until[k.ordinal()] = now() + k.ticks * TICK_MS;
        Native950BuffBar.show(p, COOLDOWN_STRUCT, (int) (COOLDOWN_MS / TICK_MS));
        apply(p, s, k);
        p.sendMessage("You drink some of your " + held.getDefinitions().getName().toLowerCase().replaceAll(" \\(\\d\\)", "") + ".");
        if (remaining == 0) p.sendMessage("You finish the last of your powerburst and are left with an empty powerburst vial.");
        return null;
    }
    private static void apply(Player p, State s, Kind k) {
        switch (k) {
            case VITALITY: {
                s.vitalityBonus = 0;
                s.vitalityBonus = p.getMaxHitpoints();
                p.setHitpoints(Math.min(p.getMaxHitpoints(), p.getHitpoints() * 2));
                p.refreshHitPoints();
                final long end = s.until[k.ordinal()];
                WorldTasksManager.schedule(new WorldTask() { @Override public void run() { endVitality(p, end); } }, k.ticks);
                break;
            }
            case ACCELERATION:
                Native950OffensiveAbilities.resetCooldown(p, Native950AbilityBook.MAGIC, 2);
                Native950OffensiveAbilities.setCooldown(p, Native950MeleeAbilityExpansion.DIVE, 0);
                Native950OffensiveAbilities.setCooldown(p, Native950MeleeAbilityExpansion.BLADED, 0);
                break;
            case MASTERSTROKE: s.masterstrokeSwings = 4; break;
            default: break;
        }
    }
    /** "At the end of the powerburst's effect, current and maximum life points are halved." */
    static void endVitality(Player p, long expected) {
        if (p == null || p.hasFinished()) return;
        State s = state(p);
        if (s.until[Kind.VITALITY.ordinal()] != expected || s.vitalityBonus == 0) return;
        s.vitalityBonus = 0;
        if (!p.isDead()) { p.setHitpoints(Math.max(1, Math.min(p.getMaxHitpoints(), p.getHitpoints() / 2))); p.refreshHitPoints(); }
    }
    /** Added to {@code Player.getMaxHitpoints()} while vitality runs. */
    public static int maxHitpointsBonus(Player p) {
        Object s = p == null ? null : p.getTemporaryAttributtes().get(KEY);
        return s instanceof State ? ((State) s).vitalityBonus : 0;
    }

    /** Acceleration: Surge (magic row 2), Dive and Bladed Dive recharge in 2 ticks while it runs. */
    static int abilityCooldown(Player p, Native950AbilityBook.Ability a, int ticks) {
        ticks = Native950ArchaeologyRelicEffects.shadowsGrace(p, a, ticks); // BIG8P2 archaeology: Shadow's Grace relic
        if (p == null) return ticks;
        if (a == null || ticks <= 2 || !active(p, Kind.ACCELERATION)) return ticks;
        boolean mobility = (a.book == Native950AbilityBook.MAGIC && a.row == 2)
                || a.name.equals(Native950MeleeAbilityExpansion.DIVE.name) || a.name.equals(Native950MeleeAbilityExpansion.BLADED.name);
        return mobility ? 2 : ticks;
    }
    /** Sorcery: doubles one craft's rune output multiplier, then dissipates. */
    static int sorcery(Player p, int output) {
        int result = sorceryPreview(p, output);
        if (result != output) sorceryCrafted(p);
        return result;
    }
    /** Plan the inventory exchange without spending the one-craft effect on a refused craft. */
    static int sorceryPreview(Player p, int output) {
        return output > 0 && active(p, Kind.SORCERY) ? Math.multiplyExact(output, 2) : output;
    }
    static void sorceryCrafted(Player p) {
        state(p).until[Kind.SORCERY.ordinal()] = 0;
    }
    /** Feats: special moves cost no points while it runs. */
    static int specialCost(Player p, int cost) { return active(p, Kind.FEATS) ? 0 : cost; }
    /** Masterstroke: x10 progress for the next four swings within its 30 s window. */
    static int masterstroke(Player p, int progress) {
        State s = state(p);
        if (s.masterstrokeSwings <= 0 || !active(p, Kind.MASTERSTROKE)) { s.masterstrokeSwings = 0; return progress; }
        s.masterstrokeSwings--;
        return progress * 10;
    }
    /** Opportunity: a rockertunity's multiplier is doubled. */
    static int opportunity(Player p, int multiplier) { return multiplier > 0 && active(p, Kind.OPPORTUNITY) ? multiplier * 2 : multiplier; }
}
