package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * The Tuai Leit berry planter (RS3 wiki <i>Berry planter</i>): two adjacent planter spots (multilocs 104713 and 104714 on
 * varbits 33895 and 33898) where the sixteen berries of the Arc are grown and cross-pollinated.
 *
 * <p>The multiloc tables fix the client states: 0 empty (104710), 1 planted (104711), 2 sprouted (104712), 3-18 the
 * growing bush of berry <i>i</i> (Rumberry 104664 ... Musaberry 104709, no options), 19-34 the ready bush [Forage]
 * (Rumberry 104662 ... Musaberry 104707) - the same berry order as the items (Rumberry 38627 ... Musaberry 38642) and
 * seeds (38643 ... 38658). Growth follows the wiki's table: 42 hours in all, "Planted" until 31.5 hours are left,
 * "Sprouted" until 10.5, then "Growing", then "Ready".
 *
 * <p>Foraging a ready bush destroys it and puts "the entire amount of berries and seeds" in the backpack, with the
 * bush's Farming XP (2,000 - 8,500, none below Farming 86); the neighbouring spot's berry decides the cross-pollinated
 * seed ("100% with a correct combination"). ASSUMPTION: the yield (175 berries and 7 seeds) is the wiki's average for
 * a harvest ("191.96 berries and 7.5 seeds with the 10% extra yield") without that 10%, which Ani's reward then adds.
 * Growing all sixteen berries earns Ani's reward: 50,000 Farming XP (the wiki's lamp, paid directly) and 10% more
 * experience and yield from the planter.
 */
final class Native950ArcBerries {
    static final int SPOT_A = 104713, SPOT_B = 104714, VARBIT_A = 33895, VARBIT_B = 33898;
    static final int FIRST_BERRY = 38627, FIRST_SEED = 38643, ANI = 23371, ANI_REWARD = 1 << 16;
    static final String[] NAMES = {"Rumberry", "Exuberry", "Fireberry", "Blisterberry", "Mournberry", "Stoneberry", "Stormberry", "Rosaberry",
            "Squiffberry", "Meloberry", "Jitterberry", "Cocoaberry", "Smoulderberry", "Sourberry", "Gloomberry", "Musaberry"};
    static final int[] XP = {2000, 2000, 3000, 5000, 5000, 3000, 3000, 5000, 8500, 8500, 8500, 8500, 8500, 8500, 8500, 5000};
    static final long GROW_MINUTES = 42 * 60, SPROUT_AT = GROW_MINUTES - 31 * 60 - 30, GROWING_AT = GROW_MINUTES - 10 * 60 - 30;
    static final int YIELD_BERRIES = 175, YIELD_SEEDS = 7;
    enum B { RUM, EXU, FIRE, BLISTER, MOURN, STONE, STORM, ROSA, SQUIFF, MELO, JITTER, COCOA, SMOULDER, SOUR, GLOOM, MUSA }
    /** The wiki's cross-pollination table: {a, b, result}. */
    static final int[][] CROSSES = {
            {0, 1, 2}, {0, 2, 3}, {1, 2, 4}, {0, 5, 7}, {0, 3, 8}, {0, 4, 9}, {1, 3, 10}, {1, 4, 11}, {2, 3, 12}, {2, 4, 13}, {3, 4, 14}, {1, 6, 15}};

    private Native950ArcBerries() { }

    static boolean isSpot(WorldObject o) { return o != null && (o.getId() == SPOT_A || o.getId() == SPOT_B); }
    static int slot(WorldObject o) { return o.getId() == SPOT_A ? 0 : 1; }
    static boolean matches(WorldObject o, int clickedId) { return isSpot(o) && clickedId >= 104662 && clickedId <= 104712; }
    static boolean isSeed(int item) { return item >= FIRST_SEED && item < FIRST_SEED + 16; }

    static int cross(int a, int b) {
        for (int[] c : CROSSES) if (c[0] == a && c[1] == b || c[0] == b && c[1] == a) return c[2];
        return -1;
    }

    static long minutes() { return Native950ArcState.clock.getAsLong() / 60_000L; }

    /** The client state of one spot: 0 empty, 1 planted, 2 sprouted, 3+i growing, 19+i ready. */
    static int state(Native950ArcState s, int slot) {
        int berry = s.berry(slot);
        if (berry < 0) return 0;
        long age = minutes() - s.plantedAt(slot);
        if (age >= GROW_MINUTES) return 19 + berry;
        if (age >= GROWING_AT) return 3 + berry;
        if (age >= SPROUT_AT) return 2;
        return 1;
    }

    private static final java.util.Map<Player, Integer> SHOWN = new java.util.WeakHashMap<>();
    static final com.rs.game.WorldTile PLANTER = new com.rs.game.WorldTile(1792, 11955, 0);

    static void publish(Player p) {
        Native950ArcState s = Native950ArcState.get(p);
        int a = state(s, 0), b = state(s, 1);
        SHOWN.put(p, a << 8 | b);
        Native950ArcVars.varbit(p, VARBIT_A, a); Native950ArcVars.varbit(p, VARBIT_B, b); // PASS 2: undeclared varbits go direct
    }

