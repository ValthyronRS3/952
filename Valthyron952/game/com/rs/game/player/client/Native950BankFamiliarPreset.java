package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * BIG8P2 bankui: the beast of burden preset (RS3 wiki "Bank" section Presets and "Bank preset", 28 Sep 2026).
 *
 * <p>"Beasts of Burden inventories work slightly differently. The player has access to only one Beast of Burden preset,
 * which must be set up separately. Once this is set up, selecting the Beast of Burden checkbox in another preset will
 * cause that preset to also load the familiar's inventory when it is loaded. The same familiar preset can be used for
 * multiple presets, but only one familiar preset is available at a time." "Presets are loaded by depositing everything
 * from the location to be loaded into the bank and then withdrawing the requested items".</p>
 *
 * <p>Client binding (517 preset editor, script 13946): row 19 of the editor columns 267 (Select / Load / Reset) and 270
 * is the beast of burden preset; 270 child k (1-18) toggles preset k's familiar checkbox (the row varbits
 * familiarEnabledVarbit 26177..), 299 toggles it for the selected preset, 80 "Load only the beast of burden from the
 * selected preset", 68 op 10 loads it from the preset strip; container 741 (32 slots) previews it.</p>
 *
 * <p>Save tag {@link #TAG} (102): version, flags (bit 0 beast of burden preset saved, bit 1 "Exact Matching" switched
 * off), the 18 per-preset checkboxes, and up to 32 (id, amount) rows.</p>
 */
public final class Native950BankFamiliarPreset {
    private Native950BankFamiliarPreset() { }

    public static final int TAG = 102, VERSION = 2, PREVIEW = 741, SLOTS = 32;

    static final class State { boolean saved, exactOff; int enabled; final List<Item> rows = new ArrayList<>(); }

