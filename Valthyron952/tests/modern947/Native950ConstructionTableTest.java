package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Pure Construction logic: the shipped data files, the nail {@code stat_random} curve, the build-speed
 * milestones, the crystal-saw boost and the learned-plan save block. Hermetic - no cache, no channel
 * traffic - so it fails if a table or a formula drifts, independently of the acceptance programs.
 */
public class Native950ConstructionTableTest {

    private Player player;
    private EmbeddedChannel channel;

    @Before public void setup() {
        channel = new EmbeddedChannel();
        player = Player.createNative950("construction-tables", new WorldTile(3217, 3258, 0), channel);
        player.setActive(true);
        List<Native950ItemCatalog.Entry> types = new ArrayList<Native950ItemCatalog.Entry>();
        for (int id : new int[] { Native950ConstructionTables.CRYSTAL_SAW,
                Native950ConstructionTables.CRYSTAL_SAW_PRIFDDINAS[0],
                Native950ConstructionTables.SCULPTING_CHISEL[0], 960 })
            types.add(new Native950ItemCatalog.Entry(id, "Item " + id, false, new String[5]));
        Native950Skilling.attach(player, new Native950Containers(player, new Native950ItemCatalog(types)));
    }

    @After public void close() {
        player.getActionManager().forceStop();
        Native950Skilling.detach(player);
        channel.finishAndReleaseAll();
    }

    // ------------------------------------------------------------------ shipped data files

    @Test public void everyProductRowParsesAndIsUniqueAndWellFormed() {
        Set<Integer> ids = new HashSet<Integer>();
        int furniture = 0, plank = 0, refined = 0, frame = 0, masonry = 0, protean = 0;
        for (String[] columns : Native950ConstructionAssets.rows("construction-fourthpass-950.tsv")) {
            assertTrue("row has at least id, family, xp, source and name: " + Arrays.toString(columns),
                    columns.length >= 5);
            int id = Integer.parseInt(columns[0]);
            assertTrue("item id " + id + " out of range", id > 0 && id < 70000);
            assertTrue("duplicate row for item " + id, ids.add(id));
            Native950ConstructionTables.Family family = Native950ConstructionTables.Family.valueOf(columns[1]);
            double xp = Double.parseDouble(columns[2]);
            assertTrue("experience for " + id + " is " + xp, xp > 0 && xp <= 100000);
            assertTrue("experience source for " + id + " is " + columns[3],
                    "wiki".equals(columns[3]) || "cache".equals(columns[3]));
            assertFalse("empty name for " + id, columns[4].trim().isEmpty());
            if (columns.length > 5 && !columns[5].isEmpty()) {
                int ticks = Integer.parseInt(columns[5]);
                assertTrue("wiki tick override for " + id + " is " + ticks, ticks >= 1 && ticks <= 100);
            }
            switch (family) {
                case FURNITURE: furniture++; break;
                case PLANK: plank++; break;
                case REFINED: refined++; break;
                case FRAME: frame++; break;
                case MASONRY: masonry++; break;
                default: protean++; break;
            }
        }
        // The cache families are complete: 11 plank, 11 refined-plank and 11 frame rows, the single
        // stone wall segment, and the 10 protean plus 10 unstable protean bands.
        assertEquals("plank rows", 11, plank);
        assertEquals("refined plank rows", 11, refined);
        assertEquals("timber frame rows", 11, frame);
        assertEquals("masonry rows", 1, masonry);
        assertEquals("protean rows", 20, protean);
        assertTrue("furniture rows: " + furniture, furniture >= 597);
    }

    @Test public void onlyTheRowsWithoutACacheTickCountCarryAWikiOverride() {
        int overrides = 0;
        for (String[] columns : Native950ConstructionAssets.rows("construction-fourthpass-950.tsv"))
            if (columns.length > 5 && !columns[5].isEmpty()) {
                overrides++;
                Native950ConstructionTables.Family family = Native950ConstructionTables.Family.valueOf(columns[1]);
                assertTrue("only protean and masonry rows lack a cache tick count: " + columns[0],
                        family == Native950ConstructionTables.Family.PROTEAN
                                || family == Native950ConstructionTables.Family.MASONRY);
            }
        assertEquals("rows taking their duration from the wiki", 21, overrides);
    }

