package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;

import static com.rs.game.player.client.Native950QPurpleCat.*;
import static com.rs.game.player.client.Native950QSweptAway.BAT_ITEM;
import static com.rs.game.player.client.Native950QSweptAway.BIRD_ITEM;
import static com.rs.game.player.client.Native950QSweptAway.RAT_ITEM;
import static com.rs.game.player.client.Native950QSweptAway.REPTILE_ITEM;
import static com.rs.game.player.client.Native950QSweptAway.SNAIL_ITEM;
import static com.rs.game.player.client.Native950QSweptAway.SPIDER_ITEM;

/**
 * Purple Cat reuse of Betty's menagerie. Same pens/doors as {@link Native950QSweptAwayBetty}, but a different
 * scramble and the requirement that every animal is moved at least once before the chest opens.
 *
 * <p>Start (wiki holding-pen diagram, viewed from the south): bat@bat, spider@snail, blackbird@blackbird,
 * snail@spider, rat@reptile, lizard@rat, holding empty.
 */
final class Native950QPurpleCatBetty {
    static final int BAT = 0, SNAIL = 1, BIRD = 2, SPIDER = 3, REPTILE = 4, RAT = 5, HOLD = 6;
    static final int NONE = 0, A_BAT = 1, A_SNAIL = 2, A_BIRD = 3, A_SPIDER = 4, A_REPTILE = 5, A_RAT = 6;
    private static final int[] ITEM = {0, BAT_ITEM, SNAIL_ITEM, BIRD_ITEM, SPIDER_ITEM, REPTILE_ITEM, RAT_ITEM};
    private static final String[] ANIMAL = {"Empty", "Bat", "Snail", "Blackbird", "Spider", "Reptile", "Rat"};
    private static final String[] PEN = {"Bat pen", "Snail pen", "Blackbird pen", "Spider pen", "Reptile pen", "Rat pen", "Holding pen"};
    private static final String[] HAPPY = {
            "", "He looks extremely happy here.", "He looks extremely happy here.", "She looks extremely happy here.",
            "She looks extremely happy here.", "He looks extremely happy here.", "She looks extremely happy here."
    };
    private static final String[] UNHAPPY = {
            "", "He doesn't seem very happy here.", "He doesn't seem very happy here.", "She doesn't seem very happy here.",
            "She doesn't seem very happy here.", "He doesn't seem very happy here.", "She doesn't look very happy here."
    };
    /** Wiki original scramble for Purple Cat. */
    static final int START = pack(A_BAT, A_SPIDER, A_BIRD, A_SNAIL, A_RAT, A_REPTILE, NONE);
    static final int SOLVED = pack(A_BAT, A_SNAIL, A_BIRD, A_SPIDER, A_REPTILE, A_RAT, NONE);
    static final int ALL_MOVED = (1 << A_BAT) | (1 << A_SNAIL) | (1 << A_BIRD) | (1 << A_SPIDER) | (1 << A_REPTILE) | (1 << A_RAT);
    private static final boolean[][] ADJ = new boolean[7][7];
    static {
        link(HOLD, BIRD);
        link(BAT, BIRD); link(BIRD, RAT);
        link(BAT, SNAIL); link(BIRD, SPIDER); link(RAT, REPTILE);
        link(SNAIL, SPIDER); link(SPIDER, REPTILE);
    }

    private Native950QPurpleCatBetty() { }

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
    private static int moved(Player p) {
        Object v = p.getTemporaryAttributtes().get(MOVED);
        return v instanceof Integer ? (Integer) v : 0;
    }

    static int penAt(WorldObject o) { return Native950QSweptAwayBetty.penAt(o); }

    static boolean readyForChest(Player p) {
        return carry(p) == NONE && state(p) == SOLVED && (moved(p) & ALL_MOVED) == ALL_MOVED;
    }

    static String slate(Player p) {
        int state = state(p);
        StringBuilder out = new StringBuilder("Betty's menagerie. ");
        for (int pen = 0; pen < 7; pen++) out.append(PEN[pen]).append(": ").append(ANIMAL[animalAt(state, pen)]).append(". ");
        int held = carry(p);
        out.append("You are carrying: ").append(held == NONE ? "nothing" : ANIMAL[held]).append(".");
        int left = ALL_MOVED & ~moved(p);
        if (left != 0) {
            out.append(" Still to move:");
            for (int a = A_BAT; a <= A_RAT; a++) if ((left & (1 << a)) != 0) out.append(' ').append(ANIMAL[a]);
            out.append('.');
        } else out.append(" Every creature has been moved at least once.");
        return out.toString();
    }

