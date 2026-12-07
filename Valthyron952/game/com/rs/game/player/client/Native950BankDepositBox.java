package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Locale;

/**
 * BIG8P2 bankui: the bank deposit box (RS3 wiki "Bank deposit box" and "Bank" section Bank deposit boxes, 28 Sep 2026).
 *
 * <p>"To use the deposit box, click the box to open the bank deposit box window, which is an interface that shows the
 * same items which were in their inventory ... Players can then deposit items by clicking on the item." "The bank
 * deposit box interface allows players to select individual items to deposit, or to deposit their entire inventory,
 * worn equipment, or beast of burden items." "they often also have a convenient right-click option to 'Deposit all'".
 * No Bank PIN is asked for.</p>
 *
 * <p>Client binding (950 cache): interface 11 "Bank of Gielinor - Deposit Box" (11:16 onLoad 8420). Its item grid is
 * the empty 325x183 layer 11:19, filled the way the 910 server did (Bank.sendBoxInterItems): script 150 with container
 * 93, 6 columns x 5 rows and the Deposit-1/5/10/All/X options; the four buttons are 11:5 "Deposit Carried Items",
 * 11:8 "Deposit Worn Items", 11:11 "Deposit Familiar's Items", 11:14 "Deposit Money Pouch"; 11:23 is the frame's Close.
 * Deposit box objects are the cache objects named "... deposit box" / "Deposit chest" whose menu reads
 * [Deposit, Deposit-All] (47 ids in the 950 cache; Deposit-All is the second option).</p>
 */
public final class Native950BankDepositBox {
    private Native950BankDepositBox() { }

    public static final int INTERFACE = 11, GRID = 19, CARRIED = 5, WORN = 8, FAMILIAR = 11, POUCH = 14, CLOSE = 23;
    static final int ROOT = 1477, CENTRAL = 736, CENTRAL_WRAP = 733, BACKPACK = 93, INV_INIT = 150;
    /** Ops 1-5 (Deposit-1/5/10/All/X) and 10 (Examine), as the native trade offer grid. */
    static final int GRID_EVENTS = 0x43e;
    private static final Object KEY = new Object();

    static final class View { WorldObject box; WorldTile at; long openedAt; }

    static View view(Player p) { Object o = p.getTemporaryAttributtes().get(KEY); return o instanceof View ? (View) o : null; }
    public static boolean isOpen(Player p) { return p != null && view(p) != null; }

    /** A deposit box's Deposit / Deposit-All (cache label), not another object that merely deposits something. */
    public static boolean accepts(WorldObject object, int option) {
        String label = label(object, option);
        if (label == null) return false;
        String l = label.toLowerCase(Locale.ROOT);
        if (!l.equals("deposit") && !l.equals("deposit-all") && !l.equals("deposit all")) return false;
        String name = name(object);
        return name.contains("deposit box") || name.equals("deposit chest");
    }

    static String label(WorldObject object, int option) {
        try {
            if (object == null || object.getDefinitions() == null) return null;
            String[] ops = object.getDefinitions().options;
            return ops == null || option < 1 || option > ops.length ? null : ops[option - 1];
        } catch (RuntimeException unavailable) { return null; }
    }
    static String name(WorldObject object) {
        try { String n = object.getDefinitions().name; return n == null ? "" : n.toLowerCase(Locale.ROOT); }
        catch (RuntimeException unavailable) { return ""; }
    }

    /** After the approach: Deposit opens the window, Deposit-All empties the backpack into the bank. */
    public static void use(Player p, WorldObject object, int option) {
        String label = label(object, option);
        if (label == null) return;
        if ("deposit".equalsIgnoreCase(label)) { open(p, object); return; }
        String refusal = depositCarried(p);
        if (refusal != null) p.sendMessage(refusal);
    }

    static void send(Player p, Native950Packets.Packet packet) { if (p.getRealChannel() != null) p.getRealChannel().write(packet); }

