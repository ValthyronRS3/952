import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.client.*;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;

import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * Baseline (bf168e8) measurement: with every wiki overlay -D flag ON exactly as
 * Start-950Server.ps1 sets them, enter the busiest Lumbridge region for real and count how many
 * of the 79 Lumbridge table rows became NPCs. This is the regression the npcworld stream fixes.
 */
public final class BaselineCityProbe {
    public static void main(String[] args) throws Exception {
        for (String p : new String[]{"valthyron952.cities","valthyron952.lumbridgeOverlay","valthyron952.ardougne",
                "valthyron952.falador","valthyron952.varrock","valthyron952.havenhythe","valthyron952.rellekka",
                "valthyron952.yanille","valthyron952.taverley","valthyron952.alkharid","valthyron952.edgeville"})
            System.setProperty(p, "true");
        System.setProperty("valthyron952.npcSpawns", "true");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        final int region = 12850;
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            com.rs.utils.data.parsers.npcs.NPCWeaknessesDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            NPCSpawnsDataParser.init();
            World.getRegion(region, true);
            return null;
        }).get(600, TimeUnit.SECONDS);
        long target = World.currentTime + 8;
        while (World.currentTime < target) Thread.sleep(50);
        int table = Native950Lumbridge.rows(region).size();
        int[] placed = world.execute(() -> {
            int authoredRows = 0, legacyRows = 0;
            Native950World owner = Native950World.getInstance();
            for (NPC npc : World.getNPCs()) {
                if (npc == null || npc.hasFinished()) continue;
                WorldTile home = npc.getRespawnTile();
                if (home == null) continue;
                for (Native950Lumbridge.Spawn row : Native950Lumbridge.rows(region))
                    if (npc.getId() == row.npcId && home.getX() == row.x && home.getY() == row.y
                            && home.getPlane() == row.plane) {
                        if (owner.isAuthoredNpc(npc)) authoredRows++; else legacyRows++;
                        break;
                    }
            }
            return new int[] { authoredRows, legacyRows };
        }).get(120, TimeUnit.SECONDS);
        int authored = world.execute(() -> Integer.valueOf(Native950World.getInstance().authoredNpcCount()))
                .get(60, TimeUnit.SECONDS).intValue();
        System.out.println("Lumbridge region " + region + ": table rows=" + table
                + " placedAsAuthoredWikiRow=" + placed[0]
                + " coincidentalLegacyRowAtSameTile=" + placed[1]
                + " authoredNpcCount(world)=" + authored
                + " MAX_AUTHORED_NPCS=" + Native950World.MAX_AUTHORED_NPCS);
        System.exit(0);
    }
}
