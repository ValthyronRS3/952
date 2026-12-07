package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Actual-cache acceptance for generic object navigation: which objects the handler claims, which it
 * must refuse, and that a door swing and a plane change actually reach the wire. Uses a disposable
 * player on an embedded channel; never authenticates, opens a listener or writes an account file.
 */
public final class Native950ObjectNavigationAcceptance {
    private static int frames, checks;

    /** A real map-placed door: Lumbridge castle, wall slot, type 0. Verified present in this cache. */
    private static final int DOOR_ID = 12348, DOOR_X = 3207, DOOR_Y = 3217;

    /**
     * A real map-placed DOUBLE gate in the same region: the Lumbridge castle large doors. Two
     * leaves, different object ids, the same definition name and rotation, one tile apart - which
     * is exactly the shape {@code ObjectHandler.handleGate} matches on. Ten such pairs were found
     * by scanning 3180-3320 x 3180-3320 of this cache; this is the pair inside the region the
     * fixture player already loads.
     */
    private static final int GATE_ID = 12349, GATE_X = 3213, GATE_Y = 3221;
    private static final int GATE_PARTNER_ID = 12350, GATE_PARTNER_Y = 3222;

    /** Type-10 wilderness Gate leaf (deep wild fence). Scenery placement, not a wall. */
    private static final int WILD_SCENERY_GATE_ID = 65386, WILD_SCENERY_GATE_X = 2974, WILD_SCENERY_GATE_Y = 3904;

