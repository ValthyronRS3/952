package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.List;

import static com.rs.game.player.client.Native950QShieldOfArrav.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Shield of Arrav conversations, line for line from
 * <a href="https://runescape.wiki/w/Transcript:Shield_of_Arrav">Transcript:Shield of Arrav</a> (read 23 Sep 2026), the
 * book and intel report transcripts, and Transcript:Charlie the Tramp (his Standard dialogue before and after the quest,
 * and the quest menu's non-quest answers). Every action
 * re-checks its own exact stage; every page re-checks reach (the script guard). {@code {{Tact|initial}}} loops back to
 * the menu (built lazily, so a menu shows the state at the moment it opens).
 *
 * <p>APPROXIMATED (said in the report): the Reldo, Baraek and King Roald topics are entries of the shared Talk-to
 * chooser instead of rows of the NPC's own first menu; the "Join Gang" pop-up is a message box plus a No/Yes menu;
 * the book and the intel report are read as message-box pages (the RS3 book interface is not verified on 950).
 */
final class Native950QShieldOfArravScripts {
    private Native950QShieldOfArravScripts() { }

    static List<Step> npc(Native950QShieldOfArrav q, Player p, NPC n) {
        if (reldo(n)) return reldoScript(q, p, n);
        if (baraek(n)) return baraekScript(q, p, n);
        if (straven(n)) return stravenScript(q, p, n);
        if (charlie(n)) return charlieScript(q, p, n);
        if (katrine(n)) return katrineScript(q, p, n);
        if (weaponsmaster(n)) return steps(say(WEAPONSMASTER, "Only members of the Phoenix Gang are allowed up here. Find your own weapon stash."));
        if (roald(n)) return roaldScript(q, p, n);
        return steps(END);
    }

    /** Lazily built steps: a menu re-entered through {{Tact|initial}} or {{Tact|previous}} reads the state again. */
    private static Step again(java.util.function.Supplier<List<Step>> steps) { return act(steps); }

    // ================================================================================================ Reldo
    private static List<Step> reldoScript(Native950QShieldOfArrav q, Player p, NPC n) {
        final int r = n.getId();
        if (!q.valid(p)) return steps(END);
        switch (q.stage(p)) {
            case 0: return steps(
                    say(r, "Hmmm, I don't...believe there are any here...<br>Let me think.<br>Actually..."),
                    // APPROXIMATED: retail opens the Quest Overview for Accept Quest / Not Right Now (1500:410 stays disarmed, as for every quest here).
                    accept(p, KEY, "Shield of Arrav",
                            steps(say(r, "Ah yes. I know.<br>If you look in a book called 'The Shield of Arrav', you'll find a quest in there."),
                                    say(r, "I'm not sure where the Shield of Arrav book is mind you...but I'm sure it's in the library here somewhere."),
                                    me("Thank you.")),
                            steps(me("On second thoughts, I don't want a quest after all."),
                                    say(r, "Oh. But you said you're in search of a quest."),
                                    me("I was. I am.<br>I changed my mind."),
                                    say(r, "You perplex me. Well, come back if you change your mind again."))));
            case STARTED:
                if (!Native950QuestExchange.owns(p, BOOK)) return steps(say(r, "I'm not sure where it is, exactly...but I'm sure it's somewhere around the library."));
                return steps(say(r, "Did you find the book?"), me("Yes."),
                        say(r, "Why are you asking me where to find a book you've already found?<br>Have you read it?"), me("No."),
                        say(r, "Try reading it."), me("Read 'The Shield of Arrav'. Got it."));
            case READ_BOOK: return steps(me("I've read the book.<br>Do you know where I can find the Phoenix Gang?"),
                    say(r, "No, I don't.<br>I think I know someone who might, however."),
                    act(() -> { if (q.at(p, READ_BOOK)) q.set(p, TOLD_BARAEK, 0); return q.at(p, TOLD_BARAEK) ? null : steps(END); }),
                    say(r, "If I were you I would talk to Baraek, the fur trader in the market place. I've heard he has connections with the Phoenix Gang."),
                    me("Thanks. I'll try that!"));
            default: return steps(me("Remind me again where I can find the Phoenix Gang."),
                    say(r, "If I were you I would talk to Baraek, the fur trader in the market place. I've heard he has connections with the Phoenix Gang."));
        }
    }

    // ================================================================================================ the book, the report, the bookcase
    static List<Step> book(Native950QShieldOfArrav q, Player p) {
        List<Step> pages = steps(
                box("The Shield of Arrav<br><br>by A. R. Wright"),
                box("Arrav is probably the best known hero of the 4th Age. Many legends are told of his heroics."),
                box("One surviving artefact from the 4th Age is a fabulous shield. This shield is believed to have once belonged to Arrav and is now indeed known as the Shield of Arrav."),
                box("For over 150 years it was the prize piece in the royal museum of Varrock."),
                box("However, in the year 143 of the fifth age a gang of thieves called the Phoenix Gang broke into the museum and stole the shield in a daring raid."),
                box("As a result, the current ruler, King Roald, put a 1200 gold bounty (a massive sum of money in those days) on the return of the shield, hoping that one of the culprits would betray his fellows out of greed."),
                box("This tactic did not work however, and the thieves who stole the shield have since gone on to become the most powerful crime gang in Varrock, despite making an enemy of the Royal Family many years ago."),
                box("The reward for the return of the shield still stands."));
        pages.add(act(() -> {
            if (q.at(p, STARTED)) q.set(p, READ_BOOK, 0);
            return q.at(p, READ_BOOK) ? steps(me("I should show this book to Reldo the Varrock Librarian.")) : null;
        }));
        return pages;
    }

    static List<Step> report() {
        return steps(box("Intelligence Report<br>There is an archaeologist handing around the statue on the outside of the city, with mining equipment."),
                box("Could she be on to a hidden treasure buried near the statue?"),
                box("There is a new channel being dug and a barge being assembled near the digsite. The Varrock museum seems to be paying for it. Could they have information about new treasures?"));
    }

    static List<Step> bookcase(Native950QShieldOfArrav q, Player p, WorldObject o) {
        int s = q.valid(p) ? q.stage(p) : -1;
        if (s < STARTED || s >= COMPLETE) return steps(box("A large collection of books."));
        if (Native950QuestExchange.owns(p, BOOK)) return steps(item(BOOK, "You already own 'The Shield of Arrav'...the book that was kept here."));
        return steps(act(() -> {
            if (Native950QuestExchange.owns(p, BOOK)) return steps(END);
            if (!Native950Skilling.canGiveItems(p, new Item[]{new Item(BOOK)}))
                return steps(box("You find a book titled 'The Shield of Arrav', but don't have enough free space to carry it."));
            boolean taken = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(BOOK)}, () -> q.word(p),
                    () -> Native950QuestReach.beside(p, o) && q.valid(p) && q.stage(p) >= STARTED && q.stage(p) < COMPLETE && !Native950QuestExchange.owns(p, BOOK), () -> { });
            return taken ? steps(me("Aha! 'The Shield Of Arrav'!<br>Exactly what I was looking for."), item(BOOK, "You take the book from the bookcase."))
                    : steps(box("You find a book titled 'The Shield of Arrav', but don't have enough free space to carry it."));
        }));
    }

    // ================================================================================================ the chest and the cupboard
    static List<Step> chest(Native950QShieldOfArrav q, Player p, WorldObject o) {
        return steps(box("You search the chest."), act(() -> half(q, p, o, RIGHT_HALF, true,
                steps(box("The chest is empty."), me("I'm already carrying this half of the shield.")),
                steps(box("The chest contains half of a shield, but you don't have enough space in your backpack to carry it.")),
                steps(box("The chest is empty.")))));
    }
    static List<Step> cupboard(Native950QShieldOfArrav q, Player p, WorldObject o) {
        return half(q, p, o, LEFT_HALF, q.has(p, BLACK_ARM),
                steps(box("The cupboard is bare."), me("I'm already carrying this half of the shield.")),
                steps(box("The cupboard contains half of a shield, but you don't have enough space in your backpack to carry it.")),
                steps(box("The cupboard is bare.")));
    }
    /** One shield half, once: only at stage 6 (the gang's member), never while one is owned or the shield is restored. */
    private static List<Step> half(Native950QShieldOfArrav q, Player p, WorldObject o, int half, boolean member, List<Step> owned, List<Step> noRoom, List<Step> empty) {
        if (Native950QuestExchange.owns(p, half)) return owned;
        if (!q.at(p, PHOENIX) || !member || Native950QuestExchange.owns(p, RESTORED_SHIELD)) return empty;
        if (!Native950Skilling.canGiveItems(p, new Item[]{new Item(half)})) return noRoom;
        boolean taken = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(half)}, () -> q.word(p),
                () -> Native950QuestReach.beside(p, o) && q.at(p, PHOENIX) && !Native950QuestExchange.owns(p, half) && !Native950QuestExchange.owns(p, RESTORED_SHIELD), () -> { });
        return taken ? steps(item(half, "You find half of a shield, which you take.")) : noRoom;
    }

    // ================================================================================================ Baraek
    private static List<Step> baraekScript(Native950QShieldOfArrav q, Player p, NPC n) {
        final int b = n.getId();
        if (!q.valid(p)) return steps(END);
        if (q.stage(p) >= BARAEK_PAID) return baraekDirections(q, p, n);
        return steps(me("Can you tell me where I can find the Phoenix Gang?"),
                say(b, "Sh sh sh, not so loud!<br>You don't want to get me in trouble!"),
                me("So DO you know where they are?"),
                say(b, "I may do.<br>But I don't want to get into trouble for revealing their hideout."),
                say(b, "Of course, if I was, say 10 gold coins richer I may happen to be more inclined to take that sort of risk..."),
                again(() -> bribery(q, p, n)));
    }
    /** {{Tselect|anchor=bribery}}: the first row depends on the coins held when the menu opens. */
    private static List<Step> bribery(Native950QShieldOfArrav q, Player p, NPC n) {
        final int b = n.getId();
        if (!q.at(p, TOLD_BARAEK)) return steps(END);
        List<Step> richer = steps(say(b, "What? You're meant to bribe me, not the other way around... Oh, forget it!"), again(() -> bribery(q, p, n)));
        List<Step> refuse = steps(me("No. I don't like things like bribery."),
                say(b, "Heh. And you want to deal with the Phoenix Gang? They're involved in much worse than a bit of bribery."), again(() -> bribery(q, p, n)));
        if (!canPay(p, BARAEK_PRICE))
            return steps(menu("Choose an option:", labels("I haven't got that much.", "Yes. I'd like to be 10 gold coins richer.", "No, I don't like things like bribery."),
                    steps(me("I haven't got that much."), say(b, "In that case I wouldn't dare tell you anything about the Phoenix Gang."), again(() -> bribery(q, p, n))),
                    richer, refuse));
        List<Step> pay = steps(me("Alright. Have 10 gold coins."), act(() -> {
            boolean paid = q.pay(p, BARAEK_PRICE, () -> Native950QuestReach.nearNpc(p, n) && q.at(p, TOLD_BARAEK), () -> q.set(p, BARAEK_PAID, 0));
            return paid ? baraekDirections(q, p, n) : steps(me("I haven't got that much."), say(b, "In that case I wouldn't dare tell you anything about the Phoenix Gang."));
        }));
        return steps(menu("Choose an option:", labels("Alright. Have 10 gold coins.", "Yes. I'd like to be 10 gold coins richer.", "No, I don't like things like bribery."),
                pay, richer, refuse));
    }
    /** {{anchor|remind-phoenix-gang}} and its "Select an Option" menu. */
    private static List<Step> baraekDirections(Native950QShieldOfArrav q, Player p, NPC n) {
        final int b = n.getId();
        return steps(say(b, "To get to the gang hideout, enter Varrock through the south gate. Then, if you take the first turning east, somewhere along there is an alleyway to the south."),
                say(b, "The door at the end of there is the entrance to the Phoenix Gang. They're operating there under the name of the VTAM Corporation. Be careful. The Phoenixes ain't the types to be messed about."),
                menu("Select an Option", labels("You're really bad at giving directions.", "Thanks!"),
                        steps(me("Seriously...I paid 10 gold coins for that?<br>I hope you're a better fur trader than a navigator."),
                                say(b, "Hey now...the Phoenix Gang make it their business to not be easy to find. Look, if you get lost, talk to Charlie the tramp near the Varrock south gate. He can give you better directions."),
                                again(() -> baraekPostBribe(q, p, n))),               // {{Tact|continue|postbribe-baraek}}
                        steps(END)));
    }
    /**
     * {{Tselect|anchor=postbribe-baraek}}. "Can you sell me some furs?" (quest=no) hands over to Baraek's ordinary
     * conversation, the one the shared chooser's "Talk about something else." plays: the fur trade is not this quest's.
     */
    private static List<Step> baraekPostBribe(Native950QShieldOfArrav q, Player p, NPC n) {
        if (!q.valid(p) || q.stage(p) < BARAEK_PAID) return steps(END);
        return steps(menu("Choose an option:", labels("Remind me where I can find the Phoenix Gang.", "Can you sell me some furs?", "Farewell."),
                steps(again(() -> baraekDirections(q, p, n))),
                steps(act(() -> Native950Transcripts.talk(p, n) ? null : steps(END))),
                steps(END)));
    }

    // ================================================================================================ Straven
    private static List<Step> stravenScript(Native950QShieldOfArrav q, Player p, NPC n) {
        final int s = n.getId();
        if (!q.valid(p)) return steps(END);
        switch (q.stage(p)) {
            case BARAEK_PAID: return steps(me("What's through that door?"),
                    say(s, "Hey! You can't go in there. Only authorised personnel of the VTAM Corporation are allowed beyond this point."),
                    again(() -> stravenFirst(q, p, n)));
            case STRAVEN_TASK: {
                List<Step> out = steps(say(s, "How's your little mission going?"));
                if (carries(p, INTEL_REPORT)) {
                    out.add(me("I have the intelligence report!"));
                    out.add(say(s, "Let's see it then."));
                    out.add(act(() -> {
                        int slot = Native950QuestExchange.findOrdinary(p, INTEL_REPORT);
                        if (slot < 0 || !Native950QuestExchange.exchangeSlot(p, slot, INTEL_REPORT, new Item[0], () -> q.word(p),
                                () -> Native950QuestReach.nearNpc(p, n) && q.at(p, STRAVEN_TASK), () -> q.set(p, PHOENIX, 0))) return steps(END);
                        return steps(item(INTEL_REPORT, "You hand over the report. The man reads the report."),
                                say(s, "Yes. Yes, this is very good."),
                                say(s, "Very well, then! You can join the Phoenix Gang! I am Straven, one of the gang leaders."),
                                me("Nice to meet you."),
                                say(s, "You now have access to the inner sanctum of our subterranean hideout, and our weapons supply depot round the front of this building."));
                    }));
                    return out;
                }
                if (Native950QuestExchange.owns(p, INTEL_REPORT)) {
                    out.add(me("I have the intelligence report!")); out.add(say(s, "Let's see it then."));
                    out.add(me("Let me go get it.")); out.add(say(s, "I'll wait here."));
                    return out;
                }
                out.add(me("I haven't managed to find the report yet..."));
                out.add(say(s, "You need to kill Jonny the Beard, who should be in the Blue Moon Inn."));
                out.add(say(s, "...I would guess. Not being a member of the Phoenix Gang and all."));
                return out;
            }
            default:
                if (q.blackArmCurrent(p)) return steps(say(s, "Black Arm dog! How dare you show your face?"),
                        say(s, "I trusted you. I welcomed you into our organisation."),
                        say(s, "It's not too late. Return to us. Forsake the Black Arm Gang, and arise like the glorious phoenix that is our namesake."),
                        // APPROXIMATED: the "Join Gang" pop-up is a message box and a No/Yes menu.
                        box("Do you want to join the Phoenix Gang?<br>You'll be able to change your allegiance back to the Black Arm Gang by talking to Katrine."),
                        menu("Join Gang", labels("No", "Yes"),
                                steps(say(s, "Then we have nothing more to discuss. You know where the door is.")),
                                steps(act(() -> q.switchTo(p, false) ? null : steps(END)),
                                        say(s, "You have made the right decision. Welcome back to the most reputable VTAM corporation."))));
                return steps(say(s, "Greetings, fellow gang member."), again(() -> stravenMember(q, p, n)));
        }
    }
    /** {{Tselect|anchor=straven-1}}: "I know who you are!" only after Baraek. */
    private static List<Step> stravenFirst(Native950QShieldOfArrav q, Player p, NPC n) {
        final int s = n.getId();
        if (!q.at(p, BARAEK_PAID)) return steps(END);
        List<Step> join = steps(say(s, "You mean you'd like to join the Phoenix Gang?"),
                say(s, "Well, obviously I can't speak for them, but the Phoenix Gang doesn't let people join just like that."),
                say(s, "You can't be too careful, you understand."),
                say(s, "Generally someone has to prove their loyalty before they can join."),
                me("How would I go about doing that?"),
                say(s, "Obviously, I would have no idea about that."),
                say(s, "Although having said that, a rival gang of ours, er, theirs, called the Black Arm Gang is supposedly meeting a contact from Port Sarim today in the Blue Moon Inn."),
                say(s, "The Blue Moon Inn is just by the south entrance to this city, and supposedly the name of the contact is Jonny the Beard."),
                say(s, "OBVIOUSLY I know NOTHING about the dealings of the Phoenix Gang, but I bet if SOMEBODY were to kill him and bring back his intelligence report, they would be considered loyal enough to join."),
                act(() -> { if (q.at(p, BARAEK_PAID)) q.set(p, STRAVEN_TASK, 0); return q.at(p, STRAVEN_TASK) ? null : steps(END); }),
                me("I'll get right on it."));
        List<Step> know = steps(say(s, "Really."), say(s, "Well?"), say(s, "Who are we then?"),
                me("This is the headquarters of the Phoenix Gang, the most powerful crime syndicate this city has ever seen!"),
                say(s, "No, this is a legitimate business run by legitimate businessmen."),
                say(s, "Supposing we were this 'Phoenix Gang', however, what would you want with us?"),
                menu("Select an Option", labels("I'd like to offer you my services.", "I want nothing. I was just making sure you were them."),
                        join, steps(say(s, "Well, then get lost and stop wasting my time."), say(s, "...if you know what's good for you."))));
        return steps(menu("Choose an option:", labels("I know who you are!", "How do I get a job with the VTAM corporation?", "Why not?", "Farewell."),
                know,
                steps(say(s, "Get a copy of the Varrock Herald. If we have any positions right now, they'll be advertised in there."), again(() -> stravenFirst(q, p, n))),
                steps(say(s, "Sorry. That's classified information."), again(() -> stravenFirst(q, p, n))),
                steps(END)));
    }
    /** {{Tselect|anchor=straven-2}}. */
    private static List<Step> stravenMember(Native950QShieldOfArrav q, Player p, NPC n) {
        final int s = n.getId();
        if (!q.phoenixCurrent(p)) return steps(END);
        return steps(menu("Select an Option", labels("I've heard you've got some cool treasures in this place.", "Any suggestions for where I can go thieving?",
                        "Where's the Black Arm Gang hideout?", "Farewell."),
                steps(say(s, "Oh yeah, we've all stolen some stuff in our time. Those candlesticks down here, for example, were quite a challenge to get out of the palace."),
                        me("And the shield of Arrav? I heard you got that!"),
                        say(s, "Whoa...that's a blast from the past! We stole that years and years ago! We don't even have all the shield any more."),
                        say(s, "About five years ago we had a massive fight in our gang and the shield got broken in half during that fight."),
                        say(s, "Shortly after the fight some gang members decided they didn't want to be part of our gang anymore. So they split off to form their own gang."),
                        say(s, "The Black Arm Gang."),
                        say(s, "On their way out they looted what treasures they could from us - which included one of the halves of the shield. We've been rivals with the Black Arms ever since."),
                        again(() -> stravenMember(q, p, n))),
                steps(say(s, "You can always try the marketplace in Ardougne. LOTS of opportunity there!"), again(() -> stravenMember(q, p, n))),
                steps(me("Where's the Black Arm Gang hideout? I wanna go sabotage 'em!"),
                        say(s, "That would be a little tricky; their security is pretty good."),
                        say(s, "Not as good as ours, obviously."),
                        say(s, "But still good."),
                        say(s, "If you really want to go there, it's in the alleyway to the west as you come in the south gate."),
                        say(s, "One of our operatives is often near the alley - a red haired tramp, goes by the name of Charlie. He may be able to give you some ideas."),
                        me("Thanks for the help!"),
                        again(() -> stravenMember(q, p, n))),
                steps(END)));
    }

    // ================================================================================================ Charlie the Tramp
    private static final String BLACK_ARM_LOCATION = "The ruthless and notorious Black Arm Gang have their headquarters down the alleyway to the west of us. Talk to a lady called Katrine. But don't upset her, and tell her I sent you. She's pretty dangerous.";
    /** Transcript:Charlie the Tramp, Standard dialogue, after the quest: the same directions, "and don't tell her I sent you". */
    private static final String BLACK_ARM_LOCATION_AFTER = "The ruthless and notorious Black Arm Gang have their headquarters down the alleyway to the west of us. Talk to a lady called Katrine. But don't upset her, and don't tell her I sent you. She's pretty dangerous.";

    private static List<Step> charlieScript(Native950QShieldOfArrav q, Player p, NPC n) {
        return steps(say(n.getId(), "Spare some change, guv?"), again(() -> charlieMenu(q, p, n)));
    }
    /**
     * Stages 0-3: Transcript:Charlie the Tramp's Standard dialogue with its "(Only before Shield of Arrav)" row; stages
     * 4-6: the quest menu (Transcript:Shield of Arrav), the Black Arm row once I am a Phoenix Gang member (see the
     * report); stage 7: the Standard dialogue with its two "(Only after Shield of Arrav)" rows.
     */
    private static List<Step> charlieMenu(Native950QShieldOfArrav q, Player p, NPC n) {
        final int c = n.getId();
        if (!q.valid(p)) return steps(END);
        int s = q.stage(p);
        boolean blackArm = q.at(p, PHOENIX), known = blackArm && q.has(p, CHARLIE);
        List<Step> who = steps(say(c, "Charles. Charles E. Trampin' at your service. Now, about that change you were going to give me..."), again(() -> charlieMenu(q, p, n)));
        List<Step> charity = steps(say(c, "'What's in it for me?' Whatever happened to charity? Have you no consideration for those less fortunate than yourself?"), again(() -> charlieMenu(q, p, n)));
        List<Step> what = blackArm && !known
                ? steps(say(c, "I know you're looking for the Black Arm Gang."), me("How do you know that?"),
                        say(c, "In my current profession, I spend a lot of time on the streets. I hear things, and for a mere 10 gold, I'll tell you how to join the Black Arm Gang."),
                        again(() -> charliePay(q, p, n)))
                : charity;
        List<Step> phoenix = steps(say(c, "Yeah, I heard you talked to Baraek. It's easy to get lost on the streets of Varrock. Now listen closely..."),
                say(c, "To get to the Phoenix hideout, walk east from here. It's the street with the Blue Moon Inn on the corner."),
                say(c, "Take the first alley leading south off of the road and you'll find the hideout at the end of that alley. It's called the VTAM corporation."),
                me("VTAM. Got it."), again(() -> charlieMenu(q, p, n)));
        List<Step> job = steps(say(c, "You startin'? I hope your nose falls off!"));
        if (s < BARAEK_PAID) return steps(menu("Choose an option:", labels("Who are you?", "What's in it for me?", "Sorry, I haven't got any money.", "Get a job!"),
                who, charity, steps(say(c, "Thanks anyway."), again(() -> charlieMenu(q, p, n))), job));
        if (s >= COMPLETE) return steps(menu("Choose an option:", labels("Who are you?", "What's in it for me?", "Do you know where I can find the Black Arm Gang hideout?",
                "I'm looking for the Phoenix Gang hideout.", "Get a job!"),
                who, charity, steps(say(c, "Short memory, eh?"), say(c, BLACK_ARM_LOCATION_AFTER), again(() -> charlieMenu(q, p, n))), phoenix, job));
        if (!blackArm) return steps(menu("Choose an option:", labels("Who are you?", "What's in it for me?", "I'm looking for the Phoenix Gang hideout.", "Get a job!"),
                who, what, phoenix, job));
        List<Step> where;
        if (known) where = steps(say(c, "Short memory, eh?"), say(c, BLACK_ARM_LOCATION), again(() -> charlieMenu(q, p, n)));
        else if (q.has(p, HALF_PAID)) where = steps(say(c, "If you pay me the other 5 gold, I'll tell you."), again(() -> charlieRest(q, p, n)));
        else where = steps(say(c, "Sure, I know everything there is to know about this city. I'd be happy to tell you for 10 gold."), again(() -> charliePay(q, p, n)));
        return steps(menu("Choose an option:", labels("Who are you?", "What's in it for me?", "Do you know where I can find the Black Arm Gang hideout?",
                "I'm looking for the Phoenix Gang hideout.", "Get a job!"), who, what, where, phoenix, job));
    }
    /** {{Tselect|anchor=pay-charlie}}. */
    private static List<Step> charliePay(Native950QShieldOfArrav q, Player p, NPC n) {
        final int c = n.getId();
        if (!q.at(p, PHOENIX) || q.has(p, CHARLIE)) return steps(END);
        if (q.has(p, HALF_PAID)) return steps(say(c, "If you pay me the other 5 gold, I'll tell you."), again(() -> charlieRest(q, p, n)));
        List<Step> full = steps(act(() -> {
            if (!canPay(p, CHARLIE_PRICE)) return steps(me("Oh, wait.<br>I haven't got enough.<br>Sorry."), say(c, "Well...no pay, no info."));
            int f = q.questFlags(p);
            boolean paid = q.pay(p, CHARLIE_PRICE, () -> Native950QuestReach.nearNpc(p, n) && q.at(p, PHOENIX) && q.questFlags(p) == f && !q.has(p, CHARLIE) && !q.has(p, HALF_PAID),
                    () -> q.set(p, PHOENIX, f | CHARLIE));
            return paid ? steps(say(c, BLACK_ARM_LOCATION)) : steps(me("Oh, wait.<br>I haven't got enough.<br>Sorry."), say(c, "Well...no pay, no info."));
        }));
        List<Step> half = steps(say(c, "I guess that'll have to do, then."), act(() -> {
            if (!canPay(p, CHARLIE_HALF)) return steps(me("Oh wait. I haven't got enough, sorry."), say(c, "Well no pay, no info."));
            int f = q.questFlags(p);
            boolean paid = q.pay(p, CHARLIE_HALF, () -> Native950QuestReach.nearNpc(p, n) && q.at(p, PHOENIX) && q.questFlags(p) == f && !q.has(p, CHARLIE) && !q.has(p, HALF_PAID),
                    () -> q.set(p, PHOENIX, f | HALF_PAID));
            if (!paid) return steps(me("Oh wait. I haven't got enough, sorry."), say(c, "Well no pay, no info."));
            return steps(say(c, "Great, thanks."), me("So where is the hideout, then?"), say(c, "If you pay me the other 5 gold, I'll tell you."), again(() -> charlieRest(q, p, n)));
        }));
        return steps(menu("Select an Option", labels("That sounds fair. (Pay 10 gold.)", "10 gold? That's too much. (Pay 5 gold.)", "Never mind. I'll find it myself."),
                full, half, steps(say(c, "Well, you know where to find me if you get lost!"))));
    }
    /** The second five coins; either way the transcript returns to Charlie's first menu ({{Tact|initial}}). */
    private static List<Step> charlieRest(Native950QShieldOfArrav q, Player p, NPC n) {
        final int c = n.getId();
        if (!q.at(p, PHOENIX) || !q.has(p, HALF_PAID)) return steps(END);
        return steps(menu("Select an Option", labels("You thieving gutter-scum! You'd better watch your back!", "I guess I don't have a choice. (Pay 5 gold.)"),
                steps(say(c, "Yeah, sure, whatever. You don't frighten me, pal."), again(() -> charlieRest(q, p, n))),
                steps(act(() -> {
                    if (!canPay(p, CHARLIE_HALF)) return steps(me("Wait, now I don't have enough coins."), say(c, "Too bad.<br>No pay, no info, and no refunds."));
                    int f = q.questFlags(p);
                    boolean paid = q.pay(p, CHARLIE_HALF, () -> Native950QuestReach.nearNpc(p, n) && q.at(p, PHOENIX) && q.questFlags(p) == f && q.has(p, HALF_PAID),
                            () -> q.set(p, PHOENIX, (f & ~HALF_PAID) | CHARLIE));
                    return paid ? steps(say(c, BLACK_ARM_LOCATION)) : steps(me("Wait, now I don't have enough coins."), say(c, "Too bad.<br>No pay, no info, and no refunds."));
                }), again(() -> charlieMenu(q, p, n)))));
    }

    // ================================================================================================ Katrine
    private static List<Step> katrineScript(Native950QShieldOfArrav q, Player p, NPC n) {
        final int k = n.getId();
        if (!q.valid(p)) return steps(END);
        if (q.has(p, BLACK_ARM)) {
            if (q.blackArmCurrent(p)) return steps(me("Hey."), say(k, "Hey."), again(() -> katrineMember(q, p, n)));
            String who = p.getAppearence().isMale() ? "guy" : "gal";
            return steps(say(k, "You've got some guts coming here, Phoenix " + who + "!"),
                    box("Katrine spits."),
                    say(k, "You got me the phoenix crossbows. You passed your initiation. And then you betrayed the Black Arm Gang. What's the matter with you?"),
                    say(k, "It's not too late for you. Return to the open...arm of the Black Arm Gang, and all shall be forgiven."),
                    // APPROXIMATED: the "Join Gang" pop-up is a message box and a No/Yes menu.
                    box("Do you want to join the Black Arm Gang?<br>You'll be able to change your allegiance back to the Phoenix Gang by talking to Straven."),
                    menu("Join Gang", labels("No", "Yes"),
                            steps(say(k, "Then get lost, Phoenix scum!")),
                            steps(act(() -> q.switchTo(p, true) ? null : steps(END)),
                                    say(k, "Alright. I forgive you. Welcome back to the Black Arm Gang. Don't let it happen again."))));
        }
        if (q.has(p, KATRINE_TASK)) {
            List<Step> out = steps(say(k, "Have you got those crossbows for me yet?"));
            int held = carried(p, CROSSBOW);
            if (held >= 2) {
                out.add(me("Yes, I have."));
                out.add(act(() -> {
                    int f = q.questFlags(p);
                    boolean given = Native950QuestExchange.exchange(p, new Item[]{new Item(CROSSBOW, 2)}, new Item[0], () -> q.word(p),
                            () -> Native950QuestReach.nearNpc(p, n) && q.at(p, PHOENIX) && q.questFlags(p) == f && !q.has(p, BLACK_ARM),
                            () -> q.set(p, PHOENIX, f | BLACK_ARM | CURRENT_BLACK_ARM));
                    if (!given) return steps(END);
                    return steps(item(CROSSBOW, "You give the crossbows to Katrine."),
                            say(k, "You're now a Black Arm Gang member. Feel free to enter any of the rooms of the ganghouse."));
                }));
            } else if (held == 1) {
                out.add(me("I have one...")); out.add(say(k, "I need two. Come back when you have them."));
            } else {
                out.add(me("No, I haven't yet found them."));
                out.add(say(k, "I need two crossbows stolen from the Phoenix Gang weapons stash, which if you head east for a bit, is a building on the south side of the road."));
                out.add(say(k, "Come back when you got 'em."));
            }
            return out;
        }
        return steps(me("What is this place?"), say(k, "It's a private business. Can I help you at all?"), again(() -> katrineFirst(q, p, n)));
    }
    /** {{Tselect|anchor=katrine-1}}. */
    private static List<Step> katrineFirst(Native950QShieldOfArrav q, Player p, NPC n) {
        final int k = n.getId();
        if (!q.at(p, PHOENIX) || !q.has(p, CHARLIE) || q.has(p, KATRINE_TASK)) return steps(END);
        List<Step> heard = steps(say(k, "Who told you that?"),
                menu("Select an Option", labels("I'd rather not reveal my sources.", "It was Charlie, the tramp outside.", "Everyone knows - it's no great secret."),
                        steps(say(k, "Yes, I can understand that.<br>So what do you want with us?"), again(() -> katrineJoin(q, p, n))),
                        steps(say(k, "Is that guy still out there? He's getting to be a nuisance. Remind me to send someone to kill him."),
                                say(k, "So now you've found us, what do you want?"), again(() -> katrineJoin(q, p, n))),
                        steps(say(k, "I thought we were safe back here!"),
                                me("Oh no, not at all... It's so obvious! Even the town guard have caught on..."),
                                say(k, "Wow! We MUST be obvious! I guess they'll be expecting bribes again soon in that case."),
                                say(k, "Thanks for the information."),
                                say(k, "Is there anything else you want to tell me?"), again(() -> katrineJoin(q, p, n)))));
        return steps(menu("Choose an option:", labels("I've heard you're the Black Arm Gang.", "What sort of business?", "I'm looking for fame and riches.", "Farewell."),
                heard,
                steps(me("What sort of business?"), say(k, "A small, family business. We give financial advice to other companies."), again(() -> katrineFirst(q, p, n))),
                steps(me("I'm looking for fame and riches."), say(k, "And you expect to find it up the back streets of Varrock?"), again(() -> katrineFirst(q, p, n))),
                steps(END)));
    }
    /** {{anchor|join-black-arm}}. */
    private static List<Step> katrineJoin(Native950QShieldOfArrav q, Player p, NPC n) {
        final int k = n.getId();
        if (!q.at(p, PHOENIX) || q.has(p, KATRINE_TASK)) return steps(END);
        List<Step> rival = steps(say(k, "Thinking about it... I may have a solution actually."),
                say(k, "Our rival gang - the Phoenix Gang - has a weapons stash a little east of here."),
                say(k, "We're fresh out of crossbows, so if you could steal a couple of crossbows for us it would be very much appreciated."),
                say(k, "Then I'll be happy to call you a Black Arm."),
                me("Sounds simple enough. Any particular reason you need two of them?"),
                say(k, "I have an idea for framing a local merchant who is refusing to pay our, very reasonable, 'keep-your-life-pleasant' insurance rates."),
                say(k, "I need two phoenix crossbows: one to kill somebody important with and the other to hide in the merchant's house where the local law can find it!"),
                say(k, "When they find it, they'll suspect him of murdering the target for the Phoenix Gang and, hopefully, arrest the whole gang! Leaving us as the only gang of thieves in Varrock! Brilliant, eh?"),
                me("Yeah, brilliant. So who are you planning to murder?"),
                say(k, "I haven't decided yet, but it'll need to be somebody important. Say, why are you being so nosey? You aren't with the law, are you?"),
                me("No, no! Just curious."),
                say(k, "You'd better just keep your mouth shut about this plan, or I'll make sure it stays shut for you. Now, are you going to go get those crossbows or not?"),
                again(() -> katrineTask(q, p, n)));
        List<Step> member = steps(say(k, "How unusual."),
                say(k, "Normally we recruit for our gang by watching local thugs and thieves in action. People don't normally waltz in here saying 'hello, can I play'."),
                say(k, "How can I be sure you can be trusted?"),
                menu("Select an Option", labels("Well, you can give me a try can't you?", "Well, people tell me I have an honest face."),
                        join(steps(say(k, "I'm not so sure.")), rival),
                        join(steps(say(k, "...How unusual. Someone honest wanting to join a gang of thieves. Excuse me if I remain unconvinced.")), rival)));
        return steps(menu("Select an Option", labels("I want to become a member of your gang.", "I want some hints for becoming a thief.", "I'm looking for the door out of here."),
                member,
                steps(say(k, "Well, I'm sorry luv, I'm not giving away any of my secrets."), say(k, "Not to people who ain't Black Arm members anyway."), again(() -> katrineJoin(q, p, n))),
                steps(box("Katrine groans."), say(k, "Try...the one you just came in?"), again(() -> katrineJoin(q, p, n)))));
    }
    private static List<Step> katrineTask(Native950QShieldOfArrav q, Player p, NPC n) {
        final int k = n.getId();
        if (!q.at(p, PHOENIX) || q.has(p, KATRINE_TASK)) return steps(END);
        return steps(menu("Select an Option", labels("No problem. I'll get you two phoenix crossbows.", "Sounds a little tricky. Got anything easier?"),
                steps(act(() -> {
                    int f = q.questFlags(p);
                    if (!q.at(p, PHOENIX) || (f & CHARLIE) == 0 || (f & KATRINE_TASK) != 0) return steps(END);
                    q.set(p, PHOENIX, f | KATRINE_TASK);
                    return null;
                }), say(k, "Great! You'll find the Phoenix gang's weapon stash just next to a temple, due east of here.")),
                steps(say(k, "If you're not up to a little bit of danger I don't think you've got anything to offer our gang."), again(() -> katrineTask(q, p, n)))));
    }
    private static List<Step> katrineMember(Native950QShieldOfArrav q, Player p, NPC n) {
        final int k = n.getId();
        if (!q.blackArmCurrent(p)) return steps(END);
        return steps(menu("Choose an option:", labels("Who are all those people in there?", "Teach me to be a top class criminal!", "Farewell."),
                steps(say(k, "They're just various rogues and thieves."), me("They don't say a lot..."), say(k, "Nope."), again(() -> katrineMember(q, p, n))),
                steps(say(k, "Teach yourself."), again(() -> katrineMember(q, p, n))),
                steps(END)));
    }

    // ================================================================================================ King Roald
    private static List<Step> roaldScript(Native950QShieldOfArrav q, Player p, NPC n) {
        final int k = n.getId();
        if (Native950QuestRewards.owed(p, q))
            return steps(act(() -> q.claim(p, n) ? steps(say(k, "1,200 coins was a fortune in my father's day. I hope it serves you well in your adventures."))
                    : steps(END)));
        if (!q.at(p, PHOENIX)) return steps(END);
        if (carries(p, RESTORED_SHIELD))
            return steps(me("Your majesty, I have come to claim the reward for the return of the Shield Of Arrav."),
                    item(RESTORED_SHIELD, "You show the re-assembled shield to the king."),
                    say(k, "My goodness! My father set a bounty on this shield many years ago!<br>I never thought I would live to see the day when someone came forward to claim it."),
                    say(k, "1,200 coins was a fortune in my father's day. I hope it serves you well in your adventures.<br>The museum of Varrock shall proudly display the Shield of Arrav once again."),
                    act(() -> { q.finish(p, n); return steps(END); }));
        return steps(me("Your majesty, I have recovered the Shield of Arrav; I would like to claim the reward."),
                say(k, "The Shield of Arrav, eh? Yes, I do recall my father, King Roald, put a reward out for that."),
                say(k, "The Shield of Arrav is broken, however. I cannot accept it in its current state."));
    }
}
