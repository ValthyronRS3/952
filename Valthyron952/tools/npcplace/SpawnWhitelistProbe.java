import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.player.client.Native950Slayer;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Lists every {@code spawns.json} id that {@code Native950SkillNpcPopulation} treats as a skill
 * spawn but that {@code Native950WorldAcceptance}'s SKILL_SPECIES fixture does not name - the
 * assertion that is already red at the branch point, which throws on the first one and therefore
 * hides the rest. Also reports where each row stands, so a wrong coordinate is visible.
 *
 * <p>Usage: {@code SpawnWhitelistProbe <cache>}
 */
public final class SpawnWhitelistProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        if (args.length > 1) com.rs.utils.DataPaths.install(Paths.get(args[1]));
        NPCSpawnsDataParser.init();
        List<Integer> masters = new ArrayList<Integer>();
        for (int id : NPCSpawnsDataParser.native947SpawnIds())
            if (Native950Slayer.masterCandidate(id)) masters.add(Integer.valueOf(id));
        System.out.println("Slayer-master ids present in spawns.json: " + masters);
        for (Integer id : masters) {
            NPCDefinitions def = NPCDefinitions.getNPCDefinitions(id.intValue());
            StringBuilder where = new StringBuilder();
            for (int region = 0; region <= 65535; region++)
                for (NPCSpawnsDataParser.Native950Spawn row : NPCSpawnsDataParser.native947Spawns(region))
                    if (row.npcId == id.intValue()) {
                        World.getRegion(region, true);
                        where.append(' ').append(row.x).append(',').append(row.y).append(',').append(row.plane)
                                .append("[region=").append(region)
                                .append(" free=").append(World.isFloorFree(row.plane, row.x, row.y)).append(']');
                    }
            System.out.println("  " + id + " " + (def == null ? "<absent>" : def.name)
                    + " verified=" + Native950Slayer.verifiedMaster(id.intValue(), def) + where);
            // The three SKILL_SPECIES columns, computed exactly as Native950WorldAcceptance does:
            // all source rows, rows inside its four scoped regions, and rows outside scope that the
            // spawner would actually admit (candidate + verified + a free floor tile).
            int total = 0, scoped = 0, admitted = 0;
            for (int region = 0; region <= 65535; region++)
                for (NPCSpawnsDataParser.Native950Spawn row : NPCSpawnsDataParser.native947Spawns(region))
                    if (row.npcId == id.intValue()) {
                        total++;
                        boolean inScope = region == 12594 || region == 12850 || region == 12851 || region == 13106;
                        if (inScope) { scoped++; continue; }
                        World.getRegion(region, true);
                        if (Native950Slayer.verifiedMaster(id.intValue(), def)
                                && World.isFloorFree(row.plane, row.x, row.y)) admitted++;
                    }
            System.out.println("    SKILL_SPECIES row -> {" + id + "," + total + "," + scoped + "," + admitted + "}");
        }
    }
}
