package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * SKILLS11P2 construction (shared capability "Fort workshop amenity multilocs", owner: construction): the Fort Forinthry
 * buildings' amenities are multilocs in the 950.1 map (probe {@code tools/skills11p2/FortAmenityProbe.java}); each one
 * follows its building's tier varbit and draws a plain child (the Workshop's anvil 125049 draws 125135 "Anvil" at tiers
 * 1-3 and nothing when unbuilt). The existing Smithing / Smelting / Invention / Archaeology / Cooking / Crafting / bank
 * handlers already accept those plain children, so this class does not touch them: the object-click lookup hands them a
 * per-player <em>view</em> - the drawn child at the multiloc's own tile, type and rotation - and the two map-identity
 * checks ({@code Native950Mining.current}, {@code Native950Woodcutting.current}) accept a view while its multiloc is still
 * placed and still draws that child for its viewer. One marked hook each (Native950Interactions.findObject, the bank-chest
 * lines, the two current() methods).
 *
 * <p>Wiki: Template:Workshop tiers (tier 1: "Inventor's workbench. Archaeologist's workbench and material storage
 * container. Furnace, two anvils, and two forges"), Template:Town Hall tiers ("Access to a bank chest"), Template:Chapel
 * tiers ("Bank chest"), Template:Kitchen tiers ("Access to the range, sink, and bank chest in the Kitchen"),
 * Template:Ranger's Workroom tiers ("Access to a bank chest. Access to a spinning wheel").
 */
public final class Native950ConstructionFortAmenities {
    private Native950ConstructionFortAmenities() { }

    /** Base multiloc -> what it is (the drawn child is read from the cache and the viewer's varbit, never hard coded). */
    static final Map<Integer, String> AMENITIES;
    static {
        Map<Integer, String> m = new LinkedHashMap<>();
        m.put(125049, "Workshop anvil"); m.put(125050, "Workshop forge"); m.put(125048, "Workshop furnace");
        m.put(125044, "Workshop inventor's workbench (Discover)"); m.put(125045, "Workshop inventor's workbench (Manufacture)");
        m.put(125046, "Workshop archaeologist's workbench"); m.put(125047, "Workshop material storage container");
        m.put(125239, "Workshop bank chest");
        m.put(125023, "Town Hall bank chest");
        m.put(124899, "Chapel bank chest");
        m.put(125195, "Kitchen range"); m.put(125198, "Kitchen bank chest");
        m.put(125720, "Ranger's Workroom bank chest"); m.put(125721, "Ranger's Workroom spinning wheel");
        m.put(127675, "Botanist's workbench"); // SKILLS15 herblore: Mix potions / Take vials (Native950HerbloreSkills15)
        AMENITIES = Collections.unmodifiableMap(m);
    }
    /** The Workshop's material storage container follows its own varbit (52595; forms 117403 / 117404 by value 1 / 2). */
    static final int STORAGE_VARBIT = 52595;

    static boolean isAmenity(int baseId) { return AMENITIES.containsKey(baseId); }

    private static volatile java.util.Set<Integer> children;
    /** Every form any amenity multiloc can draw (cheap pre-filter for the current() hooks). */
    static java.util.Set<Integer> childIds() {
        java.util.Set<Integer> c = children;
        if (c != null) return c;
        java.util.Set<Integer> out = new java.util.HashSet<>();
        try {
            for (int base : AMENITIES.keySet()) { ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(base);
                if (d != null && d.transforms != null) for (int t : d.transforms) if (t > 0) out.add(t); }
        } catch (RuntimeException noCache) { return Collections.emptySet(); }
        return children = Collections.unmodifiableSet(out);
    }

    /** The child a multiloc draws for {@code p} (client rule: value in [0, n-2] picks that form, anything else the last). */
    static int drawn(Player p, WorldObject base) {
        if (p == null || base == null) return -1;
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(base.getId());
        if (d == null || d.transforms == null || d.transforms.length == 0) return -1;
        int value;
        try {
            if (d.configFileId >= 0) value = p.getVarsManager().getBitValue(d.configFileId);
            else if (d.configId >= 0) value = p.getVarsManager().getValue(d.configId);
            else return -1;
        } catch (RuntimeException noVarbit) { return -1; }
        int n = d.transforms.length;
        return value >= 0 && value < n - 1 ? d.transforms[value] : d.transforms[n - 1];
    }

    /** A per-player view of an amenity multiloc as the child it draws. */
    public static final class View extends WorldObject {
        private static final long serialVersionUID = 1L;
        final WorldObject base; final Player viewer;
        View(WorldObject base, int child, Player viewer) {
            super(child, base.getType(), base.getRotation(), base.getX(), base.getY(), base.getPlane());
            this.base = base; this.viewer = viewer;
        }
        public WorldObject base() { return base; }
    }

    private static final Map<Player, Map<Long, View>> VIEWS = Collections.synchronizedMap(new WeakHashMap<Player, Map<Long, View>>());

    /** Stable cache key: base id + tile + type + rotation (not WorldObject identity - slot walks allocate new instances). */
    private static long viewKey(WorldObject base, int child) {
        return (((long) base.getId() & 0xffffffffL) << 32)
                ^ (((long) base.getX() & 0xffffL) << 16)
                ^ (((long) base.getY() & 0xffffL) << 8)
                ^ (((long) base.getPlane() & 3L) << 6)
                ^ (((long) base.getType() & 31L) << 1)
                ^ (base.getRotation() & 3L)
                ^ (((long) child) * 0x9e3779b97f4a7c15L);
    }

    /**
     * Object-click lookup hook: when {@code mapObject} is a fort amenity multiloc whose drawn child for {@code p} is
     * {@code clickedId}, the (stable, cached) view of it; otherwise null. The same instance comes back on every lookup,
     * so the interaction code's identity re-checks hold.
     */
    public static WorldObject view(Player p, WorldObject mapObject, int clickedId) {
        if (p == null || mapObject == null || mapObject instanceof View || !isAmenity(mapObject.getId())) return null;
        int child = drawn(p, mapObject);
        if (child < 0 || child != clickedId) return null;
        return cachedView(p, mapObject, child);
    }

    /**
     * Click fallback when {@link #view} misses because drawn() disagreed with the client: if the
     * multiloc can draw this bank-chest child, return a view of it so Use still opens the bank.
     * Refuses when the server currently draws a non-bank form (mud/crate). Allows when drawn is a
     * bank chest, or when drawn failed ({@code < 0}, e.g. missing varbit defs) while the client
     * already shows the chest.
     */
    public static WorldObject viewBankChest(Player p, WorldObject mapObject, int clickedId) {
        if (p == null || mapObject == null || mapObject instanceof View || !isAmenity(mapObject.getId())) return null;
        if (!isFortBankChild(clickedId)) return null;
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(mapObject.getId());
        if (d == null || d.transforms == null) return null;
        boolean canDraw = false;
        for (int t : d.transforms) if (t == clickedId) { canDraw = true; break; }
        if (!canDraw) return null;
        int child = drawn(p, mapObject);
        // Mud/crate/empty: the building is not showing a bank chest - do not open.
        if (child >= 0 && !isFortBankChild(child)) return null;
        return cachedView(p, mapObject, clickedId);
    }

    /** True when this multiloc base can draw a Bank chest child (Workshop / Town Hall / Chapel / Kitchen / Ranger). */
    public static boolean isBankChestAmenity(int baseId) {
        if (!isAmenity(baseId)) return false;
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(baseId);
        if (d == null || d.transforms == null) return false;
        for (int t : d.transforms) if (t > 0 && isFortBankChild(t)) return true;
        return false;
    }

    /**
     * The bank-chest view for an amenity multiloc that is currently drawing a Bank chest (or whose
     * drawn() could not be read). Null when the amenity is showing mud/crate/empty.
     * The 950 client often clicks the base id (e.g. Workshop 125239) with option 2 rather than the
     * drawn child 125115 - this is the path that opens Use for that click.
     */
    public static WorldObject bankChestView(Player p, WorldObject mapObject) {
        if (p == null || mapObject == null || mapObject instanceof View || !isBankChestAmenity(mapObject.getId()))
            return null;
        int child = drawn(p, mapObject);
        if (child >= 0 && !isFortBankChild(child)) return null; // mud / crate
        if (child < 0) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(mapObject.getId());
            child = -1;
            if (d != null && d.transforms != null)
                for (int t : d.transforms) if (t > 0 && isFortBankChild(t)) { child = t; break; }
            if (child < 0) return null;
        }
        return cachedView(p, mapObject, child);
    }

    /**
     * Resolve a fort bank-chest click at a tile when {@code findObject}'s slot walk returned null
     * (drawn varbit miss), or when the client clicked the amenity base id (125239) instead of the child.
     */
    public static WorldObject resolveBankClick(Player p, int clickedId, int x, int y, int plane) {
        if (p == null) return null;
        boolean childClick = isFortBankChild(clickedId), baseClick = isBankChestAmenity(clickedId);
        if (!childClick && !baseClick) return null;
        int regionId = new com.rs.game.WorldTile(x, y, plane).getRegionId();
        com.rs.game.Region map = World.getRegions().get(regionId);
        if (map == null || map.getObjects() == null) {
            try { map = World.getRegion(regionId, true); } catch (RuntimeException absent) { return null; }
        }
        if (map == null || map.getObjects() == null) return null;
        for (int slot = 0; slot < 4; slot++) {
            WorldObject at = map.getObjectWithSlot(plane, x & 63, y & 63, slot);
            if (at == null) continue;
            if (baseClick && at.getId() == clickedId) {
                WorldObject resolved = bankChestView(p, at);
                if (resolved != null) return resolved;
            }
            if (childClick) {
                WorldObject resolved = view(p, at, clickedId);
                if (resolved != null) return resolved;
                resolved = viewBankChest(p, at, clickedId);
                if (resolved != null) return resolved;
            }
            // Drawn child click landed on the amenity base in this slot.
            if (childClick && isBankChestAmenity(at.getId())) {
                WorldObject resolved = viewBankChest(p, at, clickedId);
                if (resolved == null) resolved = bankChestView(p, at);
                if (resolved != null) return resolved;
            }
        }
        return null;
    }

    private static View cachedView(Player p, WorldObject mapObject, int child) {
        Map<Long, View> mine;
        synchronized (VIEWS) { mine = VIEWS.get(p); if (mine == null) { mine = new HashMap<>(); VIEWS.put(p, mine); } }
        long key = viewKey(mapObject, child);
        synchronized (mine) {
            View v = mine.get(key);
            if (v == null || v.getId() != child) { v = new View(mapObject, child, p); mine.put(key, v); }
            return v;
        }
    }

    public static boolean isView(WorldObject o) { return o instanceof View; }
    /** The fort amenity multiloc actually placed under {@code o}'s tile/type, or null. */
    private static WorldObject baseUnder(WorldObject o) {
        WorldObject actual = World.getRegion(o.getRegionId()).getObjectWithType(o.getPlane(), o.getXInRegion(), o.getYInRegion(), o.getType());
        return actual != null && actual.getId() != o.getId() && isAmenity(actual.getId()) && actual.getRotation() == o.getRotation() ? actual : null;
    }
    /**
     * True for a view, and for a plain copy of one (a station screen keeps {@code new WorldObject(view)}): an object whose
     * id is one of the forms of the fort amenity multiloc placed at its tile.
     */
    public static boolean isAmenityForm(WorldObject o) {
        if (o instanceof View) return true;
        if (o == null || !childIds().contains(o.getId())) return false;
        WorldObject base = baseUnder(o);
        if (base == null) return false;
        for (int t : base.getDefinitions().transforms) if (t == o.getId()) return true;
        return false;
    }
    /**
     * Map-identity hook for the current() checks. A view: its multiloc is still placed and still draws that child for its
     * viewer. A copy (no viewer): its multiloc is still placed under it (the click that made it was checked per player).
     */
    public static boolean current(WorldObject o) {
        if (o instanceof View) {
            View v = (View) o;
            WorldObject actual = World.getRegion(v.base.getRegionId()).getObjectWithType(v.base.getPlane(), v.base.getXInRegion(), v.base.getYInRegion(), v.base.getType());
            return actual != null && actual.getId() == v.base.getId() && actual.getRotation() == v.base.getRotation()
                    && drawn(v.viewer, v.base) == v.getId();
        }
        return isAmenityForm(o);
    }

    /** True when this id is a fort amenity form named Bank chest with a Use option (125115 / 134035 / 115427). */
    public static boolean isFortBankChild(int id) {
        if (id <= 0 || !childIds().contains(id)) return false;
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (d == null || !"Bank chest".equals(d.name) || d.options == null) return false;
        for (String op : d.options) if ("Use".equals(op)) return true;
        return false;
    }

    private static boolean bankChestDefs(WorldObject o) {
        ObjectDefinitions d = o == null ? null : o.getDefinitions();
        if (d == null || !"Bank chest".equals(d.name) || d.options == null) return false;
        for (String op : d.options) if ("Use".equals(op)) return true;
        return false;
    }

    /**
     * Bank-chest hook: a view of a fort bank chest (Town Hall, Workshop, Chapel, Kitchen, Ranger's Workroom).
     * A resolved click view is enough - {@link #current} is not required here (bank open is instantaneous;
     * {@code getObjectWithType} can miss a multiloc that {@code findObject}'s slot walk already resolved).
     */
    public static boolean isBankChest(Player p, WorldObject o) {
        if (p == null || o == null) return false;
        if (o instanceof View) {
            View view = (View) o;
            return view.viewer == p && bankChestDefs(view);
        }
        // Amenity form copies (or a bare child id on the amenity tile) resolve to the player's view.
        if (isFortBankChild(o.getId()) && bankChestDefs(o)) {
            WorldObject base = baseUnder(o);
            if (base != null) {
                WorldObject resolved = view(p, base, o.getId());
                if (resolved instanceof View) return ((View) resolved).viewer == p;
            }
            // Drawn child id on the amenity tile without a live multiloc still banks (prebuilt / map edge cases).
            return true;
        }
        WorldObject base = baseUnder(o);
        if (base == null) return false;
        WorldObject resolved = view(p, base, o.getId());
        return resolved instanceof View && ((View) resolved).viewer == p && bankChestDefs(resolved);
    }

    /** Login: the Workshop's material storage container is part of Workshop tier 1 (APPROX: form 1 = "Deposit all" first). */
    static void publish(Player p) {
        int workshop = Native950ConstructionFort.state(p).tier("workshop");
        Native950ConstructionFort.varbit(p, STORAGE_VARBIT, workshop > 0 ? 1 : 0);
    }

    /** Test seam. */
    static void forget(Player p) { VIEWS.remove(p); }
}
