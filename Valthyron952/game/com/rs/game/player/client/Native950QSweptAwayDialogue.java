package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QSweptAway.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Swept Away, from the RS3 wiki Transcript:Swept Away (30 Oct 2026). The quest-overview accept bar stands in for
 * "Sure, I can do that". "Ye blazes, man" follows the player's gender. Post-quest witch lines are not in that
 * transcript; they only gate and grant the broom's Magic experience.
 */
final class Native950QSweptAwayDialogue {
    private final Native950QSweptAway q;

    Native950QSweptAwayDialogue(Native950QSweptAway q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }
    private static String person(Player p) { return p.getAppearence() != null && !p.getAppearence().isMale() ? "woman" : "man"; }
    private static boolean told(Player p) { return Boolean.TRUE.equals(p.getTemporaryAttributtes().get("swept-aggie-told")); }

    // ================================================================= Maggie
    void maggie(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (q.stage(p) == 0) { start(p, () -> maggieStart(p), guard); return; }
        if (q.at(p, STIRRED)) { start(p, () -> maggieFinish(p), guard); return; }
        if (!Native950QuestExchange.owns(p, BROOM)) { start(p, () -> replaceBroom(p, MAGGIE), guard); return; }
        if (q.at(p, STARTED)) { start(p, () -> maggieProgress(p), guard); return; }
        if (q.at(p, ENCHANTED)) { start(p, () -> maggieStirAsk(p), guard); return; }
        if (q.at(p, STIRRED)) { start(p, () -> maggieFinish(p), guard); return; }
        start(p, () -> maggieDone(p), guard);
    }

    private List<Step> maggieStart(Player p) {
        return steps(say(MAGGIE, "Welcome, traveller! What can I do for you, this fine day, cha?"),
                menu("Choose an option:", labels(
                        "Oo, something smells rather ... interesting!",
                        "Your house appears to be on wheels.",
                        "So, about those oxen."),
                        steps(me("Oo, something smells rather ... interesting around here."),
                                say(MAGGIE, "Cha! That would be the cauldron, that would. I'm brewing up a mean batch of good stuff, don'tcha know."),
                                me("What's that then?"),
                                say(MAGGIE, "Oh, it'll be the most top-notch, bees-knees, sock-off-knockin' premium batcheroo you ever did see. But, such an extraordinary brew isn't easy to make, don'tchaknow. What it really needs is some sparkle - some pizzazz. Some of the old razzle-dazzle."),
                                me("Razzle-dazzle?"),
                                say(MAGGIE, "Classic, old-school enchantment, that's what I'm talking about, cha! Without a bit of witchly charm, this slop will be about as useful as an axe made out of toadstools. Only thing is, ol' Babe over there has the sniffles, so I'm not sure I'm going to be able to finish it off. I don't want to leave her alone in this condition."),
                                act(() -> pitch(p))),
                        steps(me("Your house appears to be on wheels."),
                                say(MAGGIE, "How observant you are, cha! Of course it's on wheels - how would I get around otherwise?"),
                                me("Get around?"),
                                say(MAGGIE, "Oh yes, I like to keep moving, don'tchaknow. There's nothing I hate more than being stuck in the same place for too long."),
                                act(() -> helpOrLeave(p))),
                        steps(me("So, about those oxen."),
                                say(MAGGIE, "Yes, poor ol' Babe, cha. I hope she gets over her sniffles soon. After all, I could hardly ask her to pull this ol' caravan in the condition she's in, cha!"),
                                act(() -> helpOrLeave(p)))),
                END);
    }

    private List<Step> helpOrLeave(Player p) {
        return steps(menu("Select an Option", labels("Is there any way I could help?", "Well, good luck with that."),
                steps(me("Is there any way I could help?"), act(() -> pitch(p))),
                steps(me("Well, good luck with that."), say(MAGGIE, "Thanks, cha."), END)));
    }

    private List<Step> pitch(Player p) {
        return steps(me("But aren't you a witch?"),
                say(MAGGIE, "That I am, cha! However, a brew this goods needs the help of at least three experienced witches, not including the cook."),
                say(MAGGIE, "Why yes, come to think of it, there is something you could do, cha. Really, the only thing left to finish off this old brewerooni is to give it a stir with an enchanted broomstick. Adds a bit of flavour and spark, don'tchaknow. So it happens, I have a broom right here!"),
                me("Well, what's the problem then?"),
                say(MAGGIE, "Well, the broom hasn't been properly enchanted, that's what. Good stuff like this will only come out when there are several witches involved. Hetty, Betty, and Aggie are the perfect ladies for the job. We've worked together before and, if you can get them to work their magic on this ol' broom of mine, we'll have a cauldron fill o' something quite spectacular when all is said and done. If I gave you my broom, could you take it to Hetty in Rimmington, Betty in Port Sarim, and Aggie in Draynor, and ask each of them to enchant it for me? In return, I'd be more than willing to share the good stuff all around!"),
                act(() -> offer(p)));
    }

    private List<Step> offer(Player p) {
        return steps(menu("Select an Option", labels("Sure, I can do that for you.", "What actually are you brewing?", "Sorry, I'm a bit short of time right now."),
                steps(me("Sure, I can do that for you."),
                        accept(p, KEY, "Swept Away",
                                steps(say(MAGGIE, "Excellent. Here's my broom then, cha. Hurry back once that's enchanted, won't you?"),
                                        perform(() -> q.giveBroom(p)), me("Of course."), END),
                                steps(me("Sorry, I'm a bit short of time right now."),
                                        say(MAGGIE, "Shame, cha. Well, you know where to find me if you change your mind."), END))),
                steps(me("What actually are you brewing?"),
                        say(MAGGIE, "Didn't I tell you? I'm only brewing the best of the best of the most spectacular of brewifications, cha!"),
                        me("But what does it do?"),
                        say(MAGGIE, "Do? Ye blazes, " + person(p) + "! There's not time in the day to describe the glory of the good stuff! So are you in or not? Can I count on you to get my broom enchanted so that we can finish this thing off?"),
                        act(() -> offer(p))),
                steps(me("Sorry, I'm a bit short of time right now."),
                        say(MAGGIE, "Shame, cha. Well, you know where to find me if you change your mind."), END)));
    }

