package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Cache-free logic of the fourth-pass Fletching registry: table, gates and saved unlock bits. */
public class Native950FletchingTest {
    private Player player;
    private EmbeddedChannel channel;
    private String devTools;

    @Before public void setup() {
        devTools = System.getProperty(Native950DevelopmentCommands.PROPERTY);
        System.setProperty(Native950DevelopmentCommands.PROPERTY, "true");
        channel = new EmbeddedChannel() {
            @Override protected SocketAddress remoteAddress0() { return new InetSocketAddress("127.0.0.1", 43650); }
        };
        player = Player.createNative950("fletching-test", new WorldTile(3217, 3258, 0), channel);
        player.setActive(true);
        List<Native950ItemCatalog.Entry> types = new ArrayList<Native950ItemCatalog.Entry>();
        for (int id : new int[] { 1511, 52, 946, 53, 314, 4160, 13278, 1755, 40285, 29556, 9438, 63367 })
            types.add(new Native950ItemCatalog.Entry(id, "Item " + id, id != 1511 && id != 946, new String[5]));
        Native950Skilling.attach(player, new Native950Containers(player, new Native950ItemCatalog(types)));
    }

    @After public void cleanup() {
        player.getActionManager().forceStop();
        Native950Skilling.detach(player);
        channel.finishAndReleaseAll();
        if (devTools == null) System.clearProperty(Native950DevelopmentCommands.PROPERTY);
        else System.setProperty(Native950DevelopmentCommands.PROPERTY, devTools);
    }

    /** ;;nxt fletching is the local bench-test route: a real kit plus the local broad unlock. */
    @Test public void developmentRouteSuppliesTheKitAndTheLocalUnlock() {
        Native950DevelopmentCommands.handle(player, channel, ";;nxt fletching");
        for (int id : new int[] { 946, 1755, 1511, 40285, 29556, 314, 53, 9438, 63367, 13278 })
            assertTrue("missing kit item " + id, player.getInventory().items.getNumberOf(id) > 0);
        assertTrue(Native950FletchingGates.unlocked(player, Native950FletchingGates.BROAD_AMMUNITION));
    }

    private static Native950FletchingRecipes.Row row(int display) {
        for (Native950FletchingRecipes.Row row : Native950FletchingRecipes.table()) if (row.display == display) return row;
        throw new AssertionError("Missing Fletching table row " + display);
    }

    @Test public void tableIsWellFormedAndUnique() {
        List<Native950FletchingRecipes.Row> rows = Native950FletchingRecipes.table();
        assertEquals(264, rows.size()); // 242 + six ungated wiki records (25 Sep 2026) + SKILLS15: 12 Blisterwood, black stone arrows, 3 Havensilver
        Set<Integer> seen = new HashSet<Integer>();
        for (Native950FletchingRecipes.Row row : rows) {
            assertTrue("duplicate " + row.display, seen.add(Integer.valueOf(row.display)));
            assertTrue(row.display >= 1 && row.display <= 65534);
            assertTrue(row.ticks >= 1 && row.ticks <= 20);
            assertEquals(row.ticks - 1, row.delay());
            assertTrue(row.animation == -1 || row.animation > 0);
            assertTrue(row.gateType == 0 ? row.gateId == 0 : row.gateId > 0);
            for (int tool : row.extraTools) assertTrue(tool > 0);
        }
    }

    /** Wiki `ticks` per family: knife carving 3, feathering bolts/darts 1, bolt tips 4, boxes 4. */
    @Test public void tickCostsFollowTheWikiFamilies() {
        assertEquals(3, row(52).ticks);          // Shaft
        assertEquals(3, row(50).ticks);          // Shortbow (unstrung)
        assertEquals(2, row(841).ticks);         // Shortbow (stringing)
        assertEquals(2, row(53).ticks);          // Headless shaft
        assertEquals(2, row(882).ticks);         // Bronze arrow
        assertEquals(1, row(877).ticks);         // Bronze bolts
        assertEquals(1, row(806).ticks);         // Bronze dart
        assertEquals(4, row(45).ticks);          // Opal bolt tips
        assertEquals(4, row(54895).ticks);       // Wood box
        assertEquals(2, row(9174).ticks);        // Bronze crossbow (stringing)
        assertEquals(7, row(53043).ticks);       // Jas dragonbane arrow
        assertEquals(2, row(2864).ticks);        // Ogre arrow shaft
        assertEquals(3, row(24122).ticks);       // Bakriminel bolt shafts
        assertEquals(24938, row(52).animation);
        assertEquals(24943, row(34672).animation);
        assertEquals(22778, row(45).animation);  // SKILLS15: opal held with the chisel (was 886, which holds a diamond)
        assertEquals(19516, row(882).animation);
        assertEquals(6671, row(9174).animation);
        assertEquals(4436, row(9454).animation); // SKILLS15: sequence 4436 holds wooden stock + bronze limbs (was -1)
        assertEquals(18807, row(25917).animation); // dragon crossbow (unstrung) held (was 6677, rune)
        assertEquals(36442, row(58090).animation); // knife + eternal magic logs held (was 24939, magic logs)
    }

