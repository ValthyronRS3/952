package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;

/**
 * Two backpack-only Cooking mechanics the fourth pass added: slicing a cheese wheel into wedges and
 * fermenting unfermented wine. Both use the RS wiki skilling-success chart
 * (interpolate(level) = low + floor((high-low)*(level-1)/98), chance = interpolate/255.0001).
 */
public final class Native950CookingItems {
    public static final int CHEESE_WHEEL = 18789, CHEESE = 1985, KNIFE = 946;
    public static final int CHEESE_LEVEL = 48, CHEESE_LOW = 40, CHEESE_HIGH = 175;
    public static final int CHEESE_LIVES = 3, CHEESE_XP = 4;
    public static final int UNFERMENTED_WINE = 1995, JUG_OF_WINE = 1993, BAD_WINE = 1991;
    public static final int WINE_LEVEL = 35, WINE_LOW = 48, WINE_HIGH = 352;
    public static final int WINE_FERMENT_TICKS = 26, WINE_XP = 200;
    private static final String LIVES = "native950.cooking.cheeseLives";
    private static final String WINE_BATCH = "native950.cooking.wineBatch";
    /**
     * RS wiki pass: the god wines (Wine of Zamorak: "After 30 ticks have elapsed since the first unfermented wine
     * was brewed, all unfermented wine of Zamorak will ferment into Wine of Zamorak, giving 200 Cooking experience";
     * Wine of Guthix / Wine of Saradomin the same). No failure is published. {unfermented, wine}.
     */
    public static final int[][] GOD_WINES = {{28251, 245}, {28252, 28253}, {28255, 28256}};
    public static final int GOD_WINE_TICKS = 30;
    private static final String GOD_WINE_BATCH = "native950.cooking.godWineBatch";

    private Native950CookingItems() { }

    /** RS wiki "Skilling success chance": the interpolated 0..255 value for this level. */
    public static int interpolate(int low, int high, int level) {
        return low + (int) Math.floor((high - low) * (level - 1) / 98.0);
    }

    public static double successChance(int low, int high, int level) {
        return Math.max(0, Math.min(1, interpolate(low, high, level) / 255.0001));
    }

    public static boolean isSliceOption(int itemId, String option) {
        if (Native950CookingSkills15.handlesItem(itemId, option)) return true; // SKILLS15 cooking: gnome/brewing backpack options
        if (itemId != CHEESE_WHEEL || option == null) return false;
        String normalised = option.trim().replace('-', ' ').toLowerCase(java.util.Locale.ROOT);
        return normalised.equals("slice") || normalised.equals("slice all");
    }

    static int lives(Player player) {
        Object value = player.getTemporaryAttributtes().get(LIVES);
        int remaining = value instanceof Integer ? ((Integer) value).intValue() : CHEESE_LIVES;
        return remaining < 1 || remaining > CHEESE_LIVES ? CHEESE_LIVES : remaining;
    }

    static void lives(Player player, int remaining) {
        if (remaining >= CHEESE_LIVES) player.getTemporaryAttributtes().remove(LIVES);
        else player.getTemporaryAttributtes().put(LIVES, Integer.valueOf(remaining));
    }

    /**
     * Slices wedges off a cheese wheel, one game tick each. Every wedge is 4 Cooking experience and
     * rolls the wheel's inverted life chart; the wheel is consumed after three lives are lost.
     * The remaining lives are transient (see reports/cooking.md).
     */
    public static boolean slice(Player player, final int slot, int itemId, String option) {
        if (Native950CookingSkills15.handlesItem(itemId, option)) return Native950CookingSkills15.item(player, slot, itemId, option); // SKILLS15 cooking
        if (player == null || !player.isNative950() || !isSliceOption(itemId, option)) return false;
        if (!Native950CookingAssets.item(CHEESE_WHEEL) || !Native950CookingAssets.item(CHEESE)
                || !Native950CookingAssets.item(KNIFE)) return false;
        if (!Native950Production.Recipe.ready(player)) return false;
        if (slot < 0 || slot >= 28) return false;
        Item held = player.getInventory().getItem(slot);
        if (held == null || held.getId() != CHEESE_WHEEL) return false;
        if (!player.getInventory().containsItem(KNIFE, 1) && !Native950Toolbelt.has(player, KNIFE)) {
            player.sendMessage("You need a knife in your backpack or tool belt to slice a cheese wheel."); return false;
        }
        if (player.getSkills().getLevel(Skills.COOKING) < CHEESE_LEVEL) {
            player.sendMessage("You need a Cooking level of " + CHEESE_LEVEL + " to slice a cheese wheel."); return false;
        }
        final int repeats = option.trim().replace('-', ' ').equalsIgnoreCase("slice all") ? 10000 : 1;
        return player.getActionManager().setAction(new Action() {
            int remaining = repeats;
            @Override public boolean start(Player p) { setActionDelay(p, 1); return process(p); }
            @Override public boolean process(Player p) {
                if (remaining < 1 || !Native950Production.Recipe.ready(p)) return false;
                Item wheel = p.getInventory().getItem(slot);
                if (wheel == null || wheel.getId() != CHEESE_WHEEL) return false;
                if (!p.getInventory().containsItem(KNIFE, 1) && !Native950Toolbelt.has(p, KNIFE)) return false;
                return p.getSkills().getLevel(Skills.COOKING) >= CHEESE_LEVEL;
            }
            @Override public int processWithDelay(Player p) {
                if (!process(p)) return -1;
                int level = p.getSkills().getLevel(Skills.COOKING);
                boolean lost = Math.random() >= successChance(CHEESE_LOW, CHEESE_HIGH, level);
                int left = lives(p) - (lost ? 1 : 0);
                Item[] wedge = new Item[]{new Item(CHEESE, 1)};
                if (left <= 0) {
                    if (!Native950Skilling.exchangeSlot(p, slot, CHEESE_WHEEL, 1, wedge)) {
                        p.sendMessage("You need more backpack space to slice the cheese wheel."); return -1; }
                    lives(p, CHEESE_LIVES);
                    Native950ProductionGloves.award(p,Skills.COOKING,CHEESE_XP*(100+Native950CookingBoosts.outfitPercent(p))/100.0);
                    p.sendMessage("You slice the last wedge from the cheese wheel.");
                    return -1;
                }
                if (!Native950Skilling.giveItems(p, wedge)) {
                    p.sendMessage("You need more backpack space to slice the cheese wheel."); return -1; }
                lives(p, left);
                Native950ProductionGloves.award(p,Skills.COOKING,CHEESE_XP*(100+Native950CookingBoosts.outfitPercent(p))/100.0);
                p.sendMessage("You slice a wedge of cheese from the wheel.");
                remaining--;
                // One wiki tick per wedge: ActionManager processes again on the next tick.
                return 0;
            }
            @Override public void stop(Player p) { setActionDelay(p, 1); }
        });
    }

