package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

import java.util.Arrays;
import java.util.function.BooleanSupplier;

/**
 * DIALOGUE-UI: a spirit tree's "Teleport" (and its talk's "Travel.") on the retail Spirit Trees map, interface 1145,
 * instead of the chatbox destination list. The map is the one {@link Native950SpiritTreeRooterUi} already drives for
 * the re-rooter: twelve rows authored in enums 8839 (button), 2535 (label) and 2536 (packed arrival tile), drawn by
 * client script 9760 from the statuses script 9765 computes; this owner reuses that class's row tables and status
 * rules ({@link Native950SpiritTreeRooterUi#status}).
 *
 * <p>Differences from the re-rooter, both the trees' standing policy ({@link Native950SpiritTrees}: ungated until the
 * gating quests exist): Tree Gnome Village is not required, and the Prifddinas row is open - its only client reader
 * is 9765's varbit 25045, which this view sets to 1 on the wire without saving it (the re-rooter re-sends the stored
 * value when it opens). "You are here" (varp 2662) is the row whose arrival tile is next to the clicked tree.
 * A grown tree in a Farming patch uses the same view from its own row. Arrival is the row's authored tile.
 */
final class Native950SpiritTreeMapUi {
    static final int FACE = Native950SpiritTreeRooterUi.FACE, CLOSE = 31, PRIFDDINAS_ROW = 9, HOUSE_ROW = 11, PRIFDDINAS_UNLOCK = 25045;
    private static final Object KEY = new Object(), BUSY = new Object();

    static final class View {
        final WorldTile origin, here; final int hereRow; final BooleanSupplier ready; final Channel channel; final Object controller; final Thread owner;
        /** The journey for a chosen row; null = {@link #travel}. A house tree leaves the instance its own way. */
        final java.util.function.IntPredicate traveller;
        Native950InventionScreens.Central central; int[] statuses; int settle = 2;
        View(Player p, int hereRow, BooleanSupplier ready, java.util.function.IntPredicate traveller) {
            origin = new WorldTile(p); this.hereRow = hereRow; this.ready = ready; this.traveller = traveller;
            here = hereRow < 0 ? new WorldTile(origin) : new WorldTile(Native950SpiritTreeRooterUi.TILES[hereRow]);
            channel = p.getRealChannel(); controller = p.getControlerManager().getControler(); owner = Thread.currentThread();
        }
    }

    private Native950SpiritTreeMapUi() { }

    static View view(Player p) { Object v = p == null ? null : p.getTemporaryAttributtes().get(KEY); return v instanceof View ? (View) v : null; }
    static boolean isOpen(Player p) { View v = view(p); return v != null && owns(p, v); }
    static boolean owns(Player p, View v) { return v.central != null && v.central == Native950InventionScreens.central(p) && Native950InventionScreens.isOpen(p, FACE); }
    static boolean current(Player p, View v) {
        return view(p) == v && owns(p, v) && v.owner == Thread.currentThread() && v.channel == p.getRealChannel() && p.matches(v.origin)
                && v.controller == p.getControlerManager().getControler() && Native950InventionScreens.live(p) && v.ready.getAsBoolean();
    }

    /** A row's map label (enum 2535: "Tree Gnome Village", ..., "Other realms: Your house"). */
    static String name(int row) { return com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(2535).getStringValue(row); }

    /** The row whose authored arrival tile lies next to a tree at {@code (x, y, plane)}, or -1. */
    static int rowNear(int x, int y, int plane) {
        int best = -1, bestDistance = Integer.MAX_VALUE;
        for (int row = 0; row < HOUSE_ROW; row++) {
            WorldTile t = new WorldTile(Native950SpiritTreeRooterUi.TILES[row]);
            if (t.getPlane() != plane) continue;
            int d = Math.max(Math.abs(t.getX() - x), Math.abs(t.getY() - y));
            if (d <= Native950SpiritTrees.TREE_RADIUS && d < bestDistance) { best = row; bestDistance = d; }
        }
        return best;
    }

    /** Opens the map for the tree the player is using; false when it cannot be shown (the chatbox list remains). */
    static boolean open(Player p, WorldObject tree, BooleanSupplier ready) {
        return tree != null && open(p, rowNear(tree.getX(), tree.getY(), tree.getPlane()), ready, null);
    }

    /**
     * Opens the map with {@code hereRow} as "You are here" (-1: none) and {@code traveller} making the journey for a chosen
     * row (null: {@link #travel}); the house's spirit tree passes its own row and the housing exit.
     */
    static boolean open(Player p, int hereRow, BooleanSupplier ready, java.util.function.IntPredicate traveller) {
        if (p == null || !Native950InventionScreens.live(p) || !Native950InventionScreens.centralFree(p) || p.getTemporaryAttributtes().containsKey(BUSY)) return false;
        if (ready != null && !ready.getAsBoolean()) return false;
        Native950SpiritTreeRooterUi.verify();
        Native950InventionScreens.openCentral(p, FACE, 356, 334);
        View v = new View(p, hereRow, ready == null ? () -> true : ready, traveller);
        v.central = Native950InventionScreens.central(p);
        p.getTemporaryAttributtes().put(KEY, v);
        Native950InventionScreens.send(p, Native950Packets.interfaceEvents(FACE, CLOSE, -1, -1, 2));
        render(p, v);
        return true;
    }