    @Test public void everyFurniturePlanRowMapsOnePlanItemToOneProduct() {
        Set<String> pairs = new HashSet<String>();
        Set<Integer> plans = new HashSet<Integer>();
        for (String[] columns : Native950ConstructionAssets.rows("construction-plans-950.tsv")) {
            assertTrue("plan row needs a plan and a product: " + Arrays.toString(columns), columns.length >= 2);
            int plan = Integer.parseInt(columns[0]), product = Integer.parseInt(columns[1]);
            assertTrue("plan id " + plan, plan > 0 && plan < 70000);
            assertTrue("product id " + product, product > 0 && product < 70000);
            assertTrue("duplicate plan/product pair " + plan + "/" + product, pairs.add(plan + "/" + product));
            plans.add(plan);
        }
        assertTrue("plan items: " + plans.size(), plans.size() >= 40 && plans.size() <= Native950ConstructionPlans.MAX_PLANS);
    }

    @Test public void everyPinnedAssetKeyIsAKindTheReaderUnderstands() {
        Set<String> kinds = new HashSet<String>(Arrays.asList("item", "object", "npc", "sequence", "struct"));
        int items = 0;
        for (String key : Native950ConstructionAssets.pinKeys()) {
            int dot = key.indexOf('.');
            assertTrue("malformed pin key " + key, dot > 0);
            assertTrue("unknown pin kind in " + key, kinds.contains(key.substring(0, dot)));
            int id = Integer.parseInt(key.substring(dot + 1));
            assertTrue("pin id in " + key, id >= 0);
            if (key.startsWith("item.")) items++;
        }
        assertTrue("pinned items: " + items, items >= 900);
    }

    // ------------------------------------------------------------------ nail stat_random curve

    @Test public void theNailCurveIsTheWikiSkillingSuccessChartForEveryGrade() {
        // Nails#Construction use: low -> high over levels 1 -> 99, out of 255.
        int[][] expected = { { 4819, 64, 200 }, { 4820, 96, 300 }, { 1539, 128, 400 }, { 4821, 144, 450 },
                { 4822, 160, 500 }, { 4823, 192, 600 }, { 4824, 224, 700 } };
        for (int[] grade : expected) {
            assertTrue("grade " + grade[0] + " is a nail", Native950ConstructionTables.isNail(grade[0]));
            assertEquals("level 1 " + grade[0], grade[1], Native950ConstructionTables.nailSuccess(1, grade[0]));
            assertEquals("level 99 " + grade[0], grade[2], Native950ConstructionTables.nailSuccess(99, grade[0]));
            // Linear in between, and monotonic all the way.
            int midpoint = grade[1] + (50 - 1) * (grade[2] - grade[1]) / 98;
            assertEquals("level 50 " + grade[0], midpoint, Native950ConstructionTables.nailSuccess(50, grade[0]));
            int previous = 0;
            for (int level = 1; level <= 99; level++) {
                int roll = Native950ConstructionTables.nailSuccess(level, grade[0]);
                assertTrue("nail roll fell at level " + level, roll >= previous);
                previous = roll;
            }
            // Levels below 1 and above 99 clamp onto the ends of the curve.
            assertEquals(grade[1], Native950ConstructionTables.nailSuccess(0, grade[0]));
            assertEquals(grade[1], Native950ConstructionTables.nailSuccess(-5, grade[0]));
            assertEquals(grade[2], Native950ConstructionTables.nailSuccess(120, grade[0]));
        }
        // Bronze nails never stop bending; every other grade eventually cannot.
        assertTrue(Native950ConstructionTables.nailSuccess(99, 4819) < 256);
        assertTrue(Native950ConstructionTables.nailSuccess(99, 4820) >= 256);
        assertTrue("rune nails stop bending in the single digits",
                Native950ConstructionTables.nailSuccess(8, 4824) >= 256);
        // Anything that is not a nail has no curve at all.
        for (int id : new int[] { 960, 8778, 2347, 8794, 0, -1 }) {
            assertFalse(Native950ConstructionTables.isNail(id));
            assertEquals(0, Native950ConstructionTables.nailSuccess(50, id));
        }
        assertEquals("the guaranteed-success cap", 10, Native950ConstructionTables.MAX_CONSECUTIVE_BENDS);
    }

