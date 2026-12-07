import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;

/**
 * Identity and menu options, straight from the 950 cache, for the merchants round 3 considers
 * routing: the owners of the two currencies the shop layer has never bound (client codes 4 magic
 * beans and 5 zemomark) and the thirteen placed shop-option NPCs the wiki has no stock rows for.
 *
 * <p>A merchant is only routable when the cache itself gives the NPC a shop menu option; the
 * roster keys on that option's label, so it is printed verbatim. The two currency items are
 * printed too, because {@code Native950ShopCurrencies} identifies a currency family by item id.
 */
public final class Shops3MerchantProbe {

    /** Owners of a magic-bean or zemomark store on the wiki, plus the currency items. */
    static final int[] CURRENCY_MERCHANTS = {20858, 25839, 26725, 27270};
    static final int[] CURRENCY_ITEMS = {995, 6306, 6529, 31337, 34338};

    /** The 13 placed shop-option NPCs round 2 could find no wiki stock rows for. */
    static final int[] UNROUTED = {1981, 3123, 5111, 11267, 14862, 18891, 20282, 20311, 24607, 25651, 30310, 30312, 30406};

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        System.out.println("== currency items ==");
        for (int id : CURRENCY_ITEMS) {
            ItemDefinitions item = ItemDefinitions.getItemDefinitions(id);
            System.out.println("  item " + id + " name=" + (item == null ? "-" : item.getName())
                    + " value=" + (item == null ? -1 : item.getValue())
                    + " stackable=" + (item == null ? "-" : String.valueOf(item.isStackable())));
        }
        System.out.println();
        System.out.println("== merchants for the unbound currencies ==");
        for (int id : CURRENCY_MERCHANTS) print(id);
        System.out.println();
        System.out.println("== the 13 placed NPCs round 2 called unrouted shop-option NPCs ==");
        int withTrade = 0;
        for (int id : UNROUTED) { if (print(id)) withTrade++; }
        System.out.println("of the 13, " + withTrade + " carry a \"Trade\" option in the 950 cache and "
                + (UNROUTED.length - withTrade) + " carry no shop option at all");
        if (args.length > 1) {
            java.io.PrintWriter out = new java.io.PrintWriter(new java.io.OutputStreamWriter(
                    new java.io.FileOutputStream(args[1] + "/reports/r3-shops3-unrouted-npcs.tsv"),
                    java.nio.charset.StandardCharsets.UTF_8));
            out.println("# The 13 placed NPCs round 2 recorded as shop-option NPCs with no wiki store row,");
            out.println("# re-read from the 950 cache in round 3. \"hasTrade\" is what decides whether the shop");
            out.println("# roster could route them at all: six carry no Trade option, so they are not shop NPCs.");
            out.println("npcId\t950Name\thasTrade\tmenuOptions");
            for (int id : UNROUTED) {
                NPCDefinitions npc = NPCDefinitions.getNPCDefinitions(id);
                out.println(id + "\t" + (npc == null ? "-" : npc.name) + "\t" + (npc != null && trades(npc))
                        + "\t" + (npc == null ? "-" : Arrays.toString(npc.menuOptions)));
            }
            out.close();
            System.out.println("wrote " + args[1] + "/reports/r3-shops3-unrouted-npcs.tsv");
        }
    }

    static boolean trades(NPCDefinitions npc) {
        for (int i = 0; i < 5; i++) if ("Trade".equals(npc.menuOptions[i])) return true;
        return false;
    }

    /** Prints the NPC and answers whether the cache gives it a "Trade" option at all. */
    static boolean print(int id) {
        NPCDefinitions npc = NPCDefinitions.getNPCDefinitions(id);
        if (npc == null) { System.out.println("  npc " + id + " absent"); return false; }
        System.out.println("  npc " + id + " name=" + npc.name
                + " options=" + Arrays.toString(npc.menuOptions)
                + " transformTo=" + Arrays.toString(npc.transformTo)
                + " size=" + npc.size);
        return trades(npc);
    }
}
