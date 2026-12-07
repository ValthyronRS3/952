package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.ForceTalk;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Follow the leader (RuneScape Wiki, <i>Dungeoneering/Puzzles#Follow the leader</i>): "This room contains as many whole
 * statues as players ... The remaining statues are just broken statues. This room also contains 5 pads. The pads near the
 * fixed statues are active ... only a number of them equal to the number of members in your party (1-5) are active ... Each
 * player must stand on an active pad and react to the closest statue by mimicking the emote that the statue does. There are
 * 5 emotes (offered from a menu not from the standard emote tab): Wave, Nod head, Shake head, Laugh, Cry. All party members
 * must complete 3 correct emotes. If any player fails to choose the correct emote in time, all party members take massive
 * damage. After performing the last emote, wait for the statue(s) to call out 'You may pass'."
 *
 * <p>Template column 18: pads (52206; occult 54282, warped 35232) at (7,8) (6,7) (8,7) (6,4) (8,4); the original engine's
 * statue spots (7,11) (3,7) (11,7) (3,4) (11,4), one per pad, whole statue 12960 (a human skeleton: it plays the player
 * emote sequences) or broken statue 12962. A round starts when every active pad holds a party member; each statue shows an
 * emote and its player has ten ticks to answer from the menu. Failing costs everyone in the room 40% of their life points
 * on failure; a wrong emote preserves completed rounds (May 11, 2026 remaster).</p>
 */
final class Native950DgPuzzleFollowTheLeader extends Native950DgPuzzle {
    static final int STATUE = 12960, BROKEN = 12962;
    static final int[] PAD = {52206, 52206, 52206, 54282, 35232};
    static final int[][] PADS = {{7, 8}, {6, 7}, {8, 7}, {6, 4}, {8, 4}}, STATUES = {{7, 11}, {3, 7}, {11, 7}, {3, 4}, {11, 4}};
    /** Wave, Nod head, Shake head, Laugh, Cry: the emote tab's verified sequences (Native950Emotes). */
    static final int[] EMOTES = {14001, 855, 856, 861, 860};
    static final String[] NAMES = {"Wave", "Nod head", "Shake head", "Laugh", "Cry"};
    static final int ROUNDS = 3, ANSWER_TICKS = 10;

    final NPC[] statues = new NPC[5];
    int active, round, clock, deadline = -1, pause;
    final int[] shown = new int[5];
    final Map<Player, Integer> pads = new IdentityHashMap<Player, Integer>(), answers = new IdentityHashMap<Player, Integer>();

    Native950DgPuzzleFollowTheLeader(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order) { super(f, rs, type, order); }

    /** The original engine puts no ordinary monsters in this room. */
    @Override boolean monsters() { return false; }
    @Override void open() {
        active = Math.max(1, Math.min(5, f.partySize()));
        for (int i = 0; i < 5; i++) {
            statues[i] = spawnNpc(i < active ? STATUE : BROKEN, STATUES[i][0], STATUES[i][1]);
            statues[i].setNextFaceWorldTile(tile(PADS[i][0], PADS[i][1]));
        }
    }
    WorldTile pad(int i) { return tile(PADS[i][0], PADS[i][1]); }
    @Override boolean claimsNpc(NPC n, int option) { return false; }

    @Override void tick() {
        clock++;
        if (solved) return;
        if (pause > 0) { pause--; return; }
        if (deadline < 0) {
            // every active pad holds a party member: the statues begin
            pads.clear();
            for (int i = 0; i < active; i++) {
                Player on = null;
                for (Player m : inRoom()) if (m.matches(pad(i))) on = m;
                if (on == null) return;
                pads.put(on, i);
            }
            startRound();
            return;
        }
        for (Map.Entry<Player, Integer> e : pads.entrySet()) if (!e.getKey().matches(pad(e.getValue()))) { fail(e.getKey().getDisplayName() + " stepped off a pad!"); return; }
        if (clock >= deadline) { fail("The statues grow angry: someone was too slow!"); return; }
        if (answers.size() < pads.size()) return;
        for (Map.Entry<Player, Integer> e : answers.entrySet()) if (e.getValue() != shown[pads.get(e.getKey())]) { fail("The statues grow angry: that was the wrong emote!", false); return; }
        round++;
        if (round >= ROUNDS) {
            for (int i = 0; i < active; i++) statues[i].setNextForceTalk(new ForceTalk("You may pass."));
            deadline = -1;
            solve();
            return;
        }
        startRound();
    }
    private void startRound() {
        answers.clear();
        for (int i = 0; i < active; i++) {
            shown[i] = random().nextInt(EMOTES.length);
            statues[i].setNextFaceWorldTile(pad(i));
            statues[i].setNextAnimation(new Animation(EMOTES[shown[i]]));
        }
        deadline = clock + ANSWER_TICKS;
        for (final Map.Entry<Player, Integer> e : pads.entrySet()) ask(e.getKey());
    }
    private void ask(final Player p) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            @Override public void start() { sendOptionsDialogue("Copy the statue's emote.", NAMES[0] + ".", NAMES[1] + ".", NAMES[2] + ".", NAMES[3] + ".", NAMES[4] + "."); }
            @Override public void run(int face, int button) {
                end();
                int row = button == OPTION_1 ? 0 : button == OPTION_2 ? 1 : button == OPTION_3 ? 2 : button == OPTION_4 ? 3 : button == OPTION_5 ? 4 : -1;
                answer(p, row);
            }
            @Override public void finish() { }
        });
    }
    void answer(Player p, int emote) {
        if (solved || deadline < 0 || !pads.containsKey(p) || answers.containsKey(p) || emote < 0 || emote >= EMOTES.length) return;
        p.setNextAnimation(new Animation(EMOTES[emote]));
        answers.put(p, emote);
    }
    private void fail(String why) { fail(why, true); }
    private void fail(String why, boolean resetProgress) {
        message(why);
        for (Player m : inRoom()) { m.getDialogueManager().finishDialogue(); hurt(m, 0.4); }
        if (resetProgress) round = 0;
        deadline = -1; answers.clear(); pads.clear();
        pause = 3;
    }
    @Override String completeMessage() { return "The statues call out: you may pass. The doors unlock."; }
}
