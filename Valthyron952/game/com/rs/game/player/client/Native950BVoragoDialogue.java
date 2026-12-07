package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;

/**
 * BOSSAUTH vorago: the Borehole face's dialogue, verbatim from Transcript:Vorago (revid 36613804): the first meeting, the
 * "What are you?" / "What are you doing here?" questions, "Can I face you?" (which makes the player eligible: the two coloured
 * messages and the challenge explanation), "So, do we fight?" and the hard-mode lines. The first pass replaced all of this with
 * an invented three-option menu ("Vorago: The Immoveable. The Enduring." / "I am of this earth. I am of its power...").
 *
 * <p>Tag-40 slot 0 bits (module slot map): bit 0 = eligible (heard "Can I face you?" to the end), bit 1 = met (the
 * "Welcome, stranger." introduction has been given).
 */
final class Native950BVoragoDialogue extends Dialogue {
    /** The talking face (17161) speaks in the chat head. */
    static final int FACE = 17161;
    static final int ELIGIBLE = 1, MET = 2;
    static final String SELECT = SEND_DEFAULT_OPTIONS_TITLE, CHALLENGE_TITLE = "Challenge Vorago?", WE_FIGHT = "We fight.", NOT_NOW = "Not right now.";
    static final String IMPATIENT = "So impatient you surfacers are. Speak to me first, for to engage in battle with me ill-prepared could mean your death.";
    static final String HARD_UNWORTHY = "I'm impressed you've come this close, however I'm not going to spend my time on the unworthy.";
    static final String HARD_BEGONE = "I don't think you are quite up to the challenge. Begone.";
    /** "Vorago accepts your challenge and begins to charge a massive attack." (Transcript, orange #dc7800). */
    static final String ACCEPTS = "<col=dc7800>Vorago accepts your challenge and begins to charge a massive attack.";
    /** First "Can I face you?": the two coloured game messages and the dialogue box (Transcript; their 20 s / 50,000 are the 2013 text). */
    static final String ELIGIBLE_GREEN = "<col=00c800>You can now challenge Vorago to fight. 20 seconds after the challenge, Vorago will hit 50,000 damage across you and other players who chose to join you. Be ready!";
    static final String ELIGIBLE_ORANGE = "<col=dc7800>Only players who have also spoken to Vorago this far will be offered the option to join a fight if you initiate a challenge.";
    static final String ELIGIBLE_BOX = "<col=e12323>Challenging Vorago will initiate an attack</col>. After 20 seconds he will unleash <col=e12323>50,000</col> damage across yourself and those who choose to accept and go with you into the borehole. Only players who have also spoken to Vorago this far will be offered the option to join a fight if you initiate a challenge.";
    static final String FAILED_GROUP = "...and so another group fails to survive my power.";

    private enum Mode { TALK, IMPATIENT, BEGONE }
    private final Native950BVoragoEncounter e;
    private final Mode mode;
    private int stage;
    private Runnable next;

    private Native950BVoragoDialogue(Native950BVoragoEncounter e, Mode mode) { this.e = e; this.mode = mode; }

