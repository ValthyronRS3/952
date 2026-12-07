package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.item.Item;
import com.rs.game.player.Bank;
import com.rs.game.player.Player;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;

/**
 * The backpack's Wealth Evaluator (enum 5136 actor 2, DB row 1014) opens interface 566.
 * Tradeable wealth uses the live guide price. Coins count at face value. The untradeable
 * box adds an item's cache value when it has no guide price. A zero stays the component's
 * own colour; any other amount uses the coin-stack colour.
 */
public final class Native950WealthEvaluator {
    static final int STRIP = 1473, STRIP_COMPONENT = 9, ROW = 1014;
    /** Large central slot 1047 (1477:725 is 800x600). The small slot 1007 resets to 512x334 when the window is dragged. */
    static final int INTERFACE = 566, ROOT = 1477, HOST = 727, WRAPPER = 725;
    static final int SLOT_KEY = 1047;
    static final int CLOSE = 105, SHARE = 116, EXPAND = 95;
    static final int TOGGLE_LOCAL = 7, TOGGLE_CLAN = 12, TOGGLE_FRIENDS = 17, TOGGLE_UNTRADEABLE = 39;
    static final int BACKPACK = 102, WORN = 99, BANK = 96, OFFERS = 59, COLLECTION = 56, FOLLOWER = 53;
    static final int POUCH = 50, BONDS = 121, CURRENCY = 132, KEEPSAKE = 47, LENT = 44, DEATH = 126;
    static final int MISC = 129, TOTAL = 40;
    static final int[] TAB_ROW = {91, 89, 87, 85, 83, 81, 79, 77, 75, 73, 71, 69, 67, 65, 63};
    static final int[] TAB_VALUE = {134, 137, 140, 143, 146, 149, 152, 155, 158, 161, 164, 167, 170, 173, 176};
    static final int[] TAB_NAME = {136, 139, 142, 145, 148, 151, 154, 157, 160, 163, 166, 169, 172, 175, 178};
    private static final String KEY = "native950.wealthEvaluator";
    private static final int LINES = 13;

    private Native950WealthEvaluator() { }

    static final class View {
        final long openedAt = System.nanoTime();
        boolean untradeable, friends, clan, local = true;
        long[] shown = new long[0], tabs = new long[0];
    }

    static View view(Player p) {
        Object v = p == null ? null : p.getTemporaryAttributtes().get(KEY);
        return v instanceof View ? (View) v : null;
    }

    public static boolean isOpen(Player p) {
        View v = view(p);
        return v != null && p.getInterfaceManager().getInterfaceParentId(INTERFACE) == ((ROOT << 16) | HOST);
    }

    /** The Wealth Evaluator actor on 1473:9, or -1 when this cache has no such row. */
    public static int slot() {
        try {
            if (Cache.STORE == null) return -1;
            ClientScriptMap strip = ClientScriptMap.getMap(Native950MoneyPouchUi.STRIP_ENUM);
            if (strip == null) return -1;
            for (int actor = 0; actor < 32; actor++) {
                Object row = strip.getValue(actor);
                if (row instanceof Integer && Native950MoneyPouchUi.option((Integer) row, 1, "Wealth Evaluator"))
                    return Native950MoneyPouchUi.packSlot(actor, 1);
            }
        } catch (RuntimeException unreadable) { return -1; }
        return -1;
    }

    public static void arm(Player p) {
        Channel c = p == null ? null : p.getRealChannel();
        int slot = slot();
        if (c == null || slot < 0) return;
        c.write(Native950Packets.interfaceEvents(STRIP, STRIP_COMPONENT, slot, slot, 2));
    }

