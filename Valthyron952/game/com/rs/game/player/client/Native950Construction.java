package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Post-rework Construction furniture, built at a furniture workbench or a player-owned-house workbench.
 *
 * <p>The 13 July 2026 Player Owned Housing rework deleted flatpacks and replaced them with the furniture
 * items this class builds. Levels, build ticks, materials, alternative-nail structs and tools come from
 * the 950 cache; experience comes from the wiki table in
 * {@code resources/native950/construction-fourthpass-950.tsv} because no cache field carries post-rework
 * furniture XP. See {@link Native950ConstructionTables} and reports/construction.md.
 */
public final class Native950Construction {
    private Native950Construction() { }

    /** Furniture workbenches (no level cap) and player-owned-house workbenches (capped). */
    static final int[] FURNITURE_WORKBENCH = { 139147, 139586 };
    private static final int[][] POH_WORKBENCH = { { 138127, 20 }, { 138128, 60 }, { 138129, 120 } };
    /** Pre-rework workbenches, kept only so existing worlds and the third-pass tests still work. */
    private static final int[] LEGACY_WORKBENCH_CAP = { 20, 40, 60, 80, 99 };

    static final String PLAN_OPTION = "Learn";
    static final String PROTEAN_OPTION = "Convert";
    private static final int[] PROTEAN_PLANK = { 30037, 56718 };

    private static Object store;
    private static List<Native950Production.Recipe> cached;

    /** Every furniture recipe; the plank/refined/frame/masonry families live in {@link Native950Sawmill}. */
    public static synchronized List<Native950Production.Recipe> recipes() {
        List<Native950ConstructionTables.Row> rows = Native950ConstructionTables.rows();
        if (rows.isEmpty()) return Collections.emptyList();
        if (store == com.rs.cache.Cache.STORE && cached != null) return cached;
        store = com.rs.cache.Cache.STORE;
        List<Native950Production.Recipe> list = new ArrayList<Native950Production.Recipe>();
        for (Native950ConstructionTables.Row row : rows)
            if (row.family == Native950ConstructionTables.Family.FURNITURE) list.add(row.recipe);
        cached = Collections.unmodifiableList(list);
        return cached;
    }

    public static boolean isStation(WorldObject o) {
        if (Native950ConstructionProteans.portable(o)) { Native950ConstructionProteans.verify(); return o.getType()==10; }
        if (o == null || o.getType() < 0 || o.getType() > 22 || !Native950ConstructionAssets.pin("object", o.getId())) return false;
        ObjectDefinitions d = o.getDefinitions();
        if (!d.loaded || d.transforms != null || d.sizeX < 1 || d.sizeX > 8 || d.sizeY < 1 || d.sizeY > 8) return false;
        return workbenchLimit(o.getId()) > 0;
    }

    /** Highest furniture level this station will build, or 0 when the object is not a workbench. */
    private static int workbenchLimit(int id) {
        if(id==Native950ConstructionProteans.OBJECT)return 120;
        for (int furniture : FURNITURE_WORKBENCH) if (furniture == id) return 120;
        for (int[] poh : POH_WORKBENCH) if (poh[0] == id) return poh[1];
        if (id >= 13704 && id <= 13708) return LEGACY_WORKBENCH_CAP[id - 13704];
        return 0;
    }

    public static int workbenchLimit(WorldObject o) {
        return o == null || !isStation(o) ? 0 : workbenchLimit(o.getId());
    }

    public static boolean handles(WorldObject o, int option) {
        if (!isStation(o) || option < 1 || option > 5) return false;
        String op = o.getDefinitions().options[option - 1];
        // "Construct" is the current furniture workbench, "Work at" the current POH benches,
        // "Work-at" the pre-rework workbenches that are still in the cache.
        return "Make Flatpacks".equalsIgnoreCase(op) || "Construct".equalsIgnoreCase(op) || "Work at".equalsIgnoreCase(op) || "Work-at".equalsIgnoreCase(op);
    }

    public static boolean inReach(Player p, WorldObject o) {
        return p != null && isStation(o) && (!Native950ConstructionProteans.portable(o)||Native950ConstructionProteans.bonus(p,o)) && p.getNextWalkDirection() == -1 && !p.hasTeleported()
                && Native950Mining.current(o) && Native950Mining.inReach(p, o);
    }

    /**
     * Effective Construction level for the station's level gate: base level plus the hidden crystal-saw
     * and sculpting-chisel boost. The boost never changes the XP awarded (Furniture workbench).
     */
    public static int effectiveLevel(Player p) {
        return p.getSkills().getLevel(com.rs.game.player.Skills.CONSTRUCTION) + Native950ConstructionTables.hiddenBoost(p);
    }

