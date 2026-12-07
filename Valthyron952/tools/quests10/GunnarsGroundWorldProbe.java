package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;

/** Gunnar's Ground probe: which NPCs the live world places around Barbarian Village, Edgeville's furnace and the manor. */
public final class GunnarsGroundWorldProbe {
    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "GG world probe", 17, new WorldTile(3098, 3424, 0), k -> {
            WorldTile[] tiles = {new WorldTile(3098, 3422, 0), new WorldTile(3081, 3415, 0), new WorldTile(3078, 3444, 0), new WorldTile(3108, 3500, 0), new WorldTile(3159, 3434, 0)};
            k.liveWorld(tiles);
            for (NPC n : World.getNPCs()) {
                if (n == null || n.hasFinished()) continue;
                boolean near = false;
                for (WorldTile t : tiles) if (n.getPlane() == t.getPlane() && n.withinDistance(t, 14)) near = true;
                if (near) System.out.println("NPC " + n.getId() + " " + com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(n.getId()).name + " at " + n.getX() + "," + n.getY() + "," + n.getPlane() + " home " + n.getRespawnTile());
            }
        });
    }
}