    private List<Step> replaceBroom(Player p, int speaker) {
        return steps(me("I've lost Maggie's broom."),
                say(speaker, speaker == WENDY ? "Maggie asked me to watch the caravan. I can fetch you another broom." : "Lost it already, cha? Here, take another. Don't go sweeping the oxen with it."),
                perform(() -> q.giveBroom(p)), END);
    }

    private List<Step> maggieProgress(Player p) {
        int flags = q.questFlags(p);
        String need = (flags & AGGIE) == 0 && (flags & BETTY) == 0 && (flags & HETTY) == 0 ? "Hetty, Betty and Aggie"
                : progressNames(flags);
        return steps(say(MAGGIE, "How's that broom coming along, cha?"),
                me(need.isEmpty() ? "All three witches have enchanted it." : "I still need " + need + " to enchant it."),
                say(MAGGIE, need.isEmpty() ? "Then give it here and we'll stir! Oh, wait - have a word with me properly once you're sure." : "I'll be right here when all three have had a go, cha."),
                END);
    }

    private static String progressNames(int flags) {
        String out = "";
        if ((flags & HETTY) == 0) out = "Hetty";
        if ((flags & BETTY) == 0) out = out.isEmpty() ? "Betty" : out + " and Betty";
        if ((flags & AGGIE) == 0) out = out.isEmpty() ? "Aggie" : out + " and Aggie";
        return out;
    }

    private List<Step> maggieStirAsk(Player p) {
        return steps(me("I have good news for you."),
                say(MAGGIE, "Cha, and how! What's that crackle in the air and that smile on your face then?"),
                me("I've visited Betty in Port Sarim, Hetty in Rimmington, and Aggie in Draynor and they've all enchanted the broomstick for us."),
                say(MAGGIE, "Aye, you say? Brilliant! Oh, I can't tell you how grateful I am. You're in for a treat, you are - if you'd just do one more little thing for me."),
                me("What's that, then?"),
                say(MAGGIE, "To finish the good stuff off, we just need to give it a good ol' stir with that broomstick there. It'll come out all the better if you do it, since you're the one who had it enchanted. Could you stir the good stuff in that cauldron for me? Pretty please with sweeties on top?"),
                menu("Select an Option", labels("Of course I could.", "Well, I could, but I won't right now."),
                        steps(me("Of course I could."),
                                say(MAGGIE, "Brill! Just a quick stir or two with the broom should be all it needs."),
                                me("Sounds easy enough."), END),
                        steps(me("Well, I could, but I won't right now."),
                                say(MAGGIE, "Cha and nonsense! You're a strange one, you are."), END)),
                END);
    }

    private List<Step> maggieFinish(Player p) {
        return steps(say(MAGGIE, "Welcome, traveller! What can I do for you, this fine day, cha?"),
                menu("Select an Option", labels("I've stirred the cauldron for you.", "Your house appears to be on wheels.", "So, about those oxen."),
                        steps(me("I stirred the cauldron for you - that stuff has a kick to it."),
                                say(MAGGIE, "I should think so, cha! With all that added spice, that ought to be one spicy goulash. Would you like to try some?"),
                                me("Wait, what? Goulash? I thought you were brewing some amazingly magical witchly potion."),
                                say(MAGGIE, "Well, what witch doesn't love goulash, I ask you? What could be more witchly than a big ol' cauldron full of spicy yumminess?"),
                                me("But what about all that effort I went to enchant that broom?"),
                                say(MAGGIE, "Cha! Well, you don't think spicing something this good is easy, do you? Look, I'm so grateful for your help. Why don't you help yourself to 10 bowlfuls? Just dip a bowl in the cauldron and help yourself - but hang on to your hat. That stuff's magic, after all. Not to blow my own horn, but one bowl can improve almost any aspect of your life! Here's a bowl you can use. You can also keep my broom, if you'd like. Now that we've used it to infuse the brew with some good ol' spice, it's not much use to me. You can't do much but sweep with it at the moment, but there are other witches out there who would be happy to enchant it for you, if you're interested."),
                                perform(() -> q.finish(p)), END),
                        steps(me("Your house appears to be on wheels."),
                                say(MAGGIE, "How observant you are, cha! Of course it's on wheels - how would I get around otherwise?"), END),
                        steps(me("So, about those oxen."),
                                say(MAGGIE, "Yes, poor ol' Babe, cha. I hope she gets over her sniffles soon."), END)),
                END);
    }

    private List<Step> maggieDone(Player p) {
        if (Native950QuestRewards.owed(p, q)) {
            return steps(me("I didn't have room for the bowl."),
                    say(MAGGIE, "I've been holding it for you, cha. Make a space and I'll hand it over."),
                    perform(() -> Native950QuestRewards.claim(p, q, REWARD, () -> Native950QuestReach.ready(p) && q.stage(p) >= COMPLETE)),
                    END);
        }
        return steps(say(MAGGIE, "Help yourself to the cauldron, cha. Ten bowls, and then the good stuff is gone. The broom is yours - other witches may still enchant it."),
                END);
    }

    void wendy(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (q.stage(p) >= STARTED && !Native950QuestExchange.owns(p, BROOM)) { start(p, () -> replaceBroom(p, WENDY), guard); return; }
        start(p, () -> steps(say(WENDY, q.stage(p) == 0 ? "Maggie's just there, if you're after a word. I'm watching the oxen."
                : "Maggie is the one you want. I'm just keeping an eye on Babe."), END), guard);
    }
    void trogs(Player p, NPC n) {
        start(p, () -> steps(say(TROGS, "Babe's sniffles have the whole caravan in a fuss. Maggie won't leave her."), END), near(p, n));
    }
    void norman(Player p, NPC n) {
        start(p, () -> steps(say(NORMAN, "Maggie's brew smells strong enough to wake the dead. I am staying upwind."), END), near(p, n));
    }
    void babe(Player p, NPC n) {
        start(p, () -> steps(say(BABE, "*sniff* Don't mind me. Maggie says I'll be pulling the caravan again once this passes."), END), near(p, n));
    }

