package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.*;
import java.util.*;

/** Bond balances and the eight premium inventory slots authored by CS3521/12409 (inventory 795).
 * Account-service redemption is deliberately non-consuming until a native entitlement owner exists. */
final class Native950PremiumCurrencyPouch {
    static final int TAG = 232, BOND = 29492, UNTRADEABLE = 29494, BOND_CAP = 500, SLOTS = 8;
    // Paired-cache items with Add to currency pouch / Withdraw from currency pouch, excluding table 66.
    static final int[] TOKENS = {37202,37518,37519,37520,37521,38135,39039,39517,39660,39794,39865,40173,
        40511,40722,41136,41337,41453,41719,41753,42315,42316,42691,43402,43403,44573,47326,47782,47894,
        48319,48448,49241,49280,49293,50258,52555,52860,53513,54102,54357,54925,56018,56172,57899,58547,
        59425,59956,60124,60125};
    private static final Object LAST = new Object();
    static boolean bond(int item) { return item == BOND || item == UNTRADEABLE; }
    static boolean supported(int item) { return bond(item) || Arrays.binarySearch(TOKENS, item) >= 0; }
    static Map<Integer,Integer> decode(byte[] bytes) throws IOException {
        Map<Integer,Integer> values = new TreeMap<>(); if (bytes == null) return values;
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
        if (in.readUnsignedByte() != 1) throw new IOException("Premium pouch version");
        int count = in.readUnsignedByte(), tokens = 0; long bonds = 0;
        if (count > SLOTS + 2) throw new IOException("Premium pouch capacity");
        for (int i = 0; i < count; i++) {
            int item = in.readInt(), amount = in.readInt();
            if (!supported(item) || amount <= 0 || values.put(item, amount) != null) throw new IOException("Invalid premium currency");
            if (bond(item)) bonds += amount; else tokens++;
        }
        if (bonds > BOND_CAP || tokens > SLOTS || in.available() != 0) throw new IOException("Invalid premium pouch bounds");
        return values;
    }
    static byte[] encode(Map<Integer,Integer> values) {
        if (values.isEmpty()) return null;
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(); DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(1); out.writeByte(values.size());
            for (Map.Entry<Integer,Integer> entry : values.entrySet()) { out.writeInt(entry.getKey()); out.writeInt(entry.getValue()); }
            byte[] data = bytes.toByteArray(); decode(data); return data;
        } catch (IOException bad) { throw new IllegalArgumentException(bad); }
    }
    static Map<Integer,Integer> state(Player p) {
        try { return decode(Native950FeatureState.stored(p).get(TAG)); }
        catch (IOException bad) { throw new IllegalStateException("Invalid saved premium currency pouch", bad); }
    }
    static long balance(Player p, int item) { return supported(item) ? state(p).getOrDefault(item, 0) : 0; }
    static boolean handles(int item, String option) {
        return supported(item) && (bond(item) ? "Deposit".equalsIgnoreCase(option) || "Redeem".equalsIgnoreCase(option) || "Convert".equalsIgnoreCase(option)
                : "Add to currency pouch".equalsIgnoreCase(option) || "Withdraw from currency pouch".equalsIgnoreCase(option));
    }
    static void item(Player p, int item, String option) {
        if ("Deposit".equalsIgnoreCase(option) || "Add to currency pouch".equalsIgnoreCase(option)) deposit(p, item);
        else if ("Withdraw from currency pouch".equalsIgnoreCase(option)) Native950CurrencyPouchInput.open(p, item);
        else unavailable(p);
    }
    static boolean deposit(Player p, int item) {
        if (!supported(item)) return false;
        Map<Integer,Integer> next = state(p); int held = next.getOrDefault(item, 0), carried = p.getInventory().getAmountOf(item);
        long room = bond(item) ? BOND_CAP - (long)next.getOrDefault(BOND, 0) - next.getOrDefault(UNTRADEABLE, 0) : (long)Integer.MAX_VALUE - held;
        if (!bond(item) && held == 0) { int slots = 0; for (int id : next.keySet()) if (!bond(id)) slots++; if (slots >= SLOTS) room = 0; }
        int amount = (int)Math.min(carried, room);
        if (amount <= 0) { p.sendMessage("Your currency pouch has no room for more of that currency."); return false; }
        next.put(item, held + amount);
        if (!transfer(p, next, new Item[]{new Item(item, amount)}, new Item[0])) return false;
        p.sendMessage("You now have " + String.format("%,d", held + amount) + " " + Native950Production.name(item) + " in your currency pouch."); return true;
    }
    static boolean withdraw(Player p, int item, long requested) {
        if (!supported(item) || requested <= 0) return false;
        Map<Integer,Integer> next = state(p); int held = next.getOrDefault(item, 0);
        int amount = (int)Math.min(Math.min(held, requested), (long)Integer.MAX_VALUE - p.getInventory().getAmountOf(item));
        if (amount <= 0) return false;
        if (amount == held) next.remove(item); else next.put(item, held - amount);
        return transfer(p, next, new Item[0], new Item[]{new Item(item, amount)});
    }
    private static boolean transfer(Player p, Map<Integer,Integer> next, Item[] consumed, Item[] produced) {
        Native950FeatureState before = Native950FeatureState.stored(p), after;
        try { after = before.with(TAG, encode(next)); if (!Native950FarmingPlanterPurchase.saveFits(p, after, TAG)) return false; }
        catch (IllegalArgumentException full) { return false; }
        boolean moved = Native950QuestExchange.exchange(p, consumed, produced, () -> 0,
                () -> Native950FeatureState.stored(p) == before, () -> after.commit(p), () -> p.getControlerManager().processMoneyPouch());
        if (moved) publish(p, false); return moved;
    }
    static void publish(Player p, boolean force) {
        if (p.getRealChannel() == null) return;
        byte[] bytes = Native950FeatureState.stored(p).get(TAG);
        Object prior = p.getTemporaryAttributtes().get(LAST);
        if (!force && prior instanceof byte[] && Arrays.equals((byte[])prior, bytes == null ? new byte[0] : bytes)) return;
        Map<Integer,Integer> values = state(p); int[] ids = new int[SLOTS], amounts = new int[SLOTS]; Arrays.fill(ids, -1);
        int slot = 0; for (Map.Entry<Integer,Integer> entry : values.entrySet()) if (!bond(entry.getKey())) { ids[slot] = entry.getKey(); amounts[slot++] = entry.getValue(); }
        Native950ArcVars.varbit(p, 23015, values.getOrDefault(BOND, 0)); Native950ArcVars.varbit(p, 23016, values.getOrDefault(UNTRADEABLE, 0));
        p.getRealChannel().write(Native950Packets.inventoryFull(795, false, ids, amounts));
        p.getTemporaryAttributtes().put(LAST, bytes == null ? new byte[0] : bytes);
    }
    static void arm(Player p) {
        for (int[] cell : new int[][]{{1790,58,-1,-1},{1790,61,-1,-1},{1790,55,0,7},{1473,20,0,9},{1474,24,0,9}})
            p.getRealChannel().write(Native950Packets.interfaceEvents(cell[0],cell[1],cell[2],cell[3],2|4|8|16|32|1024));
    }
    static boolean button(Player p, Native950Actions.InterfaceAction a) {
        boolean popup = a.interfaceId() == 1473 && a.componentId() == 20 || a.interfaceId() == 1474 && a.componentId() == 24;
        int item = -1;
        if (popup && a.slot() >= 0 && a.slot() < 2) item = a.slot() == 0 ? BOND : UNTRADEABLE;
        else if (a.interfaceId() == 1790 && Native950ArcCurrencyPouch.isOpen(p) && a.slot() == -1 && (a.componentId() == 58 || a.componentId() == 61)) item = a.componentId() == 58 ? BOND : UNTRADEABLE;
        else if (popup && a.slot() >= 2 && a.slot() < 10 || a.interfaceId() == 1790 && Native950ArcCurrencyPouch.isOpen(p) && a.componentId() == 55 && a.slot() >= 0 && a.slot() < SLOTS) {
            int slot = popup ? a.slot() - 2 : a.slot(), index = 0;
            for (int id : state(p).keySet()) if (!bond(id) && index++ == slot) { item = id; break; }
        } else return false;
        if (item < 0 || a.itemId() != -1 && a.itemId() != item || !Native950QuestExchange.ready(p)) return true;
        int option = a.option();
        if (bond(item)) {
            if (option == (item == BOND ? 1 : 3)) Native950CurrencyPouchInput.open(p, item);
            else if (option == (item == BOND ? 3 : 4)) deposit(p, item);
            else if (option == 1 || option == 2) unavailable(p);
        } else if (option == 4) Native950CurrencyPouchInput.open(p, item);
        else if (option == 10) p.sendMessage("You have " + balance(p, item) + " " + Native950Production.name(item) + " in your currency pouch.");
        else if (option == 1 || option == 2) unavailable(p);
        return true;
    }
    private static void unavailable(Player p) { p.sendMessage("This server has no redemption service configured for this currency. Your currency has not been consumed."); }
}
