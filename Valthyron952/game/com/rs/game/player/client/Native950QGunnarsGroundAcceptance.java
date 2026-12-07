package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.rs.game.player.client.Native950QGunnarsGround.*;

/**
 * Gunnar's Ground start to finish through {@link Native950QuestAcceptanceKit} with real encrypted inputs, in Quick-guide order:
 * the standing NPCs (barbarian, Edgeville and Varrock tables) used and the five per-viewer children placed once; the
 * pre-quest owners (Gudrun, Kjell, Gunthor, Haakon, Jeffery's transcript) untouched; the requirement gate, Not Right Now and
 * Accept; the love poem lost and replaced; Jeffery's chooser topic (and his furnace transcript behind "Talk about something
 * else."); the ring's Engrave refused before Dororan's words, the ring-on-chisel line, a vetoed chisel-on-ring, the real
 * Engrave with the tool-belt chisel (125 Crafting XP); Dororan, Gudrun (Kjell's argument), Gunthor (Haakon's interruption),
 * Gudrun again; the poem game with pinned dice (a wrong word's hint, "More words", the three right words, a relog in the
 * middle); the recital scene with its camera, interrupted by a relog and resumed; the settled village (every sibling varbit
 * and per-viewer child on the wire, a second viewer who has not started); the full-backpack refusal and the completion
 * (screen, 5 QP, rewards, 300 Crafting XP, the Gunnarsgrunn track); the lamp; the manor (Dororan's jewellery with the level
 * checks, the declined states and achievement 2163; boots, the poem copy and Read; Gudrun; Kjell the bard; Gunthor's
 * post-quest transcript); a vetoed completion owed and claimed at the manor; malformed rows; negative controls.
 *
 * <p>The kit's {@code dialogue()} stops at the chatbox item box (1189); this acceptance continues item boxes through the
 * fixture's own encrypted 1189:20 answer and checks the decoded action ({@link #drive}, Wolf Whistle's helper).
 */
public final class Native950QGunnarsGroundAcceptance {
    static final String REWARD_LINES = "5 Quest Points<br>300 Crafting XP<br>Antique lamp<br>Swanky boots<br>Talk to Dororan for more Crafting tasks";
    static final List<String> ITEM_BOXES = new ArrayList<>();
    static final String TOPIC = Native950QuestHooks.ORDINARY_TOPIC;

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Gunnar's Ground", QUEST_KEY, new WorldTile(3099, 3424, 0), k -> {
            Native950QGunnarsGround quest = (Native950QGunnarsGround) Native950QuestRegistry.implementation(QUEST_KEY);
            k.check(quest != null, "Gunnar's Ground is registered from Native950QuestModuleTable");
            Random dice = new Random(17);
            Native950QGunnarsGroundDialogue.roll = bound -> dice.nextInt(bound);

            // ---- B: the five per-viewer children placed once; the standing NPCs of the city tables used, never duplicated --------
            k.populate(region -> Native950QuestSpawns.ensure(quest, region), 5, PAIR_DORORAN_TILE, PAIR_GUDRUN_TILE, MANOR_GUDRUN_TILE, KJELL_TILE, GUNTHOR_TILE);
            k.liveWorld(DORORAN_TILE, GUDRUN_TILE, GUNTHOR_TILE, JEFFERY_TILE, MANOR_DORORAN_TILE);
            for (int[] row : new int[][]{{DORORAN, 3098, 3422}, {GUDRUN, 3081, 3415}, {KJELL, 3079, 3414}, {GUNTHOR, 3078, 3444}, {HAAKON, 3081, 3444},
                    {JEFFERY, 3108, 3500}, {DORORAN_MANOR, 3159, 3434}, {DORORAN_PAIR, 3083, 3417}, {GUDRUN_PAIR, 3082, 3417}, {GUDRUN_MANOR, 3162, 3434},
                    {KJELL_BARD, 3079, 3414}, {GUNTHOR_SETTLED, 3078, 3444}})
                k.expectPlacedOnce(row[0], new WorldTile(row[1], row[2], 0));
            NPC dororan = k.npc(DORORAN, DORORAN_TILE), gudrun = k.npc(GUDRUN, GUDRUN_TILE), kjell = k.npc(KJELL, KJELL_TILE), gunthor = k.npc(GUNTHOR, GUNTHOR_TILE),
                    haakon = k.npc(HAAKON, HAAKON_TILE), jeffery = k.npc(JEFFERY, JEFFERY_TILE), manorDororan = k.npc(DORORAN_MANOR, MANOR_DORORAN_TILE),
                    pairDororan = k.npc(DORORAN_PAIR, PAIR_DORORAN_TILE), pairGudrun = k.npc(GUDRUN_PAIR, PAIR_GUDRUN_TILE), manorGudrun = k.npc(GUDRUN_MANOR, MANOR_GUDRUN_TILE),
                    bard = k.npc(KJELL_BARD, KJELL_TILE), settledGunthor = k.npc(GUNTHOR_SETTLED, GUNTHOR_TILE);
            WorldObject signpost = k.object(69702, 3100, 3422, 0);
            int qp = k.questPoints();

