package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongSupplier;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * SKILLS15 agility: Werewolf Skullball (RS3 wiki "Werewolf Skullball", "Transcript:Skullball Boss", "Skullball Trainer",
 * "2026 early-game rebalance" #Agility courses).
 *
 * <ul>
 * <li><b>Access</b>: "It requires level 25 Agility and completion of Creature of Fenkenstrain for the ring of charos, which is
 *     required to bypass the werewolf guard" - the shared trapdoor row carries the ring rule (Native950AgilitySkills15).</li>
 * <li><b>Start</b>: "speak to the Skullball Boss to start a game"; the ball (NPC 1659 "Skullball" [Tap, -, Kick, Shoot,
 *     Show-Goal]) "will come out of one of four holes on the wall south of the first goal in a predictable order ... western
 *     hole -> middle west -> middle east -> eastern ... The order is world based". The four holes are the four 5151 wall
 *     decorations of the 2721 map at 3552,9859 / 3554,9860 / 3555,9860 / 3557,9859 (their x columns are exactly the columns
 *     the wiki route's "Tap east x3 / Tap east / Nothing / Tap west x2" line up under the first goal).</li>
 * <li><b>Goals</b>: "10 skeletal goals that a player must make in order before being able to make the final goal" - the ten
 *     5147/5146/5148 goal triples of the map (the skeleton 5146 in the middle: "kick the ball through the middle of each goal,
 *     through the skeleton's feet"), each passed in the direction the floor arrows 5150/5149 point (north x5, east, south x3,
 *     west - the wiki route's "Shoot north ... Shoot east ... Shoot south ... Shoot west"), then the fifth hole, 5151 at
 *     3563,9866, entered northwards ("End: Shoot (or kick) north").</li>
 * <li><b>Moves</b>: "Tap - Moves the Skullball 1 square ahead. Kick - 4 squares. Shoot - 9 squares", and the wiki's rebound
 *     tables for a blockable object k squares ahead, which all equal "end floor(r/2)+1 squares from the object" with r the
 *     squares left once the ball reaches it (Shoot: 1->5, 2->5, 3->4 ... 9->1; Kick: 1->3, 2->2, 3->2, 4->1; Tap: 1->1).</li>
 * <li><b>Experience</b>: "1,200 Agility experience if finishing under 3 minutes ... 1,000 ... at 3 minutes or above with the
 *     timer starting as soon as the first goal is made ... 0 ... if 8 minutes have passed since the Skullball has spawned".</li>
 * <li><b>Arrows</b>: "An arrow will point to your ball" (hint arrow on the ball); Show-Goal "shows the player where their next
 *     goal is for 4.2 seconds" (7 ticks).</li>
 * </ul>
 * APPROX (wiki silent): the ball rolls out of its hole to y 9863 (the row the wiki route kicks from), moves at running speed
 * (two squares a tick), and the player's kick has no bound sequence (LIMIT: no kick sequence id is evidenced). Chat lines that
 * are not on the transcripts are marked local text.
 */
public final class Native950AgilitySkullball {
    private Native950AgilitySkullball() { }

    static final int BALL = 1659, BOSS = 1660, TRAINER = 1662, LEVEL = 25;
    static final double FAST_XP = 1200, SLOW_XP = 1000;
    static final int FAST_TICKS = 300, EXPIRE_TICKS = 800, SHOW_GOAL_TICKS = 7;
    /** Tap / Kick / Shoot squares (NPC options 1, 3, 4). */
    static final int TAP = 1, KICK = 4, SHOOT = 9;
    static final int PLANE = 0, START_ROW = 9863;
    /** The four spawn holes (5151 wall decorations) as the tile the ball emerges onto, west to east. */
    static final WorldTile[] HOLES = { new WorldTile(3552, 9860, 0), new WorldTile(3554, 9861, 0), new WorldTile(3555, 9861, 0), new WorldTile(3557, 9860, 0) };
    /** Goal middle tiles (the skeleton 5146) and the direction the ball must cross them: 0 north, 1 east, 2 south, 3 west. */
    static final int[][] GOALS = {
        {3555, 9870, 0}, {3556, 9883, 0}, {3558, 9891, 0}, {3557, 9900, 0}, {3558, 9906, 0},
        {3563, 9911, 1}, {3575, 9905, 2}, {3574, 9888, 2}, {3575, 9878, 2}, {3568, 9864, 3},
        {3563, 9866, 0}, // the final goal: the fifth hole (5151 @3563,9866), entered northwards
    };
    static final int FINAL = GOALS.length - 1;
    static final int[] DX = { 0, 1, 0, -1 }, DY = { 1, 0, -1, 0 };

    /** World-based hole order ("if the skullball on one world was ended on the western hole, then ... the middle west hole"). */
    private static int nextHole;
    static LongSupplier clock = () -> com.rs.cores.CoresManager.getNative950Scheduler().currentTick();

    static final class Game {
        final Player owner; final NPC ball; final long spawned; long firstGoal = -1; int goal; long showUntil = -1;
        final List<int[]> path = new ArrayList<>(); final List<Integer> scoreAt = new ArrayList<>(); int walked;
        Game(Player owner, NPC ball, long spawned) { this.owner = owner; this.ball = ball; this.spawned = spawned; }
    }
    private static final Object KEY = new Object();
    /** Every live game, so a ball whose owner logged out is cleared by the next sweep (no stranded NPC). */
    private static final java.util.Set<Game> GAMES = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    static void sweep() {
        List<Game> stale = new ArrayList<>();
        synchronized (GAMES) { for (Game g : GAMES) if (g.owner.hasFinished() || !g.owner.isActive() || game(g.owner) != g) stale.add(g); GAMES.removeAll(stale); }
        for (Game g : stale) if (!g.ball.hasFinished()) g.ball.finish();
    }
    static Game game(Player p) { Object g = p == null ? null : p.getTemporaryAttributtes().get(KEY); return g instanceof Game ? (Game) g : null; }

    // ---- routing ----------------------------------------------------------------------------------------------------

    static boolean handlesNpc(NPC npc, int option) {
        if (npc == null) return false;
        String op = npc.getNative950MenuOption(option);
        if (npc.getId() == BOSS || npc.getId() == TRAINER) return "Talk to".equalsIgnoreCase(op);
        if (npc.getId() != BALL) return false;
        return "Tap".equalsIgnoreCase(op) || "Kick".equalsIgnoreCase(op) || "Shoot".equalsIgnoreCase(op) || "Show-Goal".equalsIgnoreCase(op);
    }

    static void interact(Player p, NPC npc, int option) {
        if (npc.getId() == BOSS) { boss(p, npc); return; }
        if (npc.getId() == TRAINER) { trainer(p, npc); return; }
        Game g = game(p);
        if (g == null || g.ball != npc) { p.sendMessage("That isn't your skullball."); return; } // local text
        String op = npc.getNative950MenuOption(option);
        if ("Show-Goal".equalsIgnoreCase(op)) { showGoal(p, g); return; }
        kick(p, g, "Tap".equalsIgnoreCase(op) ? TAP : "Kick".equalsIgnoreCase(op) ? KICK : SHOOT);
    }

    // ---- conversations (Transcript:Skullball Boss, Transcript:Skullball Trainer) ------------------------------------

    static void boss(Player p, NPC npc) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> bossScript(p), () -> npc.withinDistance(p, 6)));
    }
    static List<Step> bossScript(Player p) {
        if (!Native950AgilitySkills15.wearingCharos(p)) return steps(say(BOSS, "Grrr - you don't belong in here, human!"));
        List<Step> instructions = steps(me("What are the instructions for using the skullball course?"),
                say(BOSS, "The skullball comes out of one of these four spawnholes. Just kick the ball through the middle of each goal, through the skeleton's feet."),
                say(BOSS, "There are 10 goals, which you must complete in order, and one final goal."),
                say(BOSS, "An arrow will point to your ball, just in case lots of people are using the course at the same time as yourself."),
                say(BOSS, "The better your time, the more agillity XP you will be awarded. The timer starts when you score your first goal."));
        if (game(p) != null) return steps(menu("Select an option", labels("What are the instructions for using the skullball course?",
                "I seem to have lost my ball - can I have another one?", "I give up, I can't do it - take my ball away."),
                instructions,
                steps(me("I seem to have lost my ball - can I have another one?"),
                        say(BOSS, "No problem, here's another one. You'll have to start from the beginning again, but the timer will be restarted too."),
                        perform(() -> { end(p, null); start(p); })),
                steps(me("I give up, I can't do it - take my ball away."), say(BOSS, "Oh dear, such a defeatist."), perform(() -> end(p, null)))));
        return steps(menu("Select an option", labels("I would like to do the skullball course.", "What are the instructions for the skullball course?"),
                steps(me("I think I'll give the Skullball Course a go."), act(() -> {
                    if (p.getSkills().getLevel(Skills.AGILITY) < LEVEL) return steps(box("You need an Agility level of " + LEVEL + " to use the skullball course.")); // local text
                    start(p); return null;
                })),
                instructions));
    }
    static void trainer(Player p, NPC npc) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            if (!Native950AgilitySkills15.wearingCharos(p)) return steps(say(TRAINER, "Grrr - you don't belong in here, human"));
            Game g = game(p);
            if (g != null) // "once the game has begun he will tell them how many goals they have left to make" (wording: local text)
                return steps(say(TRAINER, g.goal >= FINAL ? "Just the final goal left - put it in the hole by the start!" : "You have " + (FINAL - g.goal) + " goals left, and then the final goal."));
            return steps(me("What is this place?"), say(TRAINER, "This is the Skullball Course"),
                    say(TRAINER, "Go talk to the boss at the beginning of the course if you'd like a go."));
        }, () -> npc.withinDistance(p, 6)));
    }

    // ---- the game -----------------------------------------------------------------------------------------------------

    /** Spawns the player's ball from the next hole in the world order; true when a ball was placed. */
    static boolean start(Player p) {
        if (game(p) != null) end(p, null);
        WorldTile hole;
        synchronized (Native950AgilitySkullball.class) { hole = HOLES[nextHole]; nextHole = (nextHole + 1) % HOLES.length; }
        NPC ball = NPC.createNative950Diagnostic(BALL, new WorldTile(hole));
        if (!Native950AuthoredSources.placeAuthored(ball, null, 0, "agilitySkullball")) { p.sendMessage("The skullball course is busy; try again shortly."); return false; } // local text
        ball.enableNative950Movement(); // a native NPC only moves through processNative950Movement once made movable
        ball.setRun(true);
        Game g = new Game(p, ball, clock.getAsLong());
        p.getTemporaryAttributtes().put(KEY, g);
        synchronized (GAMES) { GAMES.add(g); }
        // APPROX (wiki silent): the ball rolls out of its hole to the row the wiki route kicks it from.
        roll(g, hole, 0, START_ROW - hole.getY(), false);
        Native950QuestPresentation.hintArrow(p, ball);
        return true;
    }

    /** Removes the game; {@code message} (or none) is shown. */
    static void end(Player p, String message) {
        Game g = game(p);
        if (g == null) return;
        p.getTemporaryAttributtes().remove(KEY);
        synchronized (GAMES) { GAMES.remove(g); }
        if (!g.ball.hasFinished()) g.ball.finish();
        Native950QuestPresentation.clearHintArrow(p);
        if (message != null) p.sendMessage(message);
    }

    static void showGoal(Player p, Game g) {
        int[] goal = GOALS[g.goal];
        Native950QuestPresentation.hintArrow(p, new WorldTile(goal[0], goal[1], PLANE));
        g.showUntil = clock.getAsLong() + SHOW_GOAL_TICKS;
    }

    /** The direction (0 N, 1 E, 2 S, 3 W) the ball moves when kicked from the player's side, or -1 when not beside it. */
    static int direction(WorldTile player, WorldTile ball) {
        int dx = ball.getX() - player.getX(), dy = ball.getY() - player.getY();
        if (Math.max(Math.abs(dx), Math.abs(dy)) != 1 || dx != 0 && dy != 0) return -1;
        return dy == 1 ? 0 : dx == 1 ? 1 : dy == -1 ? 2 : 3;
    }

    static void kick(Player p, Game g, int squares) {
        if (!g.ball.withinDistance(p, 1) || g.walked < g.path.size()) return;
        int dir = direction(p, g.ball);
        if (dir < 0) { p.sendMessage("You need to stand directly behind the skullball to kick it."); return; } // local text
        Native950FaceLock.lock(p, g.ball);
        roll(g, g.ball, dir, squares, true);
    }

    /** True when the ball may step from (x,y) in {@code dir}: open floor, or through a goal's middle along its axis. */
    static boolean open(int x, int y, int dir) {
        int nx = x + DX[dir], ny = y + DY[dir];
        for (int[] goal : GOALS) if (goal[0] == nx && goal[1] == ny && (goal[2] & 1) == (dir & 1)) return true;
        for (int[] goal : GOALS) if (goal[0] == x && goal[1] == y && (goal[2] & 1) == (dir & 1)) return World.isFloorFree(PLANE, nx, ny, 1);
        return World.checkWalkStep(PLANE, x, y, DX[dir], DY[dir], 1);
    }

    /**
     * The squares the ball visits for a move of {@code squares} in {@code dir} from {@code from}, with the wiki rebound: if a
     * blockable object stops it with r squares unused, it comes back off the object to end floor(r/2)+1 squares from it.
     */
    static List<int[]> path(WorldTile from, int dir, int squares) {
        List<int[]> out = new ArrayList<>();
        int x = from.getX(), y = from.getY(), moved = 0;
        while (moved < squares && open(x, y, dir)) { x += DX[dir]; y += DY[dir]; moved++; out.add(new int[] { x, y, dir }); }
        int r = squares - moved;
        if (r > 0) {
            int back = r / 2; // end floor(r/2)+1 squares from the object = floor(r/2) squares back from the square beside it
            int rev = (dir + 2) % 4;
            for (int i = 0; i < back && open(x, y, rev); i++) { x += DX[rev]; y += DY[rev]; out.add(new int[] { x, y, rev }); }
        }
        return out;
    }

    /** Queues the ball's squares and marks where the goals in order are scored. */
    static void roll(Game g, WorldTile from, int dir, int squares, boolean scoring) {
        List<int[]> steps = path(from, dir, squares);
        g.path.clear(); g.scoreAt.clear(); g.walked = 0;
        int next = g.goal;
        for (int i = 0; i < steps.size(); i++) {
            int[] s = steps.get(i);
            g.path.add(s);
            if (scoring && next <= FINAL && s[0] == GOALS[next][0] && s[1] == GOALS[next][1] && s[2] == GOALS[next][2]) { g.scoreAt.add(i); next++; }
        }
        g.ball.resetWalkSteps();
        for (int[] s : g.path) g.ball.addWalkSteps(s[0], s[1], -1, false);
    }

    /** Per-tick hook (Native950AgilitySkills11.tick): goals as the ball reaches them, Show-Goal expiry, the 8-minute limit. */
    static void tick(Player p) {
        sweep();
        Game g = game(p);
        if (g == null) return;
        long now = clock.getAsLong();
        if (g.ball.hasFinished() || !p.withinDistance(g.ball, 64)) { end(p, null); return; }
        if (now - g.spawned >= EXPIRE_TICKS) { end(p, "Your skullball crumbles to dust."); return; } // local text; wiki: "the Skullball will disappear"
        if (g.showUntil >= 0 && now >= g.showUntil) { g.showUntil = -1; Native950QuestPresentation.hintArrow(p, g.ball); }
        while (g.walked < g.path.size()) {
            int[] s = g.path.get(g.walked);
            if (g.ball.getX() == s[0] && g.ball.getY() == s[1]) { reached(p, g, g.walked); g.walked++; if (game(p) != g) return; continue; }
            boolean ahead = false;
            for (int i = g.walked + 1; i < g.path.size(); i++) if (g.path.get(i)[0] == g.ball.getX() && g.path.get(i)[1] == g.ball.getY()) ahead = true;
            if (!ahead) break;
            reached(p, g, g.walked); g.walked++;
            if (game(p) != g) return;
        }
        if (g.walked < g.path.size() && !g.ball.hasWalkSteps()) { // a stalled roll (blocked by a player or NPC): finish it in place
            int[] last = g.path.get(g.path.size() - 1);
            g.ball.setNextWorldTile(new WorldTile(last[0], last[1], PLANE));
        }
    }

    private static void reached(Player p, Game g, int index) {
        if (!g.scoreAt.contains(index)) return;
        long now = clock.getAsLong();
        if (g.goal == 0) g.firstGoal = now;
        if (g.goal == FINAL) { finish(p, g, now); return; }
        g.goal++;
        p.sendMessage(g.goal == FINAL ? "Goal! Now put the skullball in the final hole." : "Goal! " + (FINAL - g.goal) + " to go before the final goal."); // local text
    }

    /** "1,200 ... under 3 minutes ... 1,000 ... at 3 minutes or above" (timer from the first goal). */
    static double experience(long firstGoal, long finished) { return finished - firstGoal < FAST_TICKS ? FAST_XP : SLOW_XP; }

    private static void finish(Player p, Game g, long now) {
        double xp = experience(g.firstGoal, now);
        long seconds = Math.round((now - g.firstGoal) * 0.6);
        end(p, String.format("You complete the skullball course in %d:%02d.", seconds / 60, seconds % 60)); // local text
        Native950AgilityBoosts.award(p, xp);
        p.addLapsRan();
        Native950AgilityProgress.recordLap(p, Native950AgilitySkills15.SKULLBALL);
    }

    /** Logout / teleport out: the ball goes with the player. */
    static void onLogout(Player p) { end(p, null); }
}
