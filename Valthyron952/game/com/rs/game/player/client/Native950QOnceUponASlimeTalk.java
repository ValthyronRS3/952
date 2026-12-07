package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QOnceUponASlime.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Once Upon a Slime - Peter, Thessalia, Eva, King and Queen Slime. */
final class Native950QOnceUponASlimeTalk {
    private final Native950QOnceUponASlime q;

    Native950QOnceUponASlimeTalk(Native950QOnceUponASlime q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }

    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    void peter(Player p, NPC n) {
        start(p, () -> peterScript(p, n.getId()), near(p, n));
    }

    private List<Step> peterScript(Player p, int id) {
        int s = q.stage(p);
        if (s >= COMPLETE) return postPeter(p, id);
        if (s == STARTED && q.flag(p, SLIMED)) return finish(p, id);
        if (s == STARTED && q.flag(p, SHRUNK) && backpack(p, TOP_HAT) && !q.flag(p, HAT_GIVEN)) return handHat(p, id);
        if (s == STARTED && q.flag(p, GIANT) && !q.flag(p, TOO_BIG)) return tooBig(p, id);
        if (s == STARTED && q.flag(p, HAT_GIVEN) && !q.flag(p, HAS_BUCKET)) return bucketHint(p, id);
        if (s == STARTED && q.flag(p, POKED) && !q.flag(p, PURPLE)) return cauldronHint(p, id);
        if (s == STARTED) return midPeter(p, id);
        return offer(p, id);
    }

    private List<Step> offer(Player p, int id) {
        return steps(
                say(id, "King Slime has returned to Rimmington, and the Queen is not impressed. I need your help before things get sticky."),
                menu("Select an Option", labels(
                        "Yes, I'll help.",
                        "No, not right now."),
                        steps(me("Yes, I'll help."),
                                accept(p, KEY, "Once Upon a Slime",
                                        steps(say(id, "Thank you! First I need a top hat fit for a king - Thessalia in Varrock makes fine hats."),
                                                say(id, "I'll wait here while you sort that out."),
                                                perform(() -> q.refreshGuide(p)),
                                                END),
                                        steps(me("On second thought..."),
                                                say(id, "Come back if you change your mind."), END))),
                        steps(me("No, not right now."),
                                say(id, "Come back if you change your mind."), END)));
    }

    private List<Step> midPeter(Player p, int id) {
        return steps(
                say(id, "Any luck with that top hat?"),
                me("I'm still working on it."),
                say(id, "King Slime is waiting."), END);
    }

    private List<Step> tooBig(Player p, int id) {
        return steps(
                me("Thessalia made this top hat for you."),
                box("You show Peter the giant top hat."),
                say(id, "That's enormous! No king could wear that. Ask Thessalia if she can do anything about the size."),
                perform(() -> q.noteTooBig(p)),
                END);
    }

    private List<Step> handHat(Player p, int id) {
        return steps(
                me("I have a top hat for you."),
                box("You hand Peter the top hat."),
                perform(() -> {
                    if (!q.handHat(p)) p.sendMessage("Peter can't take that hat right now.");
                }),
                say(id, "Perfect! I'll give it to King Slime."),
                say(id, "Hmm. Queen Slime doesn't look very impressed. Maybe she needs cheering up?"),
                say(id, "Try poking the Queen - gently! - and see if you can get something useful from her."),
                perform(() -> q.refreshGuide(p)),
                END);
    }

    private List<Step> bucketHint(Player p, int id) {
        return steps(
                me("What should I do about the Queen?"),
                say(id, "Take this bucket and fill it with purple goop from Hetty's cauldron. Then we'll slime King Slime properly!"),
                perform(() -> q.giveEmptyBucket(p)),
                box("Peter gives you an empty bucket."),
                END);
    }

    private List<Step> cauldronHint(Player p, int id) {
        return steps(
                me("I've got pink goop from the Queen."),
                say(id, "Good! Now fill your bucket at Hetty's cauldron and use the purple goop on King Slime."),
                END);
    }

    private List<Step> finish(Player p, int id) {
        return steps(
                me("I've slimed King Slime!"),
                say(id, "Splendid! The Queen looks much happier now. Here - take these rewards for your help."),
                perform(() -> q.finish(p)),
                END);
    }

    private List<Step> postPeter(Player p, int id) {
        return steps(
                say(id, "Thanks again for helping King Slime look his best."),
                END);
    }

    void thessalia(Player p, NPC n) {
        start(p, () -> thessaliaScript(p, n.getId()), near(p, n));
    }

