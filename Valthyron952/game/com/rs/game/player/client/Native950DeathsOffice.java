package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/**
 * Death's office (#7) as a real instanced room, the first consumer of the derived
 * {@code REBUILD_REGION} packet.
 *
 * <p>The office is a real place on this cache's world map - map square 6,10, chunks
 * (50,83)..(53,85), tiles 400..431 x 664..687 - carrying every landmark the RS3 wiki's
 * "Death's office" article names: Death's door, the War's Retreat portal, Closure's Study, the
 * bank chest, the boss collection log and Muncher's dog basket. The wiki's own infobox map point
 * for the article is {@code x=414 y=674} with {@code mapID=-1}, i.e. "this is a dynamic region",
 * and 414,674 lands inside that rectangle. Located by
 * {@code tools/instancing/ObjectPlacementScan.java}, which scans every map square in cache index 5
 * for those object ids; mapped by {@code tools/instancing/DeathsOfficeProbe.java}.
 *
 * <p><b>This replaces the presentation, not the ownership rules.</b> Nothing here touches
 * {@link Native950DeathLedger} or the escrow it owns: the same ledger, the same fees, the same
 * rows, the same Death NPC and the same chatbox conversation. What changes is that the
 * conversation now happens with a Death who is standing in his office, in a private copy of it,
 * instead of with the authored Death in the City of Um.
 *
 * <h2>Local approximations, stated</h2>
 * <ul>
 * <li><b>Where Death stands.</b> Retail seats him at his desk; no source publishes the tile. He is
 *     placed on the free tile immediately behind the desk block, and the placement is asserted
 *     against the built instance rather than assumed.</li>
 * <li><b>The way out.</b> In retail the office is left through the respawn choice (Death's
 *     Hourglass), whose interface is not bound on this revision. The War's Retreat portal
 *     ({@link #WARS_PORTAL_ID}) leaves the office and arrives at War's Retreat via
 *     {@link Native950WarsRetreat#arriveFromDeathsOffice}. Closure's study and Death's door still
 *     leave the <b>room</b> and return the character to the tile they respawned on, and say so -
 *     see {@link #useExit}. Round 5 corrected the round-3 claim that no doorway was reachable; see
 *     {@link #EXIT_IDS}.</li>
 * <li><b>Planes.</b> Only the three planes the office occupies are copied; the office's own
 *     ceiling decorations live on planes 1 and 2 and are copied to the same planes.</li>
 * </ul>
 */
public final class Native950DeathsOffice {

    /** The office rectangle in world chunks, found by the object scan. */
    public static final int CHUNK_X = 50, CHUNK_Y = 83, WIDTH_CHUNKS = 4, HEIGHT_CHUNKS = 3;

    /** The wiki infobox's own map point for the article, and a free tile in the built room. */
    public static final int ENTRY_X = 414, ENTRY_Y = 674;

    /** The free tile immediately behind the desk block; see the class note. */
    public static final int DEATH_X = 414, DEATH_Y = 681;

    /** Death's door. Reachable from nowhere inside the copy (measured), but still wired. */
    public static final int DOOR_ID = 92118;

    /** Landmarks asserted by name and placement so a cache change cannot silently move the room. */
    public static final int NOTE_ID = 92112, BANK_CHEST_ID = 83634, WARS_PORTAL_ID = 92113,
            CLOSURE_DOOR_ID = 119121, COLLECTION_LOG_ID = 109558;

