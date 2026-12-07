package com.rs.network.protocol.modern950;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.util.Objects;
import java.util.function.IntSupplier;

import static com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

/**
 * Verified native 947-3 packet bodies. Every method returns an unframed packet;
 * frame it exactly once on the owning connection's outbound event loop.
 * P6 RETIREMENT: the seven single-entity writers below are deprecated and no longer
 * reachable from the world. Every PLAYER_INFO and NPC_INFO byte a session sends now comes
 * from {@code Native950PlayerInfo} / {@code Native950NpcInfo} through
 * {@code Native950EntityFrames}; there is exactly one live encoder. They remain only as the
 * literal wire fixtures the verification tests pin, because those bytes are the evidence
 * the generalised encoders are checked against, and each requires one local player with
 * 2046 unchanged external slots or a local NPC list of exactly one.
 */
public final class Native950Packets {
    /** Native scene constructor0x1401177c9 fixes width256; independent of server interest radius. */
    public static final int SCENE_SIZE = 256;
    public static Packet layoutUploadAcknowledged() { return packet(ServerPacket.STORE_SERVERPERM_VARCS_ACK,new byte[0]); }
    /** Native full logout; flush this frame before closing the world transport. */
    public static Packet logoutFull() { return packet(ServerPacket.LOGOUT_FULL, new byte[0]); }

    /** Narrow current atmosphere override: RGB sunlight, ambient, RGB fog and fog depth only.
     * Reader0x140402d20: bits0/1;0x140403030: bits6/7. Other map fields remain unselected.
     */
    public static Packet environmentLighting(int sunlightRgb, float ambient, int fogRgb, int fogDepth, int transition) {
        if (sunlightRgb < 0 || sunlightRgb > 0xffffff || fogRgb < 0 || fogRgb > 0xffffff)
            throw new IllegalArgumentException("Environment colours must be RGB24");
        if (!Float.isFinite(ambient) || ambient < 0 || ambient > 8)
            throw new IllegalArgumentException("Environment ambient must be finite and0..8");
        unsignedShort(fogDepth,"fog depth");unsignedShort(transition,"environment transition");
        Writer out=new Writer();out.i32(0);out.i32(0xc3);
        out.i32(sunlightRgb);out.i32(Float.floatToIntBits(ambient));out.i32(fogRgb);
        out.u16(fogDepth);out.u16(transition);return packet(ServerPacket.ENVIRONMENT_OVERRIDE,out.bytes());
    }
    /**
     * r7 uifix: the same override with the sky selected as well. Parser 0x1404025A0 reads, in this order,
     * bits 0/1 (0x140402D20), 6/7 (0x140403030), then bit 15 = u16 sky texture (override+0xA0, applied to
     * environment+0x20C by 0x1402F2A50) and bit 16 = u16 skybox config, index 2 archive 29 (override+0xA8,
     * applied to environment+0x1D0), after which the reader skips 8 bytes (0x140402B86). {@code lighting}
     * false leaves bits 0/1/6/7 unselected; a negative sky id leaves its bit unselected.
     */
    public static Packet environmentOverride(boolean lighting, int sunlightRgb, float ambient, int fogRgb, int fogDepth,
            int skyTexture, int skybox, int transition) {
        return environmentOverride(lighting, sunlightRgb, ambient, fogRgb, fogDepth, skyTexture, skybox, -1, 0f, transition);
    }
    /**
     * r7 uifix repair: as above plus bit 17, the first colour-remap slot. The parser's loop 0x140402B90 reads bits
     * 17-19 after bit 16 as u16 id + f32 weight each; the applier 0x1402F2F60 writes bit 17 to slot 0 of
     * environment+0x218 (ids) / +0x250 (weights), the slot the map's own environment fills (decoder 0x1402F26F7 ->
     * 0x1403FE650 on environment+0x210), and the shader samples them as sColourRemapTex1-3 with
     * uColourRemapWeightings. The id is an index-8 sprite: a 256x16 RGB 16^3 LUT. A negative id leaves bit 17 off.
     */
    public static Packet environmentOverride(boolean lighting, int sunlightRgb, float ambient, int fogRgb, int fogDepth,
            int skyTexture, int skybox, int colourRemap, float remapWeight, int transition) {
        if (lighting && (sunlightRgb < 0 || sunlightRgb > 0xffffff || fogRgb < 0 || fogRgb > 0xffffff))
            throw new IllegalArgumentException("Environment colours must be RGB24");
        if (lighting && (!Float.isFinite(ambient) || ambient < 0 || ambient > 8))
            throw new IllegalArgumentException("Environment ambient must be finite and0..8");
        if (lighting) unsignedShort(fogDepth, "fog depth");
        if (skyTexture >= 0) unsignedShort(skyTexture, "sky texture");
        if (skybox >= 0) unsignedShort(skybox, "skybox");
        if (colourRemap >= 0) unsignedShort(colourRemap, "colour remap");
        if (colourRemap >= 0 && (!Float.isFinite(remapWeight) || remapWeight <= 0 || remapWeight > 1))
            throw new IllegalArgumentException("Colour remap weight must be finite and in (0, 1]");
        unsignedShort(transition, "environment transition");
        int mask = (lighting ? 0xc3 : 0) | (skyTexture >= 0 ? 1 << 15 : 0) | (skybox >= 0 ? 1 << 16 : 0)
                | (colourRemap >= 0 ? 1 << 17 : 0);
        Writer out = new Writer(); out.i32(0); out.i32(mask);
        if (lighting) { out.i32(sunlightRgb); out.i32(Float.floatToIntBits(ambient)); out.i32(fogRgb); out.u16(fogDepth); }
        if (skyTexture >= 0) out.u16(skyTexture);
        if (skybox >= 0) { out.u16(skybox); out.i32(0); out.i32(0); }
        if (colourRemap >= 0) { out.u16(colourRemap); out.i32(Float.floatToIntBits(remapWeight)); }
        out.u16(transition); return packet(ServerPacket.ENVIRONMENT_OVERRIDE, out.bytes());
    }
    /** A zero64-bit mask clears the override and restores the cache-authored map atmosphere. */
    public static Packet clearEnvironment(int transition) {
        unsignedShort(transition,"environment transition");Writer out=new Writer();
        out.i32(0);out.i32(0);out.u16(transition);return packet(ServerPacket.ENVIRONMENT_OVERRIDE,out.bytes());
    }

    /** Native163: standard unequipped preview; cache eligibility belongs to the caller.
     * No PLAYER_INFO render/name prefix, and no legacy byte bias or short-width kit encoding.
     */
    public static Packet appearancePreview(boolean male,int[] kits,int[] colours) {
        int[] empty=new int[16];java.util.Arrays.fill(empty,-1);
        return appearancePreview(male,kits,colours,empty,0);
    }
    /** Detached equipped preview. Caller validates cache assets; mask hides body kits, not actual items. */
    public static Packet appearancePreview(boolean male,int[] kits,int[] colours,int[] equipment,int hiddenBodyMask) {
        if(kits==null||kits.length!=7||colours==null||colours.length!=10||equipment==null||equipment.length!=16||(hiddenBodyMask&~0xffff)!=0)
            throw new IllegalArgumentException("Appearance preview requires seven kits, ten colours and sixteen wear positions");
        for(int k:kits)if(k< -1||k>2045)throw new IllegalArgumentException("Preview kit reaches item classification");
        for(int c:colours)if(c<0||c>255)throw new IllegalArgumentException("Preview colour must fit unsigned byte");
        for(int id:equipment)if(id< -1||id>0xffffff-2048)throw new IllegalArgumentException("Preview item out of range");
        int[] parts={-1,-1,-1,-1,2,-1,3,5,0,4,6,1,-1,-1,-1,-1};
        Writer out=new Writer();out.u8(male?0:1);
        for(int slot=0;slot<16;slot++) {
            int part=parts[slot];
            int value=equipment[slot]>=0?equipment[slot]+2048:part<0||kits[part]<0||(hiddenBodyMask&(1<<slot))!=0?0:kits[part]+2;
            while(value>=128){out.u8((value&127)|128);value>>>=7;}out.u8(value);
        }
        out.u16(0);for(int c:colours)out.u8(c);for(int i=0;i<10;i++)out.u8(0);
        out.u16(2699);return packet(ServerPacket.PLAYER_APPEARANCE_PREVIEW,out.bytes());
    }

    public static Packet tickEnd() { return packet(ServerPacket.SERVER_TICK_END, new byte[0]); }
    public static Packet keepAlive() { return packet(ServerPacket.NO_TIMEOUT, new byte[0]); }

    /** Current client parser0x14010f730 accepts exactly slots1..8; literal "null" clears a label. */
    public static Packet playerOption(String label,int slot,boolean top,int cursor) {
        if(slot<1||slot>8)throw new IllegalArgumentException("Player option slot must be1..8");
        if(cursor< -1||cursor>65534)throw new IllegalArgumentException("Player cursor must be -1 or0..65534");
        String text=label==null||"null".equalsIgnoreCase(label)?"null":label;
        Writer out=new Writer();out.u8(128-(top?1:0));out.string(text);out.u8(-slot);
        out.u8(cursor>>>8);out.u8(cursor+128);return packet(ServerPacket.PLAYER_OPTION,out.bytes());
    }

