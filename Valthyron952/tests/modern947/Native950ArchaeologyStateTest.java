package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.*;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

/** BIG8 Archaeology: feature tags 80-84 (defaults, round trips, corruption) and the cache-free formulas. */
public class Native950ArchaeologyStateTest {
    private Player p; private EmbeddedChannel c;
    @Before public void setup() { c = new EmbeddedChannel(); p = Player.createNative950("archaeology-state", new WorldTile(3217, 3258, 0), c); p.setActive(true); }
    @After public void close() { c.finishAndReleaseAll(); }

    @Test public void freshPlayerIsUnqualifiedWithNothingSaved() {
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        assertEquals(Native950ArchaeologyState.UNQUALIFIED, s.qualification);
        assertEquals(0, s.excavated); assertEquals(0, s.soilTier);
        assertTrue(Native950ArchaeologyState.collections(p).isEmpty());
        assertEquals(-1, Native950ArchaeologyState.field(p).researchSite);
        assertNull(Native950FeatureState.stored(p).get(80));
    }
    @Test public void everyTagSurvivesTheFeatureEnvelope() throws IOException {
        Native950ArchaeologyState.Progress s = new Native950ArchaeologyState.Progress();
        s.qualification = 5; s.excavated = 1000; s.restored = 999; s.researchMinutes = 10080; s.mattockTier = 4; s.tetraNext = 3;
        Native950ArchaeologyState.store(p, s);
        Map<Integer, Native950ArchaeologyState.CollectionRow> rows = new TreeMap<>();
        Native950ArchaeologyState.CollectionRow r = new Native950ArchaeologyState.CollectionRow(); r.mask = 0x1ff; r.completions = 12; rows.put(2700, r);
        Native950ArchaeologyState.storeCollections(p, rows);
        Native950ArchaeologyState.Relics rel = new Native950ArchaeologyState.Relics(); rel.unlocked = 1L << 32; rel.loadouts[3][0] = 32; rel.active = 3;
        Native950ArchaeologyState.storeRelics(p, rel);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Native950FeatureState.capture(p).encode(new DataOutputStream(out));
        Native950FeatureState.EMPTY.commit(p);
        Native950FeatureState.decodeSaved(new DataInputStream(new ByteArrayInputStream(out.toByteArray()))).restore(p);
        Native950ArchaeologyState.Progress back = Native950ArchaeologyState.progress(p);
        assertEquals(5, back.qualification); assertEquals(1000, back.excavated); assertEquals(999, back.restored); assertEquals(10080, back.researchMinutes);
        assertEquals(4, back.mattockTier); assertEquals(3, back.tetraNext);
        assertEquals(0x1ff, Native950ArchaeologyState.collections(p).get(2700).mask);
        assertEquals(12, Native950ArchaeologyState.collections(p).get(2700).completions);
        Native950ArchaeologyState.Relics rb = Native950ArchaeologyState.relics(p);
        assertEquals(1L << 32, rb.unlocked); assertEquals(32, rb.loadouts[3][0]); assertEquals(3, rb.active);
    }
    @Test public void corruptOrUnknownVersionRemainsUnqualified() {
        Native950FeatureState.put(p, 80, new byte[]{7, 1, 2});
        assertEquals(Native950ArchaeologyState.UNQUALIFIED, Native950ArchaeologyState.progress(p).qualification);
        Native950FeatureState.put(p, 83, new byte[]{1});
        assertEquals(0L, Native950ArchaeologyState.relics(p).unlocked);
        Native950FeatureState.put(p, 84, new byte[]{1, 2});
        assertEquals(-1, Native950ArchaeologyState.field(p).researchSite);
    }
    @Test public void emptyCollectionsAndSoilLeaveNoTag() {
        Native950ArchaeologyState.storeCollections(p, new TreeMap<>());
        Native950ArchaeologyState.storeSoil(p, new Native950ArchaeologyState.Soil());
        assertNull(Native950FeatureState.stored(p).get(81));
        assertNull(Native950FeatureState.stored(p).get(82));
    }
    @Test public void researchTableAndCostFollowTheWiki() {
        assertEquals(2000, Native950ArchaeologyResearch.xpTenthsPerHour(40, 0));   // 200.0
        assertEquals(15833, Native950ArchaeologyResearch.xpTenthsPerHour(81, 0));  // 1,583.3
        assertEquals(105000, Native950ArchaeologyResearch.xpTenthsPerHour(120, 1)); // 10,500.0
        assertEquals(110000, Native950ArchaeologyResearch.xpTenthsPerHour(120, 2)); // 11,000.0
        assertEquals(29999, Native950ArchaeologyResearch.xpTenthsPerHour(94, 1));  // 2,999.9
        assertEquals(200, Native950ArchaeologyResearch.costPerHour(40, 0));
        assertEquals(200, Native950ArchaeologyResearch.costPerHour(41, 0));
        assertEquals(630, Native950ArchaeologyResearch.costPerHour(120, 1));
    }
    @Test public void relicCostsAreTwentyChronotesPerEnergy() {
        assertEquals(33, Native950ArchaeologyRelics.powers().size());
        for (Native950ArchaeologyRelics.Power power : Native950ArchaeologyRelics.powers()) assertEquals(power.energy * 20, power.chronotes());
        assertEquals("Flow State", Native950ArchaeologyRelics.powers().get(Native950ArchaeologyRelics.FLOW_STATE).name);
        assertEquals("Inspire Effort", Native950ArchaeologyRelics.powers().get(Native950ArchaeologyRelics.INSPIRE_EFFORT).name);
    }
    @Test public void storageCapacityCountsOrdinaryTypesOnly() {
        int[] stock = new int[64]; stock[0] = 5; stock[1] = 5;
        for (int i = 2; i < 32; i++) stock[i] = 1;
        assertEquals(30, Native950ArchaeologyGuild.typesStored(stock));
        assertTrue(Native950ArchaeologyGuild.capacityFull(p, stock, 40));
        assertFalse(Native950ArchaeologyGuild.capacityFull(p, stock, 2));
        assertFalse(Native950ArchaeologyGuild.capacityFull(p, stock, 1));
    }
}
