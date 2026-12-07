package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

/**
 * SKILLS15 cooking: the two usable ogre spit-roasts (RS3 wiki "Ogre spit-roast": "two are unoccupied; these can be used to cook
 * raw chompies without needing to use an iron spit, the larger raw jubbly ..."). Map: multiloc 6895 at 2445,3055,0 and
 * 2629,2992,0 (varbit 10469: 0 empty 3375, 1 raw chompy 3372, 2 cooked chompy 3373, 3 ruined chompy 3374, 6 raw jubbly 12561,
 * 7 cooked jubbly 12562, 8 burnt jubbly 12563 - CACHE-PROVEN; the forms carry their own roasting loc animation 12299, which the
 * client plays itself). The two occupied spits (3373 static) belong to the ogre cooks.
 *
 * <ul>
 *   <li>Cooked chompy on the spit-roast: level 30, 140 XP, 9 ticks, skilling success chart 200/254; "If you fail, you get a
 *       ruined chompy and 2.5 Cooking experience instead." Gate: "Completion of Big Chompy Bird Hunting" (not native: open).</li>
 *   <li>Cooked jubbly: level 41, 160 XP, 9 ticks, chart 190/244, burnt jubbly on failure; "Cooking buffs (e.g. Cooking cape) do
 *       not apply to cooking jubblies." Gate: "Partial completion of Recipe for Disaster: Freeing Skrach Uglogwee" (not native:
 *       open).</li>
 * </ul>
 * INFERRED: the player's sequence is the ordinary cooking sequence 897 (no 950 evidence ties another to the spit-roast).
 */
final class Native950CookingSpitRoast {
    private Native950CookingSpitRoast() { }

    static final int SPIT = 6895, VARBIT = 10469, TICKS = 9;
    static final int RAW_CHOMPY = 2876, COOKED_CHOMPY = 2878, RUINED_CHOMPY = 2880, RAW_JUBBLY = 7566, COOKED_JUBBLY = 7568, BURNT_JUBBLY = 7570;
    /** {raw, cooked, failed, level, xp x10, failure xp x10, chart low, chart high, raw form, cooked form, failed form, cape helps}. */
    static final int[][] FOODS = {
        {RAW_CHOMPY, COOKED_CHOMPY, RUINED_CHOMPY, 30, 1400, 25, 200, 254, 1, 2, 3, 1},
        {RAW_JUBBLY, COOKED_JUBBLY, BURNT_JUBBLY, 41, 1600, 0, 190, 244, 6, 7, 8, 0},
    };

    /** Big Chompy Bird Hunting / Recipe for Disaster are not native: one predicate each, open today. */
    static String questRefusal(Player p, int raw) { return null; }

    static java.util.function.DoubleSupplier random = Math::random;

    static int[] food(int raw) { for (int[] f : FOODS) if (f[0] == raw) return f; return null; }

    static boolean accepts(WorldObject o, int itemId) { return o != null && o.getId() == SPIT && food(itemId) != null; }

    static double burnChance(Player p, int[] food) {
        if (food[11] == 1 && Native950CookingTable.cape(p)) return 0;
        return 100 * (1 - Native950CookingTable.successChance(food[6], food[7], p.getSkills().getLevel(Skills.COOKING)));
    }

    static void varbit(Player p, int value) {
        try { p.getVarsManager().setVarBit(VARBIT, value); } catch (RuntimeException undefined) { }
        Channel c = p.getRealChannel();
        if (c != null) c.write(Native950Packets.varbitLarge(VARBIT, value));
    }

    static void use(Player p, WorldObject spit, int raw) {
        int[] food = food(raw);
        if (p == null || food == null || spit == null) return;
        if (p.getSkills().getLevel(Skills.COOKING) < food[3]) { p.sendMessage("You need a Cooking level of " + food[3] + " to cook this."); return; }
        String refusal = questRefusal(p, raw);
        if (refusal != null) { p.sendMessage(refusal); return; }
        p.getActionManager().setAction(new Action() {
            @Override public boolean start(Player player) {
                if (!process(player)) return false;
                player.faceObject(spit); player.setNextAnimation(new Animation(897)); varbit(player, food[8]);
                setActionDelay(player, TICKS - 1); return true;
            }
            @Override public boolean process(Player player) {
                return Native950Woodcutting.current(spit) && Native950Woodcutting.inReach(player, spit) && player.getInventory().containsItem(raw, 1);
            }
            @Override public int processWithDelay(Player player) {
                if (!process(player)) { varbit(player, 0); return -1; }
                boolean failed = burnChance(player, food) > random.getAsDouble() * 100;
                int out = failed ? food[2] : food[1];
                if (!Native950Skilling.exchange(player, new Item[]{new Item(raw, 1)}, new Item[]{new Item(out, 1)})) { varbit(player, 0); return -1; }
                varbit(player, failed ? food[10] : food[9]);
                double xp = (failed ? food[5] : food[4]) / 10.0;
                if (xp > 0) {
                    Native950ProductionGloves.award(player, Skills.COOKING, xp * (100 + Native950CookingBoosts.outfitPercent(player)) / 100.0);
                    Native950SkillingPets.experience(player, Skills.COOKING, xp);
                }
                if (!failed) { player.addFoodCooked(); Native950AchievementEvents.produced(player, Skills.COOKING, new Item[]{new Item(raw, 1)}, new Item[]{new Item(out, 1)}); }
                player.sendMessage(failed ? "Oops! You accidentally burn the food." : "You successfully cook the food."); // APPROX (wiki silent): the generic Cooking lines
                // APPROX (wiki silent): the finished form shows for two ticks, then the spit is empty again.
                com.rs.game.tasks.WorldTasksManager.schedule(new com.rs.game.tasks.WorldTask() { @Override public void run() { varbit(player, 0); } }, 2);
                return -1;
            }
            @Override public void stop(Player player) { }
        });
    }
}