            // ---- C: nothing before the start; the shared NPCs keep their own owners ---------------------------------------------
            k.at(3083, 3419, 0);
            visibleBefore(k, dororan, gudrun, kjell, gunthor, pairDororan, pairGudrun, bard, settledGunthor);
            k.expectForm(signpost, 69703);
            k.mark().talk(gudrun).expectLine("Can I help you, stranger?").dialogue("Goodbye.").expectStage(0).expectNoReward();
            k.talk(kjell).expectLine("Get out of here, outerlander!").dialogue("Goodbye then.").expectStage(0);
            k.at(3080, 3442, 0).talk(gunthor).expectLine("Begone, outerlander! Your kind are not welcome here!").expectStage(0);
            k.open(haakon).expectLine("I am Haakon, champion of this village.").dialogue("Er, no.").expectStage(0);
            k.at(3107, 3500, 0).open(jeffery).expectLine("Keep it quick. What do you want?");
            k.check(!k.menu().contains("I'm here about a gold ring."), "Jeffery offers no quest topic before the quest: " + k.menu());
            k.dialogue("Er, nothing.").expectStage(0);
            k.at(3157, 3434, 0).expectVisible(manorDororan, false).expectVisible(manorGudrun, false);     // the Varrock table's 2651 is the 100 form
            k.check(!quest.handlesNpc(k.p(), gudrun, 1) && !quest.handlesNpc(k.p(), gunthor, 1) && !quest.handlesNpc(k.p(), jeffery, 1), "no quest claim on the shared NPCs at stage 0");
            k.give(RING_FROM_JEFFERY, 1).item(RING_FROM_JEFFERY, "Engrave").expectMessage("Nothing interesting happens.").expectStage(0).expectItem(ENGRAVED_RING, 0);
            k.take(RING_FROM_JEFFERY);

            // ---- D: the requirement gate, Not Right Now, a walked-away answer, Accept (Quick guide: Any, 1, Any, 2, 1, Accept) -------
            k.at(3099, 3423, 0);
            k.check(k.p().getSkills().getLevelForXp(Skills.CRAFTING) < 5, "the fixture starts below Crafting 5");
            k.open(dororan).expectLine("'My heart with burdens heavy does it lie.'");
            drive(k, 1, "Yes.", 1, "Get to the point.", "There must be something you can do.");
            k.expectMenu("Accept Quest", "Not Right Now").choose("Accept Quest").expectRequirementRefusal().expectItem(LOVE_POEM, 0);
            k.level(Skills.CRAFTING, 5);
            k.open(dororan); drive(k, 2, "Maybe a bit.", 3, "What's so special about her?", "But why is this making you sad?", "Not to mention low stature.", "Not Right Now");
            k.expectStage(0).expectItem(LOVE_POEM, 0).expectNoDialogue();
            k.open(dororan); drive(k, 1, "Yes.", 1, "Get to the point.", "There must be something you can do.");
            k.walkAway().rawChoose(1).expectRejected().expectStage(0);
            k.at(3099, 3423, 0).open(dororan); drive(k, 1, "Yes.", 1, "Get to the point.", "There must be something you can do.", "Accept Quest");
            k.expectStage(STARTED).expectStatus(1).expectVarbit(QUEST_VARBIT, STARTED).expectItem(LOVE_POEM, 1);
            expectItemBox(k, "Dororan gives you a poem.");
            k.expectMenu("I have some questions.", "I'll return with a ring from Jeffery.");
            k.choose("I have some questions.").cont().choose("Why can't you go yourself?").expectLine("Jeffery asked me for advice in acting on his affections");
            drive(k, "I'll return with a ring from Jeffery.");
            k.replay().expectRejected().expectStage(STARTED).expectItem(LOVE_POEM, 1);
            k.relog().expectStage(STARTED).expectItem(LOVE_POEM, 1);

