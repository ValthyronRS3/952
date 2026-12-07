package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QPurpleCat.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Purple Cat - Wendy and Lottie, from Transcript:Purple Cat (miniquest). */
final class Native950QPurpleCatTalk {
    private final Native950QPurpleCat q;

    Native950QPurpleCatTalk(Native950QPurpleCat q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }

    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    void wendy(Player p, NPC n) {
        start(p, () -> wendyScript(p, n.getId()), near(p, n));
    }

    private List<Step> wendyScript(Player p, int id) {
        int s = q.stage(p);
        if (s >= COMPLETE) return postQuest(p, id);
        if (s == STARTED && backpack(p, UNGUENT)) return deliver(p, id);
        if (s == STARTED) return remind(p, id);
        return offer(p, id);
    }

    private List<Step> offer(Player p, int id) {
        return steps(
                say(id, "Oh, hello."),
                me("Have you seen that purple cat wandering around?"),
                say(id, "Why, yes, I'm quite pleased actually - that was an experiment of mine."),
                me("You can make purple cats?"),
                say(id, "Well, no, but I can make cats purple."),
                menu("Select an Option", labels(
                        "Can you make anything else purple?",
                        "If I brought you a cat, could you make it purple?",
                        "Hmm, that's nice for you."),
                        steps(me("Can you make anything else purple?"),
                                say(id, "Um... Errr... Hum... No, I don't think so. Just cats."), END),
                        steps(me("If I brought you a cat, could you make it purple?"),
                                say(id, "I should think so, but I'm all out of magic unguent. I'd need some more to complete the spell...but, if you brought me some unguent and a cat, I can't see what could go wrong."),
                                accept(p, KEY, "Purple Cat (miniquest)",
                                        steps(me("So, where can I get this unguent, then?"),
                                                say(id, "My friend Lottie should know - we started our training together. Last I heard, she was studying in Port Sarim as Betty's apprentice."),
                                                me("Thanks, I'll keep that in mind."),
                                                perform(() -> q.refreshGuide(p))),
                                        steps(me("Thanks, I'll keep that in mind."), END))),
                        steps(me("Hmm, that's nice for you."),
                                say(id, "Well, it's not the most useful skill, but at least it's something."), END)));
    }

    private List<Step> remind(Player p, int id) {
        return steps(
                say(id, "Oh, hello."),
                me("Can you remind me how I can get a purple cat?"),
                say(id, "Of course. All you need to do is bring me your cat and some magic unguent. My friend Lottie should know where you can get some unguent. Last I heard, she was studying in Port Sarim as Betty's apprentice."),
                me("Okay, thanks."),
                END);
    }

    private List<Step> deliver(Player p, int id) {
        return steps(
                say(id, "Oh, hello."),
                me("I have some magic unguent for you!"),
                say(id, "Oh, thank you so much! That is exactly what I need for my cat enchantments! If you ever want a cat turning purple, just bring her to me."),
                perform(() -> {
                    if (!q.finish(p)) p.sendMessage("Wendy can't take that unguent right now.");
                }),
                END);
    }

    private List<Step> postQuest(Player p, int id) {
        return steps(
                say(id, "Oh, hello."),
                me("Let's talk about purple cats."),
                menu("Select an Option", labels(
                        "Can you make my cat purple?",
                        "Can you remove the purple from a cat?"),
                        steps(me("Can you make my cat purple?"), act(() -> dyeAdvice(p, id))),
                        steps(me("Can you remove the purple from a cat?"),
                                say(id, "I'm afraid that once the spell is cast, it's cast for good. I haven't figured out how to undo the purple yet."),
                                me("Ah, right. Hmm."), END)));
    }

    private List<Step> dyeAdvice(Player p, int id) {
        if (hasDyeableCat(p))
            return steps(say(id, "Of course. Just hand your cat to me so that I can take a closer look."), END);
        return steps(say(id, "Of course. Just bring your cat to me and let me hold her for a moment. I'll sort her out in no time."), END);
    }

    private static boolean hasDyeableCat(Player p) {
        for (int id : NORMAL_KITTENS) if (backpack(p, id)) return true;
        for (int id : NORMAL_CATS) if (backpack(p, id)) return true;
        for (int id : NORMAL_OVERGROWN) if (backpack(p, id)) return true;
        for (int id : NORMAL_LAZY) if (backpack(p, id)) return true;
        for (int id : NORMAL_WILY) if (backpack(p, id)) return true;
        return false;
    }

    void dyeCat(Player p, NPC n, int itemId) {
        start(p, () -> dyeScript(p, n.getId(), itemId), near(p, n));
    }

    private List<Step> dyeScript(Player p, int id, int itemId) {
        return steps(
                me("Could you make this cat purple for me?"),
                say(id, "I can, but I should warn you: I can make cats purple, but I don't know how to change them back. It's a permanent change! Is that okay?"),
                menu("Select an Option", labels(
                        "Yes, please make my cat permanently purple.",
                        "No, I think I'll hold off for the time being."),
                        steps(me("Yes, please make my cat permanently purple."),
                                perform(() -> {
                                    if (!q.dye(p, itemId)) p.sendMessage("Wendy can't dye that cat right now.");
                                }),
                                say(id, "There you go! Oh, such a beautiful colour."),
                                me("Thank you."), END),
                        steps(me("No, I think I'll hold off for the time being."),
                                say(id, "Okay. If you change your mind, let me know."), END)));
    }

