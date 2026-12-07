package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.nio.ByteBuffer;

/**
 * SKILLS15 runecrafting: Wizard Elriss (8032 [Talk to, -, Exchange]) in the Runecrafting Guild - the "Runecrafting Guild
 * Rewards" shop and the omni-talisman (RS3 wiki "Runecrafting Guild Rewards", "Runecrafting Guild" -> The omni-talisman,
 * "Transcript:Wizard Elriss", "Runecrafting teleport tablets").
 *
 * <p>Interface 779 "Runecrafting Guild Rewards" is the cache's own shop: script 11443 builds the stock of the category whose
 * enum id is in varp 5428 (tabs 779:11/20/29/38 = enums 379 talismans, 380 runecrafter outfits, 10014 teleport tablets,
 * 10015 miscellaneous) with prices from enum 1680 and affordability from varp 6534 (the currency pouch's Runecrafting guild
 * tokens); item n's button is child n of 779:1 with ops [Buy 1, Buy X]; 779:46 is "Tokens: N". Script 11441 re-runs 11443
 * whenever varp 5428 changes. CACHE-PROVEN (comp.py 779, cs2scan 11441/11443/10899, enums 379/380/1680/10014/10015).
 * Prices (enum 1680) equal the wiki's: talismans 50/125, robes 1,000, master robes 15,000, tablets 15-45, staff 10,000,
 * essence 1. "the max amount of Teleport Tablets that can be bought at once is 50"; essence is "automatically noted" and
 * "members can only buy pure essence from that option" (1437 -> noted pure essence 7937). Master robes "stock=1": one of
 * each owned (APPROX).
 *
 * <p>Omni-talisman 13649: "show her one of each talisman or tiara (for each Runecrafting altar). She will also award them with
 * Runecrafting experience for each (a total of 13,605 experience). She does not keep the talismans." A lost omni-talisman costs
 * 50,000 coins (Transcript:Wizard Elriss: "I suppose I could part with another one for 50,000 coins" - the transcript is more
 * specific than the guild page's "free replacement"). APPROX (wiki silent on the split): each of the 13
 * altars shown pays 13,605 / 13 XP; a wicked hood that has consumed every talisman counts as all of them ("or by showing her a
 * wicked hood that consumed all the related talismans"). Shown altars are saved in feature tag {@value #TAG}.
 */
final class Native950RunecraftingSkills15Rewards {
    private Native950RunecraftingSkills15Rewards() { }

    static final int ELRISS = 8032, FACE = 779, TOKEN = 13650, OMNI = 13649, TAG = 382, VERSION = 1;
    static final int CATEGORY_VARP = 5428, TOKENS_VARP = 6534, BUTTONS = 1, TOKENS_TEXT = 46, MAX_TABLETS = 50;
    static final int[] TABS = {11, 20, 29, 38};
    static final int[] CATEGORIES = {379, 380, 10014, 10015};
    static final double OMNI_XP_TOTAL = 13605;

    // ------------------------------------------------------------------ stock (cache enums, read live)

    static int[] stock(int category) {
        com.rs.cache.loaders.rs3.RS3ClientScriptMap e = com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(category);
        if (e == null) return new int[0];
        int[] out = new int[e.getSize()];
        for (int i = 0; i < out.length; i++) out[i] = e.getIntValue(i);
        return out;
    }
    static int price(int item) {
        com.rs.cache.loaders.rs3.RS3ClientScriptMap e = com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(1680);
        if (e == null || e.getValues() == null || !e.getValues().containsKey((long) item)) return -1;
        return e.getIntValue(item);
    }
    static long tokens(Player p) { return Native950CurrencyPouch.available(p, TOKEN); }
    static boolean tablet(int item) { return item >= 13598 && item <= 13611; }
    static boolean master(int item) { return item >= 21516 && item <= 21519; }
    /** What the player receives for one unit of a stock item. */
    static int delivered(int item) { return item == 1437 ? 7937 : item; }

    // ------------------------------------------------------------------ the window

    private static final Object VIEW = new Object();
    static final class View {
        final NPC npc; final WorldTile origin; int category = CATEGORIES[0]; int pending = -1;
        View(Player p, NPC npc) { this.npc = npc; origin = new WorldTile(p); }
    }
    static View view(Player p) { Object o = p == null ? null : p.getTemporaryAttributtes().get(VIEW); return o instanceof View ? (View) o : null; }
    static boolean current(Player p, View v) {
        return v != null && view(p) == v && Native950InventionScreens.isOpen(p, FACE) && v.origin.matches(p)
            && v.npc != null && !v.npc.hasFinished() && p.withinDistance(v.npc, 3);
    }