            // ---- E1: the love poem lost (Destroy) and replaced by Dororan; Jeffery without it -----------------------------------
            destroy(k, LOVE_POEM);
            k.at(3107, 3500, 0).open(jeffery).expectMenu("I'm here about a gold ring.", TOPIC);
            drive(k, "I'm here about a gold ring.", "I was hoping you would trade me a gold ring.");
            k.expectLine("Er... I meant to bring a poem as a trade, but I seem to have mislaid it. I'll go and find it.").expectStage(STARTED);
            k.at(3099, 3423, 0).fill(0).open(dororan).expectLine("I await in eagerness for a loop of lustrous grandeur.");
            drive(k); k.expectMenu("I lost the poem I was supposed to take to Jeffery.", "Where would I find one?", "I'll return with a ring from Jeffery.");
            drive(k, "I lost the poem I was supposed to take to Jeffery.");
            k.expectLine("You don't have room for the poem. Speak to Dororan again when you have room.").expectItem(LOVE_POEM, 0).unfill();
            k.equip(GOLD_RING);
            k.open(dororan); drive(k); k.expectMenu("I have this gold ring.", "I lost the poem I was supposed to take to Jeffery.", "Where would I find one?", "I'll return with a ring from Jeffery.");
            drive(k, "I have this gold ring.").expectLine("That's no use! It needs to be a ring from Jeffery, in Edgeville.");
            k.open(dororan); drive(k, "I lost the poem I was supposed to take to Jeffery.");
            expectItemBox(k, "Dororan gives you another poem.");
            k.expectLine("Try to be more careful with this one.").expectItem(LOVE_POEM, 1).expectStage(STARTED);

            // ---- E2: Jeffery (Quick guide 1,1,1,1,1); his furnace transcript still answers behind the chooser -------------------
            k.at(3107, 3500, 0).open(jeffery).expectMenu("I'm here about a gold ring.", TOPIC);
            k.dialogue(TOPIC).expectLine("Keep it quick. What do you want?").dialogue("I want to use the furnace.").expectStage(STARTED).expectItem(LOVE_POEM, 1);
            k.expectFails("stage " + RING + " before the trade", () -> k.expectStage(RING));
            k.open(jeffery); drive(k, "I'm here about a gold ring.", "I was hoping you would trade me a gold ring.", "This splendid love poem.", "Yes, he did.", "Just a plain, gold ring.");
            expectItemBox(k, "Jeffery trades you a gold ring for the poem.");
            k.expectLine("Now, leave me in peace!").expectStage(RING).expectItem(LOVE_POEM, 0).expectItem(RING_FROM_JEFFERY, 1);
            k.open(jeffery).expectMenu("Who was that love poem for?", TOPIC);
            drive(k, "Who was that love poem for?"); k.expectLine("I haven't had a chance to do anything with it yet!");
            k.relog().expectStage(RING);

            // ---- E3: the ring back to Dororan; Engrave refused before his words (wiki: "Nothing interesting happens.") ----------
            k.item(RING_FROM_JEFFERY, "Engrave").expectMessage("Nothing interesting happens.").expectStage(RING).expectItem(RING_FROM_JEFFERY, 1);
            k.at(3099, 3423, 0).open(dororan); drive(k, "What do you want me to engrave?");
            expectItemBox(k, "You show Dororan the ring from Jeffery.");
            k.expectLine("'Gudrun the Fair, Gudrun the Fiery.'").expectStage(ENGRAVE);
            drive(k, "That sounds simple enough.", "Do you have a chisel I can use?");
            expectItemBox(k, "Dororan gives you a chisel.");
            k.expectItem(CHISEL, 1);
            drive(k, "Do you have a chisel I can use?"); k.expectLine("You seem to already have one.");
            drive(k, "Okay."); k.expectNoDialogue().expectStage(ENGRAVE);
            k.open(dororan).expectLine("Is it done? Have you created a work of magnificent beauty?"); drive(k); k.expectMenu("Do you have a chisel I can use?", "Isn't a chisel a bit clumsy for that?", "Not yet.");
            drive(k, "Not yet.");
            k.relog().expectStage(ENGRAVE);

