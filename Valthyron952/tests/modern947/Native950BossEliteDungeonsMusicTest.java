package com.rs.game.player.client;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

/**
 * BOSSAUTH elite: the elite dungeons' music tables. Every row is cited (page + revid), each dungeon names the fight tracks
 * of its music-track pages, only the Ambassador's death clears the music, and anything outside an elite-dungeon run keeps
 * the caller's (regional) track.
 */
public class Native950BossEliteDungeonsMusicTest {
    static final String ED1 = "temple-of-aminishi", ED2 = "dragonkin-laboratory", ED3 = "the-shadow-reef";

    @Test public void templeAreas() {
        Map<String, String> t = Native950BossEliteDungeonsMusic.table(ED1);
        assertEquals("Call to Seiryu", t.get("section1"));
        assertEquals("The Acolyte's Accord", t.get("section2"));
        assertEquals("The Azure Caverns", t.get("section3"));
        assertEquals("Blackstone Shadows", t.get("section4"));
        assertEquals("The Sacred Steward", t.get("sanctum-guardian"));
        assertEquals("Masuta the Ascended", t.get("masuta"));
        assertEquals("The Shackled Serpent", t.get("seiryu"));
        assertEquals("Chaos of Corruption", t.get("seiryu-down"));
        assertEquals("Seiryu's Deliverance", t.get("seiryu-second"));
        assertEquals(9, t.size());
    }

    @Test public void laboratoryAndReefAreas() {
        Map<String, String> l = Native950BossEliteDungeonsMusic.table(ED2);
        assertEquals("Astral Conflict", l.get("astellarn"));
        assertEquals("Regal Tremors", l.get("verak-lith"));
        assertEquals("The Shackled Aberration", l.get("black-stone-dragon"));
        assertEquals("A Malice Unleashed", l.get("black-stone-dragon-unleashed"));
        Map<String, String> r = Native950BossEliteDungeonsMusic.table(ED3);
        assertEquals("Beast of the Undercurrents", r.get("leviathan"));
        assertEquals("Hydrothanatic", r.get("taraket"));
        assertEquals("Blackstone Summons", r.get("ambassador"));
        assertEquals("-", r.get("ambassador-dead"));
    }

    @Test public void onlyTheAmbassadorsDeathClearsTheMusic() {
        for (String key : new String[]{ED1, ED2, ED3})
            for (Map.Entry<String, String> e : Native950BossEliteDungeonsMusic.table(key).entrySet())
                assertEquals(key + " " + e.getKey(), "ambassador-dead".equals(e.getKey()), "-".equals(e.getValue()));
    }

    @Test public void everyRowIsCited() {
        for (String key : new String[]{ED1, ED2, ED3})
            for (Map<String, String> row : Native950BossDataTable.load(key, "music.tsv")) {
                assertTrue(key + " " + row, Native950BossDataTable.required(row, "revid").matches("[0-9]+"));
                assertFalse(key + " " + row, Native950BossDataTable.required(row, "page").isEmpty());
                assertFalse(key + " " + row, Native950BossDataTable.required(row, "quote").isEmpty());
            }
    }

    @Test public void outsideARunTheRegionalTrackStays() {
        Native950RegionMusicCatalog.Track regional = new Native950RegionMusicCatalog.Track("Harmony", 1, 2);
        assertSame(regional, Native950BossEliteDungeonsMusic.track(null, regional));
        assertNull(Native950BossEliteDungeonsMusic.track(null, null));
    }
}
