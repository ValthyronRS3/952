import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.network.io.InputStream;
import com.rs.utils.Utils;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

/** Read-only full-cache decode audit with independent actual-cache hook/boundary fixtures. */
public final class ComponentDecodeVerify950 {
    private static int checks;
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        boolean auditOnly = args.length > 1 && "--audit-only".equals(args[1]);
        int total = 0, complete = 0, partial = 0;
        Map<String,Integer> coverage = new TreeMap<String,Integer>();
        Map<String,Integer> failures = new TreeMap<String,Integer>();
        for (int id = 0; id < Utils.getInterfaceDefinitionsSize(); id++) {
            int size = Utils.getInterfaceDefinitionsComponentsSize(id);
            for (int c = 0; c < size; c++) {
                byte[] raw = Cache.STORE.getIndexes()[3].getFile(id, c);
                if (raw == null || raw.length == 0) continue;
                IComponentDefinitions d = decode(id,c,raw);
                total++;
                String key = (raw[0] & 255) + ":" + d.type;
                if (d.decodeIncomplete) { partial++; key += ":partial"; }
                else { complete++; key += ":complete"; }
                coverage.put(key, coverage.getOrDefault(key,0)+1);
            }
        }
        System.out.println("total=" + total + " complete=" + complete + " partial=" + partial);
        System.out.println("coverage=" + coverage);
        if (auditOnly) return;
        // Expected values independently decoded by chatbox-verifier-if3.py, not Java output.
        IComponentDefinitions prayer = fixture(1458,40);
        check(Arrays.equals(new Object[]{1236,(1458<<16)|40},prayer.onVarpTransmitHook), "prayer varp hook");
        check(Arrays.equals(new Object[]{1712},prayer.onTimerHook), "prayer timer hook");
        check(Arrays.equals(new int[]{12219,12219},prayer.varpTransmitList), "prayer varp triggers");
        IComponentDefinitions menu = fixture(1457,16);
        check(Arrays.equals(new Object[]{1236,(1457<<16)|16},menu.onVarpTransmitHook), "prayer menu hook");
        fixture(1265,20); fixture(1477,0); fixture(20,4); fixture(20,150);
        IComponentDefinitions older = fixture(15,9);
        check(Arrays.equals(new Object[]{10896,-2147483645,-1,2824},older.onLoadHook), "version-six load hook");
        check("Water".equals(fixture(15,0).text), "version-six text");
        check(fixture(21,6).graphicId == 6261, "version-six sprite");
        IComponentDefinitions forge = fixture(37,20);
        check(Arrays.equals(new Object[]{2588},forge.onInvTransmitHook), "forge inventory hook");
        check(Arrays.equals(new int[]{858},forge.invTransmitList), "forge inventory trigger");
        IComponentDefinitions forgeRoot = fixture(37,0);
        check(Arrays.equals(new Object[]{2597},forgeRoot.onVarcTransmitHook), "forge varc hook");
        check(Arrays.equals(new int[]{2224},forgeRoot.varcTransmitList), "forge varc trigger");
        IComponentDefinitions sprite = fixture(641,135);
        check(sprite.graphicId == 6897, "aspect sprite ID");
        check(sprite.parentLayer == ((641<<16)|131), "aspect header parent");
        check(Arrays.equals(new Object[]{9813,-2147483645,-1},sprite.onLoadHook), "aspect sprite hook");
        check(fixture(859,25).graphicId == 12725, "version-five aspect sprite ID");
        check(fixture(859,25).parentLayer == ((859<<16)|24), "quest-scroll aspect header parent");
        IComponentDefinitions logout = fixture(1433,72);
        check(Arrays.equals(new Object[]{8181,-2147483645,-2147483644},logout.onOptHook), "native logout hook");
        byte[] raw = Cache.STORE.getIndexes()[3].getFile(1458,40);
        for (int length : new int[]{1,18,raw.length-1})
            check(decode(1458,40,Arrays.copyOf(raw,length)).decodeIncomplete, "truncation " + length);
        byte[] trailing=Arrays.copyOf(raw,raw.length+1);
        check(decode(1458,40,trailing).decodeIncomplete,"trailing byte flagged");
        byte[] badHook=raw.clone(); badHook[54]=2;
        check(decode(1458,40,badHook).decodeIncomplete,"unsupported hook argument flagged");
        check(total==104285,"paired-cache component count");
        System.out.println("PASS " + checks + " independent component checks");
    }
    private static IComponentDefinitions decode(int id,int component,byte[] data) {
        IComponentDefinitions d = new IComponentDefinitions(); d.ihash=(id<<16)|component;
        d.decode(new InputStream(data,true)); return d;
    }
    private static IComponentDefinitions fixture(int id,int component) {
        IComponentDefinitions d=decode(id,component,Cache.STORE.getIndexes()[3].getFile(id,component));
        check(!d.decodeIncomplete,"complete fixture " + id + ":" + component);return d;
    }
    private static void check(boolean value,String what) { checks++; if(!value) throw new AssertionError(what); }
}
