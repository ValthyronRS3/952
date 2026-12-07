package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QGreatEggSpectations.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Great Egg-spectations dialogue, following the quick guide and transcript. */
final class Native950QGreatEggSpectationsTalk {
    private final Native950QGreatEggSpectations q;

    Native950QGreatEggSpectationsTalk(Native950QGreatEggSpectations q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }
    private static String name(Player p) { return p.getDisplayName(); }

    void easter(Player p, NPC n) {
        start(p, () -> {
            int s = q.stage(p);
            if (s <= 0) return offer(p);
            if (s >= COMPLETE) return post(p);
            if (s == RETURN) return reward(p);
            if (s == STALL) return steps(
                    say(EASTER, "Head over to Lumbridge Market and build a chocolate tasting stall with Cocoa Bunny."),
                    say(EASTER, "And don't forget to bring 2 planks!"), END);
            if (s == FOILED) return handOver(p);
            if (s == FACTORY || s == MIXED || s == MOULDED) return steps(
                    say(EASTER, "Head over to my factory, the Egg Plant, with Cocoa Bunny, and she'll tell you what to do."), END);
            if (s == GATHER) return gather(p);
            if (s == COCOA) return steps(
                    say(EASTER, "Go and talk to Cocoa Bunny, she'll be able to help you out with some new chocolate recipes."), END);
            return steps(
                    say(EASTER, "Go and find my niece, Cocoa Bunny. She'll be hiding somewhere around the Blooming Burrow."), END);
        }, near(p, n));
    }

    private List<Step> offer(Player p) {
        return steps(
                say(EASTER, "Happy Easter, " + name(p) + ", and welcome to the Blooming Burrow!"),
                say(EASTER, "Our celebrations are in full swing - there's plenty to explore and help out with!"),
                say(EASTER, "It's something far more important to me than my health and beauty... My egg business!"),
                say(EASTER, "While I was gone, many other budding chocolatiers climbed the business ladder."),
                say(EASTER, "If I don't start producing some new and innovative ideas, I could go out of business!"),
                say(EASTER, "So, " + name(p) + ", if you have the time, I would much appreciate your help in finding some revolutionary new chocolate ideas."),
                accept(p, KEY, "Great Egg-spectations",
                        steps(me("I'd be happy to help you out. Where should I start?"),
                                say(EASTER, "You should introduce yourself to my niece, Cocoa Bunny. She'll have some information that can set you both in the right direction."),
                                me("Where can I find Cocoa Bunny?"),
                                say(EASTER, "Hmm... She normally likes to hang around my house, but not today. You'll have to search around the Blooming Burrow for her."),
                                me("I'll hop to it then!"),
                                perform(() -> q.refreshGuide(p)), END),
                        steps(me("I can't help you right now."),
                                say(EASTER, "Hurry back when you can!"), END)),
                END);
    }

    private List<Step> gather(Player p) {
        if (!q.ingredients(p)) return steps(
                say(EASTER, "Wonderful! Gather up all the ingredients the recipes require, and then return back to me."),
                say(EASTER, "Sliced banana and caramel, nuts and dried grapes, biscuits and marshmallows."), END);
        return steps(
                say(COCOA_BUNNY, "We're back with everything, Uncle!"),
                me("We... er... stol-"),
                say(COCOA_BUNNY, "We came across recipes for three new types of chocolate. Banoffee, fruit and nut, and rocky road."),
                me("Yep. Came across. Completely legitimately."),
                say(EASTER, "Three! How exciting! What do they need?"),
                say(COCOA_BUNNY, "Banoffee chocolate needs sliced banana and caramel. Rocky road needs biscuits and marshmallows."),
                me("And fruit and nut needs raisins and nuts."),
                say(COCOA_BUNNY, name(p) + " meant to say dried grapes."),
                say(EASTER, "I'll send these ingredients over to Stewy, Gooey, and Chewy in the Egg Plant."),
                say(EASTER, "You should both head over there and make some samples."),
                perform(() -> {
                    if (!q.handIngredients(p)) p.sendMessage("You still need every ingredient in your backpack.");
                }),
                say(COCOA_BUNNY, "We'll crack on with that, then. Let's go, " + name(p) + "!"),
                END);
    }

