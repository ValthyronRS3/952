package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Uses the actual two cached Um openings and encrypted first-option clicks. */
public final class Native950UmCaveAcceptance {
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{
            Native950ObjectTransitions.verifyCacheBindings();
            try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
                WorldObject surface=object(126997,1135,1707,1);
                WorldObject cave=object(126998,1155,2024,0);
                WorldObject trollgrav=object(126999,1207,2014,0);
                require(!Native950ObjectTransitions.accepts(trollgrav,1),"NPC-only Trollgrav was linked");
                require(!Native950ObjectTransitions.accepts(new WorldObject(126997,10,1,1136,1707,1),1),"Unlisted duplicate accepted");
                require(Native950ObjectTransitions.use(f.player,surface,1)!=null,"Remote transition accepted");
                move(f,new WorldTile(1132,1707,1));
                require(Native950ObjectTransitions.use(f.player,surface,1)!=null,"Wrong approach accepted");
                f.object(surface,1);f.run(4);com.rs.game.tasks.WorldTasksManager.processTasks();
                require(destination(f,1160,2026,0),"Encrypted cave entrance did not reach the cave");
                move(f,new WorldTile(1160,2026,0));
                // The interior arrival must connect to the room containing the resident trolls.
                int route=com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER,
                        1160,2026,0,1,new com.rs.game.route.strategy.FixedTileStrategy(1171,2028),false);
                require(route>=0&&!com.rs.game.route.RouteFinder.lastIsAlternative(),"Arrival is outside the accessible cave");
                f.object(cave,1);f.run(4);com.rs.game.tasks.WorldTasksManager.processTasks();
                require(destination(f,1133,1707,1),"Encrypted cave exit did not return to Um");
            }
            return null;
        }).get(120,TimeUnit.SECONDS);
        System.out.println("PASS: real-cache Um cave paired entrances, route-to-approach, connected interior arrival, encrypted clicks and NPC-only Trollgrav refusal.");
    }
    private static boolean destination(Native950ProductionUiAcceptance.Fixture f,int x,int y,int plane){
        WorldTile pending=f.player.getNextWorldTile();
        return f.player.matches(new WorldTile(x,y,plane))||pending!=null&&pending.matches(new WorldTile(x,y,plane));
    }
    private static WorldObject object(int id,int x,int y,int plane){
        WorldTile t=new WorldTile(x,y,plane);World.getRegion(t.getRegionId(),true);
        WorldObject o=World.getObjectWithSlot(t,2);require(o!=null&&o.getId()==id,"Cached opening changed: "+id);return o;
    }
    private static void move(Native950ProductionUiAcceptance.Fixture f,WorldTile tile){
        f.input.walking();f.player.resetWalkSteps();f.player.unlock();f.player.setNextWorldTile(null);f.player.setLocation(tile);
        World.updateEntityRegion(f.player);f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();f.player.resetMasks();f.run(2);
    }
    private static void require(boolean value,String message){if(!value)throw new IllegalStateException(message);}
}