package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950PofData.Breed;
import com.rs.game.player.client.Native950PofData.Food;
import com.rs.game.player.client.Native950PofData.Species;
import com.rs.game.player.client.Native950PofState.Animal;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;

import java.util.List;

/**
 * The retail "Animal Info" screen (interface 90) of the player-owned farm: tabs Check Animals / Add/Remove Animals /
 * Farmhands ([[Player-owned farm]]: "Checking an animal will open the Animal Info interface"; [[Farmhand]]: "right clicking a
 * paddock's gate and clicking on a tab called farmhands"). Replaces pass 1's pen/animal dialogue menus.
 *
 * <p>Client contract (cache scripts, 28 Sep 2026):
 * <ul>
 * <li>Script 359 (18 int + 9 string args, run by the server) draws the Check tab for one animal and switches tabs:
 * i0 = 1 hides the tab bar (backpack/barn info), i1 = the inventory holding the animal (pen 851-857/877-881, barn 859,
 * backpack 93; script 2646 turns it into the pen dbrow), i2 = its slot, i4 = Cure button enabled, i5 happiness, i6 health
 * (0-100), i7 = Gather button enabled, i8-i10 = trait structs (-1 none), i11 = the NPC shown (enum 14311 of the display
 * code), i12 = model zoom (NPC param 7479), i13 = NPC param 3857 (model animation), i14 = tab, i15-i17 = weight/speed/
 * attractiveness (0-2,047, script 15450 greys the honeycomb buttons at the maximum); s0 name, s1 breed, s2 growth stage,
 * s3 weight, s4 speed, s5 attractiveness, s6 food line, s7 examine line, s8 paddock size.</li>
 * <li>Tab 1 (script 3696 via 4185/4196) builds the paddock and backpack cards from the pen inventory and inventory 93 and
 * their obj vars ({@link Native950PofObjVars}). Each card's click layer is a child of 90:10 (paddock) or 90:17 (backpack)
 * whose sub-id is the inventory slot (script 10899 creates it at the running counter; 4198 fills the skipped slots), with
 * op 1 "Select" (client panel 90:43 via script 1009) and op 2 "Remove"/"Add". The panel's buttons 59 Remove / 60 Add act on
 * the last selected card; 58 Cancel is client-only.</li>
 * <li>varp 8067 = the pen inventory shown (script 3694 -> 2646); varps 8069-8071 = the shown animal's trait structs (363).</li>
 * </ul>
 * Buttons: tabs 68/65/150, 73 Examine (disease), 76 Remove, 79 Gather Produce, 114/115 previous/next animal, 118 and the
 * card panel's 51/52 favourite star, honeycombs 84 medicinal, 86 delicious, 124 dense, 125 runny, 126 sweet (op 2 = Feed max).
 */
public final class Native950PofUi {
    private Native950PofUi() { }

    public static final int IFACE = 90, ROOT = 1477, HOST = 736, WRAPPER = 733, SCRIPT = 359;
    static final int VARP_PEN_INV = 8067, VARP_TRAIT = 8069;
    public static final int TAB_CHECK = 0, TAB_ADD_REMOVE = 1, TAB_FARMHANDS = 2;
    static final int C_TAB_ADD_REMOVE = 65, C_TAB_CHECK = 68, C_TAB_FARMHANDS = 150, C_EXAMINE = 73, C_REMOVE = 76, C_GATHER = 79,
            C_PREV = 114, C_NEXT = 115, C_FAVOURITE = 118, C_PADDOCK_CARDS = 10, C_BACKPACK_CARDS = 17, C_CANCEL = 58,
            C_PANEL_REMOVE = 59, C_PANEL_ADD = 60, C_PANEL_FAV_A = 51, C_PANEL_FAV_B = 52;
    /** Farmhands tab (script 4197): hiring-pool cards are children of 90:163 with sub id = key - 1 (script 4198 fills the keys
     *  that are not shown), this pen's farmhands children of 90:177 numbered in slot order; op 1 "Select" (panel 90:164 via
     *  script 5452), op 2 "Assign" / "Unassign"; the panel's 175 Add / 174 Remove act on the selection, 173 Cancel. */
    static final int C_HAND_POOL = 163, C_HAND_ASSIGNED = 177, C_HAND_CANCEL = 173, C_HAND_REMOVE = 174, C_HAND_ADD = 175;
    static final int C_FEED_MEDICINAL = 84, C_FEED_DELICIOUS = 86, C_FEED_DENSE = 124, C_FEED_RUNNY = 125, C_FEED_SWEET = 126;
    static final int MEDICINAL = 43947, DELICIOUS = 43945, DENSE = 43949, RUNNY = 43951, SWEET = 43953;
    static final int[] BUTTONS = {C_TAB_ADD_REMOVE, C_TAB_CHECK, C_TAB_FARMHANDS, C_EXAMINE, C_REMOVE, C_GATHER, C_PREV, C_NEXT, C_FAVOURITE,
            C_CANCEL, C_PANEL_REMOVE, C_PANEL_ADD, C_PANEL_FAV_A, C_PANEL_FAV_B, C_HAND_CANCEL, C_HAND_REMOVE, C_HAND_ADD};
    static final int[] FEEDS = {C_FEED_MEDICINAL, C_FEED_DELICIOUS, C_FEED_DENSE, C_FEED_RUNNY, C_FEED_SWEET};

