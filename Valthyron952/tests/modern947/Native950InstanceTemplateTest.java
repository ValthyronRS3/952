package modern947;

import com.rs.game.WorldTile;
import com.rs.game.player.client.Native950Instances;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * The pure part of instance templates: what a copy may cover and which source tiles it owns.
 *
 * <p>These are the checks that stop a template from being built at all. Everything that needs a
 * world - the built square, its collision, its NPCs, its lifetime - is in
 * {@code Native950InstanceAcceptance} and {@code Native950DeathsOfficeAcceptance}.
 */
public class Native950InstanceTemplateTest {

    private static Native950Instances.Copy copy(int w, int h, int destX, int destY) {
        return new Native950Instances.Copy(400, 401, w, h, 0, destX, destY, 0, 0);
    }

    @Test public void aCopyMustFitInsideOneMapSquare() {
        assertEquals(8, copy(8, 8, 0, 0).widthChunks);
        refuse(9, 8, 0, 0);          // wider than a square
        refuse(8, 8, 1, 0);          // pushed off the east edge
        refuse(8, 8, 0, 1);          // pushed off the north edge
        refuse(0, 1, 0, 0);          // empty
        refuse(1, 1, -1, 0);         // negative destination
    }

    private static void refuse(int w, int h, int destX, int destY) {
        try {
            copy(w, h, destX, destY);
            fail("Accepted a copy of " + w + "x" + h + " at " + destX + "," + destY);
        } catch (IllegalArgumentException expected) { /* required */ }
    }

    @Test public void continuousDungeonFitsWithoutRelaxingOrdinaryBounds() {
        Native950Instances.Copy all = Native950Instances.Copy.dungeon(608, 1120, 40, 40, 0, 0, 0, 0, 0);
        Native950Instances.Template t = Native950Instances.Template.timed("laboratory", new WorldTile(160, 301, 0), all);
        assertEquals(40, t.widthChunks);
        assertEquals(40, t.heightChunks);
        assertTrue(all.contains(new WorldTile(5183, 9279, 0)));
        assertFalse(all.contains(new WorldTile(5184, 9279, 0)));
        try { Native950Instances.Copy.extended(612, 1120, 32, 40, 0, 0, 0, 0, 0); fail("extended limit changed"); }
        catch (IllegalArgumentException expected) { }
        try { Native950Instances.Copy.dungeon(612, 1120, 48, 48, 0, 1, 0, 0, 0); fail("dungeon edge overflow"); }
        catch (IllegalArgumentException expected) { }
        try { Native950Instances.Copy.dungeon(612, 1120, 49, 48, 0, 0, 0, 0, 0); fail("dungeon width overflow"); }
        catch (IllegalArgumentException expected) { }
    }

    @Test public void aCopyRefusesPlanesAndRotationsOutsideTheWire() {
        try { new Native950Instances.Copy(400, 401, 1, 1, 4, 0, 0, 0, 0); fail("source plane 4"); }
        catch (IllegalArgumentException expected) { /* required */ }
        try { new Native950Instances.Copy(400, 401, 1, 1, 0, 0, 0, 4, 0); fail("destination plane 4"); }
        catch (IllegalArgumentException expected) { /* required */ }
        try { new Native950Instances.Copy(400, 401, 1, 1, 0, 0, 0, 0, 4); fail("rotation 4"); }
        catch (IllegalArgumentException expected) { /* required */ }
    }

    @Test public void aCopyOwnsExactlyItsOwnChunksOnItsOwnPlane() {
        Native950Instances.Copy rectangle = copy(3, 3, 1, 1);   // chunks 400..402 x 401..403
        assertTrue(rectangle.contains(new WorldTile(3200, 3208, 0)));   // the SW corner tile
        assertTrue(rectangle.contains(new WorldTile(3223, 3231, 0)));   // the NE corner tile
        assertFalse("one tile west is the next chunk", rectangle.contains(new WorldTile(3199, 3208, 0)));
        assertFalse("one tile north is the next chunk", rectangle.contains(new WorldTile(3200, 3232, 0)));
        assertFalse("the same tile on another plane is not this copy's",
                rectangle.contains(new WorldTile(3200, 3208, 1)));
    }

