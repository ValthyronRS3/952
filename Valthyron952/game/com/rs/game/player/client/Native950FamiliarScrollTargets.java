package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/**
 * SKILLS11P2 summoning: scrolls cast on a world object (the existing backpack item-on-object route - the Follower details /
 * summoning orb target cursor is Magic's HUD dispatcher this pass) and two self-buff scrolls whose systems now exist.
 * <ul>
 * <li>[[Beaver scroll (Multichop)]]: "cuts from 0 to 3 logs from the tree on which it is cast ... Multichop cannot be
 * activated if the player has a full backpack ... can only be cast on a natural tree. The special effect will not give
 * Woodcutting experience". Trees: Tree, Oak, Hollow tree, Willow, Arctic Pine, Eucalyptus, Maple, Yew, Magic, Cursed magic;
 * not Bloodwood, Elder, Mahogany, Teak, Acadia, fungus, Achey, Bamboo, Eternal magic. APPROX (the drop table prints no
 * rarities): 0-3 of the tree's own logs, uniformly; the rare unrelated logs/planks are not rolled.</li>
 * <li>[[Hydra scroll (Regrowth)]]: "used on a farming tree stump on a tree patch, it will instantly regrow. It can only be used
 * on tree grown using the Farming skill ... does not work on the elder tree".</li>
 * <li>[[Compost Mound scroll (Generate Compost)]]: "fills an compost bin with 15 charges of compost. It has a 10% chance that
 * it will be filled with supercompost." The 950 compost bin is the shared compost mound (Native950FarmingExtras): the 15
 * buckets are added to its ready compost (or supercompost), capped at its 1,000 limit.</li>
 * <li>[[Jackalope scroll (Dig for Soil)]]: "increases the chance of finding soil by 10% while excavating for 1 minute, up to a
 * maximum of 5 minutes." (x1.1 like the tarpaulin sheet's "10%").</li>
 * <li>[[Spirit Scorpion scroll (Venom Shot)]]: "applies poison to the weapon for the next 30 seconds" (patch notes 6 November
 * 2017: "now works by applying weapon poison to the player for 30 seconds"). Herblore's weapon-poison buff is used;
 * APPROX (tier unpublished): tier 1, like weapon poison.</li>
 * </ul>
 */
public final class Native950FamiliarScrollTargets {
    private Native950FamiliarScrollTargets() { }

