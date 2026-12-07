package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.Locale;

/**
 * SKILLS11P2 summoning: scrolls stored on the familiar and the autofire interval.
 * <ul>
 * <li>[[Summoning scrolls]]: "Summoning scrolls can be automatically used by the familiar by using their respective scrolls
 * on them to store up to 500 scrolls, and then setting the autofire rate ... A 0 indicates never". "If a familiar despawns
 * or dies while holding summoning scrolls, the scrolls will appear in the player's inventory. If the player's inventory is
 * full, the scrolls will teleport to the bank."</li>
 * <li>Every scroll page: "A maximum of 500 scrolls can be used on the familiar to both store the scrolls and allow the
 * familiar to automatically cast the special move. Scrolls can be freely taken or stored on the summoning familiar
 * interface."</li>
 * <li>[[Follower details]] Autofire button: "Sets the autofire rate ... based on seconds. You can input 0-30 seconds, with 0
 * turning autofire off. For the fastest autofire, players should enter 1." The Cast button: "Casts a familiar's special move,
 * provided the respective scroll is stored in the player's inventory ... Scrolls can also be stored in familiars".</li>
 * <li>[[Summoning]] update history (14 June 2021): "All Familiars except Spirit Pack and Prayer Pigs may now store their
 * respective scrolls"; "Some Familiars can no longer have their auto-fire set".</li>
 * <li>Which familiars autofire, and how: the wiki's {{Infobox Summoning familiar}} "autofire" field (Bucket
 * infobox_familiar, fetched 29 Sep 2026): "familiar attacks", "seconds" or "none" - see {@link #mode}.</li>
 * </ul>
 * State (tag 115, the Summoning range): version 1, scroll id (int), stored count (short), autofire seconds (byte). It is
 * item custody and survives logout with the familiar (the familiar snapshot already persists).
 */
public final class Native950FamiliarScrollStore {
    private Native950FamiliarScrollStore() { }

    public static final int TAG = 115;
    /** [[Summoning scrolls]]: "store up to 500 scrolls". */
    public static final int MAX_STORED = 500;
    /** [[Follower details]]: "You can input 0-30 seconds, with 0 turning autofire off." */
    public static final int MAX_AUTOFIRE_SECONDS = 30;
    /** Slot sentinel: the scroll comes from the familiar's store rather than the backpack. */
    public static final int STORED = -2;

    public enum Mode { NONE, FAMILIAR_ATTACKS, SECONDS }

    /**
     * Autofire mode per scroll, from each familiar's {{Infobox Summoning familiar}} "autofire" field (Bucket
     * infobox_familiar, 29 Sep 2026). "seconds": Tireless Run, Unburden, Fruitfall, Bone Conjure, Fish Rain, Dig for Soil,
     * Herbcall, Siphon Self, Egg Spawn. "familiar attacks": every combat scroll of a fighting familiar (Dreadfowl Strike ...
     * Annihilate) and Famine (PvP-only, not built here). Every other scroll: "none".
     */
    public static Mode mode(int scroll) {
        switch (scroll) {
            case 12441: case 12431: case 12423: case 52827: case 12424: case 60474: case 12422: case 31332: case 12428:
                return Mode.SECONDS;
            case 12445: case 12460: case 12838: case 12461: case 12462: case 12463: case 12464: case 12465: case 12466:
            case 12825: case 12828: case 34146: case 12459: case 12839: case 12446: case 12447: case 12448: case 12458:
            case 12454: case 12453: case 12836: case 12840: case 12835: case 12455: case 12468: case 12467: case 12452:
            case 12451: case 12449: case 12450: case 12841: case 12831: case 12457: case 12456: case 12837: case 12832:
            case 31401: case 12833:
                return Mode.FAMILIAR_ATTACKS; // Famine (12830, "familiar attacks") is PvP-only and not built, so it cannot autofire here
            default:
                return Mode.NONE; // includes Explode (giant chinchompa) and Rise From the Ashes (phoenix): autofire "none"
        }
    }

    // ---- state ------------------------------------------------------------------------------------
    static byte[] raw(Player p) { return p == null ? null : Native950FeatureState.stored(p).get(TAG); }
    public static int scroll(Player p) { byte[] r = raw(p); return r == null || !validSaved(r) ? 0 : readInt(r, 1); }
    public static int stored(Player p) { byte[] r = raw(p); return r == null || !validSaved(r) ? 0 : ((r[5] & 255) << 8) | (r[6] & 255); }
    public static int autofireSeconds(Player p) { byte[] r = raw(p); return r == null || !validSaved(r) ? 0 : r[7]; }
    private static void write(Player p, int scroll, int count, int seconds) {
        if (count <= 0) { scroll = 0; count = 0; }
        Native950FeatureState.put(p, TAG, scroll == 0 && seconds == 0 ? null
                : new byte[]{1, (byte) (scroll >>> 24), (byte) (scroll >>> 16), (byte) (scroll >>> 8), (byte) scroll,
                        (byte) (count >>> 8), (byte) count, (byte) seconds});
    }
    private static int readInt(byte[] r, int at) { return ((r[at] & 255) << 24) | ((r[at + 1] & 255) << 16) | ((r[at + 2] & 255) << 8) | (r[at + 3] & 255); }
    /** Tag 115 payload: 8 bytes, version 1; count 0-500 (0 only with no scroll); autofire 0-30. */
    public static boolean validSaved(byte[] r) {
        if (r == null || r.length != 8 || r[0] != 1) return false;
        int scroll = readInt(r, 1), count = ((r[5] & 255) << 8) | (r[6] & 255), seconds = r[7];
        if (seconds < 0 || seconds > MAX_AUTOFIRE_SECONDS || count > MAX_STORED) return false;
        return scroll == 0 ? count == 0 : scroll > 0 && scroll < 65535 && count > 0;
    }

