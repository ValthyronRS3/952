package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;

/**
 * SKILLS15 coordinator: King Roald III's "Ask about the beacons." topic (Transcript:King Roald, "After All Fired Up" /
 * "Beacon dialogue") through the real client protocol: the chooser entry beside the king's ordinary conversation, the
 * reward tour when nothing is due, the hand-over of the ring of fire with the transcript's line once six beacons are lit
 * at 62 Firemaking, the lost-ring spare, and the details sub-menu. The quest kit is driven under Shield of Arrav's key
 * (the kit needs a registered quest; All Fired Up is not native) with the beacon multilocs as the cache obligation.
 * Negative control: on master King Roald's chooser has no beacon entry (the first check fails there).
 */
public final class Native950FiremakingBeaconsRoaldAcceptance {
    private static final int KING_ROALD = 648, RING = 13659;
    private static final String[] MENU_NO_REWARD = {"What else needs to be done to test the beacon network?", "Tell me about rewards.",
            "I'd like a few more details, please.", "I don't have anything more to talk about, actually."};
    private static final String[] MENU_REWARD = {"I'm here to claim my reward.", "What else needs to be done to test the beacon network?",
            "I'd like a few more details, please.", "I don't have anything more to talk about, actually."};

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "King Roald III beacon rewards (SKILLS15 coordinator)", Native950QShieldOfArrav.KEY,
                () -> { if (!Native950FiremakingBeacons.verified()) throw new AssertionError("beacon multilocs 38448-38461 not verified"); },
                new WorldTile(3222, 3473, 0), k -> {
            NPC roald = k.spawn(KING_ROALD, 3222, 3476, 0);
            // ---- 1. nothing to claim: the topic sits in the chooser beside the ordinary conversation; the reward tour ----
            k.mark().open(roald).expectMenuIncludes(Native950FiremakingBeaconsRoald.TOPIC, Native950QuestHooks.ORDINARY_TOPIC);
            k.choose(Native950FiremakingBeaconsRoald.TOPIC).dialogue()
                    .expectTranscript("me: I was wondering if you could tell me more about the beacons.", "npc: Of course. What would you like to know?")
                    .expectMenu(MENU_NO_REWARD);
            k.mark().choose("Tell me about rewards.").dialogue()
                    .expectTranscript("me: Talk to me about rewards.",
                            "npc: For keeping six beacons alight, I'm prepared to grant you a ring that will aid you in Firemaking.",
                            "npc: For keeping ten beacons alight, I will grant you a pair of gloves that will work in combination with the ring.")
                    .expectMenu(MENU_NO_REWARD);
            k.mark().choose("What else needs to be done to test the beacon network?").dialogue()
                    .expectLine("The more testing, the better, " + k.p().getDisplayName() + ". I have generous rewards for you if you manage to keep six, ten and all fourteen beacons alight simultaneously.")
                    .expectMenu(MENU_NO_REWARD);
            k.mark().choose("I'd like a few more details, please.").dialogue()
                    .expectMenu("Why have you created all these beacons?", "How will these beacons work in an emergency?", "Who are these fire tenders?",
                            "I don't have anything more to talk about, actually.");
            k.mark().choose("Who are these fire tenders?").dialogue()
                    .expectLine("Not to mention their dedication and reliability. We couldn't entrust such an important job to just anyone, you know!")
                    .expectMenu("Why have you created all these beacons?", "How will these beacons work in an emergency?", "Who are these fire tenders?",
                            "I don't have anything more to talk about, actually.");
            k.mark().choose("I don't have anything more to talk about, actually.").dialogue()
                    .expectTranscript("npc: Then begone; I am a busy man.").expectNoDialogue();
            k.check(!k.p().getInventory().containsItem(RING, 1), "no ring without six lit beacons");

            // ---- 2. six beacons alight at 62 Firemaking: "I'm here to claim my reward." hands over the ring of fire ----
            Native950FiremakingBeacons.State s = Native950FiremakingBeacons.state(k.p());
            for (int i = 0; i < 6; i++) s.stage[i] = Native950FiremakingBeacons.LIT;
            k.level(Skills.FIREMAKING, 62);
            k.check(Native950FiremakingBeacons.rewardsDue(k.p()).length == 1, "six lit beacons at 62 Firemaking earn the ring");
            k.mark().open(roald); k.choose(Native950FiremakingBeaconsRoald.TOPIC); k.dialogue().expectMenu(MENU_REWARD);
            k.mark().choose("I'm here to claim my reward.").dialogue()
                    .expectTranscript("me: I'm here to claim my reward!",
                            "npc: For keeping six beacons alight simultaneously, I present you with the Ring of Fire.", "me: Thank you very much!")
                    .expectFace(1189);
            k.respond(1189, 20, -1).tick(1).dialogue()
                    .expectTranscript("npc: Thank you again, " + k.p().getDisplayName() + ". Misthalin is truly in your debt.",
                            "npc: Is there anything else you'd like to ask me?")
                    .expectMenu(MENU_NO_REWARD);
            k.check(k.p().getInventory().containsItem(RING, 1), "the ring of fire is in the backpack");
            k.check((Native950FiremakingBeacons.state(k.p()).earned & 1) != 0, "the ring is recorded as earned (reclaimable)");
            k.mark().choose("Tell me about rewards.").dialogue()
                    .expectTranscript("npc: I've granted you the Ring of Fire for keeping six beacons alight.")
                    .expectMenu(MENU_NO_REWARD);
            k.choose("I don't have anything more to talk about, actually.").dialogue().expectNoDialogue();

            // ---- 3. the ring is lost: the spare, with the transcript's line ----
            k.take(RING);
            k.mark().open(roald); k.choose(Native950FiremakingBeaconsRoald.TOPIC); k.dialogue().expectMenu(MENU_REWARD);
            k.mark().choose("I'm here to claim my reward.").dialogue()
                    .expectTranscript("npc: Lost the Ring of Fire have you? Luckily I seem to have a spare.", "me: Thank you very much!")
                    .expectFace(1189);
            k.respond(1189, 20, -1).tick(1).dialogue().expectMenu(MENU_NO_REWARD);
            k.check(k.p().getInventory().containsItem(RING, 1), "the spare ring of fire is in the backpack");
            k.choose("I don't have anything more to talk about, actually.").dialogue().expectNoDialogue();
            k.summary("King Roald's beacon topic in the chooser, reward tour, ring hand-over at six beacons, lost-ring spare, details sub-menu");
        });
    }
}
