package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import com.rs.network.protocol.modern950.Native950Actions;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QDragonSlayer.*;

/**
 * Dragon Slayer from the Guildmaster's offer to Oziach's reward through {@link Native950QuestAcceptanceKit}: every Quick guide
 * step is a real encrypted input (talk, menu choices, NPC/object options, item on object, item on item, Take, Attack through
 * native combat ticks) in the wiki's order, with a relog after every stage and the stale, forged and vetoed inputs around it.
 *
 * <p>Wall doors are clicked from the tile the player walked to ({@link #walkBeside} = a real encrypted walk routed through the
 * maze), not from the kit's approach tile: the kit's {@code object/use/objectAs} stand on the first free tile around the
 * object, which for a wall door is whichever side comes first in its scan, so a door could only ever be tried in one
 * direction (reported in the pass report's Friction section).
 */
public final class Native950QDragonSlayerAcceptance {
    static final String REWARD_LINES = "2 Quest Points<br>18,650 Strength XP lamp<br>18,650 Defence XP lamp<br>A rune platebody<br>Anti-dragon shield<br>"
            + "Access to Crandor, Melzar's Maze and the dragon crest on herald capes";
    private static Method step;

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Dragon Slayer", KEY, new WorldTile(3190, 3362, 0), k -> {
            step = Native950QuestAcceptanceKit.class.getDeclaredMethod("step"); step.setAccessible(true);
            com.rs.utils.data.parsers.misc.ShopsDataParser.init(); // the live server loads the stores at boot; the kit does not (Oziach's Armour)
            Native950QDragonSlayer q = (Native950QDragonSlayer) Native950QuestRegistry.implementation(KEY);
            k.check(q != null, "the registry built Native950QDragonSlayer from the module table");

            // ---- A/B: pins ran in main(); the maze creatures and Crandor's Ned placed once; the standing NPCs used ------------------
            k.populate(region -> Native950QuestSpawns.ensure(q, region), 18, new WorldTile(2900, 9587, 0), new WorldTile(2932, 9642, 0), CRANDOR_NED_TILE);
            k.liveWorld(GUILDMASTER_TILE, OZIACH_TILE, DUKE_TILE, ORACLE_TILE, KLARENSE_TILE, WORMBRAIN_TILE, DRAYNOR_NED_TILE, new WorldTile(2957, 3513, 0), ELVARG_TILE,
                    new WorldTile(2937, 3246, 0), new WorldTile(3050, 9839, 0), new WorldTile(2833, 3255, 0), new WorldTile(2836, 9600, 0));
            for (Object[] row : new Object[][]{{GUILDMASTER, GUILDMASTER_TILE}, {OZIACH, OZIACH_TILE}, {DUKE, DUKE_TILE}, {ORACLE_NPC, ORACLE_TILE}, {KLARENSE, KLARENSE_TILE},
                    {WORMBRAIN, WORMBRAIN_TILE}, {NED, DRAYNOR_NED_TILE}, {NED, SHIP_NED_TILE}, {JENKINS, JENKINS_TILE}, {SHIP_NED, CRANDOR_NED_TILE}})
                k.expectPlacedOnce((Integer) row[0], (WorldTile) row[1]);
            NPC gm = k.npc(GUILDMASTER, GUILDMASTER_TILE), oziach = k.npc(OZIACH, OZIACH_TILE), duke = k.npc(DUKE, DUKE_TILE), oracle = k.npc(ORACLE_NPC, ORACLE_TILE),
                    klarense = k.npc(KLARENSE, KLARENSE_TILE), wormbrain = k.npc(WORMBRAIN, WORMBRAIN_TILE), ned = k.npc(NED, DRAYNOR_NED_TILE), shipNed = k.npc(NED, SHIP_NED_TILE),
                    jenkins = k.npc(JENKINS, JENKINS_TILE), crandorNed = k.npc(SHIP_NED, CRANDOR_NED_TILE), bentnoze = k.npc(BENTNOZE, 2958, 3513, 0), dataElvarg = k.npc(ELVARG, ELVARG_TILE);
            NPC rat = k.npc(RAT_KEY, 2900, 9587, 0), ghost = k.npc(GHOST_KEY, 2899, 9584, 1), skeleton = k.npc(SKELETON_KEY, 2894, 9586, 2), zombie = k.npc(ZOMBIE_KEY, 2932, 9642, 0),
                    melzar = k.npc(MELZAR, 2929, 9649, 0), demon = k.npc(LESSER_DEMON, 2936, 9650, 0);
            WorldObject tower = k.object(TOWER_ENTRANCE, 2937, 3246, 0), stairs = k.object(STONE_STAIRS, 2925, 9584, 0), mazeDoor = k.object(MAZE_DOOR, 2912, 9584, 0),
                    redNW = k.object(RED_DOOR, 2897, 9589, 0), redMid = k.object(RED_DOOR, 2897, 9584, 0), ladder1 = k.object(1747, 2899, 9592, 0), orange = k.object(ORANGE_DOOR, 2902, 9589, 1),
                    ladder2 = k.object(1747, 2905, 9590, 1), yellow = k.object(YELLOW_DOOR, 2895, 9585, 2), ladder3 = k.object(1746, 2911, 9576, 2), ladder4 = k.object(1746, 2908, 9576, 1),
                    down = k.object(BASEMENT_LADDER_DOWN, 2903, 9576, 0), blue = k.object(BLUE_DOOR, 2931, 9644, 0), magenta = k.object(MAGENTA_DOOR, 2929, 9652, 0),
                    green = k.object(GREEN_DOOR, 2936, 9655, 0), chest = k.object(MELZAR_CHEST, 2935, 9657, 0), chestLadder = k.object(BASEMENT_LADDER, 2939, 9657, 0),
                    exit = k.object(EXIT_DOOR, 2909, 9588, 0), magicDoor = k.object(MAGIC_DOOR, 3050, 9839, 0), thalzarChest = k.object(THALZAR_CHEST, 3057, 9841, 0),
                    deck = k.object(DECK, 3048, 3210, 0), hole = k.object(25154, 2833, 3255, 0), lowWall = k.object(LOW_WALL, 2846, 9635, 0), secretWall = k.object(SECRET_WALL, 2836, 9600, 0);
            k.giveSkills(Skills.ATTACK, 99, Skills.STRENGTH, 99, Skills.DEFENCE, 99, Skills.HITPOINTS, 99, Skills.RANGE, 60, Skills.MAGIC, 60, Skills.PRAYER, 50);

            // ---- C: nothing before the start; the stage-bearing NPCs follow their cache tables -----------------------------------------
            k.at(3050, 3207, 0).expectVisible(shipNed, false).expectVisible(jenkins, true).at(2850, 3237, 0).expectVisible(crandorNed, false).at(2850, 9634, 0).expectVisible(dataElvarg, false);
            // the world table's pre-rework maze creatures standing on the surface beside the tower are hidden from everyone (so inert)
            List<NPC> stale = new ArrayList<>();
            for (int id = RAT_KEY; id <= GHOST_VEIL; id++) for (int plane = 0; plane <= 2; plane++) stale.addAll(k.npcs(id, new WorldTile(2930, 3250, plane), 12));
            k.check(stale.size() == 13, "the 13 stale surface maze creatures stand in the live world, got " + stale.size());
            for (NPC n : stale) k.at(2936, 3247, n.getPlane()).expectVisible(n, false);
            k.mark().talk(oziach, "I'm not your friend.").expectTranscript("me: Good day to you.", "npc: Aye, 'tis a fair day my friend.", "npc: I'm surprised if you're anyone's friend").expectStage(0).expectNoReward();
            k.npc(oziach, "Trade").expectMessage("I ain't got nothing to sell ye, adventurer. Leave me be!");
            k.expectForm(deck, DAMAGED_DECK).object(deck, "Repair").expectLine("Hey, stay off my ship! That's private property!").dialogue().expectStage(0);

