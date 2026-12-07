package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Isolated real-cache region collision and encrypted native Climb dialogue regression. */
public final class Native950WorldNavigationAcceptance {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            archaeologyDestination();
            clipping();
            try (Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture()) {
                WorldObject ladder = f.station(36796);
                require(Native950ObjectNavigation.accepts(ladder, 1), "Real-cache Climb option not claimed");
                f.object(ladder, 1); f.run(4);
                require(f.player.getNative950Dialogues().interfaceId() == 1188, "Bare Climb did not render choices");
                require(f.count(ServerPacket.RUNCLIENTSCRIPT) > 0, "No native option rendering frames");
                f.response(1188, 8);
                com.rs.game.tasks.WorldTasksManager.processTasks();
                require(f.player.getNextWorldTile() != null && f.player.getNextWorldTile().getPlane() == 1,
                        "Climb up did not schedule the selected plane change");
                require(!f.player.getDialogueManager().hasDialogue(), "Selection left the dialogue open");
                f.player.unlock(); f.player.setNextWorldTile(null);
                f.object(ladder, 1); f.run(4);
                f.response(1188, 18);
                require(f.player.getNextWorldTile() == null, "Cancel moved the player");
                f.object(ladder, 1); f.run(4);
                World.removeObject(ladder);
                f.response(1188, 8);
                require(f.player.getNextWorldTile() == null, "A removed ladder accepted stale dialogue");
            }
            return null;
        }).get(120, TimeUnit.SECONDS);
        System.out.println("PASS: invariant transform clip/unclip, cold Archaeology/Burthorpe destinations and blocked Smithing refusal and native Climb choices/cancel/stale object via encrypted packets");
        System.out.println("LIMIT: player-dependent transform collision and underground destinations remain unchanged.");
    }
    private static void archaeologyDestination() {
        WorldTile tile=new WorldTile(3356,3394,0);
        require(!World.isRegionLoaded(tile.getRegionId()),"Archaeology destination must begin with cold collision");
        String previous=System.getProperty(Native950DevelopmentCommands.PROPERTY);
        System.setProperty(Native950DevelopmentCommands.PROPERTY,"true");
        io.netty.channel.embedded.EmbeddedChannel channel=new io.netty.channel.embedded.EmbeddedChannel(){
            @Override protected java.net.SocketAddress remoteAddress0(){return new java.net.InetSocketAddress("127.0.0.1",43650);}
        };
        try {
            com.rs.game.player.Player player=com.rs.game.player.Player.createNative950("archaeology-route",new WorldTile(3217,3258,0),channel);player.setActive(true);
            Native950DevelopmentCommands.handle(player,channel,";;nxt archaeology");
            require(player.getNextWorldTile()!=null&&tile.matches(player.getNextWorldTile()),"Cold archaeology command falsely reports destination blocked");
            require(World.canMoveNPC(tile,1)&&World.isFloorFree(0,tile.getX(),tile.getY(),1),"Development destination is not clear");
            WorldObject bench=World.getObjectWithSlot(new WorldTile(3355,3393,0),2);
            require(bench!=null&&bench.getId()==115421&&bench.getType()==10&&bench.getRotation()==3,"Actual archaeology workbench changed");
            int route=com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER,tile.getX(),tile.getY(),0,1,new com.rs.game.route.strategy.ObjectStrategy(bench),false);
            require(route==0&&!com.rs.game.route.RouteFinder.lastIsAlternative(),"Destination is not immediately adjacent to the current workbench");
            require(World.checkWalkStep(0,tile.getX(),tile.getY(),0,1,1),"Destination has no clear northward exit");
            WorldTile burthorpe=new WorldTile(2922,3578,0);player.setNextWorldTile(null);
            require(!World.isRegionLoaded(burthorpe.getRegionId()),"Burthorpe destination must begin with cold collision");
            Native950DevelopmentCommands.handle(player,channel,";;nxt burthorpe");
            require(player.getNextWorldTile()!=null&&burthorpe.matches(player.getNextWorldTile())&&World.canMoveNPC(burthorpe,1),"Cold Burthorpe shortcut failed to load its clear destination");
            WorldTile smithing=new WorldTile(3228,3255,0);player.setNextWorldTile(null);
            Native950DevelopmentCommands.handle(player,channel,";;nxt smithing");
            require(World.isRegionLoaded(smithing.getRegionId())&&!World.canMoveNPC(smithing,1)&&player.getNextWorldTile()==null,"Loading collision bypassed refusal of the blocked smithing shortcut");
        } finally {
            channel.finishAndReleaseAll();
            if(previous==null)System.clearProperty(Native950DevelopmentCommands.PROPERTY);else System.setProperty(Native950DevelopmentCommands.PROPERTY,previous);
        }
    }
    private static void clipping() {
        ObjectDefinitions base = ObjectDefinitions.getObjectDefinitions(109404);
        require(base.loaded && base.clipType == 1 && base.transforms != null, "Menaphos marker identity changed");
        Region region = new Region(12850);
        WorldObject marker = new WorldObject(109404, 22, 0, 3210, 3210, 0);
        region.clip(marker, 10, 10);
        require(region.forceGetRegionMap().getMasks()[0][10][10] == 0,
                "Invisible/non-clipping Menaphos transform still blocks the floor");
        // Removing the marker must not erase a separate floor obstacle.
        region.forceGetRegionMap().addFloor(0, 10, 10);
        int obstacle = region.forceGetRegionMap().getMasks()[0][10][10];
        region.unclip(marker, 10, 10);
        require(obstacle != 0 && region.forceGetRegionMap().getMasks()[0][10][10] == obstacle,
                "Unclipping an empty transform erased unrelated floor collision");
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}