    /** Talk-to on the face. */
    static void talk(Player p, Native950BVoragoEncounter e) { p.getDialogueManager().startDialogue(new Native950BVoragoDialogue(e, Mode.TALK)); }
    /** Challenge before being eligible. */
    static void impatient(Player p, Native950BVoragoEncounter e) { p.getDialogueManager().startDialogue(new Native950BVoragoDialogue(e, Mode.IMPATIENT)); }
    /** Challenge in a hard-mode encounter whose creator lacks the hard-mode requirement. */
    static void begone(Player p, Native950BVoragoEncounter e) { p.getDialogueManager().startDialogue(new Native950BVoragoDialogue(e, Mode.BEGONE)); }
    /**
     * The hard-mode requirement: the six normal rotations personally mauled. Wiki Hard mode (Vorago): "the instance creator must have
     * mauled all six rotations in normal mode. Players who haven't mauled all six rotations can still join a hard mode fight by joining
     * the instance creator" - so the transcript's "unworthy" lines apply when the creator lacks it (Native950BVoragoEncounter.hostQualified).
     */
    static boolean hardEligible(Player p) { return (Native950BVorago.flags(p, 1) & 63) == 63; }
    static boolean eligible(Player p) { return (Native950BVorago.flags(p, 0) & ELIGIBLE) != 0; }
    static boolean defeated(Player p) { return Native950BossKillCount.kills(p, Native950BVorago.KEY) + Native950BossKillCount.hardModeKills(p, Native950BVorago.KEY) > 0; }
    static boolean mauled(Player p) { return (Native950BVorago.flags(p, 1) & 63) != 0 || (Native950BVorago.flags(p, 2) & 63) != 0; }

    private String name() { return player.getDisplayName(); }
    private void vorago(Runnable then, String text) { next = then; sendNPCDialogue(FACE, NORMAL, text); }
    private void you(Runnable then, String text) { next = then; sendPlayerDialogue(NORMAL, text); }
    private void box(Runnable then, String text) { next = then; sendDialogue(text); }
    private void options(int at, String title, String... options) { next = null; stage = at; sendOptionsDialogue(title, options); }
    private void finishWith(String text) { vorago(this::end, text); }

    @Override public void start() {
        if (mode == Mode.IMPATIENT) { finishWith(IMPATIENT); return; }
        if (mode == Mode.BEGONE) { finishWith(HARD_BEGONE); return; }
        if (e.hard()) {
            if (!e.hostQualified()) { finishWith(HARD_UNWORTHY); return; }
            vorago(() -> you(() -> vorago(() -> options(30, SELECT, WE_FIGHT, NOT_NOW),
                    "Never. I told you before that I am the Enduring. So, do we fight?"), "Haven't you had enough?"),
                    name() + ", I'm glad you've come. Now that I've warmed up a bit, how about a real fight?");
            return;
        }
        if ((Native950BVorago.flags(player, 0) & (MET | ELIGIBLE)) == 0) {
            Native950BVorago.setFlags(player, 0, Native950BVorago.flags(player, 0) | MET);
            vorago(() -> you(() -> vorago(this::initial, "So be it, " + name() + ". I am the Immoveable. The Enduring. You may call me Vorago."),
                    "I'm no stranger. Call me " + name() + "."), "Welcome, stranger.");
            return;
        }
        vorago(this::initial, mauled(player) ? name() + " defeats me, and yet returns..." : name() + " returns.");
    }

    private void initial() { options(1, SELECT, "What are you?", "What are you doing here?", "I don't want to talk to you."); }
    private void what() { options(2, SELECT, "You talk like you don't know what you are.", "So where did you come from?", "Do you know much about gods?", "Back to original questions."); }
    private void battle() { options(3, SELECT, "Worthy of facing you?", "Can I face you?", "Back to original questions."); }
    private void fight() { options(4, CHALLENGE_TITLE, WE_FIGHT, NOT_NOW); }