    // ------------------------------------------------------------------ build speed milestones

    @Test public void buildSpeedFollowsThePlankTypeMilestones() {
        // Construction training#Method overview: 20% then 50% faster at plank-specific levels.
        int[][] milestones = { { 960, 20, 60 }, { 8778, 50, 70 }, { 8780, 60, 80 }, { 8782, 85, 99 } };
        for (int[] milestone : milestones) {
            Native950ConstructionTables.Row row = furniture(milestone[0], 10);
            assertEquals(10, Native950ConstructionTables.delay(row, 1));
            assertEquals(10, Native950ConstructionTables.delay(row, milestone[1] - 1));
            assertEquals(8, Native950ConstructionTables.delay(row, milestone[1]));
            assertEquals(8, Native950ConstructionTables.delay(row, milestone[2] - 1));
            assertEquals(5, Native950ConstructionTables.delay(row, milestone[2]));
            assertEquals(5, Native950ConstructionTables.delay(row, 120));
        }
        // Eternal planks have no milestones at all, and a five-tick piece halves to three then two.
        Native950ConstructionTables.Row eternal = furniture(63190, 10);
        assertEquals(10, Native950ConstructionTables.delay(eternal, 120));
        Native950ConstructionTables.Row short5 = furniture(960, 5);
        assertEquals(5, Native950ConstructionTables.delay(short5, 1));
        assertEquals(4, Native950ConstructionTables.delay(short5, 20));
        assertEquals(2, Native950ConstructionTables.delay(short5, 60));
        // A piece with no plank in it, and every non-furniture family, keeps its cache duration.
        assertEquals(5, Native950ConstructionTables.delay(furniture(0, 5), 120));
        for (Native950ConstructionTables.Family family : Native950ConstructionTables.Family.values()) {
            if (family == Native950ConstructionTables.Family.FURNITURE) continue;
            assertEquals(family + " must not speed up", 4,
                    Native950ConstructionTables.delay(row(family, 960, 4), 120));
        }
        assertEquals("a null row still yields a legal delay", 1, Native950ConstructionTables.delay(null, 99));
    }

    // ------------------------------------------------------------------ crystal saw / chisel

    @Test public void theHiddenBoostRaisesTheRequirementByThreeFourOrFive() {
        assertEquals(0, Native950ConstructionTables.hiddenBoost(null));
        assertEquals(0, Native950ConstructionTables.hiddenBoost(player));
        player.getInventory().items.set(0, new Item(Native950ConstructionTables.SCULPTING_CHISEL[0], 1));
        assertEquals("a chisel alone is not a boost", 0, Native950ConstructionTables.hiddenBoost(player));
        player.getInventory().items.set(1, new Item(Native950ConstructionTables.CRYSTAL_SAW, 1));
        assertEquals(4, Native950ConstructionTables.hiddenBoost(player));
        player.getInventory().items.set(0, null);
        assertEquals(3, Native950ConstructionTables.hiddenBoost(player));
        player.getInventory().items.set(1, null);
        assertEquals(0, Native950ConstructionTables.hiddenBoost(player));
        // The Prifddinas saw is an equipped-only crystal tool, so a backpack copy is worth nothing.
        player.getInventory().items.set(0, new Item(Native950ConstructionTables.CRYSTAL_SAW_PRIFDDINAS[0], 1));
        assertEquals(0, Native950ConstructionTables.hiddenBoost(player));
    }

    @Test public void theBoostIsOnlyEverAppliedToTheRequirement() {
        Native950ConstructionTables.Row row = furniture(960, 10);
        Native950ConstructionAction action = new Native950ConstructionAction(row, 1);
        player.getSkills().setLevelWithoutRefresh(Skills.CONSTRUCTION, 30);
        assertEquals(30, action.effectiveLevel(player));
        player.getInventory().items.set(0, new Item(Native950ConstructionTables.CRYSTAL_SAW, 1));
        assertEquals(33, action.effectiveLevel(player));
        // The plank/refined/frame families are not boosted by the saw.
        Native950ConstructionAction cutting = new Native950ConstructionAction(
                row(Native950ConstructionTables.Family.PLANK, 0, 2), 1);
        assertEquals(30, cutting.effectiveLevel(player));
        // The boost never touches the experience the recipe carries.
        assertEquals(58.0, row.recipe.xp, 0.0001);
    }

