package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.Entity;
import com.rs.game.Graphics;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * TOP50 #10, stream {@code projectiles}: the per-creature attack projectile, as data.
 *
 * <p>Round 2 derived the packet - 950 opcode 114, twenty bytes, walked out of the client's own
 * parser (see {@code Native950Protocol.ServerPacket.MAP_PROJANIM} and
 * {@code reports/r2-combat2-projanim-evidence.md}) - and then refused to emit it, because no
 * creature's projectile <i>graphic id</i> could be verified: the NPC definitions publish none
 * (measured over all 119 parameters on 7,822 attackable definitions) and a stale 910 id landing on
 * a valid 950 graphic definition proves nothing, since the graphic index defines every id in
 * range.</p>
 *
 * <p>This round found the id elsewhere in the same cache. RS3 parameter <b>2940</b> is the
 * projectile graphic, which the inherited engine already reads as such in two independent places
 * ({@code content/com/rs/game/player/combat/PlayerCombat.java:508} for a ranged weapon's
 * ammunition and {@code :1731} for a spell), and on this revision <b>752 item definitions and 26
 * spell structs carry it</b> - each one NAMED, in {@code dumps/items.txt} or in the struct's own
 * name parameter 2794. So a creature whose weapon or ammunition the RS3 wiki names by name
 * inherits a cache-published, name-checked projectile id with nothing guessed.</p>
 *
 * <p>A row therefore ships only where at least TWO independent sources agree - the cache publishes
 * the id on a named carrier (pinned, re-read at startup), the wiki says in prose which weapon,
 * ammunition or SPELL this creature attacks with, and where it exists the inherited 910-era
 * {@code combatDefs.json} row carries the same number - <b>and the assignment is determinate</b>:
 * exactly one of the attacks the sources name may be an attack this revision publishes a graphic
 * for. Where the wiki names two candidates and does not say which creature id uses which, the row
 * is refused rather than guessed. The Varrock stone-circle dark wizards are the exception that
 * the drawn weapon settles: 8871 and 8872 wear a Staff of water, so their one published spell
 * graphic is Confuse (struct 14739, 2940 = 103, 2933 = 104), and 8873 wears a Staff of earth, so
 * its graphic is Weaken (struct 14745, 106 / 107). Water Strike and Earth Strike still publish
 * no projectile. 8874, the necromancy variant, names no spell and stays without one. Every other
 * creature keeps landing hits with no projectile,
 * exactly as before. Adding one later is a line in
 * {@code resources/native950/projectiles-950.tsv} plus its pins, not code.</p>
 *
 * <p>Round 4 widened the carrier from a named item to a named item <i>or</i> a named spell struct
 * (cache index 22), which is the route for a caster: a magic creature's projectile is its spell's.
 * A spell struct also publishes the spell's impact graphic in parameter 2933 and its cast graphic
 * in 2920, and a row carries both when the struct has them - the impact goes out on the target's
 * own update mask through {@link Native950PlayerEffects}. The elemental combat spells
 * (Air/Water/Earth/Fire Strike, Bolt, Blast, Wave, Surge) publish <b>none</b> of the three on this
 * revision, so a creature whose only named attack is one of those keeps drawing nothing; see
 * {@code reports/r4-projectiles2-2026-09-21.md}.</p>
 *
 * <p>Table: {@code resources/native950/projectiles-950.tsv}.
 * Pins: {@code resources/native950/projectiles-950.properties}.
 * Trail: {@code reports/r3-projectiles-2026-09-21.md}.</p>
 */
public final class Native950Projectiles {

    private Native950Projectiles() { }

    /**
     * Flight geometry. These are the inherited engine's own numbers for an ordinary creature
     * ranged attack - {@code npc/com/rs/game/npc/combat/Default.java:38} and
     * {@code KarilCombat.java:29} both call
     * {@code World.sendProjectile(npc, target, projectile, 41, 16, 41, 35, 16, 0)} - so start
     * height 41, end height 16, speed 41 and a launch delay of 35 client cycles. The duration is
     * the legacy encoder's own formula, {@code distance*30/(speed/10) + delay}
     * ({@code core/com/rs/network/packet/PacketDispatcher.java:720}), where {@code distance} is
     * that encoder's own {@code Utils.getDistance} - the floored EUCLIDEAN distance
     * ({@code game/com/rs/utils/Utils.java:772}), not the Chebyshev tile count, so a diagonal
     * shot is in the air longer than a straight one spanning the same number of tiles.
     */
    public static final int START_HEIGHT = 41, END_HEIGHT = 16, SPEED = 41, LAUNCH_DELAY = 35;