    /** Opens interface 11 for this box (public so another feature's deposit box - e.g. the Arc's Whale's Maw box - can use it). */
    public static void open(Player p, WorldObject box) {
        Native950BankHooks.closeOwnedModals(p);
        View v = new View();
        v.box = box; v.at = new WorldTile(p); v.openedAt = System.nanoTime();
        p.getTemporaryAttributtes().put(KEY, v);
        send(p, Native950Packets.openSub(ROOT, CENTRAL, INTERFACE, false));
        p.getInterfaceManager().registerNativeOpen(INTERFACE, ROOT, CENTRAL);
        send(p, Native950Packets.hideInterface(ROOT, CENTRAL_WRAP, false));
        send(p, Native950Packets.runClientScript(INV_INIT, (INTERFACE << 16) | GRID, BACKPACK, 6, 5, 0, -1,
                "Deposit-1", "Deposit-5", "Deposit-10", "Deposit-All", "Deposit-X", "", "", "", "", 0));
        send(p, Native950Packets.interfaceEvents(INTERFACE, GRID, 0, 27, GRID_EVENTS));
        for (int c : new int[]{CARRIED, WORN, FAMILIAR, POUCH, CLOSE}) send(p, Native950Packets.interfaceEvents(INTERFACE, c, -1, -1, 2));
        Native950BankHooks.observeInventory(p);
    }

    /** Closes the window (walking away, the Close button, another screen). */
    public static void close(Player p) {
        View v = view(p);
        if (v == null) return;
        p.getTemporaryAttributtes().remove(KEY);
        if (p.getInterfaceManager() != null && p.getInterfaceManager().getInterfaceParentId(INTERFACE) == ((ROOT << 16) | CENTRAL)) {
            send(p, Native950Packets.closeSub(ROOT, CENTRAL));
            p.getInterfaceManager().unregisterNativeOpen(INTERFACE);
            send(p, Native950Packets.hideInterface(ROOT, CENTRAL_WRAP, true));
        }
        Native950BankHooks.cancelQuantityFor(p, Native950BankHooks.Kind.DEPOSIT_BOX);
    }

    /** The client's close report; one arriving within 0.8 s of the open is the open settling (Native950PortUi). */
    static boolean closeModal(Player p) {
        View v = view(p);
        if (v == null) return false;
        if (System.nanoTime() - v.openedAt < Native950BankHooks.settleNanos) return true;
        close(p); return true;
    }

    /** The box is still there and the player has not moved since opening it. */
    static boolean available(Player p, View v) {
        return v != null && p.isActive() && !p.hasFinished() && !p.isDead() && !p.isLocked()
                && p.getPlane() == v.at.getPlane() && p.getX() == v.at.getX() && p.getY() == v.at.getY()
                && Native950BankHooks.objectPresent(v.box);
    }

    static void tick(Player p) {
        View v = view(p);
        if (v != null && !available(p, v)) close(p);
    }

