package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QASoulsBane.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Transcript:A Soul's Bane - Launa, Brana, Tolna (rift and surface). */
final class Native950QASoulsBaneTalk {
    private final Native950QASoulsBane q;

    Native950QASoulsBaneTalk(Native950QASoulsBane q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    void launa(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == 0) start(p, () -> startQuest(p), guard);
        else if (s == STARTED) start(p, () -> launaStarted(p), guard);
        else if (s == RAGE_DONE) start(p, () -> launaRoom(p, true, "I managed to defeat the monsters in the room!",
                "Have you found him then?", "Sorry, I've yet to enter the next room.", "Please hurry!"), guard);
        else if (s == FEAR_DONE) start(p, () -> launaRoom(p, true, "I've overcome fear in the second room and an exit has been illuminated.",
                "What can you see?", "Erm, I haven't actually ventured through yet.", "What are you waiting for? he must be so afraid in that place."), guard);
        else if (s == CONF_DONE) start(p, () -> launaRoom(p, true, "Hi. I have prevailed over a third room.",
                "Are you any closer to finding my son?", "I think I may be getting closer.", "Please don't waste my time."), guard);
        else if (s == HOPE_DONE || s == TOLNA_MET) start(p, () -> launaFound(p), guard);
        else if (s == HEADS_DEAD) start(p, () -> steps(
                me("I have returned your son to his normal state!"),
                say(LAUNA, "And you've spoken to him?!?"),
                me("Er, no, sorry. I just came back here to tell you."),
                say(LAUNA, "What are you waiting for, bring him back to me!"), END), guard);
        else if (s >= RETURNED) start(p, () -> steps(say(LAUNA, "Thank you for bringing my family home."), END), guard);
        else start(p, () -> launaProgress(p, s), guard);
    }

    private List<Step> startQuest(Player p) {
        return steps(me("Hi there."),
                say(LAUNA, "Hello."),
                me("What's this big hole in the ground all about?"),
                say(LAUNA, "Oh I wish I knew for sure... All I do know is that it opened seemingly by itself few months ago. It was first discovered by the students over at the Varrock Dig Site, a few of which have gone down there but never returned. They told me about it straight way."),
                me("So why is it important to you?"),
                say(LAUNA, "A few reasons, but I think the situation is beyond help now."),
                me("What situation? Maybe I can help."),
                say(LAUNA, "I suppose it wouldn't hurt to tell you. I'm waiting to see my son Tolna. Don't suppose you've seen him?"),
                me("Your son Tolna? I don't know, what does he look like?"),
                say(LAUNA, "I don't really know."),
                me("You don't know what your own son looks like?"),
                say(LAUNA, "No. You see I haven't seen him for... for.... 25 years now. He just ran away one day and never returned. I'm hoping he's down this rift as I know he headed in this direction. My husband went to look, but he hasn't returned for days."),
                menu("Select an Option", labels(
                        "Would you like me to go down to look for your husband and son?",
                        "Surely by now they'd both be dead?"),
                        steps(me("Would you like me to go down to look for your husband and son?"),
                                accept(p, KEY, "A Soul's Bane",
                                        steps(say(LAUNA, "You would do that? Oh thank you so much!"),
                                                me("Don't worry. I'll investigate."),
                                                say(LAUNA, "Thank you. You can use the rope that's attached at the edge to get into the rift."),
                                                me("No problem."),
                                                say(LAUNA, "Be careful."), END),
                                        steps(me("On second thought..."), say(LAUNA, "I understand."), END))),
                        steps(me("Surely by now they'd both be dead?"),
                                say(LAUNA, "What?!?!"),
                                me("Oops."),
                                say(LAUNA, "How could you say such a thing? Get away from me!"), END)),
                END);
    }

    private List<Step> launaStarted(Player p) {
        return steps(me("Hi."),
                say(LAUNA, "Have you discovered anything yet?"),
                me("Sorry, what am I supposed to do again?"),
                say(LAUNA, "Go into the rift beside me and find my husband and son!"),
                me("Ah, I'm on my way!"), END);
    }

    private List<Step> launaProgress(Player p, int s) {
        if (s == STARTED || (s < RAGE_DONE)) {
            return steps(me("Hi, I've been down into the rift and I found a strange room. I also heard a voice claiming to be Tolna."),
                    say(LAUNA, "My son! What did he say?"),
                    me("He said, 'Why should I, Tolna, be trapped in such a wretched place? Feel my ANGER!'."),
                    say(LAUNA, "Who can be surprised at his frustration?"),
                    me("It's a very aggressive room. I think I need to defeat the monsters in there."),
                    say(LAUNA, "Don't waste my time, his life could depend on you."), END);
        }
        if (s < FEAR_DONE) {
            return steps(me("Hi. I've made my way into a second room. I heard your son's voice again as well."),
                    say(LAUNA, "What did he say? what did he say?"),
                    me("'It's so quiet and dark. I FEAR I may never escape this horrid place. Mum, help me!'"),
                    say(LAUNA, "You must save him! Help him get over his fear!"), END);
        }
        if (s < CONF_DONE) {
            return steps(me("Hi, I've journeyed through to a third room. Your son's voice spoke as I entered."),
                    say(LAUNA, "Really? What did he say?"),
                    me("Simply, 'Where am I? How long have I been here? Am I still the person I once was? I hate my CONFUSION'."),
                    say(LAUNA, "You have to help him overcome his confusion!"), END);
        }
        return steps(me("I have travelled through to a fourth room. As I entered your son's voice spoke to me!"),
                say(LAUNA, "Oh my! What did he say?"),
                me("He said, 'What's the point? Why do I defy such HOPELESSNESS? No-one will ever help me'."),
                say(LAUNA, "You must fight to give him back his hope!"),
                me("Can I succeed?"),
                say(LAUNA, "Of course you can!"), END);
    }

