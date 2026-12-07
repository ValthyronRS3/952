package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import static com.rs.game.player.client.Native950QJunglePotion.*;

/**
 * Jungle Potion start to finish through {@link Native950QuestAcceptanceKit}, in the wiki Quick guide's order: Trufitus's
 * start conversation (every branch of Transcript:Jungle Potion's opening, Not Right Now, the Herblore 3 gate, Accept), the
 * five herbs (search before and after being asked, a full backpack, the found stage, cleaning with its level and its
 * quest gate, grimy/missing herbs refused, the clue, the hand-over and a veto), the Pothole Dungeon (entrance menu both
 * ways, a jogre killed through native combat, the rogue's purse only from the walls, a picked wall regrowing, the hand
 * holds), the interrupted reward with a full backpack, completion, the lamp, post-quest Trufitus and Imiago, the herb
 * collection, and malformed rows.
 */
public final class Native950QJunglePotionAcceptance {
    /** Skills.addXp's server rate for a non-combat skill (levelXpMultiplier): production XP arrives multiplied; lamps do not. */
    static final double SERVER_RATE = 1.0; // native play is 1x (exact wiki XP)
    /** The item box (1189): its text on 1189:3, answered with its own Continue 1189:20 (opcode 101, slot -1). */
    static void itemBox(Native950QuestAcceptanceKit k, String text) {
        k.expectFace(Native950Dialogues.ITEM_BOX).expectText(Native950Dialogues.ITEM_BOX, 3, text).respond(Native950Dialogues.ITEM_BOX, 20, -1);
    }

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Jungle Potion", KEY, new WorldTile(2808, 3086, 0), k -> {
            Native950QJunglePotion quest = (Native950QJunglePotion) Native950QuestRegistry.implementation(KEY);
            final int DELIVERED = Native950QuestRewards.DELIVERED;

            // ---- A/B: pins ran in main(); the Pothole Dungeon jogres placed once; Trufitus and Imiago already stand ------------
            k.populate(r -> Native950QuestSpawns.ensure(quest, r), 12, HAND_HOLDS_TILE);
            WorldTile[] villagerTiles = new WorldTile[VILLAGERS];
            for (int i = 0; i < VILLAGERS; i++) villagerTiles[i] = new WorldTile(VILLAGER_TILES[i][0], VILLAGER_TILES[i][1], VILLAGER_TILES[i][2]);
            k.liveWorld(TRUFITUS_TILE, IMIAGO_TILE, HAND_HOLDS_TILE, villagerTiles[5], villagerTiles[8]);   // regions 11056, 11055 (Gabooty), 11312 (Murcaily)
            k.expectPlacedOnce(TRUFITUS, TRUFITUS_TILE).expectPlacedOnce(IMIAGO, IMIAGO_TILE);
            for (Native950QuestSpawns.Spawn s : quest.spawns()) k.expectPlacedOnce(s.npcId, s.tile);
            // the ten villagers (children of multi-NPCs 2504-2531) already stand in the city tables: used, never placed again
            NPC[] villagers = new NPC[VILLAGERS];
            for (int i = 0; i < VILLAGERS; i++) { k.expectPlacedOnce(villagerChild(i, 1), villagerTiles[i]); villagers[i] = k.npc(villagerChild(i, 1), villagerTiles[i]); }
            NPC trufitus = k.npc(TRUFITUS, TRUFITUS_TILE), imiago = k.npc(IMIAGO, IMIAGO_TILE), jogre = k.npc(JOGRE, 2826, 9517, 0);
            WorldObject vine = k.object(VINE, 2759, 3043, 0), palm = k.object(PALM, 2873, 3116, 0), earth = k.object(SCORCHED_EARTH, 2789, 3047, 0),
                    rock = k.object(ROCK, 2850, 3035, 0), rocks = k.object(CAVE_ROCKS, 2824, 3118, 0), holds = k.object(HAND_HOLDS, 2827, 9522, 0),
                    wall = k.object(FUNGUS_WALL, 2847, 9510, 0);
            int qp = k.questPoints();
            k.level(Skills.HERBLORE, 1);

