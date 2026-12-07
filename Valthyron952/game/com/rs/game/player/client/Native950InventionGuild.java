package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;

/**
 * BIG8P2 invention: the Invention Guild (RS3 wiki "Invention Guild").
 *
 * <p>The entrance north-east of Falador is multiloc 100850 at 2995,3440 on varbit 30233 (0 "Workshop", 1 "Invention
 * guild", both "Enter"); the guild itself is the 950 map region 96,16 - exit 100937 ("Leave") at 6168,1037, the two
 * inventor's workbenches 100873/100874, the bank chest 100955, the parts bin 100877, the technology noticeboard 102692
 * and the machine room (see {@link Native950InventionMachines}). Entry needs Invention (80 Crafting, Divination and
 * Smithing); "an Invention level of 1 is required to enter the guild". Native950InventionTutorial owns the mandatory introduction and projects only the
 * stages proven by script12061. Existing earned Invention progress is grandfathered.
 */
public final class Native950InventionGuild {
    public static final int ENTRANCE = 100850, EXIT = 100937, BANK_CHEST = 100955, PARTS_BIN = 100877;
    public static final int[] NOTICEBOARDS = {102692, 102693, 102694};
    static final int DOOR_VARBIT = 30233, TUTORIAL_VARBIT = 30223, TUTORIAL_DONE = 105;
    static final WorldTile INSIDE = new WorldTile(6168, 1039, 0), OUTSIDE = new WorldTile(2995, 3434, 0);
    private static final String SENT = "native950.invention.guildVarbits";

    private Native950InventionGuild() {}

    public static boolean inGuild(Player p) { return p != null && p.getRegionId() == ((96 << 8) | 16); }

    static boolean noticeboard(int id) { for (int n : NOTICEBOARDS) if (n == id) return true; return false; }

    /** Objects this module answers (router accept pass). */
    public static boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || option < 1 || option > 5) return false;
        int id = o.getId();
        return id == ENTRANCE && option == 1 || id == EXIT && option == 1 || id == PARTS_BIN && option == 1
                || noticeboard(id) || Native950InventionMachines.isMachineObject(o);
    }

    /** Objects this module answers (router use pass, after the approach). */
    public static void useObject(Player p, WorldObject o, int option) {
        if (p == null || o == null) return;
        int id = o.getId();
        if (id == ENTRANCE) { enter(p); return; }
        if (id == EXIT) { leave(p); return; }
        if (id == PARTS_BIN) { Native950InventionTutorial.partsBin(p,o); return; }
        if (noticeboard(id)) { Native950InventionTechTree.noticeboard(p, option); return; }
        if (Native950InventionMachines.isMachineObject(o)) Native950InventionMachines.useObject(p, o, option);
    }

    static boolean move(Player p, WorldTile to) {
        World.getRegion(to.getRegionId(), true);
        if (!World.isFloorFree(to.getPlane(), to.getX(), to.getY(), 1)) return false;
        p.useStairs(-1, to, 0, 1);
        return true;
    }

    public static boolean enter(Player p) {
        String why = Native950Invention.baseRequirement(p);
        if (why != null) { p.sendMessage(why); return false; }
        if (!move(p, INSIDE)) return false;
        Native950InventionClientVars.sync(p);
        return true;
    }

    public static boolean leave(Player p) { return move(p, OUTSIDE); }

    /** Write the tutorial stage again. Discovery's list is built from this varbit, not from the server. */
    static void republish(Player p) {
        if (p != null) p.getTemporaryAttributtes().remove(SENT);
        publish(p);
    }

    /** Guild door and tutorial varbits, once per session (from the Invention varp sync). */
    static void publish(Player p) {
        if (p.getRealChannel() == null || !p.getRealChannel().isActive()) return;
        int door = Native950Invention.baseRequirement(p) == null ? 1 : 0;
        int stage=Native950InventionTutorial.clientStage(p);
        int value=door*1000+stage*2+(Native950InventionTutorial.tools(p)?1:0);
        Object sent = p.getTemporaryAttributtes().get(SENT);
        if (sent instanceof Integer && (Integer) sent == value) return;
        p.getRealChannel().write(Native950Packets.varbitSmall(DOOR_VARBIT, door));
        p.getRealChannel().write(Native950Packets.varbitSmall(TUTORIAL_VARBIT, stage));
        p.getRealChannel().write(Native950Packets.varbitSmall(30224,Native950InventionTutorial.tools(p)?1:0));
        p.getTemporaryAttributtes().put(SENT, value);
    }
}
