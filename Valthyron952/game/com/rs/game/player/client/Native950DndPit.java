package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * The Pit (RS3 wiki "The Pit", "Talent scout", fetched 27 Sep 2026).
 *
 * <ul>
 *   <li>Finishing a lap of an Agility course that has a talent scout may catch his attention (the hook is
 *       Native950AgilityProgress.recordLap); the player then has about a minute to talk to him. After an attempt there is
 *       a 30-35 minute cooldown. A daily D&amp;D reset token (or the "D&amp;D token (the pit)") grants the next chance at
 *       once, once per day. An Agility cape lets the player play at any time for the cape's reduced XP (no gamble).</li>
 *   <li>One of the six wiki games is picked at random: Crate Expectations (5 of 16 crates hide one key), Punch the Hungry
 *       Sheeps (5 of 14 sheep), High-low There (6 correct guesses on 1-9), The Floor is Lava (five rows of three crates, one
 *       weak crate per row), Karaoke (dodging falling rocks) and Put the Thing in the Other Thing (match three blocks).</li>
 *   <li>Success: the wiki's per-course, per-game XP, the gorilla mask on the first success, and the Risking Crate gamble
 *       (x2, x1 or x0.5 with equal chance) or keep the XP. Failure: the wiki's failure XP. Either way a 1/3 chance of a
 *       nimble outfit piece the player does not own yet.</li>
 * </ul>
 * APPROXIMATIONS: the games are played in the chatbox beside the scout rather than in the Pit arena; the scout's
 * interest chance is 1 in 10 finished laps (unpublished, with no bad-luck mitigation); Karaoke is survived 90% of the
 * time; only the courses this port records laps for can call the scout (Gnome Stronghold basic/advanced, Barbarian
 * Outpost basic/advanced, Wilderness, Hefin, Het's Oasis).
 */
public final class Native950DndPit implements Native950BossModule {
    static final String KEY = "dnd:the-pit", DND = "pit";
    static final int[] SCOUTS = {14362, 14363, 14364, 14365, 20300};
    static final int GORILLA_MASK = 22314, TOKEN = 25411;
    static final int[] NIMBLE = {36894, 36893, 36892, 36891, 36890};
    static final int[] AGILITY_CAPES = {9771, 9772};
    static final String[] GAMES = {"Floor is Lava!", "Punch the Hungry Sheeps!", "Put the Thing in the Other Thing!", "Crate Expectations!", "Karaoke!", "High-low There!"};
    /** Native course id -> wiki row: success and failure XP per game (wiki "Success" / "Failure" tables). */
    static final int[] COURSE_IDS = {Native950AgilityProgress.GNOME_BASIC, Native950AgilityCourses.BARBARIAN, Native950AgilityCourses.WILDERNESS,
            Native950AgilityCourses.GNOME_ADVANCED, Native950AgilityCourses.BARBARIAN_ADVANCED, Native950AgilityCourses.HEFIN, Native950AgilityCourses.HETS};
    static final double[][] SUCCESS = {{648, 713, 804, 908, 1038, 1168}, {1196, 1314, 1482, 1674, 1913, 2153}, {3809, 4190, 4723, 5332, 6094, 6856},
            {4350, 4785, 5394, 6090, 6960, 7830}, {4938, 5957, 6123, 6912, 7900.5, 8888}, {5625, 6187, 6975, 7000, 9000, 10125}, {5940, 6534, 7365, 8316, 9504, 10692}};
    static final double[][] FAILURE = {{216, 237, 268, 302, 346, 389}, {398, 438, 494, 558, 635, 717}, {1268, 1396.1, 1574, 1776, 2031, 2285},
            {1450, 1595, 1798, 2030, 2320, 2610}, {1646, 1810, 2040.1, 2304, 2633, 2962}, {1875, 2062.1, 2325, 2625, 3000, 3375}, {1980, 2178, 2455, 2772, 3168, 3564}};
    static final double[] CAPE = {199, 219, 247, 279, 318, 358};
    static final int INTEREST_TICKS = 100, CHANCE = 10;

    Native950BossRandom random;
    Native950DndPit() { }
    private Native950BossRandom random() { return random != null ? random : Native950BossRandom.live(); }
    static Native950DndPit live() { return Native950BSysDistractions.activity(Native950DndPit.class); }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        for (int s : SCOUTS) Native950Dnd.requireNpc(s, "Talent scout");
        Native950Dnd.requireItem(GORILLA_MASK, "Gorilla mask"); Native950Dnd.requireItem(NIMBLE[0], "Nimble headwear"); Native950Dnd.requireItem(NIMBLE[4], "Nimble boots");
    }
    public int[] npcIds() { return SCOUTS.clone(); }

    static int courseRow(int course) { for (int i = 0; i < COURSE_IDS.length; i++) if (COURSE_IDS[i] == course) return i; return -1; }

    // ------------------------------------------------------------------ the scout's interest

    /** Agility hook: a finished lap of {@code course}. */
    public static void onLap(Player p, int course) {
        Native950DndPit pit = live();
        if (pit != null && p != null) pit.lap(p, course);
    }

    boolean lap(Player p, int course) {
        if (courseRow(course) < 0) return false;
        Native950Dnd.put(p, "pit.course", course + 1);
        long now = Native950Dnd.now();
        boolean token = Native950Dnd.get(p, "pit.token") != 0;
        if (!token && now < Native950Dnd.get(p, "pit.cooldown")) return false;
        if (!token && random().between(1, CHANCE) != 1) return false;
        Native950Dnd.put(p, "pit.interest", now + INTEREST_TICKS * 600L);
        Native950Dnd.put(p, "pit.course", course + 1);
        p.sendMessage("<col=ff8800>Hey, " + p.getDisplayName() + "! Come over here!");
        return true;
    }

    boolean interested(Player p) { return Native950Dnd.get(p, "pit.interest") > Native950Dnd.now(); }
    static boolean wearingCape(Player p) { int c = p.getEquipment().getCapeId(); for (int id : AGILITY_CAPES) if (c == id) return true; return false; }

    // ------------------------------------------------------------------ the scout

    public boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null || !Native950Dnd.isOption(n, option, "Talk to")) return false;
        for (int s : SCOUTS) if (s == n.getId()) return true;
        return false;
    }

    public void interactNpc(Player p, NPC n, int option) {
        boolean cape = wearingCape(p) && p.getSkills().getLevelForXp(Skills.AGILITY) >= 99;
        boolean token = Native950Dnd.get(p, "pit.token") != 0;
        if (!interested(p) && !cape && !token) {
            Native950Dnd.talk(p, n, steps(say(n.getId(), "Keep running those laps. If you impress me, I might have a job for you in the Pit.")));
            return;
        }
        int course = (int) Native950Dnd.get(p, "pit.course") - 1;
        boolean capeRun = !interested(p) && !token;
        if (course < 0 || courseRow(course) < 0) course = Native950AgilityProgress.GNOME_BASIC;
        Native950Dnd.put(p, "pit.interest", 0);
        Native950Dnd.put(p, "pit.token", 0);
        Native950Dnd.put(p, "pit.cooldown", Native950Dnd.now() + (30 + random().between(0, 5)) * 60_000L);
        Native950Dnd.use(p, DND, Native950Dnd.Period.DAILY);
        int game = random().between(0, GAMES.length - 1);
        Native950Dnd.talk(p, n, steps(say(n.getId(), "Ooh, you've got talent! Let's see what you can do in the Pit..."), box("Snotgut and Scrambles present: " + GAMES[game]),
                play(p, game, capeRun ? -1 : courseRow(course))));
    }

    // ------------------------------------------------------------------ the games

    /** Runs {@code game}, then pays out. {@code row} = course row, or -1 for an Agility cape run. */
    Step play(Player p, int game, int row) {
        Native950BossRandom r = random();
        switch (game) {
            case 3: return pick(p, game, row, 16, 5, r.between(0, 15), "Open crate", "You open the crate...");
            case 1: return pick(p, game, row, 14, 5, r.between(0, 13), "Punch sheep", "You punch the sheep...");
            case 5: return highLow(p, row, r.between(1, 9), 0);
            case 0: return lava(p, row, 0);
            case 2: return thing(p, row, 0, new int[]{r.between(0, 3), r.between(0, 3), r.between(0, 3)});
            default: return act(() -> steps(result(p, 4, row, r.chance(0.9D))));
        }
    }

    /** Crate Expectations / Punch the Hungry Sheeps: {@code tries} picks among {@code n}; one hides the key. */
    Step pick(Player p, int game, int row, int n, int tries, int key, String what, String flavour) {
        return pickPage(p, game, row, n, tries, key, what, flavour, new boolean[n], 0);
    }
    private Step pickPage(Player p, int game, int row, int n, int left, int key, String what, String flavour, boolean[] opened, int from) {
        List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
        List<Integer> closed = new ArrayList<>(); for (int i = 0; i < n; i++) if (!opened[i]) closed.add(i);
        int shown = Math.min(closed.size() - from, closed.size() - from > 5 ? 4 : 5);
        for (int k = from; k < from + shown; k++) {
            final int i = closed.get(k);
            labels.add(what + " " + (i + 1));
            branches.add(steps(act(() -> {
                opened[i] = true;
                if (i == key) return steps(box(flavour + " and find the key!"), result(p, game, row, true));
                if (left - 1 <= 0) return steps(box(flavour + " nothing. You're out of chances."), result(p, game, row, false));
                return steps(box(flavour + " nothing there. (" + (left - 1) + " left)"), pickPage(p, game, row, n, left - 1, key, what, flavour, opened, 0));
            })));
        }
        if (from + shown < closed.size()) { final int next = from + shown; labels.add("More..."); branches.add(steps(act(() -> steps(pickPage(p, game, row, n, left, key, what, flavour, opened, next))))); }
        return Native950Dnd.menuOf("Choose (" + left + " left)", labels, branches);
    }

    Step highLow(Player p, int row, int shown, int streak) {
        return menu("The number is " + shown + ". Higher or lower? (" + streak + "/6)", labels("Higher", "Lower"),
                steps(act(() -> steps(guess(p, row, shown, streak, true)))), steps(act(() -> steps(guess(p, row, shown, streak, false)))));
    }
    private Step guess(Player p, int row, int shown, int streak, boolean higher) {
        int next = random().between(1, 9);
        boolean right = higher ? next > shown : next < shown;
        if (next == shown) right = true; // a tie does not end the game
        if (!right) return act(() -> steps(box("It's " + next + "! Wrong!"), result(p, 5, row, false)));
        if (streak + 1 >= 6) return act(() -> steps(box("It's " + next + "! Six in a row!"), result(p, 5, row, true)));
        return act(() -> steps(highLow(p, row, next, streak + 1)));
    }

    Step lava(Player p, int row, int layer) {
        return menu("Row " + (layer + 1) + " of 5: which crate?", labels("Left crate", "Middle crate", "Right crate"),
                steps(act(() -> steps(jump(p, row, layer)))), steps(act(() -> steps(jump(p, row, layer)))), steps(act(() -> steps(jump(p, row, layer)))));
    }
    private Step jump(Player p, int row, int layer) {
        boolean weak = random().between(0, 2) == 0;
        if (weak) return act(() -> steps(box("The crate breaks! You fall into the lava... well, the floor."), result(p, 0, row, false)));
        if (layer + 1 >= 5) return act(() -> steps(box("You reach the other side!"), result(p, 0, row, true)));
        return act(() -> steps(lava(p, row, layer + 1)));
    }

    static final String[] SHAPES = {"Circle", "Square", "Triangle", "Star"};
    Step thing(Player p, int row, int hole, int[] shapes) {
        return menu("Indentation " + (hole + 1) + " is a " + SHAPES[shapes[hole]].toLowerCase() + ". Which block?", labels(SHAPES),
                steps(act(() -> steps(fit(p, row, hole, shapes, 0)))), steps(act(() -> steps(fit(p, row, hole, shapes, 1)))),
                steps(act(() -> steps(fit(p, row, hole, shapes, 2)))), steps(act(() -> steps(fit(p, row, hole, shapes, 3)))));
    }
    private Step fit(Player p, int row, int hole, int[] shapes, int chosen) {
        if (chosen != shapes[hole]) return act(() -> steps(box("It doesn't fit, and time runs out!"), result(p, 2, row, false)));
        if (hole + 1 >= 3) return act(() -> steps(box("All three blocks fit!"), result(p, 2, row, true)));
        return act(() -> steps(thing(p, row, hole + 1, shapes)));
    }

    // ------------------------------------------------------------------ rewards

    /** Pays the game's XP (and the gamble on a course success), the gorilla mask and the nimble roll. */
    Step result(Player p, int game, int row, boolean success) {
        return act(() -> {
            nimble(p);
            if (row < 0) { // Agility cape: reduced XP, no gamble
                if (success) { Native950Dnd.xp(p, Skills.AGILITY, CAPE[game]); mask(p); }
                return steps(box(success ? "You win! You gain " + CAPE[game] + " Agility experience." : "Better luck next time."));
            }
            if (!success) { Native950Dnd.xp(p, Skills.AGILITY, FAILURE[row][game]); return steps(box("You failed, but you still earn " + FAILURE[row][game] + " Agility experience.")); }
            mask(p);
            double xp = SUCCESS[row][game];
            return steps(menu("You win " + xp + " Agility experience! Gamble it at the Risking Crate?", labels("Take the experience.", "Open the Risking Crate."),
                    steps(perform(() -> Native950Dnd.xp(p, Skills.AGILITY, xp))),
                    steps(act(() -> { double m = gamble(random()); Native950Dnd.xp(p, Skills.AGILITY, xp * m); return steps(box("The Risking Crate gives you x" + m + ": " + (xp * m) + " Agility experience.")); }))));
        });
    }

    static double gamble(Native950BossRandom r) { int roll = r.between(0, 2); return roll == 0 ? 2.0 : roll == 1 ? 1.0 : 0.5; }

    static void mask(Player p) {
        if (Native950Dnd.get(p, "pit.mask") != 0) return;
        Native950Dnd.put(p, "pit.mask", 1);
        Native950Dnd.give(p, GORILLA_MASK, 1);
    }

    void nimble(Player p) {
        if (random().between(1, 3) != 1) return;
        List<Integer> missing = new ArrayList<>();
        for (int id : NIMBLE) if (Native950Dnd.carried(p, id) == 0 && !p.getBank().containsItem(id, 1) && p.getEquipment().getItems().getNumberOf(id) == 0) missing.add(id);
        if (missing.isEmpty()) return;
        Native950Dnd.give(p, missing.get(random().between(0, missing.size() - 1)), 1);
    }

    /** A daily reset token or the Pit token: the next talk to a scout is guaranteed. */
    static void tokenReset(Player p) { Native950Dnd.put(p, "pit.token", 1); Native950Dnd.put(p, "pit.cooldown", 0); }

    public String describe(Player p) { return "The Pit: " + (p != null && interested(p) ? "scout interested" : "no interest"); }
}