    /**
     * The office's three doorways, and the way out of the room.
     *
     * <p><b>Round 5 correction.</b> Round 3 asserted, and the acceptance repeated in prose, that
     * "none of the office's doors is reachable from inside the copied collision". That was never
     * measured and it is false for two of the three. {@code tools/OfficeExitProbe.java} builds the
     * office and runs the router's own {@code RouteFinder}/{@code ObjectStrategy} from the entry
     * tile:
     *
     * <pre>
     * War's Retreat    92113  at 78,85  opts=[Enter]  route=2   a real route, not an alternative
     * Closure's Study 119121  at 94,85  opts=[Enter]  route=2   a real route, not an alternative
     * Death's door     92118  at 84,92  opts=[Enter]  route=-1  no route (a 4x1 loc beyond the north wall)
     * </pre>
     *
     * ({@code WalkRouteFinder} returns the number of WAYPOINTS, not tiles: -1 is "no route at all",
     * 0 is "already in reach", and the office acceptance's real click walks eight tiles over those
     * two waypoints. {@code lastIsAlternative()} was false, which is what the router requires.)
     *
     * The live capture of 22 September agrees from the other side: the reporting player walked to
     * the portal and their client sent {@code Object action id=92113 option=1 tile=78,85} three
     * times, and the server answered "That object action is not available yet" each time - the
     * refusal {@code Native950Interactions.skillOption} emits when NOTHING claims the object, which
     * happens before any route is computed. The room was never sealed; the click was simply
     * unanswered. {@link #acceptsExit} answers it.
     *
     * <p>Death's door stays in the set even though it cannot be walked to today: it costs nothing,
     * and if a later change to the copied collision ever opens it, it must behave like the others
     * rather than silently do nothing.
     */
    public static final int[] EXIT_IDS = { WARS_PORTAL_ID, CLOSURE_DOOR_ID, DOOR_ID };

    /** The option the three doorways carry on this cache; asserted by {@link #verifyCacheBindings}. */
    public static final String EXIT_OPTION = "Enter";

    /**
     * Harold Death Esquire as he sits in his office: NPC 8867 (r6 vitals). Its 950 definition carries
     * {@code Talk to | Get task | Rewards | Reclaim items | Death event} - the wiki's "right-clicking
     * 'Reclaim items' on Death at Death's Office" (Items Kept on Death) - and the RS3 wiki "Death"
     * infobox lists 8867 for the office. Rounds 3-5 spawned 30288, the City of Um Death, whose only
     * option is {@code Talk to}, so the player's menu never offered Reclaim items. 30288 stays the
     * ledger's Um Death ({@link Native950DeathLedger#DEATH_NPC}); both are pinned in
     * {@code death-950.properties}.
     */
    public static final int DEATH_NPC = 8867;
    /** The office Death's option 4, asserted by name in {@link #verifyCacheBindings}. */
    public static final int RECLAIM_OPTION = 4;
    public static final String RECLAIM_ITEMS = "Reclaim items";

    public static final String TEMPLATE = "deaths-office";

    private static final String PINS = "/native950/instancing-950.properties";
    private static volatile Object verifiedStore;

    private Native950DeathsOffice() { }

    // ------------------------------------------------------------------ cache bindings

    /**
     * Re-hashes every cache definition this room depends on and re-checks that the office is still
     * where the scan found it. Called from {@code Native950CachePreflight} and before every build.
     */
    public static synchronized void verifyCacheBindings() {
        if (verifiedStore != null && verifiedStore == Cache.STORE) return;
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("Read-only 950 cache required");
        try {
            Properties pins = new Properties();
            InputStream in = Native950DeathsOffice.class.getResourceAsStream(PINS);
            if (in == null) throw new IllegalStateException("Missing " + PINS);
            try { pins.load(in); } finally { in.close(); }
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (String key : pins.stringPropertyNames()) {
                if (key.startsWith("object.")) {
                    int id = Integer.parseInt(key.substring("object.".length()));
                    byte[] raw = Cache.STORE.getIndexes()[16].getFile(id >>> 8, id & 255);
                    if (raw == null || !pins.getProperty(key).equals(hex(digest.digest(raw))))
                        throw new IllegalStateException("Death's office object definition changed: " + id);
                } else if (key.startsWith("npc.")) {
                    int id = Integer.parseInt(key.substring("npc.".length()));
                    byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
                    if (raw == null || !pins.getProperty(key).equals(hex(digest.digest(raw))))
                        throw new IllegalStateException("Death's office NPC definition changed: " + id);
                }
            }
            expectObject(DOOR_ID, "Death's door", 412, 684);
            expectObject(NOTE_ID, "Death's note", 414, 677);
            expectObject(BANK_CHEST_ID, "Bank chest", 415, 677);
            expectObject(WARS_PORTAL_ID, "War's Retreat", 406, 677);
            expectObject(CLOSURE_DOOR_ID, "Closure's Study", 422, 677);
            expectObject(COLLECTION_LOG_ID, "Boss collection log", 416, 680);
            // The way out is option 1 by NAME on the doorway's own definition, so a cache that
            // renamed or reordered it must fail here rather than leave a player in a sealed room.
            for (int exit : EXIT_IDS) expectExitOption(exit);
            NPCDefinitions death = NPCDefinitions.getNPCDefinitions(DEATH_NPC);
            if (death == null || !"Death".equals(death.getName()))
                throw new IllegalStateException("NPC " + DEATH_NPC + " is not Death on this cache");
            verifyOfficeDeath();
            if (!World.isFloorFree(0, ENTRY_X, ENTRY_Y))
                throw new IllegalStateException("The office entry tile is blocked on this cache");
            if (!World.isFloorFree(0, DEATH_X, DEATH_Y))
                throw new IllegalStateException("Death's tile in the office is blocked on this cache");
            verifiedStore = Cache.STORE;
        } catch (RuntimeException failure) {
            throw failure;
        } catch (Exception failure) {
            throw new IllegalStateException("Death's office cache verification failed", failure);
        }
    }

