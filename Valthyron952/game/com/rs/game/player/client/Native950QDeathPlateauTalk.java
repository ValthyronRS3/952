package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static com.rs.game.player.client.Native950QDeathPlateau.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Death Plateau conversations, line for line from "Transcript:Death Plateau" (quest), "Transcript:Commander Denulth" (after
 * the quest), "Transcript:Dunstan" (his ordinary options) and "Transcript:Ambush Commander", read 23 Sep 2026. Every action
 * re-checks its own exact stage and the NPC's reach; every item movement is one {@link Native950QuestExchange}.
 */
final class Native950QDeathPlateauTalk {
    private Native950QDeathPlateauTalk() { }
    static final int TROLL_STRONGHOLD = 113;

    static void talk(Native950QDeathPlateau q, Player p, NPC n) {
        Supplier<List<Step>> script;
        if (Native950QDeathPlateau.denulth(n)) script = () -> denulth(q, p, n);
        else if (caveSabbot(n)) script = () -> sabbot(q, p, n);
        else if (Native950QDeathPlateau.freda(n)) script = () -> freda(q, p, n);
        else if (Native950QDeathPlateau.dunstan(n)) script = () -> dunstan(q, p, n);
        else if (n.getId() == THE_MAP) script = () -> join(steps(me("Err...hello?"), say(THE_MAP, "'ullo.")), mapMenu(q, p));
        else if (ambushCommander(n)) script = () -> commander(q, p, n);
        else if (ambushArcher(n) > 0) script = () -> archer(n);
        else return;
        start(p, script, () -> Native950QuestReach.nearNpc(p, n));
    }
    private static void start(Player p, Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static List<Step> unsupported() {
        return steps(box("This saved quest state is not supported by the current quest implementation."));
    }
    private static boolean exchange(Native950QDeathPlateau q, Player p, Item[] consumed, Item[] produced, BooleanSupplier guard, Runnable commit) {
        return Native950QuestExchange.exchange(p, consumed, produced, () -> q.word(p), guard, commit);
    }

    // =================================================================================================== Commander Denulth
    private static final int D = DENULTH;
    static List<Step> denulth(Native950QDeathPlateau q, Player p, NPC n) {
        if (!q.valid(p)) return unsupported();
        int s = q.stage(p);
        if (s == 0) return join(steps(me("Hello!"), say(D, "Hello citizen, how can I help?")), denulthStart(q, p, n));
        if (s == MAP_KILLED) return denulthFinish(q, p, n);
        if (s == COMPLETE) return denulthPost(q, p, n);
        return join(steps(me("Hello!"), say(D, "Hello citizen, is there anything you'd like to know?")), denulthQuestMenu(q, p, n));
    }
    private static List<Step> whatIsThisPlace() {
        return steps(say(D, "Welcome to the Principality of Burthorpe!"), say(D, "We are the Imperial Guard for his Royal Highness Prince Anlaf of Burthorpe."),
                say(D, "Can I assist you with anything else?"));
    }
    private static List<Step> whiteKnights() {
        return steps(say(D, "You are right, citizen. The White Knights have taken advantage of the old and weak king. They control most of Asgarnia, including Falador, but they do not control Burthorpe!"),
                say(D, "We are the prince's elite troops! We keep Burthorpe secure!"),
                say(D, "The White Knights have overlooked us, until now! They are pouring money into their war against the Black Knights, so they are looking for an excuse to stop our funding and I'm afraid they may have found it!"),
                say(D, "If we can not destroy the troll camp on Death Plateau then the Imperial Guard will be disbanded and Burthorpe will come under control of the White Knights. We cannot let this happen!"));
    }
    static List<Step> denulthStart(Native950QDeathPlateau q, Player p, NPC n) {
        return steps(menu("Select an Option", labels("Do you have any quests for me?", "What is this place?", "You can't, thanks."),
                offer(q, p, n),
                join(whatIsThisPlace(), steps(act(() -> denulthStart(q, p, n)))),
                steps(say(D, "Very well."))));
    }
    private static List<Step> offer(Native950QDeathPlateau q, Player p, NPC n) {
        return steps(say(D, "We do have a quest, if you believe that you are ready for it."),
                me("I was born ready. What do you need me to do?"),
                say(D, "The trolls have taken up a position on Death Plateau, and we can't move them."),
                say(D, "As you know, the trolls have been pushing us hard, and we have to do something before they get too dug in and begin sending forces down the pass."),
                say(D, "They have stone throwers lining the only path up there that we know about, and the only entrance is narrow and easy to hold."),
                say(D, "If I didn't know they were pretty much mindless animals I would almost admire the position they have taken."),
                me("And you want me to go up there and kill them?"),
                say(D, "Well, no. Sending you alone would be suicidal. What we need is to find another way up there."),
                say(D, "If we can find another route, then we can try and ambush them, or just spy on their movements."),
                say(D, "There is a cave beyond the defensive wall to the north west, at the foot of the plateau, where you will find a dwarf called Sabbot."),
                say(D, "He's a surly old geezer, but a good ally. He and his wife were surveying the mountain before the trolls arrived."),
                say(D, "To get there, go north-west from here, then west past the tower and the ruined wall. Then turn north and you can't miss it."),
                say(D, "If you go and speak to him, I'm sure that at the very least he'll be able to tell you another route up to the plateau."),
                say(D, "We really need you to help us, with some urgency. It will be dangerous, and you may have to face some combat. Can you do it?"),
                accept(p, KEY, NAME,
                        steps(me("This sounds like a pretty important job, I'll do it."), say(D, "That's great news. May the gods grant you speed.")),
                        steps(me("No thanks."),
                                say(D, "Hmm...well, I suppose we will try and hold off the endless waves of trolls until someone who can help us arrives."),
                                say(D, "It takes a special kind of hero to complete this task. Come and see me if you feel you're up to the job."),
                                say(D, "In the meantime, can I help you with anything else?"),
                                menu("Select an Option", labels("What is this place?", "You can't, thanks."),
                                        join(whatIsThisPlace(), steps(act(() -> denulthStart(q, p, n)))), steps(say(D, "Very well."))))));
    }
    static List<Step> denulthQuestMenu(Native950QDeathPlateau q, Player p, NPC n) {
        return steps(menu("Select an Option", labels("Can I ask a question about the quest I am on?", "I thought the White Knights controlled Asgarnia.", "What is this place?", "That's all, thanks."),
                steps(act(() -> questQuestion(q, p))),
                join(whiteKnights(), steps(say(D, "Is there anything else you would like to know?"), act(() -> denulthQuestMenu(q, p, n)))),
                join(whatIsThisPlace(), steps(act(() -> denulthQuestMenu(q, p, n)))),
                steps(say(D, "Good speed citizen."))));
    }
    /** "Can I ask a question about the quest I am on?", one answer per stage. */
    static List<Step> questQuestion(Native950QDeathPlateau q, Player p) {
        Step ofCourse = say(D, "Of course, what is it you need to know?");
        switch (q.valid(p) ? q.stage(p) : -1) {
            case STARTED: return steps(ofCourse, me("Where should I start looking for the way up to the plateau?"),
                    say(D, "I would start by speaking with Sabbot, the dwarf that lives in the cave not far from here."),
                    say(D, "If you go north west of here, past the defensive wall, then his cave is to the north. It leads under the plateau. You can't really miss it."),
                    say(D, "He and his wife were scouting the mountains for a suitable location for a trading post when the trolls arrived."),
                    say(D, "To get there, go north-west from here, then west past the tower and the ruined wall. Then turn north and you can't miss it."),
                    say(D, "It's very likely that he may have a good idea where to find a route up to the plateau."));
            case SABBOT_HELPED: return steps(ofCourse, me("I spoke to Sabbot, and he told me to speak to his wife Freda. Does she live in town?"),
                    say(D, "No, she maintains a small cottage in the mountains to the west."), me("Isn't that dangerous with trolls running around?"),
                    say(D, "Dangerous for the trolls maybe! She may barely come up to a troll's stomach, but she is very handy with an axe."),
                    say(D, "Freda sometimes goes and scouts the area, reporting on the troll's movements and numbers. In exchange we send her shipments of food and deliver mail to Keldagrim for her."),
                    say(D, "To be honest, I think she's starting to like this sort of life, instead of being a simple trader."));
            case BOOTS: return steps(ofCourse, me("Where can I find Dunstan?"), say(D, "Dunstan? The smith? What do you need to see him for?"),
                    me("Freda asked me to run an errand while she makes a copy of a geological survey."),
                    me("Both she and Sabbot think there may be an entrance to underground tunnels that could be used to bypass the plateau."),
                    say(D, "An interesting lead... But remember, the more you delay the more likely it is the trolls will attack."),
                    say(D, "Dunstan is up in the north east of the town."));
            case SPIKED: return steps(ofCourse, me("Well, it is not much of a question. I just thought I would let you know that Dunstan gave me Freda's boots back."),
                    me("By the time I deliver these, Freda will be finished with her transcription, and I'll be able to look for that secret tunnel."),
                    say(D, "Boots...?"), me("Oh, yes, Freda asked me to run an errand for her while she transcribed a survey of the caves under Death Plateau."),
                    me("With any luck I might be able to find a route up there without the trolls seeing me."));
            case SURVEY: return steps(ofCourse, me("Can you use this geological survey to get up to the plateau?"), say(D, "Hmm....I don't think so."),
                    me("Oh well, I will take it to Sabbot's cave and see what I can do with it."), say(D, "Good luck."));
            case SURVEY_READ: {
                List<Step> out = steps(ofCourse, me("Do you have a pickaxe I can borrow?"), say(D, "Why would I have a pickaxe?"),
                        me("You know, now I come to ask you I do think it would be odd if you had one."), say(D, "Why do you need a pickaxe, anyway?"),
                        me("I have found a crack in the wall of Sabbot's cave that may lead to an underground tunnel."));
                if (toolBeltPickaxe(p)) out.add(me("Now that I think about it, I have a pickaxe on my tool belt. That should be sufficient to mine through the crack."));
                out.add(say(D, "That is interesting. Well, I'll let you get on with it. Remember, time is of the essence."));
                out.add(me("I will."));
                return out;
            }
            case WALL_MINED: return steps(ofCourse, me("Do you think you could spare some men to help me scout the tunnel I have found?"),
                    me("I have found a tunnel, and I need to make sure it leads up to the plateau. But if I had some men to help then it would go quicker."),
                    say(D, "Gladdened as I am by the news there is a tunnel, we can't spare anyone."),
                    say(D, "We've had reports that trolls are slipping past the lines singly and in pairs, looking to mass in caves and crannies in Taverley for a strike behind our lines."),
                    say(D, "We have everyone able to carry a sword keeping watch and turning over every rock they can find."), me("That's pretty serious."),
                    say(D, "That it is. It just makes it even more important that you find a way up to the plateau as soon as possible."),
                    say(D, "As soon as we can begin launching assaults, the trolls will be on their back foot and we'll be able to cut the scouts off."));
            case MET_MAP: return steps(ofCourse, me("Can you use the tunnel I found if there is a troll at the end?"),
                    me("I have found a tunnel, and I need to make sure it leads up to the plateau. But if I had some men to help then it would go quicker."),
                    say(D, "Of course not. If there is a troll there then he might beat the guards as they emerge from the hole."),
                    say(D, "And if he manages to warn others then the tunnel will be useless to us."), me("Good point. I'll go take care of it."));
            case MAP_ANGRY: return steps(me("Can you give me some tips on killing a troll?"),
                    say(D, "Always bring plenty of food, and try and keep them out of arm's reach if you can."),
                    say(D, "If they do close with you, then don't hold back! Keep hacking until one of you is dead."), me("Okay, I'll try that."));
            default: return steps(END);
        }
    }
    static boolean toolBeltPickaxe(Player p) {
        for (Native950Mining.PickaxeDef pick : Native950Mining.PICKAXES) if (Native950Toolbelt.has(p, pick.itemId)) return true;
        return false;
    }
    /**
     * Stage 60: the report, the ambush (a fade and the Guard's ambush are narrated: fades are not verified on 950), Denulth's
     * lines and the completion with the three reward lamps (give-or-pend). The transcript plays "Quest complete!" before
     * "That went very well."; here the completion scroll closes the conversation, so his three lines come first.
     */
    static List<Step> denulthFinish(Native950QDeathPlateau q, Player p, NPC n) {
        return steps(me("I've found a hidden overlook point over the route that leads up to Death Plateau!"),
                say(D, "Can we use it to get onto the plateau itself?"),
                me("Not really... but it is a great place to attack the trolls from where they don't expect it."),
                say(D, "Ambush their reinforcements as they come through the choke point... I love it! We'll thin their numbers and give our troops on the front lines some respite."),
                say(D, "Come, let's plan a little surprise for the trolls. You've done great work today."),
                box("Everything goes black..."),
                box("The Imperial Guard ambushes the trolls."),
                say(D, "That went very well."),
                say(D, "When you're ready, those archers will need some crates delivering to them."),
                say(D, "We have a number of reward lamps for you if you want them."),
                act(() -> { Native950QuestRewards.complete(p, q, MAP_KILLED, q.questFlags(p), REWARD, () -> Native950QuestReach.nearNpc(p, n)); return steps(END); }));
    }
    static List<Step> denulthPost(Native950QDeathPlateau q, Player p, NPC n) {
        List<Step> out = steps(me("Hello!"), say(D, "Welcome back friend!"));
        if (Native950QuestRewards.owed(p, q)) {
            out.add(me("Can I have those reward lamps that you owe me?"));
            out.add(act(() -> Native950QuestRewards.claim(p, q, REWARD, () -> Native950QuestReach.nearNpc(p, n)) ? lampsHanded() : noRoomForLamps()));
        } else if (missingQuestLamps(q, p) > 0) {
            out.add(me("Can I have those reward lamps that you owe me?"));
            out.add(act(() -> {
                int missing = missingQuestLamps(q, p);
                if (missing <= 0) return null;
                return exchange(q, p, new Item[0], copies(QUEST_LAMP, missing), () -> Native950QuestReach.nearNpc(p, n) && missingQuestLamps(q, p) == missing, () -> { })
                        ? lampsHanded() : noRoomForLamps();
            }));
        }
        out.addAll(denulthPostMenu(q, p, n));
        return out;
    }
    private static List<Step> lampsHanded() {
        return steps(item(QUEST_LAMP, "Denulth hands you your reward."), say(D, "Here you are. Take good care of them, as they're a powerful tool."), me("Thanks, I will."));
    }
    private static List<Step> noRoomForLamps() { return steps(say(D, "Sorry. You need free spaces for these lamps."), me("Okay, I'll go clear out my backpack then.")); }
    /** Quest lamps lost (never rubbed, not in the backpack, worn or bank) after they were handed over. */
    static int missingQuestLamps(Native950QDeathPlateau q, Player p) {
        if (!q.at(p, COMPLETE) || !Native950QuestRewards.delivered(p, q)) return 0;
        return (int) Math.max(0, LAMPS_PER_RUN - questLampsRubbed(q.questFlags(p)) - ownedCount(p, QUEST_LAMP));
    }
    static List<Step> denulthPostMenu(Native950QDeathPlateau q, Player p, NPC n) {
        boolean more = q.at(p, COMPLETE) && runs(q.questFlags(p)) < MAX_RUNS;
        List<Step> fight = steps(me("How goes your fight with the trolls?"), act(() -> fightNews(q, p, n)));
        List<Step> knights = join(whiteKnights(), steps(act(() -> denulthPostMenu(q, p, n))));
        List<Step> bye = steps(say(D, "Saradomin be with you, friend!"));
        if (!more) return steps(menu("Choose an option:", labels("How goes your fight with the trolls?", "I thought the White Knights controlled Asgarnia.", "See you about, Denulth!"), fight, knights, bye));
        return steps(menu("Choose an option:", labels("How goes your fight with the trolls?", "Do you need any more help from me?", "I thought the White Knights controlled Asgarnia.", "See you about, Denulth!"),
                fight, steps(act(() -> supplies(q, p, n))), knights, bye));
    }
    /**
     * "How goes your fight with the trolls?" (Transcript:Commander Denulth, after Death Plateau): after Troll Stronghold
     * his attack-by-night lines; "With the 15 Agility and 30 Thieving level requirement for Troll Stronghold: see Troll
     * Stronghold" - that quest's own conversation, run by its module when one is registered and claims Denulth now;
     * otherwise the vantage-point lines.
     */
    static List<Step> fightNews(Native950QDeathPlateau q, Player p, NPC n) {
        List<Step> tail = steps(say(D, "Friend, we are indebted to you!"), me("Good luck!"), act(() -> denulthPostMenu(q, p, n)));
        if (Native950QuestRegistry.status(p, TROLL_STRONGHOLD) == 2)
            return join(steps(say(D, "We are busy preparing for an attack by night. Godric knows of a secret entrance to the stronghold."), say(D, "Once we destroy the stronghold Burthorpe will be safe!")), tail);
        Native950QuestRegistry.Native950Quest owner = Native950QuestRegistry.implementation(TROLL_STRONGHOLD);
        if (owner instanceof Native950QuestModule && owner != q) {
            Native950QuestModule stronghold = (Native950QuestModule) owner;
            try {
                if (stronghold.handlesNpc(p, n, 1)) { p.getDialogueManager().finishDialogue(); stronghold.interactNpc(p, n, 1); return steps(END); }
            } catch (RuntimeException | LinkageError broken) {
                System.err.println("[Valthyron952] Death Plateau: Troll Stronghold's Denulth conversation failed and was skipped: " + broken);
            }
        }
        return join(steps(say(D, "We have pinned them down thanks to the vantage point on the cliffs that you found."),
                say(D, "They can't reach us with rocks, nor climb up to attack. We can rain arrows down on them with impunity!")), tail);
    }
    /** "Do you need any more help from me?": a crate for the next of the five supply runs (Supply and Demand). */
    static List<Step> supplies(Native950QDeathPlateau q, Player p, NPC n) {
        if (!q.at(p, COMPLETE)) return steps(END);
        int done = runs(q.questFlags(p));
        if (done >= MAX_RUNS) return denulthPostMenu(q, p, n);
        if (ownsSupplies(p))
            return steps(say(D, "Well, if you wouldn't mind delivering those supplies for me, I may have some more to send you off with."),
                    say(D, "The Ambush Commander at the ambush point over Death Plateau has a supply of reward lamps that he will give you when he gets that gear."),
                    act(() -> denulthPostMenu(q, p, n)));
        int need = RUN_COMBAT[done];
        if (p.getSkills().getCombatLevel() < need) {
            // APPROXIMATED: the wiki gives the combat level of each trip (10, 12, 14, 16, 18) but not Denulth's refusal.
            p.sendMessage("You need a combat level of " + need + " to take the next crate of supplies.");
            return steps(END);
        }
        int crate = Native950QDeathPlateau.supplies(done + 1);
        return steps(say(D, "Well, I suppose that the archers on the overlook could do with some more supplies."),
                act(() -> {
                    if (!exchange(q, p, new Item[0], new Item[]{new Item(crate)}, () -> Native950QuestReach.nearNpc(p, n) && q.at(p, COMPLETE)
                            && runs(q.questFlags(p)) == done && !ownsSupplies(p), () -> { })) {
                        p.sendMessage("You don't have enough room in your backpack for the supplies.");
                        return steps(END);
                    }
                    return steps(box("You place the heavy crate of supplies in your pack."),
                            say(D, "Here, take these supplies up to the Ambush Commander at the ambush point."),
                            say(D, "It has some supplies for the men, such as more arrows and replacement bows, as well as some things they can put together to make the ambush point better equipped."),
                            say(D, "Plus a few luxuries like cakes, and letters from friends and family. That sort of thing."),
                            say(D, "The Ambush Commander has some reward lamps. Once they get this gear he will give you some to help with your training."),
                            me("All right, I will drop this off immediately."),
                            act(() -> denulthPostMenu(q, p, n)));
                }));
    }
    static boolean ownsSupplies(Player p) {
        for (int run = 1; run <= MAX_RUNS; run++) if (ownedCount(p, Native950QDeathPlateau.supplies(run)) > 0) return true;
        return false;
    }

    // =================================================================================================== Sabbot
    private static final int S = SABBOT;
    static List<Step> sabbot(Native950QDeathPlateau q, Player p, NPC n) {
        if (!q.valid(p)) return unsupported();
        switch (q.stage(p)) {
            case STARTED: return join(steps(me("Hello there."), say(S, "Hello. What are you after?"), me("I wanted to ask you something.")), sabbotFirstMenu(q, p));
            case SURVEY:
                if (held(p, SURVEY_ITEM) > 0) return steps(me("Can you help me with this survey?"),
                        say(S, "Oh? What's this? Looks like the wife's done a nice, simple version for you to follow."),
                        me("Yes, but I'd still like a little help, if that's alright."), say(S, "You humans...give it here!"), say(S, "Uh...huh...I see..."),
                        say(S, "That's it. All ya need to do is dig over there. Looks like there is a weak point behind the rock that'll let you into the caverns."),
                        act(() -> { if (q.at(p, SURVEY)) q.set(p, SURVEY_READ, 0); return null; }));
                return sabbotAgain(q, p);
            case SURVEY_READ: return join(steps(me("Hey Sabbot, can you give me a hand clearing the tunnel?"), say(S, "You want to get into that tunnel, you can make yer own hole."),
                    say(S, "Just try not to get any rocks on me gear."), me("But isn't most of your gear made of rocks?"), say(S, "Uh...just try not to make a mess!")), sabbotMenu());
            case WALL_MINED: return join(steps(me("Hey Sabbot, can you give me a hand exploring this tunnel?"), say(S, "Nope, I'm too busy."), me("Doing what?"),
                    say(S, "Well, now I've got this nice, new tunnel to work with, I've got to get me tools in order."),
                    say(S, "That and I need to write to me wife, to tell her we can move in there and make a start on our little shop..."),
                    say(S, "Besides, that cave's nowt special. These caves are all the same. You'll need to clamber, jump and swing around until someone puts in stairs and the like."),
                    say(S, "Potholing and caving is always pretty demanding work.")), sabbotMenu());
            case MET_MAP: return join(steps(me("Hey Sabbot, can you give me a hand moving this troll?"), say(S, "Oh yes, I'll go and beat your troll for ya!"), me("You will?"),
                    say(S, "No! It's your troll, so it's your problem!")), sabbotMenu());
            case MAP_ANGRY: return join(steps(me("Hey Sabbot, can you give me a hand fighting this troll?"), say(S, "Oh yes, I'll go and beat ya troll for ya! Nothing I like better."),
                    me("You will?"), say(S, "No! It's your troll, so it's your problem!")), sabbotMenu());
            case MAP_KILLED: return join(steps(me("Sabbot, I cleared the troll from the secret path I found!"), say(S, "That's grand news!"), me("Yes, it is!"), say(S, "Erm..?"),
                    me("Yes..."), say(S, "Do you not think that Denulth's the person you're best off telling about that?"), me("Uh, you're right."),
                    say(S, "I bet the troll hit you round the bonce a few too many times, didn't 'e? Go on, get off with ya."), me("Before I go...")), sabbotMenu());
            default: return sabbotAgain(q, p);
        }
    }
    private static List<Step> sabbotBye() { return steps(say(S, "Oh, is it now? Well get yourself off then. Watch your head on the way out, mind.")); }
    private static List<Step> sabbotWhy() {
        return steps(say(S, "Cave? CAVE? This is no cave, ya idiot!"),
                say(S, "This is clearly the entrance hall to the trading post I'm gonna set up with me wife, once the trolls are gone."),
                say(S, "We're going to have some shelves over there, and put the store room over there..."),
                me("Well...you have to admit it's a little...unpolished."),
                say(S, "Aye? Well blame the missus for that! The second the trolls came along she packed all the tools up and moved into her fancy-dan little cottage."),
                say(S, "But not me. I'm not shifting for some stupid trolls. It's them or me, and I'm winning so far."),
                say(S, "One day they'll all be dead."), say(S, "Then I'll work this place into a proper little home and shop. Then who'll be laughing, eh?"),
                me("Probably you, in a high-pitched, insane cackle."), say(S, "I heard that!"), me("Uh, I need to ask something else."));
    }
    private static List<Step> sabbotAnything() {
        return steps(say(S, "No!"), me("But I could get you a pickaxe, or a hammer."), say(S, "No!"), me("What about some food, or some tea?"), say(S, "NO!"),
                say(S, "I don't need you, or yer fancy tools. I'm a dwarf! If I can't do it on me own then I might as well not bother!"),
                say(S, "Do ye think I'd be stuck in this hole, fighting trolls with me bare hands and teeth, eating moss, and chipping the walls with a stone if I didn't think I could do it?"),
                say(S, "These trolls aren't gonna beat me! I'm gonna outlast them, and when me wife comes to her senses she'll come back and we can set up together!"),
                say(S, "Aye, we'll set up this little shop, just like we planned. And no trolls are gonna stop us."), me("Uh...okay."));
    }
    private static List<Step> sabbotTunnel() {
        return steps(say(S, "Don't be daft, man. Do I look like I can just magic up a tunnel for ya?"), me("But haven't you lived here a long time? Don't you know?"),
                say(S, "Well, I've been tryin' to work the place a little, you're right. But all I've got to work with is rocks."),
                say(S, "If I had some ores I'd be laughing mind, but there's none!"));
    }
    private static final String HOUSE = "You can't miss her place. It's a little house to the west of here. You just need to follow the only path in that direction and you'll get there.";
    static List<Step> sabbotFirstMenu(Native950QDeathPlateau q, Player p) {
        return steps(menu("Select an Option", labels("I've been sent to look for a route to Death Plateau. Can you help?", "Why are you living in this cave?",
                        "Do you want me to get anything for you?", "I think that's it for now."),
                steps(say(S, "Ambush the trolls, eh? That's an idea. First good one I've heard the Guard have in a long while."),
                        say(S, "But it's not my problem, so I suggest you take your fancy talk elsewhere!"), me("Well I'm not moving until you help me!"),
                        say(S, "Well try not to get in me way, because I'm not going to help ya!"), me("Fine!"), say(S, "Fine!"), me("Fine!"), say(S, "Fine!"), me("Fine!"),
                        say(S, "You're really not goin' to move, are ya?"), me("No!"), say(S, "All right. I'll help."),
                        say(S, "If nothin' else I don't want ya standing there watching us while I sleep!"), me("So you know a way up to Death Plateau?"),
                        say(S, "Well if ya want up there you've got two choices."),
                        say(S, "The first one is you can try the airy-fairy, lacklustre, shoddy way, clambering over the rocks like some cross-eyed goat!"),
                        say(S, "Faffing around like a fool, scramblin' about, hand o'er hand, foot o'er foot."), say(S, "Nobody's meant to get around like that, man! It's demeaning!"),
                        me("Well, uh, what's the other way?"), say(S, "Ah, the proper way. UNDER the rocks."), me("So, what, you want me to dig a tunnel?"),
                        say(S, "Haddaway, man. The trolls might be thick, but they'll spot you carting rubble out by the ton."),
                        say(S, "No, what you need is to break into one of the natural caves under here. That'll sort you out."),
                        say(S, "Then you can enjoy the wonderful sport of cavin' and pot holin'."), say(S, "Ahh, the great feel of scrambling hand o'er foot through dark, dank passages...bliss!"),
                        me("Well, where are these caverns, and can you be sure it'll come out where I need to go?"),
                        say(S, "Well I didn't get much time to do anything but make some notes before the trolls came."),
                        say(S, "I bet Freda had time to put them all together. She's a bit soft in the head from all her living on the surface, but still a canny lass when it comes to geology."),
                        say(S, HOUSE),
                        say(S, "I don't know why she keeps to that place when we have a nice comfy cave right here we can turn into a proper home."),
                        say(S, "It's you lot that I blame! All your gallivanting around on the surface has turned her head!"),
                        me("Uh...right, I'll go and ask her about the survey, then."),
                        act(() -> { if (q.at(p, STARTED)) q.set(p, SABBOT_HELPED, 0); return null; }),
                        say(S, "Aye, see you later then. Watch your head on the way out, mind.")),
                join(sabbotWhy(), steps(act(() -> sabbotFirstMenu(q, p)))),
                join(sabbotAnything(), steps(act(() -> sabbotFirstMenu(q, p)))),
                sabbotBye()));
    }
    static List<Step> sabbotAgain(Native950QDeathPlateau q, Player p) {
        return join(steps(me("Hello again."), say(S, "It's you again, eh? What ye after now?"), me("I wanted to ask you something.")), sabbotAgainMenu());
    }
    static List<Step> sabbotAgainMenu() {
        return steps(menu("Select an Option", labels("Where is your wife's house again?", "Why are you living in this cave?", "Can you tell me where the tunnel is?",
                        "Do you want me to get anything for you?", "I think that's it for now."),
                steps(say(S, HOUSE), menu("Select an Option", labels("Why are you living in this cave?", "Can you tell me where the tunnel is?", "I think that's it for now."),
                        join(sabbotWhy(), steps(act(Native950QDeathPlateauTalk::sabbotAgainMenu))),
                        join(sabbotTunnel(), steps(act(Native950QDeathPlateauTalk::sabbotAgainMenu))), sabbotBye())),
                join(sabbotWhy(), steps(act(Native950QDeathPlateauTalk::sabbotAgainMenu))),
                join(sabbotTunnel(), steps(act(Native950QDeathPlateauTalk::sabbotAgainMenu))),
                join(sabbotAnything(), steps(act(Native950QDeathPlateauTalk::sabbotAgainMenu))),
                sabbotBye()));
    }
    static List<Step> sabbotMenu() {
        return steps(menu("Select an Option", labels("Why are you living in this cave?", "Do you want me to get anything for you?", "I think that's it for now."),
                join(sabbotWhy(), steps(act(Native950QDeathPlateauTalk::sabbotMenu))),
                join(sabbotAnything(), steps(act(Native950QDeathPlateauTalk::sabbotMenu))), sabbotBye()));
    }

    /** "Mine rock wall": the rocks collapse into the new cavern, and Sabbot complains. */
    static void wallCollapsed(Native950QDeathPlateau q, Player p) {
        start(p, () -> steps(say(S, "Hey! Watch it! You humans don't know how to mine cleanly at all, do ya?"), me("Well it is pretty messy work."),
                say(S, "Excuses, excuses..."), perform(() -> q.cavernOpen(p))),
                () -> Native950QuestReach.ready(p) && Native950QuestReach.inside(p, 0, 2260, 4745, 2280, 4765));
    }
    /**
     * "Enter cavern": the first time, Sabbot hands over four rabbit sandwiches (with room in the backpack) before the
     * player climbs through; after that the cavern leads straight into the tunnel.
     */
    static void enterCavern(Native950QDeathPlateau q, Player p, WorldObject wall) {
        if ((q.questFlags(p) & SANDWICHES) != 0) { move(p, TUNNEL_START); return; }
        BooleanSupplier beside = () -> Native950QuestReach.beside(p, wall);
        start(p, () -> steps(say(S, "Hey. Take these."), act(() -> {
                    int stage = q.stage(p), next = q.flags(p) | SANDWICHES;
                    if (!q.valid(p) || stage < WALL_MINED || (q.flags(p) & SANDWICHES) != 0 || !q.legalRow(stage, next)) return steps(END);
                    if (!exchange(q, p, new Item[0], copies(RABBIT_SANDWICH, 4), () -> beside.getAsBoolean() && q.stage(p) == stage && (q.flags(p) & SANDWICHES) == 0,
                            () -> q.set(p, stage, next))) {
                        p.sendMessage("You don't have enough room in your backpack for the sandwiches.");
                        return steps(perform(() -> move(p, TUNNEL_START)));
                    }
                    return steps(item(RABBIT_SANDWICH, "Use these rabbit sandwiches to heal when your health gets low"), me("Thanks! Where did you get them?"),
                            say(S, "Freda keeps sending us them. She knows I hate tomato!"),
                            say(S, "Those caves'll likely be dangerous, and even if ya make it to the other side you'll face some trolls."),
                            say(S, "So, either I leave 'em to start stinkin' up the cave or you eat 'em. Either way is good with me!"),
                            perform(() -> move(p, TUNNEL_START)));
                })), beside);
    }

    // =================================================================================================== Freda
    private static final int F = FREDA;
    static List<Step> freda(Native950QDeathPlateau q, Player p, NPC n) {
        if (!q.valid(p)) return unsupported();
        switch (q.stage(p)) {
            case STARTED: return join(steps(me("Hello!"), say(F, "Well hello there! My, you're a cheerful one! How can I help you?")), fredaFirstMenu());
            case SABBOT_HELPED: return fredaSurveyRequest(q, p, n);
            case BOOTS:
                if (!Native950QuestExchange.owns(p, CLIMBING_BOOTS)) return steps(me("I'm sorry. I lost those boots you gave me."),
                        say(F, "Aww, don't mope like that. They were old and ragged, that's why I wanted them repaired, remember?"),
                        act(() -> exchange(q, p, new Item[0], new Item[]{new Item(CLIMBING_BOOTS)}, () -> Native950QuestReach.nearNpc(p, n) && q.at(p, BOOTS)
                                && !Native950QuestExchange.owns(p, CLIMBING_BOOTS), () -> { })
                                ? steps(item(CLIMBING_BOOTS, "Freda hands you some old climbing boots."),
                                        say(F, "Here, go and take these ones into town instead. Just try and keep a better hold on them all right?"), me("All right."))
                                : steps(say(F, "I've got plenty of other pairs you could go and fix up for me, but you don't seem like you've got the room to take any."),
                                        say(F, "Why not go and clear some space in your backpack and then come see me again, okay?"), me("That sounds like a good plan."))));
                return join(steps(me("Is the report ready?"), say(F, "You're pretty eager! No, I've barely started on it."), me("Awww..."),
                        say(F, "It'll be ready in its own time. Now, is there anything else you need?")), fredaMenu());
            case SPIKED:
                if (held(p, SPIKED_BOOTS) > 0) return fredaHandover(q, p, n);
                return steps(me("Is the report ready?"), say(F, "Not just yet. I need to polish it up a little. Have you got my boots?"),
                        me("No. Maybe if I go and get them you'll be ready."), say(F, "Aye, that sounds grand. I'll see you shortly."));
            case SURVEY: case SURVEY_READ:
                if (!Native950QuestExchange.owns(p, SURVEY_ITEM)) return steps(me("Freda, do you have another copy of that survey?"),
                        say(F, "Did you lose it, after all that effort I went to?"),
                        act(() -> exchange(q, p, new Item[0], new Item[]{new Item(SURVEY_ITEM)}, () -> Native950QuestReach.nearNpc(p, n)
                                && q.valid(p) && (q.stage(p) == SURVEY || q.stage(p) == SURVEY_READ) && !Native950QuestExchange.owns(p, SURVEY_ITEM), () -> { })
                                ? steps(say(F, "It's a good job I made a few extra copies, just in case you got hit by a troll or crushed in a landslide."),
                                        me("That's terrifyingly specific."), say(F, "Well, you can't be too careful."))
                                : steps(say(F, "I have a couple more copies, now you ask, but you don't have the space to take them."),
                                        me("Good point. Wait here while I empty my backpack."))));
                if (q.stage(p) == SURVEY) return join(steps(me("Hello, Freda."), say(F, "Hello. Is that survey coming in handy?"),
                        me("Well, I still need to take it along to Sabbot's cave and investigate the walls for tunnels."),
                        say(F, "Aye? Well you have fun with that. Is there anything else you need?")), fredaMenu());
                return join(steps(me("Hello, Freda."), say(F, "Hello there. Is that survey coming in handy?"), me("Well I took a look at it, and it seemed very simple."),
                        me("Was it really that complicated? I mean, now I know where to dig just by looking at the diagram you drew."),
                        say(F, "Lucky you! I wish I had a decent bit of mining to help me unwind. You have fun with that now!"),
                        say(F, "As for the survey, that was drawn by translating a stack of about two hundred pages of geological tests and observations."),
                        say(F, "Och, you think we used a picture of the cave? Bless you! We spent a week tracing every strata in that place!"),
                        me("That does sound quite complicated."),
                        say(F, "Don't you worry about it. I know you human types do like your nice, simple solutions. But we dwarves do things thoroughly!"),
                        say(F, "Is there anything else you need?")), fredaMenu());
            case WALL_MINED: return join(steps(me("Hello, Freda."), say(F, "Hello there. Is that survey coming in handy?"),
                    me("The survey was very useful! I found a secret tunnel, and it might well take me to Death Plateau!"),
                    say(F, "Oh, I'm so glad it turned out to be handy. You watch out for trolls!"), say(F, "Is there anything else you need?")), fredaMenu());
            case MET_MAP: return join(steps(me("Hello, Freda."), say(F, "Hello there. Is that survey coming in handy?"),
                    me("Well the tunnel is useful, but there is a troll lurking at the other end."),
                    say(F, "Well you take care now. You only have one life, so don't waste it."), me("Uh, yeah, one life. Right."),
                    say(F, "Anyway, that path of yours will never be useful if there is a troll there. So I suggest you go and deal with it."),
                    say(F, "Give it the old one-two! And don't be afraid to go for the goolies. They hate that!"), me("I'll try and keep that in mind."),
                    say(F, "Is there anything else you need?")), fredaMenu());
            case MAP_ANGRY: return join(steps(me("Hello, Freda."), say(F, "Hello there. Is that survey coming in handy?"),
                    me("Well the tunnel leads to where I want to go, but I managed to enrage the troll at the other end."),
                    say(F, "That couldn't have taken much. These trolls are pretty wild."), me("Do you have any tips for fighting trolls."),
                    say(F, "Well, if you're an archer or a magic user then you'll want to keep it at arm's length."),
                    say(F, "Keep running, and if it gets too close then try and snare it, or just down some good, hot food and keep going."),
                    say(F, "If you're a melee fighter then get yourself a decent, dwarven battle axe and go to town on the big, smelly blighter."),
                    say(F, "Yes, it might be bigger than you, but you just give it a couple of whacks round the legs and see how it feels after that!"),
                    say(F, "Is there anything else you need?")), fredaMenu());
            case MAP_KILLED: return join(steps(me("Hello, Freda."), say(F, "Hello there. Is that survey coming in handy?"),
                    me("It's been fantastic! I took care of a troll at the end of the tunnel I found, and now it is perfect for the guard to start ambushing trolls on the plateau!"),
                    say(F, "Och, that's grand news! I'm sure the Guard will be thrilled to hear that!"), me("Yes, I'm just off to tell them about it now."),
                    say(F, "Is there anything else you need before you go?")), fredaMenu());
            case COMPLETE: return join(steps(me("Hello, Freda."), say(F, "Hello there. I heard from some of the boys in town that you really gave those trolls a thrashing!"),
                    say(F, "You keep it up. Every little helps."), me("I will!"), say(F, "Anything else you need?")), fredaPostMenu(q, p, n));
            default: return steps(END);
        }
    }
    /** Transcript:Freda, "After Death Plateau": her ordinary menu plus "Can I buy some Climbing boots?". */
    static List<Step> fredaPostMenu(Native950QDeathPlateau q, Player p, NPC n) {
        return steps(menu("Select an Option", labels("Who are you?", "Aren't you afraid of the trolls up here?", "Can I buy some Climbing boots?", "That's all, thanks."),
                join(fredaWho(), steps(act(() -> fredaPostMenu(q, p, n)))),
                join(fredaAfraid(), steps(act(() -> fredaPostMenu(q, p, n)))),
                steps(say(F, "I don't see why not. Let me see what I've got in your size."),
                        menu("Select an Option", labels("Buy standard boots for 12gp.", "See full range of stock."),
                                steps(act(() -> buyBoots(q, p, n))),
                                steps(act(() -> fredasBoots(p, n))))),
                fredaBye()));
    }
    /**
     * "Buy standard boots for 12gp.": refused while any climbing boots are owned ("only if they don't already have the
     * boots"), then room, then 12 coins (backpack first, then the money pouch); the coins and the boots move in one
     * transaction. Every branch then "opens=Freda's Boots", a store this build has no stock table for.
     */
    static List<Step> buyBoots(Native950QDeathPlateau q, Player p, NPC n) {
        if (!q.at(p, COMPLETE) || !Native950QuestReach.nearNpc(p, n)) return steps(END);
        if (Native950QuestExchange.owns(p, CLIMBING_BOOTS)) return fredasBoots(p, n);
        if (p.getInventory().getFreeSlots() < 1)
            return steps(say(F, "Sorry, you don't have anywhere to put these."), act(() -> fredasBoots(p, n)));
        if (coins(p) < BOOTS_PRICE) {
            p.sendMessage("<col=eb2f2f>You can not afford that.</col>");
            return steps(say(F, "Oops, it looks like you're a little short there. That's 12 gold you need to buy these boots."), act(() -> fredasBoots(p, n)));
        }
        String refused = Native950TranscriptActions.buy(p, n, BOOTS_PRICE, CLIMBING_BOOTS, 1);
        if (refused != null) { p.sendMessage(refused); return steps(END); }
        return steps(item(CLIMBING_BOOTS, "You purchase the climbing boots."), act(() -> fredasBoots(p, n)));
    }
    /** Coins in the backpack and the money pouch. */
    static long coins(Player p) { return (long) Native950MoneyPouch.total(p) + held(p, COINS); }
    /** "opens=Freda's Boots": her store through the transcript owner (an honest refusal while no store table exists). */
    private static List<Step> fredasBoots(Player p, NPC n) {
        p.getDialogueManager().finishDialogue();
        Native950TranscriptActions.shop(p, n);
        return steps(END);
    }
    private static List<Step> fredaWho() {
        return steps(say(F, "I'm Freda, welcome to my humble home!"),
                say(F, "My husband, Sabbot, and I came here to start a trading post. You know, selling dwarven arms to the Guard."),
                say(F, "Then the trolls came and took over the plateau before we could get established, so I came to live here."), me("What about your husband?"),
                say(F, "That stubborn old mule won't leave the cave we were in! He'd rather die than let the trolls win."),
                say(F, "I send him soup and letters now and then, and those nice men in town make sure he's okay."), say(F, "Is there anything else you want?"));
    }
    private static List<Step> fredaAfraid() {
        return steps(say(F, "Not at all. There used to be a few around here, but I soon dealt with them."), me("How? Aren't trolls really fierce in combat?"),
                say(F, "Yes, but I'm fiercer!"),
                say(F, "I'll have you know I've not been a trader all my life. I do know which end of an axe will do the most damage to a troll."),
                say(F, "Besides, some of those nice young men from town give me a hand if the trolls come in numbers. But after the last time the trolls seem to have got the hint."),
                say(F, "It's astonishing what waving an axe at groin height will do to break the will of even the biggest troll!"),
                me("So why don't you live with your husband then?"),
                say(F, "Well, I can take on the occasional wandering troll, but a whole horde of them is something else entirely."),
                say(F, "This place may not be that safe, but at least it's not the middle of a warzone."), say(F, "Anything else I can help you with?"));
    }
    private static List<Step> fredaBye() { return steps(say(F, "Oh? Well you take care on your way back.")); }
    static List<Step> fredaFirstMenu() {
        return steps(menu("Select an Option", labels("Who are you?", "Aren't you afraid of the trolls up here?", "Do you know of any other way through the mountains?", "That's all, thanks."),
                join(fredaWho(), steps(act(Native950QDeathPlateauTalk::fredaFirstMenu))),
                join(fredaAfraid(), steps(act(Native950QDeathPlateauTalk::fredaFirstMenu))),
                steps(say(F, "I might do. Where are ya trying to get to?"),
                        me("Death Plateau. I have been asked by the commander of the guard to try and scout a new route up to attack the trolls."),
                        say(F, "Hmm...Death Plateau eh? I can't say I know another way up there."),
                        say(F, "I do know a few secret goat paths and climbing spots out there, you know? But nothing that'd be useful for the guard."),
                        say(F, "I can get away with scrambling about on my own over the paths with my climbing boots."),
                        say(F, "But you'd never get away with moving lots of men around. The trolls would see you coming from miles away."),
                        me("Thanks. I guess I'll keep looking."),
                        say(F, "You should go ask my husband, Sabbot. He's been living a lot closer to the plateau, and might have an idea."),
                        me("Thanks, I'll go check that out."), say(F, "Is there anything else before ya go?"), act(Native950QDeathPlateauTalk::fredaFirstMenu)),
                fredaBye()));
    }
    static List<Step> fredaMenu() {
        return steps(menu("Select an Option", labels("Who are you?", "Aren't you afraid of the trolls up here?", "That's all, thanks."),
                join(fredaWho(), steps(act(Native950QDeathPlateauTalk::fredaMenu))),
                join(fredaAfraid(), steps(act(Native950QDeathPlateauTalk::fredaMenu))), fredaBye()));
    }
    static List<Step> fredaSurveyRequest(Native950QDeathPlateau q, Player p, NPC n) {
        return steps(me("Hello there."), say(F, "Hello. How can I help you?"), me("Can I see the survey you and your husband did on the cave under Death Plateau?"),
                say(F, "What do you want that for?"),
                me("Well, I am looking for another way to get onto Death Plateau so the Guard can ambush the trolls. Your husband told me that there could be caves under it that I could use."),
                say(F, "Oh, he would go telling you that, the old duffer!"), me("You mean there aren't any?"),
                say(F, "There are some, but he doesn't understand that humans like you prefer running about and climbing over things instead of digging around."),
                me("He did seem a little...upset about the idea of rock climbing."),
                say(F, "Yes, that sounds about right! He's always hated it ever since I managed to get from Rimmington to Taverley overground faster than he went underground!"),
                say(F, "He tried going overground himself next time, slipped on some snow and ended up bashing his shoulder on a rock, bless him."),
                say(F, "Anyway, this survey. I can make a start on it after I get back from town. So you'll have to wait for me to be done with it."),
                say(F, "The survey we made is written in some very technical terms, and I'll need to dig out all the information for ya."),
                me("Is there any chance you could do this and then go into town?"),
                say(F, "Well I could, but I really need to get my climbing boots re-spiked. If I don't have that done I might run into trouble if the weather turns."),
                me("What if I went and got the boots fixed for you? Would you make a start on the survey then?"),
                say(F, "That sounds like a pretty good idea! You're on. I'll make a start while you go take care of this little job for me."),
                say(F, "Just go and see Dunstan. He knows how I like them. Good smith, that man - for a human, obviously."), me("Where does he live?"),
                say(F, "In one of the houses to the east of Burthorpe castle. His is the one in the middle."),
                say(F, "In fact, it would probably be quicker if you used the home teleport spell. It saves you running all the way there and then all the way back."),
                me("Thanks for the tip!"),
                act(() -> exchange(q, p, new Item[0], new Item[]{new Item(CLIMBING_BOOTS)}, () -> Native950QuestReach.nearNpc(p, n) && q.at(p, SABBOT_HELPED),
                        () -> q.set(p, BOOTS, 0))
                        ? steps(item(CLIMBING_BOOTS, "Freda hands you some old climbing boots."))
                        : steps(say(F, "Well will you look at that, you've got no space for these boots. Go and make some room. It'll give me a head start on this survey."),
                                me("Oh, okay. I'll be right back."))));
    }
    static List<Step> fredaHandover(Native950QDeathPlateau q, Player p, NPC n) {
        return steps(me("Is the report ready?"), say(F, "Aye, I just finished it about a minute before you walked in. You've got a good sense of timing."),
                me("That's great! I have your boots too, by the way."), say(F, "That's grand, I'll take them off your hands. Here's the report."),
                act(() -> {
                    // Transcript "With the spiked boots": "removes=all spiked boots" - every pair carried, as Dunstan takes every
                    // pair of climbing boots ("you will lose both pairs")
                    int boots = held(p, SPIKED_BOOTS);
                    if (boots <= 0 || !exchange(q, p, copies(SPIKED_BOOTS, boots), new Item[]{new Item(SURVEY_ITEM)},
                            () -> Native950QuestReach.nearNpc(p, n) && q.at(p, SPIKED) && held(p, SPIKED_BOOTS) == boots, () -> q.set(p, SURVEY, 0))) return steps(END);
                    return steps(item(SURVEY_ITEM, "Freda hands you her fresh copy of the survey."),
                            me("Thanks; I'll take this back to Sabbot's cave. Is there anything you want me to take to him?"),
                            say(F, "Nah, you're alright. He'd not accept it anyway the stubborn goat that he is!"));
                }));
    }
    /** "Using an item on Freda": the spiked boots are the hand-over; anything else is not needed. */
    static void itemOnFreda(Native950QDeathPlateau q, Player p, NPC n, int itemId) {
        if (itemId == SPIKED_BOOTS && q.at(p, SPIKED)) { start(p, () -> fredaHandover(q, p, n), () -> Native950QuestReach.nearNpc(p, n)); return; }
        start(p, () -> steps(say(F, "What's that then?"), me("I thought you might need this."), say(F, "Not really.")), () -> Native950QuestReach.nearNpc(p, n));
    }

    // =================================================================================================== Dunstan
    private static final int DU = DUNSTAN;
    static List<Step> dunstan(Native950QDeathPlateau q, Player p, NPC n) {
        if (!q.valid(p)) return unsupported();
        if (q.stage(p) == SPIKED) {
            // "Returning to Freda / Talking to Dunstan": the spare pair only without spiked boots, then his menu
            List<Step> out = steps(me("Hi!"), say(DU, "Hi! What can I do for you?"));
            if (!Native950QuestExchange.owns(p, SPIKED_BOOTS)) out.addAll(steps(
                    me("Could I get some more spiked boots please? I may have misplaced the ones you gave me."),
                    say(DU, "Oh that's a laugh! Freda would tan your hide and use you as troll-bait if she found out!"),
                    act(() -> exchange(q, p, new Item[0], new Item[]{new Item(SPIKED_BOOTS)}, () -> Native950QuestReach.nearNpc(p, n) && q.at(p, SPIKED)
                            && !Native950QuestExchange.owns(p, SPIKED_BOOTS), () -> { })
                            ? steps(say(DU, "Here, have these ones. They are an old pair Freda left here a while back. I'm sure she won't notice."),
                                    me("Thanks! I'll take these straight over to Freda!"))
                            : steps(say(DU, "I have a spare pair back here, but you need some space for them. Come back when you can take em, okay?"), me("I will.")))));
            out.addAll(dunstanSpikedMenu(q, p));
            return out;
        }
        return steps(me("Hi!"), say(DU, "Hi! Did you want something?"), dunstanMenu(q, p, n));
    }
    private static List<Step> dunstanAnvil() { return steps(say(DU, "So you're a smith are you?"), me("I dabble."), say(DU, "A fellow smith is welcome to use my anvil!"), me("Thanks!")); }
    private static List<Step> dunstanLater() { return steps(say(DU, "All right. Speak to you later then.")); }
    /**
     * Stage 30's menu. "Can you put some spikes on my climbing boots?": the quest transcript's refusal without an iron bar;
     * with one (Transcript:Dunstan, "has an iron bar but not the climbing boots" - Dunstan kept them) "I don't have them on me."
     */
    static List<Step> dunstanSpikedMenu(Native950QDeathPlateau q, Player p) {
        Step anythingElse = say(DU, "Anything else before I get on with my work?");
        return steps(menu("Select an Option", labels("Can you put some spikes on my climbing boots?", "Is it okay if I use your anvil?", "Nothing, thanks."),
                steps(say(DU, "For you, no problem."),
                        say(DU, "You do realise you can only use the climbing boots right now? The spiked boots can only be used in the Icelands but no-one's been able to get there for years!"),
                        menu("Select an Option", labels("Yes, but I still want them.", "Oh okay, I'll leave them thanks."),
                                steps(act(() -> held(p, IRON_BAR) > 0 ? steps(me("I don't have them on me.")) : steps(say(DU, "Sorry, I'll need an iron bar to make the spikes."))),
                                        anythingElse, act(() -> dunstanSpikedMenu(q, p))),
                                steps(anythingElse, act(() -> dunstanSpikedMenu(q, p))))),
                dunstanAnvil(), dunstanLater()));
    }
    private static Step dunstanMenu(Native950QDeathPlateau q, Player p, NPC n) {
        return menu("Choose an option:", labels("Can you put some fresh spikes on these climbing boots for me?", "Is it okay if I use your anvil?",
                        "Can you repair my items for me?", "Nothing, thanks."),
                steps(act(() -> {
                    if (held(p, CLIMBING_BOOTS) <= 0) return steps(say(DU, "Really? What boots?"), me("I...don't...know!"),
                            say(DU, "Maybe you should check with Freda if you don't know where you left them."));
                    return steps(say(DU, "Hey, these are Freda's boots. Where did you get them?"), me("She gave them to me to get re-spiked. Can you do it, please?"),
                            say(DU, "Oh, I suppose so. There you go then, here are your boots."),
                            act(() -> {
                                // "If you happen to have your own pair of climbing boots with you too, you will lose both pairs."
                                int boots = held(p, CLIMBING_BOOTS);
                                if (boots <= 0 || !exchange(q, p, copies(CLIMBING_BOOTS, boots), new Item[]{new Item(SPIKED_BOOTS)},
                                        () -> Native950QuestReach.nearNpc(p, n) && q.at(p, BOOTS) && held(p, CLIMBING_BOOTS) == boots, () -> q.set(p, SPIKED, 0))) return steps(END);
                                return steps(item(SPIKED_BOOTS, "Dunstan quickly repairs the old boots."));
                            }));
                })),
                dunstanAnvil(),
                steps(say(DU, "Of course I can, though the materials may cost you. Just hand me what you've got and I'll have a look.")),
                dunstanLater());
    }

    // =================================================================================================== The Map
    private static final int M = THE_MAP;
    static List<Step> mapMenu(Native950QDeathPlateau q, Player p) {
        return steps(menu("Select an Option", labels("Who are you?", "What are you doing here?", "Prepare to die, troll!", "Err, I've got to be going now."),
                steps(act(() -> mapWho(q, p))), steps(act(() -> mapWhat(q, p))), mapAnger(q, p), mapGoing(q, p)));
    }
    static List<Step> mapWho(Native950QDeathPlateau q, Player p) {
        return steps(say(M, "I's The Map."), me("The map?"),
                say(M, "Yus. I's got the map, so me and me mates can hav a look around fer ways t' get down t' hooman town for the fightin'."),
                me("You have a map to Burthorpe? Who made it?"), say(M, "Big boss made it. But den I ate it."), me("You...ate the map?"),
                say(M, "Yus. Den the uvver trolls say mean fings."), say(M, "'Lookit dis stoopid troll. He so stoopid he eats the map."),
                say(M, "Den dey all called me The Map from den on."),
                menu("Select an Option", labels("What happened next?", "What are you doing here?", "Prepare to die, troll!", "Err, I've got to be going now."),
                        join(mapNext(), steps(act(() -> mapMenu(q, p)))), steps(act(() -> mapWhat(q, p))), mapAnger(q, p), mapGoing(q, p)));
    }
    static List<Step> mapWhat(Native950QDeathPlateau q, Player p) {
        return steps(say(M, "I's lost!"), say(M, "Me and da lads, we was lookin' for a way down to hooman town."),
                say(M, "The boss, he say 'You, you carry dis map I's made and go down to fight'."), say(M, "Den, I eat the map. And all de uvvers get angry."),
                say(M, "And now I is lost..."),
                menu("Select an Option", labels("Who are you?", "What happened next?", "Prepare to die, troll!", "Err, I've got to be going now."),
                        steps(act(() -> mapWho(q, p))), join(mapNext(), steps(act(() -> mapMenu(q, p)))), mapAnger(q, p), mapGoing(q, p)));
    }
    private static List<Step> mapNext() {
        return steps(say(M, "Den, we's lost on dis slope. We's got no food. We's got no map."), say(M, "So...I ate everyone."), me("You ate everyone."),
                say(M, "Well dey was dead when I did it. So dat's okay."), me("Well, if you were starving and they were dead..."),
                say(M, "Yus. Some of dem try and pretend to be alive still, but I is smart troll. Dey no fool me."), me("Uh..."), say(M, "Hey, is you dead? Just checkin'."));
    }
    private static List<Step> mapAnger(Native950QDeathPlateau q, Player p) {
        return steps(act(() -> { p.getDialogueManager().finishDialogue(); Native950QDeathPlateauEncounter.anger(q, p); return steps(END); }));
    }
    private static List<Step> mapGoing(Native950QDeathPlateau q, Player p) {
        return join(steps(say(M, "No! You is food! I eat you!")), mapAnger(q, p));
    }

    // =================================================================================================== the ambush archers
    /**
     * Transcript:Archer (Burthorpe), "Conversation 3 (ambush point)" and "Conversation 4 (ambush point)": one line set per
     * archer (which archer says which is not recorded; the store-room one stands on the first tile).
     */
    static List<Step> archer(NPC n) {
        int a = ARCHER;
        if (ambushArcher(n) == 1) return steps(me("How are things going?"), say(a, "Eh, I can't complain."), me("Are you having any trouble with the trolls?"),
                say(a, "It's not the trolls that bother me out here. It's the lack of a decent bedroll."),
                say(a, "That and having to come to work every day through that jungle-gym downstairs."),
                say(a, "Still, it could be worse. I once spent a week trapped in the store room before they got rid of that bloody combination lock!"));
        return steps(me("How are things going?"), say(a, "G'day mate. Things are goin' great."), say(a, "Snipin' at trolls is great work. Out in the open air..."),
                me("So you're enjoying yourself?"), say(a, "Beats bein' stuck in a castle all day, mate!"));
    }

    // =================================================================================================== Ambush Commander
    private static final int AC = AMBUSH_COMMANDER;
    static List<Step> commander(Native950QDeathPlateau q, Player p, NPC n) {
        if (!q.valid(p)) return unsupported();
        List<Step> out = steps(me("Hello."), say(AC, "Good day. Come to see how things are going?"));
        int done = runs(q.questFlags(p));
        if (done < MAX_RUNS && held(p, Native950QDeathPlateau.supplies(done + 1)) > 0) out.addAll(deliver(q, p, n));
        if (missingRunLamps(q, p) > 0) {
            out.add(me("Can I have those reward lamps that you owe me?"));
            out.add(act(() -> {
                int[] missing = new int[MAX_RUNS + 1]; List<Item> give = new java.util.ArrayList<>();
                int total = missingRunLamps(q, p, missing);
                if (total <= 0) return null;
                for (int run = 1; run <= MAX_RUNS; run++) for (int i = 0; i < missing[run]; i++) give.add(new Item(runLamp(run)));
                if (!exchange(q, p, new Item[0], give.toArray(new Item[0]), () -> Native950QuestReach.nearNpc(p, n) && missingRunLamps(q, p) == total, () -> { })) {
                    p.sendMessage("You do not have enough room for the reward lamps.");
                    return null;
                }
                return steps(say(AC, "Of course. Thanks again for the supplies."), me("You're welcome."));
            }));
        }
        out.add(me("Has there been any activity from the trolls?"));
        out.add(say(AC, "Not a lot. I think they are up to something, but we'll be ready for them."));
        out.add(act(() -> q.at(p, COMPLETE) && runs(q.questFlags(p)) < MAX_RUNS ? steps(say(AC, "We still need some more supplies though. Please speak to Denulth if you have a chance.")) : null));
        return out;
    }
    /** "Actually, I've come to drop off these supplies!": the run's crate for its three lamps; varbit 10857 fills the outpost. */
    static List<Step> deliver(Native950QDeathPlateau q, Player p, NPC n) {
        return steps(me("Actually, I've come to drop off these supplies!"), act(() -> {
            if (!q.at(p, COMPLETE)) return steps(END);
            int flags = q.flags(p), done = runs(flags), run = done + 1;
            if (run > MAX_RUNS || held(p, Native950QDeathPlateau.supplies(run)) <= 0) return null;
            int next = withRuns(flags, run);
            if (!q.legalRow(COMPLETE, next)) return steps(END);
            if (!exchange(q, p, new Item[]{new Item(Native950QDeathPlateau.supplies(run))}, copies(runLamp(run), LAMPS_PER_RUN),
                    () -> Native950QuestReach.nearNpc(p, n) && q.at(p, COMPLETE) && q.flags(p) == flags, () -> q.set(p, COMPLETE, next))) {
                p.sendMessage("You do not have enough room for the reward lamps.");
                return steps(END);
            }
            List<Step> out = steps(say(AC, "Thanks. These supplies will come in handy. Here, have your reward."));
            if (run < MAX_RUNS) out.add(say(AC, "We still need some more supplies though. Please speak to Denulth if you have a chance."));
            return out;
        }));
    }
    static void suppliesOnCommander(Native950QDeathPlateau q, Player p, NPC n, int itemId) {
        if (!q.at(p, COMPLETE)) return;
        int run = runs(q.questFlags(p)) + 1;
        if (run > MAX_RUNS || itemId != Native950QDeathPlateau.supplies(run)) { p.sendMessage("Nothing interesting happens."); return; }
        start(p, () -> deliver(q, p, n), () -> Native950QuestReach.nearNpc(p, n));
    }
    static int missingRunLamps(Native950QDeathPlateau q, Player p) { return missingRunLamps(q, p, new int[MAX_RUNS + 1]); }
    private static int missingRunLamps(Native950QDeathPlateau q, Player p, int[] perRun) {
        if (!q.at(p, COMPLETE)) return 0;
        int flags = q.questFlags(p), total = 0;
        for (int run = 1; run <= runs(flags); run++) {
            perRun[run] = (int) Math.max(0, LAMPS_PER_RUN - runLampsRubbed(flags, run) - ownedCount(p, runLamp(run)));
            total += perRun[run];
        }
        return total;
    }
}