    /** Native parser14010a410: independent jingle object, auto-resumed music on client completion. */
    public static Packet musicJingle(int archiveId,int volume) {
        if(archiveId<0)throw new IllegalArgumentException("Jingle archive must be nonnegative");
        if(volume<0||volume>255)throw new IllegalArgumentException("Jingle volume must fit unsigned byte");
        return packet(ServerPacket.MUSIC_JINGLE,new byte[]{(byte)(archiveId>>>8),(byte)archiveId,
                (byte)(archiveId>>>24),(byte)(archiveId>>>16),(byte)(volume-128)});
    }

    /**
     * Native 107 (947: 87): replace current streamed music with an index-40 resource, or stop
     * with -1. The resource is the paired cache's enum-1351 value, not its music-track key.
     *
     * 950: b0..b3 the id as a PLAIN big-endian u32, b4 = 128 - volume. 947 permuted the id bytes
     * as 1,0,3,2 and sent the volume unbiased, so neither field survives the revision unchanged.
     */
    public static Packet music(int archiveId, int volume) {
        if (archiveId < -1) throw new IllegalArgumentException("Music archive must be nonnegative or -1 to stop");
        if (volume < 0 || volume > 255) throw new IllegalArgumentException("Music volume must fit unsigned byte");
        return packet(ServerPacket.MUSIC, new byte[] {
                (byte) (archiveId >>> 24), (byte) (archiveId >>> 16),
                (byte) (archiveId >>> 8), (byte) archiveId, (byte) (128 - volume)
        });
    }

    /**
     * Selects one 8x8 zone relative to the current REBUILD_NORMAL scene origin. Deltas are
     * signed zone counts, not absolute tiles. Each following OBJ packet must use this zone.
     * Native 0x140141040 adds deltaX*8/deltaY*8 to the client's scene base and retains plane.
     */
    public static Packet zonePartialFollows(int zoneDeltaX, int zoneDeltaY, int plane) {
        if (zoneDeltaX < -128 || zoneDeltaX > 127 || zoneDeltaY < -128 || zoneDeltaY > 127)
            throw new IllegalArgumentException("Zone deltas must fit signed bytes");
        if (plane < 0 || plane > 3) throw new IllegalArgumentException("Plane must be 0..3");
        return packet(ServerPacket.UPDATE_ZONE_PARTIAL_FOLLOWS, new byte[] {
                (byte) zoneDeltaY, (byte) -zoneDeltaX, (byte) (plane + 128)
        });
    }

    /**
     * Adds one entry to the selected zone's tile pile. The native quantity is u16, not an int;
     * splitting or merging larger server stacks belongs to the ground-item service. This does
     * not merge an existing entry, even if the ID and tile match. Native parser 0x140140b80.
     */
    public static Packet groundItemAdd(int itemId, int amount, int offsetX, int offsetY) {
        groundItemId(itemId); groundItemAmount(amount);
        int offset = groundItemOffset(offsetX, offsetY);
        return packet(ServerPacket.OBJ_ADD, new byte[] {
                (byte) itemId, (byte) (itemId >>> 8), (byte) (itemId >>> 16),
                (byte) (128 - offset), (byte) (amount >>> 8), (byte) amount
        });
    }

    /** Removes the first matching ID at the tile, not every matching entry. */
    public static Packet groundItemRemove(int itemId, int offsetX, int offsetY) {
        groundItemId(itemId);
        int offset = groundItemOffset(offsetX, offsetY);
        return packet(ServerPacket.OBJ_DEL, new byte[] {
                (byte) (128 - offset), (byte) itemId, (byte) (itemId >>> 8), (byte) (itemId >>> 16)
        });
    }

    /**
     * Native 0x140115020 replaces the quantity on ALL entries matching both ID and oldAmount.
     * Use remove for deletion. Callers must avoid ambiguous equal-count duplicate entries.
     */
    public static Packet groundItemCount(int itemId, int oldAmount, int newAmount, int offsetX, int offsetY) {
        groundItemId(itemId); groundItemAmount(oldAmount); groundItemAmount(newAmount);
        int offset = groundItemOffset(offsetX, offsetY);
        return packet(ServerPacket.OBJ_COUNT, new byte[] {
                (byte) offset, (byte) (itemId >>> 16), (byte) (itemId >>> 8), (byte) itemId,
                (byte) (oldAmount >>> 8), (byte) oldAmount, (byte) (newAmount >>> 8), (byte) newAmount
        });
    }

    /**
     * Replaces the selected tile's object slot, or creates a new object there. Native opcode11
     * is variable-byte because bit7 of the shape field can append a map transform. This
     * ordinary writer leaves that bit clear; it does not emit an animation update (opcode75).
     * Parser0x1401130b0 queues operation2 with the ID in the object-definition field +0x4c.
     */
    public static Packet objectAdd(int objectId, int shape, int rotation, int offsetX, int offsetY) {
        return objectAdd(objectId, shape, rotation, offsetX, offsetY, null);
    }

    /** Preserves a cached map placement's flagged BE-short quaternion/translation/scale data. */
    public static Packet objectAdd(int objectId, int shape, int rotation, int offsetX, int offsetY, byte[] transform) {
        if (objectId < 0) throw new IllegalArgumentException("Object ID must be nonnegative");
        int info = objectInfo(shape, rotation);
        int offset = groundItemOffset(offsetX, offsetY);
        int extra = 0;
        if (transform != null) {
            if (transform.length == 0) throw new IllegalArgumentException("Empty object transform");
            int flags = transform[0] & 255;
            extra = 1 + ((flags & 1) != 0 ? 8 : 0) + 2 * Integer.bitCount(flags & 14)
                    + ((flags & 16) != 0 ? 2 : 2 * Integer.bitCount(flags & 224));
            if (transform.length != extra) throw new IllegalArgumentException("Truncated or trailing object transform");
            info |= 128;
        }
        byte[] body = new byte[6 + extra];
        body[0] = (byte) offset; body[1] = (byte) (objectId >>> 16); body[2] = (byte) (objectId >>> 24);
        body[3] = (byte) objectId; body[4] = (byte) (objectId >>> 8); body[5] = (byte) (info + 128);
        if (extra != 0) System.arraycopy(transform, 0, body, 6, extra);
        return packet(ServerPacket.LOC_ADD_CHANGE, body);
    }

    /** Removes the object occupying this shape's scene slot; no definition ID is on the wire. */
    public static Packet objectRemove(int shape, int rotation, int offsetX, int offsetY) {
        int info = objectInfo(shape, rotation);
        int offset = groundItemOffset(offsetX, offsetY);
        return packet(ServerPacket.LOC_DEL, new byte[] {(byte) (128 - offset), (byte) (info + 128)});
    }

    /**
     * One projectile in the zone selected by the preceding {@link #zonePartialFollows}. Twenty
     * bytes in the order the 950 parser 0x140114720 reads them (the field walk is on
     * {@code Native950Protocol.ServerPacket.MAP_PROJANIM}); it is the legacy
     * {@code PacketDispatcher.sendProjectile} layout with the lock-on widened to a BE u24.
     *
     * <p>b0 packs the start tile inside the zone; the parser keeps bit 7 as a separate flag and
     * this writer leaves it clear, exactly as the legacy encoder's {@code offsetX<<3|offsetY}
     * does. deltaX/deltaY are signed byte tile deltas to the destination. The graphic is the BE
     * u16 whose {@code 0xFFFF} aborts the packet at 0x140114893, so it is rejected here. The
     * heights are signed bytes the client scales by sixteen, start/end time are BE u16 client
     * cycles, and the trailing three bytes the parser skips are written as zero.</p>
     *
     * @param lockOn entity reference, 0 for none - the value the legacy encoder writes when it
     *        has no receiver, and the only one whose 24-bit encoding is derived
     * @param angle the legacy {@code curve}: 0..254 is {@code angle * 2pi/256} radians, and 255 is
     *        the only value that means "none" (0x140114874 folds it to -1 before the effect
     *        constructor scales it)
     * @param slope the legacy {@code creatorSize*64 + startDistanceOffset*64}: a BE u16 the client
     *        multiplies by four (0x140114972) against 512 world units per tile, so 0 is no
     *        start-distance offset
     */
    public static Packet mapProjAnim(int offsetX, int offsetY, int deltaX, int deltaY, int lockOn,
            int graphicId, int startHeight, int endHeight, int startTime, int endTime,
            int angle, int slope) {
        if (offsetX < 0 || offsetX > 7 || offsetY < 0 || offsetY > 7)
            throw new IllegalArgumentException("Projectile start must be inside the selected 8x8 zone");
        if (deltaX < -128 || deltaX > 127 || deltaY < -128 || deltaY > 127)
            throw new IllegalArgumentException("Projectile tile deltas must fit signed bytes");
        if (lockOn < 0 || lockOn > 0xffffff)
            throw new IllegalArgumentException("Projectile lock-on must fit an unsigned 24-bit field");
        if (graphicId < 0 || graphicId >= 0xffff)
            throw new IllegalArgumentException("Projectile graphic must be a non-sentinel u16");
        if (startHeight < -128 || startHeight > 127 || endHeight < -128 || endHeight > 127)
            throw new IllegalArgumentException("Projectile heights must fit signed bytes");
        if (startTime < 0 || startTime > 65535 || endTime < startTime || endTime > 65535)
            throw new IllegalArgumentException("Projectile times must be ordered unsigned shorts");
        if (angle < 0 || angle > 255) throw new IllegalArgumentException("Projectile angle must fit an unsigned byte");
        if (slope < 0 || slope > 65535) throw new IllegalArgumentException("Projectile slope must fit an unsigned short");
        return packet(ServerPacket.MAP_PROJANIM, new byte[] {
                (byte) ((offsetX << 3) | offsetY),
                (byte) deltaX, (byte) deltaY,
                (byte) (lockOn >>> 16), (byte) (lockOn >>> 8), (byte) lockOn,
                (byte) (graphicId >>> 8), (byte) graphicId,
                (byte) startHeight, (byte) endHeight,
                (byte) (startTime >>> 8), (byte) startTime,
                (byte) (endTime >>> 8), (byte) endTime,
                (byte) angle,
                (byte) (slope >>> 8), (byte) slope,
                0, 0, 0
        });
    }

