package modern947;

import com.rs.game.player.client.Native950Viewport;
import com.rs.network.protocol.modern950.Native950PlayerInfo;
import com.rs.network.protocol.modern950.Native950PlayerInfo.Actor;
import com.rs.network.protocol.modern950.Native950PlayerMasks;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The overhead-icon block under a crowded region, which the quiet fixture that proved the block
 * (round 2) could not reach.
 *
 * <p>Both tests fail on the round-2 encoder. They pin the two conditions the 910 -&gt; 950 port of
 * {@code LocalPlayerUpdate} dropped:
 *
 * <ul>
 * <li>910 {@code needIconsUpdate} refuses once {@code totalRenderDataSentLength} passes the render
 *     budget, exactly as {@code needAppearenceUpdate} does. The port applied the budget to bodies
 *     only, so a crowd that spends the budget on appearances kept adding icon blocks with no
 *     ceiling at all.</li>
 * <li>910's local skip-run lookahead breaks on {@code needIconsUpdate}. The port's lookahead
 *     checked removal, movement, masks and appearance but not icons, so a player whose only change
 *     is the overhead icon - which is every prayer toggle by a standing player - was swallowed into
 *     an idle neighbour's skip run and, because {@code appendBlock} never ran, was still pending on
 *     the next tick, and the next.</li>
 * </ul>
 *
 * <p>Cache-free and world-free, like {@code Native950PlayerInfoTest}: every input is an immutable
 * {@link Actor} snapshot and every assertion is about the emitted bytes.
 */
public final class Native950PrayerIconScaleTest {

    private static final int NPC_BITS = 7, AREA_TYPE = 0;
    /** Protect from Melee as {@code Native950PrayerIcons} emits it: sprite group 440, file 0. */
    private static final int PRAYER_SPRITES = 440, PROTECT_FROM_MELEE = 0;

    private static Native950PlayerMasks.HeadIcons protectFromMelee() {
        return Native950PlayerMasks.HeadIcons.empty().with(0, PRAYER_SPRITES, PROTECT_FROM_MELEE);
    }

    /** The mask block a viewer must receive for {@code icons}, composed by the encoder's own writer. */
    private static byte[] iconBlock(Native950PlayerMasks.HeadIcons icons) {
        return Native950PlayerMasks.encode(Native950PlayerMasks.builder().headIcons(icons).build());
    }

    private static Actor[] world(Actor... actors) {
        Actor[] table = new Actor[Native950PlayerInfo.SLOTS];
        for (Actor actor : actors) table[actor.index] = actor;
        return table;
    }

    private static boolean contains(byte[] haystack, byte[] needle) {
        outer:
        for (int start = 0; start + needle.length <= haystack.length; start++) {
            for (int i = 0; i < needle.length; i++) if (haystack[start + i] != needle[i]) continue outer;
            return true;
        }
        return false;
    }

    /** A 255-byte appearance body unique to {@code index}, so every actor spends the full budget. */
    private static byte[] body(int index) {
        byte[] appearance = new byte[255];
        for (int i = 0; i < appearance.length; i++) appearance[i] = (byte) (index * 31 + i);
        return appearance;
    }

    // ---------------------------------------------------------------- D2: skip-run starvation

    /**
     * A standing player who toggles a prayer changes nothing but the icon set. With the idle
     * viewer ahead of them in the local list, the round-2 lookahead swept them into its skip run
     * and, because nothing else about them ever changes, kept doing so on every later frame.
     */
    @Test public void anIconOnlyChangeIsNotSweptIntoAnIdleNeighboursSkipRun() {
        Native950Viewport view = new Native950Viewport(1);
        Actor viewer = Actor.at(1, 3200, 3200, 0);
        Actor idle = Actor.at(2, 3201, 3200, 0);
        view.initialScene(world(viewer), NPC_BITS, AREA_TYPE, 0, 0);
        // Two frames with nobody praying: the two neighbours are added and then settle.
        view.frame(world(viewer, idle, Actor.at(3, 3202, 3200, 0)));
        view.frame(world(viewer, idle, Actor.at(3, 3202, 3200, 0)));

        Native950PlayerMasks.HeadIcons icons = protectFromMelee();
        Actor praying = Actor.builder(3, 3202, 3200, 0).headIcons(icons).build();
        byte[] expected = iconBlock(icons);
        // Five idle frames is far more than the two passes need; the point is that the block
        // arrives at all. On the round-2 encoder it never does.
        boolean sent = false;
        for (int frame = 0; frame < 5 && !sent; frame++)
            sent = contains(view.frame(world(viewer, idle, praying)).payload(), expected);
        assertTrue("an icon-only change must reach the viewer even behind an idle slot", sent);
    }

    /** And once it has been sent, the per-viewer cache must still suppress the repeat. */
    @Test public void theIconIsSentOnceAndThenSuppressed() {
        Native950Viewport view = new Native950Viewport(1);
        Actor viewer = Actor.at(1, 3200, 3200, 0);
        Actor idle = Actor.at(2, 3201, 3200, 0);
        view.initialScene(world(viewer), NPC_BITS, AREA_TYPE, 0, 0);
        view.frame(world(viewer, idle, Actor.at(3, 3202, 3200, 0)));
        view.frame(world(viewer, idle, Actor.at(3, 3202, 3200, 0)));

        Native950PlayerMasks.HeadIcons icons = protectFromMelee();
        Actor praying = Actor.builder(3, 3202, 3200, 0).headIcons(icons).build();
        byte[] expected = iconBlock(icons);
        int sent = 0;
        for (int frame = 0; frame < 6; frame++)
            if (contains(view.frame(world(viewer, idle, praying)).payload(), expected)) sent++;
        assertEquals("exactly one icon block for one unchanged icon set", 1, sent);
    }

    // ---------------------------------------------------------------- D1: the render budget

    /**
     * Thirty freshly seen neighbours, each with a full 255-byte body, spend the render budget on
     * appearances. The praying player's icon block must be deferred rather than appended on top,
     * and must arrive on the next frame, when the bodies are cached and the budget is free.
     */
    @Test public void aSpentRenderBudgetDefersTheIconBlockInsteadOfOverrunningTheFrame() {
        Native950Viewport view = new Native950Viewport(1);
        Actor viewer = Actor.at(1, 3200, 3200, 0);
        view.initialScene(world(viewer), NPC_BITS, AREA_TYPE, 0, 0);

        Native950PlayerMasks.HeadIcons icons = protectFromMelee();
        byte[] expected = iconBlock(icons);
        // Indices 2..31 carry bodies; the praying player takes the highest index so the crowd is
        // encoded first, exactly as a player walking into a busy region is encoded last.
        Actor[] crowd = new Actor[31];
        for (int index = 2; index <= 31; index++)
            crowd[index - 2] = Actor.builder(index, 3200 + (index % 5), 3200 + index / 5, 0)
                    .appearance(body(index)).build();
        crowd[30] = Actor.builder(32, 3204, 3207, 0).headIcons(icons).build();
        Actor[] table = world(crowd);
        table[1] = viewer;

        byte[] crowded = view.frame(table).payload();
        assertTrue("the crowd's bodies must have spent the budget",
                crowded.length > Native950PlayerInfo.APPEARANCE_BUDGET);
        assertFalse("an icon block must not be appended past the spent render budget",
                contains(crowded, expected));

        // Nothing changed, so no body is re-sent and the budget is free again.
        byte[] settled = view.frame(table).payload();
        assertTrue("the deferred icon block must arrive on the next frame that has room",
                contains(settled, expected));
    }
}
