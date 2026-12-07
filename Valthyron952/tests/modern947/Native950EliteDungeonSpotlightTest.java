package com.rs.game.player.client;
import java.time.Instant;import org.junit.Test;import static org.junit.Assert.*;
public class Native950EliteDungeonSpotlightTest {
 private int at(String time){return Native950EliteDungeonSpotlight.dungeon(Instant.parse(time).toEpochMilli());}
 @Test public void currentAnchorCyclesAllThreeDungeons(){assertEquals(1,at("2025-08-24T00:00:00Z"));assertEquals(2,at("2025-08-25T00:00:00Z"));assertEquals(3,at("2025-08-26T00:00:00Z"));assertEquals(1,at("2025-08-27T00:00:00Z"));}
 @Test public void rotationChangesAtUtcMidnight(){assertEquals(1,at("2025-08-24T23:59:59.999Z"));assertEquals(2,at("2025-08-25T00:00:00Z"));}
 @Test public void datesBeforeAnchorWrapWithFloorMod(){assertEquals(3,at("2025-08-23T23:59:59.999Z"));assertEquals(2,at("2025-08-22T00:00:00Z"));assertEquals(1,at("2025-08-21T00:00:00Z"));}
}
