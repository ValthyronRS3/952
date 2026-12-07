package com.rs.game.player.client;

import com.rs.game.player.Player;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.ToIntFunction;

/**
 * QUESTS100: extra hit points (engine units: wiki life points / 10) a reward item adds to every bite of food eaten through
 * {@link Native950Food#eat} - e.g. Let Them Eat Pie's pouch of expensive spices, "+50 lifepoints from all food when worn or
 * carried". The module that owns the item registers its bonus once (keyed by owner, so re-registering replaces it); a bonus
 * is clamped to 0..1000 and a bonus that throws is ignored, so a broken quest can never block eating.
 */
final class Native950FoodHealBonuses {
    private static final Map<String, ToIntFunction<Player>> BONUSES = new ConcurrentHashMap<>();
    private Native950FoodHealBonuses() { }

    static void register(String owner, ToIntFunction<Player> bonus) {
        if (owner != null && bonus != null) BONUSES.put(owner, bonus);
    }

    /** The extra hit points every registered bonus grants this player on one bite. */
    static int bonus(Player player) {
        int total = 0;
        for (ToIntFunction<Player> b : BONUSES.values()) {
            try { total += Math.max(0, Math.min(1000, b.applyAsInt(player))); }
            catch (RuntimeException broken) { /* ignored: eating never depends on a quest module */ }
        }
        return total;
    }
}