    private static final Object KEY = new Object();

    /** What the open screen shows. */
    static final class View {
        /** Pass-1 pen index, or -1 for the backpack / barn info views. */
        int pen = -1;
        /** The inventory the shown animal sits in (pen inventory, 93 backpack, 859 barn). */
        int inv;
        /** Index of the shown animal in its pen / barn list, or its backpack slot. */
        int index;
        int tab;
        /** The card last selected on the Add/Remove tab: 10 paddock / 17 backpack, and the slot. */
        int cardList = -1, cardSlot = -1;
        /** The farmhand card last selected: 163 pool / 177 this pen, and its sub id. */
        int handList = -1, handSlot = -1;
        long openedAt;
        WorldTile anchor;
        /** Hash of what was last drawn (the farm clock redraws only when the shown data changed). */
        int drawn;
    }
    static View view(Player p) { Object o = p.getTemporaryAttributtes().get(KEY); return o instanceof View ? (View) o : null; }

    public static boolean isOpen(Player p) { return p != null && view(p) != null && p.getInterfaceManager().getInterfaceParentId(IFACE) == (ROOT << 16 | HOST); }

    static void send(Player p, Native950Packets.Packet packet) { if (p != null && p.getRealChannel() != null) p.getRealChannel().write(packet); }

    // ------------------------------------------------------------------ opening

    /** Paddock "Check animals" (tab 0 on the first animal; the Add/Remove tab when the pen is empty) and "Check farmhands". */
    public static void openPen(Player p, int pen, int tab, int index) {
        Native950PofState s = Native950Pof.farm(p);
        if (!s.built(pen)) { p.sendMessage("You need to build this pen first."); return; }
        View v = mount(p);
        v.pen = pen; v.inv = Native950PofObjVars.PEN_INV[pen]; v.cardList = -1; v.cardSlot = -1;
        List<Animal> animals = s.pens[pen].animals;
        v.tab = tab == TAB_CHECK && animals.isEmpty() ? TAB_ADD_REMOVE : tab;
        v.index = Math.max(0, Math.min(index, animals.size() - 1));
        send(p, Native950Packets.varp(VARP_PEN_INV, v.inv));
        Native950PofObjVars.publishPens(p, s);
        Native950Packets.Packet pack = Native950PofObjVars.backpack(p);
        if (pack != null) send(p, pack);
        draw(p, s, v);
    }

    /** "Get info" on a checked animal in the backpack: the Check panel without tabs or pen buttons. */
    public static void openBackpack(Player p, int slot) {
        Animal a = Native950PofItems.animal(p.getInventory().getItem(slot));
        if (a == null) return;
        View v = mount(p);
        v.pen = -1; v.inv = Native950PofObjVars.BACKPACK; v.index = slot; v.tab = TAB_CHECK;
        Native950Packets.Packet pack = Native950PofObjVars.backpack(p);
        if (pack != null) send(p, pack);
        draw(p, Native950Pof.farm(p), v);
    }

