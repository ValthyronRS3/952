import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.client.*;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** NPCSPAWNS3 desert-feldip (29 Sep 2026): effective live population of the desert/emir/feldip boxes (flags as Start-950Server.ps1). */
public final class DesertFeldipPopulationProbe {
    static boolean in(int x, int y, int x1, int x2, int y1, int y2) { return x >= x1 && x <= x2 && y >= y1 && y <= y2; }
    static String box(int x, int y) {
        if (in(x, y, 3136, 3530, 2760, 3135)) {
            if (in(x, y, 3325, 3375, 2940, 3005) || in(x, y, 3395, 3455, 2880, 2945) || in(x, y, 3295, 3315, 3108, 3135)
                    || (x <= 3269 && y <= 2830) || in(x, y, 3270, 3335, 2727, 2849)) return null;
            return "desert";
        }
        if (in(x, y, 3328, 3400, 3190, 3290)) return "emir";
        if (in(x, y, 2380, 2660, 2780, 3067)) {
            if (in(x, y, 2512, 2625, 2830, 2872) || in(x, y, 2490, 2590, 3005, 3068)) return null;
            return "feldip";
        }
        return null;
    }
    public static void main(String[] args) throws Exception {
        for (String p : new String[]{"valthyron952.cities","valthyron952.lumbridgeOverlay","valthyron952.ardougne",
                "valthyron952.falador","valthyron952.varrock","valthyron952.havenhythe","valthyron952.rellekka",
                "valthyron952.yanille","valthyron952.taverley","valthyron952.alkharid","valthyron952.edgeville",
                "valthyron952.npcSpawns","valthyron952.worldMap","opennxt.950.regions","opennxt.950.collision"})
            System.setProperty(p, "true");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        final Native950World world = Native950World.getInstance();
        world.execute(() -> {
            com.rs.utils.data.parsers.npcs.NPCWeaknessesDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            NPCSpawnsDataParser.init();
            int[][] r = {{3136, 3530, 2760, 3135}, {3328, 3400, 3190, 3290}, {2380, 2660, 2780, 3067}};
            for (int[] b : r)
                for (int rx = b[0] >> 6; rx <= b[1] >> 6; rx++)
                    for (int ry = b[2] >> 6; ry <= b[3] >> 6; ry++)
                        World.getRegion((rx << 8) + ry, true);
            return null;
        }).get(900, TimeUnit.SECONDS);
        long target = World.currentTime + 12;
        while (World.currentTime < target) Thread.sleep(50);
        List<String> lines = world.execute(() -> {
            List<String> out = new ArrayList<String>();
            for (NPC npc : World.getNPCs()) {
                if (npc == null || npc.hasFinished()) continue;
                WorldTile home = npc.getRespawnTile();
                if (home == null) home = npc;
                String b = box(home.getX(), home.getY());
                if (b == null) continue;
                String src = world.isAuthoredNpc(npc) ? String.valueOf(world.authoredSource(npc)) : "legacy";
                out.add(b + "\t" + home.getX() + "\t" + home.getY() + "\t" + home.getPlane() + "\t" + npc.getId() + "\t" + npc.getName() + "\t" + src);
            }
            Collections.sort(out);
            return out;
        }).get(120, TimeUnit.SECONDS);
        for (String l : lines) System.out.println("POP\t" + l);
        System.out.println("TOTAL " + lines.size());
        System.exit(0);
    }
}
