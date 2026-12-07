package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950DynamicScene;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Death's office (#7) as the first consumer of the instancing capability.
 *
 * <p>Builds the office for a real session, checks the published palette against the office's own
 * chunks, checks that the room the character is standing in is the office - its landmarks, its
 * collision, Death himself - talks to Death through an encrypted NPC click, leaves through Death's
 * own "Leave." option with an encrypted interface response, and checks that the escrow ledger the
 * office exists to present is not touched by any of it and that the real world office is unchanged.
 *
 * <p><b>Round 5 (r5/officeexit) adds the trap the live player actually hit.</b> Every section below
 * {@code leaveThroughDeath} exists because a character could end the conversation any way other
 * than its last menu option and then had nothing wired to get them out of the room:
 * <ul>
 * <li>{@link #conversationIsRecoverable} - the client's own X closes the chatbox, and clicking Death
 *     again re-opens it. Each of those is a real encrypted 950 frame.</li>
 * <li>{@link #exitThroughDoorway} - an encrypted {@code Enter} on the office's own copy of the
 *     War's Retreat portal, the exact frame the live capture shows being refused three times,
 *     now walks the character to it and puts them back outside. This section FAILS at the round-5
 *     baseline {@code 0e1d522}.</li>
 * <li>{@link #safeWhileInside} - a checkpoint taken inside the office, read back off disk, records
 *     the tile outside; a logout releases the square; and a death inside the office is answered with
 *     the Lumbridge hub rather than with "stay where you are".</li>
 * </ul>
 * The round-3 claim that none of the office's doors was reachable is refuted by measurement; see
 * {@code Native950DeathsOffice.EXIT_IDS} and {@code tools/OfficeExitProbe.java}.
 *
 * <p>Reuses {@code Native950InstanceAcceptance}'s session fixture. Never authenticates, opens a
 * listener or writes an account file; its profile directory is a disposable temporary one.
 */
public final class Native950DeathsOfficeAcceptance {
    private static int checks;
    /** The authored roster size the instant before the office is built; the grave marker is in it. */
    private static int authoredBeforeOffice;

    /** Verified on this cache by the death stream's own acceptance; four ordinary rune stacks. */
    private static final int[] LOADOUT = {1127, 1079, 1163, 1185};

    private Native950DeathsOfficeAcceptance() { }

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950DeathsOfficeAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        // A disposable profile directory: the round-5 sections need a real save store so the
        // per-tick checkpoint taken INSIDE the office can be read back off disk. No account file
        // under players/ or data/playersaves/ is read or written.
        final Path profiles = Files.createTempDirectory("950-office-profiles-");
        final Native950SaveStore store = new Native950SaveStore(profiles);
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            require(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(), "Fresh isolated JVM required");
            Native950Bindings table = Native950Bindings.tryLoad();
            require(table != null, "Actual 950 UI bindings failed to load");

            Native950DeathsOffice.verifyCacheBindings();
            check("cache pins, every named office landmark and the \"" + Native950DeathsOffice.EXIT_OPTION
                    + "\" option on all three doorways still hold on this cache");

            try (Native950InstanceAcceptance.Fixture f = new Native950InstanceAcceptance.Fixture(table, store)) {
                noOfficeWithoutEscrow(f);
                f.assertHealthy();
                Native950Instances.Instance office = escrowThenRespawn(f, world);
                room(f, office);
                deathInside(f, office);
                realWorldUnchanged(office);
                leaveThroughDeath(f, office, authoredBeforeOffice);
                conversationIsRecoverable(f, reopen(f));
                exitThroughDoorway(f, reopen(f), Native950DeathsOffice.WARS_PORTAL_ID, 406, 677,
                        "War's Retreat portal", true);
                walkAwayThenTheOtherDoor(f, reopen(f));
                safeWhileInside(f, store);
            } finally {
                Native950Instances.releaseAll();
            }
            return null;
        }).get(240, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler recorded a failure");
        System.out.println("PASS: " + checks + " Death's office checks; the office is built from its own"
                + " map chunks, published as REBUILD_REGION, Death stands in it and is reachable, the"
                + " escrow ledger is untouched, the real office is untouched, and there are now FOUR"
                + " proven ways out: Death's \"Leave.\", the office's own War's Retreat portal and"
                + " Closure's Study door driven by encrypted Enter clicks, and a logout - with the"
                + " conversation re-openable after the X and after walking away.");
        System.out.println("Disposable office profile directory: " + profiles);
        System.out.println("LIMIT: the War's Retreat portal leaves the office and arrives at War's Retreat"
                + " (Native950WarsRetreat.arriveFromDeathsOffice). Closure's study and the River Noumenon"
                + " still leave the ROOM and return the character to the tile they respawned on, and say"
                + " so in chat. Death's door (92118) is measured unreachable inside the copied collision"
                + " (route=-1) and is wired anyway. The retail respawn choice (Death's Hourglass) has no"
                + " bound interface on this revision, and Death's seat tile is the free tile behind his"
                + " desk, which no source publishes. None of this changes what Death holds or charges."
                + " No live signed-in rendering check exists in this project.");
    }

    // ---------------------------------------------------------------- no escrow, no office

    private static void noOfficeWithoutEscrow(Native950InstanceAcceptance.Fixture f) {
        require(Native950DeathLedger.rows(f.player).isEmpty(), "The fixture character already owes Death");
        // ROUND 4 REGRESSION (this half FAILS before the fix). The retail first death is Death's own
        // tutorial - wiki "Death (mechanic)": "Death's realm is accessed when new players die for the
        // first time. Death will explain the death process, item losses, and gravestones." Before
        // round 4 the office opened only for a character who had already lost items, and the first
        // death keeps everything by policy, so the warning that makes later deaths costly could never
        // be heard: every death was a first death for ever. That is exactly what the live save of the
        // character who reported this showed - no escrow feature tag at all after eleven days.
        Native950DeathLedger.binding(f.player, true);
        require(!Native950DeathLedger.warned(f.player), "The fixture character has already met Death");
        require(Native950DeathPolicy.owesFirstDeathWarning(f.player), "A durable unwarned character is not owed the tutorial");
        Native950DeathsOffice.onRespawn(f.player);
        Native950Instances.Instance tutorial = Native950DeathsOffice.officeOf(f.player);
        require(tutorial != null, "A first death with nothing held did not deliver Death's tutorial");
        require(Native950DeathLedger.rows(f.player).isEmpty(), "The tutorial office invented an escrow row");
        // Walk back out the way the room offers before freeing the square, so the pending
        // setNextWorldTile points outside it rather than into a released region.
        require(Native950DeathsOffice.leaveIfInside(f.player), "Death's tutorial office had no way out");
        Native950Instances.release(tutorial);
        require(Native950Instances.of(f.player) == null, "The tutorial office was not released");
        check("a first death with nothing held still opens Death's office, which is the only way the"
                + " warning gate can ever be cleared");

        // Past the warning, the retail rule is the one this build already had: wiki, "the player will
        // either be placed at Death's office if there was wealth risked upon death or the nearest
        // respawn hub if no wealth was risked".
        Native950DeathLedger.acknowledge(f.player);
        require(Native950DeathLedger.warned(f.player), "Death's warning was not acknowledged");
        require(!Native950DeathPolicy.owesFirstDeathWarning(f.player), "An acknowledged character is still owed the tutorial");
        Native950DeathsOffice.onRespawn(f.player);
        require(Native950Instances.of(f.player) == null,
                "A character who lost nothing was still sent to Death's office");
        check("a respawn with nothing held by Death, past the warning, builds no office");
    }

    // ---------------------------------------------------------------- the real escrow sends them

    private static Native950Instances.Instance escrowThenRespawn(Native950InstanceAcceptance.Fixture f,
                                                                 Native950World world) {
        // The escrow only runs for a durable session outside the new-character free-death period,
        // and only after Death's warning has been acknowledged. These are the same three switches
        // Native950DeathLedgerAcceptance sets; none of them is an instancing concern.
        Native950DeathLedger.binding(f.player, true);
        f.player.setCreationDate(com.rs.utils.Utils.currentTimeMillis() - 100L * 60 * 60 * 1000);
        Native950DeathLedger.acknowledge(f.player);
        require(Native950DeathLedger.warned(f.player), "Death's warning was not acknowledged");
        // On top of the starter supplies the session commits: more carried stacks, more escrowed.
        for (int id : LOADOUT) f.player.getInventory().addItem(new Item(id, 1));
        for (int id : LOADOUT)
            require(f.player.getInventory().containsItem(id, 1), "Loadout item " + id + " did not reach the backpack");
        f.assertHealthy();
        String message = Native950DeathLedger.onDeath(f.player);
        List<Native950DeathLedger.Row> rows = Native950DeathLedger.rows(f.player);
        require(!rows.isEmpty(), "The real ledger escrowed nothing, so there is nothing to present: " + message);
        int held = rows.size();
        check("the unchanged ledger escrowed " + held + " stack" + (held == 1 ? "" : "s") + ": " + message);

        WorldTile respawn = new WorldTile(f.player);
        // The escrow itself places a gravestone marker through the same authored channel, so the
        // baseline for "the office leaked nothing" is taken here, not before the death.
        authoredBeforeOffice = world.authoredNpcCount();
        int framesBeforeArrival = f.output.size();
        Native950DeathsOffice.onRespawn(f.player);
        Native950Instances.Instance office = Native950DeathsOffice.officeOf(f.player);
        require(office != null, "A respawn with items held by Death built no office");
        require(office.returnTile().getX() == respawn.getX() && office.returnTile().getY() == respawn.getY()
                        && office.returnTile().getPlane() == respawn.getPlane(),
                "The office did not record the respawn tile as the way back");
        require(Native950DeathLedger.rows(f.player).size() == held,
                "Building the office changed what Death holds");
        require(world.authoredNpcCount() == authoredBeforeOffice + 1,
                "The office added " + (world.authoredNpcCount() - authoredBeforeOffice) + " authored NPCs, not just Death");
        f.tick(office);
        require(f.player.getRegionId() == office.regionId(), "The character did not arrive in the office");
        check("a respawn with items held sent the character into their own office at "
                + f.player.getX() + "," + f.player.getY() + ", with the ledger unchanged");
        // r5 verify: the arrival line is the FIRST thing the live steps tell the player to look for,
        // so it must be proven as a frame that actually left the server, not as a sendMessage call.
        require(chatSaid(f, framesBeforeArrival, "Death is expecting you"),
                "Arriving in the office emitted no MESSAGE_GAME greeting");
        require(chatSaid(f, framesBeforeArrival, "You can leave whenever you like"),
                "Arriving in the office emitted no MESSAGE_GAME line naming the way out");
        require(chatSaid(f, framesBeforeArrival, "portal to the west or the door to the east"),
                "The arrival line does not name the two doorways that are actually wired");
        check("arriving in the office emitted both chat lines as real MESSAGE_GAME frames, including"
                + " the one that names the west portal and the east door");
        return office;
    }

    // ---------------------------------------------------------------- it is the office

    private static void room(Native950InstanceAcceptance.Fixture f, Native950Instances.Instance office) {
        int index = f.findKind(0, ServerPacket.REBUILD_REGION);
        require(index >= 0, "The office published no dynamic scene");
        Native950DynamicScene.Decoded scene = Native950DynamicScene.decode(f.output.get(index).body);
        int mapped = 0;
        for (int plane = 0; plane <= 2; plane++) {
            for (int x = 0; x < Native950DeathsOffice.WIDTH_CHUNKS; x++) {
                for (int y = 0; y < Native950DeathsOffice.HEIGHT_CHUNKS; y++) {
                    int entry = scene.entry(plane, 1 + x, 1 + y);
                    require(entry != Native950DynamicScene.SKIP,
                            "The office palette skips plane " + plane + " chunk " + x + "," + y);
                    require(Native950DynamicScene.entryChunkX(entry) == Native950DeathsOffice.CHUNK_X + x
                                    && Native950DynamicScene.entryChunkY(entry) == Native950DeathsOffice.CHUNK_Y + y
                                    && Native950DynamicScene.entryPlane(entry) == plane
                                    && Native950DynamicScene.entryRotation(entry) == 0,
                            "The office palette points plane " + plane + " chunk " + x + "," + y + " somewhere else");
                    mapped++;
                }
            }
        }
        require(scene.entry(3, 1, 1) == Native950DynamicScene.SKIP, "Plane 3 was copied but the office has none");
        check("the published palette carries all " + mapped + " office chunks on their own three planes, unrotated");

        // Every landmark the class pins must be standing in the copy, at the copied tile.
        landmark(office, Native950DeathsOffice.DOOR_ID, "Death's door", 412, 684);
        landmark(office, Native950DeathsOffice.NOTE_ID, "Death's note", 414, 677);
        landmark(office, Native950DeathsOffice.BANK_CHEST_ID, "Bank chest", 415, 677);
        landmark(office, Native950DeathsOffice.WARS_PORTAL_ID, "War's Retreat", 406, 677);
        landmark(office, Native950DeathsOffice.CLOSURE_DOOR_ID, "Closure's Study", 422, 677);
        landmark(office, Native950DeathsOffice.COLLECTION_LOG_ID, "Boss collection log", 416, 680);
        check("all six pinned landmarks were copied into the instance at their copied tiles");

        // The room's collision is the office's, not an open field.
        int free = 0, blocked = 0;
        for (int x = 400; x <= 431; x++) {
            for (int y = 664; y <= 687; y++) {
                WorldTile inside = office.tileOf(new WorldTile(x, y, 0));
                require(inside != null, "Office tile " + x + "," + y + " has no copy");
                if (World.isFloorFree(0, inside.getX(), inside.getY())) free++; else blocked++;
            }
        }
        require(free > 0 && blocked > 0, "The copied office is either solid or empty: free=" + free + " blocked=" + blocked);
        check("the copied office floor carries " + blocked + " blocked and " + free + " walkable tiles");
        everyReachableTileHasADoor(office);
    }

    /**
     * There is no pocket of this room with no way out.
     *
     * <p>Measuring the two doorways from the entry tile alone would only prove that a character who
     * never moves can leave. This walks the whole copied floor: for every tile a character can
     * actually reach from where the office puts them, there must be a real walking route (not an
     * {@code lastIsAlternative} near-miss - the router refuses those) to one of the two doorways the
     * probe found reachable. Death himself moves, so he is deliberately not counted as the proof.
     */
    private static void everyReachableTileHasADoor(Native950Instances.Instance office) {
        WorldObject portal = copyOf(office, Native950DeathsOffice.WARS_PORTAL_ID, 406, 677);
        WorldObject study = copyOf(office, Native950DeathsOffice.CLOSURE_DOOR_ID, 422, 677);
        WorldTile entry = office.entryTile();
        int reachable = 0, stranded = 0;
        String example = null;
        for (int x = 400; x <= 431; x++) {
            for (int y = 664; y <= 687; y++) {
                WorldTile inside = office.tileOf(new WorldTile(x, y, 0));
                if (inside == null || !World.isFloorFree(0, inside.getX(), inside.getY())) continue;
                if (!routable(entry.getX(), entry.getY(),
                        new com.rs.game.route.strategy.FixedTileStrategy(inside.getX(), inside.getY()))) continue;
                reachable++;
                if (routable(inside.getX(), inside.getY(), new com.rs.game.route.strategy.ObjectStrategy(portal))
                        || routable(inside.getX(), inside.getY(), new com.rs.game.route.strategy.ObjectStrategy(study)))
                    continue;
                stranded++;
                if (example == null) example = inside.getX() + "," + inside.getY();
            }
        }
        require(reachable > 100, "Only " + reachable + " office tiles are reachable at all; the sweep proves nothing");
        require(stranded == 0, "There are " + stranded + " tiles a character can stand on in the office with"
                + " no walking route to either doorway, for example " + example);
        check("every one of the " + reachable + " tiles a character can reach from the office entrance has a"
                + " real walking route to a doorway - the room has no pocket with no way out");
    }

    private static boolean routable(int fromX, int fromY, com.rs.game.route.RouteStrategy strategy) {
        int count = com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER,
                fromX, fromY, 0, 1, strategy, false);
        return count >= 0 && !com.rs.game.route.RouteFinder.lastIsAlternative();
    }

    private static void landmark(Native950Instances.Instance office, int id, String name, int x, int y) {
        WorldTile inside = office.tileOf(new WorldTile(x, y, 0));
        require(inside != null, name + " is outside the copied rectangle");
        for (int slot = 0; slot < 4; slot++) {
            WorldObject placed = World.getObjectWithSlot(inside, slot);
            if (placed != null && placed.getId() == id) return;
        }
        require(false, name + " (" + id + ") was not copied to " + inside.getX() + "," + inside.getY());
    }

    // ---------------------------------------------------------------- Death is in it

    private static void deathInside(Native950InstanceAcceptance.Fixture f, Native950Instances.Instance office) {
        NPC death = Native950DeathsOffice.death(f.player);
        require(death != null, "Death is not in the office");
        require(death.getId() == Native950DeathsOffice.DEATH_NPC, "The office NPC is not Death");
        WorldTile seat = office.tileOf(new WorldTile(Native950DeathsOffice.DEATH_X, Native950DeathsOffice.DEATH_Y, 0));
        require(death.getX() == seat.getX() && death.getY() == seat.getY() && death.getPlane() == seat.getPlane(),
                "Death is not on his copied tile");
        require(Native950World.getInstance().isAuthoredNpc(death),
                "The office Death bypassed the authored-population roster");
        List<Integer> indexes = World.getRegion(office.regionId()).getNPCsIndexes();
        require(indexes != null && indexes.contains(Integer.valueOf(death.getIndex())),
                "Death is not registered in the office region");
        check("Death " + death.getId() + " stands in the office at " + death.getX() + "," + death.getY()
                + " through the authored-population channel");

        int route = com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER,
                f.player.getX(), f.player.getY(), f.player.getPlane(), 1,
                new com.rs.game.route.strategy.EntityStrategy(death), true);
        require(route > 0 && !com.rs.game.route.RouteFinder.lastIsAlternative(),
                "There is no exact walking route from the office entrance to Death");
        check("the character can walk from the office entrance to Death across the copied collision");

        // The ledger's own predicate must recognise the office Death, so the existing chatbox
        // opens here exactly as it does in the City of Um.
        require(Native950DeathLedger.handles(death, "Talk to"), "The ledger does not claim the office Death");
        long failures = f.session.snapshot().interactions.handlerFailures;
        f.npc(death, 1);
        boolean open = false;
        for (int i = 0; i < 20 && !open; i++) { f.tick(office); open = f.player.getDialogueManager().hasDialogue(); }
        require(f.session.snapshot().interactions.handlerFailures == failures,
                "The encrypted click on the office Death failed in the router");
        require(open, "The office Death did not open the ledger's own chatbox; the character ended at "
                + f.player.getX() + "," + f.player.getY());
        check("an encrypted option-1 click walked the character to the office Death and opened the ledger's"
                + " existing chatbox, unchanged");
    }

    // ---------------------------------------------------------------- the real office is untouched

    private static void realWorldUnchanged(Native950Instances.Instance office) {
        WorldObject realDoor = null;
        for (int slot = 0; slot < 4; slot++) {
            WorldObject placed = World.getObjectWithSlot(new WorldTile(412, 684, 0), slot);
            if (placed != null && placed.getId() == Native950DeathsOffice.DOOR_ID) realDoor = placed;
        }
        require(realDoor != null, "Building the office removed the real Death's door");
        Region real = World.getRegion(new WorldTile(412, 684, 0).getRegionId());
        List<Integer> npcs = real.getNPCsIndexes();
        require(npcs == null || npcs.isEmpty(), "Building the office put an NPC in the real world office");
        require(real.getRegionId() != office.regionId(), "The office instance took over the real square");
        check("the real map square 6,10 keeps its door and gains no NPC");
    }

    // ---------------------------------------------------------------- out through Death

    private static void leaveThroughDeath(Native950InstanceAcceptance.Fixture f,
                                          Native950Instances.Instance office, int authoredBefore) {
        int held = Native950DeathLedger.rows(f.player).size();
        WorldTile back = office.returnTile();
        // Death's own "Leave." option, the fifth entry of the menu his existing chatbox shows. It
        // is no longer the ONLY way out - see exitThroughDoorway - but it must keep working.
        require(f.player.getDialogueManager().hasDialogue(), "Death's menu is not open");
        f.response(1188, 8 + 5 * 4);
        int before = f.output.size();
        for (int i = 0; i < 30 && !office.released(); i++) f.tick(office);
        require(office.released(), "Death's \"Leave.\" did not leave the office; the character ended at "
                + f.player.getX() + "," + f.player.getY());
        require(Native950Instances.of(f.player) == null, "The character still owns an office");
        require(f.player.getRegionId() == back.getRegionId(),
                "Leaving did not return the character to the tile they respawned on");
        require(f.findKind(before, ServerPacket.REBUILD_NORMAL) >= 0,
                "Leaving the office published no static scene for the real region");
        require(Native950World.getInstance().authoredNpcCount() == authoredBefore,
                "Death outlived the office in the authored roster");
        require(!World.getRegions().containsKey(Integer.valueOf(office.regionId()))
                        || !(World.getRegions().get(Integer.valueOf(office.regionId())) instanceof com.rs.game.Native950InstanceRegion),
                "The office square is still an instance region");
        require(Native950DeathLedger.rows(f.player).size() == held,
                "Leaving the office changed what Death holds");
        check("Death's own \"Leave.\" returned the character to " + f.player.getX() + "," + f.player.getY()
                + ", released the office and Death with it, and left the ledger at " + held
                + " stack" + (held == 1 ? "" : "s"));
        f.assertHealthy();
    }

    // ---------------------------------------------------------------- r5: the trap

    /**
     * Opens a fresh office for a character who already owes Death, exactly as a later death does,
     * and waits until they are standing in it.
     */
    private static Native950Instances.Instance reopen(Native950InstanceAcceptance.Fixture f) {
        require(Native950Instances.of(f.player) == null, "A previous section left an office owned");
        require(!Native950DeathLedger.rows(f.player).isEmpty(),
                "Reopening the office needs the escrow rows the earlier sections left held");
        Native950DeathsOffice.onRespawn(f.player);
        Native950Instances.Instance office = Native950DeathsOffice.officeOf(f.player);
        require(office != null, "A later death did not reopen Death's office");
        for (int i = 0; i < 8 && f.player.getRegionId() != office.regionId(); i++) f.tick(office);
        require(f.player.getRegionId() == office.regionId(),
                "The character did not arrive in the reopened office; they are at "
                        + f.player.getX() + "," + f.player.getY());
        return office;
    }

    /**
     * The reported trap, half one: a conversation ended any way other than its last menu option.
     *
     * <p>The live player clicked Death once and then wandered; one step away from Death is enough,
     * because {@code Native950Interactions} runs
     * {@code if (dialogues.isOpen() && !dialogueNpcAvailable()) cancelDialogue()} every tick and
     * {@code dialogueNpcAvailable()} demands an exact route. Here the harder case is driven: the
     * client's own X, which arrives as a {@code CloseModalAction} (opcode 5, empty body) and runs
     * the same {@code cancelDialogue}. The character must still be in the room afterwards - the
     * office is NOT released by closing a chatbox - and clicking Death again must give the menu
     * back, including its "Leave.".
     */
    private static void conversationIsRecoverable(Native950InstanceAcceptance.Fixture f,
                                                  Native950Instances.Instance office) {
        NPC death = Native950DeathsOffice.death(f.player);
        require(death != null, "The reopened office has no Death in it");
        talkTo(f, office, death, "Death would not open his chatbox in the reopened office");

        closeModal(f);
        for (int i = 0; i < 3; i++) f.tick(office);
        require(!f.player.getDialogueManager().hasDialogue(), "The client's X did not close Death's chatbox");
        require(Native950DeathsOffice.officeOf(f.player) == office && !office.released(),
                "Closing the chatbox released the office, which would teleport the character mid-conversation");
        require(f.player.getRegionId() == office.regionId(),
                "Closing the chatbox moved the character out of the room by itself");
        check("the client's own X (CloseModalAction) closes Death's chatbox and leaves the character"
                + " standing in the office - this is the state the live player was stuck in");

        talkTo(f, office, death, "Death refused to talk again after the conversation was closed;"
                + " that is the trap the player reported");
        check("clicking Death again re-opens the same menu, so closing the conversation is recoverable");

        // And the recovered menu's own exit still works.
        WorldTile back = office.returnTile();
        f.response(1188, 8 + 5 * 4);
        for (int i = 0; i < 30 && !office.released(); i++) f.tick(office);
        require(office.released() && Native950Instances.of(f.player) == null,
                "\"Leave.\" in the re-opened menu did not leave the office");
        require(f.player.getRegionId() == back.getRegionId(), "The recovered exit did not return the character");
        check("\"Leave.\" in the RE-OPENED menu still returns the character to " + f.player.getX()
                + "," + f.player.getY());
        f.assertHealthy();
    }

    /**
     * The reported trap, half two: the exit the room already renders.
     *
     * <p><b>This section fails at the round-5 baseline {@code 0e1d522}.</b> The live capture of
     * 22 September shows the reporting player's client sending
     * {@code Object action id=92113 option=1 tile=78,85} three times and the server answering
     * "That object action is not available yet" - the refusal
     * {@code Native950Interactions.skillOption} emits when nothing claims the object, which is
     * raised before any route is computed. The same encrypted frame is driven here.
     *
     * <p>Note what is proven, in order: the router claims the click, walks the character (the probe
     * measures a two-step exact route from the entry tile), re-checks reach, runs the handler, the
     * instance is released by the ordinary sweep, and the client is sent a static
     * {@code REBUILD_NORMAL} for the real region it arrives in.
     */
    private static void exitThroughDoorway(Native950InstanceAcceptance.Fixture f,
                                           Native950Instances.Instance office, int id,
                                           int sourceX, int sourceY, String label, boolean scope) {
        WorldObject portal = copyOf(office, id, sourceX, sourceY);
        require(Native950DeathsOffice.acceptsExit(f.player, portal, 1),
                "The office's own " + label + " is not claimed as a way out");
        if (scope) {
            require(!Native950DeathsOffice.acceptsExit(f.player, portal, 2),
                    "A doorway option other than Enter was claimed");
            WorldObject authored = null;
            for (int slot = 0; slot < 4 && authored == null; slot++) {
                WorldObject placed = World.getObjectWithSlot(new WorldTile(sourceX, sourceY, 0), slot);
                if (placed != null && placed.getId() == id) authored = placed;
            }
            require(authored != null, "The authored " + label + " is missing from the real map square");
            require(!Native950DeathsOffice.acceptsExit(f.player, authored, 1),
                    "The AUTHORED " + label + " on map square 6,10 was claimed as this character's office exit");
            check("the exit predicate claims only option 1 on the character's own copy of the " + label
                    + ", never the authored one at " + sourceX + "," + sourceY);
        }

        int held = Native950DeathLedger.rows(f.player).size();
        WorldTile back = office.returnTile();
        long failures = f.session.snapshot().interactions.handlerFailures;
        long rejections = f.session.snapshot().interactions.rejectedActions;
        int before = f.output.size();
        f.object(portal, 1);
        for (int i = 0; i < 40 && !office.released(); i++) f.tick(office);
        require(f.session.snapshot().interactions.handlerFailures == failures,
                "The encrypted Enter on the office portal failed inside the router");
        require(f.session.snapshot().interactions.rejectedActions == rejections,
                "The encrypted Enter on the office " + label + " was rejected; the character is at "
                        + f.player.getX() + "," + f.player.getY());
        require(office.released(), "Enter on the office's own " + label + " did not leave the office;"
                + " the character ended at " + f.player.getX() + "," + f.player.getY());
        require(Native950Instances.of(f.player) == null, "The character still owns an office after using the portal");
        require(chatSaid(f, before, "You leave Death's office"),
                "The " + label + " moved the character with no MESSAGE_GAME saying they left");
        if (id == Native950DeathsOffice.WARS_PORTAL_ID) {
            require(Native950WarsRetreat.inRetreat(f.player)
                            || (f.player.getX() == 3105 && f.player.getY() == 3308),
                    "War's Retreat portal did not arrive at the retreat or Draynor fallback: "
                            + f.player.getX() + "," + f.player.getY());
            require(!chatSaid(f, before, "is not built in this world yet"),
                    "War's Retreat portal still claimed the destination was unbuilt");
        } else {
            require(f.player.getRegionId() == back.getRegionId(),
                    "The portal did not return the character to the tile they respawned on");
            require(f.findKind(before, ServerPacket.REBUILD_NORMAL) >= 0,
                    "Leaving through the portal published no static scene for the real region");
            require(chatSaid(f, before, "is not built in this world yet"),
                    "The " + label + " did not tell the player its destination is unbuilt");
        }
        require(Native950DeathLedger.rows(f.player).size() == held,
                "Leaving through the portal changed what Death holds");
        require(!World.getRegions().containsKey(Integer.valueOf(office.regionId()))
                        || !(World.getRegions().get(Integer.valueOf(office.regionId()))
                                instanceof com.rs.game.Native950InstanceRegion),
                "The office square is still an instance region after the portal exit");
        check("an encrypted Enter on the office's own " + label + " walked the character to it and"
                + " left them at " + f.player.getX() + "," + f.player.getY()
                + " with the ledger still holding " + held + " stack" + (held == 1 ? "" : "s"));
        f.assertHealthy();
    }

    /**
     * The exact shape of the live report: the player opens the conversation, walks away, and the
     * chatbox closes itself.
     *
     * <p>{@code Native950Interactions} runs
     * {@code if (dialogues.isOpen() && !dialogueNpcAvailable()) cancelDialogue()} on every tick, and
     * {@code dialogueNpcAvailable()} demands {@code RouteFinder... == 0} to the NPC, so one step out
     * of reach ends the conversation - and with it, before round 5, the only wired way out.
     *
     * <p>The character then leaves through the OTHER reachable doorway, Closure's Study, so the
     * second door is proven as well as the first.
     */
    private static void walkAwayThenTheOtherDoor(Native950InstanceAcceptance.Fixture f,
                                                 Native950Instances.Instance office) {
        NPC death = Native950DeathsOffice.death(f.player);
        require(death != null, "The reopened office has no Death in it");
        talkTo(f, office, death, "Death would not open his chatbox before the walk-away test");
        // Walk back to the entry tile the way the router walks a player's own map click: a real
        // route, queued as walk steps. Death's footprint is larger than one tile, so one step is
        // not enough to leave reach - the earlier draft of this section stopped at 88,88 and the
        // chatbox correctly stayed open.
        WorldTile entry = office.entryTile();
        int count = com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER,
                f.player.getX(), f.player.getY(), f.player.getPlane(), f.player.getSize(),
                new com.rs.game.route.strategy.FixedTileStrategy(entry.getX(), entry.getY()), false);
        require(count > 0, "No route from Death back to the office entrance");
        int[] pathX = com.rs.game.route.RouteFinder.getLastPathBufferX();
        int[] pathY = com.rs.game.route.RouteFinder.getLastPathBufferY();
        f.player.resetWalkSteps();
        for (int step = count - 1; step >= 0; step--) f.player.addWalkSteps(pathX[step], pathY[step], 128, true);
        for (int i = 0; i < 30 && f.player.getDialogueManager().hasDialogue(); i++) f.tick(office);
        require(!f.player.getDialogueManager().hasDialogue(),
                "Walking away from Death did not close his chatbox; the character is at "
                        + f.player.getX() + "," + f.player.getY());
        require(Native950DeathsOffice.officeOf(f.player) == office && !office.released(),
                "Walking away from Death released the office by itself");
        require(f.player.getRegionId() == office.regionId(), "Walking away moved the character out of the room");
        check("walking away from Death closes his chatbox and leaves the character in the room at "
                + f.player.getX() + "," + f.player.getY() + " - the live player's exact state - and"
                + " the way out no longer depends on that chatbox");
        exitThroughDoorway(f, office, Native950DeathsOffice.CLOSURE_DOOR_ID, 422, 677,
                "Closure's Study door", false);
    }

    /**
     * Leaving by force: a checkpoint, a logout and a death, all taken while the character is inside.
     *
     * <p>The checkpoint half mirrors {@code Native950InstanceAcceptance.persistence} for this room
     * specifically, because an unclean shutdown is the same class of trap: the login path
     * ({@code Native950World.attachOnWorld}) refuses a saved position whose map square has no group
     * in cache index 5, and an instance square is exactly such a square by construction.
     */
    private static void safeWhileInside(Native950InstanceAcceptance.Fixture f, Native950SaveStore store)
            throws Exception {
        Native950Instances.Instance office = reopen(f);
        WorldTile back = office.returnTile();

        // 1. Dying inside the office is answered with the hub, not with "stay where you are".
        WorldTile hub = Native950Death.respawnTile(f.player, null);
        require(hub != null && hub.getX() == Native950Death.RESPAWN.getX()
                        && hub.getY() == Native950Death.RESPAWN.getY(),
                "A death inside Death's office still leaves the character standing in it");
        check("a death inside the office resolves to the Lumbridge hub " + hub.getX() + "," + hub.getY()
                + ", so the square is swept and the character is outside");

        // 2. The checkpoint an unclean shutdown would leave behind.
        long checkpoints = f.session.snapshot().checkpoints;
        f.player.setHitpoints(Math.max(1, f.player.getHitpoints() - 1)); // dirty VITALS so the store re-encodes
        f.tick(office);
        require(f.player.getRegionId() == office.regionId(), "The character left the office during the checkpoint test");
        require(f.session.snapshot().checkpoints > checkpoints, "No checkpoint was written inside the office");
        Native950Save saved = store.load(f.player.getUsername());
        require(saved != null, "The office session wrote no profile to read back");
        require(new WorldTile(saved.x(), saved.y(), saved.plane()).getRegionId() != office.regionId(),
                "A checkpoint taken inside the office saved the office square itself: "
                        + saved.x() + "," + saved.y() + "," + saved.plane());
        require(saved.x() == back.getX() && saved.y() == back.getY() && saved.plane() == back.getPlane(),
                "The checkpoint did not record the tile the character is put back on: "
                        + saved.x() + "," + saved.y() + "," + saved.plane());
        check("a checkpoint taken while the character stood in the office wrote " + saved.x() + ","
                + saved.y() + "," + saved.plane() + " - outside it - so a crash, a kill or the world"
                + " stopping cannot strand them in a square that will not exist again");

        // 3. A logout releases the square and puts the character back outside.
        Native950Instances.onLogout(f.player);
        require(Native950Instances.of(f.player) == null, "A logout left the office registered");
        require(office.released(), "A logout did not release the office");
        require(f.player.getX() == back.getX() && f.player.getY() == back.getY()
                        && f.player.getPlane() == back.getPlane(),
                "A logout left the character standing on the freed square");
        require(Native950DeathsOffice.death(f.player) == null, "Death outlived the office after a logout");
        check("logging out inside the office frees the square and leaves the character at "
                + f.player.getX() + "," + f.player.getY() + " - a guaranteed, command-free way out");
        f.assertHealthy();
    }

    // ---------------------------------------------------------------- r5 helpers

    /** An encrypted NPC option-1 click, ticked until the chatbox is open. */
    private static void talkTo(Native950InstanceAcceptance.Fixture f, Native950Instances.Instance office,
                               NPC death, String failure) {
        long failures = f.session.snapshot().interactions.handlerFailures;
        f.npc(death, 1);
        boolean open = false;
        for (int i = 0; i < 25 && !open; i++) { f.tick(office); open = f.player.getDialogueManager().hasDialogue(); }
        require(f.session.snapshot().interactions.handlerFailures == failures,
                "The encrypted click on the office Death failed in the router");
        require(open, failure + "; the character ended at " + f.player.getX() + "," + f.player.getY());
    }

    /**
     * The client's X: {@code CloseModalAction}, opcode 5 with an empty body
     * ({@code Native950Actions.decode}).
     */
    private static void closeModal(Native950InstanceAcceptance.Fixture f) {
        ByteBuf bytes = Unpooled.buffer(1);
        bytes.writeByte((5 + f.inputCipher.getAsInt()) & 255);
        f.send(bytes);
    }

    /** This character's own copy of a landmark, by the source tile it was copied from. */
    private static WorldObject copyOf(Native950Instances.Instance office, int id, int sourceX, int sourceY) {
        WorldTile inside = office.tileOf(new WorldTile(sourceX, sourceY, 0));
        require(inside != null, "Landmark " + id + " is outside the copied rectangle");
        for (int slot = 0; slot < 4; slot++) {
            WorldObject placed = World.getObjectWithSlot(inside, slot);
            if (placed != null && placed.getId() == id) return placed;
        }
        throw new AssertionError("Landmark " + id + " was not copied to " + inside.getX() + "," + inside.getY());
    }

    /**
     * r5 verify: whether a real {@code MESSAGE_GAME} frame carrying this text left the server after
     * frame {@code from}. The body is the packet the client will read, so this proves the chat line
     * was emitted rather than merely that {@code Player.sendMessage} was called.
     */
    private static boolean chatSaid(Native950InstanceAcceptance.Fixture f, int from, String text) {
        for (int i = Math.max(0, from); i < f.output.size(); i++) {
            Native950InstanceAcceptance.Frame frame = f.output.get(i);
            if (frame.kind == ServerPacket.MESSAGE_GAME
                    && new String(frame.body, StandardCharsets.ISO_8859_1).contains(text)) return true;
        }
        return false;
    }

    private static void check(String what) { checks++; System.out.println("PASS: " + what); }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
