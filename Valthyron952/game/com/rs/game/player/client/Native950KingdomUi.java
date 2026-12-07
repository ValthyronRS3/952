package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;

import java.util.Random;

/**
 * NPCSPAWNS3 kingdom: Advisor Ghrim's Managing Miscellania options and the retail kingdom screen.
 *
 * <p><b>NPC</b>: the cache's Ghrim wrapper 1375 (varp 2236) shows 3119 ("Talk to") before the regency and 3120 ("Talk to",
 * "Collect", "Manage") at 100 and above, i.e. once Throne of Miscellania is complete. The quest is not native, so under the
 * standing rule it counts complete and the world table places 3120 (the wiki infobox's "Managing Miscellania" version).</p>
 *
 * <p><b>Interface 391</b> "Kingdom of Miscellania" (950 cache; component texts read from the raw records): Add/Remove per
 * resource - Mining 54/55, Herbs 68/69, Wood 81/82, Fishing 94/95, Hardwood 125/126, Farm 145/146; "Cooked or raw fish?" 123,
 * "Mahogany, Teak or both?" 137/139/141, "Herbs or Flax?" 158/160, Deposit 181, Withdraw 187, Close 167 (script 29). Client
 * script 1395 draws it from varbits 10057 (approval, 0-127), 10059 (coffers), 10060 (cooked), 10067 wood, 10068 herbs,
 * 10069 fishing, 10070 mining, 10085 hardwood, 10086 farm, 10087 hardwood type (0 mahogany, 1 teak, 2 both), 10088 flax,
 * varp 2242 (idle subjects) and varbit 12425 (Royal Trouble progress; 30+ unlocks hardwood/farm, 15 subjects and the
 * 7,500,000 coffer in scripts 1395/5770/1117). Script 1117 (Deposit/Withdraw) opens the screen's own number panel; its
 * answer is taken as a count reply while a request is pending.</p>
 */
public final class Native950KingdomUi {
    private Native950KingdomUi() { }

    public static final int GHRIM = 3120, GHRIM_BEFORE = 3119;
    public static final int IFACE = 391, ROOT = 1477, HOST = 736, WRAPPER = 733;
    public static final int CLOSE = 167, DEPOSIT = 181, WITHDRAW = 187, COOKED = 123, MAHOGANY = 137, TEAK = 139, BOTH = 141,
            HERBS = 158, FLAX = 160;
    /** {add, remove} components by Native950Kingdom category. */
    public static final int[][] ARROWS = {{54, 55}, {81, 82}, {68, 69}, {94, 95}, {125, 126}, {145, 146}};
    public static final int VB_APPROVAL = 10057, VB_COFFERS = 10059, VB_COOKED = 10060, VB_HARDWOOD_TYPE = 10087, VB_FLAX = 10088,
            VB_ROYAL = 12425, VARP_IDLE = 2242, ROYAL_DONE = 30;
    /** Worker varbits by category: mining 10070, wood 10067, herbs 10068, fishing 10069, hardwood 10085, farm 10086. */
    public static final int[] VB_WORKERS = {10070, 10067, 10068, 10069, 10085, 10086};
    static final int PROMPT_FRAME_HOST = 750, PROMPT_FRAME = 1418, PROMPT_HOST = 2, PROMPT = 1469, PROMPT_SCRIPT = 17396;

    private static final Object VIEW = new Object(), PENDING = new Object();
    static Random random = new Random();

    static final class View { WorldTile anchor; long openedAt; }
    static final class Pending { final boolean deposit; final long at; Pending(boolean d) { deposit = d; at = System.nanoTime(); } }

    static void send(Player p, Native950Packets.Packet packet) { if (p != null && p.getRealChannel() != null) p.getRealChannel().write(packet); }
    static View view(Player p) { Object o = p.getTemporaryAttributtes().get(VIEW); return o instanceof View ? (View) o : null; }
    public static boolean isOpen(Player p) { return p != null && view(p) != null && p.getInterfaceManager().getInterfaceParentId(IFACE) == (ROOT << 16 | HOST); }