    /** A furniture plan the player has not learned hides its product entirely (Furniture plans). */
    public static boolean unlocked(Player p, int productId) {
        Set<Integer> plans = Native950ConstructionTables.plans(productId);
        if (plans.isEmpty()) return true;
        for (int plan : plans) if (Native950ConstructionPlans.learned(p, plan)) return true;
        return false;
    }

    /**
     * Two-level fallback material menu. Ordinary workbench clicks use Native950HousingUi interface1516.
     * This fallback keeps the same station, plan and carried/plank-box material bounds.
     */
    public static List<Native950ProductionMenu.Choice> choices(Player p, WorldObject o) {
        List<Native950ProductionMenu.Choice> empty = new ArrayList<Native950ProductionMenu.Choice>();
        if (!inReach(p, o)) return empty;
        Map<String, List<Native950ConstructionTables.Row>> groups = new LinkedHashMap<String, List<Native950ConstructionTables.Row>>();
        for (Native950ConstructionTables.Row row : buildable(p, workbenchLimit(o))) {
            String key = material(row);
            List<Native950ConstructionTables.Row> bucket = groups.get(key);
            if (bucket == null) groups.put(key, bucket = new ArrayList<Native950ConstructionTables.Row>());
            bucket.add(row);
        }
        if (groups.isEmpty()) {
            p.sendMessage("Bring a hammer, a saw and the materials for a piece of furniture you can build here."
                    + " Plank furniture also needs nails of any grade.");
            return empty;
        }
        if (groups.size() == 1) return rowChoices(p, o, groups.values().iterator().next());
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        for (final Map.Entry<String, List<Native950ConstructionTables.Row>> group : groups.entrySet()) {
            final Player player = p;
            final WorldObject station = o;
            list.add(new Native950ProductionMenu.Choice(group.getKey() + " (" + group.getValue().size() + ")",
                    (Runnable) new Runnable() {
                        @Override public void run() {
                            Native950ProductionMenu menu = player.getInterfaceManager().getNative950ProductionMenu();
                            if (menu == null || !inReach(player, station)) return;
                            menu.openChoices("Construct: " + group.getKey(), rowChoices(player, station, group.getValue()));
                        }
                    }));
        }
        return list;
    }

    private static List<Native950ProductionMenu.Choice> rowChoices(final Player p, final WorldObject o,
                                                                   List<Native950ConstructionTables.Row> rows) {
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        for (final Native950ConstructionTables.Row row : rows)
            list.add(new Native950ProductionMenu.Choice(row.name + " (level " + row.level + ")", row.recipe,
                    new java.util.function.IntConsumer() {
                        @Override public void accept(int quantity) { start(p, o, row.recipe, quantity); }
                    }));
        return list;
    }

    /** Rows the player could actually start here right now: station cap, level, plan and materials. */
    private static List<Native950ConstructionTables.Row> buildable(Player p, int cap) {
        List<Native950ConstructionTables.Row> list = new ArrayList<Native950ConstructionTables.Row>();
        int level = effectiveLevel(p);
        for (Native950ConstructionTables.Row row : Native950ConstructionTables.rows()) {
            if (row.family != Native950ConstructionTables.Family.FURNITURE) continue;
            if (row.level > cap || row.level > level || !unlocked(p, row.itemId)) continue;
            if (Native950ConstructionMaterials.maximum(p, row.recipe) < 1) continue;
            list.add(row);
        }
        return list;
    }

    /** Group key: the first non-nail cache input, which is the piece's primary material. */
    private static String material(Native950ConstructionTables.Row row) {
        for (Item input : row.recipe.consumed()) {
            if (Native950ConstructionTables.isNail(input.getId())) continue;
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(input.getId());
            if (d != null && d.loaded && d.name != null) return d.name;
        }
        return "Other materials";
    }

