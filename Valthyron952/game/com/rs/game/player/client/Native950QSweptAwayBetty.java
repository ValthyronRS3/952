package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;

import static com.rs.game.player.client.Native950QSweptAway.*;

/**
 * Betty's menagerie. Pens, north to south and west to east:
 * <pre>
 *                 HOLD (6)
 *     BAT (0)   BLACKBIRD (2)   RAT (5)
 *     SNAIL (1) SPIDER (3)      REPTILE (4)
 * </pre>
 * Doors: hold-blackbird; bat-blackbird, blackbird-rat; bat-snail, blackbird-spider, rat-reptile; snail-spider,
 * spider-reptile. A creature can only be placed in an empty pen that shares a door with the pen it was picked up
 * from (or put back in that same pen). Bat and snail start at home and the quick-guide sequence never moves them.
 *
 * <p>Start, which makes the quick guide solvable: bat@bat, snail@snail, blackbird@blackbird, rat@spider,
 * spider@reptile, lizard@rat, holding empty. Sequence: blackbird to holding, rat (from the spider pen) to the
 * blackbird pen, spider (from the reptile pen) to the spider pen, lizard (from the rat pen) to the reptile pen,
 * rat to the rat pen, blackbird back to the blackbird pen.
 */
final class Native950QSweptAwayBetty {
    static final int BAT = 0, SNAIL = 1, BIRD = 2, SPIDER = 3, REPTILE = 4, RAT = 5, HOLD = 6;
    static final int NONE = 0, A_BAT = 1, A_SNAIL = 2, A_BIRD = 3, A_SPIDER = 4, A_REPTILE = 5, A_RAT = 6;
    private static final int[] ITEM = {0, BAT_ITEM, SNAIL_ITEM, BIRD_ITEM, SPIDER_ITEM, REPTILE_ITEM, RAT_ITEM};
    private static final String[] ANIMAL = {"Empty", "Bat", "Snail", "Blackbird", "Spider", "Reptile", "Rat"};
    private static final String[] PEN = {"Bat pen", "Snail pen", "Blackbird pen", "Spider pen", "Reptile pen", "Rat pen", "Holding pen"};
    /** Quick-guide start: rat in the spider pen, spider in the reptile pen, lizard in the rat pen. */
    static final int START = pack(A_BAT, A_SNAIL, A_BIRD, A_RAT, A_SPIDER, A_REPTILE, NONE);
    static final int SOLVED = pack(A_BAT, A_SNAIL, A_BIRD, A_SPIDER, A_REPTILE, A_RAT, NONE);
    private static final boolean[][] ADJ = new boolean[7][7];
    static {
        link(HOLD, BIRD);
        link(BAT, BIRD); link(BIRD, RAT);
        link(BAT, SNAIL); link(BIRD, SPIDER); link(RAT, REPTILE);
        link(SNAIL, SPIDER); link(SPIDER, REPTILE);
    }

    private Native950QSweptAwayBetty() { }

    private static void link(int a, int b) { ADJ[a][b] = ADJ[b][a] = true; }
    private static int pack(int... animals) {
        int state = 0;
        for (int i = 0; i < animals.length; i++) state |= animals[i] << (i * 4);
        return state;
    }
    static int animalAt(int state, int pen) {
        int animal = (state >>> (pen * 4)) & 15;
        return animal >= NONE && animal <= A_RAT ? animal : NONE;
    }
    private static int with(int state, int pen, int animal) {
        int shift = pen * 4;
        return (state & ~(15 << shift)) | (animal << shift);
    }

    static int state(Player p) {
        Object v = p.getTemporaryAttributtes().get(PENS);
        if (v instanceof Integer) return (Integer) v;
        int fresh = START;
        p.getTemporaryAttributtes().put(PENS, fresh);
        return fresh;
    }
    private static int carry(Player p) {
        Object v = p.getTemporaryAttributtes().get(CARRY);
        int animal = v instanceof Integer ? (Integer) v : NONE;
        return animal >= NONE && animal <= A_RAT ? animal : NONE;
    }
    private static int from(Player p) {
        Object v = p.getTemporaryAttributtes().get(CARRY_FROM);
        return v instanceof Integer ? (Integer) v : -1;
    }

    static int penAt(WorldObject o) {
        if (o == null || o.getPlane() != 0) return -1;
        int x = o.getX(), y = o.getY();
        if (y >= 4521 && y <= 4525 && x >= 3229 && x <= 3233) return HOLD;
        if (y >= 4511 && y <= 4515) {
            if (x >= 3220 && x <= 3224) return BAT;
            if (x >= 3229 && x <= 3233) return BIRD;
            if (x >= 3238 && x <= 3242) return RAT;
        }
        if (y >= 4502 && y <= 4506) {
            if (x >= 3220 && x <= 3224) return SNAIL;
            if (x >= 3229 && x <= 3233) return SPIDER;
            if (x >= 3238 && x <= 3242) return REPTILE;
        }
        return -1;
    }

    static boolean solved(Player p) { return carry(p) == NONE && state(p) == SOLVED; }

    static String slate(Player p) {
        int state = state(p);
        StringBuilder out = new StringBuilder("Betty's menagerie. ");
        for (int pen = 0; pen < 7; pen++) out.append(PEN[pen]).append(": ").append(ANIMAL[animalAt(state, pen)]).append(". ");
        int held = carry(p);
        out.append("You are carrying: ").append(held == NONE ? "nothing" : ANIMAL[held]).append(".");
        return out.toString();
    }

