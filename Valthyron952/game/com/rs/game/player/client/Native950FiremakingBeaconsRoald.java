package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * SKILLS15 coordinator (the firemaking agent's request): King Roald III hands out the All Fired Up beacon rewards.
 *
 * <p>"Ask about the beacons." is one entry of King Roald's shared Talk-to chooser, beside the quest topics and his
 * ordinary conversation, exactly where <a href="https://runescape.wiki/w/Transcript:King_Roald">Transcript:King Roald</a>
 * "After All Fired Up" lists it (read 5 Oct 2026). The entry is a {@link Native950QuestLegacyModules.Adapter} keyed on
 * All Fired Up's catalogue entry (142, {@link Native950QuestModuleTable}) and indexed on NPC 648 only: it is not a
 * registered quest (All Fired Up is not native - the beacon network is ungated, so the post-quest menu is what every
 * player gets) and it claims nothing but the king's Talk-to.
 *
 * <p>The conversation is the transcript's "Beacon dialogue" line for line; the hand-out is
 * {@link Native950FiremakingBeacons#claim} (ring of fire at 6 beacons / 62 Firemaking, flame gloves 10 / 79, inferno adze
 * 14 / 92; a lost item is reclaimable). APPROX (transcript missing): the first-time flame gloves and inferno adze lines
 * are modelled on the ring's; the receipt item box ({@code {{tact|receives=...}}}) has no transcribed text; a reward the
 * backpack and bank cannot take is announced in one message box.
 */
final class Native950FiremakingBeaconsRoald {
    static final int KING_ROALD = 648, ALL_FIRED_UP = 142;
    static final String TOPIC = "Ask about the beacons.";
    static final int RING = 13659, GLOVES = 13660, ADZE = 13661;
    static final int[] REWARDS = {RING, GLOVES, ADZE};
    static final String[] NAMES = {"ring of fire", "flame gloves", "inferno adze"};

    private Native950FiremakingBeaconsRoald() { }

    /** The chooser entry: a catalogue-keyed adapter, so the chooser keeps King Roald's ordinary conversation beside it. */
    static Native950QuestLegacyModules.Adapter adapter() {
        Native950QuestRegistry.Native950Quest quest = new Native950QuestRegistry.Native950Quest() {
            @Override public int key() { return ALL_FIRED_UP; }
            @Override public int status(Player p) { return 2; } // the network is ungated (the quest is not native): the post-quest menu
            @Override public boolean start(Player p) { return false; }
            @Override public void publish(Player p) { }
        };
        return new Native950QuestLegacyModules.Adapter(quest, TOPIC).npcIds(KING_ROALD)
                .npcs(Native950FiremakingBeaconsRoald::claims, Native950FiremakingBeaconsRoald::talk);
    }
    /** Talk-to on King Roald III, once the beacon multilocs are verified (cheap: the verification is cached). */
    static boolean claims(NPC n, int option) { return n != null && n.getId() == KING_ROALD && option == 1 && Native950FiremakingBeacons.verified(); }
    static void talk(Player p, NPC n, int option) {
        Native950FaceLock.lock(p, n);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> opening(p, n), () -> Native950Transcripts.near(p, n)));
    }

    // ---- Transcript:King Roald, "Beacon dialogue" -----------------------------------------------------------------

    static List<Step> opening(Player p, NPC n) {
        return steps(me("I was wondering if you could tell me more about the beacons."),
                say(KING_ROALD, "Of course. What would you like to know?"),
                act(() -> menu(p, n)));
    }

    /** The "Select an Option" menu, rebuilt on every {@code {{Tact|previous}}} so it reads the reward state at that moment. */
    @SuppressWarnings("unchecked")
    static List<Step> menu(Player p, NPC n) {
        List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
        boolean claimable = claimable(p);
        if (claimable) { labels.add("I'm here to claim my reward."); branches.add(claim(p, n)); }
        labels.add("What else needs to be done to test the beacon network?"); branches.add(testing(p, n));
        if (!claimable) { labels.add("Tell me about rewards."); branches.add(rewards(p, n)); }
        labels.add("I'd like a few more details, please."); branches.add(details(p, n));
        labels.add("I don't have anything more to talk about, actually."); branches.add(begone());
        return steps(Native950QuestScript.menu("Select an Option", labels.toArray(new String[0]), branches.toArray(new List[0])));
    }

    /** "If the player has rewards to claim": a reward due now, or one earned before that the player no longer owns. */
    static boolean claimable(Player p) {
        int want = earnedNow(p) | Native950FiremakingBeacons.state(p).earned;
        for (int r = 0; r < REWARDS.length; r++) if ((want & (1 << r)) != 0 && !Native950FiremakingBeacons.owns(p, REWARDS[r])) return true;
        return false;
    }
    private static int earnedNow(Player p) {
        int due = 0;
        for (int id : Native950FiremakingBeacons.rewardsDue(p)) due |= bit(id);
        return due;
    }
    private static int bit(int id) { for (int r = 0; r < REWARDS.length; r++) if (REWARDS[r] == id) return 1 << r; return 0; }
    private static int index(int id) { for (int r = 0; r < REWARDS.length; r++) if (REWARDS[r] == id) return r; return -1; }

    static List<Step> claim(Player p, NPC n) {
        return steps(me("I'm here to claim my reward!"), act(() -> {
            int earnedBefore = Native950FiremakingBeacons.state(p).earned;
            int[] given = Native950FiremakingBeacons.claim(p);
            List<Step> out = new ArrayList<>();
            for (int id : given) {
                boolean lost = (earnedBefore & bit(id)) != 0;
                out.add(say(KING_ROALD, line(id, lost)));
                out.add(me("Thank you very much!"));
                out.add(item(id, "King Roald hands you " + article(NAMES[index(id)]) + ".")); // APPROX: {{tact|receives=...}} has no transcribed text
            }
            if (given.length == 0) out.add(box("You need space in your backpack or bank before King Roald can hand over your reward.")); // APPROX (wiki silent)
            out.add(say(KING_ROALD, "Thank you again, " + p.getDisplayName() + ". Misthalin is truly in your debt."));
            out.add(say(KING_ROALD, "Is there anything else you'd like to ask me?"));
            out.add(act(() -> menu(p, n)));
            return out;
        }));
    }
    private static String article(String name) { return ("aeiou".indexOf(name.charAt(0)) >= 0 ? "an " : "a ") + name; }
    /** The king's hand-over line: first time or lost. */
    static String line(int id, boolean lost) {
        switch (id) {
            case RING: return lost ? "Lost the Ring of Fire have you? Luckily I seem to have a spare."
                    : "For keeping six beacons alight simultaneously, I present you with the Ring of Fire.";
            case GLOVES: return lost ? "Hmm, you seem to have misplaced your Flame Gloves, good thing we have more!"
                    : "For keeping ten beacons alight simultaneously, I present you with the Flame Gloves."; // APPROX (transcript missing)
            default: return lost ? "This recently turned up in the lost and found, your Inferno Adze."
                    : "For keeping all fourteen beacons alight simultaneously, I present you with the Inferno Adze."; // APPROX (transcript missing)
        }
    }

    static List<Step> testing(Player p, NPC n) {
        String name = p.getDisplayName();
        return steps(me("What else needs to be done to test the beacon network?"),
                say(KING_ROALD, "What *doesn't* need to be done is more like it! We need to make sure the entire beacon network is as robust as possible."),
                say(KING_ROALD, "I'd be extremely grateful if you'd help us by trying to keep as many beacons alight simultaneously as you possibly can."),
                me("How does that help?"),
                say(KING_ROALD, "Well, obviously, it helps us verify that all the beacons are in good working order, of course."),
                say(KING_ROALD, "The more testing, the better, " + name + ". I have generous rewards for you if you manage to keep six, ten and all fourteen beacons alight simultaneously."),
                say(KING_ROALD, "However, I'd be positively delighted if you continued on testing them day and night, over and over, relentlessly and without ceasing!"),
                me("I see this means a great deal to you."),
                say(KING_ROALD, "Oh, it does. The safety of one's kingdom is of paramount importance, you know."),
                say(KING_ROALD, "Do you have any other questions for me, " + name + "?"),
                act(() -> menu(p, n)));
    }

    /** "If there aren't any rewards to claim": the reward tour, each item by whether it was ever granted (the saved earned bits). */
    static List<Step> rewards(Player p, NPC n) {
        int earned = Native950FiremakingBeacons.state(p).earned;
        return steps(me("Talk to me about rewards."),
                say(KING_ROALD, "Ahem, well. It's all well and good having a network of beacons, but it's important to make sure it works properly...and remains working. Thus, I'm willing to offer various rewards if you are willing to help me out. There are rewards available for keeping six, ten and all fourteen beacons alight simultaneously."),
                say(KING_ROALD, (earned & 1) != 0 ? "I've granted you the Ring of Fire for keeping six beacons alight."
                        : "For keeping six beacons alight, I'm prepared to grant you a ring that will aid you in Firemaking."),
                say(KING_ROALD, (earned & 2) != 0 ? "You've already claimed the Flame Gloves for keeping ten beacons alight."
                        : "For keeping ten beacons alight, I will grant you a pair of gloves that will work in combination with the ring."),
                say(KING_ROALD, (earned & 4) != 0 ? "For keeping all fourteen beacons alight simultaneously, you've been granted the Inferno Adze. Is there anything else?"
                        : "For keeping all fourteen beacons alight, well, I have the magnificent Inferno Adze - a fire-enchanting tool for both Woodcutting and Mining - that I'm prepared to part with. I think you'll find it of great use."),
                act(() -> menu(p, n)));
    }

    /** "I'd like a few more details, please.": the sub-menu; each answer returns to it ({@code {{Tact|previous}}}). */
    static List<Step> details(Player p, NPC n) {
        return steps(me("I'd like a few more details, please."), act(() -> detailsMenu(p, n)));
    }
    @SuppressWarnings("unchecked")
    static List<Step> detailsMenu(Player p, NPC n) {
        return steps(Native950QuestScript.menu("Select an Option",
                labels("Why have you created all these beacons?", "How will these beacons work in an emergency?", "Who are these fire tenders?",
                        "I don't have anything more to talk about, actually."),
                steps(me("Why have you created all these beacons?"),
                        say(KING_ROALD, "You've already had a glimpse of the dangers we face from Morytania. Further dangers threaten from the Wilderness in the north."),
                        say(KING_ROALD, "Because of these mounting threats, the southern kingdoms have banded together to take action."),
                        say(KING_ROALD, "We have constructed a network of beacons that stretch all the way from the source of the River Salve to the northwestern-most edge of the Wilderness."),
                        say(KING_ROALD, "Should there be any threat from these uncivilised lands, we'll be able to spread the word as fast as the light of the flames can travel."),
                        act(() -> detailsMenu(p, n))),
                steps(me("How will these beacons work in an emergency?"),
                        say(KING_ROALD, "Simple. I've equipped each fire tender with a stockpile of gnomish firelighters. In the case of a real emergency, the beacons will burn with coloured flame."),
                        me("I see. I don't suppose you have any extra firelighters lying around that you want to get rid of, do you?"),
                        say(KING_ROALD, "Don't bother me with idle chatter. Is there anything else?"),
                        act(() -> detailsMenu(p, n))),
                steps(me("Who are these fire tenders?"),
                        say(KING_ROALD, "These are special recruits from all around the civilised world. They've been carefully selected for their sharp eyes and long-distance vision."),
                        say(KING_ROALD, "Not to mention their dedication and reliability. We couldn't entrust such an important job to just anyone, you know!"),
                        act(() -> detailsMenu(p, n))),
                begone()));
    }

    static List<Step> begone() {
        return steps(me("I don't have anything more to talk about, actually."), say(KING_ROALD, "Then begone; I am a busy man."), END);
    }
}
