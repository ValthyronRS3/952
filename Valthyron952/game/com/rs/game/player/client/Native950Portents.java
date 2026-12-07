package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.Utils;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

/**
 * Portents of restoration (RS3 wiki "Portent of restoration I".."X" and the attuned pages).
 *
 * <p>"When a player's life points drop below 50%, this item will automatically heal 150 life points if
 * it is in the backpack and if the player has at least level 10 Constitution." The wiki values are life
 * points (LP); this engine counts one hit point per TEN life points ({@code Player.getMaxHitpoints()}
 * is Constitution x 10), so every heal is converted with {@link #engineHitpointsFromWikiLifePoints}.
 * The round-5 class stored the LP figures as engine hit points and would have healed ten times too much.
 *
 * <p>Called only from {@link Native950DefensiveEffects#beforePlayerDamage}, the one hook in
 * {@code Native950MeleeCombat.damage} for native player targets: native combat never reaches
 * {@code Player.applyHit}, so the legacy Dungeoneering portent block there never runs for them.
 */
public final class Native950Portents {
    private Native950Portents() { }

    private static final int[] PORTENT = {
            29239, 29241, 29243, 29245, 29247, 29249, 29251, 29253, 29255, 29257 };
    private static final int[] ATTUNED = {
            29259, 29260, 29261, 29262, 29263, 29264, 29265, 29266, 29267, 29268 };
    /** Wiki life points per tier (each item page and the "Portent of restoration" table). */
    private static final int[] PORTENT_HEAL = { 150, 280, 465, 560, 900, 1050, 1200, 1500, 1650, 1725 };
    private static final int[] ATTUNED_HEAL = { 200, 375, 625, 750, 1200, 1400, 1600, 2000, 2200, 2300 };
    /**
     * "Requires level N Constitution" (each ordinary portent's examine and page body). The disambiguation
     * table prints 95 for tier X; the item's own page and examine say 93, which is used here. The attuned
     * pages publish the same Constitution levels as their creation requirement.
     */
    private static final int[] CONSTITUTION = { 10, 15, 25, 30, 40, 50, 62, 80, 88, 93 };
    /** The attuned recipes' Divination levels (attuned pages, skill1lvl). */
    private static final int[] ATTUNED_DIVINATION = { 5, 18, 27, 37, 47, 57, 67, 77, 87, 98 };
    /**
     * RS3 wiki "Portent" (Restoration) and "Attuned portent of restoration X": "Once a portent activates there
     * is a 12 second cooldown before an additional portent may activate". Round 6 first shipped the legacy
     * Dungeoneering block's one second.
     */
    private static final long DELAY_MS = 12000;
    private static final String[] NAMES = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    /** Entropy for rounding a fractional engine hit point; package-level so acceptance can pin it. */
    static DoubleSupplier rounding = () -> ThreadLocalRandom.current().nextDouble();

    /**
     * Wiki life points to engine hit points. The engine unit is 10 LP, so a value that is not a
     * multiple of ten (465, 625, 1725) rounds up with probability (lp mod 10)/10: the expected heal is
     * exactly the wiki figure. Kept private to this class on purpose (round-6 rule: no shared helper).
     */
    private static int engineHitpointsFromWikiLifePoints(int lifePoints, DoubleSupplier random) {
        if (lifePoints <= 0) return 0;
        int whole = lifePoints / 10, remainder = lifePoints % 10;
        if (remainder == 0) return whole;
        double roll = random.getAsDouble();
        return roll < remainder / 10.0 ? whole + 1 : whole;
    }

