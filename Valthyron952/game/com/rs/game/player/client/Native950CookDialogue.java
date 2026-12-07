package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.dialogue.Dialogue;

import java.util.List;

/**
 * The Lumbridge cook's whole conversation, transcribed from [[Transcript:Cook's Assistant]] (RS3,
 * the current post-16-February-2026 version - the page's own "Historical dialogue before 2026
 * early-game rebalance" section is the 2009 special-ingredient script and is deliberately not used,
 * because those three items do not exist in this cache).
 *
 * <p>Every line below is the wiki's wording. The two places where it is not are marked APPROXIMATED
 * in a comment and repeated in reports/cooks-assistant.md:</p>
 * <ul>
 *   <li>Retail opens the <b>Quest Overview</b> interface for Accept Quest / Not Right Now. This port's
 *       quest overview has no armed Accept button ({@code Native950Quests} deliberately disables
 *       component 1500:410), so the same two choices are offered as an ordinary dialogue option pair.
 *       The option labels are the transcript's.</li>
 *   <li>There is no published post-quest conversation. The one option the completed cook offers is
 *       about his range, which the [[Cook (Lumbridge)]] page does document ("Talking to him about use
 *       of his magical range, he hands out a book called the Cook-o-matic manual"); the wording of
 *       those two lines is local.</li>
 * </ul>
 *
 * <p>Cancellation safety: every page re-checks {@link Native950CooksAssistant#near} before it renders
 * or acts, so walking away, dying, being locked or the cook despawning ends the conversation instead
 * of letting a stale page hand items over or grant a reward.</p>
 */
public final class Native950CookDialogue extends Dialogue {
    private final NPC cook;

    // Page ids. Grouped by the transcript section they come from rather than numbered sequentially,
    // so a reader can line each one up with the wiki.
    private static final int GREETING = 0;               // "What am I to do?" / refused re-greeting
    private static final int INTRO_OPTIONS = 1;
    private static final int CAKE = 2;                   // "Can you make me a cake?"
    private static final int UNHAPPY = 3;                // "You don't look very happy."
    private static final int UNHAPPY_OPTIONS = 4;
    private static final int DAY_OFF = 10;               // "take the day off": pages 10..16
    private static final int HAT = 20;                   // "Nice hat!": pages 20..24
    private static final int MESS = 30;                  // the {{Anchor|mess}} pair
    private static final int MESS_2 = 31;
    private static final int ACCEPT_OPTIONS = 32;
    private static final int REFUSED_PLAYER = 33;
    private static final int REFUSED_COOK = 34;
    private static final int ACCEPTED_PLAYER = 35;
    private static final int ACCEPTED_COOK = 36;
    private static final int WHERE_ASK = 37;             // "Where can I find those, then?"
    private static final int WHERE_OPTIONS = 38;
    private static final int WHERE_ANSWER = 39;
    private static final int COINCIDENCE_1 = 40;         // the "I already have all those" easter egg
    private static final int COINCIDENCE_2 = 41;
    private static final int COINCIDENCE_3 = 42;
    private static final int COINCIDENCE_4 = 43;
    private static final int COINCIDENCE_HAND = 44;
    private static final int PROGRESS_GREETING = 50;
    private static final int PROGRESS_NONE_PLAYER = 51;
    private static final int PROGRESS_NONE_COOK = 52;
    private static final int PROGRESS_SOME_COOK = 53;
    private static final int PROGRESS_LIST = 54;
    private static final int PROGRESS_OPTIONS = 55;
    private static final int HANDOVER = 56;
    private static final int FINISH_1 = 60;
    private static final int FINISH_2 = 61;
    private static final int FINISH_3 = 62;
    private static final int FINISH_4 = 63;
    private static final int FINISH_5 = 64;
    private static final int FINISH_REWARD = 65;
    private static final int DONE_GREETING = 70;
    private static final int DONE_OPTIONS = 71;
    private static final int DONE_RANGE = 72;

    public Native950CookDialogue(NPC cook) { this.cook = cook; }

    @Override public void start() {
        if (!alive()) { end(); return; }
        switch (Native950CooksAssistant.stage(player)) {
        case Native950CooksAssistant.COMPLETE:
            page(DONE_GREETING);
            break;
        case Native950CooksAssistant.STARTED:
            page(PROGRESS_GREETING);
            break;
        default:
            page(GREETING);
            break;
        }
    }

