import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.player.client.*;

import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Where the eleven overlay tables' first-load cost goes. Fresh JVM, no world thread: times each
 * table's own {@code spawns()} in order, then the two operations every row pays for - the index-18
 * raw file read plus SHA-256 that the pin check performs, and the NPCDefinitions decode - over the
 * same distinct id set with everything already warm.
 */
public final class WarmCostProbe {

    private static final Set<Integer> IDS = new LinkedHashSet<Integer>();

    public static void main(String[] args) throws Exception {
        for (String p : new String[]{"valthyron952.cities","valthyron952.lumbridgeOverlay","valthyron952.ardougne",
                "valthyron952.falador","valthyron952.varrock","valthyron952.havenhythe","valthyron952.rellekka",
                "valthyron952.yanille","valthyron952.taverley","valthyron952.alkharid","valthyron952.edgeville"})
            System.setProperty(p, "true");
        Cache.initFlatReadOnly(Paths.get(args[0]));

        long total = 0;
        total += time("lumbridge", () -> ids(Native950Lumbridge.spawns()));
        total += time("varrock", () -> ids(Native950Varrock.spawns()));
        total += time("falador", () -> ids(Native950Falador.spawns()));
        total += time("ardougne", () -> ids(Native950Ardougne.spawns()));
        total += time("alkharid", () -> ids(Native950AlKharid.spawns()));
        total += time("edgeville", () -> ids(Native950Edgeville.spawns()));
        total += time("taverley", () -> ids(Native950Taverley.spawns()));
        total += time("yanille", () -> ids(Native950Yanille.spawns()));
        total += time("rellekka", () -> ids(Native950Rellekka.spawns()));
        total += time("havenhythe", () -> ids(Native950Havenhythe.spawns()));
        total += time("cities", () -> ids(Native950Cities.spawns()));
        System.out.println("TOTAL " + total + " ms, " + IDS.size() + " distinct ids");

        long start = System.nanoTime();
        for (Integer id : IDS) NPCDefinitions.getNPCDefinitions(id.intValue());
        System.out.println("warm re-read of " + IDS.size() + " definitions: "
                + ((System.nanoTime() - start) / 1000000L) + " ms");

        start = System.nanoTime();
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        long bytes = 0;
        for (Integer id : IDS) {
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id.intValue() >>> 7, id.intValue() & 127);
            if (raw != null) { bytes += raw.length; digest.reset(); digest.digest(raw); }
        }
        System.out.println("warm re-read + SHA-256 of " + IDS.size() + " raw files (" + bytes + " bytes): "
                + ((System.nanoTime() - start) / 1000000L) + " ms");
        System.exit(0);
    }

    private static long time(String name, Supplier<Integer> load) {
        int before = IDS.size();
        long start = System.nanoTime();
        int rows = load.get().intValue();
        long ms = (System.nanoTime() - start) / 1000000L;
        System.out.println(name + ": " + ms + " ms, " + rows + " rows, +" + (IDS.size() - before) + " new ids");
        return ms;
    }

    private static Integer ids(List<?> rows) {
        for (Object row : rows) {
            try { IDS.add(Integer.valueOf(row.getClass().getField("npcId").getInt(row))); }
            catch (Exception failure) { throw new IllegalStateException(failure); }
        }
        return Integer.valueOf(rows.size());
    }
}
