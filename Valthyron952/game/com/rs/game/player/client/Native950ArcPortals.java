package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * Tortle portals on The Islands That Once Were Turtles (RS3 wiki <i>Tortle portal</i>).
 *
 * <p>The five portal locs (105109-105113) are multilocs on varbit 33874 whose transform tables read, in the 950 cache:
 * value 0 every portal "Tortle portal" 105108 [Charge]; value 1 the fort pair live (105109 -> 112045 "to North Turtle",
 * 105110 -> 112043 "to East Turtle"); value 2 also the west pair (105111 -> 112046 "to West Turtle", 105112 -> 112045);
 * value 3 also the Waiko portal (105113 -> 112044 "to Waiko"). The wiki's charging rules match that order: "The first
 * portal ... can be charged without any energy, but does require level 90 Divination"; the west-side portal "requires
 * 50 ancestral energy as a one time payment"; the Waiko portal "also requires 50 ancestral energy". The tier is saved
 * (tag 65) and published to the client as varbit 33874 at login and on every charge.
 */
final class Native950ArcPortals {
    static final int VARBIT = 33874, UNPOWERED = 105108, ANCESTRAL = 38622;
    static final int FORT = 105109, MIDDLE_EAST = 105110, MIDDLE_WEST = 105111, WEST_NORTH = 105112, WEST_WAIKO = 105113;
    static final int[] BASES = {FORT, MIDDLE_EAST, MIDDLE_WEST, WEST_NORTH, WEST_WAIKO};
    static final int[] CHILDREN = {UNPOWERED, 112043, 112044, 112045, 112046};

    private Native950ArcPortals() { }

    static boolean isPortal(WorldObject o) { for (int b : BASES) if (o != null && o.getId() == b) return true; return false; }

    static boolean matches(WorldObject o, int clickedId) {
        if (!isPortal(o)) return false;
        for (int c : CHILDREN) if (c == clickedId) return true;
        return false;
    }

    /** The tier at which a portal is live: 1 for the fort pair, 2 for the west pair, 3 for the Waiko portal. */
    static int tier(int base) { return base == FORT || base == MIDDLE_EAST ? 1 : base == WEST_WAIKO ? 3 : 2; }

    /** Where a live portal sends the player (beside the portal at the other end, or Waiko). */
    static WorldTile destination(int base) {
        switch (base) {
            case FORT: return beside(new WorldTile(2217, 11482, 0));        // middle island, Halia's
            case MIDDLE_EAST: return beside(new WorldTile(2251, 11432, 0)); // the fort island
            case MIDDLE_WEST: return beside(new WorldTile(2106, 11444, 0)); // the western (Divination) island
            case WEST_NORTH: return beside(new WorldTile(2190, 11475, 0));  // back to the middle island
            default: return new WorldTile(Native950ArcTravel.Island.WAIKO.teleport);
        }
    }

    static WorldTile beside(WorldTile portal) {
        World.getRegion(portal.getRegionId(), true);
        int[][] ring = {{0, -1}, {1, 0}, {-1, 0}, {0, 1}, {1, -1}, {-1, -1}, {1, 1}, {-1, 1}};
        for (int r = 1; r <= 2; r++) for (int[] d : ring) {
            int x = portal.getX() + d[0] * r, y = portal.getY() + d[1] * r;
            if (World.isFloorFree(0, x, y, 1)) return new WorldTile(x, y, 0);
        }
        return portal;
    }

    static void publish(Player p) {
        Native950ArcVars.varbit(p, VARBIT, Native950ArcState.get(p).portalTier); // PASS 2: undeclared varbit goes direct
    }

    static void use(Player p, WorldObject o) {
        int base = o.getId(), need = tier(base);
        Native950ArcState s = Native950ArcState.get(p);
        if (s.portalTier >= need) { activate(p, base); return; }
        if (s.portalTier < need - 1) { p.sendMessage("The portals must be charged in order: start with the one on the fort island."); return; }
        if (need == 1) {
            if (p.getSkills().getLevel(Skills.DIVINATION) < 90) { p.sendMessage("You need a Divination level of 90 to charge the portal."); return; }
        } else if (!Native950Skilling.consumeItem(p, ANCESTRAL, 50)) { p.sendMessage("You need 50 ancestral energy to charge this portal."); return; }
        s = Native950ArcState.get(p); s.portalTier = need; s.save(p);
        publish(p);
        p.setNextAnimation(new com.rs.game.Animation(Native950ArcGathering.HARVEST_ANIM));
        p.sendMessage("You infuse the portal with anima. It hums into life.");
    }

    static void activate(Player p, int base) {
        String refusal = Native950ArcTravel.refusal(p);
        if (refusal != null) { p.sendMessage(refusal); return; }
        WorldTile to = destination(base);
        if (!p.getControlerManager().processObjectTeleport(new WorldTile(to))) return;
        p.stopAll();
        p.useStairs(-1, to, 1, 2, base == WEST_WAIKO ? "The portal carries you to Waiko." : "The portal carries you across the water.");
    }
}