    /**
     * The angle byte - the legacy layout's {@code curve} - is written as 255, the one value that
     * says "no angle": the parser reads it at 0x140114860 and folds 255 to -1 at 0x140114874, and
     * the effect constructor turns any value it is given into {@code value * 2pi/256} radians at
     * [effect+0xac] (0x140132730), so only 255 can produce a negative one. Corrected by the
     * verification pass: the constructor's own {@code cmp eax, 0xff} default at 0x14013271f is
     * unreachable from this packet, because the parser has already folded 0xff to -1; the -1 lands
     * as -0.0245437f rather than the -1.0f that branch loads. The engine's own creature call
     * passes curve 16 ({@code Default.java:38}); its unit on this revision is not derived, so it
     * is deliberately not sent.
     */
    public static final int DEFAULT_ANGLE = 255;

    /**
     * The slope field - the legacy layout's {@code creatorSize*64 + startDistanceOffset*64} - is
     * written as 0. The parser multiplies it by four before use (0x140114972) against a
     * 512-world-units-per-tile scale, so the legacy 64 of a size-1 creature is half a tile of
     * start-distance offset; that unit was not derived, so 0 (no offset, the shot starting exactly
     * on the shooter's face tile) is the only unambiguous value, and it is what the engine's own
     * spell path passes ({@code PlayerCombat.java:1740} passes 0/0).
     */
    public static final int SLOPE = 0;

    /**
     * The lock-on field is written as 0, "no lock-on": the value the legacy encoder writes when it
     * has no receiver. The 24-bit encoding of a <i>negative</i> player reference is not derived
     * (947 wrote it in sixteen bits), and a projectile with no lock-on flies to the destination
     * tile the packet carries, which this writer sets to the target's tile at launch.
     */
    public static final int NO_LOCK_ON = 0;

    /**
     * The impact graphic's height. The inherited engine's own spell path builds the hit graphic as
     * {@code new Graphics(spellData.getIntValue(2933), 0, spellData.getIntValue(2878) <= 1 ? 96 :
     * spellData.getIntValue(2878))} ({@code PlayerCombat.java:1738}); neither shipped struct
     * carries 2878, so both take that path's own 96.
     */
    public static final int IMPACT_HEIGHT = 96;

    /**
     * One shipped creature row.
     *
     * <p>The carrier is the cache definition that publishes the graphic in RS3 parameter 2940:
     * either a named ITEM (a ranged creature's weapon or ammunition, index 19) or a named spell
     * STRUCT (a caster's spell, index 22). A struct carrier may also publish the spell's impact
     * graphic in 2933 and its cast graphic in 2920; an item never does, and a row that has neither
     * carries {@link #impact} / {@link #cast} as 0.</p>
     */
    public static final class Row {
        /** Carrier kinds, as the table's fourth column spells them. */
        public static final String ITEM = "item", STRUCT = "struct";

        public final int npcId, projectile, carrierId, impact, cast;
        public final String npcName, carrierKind, carrierName, wikiPage, wikiSentence;
        Row(int npcId, String npcName, int projectile, String carrierKind, int carrierId,
                String carrierName, int impact, int cast, String wikiPage, String wikiSentence) {
            this.npcId = npcId; this.npcName = npcName; this.projectile = projectile;
            this.carrierKind = carrierKind; this.carrierId = carrierId; this.carrierName = carrierName;
            this.impact = impact; this.cast = cast;
            this.wikiPage = wikiPage; this.wikiSentence = wikiSentence;
        }
        /** True when the carrier is a named spell struct rather than a named item. */
        public boolean spell() { return STRUCT.equals(carrierKind); }
    }

