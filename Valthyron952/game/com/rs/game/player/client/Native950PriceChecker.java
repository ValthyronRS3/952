package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.content.ItemConstants;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

import java.util.Arrays;
import java.util.Locale;

/**
 * Retail price checker (interface 206, RuneScape wiki "Price Checker").
 * The window opens empty. Backpack clicks add the chosen item while it is open, and those items
 * move into the checker. Remove puts them back. Closing, or logging out, returns anything still
 * held. A price that fits in one coin stack is shown under the item. A larger price, past
 * 2,147,483,647, is written in full on the total line. The checker's own price variables close the client.
 */
public final class Native950PriceChecker {
    static final int ROOT = 1477, HOST = 736, WRAPPER = 733;
    static final int INTERFACE = 206, GRID = 13, TOTAL = 4, CLOSE = 16;
    static final int CONTAINER = 90, SLOTS = 28;
    static final int BACKPACK = 1473, BACKPACK_GRID = 5;
    /** A step up from the cache's 480x300, so a full coin amount fits on one line. */
    static final int WINDOW_W = 640, WINDOW_H = 400;
    private static final String OPEN = "native950.priceChecker";
    private static final String REFRESH = "native950.priceChecker.refresh";

    private Native950PriceChecker() { }

    /** Live guide price, then the pinned snapshot. Zero when the item is not on the exchange. */
    static long unitPrice(int itemId) {
        long listed = Native950GrandExchangeCatalog.guidePrice(itemId);
        if (listed > 0) return listed;
        long live = Native950LiveExchangePrices.price(itemId);
        return live > 0 ? live : 0L;
    }

    /** Add 1, Add-5, Add-10, or Add-All. Option 7 is the fourth menu entry on the native backpack. */
    static int choice(int option, int stack) {
        if (stack < 1) return 0;
        if (option == 1) return 1;
        if (option == 2) return Math.min(5, stack);
        if (option == 3) return Math.min(10, stack);
        if (option == 4 || option == 7) return stack;
        return 0;
    }

    public static boolean isOpen(Player player) {
        return player != null && player.getTemporaryAttributtes().get(OPEN) instanceof Sheet;
    }

    /** True once after a backpack change, so the session can resend container 93. */
    public static boolean consumeInventoryRefresh(Player player) {
        return player != null && player.getTemporaryAttributtes().remove(REFRESH) != null;
    }

    public static void open(Player player) {
        Channel channel = player == null ? null : player.getRealChannel();
        if (channel == null || !channel.isActive() || !player.isActive() || player.isDead()) return;
        if (isOpen(player)) { close(player); return; }
        if (player.getInterfaceManager().containsInterfaceAtParent(ROOT, HOST)) {
            channel.write(Native950Packets.gameMessage(0, "Close the window that is already open."));
            return;
        }
        Sheet sheet = new Sheet();
        player.getTemporaryAttributtes().put(OPEN, sheet);
        channel.write(Native950Packets.runClientScript(11145, WINDOW_W, WINDOW_H + 16, 0, 0, (ROOT << 16) | WRAPPER));
        channel.write(Native950Packets.runClientScript(11145, WINDOW_W, WINDOW_H, 0, 0, (ROOT << 16) | HOST));
        channel.write(Native950Packets.openSub(ROOT, HOST, INTERFACE, true));
        player.getInterfaceManager().registerNativeOpen(INTERFACE, ROOT, HOST);
        channel.write(Native950Packets.runClientScript(11145, WINDOW_W, WINDOW_H, 0, 0, (INTERFACE << 16) | 3));
        channel.write(Native950Packets.runClientScript(11145, 520, 36, 60, 0, (INTERFACE << 16) | TOTAL));
        channel.write(Native950Packets.hideInterface(ROOT, WRAPPER, false));
        channel.write(Native950Packets.runClientScript(1364));
        // Option 1 only, slots 0-27. A wider mask, or client variables 7125-7153, closes the client.
        channel.write(Native950Packets.interfaceEvents(INTERFACE, GRID, 0, SLOTS - 1, 2));
        channel.write(Native950Packets.interfaceEvents(INTERFACE, CLOSE, -1, -1, 2));
        sheet.openedAt = System.nanoTime();
        publish(player, channel, sheet);
        channel.write(Native950Packets.gameMessage(0,
                "Price checker. Add items from your backpack, and remove them here."));
    }

    /** Puts every held item back, then closes. A full backpack leaves the window open. */
    public static void close(Player player) { finish(player, false); }

    /** Logout path: items go to the backpack, then the bank, then the ground. Nothing is deleted. */
    public static void closeForced(Player player) { finish(player, true); }

