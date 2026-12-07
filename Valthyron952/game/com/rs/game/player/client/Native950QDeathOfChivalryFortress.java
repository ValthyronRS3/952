package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QDeathOfChivalry.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Fortress infiltration: suspicion bar (temp attr 0-100) and guard/York/Marius/Graves dialogues.
 * Wiki recommended path nets low/zero suspicion after the forced first +25.
 */
final class Native950QDeathOfChivalryFortress {
    private Native950QDeathOfChivalryFortress() { }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    static void openPortcullis(Native950QDeathOfChivalry q, Player p) {
        if (!q.valid(p) || q.stage(p) < DISGUISED) { p.sendMessage("Nothing interesting happens."); return; }
        if (q.stage(p) == DISGUISED) {
            // First guard conversation is required before entry progresses.
            NPC guard = findNear(p, GUARD_A, GUARD_PORT_TILE, 6);
            if (guard != null) { talk(q, p, guard); return; }
            start(p, () -> guardPort(q, p, null), () -> Native950QuestReach.ready(p));
            return;
        }
        p.sendMessage("You pass through the portcullis.");
    }

    static void talk(Native950QDeathOfChivalry q, Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int id = n.getId(), s = q.stage(p);
        if (id == GUARD_A && s == DISGUISED) start(p, () -> guardPort(q, p, n), guard);
        else if (id == YORK && s == FORTRESS) start(p, () -> york(q, p), guard);
        else if (id == GUARD_B && s == YORK_DONE) start(p, () -> stair1(q, p), guard);
        else if (id == MARIUS && s == STAIR1_DONE) start(p, () -> marius(q, p), guard);
        else if (id == GUARD_C && s == MARIUS_DONE) start(p, () -> stair2(q, p), guard);
        else if (id == GRAVES && s == STAIR2_DONE) start(p, () -> graves(q, p), guard);
        else start(p, () -> steps(say(id, "Move along."), END), guard);
    }

    private static NPC findNear(Player p, int id, WorldTile tile, int dist) {
        for (NPC n : com.rs.game.World.getNPCs()) {
            if (n == null || n.getId() != id || n.hasFinished()) continue;
            if (n.getPlane() == tile.getPlane() && n.withinDistance(tile, dist)) return n;
        }
        return null;
    }

    private static List<Step> bump(Native950QDeathOfChivalry q, Player p, int delta, List<Step> next) {
        return steps(perform(() -> {
            addSuspicion(p, delta);
            if (suspicion(p) >= 100) q.kickFromFortress(p);
        }), act(() -> suspicion(p) >= 100 ? steps(END) : next));
    }

    /** First chat always forces suspicion to 25, then recommended 1-1. */
    private static List<Step> guardPort(Native950QDeathOfChivalry q, Player p, NPC n) {
        int speaker = n != null ? n.getId() : GUARD_A;
        return steps(say(speaker, "Halt! State your business, captain."),
                menu("Select an Option", labels(
                        "Out of my way.",
                        "I am Captain Dulcin.",
                        "Let me through."),
                        steps(me("Out of my way."), act(() -> afterForced(q, p, speaker))),
                        steps(me("I am Captain Dulcin."), act(() -> afterForced(q, p, speaker))),
                        steps(me("Let me through."), act(() -> afterForced(q, p, speaker)))),
                END);
    }
    private static List<Step> afterForced(Native950QDeathOfChivalry q, Player p, int speaker) {
        setSuspicion(p, 25);
        return steps(say(speaker, "What are you doing with a knight of Saradomin?"),
                menu("Select an Option", labels(
                        "He is my prisoner.",
                        "Torture, you mean - you monster!",
                        "I am taking my captive to the tallest tower of the fortress."),
                        steps(me("He is my prisoner."), act(() -> guardPort3(q, p, speaker, 0))),
                        steps(me("Torture, you mean - you monster!"), act(() -> guardPort3(q, p, speaker, 30))),
                        steps(me("I am taking my captive to the tallest tower of the fortress."), act(() -> guardPort3(q, p, speaker, 0)))),
                END);
    }
    private static List<Step> guardPort3(Native950QDeathOfChivalry q, Player p, int speaker, int d2) {
        return bump(q, p, d2, steps(
                say(speaker, "And what do you intend?"),
                menu("Select an Option", labels(
                        "No, I have something... special planned for him.",
                        "My reasons are none of your concern.",
                        "I thought I'd give him the tour..."),
                        steps(me("No, I have something... special planned for him."),
                                act(() -> enterFort(q, p, speaker, -5))),
                        steps(me("My reasons are none of your concern."),
                                act(() -> enterFort(q, p, speaker, 0))),
                        steps(me("I thought I'd give him the tour..."),
                                act(() -> enterFort(q, p, speaker, 30)))),
                END));
    }
    private static List<Step> enterFort(Native950QDeathOfChivalry q, Player p, int speaker, int d3) {
        return bump(q, p, d3, steps(
                say(speaker, "Very well, captain. Proceed."),
                perform(() -> {
                    if (q.at(p, DISGUISED)) {
                        q.set(p, FORTRESS, 0);
                        p.setNextWorldTile(new WorldTile(3021, 3542, 0));
                    }
                }), END));
    }