    static void move(Native950QSweptAway q, Player p, int pen) {
        if (!q.valid(p) || q.stage(p) < STARTED) { p.sendMessage("The creatures ignore you."); return; }
        int state = state(p);
        int held = carry(p);
        int here = animalAt(state, pen);
        if (held == NONE) {
            if (here == NONE) { p.sendMessage("That pen is empty."); return; }
            if (p.getInventory().getFreeSlots() < 1) { p.sendMessage("You need a free backpack space to carry a creature."); return; }
            final int next = with(state, pen, NONE);
            final int animal = here;
            boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(ITEM[animal], 1)}, () -> q.word(p),
                    () -> state(p) == state && carry(p) == NONE, () -> {
                        p.getTemporaryAttributtes().put(PENS, next);
                        p.getTemporaryAttributtes().put(CARRY, animal);
                        p.getTemporaryAttributtes().put(CARRY_FROM, pen);
                    });
            if (ok) p.sendMessage("You carefully lift the " + ANIMAL[animal].toLowerCase() + " out of the " + PEN[pen].toLowerCase() + ".");
            return;
        }
        if (!Native950QuestExchange.ordinaryHeld(p, ITEM[held], 1)) {
            p.getTemporaryAttributtes().put(CARRY, NONE);
            p.sendMessage("The creature is gone. Ask Lottie to put the menagerie back.");
            return;
        }
        if (here != NONE) {
            p.sendMessage("You can't carry a creature into a pen that already has one.");
            return;
        }
        int source = from(p);
        if (source != pen && (source < 0 || !ADJ[source][pen])) {
            p.sendMessage("These creatures won't go through a door that doesn't join those two pens.");
            return;
        }
        final int next = with(state, pen, held);
        final int animal = held;
        boolean ok = Native950QuestExchange.exchange(p, new Item[]{new Item(ITEM[animal], 1)}, new Item[0], () -> q.word(p),
                () -> state(p) == state && carry(p) == animal && Native950QuestExchange.ordinaryHeld(p, ITEM[animal], 1), () -> {
                    p.getTemporaryAttributtes().put(PENS, next);
                    p.getTemporaryAttributtes().put(CARRY, NONE);
                    p.getTemporaryAttributtes().remove(CARRY_FROM);
                });
        if (!ok) return;
        p.sendMessage("You place the " + ANIMAL[animal].toLowerCase() + " in the " + PEN[pen].toLowerCase() + ".");
        if (next == SOLVED && carry(p) == NONE)
            p.sendMessage("It looks like everyone is in their correct place now. Perhaps you should see if you can open that chest.");
    }

    static void reset(Player p) {
        stripCarried(p);
        p.getTemporaryAttributtes().put(PENS, START);
        p.getTemporaryAttributtes().put(CARRY, NONE);
        p.getTemporaryAttributtes().remove(CARRY_FROM);
        p.sendMessage("Lottie waves a hand and the creatures shuffle back to where they started.");
    }

    static void stripCarried(Player p) {
        for (int i = 1; i < ITEM.length; i++) {
            int n = p.getInventory().getNumberOf(ITEM[i]);
            if (n > 0) p.getInventory().deleteItem(ITEM[i], n);
        }
        if (p.getTemporaryAttributtes() != null) {
            p.getTemporaryAttributtes().remove(CARRY);
            p.getTemporaryAttributtes().remove(CARRY_FROM);
        }
    }

    static boolean untouched(Player p) { return carry(p) == NONE && state(p) == START; }

    static boolean giveSlate(Native950QSweptAway q, Player p) {
        if (Native950QuestExchange.owns(p, SLATE)) {
            if (!Native950QuestExchange.ordinaryHeld(p, SLATE, 1)) p.sendMessage("Your magic slate is in your bank.");
            return false;
        }
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(SLATE, 1)}, () -> q.word(p),
                () -> q.valid(p) && q.stage(p) >= STARTED && !Native950QuestExchange.owns(p, SLATE), () -> { });
        if (!ok) p.sendMessage("You need a free backpack space for the magic slate.");
        return ok;
    }

    static void openChest(Native950QSweptAway q, Player p, WorldObject o) {
        if (!q.valid(p) || q.stage(p) < STARTED || !solved(p)) {
            p.sendMessage("The chest is magically sealed. The menagerie is still out of order.");
            return;
        }
        com.rs.game.World.spawnObject(new com.rs.game.WorldObject(CHEST_OPEN, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()));
        p.sendMessage("The seal releases and the chest opens.");
    }

    static void searchChest(Native950QSweptAway q, Player p) {
        if (!solved(p)) { p.sendMessage("The chest is magically sealed."); return; }
        if ((q.questFlags(p) & BETTY) != 0 || Native950QuestExchange.owns(p, WAND)) {
            p.sendMessage("The chest is empty.");
            return;
        }
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(WAND, 1)}, () -> q.word(p),
                () -> solved(p) && !Native950QuestExchange.owns(p, WAND) && (q.questFlags(p) & BETTY) == 0, () -> { });
        if (ok) p.sendMessage("You find Betty's wand.");
        else p.sendMessage("You need a free backpack space to take Betty's wand.");
    }
}