            // ---- E4: engraving: the reverse use, a vetoed chisel-on-ring, then the Quick guide's Engrave with the tool-belt chisel --
            k.use(RING_FROM_JEFFERY, CHISEL).expectMessage("You can't engrave a chisel with a ring. Maybe you should engrave the ring with the chisel.").expectStage(ENGRAVE);
            k.mark().vetoAdds(() -> k.use(CHISEL, RING_FROM_JEFFERY));
            k.expectStage(ENGRAVE).expectItem(RING_FROM_JEFFERY, 1).expectItem(ENGRAVED_RING, 0).expectXp(Skills.CRAFTING, 0);
            k.take(CHISEL).check(Native950Toolbelt.has(k.p(), CHISEL) && !k.p().getInventory().containsItem(CHISEL, 1), "only the tool belt holds a chisel");
            k.mark().item(RING_FROM_JEFFERY, "Engrave");
            drive(k); expectItemBox(k, "You engrave 'Gudrun the Fair, Gudrun the Fiery' onto the ring.");
            k.expectStage(ENGRAVED).expectItem(RING_FROM_JEFFERY, 0).expectItem(ENGRAVED_RING, 1).expectXp(Skills.CRAFTING, ENGRAVE_XP);
            k.relog().expectStage(ENGRAVED);

            // ---- E5: show Dororan (1 It's come out perfectly., 1 Of course., 1 Very well.) ---------------------------------------
            k.at(3099, 3423, 0).open(dororan); drive(k, "It's come out perfectly.");
            expectItemBox(k, "You show Dororan the engraved ring.");
            drive(k, "Of course.", "Very well."); k.expectLine("Please don't tell her I'm a dwarf just yet.").expectStage(DELIVER);
            drive(k, "Where is she?"); k.expectLine("Inside the barbarian village.");
            k.relog().expectStage(DELIVER);

            // ---- E6: Gudrun (Kjell's argument; 1 Yes., 1 This ring isn't from me!, 1 A great poet., 1 talk to your father) ------
            k.at(3082, 3416, 0).open(gudrun).expectLine("Gudrun! You caught enough fish?");
            drive(k, "Yes.", "This ring isn't from me!", "A great poet.", "So, you want me to talk to your father?");
            expectItemBox(k, "You show Gudrun the ring.");
            k.expectLine("I suppose that might work.").expectStage(FATHER).expectItem(ENGRAVED_RING, 0).expectVarbit(QUEST_VARBIT, FATHER);
            drive(k, "Where is he?"); k.expectLine("In the longhouse at the north end of the village, drinking and shouting.");
            k.open(gudrun).expectLine("If there's anything you can do to make papa see sense, please do it."); drive(k, "I'll see what I can do.");
            k.at(3099, 3423, 0).open(dororan).expectLine("Did you give Gudrun the ring? What did she think?"); drive(k);
            k.relog().expectStage(FATHER);

            // ---- E7: Gunthor (1,1,1,1,1) with Haakon's interruption ------------------------------------------------------------
            k.expectFails("stage " + REFUSED + " before Gunthor", () -> k.expectStage(REFUSED));
            k.at(3079, 3443, 0).open(gunthor).expectLine("Begone, outerlander! Your kind are not welcome here!");
            drive(k, "I need to speak with you, chieftain.", "Your daughter seeks permission to court an outerlander.", "You're barbarians.", "Please wait a moment.");
            k.expectLine("Chieftain! May I interrupt?").expectLine("We are not friends, you and I! We are not allies!").expectStage(REFUSED);
            drive(k, "I'd like to see him try."); k.expectLine("Come here and say that to my face, outerlander!");
            k.open(gunthor).expectLine("Run back to Gudrun and tell her to remember her forefathers!"); drive(k, "I'm going!");
            k.expectStage(REFUSED);
            k.relog().expectStage(REFUSED);

            // ---- E8: Gudrun again (2 What should we do now?) ------------------------------------------------------------------
            k.at(3082, 3416, 0).open(gudrun).expectLine("What did he say?"); drive(k, "What should we do now?");
            k.expectLine("I don't know. Maybe your mystery man has some ideas.").expectStage(ASK_DORORAN);
            k.open(gudrun).expectLine("If there's anything you can do to make papa see sense, please do it.").dialogue();
            k.relog().expectStage(ASK_DORORAN);