    public static boolean start(Player p, WorldObject o, Native950Production.Recipe r, int quantity) {
        if (p == null || r == null || quantity < 1 || quantity > 10000 || !recipes().contains(r) || !inReach(p, o)) return false;
        Native950ConstructionTables.Row row = Native950ConstructionTables.row(r);
        if (row == null) return false;
        int cap = workbenchLimit(o);
        if (row.level > cap) {
            p.sendMessage("This workbench only builds furniture up to level " + cap + ". Use a furniture workbench.");
            return false;
        }
        if (!unlocked(p, row.itemId)) {
            p.sendMessage("You need to learn the furniture plans for " + row.name + " first.");
            return false;
        }
        if (row.level > effectiveLevel(p)) {
            p.sendMessage("You need level " + row.level + " Construction to build " + row.name + ".");
            return false;
        }
        p.setNextFaceWorldTile(o);
        final WorldObject station = o;
        return p.getActionManager().setAction(new Native950ConstructionAction(row, quantity, o) {
            @Override protected boolean environment(Player player) { return inReach(player, station); }
        });
    }

    public static boolean acceptsItem(WorldObject o, int id) {
        if (!isStation(o)) return false;
        if(Native950ConstructionProteans.plank(id))return true;
        for (Native950Production.Recipe r : recipes()) {
            if (r.usesInput(id)) return true;
            for (int tool : r.tools()) if (tool == id) return true;
        }
        return false;
    }

    // ---- Backpack routes: learning a furniture plan and converting protean planks -------------------

    public static boolean handlesItem(int itemId, String option) {
        if (option == null) return false;
        if (PLAN_OPTION.equalsIgnoreCase(option)) return Native950ConstructionTables.allPlans().contains(itemId);
        if (PROTEAN_OPTION.equalsIgnoreCase(option)) for (int plank : PROTEAN_PLANK) if (plank == itemId) return true;
        return false;
    }

    /** "Learn" on a furniture-plan item: consume it and unlock its furniture permanently. */
    public static void learn(Player p, int slot, int itemId) {
        if (!Native950ConstructionTables.allPlans().contains(itemId)) return;
        if (Native950ConstructionPlans.learned(p, itemId)) {
            p.sendMessage("You have already learned these furniture plans.");
            return;
        }
        if (!Native950Skilling.exchangeSlot(p, slot, itemId, 1, new Item[0])) return;
        Native950ConstructionPlans.learn(p, itemId);
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(itemId);
        p.sendMessage("You learn how to build " + (d != null && d.name != null && d.name.length() > 17
                ? d.name.substring(17) : "this furniture") + ".");
    }

    /** Compatibility entry for callers already beside an actual workbench; never trains away from a station. */
    public static List<Native950ProductionMenu.Choice> proteanChoices(final Player p,int plankId){
        return Native950ConstructionProteans.nearbyChoices(p,plankId);
    }

    public static List<Native950ItemCatalog.Entry> itemEntries() {
        Map<Integer, Native950ItemCatalog.Entry> entries = new LinkedHashMap<Integer, Native950ItemCatalog.Entry>();
        for (Native950ItemCatalog.Entry entry : Native950FarmingConstructionAssets.entries()) entries.put(entry.id, entry);
        for (Native950ItemCatalog.Entry entry : Native950ConstructionAssets.entries()) entries.put(entry.id, entry);
        return Collections.unmodifiableList(new ArrayList<Native950ItemCatalog.Entry>(entries.values()));
    }

    /**
     * Startup gate. Every pinned asset must still hash to its recorded bytes, the table must not have
     * shrunk, and three known rows spanning the 1-120 progression must resolve with their exact values.
     */
    public static void verifyCacheBindings() {
        Native950FarmingConstructionAssets.verify();
        Native950ConstructionAssets.verify();
        List<Native950ConstructionTables.Row> rows = Native950ConstructionTables.rows();
        if (rows.size() < 651) throw new IllegalStateException("Expected at least 651 Construction rows, got " + rows.size());
        spotCheck(61929, 1, 58);     // Crude wooden chair
        spotCheck(61977, 33, 480);   // Oak larder
        spotCheck(62581, 110, 4160); // Eternal long table
        spotCheck(960, 1, 3);        // Plank, cache XP
        Set<Integer> bands = new LinkedHashSet<Integer>();
        for (Native950ConstructionTables.Row row : rows) bands.add((row.level - 1) / 10);
        for (int band = 0; band < 12; band++)
            if (!bands.contains(band)) throw new IllegalStateException("No Construction recipe in level band " + (band * 10 + 1));
        if (recipes().size() < 597) throw new IllegalStateException("Expected at least 597 furniture recipes, got " + recipes().size());
    }

    private static void spotCheck(int itemId, int level, double xp) {
        Native950ConstructionTables.Row row = Native950ConstructionTables.row(itemId);
        if (row == null || row.level != level || Math.abs(row.xp - xp) > 0.0001)
            throw new IllegalStateException("Construction row " + itemId + " is not level " + level + " / " + xp + " XP");
    }
}