    public static final int MULTICHOP = 12429, REGROWTH = 12442, GENERATE_COMPOST = 12440, DIG_FOR_SOIL = 60474, VENOM_SHOT = 12432;
    /** Item-on-object dispatch mode (QuestHooks 60, BossHooks 61; this one is the Summoning tag range x10). */
    public static final int ITEM_ON_OBJECT_MODE = 1150;
    static final Set<String> MULTICHOP_FAMILIES = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "tree", "oak", "hollow", "willow", "arctic_pine", "eucalyptus", "maple", "yew", "magic")));
    static final int GENERATE_COMPOST_BUCKETS = 15, SUPERCOMPOST_PERCENT = 10;
    /** Dig for Soil: one minute per cast, at most five. */
    static final long DIG_MS = 60_000L, DIG_MAX_MS = 5 * 60_000L;
    /** Venom Shot: 30 seconds = 50 ticks of the Poisonous buff. */
    static final int VENOM_TICKS = 50;

    static void register(Map<Integer, Native950FamiliarSpecials.Move> m) {
        m.put(MULTICHOP, new Aimed("Use the scroll on a tree near you."));
        m.put(REGROWTH, new Aimed("Use the scroll on the stump of a tree you grew on a tree patch."));
        m.put(GENERATE_COMPOST, new Aimed("Use the scroll on a compost bin."));
        m.put(DIG_FOR_SOIL, new DigForSoil());
        m.put(VENOM_SHOT, new VenomShot());
    }

    /** Casting from the menu only explains where the scroll must be used. */
    static final class Aimed implements Native950FamiliarSpecials.Move {
        final String hint; Aimed(String hint) { this.hint = hint; }
        public String refusal(Player p) { return hint; }
        public String apply(Player p) { return hint; }
    }

    // ---- Dig for Soil ------------------------------------------------------------------------------
    private static final Object DIG_KEY = new Object();
    static long digUntil(Player p) { Object o = p.getTemporaryAttributtes().get(DIG_KEY); return o instanceof Long ? (Long) o : 0L; }
    static final class DigForSoil implements Native950FamiliarSpecials.Move {
        public String refusal(Player p) { return digUntil(p) - System.currentTimeMillis() >= DIG_MAX_MS - DIG_MS + 1 ? "Your jackalope is already digging for as long as it can." : null; }
        public String apply(Player p) {
            long now = System.currentTimeMillis(), until = Math.min(Math.max(now, digUntil(p)) + DIG_MS, now + DIG_MAX_MS);
            p.getTemporaryAttributtes().put(DIG_KEY, until);
            return "Your jackalope digs alongside you: more soil for " + ((until - now + 59_999) / 60_000) + " minute(s).";
        }
    }
    /** Hook for Native950ArchaeologyBoosts.soilChance: x1.1 while Dig for Soil runs. */
    public static int soilChance(Player p, int chance) {
        return p != null && digUntil(p) > System.currentTimeMillis() ? (int) Math.round(chance * 1.1) : chance;
    }

    // ---- Venom Shot --------------------------------------------------------------------------------
    static final class VenomShot implements Native950FamiliarSpecials.Move {
        public String refusal(Player p) { return Native950WeaponPoison.tierActive(p) > 0 ? "Your weapon is already poisoned." : null; }
        public String apply(Player p) {
            Native950WeaponPoison.State s = Native950WeaponPoison.state(p);
            s.tier = 1; s.ticksLeft = VENOM_TICKS;
            return "Your spirit scorpion coats your weapon in venom for 30 seconds.";
        }
    }

    // ---- scroll on an object -----------------------------------------------------------------------
    static boolean isObjectScroll(int itemId) { return itemId == MULTICHOP || itemId == REGROWTH || itemId == GENERATE_COMPOST; }

    /** Item-on-object admission (before walking): the scroll and an object kind it can work on. */
    public static boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (p == null || o == null || !isObjectScroll(itemId)) return false;
        if (itemId == MULTICHOP) return Native950Woodcutting.isTree(p, o);
        if (itemId == REGROWTH) return Native950Farming.isPatch(o);
        return o.getId() == Native950FarmingExtras.BIN;
    }

    /** After the walk: casts the scroll on the object, spending the scroll/points/XP only when the move works. */
    public static void useOnObject(Player p, WorldObject o, int slot, int itemId) {
        p.sendMessage(Native950FamiliarSpecials.useOnObject(p, slot, itemId, o));
    }

    /** Null when the scroll can work on {@code o} now, else the refusal. */
    static String refusal(Player p, WorldObject o, int scroll) {
        switch (scroll) {
            case MULTICHOP: {
                Native950WoodcuttingTables.Tree row = Native950Woodcutting.row(p, o);
                if (row == null || row.family() == null || !MULTICHOP_FAMILIES.contains(row.family().name)) return "Multichop only works on natural trees.";
                if (!Native950Woodcutting.inReach(p, o)) return "You need to be next to the tree.";
                return p.getInventory().getFreeSlots() == 0 ? "You need a free backpack space for the logs." : null;
            }
            case REGROWTH:
                return Native950Farming.regrowthRefusal(p, o);
            case GENERATE_COMPOST: {
                if (!Native950FarmingExtras.ready(p, o)) return "You need to be next to the compost bin.";
                Native950FarmingExtras.State s = Native950FarmingExtras.read(p);
                if (s == null) return "Your compost bin's state is unavailable.";
                return s.ready[0] + GENERATE_COMPOST_BUCKETS > Native950FarmingExtras.LIMIT || s.ready[1] + GENERATE_COMPOST_BUCKETS > Native950FarmingExtras.LIMIT
                        ? "Your compost bin is too full." : null;
            }
            default:
                return "Nothing interesting happens.";
        }
    }

    /** Applies the resolved move; {@code roll} is a unit random for the log count / supercompost chance. */
    static String apply(Player p, WorldObject o, int scroll, double roll) {
        switch (scroll) {
            case MULTICHOP: {
                Native950WoodcuttingTables.Family family = Native950Woodcutting.row(p, o).family();
                int logs = Math.min(3, (int) Math.floor(roll * 4));
                if (logs == 0) return "Your beaver chops at the tree but gets no logs.";
                Item cut = new Item(family.logId, logs);
                if (!Native950Skilling.giveItems(p, new Item[]{cut}))
                    com.rs.game.World.addGroundItem(cut, new com.rs.game.WorldTile(p), p, true, 60); // "the logs will appear on the ground"
                return "Your beaver chops " + logs + " log" + (logs == 1 ? "" : "s") + " from the tree.";
            }
            case REGROWTH:
                Native950Farming.regrowNow(p, o);
                return "Your hydra regrows the tree.";
            case GENERATE_COMPOST: {
                Native950FarmingExtras.State s = Native950FarmingExtras.advance(Native950FarmingExtras.read(p), System.currentTimeMillis());
                boolean superCompost = roll * 100 < SUPERCOMPOST_PERCENT;
                s.ready[superCompost ? 1 : 0] += GENERATE_COMPOST_BUCKETS;
                Native950FeatureState.put(p, Native950FarmingExtras.FEATURE_TAG, Native950FarmingExtras.encode(s));
                return "Your compost mound fills the bin with " + GENERATE_COMPOST_BUCKETS + " buckets' worth of " + (superCompost ? "supercompost." : "compost.");
            }
            default:
                return "Nothing interesting happens.";
        }
    }
}
