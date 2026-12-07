package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QMurderMystery.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Murder Mystery's conversations and message boxes, from Transcript:Murder Mystery and the NPC transcripts of the Sinclairs,
 * Gossip and Poison Salesman (RS3 wiki, read 3 Oct 2026). Lines are the transcripts' own, including their {{sic}} spellings
 * and page breaks; menu titles are the transcript's "Select an Option".
 *
 * <p>APPROXIMATED / NARRATED (see reports/quests10/murder-mystery.md): the Quest Overview of the start is the shared Accept
 * Quest / Not Right Now menu; the red chat lines that retail repeats in a pop-up are chat lines only; three transcript gaps
 * ({{tmissing}}: David shown green thread, and the "You tell the guard about ..." box for Anna, Elizabeth and Frank) are left
 * out rather than invented, so those branches go straight to the next recorded line.
 */
final class Native950QMurderMysteryDialogue {
    private Native950QMurderMysteryDialogue() { }

    static final String TITLE = "Select an Option";
    static final String LOOK_AROUND = "Look around and investigate who might be responsible. The Sarge said every murder leaves clues to who done it, but frankly we're out of our depth here.";

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    /** One or more message boxes (a barrel's find, a print that does not match, ...). */
    static void boxes(Player p, BooleanSupplier guard, String... lines) {
        List<Step> out = new ArrayList<>();
        for (String line : lines) out.add(box(line));
        start(p, () -> out, guard);
    }
    private static List<Step> unsupported() { return steps(box("Your saved Murder Mystery progress is not supported by this version. It has been kept unchanged.")); }