    private List<Step> handOver(Player p) {
        if (!q.chocolates(p)) return steps(
                me("We've made the chocolate!"),
                say(EASTER, "Where is it? Cocoa Bunny should be able to give you more if you've lost it."), END);
        String foil = foilName(q.foil(p));
        return steps(
                say(EASTER, "Back so soon?"),
                say(COCOA_BUNNY, "With all three chocolate samples! Bar-shaped, complete in " + foil + " foil."),
                say(EASTER, "And how did you find the Egg Plant, " + name(p) + "?"),
                say(COCOA_BUNNY, "They were a natural!"),
                menu("Select an Option", labels(
                        "It was interesting to see how everything works together!",
                        "I really enjoyed working with Stewy, Gooey, and Chewy.",
                        "The smell was amazing!"),
                        steps(me("It was interesting to see how everything works together behind the scenes!")),
                        steps(me("I really enjoyed working with Stewy, Gooey, and Chewy.")),
                        steps(me("The smell was amazing!"))),
                say(EASTER, "That's good to hear!"),
                box("The Easter Bunny gobbles up the banoffee chocolate."),
                say(EASTER, "Mm... Yes... The banana makes for a surprisingly refreshing taste."),
                box("The Easter Bunny nibbles on the fruit and nut chocolate."),
                say(EASTER, "Ah, the dried grapes provide a delightfully juicy bite!"),
                box("The Easter Bunny chomps on the rocky road chocolate."),
                say(EASTER, "That felt like I nearly lost a tooth! But in an enjoyable way."),
                say(EASTER, "We need to put the samples out there to the human population."),
                say(COCOA_BUNNY, "What about Lumbridge? The people there are nothing but friendly."),
                say(EASTER, "Player, all you need to bring is 2 planks. Any planks will do!"),
                me("2 planks, of any wood type. Mentally noted."),
                perform(() -> {
                    if (!q.takeChocolates(p)) p.sendMessage("Keep the three chocolate bars in your backpack.");
                }),
                say(COCOA_BUNNY, "Let's head over to Lumbridge Market now then. And don't forget the planks!"),
                END);
    }

    private List<Step> reward(Player p) {
        return steps(
                say(COCOA_BUNNY, "Uncle! The tasting stall went down a treat!"),
                me("Everyone, except that one person, was a huge fan of the new chocolates."),
                say(EASTER, "Oh? Well, you can't please everyone."),
                say(EASTER, "These new chocolates will go into production right away."),
                say(EASTER, "Not a rabbit by birth, but a rabbit by honour. The Egg Plant is open to you any time you'd like to help out."),
                say(COCOA_BUNNY, "Yes, I made you a suit, so you don't feel out of place with us at the Egg Plant!"),
                me("That's so thoughtful of you both."),
                say(EASTER, "Now, go and enjoy the rest of the spring festivities! Happy Easter!"),
                perform(() -> q.finish(p)),
                END);
    }

    private List<Step> post(Player p) {
        if (Native950QuestRewards.owed(p, q)) {
            return steps(say(EASTER, "You'll need room for your Cooking lamp and bunny outfit."),
                    perform(() -> Native950QuestRewards.claim(p, q, REWARD, () -> true)), END);
        }
        return steps(
                say(EASTER, "Happy Easter, " + name(p) + "! The new chocolates are in production, and the Egg Plant is open to you."),
                END);
    }

