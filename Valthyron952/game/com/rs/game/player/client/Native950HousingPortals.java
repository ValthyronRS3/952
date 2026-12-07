package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.player.*;
import java.util.*;

/**
 * The nine current house portals and the in-house exit portal (RS3 wiki "House portal", "Player-owned house" and
 * Template:POH Portal Locations, 13 July 2026 rework). A house is not tied to a portal: any portal whose requirements the
 * player meets enters it, and the exit portal furniture leaves to the default exit location (set, for a fee, by an estate
 * agent), to any other accessible portal, or to the last one chosen.
 *
 * <p>Portal locs and their map pins were checked against the paired cache map (139156 Prifddinas is on plane 1). The
 * arrival tile is the free tile in front of each portal's steps (rot0 south, rot1 east, rot2 north, rot3 west, as the
 * blocked sides of Pollnivneach/Menaphos/Taverley show), resolved again at runtime with the bounded free-ground search.
 *
 * <p>Quest gates follow the standing rule: they are enforced once the quest is native and waived until then. The Otot
 * portal's 1,750 Mazcab reputation gate is waived the same way (no native Mazcab reputation exists). The elite Varrock
 * achievement discount is never applied because no achievement system exists natively.
 */
public final class Native950HousingPortals {
    private Native950HousingPortals() { }

    public static final class Portal {
        public final int index, loc, x, y, z, level, fee, discountedFee;
        public final String name, quest;
        private final int ax, ay, az;
        Portal(int index, String name, int loc, int x, int y, int z, int level, int fee, int discountedFee, String quest, int ax, int ay, int az) {
            this.index = index; this.name = name; this.loc = loc; this.x = x; this.y = y; this.z = z; this.level = level;
            this.fee = fee; this.discountedFee = discountedFee; this.quest = quest; this.ax = ax; this.ay = ay; this.az = az;
        }
        /** The tile in front of the portal's steps, as authored; see {@link #outside(Portal)} for the checked tile. */
        public WorldTile front() { return new WorldTile(ax, ay, az); }
    }

    /** Wiki order and fees ("Cost to set as default", with the elite Varrock half price in brackets). */
    private static final Portal[] PORTALS = {
        new Portal(0, "Rimmington", 139151, 2937, 3221, 0, 1, 5000, 2500, null, 2939, 3223, 0),
        new Portal(1, "Taverley", 139150, 2880, 3451, 0, 1, 5000, 2500, null, 2882, 3453, 0),
        new Portal(2, "Pollnivneach", 139152, 3338, 3001, 0, 20, 7500, 3750, null, 3340, 3003, 0),
        new Portal(3, "Rellekka", 139153, 2668, 3629, 0, 30, 10000, 5000, null, 2670, 3631, 0),
        new Portal(4, "Brimhaven", 139154, 2755, 3176, 0, 40, 15000, 7500, null, 2754, 3178, 0),
        new Portal(5, "Yanille", 139155, 2542, 3097, 0, 50, 25000, 12000, null, 2544, 3096, 0),
        new Portal(6, "Menaphos", 139158, 3122, 2635, 0, 50, 50000, 25000, "The Jack of Spades", 3124, 2634, 0),
        new Portal(7, "Otot", 139157, 4193, 922, 0, 60, 50000, 25000, null, 4195, 921, 0),
        new Portal(8, "Prifddinas", 139156, 2168, 3334, 1, 75, 50000, 25000, "Plague's End", 2169, 3334, 1),
    };
    public static final int RIMMINGTON = 0;
    private static final Object LAST = new Object();

    public static List<Portal> all() { return Collections.unmodifiableList(Arrays.asList(PORTALS)); }
    public static Portal byIndex(int index) { return index >= 0 && index < PORTALS.length ? PORTALS[index] : null; }
    public static Portal byLoc(int loc) { for (Portal p : PORTALS) if (p.loc == loc) return p; return null; }
    public static boolean isPortal(int loc) { return byLoc(loc) != null; }