    /** An animal of the storm barn (inventory 859). */
    public static void openBarn(Player p, int index) {
        Native950PofState s = Native950Pof.farm(p);
        if (index < 0 || index >= s.barn.size()) return;
        View v = mount(p);
        v.pen = -1; v.inv = Native950PofObjVars.BARN; v.index = index; v.tab = TAB_CHECK;
        send(p, Native950PofObjVars.animals(Native950PofObjVars.BARN, s.barn, 0));
        draw(p, s, v);
    }

    private static View mount(Player p) {
        View v = view(p);
        boolean mounted = isOpen(p);
        if (v == null) { v = new View(); p.getTemporaryAttributtes().put(KEY, v); }
        v.openedAt = System.nanoTime(); v.anchor = new WorldTile(p);
        if (!mounted) {
            send(p, Native950Packets.openSub(ROOT, HOST, IFACE, false));
            p.getInterfaceManager().registerNativeOpen(IFACE, ROOT, HOST);
            send(p, Native950Packets.hideInterface(ROOT, WRAPPER, false));
            for (int c : BUTTONS) send(p, Native950Packets.interfaceEvents(IFACE, c, -1, -1, 2));
            for (int c : FEEDS) send(p, Native950Packets.interfaceEvents(IFACE, c, -1, -1, 2 | 4));
            send(p, Native950Packets.interfaceEvents(IFACE, C_PADDOCK_CARDS, 0, 27, 2 | 4));
            send(p, Native950Packets.interfaceEvents(IFACE, C_BACKPACK_CARDS, 0, 27, 2 | 4));
            send(p, Native950Packets.interfaceEvents(IFACE, C_HAND_POOL, 0, Native950PofFarmhands.KEYS - 1, 2 | 4));
            send(p, Native950Packets.interfaceEvents(IFACE, C_HAND_ASSIGNED, 0, Native950PofFarmhands.SLOTS - 1, 2 | 4));
        }
        return v;
    }

    /** Closes the screen (walking away, another modal, logout). */
    public static void close(Player p) {
        View v = view(p);
        if (v == null) return;
        p.getTemporaryAttributtes().remove(KEY);
        if (p.getInterfaceManager().getInterfaceParentId(IFACE) == (ROOT << 16 | HOST)) {
            send(p, Native950Packets.closeSub(ROOT, HOST));
            p.getInterfaceManager().unregisterNativeOpen(IFACE);
            send(p, Native950Packets.hideInterface(ROOT, WRAPPER, true));
        }
    }

    /** The client's close request (the X runs script 29); an open settling within 0.8 s is not the player's close. */
    public static boolean closeModal(Player p) {
        if (Native950PofGuild.closeModal(p)) return true;
        Object barnOpened = p.getTemporaryAttributtes().get(BARN_KEY);
        if (barnOpened != null) {
            if (barnOpened instanceof Long && System.nanoTime() - (Long) barnOpened < 800_000_000L && barnOpen(p)) return true; // the open settling
            closeStormBarn(p); return true;
        }
        View v = view(p);
        if (v == null) return false;
        if (System.nanoTime() - v.openedAt < 800_000_000L && isOpen(p)) return true;
        close(p); return true;
    }

    /** Session hook: keep the open screen current (farm clock) and close it once the player leaves. Redraws only on change,
     *  so a card the player selected on the Add/Remove tab stays selected. */
    static void tick(Player p, Native950PofState s) {
        View v = view(p);
        if (v == null) return;
        if (!isOpen(p) || v.anchor == null || !p.withinDistance(v.anchor, 16)) { close(p); return; }
        if (signature(p, s, v) == v.drawn) return;
        if (v.pen >= 0) Native950PofObjVars.publishPens(p, s);
        draw(p, s, v);
    }
    static int signature(Player p, Native950PofState s, View v) {
        int h = java.util.Arrays.deepHashCode(args(p, s, v, shown(p, s, v)));
        if (v.pen >= 0) for (Animal a : s.pens[v.pen].animals) h = h * 31 + java.util.Arrays.hashCode(Native950PofObjVars.words(a));
        return h;
    }

