package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketDispatcher;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Packets.Packet;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.channel.Channel;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * quests100 protocol pass: the presentation primitives a quest may use on the 950 client, and only
 * those that were derived from the 950 client itself. Full evidence (addresses, field walks, the 919
 * and 910 cross-checks) is in {@code reports/quests100-protocol.md}; the quest-author summary is
 * {@code notes/QUEST-PRESENTATION-950.md}. Everything else a quest wants to show (camera shake, fades,
 * NPC force movement, minimap flags, speech-stop, interface models other than the item box) is NOT
 * verified and must be narrated instead.
 *
 * <p>Each primitive has a pure packet builder (byte-level acceptance:
 * {@code Native950QuestPresentationAcceptance}) and a player-facing call that writes to the player's
 * own native channel. The world-facing calls ({@link #tileGraphic(WorldTile, int)},
 * {@link #locAnim(WorldObject, int)}) send one copy per native player whose loaded scene holds the tile.
 *
 * <p>Nothing here is reachable from the 910 senders: {@code Native950PacketDispatcher}'s NO-OP and
 * STRICT tiers are unchanged. A quest calls this class directly.
 */
public final class Native950QuestPresentation {
    // ------------------------------------------------------------------ item box (chatbox item dialogue)
    /** Server-invoked client script {@code (obj, zoom)}: if_setobject(obj, 0, 1189:7) then if_setmodelzoom(zoom, 1189:7). */
    public static final int ITEM_BOX_SCRIPT = 3449;
    /** The 1189:7 model component is 64 wide in the cache (the zoom rule in {@link #defaultItemZoom}). */
    static final int ITEM_BOX_MODEL_WIDTH = 64;

    // ------------------------------------------------------------------ hint arrows
    /** Parser 0x1400fa0a0 keeps eight arrows ({@code b0 >> 5}); quests use this one unless they need more. */
    public static final int QUEST_HINT_SLOT = 0;
    public static final int HINT_NPC = 1, HINT_PLAYER = 10;
    /** Tile arrow positions: the parser adds these fine offsets (x, y) to the tile corner. */
    public static final int HINT_CENTRE = 2, HINT_WEST = 3, HINT_EAST = 4, HINT_SOUTH = 5, HINT_NORTH = 6;
    /**
     * The entity arrow's u16 at b4..b5 is stored into the arrow record (+0x14) and not otherwise derived;
     * the legacy 910 encoder of this same 14-byte packet wrote 2500 ("how often the arrow flashes").
     */
    public static final int LEGACY_ENTITY_ARROW_INTERVAL = 2500;
    /** Legacy tile arrows wrote -1 (0xFFFF) into b8..b9 ("distance to start showing on minimap, -1 infinite"). */
    public static final int LEGACY_TILE_ARROW_RANGE = 0xffff;

    // ------------------------------------------------------------------ sounds
    /** The legacy 910 defaults for the same fields: one play, no delay, full volume, rate 256. */
    public static final int DEFAULT_LOOPS = 1, DEFAULT_VOLUME = 255, DEFAULT_RATE = 256;

    // ------------------------------------------------------------------ camera
    /**
     * Camera speed pair, in the slots the 950 camera functions take them: {@code speed} then
     * {@code acceleration}. The client itself passes 100 in the acceleration slot when it re-aims the
     * other half of the camera instantly (0x14011aba6, 0x14011ad5f), which is the RS2 convention
     * "acceleration &gt;= 100 jumps".
     */
    public static final int CAMERA_JUMP = 100;

    private static final String PINS = "/native950/quest-presentation-950.properties";
    private static final String JINGLES = "/native950/quest-jingles-950.tsv";
    /** index/group/file pins plus jingle.&lt;archive&gt; and sound.&lt;archive&gt; pins; see the probe. */
    static final int PIN_COUNT = 155;
    private static final Map<PinGroup, Object> verifiedStores = new EnumMap<PinGroup, Object>(PinGroup.class);
    private static Properties pinTable;
    private static Map<Integer, String> jingleNames = Collections.emptyMap();
    private static Map<String, Integer> tracksByName = Collections.emptyMap();

    private Native950QuestPresentation() { }

    // =================================================================== cache bindings

    /**
     * The pins split by what draws on them, so a cache change can only break the primitive that
     * actually reads the changed file: a re-encoded jingle archive must not take the item box down.
     */
    enum PinGroup {
        /** Interface 1189 (all 21 components) and script 3449: {@link Native950Dialogues#item}. */
        ITEM_BOX(22),
        /** The 127 quest jingle archives and the music name/archive enums 1345/1351 (17.5.65/17.5.71):
         *  jingle(), jingles(), jingleName(), trackId() and unlockMusic(). */
        AUDIO(129),
        /** The acceptance's samples (sound 2986, item 952, loc 692, sequence 479): only verifyCacheBindings(). */
        SAMPLES(4);

        final int size;
        PinGroup(int size) { this.size = size; }

        static PinGroup of(String key) {
            if (key.startsWith("3.1189.") || key.equals("12.3449.0")) return ITEM_BOX;
            if (key.startsWith("jingle.") || key.equals("17.5.65") || key.equals("17.5.71")) return AUDIO;
            if (key.startsWith("sound.") || key.startsWith("19.") || key.startsWith("16.") || key.startsWith("20.")) return SAMPLES;
            return null;
        }
    }

    /** The item box's own pins (interface 1189, script 3449) - all {@link Native950Dialogues#item} needs. */
    public static void verifyItemBoxBindings() { verify(PinGroup.ITEM_BOX); }

    /** The jingle archives and music enums behind {@link #jingle}, {@link #trackId} and {@link #unlockMusic}. */
    public static void verifyAudioBindings() { verify(PinGroup.AUDIO); }

    /**
     * Re-hashes every cache file this class and its acceptance depend on: interface 1189 (all 21
     * components), script 3449, the music name/archive enums 1345/1351, every quest jingle archive and
     * the acceptance's samples. Runtime callers verify only their own {@link PinGroup}.
     */
    public static synchronized void verifyCacheBindings() {
        for (PinGroup group : PinGroup.values()) verify(group);
    }

    /** True once {@code group} was verified against the current store (acceptance: what item() did NOT hash). */
    static synchronized boolean verified(PinGroup group) {
        return Cache.STORE != null && verifiedStores.get(group) == Cache.STORE;
    }

    private static synchronized void verify(PinGroup group) {
        if (verified(group)) return;
        if (!Cache.isFlatReadOnly()) throw new IllegalStateException("Quest presentation requires the current 950 cache");
        Properties pins = pins();
        for (String key : keys(pins, group)) {
            byte[] raw = raw(key);
            if (raw == null) throw new IllegalStateException("Missing quest presentation asset " + key);
            NativeCacheVerification.requireBinding("Quest presentation", key, pins.getProperty(key), sha(raw));
        }
        if (group == PinGroup.AUDIO) loadAudioTables(pins);
        verifiedStores.put(group, Cache.STORE);
    }

    /** A copy of the pin table; every key belongs to exactly one {@link PinGroup} of the declared size. */
    static synchronized Properties pins() {
        if (pinTable == null) {
            Properties pins = new Properties();
            try (InputStream in = Native950QuestPresentation.class.getResourceAsStream(PINS)) {
                if (in == null) throw new IllegalStateException("Missing quest-presentation-950 pins");
                pins.load(in);
            } catch (java.io.IOException e) { throw new IllegalStateException("Unreadable quest-presentation-950 pins", e); }
            if (pins.size() != PIN_COUNT) throw new IllegalStateException("Incomplete quest-presentation-950 pins: " + pins.size());
            Map<PinGroup, Integer> sizes = new EnumMap<PinGroup, Integer>(PinGroup.class);
            for (String key : pins.stringPropertyNames()) {
                PinGroup group = PinGroup.of(key);
                if (group == null) throw new IllegalStateException("Quest presentation pin " + key + " belongs to no group");
                Integer n = sizes.get(group);
                sizes.put(group, n == null ? 1 : n + 1);
            }
            for (PinGroup group : PinGroup.values())
                if (sizes.get(group) == null || sizes.get(group) != group.size)
                    throw new IllegalStateException("Quest presentation pin group " + group + " has " + sizes.get(group) + " pins, not " + group.size);
            pinTable = pins;
        }
        Properties copy = new Properties();
        copy.putAll(pinTable);
        return copy;
    }

    static List<String> keys(Properties pins, PinGroup group) {
        List<String> out = new ArrayList<String>();
        for (String key : pins.stringPropertyNames()) if (PinGroup.of(key) == group) out.add(key);
        Collections.sort(out);
        return out;
    }

    /** Keys of {@code group} whose cache bytes are missing or no longer hash to {@code pins} (pure; no state). */
    static List<String> mismatches(Properties pins, PinGroup group) {
        List<String> out = new ArrayList<String>();
        for (String key : keys(pins, group)) {
            byte[] raw = raw(key);
            if (raw == null || !sha(raw).equals(pins.getProperty(key))) out.add(key);
        }
        return out;
    }

    private static void loadAudioTables(Properties pins) {
        Map<Integer, String> jingles = new LinkedHashMap<Integer, String>();
        try (InputStream in = Native950QuestPresentation.class.getResourceAsStream(JINGLES)) {
            if (in == null) throw new IllegalStateException("Missing quest-jingles-950 table");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] f = line.split("\t");
                int archive = Integer.parseInt(f[0]);
                if (pins.getProperty("jingle." + archive) == null) throw new IllegalStateException("Unpinned jingle " + archive);
                jingles.put(archive, f[2]);
            }
        } catch (java.io.IOException e) { throw new IllegalStateException("Unreadable quest-jingles-950 table", e); }
        Map<String, Integer> tracks = new HashMap<String, Integer>();
        RS3ClientScriptMap names = RS3ClientScriptMap.getMap(1345);
        if (names == null) throw new IllegalStateException("Missing music name enum 1345");
        for (Map.Entry<Long, Object> row : names.getValues().entrySet())
            if (row.getValue() instanceof String) {
                // Duplicate names (Distant Land) keep the lowest id, as Native950RegionMusicCatalog does.
                Integer id = Integer.valueOf(row.getKey().intValue());
                Integer prior = tracks.get(row.getValue());
                if (prior == null || id < prior) tracks.put((String) row.getValue(), id);
            }
        jingleNames = Collections.unmodifiableMap(jingles);
        tracksByName = Collections.unmodifiableMap(tracks);
    }

    private static byte[] raw(String key) {
        Index[] indexes = Cache.STORE.getIndexes();
        if (key.startsWith("jingle.") || key.startsWith("sound.")) {
            int archive = Integer.parseInt(key.substring(key.indexOf('.') + 1));
            Index audio = indexes.length > (key.startsWith("jingle.") ? 40 : 14) ? indexes[key.startsWith("jingle.") ? 40 : 14] : null;
            if (audio == null || !audio.archiveExists(archive)) return null;
            return audio.getMainFile().getArchiveData(archive);
        }
        String[] f = key.split("\\.");
        return indexes[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]), Integer.parseInt(f[2]));
    }

    static String sha(byte[] raw) {
        try {
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
            return hash.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }

    // =================================================================== item box

    /**
     * The zoom script 3449 is given when the caller has none. The client's own if_setobject
     * (0x1401d0c40, 0x1401d0f36..0x1401d0f68) sets the component zoom to {@code zoom2d * 32 / width}
     * for a component without an object width; 1189:7 is {@value #ITEM_BOX_MODEL_WIDTH} wide, so this
     * reproduces the zoom the client would have drawn before 3449 overrides it. The width field it
     * divides by is inferred (see the report), not proven.
     */
    public static int defaultItemZoom(int itemId) {
        ItemDefinitions definition = ItemDefinitions.getItemDefinitions(itemId);
        if (definition == null) throw new IllegalArgumentException("No item " + itemId);
        return definition.getModelZoom() * 32 / ITEM_BOX_MODEL_WIDTH;
    }

    /** "You find a key" with the key's model: a chatbox page answered by its own Continue (1189:20). */
    public static boolean itemDialogue(Player player, int itemId, String text) {
        return itemDialogue(player, itemId, defaultItemZoom(itemId), text);
    }

    public static boolean itemDialogue(Player player, int itemId, int zoom, String text) {
        if (player == null || !player.isNative950() || player.getNative950Dialogues() == null) return false;
        ItemDefinitions definition = ItemDefinitions.getItemDefinitions(itemId);
        if (definition == null || definition.getName() == null || "null".equals(definition.getName()))
            throw new IllegalArgumentException("Item " + itemId + " has no definition");
        player.getNative950Dialogues().item(itemId, zoom, true, text);
        return true;
    }

    // =================================================================== hint arrows

    /** HINT_ARROW on an NPC ({@link #HINT_NPC}) or player ({@link #HINT_PLAYER}) by its update index. */
    public static Packet hintArrowEntityPacket(int slot, int targetType, int targetIndex, int arrowSprite, int interval, int model) {
        slot(slot);
        if (targetType != HINT_NPC && targetType != HINT_PLAYER) throw new IllegalArgumentException("Entity arrows are type 1 (NPC) or 10 (player)");
        u16(targetIndex, "target index"); u8(arrowSprite, "arrow sprite"); u16(interval, "interval");
        return Native950Packets.packet(ServerPacket.HINT_ARROW, new byte[] {
                (byte) (targetType | slot << 5), (byte) arrowSprite,
                (byte) (targetIndex >>> 8), (byte) targetIndex, (byte) (interval >>> 8), (byte) interval,
                0, 0, 0, 0,
                (byte) (model >>> 24), (byte) (model >>> 16), (byte) (model >>> 8), (byte) model });
    }

    /** HINT_ARROW over a tile; {@code position} is 2 centre, 3 west, 4 east, 5 south, 6 north. */
    public static Packet hintArrowTilePacket(int slot, int position, int plane, int x, int y, int height,
                                             int range, int arrowSprite, int model) {
        slot(slot);
        if (position < HINT_CENTRE || position > HINT_NORTH) throw new IllegalArgumentException("Tile arrow position must be 2..6");
        if (plane < 0 || plane > 3) throw new IllegalArgumentException("Plane must be 0..3");
        u16(x, "x"); u16(y, "y"); u8(height, "height"); u16(range, "range"); u8(arrowSprite, "arrow sprite");
        return Native950Packets.packet(ServerPacket.HINT_ARROW, new byte[] {
                (byte) (position | slot << 5), (byte) arrowSprite, (byte) plane,
                (byte) (x >>> 8), (byte) x, (byte) (y >>> 8), (byte) y, (byte) height,
                (byte) (range >>> 8), (byte) range,
                (byte) (model >>> 24), (byte) (model >>> 16), (byte) (model >>> 8), (byte) model });
    }

    /** Type 0: the parser releases the slot's arrow objects and returns (0x1400fa13f). */
    public static Packet clearHintArrowPacket(int slot) {
        slot(slot);
        byte[] body = new byte[14];
        body[0] = (byte) (slot << 5);
        return Native950Packets.packet(ServerPacket.HINT_ARROW, body);
    }

    public static boolean hintArrow(Player viewer, NPC npc) {
        if (npc == null) return false;
        return write(viewer, hintArrowEntityPacket(QUEST_HINT_SLOT, HINT_NPC, npc.getIndex(), 0, LEGACY_ENTITY_ARROW_INTERVAL, -1));
    }

    public static boolean hintArrow(Player viewer, Player target) {
        if (target == null) return false;
        return write(viewer, hintArrowEntityPacket(QUEST_HINT_SLOT, HINT_PLAYER, target.getIndex(), 0, LEGACY_ENTITY_ARROW_INTERVAL, -1));
    }

    public static boolean hintArrow(Player viewer, WorldTile tile) { return hintArrow(viewer, tile, HINT_CENTRE); }

    public static boolean hintArrow(Player viewer, WorldTile tile, int position) {
        if (tile == null) return false;
        return hintArrowSlot(viewer, QUEST_HINT_SLOT, tile, position);
    }

    /** Tile hint on any of the eight client arrow slots (0..7). Quests keep the primary on {@link #QUEST_HINT_SLOT}. */
    public static boolean hintArrowSlot(Player viewer, int slot, WorldTile tile) {
        return hintArrowSlot(viewer, slot, tile, HINT_CENTRE);
    }

    public static boolean hintArrowSlot(Player viewer, int slot, WorldTile tile, int position) {
        if (tile == null) return false;
        slot(slot);
        return write(viewer, hintArrowTilePacket(slot, position, tile.getPlane(), tile.getX(), tile.getY(), 0,
                LEGACY_TILE_ARROW_RANGE, 0, -1));
    }

    public static boolean clearHintArrow(Player viewer) { return clearHintArrowSlot(viewer, QUEST_HINT_SLOT); }

    public static boolean clearHintArrowSlot(Player viewer, int slot) {
        return write(viewer, clearHintArrowPacket(slot));
    }

    /** Releases every hint-arrow slot the 950 client keeps (parser allows 0..7). */
    public static boolean clearAllHintArrows(Player viewer) {
        if (viewer == null) return false;
        boolean any = false;
        for (int s = 0; s < 8; s++) any |= clearHintArrowSlot(viewer, s);
        return any;
    }

    // =================================================================== sounds, jingles, music

    /** VORBIS_SOUND (opcode 54; 19 binds the same parser): BE int id, loops, BE u16 delay, volume, BE u16 rate. */
    public static Packet soundPacket(int soundId, int loops, int delay, int volume, int rate) {
        if (soundId < 0) throw new IllegalArgumentException("Sound id must be nonnegative");
        u8(loops, "loops"); u16(delay, "delay"); u8(volume, "volume"); u16(rate, "rate");
        return Native950Packets.packet(ServerPacket.VORBIS_SOUND, new byte[] {
                (byte) (soundId >>> 24), (byte) (soundId >>> 16), (byte) (soundId >>> 8), (byte) soundId,
                (byte) loops, (byte) (delay >>> 8), (byte) delay, (byte) volume, (byte) (rate >>> 8), (byte) rate });
    }

    /** VORBIS_SPEECH_SOUND (opcode 44): BE int id, loops, BE u16 delay, volume. */
    public static Packet voicePacket(int soundId, int loops, int delay, int volume) {
        if (soundId < 0) throw new IllegalArgumentException("Sound id must be nonnegative");
        u8(loops, "loops"); u16(delay, "delay"); u8(volume, "volume");
        return Native950Packets.packet(ServerPacket.VORBIS_SPEECH_SOUND, new byte[] {
                (byte) (soundId >>> 24), (byte) (soundId >>> 16), (byte) (soundId >>> 8), (byte) soundId,
                (byte) loops, (byte) (delay >>> 8), (byte) delay, (byte) volume });
    }

    /**
     * A sound effect by audio id. The id's MEANING must come from evidence (the RS3 wiki's
     * {@code sound_id} bucket names 3,347 of them on their File: pages); this only refuses ids that
     * are not an archive of cache index 14.
     */
    public static boolean sound(Player player, int soundId) {
        requireAudio(soundId);
        return write(player, soundPacket(soundId, DEFAULT_LOOPS, 0, DEFAULT_VOLUME, DEFAULT_RATE));
    }

    /** A voice line (the speech channel); same id rule as {@link #sound}. */
    public static boolean voice(Player player, int soundId) {
        requireAudio(soundId);
        return write(player, voicePacket(soundId, DEFAULT_LOOPS, 0, DEFAULT_VOLUME));
    }

    private static void requireAudio(int soundId) {
        Index[] indexes = Cache.STORE == null ? null : Cache.STORE.getIndexes();
        if (indexes == null || indexes.length <= 14 || indexes[14] == null || !indexes[14].archiveExists(soundId))
            throw new IllegalArgumentException("Sound " + soundId + " is not an index-14 audio archive");
    }

    /** Wiki name of a pinned quest jingle, or null when the archive is not one of the pinned jingles. */
    public static String jingleName(int archiveId) { verifyAudioBindings(); return jingleNames.get(archiveId); }

    /** Pinned quest jingles, archive id to wiki name (Jingles page, "Quest jingles" section). */
    public static Map<Integer, String> jingles() { verifyAudioBindings(); return jingleNames; }

    /**
     * Plays a pinned index-40 jingle through the verified route the level-up and quest-complete
     * jingles use ({@link Native950PacketDispatcher#sendNative950Jingle}). Unpinned archives are refused.
     */
    public static boolean jingle(Player player, int archiveId) {
        if (player == null || !player.isNative950()) return false;
        verifyAudioBindings();
        if (!jingleNames.containsKey(archiveId)) throw new IllegalArgumentException("Jingle " + archiveId + " is not pinned");
        PacketDispatcher packets = player.getPackets();
        if (!(packets instanceof Native950PacketDispatcher)) return false;
        ((Native950PacketDispatcher) packets).sendNative950Jingle(archiveId);
        return true;
    }

    /** The cache's own track id for a music track name (enum 1345), or -1. */
    public static int trackId(String name) {
        verifyAudioBindings();
        Integer id = tracksByName.get(name);
        return id == null ? -1 : id.intValue();
    }

    /** Unlocks a music track by its cache name, through {@link Native950MusicPlayer#unlock} (message and save). */
    public static boolean unlockMusic(Player player, String trackName) {
        int id = trackId(trackName);
        if (id < 0) throw new IllegalArgumentException("No music track named " + trackName);
        return Native950MusicPlayer.unlock(player, id, trackName);
    }

    // =================================================================== camera

    /**
     * CAM_MOVETO (opcode 90, parser 0x140109fd0 -&gt; 0x14011aa30). Local tiles are relative to the
     * scene base the zone packets use; the client adds the ground height at the tile to {@code height}.
     */
    public static Packet cameraMoveToPacket(int localX, int localY, int height, int speed, int acceleration) {
        u8(localX, "local x"); u8(localY, "local y"); u8(speed, "speed"); u8(acceleration, "acceleration");
        int v = height >> 2;
        if (height < 0 || v > 65535) throw new IllegalArgumentException("Camera height must be 0..262143");
        return Native950Packets.packet(ServerPacket.CAM_MOVETO, new byte[] {
                (byte) (v >>> 8), (byte) (v + 128), (byte) localY, (byte) localX,
                (byte) (acceleration - 128), (byte) (128 - speed) });
    }

    /** CAM_LOOKAT (opcode 52, parser 0x140109e80 -&gt; 0x14011abf0). */
    public static Packet cameraLookAtPacket(int localX, int localY, int height, int speed, int acceleration) {
        u8(localX, "local x"); u8(localY, "local y"); u8(speed, "speed"); u8(acceleration, "acceleration");
        int v = height >> 2;
        if (height < 0 || v > 65535) throw new IllegalArgumentException("Camera height must be 0..262143");
        return Native950Packets.packet(ServerPacket.CAM_LOOKAT, new byte[] {
                (byte) (v >>> 8), (byte) v, (byte) (128 - localX), (byte) (localY - 128),
                (byte) -acceleration, (byte) speed });
    }

    /** CAM_RESET (opcode 72): no payload; restores the camera mode the player's own setting selects. */
    public static Packet cameraResetPacket() { return Native950Packets.packet(ServerPacket.CAM_RESET, new byte[0]); }

    public static boolean cameraMoveTo(Player player, WorldTile tile, int height, int speed, int acceleration) {
        int[] local = local(player, tile);
        return local != null && write(player, cameraMoveToPacket(local[0], local[1], height, speed, acceleration));
    }

    public static boolean cameraLookAt(Player player, WorldTile tile, int height, int speed, int acceleration) {
        int[] local = local(player, tile);
        return local != null && write(player, cameraLookAtPacket(local[0], local[1], height, speed, acceleration));
    }

    public static boolean cameraReset(Player player) { return write(player, cameraResetPacket()); }

    // =================================================================== tile graphic, loc animation

    /**
     * MAP_ANIM (opcode 14, zone family): a spot animation on the tile selected inside the preceding
     * UPDATE_ZONE_PARTIAL_FOLLOWS zone. {@code graphic} -1 clears (0xFFFF, the parser's remove branch).
     */
    public static Packet mapAnimPacket(int offsetX, int offsetY, int graphic, int height, int delay) {
        offset(offsetX, offsetY);
        if (graphic < -1 || graphic >= 0xffff) throw new IllegalArgumentException("Spot animation must be -1 or a u16 below 0xFFFF");
        if (height < -32768 || height > 32767) throw new IllegalArgumentException("Height must fit a signed short");
        if (delay < 0 || delay > 0x7fff) throw new IllegalArgumentException("Delay must fit 15 bits");
        int id = graphic & 0xffff;
        return Native950Packets.packet(ServerPacket.MAP_ANIM, new byte[] {
                (byte) (offsetX << 4 | offsetY), (byte) (id >>> 8), (byte) id,
                (byte) (height >>> 8), (byte) height, (byte) (delay >>> 8), (byte) delay, 0, 0, 0, 0 });
    }

    /**
     * LOC_ANIM (opcode 75, zone family, loc record +0x60): plays {@code animation} on the loc in
     * the shape slot at the tile. The byte at b5 (record +0x64) is written 0, as the legacy encoder did.
     */
    public static Packet locAnimPacket(int offsetX, int offsetY, int shape, int rotation, int animation) {
        offset(offsetX, offsetY);
        if (shape < 0 || shape > 22 || rotation < 0 || rotation > 3) throw new IllegalArgumentException("Shape/rotation must be 0..22/0..3");
        if (animation < 0) throw new IllegalArgumentException("Animation must be a nonnegative sequence id");
        int info = shape << 2 | rotation;
        return Native950Packets.packet(ServerPacket.LOC_ANIM, new byte[] {
                (byte) -info, (byte) (animation >>> 8), (byte) animation, (byte) (animation >>> 24), (byte) (animation >>> 16),
                0, (byte) -(offsetX << 4 | offsetY) });
    }

    /** One viewer; the graphic must be in the verified 910/950 spot-animation identity table. */
    public static boolean tileGraphic(Player viewer, WorldTile tile, int graphic) {
        requireGraphic(graphic);
        int[] zone = zone(viewer, tile);
        return zone != null && write(viewer, Native950Packets.zonePartialFollows(zone[0], zone[1], tile.getPlane()),
                mapAnimPacket(tile.getX() & 7, tile.getY() & 7, graphic, 0, 0));
    }

    /**
     * Every native player whose scene holds the tile; returns how many were sent a copy. The graphic
     * is checked before the viewer loop, so a wrong id fails even when nobody is in range.
     */
    public static int tileGraphic(WorldTile tile, int graphic) {
        requireGraphic(graphic);
        int sent = 0;
        for (Player viewer : viewers(tile)) if (tileGraphic(viewer, tile, graphic)) sent++;
        return sent;
    }

    /** One viewer; {@code animation} must be a 950 sequence (index 20) the caller has evidence for. */
    public static boolean locAnim(Player viewer, WorldObject object, int animation) {
        requireSequence(animation);
        if (object == null) return false;
        int[] zone = zone(viewer, object);
        return zone != null && write(viewer, Native950Packets.zonePartialFollows(zone[0], zone[1], object.getPlane()),
                locAnimPacket(object.getX() & 7, object.getY() & 7, object.getType(), object.getRotation(), animation));
    }

    /** Every native viewer of the loc; the sequence is checked before the viewer loop, as in {@link #tileGraphic(WorldTile, int)}. */
    public static int locAnim(WorldObject object, int animation) {
        requireSequence(animation);
        int sent = 0;
        for (Player viewer : viewers(object)) if (locAnim(viewer, object, animation)) sent++;
        return sent;
    }

    private static void requireGraphic(int graphic) {
        if (graphic != -1 && !Native950PlayerEffects.isVerifiedGraphic(graphic))
            throw new IllegalArgumentException("Spot animation " + graphic + " is not a verified 950 graphic");
    }

    private static void requireSequence(int animation) {
        Index[] indexes = Cache.STORE == null ? null : Cache.STORE.getIndexes();
        if (animation < 0 || indexes == null || indexes.length <= 20 || indexes[20] == null
                || indexes[20].getFile(animation >>> 7, animation & 0x7f) == null)
            throw new IllegalArgumentException("Animation " + animation + " is not a 950 sequence");
    }

    // =================================================================== plumbing

    /** Scene origin exactly as the zone writers use it: (chunk - 16) * 8 for the 256-tile scene. */
    static int[] origin(Player viewer) {
        WorldTile loaded = viewer == null ? null : viewer.getLastLoadedMapRegionTile();
        if (loaded == null) return null;
        int half = Native950Packets.SCENE_SIZE >> 4;
        return new int[] { (loaded.getChunkX() - half) << 3, (loaded.getChunkY() - half) << 3 };
    }

    private static int[] local(Player viewer, WorldTile tile) {
        int[] origin = origin(viewer);
        if (origin == null || tile == null) return null;
        int x = tile.getX() - origin[0], y = tile.getY() - origin[1];
        if (x < 0 || y < 0 || x >= Native950Packets.SCENE_SIZE || y >= Native950Packets.SCENE_SIZE) return null;
        return new int[] { x, y };
    }

    private static int[] zone(Player viewer, WorldTile tile) {
        int[] local = local(viewer, tile);
        if (local == null || viewer.getPlane() != tile.getPlane()) return null;
        return new int[] { local[0] >> 3, local[1] >> 3 };
    }

    private static List<Player> viewers(WorldTile tile) {
        List<Player> out = new ArrayList<Player>();
        if (tile == null) return out;
        for (Player player : World.getPlayers())
            if (player != null && !player.hasFinished() && player.isNative950() && zone(player, tile) != null) out.add(player);
        return out;
    }

    private static boolean write(Player player, Packet... packets) {
        if (player == null || !player.isNative950()) return false;
        Channel channel = player.getRealChannel();
        if (!Native950PacketDispatcher.isTransportAttached(channel)) return false;
        for (Packet packet : packets) channel.write(packet);
        return true;
    }

    private static void slot(int slot) { if (slot < 0 || slot > 7) throw new IllegalArgumentException("Hint arrow slot must be 0..7"); }
    private static void offset(int x, int y) { if (x < 0 || x > 7 || y < 0 || y > 7) throw new IllegalArgumentException("Offsets must be inside the 8x8 zone"); }
    private static void u8(int v, String what) { if (v < 0 || v > 255) throw new IllegalArgumentException(what + " must fit an unsigned byte"); }
    private static void u16(int v, String what) { if (v < 0 || v > 65535) throw new IllegalArgumentException(what + " must fit an unsigned short"); }
}