    private static List<Step> york(Native950QDeathOfChivalry q, Player p) {
        return steps(say(YORK, "Captain. Why is the prisoner not under guard?"),
                menu("Select an Option", labels(
                        "I have pacified him with magic.",
                        "Are you suggesting I cannot handle a mere knight of Saradomin?",
                        "Saradomin sent just the two of us.",
                        "(Ignore him)"),
                        steps(me("I have pacified him with magic."), act(() -> yorkDone(q, p, 30))),
                        steps(me("Are you suggesting I cannot handle a mere knight of Saradomin?"), act(() -> yorkDone(q, p, -5))),
                        steps(me("Saradomin sent just the two of us."), act(() -> yorkDone(q, p, 30))),
                        steps(me("(Ignore him)"), act(() -> yorkDone(q, p, 10)))),
                END);
    }
    private static List<Step> yorkDone(Native950QDeathOfChivalry q, Player p, int delta) {
        return bump(q, p, delta, steps(
                say(YORK, delta <= 0 ? "Of course, captain. Forgive me." : "As you say..."),
                perform(() -> q.advance(p, FORTRESS, YORK_DONE, 0)), END));
    }

    private static List<Step> stair1(Native950QDeathOfChivalry q, Player p) {
        return steps(say(GUARD_B, "Prisoners aren't allowed on the upper levels."),
                menu("Select an Option", labels(
                        "What do you want, maggot?",
                        "Er, yes?",
                        "What is it?"),
                        steps(me("What do you want, maggot?"), act(() -> stair1b(q, p, -5))),
                        steps(me("Er, yes?"), act(() -> stair1b(q, p, 25))),
                        steps(me("What is it?"), act(() -> stair1b(q, p, 0)))),
                END);
    }
    private static List<Step> stair1b(Native950QDeathOfChivalry q, Player p, int d1) {
        return bump(q, p, d1, steps(
                say(GUARD_B, "By whose orders may he pass?"),
                menu("Select an Option", labels(
                        "By whose orders?",
                        "This prisoner is to be sacrificed.",
                        "Stand aside, or you will regret it."),
                        steps(me("By whose orders?"), act(() -> stair1done(q, p, 0))),
                        steps(me("This prisoner is to be sacrificed."), act(() -> stair1done(q, p, -5))),
                        steps(me("Stand aside, or you will regret it."), act(() -> stair1done(q, p, 0)))),
                END));
    }
    private static List<Step> stair1done(Native950QDeathOfChivalry q, Player p, int d2) {
        return bump(q, p, d2, steps(
                say(GUARD_B, "Aye, captain."),
                perform(() -> {
                    if (q.advance(p, YORK_DONE, STAIR1_DONE, 0))
                        p.setNextWorldTile(new WorldTile(2998, 3576, 1));
                }), END));
    }

