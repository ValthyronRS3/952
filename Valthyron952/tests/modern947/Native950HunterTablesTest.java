package com.rs.game.player.client;

import com.rs.game.player.client.Native950HunterCreatures.Row;
import com.rs.game.player.client.Native950HunterCreatures.Trap;
import com.rs.game.player.client.Native950HunterCreatures.TrapDef;
import org.junit.Test;
import java.util.HashSet;
import java.util.Set;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Pure-table regression for the fourth-pass Hunter data. Every level and experience value
 * asserted here is the current RS3 wiki value for that creature (Template:Bird Snare Table,
 * Template:Box Trap Table, Deadfall trapping, Net trapping, Falconry); no cache is mounted.
 */
public final class Native950HunterTablesTest {

    private static Row row(String name) {
        for (Row candidate : Native950HunterCreatures.rows()) if (candidate.name.equals(name)) return candidate;
        throw new AssertionError("No Hunter row named " + name);
    }

    @Test public void birdSnareRowsAreTheCurrentWikiLevelsAndExperience() {
        assertEquals(1, row("Crimson swift").level);
        assertEquals(22.0, row("Crimson swift").xp, 1.0E-9);
        assertEquals(5, row("Golden warbler").level);
        assertEquals(41.0, row("Golden warbler").xp, 1.0E-9);
        assertEquals(9, row("Copper longtail").level);
        assertEquals(55.0, row("Copper longtail").xp, 1.0E-9);
        assertEquals(11, row("Cerulean twitch").level);
        assertEquals(61.0, row("Cerulean twitch").xp, 1.0E-9);
        assertEquals(19, row("Tropical wagtail").level);
        assertEquals(100.0, row("Tropical wagtail").xp, 1.0E-9);
        assertEquals(39, row("Wimpy bird").level);
        assertEquals(167.0, row("Wimpy bird").xp, 1.0E-9);
    }

    @Test public void boxTrapRowsCarryTheirWikiSummoningGatesAndBait() {
        assertEquals(27, row("Ferret").level);
        assertEquals(115.2, row("Ferret").xp, 1.0E-9);
        assertEquals(2132, row("Ferret").bait);
        assertFalse(row("Ferret").baitRequired);
        assertEquals(10, row("Gecko").summoning);
        assertEquals(80, row("Raccoon").summoning);
        assertEquals(95, row("Monkey").summoning);
        assertEquals(1964, row("Monkey").bait);
        assertTrue(row("Monkey").baitRequired);
        assertEquals(53, row("Chinchompa").level);
        assertEquals(198.4, row("Chinchompa").xp, 1.0E-9);
        assertEquals(63, row("Carnivorous chinchompa").level);
        assertEquals(230.5, row("Carnivorous chinchompa").xp, 1.0E-9);
        assertEquals(66, row("Pawya").level);
        assertEquals(400.0, row("Pawya").xp, 1.0E-9);
        assertTrue(row("Pawya").baitRequired);
        assertEquals(77, row("Grenwall").level);
        assertEquals(726.0, row("Grenwall").xp, 1.0E-9);
        assertTrue(row("Grenwall").baitRequired);
        assertEquals(121.0, row("Cobalt skillchompa").xp, 1.0E-9);
        assertEquals(176.0, row("Viridian skillchompa").xp, 1.0E-9);
        assertEquals(199.0, row("Azure skillchompa").xp, 1.0E-9);
        assertEquals(309.0, row("Crimson skillchompa").xp, 1.0E-9);
        assertEquals(410.0, row("Crystal skillchompa").xp, 1.0E-9);
    }

    @Test public void deadfallNetAndFalconryRowsMatchTheWiki() {
        assertEquals(23, row("Wild kebbit").level);
        assertEquals(128.0, row("Wild kebbit").xp, 1.0E-9);
        assertEquals(93.0, row("Barb-tailed kebbit").xp, 1.0E-9);
        assertEquals(155.0, row("Prickly kebbit").xp, 1.0E-9);
        assertEquals(48, row("Diseased kebbit").level);
        assertEquals(200.0, row("Diseased kebbit").xp, 1.0E-9);
        assertEquals(51, row("Sabre-toothed kebbit").level);
        assertEquals(29, row("Green salamander").level);
        assertEquals(76.0, row("Green salamander").xp, 1.0E-9);
        assertEquals(29.0, row("Baby squirrel").xp, 1.0E-9);
        assertEquals(60, row("Baby squirrel").summoning);
        assertTrue(row("Baby squirrel").baitRequired);
        assertEquals(204.0, row("Orange salamander").xp, 1.0E-9);
        assertEquals(250.0, row("Penguin").xp, 1.0E-9);
        assertEquals(224.0, row("Red salamander").xp, 1.0E-9);
        assertEquals(517.0, row("Black salamander").xp, 1.0E-9);
        assertEquals(43, row("Spotted kebbit").level);
        assertEquals(42.0, row("Spotted kebbit").xp, 1.0E-9);
        assertEquals(57, row("Dark kebbit").level);
        assertEquals(99.0, row("Dark kebbit").xp, 1.0E-9);
        assertEquals(69, row("Dashing kebbit").level);
        assertEquals(156.0, row("Dashing kebbit").xp, 1.0E-9);
    }