    public static void main(String[] args) throws Exception {
        require(args.length == 1,"Usage: Native950ObjectNavigationAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            require(World.getPlayers().isEmpty(),"Fresh isolated JVM required");
            predicates();
            try (Fixture f = new Fixture()) {
                doorSwing(f); gateSwing(f); churchDoors(f); wildernessSceneryGate(f); planeChange(f); bounds(f);
            }
            return null;
        }).get(120,TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0,"Scheduler recorded a failure");
        System.out.println("PASS: " + checks + " navigation checks, " + frames
                + " parsed encrypted 950 frames; door swing published, BOTH gate leaves swung,"
                + " Lumbridge church doors open to opposite sides and close again,"
                + " wilderness type-10 Gate swung, plane change issued, chest/scenery false positives refused.");
        System.out.println("LIMIT: Enter/Exit transitions and the curated 910 landmark destinations are"
                + " not claimed by this handler; client rendering remains a manual check.");
    }

    /** Pure predicate checks against real cache definitions: no world state involved. */
    private static void predicates() {
        require(Native950ObjectNavigation.verifySequence(),"Ladder climb sequence 828 failed its cache pin");
        check("climb sequence pinned");

        // A door is a wall placement. The same "Open" on a scenery placement is a chest or a
        // cupboard and must NOT be swung open like a door - this is the false-positive guard that
        // keeps the generic handler from stealing clicks belonging to other content.
        int doorId = firstWithOption("Open","Door");
        require(doorId != -1,"No object named Door carrying Open found in this cache");
        require(Native950ObjectNavigation.accepts(new WorldObject(doorId,0,0,DOOR_X,DOOR_Y,0),optionIndex(doorId,"Open")),
                "A wall-placed door was not claimed");
        check("wall-placed door claimed");
        require(!Native950ObjectNavigation.accepts(new WorldObject(doorId,10,0,DOOR_X,DOOR_Y,0),optionIndex(doorId,"Open")),
                "A scenery placement was swung like a door");
        check("scenery placement refused");

        int chestId = firstWithOption("Open","Chest");
        if (chestId != -1) {
            require(!Native950ObjectNavigation.accepts(new WorldObject(chestId,10,0,DOOR_X,DOOR_Y,0),optionIndex(chestId,"Open")),
                    "A chest was claimed as a door");
            check("chest Open refused");
        }

        // Wilderness (and other) type-10 Gate leaves still Open through handleDoor/handleGate.
        // Agility course gates 65365/65367 stay owned by Native950Agility (claimed earlier in skillOption).
        int sceneryGateId = firstWithOption("Open","Gate");
        require(sceneryGateId != -1,"No object named Gate carrying Open found in this cache");
        require(Native950ObjectNavigation.accepts(new WorldObject(sceneryGateId,10,0,DOOR_X,DOOR_Y,0),optionIndex(sceneryGateId,"Open")),
                "A type-10 Gate was not claimed");
        check("type-10 Gate claimed");

        // Option-name mapping, including the spaced spellings the cache uses on some objects.
        require(Native950ObjectNavigation.climbKind("Climb-up") == Native950ObjectNavigation.Kind.UP
                && Native950ObjectNavigation.climbKind("Climb up") == Native950ObjectNavigation.Kind.UP
                && Native950ObjectNavigation.climbKind("Ascend") == Native950ObjectNavigation.Kind.UP,"Up spellings");
        require(Native950ObjectNavigation.climbKind("Climb-down") == Native950ObjectNavigation.Kind.DOWN
                && Native950ObjectNavigation.climbKind("Climb down") == Native950ObjectNavigation.Kind.DOWN
                && Native950ObjectNavigation.climbKind("Descend") == Native950ObjectNavigation.Kind.DOWN,"Down spellings");
        require(Native950ObjectNavigation.climbKind("Climb") == Native950ObjectNavigation.Kind.AMBIGUOUS_CLIMB,"Bare Climb");
        require(Native950ObjectNavigation.climbKind("Mine") == Native950ObjectNavigation.Kind.NONE
                && Native950ObjectNavigation.climbKind("Chop down") == Native950ObjectNavigation.Kind.NONE
                && Native950ObjectNavigation.climbKind("Enter") == Native950ObjectNavigation.Kind.NONE,"Non-navigation options");
        check("option spellings mapped, Enter left unclaimed");

        // Null and out-of-range safety: a malformed click must not throw out of the predicate.
        require(!Native950ObjectNavigation.accepts(null,1),"Null object accepted");
        require(!Native950ObjectNavigation.accepts(new WorldObject(doorId,0,0,DOOR_X,DOOR_Y,0),0),"Option 0 accepted");
        require(!Native950ObjectNavigation.accepts(new WorldObject(doorId,0,0,DOOR_X,DOOR_Y,0),9),"Option 9 accepted");
        check("malformed clicks refused");
    }

    /**
     * The door swing must remove the closed door and publish the opened one on the wire.
     *
     * <p>This uses a REAL map-placed door rather than a spawned one on purpose:
     * {@code ObjectHandler.handleDoor} refuses {@code World.isSpawnedObject}, because a spawned
     * object is already a mutation of the map. A spawned stand-in therefore proves nothing about
     * the path a player actually takes.
     */
    private static void doorSwing(Fixture f) {
        WorldTile tile = new WorldTile(DOOR_X,DOOR_Y,0);
        WorldObject door = World.getObjectWithSlot(tile,Region.OBJECT_SLOT_WALL);
        require(door != null,"No wall object at the pinned Lumbridge door tile " + DOOR_X + "," + DOOR_Y);
        require(door.getId() == DOOR_ID,"Door identity changed: expected " + DOOR_ID + ", found " + door.getId());
        require("Door".equalsIgnoreCase(door.getDefinitions().name),
                "Door name changed: " + door.getDefinitions().name);
        require(door.getType() == 0,"Pinned door is no longer a wall placement");
        require(!World.isSpawnedObject(door),"Pinned door is a spawned object, not a map original");
        require(Native950ObjectNavigation.accepts(door,1),"The real map door was not claimed");
        check("real map door " + DOOR_ID + " at " + DOOR_X + "," + DOOR_Y + " claimed");

        f.drain(); f.packets.clear();
        String refusal = Native950ObjectNavigation.use(f.player,door,1);
        require(refusal == null,"Door refused: " + refusal);
        // Object mutations reach a session through its own view's ledger, not straight off World.
        f.objects.refresh(f.player);
        f.drain();
        require(World.getObjectWithSlot(tile,Region.OBJECT_SLOT_WALL) != door,
                "The closed door is still in its original slot after opening");
        require(f.count(ServerPacket.LOC_DEL) >= 1,"Door removal not published (LOC_DEL)");
        require(f.count(ServerPacket.LOC_ADD_CHANGE) >= 1,"Opened door not published (LOC_ADD_CHANGE)");
        check("door swing published LOC_DEL + LOC_ADD_CHANGE");
    }

    /**
     * A gate is TWO leaves and BOTH must swing.
     *
     * <p>This is the regression this check exists for: every door option used to go to
     * {@code handleDoor}, which swings only the leaf that was clicked. On a double gate that left
     * the partner standing in the gap, so the gate looked half-open and the passage stayed blocked.
     * The first version of this acceptance drove a single door only, which is why it passed.
     */
    private static void gateSwing(Fixture f) {
        WorldTile tile = new WorldTile(GATE_X,GATE_Y,0), partnerTile = new WorldTile(GATE_X,GATE_PARTNER_Y,0);
        WorldObject gate = World.getObjectWithSlot(tile,Region.OBJECT_SLOT_WALL);
        WorldObject partner = World.getObjectWithSlot(partnerTile,Region.OBJECT_SLOT_WALL);
        require(gate != null && partner != null,"No wall objects at the pinned gate tiles");
        require(gate.getId() == GATE_ID && partner.getId() == GATE_PARTNER_ID,
                "Gate identity changed: found " + gate.getId() + " and " + partner.getId());
        require(gate.getDefinitions().name.equalsIgnoreCase(partner.getDefinitions().name),
                "The two leaves no longer share a name, which is what handleGate matches on");
        require(gate.getRotation() == partner.getRotation() && gate.getType() == partner.getType(),
                "The two leaves no longer share a rotation and type");
        require(!World.isSpawnedObject(gate) && !World.isSpawnedObject(partner),
                "A pinned gate leaf is a spawned object, not a map original");
        require(Native950ObjectNavigation.isGate(gate),"The gate is not recognised as a gate");
        // Definition-level, not map-level: doorSwing has already opened the pinned door, so its
        // original wall slot is empty by now.
        require(!Native950ObjectNavigation.isGate(new WorldObject(DOOR_ID,0,0,DOOR_X,DOOR_Y,0)),
                "A single door was recognised as a gate");
        require(!Native950ObjectNavigation.isGate(null),"A null object was recognised as a gate");
        check("real map gate " + GATE_ID + "/" + GATE_PARTNER_ID + " at " + GATE_X + "," + GATE_Y + " is a pair");

        int option = optionIndex(GATE_ID,"Open");
        require(Native950ObjectNavigation.accepts(gate,option),"The real map gate was not claimed");
        f.drain(); f.packets.clear();
        String refusal = Native950ObjectNavigation.use(f.player,gate,option);
        require(refusal == null,"Gate refused: " + refusal);
        f.objects.refresh(f.player);
        f.drain();
        require(World.getObjectWithSlot(tile,Region.OBJECT_SLOT_WALL) != gate,
                "The clicked gate leaf is still in its original slot");
        require(World.getObjectWithSlot(partnerTile,Region.OBJECT_SLOT_WALL) != partner,
                "The PARTNER leaf never swung - the gate opened only half way");
        require(f.count(ServerPacket.LOC_DEL) >= 2,"Both leaves were not removed on the wire (LOC_DEL)");
        require(f.count(ServerPacket.LOC_ADD_CHANGE) >= 2,"Both opened leaves were not published (LOC_ADD_CHANGE)");
        check("both gate leaves swung and published 2x LOC_DEL + 2x LOC_ADD_CHANGE");
    }

    /**
     * Wilderness type-10 Gate leaves (65386 and 64833) used to answer Open with "That object action
     * is not available yet" because only wall placements were claimed. A real map leaf must swing.
     */
    private static void wildernessSceneryGate(Fixture f) {
        WorldTile tile = new WorldTile(WILD_SCENERY_GATE_X, WILD_SCENERY_GATE_Y, 0);
        World.getRegion(tile.getRegionId(), true);
        // Stand next to the leaf so the object view is in the player's loaded map (Lumbridge is not).
        f.player.setLocation(new WorldTile(WILD_SCENERY_GATE_X, WILD_SCENERY_GATE_Y - 1, 0));
        World.updateEntityRegion(f.player);
        f.player.loadMapRegions();
        f.player.setClientHasLoadedMapRegion();
        WorldObject gate = World.getObjectWithType(tile, 10);
        require(gate != null && gate.getId() == WILD_SCENERY_GATE_ID,
                "No type-10 wilderness Gate at " + WILD_SCENERY_GATE_X + "," + WILD_SCENERY_GATE_Y);
        require(gate.getType() == 10 && Native950ObjectNavigation.isGate(gate),
                "Pinned wilderness Gate is no longer a type-10 Gate");
        require(!World.isSpawnedObject(gate), "Pinned wilderness Gate is a spawned object");
        int option = optionIndex(WILD_SCENERY_GATE_ID, "Open");
        require(Native950ObjectNavigation.accepts(gate, option), "Wilderness type-10 Gate was not claimed");
        f.objects.refresh(f.player);
        f.drain(); f.packets.clear();
        String refusal = Native950ObjectNavigation.use(f.player, gate, option);
        require(refusal == null, "Wilderness type-10 Gate refused: " + refusal);
        f.objects.refresh(f.player);
        f.drain();
        require(World.getObjectWithType(tile, 10) != gate,
                "The wilderness Gate is still in its original scenery slot after opening");
        require(f.count(ServerPacket.LOC_DEL) >= 1, "Wilderness Gate removal not published (LOC_DEL)");
        require(f.count(ServerPacket.LOC_ADD_CHANGE) >= 1, "Opened wilderness Gate not published (LOC_ADD_CHANGE)");
        check("wilderness type-10 Gate " + WILD_SCENERY_GATE_ID + " swung");
    }

    /**
     * Lumbridge church doors 37002 (3239,3209) and 36999 (3239,3210). Both rotation 2, both named
     * "Church door". They must swing to opposite rotations, one each side of the opening, and a
     * click on an open leaf must put both closed leaves back. A single door stays a single door.
     */
    private static void churchDoors(Fixture f) {
        World.getRegion(new WorldTile(3239, 3209, 0).getRegionId(), true);
        WorldTile southTile = new WorldTile(3239, 3209, 0), northTile = new WorldTile(3239, 3210, 0);
        WorldObject south = World.getObjectWithSlot(southTile, Region.OBJECT_SLOT_WALL);
        WorldObject north = World.getObjectWithSlot(northTile, Region.OBJECT_SLOT_WALL);
        require(south != null && north != null && south.getId() == 37002 && north.getId() == 36999,
                "Lumbridge church doors are not the pair at 3239,3209 and 3239,3210");
        require(Native950ObjectNavigation.isChurchDoor(south) && Native950ObjectNavigation.isChurchDoor(north),
                "The church pair is no longer named Church door");
        require(!Native950ObjectNavigation.isGate(south), "A church door was classified as a gate");
        require(south.getRotation() == 2 && north.getRotation() == 2, "The church doors no longer share rotation 2");
        f.drain(); f.packets.clear();
        String opened = Native950ObjectNavigation.use(f.player, south, 1);
        require(opened == null, "Church door refused to open: " + opened);
        f.objects.refresh(f.player);
        f.drain();
        require(World.getObjectWithSlot(southTile, Region.OBJECT_SLOT_WALL) != south,
                "The south church leaf stayed shut");
        require(World.getObjectWithSlot(northTile, Region.OBJECT_SLOT_WALL) != north,
                "The north church leaf stayed shut in the middle of the opening");
        WorldObject openSouth = World.getObjectWithType(new WorldTile(3240, 3209, 0), 0);
        WorldObject openNorth = World.getObjectWithType(new WorldTile(3240, 3210, 0), 0);
        require(openSouth != null && openNorth != null, "The church doors did not swing onto the tiles beside the opening");
        require(openSouth.getRotation() == 3 && openNorth.getRotation() == 1,
                "The church doors did not open to opposite sides; rotations "
                        + openSouth.getRotation() + " and " + openNorth.getRotation());
        require(f.count(ServerPacket.LOC_DEL) >= 2 && f.count(ServerPacket.LOC_ADD_CHANGE) >= 2,
                "Both church leaves were not published");
        check("church doors opened to opposite sides");

        f.packets.clear();
        String closed = Native950ObjectNavigation.use(f.player, openSouth, 1);
        require(closed == null, "Open church door refused to close: " + closed);
        f.objects.refresh(f.player);
        f.drain();
        WorldObject shutSouth = World.getObjectWithSlot(southTile, Region.OBJECT_SLOT_WALL);
        WorldObject shutNorth = World.getObjectWithSlot(northTile, Region.OBJECT_SLOT_WALL);
        require(shutSouth != null && shutSouth.getId() == 37002 && shutSouth.getRotation() == 2,
                "The south church leaf did not close");
        require(shutNorth != null && shutNorth.getId() == 36999 && shutNorth.getRotation() == 2,
                "The north church leaf did not close");
        require(World.getObjectWithType(new WorldTile(3240, 3209, 0), 0) == null
                        && World.getObjectWithType(new WorldTile(3240, 3210, 0), 0) == null,
                "An open church leaf was left standing after close");
        check("church doors closed behind the click");
    }

    /** Climbing issues a plane change through the same primitive Agility already uses. */
    private static void planeChange(Fixture f) {
        int stairsId = firstWithOption("Climb-up","Stairs");
        require(stairsId != -1,"No object named Stairs carrying Climb-up found in this cache");
        int option = optionIndex(stairsId,"Climb-up");
        WorldObject stairs = new WorldObject(stairsId,10,0,f.player.getX()+1,f.player.getY(),0);

        f.player.setNextWorldTile(null);
        String refusal = Native950ObjectNavigation.use(f.player,stairs,option);
        require(refusal == null,"Climb-up refused: " + refusal);
        WorldTile pending = f.player.getNextWorldTile();
        require(pending != null,"Climb-up issued no movement");
        require(pending.getPlane() == 1,"Climb-up did not target plane 1, got " + pending.getPlane());
        require(pending.getX() == f.player.getX() && pending.getY() == f.player.getY(),
                "Climb-up moved the player off their tile");
        check("Climb-up issues a same-tile plane+1 move");
        f.player.setNextWorldTile(null); f.player.unlock();
    }

    /** Plane floor and ceiling are refused rather than dropping the player out of the world. */
    private static void bounds(Fixture f) {
        int downId = firstWithOption("Climb-down","Stairs");
        require(downId != -1,"No object named Stairs carrying Climb-down found in this cache");
        WorldObject down = new WorldObject(downId,10,0,f.player.getX()+1,f.player.getY(),0);
        require(f.player.getPlane() == 0,"Fixture player is not on plane 0");
        String refusal = Native950ObjectNavigation.use(f.player,down,optionIndex(downId,"Climb-down"));
        require(refusal != null,"Climb-down from plane 0 was allowed");
        require(f.player.getNextWorldTile() == null,"Refused climb still issued a movement");
        check("Climb-down from plane 0 refused: " + refusal);

        // Bare Climb choices use the encrypted router in Native950WorldNavigationAcceptance.
    }

    /** First object id carrying this exact option, optionally restricted to a definition name. */
    private static int firstWithOption(String option, String name) {
        for (int id = 0; id < 150000; id++) {
            ObjectDefinitions d;
            try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { continue; }
            if (d == null || d.options == null) continue;
            if (name != null && !name.equalsIgnoreCase(d.name)) continue;
            for (String o : d.options) if (option.equalsIgnoreCase(o)) return id;
        }
        return -1;
    }

    private static int optionIndex(int id, String option) {
        String[] options = ObjectDefinitions.getObjectDefinitions(id).options;
        for (int i = 0; i < options.length; i++) if (option.equalsIgnoreCase(options[i])) return i + 1;
        throw new IllegalStateException("Option " + option + " absent from " + id);
    }

    private static void check(String what) { checks++; System.out.println("PASS: " + what); }

    private static final class Fixture implements AutoCloseable {
        final Native950Isaac cipher = new Native950Isaac(new int[]{59,55,50,52});
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(new int[]{9,5,0,2}),
                new Native950Isaac(new int[]{59,55,50,52}),Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Native950ObjectsView objects = new Native950ObjectsView(Thread.currentThread(),packet -> channel.write(packet));
        final List<ServerPacket> packets = new ArrayList<ServerPacket>();
        final List<WorldObject> created = new ArrayList<WorldObject>();
        final Player player;
        Fixture() {
            player = Player.createNative950("navigation-probe",new WorldTile(DOOR_X,DOOR_Y - 1,0),channel);
            player.setActive(true); player.setRunning(true);
            World.addNative950Player(player,1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            require(World.isFloorFree(0,player.getX(),player.getY()),"Probe tile is not clear");
            objects.refresh(player); drain(); packets.clear();
        }
        int count(ServerPacket kind) { int count=0; for(ServerPacket packet:packets) if(packet==kind) count++; return count; }
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message=channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf,"Transport did not encode bytes"); ByteBuf bytes=(ByteBuf)message;
                while(bytes.isReadable()) {
                    int opcode=(bytes.readUnsignedByte()-cipher.getAsInt())&255;
                    if(opcode>=128) opcode=((opcode-128)<<8)|((bytes.readUnsignedByte()-cipher.getAsInt())&255);
                    ServerPacket kind=null; for(ServerPacket row:ServerPacket.values()) if(row.opcode()==opcode){kind=row;break;}
                    require(kind!=null,"Unknown encrypted opcode "+opcode);
                    int size=kind.size(); if(size==-1)size=bytes.readUnsignedByte();else if(size==-2)size=bytes.readUnsignedShort();
                    require(size>=0 && size<=bytes.readableBytes(),"Truncated native frame "+kind);
                    bytes.skipBytes(size); packets.add(kind); frames++;
                }
            } finally {ReferenceCountUtil.release(message);}
            channel.checkException(); require(channel.isActive()&&transport.terminalFailure()==null,"Transport failed");
        }
        public void close() {
            for(WorldObject object:created) World.removeObject(object);
            World.removeNative950Player(player); channel.finishAndReleaseAll();
        }
    }

    private static void require(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
}