    private static List<Step> marius(Native950QDeathOfChivalry q, Player p) {
        return steps(say(MARIUS, "Captain Dulcin. Will you receive the mark of Zamorak?"),
                menu("Select an Option", labels(
                        "What is the mark of Zamorak?",
                        "Yes.",
                        "No.",
                        "(Remove your helmet.)"),
                        steps(me("What is the mark of Zamorak?"), act(() -> marius2(q, p, 25))),
                        steps(me("Yes."), act(() -> marius2(q, p, 0))),
                        steps(me("No."), act(() -> marius2(q, p, 25))),
                        steps(me("(Remove your helmet.)"), act(() -> marius2(q, p, 100)))),
                END);
    }
    private static List<Step> marius2(Native950QDeathOfChivalry q, Player p, int d1) {
        return bump(q, p, d1, steps(
                say(MARIUS, "Then what of the ritual?"),
                menu("Select an Option", labels(
                        "You have no authority over me, priest.",
                        "I shall return after I deal with this Temple Knight.",
                        "Later."),
                        steps(me("You have no authority over me, priest."), act(() -> mariusDone(q, p, 20))),
                        steps(me("I shall return after I deal with this Temple Knight."), act(() -> mariusDone(q, p, -5))),
                        steps(me("Later."), act(() -> mariusDone(q, p, 0)))),
                END));
    }
    private static List<Step> mariusDone(Native950QDeathOfChivalry q, Player p, int d2) {
        return bump(q, p, d2, steps(
                say(MARIUS, "As you wish, captain."),
                perform(() -> q.advance(p, STAIR1_DONE, MARIUS_DONE, 0)), END));
    }

    private static List<Step> stair2(Native950QDeathOfChivalry q, Player p) {
        return steps(say(GUARD_C, "You cannot bring a prisoner up there."),
                menu("Select an Option", labels(
                        "Fool. He is to be sacrificed.",
                        "I am bringing him to the tallest tower.",
                        "Why, what's on the upper levels?"),
                        steps(me("Fool. He is to be sacrificed."), act(() -> stair2b(q, p, 10))),
                        steps(me("I am bringing him to the tallest tower."), act(() -> stair2b(q, p, 0))),
                        steps(me("Why, what's on the upper levels?"), act(() -> stair2b(q, p, 30)))),
                END);
    }
    private static List<Step> stair2b(Native950QDeathOfChivalry q, Player p, int d1) {
        return bump(q, p, d1, steps(
                say(GUARD_C, "And the weapon?"),
                menu("Select an Option", labels(
                        "We need him to recover the weapon of power, as you know.",
                        "This one's stubborn. He needs some extra encouragement."),
                        steps(me("We need him to recover the weapon of power, as you know."), act(() -> stair2done(q, p, -5))),
                        steps(me("This one's stubborn. He needs some extra encouragement."), act(() -> stair2done(q, p, -5)))),
                END));
    }
    private static List<Step> stair2done(Native950QDeathOfChivalry q, Player p, int d2) {
        return bump(q, p, d2, steps(
                say(GUARD_C, "Understood."),
                perform(() -> {
                    if (q.advance(p, MARIUS_DONE, STAIR2_DONE, 0))
                        p.setNextWorldTile(new WorldTile(3030, 3535, 2));
                }), END));
    }