    private List<Step> thessaliaScript(Player p, int id) {
        if (q.flag(p, TOO_BIG) && !q.flag(p, EVA))
            return steps(
                    me("The hat you made is too big."),
                    say(id, "I'm sorry, but I only know how to make giant top hats! Eva in south-east Varrock has a shrinking machine - she might help."),
                    perform(() -> q.refreshGuide(p)),
                    END);
        if (!q.flag(p, GIANT) && !q.flag(p, SHRUNK))
            return steps(
                    me("Ask about a top hat for Peter."),
                    say(id, "A top hat for Peter? Of course - one giant top hat, coming up!"),
                    perform(() -> {
                        if (!q.giveGiantHat(p)) p.sendMessage("Thessalia can't give you the hat right now.");
                    }),
                    box("Thessalia gives you a giant top hat."),
                    perform(() -> q.refreshGuide(p)),
                    END);
        return steps(
                say(id, "I hope that hat fits!"),
                END);
    }

    void eva(Player p, NPC n) {
        start(p, () -> evaScript(p), near(p, n));
    }

    private List<Step> evaScript(Player p) {
        if (q.stage(p) >= COMPLETE && !q.flag(p, OVERRIDE))
            return steps(
                    me("Do you have anything for me?"),
                    say(EVA_NPC, "King Slime's wardrobe could use a crown. Take this top hat override - you've earned it."),
                    perform(() -> q.claimOverride(p)),
                    box("Eva gives you King Slime's Top Hat."),
                    END);
        return steps(
                me("Peter needs a smaller hat."),
                say(EVA_NPC, "Bring the giant hat to my shrinking machine and spell SHRINK on the control panel."),
                perform(() -> q.allowEva(p)),
                say(EVA_NPC, "Select: Silver, Hot, Red, Increase, No, then KSL."),
                perform(() -> q.refreshGuide(p)),
                END);
    }

    void pokeQueen(Player p, NPC n) {
        start(p, () -> pokeScript(p), near(p, n));
    }

    private List<Step> pokeScript(Player p) {
        return steps(
                perform(() -> {
                    if (!q.pokeQueen(p)) p.sendMessage("You can't poke the Queen right now.");
                }),
                box("The Queen Slime wobbles and leaves some pink goop behind."),
                say(QUEEN, "..."),
                perform(() -> q.refreshGuide(p)),
                END);
    }

    void queenTalk(Player p, NPC n) {
        start(p, () -> steps(say(QUEEN, "The Queen Slime ignores you."), END), near(p, n));
    }

    void king(Player p, NPC n) {
        start(p, () -> steps(say(KING, "King Slime rumbles contentedly."), END), near(p, n));
    }

    void shrinkMachine(Player p, com.rs.game.WorldObject o) {
        start(p, () -> shrinkScript(p), () -> q.at(p, STARTED) && q.flag(p, EVA) && q.flag(p, GIANT)
                && Native950QuestReach.beside(p, o));
    }

    private List<Step> shrinkScript(Player p) {
        return steps(
                box("You operate the shrinking machine. Spell SHRINK on the panel."),
                menu("Select a letter", labels("Silver", "Sodium", "Steel"),
                        steps(me("Silver."),
                                menu("Select a letter", labels("Helium", "Hydrogen", "Hot"),
                                        join(steps(me("Helium.")), wrongShrink(p)),
                                        join(steps(me("Hydrogen.")), wrongShrink(p)),
                                        steps(me("Hot."),
                                                menu("Select a letter", labels("Red", "Rubidium", "Rhenium"),
                                                        steps(me("Red."),
                                                                menu("Select a letter", labels("Indium", "Increase", "Iron"),
                                                                        join(steps(me("Indium.")), wrongShrink(p)),
                                                                        steps(me("Increase."),
                                                                                menu("Select a letter", labels("Neon", "No", "Nickel"),
                                                                                        join(steps(me("Neon.")), wrongShrink(p)),
                                                                                        steps(me("No."),
                                                                                                menu("Select a letter", labels("KSL", "Krypton", "Kelvin"),
                                                                                                        join(steps(me("KSL.")), shrinkDone(p)),
                                                                                                        join(steps(me("Krypton.")), wrongShrink(p)),
                                                                                                        join(steps(me("Kelvin.")), wrongShrink(p)))),
                                                                                        join(steps(me("Nickel.")), wrongShrink(p)))),
                                                                        join(steps(me("Iron.")), wrongShrink(p)))),
                                                        join(steps(me("Rubidium.")), wrongShrink(p)),
                                                        join(steps(me("Rhenium.")), wrongShrink(p)))))),
                        join(steps(me("Sodium.")), wrongShrink(p)),
                        join(steps(me("Steel.")), wrongShrink(p))));
    }

    private List<Step> shrinkDone(Player p) {
        return steps(
                perform(() -> {
                    if (!q.shrinkHat(p)) p.sendMessage("You need the giant top hat in your backpack.");
                }),
                box("The machine shrinks the giant top hat into a regular top hat."),
                perform(() -> q.refreshGuide(p)),
                END);
    }

    private List<Step> wrongShrink(Player p) {
        return steps(
                box("The machine whirs angrily and resets."),
                END);
    }
}
