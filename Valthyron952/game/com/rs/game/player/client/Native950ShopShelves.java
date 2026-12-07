package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.utils.Utils;
import com.rs.utils.data.parsers.misc.ShopsDataParser;
import com.rs.utils.data.parsers.misc.pojos.ShopItem;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Feature tag <b>20</b>: a native player's personalised shop shelves, saved with the character.
 *
 * <h2>Why they are saved</h2>
 * Stock is personalised per player (wiki "Shop": "Nearly every store's stock is unique to each
 * player", 2 September 2009), and the wiki is explicit that the shelf lives on the <b>clock</b>, not
 * on the session: a general store "converges towards the default stock by 1% of the number of items
 * (with a minimum of 1 item) each minute, <i>based on the in-game clock (not based on when you sell
 * the items to the store)</i>" ("General stores"), and the rows that refresh at the daily reset do
 * so "even without logging out" ("Shop"), which is written as the notable case because the ordinary
 * one is that it happens while the player is away. A shelf that only existed in memory would hand
 * every player a full shop by logging out and back in, which is the exact abuse personalised stock
 * was introduced to end, so this block persists it and lets the clock run while they are gone.
 *
 * <h2>What is saved</h2>
 * Only the difference from the store's base stock: for each shelf, the store key and the rows whose
 * quantity differs, plus the items a player sold into a general store's free slots. A shelf back at
 * base is not saved at all, so an ordinary character stores nothing.
 *
 * <h2>Bounds</h2>
 * At most {@link #MAX_SHELVES} shelves, {@link #MAX_ROWS} rows each and {@link #MAX_BYTES} bytes in
 * the field (the envelope allows 16,384); the most recently used shelves are written first and the
 * rest are dropped, which simply restores them at base stock. Every field is range-checked on the
 * way in and a malformed block is refused whole, never partially applied.
 *
 * <h2>Catching up</h2>
 * On restore the restock the player missed is applied: one 1%-a-minute step per elapsed minute, and
 * daily additions for verified weekly rows and a refresh for other daily rows. Beyond
 * {@link #MAX_CATCHUP_MINUTES} ordinary steps are capped; paced rows use absolute anchors so
 * partial intervals survive relogging and long absences do not prematurely refill their stock.
 */
public final class Native950ShopShelves {

    /** Next free optional feature tag: 17 quick prayers, 18 action bar, 19 potion timers. */
    public static final int TAG = 21;

    /**
     * Version3 adds per-row real-time restock anchors. Versions1/2 remain readable; version2
     * was introduced in round6. Its number marks which store layout
     * the saved slot indexes refer to. Round 6 moved free samples, fork handles and withheld rows out
     * of 34 stores and returned paid rows to them, so a version-1 block's slot numbers for one of those
     * stores ({@link Native950ShopEconomy#relaidInRound6}) name other rows now and are dropped on
     * restore - the shelf simply comes back at base stock, as after a restart.
     */
    static final int VERSION = 3, LAYOUT_BEFORE_ROUND6 = 1, LAYOUT_ROUND6 = 2;
    /**
     * The field is capped well under the envelope's 16,384-byte field limit and its 24,576-byte
     * total, because every other optional feature shares that total; a shelf that does not fit is
     * dropped and simply comes back at base stock.
     */
    public static final int MAX_SHELVES = 48, MAX_ROWS = 64, MAX_BYTES = 4096;

    /** Bound on ordinary convergence work; paced rows separately use their real elapsed intervals. */
    public static final int MAX_CATCHUP_MINUTES = 7 * 24 * 60;

    static final long MINUTE_MILLIS = 60_000L;

    private Native950ShopShelves() { }

    /** One store's saved difference from its base stock. */
    static final class Saved {
        final int shopKey;
        final int[] mainSlots, mainAmounts;
        final int[] generalSlots, generalItems, generalAmounts;
        final int[] pacedSlots;final long[] pacedAt;
        Saved(int shopKey, int[] mainSlots, int[] mainAmounts, int[] generalSlots, int[] generalItems, int[] generalAmounts, int[] pacedSlots, long[] pacedAt) {
            this.shopKey = shopKey; this.mainSlots = mainSlots; this.mainAmounts = mainAmounts;
            this.generalSlots = generalSlots; this.generalItems = generalItems; this.generalAmounts = generalAmounts;
            this.pacedSlots=pacedSlots;this.pacedAt=pacedAt;
        }
        int rows() { return mainSlots.length + generalSlots.length; }
    }

    // ------------------------------------------------------------------ capture

    /** The player's shelves as a bounded saved block, or null when every shelf is at base stock. */
    public static byte[] capture(Player player) {
        if (player == null || !player.isNative950()) return null;
        List<Native950ShopStock.Shelf> shelves = Native950ShopStock.shelvesOf(player);
        if (shelves.isEmpty()) return null;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(256);
        List<Saved> saved = new ArrayList<Saved>();
        long now=Utils.currentTimeMillis(),savedAt=now;
        for (Native950ShopStock.Shelf shelf : shelves) {
            shelf.refreshPending |= Native950ShopStock.advanceDaily(shelf,Math.floorDiv(now,Native950ShopRestock.DAY_MILLIS));
            for(int slot=0;slot<shelf.main.length;slot++)shelf.refreshPending |= Native950ShopStock.advancePaced(shelf,slot,now);
            // A restored checkpoint may lie beyond a rolled-back clock. Never serialize a receipt behind its own anchor.
            savedAt=Math.max(savedAt,shelf.dailyDay*Native950ShopRestock.DAY_MILLIS);
            for(Long anchor:shelf.pacedAt.values())savedAt=Math.max(savedAt,anchor);
            if (saved.size() >= MAX_SHELVES) break;
            int key = ShopsDataParser.keyOf(shelf.shop);
            if (key < 0) continue;                       // a roster-owned store with no store key
            Saved row = difference(key, shelf);
            if (row == null) continue;
            saved.add(row);
        }
        if (saved.isEmpty()) return null;
        try {
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(VERSION);
            out.writeLong(savedAt);
            int countAt = bytes.size();
            out.writeByte(0);                            // placeholder, rewritten below
            int written = 0;
            for (Saved row : saved) {
                ByteArrayOutputStream one = new ByteArrayOutputStream(64);
                DataOutputStream shelfOut = new DataOutputStream(one);
                shelfOut.writeShort(row.shopKey);
                shelfOut.writeByte(row.mainSlots.length);
                for (int i = 0; i < row.mainSlots.length; i++) {
                    shelfOut.writeByte(row.mainSlots[i]);
                    shelfOut.writeInt(row.mainAmounts[i]);
                }
                shelfOut.writeByte(row.generalSlots.length);
                for (int i = 0; i < row.generalSlots.length; i++) {
                    shelfOut.writeByte(row.generalSlots[i]);
                    shelfOut.writeInt(row.generalItems[i]);
                    shelfOut.writeInt(row.generalAmounts[i]);
                }
                shelfOut.writeByte(row.pacedSlots.length);
                for(int i=0;i<row.pacedSlots.length;i++){shelfOut.writeByte(row.pacedSlots[i]);shelfOut.writeLong(row.pacedAt[i]);}
                shelfOut.flush();
                if (bytes.size() + one.size() > MAX_BYTES) break;
                out.write(one.toByteArray());
                written++;
            }
            out.flush();
            if (written == 0) return null;
            byte[] block = bytes.toByteArray();
            block[countAt] = (byte) written;
            return block;
        } catch (IOException impossible) {
            throw new IllegalStateException("Shop shelf capture failed", impossible);
        }
    }

    /** The rows of one shelf that differ from the store's base stock, or null when none do. */
    private static Saved difference(int key, Native950ShopStock.Shelf shelf) {
        List<Integer> slots = new ArrayList<Integer>(), amounts = new ArrayList<Integer>();
        for (int i = 0; i < shelf.main.length && slots.size() < MAX_ROWS; i++) {
            int base = shelf.shop.nativeBaseAmount(i), amount = shelf.main[i].getAmount();
            if (amount != base) { slots.add(Integer.valueOf(i)); amounts.add(Integer.valueOf(amount)); }
        }
        List<Integer> gSlots = new ArrayList<Integer>(), gItems = new ArrayList<Integer>(), gAmounts = new ArrayList<Integer>();
        if (shelf.general != null)
            for (int i = 0; i < shelf.general.length && gSlots.size() < MAX_ROWS; i++) {
                ShopItem item = shelf.general[i];
                if (item == null || item.getAmount() <= 0) continue;
                gSlots.add(Integer.valueOf(i)); gItems.add(Integer.valueOf(item.getId())); gAmounts.add(Integer.valueOf(item.getAmount()));
            }
        if (slots.isEmpty() && gSlots.isEmpty()) return null;
        List<Integer> pacedSlots=new ArrayList<Integer>();List<Long> anchors=new ArrayList<Long>();
        for(Integer slot:slots){Long anchor=shelf.pacedAt.get(slot);if(anchor!=null){pacedSlots.add(slot);anchors.add(anchor);}}
        long[] pacedAt=new long[anchors.size()];for(int i=0;i<pacedAt.length;i++)pacedAt[i]=anchors.get(i);
        return new Saved(key, ints(slots), ints(amounts), ints(gSlots), ints(gItems), ints(gAmounts),ints(pacedSlots),pacedAt);
    }

    private static int[] ints(List<Integer> values) {
        int[] out = new int[values.size()];
        for (int i = 0; i < out.length; i++) out[i] = values.get(i).intValue();
        return out;
    }

    // ------------------------------------------------------------------ decode

    /** Throws when the block is not a well-formed, in-bounds shelf field. */
    public static void validateSaved(byte[] raw) throws IOException {
        decode(raw);
    }

    /** The saved shelves and the moment they were written, or null when the block is unusable. */
    static Block decode(byte[] raw) throws IOException {
        if (raw == null) return null;
        if (raw.length > MAX_BYTES) throw new IOException("Shop shelf block too large: " + raw.length);
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw));
        int version = in.readUnsignedByte();
        if (version != VERSION && version != LAYOUT_ROUND6 && version != LAYOUT_BEFORE_ROUND6) throw new IOException("Unknown shop shelf version " + version);
        long savedAt = in.readLong();
        if (savedAt < 0) throw new IOException("Negative shop shelf timestamp");
        int count = in.readUnsignedByte();
        if (count < 1 || count > MAX_SHELVES) throw new IOException("Shop shelf count " + count);
        List<Saved> rows = new ArrayList<Saved>(count);
        for (int s = 0; s < count; s++) {
            int key = in.readUnsignedShort();
            int mainCount = in.readUnsignedByte();
            if (mainCount > MAX_ROWS) throw new IOException("Shop shelf row count " + mainCount);
            int[] slots = new int[mainCount], amounts = new int[mainCount];
            for (int i = 0; i < mainCount; i++) {
                slots[i] = in.readUnsignedByte();
                amounts[i] = in.readInt();
                if (amounts[i] < 0) throw new IOException("Negative shop shelf stock");
                if (i > 0 && slots[i] <= slots[i - 1]) throw new IOException("Shop shelf rows out of order");
            }
            int generalCount = in.readUnsignedByte();
            if (generalCount > MAX_ROWS) throw new IOException("Shop shelf general count " + generalCount);
            int[] gSlots = new int[generalCount], gItems = new int[generalCount], gAmounts = new int[generalCount];
            for (int i = 0; i < generalCount; i++) {
                gSlots[i] = in.readUnsignedByte();
                gItems[i] = in.readInt();
                gAmounts[i] = in.readInt();
                if (gItems[i] <= 0 || gAmounts[i] <= 0) throw new IOException("Empty saved general shop row");
                if (i > 0 && gSlots[i] <= gSlots[i - 1]) throw new IOException("Shop shelf general rows out of order");
            }
            int pacedCount=version>=3?in.readUnsignedByte():0;
            if(pacedCount>mainCount)throw new IOException("Too many paced shop rows");
            int[] pacedSlots=new int[pacedCount];long[] pacedAt=new long[pacedCount];
            for(int i=0;i<pacedCount;i++){
                pacedSlots[i]=in.readUnsignedByte();pacedAt[i]=in.readLong();
                if(pacedAt[i]<0||pacedAt[i]>savedAt||java.util.Arrays.binarySearch(slots,pacedSlots[i])<0||i>0&&pacedSlots[i]<=pacedSlots[i-1])
                    throw new IOException("Invalid paced shop row");
            }
            rows.add(new Saved(key, slots, amounts, gSlots, gItems, gAmounts,pacedSlots,pacedAt));
        }
        if (in.available() != 0) throw new IOException("Trailing bytes in the shop shelf block");
        return new Block(version, savedAt, rows);
    }

    /** A decoded field. */
    static final class Block {
        final int version;
        final long savedAt;
        final List<Saved> shelves;
        Block(int version, long savedAt, List<Saved> shelves) { this.version = version; this.savedAt = savedAt; this.shelves = shelves; }
    }

    // ------------------------------------------------------------------ restore

    /** Rebuilds the player's shelves from a saved block and runs the restock they missed. */
    public static void restore(Player player, byte[] raw) {
        if (player == null || !player.isNative950()) return;
        Native950ShopStock.forget(player);
        Block block;
        try { block = decode(raw); }
        catch (IOException corrupt) {
            System.out.println("[Valthyron952] Saved shop shelves refused: " + corrupt.getMessage());
            return;
        }
        if (block == null) return;
        long now = Utils.currentTimeMillis();
        long elapsed = Math.max(0L, now - block.savedAt);
        int minutes = (int) Math.min((long) MAX_CATCHUP_MINUTES + 1, elapsed / MINUTE_MILLIS);
        int days = (int) Math.max(0L, Math.min(7L, Math.floorDiv(now, Native950ShopRestock.DAY_MILLIS)
                - Math.floorDiv(block.savedAt, Native950ShopRestock.DAY_MILLIS)));
        // Ordinary steps are bounded; paced rows can take longer than seven days and use their saved anchors.
        for (Saved saved : block.shelves) {
            ShopViewer shop = ShopsDataParser.viewerFor(saved.shopKey);
            if (shop == null) continue;
            // A store the wiki keeps shared across the world (the Milk Shop) has one shelf that
            // belongs to nobody, so a character's saved rows must not be written into it. Blocks
            // saved before that store became shared still name it; they are dropped here.
            if (Native950ShopRestock.sharedStock(shop)) continue;
            // Round 6: a pre-round-6 block's slot numbers for a re-laid-out store name other rows now.
            if (block.version == LAYOUT_BEFORE_ROUND6 && Native950ShopEconomy.relaidInRound6(saved.shopKey)) continue;
            Native950ShopStock.Shelf shelf = Native950ShopStock.shelf(player, shop);
            for (int i = 0; i < saved.mainSlots.length; i++) {
                int slot = saved.mainSlots[i];
                if (slot >= shelf.main.length) continue;
                shelf.main[slot].setAmount(saved.mainAmounts[i]);
                if(saved.mainAmounts[i]<shop.nativeBaseAmount(slot)&&Native950ShopRestock.pacedMinutes(shop,shelf.main[slot].getId())>0){
                    int at=java.util.Arrays.binarySearch(saved.pacedSlots,slot);
                    // Old layouts have no partial interval evidence; resume conservatively from their checkpoint.
                    shelf.pacedAt.put(slot,at<0?block.savedAt:saved.pacedAt[at]);
                }
            }
            Native950ShopCurrencies.Family family = Native950ShopCurrencies.of(shop.nativeCurrency());
            if (shelf.general != null && family != null)
                for (int i = 0; i < saved.generalSlots.length; i++) {
                    int slot = saved.generalSlots[i];
                    if (slot >= shelf.general.length) continue;
                    shelf.general[slot] = new ShopItem(saved.generalItems[i], saved.generalAmounts[i],
                            family.buyPrice(saved.generalItems[i]), false);
                }
            Native950ShopStock.catchUp(shelf, minutes, days);
            shelf.dailyDay=Math.max(Math.floorDiv(now,Native950ShopRestock.DAY_MILLIS),Math.floorDiv(block.savedAt,Native950ShopRestock.DAY_MILLIS));
        }
    }
}
