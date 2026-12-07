package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Actual map stations and real encrypted object/item-on-object clicks, never profile files. */
public final class Native950QuestIngredientsAcceptance {
    private static final java.util.List<Integer> wireFlour = new java.util.ArrayList<>();
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            Native950QuestIngredients.verifyCacheBindings();
            try (Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture()) {
                f.channel.pipeline().addLast(new io.netty.channel.ChannelOutboundHandlerAdapter() {
                    @Override public void write(io.netty.channel.ChannelHandlerContext context, Object message,
                            io.netty.channel.ChannelPromise promise) throws Exception {
                        if (message instanceof com.rs.network.protocol.modern950.Native950Packets.Packet) {
                            com.rs.network.protocol.modern950.Native950Packets.Packet packet =
                                    (com.rs.network.protocol.modern950.Native950Packets.Packet) message;
                            byte[] data = packet.payload();
                            if (packet.type() == com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.VARP_SMALL
                                    && data.length == 3 && ((data[1] & 255) << 8 | (data[2] - 128) & 255) == 3193)
                                wireFlour.add((int) data[0]);
                        }
                        context.write(message, promise);
                    }
                });
                milk(f); wheat(f); mill(f);
            }
            return null;
        }).get(120, TimeUnit.SECONDS);
        System.out.println("PASS: cache-pinned milk/wheat/Mill Lane flour via encrypted object and item-on-object packets;"
                + " missing ingredients, full backpack, exact selected slot, stale transform, duplicate controls and progress restore.");
    }
    private static void milk(Native950ProductionUiAcceptance.Fixture f) {
        f.clear(); WorldObject cow = f.station(137442);
        f.object(cow, 1); f.run(4);
        require(f.amount(1927) == 0, "Cow produced milk without an empty bucket");
        f.give(1925, 28); f.run(2);
        f.useObject(1925, 27, (1473 << 16) | 5, cow); f.run(4);
        require(f.amount(1925) == 27 && f.amount(1927) == 1, "Full-backpack milking did not exchange one bucket");
        require(f.player.getInventory().getItem(27).getId() == 1927, "Milking consumed a different selected slot");
        f.object(cow, 1); f.run(4);
        require(f.amount(1927) == 2, "Milk object option is not routed");
    }
    private static void wheat(Native950ProductionUiAcceptance.Fixture f) {
        f.clear(); WorldObject wheat = f.station(15506);
        f.object(wheat, 2); f.run(4);
        require(f.amount(1947) == 1, "Wheat's real second option did not pick wheat");
        f.give(1925, 27); f.run(2);
        f.object(wheat, 2); f.run(4);
        require(f.amount(1947) == 1, "Full backpack accepted another wheat");
    }
    private static void mill(Native950ProductionUiAcceptance.Fixture f) {
        f.clear(); f.give(1947, 2); f.give(1931, 1);
        WorldObject hopper = station(70034, 3166, 3307, 2);
        WorldObject controls = station(2718, 3165, 3305, 2);
        WorldObject bin = station(36880, 3166, 3306, 0);
        approach(f, controls); f.object(controls, 1); f.run(4);
        require(Native950QuestIngredients.snapshot(f.player)[1] == 0, "Empty controls made flour");
        approach(f, hopper); f.useObject(1947, f.slot(1947), (1473 << 16) | 5, hopper); f.run(4);
        require(f.amount(1947) == 1 && Native950QuestIngredients.snapshot(f.player)[0] == 1, "Hopper did not consume wheat");
        f.object(hopper, 1); f.run(4);
        require(f.amount(1947) == 1, "Full hopper consumed another wheat");
        approach(f, controls); f.object(controls, 1); f.run(4);
        require(Arrays.equals(new int[]{0,1}, Native950QuestIngredients.snapshot(f.player)), "Controls failed to grind wheat");
        require(f.player.getVarsManager().getValue(3193) == 1 && wireFlour.contains(1), "Flour-bin varp3193=1 did not reach the actual transport");
        f.object(controls, 1); f.run(4);
        require(Native950QuestIngredients.snapshot(f.player)[1] == 1, "Repeated controls duplicated flour");
        int[] progress = Native950QuestIngredients.snapshot(f.player);
        Native950QuestIngredients.restore(f.player, new int[]{0,0});
        Native950QuestIngredients.restore(f.player, progress);
        require(Arrays.equals(progress, Native950QuestIngredients.snapshot(f.player)), "Mill progress restore changed state");
        approach(f, bin);
        WorldObject visible = new WorldObject(36878, bin.getType(), bin.getRotation(), bin);
        f.object(visible, 1); f.run(4);
        require(f.amount(1931) == 0 && f.amount(1933) == 1, "Visible transformed flour bin did not fill the pot");
        require(Native950QuestIngredients.snapshot(f.player)[1] == 0, "Flour was not removed from the bin");
        require(f.player.getVarsManager().getValue(3193) == 0 && wireFlour.contains(0), "Empty flour-bin varp3193=0 did not reach the actual transport");
        f.give(1931, 1); f.run(2); f.object(visible, 1); f.run(4);
        require(f.amount(1931) == 1 && f.amount(1933) == 1, "Stale full-bin child duplicated flour");
        try { Native950QuestIngredients.restore(f.player, new int[]{0,31}); throw new AssertionError("Invalid flour count accepted"); }
        catch (IllegalArgumentException expected) { }
        require(Native950QuestIngredients.snapshot(f.player)[1] == 0, "Invalid progress changed live state");
    }
    private static WorldObject station(int id, int x, int y, int plane) {
        WorldTile tile = new WorldTile(x,y,plane); World.getRegion(tile.getRegionId(), true);
        WorldObject object = World.getObjectWithSlot(tile, Region.OBJECT_SLOT_FLOOR);
        require(object != null && object.getId() == id, "Real map station changed: " + id);
        return object;
    }
    private static void approach(Native950ProductionUiAcceptance.Fixture f, WorldObject object) {
        f.input.walking(); f.player.resetWalkSteps(); f.player.unlock(); f.player.setNextWorldTile(null);
        for (int radius=1;radius<=5;radius++) for(int dx=-radius;dx<=radius;dx++)for(int dy=-radius;dy<=radius;dy++) {
            int x=object.getX()+dx,y=object.getY()+dy;
            if(!World.isFloorFree(object.getPlane(),x,y))continue;
            if(RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,x,y,object.getPlane(),1,new ObjectStrategy(object),false)!=0
                    ||RouteFinder.lastIsAlternative())continue;
            f.player.setLocation(new WorldTile(x,y,object.getPlane()));
            World.updateEntityRegion(f.player);f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();
            f.player.resetMasks();f.run(2);return;
        }
        throw new IllegalStateException("No approach tile for "+object);
    }
    private static void require(boolean condition,String message) {
        if(!condition)throw new IllegalStateException(message);
    }
}