    /** Asserts the named landmark is still placed on that exact tile of the source map. */
    private static void expectObject(int id, String name, int x, int y) {
        ObjectDefinitions definitions = ObjectDefinitions.getObjectDefinitions(id);
        if (definitions == null || !name.equals(definitions.name))
            throw new IllegalStateException("Object " + id + " is not " + name + " on this cache");
        World.getRegion(new WorldTile(x, y, 0).getRegionId(), true);
        for (int slot = 0; slot < 4; slot++) {
            WorldObject placed = World.getObjectWithSlot(new WorldTile(x, y, 0), slot);
            if (placed != null && placed.getId() == id) return;
        }
        throw new IllegalStateException(name + " (" + id + ") is no longer placed at " + x + "," + y
                + "; Death's office has moved on this cache");
    }

    /**
     * r6 vitals: the office Death's own identity - pinned in {@code death-950.properties} (SHA-256 of
     * the raw index-18 file) and read strictly from the 950 definition: "Death", size 3, option 1
     * "Talk to", option 4 "Reclaim items".
     */
    private static void verifyOfficeDeath() throws Exception {
        Properties pins = new Properties();
        InputStream in = Native950DeathsOffice.class.getResourceAsStream("/native950/death-950.properties");
        if (in == null) throw new IllegalStateException("Missing /native950/death-950.properties");
        try { pins.load(in); } finally { in.close(); }
        byte[] raw = Cache.STORE.getIndexes()[18].getFile(DEATH_NPC >>> 7, DEATH_NPC & 127);
        String pin = pins.getProperty("npc." + DEATH_NPC);
        if (raw == null || pin == null || !pin.equals(hex(MessageDigest.getInstance("SHA-256").digest(raw))))
            throw new IllegalStateException("The office Death " + DEATH_NPC + " is not pinned or has changed");
        NPCDefinitions d = NPCDefinitions.decodeStrict947(DEATH_NPC, raw, null);
        String[] options = d.menuOptions == null ? new String[5] : d.menuOptions;
        if (!"Death".equals(d.name) || d.size != 3 || options.length < 5 || !"Talk to".equals(options[0])
                || !RECLAIM_ITEMS.equals(options[RECLAIM_OPTION - 1]))
            throw new IllegalStateException("950 NPC " + DEATH_NPC + " no longer matches the office Death contract: "
                    + d.name + " " + java.util.Arrays.toString(options));
    }

    /** Asserts a doorway still carries {@link #EXIT_OPTION} as its first menu option. */
    private static void expectExitOption(int id) {
        ObjectDefinitions definitions = ObjectDefinitions.getObjectDefinitions(id);
        if (definitions == null || definitions.options == null || definitions.options.length < 1
                || !EXIT_OPTION.equalsIgnoreCase(definitions.options[0]))
            throw new IllegalStateException("Office doorway " + id + " no longer offers \"" + EXIT_OPTION
                    + "\" as option 1 on this cache; the room would have no wired way out");
    }

    // ------------------------------------------------------------------ the room