    // ---- store / take -----------------------------------------------------------------------------
    /** Using a scroll on the familiar stores every copy in the backpack, up to 500 on the familiar. */
    public static String store(Player p, NPC npc, int scrollId) {
        Native950Familiars.Profile f = Native950Familiars.active(p);
        if (f == null || !Native950Familiars.controls(p, npc)) return "That familiar is no longer active.";
        if (!Native950FamiliarSpecials.matches(scrollId, f.pouchId)) return "That scroll belongs to a different familiar.";
        int held = scroll(p), count = stored(p);
        if (held != 0 && held != scrollId) return "Your familiar is already holding different scrolls.";
        int room = MAX_STORED - count;
        if (room <= 0) return "Your familiar cannot hold any more scrolls.";
        int have = p.getInventory().getItems().getNumberOf(scrollId);
        int moved = Math.min(room, have);
        if (moved <= 0) return "You have no scrolls to store.";
        if (!Native950Skilling.exchange(p, new Item[]{new Item(scrollId, moved)}, new Item[0])) return "Those scrolls cannot be stored right now.";
        write(p, scrollId, count + moved, autofireSeconds(p));
        return "Your familiar is now holding " + (count + moved) + " scroll" + (count + moved == 1 ? "" : "s") + "."
                + (mode(scrollId) == Mode.NONE ? " This familiar cannot autofire its special move." : "");
    }

    /** "Take all": back to the backpack as far as it fits; the rest stays on the familiar. */
    public static String takeAll(Player p) {
        int scroll = scroll(p), count = stored(p);
        if (count == 0) return "Your familiar is not holding any scrolls.";
        int fit = count;
        while (fit > 0 && !Native950Skilling.canGiveItems(p, new Item[]{new Item(scroll, fit)})) fit = fit > 1 ? fit / 2 : 0;
        if (fit == 0 || !Native950Skilling.giveItems(p, new Item[]{new Item(scroll, fit)})) return "You do not have enough backpack space to take your scrolls.";
        write(p, scroll, count - fit, autofireSeconds(p));
        return "You take " + fit + " scroll" + (fit == 1 ? "" : "s") + " from your familiar.";
    }

    /** One stored scroll for a cast; true when it was there and is now spent. */
    static boolean spendStored(Player p, int scrollId) {
        int count = stored(p);
        if (count < 1 || scroll(p) != scrollId) return false;
        write(p, scrollId, count - 1, autofireSeconds(p));
        return true;
    }

    /**
     * The familiar despawns, is dismissed or dies: "the scrolls will appear in the player's inventory. If the player's
     * inventory is full, the scrolls will teleport to the bank." ([[Summoning scrolls]])
     */
    public static void returnAll(Player p) {
        int scroll = scroll(p), count = stored(p);
        if (p == null || count == 0) return;
        write(p, 0, 0, autofireSeconds(p));
        Item scrolls = new Item(scroll, count);
        if (Native950Skilling.giveItems(p, new Item[]{scrolls})) { p.sendMessage("Your familiar's stored scrolls return to your backpack."); return; }
        if (p.getBank() != null) { p.getBank().addItem(scrolls, true); p.sendMessage("Your familiar's stored scrolls are sent to your bank."); return; }
        com.rs.game.World.addGroundItem(scrolls, new com.rs.game.WorldTile(p), p, true, 180);
    }

    /**
     * The Follower details Cast button ([[Follower details]]): the familiar's stored scrolls first, then a matching scroll
     * in the backpack. APPROX (wiki silent on the order): stored scrolls are used first.
     */
    public static String cast(Player p, NPC npc) {
        Native950Familiars.Profile f = Native950Familiars.active(p);
        if (f == null || !Native950Familiars.controls(p, npc)) return "That familiar is no longer active.";
        if (stored(p) > 0 && Native950FamiliarSpecials.matches(scroll(p), f.pouchId)) return Native950FamiliarSpecials.use(p, npc, STORED, scroll(p));
        for (int slot = 0; slot < 28; slot++) {
            Item held = p.getInventory().getItem(slot);
            if (held != null && Native950FamiliarSpecials.isScroll(held.getId()) && Native950FamiliarSpecials.matches(held.getId(), f.pouchId))
                return Native950FamiliarSpecials.use(p, npc, slot, held.getId());
        }
        return "You have no scrolls for your familiar's special move.";
    }

