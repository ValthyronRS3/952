package com.rs.game.player.client;

import java.io.*;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * SKILLS11 necromancy: wiki tables and formulas that need no cache - ritual disturbance experience
 * (Module:Lamp fractions), disturbance opportunities (Rituals, "Ritual ticks that can have
 * disturbances", both columns), the attraction bands and caps, the Miscellaneous ritual rows, the
 * deathshead moth table, the talent gates and the saved chest/storage/progress blocks.
 */
public class Native950NecromancySkills11Test {

    // ------------------------------------------------------------------ disturbance experience

    /** {{LampXP|multiplier=m}}: floor(lamp_xps[level] x m x 10) / 10 (Module:Lamp, Module:Lamp/data). */
    @Test public void disturbanceExperienceIsTheWikiLampFraction() {
        assertEquals(18.9D, Native950NecromancyDisturbances.lampXp(1, 0.2856), 1e-9);
        assertEquals(2533.8D, Native950NecromancyDisturbances.lampXp(99, 0.2856), 1e-9);
        assertEquals(5069.5D, Native950NecromancyDisturbances.lampXp(99, 0.5714), 1e-9);
        assertEquals(7603.3D, Native950NecromancyDisturbances.lampXp(99, 0.857), 1e-9);
        assertEquals(10139.0D, Native950NecromancyDisturbances.lampXp(99, 1.1428), 1e-9);
        assertEquals(12672.9D, Native950NecromancyDisturbances.lampXp(99, 1.4284), 1e-9);
        assertEquals(14732.4D, Native950NecromancyDisturbances.lampXp(120, 1.1428), 1e-9);
        // The multipliers are the wiki pages' Um values; Ungael is 0.8 of each (not built here).
        assertEquals(0.2856D, Native950NecromancyDisturbances.Type.WANDERING_SOUL.lamp, 0);
        assertEquals(0.2856D, Native950NecromancyDisturbances.Type.SPARKLING_GLYPH.lamp, 0);
        assertEquals(0.5714D, Native950NecromancyDisturbances.Type.SHAMBLING_HORROR.lamp, 0);
        assertEquals(0.857D, Native950NecromancyDisturbances.Type.CORRUPT_GLYPHS.lamp, 0);
        assertEquals(1.1428D, Native950NecromancyDisturbances.Type.SOUL_STORM.lamp, 0);
        assertEquals(1.4284D, Native950NecromancyDisturbances.Type.DEFILE.lamp, 0);
    }

    /** Lifetimes from the disturbance pages: 25, 15, 25, 28, 3 x 8, 33 ticks. */
    @Test public void disturbanceLifetimesMatchTheWiki() {
        assertEquals(25, Native950NecromancyDisturbances.Type.WANDERING_SOUL.ticks);
        assertEquals(15, Native950NecromancyDisturbances.Type.SPARKLING_GLYPH.ticks);
        assertEquals(25, Native950NecromancyDisturbances.Type.SHAMBLING_HORROR.ticks);
        assertEquals(28, Native950NecromancyDisturbances.Type.CORRUPT_GLYPHS.ticks);
        assertEquals(24, Native950NecromancyDisturbances.Type.SOUL_STORM.ticks);
        assertEquals(33, Native950NecromancyDisturbances.Type.DEFILE.ticks);
    }

    /** Converts elapsed opportunities to the wiki's "remaining" notation. */
    private static List<Integer> remaining(int base, int actual) {
        List<Integer> out = new ArrayList<Integer>();
        for (int elapsed : Native950NecromancyDisturbances.opportunities(base, actual)) out.add(actual - elapsed);
        return out;
    }

    @Test public void opportunitiesReproduceTheWikiTable() {
        assertEquals(Arrays.asList(20, 8), remaining(33, 33));
        assertEquals(Arrays.asList(26, 14, 2), remaining(39, 39));
        assertEquals(Arrays.asList(46, 34, 22, 10), remaining(58, 58));
        assertEquals(Arrays.asList(58, 46, 34, 22, 10), remaining(70, 70));
        assertEquals(Arrays.asList(70, 58, 46, 34, 22, 10), remaining(83, 83));
        // 10 % speed boost column: 29/35/52/63/74 progress ticks.
        assertEquals(Arrays.asList(16, 4), remaining(33, 29));
        assertEquals(Arrays.asList(22, 10), remaining(39, 35));
        assertEquals(Arrays.asList(40, 28, 16, 4), remaining(58, 52));
        assertEquals(Arrays.asList(51, 39, 27, 15, 3), remaining(70, 63));
        assertEquals(Arrays.asList(61, 49, 37, 25, 13, 1), remaining(83, 74));
    }

    @Test public void attractionBandsAndCaps() {
        assertEquals(1.0D, Native950NecromancyDisturbances.chance(301), 0);
        assertEquals(1.0D, Native950NecromancyDisturbances.chance(650), 0);
        assertTrue(Native950NecromancyDisturbances.chance(300) < 1.0D);
        assertEquals(Native950NecromancyDisturbances.Type.WANDERING_SOUL, Native950NecromancyDisturbances.band(100, false));
        assertEquals(Native950NecromancyDisturbances.Type.SPARKLING_GLYPH, Native950NecromancyDisturbances.band(1, true));
        assertEquals(Native950NecromancyDisturbances.Type.SHAMBLING_HORROR, Native950NecromancyDisturbances.band(101, true));
        assertEquals(Native950NecromancyDisturbances.Type.CORRUPT_GLYPHS, Native950NecromancyDisturbances.band(201, true));
        assertEquals(Native950NecromancyDisturbances.Type.SOUL_STORM, Native950NecromancyDisturbances.band(500, true));
        assertEquals(Native950NecromancyDisturbances.Type.DEFILE, Native950NecromancyDisturbances.band(501, true));
        // Lesser rituals cap at 200 (no tier 2 events), greater at 500 (no defile), powerful uncapped.
        assertEquals(200, Native950NecromancyDisturbances.cap(1, 900));
        assertEquals(500, Native950NecromancyDisturbances.cap(2, 900));
        assertEquals(900, Native950NecromancyDisturbances.cap(3, 900));
        assertEquals(100, Native950NecromancyDisturbances.cap(1, 100));
    }

    @Test public void defileRewardRatesAreTheWikisTwentieths() {
        int[][] rows = Native950NecromancyDisturbances.table(Native950NecromancyDisturbances.Type.DEFILE);
        int total = 0;
        for (int[] row : rows) total += row[2];
        assertEquals(20, total);
        assertArrayEquals(new int[]{55336, 30, 4}, rows[0]);          // 30 ectoplasm 4/20
        assertArrayEquals(new int[]{55633, 1, 1}, rows[rows.length - 1]); // tome 1/20
    }

    // ------------------------------------------------------------------ ritual rows

    private static Map<String, String[]> rows() throws IOException {
        Map<String, String[]> out = new LinkedHashMap<String, String[]>();
        try (InputStream in = Native950NecromancySkills11Test.class.getResourceAsStream("/native950/necromancy-rituals-950.tsv")) {
            assertNotNull(in);
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.trim().isEmpty() || line.startsWith("#")) continue;
                String[] cell = line.split("\t");
                out.put(cell[0] + "/" + cell[4], cell);
            }
        }
        return out;
    }

    /** Rituals#Miscellaneous and the Infobox Ritual pages: level, tier, focus, output, ecto, xp, ticks, glyphs. */
    @Test public void miscellaneousRitualsMatchTheWiki() throws IOException {
        Map<String, String[]> rows = rows();
        assertEquals(53, rows.size());
        assertArrayEquals(new String[]{"Lesser lost things", "25", "1", "52843", "57068", "1", "57069", "1", "0", "3", "500", "80",
                "Elemental I:2,Change I:1,Commune I:2"}, rows.get("Lesser lost things/57068"));
        assertArrayEquals(new String[]{"Powerful lost things", "95", "3", "52844", "57068", "1", "57070", "1", "0", "15", "8500", "166",
                "Elemental III:4,Change III:3,Commune III:4"}, rows.get("Powerful lost things/57068"));
        assertArrayEquals(new String[]{"Ensoul spectral lens", "80", "2", "131617", "57871", "1", "57873", "1", "0", "7", "3600", "140",
                "Elemental II:3,Change II:2,Change I:1", "fixed"}, rows.get("Ensoul spectral lens/57871"));
    }

    // ------------------------------------------------------------------ moths, talents

    @Test public void deathsheadMothExperience() {
        assertEquals(6, Native950NecromancyMoth.experience(1));
        assertEquals(174, Native950NecromancyMoth.experience(29));
        assertEquals(480, Native950NecromancyMoth.experience(30));
        assertEquals(1264, Native950NecromancyMoth.experience(79));
        assertEquals(1760, Native950NecromancyMoth.experience(80));
        assertEquals(2640, Native950NecromancyMoth.experience(120));
        assertEquals(2640, Native950NecromancyMoth.experience(140)); // mask moths past 120 stay capped
        int total = 0;
        for (int n = 1; n <= 120; n++) total += Native950NecromancyMoth.experience(n);
        assertEquals(136410, total);
        assertEquals(181.0D / 256.0D, Native950NecromancyMoth.catchChance(1), 1e-12);
        assertEquals(1.0D, Native950NecromancyMoth.catchChance(99), 1e-12);
    }

    @Test public void talentGatesFollowTheTalentTree() {
        assertEquals(2, Native950NecromancyTalents.level("skeleton"));
        assertEquals(44, Native950NecromancyTalents.level("threads"));
        assertEquals(62, Native950NecromancyTalents.level("scythe"));
        assertEquals(73, Native950NecromancyTalents.level("greater_shield"));
        assertEquals(76, Native950NecromancyTalents.level("life_transfer"));
        assertEquals(86, Native950NecromancyTalents.level("darkness"));
        assertEquals(92, Native950NecromancyTalents.level("split_soul"));
        assertEquals(99, Native950NecromancyTalents.level("army"));
        assertEquals(0, Native950NecromancyTalents.level("pact1"));
        assertEquals("Rune Mythos", Native950NecromancyTalents.quest("threads"));
        assertEquals("Tomes of the Warlock", Native950NecromancyTalents.quest("invoke_death"));
        assertEquals("The Temple at Senntisten", Native950NecromancyTalents.quest("split_soul"));
        assertNull(Native950NecromancyTalents.quest("army"));
    }

    // ------------------------------------------------------------------ saved blocks

    @Test public void containersRoundTripAndRejectCorruption() throws IOException {
        Native950NecromancyStorage.Containers c = new Native950NecromancyStorage.Containers();
        assertNull("An empty block is not written", c.encode());
        c.chest.add(new int[]{55336, 55});
        c.chest.add(new int[]{526, 23});
        c.storage.add(new int[]{526, 6});
        byte[] data = c.encode();
        Native950NecromancyStorage.Containers back = Native950NecromancyStorage.Containers.decode(data);
        assertEquals(2, back.chest.size());
        assertArrayEquals(new int[]{526, 23}, back.chest.get(1));
        assertArrayEquals(new int[]{526, 6}, back.storage.get(0));
        byte[] trailing = Arrays.copyOf(data, data.length + 1);
        try { Native950NecromancyStorage.validateContainers(trailing); fail("Trailing bytes admitted"); } catch (IOException expected) { }
        byte[] version = data.clone(); version[0] = 9;
        try { Native950NecromancyStorage.validateContainers(version); fail("Unknown version admitted"); } catch (IOException expected) { }
    }

    @Test public void progressRoundTrip() throws IOException {
        Native950NecromancyStorage.Progress p = new Native950NecromancyStorage.Progress();
        assertNull(p.encode());
        p.moths = 42;
        p.crafted.add(55504);
        p.crafted.add(55346);
        Native950NecromancyStorage.Progress back = Native950NecromancyStorage.Progress.decode(p.encode());
        assertEquals(42, back.moths);
        assertEquals(new TreeSet<Integer>(Arrays.asList(55346, 55504)), back.crafted);
        assertTrue(Native950NecromancyStorage.validProgress(p.encode()));
        assertFalse(Native950NecromancyStorage.validProgress(new byte[]{1, 0}));
    }

    @Test public void focusStorageAcceptsTheWikiList() {
        // Focus storage#Valid items: bones, essence, mementos, necroplasm, bars, armour, thread/wool, slime, keepsakes, beacon.
        assertEquals(50, Native950NecromancyStorage.VALID.length);
        Set<Integer> valid = new HashSet<Integer>();
        for (int id : Native950NecromancyStorage.VALID) assertTrue("duplicate " + id, valid.add(id));
        assertTrue(valid.contains(4286) && valid.contains(57068) && valid.contains(56758) && valid.contains(7936));
        assertFalse(valid.contains(56400)); // "a moonstone ... can't be stored"
        assertFalse(valid.contains(57871)); // spectral lens is not on the list
    }
}
