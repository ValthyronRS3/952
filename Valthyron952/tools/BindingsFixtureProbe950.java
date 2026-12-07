import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.player.client.ui.Native950CacheReader;

import java.nio.file.Paths;

/**
 * Reads the REAL 950 cache and prints the {@code Native950BindingsTest.FakeCache} fixture lines for
 * the ids named on the command line, so a stream that adds an entry to {@code ui-bindings-950.json}
 * can extend that test's scripted cache with measured values instead of invented ones.
 *
 * <pre>
 *   java ... BindingsFixtureProbe950 &lt;cachePath&gt; iface:1890 varbit:5941 varbit:16789 ...
 * </pre>
 *
 * For an interface it prints the index-3 group's valid file count (what
 * {@code Native950CacheReader.fileCount(3, id)} answers); for a varbit the index 2/69 decode
 * (base varp, start bit, end bit). An absent id is reported as ABSENT rather than guessed.
 */
public final class BindingsFixtureProbe950 {

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.out.println("usage: BindingsFixtureProbe950 <cachePath> (iface:<id>|varbit:<id>)...");
            return;
        }
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950CacheReader reader = new Native950CacheReader.Flat();
        StringBuilder ifaces = new StringBuilder();
        StringBuilder bits = new StringBuilder();
        for (int i = 1; i < args.length; i++) {
            String[] parts = args[i].split(":");
            int id = Integer.parseInt(parts[1].trim());
            if (parts[0].equals("iface")) {
                int files = reader.fileCount(3, id);
                if (files <= 0) {
                    System.out.println("ABSENT interface " + id);
                } else {
                    System.out.println("interface " + id + " files=" + files);
                    ifaces.append("{").append(id).append(", ").append(files).append("}, ");
                }
            } else if (parts[0].equals("slot")) {
                int struct = reader.enumInt(7716, id);
                if (struct <= 0) { System.out.println("ABSENT enum 7716 key " + id); continue; }
                int attach = reader.structInt(struct, 3505), wrapper = reader.structInt(struct, 3503);
                System.out.println("slot " + id + " struct=" + struct + " attach=" + attach
                        + " (" + (attach >>> 16) + ":" + (attach & 0xffff) + ") wrapper=" + wrapper
                        + " (" + (wrapper >>> 16) + ":" + (wrapper & 0xffff) + ")");
                ifaces.append("cache.slot(").append(id).append(", ").append(struct).append(", ")
                      .append(attach & 0xffff).append(", ").append(wrapper & 0xffff).append(");").append(System.lineSeparator());
            } else {
                VarBitDefinitions definition = VarBitDefinitions.getClientVarpBitDefinitions(id);
                if (definition == null || definition.baseVar <= 0) {
                    System.out.println("ABSENT varbit " + id);
                } else {
                    System.out.println("varbit " + id + " base=" + definition.baseVar
                            + " start=" + definition.startBit + " end=" + definition.endBit);
                    bits.append("            cache.varbits.put(").append(id).append(", new int[] {")
                        .append(definition.baseVar).append(", ").append(definition.startBit)
                        .append(", ").append(definition.endBit).append("});\n");
                }
            }
        }
        System.out.println();
        System.out.println("---- interface counts fixture ----");
        System.out.println(ifaces);
        System.out.println("---- varbit fixture ----");
        System.out.print(bits);
    }
}
