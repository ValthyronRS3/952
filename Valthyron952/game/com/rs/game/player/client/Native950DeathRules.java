package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Player;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

/**
 * Round 6 follow-up stream deathrules: the RS3 wiki's death rules that decide what happens to each carried
 * item, what Death's overflow storage does when it is full, how items are valued, and what a death in the
 * Wilderness does. {@link Native950DeathLedger} still owns custody (the escrow rows, the atomic write before
 * any item moves); this class answers the questions the wiki answers. User decision (22 September 2026):
 * "death follows the RS3 wiki's rules, including what happens when a death exceeds what Death can hold";
 * it replaces the earlier refusal and the "never destroy an item" escrow policy wherever the wiki says items
 * are destroyed, dropped or lost. Every wiki page below was re-read on 22 September 2026
 * ({@code temp/top50/wiki/r6-deathrules/}).
 *
 * <h2>Valuation ({@link #unitValue})</h2>
 * Wiki "Death (mechanic)" #From Death: "The value of an item can be determined with the following priority:
 * Its Grand Exchange price, if it is available on the Grand Exchange; Some items use the price of one or
 * more other items, commonly degraded items using the price of their tradeable, non-degraded counterparts;
 * For untradeable items: the item's value or a custom death value which applies to death mechanics only".
 * So: the wiki guide price ({@link Native950GuidePrices}, economy's pinned {@code Module:GEPrices} table) of
 * the item's base form - a degraded or augmented item's original ({@link Native950DeathLedger#baseId}), a
 * banknote's item - and, only when that form is not on the Exchange, its cache value. The wiki publishes no
 * custom death values as data (the Infobox Item template has no such field), so none are applied.
 *
 * <h2>Per-item behaviour ({@link #disposition})</h2>
 * Wiki "Items Kept on Death" #Death behaviour, published per item as the {@code kept_on_death} Bucket field
 * ({@link Native950KeptOnDeath}): "Items that are never kept: Some items are never kept on death, and will
 * immediately be lost. These items cannot be protected in any way, even if they are the only item the
 * player is carrying" ({@link Disposition#NEVER}: destroyed, not ranked, not escrowed); "Items that drop on
 * death: Some items such as minigame or crucial boss fight items will be dropped on death and immediately
 * visible to other players" ({@link Disposition#DROPPED}: put on the ground where the character fell,
 * public at once); always-kept rules ({@link Disposition#KEPT_FREE}); everything reclaimable is ranked and
 * the rest held by Death ({@link Disposition#CANDIDATE}). A banknote follows the rule of the item it notes.
 *
 * <h2>Overflow storage ({@link #overflow})</h2>
 * Wiki "Death (mechanic)": "If a player dies again while Death still has reclaimable items, they will be
 * moved into overflow storage ... The overflow storage can hold up to 50 items. If the overflow storage
 * becomes full, cheaper items will be permanently destroyed in priority to make room for the more expensive
 * ones." Wiki "Items Kept on Death" #Overflow Storage: "Reclaiming these items costs 10 times the normal
 * reclaim cost ... if additional items are added to the storage, the cheapest items are permanently deleted
 * and cannot be reclaimed." Wiki "Gravestone" #Multiple deaths: "assuming one was carrying more than the
 * protected amount of items ... the items Death had are now replaced with those of the most recent death" -
 * so the move happens only on a death that itself gives Death something to hold.
 *
 * <h2>The Wilderness</h2>
 * Wiki "Skull (status)": "Death in the dangerous area of the Wilderness works differently if the player is
 * skulled. Skulled players who die in the area will not be given a grave and won't be able to reclaim their
 * items from Death. Instead, all their unprotected items will be dropped on the ground, with no items
 * protected by default. Up to three most valuable items can be protected, increasing by one each, if the
 * player has: The Protect Item prayer/curse active; Recently eaten a fury shark; The powder of item
 * protection buff active. If the player dies while skulled, whether to a player or monster, they will
 * respawn in Edgeville instead of Death's office." The skull is a Wilderness-only status ("When opted into
 * PvP, players will always be skulled while in the dangerous area of the Wilderness"); the old
 * skulled-anywhere rule is in the page's Historical gameplay section, so a skull matters only in the
 * dangerous area ({@link #skulledDeath}). "Both players and monsters must be outside the safe zone before
 * any skull status ... can take effect" (wiki "Wilderness"), so the two-tile strip north of the wall is not
 * the dangerous area. Spawning, Edgeville row: {@code {{Map|x=3103|y=3490}}} "This is the default spawn
 * point when dying in the Wilderness" ({@link #EDGEVILLE}).
 */