    /**
     * After-hit portent. {@code hpAfter} is the target's engine life points once {@code damage} (engine,
     * already clamped) lands. Returns the engine hit points healed (0 when nothing activates); the caller
     * adds them on top of the post-hit value, so the result is "hit, then heal", capped at the maximum.
     */
    static int afterHit(Player p, int hpAfter, int damage) {
        if (p == null || !p.isNative950() || damage <= 0 || hpAfter <= 0 || p.isDead() || p.hasFinished()) return 0;
        int maximum = p.getMaxHitpoints();
        if (maximum <= 0 || hpAfter * 2 >= maximum) return 0; // "drop below 50%"
        // RS3 wiki "Portent": "take effect at the point of 50% health. If the first one doesn't heal you above the
        // 50% mark, the second one won't take effect until the player first exceeds 50% health and then falls
        // below it again." So only a hit that crosses from 50% or more to below 50% can activate one.
        if ((hpAfter + damage) * 2 < maximum) return 0;
        if (p.getPortentUseDelay() > Utils.currentTimeMillis()) return 0;
        Native950SkillingfixPins.verifyCacheBindings();
        int constitution = p.getSkills().getLevel(Skills.HITPOINTS), divination = p.getSkills().getLevel(Skills.DIVINATION);
        // Highest tier first; an attuned portent of the same tier heals more, so it goes first.
        for (int tier = PORTENT.length - 1; tier >= 0; tier--) {
            if (constitution < CONSTITUTION[tier]) continue;
            if (divination >= ATTUNED_DIVINATION[tier]) {
                int healed = consume(p, ATTUNED[tier], ATTUNED_HEAL[tier], hpAfter, maximum);
                if (healed >= 0) return healed;
            }
            int healed = consume(p, PORTENT[tier], PORTENT_HEAL[tier], hpAfter, maximum);
            if (healed >= 0) return healed;
        }
        return 0;
    }

    /** The wiki heal (life points) for a restoration portent item, or 0 when the item is not one. */
    public static int healFor(int itemId) {
        for (int tier = 0; tier < PORTENT.length; tier++) {
            if (PORTENT[tier] == itemId) return PORTENT_HEAL[tier];
            if (ATTUNED[tier] == itemId) return ATTUNED_HEAL[tier];
        }
        return 0;
    }

    /** The Constitution level a portent needs, or -1 when the item is not one. */
    public static int constitutionFor(int itemId) {
        for (int tier = 0; tier < PORTENT.length; tier++) if (PORTENT[tier] == itemId || ATTUNED[tier] == itemId) return CONSTITUTION[tier];
        return -1;
    }

    /** -1 when the backpack holds no plain instance; otherwise the engine hit points healed (>= 0). */
    private static int consume(Player p, int itemId, int lifePoints, int hpAfter, int maximum) {
        int slot = -1;
        for (int i = 0; i < p.getInventory().items.getSize(); i++) {
            Item item = p.getInventory().items.get(i);
            if (item != null && item.getId() == itemId && item.getAmount() >= 1 && item.getCharges() == 0
                    && item.getAttributes() == null && item.getInventionData() == null) { slot = i; break; }
        }
        if (slot < 0) return -1;
        if (!Native950Skilling.exchangeSlot(p, slot, itemId, 1, new Item[0])) return -1;
        int heal = Math.min(engineHitpointsFromWikiLifePoints(lifePoints, rounding), Math.max(0, maximum - hpAfter));
        p.addPortentUseDelay(DELAY_MS);
        p.sendMessage("Your " + name(itemId) + " heals you for " + (heal * 10) + " life points.");
        return heal;
    }

    /** Pinned identities: the twenty items must still be the named portents. Called by the pin check. */
    static void verifyIdentities() {
        for (int tier = 0; tier < PORTENT.length; tier++) {
            require(PORTENT[tier], "Portent of restoration " + NAMES[tier]);
            require(ATTUNED[tier], "Attuned portent of restoration " + NAMES[tier]);
        }
    }

    private static void require(int id, String name) {
        ItemDefinitions d = Native950CacheItems.definition(id);
        if (d == null || !name.equals(d.getName()) || d.isStackable() || d.equipSlot != -1 || d.certTemplateId != -1)
            throw new IllegalStateException("Restoration portent identity changed: " + id);
    }

    private static String name(int id) {
        ItemDefinitions definition = Native950CacheItems.definition(id);
        return definition == null || definition.getName() == null ? "portent" : definition.getName();
    }
}
