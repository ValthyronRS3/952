package com.rs.game.player.client;

import com.rs.game.ForceTalk;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950PlayerMasks;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.rs.game.player.client.Native950QPlagueCity.*;

/**
 * Plague City start to finish through {@link Native950QuestAcceptanceKit}: every Quick-guide step as an encrypted client
 * input in wiki order (Edmond, Alrena and the dwellberries, the picture, four buckets on the mud patch, the dig, the grill,
 * the rope and the pull, the gas mask and the pipe, Jethick and the book, the Rehnisons and Milli, the plague-house door,
 * the clerk, Bravek's hangover cure and warrant, the barrel key, Elena's cell, the manhole back to Edmond), the cache
 * varbits on varp 2387 on the wire after each, a relog after every stage, stale/replayed/walked-away inputs, vetoes, a
 * full backpack at the reward, the completion pipeline, post-quest lines, the magic scroll and malformed rows.
 *
 * <p>The Quick guide's traversals are walked for real (opcode 88 walks, then the encrypted ladder/stairs/door/manhole
 * option from the tile the walk reached): the Rehnisons' ladder up to Milli, the Civic Office door, staircase and
 * Bravek's door, the spooky stairs down and up, the cell door, the plague-house exit, the manhole and the sewer walk
 * to Edmond. {@link #settle} waits out {@code Player.lock(ticks)}, which is wall-clock (Player.java:4604) while the
 * fixture's ticks run faster.
 *
 * <p>Overheads: NPC forced chat is read from the NPC_INFO frames the client received ({@link #npcSaid}); the player's
 * own beats are read from the 950 PLAYER_INFO mask block the encoder builds for that tick ({@link #pullBeats}), because
 * the fixture's {@code run} resets the player's masks after the quest tick without encoding a PLAYER_INFO frame.
 *
 * <p>Conversations go through {@link #talk}/{@link #after} instead of the kit's {@code talk}/{@code dialogue}: the kit's
 * loop stops at a chatbox item box (1189) and its {@code cont()} expects component 15 there, while the item box answers on
 * 1189:20 (QUEST-PRESENTATION). The helpers answer 1189 with the kit's {@code respond(1189, 20, -1)} (a decoded opcode-101
 * answer) and record the box text from its IF_SETTEXT 1189:3, which the kit's transcript does not capture.
 */
public final class Native950QPlagueCityAcceptance {
    static final String REWARD_LINES = "1 Quest Point<br>2,425 Mining XP<br>Ardougne Teleport spell<br>Access to West Ardougne<br>Gas mask";
    static final String NO_MASK = "You need to wear a gas mask to enter West Ardougne.";
    static final Charset CP1252 = Charset.forName("windows-1252");
    /** Item-box pages (1189:3 text) answered since the last {@link #after}. */
    static final List<String> BOXES = new ArrayList<>();

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Plague City", KEY, new WorldTile(2567, 3336, 0), k -> {
            Native950QPlagueCity m = (Native950QPlagueCity) Native950QuestRegistry.implementation(KEY);
            k.check(m != null, "Plague City is the registered module for key 83");

            // ---- A/B: my five rows placed once; the city table's NPCs used, not duplicated --------------------------------
            k.populate(r -> Native950QuestSpawns.ensure(m, r), 5, JETHICK_TILE, TED_TILE, MARTHA_TILE, SEWER_EDMOND_TILE, ELENA_CELL_TILE);
            k.liveWorld(EDMOND_TILE, JETHICK_TILE, TED_TILE, SEWER_EDMOND_TILE, ELENA_CELL_TILE, ELENA_PLAGUES_END_A, ELENA_PLAGUES_END_B, BARREL_TILE);
            k.expectPlacedOnce(ALRENA, ALRENA_TILE).expectPlacedOnce(CLERK, CLERK_TILE).expectPlacedOnce(MILLI, MILLI_TILE).expectPlacedOnce(BILLY, new WorldTile(2530, 3331, 0))
                    .expectPlacedOnce(JETHICK, JETHICK_TILE).expectPlacedOnce(TED, TED_TILE).expectPlacedOnce(MARTHA, MARTHA_TILE)
                    .expectPlacedOnce(EDMOND, SEWER_EDMOND_TILE).expectPlacedOnce(ELENA_CELL, ELENA_CELL_TILE).expectPlacedOnce(ELENA_HOME, ELENA_HOME_TILE);
            NPC edmond = only(k, EDMOND, EDMOND_TILE), twin = only(k, EDMOND, EDMOND_DUPLICATE), below = only(k, EDMOND, SEWER_EDMOND_TILE),
                    alrena = only(k, ALRENA, ALRENA_TILE), jethick = only(k, JETHICK, JETHICK_TILE), ted = only(k, TED, TED_TILE), martha = only(k, MARTHA, MARTHA_TILE),
                    milli = only(k, MILLI, MILLI_TILE), billy = only(k, BILLY, new WorldTile(2530, 3331, 0)), clerk = only(k, CLERK, CLERK_TILE),
                    bravek = only(k, BRAVEK, BRAVEK_TILE), bravekTwin = only(k, BRAVEK, BRAVEK_DUPLICATE), elena = only(k, ELENA_CELL, ELENA_CELL_TILE),
                    elenaHome = only(k, ELENA_HOME, ELENA_HOME_TILE), ambientTed = only(k, AMBIENT_TED, TED_TILE), ambientJethick = only(k, AMBIENT_JETHICK, JETHICK_TILE),
                    elenaEndA = only(k, ELENA_HOME, ELENA_PLAGUES_END_A), elenaEndB = only(k, ELENA_HOME, ELENA_PLAGUES_END_B),
                    mournerSouth = only(k, MOURNER, new WorldTile(2523, 3292, 0)), mournerCivic = only(k, MOURNER, new WorldTile(2550, 3319, 0)),
                    westMourner = only(k, MOURNER, new WorldTile(2534, 3273, 0)), eastMourner = only(k, MOURNER, new WorldTile(2539, 3273, 0)),
                    thirdMourner = only(k, MOURNER, new WorldTile(2530, 3274, 0)), farMourner = only(k, MOURNER, new WorldTile(2526, 3279, 0));
            List<NPC> surfaceElena = k.npcs(ELENA_CELL, ELENA_SURFACE_PIN, 0);
            k.check(surfaceElena.size() == 1, "the city table's mis-mapped Elena stands on the surface stairs pin, got " + surfaceElena.size());
            WorldObject patchNorth = k.object(MUD_PATCH, MUD_PATCH_NORTH.getX(), MUD_PATCH_NORTH.getY(), 0), patch = k.object(PATCH_MULTI, PATCH_TILE.getX(), PATCH_TILE.getY(), 0),
                    wardrobe = k.object(WARDROBE, WARDROBE_TILE.getX(), WARDROBE_TILE.getY(), 0), grill = k.object(GRILL_MULTI, GRILL_TILE.getX(), GRILL_TILE.getY(), 0),
                    pipe = k.object(PIPE, PIPE_TILE.getX(), PIPE_TILE.getY(), 0), mudPile = k.object(MUD_PILE, MUD_PILE_TILE.getX(), MUD_PILE_TILE.getY(), 0),
                    rehnisonDoor = k.object(REHNISON_DOOR, 2531, 3328, 0), bravekDoor = k.object(BRAVEK_DOOR, 2533, 3315, 1), plagueDoor = k.object(PLAGUE_DOOR, 2533, 3273, 0),
                    barrel = k.object(BARREL, BARREL_TILE.getX(), BARREL_TILE.getY(), 0), stairsDown = k.object(SPOOKY_STAIRS_DOWN, 2536, 3268, 0),
                    stairsUp = k.object(SPOOKY_STAIRS_UP, 2536, 9672, 0), cellDoor = k.object(CELL_DOOR, 2539, 9672, 0),
                    manhole = k.object(MANHOLE, MANHOLE_SQUARE.getX(), MANHOLE_SQUARE.getY(), 0), ropeC = k.object(ROPE_C, 2514, 9741, 0),
                    ladder = k.object(REHNISON_LADDER, 2527, 3333, 0), ladderDown = k.object(REHNISON_LADDER_DOWN, 2527, 3333, 1),
                    civicDoor = k.object(CIVIC_DOOR, 2526, 3310, 0), civicStairs = k.object(CIVIC_STAIRS, 2528, 3316, 0);
            int qp = k.questPoints();

