package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Read-only probe for stream officeexit. Builds Death's office instance exactly as a death does,
 * then answers the question the round-3 comment asserted without measuring: which objects inside
 * the copied office can the owner actually walk to and click?
 *
 * <p>Prints, for every object in the instance square: id, name, placement type, rotation, the
 * tile it landed on, its five option names, and the RouteFinder verdict from the entry tile
 * (0 = exact reach, >0 = a walk of that many steps, -1 = unreachable; "alt" = the router's
 * "lastIsAlternative", which {@code Native950Interactions.object} refuses).
 */
public final class OfficeExitProbe {

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            Native950Bindings table = Native950Bindings.tryLoad();
            if (table == null) throw new IllegalStateException("bindings");
            Native950DeathsOffice.verifyCacheBindings();
            try (Native950InstanceAcceptance.Fixture f = new Native950InstanceAcceptance.Fixture(table)) {
                Native950Instances.Instance office = Native950DeathsOffice.send(f.player);
                for (int i = 0; i < 4; i++) f.tick(office);
                System.out.println("REGION " + office.regionId() + " (map square " + (office.regionId() >> 8)
                        + "," + (office.regionId() & 255) + ")");
                System.out.println("OWNER at " + f.player.getX() + "," + f.player.getY() + "," + f.player.getPlane());
                int baseX = (office.regionId() >> 8) << 6, baseY = (office.regionId() & 255) << 6;
                List<WorldObject> seen = new ArrayList<WorldObject>();
                for (int plane = 0; plane <= 2; plane++) {
                    for (int x = baseX; x < baseX + 64; x++) {
                        for (int y = baseY; y < baseY + 64; y++) {
                            for (int slot = 0; slot < 4; slot++) {
                                WorldObject o = World.getObjectWithSlot(new WorldTile(x, y, plane), slot);
                                if (o == null) continue;
                                boolean dup = false;
                                for (WorldObject had : seen)
                                    if (had.getId() == o.getId() && had.getX() == o.getX() && had.getY() == o.getY()
                                            && had.getPlane() == o.getPlane() && had.getType() == o.getType()) dup = true;
                                if (!dup) seen.add(o);
                            }
                        }
                    }
                }
                System.out.println("OBJECTS " + seen.size());
                for (WorldObject o : seen) {
                    ObjectDefinitions d = o.getDefinitions();
                    String name = d == null ? "?" : d.name;
                    StringBuilder opts = new StringBuilder();
                    if (d != null && d.options != null)
                        for (int i = 0; i < d.options.length; i++)
                            opts.append(i == 0 ? "" : "|").append(d.options[i] == null ? "-" : d.options[i]);
                    boolean interesting = opts.length() > 0 && !opts.toString().replace("|", "").replace("-", "").isEmpty();
                    if (!interesting) continue;
                    int route = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, f.player.getX(), f.player.getY(),
                            f.player.getPlane(), f.player.getSize(), new ObjectStrategy(o), false);
                    boolean alt = RouteFinder.lastIsAlternative();
                    System.out.println("OBJ id=" + o.getId() + " name=" + name + " type=" + o.getType()
                            + " rot=" + o.getRotation() + " at " + o.getX() + "," + o.getY() + "," + o.getPlane()
                            + " opts=[" + opts + "] route=" + route + (alt ? " alt" : "")
                            + " sizeXY=" + (d == null ? "?" : d.getSizeX() + "x" + d.getSizeY())
                            + " clip=" + (d == null ? "?" : String.valueOf(d.getClipType())));
                }
                // The three landmarks the class names, by their copied tile, whatever their options.
                report(f, office, Native950DeathsOffice.DOOR_ID, "Death's door", 412, 684);
                report(f, office, Native950DeathsOffice.WARS_PORTAL_ID, "War's Retreat", 406, 677);
                report(f, office, Native950DeathsOffice.CLOSURE_DOOR_ID, "Closure's Study", 422, 677);
                report(f, office, Native950DeathsOffice.NOTE_ID, "Death's note", 414, 677);
                report(f, office, Native950DeathsOffice.BANK_CHEST_ID, "Bank chest", 415, 677);
                report(f, office, Native950DeathsOffice.COLLECTION_LOG_ID, "Collection log", 416, 680);
            } finally {
                Native950Instances.releaseAll();
            }
            return null;
        }).get(600, TimeUnit.SECONDS);
        System.out.println("PROBE DONE");
        System.exit(0);
    }

    private static void report(Native950InstanceAcceptance.Fixture f, Native950Instances.Instance office,
                               int id, String label, int sourceX, int sourceY) {
        WorldTile inside = office.tileOf(new WorldTile(sourceX, sourceY, 0));
        WorldObject found = null;
        for (int slot = 0; slot < 4 && found == null; slot++) {
            WorldObject placed = World.getObjectWithSlot(inside, slot);
            if (placed != null && placed.getId() == id) found = placed;
        }
        if (found == null) { System.out.println("LANDMARK " + label + " MISSING at " + inside.getX() + "," + inside.getY()); return; }
        int route = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, f.player.getX(), f.player.getY(),
                f.player.getPlane(), f.player.getSize(), new ObjectStrategy(found), false);
        boolean alt = RouteFinder.lastIsAlternative();
        ObjectDefinitions d = found.getDefinitions();
        StringBuilder opts = new StringBuilder();
        if (d != null && d.options != null)
            for (int i = 0; i < d.options.length; i++)
                opts.append(i == 0 ? "" : "|").append(d.options[i] == null ? "-" : d.options[i]);
        System.out.println("LANDMARK " + label + " id=" + id + " at " + found.getX() + "," + found.getY()
                + " type=" + found.getType() + " rot=" + found.getRotation()
                + " opts=[" + opts + "] route=" + route + (alt ? " alt" : ""));
    }
}