            // ---- E9: Dororan's idea and the poem (1 No, she liked the ring., 2 What are we going to do?, then the word game) --------
            k.at(3099, 3423, 0).open(dororan); drive(k, "No, she liked the ring.", "What are we going to do?");
            k.expectLine("The screen fades out and in.").expectStage(POEM_1);
            drive(k, "I'm sure that's not true.");
            gap(k, 0, true);
            k.expectStage(POEM_2).expectLine("'And from his righteous purpose never <col=0000ff>stray</col>.'");
            k.relog().expectStage(POEM_2);                                          // a relog in the middle of the poem keeps the word
            k.at(3099, 3423, 0).open(dororan).expectLine("The poem still isn't finished, though.");
            drive(k); gap(k, 1, true);
            k.expectStage(POEM_3).expectLine("'But long is gone the author of that <col=0000ff>threat</col>.'");
            gap(k, 2, true);
            expectItemBox(k, "Dororan gives you the poem.");
            k.expectStage(POEM).expectItem(POEM_ITEM, 1).expectLine("'Who then, in face of madness, <col=0000ff>swept to war</col>.'");
            drive(k, "I'll get right on it.");
            k.item(POEM_ITEM, "Read"); drive(k); k.expectLine("Our people dwelt on mountains steeped in lore,");
            destroy(k, POEM_ITEM);
            k.open(dororan).expectLine("Er, I lost the poem."); drive(k); expectItemBox(k, "Dororan gives you another draft of the poem.");
            k.expectItem(POEM_ITEM, 1).expectStage(POEM);
            k.relog().expectStage(POEM);

            // ---- E10: the poem to Gudrun; the recital scene (Any x5), interrupted by a relog, then resumed ------------------------
            k.expectFails("stage " + SETTLED + " before the recital", () -> k.expectStage(SETTLED));
            k.at(3082, 3416, 0).open(gudrun).expectLine("What have you got there?");
            int frames = k.f.frames.size();
            drive(k);
            expectItemBox(k, "You show Gudrun the poem.");
            drive(k, "They're just starting.");
            k.expectStage(RECITAL).expectItem(POEM_ITEM, 0).expectLine("You and Dororan listen in at the longhall door.");
            k.check(Native950QuestScene.active(k.p()), "the recital runs inside the quest scene");
            k.check(frames(k, frames, ServerPacket.CAM_MOVETO) == 1 && frames(k, frames, ServerPacket.CAM_LOOKAT) == 1, "the scene moved the camera to the longhall");
            k.relog().expectStage(RECITAL);                                          // logging out mid-scene: the stage keeps the poem with Gudrun
            k.check(!Native950QuestScene.active(k.p()), "no scene survives the relog");
            k.at(3082, 3416, 0).open(gudrun).expectLine("Are you ready for the recital?");
            frames = k.f.frames.size();
            drive(k, "Yes.", "You're late.", "You're so pessimistic.", "Don't be silly.", "Now you're just being ridiculous.", "You're doomed.");
            k.expectLine("GUNNAR'S GROUND!").expectLine("Gudrun hugs Dororan.").expectStage(SETTLED);
            k.check(Native950MusicPlayer.isUnlocked(k.p(), Native950QuestPresentation.trackId("Gunnarsgrunn")), "the Gunnarsgrunn track is unlocked by the recital");
            k.check(!Native950QuestScene.active(k.p()), "the scene ends with the recital");
            k.check(frames(k, frames, ServerPacket.CAM_MOVETO) == 3 && frames(k, frames, ServerPacket.CAM_RESET) == 1, "three camera shots and one reset");
            settledVars(k);
            k.at(3083, 3419, 0).expectVisible(gudrun, false).expectVisible(kjell, false).expectVisible(pairDororan, true)
                    .expectVisible(pairGudrun, true).expectVisible(bard, true);
            k.at(3097, 3424, 0).expectVisible(dororan, false);
            k.at(3080, 3442, 0).expectVisible(gunthor, false).expectVisible(settledGunthor, true);
            Native950QuestTestFixture other = k.viewer("ggviewer", 3083, 3419, 0);                 // a player who has not started sees the old village
            k.expectNpcVisible(other, gudrun, true).expectNpcVisible(other, pairGudrun, false).expectNpcVisible(other, bard, false).expectNpcVisible(other, kjell, true);
            k.relog().expectStage(SETTLED);
            settledVars(k);

