import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;

/** Bar Crawl probe: NPC and item names/options. args: cache n:<ids,> i:<ids,> */
public final class BarCrawlDefProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) {
            String kind = a[i].substring(0, 1);
            for (String s : a[i].substring(2).split(",")) {
                int id = Integer.parseInt(s);
                if (kind.equals("n")) {
                    NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                    System.out.println("npc " + id + " '" + d.name + "' opts " + Arrays.toString(d.menuOptions) + " varbit " + d.varbitId + " varp " + d.varId + " morphs " + Arrays.toString(d.transformTo) + " size " + d.size);
                } else {
                    ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                    System.out.println("item " + id + " '" + d.getName() + "' inv " + Arrays.toString(d.inventoryOptions) + " stack " + d.isStackable());
                }
            }
        }
    }
}