    @Override public void run(int interfaceId, int componentId) {
        if (!alive()) { end(); return; }
        switch (stage) {
        case GREETING: page(INTRO_OPTIONS); break;
        case INTRO_OPTIONS:
            switch (componentId) {
            case OPTION_1: page(MESS); break;
            case OPTION_2: page(CAKE); break;
            case OPTION_3: page(UNHAPPY); break;
            case OPTION_4: page(HAT); break;
            default: end(); break;
            }
            break;
        case CAKE: page(MESS); break;
        // The two long flavour exchanges run line for line, then rejoin the {{Anchor|mess}} pair.
        case DAY_OFF: case DAY_OFF + 1: case DAY_OFF + 2: case DAY_OFF + 3: case DAY_OFF + 4: case DAY_OFF + 5:
            page(stage + 1); break;
        case DAY_OFF + 6: page(MESS); break;
        case HAT: case HAT + 1: case HAT + 2: case HAT + 3: page(stage + 1); break;
        case HAT + 4: page(MESS); break;
        case UNHAPPY: page(UNHAPPY_OPTIONS); break;
        case UNHAPPY_OPTIONS:
            if (componentId == OPTION_1) page(MESS);
            else if (componentId == OPTION_2) page(DAY_OFF);
            else end();
            break;
        case MESS: page(MESS_2); break;
        case MESS_2: page(ACCEPT_OPTIONS); break;
        case ACCEPT_OPTIONS:
            if (componentId == OPTION_1) page(ACCEPTED_PLAYER);
            else if (componentId == OPTION_2) { Native950CooksAssistant.recordRefusal(player); page(REFUSED_PLAYER); }
            else end();
            break;
        case REFUSED_PLAYER: page(REFUSED_COOK); break;
        case REFUSED_COOK: end(); break;
        case ACCEPTED_PLAYER:
            // The quest starts the moment the cook accepts the offer, never a moment earlier.
            if (!Native950QuestRegistry.start(player,Native950CooksAssistant.QUEST_KEY)) { end(); return; }
            page(ACCEPTED_COOK);
            break;
        case ACCEPTED_COOK:
            page(holdsEverything() ? COINCIDENCE_1 : WHERE_ASK);
            break;
        case WHERE_ASK: page(WHERE_OPTIONS); break;
        case WHERE_OPTIONS:
            switch (componentId) {
            case OPTION_1: whereAnswer = FLOUR_DIRECTIONS; page(WHERE_ANSWER); break;
            case OPTION_2: whereAnswer = MILK_DIRECTIONS; page(WHERE_ANSWER); break;
            case OPTION_3: whereAnswer = EGG_DIRECTIONS; page(WHERE_ANSWER); break;
            default: end(); break;
            }
            break;
        case WHERE_ANSWER:
            if (++whereLine < whereLines().length) page(WHERE_ANSWER);
            else page(WHERE_OPTIONS);
            break;
        case COINCIDENCE_1: page(COINCIDENCE_2); break;
        case COINCIDENCE_2: page(COINCIDENCE_3); break;
        case COINCIDENCE_3: page(COINCIDENCE_4); break;
        case COINCIDENCE_4: page(COINCIDENCE_HAND); break;
        case COINCIDENCE_HAND: page(FINISH_1); break;
        case PROGRESS_GREETING: advanceProgress(); break;
        case HANDOVER: advanceProgress(); break;
        case PROGRESS_NONE_PLAYER: page(PROGRESS_NONE_COOK); break;
        case PROGRESS_NONE_COOK: page(PROGRESS_LIST); break;
        case PROGRESS_SOME_COOK: page(PROGRESS_LIST); break;
        case PROGRESS_LIST: page(PROGRESS_OPTIONS); break;
        case PROGRESS_OPTIONS:
            if (componentId == OPTION_2) page(WHERE_OPTIONS);
            else end();
            break;
        case FINISH_1: page(FINISH_2); break;
        case FINISH_2: page(FINISH_3); break;
        case FINISH_3: page(FINISH_4); break;
        case FINISH_4: page(FINISH_5); break;
        case FINISH_5: page(FINISH_REWARD); break;
        case FINISH_REWARD: end(); break;
        case DONE_GREETING: page(DONE_OPTIONS); break;
        case DONE_OPTIONS:
            if (componentId == OPTION_1) page(DONE_RANGE);
            else end();
            break;
        case DONE_RANGE: end(); break;
        default: end(); break;
        }
    }

    @Override public void finish() { }

    // ------------------------------------------------------------------ pages

    private String whereAnswer = "";
    private int whereLine;
    private static final String FLOUR_DIRECTIONS = "flour";
    private static final String MILK_DIRECTIONS = "milk";
    private static final String EGG_DIRECTIONS = "eggs";