    // ------------------------------------------------------------------ drawing

    /** The animal the Check tab shows, or null. */
    static Animal shown(Player p, Native950PofState s, View v) {
        if (v.inv == Native950PofObjVars.BACKPACK) return Native950PofItems.animal(p.getInventory().getItem(v.index));
        List<Animal> list = v.inv == Native950PofObjVars.BARN ? s.barn : v.pen >= 0 ? s.pens[v.pen].animals : null;
        if (list == null || list.isEmpty()) return null;
        if (v.index >= list.size()) v.index = list.size() - 1;
        return list.get(Math.max(0, v.index));
    }

    static void draw(Player p, Native950PofState s, View v) {
        Animal a = shown(p, s, v);
        if (a == null && v.tab == TAB_CHECK) {
            if (v.pen >= 0) v.tab = TAB_ADD_REMOVE; else { close(p); return; }
        }
        Object[] args = args(p, s, v, a);
        v.drawn = signature(p, s, v);
        for (int k = 0; k < 3; k++) send(p, Native950Packets.varp(VARP_TRAIT + k, a == null ? -1 : (Integer) args[8 + k]));
        send(p, Native950Packets.runClientScript(SCRIPT, args));
    }

    /** Script 359's arguments for the shown animal (a may be null on the Add/Remove and Farmhands tabs). */
    static Object[] args(Player p, Native950PofState s, View v, Animal a) {
        Object[] out = new Object[27];
        boolean info = v.pen < 0;
        out[0] = info ? 1 : 0; out[1] = v.inv; out[2] = a == null ? 0 : v.index; out[3] = 0;
        if (a == null) {
            for (int i = 4; i < 18; i++) out[i] = 0;
            out[8] = out[9] = out[10] = -1; out[11] = -1; out[14] = v.tab;
            for (int i = 18; i < 27; i++) out[i] = "";
            return out;
        }
        Breed b = a.breedDef(); Species sp = a.speciesDef();
        boolean pen = v.pen >= 0;
        out[4] = pen && a.disease > 0 ? 1 : 0;
        out[5] = a.happiness; out[6] = a.health;
        out[7] = pen && a.claimed < a.stage && a.disease == 0 ? 1 : 0;
        for (int k = 0; k < 3; k++) out[8 + k] = Native950PofObjVars.traitStruct(b, k, a.traits[k]);
        int npc = Native950PofObjVars.displayNpc(a);
        out[11] = npc;
        out[12] = Native950PofObjVars.npcParam(npc, Native950PofObjVars.P_NPC_ZOOM, 800);
        out[13] = Native950PofObjVars.npcParam(npc, Native950PofObjVars.P_NPC_ANIM, -1);
        out[14] = v.tab;
        int[] stats = Native950PofObjVars.stats(a);
        out[15] = stats[0]; out[16] = stats[1]; out[17] = stats[2];
        int[] body = Native950PofItems.physique(a);
        out[18] = Native950PofObjVars.name(a);
        out[19] = "Breed: " + b.name + (a.shiny && !b.shinyBreed ? " (shiny)" : "") + " (" + (a.female ? "female" : "male") + ")";
        out[20] = "Growth stage: " + stageName(a.stage) + (a.disease > 0 ? " - diseased" : "");
        out[21] = "Weight: " + grams(body[0]);
        out[22] = "Speed: " + body[1] + " gallopers";
        out[23] = "Attractiveness: " + body[2] + " Beauty Marks";
        out[24] = foodLine(s, v, sp);
        out[25] = Native950PofObjVars.rowString(Native950PofObjVars.speciesRow(b), 6);
        out[26] = "Paddock size: " + (sp.size == 1 ? "Small" : sp.size == 2 ? "Medium" : "Large");
        return out;
    }
    static String stageName(int stage) { String n = Native950PofData.STAGE_NAMES[stage]; return Character.toUpperCase(n.charAt(0)) + n.substring(1); }
    static String grams(int g) { return g >= 10_000 ? String.format("%,d", g / 1000) + "kg" : String.format("%,d", g) + "g"; }
    static String foodLine(Native950PofState s, View v, Species sp) {
        if (sp.id == Native950PofData.CHINCHOMPA) return "Eats anything (variety mush).";
        StringBuilder f = new StringBuilder();
        for (Food food : sp.foods) { if (f.length() > 0) f.append(", "); f.append(food.mush.toLowerCase()); }
        String eats = f.length() == 0 ? "Eats nothing." : "Eats " + f + ".";
        if (v.pen < 0) return eats;
        int food = s.pens[v.pen].food;
        return eats + (food == 0 ? " The trough is empty." : " Trough: " + food + ".");
    }