            // ---- C: nothing before the start ----------------------------------------------------------------------------------
            k.mark().object(vine, "Search").expectMessage("Unfortunately, you find nothing of interest.").expectItem(GRIMY_SNAKE_WEED, 0).expectStage(0).expectNoReward();
            k.object(earth, "Search").expectMessage("You find nothing of significance.").expectItem(GRIMY_SITO_FOIL, 0);
            k.object(wall, "Search").expectMessage("Unfortunately, you find nothing of interest.").expectItem(GRIMY_ROGUES_PURSE, 0).expectStage(0);
            k.at(2796, 3101, 0).expectVisible(imiago, false);                              // multi-NPC 871 hides him below varp 2484 = 12
            // "They have returned to the jungle": varp 3139 = 0 hides the ten villagers (Gabooty's stores, Rionasta's parcels) from a stage-0 player beside each
            for (int i = 0; i < VILLAGERS; i++) k.at(villagerTiles[i].getX(), villagerTiles[i].getY() + 1, villagerTiles[i].getPlane()).expectVisible(villagers[i], false);
            k.talk(trufitus, "Goodbye.").expectTranscript("npc: Greetings, bwana! <br>I am Trufitus Shakaya of the Tai Bwo Wannai village.",
                    "npc: Welcome to our humble village.", "menu: Select an Option | What does 'bwana' mean? | Tai Bwo Wannai? What does that mean? | It's a nice village, but where is everyone? | Goodbye.")
                    .expectNoDialogue().expectStage(0);

            // ---- D: every branch of the opening, Not Right Now, the Herblore 3 gate, Accept ------------------------------------
            k.talk(trufitus, "What does 'bwana' mean?", "Yes, of course I do.", "I am sorry, but I am very busy.")
                    .expectTranscript("npc: It means 'friend', gracious sir.", "npc: And friends come in peace. <br>I assume that you come in peace?",
                            "npc: Well, that is good news, as I may have a proposition for you.", "npc: Very well, then. May your journeys bring you much joy.")
                    .expectNoDialogue().expectStage(0);
            k.talk(trufitus, "What does 'bwana' mean?", "What does a warrior like me know about peace?")
                    .expectTranscript("npc: When you grow weary of violence", "npc: For now, I must attend to the plight of my people. Please excuse me.").expectNoDialogue();
            k.talk(trufitus, "What does 'bwana' mean?", "Yes, of course I do.", "A proposition, eh? Sounds interesting.")
                    .expectTranscript("npc: I hoped you would think so.", "npc: They have returned to the jungle", "npc: You can help me by collecting some herbs that I need.",
                            "npc: I need to make a special brew!").expectMenu("Accept Quest", "Not Right Now");
            k.choose("Not Right Now").dialogue().expectTranscript("me: Hmm, sounds difficult.<br> I don't know if I am ready for the challenge.",
                    "npc: Very well, bwana. <br>Perhaps once day you will return to me, invigorated and ready to take up the challenge.").expectNoDialogue().expectStage(0);
            k.talk(trufitus, "Tai Bwo Wannai? What does that mean?", "I am sorry, but I am very busy.")
                    .expectTranscript("npc: It means 'small clearing in the jungle', but it is now the name of our village.", "me: It's a nice village, but where is everyone?",
                            "npc: My people are afraid to stay in the village.", "npc: You may be able to help with this.", "npc: Very well, then.").expectStage(0);
            k.talk(trufitus, "It's a nice village, but where is everyone?", "Me? How can I help?", "Accept Quest").expectRequirementRefusal().expectNoDialogue();
            k.level(Skills.HERBLORE, 3);
            k.talk(trufitus, "It's a nice village, but where is everyone?", "Me? How can I help?").expectMenu("Accept Quest", "Not Right Now");
            k.walkAway();                                                                        // G: Accept after walking away
            k.expectFails("an Accept sent after walking away starts the quest", () -> k.rawChoose(1).expectStage(STARTED));
            k.expectRejected().expectStage(0);
            k.talk(trufitus, "It's a nice village, but where is everyone?", "Me? How can I help?", "Accept Quest")
                    .expectTranscript("me: Me? How can I help?", "npc: I need to make a special brew!", "menu: Jungle Potion | Accept Quest | Not Right Now",
                            "me: It sounds like just the challenge for me. <br>And it would make a nice break from killing things!", "npc: That is excellent, bwana!",
                            "npc: The first herb that you need to gather is called 'snake weed'.").expectStage(STARTED).expectStatus(1).expectNoDialogue();
            k.replay().expectRejected().expectStage(STARTED);                                   // G: a replayed page answer
            k.relog();