    // ------------------------------------------------------------------ NPC
    public static boolean handlesNpc(NPC npc, int option) {
        if (npc == null || npc.getId() != GHRIM || option < 1 || option > 5) return false;
        String label = npc.getNative950MenuOption(option);
        return "Talk to".equals(label) || "Collect".equals(label) || "Manage".equals(label);
    }

    public static void interactNpc(Player p, NPC npc, int option) {
        if (!handlesNpc(npc, option) || p == null) return;
        String label = npc.getNative950MenuOption(option);
        if (!Native950Kingdom.throne(p)) { p.sendMessage("Advisor Ghrim: Only the regent may manage the kingdom."); return; }
        if ("Manage".equals(label)) { open(p, npc); return; }
        p.getDialogueManager().startDialogue(new GhrimDialogue(npc, "Collect".equals(label), false));
    }

    /** Lunar NPC Contact: "they can only ask about their approval rating and collect resources". */
    public static void contact(Player p) {
        if (!Native950Kingdom.throne(p)) { p.sendMessage("Advisor Ghrim: I only advise the regent of Miscellania."); return; }
        p.getDialogueManager().startDialogue(new GhrimDialogue(null, false, true));
    }

    static String report(Player p) {
        Native950Kingdom.State s = Native950Kingdom.state(p);
        if (s == null) return "Only the regent may ask that.";
        Native950Kingdom.save(p, s);
        boolean royal = Native950Kingdom.royal(p);
        String full = Native950Kingdom.storeroomsFull(s, royal)
                ? " The storerooms are full, your Highness. You should collect what we've gathered for you." : "";
        return "Your approval rating is " + s.percent() + "%. The coffers hold " + Native950Coins.exact(s.coffers) + " coins, and "
                + s.assigned() + " of your " + Native950Kingdom.subjects(royal) + " subjects are at work." + full;
    }

    static final class GhrimDialogue extends Dialogue {
        final NPC npc; final boolean collectOnly, remote; int stage;
        GhrimDialogue(NPC npc, boolean collectOnly, boolean remote) { this.npc = npc; this.collectOnly = collectOnly; this.remote = remote; }
        @Override public void start() {
            if (collectOnly) { confirmCollect(); return; }
            menu();
        }
        void menu() {
            stage = 0;
            if (remote) sendOptionsDialogue("Advisor Ghrim", "How is my kingdom doing?", "Collect the resources.", "Nothing, thank you.");
            else sendOptionsDialogue("Advisor Ghrim", "How is my kingdom doing?", "Collect the resources.", "Manage the kingdom.",
                    "Deposit coins into the coffers.", "Withdraw coins from the coffers.");
        }
        void confirmCollect() {
            stage = 1;
            sendOptionsDialogue("Collect your subjects' resources? They go straight to your bank.", "Yes, collect them.", "No.");
        }
        void say(String text) { stage = 2; sendNPCDialogue(GHRIM, QUESTIONS, text); }
        @Override public void run(int face, int component) {
            if (stage == 2) { end(); return; }
            int choice = Native950MagicBooks.optionIndex(face, component);
            if (choice < 0) return;
            if (stage == 1) {
                if (choice == 0) say(Native950Kingdom.collect(player, random)); else end();
                return;
            }
            if (choice == 0) { say(report(player)); return; }
            if (choice == 1) { confirmCollect(); return; }
            if (remote) { end(); return; }
            end();
            if (choice == 2) open(player, npc);
            else if (choice == 3) prompt(player, true);
            else if (choice == 4) prompt(player, false);
        }
        @Override public void finish() { }
    }

