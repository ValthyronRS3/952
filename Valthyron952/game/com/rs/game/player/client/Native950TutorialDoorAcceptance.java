package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Real cache walls, encrypted clicks, object publication and per-tick walking (never a teleport). */
public final class Native950TutorialDoorAcceptance {
    private static int checks;
    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    // id, map x/y, first side x/y, other side x/y, required tutorial phase.
    private static final int[][] DOORS = {
        {110897,3802,4259,3801,4259,3803,4259,2},
        {110898,3776,4242,3775,4242,3777,4242,17},
        {110899,3834,4276,3833,4276,3835,4276,35},
        {110900,3826,4254,3826,4253,3826,4255,38},
        {110907,3793,4244,3792,4244,3794,4244,11},
        {110908,3793,4243,3792,4244,3794,4244,11},
        {110911,3678,4310,3677,4310,3679,4310,28},
        {110912,3678,4309,3677,4310,3679,4310,28}
    };

    private static WorldObject closed(int[] row) {
        World.getRegion(new WorldTile(row[1],row[2],0).getRegionId(),true);
        WorldObject object = World.getObjectWithId(new WorldTile(row[1],row[2],0),row[0]);
        check(object != null && !World.isSpawnedObject(object),"original map door " + row[0]);
        return object;
    }

    private static void phase(Native950QuestTestFixture f,int value) {
        Native950FeatureState.put(f.player,221,new byte[]{1,(byte)value,2,2,2});
    }

    private static boolean directRoute(int x,int y,int toX,int toY) {
        int count = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,x,y,0,1,
                new FixedTileStrategy(toX,toY),false);
        if (count < 0 || RouteFinder.lastIsAlternative()) return false;
        int distance = 0;
        for (int i=count-1;i>=0;i--) {
            int nextX=RouteFinder.getLastPathBufferX()[i], nextY=RouteFinder.getLastPathBufferY()[i];
            distance += Math.max(Math.abs(nextX-x),Math.abs(nextY-y));
            x=nextX; y=nextY;
        }
        return distance <= 3;
    }

    private static void cross(Native950QuestTestFixture f, Native950ObjectsView objects,
                              int[] row, boolean reverse, boolean immediateOutside) {
        WorldObject door = closed(row);
        int fromX=reverse?row[5]:row[3], fromY=reverse?row[6]:row[4];
        int toX=reverse?row[3]:row[5], toY=reverse?row[4]:row[6];
        if (immediateOutside) fromX=row[1];
        f.move(fromX,fromY,0); f.player.setRunning(false); phase(f,41);
        objects.refresh(f.player); f.drain(); f.frames.clear();
        check(!directRoute(fromX,fromY,toX,toY),"closed wall blocks crossing " + row[0]);
        f.objectClick(door,1,door.getId());
        int walked=0;
        for (int tick=0;tick<6;tick++) {
            final int x=f.player.getX(), y=f.player.getY();
            f.worldTick(() -> {
                check(f.player.getNextWorldTile()==null,"no queued teleport " + row[0]);
            }, () -> {
                check(!f.player.hasTeleported() && f.player.getNextWorldTile()==null,
                        "no teleport mask or pending teleport " + row[0]);
                check(Math.max(Math.abs(f.player.getX()-x),Math.abs(f.player.getY()-y))<=1,
                        "ordinary one-tile walk " + row[0]);
            });
            if (f.player.getX()!=x || f.player.getY()!=y) walked++;
            objects.refresh(f.player); f.drain();
            if (f.player.getX()==toX && f.player.getY()==toY) break;
        }
        check(walked>0 && f.player.getX()==toX && f.player.getY()==toY,
                "walked to opposite side " + row[0] + " reverse=" + reverse + " " + f.messages());
        check(World.getObjectWithType(door,door.getType())!=door,"closed wall actually swung " + row[0]);
        int leaves=row[0]>=110907?2:1;
        check(f.count(ServerPacket.LOC_DEL)>=leaves,"all closed leaves removed from client " + row[0]);
        check(f.count(ServerPacket.LOC_ADD_CHANGE)>=leaves,"all swung leaves sent to client " + row[0]);
        check(directRoute(row[3],row[4],row[5],row[6]),"opened collision admits walking " + row[0]);
        f.run(14); objects.refresh(f.player); f.drain();
        closed(row);
        check(!directRoute(row[3],row[4],row[5],row[6]),"closed collision restored " + row[0]);
    }

    private static void run() throws Exception {
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("tutorialdoors",Native950TutorialIsland.START)) {
            Native950ObjectsView objects = new Native950ObjectsView(Thread.currentThread(), packet -> f.channel.write(packet));
            for (int[] row:DOORS) {
                WorldObject door=closed(row);
                f.move(row[3],row[4],0); phase(f,row[7]-1);
                f.objectClick(door,1,door.getId()); f.run(4);
                check(World.getObjectWithType(door,door.getType())==door,"early click keeps door closed " + row[0]);
                check(!directRoute(f.player.getX(),f.player.getY(),row[5],row[6])
                        && f.player.getNextWorldTile()==null,"early click cannot cross wall " + row[0]);
                check(Native950TutorialIsland.phase(f.player)==row[7]-1,"early click preserves lesson " + row[0]);
                cross(f,objects,row,false,false);
                cross(f,objects,row,true,false);
                if (row[0]==110897 || row[0]==110899) cross(f,objects,row,true,true);
            }
        }
    }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Tutorial Island doors " + checks + " checks: encrypted clicks, walking, swings, both gate leaves and reclosure");
    }
}