    private static List<Step> graves(Native950QDeathOfChivalry q, Player p) {
        return steps(say(GRAVES, "Captain! The witch has escaped - the operation is compromised."),
                menu("Select an Option", labels(
                        "Report, soldier.",
                        "Tell me of the witch.",
                        "Stand aside. I will handle this."),
                        steps(me("Report, soldier."), act(() -> gravesKnock(q, p, 0))),
                        steps(me("Tell me of the witch."), act(() -> gravesKnock(q, p, 0))),
                        steps(me("Stand aside. I will handle this."), act(() -> gravesKnock(q, p, 0)))),
                END);
    }
    private static List<Step> gravesKnock(Native950QDeathOfChivalry q, Player p, int delta) {
        return bump(q, p, delta, steps(
                box("Owen knocks Lieutenant Graves unconscious."),
                menu("Select an Option", labels("Kill him.", "Tie him up."),
                        steps(me("Kill him."), act(() -> gravesDone(q, p))),
                        steps(me("Tie him up."), act(() -> gravesDone(q, p)))),
                END));
    }
    private static List<Step> gravesDone(Native950QDeathOfChivalry q, Player p) {
        return steps(perform(() -> {
                    if (q.advance(p, STAIR2_DONE, GRAVES_DONE, GRAVES_KILLED)) {
                        Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(COINS, 250)},
                                () -> q.word(p), () -> q.at(p, GRAVES_DONE), () -> { });
                    }
                }),
                box("You find 250 coins on Graves."),
                END);
    }

    static void stairs(Native950QDeathOfChivalry q, Player p, WorldObject o) {
        int id = o.getId(), s = q.stage(p);
        if (id == STAIRS_NW_UP) {
            if (s < YORK_DONE) { p.sendMessage("You should speak to Lieutenant York first."); return; }
            if (s == YORK_DONE) {
                NPC g = findNear(p, GUARD_B, GUARD_STAIR1_TILE, 6);
                if (g != null) talk(q, p, g);
                else start(p, () -> stair1(q, p), () -> Native950QuestReach.ready(p));
                return;
            }
            p.setNextWorldTile(new WorldTile(2998, 3576, 1)); return;
        }
        if (id == STAIRS_NW_DOWN) { p.setNextWorldTile(new WorldTile(2998, 3576, 0)); return; }
        if (id == STAIRS_SE_UP) {
            if (s < MARIUS_DONE) { p.sendMessage("You should speak to Hierophant Marius first."); return; }
            if (s == MARIUS_DONE) {
                NPC g = findNear(p, GUARD_C, GUARD_STAIR2_TILE, 6);
                if (g != null) talk(q, p, g);
                else start(p, () -> stair2(q, p), () -> Native950QuestReach.ready(p));
                return;
            }
            p.setNextWorldTile(new WorldTile(3030, 3535, 2)); return;
        }
        if (id == STAIRS_SE_DOWN) { p.setNextWorldTile(new WorldTile(3030, 3535, 1)); return; }
        if (id == STAIRS_NW2_UP) { p.setNextWorldTile(new WorldTile(2998, 3576, 3)); return; }
        if (id == STAIRS_NW2_DOWN) { p.setNextWorldTile(new WorldTile(2998, 3576, 2)); return; }
        if (id == STAIRS_RITUAL_UP) { p.setNextWorldTile(new WorldTile(3031, 3577, 3)); return; }
        if (id == STAIRS_RITUAL_DOWN) { p.setNextWorldTile(new WorldTile(3030, 3576, 2)); return; }
    }

    static void tickFollower(Native950QDeathOfChivalry q, Player p) {
        if (!q.valid(p)) return;
        int s = q.stage(p);
        if (s < FORTRESS || s >= CRYPT) {
            Native950QuestKills.retire(p, q, 15);
            return;
        }
        NPC owen = Native950QuestKills.find(p, q, 15);
        if (owen == null || owen.hasFinished()) {
            if (p.isLocked() || p.getNextWorldTile() != null) return;
            WorldTile at = beside(p);
            if (at != null) Native950QuestKills.summon(p, q, 15, OWEN_FOLLOW, at, 0);
            return;
        }
        int d = Math.max(Math.abs(owen.getX() - p.getX()), Math.abs(owen.getY() - p.getY()));
        if (owen.getPlane() != p.getPlane() || d > 12) {
            WorldTile at = beside(p);
            if (at != null) { owen.resetWalkSteps(); owen.setNextWorldTile(at); }
        } else if (d > 2 && owen.getNextWorldTile() == null) {
            owen.resetWalkSteps();
            owen.calcFollow(p, 2, true, true);
        }
    }
    private static WorldTile beside(Player p) {
        for (int[] d : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
            WorldTile t = new WorldTile(p.getX() + d[0], p.getY() + d[1], p.getPlane());
            if (com.rs.game.World.isFloorFree(t.getPlane(), t.getX(), t.getY(), 1)) return t;
        }
        return new WorldTile(p);
    }
}