    private static int objectInfo(int shape, int rotation) {
        // These are the four ordinary Region slots. Native shapes23/24 are internal secondary
        // wall parts generated by the parser for shapes2/8, never sent by this server.
        if (shape < 0 || shape > 22 || rotation < 0 || rotation > 3)
            throw new IllegalArgumentException("Object shape/rotation must be 0..22/0..3");
        return (shape << 2) | rotation;
    }

    private static void groundItemId(int itemId) {
        if (itemId < 0 || itemId >= 0xffffff)
            throw new IllegalArgumentException("Ground item ID must be a non-sentinel u24");
    }

    private static void groundItemAmount(int amount) {
        if (amount < 1 || amount > 65535)
            throw new IllegalArgumentException("Ground item amount must be 1..65535");
    }

    private static int groundItemOffset(int offsetX, int offsetY) {
        if (offsetX < 0 || offsetX > 7 || offsetY < 0 || offsetY > 7)
            throw new IllegalArgumentException("Ground item offsets must be inside the selected 8x8 zone");
        return (offsetX << 4) | offsetY;
    }

    public static Packet openTop(int interfaceId) {
        unsignedShort(interfaceId, "interfaceId");
        // 950: b0=id, b1=id>>>8 (plain little-endian), b2..b18 unread. 947 wrote the id one
        // byte later and biased the low byte by +128; both of those are gone.
        byte[] body = new byte[19];
        body[0] = (byte) interfaceId;
        body[1] = (byte) (interfaceId >>> 8);
        return packet(ServerPacket.IF_OPENTOP, body);
    }

    public static Packet openSub(int parentInterface, int component, int interfaceId, boolean walkable) {
        unsignedShort(parentInterface, "parentInterface");
        unsignedShort(component, "component");
        unsignedShort(interfaceId, "interfaceId");
        component = Root952.component952(parentInterface, component); // 952 root frame ids
        // 950: b0..3 parent as a PLAIN big-endian u32, b4..15 unread, b16=id+128, b17=id>>>8,
        // b18=128-walkable, b19..22 unread. 947 put the parent last under an intv1 permutation and
        // the id at b4..5 unbiased, so no field in this packet kept both its offset and transform.
        byte[] body = new byte[23];
        int parent = (parentInterface << 16) | component;
        body[0] = (byte) (parent >>> 24);
        body[1] = (byte) (parent >>> 16);
        body[2] = (byte) (parent >>> 8);
        body[3] = (byte) parent;
        body[16] = (byte) (interfaceId + 128);
        body[17] = (byte) (interfaceId >>> 8);
        body[18] = (byte) (128 - (walkable ? 1 : 0));
        return packet(ServerPacket.IF_OPENSUB, body);
    }

    public static Packet hideInterface(int parentInterface, int component, boolean hidden) {
        unsignedShort(parentInterface, "parentInterface");
        unsignedShort(component, "component");
        component = Root952.component952(parentInterface, component); // 952 root frame ids
        int parent = (parentInterface << 16) | component;
        // 950: b0..3 hash intv1, b4 flag plain. 947 led with the flag under a +128 bias and
        // followed with a plain little-endian int.
        return packet(ServerPacket.IF_SETHIDE, new byte[] {
            (byte) (parent >>> 8), (byte) parent, (byte) (parent >>> 24), (byte) (parent >>> 16),
            (byte) (hidden ? 1 : 0)
        });
    }

    /** NPC-bound subinterface, independently derived from native950 parser1400FBB50.
     * Its context invokes event24 for the interface with the actual NPC actor.
     * The sixteen skipped key bytes are zero, as in the ordinary subinterface writer. */
    public static Packet openSubActiveNpc(int parentInterface,int component,int interfaceId,boolean walkable,int npcIndex) {
        unsignedShort(parentInterface,"parentInterface");unsignedShort(component,"component");
        unsignedShort(interfaceId,"interfaceId");unsignedShort(npcIndex,"NPC index");
        if(npcIndex==65535)throw new IllegalArgumentException("NPC index65535 is the addition sentinel");
        component = Root952.component952(parentInterface, component);
        byte[] body=new byte[25];int parent=(parentInterface<<16)|component;
        body[4]=(byte)(npcIndex>>>8);body[5]=(byte)(npcIndex+128);
        body[6]=(byte)interfaceId;body[7]=(byte)(interfaceId>>>8);
        body[12]=(byte)(parent>>>16);body[13]=(byte)(parent>>>24);
        body[14]=(byte)parent;body[15]=(byte)(parent>>>8);
        body[24]=(byte)(walkable?-1:0);
        return packet(ServerPacket.IF_OPENSUB_ACTIVE_NPC,body);
    }

    /** Native101 parser140107070 selects model type5/local player; hash is intV1. */
    public static Packet playerModelSelf(int face,int component){
        unsignedShort(face,"interface");unsignedShort(component,"component");component=Root952.component952(face,component);int hash=(face<<16)|component;
        return packet(ServerPacket.IF_SETPLAYERMODEL_SELF,new byte[]{(byte)(hash>>>8),(byte)hash,(byte)(hash>>>24),(byte)(hash>>>16)});
    }

    /** Native37 parser1401071a0: display-name hash intV1, player index u16LE, component u32BE. */
    public static Packet playerModelOther(int face,int component,int index,int nameHash){
        unsignedShort(face,"interface");unsignedShort(component,"component");unsignedShort(index,"player index");
        component=Root952.component952(face,component);
        int hash=(face<<16)|component;
        return packet(ServerPacket.IF_SETPLAYERMODEL_OTHER,new byte[]{(byte)(nameHash>>>8),(byte)nameHash,
                (byte)(nameHash>>>24),(byte)(nameHash>>>16),(byte)index,(byte)(index>>>8),
                (byte)(hash>>>24),(byte)(hash>>>16),(byte)(hash>>>8),(byte)hash});
    }

    /** Removes the subinterface attached at this parent/component hash. */
    public static Packet closeSub(int parentInterface, int component) {
        unsignedShort(parentInterface, "parentInterface"); unsignedShort(component, "component");
        component = Root952.component952(parentInterface, component); // 952 root frame ids
        int hash = (parentInterface << 16) | component;
        // 950: hash intv2 (b0=h>>>16, b1=h>>>24, b2=h, b3=h>>>8), not 947's plain little-endian.
        return packet(ServerPacket.IF_CLOSESUB, new byte[] {
                (byte) (hash >>> 16), (byte) (hash >>> 24), (byte) hash, (byte) (hash >>> 8)
        });
    }

    /** Native opcode 2: big-endian component hash followed by a terminated CP1252 string. */
    public static Packet interfaceText(int interfaceId, int component, String text) {
        unsignedShort(interfaceId, "interfaceId"); unsignedShort(component, "component");
        Objects.requireNonNull(text, "text");
        component = Root952.component952(interfaceId, component); // 952 root frame ids
        Writer out = new Writer();
        out.i32((interfaceId << 16) | component); out.string(text);
        return packet(ServerPacket.IF_SETTEXT, out.bytes());
    }

    /** Native 81: local player's chat head; parser reads hash bytes in order 1,0,3,2. */
    public static Packet interfacePlayerHead(int interfaceId, int component) {
        unsignedShort(interfaceId, "interfaceId"); unsignedShort(component, "component");
        component = Root952.component952(interfaceId, component); // 952 root frame ids
        int hash = (interfaceId << 16) | component;
        // 950: a plain big-endian u32. 947 applied the intv2 permutation.
        return packet(ServerPacket.IF_SETPLAYERHEAD, new byte[] {
                (byte) (hash >>> 24), (byte) (hash >>> 16), (byte) (hash >>> 8), (byte) hash
        });
    }

    /** Native opcode 105, plain server message with no sender names and integer parameter zero. */
    public static Packet gameMessage(int type, String message) {
        if (type < 0 || type > 32767) throw new IllegalArgumentException("Message type must fit unsigned smart");
        Objects.requireNonNull(message, "message");
        Writer out = new Writer();
        if (type < 128) out.u8(type); else out.u16(type + 32768);
        out.i32(0); out.u8(0); out.string(message);
        return packet(ServerPacket.MESSAGE_GAME, out.bytes());
    }