    @Override public void run(int interfaceId, int componentId) {
        if (next != null) { Runnable r = next; next = null; r.run(); return; }
        switch (stage) {
            case 1:
                if (componentId == OPTION_1) vorago(() -> you(() -> vorago(this::what,
                        "They are known to me. I am not as they are, however. The earth soul and I are as one, and they are my wards."),
                        "I've heard of living rock creatures, not far from here. Are you of the same kind?"),
                        "I know only that I am of the earth, and the earth and I are one. More than those above see and know. I am here to ensure the continuation of that life.");
                else if (componentId == OPTION_2) vorago(() -> you(() -> vorago(this::battle, "Those worthy of facing me in battle."), "Waiting for what?"), "I am waiting.");
                else if (componentId == OPTION_3) finishWith("It is wise of you to leave. Farewell.");
                else end();
                return;
            case 2:
                if (componentId == OPTION_1) vorago(() -> you(() -> vorago(() -> you(() -> vorago(this::what,
                        "Should I deem it necessary. Should something be of significant enough worth to warrant it, yes."), "You could fight?"),
                        "I feel the fury of the battles that have taken place on this good earth. I can command it to take shape and fight back, if necessary."),
                        "Command it? What do you mean by that?"),
                        "It is hard to describe in words that you will understand. I am one with the earth soul. It permeates me, and grants me the power to command the earth.");
                else if (componentId == OPTION_2) vorago(() -> you(() -> vorago(() -> you(() -> vorago(this::what,
                        "I have it. I may be stopped but not destroyed, I will simply reform in new earth once more. Besides, I hold the only weapon ever to defeat me within my rock itself."),
                        "Interesting. Where would that weapon be now?"),
                        "I remember taking shape at one point in my past, using the power of the earth to destroy. I was defeated by a powerful weapon."),
                        "A lot has changed recently for us all. Do you remember anything before this reawakening?"),
                        "That is an unknown. I feel reawakened of late, as if the world has changed.");
                else if (componentId == OPTION_3) vorago(() -> you(() -> vorago(() -> you(() -> vorago(this::what,
                        // "After Tuska Comes" (the world event concluded in 2015)
                        "I have done. The world devourer came to destroy this earth. This earth rose up to meet the challenger. The challenger lies motionless in the ocean. The earth remains."),
                        "You'd fight them?"),
                        "No. Their concerns are not mine. I seek only to defend the deep earth, and to repel those who would do it harm."),
                        "Are you aligned to any?"),
                        "They are known to me, yes.");
                else if (componentId == OPTION_4) initial();
                else end();
                return;
            case 3:
                if (componentId == OPTION_1) vorago(() -> you(() -> vorago(this::battle, defeated(player)
                        ? "You have defeated me in the past. Consider yourself worthy."
                        : "To prepare for what is to come, I must fight at the peak of my strength. Those who cannot stand before my power are not worthy. To fight me would be a waste of their lives and of time."),
                        "Who are the unworthy, then?"),
                        "Yes. I must do battle with the strongest ones of this world, to defend against what is to come.");
                else if (componentId == OPTION_2) vorago(() -> you(() -> vorago(() -> you(() -> vorago(this::canFace,
                        "I won't hold back. Ensure anyone you bring with you has spoken to me about this as well before I take them with us into the borehole."),
                        "When you say 'raw power', how much are we talking about here?"),
                        "If you or a group of your allies can withstand my raw power, I will face you in combat inside the borehole below."),
                        "I'm listening."),
                        "I offer a fair test to those who wish to challenge me - a test of resilience and resolve.");
                else if (componentId == OPTION_3) initial();
                else end();
                return;
            case 4:
                if (componentId == OPTION_1) { end(); e.challenge(player); }
                else if (componentId == OPTION_2) vorago(this::initial, "A wise decision, " + name() + ".");
                else end();
                return;
            case 30:
                if (componentId == OPTION_1) { end(); e.challenge(player); }
                else if (componentId == OPTION_2) finishWith("A wise decision. I'll be waiting.");
                else end();
                return;
            default:
                end();
        }
    }

    /** After "I won't hold back...": the first time, the player becomes eligible (two coloured messages + the box); later, "So, do we fight?". */
    private void canFace() {
        if (!eligible(player)) {
            Native950BVorago.setFlags(player, 0, Native950BVorago.flags(player, 0) | ELIGIBLE);
            player.sendMessage(ELIGIBLE_GREEN);
            player.sendMessage(ELIGIBLE_ORANGE);
            box(this::battle, ELIGIBLE_BOX);
            return;
        }
        vorago(this::fight, "So, do we fight?");
    }

    @Override public void finish() { }
}
