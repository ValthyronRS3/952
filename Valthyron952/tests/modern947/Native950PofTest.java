package modern947;

import com.rs.game.player.client.Native950PofData;
import com.rs.game.player.client.Native950PofFarm;
import com.rs.game.player.client.Native950PofGenetics;
import com.rs.game.player.client.Native950PofState;
import com.rs.game.player.client.Native950PofState.Animal;
import org.junit.Test;

import java.util.Random;

import static org.junit.Assert.*;

/**
 * Player-owned farm rules that need no cache: the wiki tables (growth, XP, bean prices), genetics restrictions, the farm
 * clock (growth, feeding, breeding-pen failure mitigation) and the saved-state codec.
 */
public final class Native950PofTest {

    private static Animal animal(int breed, boolean female, int stage) {
        Animal a = new Animal(); a.breed = breed; a.female = female; a.stage = stage; a.claimed = stage; return a;
    }

    @Test
    public void manorTablesMatchTheWiki() {
        // Template:Gathered produce (Manor Farm) totals to elder; Template:Bean selling price adolescent bases.
        double[] total = {0, 1250, 250, 15000, 625, 10000, 40000, 2500, 32500, 100000};
        int[] beans = {0, 40, 25, 250, 80, 250, 850, 170, 750, 2000};
        for (int id = 1; id <= 9; id++) {
            Native950PofData.Species s = Native950PofData.species(id);
            assertEquals(total[id], s.xp[0] + s.xp[1] + s.xp[2] + s.xp[3], 1e-9);
            assertEquals(beans[id], s.beans);
        }
        assertEquals(78, Native950PofData.TRAITS.size());
        assertEquals(103, Native950PofData.BREEDS.size());
        assertEquals(60 * 60_000L, Native950PofData.species(Native950PofData.RABBIT).stageMillis(1)
                + Native950PofData.species(Native950PofData.RABBIT).stageMillis(2) + Native950PofData.species(Native950PofData.RABBIT).stageMillis(3));
    }

    @Test
    public void beanPricesUseStagePercentagesAndAdditiveBonuses() {
        Animal a = animal(45, true, Native950PofData.ADOLESCENT);
        assertEquals(750, Native950PofFarm.beans(a, 0, false, false));
        a.stage = Native950PofData.ELDER; assertEquals(525, Native950PofFarm.beans(a, 0, false, false));
        a.stage = Native950PofData.ADOLESCENT; a.traits[0] = Native950PofData.LUCKY;
        assertEquals(750 * (100 + 2 + 10) / 100, Native950PofFarm.beans(a, 0, true, false));
        assertEquals(75, Native950PofFarm.babyShakes(Native950PofData.species(Native950PofData.YAK)));
    }

    @Test
    public void geneticsKeepsTheWikiRestrictions() {
        Random r = new Random(1);
        for (int i = 0; i < 200; i++) {
            assertEquals(0, Native950PofGenetics.child(animal(0, true, 3), animal(0, false, 3), r, 0L, 0, 0).breed);
            int dragon = Native950PofGenetics.child(animal(49, true, 3), animal(49, false, 3), r, 0L, 0, 0).breed;
            assertTrue(dragon == 49 || dragon == 50 || dragon == 51);
            int yak = Native950PofGenetics.child(animal(46, true, 3), animal(46, false, 3), r, 0L, 0, 0).breed;
            assertEquals(46, yak);
        }
        assertEquals(0.001, Native950PofGenetics.shinyChance(animal(0, true, 3), animal(0, false, 3), null), 1e-12);
    }

    @Test
    public void breedingPenGuaranteesTheSixthAttempt() {
        long t0 = 1_800_000_000_000L - 1_800_000_000_000L % 3_600_000L;
        Native950PofState s = new Native950PofState(); s.updated = t0;
        s.pens[Native950PofData.BREEDING_PEN].animals.add(animal(47, true, 3));
        s.pens[Native950PofData.BREEDING_PEN].animals.add(animal(47, false, 3));
        Random never = new Random() { @Override public double nextDouble() { return 0.999; } @Override public int nextInt(int n) { return n - 1; } };
        Native950PofFarm.advance(s, t0 + 5 * 1000 * 60_000L, never);
        assertEquals(2, s.pens[Native950PofData.BREEDING_PEN].animals.size());
        Native950PofFarm.advance(s, t0 + 6 * 1000 * 60_000L, never);
        assertEquals(3, s.pens[Native950PofData.BREEDING_PEN].animals.size());
        assertEquals(Native950PofData.EGG, s.pens[Native950PofData.BREEDING_PEN].animals.get(2).stage);
    }

    @Test
    public void stateRoundTripsAndCorruptionReadsFresh() throws Exception {
        Native950PofState s = new Native950PofState();
        s.beans = 999; s.tutorial = 10; s.builtMask = 1 | 1 << 7; s.rootDeeds = 1 << 7; s.camp[0] = 500;
        s.pens[7].animals.add(animal(52, true, 0)); s.markBred(102);
        byte[] bytes = s.encode();
        Native950PofState back = Native950PofState.decode(bytes);
        assertArrayEquals(bytes, back.encode());
        assertTrue(back.bred(102) && back.built(7) && back.camp[0] == 500);
        assertFalse(Native950PofState.validSaved(new byte[]{1, 2}));
        assertEquals(0, Native950PofState.decodeOrFresh(new byte[]{7}).beans);
    }
}
