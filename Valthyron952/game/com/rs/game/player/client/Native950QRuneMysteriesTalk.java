package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QRuneMysteries.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Rune Mysteries - Ariane / tower wizards / guardian / organ (wiki Quick guide paths). */
final class Native950QRuneMysteriesTalk {
    private final Native950QRuneMysteries q;

    Native950QRuneMysteriesTalk(Native950QRuneMysteries q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    // ================================================================= Ariane
    void ariane(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == 0) start(p, () -> arianeStart(p), guard);
        else if (s == STARTED) start(p, () -> steps(
                say(ARIANE, "Lure that vortex into the power beam - Air Strike, or any Magic!"),
                perform(() -> q.ensureVortex(p)), END), guard);
        else if (s == LIBRARY) start(p, () -> arianeBridge(p), guard);
        else if (s == INVESTIGATE) start(p, () -> arianeWaiting(p), guard);
        else if (s == REPORTED) start(p, () -> steps(
                say(ARIANE, "Ask Ellaron about entering the ruins - he was my mentor."), END), guard);
        else if (s == HINT || s == BOOKS) start(p, () -> steps(
                say(ARIANE, "The books and organ are on the ground floor. Water Surge is the key."), END), guard);
        else if (s == KEY_GOT) start(p, () -> arianeKey(p), guard);
        else if (s == RUINS) start(p, () -> steps(
                say(ARIANE, "The rune guardian thinks we're apprentices. Take its test."), END), guard);
        else if (s == ORDER) start(p, () -> steps(
                say(ARIANE, "There's a gap. Climb behind that statue and push it down."), END), guard);
        else if (s == GAP) start(p, () -> arianeStudyStart(p), guard);
        else if (s == STUDY) start(p, () -> arianeAfterStudySteps(p), guard);
        else if (s == DELAY) start(p, () -> arianeFinish(p), guard);
        else if (s >= COMPLETE) start(p, () -> arianePost(p), guard);
        else start(p, () -> steps(say(ARIANE, "The tower is in danger."), END), guard);
    }

    private List<Step> arianeStart(Player p) {
        return steps(
                say(ARIANE, "Valina won't let me in. Sedridor expelled me - but I've seen the tower burn."),
                say(ARIANE, "Please - warn them. Something is wrong in the power beam."),
                menu("Select an Option", labels("I'll help.", "Not interested."),
                        steps(me("I'll help."),
                                accept(p, KEY, "Rune Mysteries",
                                        steps(say(ARIANE, "Thank you! Quickly - into the tower!"),
                                                perform(() -> q.ensureVortex(p)), END),
                                        steps(me("On second thought..."), say(ARIANE, "Please reconsider."), END))),
                        steps(me("Not interested."), say(ARIANE, "Then the tower may fall."), END)),
                END);
    }

    private List<Step> arianeBridge(Player p) {
        return steps(
                say(ARIANE, "I'm a seer. They resent that. Sedridor warded me out as a Zamorakian."),
                say(ARIANE, "The old tower burned a century ago. Speak to Traiborn, Sedridor, and Ellaron - anything unusual?"),
                perform(() -> { if (q.at(p, LIBRARY)) q.advance(p, LIBRARY, INVESTIGATE); }), END);
    }

    private List<Step> arianeWaiting(Player p) {
        if ((q.questFlags(p) & ASKED_ALL) != ASKED_ALL) {
            return steps(say(ARIANE, "Talk to Traiborn, Sedridor, and Ellaron upstairs."), END);
        }
        return steps(
                me("I've spoken to some of the wizards..."),
                me("Wizard Traiborn said something came through the library floor."),
                say(ARIANE, "From the sealed ruins of the first tower! Rumour says Water Surge opens the door."),
                menu("Select an Option", labels("Then let's investigate!", "I'll get right on it."),
                        steps(perform(() -> { if (q.at(p, INVESTIGATE)) q.advance(p, INVESTIGATE, REPORTED); }), END),
                        steps(perform(() -> { if (q.at(p, INVESTIGATE)) q.advance(p, INVESTIGATE, REPORTED); }), END)),
                END);
    }

    private List<Step> arianeKey(Player p) {
        return steps(
                me("I've got the key to the ruins."),
                say(ARIANE, "East of the tower - the seashore door. Use the key!"),
                menu("Select an Option", labels("Let's go.", "In a moment."),
                        steps(me("Let's go."), say(ARIANE, "I'll meet you there."), END),
                        steps(me("In a moment."), END)),
                END);
    }

    private List<Step> arianeStudyStart(Player p) {
        return steps(
                say(ARIANE, "These vortices match the one that attacked Borann. Lure one into my circle."),
                perform(() -> q.ensureStudyVortex(p)), END);
    }

    void arianeAfterStudy(Player p) {
        start(p, () -> arianeAfterStudySteps(p), () -> true);
    }