    /** The client's window-close. One that arrives while the open is still settling is ignored. */
    public static boolean closeModal(Player player) {
        if (!isOpen(player)) return false;
        Sheet sheet = (Sheet) player.getTemporaryAttributtes().get(OPEN);
        if (sheet != null && System.nanoTime() - sheet.openedAt < 800_000_000L) return true;
        close(player);
        return true;
    }

    public static boolean handle(Player player, Native950Actions.InterfaceAction action) {
        if (!isOpen(player)) return false;
        if (action.interfaceId() == BACKPACK && action.componentId() == BACKPACK_GRID) {
            if (action.option() == 10) return false;
            add(player, action.slot(), action.itemId(), choice(action.option(), Integer.MAX_VALUE));
            return true;
        }
        if (action.interfaceId() != INTERFACE) return false;
        if (action.componentId() == CLOSE && action.option() == 1) { close(player); return true; }
        if (action.componentId() == GRID) {
            if (action.option() != 10) remove(player, gridSlot(action.slot()), action.itemId(), choice(action.option(), Integer.MAX_VALUE));
            else describe(player, gridSlot(action.slot()));
            return true;
        }
        return true;
    }

    /** Redraw after a backpack change. Does not copy the backpack into the checker. */
    public static void publish(Player player) {
        if (!isOpen(player)) return;
        Channel channel = player.getRealChannel();
        if (channel == null || !channel.isActive()) return;
        publish(player, channel, (Sheet) player.getTemporaryAttributtes().get(OPEN));
    }

    private static void add(Player player, int slot, int itemId, int want) {
        if (want < 1 || slot < 0 || slot >= SLOTS) return;
        Item held = player.getInventory() == null ? null : player.getInventory().getItem(slot);
        Channel channel = player.getRealChannel();
        if (held == null || held.getId() != itemId || held.getAmount() < 1) {
            say(channel, "The item in that slot has changed.");
            player.getTemporaryAttributtes().put(REFRESH, Boolean.TRUE);
            return;
        }
        if (!tradeable(held)) { say(channel, "That item isn't tradeable."); return; }
        int take = Math.min(want, held.getAmount());
        Sheet sheet = (Sheet) player.getTemporaryAttributtes().get(OPEN);
        int stored = store(sheet, held.getId(), take);
        if (stored < 0) { say(channel, "The price checker is full."); return; }
        if (stored < 1) return;
        if (!takeFromSlot(player, slot, held.getId(), stored)) {
            withdrawId(sheet, held.getId(), stored);
            say(channel, "The item in that slot has changed.");
        }
        player.getTemporaryAttributtes().put(REFRESH, Boolean.TRUE);
        publish(player);
    }

    private static void remove(Player player, int slot, int itemId, int want) {
        if (want < 1) return;
        Sheet sheet = (Sheet) player.getTemporaryAttributtes().get(OPEN);
        if (slot < 0 || slot >= SLOTS || sheet.ids[slot] < 0 || (itemId >= 0 && sheet.ids[slot] != itemId)) {
            say(player.getRealChannel(), "The item in that slot has changed.");
            publish(player);
            return;
        }
        int take = Math.min(want, sheet.amounts[slot]);
        Item returning = new Item(sheet.ids[slot], take);
        if (give(player, returning, false) == 0) {
            say(player.getRealChannel(), "You don't have enough backpack space to take that back.");
            return;
        }
        withdraw(sheet, slot, take);
        player.getTemporaryAttributtes().put(REFRESH, Boolean.TRUE);
        publish(player);
    }

    private static void describe(Player player, int slot) {
        Sheet sheet = (Sheet) player.getTemporaryAttributtes().get(OPEN);
        Channel channel = player.getRealChannel();
        if (slot < 0 || slot >= SLOTS || sheet.ids[slot] < 0) return;
        Item item = new Item(sheet.ids[slot], sheet.amounts[slot]);
        long unit = unitPrice(item.getId());
        String name = item.getName() == null ? "Item" : item.getName();
        say(channel, unit < 1
                ? name + " has no Grand Exchange price."
                : name + ": " + coins(unit) + " coins each, " + coins(stack(unit, item.getAmount())) + " coins for the stack.");
    }