    // ================================================================= Aggie
    void aggieTown(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if ((q.questFlags(p) & AGGIE) != 0) { start(p, () -> aggieAfter(p), guard); return; }
        start(p, () -> aggieOffer(p), guard);
    }

    void broomOnAggie(Player p, NPC n) {
        int id = n.getId();
        start(p, () -> steps(say(id, "What a stunning broom you have there. You know, talking to someone is often a more effective way to start a conversation than waving a broom in their face."),
                say(id, "What can I help you with?"),
                act(() -> id == AGGIE_CLEAR ? clearingTalk(p) : ((q.questFlags(p) & AGGIE) != 0 ? aggieAfter(p) : aggieOffer(p)))),
                near(p, n));
    }

    private List<Step> aggieOffer(Player p) {
        return steps(me("Could we talk about brooms?"),
                say(AGGIE_TOWN, "Of course. What can I do for you?"),
                me("Maggie has asked me to help her enchant her broom. She needs it to finish a potion that she's brewing. I was wondering if you could help me out."),
                say(AGGIE_TOWN, "Of course; Maggie's an old friend and we go back quite a way. Now, in order to enchant the broom, we'll need a bit of space and privacy. There's a little clearing us witches sometimes use. Would you like me to teleport you there so that we can get started?"),
                menu("Select an Option", labels("Yes, I'm ready to go now.", "No. I'd like to wait a bit."),
                        steps(me("Yes, I'm ready to go now."),
                                say(AGGIE_TOWN, "Okay, hold on to your hat!"),
                                perform(() -> q.travel(p, CLEARING_STAND)), END),
                        steps(me("No. I'd like to wait a bit."),
                                say(AGGIE_TOWN, "Okay, just let me know when you're ready to go."), END)),
                END);
    }

    private List<Step> aggieAfter(Player p) {
        int flags = q.questFlags(p);
        String left = progressNames(flags | AGGIE);
        return steps(me("Could we talk about brooms?"),
                say(AGGIE_TOWN, "Of course. How goes the enchanting of Maggie's broom?"),
                me(left.isEmpty() ? "Betty and Hetty have enchanted it as well." : "Not bad, but I still need to get it enchanted by " + left + "."),
                say(AGGIE_TOWN, left.isEmpty() ? "Then Maggie is waiting on you. She can get quite impatient when it comes to her concoctions."
                        : "Ah, right. I'll let you get on with that then. Maggie can get quite impatient when it comes to her concoctions."),
                END);
    }

    void aggieClear(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (!q.valid(p) || q.stage(p) < STARTED) {
            start(p, () -> steps(say(AGGIE_CLEAR, "This clearing is for a ritual. I'll send you back to Draynor."),
                    say(AGGIE_CLEAR, "Hold on to your hat."),
                    perform(() -> q.travel(p, DRAYNOR_RETURN)), END), guard);
            return;
        }
        start(p, () -> clearingTalk(p), guard);
    }

    private List<Step> clearingTalk(Player p) {
        if ((q.questFlags(p) & AGGIE) != 0) return solvedMenu(p);
        if (Integer.bitCount(Native950QSweptAwayAggie.mask(p)) >= 4) return wrongPattern(p);
        if (!told(p)) return intro(p);
        return workingMenu(p);
    }

    private List<Step> intro(Player p) {
        return steps(me("Woah! Where are we and what are we doing here?"),
                say(AGGIE_CLEAR, "Oh, this is just a little place that some of us witches use on occasion. It's rather convenient for the occasional ritual or spell. Not only is it infused with a bit of magical pizzazz, but it's out of the way enough that we don't get a lot of unnecessary interruptions."),
                me("Ah, right. Which leaves the question of what we're doing here?"),
                say(AGGIE_CLEAR, "You want that broom of yours enchanted, right?"),
                me("Right."),
                say(AGGIE_CLEAR, "Well, the best way to enchant that hunk of dead wood is to harness the power latent in the magical symbol here. Do you see that pattern of 16 lines drawn out of sand on the ground?"),
                me("How could I miss it?"),
                say(AGGIE_CLEAR, "In order to enchant the broom, you need to sweep away 4 of those 16 lines, such that you leave only 4 small triangles on the ground - and nothing else. If you run into any trouble, let me know and I'll reconfigure the original pattern for you. I can also teleport you back to Draynor when you're ready to leave."),
                me("Okay, thanks. I'll give it a try."),
                perform(() -> p.getTemporaryAttributtes().put("swept-aggie-told", Boolean.TRUE)),
                END);
    }

    private List<Step> workingMenu(Player p) {
        return steps(say(AGGIE_CLEAR, "How are you getting on?"),
                menu("Select an Option", labels("Where are we?", "Could you remind me what I'm meant to be doing?", "Could you return it to the original sand pattern, please?", "I'd like to go back to Draynor please.", "Fine, thanks."),
                        steps(me("Where are we?"), act(() -> where(p))),
                        steps(me("Could you remind me what I'm meant to be doing?"),
                                say(AGGIE_CLEAR, "Of course! See those lines of sand on the ground?"),
                                me("Yes."),
                                say(AGGIE_CLEAR, "There is a lot of magic stored up in these sorts of magical symbols."),
                                say(AGGIE_CLEAR, "To activate it, you need to sweep away 4 of those 16 lines, such that you leave only 4 small triangles on the ground - and no extra lines or shapes."),
                                say(AGGIE_CLEAR, "Once you do that, you should be able to feel a bit of a fizzle as the enchantment infuses the broom."),
                                me("Okay, thanks."), END),
                        steps(me("Could you return it to the original sand pattern, please?"), act(() -> resetSand(p))),
                        steps(me("I'd like to go back to Draynor please."), act(() -> toDraynor(p))),
                        steps(me("Fine, thanks."), END)),
                END);
    }