public final class Native950DeathRules {

    /** What one carried item does at an unsafe death. */
    public enum Disposition {
        /** Wiki always-kept rules: stays with the character, not ranked, adds nothing to the fee. */
        KEPT_FREE,
        /** Kept by an engine rule: no wiki row and today's local filter keeps it, or it cannot be stored. */
        RETAINED,
        /** Reclaimable: ranked by value; the most valuable are protected, Death holds the rest. */
        CANDIDATE,
        /** Wiki "never kept": destroyed at the death, cannot be protected. */
        NEVER,
        /** Wiki "drop on death": put on the ground where the character fell, visible to everyone. */
        DROPPED
    }

    /**
     * Wiki "Spawning", Edgeville: {@code {{Map|x=3103|y=3490|mtype=square|r=2.5}}} "This is the default spawn
     * point when dying in the Wilderness"; "Items Kept on Death": the player "spawns east of the Edgeville
     * lodestone". On this cache the square's centre 3103,3490 is inside a flower bed (floor-decoration
     * collision; tools/deathrules/DeathRulesPins), so the respawn is the nearest clear tile of the wiki square,
     * one tile east: 3104,3490, asserted clear at boot by {@link #verifyCacheBindings}.
     */
    public static final WorldTile EDGEVILLE = new WorldTile(3104, 3490, 0);
    /** Wiki: the overflow storage holds at most 50 items (stacks, one interface slot each). */
    public static final int OVERFLOW_CAPACITY = Native950DeathLedger.MAX_OVERFLOW_ROWS;
    /**
     * Ground lifetime of an item a death puts on the floor, in seconds: the engine's standard floor-item
     * lifetime (Native950Loot's 60 private + 60 public seconds). The current wiki gives no despawn time for
     * death drops (the two-minute rule on "Death (mechanic)" is in its historical trivia).
     */
    public static final int GROUND_SECONDS = Native950Loot.PRIVATE_SECONDS + Native950Loot.PUBLIC_SECONDS;
    /** Shark: what a fury shark lost in a skulled Wilderness death drops as (wiki "Fury shark"); pinned. */
    static final int SHARK = 385;
    static final String PINS = "/native950/deathrules-950.properties";
    private static Object verified;

    private Native950DeathRules() { }

    // ------------------------------------------------------------------ valuation

    /** The id whose wiki rule and price stand for this item: a degraded/augmented item's original, a note's item. */
    public static int valueId(Item item) {
        int base = Native950DeathLedger.baseId(item);
        ItemDefinitions definition = definition(base);
        if (definition != null && definition.certTemplateId != -1 && definition.certId >= 0 && definition.certId != base)
            return definition.certId;
        return base;
    }

    /** Wiki unit value of this item: guide price of its base form, else its cache value; -1 when it has neither. */
    public static long unitValue(Item item) { return item == null ? -1 : unitValueOf(valueId(item)); }

    /** Wiki unit value of one id: its guide price when it is on the Grand Exchange, else its cache value, else -1. */
    public static long unitValueOf(int id) {
        long guide = guidePrice(id);
        if (guide > 0) return guide;
        ItemDefinitions definition = definition(id);
        return definition == null || definition.getValue() < 1 ? -1 : definition.getValue();
    }

    /** True when this id's value came from the Grand Exchange table (stated in the log and the preview). */
    public static boolean onExchange(int id) { return guidePrice(id) > 0; }

    static long guidePrice(int id) {
        try { return Native950GuidePrices.price(id); }
        catch (RuntimeException unavailable) { return -1; }
    }

    // ------------------------------------------------------------------ per-item rule

    /** The wiki kept_on_death rule for this item (its own id, then its base form, then the item a note notes). */
    public static Native950KeptOnDeath.Rule rule(Item item) {
        if (item == null) return null;
        Native950KeptOnDeath.Rule rule = Native950KeptOnDeath.rule(item.getId());
        int base = Native950DeathLedger.baseId(item);
        if (rule == null && base != item.getId()) rule = Native950KeptOnDeath.rule(base);
        int valued = valueId(item);
        if (rule == null && valued != base) rule = Native950KeptOnDeath.rule(valued);
        return rule;
    }

