package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QWaterfallQuest.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Waterfall Quest's conversations and narrated beats, in the order and wording of the RS3 wiki's Transcript:Waterfall
 * Quest (read 3 Oct 2026). Lines the transcript marks {@code {{RSFont}}} are game messages; {@code {{Tbox}}} lines are
 * message boxes; {@code {{RSChat}}} lines ("Ouch!") are the player's overhead chat. Every page re-checks its guard (reach to
 * the NPC, or the object the beat belongs to) and every action re-checks its own exact stage before anything moves.
 */
final class Native950QWaterfallQuestTalk {
    private final Native950QWaterfallQuest q;

    Native950QWaterfallQuestTalk(Native950QWaterfallQuest quest) { this.q = quest; }

    // ================================================================================================ NPCs
    void open(Player p, NPC n) {
        BooleanSupplier guard = hudon(n) ? () -> Native950QuestReach.ready(p) && hudonInRange(p, n) && Native950QuestNpcs.visible(p, n)
                : () -> Native950QuestReach.nearNpc(p, n);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> script(p, n), guard));
    }

    private List<Step> script(Player p, NPC n) {
        if (!q.valid(p)) return steps(say(n.getId(), "Your saved Waterfall Quest progress is not supported. It has been kept unchanged."));
        if (almera(n)) return almeraScript(p);
        if (hudon(n)) return hudonScript(p);
        if (golrie(n)) return golrieScript(p, n);
        return null;
    }

    // ---- Almera -----------------------------------------------------------------------------------------------------------
    private List<Step> almeraScript(Player p) {
        final int a = ALMERA;
        int s = q.stage(p);
        if (s == 0) return steps(me("Hello."), say(a, "Ah, hello there. Nice to see an outsider for a change, are you busy? I have a problem."),
                accept(p, KEY, "Waterfall Quest",
                        steps(me("How can I help?"),
                                say(a, "It's my son Hudon, he's always getting into trouble, the boy's convinced there's hidden treasure in the river and I'm worried about his safety, the poor lad can't even swim."),
                                me("I could go and take a look for you if you like?"),
                                say(a, "Would you? You are kind. You can use the small raft out back if you wish, do be careful, the current down stream is very strong.")),
                        steps(me("I'm afraid I'm in a rush."), say(a, "Oh okay, never mind."))));
        if (s == STARTED) return steps(say(a, "Hello brave adventurer, have you seen my boy yet?"), me("I'm afraid not, but I'm sure he hasn't gone far."),
                say(a, "I do hope so, you can't be too careful these days."));
        // Transcript: "after talking to Hudon" until the book is found; then "after obtaining the book" (the trivia: a player who
        // moved on without checking in hears the treasure-hunt lines straight away).
        if (s == MET_HUDON && !Native950QuestExchange.owns(p, BOOK)) return steps(me("Hello again."), say(a, "Well hello, you're still around then."),
                me("I saw Hudon by the river but he refused to come back with me."),
                say(a, "Yes he told me, the foolish lad came in drenched to the bone, he had fallen into the waterfall, lucky he wasn't killed! Now he can spend the rest of the summer in his room."),
                me("Any ideas on what I could do while I'm here?"), say(a, "Why don't you visit the tourist centre south of the waterfall?"));
        if (s <= READ_BOOK) return steps(me("Hello Almera."), say(a, "Hello adventurer, how's your treasure hunt going?"), me("Oh, I'm just sight seeing."),
                say(a, "No adventurer stays here this long just to sight see. But your business is yours alone, if you need to use the raft go ahead. But please try not crash it this time!"),
                me("Thanks Almera."));
        return steps(me("Hello again Almera."), say(a, "Well hello again brave adventurer, are you enjoying the tranquil scenery of these parts?"),
                me("Yes, very relaxing."),
                say(a, "Well I'm glad to hear it. The authorities wanted to dig up this whole area for a mine, but the few locals who lived here wouldn't budge and they gave up."),
                me("Good for you."), say(a, "Good for all of us!"));
    }

    // ---- Hudon ------------------------------------------------------------------------------------------------------------
    private List<Step> hudonScript(Player p) {
        final int h = HUDON;
        // Transcript "Trying to talk to Hudon before boarding the raft".
        if (!onMound(p)) return steps(box("Hudon can't hear you because of the noise of the waterfall. Perhaps the acoustics would be better from that island?"));
        int s = q.stage(p);
        if (s == STARTED) return steps(me("Hello son, are you okay? You need help?"), say(h, "It looks like you need the help."),
                me("Your mum sent me to find you."), say(h, "Don't play nice with me, I know you're looking for the treasure too."),
                me("Where is this treasure you talk of?"),
                say(h, "Just because I'm small doesn't mean I'm dumb! If I told you, you would take it all for yourself."),
                me("Maybe I could help."), say(h, "I'm fine alone."),
                perform(() -> { if (q.at(p, STARTED)) q.set(p, MET_HUDON, 0); }));
        if (s >= COMPLETE) return steps(me("Hello again."), say(h, "You stole my treasure. I saw you!"), me("I'll make sure it goes to a good cause."), say(h, "Hmmmm!"));
        return steps(me("Hello again."), say(h, "Not you still, why don't you give up?"), me("And miss all the fun!"),
                say(h, "You do understand that anything you find you have to share with me."), me("Why's that?"),
                say(h, "Because I told you about the treasure."), me("Well, I wouldn't count on it."), say(h, "That's not fair."), me("Neither is life, kid."));
    }

    // ---- Golrie -----------------------------------------------------------------------------------------------------------
    private List<Step> golrieScript(Player p, NPC n) {
        final int g = GOLRIE;
        boolean pebbleDue = q.at(p, READ_BOOK) || q.stage(p) >= PEBBLE && !Native950QuestExchange.owns(p, PEBBLE_ITEM);
        List<Step> opening = steps(me("Hello, is your name Golrie?"),
                say(g, "That's me. I've been stuck in here for weeks, those goblins are trying to steal my family's heirlooms. My granddad gave me all sorts of old junk."),
                me("Do you mind if I have a look?"), say(g, "No, of course not."), perform(() -> p.sendMessage("You look amongst the junk on the floor.")));
        if (q.stage(p) < READ_BOOK || !pebbleDue)
            return join(opening, steps(perform(() -> p.sendMessage("You find nothing of interest.")),
                    say(g, "Thanks a lot for the key traveller. I think I'll wait in here until those goblins get bored and leave."), me("OK... Take care Golrie.")));
        return join(opening, steps(perform(() -> p.sendMessage("Mixed with the junk on the floor you find Glarial's pebble.")),
                me("Could I take this old pebble?"), say(g, "Oh that, yes have it, it's just some old elven junk I believe."),
                act(() -> q.takePebble(p, n) ? steps(say(g, "Thanks a lot for the key traveller. I think I'll wait in here until those goblins get bored and leave."),
                        me("OK... Take care Golrie.")) : steps(END))));
    }

    /**
     * Transcript "Attempting to open the gate": locked, then a word with Golrie through it (with or without the key). After
     * the pebble: "Golrie has locked himself in." From inside the cell the gate simply lets the player out.
     */
    void cellGate(Player p, WorldObject gate) {
        if (p.matches(CELL[2])) { p.sendMessage("You open the gate and walk through."); Native950QuestDoors.pass(p, gate, CELL[1], CELL[2], null, null); return; }
        if (!p.matches(CELL[1])) return;
        boolean key = p.getInventory().containsItem(GNOME_KEY, 1);
        if (q.valid(p) && q.stage(p) >= PEBBLE && !key) { p.sendMessage("Golrie has locked himself in."); return; }
        p.sendMessage("The gate is locked.");
        final int g = GOLRIE;
        List<Step> talk = steps(me("Hello, are you ok?"),
                say(g, "It's just those blasted hobgoblins. I locked myself in here for protection. But I've left the key somewhere and now I'm stuck."));
        List<Step> end = key ? steps(me("I found a key."), say(g, "Well don't wait all day, give it a try!"), me("OK..."))
                : steps(me("OK... I'll have a look for a key."));
        BooleanSupplier guard = () -> Native950QuestReach.ready(p) && p.matches(CELL[1]);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> join(talk, end), guard));
    }

    // ================================================================================================ the book and the tombstone
    /** Transcript:Book on baxtorian, narrated page by page (the book interface is not verified on this client). */
    static final String[] BOOK_PAGES = {
            "<col=000080>The missing relics</col><br>Many artefacts of elven history were lost after the fourth age, following the departure of the elven colonies from these lands.",
            "The greatest loss to our collections of elf history were the hidden treasures of Baxtorian, specifically the rumoured Chalice of Eternity.",
            "Some believe these treasures are still unclaimed, but it is more commonly believed that dwarf miners recovered the treasure early in the 5th Age.",
            "Another great loss was Glarial's pebble, a key which allowed her family to visit her tomb.",
            "The pebble was taken by a gnome many years ago. It is hoped that descendants of that gnome may still have the pebble hidden in their cave under the Tree Gnome Village.",
            "Unfortunately the maze around that village makes it difficult to contact the gnomes to investigate this matter.",
            "<col=000080>The fall of Baxtorian</col><br>The love between Baxtorian and Glarial was said to have lasted over a century. They lived a peaceful life learning and teaching the laws of nature.",
            "When their homeland in the far west was plunged into chaos by dark forces, Baxtorian left on a dangerous campaign that lasted for five years.",
            "He survived to return to this land, but found his people slaughtered and his wife taken by the enemy.",
            "After years of searching for his love he finally gave up and returned to the home he made for Glarial under the Baxtorian Waterfall. Once he entered he never returned.",
            "Only he and Glarial had the power to enter the waterfall. Since Baxtorian entered, no-one else can follow him in, it's as if the powers of nature still work to protect his peace.",
            "<col=000080>The power of nature</col><br>Glarial and Baxtorian were masters of nature trees and flowers would grow, hills form and rivers flood on their command.",
            "Baxtorian in particular had perfected rune lore. It was said he could use the stones to control water, earth and air.",
            "<col=000080>Ode to Eternity</col><br>(A short piece written by Baxtorian himself.)",
            "What care I for this mortal coil,<br>where treasures are yet so frail,<br>for it is you that is my life blood,<br>the wine to my holy grail",
            "and if I see the judgement day,<br>when the gods fill the air with dust,<br>I'll happily choke on your memory,<br>as my kingdom turns to rust."};

    void readBook(Player p) {
        List<Step> pages = steps();
        for (String page : BOOK_PAGES) pages.add(box(page));
        pages.add(perform(() -> q.bookRead(p)));
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> pages,
                () -> Native950QuestReach.ready(p) && p.getInventory().containsItem(BOOK, 1)));
    }

    /** Transcript:Glarial's tombstone. */
    void readTombstone(Player p, WorldObject stone) {
        BooleanSupplier guard = () -> Native950QuestReach.beside(p, stone);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                box("The grave is covered in elven script.<br>Some of the writing is in common tongue. It reads:"),
                box("Here lies Glarial, wife of Baxtorian,<br>true friend of nature in life and death.<br>May she now rest knowing<br>only visitors with peaceful intent can enter.")),
                guard));
    }

    /** Transcript "Using Glarial's pebble on her tombstone" (combat equipment, a familiar, or the way down). */
    void pebbleOnTombstone(Player p, Native950QWaterfallQuest quest) {
        p.sendMessage("You place the pebble in the gravestone's small indent.");
        if (carriesRestricted(p)) { p.sendMessage("It fits perfectly, but nothing happens."); return; }
        if (hasFamiliar(p)) { p.sendMessage("Your familiar becomes agitated, as if it's afraid of this tomb. You'll have to dismiss it before you enter."); return; }
        p.sendMessage("You hear a loud creak.");
        p.sendMessage("The stone slab slides back revealing a ladder down.");
        p.sendMessage("You climb down to an underground passage.");
        quest.tombEntered(p);
        p.useStairs(-1, TOMB_LANDING, 1, 2);
    }

    // ================================================================================================ the falls
    /** Transcript "Boarding the raft": four game messages, then the crash on the land mound. */
    void boardRaft(Player p) {
        p.sendMessage("You board the small raft.");
        p.sendMessage("and push off down stream.");
        p.sendMessage("The raft is pulled down stream by strong currents.");
        p.sendMessage("You crash into a small land mound.");
        p.useStairs(-1, MOUND, 1, 2);
    }

    /** Transcript "Trying to swim in the river or to the rock": "Aargh!", then the box, then the bank downstream. */
    void washedDownstream(Player p) {
        BooleanSupplier guard = () -> Native950QuestReach.ready(p);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(me("Aargh!"),
                box("The current was too strong, and you were washed downstream."), perform(() -> washUp(p))), guard));
    }

    /** Transcript "Attempting to climb down the tree without using rope". */
    void slipFromTree(Player p) {
        p.sendMessage("You slip and tumble over the water fall.");
        ouch(p);
        p.sendMessage("You are washed up by the river side.");
        washUp(p);
    }

    /** Transcript "Climbing down to the dungeon entrance": the rope tied to the dead tree lowers the player onto the ledge. */
    void ropeOnTree(Player p) {
        p.sendMessage("You tie the rope to the tree");
        p.sendMessage("and let your self down on to the ledge.");
        p.useStairs(-1, LEDGE, 1, 2);
    }

    /** Transcript "Getting in the barrel". */
    void barrel(Player p) {
        p.sendMessage("You climb in the barrel and start rocking.");
        p.sendMessage("The barrel falls off the ledge.");
        washUp(p);
    }

    /** Transcript "Entering the dungeon with Glarial's amulet" / "Attempting to enter the dungeon without Glarial's amulet". */
    void enterWaterfall(Player p, Native950QWaterfallQuest quest) {
        p.sendMessage("You peer through the door into a corridor.");
        if (hasAmulet(p)) {
            p.sendMessage("You walk through the door.");
            quest.dungeonEntered(p);
            p.useStairs(-1, DUNGEON_ENTRY, 1, 2);
            return;
        }
        p.sendMessage("Suddenly the corridor floods...");
        p.sendMessage("flushing you back into the river.");
        p.sendMessage("You tumble over the waterfall...");
        ouch(p);
        p.sendMessage("and are washed up by the riverside.");
        washUp(p);
    }

    // ================================================================================================ the chamber
    /** Transcript "Using Glarial's amulet on the Statue of Glarial before placing all the runes". */
    void statueFlood(Player p) {
        p.sendMessage("You place the amulet around the neck of the statue.");
        p.sendMessage("You hear the gushing of water...");
        p.sendMessage("Water floods into the cavern!");
        p.sendMessage("You are washed downstream but feel lucky to be alive.");
        p.sendMessage("You still have Glarial's amulet clutched in your hand.");
        washUp(p);
    }

    /** Transcript "Attempting to take the treasure from the chalice without having poured Glarial's ashes into it". */
    void chaliceFlood(Player p) {
        p.sendMessage("You hear the gushing of water.");
        p.sendMessage("Water floods into the cavern.");
        p.sendMessage("You are washed downstream, but feel lucky to be alive.");
        washUp(p);
    }

}
