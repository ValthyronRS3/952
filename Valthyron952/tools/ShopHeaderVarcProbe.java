import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;

/**
 * Looks for the 950 varcstr the shop screen's header prints.
 *
 * <p>The 910 branch writes the shop's name into varc string 2360 and runs script 8420; the STRICT
 * varc policy refuses both because neither is declared for 950, so the header stays unnamed. The
 * only acceptable evidence is the cache itself: a text component on interface 1265 whose
 * {@code onVarcstrTransmitHook} / {@code varcstrTransmitList} names the string it redraws from.
 * This probe prints every component of 1265 that carries text, a varcstr trigger list or a
 * varcstr/varc hook, so a binding can be established or ruled out without guessing.
 */
public final class ShopHeaderVarcProbe {

    static final int SHOP = 1265;

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        IComponentDefinitions[] components = IComponentDefinitions.getInterface(SHOP);
        if (components == null) { System.out.println("interface " + SHOP + " absent"); return; }
        System.out.println("interface " + SHOP + " components=" + components.length
                + " decodeFailures=" + IComponentDefinitions.decodeFailures()
                + " incomplete=" + IComponentDefinitions.incompleteDecodes());
        int printed = 0;
        for (int i = 0; i < components.length; i++) {
            IComponentDefinitions c = components[i];
            if (c == null) continue;
            // 910 ran script 8420 over 1265:8, 1265:216, 1265:9 and 1265:217 to draw the window
            // chrome and its title; those four are printed whatever they carry.
            boolean interesting = i == 8 || i == 9 || i == 216 || i == 217
                    || (c.text != null && !c.text.isEmpty())
                    || c.varcstrTransmitList != null || c.varcTransmitList != null
                    || c.onVarcstrTransmitHook != null || c.onVarcTransmitHook != null;
            if (!interesting) continue;
            printed++;
            System.out.println("  " + SHOP + ":" + i + " type=" + c.type
                    + (c.decodeIncomplete ? " INCOMPLETE(" + c.decodeFailureReason + ")" : "")
                    + " text=" + quote(c.text)
                    + " varcstrList=" + Arrays.toString(c.varcstrTransmitList)
                    + " varcList=" + Arrays.toString(c.varcTransmitList)
                    + " varcstrHook=" + hook(c.onVarcstrTransmitHook)
                    + " varcHook=" + hook(c.onVarcTransmitHook));
        }
        System.out.println("components carrying text or a varc/varcstr trigger: " + printed);
    }

    static String quote(String text) { return text == null ? "-" : "\"" + text + "\""; }

    static String hook(Object[] hook) {
        if (hook == null) return "-";
        StringBuilder out = new StringBuilder("[");
        for (int i = 0; i < hook.length; i++) {
            if (i > 0) out.append(' ');
            out.append(hook[i] == null ? "null" : hook[i].toString());
        }
        return out.append(']').toString();
    }
}
