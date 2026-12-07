package com.rs.game.player.client;

import com.rs.game.World;
import org.junit.Test;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.*;

/**
 * BOSSES contracts step (C0-2, FOUNDATION 2.23 and 3.1): the engine test seams of {@code Native950World} that need the real
 * world thread - {@code tickForTest} is exactly one production tick ({@code World.currentTime++; pumpSchedulers();
 * worldTick();}: the clock moves by one, {@code Native950QuestNpcs.worldTick} and {@code Native950BossHooks.worldTick} (H23)
 * each run once), {@code manualTicksForTest} stops the free-running 600 ms loop while queued commands still run, and
 * switching it off resumes free ticking; the seams refuse every thread but the world's.
 *
 * <p>Kept out of {@code Native950BossContractsTest} on purpose: the world is a JVM-wide singleton whose thread, once
 * started, ticks for every later suite of the shared JUnit JVM. This suite sorts after {@code Native950NpcRosterTest},
 * the first suite of the gate's sorted order that starts the world today, so the JUnit JVM's world-start point is
 * unchanged; the world is left in the tick mode it was found in.
 */
public final class Native950WorldTestSeamsTest {
    /** Counts the boss dispatcher's world ticks (H23) through a registered test module. */
    private static final class TickCounter implements Native950BossModule {
        final AtomicLong ticks = new AtomicLong();
        public String key() { return "test:world-seams"; }
        public void worldTick() { ticks.incrementAndGet(); }
    }

    /** {World.currentTime, Native950QuestNpcs ticks, boss module world ticks}, read on the world thread. */
    private static long[] snapshot(Native950World world, TickCounter counter) throws Exception {
        return world.execute(() -> new long[]{World.currentTime, Native950QuestNpcs.tick(), counter.ticks.get()}).get(5, TimeUnit.SECONDS);
    }

    @Test public void tickForTestIsOneProductionTickAndManualTicksStopTheFreeLoop() throws Exception {
        Native950World world = Native950World.getInstance();
        TickCounter counter = new TickCounter();
        Native950BossRegistry.registerTestModule(counter);
        boolean was = world.manualTicksForTest();
        try {
            world.manualTicksForTest(true);
            // The loop iteration that read the old flag may still tick once after running this command; every later
            // command runs in a manual iteration.
            world.execute(() -> null).get(5, TimeUnit.SECONDS);
            long[] before = snapshot(world, counter);
            world.execute(() -> { world.tickForTest(); return null; }).get(5, TimeUnit.SECONDS);
            long[] after = snapshot(world, counter);
            assertEquals("tickForTest advances World.currentTime (the boss clock) by exactly one", before[0] + 1, after[0]);
            assertEquals("tickForTest runs Native950QuestNpcs.worldTick once", before[1] + 1, after[1]);
            assertEquals("tickForTest runs Native950BossHooks.worldTick (H23) once", before[2] + 1, after[2]);
            assertEquals(after[0], Native950BossClock.now());

            // Manual ticks: two and a half free tick periods pass, queued commands still run, nothing ticks.
            Thread.sleep(1500);
            long[] idle = snapshot(world, counter);
            assertArrayEquals("manualTicksForTest stops free ticking", after, idle);

            try { world.tickForTest(); fail("tickForTest must refuse a thread other than the world's"); }
            catch (IllegalStateException expected) { assertTrue(expected.getMessage().contains("world thread")); }
            try { world.releaseForTest(null); fail("releaseForTest must refuse a thread other than the world's"); }
            catch (IllegalStateException expected) { assertTrue(expected.getMessage().contains("world thread")); }
            try { world.admitForTest(null, 1, "seams"); fail("admitForTest must refuse a thread other than the world's"); }
            catch (IllegalStateException expected) { assertTrue(expected.getMessage().contains("world thread")); }
            String refused = world.execute(() -> {
                try { world.admitForTest(null, 1, "seams"); return "admitted"; }
                catch (IllegalArgumentException expected) { return "refused"; }
            }).get(5, TimeUnit.SECONDS);
            assertEquals("admitForTest needs a session", "refused", refused);
            assertArrayEquals("the refusals ticked nothing", idle, snapshot(world, counter));

            // Free ticking resumes when the seam is switched off.
            world.manualTicksForTest(false);
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (snapshot(world, counter)[0] == idle[0] && System.nanoTime() < deadline) Thread.sleep(50);
            long[] resumed = snapshot(world, counter);
            assertTrue("the free 600 ms loop ticks again: " + resumed[0] + " > " + idle[0], resumed[0] > idle[0]);
            assertTrue("and runs the boss world tick again", resumed[2] > idle[2]);
        } finally {
            world.manualTicksForTest(was);
            Native950BossRegistry.unregisterTestModule(counter);
        }
    }
}
