import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.player.client.ui.Native950CacheReader;

import java.nio.file.Paths;
import java.util.Map;

/**
 * Prints every parameter of the HUD/window slot structs behind enum 7716 keys, so a binding entry
 * can quote the cache's own NAME for a slot instead of inferring one. The death2 round-2
 * derivation established the convention: param 3493 is the authored slot name, 3505 the attach
 * component hash and 3503 the wrapper component hash.
 *
 * <pre>
 *   java ... UiDropSlotStructProbe950 &lt;cachePath&gt; &lt;structId&gt;...
 * </pre>
 *
 * Read-only.
 */
public final class UiDropSlotStructProbe950 {

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950CacheReader reader = new Native950CacheReader.Flat();
        for (int i = 1; i < args.length; i++) {
            int struct = Integer.parseInt(args[i].trim());
            RS3GeneralRequirementMap map = RS3GeneralRequirementMap.getMap(struct);
            System.out.println("struct " + struct + (map == null ? " ABSENT" : " params=" + map.getSize()));
            if (map == null) continue;
            for (Map.Entry<Long, Object> e : map.getValues().entrySet()) {
                Object value = e.getValue();
                String decoded = "";
                if (value instanceof Integer) {
                    int v = ((Integer) value).intValue();
                    if (v > 0xffff) decoded = "  (component " + (v >>> 16) + ":" + (v & 0xffff) + ")";
                }
                System.out.println("    param " + e.getKey() + " = " + value + decoded);
            }
            System.out.println("    reader: 3505=" + reader.structInt(struct, 3505)
                    + " 3503=" + reader.structInt(struct, 3503));
        }
    }
}
