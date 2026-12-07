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
 * NPCSPAWNS3 wilderness: the EFFECTIVE live NPC population of the Wilderness surface (x 2940-3400, y >= 3520),
 * excluding Fort Forinthry and the lodestone box (round 2).
 * Every overlay -D flag is set exactly as Start-950Server.ps1 sets them, every region touching the
 * boxes is loaded for real (so drainSpawnRegions runs every populator plus the legacy spawns.json
 * channel), and every NPC whose respawn tile lies inside a box is listed with its source.
 *
 * <p>Usage: {@code WildernessPopulationProbe <cache> <out.tsv>}</p>
 */
public final class WildernessPopulationProbe {

    /** name, x1, y1, x2, y2 (inclusive, every plane). Kept in step with status/ferox-forinthry.md. */
    static final Object[][] EXCLUDE = {
            {"ferox", 3110, 3600, 3165, 3660},
            {"fort", 3262, 3520, 3375, 3585},
    };
    static final Object[][] BOXES = {
            {"wild", 2940, 3520, 3400, 3999},
    };

    static String box(WorldTile t) {
        for (Object[] b : EXCLUDE)
            if (t.getX() >= (Integer) b[1] && t.getX() <= (Integer) b[3] && t.getY() >= (Integer) b[2] && t.getY() <= (Integer) b[4])
                return null;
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
        for (int rx = 45; rx <= 53; rx++) for (int ry = 55; ry <= 62; ry++) regions.add((rx << 8) + ry);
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
