package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QWitchsHouse.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Witch's House conversations and message boxes, from Transcript:Witch's House (RS3 wiki, read 3 Oct 2026). Lines are the
 * transcript's own; "[mister/lady]" is resolved from the player's appearance.
 *
 * <p>NARRATED / APPROXIMATED (reports/quests10/witchs-house.md): Accept / Not Right Now is the shared quest-start menu
 * (retail opens the Quest Overview); the transcript's {{Tbox}} item pictures are the chatbox item box (interface 1189);
 * its plain narration lines ("A mouse runs out of a hole.", the magnet on the mouse) are message boxes; its {{Pop-up}}
 * warnings are not shown (the pop-up interface is not verified on this revision) - their red chat lines are.
 */
final class Native950QWitchsHouseDialogue {
    private Native950QWitchsHouseDialogue() { }

    static String gendered(Player p, String male, String female) { return p.getAppearence() == null || p.getAppearence().isMale() ? male : female; }

    // ================================================================= Harvey
    static void harvey(Native950QWitchsHouse q, Player p, NPC n) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> harveyScript(q, p, n), () -> Native950QuestReach.nearNpc(p, n)));
    }
    private static List<Step> harveyScript(Native950QWitchsHouse q, Player p, NPC n) {
        final int h = n.getId();
        if (!q.valid(p)) return steps(say(h, "Your saved quest progress is not supported. It has been kept unchanged."));
        int s = q.stage(p);
        if (s == 0) {
            List<Step> accepted = steps(me("Okay, I'll see what I can do."), say(h, "Thanks, " + gendered(p, "mister", "lady") + "!"));
            List<Step> declined = steps(me("Get it back yourself."), say(h, "You're a meany!"), box("The boy starts crying again."));
            return steps(me("Hello, young man."), box("The boy sobs."),
                    menu("Select an Option", labels("What's the matter?", "Well, if you're not going to answer, I'll go."),
                            steps(me("What's the matter?"),
                                    say(h, "I've kicked my ball over that hedge into that garden! The old lady who lives there is scary! She's locked the ball in her shed! Can you get my ball back for me, please?"),
                                    // APPROXIMATED: retail opens the Quest Overview for Accept Quest / Not Right Now.
                                    accept(p, KEY, "Witch's House", accepted, declined)),
                            steps(me("Well, if you're not going to answer, I'll go."), box("The boy sniffs slightly."))));
        }
        if (s >= COMPLETE) {
            if (Native950QuestRewards.owed(p, q))
                // local wording: the transcript has no owed-reward branch (the only way to owe this XP-only reward is locked XP)
                return steps(say(h, "Thank you for getting my ball back!"),
                        act(() -> { Native950QuestRewards.claim(p, q, REWARD, () -> Native950QuestReach.nearNpc(p, n)); return steps(END); }));
            return steps(say(h, "Thank you for getting my ball back!"), me("You're welcome."));
        }
        if (s == BALL_TAKEN && p.getInventory().containsItem(BALL, 1))
            return steps(me("Hi, I have got your ball back. It was MUCH harder than I thought it would be."),
                    item(BALL, "You give the ball back."),
                    say(h, "Thank you so much!"),
                    act(() -> { q.finish(p, n); return steps(END); }));
        return steps(say(h, "Have you got my ball back yet?"), me("Not yet."), say(h, "Well, it's in the shed in that garden."));
    }

    // ================================================================= scenery lines
    /** A line the player thinks aloud at a door (the transcript gives these as the player's own speech). */
    static void thought(Native950QWitchsHouse q, Player p, WorldObject o, String text) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(me(text)), () -> Native950QuestReach.ready(p) && p.withinDistance(o, 2)));
    }
    /** The transcript's {{Tbox}}: the found item's picture beside the line. */
    static void found(Native950QWitchsHouse q, Player p, WorldObject o, int itemId, String text) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(item(itemId, text)), () -> Native950QuestReach.ready(p) && p.withinDistance(o, 3)));
    }
    /** A plain narration line of the transcript, as a message box. */
    static void narrate(Native950QWitchsHouse q, Player p, String text, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(Native950QuestScript.box(text)), guard));
    }
    /** Local wording (the transcript has no full-backpack line). */
    static void noRoom(Player p) { p.sendMessage("You don't have enough room in your backpack."); }
}
