import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.IComponentDefinitions;

import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Sweeps index 3 and prints every component whose ANY hook (onLoad, onVarpTransmit, onOp, ...)
 * begins with one of the script ids named on the command line, plus the transmit lists that
 * component declares. Read-only; the hook fields are read reflectively so no field is missed.
 */
public final class UiDropHookScan950 {

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Set<Integer> wanted = new HashSet<Integer>();
        for (int i = 1; i < args.length; i++) wanted.add(Integer.parseInt(args[i].trim()));
        List<Field> hooks = new ArrayList<Field>();
        for (Field f : IComponentDefinitions.class.getFields())
            if (f.getType() == Object[].class) hooks.add(f);
        Index index = Cache.STORE.getIndexes()[3];
        int last = index.getLastArchiveId(), hits = 0;
        for (int iface = 0; iface <= last; iface++) {
            if (!index.archiveExists(iface)) continue;
            IComponentDefinitions[] components;
            try { components = IComponentDefinitions.getInterface(iface); }
            catch (RuntimeException failure) { continue; }
            if (components == null) continue;
            for (int c = 0; c < components.length; c++) {
                IComponentDefinitions comp = components[c];
                if (comp == null) continue;
                for (Field f : hooks) {
                    Object[] hook = (Object[]) f.get(comp);
                    if (hook == null || hook.length == 0) continue;
                    Object head = hook[hook.length - 1];
                    Object head0 = hook[0];
                    Integer id = head instanceof Integer ? (Integer) head : null;
                    Integer id0 = head0 instanceof Integer ? (Integer) head0 : null;
                    if ((id != null && wanted.contains(id)) || (id0 != null && wanted.contains(id0))) {
                        hits++;
                        System.out.println(iface + ":" + c + " type=" + comp.type + " " + f.getName()
                                + "=" + Arrays.toString(hook)
                                + " varp=" + Arrays.toString(comp.varpTransmitList)
                                + " varc=" + Arrays.toString(comp.varcTransmitList)
                                + " varcstr=" + Arrays.toString(comp.varcstrTransmitList)
                                + " text=" + (comp.text == null ? "-" : "\"" + comp.text + "\""));
                    }
                }
            }
        }
        System.out.println("hits=" + hits);
    }
}