    // ------------------------------------------------------------------ buttons

    /** Button dispatch; true when the action was for this screen (it is always consumed while the screen is ours). */
    public static boolean handle(Player p, Native950Actions.InterfaceAction action) {
        if (Native950PofGuild.handle(p, action)) return true;
        if (handleBarn(p, action)) return true;
        if (action.interfaceId() != IFACE) return false;
        View v = view(p);
        if (v == null || !isOpen(p)) { if (v != null) close(p); return true; }
        Native950PofState s = Native950Pof.farm(p);
        int c = action.componentId(), op = action.option();
        switch (c) {
            case C_TAB_CHECK: v.tab = TAB_CHECK; break;
            case C_TAB_ADD_REMOVE: if (v.pen >= 0) v.tab = TAB_ADD_REMOVE; break;
            case C_TAB_FARMHANDS: if (v.pen >= 0) v.tab = TAB_FARMHANDS; break;
            case C_PREV: case C_NEXT: {
                List<Animal> list = list(p, s, v);
                if (list != null && !list.isEmpty()) v.index = Math.floorMod(v.index + (c == C_NEXT ? 1 : -1), list.size());
                break;
            }
            case C_GATHER: { Animal a = inPen(s, v); if (a != null) Native950Pof.gather(p, s, v.pen, a); break; }
            case C_REMOVE: {
                if (v.inv == Native950PofObjVars.BARN) { takeFromBarn(p, s, v.index); break; }
                Animal a = inPen(s, v);
                if (a != null) Native950Pof.remove(p, s, v.pen, a);
                break;
            }
            case C_EXAMINE: {
                Animal a = inPen(s, v);
                if (a != null && a.disease > 0) { Native950Pof.commit(p, s); close(p); Native950PofDisease.examine(p, v.pen, a); return true; }
                break;
            }
            case C_FAVOURITE: case C_PANEL_FAV_A: case C_PANEL_FAV_B: favourite(p, s, v, c != C_FAVOURITE); break;
            case C_FEED_MEDICINAL: case C_FEED_DELICIOUS: case C_FEED_DENSE: case C_FEED_RUNNY: case C_FEED_SWEET: {
                Animal a = inPen(s, v);
                if (a != null) feed(p, s, a, c, op == 2);
                break;
            }
            case C_PADDOCK_CARDS: case C_BACKPACK_CARDS: {
                int slot = action.slot();
                if (op == 1) { v.cardList = c; v.cardSlot = slot; return true; } // the client shows the panel itself (script 1009)
                card(p, s, v, c, slot);
                break;
            }
            case C_PANEL_ADD: if (v.cardList == C_BACKPACK_CARDS) card(p, s, v, C_BACKPACK_CARDS, v.cardSlot); v.cardList = -1; break;
            case C_PANEL_REMOVE: if (v.cardList == C_PADDOCK_CARDS) card(p, s, v, C_PADDOCK_CARDS, v.cardSlot); v.cardList = -1; break;
            case C_CANCEL: v.cardList = -1; return true;
            case C_HAND_POOL: case C_HAND_ASSIGNED:
                if (op == 1) { v.handList = c; v.handSlot = action.slot(); return true; }
                farmhand(p, s, v, c, action.slot());
                break;
            case C_HAND_ADD: if (v.handList == C_HAND_POOL) farmhand(p, s, v, C_HAND_POOL, v.handSlot); v.handList = -1; break;
            case C_HAND_REMOVE: if (v.handList == C_HAND_ASSIGNED) farmhand(p, s, v, C_HAND_ASSIGNED, v.handSlot); v.handList = -1; break;
            case C_HAND_CANCEL: v.handList = -1; return true;
            default: return true;
        }
        Native950Pof.commit(p, s);
        if (view(p) != v || !isOpen(p)) return true;
        if (v.pen >= 0) Native950PofObjVars.publishPens(p, s);
        else if (v.inv == Native950PofObjVars.BARN) send(p, Native950PofObjVars.animals(Native950PofObjVars.BARN, s.barn, 0));
        Native950Packets.Packet pack = Native950PofObjVars.backpack(p);
        if (pack != null) send(p, pack);
        draw(p, s, v);
        return true;
    }