    private List<Step> launaRoom(Player p, boolean cleared, String a, String b, String c, String d) {
        return steps(me(a), say(LAUNA, b), me(c), say(LAUNA, d), END);
    }

    private List<Step> launaFound(Player p) {
        return steps(me("I've found your son."),
                say(LAUNA, "You have?"),
                me("And your husband, but I'm afraid your son is no longer physically what he once was."),
                say(LAUNA, "Can you save them?"),
                me("I will try."),
                say(LAUNA, "Thank you."), END);
    }

    void brana(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s >= HEADS_DEAD) start(p, () -> steps(
                me("I think I've saved your son."),
                say(BRANA, "Please talk to him, make sure he's OK!"), END), guard);
        else start(p, () -> steps(
                me("Are you ok?"),
                say(BRANA, "Please! You must help my son! He's beyond sense."),
                me("But how can I help?"),
                say(BRANA, "I take it you have travelled through the mental dilemmas of my son, as I have."),
                me("That's correct."),
                say(BRANA, "Now you must do what I cannot, conquer the physical dilemma!"),
                me("I will try."),
                say(BRANA, "Thank you stranger."), END), guard);
    }

    void tolna(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        int id = n.getId();
        if (id == TOLNA_TALK && s == HEADS_DEAD) {
            start(p, () -> tolnaRescue(p), guard);
            return;
        }
        if ((id == TOLNA_SURFACE || id == TOLNA_TALK) && s == RETURNED) {
            start(p, () -> tolnaComplete(p), guard);
            return;
        }
        if (s >= COMPLETE) {
            start(p, () -> tolnaPost(p), guard);
            return;
        }
        start(p, () -> steps(say(TOLNA_TALK, "Why should I speak to you? Besides, I'm no longer the boy you once knew."), END), guard);
    }

    private List<Step> tolnaRescue(Player p) {
        return steps(me("Tolna?"),
                say(TOLNA_TALK, "Sorry? What happened?"),
                me("You've been trapped down here for years, I've come to rescue you on behalf of your parents."),
                say(TOLNA_TALK, "Oh yeah. I was looking for the legacy of a civilisation that used to live down here."),
                say(BRANA, "Son!"),
                say(TOLNA_TALK, "Father? Oh. I'm so sorry, can you ever forgive me?"),
                say(BRANA, "Don't worry, I'm just glad you're back to yourself. Are you OK?"),
                say(TOLNA_TALK, "I'm fine, my memories are slowly returning. How's mother?"),
                say(BRANA, "She misses you dearly!"),
                say(TOLNA_TALK, "Where is she?"),
                me("She's up at the surface waiting for you."),
                say(BRANA, "Thank you traveller, I'm glad my wife and I never gave up hope. We should return to her and tell her the good news."),
                say(TOLNA_TALK, "Thank you so much, I truly owe you for your help."),
                me("I'm just glad I could help!"),
                perform(() -> {
                    if (q.at(p, HEADS_DEAD)) {
                        q.set(p, RETURNED, 0);
                        q.rift.leaveToSurface(p, false);
                    }
                }), END);
    }

    private List<Step> tolnaComplete(Player p) {
        return steps(me("Hello Tolna."),
                say(TOLNA_SURFACE, "Hi. Thanks again for saving me, I'm so glad to be out of that horrible place. I was foolish to ignore my parents' warnings when I ran away that day. Luckily I've been able to patch things up with them so they've returned home with peace of mind."),
                me("What exactly happened to you down there?"),
                say(TOLNA_SURFACE, "I managed to find the remnants of the ancient civilisation that the stories talked about. It seems people used to worship a god there years ago in numbers far greater than a simple cult following. Sadly there is little remaining so I have nothing else to tell. As soon as I entered this area the ground swallowed me whole. I felt there was something watching, waiting. It's like there is some evil power under the ground that wanted me to suffer. As if it got some sort of empowerment from it. At least whatever it is, it doesn't want to reveal itself to the world yet..."),
                me("At least we have a warning. Did you manage to retrieve anything?"),
                say(TOLNA_SURFACE, "Not really, just a few coins, which you're welcome to have."),
                me("Thanks. So what are you going to do now?"),
                say(TOLNA_SURFACE, "I've decided to keep open the rift. There is a part of it that is perfectly laid out for combat training and remnants of my subconscious remain in there. I want to show people the problems I have faced, so that they may learn from them. You're welcome to go down there and practice fighting any time."),
                me("Thanks."),
                perform(() -> {
                    if (!q.at(p, RETURNED)) return;
                    if (p.getInventory().getFreeSlots() < 2) {
                        p.sendMessage("You need to clear two spaces in your backpack to accept your reward.");
                        return;
                    }
                    Native950QuestRewards.complete(p, q, RETURNED, 0, REWARD, () -> q.at(p, RETURNED));
                }), END);
    }

    private List<Step> tolnaPost(Player p) {
        if (Native950QuestRewards.owed(p, q)) {
            return steps(say(TOLNA_SURFACE, "You still have a reward waiting."),
                    perform(() -> Native950QuestRewards.claim(p, q, REWARD, () -> true)), END);
        }
        return steps(me("Hello again. Can you tell me about this training area?"),
                say(TOLNA_SURFACE, "Of course, if you enter the rift next to me, you'll find a large dungeon filled with four kinds of beasts. You will recognise them from the gauntlet in which you helped me."),
                me("OK, I didn't have too many problems beating them before."),
                say(TOLNA_SURFACE, "You might find it harder now! At least one is bound to cause you some sort of threat. Be careful! There isn't much in the way of items or treasure down there, it's purely for practicing your combat!"),
                me("Thanks."), END);
    }
}
