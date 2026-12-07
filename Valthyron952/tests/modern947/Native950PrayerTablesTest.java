package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Pure-logic cover for the fourth-pass Prayer tables: the remains/altar rows themselves, the
 * offering multipliers, the cremation success chart, the bounded saved state and the version 5
 * Native950SkillProgress block. Nothing here opens the cache; the cache identity of every row is
 * checked by Native950PrayerFourthPassAcceptance instead.
 */
public class Native950PrayerTablesTest {
    private EmbeddedChannel channel;
    private Player player;

    @Before public void setup() {
        channel = new EmbeddedChannel();
        player = Player.createNative950("prayer-tables", new WorldTile(3217, 3258, 0), channel);
        player.setActive(true);
    }
    @After public void cleanup() { channel.finishAndReleaseAll(); }

    private void level(int skill, int value) {
        player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, value));
        player.getSkills().setLevelWithoutRefresh(skill, value);
    }
    private static Native950PrayerRemains.Row row(int id) {
        Native950PrayerRemains.Row row = Native950PrayerRemains.table(id);
        assertNotNull("Missing remains row " + id, row);
        return row;
    }

    // ------------------------------------------------------------------ remains

    @Test public void everyRemainsRowIsWellFormedUniqueAndConsistent() {
        List<Native950PrayerRemains.Row> rows = Native950PrayerRemains.rows();
        assertEquals(58, rows.size());
        Set<Integer> ids = new HashSet<>();
        for (Native950PrayerRemains.Row row : rows) {
            assertTrue("Duplicate remains id " + row.id, ids.add(row.id));
            assertTrue("Non-positive base XP " + row.id, row.xp10 > 0);
            assertEquals(row.ash ? "Scatter" : "Bury", row.option());
            assertEquals(row.ash ? 445 : 827, row.animation());
            assertEquals(row.ash, row.graphic() >= 0);
            if (row.ash) assertEquals("Ashes never grind into bonemeal", 0, row.bonemeal);
            if (row.ecto && !row.ash) assertTrue("Ground bone without bonemeal " + row.id, row.bonemeal != 0);
            if (row.dungeon) assertFalse("Daemonheim copy offered on the surface " + row.id, row.altar || row.ecto);
            if (row.ash) assertFalse("Powder of burials never affects ashes " + row.id, row.powder);
        }
        // Wiki "Ancient bones" and "Colossal bone": neither may be offered, ground or cremated.
        for (int id : new int[]{15410, 60333}) {
            assertFalse(row(id).altar);
            assertFalse(row(id).ecto);
            assertFalse(row(id).powder);
        }
    }

    @Test public void baseExperienceIsTheCacheParameterTheWikiPublishes() {
        // Fixed inaccuracies A1-A11: every one of these was wrong in the 910 Burying/AshScattering tables.
        assertEquals(4.5, row(526).experience(), 0);    // Bones (was 5)
        assertEquals(5.3, row(530).experience(), 0);    // Bat bones (was 6)
        assertEquals(4.5, row(2859).experience(), 0);   // Wolf bones (was 8)
        assertEquals(132.5, row(30209).experience(), 0);// Airut bones (was 132)
        assertEquals(4.0, row(20264).experience(), 0);  // Impious ashes (was 25)
        assertEquals(12.5, row(20266).experience(), 0); // Accursed ashes (was 50)
        assertEquals(62.5, row(20268).experience(), 0); // Infernal ashes (was 130)
        assertEquals(90.0, row(33260).experience(), 0); // Tortured ashes, surface id (was 32945 at 160)
        assertEquals(62.5, row(32945).experience(), 0); // Tortured ashes, Daemonheim copy
        assertEquals(200.0, row(34159).experience(), 0);// Searing ashes (was 230)
        assertEquals(180.0, row(18832).experience(), 0);// Frost dragon bones, surface id (was 18830 only)
        // New rows the audit added.
        assertEquals(4.5, row(528).experience(), 0);
        assertEquals(5.0, row(3183).experience(), 0);
        assertEquals(22.5, row(4812).experience(), 0);
        assertEquals(84.0, row(4830).experience(), 0);
        assertEquals(96.0, row(4832).experience(), 0);
        assertEquals(140.0, row(14793).experience(), 0);
        assertEquals(15.0, row(10976).experience(), 0);
        assertEquals(15.0, row(10977).experience(), 0);
        assertEquals(170.0, row(48075).experience(), 0);
        assertEquals(160.0, row(51858).experience(), 0);
        assertEquals(257.0, row(23031).experience(), 0);
        assertEquals(257.0, row(23032).experience(), 0);
        assertEquals(200.0, row(15410).experience(), 0);
        assertEquals(400.0, row(60333).experience(), 0);
        assertEquals(500.0, row(41058).experience(), 0); // wiki "Bone of convention": base 500, no grinding
    }

    @Test public void offeringMultipliersFollowTheWiki() {
        Native950PrayerRemains.Row bones = row(526);
        assertEquals(6.75, bones.altarExperience(150), 1.0e-9);   // 150% at an ordinary altar
        assertEquals(15.75, bones.altarExperience(350), 1.0e-9);  // 350% at a tier-4 Chaos Temple
        assertEquals(18.0, bones.ectofuntusExperience(), 1.0e-9); // 400% at the Ectofuntus
        assertEquals(11.25, bones.experience() * Native950Prayer.CREMATION_PRAYER, 1.0e-9);
        assertEquals(9.0, bones.experience() * Native950Prayer.CREMATION_FIREMAKING, 1.0e-9);
        assertEquals(15.75, bones.experience() * Native950Prayer.POWDER_MULTIPLIER, 1.0e-9);
        // The wiki Ectofuntus table: dragon bones 288, big bones 60, impious ashes 16.
        assertEquals(288.0, row(536).ectofuntusExperience(), 1.0e-9);
        assertEquals(60.0, row(532).ectofuntusExperience(), 1.0e-9);
        assertEquals(16.0, row(20264).ectofuntusExperience(), 1.0e-9);
    }

    @Test public void everyBonemealPotMapsBackToExactlyOneRow() {
        List<Integer> pots = Native950PrayerRemains.bonemealIds();
        assertEquals(new HashSet<>(pots).size(), pots.size());
        for (Native950PrayerRemains.Row entry : Native950PrayerRemains.rows())
            if (entry.bonemeal != 0) assertTrue("Unmapped bonemeal " + entry.bonemeal, pots.contains(entry.bonemeal));
        assertTrue(pots.contains(4255)); // Bones -> bonemeal
        assertTrue(pots.contains(4257)); // Big bones, long/curved bone and the troll bones share big bonemeal
        assertEquals(4257, row(10976).bonemeal);
        assertEquals(4257, row(23032).bonemeal);
        assertFalse("Ancient bones may not be ground", pots.contains(row(15410).bonemeal));
    }

    // ------------------------------------------------------------------ altars

    @Test public void altarTableCarriesTheWikiBehaviourOfEveryKind() {
        assertEquals(35, Native950PrayerAltars.rows().size()); // + 9 Fort Forinthry chapel children, plus Bandos's remains
        assertEquals(150, Native950PrayerAltars.table(88557).offerPercent); // Bandos's remains, Goblin Village
        assertEquals(20, Native950PrayerAltars.table(3521).flatPoints);  // Altar of nature +20
        assertEquals(0, Native950PrayerAltars.table(3521).offerOption);
        Native950PrayerAltars.Altar ordinary = Native950PrayerAltars.table(409);
        assertEquals(150, ordinary.offerPercent);
        assertEquals(0, ordinary.flatPoints);
        assertEquals(100, ordinary.pointPercent);
        assertEquals(20, Native950PrayerAltars.table(2640).flatPoints);   // Edgeville Monastery +20
        assertEquals(115, Native950PrayerAltars.table(47120).pointPercent); // Altar of Zaros +15%
        assertEquals(0, Native950PrayerAltars.table(47120).offerOption);    // Pray only, no Offer
        assertTrue(Native950PrayerAltars.table(114748).summoning);          // Altar of War
        assertEquals(0, Native950PrayerAltars.table(114748).offerOption);
        assertTrue(Native950PrayerAltars.table(122374).wildernessTier);
        assertFalse(Native950PrayerAltars.table(61).wildernessTier);        // Varrock sewers is not tiered
        for (Native950PrayerAltars.Altar altar : Native950PrayerAltars.rows()) {
            assertTrue("Altar without a Pray option " + altar.id, altar.prayOption >= 1);
            // SKILLS11P2 prayer: only the Fort chapel children (Template:Chapel tiers) offer above 150%.
            if (altar.chapelTier == 0) assertTrue("Offering below 150% " + altar.id, altar.offerPercent == 0 || altar.offerPercent == 150);
            else assertEquals("Chapel tier " + altar.chapelTier + " " + altar.id, new int[]{0, 200, 250, 300}[altar.chapelTier], altar.offerPercent);
        }
    }

    @Test public void everyMultiLocParentResolvesToAnAltarRow() {
        assertEquals(new HashSet<>(Arrays.asList(118321, 35400, 67369, 10638, 124893)), Native950PrayerAltars.parentIds()); // SKILLS11P2 prayer: fort chapel
        for (int parent : Native950PrayerAltars.parentIds())
            assertNull("A parent must not itself be an altar row " + parent, Native950PrayerAltars.table(parent));
        assertNotNull(Native950PrayerAltars.table(36972));  // Lumbridge church child
        assertNotNull(Native950PrayerAltars.table(67372));  // Taverley Altar of Guthix child
        assertNotNull(Native950PrayerAltars.table(127764)); // Entrana church child
    }

    @Test public void wildernessTierOnlyRaisesTheChaosTempleOffering() {
        Native950PrayerAltars.Altar chaos = Native950PrayerAltars.table(122374);
        Native950PrayerAltars.Altar ordinary = Native950PrayerAltars.table(409);
        for (int tier = 0; tier <= Native950PrayerState.MAX_WILDERNESS_TIER; tier++) {
            Native950PrayerState.setWildernessTier(player, tier);
            assertEquals(150 + 50 * tier, Native950PrayerAltars.offerPercent(player, chaos));
            assertEquals(150, Native950PrayerAltars.offerPercent(player, ordinary));
        }
        for (int bad : new int[]{-1, 5, 99}) {
            try { Native950PrayerState.setWildernessTier(player, bad); fail("Tier " + bad + " accepted"); }
            catch (IllegalArgumentException expected) { /* bounded */ }
        }
        assertEquals(4, Native950PrayerState.wildernessTier(player));
        assertEquals(0, Native950PrayerAltars.offerPercent(player, Native950PrayerAltars.table(47120)));
    }

    @Test public void rechargedPointsFollowTheAltarAndTheLevel() {
        level(Skills.PRAYER, 70);
        assertEquals(700, Native950PrayerAltars.maximumPoints(player, Native950PrayerAltars.table(409)));
        assertEquals(720, Native950PrayerAltars.maximumPoints(player, Native950PrayerAltars.table(2640)));
        assertEquals(805, Native950PrayerAltars.maximumPoints(player, Native950PrayerAltars.table(47120)));
        level(Skills.PRAYER, 99);
        assertEquals(990, Native950PrayerAltars.maximumPoints(player, Native950PrayerAltars.table(24343)));
        assertEquals(1010, Native950PrayerAltars.maximumPoints(player, Native950PrayerAltars.table(2640)));
    }

    // ------------------------------------------------------------------ cremation

    @Test public void cremationSuccessChartReachesCertaintyAtFiremakingNineteen() {
        assertEquals(200.0 / 256.0, Native950Prayer.cremationChance(1), 1.0e-9);
        assertTrue(Native950Prayer.cremationChance(18) < 1.0);
        assertEquals(1.0, Native950Prayer.cremationChance(19), 0);
        assertEquals(1.0, Native950Prayer.cremationChance(99), 0);
        assertEquals(Native950Prayer.cremationChance(1), Native950Prayer.cremationChance(0), 0);
        double previous = 0;
        for (int level = 1; level <= 99; level++) {
            double chance = Native950Prayer.cremationChance(level);
            assertTrue("Success chance must never fall", chance >= previous);
            previous = chance;
        }
    }

    // ------------------------------------------------------------------ saved state

    @Test public void powderTokensAndFlagsStayBounded() {
        assertFalse(Native950PrayerState.powderActive(player));
        assertEquals(1800000L, Native950PrayerState.addPowder(player, Native950Prayer.POWDER_DURATION_MILLIS), 20000);
        assertTrue(Native950PrayerState.powderActive(player));
        Native950PrayerState.addPowder(player, Native950Prayer.POWDER_DURATION_MILLIS);
        Native950PrayerState.addPowder(player, Native950Prayer.POWDER_DURATION_MILLIS);
        assertTrue("The buff never exceeds an hour",
                Native950PrayerState.powderRemaining(player) <= Native950PrayerState.MAX_POWDER_MILLIS);
        for (long bad : new long[]{0, -1, Native950PrayerState.MAX_POWDER_MILLIS + 1}) {
            try { Native950PrayerState.addPowder(player, bad); fail("Powder duration " + bad + " accepted"); }
            catch (IllegalArgumentException expected) { /* bounded */ }
        }
        assertTrue(Native950PrayerState.addTokens(player, Native950PrayerState.MAX_TOKENS));
        assertFalse("Tokens stop at the retail cap", Native950PrayerState.addTokens(player, 5));
        assertFalse(Native950PrayerState.addTokens(player, -1));
        assertEquals(Native950PrayerState.MAX_TOKENS, Native950PrayerState.claimTokens(player));
        assertEquals(0, Native950PrayerState.tokens(player));
        assertTrue(Native950PrayerState.toggleGrinderAuto(player));
        assertFalse(Native950PrayerState.toggleGrinderAuto(player));
        assertFalse(Native950PrayerState.cremationUnlocked(player));
        Native950PrayerState.setCremationUnlocked(player, true);
        assertTrue(Native950PrayerState.cremationUnlocked(player));
    }

    @Test public void invalidSavedPrayerStateIsRefused() {
        assertArrayEquals(new int[Native950PrayerState.FIELDS], Native950PrayerState.validateSnapshot(new int[0]));
        assertArrayEquals(new int[Native950PrayerState.FIELDS], Native950PrayerState.validateSnapshot(null));
        long now = System.currentTimeMillis();
        int[][] bad = {
            {4, 0, 0, 0, 0},                                                      // unknown flag bit
            {0, Native950PrayerState.MAX_TOKENS + 1, 0, 0, 0},                    // too many tokens
            {0, -1, 0, 0, 0},
            {0, 0, (int) ((now + 7200000L) >>> 32), (int) (now + 7200000L), 0},   // expiry beyond an hour
            {0, 0, 0, 0, 5},                                                      // Wilderness tier over 4
            {0, 0, 0},                                                            // wrong field count
        };
        for (int[] values : bad) {
            try { Native950PrayerState.validateSnapshot(values); fail("Accepted " + Arrays.toString(values)); }
            catch (IllegalArgumentException expected) { /* bounded */ }
        }
    }

    /**
     * Offsets into the consolidated version-5 layout (temp/skills4/SCHEMA-V5.md), computed FORWARD from the
     * header. The Prayer block is field F3: it follows the one-byte Fletching and melee blocks at the start
     * of the fixed-width section, and is no longer the tail of the encoding.
     */
    private static int version5Start(Native950SkillProgress progress) {
        int cursor = 4 + 128 * 4 + 64 * 4 + 2 * 4 + 4 + 4 + 1 + 4;      // header through the plot count
        cursor += progress.plots().size() * (5 * 4 + 8 + 1 + 4 + 4);     // each Farming plot
        cursor += 1 + 2 + 4 + 4;                                         // research, boon bits, familiar
        cursor += 2 + progress.toolbelt().length * 4;                    // version-4 toolbelt
        return cursor;
    }
    /** Prayer is field F3: it follows the one-byte Fletching and melee blocks. */
    private static int prayerBlock(Native950SkillProgress progress) { return version5Start(progress) + 1 + 1; }

    @Test public void versionFiveBlockIsTwelveBytesAndOlderSavesStillDecode() throws Exception {
        Native950PrayerState.toggleGrinderAuto(player);
        Native950PrayerState.setCremationUnlocked(player, true);
        Native950PrayerState.addTokens(player, 15);
        Native950PrayerState.addPowder(player, Native950Prayer.POWDER_DURATION_MILLIS);
        Native950PrayerState.setWildernessTier(player, 3);
        long before = System.currentTimeMillis();

        Native950SkillProgress progress = Native950SkillProgress.capture(player);
        byte[] bytes = progress.encode();
        assertEquals(5, ByteBuffer.wrap(bytes).getInt(0));
        int prayerBlock = prayerBlock(progress);
        ByteBuffer block = ByteBuffer.wrap(bytes, prayerBlock, 12);
        assertEquals("grinder auto | cremation unlocked", 3, block.get() & 255);
        assertEquals("unclaimed ecto-tokens", 15, block.getShort() & 0xffff);
        long expiry = block.getLong();
        assertTrue(expiry >= before && expiry <= before + Native950PrayerState.MAX_POWDER_MILLIS + 1000);
        assertEquals("Wilderness achievement tier", 3, block.get() & 255);
        assertFalse(block.hasRemaining());
        assertEquals("the Runecrafting block follows the Prayer block", Native950SkillProgress.RUNECRAFTING_MAGIC,
                ByteBuffer.wrap(bytes).getInt(prayerBlock + 12));

        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
        Native950SkillProgress restored = Native950SkillProgress.decode(in);
        assertEquals(0, in.available());
        assertEquals(progress, restored);
        EmbeddedChannel other = new EmbeddedChannel();
        try {
            Player second = Player.createNative950("prayer-restore", new WorldTile(3217, 3258, 0), other);
            restored.restore(second);
            assertEquals(15, Native950PrayerState.tokens(second));
            assertEquals(3, Native950PrayerState.wildernessTier(second));
            assertTrue(Native950PrayerState.grinderAuto(second));
            assertTrue(Native950PrayerState.cremationUnlocked(second));
            assertTrue(Native950PrayerState.powderActive(second));
        } finally { other.finishAndReleaseAll(); }

        // A version 4 save (this encoding without the whole version-5 section) still loads, with Prayer defaults.
        byte[] older = Arrays.copyOf(bytes, version5Start(progress));
        ByteBuffer.wrap(older).putInt(0, 4);
        DataInputStream legacy = new DataInputStream(new ByteArrayInputStream(older));
        Native950SkillProgress migrated = Native950SkillProgress.decode(legacy);
        assertEquals(0, legacy.available());
        assertArrayEquals(new int[Native950PrayerState.FIELDS], migrated.prayer());
    }

    @Test public void corruptSavedPrayerBytesDecodeToDefaultsInsteadOfFailingTheProfile() throws Exception {
        Native950PrayerState.setWildernessTier(player, 2);
        Native950SkillProgress progress = Native950SkillProgress.capture(player);
        byte[] bytes = progress.encode();
        bytes[prayerBlock(progress) + 11] = 9; // Wilderness tier 9 was never a legal value
        Native950SkillProgress restored = Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes)));
        assertArrayEquals(new int[Native950PrayerState.FIELDS], restored.prayer());
        // Field granularity: the blocks around the Prayer block are untouched by its fallback.
        assertArrayEquals(Native950RunecraftingPouches.defaults(), restored.runecraftingPouches());
        assertEquals(Native950CombatSettings.DEFAULT, restored.combatSettings);
    }

    /** A backwards clock step must cost the powder timer alone, never the banked tokens or the tier. */
    @Test public void impossiblePowderExpiryClearsOnlyTheTimer() throws Exception {
        Native950PrayerState.addTokens(player, 21);
        Native950PrayerState.setWildernessTier(player, 4);
        Native950SkillProgress progress = Native950SkillProgress.capture(player);
        byte[] bytes = progress.encode();
        ByteBuffer.wrap(bytes).putLong(prayerBlock(progress) + 3, System.currentTimeMillis() + 86400000L);
        int[] prayer = Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes))).prayer();
        assertEquals(21, prayer[1]);
        assertEquals(0L, ((long) prayer[2] << 32) | (prayer[3] & 0xffffffffL));
        assertEquals(4, prayer[4]);
    }

    /**
     * The powder expiry is the one saved field whose bound moves with the clock, so a host clock that
     * steps backwards can put an otherwise ordinary save out of range. Only the timer may be dropped
     * for that: banked ecto-tokens and the unlocks are real progress and must survive.
     */
    @Test public void aClockSkewedPowderTimerIsDroppedWithoutDiscardingBankedTokens() throws Exception {
        Native950PrayerState.toggleGrinderAuto(player);
        Native950PrayerState.setCremationUnlocked(player, true);
        Native950PrayerState.addTokens(player, 2000);
        Native950PrayerState.setWildernessTier(player, 3);
        Native950SkillProgress progress = Native950SkillProgress.capture(player);
        byte[] bytes = progress.encode();
        // A timer written before the clock moved back: a whole day ahead of "now + one hour".
        // Forward-computed: the Prayer block is field F3 of the consolidated layout, not the tail.
        ByteBuffer.wrap(bytes).putLong(prayerBlock(progress) + 3, System.currentTimeMillis() + 86400000L);
        int[] decoded = Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes))).prayer();
        assertEquals("grinder auto | cremation unlocked", 3, decoded[0]);
        assertEquals("banked ecto-tokens", 2000, decoded[1]);
        assertEquals("powder timer cleared", 0, decoded[2]);
        assertEquals("powder timer cleared", 0, decoded[3]);
        assertEquals("Wilderness achievement tier", 3, decoded[4]);
    }
}
