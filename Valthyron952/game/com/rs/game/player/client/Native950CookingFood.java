package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * The RS wiki healing values for every ordinary cooked food, loaded from
 * {@code resources/native950/cooking-heal-950.tsv}. The wiki counts life points; the engine counts
 * one hit point per ten life points, so every applied value is the table value divided by ten.
 */
final class Native950CookingFood {
    static final class Row {
        final int item, healLp, percentMaxHeal, capLp, extraLp, extraPctMax, newId;
        final long delayMs;
        final String note;
        Row(int item, int healLp, int percentMaxHeal, int capLp, int extraLp, int extraPctMax,
            int newId, long delayMs, String note) {
            this.item = item; this.healLp = healLp; this.percentMaxHeal = percentMaxHeal; this.capLp = capLp;
            this.extraLp = extraLp; this.extraPctMax = extraPctMax; this.newId = newId;
            this.delayMs = delayMs; this.note = note;
        }
    }

    private static Object store;
    private static Map<Integer, Row> rows = Collections.emptyMap();

    private Native950CookingFood() { }

    static synchronized Map<Integer, Row> rows() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return Collections.emptyMap();
        if (store == Cache.STORE) return rows;
        Map<Integer, Row> loaded = new HashMap<Integer, Row>();
        for (String[] line : Native950CookingAssets.table("cooking-heal-950.tsv")) {
            int item = Native950CookingAssets.number(line, 0);
            int healLp = Native950CookingAssets.number(line, 1);
            int percent = Native950CookingAssets.number(line, 2);
            int cap = Native950CookingAssets.number(line, 3);
            int extraLp = Native950CookingAssets.number(line, 4);
            int extraPct = Native950CookingAssets.number(line, 5);
            int newId = Native950CookingAssets.number(line, 6);
            long delay = Native950CookingAssets.number(line, 7);
            if (!Native950CookingAssets.item(item)) continue;
            if (newId > 0 && !Native950CookingAssets.item(newId)) continue;
            if (healLp < 0 || healLp > 10000 || percent < 0 || percent > 100 || cap < 0 || cap > 10000
                    || extraLp < 0 || extraLp > 10000 || extraPct < 0 || extraPct > 100
                    || delay < 100 || delay > 10000) continue;
            if (healLp == 0 && percent == 0) continue;
            loaded.put(Integer.valueOf(item), new Row(item, healLp, percent, cap, extraLp, extraPct, newId,
                    delay, Native950CookingAssets.text(line, 8)));
        }
        rows = Collections.unmodifiableMap(loaded);
        store = Cache.STORE;
        return rows;
    }

    static Row row(int id) { return rows().get(Integer.valueOf(id)); }

    /** Hit points restored, in engine units (wiki life points / 10). */
    static int heal(Row row, Player player) {
        if (row.percentMaxHeal > 0) {
            int maximum = player == null ? 0 : player.getMaxHitpoints();
            int healed = maximum * row.percentMaxHeal / 100;
            if (row.capLp > 0) healed = Math.min(healed, row.capLp / 10);
            return Math.max(0, healed);
        }
        return row.healLp / 10;
    }

    /** Overheal above the maximum, in engine units. */
    static int extra(Row row, Player player) {
        int fixed = row.extraLp / 10;
        int percent = row.extraPctMax > 0 && player != null
                ? player.getMaxHitpoints() * row.extraPctMax / 100 : 0;
        return Math.max(0, fixed + percent);
    }

    // ------------------------------------------------------------------ SKILLS15 cooking: stackable food (5 Oct 2026)

    /** The ordinary eat sequences (out of combat / in combat), pinned in the Cooking asset table like Native950Food's own check. */
    static final int EAT = 18001, EAT_COMBAT = 18002;

    /**
     * A heal row whose backpack item is stackable in the 950 cache: magnetic minnow (RS3 wiki Magnetic minnow: "They are a
     * stackable fish, and can be eaten without cooking to heal 100 life points each") and biscuits (Biscuits: "They can be eaten
     * to restore 200 life points"). {@link Native950Food} admits only un-stackable items held one per slot, so these eat one from
     * the stack through {@link #eatStackable}.
     */
    static boolean stackable(int id) {
        Row row = row(id);
        if (row == null || row.newId != 0) return false;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        return d != null && d.loaded && d.isStackable() && d.inventoryOptions != null && "Eat".equals(d.inventoryOptions[0]);
    }

    /** Eats one from the stack with the ordinary food rules of {@link Native950Food#eat}; returns the refusal, or null when eaten. */
    static String eatStackable(Player player, int slot, int id) {
        Row row = row(id);
        if (player == null || row == null || !stackable(id)) return "Eating that item is not available yet.";
        if (!player.isNative950() || !player.isActive() || player.hasFinished() || player.isDead() || player.isLocked()
                || player.closeInterfaceLocked || player.isNative950ForceMovementActive() || player.getNextForceMovement() != null
                || player.getNextWorldTile() != null || player.hasTeleported()
                || player.getEmotesManager().getNextEmoteEnd() >= Utils.currentTimeMillis()) return "You cannot eat right now.";
        String bossStatus = Native950BossStatus.eatRefusal(player);
        if (bossStatus != null) return bossStatus;
        if (slot < 0 || slot >= 28) return "That food is not available in your backpack.";
        Item held = player.getInventory().getItem(slot);
        if (held == null || held.getId() != id || held.getAmount() < 1) return "The item in that slot has changed.";
        if (player.getFoodDelay() > Utils.currentTimeMillis()) return "You need to wait a moment before eating again.";
        if (!player.getControlerManager().handleItemOption1(held, id, slot)) return "You cannot eat that here.";
        int heal = Native950ArchaeologyRelicEffects.foodHeal(player, heal(row, player)), extra = extra(row, player);
        // One from the stack; the controller gate (canDeleteInventoryItem) is applied by the exchange itself.
        if (!Native950Skilling.exchangeSlot(player, slot, id, 1, new Item[0])) return "You cannot eat that here.";
        Native950AchievementEvents.eaten(player, id);
        Native950Onslaught.cancel(player);
        int before = player.getHitpoints();
        if (!Native950BSolak.withering(player))
            player.heal(Native950BTheMagisterEffects.foodHeal(player, heal, false) + Native950FoodHealBonuses.bonus(player), extra);
        player.addFoodDelay(row.delayMs);
        player.getActionManager().setActionDelay((int) row.delayMs / 1000 + 3);
        int sequence = player.isUnderCombat() ? EAT_COMBAT : EAT;
        if (Native950CookingAssets.sequence(sequence)) player.setNextAnimationForce(new Animation(sequence));
        String name = ItemDefinitions.getItemDefinitions(id).name.toLowerCase(Locale.ROOT);
        player.getPackets().sendGameMessage("You eat the " + name + ".", true); // the ordinary eat line (Native950Food)
        if (player.getHitpoints() > before) player.getPackets().sendGameMessage("It heals some health.", true);
        return null;
    }
}
