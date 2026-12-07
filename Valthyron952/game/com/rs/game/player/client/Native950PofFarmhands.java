package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950PofData.Breed;
import com.rs.game.player.client.Native950PofState.Animal;

import java.util.ArrayList;
import java.util.List;

/**
 * Farmhands ([[Farmhand]], hired at the Farmers' Market): eight babysitters that stop the animals of one pen growing
 * past adolescence (small-pen Thing and Handy, medium-pen Zygomaid and Emile, large-pen Dorbo and Teensy, and Karen and
 * Susan for any pen), each charging its per-use fee in beans when it holds an animal back; Callia, who takes the baby
 * that would fill the breeding pen and stores it unchecked (ten each of up to three kinds, 10 beans per use); and Adam
 * Antite, the trapper, sent off for six hours to bring back a random unchecked animal (100 beans per use; never a
 * shiny, royal dragon eggs 1 in 1,011,001).
 */
public final class Native950PofFarmhands {
    private Native950PofFarmhands() { }

    public static final String[] NAMES = {"Thing", "Handy", "Zygomaid", "Emile", "Dorbo", "Teensy", "Karen", "Susan", "Callia", "Adam Antite"};
    /** 1 small, 2 medium, 3 large, 0 any pen (babysitters), -1 not a babysitter. */
    public static final int[] SIZE = {1, 1, 2, 2, 3, 3, 0, 0, -1, -1};
    public static final int[] PRICE = {1000, 1000, 2000, 2000, 3500, 3500, 3500, 3500, 2500, 5000};
    public static final int[] FEE = {2, 2, 5, 5, 10, 10, 10, 10, 10, 100};
    public static final int CALLIA = 8, ADAM = 9;
    public static final long TRAPPER_TIME = 6 * Native950PofFarm.HOUR;
    /** Cache: Callia multi-NPC 8942 (varbit 43318, 1 = shown) and Adam Antite multi-NPC 8944 (varbit 43309: 1 Send off, 3 Collect). */
    public static final int CALLIA_NPC = 8942, CALLIA_VARBIT = 43318, ADAM_NPC = 8944, ADAM_VARBIT = 43309;
    public static final int[][] TILES = {{2672, 3374}, {2656, 3358}};

    static boolean hired(Native950PofState s, int hand) { return (s.farmhands & 1 << hand) != 0; }

    /** Pens a farmhand may work in (farmhand dbtable 38 col 17 / col 3): size-matched babysitters in their own pens, Karen and
     *  Susan in any pen including the breeding pen, Callia in the breeding pen only; never on the Anachronia farm. */
    static boolean fits(int hand, int pen) {
        if (hand < 0 || hand > CALLIA || pen < 0 || Native950PofData.farmOf(pen) != Native950PofData.MANOR) return false;
        if (hand == CALLIA) return pen == Native950PofData.BREEDING_PEN;
        return SIZE[hand] == 0 || pen != Native950PofData.BREEDING_PEN && Native950PofData.PEN_SIZE[pen] == SIZE[hand];
    }

    /** Callia stores a newborn as its unchecked item; false when she is not hired, is full, or cannot be paid. */
    static boolean collect(Native950PofState s, Animal child) {
        if (!calliaWorking(s) || s.beans < FEE[CALLIA]) return false;
        Breed b = child.breedDef();
        if (b.shinyBreed || child.shiny) return false; // a shiny baby stays in the pen
        int item = b.index == Native950PofData.BREED_TUTORIAL_RABBIT ? 43589 : b.unchecked[b.unchecked.length - 1];
        int slot = -1;
        for (int i = 0; i < 3; i++) if (s.calliaItem[i] == item && s.calliaCount[i] < 10) { slot = i; break; }
        if (slot < 0) for (int i = 0; i < 3; i++) if (s.calliaCount[i] == 0) { slot = i; break; }
        if (slot < 0) return false;
        s.calliaItem[slot] = item; s.calliaCount[slot]++; s.beans -= FEE[CALLIA];
        return true;
    }

    static int stored(Native950PofState s) { int n = 0; for (int c : s.calliaCount) n += c; return n; }

    /** Callia's Collect: her stored animals come as noted unchecked animals where the cache has a certificate. */
    static void calliaCollect(Player p, Native950PofState s) {
        if (!hired(s, CALLIA)) { p.sendMessage("You have not hired Callia."); return; }
        int given = 0;
        for (int i = 0; i < 3; i++) {
            if (s.calliaCount[i] == 0) continue;
            int noted = Native950Pof.noted(s.calliaItem[i]);
            Item item = new Item(noted > 0 ? noted : s.calliaItem[i], s.calliaCount[i]);
            if (noted <= 0 && s.calliaCount[i] > 1) { int placed = 0; for (int k = 0; k < s.calliaCount[i]; k++) if (Native950Skilling.giveItems(p, new Item[]{new Item(s.calliaItem[i], 1)})) placed++; else break; s.calliaCount[i] -= placed; given += placed; }
            else if (Native950Skilling.giveItems(p, new Item[]{item})) { given += s.calliaCount[i]; s.calliaCount[i] = 0; }
            if (s.calliaCount[i] == 0) s.calliaItem[i] = 0;
        }
        p.sendMessage(given == 0 ? "Callia has nothing for you to collect." : "Callia hands you " + given + " unchecked " + (given == 1 ? "animal." : "animals."));
    }

    static int trapperState(Native950PofState s, long now) {
        if (!hired(s, ADAM)) return 0;
        if (s.trapperSent == 0) return 1;
        return now - s.trapperSent >= TRAPPER_TIME ? 3 : 2;
    }