    // ================================================================= the guard
    static void guard(Native950QMurderMystery q, Player p, NPC n) { start(p, () -> guardScript(q, p, n), () -> Native950QuestReach.nearNpc(p, n)); }
    private static List<Step> guardScript(Native950QMurderMystery q, Player p, NPC n) {
        final int g = n.getId();
        if (!q.valid(p)) return unsupported();
        int s = q.stage(p);
        if (s == 0) {
            // APPROXIMATED: retail opens the Quest Overview for Accept Quest / Not Right Now.
            return steps(me("What's going on here?"),
                    say(g, "Oh, it's terrible! Lord Sinclair has been murdered and we don't have any clues as to who or why. We're totally baffled!"),
                    say(g, "If you can help us we will be very grateful."),
                    accept(p, KEY, "Murder Mystery",
                            steps(me("Sure, I'll help!"), say(g, "Thanks a lot!"), me("What should I be doing to help?"), say(g, LOOK_AROUND)),
                            steps(me("You should do your own dirty work."),
                                    say(g, "Get lost then, this is private property! ...Unless you'd like to be taken in for questioning yourself?"))));
        }
        if (s >= COMPLETE) {
            if (Native950QuestRewards.owed(p, q))
                return steps(say(g, "Please accept this reward from the family!"), act(() -> q.claim(p, n) ? null : steps(END)));
            return steps(say(g, "Excellent work on solving the murder! All of the guards I know are very impressed, and don't worry, we have the murderer under guard until they can be taken to trial."),
                    me("Is there anything else I can do? Seems awfully quiet up at the house, considering their sibling has just been arrested."),
                    say(g, "Nothing right now, we have it all under control."));
        }
        return steps(menu(TITLE, labels("What should I be doing to help again?", "How did Lord Sinclair die?", "I know who did it!"),
                steps(me("What should I be doing to help?"), say(g, LOOK_AROUND)),
                steps(me("How did Lord Sinclair die?"),
                        say(g, "Well, it's all very mysterious. Mary, the maid, found the body in the study next to his bedroom on the east wing of the ground floor."),
                        say(g, "The door was found locked from the inside, and he seemed to have been stabbed, but there was an odd smell in the room. Frankly, I'm stumped.")),
                steps(act(() -> knows(q, p, n)))));
    }
    static final String[] SITE_NAME = {"compost heap", "beehive", "drain", "spiders nest", "fountain", "Sinclair Crest"};
    /** "You tell the guard about ..." (only Bob, Carol and David are recorded; David's line names the fountain's mosquitos, as the transcript has it). */
    static final String[] TOLD = {null, "You tell the guard about the beehive.", "You tell the guard about the drain.", "You tell the guard about the mosquitos at the fountain.", null, null};
    private static List<Step> knows(Native950QMurderMystery q, Player p, NPC n) {
        final int g = n.getId();
        if (!q.at(p, STARTED)) return steps(END);
        int m = q.murderer(p);
        String who = NAMES[m], whose = FEMALE[m] ? "her" : "his";
        if (q.conclusive(p)) {
            return steps(me("I know who did it!"), me("I have conclusive proof who the killer was."),
                    say(g, "You do? That's excellent work. Lets hear it then."),
                    me("I don't think it was an intruder, and I don't think Lord Sinclair was killed by being stabbed."),
                    say(g, "Hmmm? Really? Why not?"),
                    me("Nobody heard the guard dog barking, which it would have if it had been an intruder who was responsible."),
                    me("Nobody heard any signs of a struggle either. I think the knife was there to throw suspicion away from the real culprit."),
                    say(g, "Yes, that makes sense. But who did do it then?"),
                    box("You prove to the guard the thread matches " + who + "'s clothes."),
                    say(g, "Yes, I'd have to agree with that... but we need more evidence!"),
                    box("You prove to the guard " + who + " did not use poison on the " + SITE_NAME[m] + "."),
                    say(g, "Excellent work - have you considered a career as a detective? But I'm afraid it's still not quite enough..."),
                    box("You match " + who + "'s finger prints with those on the dagger found in the body of Lord Sinclair."),
                    say(g, "Yes. There's no doubt about it. It must have been " + who + " who killed " + whose + " father. All of the guards must congratulate you on your excellent work in helping us to solve this case."),
                    say(g, "We don't have many murders here in Gielinor and I'm afraid we wouldn't have been able to solve it by ourselves. We will hold her here under house arrest until such time as we bring her to trial."),
                    say(g, "You have our gratitude, and I'm sure the rest of the family's as well, in helping to apprehend the murderer. I'll just take the evidence from you now."),
                    act(() -> q.handOver(p, n)
                            ? steps(box("You hand over all the evidence."), say(g, "Please accept this reward from the family!"), act(() -> { q.finish(p, n); return steps(END); }))
                            : steps(END)));
        }
        List<String> labels = new ArrayList<>();
        List<List<Step>> branches = new ArrayList<>();
        if (q.holdsThread(p)) {
            labels.add("I have proof that it wasn't any of the servants.");
            branches.add(steps(me("I have proof that it wasn't any of the servants!"), me("All the servants dress in black so it couldn't have been one of them."),
                    say(g, "That's some good work there. I guess it wasn't a servant. You still haven't proved who did do it though.")));
        }
        if (q.has(p, PROOF)) {
            labels.add("I have proof one of the family lied about the poison.");
            List<Step> b = steps(me("I have proof that " + who + " is lying about the poison."), say(g, "Oh really? How did you get that?"));
            if (TOLD[m] != null) b.add(box(TOLD[m]));
            b.add(say(g, "Hmm. That's some good detective work there. We need more evidence before we can close the case though. Keep up the good work!"));
            branches.add(b);
        }
        if (q.holdsKillersPrint(p)) {
            labels.add("I have the finger prints of the culprit.");
            branches.add(steps(me("I have the finger prints of the culprit!"),
                    me("I have " + who + "'s finger prints here. You can see for yourself they match the finger prints on the murder weapon exactly."),
                    say(g, "... I'm impressed. How on earth did you think of something like that? I've never heard of such a technique for finding criminals before!"),
                    say(g, "This will come in very handy in the future but we can't arrest someone on just this. I'm afraid you'll still need to find more evidence before we can close this case completely.")));
        }
        if (labels.size() == 1) return join(steps(me("I know who did it!")), branches.get(0)); // "With only one piece of evidence, the dialogue goes straight to that option."
        if (labels.size() > 1) {
            @SuppressWarnings("unchecked") List<Step>[] arr = branches.toArray(new List[0]);
            return steps(me("I know who did it!"), menu(TITLE, labels.toArray(new String[0]), arr));
        }
        return steps(me("I know who did it!"), say(g, "Really? That was quick work! Who?"),
                menu(TITLE, labels("It was an intruder!", "The butler did it!", "It was one of the servants!", "It was one of his family!"),
                        steps(me("It was an intruder!"),
                                say(g, "That's what we were thinking too. That someone broke in to steal something, was discovered by Lord Sinclair, stabbed him and ran."),
                                say(g, "It's odd that apparently nothing was stolen though... Find out something has been stolen,"),
                                say(g, "and the case is closed, but the murdered man was a friend of the King, and it's more than my job's worth not to investigate fully.")),
                        steps(me("The butler did it!"),
                                say(g, "I hope you have proof to that effect. We have to arrest someone for this and it seems to me that only the actual murderer would gain by falsely accusing someone."),
                                say(g, "Although having said that the butler is kind of shifty looking...")),
                        steps(me("It was one of the servants!"), say(g, "Oh really? Which one?"),
                                menu(TITLE, labels("It was one of the women...", "It was one of the men..."),
                                        steps(me("It was one of the women"), say(g, "Oh really? Which one?"),
                                                menu(TITLE, labels("It was SO obviously Louisa the cook.", "It MUST have been Mary the maid."), accuse(g), accuse(g))),
                                        steps(me("It was one of the men..."), say(g, "Oh really? Which one?"),
                                                menu(TITLE, labels("It can ONLY be Donovan the handyman.", "Pierre the dog handler. No question.", "Hobbes the butler. The butler ALWAYS did it.",
                                                        "You MUST know it was Stanford The Gardener..."), accuse(g), accuse(g), accuse(g), accuse(g))))),
                        steps(me("It was one of his family!"), say(g, "Oh really? Which one?"),
                                menu(TITLE, labels("It was one of the women...", "It was one of the men..."),
                                        steps(me("It was one of the women..."), say(g, "Oh really? Which one?"),
                                                menu(TITLE, labels("I KNOW it was Anna.", "I am SO sure it was Carol.", "I'll bet you ANYTHING it was Elizabeth."), accuse(g), accuse(g), accuse(g))),
                                        steps(me("It was one of the men..."), say(g, "Oh really? Which one?"),
                                                menu(TITLE, labels("I'm certain it was Bob.", "It was David. No doubt about it.", "If it wasn't Frank I'll eat my shoes!"), accuse(g), accuse(g), accuse(g)))))));
    }
    private static List<Step> accuse(int g) {
        return steps(box("You tell the guard who you suspect of the crime."),
                say(g, "Great work. Show me the evidence, and we'll take them to the dungeons."),
                say(g, "You DO have evidence of their crime, right?"),
                me("Uh...."),
                say(g, "Tch. You wouldn't last a day in the guards with sloppy thinking like that. Come see me when you have some proof of your accusations."));
    }

