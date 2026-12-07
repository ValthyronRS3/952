package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.npc.combat.NPCCombatDefinition;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950PlayerMasks;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * TOP50 stream {@code projectiles} (#10): a ranged creature's attack actually draws a projectile.
 *
 * <p>Part A audits the shipped table against the running cache: every creature and every carrier
 * item still hashes to its pin and still carries its name, every carrier still publishes the
 * projectile in parameter 2940, and the inherited authored row still carries the same number and
 * types the creature RANGE. Part B lands one creature on the encrypted wire and decodes the two
 * emitted frames with a reader transcribed from the client's own parser walk - never by calling
 * the writer - checking the zone selection, the start tile inside that zone, the tile deltas to
 * the target, the graphic, the heights, the launch delay and the duration, and that the swing's
 * hit is the same swing. Part E does the same for a CASTER, whose projectile comes from the spell struct the wiki
 * names rather than from an item, and also proves the spell's own impact graphic (parameter 2933)
 * reaching the target's update mask. Part C is the negative control: an ordinary creature with no verified id
 * emits no projectile frame at all. Part D proves the scene guards - a different plane and a start
 * tile outside the viewer's scene both refuse rather than encode a wrong zone.</p>
 *
 * <p>No listeners, no authentication, no account files (the session's save store is a temporary
 * directory). Run with {@code -Dvalthyron.native.verifyCache=true}; the second argument (optional)
 * is a staged data root.</p>
 */
public final class Native950ProjectilesAcceptance {
    private static int checks, frames, admittedRows, refusedRows;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }

    /**
     * The distance the legacy encoder's duration line measures - {@code Utils.getDistance}
     * ({@code game/com/rs/utils/Utils.java:772}), the floored Euclidean distance, NOT the
     * Chebyshev tile count. Transcribed here so the expected flight time stays independent of
     * {@link Native950Projectiles}' own arithmetic.
     */
    private static int legacyDistance(int deltaX, int deltaY) {
        return (int) Math.sqrt(Math.pow(deltaX, 2) + Math.pow(deltaY, 2));
    }

    /**
     * The wire fixture: Chaos dwarf hand cannoneer 8776. Its projectile 2143 is published by
     * exactly ONE item on the whole revision - 15243 "Hand cannon shot" - and the wiki names that
     * ammunition on the creature's own page, so it is the least ambiguous row in the table. It is
     * also authored aggressive, so it engages without the player having to attack it first.
     */
    private static final int CANNONEER = 8776;
    /**
     * The caster fixture: Fire wizard 2709, one of the four elemental wizards that stand together
     * northwest of Port Sarim. The RS3 wiki names both of its spells - "the fire wizard can cast
     * Fire Strike and a pre-EoC version of Weaken" - and exactly one of them, Weaken, is a spell
     * this revision publishes a projectile for (struct 14745, parameter 2940 = 106, 2933 = 107),
     * so the assignment is determinate rather than a choice between two candidates.
     */
    private static final int CASTER = 2709;
    /** The negative control: an ordinary creature the table does not cover. */
    private static final int CONTROL = 12353;

    public static void main(String[] args) throws Exception {
        check(args.length >= 1, "Usage: Native950ProjectilesAcceptance <950-flat-cache-directory> [data-root]");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        if (args.length > 1) com.rs.utils.DataPaths.install(Paths.get(args[1]));
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        Native950Projectiles.verifyCacheBindings();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(900, TimeUnit.SECONDS);
        System.out.println("PASS projectiles: " + checks + " checks, " + frames
                + " independently decoded projectile frames; all " + Native950Projectiles.rows().size()
                + " shipped rows re-verify against the cache pins and the authored table, a ranged"
                + " creature's projectile leaves on the encrypted wire with the graphic its named"
                + " ammunition publishes in parameter 2940 and a caster's with the graphic its named"
                + " spell struct publishes there (plus that spell's parameter-2933 impact on the"
                + " target), an unlisted creature emits none, and a shot the viewer's scene"
                + " cannot carry is refused rather than encoded into the wrong zone.");
        System.out.println("LIMIT: the projectile leaves on the swing and the hitsplat and impact"
                + " graphic are applied when that flight arrives; Native950Hits still pins the hit mask's"
                + " delay field to 0, so the splat has no further client delay. The lock-on field is"
                + " written as 0 because the 24-bit encoding of a negative player reference is not"
                + " derived, so the projectile flies to the target's tile at launch instead of following"
                + " a moving target.");
    }

    private static void run() {
        try {
            Path directory = Files.createTempDirectory("native950-projectiles");
            tableMatchesTheCacheAndTheAuthoredRows();
            projectileLeavesOnTheWire(directory);
            casterFiresItsSpellsProjectileAndImpact(directory);
            stoneCircleDarkWizards(directory);
            unlistedCreatureEmitsNothing(directory);
            sceneGuardsRefuseRatherThanGuess();
        } catch (Exception failure) {
            throw failure instanceof RuntimeException ? (RuntimeException) failure : new RuntimeException(failure);
        }
    }

    // --------------------------------------------------------------------- Part A

    static void tableMatchesTheCacheAndTheAuthoredRows() {
        check(!Native950Projectiles.rows().isEmpty(), "The projectile table must not be empty");
        for (Native950Projectiles.Row row : Native950Projectiles.rows().values()) {
            NPCDefinitions npc = NPCDefinitions.getNPCDefinitions(row.npcId);
            check(npc != null && npc.name != null && npc.name.trim().equals(row.npcName),
                    "Creature " + row.npcId + " is not named " + row.npcName);
            // Source 1, the cache: the carrier still publishes the row's numbers under its own name.
            // A ranged creature's carrier is a named ITEM (its weapon or ammunition); a caster's is
            // a named SPELL STRUCT, which also publishes the impact graphic in 2933 and the cast
            // graphic in 2920. "The row claims none" is checked as strictly as a claimed value.
            if (row.spell()) {
                RS3GeneralRequirementMap spell = RS3GeneralRequirementMap.getMap(row.carrierId);
                Map<Long, Object> values = spell == null ? null : spell.getValues();
                check(values != null && row.carrierName.equals(values.get(Long.valueOf(2794))),
                        "Struct " + row.carrierId + " is not the spell named " + row.carrierName);
                publishes(values.get(Long.valueOf(2940)), row.projectile, "spell", row.carrierId, 2940);
                publishes(values.get(Long.valueOf(2933)), row.impact, "spell", row.carrierId, 2933);
                publishes(values.get(Long.valueOf(2920)), row.cast, "spell", row.carrierId, 2920);
                // The impact leaves on the target's own update mask, so it must be a graphic that
                // route accepts; a projectile never goes that way and is not required to be.
                check(row.impact == 0 || Native950PlayerEffects.isVerifiedGraphic(row.impact),
                        "Impact graphic " + row.impact + " is not a verified 950 spot-animation");
            } else {
                ItemDefinitions item = ItemDefinitions.getItemDefinitions(row.carrierId);
                check(item != null && item.name != null && item.name.trim().equals(row.carrierName),
                        "Item " + row.carrierId + " is not named " + row.carrierName);
                publishes(item.clientScriptData == null ? null
                        : item.clientScriptData.get(Integer.valueOf(2940)), row.projectile, "item", row.carrierId, 2940);
                check(row.impact == 0 && row.cast == 0,
                        "An item carrier publishes no cast or impact graphic; " + row.npcId + " claims one");
            }
            // Source 3 where it exists: the inherited authored row. It must not CONTRADICT the row.
            // A caster's authored row carries no projectile at all (the 910 data has none for a
            // spell-cast creature), so agreement is asserted only where a number is authored, and
            // the style the row expects is asserted either way.
            NPCCombatDefinition authored = NPCCombatDefinitionsDataParser.getDefinitions().get(row.npcId);
            check(authored != null, "No authored combat row for " + row.npcId);
            check(authored.getAttackProjectile() <= 0 || authored.getAttackProjectile() == row.projectile,
                    "Authored row for " + row.npcId + " carries projectile " + authored.getAttackProjectile()
                            + ", not " + row.projectile);
            int expectedStyle = row.spell() ? Native950CombatStyles.MAGIC : Native950CombatStyles.RANGED;
            check(authored.getAttackStyle() == expectedStyle,
                    "A " + (row.spell() ? "spell" : "ammunition") + " row must be an authored "
                            + (row.spell() ? "MAGE" : "RANGE") + " creature; " + row.npcId
                            + " is style " + authored.attackStyle);
            // The catalogue admits a creature only when its authored stats are usable; a row whose
            // creature the catalogue refuses for unrelated reasons carries its projectile as data
            // and simply never gets to fire it. That must degrade, not throw.
            Native950NpcCombatCatalog.Resolution resolution = Native950NpcCombatCatalog.inspectRunningCache(row.npcId);
            if (resolution.profile == null) {
                refusedRows++;
                System.out.println("ROW " + row.npcId + " " + row.npcName + ": projectile " + row.projectile
                        + " verified, but the combat catalogue refuses the creature (" + resolution.reason
                        + "), so it never fires today.");
                continue;
            }
            admittedRows++;
            check(resolution.profile.attackStyle == expectedStyle,
                    "A projectile row must keep its authored reach; " + row.npcId
                            + " is style " + resolution.profile.attackStyle);
            check(resolution.profile.attackProjectile() == row.projectile,
                    "The profile did not carry the row's projectile for " + row.npcId);
            check(Native950Projectiles.impactFor(row.npcId) == row.impact,
                    "The impact lookup did not carry the row's graphic for " + row.npcId);
            System.out.println("ROW " + row.npcId + " " + row.npcName + ": projectile " + row.projectile
                    + (row.impact > 0 ? " (impact " + row.impact + ")" : "") + " published by " + row.carrierKind
                    + " " + row.carrierId + " \"" + row.carrierName + "\" parameter 2940, the wiki page "
                    + row.wikiPage + " says \"" + row.wikiSentence + "\", and the authored row "
                    + (authored.getAttackProjectile() == row.projectile ? "agrees."
                            : "carries no projectile of its own, so this row stands on the cache and the wiki."));
        }
        check(admittedRows > 0, "No shipped projectile row reaches a live creature");
        // Every creature the table does NOT list still reports no projectile.
        check(Native950Projectiles.graphicFor(CONTROL) == 0, "The control creature must have no projectile row");
        check(Native950Projectiles.impactFor(CONTROL) == 0, "The control creature must have no impact graphic");
    }

    /** A published parameter must equal the row exactly; a row that claims none needs it absent. */
    private static void publishes(Object published, int expected, String kind, int carrierId, int parameter) {
        int actual = published instanceof Integer ? ((Integer) published).intValue() : 0;
        check(actual == expected, "950 " + kind + " " + carrierId + " publishes " + published
                + " in parameter " + parameter + ", not the row's " + expected);
    }

    // --------------------------------------------------------------------- Part B

    static void projectileLeavesOnTheWire(Path directory) throws Exception {
        Native950Projectiles.Row row = Native950Projectiles.row(CANNONEER);
        check(row != null, "The wire fixture creature must be a shipped row");
        try (Fixture f = new Fixture("projcannon", CANNONEER, directory)) {
            Player p = f.player; NPC npc = f.npc;
            check(f.profile.attackProjectile() == row.projectile, "Fixture creature lost its projectile");
            check(f.combat.attack(p, npc) == null, "The creature was rejected as a target");
            Hit landed = null; Frame projectile = null; Frame zone = null;
            // The projectile leaves on the swing. The hit is applied when that flight arrives, so
            // the loop keeps the first shot and waits for the later hitsplat.
            for (int tick = 0; tick < 12 && (projectile == null || landed == null); tick++) {
                f.tick();
                for (Hit hit : p.getNextHits()) if (hit.getSource() == npc) landed = hit;
                int npcX = npc.getX(), npcY = npc.getY(), targetX = p.getX(), targetY = p.getY();
                f.publish();
                if (projectile != null) continue;
                for (int i = 0; i < f.output.size(); i++) {
                    if (f.output.get(i).kind != ServerPacket.MAP_PROJANIM) continue;
                    projectile = f.output.get(i);
                    for (int j = i - 1; j >= 0 && zone == null; j--)
                        if (f.output.get(j).kind == ServerPacket.UPDATE_ZONE_PARTIAL_FOLLOWS) zone = f.output.get(j);
                    f.shooterX = npcX; f.shooterY = npcY; f.targetX = targetX; f.targetY = targetY;
                    break;
                }
            }
            check(projectile != null, "No projectile frame reached the wire");
            check(zone != null, "The projectile was not preceded by its zone selection");
            check(landed != null, "The swing that fired the projectile landed no hit");

            // Independent decode: the zone selection, exactly as the client parser 0x140141040 reads it.
            check(zone.body.length == 3, "Zone selection must be three bytes");
            int zoneDeltaY = zone.body[0];
            int zoneDeltaX = -zone.body[1];
            int plane = (zone.body[2] & 255) - 128;
            check(plane == npc.getPlane(), "Zone plane " + plane + " is not the shooter's");

            // Independent decode of the twenty-byte projectile, field by field, from the parser walk.
            byte[] b = projectile.body;
            check(b.length == 20, "MAP_PROJANIM must be twenty bytes, got " + b.length);
            int flag = (b[0] & 255) >>> 7;
            int offsetX = ((b[0] & 255) >>> 3) & 7, offsetY = b[0] & 7;
            int deltaX = b[1], deltaY = b[2];
            int lockOn = ((b[3] & 255) << 16) | ((b[4] & 255) << 8) | (b[5] & 255);
            int graphic = ((b[6] & 255) << 8) | (b[7] & 255);
            int startHeight = b[8], endHeight = b[9];
            int startTime = ((b[10] & 255) << 8) | (b[11] & 255);
            int endTime = ((b[12] & 255) << 8) | (b[13] & 255);
            int angle = b[14] & 255;
            int slope = ((b[15] & 255) << 8) | (b[16] & 255);
            frames++;

            int width = Native950Packets.SCENE_SIZE;
            WorldTile loaded = p.getLastLoadedMapRegionTile();
            int baseX = (loaded.getChunkX() - (width >> 4)) << 3, baseY = (loaded.getChunkY() - (width >> 4)) << 3;
            int startX = baseX + (zoneDeltaX << 3) + offsetX, startY = baseY + (zoneDeltaY << 3) + offsetY;
            int size = Math.max(1, f.profile.size);
            check(startX == npc.getCoordFaceX(size) && startY == npc.getCoordFaceY(size),
                    "Decoded start tile " + startX + "," + startY + " is not the shooter's face coordinate "
                            + npc.getCoordFaceX(size) + "," + npc.getCoordFaceY(size));
            check(startX + deltaX == f.targetX && startY + deltaY == f.targetY,
                    "Decoded destination " + (startX + deltaX) + "," + (startY + deltaY)
                            + " is not the target's tile " + f.targetX + "," + f.targetY);
            check(graphic == row.projectile, "Decoded graphic " + graphic + " is not " + row.projectile);
            check(flag == 0, "The parser's b0 flag bit must be clear");
            check(lockOn == Native950Projectiles.NO_LOCK_ON, "Decoded lock-on must be the written 0");
            check(startHeight == Native950Projectiles.START_HEIGHT && endHeight == Native950Projectiles.END_HEIGHT,
                    "Decoded heights " + startHeight + "/" + endHeight + " are not the authored 41/16");
            check(startTime == Native950Projectiles.LAUNCH_DELAY, "Decoded launch delay is not the authored 35");
            // The legacy encoder's own metric, transcribed from PacketDispatcher.java:720 and
            // Utils.getDistance: floored Euclidean, not the Chebyshev tile count.
            int distance = legacyDistance(deltaX, deltaY);
            int expected = Native950Projectiles.LAUNCH_DELAY
                    + distance * 30 / Math.max(1, Native950Projectiles.SPEED / 10);
            check(endTime == expected, "Decoded duration " + endTime + " is not the legacy encoder's " + expected);
            check(endTime > startTime, "A projectile must take time to arrive");
            check(angle == Native950Projectiles.DEFAULT_ANGLE, "The angle byte must be the client's own default 255");
            check(slope == Native950Projectiles.SLOPE, "Decoded slope must be the written 0");
            check(b[17] == 0 && b[18] == 0 && b[19] == 0, "The three trailing bytes the parser skips must be zero");

            System.out.println("DECODED " + CANNONEER + " " + row.npcName + ": projectile graphic " + graphic
                    + " (item " + row.carrierId + " \"" + row.carrierName + "\" parameter 2940) flew from " + startX + ","
                    + startY + " to " + (startX + deltaX) + "," + (startY + deltaY) + " over " + distance
                    + " tile(s), heights " + startHeight + "->" + endHeight + ", cycles " + startTime + "->"
                    + endTime + ", on the same swing that landed a " + landed.getLook() + " hit of "
                    + (landed.getDamage() * 10) + " life points.");

            // The same creature, shooting across the room: the flight has to lengthen with the
            // distance and the zone selection has to follow the shooter, not the old scene.
            WorldTile away = new WorldTile(f.home.getX() + f.profile.size + 3, f.home.getY(), f.home.getPlane());
            if (World.isFloorFree(away.getPlane(), away.getX(), away.getY(), 1)) {
                Frame second = null, secondZone = null;
                for (int tick = 0; tick < 16 && second == null; tick++) {
                    // Pinned at the far tile: the player is still fighting back, so without this
                    // they simply walk into contact again before the creature's next swing.
                    f.relocate(away);
                    f.tick();
                    int tx = p.getX(), ty = p.getY();
                    f.publish();
                    for (int i = 0; i < f.output.size(); i++) {
                        if (f.output.get(i).kind != ServerPacket.MAP_PROJANIM) continue;
                        second = f.output.get(i);
                        for (int j = i - 1; j >= 0 && secondZone == null; j--)
                            if (f.output.get(j).kind == ServerPacket.UPDATE_ZONE_PARTIAL_FOLLOWS)
                                secondZone = f.output.get(j);
                        f.targetX = tx; f.targetY = ty;
                        break;
                    }
                }
                check(second != null && secondZone != null, "The creature stopped shooting after the player moved");
                byte[] c = second.body;
                check(c.length == 20, "The second MAP_PROJANIM must be twenty bytes");
                int zx = -secondZone.body[1], zy = secondZone.body[0];
                int ox = ((c[0] & 255) >>> 3) & 7, oy = c[0] & 7;
                int dx = c[1], dy = c[2];
                int farGraphic = ((c[6] & 255) << 8) | (c[7] & 255);
                int farStart = ((c[10] & 255) << 8) | (c[11] & 255);
                int farEnd = ((c[12] & 255) << 8) | (c[13] & 255);
                frames++;
                WorldTile nowLoaded = p.getLastLoadedMapRegionTile();
                int nx = ((nowLoaded.getChunkX() - (width >> 4)) << 3) + (zx << 3) + ox;
                int ny = ((nowLoaded.getChunkY() - (width >> 4)) << 3) + (zy << 3) + oy;
                check(nx == npc.getCoordFaceX(size) && ny == npc.getCoordFaceY(size),
                        "The second shot did not start at the shooter after the scene moved");
                check(nx + dx == f.targetX && ny + dy == f.targetY,
                        "The second shot did not land on the target's new tile");
                int farDistance = legacyDistance(dx, dy);
                check(farDistance >= 2, "The second shot was not fired across a distance");
                int farExpected = Native950Projectiles.LAUNCH_DELAY
                        + farDistance * 30 / Math.max(1, Native950Projectiles.SPEED / 10);
                check(farGraphic == row.projectile && farStart == Native950Projectiles.LAUNCH_DELAY
                                && farEnd == farExpected && farEnd > endTime,
                        "The longer shot's flight is not the legacy encoder's " + farExpected + ", got " + farEnd);
                System.out.println("DECODED " + CANNONEER + " " + row.npcName + ": the same creature shooting "
                        + farDistance + " tiles takes cycles " + farStart + "->" + farEnd + " against " + startTime
                        + "->" + endTime + " for one tile, so the flight follows the distance.");
            }
        }
    }

    // --------------------------------------------------------------------- Part E

    /**
     * The caster half of the feature, which round 3 did not have at all: a MAGIC creature whose
     * projectile comes from the spell struct the wiki names, decoded off the same encrypted wire,
     * plus the impact graphic the same struct publishes in parameter 2933 reaching the player's own
     * update mask through the route {@link Native950PlayerEffects} verifies.
     */
    static void casterFiresItsSpellsProjectileAndImpact(Path directory) throws Exception {
        Native950Projectiles.Row row = Native950Projectiles.row(CASTER);
        check(row != null && row.spell(), "The caster fixture must be a shipped spell row");
        try (Fixture f = new Fixture("projcaster", CASTER, directory)) {
            Player p = f.player; NPC npc = f.npc;
            check(f.profile.attackStyle == Native950CombatStyles.MAGIC, "The caster fixture must be a magic creature");
            check(f.profile.attackProjectile() == row.projectile, "The caster lost its spell's projectile");
            check(f.combat.attack(p, npc) == null, "The caster was rejected as a target");
            Frame projectile = null, zone = null;
            int impactSeen = 0;
            // The projectile leaves on the swing. The impact graphic is applied when the flight
            // arrives, one or more ticks later, so the loop keeps the first shot and waits for it.
            for (int tick = 0; tick < 14 && (projectile == null || impactSeen == 0); tick++) {
                f.tick();
                int npcX = npc.getX(), npcY = npc.getY(), targetX = p.getX(), targetY = p.getY();
                // Read the mask source before publish(), which resets it at the end of the tick.
                if (p.getNextGraphics1() != null && p.getNextGraphics1().getId() == row.impact)
                    impactSeen = p.getNextGraphics1().getId();
                f.publish();
                if (projectile != null) continue;
                for (int i = 0; i < f.output.size(); i++) {
                    if (f.output.get(i).kind != ServerPacket.MAP_PROJANIM) continue;
                    projectile = f.output.get(i);
                    for (int j = i - 1; j >= 0 && zone == null; j--)
                        if (f.output.get(j).kind == ServerPacket.UPDATE_ZONE_PARTIAL_FOLLOWS) zone = f.output.get(j);
                    f.shooterX = npcX; f.shooterY = npcY; f.targetX = targetX; f.targetY = targetY;
                    break;
                }
            }
            check(projectile != null && zone != null,
                    "The caster put no projectile and zone selection on the wire");
            byte[] b = projectile.body;
            check(b.length == 20, "MAP_PROJANIM must be twenty bytes, got " + b.length);
            int offsetX = ((b[0] & 255) >>> 3) & 7, offsetY = b[0] & 7;
            int deltaX = b[1], deltaY = b[2];
            int graphic = ((b[6] & 255) << 8) | (b[7] & 255);
            int startTime = ((b[10] & 255) << 8) | (b[11] & 255);
            int endTime = ((b[12] & 255) << 8) | (b[13] & 255);
            frames++;
            int width = Native950Packets.SCENE_SIZE;
            WorldTile loaded = p.getLastLoadedMapRegionTile();
            int startX = ((loaded.getChunkX() - (width >> 4)) << 3) + (-zone.body[1] << 3) + offsetX;
            int startY = ((loaded.getChunkY() - (width >> 4)) << 3) + (zone.body[0] << 3) + offsetY;
            int size = Math.max(1, f.profile.size);
            check(startX == npc.getCoordFaceX(size) && startY == npc.getCoordFaceY(size),
                    "The caster's shot did not start at the creature's face coordinate");
            check(startX + deltaX == f.targetX && startY + deltaY == f.targetY,
                    "The caster's shot did not land on the target's tile");
            check(graphic == row.projectile,
                    "Decoded caster graphic " + graphic + " is not the spell's " + row.projectile);
            check(startTime == Native950Projectiles.LAUNCH_DELAY && endTime > startTime,
                    "The caster's flight is not the authored launch delay and a positive duration");

            // The impact: the struct's parameter 2933 reached the target's mask source, and the
            // 950 player-effect writer accepts it rather than refusing an unverified definition.
            check(impactSeen == row.impact, "The caster's swing did not set the target's impact graphic "
                    + row.impact + "; saw " + impactSeen);
            p.resetMasks();
            check(Native950Projectiles.impact(npc, p) == row.impact, "The impact lookup refused its own row");
            Native950PlayerEffects.Result applied =
                    Native950PlayerEffects.append(p, Native950PlayerMasks.builder());
            check(applied.graphicsCount() == 1 && applied.refusedCount() == 0,
                    "The 950 spot-animation writer refused impact graphic " + row.impact);
            p.resetMasks();

            System.out.println("DECODED " + CASTER + " " + row.npcName + ": projectile graphic " + graphic
                    + " (spell struct " + row.carrierId + " \"" + row.carrierName + "\" parameter 2940) flew from "
                    + startX + "," + startY + " to " + (startX + deltaX) + "," + (startY + deltaY)
                    + ", cycles " + startTime + "->" + endTime + ", and the same spell's parameter 2933 impact "
                    + row.impact + " was applied to the target and accepted by the 950 spot-animation writer.");
        }
    }

    /**
     * The Varrock stone-circle dark wizards a player can meet. The wiki names two spell pairs and
     * does not say which id casts which; the staff each id is drawn holding does. 8871 and 8872
     * wear a Staff of water, so the one spell this revision publishes a graphic for is Confuse.
     * 8873 wears a Staff of earth, so that spell is Weaken. Water Strike and Earth Strike still
     * publish no projectile, which is why the curse graphic is the one that flies. 8874 is the
     * necromancy variant: it already swings its Death guard, and it still emits no projectile.
     */
    static void stoneCircleDarkWizards(Path directory) throws Exception {
        check(spellPublishes(14741, 2940) == 0 && spellPublishes(14743, 2940) == 0,
                "Water Strike or Earth Strike now publishes a projectile; the stone-circle rows must be re-argued");
        for (int id : new int[] {8871, 8872}) {
            Native950Projectiles.Row row = Native950Projectiles.row(id);
            Native950NpcDrawnWeapons.Row weapon = Native950NpcDrawnWeapons.row(id);
            check(row != null && row.spell() && row.carrierId == 14739 && "Confuse".equals(row.carrierName)
                            && row.projectile == 103 && row.impact == 104 && row.cast == 0,
                    "Dark wizard " + id + " must fire Confuse");
            check(weapon != null && weapon.itemId == 1383 && "Staff of water".equals(weapon.itemName)
                            && weapon.attackSequence == 18321,
                    "Dark wizard " + id + " must still be the Staff of water that selects Confuse");
            Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(id);
            check(profile != null && profile.attackStyle == Native950CombatStyles.MAGIC && profile.attackRange == 7
                            && profile.damageType == Native950CombatStyles.MAGIC && profile.attackSpeed == 4
                            && profile.attackAnimation() == 18321 && profile.attackProjectile() == 103,
                    "Dark wizard " + id + " must cast Confuse from seven tiles with the staff sequence");
            check(profile.maxHitLifePoints() == (id == 8871 ? 140 : 160) && profile.hp == (id == 8871 ? 80 : 90),
                    "Dark wizard " + id + " lost its cache maximum or its life points");
        }
        Native950Projectiles.Row earth = Native950Projectiles.row(8873);
        Native950NpcDrawnWeapons.Row earthWeapon = Native950NpcDrawnWeapons.row(8873);
        check(earth != null && earth.carrierId == 14745 && "Weaken".equals(earth.carrierName)
                        && earth.projectile == 106 && earth.impact == 107,
                "Dark wizard 8873 must fire Weaken");
        check(earthWeapon != null && earthWeapon.itemId == 1385 && "Staff of earth".equals(earthWeapon.itemName),
                "Dark wizard 8873 must still be the Staff of earth that selects Weaken");
        Native950NpcCombatProfile earthProfile = Native950NpcCombatCatalog.fromRunningCache(8873);
        check(earthProfile != null && earthProfile.attackRange == 7 && earthProfile.maxHitLifePoints() == 180
                        && earthProfile.hp == 95 && earthProfile.attackAnimation() == 18321
                        && earthProfile.attackProjectile() == 106,
                "Dark wizard 8873 must cast Weaken from seven tiles for 180 life points");

        try (Fixture f = new Fixture("projdark", 8872, directory)) {
            Player p = f.player; NPC npc = f.npc;
            check(f.combat.attack(p, npc) == null, "Dark wizard 8872 was rejected as a target");
            Frame projectile = null;
            int impactSeen = 0, queued = -1;
            for (int tick = 0; tick < 14 && (projectile == null || impactSeen == 0); tick++) {
                f.tick();
                if (queued < 0 && npc.getNextAnimation() != null) queued = npc.getNextAnimation().getIds()[0];
                if (p.getNextGraphics1() != null && p.getNextGraphics1().getId() == 104)
                    impactSeen = p.getNextGraphics1().getId();
                f.publish();
                if (projectile != null) continue;
                for (Frame frame : f.output) if (frame.kind == ServerPacket.MAP_PROJANIM) projectile = frame;
            }
            check(projectile != null && projectile.body.length == 20, "Dark wizard 8872 put no projectile on the wire");
            int graphic = ((projectile.body[6] & 255) << 8) | (projectile.body[7] & 255);
            frames++;
            check(graphic == 103, "Dark wizard 8872 fired graphic " + graphic + " instead of Confuse 103");
            check(queued == 18321, "Dark wizard 8872 did not play its staff sequence on the swing; queued " + queued);
            check(impactSeen == 104, "Dark wizard 8872 did not apply Confuse's impact 104; saw " + impactSeen);
            System.out.println("DECODED 8872 Dark wizard: staff sequence 18321 on the same swing as Confuse"
                    + " projectile 103 and impact 104, from seven tiles, maximum 160 life points.");
        }

        check(Native950Projectiles.row(8874) == null, "Dark wizard 8874 must stay without a spell projectile");
        Native950NpcCombatProfile necro = Native950NpcCombatCatalog.fromRunningCache(8874);
        check(necro != null && necro.combatClass == 17 && necro.attackAnimation() == 35449
                        && necro.attackProjectile() == 0 && necro.attackRange == 7 && necro.hp == 100,
                "Dark wizard 8874 must still fight with its Death guard and no projectile");
        try (Fixture f = new Fixture("projnecro", 8874, directory)) {
            Player p = f.player;
            check(f.combat.attack(p, f.npc) == null, "Dark wizard 8874 was rejected as a target");
            boolean hit = false, cast = false;
            for (int tick = 0; tick < 12; tick++) {
                f.tick();
                for (Hit h : p.getNextHits()) if (h.getSource() == f.npc) hit = true;
                if (f.npc.getNextAnimation() != null && f.npc.getNextAnimation().getIds()[0] == 35449) cast = true;
                f.publish();
                for (Frame frame : f.output)
                    check(frame.kind != ServerPacket.MAP_PROJANIM,
                            "Dark wizard 8874 must not invent a necromancy projectile");
            }
            check(hit && cast, "Dark wizard 8874 never swung its Death guard, so the refusal proves nothing");
            System.out.println("PASS 8874 Dark wizard: Death guard sequence 35449, no projectile. The cache"
                    + " types it necromancy and publishes no spell graphic for that attack.");
        }
    }

    /** The integer a named spell struct publishes for one parameter, or 0 when the parameter is absent. */
    private static int spellPublishes(int struct, int parameter) {
        RS3GeneralRequirementMap spell = RS3GeneralRequirementMap.getMap(struct);
        if (spell == null || spell.getValues() == null) return 0;
        Object value = spell.getValues().get(Long.valueOf(parameter));
        return value instanceof Integer ? ((Integer) value).intValue() : 0;
    }

    // --------------------------------------------------------------------- Part C

    static void unlistedCreatureEmitsNothing(Path directory) throws Exception {
        check(Native950Projectiles.row(CONTROL) == null, "The control creature must not be in the table");
        try (Fixture f = new Fixture("projctrl", CONTROL, directory)) {
            Player p = f.player;
            check(f.profile.attackProjectile() == 0, "The control creature must carry no projectile");
            check(f.combat.attack(p, f.npc) == null, "The control creature was rejected as a target");
            boolean hit = false;
            for (int tick = 0; tick < 12; tick++) {
                f.tick();
                for (Hit h : p.getNextHits()) if (h.getSource() == f.npc) hit = true;
                f.publish();
                for (Frame frame : f.output)
                    check(frame.kind != ServerPacket.MAP_PROJANIM,
                            "An unlisted creature must not emit a projectile");
            }
            check(hit, "The control creature never swung, so the negative proves nothing");
            System.out.println("PASS control: " + CONTROL + " fought for twelve ticks and emitted no projectile"
                    + " frame; creatures without a verified graphic id still land hits with nothing drawn.");
        }
    }

    // --------------------------------------------------------------------- Part D

    static void sceneGuardsRefuseRatherThanGuess() {
        WorldTile origin = new WorldTile(3200, 3200, 0);
        WorldTile inside = new WorldTile(3210, 3212, 0);
        check(Native950Projectiles.shot(inside, new WorldTile(3213, 3214, 0), origin, 27) != null,
                "An ordinary in-scene shot must encode");
        check(Native950Projectiles.shot(inside, new WorldTile(3213, 3214, 1), origin, 27) == null,
                "A cross-plane shot must be refused");
        check(Native950Projectiles.shot(new WorldTile(3100, 3100, 0), new WorldTile(3101, 3101, 0), origin, 27) == null,
                "A start tile outside the viewer's scene must be refused");
        check(Native950Projectiles.shot(inside, new WorldTile(3210 + 200, 3212, 0), origin, 27) == null,
                "A tile delta that does not fit a signed byte must be refused");
        Native950Projectiles.Shot shot = Native950Projectiles.shot(inside, new WorldTile(3213, 3214, 0), origin, 27);
        check(shot.zoneDeltaX == 1 && shot.zoneDeltaY == 1 && shot.offsetX == 2 && shot.offsetY == 4,
                "The zone selection and in-zone offset must address the start tile");
        check(shot.deltaX == 3 && shot.deltaY == 2, "The tile deltas must reach the destination");
        check(Native950Projectiles.frames(shot).length == 2, "A shot is the zone selection plus the projectile");
        // A diagonal shot is measured with the legacy encoder's Euclidean Utils.getDistance, so
        // three tiles across and three up is four tiles of flight, not three.
        for (int step = 1; step <= 7; step++) {
            Native950Projectiles.Shot diagonal = Native950Projectiles.shot(inside,
                    new WorldTile(inside.getX() + step, inside.getY() + step, 0), origin, 27);
            check(diagonal != null, "A diagonal shot inside the scene must encode");
            check(diagonal.endTime == Native950Projectiles.LAUNCH_DELAY
                            + legacyDistance(step, step) * 30 / Math.max(1, Native950Projectiles.SPEED / 10),
                    "A " + step + "," + step + " diagonal must fly for the legacy encoder's Euclidean "
                            + legacyDistance(step, step) + " tiles, not " + step);
        }
        // The flight time is the legacy encoder's own formula and must grow with the distance.
        int previous = -1;
        for (int distance = 1; distance <= 7; distance++) {
            Native950Projectiles.Shot far = Native950Projectiles.shot(inside,
                    new WorldTile(inside.getX() + distance, inside.getY(), 0), origin, 27);
            check(far != null, "A " + distance + "-tile shot inside the scene must encode");
            int expected = Native950Projectiles.LAUNCH_DELAY
                    + legacyDistance(distance, 0) * 30 / Math.max(1, Native950Projectiles.SPEED / 10);
            check(far.startTime == Native950Projectiles.LAUNCH_DELAY && far.endTime == expected,
                    "A " + distance + "-tile flight must end at " + expected + ", got " + far.endTime);
            check(far.endTime > previous, "The flight time must grow with the distance");
            previous = far.endTime;
        }
        System.out.println("PASS guards: a cross-plane shot, a start tile outside the scene and an out-of-range"
                + " tile delta are all refused; an ordinary shot addresses zone " + shot.zoneDeltaX + ","
                + shot.zoneDeltaY + " offset " + shot.offsetX + "," + shot.offsetY + ".");
    }

    // --------------------------------------------------------------------- fixture

    private static final class Frame {
        final ServerPacket kind; final byte[] body;
        Frame(ServerPacket kind, byte[] body) { this.kind = kind; this.body = body; }
    }

    /** One temporary native player on a real session beside one live creature, at contact range. */
    private static final class Fixture implements AutoCloseable {
        final int[] seed = {41, 29, 17, 3};
        final Native950Isaac cipher = new Native950Isaac(seed), clientCipher = new Native950Isaac(seed);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(seed),
                new Native950Isaac(seed), Thread.currentThread(), 256, 128);
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Native950EntityFrames frames950 = new Native950EntityFrames();
        final Native950NpcViewport view = new Native950NpcViewport();
        final List<Frame> output = new ArrayList<Frame>();
        final Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread(),
                new Native950MeleeCombat.Rolls() {
                    public boolean accurate(long attack, long defence) { return true; }
                    public int damage(int maximum) { return maximum; }
                    public double unit() { return 1.0; }
                }, new Native950MeleeCombat.Rewards() {
                    public void hit(Player p, NPC n, int d) { }
                    public void death(NPC n, Player p) { }
                });
        final NPC npc; final Player player; final Native950Session session; final WorldTile home, contact;
        final Native950NpcCombatProfile profile;
        int shooterX, shooterY, targetX, targetY;

        Fixture(String name, int npcId, Path directory) throws Exception {
            profile = Native950NpcCombatCatalog.fromRunningCache(npcId);
            check(profile != null, "Missing profile for fixture " + npcId + ": "
                    + Native950NpcCombatCatalog.inspectRunningCache(npcId).reason);
            home = clearHome(profile.size);
            World.getRegion(home.getRegionId(), true);
            npc = NPC.createNative950Diagnostic(npcId, home);
            World.addNative950Npc(npc); World.updateEntityRegion(npc);
            combat.register(npc);
            check(combat.supports(npc), "Live loop did not admit " + npcId);
            List<WorldTile> tiles = Native950MeleeReach.contactTiles(home, profile.size);
            check(!tiles.isEmpty(), "No contact tile around " + npcId);
            contact = tiles.get(0);
            check(World.isFloorFree(home.getPlane(), contact.getX(), contact.getY(), 1), "Player start is blocked");
            player = Player.createNative950(name, contact, channel);
            player.setActive(true); player.setRunning(true);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950World.installVarpSink(player);
            Native950World.SceneConfig scene = new Native950World.SceneConfig(contact.getX(), contact.getY(),
                    contact.getPlane(), 1, 7, 0, 0, 0);
            Native950SaveStore store = new Native950SaveStore(directory);
            Native950ItemCatalog catalog = new Native950ItemCatalog(
                    Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11],
                    new int[11], Collections.emptyList(), Collections.emptyList());
            session = new Native950Session(player, channel, transport, scene,
                    new Native950Content(catalog, bank), store, store.load(name), null);
            session.initialAppearance(null);
            for (Native950Packets.Packet packet : frames950.admit(player, scene, Collections.singletonList(player)))
                channel.write(packet);
            List<Native950Packets.Packet> bootstrap = Arrays.asList(Native950Packets.openTop(1477),
                    Native950Packets.openSub(1477, 104, 1473, true), Native950Packets.openSub(1477, 115, 1462, true));
            Native950World.mirrorBootstrapInterfaces(player, bootstrap);
            for (Native950Packets.Packet packet : bootstrap) channel.write(packet);
            session.ready(frames950); drain();
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
            player.getCombatDefinitions().setAutoRetaliate(false);
            player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1307, 1));
            level(Skills.HITPOINTS, 99);
            player.getAppearence().generateAppearenceData();
            combat.attach(player);
            player.setHitpoints(player.getMaxHitpoints());
            publish();
            player.resetMasks(); npc.resetMasks(); output.clear();
        }
        void level(int skill, int level) {
            player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level));
            player.getSkills().setLevelWithoutRefresh(skill, level);
            if (skill == Skills.HITPOINTS) {
                Native950MeleeGear.refreshLifeBonus(player); player.setHitpoints(player.getMaxHitpoints());
            }
        }
        void tick() {
            player.resetMasks(); npc.resetMasks();
            session.tickInput();
            combat.beforeMovement();
            session.tickMove();
            npc.processNative950Movement();
            combat.afterMovement();
        }
        void relocate(WorldTile tile) {
            player.resetWalkSteps(); player.setNextWorldTile(null); player.setLocation(tile);
            World.updateEntityRegion(player); player.loadMapRegions();
            player.setClientHasLoadedMapRegion(); player.resetMasks();
        }
        void publish() {
            output.clear();
            List<Player> players = Collections.singletonList(player);
            frames950.beginFrames(players);
            session.tickFrame(frames950, Collections.singletonList(npc), players);
            view.synchronize(player, channel, 7, false, Collections.singletonList(npc));
            session.tickEnd();
            drain();
        }
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                check(message instanceof ByteBuf, "950 transport did not produce bytes");
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128)
                        opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket candidate : ServerPacket.values())
                        if (candidate.isDerived() && candidate.opcode() == opcode) { kind = candidate; break; }
                    check(kind != null, "Unknown 950 opcode or cipher mismatch " + opcode);
                    int length = kind.size();
                    if (length == -1) length = bytes.readUnsignedByte();
                    else if (length == -2) length = bytes.readUnsignedShort();
                    check(length >= 0 && length <= bytes.readableBytes(), "Invalid 950 frame length for " + kind);
                    byte[] body = new byte[length]; bytes.readBytes(body); output.add(new Frame(kind, body));
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            check(channel.isActive() && transport.terminalFailure() == null, "950 transport disconnected or failed");
        }
        public void close() {
            combat.detach(player); combat.clear(); view.close();
            session.close();
            frames950.release(player);
            if (World.getPlayers().get(player.getIndex()) == player) World.removeNative950Player(player);
            World.removeNative950Npc(npc); channel.finishAndReleaseAll();
        }
    }

    private static WorldTile clearHome(int size) {
        for (int x = 3252; x <= 3262; x++) for (int y = 3230; y <= 3244; y++) {
            WorldTile tile = new WorldTile(x, y, 0);
            World.getRegion(tile.getRegionId(), true);
            if (Native950MeleeReach.clearFootprint(tile, size) && !Native950MeleeReach.contactTiles(tile, size).isEmpty()
                    && World.isFloorFree(0, x + size + 2, y, 1)) return tile;
        }
        throw new AssertionError("No clear 950 test footprint for size " + size);
    }
}
