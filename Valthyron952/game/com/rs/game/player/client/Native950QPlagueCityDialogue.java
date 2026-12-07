package com.rs.game.player.client;

import com.rs.game.ForceTalk;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QPlagueCity.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Plague City's conversations, in the order and wording of the RS3 wiki's Transcript:Plague City (read 23 Sep 2026). Every
 * page re-checks its guard (reach to the NPC, or the door the conversation belongs to) and every action re-checks its own
 * exact stage before anything moves, so a stale, replayed or walked-away answer changes nothing.
 */
final class Native950QPlagueCityDialogue {
    private static final String SELECT = "Select an option";
    private final Native950QPlagueCity q;

    Native950QPlagueCityDialogue(Native950QPlagueCity quest) { this.q = quest; }

    // ================================================================================================ NPC identity
    static boolean alrena(NPC n) { return home(n, ALRENA, ALRENA_TILE, 6); }
    static boolean jethick(NPC n) { return home(n, JETHICK, JETHICK_TILE, 3); }
    static boolean ted(NPC n) { return home(n, TED, TED_TILE, 3); }
    static boolean martha(NPC n) { return home(n, MARTHA, MARTHA_TILE, 3); }
    static boolean milli(NPC n) { return home(n, MILLI, MILLI_TILE, 3); }
    static boolean billy(NPC n) { return home(n, BILLY, TED_TILE, 4); }
    static boolean clerk(NPC n) { return home(n, CLERK, CLERK_TILE, 4); }
    static boolean bravek(NPC n) { return home(n, BRAVEK, BRAVEK_TILE, 3) && !home(n, BRAVEK, BRAVEK_DUPLICATE, 0); }
    static boolean elena(NPC n) { return home(n, ELENA_CELL, ELENA_CELL_TILE, 2); }
    static boolean doorMourner(NPC n) { return mournerDoor(n) != null; }
    /**
     * The plague-house door a mourner guards: one of the city table's mourners around the house (2530,3274, 2534,3273 beside
     * the west door, 2539,3273 beside the east door), each mapped to the door whose outside tile is nearest to it.
     */
    static WorldTile[] mournerDoor(NPC n) {
        if (n == null || n.getId() != MOURNER || !Native950QuestReach.inside(n, 0, 2528, 3272, 2545, 3276)) return null;
        return chebyshev(n, PLAGUE_WEST[1]) <= chebyshev(n, PLAGUE_EAST[1]) ? PLAGUE_WEST : PLAGUE_EAST;
    }
    private static int chebyshev(WorldTile a, WorldTile b) { return Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getY() - b.getY())); }

    private int s(Player p) { return q.valid(p) ? q.stage(p) : -1; }

    /** The stages each NPC has lines for (a claim is cheap and side-effect free). */
    boolean claims(Player p, NPC n) {
        int s = s(p);
        if (billy(n)) return true;
        if (s < 0) return gardenEdmond(n) || alrena(n) || sewerEdmond(n) || jethick(n) || ted(n) || martha(n) || milli(n) || clerk(n) || bravek(n) || elena(n);
        if (gardenEdmond(n)) return s <= SOFT || s == COMPLETE;
        if (sewerEdmond(n)) return s >= SEWER && s < COMPLETE;
        if (alrena(n)) return s >= STARTED;
        if (jethick(n)) return s >= CITY && s < COMPLETE;
        if (ted(n) || martha(n)) return s >= RETURNED;
        if (milli(n)) return s >= RETURNED;
        if (clerk(n)) return s >= CITY && s < COMPLETE;
        if (bravek(n)) return s >= ANNOUNCED;
        if (elena(n)) return s == UNLOCKED;
        return false;
    }

    void open(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> script(p, n), guard));
    }

    private List<Step> script(Player p, NPC n) {
        if (billy(n)) { p.sendMessage("Billy isn't interested in talking."); return null; }
        if (!q.valid(p)) return steps(say(n.getId(), "Your saved Plague City progress is not supported. It has been kept unchanged."));
        if (gardenEdmond(n)) return edmond(p, n);
        if (sewerEdmond(n)) return sewerEdmondScript(p, n);
        if (alrena(n)) return alrenaScript(p, n);
        if (jethick(n)) return jethickScript(p, n);
        if (ted(n) || martha(n)) return rehnison(p, n);
        if (milli(n)) return milliScript(p);
        if (clerk(n)) return clerkScript(p);
        if (bravek(n)) return bravekScript(p, n);
        if (elena(n)) return elenaScript(p, n);
        return null;
    }

    // ================================================================================================ Edmond (garden)
    private List<Step> edmond(Player p, NPC n) {
        final int e = EDMOND;
        int s = q.stage(p);
        switch (s) {
            case 0: return steps(me("Hello old man."), say(e, "Sorry, I can't stop to talk..."), me("Why, what's wrong?"),
                    say(e, "I've got to find my daughter. I pray that she is still alive..."),
                    menu(SELECT, labels("What's happened to her?", "Well, good luck finding her."),
                            steps(me("What's happened to her?"),
                                    say(e, "Elena's a missionary and a healer. Three weeks ago she managed to cross the Ardougne wall... No-one's allowed to cross the wall in case they spread the plague. But after hearing the screams of suffering she felt she had to help. She said she'd be gone for a few days but we've heard nothing since."),
                                    accept(p, KEY, "Plague City",
                                            steps(me("Tell me more about the plague."),
                                                    say(e, "The mourners can tell you more than me. They're the only ones allowed to cross the border. I do know the plague is a horrible way to go... That's why Elena felt she had to go help."),
                                                    me("Can I help find her?"),
                                                    say(e, "Really, would you? I've been working on a plan to get into West Ardougne, but I'm too old and tired to carry it through. If you're going into West Ardougne you'll need protection from the plague. My wife made a special gasmask for Elena with dwellberries rubbed into it. Dwellberries help repel the virus! We need some more though..."),
                                                    me("Where can I find these Dwellberries?"),
                                                    say(e, "The only place I know of is McGrubor's Wood just north of the Rangers' Guild."),
                                                    me("Ok, I'll go and get some."),
                                                    say(e, "The foresters keep a close eye on it, but there is a back way in.")),
                                            steps(me("I'm sorry, I have to go."), say(e, "Well if you hear anything about Elena please tell me."), me("I will, Goodbye.")))),
                            steps(me("Well, good luck finding her."))));
            case STARTED: return steps(me("Hello Edmond."), say(e, "Have you got the dwellberries yet?"),
                    act(() -> Native950QuestExchange.ordinaryHeld(p, DWELLBERRIES, 1)
                            ? steps(me("Yes I've got some here."), say(e, "Take them to my wife Alrena, she's inside."))
                            : steps(me("Sorry, I'm afraid not."), say(e, "You'll probably find them in McGrubor's Wood it's just west of Seers village."),
                                    me("Ok, I'll go and get some."), say(e, "The foresters keep a close eye on it, but there is a back way in."))));
            case MASK: return steps(me("Hi Edmond, I've got the gasmask now."),
                    say(e, "Good stuff, now for the digging. Beneath us are the Ardougne sewers, there you'll find access to West Ardougne. The problem is the soil is rock hard. You'll need to pour on several buckets of water to soften it up. I'll keep an eye out for the mourners."),
                    perform(() -> { if (q.at(p, MASK)) q.set(p, SOFTEN, 0); }));
            case SOFT: return steps(me("I've soaked the soil with water."), say(e, "That's great, it should be soft enough to dig through now."));
            case COMPLETE: return edmondAfter(p, n);
            default: return steps(say(e, "How's it going?"), me("I still need to pour more buckets of water on the soil."));
        }
    }

    /**
     * Post-quest Edmond: the owed reward first, then a replacement scroll unless it was read or is in the backpack (Transcript:
     * the menu is skipped only "If the player has already read the magic scroll or has it in inventory"; RS3 wiki A magic
     * scroll: Edmond "has an infinite amount", and extra scrolls read after the first explode into ashes).
     */
    private List<Step> edmondAfter(Player p, NPC n) {
        final int e = EDMOND;
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        if (Native950QuestRewards.owed(p, q))
            return steps(say(e, "Ah hello again and thank you again for rescuing my daughter."),
                    act(() -> Native950QuestRewards.claim(p, q, REWARD, guard)
                            ? steps(say(e, "Here take this magic scroll, I have little use for it but it may help you.")) : null));
        boolean lost = (q.questFlags(p) & SCROLL_READ) == 0 && p.getInventory().getNumberOf(MAGIC_SCROLL) == 0;
        if (!lost) return steps(say(e, "Ah hello again and thank you again for rescuing my daughter."), me("No problem."));
        return steps(say(e, "Ah hello again and thank you again for rescuing my daughter."),
                menu(SELECT, labels("Do you have any more of those scrolls?", "No problem."),
                        steps(me("Do you have any more of those scrolls?"), say(e, "Yes, here you go."),
                                act(() -> {
                                    int f = q.flags(p);
                                    boolean given = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(MAGIC_SCROLL, 1)}, () -> q.word(p),
                                            () -> guard.getAsBoolean() && q.at(p, COMPLETE) && q.flags(p) == f && (f & SCROLL_READ) == 0
                                                    && p.getInventory().getNumberOf(MAGIC_SCROLL) == 0, () -> { });
                                    if (!given) noRoom(p);
                                    return null;
                                })),
                        steps(me("No problem."))));
    }

    // ================================================================================================ Edmond (sewer)
    private List<Step> sewerEdmondScript(Player p, NPC n) {
        final int e = EDMOND;
        int s = q.stage(p);
        if (s == SEWER) {
            if ((q.questFlags(p) & GRILL_TRIED) != 0)
                return steps(me("Edmond, I can't get through to West Ardougne! There's an iron grill blocking my way, I can't pull it off alone."),
                        say(e, "If you get some rope you could tie to the grill, then we could both pull it at the same time."));
            return landing();
        }
        if (s == ROPE) return steps(me("I've tied a rope to the grill over there, will you help me pull it off?"), say(e, "Alright, let's get to it..."),
                act(() -> { if (q.at(p, ROPE) && !pulling(p)) q.startPull(p, n); return steps(END); }));
        if (s == GRILL_OFF) return directions();
        if (s == FREED) return steps(
                say(e, "Thank you, thank you! Elena beat you back by minutes. Now I said I'd give you a reward. What can I give you as a reward I wonder? Here take this magic scroll, I have little use for it but it may help you."),
                act(() -> { Native950QuestRewards.complete(p, q, FREED, 0, REWARD, () -> Native950QuestReach.nearNpc(p, n)); return steps(END); }));
        return steps(me("Hello."), say(e, "Have you found Elena yet?"), me("Not yet, it's a big city over there."),
                say(e, s == CITY ? "Don't forget to look for my friend Jethick. He may be able to help." : "I hope it's not too late."));
    }
    private static List<Step> landing() {
        return steps(say(EDMOND, "I think it's the pipe to the south that comes up in West Ardougne."), me("Alright I'll check it out."),
                say(EDMOND, "Once you're in the city look for a man called Jethick, he's an old friend and should help you. Send him my regards, I haven't seen him since before Elena was born."),
                me("Alright, thanks I will."));
    }
    private static List<Step> directions() {
        return steps(say(EDMOND, "Once you're in the city look for my old friend, Jethick. I expect he'll help you. Send him my regards; I haven't seen him since before Elena was born."),
                me("Thanks, I will."));
    }
    /** After the scene: Edmond's directions (guard: still in the sewer). */
    void afterPull(Player p, NPC edmond) {
        if (edmond != null) Native950FaceLock.lock(p, edmond);
        p.getDialogueManager().startDialogue(new Native950QuestScript(Native950QPlagueCityDialogue::directions, () -> inSewer(p)));
    }
    /** Transcript: "Attempting to climb up the pipe without wearing a gas mask". */
    void maskRefusal(Player p) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(say(EDMOND, "I can't let you enter the city without your gasmask on.")), () -> inSewer(p)));
    }

    /** Transcript "Digging". Stage 7: the soil crumbles, the player and Edmond land in the sewer, then his landing lines. */
    void dig(Player p) {
        if (!q.at(p, SOFT)) {
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(item(SPADE, "You dig the soil...<br>The ground is rather hard.")), () -> inGarden(p)));
            return;
        }
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> join(steps(
                item(SPADE, "You dig deep into the soft soil... Suddenly it crumbles away!"),
                act(() -> {
                    if (!q.at(p, SOFT) || !nearPatch(p) || !hasSpade(p) || !Native950QuestReach.ready(p)) return steps(END);
                    q.set(p, SEWER, 0);
                    p.resetWalkSteps(); p.setNextWorldTile(new WorldTile(LANDING));
                    p.sendMessage("You fall through...");
                    p.sendMessage("...you land in the sewer.");
                    p.sendMessage("Edmond follows you down the hole.");
                    // RS3 wiki The Cellar Dwellers: "unlocked during Plague City", location "Sewers of East Ardougne"; the region
                    // music table has no entry for this sewer (region 10136), so the quest unlocks it where the player lands.
                    Native950QuestPresentation.unlockMusic(p, MUSIC_TRACK);
                    return null;
                })), landing()), () -> inGarden(p) || inSewer(p)));
    }

    /** Transcript "Using a rope on the grill": the rope is tied (varbit 11268 = 1). */
    void tieRope(Player p, WorldObject grill, int slot) {
        boolean tied = Native950QuestExchange.exchangeSlot(p, slot, ROPE_ITEM, new Item[0], () -> q.word(p),
                () -> Native950QuestReach.beside(p, grill) && q.at(p, SEWER), () -> q.set(p, ROPE, 0));
        if (tied) p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(item(ROPE_ITEM, "You tie the end of the rope to the sewer pipe's grill.")), () -> inSewer(p)));
    }

    // ================================================================================================ Alrena
    private List<Step> alrenaScript(Player p, NPC n) {
        final int a = ALRENA;
        int s = q.stage(p);
        BooleanSupplier near = () -> Native950QuestReach.nearNpc(p, n);
        if (s == STARTED) return steps(me("Hello, Edmond has asked me to help find your daughter."),
                say(a, "Yes he told me. I've begun making your special gas mask, but I need some dwellberries to finish it."),
                act(() -> Native950QuestExchange.ordinaryHeld(p, DWELLBERRIES, 1) ? giveBerries(p, near)
                        : steps(me("I'll try to get some."), say(a, "The best place to look is in McGrubor's Wood to the west of Seers village."))));
        if (s == MASK) return steps(me("Hello Alrena."), say(a, "Hello darling, I think Edmond had a good idea of how to get into West Ardougne, you should hear his idea."),
                me("Alright I'll go and see him now."));
        if (s >= SOFTEN && s < SOFT) return steps(me("Hello Alrena."), say(a, "Hello darling, how's that tunnel coming along?"),
                me("I just need to soften the soil a little more and then we'll start digging."));
        if (s == SOFT) {
            List<Step> out = steps(me("Hello again Alrena."), say(a, "How's the tunnel going?"), me("I'm getting there."),
                    say(a, "One of the mourners has been sniffing around asking questions about you and Edmond, you should keep an eye out for him."),
                    me("Ok, thanks for the warning."));
            if (!Native950QuestExchange.owns(p, GAS_MASK)) { out.add(say(a, "I managed to finish the spare set of protective clothing, it's hidden in the wardrobe.")); out.add(me("Great, thanks Alrena!")); }
            return out;
        }
        if (s >= SEWER && s < CITY) return steps(me("Hello Alrena."), say(a, "Hi, have you managed to get through to West Ardougne?"),
                me("Not yet, but I should be going soon."), say(a, "Make sure you wear your mask while you're over there! I can't think of a worse way to die."),
                me("Ok, thanks for the warning."));
        if (s == NOTE) {
            List<Step> snape = steps(me("Hello Alrena."), say(a, "Hello, any word on Elena?"),
                    me("Not yet I'm afraid, I need to find some Snape grass first, any idea where I'd find some?"),
                    say(a, "It's not common round here, though I hear it's easy to find by the coast south west of Falador."),
                    me("Thanks, I'll go take a look."));
            // The pestle and mortar is handed over while the player holds none (the tool belt's own copy does not count: the transcript hands one over).
            if (Native950QuestExchange.owns(p, PESTLE_AND_MORTAR)) return snape;
            return join(snape, steps(me("I also need to get some chocolate powder for a hangover cure for the city warder."),
                    say(a, "Well I don't have any chocolate, but this may help."),
                    act(() -> {
                        boolean given = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(PESTLE_AND_MORTAR, 1)}, () -> q.word(p),
                                () -> near.getAsBoolean() && q.at(p, NOTE) && !Native950QuestExchange.owns(p, PESTLE_AND_MORTAR), () -> { });
                        if (!given) { noRoom(p); return steps(END); }
                        return steps(item(PESTLE_AND_MORTAR, "Alrena hands you a pestle and mortar."), me("Thanks."));
                    })));
        }
        if (s == COMPLETE) return steps(say(a, "Thank you for rescuing my daughter! Elena has told me of your bravery in entering a house that could have been plague infected. I can't thank you enough!"));
        return steps(me("Hello Alrena."), say(a, "Hello, any word on Elena?"), me("Not yet I'm afraid."), say(a, "Is there anything else I can do to help?"),
                me("It's alright, I'll get her back soon."), say(a, "That's the spirit, dear."));
    }
    /** Transcript "Gearing Up": the dwellberries for the gas mask, one atomic exchange. */
    private List<Step> giveBerries(Player p, BooleanSupplier near) {
        return steps(me("Yes I've got some here."),
                act(() -> Native950QuestExchange.exchange(p, new Item[]{new Item(DWELLBERRIES, 1)}, new Item[]{new Item(GAS_MASK, 1)}, () -> q.word(p),
                        () -> near.getAsBoolean() && q.at(p, STARTED), () -> q.set(p, MASK, 0)) ? null : steps(END)),
                item(DWELLBERRIES, "You give the dwellberries to Alrena."),
                box("Alrena crushes the berries into a smooth paste. She then smears the paste over a strange mask."),
                say(ALRENA, "There we go, all done. While in West Ardougne you must wear this at all times, or you could catch the plague."),
                item(GAS_MASK, "Alrena gives you the mask."),
                say(ALRENA, "I'll make a spare mask. I'll hide it in the wardrobe in case the mourners come in."));
    }

    // ================================================================================================ Jethick
    private List<Step> jethickScript(Player p, NPC n) {
        final int j = JETHICK;
        return steps(say(j, "Hello I don't recognise you. We don't get many newcomers around here."),
                menu(SELECT, labels("Hi, I'm looking for a woman from East Ardougne.", "So who's in charge here?"),
                        steps(me("Hi, I'm looking for a woman from East Ardougne called Elena."),
                                say(j, "East Ardougnian women are easier to find in East Ardougne. Not many would come to West Ardougne to find one. Although the name is familiar, what does she look like?"),
                                act(() -> Native950QuestExchange.ordinaryHeld(p, PICTURE, 1) ? picture(p, n)
                                        : steps(me("Um... brown hair... in her twenties..."),
                                                say(j, "Hmmm, that doesn't narrow it down a huge amount... I'll need to know more than that, or see a picture?")))),
                        steps(me("So who's in charge here?"),
                                say(j, "Well King Tyras has wandered off into the west kingdom. He doesn't care about the mess he's left here. The city warder Bravek is in charge at the moment... He's not much better."))));
    }
    /** Transcript: "You show Jethick the picture." then the errand (the book) while the Rehnisons still need it. */
    private List<Step> picture(Player p, NPC n) {
        final int j = JETHICK;
        List<Step> out = steps(item(PICTURE, "You show Jethick the picture."),
                say(j, "She came over here to help to aid plague victims. I think she is staying over with the Rehnison family. They live in the small timbered building at the far north side of town. I've not seen her in a while, mind."));
        int s = q.stage(p);
        if (s != CITY && s != BOOK) return out;
        if (Native950QuestExchange.owns(p, BOOK_ITEM)) { out.add(say(j, "You were supposed to be returning a book to them for me.")); out.add(me("Yes, I've got it here.")); return out; }
        out.add(say(j, "I don't suppose you could run me a little errand while you're over there? I borrowed this book from them. Can you return it?"));
        out.add(menu(SELECT, labels("Yes, I'll return it for you.", "No, I don't have time for that."),
                steps(me("Yes, I'll return it for you."),
                        act(() -> {
                            int from = q.stage(p);
                            boolean given = (from == CITY || from == BOOK) && Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(BOOK_ITEM, 1)}, () -> q.word(p),
                                    () -> Native950QuestReach.nearNpc(p, n) && q.at(p, from) && !Native950QuestExchange.owns(p, BOOK_ITEM), () -> q.set(p, BOOK, 0));
                            if (!given) { noRoom(p); return steps(END); }
                            return steps(item(BOOK_ITEM, "Jethick gives you a book."));
                        })),
                steps(me("No, I don't have time for that."))));
        return out;
    }

    // ================================================================================================ the Rehnisons
    private List<Step> rehnison(Player p, NPC n) {
        final int r = n.getId();
        int s = q.stage(p);
        if (s == RETURNED || s == PARENTS) return steps(me("Hi, I hear a woman called Elena is staying here."),
                say(r, "Yes she was staying here, but slightly over a week ago she was getting ready to go back. However she never managed to leave. My daughter Milli was playing near the west wall when she saw some shadowy figures jump out and grab her. Milli is upstairs if you wish to speak to her."),
                perform(() -> { if (q.at(p, RETURNED)) q.set(p, PARENTS, 0); }));
        if (s == COMPLETE) return steps(say(r, "Any luck finding Elena yet?"), me("Yes, she is safe at home now."), say(r, "That's good to hear, she helped us a lot."));
        return steps(say(r, "Any luck finding Elena yet?"), me("Not yet..."), say(r, "I wish you luck, she did a lot for us."));
    }
    private List<Step> milliScript(Player p) {
        final int m = MILLI;
        int s = q.stage(p);
        if (s == PARENTS) return steps(me("Hello. Your parents say you saw what happened to Elena..."),
                say(m, "*sniff* Yes I was near the south east corner when I saw Elena walking by. I was about to run to greet her when some men jumped out. They shoved a sack over her head and dragged her into a building."),
                me("Which building?"),
                say(m, "It was the boarded up building with no windows in the south east corner of West Ardougne."),
                perform(() -> { if (q.at(p, PARENTS)) q.set(p, MILLI_TOLD, 0); }));
        if (s == COMPLETE) return steps(say(m, "Have you found Elena yet?"), me("Yes, she's safe at home."), say(m, "I hope she comes and visits sometime."), me("Maybe."));
        return steps(say(m, "Have you found Elena yet?"), me("No, I'm still looking."), say(m, "I hope you find her. She was nice."));
    }

    // ================================================================================================ the Civic Office
    private List<Step> clerkScript(Player p) {
        final int c = CLERK;
        int s = q.stage(p);
        if (s >= ANNOUNCED) return steps(say(c, "Bravek will see you now but keep it short!"), me("Thanks, I won't take much of his time."));
        boolean tried = s == DOOR_TRIED;
        return steps(say(c, "Hello, welcome to the Civic Office of West Ardougne. How can I help you?"),
                tried ? menu(SELECT, labels("I need permission to enter a plague house.", "Who is through that door?", "I'm just looking thanks."),
                                permission(p), whoIsThere(p, true), steps(me("I'm just looking thanks.")))
                        : menu(SELECT, labels("Who is through that door?", "I'm just looking thanks."), whoIsThere(p, false), steps(me("I'm just looking thanks."))));
    }
    private List<Step> permission(Player p) {
        return steps(me("I need permission to enter a plague house."),
                say(CLERK, "Rather you than me! The mourners normally deal with that stuff, you should speak to them. Their headquarters are right near the city gate."),
                menu(SELECT, labels("I'll try asking them then.", "Surely you don't let them run everything for you?", "This is urgent though!"),
                        steps(me("I'll try asking them then.")),
                        steps(me("Surely you don't let them run everything for you?"),
                                say(CLERK, "Well, they do know what they're doing here. If they did start doing something badly Bravek, the city warder, would have the power to override them. I can't see that happening though."),
                                menu(SELECT, labels("I'll try asking them then.", "Can I speak to Bravek anyway?"),
                                        steps(me("I'll try asking them then.")),
                                        steps(me("Can I speak to Bravek anyway?"), say(CLERK, "He has asked not to be disturbed."),
                                                menu(SELECT, labels("This is urgent though!", "Ok, I'll leave him alone.", "Do you know when he will be available?"),
                                                        urgent(p), leave(), when())))),
                        urgent(p)));
    }
    private List<Step> whoIsThere(Player p, boolean tried) {
        List<Step> out = steps(me("Who is through that door?"), say(CLERK, "The city warder Bravek is in there."), me("Can I go in?"), say(CLERK, "He has asked not to be disturbed."));
        out.add(tried ? menu(SELECT, labels("This is urgent though!", "Ok, I'll leave him alone.", "Do you know when he will be available?"), urgent(p), leave(), when())
                : menu(SELECT, labels("Ok, I'll leave him alone.", "Do you know when he will be available?"), leave(), when()));
        return out;
    }
    private List<Step> urgent(Player p) {
        return steps(me("This is urgent though! Someone's been kidnapped and is being held in a plague house!"),
                say(CLERK, "I'll see what I can do I suppose. Mr Bravek, there's a man here who really needs to speak to you."),
                say(BRAVEK, "I suppose they can come in then. If they keep it short."),
                perform(() -> { if (q.at(p, DOOR_TRIED)) q.set(p, ANNOUNCED, 0); }));
    }
    private static List<Step> leave() { return steps(me("Ok, I'll leave him alone.")); }
    private static List<Step> when() { return steps(me("Do you know when he will be available?"), say(CLERK, "Oh I don't know, an hour or so maybe.")); }

    // ================================================================================================ Bravek
    private List<Step> bravekScript(Player p, NPC n) {
        final int b = BRAVEK;
        int s = q.stage(p);
        if (s == ANNOUNCED) return steps(say(b, "My head hurts! I'll speak to you another day..."),
                menu(SELECT, labels("This is really important though!", "Ok, goodbye."),
                        steps(me("This is really important though!"),
                                say(b, "I can't possibly speak to you with my head spinning like this... I went a bit heavy on the drink again last night. Curse my herbalist, she made the best hang over cures. Darn inconvenient of her catching the plague."),
                                menu(SELECT, labels("Ok, goodbye.", "You shouldn't drink so much then!", "Do you know what's in the cure?"),
                                        goodbye(),
                                        steps(me("You shouldn't drink so much then!"),
                                                say(b, "Well positions of responsibility are hard, I need something to take my mind off things... Especially with the problems this place has."),
                                                menu(SELECT, labels("Ok, goodbye.", "Do you know what's in the cure?", "I don't think drink is the solution."),
                                                        goodbye(), cure(p, n),
                                                        steps(me("I don't think drink is the solution."),
                                                                say(b, "Uurgh! My head still hurts too much to think straight. Oh for one of Trudi's hangover cures!")))),
                                        cure(p, n))),
                        goodbye()));
        if (s == NOTE) {
            List<Step> out = steps(say(b, "Uurgh! My head still hurts too much to think straight. Oh for one of Trudi's hangover cures!"));
            if (Native950QuestExchange.ordinaryHeld(p, HANGOVER_CURE, 1)) out.addAll(drinks(p, n));
            return out;
        }
        if ((s == CURED || s == WARRANT) && !Native950QuestExchange.owns(p, WARRANT_ITEM))
            return join(steps(say(b, "Thanks again for the hangover cure.")), favour(p, n));
        return steps(say(b, "Thanks again for the hangover cure."), me("Not a problem, happy to help out."),
                say(b, "I'm just having a little drop of whisky, then I'll feel really good."));
    }
    private static List<Step> goodbye() { return steps(me("Ok, goodbye.")); }
    /** "Do you know what's in the cure?": the scruffy note (stage 17 -> 18). */
    private List<Step> cure(Player p, NPC n) {
        return steps(me("Do you know what's in the cure?"),
                say(BRAVEK, "Hmmm let me think... Ouch! Thinking isn't clever. Ah here, she did scribble it down for me."),
                act(() -> {
                    boolean given = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(SCRUFFY_NOTE, 1)}, () -> q.word(p),
                            () -> Native950QuestReach.nearNpc(p, n) && q.at(p, ANNOUNCED), () -> q.set(p, NOTE, 0));
                    if (!given) { noRoom(p); return steps(END); }
                    return steps(item(SCRUFFY_NOTE, "Bravek hands you a tatty piece of paper."));
                }));
    }
    /** "Try this.": the hangover cure (stage 18 -> 19), then the favour. */
    private List<Step> drinks(Player p, NPC n) {
        return join(steps(me("Try this."),
                act(() -> {
                    boolean drunk = Native950QuestExchange.exchange(p, new Item[]{new Item(HANGOVER_CURE, 1)}, new Item[0], () -> q.word(p),
                            () -> Native950QuestReach.nearNpc(p, n) && q.at(p, NOTE), () -> q.set(p, CURED, 0));
                    if (!drunk) return steps(END);
                    n.setNextForceTalk(new ForceTalk("Grruurgh!"));
                    return null;
                }),
                item(HANGOVER_CURE, "You give Bravek the hangover cure. Bravek gulps down the foul-looking liquid."),
                say(BRAVEK, "Ooh that's much better! Thanks, that's the clearest my head has felt in a month.")), favour(p, n));
    }
    /** Transcript anchor "bravek-favour": the warrant for "They won't listen to me!". */
    private List<Step> favour(Player p, NPC n) {
        final int b = BRAVEK;
        return steps(say(b, "Ah now, what was it you wanted me to do for you?"),
                me("I need to rescue a kidnap victim called Elena. She's being held in a plague house, I need permission to enter."),
                say(b, "Well the mourners deal with that sort of thing..."),
                menu(SELECT, labels("Ok, I'll go speak to them.", "Is that all anyone says around here?", "They won't listen to me!"),
                        steps(me("Ok, I'll go speak to them.")),
                        steps(me("Is that all anyone says around here?"), say(b, "Well, they know best about plague issues."),
                                menu(SELECT, labels("Don't you want to take an interest in it at all?", "They won't listen to me!"),
                                        steps(me("Don't you want to take an interest in it at all?"),
                                                say(b, "Nope, I don't wish to take a deep interest in plagues. That stuff is too scary for me!"),
                                                menu(SELECT, labels("I see why people say you're a weak leader.", "Ok, I'll talk to the mourners.", "They won't listen to me!"),
                                                        steps(me("I see why people say you're a weak leader."),
                                                                say(b, "Bah, people always criticise their leaders but delegating is the only way to lead. I delegate all plague issues to the mourners."),
                                                                me("This whole city is a plague issue!")),
                                                        steps(me("Ok, I'll talk to the mourners.")),
                                                        wontListen(p, n))),
                                        wontListen(p, n))),
                        wontListen(p, n)));
    }
    private List<Step> wontListen(Player p, NPC n) {
        return steps(me("They won't listen to me! They say I'm not properly equipped to go in the house, though I do have a very effective gasmask."),
                say(BRAVEK, "Hmmm, well I guess they're not taking the issue of a kidnapping seriously enough. They do go a bit far sometimes. I've heard of Elena, she has helped us a lot... Ok, I'll give you this warrant to enter the house."),
                act(() -> {
                    int from = q.stage(p);
                    boolean given = (from == CURED || from == WARRANT) && Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(WARRANT_ITEM, 1)}, () -> q.word(p),
                            () -> Native950QuestReach.nearNpc(p, n) && q.at(p, from) && !Native950QuestExchange.owns(p, WARRANT_ITEM), () -> q.set(p, WARRANT, 0));
                    if (!given) { noRoom(p); return steps(END); }
                    return steps(item(WARRANT_ITEM, "Bravek hands you a warrant."));
                }));
    }

    // ================================================================================================ Elena
    private List<Step> elenaScript(Player p, NPC n) {
        final int e = ELENA_CELL;
        return steps(me("Hi, you're free to go! Your kidnappers don't seem to be about right now."),
                say(e, "Thank you, being kidnapped was so inconvenient. I was on my way back to East Ardougne with some samples, I want to see if I can diagnose a cure for this plague."),
                me("Well you can leave via the manhole near the gate."),
                say(e, "Go and see my father, I'll make sure he adequately rewards you. Now I'd better leave while I still can."),
                perform(() -> { if (q.at(p, UNLOCKED)) q.set(p, FREED, 0); })); // varbit 11265 = 1: the cell Elena (715) is no longer drawn
    }

    // ================================================================================================ items used on NPCs
    boolean acceptsItem(Player p, NPC n, int itemId) {
        if (p == null || n == null) return false;
        if (alrena(n)) return itemId == DWELLBERRIES;
        if (jethick(n)) return itemId == PICTURE;
        if (bravek(n)) return itemId == HANGOVER_CURE;
        if (doorMourner(n)) return itemId == WARRANT_ITEM;
        return false;
    }
    void useItem(Player p, NPC n, int itemId) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        List<Step> script = null;
        if (alrena(n) && q.at(p, STARTED)) script = giveBerries(p, guard);
        else if (jethick(n) && q.valid(p) && q.stage(p) >= CITY && q.stage(p) < COMPLETE) script = picture(p, n);
        else if (bravek(n) && q.at(p, NOTE)) script = drinks(p, n);
        else if (doorMourner(n) && q.at(p, WARRANT)) {
            // RS3 wiki Warrant: "using the warrant on the nearby mourner": the door is the one THIS mourner guards, and the
            // player may stand on any side of the mourner (the router's own reach), not only beside the door.
            WorldTile[] d = mournerDoor(n);
            script = warrant(p, d, n);
            guard = () -> Native950QuestReach.nearNpc(p, n) || nearDoor(p, d);
        }
        if (script == null) { p.sendMessage("Nothing interesting happens."); return; }
        final List<Step> chosen = script;
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> chosen, guard));
    }

    // ================================================================================================ doors
    static boolean nearDoor(Player p, WorldTile[] d) { return p.getPlane() == d[1].getPlane() && (p.withinDistance(d[1], 1) || p.withinDistance(d[2], 1)); }

    /** Every quest door: the inside is always left freely; the outside is entitled by stage (Native950QuestDoors: no shared swing). */
    void door(Player p, WorldObject o, WorldTile[] d) {
        if (p.matches(d[2])) { Native950QuestDoors.pass(p, o, d[1], d[2], null, null); return; }
        if (!p.matches(d[1])) return;
        int s = q.valid(p) ? q.stage(p) : 0;
        if (d == REHNISON) {
            if (s >= RETURNED) { Native950QuestDoors.pass(p, o, d[1], d[2], null, null); return; }
            doorTalk(p, d, s == BOOK && Native950QuestExchange.ordinaryHeld(p, BOOK_ITEM, 1) ? bookAtDoor(p, o, d) : steps(say(TED, "Go away. We don't want any.")));
            return;
        }
        if (d == BRAVEKS) {
            if (s >= ANNOUNCED) { Native950QuestDoors.pass(p, o, d[1], d[2], null, null); return; }
            doorTalk(p, d, steps(say(BRAVEK, "Go away, I'm busy! I'm... Umm... In a meeting!"), perform(() -> p.sendMessage("The door won't open."))));
            return;
        }
        if (d == CELL) {
            if (s >= UNLOCKED) { Native950QuestDoors.pass(p, o, d[1], d[2], null, null); return; }
            if (s == INSIDE && Native950QuestExchange.ordinaryHeld(p, SMALL_KEY, 1)) {
                q.set(p, UNLOCKED, 0);
                p.sendMessage("You unlock the door.");
                Native950QuestDoors.pass(p, o, d[1], d[2], null, null);
                return;
            }
            p.sendMessage("The door is locked.");
            if (s == INSIDE) doorTalk(p, d, steps(say(ELENA_CELL, "Hey get me out of here please!"), me("I would do but I don't have a key."),
                    say(ELENA_CELL, "I think there may be one around somewhere. I'm sure I heard them stashing it somewhere."),
                    menu(SELECT, labels("Have you caught the plague?", "Ok, I'll look for it."),
                            steps(me("Have you caught the plague?"), say(ELENA_CELL, "No, I have none of the symptoms."),
                                    me("Strange, I was told this house was plague infected."), say(ELENA_CELL, "I suppose that was a cover up by the kidnappers.")),
                            steps(me("Ok, I'll look for it.")))));
            return;
        }
        // the plague house (two doors)
        if (s >= INSIDE) { Native950QuestDoors.pass(p, o, d[1], d[2], null, null); return; }
        if (s == WARRANT && Native950QuestExchange.ordinaryHeld(p, WARRANT_ITEM, 1)) { doorTalk(p, d, warrant(p, d, null)); return; }
        p.sendMessage("The door won't open. You notice a black cross on the door.");
        if (s != MILLI_TOLD) { doorTalk(p, d, steps(say(MOURNER, "I'd stand away from there. That black cross means that house has been touched by the plague."))); return; }
        q.set(p, DOOR_TRIED, 0); // the first attempt after Milli's story: the mourners name the clearance
        List<Step> clearance = steps(me("How do I get clearance?"), say(MOURNER, "Well you'd need to apply to the head mourner, or I suppose Bravek the city warder."),
                say(MOURNER, "I wouldn't get your hopes up though."));
        doorTalk(p, d, steps(say(MOURNER, "I'd stand away from there. That black cross means that house has been touched by the plague."),
                menu(SELECT, labels("But I think a kidnap victim is in here.", "I fear not a mere plague.", "Thanks for the warning."),
                        steps(me("But I think a kidnap victim is in here."),
                                say(MOURNER, "Sounds unlikely, even kidnappers wouldn't go in there. Even if someone is in there, they're probably dead by now."),
                                menu(SELECT, labels("Good point.", "I want to check anyway."),
                                        steps(END),
                                        join(steps(me("I want to check anyway."), say(MOURNER, "You don't have clearance to go in there.")), clearance))),
                        join(steps(me("I fear not a mere plague."), say(MOURNER, "That's irrelevant. You don't have clearance to go in there.")), clearance),
                        steps(END))));
    }
    private void doorTalk(Player p, WorldTile[] d, List<Step> script) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> script, () -> nearDoor(p, d)));
    }

    /** Transcript "The Rehnison Family": the book at the door (stage 12 -> 13); the player walks in on the last page. */
    private List<Step> bookAtDoor(Player p, WorldObject o, WorldTile[] d) {
        return steps(say(TED, "Go away. We don't want any."),
                me("I'm a friend of Jethick's, I have come to return a book he borrowed."),
                say(TED, "Oh... Why didn't you say, come in then."),
                act(() -> Native950QuestExchange.exchange(p, new Item[]{new Item(BOOK_ITEM, 1)}, new Item[0], () -> q.word(p),
                        () -> p.matches(d[1]) && q.at(p, BOOK), () -> q.set(p, RETURNED, 0)) ? null : steps(END)),
                item(BOOK_ITEM, "You hand the book to Ted as you enter."),
                say(TED, "Thanks, I've been missing that."),
                act(() -> { if (p.matches(d[1]) && Native950QuestReach.current(o)) Native950QuestDoors.pass(p, o, d[1], d[2], null, null); return steps(END); }));
    }

    /**
     * Transcript "The Front Door": the warrant (stage 20 -> 21), the mourners argue, the player sneaks in through door
     * {@code d}. {@code mourner} is the mourner the warrant was shown to (null for the door's own Open): standing beside
     * either of them is enough, the same reach the conversation's guard keeps.
     */
    private List<Step> warrant(Player p, WorldTile[] d, NPC mourner) {
        return steps(say(MOURNER, "I'd stand away from there. That black cross means that house has been touched by the plague."),
                me("I have a warrant from Bravek to enter here."),
                say(MOURNER, "This is highly irregular. Please wait..."),
                act(() -> {
                    boolean near = nearDoor(p, d) || mourner != null && Native950QuestReach.nearNpc(p, mourner);
                    if (!q.at(p, WARRANT) || !near) return steps(END); // stale: the stage moved on, or the guard's reach is gone
                    if (!Native950QuestExchange.ordinaryHeld(p, WARRANT_ITEM, 1)) { p.sendMessage("You need the warrant in your backpack to show it."); return steps(END); }
                    NPC first = null, second = null;
                    for (NPC m : World.getNPCs()) {
                        if (!doorMourner(m) || m.hasFinished()) continue;
                        if (first == null || m.getDistance(d[1]) < first.getDistance(d[1])) { second = first; first = m; }
                        else if (second == null || m.getDistance(d[1]) < second.getDistance(d[1])) second = m;
                    }
                    if (first != null) first.setNextForceTalk(new ForceTalk("Hay... I got someone here with a warrant from Bravek, what should we do?"));
                    if (second != null) second.setNextForceTalk(new ForceTalk("Well you can't let them in..."));
                    q.set(p, INSIDE, 0);
                    p.sendMessage("You wait until the mourner's back is turned and sneak into the building.");
                    p.useStairs(-1, new WorldTile(d[2]), 0, 1);
                    return steps(END);
                }));
    }

    // ================================================================================================ items
    /** A scruffy note (RS3 wiki Transcript:A scruffy note), shown as written. */
    void readNote(Player p) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(box(
                "Got a bncket of nnilk<br>Tlen qrind sorne lhoculate<br>vnith a pestal and rnortar<br>ald the grourd dlocolate to tho milt<br>fnales add 5cme snape gras5")),
                () -> Native950QuestExchange.ordinaryHeld(p, SCRUFFY_NOTE, 1)));
    }
}