            // ---- C: nothing before the start; the stand-ins and stage-gated NPCs are not drawn --------------------------
            k.at(2567, 3335, 0).expectVisible(edmond, true).expectVisible(twin, false);
            k.at(2517, 9759, 0).expectVisible(below, false);
            k.at(2531, 3332, 0).expectVisible(ted, true).expectVisible(ambientTed, false);
            k.at(2540, 3306, 0).expectVisible(jethick, true).expectVisible(ambientJethick, false);
            k.at(2537, 3315, 1).expectVisible(bravek, true).expectVisible(bravekTwin, false);
            k.at(2540, 9672, 0).expectVisible(elena, true);
            for (NPC n : surfaceElena) k.at(2535, 3271, 0).expectVisible(n, false);
            k.at(2591, 3336, 0).expectVisible(elenaHome, false);
            // Plague's End's Elenas (multi-NPCs 19596/19603, varbit 23201 = 0): not drawn, while a mourner beside each is.
            expectPlaguesEndElenasHidden(k, elenaEndA, elenaEndB, mournerSouth, mournerCivic);
            // Ownership: a stage-0 player's clicks on the quest's stage-gated NPCs are not the quest's (only Edmond starts it).
            k.check(m.handlesNpc(k.p(), edmond, 1), "stage 0: the garden Edmond's Talk-to is the quest's");
            expectUnclaimed(k, m, "stage 0", alrena, clerk, bravek, jethick, ted, martha, milli, below, elena);
            k.expectForm(patch, PATCH_FORM).expectForm(grill, GRILL);
            k.give(BUCKET_OF_WATER, 1).mark().use(BUCKET_OF_WATER, patchNorth).expectMessage("You see no reason to do that at the moment.").expectItem(BUCKET_OF_WATER, 1).expectStage(0).take(BUCKET_OF_WATER);
            k.give(ROPE_ITEM, 1).use(ROPE_ITEM, patchNorth).expectMessage("Nothing interesting happens.").expectItem(ROPE_ITEM, 1).expectStage(0).take(ROPE_ITEM);
            openFrom(k, rehnisonDoor, REHNISON[1], new WorldTile(2531, 3327, 0));
            after(k.expectLine("Go away. We don't want any.")).expectStage(0).check(k.p().matches(REHNISON[1]), "the Rehnisons' door stays shut");
            openFrom(k, plagueDoor, PLAGUE_WEST[1], new WorldTile(2533, 3274, 0));
            after(k.expectMessage("The door won't open. You notice a black cross on the door.").expectLine("I'd stand away from there.")).expectStage(0);
            k.mark().open(edmond);
            after(k, "Well, good luck finding her.").expectTranscript("me: Hello old man.", "npc: Sorry, I can't stop to talk...", "me: Why, what's wrong?",
                    "menu: Select an option | What's happened to her? | Well, good luck finding her.", "me: Well, good luck finding her.").expectNoDialogue().expectStage(0).expectNoReward();