    void lottie(Player p, NPC n) {
        start(p, () -> lottieScript(p), near(p, n));
    }

    private List<Step> lottieScript(Player p) {
        if (Native950QuestExchange.owns(p, UNGUENT))
            return steps(
                    say(LOTTIE, "So, have you brought that unguent to Wendy yet?"),
                    me("Not quite yet."),
                    say(LOTTIE, "You'd better hurry - that girl is liable to forget who she is, let alone how to cast a complicated spell."),
                    END);
        if (Native950QPurpleCatBetty.readyForChest(p))
            return steps(
                    me("Can you remind me where I can find this magic unguent for Wendy?"),
                    say(LOTTIE, "Of course. Now that you've sorted out those animals, you should be able to find the unguent in that chest over in the corner."),
                    me("Thanks."), END);
        if (!Native950QuestExchange.owns(p, SLATE)) return lottieFirst(p);
        return lottieMenu(p);
    }

    private List<Step> lottieFirst(Player p) {
        return steps(
                me("Do you know anything about magic unguent for turning cats purple?"),
                say(LOTTIE, "Oh, you must have been talking to Wendy. What a space cadet! She couldn't cast herself out of a paper bag. In any case, if it's unguent you want, it's in the very same chest where you found Betty's wand."),
                me("Oh good, I'll just get it out, and-"),
                say(LOTTIE, "Hold it right there. You're not going to be able to open that chest until you sort out the animals again."),
                me("What? But I've already put everyone where they belong!"),
                say(LOTTIE, "Yes, but Betty is a bit paranoid about the security of her precious possessions. After you so easily got into her chest, she decided to make it a bit more difficult to unlock. Which means that, if you want that unguent, you have to put these animals back again...and, this time, you'll have to move every single animal at least once!"),
                perform(() -> {
                    Native950QPurpleCatBetty.reset(p);
                    Native950QPurpleCatBetty.giveSlate(q, p);
                    q.refreshGuide(p);
                }),
                say(LOTTIE, "First off, let me give you this magic slate. You can use it for reference, if you like. It's not necessary, but I find it helpful. Now, what can I do for you?"),
                act(() -> lottieMenu(p)));
    }

    private List<Step> lottieMenu(Player p) {
        return steps(
                menu("Select an Option", labels(
                        "Could you remind me what I should be doing?",
                        "What do these animals have to do with opening that chest?",
                        "Could you return the creatures to their original arrangement?",
                        "Can you remind me how to find the magic unguent for Wendy?"),
                        steps(me("Could you remind me what I should be doing?"),
                                say(LOTTIE, "Of course I can, though you really ought to learn to pay attention more closely. In order to open the chest that contains Betty's wand, you need to sort out the creatures in Betty's menagerie. Each creature has its own pen. All you need to do is move each creature into its own pen."),
                                me("Can't you do that for me?"),
                                say(LOTTIE, "No. Now, pay attention. These are very sensitive creatures. You absolutely cannot take a creature into a chamber where there's another creature. You can't even take a creature through the door if the chamber you are trying to enter is occupied. Nor can you hold more than one creature at a time. You need to move them one by one into empty pens. You can use the temporary holding pen in this room to help shuffle the little guys around. If you get stuck and want me to return the creatures to their original configuration, just let me know."),
                                me("Okay, sounds good. Thanks."), END),
                        steps(me("What do these animals have to do with opening that chest?"),
                                say(LOTTIE, "Well, it's extremely complicated. I'm not sure you'd be able to understand it."),
                                me("Try me."),
                                say(LOTTIE, "Well, once you've moved each creature into the correct pen, the room's energy density will be configured in such a way that you'll be able to open the chest."),
                                me("Energy density?"),
                                say(LOTTIE, "Yes, the amount of magical energy stored in this basement, per unit volume. Don't worry about the details - it's a witching thing, and it's very technical indeed."),
                                END),
                        steps(me("Could you return the creatures to their original arrangement?"), act(() -> lottieReset(p))),
                        steps(me("Can you remind me how to find the magic unguent for Wendy?"),
                                say(LOTTIE, "Of course. Just put those animals in their correct pens and you should be able to open Betty's chest."),
                                END)));
    }

    private List<Step> lottieReset(Player p) {
        if (Native950QPurpleCatBetty.untouched(p))
            return steps(say(LOTTIE, "They're exactly how they were when you first came downstairs!"), END);
        return steps(
                say(LOTTIE, "Of course! Give me a second."),
                perform(() -> Native950QPurpleCatBetty.reset(p)),
                say(LOTTIE, "There you go."),
                me("Thanks."), END);
    }

    void slate(Player p) {
        start(p, () -> steps(box(Native950QPurpleCatBetty.slate(p)), END), () -> backpack(p, SLATE));
    }

    void unguentOnLottie(Player p, NPC n) {
        start(p, () -> steps(
                say(LOTTIE, "Yes, very good. You've got the unguent. Just bring it to Wendy; I'm sure she'll sort you out with your cat enchantings."),
                END), near(p, n));
    }
}