    static boolean open(Player p, NPC npc) {
        if (p == null || !Native950InventionScreens.live(p) || !Native950InventionScreens.centralFree(p)) return false;
        p.getDialogueManager().finishDialogue(); p.getActionManager().forceStop(); p.resetWalkSteps(); p.setRouteEvent(null);
        Native950InventionScreens.openCentral(p, FACE, 512, 334);
        View v = new View(p, npc); p.getTemporaryAttributtes().put(VIEW, v);
        for (int tab : TABS) Native950InventionScreens.send(p, Native950Packets.interfaceEvents(FACE, tab, -1, -1, 2));
        render(p, v);
        return true;
    }

    static void render(Player p, View v) {
        long t = tokens(p);
        Native950ArchaeologyUi.varp(p, TOKENS_VARP, (int) Math.min(Integer.MAX_VALUE, t));
        Native950ArchaeologyUi.varp(p, CATEGORY_VARP, v.category);
        Native950InventionScreens.send(p, Native950Packets.interfaceText(FACE, TOKENS_TEXT, "Tokens: " + String.format("%,d", t)));
        Native950InventionScreens.send(p, Native950Packets.interfaceEvents(FACE, BUTTONS, 0, Math.max(0, stock(v.category).length - 1), 6));
        Native950InventionScreens.send(p, Native950Packets.runClientScript(11443));
    }