    static void trapper(Player p, Native950PofState s, long now) {
        int state = trapperState(s, now);
        if (state == 0) p.sendMessage("You have not hired Adam Antite.");
        else if (state == 1) {
            if (s.beans < FEE[ADAM]) { p.sendMessage("Adam wants 100 beans from your pouch for each trip."); return; }
            s.beans -= FEE[ADAM]; s.trapperSent = now;
            p.sendMessage("You send Adam Antite off to trap an animal. He will be back in six hours.");
        } else if (state == 2) {
            long left = TRAPPER_TIME - (now - s.trapperSent);
            p.sendMessage("Adam Antite is still out trapping. He will be back in about " + Math.max(1, left / 60_000L) + " minutes.");
        } else {
            int animal = Native950PofDrops.trapper(Native950Pof.random);
            if (!Native950Skilling.giveItems(p, new Item[]{new Item(animal, 1)})) { p.sendMessage("You need a free backpack space for Adam's catch."); return; }
            s.trapperSent = 0;
            p.sendMessage("Adam Antite hands you an unchecked " + com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(animal).getName().replace(" (unchecked)", "").toLowerCase() + ".");
        }
    }

    // ---- assignment ([[Farmhand]]: up to three per pen, each farmhand in one pen at a time; the Farmhands tab of the
    // Animal Info screen, Native950PofUi). Keys are the client's enum 1667 keys (index + 1).

    /** Hired flag varbits of keys 1..9 (varp 8352 bits 15-23; script 2641) and the assignment varbits: pen inventory
     *  851 + pen, slot 1..3 -> 43252 + pen * 3 + slot - 1 (varps 8346-8350; script 2645). */
    public static final int HIRED_VARBIT = 43310, ASSIGN_VARBIT = 43252, SLOTS = 3, KEYS = 9;

    /** {pen, slot} of a farmhand's assignment, or null. */
    static int[] where(Native950PofState s, int hand) {
        for (int pen = 0; pen < Native950PofData.PENS; pen++) for (int k = 0; k < SLOTS; k++) if (s.hands[pen][k] == hand + 1) return new int[]{pen, k};
        return null;
    }
    /** The first babysitter watching a pen (index), -1 none. */
    static int sitter(Native950PofState s, int pen) {
        if (pen < 0) return -1;
        for (int k = 0; k < SLOTS; k++) { int h = s.hands[pen][k] - 1; if (h >= 0 && h < CALLIA && hired(s, h)) return h; }
        return -1;
    }
    /** Callia collects only while hired and assigned to the breeding pen (dbrow 1512 col 17 = pen row 329). */
    static boolean calliaWorking(Native950PofState s) {
        int[] at = where(s, CALLIA);
        return hired(s, CALLIA) && at != null && at[0] == Native950PofData.BREEDING_PEN;
    }
    /** Version-1 saves: a hired Callia worked unassigned; she keeps working from the breeding pen. */
    static void migrate(Native950PofState s) {
        if (!hired(s, CALLIA) || where(s, CALLIA) != null) return;
        int[] slots = s.hands[Native950PofData.BREEDING_PEN];
        for (int k = 0; k < SLOTS; k++) if (slots[k] == 0) { slots[k] = CALLIA + 1; return; }
    }
    /** Assigns a hired farmhand to the first free slot of a pen (moving it from any other pen); null or a refusal. */
    static String assign(Native950PofState s, int hand, int pen) {
        if (hand < 0 || hand >= CALLIA + 1 || !hired(s, hand)) return "You have not hired that farmhand.";
        if (!fits(hand, pen)) return NAMES[hand] + " can't work in this pen.";
        int[] at = where(s, hand);
        if (at != null && at[0] == pen) return NAMES[hand] + " is already working in this pen.";
        int free = -1;
        for (int k = 0; k < SLOTS; k++) if (s.hands[pen][k] == 0) { free = k; break; }
        if (free < 0) return "This pen already has three farmhands.";
        if (at != null) s.hands[at[0]][at[1]] = 0; // moving pens never refunds ([[Farmhand]])
        s.hands[pen][free] = hand + 1;
        return null;
    }
    /** Removes the {@code n}-th assigned farmhand (slot order) from a pen; returns the farmhand's index or -1. */
    static int unassign(Native950PofState s, int pen, int n) {
        int seen = 0;
        for (int k = 0; k < SLOTS; k++) {
            if (s.hands[pen][k] == 0) continue;
            if (seen++ == n) { int h = s.hands[pen][k] - 1; s.hands[pen][k] = 0; return h; }
        }
        return -1;
    }
    /** The client variables of the Farmhands tab (hired flags and assignments), for {@link Native950PofFarm#varbits}. */
    static void varbits(Native950PofState s, java.util.Map<Integer, Integer> out) {
        for (int key = 1; key <= KEYS; key++) out.put(HIRED_VARBIT + key - 1, hired(s, key - 1) ? 1 : 0);
        for (int pen = 0; pen <= Native950PofData.BREEDING_PEN; pen++)
            for (int k = 0; k < SLOTS; k++) out.put(ASSIGN_VARBIT + pen * SLOTS + k, s.hands[pen][k]);
    }

    /** Market rows for hiring farmhands. */
    static List<Native950PofMarket.Entry> market() {
        List<Native950PofMarket.Entry> out = new ArrayList<>();
        for (int hand = 0; hand < NAMES.length; hand++) {
            int h = hand;
            String role = h == CALLIA ? "collector" : h == ADAM ? "trapper" : "babysitter, " + (SIZE[h] == 0 ? "any pen" : SIZE[h] == 1 ? "small pen" : SIZE[h] == 2 ? "medium pen" : "large pen");
            out.add(Native950PofMarket.hire(NAMES[h] + " (" + role + ")", PRICE[h], h));
        }
        return out;
    }
}