    private List<Step> where(Player p) {
        return steps(say(AGGIE_CLEAR, "Oh, this is just a little place that some of us witches use on occasion. It's out of the way, and it has a bit of magical pizzazz."),
                act(() -> (q.questFlags(p) & AGGIE) != 0 ? solvedMenu(p) : workingMenu(p)));
    }

    private List<Step> resetSand(Player p) {
        if (Native950QSweptAwayAggie.mask(p) == 0)
            return steps(say(AGGIE_CLEAR, "The symbol is already in its original configuration - you're good to start sweeping whenever you're ready."), END);
        return steps(say(AGGIE_CLEAR, "Of course. Give me just a moment."),
                perform(() -> Native950QSweptAwayAggie.reset(p)), END);
    }

    private List<Step> toDraynor(Player p) {
        return steps(say(AGGIE_CLEAR, "Sure thing! Just hold on to your hat and you'll be back in Draynor before you can wiggle your nose."),
                perform(() -> q.travel(p, DRAYNOR_RETURN)), END);
    }

    void sandWrong(Player p) { start(p, () -> wrongPattern(p), () -> inClearing(p) && Native950QuestReach.ready(p)); }
    void sandFull(Player p) { start(p, () -> steps(say(AGGIE_CLEAR, "You've already swept away four lines. Come talk to me and I'll set the sand pattern up for you again."), END), () -> inClearing(p) && Native950QuestReach.ready(p)); }
    void sandSolved(Player p) {
        start(p, () -> steps(me("Woah, I felt that down to my toes!"),
                say(AGGIE_CLEAR, "You did it! The enchantment from the sand pattern has infused Maggie's broom. There's nothing more to do here. Now come have a chat when you're ready and I'll take you back to Draynor."),
                me("Wow, that was impressive."),
                say(AGGIE_CLEAR, "Yes, there is a lot of power in these types of magical symbols."), END),
                () -> inClearing(p) && Native950QuestReach.ready(p));
    }

    private List<Step> wrongPattern(Player p) {
        return steps(say(AGGIE_CLEAR, "Hmm, that doesn't look quite right. To enchant the broom, you need to sweep away 4 lines to make a pattern of 4 small triangles - and no extra lines or shapes."),
                say(AGGIE_CLEAR, "Would you like me to lay out the sand lines so that you can try again?"),
                menu("Select an Option", labels("Yes, please.", "No, thank you."),
                        steps(me("Yes, please."), say(AGGIE_CLEAR, "Okay, just one moment."), perform(() -> Native950QSweptAwayAggie.reset(p)), END),
                        steps(me("No, thank you."), say(AGGIE_CLEAR, "All right. If you change your mind, just let me know."), END)),
                END);
    }

    private List<Step> solvedMenu(Player p) {
        return steps(say(AGGIE_CLEAR, "The magic from the sand pattern has infused the broom, so we're ready to go back to Draynor."),
                say(AGGIE_CLEAR, "Would you like me to take you back now?"),
                menu("Select an Option", labels("I'd like to go back to Draynor, please.", "No, I'd like to wait a bit.", "Where are we?"),
                        steps(me("I'd like to go back to Draynor please."), act(() -> toDraynor(p))),
                        steps(me("No, I'd like to wait a bit."), say(AGGIE_CLEAR, "Okay, just let me know when you're ready to go."), END),
                        steps(me("Where are we?"), act(() -> where(p)))),
                END);
    }

    // ================================================================= Betty
    void betty(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if ((q.questFlags(p) & BETTY) != 0) {
            start(p, () -> steps(say(BETTY_NPC, "Maggie's broom already has my spice in it. She'll be wanting that cauldron stirred."), END), guard);
            return;
        }
        if (Native950QuestExchange.ordinaryHeld(p, WAND, 1) || Native950QuestExchange.owns(p, WAND)) {
            start(p, () -> wandHandIn(p), guard);
            return;
        }
        start(p, () -> steps(me("I was wondering if you could help me out with an enchantment."),
                say(BETTY_NPC, "I suppose that depends on what sort of enchantment you're looking for."),
                me("Well, Maggie needs her broom enchanted so that she can finish the stuff she's brewing in her cauldron."),
                say(BETTY_NPC, "Ah, I see! She's brewing again, is she? Well, I'd be happy to help - Maggie always comes up with the most amazing brews."),
                me("Wonderful! Thank you so much."),
                say(BETTY_NPC, "Now, Maggie always likes things on the spicy side, so what I really need for this sort of enchantment is my wand. I keep it down in the cellar in a locked chest. If you could retrieve the wand and bring it to me, I'd be happy to enchant Maggie's broom for you. There's just one little problem."),
                me("What's that?"),
                say(BETTY_NPC, "You see, my chest is locked by highly magical means. I'd explain it to you in detail, but I haven't the time. You'll find my apprentice, Lottie, downstairs - just pop down the trapdoor over there and tell her I sent you. She'll be happy to explain everything."),
                me("Okay, thanks."), END), guard);
    }

    private List<Step> wandHandIn(Player p) {
        if (!Native950QuestExchange.ordinaryHeld(p, WAND, 1))
            return steps(say(BETTY_NPC, "I can feel my wand, but it isn't in your backpack. Bring it here and I'll enchant the broom."), END);
        return steps(me("I've got your wand for you."),
                say(BETTY_NPC, "Excellent! Let me just enchant that broom for you, then. There you go! I'm sure that's just the spice that Maggie's looking for."),
                perform(() -> Native950QuestExchange.exchange(p, new Item[]{new Item(WAND, 1)}, new Item[0], () -> q.word(p),
                        () -> q.at(p, STARTED) && (q.questFlags(p) & BETTY) == 0 && Native950QuestExchange.ordinaryHeld(p, WAND, 1),
                        () -> q.markEnchant(p, BETTY))),
                me("Many thanks."), END);
    }

