package com.rs.game.player.client;

import org.junit.Test;

import java.util.List;
import java.util.Random;

import static org.junit.Assert.*;

/**
 * Fourth-pass Mining tables: rock statistics, levelling thresholds, gem weight renormalisation, ore box capacity and
 * the bounded ore box save block. Pure lookups, so no cache is required.
 */
public class Native950MiningDataTest {

    @Test
    public void coreRockStatisticsMatchTheWikiTable() {
        Native950MiningData.Rock copper = Native950MiningData.rock("Copper rock");
        assertNotNull(copper);
        assertEquals(1, copper.level);
        assertEquals(40, copper.durability);
        assertEquals(0, copper.hardness);
        assertEquals(0.66, copper.xpMultiplier, 0.0001);
        assertEquals(436, copper.outputItem);
        assertTrue(copper.core);

        Native950MiningData.Rock mithril = Native950MiningData.rock("mithril rock");
        assertEquals(240, mithril.durability);
        assertEquals(30, mithril.hardness);
        assertEquals(0.72, mithril.xpMultiplier, 0.0001);
        // The Mining Guild resource-dungeon vein is the same rock.
        assertSame(mithril, Native950MiningData.rock("Mithril vein"));

        Native950MiningData.Rock animica = Native950MiningData.rock("dark animica rock");
        assertEquals(90, animica.level);
        assertEquals(2000, animica.durability);
        assertEquals(225, animica.hardness);
        assertEquals(0.84, animica.xpMultiplier, 0.0001);

        Native950MiningData.Rock primal = Native950MiningData.rock("promethium rock");
        assertEquals(100, primal.level);
        assertEquals(3000, primal.durability);
        assertEquals(275, primal.hardness);
        assertEquals(57193, primal.outputItem);
    }

    @Test
    public void nonCoreRockStatisticsWereCorrectedFromTheWiki() {
        assertEquals(50, Native950MiningData.rock("clay rock").durability);
        assertEquals(0.66, Native950MiningData.rock("clay rock").xpMultiplier, 0.0001);
        assertEquals(75, Native950MiningData.rock("soft clay rock").level);
        assertEquals(75, Native950MiningData.rock("soft clay rock").durability);
        assertEquals(140, Native950MiningData.rock("silver rock").durability);
        assertEquals(15, Native950MiningData.rock("silver rock").hardness);
        assertEquals(200, Native950MiningData.rock("gold rock").durability);
        assertEquals(50, Native950MiningData.rock("gold rock").hardness);
        assertEquals(400, Native950MiningData.rock("granite rock").durability);
        assertEquals(150, Native950MiningData.rock("sandstone rock").durability);
        assertEquals(10, Native950MiningData.rock("limestone rock").level);
        assertEquals(3211, Native950MiningData.rock("limestone rock").outputItem);
        assertEquals(1, Native950MiningData.rock("common gem rock").level);
        assertEquals(20, Native950MiningData.rock("uncommon gem rock").level);
        assertEquals(25, Native950MiningData.rock("precious gem rock").level);
        assertEquals(23, Native950MiningData.rock("rare gem rock").level);
        assertEquals(75, Native950MiningData.rock("prifddinas gem rock").level);
        // Seren stones never drain stamina and give a stackable corrupted ore.
        Native950MiningData.Rock seren = Native950MiningData.rock("seren stone");
        assertEquals(89, seren.level);
        assertEquals(2000, seren.durability);
        assertEquals(1.2, seren.xpMultiplier, 0.0001);
        assertEquals(32262, seren.outputItem);
        assertFalse(seren.staminaDrain);
        // Concentrated deposits yield five ore.
        assertEquals(5, Native950MiningData.rock("concentrated coal deposit").quantity);
        assertEquals(5, Native950MiningData.rock("concentrated gold deposit").quantity);
        assertEquals(4, Native950MiningData.rock("rune essence").quantity);
        assertTrue(Native950MiningData.rock("rune essence").essence);
    }