    // ------------------------------------------------------------------ learned plans and the save block

    @Test public void learnedPlansRoundTripThroughTheVersionFiveSaveBlock() throws Exception {
        int[] learned = { 63103, 63104, 63174 };
        Native950ConstructionPlans.restore(player, learned);
        assertArrayEqualsMessage("restored plans", learned, Native950ConstructionPlans.snapshot(player));
        for (int plan : learned) assertTrue(Native950ConstructionPlans.learned(player, plan));
        assertFalse(Native950ConstructionPlans.learned(player, 63105));
        Native950SkillProgress progress = Native950SkillProgress.capture(player);
        assertArrayEqualsMessage("captured plans", learned, progress.constructionPlans());
        byte[] encoded = progress.encode();
        Native950SkillProgress decoded = Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(encoded)));
        assertEquals(progress, decoded);
        assertArrayEqualsMessage("decoded plans", learned, decoded.constructionPlans());
        // The snapshot is a copy: mutating it must not reach the saved state.
        int[] detached = decoded.constructionPlans();
        detached[0] = 1;
        assertArrayEqualsMessage("defensive copy", learned, decoded.constructionPlans());
        // A version-4 save still loads, with an empty learned set.
        assertArrayEqualsMessage("empty default", new int[0],
                Native950SkillProgress.EMPTY.constructionPlans());
    }

    @Test public void anInvalidLearnedPlanListIsRejectedRatherThanRepaired() {
        for (int[] bad : new int[][] { { 5, 5 }, { 9, 4 }, { -1 }, new int[Native950ConstructionPlans.MAX_PLANS + 1] }) {
            try {
                Native950ConstructionPlans.validateSnapshot(bad);
                fail("Accepted an invalid learned-plan snapshot " + Arrays.toString(bad));
            } catch (IllegalArgumentException expected) {
                assertNotNull(expected.getMessage());
            }
        }
        try {
            Native950ConstructionPlans.validateSnapshot(null);
            fail("Accepted a null learned-plan snapshot");
        } catch (IllegalArgumentException expected) {
            assertNotNull(expected.getMessage());
        }
        assertEquals(0, Native950ConstructionPlans.validateSnapshot(new int[0]).length);
        // A learned set is bounded, and learning is refused once the bound is reached.
        int[] full = new int[Native950ConstructionPlans.MAX_PLANS];
        for (int i = 0; i < full.length; i++) full[i] = i + 1;
        Native950ConstructionPlans.restore(player, full);
        assertEquals(Native950ConstructionPlans.MAX_PLANS, Native950ConstructionPlans.snapshot(player).length);
        assertFalse(Native950ConstructionPlans.learn(player, 999999));
    }

    // ------------------------------------------------------------------ helpers

    private static void assertArrayEqualsMessage(String message, int[] expected, int[] actual) {
        assertEquals(message + " " + Arrays.toString(actual), Arrays.toString(expected), Arrays.toString(actual));
    }

    private static Native950ConstructionTables.Row furniture(int plank, int ticks) {
        return row(Native950ConstructionTables.Family.FURNITURE, plank, ticks);
    }

    /** A table row built without the cache, so the pure formulas can be exercised hermetically. */
    private static Native950ConstructionTables.Row row(Native950ConstructionTables.Family family, int plank, int ticks) {
        Native950Production.Recipe recipe = new Native950Production.Recipe("Furniture: test", Skills.CONSTRUCTION,
                1, 58, -1, ticks, new Item[] { new Item(plank < 1 ? 1761 : plank, 2) }, new Item[] { new Item(61929, 1) });
        return new Native950ConstructionTables.Row(61929, family, 58, "wiki", "test", 1, ticks, plank, 0, 0, recipe);
    }
}
