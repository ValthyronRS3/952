package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.rs.game.player.client.Native950QBiohazard.*;

/**
 * Biohazard start to finish through {@link Native950QuestAcceptanceKit}: every Quick-guide step as an encrypted client
 * input in wiki order (Elena, Jerico, the cupboard's bird feed, the pigeon cage, the watchtower fence, the pigeons, Omart's
 * rope ladder, Kilron, the rotten apple in the stew through the fence, Nurse Sarah's box and the doctors' gown, the
 * headquarters door, the stairs and the upstairs door, the mourner fight and its key, the cage gate and the crate, the
 * Ardougne lodestone, Elena's vials and sample, the chemist's touch paper, the errand boys there and at the Dancing Donkey,
 * the south-east Varrock gate search, Guidor's wife and door in priest robes, Guidor's test, Elena, King Lathas), the quest
 * variable on the wire after each, a relog after every stage, the teleport that destroys the sample, wrong vials lost and
 * replaced, stale/replayed/walked-away inputs, vetoes, an XP-locked reward owed then claimed, the completion pipeline, the
 * two unlocks (the West Ardougne gate and the Combat Training Camp), post-quest lines, Plague City's post-quest Edmond,
 * and malformed rows.
 *
 * <p>Conversations go through {@link #talk}/{@link #after} (copied from the Plague City acceptance): the kit's loop stops at
 * a chatbox item box (1189), which these helpers answer with its own Continue 1189:20 (a decoded opcode-101 answer).
 */
public final class Native950QBiohazardAcceptance {
    static final String REWARD_LINES = "3 Quest Points<br>1,250 Thieving XP<br>Ability to travel freely through the West Ardougne gate<br>Use of the Combat Training Camp north of Ardougne";
    static final List<String> BOXES = new ArrayList<>();

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Biohazard", KEY, new WorldTile(2591, 3336, 0), k -> {
            Native950QBiohazard m = (Native950QBiohazard) Native950QuestRegistry.implementation(KEY);
            k.check(m != null, "Biohazard is the registered module for key 21");

            // ---- A/B: my three rows placed once; the standing NPCs used, not duplicated --------------------------------------
            k.populate(r -> Native950QuestSpawns.ensure(m, r), 3, NURSE_TILE, MOURNER_SOUTH_TILE);
            k.liveWorld(ELENA_TILE, new WorldTile(2612, 3324, 0), new WorldTile(2559, 3266, 0), NURSE_TILE, MOURNER_SOUTH_TILE, CAULDRON_TILE, LATHAS_TILE,
                    new WorldTile(2934, 3210, 0), new WorldTile(3271, 3390, 0), new WorldTile(3263, 3407, 0), new WorldTile(3284, 3382, 0),
                    new WorldTile(2517, 3356, 0), new WorldTile(2558, 3300, 0), new WorldTile(2568, 3334, 0));
            k.expectPlacedOnce(ELENA, ELENA_TILE).expectPlacedOnce(JERICO, new WorldTile(2612, 3324, 0)).expectPlacedOnce(OMART, new WorldTile(2559, 3266, 0))
                    .expectPlacedOnce(KILRON, new WorldTile(2556, 3266, 0)).expectPlacedOnce(NURSE_SARAH, NURSE_TILE).expectPlacedOnce(CHEMIST, new WorldTile(2934, 3210, 0))
                    .expectPlacedOnce(CHANCY, new WorldTile(2929, 3220, 0)).expectPlacedOnce(DA_VINCI, new WorldTile(2929, 3220, 0)).expectPlacedOnce(HOPS, new WorldTile(2930, 3218, 0))
                    .expectPlacedOnce(CHANCY_VARROCK, new WorldTile(3271, 3390, 0)).expectPlacedOnce(DA_VINCI_VARROCK, new WorldTile(3271, 3390, 0))
                    .expectPlacedOnce(HOPS_VARROCK, new WorldTile(3268, 3389, 0)).expectPlacedOnce(GUIDOR, new WorldTile(3284, 3382, 0))
                    .expectPlacedOnce(GUIDORS_WIFE, new WorldTile(3281, 3383, 0)).expectPlacedOnce(KING_LATHAS, LATHAS_TILE);
            NPC elena = only(k, ELENA, ELENA_TILE), jerico = only(k, JERICO, new WorldTile(2612, 3324, 0)), omart = only(k, OMART, new WorldTile(2559, 3266, 0)),
                    kilron = only(k, KILRON, new WorldTile(2556, 3266, 0)), nurse = only(k, NURSE_SARAH, NURSE_TILE), nurseAmbient = only(k, NURSE_SARAH_AMBIENT, NURSE_TILE),
                    mournerNorth = only(k, HQ_MOURNER, MOURNER_NORTH_TILE), mournerSouth = only(k, HQ_MOURNER, MOURNER_SOUTH_TILE),
                    standInNorth = only(k, MOURNER_STANDIN, MOURNER_NORTH_TILE), downstairs = only(k, MOURNER_STANDIN, new WorldTile(2549, 3322, 0)),
                    chemist = only(k, CHEMIST, new WorldTile(2934, 3210, 0)), chancy = only(k, CHANCY, new WorldTile(2929, 3220, 0)), daVinci = only(k, DA_VINCI, new WorldTile(2929, 3220, 0)),
                    hops = only(k, HOPS, new WorldTile(2930, 3218, 0)), chancyV = only(k, CHANCY_VARROCK, new WorldTile(3271, 3390, 0)),
                    daVinciV = only(k, DA_VINCI_VARROCK, new WorldTile(3271, 3390, 0)), hopsV = only(k, HOPS_VARROCK, new WorldTile(3268, 3389, 0)),
                    guidor = only(k, GUIDOR, new WorldTile(3284, 3382, 0)), wife = only(k, GUIDORS_WIFE, new WorldTile(3281, 3383, 0)), lathas = only(k, KING_LATHAS, LATHAS_TILE),
                    edmond = only(k, Native950QPlagueCity.EDMOND, Native950QPlagueCity.EDMOND_TILE);
            WorldObject cupboard = k.object(CUPBOARD, CUPBOARD_TILE.getX(), CUPBOARD_TILE.getY(), 0), fence = k.object(WATCHTOWER_FENCE, 2559, 3301, 0),
                    hqFence = k.object(HQ_FENCE, 2541, 3331, 0), cauldron = k.object(CAULDRON, CAULDRON_TILE.getX(), CAULDRON_TILE.getY(), 0),
                    hqFront = k.object(HQ_DOOR, 2551, 3320, 0), box = k.object(BOX, BOX_TILE.getX(), BOX_TILE.getY(), 0),
                    stairs = k.object(HQ_STAIRS, 2543, 3325, 0), stairsDown = k.object(HQ_STAIRS_DOWN, 2543, 3325, 1), innerDoor = k.object(HQ_INNER_DOOR, 2546, 3325, 0),
                    upDoor = k.object(HQ_UPSTAIRS_DOOR, 2547, 3325, 1), cage = k.object(CAGE_GATE_SOUTH, 2552, 3325, 1), crate = k.object(DISTILLATOR_CRATE, 2554, 3327, 1),
                    wallDoor = k.object(WALL_DOOR_NORTH, 2558, 3300, 0), varrockGate = k.object(VARROCK_GATE_SOUTH, 3264, 3405, 0),
                    bedroom = k.object(BEDROOM_DOOR, 3283, 3382, 0), campGate = k.object(CAMP_GATE_WEST, 2517, 3356, 0);
            int qp = k.questPoints();