    /** The instance layout: the office's three occupied planes, unrotated. */
    public static Native950Instances.Template template() {
        // Rotation 0 on purpose: a loc bigger than one tile moves its anchor under rotation by the
        // 910 translate rule, which this project cannot check against the 950 client, and the
        // office is full of multi-tile furniture.
        return new Native950Instances.Template(TEMPLATE, new WorldTile(ENTRY_X, ENTRY_Y, 0),
                new Native950Instances.Copy(CHUNK_X, CHUNK_Y, WIDTH_CHUNKS, HEIGHT_CHUNKS, 0, 1, 1, 0, 0),
                new Native950Instances.Copy(CHUNK_X, CHUNK_Y, WIDTH_CHUNKS, HEIGHT_CHUNKS, 1, 1, 1, 1, 0),
                new Native950Instances.Copy(CHUNK_X, CHUNK_Y, WIDTH_CHUNKS, HEIGHT_CHUNKS, 2, 1, 1, 2, 0));
    }

    /**
     * Builds one character their own copy of the office, puts Death in it and walks them in.
     *
     * @return the instance, so a caller (or a test) can inspect it
     */
    public static Native950Instances.Instance send(Player player) {
        verifyCacheBindings();
        Native950Instances.Instance instance = Native950Instances.enter(player, template());
        try {
            WorldTile seat = instance.tileOf(new WorldTile(DEATH_X, DEATH_Y, 0));
            if (seat == null) throw new IllegalStateException("Death's tile is outside the copied office");
            if (!World.isFloorFree(seat.getPlane(), seat.getX(), seat.getY()))
                throw new IllegalStateException("Death's tile is blocked in the built office");
            NPC death = instance.spawn(DEATH_NPC, new WorldTile(DEATH_X, DEATH_Y, 0));
            if (death == null) throw new IllegalStateException("Death could not be placed in the office");
            player.sendMessage("Death is expecting you.");
            // The reported trap was not that there was no exit - it was that nothing said there was
            // one, and the one the room renders was unanswered. Both halves are fixed; say so on
            // arrival, every time, before the player has to go looking.
            player.sendMessage("You can leave whenever you like: step through the portal to the west or the"
                    + " door to the east, or talk to Death and choose \"Leave.\".");
        } catch (RuntimeException failure) {
            Native950Instances.release(instance);
            throw failure;
        }
        return instance;
    }

    /** The instance this character is standing in, when it is their office. */
    public static Native950Instances.Instance officeOf(Player player) {
        Native950Instances.Instance instance = Native950Instances.of(player);
        return instance != null && TEMPLATE.equals(instance.template().name) ? instance : null;
    }

    /** Death inside this character's office, or null. */
    public static NPC death(Player player) {
        Native950Instances.Instance instance = officeOf(player);
        if (instance == null) return null;
        for (NPC npc : instance.npcs()) if (npc != null && npc.getId() == DEATH_NPC) return npc;
        return null;
    }

    // ------------------------------------------------------------------ the way out

    /**
     * Leaves the office when the character is in one. Called from Death's own "Leave." option and
     * from {@link #useExit}, and safe to call for a character who owns no office.
     *
     * <p>{@code Native950Instances.leave} only starts the walk back: it sets the return tile as the
     * next world tile, and the square itself is freed by {@code Native950Instances.sweep} on the
     * tick the owner actually arrives outside. Both sides of that are already proven by
     * {@code Native950InstanceAcceptance}.
     *
     * @return true when an office was left
     */
    public static boolean leaveIfInside(Player player) {
        if (officeOf(player) == null) return false;
        Native950Instances.leave(player);
        player.sendMessage("You leave Death's office.");
        return true;
    }

    /**
     * Whether this click is a character letting themselves out of their OWN copy of the office.
     *
     * <p>Fail-closed on every axis that matters: the character must own a live office, the clicked
     * loc must be one of the three pinned doorways, it must be the copy standing in that instance's
     * own square (never the authored one on map square 6,10, which stays exactly as it was), and
     * the option must still be the cache's own {@link #EXIT_OPTION} on that definition. A pure
     * predicate, because {@code Native950Interactions} asks it twice - once to claim the click, and
     * again after the walk - and the answer must not change in between.
     */
    public static boolean acceptsExit(Player player, WorldObject object, int option) {
        if (player == null || object == null || option != 1) return false;
        Native950Instances.Instance office = officeOf(player);
        if (office == null || office.released()) return false;
        if (object.getRegionId() != office.regionId()) return false;
        boolean doorway = false;
        for (int exit : EXIT_IDS) if (object.getId() == exit) doorway = true;
        if (!doorway) return false;
        ObjectDefinitions definitions = object.getDefinitions();
        return definitions != null && definitions.options != null && definitions.options.length >= 1
                && EXIT_OPTION.equalsIgnoreCase(definitions.options[0]);
    }