            // ---- D: the requirement gate, a walked-away answer, Not Right Now, then Accept -----------------------------------
            Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY); q.skills.add(new int[]{Skills.COOKING, 99});
            try { talk(k, edmond, "What's happened to her?", "Accept Quest").expectRequirementRefusal(); } finally { q.skills.clear(); }
            talk(k, edmond, "What's happened to her?").expectMenu("Accept Quest", "Not Right Now").walkAway().rawChoose(1).expectRejected().expectStage(0);
            talk(k, edmond, "What's happened to her?", "Not Right Now").expectLine("Well if you hear anything about Elena please tell me.").expectStage(0);
            k.expectFails("stage 1 before Accept", () -> k.expectStage(STARTED));
            talk(k, edmond, "What's happened to her?").choose("Accept Quest").expectStage(STARTED).expectStatus(1).expectVar(QUEST_VARP, STARTED);
            after(k.replay().expectRejected().expectStage(STARTED)).expectLine("The foresters keep a close eye on it, but there is a back way in.");
            k.relog();

            // ---- 1. the dwellberries: Edmond, then Alrena makes the gas mask -----------------------------------------------
            talk(k, edmond).expectLine("Sorry, I'm afraid not.").expectStage(STARTED);
            talk(k, alrena).expectLine("I'll try to get some.").expectStage(STARTED);
            talk(k.give(DWELLBERRIES, 1), edmond).expectLine("Take them to my wife Alrena, she's inside.");
            k.open(alrena); k.cont();                                                          // G: walk off before the hand-over page
            k.walkAway().expectNoDialogue().replay().expectRejected().expectStage(STARTED).expectItem(GAS_MASK, 0).expectItem(DWELLBERRIES, 1);
            k.vetoDeletes(() -> talk(k, alrena));
            k.expectStage(STARTED).expectItem(DWELLBERRIES, 1).expectItem(GAS_MASK, 0);
            talk(k, alrena).expectTranscript("me: Yes I've got some here.", "Alrena crushes the berries into a smooth paste.", "npc: There we go, all done.",
                    "npc: I'll make a spare mask.");
            expectBoxes(k, "You give the dwellberries to Alrena.", "Alrena gives you the mask.");
            k.expectStage(MASK).expectItem(DWELLBERRIES, 0).expectItem(GAS_MASK, 1).expectVar(QUEST_VARP, MASK);
            talk(k, alrena).expectLine("you should hear his idea.").expectItem(GAS_MASK, 1).expectStage(MASK);
            k.relog();

            // ---- 2. the picture of Elena from the table ----------------------------------------------------------------------
            k.at(2575, 3334, 0).pickup(PICTURE).expectItem(PICTURE, 1);

            // ---- 3. Edmond's plan; four buckets on the mud patch -------------------------------------------------------------
            talk(k, edmond).expectLine("You'll need to pour on several buckets of water to soften it up.").expectStage(SOFTEN);
            talk(k, alrena).expectLine("how's that tunnel coming along?");
            after(k.give(SPADE, 1).object(patchNorth, "Dig")).expectStage(SOFTEN);
            expectBoxes(k, "You dig the soil...<br>The ground is rather hard.");
            after(k.at(2566, 3333, 0).item(SPADE, "Dig")).expectStage(SOFTEN);                  // the spade's own Dig on the patch
            expectBoxes(k, "You dig the soil...<br>The ground is rather hard.");
            k.objectAs(patch, 1, DUG_HOLE).expectRejected().expectStage(SOFTEN);            // G: a hole this client does not draw
            k.give(BUCKET_OF_WATER, 4);
            for (int poured = 1; poured <= 4; poured++) {
                k.use(BUCKET_OF_WATER, patchNorth).expectMessage("You pour water onto the soil.")
                        .expectMessage(poured < 4 ? "The soil softens slightly." : "The soil is now soft enough to dig into.")
                        .expectStage(SOFTEN + poured).expectItem(BUCKET_OF_WATER, 4 - poured).expectItem(BUCKET, poured);
                if (poured == 2) { k.expectFails("stage 7 after two buckets", () -> k.expectStage(SOFT)); k.relog(); }
            }
            k.give(BUCKET_OF_WATER, 1).use(BUCKET_OF_WATER, patchNorth).expectMessage("You see no reason to do that at the moment.").expectItem(BUCKET_OF_WATER, 1).expectStage(SOFT);
            k.take(BUCKET_OF_WATER).take(BUCKET);
            talk(k, edmond).expectLine("it should be soft enough to dig through now.");
            k.relog();

            // ---- the spare mask in the wardrobe (Alrena: "I'll hide it in the wardrobe") -------------------------------------
            talk(k.take(GAS_MASK), alrena).expectLine("it's hidden in the wardrobe.");
            k.use(SPADE, wardrobe).expectMessage("Nothing interesting happens.").expectItem(SPADE, 1).expectItem(GAS_MASK, 0);   // any other item (pitfall 8)
            k.object(wardrobe, "Open");
            WorldObject open = k.object(WARDROBE_OPEN, WARDROBE_TILE.getX(), WARDROBE_TILE.getY(), 0);
            k.use(SPADE, open).expectMessage("Nothing interesting happens.").expectItem(SPADE, 1).expectItem(GAS_MASK, 0);        // an item is not a search
            k.object(open, "Search").expectMessage("You find a gas mask.").expectItem(GAS_MASK, 1);
            k.object(open, "Search").expectMessage("Nothing interesting happens.").expectItem(GAS_MASK, 1);

            // ---- 4. dig through the soft soil: the player and Edmond land in the sewer ----------------------------------------
            k.expectFails("stage 8 before the dig", () -> k.expectStage(SEWER));
            after(k.object(patchNorth, "Dig")).expectStage(SEWER).expectMessage("...you land in the sewer.").expectMessage("Edmond follows you down the hole.")
                    .expectLine("I think it's the pipe to the south that comes up in West Ardougne.").expectLine("Alright, thanks I will.")
                    .expectVarbit(VARBIT_EDMOND_BELOW, 1).expectVarbit(VARBIT_HOLE_DUG, 1).expectVarbit(VARBIT_GRILL, 0).expectForm(patch, DUG_HOLE);
            expectBoxes(k, "You dig deep into the soft soil... Suddenly it crumbles away!");
            k.expectMessage("You have unlocked the music track: The Cellar Dwellers.");
            k.tick(2).check(inSewer(k.p()), "the player is in the sewer, at " + k.p());
            k.at(2517, 9759, 0).expectVisible(below, true).at(2567, 3335, 0).expectVisible(edmond, false);
            Native950QuestTestFixture stranger = k.viewer("pcstranger", 2567, 3336, 0);           // a stage-0 player: the garden Edmond, not the sewer one
            k.expectNpcVisible(stranger, edmond, true);
            stranger.move(2517, 9758, 0); k.expectNpcVisible(stranger, below, false);
            k.relog().expectVarbit(VARBIT_EDMOND_BELOW, 1).expectVarbit(VARBIT_HOLE_DUG, 1);
            k.object(patch, "Climb-down").tick(2).check(inSewer(k.p()), "the dug hole leads back into the sewer, at " + k.p());
            k.object(mudPile, "Climb").tick(2).check(inGarden(k.p()), "the mud pile leads up to the garden, at " + k.p());
            settle(k.object(patch, "Climb-down")).check(k.p().matches(LANDING), "down the hole again, at " + k.p());

            // ---- 5. the grill: too secure alone; the rope; Edmond helps pull it off ------------------------------------------
            k.walkTo(GRILL_TILE.getX(), GRILL_TILE.getY());                                    // a real walk from the landing to the grill
            k.object(grill, "Open").expectMessage("The grill is too secure. You can't pull it off alone.").expectStage(SEWER, GRILL_TRIED);
            k.object(pipe, "Climb-up").expectMessage("There is a grill blocking your way.").expectStage(SEWER, GRILL_TRIED);
            // the quest's own scenery answers any other item (pitfall 8)
            k.give(BUCKET, 1).use(BUCKET, pipe).expectMessage("Nothing interesting happens.").expectItem(BUCKET, 1).take(BUCKET);
            k.use(SPADE, grill).expectMessage("Nothing interesting happens.").expectItem(SPADE, 1).expectStage(SEWER, GRILL_TRIED);
            k.give(ROPE_ITEM, 1).use(ROPE_ITEM, mudPile).expectMessage("Nothing interesting happens.").expectItem(ROPE_ITEM, 1).expectStage(SEWER, GRILL_TRIED);
            talkFrom(k, below, 2517, 9756).expectLine("If you get some rope you could tie to the grill");
            after(k.use(ROPE_ITEM, grill));
            expectBoxes(k, "You tie the end of the rope to the sewer pipe's grill.");
            k.expectStage(ROPE).expectItem(ROPE_ITEM, 0).expectVarbit(VARBIT_GRILL, 1).expectForm(ropeC, 11413);
            k.relog().expectVarbit(VARBIT_GRILL, 1);
            int pullFrom = k.f.frames.size();
            talk(k, below).expectLine("Alright, let's get to it...").expectNoDialogue().check(Native950QuestScene.active(k.p()), "the pull holds the player in a scene");
            k.expectFails("stage 10 before the pull", () -> k.expectStage(GRILL_OFF));
            List<String> beats = pullBeats(k, 8);
            k.check(beats.equals(Arrays.asList("1...", "2...", "3...", "Pull!")), "the player's overhead beats 1... 2... 3... Pull! (PLAYER_INFO mask block), got " + beats);
            k.check(npcSaid(k, pullFrom, "Whew!"), "Edmond's overhead 'Whew!' reached the client in NPC_INFO");
            k.tick(1).expectStage(GRILL_OFF).expectVarbit(VARBIT_GRILL, 2).expectForm(grill, -1).check(!Native950QuestScene.active(k.p()), "the scene ended");
            after(k.expectLine("Once you're in the city look for my old friend, Jethick.")).expectLine("Thanks, I will.");
            k.relog().expectVarbit(VARBIT_GRILL, 2);
            k.objectAs(grill, 1, GRILL).expectRejected().expectStage(GRILL_OFF);         // G: the grill this client no longer draws

            // ---- 6. the gas mask, then the pipe into West Ardougne -----------------------------------------------------------
            after(k.object(pipe, "Climb-up").expectLine("I can't let you enter the city without your gasmask on.")).check(inSewer(k.p()), "no mask, no city").expectStage(GRILL_OFF);
            k.item(GAS_MASK, "Wear").expectWorn(GAS_MASK);
            k.object(pipe, "Climb-up").expectMessage("You climb up through the sewer pipe.").expectStage(CITY).tick(2)
                    .check(k.p().matches(CITY_SQUARE), "the pipe comes up in the city square, at " + k.p());
            k.expectVisible(mournerSouth, true).expectVisible(elenaEndA, false);            // a stage-11 player in the square: no free Elena
            k.relog();

            // ---- 7. Jethick and the book ----------------------------------------------------------------------------------------
            talk(k.take(PICTURE), jethick, "Hi, I'm looking for a woman from East Ardougne.").expectLine("Um... brown hair... in her twenties...").expectStage(CITY);
            talk(k, jethick, "So who's in charge here?").expectLine("The city warder Bravek is in charge at the moment");
            after(k.give(PICTURE, 1).fill(0).use(PICTURE, jethick), "Yes, I'll return it for you.").expectMessage("You don't have enough space in your backpack.")
                    .expectStage(CITY).expectItem(BOOK_ITEM, 0);
            expectBoxes(k, "You show Jethick the picture.");
            after(k.unfill().use(PICTURE, jethick), "Yes, I'll return it for you.").expectStage(BOOK).expectItem(BOOK_ITEM, 1);
            expectBoxes(k, "You show Jethick the picture.", "Jethick gives you a book.");
            talk(k, jethick, "Hi, I'm looking for a woman from East Ardougne.").expectLine("You were supposed to be returning a book to them for me.").expectItem(BOOK_ITEM, 1);
            k.bank(BOOK_ITEM, 1).take(BOOK_ITEM);                                                // the book banked: still the player's, no second book
            talk(k, jethick, "Hi, I'm looking for a woman from East Ardougne.").expectLine("You were supposed to be returning a book to them for me.")
                    .expectNoLine("I borrowed this book from them.").expectOwned(BOOK_ITEM, 1).expectStage(BOOK);
            unbank(k, BOOK_ITEM); k.give(BOOK_ITEM, 1).expectOwned(BOOK_ITEM, 1);
            k.relog();

            // ---- 8. the Rehnisons' door: the book gets the player in ----------------------------------------------------------
            openFrom(k, rehnisonDoor, REHNISON[1], new WorldTile(2531, 3327, 0));
            after(k.expectLine("Go away. We don't want any.")).expectLine("I'm a friend of Jethick's, I have come to return a book he borrowed.").expectLine("Thanks, I've been missing that.");
            expectBoxes(k, "You hand the book to Ted as you enter.");
            k.tick(2).expectStage(RETURNED).expectItem(BOOK_ITEM, 0).check(k.p().matches(REHNISON[2]), "Ted let the player in, at " + k.p());
            k.relog();

            // ---- 9. Ted and Martha, Billy, then Milli upstairs (the ladder, walked) -------------------------------------------
            k.expectFails("stage 14 before the Rehnisons", () -> k.expectStage(PARENTS));
            // Milli before her parents (stage 13: the ladder is ordinary navigation): the transcript's "Talking to Milli again", no story yet
            clickFrom(k, ladder, 1, 2528, 3333).check(k.p().getPlane() == 1, "the Rehnisons' ladder leads upstairs, at " + k.p());
            talkFrom(k, milli, 2530, 3330).expectTranscript("npc: Have you found Elena yet?", "me: No, I'm still looking.", "npc: I hope you find her. She was nice.")
                    .expectNoLine("Your parents say").expectNoDialogue().expectStage(RETURNED);
            clickFrom(k, ladderDown, 1, 2528, 3333).check(k.p().getPlane() == 0, "the ladder leads back down, at " + k.p());
            talkFrom(k, ted, 2531, 3330).expectLine("Milli is upstairs if you wish to speak to her.").expectStage(PARENTS);
            k.relog();
            talk(k, martha).expectLine("My daughter Milli was playing near the west wall").expectStage(PARENTS);
            k.npc(billy, "Talk to").expectMessage("Billy isn't interested in talking.");
            clickFrom(k, ladder, 1, 2528, 3333).check(k.p().getPlane() == 1, "the Rehnisons' ladder leads upstairs, at " + k.p());
            talkFrom(k, milli, 2530, 3330).expectTranscript("me: Hello. Your parents say you saw what happened to Elena...", "npc: *sniff* Yes I was near the south east corner",
                    "me: Which building?", "npc: It was the boarded up building with no windows").expectStage(MILLI_TOLD);
            talkFrom(k, milli, 2530, 3330).expectLine("I hope you find her. She was nice.").expectStage(MILLI_TOLD);
            clickFrom(k, ladderDown, 1, 2528, 3333).check(k.p().getPlane() == 0, "the ladder leads back down, at " + k.p());
            talkFrom(k, ted, 2531, 3330).expectLine("I wish you luck, she did a lot for us.");
            k.relog();

            // ---- 10. the plague house: the mourners want clearance ----------------------------------------------------------------
            k.expectFails("stage 16 before the door", () -> k.expectStage(DOOR_TRIED));
            openFrom(k, plagueDoor, PLAGUE_WEST[1], new WorldTile(2533, 3274, 0));
            after(k.expectMessage("The door won't open. You notice a black cross on the door.")).expectMenu("But I think a kidnap victim is in here.", "I fear not a mere plague.", "Thanks for the warning.");
            after(k, "But I think a kidnap victim is in here.", "I want to check anyway.").expectLine("Well you'd need to apply to the head mourner, or I suppose Bravek the city warder.")
                    .expectStage(DOOR_TRIED);
            openFrom(k, plagueDoor, PLAGUE_WEST[1], new WorldTile(2533, 3274, 0));
            after(k.expectLine("I'd stand away from there.")).expectNoLine("But I think").expectStage(DOOR_TRIED).check(k.p().matches(PLAGUE_WEST[1]), "still outside");
            k.relog();

            // ---- 11. the Civic Office, walked from the plague house: the door, the clerk, the staircase, Bravek's door -------------------
            k.walkTo(2526, 3309);
            clickFrom(k, civicDoor, 1, 2526, 3309);
            talkFrom(k, clerk, 2526, 3317);                                                       // across the clerk's table
            after(k).expectMenu("I need permission to enter a plague house.", "Who is through that door?", "I'm just looking thanks.");
            after(k, "Who is through that door?", "This is urgent though!").expectLine("I suppose they can come in then. If they keep it short.").expectStage(ANNOUNCED);
            talkFrom(k, clerk, 2526, 3317).expectLine("Bravek will see you now but keep it short!");
            clickFrom(k, civicStairs, 1, 2527, 3316).check(k.p().getPlane() == 1, "the Civic Office staircase leads upstairs, at " + k.p());
            k.walkTo(BRAVEKS[1].getX(), BRAVEKS[1].getY());
            k.stage(DOOR_TRIED, 0);                                                               // staged: a player the clerk has not announced
            clickHere(k, bravekDoor, 1);
            after(k.expectLine("Go away, I'm busy! I'm... Umm... In a meeting!")).expectMessage("The door won't open.").check(k.p().matches(BRAVEKS[1]), "Bravek's door stays shut");
            k.stage(ANNOUNCED, 0);
            clickHere(k, bravekDoor, 1).tick(2).check(k.p().matches(BRAVEKS[2]), "Bravek's door lets the player in, at " + k.p());
            k.relog();

            // ---- 12. Bravek's hangover: the note, the cure, the warrant --------------------------------------------------------------
            talk(k, bravek, "This is really important though!", "Do you know what's in the cure?").expectStage(NOTE).expectItem(SCRUFFY_NOTE, 1);
            expectBoxes(k, "Bravek hands you a tatty piece of paper.");
            k.relog();
            after(k.item(SCRUFFY_NOTE, "Read").expectLine("Got a bncket of nnilk"));
            talk(k, alrena).expectLine("Well I don't have any chocolate, but this may help.").expectItem(PESTLE_AND_MORTAR, 1);
            expectBoxes(k, "Alrena hands you a pestle and mortar.");
            k.give(CHOCOLATE_DUST, 1).give(BUCKET_OF_MILK, 1).give(SNAPE_GRASS, 1).level(Skills.COOKING, 3);
            k.use(CHOCOLATE_DUST, BUCKET_OF_MILK).expectMessage("You need a Cooking level of 4 to make that.").expectItem(CHOCOLATEY_MILK, 0);
            k.level(Skills.COOKING, 4).use(CHOCOLATE_DUST, BUCKET_OF_MILK).expectItem(CHOCOLATEY_MILK, 1).expectItem(CHOCOLATE_DUST, 0).expectItem(BUCKET_OF_MILK, 0);
            k.use(SNAPE_GRASS, CHOCOLATEY_MILK).expectItem(HANGOVER_CURE, 1).expectItem(CHOCOLATEY_MILK, 0).expectItem(SNAPE_GRASS, 0);
            int cureFrom = k.f.frames.size();
            k.vetoDeletes(() -> talk(k, bravek));
            k.expectStage(NOTE).expectItem(HANGOVER_CURE, 1).check(!npcSaid(k, cureFrom, "Grruurgh!"), "no 'Grruurgh!' while the cure stayed in the backpack");
            cureFrom = k.f.frames.size();
            talk(k, bravek).expectLine("Ooh that's much better!").expectStage(CURED).expectItem(HANGOVER_CURE, 0)
                    .expectMenu("Ok, I'll go speak to them.", "Is that all anyone says around here?", "They won't listen to me!");
            expectBoxes(k, "You give Bravek the hangover cure. Bravek gulps down the foul-looking liquid.");
            k.check(npcSaid(k, cureFrom, "Grruurgh!"), "Bravek's overhead 'Grruurgh!' reached the client in NPC_INFO");
            k.relog();
            talk(k, bravek).expectLine("Thanks again for the hangover cure.").expectMenu("Ok, I'll go speak to them.", "Is that all anyone says around here?", "They won't listen to me!");
            after(k, "They won't listen to me!").expectStage(WARRANT).expectItem(WARRANT_ITEM, 1);
            expectBoxes(k, "Bravek hands you a warrant.");
            k.replay().expectRejected().expectItem(WARRANT_ITEM, 1);
            talk(k, bravek).expectLine("I'm just having a little drop of whisky, then I'll feel really good.").expectItem(WARRANT_ITEM, 1);
            k.relog();

            // ---- 13. the warrant at the plague house; the barrel; Elena's cell (all walked from the door) -------------------------------
            resetMasks(westMourner, eastMourner, thirdMourner);
            int doorFrom = k.f.frames.size();
            openFrom(k, plagueDoor, PLAGUE_WEST[1], new WorldTile(2533, 3274, 0));
            after(k.expectLine("I'd stand away from there.")).expectLine("I have a warrant from Bravek to enter here.")
                    .expectMessage("You wait until the mourner's back is turned and sneak into the building.");
            k.tick(2).expectStage(INSIDE).check(k.p().matches(PLAGUE_WEST[2]), "the player sneaked in, at " + k.p());
            k.check(npcSaid(k, doorFrom, "Hay... I got someone here with a warrant from Bravek, what should we do?")
                    && npcSaid(k, doorFrom, "Well you can't let them in..."), "the two mourners' overhead argument reached the client in NPC_INFO");
            k.relog();
            clickFrom(k, barrel, 1, 2535, 3268).expectMessage("You find a small key in the barrel.").expectItem(SMALL_KEY, 1);
            clickHere(k, barrel, 1).expectMessage("Nothing interesting happens.").expectItem(SMALL_KEY, 1);
            useHere(k, SMALL_KEY, barrel).expectMessage("Nothing interesting happens.").expectItem(SMALL_KEY, 1).expectStage(INSIDE);   // any item on the barrel
            clickFrom(k, stairsDown, 1, 2535, 3269).check(k.p().getY() > 9000, "the spooky stairs lead to the basement, at " + k.p() + " chat " + k.chatSinceStep() + " rejected " + k.rejections());
            k.take(SMALL_KEY);
            k.walkTo(CELL[1].getX(), CELL[1].getY());
            clickHere(k, cellDoor, 1);
            after(k.expectMessage("The door is locked.").expectLine("Hey get me out of here please!"), "Have you caught the plague?")
                    .expectLine("I suppose that was a cover up by the kidnappers.").expectStage(INSIDE);
            clickFrom(k, stairsUp, 1, 2536, 9671).check(k.p().getY() < 9000, "the spooky stairs lead back up, at " + k.p());
            clickFrom(k, barrel, 1, 2535, 3268).expectItem(SMALL_KEY, 1);
            clickFrom(k, stairsDown, 1, 2535, 3269);
            k.expectFails("stage 22 before the key", () -> k.expectStage(UNLOCKED));
            k.walkTo(CELL[1].getX(), CELL[1].getY());
            clickHere(k, cellDoor, 1).expectMessage("You unlock the door.").tick(2).expectStage(UNLOCKED).check(k.p().matches(CELL[2]), "the cell door opened, at " + k.p());
            k.relog();
            talkFrom(k, elena, CELL[2].getX(), CELL[2].getY()).expectLine("Go and see my father, I'll make sure he adequately rewards you.").expectStage(FREED)
                    .expectVarbit(VARBIT_ELENA_FREED, 1).expectVisible(elena, false);
            k.relog().expectVarbit(VARBIT_ELENA_FREED, 1);

            // ---- 14. out of the plague house, the manhole, the sewer walk to Edmond: a full backpack keeps the reward owed --------------
            clickHere(k, cellDoor, 1).tick(1).check(k.p().matches(CELL[1]), "the cell door lets the player out, at " + k.p());
            clickFrom(k, stairsUp, 1, 2536, 9671);
            k.walkTo(PLAGUE_WEST[2].getX(), PLAGUE_WEST[2].getY());
            clickHere(k, plagueDoor, 1).tick(1).check(k.p().matches(PLAGUE_WEST[1]), "out of the plague house by the west door, at " + k.p());
            k.give(BUCKET, 1).walkTo(MANHOLE_SQUARE.getX(), MANHOLE_SQUARE.getY() + 1);
            useHere(k, BUCKET, manhole).expectMessage("Nothing interesting happens.").expectItem(BUCKET, 1)                         // any item on the manhole
                    .check(k.p().matches(new WorldTile(MANHOLE_SQUARE.getX(), MANHOLE_SQUARE.getY() + 1, 0)), "an item does not open or climb the manhole, at " + k.p());
            k.object(MANHOLE, MANHOLE_SQUARE.getX(), MANHOLE_SQUARE.getY(), 0);                             // still the closed manhole (throws otherwise)
            clickHere(k, manhole, 1);
            WorldObject openManhole = k.object(MANHOLE_OPEN, MANHOLE_SQUARE.getX(), MANHOLE_SQUARE.getY(), 0);
            useHere(k, BUCKET, openManhole).expectMessage("Nothing interesting happens.").expectItem(BUCKET, 1).take(BUCKET)
                    .check(k.p().matches(new WorldTile(MANHOLE_SQUARE.getX(), MANHOLE_SQUARE.getY() + 1, 0)), "an item does not climb down the open manhole, at " + k.p());
            clickHere(k, openManhole, 1).check(k.p().matches(PIPE_BELOW), "the manhole leads into the sewer, at " + k.p());
            k.expectFails("complete before Edmond", () -> k.expectStatus(2));
            k.fill(0).mark();
            talkFrom(k, below, 2517, 9756).expectLine("Here take this magic scroll, I have little use for it but it may help you.")
                    .expectStage(COMPLETE, 0).expectCompleted(qp, REWARD_LINES + "<br>Make room in your backpack, then collect your reward from Edmond in his garden.");
            k.expectItem(MAGIC_SCROLL, 0).expectXp(Skills.MINING, 0).expectVarbit(VARBIT_EDMOND_BELOW, 0);
            k.relog().unfill().mark();
            k.at(2591, 3336, 0).expectVisible(elenaHome, true);                                  // Elena is home (varbit 11265 = 1)
            talk(k, edmond).expectLine("Here take this magic scroll").expectItem(MAGIC_SCROLL, 1).expectXp(Skills.MINING, 2425)
                    .expectStage(COMPLETE, Native950QuestRewards.DELIVERED);
            k.relog().expectVar(1297, qp + 1).check(k.questPoints() == qp + 1, "1 quest point");
            talk(k.mark(), edmond).expectLine("Ah hello again and thank you again for rescuing my daughter.").expectLine("No problem.")
                    .expectNoLine("Do you have any more of those scrolls?").expectNoReward();                  // the scroll is in the backpack

            // ---- J: post-quest lines, a lost scroll replaced once, the scroll read ---------------------------------------------------------
            talk(k, alrena).expectLine("Thank you for rescuing my daughter!");
            talk(k, ted).expectLine("That's good to hear, she helped us a lot.");
            talk(k, milli).expectLine("I hope she comes and visits sometime.");
            expectUnclaimed(k, m, "complete", clerk, jethick, below, elena);
            expectPlaguesEndElenasHidden(k, elenaEndA, elenaEndB, mournerSouth, mournerCivic);
            // Transcript: Edmond's menu is skipped only when the scroll was read or is in the backpack; he "has an infinite amount"
            // (RS3 wiki A magic scroll), and a scroll read after the first explodes into ashes.
            k.take(MAGIC_SCROLL).expectOwned(MAGIC_SCROLL, 0);                                     // setup: the scroll is lost
            talk(k.mark(), edmond, "No problem.").expectLine("Ah hello again").expectItem(MAGIC_SCROLL, 0).expectNoReward();   // declined: nothing given
            talk(k, edmond, "Do you have any more of those scrolls?").expectLine("Yes, here you go.").expectItem(MAGIC_SCROLL, 1).expectOwned(MAGIC_SCROLL, 1);
            k.bank(MAGIC_SCROLL, 1).take(MAGIC_SCROLL).expectItem(MAGIC_SCROLL, 0);                // banked: out of the backpack
            talk(k.mark(), edmond, "Do you have any more of those scrolls?").expectLine("Yes, here you go.").expectItem(MAGIC_SCROLL, 1)
                    .expectOwned(MAGIC_SCROLL, 2).expectXp(Skills.MINING, 0);                     // a replacement, not a second reward
            talk(k, edmond).expectLine("No problem.").expectNoLine("Do you have any more of those scrolls?").expectItem(MAGIC_SCROLL, 1).expectOwned(MAGIC_SCROLL, 2);
            k.item(MAGIC_SCROLL, "Read").expectMessage("You memorise what is written on the scroll.").expectItem(MAGIC_SCROLL, 0)
                    .expectStage(COMPLETE, Native950QuestRewards.DELIVERED | SCROLL_READ).check(ardougneTeleportUnlocked(k.p()), "Ardougne Teleport learnt");
            unbank(k, MAGIC_SCROLL); k.give(MAGIC_SCROLL, 1).expectOwned(MAGIC_SCROLL, 1);           // setup: the banked scroll withdrawn
            k.item(MAGIC_SCROLL, "Read").expectMessage("The scroll explodes, leaving behind a pile of ashes.").expectItem(MAGIC_SCROLL, 0).expectItem(ASHES, 1)
                    .expectNoChat("You memorise").expectStage(COMPLETE, Native950QuestRewards.DELIVERED | SCROLL_READ);
            k.take(ASHES);
            talk(k.mark(), edmond).expectLine("No problem.").expectNoLine("Do you have any more of those scrolls?").expectItem(MAGIC_SCROLL, 0).expectNoReward();
            k.relog().expectStage(COMPLETE, Native950QuestRewards.DELIVERED | SCROLL_READ).expectVarbit(VARBIT_EDMOND_BELOW, 0).expectVarbit(VARBIT_ELENA_FREED, 1)
                    .expectVarbit(VARBIT_HOLE_DUG, 1).expectVarbit(VARBIT_GRILL, 2);

            // ---- post-quest pipe: the gas mask is still needed until Biohazard (RS3 wiki Pipe (Plague City), Gas mask) -----------------
            k.at(PIPE_BELOW).worn(GAS_MASK, "Remove").expectNotWorn(GAS_MASK);
            k.object(pipe, "Climb-up").expectMessage(NO_MASK).tick(2).check(inSewer(k.p()), "no mask, no city after the quest, at " + k.p());
            k.item(GAS_MASK, "Wear").expectWorn(GAS_MASK);
            k.object(pipe, "Climb-up").expectMessage("You climb up through the sewer pipe.").tick(2).check(k.p().matches(CITY_SQUARE), "the masked climb, at " + k.p());
            k.at(PIPE_BELOW).worn(GAS_MASK, "Remove").setPrerequisitesComplete(BIOHAZARD_KEY);
            k.object(pipe, "Climb-up").expectNoChat(NO_MASK).expectMessage("You climb up through the sewer pipe.").tick(2)
                    .check(k.p().matches(CITY_SQUARE), "after Biohazard no mask is needed, at " + k.p());
            k.questRow(BIOHAZARD_KEY, 0, 0);

            // ---- the wiki's other routes, staged and restored: rope on the pipe; the warrant on each door mourner, from each side ----------
            int doneFlags = k.flags();
            k.stage(SEWER, 0).give(ROPE_ITEM, 1).at(PIPE_BELOW);
            after(k.use(ROPE_ITEM, pipe));
            expectBoxes(k, "You tie the end of the rope to the sewer pipe's grill.");
            k.expectStage(ROPE).expectItem(ROPE_ITEM, 0).expectVarbit(VARBIT_GRILL, 1);
            k.give(ROPE_ITEM, 1).use(ROPE_ITEM, pipe).expectMessage("Nothing interesting happens.").expectItem(ROPE_ITEM, 1).expectStage(ROPE).take(ROPE_ITEM);
            warrantOn(k, eastMourner, 2538, 3273, PLAGUE_EAST, westMourner, eastMourner, thirdMourner);  // the wiki's "mourner guarding the east door", from its west
            warrantOn(k, eastMourner, 2539, 3274, PLAGUE_EAST, westMourner, eastMourner, thirdMourner);
            warrantOn(k, westMourner, 2535, 3273, PLAGUE_WEST, westMourner, eastMourner, thirdMourner);
            warrantOn(k, thirdMourner, 2531, 3274, PLAGUE_WEST, westMourner, eastMourner, thirdMourner); // the third mourner guards the west door
            warrantOn(k, thirdMourner, 2530, 3275, PLAGUE_WEST, westMourner, eastMourner, thirdMourner);
            k.stage(WARRANT, 0).at(farMourner.getX() + 1, farMourner.getY(), 0);
            k.check(!m.acceptsItemOnNpc(k.p(), farMourner, WARRANT_ITEM), "a mourner away from the plague house does not take the warrant");
            k.take(WARRANT_ITEM).stage(COMPLETE, doneFlags);

            // ---- K: malformed saved rows ----------------------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{24, 0}, new int[]{30, 0}, new int[]{SEWER, 2}, new int[]{BOOK, 1}, new int[]{COMPLETE, 1}, new int[]{SOFTEN, Native950QuestRewards.DELIVERED});

            k.summary("Edmond (decline, requirement gate, Accept), Alrena's mask with a veto, the picture, 4 buckets + dig into the sewer (varbits 11264/11266), "
                    + "grill + rope + the pull scene (11268; 1... 2... 3... Pull! and Whew! on the wire), mask-gated pipe, Jethick's book with a full backpack and a banked book, "
                    + "the Rehnisons' door, Milli before her parents, Ted/Martha, the ladder up to Milli and down, the plague-house clearance, the Civic Office walked (door, staircase, Bravek's door "
                    + "refused then passed) + clerk, note + cure (Cooking 4, Grruurgh!) + warrant, the mourners' argument, the barrel key, spooky stairs down/up, "
                    + "Elena's cell (11265), the plague-house exit, manhole, the sewer walk to Edmond, owed then claimed reward, " + qp + " -> " + (qp + 1) + " QP, "
                    + "post-quest lines, NPC ownership at 0 and complete, Plague's End Elenas hidden, lost and banked scrolls replaced, Ardougne Teleport scroll, a second scroll to ashes, the post-quest pipe "
                    + "(mask until Biohazard), rope on the pipe, other items on the wardrobe/barrel/manholes, the warrant on 3 mourners from 5 sides, 6 malformed rows, relog after every stage");
        });
    }

    /** The one NPC of this id placed on exactly this tile. */
    static NPC only(Native950QuestAcceptanceKit k, int id, WorldTile tile) {
        List<NPC> found = k.npcs(id, tile, 0);
        k.check(found.size() == 1, "one NPC " + id + " on " + tile + ", got " + found.size());
        return found.get(0);
    }

    /** The module does not claim these NPCs' Talk-to for this player now (the router passes the click on). */
    static void expectUnclaimed(Native950QuestAcceptanceKit k, Native950QPlagueCity m, String when, NPC... npcs) {
        for (NPC n : npcs) k.check(!m.handlesNpc(k.p(), n, 1) && !Native950QuestHooks.handlesNpc(k.p(), n, 1),
                when + ": the quest does not claim NPC " + n.getId() + " at " + n.getX() + "," + n.getY() + "," + n.getPlane());
    }

    /** Plague's End's two Elenas are not sent to this client, while a mourner standing beside each one is. */
    static void expectPlaguesEndElenasHidden(Native950QuestAcceptanceKit k, NPC a, NPC b, NPC mournerA, NPC mournerB) {
        k.at(a.getX(), a.getY() + 2, 0).expectVisible(mournerA, true).expectVisible(a, false);
        k.at(b.getX(), b.getY() - 2, 0).expectVisible(mournerB, true).expectVisible(b, false);
    }

    /** Talk-to (a real NPC click) and the conversation through every page, item boxes included. */
    static Native950QuestAcceptanceKit talk(Native950QuestAcceptanceKit k, NPC n, Object... choices) { k.open(n); return after(k, choices); }

    /**
     * Talk-to after a real walk (opcode 88) onto {@code x,y}: the encrypted NPC option 1 sent from where the walk ended
     * (no server placement), checked as decoded, then the conversation through every page.
     */
    static Native950QuestAcceptanceKit talkFrom(Native950QuestAcceptanceKit k, NPC n, int x, int y, Object... choices) {
        k.walkTo(x, y);
        k.check(k.f.view.canInteract(k.p(), n.getIndex()), "NPC " + n.getId() + " is clickable from " + k.p());
        k.f.npcClick(n, 1);
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.NpcAction && ((Native950Actions.NpcAction) a).option() == 1 && ((Native950Actions.NpcAction) a).index() == n.getIndex(),
                "Talk-to decodes as NPC option 1 on index " + n.getIndex());
        k.tick(3).check(k.conversing(), "Talk to " + n.getId() + " from " + x + "," + y + " opens a conversation");
        return after(k, choices);
    }

    /**
     * Continues every page of the open conversation (1184/1191/1186 with the kit's cont(), the 1189 item box with its own
     * Continue 1189:20, decoded), taking the next choice at each menu; stops at a menu when the choices run out.
     */
    static Native950QuestAcceptanceKit after(Native950QuestAcceptanceKit k, Object... choices) {
        BOXES.clear();
        int used = 0;
        for (int guard = 0; guard < 250 && k.conversing(); guard++) {
            int face = k.f.dialogue();
            if (face == 1188) { if (used == choices.length) break; k.choose(choices[used++]); }
            else if (face == 1189) { BOXES.add(k.f.text(1189, 3)); k.respond(1189, 20, -1); }
            else if (face == 1184 || face == 1191 || face == 1186) k.cont();
            else break;
        }
        return k.check(used == choices.length, "all " + choices.length + " choices were offered, used " + used + " (menu " + k.menu() + ")");
    }
    static Native950QuestAcceptanceKit after(Native950QuestAcceptanceKit k) { return after(k, new Object[0]); }

    /** The item boxes the last {@link #after} answered, in order (each with its chatbox item model, 1189:3 text). */
    static void expectBoxes(Native950QuestAcceptanceKit k, String... texts) {
        k.check(BOXES.equals(Arrays.asList(texts)), "item boxes " + Arrays.toString(texts) + ", got " + BOXES);
    }

    /**
     * A door opened from a chosen side. The kit's object() approach stands on the first in-reach tile, which for a door on a
     * tile's south edge is the inside one; so the step starts with a real walk (opcode 88) onto the side tile, then the
     * encrypted Open (opcode 34) is sent from there and checked as decoded.
     */
    static void openFrom(Native950QuestAcceptanceKit k, WorldObject door, WorldTile side, WorldTile from) {
        k.at(from).walkTo(side.getX(), side.getY());
        clickHere(k, door, 1);
    }

    /** A real walk (opcode 88) from wherever the player stands onto {@code x,y}, then the encrypted option there. */
    static Native950QuestAcceptanceKit clickFrom(Native950QuestAcceptanceKit k, WorldObject o, int option, int x, int y) {
        k.walkTo(x, y);
        return clickHere(k, o, option);
    }

    /** The encrypted object option (opcodes 34, 48, ...) from the player's current tile, checked as decoded, then settled. */
    static Native950QuestAcceptanceKit clickHere(Native950QuestAcceptanceKit k, WorldObject o, int option) {
        k.f.objectClick(o, option, o.getId());
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.ObjectAction && ((Native950Actions.ObjectAction) a).option() == option && ((Native950Actions.ObjectAction) a).objectId() == o.getId()
                && ((Native950Actions.ObjectAction) a).x() == o.getX() && ((Native950Actions.ObjectAction) a).y() == o.getY(), "option " + option + " decodes on object " + o.getId() + " at " + o);
        return settle(k);
    }

    /**
     * Item-on-object (opcode 90) from the player's current tile, as the client sends it, checked as decoded, then settled. A
     * zero-step real walk (opcode 88) starts the step first, so the chat checks see only this input's lines (friction 14).
     */
    static Native950QuestAcceptanceKit useHere(Native950QuestAcceptanceKit k, int item, WorldObject o) {
        k.walkTo(k.p().getX(), k.p().getY());
        k.f.useItemOnObject(item, o);
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.ItemOnObjectAction && ((Native950Actions.ItemOnObjectAction) a).sourceItemId() == item
                && ((Native950Actions.ItemOnObjectAction) a).objectId() == o.getId() && ((Native950Actions.ItemOnObjectAction) a).x() == o.getX()
                && ((Native950Actions.ItemOnObjectAction) a).y() == o.getY(), "item " + item + " on object " + o.getId() + " at " + o + " decodes");
        return settle(k);
    }

    /**
     * Three ticks, then the rest of a stairs/ladder lock: {@code Player.lock(ticks)} is wall-clock
     * ({@code lockDelay = now + ticks * 600}) while the fixture's ticks run faster, so the next walk would be refused as
     * "locked" although the live server (600 ms ticks) would accept it. The wait is real time, at most 6 s. Ticks also run
     * while the router still walks the player to the object (its route event) and until the arrival tile is applied.
     */
    static Native950QuestAcceptanceKit settle(Native950QuestAcceptanceKit k) {
        k.tick(3);
        for (int i = 0, quiet = 0; i < 80 && quiet < 2; i++) {       // the object answers the tick after the arrival: 2 idle ticks
            boolean busy = k.p().isLocked() || k.p().hasWalkSteps() || k.p().getRouteEvent() != null || k.p().getNextWorldTile() != null;
            quiet = busy ? 0 : quiet + 1;
            if (k.p().isLocked()) try { Thread.sleep(100); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            k.tick(1);
        }
        return k.check(!k.p().isLocked() && !k.p().hasWalkSteps() && k.p().getRouteEvent() == null, "the player has arrived and is no longer locked, at " + k.p());
    }

    /** Removes one stack of {@code id} from the bank (test setup: the item is lost). */
    static void unbank(Native950QuestAcceptanceKit k, int id) {
        k.p().getBank().removeItem(k.p().getBank().getItemSlotCheckIdOnly(id), 1, true, com.rs.game.player.Bank.DESTROY_ITEM);
        k.tick(1);
    }

    /** Clears the NPCs' pending update masks, as the live world does at the end of every tick (Native950World phase 3). */
    static void resetMasks(NPC... npcs) { for (NPC n : npcs) n.resetMasks(); }

    /** The client received {@code text} as an NPC's forced chat (a NUL-terminated CP1252 string) in NPC_INFO since frame {@code from}. */
    static boolean npcSaid(Native950QuestAcceptanceKit k, int from, String text) {
        k.f.sync();
        byte[] needle = (text + '\0').getBytes(CP1252);
        for (int i = from; i < k.f.frames.size(); i++) {
            Native950QuestTestFixture.Frame fr = k.f.frames.get(i);
            if (fr.kind == ServerPacket.NPC_INFO && indexOf(fr.body, needle) >= 0) return true;
        }
        return false;
    }

    /**
     * Runs {@code ticks} ticks in the live world's phase order ({@code Native950QuestTestFixture.worldTick}: the quest tick
     * first, then input and movement) and collects the player's forced chat as the 950 PLAYER_INFO encoder writes it that
     * tick ({@link Native950EntityMasks#playerMasks} encoded by {@link Native950PlayerMasks#encode}).
     */
    static List<String> pullBeats(Native950QuestAcceptanceKit k, int ticks) {
        List<String> said = new ArrayList<>();
        for (int i = 0; i < ticks; i++) k.f.worldTick(() -> {
            Player p = k.p();
            ForceTalk t = p.getNextForceTalk();
            if (t == null) return;
            byte[] block = Native950PlayerMasks.encode(Native950EntityMasks.playerMasks(p).build());
            if (indexOf(block, (t.getText() + '\0').getBytes(CP1252)) >= 0) said.add(t.getText());
        }, () -> { });
        return said;
    }

    static int indexOf(byte[] hay, byte[] needle) {
        outer:
        for (int i = 0; i + needle.length <= hay.length; i++) {
            for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer;
            return i;
        }
        return -1;
    }

    /**
     * The warrant used on {@code mourner} (encrypted item-on-NPC, opcode 19) from the tile {@code x,y} beside it, at stage 20:
     * the transcript's front-door lines, both mourners' overheads on the wire, the player inside {@code door}, stage 21.
     */
    static void warrantOn(Native950QuestAcceptanceKit k, NPC mourner, int x, int y, WorldTile[] door, NPC... all) {
        k.stage(WARRANT, 0);
        if (k.p().getInventory().getNumberOf(WARRANT_ITEM) == 0) k.give(WARRANT_ITEM, 1);
        resetMasks(all);
        k.at(x, y, 0).walkTo(x, y);                        // a (zero-step) real walk: this case's chat and transcript start here
        int from = k.f.frames.size();
        k.f.useItemOnNpc(WARRANT_ITEM, mourner);
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.ItemOnNpcAction && ((Native950Actions.ItemOnNpcAction) a).sourceItemId() == WARRANT_ITEM
                && ((Native950Actions.ItemOnNpcAction) a).index() == mourner.getIndex(), "the warrant on mourner " + mourner.getIndex() + " decodes");
        after(k.tick(1)).expectLine("I'd stand away from there.").expectLine("I have a warrant from Bravek to enter here.").expectLine("This is highly irregular. Please wait...")
                .expectMessage("You wait until the mourner's back is turned and sneak into the building.");
        k.tick(2).expectStage(INSIDE).check(k.p().matches(door[2]), "the warrant on the mourner at " + mourner.getX() + "," + mourner.getY() + " from " + x + "," + y
                + " lets the player in through " + door[0] + ", at " + k.p());
        k.check(npcSaid(k, from, "Hay... I got someone here with a warrant from Bravek, what should we do?") && npcSaid(k, from, "Well you can't let them in..."),
                "the mourners' argument reached the client in NPC_INFO");
    }
}