    /** The pure mapping from a wiki rule to what a death here does; null when the wiki has no rule. */
    public static Disposition disposition(Native950KeptOnDeath.Rule rule, boolean wilderness) {
        if (rule == null) return null;
        switch (rule) {
            case ALWAYS_INCL_WILD: case SAFE: return Disposition.KEPT_FREE;
            case ALWAYS: return wilderness ? Disposition.CANDIDATE : Disposition.KEPT_FREE;
            case NEVER: return Disposition.NEVER;
            case DROPPED: return Disposition.DROPPED;
            default: return Disposition.CANDIDATE;
        }
    }

    // ------------------------------------------------------------------ the Wilderness

    /** Inside the Wilderness bounds (vitals), including the two-tile safe strip. */
    public static boolean inWilderness(WorldTile tile) { return Native950Wilderness.contains(tile); }

    /** The dangerous area: the Wilderness north of the two-tile safe strip. */
    public static boolean dangerous(WorldTile tile) {
        return Native950Wilderness.contains(tile) && !Native950Wilderness.inSafeStrip(tile);
    }

    /** A skulled death in the wiki's sense: a skull, in the dangerous area of the Wilderness. */
    public static boolean skulledDeath(Player player) {
        return player != null && player.hasSkull() && dangerous(player);
    }

    /** What a skulled Wilderness death does with one unprotected, reclaimable item. */
    static final class Loss {
        /** The item left on the ground, or null when the item disappears. */
        final Item ground;
        /** Visible to everyone at once (tradeable), or to its owner only (an untradeable potion). */
        final boolean publicly;
        Loss(Item ground, boolean publicly) { this.ground = ground; this.publicly = publicly; }
    }

    /**
     * Wiki "Skull (status)" and "Death (mechanic)": unprotected items "will be dropped on the ground";
     * "Tradeable items that degrade, will fully break upon being dropped"; for untradeables, "Potions ...
     * simply remain on the floor as-is for the killed player", "Some untradeable items ... are converted into
     * coins for the killer" and "Other untradable items ... simply disappear for both parties". With no player
     * killer (the only kind of skulled death this port has) a converted item reaches nobody, so every
     * untradeable that is not a potion disappears - except the fury shark, which drops as a shark. A potion is an item whose own cache menu offers "Drink".
     * Tradeable: see {@link #tradeable}; an augmented item is untradeable whatever it was made from.
     */
    static Loss skulledLoss(Item item) {
        // Wiki "Fury shark": "Being an untradeable item, any carried fury sharks upon death in PvP are dropped as
        // regular shark instead, for both players" - the victim sees the shark too, so it needs no player killer.
        if (item.getId() == Native950DeathProtection.FURY_SHARK) return new Loss(new Item(SHARK, item.getAmount()), true);
        boolean tradeable = item.getInventionData() == null && tradeable(valueId(item));
        if (tradeable) {
            if (item.getChargesData() != null) {
                int broken = item.getChargesData().getBrokenId();
                return broken > 0 ? new Loss(new Item(broken, 1), true) : new Loss(null, true);
            }
            return new Loss(new Item(item.getId(), item.getAmount(), item.getCharges()), true);
        }
        if (drinkable(item.getId())) return new Loss(new Item(item.getId(), item.getAmount(), item.getCharges()), false);
        return new Loss(null, false);
    }

    /**
     * Tradeable, judged by the Grand Exchange: the wiki guide-price table, else the cache's own Exchange flag
     * (item opcode 65, decoded by this engine as {@code ItemDefinitions.unnoted}; the 950 cache sets it on the
     * whip, the dragon square shield, sharks and runes and not on overloads, fury sharks, augmented items,
     * Castle Wars flags or essence pouches - tools/deathrules probe). The legacy {@code ItemConstants.isTradeable}
     * is not used: it calls overloads and fury sharks tradeable, and the wiki says both are not.
     */
    static boolean tradeable(int id) {
        if (guidePrice(id) > 0) return true;
        ItemDefinitions definition = definition(id);
        return definition != null && definition.unnoted;
    }

    static boolean drinkable(int id) {
        ItemDefinitions definition = definition(id);
        if (definition == null || definition.inventoryOptions == null) return false;
        for (String option : definition.inventoryOptions) if ("Drink".equalsIgnoreCase(option)) return true;
        return false;
    }

    // ------------------------------------------------------------------ overflow storage