    /** Near the planter, a growth stage that moved on since it was last shown is re-published. */
    static void tick(Player p) {
        if (!p.withinDistance(PLANTER, 40)) return;
        Native950ArcState s = Native950ArcState.get(p);
        Integer shown = SHOWN.get(p);
        if (shown == null || shown != (state(s, 0) << 8 | state(s, 1))) publish(p);
    }

    static boolean acceptsObject(Player p, WorldObject o, int option) { return isSpot(o) && (option == 1 || option == 2); }

    static void useObject(Player p, WorldObject o, int option) {
        Native950ArcState s = Native950ArcState.get(p);
        int slot = slot(o), st = state(s, slot);
        if (st >= 19 && option == 1) { harvest(p, slot); return; }
        String what = st == 0 ? "The planter is empty. Use a berry seed on it." : st == 1 ? NAMES[s.berry(slot)] + " seeds have been planted."
                : st == 2 ? "The " + NAMES[s.berry(slot)].toLowerCase() + " seeds have sprouted." : st < 19 ? "A " + NAMES[s.berry(slot)].toLowerCase() + " bush is growing."
                : "The " + NAMES[s.berry(slot)].toLowerCase() + " bush is ready to forage.";
        long left = s.berry(slot) < 0 ? 0 : Math.max(0, GROW_MINUTES - (minutes() - s.plantedAt(slot)));
        p.sendMessage(what + (left > 0 ? " (about " + (left / 60) + "h " + (left % 60) + "m left)" : ""));
    }

    static boolean acceptsItemOnObject(Player p, WorldObject o, int item) { return isSpot(o) && isSeed(item); }

    static boolean plant(Player p, WorldObject o, int slotInPack, int item) {
        Native950ArcState s = Native950ArcState.get(p);
        int slot = slot(o);
        if (s.berry(slot) >= 0) { p.sendMessage("Something is already growing there."); return false; }
        if (!Native950Skilling.exchangeSlot(p, slotInPack, item, 1, new Item[0])) return false;
        s = Native950ArcState.get(p);
        s.setBerry(slot, item - FIRST_SEED, minutes()); s.save(p);
        publish(p);
        p.setNextAnimation(new com.rs.game.Animation(2291));
        p.sendMessage("You plant the " + NAMES[item - FIRST_SEED].toLowerCase() + " seed in the planter.");
        return true;
    }

    static boolean harvest(Player p, int slot) {
        Native950ArcState s = Native950ArcState.get(p);
        int berry = s.berry(slot);
        if (berry < 0 || state(s, slot) < 19) return false;
        boolean tended = (s.berriesFound & ANI_REWARD) != 0;
        int berries = tended ? YIELD_BERRIES * 11 / 10 : YIELD_BERRIES, seeds = tended ? YIELD_SEEDS * 11 / 10 : YIELD_SEEDS;
        int other = s.berry(1 - slot), crossed = other < 0 ? -1 : cross(berry, other);
        java.util.List<Item> out = new java.util.ArrayList<>();
        out.add(new Item(FIRST_BERRY + berry, berries)); out.add(new Item(FIRST_SEED + berry, seeds));
        if (crossed >= 0) out.add(new Item(FIRST_SEED + crossed, 1));
        if (!Native950Skilling.giveItems(p, out.toArray(new Item[0]))) { p.sendMessage("You need more backpack space for the harvest."); return false; }
        s = Native950ArcState.get(p);
        s.setBerry(slot, -1, 0); s.berriesFound |= 1 << berry; s.save(p);
        if (p.getSkills().getLevelForXp(Skills.FARMING) >= 86) p.getSkills().addXp(Skills.FARMING, XP[berry] * (tended ? 1.1 : 1.0));
        publish(p);
        p.setNextAnimation(new com.rs.game.Animation(2281));
        p.sendMessage("You forage the " + NAMES[berry].toLowerCase() + " bush" + (crossed >= 0 ? " and find a cross-pollinated " + NAMES[crossed].toLowerCase() + " seed!" : "."));
        return true;
    }

    /** Ani's reward for all sixteen berries; true when it was paid now. */
    static boolean aniReward(Player p) {
        Native950ArcState s = Native950ArcState.get(p);
        if ((s.berriesFound & 0xFFFF) != 0xFFFF || (s.berriesFound & ANI_REWARD) != 0) return false;
        // PASS 2: the reward is the Farming XP lamp (wiki "Farming XP lamp (Ani)", 39004, 50,000 XP when rubbed).
        if (!Native950Skilling.giveItem(p, Native950ArcLamps.FARMING_LAMP, 1)) { p.sendMessage("You need a free backpack space for Ani's reward."); return true; }
        s = Native950ArcState.get(p); s.berriesFound |= ANI_REWARD; s.save(p);
        p.sendMessage("Ani hands you a Farming XP lamp. From now on you gain 10% more experience and berries when harvesting berries.");
        return true;

    }
}
