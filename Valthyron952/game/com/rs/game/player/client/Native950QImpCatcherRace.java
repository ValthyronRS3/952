package com.rs.game.player.client;

import com.rs.game.ForceTalk;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;

/**
 * The sanguine imp's race around the air altar (Imp Catcher; wiki quest page "Sanguine bead (air ruins)", Quick guide
 * "Race the imp around the altar 4 times by clicking and running inside the four different checkpoints when they
 * appear", Transcript "The race").
 *
 * <p>What is faithful: the race happens in a private instance of the area (the transcript's "instanced version of the
 * area"): a copy of the air ruins' map chunks through {@link Native950QuestInstances}; the countdown messages; sixteen
 * checkpoints (four laps of the four points around the altar), shown one at a time as the cache's {@code Checkpoint} loc
 * (106615) with a hint arrow; "Checkpoint n/16" as each is reached; the imp's own overhead lines (Eat-my-dust!, 1! ...
 * 15!, I win!) as he passes his checkpoints; "You won the race!" / the red "You lost the race!", and the way back out.
 * The imp (24154, the examine-only "Sanguine imp") starts fast and tires, as the wiki describes.
 *
 * <p>APPROXIMATED (reports/quests100/imp-catcher.md): the checkpoint tiles (retail places them by an instance script the
 * cache does not describe) are four free tiles around the ruins, six tiles out; "inside" a checkpoint means within one
 * tile of it; the imp's pace is a fixed schedule ({@link #IMP_LEG_TICKS}: 3 ticks a leg on the first lap, then 5, 7 and
 * 10) that decides the race, and the imp NPC is walked along it for show; the screen fades and the {{Pop-up}} banners are
 * chat lines.
 */
final class Native950QImpCatcherRace implements Native950QuestInstances.Callbacks {
    /** Source-map tiles (copied into the instance): the player's start, the imp's start, and where a winner comes out. */
    static final WorldTile START = new WorldTile(3127, 3409, 0), IMP_START = new WorldTile(3128, 3409, 0), FINISH_RETURN = new WorldTile(3124, 3397, 0);
    /** East, south, west, north of the air ruins (3126-3128, 3404-3406): one lap. */
    static final int[][] CHECKPOINTS = {{3133, 3405}, {3127, 3399}, {3121, 3405}, {3127, 3411}};
    static final int TOTAL = 16;
    static final int[] IMP_LEG_TICKS = {3, 3, 3, 3, 5, 5, 5, 5, 7, 7, 7, 7, 10, 10, 10, 10};
    static final String[] IMP_COUNT = {"1!", "2!", "*GASP* 3!", "4!", "5!", "*GASP* 6!", "7!", "*gasp* 8!", "9! *gasp*", "*gasp* 10!",
            "11! *gasp*", "*gasp* 12!", "13! *gasp*", "*gasp* 14!", "15! *gasp*"};
    /** Chunks 388-393 x 423-428 (tiles 3104-3151 x 3384-3431) copied one-to-one into a free square. */
    static final Native950Instances.Template TEMPLATE = new Native950Instances.Template("imp-catcher-air-race", START,
            new Native950Instances.Copy(388, 423, 6, 6, 0, 1, 1, 0, 0));
    static final int COUNTDOWN = 4;
    private static final Object KEY = new Object();

    private final Native950QImpCatcher quest;
    private final Player player;
    private Native950Instances.Instance instance;
    private NPC imp;
    private WorldObject shown;
    private int ticks = -1, playerDone, impDone, impLeft;
    private boolean go, finished;

    private Native950QImpCatcherRace(Native950QImpCatcher quest, Player player) { this.quest = quest; this.player = player; }

    static Native950QImpCatcherRace of(Player p) {
        Object o = p == null ? null : p.getTemporaryAttributtes().get(KEY);
        return o instanceof Native950QImpCatcherRace ? (Native950QImpCatcherRace) o : null;
    }
    static boolean racing(Player p) { Native950QImpCatcherRace r = of(p); return r != null && !r.finished; }
    /** Logout: the instance rules release the square; the race just ends. */
    static void forget(Player p) { Native950QImpCatcherRace r = of(p); if (r != null) r.end(); }
    int playerCheckpoints() { return playerDone; }
    int impCheckpoints() { return impDone; }
    boolean started() { return go; }
    Native950Instances.Instance instance() { return instance; }
    NPC imp() { return imp; }
    /** The instance tile of checkpoint {@code index} (0-15). */
    WorldTile checkpoint(int index) { int[] c = CHECKPOINTS[index % CHECKPOINTS.length]; return instance.tileOf(new WorldTile(c[0], c[1], 0)); }