            // ---- D: the 33 quest point gate, Not Right Now, walk-away, then Accept -----------------------------------------------------
            k.talk(gm, "Can I have a quest?", "Accept Quest").expectRequirementRefusal();
            k.setPrerequisitesComplete(Native950CooksAssistant.QUEST_KEY, Native950DruidicRitual.QUEST_KEY, Native950SheepShearer.QUEST_KEY, Native950WitchsPotion.QUEST_KEY,
                    Native950RestlessGhost.QUEST_KEY, Native950GoblinDiplomacy.QUEST_KEY, Native950VampyreSlayer.QUEST_KEY, Native950ErnestTheChicken.QUEST_KEY, Native950GertrudesCat.QUEST_KEY,
                    2, 9, 78, 7, 8, 15, 23, 24, 32);
            int qp = k.questPoints();
            k.check(qp >= 33, "staged at least 33 quest points, got " + qp);
            k.talk(gm, "Can I have a quest?", "Not Right Now").expectLine("Very well. Return when are ready.").expectStage(0);
            k.talk(gm, "Can I have a quest?").expectMenu("Accept Quest", "Not Right Now").walkAway().rawChoose(1).expectRejected().expectStage(0);
            k.expectFails("stage 1 before Accept", () -> k.expectStage(STARTED));
            k.talk(gm, "Can I have a quest?", "Accept Quest").expectLine("Oziach lives in a hut, by the cliffs to the west of Edgeville.").expectStage(STARTED).expectStatus(1);
            k.replay().expectRejected().expectStage(STARTED);
            k.relog();

            // ---- stage 1: Oziach sets the task ---------------------------------------------------------------------------------------
            k.talk(gm, "Can I have a quest?").expectLine("You're already on a quest for me, if I recall correctly.").expectStage(STARTED);
            k.talk(oziach, "Can you sell me a rune platebody?", "I am a master detective.", "That's a pity. I'm not a hero.")
                    .expectTranscript("me: I solved the Sinclair murder mystery by myself!", "npc: Never 'eard of yer.", "npc: Aye, I ken tell!").expectStage(STARTED);
            k.expectFails("stage 2 before Oziach's task", () -> k.expectStage(OZIACH_TASK));
            k.talk(oziach, "Can you sell me a rune platebody?", "The Guildmaster of the Champions' Guild told me.", "I thought you were going to give me a quest.", "A dragon, that sounds like fun.")
                    .expectLine("Slay the dragon of Crandor!").expectLine("Go talk to the Guildmaster in the Champions' Guild.").expectStage(OZIACH_TASK);
            k.npc(oziach, "Trade").expectMessage("I'm not sellin' ye anything till you've slayed that dragon! Now be off wi' ye.");
            k.relog();

            // ---- stage 2: the Guildmaster's briefing (a full backpack refuses the maze key, then the key) ------------------------------
            k.fill(0).talk(gm, "I talked to Oziach...", "How can I find the route to Crandor?", "Where is Melzar's map piece?", "Okay, I'll get going!")
                    .expectLine("Ask me about Melzar's map piece again when you have enough free inventory space for the key.").expectStage(BRIEFED, TOLD_MELZAR).expectItem(MAZE_KEY, 0);
            k.unfill();
            // K (out of order, real conversations): the Guildmaster has only named Melzar so far - Klarense will not sell the ship,
            // the Duke gives no shield, the Oracle tells no riddle and Oziach still waits for the dragon; row and backpack unchanged
            k.give(COINS, 2000).mark();
            attempt(k, klarense, "I'd like to buy her.", "Yep, sounds good.");
            attempt(k, duke, "I seek a shield that will protect me from dragonbreath.", "Elvarg, the dragon of Crandor island!", "Yes", "So, are you going to give me the shield or not?");
            attempt(k, oracle, "I seek a piece of the map to the island of Crandor.");
            k.talk(oziach).expectTranscript("npc: Have ye slayed that dragon yet?", "me: Um... no.", "npc: Be off with ye then.");
            k.expectStage(BRIEFED, TOLD_MELZAR).expectItem(COINS, 2000).expectItem(SHIELD, 0).expectNoReward();
            k.take(COINS).talk(gm, "About my quest to kill the dragon...", "How can I find the route to Crandor?", "Where is Melzar's map piece?")
                    .expectLine("Adventurers sometimes go in there to prove themselves, so I can give you this key to Melzar's Maze.");
            itemBox(k); // "The Guildmaster hands you a key." (the item box, 1189)
            k.dialogue("Where is Thalzar's map piece?", "Where is Lozar's map piece?", "Where can I find the right ship?", "How can I protect myself from the dragon's breath?", "Okay, I'll get going!")
                    .expectLine("You'll need to talk to the Oracle on Ice Mountain.").expectLine("If there's still one in existence, it's probably in Port Sarim.")
                    .expectItem(MAZE_KEY, 1).expectStage(BRIEFED, TOLD_MELZAR | TOLD_THALZAR | TOLD_LOZAR | TOLD_SHIP | TOLD_SHIELD);
            k.relog();

