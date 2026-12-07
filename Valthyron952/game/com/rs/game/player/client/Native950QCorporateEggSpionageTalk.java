package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QCorporateEggSpionage.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Corporate Egg-spionage dialogue, following Transcript:Corporate_Egg-spionage. */
final class Native950QCorporateEggSpionageTalk {
    private final Native950QCorporateEggSpionage q;

    Native950QCorporateEggSpionageTalk(Native950QCorporateEggSpionage q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }
    private static String name(Player p) { return p.getDisplayName(); }

    void easter(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> {
            int s = q.stage(p);
            if (s <= 0) return offer(p);
            if (s >= COMPLETE) return post(p);
            if (s == DEFEATED) return finish(p);
            if (s == SHOWDOWN) return steps(
                    say(EASTER, "Read those missives, then speak to our guests to begin the showdown!"), END);
            if (s == TRANSLATE) return brief(p);
            if (s == MISSIVES) return steps(
                    say(EASTER, "Please go and find Count Rivance in Port Sarim to help translate those missives, " + name(p) + "."),
                    me("On my way!"), END);
            if (s == HUNT) return q.flag(p, SPY_ALL) ? report(p) : steps(
                    me("So what's your plan?"),
                    say(EASTER, "I've seen a few odd looking rabbits around. Three of them I think. Go and see what they're up to."),
                    say(EASTER, "More importantly. Go and find out why they haven't stolen any chocolate yet!"),
                    me("On it!"),
                    box("You have confronted " + q.spyCount(p) + "/3 spies."), END);
            if (s == MET) return hunt(p);
            if (s == STARTED && factory(n)) return intro(p);
            return steps(
                    say(EASTER, "We should be off to meet our guests in the factory."),
                    me("I'll hop to it then!"), END);
        }, guard);
    }

    private List<Step> offer(Player p) {
        return steps(
                say(EASTER, "Happy Easter, " + name(p) + ", and welcome to the Blooming Burrow!"),
                say(EASTER, "Our celebrations are in full swing - there's plenty to explore and help out with!"),
                say(EASTER, "Ah, " + name(p) + " I'm glad you're here! I could do with your help."),
                me("Of course, how can I help?"),
                say(EASTER, "Wonderful news! Some visitors have arrived in the burrow interested in doing business with us!"),
                say(EASTER, "Eggcentric types... A little suspect if I'm honest..."),
                say(EASTER, "So I'd appreciate your assistance with talking to those visitors, with you being more familiar with such fellows."),
                me("I'm happy to help!"),
                accept(p, KEY, "Corporate Egg-spionage",
                        steps(say(EASTER, "Delightful! Our guests have been waiting in the factory, we should go and introduce ourselves, and make sure nothing is missing..."),
                                me("I'll hop to it then!"),
                                perform(() -> q.refreshGuide(p)), END),
                        steps(me("I can't help you right now."),
                                say(EASTER, "Hurry back when you can!"), END)),
                END);
    }

    private List<Step> intro(Player p) {
        return steps(
                say(CHAD, "Ah, our hosts have arrived! Who might you be?"),
                me("I'm " + name(p) + "."),
                say(CHAD, "A pleasure, " + name(p) + ". These are my associates."),
                say(CARMILLA, "Ms Carmilla Caramel. Head of Aggressive Acquisitions."),
                say(ANGUS, "Almond, Angus Almond."),
                say(CHAD, "I of course am Lord Chad Berry. The Lord Chad Berry!"),
                say(CARMILLA, "And together we are..."),
                say(ANGUS, "The Treat Triumvirate!"),
                me("Nice to meet yo-."),
                say(CHAD, "Now to business! Mr Bunny, I presume you've been made aware of our proposal?"),
                say(EASTER, "Yes, a very generous offer..."),
                say(CHAD, "Indeed, such wealth for such a small piece of your quaint business, more than fair."),
                say(CHAD, "I presume that means you'll be accepting our offer?"),
                say(EASTER, "I'll need some more time I am afraid. I wish to discuss things with " + name(p) + ", before I decide."),
                say(CHAD, "Of course. But be quick, this offer won't be on the table for long."),
                say(CHAD, "The next, may not be as... generous."),
                me("Well, thank you for your time, I suppose."),
                perform(() -> q.advanceTo(p, MET)),
                END);
    }

    private List<Step> hunt(Player p) {
        return steps(
                me("So, they're trying to steal your recipes right?"),
                say(EASTER, "Definitely! They offered me more gold than I would know what to do with. With no intent of delivering I'd imagine."),
                say(EASTER, "Judging by their not so subtle spies I've seen around the place."),
                me("If you know they're here to steal from you, why are you letting them get away with it?"),
                say(EASTER, "Because casual pilfering and imitation of recipes is a key element of chocolate creation, " + name(p) + "!"),
                say(EASTER, "I've been known to be 'heavily inspired' by others' work, as you well know!"),
                say(EASTER, "What I can't stand is people who aren't in it for the love of chocolate!"),
                me("What do you mean?"),
                say(EASTER, "If this 'triumvirate' had been a trio of treat-lovers like I was hoping, I'd happily share my secrets with them."),
                say(EASTER, "However, these three look like they can just about stand to be in the same room as each other."),
                me("So what's your plan?"),
                say(EASTER, "I've seen a few odd looking rabbits around. Three of them I think. I think they're part of this triumvirate's plan. Go and see what they're up to."),
                say(EASTER, "More importantly. Go and find out why they haven't stolen any chocolate yet!"),
                me("On it!"),
                perform(() -> q.advanceTo(p, HUNT)),
                END);
    }

    private List<Step> report(Player p) {
        return steps(
                me("I had some nice friendly chats with the spies."),
                say(EASTER, "Excellent. What did you discover?"),
                me("I found these notes."),
                act(() -> q.count(p, MISSIVE) > 0
                        ? steps(box("The Easter Bunny reviews the missives."))
                        : steps(me("I seem to have lost them..."),
                                me("But, I have a good memory!"),
                                box("You, impressively, recite the encrypted missives completely from memory."))),
                say(EASTER, "These notes appear to be encoded using a language I'm unfamiliar with."),
                say(EASTER, "But I do know somebody who can help translate this!"),
                say(EASTER, "Last I heard, he was on his way to Port Sarim to make his fortune in a new land."),
                me("So the one person who can help translate these messages can conveniently be found heading to a recently rediscovered land?"),
                say(EASTER, "Yes, it seems that way."),
                me("And what is this person's name?"),
                say(EASTER, "His name is Rivance, a noble whose house fell into obscurity, partially because of Chad Berry actually, but he still goes by his title."),
                say(EASTER, "Count Rivance."),
                me("Of course he does. I'll go find this 'Count Rivance' then."),
                perform(() -> q.advanceTo(p, MISSIVES)),
                END);
    }

    private List<Step> brief(Player p) {
        return steps(
                me("I've translated the missives!"),
                act(() -> {
                    if (q.translatedMissing(p) == 0) return null;
                    if (q.translationSlots(p) > q.free(p))
                        return steps(say(EASTER, "You should make space in your backpack for these missives. " + q.translationSlots(p)
                                        + (q.translationSlots(p) == 1 ? " space" : " spaces") + " should do."),
                                say(EASTER, "You appear to have misplaced them. I managed to make copies for you. Once you have space."),
                                END);
                    q.replaceTranslations(p);
                    return steps(box("The Easter Bunny hands you the missives you were missing."));
                }),
                say(EASTER, "Excellent, " + name(p) + "! What did you discover?"),
                me("The triumvirate - they sent spies to snoop on each other!"),
                say(EASTER, "What? So there wasn't even an attempt to steal any chocolate?"),
                me("No, it looks like each boss was trying to shame the others to get them fired."),
                say(EASTER, "Oh how disappointing. No love for chocolate or each other. I can't be working with them!"),
                me("So, what do we do?"),
                say(EASTER, "I think it's time we ask our guests to leave. I doubt they'll go easy."),
                say(EASTER, "Have a look through those missives you got translated. Maybe there's something that can help convince this lot to leave."),
                say(EASTER, "So " + name(p) + ", are you ready to finish this?"),
                menu("Select an Option", labels("Yes!", "Maybe later."),
                        steps(me("Yes!"),
                                say(EASTER, "Excellent! Read those missives then speak to our guests to begin the showdown!"),
                                me("Good thinking! I'll give those missives a read and prepare for the most heated discussion of my life."),
                                perform(() -> q.advanceTo(p, SHOWDOWN)), END),
                        steps(me("Maybe later."), END)),
                END);
    }

    private List<Step> finish(Player p) {
        return steps(
                say(EASTER, "Well done, " + name(p) + "! I don't think we'll be hearing from them again any time soon!"),
                me("Happy to help!"),
                say(EASTER, "That makes us bunnies the only gooey game in town, we'll make lots more than those three ever offered!"),
                me("Sorry what?"),
                say(EASTER, "What? Oh nothing, nothing, " + name(p) + ". Now, let us look at getting you rewarded for your hard work."),
                say(EASTER, "Now, go and enjoy the rest of the spring festivities! Happy Easter!"),
                perform(() -> q.finish(p)),
                END);
    }

    private List<Step> post(Player p) {
        if (Native950QuestRewards.owed(p, q)) {
            return steps(say(EASTER, "Your rewards! You'll need room for the lamp and the Blooming Spycatcher outfit."),
                    perform(() -> Native950QuestRewards.claim(p, q, REWARD, () -> true)), END);
        }
        return steps(say(EASTER, "Thanks again for the help, " + name(p) + "! Happy Easter!"), END);
    }

    void triad(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int speaker = n.getId();
        start(p, () -> {
            int s = q.stage(p);
            if (s == STARTED && factory(n)) return intro(p);
            if (s == STARTED) return steps(say(speaker, "The Easter Bunny is expecting us in the factory."), END);
            if (s == SHOWDOWN) {
                if (q.hits(p) == 0) p.sendMessage("Corporate Synergy: 100%.");
                return battle(p);
            }
            if (s >= DEFEATED) return steps(box("The triumvirate continues to squabble and turns to infighting."), END);
            return steps(say(CHAD, "Run along now, " + name(p) + ". I'm sure Mr Bunny wants to talk to you."), END);
        }, guard);
    }

    void confront(Player p, NPC n) {
        int id = n.getId();
        int bit = spyBit(id);
        if (q.stage(p) != HUNT) {
            p.sendMessage("You've already confronted this spy. You have confronted " + q.spyCount(p) + "/3 spies.");
            return;
        }
        if (q.flag(p, bit)) {
            p.sendMessage("You've already confronted this spy. You have confronted " + q.spyCount(p) + "/3 spies.");
            return;
        }
        if (id == ODD && !(p.getX() < n.getX())) {
            p.sendMessage("It would be wise to approach the spy directly from behind, to get the 'hop' on them.");
            return;
        }
        if (!q.missiveSpace(p)) {
            p.sendMessage("You should make at least one space in your backpack before confronting the spy.");
            return;
        }
        BooleanSupplier guard = near(p, n);
        start(p, () -> {
            if (id == LOITERING) return steps(
                    box("You poke the spy with a butternut."),
                    me("Tell me what you're doing here, or I'll gourd your eyes out!"),
                    say(LOITERING, "Angus sent me, to monitor movements."),
                    box("As the spy trembles. They drop some notes."),
                    perform(() -> q.grantSpy(p, SPY_LOIT)), END);
            if (id == ODD) return steps(
                    box("You place a particularly sharp carrot against the spy's back."),
                    me("Answer my questions and no veggie gets hurt!"),
                    say(ODD, "W-what do you want?"),
                    me("I just told you, do you have lettuce in your ears or something?"),
                    say(ODD, "N-no but this hood does make it difficult to hear..."),
                    me("Just tell me what you are doing here!"),
                    say(ODD, "M-mr Berry sent me to keep an eye on the others, that's all I swear!"),
                    box("As the spy trembles. They drop some notes."),
                    perform(() -> q.grantSpy(p, SPY_ODD)), END);
            return steps(
                    me("Tell me your secrets, or I'll break you like an egg!"),
                    say(SUSPICIOUS, "Oh that just feels forced."),
                    say(SUSPICIOUS, "But fine. I work for Carmilla. She sent me to monitor things for her."),
                    box("As they shrug with indifference. The spy drops some notes."),
                    perform(() -> q.grantSpy(p, SPY_SUS)), END);
        }, guard);
    }

    void rivance(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> {
            if (q.stage(p) == MISSIVES) return translate(p);
                if (q.translatedMissing(p) > 0) {
                int miss = q.translationSlots(p);
                if (miss > q.free(p)) return steps(
                        say(RIVANCE, "You should make space in your backpack for these missives. " + miss
                                + (miss == 1 ? " space" : " spaces") + " should do."), END);
                return steps(
                        perform(() -> q.replaceTranslations(p)),
                        box("Count Rivance returns the translated missives you were missing."),
                        me("What should I be doing again?"),
                        say(RIVANCE, "I'd go and speak to the Easter Bunny if I were you."),
                        me("I certainly shall, thank you."), END);
            }
            return steps(
                    me("What should I be doing again?"),
                    say(RIVANCE, "I'm not entirely sure, " + name(p) + ". You asked me to translate some notes and then left."),
                    say(RIVANCE, "I mean, we had never even spoken before that moment."),
                    say(RIVANCE, "So I'd go and speak to the Easter Bunny if I were you."),
                    me("I certainly shall, thank you."), END);
        }, guard);
    }

    private List<Step> translate(Player p) {
        return steps(
                say(RIVANCE, "Hello traveller! Are you here to set sail to Havenhythe also?"),
                me("Not right now, I've been told by a friend you could help translate these notes I found."),
                say(RIVANCE, "Is that right? Let me take a look then."),
                act(() -> q.count(p, MISSIVE) > 0
                        ? steps(box("The Count reviews the missives."))
                        : steps(me("I seem to have lost them..."),
                                me("But, I have a good memory!"),
                                box("You, impressively, recite the encrypted missives completely from memory."))),
                say(RIVANCE, "My my, what has Harvey Jr got himself into..."),
                say(RIVANCE, "This looks to be petty gossip to me, " + name(p) + "."),
                me("What do you mean? Are they not to do with chocolate?"),
                say(RIVANCE, "Not at all."),
                say(RIVANCE, "This one appears to be for some Almond fella'. About the comings and goings of a gaudy bloke with a cane."),
                say(RIVANCE, "This one is addressed to the Chad Berry, the swine, and mentions some unsavoury details about someone initialed CC."),
                say(RIVANCE, "And this one says some horrible things about a dwarf!"),
                me("So it sounds like the triumvirate are spying on each other! Not the burrow!"),
                say(RIVANCE, "Whatever you say, " + name(p) + "."),
                me("I'd best go and let the Easter Bunny know about this."),
                say(RIVANCE, "Well, give old Harvey my regards."),
                me("I certainly shall, thank you."),
                say(RIVANCE, "If you do find yourself setting sail to Havenhythe soon."),
                say(RIVANCE, "Any chance of a lift?"),
                me("I'll think about it."),
                act(() -> {
                    if (q.translationSlots(p) > q.free(p))
                        return steps(say(RIVANCE, "You should make space in your backpack for these missives. " + q.translationSlots(p)
                                + (q.translationSlots(p) == 1 ? " space" : " spaces") + " should do."), END);
                    if (!q.grantTranslations(p))
                        return steps(say(RIVANCE, "You should make space in your backpack for these missives. 3 spaces should do."), END);
                    return steps(box("Count Rivance hands you the translated missives."), END);
                }),
                END);
    }

    void readMissive(Player p, int id) {
        String body;
        if (id == MISSIVE) {
            body = "The Easter Bunny should know what to do with these. You have found " + q.spyCount(p) + "/3 missives.";
        } else if (id == MISSIVE_ANGUS) {
            body = "Spy's missive (angus almond): 1. AA seen burning blueprints of an absurd chocolate dwarf cannon. "
                    + "2. AA rumoured to be training a gorilla to play the drums. 3. AA has an almond allergy.";
        } else if (id == MISSIVE_CHAD) {
            body = "Spy's missive (chad berry): 1. CB seen sending his share of profits to offshore banks, avoiding GE tax. "
                    + "2. CB caught getting a sugar high on his own supply. 3. Accountants of CB seen grilling tomes. Cooking books.";
        } else {
            body = "Spy's missive (carmilla caramel): 1. CC seen replacing profits with chocolate coins. "
                    + "2. CC seen attending underground chocatrice fighting ring. 3. CC rumoured to actually pay employees overtime.";
        }
        final String text = body;
        start(p, () -> steps(box(text), END), () -> true);
    }

    private List<Step> battle(Player p) {
        int hits = q.hits(p);
        if (hits >= 4) return accusation(p);
        if (hits == 3) return hit4(p);
        if (hits == 2) return hit3(p);
        if (hits == 1) return hit2(p);
        return hit1(p);
    }

    private List<Step> hit1(Player p) {
        return steps(
                say(ANGUS, "You really think you can bring us down?"),
                say(ANGUS, "Our bond is as strong as iron!"),
                me("Is that so? But what if you knew..."),
                menu("Select an Option", labels(
                        "Carmilla has been replacing your gold with chocolate coins!",
                        "Chad has a fake beard.",
                        "Carmilla hates marzipan."),
                        steps(me("Carmilla has been replacing your gold with chocolate coins!"),
                                say(ANGUS, "What? I thought gold didn't usually melt!"),
                                perform(() -> q.noteHit(p, HIT1, "80%")),
                                act(() -> q.flag(p, HIT1) ? hit2(p) : steps(END))),
                        steps(me("Chad has a fake beard."),
                                say(ANGUS, "I just don't believe that!"),
                                act(() -> hit1(p))),
                        steps(me("Carmilla hates marzipan."),
                                say(ANGUS, "I just don't believe that!"),
                                act(() -> hit1(p)))),
                END);
    }

    private List<Step> hit2(Player p) {
        return steps(
                say(CARMILLA, "Slander! How dare you make up such lies!"),
                me("It's the truth. Like the truth that..."),
                menu("Select an Option", labels(
                        "You don't pay your employees overtime!",
                        "You pay your employees overtime!",
                        "You don't take a annual bonus!"),
                        steps(me("You don't pay your employees overtime!"),
                                say(CHAD, "I should hope she isn't!"),
                                act(() -> hit2(p))),
                        steps(me("You pay your employees overtime!"),
                                say(CARMILLA, "Well... It's only fair..."),
                                perform(() -> q.noteHit(p, HIT2, "60%")),
                                act(() -> q.flag(p, HIT2) ? hit3(p) : steps(END))),
                        steps(me("You don't take a annual bonus!"),
                                say(CARMILLA, "Oh please that is clearly fiction!"),
                                act(() -> hit2(p)))),
                END);
    }

    private List<Step> hit3(Player p) {
        return steps(
                say(CHAD, "Fair? That money could have been ours!"),
                me("Don't be so quick to judge Mr Berry. Especially because..."),
                menu("Select an Option", labels(
                        "You've been fudging the numbers!",
                        "You've been cooking the books!",
                        "You've been messing with the accounts!"),
                        steps(me("You've been fudging the numbers!"),
                                say(CHAD, "Lies! I hate fudge!"),
                                act(() -> hit3(p))),
                        steps(me("You've been cooking the books!"),
                                say(CHAD, "But... I needed the XP!"),
                                perform(() -> q.noteHit(p, HIT3, "40%")),
                                act(() -> q.flag(p, HIT3) ? hit4(p) : steps(END))),
                        steps(me("You've been messing with the accounts!"),
                                say(CHAD, "Clearly untrue! I can barely count!"),
                                act(() -> hit3(p)))),
                END);
    }

    private List<Step> hit4(Player p) {
        return steps(
                say(ANGUS, "You scoundrel Chad!"),
                me("Now now Angus. That's a bit rich considering..."),
                menu("Select an Option", labels(
                        "Almond isn't your real last name!",
                        "You clearly stole the style of the Blue Opal consortium!",
                        "You have an almond allergy!"),
                        steps(me("Almond isn't your real last name!"),
                                say(ANGUS, "Did you really think it was?"),
                                act(() -> hit4(p))),
                        steps(me("You clearly stole the style of the Blue Opal consortium!"),
                                say(ANGUS, "Well Dwarves do have some limited fashion."),
                                act(() -> hit4(p))),
                        steps(me("You have an almond allergy!"),
                                say(CARMILLA, "Oh Angus, we can't be dealing with that level of irony. It'd be a marketing nightmare!"),
                                perform(() -> q.noteHit(p, HIT4, "20%")),
                                act(() -> q.flag(p, HIT4) ? accusation(p) : steps(END)))),
                END);
    }

    private List<Step> accusation(Player p) {
        return steps(
                say(ANGUS, "How did you know such things?..."),
                say(ANGUS, "You must have been spying on us..."),
                say(CARMILLA, "Unless " + name(p) + " wasn't the one spying..."),
                say(CHAD, "It was..."),
                say(ANGUS, "YOU!"),
                say(CARMILLA, "YOU!"),
                say(CHAD, "YOU!"),
                say(EASTER, "That's right! You sent spies out to get dirt on your colleagues! But they've done the same to you!"),
                say(EASTER, "Look like you've all had it out for each other!"),
                box("The triumvirate continues to squabble and turns to infighting."),
                me("I should go and check in with the Easter Bunny."),
                perform(() -> q.defeat(p)),
                END);
    }
}
