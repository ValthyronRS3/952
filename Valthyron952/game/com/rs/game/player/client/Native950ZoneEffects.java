package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * SKILLS15 coordinator: the native route for the two legacy zone-effect entry points that every skill still calls
 * ({@code World.sendGraphics(creator, graphics, tile)} and {@code World.sendObjectAnimation(object, animation)}).
 * Before this pass {@link Native950PacketDispatcher} refused both for native players, so the mining stamina sparkle,
 * the depleted-rock puff, the potter's wheel, the furnace and every other tile or loc effect of the skills was never
 * rendered. The writers themselves are verified (MAP_ANIM opcode 14 and LOC_ANIM opcode 75 of the zone family, see
 * {@link Native950QuestPresentation#mapAnimPacket} / {@link Native950QuestPresentation#locAnimPacket}); what this class
 * adds is the ADMISSION rule, because a legacy caller hands over 910-era ids:
 * <ul>
 * <li>a spot animation is admitted when it is in the 910/950 identity table ({@link Native950PlayerEffects#isVerifiedGraphic})
 *     or when a skill pass listed it with cache evidence in {@code resources/native950/zone-effects-950.tsv};</li>
 * <li>a loc animation is admitted when the sequence is the loc's own {@code ObjectDefinitions.objectAnimation} (cache-proven)
 *     or listed in the same table.</li>
 * </ul>
 * Anything else keeps the dispatcher's strict/drop behaviour, so no unverified id reaches the client.
 */
public final class Native950ZoneEffects {
    public static final String RESOURCE = "/native950/zone-effects-950.tsv";
    private static final Map<Integer, String> SPOTS = new HashMap<Integer, String>();
    private static final Map<Integer, String> SEQUENCES = new HashMap<Integer, String>();
    private static boolean loaded;

    private Native950ZoneEffects() { }

    /** Rows: {@code SPOT|LOCSEQ <tab> id <tab> owner <tab> evidence}; comments start with #. */
    static synchronized void load() {
        if (loaded) return;
        loaded = true;
        InputStream stream = Native950ZoneEffects.class.getResourceAsStream(RESOURCE);
        if (stream == null) return;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] c = line.split("\t");
                if (c.length < 4) throw new IllegalStateException("zone-effects row needs kind, id, owner, evidence: " + line);
                int id = Integer.parseInt(c[1].trim());
                String note = c[2].trim() + ": " + c[3].trim();
                if ("SPOT".equals(c[0])) SPOTS.put(id, note);
                else if ("LOCSEQ".equals(c[0])) SEQUENCES.put(id, note);
                else throw new IllegalStateException("zone-effects kind must be SPOT or LOCSEQ: " + line);
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Unreadable " + RESOURCE, e);
        }
    }

    public static int listedSpots() { load(); return SPOTS.size(); }
    public static int listedSequences() { load(); return SEQUENCES.size(); }
    public static String evidence(String kind, int id) { load(); return "SPOT".equals(kind) ? SPOTS.get(id) : SEQUENCES.get(id); }

    /** -1 clears; otherwise the identity table or a listed, present index-21 definition. */
    public static boolean admitsGraphic(int id) {
        if (id == -1) return true;
        if (id < 0 || id >= 0xffff) return false;
        if (Native950PlayerEffects.isVerifiedGraphic(id)) return true;
        load();
        return SPOTS.containsKey(id) && present(21, id >>> 8, id & 255);
    }

    /** The loc's own objectAnimation, or a listed, present index-20 sequence. */
    public static boolean admitsSequence(WorldObject object, int sequence) {
        if (sequence < 0 || !present(20, sequence >>> 7, sequence & 127)) return false;
        if (object != null) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(object.getId());
            if (d != null && d.objectAnimation != null) for (int own : d.objectAnimation) if (own == sequence) return true;
        }
        load();
        return SEQUENCES.containsKey(sequence);
    }

    private static boolean present(int index, int archive, int file) {
        return Cache.STORE != null && Cache.STORE.getIndexes() != null && Cache.STORE.getIndexes().length > index
                && Cache.STORE.getIndexes()[index] != null && Cache.STORE.getIndexes()[index].getFile(archive, file) != null;
    }

    /** One native viewer; the caller has already admitted the graphic. Height is a signed short, delay 15 bits (clamped). */
    public static boolean tileGraphic(Player viewer, WorldTile tile, int graphic, int height, int delay) {
        return tileGraphic(viewer, tile, graphic, height, delay, true);
    }

    /**
     * Same writer as {@link #tileGraphic}, but the viewer may be on another plane of the loaded scene.
     * A rockertunity clear has to reach the rock's own plane after the owner climbs away.
     */
    static boolean tileGraphicAnyPlane(Player viewer, WorldTile tile, int graphic, int height, int delay) {
        return tileGraphic(viewer, tile, graphic, height, delay, false);
    }

    private static boolean tileGraphic(Player viewer, WorldTile tile, int graphic, int height, int delay, boolean samePlane) {
        int[] zone = zone(viewer, tile, samePlane);
        if (zone == null) return false;
        int h = Math.max(-32768, Math.min(32767, height)), d = Math.max(0, Math.min(0x7fff, delay));
        return write(viewer, Native950Packets.zonePartialFollows(zone[0], zone[1], tile.getPlane()),
                Native950QuestPresentation.mapAnimPacket(tile.getX() & 7, tile.getY() & 7, graphic, h, d));
    }

    /** One native viewer; the caller has already admitted the sequence for this loc. */
    public static boolean locAnim(Player viewer, WorldObject object, int sequence) {
        if (object == null) return false;
        int[] zone = zone(viewer, object);
        return zone != null && write(viewer, Native950Packets.zonePartialFollows(zone[0], zone[1], object.getPlane()),
                Native950QuestPresentation.locAnimPacket(object.getX() & 7, object.getY() & 7, object.getType(), object.getRotation(), sequence));
    }

    /** Zone of the tile inside the viewer's loaded scene, as the zone writers index it; null when not in the scene. */
    static int[] zone(Player viewer, WorldTile tile) {
        return zone(viewer, tile, true);
    }

    private static int[] zone(Player viewer, WorldTile tile, boolean samePlane) {
        if (viewer == null || viewer.hasFinished() || !viewer.isNative950() || tile == null
                || (samePlane && viewer.getPlane() != tile.getPlane())) return null;
        int[] origin = Native950QuestPresentation.origin(viewer);
        if (origin == null) return null;
        int x = tile.getX() - origin[0], y = tile.getY() - origin[1];
        if (x < 0 || y < 0 || x >= Native950Packets.SCENE_SIZE || y >= Native950Packets.SCENE_SIZE) return null;
        return new int[] { x >> 3, y >> 3 };
    }

    private static boolean write(Player player, com.rs.network.protocol.modern950.Native950Packets.Packet... packets) {
        if (player == null || !player.isNative950()) return false;
        Channel channel = player.getRealChannel();
        if (!Native950PacketDispatcher.isTransportAttached(channel)) return false;
        for (com.rs.network.protocol.modern950.Native950Packets.Packet packet : packets) channel.write(packet);
        return true;
    }
}