    /** Each creature's own page: "Guaranteed minimum 2 at level N Agility". */
    @Test public void multiCatchThresholdsArePerCreature() {
        assertEquals(70, row("Chinchompa").multiAgility);
        assertEquals(77, row("Carnivorous chinchompa").multiAgility);
        assertEquals(42, row("Cobalt skillchompa").multiAgility);
        assertEquals(64, row("Viridian skillchompa").multiAgility);
        assertEquals(81, row("Azure skillchompa").multiAgility);
        assertEquals(94, row("Crimson skillchompa").multiAgility);
        assertEquals(99, row("Crystal skillchompa").multiAgility);
        assertEquals(0, row("Ferret").multiAgility);
        assertEquals(0, row("Wild kebbit").multiAgility);
    }

    @Test public void everyNpcIdMapsToExactlyOneRowAndEveryRowHasARewardAndATrapKind() {
        Set<Integer> seen = new HashSet<Integer>();
        for (Row r : Native950HunterCreatures.rows()) {
            assertTrue(r.name, r.level >= 1 && r.level <= 120);
            assertTrue(r.name, r.xp > 0.0);
            assertFalse(r.name, r.rewards.isEmpty() && !Native950HunterSkills15Traps.released(r)); // SKILLS15 hunter: the yellow salamander is released on catch (wiki)
            assertTrue(r.name, r.npcIds.length > 0 || r.trap == Trap.RABBIT_SNARE); // SKILLS11 hunter: the white rabbit is a flushed spotanim
            for (int id : r.npcIds) {
                assertTrue("duplicate NPC id " + id, seen.add(Integer.valueOf(id)));
                assertEquals(r, Native950HunterCreatures.forNpc(id));
            }
            // Item traps name their own caught morph; anchored ones inherit it from the trap table.
            if (r.trap == Trap.SNARE || r.trap == Trap.BOX || r.trap == Trap.TORTLE || r.trap == Trap.MARASAMAW
                    || r.trap == Trap.MAGIC_BOX || r.trap == Trap.RABBIT_SNARE) assertTrue(r.name, r.caught > 0); // big8 arc: tortle trap is an item trap; BIG8P2 dnd: so is the marasamaw plant
            else assertEquals(r.name, -1, r.caught);
        }
        assertNull(Native950HunterCreatures.forNpc(1));
    }

    /** Hunter#Multiple traps: 1 -> 2, 30 -> 3, 60 -> 4, 80 -> 5; a deadfall is always single. */
    @Test public void trapCountTableMatchesTheWiki() {
        assertEquals(2, Native950HunterCreatures.maximumTraps(Trap.SNARE, 1));
        assertEquals(2, Native950HunterCreatures.maximumTraps(Trap.SNARE, 29));
        assertEquals(3, Native950HunterCreatures.maximumTraps(Trap.SNARE, 30));
        assertEquals(3, Native950HunterCreatures.maximumTraps(Trap.BOX, 59));
        assertEquals(4, Native950HunterCreatures.maximumTraps(Trap.BOX, 60));
        assertEquals(4, Native950HunterCreatures.maximumTraps(Trap.NET, 79));
        assertEquals(5, Native950HunterCreatures.maximumTraps(Trap.NET, 80));
        assertEquals(5, Native950HunterCreatures.maximumTraps(Trap.BOX, 120));
        assertEquals(1, Native950HunterCreatures.maximumTraps(Trap.DEADFALL, 1));
        assertEquals(1, Native950HunterCreatures.maximumTraps(Trap.DEADFALL, 120));
        assertEquals(1, Native950HunterCreatures.maximumTraps(null, 99));
    }

    @Test public void layLevelIsTheLowestCreatureOfEachTrapKind() {
        assertEquals(1, Native950HunterTraps.layLevel(Trap.SNARE));
        assertEquals(27, Native950HunterTraps.layLevel(Trap.BOX));
        assertEquals(23, Native950HunterTraps.layLevel(Trap.DEADFALL));
        assertEquals(29, Native950HunterTraps.layLevel(Trap.NET));
    }

    @Test public void penguinActorsResolveAllThreeMethodsWithoutDuplicatingSpeciesRows() {
        for (int id = 8688; id <= 8692; id++) {
            Row net = Native950HunterCreatures.forNpc(id, Trap.NET);
            Row box = Native950HunterCreatures.forNpc(id, Trap.BOX);
            Row deadfall = Native950HunterCreatures.forNpc(id, Trap.DEADFALL);
            assertEquals(net, Native950HunterCreatures.forNpc(id));
            assertEquals(50, net.level); assertEquals(250, net.xp, 0);
            assertEquals(56, box.level); assertEquals(150, box.xp, 0);
            assertEquals(51, deadfall.level); assertEquals(210, deadfall.xp, 0);
            assertEquals(14832, net.rewards.get(0).id);
            assertNull(Native950HunterCreatures.forNpc(id, Trap.SNARE));
        }
        assertNull(Native950HunterCreatures.forNpc(5428));
        assertNotNull(Native950HunterCreatures.forAnchor(43483));
        assertNotNull(Native950HunterCreatures.forAnchor(43462));
    }