            // ---- first map part: Melzar's Maze ----------------------------------------------------------------------------------------
            WorldObject trapdoor = k.object(TRAPDOOR, 2899, 9594, 0), brokenLadder = k.object(BROKEN_LADDER, 2896, 9594, 0), escape = k.object(BASEMENT_LADDER_NW, 2928, 9658, 0),
                    zombieExit = k.object(BASEMENT_EXIT_DOOR, 2931, 9640, 0);
            k.object(tower, "Enter").check(k.p().matches(MAZE_CORRIDOR), "the tower entrance leads down to the maze corridor, at " + k.p());
            // K: the walkway around the maze's walls is no way in for a keyless stage-3 player: the trapdoor only opens from below,
            // the outside ladder is broken, and none of the maze's ladders or doors can be reached from it (real walks and clicks)
            k.take(MAZE_KEY).mark();
            int briefed = k.flags();
            walkTile(k, 2913, 9592); walkTile(k, 2900, 9595);
            openHere(k, trapdoor, "Open"); k.expectMessage("That trapdoor can only be opened from below.");
            settle(k).check(k.p().matches(new WorldTile(2899, 9595, 0)), "the trapdoor leaves the player on the walkway, at " + k.p());
            openHere(k, brokenLadder, "Climb up"); k.expectMessage("The ladder is broken. You can't climb it.");
            settle(k).check(k.p().getPlane() == 0 && k.p().getY() >= 9594 && k.p().getY() <= 9597, "the broken ladder leaves the player on the walkway, at " + k.p());
            for (Object[] c : new Object[][]{{k.object(FLOOR_LADDER_DOWN, 2910, 9593, 0), "Climb down"}, {k.object(FLOOR_LADDER_DOWN, 2895, 9586, 0), "Climb down"},
                    {down, "Climb-down"}, {redNW, "Open"}, {exit, "Open"}}) {
                WorldObject o = (WorldObject) c[0]; WorldTile from = new WorldTile(k.p());
                openHere(k, o, (String) c[1]); k.expectRejected();
                settle(k).check(k.p().matches(from), o.getId() + " at " + o.getX() + "," + o.getY() + " cannot be used from the walkway; the player stays at " + from + ", at " + k.p());
            }
            k.expectStage(BRIEFED, briefed).expectItem(MAP_MELZAR, 0).expectNoReward();
            walkBeside(k, mazeDoor);
            openHere(k, mazeDoor, "Open"); k.expectMessage("This door is securely locked.").check(k.p().getX() > 2911, "still outside the maze");
            k.give(MAZE_KEY, 1); openHere(k, mazeDoor, "Open"); k.expectMessage("You use the key and the door opens.").tick(1)
                    .check(k.p().matches(new WorldTile(2911, 9584, 0)), "inside the maze, at " + k.p()).expectItem(MAZE_KEY, 1);
            openHere(k, mazeDoor, "Open"); settle(k).check(k.p().matches(MAZE_DOOR_OUT), "out again from inside without a key check, at " + k.p());
            // the maze key USED on the door from two tiles away: the item-on-object walk stops on 2912,9585 beside the door, not on its tile
            walkTile(k, 2914, 9586); useHere(k, MAZE_KEY, mazeDoor);
            settle(k).expectMessage("You use the key and the door opens.").tick(1).check(k.p().matches(new WorldTile(2911, 9584, 0)), "the key used from 2914,9586 opens the door, at " + k.p());
            // K (verification round 2): the hall's ordinary door (1530) leads to a landing whose ladder (1752) is broken - no way up
            // without a red key (real walk, door and ladder clicks; the player stays on the ground floor, row and items unchanged)
            WorldObject hallDoor = k.object(PLAIN_DOOR, 2899, 9578, 0);
            k.mark();
            through(k, hallDoor, 2899, 9579, 2899, 9577);
            climbRefused(k, k.object(BROKEN_LADDER, 2900, 9576, 0));
            through(k, hallDoor, 2899, 9578, 2899, 9580);
            k.expectStage(BRIEFED, briefed).expectNoReward();
            k.give(KEY_RED, 2); // setup: two spare red keys (the wiki: "carry two of each key" in case of a wrong door)
            walkTile(k, 2897, 9584);
            useHere(k, KEY_RED, redMid); // a wrong door: it opens, and the key is gone
            k.expectMessage("The key disintegrates as it unlocks the door.").tick(1).check(k.p().matches(new WorldTile(2896, 9584, 0)), "through the middle red door, at " + k.p()).expectItem(KEY_RED, 1);
            openHere(k, redMid, "Open"); k.expectMessage("The key disintegrates as it unlocks the door.").tick(1)
                    .check(k.p().matches(new WorldTile(2897, 9584, 0)), "back to the hall with the spare key, at " + k.p()).expectItem(KEY_RED, 0);
            walkTile(k, 2897, 9589);
            openHere(k, redNW, "Open"); k.expectMessage("This door is securely locked.").check(k.p().getX() == 2897, "a red door without a red key stays shut");
            k.kill(rat).pickup(KEY_RED).expectItem(KEY_RED, 1).check(!k.groundItemPresent(KEY_RED), "the key rat dropped exactly one red key");
            k.give(KEY_YELLOW, 1);
            walkTile(k, 2897, 9589);
            useHere(k, KEY_YELLOW, redNW); k.expectMessage("Nothing interesting happens.").expectItem(KEY_YELLOW, 1).check(k.p().getX() >= 2897, "a yellow key does not open a red door");
            k.take(KEY_YELLOW);
            // the red key USED from three tiles away: the item-on-object walk ends on 2897,9588, along the door's wall (the Quick guide's input)
            walkTile(k, 2900, 9586); useHere(k, KEY_RED, redNW);
            settle(k).expectMessage("The key disintegrates as it unlocks the door.").tick(1).check(k.p().matches(new WorldTile(2896, 9589, 0)), "through the north-west red door, at " + k.p());
            walkBeside(k, ladder1); k.object(ladder1, "Climb up").check(k.p().getPlane() == 1, "up the ladder to the first floor, plane " + k.p().getPlane());
            // K (verification round 2, the verifier's routes 3 and 2): the ghost room's ordinary doors lead to the north room and the
            // south-west landing, whose ladders (1752) are broken - no way to the skeletons without an orange key (real walks, door and
            // ladder clicks; the player stays on the first floor, row and items unchanged)
            int mazeFlags = k.flags();
            WorldObject northDoor = k.object(PLAIN_DOOR, 2897, 9594, 1), landingDoor = k.object(PLAIN_DOOR, 2899, 9582, 1);
            k.mark();
            through(k, northDoor, 2897, 9593, 2900, 9594);
            climbRefused(k, k.object(BROKEN_LADDER, 2901, 9594, 1));
            through(k, northDoor, 2897, 9594, 2899, 9583);
            through(k, landingDoor, 2899, 9583, 2899, 9581);
            climbRefused(k, k.object(BROKEN_LADDER, 2900, 9581, 1));
            through(k, landingDoor, 2899, 9582, 2899, 9585);
            k.check(k.p().getPlane() == 1, "still on the first floor, at " + k.p()).expectStage(BRIEFED, mazeFlags).expectItem(KEY_ORANGE, 0).expectNoReward();
            k.kill(ghost).pickup(KEY_ORANGE);
            // K (verification round 2, the verifier's route 4): a wrong orange door sends the player back (wiki, Melzar's Maze: "Only
            // one door leads players to the next floor; the rest will send them back"). With a spare key (setup): the south door ->
            // its ladder up -> the second floor's hub room -> down into the corridor behind the northernmost orange door, whose door
            // into the right room is locked -> up to the hub again -> down onto the south-west landing -> back into the ghost room
            k.give(KEY_ORANGE, 1);
            WorldObject wrongOrange = k.object(ORANGE_DOOR, 2902, 9583, 1), wrongUp = k.object(1747, 2903, 9580, 1), hubToCorridor = k.object(1746, 2911, 9593, 2),
                    corridorUp = k.object(1747, 2911, 9593, 1), hubToLanding = k.object(1746, 2900, 9581, 2), lockedDoor = k.object(PLAIN_DOOR, 2906, 9592, 1);
            walkTile(k, 2901, 9583); useHere(k, KEY_ORANGE, wrongOrange); k.expectMessage("The key disintegrates as it unlocks the door.").tick(1)
                    .check(k.p().matches(new WorldTile(2902, 9583, 1)), "through the wrong (south) orange door, at " + k.p()).expectItem(KEY_ORANGE, 1);
            climb(k, wrongUp, "Climb up", 2);
            climb(k, hubToCorridor, "Climb down", 1);
            walkTile(k, 2906, 9593); openHere(k, lockedDoor, "Open"); k.expectMessage("This door is securely locked.");
            settle(k).check(k.p().matches(new WorldTile(2906, 9593, 1)), "the corridor's door into the right orange room stays locked, at " + k.p());
            climb(k, corridorUp, "Climb up", 2);
            climb(k, hubToLanding, "Climb down", 1);
            through(k, landingDoor, 2899, 9582, 2899, 9585);
            k.check(k.p().matches(new WorldTile(2899, 9585, 1)), "the wrong door led back into the ghost room, at " + k.p()).expectStage(BRIEFED, mazeFlags).expectItem(KEY_ORANGE, 1);
            walkTile(k, 2901, 9589); useHere(k, KEY_ORANGE, orange); k.tick(1).check(k.p().matches(new WorldTile(2902, 9589, 1)), "through the orange door, at " + k.p());
            // the locked door refuses from the right room's side as well
            walkTile(k, 2906, 9592); openHere(k, lockedDoor, "Open"); k.expectMessage("This door is securely locked.");
            settle(k).check(k.p().matches(new WorldTile(2906, 9592, 1)), "the door stays locked from the right room, at " + k.p());
            walkBeside(k, ladder2); k.object(ladder2, "Climb up").check(k.p().getPlane() == 2, "up to the second floor");
            k.kill(skeleton).pickup(KEY_YELLOW);
            // K (verification round 2): the second floor's keyless way back - the east door (1530) and ladder (1746) down to the first
            // floor's east rooms, whose three ladders up (1752) are broken; their own ladder (1747) climbs back to the skeletons
            WorldObject eastDoor = k.object(PLAIN_DOOR, 2905, 9588, 2), eastDown = k.object(1746, 2909, 9586, 2), eastUp = k.object(1747, 2909, 9586, 1),
                    eastRoomDoor = k.object(PLAIN_DOOR, 2909, 9580, 1);
            int skeletonFlags = k.flags();
            k.mark();
            through(k, eastDoor, 2905, 9589, 2905, 9588);
            climb(k, eastDown, "Climb down", 1);
            climbRefused(k, k.object(BROKEN_LADDER, 2908, 9583, 1));
            climbRefused(k, k.object(BROKEN_LADDER, 2909, 9591, 1));
            through(k, eastRoomDoor, 2909, 9581, 2909, 9580);
            climbRefused(k, k.object(BROKEN_LADDER, 2905, 9579, 1));
            through(k, eastRoomDoor, 2909, 9580, 2909, 9582);
            climb(k, eastUp, "Climb up", 2);
            through(k, eastDoor, 2905, 9588, 2905, 9589);
            k.check(k.p().matches(new WorldTile(2905, 9589, 2)), "back in the skeleton room, at " + k.p()).expectStage(BRIEFED, skeletonFlags).expectNoReward();
            walkTile(k, 2895, 9586); useHere(k, KEY_YELLOW, yellow); k.tick(1).check(k.p().matches(new WorldTile(2895, 9585, 2)), "through the south-western yellow door, at " + k.p());
            walkBeside(k, ladder3); k.object(ladder3, "Climb down").check(k.p().getPlane() == 1, "down to the first floor");
            climbRefused(k, k.object(BROKEN_LADDER, 2911, 9576, 1)); // the descent is one way (round 2)
            walkBeside(k, ladder4); k.object(ladder4, "Climb down").check(k.p().getPlane() == 0, "down to the ground floor");
            climbRefused(k, k.object(BROKEN_LADDER, 2908, 9576, 0));
            walkBeside(k, down); k.object(down, "Climb-down").expectMessage("You climb down the ladder.").tick(2)
                    .check(k.p().matches(new WorldTile(2933, 9641, 0)), "down to the basement's zombie room, at " + k.p());
            k.kill(zombie).pickup(KEY_BLUE);
            walkTile(k, 2931, 9644); useHere(k, KEY_BLUE, blue); k.tick(1).check(k.p().matches(new WorldTile(2930, 9644, 0)), "through the blue door, at " + k.p());
            k.kill(melzar).pickup(KEY_MAGENTA);
            walkTile(k, 2929, 9651); useHere(k, KEY_MAGENTA, magenta); k.tick(1).check(k.p().matches(new WorldTile(2929, 9652, 0)), "through the magenta door, at " + k.p());
            k.kill(demon).pickup(KEY_GREEN);
            walkTile(k, 2936, 9655); useHere(k, KEY_GREEN, green); k.tick(1).check(k.p().matches(new WorldTile(2936, 9656, 0)), "through the green door, at " + k.p());
            k.expectFails("Melzar's map part before the chest", () -> k.expectItem(MAP_MELZAR, 1));
            k.object(chest, "Open").expectMessage("You open the chest.");
            WorldObject open = k.object(MELZAR_CHEST_OPEN, 2935, 9657, 0);
            k.objectAs(open, 1, MELZAR_CHEST).expectRejected().expectItem(MAP_MELZAR, 0); // a stale "closed" click on the opened chest is refused
            k.object(open, "Search"); itemBox(k); k.expectItem(MAP_MELZAR, 1).expectNoDialogue();
            k.object(open, "Search").expectMessage("You search the chest but find nothing of interest.").expectItem(MAP_MELZAR, 1);
            WorldTile chestSide = new WorldTile(k.p()); // the escape ladder (25038) is in the corridor behind the brown doors, not in the chest room
            openHere(k, escape, "Climb-up"); k.expectRejected(); settle(k).check(k.p().matches(chestSide), "the escape ladder cannot be reached from the chest room, at " + k.p());
            walkBeside(k, chestLadder); k.object(chestLadder, "Climb-up").tick(2).check(k.p().matches(new WorldTile(2910, 9592, 0)), "the chest room ladder climbs to the maze's exit room, at " + k.p());
            walkTile(k, 2909, 9588); openHere(k, exit, "Open"); k.tick(1).check(k.p().matches(new WorldTile(2908, 9588, 0)), "the exit door lets the player out to the hall, at " + k.p());
            openHere(k, exit, "Open"); k.expectMessage("This door is securely locked.").check(k.p().matches(new WorldTile(2908, 9588, 0)), "the exit door is one way");
            walkBeside(k, mazeDoor); openHere(k, mazeDoor, "Open"); k.tick(1).check(k.p().getX() == 2912, "out of the maze without a key");
            k.object(stairs, "Climb").check(k.p().matches(TOWER_OUTSIDE), "the stone stairs lead back to the tower, at " + k.p());
            k.expectStage(BRIEFED).relog().expectItem(MAP_MELZAR, 1);
            // the escape route (wiki: "a brown escape door down the hallway ... to get out of the building"): out of the zombie room
            // (setup: the player stands in it again), down the corridor, and ladder 25038 up onto the walkway outside the maze -
            // where the trapdoor still only opens from below
            k.at(2931, 9640, 0); openHere(k, zombieExit, "Open"); settle(k).check(k.p().matches(new WorldTile(2930, 9640, 0)), "out through the zombie room's brown door, at " + k.p());
            walkBeside(k, escape); openHere(k, escape, "Climb-up"); k.expectMessage("You climb up the ladder.");
            settle(k).check(k.p().matches(new WorldTile(2899, 9595, 0)), "the escape ladder climbs onto the walkway outside the maze, at " + k.p());
            openHere(k, trapdoor, "Open"); k.expectMessage("That trapdoor can only be opened from below.");
            settle(k).check(k.p().getPlane() == 0 && k.p().getY() < 9600, "the trapdoor does not lead back down, at " + k.p());

