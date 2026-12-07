package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static com.rs.game.player.client.Native950QSweptAway.*;

/**
 * Hetty's three crates stay the shared "wrongly labelled" objects. Each player remembers which of the two
 * all-labels-wrong layouts Gus dealt, which crate they sampled, and which label they have pasted on each.
 *
 * <p>The six textbook rows are not all derangements. Gus says every label is wrong, so only these two are dealt:
 * west mixture / middle toads / east newts, and west newts / middle mixture / east toads. Sampling the crate
 * labelled "newts and toads" (the east crate) then tells the player the rest, which is the wiki solution.
 * Any one crate may be sampled; a second sample is refused.
 */
final class Native950QSweptAwayGus {
    static final int NEWT_C = 1, TOAD_C = 2, MIX_C = 3;
    static final int[] LABEL_ITEM = {0, NEWTS_LABEL, TOADS_LABEL, MIX_LABEL};
    /** variant 0: west mix, middle toads, east newts. variant 1: west newts, middle mix, east toads. */
    private static final int[][] TRUTH = {{MIX_C, TOAD_C, NEWT_C}, {NEWT_C, MIX_C, TOAD_C}};

    private Native950QSweptAwayGus() { }

    static int crateIndex(WorldObject o) {
        if (o == null) return -1;
        if (o.getId() == CRATE_TOADS && o.matches(CRATE_WEST)) return 0;
        if (o.getId() == CRATE_NEWTS && o.matches(CRATE_MID)) return 1;
        if (o.getId() == CRATE_MIX && o.matches(CRATE_EAST)) return 2;
        return -1;
    }

    static boolean isLabel(int itemId) { return codeOf(itemId) > 0; }
    static int codeOf(int itemId) {
        if (itemId == NEWTS_LABEL) return NEWT_C;
        if (itemId == TOADS_LABEL) return TOAD_C;
        if (itemId == MIX_LABEL) return MIX_C;
        return 0;
    }

    static int truth(int[] s, int crate) { return TRUTH[s[0] & 1][crate]; }
    static int newtCrate(int[] s) { return s[0] == 0 ? 2 : 0; }

    static int[] state(Player p) {
        Object v = p.getTemporaryAttributtes().get(GUS_STATE);
        return v instanceof int[] && ((int[]) v).length == 8 ? (int[]) v : null;
    }
    static boolean accepted(Player p) { int[] s = state(p); return s != null && s[6] == 1; }
    static boolean newtTaken(Player p) { int[] s = state(p); return s != null && s[5] == 1; }
    static int extracted(Player p) { int[] s = state(p); return s == null ? -1 : s[1]; }
    static int seen(Player p) { int[] s = state(p); return s == null ? 0 : s[7]; }
    static int labelOn(Player p, int crate) { int[] s = state(p); return s == null ? 0 : s[2 + crate]; }

    static boolean allLabelled(Player p) {
        return labelOn(p, 0) != 0 && labelOn(p, 1) != 0 && labelOn(p, 2) != 0;
    }
    static boolean correct(Player p) {
        int[] s = state(p);
        if (s == null || !allLabelled(p)) return false;
        return s[2] == truth(s, 0) && s[3] == truth(s, 1) && s[4] == truth(s, 2);
    }
    static boolean dirty(Player p) {
        int[] s = state(p);
        return s != null && (s[1] >= 0 || s[2] != 0 || s[3] != 0 || s[4] != 0);
    }

    static String crateWhere(int crate) { return crate == 0 ? "western-most" : crate == 1 ? "middle" : "eastern-most"; }
    static String creature(int code) { return code == NEWT_C ? "newt" : "toad"; }

