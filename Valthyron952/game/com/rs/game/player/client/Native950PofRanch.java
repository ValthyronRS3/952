package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950PofDialogue.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * The Anachronia Dinosaur Farm, or Ranch Out of Time ([[Anachronia Dinosaur Farm]], [[Prehistoric Potterington]],
 * [[Farmers' Market (Anachronia Dinosaur Farm)]]). It runs on the same farm engine as Manor Farm (pens 7-11) and shares
 * the bean pouch and the shared unlocks; this class holds what differs: its deeds and pen construction (Construction
 * level plus wood, vines and stone from the Anachronia base camp), Prehistoric Potterington and her market.
 *
 * <p>The base camp itself is not native here, so its materials are kept in the farm state as a minimal camp store fed by
 * the compacted resource items' own "Send to camp" option (100 of the material per pack, the Town Hall's first tier).
 */
public final class Native950PofRanch {
    private Native950PofRanch() { }

    public static final String[] CAMP = {"wood", "vines", "leaves", "hides", "stone", "clay"};
    public static final int COMPACTED_FIRST = 47932, PACK = 100;
    /** Pens 7-11: deed Farming level, deed price, Construction level, Construction XP, wood/vines/stone of each. */
    static final int[] DEED_LEVEL = {42, 76, 98, 104, 42}, DEED_PRICE = {100, 500, 1000, 1000, 1000}, CONSTRUCTION = {45, 80, 90, 90, 55},
            XP = {3000, 4000, 5000, 5000, 5000}, MATERIALS = {1000, 25000, 75000, 75000, 100000};
    static final String[] DEED_NAMES = {"Small dinosaur pen deed", "Medium dinosaur pen deed", "Large dinosaur pen deed I", "Large dinosaur pen deed II", "Dinosaur breeding pen deed"};

    public static int compacted(int itemId) { int k = itemId - COMPACTED_FIRST; return k >= 0 && k < CAMP.length ? k : -1; }

    static void sendToCamp(Player p, Native950PofState s, int slot, Item item) {
        int k = compacted(item.getId());
        if (k < 0 || !Native950Skilling.exchangeSlot(p, slot, item.getId(), 1, new Item[0])) return;
        s.camp[k] += PACK;
        p.sendMessage("You send the compacted " + CAMP[k] + " to the base camp. It now holds " + s.camp[k] + " " + CAMP[k] + ".");
    }

    static boolean hasDeed(Native950PofState s, int pen) { return (s.rootDeeds & 1 << pen) != 0; }

    /** Build (or, before the deed, explain) an Anachronia pen at its broken paddock. */
    static void build(Player p, Native950PofState s, int pen) {
        int k = pen - Native950PofData.ROOT_FIRST;
        if (!hasDeed(s, pen)) { p.sendMessage("You need the " + DEED_NAMES[k].toLowerCase() + " from Prehistoric Potterington's Farmers' Market."); return; }
        if (p.getSkills().getLevel(Skills.CONSTRUCTION) < CONSTRUCTION[k]) { p.sendMessage("You need a Construction level of " + CONSTRUCTION[k] + " to build this pen."); return; }
        int need = MATERIALS[k];
        if (s.camp[0] < need || s.camp[1] < need || s.camp[4] < need) {
            p.sendMessage("Building this pen takes " + need + " each of wood, vines and stone from the base camp (you have " + s.camp[0] + ", " + s.camp[1] + " and " + s.camp[4] + ").");
            return;
        }
        s.camp[0] -= need; s.camp[1] -= need; s.camp[4] -= need;
        s.builtMask |= 1 << pen;
        p.getSkills().addXp(Skills.CONSTRUCTION, XP[k]);
        p.setNextAnimation(new Animation(898));
        p.sendMessage("You build the " + Native950PofData.PEN_NAMES[pen] + ".");
    }

    /** Prehistoric Potterington: Talk to, Farmers' Market, Farm information, Toggle icons (Manor tutorial required first). */
    static void potterington(Player p, Native950PofState s, int option) {
        int npc = Native950PofData.PREHISTORIC_POTTERINGTON;
        if (s.tutorial < Native950PofTutorial.DONE) {
            Native950PofDialogue.open(p, Native950PofDialogue.npcPage(npc, "My great-great-granddaughter runs the Manor Farm near Ardougne. Learn the ropes with her first, and then we'll talk dinosaurs."));
            return;
        }
        if (option == 3) { market(p); return; }
        if (option == 4) { info(p, s); return; }
        if (option == 5) {
            if (!s.has(Native950PofState.U_ICONS)) p.sendMessage("You need to buy the status icons from the Farmers' Market first.");
            else { s.unlocks ^= Native950PofState.U_ICONS_ON; p.sendMessage("Status icons are now " + (s.has(Native950PofState.U_ICONS_ON) ? "on." : "off.")); }
            return;
        }
        Native950PofDialogue.open(p, Native950PofDialogue.npcPage(npc, "Welcome to our little plot of land on this weird little island. Frogs, salamanders, jadinkos - and bloody great death lizards. Could be worse."),
                Native950PofDialogue.choose("Prehistoric Potterington",
                        "Farmers' Market", (Runnable) () -> market(p),
                        "Farm information", (Runnable) () -> info(p, Native950Pof.farm(p)),
                        "Goodbye", (Runnable) () -> { }));
    }

    static void info(Player p, Native950PofState s) {
        StringBuilder b = new StringBuilder();
        for (int pen = Native950PofData.ROOT_FIRST; pen < Native950PofData.PENS; pen++) {
            if (!s.built(pen)) continue;
            Native950PofData.Species sp = Native950PofData.species(s.species(pen));
            b.append(Native950PofData.PEN_NAMES[pen]).append(": ").append(s.pens[pen].animals.size()).append(sp == null ? " (empty)" : " " + sp.plural).append(". ");
        }
        p.sendMessage("Beans: " + s.beans + ". Base camp: " + s.camp[0] + " wood, " + s.camp[1] + " vines, " + s.camp[4] + " stone.");
        p.sendMessage(b.length() == 0 ? "You have not built any dinosaur pens yet." : b.toString().trim());
    }

    static void market(Player p) { Native950PofMarketUi.openNearest(p,true); }

    private static Native950PofMarket.Entry deed(int k) {
        int pen = Native950PofData.ROOT_FIRST + k;
        return new Native950PofMarket.Entry(DEED_NAMES[k], DEED_PRICE[k], (p, s) -> {
            if (hasDeed(s, pen)) return "You already own this deed.";
            if (Native950PofMarket.farming(p) < DEED_LEVEL[k]) return "You need level " + DEED_LEVEL[k] + " Farming to buy this deed.";
            if (k == 3 && !hasDeed(s, Native950PofData.ROOT_FIRST + 2)) return "You need Large dinosaur pen deed I first.";
            return null;
        }, (p, s) -> { s.rootDeeds |= 1 << pen; return true; });
    }

    static List<Native950PofMarket.Entry> upgrades() {
        List<Native950PofMarket.Entry> out = new ArrayList<>();
        for (int k = 0; k < 5; k++) out.add(deed(k));
        // Shared with the Manor market (the wiki marks these "Unlock is shared").
        for (Native950PofMarket.Entry e : Native950PofMarket.upgrades())
            if (e.label.equals("Bank chest") || e.label.equals("Farm totem") || e.label.equals("Noted produce") || e.label.startsWith("Multiple trait boost")
                    || e.label.startsWith("Storm barn")) out.add(e);
        out.add(new Native950PofMarket.Entry("Anachronia storm barn deeds", 7500,
                (p, s) -> s.has(Native950PofState.U_ROOT_BARN) ? "You already own this." : !s.has(Native950PofState.U_BARN) ? "You need the storm barn deeds before you can buy this." : null,
                (p, s) -> { s.unlocks |= Native950PofState.U_ROOT_BARN; return true; }));
        out.add(unlock("Animals can now breed in small dinosaur pens", 6000, Native950PofState.U_ROOT_BREED_SMALL));
        out.add(unlock("Animals can now breed in medium dinosaur pens", 8000, Native950PofState.U_ROOT_BREED_MEDIUM));
        out.add(unlock("Animals can now breed in large dinosaur pens", 10000, Native950PofState.U_ROOT_BREED_LARGE));
        return out;
    }
    private static Native950PofMarket.Entry unlock(String label, int price, int bit) {
        return new Native950PofMarket.Entry(label, price, (p, s) -> s.has(bit) ? "You already own this." : null, (p, s) -> { s.unlocks |= bit; return true; });
    }

    static List<Native950PofMarket.Entry> animals() {
        List<Native950PofMarket.Entry> out = new ArrayList<>();
        int small = Native950PofData.ROOT_FIRST;
        out.add(new Native950PofMarket.Entry("Green frog", 100, (p, s) -> Native950PofMarket.farming(p) < 42 ? "You need level 42 Farming to buy frogs."
                : !hasDeed(s, small) ? "You need a small dinosaur pen deed to buy frogs." : null, (p, s) -> true, 48776));
        out.add(new Native950PofMarket.Entry("Green salamander", 100, (p, s) -> Native950PofMarket.farming(p) < 102 ? "You need level 102 Farming to buy salamanders."
                : !hasDeed(s, small) ? "You need a small dinosaur pen deed to buy salamanders." : null, (p, s) -> true, 48884));
        out.add(new Native950PofMarket.Entry("Harvest potion", 1000, (p, s) -> null, (p, s) -> true, 48974));
        return out;
    }
}
