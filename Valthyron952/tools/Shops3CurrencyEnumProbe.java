import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.ItemDefinitions;

import java.nio.file.Paths;

/**
 * What the 950 client's own fixed-price enums say about each 1265 currency.
 *
 * <p>Script 2720 reads enum 731 for currency code 2 (Tokkul) and enum 3295 for code 4 (magic
 * beans); script 6077 reads 732 (Tokkul sell) and 1441 (the general fixed sell price). Round 2
 * used enum 731's contents - every one of the wiki's TzHaar-Mej-Roh rune rows at the wiki's price -
 * as the evidence that code 2 really is Tokkul. This probe prints the same evidence for code 4, so
 * the magic-bean binding is judged the same way instead of assumed.
 */
public final class Shops3CurrencyEnumProbe {

    static final int[] ENUMS = {731, 732, 733, 1441, 3295};

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id : ENUMS) {
            ClientScriptMap map = ClientScriptMap.getMap(id);
            if (map == null) { System.out.println("enum " + id + ": absent"); continue; }
            java.util.HashMap<Long, Object> values = map.getValues();
            System.out.println("enum " + id + ": " + (values == null ? -1 : values.size())
                    + " entries, default " + map.getDefaultIntValue());
            if (values == null) continue;
            java.util.List<Long> keys = new java.util.ArrayList<Long>(values.keySet());
            java.util.Collections.sort(keys);
            int printed = 0;
            for (Long key : keys) {
                if (printed++ >= 30) { System.out.println("    ... " + (keys.size() - 30) + " more"); break; }
                ItemDefinitions item = ItemDefinitions.getItemDefinitions(key.intValue());
                System.out.println("    " + key + " " + (item == null ? "?" : item.getName())
                        + " -> " + map.getIntValue(key.longValue())
                        + " (cache value " + (item == null ? -1 : item.getValue()) + ")");
            }
        }
    }
}
