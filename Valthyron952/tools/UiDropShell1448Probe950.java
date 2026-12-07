import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.IComponentDefinitions;

import java.nio.file.Paths;
import java.security.MessageDigest;

/**
 * Round 2 of stream uidrops: every cache fact the binding table entry for interface <b>1448</b>
 * (the 950 Management Windows shell) rests on, read straight out of the read-only 950 cache.
 *
 * <p>Prints, for index 3 group 1448: the valid file count, the SHA-256 of file 0 (the digest the
 * binding table's {@code sha256} field pins) and, for every component, the SHA-256 of that
 * component's raw bytes plus its decoded type, position, size, onLoad hook and text. The four
 * attach points carry their slot key in the onLoad hook ({@code [8409, <key>]}), which is what
 * identifies 1448:4/6/8/10 as mount points for window slots 2001-2004.
 *
 * <pre>
 *   java ... UiDropShell1448Probe950 &lt;cachePath&gt; [group]
 * </pre>
 *
 * Read-only: opens the cache flat and writes nothing.
 */
public final class UiDropShell1448Probe950 {

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int group = args.length > 1 ? Integer.parseInt(args[1]) : 1448;
        Index index = Cache.STORE.getIndexes()[3];
        System.out.println("group " + group + " exists=" + index.archiveExists(group)
                + " validFiles=" + index.getValidFilesCount(group)
                + " lastFile=" + index.getLastFileId(group));
        byte[] file0 = index.getFile(group, 0);
        System.out.println("sha256(3/" + group + "/0) = " + sha256(file0)
                + "  (" + (file0 == null ? -1 : file0.length) + " bytes)");
        IComponentDefinitions[] components = IComponentDefinitions.getInterface(group);
        int count = index.getValidFilesCount(group);
        StringBuilder whole = new StringBuilder();
        MessageDigest all = MessageDigest.getInstance("SHA-256");
        for (int c = 0; c < count; c++) {
            byte[] raw = index.getFile(group, c);
            if (raw != null) all.update(raw);
            IComponentDefinitions d = components != null && c < components.length ? components[c] : null;
            System.out.println(group + ":" + c
                    + " sha256=" + sha256(raw)
                    + " type=" + (d == null ? "?" : String.valueOf(d.type))
                    + " pos=" + (d == null ? "?" : d.positionX + "," + d.positionY)
                    + " size=" + (d == null ? "?" : d.width + "x" + d.height)
                    + " hidden=" + (d == null ? "?" : String.valueOf(d.hidden))
                    + " onLoad=" + hook(d == null ? null : d.onLoadHook)
                    + " text=" + (d == null || d.text == null || d.text.isEmpty() ? "-" : "\"" + d.text + "\""));
            whole.append(c).append(' ');
        }
        System.out.println("sha256(all " + count + " children concatenated) = " + hex(all.digest()));
    }

    static String sha256(byte[] data) throws Exception {
        if (data == null) return "ABSENT";
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        digest.update(data);
        return hex(digest.digest());
    }

    static String hex(byte[] bytes) {
        StringBuilder out = new StringBuilder();
        for (byte b : bytes) out.append(String.format("%02x", b & 255));
        return out.toString();
    }

    static String hook(Object[] hook) {
        if (hook == null) return "-";
        StringBuilder out = new StringBuilder("[");
        for (int i = 0; i < hook.length; i++) { if (i > 0) out.append(' '); out.append(hook[i]); }
        return out.append(']').toString();
    }
}
