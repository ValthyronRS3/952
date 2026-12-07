package modern947;

import com.rs.game.WorldTile;
import com.rs.game.player.client.Native950Projectiles;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Packets.Packet;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * TOP50 stream {@code projectiles} (#10). Byte fixtures transcribed from the 950 parser walk at
 * 0x140114720 (recorded on {@code Native950Protocol.ServerPacket.MAP_PROJANIM}), not an encoder
 * round trip, plus the pure geometry and the shipped table's own integrity.
 *
 * <p>The layout under test: u8 (bit 7 flag, {@code (b0>>3)&7} zone X, {@code b0&7} zone Y);
 * s8 deltaX; s8 deltaY; BE u24 lock-on; BE u16 graphic (0xFFFF aborts the packet); s8 start
 * height; s8 end height; BE u16 start time; BE u16 end time; u8 angle; BE u16 slope; three
 * trailing bytes the parser skips.</p>
 */
public final class Native950ProjectileTest {

    @Test public void scheduledAbilityFlightsUseExplicitCyclesWithoutChangingGeometry(){
        WorldTile origin=new WorldTile(3200,3200,0),from=new WorldTile(3210,3212,0),to=new WorldTile(3216,3212,0);
        Native950Projectiles.Shot old=Native950Projectiles.shot(from,to,origin,7882);
        Native950Projectiles.Shot bounce=Native950Projectiles.shot(from,to,origin,7882,0,90);
        assertNotNull(bounce);assertEquals(old.deltaX,bounce.deltaX);assertEquals(old.deltaY,bounce.deltaY);
        assertEquals(old.startHeight,bounce.startHeight);assertEquals(old.endHeight,bounce.endHeight);
        assertEquals(0,bounce.startTime);assertEquals(90,bounce.endTime);
        byte[] body=Native950Projectiles.frames(bounce)[1].payload();
        assertEquals(0,body[10]);assertEquals(0,body[11]);assertEquals(0,body[12]);assertEquals(90,body[13]);
        for(int[] bad:new int[][]{{-2,-2},{-1,90},{0,-1},{90,60},{0,65536}})
            assertNull(Native950Projectiles.shot(from,to,origin,7882,bad[0],bad[1]));
        assertNotNull(Native950Projectiles.shot(from,to,origin,7882,65534,65535));
    }

    @Test public void projectileBodyIsTheTwentyByteParserWalk() {
        assertPacket(114, "14 03 02 00 00 00 08 5f 29 10 00 23 00 39 ff 00 00 00 00 00",
                Native950Packets.mapProjAnim(2, 4, 3, 2, 0, 2143, 41, 16, 35, 57, 255, 0));
        // Every field at its maximum, so a widened or narrowed field would move a byte.
        assertPacket(114, "3f 7f 7f ff ff ff ff fe 7f 7f ff fe ff ff fe ff ff 00 00 00",
                Native950Packets.mapProjAnim(7, 7, 127, 127, 0xffffff, 0xfffe, 127, 127,
                        65534, 65535, 254, 0xffff));
        // Negative deltas and heights are signed bytes, not biased ones.
        assertPacket(114, "00 ff fe 00 00 00 00 1b d7 f0 00 00 00 07 00 00 00 00 00 00",
                Native950Packets.mapProjAnim(0, 0, -1, -2, 0, 27, -41, -16, 0, 7, 0, 0));
    }

    @Test public void theGraphicSentinelAndEveryOtherOutOfRangeFieldAreRefused() {
        // 0xFFFF in the graphic field aborts the whole packet at 0x140114893, so it never ships.
        reject(() -> Native950Packets.mapProjAnim(0, 0, 0, 0, 0, 0xffff, 0, 0, 0, 0, 0, 0));
        reject(() -> Native950Packets.mapProjAnim(0, 0, 0, 0, 0, -1, 0, 0, 0, 0, 0, 0));
        for (int outside : new int[] {-1, 8, 255}) {
            reject(() -> Native950Packets.mapProjAnim(outside, 0, 0, 0, 0, 27, 0, 0, 0, 0, 0, 0));
            reject(() -> Native950Packets.mapProjAnim(0, outside, 0, 0, 0, 27, 0, 0, 0, 0, 0, 0));
        }
        for (int outside : new int[] {-129, 128}) {
            reject(() -> Native950Packets.mapProjAnim(0, 0, outside, 0, 0, 27, 0, 0, 0, 0, 0, 0));
            reject(() -> Native950Packets.mapProjAnim(0, 0, 0, outside, 0, 27, 0, 0, 0, 0, 0, 0));
            reject(() -> Native950Packets.mapProjAnim(0, 0, 0, 0, 0, 27, outside, 0, 0, 0, 0, 0));
            reject(() -> Native950Packets.mapProjAnim(0, 0, 0, 0, 0, 27, 0, outside, 0, 0, 0, 0));
        }
        reject(() -> Native950Packets.mapProjAnim(0, 0, 0, 0, -1, 27, 0, 0, 0, 0, 0, 0));
        reject(() -> Native950Packets.mapProjAnim(0, 0, 0, 0, 0x1000000, 27, 0, 0, 0, 0, 0, 0));
        // An end time before the start would be a projectile that arrives before it leaves.
        reject(() -> Native950Packets.mapProjAnim(0, 0, 0, 0, 0, 27, 0, 0, 40, 39, 0, 0));
        reject(() -> Native950Packets.mapProjAnim(0, 0, 0, 0, 0, 27, 0, 0, -1, 10, 0, 0));
        reject(() -> Native950Packets.mapProjAnim(0, 0, 0, 0, 0, 27, 0, 0, 0, 65536, 0, 0));
        reject(() -> Native950Packets.mapProjAnim(0, 0, 0, 0, 0, 27, 0, 0, 0, 0, 256, 0));
        reject(() -> Native950Packets.mapProjAnim(0, 0, 0, 0, 0, 27, 0, 0, 0, 0, -1, 0));
        reject(() -> Native950Packets.mapProjAnim(0, 0, 0, 0, 0, 27, 0, 0, 0, 0, 0, 65536));
    }

    @Test public void geometryAddressesTheStartTileRelativeToTheViewersScene() {
        WorldTile origin = new WorldTile(3200, 3200, 0);
        Native950Projectiles.Shot shot = Native950Projectiles.shot(new WorldTile(3210, 3212, 0),
                new WorldTile(3213, 3214, 0), origin, 27);
        assertNotNull(shot);
        assertEquals(1, shot.zoneDeltaX);
        assertEquals(1, shot.zoneDeltaY);
        assertEquals(2, shot.offsetX);
        assertEquals(4, shot.offsetY);
        assertEquals(3, shot.deltaX);
        assertEquals(2, shot.deltaY);
        assertEquals(27, shot.graphic);
        assertEquals(Native950Projectiles.START_HEIGHT, shot.startHeight);
        assertEquals(Native950Projectiles.END_HEIGHT, shot.endHeight);
        // The zone selection plus the projectile, and the projectile addresses the same tile.
        Packet[] frames = Native950Projectiles.frames(shot);
        assertEquals(2, frames.length);
        assertEquals(96, frames[0].type().opcode());
        assertEquals(114, frames[1].type().opcode());
        assertEquals((2 << 3) | 4, frames[1].payload()[0] & 255);
    }

    @Test public void flightTimeIsTheLegacyEncodersOwnFormulaAndGrowsWithDistance() {
        WorldTile origin = new WorldTile(3200, 3200, 0);
        WorldTile from = new WorldTile(3210, 3212, 0);
        int previous = -1;
        for (int distance = 1; distance <= 15; distance++) {
            Native950Projectiles.Shot shot = Native950Projectiles.shot(from,
                    new WorldTile(from.getX() + distance, from.getY(), 0), origin, 27);
            assertNotNull(shot);
            assertEquals(Native950Projectiles.LAUNCH_DELAY, shot.startTime);
            assertEquals(Native950Projectiles.LAUNCH_DELAY
                    + legacyDistance(distance, 0) * 30 / Math.max(1, Native950Projectiles.SPEED / 10),
                    shot.endTime);
            assertTrue("flight must grow with distance", shot.endTime > previous);
            previous = shot.endTime;
        }
    }

    /**
     * Verification regression: the duration line the writer copies measures the flight with the
     * legacy encoder's own {@code Utils.getDistance}, which is the floored EUCLIDEAN distance, not
     * the Chebyshev tile count. A 3,3 diagonal is four tiles of flight (65 cycles), and the
     * Chebyshev reading this test was added to refute returns three (57).
     */
    @Test public void aDiagonalShotUsesTheLegacyEuclideanDistanceNotTheTileCount() {
        WorldTile origin = new WorldTile(3200, 3200, 0);
        WorldTile from = new WorldTile(3210, 3212, 0);
        Native950Projectiles.Shot diagonal = Native950Projectiles.shot(from,
                new WorldTile(from.getX() + 3, from.getY() + 3, 0), origin, 27);
        assertNotNull(diagonal);
        assertEquals(4, legacyDistance(3, 3));
        assertEquals(65, diagonal.endTime);
        assertTrue("a diagonal must be in the air longer than a straight shot of the same span",
                diagonal.endTime > Native950Projectiles.shot(from,
                        new WorldTile(from.getX() + 3, from.getY(), 0), origin, 27).endTime);
        for (int step = 1; step <= 15; step++) {
            Native950Projectiles.Shot shot = Native950Projectiles.shot(from,
                    new WorldTile(from.getX() + step, from.getY() + step, 0), origin, 27);
            assertNotNull(shot);
            assertEquals(Native950Projectiles.LAUNCH_DELAY
                    + legacyDistance(step, step) * 30 / Math.max(1, Native950Projectiles.SPEED / 10),
                    shot.endTime);
        }
    }

    /** {@code Utils.getDistance} (game/com/rs/utils/Utils.java:772), transcribed. */
    private static int legacyDistance(int deltaX, int deltaY) {
        return (int) Math.sqrt(Math.pow(deltaX, 2) + Math.pow(deltaY, 2));
    }

    @Test public void aShotTheSceneCannotCarryIsRefusedRatherThanWrapped() {
        WorldTile origin = new WorldTile(3200, 3200, 0);
        WorldTile from = new WorldTile(3210, 3212, 0);
        assertNull("cross-plane", Native950Projectiles.shot(from, new WorldTile(3213, 3214, 1), origin, 27));
        assertNull("start outside the scene",
                Native950Projectiles.shot(new WorldTile(3100, 3100, 0), new WorldTile(3101, 3101, 0), origin, 27));
        assertNull("delta beyond a signed byte",
                Native950Projectiles.shot(from, new WorldTile(from.getX() + 200, from.getY(), 0), origin, 27));
        assertNull("no tiles", Native950Projectiles.shot(null, new WorldTile(3213, 3214, 0), origin, 27));
        try { Native950Projectiles.frames(null); fail("A missing shot must not encode"); }
        catch (IllegalArgumentException expected) { }
    }

    @Test public void everyShippedRowCarriesItsWholeEvidenceChain() {
        assertFalse(Native950Projectiles.rows().isEmpty());
        Set<Integer> seen = new HashSet<Integer>();
        for (Native950Projectiles.Row row : Native950Projectiles.rows().values()) {
            assertTrue("duplicate row " + row.npcId, seen.add(Integer.valueOf(row.npcId)));
            assertTrue("projectile out of range on " + row.npcId, row.projectile > 0 && row.projectile < 0xffff);
            assertTrue("carrier missing on " + row.npcId, row.carrierId > 0);
            assertTrue("unknown carrier kind on " + row.npcId,
                    Native950Projectiles.Row.ITEM.equals(row.carrierKind)
                            || Native950Projectiles.Row.STRUCT.equals(row.carrierKind));
            assertFalse("no creature name on " + row.npcId, row.npcName.isEmpty());
            assertFalse("no carrier name on " + row.npcId, row.carrierName.isEmpty());
            assertFalse("no wiki page on " + row.npcId, row.wikiPage.isEmpty());
            assertFalse("no wiki sentence on " + row.npcId, row.wikiSentence.isEmpty());
            assertEquals(row.projectile, Native950Projectiles.graphicFor(row.npcId));
            assertEquals(row.impact, Native950Projectiles.impactFor(row.npcId));
            // An item publishes no cast or impact graphic on this revision; only a spell struct
            // does, so a row that claims one must be a spell row.
            if (row.impact > 0 || row.cast > 0)
                assertTrue("only a spell carries cast/impact graphics: " + row.npcId, row.spell());
            assertTrue("impact out of range on " + row.npcId, row.impact >= 0 && row.impact < 0xffff);
            assertTrue("cast out of range on " + row.npcId, row.cast >= 0 && row.cast < 0xffff);
        }
    }

    /**
     * The impact graphic is a per-row lookup keyed on the creature, exactly like the projectile,
     * and a creature with no row - or a target that is not a player - gets nothing rather than a
     * default.
     */
    @Test public void onlyASpellRowPublishesAnImpactGraphic() {
        int spells = 0, ammunition = 0;
        for (Native950Projectiles.Row row : Native950Projectiles.rows().values()) {
            if (row.spell()) { spells++; assertTrue("a shipped spell row should carry its impact", row.impact > 0); }
            else { ammunition++; assertEquals("ammunition publishes no impact", 0, row.impact); }
        }
        assertTrue("the table should carry both carrier kinds", spells > 0 && ammunition > 0);
        assertEquals(0, Native950Projectiles.impactFor(12353));
        assertEquals(0, Native950Projectiles.impactFor(-1));
        assertEquals(0, Native950Projectiles.impact(null, null));
    }

    @Test public void anUnlistedCreatureHasNoProjectileAndNothingToEmit() {
        assertEquals(0, Native950Projectiles.graphicFor(12353));
        assertEquals(0, Native950Projectiles.graphicFor(0));
        assertEquals(0, Native950Projectiles.graphicFor(-1));
        assertNull(Native950Projectiles.row(12353));
        assertEquals(0, Native950Projectiles.emit(null, null, 27));
    }

    private static void assertPacket(int opcode, String expected, Packet packet) {
        String[] values = expected.split(" ");
        byte[] bytes = new byte[values.length];
        for (int i = 0; i < values.length; i++) bytes[i] = (byte) Integer.parseInt(values[i], 16);
        assertEquals(opcode, packet.type().opcode());
        assertEquals(bytes.length, packet.type().size());
        assertArrayEquals(bytes, packet.payload());
    }

    private static void reject(Runnable action) {
        try { action.run(); fail("Expected an invalid projectile field to be refused"); }
        catch (IllegalArgumentException expected) { }
    }
}