    static int status(Player p, View v, int row) {
        if (row == PRIFDDINAS_ROW && v.here.getTileHash() != Native950SpiritTreeRooterUi.TILES[row]) return 1;
        return Native950SpiritTreeRooterUi.status(p, row, v.here);
    }
    static int[] statuses(Player p, View v) { int[] out = new int[12]; for (int row = 0; row < 12; row++) out[row] = status(p, v, row); return out; }

    static void render(Player p, View v) {
        for (int i = 0; i < Native950SpiritTreeRooterUi.PLOTS.length; i++)
            Native950ArchaeologyUi.varbit(p, Native950SpiritTreeRooterUi.PLOT_BITS[i], Native950SpiritTreeRooterUi.plotValue(p, i));
        Native950ArchaeologyUi.varbit(p, 61257, Native950HousingTeleports.hasHouseSpiritTree(p) ? 1 : 0);
        Native950ArchaeologyUi.varp(p, 2262, Native950QuestRegistry.status(p, 49) == 2 ? 10 : Math.min(9, Native950QuestProgress.stage(p, 49)));
        for (int id : new int[] {10479, 58466}) Native950ArchaeologyUi.varbit(p, id, Native950SpiritTreeRooterUi.bit(p, id));
        Native950InventionScreens.send(p, Native950Packets.varbitLarge(PRIFDDINAS_UNLOCK, 1)); // ungated, never saved
        Native950ArchaeologyUi.varp(p, 2662, v.here.getTileHash());
        v.statuses = statuses(p, v);
        for (int row = 0; row < 12; row++)
            Native950InventionScreens.send(p, Native950Packets.interfaceEvents(FACE, Native950SpiritTreeRooterUi.COMPONENTS[row], -1, -1, v.statuses[row] == 1 ? 2 : 0));
        Native950InventionScreens.send(p, Native950Packets.runClientScript(9760));
    }

    static boolean handle(Player p, InterfaceAction a) { return click(p, a.interfaceId(), a.componentId(), a.option(), a.slot(), a.itemId()); }

    /** The decoded click (also the headless acceptances' seam). */
    static boolean click(Player p, int face, int component, int option, int slot, int item) {
        View v = view(p);
        if (v == null || face != FACE) return false;
        if (!owns(p, v)) { close(p); return false; }
        if (!current(p, v)) { close(p); return true; }
        if (option != 1 || slot != -1 || item != -1 || p.getTemporaryAttributtes().containsKey(BUSY)) return true;
        if (component == CLOSE) { close(p); return true; }
        int row = -1;
        for (int r = 0; r < 12; r++) if (Native950SpiritTreeRooterUi.COMPONENTS[r] == component) row = r;
        if (row < 0 || status(p, v, row) != 1) return true;
        p.getTemporaryAttributtes().put(BUSY, Boolean.TRUE);
        try {
            if (!p.getControlerManager().processButtonClick(FACE, component, -1, -1, PacketRepository.ACTION_BUTTON1_PACKET) || !current(p, v)) return true;
            close(p);
            if (v.traveller != null) v.traveller.test(row); else travel(p, row);
            return true;
        } finally {
            p.getTemporaryAttributtes().remove(BUSY);
        }
    }

    /** The journey the chatbox list made, to the map row's authored tile ("You feel at one with the spirit tree."). */
    static boolean travel(Player p, int row) {
        if (row == HOUSE_ROW) { Native950HousingTeleports.spiritTreeHome(p); return true; }
        WorldTile arrival = new WorldTile(Native950SpiritTreeRooterUi.TILES[row]);
        World.getRegion(arrival.getRegionId(), true);
        if (!World.isFloorFree(arrival.getPlane(), arrival.getX(), arrival.getY(), 1)) { p.sendMessage("That spirit tree cannot be reached."); return false; }
        if (!p.getControlerManager().processObjectTeleport(new WorldTile(arrival))) return false;
        p.stopAll();
        if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);
        p.useStairs(-1, arrival, 0, 1);
        p.sendMessage(Native950SpiritTrees.ARRIVED);
        return true;
    }

    static void tick(Player p) {
        View v = view(p);
        if (v == null) return;
        if (!current(p, v)) { close(p); return; }
        if (!Arrays.equals(v.statuses, statuses(p, v)) || v.settle > 0 && --v.settle == 0) render(p, v);
    }

    static void close(Player p) {
        View v = view(p);
        if (v == null) return;
        p.getTemporaryAttributtes().remove(KEY);
        if (owns(p, v)) Native950InventionScreens.closeCentral(p, FACE);
    }
}
