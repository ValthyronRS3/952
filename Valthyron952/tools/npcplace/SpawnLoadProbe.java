import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;

/** Loads the real spawn table and reports the world population the native channel will see. */
public final class SpawnLoadProbe {
    public static void main(String[] args) {
        NPCSpawnsDataParser.init();
        System.out.println("rows loaded through the parser: " + NPCSpawnsDataParser.native947SpawnIds().size()
                + " distinct ids, " + NPCSpawnsDataParser.native947SpawnRegions() + " regions");
        int[][] probes = {
                {2693, 3489, 0},   // Man 2, Catherby-ish (wiki)
                {3230, 3391, 0},   // Varrock west (also city overlay - suppressed at runtime)
                {3179, 3447, 0},   // Varrock guard area
                {3100, 3511, 0},   // Man 2, second wiki point
        };
        for (int[] p : probes) {
            int region = ((p[0] >> 6) << 8) + (p[1] >> 6);
            StringBuilder line = new StringBuilder("  region " + region + " (" + p[0] + "," + p[1] + "): ");
            int shown = 0;
            for (NPCSpawnsDataParser.Native950Spawn spawn : NPCSpawnsDataParser.native947Spawns(region)) {
                if (spawn.x == p[0] && spawn.y == p[1] && spawn.plane == p[2]) {
                    line.append('[').append(spawn.npcId).append("] ");
                    if (++shown >= 6) break;
                }
            }
            System.out.println(line.append(shown == 0 ? "(no exact tile row)" : ""));
        }
    }
}