    /**
     * A combat scroll used on the creature the player is fighting casts the familiar's move at it (the item-on-NPC route;
     * the Follower details / summoning orb target cursor is Magic's HUD dispatcher this pass). False = not a combat scroll
     * of the active familiar, so other item-on-NPC handlers keep the item.
     */
    public static boolean scrollOnCreature(Player p, NPC target, int slot, int itemId) {
        Native950Familiars.Profile f = Native950Familiars.active(p);
        if (f == null || !Native950FamiliarSpecials.isScroll(itemId) || !Native950FamiliarCombat.offensive(itemId)) return false;
        NPC familiar = Native950Familiars.activeNpc(p);
        if (!Native950FamiliarSpecials.matches(itemId, f.pouchId)) { p.sendMessage("That scroll belongs to a different familiar."); return true; }
        p.sendMessage(Native950FamiliarCombat.special(p, familiar, slot, itemId, target));
        return true;
    }

    /** The Autofire button's number prompt (1-30; 0 is its own menu option because the count prompt ignores 0). */
    static void askAutofire(Player p) {
        Native950BankHooks.prompt(p, Native950BankHooks.Kind.FAMILIAR_AUTOFIRE, "Autofire every how many seconds? (1-" + MAX_AUTOFIRE_SECONDS + ")",
                seconds -> p.sendMessage(setAutofire(p, seconds)));
    }

    // ---- autofire ---------------------------------------------------------------------------------
    /** Sets the interval; 0 turns autofire off. Familiars whose scroll cannot autofire refuse. */
    public static String setAutofire(Player p, int seconds) {
        Native950Familiars.Profile f = Native950Familiars.active(p);
        if (f == null) return "You have no active familiar.";
        if (seconds < 0 || seconds > MAX_AUTOFIRE_SECONDS) return "Enter a number of seconds from 0 to " + MAX_AUTOFIRE_SECONDS + ".";
        int scroll = scrollOf(f.pouchId);
        if (seconds > 0 && (scroll == 0 || mode(scroll) == Mode.NONE))
            return "Your " + f.name.toLowerCase(Locale.ROOT) + " cannot autofire its special move.";
        write(p, scroll(p), stored(p), seconds);
        state(p).lastFire = Long.MIN_VALUE / 2;
        return seconds == 0 ? "Autofire is off." : "Your familiar will autofire its special move every " + seconds + " second" + (seconds == 1 ? "" : "s") + " while it holds scrolls.";
    }

    /** The first scroll whose obelisk record names this pouch. */
    static int scrollOf(int pouch) {
        for (int scroll : Native950FamiliarSpecials.scrolls()) if (Native950FamiliarSpecials.matches(scroll, pouch)) return scroll;
        return 0;
    }

    /** Interval in game ticks: seconds / 0.6, rounded up (APPROX: the client counts whole ticks). */
    public static int intervalTicks(int seconds) { return seconds <= 0 ? 0 : (seconds * 10 + 5) / 6; }

    static final class State { long lastFire = Long.MIN_VALUE / 2; long clock; }
    private static final Object KEY = new Object();
    static State state(Player p) {
        Object o = p.getTemporaryAttributtes().get(KEY);
        if (o instanceof State) return (State) o;
        State s = new State(); p.getTemporaryAttributtes().put(KEY, s); return s;
    }

    /** True when a stored scroll of the given mode may fire now (interval elapsed, scroll held, points enough). */
    static boolean due(Player p, Mode wanted) {
        Native950Familiars.Profile f = Native950Familiars.active(p);
        int seconds = autofireSeconds(p), scroll = scroll(p);
        if (f == null || seconds == 0 || stored(p) == 0 || mode(scroll) != wanted || !Native950FamiliarSpecials.matches(scroll, f.pouchId)) return false;
        State s = state(p);
        if (s.clock - s.lastFire < intervalTicks(seconds)) return false;
        int cost = Native950FamiliarSpecials.cost(scroll);
        return cost > 0 && Native950Familiars.specialPoints(p) >= Native950SummoningPerks.specialCost(p, cost);
    }

    /** Per-player world tick from the familiar lifecycle: "seconds" familiars cast from their store on their interval. */
    static void tick(Player p, NPC familiar) {
        State s = state(p);
        s.clock++;
        if (!due(p, Mode.SECONDS)) return;
        int scroll = scroll(p), before = stored(p);
        String result = Native950FamiliarSpecials.use(p, familiar, STORED, scroll);
        // Only a cast that resolved spends the interval; a refusal (full run energy, no room) waits for the next tick.
        if (stored(p) >= before) return;
        s.lastFire = s.clock;
        if (result != null) p.sendMessage(result);
    }

    /** Called when a fighting familiar lands its turn: true when the autofired special replaced the basic attack. */
    static boolean onFamiliarAttack(Player p, NPC familiar) {
        if (!due(p, Mode.FAMILIAR_ATTACKS)) return false;
        State s = state(p);
        int before = stored(p), scroll = scroll(p);
        String result = Native950FamiliarCombat.special(p, familiar, STORED, scroll);
        if (stored(p) >= before) return false;
        s.lastFire = s.clock;
        if (result != null) p.sendMessage(result);
        return true;
    }
}