            // ---- C: nothing before the start; the stand-ins this quest replaces are never drawn ---------------------------------
            k.at(2516, 3276, 0).expectVisible(nurse, true).expectVisible(nurseAmbient, false);
            k.at(2549, 3325, 1).expectVisible(mournerNorth, true).expectVisible(mournerSouth, true).expectVisible(standInNorth, false);
            k.at(2549, 3324, 0).expectVisible(downstairs, true);                                   // the ground-floor stand-ins stay
            k.at(2591, 3336, 0).expectVisible(elena, false);                                         // Plague City not done: Elena is not home
            expectUnclaimed(k, m, "stage 0", elena, jerico, kilron, chemist, chancy, hops, chancyV, guidor, wife, lathas);
            k.check(m.handlesNpc(k.p(), omart, 1) && m.handlesNpc(k.p(), nurse, 1), "Omart and Nurse Sarah are this quest's at every stage");
            talk(k, omart).expectTranscript("me: Hello there.", "npc: Hello.", "me: How are you?", "npc: Fine thanks.").expectStage(0);
            talk(k, nurse).expectLine("Hello my dear, how are you feeling?").expectStage(0);
            openFrom(k, wallDoor, WALL_NORTH[1]);
            after(k.expectMessage("You try to open the large wooden doors...").expectMessage("...But they will not open."))
                    .expectLine("Oi! What are you doing? Get away from there!").check(k.p().matches(WALL_NORTH[1]), "the West Ardougne gate stays shut");
            openFrom(k, campGate, CAMP_WEST[1]);
            after(k).expectLine("This is a restricted area, you can only enter under the authority of King Lathas.").expectMessage("The gates are locked.")
                    .check(k.p().matches(CAMP_WEST[1]), "the camp gate stays shut");
            k.walkTo(CAMP_WEST[1].getX(), CAMP_WEST[1].getY());
            k.f.objectClick(campGate, 2, campGate.getId()); settle(k).check(k.p().matches(CAMP_WEST[1]), "Quick open does not open the camp before the quest");

