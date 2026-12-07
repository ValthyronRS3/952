package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;

/** r6 systemsui: decodes every varbit this stream binds and checks the varps exist (read-only). */
public final class SystemsUiVarProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] varbits = {28041, 42883, 42884, 42885, 42898, 42899, 42900, 42901, 42902, 42903, 42904, 42905, 42906, 42907, 42908, 42909,
                55460, 50890, 50891, 50892, 50893, 1899};
        for (int id : varbits) {
            VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(id);
            byte[] raw = Cache.STORE.getIndexes()[2].getFile(69, id);
            System.out.println("varbit " + id + " varp=" + d.baseVar + " bits=" + d.startBit + ".." + d.endBit + " raw=" + (raw == null ? -1 : raw.length));
        }
        for (int varp : new int[] {8259, 8260, 8261, 8262, 8263, 8264, 8265, 8266, 8267, 11718, 10348, 689}) {
            byte[] raw = Cache.STORE.getIndexes()[2].getFile(60, varp);
            System.out.println("varp " + varp + " raw=" + (raw == null ? "MISSING" : raw.length + " bytes"));
        }
    }
}