    /**
     * Whether this click is the office's own Boss collection log. The log exists only in the copied
     * office and is answered by opening the native boss browser (Adventures > Beasts); it never
     * starts an encounter or touches escrow. Claimed and executed the same way as the doorways:
     * once to take the click, and again after the walk.
     */
    public static boolean acceptsCollectionLog(Player player, WorldObject object, int option) {
        if (player == null || object == null || option != 1 || object.getId() != COLLECTION_LOG_ID) return false;
        Native950Instances.Instance office = officeOf(player);
        return office != null && !office.released() && object.getRegionId() == office.regionId();
    }

    /**
     * Uses one of the office's doorways. The router has already walked the character to it and
     * re-checked reach, so this only has to leave the room and send them on.
     *
     * <p>War's Retreat ({@link #WARS_PORTAL_ID}) leaves the office then
     * {@link Native950WarsRetreat#arriveFromDeathsOffice}. Closure's study and Death's door still
     * return the character to the tile they respawned on and name their unbuilt destinations.
     * Nothing here reads or writes an escrow row.
     *
     * @return a refusal message, or null when the character is on their way out
     */
    public static String useExit(Player player, WorldObject object) {
        if (!acceptsExit(player, object, 1)) return "That way out is not yours to use";
        int id = object.getId();
        if (!leaveIfInside(player)) return "You are not in Death's office";
        if (id == WARS_PORTAL_ID) {
            Native950WarsRetreat.arriveFromDeathsOffice(player);
            return null;
        }
        String beyond = id == CLOSURE_DOOR_ID ? "Closure's study" : "the River Noumenon";
        player.sendMessage(beyond + " is not built in this world yet, so you arrive back where you woke up.");
        return null;
    }

    // ------------------------------------------------------------------ the death hook

    /**
     * Called once per native death, a tick after the character has landed on their respawn tile
     * ({@code Native950Death.respawned}, reached from both lethal paths).
     *
     * <p><b>Who sees the office.</b> The wiki settles the two cases this build had guessed at.
     * RS3 wiki "Death (mechanic)": "Once dead, the player will either be placed at Death's office
     * if there was wealth risked upon death or the nearest respawn hub if no wealth was risked" -
     * so opening only when Death holds something IS retail, and the earlier comment here calling
     * that "NOT retail behaviour" was wrong. The same article also says "Death's realm is accessed
     * when new players die for the first time. Death will explain the death process, item losses,
     * and gravestones", which the rows test alone could never satisfy: the first death keeps every
     * item by policy, so it holds nothing, so the office stayed shut, so the warning that gate is
     * waiting on could never be heard and every later death was a first death too. Round 4 adds
     * that second door - {@link Native950DeathPolicy#owesFirstDeathWarning}.
     *
     * <p>Fails soft. If the office cannot be built - no free map square, a cache change - the
     * character simply stays where they respawned and Death keeps their items on the same terms,
     * because the escrow was already committed before this runs.
     */
    public static void onRespawn(Player player) {
        if (player == null || !player.isNative950() || !Cache.isFlatReadOnly()) return;
        if (Native950Instances.of(player) != null) return;
        // r6 vitals: WHETHER this death earned the office is decided once, by Native950Death.owesOffice
        // (this death's own escrow, or the first-death tutorial), and the only production caller is
        // Native950Death.respawned, which runs only when it did. This guard just refuses a room with
        // nothing to say: no held rows and no tutorial owed.
        try {
            if (Native950DeathLedger.rows(player).isEmpty() && !Native950DeathPolicy.owesFirstDeathWarning(player)) return;
        } catch (RuntimeException unreadable) {
            return;
        }
        try {
            send(player);
        } catch (RuntimeException unavailable) {
            System.out.println("[Valthyron952] Death's office unavailable for " + player.getUsername()
                    + "; the character stays where they respawned: " + unavailable.getMessage());
        }
    }

    private static String hex(byte[] value) {
        StringBuilder text = new StringBuilder(value.length * 2);
        for (byte b : value) text.append(Character.forDigit((b >> 4) & 15, 16)).append(Character.forDigit(b & 15, 16));
        return text.toString();
    }
}