    // ================================================================= the Sinclairs
    static final String[][] FAMILY_GREETING = {{"Oh really? What do you want to know then?"}, {"I suppose I had better talk to you then."}, {"Well, ask what you want to know then."},
            {"And? Make this quick, I have better things to do than be interrogated by halfwits all day."}, {"What's so important you need to bother me with then?"},
            {"Good for you. Now what do you want?", "...And can you spare me any money? I'm a little short..."}};
    static final String[] THREAD_SHOWN = {"You show Anna the thread from the study.", "You show him the thread you discovered.", "You show Carol the thread found at the crime scene.",
            "You show him the thread you found on the study window", "You show her the thread from the study window.", "Frank examines the thread from the crime scene."};
    static void family(Native950QMurderMystery q, Player p, NPC n, int who) {
        if (q.valid(p) && q.stage(p) == 0) { p.sendMessage(FEMALE[who] ? "She is ignoring you." : "He is ignoring you."); return; }
        start(p, () -> familyScript(q, p, n, who), () -> Native950QuestReach.nearNpc(p, n));
    }
    private static List<Step> familyScript(Native950QMurderMystery q, Player p, NPC n, int who) {
        final int f = n.getId();
        if (!q.valid(p)) return unsupported();
        if (q.stage(p) >= COMPLETE) return steps(say(f, "Apparently you aren't as stupid as you look."));
        List<Step> out = steps(me("I'm here to help the guards with their investigation."));
        for (String line : FAMILY_GREETING[who]) out.add(say(f, line));
        List<String> labels = new ArrayList<>();
        List<List<Step>> branches = new ArrayList<>();
        labels.add("Who do you think was responsible?");
        branches.add(join(steps(me("Who do you think was responsible?")), familyWho(f, who)));
        labels.add("Where were you when the murder happened?");
        branches.add(join(steps(me("Where were you when the murder happened?")), familyWhere(f, who)));
        if (q.holdsThread(p)) {
            labels.add("Do you recognise this thread?");
            branches.add(join(steps(me("Do you recognise this thread?"), box(THREAD_SHOWN[who])), familyThread(f, who, THREAD_OF[who] == q.thread(p))));
        }
        if (q.has(p, SALESMAN_TOLD)) {
            labels.add("Why'd you buy poison the other day?");
            branches.add(join(steps(me("Why'd you buy poison the other day?"), perform(() -> q.mark(p, asked(who)))), familyPoison(f, who)));
        }
        @SuppressWarnings("unchecked") List<Step>[] arr = branches.toArray(new List[0]);
        out.add(menu(TITLE, labels.toArray(new String[0]), arr));
        return out;
    }
    private static List<Step> familyWho(int f, int who) {
        switch (who) {
            case ANNA: return steps(say(f, "It was clearly an intruder."), me("Well, I don't think it was."), say(f, "It was one of our lazy servants then."));
            case BOB: return steps(say(f, "I don't really care as long as no one thinks it's me. Maybe it was that strange poison seller who headed towards the seers village."));
            case CAROL: return steps(say(f, "I don't know. I think it's very convenient that you have arrived here so soon after it happened. Maybe it was you."));
            case DAVID: return steps(say(f, "I don't really know or care. Frankly, the old man deserved to die."),
                    say(f, "There was a suspicious red headed man who came to the house the other day selling poison now I think about it. Last I saw he was headed towards the tavern in the Seers village."));
            case ELIZABETH: return steps(say(f, "Could have been anyone. The old man was an idiot. He's been asking for it for years."));
            default: return steps(say(f, "I don't know."), say(f, "You don't know how long it takes an inheritance to come through do you? I could really use that money pretty soon..."));
        }
    }
    private static List<Step> familyWhere(int f, int who) {
        switch (who) {
            case ANNA: return steps(say(f, "In the library. No one else was there so you'll just have to take my word for it."));
            case BOB: return steps(say(f, "I was walking by myself in the garden."), me("And can anyone vouch for that?"), say(f, "No. But I was."));
            case CAROL: return steps(say(f, "Why? Are you accusing me of something? You seem to have a very high opinion of yourself I was in my room if you must know, alone."));
            case DAVID: return steps(say(f, "That is none of your business. Are we finished now, or are you just going to stand there irritating me with your idiotic questions all day?"));
            case ELIZABETH: return steps(say(f, "I was out."), me("Care to be any more specific?"),
                    say(f, "Not really. I don't have to justify myself to the likes of you, you know. I know the King personally you know. Now are we finished here?"));
            default: return steps(say(f, "I don't know, somewhere around here probably."),
                    say(f, "Could you spare me a few coins? I'll be able to pay you double tomorrow it's just there's this poker night tonight in town..."));
        }
    }
    private static List<Step> familyThread(int f, int who, boolean match) {
        switch (who) {
            case ANNA: return steps(say(f, match ? "It's some Green thread. It's not exactly uncommon is it? My trousers are made of the same material." : "Not really, no. Thread is fairly common."));
            case BOB: return steps(say(f, match ? "It's some red thread. I suppose you think that's some kind of clue? It looks like the material my trousers are made of." : "It's some thread. Great clue. No, really."));
            case CAROL: return steps(say(f, match ? "It's some red thread... it kind of looks like the Same material as my trousers. But obviously it's not."
                    : "It's some thread. Sorry, do you have a point here? Or do you just enjoy wasting peoples time?"));
            case DAVID: return match ? steps() /* {{tmissing}} on the wiki: not invented */ : steps(say(f, "No. Can I go yet? Your face irritates me."));
            case ELIZABETH: return match ? steps(say(f, "Looks like Blue thread to me. If you can't work that out for yourself I don't hold much hope of you solving this crime."),
                    me("It looks a lot like the material your trousers are made of doesn't it?"), say(f, "I suppose it does. So what?"))
                    : steps(say(f, "It's some thread. You're not very good at this whole investigation thing are you?"));
            default: return steps(say(f, match ? "It kind of looks like the same material as my trousers are made of... same colour anyway. Think it's worth anything? Can I have it? Or just some money?"
                    : "It looks like thread to me, but I'm not exactly an expert. Is it worth something? Can I have it? Actually, can you spare me a few gold?"));
        }
    }
    private static List<Step> familyPoison(int f, int who) {
        switch (who) {
            case ANNA: return steps(say(f, "That useless Gardener Stanford has let his compost heap fester. It's an eyesore to the garden! So I bought some poison from a travelling salesman so that I could kill off some of the wildlife living in it."));
            case BOB: return steps(say(f, "What's it to you anyway?"),
                    say(f, "If you absolutely must know, we had a problem with the beehive in the garden, and as all of our servants are so pathetically useless, I decided I would deal with it myself. So I did."));
            case CAROL: return steps(say(f, "I don't see what on earth it has to do with you, but the drain outside was"),
                    say(f, "blocked, and as nobody else here has the intelligence to even unblock a simple drain I felt I had to do it myself."));
            case DAVID: return steps(say(f, "There was a nest of spiders upstairs between the two servants' quarters. Obviously I had to kill them before our pathetic servants whined at my father some more."),
                    say(f, "Honestly, it's like they expect to be treated like royalty! If I had my way I would fire the whole workshy lot of them!"));
            case ELIZABETH: return steps(say(f, "There was a nest of mosquitos under the fountain in the garden, which I killed with poison the other day. You can see for yourself if you're capable of managing that, which I somehow doubt."),
                    me("I hate mosquitos!"), say(f, "Doesn't everyone?"));
            default: return steps(say(f, "Would you like to buy some? I'm kind of strapped for cash right now, I'll sell it to you cheap, it's hardly been used at all."),
                    say(f, "I just used a bit to clean that family crest outside up a bit. Do you think I can get much money For the family crest, actually? It's cleaned up a bit now."));
        }
    }