    @Test public void aTemplateNeedsANameCopiesAndAnEntryInsideThem() {
        Native950Instances.Copy rectangle = copy(3, 3, 1, 1);
        Native950Instances.Template template =
                new Native950Instances.Template("room", new WorldTile(3207, 3216, 0), rectangle);
        assertEquals("room", template.name);
        assertEquals(1, template.copies().size());
        assertEquals(3207, template.entry().getX());

        try { new Native950Instances.Template("", new WorldTile(3207, 3216, 0), rectangle); fail("no name"); }
        catch (IllegalArgumentException expected) { /* required */ }
        try { new Native950Instances.Template("room", new WorldTile(3207, 3216, 0)); fail("no copies"); }
        catch (IllegalArgumentException expected) { /* required */ }
        // An entry tile outside every copy would drop the owner into the blocked part of the
        // square, which is exactly what a void instance looks like.
        try {
            new Native950Instances.Template("room", new WorldTile(3300, 3300, 0), rectangle);
            fail("Accepted an entry tile outside every copied rectangle");
        } catch (IllegalArgumentException expected) { /* required */ }
        try {
            new Native950Instances.Template("room", new WorldTile(3207, 3216, 1), rectangle);
            fail("Accepted an entry tile on a plane the template does not copy");
        } catch (IllegalArgumentException expected) { /* required */ }
    }

    @Test public void templateStateIsCopiedOut() {
        Native950Instances.Copy rectangle = copy(3, 3, 1, 1);
        Native950Instances.Template template =
                new Native950Instances.Template("room", new WorldTile(3207, 3216, 0), rectangle);
        WorldTile entry = template.entry();
        entry.setLocation(1, 1, 0);
        assertEquals("the template must not hand out its own entry tile", 3207, template.entry().getX());
        try {
            template.copies().add(rectangle);
            fail("the copy list must be unmodifiable");
        } catch (UnsupportedOperationException expected) { /* required */ }
    }
    @Test public void destinationEntrySelectsRepeatedRoomTemplateUnambiguously() {
        Native950Instances.Copy first = copy(1, 1, 1, 1);
        Native950Instances.Copy second = copy(1, 1, 6, 6);
        Native950Instances.Template t = Native950Instances.Template.local("house", new WorldTile(51, 52, 0), first, second);
        assertTrue(t.hasLocalEntry());
        assertEquals(51, t.entry().getX());
        try { Native950Instances.Template.local("house", new WorldTile(32, 32, 0), first, second); fail("entry in unmapped chunk"); }
        catch (IllegalArgumentException expected) { }
        try { Native950Instances.Template.local("house", new WorldTile(51, 52, 1), first, second); fail("entry on unmapped plane"); }
        catch (IllegalArgumentException expected) { }
    }

    @Test public void timedTemplatesAreSharedButHaveTheirOwnLifetimeType() {
        Native950Instances.Copy rectangle = copy(3, 3, 1, 1);
        WorldTile localEntry = new WorldTile(10, 11, 0);
        Native950Instances.Template local = Native950Instances.Template.local("local", localEntry, rectangle);
        Native950Instances.Template shared = Native950Instances.Template.shared("shared", localEntry, rectangle);
        Native950Instances.Template timed = Native950Instances.Template.timed("timed", localEntry, rectangle);

        assertFalse(local.sharedLifetime);
        assertFalse(local.timedLifetime);
        assertTrue(shared.sharedLifetime);
        assertFalse(shared.timedLifetime);
        assertTrue(timed.sharedLifetime);
        assertTrue(timed.timedLifetime);
        assertTrue(timed.isTimed());
    }

}
