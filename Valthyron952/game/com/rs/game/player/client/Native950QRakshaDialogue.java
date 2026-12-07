package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.List;

import static com.rs.game.player.client.Native950QRaksha.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Transcript:Raksha, the Shadow Colossus (quest). Laniakea's other topics stay behind "Talk about something else." */
final class Native950QRakshaDialogue {
    private Native950QRakshaDialogue() { }

    static void open(Native950QRaksha q, Player p, NPC n) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> script(q, p, n), () -> Native950QuestReach.nearNpc(p, n)));
    }

    static void inside(Player p) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(Native950QRakshaDialogue::descended, () -> Native950QuestReach.ready(p)));
    }

    private static List<Step> script(Native950QRaksha q, Player p, NPC n) {
        if (n.getId() == ZAROS) return meeting(q, p, n);
        if (n.getId() == KEEPER) return q.stage(p) >= COMPLETE ? keeper(q, p, n) : meeting(q, p, n);
        int stage = q.stage(p);
        if (stage == 0) return offer(p, n);
        if (stage == OPEN) return steps(say(LANIAKEA, "I cannot enter that place. It hurts. You must go alone Player."));
        if (stage == 40) return steps(
                say(LANIAKEA, "What were you doing?"),
                me("Perks of being the World Guardian. I can open that door now."),
                say(LANIAKEA, "Go ahead, I'm right behind you."));
        return infusion();
    }

    private static List<Step> offer(Player p, NPC n) {
        return steps(
                me("What do you know about these ruins?"),
                say(LANIAKEA, "Something strange is happening here Player. The time for caution and patience is over."),
                accept(p, KEY, "Raksha, the Shadow Colossus", accepted(n), steps(me("I think I'll pass for now."))));
    }

    private static List<Step> accepted(NPC n) {
        return join(steps(
                me("What? What do you mean?"),
                say(LANIAKEA, "This morning something changed in the ruins. Listen."),
                box("You can both hear and feel a faint thrumming throughout the ruins."),
                say(LANIAKEA, "You hear it? And not just that."),
                say(LANIAKEA, "A new form of toxin has been seen leaking from inside. One even I can't tolerate."),
                say(LANIAKEA, "Worse, soon after it started, one of the archaeologists saw a floating, masked, purple figure seemingly investigating."),
                menu("Select an Option", labels("Zaros?", "Sliske?", "The Purple People Eater?"),
                        steps(say(LANIAKEA, "I think so.")),
                        steps(say(LANIAKEA, "No, I think it must be Zaros.")),
                        steps(say(LANIAKEA, "No, I think it must be Zaros."))),
                say(LANIAKEA, "I haven't witnessed him personally, but there've been reports of his presence around Anachronia over the last few months."),
                me("What does he want?"),
                say(LANIAKEA, "I don't know, but if something's going on in there I want to know what it is.")),
                questions(n));
    }

    private static List<Step> questions(NPC n) {
        return steps(menu("Select an Option",
                labels("Can't we just get in through the grating on the roof?", "Can we destroy the door with explosives?", "Can we open the door somehow?"),
                steps(me("Can't we just get in through the grating on the roof?"),
                        say(LANIAKEA, "A group of adventurers tried exactly that recently. We never heard from them again."),
                        act(Native950QRakshaDialogue::questionsAgain)),
                steps(me("Can we destroy the door with explosives?"),
                        say(LANIAKEA, "That would be my preference, but Mr Mordaut has strictly forbidden it and he is still the expedition leader."),
                        act(Native950QRakshaDialogue::questionsAgain)),
                solution()));
    }

    private static List<Step> questionsAgain() { return questions(null); }

    private static List<Step> solution() {
        return join(steps(
                me("Can we open the door somehow?"),
                say(LANIAKEA, "Yes, and quickly. We can't do anything that will damage the ruins, but this matter has the highest priority right now."),
                say(LANIAKEA, "I've been studying this door in my off time for months now, and I've nearly solved its riddle."),
                say(LANIAKEA, "It's locked magically, and I asked Charos to help me understand it.")),
                infusion());
    }

    private static List<Step> infusion() {
        return steps(
                say(LANIAKEA, "He told me that it requires an infusion of the same energy that Kerapac's device was generating to unlock."),
                say(LANIAKEA, "But you destroyed that device!"),
                me("Well, actually I may have a way. You said there's poison leaking from the ruins?"),
                say(LANIAKEA, "Yes, a blackish-purple liquid. Toxic to all life."),
                me("Give me a moment."),
                box("Siphon shadow anima from the pools around the ruins."));
    }

    private static List<Step> descended() {
        return steps(
                say(LANIAKEA, "This place... I can't..."),
                me("It's shadow anima. A massive concentration of it."),
                me("You can't survive here. Get to safety, I'll handle this."),
                say(LANIAKEA, "I'm... sorry..."));
    }

    private static List<Step> meeting(Native950QRaksha q, Player p, NPC n) {
        return join(steps(
                say(ZAROS, "World Guardian."),
                me("What is this place?"),
                say(ZAROS, "This is a prison."),
                me("A prison for what?"),
                say(ZAROS, "Let me show you.")),
                join(voiceover(), steps(
                me("Wait! Why would it leave? Isn't it imprisoned?"),
                say(ZAROS, "I have confidence that you can handle the situation."),
                say(KEEPER, "He has damaged the seals!"),
                say(KEEPER, "Please, whoever you are, help me contain Raksha. Enter the chamber and subdue it, and I will rebind it."),
                act(() -> { q.finish(p, n); return steps(END); }))));
    }

    private static List<Step> voiceover() {
        return steps(
                say(ZAROS, "Millennia ago, Gielinor was an untouched, unspoiled wilderness."),
                say(ZAROS, "Only plants and animals lived there, untroubled by language or industry."),
                say(ZAROS, "A handful of elder artefacts had been discarded by the Elder Gods."),
                say(ZAROS, "One of these was the Codex, a repository of both knowledge and power."),
                say(ZAROS, "When a great beast came across the strange monolith, it couldn't know what awaited."),
                say(ZAROS, "It emerged from the Codex fundamentally changed."),
                say(ZAROS, "It was a colossus - an animal demigod. The ultimate apex predator. Unchallenged."),
                say(ZAROS, "When the dragonkin arrived, they were fascinated by the creature."),
                say(ZAROS, "They found it, captured it, and imprisoned it in their city."),
                say(ZAROS, "They called it Raksha. Nothing quite like it has been seen before, or since."),
                say(ZAROS, "It was not just a colossus, but a shadow colossus."),
                say(ZAROS, "Its power came not from the elder gods but from somewhere... else."),
                say(ZAROS, "To the priest Kranon, it was a religious inspiration, the source of his heresy."),
                say(ZAROS, "The scientist Kerapac took a very different line of inquiry."),
                say(ZAROS, "He experimented until the beast was of no more use to him."),
                say(ZAROS, "I recommend that you do not allow it to leave the complex."),
                say(ZAROS, "The damage it could inflict is considerable."));
    }

    private static List<Step> keeper(Native950QRaksha q, Player p, NPC n) {
        return steps(
                me("Where did Zaros go?"),
                say(KEEPER, "Your predecessor has damaged the oubliette and released Raksha."),
                me("My predecessor?"),
                say(KEEPER, "The purple deity. He told me of your coming."),
                say(KEEPER, "He told me of your strange new species."),
                say(KEEPER, "He told me you can survive in this environment."),
                say(KEEPER, "You must enter the inner chamber and stop Raksha."),
                menu("Select an Option", labels("I'll get right on that.", "Wait, who are you?"),
                        steps(say(KEEPER, "Do you need anything else?"), act(() -> learning(q, p, n))),
                        steps(me("Wait, who are you?"),
                                say(KEEPER, "I am the Keeper, the caretaker of the oubliette."),
                                say(KEEPER, "I maintain the apparatus that sustains and imprisons Raksha, the prisoner of this place."),
                                say(KEEPER, "I have maintained this vigil for many centuries, and the seals have never been broken until now."),
                                say(KEEPER, "Do you need anything else?"),
                                act(() -> learning(q, p, n)))));
    }

    private static List<Step> learning(Native950QRaksha q, Player p, NPC n) {
        return steps(menu("The Keeper",
                labels("Ask about the creature.", "Ask about this place.", "Ask about ancient history.", "Ask about someone.", "Replay cutscene."),
                steps(say(KEEPER, "What about the creature?"), act(() -> creature(q, p, n))),
                steps(say(KEEPER, "What about this place?"), act(() -> place(q, p, n))),
                steps(say(KEEPER, "Ask what you must."), act(() -> history(q, p, n))),
                steps(say(KEEPER, "Who do you want to know about?"), act(() -> someone(q, p, n))),
                join(voiceover(), steps(act(() -> learning(q, p, n))))));
    }

    private static List<Step> creature(Native950QRaksha q, Player p, NPC n) {
        return steps(menu("The Keeper",
                labels("What is it?", "How was it captured?", "Why did it stir now?", "[Previous options]"),
                steps(me("What is it?"),
                        say(KEEPER, "We call it Raksha. The One That Speaks."),
                        me("But what is it? Zaros called it a 'shadow colossus'."),
                        say(KEEPER, "I do not know this term. Raksha is a unique being."),
                        say(KEEPER, "There were other dinosaurs, some truly titanic beings, but nothing like this."),
                        say(KEEPER, "Kerapac experimented on it. It had strange powers, which he cut from its strange flesh, but he could not remove its fundamental aspect."),
                        say(KEEPER, "Magic of a kind we had never seen before courses throughout its body."),
                        say(KEEPER, "It must be fed with that energy to remain alive - it does not generate it."),
                        act(() -> creature(q, p, n))),
                steps(me("How was it captured?"),
                        say(KEEPER, "We hunted it for weeks across the mainland."),
                        say(KEEPER, "When we cornered it, it poisoned me."),
                        say(KEEPER, "Transporting it here was a complex matter but the Kindra demanded it."),
                        say(KEEPER, "I am proud to say that there were no other fatalities."),
                        act(() -> creature(q, p, n))),
                steps(me("Why did it stir now?"),
                        say(KEEPER, "Kerapac somehow created a source of the energy it needs to survive."),
                        say(KEEPER, "After the curse, the supply of energy ceased."),
                        say(KEEPER, "We remained awake, the beast and I, for many more years, but eventually Raksha slipped into a coma, and I slumbered with it."),
                        say(KEEPER, "I do not know how long it has been since then."),
                        say(KEEPER, "Recently the supply resumed once more, drawing both of us into wakefulness, until it once more ceased."),
                        say(KEEPER, "Raksha would have slept once more if not for the purple deity's interference."),
                        act(() -> creature(q, p, n))),
                steps(act(() -> learning(q, p, n)))));
    }

    private static List<Step> place(Native950QRaksha q, Player p, NPC n) {
        List<Step> kranon = Native950QuestRegistry.status(p, 247) == 2
                ? steps(me("He met a bad end."), say(KEEPER, "Unsurprising."), act(() -> place(q, p, n)))
                : steps(act(() -> place(q, p, n)));
        return steps(menu("The Keeper",
                labels("What is this place?", "What experiments were done here?", "[Previous options]"),
                steps(me("What is this place?"),
                        say(KEEPER, "We are in the antechamber of the oubliette."),
                        say(KEEPER, "The oubliette was designed and built solely to contain Raksha."),
                        say(KEEPER, "Apparatus channels energy here to sustain the creature."),
                        say(KEEPER, "I was embedded here as its keeper, overseeing it."),
                        act(() -> place(q, p, n))),
                join(steps(me("What experiments were done here?"),
                        say(KEEPER, "It is not my place to understand the details."),
                        say(KEEPER, "Syrtes, Aughra and Dactyl alike visited this place for their work."),
                        say(KEEPER, "When agitated, Raksha broadcasts hateful visions."),
                        say(KEEPER, "I remember one priest, Kranon, was quite touched by the experience."),
                        say(KEEPER, "He claimed that it had religious significance to him, though I cannot imagine what. I wonder what became of him.")), kranon),
                steps(act(() -> learning(q, p, n)))));
    }

    private static List<Step> history(Native950QRaksha q, Player p, NPC n) {
        return steps(menu("The Keeper",
                labels("Do you know anything about the 'Codex' Zaros mentioned?", "Can you tell me anything about your people?", "Can you tell me anything about the city of Orthen?", "What was your world like?", "[Previous options]"),
                steps(me("Do you know anything about the 'Codex' Zaros mentioned?"),
                        say(KEEPER, "I do not. He showed me the same visions he showed you."),
                        say(KEEPER, "We never learned the source of Raksha's powers."),
                        say(KEEPER, "Perhaps this Codex is linked to the same powers."),
                        me("I know where it is."),
                        say(KEEPER, "Really?"),
                        me("We built the Archaeology Guild around it."),
                        say(KEEPER, "That seems unwise."),
                        act(() -> history(q, p, n))),
                steps(me("Can you tell me anything about your people?"),
                        say(KEEPER, "My people ruled this world, until the curse befell us."),
                        say(KEEPER, "I was interred here long beforehand, but I still felt it."),
                        say(KEEPER, "After that moment there was no interest in the oubliette or its prisoner. I have had no visitors."),
                        say(KEEPER, "Now the curse is gone, but my own vigil remains."),
                        say(KEEPER, "The purple deity told me that my civilisation is long gone."),
                        me("Does that trouble you?"),
                        say(KEEPER, "..."),
                        say(KEEPER, "It makes no difference to me as long as Raksha remains contained."),
                        act(() -> history(q, p, n))),
                steps(me("Can you tell me anything about the city of Orthen?"),
                        say(KEEPER, "This is our first city on this world."),
                        say(KEEPER, "There were other colonies but this was the capital."),
                        me("There are archaeologists outside studying the ruins."),
                        me("They would be fascinated to talk to you."),
                        say(KEEPER, "Are they like you? Are they able to survive in here?"),
                        me("No. Only I can do that. I'm kind of a special case."),
                        say(KEEPER, "Unfortunate."),
                        act(() -> history(q, p, n))),
                steps(me("What was your world like?"),
                        say(KEEPER, "You have seen it yourself, have you not?"),
                        me("Well, this island is experiencing a... um... let's say time, uh, issue."),
                        me("It's covered in jungle, but the rest of the world isn't."),
                        me("What did the mainland look like in your time?"),
                        say(KEEPER, "It was much like this island. Volcanoes, ferns, dinosaurs."),
                        say(KEEPER, "A young and vibrant world, the air sweet and clean."),
                        act(() -> history(q, p, n))),
                steps(act(() -> learning(q, p, n)))));
    }

    private static List<Step> someone(Native950QRaksha q, Player p, NPC n) {
        return steps(menu("The Keeper",
                labels("What did Zaros tell you?", "What can you tell me about yourself?", "[Previous options]"),
                steps(me("What did Zaros tell you?"),
                        say(KEEPER, "Who?"),
                        me("The, uh, purple deity."),
                        say(KEEPER, "He told me that I have been ripped from time."),
                        say(KEEPER, "He told me many thousands of years have passed, but I have stood still."),
                        say(KEEPER, "He told me the world is now under the control of lesser beings."),
                        me("Do you know what he wanted?"),
                        say(KEEPER, "He has removed part of the apparatus of the oubliette."),
                        say(KEEPER, "I instructed him not to but I could do nothing against a being of such potency."),
                        say(KEEPER, "He seemed confident that you specifically would deal with the aftereffects."),
                        act(() -> someone(q, p, n))),
                steps(me("What can you tell me about yourself?"),
                        say(KEEPER, "Once I was a hunter. It was I who captured Raksha and brought him here."),
                        say(KEEPER, "I was poisoned, but by Kerapac's machinations I was interred here."),
                        say(KEEPER, "The same apparatus that sustains Raksha sustains me."),
                        say(KEEPER, "We are linked, forever."),
                        act(() -> someone(q, p, n))),
                steps(act(() -> learning(q, p, n)))));
    }
}
