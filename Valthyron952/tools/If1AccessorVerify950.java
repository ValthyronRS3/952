import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.utils.Utils;
import java.nio.file.*;

/** Verification gate: getInterface() itself must now decode every interface, IF1 included. */
public final class If1AccessorVerify950 {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int size = Utils.getInterfaceDefinitionsSize();
        int ifacesOk = 0, ifacesThrew = 0, ifacesNull = 0;
        long comps = 0, decoded = 0, withOps = 0, named = 0, partial = 0;
        Throwable firstFailure = null; int firstFailureId = -1;
        for (int id = 0; id < size; id++) {
            IComponentDefinitions[] defs;
            try { defs = IComponentDefinitions.getInterface(id); }
            catch (Throwable t) {
                ifacesThrew++;
                if (firstFailure == null) { firstFailure = t; firstFailureId = id; }
                continue;
            }
            if (defs == null) { ifacesNull++; continue; }
            ifacesOk++;
            for (IComponentDefinitions d : defs) {
                comps++;
                if (d == null) continue;
                decoded++;
                if (d.decodeIncomplete) partial++;
                if (d.ops != null) for (String o : d.ops) if (o != null && !o.isEmpty()) { withOps++; break; }
                if (d.name != null && !d.name.isEmpty()) named++;
            }
        }
        System.out.println("interface slots scanned      : " + size);
        System.out.println("getInterface returned OK     : " + ifacesOk);
        System.out.println("getInterface THREW           : " + ifacesThrew);
        System.out.println("returned null (unpopulated)  : " + ifacesNull);
        System.out.println("component slots              : " + comps);
        System.out.println("components decoded           : " + decoded);
        System.out.println("components carrying options  : " + withOps);
        System.out.println("components carrying a name   : " + named);
        System.out.println("components only PARTLY decoded: " + partial);
        System.out.println("IComponentDefinitions.decodeFailures()   = " + IComponentDefinitions.decodeFailures()
                + "  (decode threw out of the accessor)");
        System.out.println("IComponentDefinitions.incompleteDecodes() = " + IComponentDefinitions.incompleteDecodes()
                + "  (decode threw INSIDE and was caught: later fields, incl. options, are missing)");
        if (firstFailure != null)
            System.out.println("first failure at iface " + firstFailureId + ": " + firstFailure);
        boolean pass = ifacesThrew == 0 && IComponentDefinitions.decodeFailures() == 0 && decoded >= 100000;
        System.out.println();
        System.out.println(pass ? "PASS" : "FAIL");
        if (!pass) System.exit(1);
    }
}