    // ------------------------------------------------------------------ interface
    public static void open(Player p, NPC npc) {
        Native950Kingdom.State s = Native950Kingdom.state(p);
        if (s == null) return;
        Native950Kingdom.save(p, s);
        View v = view(p);
        if (v == null) { v = new View(); p.getTemporaryAttributtes().put(VIEW, v); }
        v.anchor = new WorldTile(p); v.openedAt = System.nanoTime();
        publish(p, s);
        if (p.getInterfaceManager().getInterfaceParentId(IFACE) != (ROOT << 16 | HOST)) {
            send(p, Native950Packets.openSub(ROOT, HOST, IFACE, false));
            p.getInterfaceManager().registerNativeOpen(IFACE, ROOT, HOST);
            send(p, Native950Packets.hideInterface(ROOT, WRAPPER, false));
            for (int c : buttons()) send(p, Native950Packets.interfaceEvents(IFACE, c, -1, -1, 2));
        }
    }
    static int[] buttons() {
        int[] out = new int[ARROWS.length * 2 + 9];
        int i = 0;
        for (int[] a : ARROWS) { out[i++] = a[0]; out[i++] = a[1]; }
        for (int c : new int[]{COOKED, MAHOGANY, TEAK, BOTH, HERBS, FLAX, DEPOSIT, WITHDRAW, CLOSE}) out[i++] = c;
        return out;
    }

    /** The kingdom varbits the screen's scripts read. */
    static void publish(Player p, Native950Kingdom.State s) {
        boolean royal = Native950Kingdom.royal(p);
        if (royal) send(p, Native950Packets.varbitSmall(VB_ROYAL, ROYAL_DONE));
        send(p, Native950Packets.varbitSmall(VB_APPROVAL, s.approval));
        send(p, Native950Packets.varbitLarge(VB_COFFERS, s.coffers));
        send(p, Native950Packets.varbitSmall(VB_COOKED, s.cooked ? 1 : 0));
        send(p, Native950Packets.varbitSmall(VB_FLAX, s.flax ? 1 : 0));
        send(p, Native950Packets.varbitSmall(VB_HARDWOOD_TYPE, s.hardwood));
        for (int c = 0; c < Native950Kingdom.CATEGORIES; c++) send(p, Native950Packets.varbitSmall(VB_WORKERS[c], s.workers[c]));
        send(p, Native950Packets.varp(VARP_IDLE, Native950Kingdom.subjects(royal) - s.assigned()));
    }

    public static void close(Player p) {
        if (p == null || view(p) == null) return;
        p.getTemporaryAttributtes().remove(VIEW);
        p.getTemporaryAttributtes().remove(PENDING);
        if (p.getInterfaceManager().getInterfaceParentId(IFACE) == (ROOT << 16 | HOST)) {
            send(p, Native950Packets.closeSub(ROOT, HOST));
            p.getInterfaceManager().unregisterNativeOpen(IFACE);
            send(p, Native950Packets.hideInterface(ROOT, WRAPPER, true));
        }
    }

    /** The client's X (script 29); an open settling within 0.8 s is not the player's close. */
    public static boolean closeModal(Player p) {
        View v = p == null ? null : view(p);
        if (v == null) return false;
        if (System.nanoTime() - v.openedAt < 800_000_000L && isOpen(p)) return true;
        close(p);
        return true;
    }