    private void page(int next) {
        stage = (byte) next;
        switch (next) {
        case GREETING:
            if (Native950CooksAssistant.refused(player))
                npc(NOT_TALKING_JUST_LISTENING_FACE, "Hey, it's you! Have you come back to help me?");
            else npc(SAD_FACE, "What am I to do?");
            break;
        case INTRO_OPTIONS:
            sendOptionsDialogue("Select an Option",
                    Native950CooksAssistant.refused(player) ? "Help you with what?" : "What's wrong?",
                    "Can you make me a cake?", "You don't look very happy.", "Nice hat!");
            break;
        case CAKE: npc(SAD_FACE, "*sniff* Don't talk to me about cakes."); break;
        case UNHAPPY:
            npc(SAD_FACE, "No, I'm not. The world is caving in around me. I'm overcome with dark feelings of impending doom.");
            break;
        case UNHAPPY_OPTIONS:
            sendOptionsDialogue("Select an Option", "What's wrong?", "I'd take the rest of the day off, if I were you.");
            break;
        // "I'd take the rest of the day off, if I were you." - seven lines, verbatim.
        case DAY_OFF: npc(SAD_FACE, "No, that's the worst thing I could do. I'd get in terrible trouble."); break;
        case DAY_OFF + 1: self(NOT_TALKING_JUST_LISTENING_FACE, "Well, maybe you need to take a holiday."); break;
        case DAY_OFF + 2:
            npc(SAD_FACE, "That would be nice, but the Duke doesn't allow holidays for core staff."); break;
        case DAY_OFF + 3:
            self(ASKING_FACE, "Hmm, why not run away to the sea and start a new life as a pirate?"); break;
        case DAY_OFF + 4:
            npc(SAD_FACE, "My wife gets seasick and I have an irrational fear of eyepatches.",
                    "I don't see it working."); break;
        case DAY_OFF + 5: self(SAD_FACE, "I'm afraid I've run out of ideas."); break;
        case DAY_OFF + 6: npc(SAD_FACE, "I know, I'm doomed."); break;
        // "Nice hat!" - five lines, verbatim.
        case HAT:
            npc(NOT_TALKING_JUST_LISTENING_FACE, "Er, thank you. It's a pretty ordinary cook's hat, really."); break;
        case HAT + 1:
            self(HAPPY_FACE, "Still, it suits you. The trousers are pretty special too."); break;
        case HAT + 2:
            npc(NOT_TALKING_JUST_LISTENING_FACE, "It's all standard-issue cook's uniform."); break;
        case HAT + 3:
            self(HAPPY_FACE, "The whole hat, apron and stripy trousers ensemble...it works.",
                    "It makes you look like a real cook."); break;
        case HAT + 4:
            npc(MILDLY_ANGRY_FACE, "I AM a real cook! I haven't got time to be chatting about culinary",
                    "fashion, I'm in desperate need of help!"); break;
        case MESS:
            npc(SAD_FACE, "Oh dear, oh dear, oh dear, I'm in a terrible, terrible mess! It's the Duke's",
                    "birthday today, and I should be making him a lovely, big birthday cake...");
            break;
        case MESS_2:
            npc(SAD_FACE, "...but I've forgotten to get the ingredients. I'll never get them in time now.",
                    "He'll sack me! Whatever will I do? I have four children and a goat to look after.",
                    "Would you help me? Please?");
            break;
        case ACCEPT_OPTIONS:
            // APPROXIMATED PRESENTATION: retail opens the Quest Overview here; the labels are its labels.
            sendOptionsDialogue("Cook's Assistant", "Accept Quest", "Not Right Now");
            break;
        case REFUSED_PLAYER: self(NOT_TALKING_JUST_LISTENING_FACE, "I can't right now. Maybe later."); break;
        case REFUSED_COOK:
            npc(MILDLY_ANGRY_FACE, "Fine. I always knew you adventurer types were callous beasts.",
                    "Go on your merry way!");
            break;
        case ACCEPTED_PLAYER: self(HAPPY_FACE, "I'm always happy to help a cook in distress."); break;
        case ACCEPTED_COOK:
            npc(HAPPY_FACE, "Oh, thank you, thank you. I need milk, an egg and flour.");
            break;
        case WHERE_ASK: self(ASKING_FACE, "Where can I find those, then?"); break;
        case WHERE_OPTIONS:
            whereLine = 0;
            sendOptionsDialogue("Select an Option", "Where do I find some flour?", "How about milk?",
                    "And eggs? Where are they found?", "Actually, I know where to find this stuff.");
            break;
        case WHERE_ANSWER: whereAnswer(); break;
        case COINCIDENCE_1: self(HAPPY_FACE, "I already have all those ingredients on me!"); break;
        case COINCIDENCE_2:
            npc(ASKING_FACE, "That's an odd coincidence... Were you planning on making a cake too?");
            break;
        case COINCIDENCE_3:
            self(NOT_TALKING_JUST_LISTENING_FACE, "Not exactly. I just had an odd feeling you might need these",
                    "ingredients. If I see a cook, I presume there's food of some kind! Lucky guess, I suppose.");
            break;
        case COINCIDENCE_4: npc(HAPPY_FACE, "Well, thank you! Hand them over, please."); break;
        case COINCIDENCE_HAND:
            // Atomic: the message is only shown if all three actually left the backpack.
            if (!handOverEverything()) { fallBackToProgress(); return; }
            sendDialogue("You hand the cook all of the ingredients.");
            break;
        case PROGRESS_GREETING: npc(ASKING_FACE, "How are you getting on with finding the ingredients?"); break;
        case PROGRESS_NONE_PLAYER: self(NOT_TALKING_JUST_LISTENING_FACE, "I haven't got any of them yet, I'm still looking."); break;
        case PROGRESS_NONE_COOK:
            npc(SAD_FACE, "Please get the ingredients quickly. I'm running out of time!",
                    "The Duke will throw me out onto the street!");
            break;
        case PROGRESS_SOME_COOK:
            npc(SAD_FACE, "Thanks for the ingredients you have got so far; please get the rest quickly.",
                    "I'm running out of time! The Duke will throw me out onto the street!");
            break;
        case PROGRESS_LIST: outstandingList(); break;
        case PROGRESS_OPTIONS:
            sendOptionsDialogue("Select an Option", "I'll get right on it.", "Where can I find the ingredients?");
            break;
        case FINISH_1: npc(HAPPY_FACE, "You've brought me everything I need! I am saved! Thank you!"); break;
        case FINISH_2: self(ASKING_FACE, "So, do I get to go to the Duke's party?"); break;
        case FINISH_3: npc(NOT_TALKING_JUST_LISTENING_FACE, "I'm afraid not. Only the big cheeses get to dine with the Duke."); break;
        case FINISH_4:
            self(NOT_TALKING_JUST_LISTENING_FACE, "Well, maybe one day, I'll be important enough to sit at the Duke's table.");
            break;
        case FINISH_5: npc(NOT_TALKING_JUST_LISTENING_FACE, "Maybe, but I won't be holding my breath."); break;
        case FINISH_REWARD: reward(); break;
        case DONE_GREETING:
            npc(HAPPY_FACE, "Hello again! That cake went down a treat.");
            break;
        case DONE_OPTIONS:
            sendOptionsDialogue("Select an Option", "Can I use your range?", "Nothing, thanks.");
            break;
        case DONE_RANGE: manual(); break;
        default: end(); break;
        }
    }