    void cocoa(Player p, NPC n) {
        start(p, () -> {
            int s = q.stage(p);
            if (s == STARTED) return briefing(p);
            if (s == COCOA) return steps(
                    me("Where can we find the competition?"),
                    say(COCOA_BUNNY, recipeHint(p)), END);
            if (s == GATHER) return steps(
                    say(COCOA_BUNNY, q.ingredients(p)
                            ? "It looks like you've got everything we need! Let's return to my uncle."
                            : "Sliced banana and caramel, nuts and dried grapes, biscuits and marshmallows. Ask me if you forget where to look."),
                    END);
            if (s == FACTORY) return steps(say(COCOA_BUNNY, "Head over to the mixing station, by my brother Stewy Bunny."), END);
            if (s == MIXED) return steps(say(COCOA_BUNNY, "Head over to the moulding station, by my brother Gooey Bunny."), END);
            if (s == MOULDED) return steps(say(COCOA_BUNNY, "Head over to the foiling station, by my brother Chewy Bunny."), END);
            if (s == FOILED) return lostChocolates(p, "And that's our chocolate samples all made! We should hand them over to Uncle.");
            if (s == STALL) return stall(p);
            if (s == RETURN) return steps(
                    say(COCOA_BUNNY, "We should return to my uncle in the Blooming Burrow and let him know the good news!"), END);
            return steps(say(COCOA_BUNNY, "The chocolate was a success. Collect your rewards from my uncle!"), END);
        }, near(p, n));
    }

    private String recipeHint(Player p) {
        if (!q.flag(p, BANOFFEE)) return "We still need to find a man and a monkey living together in a tropical land. Try the banana plantation on Karamja.";
        if (!q.flag(p, ROCKY)) return "We still need a dark underground, where dwarves and scorpions can be found. Try Drogo's shop in the Dwarven Mine.";
        if (!q.flag(p, FRUIT)) return "We still need the group of pacifists, where the sun beams down. Try the Garden of Kharid.";
        return "That seems like all of the recipes! Now we gather the ingredients.";
    }

    private List<Step> briefing(Player p) {
        return steps(
                me("Cocoa Bunny?"),
                say(COCOA_BUNNY, "Can I help you?"),
                me("Your uncle has asked us to work together, to find some new chocolate recipes for his business."),
                say(COCOA_BUNNY, "Well, if Uncle insists! I'm perfectly capable of doing this on my own, though."),
                say(COCOA_BUNNY, "Except I don't! Carrot chocolate was too crunchy. Sakura-infused chocolate was an acquired taste."),
                say(COCOA_BUNNY, "I've started sending my network out for intel instead. My smaller siblings. They can travel anywhere through their tiny burrows."),
                me("But that's corporate espionage!"),
                say(COCOA_BUNNY, "Pssh! That makes it sound so serious. We can make my uncle proud."),
                me("Alright. But just this once."),
                say(COCOA_BUNNY, "First of all, I heard of a man and a monkey living together in a tropical land."),
                say(COCOA_BUNNY, "Then, a group of pacifists, in a place where the sun beams down."),
                say(COCOA_BUNNY, "And lastly, in a dark underground, where dwarves and scorpions can be found."),
                say(COCOA_BUNNY, "Once you find them, don't let them know that we're there. They might have a recipe laying around."),
                me("Sounds like we have no time to lose."),
                say(COCOA_BUNNY, "Let's go!"),
                perform(() -> q.advanceTo(p, COCOA)),
                END);
    }

    private List<Step> lostChocolates(Player p, String ready) {
        int miss = q.chocolatesMissing(p);
        if (miss == 0) return steps(say(COCOA_BUNNY, ready), END);
        if (miss > q.free(p)) return steps(
                say(COCOA_BUNNY, "We've made all the chocolate! But you need " + miss + " free space" + (miss == 1 ? "" : "s") + " in your backpack for them."),
                END);
        return steps(
                perform(() -> q.replaceChocolates(p)),
                box("Cocoa Bunny replaces the chocolate samples you lost."),
                say(COCOA_BUNNY, ready), END);
    }