            // ---- 1. snake weed: marshy jungle vine south-west ---------------------------------------------------------------------
            k.expectFails("the snake weed hand-over before a vine is searched", () -> k.talk(trufitus, "Of course!").expectStage(ARDRIGAL));
            k.choose("Farewell.").expectTranscript("npc: Greetings, bwana.<br> Do you have the snake weed?",
                    "menu: Select an Option | Of course! | What's the clue again? | Farewell.", "npc: Please don't try to deceive me. <br>I really need that snake weed if I am to make this potion.",
                    "menu: Select an Option | Of course! | What's the clue again? | Farewell.").expectNoDialogue().expectStage(STARTED);
            k.expectFails("a palm searched before Trufitus asks for ardrigal", () -> k.object(palm, "Search").expectItem(GRIMY_ARDRIGAL, 1));
            k.expectMessage("You find nothing of significance.").expectItem(GRIMY_ARDRIGAL, 0).expectStage(STARTED);
            k.fill(0).object(vine, "Search").expectMessage("You search the vine...");
            itemBox(k, "You find a herb, but have no place to store it in your inventory.");
            k.expectNoDialogue().expectItem(GRIMY_SNAKE_WEED, 0).expectStage(STARTED).unfill();
            k.object(vine, "Search").expectMessage("You search the vine...");
            itemBox(k, "You find a grimy herb.");
            k.expectNoDialogue().expectItem(GRIMY_SNAKE_WEED, 1).expectStage(SNAKE_WEED_FOUND);
            k.object(vine, "Search"); itemBox(k, "You find a grimy herb.");                    // "Take three if you intend to do Legends' Quest ..."
            k.expectItem(GRIMY_SNAKE_WEED, 2).expectStage(SNAKE_WEED_FOUND);
            k.relog();
            k.talk(trufitus, "Of course!").expectLine("I don't recognise that grimy herb, bwana.").expectNoDialogue().expectStage(SNAKE_WEED_FOUND).expectItem(GRIMY_SNAKE_WEED, 2);
            k.mark().use(GRIMY_SNAKE_WEED, trufitus).dialogue().expectMessage(HAND_OVER).expectTranscript("npc: " + NO_USE)   // Transcript:Trufitus "Other items"
                    .expectNoDialogue().expectItem(GRIMY_SNAKE_WEED, 2).expectStage(SNAKE_WEED_FOUND).expectNoReward();
            k.give(GRIMY_ARDRIGAL, 1).mark();                                                   // client script 7163: ardrigal needs varp 2484 >= 3
            k.expectFails("ardrigal cleaned before Trufitus asks for it", () -> k.item(GRIMY_ARDRIGAL, "Clean").expectItem(CLEAN_ARDRIGAL, 1));
            k.expectMessage(CLEAN_REFUSAL).expectItem(GRIMY_ARDRIGAL, 1).expectItem(CLEAN_ARDRIGAL, 0).expectXp(Skills.HERBLORE, 0).take(GRIMY_ARDRIGAL);
            k.level(Skills.HERBLORE, 2).mark().item(GRIMY_SNAKE_WEED, "Clean").expectMessage("You need level 3 in Herblore to make Clean snake weed.")
                    .expectItem(GRIMY_SNAKE_WEED, 2).expectItem(CLEAN_SNAKE_WEED, 0).expectXp(Skills.HERBLORE, 0);
            k.level(Skills.HERBLORE, 3).mark().item(GRIMY_SNAKE_WEED, "Clean").expectItem(CLEAN_SNAKE_WEED, 1).expectItem(GRIMY_SNAKE_WEED, 1)
                    .expectXp(Skills.HERBLORE, CLEAN_XP_TENTHS / 10.0 * SERVER_RATE);        // the record's 2.5 XP through Skills.addXp
            k.talk(trufitus, "What's the clue again?").expectTranscript("npc: The first herb that you need to gather is called 'snake weed'.",
                    "npc: I really need that snake weed if I am to make this potion.").expectNoDialogue();
            k.vetoDeletes(() -> k.talk(trufitus, "Of course!"));                                 // H: a vetoed hand-over keeps the herb and the stage
            k.expectNoDialogue().expectStage(SNAKE_WEED_FOUND).expectItem(CLEAN_SNAKE_WEED, 1);
            k.talk(trufitus, "Of course!");
            itemBox(k, "You give the snake weed to Trufitus.");
            k.replay().expectRejected().expectStage(ARDRIGAL).expectItem(CLEAN_SNAKE_WEED, 0);  // G: "Of course!" replayed under the thanks
            k.dialogue().expectTranscript("npc: Great! You have the snake weed. Many thanks.", "npc: The next herb is called 'ardrigal'.",
                    "npc: To the north-east you will find a small peninsula.").expectNoDialogue().expectStage(ARDRIGAL);
            k.relog();