    @Test
    public void criticalChanceStacksTheBaseAndTheRockThreshold() {
        Native950MiningData.Rock runite = Native950MiningData.rock("runite rock");
        // Wiki example: runite at Mining 60 is 15 % base + 10 % rock = 25 %.
        assertEquals(0.25, runite.criticalChance(60), 0.0001);
        assertEquals(0.10, runite.criticalChance(50), 0.0001);
        assertEquals(0.15, runite.criticalChance(56), 0.0001);
        assertEquals(0.30, runite.criticalChance(85), 0.0001);
        // Non-core rocks only get the base increases.
        Native950MiningData.Rock granite = Native950MiningData.rock("granite rock");
        assertEquals(0.10, granite.criticalChance(58), 0.0001);
        assertEquals(0.15, granite.criticalChance(59), 0.0001);
        assertEquals(0.20, granite.criticalChance(85), 0.0001);
    }

    @Test
    public void doubleOreRockertunityAndGeodeThresholdsComeFromTheirTables() {
        Native950MiningData.Rock copper = Native950MiningData.rock("copper rock");
        assertEquals(0, copper.doubleOrePercent(3));
        assertEquals(5, copper.doubleOrePercent(4));
        assertEquals(10, copper.doubleOrePercent(5));
        assertEquals(4, copper.rockertunityMultiplier(5));
        assertEquals(5, copper.rockertunityMultiplier(6));
        assertEquals(0, copper.geodePercent(4));
        assertEquals(5, copper.geodePercent(5));
        assertEquals(10, copper.geodePercent(8));

        Native950MiningData.Rock animica = Native950MiningData.rock("light animica rock");
        assertEquals(6, animica.rockertunityMultiplier(96));
        assertEquals(10, animica.doubleOrePercent(98));
        assertEquals(15, animica.geodePercent(97));
        assertEquals(44817, animica.geodeItem());
        assertEquals(44816, copper.geodeItem());

        // Non-core rocks have no levelling benefits at all.
        Native950MiningData.Rock gold = Native950MiningData.rock("gold rock");
        assertEquals(0, gold.doubleOrePercent(99));
        assertEquals(0, gold.geodePercent(99));
        assertEquals(-1, gold.geodeItem());
        assertFalse(gold.rockertunity);
        // Concentrated coal keeps rockertunities but is always x4 and uses coal's geode threshold.
        Native950MiningData.Rock coalDeposit = Native950MiningData.rock("concentrated coal deposit");
        assertTrue(coalDeposit.rockertunity);
        assertEquals(4, coalDeposit.rockertunityMultiplier(120));
        assertEquals(10, coalDeposit.geodePercent(70));
    }

    @Test
    public void gemTablesDropLockedRowsAndRenormaliseTheRest() {
        List<Native950MiningData.Drop> common = Native950MiningData.gems("common_gem");
        assertEquals(4, common.size());
        // At level 1 only lapis lazuli (25) and opal (30) are unlocked, so those 55 weight units share 100 %.
        int lapis = 0, opal = 0;
        Random random = new Random(12345);
        for (int i = 0; i < 5000; i++) {
            Native950MiningData.Drop drop = Native950MiningData.roll(common, 1, random);
            assertNotNull(drop);
            if (drop.itemId == 21345) lapis++;
            else if (drop.itemId == 1625) opal++;
            else fail("Locked gem " + drop.itemId + " rolled at Mining 1");
        }
        assertEquals(5000, lapis + opal);
        assertEquals(25 / 55.0, lapis / 5000.0, 0.03);
        // Red topaz unlocks at 16; jade at 13.
        boolean jade = false, topaz = false;
        for (int i = 0; i < 5000; i++) {
            int id = Native950MiningData.roll(common, 16, random).itemId;
            jade |= id == 1627;
            topaz |= id == 1629;
        }
        assertTrue(jade && topaz);
        // Sandstone is an even 1/4 split and granite is 33/33/34.
        assertEquals(4, Native950MiningData.gems("sandstone").size());
        assertEquals(3, Native950MiningData.gems("granite").size());
    }

