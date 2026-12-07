package com.rs.tools.instancing;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.ObjectData;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.network.io.InputStream;
import com.rs.utils.Utils;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;

/**
 * Read-only scan of every map square in cache index 5 for placements of the given object ids.
 *
 * <p>Used to locate the source chunks an instance template has to copy. The locations stream is
 * decoded exactly as {@code Region.loadMapObjects} decodes it; nothing is written.
 *
 * <p>Usage: {@code ObjectPlacementScan <cache> <id>[,<id>...]}, or a name with {@code name:}.
 */
public final class ObjectPlacementScan {
    private ObjectPlacementScan() { }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) throw new IllegalArgumentException("Usage: ObjectPlacementScan <cache> <ids|name:Text>");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Set<Integer> wanted = new HashSet<Integer>();
        boolean all = false;
        int onlySquareX = -1, onlySquareY = -1;
        if (args[1].startsWith("square:")) {
            String[] parts = args[1].substring(7).split(",");
            onlySquareX = Integer.parseInt(parts[0].trim());
            onlySquareY = Integer.parseInt(parts[1].trim());
            all = true;
        } else if (args[1].startsWith("name:")) {
            String name = args[1].substring(5);
            for (int id = 0; id < 200000; id++) {
                ObjectDefinitions definitions;
                try { definitions = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable ignored) { continue; }
                if (definitions != null && name.equalsIgnoreCase(definitions.name)) wanted.add(Integer.valueOf(id));
            }
            System.out.println("# " + wanted.size() + " object ids named " + name + ": " + wanted);
        } else {
            for (String part : args[1].split(",")) wanted.add(Integer.valueOf(part.trim()));
        }
        Index index = Cache.STORE.getIndexes()[5];
        int squares = 0, hits = 0;
        for (int regionX = 0; regionX <= 127; regionX++) {
            for (int regionY = 0; regionY <= 255; regionY++) {
                if (onlySquareX >= 0 && (regionX != onlySquareX || regionY != onlySquareY)) continue;
                int archive = Utils.getMapArchiveId(regionX, regionY);
                if (!index.fileExists(archive, 0)) continue;
                byte[] data;
                try { data = index.getFile(archive, 0); } catch (Throwable unreadable) { continue; }
                if (data == null) continue;
                squares++;
                InputStream stream = new InputStream(data);
                int objectId = -1, increment;
                try {
                    while ((increment = stream.readSmart2()) != 0) {
                        objectId += increment;
                        int location = 0, step;
                        while ((step = stream.readUnsignedSmart()) != 0) {
                            location += step - 1;
                            int x = (location >> 6) & 0x3f, y = location & 0x3f, plane = location >> 12;
                            ObjectData placement = new ObjectData(stream);
                            if (!all && !wanted.contains(Integer.valueOf(objectId))) continue;
                            hits++;
                            int worldX = (regionX << 6) + x, worldY = (regionY << 6) + y;
                            System.out.println("HIT id=" + objectId + " name="
                                    + ObjectDefinitions.getObjectDefinitions(objectId).name
                                    + " square=" + regionX + "," + regionY
                                    + " tile=" + worldX + "," + worldY + "," + plane
                                    + " chunk=" + (worldX >> 3) + "," + (worldY >> 3)
                                    + " type=" + placement.type + " rot=" + placement.rotation);
                        }
                    }
                } catch (Throwable truncated) {
                    System.out.println("# square " + regionX + "," + regionY + " locations undecodable: " + truncated);
                }
            }
        }
        System.out.println("# scanned " + squares + " map squares, " + hits + " placements");
    }
}