    private static void finish(Player player, boolean forced) {
        if (!isOpen(player)) return;
        Sheet sheet = (Sheet) player.getTemporaryAttributtes().get(OPEN);
        Channel channel = player.getRealChannel();
        boolean banked = false, grounded = false;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (sheet.ids[slot] < 0) continue;
            Item item = new Item(sheet.ids[slot], sheet.amounts[slot]);
            int placed = give(player, item, false);
            if (placed == 0 && forced) placed = give(player, item, true);
            if (placed == 0) {
                say(channel, "You need backpack space before closing the price checker.");
                publish(player, channel, sheet);
                return;
            }
            sheet.ids[slot] = -1; sheet.amounts[slot] = 0;
            player.getTemporaryAttributtes().put(REFRESH, Boolean.TRUE);
            if (placed == 2) banked = true;
            if (placed == 3) grounded = true;
        }
        player.getTemporaryAttributtes().remove(OPEN);
        if (banked) say(channel, "Your backpack was full, so some items were sent to your bank.");
        if (grounded) say(channel, "Your backpack and bank were full, so the remaining items were placed at your feet.");
        if (channel == null || !channel.isActive()) return;
        boolean mounted = player.getInterfaceManager().getInterfaceParentId(INTERFACE) == ((ROOT << 16) | HOST);
        if (mounted) {
            player.getInterfaceManager().unregisterNativeOpen(INTERFACE);
            channel.write(Native950Packets.closeSub(ROOT, HOST));
            channel.write(Native950Packets.hideInterface(ROOT, WRAPPER, true));
            channel.write(Native950Packets.runClientScript(11145, 512, 352, 0, 0, (ROOT << 16) | WRAPPER));
            channel.write(Native950Packets.runClientScript(8389));
            channel.write(Native950Packets.runClientScript(1364));
        }
    }

    private static void publish(Player player, Channel channel, Sheet sheet) {
        if (channel == null || !channel.isActive() || sheet == null) return;
        int[] ids = Arrays.copyOf(sheet.ids, SLOTS);
        int[] amounts = Arrays.copyOf(sheet.amounts, SLOTS);
        long total = 0L;
        int[] shown = new int[SLOTS];
        StringBuilder aboveMax = new StringBuilder();
        for (int slot = 0; slot < SLOTS; slot++) {
            if (ids[slot] < 0) continue;
            long value = stack(unitPrice(ids[slot]), amounts[slot]);
            total = add(total, value);
            shown[slot] = shownAmount(value, amounts[slot]);
            if (value > Native950Coins.STACK_MAX)
                aboveMax.append(coloured(value)).append("<br>");
        }
        channel.write(Native950Packets.inventoryFull(CONTAINER, false, ids, shown));
        final String line = aboveMax + priceText(total);
        channel.write(Native950Packets.interfaceText(INTERFACE, TOTAL, line));
        // The window's own open script resets this line. Write it again once that script has run.
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                stop();
                if (!isOpen(player)) return;
                Channel current = player.getRealChannel();
                if (current == null || !current.isActive()) return;
                current.write(Native950Packets.interfaceText(INTERFACE, TOTAL, line));
            }
        }, 1);
    }

    private static boolean takeFromSlot(Player player, int slot, int id, int amount) {
        Item held = player.getInventory().getItem(slot);
        if (held == null || held.getId() != id || held.getAmount() < amount || held.getCharges() != 0 || held.getAttributes() != null) return false;
        if (held.getAmount() == amount) player.getInventory().items.set(slot, null);
        else player.getInventory().items.set(slot, new Item(id, held.getAmount() - amount));
        return true;
    }

    /** 1 backpack, 2 bank, 3 ground, 0 still held. Forced is the only path that may use the bank or the ground. */
    private static int give(Player player, Item item, boolean forced) {
        try {
            Native950Containers containers = Native950Skilling.containers(player);
            if (containers != null && containers.receiveGroundItem(item).moved == item.getAmount()) return 1;
            if (putBackDirect(player, item)) return 1;
            if (!forced) return 0;
            if (containers != null && containers.receiveBankItem(new Item(item.getId(), item.getAmount())).moved == item.getAmount()) return 2;
        } catch (RuntimeException failed) {
            try { if (putBackDirect(player, item)) return 1; } catch (RuntimeException ignored) { }
            if (!forced) return 0;
        }
        try {
            World.addGroundItem(new Item(item.getId(), item.getAmount()), new WorldTile(player), player, true, 60);
            return 3;
        } catch (RuntimeException failed) { return forced ? 0 : 0; }
    }

    /** Disconnect fallback, when the native container owner is already gone. Never splits a stack in half. */
    private static boolean putBackDirect(Player player, Item item) {
        if (player == null || player.getInventory() == null || item == null || item.getAmount() < 1) return false;
        com.rs.game.item.ItemsContainer<Item> items = player.getInventory().items;
        boolean stack = true;
        try { stack = item.getDefinitions() != null && item.getDefinitions().isStackable(); }
        catch (RuntimeException ignored) { stack = false; }
        if (stack) {
            for (int i = 0; i < SLOTS; i++) {
                Item held = items.get(i);
                if (held == null || held.getId() != item.getId() || held.getCharges() != 0) continue;
                long sum = (long) held.getAmount() + item.getAmount();
                if (sum > Integer.MAX_VALUE) return false;
                items.set(i, new Item(item.getId(), (int) sum));
                return true;
            }
        }
        int needed = stack ? 1 : item.getAmount();
        int free = 0;
        for (int i = 0; i < SLOTS; i++) if (items.get(i) == null) free++;
        if (free < needed) return false;
        if (stack) {
            for (int i = 0; i < SLOTS; i++) if (items.get(i) == null) { items.set(i, new Item(item.getId(), item.getAmount())); return true; }
            return false;
        }
        int placed = 0;
        for (int i = 0; i < SLOTS && placed < item.getAmount(); i++) if (items.get(i) == null) { items.set(i, new Item(item.getId(), 1)); placed++; }
        return placed == item.getAmount();
    }

    private static boolean tradeable(Item item) {
        try { return item != null && ItemConstants.isTradeable(item); }
        catch (RuntimeException unavailable) { return false; }
    }

    /** The checker grid reports the slot doubled, the same way the older price checker did. */
    private static int gridSlot(int slot) { return slot < 0 ? slot : slot / 2; }

    private static void say(Channel channel, String text) {
        if (channel != null && channel.isActive()) channel.write(Native950Packets.gameMessage(0, text));
    }

    /** @return the amount stored, or -1 when a new item has no free row */
    static int store(Sheet sheet, int id, int amount) {
        if (sheet == null || id < 0 || amount < 1) return 0;
        int row = -1, empty = -1;
        for (int i = 0; i < SLOTS; i++) {
            if (sheet.ids[i] == id) { row = i; break; }
            if (sheet.ids[i] < 0 && empty < 0) empty = i;
        }
        int dest = row >= 0 ? row : empty;
        if (dest < 0) return -1;
        long room = (long) Integer.MAX_VALUE - (row >= 0 ? sheet.amounts[dest] : 0);
        int moved = (int) Math.min(amount, Math.max(0L, room));
        if (moved < 1) return -1;
        sheet.ids[dest] = id;
        sheet.amounts[dest] += moved;
        return moved;
    }

    static int withdraw(Sheet sheet, int slot, int amount) {
        if (sheet == null || slot < 0 || slot >= SLOTS || sheet.ids[slot] < 0 || amount < 1) return 0;
        int taken = Math.min(amount, sheet.amounts[slot]);
        sheet.amounts[slot] -= taken;
        if (sheet.amounts[slot] < 1) { sheet.ids[slot] = -1; sheet.amounts[slot] = 0; }
        return taken;
    }

    private static int withdrawId(Sheet sheet, int id, int amount) {
        for (int i = 0; i < SLOTS; i++) if (sheet.ids[i] == id) return withdraw(sheet, i, amount);
        return 0;
    }

    static long stack(long unit, int amount) {
        if (unit < 1L || amount < 1) return 0L;
        if (unit > Long.MAX_VALUE / amount) return Long.MAX_VALUE;
        return unit * amount;
    }

    private static long add(long total, long more) {
        if (more < 1L) return total;
        return Native950Coins.add(total, more);
    }

    /**
     * A stack count can only hold {@link Native950Coins#STACK_MAX} (2,147,483,647). Anything above that,
     * such as an 87b Grand Exchange price, is written in full on the total line and the icon keeps the real quantity.
     */
    static int shownAmount(long value, int quantity) {
        if (quantity < 1) return 0;
        if (value < 1L || value > Native950Coins.STACK_MAX) return quantity;
        return (int) value;
    }

    static String priceText(long total) {
        return "Total value: " + coloured(total);
    }

    private static String coloured(long amount) {
        long shown = Native950Coins.clamp(amount);
        return "<col=" + String.format(Locale.US, "%06X", Native950Coins.colour(shown)) + ">"
                + Native950Coins.exact(shown) + "</col>";
    }

    static String coins(long value) { return Native950Coins.exact(value < 0 ? 0 : value); }

    static final class Sheet {
        final int[] ids = new int[SLOTS];
        final int[] amounts = new int[SLOTS];
        long openedAt;
        Sheet() { Arrays.fill(ids, -1); }
    }
}