    static List<Animal> list(Player p, Native950PofState s, View v) {
        if (v.inv == Native950PofObjVars.BARN) return s.barn;
        return v.pen >= 0 ? s.pens[v.pen].animals : null;
    }
    static Animal inPen(Native950PofState s, View v) {
        if (v.pen < 0) return null;
        List<Animal> list = s.pens[v.pen].animals;
        return v.index >= 0 && v.index < list.size() ? list.get(v.index) : null;
    }

    /** An Add/Remove card's action: add the backpack animal in {@code slot}, or remove the paddock animal in {@code slot}. */
    static void card(Player p, Native950PofState s, View v, int list, int slot) {
        if (v.pen < 0 || slot < 0) return;
        if (list == C_BACKPACK_CARDS) {
            if (slot >= 28 || Native950PofItems.animal(p.getInventory().getItem(slot)) == null) return;
            Native950Pof.addToPen(p, s, v.pen, slot);
        } else {
            List<Animal> animals = s.pens[v.pen].animals;
            if (slot >= animals.size()) return;
            Animal a = animals.get(slot);
            // Script 1009: "You can only remove this animal from the 'Check Animals' tab while it has produce to gather."
            if (a.claimed < a.stage) { p.sendMessage("You can only remove this animal from the 'Check Animals' tab while it has produce to gather."); return; }
            Native950Pof.remove(p, s, v.pen, a);
        }
    }

    /** Assign (pool card = key - 1) or unassign (this pen's n-th farmhand) through the Farmhands tab. */
    static void farmhand(Player p, Native950PofState s, View v, int list, int slot) {
        if (v.pen < 0 || slot < 0) return;
        if (list == C_HAND_POOL) {
            String refusal = Native950PofFarmhands.assign(s, slot, v.pen);
            p.sendMessage(refusal != null ? refusal : Native950PofFarmhands.NAMES[slot] + " now works in your " + Native950PofData.PEN_NAMES[v.pen] + ".");
        } else {
            int hand = Native950PofFarmhands.unassign(s, v.pen, slot);
            if (hand >= 0) p.sendMessage(Native950PofFarmhands.NAMES[hand] + " stops working in your " + Native950PofData.PEN_NAMES[v.pen] + ".");
        }
    }

    static void favourite(Player p, Native950PofState s, View v, boolean card) {
        if (card) {
            if (v.cardList == C_BACKPACK_CARDS) { toggleBackpack(p, v.cardSlot); return; }
            if (v.cardList == C_PADDOCK_CARDS && v.pen >= 0 && v.cardSlot >= 0 && v.cardSlot < s.pens[v.pen].animals.size()) {
                Animal a = s.pens[v.pen].animals.get(v.cardSlot); a.favourite = !a.favourite; return;
            }
            return;
        }
        if (v.inv == Native950PofObjVars.BACKPACK) { toggleBackpack(p, v.index); return; }
        List<Animal> list = list(p, s, v);
        if (list != null && v.index >= 0 && v.index < list.size()) { Animal a = list.get(v.index); a.favourite = !a.favourite; }
    }
    static void toggleBackpack(Player p, int slot) {
        if (slot < 0 || slot >= 28) return;
        Item item = p.getInventory().getItem(slot);
        Animal a = Native950PofItems.animal(item);
        if (a == null) return;
        a.favourite = !a.favourite; Native950PofItems.update(item, a); p.getInventory().refresh(slot);
    }