    // ================================================================= the servants (only while the quest runs; their transcript rows answer otherwise)
    static void servant(Native950QMurderMystery q, Player p, NPC n) { start(p, () -> servantScript(q, p, n), () -> Native950QuestReach.nearNpc(p, n)); }
    private static List<Step> servantScript(Native950QMurderMystery q, Player p, NPC n) {
        final int s = n.getId();
        if (!q.at(p, STARTED)) return steps(END);
        List<String> labels = new ArrayList<>();
        List<List<Step>> branches = new ArrayList<>();
        labels.add("Who do you think is responsible?");
        branches.add(join(steps(me("Who do you think is responsible?")), servantWho(s)));
        labels.add("Where were you at the time of the murder?");
        branches.add(join(steps(me("Where were you at the time of the murder?")), servantWhere(s)));
        labels.add("Did you hear any suspicious noises at all?");
        branches.add(join(steps(me("Did you hear any suspicious noises at all?")), servantNoises(s)));
        if (q.has(p, SALESMAN_TOLD)) {
            labels.add("Do you know why so much poison was bought recently?");
            branches.add(join(steps(me("Do you know why so much poison was bought recently?")), servantPoison(s)));
        }
        @SuppressWarnings("unchecked") List<Step>[] arr = branches.toArray(new List[0]);
        return steps(me("I'm here to help the guards with their investigation."), say(s, "How can I help?"), menu(TITLE, labels.toArray(new String[0]), arr));
    }
    private static List<Step> servantWho(int s) {
        switch (s) {
            case DONOVAN: return steps(say(s, "Oh... I really couldn't say. I wouldn't really want to point any fingers at anybody. If I had to make a guess I'd have to say it was probably Bob though."),
                    say(s, "I saw him arguing with Lord Sinclair about some missing silverware from the Kitchen. It was a very heated argument."));
            case HOBBES: return steps(say(s, "Well, in my considered opinion it must be David. The man is nothing more than a bully And I happen to know that poor Lord Sinclair and David had a massive argument in the living"),
                    say(s, "room about the way he treats the staff, the other day. I did not intend to overhear their conversation, but they were shouting so loudly I could not help but Overhear it. David definitely used the words"),
                    say(s, "'I am going to kill you!' as well. I think he should be the prime suspect. He has a nasty temper that one."));
            case LOUISA: return steps(say(s, "Elizabeth."),
                    say(s, "Her father confronted her about her constant petty thieving, and was devestated to find she had stolen a silver needle which had meant a lot to him."),
                    say(s, "You could hear their argument from Lumbridge!"));
            case MARY: return steps(say(s, "Oh I don't know... Frank was acting kind of funny... After that big argument him and the Lord had the other day by the beehive... so"),
                    say(s, "I guess maybe him... but it's really scary to think someone here might have been responsible. I actually hope it was a burglar..."));
            case PIERRE: return steps(say(s, "Honestly? I think it was Carol."),
                    say(s, "I saw her in a huge argument with Lord Sinclair in the library the other day. It was something to do with stolen books. She definitely seemed upset enough to have done it afterwards."));
            default: return steps(say(s, "It was Anna. She is seriously unbalanced. She trashed the garden once then tried to blame it on me! I bet it was her. It's just the kind of thing she'd do!"),
                    say(s, "She really hates me and was arguing with Lord Sinclair about trashing the garden a few days ago."));
        }
    }
    private static List<Step> servantWhere(int s) {
        switch (s) {
            case DONOVAN: return steps(say(s, "Me? I was sound asleep here in the servants Quarters. It's very hard work as a handyman around here, There's always something to do!"));
            case HOBBES: return steps(say(s, "I was assisting the cook with the evening meal. I gave Mary His Lordships' dinner, and sent her to take it to him, then heard the scream as she found the body."));
            case LOUISA: return steps(say(s, "I was right here with Hobbes and Mary. You can't suspect me surely!"));
            case MARY: return steps(say(s, "I was with Hobbes and Louisa in the Kitchen helping to prepare Lord Sinclair's meal, and then when I took it to his study... I saw... oh, it was horrible... he was...."),
                    box("She seems to be on the verge of crying. You decide not to push her anymore for details."));
            case PIERRE: return steps(say(s, "I was in town at the Inn. When I got back the house was swarming with guards who told me what had happened. Sorry."));
            default: return steps(say(s, "Right here, by my little shed. It's very cosy to sit and think in."));
        }
    }
    private static List<Step> servantNoises(int s) {
        switch (s) {
            case DONOVAN: return steps(say(s, "Hmmm..... No, I didn't, but I sleep very soundly at night."),
                    me("So you didn't hear any sounds of a struggle or any barking from the guard dog next to his study window?"),
                    say(s, "Now you mention it, no. It is odd I didn't hear anything like that. But I do sleep very soundly as I said and wouldn't necessarily have heard it if there was any such noise."));
            case HOBBES: return steps(say(s, "How do you mean 'suspicious'?"), me("Any sounds of a struggle with Lord Sinclair?"), say(s, "No, I definitely didn't hear anything like that."),
                    me("How about the guard dog barking at all?"),
                    say(s, "You know, now you come to mention it I don't believe I did. I suppose that is Proof enough that it could not have been an intruder who is responsible."));
            case LOUISA: return steps(say(s, "Suspicious? What do you mean suspicious?"), me("Any sounds of a struggle with an intruder for example?"),
                    say(s, "No, I'm sure I don't recall any such thing."), me("How about the guard dog barking at an intruder?"),
                    say(s, "No, I didn't. If you don't have anything else to ask can You go and leave me alone now? I have a lot of cooking to do for this evening."));
            case MARY: return steps(say(s, "I don't really remember hearing anything out of the ordinary."), me("No sounds of a struggle then?"),
                    say(s, "No, I don't remember hearing anything like that."), me("How about the guard dog barking?"),
                    say(s, "Oh that horrible dog is always barking at nothing but I don't think I did..."));
            case PIERRE: return steps(say(s, "Well, like what?"), me("Any sounds of a struggle with Lord Sinclair?"), say(s, "No, I don't remember hearing anything like that."),
                    me("How about the guard dog barking at all?"),
                    say(s, "I hear him bark all the time. It's one of his favorite things to do. I can't say I did the night of the murder though as I wasn't close enough to hear either way."));
            default: return steps(say(s, "Not that I remember."), me("So no sounds of a struggle between Lord Sinclair and an intruder?"), say(s, "Not to the best of my recollection."),
                    me("How about the guard dog barking?"), say(s, "Not that I can recall."));
        }
    }
    private static List<Step> servantPoison(int s) {
        switch (s) {
            case DONOVAN: return steps(say(s, "Well, I do know Frank bought some poison recently to clean the family crest that's outside."),
                    say(s, "It's very old and rusty, and I couldn't clean it myself, so he said he would buy some cleaner and clean it himself. He probably just got some from that Poison Salesman who came to the door the other day..."),
                    say(s, "You'd really have to ask him though."));
            case HOBBES: return steps(say(s, "Well, I do know that Elizabeth was extremely annoyed by the mosquito nest under the fountain in the garden, and was going to do something about it. I suspect any poison she bought would have been"),
                    say(s, "enough to get rid of it. A Good job too, I hate mosquitos."), me("Yeah, so do I."), say(s, "You'd really have to ask her though."));
            case LOUISA: return steps(say(s, "I told Carol to buy some from that strange poison salesman and clean the drains before they began to smell any worse. She was the one who blocked them in the first place with a load"),
                    say(s, "of beans that she bought for some reason. There were far too many to eat, and they were almost rotten when she bought them anyway! You'd really have to ask her though."));
            case MARY: return steps(say(s, "I overheard Anna saying to Stanford that if he didn't do something about the state of his compost heap, she was going to."),
                    say(s, "She really doesn't get on well with Stanford. I really have no idea why. You'd really have to ask her though."));
            case PIERRE: return steps(say(s, "Well, I know David said that he was going to do something about the spiders' nest that's between the two servants' quarters upstairs."),
                    say(s, "He made a big deal about it to Mary the Maid, calling her useless and incompetent. I felt quite sorry for her actually. You'd really have to ask him though."));
            default: return steps(say(s, "Well, Bob mentioned to me the other day he wanted to get rid of the bees in that hive over there. I think I saw him buying poison"),
                    say(s, "from that poison salesman the other day. I assume it was to sort out those bees. You'd really have to ask him though."));
        }
    }