    /**
     * Native opcode 105 with the verified sender-name flag bits. The handler reads flag
     * bit 0 as "a sender string follows" and, only when bit 0 is set, bit 1 as "a second
     * sender name follows" (INVENTORY_INTERFACES.md, opcode 105). A null sender emits the
     * same bytes as {@link #gameMessage(int, String)}; a second name without a first is
     * rejected because the client would never read it.
     */
    public static Packet gameMessage(int type, String sender, String senderSecondName, String message) {
        if (type < 0 || type > 32767) throw new IllegalArgumentException("Message type must fit unsigned smart");
        Objects.requireNonNull(message, "message");
        if (sender == null && senderSecondName != null)
            throw new IllegalArgumentException("A second sender name requires a first sender name");
        int flags = (sender != null ? 1 : 0) | (senderSecondName != null ? 2 : 0);
        Writer out = new Writer();
        if (type < 128) out.u8(type); else out.u16(type + 32768);
        out.i32(0); out.u8(flags);
        if (sender != null) out.string(sender);
        if (senderSecondName != null) out.string(senderSecondName);
        out.string(message);
        return packet(ServerPacket.MESSAGE_GAME, out.bytes());
    }

    /** Updates just a varbit's defined bit range, preserving the parent variable's other bits. */
    public static Packet varbitSmall(int id, int value) {
        unsignedShort(id, "varbitId");
        if (value < 0 || value > 255) throw new IllegalArgumentException("Small varbit value must fit unsigned byte");
        // 950: value FIRST then the id little-endian. The value byte is unchanged - the plan
        // writes it as value-128 and 947 as value+128, which are the same byte modulo 256 - so
        // this row is a pure field reorder.
        return packet(ServerPacket.VARBIT_SMALL, new byte[] {
                (byte) (value + 128), (byte) id, (byte) (id >>> 8)
        });
    }

    /**
     * 950 parser1401422b0 reconstructs each int as b1:b0:b3:b2, high half first,
     * followed by the plain BEu16 id. It resolves the same domain-zero definitions
     * (1402ab670) and setter (1402eb100, owner+19fb8) as VARP_LARGE, with long tag1.
     */
    public static Packet varpLong(int id, long value) {
        unsignedShort(id, "varpId");
        return packet(ServerPacket.VARP_LONG, new byte[] {
                (byte)(value >>> 48), (byte)(value >>> 56), (byte)(value >>> 32), (byte)(value >>> 40),
                (byte)(value >>> 16), (byte)(value >>> 24), (byte)value, (byte)(value >>> 8),
                (byte)(id >>> 8), (byte)id
        });
    }

    /** Replaces a domain-zero player variable with its full signed 32-bit value. */
    public static Packet varp(int id, int value) {
        unsignedShort(id, "varpId");
        // 950: id ushortle128 then value intv1. 947 led with the value and ended with a plain
        // little-endian id.
        return packet(ServerPacket.VARP_LARGE, new byte[] {
                (byte) (id + 128), (byte) (id >>> 8),
                (byte) (value >>> 8), (byte) value, (byte) (value >>> 24), (byte) (value >>> 16)
        });
    }

    // ---------------------------------------------------------------------------------------
    // Native 947-3 variable, stat and scalar writers.
    //
    // Every method below is derived from an independently CONFIRMED evidence note under
    // OpenNXT/data/prot/947/generated/native947-3/verified (see PROTOCOL-S-SUMMARY.md).
    // Deliberately not implemented, because their layout or sink is only CANDIDATE, or they
    // were REFUTED: 175 TELEMETRY_GRID_ADD_ROW, 215 TELEMETRY_GRID_ADD_COLUMN,
    // 161 CLIENT_SETVARC_LONG, 99 VARCLAN, 120 VARCLAN_ENABLE, 25 VARCLAN_DISABLE,
    // 154 / 213 CANDIDATE scalars, and the refuted 185 / 163 / 191 group-vector edits.
    // ---------------------------------------------------------------------------------------

    /**
     * Native opcode 92 (947: 66). The 950 parser is 0x140141290 and the wire order is
     * <b>-skill, -level, then experience big-endian</b> - the reverse of 947, which led with the
     * experience and ended with (128 - level) and (skill + 128). Plan appendix A4 derives it:
     * 0x1401412c1 negates byte 0 into the register that scales the 24-byte stat entry, 0x1401412cf
     * negates byte 1 into the value stored at entry+0x14, and 0x1401412e4..0x1401412f2 byte-swaps
     * bytes 2..5 as the experience.
     *
     * <p>This javadoc used to describe 947's order while the body below emitted 950's. Restoring
     * experience-first to match it would put the experience's top byte in the stat index, so the
     * client would overwrite an unrelated skill's entry and display a plausible wrong level -
     * which is the failure this paragraph now exists to prevent.
     *
     * <p>The experience field carries WHOLE experience points, not tenths. The parser stores
     * the wire int straight into the live stat entry (setter 0x140369C10, {@code entry+0xC}),
     * and the entry's flag byte at {@code +8} decides both the clamp and whether the level
     * scan divides by ten. The live table is the vector at {@code [[owner+0x198E0]+0x7618]};
     * exactly two instructions in the whole image write that field, 0x1400CCD60 (the null at
     * construction) and 0x1400CDF8E, and the entries the latter builds set {@code entry+8}
     * from the function's zero register at 0x1400CDF25, i.e. flag 0. A flag-zero entry is
     * clamped at 0x0BEBC200 = 200,000,000 and its base level is scanned from the RAW value
     * with no division (0x140369C49..0x140369C7E), so the wire units are whole points and the
     * ceiling enforced here is the client's own.
     *
     * <p>The "tenths, send xp * 10" conclusion in UPDATE_STAT.md is a mis-attribution: the
     * flag-byte-1 construction it cites (0x1402FE438) belongs to function 0x1402FE290, a
     * different stat table that is never stored at +0x7618. STAT_DEFINITIONS.md section 3b.1
     * corrects it, and the cache agrees - script 8489 compares the raw stored experience
     * (op_0517, no division) against the literal 200000000, and script 11849 resolves the
     * level through enum 716 / enum 10699, whose rows are whole experience.
     *
     * <p>The client performs no bounds check on the skill index.
     */
    public static Packet updateStat(int skill, int level, int experience) {
        if (skill < 0 || skill > 255) throw new IllegalArgumentException("Skill index must fit an unsigned byte");
        if (level < 0 || level > 255) throw new IllegalArgumentException("Stat level must fit an unsigned byte");
        if (experience < 0 || experience > 200000000)
            throw new IllegalArgumentException("Experience must fit the client clamp of 0..200000000 points");
        Writer out = new Writer();
        // 950 (parser 0x140141290): b0=-skill, b1=-level, b2..5 experience big-endian. 947 led
        // with the experience and ended with the level and skill; the whole packet is reversed.
        out.u8(-skill); out.u8(-level); out.i32(experience);
        return packet(ServerPacket.UPDATE_STAT, out.bytes());
    }

    /**
     * Native opcode 10 (vars/VARP_SMALL.md, parser 0x1401414A0). Little-endian id and a value
     * the client decodes as the negation of a signed wire byte, so only -128..127 is reachable.
     * Use {@link #varp(int, int)} (opcode 111) for the full 32-bit form.
     */
    public static Packet varpSmall(int id, int value) {
        unsignedShort(id, "varpId");
        if (value < -128 || value > 127)
            throw new IllegalArgumentException("Small varp value must fit a signed byte");
        // 950: b0 = value as a plain signed byte, b1 = id>>>8, b2 = id+128. 947 led with a
        // plain little-endian id and negated the value.
        return packet(ServerPacket.VARP_SMALL, new byte[] {
                (byte) value, (byte) (id >>> 8), (byte) (id + 128)
        });
    }

    /**
     * Native opcode 71 (vars/VARBIT_LARGE.md, parser 0x140140FF0). Big-endian id whose low byte
     * carries the +128 transform, then a little-endian 32-bit value. The varbit setter keeps the
     * old parent value when the number does not fit the definition's bit width.
     */
    public static Packet varbitLarge(int id, int value) {
        unsignedShort(id, "varbitId");
        // 950: b0..3 value big-endian, b4=id, b5=id>>>8. 947 led with a +128-biased big-endian
        // id and wrote the value little-endian, so both fields changed order AND endianness.
        return packet(ServerPacket.VARBIT_LARGE, new byte[] {
                (byte) (value >>> 24), (byte) (value >>> 16), (byte) (value >>> 8), (byte) value,
                (byte) id, (byte) (id >>> 8)
        });
    }

    /**
     * Native opcode 1 (vars/CLIENT_SETVARC_SMALL.md, parser 0x140140EE0). The value byte carries
     * the +128 transform and the id is little-endian, so only -128..127 is reachable.
     */
    public static Packet varcSmall(int id, int value) {
        unsignedShort(id, "varcId");
        if (value < -128 || value > 127)
            throw new IllegalArgumentException("Small varc value must fit a signed byte");
        // 950: b0=id, b1=id>>>8, b2=128-value. Note 128-value is NOT the same byte as 947's
        // value-128 except at value 0, so this row changes the transform as well as the order.
        return packet(ServerPacket.CLIENT_SETVARC_SMALL, new byte[] {
                (byte) id, (byte) (id >>> 8), (byte) (128 - value)
        });
    }