    /** The emitted twenty-byte body's meaningful fields, for tests and for the acceptance program. */
    public static final class Shot {
        public final int zoneDeltaX, zoneDeltaY, plane, offsetX, offsetY, deltaX, deltaY;
        public final int graphic, startHeight, endHeight, startTime, endTime;
        Shot(int zoneDeltaX, int zoneDeltaY, int plane, int offsetX, int offsetY, int deltaX, int deltaY,
                int graphic, int startHeight, int endHeight, int startTime, int endTime) {
            this.zoneDeltaX = zoneDeltaX; this.zoneDeltaY = zoneDeltaY; this.plane = plane;
            this.offsetX = offsetX; this.offsetY = offsetY; this.deltaX = deltaX; this.deltaY = deltaY;
            this.graphic = graphic; this.startHeight = startHeight; this.endHeight = endHeight;
            this.startTime = startTime; this.endTime = endTime;
        }
    }

    private static final Map<Integer, Row> ROWS;
    static {
        Map<Integer, Row> rows = new LinkedHashMap<Integer, Row>();
        try (InputStream in = Native950Projectiles.class.getResourceAsStream("/native950/projectiles-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing 950 projectile table");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] p = line.split("\t", -1);
                if (p.length != 10) throw new IllegalStateException("Malformed 950 projectile row: " + line);
                int npcId = Integer.parseInt(p[0]);
                int projectile = Integer.parseInt(p[2]);
                String carrierKind = p[3];
                int carrierId = Integer.parseInt(p[4]);
                int impact = optional(p[6]), cast = optional(p[7]);
                if (npcId <= 0 || projectile <= 0 || projectile >= 0xffff || carrierId <= 0)
                    throw new IllegalStateException("Out of range 950 projectile row: " + line);
                if (!Row.ITEM.equals(carrierKind) && !Row.STRUCT.equals(carrierKind))
                    throw new IllegalStateException("Unknown 950 projectile carrier kind: " + line);
                if (impact < 0 || impact >= 0xffff || cast < 0 || cast >= 0xffff)
                    throw new IllegalStateException("Out of range 950 projectile graphic: " + line);
                if ((impact > 0 || cast > 0) && !Row.STRUCT.equals(carrierKind))
                    throw new IllegalStateException("Only a spell struct publishes cast/impact graphics: " + line);
                if (p[1].isEmpty() || p[5].isEmpty() || p[8].isEmpty() || p[9].isEmpty())
                    throw new IllegalStateException("950 projectile row without its evidence: " + line);
                if (rows.put(Integer.valueOf(npcId), new Row(npcId, p[1], projectile, carrierKind, carrierId,
                        p[5], impact, cast, p[8], p[9])) != null)
                    throw new IllegalStateException("Duplicate 950 projectile row for " + npcId);
            }
        } catch (IOException broken) {
            throw new IllegalStateException(broken);
        }
        ROWS = Collections.unmodifiableMap(rows);
    }

    /** A "-" column is "this revision publishes none", which is 0, not a parse failure. */
    private static int optional(String column) {
        return "-".equals(column) || column.isEmpty() ? 0 : Integer.parseInt(column);
    }

    private static volatile Object verifiedStore;
    private static volatile Properties pins;

    /** Every shipped row, in table order. */
    public static Map<Integer, Row> rows() { return ROWS; }

    /** The row for this creature, or null when it has no verified projectile. */
    public static Row row(int npcId) { return ROWS.get(Integer.valueOf(npcId)); }

    /**
     * The creature's attack projectile graphic id, or 0 when no row verifies one. This is the
     * per-row optional projectile {@link Native950NpcCombatProfile#attackProjectile()} exposes.
     */
    public static int graphicFor(int npcId) {
        Row row = ROWS.get(Integer.valueOf(npcId));
        return row == null ? 0 : row.projectile;
    }

    /** The creature's verified impact graphic, drawn on the target, or 0 when none is published. */
    public static int impactFor(int npcId) {
        Row row = ROWS.get(Integer.valueOf(npcId));
        return row == null ? 0 : row.impact;
    }

    /**
     * Re-reads every definition the table depends on against the running cache: the creature's raw
     * index-18 definition and its name; the carrier's raw definition (index 19 for an item, index
     * 22 for a spell struct), its name and its parameter 2940, plus 2933/2920 where the row claims
     * an impact or cast graphic; and the raw index-21 definitions of the projectile and impact
     * graphics themselves. If any of them moved, the row has lost the evidence that put it there
     * and the feature refuses to start rather than send a number it can no longer justify.
     */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("950 projectiles require the paired read-only cache");
        if (verifiedStore == Cache.STORE) return;
        if (pins == null) {
            Properties loaded = new Properties();
            try (InputStream in = Native950Projectiles.class
                    .getResourceAsStream("/native950/projectiles-950.properties")) {
                if (in == null) throw new IllegalStateException("Missing projectiles-950 pins");
                loaded.load(in);
            } catch (IOException broken) { throw new IllegalStateException(broken); }
            pins = loaded;
        }
        for (Row row : ROWS.values()) {
            String npcPin = pins.getProperty("npc." + row.npcId);
            if (npcPin == null) throw new IllegalStateException("Missing projectiles-950 pin for NPC " + row.npcId);
            byte[] npcRaw = Cache.STORE.getIndexes()[18].getFile(row.npcId >>> 7, row.npcId & 127);
            if (npcRaw == null || !npcPin.equals(hash(npcRaw)))
                throw new IllegalStateException("Changed 950 projectile creature definition " + row.npcId);
            NPCDefinitions npc = NPCDefinitions.getNPCDefinitions(row.npcId);
            if (npc == null || npc.name == null || !npc.name.trim().equals(row.npcName))
                throw new IllegalStateException("Renamed 950 projectile creature " + row.npcId);
            String carrierPin = pins.getProperty(row.carrierKind + "." + row.carrierId);
            if (carrierPin == null)
                throw new IllegalStateException("Missing projectiles-950 pin for " + row.carrierKind + " " + row.carrierId);
            byte[] carrierRaw = row.spell()
                    ? Cache.STORE.getIndexes()[22].getFile(row.carrierId / 32, row.carrierId & 31)
                    : Cache.STORE.getIndexes()[19].getFile(row.carrierId >>> 8, row.carrierId & 255);
            if (carrierRaw == null || !carrierPin.equals(hash(carrierRaw)))
                throw new IllegalStateException("Changed 950 projectile carrier definition " + row.carrierId);
            if (row.spell()) {
                RS3GeneralRequirementMap spell = RS3GeneralRequirementMap.getMap(row.carrierId);
                Map<Long, Object> values = spell == null ? null : spell.getValues();
                if (values == null || !row.carrierName.equals(values.get(Long.valueOf(2794))))
                    throw new IllegalStateException("Renamed 950 projectile spell " + row.carrierId);
                requirePublished(values.get(Long.valueOf(2940)), row.projectile, "spell", row.carrierId, 2940);
                requirePublished(values.get(Long.valueOf(2933)), row.impact, "spell", row.carrierId, 2933);
                requirePublished(values.get(Long.valueOf(2920)), row.cast, "spell", row.carrierId, 2920);
            } else {
                ItemDefinitions item = ItemDefinitions.getItemDefinitions(row.carrierId);
                if (item == null || item.name == null || !item.name.trim().equals(row.carrierName))
                    throw new IllegalStateException("Renamed 950 projectile carrier " + row.carrierId);
                requirePublished(item.clientScriptData == null ? null
                        : item.clientScriptData.get(Integer.valueOf(2940)), row.projectile, "item", row.carrierId, 2940);
            }
            // The graphics themselves: a projectile the client cannot resolve draws nothing, and an
            // impact graphic goes out through the spotanim mask, so both are pinned by their own raw
            // index-21 definition rather than trusted to stay where the carrier says they are.
            verifyGraphic(row.projectile, row.npcId);
            if (row.impact > 0) verifyGraphic(row.impact, row.npcId);
            if (row.cast > 0) verifyGraphic(row.cast, row.npcId);
        }
        verifiedStore = Cache.STORE;
    }

    /** A published parameter must equal the row exactly; "the row says none" means "absent". */
    private static void requirePublished(Object published, int expected, String kind, int carrierId, int parameter) {
        int actual = published instanceof Integer ? ((Integer) published).intValue() : 0;
        if (actual != expected)
            throw new IllegalStateException("950 " + kind + " " + carrierId + " no longer publishes "
                    + expected + " in parameter " + parameter + "; got " + published);
    }

    private static void verifyGraphic(int graphic, int npcId) {
        String pin = pins.getProperty("graphic." + graphic);
        if (pin == null) throw new IllegalStateException("Missing projectiles-950 pin for graphic " + graphic);
        byte[] raw = Cache.STORE.getIndexes()[21].getFile(graphic >>> 8, graphic & 255);
        if (raw == null || !pin.equals(hash(raw)))
            throw new IllegalStateException("Changed 950 graphic definition " + graphic + " for creature " + npcId);
    }

    /**
     * The flight for one shot, in the fields the packet carries. Pure: it reads only the tiles and
     * the viewer's loaded scene origin, and returns null when the shot cannot be expressed in this
     * viewer's scene (different plane, start tile outside the scene, or a tile delta that does not
     * fit a signed byte - a projectile is a zone packet and has no way to say either).
     */
    public static Shot shot(WorldTile from, WorldTile to, WorldTile sceneOrigin, int graphic) {
        return shot(from,to,sceneOrigin,graphic,-1,-1);
    }

    /** Explicit client-cycle timing for an ability whose hit owner already scheduled arrival.
     * The paired packet uses unsigned16-bit cycle offsets. Heights/arc keep the documented
     * inherited geometry; timing alone does not assert retail pixel-identical trajectories. */
    public static Shot shot(WorldTile from,WorldTile to,WorldTile sceneOrigin,int graphic,int startCycles,int endCycles) {
        if (from == null || to == null || sceneOrigin == null) return null;
        boolean timed=startCycles!=-1||endCycles!=-1;
        if(timed&&(startCycles<0||endCycles<startCycles||endCycles>65535))return null;
        if (from.getPlane() != to.getPlane()) return null;
        int baseX = sceneOrigin.getX(), baseY = sceneOrigin.getY();
        int size = Native950Packets.SCENE_SIZE;
        if (from.getX() < baseX || from.getY() < baseY
                || from.getX() >= baseX + size || from.getY() >= baseY + size) return null;
        int deltaX = to.getX() - from.getX(), deltaY = to.getY() - from.getY();
        if (deltaX < -128 || deltaX > 127 || deltaY < -128 || deltaY > 127) return null;
        int zoneDeltaX = (from.getX() - baseX) >> 3, zoneDeltaY = (from.getY() - baseY) >> 3;
        if (zoneDeltaX < -128 || zoneDeltaX > 127 || zoneDeltaY < -128 || zoneDeltaY > 127) return null;
        // Utils.getDistance, the metric the legacy encoder's duration line uses: floored
        // Euclidean, not the Chebyshev tile count. A 3,3 diagonal is four tiles of flight, not
        // three, and takes 65 cycles rather than 57.
        int distance = (int) Math.sqrt((double) deltaX * deltaX + (double) deltaY * deltaY);
        int endTime = LAUNCH_DELAY + distance * 30 / Math.max(1, SPEED / 10);
        return new Shot(zoneDeltaX, zoneDeltaY, from.getPlane(), from.getX() & 7, from.getY() & 7,
                deltaX, deltaY, graphic, START_HEIGHT, END_HEIGHT,timed?startCycles:LAUNCH_DELAY,timed?endCycles:endTime);
    }

    /** The pair of packets one shot is: the zone selection, then the projectile itself. */
    public static Native950Packets.Packet[] frames(Shot shot) {
        if (shot == null) throw new IllegalArgumentException("No shot to encode");
        return new Native950Packets.Packet[] {
                Native950Packets.zonePartialFollows(shot.zoneDeltaX, shot.zoneDeltaY, shot.plane),
                Native950Packets.mapProjAnim(shot.offsetX, shot.offsetY, shot.deltaX, shot.deltaY,
                        NO_LOCK_ON, shot.graphic, shot.startHeight, shot.endHeight,
                        shot.startTime, shot.endTime, DEFAULT_ANGLE, SLOPE)
        };
    }

    /**
     * Sends one creature's attack projectile to every native player who can already see the
     * shooter's scene. The shot leaves the creature's face coordinate - the tile the legacy
     * encoder starts a creature projectile from - and lands on the target's tile.
     *
     * @return the number of viewers the projectile actually reached
     */
    public static int emit(NPC shooter, Entity target, int graphic) {
        if (shooter == null || target == null || graphic <= 0 || graphic >= 0xffff) return 0;
        impact(shooter, target);
        return launch(shooter,target,graphic);
    }

    /** Launch only; the combat owner applies impact graphics at arrival. */
    public static int launch(Entity shooter,Entity target,int graphic) {
        return launch(shooter,target,graphic,-1,-1);
    }
    public static int launch(Entity shooter,Entity target,int graphic,int startCycles,int endCycles) {
        if(shooter==null||target==null||graphic<=0||graphic>=0xffff)return 0;
        int size = Math.max(1, shooter.getSize());
        WorldTile from = new WorldTile(shooter instanceof NPC?((NPC)shooter).getCoordFaceX(size):shooter.getX(), shooter instanceof NPC?((NPC)shooter).getCoordFaceY(size):shooter.getY(), shooter.getPlane());
        WorldTile to = new WorldTile(target.getX(), target.getY(), target.getPlane());
        int sent = 0;
        for (int regionId : shooter.getMapRegionsIds()) {
            Region region = World.getRegions().get(Integer.valueOf(regionId));
            if (region == null) continue;
            List<Integer> indexes = region.getPlayerIndexes();
            if (indexes == null) continue;
            for (Integer index : indexes) {
                Player viewer = World.getPlayers().get(index.intValue());
                if (viewer == null || viewer.hasFinished() || !viewer.isNative950()) continue;
                if(!visibleTo(viewer,shooter)||!visibleTo(viewer,target))continue;
                if (sendTo(viewer, from, to, graphic,startCycles,endCycles)) sent++;
            }
        }
        return sent;
    }
    private static boolean visibleTo(Player viewer,Entity actor){
        if(actor instanceof NPC)return Native950QuestNpcs.visible(viewer,(NPC)actor);
        return !(actor instanceof Player)||Native950Instances.of(viewer)==Native950Instances.of((Player)actor);
    }

    /**
     * A spell-cast creature's IMPACT graphic, the one the cache publishes on its spell in
     * parameter 2933 - the burst the client draws on the target, not the thing that flies. It
     * leaves as an ordinary spot-animation on the target's own update mask, the route
     * {@link Native950PlayerEffects} already verifies definition by definition, so a graphic whose
     * 910/950 identity was never established is refused there rather than sent.
     *
     * <p>A ranged creature's ammunition publishes no 2933 and gets nothing. Like the hitsplat, the
     * impact is applied on the launch tick rather than on arrival, because the engine resolves a
     * creature's swing on the launch tick and no clock unit has been assigned to the hit mask's
     * delay field - see the limits in the report.</p>
     *
     * <p>{@link #emit} calls this BEFORE it tries to express the flight, so the burst is applied
     * whether or not the projectile packet goes out: the spell lands on the target either way, and
     * the scene guards below refuse an <i>encoding</i>, not a hit. Stated because it bounds the
     * live diagnostic - "impact but no projectile" does not on its own prove the client read the
     * packet's graphic field, only that the server reached this line.</p>
     *
     * @return the impact graphic that was applied, or 0 when the row publishes none
     */
    public static int impact(NPC shooter, Entity target) {
        if (shooter == null || !(target instanceof Player)) return 0;
        Row row = ROWS.get(Integer.valueOf(shooter.getId()));
        if (row == null || row.impact <= 0) return 0;
        ((Player) target).setNextGraphics(new Graphics(row.impact, 0, IMPACT_HEIGHT));
        return row.impact;
    }

    /** One viewer's copy of the shot; false when this viewer's scene cannot carry it. */
    public static boolean sendTo(Player viewer, WorldTile from, WorldTile to, int graphic) {
        return sendTo(viewer,from,to,graphic,-1,-1);
    }
    public static boolean sendTo(Player viewer,WorldTile from,WorldTile to,int graphic,int startCycles,int endCycles) {
        if (viewer == null) return false;
        WorldTile loaded = viewer.getLastLoadedMapRegionTile();
        if (loaded == null || viewer.getPlane() != from.getPlane()) return false;
        Channel channel = viewer.getRealChannel();
        if (!Native950PacketDispatcher.isTransportAttached(channel)) return false;
        int width = Native950Packets.SCENE_SIZE;
        WorldTile origin = new WorldTile((loaded.getChunkX() - (width >> 4)) << 3,
                (loaded.getChunkY() - (width >> 4)) << 3, from.getPlane());
        Shot shot = shot(from, to, origin, graphic,startCycles,endCycles);
        if (shot == null) return false;
        for (Native950Packets.Packet packet : frames(shot)) channel.write(packet);
        return true;
    }

    private static String hash(byte[] data) {
        try {
            StringBuilder out = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) out.append(String.format("%02x", b & 255));
            return out.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
}