    // ================================================================= the gossip (only while the quest runs)
    static void gossip(Native950QMurderMystery q, Player p, NPC n) { start(p, () -> gossipScript(q, p, n), () -> Native950QuestReach.nearNpc(p, n)); }
    private static List<Step> gossipScript(Native950QMurderMystery q, Player p, NPC n) {
        final int g = n.getId();
        if (!q.at(p, STARTED)) return steps(END);
        List<Step> sons = steps(me("What can you tell me about his sons?"),
                say(g, "His sons eh? They all have their own skeletons in their cupboards. You'll have to be more specific. Who are you interested in exactly?"),
                menu(TITLE, labels("Tell me about Bob.", "Tell me about David.", "Tell me about Frank."),
                        steps(me("Tell me about Bob."), say(g, "Bob is an odd character indeed... I'm not one to gossip, but I heard Bob is addicted to Tea. He can't make"),
                                say(g, "it through the day without having at least 20 cups!"),
                                say(g, "You might not think that's such a big thing, but he has spent thousands of gold to feed his habit!"),
                                say(g, "At one point he stole a lot of silverware from the kitchen and pawned it just so he could afford to buy his daily tea allowance."),
                                say(g, "If his father ever found out, he would be in so much trouble... he might even get disowned!")),
                        steps(me("Tell me about David."), say(g, "David... oh David... not many people know this, but David really has an anger problem. He's always screaming and shouting"),
                                say(g, "at the household servants when he's angry, and they live in a state of fear, always walking on eggshells around him, but none of them have the courage"),
                                say(g, "to talk to his father about his behaviour. If they did, Lord Sinclair would almost certainly"),
                                say(g, "kick him out of the house, as some of the servants have been there longer than he has, and he definitely has no right to treat them like he does... but I'm not one to gossip about people.")),
                        steps(me("Tell me about Frank."), say(g, "I'm not one to talk ill of people behind their back, but Frank is a real piece of work. He is an absolutely terrible gambler... he can't pass 2 dogs in the street without putting a bet on which one will bark first!"),
                                say(g, "He has already squandered all of his allowance, and I heard he had stolen a number of paintings of his fathers to sell to try and cover his debts, but he still owes a lot of"),
                                say(g, "people a lot of money. If his father ever found out, he would stop his income, and then he would be in serious trouble!"))));
        List<Step> daughters = steps(me("What can you tell me about his daughters?"),
                say(g, "His daughters eh? They're all nasty pieces of work. which of them specifically did you want to know about?"),
                menu(TITLE, labels("Tell me about Anna.", "Tell me about Carol.", "Tell me about Elizabeth."),
                        steps(me("Tell me about Anna."), say(g, "Anna... ah yes... Anna has 2 great loves:"),
                                say(g, "Sewing and gardening. But one thing she has kept secret is that she once had an affair with Stanford the gardener, and tried to get him fired when they broke up,"),
                                say(g, "by killing all of the flowers in the garden. If her father ever found out she had done that he would be so furious he would probably disown her.")),
                        steps(me("Tell me about Carol."), say(g, "Oh Carol... she is such a fool. You didn't hear this from me, but I heard a while ago she was conned out of a lot of money by a travelling salesman who sold her a box full"),
                                say(g, "of beans by telling her they were magic. But they weren't. She sold some rare books from the library to cover her debts, but"),
                                say(g, "her father would be incredibly annoyed if he ever found out - he might even throw her out of the house!")),
                        steps(me("Tell me about Elizabeth."), say(g, "Elizabeth? Elizabeth has a strange problem... She cannot help herself, but is always stealing small objects - it's pretty sad that she is rich enough to afford to buy things, but would rather steal them instead."),
                                say(g, "Now, I don't want to spread stories, but I heard she even stole a silver needle from her father that had great sentimental value for him."),
                                say(g, "He was devastated when it was lost, and cried for a week thinking he had lost it!"),
                                say(g, "If he ever found out that it was her who had stolen it he would go absolutely mental, maybe even disowning her!"))));
        List<Step> sinclairs = steps(me("What can you tell me about the Sinclairs?"), say(g, "Well, what do you want to know?"),
                menu(TITLE, labels("Tell me about Lord Sinclair.", "Why do the Sinclairs live so far from town?", "What can you tell me about his sons?", "What can you tell me about his daughters?"),
                        steps(me("Tell me about Lord Sinclair."),
                                say(g, "Old Lord Sinclair was a great man with a lot of respect in these parts. More than his worthless children have anyway."),
                                me("His children? They have something to gain by his death?"), say(g, "Yes. You could say that. Not that I'm one to gossip.")),
                        steps(me("Why do the Sinclairs live so far from town?"),
                                say(g, "Well, they used to live in the big castle, but old Lord Sinclair gave it up so that those strange knights could live there instead. So the king built him a new house to the North."),
                                say(g, "It's more cramped than his old place, but he seemed to like it. His children were furious at him for doing it though!")),
                        sons, daughters));
        return steps(me("I'm investigating the murder up at the Sinclair place."), say(g, "Murder is it? Well, I'm not really surprised..."),
                menu(TITLE, labels("What can you tell me about the Sinclairs?", "Who do you think was responsible?", "I think the butler did it.", "I am so confused about who did it."),
                        sinclairs,
                        steps(me("Who do you think was responsible?"),
                                say(g, "Well, I guess it could have been an intruder, but with that big guard dog of theirs I seriously doubt it. I suspect it was someone closer to home..."),
                                say(g, "Especially as I heard that the poison salesman in the Seers' village made a big sale to one of the family the other day.")),
                        steps(me("I think the butler did it."),
                                say(g, "And I think you've been reading too many cheap detective novels. Hobbes is kind of uptight, but his loyalty to old Lord Sinclair is beyond question.")),
                        steps(me("I am so confused about who did it..."), me("Think you could give me any hints?"), act(() -> hint(g)))));
    }
    /** {{trandom}}: one of the five hints. */
    static List<Step> hint(int g) {
        switch (Math.floorMod(random.applyAsInt(5), 5)) {
            case 0: return steps(say(g, "I don't know how much help this is to you but my dad was in the guard once, and he told me that the marks on your hands are totally unique. He called them 'finger prints'."),
                    say(g, "He said you can find them on any shiny metallic surface by using a fine powder to mark out where the marks are, and then using some sticky paper to lift the print from the object."),
                    say(g, "I bet if you could find a way to get everyone's 'finger prints' you could solve the crime pretty easily!"));
            case 1: return steps(say(g, "My father used to be in the guard. He always wrote himself notes on a piece of paper so he could keep track of information easily."),
                    say(g, "Maybe you should try that? Don't forget to thank me if I help you solve the case!"));
            case 2: return steps(say(g, "Well, I don't know how much help this is, but I heard that their guard dog will bark loudly at anyone it doesn't recognise. Maybe you should find out if anyone heard anything suspicious?"));
            case 3: return steps(say(g, "Well, I don't know if it's related, but I heard from that Poison Salesman in town that he sold some poison to one of the Sinclair family"),
                    say(g, "the other day. I don't think he has any stock left now though..."));
            default: return steps(say(g, "Well, this might be of some help to you. My father was in the guards when he was younger,"),
                    say(g, "and he always said that there isn't a crime that can't be solved through careful examination of the crime scene and all surrounding areas."));
        }
    }