    // ------------------------------------------------------------------ helpers

    private boolean alive() { return Native950CooksAssistant.near(player, cook); }

    private void npc(int expression, String... text) {
        sendNPCDialogue(Native950CooksAssistant.COOK_NPC, expression, text);
    }

    private void self(int expression, String... text) { sendPlayerDialogue(expression, text); }

    private boolean holdsEverything() {
        return player.getInventory().containsItem(Native950CooksAssistant.MILK, 1)
                && player.getInventory().containsItem(Native950CooksAssistant.FLOUR, 1)
                && player.getInventory().containsItem(Native950CooksAssistant.EGG, 1);
    }

    /** Hands over all three at once for the easter-egg branch; all or nothing. */
    private boolean handOverEverything() {
        if (!holdsEverything()) return false;
        return Native950CooksAssistant.handOver(player, Native950CooksAssistant.MILK, Native950CooksAssistant.FLAG_MILK)
                && Native950CooksAssistant.handOver(player, Native950CooksAssistant.FLOUR, Native950CooksAssistant.FLAG_FLOUR)
                && Native950CooksAssistant.handOver(player, Native950CooksAssistant.EGG, Native950CooksAssistant.FLAG_EGG);
    }

    private void whereAnswer() {
        npc(NOT_TALKING_JUST_LISTENING_FACE, whereLines()[whereLine]);
    }