    /** The rows a death leaves in storage after the wiki's overflow move, and the rows the move destroyed. */
    static final class Overflow {
        final List<Native950DeathLedger.Row> kept, destroyed;
        /** Rows that were ordinary holdings and moved into overflow storage at this death. */
        final int moved;
        Overflow(List<Native950DeathLedger.Row> kept, List<Native950DeathLedger.Row> destroyed, int moved) {
            this.kept = Collections.unmodifiableList(kept); this.destroyed = Collections.unmodifiableList(destroyed); this.moved = moved;
        }
    }

    /**
     * Every row Death holds becomes an overflow row; when more than {@link #OVERFLOW_CAPACITY} result, the
     * cheapest are destroyed until the most valuable 50 remain. "Cheaper" is the stack's value (unit value x
     * amount), which orders stacks exactly as their reclaim fees do; equal values keep the row stored first
     * (the wiki gives no tie rule). Kept rows keep their stored order.
     */
    static Overflow overflow(List<Native950DeathLedger.Row> held) {
        List<Native950DeathLedger.Row> promoted = new ArrayList<>(held.size());
        int moved = 0;
        for (Native950DeathLedger.Row row : held) {
            if (!row.overflow()) moved++;
            promoted.add(row.withFlags(row.flags | Native950DeathLedger.FLAG_OVERFLOW));
        }
        if (promoted.size() <= OVERFLOW_CAPACITY) return new Overflow(promoted, new ArrayList<Native950DeathLedger.Row>(), moved);
        List<Integer> order = new ArrayList<>(promoted.size());
        for (int i = 0; i < promoted.size(); i++) order.add(i);
        // Stable: equal values keep their stored order, so the earlier row survives a tie.
        Collections.sort(order, (a, b) -> Long.compare(promoted.get(b).value(), promoted.get(a).value()));
        boolean[] keep = new boolean[promoted.size()];
        for (int i = 0; i < OVERFLOW_CAPACITY; i++) keep[order.get(i)] = true;
        List<Native950DeathLedger.Row> kept = new ArrayList<>(OVERFLOW_CAPACITY), destroyed = new ArrayList<>();
        for (int i = 0; i < promoted.size(); i++) (keep[i] ? kept : destroyed).add(promoted.get(i));
        return new Overflow(kept, destroyed, moved);
    }

    // ------------------------------------------------------------------ the ground

    /**
     * Puts one item on the ground where the character fell, through the same World floor-item lifecycle
     * native loot uses. Returns false - and places nothing - when the ground there is unavailable; the
     * caller then keeps the item where it was.
     */
    static boolean drop(Player owner, WorldTile tile, Item item, boolean publicly) {
        try {
            Region region = World.getRegion(tile.getRegionId());
            if (region == null || region.getGroundItemsSafe() == null) return false;
            Item copy = Native950DragonfireShield.charges(item)>=0 ? Native950DragonfireShield.charge(item,0) : new Item(item.getId(), item.getAmount(), item.getCharges());
            FloorItem floor = publicly
                    ? World.addGroundItem(copy, new WorldTile(tile), owner, false, -1, 2, GROUND_SECONDS, false)
                    : World.addGroundItem(copy, new WorldTile(tile), owner, true, Native950Loot.PRIVATE_SECONDS, 2, Native950Loot.PUBLIC_SECONDS, false);
            if (floor == null) return false;
            // Public at once (wiki "immediately visible to other players"); an owner-only potion never becomes public.
            floor.setPublicTransferAllowed(publicly);
            return true;
        } catch (RuntimeException failure) {
            System.out.println("[Valthyron952] Death drop refused at " + tile.getX() + "," + tile.getY() + "," + tile.getPlane()
                    + " item=" + item.getId() + " x" + item.getAmount() + ": " + failure);
            return false;
        }
    }

    // ------------------------------------------------------------------ text

    /** A short list of item names for a game message (MESSAGE_GAME is byte-sized, so it is capped). */
    static String names(List<Item> items) {
        StringBuilder out = new StringBuilder();
        int shown = 0;
        for (Item item : items) {
            String name = name(item.getId());
            String part = (item.getAmount() > 1 ? item.getAmount() + " x " : "") + name;
            if (out.length() + part.length() > 150) break;
            if (out.length() > 0) out.append(", ");
            out.append(part);
            shown++;
        }
        if (shown < items.size()) out.append(" and ").append(items.size() - shown).append(" more");
        return out.toString();
    }