    static boolean deal(Native950QSweptAway q, Player p) {
        if (accepted(p)) return false;
        if (p.getInventory().getFreeSlots() < 3) { p.sendMessage("You need three free backpack spaces for Gus's labels."); return false; }
        final int variant = ThreadLocalRandom.current().nextInt(2);
        final int[] fresh = new int[]{variant, -1, 0, 0, 0, 0, 1, 0};
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], labels(1, 1, 1), () -> q.word(p),
                () -> !accepted(p) && q.at(p, STARTED) && (q.questFlags(p) & HETTY) == 0 && p.getInventory().getFreeSlots() >= 3,
                () -> p.getTemporaryAttributtes().put(GUS_STATE, fresh));
        if (!ok) p.sendMessage("You need three free backpack spaces for Gus's labels.");
        return ok;
    }

    static void extract(Native950QSweptAway q, Player p, int crate) {
        if (!q.valid(p) || q.stage(p) < STARTED || (q.questFlags(p) & HETTY) != 0) {
            p.sendMessage("The crates are Gus's delivery. You have no reason to open them.");
            return;
        }
        if (!accepted(p)) { p.sendMessage("Gus hasn't asked you to sort the crates yet."); return; }
        int[] s = state(p);
        if (allLabelled(p) && correct(p)) {
            takeNewt(q, p, crate, s);
            return;
        }
        if (allLabelled(p)) { p.sendMessage("Those labels still look wrong. Gus will put the crates back if you ask."); return; }
        if (s[1] >= 0) { q.talk.sampleRefused(p); return; }
        int contents = truth(s, crate);
        int drawn = contents == MIX_C ? (ThreadLocalRandom.current().nextInt(2) == 0 ? NEWT_C : TOAD_C) : contents;
        s[1] = crate;
        s[7] = drawn;
        q.talk.sampled(p, drawn);
    }

    private static void takeNewt(Native950QSweptAway q, Player p, int crate, int[] s) {
        if (s[5] == 1 || Native950QuestExchange.owns(p, NEWT)) { p.sendMessage("You've already taken a newt."); return; }
        if (crate != newtCrate(s)) { p.sendMessage("Gus said to take a newt from the newts-only crate."); return; }
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(NEWT, 1)}, () -> q.word(p),
                () -> correct(p) && !newtTaken(p) && !Native950QuestExchange.owns(p, NEWT), () -> s[5] = 1);
        if (ok) p.sendMessage("You take a newt from the newts-only crate.");
        else p.sendMessage("You need a free backpack space to take a newt.");
    }

    static void label(Native950QSweptAway q, Player p, int crate, int itemId) {
        int code = codeOf(itemId);
        if (crate < 0 || code == 0) return;
        if (!accepted(p) || !q.at(p, STARTED) || (q.questFlags(p) & HETTY) != 0) {
            p.sendMessage("You have no reason to relabel these crates.");
            return;
        }
        int[] s = state(p);
        if (s[1] < 0) { p.sendMessage("Gus said to take one creature out of one crate before you relabel anything."); return; }
        if (s[5] == 1) { p.sendMessage("The crates are already sorted."); return; }
        int old = s[2 + crate];
        Item[] back = old == 0 ? new Item[0] : new Item[]{new Item(LABEL_ITEM[old], 1)};
        final int previous = old;
        boolean ok = Native950QuestExchange.exchange(p, new Item[]{new Item(itemId, 1)}, back, () -> q.word(p),
                () -> accepted(p) && labelOn(p, crate) == previous && q.at(p, STARTED),
                () -> s[2 + crate] = code);
        if (!ok) { p.sendMessage("You can't relabel that crate just now."); return; }
        p.sendMessage("You paste the label onto the crate.");
        if (allLabelled(p)) q.talk.labelsDone(p, correct(p));
    }

    /** Puts the dealt layout back and replaces whatever labels the player is still holding. */
    static boolean reset(Native950QSweptAway q, Player p) {
        int[] s = state(p);
        if (s == null) return false;
        Item[] have = heldLabels(p);
        final int variant = s[0];
        boolean ok = Native950QuestExchange.exchange(p, have, labels(1, 1, 1), () -> q.word(p),
                () -> accepted(p) && state(p) == s && q.at(p, STARTED), () -> {
                    s[1] = -1; s[2] = 0; s[3] = 0; s[4] = 0; s[5] = 0; s[7] = 0;
                });
        if (!ok) p.sendMessage("You need enough free backpack space for Gus to hand the three labels back.");
        else if (variant != s[0]) s[0] = variant;
        return ok;
    }

    static boolean replenish(Native950QSweptAway q, Player p) {
        int[] s = state(p);
        if (s == null) return false;
        List<Item> missing = new ArrayList<Item>();
        for (int code = NEWT_C; code <= MIX_C; code++) {
            if (Native950QuestExchange.ordinaryHeld(p, LABEL_ITEM[code], 1)) continue;
            boolean pasted = s[2] == code || s[3] == code || s[4] == code;
            if (!pasted) missing.add(new Item(LABEL_ITEM[code], 1));
        }
        if (missing.isEmpty()) { p.sendMessage("You already have every label that isn't pasted on a crate."); return false; }
        Item[] give = missing.toArray(new Item[missing.size()]);
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], give, () -> q.word(p),
                () -> accepted(p) && state(p) == s, () -> { });
        if (!ok) p.sendMessage("You need " + give.length + " free backpack space" + (give.length == 1 ? "" : "s") + " for the replacement labels.");
        return ok;
    }

    static void stripLabels(Player p) {
        for (int code = NEWT_C; code <= MIX_C; code++) {
            int n = p.getInventory().getNumberOf(LABEL_ITEM[code]);
            if (n > 0) p.getInventory().deleteItem(LABEL_ITEM[code], n);
        }
    }

    private static Item[] heldLabels(Player p) {
        List<Item> have = new ArrayList<Item>();
        for (int code = NEWT_C; code <= MIX_C; code++) {
            int n = 0;
            for (Item i : p.getInventory().getItems().getItems())
                if (i != null && i.getId() == LABEL_ITEM[code] && Native950QuestExchange.ordinary(i)) n += i.getAmount();
            if (n > 0) have.add(new Item(LABEL_ITEM[code], n));
        }
        return have.toArray(new Item[have.size()]);
    }

    private static Item[] labels(int newts, int toads, int mix) {
        return new Item[]{new Item(NEWTS_LABEL, newts), new Item(TOADS_LABEL, toads), new Item(MIX_LABEL, mix)};
    }
}