    /** Honeycomb buttons ([[Honeycomb (player-owned farm)]]): medicinal +10% health, delicious +10% happiness; the cosmetic
     *  weight/speed/attractiveness combs are eaten with no lasting change (pass 1 derives those stats). op 2 feeds to the cap. */
    static void feed(Player p, Native950PofState s, Animal a, int button, boolean max) {
        int item = button == C_FEED_MEDICINAL ? MEDICINAL : button == C_FEED_DELICIOUS ? DELICIOUS : button == C_FEED_DENSE ? DENSE
                : button == C_FEED_RUNNY ? RUNNY : SWEET;
        if (a.stage == Native950PofData.EGG) { p.sendMessage("Eggs can't eat that."); return; }
        int fed = 0;
        do {
            if (item == MEDICINAL && a.health >= 100) { if (fed == 0) p.sendMessage("This animal is already the healthiest it can be."); break; }
            if (item == DELICIOUS && a.happiness >= 100) { if (fed == 0) p.sendMessage("This animal is already the happiest it can be."); break; }
            int slot = p.getInventory().items.lookupSlot(item);
            if (slot < 0) { if (fed == 0) p.sendMessage("You don't have any " + com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(item).getName() + " to feed this animal."); break; }
            if (!Native950Skilling.exchangeSlot(p, slot, item, 1, new Item[0])) break;
            if (item == MEDICINAL) a.health = Math.min(100, a.health + 10);
            else if (item == DELICIOUS) a.happiness = Math.min(100, a.happiness + 10);
            fed++;
        } while (max && (item == MEDICINAL || item == DELICIOUS));
        if (fed > 0) p.sendMessage("You feed your " + a.breedDef().name.toLowerCase() + (fed == 1 ? " a honeycomb." : " " + fed + " honeycombs.")
                + " Health " + a.health + "%, happiness " + a.happiness + "%.");
    }

    // ------------------------------------------------------------------ storm barn (interface 41)

    /** Storm barn screen ([[Storm barn]] "The storm barn interface"; the wiki: barn animals open the Animal Info screen):
     *  interface 41 in the central slot (its title onLoad names slot 1007), inventory 859 with obj vars (41:7 "Animals: n/cap"
     *  and 41:11's favourite stars are drawn by the client from it: scripts 5454, 15453; capacity enum 1944 by varbit 43320).
     *  The animal grid 41:10 is initialised with the generic server-run grid script 9234 (-> 9236/9237, the same wrapper
     *  shape as the bank deposit grid 2312 and the 871 withdraw grid 3198: layer, grid, scrollbar, inventory, 0, first, last,
     *  flag, op label) - UNVERIFIED LIVE. Buttons: 41:10 op 1 "Check" -> Animal Info (Remove takes the animal), 41:1 Take all,
     *  41:2 Store all. */
    public static final int BARN_FACE = 41, C_BARN_GRID = 10, C_BARN_TAKE_ALL = 1, C_BARN_STORE_ALL = 2, SCRIPT_GRID = 9234;
    static final Object BARN_KEY = new Object();

    public static boolean barnOpen(Player p) { return p != null && p.getTemporaryAttributtes().get(BARN_KEY) != null && p.getInterfaceManager().getInterfaceParentId(BARN_FACE) == (ROOT << 16 | HOST); }