    /**
     * Native opcode 112 (vars/CLIENT_SETVARC_LARGE.md, parser 0x140140DC0). Big-endian 32-bit
     * value, then a little-endian id whose low byte carries the +128 transform.
     */
    public static Packet varcLarge(int id, int value) {
        unsignedShort(id, "varcId");
        // 950 (parser 0x140141DB0): id ushort128 then the value as (b2,b3,b4,b5) =
        // (v>>>16, v>>>24, v, v>>>8). 947 wrote a plain big-endian value first and the id last.
        return packet(ServerPacket.CLIENT_SETVARC_LARGE, new byte[] {
                (byte) (id >>> 8), (byte) (id + 128),
                (byte) (value >>> 16), (byte) (value >>> 24), (byte) value, (byte) (value >>> 8)
        });
    }

    /** Picks the shortest client-variable form the value fits; both produce the same stored int. */
    public static Packet varc(int id, int value) {
        return value >= -128 && value <= 127 ? varcSmall(id, value) : varcLarge(id, value);
    }

    /**
     * Native opcode 115 (vars/CLIENT_SETVARCBIT_SMALL.md, parser 0x140140B60). The value byte is
     * negated on the wire and the id is big-endian with the +128 low byte. The shared client
     * varbit setter 0x1400CC490 discards values below zero or wider than the definition, so this
     * writer accepts only 0..127; the caller must also respect the target bit width.
     * The symbolic name follows the standard RS3 convention; it is absent from the 946 list.
     */
    public static Packet varcBitSmall(int id, int value) {
        unsignedShort(id, "varcBitId");
        if (value < 0 || value > 127)
            throw new IllegalArgumentException("Small client varbit value must fit 0..127");
        // 950: b0=128-value, b1=id>>>8, b2=id. 947 negated the value and biased the id's low
        // byte by +128; the bias is gone and the value transform changed.
        return packet(ServerPacket.CLIENT_SETVARCBIT_SMALL, new byte[] {
                (byte) (128 - value), (byte) (id >>> 8), (byte) id
        });
    }

    /**
     * Native opcode 55 (vars/CLIENT_SETVARCBIT_LARGE.md, parser 0x140140A60). The value uses the
     * client's mixed intv1 order (b2 b3 b0 b1 of the logical big-endian int) and the id is
     * little-endian. Negative values are discarded by setter 0x1400CC490 and are rejected here.
     * The symbolic name follows the standard RS3 convention.
     */
    public static Packet varcBitLarge(int id, int value) {
        unsignedShort(id, "varcBitId");
        if (value < 0) throw new IllegalArgumentException("Client varbit value must be nonnegative");
        // 950: b0..3 value little-endian, b4=id>>>8, b5=id+128. 947 wrote the value under the
        // intv1 permutation and the id plain little-endian.
        return packet(ServerPacket.CLIENT_SETVARCBIT_LARGE, new byte[] {
                (byte) value, (byte) (value >>> 8), (byte) (value >>> 16), (byte) (value >>> 24),
                (byte) (id >>> 8), (byte) (id + 128)
        });
    }

    /**
     * Native opcodes 67 and 15 (vars/CLIENT_SETVARCSTR_SMALL.md parser 0x140140940,
     * vars/CLIENT_SETVARCSTR_LARGE.md parser 0x140140810). The two forms differ in field order
     * as well as in their length prefix, and 950 swapped both: the byte-length form now sends the
     * id first (big-endian, +128 on the low byte) and the short-length form sends the string first
     * followed by a PLAIN little-endian id. The shortest form that fits the encoded text is used.
     */
    public static Packet varcString(int id, String text) {
        unsignedShort(id, "varcStringId");
        Objects.requireNonNull(text, "text");
        byte[] value = terminatedString(text);
        if (value.length > 65533)
            throw new IllegalArgumentException("Client string variable is too long for an unsigned-short frame");
        Writer out = new Writer();
        if (value.length <= 253) {
            // 950 byte frame (opcode 30): id first, big-endian with +128 on the low byte, then
            // the terminated string. This is the exact reverse of 947's byte frame.
            out.u8(id >>> 8); out.u8(id + 128); out.raw(value);
            return packet(ServerPacket.CLIENT_SETVARCSTR_SMALL, out.bytes());
        }
        // 950 short frame (opcode 81): string first, then the id LITTLE-endian with NO +128 bias.
        // The two frames swapped field order between revisions and the short frame also dropped
        // the bias, which is why the size table cannot be carried over as a column here.
        out.raw(value); out.u8(id); out.u8(id >>> 8);
        return packet(ServerPacket.CLIENT_SETVARCSTR_LARGE, out.bytes());
    }

    /**
     * Native opcode 48 (vars/RESET_CLIENT_VARCACHE.md, parser 0x1401415C0). Empty body; clears
     * the cached server-variable maps at owner+0x19F98 and the changed-id set at owner+0x520E8.
     */
    public static Packet resetClientVarCache() {
        return packet(ServerPacket.RESET_CLIENT_VARCACHE, new byte[0]);
    }

    /**
     * Native opcode 116 (UPDATE_RUNENERGY.md, parser 0x1401064A0). One untransformed byte stored
     * at stats+0x18 and read back as a percentage by cs2 op 731, whose consumers compare it with
     * 100, 75, 40 and 25. The client itself range-checks nothing; this writer enforces 0..100.
     * The symbolic name is the convention derived from that consumer, not a recovered symbol.
     */
    public static Packet runEnergy(int percent) {
        if (percent < 0 || percent > 100)
            throw new IllegalArgumentException("Run energy must be a 0..100 percentage");
        return packet(ServerPacket.UPDATE_RUNENERGY, new byte[] {(byte) percent});
    }

    /**
     * Native opcode 108 (UPDATE_RUNWEIGHT.md, parser 0x140106400). Big-endian signed short in
     * kilograms, sign-extended by the client and formatted with one decimal by its cs2 readers.
     */
    public static Packet runWeight(int kilograms) {
        if (kilograms < -32768 || kilograms > 32767)
            throw new IllegalArgumentException("Run weight must fit a signed short");
        return packet(ServerPacket.UPDATE_RUNWEIGHT, new byte[] {(byte) (kilograms >> 8), (byte) kilograms});
    }

    /**
     * Native opcode 52 (UPDATE_REBOOT_TIMER.md, parser 0x14010A780). Big-endian unsigned short of
     * remaining server ticks; the client rescales it to frames and counts it down once per frame.
     * The symbolic name is a meaning-derived convention (system update countdown): no native
     * string or name table in this image ties the field to a reboot, only its per-frame decrement
     * at 0x1400CE912 and its cs2 getter, op 371.
     */
    public static Packet rebootTimer(int ticks) {
        unsignedShort(ticks, "rebootTicks");
        return packet(ServerPacket.UPDATE_REBOOT_TIMER, new byte[] {(byte) (ticks >>> 8), (byte) ticks});
    }

    private static byte[] terminatedString(String text) {
        Writer out = new Writer();
        out.string(text);
        return out.bytes();
    }

    /** Replaces the event settings on an inclusive slot range; -1 addresses the component itself. */
    public static Packet interfaceEvents(int interfaceId, int component, int firstSlot, int lastSlot, int settings) {
        unsignedShort(interfaceId, "interfaceId"); unsignedShort(component, "component");
        if (firstSlot < -1 || lastSlot > 65534 || firstSlot > lastSlot)
            throw new IllegalArgumentException("Interface slot range must be ordered within -1..65534");
        component = Root952.component952(interfaceId, component); // 952 root frame ids
        int hash = (interfaceId << 16) | component;
        Writer out = new Writer();
        // 950 order (parser 0x140107970): mask intv1, toSlot big-endian u16, fromSlot
        // ushort128, parent intle. Every one of the four fields moved, and the mask and the
        // parent swapped ends of the packet.
        out.u8(settings >>> 8); out.u8(settings); out.u8(settings >>> 24); out.u8(settings >>> 16);
        out.u16(lastSlot);
        out.u8(firstSlot >>> 8); out.u8(firstSlot + 128);
        out.u8(hash); out.u8(hash >>> 8); out.u8(hash >>> 16); out.u8(hash >>> 24);
        return packet(ServerPacket.IF_SETEVENTS, out.bytes());
    }

    /** Native950 opcode9, parser0x1400fd060. Entries have optional domain5 integer variables. */
    public static Packet inventoryFull(int containerId, boolean secondary, int[] itemIds, int[] amounts) {
        return inventoryFull(containerId, secondary, itemIds, amounts, null);
    }

    /** Variable rows contain alternating unsigned-short ID and signed-int value pairs. */
    public static Packet inventoryFull(int containerId, boolean secondary, int[] itemIds, int[] amounts, int[][] variables) {
        unsignedShort(containerId, "containerId"); inventoryEntries(containerId, itemIds, amounts);
        if (itemIds.length > 65535) throw new IllegalArgumentException("Too many inventory slots");
        boolean metadata = inventoryVariables(itemIds, amounts, variables);
        Writer out = new Writer();
        out.u16(containerId); out.u8((secondary ? 1 : 0) | (metadata ? 2 : 0)); out.u16(itemIds.length);
        for (int i = 0; i < itemIds.length; i++) {
            out.u24(itemIds[i] + 1); inventoryAmount(out, amounts[i]);
            // Full reader0x1400fd1a3 consumes the count even for an empty slot.
            if (metadata) inventoryVariables(out, variables[i]);
        }
        return packet(ServerPacket.UPDATE_INV_FULL, out.bytes());
    }

