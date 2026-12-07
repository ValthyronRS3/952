package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static com.rs.game.player.client.Native950QMythsOfTheWhiteLands.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Myths of the White Lands conversations, from Transcript:Myths of the White Lands (read 29 Oct 2026).
 * Snow-imp chatheads use cache ids 8536, 8537 and 8538; the client still titles them "Snow imp".
 */
final class Native950QMythsOfTheWhiteLandsDialogue {
    private final Native950QMythsOfTheWhiteLands q;
    Native950QMythsOfTheWhiteLandsDialogue(Native950QMythsOfTheWhiteLands q) { this.q = q; }

    private static void start(Player p, Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static boolean male(Player p) { return p.getAppearence() == null || p.getAppearence().isMale(); }

    void jack(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        if (!q.valid(p)) {
            start(p, () -> steps(box("This saved quest state is not supported by the current quest implementation.")), guard);
            return;
        }
        start(p, () -> jackScript(p, n, guard), guard);
    }

    private List<Step> jackScript(Player p, NPC n, BooleanSupplier guard) {
        int stage = q.stage(p);
        if (stage == 0) return offer(p);
        if (stage >= COMPLETE) return after(p, n, guard);
        if (stage == ENCHANTED) return handIn(p, guard);
        return steps(say(JACK, "Aha, you're back. How can I help you?"),
                menu("Select an Option", labels("About the Land of Snow.", "Nothing."),
                        steps(say(JACK, "Have you found those precious stones yet?"), questions(p)),
                        steps(END)));
    }

    private List<Step> offer(Player p) {
        return steps(
                say(JACK, "Aha, you're back. Do you have a query about the Tasks in the Lumbridge set? Or, perhaps I know of a quest that might interest you."),
                me("You mentioned a quest?"),
                say(JACK, "Ah, spiffing. I can see the exploring fibre in you!"),
                me("Er..."),
                say(JACK, "Oh, that exploring flame in your eyes! Just like me in my young days - eager to discover and take on new challenges, eh?"),
                me("Um... so you're going to give me a quest?"),
                say(JACK, "A quest? But indeed! A tale of riches is what you need, what?"),
                me("Is it?"),
                say(JACK, "Yes, and I have just the thing. A snow imp wandered through my door one day and I, curious about foreign lands, as every good explorer should be, asked him for tales of his homeland."),
                me("And?"),
                say(JACK, "What a tale! He told me of priceless riches and knowledge hidden in the frozen caves of the Land of Snow; he also mentioned dark sleek stones protected by a fearsome creature. Apparently they are very precious, and would make a fine addition to any explorer's collection. So, what do you say, chum? Will you get those precious stones for me?"),
                accept(p, KEY, "Myths of the White Lands",
                        steps(say(JACK, "Splendid! Now, do you have any questions?"), questions(p)),
                        steps(say(JACK, "Oh, don't underestimate yourself. Do come back if you change your mind, eh?"))));
    }

    private Step questions(Player p) {
        return menu("Select an Option", labels("How do I get to the Land of Snow?", "Are there any rewards?", "How do you know the imp's tale is true?", "Actually, never mind."),
                steps(say(JACK, "Ah, a good question indeed! I have an acquaintance who now lives in the Wizards' Tower. He's called Isidor. He'll take you there as long as you give him the teleport phrase, but you'll have to remind him everytime. The poor chap has a memory like a sieve! That's what you get for experimenting with magic all day, eh?"),
                        me("What teleport phrase?"),
                        say(JACK, "Oh, yes, of course. \"" + PHRASE + "\". That's what the snow imp said."),
                        act(() -> steps(questions(p)))),
                steps(say(JACK, "Yes, indeed. I have a whole pile of old lamps I got from a certain Ali. I can probably give you one if you're into antiques."),
                        me("Is that all? For stones so precious?"),
                        say(JACK, "We'll see, once I see how valuable they are - if you do manage to find them."),
                        act(() -> steps(questions(p)))),
                steps(say(JACK, "Ah, I could see the truthfulness in his eyes - plus he explained how to get to the place. If the place exists, so must the riches. Could it have been greed in his eyes? Well, if it was greed, then those riches are definitely valuable. Bring them back, eh?"),
                        act(() -> steps(questions(p)))),
                steps(END));
    }

    private List<Step> handIn(Player p, BooleanSupplier guard) {
        if (!Native950QuestExchange.ordinaryHeld(p, ENCHANTED_ITEM, 1))
            return steps(say(JACK, "Aha, you're back. How can I help you?"),
                    say(JACK, "The stones need to be in your backpack if I'm to have a look at them."), END);
        return steps(say(JACK, "Aha, you're back. How can I help you?"),
                menu("Select an Option", labels("About Myths of the White Lands...", "Nothing."),
                        steps(say(JACK, "Aha! Welcome back. Have you found the stones?"),
                                me("I have indeed! Look at them!"),
                                say(JACK, "They look fascinating! They're very cold, too."),
                                menu("Select an Option", labels("Tell the truth about what the stones are.", "Carry on with the imps' prank."),
                                        truth(p, guard), prank(p, guard))),
                        steps(END)));
    }

    private List<Step> truth(Player p, BooleanSupplier guard) {
        return steps(me("That's because they're still frozen. When exiting the cave with them, I met some of the snow imps. They told me what the stones really are."),
                say(JACK, "Oh! What's that?"),
                me("Yeti dung. The imps were playing a prank on you. Apparently, once thawed, these things smell horrendously."),
                say(JACK, "I'm flabbergasted. Why would they do such a thing?"),
                me("They consider you greedy, nosy and annoying, and thought you needed a good lesson."),
                say(JACK, "Haha! I suppose it's true! Thanks for the heads-up, chum. I'll see what I can do with these things. Here, have this old lamp. The dung may still be valuable. I'll investigate!"),
                me("Glad to see you're taking it lightly."),
                act(() -> q.finish(p, true) ? steps(END) : steps(box("You need the enchanted stones in your backpack."))));
    }

    private List<Step> prank(Player p, BooleanSupplier guard) {
        return steps(say(JACK, "Oh! Flabbergasting!"),
                me("I just remembered, I must be off. I'm late for a...very important event. Somewhere else. Did you mention a reward?"),
                say(JACK, "Yes, indeed! Please take this old lamp. I'll study the stones and, if they are valuable, I might have more rewards for you!"),
                act(() -> q.finish(p, false) ? steps(END) : steps(box("You need the enchanted stones in your backpack."))));
    }

    private List<Step> after(Player p, NPC n, BooleanSupplier guard) {
        if (Native950QuestRewards.owed(p, q))
            return steps(say(JACK, "Aha, you're back. How can I help you?"),
                    act(() -> Native950QuestRewards.claim(p, q, REWARD, guard) ? steps(say(JACK, "Here, have this old lamp.")) : steps(box(q.rewards(p)))),
                    END);
        String what = (q.questFlags(p) & TRUTH_TOLD) != 0 ? "dung" : "stones";
        if ((q.questFlags(p) & COINS_CLAIMED) != 0) return flavour(p);
        if (q.waiting(p))
            return steps(say(JACK, "Aha, you're back. How can I help you?"),
                    menu("Select an Option", labels("About Myths of the White Lands...", "Nothing."),
                            steps(say(JACK, "Eh, I haven't made any progress with the " + what + ". Please come back later.")),
                            steps(END)));
        return steps(say(JACK, "Aha, you're back. How can I help you?"),
                menu("Select an Option", labels("About Myths of the White Lands...", "Nothing."),
                        steps(say(JACK, "Eh, I've got good news! While you were gone, I managed to sell the " + what + " to a wandering witch for a goodly sum! She said it was a key ingredient in some very advanced ancient potions."),
                                me("Really?"),
                                act(() -> q.giveCoins(p)
                                        ? steps(say(JACK, "Yes indeed! I've kept some of the money for you. There you go."), me("Thank you."))
                                        : steps(box("You need room in your backpack for the coins.")))),
                        steps(END)));
    }

    private List<Step> flavour(Player p) {
        List<Step> lines = steps(say(JACK, "Aha, you're back. How can I help you?"),
                menu("Select an Option", labels("About Myths of the White Lands...", "Nothing."),
                        join(steps(say(JACK, "I've been to that ice cave the snow imp mentioned. Sliding is great fun! You should go back there sometime."),
                                say(JACK, "Oh, and I made a fascinating discovery! In some places, there are paintings on the walls that appear to have been made by a primitive civilisation!")),
                                (q.questFlags(p) & PIPE_STUDY) != 0
                                        ? steps(me("I know the ones you mean. They're how I figured out how to defeat the yeti. I also found some more in other rooms."),
                                        say(JACK, "From the sound of it, there's just one you haven't seen."))
                                        : steps(END)),
                        steps(END)));
        return lines;
    }

    void isidor(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        if (!q.valid(p)) {
            start(p, () -> steps(box("This saved quest state is not supported by the current quest implementation.")), guard);
            return;
        }
        start(p, () -> isidorScript(p), guard);
    }

    private List<Step> isidorScript(Player p) {
        if (q.stage(p) < STARTED)
            return steps(say(ISIDOR, "Oh, hello there! Can I do anything for you?"),
                    menu("Select an Option", labels("What do you do?", "Never mind."),
                            wizardWork(), steps(END)));
        return steps(say(ISIDOR, "Oh, hello there! Can I do anything for you?"),
                menu("Select an Option", labels("What do you do?", "I'm a friend of Explorer Jack and need teleporting somewhere. The phrase is '" + PHRASE + "'. Could you help me, please?", "Never mind."),
                        wizardWork(),
                        steps(say(ISIDOR, "Oh, very well then! Here you go... Ectossum glissendo!"),
                                act(() -> { q.toSnow(p); return steps(END); })),
                        steps(END)));
    }

    private List<Step> wizardWork() {
        return steps(say(ISIDOR, "I'm a wizard, obviously. I work on portals and teleportation."),
                menu("Select an Option", labels("Can you teleport me anywhere?", "Never mind."),
                        steps(say(ISIDOR, "In theory I could, if I had a precise means of fixing the destination - a teleport phrase, for example. Right now I'm working on something else, though.")),
                        steps(END)));
    }

    void imps(Player p, NPC n) {
        BooleanSupplier guard = () -> q.valid(p) && q.stage(p) == STONES && (n == null ? p.withinDistance(CAVE_OUT, 6) : Native950QuestReach.nearNpc(p, n));
        if (!q.valid(p) || q.stage(p) != STONES) return;
        String he = male(p) ? "he" : "she";
        start(p, () -> steps(
                say(BENNY, "Hey, guys, there " + he + " is!"),
                say(MARIUS, "Yer right! What's that in yer bag?"),
                say(MARVIN, "I know!"),
                me("What's going on here?"),
                say(MARVIN, "We pranked ya!"),
                say(MARIUS, "It's quite funny."),
                say(BENNY, "Haha!"),
                me("Wait a second. Who are you?"),
                say(MARIUS, "We's snow imps!"),
                say(BENNY, "Marius 'ere got questioned by a nosy, greedy and generally annoying explorer when we was on mission in RuneScape."),
                say(MARVIN, "I's teching 'im a lesson: ye don't bovver snow imps!"),
                say(MARIUS, "I told the explorer about very valuable riches here in the Land of Snow."),
                say(MARVIN, "But, in fact, the riches are just yeti dung!"),
                me("Eeeewwww! Gross!"),
                say(MARVIN, "They's all right now, but let them thaw and it will be worst smell ever. Haha!"),
                say(BENNY, "He sent ya though, and yer not so annoying."),
                me("Er, thanks, I guess."),
                say(MARIUS, "So, we's telling ya the truth. Also, we help ya; otherwise, it's you who'll smell! 'E smells already, tho."),
                me("Oi!"),
                say(BENNY, "We's gonna enchant the dung so it only thaws when ya give it to someone else, and so ya can teleport with it."),
                say(MARIUS, "'Cause, if you try ta teleport outta here without it being enchanted, at best it won't let you, and at worst it'll vanish! Weird stuff, yeti dung."),
                act(() -> q.enchant(p) ? null : steps(box("The stones need to be in your backpack."))),
                say(MARIUS, "There ya go! Teach that explorer a good lesson.")), guard);
    }
}
