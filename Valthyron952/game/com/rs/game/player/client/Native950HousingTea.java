package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * Player-owned house tea (RS3 wiki "Cup of tea (player-owned house)", "Pot of tea", "Teapot with leaves", "Hot kettle",
 * "Full kettle"; the 27 July 2026 update restored its Construction boost). Kettle, teapot and cups come from the house
 * shelves, tea leaves from a larder:
 * <ol><li>kettle on a sink/well/fountain -> full kettle;</li><li>full kettle on a range or fire -> hot kettle;</li>
 * <li>tea leaves on a teapot -> teapot with leaves;</li><li>hot kettle on the teapot with leaves -> pot of tea (4),
 * Cooking 20, 52 XP ("the only step that grants Cooking experience");</li><li>pot of tea on a cup -> cup of tea.</li></ol>
 * Drinking boosts Construction by the cup's tier: clay +1, white porcelain +2, gold-trimmed porcelain +3.
 */
public final class Native950HousingTea {
    private Native950HousingTea() { }
    static final int KETTLE = 7688, FULL_KETTLE = 7690, HOT_KETTLE = 7691, TEA_LEAVES = 7738;
    /** Per teapot colour (clay, white, gold): empty teapot, teapot with leaves, pot of tea (4), (3), (2), (1). */
    static final int[][] POTS = { { 7702, 7700, 7692, 7694, 7696, 7698 }, { 7714, 7712, 7704, 7706, 7708, 7710 }, { 7726, 7724, 7716, 7718, 7720, 7722 } };
    /** Per cup tier (clay, white, gold): empty cup, cup of tea, milky cup of tea. */
    static final int[][] CUPS = { { 7728, 7730, 7731 }, { 7732, 7733, 7734 }, { 7735, 7736, 7737 } };

    private static int teapot(int id, int column) { for (int i = 0; i < 3; i++) if (POTS[i][column] == id) return i; return -1; }
    private static int potDose(int id) { for (int[] row : POTS) for (int c = 2; c <= 5; c++) if (row[c] == id) return 6 - c; return 0; }
    private static int potColour(int id) { for (int i = 0; i < 3; i++) for (int c = 2; c <= 5; c++) if (POTS[i][c] == id) return i; return -1; }
    private static int cupTier(int id, int column) { for (int i = 0; i < 3; i++) if (CUPS[i][column] == id) return i; return -1; }

    public static boolean handlesUse(int a, int b) { return pair(a, b) != null || pair(b, a) != null; }
    private static int[] pair(int source, int target) {
        if (source == TEA_LEAVES && teapot(target, 0) >= 0) return new int[] { 0 };
        if (source == HOT_KETTLE && teapot(target, 1) >= 0) return new int[] { 1 };
        if (potDose(source) > 0 && cupTier(target, 0) >= 0) return new int[] { 2 };
        return null;
    }

    public static void use(Player p, int sourceSlot, int source, int targetSlot, int target) {
        if (pair(source, target) == null) { int s = sourceSlot; sourceSlot = targetSlot; targetSlot = s; int t = source; source = target; target = t; }
        int[] kind = pair(source, target);
        if (kind == null) return;
        if (kind[0] == 0) {
            int colour = teapot(target, 0);
            if (Native950Skilling.exchange(p, new Item[] { new Item(TEA_LEAVES, 1), new Item(target, 1) }, new Item[] { new Item(POTS[colour][1], 1) }))
                p.sendMessage("You put the tea leaves in the teapot.");
            return;
        }
        if (kind[0] == 1) {
            if (p.getSkills().getLevel(Skills.COOKING) < 20) { p.sendMessage("You need a Cooking level of 20 to make tea."); return; }
            int colour = teapot(target, 1);
            if (!Native950Skilling.exchange(p, new Item[] { new Item(HOT_KETTLE, 1), new Item(target, 1) }, new Item[] { new Item(KETTLE, 1), new Item(POTS[colour][2], 1) })) {
                p.sendMessage("You need space in your backpack to make the tea."); return;
            }
            p.getSkills().addXp(Skills.COOKING, 52);
            p.sendMessage("You make a pot of tea.");
            return;
        }
        int colour = potColour(source), dose = potDose(source), tier = cupTier(target, 0);
        int nextPot = dose == 1 ? POTS[colour][0] : POTS[colour][2 + (4 - dose) + 1];
        if (!Native950Skilling.exchange(p, new Item[] { new Item(source, 1), new Item(target, 1) }, new Item[] { new Item(nextPot, 1), new Item(CUPS[tier][1], 1) })) {
            p.sendMessage("You need space in your backpack to pour the tea."); return;
        }
        p.sendMessage("You pour a cup of tea.");
    }

    /** Kettle on a water source / full kettle on a range or fire; false when this is not a tea step. */
    static boolean useOn(Player p, WorldObject o, String[] ops, int slot, int item) {
        boolean water = ops != null && java.util.Arrays.asList(ops).contains("Fill"), cook = ops != null && java.util.Arrays.asList(ops).contains("Cook at");
        if (item == KETTLE && water) {
            if (Native950Skilling.exchangeSlot(p, slot, KETTLE, 1, new Item[] { new Item(FULL_KETTLE, 1) })) p.sendMessage("You fill the kettle with water.");
            return true;
        }
        if (item == FULL_KETTLE && cook) {
            if (Native950Skilling.exchangeSlot(p, slot, FULL_KETTLE, 1, new Item[] { new Item(HOT_KETTLE, 1) })) p.sendMessage("You boil the water in the kettle.");
            return true;
        }
        return false;
    }

    public static boolean drinkable(int item) { return cupTier(item, 1) >= 0 || cupTier(item, 2) >= 0; }
    /** Drink: Construction rises to its base level plus the cup's tier (never lowering a higher boost). */
    public static void drink(Player p, int slot, int item) {
        int tier = Math.max(cupTier(item, 1), cupTier(item, 2));
        if (tier < 0 || !Native950Skilling.exchangeSlot(p, slot, item, 1, new Item[] { new Item(CUPS[tier][0], 1) })) return;
        int base = p.getSkills().getLevelForXp(Skills.CONSTRUCTION), boosted = base + tier + 1;
        if (p.getSkills().getLevel(Skills.CONSTRUCTION) < boosted) p.getSkills().set(Skills.CONSTRUCTION, boosted);
        p.sendMessage("You drink the tea. It boosts your Construction level.");
    }
}
