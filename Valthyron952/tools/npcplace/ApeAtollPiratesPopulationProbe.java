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
 * NPCSPAWNS3 apeatoll-pirates: the effective live population of Ape Atoll, Pirates' Cove and Mos Le'Harmless town.
 * Every overlay flag ON exactly as Start-950Server.ps1 sets them; every region touching the two
 * boxes is loaded for real, the world ticks, then every NPC whose respawn tile lies in a box is
 * printed as: box, source (authored populator or legacy), id, cache name, x, y, plane.
 */
public final class ApeAtollPiratesPopulationProbe {
    // box: name, x1, x2, y1, y2
    static final Object[][] BOXES = {
            {"apeatoll", 2688, 2815, 2688, 2815},
            {"piratescove", 2180, 2240, 3770, 3835},
            {"mosleharmless", 3640, 3720, 2940, 3010},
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
            for (Object[] b : BOXES)
                for (int rx = (Integer) b[1] >> 6; rx <= (Integer) b[2] >> 6; rx++)
                    for (int ry = (Integer) b[3] >> 6; ry <= (Integer) b[4] >> 6; ry++)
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