    /** Native950 opcode50, parser0x1400fcd60; empty sparse slots have neither amount nor variables. */
    public static Packet inventorySlots(int containerId, boolean secondary, int[] slots, int[] itemIds, int[] amounts) {
        return inventorySlots(containerId, secondary, slots, itemIds, amounts, null);
    }
    public static Packet inventorySlots(int containerId, boolean secondary, int[] slots, int[] itemIds, int[] amounts, int[][] variables) {
        unsignedShort(containerId, "containerId"); inventoryEntries(containerId, itemIds, amounts);
        Objects.requireNonNull(slots, "slots");
        if (slots.length != itemIds.length) throw new IllegalArgumentException("Inventory arrays must have equal lengths");
        boolean metadata = inventoryVariables(itemIds, amounts, variables);
        Writer out = new Writer();
        out.u16(containerId); out.u8((secondary ? 1 : 0) | (metadata ? 2 : 0));
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] < 0 || slots[i] > 32767) throw new IllegalArgumentException("Inventory slot must fit unsigned smart");
            if (slots[i] < 128) out.u8(slots[i]); else out.u16(slots[i] + 32768);
            out.u24(itemIds[i] + 1);
            if (itemIds[i] != -1) {
                inventoryAmount(out, amounts[i]);
                if (metadata) inventoryVariables(out, variables[i]);
            }
        }
        return packet(ServerPacket.UPDATE_INV_PARTIAL, out.bytes());
    }

    private static boolean inventoryVariables(int[] ids, int[] amounts, int[][] variables) {
        if (variables == null) return false;
        if (variables.length != ids.length) throw new IllegalArgumentException("Inventory variable rows must match slots");
        boolean any = false;
        for (int i = 0; i < variables.length; i++) {
            int[] row = variables[i]; if (row == null || row.length == 0) continue;
            if ((row.length & 1) != 0 || row.length > 510 || ids[i] < 0 || amounts[i] == 0)
                throw new IllegalArgumentException("Invalid inventory variable row");
            java.util.Set<Integer> seen = new java.util.HashSet<>();
            for (int j = 0; j < row.length; j += 2) {
                unsignedShort(row[j], "item variable");
                if (!seen.add(row[j])) throw new IllegalArgumentException("Duplicate item variable");
            }
            any = true;
        }
        return any;
    }
    private static void inventoryVariables(Writer out, int[] row) {
        out.u8(row == null ? 0 : row.length / 2);
        if (row != null) for (int i = 0; i < row.length; i += 2) { out.u16(row[i]); out.i32(row[i + 1]); }
    }

    private static void inventoryEntries(int containerId, int[] itemIds, int[] amounts) {
        Objects.requireNonNull(itemIds, "itemIds"); Objects.requireNonNull(amounts, "amounts");
        if (itemIds.length != amounts.length) throw new IllegalArgumentException("Inventory arrays must have equal lengths");
        for (int i = 0; i < itemIds.length; i++) {
            if (itemIds[i] < -1 || itemIds[i] > com.rs.game.player.client.Native950ItemCatalog.MAX_ITEM_ID || amounts[i] < 0
                    || (itemIds[i] == -1 ? amounts[i] != 0 : amounts[i] == 0 && containerId != 95))
                throw new IllegalArgumentException("Inventory entries require a valid ID and positive amount (bank95 permits zero placeholders), or -1/0 for empty");
        }
    }

    private static void inventoryAmount(Writer out, int amount) {
        if (amount < 255) out.u8(amount); else { out.u8(255); out.i32(amount); }
    }

    /** Native1400f73c0: i=BE32, l=BE64 (1400f760d/1400feb20), s=CP1252-NUL; arguments reversed. */
    public static Packet runClientScript(int script, Object... args) {
        if (script < 0) throw new IllegalArgumentException("script must be nonnegative");
        Objects.requireNonNull(args, "args");
        Writer out = new Writer();
        for (Object arg : args) {
            if (!(arg instanceof String) && !(arg instanceof Integer) && !(arg instanceof Long))
                throw new IllegalArgumentException("Client script arguments must be String, Integer or Long");
            out.u8(arg instanceof String ? 's' : arg instanceof Long ? 'l' : 'i');
        }
        out.u8(0);
        for (int i = args.length - 1; i >= 0; i--) {
            if (args[i] instanceof String) out.string((String) args[i]);
            else if (args[i] instanceof Long) { long n=(Long)args[i]; out.i32((int)(n >>> 32)); out.i32((int)n); }
            else out.i32(Root952.to952((Integer) args[i])); // 952: root frame component hashes
        }
        out.i32(script);
        return packet(ServerPacket.RUNCLIENTSCRIPT, out.bytes());
    }

    /**
     * Native opcode 129 (947 opcode 159, "BE checksum; live-verified in the lobby"). Answers
     * client opcode 108 ({@code WorldListFetchAction}), which the quick-options exit screen
     * sends to populate its embedded world switcher.
     *
     * <p>This was a no-op ({@code Native950PacketDispatcher.sendWorldList}): the client got no
     * reply, and the exit screen - which requests this as part of opening - errored out and
     * closed itself, sending {@code CloseModalAction} a moment later. The server's own
     * {@code closeModal()} then tore the (still fresh) exit screen down for real, which is why it
     * "opened and immediately disappeared."
     *
     * <p>The wire layout is not this server's; it is {@code WorldList.kt} /
     * {@code WorldListFetchReply.kt} in the OpenNXT frontend, which already answers this same
     * client opcode correctly during login (hence "live-verified in the lobby"). That Kotlin
     * world-session path is not reachable once a connection is handed to the native Valthyron
     * world ({@code Valthyron952Handoff}), so this reimplements the same layout in Java for that
     * session instead of sharing code across the boundary. One world, one location, one entry -
     * this server has never run more than one - so it is always sent as a fresh full body,
     * never as the "unchanged, here is the cached checksum back" short form the retail format
     * also allows: the caller's own {@code clientChecksum} is for its log line, not for this
     * builder, which has no partial-update path to keep in sync with it.
     *
     * <p>Body, before the {@link #packet} length prefix: a lastChunk byte (always 1; the body
     * below is a few dozen bytes, nowhere near the 2999-byte chunk boundary the retail multi-world
     * list respects), then: marker 2 (update follows), full-update flag 1, one location (a smart
     * short flag id, then a NUL-circumfixed name), the id range and count, one entry (smart id,
     * location index, {@code int} flags, smart override-flag 0, NUL-circumfixed activity and
     * host), an {@code int} checksum, then - unconditionally, the one part of the format that is
     * not behind the full-update flag - one more smart id and the online count as a plain
     * unsigned {@code short}.
     */
    public static Packet worldList(int worldId, String name, int flags, String activity,
                                    String host, int online) {
        return worldListEntries(new WorldListEntry(worldId, name, flags, activity, host, online));
    }

    /**
     * Both local worlds for the exit-menu / lobby world switcher. Hosts mirror OpenNXT
     * {@code Worlds950.pairHosts()} (live 87.237… / 31.214…, or {@code opennxt.world1.host} /
     * {@code opennxt.world2.host} in development).
     */
    public static Packet dualWorldList() {
        String world1 = System.getProperty("opennxt.world1.host", "87.237.52.10");
        String world2 = System.getProperty("opennxt.world2.host", "31.214.141.202");
        if (world1 == null || world1.trim().isEmpty()) world1 = "87.237.52.10";
        int flags = 0x2 | 0x8;
        int online1 = worldOnlineCount(1);
        if ("true".equalsIgnoreCase(System.getProperty("opennxt.singleWorld"))) {
            return worldListEntries(
                    new WorldListEntry(1, "Local", flags, "All content", world1.trim(), online1));
        }
        if (world2 == null || world2.trim().isEmpty()) world2 = "31.214.141.202";
        int online2 = worldOnlineCount(2);
        return worldListEntries(
                new WorldListEntry(1, "Local", flags, "All content", world1.trim(), online1),
                new WorldListEntry(2, "Local", flags, "Leagues II: Equilibrium", world2.trim(), online2));
    }

    private static int worldOnlineCount(int worldId) {
        try {
            String configured = System.getProperty("opennxt.worldPopulationDir");
            java.nio.file.Path dir = configured != null && !configured.trim().isEmpty()
                    ? java.nio.file.Paths.get(configured.trim()) : java.nio.file.Paths.get("..", "logs");
            java.nio.file.Path file = dir.resolve("world-" + worldId + ".count");
            if (java.nio.file.Files.isRegularFile(file)) {
                String line = java.nio.file.Files.readAllLines(file).get(0).trim();
                return Integer.parseInt(line);
            }
        } catch (Exception ignored) { }
        // This JVM's population when the count file is missing (single-world fixtures).
        try { return worldId == localWorldId() ? com.rs.game.World.getPlayersOnline() : 0; }
        catch (Throwable t) { return 0; }
    }

    private static int localWorldId() {
        String host = System.getProperty("opennxt.gameHostname",
                System.getProperty("opennxt.world1.host", "87.237.52.10"));
        String world2 = System.getProperty("opennxt.world2.host", "31.214.141.202");
        return host != null && host.trim().equals(world2 == null ? "" : world2.trim()) ? 2 : 1;
    }

    /** One world-list row (location name is shared when entries use the same label). */
    public static final class WorldListEntry {
        public final int id, flags, online;
        public final String location, activity, host;
        public WorldListEntry(int id, String location, int flags, String activity, String host, int online) {
            this.id = id; this.location = location; this.flags = flags;
            this.activity = activity; this.host = host; this.online = online;
        }
    }

    public static Packet worldListEntries(WorldListEntry... entries) {
        if (entries == null || entries.length == 0) throw new IllegalArgumentException("world list needs entries");
        Writer out = new Writer();
        out.u8(1); // lastChunk
        out.u8(2); // update follows
        out.u8(1); // full body
        // Unique locations (preserve first-seen order).
        java.util.LinkedHashMap<String, Integer> locations = new java.util.LinkedHashMap<>();
        for (WorldListEntry e : entries) if (!locations.containsKey(e.location)) locations.put(e.location, locations.size());
        out.smart(locations.size());
        for (String name : locations.keySet()) {
            out.smart(161); // Worlds950 location flag
            out.circumfixed(name);
        }
        int min = 0, max = 0;
        for (WorldListEntry e : entries) { if (e.id < min) min = e.id; if (e.id > max) max = e.id; }
        out.smart(min); out.smart(max); out.smart(entries.length);
        int checksum = 1;
        for (WorldListEntry e : entries) {
            out.smart(e.id);
            out.u8(locations.get(e.location));
            out.i32(e.flags);
            out.smart(0);
            out.circumfixed(e.activity);
            out.circumfixed(e.host);
            checksum = 31 * checksum + Objects.hash(e.id, e.location, e.flags, e.activity, e.host);
        }
        out.i32(checksum);
        for (WorldListEntry e : entries) {
            out.smart(e.id);
            out.u16(Math.max(0, Math.min(65535, e.online)));
        }
        return packet(ServerPacket.WORLDLIST_FETCH_REPLY, out.bytes());
    }

    /**
     * First scene only: initialize one local player and no visible external players.
     * Area/hash values must come from the selected cache's verified scene configuration.
     * The native header requires wire mapSize=5; it is not the scene's width in tiles.
     *
     * @deprecated P6: replaced by {@code Native950PlayerInfo.initialScene}; kept as a wire fixture.
     */
    @Deprecated
    public static Packet initialSinglePlayerScene(int playerIndex, int x, int y, int plane,
                                                 int npcBits, int areaType, int hash1, int hash2) {
        if (playerIndex < 1 || playerIndex > 2047) throw new IllegalArgumentException("playerIndex 1..2047 required");
        coordinate(x, "x"); coordinate(y, "y");
        if (plane < 0 || plane > 3) throw new IllegalArgumentException("plane 0..3 required");
        // 30 local bits + 2046 * 20 external bits, padded to a byte boundary.
        byte[] initial = new byte[5119];
        int tileHash = (plane << 28) | (x << 14) | y;
        putBits(initial, 0, 30, tileHash);
        // Viewport.init encodes absent slots as regionHash=0 and STATIONARY.id=-1.
        // The speed occupies the top two bits of each 20-bit external record.
        for (int slot = 0; slot < 2046; slot++) putBits(initial, 30 + slot * 20, 20, 0xC0000);
        Writer out = new Writer();
        out.raw(initial);
        out.raw(sceneHeader(x >>> 3, y >>> 3, npcBits, areaType, hash1, hash2));
        return packet(ServerPacket.REBUILD_NORMAL, out.bytes());
    }

    /** Subsequent rebuilds omit the initial player bit stream; caller owns visibility state. */
    public static Packet rebuildScene(int chunkX, int chunkY, int npcBits, int areaType, int hash1, int hash2) {
        return packet(ServerPacket.REBUILD_NORMAL, sceneHeader(chunkX, chunkY, npcBits, areaType, hash1, hash2));
    }

    private static byte[] sceneHeader(int chunkX, int chunkY, int npcBits, int areaType, int hash1, int hash2) {
        if (chunkX < 0 || chunkX > 2047 || chunkY < 0 || chunkY > 2047)
            throw new IllegalArgumentException("Scene chunk coordinates must fit the 14-bit world");
        if (npcBits < 0 || npcBits > 255) throw new IllegalArgumentException("npcBits must fit a byte");
        unsignedShort(areaType, "areaType");
        // The 950 parser at 0x1400f6e50 reads a different order from 947's, not a permutation of
        // the same fields:
        //   b0..b1   chunkY, big-endian with +128 on the low byte   (0x1400f6e60)
        //   b2       mapSize, plain; anything but 5 aborts the packet (0x1400f6f8e) AND skips the
        //            GPI gate-byte clear at 0x1400f7189, so the NEXT rebuild is mis-parsed too
        //   b3       npcBits, +128                                   (0x1400f6e97)
        //   b4..b5   skipped, never read                             (0x1400f6e93)
        //   b6..b7   chunkX, plain big-endian                        (0x1400f6ea2)
        // Bytes 6..7 land in scene slot 0, the axis bounds-checked against +0x14034 and fed by
        // hash1's high 14 bits, so slot 0 is X. The axes are not interchangeable.
        Writer out = new Writer();
        out.u8(chunkY >>> 8); out.u8(chunkY + 128);
        out.u8(5);
        out.u8(npcBits + 128);
        out.u8(0); out.u8(0);
        out.u16(chunkX);
        out.u16(areaType); out.i32(hash1); out.i32(hash2);
        return out.bytes();
    }

    /**
     * @deprecated P6: replaced by the appearance block {@code Native950PlayerInfo} emits; kept as a wire fixture.
     */
    @Deprecated
    public static Packet singlePlayerAppearance(byte[] appearance) {
        Objects.requireNonNull(appearance, "appearance");
        if (appearance.length < 1 || appearance.length > 255)
            throw new IllegalArgumentException("Appearance requires 1..255 bytes");
        Writer out = new Writer();
        // Mask 0x20 on 950 (0x14012DC31), and the body is biased b ^ 0x80 because the client's
        // copy adds 0x80 to every byte (transform script 0x02 at .rdata 0x140B5FEC9).
        out.raw(new byte[] {(byte) 0xC0, 0x7F, (byte) 0xF4, 0, 0, 0x20, (byte) (appearance.length + 128)});
        byte[] biased = new byte[appearance.length];
        for (int index = 0; index < biased.length; index++)
            biased[index] = (byte) (appearance[index] ^ 0x80);
        out.raw(biased);
        return packet(ServerPacket.PLAYER_INFO, out.bytes());
    }

    /**
     * @deprecated P6: replaced by {@code Native950PlayerInfo.frame}; kept as a wire fixture.
     */
    @Deprecated
    public static Packet singlePlayerIdle() {
        return packet(ServerPacket.PLAYER_INFO, new byte[] {0, 0x7F, (byte) 0xF4});
    }

    /**
     * Replaces the local NPC list with one stationary NPC, without update masks.
     *
     * <p>Native 950 opcode 80 reads the addition record as index16, dy[npcBits],
     * immediate1, facing3, type16, plane2, mask1, dx[npcBits] (950 0x14011fd20,
     * bit reads at 950 0x14011fe08 and 0x1401200aa..0x14012017d; plan A7).
     * <b>947 opcode 12 read index16, dy, plane2, dx, type16, immediate1, facing3,
     * mask1</b> - same total width, so the 947 order still frames but silently
     * places every NPC wrong. {@code Native950NpcInfo.addRecord} carries the full
     * derivation and the failure analysis; this writer only mirrors it.
     *
     * <p>npcBits must match the most recent scene header. Offsets are from the
     * local player's position after this tick's movement. A zero retained count
     * safely replaces the old list on scene rebuilds too.
     *
     * @deprecated P6: replaced by the addition record {@code Native950NpcInfo} writes; kept as a wire fixture.
     */
    @Deprecated
    public static Packet staticNpcAdd(int index, int typeId, int dx, int dy, int plane,
                                      int npcBits, int facing) {
        if (index < 0 || index >= 65535) throw new IllegalArgumentException("NPC index must fit 0..65534");
        unsignedShort(typeId, "NPC typeId");
        if (npcBits < 1 || npcBits > 15) throw new IllegalArgumentException("NPC offset width must fit 1..15 bits");
        int limit = 1 << (npcBits - 1);
        if (dx < -limit || dx >= limit || dy < -limit || dy >= limit)
            throw new IllegalArgumentException("NPC offsets exceed the scene's signed bit width");
        if (plane < 0 || plane > 3) throw new IllegalArgumentException("NPC plane must fit 0..3");
        if (facing < 0 || facing > 7) throw new IllegalArgumentException("NPC facing must fit 0..7");
        // 8 count + 16 index + two offsets + 2 plane + 16 type + 5 flags + 16 sentinel.
        // The 950 reorder did not change the total, so the length formula is untouched.
        byte[] body = new byte[(63 + npcBits * 2 + 7) / 8];
        int offset = 8;
        putBits(body, offset, 16, index); offset += 16;
        putBits(body, offset, npcBits, dy); offset += npcBits;
        putBits(body, offset, 1, 1); offset++; // Position immediately, including re-adds.
        putBits(body, offset, 3, facing); offset += 3;
        putBits(body, offset, 16, typeId); offset += 16;
        putBits(body, offset, 2, plane); offset += 2;
        offset++; // No update mask, therefore no byte-aligned mask block.
        putBits(body, offset, npcBits, dx); offset += npcBits;
        putBits(body, offset, 16, 65535);
        return packet(ServerPacket.NPC_INFO, body);
    }

    /**
     * Requires exactly one NPC in the client's local list; keeps its existing state.
     * Retained count 1 then a clear changed bit (950 0x14011f8c9 and 0x14011f9d6).
     * The retained section did not change at 950 - only NPC_INFO's opcode moved,
     * 12 to 80 - so this body is byte identical to the 947 one.
     *
     * @deprecated P6: replaced by the retained list {@code Native950NpcInfo} writes; kept as a wire fixture.
     */
    @Deprecated
    public static Packet singleNpcRetain() {
        return packet(ServerPacket.NPC_INFO, new byte[] {1, 0});
    }

    /**
     * Zero retained NPCs and no additions removes the previous local NPC list: the
     * client resets its count at 950 0x14011f90d and re-appends nothing. No addition
     * terminator is needed because fewer than sixteen bits remain (950 0x14011fd4e).
     * Byte identical to the 947 body; only the opcode moved, 12 to 80.
     *
     * @deprecated P6: replaced by the retained list {@code Native950NpcInfo} writes; kept as a wire fixture.
     */
    @Deprecated
    public static Packet singleNpcRemove() {
        return packet(ServerPacket.NPC_INFO, new byte[] {0});
    }

    /**
     * Emits an already accepted adjacent step; this method does not route or bypass collision.
     *
     * @deprecated P6: replaced by the local movement {@code Native950PlayerInfo} writes; kept as a wire fixture.
     */
    @Deprecated
    public static Packet singlePlayerWalkStep(int dx, int dy) {
        if (dx < -1 || dx > 1 || dy < -1 || dy > 1 || (dx == 0 && dy == 0))
            throw new IllegalArgumentException("One adjacent walk step required");
        int relative = (2 << 12) | ((dx & 31) << 5) | (dy & 31);
        int bits = (0b10110 << 15) | relative;
        return packet(ServerPacket.PLAYER_INFO, new byte[] {
            (byte) (bits >>> 12), (byte) (bits >>> 4), (byte) (bits << 4), 0x7F, (byte) 0xF4
        });
    }

    /**
     * One accepted adjacent step and its appearance mask in the same PLAYER_INFO frame.
     *
     * @deprecated P6: replaced by movement plus the appearance block in one {@code Native950PlayerInfo} frame.
     */
    @Deprecated
    @SuppressWarnings("deprecation")
    public static Packet singlePlayerWalkStep(int dx, int dy, byte[] appearance) {
        Objects.requireNonNull(appearance, "appearance");
        if (appearance.length < 1 || appearance.length > 255)
            throw new IllegalArgumentException("Appearance requires 1..255 bytes");
        byte[] movement = singlePlayerWalkStep(dx, dy).payload();
        // The bit after local-update marks the pending mask (native 0x1401258A7..0x1401258C0).
        movement[0] |= 0x40;
        Writer out = new Writer();
        out.raw(movement);
        // Delegated rather than open-coded. This used to write {0, 0, 4, len+128} and the raw
        // appearance - 947's mask bit and an unbiased body - while singlePlayerAppearance next
        // door had already moved to 0x20 and b ^ 0x80. Two hand-written copies of one block is
        // how that drift happened, so there is now one: the mask encoder's own.
        out.raw(Native950PlayerMasks.encodeWithSkippedPrefix(
                Native950PlayerMasks.builder().appearance(appearance).build()));
        return packet(ServerPacket.PLAYER_INFO, out.bytes());
    }

    /** The caller may provide a separately verified body for a known server packet. */
    public static Packet packet(ServerPacket type, byte[] payload) {
        Objects.requireNonNull(type, "type"); Objects.requireNonNull(payload, "payload");
        if (type.size() >= 0 && payload.length != type.size())
            throw new IllegalArgumentException(type + " requires " + type.size() + " bytes");
        int maximum = type.size() == -1 ? 255 : 65535;
        if (payload.length > maximum) throw new IllegalArgumentException(type + " payload too long");
        return new Packet(type, payload.clone());
    }

    public static final class Packet {
        private final ServerPacket type;
        private final byte[] payload;
        private Packet(ServerPacket type, byte[] payload) { this.type = type; this.payload = payload; }
        public ServerPacket type() { return type; }
        public byte[] payload() { return payload.clone(); }
        /** Caller serializes use of its outgoing cipher, preserving order with the network write. */
        public byte[] frame(IntSupplier outgoingCipher) {
            Objects.requireNonNull(outgoingCipher, "outgoing ISAAC supplier");
            // 952 build: rewrite the 950 packet into the 952 client's opcode and layout. A packet
            // whose 952 layout is unverified is dropped here, before any cipher word is consumed.
            byte[] body = Wire952.toWire952(type.opcode(), payload);
            if (body == null) { Wire952.trace(type.name(), type.opcode(), -1, payload, null); return new byte[0]; }
            Writer out = new Writer();
            int opcode = Wire952.serverOpcode(type.opcode());
            Wire952.trace(type.name(), type.opcode(), opcode, payload, body);
            int size = Wire952.serverSize(opcode);
            if (size >= 0 && body.length != size)
                throw new IllegalStateException("952 packet " + opcode + " needs " + size + " bytes, got " + body.length);
            if (opcode >= 128) out.u8((opcode >>> 8) + 128 + outgoingCipher.getAsInt());
            out.u8(opcode + outgoingCipher.getAsInt());
            if (size == -1) out.u8(body.length);
            else if (size == -2) out.u16(body.length);
            out.raw(body);
            return out.bytes();
        }
    }

    private static void coordinate(int n, String field) {
        if (n < 0 || n > 16383) throw new IllegalArgumentException(field + " must fit 14 bits");
    }
    private static void unsignedShort(int n, String field) {
        if (n < 0 || n > 65535) throw new IllegalArgumentException(field + " must fit an unsigned short");
    }
    private static void putBits(byte[] out, int offset, int count, int value) {
        for (int bit = count - 1; bit >= 0; bit--, offset++)
            if (((value >>> bit) & 1) != 0) out[offset >>> 3] |= 1 << (7 - (offset & 7));
    }

    private static final class Writer {
        private final ByteArrayOutputStream out = new ByteArrayOutputStream();
        void u8(int n) { out.write(n); }
        void u16(int n) { u8(n >>> 8); u8(n); }
        void u24(int n) { u8(n >>> 16); u8(n >>> 8); u8(n); }
        void i32(int n) { u8(n >>> 24); u8(n >>> 16); u8(n >>> 8); u8(n); }
        void raw(byte[] bytes) { out.write(bytes, 0, bytes.length); }
        /** RS "smart short": one byte for 0..127, else a big-endian u16 of value+32768. */
        void smart(int value) {
            if (value < 0 || value > 32767) throw new IllegalArgumentException("Smart short must fit 0..32767");
            if (value < 128) u8(value); else u16(value + 32768);
        }
        /** A leading NUL, then {@link #string}, matching the client's "null-circumfixed string". */
        void circumfixed(String value) { u8(0); string(value); }
        void string(String value) {
            if (value.indexOf('\0') >= 0) throw new IllegalArgumentException("Embedded NUL in client string");
            // Fold common Unicode punctuation quest authors paste from wiki/docs (em dash, arrows, …)
            // into ASCII so dialogue cannot isolate a whole quest module at runtime.
            value = foldCp1252(value);
            try {
                ByteBuffer encoded = Charset.forName("windows-1252").newEncoder()
                        .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
                        .encode(CharBuffer.wrap(value));
                while (encoded.hasRemaining()) u8(encoded.get());
                u8(0);
            } catch (CharacterCodingException ex) {
                throw new IllegalArgumentException("Client string is not representable in CP1252", ex);
            }
        }
        byte[] bytes() { return out.toByteArray(); }
    }

    /**
     * Maps wiki/editor punctuation that Java's {@code windows-1252} encoder rejects onto ASCII stand-ins.
     * Keeps dialogue and IF_SETTEXT from crashing quest modules when a source file still has an em dash.
     */
    static String foldCp1252(String value) {
        if (value == null || value.isEmpty()) return value;
        StringBuilder out = null;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            String rep = null;
            switch (c) {
                case '\u2014': case '\u2013': rep = "-"; break; // em/en dash
                case '\u2018': case '\u2019': rep = "'"; break; // curly single
                case '\u201C': case '\u201D': rep = "\""; break; // curly double
                case '\u2026': rep = "..."; break; // ellipsis
                case '\u2192': rep = "->"; break; // right arrow
                case '\u2022': rep = "-"; break; // bullet
                case '\u00A0': rep = " "; break; // nbsp
                case '\u2248': rep = "~"; break; // approximately
                case '\uFFFD': case '\u200B': case '\uFEFF': rep = ""; break;
                default: break;
            }
            if (rep == null) {
                if (out != null) out.append(c);
                continue;
            }
            if (out == null) {
                out = new StringBuilder(value.length());
                out.append(value, 0, i);
            }
            out.append(rep);
        }
        return out == null ? value : out.toString();
    }

    private Native950Packets() { }
}