            // ---- 2. ardrigal: palm trees on the peninsula north-east ------------------------------------------------------------
            k.expectFails("the sito foil hand-over without searching a palm", () -> k.talk(trufitus, "Of course!").expectStage(SITO_FOIL));
            k.expectNoDialogue().expectStage(ARDRIGAL).expectLine("Please don't try to deceive me. <br>I really need that ardrigal if I am to make this potion.");
            k.object(palm, "Search").expectMessage("You search the palm...");
            itemBox(k, "You find a grimy herb.");
            k.expectItem(GRIMY_ARDRIGAL, 1).expectStage(ARDRIGAL_FOUND);
            k.item(GRIMY_ARDRIGAL, "Clean").expectItem(CLEAN_ARDRIGAL, 1).expectItem(GRIMY_ARDRIGAL, 0);
            k.relog();
            k.talk(trufitus, "What's the clue again?").expectTranscript("npc: Have you brought the ardrigal herb?", "npc: The next herb is called 'ardrigal'.",
                    "npc: To the north-east you will find a small peninsula.", "npc: That is where you should search for it.").expectMenu("Of course!", "What's the clue again?", "Farewell.");
            k.choose("Of course!");
            itemBox(k, "You give the ardrigal to Trufitus.");
            k.dialogue().expectTranscript("npc: Ardrigal! Wonderful. <br>You are doing well, bwana.", "npc: Now I want you to find a herb called 'sito foil'")
                    .expectNoDialogue().expectStage(SITO_FOIL).expectItem(CLEAN_ARDRIGAL, 0);
            k.relog();

            // ---- 3. sito foil: scorched earth south of the village -----------------------------------------------------------------
            k.talk(trufitus, "Of course!").expectLine("Please don't try to deceive me. <br>I really need that sito foil if I am to make this potion.").expectNoDialogue();
            k.object(earth, "Search").expectMessage("You search the scorched earth...");
            itemBox(k, "You find a grimy herb.");
            k.expectItem(GRIMY_SITO_FOIL, 1).expectStage(SITO_FOIL_FOUND).item(GRIMY_SITO_FOIL, "Clean").expectItem(CLEAN_SITO_FOIL, 1);
            k.relog();
            k.talk(trufitus, "What's the clue again?", "Of course!").expectLine("it grows best where the ground has been blackened by the living flame.");
            itemBox(k, "You give the sito foil to Trufitus.");
            k.dialogue().expectTranscript("npc: Well done, bwana. <br>Just two more herbs to collect.", "npc: The next herb is called 'volencia moss'.",
                    "npc: Volencia moss prefers rocks of high metal content").expectNoDialogue().expectStage(VOLENCIA_MOSS).expectItem(CLEAN_SITO_FOIL, 0);
            k.relog();

            // ---- 4. volencia moss: the rocks of the mine south-east ------------------------------------------------------------------
            k.expectFails("the volencia moss hand-over before a rock is searched", () -> k.talk(trufitus, "Of course!").expectStage(ROGUES_PURSE));
            k.expectLine("Please don't try to deceive me. <br>I really need that volencia moss if I am to make this potion.").expectNoDialogue().expectStage(VOLENCIA_MOSS);
            k.expectFails("a cavern wall searched before Trufitus asks for rogue's purse", () -> k.object(wall, "Search").expectItem(GRIMY_ROGUES_PURSE, 1));
            k.expectMessage("Unfortunately, you find nothing of interest.").expectItem(GRIMY_ROGUES_PURSE, 0).expectStage(VOLENCIA_MOSS);
            k.object(rock, "Search").expectMessage("You search the rock...");
            itemBox(k, "You find a grimy herb.");
            k.expectItem(GRIMY_VOLENCIA_MOSS, 1).expectStage(VOLENCIA_MOSS_FOUND).item(GRIMY_VOLENCIA_MOSS, "Clean").expectItem(CLEAN_VOLENCIA_MOSS, 1);
            k.relog();
            k.talk(trufitus, "Of course!");
            itemBox(k, "You give the volencia moss to Trufitus.");
            k.dialogue().expectTranscript("npc: Ah, volencia moss. Beautiful.", "npc: This herb is the most difficult to find", "npc: It is called 'rogue's purse'",
                    "npc: A secret entrance to the pothole caverns").expectNoDialogue().expectStage(ROGUES_PURSE).expectItem(CLEAN_VOLENCIA_MOSS, 0);
            k.relog();