            // ---- second map part: the Oracle and Thalzar's door ---------------------------------------------------------------------
            int before = k.flags();
            topic(k, oracle, "I seek a piece of the map to the island of Crandor."); k.expectLine("First, a drink used by a mage.").expectStage(BRIEFED, before | ORACLE);
            int flags3 = k.flags();
            k.give(MIND_BOMB, 1).give(SILK, 1).give(CRAYFISH_CAGE, 1).give(UNFIRED_BOWL, 1);
            k.at(MAGIC_DOOR_OUT); openHere(k, magicDoor, "Open"); k.expectMessage("You can't see any way to open the door.").check(k.p().matches(MAGIC_DOOR_OUT), "the magic door stays shut");
            // the items USED from three tiles west (the Quick guide's "use all the items on the Magic door"): the item-on-object walk
            // ends on 3049,9839, beside the door's south tile, not on the door's middle
            k.at(3046, 9838, 0);
            k.vetoDeletes(() -> { try { useHere(k, MIND_BOMB, magicDoor); settle(k); } catch (Exception e) { throw new RuntimeException(e); } });
            k.expectItem(MIND_BOMB, 1).expectStage(BRIEFED, flags3).check(k.p().matches(new WorldTile(3049, 9839, 0)), "the walk stopped beside the door, at " + k.p());
            k.at(3046, 9838, 0);
            useHere(k, MIND_BOMB, magicDoor); settle(k).expectMessage("You pour the Wizard's Mind Bomb into the opening in the door.").expectItem(MIND_BOMB, 0).expectStage(BRIEFED, flags3 | DOOR_BOMB);
            useHere(k, SILK, magicDoor); k.expectMessage("You put the silk into the opening in the door.");
            useHere(k, CRAYFISH_CAGE, magicDoor); k.expectMessage("You put the small crustacean cage into the opening in the door.");
            k.relog().at(MAGIC_DOOR_OUT);
            useHere(k, UNFIRED_BOWL, magicDoor); k.expectMessage("You put the unfired bowl into the opening in the door.").expectMessage("The door opens...").tick(1)
                    .check(k.p().matches(MAGIC_DOOR_IN), "through the magic door, at " + k.p()).expectStage(BRIEFED, flags3 | DOOR_ITEMS);
            k.object(thalzarChest, "Open").expectLine("As you open the chest, you notice an inscription on the lid:").dialogue();
            k.object(k.object(THALZAR_CHEST_OPEN, 3057, 9841, 0), "Search"); itemBox(k); k.expectItem(MAP_THALZAR, 1);
            k.use(MAP_MELZAR, MAP_THALZAR).expectMessage("You still need one more piece of map.").expectItem(CRANDOR_MAP, 0);
            k.relog();