    /** One click on the kingdom screen. */
    public static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        if (a == null || a.interfaceId() != IFACE) return false;
        View v = view(p);
        if (v == null || !isOpen(p)) return true;
        if (!p.withinDistance(v.anchor, 8)) { close(p); return true; }
        String message = click(p, a.componentId());
        if (message != null) p.sendMessage(message);
        return true;
    }

    /** Applies one screen button; returns a message for the player or null. Package-visible for the acceptance. */
    static String click(Player p, int component) {
        if (component == CLOSE) { close(p); return null; }
        Native950Kingdom.State s = Native950Kingdom.state(p);
        if (s == null) return null;
        boolean royal = Native950Kingdom.royal(p);
        String refusal = null;
        boolean changed = true;
        if (component == COOKED) s.cooked = !s.cooked;
        else if (component == HERBS) s.flax = false;
        else if (component == FLAX) s.flax = true;
        else if (component == MAHOGANY || component == TEAK || component == BOTH) {
            if (!royal) { refusal = "To access this resource you must complete the Royal Trouble quest."; changed = false; }
            else s.hardwood = component == MAHOGANY ? Native950Kingdom.MAHOGANY : component == TEAK ? Native950Kingdom.TEAK : Native950Kingdom.BOTH;
        } else if (component == DEPOSIT || component == WITHDRAW) {
            p.getTemporaryAttributtes().put(PENDING, new Pending(component == DEPOSIT));
            changed = false;
        } else {
            changed = false;
            for (int c = 0; c < ARROWS.length; c++) {
                if (component != ARROWS[c][0] && component != ARROWS[c][1]) continue;
                refusal = Native950Kingdom.assign(s, royal, c, component == ARROWS[c][0] ? 1 : -1);
                changed = refusal == null;
            }
        }
        if (changed) { Native950Kingdom.save(p, s); publish(p, s); }
        return refusal;
    }

    // ------------------------------------------------------------------ amounts
    /** Ghrim's dialogue path: the standard 950 quantity prompt (the same frame the charge pack uses). */
    static void prompt(Player p, boolean deposit) {
        Native950QuantityInput.verify();
        p.getTemporaryAttributtes().put(PENDING, new Pending(deposit));
        send(p, Native950Packets.openSub(ROOT, PROMPT_FRAME_HOST, PROMPT_FRAME, true));
        send(p, Native950Packets.openSub(PROMPT_FRAME, PROMPT_HOST, PROMPT, true));
        send(p, Native950Packets.hideInterface(ROOT, 748, false));
        Native950Kingdom.State s = Native950Kingdom.state(p);
        int max = Native950Kingdom.cofferMax(Native950Kingdom.royal(p));
        send(p, Native950Packets.runClientScript(PROMPT_SCRIPT, (deposit ? "Specify the value to deposit" : "Specify the value to withdraw")
                + " (current coffer: " + Native950Coins.exact(s == null ? 0 : s.coffers) + " / " + Native950Coins.exact(max) + "):"));
    }

    /** A count reply while a deposit or withdrawal is pending. */
    public static boolean quantity(Player p, Native950Actions.CountDialogueAction action) {
        Object o = p == null ? null : p.getTemporaryAttributtes().remove(PENDING);
        if (!(o instanceof Pending)) return false;
        for (Native950Packets.Packet packet : new Native950QuantityInput().cancelPackets()) send(p, packet);
        String message = amount(p, ((Pending) o).deposit, action.count());
        if (message != null) p.sendMessage(message);
        return true;
    }

    static String amount(Player p, boolean deposit, long count) {
        if (count <= 0) return null;
        Native950Kingdom.State s = Native950Kingdom.state(p);
        if (s == null) return null;
        String message;
        if (deposit) {
            int max = Native950Kingdom.cofferMax(Native950Kingdom.royal(p));
            if (s.coffers >= max) return "The coffers are full: they hold at most " + Native950Coins.exact(max) + " coins.";
            int moved = Native950Kingdom.deposit(p, s, count);
            message = moved <= 0 ? "You don't have any coins to deposit." : "You deposit " + Native950Coins.exact(moved) + " coins into the coffers.";
        } else {
            int moved = Native950Kingdom.withdraw(p, s, count);
            message = moved <= 0 ? (s.coffers <= 0 ? "The coffers are empty." : "Your money pouch cannot hold any more coins.")
                    : "You withdraw " + Native950Coins.exact(moved) + " coins from the coffers.";
        }
        Native950Kingdom.save(p, s);
        if (isOpen(p)) publish(p, s);
        return message;
    }
}