    /** The gate column repeats the record's own 2641/2646 pair so the reader can re-check it. */
    @Test public void gatedRecordsCarryTheirSecondaryRequirementPair() {
        assertEquals(62, row(4160).gateType); assertEquals(50, row(4160).gateId);   // broad arrows
        assertEquals(62, row(13280).gateType); assertEquals(50, row(13280).gateId); // broad-tipped bolts
        assertEquals(61, row(9139).gateType); assertEquals(8, row(9139).gateId);    // blurite bolts
        assertEquals(62, row(2864).gateType); assertEquals(44, row(2864).gateId);   // ogre arrow shaft
        assertEquals(62, row(4773).gateType); assertEquals(7, row(4773).gateId);    // bronze brutal
        assertEquals(62, row(4825).gateType); assertEquals(6, row(4825).gateId);    // ogre composite bow
        assertEquals(0, row(52).gateType);
        assertArrayEquals(new int[] { 1755 }, row(10158).extraTools);               // wiki chisel
        assertEquals(0, row(52).extraTools.length);
    }

    @Test public void onlyTheSlayerRewardPairIsEnforced() {
        assertNotNull(Native950FletchingGates.gate(62, 50));
        assertNotNull(Native950FletchingGates.gate(61, 8)); // The Knight's Sword is implemented natively and enforced
        assertNull(Native950FletchingGates.gate(62, 44));
        assertNull(Native950FletchingGates.gate(62, 7));
        assertNull(Native950FletchingGates.gate(62, 6));
        assertNull(Native950FletchingGates.gate(0, 0));
        // SKILLS15 fletching: black stone arrows (62/202) are bought from the Daemonheim Rewards shop and enforced;
        // Blisterwood (62/45, 62/135, 62/142: quests 184/216/220 not native) and Havensilver (62/327) stay open, listed.
        assertNotNull(Native950FletchingGates.gate(62, 202));
        assertNull(Native950FletchingGates.gate(62, 45));
        assertNull(Native950FletchingGates.gate(62, 135));
        assertNull(Native950FletchingGates.gate(62, 142));
        assertNull(Native950FletchingGates.gate(62, 327));
        assertEquals(7, Native950FletchingGates.unenforced().size()); // 61/8 left the list: enforced
    }

    private Native950Production.Recipe broad() {
        return new Native950Production.Recipe("Fletch: Broad arrow", Skills.FLETCHING, 52, 225, -1, 1,
                new Item[] { new Item(13278, 15), new Item(53, 15) }, new Item[] { new Item(4160, 15) })
                .withGate(Native950FletchingGates.gate(62, 50));
    }

    @Test public void broadAmmunitionIsRefusedUntilTheUnlockIsBought() {
        Native950Production.Recipe recipe = broad();
        assertTrue(recipe.gated());
        player.getSkills().setLevelWithoutRefresh(Skills.FLETCHING, 99);
        player.getInventory().items.set(0, new Item(13278, 15));
        player.getInventory().items.set(1, new Item(53, 15));
        String refusal = recipe.refusal(player);
        assertNotNull(refusal);
        assertTrue(refusal, refusal.contains("broad ammunition"));
        assertFalse(Native950FletchingGates.unlocked(player, Native950FletchingGates.BROAD_AMMUNITION));
        Native950FletchingGates.grantBroadAmmunition(player);
        assertTrue(Native950FletchingGates.unlocked(player, Native950FletchingGates.BROAD_AMMUNITION));
        assertNull(recipe.refusal(player));
    }

    /** A gate must survive the copies withAlternatives makes, or the gate could be dropped. */
    @Test public void gateSurvivesAlternativeRegistration() {
        Native950Production.Recipe recipe = broad().withAlternatives(53, 52);
        assertTrue(recipe.gated());
        assertTrue(recipe.usesInput(52));
        assertArrayEquals(new int[] { 53, 52 }, recipe.alternativeIds());
        assertNotNull(recipe.refusal(player));
    }

    @Test public void unlockBitsAreBoundedOnTheCharacter() {
        player.setNative950FletchingUnlocks(0xFF);
        assertEquals(Native950FletchingGates.UNLOCK_MASK, player.getNative950FletchingUnlocks());
        player.setNative950FletchingUnlocks(0);
        assertEquals(0, Native950FletchingGates.unlocks(player));
    }

    private static Native950SkillProgress progress(int unlocks) {
        return new Native950SkillProgress(new int[128], new int[64], Collections.<Native950Farming.Plot>emptyList(),
                0, 0, false, new int[2], 0, new boolean[12], new int[2], new int[0],
                unlocks, Native950CombatSettings.DEFAULT, new int[0],
                Native950RunecraftingPouches.defaults(), new int[2],
                Native950RunecraftingCombination.NECKLACE_CHARGES, Native950RunecraftingHood.DEFAULT_UNLOCKS,
                new int[0], new int[0], new int[]{0}, new int[0]);
    }

    @Test public void unlockBitSurvivesTheVersionFiveRoundTrip() throws Exception {
        byte[] encoded = progress(Native950FletchingGates.BROAD_AMMUNITION).encode();
        assertEquals(5, ByteBuffer.wrap(encoded).getInt());
        Native950SkillProgress decoded = Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(encoded)));
        assertEquals(Native950FletchingGates.BROAD_AMMUNITION, decoded.fletchingUnlocks);
        assertEquals(0, Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(progress(0).encode()))).fletchingUnlocks);
    }

    /** Versions 1-4 have no unlock byte at all and must still decode, as zero. */
    @Test public void versionFourSavesStillDecodeWithoutTheUnlockByte() throws Exception {
        byte[] five = progress(Native950FletchingGates.BROAD_AMMUNITION).encode();
        byte[] four = new byte[five.length - 1];
        System.arraycopy(five, 0, four, 0, four.length);
        four[0] = 0; four[1] = 0; four[2] = 0; four[3] = 4;
        Native950SkillProgress decoded = Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(four)));
        assertEquals(0, decoded.fletchingUnlocks);
        assertEquals(0, Native950SkillProgress.EMPTY.fletchingUnlocks);
    }
}