    public static void openStormBarn(Player p, Native950PofState s) {
        close(p);
        p.getTemporaryAttributtes().put(BARN_KEY, System.nanoTime());
        send(p, Native950PofObjVars.animals(Native950PofObjVars.BARN, s.barn, 0));
        send(p, Native950Packets.openSub(ROOT, HOST, BARN_FACE, false));
        p.getInterfaceManager().registerNativeOpen(BARN_FACE, ROOT, HOST);
        send(p, Native950Packets.hideInterface(ROOT, WRAPPER, false));
        send(p, Native950Packets.runClientScript(SCRIPT_GRID, -1, BARN_FACE << 16 | C_BARN_GRID, -1, Native950PofObjVars.BARN, 0, 0, Native950PofState.BARN_MAX - 1, 0, "Check"));
        send(p, Native950Packets.interfaceEvents(BARN_FACE, C_BARN_GRID, 0, Native950PofState.BARN_MAX - 1, 2));
        send(p, Native950Packets.interfaceEvents(BARN_FACE, C_BARN_TAKE_ALL, -1, -1, 2));
        send(p, Native950Packets.interfaceEvents(BARN_FACE, C_BARN_STORE_ALL, -1, -1, 2));
    }
    static void closeStormBarn(Player p) {
        if (p.getTemporaryAttributtes().remove(BARN_KEY) == null) return;
        if (p.getInterfaceManager().getInterfaceParentId(BARN_FACE) == (ROOT << 16 | HOST)) {
            send(p, Native950Packets.closeSub(ROOT, HOST));
            p.getInterfaceManager().unregisterNativeOpen(BARN_FACE);
            send(p, Native950Packets.hideInterface(ROOT, WRAPPER, true));
        }
    }
    static boolean handleBarn(Player p, Native950Actions.InterfaceAction a) {
        if (a.interfaceId() != BARN_FACE) return false;
        if (!barnOpen(p)) { closeStormBarn(p); return true; }
        Native950PofState s = Native950Pof.farm(p);
        if (a.componentId() == C_BARN_GRID) {
            if (a.slot() >= 0 && a.slot() < s.barn.size()) { closeStormBarn(p); openBarn(p, a.slot()); }
            return true;
        }
        if (a.componentId() == C_BARN_TAKE_ALL) {
            int taken = 0;
            while (!s.barn.isEmpty() && Native950Pof.giveAnimal(p, Native950PofItems.item(s.barn.get(0)))) { s.barn.remove(0); taken++; }
            p.sendMessage(taken == 0 ? (s.barn.isEmpty() ? "Your storm barn is empty." : "You need a free backpack space.") : "You take " + taken + (taken == 1 ? " animal" : " animals") + " from the barn.");
        } else if (a.componentId() == C_BARN_STORE_ALL) {
            int stored = 0;
            for (int slot = 0; slot < 28; slot++) if (storeQuietly(p, s, slot)) stored++;
            p.sendMessage(stored == 0 ? (s.barn.size() >= s.barnCapacity() ? "Your storm barn is full." : "You have no checked animals to store.") : "You store " + stored + (stored == 1 ? " animal" : " animals") + " in the barn.");
        } else return true;
        Native950Pof.commit(p, s);
        send(p, Native950PofObjVars.animals(Native950PofObjVars.BARN, s.barn, 0));
        return true;
    }
    /** Using a checked animal on a storm barn stores it. */
    static void storeInBarn(Player p, Native950PofState s, int slot) {
        if (!s.has(Native950Pof.U_BARN_BUILT) && !s.has(Native950PofState.U_ROOT_BARN_BUILT)) { p.sendMessage("You need to build the storm barn first."); return; }
        Animal a = Native950PofItems.animal(p.getInventory().getItem(slot));
        if (a == null) return;
        if (!storeQuietly(p, s, slot)) { p.sendMessage("Your storm barn is full."); return; }
        p.sendMessage("You store your " + a.breedDef().name.toLowerCase() + " in the barn.");
    }
    static boolean storeQuietly(Player p, Native950PofState s, int slot) {
        Item item = p.getInventory().getItem(slot);
        Animal a = Native950PofItems.animal(item);
        if (a == null || s.barn.size() >= s.barnCapacity() || !Native950Pof.takeSlot(p, slot, item)) return false;
        s.barn.add(a);
        return true;
    }

    /** Barn Remove (Take): the animal goes to the backpack. */
    static void takeFromBarn(Player p, Native950PofState s, int index) {
        if (index < 0 || index >= s.barn.size()) return;
        Animal a = s.barn.get(index);
        if (!Native950Pof.giveAnimal(p, Native950PofItems.item(a))) { p.sendMessage("You need a free backpack space."); return; }
        s.barn.remove(index);
        p.sendMessage("You take your " + a.breedDef().name.toLowerCase() + " from the barn.");
    }
}