    static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        if (a.interfaceId() != INTERFACE) return false;
        View v = view(p);
        if (v == null) return true; // a stale click on a window that is no longer ours
        if (!available(p, v)) { close(p); p.sendMessage("You are no longer at the deposit box."); return true; }
        int c = a.componentId(), op = a.option();
        if (c == CLOSE) { if (op == 1) close(p); return true; }
        if (c == GRID) { grid(p, a); return true; }
        if (op != 1) return true;
        Native950BankHooks.cancelQuantityFor(p, Native950BankHooks.Kind.DEPOSIT_BOX);
        String refusal;
        switch (c) {
            case CARRIED: refusal = depositCarried(p); break;
            case WORN: refusal = depositWorn(p); break;
            case FAMILIAR: refusal = depositFamiliar(p); break;
            case POUCH: refusal = Native950BankExtras.depositPouch(p); break;
            default: return true;
        }
        if (refusal != null) p.sendMessage(refusal);
        Native950BankHooks.observeInventory(p);
        return true;
    }

    private static void grid(Player p, Native950Actions.InterfaceAction a) {
        int slot = a.slot();
        Item item = slot >= 0 && slot < 28 ? p.getInventory().items.get(slot) : null;
        if (item == null || item.getId() != a.itemId()) { p.sendMessage("The item in that slot has changed."); Native950BankHooks.observeInventory(p); return; }
        int op = a.option();
        if (op == 10) { p.sendMessage(com.rs.utils.data.parsers.items.ItemExaminesDataParser.getExamine(item)); return; }
        Native950BankHooks.cancelQuantityFor(p, Native950BankHooks.Kind.DEPOSIT_BOX);
        if (op == 5) { // Deposit-X
            if (!Native950ItemState.supported(item)) { p.sendMessage("That item's stored state cannot be banked yet."); return; }
            final Item before = Native950ItemState.copy(item);
            Native950BankHooks.prompt(p, Native950BankHooks.Kind.DEPOSIT_BOX, "How many would you like to deposit?", amount -> {
                View now = view(p);
                if (!available(p, now)) return;
                Item still = p.getInventory().items.get(slot);
                if (!Native950BankHooks.sameSelection(still, item, before)) { p.sendMessage("The item in that slot has changed."); return; }
                Native950BankHooks.rememberX(p, amount);
                deposit(p, slot, amount);
            });
            return;
        }
        int amount = op == 1 ? 1 : op == 2 ? 5 : op == 3 ? 10 : op == 4 ? Integer.MAX_VALUE : 0;
        if (amount == 0) return;
        deposit(p, slot, amount);
        Native950BankHooks.observeInventory(p);
    }

    static void deposit(Player p, int slot, int amount) {
        Item item = p.getInventory().items.get(slot);
        if (item == null) return;
        int id = item.getId();
        long before = held(p, id);
        if (Native950Banking.deposit(p, p.getBank(), slot, amount, false, 14)) {
            long moved = before - held(p, id);
            if (moved > 0) p.sendMessage("You deposit " + (moved > 1 ? moved + " x " : "your ") + name(id) + " into your bank.");
        }
        Native950BankHooks.observeInventory(p);
    }

    static long held(Player p, int id) { long n = 0; for (Item i : p.getInventory().items.getItems()) if (i != null && i.getId() == id) n += i.getAmount(); return n; }
    static String name(int id) { ItemDefinitions d = Native950CacheItems.definition(id); return d == null ? "item" : d.getName(); }

    /** "Deposit Carried Items": every backpack item, nothing at all while an unbankable item is carried (wiki "Bank"). */
    static String depositCarried(Player p) {
        boolean any = false;
        for (Item item : p.getInventory().items.getItems()) {
            if (item == null) continue;
            any = true;
            ItemDefinitions definition = Native950CacheItems.definition(item.getId());
            if (definition != null && definition.noted && definition.certId >= 0) definition = Native950CacheItems.definition(definition.certId);
            if (!Native950Banking.bankable(definition))
                return "Your backpack contains " + (definition == null ? "an item" : definition.getName()) + ", which cannot be banked, so nothing was deposited.";
        }
        if (!any) return "You have nothing in your backpack to deposit.";
        int deposited = 0;
        for (int slot = 0; slot < 28; slot++) {
            Item item = p.getInventory().items.get(slot);
            if (item == null) continue;
            if (Native950Banking.deposit(p, p.getBank(), slot, Integer.MAX_VALUE, false, 14)) deposited++;
            else break; // "If there is not enough space in the bank, the action will be interrupted partway through."
        }
        Native950BankHooks.observeInventory(p);
        if (deposited > 0) p.sendMessage("You deposit your items into your bank.");
        return null;
    }

    static String depositWorn(Player p) {
        boolean worn = false;
        for (Item i : p.getEquipment().getItems().getItems()) if (i != null) worn = true;
        if (!worn) return "You are not wearing anything to deposit.";
        if (Native950Banking.depositEquipment(p, p.getBank(), false)) {
            Native950BankHooks.observeEquipment(p);
            p.sendMessage("You deposit your worn items into your bank.");
        }
        return null;
    }

    static String depositFamiliar(Player p) {
        if (Native950Familiars.activeNpc(p) == null) return "You do not have a familiar with you.";
        int moved = Native950FamiliarStorage.depositToBank(p);
        if (moved == 0) return "Your familiar has nothing the bank will take.";
        p.sendMessage("Your familiar deposits " + moved + " item" + (moved == 1 ? "" : "s") + ".");
        return null;
    }
}
