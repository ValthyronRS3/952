package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.utils.data.parsers.misc.pojos.ShopItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Personalised shop shelves for native players, and the one restock task that moves them.
 *
 * <p>Wiki "Shop": since 2 September 2009 "nearly every store's stock is unique to each player";
 * buying or selling leaves other players' quantities unchanged. The 910 {@code ShopViewer} keeps
 * one shared stock per store, so every native player gets a shelf of their own here, keyed by
 * account name and store identity (ironman stores are separate {@code ShopViewer} instances
 * already). Legacy (910) players keep using the shared stock and the 910 restock. The one store
 * the wiki exempts from personalised stock, the Milk Shop, is keyed by {@link #SHARED_OWNER}
 * instead, so every native player trades against the same rows.
 *
 * <p>Restock, wiki "General stores": stock "converges towards the default stock by 1% of the
 * number of items (with a minimum of 1 item) each minute, based on the in-game clock". Every
 * {@link #RESTOCK_TICKS} ticks (100 ticks = 60 s) a slot below its base rises by max(1, base/100),
 * one above its base falls by max(1, excess/100), and an item a player sold into a general store's
 * free slots decays by max(1, count/100) until it is gone. The exceptions the wiki states are in
 * {@link Native950ShopRestock}: rune and broad-arrowhead ROWS, and ten whole STORES, reset at the
 * daily boundary instead of creeping.
 *
 * <p>Personal shelves are persisted through Native950ShopShelves. A shelf is dropped once it is back at
 * base with no sold items and nobody viewing it, and the counts are capped so the map cannot grow
 * without bound. World thread only.
 */
public final class Native950ShopStock {

    /** One minute of the in-game clock. */
    static final int RESTOCK_TICKS = 100;

    /** Bounds on live shelves: per player and in total; the least recently touched idle shelf goes first. */
    static final int PLAYER_SHELVES = 48, TOTAL_SHELVES = 8192;

    /**
     * The owner key of a shelf the whole world shares. Wiki "Shop": the personalised-stock update
     * "does not apply to the Milk Shop as the shop's stock is still shared amongst all players on a
     * given world", so that store gets one shelf under this key instead of one per character. No
     * account can own it - a username is never empty - so it is never saved, never restored and
     * never dropped by {@link #forget}.
     */
    static final String SHARED_OWNER = "";

    /** One player's copy of one store. */
    static final class Shelf {
        final ShopViewer shop;
        final String owner;
        final ShopItem[] main, general;
        Player viewer;
        long touched;
        boolean refreshPending;
        long dailyDay=Native950ShopRestock.currentDay();
        final Map<Integer,Long> pacedAt=new HashMap<Integer,Long>();
        Shelf(ShopViewer shop, String owner) {
            this.shop = shop; this.owner = owner;
            ShopItem[] base = shop.getMainStock();
            main = new ShopItem[base.length];
            for (int i = 0; i < base.length; i++)
                main[i] = new ShopItem(base[i].getId(), shop.nativeBaseAmount(i), base[i].getPrice(), base[i].isNoBuyback());
            int free = shop.getStoreSize() - base.length;
            general = free > 0 ? new ShopItem[free] : null;
        }
        /**
         * True while the recorded viewer really still has this store on screen. A logout whose
         * close event never runs (interfaces locked) or a close event another feature replaced
         * would otherwise leave {@code viewer} set for ever, pinning the shelf and the Player.
         */
        boolean observed() {
            Player p = viewer;
            return p != null && !p.hasFinished() && shop.nativeViewing(p);
        }
        boolean idle() {
            if (observed()) return false;
            for (int i = 0; i < main.length; i++) if (main[i].getAmount() != shop.nativeBaseAmount(i)) return false;
            if (general != null) for (ShopItem item : general) if (item != null) return false;
            return true;
        }
    }

    private static final Map<ShopViewer, Map<String, Shelf>> SHELVES = new IdentityHashMap<ShopViewer, Map<String, Shelf>>();
    private static int total;
    private static long clock;
    private static boolean scheduled;
    private static int cycles;

    private Native950ShopStock() { }

    private static String owner(Player player) { return player.getUsername().toLowerCase(); }

    /** The shelf key for this player at this store: the account, or {@link #SHARED_OWNER}. */
    private static String owner(Player player, ShopViewer shop) {
        return Native950ShopRestock.sharedStock(shop) ? SHARED_OWNER : owner(player);
    }

    /** This player's shelf for the store, created from the store's base stock on first use. */
    static synchronized Shelf shelf(Player player, ShopViewer shop) {
        Map<String, Shelf> perPlayer = SHELVES.get(shop);
        if (perPlayer == null) SHELVES.put(shop, perPlayer = new HashMap<String, Shelf>());
        String owner = owner(player, shop);
        Shelf shelf = perPlayer.get(owner);
        if (shelf == null) {
            if (total >= TOTAL_SHELVES) evictIdle();
            if (playerShelves(owner) >= PLAYER_SHELVES) evictIdle(owner);
            perPlayer.put(owner, shelf = new Shelf(shop, owner));
            total++;
        }
        shelf.touched = ++clock;
        return shelf;
    }

    private static int playerShelves(String owner) {
        int count = 0;
        for (Map<String, Shelf> perPlayer : SHELVES.values()) if (perPlayer.containsKey(owner)) count++;
        return count;
    }

    /**
     * Drops the least recently touched idle shelf (of {@code owner} when given); when none is idle,
     * the least recently touched shelf nobody is viewing (it simply comes back at base stock, which
     * is what a restart does to every shelf). A shelf on screen is never dropped.
     */
    private static void evictIdle(String owner) {
        Shelf oldest = null;
        for (int pass = 0; pass < 2 && oldest == null; pass++)
            for (Map<String, Shelf> perPlayer : SHELVES.values())
                for (Shelf shelf : perPlayer.values())
                    if (!shelf.observed() && (pass == 1 || shelf.idle()) && (owner == null || shelf.owner.equals(owner)) && (oldest == null || shelf.touched < oldest.touched)) oldest = shelf;
        if (oldest != null) remove(oldest);
    }
    private static void evictIdle() { evictIdle(null); }

    private static void remove(Shelf shelf) {
        Map<String, Shelf> perPlayer = SHELVES.get(shelf.shop);
        if (perPlayer != null && perPlayer.remove(shelf.owner) != null) total--;
        if (perPlayer != null && perPlayer.isEmpty()) SHELVES.remove(shelf.shop);
    }

    public static ShopItem stock(Player player, ShopViewer shop, int slot) {
        if (slot < 0 || slot >= shop.getStoreSize()) return null;
        Shelf shelf = shelf(player, shop);
        return slot < shelf.main.length ? shelf.main[slot] : shelf.general == null ? null : shelf.general[slot - shelf.main.length];
    }

    public static void setStock(Player player, ShopViewer shop, int slot, ShopItem item) {
        Shelf shelf = shelf(player, shop);
        if (slot < shelf.main.length) { if (item != null) {
            if(Native950ShopRestock.pacedMinutes(shop,item.getId())>0){
                if(item.getAmount()>=shop.nativeBaseAmount(slot))shelf.pacedAt.remove(slot);
                else if(!shelf.pacedAt.containsKey(slot))shelf.pacedAt.put(slot,com.rs.utils.Utils.currentTimeMillis());
            }
            shelf.main[slot] = item;
        } }
        else if (shelf.general != null) shelf.general[slot - shelf.main.length] = item;
    }

    /** The slot a sale of {@code itemId} lands in: its own row, else a free general slot; -1 when the shop cannot take it. */
    public static int saleSlot(Player player, ShopViewer shop, int itemId) {
        Shelf shelf = shelf(player, shop);
        for (int i = 0; i < shelf.main.length; i++) if (shelf.main[i].getId() == itemId) return i;
        if (shelf.general != null) {
            for (int i = 0; i < shelf.general.length; i++) if (shelf.general[i] != null && shelf.general[i].getId() == itemId) return shelf.main.length + i;
            for (int i = 0; i < shelf.general.length; i++) if (shelf.general[i] == null) return shelf.main.length + i;
        }
        return -1;
    }

    /** The shelf as one array in stock-grid order (nulls for empty general slots). */
    public static ShopItem[] view(Player player, ShopViewer shop) {
        Shelf shelf = shelf(player, shop);
        ShopItem[] out = new ShopItem[shop.getStoreSize()];
        System.arraycopy(shelf.main, 0, out, 0, shelf.main.length);
        if (shelf.general != null) System.arraycopy(shelf.general, 0, out, shelf.main.length, shelf.general.length);
        return out;
    }

    /** Called when a native player's shop screen is built: the shelf follows the live viewer. */
    public static void opened(Player player, ShopViewer shop) {
        if (player == null || !player.isNative950()) return;
        shelf(player, shop).viewer = player;
        ensureScheduled();
    }

    /** Called from the store's close event; the shelf keeps restocking, unobserved. */
    public static void closed(Player player, ShopViewer shop) {
        if (player == null || !player.isNative950()) return;
        synchronized (Native950ShopStock.class) {
            Map<String, Shelf> perPlayer = SHELVES.get(shop);
            Shelf shelf = perPlayer == null ? null : perPlayer.get(owner(player, shop));
            if (shelf != null && shelf.viewer == player) shelf.viewer = null;
        }
    }

    /** Registers the restock task once per JVM; the task allocates nothing per tick. */
    static synchronized void ensureScheduled() {
        if (scheduled) return;
        scheduled = true;
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() { cycle(); }
        }, RESTOCK_TICKS - 1, RESTOCK_TICKS - 1);
    }

    /**
     * One minute's movement: 1% of the quantity it is measured against, at least 1 item. The
     * caller chooses that quantity, because the wiki's "1% of the number of items" is the base
     * stock a row is refilling towards, the excess a row above its base sheds, and the count of a
     * sold-in item that is decaying away.
     */
    static int step(int quantity) { return Math.max(1, quantity / 100); }

    /** One restock minute over every shelf; returns how many shelves changed. Live viewers get their stock re-sent. */
    static int cycle() {
        List<Shelf> changed = new ArrayList<Shelf>();
        // Wiki "Shop": rune and broad-arrowhead rows refresh at the daily reset rather than creeping.
        Native950ShopRestock.consumeElapsedDays();
        long day=Native950ShopRestock.currentDay();
        long now=com.rs.utils.Utils.currentTimeMillis();
        synchronized (Native950ShopStock.class) {
            cycles++;
            for (Iterator<Map<String, Shelf>> stores = SHELVES.values().iterator(); stores.hasNext(); ) {
                Map<String, Shelf> perPlayer = stores.next();
                for (Iterator<Shelf> shelves = perPlayer.values().iterator(); shelves.hasNext(); ) {
                    Shelf shelf = shelves.next();
                    // Drop a viewer that has gone (logout, or a close event another feature replaced)
                    // so the shelf becomes evictable again and the Player is not retained.
                    if (shelf.viewer != null && !shelf.observed()) shelf.viewer = null;
                    boolean moved = shelf.refreshPending;
                    shelf.refreshPending=false;
                    moved |= advanceDaily(shelf,day);
                    // Wiki "Shop", 26 June 2017: some stores reset their WHOLE stock at 00:00 game
                    // time rather than creeping; every row of such a store follows the daily rule.
                    boolean storeDaily = Native950ShopRestock.refreshesDailyStore(shelf.shop);
                    for (int i = 0; i < shelf.main.length; i++) {
                        int base = shelf.shop.nativeBaseAmount(i), current = shelf.main[i].getAmount();
                        if (current == base) continue;
                        int weekly = Native950WeeklyShopStock.next(shelf.shop, shelf.main[i].getId(), current, base, 0);
                        if (weekly >= 0) {
                            if (weekly != current) { shelf.main[i].setAmount(weekly); moved = true; }
                            continue;
                        }
                        if(Native950ShopRestock.pacedMinutes(shelf.shop,shelf.main[i].getId())>0){
                            if(advancePaced(shelf,i,now))moved=true;
                            continue;
                        }
                        if (storeDaily || Native950ShopRestock.refreshesDaily(shelf.shop,shelf.main[i].getId())) {
                            // "Refresh based on daily reset rather than slowly restock": the row does
                            // not creep between resets, and the reset puts it straight back to base.
                            // The per-shelf day receipt above already applied any due reset.
                            continue;
                        }
                        if (current < base) { shelf.main[i].setAmount(Math.min(base, current + step(base))); moved = true; }
                        else { shelf.main[i].setAmount(Math.max(base, current - step(current - base))); moved = true; }
                    }
                    if (shelf.general != null)
                        for (int i = 0; i < shelf.general.length; i++) {
                            ShopItem item = shelf.general[i];
                            if (item == null) continue;
                            int left = item.getAmount() - step(item.getAmount());
                            if (left <= 0) shelf.general[i] = null; else item.setAmount(left);
                            moved = true;
                        }
                    if (moved) changed.add(shelf);
                    else if (shelf.idle()) { shelves.remove(); total--; }
                }
                if (perPlayer.isEmpty()) stores.remove();
            }
        }
        for (Shelf shelf : changed) {
            Player viewer = shelf.viewer;
            if (viewer == null || viewer.hasFinished() || !shelf.shop.nativeViewing(viewer) || viewer.getRealChannel() == null || !viewer.getRealChannel().isActive()) continue;
            shelf.shop.sendStore(viewer);
        }
        // Round 6: a free sample the clock restored reappears on an open screen too.
        Native950FreeSamples.refreshViewers();
        return changed.size();
    }

    /** This player's live shelves, most recently touched first; used by the saved block (Native950ShopShelves.TAG). */
    static synchronized List<Shelf> shelvesOf(Player player) {
        List<Shelf> out = new ArrayList<Shelf>();
        if (player == null || !player.isNative950()) return out;
        String owner = owner(player);
        for (Map<String, Shelf> perPlayer : SHELVES.values()) {
            Shelf shelf = perPlayer.get(owner);
            if (shelf != null) out.add(shelf);
        }
        java.util.Collections.sort(out, new java.util.Comparator<Shelf>() {
            public int compare(Shelf a, Shelf b) { return Long.compare(b.touched, a.touched); }
        });
        return out;
    }

    /** Drops every shelf this account holds; a relogin restores them from the saved block. */
    static synchronized void forget(Player player) {
        if (player == null) return;
        String owner = owner(player);
        for (Iterator<Map<String, Shelf>> stores = SHELVES.values().iterator(); stores.hasNext(); ) {
            Map<String, Shelf> perPlayer = stores.next();
            if (perPlayer.remove(owner) != null) total--;
            if (perPlayer.isEmpty()) stores.remove();
        }
    }

    /**
     * The restock a shelf missed while its owner was away: {@code minutes} of the 1%-a-minute rule,
     * and a straight refresh to base for the daily rows when the reset was crossed.
     */
    static synchronized void catchUp(Shelf shelf, int minutes, boolean dailyReset) {
        catchUp(shelf, minutes, dailyReset ? 1 : 0);
    }

    static synchronized void catchUp(Shelf shelf, int minutes, int days) {
        if (shelf == null || minutes < 0) return;
        boolean dailyReset = days > 0;
        boolean storeDaily = Native950ShopRestock.refreshesDailyStore(shelf.shop);
        for (int i = 0; i < shelf.main.length; i++) {
            int base = shelf.shop.nativeBaseAmount(i);
            int weekly = Native950WeeklyShopStock.next(shelf.shop, shelf.main[i].getId(), shelf.main[i].getAmount(), base, days);
            if (weekly >= 0) { shelf.main[i].setAmount(weekly); continue; }
            if(Native950ShopRestock.pacedMinutes(shelf.shop,shelf.main[i].getId())>0){advancePaced(shelf,i,com.rs.utils.Utils.currentTimeMillis());continue;}
            if (storeDaily || Native950ShopRestock.refreshesDaily(shelf.shop,shelf.main[i].getId())) {
                if (dailyReset) shelf.main[i].setAmount(base);
                continue;
            }
            int current = shelf.main[i].getAmount();
            for (int m = 0; m < minutes && current != base; m++)
                current = current < base ? Math.min(base, current + step(base)) : Math.max(base, current - step(current - base));
            shelf.main[i].setAmount(current);
        }
        shelf.dailyDay=Math.max(shelf.dailyDay,Native950ShopRestock.currentDay());
        if (shelf.general == null) return;
        for (int i = 0; i < shelf.general.length; i++) {
            ShopItem item = shelf.general[i];
            if (item == null) continue;
            int left = item.getAmount();
            for (int m = 0; m < minutes && left > 0; m++) left -= step(left);
            if (left <= 0) shelf.general[i] = null; else item.setAmount(left);
        }
    }

    /** Settling at capture prevents a midnight save losing a day; a restored shelf cannot receive it twice. */
    static boolean advanceDaily(Shelf shelf,long day){
        if(day<=shelf.dailyDay)return false;int days=(int)Math.min(7L,day-shelf.dailyDay);boolean moved=false;
        boolean daily=Native950ShopRestock.refreshesDailyStore(shelf.shop);
        for(int i=0;i<shelf.main.length;i++){
            ShopItem row=shelf.main[i];int before=row.getAmount(),base=shelf.shop.nativeBaseAmount(i);
            int after=Native950WeeklyShopStock.next(shelf.shop,row.getId(),before,base,days);
            if(after<0&&Native950ShopRestock.pacedMinutes(shelf.shop,row.getId())<=0&&(daily||Native950ShopRestock.refreshesDaily(shelf.shop,row.getId())))after=base;
            if(after>=0&&after!=before){row.setAmount(after);moved=true;}
        }
        shelf.dailyDay=day;return moved;
    }

    /** No elapsed time is banked at full stock, and a clock rollback cannot repeat an interval. */
    static boolean advancePaced(Shelf shelf,int slot,long now){
        int minutes=Native950ShopRestock.pacedMinutes(shelf.shop,shelf.main[slot].getId());if(minutes<=0)return false;
        int current=shelf.main[slot].getAmount(),base=shelf.shop.nativeBaseAmount(slot);
        if(current>=base){shelf.pacedAt.remove(slot);return false;}
        Long anchor=shelf.pacedAt.get(slot);if(anchor==null){shelf.pacedAt.put(slot,now);return false;}
        if(now<=anchor)return false;
        long interval=minutes*60000L,count=(now-anchor)/interval;if(count==0)return false;
        int next=(int)Math.min((long)base,current+count);shelf.main[slot].setAmount(next);
        if(next==base)shelf.pacedAt.remove(slot);else shelf.pacedAt.put(slot,anchor+count*interval);
        return next!=current;
    }
    static void advancePaced(Shelf shelf,long now){for(int i=0;i<shelf.main.length;i++)advancePaced(shelf,i,now);}

    /** Diagnostics for tests. */
    static synchronized int shelves() { return total; }
    /** True while the player has a shelf for the store (tests; never creates one). */
    static synchronized boolean has(Player player, ShopViewer shop) { Map<String, Shelf> perPlayer = SHELVES.get(shop); return perPlayer != null && perPlayer.containsKey(owner(player, shop)); }
    static synchronized int cyclesRun() { return cycles; }
    static synchronized boolean scheduled() { return scheduled; }

    /** Forgets every shelf (tests). The scheduled task stays registered. */
    static synchronized void reset() { SHELVES.clear(); total = 0; }
}