    private List<Step> arianeAfterStudySteps(Player p) {
        return steps(
                say(ARIANE, "Not ghosts - soul fragments. The old wizards poured themselves into the beam."),
                say(ARIANE, "Someone removed the seal recently. I can replace it, but you must delay Sedridor's purge."),
                menu("Select an Option", labels("Okay, I'll do that now.", "What should I do?"),
                        steps(me("Okay, I'll do that now."),
                                say(ARIANE, "Play the organ - interrupt their ritual. Then meet me outside."), END),
                        steps(me("What should I do?"),
                                say(ARIANE, "Play the organ in the tower until Sedridor loses focus."), END)),
                END);
    }

    private List<Step> arianeFinish(Player p) {
        return steps(
                say(ARIANE, "The seal holds. The tower is safe - for now. Thank you."),
                perform(() -> {
                    p.sendMessage("You are known as " + p.getDisplayName() + " " + ORDERS[order(q.questFlags(p))] + ".");
                    p.sendMessage("Speak to the Rune Guardian later to change your wizard title.");
                    Native950QuestRewards.complete(p, q, DELAY, q.questFlags(p), REWARD, () -> q.at(p, DELAY));
                }), END);
    }

    private List<Step> arianePost(Player p) {
        if (Native950QuestRewards.owed(p, q)) {
            return steps(say(ARIANE, "Your reward still waits."),
                    perform(() -> Native950QuestRewards.claim(p, q, REWARD, () -> true)), END);
        }
        return steps(say(ARIANE, "The mysteries run deeper. We'll speak again."), END);
    }