    static void move(Native950QPurpleCat q, Player p, int pen) {
        if (!q.valid(p) || q.stage(p) != STARTED) { p.sendMessage("The creatures ignore you."); return; }
        if (readyForChest(p)) {
            p.sendMessage("You don't need to move any creatures right now.");
            p.getDialogueManager().startDialogue(new Native950QuestScript(
                    () -> Native950QuestScript.steps(Native950QuestScript.me("I've already put all the creatures in their homes, now I just need to get that magic unguent from Betty's chest."), Native950QuestScript.END),
                    () -> true));
            return;
        }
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
            p.sendMessage("You can't take a creature into a chamber that has another creature inside.");
            return;
        }
        int source = from(p);
        if (source != pen && (source < 0 || !ADJ[source][pen])) {
            p.sendMessage("These creatures won't go through a door that doesn't join those two pens.");
            return;
        }
        final int next = with(state, pen, held);
        final int animal = held;
        final int fromPen = source;
        boolean ok = Native950QuestExchange.exchange(p, new Item[]{new Item(ITEM[animal], 1)}, new Item[0], () -> q.word(p),
                () -> state(p) == state && carry(p) == animal && Native950QuestExchange.ordinaryHeld(p, ITEM[animal], 1), () -> {
                    p.getTemporaryAttributtes().put(PENS, next);
                    p.getTemporaryAttributtes().put(CARRY, NONE);
                    p.getTemporaryAttributtes().remove(CARRY_FROM);
                    if (fromPen != pen) p.getTemporaryAttributtes().put(MOVED, moved(p) | (1 << animal));
                });
        if (!ok) return;
        boolean home = (SOLVED >>> (pen * 4) & 15) == animal;
        p.sendMessage("You put the " + ANIMAL[animal].toLowerCase() + " in the pen. " + (home ? HAPPY[animal] : UNHAPPY[animal]));
        if (readyForChest(p))
            p.getDialogueManager().startDialogue(new Native950QuestScript(
                    () -> Native950QuestScript.steps(Native950QuestScript.me("It looks like everyone is in their correct place now. Perhaps I should see if I can open that chest."), Native950QuestScript.END),
                    () -> true));
    }

    static void reset(Player p) {
        stripCarried(p);
        p.getTemporaryAttributtes().put(PENS, START);
        p.getTemporaryAttributtes().put(CARRY, NONE);
        p.getTemporaryAttributtes().put(MOVED, 0);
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

    static boolean untouched(Player p) { return carry(p) == NONE && state(p) == START && moved(p) == 0; }

    static boolean giveSlate(Native950QPurpleCat q, Player p) {
        if (Native950QuestExchange.owns(p, SLATE)) {
            if (!Native950QuestExchange.ordinaryHeld(p, SLATE, 1)) p.sendMessage("Your magic slate is in your bank.");
            return false;
        }
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(SLATE, 1)}, () -> q.word(p),
                () -> q.valid(p) && q.stage(p) == STARTED && !Native950QuestExchange.owns(p, SLATE), () -> { });
        if (!ok) p.sendMessage("You need a free backpack space for the magic slate.");
        return ok;
    }

    static void openChest(Native950QPurpleCat q, Player p, WorldObject o) {
        if (!q.valid(p) || q.stage(p) != STARTED || !readyForChest(p)) {
            p.sendMessage("The chest is magically sealed. The menagerie is still out of order.");
            return;
        }
        com.rs.game.World.spawnObject(new com.rs.game.WorldObject(CHEST_OPEN, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()));
        p.sendMessage("The seal releases and the chest opens.");
    }

    static void searchChest(Native950QPurpleCat q, Player p) {
        if (!readyForChest(p)) { p.sendMessage("The chest is magically sealed."); return; }
        if (Native950QuestExchange.owns(p, UNGUENT)) {
            p.sendMessage("You find many items of no interest whatsoever.");
            return;
        }
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(UNGUENT, 1)}, () -> q.word(p),
                () -> readyForChest(p) && !Native950QuestExchange.owns(p, UNGUENT), () -> { });
        if (ok) {
            p.sendMessage("You search the chest and find some magic unguent.");
            q.refreshGuide(p);
        } else p.sendMessage("You need a free backpack space to take the magic unguent.");
    }
}