    private List<Step> stall(Player p) {
        if (!q.flag(p, BUILT)) {
            if (q.plankCount(p) < 2) return steps(me("I need 2 planks to be able to build this."), END);
            return steps(
                    me("Here's as good a place as any."),
                    say(COCOA_BUNNY, "Ideal positioning for maximum visibility... Yes, here is good!"),
                    perform(() -> {
                        if (!q.buildStall(p)) p.sendMessage("You need 2 planks to be able to build this.");
                    }),
                    me("The stall's all built!"),
                    say(COCOA_BUNNY, "Wow, it looks amazing! The pastel ribbons are a nice touch."),
                    me("We'd best start handing out some samples."),
                    act(() -> q.flag(p, BUILT) ? handout(p) : steps(END)));
        }
        return handout(p);
    }

    void rival(Player p, NPC n) {
        start(p, () -> steps(
                say(COCOA_BUNNY, "What are you doing? Don't let the competition know that we're here! Look around for a recipe nearby."),
                END), near(p, n));
    }

    void factoryBunny(Player p, NPC n) {
        int id = n.getId();
        start(p, () -> {
            int s = q.stage(p);
            if (id == GOOEY && s == GATHER) return marshmallows(p);
            if (s == FACTORY) return steps(say(COCOA_BUNNY, "We'll need to start with the mixing station!"), END);
            if (s == MIXED) return steps(say(COCOA_BUNNY, "You still need to mould the chocolates. Just head over to the moulding station!"), END);
            if (s == MOULDED) return steps(say(COCOA_BUNNY, "You still need to foil the chocolates. Just head over to the foiling station!"), END);
            if (s >= COMPLETE) return steps(say(id, "Feel free to look around the factory. The seasonal factory line isn't running on this world yet."), END);
            return steps(say(id, "You don't look like a bunny. So, no."),
                    box("Complete Great Egg-spectations to take part in the factory line activity."), END);
        }, near(p, n));
    }

    private List<Step> marshmallows(Player p) {
        if (q.holding(p, MARSHMALLOWS)) return steps(say(GOOEY, "You already have some! The rest are mine."), END);
        if (q.free(p) < 1) return steps(say(GOOEY, "Maybe, but you have no space in your backpack."), END);
        return steps(
                me("Hi Gooey Bunny. I don't suppose you have any marshmallows?"),
                say(GOOEY, "Who told you?"),
                me("Er... Cocoa did."),
                say(GOOEY, "Darn it, I knew my stash wasn't hidden well enough in the factory."),
                me("Well, now that I know you have them, please may I have some?"),
                say(GOOEY, "I can't say no to such a polite adventurer. Use them wisely."),
                perform(() -> {
                    if (q.giveMarshmallows(p)) p.sendMessage("Gooey Bunny hands over some fluffy marshmallows.");
                }),
                me("Thanks!"),
                END);
    }

    void eavesdrop(Player p, int objectId) {
        int bit = objectId == RECIPE_BANOFFEE ? BANOFFEE : objectId == RECIPE_ROCKY ? ROCKY : FRUIT;
        start(p, () -> {
            if (q.stage(p) != COCOA) return steps(box("Nothing interesting happens."), END);
            if (q.flag(p, bit)) return steps(
                    say(COCOA_BUNNY, "We've already learned this recipe!"),
                    me("Oh, so we have."), END);
            List<Step> scene = objectId == RECIPE_BANOFFEE ? banoffee(p) : objectId == RECIPE_ROCKY ? rocky(p) : fruit(p);
            return join(scene, steps(perform(() -> q.learn(p, bit)), END));
        }, () -> true);
    }

