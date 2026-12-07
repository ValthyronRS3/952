package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QPriestInPeril.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Priest in Peril's conversations, line for line from the RS3 wiki "Transcript:Priest in Peril" (read 23 Sep 2026).
 * Speakers: King Roald 648; the monks behind the temple door are "Monk" (bearded 22546), "Another monk" (hooded 22547)
 * and the impostor 'Drezel' (bald 22548, whose chathead model 141660 is Drezel's own); Drezel 7707.
 * Every action re-checks its exact stage; every conversation is guarded by where it is held.
 */
final class Native950QPriestInPerilDialogue {
    private final Native950QPriestInPeril q;
    Native950QPriestInPerilDialogue(Native950QPriestInPeril quest) { this.q = quest; }

    private static void start(Player p, List<Step> steps, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps, guard));
    }
    /** A single player line at an object (the coffin, the well, a monument). */
    void line(Player p, WorldObject o, String text) { start(p, steps(me(text)), () -> Native950QuestReach.beside(p, o)); }

    // =============================================================================================== King Roald
    void roald(Player p, NPC n) {
        Native950FaceLock.lock(p, n);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> roaldScript(p), () -> Native950QuestReach.nearNpc(p, n) && q.valid(p)));
    }
    private List<Step> hello() { return steps(say(KING_ROALD, "Well hello there. What do you want?")); }
    private List<Step> news() { return join(hello(), steps(say(KING_ROALD, "You have news of Drezel for me?"))); }
    List<Step> roaldScript(Player p) {
        int s = q.stage(p), f = q.questFlags(p);
        if (s == 0) return steps(
                me("Greetings, your majesty."),
                say(KING_ROALD, "Well hello there. What do you want?"),
                me("I am looking for a quest!"),
                say(KING_ROALD, "A quest you say? Hmm, what an odd request to make of the king. It's funny you should mention it though, as there is something you can do for me."),
                say(KING_ROALD, "Are you aware of the temple east of here? It stands on the river Salve and guards the entrance to the lands of Morytania?"),
                me("No, I don't think I know it..."),
                say(KING_ROALD, "Hmm, how strange that you don't. Well anyway, it has been some days since last I heard from Drezel, the priest who lives there."),
                say(KING_ROALD, "Be a sport and go make sure that nothing untoward has happened to the silly old codger for me, would you?"),
                accept(p, KEY, "Priest in Peril",
                        steps(me("Sure. I don't have anything better to do right now."),
                                say(KING_ROALD, "Many thanks adventurer! I would have sent one of my squires but they wanted payment for it!")),
                        steps(me("No, that sounds boring."),
                                say(KING_ROALD, "Yes, I dare say it does. I wouldn't even have mentioned it had you not seemed to be looking for something to do anyway."))));
        if (s == STARTED) return join(news(), steps(menu("Select an Option",
                labels("Who's Drezel?", "Where am I supposed to go again?", "Why do you care about Drezel anyway?", "Do I get a reward for this?"),
                steps(me("Who's Drezel?"),
                        say(KING_ROALD, "Drezel is the priest who lives in the Temple to the east of here. You're supposed to go make sure nothing's happened to him. Remember?"),
                        me("Ooooooooh, THAT Drezel. Yup, I'll go do that then.")),
                steps(me("Where am I supposed to go again?"),
                        say(KING_ROALD, "The temple where Drezel lives is but a short journey east from here. It lies south of the cliffs, on the source of the river Salve."),
                        say(KING_ROALD, "Don't worry, you can't miss it.")),
                steps(me("Why do you care about Drezel anyway?"),
                        say(KING_ROALD, "Well, that is a slightly impertinent question to ask of your King, but I shall overlook it this time."),
                        say(KING_ROALD, "As you are no doubt aware, this kingdom worships Saradomin, and is a peaceful place to live and prosper. The temple where Drezel lives stands"),
                        say(KING_ROALD, "on the Eastern border of Misthalin, and further East lie the evil lands of Morytania, a fearful land of undead monsters and Zamorakians."),
                        say(KING_ROALD, "The sacred river Salve marks a natural border between our kingdoms, and the temple prevents any invasions to this land from Morytania."),
                        say(KING_ROALD, "By keeping the water of the river blessed, our defences remain strong, as the fiends that inhabit Morytania cannot cross such a holy barrier."),
                        say(KING_ROALD, "Drezel is the descendant of one of the original Saradominist priests who first blessed the river, and built the temple there."),
                        say(KING_ROALD, "His job is to ensure nothing happens to the river at the source that might allow the evil Morytanians to invade this land. This is the reason"),
                        say(KING_ROALD, "why the lack of communication from him bothers me somewhat, although I am sure nobody would dare to try and attack our kingdom!")),
                steps(me("Do I get a reward for this?"),
                        say(KING_ROALD, "You will be rewarded in the knowledge that you have done the right thing and assisted the King of Misthalin."),
                        me("Soooooo...... that would be a 'no' then?"),
                        say(KING_ROALD, "That is correct.")))));
        if (s == KILL_DOG) return join(news(), steps(
                me("Well... I went to the temple like you asked me to... and I spoke to someone inside..."),
                say(KING_ROALD, "Ah, well that must have been Drezel then. What did he say?"),
                me("Well... he seemed to be having some kind of trouble with a dog..."),
                say(KING_ROALD, "I expect you to offer him your full assistance in whatever he needs."),
                me("Well okay then.")));
        if (s == DOG_KILLED) return join(news(), steps(
                me("Yeah, I spoke to the guys at the temple and they said they were being bothered by that dog in the crypt, so I went and killed it for them. No problem."),
                say(KING_ROALD, "YOU DID WHAT???"),
                say(KING_ROALD, "Are you mentally deficient??? That guard dog was protecting the holy well of the river Salve! Without the dog we could be in severe peril of attack!"),
                me("Did I make a mistake?"),
                say(KING_ROALD, "YES YOU DID!!!!! You need to get there right now and find out what is happening! Before it is too late for us all!"),
                me("B-but Drezel TOLD me to...!"),
                say(KING_ROALD, "No, you absolute cretin! Obviously some fiend has done something to Drezel and tricked your feeble intellect into helping them kill that guard dog!"),
                say(KING_ROALD, "You get back there and do whatever is necessary to safeguard my kingdom from attack, or I will see you beheaded for high treason!"),
                me("Y-yes your Highness."),
                perform(() -> { if (q.at(p, DOG_KILLED)) q.set(p, RETURN, q.questFlags(p)); })));
        if (s == RETURN && (f & CELL_TALKED) != 0) return join(news(), steps(
                me("I do indeed, sire. He has been imprisoned by some Zamorakian monks."),
                say(KING_ROALD, "What? This is wholy unacceptable! I order you to do all that you can to free Drezel immediately!"),
                me("I was doing that anyway."),
                say(KING_ROALD, "Ah, I see. In that case keep up the good work.")));
        if (s == RETURN) return join(hello(), steps(
                say(KING_ROALD, "AND MORE IMPORTANTLY, WHY HAVEN'T YOU ENSURED THE BORDER TO MORYTANIA IS SECURE YET?"),
                me("Okay, okay, I'm going, I'm going... There's no need to shout..."),
                say(KING_ROALD, "NO NEED TO SHOUT???"),
                say(KING_ROALD, "Listen, and listen well, and see if your puny mind can comprehend this: if the border is not protected, then we are at the mercy of the evil beings"),
                say(KING_ROALD, "that live in Morytania. Given that most of the inhabitants consider humans to be nothing more than over talkative snack foods, I would"),
                say(KING_ROALD, "say that me shouting at you for your incompetence is the LEAST of your worries right now. NOW GO!")));
        if (s == CELL_OPEN) return join(hello(), steps(
                say(KING_ROALD, "Have you freed Drezel yet?"),
                me("Well, I found the key to his cell and unlocked it, but there's a vampyre in there stopping him leaving."),
                say(KING_ROALD, "A vampyre eh? Nasty pieces of work. Well, I order you to do something about it at once!"),
                me("Yeah, I was planning on doing that anyway."),
                say(KING_ROALD, "Good work! Always a place for quick thinkers in my kingdom!")));
        if (s == COFFIN_SEALED) return join(hello(), steps(
                say(KING_ROALD, "Have you freed Drezel yet?"),
                me("Yes sire. I used the blessed water from the Salve to trap him in his coffin."),
                say(KING_ROALD, "Aha! Good thinking adventurer! What news of the border defences against Morytania? Don't want any more nasty vampyres popping across the border, now do we?"),
                me("I, uh, don't know about that..."),
                say(KING_ROALD, "Well get back and find out at once! This is a matter of national security and if I find out we are vulnerable I will hold you personally responsible!"),
                me("(sigh) Yes sire.")));
        if (s >= ESSENCE && s < COMPLETE) return join(hello(), steps(
                say(KING_ROALD, "Have you ensured Misthalin's border is fully secured to the East?"),
                me("Not yet. I'm working on it though."),
                say(KING_ROALD, "Good, good.")));
        return steps(END);
    }

    // =============================================================================================== the temple door
    void largeDoor(Player p, WorldObject door) {
        int s = q.valid(p) ? q.stage(p) : -1;
        boolean inside = p.matches(doorIn(door));
        if (inside || s >= RETURN) {
            // "Once you reach the temple, you will be able to open the door": the door lets this player through; nobody else's door swings.
            Native950QuestDoors.pass(p, door, doorOut(door), doorIn(door), pl -> true, null);
            return;
        }
        if (s < STARTED) { start(p, steps(box("This door is securely locked from inside.")), () -> atLargeDoor(p)); return; }
        start(p, doorMenu(p, s), () -> atLargeDoor(p) && q.valid(p));
    }
    private List<Step> doorMenu(Player p, int s) {
        return steps(menu("Select an Option", labels("Open the door.", "Knock at the door."),
                steps(box("This door is securely locked from inside."), act(() -> doorMenu(p, s))),
                join(steps(box("You knock at the door...<br>You hear a voice from inside.")), knock(p, s))));
    }
    private List<Step> knock(Player p, int s) {
        if (s == STARTED) return steps(say(MONK, "Who are you, and what do you want?"), act(() -> knockOptions(p)));
        if (s == KILL_DOG) return steps(
                say(MONK, "Hello?"),
                me("What am I supposed to be doing again?"),
                say(MONK, "Who are you?"),
                say(FAKE_DREZEL, "(Shhh!<br>It's the adventurer!)"),
                say(FAKE_DREZEL, "I want you to go kill the horrible dog in the basement for me."),
                say(FAKE_DREZEL, "You can use the entrance in the mausoleum out there. You don't need to come inside to do it."),
                say(FAKE_DREZEL, "You'll do this for good old Delzig, won't you, buddy?"),
                say(MONK, "(Drezel!)"),
                say(FAKE_DREZEL, "*cough*<br>For good old Drezel.<br>Right, buddy?"));
        return steps(
                say(FAKE_DREZEL, "You again?<br>What do you want now?"),
                me("I killed that dog for you."),
                say(MONK, "Really?<br>Hey, that's great!"),
                say(FAKE_DREZEL, "Yeah, thanks a lot, buddy!<br>Hahaha!"),
                me("What's so funny?"),
                say(FAKE_DREZEL, "Nothing, buddy.<br>We're just so grateful to you."),
                say(MONK, "Yeah, maybe you should tell the King what a great job you did...<br>'Buddy'!"));
    }
    private List<Step> knockOptions(Player p) {
        return steps(menu("Select an option",
                labels("Roald sent me to check on Drezel.", "Hello. I just moved in next door...", "I hear this place is of historic interest...",
                        "The council sent me to check your pipes.", "Farewell."),
                steps(say(MONK, "(Psst...<br>Hey...<br>Who's Roald? Who's Drezel?)"),
                        say(OTHER_MONK, "(Uh...<br>Isn't Drezel that priest upstairs?<br>Oh, wait. Roald's the King of Varrock, right?)"),
                        say(MONK, "(He is?<br>...<br>Hey, you deal with this, alright?)"),
                        say(MONK, "He's just coming!<br>Wait a second!"),
                        say(FAKE_DREZEL, "Hello, my name is Drevil."),
                        say(MONK, "(Drezel!)"),
                        say(FAKE_DREZEL, "I mean 'Drezel'.<br>How can I help?"),
                        me("Well, as I said, the King sent me to check you're alright."),
                        say(FAKE_DREZEL, "And, uh, what would you do if I wasn't alright?"),
                        me("I'm not sure.<br>Ask you what help you need, I suppose."),
                        say(FAKE_DREZEL, "Ah, good.<br>Well, I don't think..."),
                        say(MONK, "(Psst...<br>Hey!<br>The dog!)"),
                        say(FAKE_DREZEL, "(Oh!<br>Yes, of course.)"),
                        say(FAKE_DREZEL, "Will you do me a favour, bold adventurer?"),
                        menu("Will you do me a favour?", labels("Yes.", "No."),
                                steps(me("Sure.<br>I'm a helpful person!"),
                                        act(() -> { if (!q.at(p, STARTED)) return steps(END); q.set(p, KILL_DOG, q.questFlags(p)); return null; }),
                                        say(FAKE_DREZEL, "Haha!<br>Really?<br>Thanks, buddy!"),
                                        say(FAKE_DREZEL, "You see that mausoleum to the north? There's a horrible big dog underneath it that I'd like you to kill for me."),
                                        say(FAKE_DREZEL, "It's been really bugging me!"),
                                        say(FAKE_DREZEL, "Barking all the time and stuff!"),
                                        say(FAKE_DREZEL, "Please kill it for me, buddy."),
                                        me("As you wish.<br>One dead dog coming up."),
                                        END),
                                steps(me("No, something about all this is very suspicious."),
                                        say(FAKE_DREZEL, "Get lost, then!<br>I have important things to do, as sure as my name is Dibzil."),
                                        say(MONK, "(Drezel!)"),
                                        say(FAKE_DREZEL, "Drezel.<br>Go away!"),
                                        act(() -> q.at(p, STARTED) ? knockOptions(p) : steps(END))))),
                steps(me("Hello. I just moved in next door...<br>Can I borrow a cup of coffee?"),
                        say(MONK, "What next door?"),
                        say(MONK, "What's 'coffee'?"),
                        say(MONK, "Who ARE you?"),
                        act(() -> q.at(p, STARTED) ? knockOptions(p) : steps(END))),
                steps(me("I hear this place is of historic interest. Can I come in and have a wander around?"),
                        me("Possibly look at some antiques or buy something from your gift shop?"),
                        say(MONK, "(Psst...<br>Hey...<br>Is this place of historic interest?)"),
                        say(OTHER_MONK, "(I don't know.<br>I guess it might be.<br>Does it matter?)"),
                        say(MONK, "(I suppose not.)<br>Clear off!<br>You can't come in."),
                        END),
                steps(say(MONK, "They did?<br>Ummm..."),
                        say(MONK, "(Psst...<br>Hey...<br>Are there any pipes in here, you reckon?)"),
                        say(OTHER_MONK, "(I don't know.<br>Don't think so.)"),
                        say(MONK, "We don't have any!<br>Thanks.<br>Goodbye!"),
                        act(() -> q.at(p, STARTED) ? knockOptions(p) : steps(END))),
                steps(END)));
    }

    // =============================================================================================== the cell door
    void cellDoor(Player p, WorldObject door) {
        int s = q.valid(p) ? q.stage(p) : -1;
        if (s >= CELL_OPEN || p.matches(CELL_IN)) { Native950QuestDoors.pass(p, door, CELL_OUT, CELL_IN, pl -> true, null); return; }
        if (s == RETURN && holds(p, IRON_KEY)) { q.unlockCell(p, door); return; }
        Step shut = holds(p, GOLDEN_KEY) && s == RETURN ? box("The key is of similar size to the lock, but does not fit.") : box("This door is securely locked shut.");
        if (s != RETURN) { start(p, steps(shut), () -> atCellDoor(p)); return; }
        start(p, join(steps(shut), throughBars(p)), () -> atCellDoor(p) && q.valid(p));
    }
    private List<Step> throughBars(Player p) {
        int f = q.questFlags(p);
        if ((f & CELL_TALKED) == 0) return firstMeeting(p);
        String howGoes = "How goes it adventurer? Any luck in finding the key to the cell or a way of stopping the vampyre yet?";
        if (holds(p, MURKY_WATER)) return steps(say(DREZEL, howGoes),
                me("I have some water from the Salve. It seems to have been desecrated though. Do you think you could bless it for me?"),
                say(DREZEL, "Almost certainly adventurer, but not from inside here. You must first open my cell door!"));
        if (holds(p, GOLDEN_KEY)) return steps(say(DREZEL, howGoes),
                me("I have this key I took from one of those Zamorakian monks!"),
                say(DREZEL, "Excellent work adventurer! Quickly, try it on the door, and see if it will free me!"));
        return steps(say(DREZEL, howGoes),
                me("No, not yet..."),
                say(DREZEL, "Well don't give up adventurer! That key MUST be around here somewhere! I know none of those Zamorakians ever got very far from this building!"),
                me("How do you know that?"),
                say(DREZEL, "I could hear them laughing about some gullible fool that they tricked into killing the guard dog at the monument."),
                me("Oh."),
                say(DREZEL, "Honestly, what kind of idiot would go around killing things just because a stranger told them to? What kind of oafish, numb-skulled, dim-witted,"),
                me("Okay, OKAY, I get the picture!"));
    }
    private List<Step> firstMeeting(Player p) {
        List<Step> aid = steps(say(DREZEL, "So what do you say adventurer? Will you aid me and all of Misthalin in foiling this Zamorakian plot?"),
                menu("Select an Option", labels("Yes.", "No."),
                        steps(me("Yes, of course. Any threat to Misthalin must be neutralised immediately. So what can I do to help?"),
                                act(() -> { if (!q.at(p, RETURN)) return steps(END); int next = q.questFlags(p) | CELL_TALKED; if (q.legalRow(RETURN, next)) q.set(p, RETURN, next); return null; }),
                                say(DREZEL, "Well, the immediate problem is that I am trapped in this cell. I know that the key to free me is nearby, for none of the Zamorakians"),
                                say(DREZEL, "who imprisoned me here were ever gone for long periods of time. Should you find the key however, as you may have noticed,"),
                                say(DREZEL, "there is a vampyre in that coffin over there. I do not know how they managed to find it, but it is one of the ones that somehow"),
                                say(DREZEL, "survived the battle here all those years ago, and is by now quite, quite, mad. It has been trapped on this side of the river for centuries,"),
                                say(DREZEL, "and as those fiendish Zamorakians pointed out to me with delight, as a descendant of one of those who trapped it here, it will recognise"),
                                say(DREZEL, "the smell of my blood should I come anywhere near it. It will of course then wake up and kill me, very probably slowly and painfully."),
                                me("Maybe I could kill it somehow then while it is asleep?"),
                                say(DREZEL, "No adventurer, I do not think it would be wise for you to wake it at all. As I say, it is little more than a wild animal, and must"),
                                say(DREZEL, "be extremely powerful to have survived until today. I suspect your best chance would be to incapacitate it somehow."),
                                me("How about some garlic?"),
                                say(DREZEL, "Interesting, but I feel that garlic would be too weak. Perhaps you could use the Salve itself to hold him at bay."),
                                me("Okay, got it, find the key to your cell, and do something about the vampyre."),
                                say(DREZEL, "When you have done both of those I will be able to inspect the damage which those Zamorakians have done to the purity of the Salve."),
                                say(DREZEL, "Depending on the severity of the damage, I may require further assistance from you in restoring its purity."),
                                me("Okay, well first thing's first; let's get you out of here.")),
                        steps(me("Ha! NO! You can rot in there for all I care you stupid priest! All hail mighty Zamorak! Death to puny Misthalin!"),
                                say(DREZEL, "Oooooh... I knew it was too good to be true... then leave me to my fate villain, there's no need to taunt me as well as keeping me imprisoned."))));
        return join(steps(
                me("Hello."),
                say(DREZEL, "Oh! You do not appear to be one of those Zamorakians who imprisoned me here! Who are you and why are you here?"),
                me("My name's " + p.getDisplayName() + ". King Roald sent me to find out what was going on at the temple. I take it you are Drezel?"),
                say(DREZEL, "That is right! Oh, praise be to Saradomin! All is not yet lost! I feared that when those Zamorakians attacked this place and imprisoned"),
                say(DREZEL, "me up here, Misthalin would be doomed! If they should manage to desecrate the holy river Salve we would be defenceless against Morytania!"),
                me("How is a river a good defence then?"),
                say(DREZEL, "Well, it is a long tale, and I am not sure we have time!"),
                menu("Select an Option", labels("Tell me anyway.", "You're right, we don't."),
                        steps(me("Tell me anyway. I'd like to know the full facts before acting any further."),
                                say(DREZEL, "Ah, Saradomin has granted you wisdom I see. Well, the story of the river Salve and of how it protects Misthalin is the story of this temple,"),
                                say(DREZEL, "and of the seven warrior priests who died here long ago, from whom I am descended. Once long ago Misthalin did not have the borders that"),
                                say(DREZEL, "it currently does. This entire area, as far West as Varrock itself was under the control of an evil god. There was frequent skirmishing"),
                                say(DREZEL, "along the borders, as the brave heroes of Varrock fought to keep the evil creatures that now are trapped on the eastern side of the River Salve from over running"),
                                say(DREZEL, "the human encampments, who worshipped Saradomin. Then one day, Saradomin himself appeared to one of our mighty heroes, whose name has been forgotten by history,"),
                                say(DREZEL, "and told him that should we be able to take the pass that this temple now stands in, Saradomin would use his power to bless this river, and make it"),
                                say(DREZEL, "impassable to all creatures with evil in their hearts. This unknown hero grouped together all of the mightiest fighters whose hearts were pure"),
                                say(DREZEL, "that he could find, and the seven of them rode here to make a final stand. The enemies swarmed across the Salve but they did not yield."),
                                say(DREZEL, "For ten days and nights they fought, never sleeping, never eating, fuelled by their desire to make the world a better place for humans to live."),
                                say(DREZEL, "On the eleventh day they were to be joined by reinforcements from a neighbouring encampment, but when those reinforcements arrived all they found"),
                                say(DREZEL, "were the bodies of these seven brave but unknown heroes, surrounded by the piles of the dead creatures of evil that had tried to defeat them."),
                                say(DREZEL, "The men were saddened at the loss of such pure and mighty warriors, yet their sacrifice had not been in vain; for the water of the Salve"),
                                say(DREZEL, "had indeed been filled with the power of Saradomin, and the evil creatures of Morytania were trapped beyond the river banks forever, by their own evil."),
                                say(DREZEL, "In memory of this brave sacrifice my ancestors built this temple so that the land would always be free of the evil creatures"),
                                say(DREZEL, "who wish to destroy it, and laid the bodies of those brave warriors in tombs of honour below this temple with golden gifts on the tombs as marks of respect."),
                                say(DREZEL, "They also built a statue on the river source so that all who might try and cross into Misthalin from Morytania would know that these lands are protected"),
                                say(DREZEL, "by the glory of Saradomin and that good will always defeat evil, no matter how the odds are stacked against them."),
                                me("Ok, I can see how the river protects the border, but I can't see how anything could affect that from this temple."),
                                say(DREZEL, "Well, as much as it saddens me to say so adventurer, Lord Saradomin's presence has not been felt on the land for many years now, and even"),
                                say(DREZEL, "though all true Saradominists know that he watches over us, his power upon the land is not as strong as it once was."),
                                say(DREZEL, "I fear that should those Zamorakians somehow pollute the Salve and desecrate his blessing, his power might not be able to stop"),
                                say(DREZEL, "the army of evil that lurks to the east, longing for the opportunity to invade and destroy us all!")),
                        steps(me("You're right, we don't. It doesn't matter anyway."),
                                say(DREZEL, "Well, let's just say if we cannot undo whatever damage has been done here, the entire land is in grave peril!")))), aid);
    }
    /** After "You unlock the cell door.": Drezel's thanks, then the player steps through into the cell (only this player; nothing swings). */
    void unlocked(Player p, WorldObject door) {
        start(p, steps(say(DREZEL, "Oh! Thank you! You have found the key!"),
                perform(() -> { if (q.valid(p) && q.stage(p) >= CELL_OPEN && outsideCellDoor(p) && Native950QuestReach.current(door)) p.useStairs(-1, new com.rs.game.WorldTile(CELL_IN), 0, 1); })),
                () -> outsideCellDoor(p));
    }

    // =============================================================================================== Drezel
    void cellDrezel(Player p, NPC n) {
        Native950FaceLock.lock(p, n);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> cellScript(p), () -> Native950QuestReach.nearNpc(p, n) && q.valid(p)));
    }
    private List<Step> cellScript(Player p) {
        int s = q.stage(p);
        if (s == CELL_OPEN) {
            List<Step> head = steps(me("The key fitted the lock! You're free to leave now!"),
                    say(DREZEL, "Well excellent work adventurer! Unfortunately, as you know, I cannot risk waking that vampyre in the coffin."));
            if (holds(p, MURKY_WATER)) return join(head, steps(
                    me("I have some water from the Salve. It seems to have been desecrated though. Do you think you could bless it for me?"),
                    say(DREZEL, "Yes, good thinking adventurer! Give it to me, I will bless it!"),
                    perform(() -> bless(p))));
            if (holds(p, BLESSED_WATER)) return join(head, steps(
                    me("I have some blessed water from the Salve in this bucket. Do you think it would help against that vampyre?"),
                    say(DREZEL, "Yes! Great idea! If his coffin is doused in the blessed water he will be unable to leave it! Use it on his coffin, quickly!")));
            return join(head, steps(
                    me("Do you have any ideas about dealing with the vampyre?"),
                    say(DREZEL, "Well, the water of the Salve should still have enough power to work against the vampyre despite what those Zamorakians might have done to it..."),
                    say(DREZEL, "Maybe you should try and get hold of some from somewhere?")));
        }
        if (s == COFFIN_SEALED && (q.questFlags(p) & DREZEL_TOLD) == 0) return steps(
                me("I poured the blessed water over the vampyre's coffin. I think that should trap him in there long enough for you to escape."),
                say(DREZEL, "Excellent work adventurer! I am free at last! Let me ensure that evil vampyre is trapped for good. I will meet you down by the monument."),
                act(() -> { int next = q.questFlags(p) | DREZEL_TOLD; if (q.at(p, COFFIN_SEALED) && q.legalRow(COFFIN_SEALED, next)) q.set(p, COFFIN_SEALED, next); return null; }),
                say(DREZEL, "Look for me down there, I need to assess what damage has been done to our holy barrier by those evil Zamorakians!"));
        if (s == COFFIN_SEALED) return steps(
                say(DREZEL, "I will meet you downstairs by the monuments. I must see what damage has been done. Meet me there, I fear I may require more of your assistance."),
                me("Okay."));
        return steps(END);
    }
    /** "The priest blesses the water for you.": murky water -> blessed water, only at stage 5. */
    private void bless(Player p) {
        int slot = Native950QuestExchange.findOrdinary(p, MURKY_WATER);
        if (slot < 0 || !q.at(p, CELL_OPEN)) return;
        if (Native950QuestExchange.exchangeSlot(p, slot, MURKY_WATER, new Item[]{new Item(BLESSED_WATER, 1)}, () -> q.word(p),
                () -> q.at(p, CELL_OPEN), () -> { }))
            p.sendMessage("The priest blesses the water for you.");
    }

    void mausoleumDrezel(Player p, NPC n) {
        Native950FaceLock.lock(p, n);
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n) && q.valid(p);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> mausoleumScript(p, guard), guard));
    }
    private List<Step> mausoleumScript(Player p, BooleanSupplier guard) {
        int s = q.stage(p);
        if (s == COFFIN_SEALED) return steps(
                say(DREZEL, "Ah, " + p.getDisplayName() + ". I see you finally made it down here. Things are worse than I feared. I'm not sure if I will be able to repair the damage."),
                me("Why, what's happened?"),
                say(DREZEL, "From what I can tell, after you killed the guard dog who protected the entrance to the monuments, those Zamorakians forced the door into the main chamber"),
                say(DREZEL, "and have used some kind of evil potion upon the well which leads to the source of the river Salve. As they have done this at the very source of the river"),
                say(DREZEL, "it will spread along the entire river, disrupting the blessing placed upon it and allowing the evil creatures of Morytania to invade at their leisure."),
                me("What can we do to prevent that?"),
                say(DREZEL, "Well, I have placed a holy barrier on the entrance that leads to Morytania, but it is not very powerful and requires me to remain"),
                say(DREZEL, "here focussing upon it to keep it intact."),
                say(DREZEL, "Should an attack come, they would be able to breach this defence very quickly indeed."),
                say(DREZEL, "What we need to do is find some kind of way of removing or counteracting the evil magic that has been put into the river source at the well, so that the river will flow pure once again."),
                me("Couldn't you bless the river to purify it? Like you did with the water I took from the well?"),
                say(DREZEL, "No, that would not work, the power I have from Saradomin is not great enough to cleanse an entire river of this foul Zamorakian pollutant."),
                say(DREZEL, "I have only one idea how we could possibly cleanse the river."),
                me("What's that?"),
                say(DREZEL, "Mages have an ore called 'rune essence' that absorbs magic and allows them to create runes."),
                say(DREZEL, "Should you be able to collect enough of this rune essence, it is possible it will soak up the evil potion that has been poured into the river, and purify it."),
                me("Kind of like a filter? Okay, I guess it's worth a try. How many should I get?"),
                say(DREZEL, "Well I have no knowledge of these ores other than speculation and gossip, but if the things I hear are true around fifty should be sufficient for the task."),
                perform(() -> { if (q.at(p, COFFIN_SEALED)) q.set(p, ESSENCE, q.questFlags(p)); }));
        if (s >= ESSENCE && s < COMPLETE) return essence(p, s, guard);
        if (s == COMPLETE) return postQuest(p, guard);
        return steps(END);
    }

    private List<Step> essence(Player p, int s, BooleanSupplier guard) {
        int given = s - ESSENCE, needed = ESSENCE_NEEDED - given, units = units(p);
        if (units == 0 && given == 0) return steps(me("What am I supposed to do again?"), say(DREZEL, "Find me fifty Rune Essences and bring them here to me."));
        if (units == 0) return steps(me("How many more essences do I need to bring you?"), say(DREZEL, "I need " + needed + " more."));
        if (units < needed) return steps(me("I brought you some Rune Essence."), say(DREZEL, "Quickly, give it to me!"), perform(() -> handIn(p, s, guard)));
        return steps(me("I brought you some more essences."), say(DREZEL, "Quickly, give them to me!"), act(() -> {
            if (!q.at(p, s)) return steps(END);
            Item[] essence = essenceFor(p, needed);
            Native950Containers c = Native950Skilling.containers(p);
            if (value(essence) < needed || c == null || !c.canExchangeItems(essence, REWARD.copyItems())) {
                p.sendMessage("<col=eb2f2f>You need to clear a space in your backpack to accept your reward.</col>");
                return steps(END);
            }
            return steps(
                    say(DREZEL, "Excellent! That should do it! I will bless these stones and place them within the well, and Misthalin should be protected once more!"),
                    say(DREZEL, "Please take this dagger; it has been handed down within my family for generations and is filled with the power of Saradomin. You will find that"),
                    say(DREZEL, "it has the power to prevent werewolves from adopting their wolf form in combat as long as you have it equipped."),
                    act(() -> { finish(p, s, guard); return steps(END); }));
        }));
    }
    /** A partial hand-in: every carried essence, one exchange, the stage counts it. */
    private void handIn(Player p, int s, BooleanSupplier guard) {
        if (!q.at(p, s)) return;
        Item[] essence = essenceFor(p, Integer.MAX_VALUE / 4);
        int next = s + value(essence);
        if (essence.length == 0 || next >= COMPLETE || !q.legalRow(next, q.questFlags(p))) return;
        int flags = q.questFlags(p);
        if (Native950QuestExchange.exchange(p, essence, new Item[0], () -> q.word(p), () -> guard.getAsBoolean() && q.at(p, s), () -> q.set(p, next, flags)))
            p.sendMessage("You give the priest your blank runes.");
    }
    /** The last hand-in and the rewards in ONE exchange (lamp and Wolfbane); nothing is taken when they do not fit. */
    private void finish(Player p, int s, BooleanSupplier guard) {
        if (!q.at(p, s)) return;
        int needed = ESSENCE_NEEDED - (s - ESSENCE), flags = q.questFlags(p) | Native950QuestRewards.DELIVERED;
        Item[] essence = essenceFor(p, needed);
        if (value(essence) < needed || !q.legalRow(COMPLETE, flags)) return;
        boolean done = Native950QuestExchange.exchange(p, essence, REWARD.copyItems(), () -> q.word(p), () -> guard.getAsBoolean() && q.at(p, s), () -> q.set(p, COMPLETE, flags));
        if (!done) { p.sendMessage("<col=eb2f2f>You need to clear a space in your backpack to accept your reward.</col>"); return; }
        p.sendMessage("You give the priest your blank runes.");
        p.getDialogueManager().finishDialogue();
        Native950QuestRegistry.complete(p, KEY);
    }

    private List<Step> postQuest(Player p, BooleanSupplier guard) {
        if (Native950QuestRewards.owed(p, q)) return steps(act(() -> { Native950QuestRewards.claim(p, q, REWARD, guard); return steps(END); }));
        if (!Native950QuestExchange.owns(p, WOLFBANE)) return steps(act(() -> reclaim(p, guard)));
        if ((q.questFlags(p) & POST_TALKED) == 0) return steps(
                me("So can I pass through that barrier now?"),
                say(DREZEL, "Ah, " + p.getDisplayName() + ". For all the assistance you have given both myself and Misthalin in your actions, I cannot let you pass without warning you."),
                say(DREZEL, "Morytania is an evil land, filled with creatures and monsters more terrifying than any you have yet encountered. Although I will pray for you,"),
                say(DREZEL, "you should take some basic precautions before heading over the Salve into it. The first place you will come across is the Werewolf trading post."),
                say(DREZEL, "In many ways Werewolves are like you and me, except never forget that they are evil vicious beasts at heart. The dagger I have given you is named 'Wolfbane'"),
                say(DREZEL, "and it is a holy relic that prevents the werewolf people from changing form. I suggest if you battle with them that you keep it always equipped, for their"),
                say(DREZEL, "wolf form is incredibly powerful, and would savage you very quickly. Please adventurer, promise me this: I should hate for you to die foolishly."),
                me("Okay, I will keep it equipped whenever I fight werewolves."),
                perform(() -> { int f = q.flags(p) | POST_TALKED; if (q.at(p, COMPLETE) && q.legalRow(COMPLETE, f)) q.set(p, COMPLETE, f); }));
        return steps(say(DREZEL, "Greetings again adventurer. How go your travels in Moryania? Is it as evil as I have heard?"),
                menu("Select an Option", labels("Well, I'm going to look around a bit more."),
                        steps(me("Well, I'm going to look around a bit more."),
                                say(DREZEL, "Well, that sounds like a good idea. Don't get into any trouble though!"))));
    }
    /** "If destroyed, the dagger can be reclaimed by talking to Drezel": only when it is owned nowhere (backpack, worn, bank). */
    private List<Step> reclaim(Player p, BooleanSupplier guard) {
        if (!q.at(p, COMPLETE) || Native950QuestExchange.owns(p, WOLFBANE)) return steps(END);
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(WOLFBANE, 1)}, () -> q.word(p),
                () -> guard.getAsBoolean() && q.at(p, COMPLETE) && !Native950QuestExchange.owns(p, WOLFBANE), () -> { }))
            return steps(item(WOLFBANE, "Drezel hands you another Wolfbane."));
        p.sendMessage("You need a free backpack space to reclaim Wolfbane.");
        return steps(END);
    }

    // =============================================================================================== the mausoleum
    void searchWell(Player p, WorldObject well) {
        if (q.valid(p) && q.stage(p) >= COMPLETE) { p.sendMessage("Nothing interesting happens."); return; }
        start(p, steps(box("You look down the well and see the filthy polluted water of the River Salve moving slowly along.")), () -> Native950QuestReach.beside(p, well));
    }
    /** Study: the monument's item beside its inscription (the item box stands in for the statue display interface). */
    void study(Player p, WorldObject o, Monument m) {
        if (q.valid(p) && q.stage(p) >= COMPLETE) { p.sendMessage("A monument dedicated to the fallen."); return; }
        start(p, steps(item(q.currentItem(p, m), m.inscription)), () -> Native950QuestReach.beside(p, o));
    }
}