    // ================================================================= the Poison Salesman (from the start on; his ordinary row answers before it)
    static void salesman(Native950QMurderMystery q, Player p, NPC n) { start(p, () -> salesmanScript(q, p, n), () -> Native950QuestReach.nearNpc(p, n)); }
    private static List<Step> salesmanScript(Native950QMurderMystery q, Player p, NPC n) {
        final int s = n.getId();
        if (!q.valid(p)) return unsupported();
        if (q.stage(p) >= COMPLETE) return steps(say(s, "I hear you're pretty smart to have solved the Sinclair Murder!"));
        if (!q.at(p, STARTED)) return steps(END);
        List<String> labels = new ArrayList<>();
        List<List<Step>> branches = new ArrayList<>();
        labels.add("Patented Multi Purpose Poison?");
        branches.add(steps(me("Patented Multi Purpose Poison?"), say(s, "Aaaaah... a miracle of modern apothecaries!"),
                say(s, "This exclusive concoction has been tested on all known forms of life and been proven to kill them all in varying dilutions from cockroaches to king dragons!"),
                say(s, "So incredibly versatile, it can be used as pest control, a cleansing agent, drain cleaner, metal polish and washes whiter than white,"),
                say(s, "all with our uniquely fragrant concoction that is immediately recognisable across the land as Peter Potter's Patented Poison potion!!!"),
                box("The salesman stops for breath."),
                say(s, "I'd love to sell you some but I've sold out recently. That's just how good it is! Three hundred and twenty eight people in this area alone cannot be wrong!"),
                say(s, "Nine out of Ten poisoners prefer it in controlled tests!"),
                say(s, "Can I help you with anything else?"),
                say(s, "Perhaps I can take your name and add it to our mailing list of poison users? We will only send you information related to the use of poison and other Peter Potter Products!"),
                me("Uh... no, it's ok. Really.")));
        labels.add("Who did you sell Poison to at the house?");
        branches.add(steps(me("Who did you sell Poison to at the house?"), perform(() -> q.mark(p, SALESMAN_TOLD)),
                say(s, "Well, Peter Potter's Patented Multi Purpose Poison is a product of such obvious quality that I am glad to say I managed to sell a bottle to each of the Sinclairs!"),
                say(s, "Anna, Bob, Carol, David, Elizabeth and Frank all bought a bottle! In fact they bought the last of my supplies!"),
                say(s, "Maybe I can take your name and address and I will personally come and visit you when stocks return?"),
                me("Uh... no, it's ok.")));
        labels.add("Can I buy some Poison?");
        branches.add(steps(me("Can I buy some Poison?"),
                say(s, "I'm afraid I am totally out of stock at the moment after my successful trip to the Sinclairs' House the other day."),
                say(s, "But don't worry! Our factories are working overtime to produce Peter Potter's Patented Multi Purpose Poison!"),
                say(s, "Possibly the finest multi purpose poison and cleaner yet available to the general market."),
                say(s, "And its unique fragrance makes it the number one choice for cleaners and exterminators the whole country over!")));
        if (carries(p, PUNGENT_POT)) {
            labels.add("I have this pot I found at the murder scene...");
            branches.add(steps(me("I have this pot I found at the murder scene..."),
                    box("You show the poison salesman the pot you found at the murder scene with the unusual smell."),
                    say(s, "Hmmm... yes, that smells exactly like my Patented Multi Purpose Poison, but I don't see how it could be. It quite clearly says on the label of all bottles"),
                    say(s, "'Not to be taken internally - EXTREMELY POISONOUS'."),
                    me("Perhaps someone else put it in his wine?"),
                    say(s, "Yes... I suppose that could have happened...")));
        }
        @SuppressWarnings("unchecked") List<Step>[] arr = branches.toArray(new List[0]);
        return steps(me("I'm investigating the murder at the Sinclair house."),
                say(s, "There was a murder at the Sinclair House??? That's terrible! And I was only there the other day too! They bought the last of my Patented Multi Purpose Poison!"),
                menu(TITLE, labels.toArray(new String[0]), arr));
    }