            // ---- 5. rogue's purse: the Pothole Dungeon --------------------------------------------------------------------------------
            k.give(CLEAN_ROGUES_PURSE, 1);                                                          // wiki: "It must be from the walls" (proof: a searched wall, stage 10)
            k.expectFails("a rogue's purse handed over before any cavern wall is searched", () -> k.talk(trufitus, "Of course!").expectStage(HERBS_RETURNED));
            k.expectLine("Please don't try to deceive me. <br>I really need that rogue's purse if I am to make this potion.").expectStage(ROGUES_PURSE).expectItem(CLEAN_ROGUES_PURSE, 1);
            k.take(CLEAN_ROGUES_PURSE);
            k.object(rocks, "Search").dialogue("No, thanks.").expectTranscript("box: <p=1>You search the rocks and find an entrance into some caves.",
                    "menu: Would you like to enter the caves? | Yes, I'll enter the cave. | No, thanks.", "box: <p=1>You decide to stay where you are!").expectNoDialogue();
            k.tick(2).check(k.p().getY() < 6400, "still on the surface after 'No, thanks.', at " + k.p());
            k.object(rocks, "Search").dialogue("Yes, I'll enter the cave.").expectLine("You decide to enter the caves. <br>You climb down several steep rock faces into the cavern below.").tick(2);
            k.check(DUNGEON_ARRIVAL.matches(k.p()), "entered the Pothole Dungeon at " + DUNGEON_ARRIVAL + ", at " + k.p());
            k.giveSkills(Skills.ATTACK, 99, Skills.STRENGTH, 99, Skills.DEFENCE, 99);
            k.kill(jogre).expectStage(ROGUES_PURSE);                                               // optional: "It's a Jungle Ogre"
            k.object(wall, "Search").expectMessage("You search the wall...");
            itemBox(k, "You find a grimy herb.");
            k.expectItem(GRIMY_ROGUES_PURSE, 1).expectStage(ROGUES_PURSE_FOUND);
            WorldObject pattern = k.object(FUNGUS_PATTERN, wall.getX(), wall.getY(), wall.getPlane());      // the picked wall is a fungus pattern
            // what a 950 client is sent: the live session's object view (Native950Session.objects) projects the region change
            java.util.List<com.rs.network.protocol.modern950.Native950Packets.Packet> locs = new java.util.ArrayList<>();
            Native950ObjectsView objects = new Native950ObjectsView(Thread.currentThread(), locs::add);
            objects.refresh(k.p());
            byte[] patternAdd = com.rs.network.protocol.modern950.Native950Packets.objectAdd(FUNGUS_PATTERN, wall.getType(), wall.getRotation(), wall.getX() & 7, wall.getY() & 7).payload();
            boolean shown = false; for (com.rs.network.protocol.modern950.Native950Packets.Packet l : locs) shown |= java.util.Arrays.equals(l.payload(), patternAdd);
            k.check(shown && objects.publishedObjects() == 1, "the client is sent the fungus pattern (LOC_ADD 32107) on the wall's tile, " + locs.size() + " frames");
            // G: a stale "Search" of the old wall id (32106) on the picked tile finds nothing: the tile now holds 32107
            k.objectAs(pattern, 1, FUNGUS_WALL).expectRejected().expectItem(GRIMY_ROGUES_PURSE, 1).expectStage(ROGUES_PURSE_FOUND);
            k.tick(FUNGUS_REGROW_TICKS + 1).check(k.object(FUNGUS_WALL, wall.getX(), wall.getY(), wall.getPlane()) == wall, "the picked wall regrew after " + FUNGUS_REGROW_TICKS + " ticks");
            locs.clear(); objects.refresh(k.p());
            byte[] wallAdd = com.rs.network.protocol.modern950.Native950Packets.objectAdd(FUNGUS_WALL, wall.getType(), wall.getRotation(), wall.getX() & 7, wall.getY() & 7, wall.getNative950MapTransform()).payload();
            boolean restored = false; for (com.rs.network.protocol.modern950.Native950Packets.Packet l : locs) restored |= java.util.Arrays.equals(l.payload(), wallAdd);
            k.check(restored && objects.publishedObjects() == 0, "the client is sent the regrown wall (LOC_ADD 32106) and no override remains");
            k.object(wall, "Search"); itemBox(k, "You find a grimy herb.");                     // "Take two if you intend to do Zogre Flesh Eaters"
            k.expectItem(GRIMY_ROGUES_PURSE, 2).expectStage(ROGUES_PURSE_FOUND);
            k.item(GRIMY_ROGUES_PURSE, "Clean").item(GRIMY_ROGUES_PURSE, "Clean").expectItem(CLEAN_ROGUES_PURSE, 2).expectItem(GRIMY_ROGUES_PURSE, 0);
            k.object(holds, "Climb").expectMessage("You climb the rocks to get back out.").tick(2);
            k.check(SURFACE_EXIT.matches(k.p()), "climbed out to " + SURFACE_EXIT + ", at " + k.p());
            k.relog();

