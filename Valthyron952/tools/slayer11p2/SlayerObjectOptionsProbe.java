package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;

/** SKILLS11P2 slayer: name, options and size of the given object ids. */
public final class SlayerObjectOptionsProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) {
            int id = Integer.parseInt(a[i]);
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("OBJDEF\t" + id + "\t" + d.name + "\topts=" + java.util.Arrays.toString(d.options) + "\tsize=" + d.sizeX + "x" + d.sizeY
                    + "\ttransforms=" + (d.transforms == null ? null : java.util.Arrays.toString(d.transforms)) + "\tvar=" + d.configFileId);
        }
    }
}
