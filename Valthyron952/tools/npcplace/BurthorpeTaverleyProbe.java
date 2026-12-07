import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.client.*;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * NPCSPAWNS burthorpe-taverley: the effective live population of Burthorpe and Taverley. Every overlay
 * flag ON exactly as Start-950Server.ps1 sets them; loads every region the two boxes touch, lets the
 * spawn drain run, then lists every NPC whose home tile stands in a box: id, cache name, tile, channel.
 */
public final class BurthorpeTaverleyProbe {
    // name, x1, x2, y1, y2 (all planes)
    static final Object[][] BOXES = {
        {"burthorpe", 2860, 2945, 3495, 3582},
        {"taverley", 2855, 2940, 3400, 3494},
        {"taverley", 2875, 2940, 3355, 3399},
    };

    public static void main(String[] args) throws Exception {
        for (String p : new String[]{"valthyron952.cities","valthyron952.lumbridgeOverlay","valthyron952.ardougne",
                "valthyron952.falador","valthyron952.varrock","valthyron952.havenhythe","valthyron952.rellekka",
                "valthyron952.yanille","valthyron952.taverley","valthyron952.alkharid","valthyron952.edgeville"})
            System.setProperty(p, "true");
        System.setProperty("valthyron952.npcSpawns", "true");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        final List<Integer> regions = new ArrayList<Integer>();
        for (Object[] b : BOXES)
            for (int rx = ((Integer) b[1]) >> 6; rx <= ((Integer) b[2]) >> 6; rx++)
                for (int ry = ((Integer) b[3]) >> 6; ry <= ((Integer) b[4]) >> 6; ry++)
                    if (!regions.contains((rx << 8) + ry)) regions.add((rx << 8) + ry);
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            com.rs.utils.data.parsers.npcs.NPCWeaknessesDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            NPCSpawnsDataParser.init();
            for (int r : regions) World.getRegion(r, true);
            return null;
        }).get(600, TimeUnit.SECONDS);
        long target = World.currentTime + 12;
        while (World.currentTime < target) Thread.sleep(50);
        List<String> lines = world.execute(() -> {
            List<String> out = new ArrayList<String>();
            Native950World owner = Native950World.getInstance();
            for (NPC npc : World.getNPCs()) {
                if (npc == null || npc.hasFinished()) continue;
                WorldTile h = npc.getRespawnTile();
                if (h == null) continue;
                for (Object[] b : BOXES) {
                    if (h.getX() < (Integer) b[1] || h.getX() > (Integer) b[2] || h.getY() < (Integer) b[3] || h.getY() > (Integer) b[4]) continue;
                    String src;
                    if (Native950Taverley.isAuthoredRow(npc.getId(), h.getX(), h.getY(), h.getPlane())) src = "taverley-table";
                    else if (Native950Cities.isAuthoredRow(npc.getId(), h.getX(), h.getY(), h.getPlane())) src = "cities-table";
                    else if (Native950Falador.isAuthoredRow(npc.getId(), h.getX(), h.getY(), h.getPlane())) src = "falador-table";
                    else if (Native950CityPopulations.isAuthoredRow(npc.getId(), h.getX(), h.getY(), h.getPlane())) src = "other-table";
                    else if (owner.isAuthoredNpc(npc)) src = "authored-other";
                    else src = "legacy/code";
                    NPCDefinitions d = NPCDefinitions.getNPCDefinitions(npc.getId());
                    out.add(b[0] + "\t" + (d == null ? "?" : d.name) + "\t" + npc.getId() + "\t" + h.getX() + "\t" + h.getY() + "\t" + h.getPlane() + "\t" + src);
                    break;
                }
            }
            Collections.sort(out);
            return out;
        }).get(120, TimeUnit.SECONDS);
        for (String l : lines) System.out.println(l);
        System.out.println("TOTAL " + lines.size());
        System.exit(0);
    }
}