    @Test
    public void oreBoxCapacityFollowsTheItemLevelAndFixedRows() {
        Native950MiningData.OreBoxItem copper = Native950MiningData.boxItem(436);
        assertEquals(0, copper.tier);
        assertEquals(7, copper.capacityLevel);
        assertEquals(100, copper.capacity(6));
        assertEquals(120, copper.capacity(7));
        assertEquals(44799, copper.spiritItem);
        // Silver, gold and platinum never get the +20.
        assertEquals(100, Native950MiningData.boxItem(442).capacity(99));
        assertEquals(100, Native950MiningData.boxItem(444).capacity(99));
        assertEquals(100, Native950MiningData.boxItem(59207).capacity(120));
        // The primal ore box is the tier-10 box at Smithing 100 and the primal spirit is shared.
        assertEquals(10, Native950MiningData.box(57172).tier);
        assertEquals(100, Native950MiningData.box(57172).smithingLevel);
        assertEquals(44797, Native950MiningData.box(57172).previousBox);
        assertEquals(57174, Native950MiningData.boxItem(57175).spiritItem);
        assertEquals(57174, Native950MiningData.boxItem(57193).spiritItem);
        assertEquals(102, Native950MiningData.boxItem(57193).capacityLevel);
    }

    @Test
    public void oreBoxSnapshotValidationIsBounded() {
        assertEquals(0, Native950OreBox.validateSnapshot(null).length);
        assertArrayEquals(new int[]{436, 120, 453, 100}, Native950OreBox.validateSnapshot(new int[]{436, 120, 453, 100}));
        for (int[] bad : new int[][]{{436}, {436, 0}, {436, 151}, {436, 5, 436, 5}, {1, 5}, new int[130]}) {
            boolean refused = false;
            try { Native950OreBox.validateSnapshot(bad); } catch (IllegalArgumentException expected) { refused = true; }
            assertTrue("Invalid ore box snapshot admitted", refused);
        }
    }

    /**
     * The version5 ore box block on the wire: a well-formed pair round-trips, versions 1-4 still decode with an empty
     * box, and a hostile pair count, item id or amount is refused instead of being trusted.
     */
    @Test
    public void versionFiveOreBoxBlockIsBoundedOnDecodeAndOlderVersionsStillDecode() throws Exception {
        byte[] empty = Native950SkillProgress.EMPTY.encode();
        assertEquals(0, decode(empty).oreBox().length);

        assertArrayEquals(new int[]{436, 120}, decode(withOreBox(empty, new int[]{436, 120})).oreBox());
        assertArrayEquals(new int[]{436, 120, 453, 100},
                decode(withOreBox(empty, new int[]{436, 120, 453, 100})).oreBox());
        // The blocks that follow the ore box in the consolidated layout are still readable afterwards.
        assertArrayEquals(new int[]{0}, decode(withOreBox(empty, new int[]{436, 120})).familiarStorage());
        assertArrayEquals(new int[0], decode(withOreBox(empty, new int[]{436, 120})).woodBoxes());

        // Version 4 (no version-5 section at all) still decodes, with an empty box.
        byte[] version4 = java.util.Arrays.copyOf(empty, VERSION5_START);
        version4[3] = 4;
        assertEquals(0, decode(version4).oreBox().length);

        // A pair count beyond the bound drops the ore box alone; it never fails the profile, because
        // Native950SaveStore.decode has no per-section fallback (see temp/skills4/SCHEMA-V5.md).
        byte[] hostileCount = empty.clone();
        hostileCount[ORE_BOX_BLOCK] = (byte) 0xff;
        hostileCount[ORE_BOX_BLOCK + 1] = (byte) 0xff;
        assertEquals(0, decode(hostileCount).oreBox().length);

        for (int[] hostile : new int[][]{{436, 0}, {436, 151}, {436, 65535}, {999999, 5}, {436, 5, 436, 5}}) {
            // The bound itself still rejects the array...
            try { Native950OreBox.validateSnapshot(hostile); fail("Hostile ore box block accepted"); }
            catch (IllegalArgumentException expected) { /* rejected by validateSnapshot */ }
            // ...and decode() drops only the ore box, keeping the rest of the saved profile.
            Native950SkillProgress decoded = decode(withOreBox(empty, hostile));
            assertEquals(0, decoded.oreBox().length);
            assertArrayEquals(Native950RunecraftingPouches.defaults(), decoded.runecraftingPouches());
        }
    }