            // ---- the last hand-over, interrupted; the lamp needs a free space (H) --------------------------------------------------------
            k.talk(trufitus, "Of course!");
            itemBox(k, "You give the rogue's purse to Trufitus.");
            k.expectStage(HERBS_RETURNED).expectItem(CLEAN_ROGUES_PURSE, 1).walkAway().expectNoDialogue().expectStage(HERBS_RETURNED).expectItem(LAMP, 0);
            k.relog();
            k.fill(0).mark();
            k.expectFails("completion with no free backpack space", () -> k.talk(trufitus).expectStatus(2));
            k.expectTranscript("npc: " + EXCELLENT, "npc: I can finish the preparations for the potion",
                    "npc: I must now prepare. <br>Please excuse me while I make the arrangements.").expectMessage(NO_SPACE)
                    .expectNoDialogue().expectStage(HERBS_RETURNED).expectStatus(1).expectNoReward();
            k.relog().unfill().mark();

            // ---- I: completion, the lamp, relog -------------------------------------------------------------------------------------------
            k.talk(trufitus).expectLine(EXCELLENT).expectStage(COMPLETE, DELIVERED).expectItem(LAMP, 1);
            k.expectCompleted(qp, "1 Quest Point<br>775 Herblore XP lamp");
            k.mark().item(LAMP, "Rub").expectMessage("The lamp grants you 775 Herblore XP.").expectItem(LAMP, 0).expectXp(Skills.HERBLORE, LAMP_XP);
            k.relog().expectVar(1297, qp + 1).check(k.questPoints() == qp + 1, "one quest point survives the relog");

            // ---- J: post-quest Trufitus, Imiago, the herbs afterwards ------------------------------------------------------------------------
            k.mark().talk(trufitus).expectTranscript("npc: My greatest respects, bwana. <br>I have communed with my gods", "npc: We are happy now that the gods are not angry with us.",
                    "npc: With some blessings, we will be safe here.", "npc: You should deliver the good news to Bwana Timfraku").expectNoDialogue().expectNoReward().expectStage(COMPLETE, DELIVERED);
            k.at(2796, 3101, 0).expectVisible(imiago, true);
            Native950QuestTestFixture stranger = k.viewer("jpstranger", 2796, 3100, 0);
            k.expectNpcVisible(stranger, imiago, false);                                          // a player without the quest still does not see him
            for (int i = 0; i < VILLAGERS; i++) {                                                 // the villagers are back for the completed player only
                int x = villagerTiles[i].getX(), y = villagerTiles[i].getY() + 1, plane = villagerTiles[i].getPlane();
                k.at(x, y, plane).expectVisible(villagers[i], true);
                stranger.move(x, y, plane);
                k.expectNpcVisible(stranger, villagers[i], false);
            }
            k.mark().use(CLEAN_ROGUES_PURSE, trufitus).dialogue().expectLine("Many thanks for the herb, bwana, but you've already given me one of these. I'll add it to my collection.")
                    .expectItem(CLEAN_ROGUES_PURSE, 0).expectNoDialogue();
            int coins = k.f.amount(COINS);
            k.check(coins >= 1 && coins <= 4, "Trufitus paid 1-4 coins, got " + coins)
                    .expectMessage("Trufitus gives you " + (coins == 1 ? "a coin" : coins + " coins") + " for the rogue's purse.").expectStage(COMPLETE, DELIVERED);
            k.object(vine, "Search"); itemBox(k, "You find a grimy herb.");                         // the vines still yield after the quest
            k.expectItem(GRIMY_SNAKE_WEED, 2).expectStage(COMPLETE, DELIVERED).expectStatus(2);