    public static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        View v = view(p);
        if (v == null || a == null || a.interfaceId() != FACE) return false;
        if (!current(p, v)) { close(p); return true; }
        for (int i = 0; i < TABS.length; i++) if (a.componentId() == TABS[i]) { v.category = CATEGORIES[i]; render(p, v); return true; }
        if (a.componentId() != BUTTONS) return true;
        int[] stock = stock(v.category);
        if (a.slot() < 0 || a.slot() >= stock.length) return true;
        int item = stock[a.slot()];
        if (a.option() == 1) buy(p, v, item, 1);
        else if (a.option() == 2) { v.pending = item; prompt(p); }
        return true;
    }

    // ------------------------------------------------------------------ Buy X

    private static final Object INPUT = new Object();
    static void prompt(Player p) {
        Native950QuantityInput.verify();
        p.getTemporaryAttributtes().put(INPUT, Boolean.TRUE);
        io.netty.channel.Channel c = p.getRealChannel(); if (c == null || !c.isActive()) return;
        c.write(Native950Packets.openSub(1477, 750, 1418, true)); c.write(Native950Packets.openSub(1418, 2, 1469, true));
        c.write(Native950Packets.hideInterface(1477, 748, false));
        c.write(Native950Packets.runClientScript(17396, "How many would you like to buy?"));
    }
    /** The typed amount for a pending Buy X (one marked router line in Native950Interactions). */
    public static boolean count(Player p, long amount) {
        if (p == null || p.getTemporaryAttributtes().remove(INPUT) == null) return false;
        io.netty.channel.Channel c = p.getRealChannel();
        if (c != null && c.isActive()) for (Native950Packets.Packet packet : new Native950QuantityInput().cancelPackets()) c.write(packet);
        View v = view(p);
        if (v == null || v.pending < 0 || !current(p, v) || amount <= 0) return true;
        buy(p, v, v.pending, (int) Math.min(Integer.MAX_VALUE, amount));
        return true;
    }

    // ------------------------------------------------------------------ buying

    static String refusal(Player p, int item, int amount) {
        int price = price(item);
        if (price <= 0) return "That item is not for sale.";
        if (master(item) && Native950RunecraftingSkills15.owns(p, new int[]{item})) return "You already own that item.";
        if ((long) price * amount > tokens(p)) return "You don't have enough Runecrafting guild tokens.";
        return null;
    }

    static boolean buy(Player p, View v, int item, int requested) {
        int amount = tablet(item) ? Math.min(MAX_TABLETS, requested) : master(item) ? 1 : requested;
        int out = delivered(item);
        Native950ItemCatalog.Entry type = Native950Skilling.itemType(p, out);
        if (type == null) return false;
        if (!type.stackable) amount = Math.min(amount, p.getInventory().getFreeSlots());
        if (amount <= 0) { p.sendMessage("You don't have enough inventory space."); return false; }
        String why = refusal(p, item, amount);
        if (why != null) { p.sendMessage(why); return false; }
        Item[] produced;
        if (type.stackable) produced = new Item[]{new Item(out, amount)};
        else { produced = new Item[amount]; for (int i = 0; i < amount; i++) produced[i] = new Item(out); }
        long before = tokens(p);
        boolean bought = Native950CurrencyPouchCosts.exchange(p, new Item[]{new Item(TOKEN, price(item) * amount)}, produced,
            () -> tokens(p) == before && (v == null || current(p, v)), 0, null);
        if (!bought) { p.sendMessage("The tokens or backpack space are no longer available."); return false; }
        if (v != null) render(p, v);
        return true;
    }

    static void close(Player p) {
        View v = view(p);
        if (v == null) return;
        p.getTemporaryAttributtes().remove(VIEW); p.getTemporaryAttributtes().remove(INPUT);
        Native950InventionScreens.closeCentral(p, FACE);
    }
    static void tick(Player p) {
        View v = view(p);
        if (v != null && !current(p, v)) close(p);
    }

    // ------------------------------------------------------------------ omni-talisman

    static int shown(Player p) {
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        if (raw == null || raw.length != 5 || raw[0] != VERSION) return 0;
        return ByteBuffer.wrap(raw, 1, 4).getInt() & Native950RunecraftingHood.ALL_UNLOCKS;
    }
    static void store(Player p, int mask) {
        Native950FeatureState.put(p, TAG, ByteBuffer.allocate(5).put((byte) VERSION).putInt(mask).array());
    }
    static boolean complete(Player p) { return shown(p) == Native950RunecraftingHood.ALL_UNLOCKS; }

    /** Altars the player can show now: talismans and tiaras carried, or a fully fed wicked hood. */
    static int showable(Player p) {
        int bits = 0;
        for (Native950RunecraftingTravel.Gateway g : Native950RunecraftingTravel.Gateway.values())
            if (p.getInventory().containsItem(g.talisman, 1) || p.getInventory().containsItem(g.tiara, 1)) bits |= 1 << g.ordinal();
        if ((p.getInventory().containsItem(Native950RunecraftingTravel.WICKED_HOOD, 1) || Native950RunecraftingSkills15.wearing(p, com.rs.game.player.Equipment.SLOT_HAT, new int[]{Native950RunecraftingTravel.WICKED_HOOD}))
                && (Native950RunecraftingHood.unlocks(p) & Native950RunecraftingHood.ALL_UNLOCKS) == Native950RunecraftingHood.ALL_UNLOCKS)
            bits |= Native950RunecraftingHood.ALL_UNLOCKS;
        return bits;
    }

    /** "I have a talisman to show you." Records the new altars, pays the XP and hands over the omni-talisman when complete. */
    static String showTalismans(Player p) {
        int before = shown(p), fresh = showable(p) & ~before;
        // APPROX: the wiki transcript of this branch is missing ({{Transcript missing}}); these two lines are not retail text.
        if (fresh == 0) return "I've already studied that talisman. Show me one I haven't seen yet.";
        int after = before | fresh;
        double xp = Integer.bitCount(fresh) * OMNI_XP_TOTAL / Native950RunecraftingTravel.Gateway.values().length;
        if (after == Native950RunecraftingHood.ALL_UNLOCKS && !Native950Skilling.giveItem(p, OMNI, 1))
            return "You'll need a free space in your backpack for the omni-talisman.";
        store(p, after);
        p.getSkills().addXp(Skills.RUNECRAFTING, xp);
        return after == Native950RunecraftingHood.ALL_UNLOCKS
            ? "That's every talisman! Here is your omni-talisman. It will let you into any of the Runecrafting altars."
            : "Fascinating. Show me the rest of the talismans and I will create an omni-talisman for you.";
    }
    static boolean hasTalisman(Player p) { return showable(p) != 0; }
    static final int LOST_OMNI_PRICE = 50_000;

    static boolean ownsOmni(Player p) {
        return Native950RunecraftingSkills15.owns(p, new int[]{OMNI, Native950RunecraftingTravel.OMNI_TIARA, Native950RunecraftingTravel.OMNI_STAFF});
    }

    static boolean handlesNpc(NPC npc, int option) {
        return npc != null && npc.getId() == ELRISS && (option == 1 || option == 3) && Native950Runecrafting.verifiedNpc(ELRISS);
    }

    static boolean interact(Player p, NPC npc, int option) {
        if (p == null || !p.isNative950() || !handlesNpc(npc, option)) return false;
        if (option == 3) return open(p, npc);
        talk(p, npc);
        return true;
    }

    /** Transcript:Wizard Elriss: the greeting and its option list (conditional rows as the transcript gives them). */
    static void talk(Player p, NPC npc) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            final java.util.List<String> rows = new java.util.ArrayList<>();
            public void start() { stage = 0; sendNPCDialogue(ELRISS, NORMAL, "Welcome to the Runecrafting Guild."); }
            public void run(int face, int button) {
                switch (stage) {
                    case 0:
                        rows.clear(); rows.add("I have some tokens I'd like to cash in.");
                        if (hasTalisman(p) || complete(p)) rows.add("I have a talisman to show you.");
                        if (!ownsOmni(p)) rows.add("I've lost my omni-talisman.");
                        rows.add("What is this place?");
                        stage = 1; sendOptionsDialogue("Select an option", rows.toArray(new String[0])); return;
                    case 1: {
                        if (face != 1188) { end(); return; }
                        int row = button == OPTION_1 ? 0 : button == OPTION_2 ? 1 : button == OPTION_3 ? 2 : button == OPTION_4 ? 3 : -1;
                        String chosen = row >= 0 && row < rows.size() ? rows.get(row) : null;
                        if (chosen == null) { end(); return; }
                        if (chosen.startsWith("I have some tokens")) { end(); open(p, npc); return; }
                        if (chosen.startsWith("I have a talisman")) {
                            if (complete(p)) { stage = 10; sendNPCDialogue(ELRISS, NORMAL, "You've already shown me that you have all the talismans, which is why I've already given you an omni-talisman!"); return; }
                            stage = 99; sendNPCDialogue(ELRISS, NORMAL, showTalismans(p)); return;
                        }
                        if (chosen.startsWith("I've lost")) { stage = 20; sendNPCDialogue(ELRISS, NORMAL, "You lost the talisman? The talisman that some might say was the culmination of my life's work. The only one of its kind. My magnum opus. That talisman?"); return; }
                        stage = 99; sendNPCDialogue(ELRISS, NORMAL, "This is the Runecrafting Guild, as I said. After the secret of Runecrafting was re-discovered, I set up the guild as a place for the most advanced runecrafters to work together."); return;
                    }
                    case 10: stage = 99; sendPlayerDialogue(NORMAL, "Oh yeah."); return;
                    case 20: stage = 21; sendPlayerDialogue(NORMAL, "Yes."); return;
                    case 21: stage = 22; sendNPCDialogue(ELRISS, NORMAL, "I suppose I can make you a new one, but the materials need to be paid for. I suppose I could part with another one for 50,000 coins."); return;
                    case 22: stage = 23; sendOptionsDialogue("Select an option", "Pay the 50,000 coins.", "Not right now."); return;
                    case 23:
                        if (face != 1188) { end(); return; }
                        if (button == OPTION_1) {
                            if (!complete(p)) { stage = 99; sendNPCDialogue(ELRISS, NORMAL, "You'll need to show me every talisman before I can give you an omni-talisman."); return; } // APPROX
                            if (p.getInventory().getFreeSlots() < 1) { stage = 99; sendNPCDialogue(ELRISS, NORMAL, "You'll need a free space in your backpack."); return; } // APPROX
                            if (!Native950TravelPayment.pay(p, LOST_OMNI_PRICE, () -> p.isActive() && !p.hasFinished(), tx -> tx.add(OMNI, 1))) {
                                stage = 99; sendNPCDialogue(ELRISS, NORMAL, "Oh, well. If you change your mind I will be here."); return;
                            }
                            stage = 99; sendNPCDialogue(ELRISS, NORMAL, "Oh, well. Here's another one. Do try to be careful with it this time."); return;
                        }
                        stage = 99; sendNPCDialogue(ELRISS, NORMAL, "Oh, well. If you change your mind I will be here."); return;
                    default: end();
                }
            }
            public void finish() { }
        });
    }
}
