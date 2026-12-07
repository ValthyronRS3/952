package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Free plank processing at a sawmill and the Fort Forinthry workshop benches.
 *
 * <ul>
 *   <li>139148 Sawmill [Cut plank] (Rimmington 2942,3219) - logs into planks, 2 ticks each, free.</li>
 *   <li>125052 Sawmill [Process planks] (Fort Forinthry) - logs into planks and planks into refined
 *       planks (4 ticks).</li>
 *   <li>125054 Woodworking bench [Construct frames] - refined planks into timber frames (12 ticks).</li>
 *   <li>125053 Stonecutter [Cut stone] - limestone bricks into stone wall segments (4 ticks).</li>
 * </ul>
 *
 * Every level, tick count, input and XP value in this family comes from the cache ({@code 2645},
 * {@code 5446}, {@code 2655+n}/{@code 2665+n}, {@code 2697}) and matches the wiki exactly.
 */
public final class Native950Sawmill {
    private Native950Sawmill() { }

    static final int RIMMINGTON_SAWMILL = 139148, FORT_SAWMILL = 125052, STONECUTTER = 125053, WOODWORKING_BENCH = 125054;

    /** SKILLS11 construction: the Workshop's sawmill in the 950 map is multiloc 125240 (varbit 52502, both forms 125052). */
    static final int FORT_SAWMILL_MULTILOC = 125240;

    /** The station id behind a clicked object: the Fort Forinthry sawmill multiloc resolves to its 125052 form. */
    static int stationId(WorldObject o) {
        if (o == null) return -1;
        if (o.getId() == FORT_SAWMILL_MULTILOC) {
            ObjectDefinitions d = o.getDefinitions();
            return d.loaded && d.transforms != null && d.transforms.length > 0 && d.transforms[0] == FORT_SAWMILL ? FORT_SAWMILL : -1;
        }
        return o.getId();
    }

    public static boolean isStation(WorldObject o) {
        if (o == null || o.getType() < 0 || o.getType() > 22) return false;
        int id = stationId(o);
        if (!Native950ConstructionAssets.pin("object", id)) return false;
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (!d.loaded || d.transforms != null || d.sizeX < 1 || d.sizeX > 8 || d.sizeY < 1 || d.sizeY > 8) return false;
        return id == RIMMINGTON_SAWMILL || id == FORT_SAWMILL || id == STONECUTTER || id == WOODWORKING_BENCH;
    }

    public static boolean handles(WorldObject o, int option) {
        if (!isStation(o) || option < 1 || option > 5) return false;
        String op = ObjectDefinitions.getObjectDefinitions(stationId(o)).options[option - 1];
        return "Cut plank".equalsIgnoreCase(op) || "Process planks".equalsIgnoreCase(op)
                || "Construct frames".equalsIgnoreCase(op) || "Cut stone".equalsIgnoreCase(op);
    }

    public static boolean inReach(Player p, WorldObject o) {
        return p != null && isStation(o) && p.getNextWalkDirection() == -1 && !p.hasTeleported()
                && Native950Mining.current(o) && Native950Mining.inReach(p, o);
    }

    /** Recipe families this station processes. */
    private static boolean accepts(int objectId, Native950ConstructionTables.Family family) {
        switch (objectId) {
            case RIMMINGTON_SAWMILL: return family == Native950ConstructionTables.Family.PLANK;
            case FORT_SAWMILL: return family == Native950ConstructionTables.Family.PLANK
                    || family == Native950ConstructionTables.Family.REFINED;
            case WOODWORKING_BENCH: return family == Native950ConstructionTables.Family.FRAME;
            case STONECUTTER: return family == Native950ConstructionTables.Family.MASONRY;
            default: return false;
        }
    }

    public static List<Native950ConstructionTables.Row> rows(WorldObject o) {
        if (!isStation(o)) return Collections.emptyList();
        List<Native950ConstructionTables.Row> list = new ArrayList<Native950ConstructionTables.Row>();
        for (Native950ConstructionTables.Row row : Native950ConstructionTables.rows())
            if (accepts(stationId(o), row.family)) list.add(row);
        return list;
    }

    public static List<Native950ProductionMenu.Choice> choices(final Player p, final WorldObject o) {
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        if (!inReach(p, o)) return list;
        int level = p.getSkills().getLevel(com.rs.game.player.Skills.CONSTRUCTION);
        for (final Native950ConstructionTables.Row row : rows(o)) {
            if (row.level > level) continue;
            boolean holdsMaterial = false;
            for (Item input : row.recipe.consumed()) holdsMaterial |= p.getInventory().containsItem(input.getId(), 1);
            if (!holdsMaterial && Native950ConstructionMaterials.maximum(p, row.recipe) < 1) continue;
            list.add(new Native950ProductionMenu.Choice(row.name + " (level " + row.level + ")", row.recipe,
                    new java.util.function.IntConsumer() {
                        @Override public void accept(int quantity) { start(p, o, row.recipe, quantity); }
                    }));
        }
        if (list.isEmpty()) p.sendMessage(message(o));
        return list;
    }

    private static String message(WorldObject o) {
        switch (stationId(o)) {
            case STONECUTTER: return "Bring limestone bricks to cut stone wall segments here.";
            case WOODWORKING_BENCH: return "Bring refined planks to construct timber frames here.";
            case FORT_SAWMILL: return "Bring logs or planks to process here.";
            default: return "Bring logs to cut into planks here.";
        }
    }

    public static boolean start(Player p, WorldObject o, Native950Production.Recipe r, int quantity) {
        if (p == null || r == null || quantity < 1 || quantity > 10000 || !inReach(p, o)) return false;
        Native950ConstructionTables.Row row = Native950ConstructionTables.row(r);
        if (row == null || !accepts(stationId(o), row.family)) return false;
        p.setNextFaceWorldTile(o);
        final WorldObject station = o;
        return p.getActionManager().setAction(new Native950ConstructionAction(row, quantity) {
            @Override protected boolean environment(Player player) { return inReach(player, station); }
            @Override protected boolean complete(Player player) {
                if (!super.complete(player)) return false;
                Native950AchievementRegionalChains.sawmill(player, station, recipe);
                return true;
            }
        });
    }

    public static boolean acceptsItem(WorldObject o, int id) {
        if (!isStation(o)) return false;
        for (Native950ConstructionTables.Row row : rows(o)) if (row.recipe.usesInput(id)) return true;
        return false;
    }
}