            // ---- third map part: the goblin generals and Wormbrain ---------------------------------------------------------------------
            topic(k, bentnoze, "I've heard that one of your number has got hold of part of a map."); k.expectLine("Now he lives in Port Sarim town jail.");
            k.talk(wormbrain, "I believe you've got a piece of map that I need.", "I suppose I could pay you for the map piece...", "Alright then, 10,000 it is.")
                    .expectMessage("You need 10,000 coins").expectItem(MAP_LOZAR, 0);
            // the other route: attacking Wormbrain drops the piece. The jailed Wormbrain has no native combat row ("missing authored combat
            // row"), so this proves the quest's kill hook on a test-placed Wormbrain with the wiki's 1,300 life points (see the report)
            NPC testWormbrain = k.spawn(WORMBRAIN, 3012, 3195, 0, Native950QuestKills.bossProfile(WORMBRAIN, 1300, 4, 4, Native950CombatStyles.MELEE, 1));
            k.kill(testWormbrain).expectMessage("Wormbrain drops a map piece on the floor.").pickup(MAP_LOZAR).expectItem(MAP_LOZAR, 1);
            k.take(MAP_LOZAR); // setup: that piece is lost again, so the purchase route is tried as well
            // 6,000 in the money pouch and 4,000 in the backpack: pouch first, the rest from the backpack, in one transaction
            k.give(COINS, 4000); k.p().setMoneyPouchValue(6000);
            k.talk(wormbrain, "I believe you've got a piece of map that I need.", "Where did you get the map piece from?", "I suppose I could pay you for the map piece...",
                    "Alright then, 10,000 it is.").expectLine("You buy the map piece from Wormbrain.").expectItem(MAP_LOZAR, 1).expectItem(COINS, 0)
                    .check(k.p().getMoneyPouchValue() == 0, "the pouch paid 6,000, got " + k.p().getMoneyPouchValue());
            k.use(MAP_LOZAR, MAP_MELZAR); itemBox(k); k.expectItem(CRANDOR_MAP, 1).expectItem(MAP_MELZAR, 0).expectItem(MAP_LOZAR, 0).expectItem(MAP_THALZAR, 0);
            k.relog();

            // ---- the anti-dragon shield --------------------------------------------------------------------------------------------------
            topic(k, duke, "I seek a shield that will protect me from dragonbreath.", "Oh, no dragon in particular"); k.expectLine("I'll only give one for a truly worthy cause.").expectItem(SHIELD, 0);
            topic(k, duke, "I seek a shield that will protect me from dragonbreath.", "Elvarg, the dragon of Crandor island!", "Yes", "So, are you going to give me the shield or not?");
            itemBox(k); k.dialogue().expectLine("for Saradomin's sake make sure it's really dead!").expectItem(SHIELD, 1);

            // ---- the ship ------------------------------------------------------------------------------------------------------------------
            k.talk(klarense, "Why is she damaged?", "I'd like to buy her.", "Yep, sounds good.").expectMessage("You need 2,000 coins to buy the ship.").expectStage(BRIEFED);
            k.give(COINS, 2000).talk(klarense, "I'd like to buy her.", "Yep, sounds good.").expectLine("Okey dokey, she's all yours!").expectStage(SHIP_BOUGHT).expectItem(COINS, 0);
            k.relog();
            k.talk(jenkins, "Can you sail this ship to Crandor?").expectLine("e lives in Draynor Village an' makes rope.");
            k.talk(jenkins, "I'm ready to go back to shore.").expectMessage("You disembark from the ship.").tick(1).check(k.p().matches(SHIP_DOCK), "back on the dock, at " + k.p());
            topic(k, ned, "You're a sailor? Could you take me to the island of Crandor?"); k.expectLine("That old pile of junk?").expectLine("Yes, good point. I'd better go and fix her up.");
            k.check((k.flags() & NED_ASKED) != 0, "Ned remembers being asked");
            k.object(deck, "Repair").expectMessage("You need three planks, 90 steel nails and a hammer to repair the deck.").expectStage(SHIP_BOUGHT);
            k.give(PLANK, 3).give(STEEL_NAILS, 90).give(HAMMER, 1);
            k.vetoDeletes(() -> k.object(deck, "Repair")); k.expectStage(SHIP_BOUGHT).expectItem(PLANK, 3).expectItem(STEEL_NAILS, 90);
            k.object(deck, "Repair").expectLine("You have successfully patched the hole in the deck.").dialogue().expectStage(SHIP_REPAIRED).expectVarbit(DECK_VARBIT, 1).expectForm(deck, REPAIRED_DECK)
                    .expectItem(PLANK, 0).expectItem(STEEL_NAILS, 0).expectItem(HAMMER, 1);
            k.objectAs(deck, 1, DAMAGED_DECK).expectRejected().expectStage(SHIP_REPAIRED); // the damaged form this client no longer draws
            k.relog().expectVarbit(DECK_VARBIT, 1);

