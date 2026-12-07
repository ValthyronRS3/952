package com.rs.game.player.client;

import com.rs.game.player.Player;

import java.util.Map;

/**
 * Local development god mode ({@code ;;god}) for testing boss fights end to end.
 *
 * <p>While it is on, the character cannot lose life points and therefore cannot die: every damage path
 * (native melee/boss hits, damage-over-time, scripted damage, legacy {@code removeHitpoints}) ends in
 * {@link Player#setHitpoints}, which asks {@link #filter} and keeps the current value whenever a write would
 * lower it. Hitsplats still show, so incoming damage stays visible. Outgoing damage is NOT changed: bosses
 * still take normal hits and walk through every phase, threshold and transition.
 *
 * <p>Session-only by design: nothing is saved, so logging out (or a server restart) turns it off.
 */
public final class Native950GodMode {
    /** Temporary-attribute key: session-scoped, so a new login (a new Player) always starts with god mode off. */
    private static final Object KEY = new Object();
    /** Temporary-attribute key for the outgoing damage multiplier ({@code ;;god dmg <n>}), session-scoped like god mode. */
    private static final Object DAMAGE_KEY = new Object();
    static final int MAX_DAMAGE_MULTIPLIER = 1000;

    private Native950GodMode() { }

    public static boolean active(Player player) {
        if (player == null) return false;
        Map<Object, Object> attributes = player.getTemporaryAttributtes(); // null while a Player is still being built
        return attributes != null && Boolean.TRUE.equals(attributes.get(KEY));
    }

    /** The value {@link Player#setHitpoints} stores: a god-mode character never goes below its current life points. */
    public static int filter(Player player, int requested) {
        if (!active(player)) return requested;
        int current = player.getHitpoints();
        return requested < current ? current : requested;
    }

    public static void set(Player player, boolean on) {
        if (on) {
            player.getTemporaryAttributtes().put(KEY, Boolean.TRUE);
            player.setHitpoints(Math.max(player.getHitpoints(), player.getMaxHitpoints()));
            player.refreshHitPoints();
        } else {
            player.getTemporaryAttributtes().remove(KEY);
        }
    }

    /** The player's outgoing damage multiplier (1 = normal). */
    public static int damageMultiplier(Player player) {
        if (player == null) return 1;
        Map<Object, Object> attributes = player.getTemporaryAttributtes();
        Object value = attributes == null ? null : attributes.get(DAMAGE_KEY);
        return value instanceof Integer ? (Integer) value : 1;
    }

    /**
     * Scales a player's outgoing hit BEFORE the target's defences run, so boss mechanics still apply: phase thresholds,
     * absorbing/grey bars, invulnerable windows and per-hit caps clamp the scaled hit exactly as they would a real one,
     * and a kill still goes through the normal death, credit and loot path. Used only for local loot/phase testing.
     */
    public static int scaleOutgoing(Player player, int damage) {
        int multiplier = damageMultiplier(player);
        if (multiplier <= 1 || damage <= 0) return damage;
        return (int) Math.min(Integer.MAX_VALUE, (long) damage * multiplier);
    }

    static void setDamageMultiplier(Player player, int multiplier) {
        if (multiplier <= 1) player.getTemporaryAttributtes().remove(DAMAGE_KEY);
        else player.getTemporaryAttributtes().put(DAMAGE_KEY, Integer.valueOf(Math.min(MAX_DAMAGE_MULTIPLIER, multiplier)));
    }

    /** {@code ;;god [on|off|status]} (no argument toggles) and {@code ;;god dmg <1-1000>|off}. */
    static String command(Player player, String[] args) {
        String arg = args.length > 0 ? args[0] : "toggle";
        if (arg.equals("dmg") || arg.equals("damage")) {
            if (args.length != 2) return "Usage: ;;god dmg <1-" + MAX_DAMAGE_MULTIPLIER + "> or ;;god dmg off. Now x" + damageMultiplier(player) + ".";
            int multiplier;
            if (args[1].equals("off")) multiplier = 1;
            else {
                try { multiplier = Integer.parseInt(args[1].startsWith("x") ? args[1].substring(1) : args[1]); }
                catch (NumberFormatException invalid) { return "Usage: ;;god dmg <1-" + MAX_DAMAGE_MULTIPLIER + "> or ;;god dmg off."; }
                if (multiplier < 1) return "The multiplier must be at least 1.";
            }
            setDamageMultiplier(player, multiplier);
            return damageMultiplier(player) == 1
                    ? "Damage multiplier OFF: your damage is normal."
                    : "Damage multiplier x" + damageMultiplier(player) + ": your hits are scaled before the target's defences, so boss phases, "
                    + "shields and per-hit caps still apply and kills still drop loot normally.";
        }
        switch (arg) {
            case "on": set(player, true); break;
            case "off": set(player, false); break;
            case "status": break;
            case "toggle": set(player, !active(player)); break;
            default: return "Usage: ;;god [on|off|status] - no argument toggles; ;;god dmg <1-" + MAX_DAMAGE_MULTIPLIER + ">|off.";
        }
        String damage = damageMultiplier(player) > 1 ? " Damage multiplier x" + damageMultiplier(player) + "." : "";
        return (active(player)
                ? "God mode ON: you take no life point damage and cannot die. Your own damage is unchanged (no one-shots)."
                : "God mode OFF: damage and death work normally.") + damage;
    }
}