    void lottie(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (!q.valid(p) || q.stage(p) < STARTED) {
            start(p, () -> steps(say(LOTTIE, "Betty didn't send you. I'm busy with these creatures."), END), guard);
            return;
        }
        if ((q.questFlags(p) & BETTY) != 0) {
            start(p, () -> steps(say(LOTTIE, "Well done sorting the menagerie. Betty has the broom's spice in hand."), END), guard);
            return;
        }
        if (Native950QSweptAwayBetty.solved(p)) {
            start(p, () -> steps(me("It looks like everyone is in their correct place now. Perhaps I should see if I can open that chest."),
                    say(LOTTIE, "Well done! You've got all the creatures in their proper pens. Did you ever get that broom of yours enchanted by Betty?"),
                    me("Not quite yet."), say(LOTTIE, "Well, good luck with all of that."), END), guard);
            return;
        }
        if (!Native950QuestExchange.owns(p, SLATE)) { start(p, () -> lottieFirst(p), guard); return; }
        start(p, () -> lottieMenu(p), guard);
    }

    private List<Step> lottieFirst(Player p) {
        return steps(say(LOTTIE, "So, what do you want then?"),
                menu("Select an Option", labels("Who are you and what are you doing in Betty's basement?", "What is this place?", "I need to retrieve Betty's wand."),
                        steps(me("Who are you and what are you doing in Betty's basement?"), act(() -> whoLottie(p, true))),
                        steps(me("What is this place?"),
                                say(LOTTIE, "Well, if you'd use your eyes, you could tell it is - I know this is going to be difficult to believe - a basement."),
                                me("Oh, very helpful. I can see it's a basement, but what are these cages doing down here?"),
                                say(LOTTIE, "I see you don't know your witchcraft very well. This is Betty's menagerie. Many witches keep some creatures on hand for their spells and incantations. Not to mention the company."),
                                act(() -> lottieExplain(p))),
                        steps(me("I need to retrieve Betty's wand."), act(() -> lottieExplain(p)))),
                END);
    }

    private List<Step> whoLottie(Player p, boolean thenExplain) {
        return steps(say(LOTTIE, "My name is Lottie and it should be rather obvious what I'm doing here."),
                menu("Select an Option", labels("Are you the cleaning lady?", "Are you a wise and powerful witch, here to show Betty the ropes?", "I need to retrieve Betty's wand."),
                        steps(me("Are you the cleaning lady?"),
                                say(LOTTIE, "I most certainly am not! I'm learning the ways of witchcraft from Betty. If you knew anything at all, you'd be able to tell from my witchly deportment, and aura of mysticism and enchantment that radiates from my every pore."),
                                me("Aura of ... what now?"),
                                say(LOTTIE, "Mysticism and enchantment. My brilliance permeates the room, I'm sure."),
                                me("So, if you're so amazing, why are you still a witch-in-training and not a fully-fledged witch in your own right?"),
                                say(LOTTIE, "A mere formality, I'm sure. I think it's something to do with the minimum age at which one can apply for one's witching license."),
                                me("Ah, of course."),
                                act(() -> thenExplain ? lottieExplain(p) : lottieMenu(p))),
                        steps(me("Are you a wise and powerful witch, here to show Betty the ropes?"),
                                say(LOTTIE, "Oh, is my witchly prowess that obvious? How flattering. In actuality, it is I who is the apprentice, but I'm sure it is only a matter of time before I'm a fully licensed witch."),
                                act(() -> thenExplain ? lottieExplain(p) : lottieMenu(p))),
                        steps(me("I need to retrieve Betty's wand."), act(() -> lottieExplain(p)))),
                END);
    }

    private List<Step> lottieExplain(Player p) {
        return steps(me("Betty sent me here to fetch her wand, but said there might be a small complication?"),
                say(LOTTIE, "I'll say there are complications! Betty has a penchant for intricacy. You're not going to be able to get that wand until you get that chest open."),
                me("That sounds simple enough; what's so complicated about opening a little chest?"),
                say(LOTTIE, "Well, the chest in which Betty stores her wand is magically sealed. I won't confuse you with the details right now, but here's the deal: the chest is simply not going to open until order has been restored to Betty's menagerie."),
                me("What do you mean? What menagerie?"),
                say(LOTTIE, "Well, if you look around, you'll see that there are six separate chambers, each of which is designed to house a little critter. Each creature has an enclosure that has been made especially for it, but, at the moment, several of them are out of place."),
                me("So, what you're saying is that we need to put each creature in its proper enclosure in order to open the chest?"),
                say(LOTTIE, "Exactly. Now I should warn you - these are very sensitive creatures and they really don't like each other."),
                me("What does that have to do with anything?"),
                say(LOTTIE, "Two things. First, you can't carry more than one creature at a time. Second, you can't carry a creature through the door of a chamber which contains another creature. You'll have to move the creatures one by one. You can use the holding pen in this room to help shift them all into the right position. One more thing I should mention, you shouldn't have to move the bat and the snail at all - they're already exactly where they need to be. Now, if you have any questions or want me to put the creatures back to the arrangement they're in now, just let me know. Here is a magic slate. It always shows an overview of exactly who is where. You can use it for reference, if you like. It's not necessary, but I find it helpful."),
                perform(() -> Native950QSweptAwayBetty.giveSlate(q, p)),
                me("Okay, thanks."), END);
    }

