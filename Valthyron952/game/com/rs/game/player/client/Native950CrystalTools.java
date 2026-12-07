package com.rs.game.player.client;

import com.rs.game.WorldTile;

/** Location-dependent crystal-tool economy shared by the skill-specific tools. */
public final class Native950CrystalTools {
    private Native950CrystalTools() { }
    /** Native Prifddinas city map footprint: the nine squares containing its elevated city and towers.
     * The existing Wiki NPC overlay places the city on plane 1 and its Tower of Voices on plane 2.
     * Plane 0 is the forest/entrance below the city and does not receive the city discount. */
    public static boolean inPrifddinas(WorldTile tile) {
        return tile!=null&&tile.getPlane()>=1&&tile.getPlane()<=2
                &&tile.getX()>=2112&&tile.getX()<2304&&tile.getY()>=3264&&tile.getY()<3456;
    }
}