    private List<Step> banoffee(Player p) {
        return steps(
                me("This looks like a recipe for... banoffee chocolate?"),
                say(COCOA_BUNNY, "Let's listen in..."),
                say(LUTHAS, "Now let's slice the bananas..."),
                say(LUTHAS, "Yes, let's pour in the caramel before it hardens."),
                say(LUTHAS, "And there we go! An exemplary pot of banoffee chocolate."),
                say(COCOA_BUNNY, "Caramel and banana! Who'd have thought?"),
                me("Now there's a foolproof combination."),
                act(() -> q.flag(p, ROCKY) && q.flag(p, FRUIT)
                        ? steps(say(COCOA_BUNNY, "That seems like all of the recipes!"))
                        : steps(say(COCOA_BUNNY, "Onto the next!"))));
    }

    private List<Step> rocky(Player p) {
        return steps(
                me("Rocky road? What's even in this?"),
                say(COCOA_BUNNY, "Hopefully not rocks. Or roads, for that matter."),
                say(DROGO, "We'll need biscuits, and marshmallows."),
                say(DROGO, "This could give even the Easter Bunny a run for his money!"),
                say(COCOA_BUNNY, "Never!"),
                me("Shh!"),
                me("Biscuits and marshmallow sounds amazing!"),
                say(COCOA_BUNNY, "I agree!"),
                act(() -> (q.questFlags(p) & (BANOFFEE | FRUIT)) == (BANOFFEE | FRUIT)
                        ? steps(say(COCOA_BUNNY, "That seems like all of the recipes!"))
                        : steps(say(COCOA_BUNNY, "Now let's continue on our search for more chocolate recipes."))));
    }

    private List<Step> fruit(Player p) {
        return steps(
                say(COCOA_BUNNY, "Hmm... 'Fruit and nut'? Fruit like pineapple? Or redberries?"),
                me("I'm not sure. Let's find out..."),
                say(GHOTISTIX, "The nuttiness of the nuts, perfectly balanced with the mild tartness of the dried grapes."),
                say(COCOA_BUNNY, "Dried grapes? I don't think this recipe will be for me."),
                act(() -> q.flag(p, BANOFFEE) && q.flag(p, ROCKY)
                        ? steps(say(COCOA_BUNNY, "That seems like all of the recipes!"))
                        : steps(me("Let's go and find another one."))));
    }

    void mix(Player p) {
        start(p, () -> {
            int s = q.stage(p);
            if (s < FACTORY) return steps(say(COCOA_BUNNY, "You'll need to start by mixing the chocolate, not yet - we still have ingredients to gather."), END);
            if (s > FACTORY) return steps(say(COCOA_BUNNY, "You've already mixed the chocolate."), END);
            return steps(
                    say(COCOA_BUNNY, "Welcome to the Egg Plant! My uncle's pride and joy."),
                    me("So how do I work these machines?"),
                    say(COCOA_BUNNY, "We'll need to start with the mixing station!"),
                    say(STEWY, "The mixing station mixes all the ingredients evenly together."),
                    say(STEWY, "Seeing as the order came from the big bunny himself, I'll let you make your three chocolate batches at the same time."),
                    box("You finish mixing the banana and caramel together, to make banoffee chocolate."),
                    box("You finish mixing the nuts and dried grapes together, to make fruit and nut chocolate."),
                    box("You finish mixing the biscuits and marshmallows together, to make rocky road chocolate."),
                    say(COCOA_BUNNY, "Now that the mixing is done, it's time to move on to the moulding station!"),
                    perform(() -> q.markMixed(p)),
                    END);
        }, () -> true);
    }

