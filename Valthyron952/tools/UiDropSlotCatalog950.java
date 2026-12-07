import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;

import java.nio.file.Paths;
import java.util.Map;

/**
 * Dumps every key of the HUD/window slot enum (7716) with the struct behind it, that struct's
 * authored name (param 3493) and its attach (3505) / wrapper (3503) component hashes.
 *
 * <p>Round 2 of stream uidrops used this to name interface 1448 from the cache rather than from the
 * engine's intent: key 1001 is "Management Windows" at 1477:715 / 1477:708, and keys 2001-2005 are
 * the five "Panel" slots inside 1448 itself. It also answers "what is the slot a given root
 * component belongs to" for any other owner asking the same question.
 *
 * <pre>
 *   java ... UiDropSlotCatalog950 &lt;cachePath&gt; [componentFilter]
 * </pre>
 *
 * With a filter such as {@code 268} only slots whose attach or wrapper is that root component are
 * printed. Read-only.
 */
public final class UiDropSlotCatalog950 {

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int filter = args.length > 1 ? Integer.parseInt(args[1]) : -1;
        ClientScriptMap slots = ClientScriptMap.getMap(7716);
        if (slots == null) { System.out.println("enum 7716 ABSENT"); return; }
        Map<Long, Object> values = slots.getValues();
        System.out.println("enum 7716 holds " + (values == null ? 0 : values.size()) + " keys");
        if (values == null) return;
        int printed = 0;
        for (Map.Entry<Long, Object> e : values.entrySet()) {
            if (!(e.getValue() instanceof Integer)) continue;
            int key = e.getKey().intValue(), struct = ((Integer) e.getValue()).intValue();
            RS3GeneralRequirementMap map = RS3GeneralRequirementMap.getMap(struct);
            if (map == null) { System.out.println("key " + key + " -> struct " + struct + " ABSENT"); continue; }
            int attach = map.getIntValue(3505), wrapper = map.getIntValue(3503);
            String name = map.getStringValue(3493);
            if (filter >= 0 && (attach & 0xffff) != filter && (wrapper & 0xffff) != filter) continue;
            System.out.println("key " + key + " -> struct " + struct
                    + " name=" + (name == null ? "-" : "\"" + name + "\"")
                    + " attach=" + hash(attach) + " wrapper=" + hash(wrapper));
            printed++;
        }
        System.out.println("printed " + printed + " slot(s)");
    }

    static String hash(int value) {
        return value <= 0 ? String.valueOf(value) : (value >>> 16) + ":" + (value & 0xffff);
    }
}
