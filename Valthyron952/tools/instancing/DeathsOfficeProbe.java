package com.rs.tools.instancing;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.List;

/**
 * Read-only map of Death's office in the 950 cache: which tiles of the copied rectangle are
 * walkable and where its named landmarks sit. Used to choose the instance's entry tile and the
 * tile Death is placed on, instead of inventing coordinates.
 */
public final class DeathsOfficeProbe {
    private DeathsOfficeProbe() { }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int chunkX = Integer.parseInt(args[1]), chunkY = Integer.parseInt(args[2]);
        int width = Integer.parseInt(args[3]), height = Integer.parseInt(args[4]);
        int minX = chunkX << 3, minY = chunkY << 3;
        int maxX = minX + (width << 3) - 1, maxY = minY + (height << 3) - 1;
        for (int x = minX; x <= maxX; x += 64)
            for (int y = minY; y <= maxY; y += 64)
                World.getRegion(((x >> 6) << 8) | (y >> 6), true);
        System.out.println("# walkable map of tiles " + minX + ".." + maxX + " x " + minY + ".." + maxY + " plane 0");
        for (int y = maxY; y >= minY; y--) {
            StringBuilder line = new StringBuilder(String.format("%4d ", y));
            for (int x = minX; x <= maxX; x++) line.append(World.isFloorFree(0, x, y) ? '.' : '#');
            System.out.println(line);
        }
        StringBuilder header = new StringBuilder("     ");
        for (int x = minX; x <= maxX; x++) header.append(x % 10);
        System.out.println(header + "   (x from " + minX + ")");
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int plane = 0; plane < 3; plane++) {
                    List<WorldObject> objects = null;
                    WorldObject[] all = World.getRegion(((x >> 6) << 8) | (y >> 6)).getAllObjects(plane, x & 63, y & 63);
                    if (all == null) continue;
                    for (WorldObject object : all) {
                        ObjectDefinitions definitions = ObjectDefinitions.getObjectDefinitions(object.getId());
                        if (definitions == null || definitions.name == null || "null".equals(definitions.name)) continue;
                        System.out.println("LOC " + definitions.name + " id=" + object.getId() + " tile=" + x + "," + y
                                + "," + plane + " type=" + object.getType() + " rot=" + object.getRotation()
                                + " size=" + definitions.getSizeX() + "x" + definitions.getSizeY()
                                + " options=" + java.util.Arrays.toString(definitions.options));
                    }
                    if (objects != null) objects.clear();
                }
            }
        }
        WorldTile centre = new WorldTile((minX + maxX) / 2, (minY + maxY) / 2, 0);
        System.out.println("# centre " + centre.getX() + "," + centre.getY() + " free=" + World.isFloorFree(0, centre.getX(), centre.getY()));
    }
}