    // ================================================================= scenery
    static void window(Native950QMurderMystery q, Player p, WorldObject o) {
        if (!q.valid(p) || q.stage(p) == 0) { p.sendMessage("You need the guards' permission to do that."); return; }
        start(p, () -> steps(box("Some thread seems to have been caught on a loose nail on the window."), act(() -> {
            List<Step> more = new ArrayList<>();
            for (String line : q.takeThread(p, o)) more.add(box(line));
            return more;
        })), () -> Native950QuestReach.beside(p, o));
    }
    static void gate(Player p, WorldObject o) {
        boxes(p, () -> Native950QuestReach.beside(p, o), "As you approach the gate the guard dog starts barking loudly at you. There is no way an intruder could have committed the murder. It must have been someone the dog knew to get past it quietly.");
    }
    static void sacks(Native950QMurderMystery q, Player p, WorldObject o) {
        if (!q.at(p, STARTED)) { p.sendMessage("Nothing interesting happens."); return; }
        start(p, () -> steps(box("There's some flypaper in there. Should I take it?"),
                menu(TITLE, labels("Yes, it might be useful.", "No, I don't see any need for it."),
                        steps(act(() -> q.takeFlypaper(p, o) ? steps(box("You take a piece of fly paper. There is still plenty of fly paper left.")) : steps(END))),
                        steps(perform(() -> p.sendMessage("You leave the paper in the sack."))))), () -> Native950QuestReach.beside(p, o));
    }
    static final String[] SITE_PLAIN = {"It's a heap of compost.", "It's a very old beehive.", "It's the drains from the kitchen.", "It looks like a spiders' nest of some kind...",
            "A fountain with large numbers of insects around the base.", "The Sinclair Family Crest is hung up here."};
    static final String[] SITE_INNOCENT = {"There is a faint smell of poison behind the smell of the compost.", "The hive is empty. There are a few dead bees and a faint smell of poison.",
            "The drain seems to have been recently cleaned. You can still smell the faint aroma of poison.", "A faint smell of poison and a few dead spiders is all that remains of the spiders nest.",
            "There are a lot of dead mosquitos around the base of the fountain. A faint smell of poison is in the air, but the water seems clean.",
            "The Sinclair family crest. It's shiny and freshly polished and has a slight smell of poison."};
    /** The six poison stories: a plain look until that Sinclair was asked about the poison, then the scene tells the truth. */
    static void site(Native950QMurderMystery q, Player p, WorldObject o, int suspect) {
        if (!q.has(p, asked(suspect))) { p.sendMessage(SITE_PLAIN[suspect]); return; }
        if (suspect != q.murderer(p)) { boxes(p, () -> Native950QuestReach.beside(p, o), SITE_INNOCENT[suspect]); return; }
        q.checkedSite(p, suspect);
        List<Step> lie;
        switch (suspect) {
            case ANNA: lie = steps(box("The compost is teeming with maggots. Somebody should really do something about it. It's certainly clear nobody's used poison here.")); break;
            case BOB: lie = steps(box("The beehive buzzes with activity. These bees definitely don't seem poisoned at all.")); break;
            case CAROL: lie = steps(box("The drain is totally blocked. It really stinks. No, it REALLY smells bad. It's certainly clear nobody's cleaned it recently.")); break;
            case DAVID: lie = steps(box("There is a spiders' nest here. You estimate there must be at least a few hundred spiders ready to hatch. It's certainly clear nobody's used poison here.")); break;
            case ELIZABETH: lie = steps(box("The fountain is swarming with mosquitos. There's a nest of them underneath the fountain."), me("I hate mosquitos, they're so annoying!"),
                    box("It's certainly clear nobody's used poison here.")); break;
            default: lie = steps(box("It looks like the Sinclair family crest but it is very dirty. You can barely make it out under all of the grime. It's certainly clear nobody's cleaned it recently."));
        }
        final List<Step> script = lie;
        start(p, () -> script, () -> Native950QuestReach.beside(p, o));
    }
}
