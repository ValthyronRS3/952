package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;

/** Priest in Peril round 1: what gate 3445 (3432,9897,0) does when Open is clicked from the monument room, and the route to Drezel after it. */
public final class PipGateProbe {
    static void dump(Native950QuestAcceptanceKit k, String when) {
        StringBuilder b = new StringBuilder("[pip] " + when + ": player " + k.p() + " chat " + k.chatSinceStep() + "\n");
        for (int x = 3430; x <= 3434; x++) for (int y = 9895; y <= 9899; y++) {
            WorldTile t = new WorldTile(x, y, 0);
            for (int slot = 0; slot <= 3; slot++) { WorldObject o = World.getObjectWithSlot(t, slot); if (o != null) b.append("  obj ").append(o.getId()).append(" at ").append(x).append(',').append(y).append(" type ").append(o.getType()).append(" rot ").append(o.getRotation()).append('\n'); }
            b.append("  mask ").append(x).append(',').append(y).append(" = 0x").append(Integer.toHexString(World.getMask(0, x, y))).append('\n');
        }
        int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, k.p().getX(), k.p().getY(), 0, 1, new FixedTileStrategy(3439, 9895), true);
        b.append("  route to 3439,9895: ").append(steps).append(" alternative ").append(RouteFinder.lastIsAlternative());
        System.out.println(b);
    }
    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "pip gate probe", Native950QPriestInPeril.KEY, new WorldTile(3421, 9893, 0), k -> {
            k.stage(Native950QPriestInPeril.COFFIN_SEALED, 0);
            WorldObject gate = k.object(Native950QPriestInPeril.DREZEL_GATE, 3432, 9897, 0);
            k.at(3421, 9893, 0);
            dump(k, "before");
            k.walkTo(3421, 9893);
            k.f.objectClick(gate, 1, gate.getId());
            for (int i = 0; i < 12; i++) { k.tick(1); System.out.println("[pip] tick " + i + " at " + k.p() + " locked " + k.p().isLocked()); }
            dump(k, "after Open");
            try { Thread.sleep(2000); } catch (InterruptedException e) { }
            k.tick(2);
            dump(k, "after 2 s");
            for (int[] t : new int[][]{{3433, 9897}, {3434, 9897}, {3435, 9896}, {3437, 9895}, {3439, 9895}}) {
                int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, k.p().getX(), k.p().getY(), 0, 1, new FixedTileStrategy(t[0], t[1]), true);
                System.out.println("[pip] route " + t[0] + "," + t[1] + " = " + steps + " alt " + RouteFinder.lastIsAlternative() + " last " + (steps > 0 ? RouteFinder.getLastPathBufferX()[0] + "," + RouteFinder.getLastPathBufferY()[0] : "-"));
            }
            for (int x = 3433; x <= 3440; x++) for (int y = 9894; y <= 9898; y++) System.out.println("[pip] mask " + x + "," + y + " = 0x" + Integer.toHexString(World.getMask(0, x, y)));
            k.summary("probe only");
        });
    }
}
