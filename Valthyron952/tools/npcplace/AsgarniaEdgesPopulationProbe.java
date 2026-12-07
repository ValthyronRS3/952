import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.client.*;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;

import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * NPCSPAWNS3 asgarnia-edges: the EFFECTIVE live NPC population of the Asgarnia edge boxes.
 * Every overlay -D flag is set exactly as Start-950Server.ps1 sets them, every region touching the
 * boxes is loaded for real (so drainSpawnRegions runs every populator plus the legacy spawns.json
 * channel), and every NPC whose respawn tile lies inside a box is listed with its source.
 *
 * <p>Usage: {@code AsgarniaEdgesPopulationProbe <cache> <out.tsv>}</p>
 */
public final class AsgarniaEdgesPopulationProbe {

    /** name, x1, y1, x2, y2 (inclusive, every plane). Kept in step with npcspawns3 status/asgarnia-edges.md. */
    static final Object[][] BOXES = {
            {"deathplateau", 2830, 3583, 2945, 3650},
            {"warriorsguild", 2835, 3530, 2877, 3560},
            {"whitewolf", 2780, 3471, 2854, 3545},
            {"draynormanor", 3080, 3301, 3130, 3385},
            {"draynormanor", 3088, 9740, 3125, 9780},
            {"faladorfarms", 2915, 3261, 2994, 3307},
            {"faladorfarms", 2995, 3281, 3070, 3307},
            {"icedungeonentrance", 2980, 3130, 3025, 3169},
            {"goblinvillage", 2941, 3480, 2975, 3525},
    };

    static String box(WorldTile t) {
        for (Object[] b : BOXES)
            if (t.getX() >= (Integer) b[1] && t.getX() <= (Integer) b[3] && t.getY() >= (Integer) b[2] && t.getY() <= (Integer) b[4])
                return (String) b[0];
        return null;
    }

    public static void main(String[] args) throws Exception {
        for (String p : new String[]{"valthyron952.cities","valthyron952.lumbridgeOverlay","valthyron952.ardougne",
                "valthyron952.falador","valthyron952.varrock","valthyron952.havenhythe","valthyron952.rellekka",
                "valthyron952.yanille","valthyron952.taverley","valthyron952.alkharid","valthyron952.edgeville"})
            System.setProperty(p, "true");
        System.setProperty("valthyron952.npcSpawns", "true");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        final List<Integer> regions = new ArrayList<Integer>();
        for (Object[] b : BOXES)
            for (int rx = (Integer) b[1] >> 6; rx <= (Integer) b[3] >> 6; rx++)
                for (int ry = (Integer) b[2] >> 6; ry <= (Integer) b[4] >> 6; ry++)
                    if (!regions.contains((rx << 8) + ry)) regions.add((rx << 8) + ry);
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            com.rs.utils.data.parsers.npcs.NPCWeaknessesDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            NPCSpawnsDataParser.init();
            for (int r : regions) World.getRegion(r, true);
            return null;
        }).get(900, TimeUnit.SECONDS);
        long target = World.currentTime + 12;
        while (World.currentTime < target) Thread.sleep(50);
        List<String> lines = world.execute(() -> {
            List<String> out = new ArrayList<String>();
            Native950World owner = Native950World.getInstance();
            for (NPC npc : World.getNPCs()) {
                if (npc == null || npc.hasFinished()) continue;
                WorldTile home = npc.getRespawnTile();
                if (home == null) continue;
                String b = box(home);
                if (b == null) continue;
                String src = owner.isAuthoredNpc(npc) ? String.valueOf(owner.authoredSource(npc)) : "legacy";
                com.rs.cache.loaders.NPCDefinitions d = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(npc.getId()); String name = d == null ? "?" : d.name;
                out.add(b + "\t" + npc.getId() + "\t" + name + "\t" + home.getX() + "\t" + home.getY() + "\t"
                        + home.getPlane() + "\t" + npc.getNative950Wander() + "\t" + src);
            }
            java.util.Collections.sort(out);
            return out;
        }).get(120, TimeUnit.SECONDS);
        try (PrintWriter w = new PrintWriter(args[1], "UTF-8")) {
            w.print("box\tid\tname\tx\ty\tplane\twander\tsource\n");
            for (String l : lines) w.print(l + "\n");
        }
        System.out.println("npcs in boxes: " + lines.size() + " -> " + args[1]);
        System.exit(0);
    }
}
