package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.content.Pots;

import java.util.function.DoubleSupplier;

/**
 * SKILLS11 herblore: juju potion effects inside the native gathering skills (the potions themselves are drunk through
 * {@code Pots}/{@code JujuPotionManager}; farming, woodcutting and the perfect-juju experience boosts already read that state).
 * RS3 wiki (read 28 Sep 2026):
 * <ul>
 * <li><b>Juju mining potion</b>: "grants each ore-receiving swing when mining a 10% chance to gain a stone spirit of the type of
 * ore mined"; <b>Perfect juju mining potion</b>: the same 10% chance ("does not stack with a regular juju mining potion").
 * The perfect potion's "stamina bar immediately refills" when a spirit is consumed is not built (Mining stamina is private to
 * the mining action).</li>
 * <li><b>Juju fishing potion</b>: "a 1/3 chance of catching a raw baron shark instead of a raw shark when fishing";
 * <b>Perfect juju fishing potion</b>: "increase the chance of catching fish by 10%".</li>
 * </ul>
 */
public final class Native950HerbloreJuju {
    private Native950HerbloreJuju() { }

    public static final int RAW_SHARK = 383, RAW_BARON_SHARK = 19947;
    static final double SPIRIT_CHANCE = 0.10, BARON_CHANCE = 1.0 / 3.0;
    /** Perfect juju fishing: +10% catch chance, as a 1/1000 high-chance multiplier like the outfit's. */
    public static final int PERFECT_FISHING_MULTIPLIER = 1100;
    static DoubleSupplier rolls = Math::random;

    static boolean active(Player p, Pots.Effects effect) {
        return p != null && p.jujuPotions != null && p.jujuPotions.isActive(effect);
    }

    /** SKILLS11 herblore hook: after an ore-receiving swing; {@code spirit} is that ore's stone spirit or -1. */
    public static void mined(Player p, int spirit) {
        if (spirit <= 0 || !(active(p, Pots.Effects.MINING_JUJU) || active(p, Pots.Effects.PERFECT_MINING_JUJU))) return;
        if (rolls.getAsDouble() >= SPIRIT_CHANCE) return;
        if (!Native950Skilling.giveItem(p, spirit, 1)) p.getInventory().addItemDrop(new Item(spirit, 1));
    }

    /** Choose the caught species before inventory/porter delivery; this never touches an older carried shark. */
    static int catchResult(Player p,int fish) {
        return fish==RAW_SHARK && (active(p,Pots.Effects.FISHING_JUJU) || active(p,Pots.Effects.PERFECT_FISHING_JUJU))
                && rolls.getAsDouble()<BARON_CHANCE ? RAW_BARON_SHARK : fish;
    }

    /** SKILLS11 herblore hook: after a catch was stored; turns the raw shark just caught into a raw baron shark (1/3). */
    public static void caught(Player p, int fish) {
        // SKILLS11P2: Perfect juju fishing potion "grants a 1/3 chance of catching a raw baron shark instead of a raw shark" too.
        if (fish != RAW_SHARK || !(active(p, Pots.Effects.FISHING_JUJU) || active(p, Pots.Effects.PERFECT_FISHING_JUJU))) return;
        if (rolls.getAsDouble() >= BARON_CHANCE) return;
        int slot = p.getInventory().getItems().lookupSlot(RAW_SHARK);
        if (slot < 0) return;
        if (Native950Skilling.exchangeSlot(p, slot, RAW_SHARK, 1, new Item[]{new Item(RAW_BARON_SHARK, 1)}))
            p.sendMessage("You catch a raw baron shark."); // APPROX (wiki silent on the exact line)
    }

    /**
     * SKILLS11P2: Perfect juju mining potion - "whenever a stone spirit is consumed to generate an additional ore, the player's
     * stamina bar immediately refills" (hook in the legacy Mining action, where the spirit is consumed).
     */
    public static boolean perfectMining(Player p) { return active(p, Pots.Effects.PERFECT_MINING_JUJU); }

    /** Perfect juju fishing is active: the catch-chance multiplier applies. */
    public static boolean perfectFishing(Player p) { return active(p, Pots.Effects.PERFECT_FISHING_JUJU); }
}