    void mould(Player p) {
        start(p, () -> {
            int s = q.stage(p);
            if (s < MIXED) return steps(say(COCOA_BUNNY, "You'll need to start by mixing the chocolate, not moulding it!"), END);
            if (s > MIXED) return steps(say(COCOA_BUNNY, "You've already moulded the chocolates!"), END);
            return steps(
                    say(COCOA_BUNNY, "The next step is moulding our chocolate into some fun shapes!"),
                    say(GOOEY, "The moulding station can shape your chocolate into eggs, bunnies, or bars!"),
                    say(COCOA_BUNNY, "I think we'll just want to go with plain old bars for our sample."),
                    me("Aw."),
                    say(GOOEY, "Got it! Station set to bars."),
                    box("You finish moulding the banoffee chocolate into the shape of a chocolate bar."),
                    box("You finish moulding the fruit and nut chocolate, ensuring each cube is exactly shaped."),
                    box("You finish moulding the rocky road chocolate, making sure to wipe away any excess."),
                    say(COCOA_BUNNY, "Right, nearly there! Lastly, we'll want to move on to the foiling station."),
                    perform(() -> q.markMoulded(p)),
                    END);
        }, () -> true);
    }

    void foil(Player p) {
        start(p, () -> {
            int s = q.stage(p);
            if (s < MOULDED) return steps(say(COCOA_BUNNY, s < MIXED
                    ? "You'll need to start by mixing the chocolate, not foiling it!"
                    : "You'll need to mould the chocolate next, not foil it!"), END);
            if (s > MOULDED) return steps(say(COCOA_BUNNY, "You've already foiled the chocolates."), END);
            return steps(
                    say(COCOA_BUNNY, "Our chocolate wouldn't be complete without a lovely layer of foil on top."),
                    say(CHEWY, "The foiling station can cover your chocolate in pink, yellow, or blue foil."),
                    say(COCOA_BUNNY, "What colour foil should we use, " + name(p) + "?"),
                    menu("Select an Option", labels("Pink foil.", "Yellow foil.", "Blue foil."),
                            colorBranch(p, FOIL_PINK, "Pink foil, please!", "My favourite colour! Good choice."),
                            colorBranch(p, FOIL_YELLOW, "Yellow foil, please!", null),
                            colorBranch(p, FOIL_BLUE, "Blue foil, please!", null)),
                    END);
        }, () -> true);
    }

    private List<Step> colorBranch(Player p, int color, String mine, String cocoaExtra) {
        String word = foilName(color);
        List<Step> lines = steps(
                me(mine),
                cocoaExtra == null ? say(COCOA_BUNNY, "Can you set the station to " + word + " please, Chewy?")
                        : say(COCOA_BUNNY, cocoaExtra),
                say(CHEWY, "Done, and done! You're all good to go, " + name(p) + "."),
                box("You finish foiling the banoffee chocolate, in a lovely " + word + " foil."),
                box("You finish foiling the fruit and nut chocolate, in a vibrant " + word + " foil."),
                box("You finish foiling the rocky road chocolate, in a shiny " + word + " foil."),
                act(() -> {
                    if (q.free(p) < 3) return steps(
                            say(COCOA_BUNNY, "We've made all the chocolate! But you need 3 free spaces in your backpack for them."), END);
                    if (!q.grantChocolates(p, color)) return steps(
                            say(COCOA_BUNNY, "We've made all the chocolate! But you need 3 free spaces in your backpack for them."), END);
                    return steps(say(COCOA_BUNNY, "And that's our chocolate samples all made! We should hand them over to Uncle."), END);
                }));
        return lines;
    }

