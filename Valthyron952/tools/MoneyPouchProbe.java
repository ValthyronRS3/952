import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.IComponentDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;

/**
 * Money-pouch cache probe. Answers three questions with cache evidence only:
 *  1. what options item 995 (coins) carries in the 950 cache and whether the
 *     ordinary backpack menu owns them;
 *  2. which interface component listens to container 623 (the 910 money-pouch
 *     container) so the display can be driven the way the client expects;
 *  3. whether the 910 client scripts 5559/5560/5561 still exist in this cache.
 */
public final class MoneyPouchProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id : new int[] {995, 996, 617}) {
            byte[] bytes = Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255);
            if (bytes == null) { System.out.println(id + "\tMISSING"); continue; }
            ItemDefinitions d = ItemDefinitions.decodeStrict947(id, bytes, null);
            System.out.println("item " + id + "\t" + d.getName() + "\tstackable=" + d.isStackable()
                    + "\tcategory=" + d.itemCategory + "\t6799=" + d.getCSOpcode(6799)
                    + "\t4840=" + d.getCSOpcode(4840) + "\tcert=" + d.certId + ":" + d.certTemplateId
                    + "\tinv=" + Arrays.toString(d.inventoryOptions)
                    + "\tground=" + Arrays.toString(d.groundOptions));
        }

        // Which components transmit which containers.
        int[] wanted = {623, 93, 95};
        for (int group = 0; group < 3000; group++) {
            IComponentDefinitions[] components;
            try { components = IComponentDefinitions.getInterface(group); }
            catch (RuntimeException | Error broken) { continue; }
            if (components == null) continue;
            for (int c = 0; c < components.length; c++) {
                IComponentDefinitions comp = components[c];
                if (comp == null || comp.invTransmitList == null) continue;
                for (int listened : comp.invTransmitList)
                    for (int want : wanted)
                        if (listened == want)
                            System.out.println("invTransmit " + want + " -> " + group + ":" + c
                                    + " type=" + comp.type + " contentType=" + comp.contentType
                                    + " text=" + quote(comp.text) + " name=" + quote(comp.name)
                                    + " ops=" + Arrays.toString(comp.ops));
            }
        }

        // 910 money-pouch scripts.
        for (int script : new int[] {5557, 5559, 5560, 5561}) {
            byte[] data = null;
            try { data = Cache.STORE.getIndexes()[12].getFile(script, 0); } catch (RuntimeException missing) { }
            System.out.println("script " + script + " present=" + (data != null) + " bytes=" + (data == null ? 0 : data.length));
        }
    }

    private static String quote(String value) { return value == null ? "<null>" : "\"" + value + "\""; }
}