    @Test public void trapDefinitionsAreItemOrAnchoredButNeverBoth() {
        int items = 0, anchored = 0;
        for (TrapDef def : Native950HunterCreatures.traps()) {
            assertTrue(def.laid > 0 && def.failed > 0);
            if (def.trap.isItem()) {
                items++;
                assertTrue(def.trapItem > 0);
                assertEquals(0, def.anchor);
                assertEquals(-1, def.caught);
                assertNotNull(Native950HunterCreatures.forTrapItem(def.trapItem));
            } else {
                anchored++;
                assertEquals(0, def.trapItem);
                assertTrue(def.anchor > 0);
                assertTrue(def.caught > 0);
                assertEquals(def, Native950HunterCreatures.forAnchor(def.anchor));
            }
        }
        assertEquals(6, items); // snare, box, (big8 arc) the tortle trap, (BIG8P2 dnd) the marasamaw plant, (SKILLS11 hunter) magic box + rabbit snare
        assertEquals(11, anchored); // Includes Penguin Hunter net and deadfall anchors; SKILLS15 hunter: + the Sophanem rockodile (plover birds).
        assertNull(Native950HunterCreatures.forTrapItem(1511));
        assertNull(Native950HunterCreatures.forAnchor(1511));
        assertTrue(Trap.DEADFALL.single());
        assertFalse(Trap.BOX.single());
        assertTrue(Trap.BOX.isItem());
        assertFalse(Trap.NET.isItem());
    }

    /**
     * No Hunter catch formula is published anywhere on the wiki, so the 910 curve's shape is
     * kept and only the one published modifier - bait raising the capture rate by 30% - rides
     * on top of it. This test pins the declared approximation so it cannot drift silently.
     */
    @Test public void declaredCatchChanceCurve() {
        assertEquals(35, Native950HunterTraps.catchChance(1, 1, false));
        assertEquals(45, Native950HunterTraps.catchChance(1, 1, true));
        assertEquals(35, Native950HunterTraps.catchChance(1, 97, false));
        assertEquals(55, Native950HunterTraps.catchChance(37, 27, false));
        assertEquals(71, Native950HunterTraps.catchChance(37, 27, true));
        assertEquals(90, Native950HunterTraps.catchChance(120, 1, false));
        assertEquals(95, Native950HunterTraps.catchChance(120, 1, true));
        assertEquals(35, Native950Falconry.catchChance(43, 43));
        assertEquals(95, Native950Falconry.catchChance(120, 43));
    }

    /** Butterfly netting#Barehanded: 80/75 -> 276+50, 85/80 -> 318+70, 90/85 -> 355+100, 95/90 -> 475+125. */
    @Test public void barehandedButterflyRowsAreTheWikiValues() {
        assertArrayEquals(new int[]{5085, 80, 75, 276, 50}, Native950Barehanded.rowForNpc(5085));
        assertArrayEquals(new int[]{5084, 85, 80, 318, 70}, Native950Barehanded.rowForNpc(5084));
        assertArrayEquals(new int[]{5083, 90, 85, 355, 100}, Native950Barehanded.rowForNpc(5083));
        assertArrayEquals(new int[]{5082, 95, 90, 475, 125}, Native950Barehanded.rowForNpc(5082));
        assertNull(Native950Barehanded.rowForNpc(1028));
        assertEquals(40, Native950Barehanded.catchChance(80, 80));
        assertEquals(60, Native950Barehanded.catchChance(90, 80));
        assertEquals(95, Native950Barehanded.catchChance(120, 80));
    }

    @Test public void multiCatchIsGuaranteedAtTheThresholdAndScalesBelowIt() {
        Row chinchompa = row("Chinchompa"), ferret = row("Ferret");
        assertEquals(1, Native950HunterTraps.multiCatch(ferret, 120, bound -> 0));
        assertEquals(2, Native950HunterTraps.multiCatch(chinchompa, 70, bound -> 0));
        assertEquals(6, Native950HunterTraps.multiCatch(chinchompa, 99, bound -> 4));
        // Below the guarantee the roll decides: the highest roll always fails, the lowest wins.
        assertEquals(1, Native950HunterTraps.multiCatch(chinchompa, 35, bound -> bound - 1));
        assertEquals(2, Native950HunterTraps.multiCatch(chinchompa, 35, bound -> 0));
        assertEquals(1, Native950HunterTraps.multiCatch(chinchompa, 0, bound -> 0));
    }
}