    private List<Step> lottieMenu(Player p) {
        return steps(say(LOTTIE, "Hello. How goes the task of returning the creatures to their proper places?"),
                menu("Select an Option", labels("Who are you and what are you doing in Betty's basement?", "Could you remind me what I should be doing?", "What do these animals have to do with opening that chest?", "Could you return the creatures to their original arrangement?", "I'm fine, thanks."),
                        steps(me("Who are you and what are you doing in Betty's basement?"), act(() -> whoLottie(p, false))),
                        steps(me("Could you remind me what I should be doing?"),
                                say(LOTTIE, "Of course I can, though you really ought to learn to pay attention more closely."),
                                say(LOTTIE, "In order to open the chest that contains Betty's wand, you need to sort out the creatures in Betty's menagerie."),
                                say(LOTTIE, "Each creature has its own pen. All you need to do is move each creature into its own pen."),
                                me("Can't you do that for me?"),
                                say(LOTTIE, "No. Now, pay attention."),
                                say(LOTTIE, "These are very sensitive creatures. You absolutely cannot take a creature into a chamber where there's another creature."),
                                say(LOTTIE, "You can't even take a creature through the door if the chamber you are trying to enter is occupied."),
                                say(LOTTIE, "Nor can you hold more than one creature at a time. You need to move them one by one into empty pens."),
                                say(LOTTIE, "You can use the temporary holding pen in this room to help shuffle the little guys around."),
                                say(LOTTIE, "Remember, you shouldn't need to move the bat and the snail at all."),
                                say(LOTTIE, "If you get stuck and want me to return the creatures to their original configuration, just let me know."),
                                me("Okay, sounds good. Thanks."), END),
                        steps(me("What do these animals have to do with opening that chest?"),
                                say(LOTTIE, "Well, it's extremely complicated. I'm not sure you'd be able to understand it."),
                                me("Try me."),
                                say(LOTTIE, "Well, once you've moved each creature into the correct pen, the room's energy density will be configured in such a way that you'll be able to open the chest."),
                                me("Energy density?"),
                                say(LOTTIE, "Yes, the amount of magical energy stored in this basement, per unit volume. Don't worry about the details - it's a witching thing, and it's very technical indeed."),
                                menu("Select an Option", labels("Oh, of course!", "That sounds a little far-fetched."),
                                        steps(me("Oh, of course. How obvious! Why didn't I think of that?"),
                                                say(LOTTIE, "Well, not everyone can be as clever as I am."), END),
                                        steps(me("That sounds a little far-fetched, actually."),
                                                say(LOTTIE, "Well, we are witches, after all. Being far-fetched is kinda what we do for a living."),
                                                me("Oh, I see."), END))),
                        steps(me("Could you return the creatures to their original arrangement?"), act(() -> lottieReset(p))),
                        steps(me("I'm fine, thanks."), say(LOTTIE, "Good, good."), END)),
                END);
    }

    private List<Step> lottieReset(Player p) {
        if (Native950QSweptAwayBetty.untouched(p))
            return steps(say(LOTTIE, "They're exactly how they were when you first came downstairs!"), END);
        return steps(say(LOTTIE, "Of course! Give me just a second."),
                perform(() -> Native950QSweptAwayBetty.reset(p)),
                say(LOTTIE, "There you go."), me("Thanks."), END);
    }

    // ================================================================= Hetty / Gus
    void hetty(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if ((q.questFlags(p) & HETTY) != 0) {
            start(p, () -> steps(say(HETTY_NPC, "The ointment is in the broom. Maggie can take it from here."), END), guard);
            return;
        }
        if (Native950QuestExchange.ordinaryHeld(p, OINTMENT, 1)) {
            start(p, () -> steps(say(HETTY_NPC, "Just rub that ointment on Maggie's broom. You'll feel it tingle."), END), guard);
            return;
        }
        if (Native950QuestExchange.owns(p, OINTMENT)) {
            start(p, () -> steps(say(HETTY_NPC, "The ointment is in your bank. Take it out and rub it on the broom."), END), guard);
            return;
        }
        if (gaveOintment(p) && !Native950QuestExchange.owns(p, NEWT)) {
            start(p, () -> steps(me("I emptied the ointment before I used it."),
                    say(HETTY_NPC, "Careless. I still have a little left. Don't tip this one out."),
                    perform(() -> giveOintment(p, false)), END), guard);
            return;
        }
        if (Native950QuestExchange.ordinaryHeld(p, NEWT, 1)) { start(p, () -> newtHandIn(p), guard); return; }
        if (Native950QuestExchange.owns(p, NEWT)) {
            start(p, () -> steps(say(HETTY_NPC, "I can smell a newt on you, but it isn't in your backpack. Bring it here."), END), guard);
            return;
        }
        start(p, () -> steps(me("Hello there. Maggie sent me to ask for your help in enchanting her broom."),
                say(HETTY_NPC, "Ah, brewing up a cauldron of her infamous 'good stuff' is she? Well of course I'll help. I think this calls for one of my specialties: my famous theurgical broom ointment. Now, I can provide you with the ointment; all you'll need to do is apply the ointment to the broom."),
                me("Excellent!"),
                say(HETTY_NPC, "But, first, I'll need a newt."),
                me("A newt?"),
                say(HETTY_NPC, "Yes, a newt. Now, if you'll just pop down to my cellar, through that trapdoor out back, I've just had a recent delivery of newts and toads. The delivery ghoul is still here - I can't think what could be taking him so long. In any case, once the crates are unloaded, just bring me a newt from the newt crate and I'll set you up with the ointment."),
                me("Okay, will do."), END), guard);
    }

    private boolean gaveOintment(Player p) { return Integer.valueOf(1).equals(p.getTemporaryAttributtes().get(OINTMENT_GIVEN)); }

    private boolean giveOintment(Player p, boolean takeNewt) {
        Item[] consumed = takeNewt ? new Item[]{new Item(NEWT, 1)} : new Item[0];
        boolean ok = Native950QuestExchange.exchange(p, consumed, new Item[]{new Item(OINTMENT, 1)}, () -> q.word(p),
                () -> q.at(p, STARTED) && (q.questFlags(p) & HETTY) == 0 && !Native950QuestExchange.owns(p, OINTMENT)
                        && (!takeNewt || Native950QuestExchange.ordinaryHeld(p, NEWT, 1)),
                () -> p.getTemporaryAttributtes().put(OINTMENT_GIVEN, 1));
        if (!ok) p.sendMessage("You need a free backpack space for the broom ointment.");
        return ok;
    }

