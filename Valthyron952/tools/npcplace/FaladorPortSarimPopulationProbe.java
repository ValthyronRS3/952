import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.client.*;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;

import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * NPCSPAWNS falador-portsarim: the effective live population of Falador, Port Sarim and Rimmington.
 * Every overlay flag ON exactly as Start-950Server.ps1 sets them; every region touching the three
 * boxes is loaded for real, the world ticks, then every NPC whose respawn tile lies in a box is
 * printed as: box, source (authored populator or legacy), id, cache name, x, y, plane.
 */
public final class FaladorPortSarimPopulationProbe {
    // box: name, x1, x2, y1, y2
    static final Object[][] BOXES = {
            {"falador", 2936, 3070, 3308, 3400},
            {"portsarim", 2995, 3065, 3170, 3280},
            {"rimmington", 2915, 2994, 3180, 3260},
    };

    static String box(int x, int y) {
        for (Object[] b : BOXES)
            if (x >= (Integer) b[1] && x <= (Integer) b[2] && y >= (Integer) b[3] && y <= (Integer) b[4]) return (String) b[0];
        return null;
    }

    public static void main(String[] args) throws Exception {
        for (String p : new String[]{"valthyron952.cities","valthyron952.lumbridgeOverlay","valthyron952.ardougne",
                "valthyron952.falador","valthyron952.varrock","valthyron952.havenhythe","valthyron952.rellekka",
                "valthyron952.yanille","valthyron952.taverley","valthyron952.alkharid","valthyron952.edgeville",
                "valthyron952.worldMap"})
            System.setProperty(p, "true");
        System.setProperty("valthyron952.npcSpawns", "true");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        final Native950World world = Native950World.getInstance();
        world.execute(() -> {
            com.rs.utils.data.parsers.npcs.NPCWeaknessesDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            NPCSpawnsDataParser.init();
            for (int rx = 2915 >> 6; rx <= 3070 >> 6; rx++)
                for (int ry = 3170 >> 6; ry <= 3400 >> 6; ry++)
                    World.getRegion((rx << 8) + ry, true);
            return null;
        }).get(600, TimeUnit.SECONDS);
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
                out.add(b + "\t" + src + "\t" + npc.getId() + "\t" + npc.getName() + "\t" + home.getX() + "\t"
                        + home.getY() + "\t" + home.getPlane());
            }
            Collections.sort(out);
            return out;
        }).get(120, TimeUnit.SECONDS);
        for (String l : lines) System.out.println("POP\t" + l);
        System.out.println("TOTAL " + lines.size());
        System.exit(0);
    }
}
