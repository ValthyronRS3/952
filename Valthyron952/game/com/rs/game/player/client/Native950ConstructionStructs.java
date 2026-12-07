package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.network.io.InputStream;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/** SKILLS11 construction: read-only struct params (cache index 22), the same strict decoder the equipment code uses. */
final class Native950ConstructionStructs {
    private Native950ConstructionStructs() { }

    static Map<Integer, Object> params(int id) {
        if (Cache.STORE == null || id < 0) return Collections.emptyMap();
        byte[] bytes = Cache.STORE.getIndexes()[22].getFile(id >>> 5, id & 31);
        if (bytes == null) return Collections.emptyMap();
        InputStream in = new InputStream(bytes, true);
        Map<Integer, Object> params = new TreeMap<>();
        for (;;) {
            int opcode = in.readUnsignedByte();
            if (opcode == 0) break;
            if (opcode != 249) return Collections.emptyMap();
            int count = in.readUnsignedByte();
            for (int n = 0; n < count; n++) {
                int type = in.readUnsignedByte();
                int key = in.read24BitInt();
                params.put(key, type == 1 ? in.readString() : in.readInt());
            }
        }
        return params;
    }
}