            // ---- D: the Quick guide's own last step, uninterrupted: a wall's rogue's purse, cleaned, handed over, the quest completes in that conversation
            k.stage(ROGUES_PURSE, 0).tick(FUNGUS_REGROW_TICKS + 1);
            int qpDirect = k.questPoints();
            k.check(qpDirect == qp, "the rewound row (stage 9) holds no quest point, " + qpDirect);
            k.at(villagerTiles[9].getX(), villagerTiles[9].getY() + 1, 0).expectVisible(villagers[9], false);   // Rionasta follows the live stage
            k.object(wall, "Search").expectMessage("You search the wall...");
            itemBox(k, "You find a grimy herb.");
            k.expectStage(ROGUES_PURSE_FOUND).item(GRIMY_ROGUES_PURSE, "Clean").expectItem(CLEAN_ROGUES_PURSE, 1).expectItem(GRIMY_ROGUES_PURSE, 0);
            k.mark().talk(trufitus, "Of course!");
            itemBox(k, "You give the rogue's purse to Trufitus.");
            k.dialogue().expectTranscript("npc: Welcome back. <br>Have you been successful in getting the rogue's purse, bwana?", "menu: Select an Option | Of course!",
                    "npc: " + EXCELLENT, "npc: I can finish the preparations for the potion", "npc: I must now prepare. <br>Please excuse me while I make the arrangements.")
                    .expectNoDialogue().expectStage(COMPLETE, DELIVERED).expectItem(CLEAN_ROGUES_PURSE, 0).expectItem(LAMP, 1);
            k.expectCompleted(qpDirect, "1 Quest Point<br>775 Herblore XP lamp");
            k.take(LAMP);

            // ---- H: a lamp the backpack refused at completion (a controller veto) is owed, survives a relog, and is claimed at Trufitus once
            k.stage(HERBS_RETURNED, 0);
            int qpOwed = k.questPoints();
            k.vetoAdds(() -> k.talk(trufitus));
            k.expectMessage("You do not have enough room for your reward; it will wait until you make room.").expectStage(COMPLETE, 0).expectItem(LAMP, 0);
            k.expectCompleted(qpOwed, "1 Quest Point<br>775 Herblore XP lamp<br>" + quest.owedLine(k.p()));
            k.check(Native950QuestAcceptanceKit.rewardsOwed(k.p(), KEY), "the lamp is owed after the vetoed completion");
            k.relog().expectStage(COMPLETE, 0).check(Native950QuestAcceptanceKit.rewardsOwed(k.p(), KEY), "the lamp is still owed after a relog");
            k.at(villagerTiles[5].getX(), villagerTiles[5].getY() + 1, 0).expectVisible(villagers[5], true);   // complete with the lamp owed: Gabooty is back
            k.fill(0).mark().npc(trufitus, "Talk to").expectMessage("You need 1 free backpack space to collect your reward.")
                    .expectNoDialogue().expectStage(COMPLETE, 0).expectNoReward();
            k.unfill();
            // A later quest that also talks through Trufitus (Tai Bwo Wannai Trio, Shilo Village): while the lamp is owed Jungle
            // Potion keeps its entry (the shared chooser); once it is delivered Jungle Potion steps aside.
            LaterQuest later = new LaterQuest();
            Native950QuestRegistry.registerTestModule(later);
            try {
                k.mark().talk(trufitus, "Jungle Potion").expectLine("| Jungle Potion | " + LaterQuest.TOPIC)
                        .expectLine("npc: My greatest respects, bwana.").expectNoDialogue().expectStage(COMPLETE, DELIVERED).expectItem(LAMP, 1);
                k.check(!Native950QuestAcceptanceKit.rewardsOwed(k.p(), KEY) && later.talks == 0, "the lamp was claimed once, through Jungle Potion's chooser entry");
                // no "Jungle Potion" entry any more: the later quest's topic and Trufitus's ordinary transcript (his post-quest lines)
                k.mark().talk(trufitus, LaterQuest.TOPIC).expectTranscript("menu: Select an option. | " + LaterQuest.TOPIC + " | Talk about something else.", "npc: " + LaterQuest.LINE)
                        .expectNoLine("Jungle Potion").expectNoLine("My greatest respects").expectNoDialogue().expectItem(LAMP, 1).expectNoReward();
                k.check(later.talks == 1, "the later quest answered its own chooser entry after the delivery, " + later.talks);
                k.mark().talk(trufitus, "Talk about something else.").expectLine("My greatest respects, bwana.").expectNoLine("Jungle Potion").expectNoDialogue()
                        .expectItem(LAMP, 1).expectNoReward().expectStage(COMPLETE, DELIVERED);
                k.use(GRIMY_SNAKE_WEED, trufitus).expectNoChat(HAND_OVER).expectNoLine(NO_USE).expectNoDialogue().expectItem(GRIMY_SNAKE_WEED, 2);
                k.check(later.uses == 1, "the later quest's own item on Trufitus reached it, not Jungle Potion's 'Other items', " + later.uses);
                k.mark().use(LAMP, trufitus).dialogue().expectMessage(HAND_OVER).expectTranscript("npc: " + NO_USE).expectNoDialogue().expectItem(LAMP, 1).expectNoReward();
            } finally {
                Native950QuestRegistry.unregisterTestModule(later);
            }
            k.mark().talk(trufitus).expectLine("npc: My greatest respects, bwana.").expectNoDialogue().expectItem(LAMP, 1).expectNoReward().expectStage(COMPLETE, DELIVERED);
            k.take(LAMP);