    private List<Step> newtHandIn(Player p) {
        return steps(say(HETTY_NPC, "Have you managed to get that newt yet?"),
                me("Yes, it's right here."),
                say(HETTY_NPC, "Excellent. I'll just take it and add a little newt slime to the ointment. That should do it. Just rub this ointment on the broom; that should suit Maggie's purposes."),
                perform(() -> giveOintment(p, true)),
                me("Wonderful, thanks."), END);
    }

    void gus(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (!q.valid(p) || q.stage(p) < STARTED || (q.questFlags(p) & HETTY) != 0) {
            start(p, () -> steps(say(GUS, (q.questFlags(p) & HETTY) != 0
                    ? "Thank you so much for sorting out those labels for me! I would have been here for weeks trying to sort out that mess."
                    : "These crates are for Ms Hetty. I don't hand newts to strangers."), END), guard);
            return;
        }
        if (!Native950QSweptAwayGus.accepted(p)) { start(p, () -> gusDeal(p), guard); return; }
        if (Native950QSweptAwayGus.correct(p)) { start(p, () -> gusCorrect(p), guard); return; }
        if (Native950QSweptAwayGus.allLabelled(p)) { start(p, () -> gusWrong(p), guard); return; }
        start(p, () -> gusWorking(p), guard);
    }

    private List<Step> gusDeal(Player p) {
        return steps(me("Hello. Are you the delivery, um, ghoul? Hetty told me that you could give me a newt for her potion."),
                say(GUS, "Yes, but I'd prefer it if you called me Gus. I make deliveries for Numinous Witchery Supplies Ltd. If it's a newt you're after, you can have one from one of these crates ... but there's a problem."),
                me("What kind of problem?"),
                say(GUS, "A newty, toady sort of problem, I'm afraid. You see, the labels on the crates have somehow got mixed up. One of these crates contains just newts. One contains just toads. One contains a mixture of newts and toads. The problem is, I've put the wrong label on ALL three crates! I can't remember which crate contains newts, toads, or both newts and toads."),
                me("Oh dear, that certainly sounds like quite a problem."),
                say(GUS, "Indeed! Please don't tell Ms Hetty or I'll be tomorrow's soup. The other problem is that I can't look in the crates myself. You see, I have a terrible fear of newts. You will work out which box contains toads, which one contains newts, and which one has both? If you could sort out the labels, I'd be happy to give you a newt to take to Ms Hetty. Is it a deal?"),
                menu("Select an Option", labels("It's a deal.", "Can't you just let me take a newt now?", "Sorry, you're on your own."),
                        steps(me("It's a deal."),
                                say(GUS, "Excellent! I'm so relieved."),
                                me("So what do we need to do to sort out these crates, then?"),
                                say(GUS, "Well, here's the problem. We need to figure out what is in each crate. All we know is that I've put the wrong label on EACH and EVERY crate. So, not one crate has the correct label on it."),
                                me("That sounds easy enough; I'll just have a look in each crate and -"),
                                say(GUS, "No, no, no! You can't do that! We can't disturb them! Don't you know anything about magical frogs and newts? Also, we cannot waste too much stock: Ms Hetty will find out if we start taking newts and frogs out of crates as we please."),
                                me("So what do you suggest?"),
                                say(GUS, "Well, when I was cramming for my crate delivery certification exam, I remember reading about situations like this. A person can figure out exactly what is in all 3 crates by only taking out ONE item from ONE crate. The problem is, I can't remember how to figure it out. I'm pretty sure the key is in what I said earlier: that EACH and EVERY crate has a wrong label on it. Here are 3 labels that you can paste on the crates. If you lose your labels or want me to put things back the way they were, just let me know."),
                                perform(() -> Native950QSweptAwayGus.deal(q, p)),
                                me("Thanks, Gus."), END),
                        steps(me("Can't you just let me take a newt now?"),
                                say(GUS, "No. I'm afraid that these newts and toads are the property of Numinous Magical Supplies Ltd up until the time that they have been properly delivered. So, what do you say? Will you help me in return for a newt that you can take to Ms Hetty?"),
                                act(() -> gusDeal(p))),
                        steps(me("Sorry, you're on your own."),
                                say(GUS, "Hmmph. Well, I wish you the best of luck finding a quality newt somewhere else!"), END)),
                END);
    }

    private List<Step> gusWorking(Player p) {
        return steps(say(GUS, "You haven't finished labelling the crates. What's wrong?"),
                menu("Select an Option", labels("Can you remind me what I need to do?", "Can you remind me what I've done so far?", "Can you put everything back to how it was originally?", "I lost a label.", "Nothing."),
                        steps(me("Excuse me, Gus, but can you remind me what I need to do?"),
                                say(GUS, "Well, you see, the labels on these crates have somehow become confused. I've put the wrong label on EACH and EVERY crate."),
                                say(GUS, "I don't really know how it happened; all of us delivery ghouls receive top-notch training in everything that has to do with labels and crates."),
                                me("Yes, yes. Never mind what went wrong; how do we fix it?"),
                                say(GUS, "Each crate has the wrong label on it. You need to put the correct labels on each crate."),
                                say(GUS, "Before you start, you can pick one creature out of any crate of your choice."),
                                say(GUS, "If you pick wisely, you should be able to figure out exactly what is in ALL of the crates, using only that information."),
                                me("Ah, yes, that was it."), END),
                        steps(me("Can you remind me what I've done so far?"), say(GUS, soFar(p)), END),
                        steps(me("Can you put everything back to how it was originally? I've confused myself."), act(() -> gusResetAsk(p))),
                        steps(me("I lost a label."), perform(() -> Native950QSweptAwayGus.replenish(q, p)), END),
                        steps(me("Nothing."), END)),
                END);
    }