            // ---- Ned: the map in the bank, then handed over -------------------------------------------------------------------------------
            k.p().getInventory().deleteItem(CRANDOR_MAP, 1); k.bank(CRANDOR_MAP, 1).tick(2);
            topic(k, ned, "Will you take me to Crandor now, then?"); k.expectLine("The map's in the bank. I'll have to go and get it.").expectStage(NED_WAITING);
            k.relog();
            k.p().getBank().removeItem(new com.rs.game.item.Item(CRANDOR_MAP, 1)); k.give(CRANDOR_MAP, 1);
            k.at(3050, 3207, 0).expectVisible(shipNed, false);
            topic(k, ned, "Will you take me to Crandor now, then?"); itemBox(k); k.dialogue().expectLine("Excellent! I'll meet you at the ship, then.").expectStage(NED_ABOARD)
                    .expectItem(CRANDOR_MAP, 0).expectOwned(CRANDOR_MAP, 0);
            k.at(3050, 3207, 0).expectVisible(shipNed, true).expectVisible(jenkins, true);
            k.relog();

            // ---- the voyage -----------------------------------------------------------------------------------------------------------------
            k.talk(shipNed, "No, I'm not quite ready yet.").expectLine("I'll wait here for you until you're ready.").expectStage(NED_ABOARD);
            k.talk(shipNed, "Yes, let's go!").expectTranscript("The ship begins to set sail.", "npc: Ah, it's good to feel the salt spray on my face once again!", "Clouds surround the ship.",
                    "me: Did you see that?", "npc: It's the dragon!", "CRASH!", "You are knocked unconscious and later awake on an ash-strewn beach.");
            k.tick(2).expectStage(ON_CRANDOR).check(k.p().matches(CRANDOR_BEACH), "washed up on Crandor's beach, at " + k.p()).check(!Native950QuestScene.active(k.p()), "the voyage scene ended");
            k.expectVisible(crandorNed, true);
            k.at(3050, 3207, 0).expectVisible(jenkins, false).expectVisible(shipNed, true).expectForm(deck, DAMAGED_DECK);
            k.talk(shipNed).expectLine("This ship's in a sorry state.");
            k.talk(klarense, "Can I board the ship now?").expectTranscript("npc: Wow! You sure are lucky! Seems the Lady Lumbridge just washed right up into the dock by herself!",
                    "npc: She's pretty badly damaged, though...", "npc: Sure thing, she's all yours.");
            k.relog();
            // back to Crandor the long way: the ship washed up damaged, so a second repair and a second voyage
            int crandorFlags = k.flags();
            k.give(PLANK, 3).give(STEEL_NAILS, 90).object(deck, "Repair").expectLine("You have successfully patched the hole in the deck.").dialogue()
                    .expectStage(ON_CRANDOR, crandorFlags | REPAIRED_AGAIN).expectVarbit(DECK_VARBIT, 1).expectItem(PLANK, 0);
            k.relog().expectVarbit(DECK_VARBIT, 1);
            k.talk(shipNed, "Yes, let's go!").expectTranscript("The ship begins to set sail.", "CRASH!");
            k.tick(2).expectStage(ON_CRANDOR, crandorFlags).check(k.p().matches(CRANDOR_BEACH), "the second voyage washes up on Crandor too, at " + k.p());
            k.talk(crandorNed).expectLine("It looks like we're stranded.");

            // ---- Crandor: the lair, the secret door, Elvarg --------------------------------------------------------------------------------
            k.object(hole, "Enter").check(k.p().getY() > 9600, "down the hole into Elvarg's lair, at " + k.p());
            settle(k).expectLine("Elvarg moves forward."); k.dialogue(); // "Entering the dungeon: Camera shows Elvarg moving forward." (narrated)
            walkTile(k, 2842, 9630); walkTile(k, 2836, 9600); // the lair is longer than one 48-tile walk
            openHere(k, secretWall, "Open"); k.expectMessage("You found a secret door.").expectMessage("You remember where the secret door is for future reference.").tick(1)
                    .check(k.p().matches(new WorldTile(2836, 9599, 0)), "through to the Karamja side, at " + k.p()).expectStage(ON_CRANDOR, k.flags());
            k.check((k.flags() & SECRET_DOOR) != 0, "the secret door is remembered");
            openHere(k, secretWall, "Open"); k.tick(1).check(k.p().matches(new WorldTile(2836, 9600, 0)), "and back again");
            k.relog();
            k.at(2845, 9635, 0);
            k.expectFails("Elvarg before climbing the wall", () -> k.check(q.elvarg(k.p()) != null, "Elvarg summoned"));
            openHere(k, lowWall, "Climb-over"); k.expectMessage("You climb over the low wall.").tick(1).check(k.p().matches(new WorldTile(2847, 9635, 0)), "over the wall, at " + k.p());
            NPC elvarg = q.elvarg(k.p());
            k.check(elvarg != null, "the owner's private Elvarg rose").expectVisible(elvarg, true);
            Native950QuestTestFixture stranger = k.viewer("dsstranger", 2848, 9636, 0);
            k.expectNpcVisible(stranger, elvarg, false);
            int attack = k.p().getSkills().getLevel(Skills.ATTACK);
            k.tick(12).expectMessage("You are horribly burned by the dragonfire!").check(k.p().getSkills().getLevel(Skills.ATTACK) < attack, "unprotected dragonfire drains Attack");
            waitUnlocked(k); k.item(SHIELD, "Wear").expectWorn(SHIELD).tick(10).expectMessage("You manage to resist some of the dragonfire.");
            k.relog(); // a relog retires the private Elvarg; back in the arena she rises again
            k.tick(2);
            NPC again = q.elvarg(k.p());
            k.check(again != null && again != elvarg && !World.containsNPC(elvarg), "the relog retired the old Elvarg and a new private one rose for the returning owner").expectVisible(again, true);
            elvarg = again;
            k.kill(elvarg).tick(2).expectStage(SLAIN).expectMessage("You cut off Elvarg's head as proof of your victory!").expectItem(ELVARG_HEAD, 1);
            walkBeside(k, lowWall); openHere(k, lowWall, "Climb-over"); k.expectMessage("Nothing interesting happens.");
            k.relog();

            // ---- Oziach: a full backpack holds the reward back, then the quest completes --------------------------------------------------
            k.talk(gm, "I killed the dragon!").expectLine("You should tell him at once!");
            k.fill(2).mark().talk(oziach).expectMessage("You need to clear three spaces in your backpack to accept your reward.").expectStage(SLAIN).expectNoReward();
            k.unfill().mark().talk(oziach).expectTranscript("me: Yes, I have!", "me: I have its head here.", "npc: Yer a true hero, and I'd be happy to sell ye rune platebodies.");
            k.expectCompleted(qp, REWARD_LINES);
            settle(k).expectMenu("Can I buy a rune platebody now, please?", "Thank you."); k.dialogue("Thank you.").expectLine("Yer welcome."); // the menu after the scroll
            k.expectStage(COMPLETE, Native950QuestRewards.DELIVERED | (k.flags() & ~Native950QuestRewards.DELIVERED)).expectItem(STRENGTH_LAMP, 1).expectItem(DEFENCE_LAMP, 1).expectItem(RUNE_PLATEBODY, 1)
                    .expectOwned(ELVARG_HEAD, 0); // "Elvarg's head ... disappears after the Dragon Slayer quest"
            k.relog().expectVar(1297, qp + 2);
            k.mark().item(STRENGTH_LAMP, "Rub").expectItem(STRENGTH_LAMP, 0).expectXp(Skills.STRENGTH, LAMP_XP);