            // ---- K: malformed rows ----------------------------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{13, 0}, new int[]{3, 1}, new int[]{12, 4}, new int[]{0, 2});
            k.summary("opening branches, Not Right Now, Herblore 3 gate, Accept; five herbs searched (before/after asked, full backpack), cleaned (level 3 + client "
                    + "quest gate), refused grimy/missing/non-wall, handed over (veto, replay); 'Other items' on Trufitus; Pothole Dungeon both ways, a jogre killed, "
                    + "a picked wall regrowing (a stale Search of the old wall id refused); reward held at stage 11 with a full backpack; " + qp + " -> " + (qp + 1)
                    + " QP, 775 Herblore XP lamp; post-quest Trufitus, Imiago and the ten Tai Bwo Wannai villagers per viewer (hidden at stage 0, 9 and for a "
                    + "stranger, drawn once complete, lamp owed or not), herb collection coins; the uninterrupted last hand-over completing in one conversation; a vetoed lamp owed, kept over a relog, "
                    + "refused with a full backpack, claimed once; Jungle Potion steps aside for a later Trufitus quest once nothing is owed; 4 malformed rows; "
                    + "every negative control is a real input for a skipped step");
        });
    }

    /**
     * A stand-in for a later quest that also talks through Trufitus (Tai Bwo Wannai Trio, Shilo Village): a test-only module
     * with no catalogue row, claiming his Talk-to and one item used on him.
     */
    static final class LaterQuest implements Native950QuestModule {
        static final int LATER_KEY = 1_000_066;
        static final String TOPIC = "A later quest", LINE = "This is a later quest's conversation with Trufitus.";
        int talks, uses;
        @Override public int key() { return LATER_KEY; }
        @Override public int status(Player p) { return 0; }
        @Override public boolean start(Player p) { return false; }
        @Override public void publish(Player p) { }
        @Override public int[] npcIds() { return new int[]{TRUFITUS}; }
        @Override public String topic(Player p, NPC n) { return TOPIC; }
        @Override public boolean handlesNpc(Player p, NPC n, int option) { return trufitus(n) && option == 1; }
        @Override public void interactNpc(Player p, NPC n, int option) {
            talks++;
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> Native950QuestScript.steps(Native950QuestScript.say(TRUFITUS, LINE)), () -> Native950QuestReach.nearNpc(p, n)));
        }
        @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) { return trufitus(n) && itemId == GRIMY_SNAKE_WEED; }
        @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) { uses++; }
    }
}
