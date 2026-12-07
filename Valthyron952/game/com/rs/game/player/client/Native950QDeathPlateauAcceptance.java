package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

import static com.rs.game.player.client.Native950QDeathPlateau.*;

/**
 * Death Plateau start to finish through {@link Native950QuestAcceptanceKit}, every step a real encrypted input: the cave
 * NPC placed once and the standing ones used (the 910 spawn file's Sabbot outside his cave hidden), pre-quest lines,
 * Not Right Now, the requirement gate, Accept; Sabbot's route talk (walked-away answer refused), Freda's boots (full
 * backpack first), the climbing-boots refusals, Dunstan's spikes, Freda's survey, reading it, a stale rock-wall form,
 * mining with a pickaxe (refused without one), the collapse, Sabbot's sandwiches and the cavern, the tunnel's obstacles
 * in wiki order (48 Agility XP, walking across refused by the map), the overlook instance with the cutscene and The
 * Map's conversation, killing him through the native combat owner, the automatic return, Denulth's completion (screen,
 * QP, lamps), the full-backpack completion with the lamps owed across a relog, lamp rubbing and lost-lamp replacement,
 * a supply run with the outpost varbit, post-quest visibility and lines, malformed rows, and a relog after every stage.
 */
public final class Native950QDeathPlateauAcceptance {
    static final String REWARD_LINES = "1 Quest Point<br>3 reward lamps (100 XP each)<br>Talk to Denulth for a repeatable delivery task";

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Death Plateau", KEY, new WorldTile(2919, 3561, 0), k -> walkthrough(k, null));
    }

    /** Reuse the real prerequisite walkthrough; the optional capture stops after its first actual completion and save round. */
    static void walkthrough(Native950QuestAcceptanceKit k, java.util.function.Consumer<com.rs.game.player.Player> completed) throws Exception {
            Native950QDeathPlateau q = Native950QDeathPlateau.module();
            k.check(!Native950Achievements.complete(k.p(),31), "Death Plateau achievement is incomplete before the walkthrough");
            final int T = SANDWICHES | TUNNEL_MASK; // the flags once the sandwiches are handed over and the route's six crossings paid
            // ---- A/B: pins ran in main(); Sabbot (cave) and the Ambush Commander placed once, the standing NPCs used ------------
            k.populate(q::populate, 4, SABBOT_TILE, AMBUSH_TILE);
            k.liveWorld(DENULTH_TILE, FREDA_TILE, SABBOT_TILE, SABBOT_POST_TILE, AMBUSH_TILE);
            k.expectPlacedOnce(DENULTH, DENULTH_TILE).expectPlacedOnce(DUNSTAN, DUNSTAN_TILE).expectPlacedOnce(FREDA, FREDA_TILE)
                    .expectPlacedOnce(SABBOT, SABBOT_TILE).expectPlacedOnce(SABBOT_POST, SABBOT_POST_TILE).expectPlacedOnce(AMBUSH_COMMANDER, AMBUSH_TILE);
            k.check(k.npcs(ARCHER, ARCHER_A_TILE, 0).size() == 1 && k.npcs(ARCHER, ARCHER_B_TILE, 0).size() == 1 && k.npcs(ARCHER, AMBUSH_TILE, 6).size() == 2,
                    "exactly two ambush archers (15105), one on each of their tiles");
            NPC denulth = k.npc(DENULTH, DENULTH_TILE), dunstan = k.npc(DUNSTAN, DUNSTAN_TILE), freda = k.npc(FREDA, FREDA_TILE),
                    sabbot = k.npc(SABBOT, SABBOT_TILE), postSabbot = k.npc(SABBOT_POST, SABBOT_POST_TILE), commander = k.npc(AMBUSH_COMMANDER, AMBUSH_TILE),
                    archerA = k.npcs(ARCHER, ARCHER_A_TILE, 0).get(0), archerB = k.npcs(ARCHER, ARCHER_B_TILE, 0).get(0);
            NPC legacySabbot = k.npcs(SABBOT, new WorldTile(2858, 3577, 0), 8).get(0);
            WorldObject caveEntrance = k.object(CAVE_ENTRANCE, 2857, 3578, 0), caveExit = k.object(CAVE_EXIT, 2268, 4750, 0),
                    wall = k.object(ROCK_WALL, 2265, 4758, 0), cavernExit = k.object(CAVERN_EXIT, 3404, 4285, 2),
                    hole = k.object(CLIFFSIDE_HOLE, 3436, 4239, 2), topEntrance = k.object(TUNNEL_ENTRANCE, 2853, 3618, 0);
            k.giveSkills(Skills.ATTACK, 60, Skills.STRENGTH, 60, Skills.DEFENCE, 60, Skills.HITPOINTS, 60);
            int qp = k.questPoints();

            // ---- C: nothing before the start; stage-gated NPCs --------------------------------------------------------------
            k.at(2859, 3576, 0).expectVisible(legacySabbot, false);                        // the 910 file's Sabbot outside the cave is never drawn
            k.at(SABBOT_POST_TILE.getX() + 1, SABBOT_POST_TILE.getY() - 1, 2).expectVisible(postSabbot, false);
            k.at(2854, 3615, 0).expectVisible(commander, false).expectVisible(archerA, false).expectVisible(archerB, false);
            // w1fix: those hides are the rows' own tiles, never the ids: a Sabbot 15096 and a post-quest Sabbot 15098 standing anywhere else
            // (placed through the production channel in Lumbridge) are drawn and clickable before the start, and not this quest's to answer
            NPC elsewhereSabbot = k.spawn(SABBOT, 3218, 3258, 0), elsewherePost = k.spawn(SABBOT_POST, 3218, 3258, 0);
            k.check(staleSabbot(legacySabbot) && !staleSabbot(elsewhereSabbot) && !caveSabbot(elsewhereSabbot) && postSabbot(postSabbot) && !postSabbot(elsewherePost)
                    && !q.handlesNpc(k.p(), elsewhereSabbot, 1) && !q.handlesNpc(k.p(), elsewherePost, 1), "only the quest's own Sabbot rows are keyed");
            k.at(3217, 3258, 0).expectVisible(elsewhereSabbot, true).expectVisible(elsewherePost, true);
            for (NPC placed : new NPC[]{elsewhereSabbot, elsewherePost}) { Native950World.getInstance().removeAuthoredNpc(placed); if (com.rs.game.World.containsNPC(placed)) com.rs.game.World.removeNative950Npc(placed); }
            WorldObject rocks = k.object(ROCKS, ROCKS_TILE.getX(), ROCKS_TILE.getY(), 0);
            k.object(rocks, "Climb").expectTranscript("me: That looks dangerous. I'll need a good reason before I venture that way.")  // not the generic climb menu
                    .expectNoLine("Which way would you like to climb?").dialogue().tick(2)
                    .check(k.p().getPlane() == 0 && k.p().withinDistance(ROCKS_TILE, 3), "the rocks are not climbed before the quest, at " + k.p()).expectStage(0);
            k.object(caveEntrance, "Enter").tick(2).check(k.p().matches(CAVE_INSIDE), "the cave entrance leads into Sabbot's cave, at " + k.p());
            k.expectVisible(sabbot, true).expectForm(wall, ROCK_WALL_PLAIN);
            k.mark().talk(sabbot).expectTranscript("npc: Hello! What you after then?").expectStage(0).expectNoReward(); // his ordinary transcript
            k.object(caveExit, "Exit").tick(2).check(k.p().matches(CAVE_OUTSIDE), "the cave exit leads back outside, at " + k.p());
            // Freda and Dunstan before the quest: their ordinary conversations (npc-transcripts-950.tsv), not the quest's
            ordinaryFreda(k, freda);
            ordinaryDunstan(k, dunstan);
            k.check(!q.handlesNpc(k.p(), freda, 1) && !q.handlesNpc(k.p(), dunstan, 1), "neither Freda nor Dunstan is claimed at stage 0").expectStage(0);

            // ---- D: decline, the requirement gate, a walked-away answer, Accept -----------------------------------------------
            k.talk(denulth, "Do you have any quests for me?").expectMenu("Accept Quest", "Not Right Now")
                    .choose("Not Right Now").dialogue("You can't, thanks.").expectStage(0).expectNoDialogue();
            Native950QuestCatalog.Quest def = Native950QuestCatalog.get(KEY); def.skills.add(new int[]{Skills.COOKING, 99});
            try { k.talk(denulth, "Do you have any quests for me?", "Accept Quest").expectRequirementRefusal(); } finally { def.skills.clear(); }
            k.talk(denulth, "Do you have any quests for me?").walkAway().rawChoose(1).expectRejected().expectStage(0);
            k.expectFails("stage 5 before Accept", () -> k.expectStage(STARTED));
            k.talk(denulth, "Do you have any quests for me?", "Accept Quest").expectStage(STARTED).expectStatus(1).expectVarbit(QUEST_VARBIT, STARTED)
                    .expectTranscript("me: This sounds like a pretty important job, I'll do it.", "npc: That's great news. May the gods grant you speed.");
            k.replay().expectRejected().expectStage(STARTED);
            k.talk(denulth, "Can I ask a question about the quest I am on?").expectLine("I would start by speaking with Sabbot");
            k.talk(freda, "Do you know of any other way through the mountains?", "That's all, thanks.").expectLine("You should go ask my husband, Sabbot.").expectStage(STARTED);
            int logs = Native950QuestAcceptanceKit.FILLER;
            k.give(logs, 1).use(logs, freda).dialogue().expectTranscript("npc: What's that then?", "me: I thought you might need this.", "npc: Not really.")
                    .expectItem(logs, 1).expectStage(STARTED).take(logs);
            k.relog();

            // ---- 1. Sabbot: "I've been sent to look for a route to Death Plateau. Can you help?" -------------------------------
            k.at(CAVE_INSIDE).talk(sabbot).expectMenu("I've been sent to look for a route to Death Plateau. Can you help?", "Why are you living in this cave?",
                    "Do you want me to get anything for you?", "I think that's it for now.");
            k.choose(1).cont().cont().walkAway().rawChoose(1).expectRejected().expectStage(STARTED); // walked off mid-conversation: nothing changes
            // F without the walk-close path: the player is moved out of Sabbot's reach while the conversation stays open (no walk
            // input closes it), then answers every page: the module's own reach guard ends it before his help is given.
            k.talk(sabbot).choose(1).cont();
            displace(k, CAVE_INSIDE); through(k);
            k.expectStage(STARTED).expectNoLine("All right. I'll help.").expectNoDialogue();
            k.talk(sabbot, "I've been sent to look for a route to Death Plateau. Can you help?").expectStage(SABBOT_HELPED)
                    .expectTranscript("me: Fine!", "npc: Fine!", "npc: All right. I'll help.", "npc: Aye, see you later then.");
            k.relog();

            // ---- 2. Freda: the survey is being written; her boots need re-spiking (full backpack first) ----------------------
            k.fill(0).talk(freda).expectLine("you've got no space for these boots").expectStage(SABBOT_HELPED).expectItem(CLIMBING_BOOTS, 0);
            int m = mark(k); talkThrough(k.unfill(), freda).expectStage(BOOTS).expectItem(CLIMBING_BOOTS, 1); itemBox(k, m, "Freda hands you some old climbing boots.");
            k.item(CLIMBING_BOOTS, "Wear").expectMessage("The sherpa's feet must be very small. I can't get them on.").expectNotWorn(CLIMBING_BOOTS);
            k.at(CAVE_INSIDE).use(CLIMBING_BOOTS, sabbot).expectMessage("Sabbot has no use for climbing boots, giving them to Freda would be a good idea.").expectItem(CLIMBING_BOOTS, 1);
            k.talk(freda, "That's all, thanks.").expectLine("You're pretty eager!").expectStage(BOOTS);
            k.relog();

            // ---- 3. Dunstan: fresh spikes; lost boots replaced by Freda only when not owned anywhere -------------------------
            m = mark(k); talkThrough(k.take(CLIMBING_BOOTS), freda).expectLine("I lost those boots you gave me").expectItem(CLIMBING_BOOTS, 1); itemBox(k, m, "Freda hands you some old climbing boots.");
            k.talk(freda, "That's all, thanks.").expectItem(CLIMBING_BOOTS, 1);                    // owned now: no second pair
            k.talk(dunstan).expectMenu("Can you put some fresh spikes on these climbing boots for me?", "Is it okay if I use your anvil?",
                    "Can you repair my items for me?", "Nothing, thanks.");
            m = mark(k); through(k.choose(1));
            k.expectStage(SPIKED).expectItem(CLIMBING_BOOTS, 0).expectItem(SPIKED_BOOTS, 1); itemBox(k, m, "Dunstan quickly repairs the old boots.");
            k.item(SPIKED_BOOTS, "Wear").expectMessage("Trying to walk in these would be difficult. I'll carry them for now.").expectNotWorn(SPIKED_BOOTS);
            k.take(SPIKED_BOOTS).talk(dunstan).expectTranscript("me: Hi!", "npc: Hi! What can I do for you?", "me: Could I get some more spiked boots please?")
                    .expectLine("an old pair Freda left here").expectItem(SPIKED_BOOTS, 1)
                    .expectMenu("Can you put some spikes on my climbing boots?", "Is it okay if I use your anvil?", "Nothing, thanks.");       // then his stage-30 menu
            k.dialogue("Can you put some spikes on my climbing boots?").expectLine("The spiked boots can only be used in the Icelands")
                    .expectMenu("Yes, but I still want them.", "Oh okay, I'll leave them thanks.").dialogue("Yes, but I still want them.")
                    .expectTranscript("npc: Sorry, I'll need an iron bar to make the spikes.", "npc: Anything else before I get on with my work?")
                    .expectMenu("Can you put some spikes on my climbing boots?", "Is it okay if I use your anvil?", "Nothing, thanks.")
                    .dialogue("Nothing, thanks.").expectLine("All right. Speak to you later then.").expectNoDialogue().expectItem(SPIKED_BOOTS, 1).expectStage(SPIKED);
            k.give(IRON_BAR, 1).talk(dunstan, "Can you put some spikes on my climbing boots?", "Yes, but I still want them.").expectNoLine("Could I get some more spiked boots")
                    .expectTranscript("me: I don't have them on me.", "npc: Anything else before I get on with my work?")
                    .dialogue("Is it okay if I use your anvil?").expectLine("A fellow smith is welcome to use my anvil!").expectItem(IRON_BAR, 1).take(IRON_BAR);
            k.relog();

            // ---- 4. Freda takes the spiked boots and hands over the survey ----------------------------------------------------
            k.expectFails("stage 35 before the hand-over", () -> k.expectStage(SURVEY));
            k.vetoDeletes(() -> k.talk(freda));
            k.expectStage(SPIKED).expectItem(SPIKED_BOOTS, 1).expectItem(SURVEY_ITEM, 0);          // a vetoed exchange keeps both
            // Transcript "With the spiked boots": "removes=all spiked boots" - a second pair carried goes too (as Dunstan's "both pairs")
            m = mark(k); talkThrough(k.give(SPIKED_BOOTS, 1).expectItem(SPIKED_BOOTS, 2), freda).expectStage(SURVEY).expectItem(SPIKED_BOOTS, 0).expectItem(SURVEY_ITEM, 1);
            itemBox(k, m, "Freda hands you her fresh copy of the survey.");
            ordinaryDunstan(k, dunstan);                                                            // stage 35: Dunstan is no longer the quest's
            k.relog();

            // ---- 5. Read the survey; the rock wall becomes minable (varbit 10849 = 1) ----------------------------------------
            k.at(BESIDE_WALL).expectForm(wall, ROCK_WALL_PLAIN).objectAs(wall, 1, ROCK_WALL_MINE).expectRejected().expectStage(SURVEY); // a form not drawn
            k.expectFails("stage 40 before reading", () -> k.expectStage(SURVEY_READ));
            k.item(SURVEY_ITEM, "Read").expectLine("I see...I think I know where to dig now!").expectStage(SURVEY_READ).expectVarbit(WALL_VARBIT, WALL_MINE)
                    .dialogue().expectForm(wall, ROCK_WALL_MINE);
            k.relog().expectVarbit(WALL_VARBIT, WALL_MINE);
            talkThrough(k.take(SURVEY_ITEM), freda).expectLine("Did you lose it, after all that effort I went to?").expectLine("That's terrifyingly specific.").expectItem(SURVEY_ITEM, 1);
            // the other way to understand the survey: ask Sabbot (from the survey's stage, set back as setup)
            k.stage(SURVEY, 0).at(BESIDE_WALL).expectForm(wall, ROCK_WALL_PLAIN).talk(sabbot).expectLine("That's it. All ya need to do is dig over there.")
                    .expectStage(SURVEY_READ).expectVarbit(WALL_VARBIT, WALL_MINE).expectForm(wall, ROCK_WALL_MINE);

            // ---- 6. Mine the wall: no pickaxe refused; the pickaxe's swing, the collapse, Sabbot's complaint -------------------
            k.check(Native950QDeathPlateauTalk.toolBeltPickaxe(k.p()) && Native950Mining.bestPickaxe(k.p()) != null, "the tool belt's seeded pickaxe (RS3: every player has one)");
            k.talk(denulth, "Can I ask a question about the quest I am on?").expectLine("I have a pickaxe on my tool belt");
            k.at(BESIDE_WALL).object(wall, "Mine").tick(8).expectStage(WALL_MINED).expectLine("Hey! Watch it! You humans don't know how to mine cleanly")
                    .expectVarbit(WALL_VARBIT, WALL_GAP).expectForm(wall, ROCK_WALL_GAP);                    // the cache's collapsing form first
            k.dialogue().tick(2).expectVarbit(WALL_VARBIT, WALL_CAVERN).expectForm(wall, ROCK_WALL_CAVERN);
            k.relog().expectVarbit(WALL_VARBIT, WALL_CAVERN);

            // ---- 7. Enter the cavern: Sabbot's rabbit sandwiches, then the tunnel -----------------------------------------------
            // F on a conversation the router holds no NPC for (it opened from the cavern, not a Talk-to): moved away from the wall with
            // "Hey. Take these." still open, the next Continue is refused by the module's own reach guard - no sandwiches, no tunnel
            k.at(BESIDE_WALL).object(wall, "Enter").expectLine("Hey. Take these.");
            displace(k, CAVE_INSIDE);
            k.cont().tick(2).expectItem(RABBIT_SANDWICH, 0).expectStage(WALL_MINED, 0).expectNoDialogue()
                    .check(k.p().matches(CAVE_INSIDE), "not moved into the tunnel, at " + k.p());
            k.at(BESIDE_WALL).object(wall, "Enter").expectLine("Hey. Take these.").expectItem(RABBIT_SANDWICH, 0).cont().expectItem(RABBIT_SANDWICH, 4).expectStage(WALL_MINED, SANDWICHES);
            through(k).tick(2).check(k.p().matches(TUNNEL_START), "the cavern leads into the tunnel, at " + k.p());
            k.object(cavernExit, "Exit").tick(2).check(k.p().matches(BESIDE_WALL), "back through to Sabbot's cave, at " + k.p());
            k.object(wall, "Enter").tick(2).check(k.p().matches(TUNNEL_START), "no second hand-out: straight into the tunnel").expectItem(RABBIT_SANDWICH, 4);
            // the sandwiches are food: Eat heals 425 life points (42 engine units), one per food delay
            k.check(!Native950Food.supports(RABBIT_SANDWICH), "the food table still has no rabbit sandwich row (this module eats it)");
            k.p().setHitpoints(300);
            k.item(RABBIT_SANDWICH, "Eat").expectItem(RABBIT_SANDWICH, 3).expectMessage("You eat the rabbit sandwich.").expectMessage("It heals some health.")
                    .check(k.p().getHitpoints() == 300 + SANDWICH_HEAL, "a rabbit sandwich heals " + SANDWICH_HEAL + ", hp " + k.p().getHitpoints());
            k.item(RABBIT_SANDWICH, "Eat").expectMessage("You need to wait a moment before eating again.").expectItem(RABBIT_SANDWICH, 3)
                    .check(k.p().getHitpoints() == 300 + SANDWICH_HEAL, "no second bite inside the food delay").expectStage(WALL_MINED, SANDWICHES);
            k.p().setHitpoints(k.p().getMaxHitpoints());
            k.relog();

            // ---- 8. The tunnel, in wiki order: cliff, gap, crevice, rope swing, stepping stones, gap, cliffside -----------------
            k.mark();
            // The kit's object() re-places the player beside the obstacle on whichever side its scan finds first, so a two-sided
            // obstacle is walked to (opcode 88) and clicked from its stand tile (the same encrypted object option, decoded below).
            crossFrom(k, CLIFF_DOWN, 3406, 4281, 2, "Jump-down", new WorldTile(3406, 4282, 2), new WorldTile(3406, 4279, 1));
            // the reverse climb back to the tunnel start pays nothing (it is not on the route)
            crossFrom(k, CLIFF_UP, 3405, 4280, 1, "Climb", new WorldTile(3406, 4279, 1), new WorldTile(3406, 4282, 2)); k.expectXp(Skills.AGILITY, 0);
            crossFrom(k, CLIFF_DOWN, 3406, 4281, 2, "Jump-down", new WorldTile(3406, 4282, 2), new WorldTile(3406, 4279, 1));
            crossFrom(k, GAP, 3421, 4280, 1, "Squeeze-through", new WorldTile(3420, 4280, 1), new WorldTile(3422, 4280, 1));
            // back through the gap and forward again: the reverse pays nothing, the route crossing only once
            crossFrom(k, GAP, 3421, 4280, 1, "Squeeze-through", new WorldTile(3422, 4280, 1), new WorldTile(3420, 4280, 1));
            crossFrom(k, GAP, 3421, 4280, 1, "Squeeze-through", new WorldTile(3420, 4280, 1), new WorldTile(3422, 4280, 1));
            crossFrom(k, CREVICE, 3434, 4276, 1, "Jump", new WorldTile(3434, 4278, 1), new WorldTile(3434, 4274, 1));
            crossFrom(k, ROPE_SWING, 3432, 4261, 1, "Swing-on", new WorldTile(3435, 4261, 1), new WorldTile(3429, 4261, 1));
            crossFrom(k, STEPPING_STONES, 3421, 4260, 1, "Jump", new WorldTile(3423, 4260, 1), new WorldTile(3415, 4260, 1));
            crossFrom(k, GAP, 3417, 4253, 1, "Squeeze-through", new WorldTile(3417, 4254, 1), new WorldTile(3417, 4252, 1));
            crossFrom(k, CLIFF_UP, 3422, 4237, 1, "Climb", new WorldTile(3421, 4238, 1), new WorldTile(3425, 4238, 2));
            // down the last cliff and up again: already paid
            crossFrom(k, CLIFF_DOWN, 3423, 4239, 2, "Jump-down", new WorldTile(3424, 4239, 2), new WorldTile(3421, 4239, 1));
            crossFrom(k, CLIFF_UP, 3422, 4237, 1, "Climb", new WorldTile(3421, 4238, 1), new WorldTile(3425, 4238, 2));
            // 48 Agility XP in total ("You also in total will receive 48 Agility experience for completing these") through the
            // engine's XP owner (Skills.addXp applies the server's training rates): the same 48 granted to a second fixture player
            // with the same account settings is the reference.
            Native950QuestTestFixture reference = k.viewer("dpxpref", 2859, 3576, 0);
            double refBefore = reference.xp(Skills.AGILITY); reference.player.getSkills().addXp(Skills.AGILITY, 48);
            k.expectXp(Skills.AGILITY, reference.xp(Skills.AGILITY) - refBefore).expectStage(WALL_MINED, T);
            k.object(topEntrance, "Enter").expectMessage("It is cold and dark in there. You have no reason to go in.").expectStage(WALL_MINED, T);
            k.relog();

            // ---- 9. Exit the cliffside hole: the overlook instance, the cutscene (camera, scene mode), The Map ---------------------
            // first with every free map square held (a full server): the overlook cannot be built, nothing is played, the stage
            // stays 45 - so the next attempt still plays the cutscene and unlocks Tremble (stage 50 is written with the cutscene)
            k.at(TUNNEL_END);
            int held = squaresExhausted(() -> k.object(hole, "Exit").tick(3));
            k.check(held > 0, "the allocator's free map squares were all held (" + held + ")")
                    .expectMessage("Nothing stirs. Try again in a moment.").expectNoChat("Tremble").expectNoLine("Will you look at that")
                    .check(Native950QDeathPlateauEncounter.of(k.p()) == null && Native950Instances.of(k.p()) == null && k.p().getNextWorldTile() == null
                            && k.p().getPlane() == HOLE_TILE.getPlane() && k.p().withinDistance(HOLE_TILE, 1), "no overlook was built and the player stays at the hole, at " + k.p())
                    .expectStage(WALL_MINED, T).expectVarbit(QUEST_VARBIT, WALL_MINED);
            m = mark(k); k.at(TUNNEL_END).object(hole, "Exit").tick(3);
            Native950QDeathPlateauEncounter.Encounter e = Native950QDeathPlateauEncounter.of(k.p());
            k.check(e != null && e.instance.containsTile(k.p()), "the cliffside hole opens the player's own overlook instance, at " + k.p())
                    .expectStage(MET_MAP, T).expectVarbit(QUEST_VARBIT, MET_MAP)
                    .expectLine("Will you look at that... Death Plateau!").expectMessage("Tremble");
            k.check(frames(k, m, ServerPacket.CAM_MOVETO) == 1 && frames(k, m, ServerPacket.CAM_LOOKAT) == 1 && frames(k, m, ServerPacket.CAM_RESET) == 0,
                    "the camera looks over Death Plateau (one CAM_MOVETO, one CAM_LOOKAT, no reset yet)");
            k.check(Native950QuestScene.active(k.p()), "the cutscene holds the player in scene mode");
            k.check(e.map != null && e.map.getId() == THE_MAP && e.instance.npcs().size() == 1, "The Map (15100) is the overlook's only NPC");
            k.dialogue().expectMenu("Who are you?", "What are you doing here?", "Prepare to die, troll!", "Err, I've got to be going now.")
                    .check(!Native950QuestScene.active(k.p()), "the scene ends at The Map's menu")
                    .check(frames(k, m, ServerPacket.CAM_RESET) == 1, "the camera is reset when the cutscene ends");
            k.choose("Who are you?").dialogue().expectLine("I's The Map.").choose("What happened next?").dialogue().expectLine("So...I ate everyone.")
                    .expectMenu("Who are you?", "What are you doing here?", "Prepare to die, troll!", "Err, I've got to be going now.");
            // F: a logout inside the overlook (the session's order: quest hooks, then the instance) keeps stage 50 and saves the real ledge
            Native950QuestHooks.onLogout(k.p()); Native950Instances.onLogout(k.p());
            k.check(e.instance.released() && k.p().matches(OVERLOOK), "logout released the overlook and put the player on the real ledge, at " + k.p());
            k.relog().expectStage(MET_MAP, T).check(k.p().matches(OVERLOOK), "the saved position is the real ledge");
            k.object(rocks, "Climb").expectTranscript("me: That looks dangerous. I'll need a good reason before I venture that way.").dialogue().tick(1)
                    .check(k.p().getPlane() == 0, "the rocks by the top entrance are not climbed at stage 50").expectStage(MET_MAP, T);
            k.object(topEntrance, "Enter").tick(2).check(k.p().matches(TUNNEL_END), "the top entrance leads back into the tunnel once The Map is found");
            m = mark(k); k.object(hole, "Exit").tick(3);
            e = Native950QDeathPlateauEncounter.of(k.p());
            k.check(e != null && e.instance.containsTile(k.p()) && e.map != null && e.map.getId() == THE_MAP, "a new overlook with The Map waiting")
                    .expectNoLine("Will you look at that").check(frames(k, m, ServerPacket.CAM_LOOKAT) == 0, "no second cutscene");
            k.talk(e.map).expectTranscript("me: Err...hello?", "npc: 'ullo.").expectMenu("Who are you?", "What are you doing here?", "Prepare to die, troll!", "Err, I've got to be going now.");
            // F without the walk-close path: moved out of The Map's reach with his menu still open, "Prepare to die, troll!" angers nobody
            displace(k, e.instance.tileOf(new WorldTile(2848, 3606, 0)));
            k.choose("Prepare to die, troll!").tick(1).expectStage(MET_MAP, T).expectNoDialogue()
                    .check(Native950QDeathPlateauEncounter.of(k.p()).map == e.map && e.map.getId() == THE_MAP, "The Map is still the talking form");
            k.talk(e.map).expectMenu("Who are you?", "What are you doing here?", "Prepare to die, troll!", "Err, I've got to be going now.");
            k.expectFails("stage 55 before angering The Map", () -> k.expectStage(MAP_ANGRY));
            k.choose("Err, I've got to be going now.").expectLine("No! You is food! I eat you!").cont().tick(1).expectStage(MAP_ANGRY, T).expectNoDialogue();
            k.replay().expectRejected().expectStage(MAP_ANGRY, T);                       // the consumed answer cannot anger him twice
            NPC angry = Native950QDeathPlateauEncounter.of(k.p()).map;
            k.check(angry != null && angry.getId() == THE_MAP_ANGRY && e.instance.npcs().contains(angry) && e.instance.npcs().size() == 1, "The Map turned angry inside the instance");
            k.check(Native950World.getInstance().nativeCombat().supports(angry) && Native950QDeathPlateauEncounter.of(k.p()).map == angry, "the angry Map fights with its boss profile");
            // "The Map attacks the player.": world ticks in the combat phase order, no HP refill, the player not attacking
            k.check(mapAttacks(k, angry, 30), "the angered Map attacks the player (a hit from 15101 lands)")
                    .check(k.chat().stream().noneMatch(s -> s.contains("cannot attack you")), "no combat refusal reaches the chat: " + k.chat());
            // F again at 55: logout, relog, back through the top entrance and the hole: the angry Map is back
            Native950QuestHooks.onLogout(k.p()); Native950Instances.onLogout(k.p());
            k.relog().expectStage(MAP_ANGRY, T).object(topEntrance, "Enter").tick(2).object(hole, "Exit").tick(3);
            e = Native950QDeathPlateauEncounter.of(k.p());
            angry = e == null ? null : e.map;
            k.check(angry != null && angry.getId() == THE_MAP_ANGRY && e.instance.containsTile(k.p()), "coming back at stage 55 builds the overlook with the angry Map");
            k.check(mapAttacks(k, angry, 30), "after re-entry at 55 the angry Map attacks the player once they have landed")
                    .check(k.chat().stream().noneMatch(s -> s.contains("cannot attack you")), "no combat refusal reaches the chat: " + k.chat());
            // a death by the other lethal path (applyHit -> Player.sendDeath; a safe death, so nothing is escrowed) inside the overlook:
            // the player recovers at the hub, the square is released, stage 55 is kept, and the hole builds a new overlook
            Native950Instances.Instance dying = e.instance;
            k.p().getTemporaryAttributtes().put("safedeath", Boolean.TRUE);
            k.p().applyHit(new Hit(k.p(), k.p().getHitpoints(), Hit.HitLook.REGULAR_DAMAGE));
            WorldTile hub = Native950Death.hub(k.p());
            for (int i = 0; i < 20 && !(k.p().matches(hub) && dying.released()); i++) { k.tick(1); Native950Instances.sweep(k.p()); }
            k.tick(1).check(k.p().matches(hub) && !k.p().isDead(), "an applyHit death inside the overlook recovers at the hub " + hub + ", at " + k.p())
                    .check(dying.released() && Native950QDeathPlateauEncounter.of(k.p()) == null, "the overlook square is released and the encounter gone")
                    .expectStage(MAP_ANGRY, T);
            k.object(topEntrance, "Enter").tick(2).object(hole, "Exit").tick(3);
            e = Native950QDeathPlateauEncounter.of(k.p());
            angry = e == null ? null : e.map;
            k.check(angry != null && angry.getId() == THE_MAP_ANGRY && e.instance.containsTile(k.p()), "after the death the hole builds the overlook with the angry Map again");
            k.expectFails("stage 60 before the kill", () -> k.expectStage(MAP_KILLED));

            // ---- 10. Kill The Map through the native combat owner; the automatic return -------------------------------------------
            k.kill(angry).expectStage(MAP_KILLED, T).tick(8);
            k.check(k.p().matches(OVERLOOK), "returned to the real overlook after the kill, at " + k.p())
                    .expectLine("I think that takes care of him. I'll just take that tunnel or teleport back and speak to Denulth.");
            Native950Instances.sweep(k.p()); k.tick(1).check(e.instance.released(), "the overlook square is released once the player is outside");
            k.dialogue().object(k.object(ROCKS, 2846, 3620, 0), "Climb").expectMessage("You think you'll be better off trying to get back down to town through the tunnel you came through.")
                    .check(k.p().getY() < 3620, "the rocks are not climbed");
            k.dialogue().object(topEntrance, "Enter").tick(2).check(k.p().matches(TUNNEL_END), "the tunnel's top entrance works after the kill, at " + k.p());
            k.relog();

            // ---- 11. Denulth: the overlook, the ambush, completion --------------------------------------------------------------
            k.check(!Native950Achievements.complete(k.p(),31), "The actual commander kill alone does not complete Death Plateau");
            k.mark().talk(denulth).expectTranscript("me: I've found a hidden overlook point", "Everything goes black...", "The Imperial Guard ambushes the trolls.",
                    "npc: That went very well.");
            k.expectCompleted(qp, REWARD_LINES).expectStage(COMPLETE, T | Native950QuestRewards.DELIVERED).expectItem(QUEST_LAMP, 3);
            k.check(Native950Achievements.complete(k.p(),31)&&k.p().getVarsManager().getValue(2339)==0,
                    "Denulth's actual completion awards31 through canonical definition140 without the old quest variable");
            k.relog().expectVar(1297, qp + 1).expectStatus(2);
            k.check(Native950Achievements.complete(k.p(),31), "Death Plateau achievement survives the actual character relog");
            if (completed != null) { completed.accept(k.p()); return; }

            // ---- I/J: post-quest visibility, lines, no second reward ----------------------------------------------------------------
            k.at(CAVE_INSIDE).expectVisible(sabbot, false).at(SABBOT_POST_TILE.getX() + 1, SABBOT_POST_TILE.getY() - 1, 2).expectVisible(postSabbot, true);
            k.at(2854, 3615, 0).expectVisible(commander, true);
            Native950QuestTestFixture stranger = k.viewer("dpstranger", 2855, 3615, 0);             // a stage-0 player beside the commander does not see him
            k.expectNpcVisible(stranger, commander, false);
            stranger.move(2270, 4757, 0); k.expectNpcVisible(stranger, sabbot, true).at(2269, 4757, 0).expectVisible(sabbot, false); // cave Sabbot: per viewer
            k.mark().talk(denulth, "See you about, Denulth!").expectTranscript("npc: Welcome back friend!", "npc: Saradomin be with you, friend!").expectNoReward();
            k.talk(denulth, "How goes your fight with the trolls?", "See you about, Denulth!").expectLine("We have pinned them down thanks to the vantage point on the cliffs that you found.");
            k.talk(postSabbot, "I think that's it for now.").expectTranscript("me: Hello Sabbot, how's it going?");            // his ordinary post-quest transcript
            k.talk(freda).expectTranscript("me: Hello, Freda.", "I heard from some of the boys in town").walkAway().expectNoDialogue();
            ordinaryDunstan(k, dunstan);                                                            // stage 65: his ordinary conversation again
            // the ambush archers: drawn from 65 only (a stage-0 stranger beside them does not see them), each with his own lines
            k.at(2853, 3612, 0).expectVisible(archerA, true).expectVisible(archerB, true);
            stranger.move(2855, 3615, 0); k.expectNpcVisible(stranger, archerA, false).expectNpcVisible(stranger, archerB, false);
            k.talk(archerA).expectTranscript("me: How are things going?", "npc: Eh, I can't complain.", "me: Are you having any trouble with the trolls?")
                    .expectLine("trapped in the store room").expectNoDialogue();
            k.talk(archerB).expectTranscript("me: How are things going?", "npc: G'day mate. Things are goin' great.", "npc: Beats bein' stuck in a castle all day, mate!")
                    .expectNoDialogue();
            // Freda's climbing boots after the quest (Transcript:Freda): 12 coins, only while none are owned; worn freely afterwards
            k.p().setMoneyPouchValue(0);
            k.talk(freda, "Can I buy some Climbing boots?", "Buy standard boots for 12gp.").expectLine("I don't see why not. Let me see what I've got in your size.")
                    .expectMessage("You can not afford that.").expectLine("Oops, it looks like you're a little short there. That's 12 gold you need to buy these boots.")
                    .expectMessage("Freda's shop is not available yet.").expectItem(CLIMBING_BOOTS, 0).expectNoDialogue();
            k.give(COINS, BOOTS_PRICE).fill(0).talk(freda, "Can I buy some Climbing boots?", "Buy standard boots for 12gp.")
                    .expectLine("Sorry, you don't have anywhere to put these.").expectItem(CLIMBING_BOOTS, 0).expectItem(COINS, BOOTS_PRICE).unfill();
            m = mark(k); talkThrough(k, freda, "Can I buy some Climbing boots?", "Buy standard boots for 12gp.").expectItem(CLIMBING_BOOTS, 1).expectItem(COINS, 0)
                    .expectMessage("Freda's shop is not available yet."); itemBox(k, m, "You purchase the climbing boots.");
            k.give(COINS, BOOTS_PRICE).talk(freda, "Can I buy some Climbing boots?", "Buy standard boots for 12gp.").expectItem(CLIMBING_BOOTS, 1).expectItem(COINS, BOOTS_PRICE)
                    .expectNoLine("You purchase").take(COINS);                                                       // owned already: no second pair
            k.item(CLIMBING_BOOTS, "Wear").expectWorn(CLIMBING_BOOTS).expectNoChat("The sherpa's feet must be very small");
            // lamps: rub one (100 XP, any skill), lose one, Denulth replaces exactly the lost one
            k.mark().item(QUEST_LAMP, "Rub").expectMenu("Attack", "Defence", "Strength", "Constitution", "More...").choose("Attack").tick(1)
                    .expectItem(QUEST_LAMP, 2).expectXp(Skills.ATTACK, 100).expectMessage("The lamp grants you 100 Attack XP.");
            m = mark(k); talkThrough(k.take(QUEST_LAMP).give(QUEST_LAMP, 1), denulth, "See you about, Denulth!").expectItem(QUEST_LAMP, 2);   // 1 rubbed + 1 lost + 1 held
            itemBox(k, m, "Denulth hands you your reward.");
            k.mark().talk(denulth, "See you about, Denulth!").expectItem(QUEST_LAMP, 2).expectNoLine("Can I have those reward lamps").expectNoReward();
            k.relog();

            // ---- supply run 1 (Supply and Demand): Denulth's crate, the Ambush Commander's lamps, the outpost varbit ---------------
            k.check(!Native950Achievements.complete(k.p(),2210), "Quest completion alone does not award five supply runs");
            supplyCombat(k,9);
            k.talk(denulth, "Do you need any more help from me?").expectMessage("You need a combat level of 10 to take the next crate of supplies.").expectItem(supplies(1),0);
            supplyCombat(k,10);
            k.talk(denulth, "Do you need any more help from me?", "See you about, Denulth!").expectItem(supplies(1), 1).expectLine("Here, take these supplies up to the Ambush Commander");
            k.talk(denulth, "Do you need any more help from me?", "See you about, Denulth!").expectItem(supplies(1), 1).expectLine("if you wouldn't mind delivering those supplies");
            k.fill(0).talk(commander).expectMessage("You do not have enough room for the reward lamps.").expectItem(supplies(1),1).expectVarbit(RUNS_VARBIT,0);
            k.check(!Native950Achievements.complete(k.p(),2210), "Refused delivery keeps the crate and achievement progress unchanged");k.unfill();
            k.talk(commander).expectItem(supplies(1), 0).expectItem(runLamp(1), 3).expectVarbit(RUNS_VARBIT, 1)
                    .expectLine("Thanks. These supplies will come in handy. Here, have your reward.");
            k.expectStage(COMPLETE, withQuestLamps(withRuns(T, 1), 1) | Native950QuestRewards.DELIVERED); // one quest lamp rubbed, one run
            k.mark().item(runLamp(1), "Rub").choose("More...").choose("Magic").tick(1).expectXp(Skills.MAGIC, 180).expectItem(runLamp(1), 2);
            k.relog().expectVarbit(RUNS_VARBIT, 1);
            k.check(!Native950Achievements.complete(k.p(),2210), "One saved supply run is insufficient");
            for(int run=2;run<=MAX_RUNS;run++){
                int need=RUN_COMBAT[run-1];supplyCombat(k,need-1);
                k.talk(denulth,"Do you need any more help from me?").expectMessage("You need a combat level of "+need+" to take the next crate of supplies.").expectItem(supplies(run),0).expectVarbit(RUNS_VARBIT,run-1);
                supplyCombat(k,need);
                k.talk(denulth,"Do you need any more help from me?","See you about, Denulth!").expectItem(supplies(run),1);
                k.check(!Native950Achievements.complete(k.p(),2210), "Taking crate "+run+" does not count as its delivery");
                k.talk(commander).expectItem(supplies(run),0).expectItem(runLamp(run),3).expectVarbit(RUNS_VARBIT,run);
                k.check(Native950Achievements.complete(k.p(),2210)==(run==MAX_RUNS), "Only the fifth actual delivery awards2210; run "+run);
                k.mark().talk(commander).expectNoReward().expectVarbit(RUNS_VARBIT,run);
                k.relog().expectVarbit(RUNS_VARBIT,run);
                k.check(Native950Achievements.complete(k.p(),2210)==(run==MAX_RUNS), "Actual character relog preserves delivery progress "+run);
            }
            k.mark().talk(denulth,"See you about, Denulth!").expectNoReward().expectVarbit(RUNS_VARBIT,MAX_RUNS);
            k.check(Native950Achievements.complete(k.p(),2210), "The exhausted five-run activity keeps the achievement complete");

            // ---- H: the full-backpack completion: lamps owed across a relog, then claimed once --------------------------------------
            k.clearBackpack().stage(MAP_KILLED, SANDWICHES).fill(0).mark().talk(denulth).expectStage(COMPLETE, SANDWICHES).expectItem(QUEST_LAMP, 0)
                    .check(k.groundGainsSinceMark().isEmpty(), "nothing dropped at the player's feet: " + k.groundGainsSinceMark())
                    .expectMessage("You do not have enough room for your reward; it will wait until you make room.");
            k.expectCompleted(qp, REWARD_LINES + "<br>Make room in your backpack, then collect your lamps from Commander Denulth.");
            k.relog().unfill().mark(); m = mark(k);
            talkThrough(k, denulth, "See you about, Denulth!").expectLine("Can I have those reward lamps that you owe me?").expectItem(QUEST_LAMP, 3)
                    .expectStage(COMPLETE, SANDWICHES | Native950QuestRewards.DELIVERED);
            itemBox(k, m, "Denulth hands you your reward.");
            k.mark().talk(denulth, "See you about, Denulth!").expectNoLine("Can I have those reward lamps").expectNoReward();

            // ---- the claims' edges at every resting stage: Freda from 5 (her ordinary transcript before), Dunstan only at 15 and 30 --
            int rowStage = q.stage(k.p()), rowFlags = q.flags(k.p());
            for (int s : new int[]{0, STARTED, SABBOT_HELPED, BOOTS, SPIKED, SURVEY, SURVEY_READ, WALL_MINED, MET_MAP, MAP_ANGRY, MAP_KILLED, COMPLETE}) {
                k.stage(s, 0).check(q.handlesNpc(k.p(), freda, 1) == (s >= STARTED), "Freda is claimed at stage " + s + " exactly when it is 5 or more")
                        .check(q.handlesNpc(k.p(), dunstan, 1) == (s == BOOTS || s == SPIKED), "Dunstan is claimed at stage " + s + " exactly when it is 15 or 30");
            }
            k.stage(rowStage, rowFlags).expectStage(COMPLETE, rowFlags);

            // ---- K: malformed rows ----------------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{20, 0}, new int[]{25, 0}, new int[]{SURVEY_READ, SANDWICHES}, new int[]{70, 0}, new int[]{STARTED, 1},
                    new int[]{COMPLETE, withRuns(0, 6)}, new int[]{COMPLETE, withRunLamps(withRuns(0, 1), 2, 1)});
            Native950Instances.releaseAll();
            k.summary("Sabbot, the Ambush Commander and his two archers placed once, the 910 Sabbot copies hidden, per-viewer stage NPCs; the rocks by the top"
                    + " entrance (player's line at 0 and 50, message at 60); Not Right Now, requirement gate, walked-away, displaced (guard) and replayed answers,"
                    + " Accept; Sabbot's route talk, Freda (full backpack, item on Freda), boot refusals, lost boots/spiked boots/survey replaced, Dunstan (and his"
                    + " stage-30 menu), Freda and Dunstan unclaimed outside their stages (ordinary TSV talk at 0, Dunstan at 35 and 65; claims checked at every resting stage), the survey hand-over taking every pair carried (veto), reading it and Sabbot's reading, a stale wall form refused, mining with the"
                    + " tool-belt pickaxe, the collapse (varbit 10849 0->1->2->3), sandwiches (eaten: 425 LP, food delay), seven tunnel obstacles in wiki order for"
                    + " 48 base Agility XP in total (reverse and repeated crossings pay nothing; no walk route across any), a hole exit with every free map square held (stage kept at 45, no cutscene), the overlook instance (camera, scene,"
                    + " Tremble), logout/relog inside it at 50 and 55, both ways to anger The Map, The Map attacking after anger and after re-entry, an applyHit"
                    + " death inside it (hub, square released), his kill through native combat and the automatic return, completion " + qp + " -> " + (qp + 1)
                    + " QP with 3 reward lamps, post-quest lines, the archers' lines, Freda's 12-coin climbing boots (short, no room, bought, owned) worn after"
                    + " the quest, a rubbed and a replaced lamp, five actual supply runs (all combat thresholds, full-backpack refusal, varbit10857 and achievement2210 across relogs), the lamps owed with a full backpack and claimed"
                    + " once, 7 malformed rows, a relog after every stage");
    }

    /**
     * {@link Native950QuestAcceptanceKit#dialogue} that also continues the chatbox item box (1189): the kit's dialogue()
     * stops at it and its cont() decodes it as 1189:15, while the box is answered at 1189:20 (the fixture's own cont()).
     * Each item-box Continue is still a real encrypted opcode-101 frame, checked here as decoded by the router.
     */
    static Native950QuestAcceptanceKit through(Native950QuestAcceptanceKit k, Object... choices) {
        int used = 0;
        for (int guard = 0; guard < 300 && k.conversing(); guard++) {
            int face = k.f.dialogue();
            if (face == 1189) {
                k.f.cont();
                com.rs.network.protocol.modern950.Native950Actions.Action a = k.decoded();
                k.check(a instanceof com.rs.network.protocol.modern950.Native950Actions.DialogueClickAction
                        && ((com.rs.network.protocol.modern950.Native950Actions.DialogueClickAction) a).interfaceId() == 1189
                        && ((com.rs.network.protocol.modern950.Native950Actions.DialogueClickAction) a).componentId() == 20, "item box Continue decoded as 1189:20, got " + a);
            } else if (face == 1188) { if (used == choices.length) break; k.choose(choices[used++]); }
            else if (face == 1184 || face == 1191 || face == 1186) k.cont();
            else break;
        }
        return k.check(used == choices.length, "all " + choices.length + " choices were offered, used " + used);
    }
    static Native950QuestAcceptanceKit talkThrough(Native950QuestAcceptanceKit k, NPC n, Object... choices) { return through(k.open(n), choices); }
    /**
     * Freda's ordinary "Before Death Plateau" conversation (npc-transcripts-950.tsv, quest=29 status 0): her greeting and
     * her three-option menu, without the quest's "Do you know of any other way through the mountains?".
     */
    /** Fixture levels for exact below/at threshold checks; the supply dialogue still owns admission. */
    private static void supplyCombat(Native950QuestAcceptanceKit k,int target){
        k.giveSkills(Skills.ATTACK,1,Skills.STRENGTH,1,Skills.DEFENCE,1,Skills.HITPOINTS,10,Skills.RANGE,1,
                Skills.PRAYER,1,Skills.MAGIC,1,Skills.SUMMONING,1,Skills.NECROMANCY,1);
        for(int defence=2;defence<=99&&k.p().getSkills().getCombatLevel()<target;defence++)k.giveSkills(Skills.DEFENCE,defence);
        k.check(k.p().getSkills().getCombatLevel()==target,"Supply-run fixture has exact combat level "+target);
    }

    static void ordinaryFreda(Native950QuestAcceptanceKit k, NPC freda) {
        k.talk(freda).expectTranscript("me: Hello!", "npc: Well hello there! My, you're a cheerful one! How can I help you?")
                .expectMenu("Who are you?", "Aren't you afraid of the trolls up here?", "That's all, thanks.")
                .dialogue("That's all, thanks.").expectLine("Oh? Well you take care on your way back.").expectNoDialogue();
    }
    /**
     * Dunstan's ordinary conversation (npc-transcripts-950.tsv): "Hi! Did you want something?" and his repair offer, never
     * the quest's menu ("Can you put some fresh spikes on these climbing boots for me?" / "...spikes on my climbing boots?").
     */
    static void ordinaryDunstan(Native950QuestAcceptanceKit k, NPC dunstan) {
        k.talk(dunstan).expectTranscript("me: Hi!", "npc: Hi! Did you want something?", "Can you repair my items for me?",
                "npc: Of course I can, though the materials may cost you. Just hand me what you've got and I'll have a look.")
                .expectNoLine("spikes").expectNoLine("What can I do for you?").expectNoDialogue();
    }
    /**
     * Holds every map square {@code Native950Instances}' allocator could hand out (in its region range, no cache map group,
     * no {@code MapBuilder} region, not already held), as a full server does, runs {@code during}, then frees exactly those
     * squares again. Returns how many were held.
     */
    @SuppressWarnings("unchecked")
    static int squaresExhausted(Runnable during) {
        java.util.Map<Integer, Native950Instances.Instance> byRegion;
        int minX, maxX, minY, maxY;
        try {
            java.lang.reflect.Field f = Native950Instances.class.getDeclaredField("BY_REGION"); f.setAccessible(true);
            byRegion = (java.util.Map<Integer, Native950Instances.Instance>) f.get(null);
            minX = staticInt("MIN_REGION_X"); maxX = staticInt("MAX_REGION_X"); minY = staticInt("MIN_REGION_Y"); maxY = staticInt("MAX_REGION_Y");
        } catch (ReflectiveOperationException e) { throw new AssertionError("Native950Instances allocator state: " + e, e); }
        com.rs.cache.filestore.store.Index maps = com.rs.cache.Cache.STORE.getIndexes()[5];
        java.util.List<Integer> held = new java.util.ArrayList<>();
        for (int rx = minX; rx <= maxX; rx++) for (int ry = minY; ry <= maxY; ry++) {
            int id = rx << 8 | ry, archive = com.rs.utils.Utils.getMapArchiveId(rx, ry);
            if (byRegion.containsKey(id) || com.rs.game.MapBuilder.regionExists(id) || maps.fileExists(archive, 3) || maps.fileExists(archive, 0)) continue;
            byRegion.put(id, null); held.add(id);
        }
        try { during.run(); } finally { for (Integer id : held) byRegion.remove(id); }
        return held.size();
    }
    private static int staticInt(String name) throws ReflectiveOperationException {
        java.lang.reflect.Field f = Native950Instances.class.getDeclaredField(name); f.setAccessible(true); return f.getInt(null);
    }
    /**
     * Moves the player server-side (a knock-back, a scripted move) WITHOUT the walk input that closes conversations, so an
     * answer sent next reaches the open script and only the module's own guards can refuse it.
     */
    static void displace(Native950QuestAcceptanceKit k, WorldTile to) {
        com.rs.game.player.Player p = k.p();
        p.resetWalkSteps(); p.setLocation(new WorldTile(to)); com.rs.game.World.updateEntityRegion(p);
        k.check(k.conversing() && p.matches(to), "displaced to " + to + " with the conversation still open");
    }
    /**
     * World ticks in {@code Native950World.worldTick}'s phase order (the kit's kill() loop without its HP refill and without
     * the player attacking): true once a hit whose source is {@code map} lands on the player. The player is attached to the
     * native combat owner for the check (as a live session is) and detached after it.
     */
    static boolean mapAttacks(Native950QuestAcceptanceKit k, NPC map, int ticks) {
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        com.rs.game.player.Player p = k.p();
        combat.attach(p); k.f.sync();
        boolean[] hit = {false};
        try {
            for (int i = 0; i < ticks && !hit[0]; i++) {
                java.util.List<NPC> roster = worldNpcs();
                k.f.worldTick(combat::beforeMovement, () -> {
                    for (NPC m : roster) m.processNative950Movement();
                    combat.afterMovement();                                  // the creature's swing lands its hit mask here
                    if (p.getNextHits() != null) for (Hit h : p.getNextHits()) if (h.getSource() == map) hit[0] = true;
                });
                for (NPC m : roster) m.resetMasks();
            }
        } finally { combat.detach(p); p.setHitpoints(p.getMaxHitpoints()); }
        return hit[0];
    }
    /** {@code Native950World}'s own NPC roster (the NPCs its world tick moves), copied (as the kit's kill() reads it). */
    @SuppressWarnings("unchecked")
    private static java.util.List<NPC> worldNpcs() {
        try {
            java.lang.reflect.Field roster = Native950World.class.getDeclaredField("npcs"); roster.setAccessible(true);
            return new java.util.ArrayList<>((java.util.List<NPC>) roster.get(Native950World.getInstance()));
        } catch (ReflectiveOperationException e) { throw new AssertionError("Native950World.npcs: " + e, e); }
    }
    /** Frames of {@code kind} the client was sent since frame {@code from}. */
    static int frames(Native950QuestAcceptanceKit k, int from, ServerPacket kind) {
        int n = 0; for (int i = from; i < k.f.frames.size(); i++) if (k.f.frames.get(i).kind == kind) n++; return n;
    }
    /** The fixture's frame count: the start of a step for {@link #itemBox}. */
    static int mark(Native950QuestAcceptanceKit k) { return k.f.frames.size(); }
    /** The chatbox item box (1189, script 3449) carried {@code text} since frame {@code from}; the kit's transcript records 1184/1191/1186 only. */
    static void itemBox(Native950QuestAcceptanceKit k, int from, String text) {
        byte[] want = text.getBytes(java.nio.charset.Charset.forName("windows-1252"));
        for (int i = from; i < k.f.frames.size(); i++) if (contains(k.f.frames.get(i).body, want)) { k.check(true, ""); return; }
        k.check(false, "item box '" + text + "' sent since frame " + from);
    }
    private static boolean contains(byte[] hay, byte[] needle) {
        outer: for (int i = 0; i + needle.length <= hay.length; i++) { for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer; return true; }
        return false;
    }
    /**
     * Walks (opcode 88) to the obstacle's stand tile, checks no walk route joins the two sides, sends the object's real option
     * (encrypted, decoded by the router's transport and checked here), and requires the landing on the far side.
     */
    static void crossFrom(Native950QuestAcceptanceKit k, int id, int x, int y, int plane, String option, WorldTile stand, WorldTile landing) {
        WorldObject o = k.object(id, x, y, plane);
        if (stand.getPlane() == k.p().getPlane() && !k.p().matches(stand)) k.walkTo(stand.getX(), stand.getY());
        k.check(k.p().matches(stand), "standing on " + stand + " to use " + id + ", at " + k.p());
        if (stand.getPlane() == landing.getPlane()) walkRefused(k, stand, landing);
        String[] ops = o.getDefinitions().options; int op = -1;
        for (int i = 0; ops != null && i < ops.length; i++) if (option.equals(ops[i])) op = i + 1;
        k.check(op > 0, id + " offers " + option);
        k.f.objectClick(o, op, id);
        com.rs.network.protocol.modern950.Native950Actions.Action a = k.decoded();
        final int sent = op;
        k.check(a instanceof com.rs.network.protocol.modern950.Native950Actions.ObjectAction && ((com.rs.network.protocol.modern950.Native950Actions.ObjectAction) a).option() == sent
                && ((com.rs.network.protocol.modern950.Native950Actions.ObjectAction) a).objectId() == id, "object option decoded as " + op + " on " + id + ", got " + a);
        k.tick(6).check(k.p().matches(landing), option + " " + id + " at " + x + "," + y + "," + plane + " lands on " + landing + ", at " + k.p());
    }
    /** The two stand tiles of an obstacle are not joined by any walk route (it cannot be skipped by walking). */
    static void walkRefused(Native950QuestAcceptanceKit k, WorldTile from, WorldTile to) {
        int steps = com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER, from.getX(), from.getY(), from.getPlane(), 1,
                new com.rs.game.route.strategy.FixedTileStrategy(to.getX(), to.getY()), true);
        k.check(steps < 0 || com.rs.game.route.RouteFinder.lastIsAlternative(), "no walk route across the obstacle from " + from + " to " + to);
    }
}