            // ---- J: post-quest ---------------------------------------------------------------------------------------------------------------
            k.mark().talk(oziach, "Yes, it's a very nice day.").expectLine("Aye, 'tis a fair day, mighty dragon-slaying friend.").expectNoReward();
            k.talk(gm, "Can I have another key to Melzar's Maze?").expectLine("I think you've already got a key.");
            k.take(MAZE_KEY).fill(0).talk(gm, "Can I have another key to Melzar's Maze?").expectMessage("You don't have enough inventory space for the key.").expectItem(MAZE_KEY, 0);
            k.unfill().talk(gm, "Can I have another key to Melzar's Maze?").expectLine("Of course! Here you go.").expectItem(MAZE_KEY, 1);
            k.take(SHIELD); k.p().getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_SHIELD, null);
            topic(k, duke, "I seek a shield that will protect me from dragonbreath."); k.expectLine("Now you've slain Elvarg, you've earned the right to it!"); itemBox(k); k.expectItem(SHIELD, 1);
            k.talk(klarense).expectLine("It's my new boat.");
            k.talk(shipNed).expectLine("I think that voyage is cursed!");
            topic(k, ned, "How did you get back from Crandor?", "Can you take me back to Crandor again?");
            k.expectTranscript("npc: I got towed back by a friendly passing whale.", "npc: Can you find some other way? I think that voyage is cursed!", "npc: That's a relief. You can go and use that instead.");
            if (k.f.amount(HAMMER) == 0) k.give(HAMMER, 1);
            k.give(PLANK, 3).give(STEEL_NAILS, 90).object(deck, "Repair").expectLine("You don't need to mess about with broken ships now that you have found the secret passage from Karamja.")
                    .dialogue().expectItem(PLANK, 3).expectItem(STEEL_NAILS, 90).expectVarbit(DECK_VARBIT, 0);
            k.npc(oziach, "Trade").expectNoChat("sellin'").check(Native950ShopUi.viewing(k.p()) != null, "Trade opens Oziach's Armour after the quest");
            k.p().closeInterfaces(); k.tick(2);
            k.talk(oziach, "Can I buy a rune platebody now, please?").check(Native950ShopUi.viewing(k.p()) != null, "the post-quest option opens Oziach's Armour");
            k.p().closeInterfaces(); k.tick(2);

            // ---- I: after the quest WITHOUT the secret passage the ship is the way back to Crandor (Transcript:Ned, "After Dragon Slayer";
            // Crandor, "Getting there": the Lady Lumbridge "is only available if the player has not unlocked the secret passage") -------------
            int doneFlags = k.flags();
            k.stage(COMPLETE, doneFlags & ~SECRET_DOOR); // setup: a player who completed the quest without finding the passage
            topic(k, ned, "How did you get back from Crandor?", "Can you take me back to Crandor again?");
            k.expectLine("Aye, that I could. I'll meet you at the Port Sarim docks again. I'll try to steer a bit better this time!");
            k.talk(klarense, "Can I board the ship now?").expectTranscript("npc: Wow! You sure are lucky! Seems the Lady Lumbridge just washed right up into the dock by herself!",
                    "npc: Sure thing, she's all yours.");
            k.talk(shipNed).expectLine("You'd better fix up the hole in the hull before we can go anywhere.");
            k.object(deck, "Repair").expectLine("You have successfully patched the hole in the deck.").dialogue()
                    .expectStage(COMPLETE, (doneFlags & ~SECRET_DOOR) | REPAIRED_AGAIN).expectVarbit(DECK_VARBIT, 1).expectForm(deck, REPAIRED_DECK).expectItem(PLANK, 0).expectItem(STEEL_NAILS, 0);
            k.relog().expectVarbit(DECK_VARBIT, 1);
            k.mark().talk(shipNed, "Yes, let's go!").expectTranscript("The ship begins to set sail.", "CRASH!", "You are knocked unconscious and later awake on an ash-strewn beach.");
            settle(k).expectStage(COMPLETE, doneFlags & ~SECRET_DOOR).check(k.p().matches(CRANDOR_BEACH), "the post-quest voyage lands on Crandor, at " + k.p())
                    .expectVarbit(DECK_VARBIT, 0).expectNoReward();
            k.object(hole, "Enter"); settle(k).expectNoLine("Elvarg moves forward.");
            walkTile(k, 2842, 9630); walkTile(k, 2836, 9600);
            openHere(k, secretWall, "Open"); k.expectMessage("You found a secret door.").tick(1).expectStage(COMPLETE, doneFlags)
                    .check(k.p().matches(new WorldTile(2836, 9599, 0)), "the passage found after the quest leads to Karamja, at " + k.p());
            k.talk(klarense).expectLine("It's my new boat.");
            k.relog();

            // ---- H: a vetoed reward is owed, survives a relog and is paid exactly once; a head left in the bank disappears too ---------------
            k.take(DEFENCE_LAMP).take(RUNE_PLATEBODY).stage(SLAIN, k.flags() & ~Native950QuestRewards.DELIVERED);
            k.bank(ELVARG_HEAD, 1); // setup: the head banked instead of shown to Oziach (wiki: "the head will disappear from the bank")
            int qpBefore = k.questPoints();
            k.vetoAdds(() -> k.talk(oziach));
            k.expectNoLine("I have its head here.");
            k.expectCompleted(qpBefore, REWARD_LINES + "<br>" + "Oziach in Edgeville is holding your reward: make room in your backpack and talk to him.");
            settle(k).expectMenu("Can I buy a rune platebody now, please?", "Thank you."); k.dialogue("Thank you.");
            k.expectStage(COMPLETE, k.flags() & ~Native950QuestRewards.DELIVERED).check(Native950QuestRewards.owed(k.p(), q), "the reward is owed").expectItem(RUNE_PLATEBODY, 0)
                    .expectOwned(ELVARG_HEAD, 0);
            k.relog();
            k.mark().talk(oziach).expectItem(STRENGTH_LAMP, 1).expectItem(DEFENCE_LAMP, 1).expectItem(RUNE_PLATEBODY, 1).check(!Native950QuestRewards.owed(k.p(), q), "the owed reward was claimed");
            k.mark().talk(oziach, "I'm not your friend.").expectNoReward();

            // ---- K: malformed rows ------------------------------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{11, 0}, new int[]{STARTED, TOLD_SHIP}, new int[]{OZIACH_TASK, 1}, new int[]{BRIEFED, REPAIRED_AGAIN},
                    new int[]{COMPLETE, REPAIRED_AGAIN | SECRET_DOOR}, new int[]{SLAIN, 1 << 13});
            k.summary("33-QP gate, Accept, Oziach, the briefing (maze key held back by a full backpack), out-of-order Klarense/Duke/Oracle/Oziach refused before their briefing, "
                    + "the walkway outside the maze refused to a keyless player (trapdoor only from below, broken ladder, maze ladders and doors unreachable), "
                    + "Melzar's Maze through the reworked floors and basement with every coloured key dropped by its creature and used on its door (keys and door items used from 2-3 tiles away), "
                    + "no keyless way past a coloured door (the hall's, the ghost room's and the skeleton room's ordinary doors lead only to broken ladders: all 9 Ladder 1752 refused by real clicks), "
                    + "a wrong orange door leads back to the ghost room (the corridor door into the right room locked from both sides), "
                    + "the brown-door escape ladder onto the walkway, the Oracle's riddle and Thalzar's door, Wormbrain's map piece (the kill hook on a test-placed Wormbrain, then 10,000 coins split pouch/backpack), "
                    + "the Crandor map, the Duke's shield, the Lady Lumbridge bought and repaired (varbit 10415), Ned and the map, the narrated voyage and lair reveal, the Karamja secret door, "
                    + "dragonfire, Elvarg killed through native combat, " + qp + " -> " + (qp + 2) + " QP, Oziach's post-completion menu, the head gone from backpack and bank, "
                    + "owed-and-claimed rewards, post-quest lines and Oziach's Armour, the post-quest voyage without the passage, 6 malformed rows");
        });
    }

    /** A real encrypted walk to the tile the router's object route ends on (proves the maze is walkable between steps). */
    /** A real encrypted walk to this tile on the player's plane (the side of a wall door the input is sent from). */
    static void walkTile(Native950QuestAcceptanceKit k, int x, int y) throws Exception { waitUnlocked(k); k.walkTo(x, y); }
    static void walkBeside(Native950QuestAcceptanceKit k, WorldObject o) throws Exception {
        waitUnlocked(k);
        Player p = k.p();
        int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), 1, new ObjectStrategy(o), true);
        k.check(steps >= 0 && !RouteFinder.lastIsAlternative(), "a walk route from " + p + " to " + o.getId() + " at " + o.getX() + "," + o.getY() + "," + o.getPlane());
        if (steps == 0) return;
        int x = RouteFinder.getLastPathBufferX()[0], y = RouteFinder.getLastPathBufferY()[0];
        k.walkTo(x, y);
    }
    private static void step(Native950QuestAcceptanceKit k) throws Exception { waitUnlocked(k); step.invoke(k); }
    /** Player.lock is wall clock (600 ms a tick): a door or ladder move locks the player that long, as live; wait it out. */
    static void waitUnlocked(Native950QuestAcceptanceKit k) throws Exception { for (int i = 0; i < 40 && k.p().isLocked(); i++) Thread.sleep(100); }
    /** The object option by label, sent from where the player stands (a wall door's side matters). */
    static void openHere(Native950QuestAcceptanceKit k, WorldObject o, String label) throws Exception {
        int form = k.clientForm(o); String[] ops = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(form).options; int op = -1;
        for (int i = 0; ops != null && i < ops.length; i++) if (label.equals(ops[i])) op = i + 1;
        k.check(op > 0, "object " + form + " has '" + label + "'");
        step(k); k.f.objectClick(o, op, form);
        Native950Actions.Action a = k.decoded(); final int opt = op;
        k.check(a instanceof Native950Actions.ObjectAction && ((Native950Actions.ObjectAction) a).option() == opt && ((Native950Actions.ObjectAction) a).objectId() == form
                && ((Native950Actions.ObjectAction) a).x() == o.getX() && ((Native950Actions.ObjectAction) a).y() == o.getY(), "decoded object option " + op + " on " + form + ", got " + a);
        k.tick(k.settle);
    }
    /** Item on object, sent from where the player stands. */
    static void useHere(Native950QuestAcceptanceKit k, int item, WorldObject o) throws Exception {
        step(k); k.f.useItemOnObject(item, o);
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.ItemOnObjectAction && ((Native950Actions.ItemOnObjectAction) a).sourceItemId() == item && ((Native950Actions.ItemOnObjectAction) a).objectId() == o.getId(),
                "decoded item " + item + " on object " + o.getId() + ", got " + a);
        k.tick(k.settle);
    }
    /** The item box (1189) is answered on 1189:20; the kit's cont()/dialogue() only answer 1184/1191/1186 (see Friction). */
    static void itemBox(Native950QuestAcceptanceKit k) {
        k.expectFace(1189);
        k.f.cont();
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.DialogueClickAction && ((Native950Actions.DialogueClickAction) a).interfaceId() == 1189
                && ((Native950Actions.DialogueClickAction) a).componentId() == 20, "item box Continue decodes as 1189:20, got " + a);
        k.tick(0);
    }
    /** Waits out the wall-clock lock of a door/ladder/stairs move, then two ticks (a playerTick hook gets its turn). */
    static Native950QuestAcceptanceKit settle(Native950QuestAcceptanceKit k) throws Exception { waitUnlocked(k); return k.tick(2); }
    /**
     * An out-of-order attempt through a real conversation: Talk-to, then the given option labels in order wherever they are
     * offered (the chooser or the NPC's menus); stops at the first menu that does not offer the next label and walks away.
     * The caller asserts that nothing changed (stage, flags, items): a step whose guard is missing would complete here.
     */
    static void attempt(Native950QuestAcceptanceKit k, NPC n, String... labels) throws Exception {
        waitUnlocked(k);
        k.npc(n, "Talk to");
        int used = 0;
        for (int guard = 0; guard < 80 && k.conversing(); guard++) {
            int face = k.f.dialogue();
            if (face == 1188) { if (used < labels.length && k.menu().contains(labels[used])) k.choose(labels[used++]); else break; }
            else if (face == 1184 || face == 1191 || face == 1186) k.cont();
            else if (face == 1189) itemBox(k);
            else break;
        }
        if (k.conversing()) k.walkAway();
        k.tick(1);
    }
    /**
     * Through an ordinary maze door (1530, the generic door owner): a real walk to {@code (fx,fy)}, the door's Open when it is
     * still closed (a door opened earlier swings shut again after a while), then a real walk to {@code (tx,ty)} beyond it.
     */
    static void through(Native950QuestAcceptanceKit k, WorldObject door, int fx, int fy, int tx, int ty) throws Exception {
        walkTile(k, fx, fy);
        if (Native950QuestReach.current(door)) { openHere(k, door, "Open"); k.expectAccepted(); settle(k); }
        walkTile(k, tx, ty);
    }
    /** A maze ladder climbed with a real walk and click; the player must arrive on {@code plane}. */
    static void climb(Native950QuestAcceptanceKit k, WorldObject ladder, String label, int plane) throws Exception {
        walkBeside(k, ladder); openHere(k, ladder, label);
        settle(k).check(k.p().getPlane() == plane, ladder.getId() + " at " + ladder.getX() + "," + ladder.getY() + "," + ladder.getPlane() + " '" + label + "' leads to plane " + plane + ", at " + k.p());
    }
    /** A broken maze ladder (1752): a real walk and Climb up, the transcript's refusal, and nothing moves or changes. */
    static void climbRefused(Native950QuestAcceptanceKit k, WorldObject ladder) throws Exception {
        walkBeside(k, ladder);
        WorldTile from = new WorldTile(k.p()); int stage = k.stage(), flags = k.flags(); String bag = backpack(k);
        openHere(k, ladder, "Climb up"); k.expectMessage("The ladder is broken. You can't climb it.");
        settle(k).check(k.p().matches(from), "the broken ladder at " + ladder.getX() + "," + ladder.getY() + "," + ladder.getPlane() + " leaves the player at " + from + ", at " + k.p())
                .expectStage(stage, flags).check(bag.equals(backpack(k)), "the backpack is unchanged: " + bag + " -> " + backpack(k));
    }
    static String backpack(Native950QuestAcceptanceKit k) {
        StringBuilder sb = new StringBuilder();
        for (com.rs.game.item.Item i : k.p().getInventory().getItems().getItemsCopy()) if (i != null) sb.append(i.getId()).append('x').append(i.getAmount()).append(' ');
        return sb.toString();
    }
    /** Talk-to on an NPC this quest shares: the chooser's quest entry when the router opens the chooser, then the choices. */
    static void topic(Native950QuestAcceptanceKit k, NPC n, String label, Object... choices) {
        k.open(n);
        if (k.f.dialogue() == 1188 && k.menu().contains(label)) k.choose(label);
        k.dialogue(choices);
    }
}