    static String rowNames(List<Native950DeathLedger.Row> rows) {
        List<Item> items = new ArrayList<>(rows.size());
        for (Native950DeathLedger.Row row : rows) items.add(new Item(row.id, row.amount));
        return names(items);
    }

    /** Log form: id x amount @ unit value, for every removal a death makes. */
    static String log(List<Item> items) {
        StringBuilder out = new StringBuilder("[");
        for (Item item : items) {
            if (out.length() > 1) out.append(", ");
            out.append(item.getId()).append('x').append(item.getAmount());
        }
        return out.append(']').toString();
    }

    static String logRows(List<Native950DeathLedger.Row> rows) {
        StringBuilder out = new StringBuilder("[");
        for (Native950DeathLedger.Row row : rows) {
            if (out.length() > 1) out.append(", ");
            out.append(row.id).append('x').append(row.amount).append('@').append(row.unitValue)
                    .append(row.overflow() ? " overflow" : "");
        }
        return out.append(']').toString();
    }

    private static String name(int id) {
        ItemDefinitions definition = definition(id);
        return definition == null || definition.getName() == null ? "item " + id : definition.getName();
    }

    private static ItemDefinitions definition(int id) {
        try { return Native950CacheItems.definition(id); }
        catch (RuntimeException unavailable) { return null; }
    }

    // ------------------------------------------------------------------ boot check

    /**
     * The Edgeville respawn tile must be clear floor on this cache and outside the Wilderness, and the two
     * wiki classes this stream now acts on must still resolve: the pinned sample items (raw definition
     * SHA-256 in {@code deathrules-950.properties}) still carry the table's "never" and "dropped" rules.
     */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("Read-only 950 cache required");
        if (verified == Cache.STORE) return;
        Properties pins = new Properties();
        try (InputStream in = Native950DeathRules.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing " + PINS);
            pins.load(in);
        } catch (java.io.IOException failure) { throw new IllegalStateException(failure); }
        if (!"950".equals(pins.getProperty("revision"))) throw new IllegalStateException("Death rules pins are not revision 950");
        for (String key : pins.stringPropertyNames()) {
            if (!key.startsWith("item.")) continue;
            int id = Integer.parseInt(key.substring("item.".length()));
            byte[] raw = Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255);
            if (raw == null || !pins.getProperty(key).equals(Native950KeptOnDeath.sha256(raw)))
                throw new IllegalStateException("Death rules item definition changed: " + id);
        }
        expectRule(pins, "sample.never", Native950KeptOnDeath.Rule.NEVER);
        expectRule(pins, "sample.dropped", Native950KeptOnDeath.Rule.DROPPED);
        ItemDefinitions shark = definition(SHARK);
        if (!(SHARK + ",Shark").equals(pins.getProperty("drop.furyshark")) || pins.getProperty("item." + SHARK) == null
                || shark == null || !"Shark".equals(shark.getName()))
            throw new IllegalStateException("The fury shark's skulled-death drop " + SHARK + " is no longer the pinned Shark");
        if (inWilderness(EDGEVILLE)) throw new IllegalStateException("The Edgeville respawn tile lies inside the Wilderness bounds");
        World.getRegion(EDGEVILLE.getRegionId(), true);
        if (!World.isFloorFree(EDGEVILLE.getPlane(), EDGEVILLE.getX(), EDGEVILLE.getY()) || !Native950MeleeReach.clearFootprint(EDGEVILLE, 1))
            throw new IllegalStateException("The Edgeville respawn tile " + EDGEVILLE.getX() + "," + EDGEVILLE.getY() + " is blocked on this cache");
        if (Native950GuidePrices.size() < 7000) throw new IllegalStateException("The guide price table is truncated");
        verified = Cache.STORE;
    }

    private static void expectRule(Properties pins, String key, Native950KeptOnDeath.Rule expected) {
        String value = pins.getProperty(key);
        if (value == null) throw new IllegalStateException("Missing death rules pin " + key);
        String[] parts = value.split(",", 2);
        int id = Integer.parseInt(parts[0].trim());
        ItemDefinitions definition = definition(id);
        if (definition == null || parts.length < 2 || !parts[1].trim().equals(definition.getName()) || pins.getProperty("item." + id) == null)
            throw new IllegalStateException("Death rules sample " + key + " no longer names " + value);
        if (Native950KeptOnDeath.rule(id) != expected)
            throw new IllegalStateException("Item " + id + " no longer carries the wiki \"" + expected.wiki + "\" death rule");
    }
}