    /** Keep each transcript speaker turn as its own Continue page. */
    private String[] whereLines() {
        if (FLOUR_DIRECTIONS.equals(whereAnswer))
            return new String[]{
                    "There is a Mill fairly close, go North and the West. Mill Lane Mill is just off the road to Draynor. I usually get my flour from there.",
                    "Talk to Milli, she'll help, she's a lovely girl and a fine Miller. Make sure you take a pot with you for the flour though, there should be one on the table in here."};
        else if (MILK_DIRECTIONS.equals(whereAnswer))
            return new String[]{
                    "There is a cattle field on the other side of the river, just across the road from the Groats' Farm.",
                    "Talk to Gillie Groats, she looks after the Dairy cows - she'll tell you everything you need to know about milking cows!",
                    "You'll need an empty bucket for the milk itself. The general store just north of the castle will sell you one for a couple of coins."};
        else
            return new String[]{
                    "I normally get my eggs from the Groats' farm, on the other side of the river.",
                    "But any chicken should lay eggs."};
    }

    /** The transcript's "You still need to get:" box, listing only what the cook is still missing. */
    private void outstandingList() {
        List<String> waiting = Native950CooksAssistant.outstanding(player);
        if (waiting.isEmpty()) { page(FINISH_1); return; }
        String[] lines = new String[waiting.size() + 1];
        lines[0] = "You still need to get:";
        for (int i = 0; i < waiting.size(); i++) lines[i + 1] = waiting.get(i);
        sendDialogue(lines);
    }

    /**
     * The in-progress branch. One ingredient is handed over per Continue, in the transcript's order
     * (milk, flour, egg); when there is nothing left to hand over the conversation moves on to the
     * completion sequence or to the "still need to get" list.
     */
    private void advanceProgress() {
        int[] next = Native950CooksAssistant.nextHandover(player);
        if (next != null) {
            if (!Native950CooksAssistant.handOver(player, next[0], next[1])) { fallBackToProgress(); return; }
            stage = (byte) HANDOVER;
            sendDialogue(giveText(next[1]));
            return;
        }
        if (Native950CooksAssistant.readyToFinish(player)) { page(FINISH_1); return; }
        if (Native950CooksAssistant.delivered(player) != 0) { page(PROGRESS_SOME_COOK); return; }
        page(PROGRESS_NONE_PLAYER);
    }

    private void fallBackToProgress() {
        if (Native950CooksAssistant.readyToFinish(player)) { page(FINISH_1); return; }
        if (Native950CooksAssistant.delivered(player) != 0) { page(PROGRESS_SOME_COOK); return; }
        page(PROGRESS_NONE_PLAYER);
    }

    private static String giveText(int flag) {
        if (flag == Native950CooksAssistant.FLAG_MILK) return "You give the milk to the cook.";
        if (flag == Native950CooksAssistant.FLAG_FLOUR) return "You give the flour to the cook.";
        return "You give the egg to the cook.";
    }

    /**
     * Completion. The wiki's transcript makes the reward, and therefore the completion itself,
     * conditional on backpack space: without it the cook says so and the quest stays in progress with
     * every ingredient already delivered, so the player frees a slot and speaks to him again.
     */
    private void reward() {
        if (!Native950CooksAssistant.canReceiveRewards(player)) {
            stage = (byte) FINISH_REWARD;
            npc(SAD_FACE, "Ah, I have some rewards for you, but your inventory seems to be full.");
            return;
        }
        if (!Native950CooksAssistant.finish(player)) { fallBackToProgress(); return; }
        end();
        // r6: the shared pipeline publishes varp 2492 and the quest points, opens the screen, plays the jingle and prints the chat line.
        Native950QuestRegistry.complete(player, Native950CooksAssistant.QUEST_KEY);
        player.sendMessage("You may now use the cook's Cook-o-matic 25 range in Lumbridge Castle.");
    }

    /** APPROXIMATED WORDING: [[Cook (Lumbridge)]] documents the manual, not the sentences around it. */
    private void manual() {
        stage = (byte) DONE_RANGE;
        if (player.getInventory().containsItem(Native950CooksAssistant.MANUAL, 1)) {
            npc(NOT_TALKING_JUST_LISTENING_FACE, "You already have the manual. Use the Cook-o-matic 25 in this",
                    "kitchen; it burns far less than an ordinary range.");
            return;
        }
        if (!Native950Skilling.giveItem(player, Native950CooksAssistant.MANUAL, 1)) {
            npc(NOT_TALKING_JUST_LISTENING_FACE, "Make some room in your pack and I'll fetch you the manual.");
            return;
        }
        npc(HAPPY_FACE, "Of course - you earned it. Here is the manual; it lists everything the",
                "Cook-o-matic 25 handles better than an ordinary range.");
    }
}