    static State read(Player p) {
        State s = new State();
        byte[] raw = Native950FeatureState.stored(p).get(TAG);
        if (raw == null || raw.length < 7 || raw[0] < 1 || raw[0] > VERSION) return s;
        ByteBuffer b = ByteBuffer.wrap(raw);
        b.get(); int flags = b.get(); int enabled = b.getInt(); int count = b.get() & 0xff;
        if ((flags & ~3) != 0 || count > SLOTS || raw.length != 7 + count * 8 || (enabled & ~0x3ffff) != 0) return s;
        boolean saved = (flags & 1) != 0;
        List<Item> rows = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int id = b.getInt(), amount = b.getInt();
            if (raw[0] >= 2 && id == -1 && amount == 0) { rows.add(null); continue; }
            if (id < 0 || amount < 1) return s; rows.add(new Item(id, amount));
        }
        s.saved = saved; s.exactOff = (flags & 2) != 0; s.enabled = enabled; s.rows.addAll(rows);
        return s;
    }

    static void write(Player p, State s) {
        if (!s.saved && s.enabled == 0 && !s.exactOff) { Native950FeatureState.put(p, TAG, null); return; }
        if (s.rows.size() > SLOTS) throw new IllegalArgumentException("Too many familiar preset slots");
        int count = s.rows.size();
        while (count > 0 && s.rows.get(count - 1) == null) count--;
        ByteBuffer b = ByteBuffer.allocate(7 + count * 8);
        b.put((byte) VERSION).put((byte) ((s.saved ? 1 : 0) | (s.exactOff ? 2 : 0))).putInt(s.enabled).put((byte) count);
        for (int i = 0; i < count; i++) { Item row = s.rows.get(i); b.putInt(row == null ? -1 : row.getId()).putInt(row == null ? 0 : row.getAmount()); }
        Native950FeatureState.put(p, TAG, b.array());
    }

    private static String store(Player p, State s) {
        try { write(p, s); return null; }
        catch (IllegalArgumentException full) { return "Preset storage is full or unavailable; reset an unused preset before saving."; }
    }

    public static boolean saved(Player p) { return read(p).saved; }
    /** The preset editor's "Exact Matching" checkbox (517:306, varbit 45228): on unless switched off. */
    public static boolean exactMatching(Player p) { return !read(p).exactOff; }
    static String toggleExact(Player p) { State s = read(p); s.exactOff = !s.exactOff; return store(p, s); }
    public static boolean enabled(Player p, int preset) { return preset >= 0 && preset < 18 && (read(p).enabled & 1 << preset) != 0; }

    static String toggle(Player p, int preset) {
        if (preset < 0 || preset >= 18) return "That preset is not available.";
        State s = read(p); s.enabled ^= 1 << preset; return store(p, s);
    }

    /** The preview container 741: the saved rows, 32 slots. */
    static int[][] view(Player p) {
        int[] ids = new int[SLOTS], amounts = new int[SLOTS];
        java.util.Arrays.fill(ids, -1);
        State s = read(p);
        for (int i = 0; i < s.rows.size() && i < SLOTS; i++) { Item row = s.rows.get(i); if (row != null) { ids[i] = row.getId(); amounts[i] = row.getAmount(); } }
        return new int[][]{ids, amounts};
    }

    /** "Overwrite" with the beast of burden row selected: what the familiar carries now. */
    static String save(Player p) {
        if (Native950Familiars.activeNpc(p) == null || Native950FamiliarStorage.capacity(p) <= 0) return "You need a beast of burden with you to save its preset.";
        State s = read(p);
        s.rows.clear();
        for (Item item : Native950FamiliarStorage.contents(p)) {
            if (item == null) continue;
            boolean merged = false;
            if (stackable(item.getId())) for (int i = 0; i < s.rows.size(); i++) if (s.rows.get(i).getId() == item.getId()) {
                s.rows.set(i, new Item(item.getId(), (int) Math.min((long) s.rows.get(i).getAmount() + item.getAmount(), Integer.MAX_VALUE))); merged = true; break; }
            if (!merged && s.rows.size() < SLOTS) s.rows.add(new Item(item.getId(), item.getAmount()));
        }
        s.saved = true;
        return store(p, s);
    }

    static String reset(Player p) { State s = read(p); s.saved = false; s.rows.clear(); return store(p, s); }

    /** Remove a saved selector without moving either the live familiar or the following preview slots. */
    static String remove(Player p, int slot, int id) {
        State s = read(p);
        if (!s.saved || slot < 0 || slot >= s.rows.size() || s.rows.get(slot) == null || s.rows.get(slot).getId() != id)
            return "That preset slot has changed.";
        s.rows.set(slot, null);
        return store(p, s);
    }

    /** The shared preset grid has 32 slots when the beast of burden preset is selected. */
    static String slotFromBackpack(Player p, int backpackSlot, int id, int slot) {
        if (slot < 0 || slot >= SLOTS) return "That is not a preset slot.";
        Item item = backpackSlot >= 0 && backpackSlot < 28 ? p.getInventory().getItem(backpackSlot) : null;
        if (item == null || item.getId() != id) return "The item in that slot has changed.";
        if (!Native950Familiars.ordinary(item)) return "Your familiar will not carry a modified item.";
        if (!Native950Banking.bankable(Native950CacheItems.definition(id))) return "Your familiar will not carry that item.";
        State s = read(p);
        while (s.rows.size() <= slot) s.rows.add(null);
        s.rows.set(slot, new Item(id, item.getAmount())); s.saved = true;
        return store(p, s);
    }

    /**
     * Deposits what the familiar carries, then withdraws the saved rows onto it (what is missing is listed, a stack that
     * is short is taken in full leaving a placeholder). Null on success.
     */
    static String load(Player p, BooleanSupplier bankAvailable) {
        State s = read(p);
        if (!s.saved) return "You have not saved a beast of burden preset yet.";
        if (Native950Familiars.activeNpc(p) == null || Native950FamiliarStorage.capacity(p) <= 0) return "You need a beast of burden with you to load its preset.";
        if (bankAvailable != null && !bankAvailable.getAsBoolean()) return "That bank preset is not available here.";
        if (!Native950FamiliarStorage.contents(p).isEmpty()) {
            Native950FamiliarStorage.depositToBank(p);
            if (!Native950FamiliarStorage.contents(p).isEmpty()) return "Your beast of burden could not empty itself into your bank.";
        }
        List<Native950Containers.PresetItem> missing = new ArrayList<>();
        List<Item> bag = Native950FamiliarStorage.live(p);
        int capacity = Native950FamiliarStorage.capacity(p);
        for (Item want : s.rows) {
            if (want == null) continue;
            int moved = take(p, bag, capacity, want.getId(), want.getAmount());
            if (moved < want.getAmount()) missing.add(new Native950Containers.PresetItem(want.getId(), want.getAmount() - moved, null));
        }
        p.getBank().refreshItems();
        Native950BankPresets.reportMissing(p, missing);
        return null;
    }

    private static boolean stackable(int id) { ItemDefinitions d = Native950CacheItems.definition(id); return d != null && (d.stackable == 1 || d.noted); }

    /** One saved row from the bank onto the familiar; returns the amount moved. */
    private static int take(Player p, List<Item> bag, int capacity, int id, int wanted) {
        Item[] rows = p.getBank().bankTabs[0];
        int slot = -1;
        for (int i = 0; i < rows.length; i++) if (rows[i] != null && rows[i].getId() == id && rows[i].getAmount() > 0 && Native950ItemState.capture(rows[i]).isEmpty()) { slot = i; break; }
        if (slot < 0) return 0;
        Item row = rows[slot];
        if (Native950FamiliarStorage.refusal(p, row) != null) return 0;
        boolean stack = stackable(id);
        int moved;
        if (stack) {
            int at = -1;
            for (int i = 0; i < bag.size(); i++) if (bag.get(i).getId() == id) { at = i; break; }
            if (at < 0 && bag.size() >= capacity) return 0;
            long room = at < 0 ? Integer.MAX_VALUE : (long) Integer.MAX_VALUE - bag.get(at).getAmount();
            moved = (int) Math.min(Math.min(wanted, row.getAmount()), room);
            if (moved <= 0) return 0;
            if (at < 0) bag.add(new Item(id, moved)); else bag.set(at, new Item(id, bag.get(at).getAmount() + moved));
        } else {
            moved = (int) Math.min(Math.min(wanted, row.getAmount()), Math.max(0, capacity - bag.size()));
            for (int i = 0; i < moved; i++) bag.add(new Item(id, 1));
        }
        if (moved <= 0) return 0;
        if (moved >= row.getAmount()) {
            // A short stack leaves a placeholder (wiki "Bank preset"); an exact one follows the placeholder toggle.
            if (moved < wanted || p.getBank().isLeavePlaceHolders()) rows[slot] = new Item(id, 0);
            else {
                Item[] next = new Item[rows.length - 1];
                System.arraycopy(rows, 0, next, 0, slot);
                System.arraycopy(rows, slot + 1, next, slot, rows.length - slot - 1);
                p.getBank().bankTabs = new Item[][]{next};
            }
        } else rows[slot] = new Item(id, row.getAmount() - moved);
        return moved;
    }
}