    /** Standing rule: a quest gate is enforced only once that quest exists natively. */
    public static String questRefusal(Player p, String title) {
        if (title == null) return null;
        for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all())
            if (q.name.equalsIgnoreCase(title))
                return !Native950QuestRegistry.implemented(q.key) || Native950QuestRegistry.status(p, q.key) == 2 ? null
                    : "You need to complete " + q.name + " first.";
        return null;
    }

    /** Null when the player may use this portal (enter, visit, set as default or exit to it). */
    public static String refusal(Player p, Portal portal) {
        if (p == null || portal == null) return "That portal is not available.";
        if (p.getSkills().getLevelForXp(Skills.CONSTRUCTION) < portal.level)
            return "You need a Construction level of " + portal.level + " to use the " + portal.name + " house portal.";
        return questRefusal(p, portal.quest);
    }

    /** The owner's default exit location: Rimmington until an estate agent moves it. */
    public static Portal defaultExit(Player p) {
        Native950HousingState s = Native950HousingState.get(p);
        Portal chosen = byIndex((int) s.counter("portal_default") - 1);
        return chosen == null ? PORTALS[RIMMINGTON] : chosen;
    }

    /** The free tile outside a portal, or null when the whole front area is blocked. */
    public static WorldTile outside(Portal portal) {
        return portal == null ? null : Native950HousingTravel.arrival(portal.front());
    }

    /** Where teleports that arrive "outside the portal" and house checkpoints land for this player. */
    public static WorldTile defaultOutside(Player p) {
        WorldTile t = outside(defaultExit(p));
        return t == null ? outside(PORTALS[RIMMINGTON]) : t;
    }

    static Portal lastDestination(Player p) {
        Native950HousingState s = Native950HousingState.get(p);
        if (s.owned) return byIndex((int) s.counter("portal_last") - 1);
        Object v = p.getTemporaryAttributtes().get(LAST);
        return v instanceof Integer ? byIndex((Integer) v) : null;
    }

    private static void rememberLast(Player p, Portal portal) {
        Native950HousingState s = Native950HousingState.get(p);
        if (s.owned) {
            if (s.counter("portal_last") != portal.index + 1)
                Native950Housing.commit(p, s, s.withCounter("portal_last", portal.index + 1), new com.rs.game.item.Item[0], new com.rs.game.item.Item[0], false);
        } else p.getTemporaryAttributtes().put(LAST, portal.index);
    }

    /** Leaves the current house or homestead to the given portal. The instance return tile is moved first. */
    public static boolean exitTo(Player p, Portal portal, boolean remember) {
        if (p == null || portal == null || !Native950HousingScene.inside(p)) return false;
        String reason = refusal(p, portal);
        if (reason != null) { p.sendMessage(reason); return false; }
        WorldTile target = outside(portal);
        Native950Instances.Instance instance = Native950Instances.of(p);
        if (target == null || instance == null) { p.sendMessage("The " + portal.name + " house portal is blocked right now."); return false; }
        try { instance.setReturnTile(p, target); }
        catch (RuntimeException invalid) { p.sendMessage("The " + portal.name + " house portal is blocked right now."); return false; }
        if (remember) rememberLast(p, portal);
        Native950Housing.leave(p);
        return true;
    }

    /** Exit portal furniture: Exit / Exit to another portal / Exit to last destination (cache loc ops 1..3). */
    static boolean exitPortal(final Player p, String option) {
        if ("Exit".equals(option)) {
            Player owner = Native950HousingScene.owner(p);
            return exitTo(p, defaultExit(owner == null ? p : owner), false);
        }
        if ("Exit to last destination".equals(option)) {
            Portal last = lastDestination(p);
            if (last == null) { p.sendMessage("You have not chosen another portal yet."); return true; }
            return exitTo(p, last, false);
        }
        if (!"Exit to another portal".equals(option)) return false;
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        for (final Portal portal : PORTALS) {
            String reason = refusal(p, portal);
            String label = reason == null ? portal.name : portal.name + " (level " + portal.level + (portal.quest == null ? "" : ", " + portal.quest) + ")";
            choices.add(new Native950ProductionMenu.Choice(label, () -> exitTo(p, portal, true)));
        }
        Native950HousingFurniture.menu(p, "Choose a house portal", choices);
        return true;
    }

    /**
     * Arrival tiles inside a house, most preferred first: the tile in front of the placed house portal (wiki: players
     * land north or south of it depending on how it is rotated), then its other sides. Empty when none is placed.
     */
    static List<int[]> houseArrivals(Native950HousingState state) {
        List<int[]> out = new ArrayList<int[]>();
        for (Native950HousingState.Furniture f : state.furniture()) {
            Native950HousingCatalog.Furniture d = Native950HousingCatalog.furniture(f.itemId);
            if (d == null || !"exitportal".equals(d.limitGroup())) continue;
            int w = d.width(f.rotation), h = d.height(f.rotation), mx = f.x + (w - 1) / 2, my = f.y + (h - 1) / 2;
            int[][] sides = { { mx, f.y - 1 }, { f.x + w, my }, { mx, f.y + h }, { f.x - 1, my } };
            for (int k = 0; k < 4; k++) { int[] s = sides[(f.rotation + k) & 3]; out.add(new int[] { s[0], s[1], f.z }); }
            for (int k = 0; k < 4; k++) { int[] s = sides[(f.rotation + k) & 3]; for (int d2 = -1; d2 <= 1; d2 += 2)
                out.add(new int[] { s[0] + ((k & 1) == 0 ? d2 : 0), s[1] + ((k & 1) == 0 ? 0 : d2), f.z }); }
        }
        return out;
    }

    public static boolean houseExitPortal(Native950HousingCatalog.Furniture d) { return d != null && "exitportal".equals(d.limitGroup()); }
}
