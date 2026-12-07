package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.List;

import static com.rs.game.player.client.Native950QTheKnightsSword.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * The Knight's Sword conversations, line for line from
 * <a href="https://runescape.wiki/w/Transcript:The_Knight%27s_Sword">Transcript:The Knight's Sword</a> (quest lines),
 * Transcript:Squire Asrol (after the quest) and Transcript:Thurgo (the skillcape topic, after the quest), read 23 Sep
 * 2026. Spelling is the transcript's own ("trough", "favorite"); curly quotes and ellipses are written in ASCII.
 * Every action re-checks its exact stage inside the module; a reply is consumed before its action runs.
 */
final class Native950QTheKnightsSwordDialogue {
    private Native950QTheKnightsSwordDialogue() { }

    // ================================================================= Squire Asrol ("Chat.")
    static List<Step> squire(Native950QTheKnightsSword q, Player p, NPC n) {
        final int s = SQUIRE_ASROL;
        if (!q.valid(p)) return steps(say(s, "Your saved quest progress is not supported. It has been kept unchanged."));
        switch (q.stage(p)) {
            case 0: return steps(say(s, "Hello, I am the squire to Sir Vyvin."),
                    menu("Select an option", labels("And how is life as a squire?", "Wouldn't you prefer to be a squire for me?"),
                            steps(me("And how is life as a squire?"),
                                    say(s, "Well, Sir Vyvin is a good guy to work for, however, I'm in a spot of trouble today. I've gone and lost Sir Vyvin's sword!"),
                                    menu("Select an option", labels("Do you know where you lost it?", "I can make a new sword if you like...", "Is he angry?"),
                                            steps(act(() -> whereLost(q, p, n))), steps(act(() -> newSword(q, p, n))), steps(act(() -> angry(q, p, n))))),
                            steps(me("Wouldn't you prefer to be a squire for me?"), say(s, "No, sorry, I'm loyal to Sir Vyvin."))));
            case STARTED: case RELDO_TOLD: case PIE_EATEN:
                return steps(say(s, "So how are you doing getting a sword?"), me("I'm still looking for Imcando dwarves to help me..."),
                        say(s, "Please try and find them quickly... I am scared Sir Vyvin will find out!"));
            case PICTURE_ASKED:
                return steps(say(s, "So how are you doing getting a sword?"), me("I've found an Imcando dwarf but he needs a picture of the sword before he can make it."),
                        say(s, "A picture eh? Hmmm... The only one I can think of is in a small portrait of Sir Vyvin's father... Sir Vyvin keeps it in a cupboard, in his room at the top of the castle, I think."),
                        perform(() -> q.portraitNamed(p, n)),
                        me("Ok, I'll try and get that then."), say(s, "Please don't let him catch you! He MUSTN'T know what happened!"));
            case PORTRAIT_NAMED:
                if (q.holdsPortrait(p)) return steps(say(s, "So how are you doing getting a sword?"), me("I have the picture, I'll just take it to the dwarf now!"), say(s, "Please hurry!"));
                return steps(say(s, "So how are you doing getting a sword?"), me("I didn't get the picture yet..."),
                        say(s, "Please try and get it quickly... I am scared Sir Vyvin will find out!"));
            case MATERIALS:
                if ((q.questFlags(p) & SWORD_GIVEN) != 0)
                    return steps(say(s, "Thank you, thank you, thank you! I was seriously worried I would have to own up to Sir Vyvin!"), act(() -> { q.completeHandover(p, n); return steps(END); }));
                if (q.holdsSword(p))
                    return steps(me("I have retrieved your sword for you."),
                            say(s, "Thank you, thank you, thank you! I was seriously worried I would have to own up to Sir Vyvin!"),
                            // the box narrates the hand-over only once the exchange has taken the sword; then the completion
                            act(() -> q.handOverSword(p, n) ? steps(box("You give the sword to the squire."), act(() -> { q.completeHandover(p, n); return steps(END); }))
                                    : steps(END)));
                return steps(say(s, "So how are you doing getting a sword?"), me("I've found a dwarf who will make the sword, I've just got to find materials for it now!"),
                        say(s, "Please hurry!"));
            default: {
                List<Step> out = steps(say(s, "Hello friend! Many thanks for all your help! Vyvin never even realised it was a different sword, and I still have my job!"));
                // APPROXIMATED: no transcript covers handing over the owed or replaced lamp (wiki: "it can be reobtained from Squire Asrol"); an item box narrates it.
                if (Native950QuestRewards.owed(p, q))
                    out.add(act(() -> q.claimLamp(p, n) ? steps(item(LAMP, "Squire Asrol hands you a Smithing XP lamp.")) : steps(END)));
                else if (q.lampReplaceable(p))
                    out.add(act(() -> q.replaceLamp(p, n) ? steps(item(LAMP, "Squire Asrol hands you a Smithing XP lamp.")) : steps(END)));
                return out;
            }
        }
    }
    private static List<Step> whereLost(Native950QTheKnightsSword q, Player p, NPC n) {
        final int s = SQUIRE_ASROL;
        return steps(me("Do you know where you lost it?"), say(s, "Well now, if I knew THAT it wouldn't be lost, now would it?"),
                menu("Select an option", labels("Well, do you know the VAGUE AREA you lost it?", "I can make a new sword if you like...",
                                "Well, the kingdom is fairly abundant with swords...", "Is he angry?"),
                        steps(act(() -> vagueArea(q, p, n))), steps(act(() -> newSword(q, p, n))), steps(act(() -> abundant(q, p, n))), steps(act(() -> angry(q, p, n)))));
    }
    private static List<Step> vagueArea(Native950QTheKnightsSword q, Player p, NPC n) {
        final int s = SQUIRE_ASROL;
        return steps(me("Well, do you know the VAGUE AREA you lost it?"),
                say(s, "No. I was carrying it for him all the way from where he had it stored in Lumbridge. It must have slipped from my pack during the trip, and you know what people are like these days... Someone will have just picked it up and kept it for themselves."),
                menu("Select an option", labels("I can make a new sword if you like...", "Well, the kingdom is fairly abundant with swords...", "Well, I hope you find it soon."),
                        steps(act(() -> newSword(q, p, n))), steps(act(() -> abundant(q, p, n))), steps(act(() -> hope()))));
    }
    private static List<Step> angry(Native950QTheKnightsSword q, Player p, NPC n) {
        final int s = SQUIRE_ASROL;
        return steps(me("Is he angry?"),
                say(s, "He doesn't know yet. I was hoping I could think of something before he does find out, But I find myself at a loss."),
                menu("Select an option", labels("Well, do you know the VAGUE AREA you lost it?", "I can make a new sword if you like...",
                                "Well, the kingdom is fairly abundant with swords...", "Well, I hope you find it soon."),
                        steps(act(() -> vagueArea(q, p, n))), steps(act(() -> newSword(q, p, n))), steps(act(() -> abundant(q, p, n))), steps(act(() -> hope()))));
    }
    private static List<Step> hope() {
        return steps(me("Well, I hope you find it soon."),
                say(SQUIRE_ASROL, "Yes, me too. I'm not looking forward to telling Vyvin I've lost it. He's going to want it for the parade next week as well."));
    }
    private static List<Step> newSword(Native950QTheKnightsSword q, Player p, NPC n) {
        return join(steps(me("I can make a new sword if you like..."), say(SQUIRE_ASROL, "Thanks for the offer. I'd be surprised if you could though.")), dwarves(q, p, n));
    }
    private static List<Step> abundant(Native950QTheKnightsSword q, Player p, NPC n) {
        return join(steps(me("Well, the kingdom is fairly abundant with swords..."), say(SQUIRE_ASROL, "Yes. You can get bronze swords anywhere. But THIS isn't any old sword.")),
                dwarves(q, p, n));
    }
    /** The offer: "So would these dwarves make another one?" leads to the Accept Quest menu. */
    private static List<Step> dwarves(Native950QTheKnightsSword q, Player p, NPC n) {
        final int s = SQUIRE_ASROL;
        return steps(say(s, "The thing is, this sword is a family heirloom. It has been passed down trough Vyvin's family for five generations! It was originally made by the Imcando dwarves, who were a particularly skilled tribe of dwarven smiths. I doubt anyone could make it in the style they do."),
                menu("Select an option", labels("So would these dwarves make another one?", "Well I hope you find it soon."),
                        steps(me("So would these dwarves make another one?"),
                                say(s, "I'm not a hundred percent sure the Imcando tribe exists anymore. I should think Reldo, the palace librarian in Varrock, will know; he has done a lot of research on the races of Gielinor. I don't suppose you could try and track down the Imcando dwarves for me? I've got so much work to do..."),
                                // APPROXIMATED: retail opens the Quest Overview for Accept / Not Right Now (1500:410 stays disarmed, as for every quest here).
                                accept(p, KEY, "The Knight's Sword",
                                        steps(me("Ok, I'll give it a go."), say(s, "Thank you very much! As I say, the best place to start should be with Reldo...")),
                                        steps(me("No, I've got lots of mining work to do."), say(s, "Oh man... I'm in such trouble...")))),
                        steps(act(() -> hope()))));
    }

