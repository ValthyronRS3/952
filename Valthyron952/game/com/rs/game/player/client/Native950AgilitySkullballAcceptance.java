package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Packets;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS15 agility: Werewolf Skullball end to end through encrypted client input (RS3 wiki "Werewolf Skullball",
 * "Transcript:Skullball Boss"). Uses only master APIs and literal wiki/map values, so it compiles against master and FAILS
 * there (no Skullball Boss conversation, no ball).
 * <ul>
 * <li>the Skullball Boss refuses a player without a ring of charos with the transcript line;</li>
 * <li>"I would like to do the skullball course." spawns the ball (NPC 1659) from the next hole and it rolls out to row 9863;</li>
 * <li>Tap 1 / Kick 4 / Shoot 9 squares away from the kicking side, and the wiki rebound ("3 squares in front of a blockable
 *     object" + Shoot = 4 squares away from it);</li>
 * <li>all ten goals in order plus the final hole, planned square by square from the 2721 collision map and driven by real
 *     clicks; the lap pays 1,200 under three minutes and counts in the lap counter; a slow run pays 1,000;</li>
 * <li>"0 Agility experience if 8 minutes have passed since the Skullball has spawned" - the ball disappears.</li>
 * </ul>
 */
public final class Native950AgilitySkullballAcceptance {

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0])); Native950Agility.verifyCacheBindings();
        Native950World.getInstance().execute(() -> {
            try (Native950QuestTestFixture f = new Native950QuestTestFixture("skullball", new WorldTile(3550, 9866, 0))) {
                new Native950AgilitySkullballAcceptance(f).check();
            }
            return null;
        }).get(1800, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS: SKILLS15 Werewolf Skullball (" + checks + " checks)");
        System.exit(0);
    }

    static int checks;
    static void require(boolean ok, String what) { if (!ok) throw new AssertionError(what); checks++; }

    final Native950QuestTestFixture f; final Player p; NPC boss;
    Native950AgilitySkullballAcceptance(Native950QuestTestFixture f) { this.f = f; this.p = f.player; }

    // ---- map facts (2721 map, read with tools/agility/skills15/AgFind + AgilityMap950Probe) ---------------------------
    /** Goal middles (skeleton 5146) and the arrow direction 0 N, 1 E, 2 S, 3 W; the last row is the fifth hole 5151. */
    static final int[][] GOALS = { {3555, 9870, 0}, {3556, 9883, 0}, {3558, 9891, 0}, {3557, 9900, 0}, {3558, 9906, 0},
        {3563, 9911, 1}, {3575, 9905, 2}, {3574, 9888, 2}, {3575, 9878, 2}, {3568, 9864, 3}, {3563, 9866, 0} };
    static final int[] DX = { 0, 1, 0, -1 }, DY = { 1, 0, -1, 0 };
    static final int[] POWER = { 1, 4, 9 }, OPTION = { 1, 3, 4 };

    void check() {
        p.getEquipment().getItems().set(Equipment.SLOT_RING, null); p.getEquipment().refresh(Equipment.SLOT_RING);
        f.level(Skills.AGILITY, 25); p.getSkills().set(Skills.AGILITY, 25);
        boss = NPC.createNative950Diagnostic(1660, new WorldTile(3549, 9867, 0));
        Native950World.getInstance().addDiagnosticNpc(boss);
        try {
            refusedWithoutRing();
            p.getEquipment().getItems().set(Equipment.SLOT_RING, new Item(4202, 1)); p.getEquipment().refresh(Equipment.SLOT_RING);
            fullGame();
            slowGame();
            expiry();
        } finally { World.removeNative950Npc(boss); }
    }

    // ---- engine ------------------------------------------------------------------------------------------------------
    void tick() {
        CoresManager.getNative950Scheduler().tick();
        f.input.beginTick(); p.processEntity(); p.processEntityUpdate(); f.input.afterMovement();
        NPC b = ball(); if (b != null) b.processNative950Movement(); // the world's P6 native NPC move
        WorldTasksManager.processTasks();
        f.channel.write(Native950Packets.tickEnd()); f.drain(); p.resetMasks();
    }
    void ticks(int n) { for (int i = 0; i < n; i++) tick(); }
    NPC ball() {
        for (NPC n : World.getNPCs()) if (n != null && n.getId() == 1659 && !n.hasFinished() && n.getPlane() == 0
                && n.getX() >= 3540 && n.getX() <= 3585 && n.getY() >= 9855 && n.getY() <= 9916) return n;
        return null;
    }
    void move(int x, int y) { p.getActionManager().forceStop(); f.move(x, y, 0); }
    void reply(int row) {
        if (Native950OptionSelector.isOpen(p)) f.select(row); else f.choose(row);
        ticks(1);
    }
    void continueAll() { for (int i = 0; i < 12 && f.dialogue() != -1 && f.dialogue() != 1188 && !Native950OptionSelector.isOpen(p); i++) { f.cont(); ticks(1); } }
    void talkToBoss() { move(3550, 9867); f.npcClick(boss, 1); ticks(2); }
    int mark() { return f.messages().size(); }
    boolean said(int mark, String text) { List<String> m = f.messages(); for (int i = mark; i < m.size(); i++) if (m.get(i).contains(text)) return true; return false; }
    boolean shown(String text) { for (Native950QuestTestFixture.Frame fr : f.frames) if (new String(fr.body, java.nio.charset.StandardCharsets.ISO_8859_1).contains(text)) return true; return false; }

    // ---- planning (the wiki's rules over the map's collision) ----------------------------------------------------------
    static boolean goalPass(int nx, int ny, int dir) { for (int[] g : GOALS) if (g[0] == nx && g[1] == ny && (g[2] & 1) == (dir & 1)) return true; return false; }
    static boolean open(int x, int y, int dir) {
        int nx = x + DX[dir], ny = y + DY[dir];
        if (goalPass(nx, ny, dir)) return true;
        for (int[] g : GOALS) if (g[0] == x && g[1] == y && (g[2] & 1) == (dir & 1)) return World.isFloorFree(0, nx, ny, 1);
        return World.checkWalkStep(0, x, y, DX[dir], DY[dir], 1);
    }
    /** Squares visited: forward until blocked, then back floor(r/2) ("end floor(r/2)+1 squares from the object"). */
    static List<int[]> roll(int x, int y, int dir, int n) {
        List<int[]> out = new ArrayList<>(); int moved = 0;
        while (moved < n && open(x, y, dir)) { x += DX[dir]; y += DY[dir]; moved++; out.add(new int[] { x, y, dir }); }
        int back = (n - moved) / 2, rev = (dir + 2) % 4;
        for (int i = 0; i < back && open(x, y, rev); i++) { x += DX[rev]; y += DY[rev]; out.add(new int[] { x, y, rev }); }
        return out;
    }
    /** Shortest kick plan (direction, power) that carries the ball across goal {@code g} in its direction. */
    List<int[]> plan(int bx, int by, int g) {
        Map<Long, long[]> prev = new HashMap<>(); ArrayDeque<int[]> q = new ArrayDeque<>();
        long start = key(bx, by); prev.put(start, null); q.add(new int[] { bx, by });
        while (!q.isEmpty()) {
            int[] s = q.poll();
            for (int dir = 0; dir < 4; dir++) {
                int px = s[0] - DX[dir], py = s[1] - DY[dir];
                if (!World.isFloorFree(0, px, py, 1)) continue; // the kicker stands behind the ball
                for (int k = 0; k < 3; k++) {
                    List<int[]> sq = roll(s[0], s[1], dir, POWER[k]);
                    if (sq.isEmpty()) continue;
                    boolean scores = false;
                    for (int[] t : sq) if (t[0] == GOALS[g][0] && t[1] == GOALS[g][1] && t[2] == GOALS[g][2]) scores = true;
                    int[] end = sq.get(sq.size() - 1);
                    long ek = key(end[0], end[1]);
                    if (scores) {
                        List<int[]> out = new ArrayList<>(); out.add(new int[] { dir, k, s[0], s[1] });
                        long at = key(s[0], s[1]);
                        while (prev.get(at) != null) { long[] pr = prev.get(at); out.add(0, new int[] { (int) pr[1], (int) pr[2], (int) (pr[0] >> 16), (int) (pr[0] & 0xffff) }); at = pr[0]; }
                        return out;
                    }
                    if (prev.containsKey(ek) || end[0] < 3540 || end[0] > 3585 || end[1] < 9855 || end[1] > 9916) continue;
                    prev.put(ek, new long[] { key(s[0], s[1]), dir, k }); q.add(new int[] { end[0], end[1] });
                }
            }
        }
        throw new AssertionError("No kick plan from " + bx + "," + by + " to goal " + g);
    }
    static long key(int x, int y) { return ((long) x << 16) | y; }

    /** One kick through an encrypted NPC option from the square behind the ball; returns once the ball has stopped. */
    void kick(NPC b, int dir, int k) {
        move(b.getX() - DX[dir], b.getY() - DY[dir]);
        f.npcClick(b, OPTION[k]);
        for (int t = 0; t < 12; t++) { tick(); if (!b.hasWalkSteps() && t >= 1) break; }
        ticks(1);
    }

    // ---- checks ------------------------------------------------------------------------------------------------------
    void refusedWithoutRing() {
        int m = mark(); talkToBoss();
        require(shown("Grrr - you don't belong in here, human!"), "Skullball Boss: \"Grrr - you don't belong in here, human!\" without the ring of charos");
        continueAll();
        require(ball() == null, "No ball without the ring");
        System.out.println("PASS boss refuses without a ring of charos");
    }

    NPC startGame() {
        talkToBoss();
        require(f.dialogue() == 1188 || Native950OptionSelector.isOpen(p), "Skullball Boss offers the course menu, got " + f.dialogue());
        reply(1); continueAll(); ticks(1);
        NPC b = ball();
        require(b != null, "\"I would like to do the skullball course.\" spawned the skullball (NPC 1659)");
        for (int t = 0; t < 8 && b.hasWalkSteps(); t++) tick();
        ticks(1);
        require(b.getY() == 9863 && (b.getX() == 3552 || b.getX() == 3554 || b.getX() == 3555 || b.getX() == 3557),
                "The ball rolled out of a spawn hole (5151 @3552/3554/3555/3557) to row 9863, at " + b);
        return b;
    }

    void fullGame() {
        double before = p.getSkills().getXp(Skills.AGILITY);
        NPC b = startGame();
        // Rebound: from 3555,9880 a Shoot north meets the second goal's post at 3555,9883 three squares ahead -> 4 away (9879).
        List<int[]> rb = roll(3555, 9880, 0, 9);
        require(rb.get(rb.size() - 1)[1] == 9879, "Wiki rebound table: Shoot with a blockable object 3 squares ahead ends 4 squares away");
        // Tap moves 1 square: from the hole row, tap the ball one square along the row.
        int x0 = b.getX();
        int tapDir = World.checkWalkStep(0, b.getX(), b.getY(), 1, 0, 1) ? 1 : 3;
        kick(b, tapDir, 0);
        require(b.getX() == x0 + DX[tapDir] && b.getY() == 9863, "Tap moved the ball exactly one square away from the kicker, at " + b);
        int m = mark(); int laps = Native950AgilityProgress.laps(p, 23);
        for (int g = 0; g < GOALS.length; g++) {
            for (int[] step : plan(b.getX(), b.getY(), g)) {
                require(b.getX() == step[2] && b.getY() == step[3], "Ball where the plan expects before goal " + (g + 1) + ": " + b + " vs " + step[2] + "," + step[3]);
                kick(b, step[0], step[1]);
                if (b.hasFinished()) break;
            }
            if (g < GOALS.length - 1) require(!b.hasFinished(), "Ball still in play after goal " + (g + 1));
        }
        ticks(2);
        require(b.hasFinished() && ball() == null, "The final goal ended the game and removed the ball");
        double gained = p.getSkills().getXp(Skills.AGILITY) - before;
        require(Math.abs(gained - 1200) < 1e-6, "A lap under three minutes pays 1,200 Agility XP, got " + gained);
        require(Native950AgilityProgress.laps(p, 23) == laps + 1, "The skullball lap is counted");
        require(said(m, "You complete the skullball course in"), "Completion line");
        System.out.println("PASS full game: 10 goals + final hole by encrypted Tap/Kick/Shoot clicks, 1,200 XP under 3 minutes");
    }

    void slowGame() {
        double before = p.getSkills().getXp(Skills.AGILITY);
        NPC b = startGame();
        for (int[] step : plan(b.getX(), b.getY(), 0)) kick(b, step[0], step[1]);
        ticks(300); // "1,000 Agility experience if finishing at 3 minutes or above with the timer starting as soon as the first goal is made"
        for (int g = 1; g < GOALS.length && !b.hasFinished(); g++) for (int[] step : plan(b.getX(), b.getY(), g)) { kick(b, step[0], step[1]); if (b.hasFinished()) break; }
        ticks(2);
        double gained = p.getSkills().getXp(Skills.AGILITY) - before;
        require(Math.abs(gained - 1000) < 1e-6, "A lap of three minutes or more pays 1,000 Agility XP, got " + gained);
        System.out.println("PASS slow game: 1,000 XP at three minutes or above");
    }

    void expiry() {
        double before = p.getSkills().getXp(Skills.AGILITY);
        NPC b = startGame();
        ticks(800);
        require(b.hasFinished() && ball() == null, "\"the Skullball will disappear\" 8 minutes after it spawned");
        require(p.getSkills().getXp(Skills.AGILITY) == before, "An expired game pays nothing");
        System.out.println("PASS expiry: the ball disappears after 8 minutes");
    }
}