    private static Native950SkillProgress decode(byte[] bytes) throws java.io.IOException {
        return Native950SkillProgress.decode(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes)));
    }

    /**
     * Offsets into the consolidated version-5 layout (temp/skills4/SCHEMA-V5.md), computed FORWARD from
     * the header so that a block appended later cannot move them. The ore box is field V2: it follows the
     * fixed-width Fletching, melee, Prayer and Runecrafting blocks and the length-prefixed Dungeoneering
     * block, and is itself followed by the Summoning and Woodcutting blocks.
     */
    private static final int VERSION5_START = 4 + 128 * 4 + 64 * 4 + 2 * 4 + 4 + 4 + 1 + 4 + 1 + 2 + 8 + 2;
    private static final int ORE_BOX_BLOCK = VERSION5_START + 1 + 1 + 12
            + Native950SkillProgress.RUNECRAFTING_BLOCK_BYTES + 2;
    /** Summoning (points + carried count) and Woodcutting (length) of an EMPTY encoding. */
    private static final int AFTER_ORE_BOX = 2 + 2;

    /** Replaces the (0 pair) version-5 ore box block of an encoding with the given (itemId, amount) pairs. */
    private static byte[] withOreBox(byte[] encoded, int[] pairs) throws java.io.IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        out.write(encoded, 0, ORE_BOX_BLOCK);
        java.io.DataOutputStream data = new java.io.DataOutputStream(out);
        data.writeShort(pairs.length / 2);
        for (int i = 0; i < pairs.length; i += 2) { data.writeInt(pairs[i]); data.writeShort(pairs[i + 1]); }
        data.flush();
        out.write(encoded, encoded.length - AFTER_ORE_BOX, AFTER_ORE_BOX);
        return out.toByteArray();
    }

    @Test
    public void unlimitedSandstoneRowsMatchCurrentWikiAndDoNotDrainStamina() {
        String[] keys = {"red_sandstone", "crystal_sandstone"};
        int[] durability = {650, 750};
        int[] outputs = {23194, 32847};
        for (int i = 0; i < keys.length; i++) {
            Native950MiningData.Rock rock = Native950MiningData.rockByKey(keys[i]);
            assertNotNull(keys[i], rock);
            assertEquals(81, rock.level);
            assertEquals(durability[i], rock.durability);
            assertEquals(180, rock.hardness);
            assertEquals(0.50, rock.xpMultiplier, 0.0001);
            assertEquals(outputs[i], rock.outputItem);
            assertEquals(1, rock.quantity);
            assertFalse(rock.core);
            assertFalse(rock.staminaDrain);
            assertFalse(rock.rockertunity);
            assertEquals('-', rock.geodeType);
            assertEquals(0, rock.geodePercent(120));
        }
    }

    @Test
    public void everyRockNamesAtLeastOneCacheNameAndAValidOutput() {
        // SKILLS15 mining: 47 -> 52 with the five rocks the 2721 map places (havensilver, solid crystal, meteorite, moulding guard, crust).
        assertEquals(52, Native950MiningData.rocks().size());
        for (Native950MiningData.Rock rock : Native950MiningData.rocks()) {
            assertTrue(rock.key, rock.cacheNames.length >= 1);
            assertTrue(rock.key, rock.level >= 1 && rock.level <= 120);
            assertTrue(rock.key, rock.durability > 0);
            assertTrue(rock.key, rock.xpMultiplier > 0);
            boolean output = rock.outputItem > 0 || rock.essence || !Native950MiningData.gems(rock.gemKey).isEmpty()
                    || rock.noOutput && "crust".equals(rock.key); // SKILLS15 mining: crust fills the Liquid Gold Nymph bar
            assertTrue("No output for " + rock.key, output);
        }
    }
}