    public static void open(Player p) {
        Channel c = p == null ? null : p.getRealChannel();
        if (c == null || !c.isActive() || !p.isActive() || p.isDead()) return;
        if (isOpen(p)) { close(p); return; }
        if (p.getInterfaceManager().containsInterfaceAtParent(ROOT, HOST)) {
            p.sendMessage("Close the window that is already open.");
            return;
        }
        View v = new View();
        p.getTemporaryAttributtes().put(KEY, v);
        c.write(Native950Packets.openSub(ROOT, HOST, INTERFACE, true));
        p.getInterfaceManager().registerNativeOpen(INTERFACE, ROOT, HOST);
        c.write(Native950Packets.hideInterface(ROOT, WRAPPER, false));
        c.write(Native950Packets.runClientScript(8420, (INTERFACE << 16) | 1, (INTERFACE << 16) | 104,
                (INTERFACE << 16) | 2, (INTERFACE << 16) | CLOSE, "Wealth Evaluator", 21218, SLOT_KEY));
        c.write(Native950Packets.runClientScript(1364));
        for (int component : new int[] {CLOSE, SHARE, EXPAND, TOGGLE_LOCAL, TOGGLE_CLAN, TOGGLE_FRIENDS, TOGGLE_UNTRADEABLE})
            c.write(Native950Packets.interfaceEvents(INTERFACE, component, -1, -1, 2));
        publish(p, v);
        final View opened = v;
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                stop();
                if (view(p) == opened && isOpen(p)) publish(p, opened, true);
            }
        }, 1);
    }

    public static void close(Player p) {
        if (view(p) == null) return;
        p.getTemporaryAttributtes().remove(KEY);
        Channel c = p.getRealChannel();
        if (c != null && p.getInterfaceManager().getInterfaceParentId(INTERFACE) == ((ROOT << 16) | HOST)) {
            c.write(Native950Packets.closeSub(ROOT, HOST));
            p.getInterfaceManager().unregisterNativeOpen(INTERFACE);
            c.write(Native950Packets.hideInterface(ROOT, WRAPPER, true));
            c.write(Native950Packets.runClientScript(1364));
        } else if (p.getInterfaceManager() != null) p.getInterfaceManager().unregisterNativeOpen(INTERFACE);
    }

    public static boolean closeModal(Player p) {
        if (!isOpen(p)) return false;
        View v = view(p);
        if (v != null && System.nanoTime() - v.openedAt < 800_000_000L) return true;
        close(p);
        return true;
    }

    public static void tick(Player p) {
        View v = view(p);
        if (v == null) return;
        if (!isOpen(p)) { p.getTemporaryAttributtes().remove(KEY); return; }
        publish(p, v, false);
    }

    public static boolean button(Player p, Native950Actions.InterfaceAction a) {
        if (a == null) return false;
        if (a.interfaceId() == STRIP && a.componentId() == STRIP_COMPONENT) {
            int slot = slot();
            if (slot < 0 || a.slot() != slot || a.itemId() != -1) return false;
            if (a.option() == 1) open(p);
            return true;
        }
        if (a.interfaceId() != INTERFACE || !isOpen(p) || a.option() != 1 || a.itemId() != -1) return false;
        View v = view(p);
        int c = a.componentId();
        if (c == CLOSE) close(p);
        else if (c == SHARE) share(p, v);
        else if (c == TOGGLE_UNTRADEABLE) { v.untradeable = !v.untradeable; publish(p, v, true); }
        else if (c == TOGGLE_LOCAL) v.local = !v.local;
        else if (c == TOGGLE_FRIENDS) v.friends = !v.friends;
        else if (c == TOGGLE_CLAN) v.clan = !v.clan;
        return true;
    }

    static void share(Player p, View v) {
        if (!v.local && !v.friends && !v.clan) {
            p.sendMessage("Tick a box under Announce to before sharing.");
            return;
        }
        String line = p.getDisplayName() + " has a total wealth of " + Native950Coins.exact(total(p, v.untradeable)) + " coins.";
        if (v.local) {
            for (Player other : World.getPlayers()) {
                if (other == null || !other.isActive() || other.hasFinished() || other.getPlane() != p.getPlane()) continue;
                if (other.withinDistance(p, 16)) other.sendMessage(line);
            }
        }
        if (v.friends || v.clan)
            p.sendMessage("Friends Chat and Clan Chat cannot be announced from this window.");
    }

    static void publish(Player p, View v) { publish(p, v, false); }

    static void publish(Player p, View v, boolean force) {
        Channel c = p.getRealChannel();
        if (c == null || !c.isActive()) return;
        long[] lines;
        long[] tabs;
        try {
            lines = lines(p, v.untradeable);
            tabs = bankTabs(p, v.untradeable);
        } catch (RuntimeException failed) {
            System.err.println("[Valthyron952] Wealth evaluator refresh failed: " + failed);
            return;
        }
        if (!force && Arrays.equals(lines, v.shown) && Arrays.equals(tabs, v.tabs)) return;
        v.shown = lines;
        v.tabs = tabs;
        text(c, BACKPACK, lines[0]);
        text(c, WORN, lines[1]);
        text(c, BANK, lines[2]);
        text(c, OFFERS, lines[3]);
        text(c, COLLECTION, lines[4]);
        text(c, FOLLOWER, lines[5]);
        text(c, POUCH, lines[6]);
        text(c, BONDS, lines[7]);
        text(c, CURRENCY, lines[8]);
        text(c, KEEPSAKE, lines[9]);
        text(c, LENT, lines[10]);
        text(c, DEATH, lines[11]);
        text(c, MISC, lines[12]);
        text(c, TOTAL, sum(lines));
        for (int i = 0; i < TAB_ROW.length; i++) {
            boolean used = i < tabs.length;
            c.write(Native950Packets.hideInterface(INTERFACE, TAB_ROW[i], !used));
            if (!used) continue;
            text(c, TAB_VALUE[i], tabs[i]);
            boolean other = p.getBank() != null && p.getBank().bankTabs != null && p.getBank().bankTabs.length > TAB_ROW.length;
            c.write(Native950Packets.interfaceText(INTERFACE, TAB_NAME[i],
                    other && i == TAB_ROW.length - 1 ? "Other" : "Tab " + (i + 1)));
        }
    }

    static long[] lines(Player p, boolean untradeable) {
        long[] n = new long[LINES];
        n[0] = stack(p.getInventory() == null ? null : p.getInventory().getItems().getItems(), untradeable);
        n[1] = stack(p.getEquipment() == null ? null : p.getEquipment().getItems().getItems(), untradeable);
        n[2] = bank(p, untradeable);
        long[] exchange = exchange(p);
        n[3] = exchange[0];
        n[4] = exchange[1];
        n[5] = list(Native950FamiliarStorage.contents(p), untradeable);
        n[6] = Native950MoneyPouch.total(p);
        long[] pouches = pouches(p, untradeable);
        n[7] = pouches[0];
        n[8] = pouches[1];
        n[9] = list(p.getEquipment() == null ? null : p.getEquipment().getKeepSakeItems(), untradeable);
        n[10] = 0;
        n[11] = death(p, untradeable);
        n[12] = tools(p, untradeable);
        return n;
    }

    static long total(Player p, boolean untradeable) { return sum(lines(p, untradeable)); }

    static long sum(long[] lines) {
        long n = 0;
        for (long line : lines) n = Native950Coins.add(n, line);
        return n;
    }

    /** A zero keeps the component colour. Any other amount is an exact coin-coloured figure. */
    static String figure(long amount) {
        if (amount <= 0) return "0";
        return "<col=" + String.format(Locale.US, "%06X", Native950Coins.colour(amount)) + ">"
                + Native950Coins.exact(amount) + "</col>";
    }

    static long scale(long unit, long amount) {
        if (unit <= 0 || amount <= 0) return 0;
        if (amount > Native950Coins.MAX || unit > Native950Coins.MAX / amount) return Native950Coins.MAX;
        return unit * amount;
    }

    static long unitPrice(int id, boolean untradeable) {
        if (id < 0) return 0;
        if (id == Native950Coins.COINS) return 1;
        if (id == Native950Coins.BILLION_COIN) return Native950Coins.BILLION;
        if (id == Native950PremiumCurrencyPouch.UNTRADEABLE) id = Native950PremiumCurrencyPouch.BOND;
        int priced = unnoted(id);
        long guide;
        try { guide = Native950GrandExchangeCatalog.guidePrice(priced); }
        catch (RuntimeException unavailable) { guide = -1; }
        if (guide > 0) return guide;
        if (!untradeable) return 0;
        ItemDefinitions definition = Native950CacheItems.definition(priced);
        return definition == null || definition.getValue() < 1 ? 0 : definition.getValue();
    }

    static int unnoted(int id) {
        ItemDefinitions definition = Native950CacheItems.definition(id);
        if (definition != null && definition.certTemplateId != -1 && definition.certId >= 0 && definition.certId != id)
            return definition.certId;
        return id;
    }

    private static void text(Channel c, int component, long amount) {
        c.write(Native950Packets.interfaceText(INTERFACE, component, figure(amount)));
    }

    private static long worth(Item item, boolean untradeable) {
        if (item == null || item.getAmount() < 1) return 0;
        return scale(unitPrice(item.getId(), untradeable), item.getAmount());
    }

    private static long stack(Item[] items, boolean untradeable) {
        long n = 0;
        if (items == null) return 0;
        for (Item item : items) n = Native950Coins.add(n, worth(item, untradeable));
        return n;
    }

    private static long list(Iterable<Item> items, boolean untradeable) {
        long n = 0;
        if (items == null) return 0;
        for (Item item : items) n = Native950Coins.add(n, worth(item, untradeable));
        return n;
    }

    private static long bank(Player p, boolean untradeable) {
        long n = 0;
        for (long tab : bankTabs(p, untradeable)) n = Native950Coins.add(n, tab);
        return n;
    }

    private static long[] bankTabs(Player p, boolean untradeable) {
        Bank bank = p.getBank();
        if (bank == null || bank.bankTabs == null) return new long[0];
        int count = Math.min(bank.bankTabs.length, TAB_ROW.length);
        long[] tabs = new long[count];
        long overflow = 0;
        boolean spilled = bank.bankTabs.length > TAB_ROW.length;
        for (int i = 0; i < bank.bankTabs.length; i++) {
            long value = stack(bank.bankTabs[i], untradeable);
            if (i < count && !(spilled && i == count - 1)) tabs[i] = value;
            else overflow = Native950Coins.add(overflow, value);
        }
        if (spilled) tabs[count - 1] = overflow;
        return tabs;
    }

    private static long[] exchange(Player p) {
        long offers = 0, collection = 0;
        try {
            for (Native950GrandExchange.Offer offer : Native950GrandExchange.snapshot(p)) {
                if (offer == null) continue;
                long each = unitPrice(offer.itemId, true);
                if (each <= 0) each = offer.unitPrice;
                if (offer.active) offers = Native950Coins.add(offers, offer.buy ? scale(offer.unitPrice, offer.remaining) : scale(each, offer.remaining));
                collection = Native950Coins.add(collection, offer.collectCoins);
                collection = Native950Coins.add(collection, scale(each, offer.collectItems));
            }
        } catch (RuntimeException unavailable) { return new long[] {0, 0}; }
        return new long[] {offers, collection};
    }

    private static long[] pouches(Player p, boolean untradeable) {
        long bonds = 0, currency = 0;
        try {
            long bond = unitPrice(Native950PremiumCurrencyPouch.BOND, true);
            for (Map.Entry<Integer, Integer> entry : Native950PremiumCurrencyPouch.state(p).entrySet()) {
                if (Native950PremiumCurrencyPouch.bond(entry.getKey())) bonds = Native950Coins.add(bonds, scale(bond, entry.getValue()));
                else currency = Native950Coins.add(currency, scale(unitPrice(entry.getKey(), untradeable), entry.getValue()));
            }
        } catch (RuntimeException unavailable) { bonds = 0; }
        try {
            for (Native950CurrencyPouch.Row row : Native950CurrencyPouch.rows()) {
                if (row == null || !row.enabled || row.object <= 0) continue;
                currency = Native950Coins.add(currency, scale(unitPrice(row.object, untradeable), Native950CurrencyPouch.balance(p, row)));
            }
        } catch (RuntimeException unavailable) { /* the coin lines still stand */ }
        return new long[] {bonds, currency};
    }

    private static long death(Player p, boolean untradeable) {
        long n = 0;
        try {
            for (Native950DeathLedger.Row row : Native950DeathLedger.rows(p))
                n = Native950Coins.add(n, scale(unitPrice(row.id, untradeable), row.amount));
        } catch (RuntimeException unavailable) { return 0; }
        return n;
    }

    private static long tools(Player p, boolean untradeable) {
        long n = 0;
        try {
            for (int id : Native950Toolbelt.tools(p)) n = Native950Coins.add(n, unitPrice(id, untradeable));
        } catch (RuntimeException unavailable) { return 0; }
        return n;
    }
}
