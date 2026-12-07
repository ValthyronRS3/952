package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.List;

import static com.rs.game.player.client.Native950QImpCatcher.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Imp Catcher's conversations, from Transcript:Imp Catcher and Transcript:Message from Mizgog (RS3 wiki, read 23 Sep
 * 2026). Lines are the transcript's own; the wiki's {@code <br>} breaks are joined with a space (the chatbox wraps), and
 * bracketed gender variants ("[sir/miss]") are resolved from the player's appearance.
 *
 * <p>NARRATED / APPROXIMATED (see reports/quests100/imp-catcher.md): the transcript's "A vomiting sound plays." after
 * "Yes." is a message box (the wiki's sound_id Bucket names no vomit sound, so there is no verified id to play), and its
 * {{Tact|continue}} goes on to the same lines the "No." branch shows; the
 * {{Pop-up}} warnings are shown as a message box after the red chat line (as Gertrude's Cat does); Mizgog's hand-over
 * cutscene is the transcript's item boxes plus its description of the scene as a message box, and his desk then draws
 * the beads through varp 2669; the Quest Overview of the Accept step is the shared Accept Quest / Not Right Now menu.
 * Reading the note shows its text in message boxes (retail opens a scroll interface that is not verified here).
 */
final class Native950QImpCatcherDialogue {
    private Native950QImpCatcherDialogue() { }

    static String gendered(Player p, String male, String female) {
        return p.getAppearence() == null || p.getAppearence().isMale() ? male : female;
    }

    // ================================================================= Wizard Mizgog
    static void mizgog(Native950QImpCatcher q, Player p, NPC n) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> mizgogScript(q, p, n), () -> Native950QuestReach.nearNpc(p, n)));
    }
    private static List<Step> mizgogScript(Native950QImpCatcher q, Player p, NPC n) {
        final int z = n.getId();
        if (!q.valid(p)) return steps(say(z, "Your saved quest progress is not supported. It has been kept unchanged."));
        int s = q.stage(p);
        if (s == 0) {
            List<Step> accepted = steps(
                    box("Wizard Mizgog opens his mouth to elaborate, then glances nervously at the door and quickly closes it again."),
                    act(() -> note(q, p, n, true)));
            return steps(say(z, "My beads! Where are my beads?"),
                    menu("Choose an option:", labels("Can I help you?", "Goodbye."),
                            steps(say(z, "Wizard Grayzag next door decided that he didn't like me for some reason, so he enlisted an army of imps."),
                                    say(z, "The imps stole all sorts of things. Most of there were things I don't really care about like eggs, balls of wool, things like that..."),
                                    say(z, "But they stole my magic beads! There was a red one, a yellow one, a black one, and a white one."),
                                    say(z, "The imps have spread out all over the kingdom by now. Could you get my beads back for me?"),
                                    // APPROXIMATED: retail opens the Quest Overview for Accept Quest / Not Right Now.
                                    accept(p, KEY, "Imp Catcher", accepted, steps(END))),
                            steps(END)));
        }
        if (s >= COMPLETE) {
            if (Native950QuestRewards.owed(p, q))
                return steps(say(z, "What can I do for you, adventurer?"), act(() -> Native950QuestRewards.claim(p, q, REWARD, () -> Native950QuestReach.nearNpc(p, n))
                        // local wording (the owed path has no transcript: four beads always free the two slots the reward needs)
                        ? steps(item(AMULET, "Wizard Mizgog hands you an amulet of accuracy and a Magic XP lamp."))
                        : steps(END)));
            return steps(say(z, "What can I do for you, adventurer?"),
                    menu("Choose an option:", labels("Do you have any more amulets of accuracy?", "Goodbye."),
                            steps(act(() -> { shop(q, p, n); return steps(END); })),
                            steps(END)));
        }
        boolean all = q.allBeadsHeld(p);
        List<Step> notYet = steps(act(() -> note(q, p, n, false)), act(() -> fakes(p, z)));
        List<Step> allFour = steps(
                say(z, "Thank you! Give them here and I'll check that they really are my beads, before I give you your reward. You'll like it, it's an amulet of accuracy."),
                item(SANGUINE_BEAD, "You give the sanguine and choleric beads to Wizard Mizgog."),
                item(MELANCHOLIC_BEAD, "You give the melancholic and phlegmatic beads to Wizard Mizgog."),
                box("Mizgog places the four beads on their holder on his desk. The beads release sparkles into the air."),
                act(() -> { q.finish(p, n); return steps(END); }));
        return steps(say(z, "How are you doing finding my beads?"),
                menu("Choose an option:", labels(all ? "I've got all four beads." : "I don't yet have them all.", "Goodbye."), all ? allFour : notYet, steps(END)));
    }
    /** The secret note: handed over at the start, re-written when it is lost (and never owned twice). */
    private static List<Step> note(Native950QImpCatcher q, Player p, NPC n, boolean first) {
        if (!q.at(p, STARTED) || Native950QuestExchange.owns(p, MESSAGE)) return null;
        boolean given = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(MESSAGE)}, () -> q.word(p),
                () -> Native950QuestReach.nearNpc(p, n) && q.at(p, STARTED) && !Native950QuestExchange.owns(p, MESSAGE), () -> { });
        if (!given) return steps(box("Wizard Mizgog tries to write you a secret message, but you don't have room in your backpack to carry it. He stammers incoherently and crumples it up."));
        return steps(item(MESSAGE, first
                ? "Wizard Mizgog quietly scribbles a note and discreetly hands it to you. He presses a forefinger against his lips, then taps the side of his nose."
                : "Wizard Mizgog notices you've lost his note. He writes you a new one, while muttering under his breath.."));
    }
    /** Grayzag's ordinary beads (1470-1476) brought as Mizgog's: he knows the fakes at a glance. */
    private static List<Step> fakes(Player p, int z) {
        int carried = 0;
        for (int id : FAKE_BEADS) carried += p.getInventory().getAmountOf(id);
        if (carried == 0) return steps(say(z, "Come back when you have them all. I've lost a white bead, a red bead, a black bead, and a yellow bead."));
        return steps(me(carried == 1 ? "I found a bead. Is it yours?" : "I've brought " + Math.min(carried, 4) + " beads. Are they yours?"),
                box("Wizard Mizgog takes one look at the fake beads you've brought, and places a hand across his face. He sighs and slowly shakes his head from side to side."));
    }
    /** "Do you have any more amulets of accuracy?" opens Mizgog's Amulets of Accuracy (store 2108), bound to him like a Trade. */
    private static void shop(Native950QImpCatcher q, Player p, NPC n) {
        if (q.status(p) != 2 || !Native950QuestReach.nearNpc(p, n)) return;
        p.getDialogueManager().finishDialogue();
        if (!com.rs.utils.data.parsers.misc.ShopsDataParser.openShop(p, MIZGOG_SHOP) || Native950ShopUi.viewing(p) == null) {
            p.sendMessage("Wizard Mizgog's shop is not available right now.");
            return;
        }
        Native950ShopTransactions.bindMerchant(p, n);
        Native950FaceLock.lock(p, n);
    }

    // ================================================================= Wizard Grayzag
    /**
     * Transcript:Wizard Grayzag ("Before Imp Catcher", "After Imp Catcher") and Transcript:Imp Catcher ("Talking to Wizard
     * Grayzag after starting the quest"). "Is that your demon?" (quest=no in the quest transcript) plays Grayzag's own
     * your-demon node at every stage; its {{Tact|initial|init}} goes back to the menu the conversation opened with. After
     * the quest, "Well, yes, actually." goes back to the menu too (the quest transcript's {{Tact|previous}}).
     */
    static void grayzag(Native950QImpCatcher q, Player p, NPC n) {
        final int g = n.getId();
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> grayzagScript(q, p, g), () -> Native950QuestReach.nearNpc(p, n)));
    }
    private static List<Step> grayzagScript(Native950QImpCatcher q, Player p, int g) {
        if (!q.valid(p)) return null;
        int s = q.stage(p);
        if (s == 0) return steps(say(g, "Not now. I'm trying to concentrate on a very difficult spell!"), grayzagMenu(q, p, g, s));
        if (s == STARTED) return steps(say(g, "You're an imbecile! Do you really think you'll find four beads among the thousands of imps I control? Good luck. Ha!"),
                grayzagMenu(q, p, g, s));
        return steps(say(g, "So you got the old fool his beads. Think you're clever do you?"), grayzagMenu(q, p, g, s));
    }
    private static Step grayzagMenu(Native950QImpCatcher q, Player p, int g, int stage) {
        List<Step> demon = steps(
                say(g, "Did I summon it, do you mean? Certainly not, although I am the only wizard in this Tower with the expertise to guard and study it."),
                menu("Select an Option", labels("How did it get here, then?", "Oh, sorry."),
                        steps(say(g, "It's been here longer than anyone remembers. I daresay some foolish wizard summoned it while meddling with forces they did not fully understand."),
                                say(g, "Every time it's destroyed it reappears on the same spot, so we built a containment ward around it and left it there."),
                                act(() -> q.valid(p) && q.stage(p) == stage ? steps(grayzagMenu(q, p, g, stage)) : steps(END))),
                        steps(END)));
        if (stage == 0) return menu("Choose an option:", labels("Is that your demon?", "Oh, sorry."), demon, steps(END));
        if (stage == STARTED) return menu("Choose an option:", labels("Is that your demon?", "I'll find them."), demon, steps(END));
        // Transcript:Imp Catcher (Post-quest dialogue): "Well, yes, actually." ends in {{Tact|previous}}, back to this menu
        // (Transcript:Wizard Grayzag's After Imp Catcher branch carries no Tact at all; the quest transcript is the explicit one)
        return menu("Choose an option:", labels("Well, yes, actually.", "Is that your demon?", "Never mind."),
                steps(say(g, "You'd better watch your back: when you least expect it, I'll be there. You shouldn't go sticking your nose into other people's affairs, meddler."),
                        act(() -> q.valid(p) && q.stage(p) == stage ? steps(grayzagMenu(q, p, g, stage)) : steps(END))),
                demon, steps(END));
    }

    // ================================================================= the imps
    static void imp(Native950QImpCatcher q, Player p, NPC n, int imp) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> impScript(q, p, n, imp), () -> q.nearImp(p, imp)));
    }
    private static List<Step> impScript(Native950QImpCatcher q, Player p, NPC n, int imp) {
        if (!q.valid(p)) return steps(say(n.getId(), "Your saved quest progress is not supported. It has been kept unchanged."));
        int v = q.effective(p, imp);
        switch (imp) {
            case PHLEG: return phlegmatic(q, p, v);
            case CHOL: return choleric(q, p, v);
            case MELAN: return melancholic(q, p, v);
            default: return sanguine(q, p, v);
        }
    }

    /**
     * "The imp looks nauseous. Do you want to hear what's next?" - either answer brings the bead up (3 -> 4). The imp's
     * new form is a different NPC here (the cache's multi-NPC is two concrete children, drawn per viewer), and the router
     * closes a conversation whose NPC the player can no longer see, so the value moves on the conversation's last page.
     * "Yes." hears the vomit: the transcript's {{Qact|A vomiting sound plays.}} is NARRATED as a message box (no verified
     * sound id: the wiki's 3,347 sound_id rows name no vomit sound), then its {{Tact|continue}} goes on with the lines
     * "No." shows ({@code after}: "The imp vomits out the ... bead." and the imp's own words).
     */
    private static Step vomit(Native950QImpCatcher q, Player p, int imp, List<Step> after) {
        Step up = act(() -> { q.advance(p, imp, 3, 4); return steps(END); });
        return menu("The imp looks nauseous. Do you want to hear what's next?", labels("Yes.", "No."),
                join(steps(box("A vomiting sound plays.")), join(after, steps(up))),
                join(after, steps(up)));
    }

    private static List<Step> phlegmatic(Native950QImpCatcher q, Player p, int v) {
        final int i = PHLEGMATIC, h = HEALTHY;
        if (v == 1) return steps(
                say(i, "*sniff* Oh, you'd better not come close, mate. I've picked up a nasty *cough* cold."),
                say(i, "Hang about. I'm gonna sneeze!"),
                box("The imp sneezes loudly, spraying the surrounding area in a short sharp shower of mucus."),
                say(i, "*sniff* I swallowed the white pill Wizard Grayzag gave over, but I don't feel no *sniff* better. If anything, I feel worse."),
                say(i, "Ugh. Me nose is so *sniff* bunged up, I can barely *cough* breathe."),
                remedies(q, p));
        if (v == 2) {
            if (!Native950QuestExchange.ordinaryHeld(p, HOT_WATER, 1)) return steps(say(i, "Did you bring a bowl of hot water?"), me("No."),
                    say(i, "Oh, I'd get one meself, but I'm too knackered to move. I think I'll just curl up 'ere and go to sleep. If the swamp swallows me up, so be it."));
            return steps(me("Alright, hold your head over this bowl and inhale the steam. That should clear out your nasal passages."),
                    act(() -> {
                        int slot = Native950QuestExchange.findOrdinary(p, HOT_WATER);
                        if (slot < 0 || !Native950QuestExchange.exchangeSlot(p, slot, HOT_WATER, new Item[0], () -> q.word(p),
                                () -> q.nearImp(p, PHLEG) && q.stored(p, PHLEG) == 2, () -> q.advance(p, PHLEG, 2, 3))) return steps(END);
                        return steps(item(HOT_WATER, "The imp immerses his face in the steam until he feels better."),
                                say(i, "Wow! Cheers, mate. That's cleared my lurgy right up!"));
                    }),
                    act(() -> phlegmaticCured(q, p)));
        }
        if (v == 3) return phlegmaticCured(q, p);
        if (v == 4) return steps(say(h, "Oh, look. The white pill's in there too. It made me feel all queasy."));
        return steps(me("So what are you doing in this swamp?"),
                say(h, "Summoner's orders, boss. The wizard with the pointy beard and persecution complex told me to bring his white pill to this big glowy rock in the swamp."),
                say(h, "The pill started smelling like peppermint, and I was a bit peckish, so I stuck it in me gob. I guess it didn't agree with me, 'cause I came over all poorly."),
                say(h, "Feeling a lot better now, though. Ta, " + gendered(p, "guv", "girlie") + "! That steam worked a treat."));
    }
    private static List<Step> phlegmaticCured(Native950QImpCatcher q, Player p) {
        if (q.stored(p, PHLEG) != 3) return null;
        return steps(say(PHLEGMATIC, "Oh, hang about. I've got a reward for you."),
                vomit(q, p, PHLEG, steps(box("The imp vomits out the phlegmatic bead."), say(HEALTHY, "Better out than in."))));
    }
    /** The phlegmatic imp's remedies: soup and honey go back to the menu; the bowl of hot water is the answer. */
    private static Step remedies(Native950QImpCatcher q, Player p) {
        final int i = PHLEGMATIC;
        return menu("Select an Option", labels("What you need is some chicken soup.", "Honey's really good for a cold.", "Have you tried a bowl of hot water?"),
                steps(say(i, "Ugh, thanks but no thanks, mate. I'm a vegetarian."), act(() -> steps(remedies(q, p)))),
                steps(say(i, "I think I'm allergic to honey. It makes me break out in hives."), act(() -> steps(remedies(q, p)))),
                steps(act(() -> q.advance(p, PHLEG, 0, 2) ? null : steps(END)),
                        say(i, "Eh? I'd rather have a nice cup of tea."),
                        me("You don't drink it. You heat a bowl of water and inhale the steam. That'll clean up your phlegm."),
                        me("Now, where can I find a bowl of hot water?")));
    }

    private static List<Step> choleric(Native950QImpCatcher q, Player p, int v) {
        final int c = CHOLERIC, calm = Native950QImpCatcher.CALM;
        if (v == 1) return steps(
                say(c, "What are you looking at, sunshine?"),
                me("Nothing. I just came to ask about--"),
                say(c, "Oh, I'm 'nothing', am I? Just a pint-size demon with a pointy sword. No threat to anyone, eh?"),
                me("What pointy sword? You're not carrying a--"),
                act(() -> { p.getDialogueManager().finishDialogue(); q.startFight(p); return steps(END); }));
        if (v == 3) return steps(
                say(c, "I yield! Please, " + gendered(p, "sir", "miss") + ", no more!"),
                say(c, "I'm so sorry. I dunno what came over me. I ain't usually a violent sort."),
                say(c, "It must've been something I ate. I... Uhoh, here it comes."),
                vomit(q, p, CHOL, steps(box("The imp vomits out the choleric bead."),
                        say(calm, "That scuffle got it outta me system. Sorry about the mess."),
                        me("I'm going to need a long hot bath after I finish this quest."))));
        if (v == 4) return steps(say(calm, "I'd rather not go near that yellow bead again. It made me all bad-tempered. You can have it."));
        if (v != 5) return null;
        return steps(me("So, what's the story behind the choleric bead?"),
                say(calm, "The summoner had me steal it. Wizard Grayzag, I mean. The one what traffics with demons."),
                me("That seems a little hypocritical, coming from an imp."),
                say(calm, "There's demons, and then there's DEMONS, guv. Azacorax has a scheme, and these beads are the key."),
                say(calm, "At first, the bead seemed harmless. I brought it to the fire altar, like the wizard said."),
                say(calm, "The yellow bead glowed warm in me hands, like it was powering up. Me nostrils filled with a sweet sharp smell, like pineapple."),
                say(calm, "I was supposed to bring it back when I was done, but... I swallowed the bead. I couldn't help it. It tempted me with its sugary aroma."),
                say(calm, "I instantly regretted it. The bead irritated me throat and burned in me belly."),
                say(calm, "The yellow bead made me quick-tempered and cantankerous, but I feel much better now. Thanks for saving me."));
    }

    private static List<Step> melancholic(Native950QImpCatcher q, Player p, int v) {
        final int m = MELANCHOLIC, h = Native950QImpCatcher.HAPPY;
        if (v == 1) {
            List<Step> third = steps(menu("Select an Option", labels("Take your time. No one is rushing you to feel better.", "You're just looking for attention.",
                            "The only one you're hurting is yourself.", "Goodbye."),
                    steps(act(() -> q.advance(p, MELAN, 0, 3) ? melancholicCured(q, p) : steps(END))),
                    steps(say(m, "I don't mean to cause no fuss. I know you have better things to do with your time. I can't seem to get over feeling miserable. I feel so helpless.")),
                    steps(say(m, "I deserve to be hurt. I messed up Wizard Grayzag's spell, and I dunno how to fix things. I'm unimportant and worthless.")),
                    steps(END)));
            List<Step> second = steps(menu("Select an Option", labels("Why did Grayzag give you the bead?", "Some days you'll have setbacks. Tomorrow is a new day.",
                            "I guess you're that kind of idiot.", "Goodbye."),
                    steps(say(m, "I suppose he thought I'd take good care of it. Oh, what's the use? It's all pointless.")),
                    join(steps(say(m, "You're right. It can only get better from here. Unless I screw up again tomorrow.")), third),
                    steps(say(m, "You're right. I deserve to be trapped here forever. I'm such a failure.")),
                    steps(END)));
            return steps(
                    say(m, "I've made a terrible mistake. I wish I'd never come here. Oh, woe is me."),
                    me("What's making you so miserable?"),
                    say(m, "I wanted to do a good job for Wizard Grayzag, but I've only made a mess of things. He's gonna be so disappointed with me."),
                    menu("Select an Option", labels("Why do you care what Grayzag thinks?", "Stop feeling sorry for yourself.", "Why would he be disappointed?", "Goodbye."),
                            steps(say(m, "He summoned me. By the terms of our contract, I gotta perform his task to be dismissed. Now I may never get home to me family. Oh, how I miss 'em.")),
                            steps(say(m, "I can't help it. I just feel so guilty! Oh, you wouldn't understand.")),
                            join(steps(say(m, "He gave me a bead to look after, and I've only gone and eaten it! What kind of an idiot would do that?")), second),
                            steps(END)));
        }
        if (v == 3) return melancholicCured(q, p);
        if (v == 4) return steps(say(h, "I'm not touching that bead again. It's covered in sick, and it made me feel so trapped in me own thoughts. I don't wanna feel that broody again."));
        return steps(say(h, "Ta for lifting me spirits. You were there when I needed help the most."),
                me("So what made you so pensive?"),
                say(h, "Wizard Grayzag ordered me to steal some beads from a kindly old wizard. I felt awful about it, but I had to obey his orders. That's the power the summoning ritual has over us imps."),
                say(h, "Azacorax taught him how to summon us, and demons don't share powers unless it's in our own interest."),
                say(h, "I think the demon of the Wizard's Tower is influencing Wizard Grayzag, tempting his guardian with power."),
                me("Why to turn him against the other wizards?"),
                say(h, "I dunno. But these beads seem to be key to Azacorax's plan. They're safer in your hands."));
    }
    private static List<Step> melancholicCured(Native950QImpCatcher q, Player p) {
        final int m = MELANCHOLIC;
        return steps(say(m, "Thank you. I appreciate your help. This feeling won't last forever. I just have to do the best I can, one day at a time."),
                box("A gurgling erupts from the imp's belly."),
                say(m, "Oops! 'Scuse me."),
                say(m, "I think something I ate disagrees with me. Uhoh, incoming!"),
                vomit(q, p, MELAN, steps(box("The imp vomits out the melancholic bead."), say(Native950QImpCatcher.HAPPY, "Wow! I'm glad I got that out. I feel so much better."))));
    }

    private static List<Step> sanguine(Native950QImpCatcher q, Player p, int v) {
        final int s = SANGUINE, r = RELAXED;
        if (v == 1) return steps(
                say(s, "Gotta-guard-the-bead-gotta-guard-the-bead-gotta-guard-the-beat-gotta-guard-the..."),
                say(s, "Oh! 'Ello! Don't-mind-me-I-ain't-done-nuffin'-dodgy."),
                me("Hello, you excitable little imp. What was that you said about a bead?"),
                say(s, "Er! Dat-weren't-me! I-ain't-got-no-bead-not-me-no-sir!"),
                box("The imp lets out a loud belch. The air smells like iron, and his lips are stained with blood."),
                say(s, "Go-on. You-can-search-me-if-you-like. You-won't-find-a-thing-I-tell-ya!"),
                me("Why are you talking so fast? I can barely understand you."),
                say(s, "I-dunno-guv! I'm-just-fulla-ruddy-energy-I-am! Me-heart's-pounding-like-a-drum!"),
                me("I think I know how to fix this. How about I help you work off that excess energy?"),
                say(s, "What, you-mean... EXERCISE?"),
                say(s, "I've-heard-'bout-EXERCISM. It-don't-go-well-for-us-demons."),
                me("No, no. I want to exercise you. Not exorcise you."),
                me("I challenge you to race around the air altar. That should tire you out."),
                act(() -> q.advance(p, SANG, 0, 2) ? null : steps(END)),
                say(s, "I-accept! Last-one-there-is-an-extra-large-egg!"),
                act(() -> race(q, p)));
        if (v == 2) return steps(me("I challenge you to race around the air altar. That should tire you out."), act(() -> race(q, p)));
        if (v == 3) return steps(
                say(s, "You've done... worn me out. *pant* Great...race...*gap*mate."),
                say(s, "Phwoar. I feel a bit... woozy... Hang on a sec."),
                vomit(q, p, SANG, steps(box("The imp vomits out the sanguine bead."), say(r, "Ah, that's better."))));
        if (v == 4) return steps(say(r, "Ooh, mate. You're standing in puke."), me("Oh, really? I hadn't noticed."),
                say(r, "Looks like the bead's floating in me breakfast. You can have it, mate. I want nuffin' more to do with it."));
        return steps(me("So, how did you wind up with the sanguine bead?"),
                say(r, "Well, Wizard Grayzigzag summoned me to your plane and sent us on an errand."),
                say(r, "The binding ritual he got from the Wizards' Tower demon compels us to obey, y'see. I didn't have no choice."),
                say(r, "Graybeard had us steal some coloured beads from another wizard."),
                say(r, "Seems kinda petty, if you ask me. But nobody asked me."),
                say(r, "Anyways, I brought the bead to the air altar, like old Graybore said, and it started thrumming with energy."),
                say(r, "The bead, that is, not the altar."),
                me("So why did you eat it?"),
                say(r, "The altar?"),
                me("The bead."),
                say(r, "It's a bit embarrassing, to tell you the truth, " + gendered(p, "guv", "miss") + ". I'd rather not say."),
                me("Fine. Maybe one of the other imps will be more forthcoming."));
    }
    private static List<Step> race(Native950QImpCatcher q, Player p) {
        if (q.stored(p, SANG) != 2) return steps(END);
        p.getDialogueManager().finishDialogue();
        // NARRATED: "Screen fades out and in, to an instanced version of the area." - the player is moved into the instance.
        if (!Native950QImpCatcherRace.start(q, p)) p.sendMessage("The imp is too busy to race right now. Try again in a moment.");
        return steps(END);
    }

    // ================================================================= beads, note, warnings
    static void beadTaken(Native950QImpCatcher q, Player p, int imp) {
        String[] text = {"You retrieve the phlegmatic bead and reluctantly clean up the sickly imp vomit.",
                "You retrieve the choleric bead and, grumbling under your breath, clean up the imp vomit.",
                "You retrieve the melancholic bead and miserably wipe up the disgusting imp vomit.",
                "You retrieve the sanguine bead and quickly clean up the imp vomit. It's squishy and smells strongly of blood. (The bead, that is. Not the vomit.)"};
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(item(BEADS[imp], text[imp])), () -> true));
    }
    static void readNote(Player p) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                box("Red - sanguine - air (SW Varrock)<br>Yellow - choleric - fire (NE Al Kharid)<br>Black - melancholic - earth (NE Varrock)<br>White - phlegmatic - water (SW Lumbridge)"),
                box("Seek out my beads at the four elemental altars. They are the source of their power.<br>Do not be deceived by the fake beads carried by Grayzag's imps.")),
                () -> Native950QuestExchange.owns(p, MESSAGE)));
    }
    /** The transcript's red {{RSFont}} line plus its {{Pop-up}} warning (the pop-up is shown as a message box). */
    static void warn(Player p, String text) {
        p.sendMessage("<col=eb2f2f>" + text + "</col>");
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(box(text)), () -> true));
    }
}