    /** Called after every completed production batch; unfermented wine restarts the batch timer. */
    public static void produced(Player player, Native950Production.Recipe recipe) {
        if (player == null || recipe == null) return;
        for (Item item : recipe.produced()) if (item.getId() == UNFERMENTED_WINE) { schedule(player); return; }
        for (Item item : recipe.produced()) for (int[] wine : GOD_WINES) if (item.getId() == wine[0]) { scheduleGodWine(player); return; }
    }

    /** The god wine timer starts at the first unfermented jug and is not restarted by later ones. */
    public static void scheduleGodWine(final Player player) {
        if (player == null || !player.isNative950() || player.getTemporaryAttributtes().get(GOD_WINE_BATCH) != null) return;
        final Object token = new Object();
        player.getTemporaryAttributtes().put(GOD_WINE_BATCH, token);
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() { fermentGodWine(player, token); }
        }, GOD_WINE_TICKS);
    }

    static void fermentGodWine(Player player, Object token) {
        if (player == null || player.getTemporaryAttributtes().get(GOD_WINE_BATCH) != token) return;
        player.getTemporaryAttributtes().remove(GOD_WINE_BATCH);
        if (!player.isActive() || player.hasFinished() || player.isDead()) return;
        int made = 0;
        for (int slot = 0; slot < 28; slot++) {
            Item held = player.getInventory().getItem(slot);
            if (held == null || held.getAmount() != 1) continue;
            for (int[] wine : GOD_WINES) {
                if (held.getId() != wine[0] || !Native950CookingAssets.item(wine[0]) || !Native950CookingAssets.item(wine[1])) continue;
                if (Native950Skilling.exchangeSlot(player, slot, wine[0], 1, new Item[]{new Item(wine[1], 1)})) {
                    Native950ProductionGloves.award(player,Skills.COOKING,WINE_XP*(100+Native950CookingBoosts.outfitPercent(player))/100.0); made++;
                }
            }
        }
        if (made > 0) player.sendMessage("Your god wine has finished fermenting.");
    }

    /**
     * RS wiki (Jug of wine): "When making multiple, time begins after last unfermented wine is
     * brewed" - every new jug restarts the 26 tick timer for the whole backpack batch.
     */
    public static void schedule(final Player player) {
        if (player == null || !player.isNative950()) return;
        final Object token = new Object();
        player.getTemporaryAttributtes().put(WINE_BATCH, token);
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() { ferment(player, token); }
        }, WINE_FERMENT_TICKS);
    }

    static void ferment(Player player, Object token) {
        if (player == null || !player.isActive() || player.hasFinished() || player.isDead()) return;
        if (player.getTemporaryAttributtes().get(WINE_BATCH) != token) return;
        player.getTemporaryAttributtes().remove(WINE_BATCH);
        if (!Native950CookingAssets.item(UNFERMENTED_WINE) || !Native950CookingAssets.item(JUG_OF_WINE)
                || !Native950CookingAssets.item(BAD_WINE)) return;
        int level = player.getSkills().getLevel(Skills.COOKING);
        double chance = successChance(WINE_LOW, WINE_HIGH, level);
        int good = 0, bad = 0;
        for (int slot = 0; slot < 28; slot++) {
            Item held = player.getInventory().getItem(slot);
            if (held == null || held.getId() != UNFERMENTED_WINE || held.getAmount() != 1) continue;
            boolean success = level >= WINE_LEVEL && Math.random() < chance;
            if (!Native950Skilling.exchangeSlot(player, slot, UNFERMENTED_WINE, 1,
                    new Item[]{new Item(success ? JUG_OF_WINE : BAD_WINE, 1)})) continue;
            if (success) { Native950ProductionGloves.award(player,Skills.COOKING,WINE_XP*(100+Native950CookingBoosts.outfitPercent(player))/100.0); good++; } else bad++;
        }
        if (good + bad > 0) player.sendMessage("Your wine has finished fermenting: " + good
                + " jug" + (good == 1 ? "" : "s") + " of wine and " + bad + " of bad wine.");
    }
}