    private List<Step> handout(Player p) {
        return steps(
                say(COCOA_BUNNY, "Get your chocolate here! Come get your chocolate!"),
                me("Official products of the Easter Bunny!"),
                say(EASTER, "What's this for?"),
                me("We're offering free samples of the Easter Bunny's new range of chocolate. Banoffee, fruit and nut, or rocky road."),
                box("Do you have an option without caramel in it? Caramel glues my teeth together for days!"),
                menu("Do you have an option without caramel in it?", labels(
                        "Offer banoffee chocolate.",
                        "Offer fruit and nut chocolate.",
                        "Offer rocky road chocolate."),
                        steps(me("May I suggest the banoffee chocolate?"),
                                box("I can see the caramel oozing right out of it!"),
                                act(() -> handout(p))),
                        steps(me("May I suggest the fruit and nut chocolate?")),
                        steps(me("May I suggest the rocky road chocolate."))),
                box("The man munches away. This tastes amazing, it's so innovative!"),
                say(COCOA_BUNNY, "We're off to a good start!"),
                box("A woman takes the rocky road. What a crunch! And the marshmallow is like biting into a cloud!"),
                me("It's looking promising!"),
                box("This fruit and nut chocolate sounds exciting! Hmm... I think it would be better if it was less juicy."),
                menu("I think it would be better if it was less juicy.", labels(
                        "Offer a sample with more dried grapes in it.",
                        "Offer a sample with less dried grapes in it.",
                        "Offer a sample with more nuts in it.",
                        "Offer a sample with less nuts in it."),
                        steps(me("Try this sample, it has more dried grapes in it."),
                                box("This is more juicy!"),
                                act(() -> fromSecondMan(p))),
                        steps(me("Try this sample, it has less dried grapes in it.")),
                        steps(me("Try this sample, it has more nuts in it."),
                                box("This isn't less juicy?"),
                                act(() -> fromSecondMan(p))),
                        steps(me("Try this sample, it has less nuts in it."),
                                box("This isn't less juicy?"),
                                act(() -> fromSecondMan(p)))),
                box("Wonderful! That's the ticket! A flawless ratio of dried grapes to nuts."),
                act(() -> afterSecond(p)));
    }

    /** Restart from the second patron if a wrong sample was offered. */
    private List<Step> fromSecondMan(Player p) {
        return steps(
                box("This fruit and nut chocolate sounds exciting! Hmm... I think it would be better if it was less juicy."),
                menu("I think it would be better if it was less juicy.", labels(
                        "Offer a sample with more dried grapes in it.",
                        "Offer a sample with less dried grapes in it.",
                        "Offer a sample with more nuts in it.",
                        "Offer a sample with less nuts in it."),
                        steps(me("Try this sample, it has more dried grapes in it."), box("This is more juicy!"), act(() -> fromSecondMan(p))),
                        steps(me("Try this sample, it has less dried grapes in it.")),
                        steps(me("Try this sample, it has more nuts in it."), box("This isn't less juicy?"), act(() -> fromSecondMan(p))),
                        steps(me("Try this sample, it has less nuts in it."), box("This isn't less juicy?"), act(() -> fromSecondMan(p)))),
                box("Wonderful! That's the ticket! A flawless ratio of dried grapes to nuts."),
                act(() -> afterSecond(p)));
    }

    private List<Step> afterSecond(Player p) {
        return steps(
                box("A third man tries the fruit and nut. Are these grapes dried? They're absolutely disgusting!"),
                me("Oh well, can't please everyone I suppose."),
                box("Bananas are my favourite food. Banana bread, banana splits, banana pizza, I can't get enough of it!"),
                menu("Bananas are my favourite food.", labels(
                        "Offer banoffee chocolate.",
                        "Offer fruit and nut chocolate.",
                        "Offer rocky road chocolate."),
                        steps(me("In that case, you should try the banoffee chocolate.")),
                        steps(me("In that case, you should try the fruit and nut chocolate."),
                                box("I don't see any banana in this. Just some grapes."),
                                act(() -> afterSecond(p))),
                        steps(me("In that case, you should try the rocky road chocolate."),
                                box("I don't see any banana in this."),
                                act(() -> afterSecond(p)))),
                box("Banana chocolate?! I never would have thought this possible! Thank you, I'll recommend this to all my friends!"),
                me("That seems like a good place to call it."),
                say(COCOA_BUNNY, "An 80% satisfaction rate is nothing to sniff at! Uncle will be pleased."),
                me("Let's go and tell him the good news!"),
                say(COCOA_BUNNY, "We should return to my uncle in the Blooming Burrow and let him know the good news!"),
                perform(() -> q.finishHandout(p)),
                END);
    }
}
