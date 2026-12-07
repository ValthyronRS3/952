package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.function.IntConsumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * BIG8P2 bankui: the one entry point the shared {@link Native950Interactions} calls for the pass-2 bank screens -
 * the deposit box ({@link Native950BankDepositBox}), the Bank PIN ({@link Native950BankPin}, {@link Native950BankPinUi})
 * and the bank quantity prompts that are not the bank's own Withdraw-X / Deposit-X (deposit box Deposit-X, using an
 * item with several copies on a bank, Withdraw-X to worn equipment or a beast of burden, Deposit-X from the beast of
 * burden column). Every hook line in the shared file is marked {@code // BIG8P2 bankui}.
 */
public final class Native950BankHooks {
    private Native950BankHooks() { }

    /** A close report arriving this soon after an open is the open settling, not the player's X (Native950PortUi). */
    static volatile long settleNanos = 800_000_000L;
    private static final Object BRIDGE = new Object(), PROMPT = new Object();

    /** What the session lends this class: its bank close, a bank re-opener bound to the current bank source, observers. */
    static final class Bridge {
        final Runnable closeBank, observeInventory; final Supplier<Runnable> reopener; final Predicate<String> observeEquipment;
        Bridge(Runnable closeBank, Supplier<Runnable> reopener, Runnable observeInventory, Predicate<String> observeEquipment) {
            this.closeBank = closeBank; this.reopener = reopener; this.observeInventory = observeInventory; this.observeEquipment = observeEquipment;
        }
    }

    public static void attach(Player p, Runnable closeBank, Supplier<Runnable> reopener, Runnable observeInventory, Predicate<String> observeEquipment) {
        if (p != null) p.getTemporaryAttributtes().put(BRIDGE, new Bridge(closeBank, reopener, observeInventory, observeEquipment));
    }
    static Bridge bridge(Player p) { Object o = p.getTemporaryAttributtes().get(BRIDGE); return o instanceof Bridge ? (Bridge) o : null; }
    static void observeInventory(Player p) { Bridge b = bridge(p); if (b != null) b.observeInventory.run(); else p.getInventory().refresh(); }
    static void observeEquipment(Player p) { Bridge b = bridge(p); if (b != null) b.observeEquipment.test("Deposited"); }

    // ------------------------------------------------------------------ Bank PIN gates

    /**
     * Called first thing when a bank is about to open (the 910 bank is already open server side). With a PIN that was not
     * entered this session, the bank is closed again and the keypad opens instead; the PIN re-opens the same bank.
     */
    public static boolean pinGate(Player p) {
        Native950BankDepositBox.close(p);
        cancelQuantity(p);
        if (!Native950BankPin.locked(p)) { announce(p); return false; }
        Bridge b = bridge(p);
        Runnable reopen = b == null ? null : b.reopener.get();
        if (b != null) b.closeBank.run();
        Native950BankPinUi.openEntry(p, Native950BankPinUi.Purpose.UNLOCK, reopen);
        return true;
    }

    /** Anything else the PIN protects (Load Last Preset from a banker or booth): run it now, or after the PIN. */
    public static boolean pinGateAction(Player p, Runnable then) {
        if (!Native950BankPin.locked(p)) return false;
        Native950BankPinUi.openEntry(p, Native950BankPinUi.Purpose.UNLOCK, then);
        return true;
    }

    /** The bank's PIN settings button (517:134): the bank closes, "Return to Bank" re-opens it. */
    static void openPinSettingsFromBank(Player p) {
        Bridge b = bridge(p);
        Runnable reopen = b == null ? null : b.reopener.get();
        if (b != null) b.closeBank.run();
        Native950BankPinUi.openSettings(p, true, reopen);
    }

    /** A banker's "I'd like to check my PIN settings." */
    public static void openPinSettings(Player p) { Native950BankPinUi.openSettings(p, false, null); }

    private static void announce(Player p) { String n = Native950BankPin.takeNotice(p); if (n != null) p.sendMessage(n); }

    // ------------------------------------------------------------------ deposit box objects

    public static boolean acceptsObject(WorldObject object, int option) { return Native950BankDepositBox.accepts(object, option); }
    public static void useObject(Player p, WorldObject object, int option) { Native950BankDepositBox.use(p, object, option); }

    static boolean objectPresent(WorldObject o) {
        if (o == null) return false;
        try {
            WorldObject live = World.getObjectWithId(new WorldTile(o.getX(), o.getY(), o.getPlane()), o.getId());
            return live != null;
        } catch (RuntimeException unavailable) { return false; }
    }

    // ------------------------------------------------------------------ use an item on a bank NPC

    private static final Object USE_ON_BANKER = new Object();
    static final class BankerUse { com.rs.game.npc.NPC npc; Item selected, before; int slot, itemId, ticks; }

    /**
     * Wiki "Bank": "Players may also 'use' an item on a bank booth, deposit box, or bank NPC to deposit the item
     * directly." Walks to the banker (across a counter); the deposit (with the several-copies prompt) happens on arrival.
     * False when the banker cannot be reached.
     */
    public static boolean itemOnBanker(Player p, com.rs.game.npc.NPC npc, int slot, int itemId) {
        p.getTemporaryAttributtes().remove(USE_ON_BANKER);
        Item selected = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (selected == null || selected.getId() != itemId || !Native950ItemState.supported(selected)) return false;
        Item before = Native950ItemState.copy(selected);
        int count = com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), p.getSize(),
                Native950NpcReach.strategy(npc), false);
        if (count < 0 || com.rs.game.route.RouteFinder.lastIsAlternative()) return false;
        int[] xs = com.rs.game.route.RouteFinder.getLastPathBufferX(), ys = com.rs.game.route.RouteFinder.getLastPathBufferY();
        for (int step = count - 1; step >= 0; step--) {
            int remaining = 128 - p.getWalkSteps().size();
            if (remaining <= 0 || !p.addWalkSteps(xs[step], ys[step], remaining, true)) break;
        }
        BankerUse use = new BankerUse();
        use.npc = npc; use.slot = slot; use.itemId = itemId; use.selected = selected; use.before = before;
        p.getTemporaryAttributtes().put(USE_ON_BANKER, use);
        if (count == 0) bankerArrival(p);
        return true;
    }

    private static void bankerArrival(Player p) {
        Object o = p.getTemporaryAttributtes().get(USE_ON_BANKER);
        if (!(o instanceof BankerUse)) return;
        BankerUse use = (BankerUse) o;
        if (p.hasWalkSteps() || p.getNextWalkDirection() != -1) { if (++use.ticks > 100) p.getTemporaryAttributtes().remove(USE_ON_BANKER); return; }
        p.getTemporaryAttributtes().remove(USE_ON_BANKER);
        com.rs.game.npc.NPC npc = use.npc;
        if (npc == null || npc.hasFinished() || npc.isDead() || World.getNPCs().get(npc.getIndex()) != npc || !Native950NpcReach.canInteract(p, npc)) return;
        com.rs.game.item.Item selected = p.getInventory().getItem(use.slot);
        if (!sameSelection(selected, use.selected, use.before)) { p.sendMessage("The selected item has changed."); return; }
        if (!p.getControlerManager().processItemOnNPC(npc, selected)) return;
        if (!sameSelection(p.getInventory().getItem(use.slot), use.selected, use.before)
                || npc.hasFinished() || npc.isDead() || World.getNPCs().get(npc.getIndex()) != npc
                || !Native950NpcReach.canInteract(p, npc)) { p.sendMessage("The selected item or banker has changed."); return; }
        npc.faceEntity(p); p.faceEntity(npc);
        Native950BankExtras.depositUsed(p, use.slot, use.itemId);
        observeInventory(p);
    }

    /** Deferred deposits own the original item instance and its captured quantity and metadata. */
    static boolean sameSelection(Item current, Item selected, Item before) {
        if (current == null || current != selected) return false;
        try { return Native950ItemState.same(current, before); }
        catch (IllegalArgumentException | ClassCastException invalid) { return false; }
    }

    // ------------------------------------------------------------------ input

    public static boolean button(Player p, Native950Actions.InterfaceAction a) {
        if (p == null || a == null) return false;
        int iface = a.interfaceId();
        if (iface == Native950BankDepositBox.INTERFACE) return Native950BankDepositBox.handle(p, a);
        if (iface == Native950BankPinUi.ENTRY || iface == Native950BankPinUi.KEYPAD || iface == Native950BankPinUi.SETTINGS)
            return Native950BankPinUi.button(p, a);
        return false;
    }

    public static boolean dialogue(Player p, Native950Actions.DialogueClickAction a) {
        return p != null && a != null && Native950BankPinUi.pause(p, a);
    }

    /** The client closed its modal: the deposit box or a PIN screen. */
    public static boolean closeModal(Player p) {
        if (p == null) return false;
        boolean mine = Native950BankDepositBox.closeModal(p);
        mine |= Native950BankPinUi.closeModal(p);
        return mine;
    }

    /** Closes whichever pass-2 screen is open before another one opens in the same central slot. */
    static void closeOwnedModals(Player p) {
        Native950BankDepositBox.close(p);
        Native950BankPinUi.close(p);
    }

    public static void tick(Player p) {
        if (p == null) return;
        Native950BankDepositBox.tick(p);
        Native950BankPinUi.tick(p);
        Native950BankPin.heartbeat(p);
        bankerArrival(p);
        Prompt q = prompt(p);
        if (q != null && (!p.isActive() || p.getPlane() != q.at.getPlane() || p.getX() != q.at.getX() || p.getY() != q.at.getY())) cancelQuantity(p);
    }

    // ------------------------------------------------------------------ quantity prompts

    enum Kind { DEPOSIT_BOX, USED_ON_BANK, BANK_DESTINATION, FAMILIAR_COLUMN, FAMILIAR_AUTOFIRE /* SKILLS11P2 summoning: autofire seconds */, FARMING_COMPOST, FARMING_BIN, LODESTONE_CHARGES }
    static final class Prompt { Kind kind; IntConsumer then; WorldTile at; }
    static Prompt prompt(Player p) { Object o = p.getTemporaryAttributtes().get(PROMPT); return o instanceof Prompt ? (Prompt) o : null; }
    public static boolean inputActive(Player p) { return p != null && prompt(p) != null; }

    /** The native count prompt (1418/1469, script 17396), answered by {@link #count}. */
    static void prompt(Player p, Kind kind, String question, IntConsumer then) {
        cancelQuantity(p);
        Prompt q = new Prompt();
        q.kind = kind; q.then = then; q.at = new WorldTile(p);
        p.getTemporaryAttributtes().put(PROMPT, q);
        Native950QuantityInput.verify();
        send(p, Native950Packets.openSub(1477, 750, 1418, true));
        send(p, Native950Packets.openSub(1418, 2, 1469, true));
        send(p, Native950Packets.hideInterface(1477, 748, false));
        send(p, Native950Packets.runClientScript(17396, question));
    }

    public static boolean count(Player p, Native950Actions.CountDialogueAction a) {
        Prompt q = p == null ? null : prompt(p);
        if (q == null) return false;
        p.getTemporaryAttributtes().remove(PROMPT);
        closePrompt(p);
        long value = a.count();
        if (value < 0 || value == 0 && q.kind != Kind.FARMING_COMPOST) return true;
        int amount = (int) Math.min(value, Integer.MAX_VALUE);
        if (p.getPlane() != q.at.getPlane() || p.getX() != q.at.getX() || p.getY() != q.at.getY()) return true;
        // The documented compost conversation answers zero with "Suit yourself."
        // Bank transfers and every other quantity owner retain their positive-only rule.
        q.then.accept(amount);
        observeInventory(p);
        return true;
    }

    /** Escape on the prompt. */
    public static boolean cancelInput(Player p) {
        if (p == null || prompt(p) == null) return false;
        cancelQuantity(p);
        return true;
    }

    static void cancelQuantity(Player p) {
        if (p.getTemporaryAttributtes().remove(PROMPT) != null) closePrompt(p);
    }
    static void cancelQuantityFor(Player p, Kind kind) { Prompt q = prompt(p); if (q != null && q.kind == kind) cancelQuantity(p); }

    private static void closePrompt(Player p) {
        if (p.getRealChannel() == null) return;
        for (Native950Packets.Packet packet : new Native950QuantityInput().cancelPackets()) send(p, packet);
    }

    /** "This value ... is automatically set when Deposit-X or Withdraw-X is used" (wiki "Bank"). */
    static void rememberX(Player p, int amount) {
        com.rs.game.player.Bank bank = p.getBank();
        bank.restoreNativePreferences(bank.getWithdrawNotes(), amount, bank.getNativeDefaultInteractionAmount());
    }

    static void send(Player p, Native950Packets.Packet packet) { if (p.getRealChannel() != null) p.getRealChannel().write(packet); }
}