    private static String soFar(Player p) {
        int crate = Native950QSweptAwayGus.extracted(p);
        if (crate < 0) return "Absolutely nothing! The crates are labelled exactly how they were before you showed up. You can get started by picking out a creature from one of the crates.";
        return "Of course. You've picked a " + Native950QSweptAwayGus.creature(Native950QSweptAwayGus.seen(p)) + " from the " + Native950QSweptAwayGus.crateWhere(crate) + " crate.";
    }

    private List<Step> gusResetAsk(Player p) {
        if (!Native950QSweptAwayGus.dirty(p))
            return steps(say(GUS, "There's nothing to put back. The crates are as I left them, and you can still take one sample."), END);
        return steps(say(GUS, "Confounded newts - I share your frustration!"),
                say(GUS, "I think I can get everything back to how it was, but you'll need to give me any labels you have left and we'll have to start from the beginning."),
                say(GUS, "Do you want me to put everything back to how it was for you?"),
                menu("Select an Option", labels("Yes, please.", "No, I think I can solve this."),
                        steps(me("Yes, please."), say(GUS, "Okay, give me a second."), perform(() -> Native950QSweptAwayGus.reset(q, p)), END),
                        steps(me("No, I think I can solve this."), say(GUS, "That's the spirit."), END)),
                END);
    }

    private List<Step> gusWrong(Player p) {
        return steps(say(GUS, "I see you've put new labels on all the crates. Oh, newts! This is so confusing, but I think something is wrong with the labelling."),
                say(GUS, "Please can you give it another go? Do you want me to put everything back to how it was for you?"),
                menu("Select an Option", labels("Yes, please.", "No, I think I can solve this."),
                        steps(me("Yes, please."), say(GUS, "Okay, give me a second."), perform(() -> Native950QSweptAwayGus.reset(q, p)), END),
                        steps(me("No, I think I can solve this."), say(GUS, "That's the spirit."), END)),
                END);
    }

    private List<Step> gusCorrect(Player p) {
        if (Native950QSweptAwayGus.newtTaken(p) || Native950QuestExchange.owns(p, NEWT))
            return steps(say(GUS, "Thank you so much for sorting out those labels for me! I would have been here for weeks trying to sort out that mess."),
                    me("You're very welcome. Now that those crates are sorted, could I please have a newt to bring to Hetty?"),
                    say(GUS, "Of course. Just take one from the crate containing newts only."),
                    me("Okay, thanks."), END);
        return steps(say(GUS, "Hurray! I do believe that you've labeled the crates correctly! Ms Hetty will be so pleased. Now, you need a newt right? Feel free to take one from the newts-only crate - the others aren't appropriate for ointments and potions."), END);
    }

    void sampled(Player p, int code) {
        start(p, () -> steps(me(code == Native950QSweptAwayGus.NEWT_C ? "Bleh! A newt!" : "Yuk! A toad!"), END),
                () -> Native950QuestReach.ready(p) && p.withinDistance(GUS_TILE, 20));
    }
    void sampleRefused(Player p) {
        start(p, () -> steps(say(GUS, "No! Remember what I said: We can't waste the stock. One look should be enough. We wouldn't want to get Ms. Hetty annoyed."), END),
                () -> Native950QuestReach.ready(p) && p.withinDistance(GUS_TILE, 20));
    }
    void labelsDone(Player p, boolean correct) {
        start(p, () -> correct ? gusCorrect(p) : gusWrong(p), () -> Native950QuestReach.ready(p) && p.withinDistance(GUS_TILE, 20));
    }

    // ================================================================= after the quest
    void witch(Player p, NPC n) {
        int id = n.getId(), bit, level, xp;
        String partial = null, title = null;
        if (id == MAYSA_NPC) { bit = MAYSA; level = MAYSA_LEVEL; xp = MAYSA_XP; }
        else if (id == NETTY_NPC) { bit = NETTY; level = NETTY_LEVEL; xp = NETTY_XP; }
        else if (id == BABA_NPC) { bit = BABA; level = BABA_LEVEL; xp = BABA_XP; partial = "Lunar Diplomacy"; title = partial; }
        else { bit = KARDIA; level = KARDIA_LEVEL; xp = KARDIA_XP; partial = "Underground Pass"; title = partial; }
        final int flag = bit, need = level, amount = xp;
        final String questName = title;
        BooleanSupplier guard = near(p, n);
        if ((q.flags(p) & flag) != 0) {
            start(p, () -> steps(say(id, "I've already worked what magic I can into that broom."), END), guard);
            return;
        }
        if (p.getEquipment().getWeaponId() != BROOM) {
            start(p, () -> steps(say(id, "Hold Maggie's broom in your hand if you want me to enchant it."), END), guard);
            return;
        }
        if (p.getSkills().getLevel(Skills.MAGIC) < need) {
            start(p, () -> steps(say(id, "You need a Magic level of " + need + " before I can enchant that broom. A boost will do."), END), guard);
            return;
        }
        if (questName != null && !partialQuest(p, questName)) {
            start(p, () -> steps(say(id, "Come back when you have at least begun " + questName + "."), END), guard);
            return;
        }
        if (p.isXpLocked()) {
            start(p, () -> steps(say(id, "Your experience is locked, so I won't enchant the broom yet."), END), guard);
            return;
        }
        start(p, () -> steps(say(id, "A broom like that can still take another enchantment. Hold still."),
                act(() -> q.enchantPost(p, flag, need, amount, questName)
                        ? steps(say(id, "There. That's " + amount + " Magic experience, worked into the wood."), me("Thank you."), END)
                        : steps(say(id, "The enchantment didn't take. Try again in a moment."), END))), guard);
    }

    void slate(Player p) {
        start(p, () -> steps(box(Native950QSweptAwayBetty.slate(p)), END), () -> Native950QuestReach.ready(p));
    }
}
