import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.game.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/**
 * Generates resources/native950/quests-950.properties for stream "quests" (Goblin Diplomacy, Vampyre Slayer,
 * Aggie/Wyson dye ingredients) from the raw paired-950 definition bytes, and prints the facts the
 * runtime verifiers assert. Usage: QuestsPinProbe <cache> [output.properties]
 */
public final class QuestsPinProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        StringBuilder out = new StringBuilder("# Stream quests: Goblin Diplomacy, Vampyre Slayer and dye-maker pins from raw paired950 cache bytes.\r\n");
        // quest definitions (index 2 archive 35), varbits (2/69), varps (2/60)
        for (int id : new int[]{137, 258}) pin(out, 2, 35, id);
        for (int id : new int[]{9363, 9367, 9655}) pin(out, 2, 69, id);
        for (int id : new int[]{2137, 2170}) pin(out, 2, 60, id);
        // NPCs (index 18)
        for (int id : new int[]{4493, 4494, 4496, 4497, 4498, 755, 756, 733, 9357, 922, 36}) pin(out, 18, id >>> 7, id & 127);
        // items (index 19)
        for (int id : new int[]{286, 287, 288, 289, 1763, 1765, 1767, 1769, 2357, 41353, 1549, 15417, 1550, 1917, 41374, 995, 1793, 1951, 1957}) pin(out, 19, id >>> 8, id & 255);
        // objects (index 16)
        for (int id : new int[]{16559, 16560, 16561, 158, 46250}) pin(out, 16, id >>> 8, id & 255);
        if (args.length > 1) Files.write(Paths.get(args[1]), out.toString().getBytes("UTF-8")); else System.out.print(out);
        for (int id : new int[]{36, 922, 733, 755, 756, 4493, 4494, 4496, 4497, 4498, 9357}) {
            NPCDefinitions n = NPCDefinitions.getNPCDefinitions(id);
            System.out.println("NPC " + id + " '" + n.name + "' options=" + Arrays.toString(n.menuOptions) + " size=" + n.size + " lvl=" + n.combatLevel);
        }
        for (int[] t : new int[][]{{3222, 3396, 0}, {3222, 3397, 0}, {2955, 3510, 0}, {3081, 9780, 0}, {3081, 9779, 0}, {2998, 3376, 0}, {3086, 3261, 0}}) {
            World.getRegion(new WorldTile(t[0], t[1], t[2]).getRegionId(), true);
            System.out.println("floor " + t[0] + "," + t[1] + "," + t[2] + " free=" + World.isFloorFree(t[2], t[0], t[1], 1));
        }
    }
    static void pin(StringBuilder out, int index, int archive, int file) throws Exception {
        byte[] raw = Cache.STORE.getIndexes()[index].getFile(archive, file);
        if (raw == null) throw new IllegalStateException("Missing pin " + index + "." + archive + "." + file);
        StringBuilder hash = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
        out.append(index).append('.').append(archive).append('.').append(file).append('=').append(hash).append("\r\n");
    }
}