            // ---- E11: talk to Gudrun again: a full backpack waits (transcript), then the completion ---------------------------
            k.at(3082, 3416, 0).fill(1).mark().open(pairGudrun); drive(k, "I'll see you soon.");
            k.expectLine("You don't have room for the two reward items. Speak to Gudrun or Dororan again when you have room.").expectStage(SETTLED).expectNoReward();
            k.unfill().mark().open(pairGudrun).expectLine("Papa was so impressed by Dororan's poem, he's made him the village poet!");
            drive(k, "I'll consider dropping in.");
            k.expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectCompleted(qp, REWARD_LINES);
            k.expectItem(SWANKY_BOOTS, 1).expectItem(LAMP, 1).expectXp(Skills.CRAFTING, REWARD_XP);
            completeVars(k);
            k.expectForm(signpost, 69704);
            k.at(3083, 3419, 0).expectVisible(pairDororan, false).expectVisible(pairGudrun, false).expectVisible(bard, true);
            k.relog().expectVar(1297, qp + 5);
            completeVars(k);

            // ---- I/J: the lamp, the manor, post-quest owners ----------------------------------------------------------------
            k.mark().item(LAMP, "Rub").check(k.menu().contains("Crafting") && !k.menu().contains("Attack"), "the lamp offers the skills at level 5 or above: " + k.menu());
            k.choose("Crafting").expectMessage("The lamp grants you 200 Crafting XP.").expectItem(LAMP, 0).expectXp(Skills.CRAFTING, LAMP_XP);
            k.at(3157, 3434, 0).expectVisible(manorDororan, true).expectVisible(manorGudrun, true);
            k.mark().open(manorDororan).expectLine("Come in, my friend, come in!");
            drive(k, "What is it?", "What's the first piece?", "Engrave the bracelet.");
            expectItemBox(k, "You need a Crafting level of at least 42 to engrave the ruby bracelet.");
            k.expectLine("That's a shame. Maybe you can try again another time.").expectXp(Skills.CRAFTING, 0).expectVarbit(JEWEL_VARBIT, 0);
            k.open(manorDororan); drive(k, "What is it?", "What's the first piece?", "Don't engrave the bracelet.");
            k.expectVarbit(JEWEL_VARBIT, BRACELET_DECLINED);
            k.level(Skills.CRAFTING, 42).mark().open(manorDororan).expectLine("Do you want to try engraving the ruby bracelet again?");
            drive(k, "What do you want engraved on it?", "Engrave the bracelet.");
            expectItemBox(k, "You carefully engrave 'With beauty blessed' onto the ruby bracelet.");
            k.expectXp(Skills.CRAFTING, 2000).expectVarbit(JEWEL_VARBIT, BRACELET_DONE);
            k.level(Skills.CRAFTING, 72).mark().open(manorDororan).expectLine("I have another piece of jewellery to engrave.");
            drive(k, "What's this one?", "Engrave the necklace."); expectItemBox(k, "You skilfully engrave 'Gudrun' onto the dragonstone necklace.");
            k.expectXp(Skills.CRAFTING, 10000).expectVarbit(JEWEL_VARBIT, NECKLACE_DONE);
            k.check(!Native950Achievements.complete(k.p(), 2163), "Gunning for Jewellery is not complete before the amulet");
            k.level(Skills.CRAFTING, 90).mark().open(manorDororan).expectLine("I have one last piece of jewellery to engrave.");
            drive(k, "What is it?", "Engrave the amulet."); expectItemBox(k, "You expertly engrave 'The most beautiful girl in the room' onto the onyx amulet.");
            k.expectXp(Skills.CRAFTING, 20000).expectVarbit(JEWEL_VARBIT, AMULET_DONE);
            k.check(Native950Achievements.complete(k.p(), 2163), "Gunning for Jewellery (achievement 2163) reads varbit 9195 = 6");
            k.relog().expectVarbit(JEWEL_VARBIT, AMULET_DONE);
            // the boots: destroyed, then reclaimed (one of eleven free pairs); the poem copy and its Read
            destroy(k, SWANKY_BOOTS);
            k.at(3157, 3434, 0).open(manorDororan).expectLine("Thanks so much for everything you've done for us!");
            drive(k, "I seem to have mislaid my swanky boots."); expectItemBox(k, "Dororan gives you some more boots.");
            k.expectItem(SWANKY_BOOTS, 1).expectStage(COMPLETE, (6 << JEWEL_SHIFT) | 1 | Native950QuestRewards.DELIVERED);
            k.open(manorDororan); drive(k, "I'd like to see the poem you wrote for Gunthor."); expectItemBox(k, "Dororan gives you a copy of the poem.");
            k.expectItem(POEM_COPY, 1).item(POEM_COPY, "Read"); drive(k); k.expectLine("Now let these freemen from this conflict cease");
            k.open(manorDororan); k.check(!k.menu().contains("I seem to have mislaid my swanky boots."), "no boots offered while a pair is owned"); drive(k, "Goodbye.");
            // eleven pairs used: the ruby ring trade
            k.stage(COMPLETE, (6 << JEWEL_SHIFT) | MAX_FREE_BOOTS | Native950QuestRewards.DELIVERED);
            destroy(k, SWANKY_BOOTS);
            k.give(RUBY_RING, 1).open(manorDororan); drive(k, "I seem to have mislaid my swanky boots.");
            k.expectLine("You've exhausted my supply of boots!").expectMenu("Here's a ruby ring.", "No thanks.");
            drive(k, "Here's a ruby ring."); expectItemBox(k, "You trade Dororan a ruby ring for the boots.");
            k.expectItem(RUBY_RING, 0).expectItem(SWANKY_BOOTS, 1);
            k.at(3161, 3434, 0).open(manorGudrun).expectLine("Hello!"); drive(k, "I want to ask you something.", "Did you like your present?");
            k.expectLine("I love my new onyx amulet!");
            k.at(3080, 3415, 0).open(bard); drive(k, "Having trouble there?", "Maybe you should take some lessons.");
            k.expectLine("Blast!").expectLine("Get out of here!");
            k.at(3080, 3442, 0).talk(settledGunthor).expectLine("Welcome back, outerlander. Eat, drink, but do not trouble me with questions.");
            k.check(!quest.handlesNpc(k.p(), settledGunthor, 1), "after the quest Gunthor is his transcript's only");
            k.at(3107, 3500, 0).check(!quest.handlesNpc(k.p(), jeffery, 1), "after the quest Jeffery is his transcript's only");
            k.open(jeffery).expectLine("Keep it quick. What do you want?").dialogue("Er, nothing.");