    // ================================================================= Wizards
    void traiborn(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> steps(
                me("Have you seen anything unusual lately?"),
                say(TRAIBORN, "A Thingummywut in the power beam! Or a swirly thing. Came up from the ruins."),
                perform(() -> {
                    q.addFlag(p, Q_TRAIBORN);
                    p.sendMessage("You gather Traiborn's account.");
                }), END), guard);
    }

    void sedridor(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == STUDY) {
            start(p, () -> steps(say(SEDRIDOR, "(He ignores you, casting Icyenic Purge.)"), END), guard);
            return;
        }
        start(p, () -> steps(
                me("Ariane says the tower is in danger."),
                say(SEDRIDOR, "Valina told me. I'm preparing an Icyenic Purge through the beam. Evidence first."),
                menu("Select an Option", labels("What are you going to do?", "Goodbye."),
                        steps(say(SEDRIDOR, "Cleanse the beam. That is all you need to know."),
                                perform(() -> q.addFlag(p, Q_SEDRIDOR)), END),
                        steps(perform(() -> q.addFlag(p, Q_SEDRIDOR)), END)),
                END), guard);
    }

    void ellaron(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s >= REPORTED && s < HINT) {
            start(p, () -> ellaronHint(p), guard);
            return;
        }
        start(p, () -> steps(
                me("Ariane says the tower is in danger."),
                say(ELLARON, "I believe her visions. I'll speak to Sedridor. She was my finest student."),
                perform(() -> q.addFlag(p, Q_ELLARON)), END), guard);
    }

    private List<Step> ellaronHint(Player p) {
        return steps(
                me("How can I get into the old tower?"),
                say(ELLARON, "Only the archmage may know. I certainly couldn't tell an outsider."),
                me("You do know, though?"),
                say(ELLARON, "The Water Surge rumour... understanding the spell is the key. Perien wrote on Magic and music."),
                me("It's such a pity you couldn't help. Maybe I'll visit the library."),
                say(ELLARON, "The eastern bookcase on the ground floor is... informative."),
                perform(() -> {
                    if (q.at(p, REPORTED)) q.advance(p, REPORTED, HINT);
                    q.addFlag(p, Q_ELLARON);
                }), END);
    }

    // ================================================================= Guardian quiz
    void guardian(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (q.stage(p) != RUINS) {
            start(p, () -> steps(say(GUARDIAN, "The orders remember you."), END), guard);
            return;
        }
        start(p, () -> quiz(p, 0, new int[4]), guard);
    }

    private List<Step> quiz(Player p, int qn, int[] scores) {
        if (qn >= 5) {
            int best = 0;
            for (int i = 1; i < 4; i++) if (scores[i] > scores[best]) best = i;
            final int order = best;
            return steps(
                    say(GUARDIAN, "You belong with the " + ORDERS[order].replace("the ", "") + " order."),
                    perform(() -> {
                        q.setFlags(p, withOrder(q.questFlags(p), order));
                        if (q.at(p, RUINS)) q.advance(p, RUINS, ORDER);
                        p.sendMessage("The guardian steps aside. You may proceed.");
                        p.setNextWorldTile(STUDY_ROOM);
                    }), END);
        }
        String[][] qs = {
                {"You could cheat on a test after illness. Do you...", "Cheat only to catch up.", "Cheat as much as I can.", "Don't cheat - I wouldn't learn.", "Don't cheat - it would be wrong."},
                {"An elder's diary of unique magic must be destroyed. Do you...", "Destroy it unread.", "Copy the important parts, then destroy.", "Keep it secretly.", "Put it in the library."},
                {"A rival spreads lies about you. Do you...", "Challenge them to a duel.", "Reason with the villagers.", "Ask them to stop.", "Play practical jokes back."},
                {"Your apprentice is talented but undisciplined. Do you...", "Constantly challenge them.", "Show patience and compassion.", "Balance their weaknesses.", "Let them pursue interests."},
                {"A ritual uses demonic lore but seems safe. Do you...", "Study it yourself.", "Stop the ritual.", "Balance demonic influence.", "Proceed, guarding yourself."}
        };
        // colour scores: 0 blue, 1 red, 2 green, 3 grey - map options per wiki
        int[][] map = {
                {2, 1, 3, 0},
                {0, 2, 1, 3},
                {0, 3, 2, 1},
                {1, 0, 2, 3},
                {3, 0, 2, 1}
        };
        String[] row = qs[qn];
        int[] colours = map[qn];
        return steps(
                say(GUARDIAN, row[0]),
                menu("Select an Option", labels(row[1], row[2], row[3], row[4]),
                        steps(perform(() -> scores[colours[0]]++), act(() -> quiz(p, qn + 1, scores))),
                        steps(perform(() -> scores[colours[1]]++), act(() -> quiz(p, qn + 1, scores))),
                        steps(perform(() -> scores[colours[2]]++), act(() -> quiz(p, qn + 1, scores))),
                        steps(perform(() -> scores[colours[3]]++), act(() -> quiz(p, qn + 1, scores)))),
                END);
    }

    // ================================================================= Organ
    void organ(Player p) {
        int s = q.stage(p);
        if (s == STUDY || s == DELAY) {
            q.bumpDistract(p);
            p.sendMessage("You mash the organ keys. The wizards falter.");
            return;
        }
        if (s < BOOKS) {
            p.sendMessage("You play a few notes. Nothing happens.");
            return;
        }
        // reset sequence trackers when starting
        p.getTemporaryAttributtes().put(ATTR_ORG_B, 0);
        p.getTemporaryAttributtes().put(ATTR_ORG_AS, 0);
        p.getTemporaryAttributtes().put(ATTR_ORG_GS, 0);
        p.getTemporaryAttributtes().put(ATTR_ORG_G, 0);
        p.getTemporaryAttributtes().put(ATTR_NOTE, 0); // phase: 0=B, 1=A#, 2=G#, 3=G
        start(p, () -> organMenu(p), () -> true);
    }

    private List<Step> organMenu(Player p) {
        return steps(
                box("Play the organ - B×10, then A#×7, then G#, then G."),
                menu("Organ", labels("Play B", "Play A#", "Play G#", "Play G", "Stop"),
                        steps(perform(() -> note(p, 0)), act(() -> organMenu(p))),
                        steps(perform(() -> note(p, 1)), act(() -> organMenu(p))),
                        steps(perform(() -> note(p, 2)), act(() -> organMenu(p))),
                        steps(perform(() -> note(p, 3)), act(() -> organMenu(p))),
                        steps(me("That's enough."), END)),
                END);
    }

    private void note(Player p, int which) {
        int phase = attr(p, ATTR_NOTE);
        String[] keys = {"B", "A#", "G#", "G"};
        int[] need = {10, 7, 1, 1};
        String[] attrs = {ATTR_ORG_B, ATTR_ORG_AS, ATTR_ORG_GS, ATTR_ORG_G};
        if (which != phase) {
            p.sendMessage("Wrong note - the melody resets. Start again with B.");
            p.getTemporaryAttributtes().put(ATTR_ORG_B, 0);
            p.getTemporaryAttributtes().put(ATTR_ORG_AS, 0);
            p.getTemporaryAttributtes().put(ATTR_ORG_GS, 0);
            p.getTemporaryAttributtes().put(ATTR_ORG_G, 0);
            p.getTemporaryAttributtes().put(ATTR_NOTE, 0);
            return;
        }
        int c = attr(p, attrs[which]) + 1;
        p.getTemporaryAttributtes().put(attrs[which], c);
        p.sendMessage("You play " + keys[which] + " (" + c + "/" + need[which] + ").");
        if (c >= need[which]) {
            if (phase >= 3) {
                q.giveKey(p);
                return;
            }
            p.getTemporaryAttributtes().put(ATTR_NOTE, phase + 1);
            p.sendMessage("Next: " + keys[phase + 1] + " ×" + need[phase + 1] + ".");
        }
    }

    private static int attr(Player p, String key) {
        Object o = p.getTemporaryAttributtes().get(key);
        return o instanceof Integer ? (Integer) o : 0;
    }
}