    /** Builds the private copy of the area, moves the player in beside the imp and starts the countdown. */
    static boolean start(Native950QImpCatcher quest, Player p) {
        if (racing(p) || Native950Instances.of(p) != null || !Native950QuestReach.ready(p)) return false;
        Native950QImpCatcherRace race = new Native950QImpCatcherRace(quest, p);
        try { race.instance = Native950QuestInstances.enter(p, TEMPLATE, race); }
        catch (RuntimeException refused) { return false; }
        if (race.instance == null) return false;
        race.imp = race.instance.spawn(Native950QImpCatcher.RACER, IMP_START);
        p.getTemporaryAttributtes().put(KEY, race);
        Native950QuestScene.begin(p, COUNTDOWN + 4); // no walking before GO!
        return true;
    }

    @Override public void tick(Native950Instances.Instance i) {
        if (finished || i != instance) return;
        boolean inside = instance.containsTile(player);
        if (!player.isActive() || player.hasFinished() || player.getRealChannel() == null || !player.getRealChannel().isActive()) { end(); return; }
        if (ticks < 0) { if (inside) ticks = 0; else return; }
        if (!inside && player.getNextWorldTile() == null) { end(); return; }       // teleported, died or walked out: the race is off
        ticks++;
        if (!go) {
            if (ticks == 1) player.sendMessage("On your marks...");
            else if (ticks == 1 + COUNTDOWN / 2) player.sendMessage("Get set...");
            else if (ticks == 1 + COUNTDOWN) {
                go = true;
                Native950QuestScene.end(player);
                player.sendMessage("GO!");
                if (imp != null) imp.setNextForceTalk(new ForceTalk("Eat-my-dust!"));
                show(0);
                impLeft = IMP_LEG_TICKS[0];
                walkImp(0);
            }
            return;
        }
        // the player first: a dead heat goes to the player
        WorldTile target = checkpoint(playerDone);
        if (player.getPlane() == target.getPlane() && player.withinDistance(target, 1)) {
            playerDone++;
            player.sendMessage("Checkpoint " + playerDone + "/" + TOTAL);
            if (playerDone >= TOTAL) { won(); return; }
            show(playerDone);
        }
        if (--impLeft <= 0) {
            impDone++;
            if (impDone >= TOTAL) { lost(); return; }
            if (imp != null) imp.setNextForceTalk(new ForceTalk(IMP_COUNT[impDone - 1]));
            impLeft = IMP_LEG_TICKS[impDone];
            walkImp(impDone);
        }
    }

    private void show(int index) {
        hide();
        WorldTile t = checkpoint(index);
        shown = new WorldObject(Native950QImpCatcher.CHECKPOINT, 10, 0, t.getX(), t.getY(), t.getPlane());
        World.spawnObject(shown);
        Native950QuestPresentation.hintArrow(player, t);
    }
    private void hide() {
        if (shown != null && !instance.released()) World.removeObject(shown);
        shown = null;
    }
    /** For show only: the imp runs on the early laps and walks later; a lagging imp is put back on his last checkpoint. */
    private void walkImp(int index) {
        if (imp == null || imp.hasFinished() || instance.released()) return;
        if (index > 0) { WorldTile last = checkpoint(index - 1); if (!imp.withinDistance(last, 2)) imp.setNextWorldTile(last); }
        WorldTile to = checkpoint(index);
        imp.resetWalkSteps();
        imp.setRun(IMP_LEG_TICKS[index] <= 3);
        int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, imp.getX(), imp.getY(), imp.getPlane(), imp.getSize(), new FixedTileStrategy(to.getX(), to.getY()), true);
        if (steps < 0) return;
        int[] xs = RouteFinder.getLastPathBufferX(), ys = RouteFinder.getLastPathBufferY();
        for (int s = steps - 1; s >= 0; s--) if (!imp.addWalkSteps(xs[s], ys[s], 25, true)) break;
    }

    private void won() {
        end();
        player.sendMessage("You won the race!");
        if (quest.advance(player, Native950QImpCatcher.SANG, 2, 3)) quest.pend(player, Native950QImpCatcher.SANG);
        // NARRATED: "Screen fades out and in, out of the instanced area." - out beside the tired imp at the finish.
        try { instance.setReturnTile(player, FINISH_RETURN); } catch (RuntimeException keepEntry) { }
        Native950QuestInstances.leave(player);
    }
    private void lost() {
        if (imp != null) imp.setNextForceTalk(new ForceTalk("I win!"));
        end();
        player.sendMessage("<col=eb2f2f>You lost the race!</col>");
        Native950QuestInstances.leave(player);
    }
    /** Clears the race's own traces (checkpoint, arrow, scene); the instance rules release the square when the player is out. */
    private void end() {
        finished = true;
        hide();
        Native950QuestPresentation.clearHintArrow(player);
        Native950QuestScene.end(player);
        if (of(player) == this) player.getTemporaryAttributtes().remove(KEY);
    }
    @Override public void released(Native950Instances.Instance i) { if (i == instance && !finished) end(); }
}