            // ---- H: a vetoed completion is owed, survives a relog and is claimed once at the manor --------------------------------
            k.take(SWANKY_BOOTS).take(POEM_COPY);
            k.stage(SETTLED, 0);
            k.at(3082, 3416, 0).mark().vetoAdds(() -> { k.open(pairGudrun); drive(k, "I'll see you soon."); });
            k.expectStage(COMPLETE, 0).expectItem(SWANKY_BOOTS, 0).expectItem(LAMP, 0).expectXp(Skills.CRAFTING, 0);
            k.button(Native950QuestCompletion.INTERFACE, Native950QuestCompletion.CONTINUE, 1, -1, -1).check(!Native950QuestCompletion.isOpen(k.p()), "the second completion screen closes");
            k.check(Native950QuestRewards.owed(k.p(), quest), "the vetoed completion owes its rewards");
            k.relog().expectStage(COMPLETE, 0);
            k.at(3157, 3434, 0).mark().open(manorDororan); drive(k);
            k.expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectItem(SWANKY_BOOTS, 1).expectItem(LAMP, 1).expectXp(Skills.CRAFTING, REWARD_XP);
            k.mark().open(manorDororan).expectLine("Come in, my friend, come in!"); drive(k, "I don't have time right now."); k.expectNoReward();

