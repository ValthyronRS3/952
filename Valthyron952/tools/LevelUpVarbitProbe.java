package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;

/** Do the 910 level-up varbits and the per-skill flash varbits still exist in the 950 cache? */
public final class LevelUpVarbitProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]).toAbsolutePath().normalize());
        Index varbits = Cache.STORE.getIndexes()[2];
        int[] ids = {31168, 31169, 3267, 3282, 3291, 20114, 30199, 5188};
        for (int id : ids) {
            byte[] raw = varbits.getFile(69, id);
            String detail = "absent";
            if (raw != null) {
                VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(id);
                detail = "bytes=" + raw.length + " baseVar=" + d.baseVar + " bits=" + d.startBit + ".." + d.endBit;
            }
            System.out.println("varbit " + id + ": " + detail);
        }
        System.out.println("index2/69 valid files = " + varbits.getValidFilesCount(69));
    }
}
