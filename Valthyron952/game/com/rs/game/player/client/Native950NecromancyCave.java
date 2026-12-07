package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;

/**
 * SKILLS11 necromancy: the City of Um troll cave (wiki: City of Um troll cave; Large cave opening
 * (City of Um)). The surface opening 126997 "Smells of ectoplasm and goutweed" sits south-east of the
 * bank (static map: 4x4 at 1135,1707,1); inside, 126998 "An opening out to the City of Um" (3x3 at
 * 1155,2024,0, region 4639 = the wiki's {{Map|x=1185|y=2021}}) leads back out, and 126999 "Strictly
 * trolls only" is the Trollgrav entrance, which "cannot be entered by players as it is guarded by
 * Seradoomin". Both usable openings carry the cache option "Enter".
 *
 * <p>Arrival tiles are walkable tiles from which the other opening is in reach on the 950 collision map
 * (tools/necromancy/NecromancyCaveTiles11.java): 1158,2025,0 on the cave side of 126998 and 1134,1708,1
 * west of 126997. Retail's exact arrival tiles are not published (APPROX).</p>
 */
public final class Native950NecromancyCave {
    public static final int SURFACE = 126997, EXIT = 126998, TROLLGRAV = 126999;
    public static final WorldTile INSIDE = new WorldTile(1158, 2025, 0), OUTSIDE = new WorldTile(1134, 1708, 1);

    private Native950NecromancyCave() { }

    public static boolean accepts(int id, int option) {
        // SKILLS11 coordinator: the paired Enter openings 126997/126998 are owned by the existing Native950ObjectTransitions link
        // (route-to-approach, interior arrival 1160,2026 checked by Native950UmCaveAcceptance); only the NPC-only Trollgrav is claimed here.
        return option == 1 && id == TROLLGRAV && Native950NecromancyAssets.object(id);
    }

    public static boolean enter(Player player, WorldObject object) {
        switch (object.getId()) {
            case SURFACE: move(player, INSIDE, "You enter the troll cave."); return true;
            case EXIT: move(player, OUTSIDE, "You leave the troll cave."); return true;
            case TROLLGRAV:
                player.sendMessage("Seradoomin blocks the way: Trollgrav is strictly for trolls only.");
                return true;
            default: return false;
        }
    }

    static void move(Player player, WorldTile to, String message) {
        player.stopAll();
        player.resetWalkSteps();
        player.setNextWorldTile(to);
        player.sendMessage(message);
    }
}