            // ---- K: malformed rows --------------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{7, 0}, new int[]{STARTED, 1}, new int[]{SETTLED, 2}, new int[]{COMPLETE, 12}, new int[]{COMPLETE, 7 << JEWEL_SHIFT},
                    new int[]{COMPLETE, 1 << 8});
            k.summary("every Quick-guide step through real inputs (Jeffery's chooser, Engrave with the tool-belt chisel, Gunthor, the poem game, the recital scene), "
                    + "the per-viewer village and manor, the completion and give-or-pend, the lamp, Dororan's jewellery and achievement 2163, the shared owners");
        });
    }

    // ---- helpers ----------------------------------------------------------------------------------------------------------
    static void visibleBefore(Native950QuestAcceptanceKit k, NPC dororan, NPC gudrun, NPC kjell, NPC gunthor, NPC pairDororan, NPC pairGudrun, NPC bard, NPC settledGunthor) {
        k.expectVisible(gudrun, true).expectVisible(kjell, true).expectVisible(pairDororan, false).expectVisible(pairGudrun, false).expectVisible(bard, false);
        k.at(3097, 3424, 0).expectVisible(dororan, true);
        k.at(3080, 3442, 0).expectVisible(gunthor, true).expectVisible(settledGunthor, false);
        k.at(3083, 3419, 0);
    }
    static void settledVars(Native950QuestAcceptanceKit k) {
        k.expectVarbit(QUEST_VARBIT, SETTLED).expectVarbit(SETTLED_VARBIT, 1).expectVarbit(GATE_DORORAN_VARBIT, 1).expectVarbit(VILLAGE_GUDRUN_VARBIT, 1)
                .expectVarbit(PAIR_DORORAN_VARBIT, 1).expectVarbit(PAIR_GUDRUN_VARBIT, 1).expectVarbit(MANOR_DORORAN_VARBIT, 0).expectVarbit(MANOR_GUDRUN_VARBIT, 0);
    }
    static void completeVars(Native950QuestAcceptanceKit k) {
        k.expectVarbit(QUEST_VARBIT, COMPLETE).expectVarbit(SETTLED_VARBIT, 1).expectVarbit(GATE_DORORAN_VARBIT, 1).expectVarbit(VILLAGE_GUDRUN_VARBIT, 1)
                .expectVarbit(PAIR_DORORAN_VARBIT, 0).expectVarbit(PAIR_GUDRUN_VARBIT, 0).expectVarbit(MANOR_DORORAN_VARBIT, 1).expectVarbit(MANOR_GUDRUN_VARBIT, 1);
    }
    /**
     * One gap of the poem game through the real menus: optionally a wrong word first (Dororan's hint for its category), then
     * "More words" until the right word is offered, then the right word; continues to the next menu.
     */
    static void gap(Native950QuestAcceptanceKit k, int gap, boolean wrongFirst) {
        String right = Native950QGunnarsGroundDialogue.label(Native950QGunnarsGroundDialogue.RIGHT[gap]);
        boolean tried = !wrongFirst; int more = 0;
        for (int i = 0; i < 60; i++) {
            List<String> m = k.menu();
            k.check(k.f.dialogue() == 1188 && m.size() == 5 && Native950QGunnarsGroundDialogue.MORE.equals(m.get(4)), "the word menu offers four words and More words: " + m);
            if (!tried) {
                String wrong = m.get(0).equals(right) ? m.get(1) : m.get(0);
                int c = Native950QGunnarsGroundDialogue.category(gap, wrong.substring(0, wrong.length() - 1));
                k.choose(wrong).expectLine(Native950QGunnarsGroundDialogue.HINTS[gap][c]).cont();
                tried = true; continue;
            }
            if (m.contains(right)) { k.choose(right); drive(k); return; }
            k.choose(Native950QGunnarsGroundDialogue.MORE); more++;
        }
        throw new AssertionError("the right word " + right + " was never offered");
    }
    /** Continues every page (item boxes through the fixture's encrypted 1189:20) and answers each menu with the next choice. */
    static Native950QuestAcceptanceKit drive(Native950QuestAcceptanceKit k, Object... choices) {
        int used = 0;
        for (int guard = 0; guard < 400 && k.conversing(); guard++) {
            int face = k.f.dialogue();
            if (face == 1189) { itemBox(k); continue; }
            if (face == 1188) { if (used == choices.length) break; k.choose(choices[used++]); continue; }
            if (face == 1184 || face == 1191 || face == 1186) { k.cont(); continue; }
            break;
        }
        return k.check(used == choices.length, "all " + choices.length + " choices were offered, used " + used + " (menu " + k.menu() + ")");
    }
    private static void itemBox(Native950QuestAcceptanceKit k) {
        ITEM_BOXES.add(k.f.text(1189, 3));
        k.f.cont();
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.DialogueClickAction && ((Native950Actions.DialogueClickAction) a).interfaceId() == 1189
                && ((Native950Actions.DialogueClickAction) a).componentId() == 20 && ((Native950Actions.DialogueClickAction) a).slot() == -1,
                "the item box Continue decodes as dialogue click 1189:20 slot -1, got " + a);
    }
    private static void expectItemBox(Native950QuestAcceptanceKit k, String text) {
        k.check(!ITEM_BOXES.isEmpty() && text.equals(ITEM_BOXES.get(ITEM_BOXES.size() - 1)), "item box '" + text + "', got " + ITEM_BOXES);
    }
    /** The item's real Destroy option and the 1183 confirmation (how a player loses a quest item). */
    private static void destroy(Native950QuestAcceptanceKit k, int id) {
        k.item(id, "Destroy").respond(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.YES, -1).tick(2).expectItem(id, 0);
    }
    static int frames(Native950QuestAcceptanceKit k, int from, ServerPacket kind) {
        int n = 0; for (int i = from; i < k.f.frames.size(); i++) if (k.f.frames.get(i).kind == kind) n++; return n;
    }
}
