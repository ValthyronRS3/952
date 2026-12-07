package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * The G.A.G. gardeners (Farming update history, 18 July 2022: "Farmers now have Pay as their left-click option").
 *
 * <p>SKILLS15 (4 Oct 2026): the conversations follow the gardeners' wiki transcripts ([[Transcript:Elstan]],
 * [[Transcript:Garth]], [[Transcript:Heskel]], [[Transcript:Group of Advanced Gardeners]]). The 950 cache gives the
 * allotment gardeners "Pay (North-West)" / "Pay (South-East)" (Elstan, Lyra) or "Pay (North)" / "Pay (South)" (Dantaera,
 * Kragen) and every other gardener a single "Pay"; each pays for exactly that patch, with the "Pay [number] [items]?"
 * confirmation and its "Yes, and don't ask again." A fully grown, checked tree is chopped down for 200 coins
 * ([[Farming#Trees]]). "Talk to" offers the crop protection, Farming advice, the A Fairy Tale III weeding service ("Can you
 * keep my farming patches weeded please?", [[Weeds]] "No weeds option"), the shop and goodbye. The weeding service and the
 * two "don't ask again" choices are saved in feature tag {@link #TAG}.
 */
public final class Native950FarmingGardeners {
    static final int RADIUS = 12, CLEAR_TREE_COINS = 200;
    /** SKILLS15 farming feature tag: {version 1, flags} - bit 0 patches kept weeded, bit 1 no payment confirmation, bit 2 no tree-removal confirmation. */
    static final int TAG = 350, WEEDED = 1, NO_PAY_CONFIRM = 2, NO_CHOP_CONFIRM = 4;
    static final String FAIRY_TALE_III = "A Fairy Tale III - Battle at Ork's Rift";
    /** Every G.A.G. gardener and tree/fruit-tree farmer id in the 950 cache (dumps/npcs.txt names; all carry Pay and Talk to). */
    static final int[] GARDENERS = {2323, 2324, 2325, 2326, 2327, 2330, 2331, 2332, 2333, 2334, 2335, 2336, 2337, 2338, 2339,
            2340, 2341, 2342, 2343, 2344, 4560, 8041, 20107};
    static IntUnaryOperator adviceRolls = bound -> ThreadLocalRandom.current().nextInt(bound);

    private Native950FarmingGardeners() { }

    static boolean isGardener(NPC n) {
        if (n == null) return false;
        for (int id : GARDENERS) if (n.getId() == id) return true;
        return false;
    }

    public static boolean handles(NPC n, int option) {
        if (!isGardener(n)) return false;
        String label = n.getNative950MenuOption(option);
        return label != null && (label.equals("Pay") || label.startsWith("Pay (") || label.equals("Talk to"));
    }

    static boolean ready(Player p, NPC n) {
        return p != null && p.isNative950() && p.isActive() && !p.hasFinished() && !p.isDead() && !p.isLocked()
                && p.getNextWorldTile() == null && !p.hasWalkSteps() && isGardener(n) && !n.hasFinished() && World.containsNPC(n)
                && p.getPlane() == n.getPlane() && p.withinDistance(n, 3)
                && RouteFinder.findRoute(0, p.getX(), p.getY(), p.getPlane(), p.getSize(), new EntityStrategy(n), false) == 0
                && !RouteFinder.lastIsAlternative();
    }

    /** The Farming patch objects placed within {@link #RADIUS} tiles of the gardener. */
    static List<WorldObject> patches(NPC n) {
        List<WorldObject> out = new ArrayList<>();
        for (int rx = (n.getX() - RADIUS) >> 6; rx <= (n.getX() + RADIUS) >> 6; rx++)
            for (int ry = (n.getY() - RADIUS) >> 6; ry <= (n.getY() + RADIUS) >> 6; ry++) {
                int region = (rx << 8) | ry;
                World.getRegion(region, true);
                for (WorldObject o : World.getRegion(region).getAllObjects())
                    if (o != null && o.getPlane() == n.getPlane() && Math.abs(o.getX() - n.getX()) <= RADIUS && Math.abs(o.getY() - n.getY()) <= RADIUS
                            && Native950Farming.isPatch(o) && !contains(out, o.getId())) out.add(o);
            }
        return out;
    }

    private static boolean contains(List<WorldObject> list, int id) {
        for (WorldObject o : list) if (o.getId() == id) return true;
        return false;
    }

    /** The patch a gardener's Pay option names: the protected-family patch nearest to him, or the allotment in that direction. */
    static WorldObject patch(NPC n, String direction) {
        WorldObject best = null; long bestScore = Long.MIN_VALUE;
        for (WorldObject o : patches(n)) {
            int family = Native950Farming.family(o.getId());
            if (!Native950FarmingPatches.gardenerProtects(family)) continue;
            if (direction != null && family != Native950FarmingPatches.ALLOTMENT) continue;
            long score;
            if (direction == null) score = -((long) (o.getX() - n.getX()) * (o.getX() - n.getX()) + (long) (o.getY() - n.getY()) * (o.getY() - n.getY()));
            else if (direction.equals("North-West")) score = o.getY() - o.getX();
            else if (direction.equals("South-East")) score = o.getX() - o.getY();
            else if (direction.equals("North")) score = o.getY();
            else if (direction.equals("South")) score = -o.getY();
            else continue;
            if (best == null || score > bestScore) { best = o; bestScore = score; }
        }
        return best;
    }

    static String direction(String label) {
        if (label == null || !label.startsWith("Pay (") || !label.endsWith(")")) return null;
        return label.substring(5, label.length() - 1);
    }

    // ------------------------------------------------------------------ saved choices

    static int flags(Player p) {
        byte[] b = Native950FeatureState.stored(p).get(TAG);
        return b != null && b.length == 2 && b[0] == 1 ? b[1] & 7 : 0;
    }
    static void setFlag(Player p, int bit, boolean on) {
        int next = on ? flags(p) | bit : flags(p) & ~bit;
        Native950FeatureState.put(p, TAG, new byte[]{1, (byte) next});
    }
    /** [[Weeds]] "No weeds option": patches stay weeded once asked, after A Fairy Tale III (not native: the quest gate stays open). */
    static boolean weedFree(Player p) { return p != null && (flags(p) & WEEDED) != 0 && fairyTaleIII(p); }
    static boolean fairyTaleIII(Player p) { return Native950HousingPortals.questRefusal(p, FAIRY_TALE_III) == null; }

    // ------------------------------------------------------------------ text

    static String sir(Player p) { return p.getAppearence().isMale() ? "sir" : "madam"; }
    static String price(Player p, Native950Farming.Crop c) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < c.payItems.length; i++) {
            if (i > 0) s.append(i == c.payItems.length - 1 ? " and " : ", ");
            s.append(Native950FarmingBoosts.payment(p, c.payAmounts[i])).append(' ').append(Native950Production.name(c.payItems[i]).toLowerCase(Locale.ROOT));
        }
        return s.toString();
    }
    /** [[Transcript:Group of Advanced Gardeners]] "Can you give me any Farming advice?" - one of the 17 lines at random. */
    static String advice(Player p) {
        String smith = p.getAppearence().isMale() ? "craftsman" : "craftswoman";
        String[] lines = {
            "Applying compost to a patch will not only reduce the chance that your crops will get diseased, but you will also grow more crops to harvest.",
            "Bittercap mushrooms can only be grown in a special patch in Morytania, near the Mort Myre swamp. There the ground is especially dank and suited to growing poisonous fungi.",
            "Don't just throw away your weeds after you've raked a patch - put them in a compost bin and make some compost.",
            "Hops are good for brewing ales. I believe there's a brewery up in Keldagrim somewhere, and I've heard rumours that a place called Phasmatys used to be good for that type of thing. 'Fore they all died, of course.",
            "If you want to grow fruit trees you could try a few places: Catherby and Brimhaven have a couple of fruit tree patches, and I hear that the gnomes are big on that sort of thing.",
            "If you want to make your own sacks and baskets you'll need to use the loom that's near the Farming shop in Falador. If you're a good enough " + smith + ", that is.",
            "Supercompost is far better than normal compost, but more expensive to make. You need to rot the right type of item; show me an item, and I'll tell you if it's super-compostable or not.",
            "The only way to cure a bush or tree of disease is to prune away the diseased leaves with a pair of secateurs. For all other crops I would just apply some plant-cure.",
            "There are four main Farming areas - Elstan looks after an area south of Falador, Dantaera has one to the north of Catherby, Kragen has one near Ardougne, and Lyra looks after a place in north Morytania.",
            "There is a special patch for growing nightshade - I believe it's somewhere near Draynor Manor, where the ground is a tad 'unblessed'.",
            "Tree seeds must be grown in a plantpot of soil into a sapling, and then transferred to a tree patch to continue growing to adulthood.",
            "Vegetables, hops and flowers are far more likely to grow healthily if you water them periodically.",
            "You can buy all the farming tools from farming shops, which can be found close to the allotments.",
            "You can fill plantpots with soil from Farming patches, if you have a gardening trowel.",
            "You can put up to five tomatoes, strawberries, apples, bananas or oranges into a fruit basket, although you can't have a mix in the same basket.",
            "You can put up to ten potatoes, cabbages or onions in vegetable sacks, although you can't have a mix in the same sack.",
            "You don't have to buy all your plantpots you know, you can make them yourself on a pottery wheel. If you're a good enough " + smith + ", that is."};
        return lines[adviceRolls.applyAsInt(lines.length)];
    }

    // ------------------------------------------------------------------ routing

    public static void interact(Player p, NPC n, int option) {
        if (!handles(n, option) || !ready(p, n)) return;
        String label = n.getNative950MenuOption(option);
        if ("Talk to".equals(label)) p.getDialogueManager().startDialogue(new Talk(n));
        else {
            WorldObject o = patch(n, direction(label));
            if (o == null) { p.sendMessage("The gardener has nothing to look after for you here."); return; }
            p.getDialogueManager().startDialogue(new Pay(n, o));
        }
    }

    /** Patch state as the transcripts branch on it. */
    enum State { EMPTY, GROWN, GUARDED, GROWING, TREE_UNCHECKED, TREE_READY }
    static State state(Player p, WorldObject o) {
        Native950Farming.Plot a = Native950Farming.plot(p, o);
        Native950Farming.Crop c = Native950Farming.crop(a.seedId);
        if (c == null || a.dead()) return State.EMPTY;
        if (a.grown()) {
            if (c.type == Native950FarmingPatches.TREE) return a.checked() ? State.TREE_READY : State.TREE_UNCHECKED;
            return State.GROWN;
        }
        if (a.guarded()) return State.GUARDED;
        return State.GROWING;
    }

    /** Pays the patch's gardener: the items leave the backpack, the crop is protected. */
    static boolean protect(Player p, WorldObject o) {
        Native950Farming.Plot a = Native950Farming.plot(p, o);
        Native950Farming.Crop c = Native950Farming.crop(a.seedId);
        if (c == null || c.payItem == 0 || a.guarded() || a.grown() || a.dead()) return false;
        Item[] cost = Native950Farming.paymentFrom(p, c);
        if (cost == null || !Native950Skilling.exchange(p, cost, new Item[0])) return false;
        Native950Farming.setPlot(p, o, a.flag(Native950Farming.PROTECTED, true));
        return true;
    }
    static boolean chop(Player p, WorldObject o) { return Native950Farming.gardenerClearTree(p, o, CLEAR_TREE_COINS); }
    static boolean affords(Player p, int coins) { return p.getInventory().getNumberOf(Native950Farming.COINS) >= coins || Native950MoneyPouch.total(p) >= coins; }

    /** The Pay option ([[Transcript:Elstan]] "Pay (North-West) or Pay (South-East)", [[Transcript:Heskel]] "Pay"). */
    static final class Pay extends Dialogue {
        final NPC npc; final WorldObject patch; WorldTile start; int page;
        Pay(NPC npc, WorldObject patch) { this.npc = npc; this.patch = patch; }
        @Override public void start() {
            start = new WorldTile(player);
            Native950Farming.Plot a = Native950Farming.plot(player, patch);
            Native950Farming.Crop c = Native950Farming.crop(a.seedId);
            switch (state(player, patch)) {
                case EMPTY: page = 9; sendNPCDialogue(npc.getId(), NORMAL, "You don't have anything planted in that patch. Plant something and I might agree to look after it for you."); return;
                case GROWN: page = 9; sendNPCDialogue(npc.getId(), NORMAL, "That patch is already fully grown. I don't know what you want me to do with it."); return;
                case TREE_UNCHECKED: page = 9; sendNPCDialogue(npc.getId(), NORMAL, "I think you should claim the XP from that patch before having it chopped down."); return;
                case TREE_READY:
                    if ((flags(player) & NO_CHOP_CONFIRM) != 0) { chopNow(); return; }
                    page = 5; sendOptionsDialogue("Pay 200 gp to have the tree chopped down?", "Yes, get rid of the tree.", "Yes, and don't ask again.", "No thanks."); return;
                case GUARDED: page = 3; sendNPCDialogue(npc.getId(), NORMAL, "I don't know what you're talking about - I'm already looking after that patch for you."); return;
                default:
                    if (c.payItem == 0 || Native950Farming.paymentFrom(player, c) == null) { page = 2; sendNPCDialogue(npc.getId(), NORMAL, "I want " + price(player, c) + " for that."); return; }
                    if ((flags(player) & NO_PAY_CONFIRM) != 0) { payNow(); return; }
                    page = 1; sendOptionsDialogue("Pay " + price(player, c) + "?", "Yes.", "Yes, and don't ask again.", "No.");
            }
        }
        boolean live() { return player.matches(start) && ready(player, npc); }
        void payNow() {
            if (!protect(player, patch)) { end(); return; }
            page = 9; sendNPCDialogue(npc.getId(), NORMAL, "That'll do nicely, " + sir(player) + ". Leave it with me - I'll make sure it grows for you.");
            player.sendMessage("The gardener is now looking after the patch for you.");
        }
        void chopNow() {
            if (!affords(player, CLEAR_TREE_COINS)) { page = 9; sendNPCDialogue(npc.getId(), NORMAL, "I'll want 200 gp for chopping down that tree."); player.sendMessage("<col=da3333>You can not afford that.</col>"); return; }
            end(); chop(player, patch);
        }
        @Override public void run(int face, int component) {
            if (!live()) { end(); return; }
            if (face == 1188) {
                int choice = (component - OPTION_1) / 5;
                if (component < OPTION_1 || (component - OPTION_1) % 5 != 0) return;
                if (page == 1) { if (choice == 2) { end(); return; } if (choice == 1) setFlag(player, NO_PAY_CONFIRM, true); payNow(); return; }
                if (page == 5) { if (choice == 2) { end(); return; } if (choice == 1) setFlag(player, NO_CHOP_CONFIRM, true); chopNow(); return; }
                end(); return;
            }
            if (page == 2) { page = 9; sendPlayerDialogue(NORMAL, "Thanks, maybe another time."); return; }
            if (page == 3) { page = 9; sendPlayerDialogue(NORMAL, "Oh sorry, I forgot."); return; }
            end();
        }
        @Override public void finish() { }
    }

    /** The Talk to conversation ([[Transcript:Elstan]], [[Transcript:Heskel]] "Talk to"). */
    static final class Talk extends Dialogue {
        static final int MENU = 0, WHICH = 1, OFFER = 2, DEAL = 3, BACK = 4, CHOP = 5, END = 9, AFTER_DEAL = 6, LACK = 7, NO_DEAL = 8, CHOP_PLAYER = 10, SELL = 11, FORGOT = 12;
        final NPC npc; WorldTile start; int page; WorldObject chosen; List<Runnable> menu = new ArrayList<>(); List<WorldObject> allotments = new ArrayList<>();
        Talk(NPC npc) { this.npc = npc; }
        @Override public void start() { start = new WorldTile(player); menu(); }
        boolean live() { return player.matches(start) && ready(player, npc); }
        boolean allotmentGardener() { for (int op = 1; op <= 5; op++) { String l = npc.getNative950MenuOption(op); if (l != null && l.startsWith("Pay (")) return true; } return false; }
        void menu() {
            page = MENU; menu.clear(); List<String> labels = new ArrayList<>();
            WorldObject own = allotmentGardener() ? null : patch(npc, null);
            if (own != null && state(player, own) == State.TREE_READY) { labels.add("Would you chop my tree down for me?"); menu.add(this::askChop); }
            else { labels.add("Would you look after my crops for me?"); menu.add(this::lookAfter); }
            labels.add("Can you give me any Farming advice?"); menu.add(() -> { page = BACK; sendPlayerDialogue(NORMAL, "Can you give me any farming advice?"); });
            if (fairyTaleIII(player)) {
                if (weedFree(player)) { labels.add("Can you stop weeding my farming patches please."); menu.add(() -> { page = 13; sendPlayerDialogue(NORMAL, "Can you stop weeding my farming patches please."); }); }
                else { labels.add("Can you keep my farming patches weeded please?"); menu.add(() -> { page = 14; sendPlayerDialogue(NORMAL, "Can you keep my farming patches weeded please?"); }); }
            }
            labels.add("Can you sell me something?"); menu.add(() -> { page = SELL; sendPlayerDialogue(NORMAL, "Can you sell me something?"); });
            labels.add("That's all, thanks."); menu.add(() -> { page = END; sendPlayerDialogue(NORMAL, "That's all, thanks."); });
            sendOptionsDialogue("Choose an option:", labels.toArray(new String[0]));
        }
        void lookAfter() {
            if (allotmentGardener()) {
                allotments.clear(); List<String> labels = new ArrayList<>();
                boolean diagonal = false;
                for (int op = 1; op <= 5; op++) { String l = npc.getNative950MenuOption(op); if (l != null && l.startsWith("Pay (")) { diagonal |= l.contains("-"); } }
                String[] dirs = diagonal ? new String[]{"North-West", "South-East"} : new String[]{"North", "South"};
                String[] names = diagonal ? new String[]{"The north-western allotment.", "The south-eastern allotment."} : new String[]{"The northern allotment.", "The southern allotment."};
                for (int i = 0; i < 2; i++) { WorldObject o = patch(npc, dirs[i]); if (o != null) { allotments.add(o); labels.add(names[i]); } }
                page = WHICH; chosen = null;
                sendPlayerDialogue(NORMAL, "Would you look after my crops for me?"); pendingOptions = labels.toArray(new String[0]); return;
            }
            chosen = patch(npc, null); page = OFFER; sendPlayerDialogue(NORMAL, "Would you look after my crops for me?");
        }
        String[] pendingOptions;
        void offer() {
            if (chosen == null) { end(); return; }
            Native950Farming.Plot a = Native950Farming.plot(player, chosen); Native950Farming.Crop c = Native950Farming.crop(a.seedId);
            switch (state(player, chosen)) {
                case EMPTY: page = END; sendNPCDialogue(npc.getId(), NORMAL, "You don't have anything planted in that patch. Plant something and I might agree to look after it for you."); return;
                case GROWN: case TREE_UNCHECKED: case TREE_READY: page = END; sendNPCDialogue(npc.getId(), NORMAL, "That patch is already fully grown! I don't know what you want me to do with it!"); return;
                case GUARDED: page = FORGOT; sendNPCDialogue(npc.getId(), NORMAL, "I don't know what you're talking about - I'm already looking after that patch for you."); return;
                default:
                    if (c.payItem == 0) { page = END; sendNPCDialogue(npc.getId(), NORMAL, "You don't have anything planted in that patch. Plant something and I might agree to look after it for you."); return; }
                    page = DEAL; sendNPCDialogue(npc.getId(), NORMAL, "If you like, but I want " + price(player, c) + " for that.");
            }
        }
        void askChop() { page = CHOP_PLAYER; sendPlayerDialogue(NORMAL, "Would you chop my tree down for me?"); }
        @Override public void run(int face, int component) {
            if (!live()) { end(); return; }
            if (face == 1188) {
                if (component < OPTION_1 || (component - OPTION_1) % 5 != 0) return;
                int choice = (component - OPTION_1) / 5;
                if (page == MENU) { if (choice < menu.size()) menu.get(choice).run(); else end(); return; }
                if (page == 20) { if (choice < allotments.size()) { chosen = allotments.get(choice); offer(); } else end(); return; }
                if (page == 21) { // Okay, it's a deal. / No, that's too much.
                    if (choice == 0) { page = AFTER_DEAL; sendPlayerDialogue(NORMAL, "Okay, it's a deal."); } else { page = NO_DEAL; sendPlayerDialogue(NORMAL, "No, that's too much."); }
                    return;
                }
                if (page == 22) { // 200 gp? I'll do it myself. / Okay, go ahead.
                    if (choice == 0) { page = END; sendPlayerDialogue(NORMAL, "200 gp? I'll do it myself."); return; }
                    WorldObject own = patch(npc, null);
                    if (!affords(player, CLEAR_TREE_COINS)) { page = END; sendPlayerDialogue(NORMAL, "I don't have 200 gp I'm afraid."); player.sendMessage("<col=da3333>You can not afford that.</col>"); return; }
                    if (own != null && state(player, own) == State.TREE_READY && chop(player, own)) { page = END; sendPlayerDialogue(NORMAL, "Okay, go ahead."); return; }
                    end(); return;
                }
                end(); return;
            }
            switch (page) {
                case WHICH: page = 23; sendNPCDialogue(npc.getId(), NORMAL, "I might. Which one were you thinking of?"); return;
                case 23: page = 20; sendOptionsDialogue("Select an Option", pendingOptions); return;
                case OFFER: offer(); return;
                case DEAL: {
                    Native950Farming.Plot a = Native950Farming.plot(player, chosen); Native950Farming.Crop c = Native950Farming.crop(a.seedId);
                    if (c == null || Native950Farming.paymentFrom(player, c) == null) { page = LACK; sendPlayerDialogue(NORMAL, "I'm afraid I don't have enough of those at the moment."); return; }
                    page = 21; sendOptionsDialogue("Select an Option", "Okay, it's a deal.", "No, that's too much."); return;
                }
                case AFTER_DEAL:
                    if (!protect(player, chosen)) { end(); return; }
                    page = END; sendNPCDialogue(npc.getId(), NORMAL, "That'll do nicely, " + Character.toUpperCase(sir(player).charAt(0)) + sir(player).substring(1) + ". Leave it with me - I'll make sure it grows for you."); return;
                case LACK: case NO_DEAL: page = END; sendNPCDialogue(npc.getId(), NORMAL, "Well, I'm not wasting my time for free."); return;
                case FORGOT: page = END; sendPlayerDialogue(NORMAL, "Oh sorry, I forgot."); return;
                case CHOP_PLAYER: page = 24; sendNPCDialogue(npc.getId(), NORMAL, "You look like you could chop it down yourself. I can chop the tree down for you if you like, but I'll want 200 gp to make it worth my while."); return;
                case 24: page = 22; sendOptionsDialogue("Select an Option", "200 gp? I'll do it myself.", "Okay, go ahead."); return;
                case BACK: page = 25; sendNPCDialogue(npc.getId(), NORMAL, advice(player)); return;
                case 25: menu(); return;
                case 13: setFlag(player, WEEDED, false); page = END; sendNPCDialogue(npc.getId(), NORMAL, "Sure, I'll stop weeding them now."); return;
                case 14: setFlag(player, WEEDED, true); Native950Farming.refresh(player); page = END;
                    sendNPCDialogue(npc.getId(), NORMAL, "That shouldn't be a problem, Martin said I should give you special attention for your help with the fairies! Be sure to clear your allotment though as I don't want to interupt their growth!"); return;
                case SELL: page = 26; sendNPCDialogue(npc.getId(), NORMAL, "That depends on whether I have it to sell. What is it that you're looking for?"); return;
                case 26: end(); if (Native950Shops.handles(npc, 5)) Native950Shops.interact(player, npc, 5); return;
                default: end();
            }
        }
        @Override public void finish() { }
    }
}