            // ---- D: the requirement gate, a walked-away answer, Not Right Now, then Accept -------------------------------------
            k.setPrerequisitesComplete(PLAGUE_CITY); qp = k.questPoints();                          // Plague City's point counts before the start
            k.at(2591, 3336, 0).expectVisible(elena, true);
            Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY); q.skills.add(new int[]{Skills.COOKING, 99});
            try { talk(k, elena, "Accept Quest").expectRequirementRefusal(); } finally { q.skills.remove(q.skills.size() - 1); }
            talk(k, elena).expectMenu("Accept Quest", "Not Right Now").walkAway().rawChoose(1).expectRejected().expectStage(0);
            talk(k, elena, "Not Right Now").expectLine("Thanks traveller.").expectStage(0);
            k.expectFails("stage 1 before Accept", () -> k.expectStage(STARTED));
            talk(k, elena).expectTranscript("me: Good day to you, Elena.", "npc: You too, thanks for freeing me.").choose("Accept Quest")
                    .expectStage(STARTED).expectStatus(1).expectVar(QUEST_VARP, STARTED);
            after(k.replay().expectRejected().expectStage(STARTED)).expectLine("he lives next to the chapel.");
            k.relog();
            talk(k, elena).expectLine("Speak to Jerico, he will help you to cross the wall.").expectStage(STARTED);

            // ---- 1. Jerico; the cupboard's bird feed; the pigeon cage behind his house ------------------------------------------
            k.expectFails("stage 2 before Jerico", () -> k.expectStage(JERICO_TOLD));
            talk(k, jerico).expectLine("Omart is waiting for you at the south end of the wall.").expectStage(JERICO_TOLD).expectVar(QUEST_VARP, JERICO_TOLD);
            k.relog();
            k.object(cupboard, "Open");
            WorldObject openCupboard = k.object(CUPBOARD_OPEN, CUPBOARD_TILE.getX(), CUPBOARD_TILE.getY(), 0);
            after(k.object(openCupboard, "Search")).expectLine("Mmm, birdfeed! Now what could I do with that?").expectItem(BIRD_FEED, 1);
            expectBoxes(k, "The cupboard is full of birdfeed.");
            after(k.object(openCupboard, "Search")).expectLine("I don't need any more birdfeed.").expectItem(BIRD_FEED, 1);
            k.bank(BIRD_FEED, 1).take(BIRD_FEED);
            after(k.object(openCupboard, "Search")).expectLine("I've already got enough in the bank.").expectItem(BIRD_FEED, 0);
            unbank(k, BIRD_FEED); k.give(BIRD_FEED, 1);
            k.at(2618, 3322, 0); lootTake(k, PIGEON_CAGE);                                          // three cages lie together: the loot window
            k.at(2560, 3300, 0).item(PIGEON_CAGE, "Open").expectMessage("Nothing interesting happens.").expectItem(PIGEON_CAGE, 1).expectStage(JERICO_TOLD);

            // ---- 2. Omart wants the tower distracted; Jerico's pigeons -------------------------------------------------------------
            talk(k, omart).expectLine("So first we need to distract the guards in the tower.").expectStage(JERICO_TOLD);
            talk(k, jerico, "Maybe I could use your messenger pigeons to distract them?").expectLine("The pigeons are around the back of my house");
            talk(k, elena).expectLine("Hmm, could be tricky.");

            // ---- 3. bird feed on the watchtower fence, then the pigeons -----------------------------------------------------------
            k.at(FENCE_STAND); after(clickHere(k, fence, 1)).expectLine("Keep away civilian.").expectMessage("You wonder if you could use something on the fence");
            k.give(ROTTEN_APPLE, 1); useHere(k, ROTTEN_APPLE, fence).expectMessage("Nothing interesting happens.").expectItem(ROTTEN_APPLE, 1).take(ROTTEN_APPLE);
            useHere(k, BIRD_FEED, fence).expectMessage("You throw a handful of seeds onto the watchtower.").expectMessage("The mourners do not seem to notice.")
                    .expectStage(FED).expectItem(BIRD_FEED, 0).expectVar(QUEST_VARP, FED);
            after(clickHere(k, fence, 1)).expectMessage("Looks sturdy.");
            k.relog();
            k.at(2600, 3300, 0).item(PIGEON_CAGE, "Open").expectMessage("Nothing interesting happens.").expectStage(FED);   // far from the tower
            k.expectFails("stage 4 before the pigeons", () -> k.expectStage(RELEASED));
            k.at(2561, 3299, 0).item(PIGEON_CAGE, "Open").expectMessage("The pigeons fly towards the watch tower.")
                    .expectMessage("The mourners are frantically trying to scare the pigeons away.").expectStage(RELEASED).expectItem(PIGEON_CAGE, 0).expectItem(PIGEON_CAGE_EMPTY, 1);
            talk(k, elena).expectLine("Quickly meet with Jerico's friends");
            talk(k, jerico).expectLine("The guards are distracted by the birds");
            k.relog();

            // ---- 4. Omart's rope ladder; Kilron and back ----------------------------------------------------------------------------
            talk(k, omart, "I'll be back soon.").expectLine("Don't take too long").expectStage(RELEASED);
            talk(k, omart).expectLine("Kilron!").expectMenu("Ok, lets do it.", "I'll be back soon.").walkAway().rawChoose(1).expectRejected().expectStage(RELEASED);
            talk(k, omart, "Ok, lets do it.").expectLine("You climb up the rope ladder...").expectLine("and drop down on the other side.");
            k.tick(2).expectStage(CROSSED).expectVar(QUEST_VARP, CROSSED).check(k.p().matches(KILRON_SIDE), "the rope ladder lands beside Kilron, at " + k.p());
            k.relog();
            talk(k, kilron, "Not yet Kilron.").expectLine("Okay, just give me the word.");
            talk(k, kilron, "Yes I do.").expectLine("Okay, quickly now!"); settle(k).check(k.p().matches(OMART_SIDE), "back over beside Omart, at " + k.p());
            talk(k, omart, "Ok, let's do it.").tick(2).check(k.p().matches(KILRON_SIDE), "over again, at " + k.p()).expectStage(CROSSED);
            talk(k, elena).expectLine("Please don't give up until you find it.");

            // ---- 5. the rotten apple, the fence, the stew -----------------------------------------------------------------------------
            openFrom(k, hqFront, HQ_FRONT[1]).expectMessage("The door is locked. You can hear the mourners eating...").check(k.p().matches(HQ_FRONT[1]), "still outside");
            talk(k, nurse).expectLine("I don't know how much longer I can cope here.");
            k.at(2535, 3332, 0).pickup(ROTTEN_APPLE).expectItem(ROTTEN_APPLE, 1);
            k.walkTo(FENCE[1].getX(), FENCE[1].getY());
            clickHere(k, hqFence, 1).expectMessage("You squeeze through the fence.").check(k.p().matches(FENCE[2]), "through the fence, at " + k.p());
            k.give(BIRD_FEED, 1); useHere(k, BIRD_FEED, cauldron).expectMessage("Nothing interesting happens.").expectItem(BIRD_FEED, 1).take(BIRD_FEED);
            k.expectFails("stage 6 before the stew", () -> k.expectStage(POISONED));
            useHere(k, ROTTEN_APPLE, cauldron).expectMessage("You place the rotten apple in the pot...").expectMessage("and it quickly dissolves into the stew.")
                    .expectMessage("That wasn't very nice.").expectStage(POISONED).expectItem(ROTTEN_APPLE, 0).expectVar(QUEST_VARP, POISONED);
            clickHere(k, hqFence, 1).check(k.p().matches(FENCE[1]), "back through the fence, at " + k.p());
            k.relog();

            // ---- 6. the doctors' gown; into the headquarters -----------------------------------------------------------------------
            openFrom(k, hqFront, HQ_FRONT[1]);
            after(k).expectLine("Stay away from there.").expectLine("Several mourners are ill with food poisoning, we're waiting for a doctor.").check(k.p().matches(HQ_FRONT[1]), "no gown, no entry");
            talk(k, nurse).expectLine("a group of mourners have become ill with food poisoning.");
            k.object(box, "Open").expectMessage("You open the box.");
            WorldObject openBox = k.object(BOX_OPEN, BOX_TILE.getX(), BOX_TILE.getY(), 0);
            k.fill(0).object(openBox, "Search").expectMessage("You search the box...").expectMessage("You don't have enough space").expectItem(DOCTORS_GOWN, 0).unfill();
            k.object(openBox, "Search").expectMessage("and find a doctors' gown.").expectItem(DOCTORS_GOWN, 1);
            k.object(openBox, "Search").expectMessage("but you find nothing of interest.").expectItem(DOCTORS_GOWN, 1);
            k.item(DOCTORS_GOWN, "Wear").expectWorn(DOCTORS_GOWN);
            openFrom(k, hqFront, HQ_FRONT[1]);
            after(k).expectLine("In you go doc."); settle(k).check(k.p().matches(HQ_FRONT[2]), "the doctor walks in, at " + k.p());

            // ---- 7. upstairs (the inner door, the stairs, the upstairs door): the mourner, the key -------------------------------------
            clickFrom(k, innerDoor, 1, 2547, 3324);
            k.walkTo(2545, 3324);
            clickHere(k, stairs, 1).check(k.p().getPlane() == 1, "the staircase leads upstairs, at " + k.p());
            k.walkTo(2546, 3325);
            clickHere(k, upDoor, 1);
            k.walkTo(2549, 3325);
            k.worn(DOCTORS_GOWN, "Remove").expectNotWorn(DOCTORS_GOWN);
            k.npc(mournerSouth, "Talk to").expectMessage("The mourner doesn't feel like talking.").expectNoDialogue();
            k.item(DOCTORS_GOWN, "Wear").expectWorn(DOCTORS_GOWN);
            Native950World.getInstance().nativeCombat().attach(k.p());                       // live logins attach the combat owner (Native950World); the kit does so only in kill()
            talk(k, mournerSouth, "Just hold your breath and count to ten.").expectLine("You're no doctor!");
            k.expectNoChat("That creature cannot attack you right now.");
            k.expectFails("the key before the kill", () -> k.expectItem(CAGE_KEY, 1));
            k.giveSkills(Skills.ATTACK, 60, Skills.STRENGTH, 60, Skills.DEFENCE, 60);                     // the kit's kill loop is bounded; a level-1 character barely scratches him
            k.kill(mournerSouth).expectMessage("You search the mourner...").expectMessage("and find a key.").expectItem(CAGE_KEY, 1).expectStage(POISONED);
            k.relog();

            // ---- 8. the cage gate and the distillator -----------------------------------------------------------------------------------
            k.at(2550, 3325, 1).walkTo(CAGE_SOUTH[1].getX(), CAGE_SOUTH[1].getY());
            clickHere(k, cage, 1).expectMessage("The gate is locked.").expectMessage("You need a key.").check(k.p().matches(CAGE_SOUTH[1]), "the cage stays shut");
            useHere(k, CAGE_KEY, cage).expectMessage("The key fits the gate.").check(k.p().matches(CAGE_SOUTH[2]), "the key lets the player in, at " + k.p());
            k.expectFails("stage 7 before the crate", () -> k.expectStage(FOUND));
            k.object(crate, "Search").expectMessage("You search the crate...").expectMessage("and find Elena's distillator.").expectStage(FOUND).expectItem(DISTILLATOR, 1)
                    .expectVar(QUEST_VARP, FOUND);
            k.object(crate, "Search").expectMessage("It's empty.").expectItem(DISTILLATOR, 1);
            k.relog();
            // the Quick guide: teleport back to the Ardougne lodestone (a real Home Teleport; nothing fragile is carried yet)
            lodestone(k, "Ardougne").expectItem(DISTILLATOR, 1).expectStage(FOUND);

            // ---- 9. Elena: the distillator for the vials and the sample --------------------------------------------------------------------
            k.take(DISTILLATOR);
            talk(k, elena).expectLine("Oh, you haven't... People may be dying even as we speak.").expectStage(FOUND);
            k.give(DISTILLATOR, 1);
            k.fill(2); talk(k, elena).expectMessage("You don't have enough space in your backpack.").expectStage(FOUND).expectItem(DISTILLATOR, 1).expectItem(PLAGUE_SAMPLE, 0);
            k.unfill();
            talk(k, elena).expectLine("You'll need to go and see my old mentor Guidor.").expectLine("Those vials are fragile, and plague carriers don't tend to be too popular.")
                    .expectStage(SAMPLES, 0).expectItem(DISTILLATOR, 0).expectItem(ETHENEA, 1).expectItem(LIQUID_HONEY, 1).expectItem(SULPHURIC_BROLINE, 1).expectItem(PLAGUE_SAMPLE, 1)
                    .expectVar(QUEST_VARP, SAMPLES);
            k.replay().expectRejected().expectItem(PLAGUE_SAMPLE, 1);
            k.relog();
            talk(k, elena, "I've forgotten what I need to do.").expectLine("Go to Rimmington and get some touch paper from the chemist.");
            talk(k, elena, "I just find it hard to say goodbye sometimes.").expectLine("Now get back to work!");

            // ---- 10. a teleport destroys the sample; Elena replaces it --------------------------------------------------------------------
            lodestone(k, "Ardougne").expectMessage("The plague sample is too delicate...it disintegrates in the crossing.").expectItem(PLAGUE_SAMPLE, 0)
                    .expectItem(ETHENEA, 1).expectStage(SAMPLES);
            talk(k, elena, "I'm afraid I've lost some of the stuff that you gave me...").expectLine("Elena replaces your items.").expectItem(PLAGUE_SAMPLE, 1)
                    .expectItem(ETHENEA, 1).expectItem(LIQUID_HONEY, 1).expectItem(SULPHURIC_BROLINE, 1);
            talk(k, elena, "I'm afraid I've lost some of the stuff that you gave me...").expectNoLine("Elena replaces your items.").expectItem(PLAGUE_SAMPLE, 1);

            // ---- 11. the chemist: the sample confiscated, then the touch paper ------------------------------------------------------------
            k.bank(PLAGUE_SAMPLE, 1).take(PLAGUE_SAMPLE);
            k.check(!m.handlesNpc(k.p(), chemist, 1), "no sample in the backpack: the chemist's ordinary menu");
            unbank(k, PLAGUE_SAMPLE); k.give(PLAGUE_SAMPLE, 1);
            talk(k, chemist).expectMenu("Ask about Biohazard.", "Talk about something else.");
            after(k, "Ask about Biohazard.", "This can't wait, I'm carrying a plague sample.").expectLine("You idiot!").expectLine("He takes the plague sample from you.")
                    .expectItem(PLAGUE_SAMPLE, 0).expectStage(SAMPLES);
            talk(k, elena, "I'm afraid I've lost some of the stuff that you gave me...").expectItem(PLAGUE_SAMPLE, 1);
            talk(k, chemist, "Ask about Biohazard.", "It's ok, I'm Elena's friend.", "I need some more touch paper for this plague sample.").expectLine("You idiot!").expectItem(PLAGUE_SAMPLE, 0);
            talk(k, elena, "I'm afraid I've lost some of the stuff that you gave me...").expectItem(PLAGUE_SAMPLE, 1);
            k.expectFails("stage 9 before the chemist", () -> k.expectStage(PAPER));
            talk(k, chemist, "Ask about Biohazard.", "It's ok, I'm Elena's friend.", "I just need some touch paper for a guy called Guidor.")
                    .expectLine("rumours of a " + (k.p().getAppearence().isMale() ? "man" : "woman") + " travelling with the plague")
                    .expectLine("He gives you the touch paper.").expectStage(PAPER, 0).expectItem(TOUCH_PAPER, 1).expectItem(PLAGUE_SAMPLE, 1).expectVar(QUEST_VARP, PAPER);
            k.relog();
            talk(k, chemist, "Ask about Biohazard.").expectLine("No, I just wanted to say hello.").expectItem(TOUCH_PAPER, 1);
            k.take(TOUCH_PAPER);
            talk(k, chemist, "Ask about Biohazard.").expectLine("The chemist gives you some touch paper.").expectItem(TOUCH_PAPER, 1);

            // ---- 12. the errand boys: a right vial and a wrong one; the guard confiscates a carried vial ----------------------------------
            talk(k, chancy, "You give him the vial of liquid honey...").expectLine("Be lucky!").expectItem(LIQUID_HONEY, 0)
                    .expectStage(PAPER, CARRY_HONEY << CHANCY_SHIFT);
            talk(k, chancy).expectLine("I'm not taking two.");
            talk(k, hops, "You give him the vial of liquid honey...").expectLine("You can't give him what you don't have.").expectStage(PAPER, CARRY_HONEY << CHANCY_SHIFT);
            talk(k, hops, "You give him the vial of ethenea...").expectLine("Sure, I'm a regular at the Dancing Donkey Inn as it happens.").expectItem(ETHENEA, 0)
                    .expectStage(PAPER, CARRY_HONEY << CHANCY_SHIFT | CARRY_ETHENEA << HOPS_SHIFT);
            k.relog();
            openFrom(k, varrockGate, VARROCK_SOUTH[1]);
            after(k).expectLine("Halt. I need to conduct a search on you.").expectLine("He takes the vial of sulphuric broline from you.").expectLine("You may now pass.");
            settle(k).check(k.p().matches(VARROCK_SOUTH[2]), "through the gate after the search, at " + k.p()).expectItem(SULPHURIC_BROLINE, 0);
            talk(k, chancyV).expectLine("He gives you the vial of liquid honey.").expectItem(LIQUID_HONEY, 1).expectStage(PAPER, CARRY_ETHENEA << HOPS_SHIFT);
            talk(k, hopsV).expectLine("But I'd be lying.").expectItem(ETHENEA, 0).expectStage(PAPER, 0);
            k.check(!m.handlesNpc(k.p(), hopsV, 1) && !m.handlesNpc(k.p(), chancyV, 1), "the inn boys carry nothing now");
            k.at(VARROCK_SOUTH[2]);
            clickHere(k, varrockGate, 1).check(k.p().matches(VARROCK_SOUTH[1]), "out of the gate freely, at " + k.p());
            talk(k, elena, "I'm afraid I've lost some of the stuff that you gave me...").expectItem(ETHENEA, 1).expectItem(SULPHURIC_BROLINE, 1).expectItem(LIQUID_HONEY, 1);
            talk(k, chancy, "You give him the vial of liquid honey...");
            talk(k, daVinci, "You give him the vial of ethenea...").expectLine("That's right.");
            talk(k, daVinci).expectLine("I'm contemplating the sublime.");
            talk(k, hops, "You give him the vial of sulphuric broline...").expectStage(PAPER,
                    CARRY_HONEY << CHANCY_SHIFT | CARRY_ETHENEA << DA_VINCI_SHIFT | CARRY_BROLINE << HOPS_SHIFT);
            k.relog();

            // ---- 13. through the searched gate empty-handed; the Dancing Donkey (a full backpack drops the vial) ------------------------
            openFrom(k, varrockGate, VARROCK_SOUTH[1]);
            after(k).expectLine("The guard searches you.").expectNoLine("He takes the vial").expectLine("You may now pass.");
            settle(k).check(k.p().matches(VARROCK_SOUTH[2]), "through the gate, at " + k.p());
            talk(k, daVinciV).expectLine("He gives you the vial of ethenea.").expectItem(ETHENEA, 1);
            talk(k, chancyV).expectLine("He gives you the vial of liquid honey.").expectItem(LIQUID_HONEY, 1);
            k.fill(0); talk(k, hopsV).expectLine("Here's your vial anyway.").expectMessage("the vial is placed on the floor").expectItem(SULPHURIC_BROLINE, 0).expectStage(PAPER, 0);
            k.unfill().pickup(SULPHURIC_BROLINE).expectItem(SULPHURIC_BROLINE, 1);
            k.relog();

            // ---- 14. Guidor's wife and door; the priest gown; Guidor's test ----------------------------------------------------------------
            talk(k, wife).expectLine("If only I could get him to see a priest!");
            openFrom(k, bedroom, BEDROOM[1]);
            after(k.expectMessage("Guidor's wife refuses to let you enter.")).expectLine("I just want him to see a priest.").check(k.p().matches(BEDROOM[1]), "the wife keeps the door");
            k.give(PRIEST_GOWN_TOP, 1).give(PRIEST_GOWN_BOTTOM, 1).item(PRIEST_GOWN_TOP, "Wear").item(PRIEST_GOWN_BOTTOM, "Wear").expectWorn(PRIEST_GOWN_TOP).expectWorn(PRIEST_GOWN_BOTTOM);
            talk(k, wife).expectLine("Father, thank heavens you're here!");
            openFrom(k, bedroom, BEDROOM[1]).expectMessage("Guidor's wife allows you to go in.").check(k.p().matches(BEDROOM[2]), "the priest walks in, at " + k.p());
            talk(k, guidor, "I was just going to bless your room and I've done that now.").expectStage(PAPER);
            k.bank(TOUCH_PAPER, 1).take(TOUCH_PAPER);
            talk(k, guidor, "I've come to ask your assistance in stopping a plague.", "I've been sent by your old pupil Elena.")
                    .expectLine("Look, I need all three reagents to test the plague sample.").expectStage(PAPER).expectItem(PLAGUE_SAMPLE, 1);
            unbank(k, TOUCH_PAPER); k.give(TOUCH_PAPER, 1);
            k.expectFails("stage 10 before Guidor", () -> k.expectStage(ANALYSED));
            talk(k, guidor, "I've come to ask your assistance in stopping a plague.", "No! Well, yes...", "That's why Elena wanted you to do it.")
                    .expectLine("You give him the vials and the touch paper.").expectLine("There is no Plague!").expectStage(ANALYSED, 0)
                    .expectItem(PLAGUE_SAMPLE, 0).expectItem(TOUCH_PAPER, 0).expectItem(ETHENEA, 0).expectItem(LIQUID_HONEY, 0).expectItem(SULPHURIC_BROLINE, 0)
                    .expectVar(QUEST_VARP, ANALYSED);
            talk(k, guidor).expectLine("I'm hanging in there.");
            k.relog();
            talk(k, wife).expectLine("I fear Guidor may not be long for this world!");
            k.at(BEDROOM[2]); clickHere(k, bedroom, 1).check(k.p().matches(BEDROOM[1]), "out of the bedroom freely, at " + k.p());

            // ---- 15. Elena, then King Lathas (XP locked: the reward is owed, then claimed) ----------------------------------------------------
            talk(k, elena).expectLine("You need to see the King of East Ardougne!").expectStage(LATHAS).expectVar(QUEST_VARP, LATHAS);
            talk(k, elena).expectLine("You must go see King Lathas immediately!");
            k.relog();
            k.expectFails("complete before King Lathas", () -> k.expectStatus(2));
            k.p().setXpLocked(true);
            k.mark();
            talk(k, lathas, "I don't understand...").expectLine("He was my brother.").expectStage(COMPLETE, 0)
                    .expectCompleted(qp, REWARD_LINES + "<br>Collect your reward from King Lathas in Ardougne castle.");
            k.expectXp(Skills.THIEVING, 0);
            k.p().setXpLocked(false);
            k.relog().mark();
            talk(k, lathas).expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectXp(Skills.THIEVING, 1250);
            k.relog().expectVar(1297, k.questPoints()).check(k.questPoints() == qp + 3, "3 quest points, got " + (k.questPoints() - qp));
            talk(k.mark(), lathas).expectLine("Adventurer, thank Saradomin or your arrival!").expectNoReward();

            // ---- J: post-quest lines and the two unlocks; Plague City's own post-quest Edmond -------------------------------------------------
            expectUnclaimed(k, m, "complete", elena, jerico, chemist, chancy, hopsV);
            talk(k.mark(), elena).expectLine("Not bad, let me know when you hear from King Lathas again.").expectNoReward();
            talk(k, omart).expectLine("I'm afraid it's too risky to use the ladder again");
            talk(k, guidor).expectLine("I'm hanging in there.");
            talk(k, edmond).expectLine("Ah hello again and thank you again for rescuing my daughter.");
            openFrom(k, wallDoor, WALL_NORTH[1]).check(k.p().matches(WALL_NORTH[2]), "the West Ardougne gate lets the player through, at " + k.p());
            clickHere(k, wallDoor, 1).check(k.p().matches(WALL_NORTH[1]), "and back, at " + k.p());
            openFrom(k, campGate, CAMP_WEST[1]);
            after(k).expectLine("The king has granted you access to this training area."); settle(k).check(k.p().matches(CAMP_WEST[2]), "into the camp, at " + k.p());
            clickHere(k, campGate, 1).check(k.p().matches(CAMP_WEST[1]), "out of the camp, at " + k.p());
            k.f.objectClick(campGate, 2, campGate.getId()); settle(k).check(k.p().matches(CAMP_WEST[2]), "Quick open walks straight in, at " + k.p());
            openFrom(k, hqFront, HQ_FRONT[1]).check(k.p().matches(HQ_FRONT[2]), "after the quest the headquarters door opens, at " + k.p());
            k.relog().expectStage(COMPLETE, Native950QuestRewards.DELIVERED);

            // ---- K: malformed saved rows ------------------------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{12, 0}, new int[]{17, 0}, new int[]{SAMPLES, 64}, new int[]{FOUND, 1}, new int[]{COMPLETE, 1},
                    new int[]{STARTED, Native950QuestRewards.DELIVERED});

            k.summary("Elena (Plague City gate, decline, requirement gate, Accept), Jerico, cupboard bird feed (held/banked), pigeon cage, Omart, the fence "
                    + "and the pigeons, Omart's rope ladder + Kilron both ways, rotten apple via the fence into the stew, Nurse Sarah, box gown (full backpack), "
                    + "HQ door (locked / no gown / doctor), inner door + stairs + upstairs door walked, mourner talk -> fight -> key, cage gate + key, crate, "
                    + "lodestone home, Elena's vials (full backpack), sample destroyed by a teleport + replaced, chemist (sample confiscated twice, touch paper, "
                    + "again), errand boys right/wrong/twice, Varrock gate search confiscating a vial, inn returns (full backpack drop), Guidor's wife + door "
                    + "(priest gown), Guidor (missing paper, test), Elena, King Lathas with XP locked (owed, claimed), 3 QP, gate + camp unlocks, post-quest lines, "
                    + "Plague City's Edmond, 6 malformed rows, relog after every stage");
        });
    }

    /** The one NPC of this id placed on exactly this tile. */
    static NPC only(Native950QuestAcceptanceKit k, int id, WorldTile tile) {
        List<NPC> found = k.npcs(id, tile, 0);
        k.check(found.size() == 1, "one NPC " + id + " on " + tile + ", got " + found.size());
        return found.get(0);
    }

    /** The module does not claim these NPCs' Talk-to for this player now (the router passes the click on). */
    static void expectUnclaimed(Native950QuestAcceptanceKit k, Native950QBiohazard m, String when, NPC... npcs) {
        for (NPC n : npcs) k.check(!m.handlesNpc(k.p(), n, 1), when + ": the quest does not claim NPC " + n.getId() + " at " + n.getX() + "," + n.getY() + "," + n.getPlane());
    }

    /**
     * A real Home Teleport to the named lodestone: the Home button (1465:34) opens the lodestone network (1092), the
     * destination's button starts the native HomeTeleport, and the ticks run until it lands.
     */
    static Native950QuestAcceptanceKit lodestone(Native950QuestAcceptanceKit k, String name) {
        Native950Lodestones.Destination target = null;
        for (Native950Lodestones.Destination d : Native950Lodestones.destinations()) if (d.name.equals(name)) target = d;
        k.check(target != null, "lodestone " + name + " exists");
        WorldTile arrival = target.arrival();
        k.button(1465, 34, 1, -1, -1).tick(2);
        k.button(1092, target.component, 1, -1, -1);
        for (int i = 0; i < 60 && !k.p().matches(arrival); i++) k.tick(1);
        return k.tick(2).check(k.p().getPlane() == arrival.getPlane() && k.p().withinDistance(arrival, 2), "the Home Teleport landed at " + arrival + ", at " + k.p());
    }

    /** Talk-to (a real NPC click) and the conversation through every page, item boxes included. */
    static Native950QuestAcceptanceKit talk(Native950QuestAcceptanceKit k, NPC n, Object... choices) { k.open(n); return after(k, choices); }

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

    static void expectBoxes(Native950QuestAcceptanceKit k, String... texts) {
        k.check(BOXES.equals(Arrays.asList(texts)), "item boxes " + Arrays.toString(texts) + ", got " + BOXES);
    }

    /** A door opened from a chosen side: a real walk (opcode 88) onto the side tile, then the encrypted option from there. */
    static Native950QuestAcceptanceKit openFrom(Native950QuestAcceptanceKit k, WorldObject door, WorldTile side) {
        k.at(side).walkTo(side.getX(), side.getY());
        return clickHere(k, door, 1);
    }

    static Native950QuestAcceptanceKit clickFrom(Native950QuestAcceptanceKit k, WorldObject o, int option, int x, int y) {
        k.walkTo(x, y);
        return clickHere(k, o, option);
    }

    /** The encrypted object option from the player's current tile, as the client draws it, checked as decoded, then settled. */
    static Native950QuestAcceptanceKit clickHere(Native950QuestAcceptanceKit k, WorldObject o, int option) {
        int drawn = k.clientForm(o);
        k.walkTo(k.p().getX(), k.p().getY());
        k.f.objectClick(o, option, drawn);
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.ObjectAction && ((Native950Actions.ObjectAction) a).option() == option && ((Native950Actions.ObjectAction) a).objectId() == drawn
                && ((Native950Actions.ObjectAction) a).x() == o.getX() && ((Native950Actions.ObjectAction) a).y() == o.getY(), "option " + option + " decodes on object " + drawn + " at " + o);
        return settle(k);
    }

    /** Item-on-object (opcode 90) from the player's current tile, checked as decoded, then settled. */
    static Native950QuestAcceptanceKit useHere(Native950QuestAcceptanceKit k, int item, WorldObject o) {
        k.walkTo(k.p().getX(), k.p().getY());
        k.f.useItemOnObject(item, o);
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.ItemOnObjectAction && ((Native950Actions.ItemOnObjectAction) a).sourceItemId() == item
                && ((Native950Actions.ItemOnObjectAction) a).objectId() == o.getId(), "item " + item + " on object " + o.getId() + " at " + o + " decodes");
        return settle(k);
    }

    /** Three ticks, then the rest of a stairs/ladder lock (wall clock; see the Plague City acceptance). */
    static Native950QuestAcceptanceKit settle(Native950QuestAcceptanceKit k) {
        k.tick(3);
        for (int i = 0, quiet = 0; i < 80 && quiet < 2; i++) {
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
    /** Take with other items within seven tiles opens the area-loot window (1622); the item's row is clicked there. */
    static void lootTake(Native950QuestAcceptanceKit k, int id) {
        int before = k.p().getInventory().getNumberOf(id);
        k.tryPickup(id);
        java.util.List<com.rs.game.item.floor.FloorItem> rows = Native950AreaLoot.around(k.p());
        int slot = -1;
        for (int i = 0; i < rows.size(); i++) if (rows.get(i).getId() == id) { slot = i; break; }
        k.check(slot >= 0 && rows.size() >= 2, "the loot window lists " + id + " among " + rows.size() + " items");
        k.button(Native950AreaLoot.INTERFACE, 11, 1, slot, id).tick(2).expectItem(id, before + 1);
    }
}
