package com.rs.game.player.client;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

/** SKILLS11P2 herblore: pure-table checks against the RS3 wiki (no cache, no world). */
public class Native950HerbloreSkills11P2Test {

    private static List<String[]> completeness() throws Exception {
        List<String[]> rows = new ArrayList<String[]>();
        try (InputStream in = Native950HerbloreAssets.class.getResourceAsStream("/native950/herblore-wiki-completeness-950.tsv")) {
            assertNotNull("completeness table missing", in);
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            for (String line; (line = r.readLine()) != null; ) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] p = line.split("\t", -1);
                assertEquals("row: " + line, 5, p.length);
                rows.add(p);
            }
        }
        return rows;
    }

    /** Every wiki Herblore recipe (Bucket recipe rows, 565) is either admitted by record or carries its reason. */
    @Test public void everyWikiRecipeIsAdmittedOrReasoned() throws Exception {
        List<String[]> rows = completeness();
        assertEquals(599, rows.size()); // SKILLS15 herblore: 34 wiki rows added since 29 Sep (Bucket recipe 4 Oct 2026)
        Map<Integer, List<Native950HerbloreAssets.Row>> byRecord = new HashMap<Integer, List<Native950HerbloreAssets.Row>>();
        for (Native950HerbloreAssets.Row r : Native950HerbloreAssets.rows()) {
            List<Native950HerbloreAssets.Row> l = byRecord.get(r.record);
            if (l == null) byRecord.put(r.record, l = new ArrayList<Native950HerbloreAssets.Row>());
            l.add(r);
        }
        Set<String> kinds = new HashSet<String>(Arrays.asList("ADMITTED", "DAEMONHEIM", "NOT", "MINIGAME", "QUEST", "MAGIC", "SERVED"));
        int admitted = 0;
        for (String[] w : rows) {
            String status = w[4];
            assertFalse("unclassified wiki row " + w[0], status.isEmpty() || status.startsWith("UNCLASSIFIED"));
            assertTrue("unknown status " + status, kinds.contains(status.split("[ :]")[0]));
            if (!status.startsWith("ADMITTED ")) continue;
            admitted++;
            int record = Integer.parseInt(status.split(" ")[1]);
            List<Native950HerbloreAssets.Row> l = byRecord.get(record);
            assertNotNull("admitted record " + record + " is not a table row (" + w[0] + ")", l);
            if (status.contains(":")) continue; // a noted wiki-internal conflict (e.g. infobox vs table)
            boolean match = false;
            for (Native950HerbloreAssets.Row r : l) {
                double xp = Native950HerbloreSkills11P2.WIKI_XP.containsKey(record) ? Native950HerbloreSkills11P2.WIKI_XP.get(record) : r.xp;
                int level = Native950HerbloreSkills11P2.batch(record) != null && (record == Native950HerbloreSkills11P2.BATCH_OVERLOAD || record == 55960) ? 120 : r.level; // SKILLS15 herblore: the workbench overload batch too
                match |= String.valueOf(level).equals(w[2]) && Math.abs(xp - Double.parseDouble(w[3])) < 0.01;
            }
            assertTrue("level/XP of " + w[0] + " differ from the wiki", match);
        }
        assertEquals(332, admitted); // SKILLS15 herblore: the 9 unfinished-overload rows now name the workbench records 55959-55967
    }

    @Test public void passTwoRowsCarryTheWikiValues() {
        Map<Integer, Native950HerbloreAssets.Row> rows = new HashMap<Integer, Native950HerbloreAssets.Row>();
        for (Native950HerbloreAssets.Row r : Native950HerbloreAssets.rows()) rows.put(r.record, r);
        int[][] wiki = {{60689, 15, 550}, {64021, 55, 1250}, {64029, 85, 2100}, {4844, 8, 400}, {10911, 65, 475}, {10919, 65, 525}, {10927, 65, 600}};
        for (int[] w : wiki) {
            Native950HerbloreAssets.Row r = rows.get(w[0]);
            assertNotNull("row " + w[0], r);
            assertEquals(w[1], r.level); assertEquals(w[2] / 10.0, r.xp, 1e-9);
        }
        // Guthix balance: only the 3-dose route (wiki: "Only a 3 dose restore potion may be used"); the finish keeps the
        // cache's 25 XP ("adding silver dust gives another 25"), so no wiki-over-cache override exists for it.
        for (int gone : new int[]{7652, 7656, 7658, 7660, 7664, 7666}) assertFalse("Guthix balance record " + gone, rows.containsKey(gone));
        assertTrue(rows.containsKey(7654) && rows.containsKey(7662));
        assertFalse(Native950HerbloreSkills11P2.WIKI_XP.containsKey(7662));
        assertEquals(1243.0, Native950HerbloreSkills11P2.WIKI_XP.get(51048), 0);
        // Sanfew chain keeps dose 3 (no dose upgrade through the struct).
        assertEquals(10911, rows.get(10919).pick);
        assertEquals(10919, rows.get(10927).pick);
        // Master cape batches: 5 from 4 / 4 from 3 / 5 from 4 (Template:Skill cape perks), 4x/3x XP.
        assertEquals(5, rows.get(48967).outCount); assertEquals(4000, rows.get(48967).xp, 0); assertEquals(19, rows.get(48967).returns);
        assertEquals(4, rows.get(49016).outCount); assertEquals(1800, rows.get(49016).xp, 0);
        assertEquals(5, rows.get(49041).outCount); assertEquals(3400, rows.get(49041).xp, 0);
        assertArrayEquals(new int[]{48967, 4, 5}, Native950HerbloreSkills11P2.batch(48967));
        assertArrayEquals(new int[]{49016, 3, 4}, Native950HerbloreSkills11P2.batch(49016));
    }

    @Test public void weaponPoisonTierFiveAndSaveValidation() {
        assertEquals(0.40, Native950WeaponPoison.TIER_PERCENT[5], 0); // Poison: 20, 25, 30, 35, 40%
        assertEquals(1000 * 0.40 * 1.30, Native950WeaponPoison.lifePoints(1000, 5, 0, 1), 1e-9);
        assertEquals(151, Native950WeaponPoison.TAG);
        assertTrue(Native950WeaponPoison.validSaved(new byte[]{1, 4, 0, 0, 4, (byte) 0xB0})); // 1200 ticks
        assertFalse(Native950WeaponPoison.validSaved(new byte[]{1, 4, 0, 0, 4, (byte) 0xB1}));
        assertFalse(Native950WeaponPoison.validSaved(new byte[]{2, 1, 0, 0, 0, 1}));
        assertFalse(Native950WeaponPoison.validSaved(new byte[]{1, 0, 0, 0, 0, 1}));
        assertFalse(Native950WeaponPoison.validSaved(new byte[]{1, 1, 0, 0, 1}));
        assertEquals(0.125, Native950WeaponPoison.CINDER_CHAIN, 0);
        assertArrayEquals(new int[]{41106, 41108}, Native950WeaponPoison.CINDERBANE);
    }

    @Test public void scrollOfCleansingSpeedUp() {
        assertEquals(0.125, Native950HerbloreSkills11P2.SPEED_CHANCE, 0); // 1 in 8
        assertEquals("Your Wasteless Herblore trait speeds up the creation of this potion.", Native950HerbloreSkills11P2.SPEED_MESSAGE);
        assertArrayEquals(new int[]{10142, 10143, 10144, 10145}, Native950HerbloreSkills11P2.TARS);
    }

    @Test public void decantingExtraLaddersAreWellFormed() {
        List<Native950HerbloreDecanting.Ladder> vials = new ArrayList<Native950HerbloreDecanting.Ladder>(), flasks = new ArrayList<Native950HerbloreDecanting.Ladder>();
        Native950HerbloreSkills11P2Decanting.extraLadders(vials, flasks);
        int kegs = 0, bursts = 0, mixes = 0;
        for (Native950HerbloreDecanting.Ladder l : vials) {
            if (l.keg) { kegs++; assertEquals(4, l.cap()); assertEquals(Native950HerbloreDecanting.CALQUAT_KEG, l.empty); }
            else if (l.empty == Native950HerbloreDecanting.POWERBURST_VIAL) { bursts++; assertEquals(4, l.cap()); }
            else { mixes++; assertEquals(2, l.cap()); assertEquals(Native950HerbloreDecanting.VIAL, l.empty); }
        }
        assertEquals(20, kegs); assertEquals(6, bursts); assertEquals(26, mixes);
        assertEquals(5, flasks.size());
        for (Native950HerbloreDecanting.Ladder l : flasks) { assertEquals(6, l.cap()); assertEquals(0, l.empty); }
    }
}