    // ================================================================= Reldo ("What do you know about the Imcando dwarves?")
    static List<Step> reldo(Native950QTheKnightsSword q, Player p, NPC n) {
        final int r = n.getId();
        if (!q.valid(p)) return steps(say(r, "Your saved quest progress is not supported. It has been kept unchanged."));
        return steps(say(r, "The Imcando dwarves, you say? Ah yes... for many hundreds of years they were the world's most skilled smiths. They used secret smithing knowledge passed down from generation to generation. Unfortunately, about a century ago, the once thriving race was wiped out during the barbarian invasions of that time."),
                me("So are there any Imcando left at all?"),
                say(r, "I believe a few of them survived, but with the bulk of their population destroyed their numbers have dwindled even further. I believe I remember a couple living in Asgarnia near the cliffs on the Asgarnian southern peninsula, but they DO tend to keep to themselves. They tend not to tell people that they're the descendants of the Imcando, which is why people think that the tribe has died out totally, but you may well have more luck talking to them if you bring them some redberry pie. They REALLY like redberry pie."),
                perform(() -> q.reldoTold(p, n)));
    }

    // ================================================================= Thurgo ("What would you like to ask about?")
    static List<Step> thurgo(Native950QTheKnightsSword q, Player p, NPC n) {
        final int t = THURGO;
        if (!q.valid(p)) return steps(say(t, "Your saved quest progress is not supported. It has been kept unchanged."));
        // APPROXIMATED: Transcript:Thurgo sells the cape at 99 Smithing; skillcape sales are not ported, so every level hears the description.
        List<Step> cape = steps(me("That's an unusual cape you're wearing, what is it?"),
                say(t, "It's a Skillcape of Smithing. Shows that I am a master blacksmith, but of course that's only to be expected. I am an Imcando dwarf after all and everybody knows we're the best blacksmiths."));
        return steps(menu("What would you like to ask about?", labels("Skillcape of Smithing.", "Something else."), cape, steps(act(() -> somethingElse(q, p, n)))));
    }
    private static List<Step> somethingElse(Native950QTheKnightsSword q, Player p, NPC n) {
        final int t = THURGO;
        if (!q.valid(p)) return steps(END);
        int stage = q.stage(p);
        if (stage < PIE_EATEN) {
            if (!q.pieWanted(p) || !q.holdsPie(p)) return steps(me("Hello. Are you an Imcando dwarf?"), say(t, "Maybe. Who wants to know?"));
            List<Step> special = steps(me("Can you make me a special sword?"), say(t, "No. I don't do that anymore. I'm getting old."));
            return steps(menu("Choose an option:", labels("Hello. Are you an Imcando dwarf?", "Would you like some redberry pie?"),
                    steps(me("Hello. Are you an Imcando dwarf?"), say(t, "Maybe. Who wants to know?"),
                            menu("Select an option", labels("Would you like some redberry pie?", "Can you make me a special sword?"), pie(q, p, n), special)),
                    pie(q, p, n)));
        }
        switch (stage) {
            case PIE_EATEN:
                return steps(me("Can you make me a special sword?"),
                        say(t, "Well, after bringing me my favorite food I guess I should give it a go. What sort of sword is it?"),
                        me("I need you to make a sword for one of Falador's knights. He had one which was passed down through five generations, but his squire has lost it. So we need an identical one to replace it."),
                        say(t, "A Knight's sword eh? Well I'd need to know exactly how it looked before I could make a new one. All the Faladian knights used to have swords with unique designs according to their position. Could you bring me a picture or something?"),
                        perform(() -> q.pictureAsked(p, n)),
                        me("I'll go and ask his squire and see if I can find one."));
            case PICTURE_ASKED: case PORTRAIT_NAMED:
                if (stage == PORTRAIT_NAMED && q.holdsPortrait(p))
                    return steps(me("About that sword... I have found a picture of the sword I would like you to make."),
                            act(() -> q.givePortrait(p, n) ? steps(box("You give the portrait to Thurgo. Thurgo studies the portrait."),
                                    say(t, "Ok. You'll need to give me some stuff in order for me to make this. I'll need two iron bars to make the sword to start with. I'll also need an ore called blurite. It's useless for making actual weapons for fighting with except crossbows, but I'll need some as decoration for the hilt. The only place I know where to get it is under this cliff here... But it is guarded by a very powerful ice giant. Most of the rocks in that cliff are pretty useless, and don't contain much of anything, but there's DEFINITELY some blurite in there. You'll need a little bit of mining experience to be able to find it."),
                                    me("Ok. I'll go and find them then.")) : steps(END)));
                return steps(me("About that sword..."), say(t, "Have you got a picture of the sword for me yet?"), me("Sorry, not yet."), say(t, "Well, come back when you do."));
            case MATERIALS:
                if (Native950QuestExchange.owns(p, BLURITE_SWORD) || (q.questFlags(p) & SWORD_GIVEN) != 0)
                    return steps(me("Thanks for all your help in getting it for me!"), say(t, "No worries mate."));
                return steps(me("About that sword..."), say(t, "How are you doing finding those sword materials?"), act(() -> materials(q, p, n)));
            default:
                return steps(me("About that sword..."), me("Thanks for all your help in getting it for me!"), say(t, "No worries mate."));
        }
    }
    private static List<Step> pie(Native950QTheKnightsSword q, Player p, NPC n) {
        final int t = THURGO;
        return steps(me("Would you like some redberry pie?"), box("You see Thurgo's eyes light up."), say(t, "I'd never say no to a redberry pie! They're GREAT stuff!"),
                act(() -> q.givePie(p, n) ? steps(box("You hand over the pie. Thurgo eats the pie. Thurgo pats his stomach."),
                        say(t, "By Guthix! THAT was a good pie! Anyone who makes pie like THAT has got to be alright!")) : steps(END)));
    }
    /** The four material branches of the transcript, decided when Thurgo asks. */
    private static List<Step> materials(Native950QTheKnightsSword q, Player p, NPC n) {
        final int t = THURGO;
        int ore = count(p, BLURITE_ORE), bars = count(p, IRON_BAR);
        if (ore >= 1 && bars >= 2)
            return steps(me("I have them right here."),
                    act(() -> q.makeSword(p, n) ? steps(box("You give the blurite ore and two iron bars to Thurgo. Thurgo starts to make the sword. Thurgo hands you a sword."),
                            me("Thank you very much!"), say(t, "Just remember to call in with more pie some time!")) : steps(END)));
        if (ore == 0 && bars == 0)
            return steps(me("I don't have any of them yet..."), say(t, "Well, come back when you do. Remember: I need a blurite ore and two iron bars."));
        if (ore == 0) return steps(me("I don't have any blurite ore yet..."), say(t, "Better go get some then, huh?"));
        return steps(me("I don't have enough iron bars..."), say(t, "Better go get some then, huh?"));
    }
}
