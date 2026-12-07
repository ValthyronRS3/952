package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;

import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QTheKnightsSword.*;

/**
 * The Knight's Sword start to finish through {@link Native950QuestAcceptanceKit}, every quick-guide step as a real
 * encrypted client input in wiki order: the standing Squire Asrol, Sir Vyvin, Reldo and Thurgo of the live world (none
 * duplicated), the start menu tree with Not Right Now, the Mining 10 gate and Accept; Thurgo refusing to talk shop before
 * Reldo (and the Giant Dwarf skip), Reldo's hint, the redberry pie (with a veto), the picture request, the squire naming
 * the portrait, the Falador castle ladder and staircase, Sir Vyvin's cupboard (Open, a stale form, caught while he
 * watches, a friend distracting him, his look-away, junk, Shut), the portrait to Thurgo, the three material branches,
 * the Asgarnian Ice Dungeon trapdoor, mining blurite, the ladder back, the sword, the completion with the lamp owed and
 * claimed once, the lamp rubbed and never replaced, a lost lamp replaced only when owned nowhere, post-quest lines,
 * relogs after every stage and malformed rows. Verification round 1 added: the castle climbed by raw clicks the router
 * walks (doors included) with the staircase's landing tile asserted, Reldo's topic at later stages, a second player's own
 * box is no distraction for Sir Vyvin, the sword leaving the backpack mid-conversation, and live-world ticks in which the
 * world's NPC phase walks Thurgo (the kit's tick moves no world NPC) to prove he stands still while he talks. Round 2
 * added: the castle walked from Squire Asrol's courtyard (the three ground-floor doors opened by raw clicks, the ladder
 * refused while they are shut), raw clicks from Thurgo to the trapdoor and across the ice dungeon both ways (running,
 * because the router drops an object approach after 100 ticks), and the iron bars through the anvil's metal bank.
 */
public final class Native950QTheKnightsSwordAcceptance {
    static final int STEEL_PICKAXE = 45467, CASTLE_LADDER = 11727, CASTLE_STAIRS = 11734, STAIRS_DOWN = 35783, VYVIN_DOOR = 11714;
    /** The object-navigation row for staircase 11734's Climb-up: beside its top piece 35783, north of Sir Vyvin's room. */
    static final WorldTile STAIRS_TOP = new WorldTile(2984, 3340, 2);
    /** Round 2: Squire Asrol's courtyard (the walk to the castle starts here), Castle door 11716 at 2981,3341,0. */
    static final WorldTile COURTYARD = new WorldTile(2977, 3342, 0);
    static final int CASTLE_DOOR = 11716;
    /**
     * Round 2: the anvil in Thurgo's hut, 113262 'Anvil' (a pinned smithing station, smithing-assets-950.properties), and its Smith
     * interface 37 (Native950ForgeUi): deposit-all 167, withdraw-all 170, the Core Metals material grid 52 whose slot 3 is the
     * iron bar (forge-ui-950.json row 1489 category 0 = enum 2532, key 1 -> 2351). Noted iron bar 2352 (dump: "noted; base=2351").
     */
    static final int ANVIL = 113262, FORGE = 37, FORGE_DEPOSIT_ALL = 167, FORGE_WITHDRAW_ALL = 170, CORE_METALS = 52, IRON_BAR_SLOT = 3, IRON_BAR_NOTED = 2352;
    static final WorldTile ANVIL_TILE = new WorldTile(2999, 3144, 0);

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "The Knight's Sword", KEY, new WorldTile(2977, 3342, 0), k -> {
            Native950QTheKnightsSword q = (Native950QTheKnightsSword) Native950QuestRegistry.implementation(KEY);
            k.check(q != null, "the registry loaded Native950QTheKnightsSword for key 8");

            // ---- A/B: pins ran in main(); the four NPCs already stand in the live world and are used, never duplicated ----------
            WorldTile[] tiles = {SQUIRE_TILE, VYVIN_TILE, RELDO_TILE, THURGO_TILE, DUNGEON_ARRIVAL};
            k.check(q.spawns().isEmpty(), "the module authors no NPC (all four stand in the world)");
            for (int pass = 0; pass < 2; pass++) {
                k.liveWorld(tiles);
                k.expectPlacedOnce(SQUIRE_ASROL, SQUIRE_TILE).expectPlacedOnce(SIR_VYVIN, VYVIN_TILE).expectPlacedOnce(RELDO, RELDO_TILE).expectPlacedOnce(THURGO, THURGO_TILE);
            }
            NPC squire = k.npc(SQUIRE_ASROL, SQUIRE_TILE), reldo = k.npc(RELDO, RELDO_TILE), thurgo = k.npc(THURGO, THURGO_TILE), vyvin = k.npc(SIR_VYVIN, VYVIN_TILE);
            WorldObject cupboard = k.object(CUPBOARD, CUPBOARD_TILE.getX(), CUPBOARD_TILE.getY(), 2), trapdoor = k.object(TRAPDOOR, TRAPDOOR_TILE.getX(), TRAPDOOR_TILE.getY(), 0),
                    rock = k.object(112897, 3052, 9564, 0), ladderUp = k.object(DUNGEON_LADDER, 3008, 9550, 0);
            k.check(q.sirVyvin() == vyvin, "the module finds the standing Sir Vyvin");
            int qp = k.questPoints();

            // ---- C: nothing before the start ------------------------------------------------------------------------------
            k.mark().talk(thurgo, "Something else.").expectTranscript("me: Hello. Are you an Imcando dwarf?", "npc: Maybe. Who wants to know?").expectStage(0).expectNoReward();
            k.talk(thurgo, "Skillcape of Smithing.").expectLine("It's a Skillcape of Smithing.").expectStage(0);
            k.open(reldo).expectNoLine("Imcando").dialogue().expectStage(0);   // not offered before the quest: Reldo's own transcript runs
            k.check(!k.menu().contains("What do you know about the Imcando dwarves?"), "Reldo's Imcando topic is not offered before the quest: " + k.menu());
            k.walkAway().expectNoDialogue();

            // ---- D: the start menu tree, Not Right Now, the Mining 10 gate, Accept -----------------------------------------------
            k.level(Skills.MINING, 1);
            k.talk(squire, "Chat.", "And how is life as a squire?", "Do you know where you lost it?", "Well, do you know the VAGUE AREA you lost it?", "Well, I hope you find it soon.")
                    .expectLine("He's going to want it for the parade next week as well.").expectStage(0);
            k.talk(squire, "Chat.", "Wouldn't you prefer to be a squire for me?").expectLine("No, sorry, I'm loyal to Sir Vyvin.").expectStage(0);
            k.talk(squire, "Chat.", "And how is life as a squire?", "I can make a new sword if you like...", "So would these dwarves make another one?")
                    .expectMenu("Accept Quest", "Not Right Now").choose("Not Right Now").dialogue()
                    .expectTranscript("me: No, I've got lots of mining work to do.", "npc: Oh man... I'm in such trouble...").expectStage(0).expectNoDialogue();
            k.talk(squire, "Chat.", "And how is life as a squire?", "I can make a new sword if you like...", "So would these dwarves make another one?", "Accept Quest").expectRequirementRefusal();
            k.level(Skills.MINING, 10);
            k.talk(squire, "Chat.", "And how is life as a squire?", "I can make a new sword if you like...", "So would these dwarves make another one?")
                    .walkAway().rawChoose(1).expectRejected().expectStage(0);                               // G: an Accept after walking off
            k.talk(squire, "Chat.", "And how is life as a squire?", "I can make a new sword if you like...", "So would these dwarves make another one?")
                    .rawChoose(5).expectRejected().expectStage(0);                                          // G: an unarmed row
            k.expectFails("stage 1 before Accept", () -> k.expectStage(STARTED));
            k.choose("Accept Quest").dialogue().expectTranscript("me: Ok, I'll give it a go.", "npc: Thank you very much! As I say, the best place to start should be with Reldo...")
                    .expectStage(STARTED).expectStatus(1).expectVar(VARP, STARTED);
            k.replay().expectRejected().expectStage(STARTED);                                                 // G: the consumed Accept
            k.relog();
            k.talk(squire, "Chat.").expectTranscript("npc: So how are you doing getting a sword?", "me: I'm still looking for Imcando dwarves to help me...").expectStage(STARTED);

            // ---- 1. Thurgo keeps to himself before Reldo; The Giant Dwarf skips Reldo (quick guide) ------------------------------
            k.give(REDBERRY_PIE, 1).talk(thurgo, "Something else.").expectTranscript("me: Hello. Are you an Imcando dwarf?", "npc: Maybe. Who wants to know?")
                    .expectItem(REDBERRY_PIE, 1).expectStage(STARTED);
            k.questRow(GIANT_DWARF, 50, 0);
            k.talk(thurgo, "Something else.").expectMenu("Hello. Are you an Imcando dwarf?", "Would you like some redberry pie?");
            k.walkAway().expectNoDialogue().expectItem(REDBERRY_PIE, 1).expectStage(STARTED);
            k.questRow(GIANT_DWARF, 0, 0);

            // ---- 2. Reldo ------------------------------------------------------------------------------------------------------------
            k.expectFails("stage 2 before Reldo", () -> k.expectStage(RELDO_TOLD));
            // Reldo is a shared NPC: Shield of Arrav, not started here, adds its own start topic "I'm in search of a quest." (Transcript:The
            // Knight's Sword lists it in Reldo's chooser beside this quest's row), so this quest's row and the fallback are asserted among the others ...
            k.open(reldo).expectMenuIncludes("What do you know about the Imcando dwarves?", "Talk about something else.").walkAway().expectNoDialogue().expectStage(STARTED);
            // ... and exactly, with Shield of Arrav finished (it no longer claims him), so this quest is his only claimant; restored after the step
            k.setPrerequisitesComplete(Native950QShieldOfArrav.KEY);
            k.open(reldo).expectMenu("What do you know about the Imcando dwarves?", "Talk about something else.");
            k.dialogue("What do you know about the Imcando dwarves?").expectLine("They REALLY like redberry pie.").expectLine("me: So are there any Imcando left at all?")
                    .expectStage(RELDO_TOLD).expectVar(VARP, RELDO_TOLD);
            k.relog();
            k.questRow(Native950QShieldOfArrav.KEY, 0, 0).check(Native950QuestRegistry.status(k.p(), Native950QShieldOfArrav.KEY) == 0, "Shield of Arrav restored to not started");

            // ---- 3. the redberry pie (a veto keeps pie and stage) --------------------------------------------------------------------
            k.take(REDBERRY_PIE).talk(thurgo, "Something else.").expectTranscript("me: Hello. Are you an Imcando dwarf?").expectStage(RELDO_TOLD);   // no pie, no offer
            k.give(REDBERRY_PIE, 1).vetoDeletes(() -> k.talk(thurgo, "Something else.", "Would you like some redberry pie?"));
            k.expectStage(RELDO_TOLD).expectItem(REDBERRY_PIE, 1).expectNoLine("By Guthix!");
            k.talk(thurgo, "Something else.", "Hello. Are you an Imcando dwarf?", "Can you make me a special sword?").expectLine("No. I don't do that anymore. I'm getting old.").expectStage(RELDO_TOLD);
            k.talk(thurgo, "Something else.", "Hello. Are you an Imcando dwarf?", "Would you like some redberry pie?")
                    .expectTranscript("me: Would you like some redberry pie?", "box: <p=1>You see Thurgo's eyes light up.", "npc: I'd never say no to a redberry pie! They're GREAT stuff!",
                            "box: <p=1>You hand over the pie. Thurgo eats the pie. Thurgo pats his stomach.", "npc: By Guthix! THAT was a good pie!")
                    .expectItem(REDBERRY_PIE, 0).expectStage(PIE_EATEN).expectVar(VARP, PIE_EATEN);
            k.replay().expectRejected().expectStage(PIE_EATEN);
            k.relog();

            // ---- 4. talk to Thurgo again: a picture ---------------------------------------------------------------------------------
            k.talk(thurgo, "Something else.").expectTranscript("me: Can you make me a special sword?", "npc: Well, after bringing me my favorite food")
                    .expectLine("Could you bring me a picture or something?").expectLine("I'll go and ask his squire and see if I can find one.").expectStage(PICTURE_ASKED);
            k.talk(thurgo, "Something else.").expectTranscript("me: About that sword...", "npc: Have you got a picture of the sword for me yet?", "me: Sorry, not yet.").expectStage(PICTURE_ASKED);
            k.relog();

            // ---- 5. the squire names the portrait --------------------------------------------------------------------------------------
            k.talk(squire, "Chat.").expectTranscript("npc: So how are you doing getting a sword?", "me: I've found an Imcando dwarf but he needs a picture of the sword before he can make it.",
                    "npc: A picture eh? Hmmm...", "me: Ok, I'll try and get that then.", "npc: Please don't let him catch you! He MUSTN'T know what happened!").expectStage(PORTRAIT_NAMED).expectVar(VARP, PORTRAIT_NAMED);
            k.talk(squire, "Chat.").expectLine("I didn't get the picture yet...").expectStage(PORTRAIT_NAMED);
            // Reldo still answers the Imcando topic later on, and it never moves the quest (his hint is stage 1 -> 2 only)
            k.open(reldo).expectMenuIncludes("What do you know about the Imcando dwarves?", "Talk about something else.");   // shared chooser (step 2)
            k.dialogue("What do you know about the Imcando dwarves?").expectLine("They REALLY like redberry pie.").expectNoDialogue()
                    .expectStage(PORTRAIT_NAMED, 0).expectVar(VARP, PORTRAIT_NAMED);
            k.relog();

            // ---- 6. from the squire's courtyard up the castle and into Sir Vyvin's cupboard, every move a raw click the router walks -----
            // (round 2: no kit approach here - the kit's object() teleports beside its object and would prove no route)
            k.at(COURTYARD);
            WorldObject ladder = k.object(CASTLE_LADDER, 2994, 3341, 0);
            // negative control: while the three ground-floor doors are shut, a Climb-up from the courtyard is refused and climbs nothing
            int chatBefore = k.chat().size();
            k.expectFails("the castle ladder climbed from the courtyard through three shut doors",
                    () -> raw(k, ladder, option(k, ladder, "Climb-up"), CASTLE_LADDER, () -> k.p().getPlane() == 1, "the ladder through shut doors"));
            k.check(k.p().getPlane() == 0 && k.chat().subList(chatBefore, k.chat().size()).stream().anyMatch(m -> m.contains("You cannot reach that object")),
                    "the shut doors keep the ladder out of reach: 'You cannot reach that object', got " + k.chat().subList(chatBefore, k.chat().size()) + " at " + k.p());
            k.at(COURTYARD);
            openDoor(k, CASTLE_DOOR, 2981, 3341, 0, "the castle door east of the courtyard");                 // the three closed ground-floor doors
            openDoor(k, VYVIN_DOOR, 2985, 3341, 0, "the next door east");
            openDoor(k, VYVIN_DOOR, 2991, 3341, 0, "the door before the ladder");
            raw(k, ladder, option(k, ladder, "Climb-up"), CASTLE_LADDER, () -> k.p().getPlane() == 1, "the router walks through the opened doors to the ladder east and climbs it");
            WorldObject stairs = k.object(CASTLE_STAIRS, 2984, 3337, 1);
            openDoor(k, VYVIN_DOOR, 2991, 3341, 1, "the first-floor door west of the ladder");                 // the two closed doors on the way west
            openDoor(k, VYVIN_DOOR, 2985, 3342, 1, "the next first-floor door west");
            raw(k, stairs, option(k, stairs, "Climb-up"), CASTLE_STAIRS, () -> k.p().getPlane() == 2, "the router walks from the ladder to the first staircase west and climbs it");
            k.check(k.p().matches(STAIRS_TOP), "the staircase lands beside its top, in the room north of Sir Vyvin's (2984,3340,2), at " + k.p())
                    .check(World.isFloorFree(2, k.p().getX(), k.p().getY()), "the landing is a free floor tile")
                    .check(!Native950QuestReach.inside(k.p(), 2, 2981, 3334, 2985, 3336), "the landing is not inside Sir Vyvin's room");
            openDoor(k, VYVIN_DOOR, 2982, 3337, 2, "Sir Vyvin's door");
            k.walkTo(2982, 3336).check(Native950QuestReach.inside(k.p(), 2, 2981, 3334, 2985, 3336), "through the door into Sir Vyvin's room, directly south, at " + k.p());
            raw(k, cupboard, 1, CUPBOARD, () -> World.getObjectWithType(CUPBOARD_TILE, 10) != null && World.getObjectWithType(CUPBOARD_TILE, 10).getId() == OPEN_CUPBOARD,
                    "the router walks to the cupboard and opens it");
            WorldObject open = k.object(OPEN_CUPBOARD, CUPBOARD_TILE.getX(), CUPBOARD_TILE.getY(), 2);
            k.check(open != cupboard, "Open swaps the map's closed cupboard for the open one (a shared loc change)");
            // caught while he watches the room (the stale closed form sent from the same place is refused first)
            k.objectAs(open, 1, CUPBOARD).expectRejected().expectItem(PORTRAIT, 0);
            search(k, q, open, 0);
            k.check(!q.vyvinLookingAway(), "Sir Vyvin watches the room");
            k.dialogue().expectTranscript("npc: HEY! Just WHAT do you THINK you are DOING??? STAY OUT of MY cupboard!",
                    "box: <p=1>Maybe you need to get Sir Vyvin further away from his cupboard...").expectNoDialogue().expectItem(PORTRAIT, 0).expectStage(PORTRAIT_NAMED);
            k.expectFails("the portrait while Sir Vyvin watches", () -> k.expectItem(PORTRAIT, 1));
            // another player's open box is no distraction: a second player caught at the cupboard, two tiles from him and then beside him
            Native950QuestTestFixture friend = k.viewer("ksfriend", 2985, 3335, 2);
            for (int[] stand : new int[][]{{2985, 3335}, {2984, 3335}}) {                                 // the cupboard's two usable tiles (south of it)
                friend.move(stand[0], stand[1], 2);
                caughtFriend(k, q, friend, open);
                k.check(friend.player.getX() == stand[0] && friend.player.withinDistance(vyvin, 1) == (stand[0] == 2984),
                        "the friend stands " + (stand[0] == 2984 ? "beside" : "two tiles from") + " Sir Vyvin, at " + friend.player);
                search(k, q, open, 0);
                k.dialogue().expectTranscript("npc: HEY! Just WHAT do you THINK you are DOING??? STAY OUT of MY cupboard!")
                        .expectNoDialogue().expectItem(PORTRAIT, 0).expectStage(PORTRAIT_NAMED);
                k.check(friend.player.getDialogueManager().hasDialogue(), "the friend's own HEY! box was open all along");
            }
            // a friend talks to him while he watches (quick guide, first method)
            friend.move(2982, 3335, 2);
            friend.talk(vyvin);
            k.check(friend.player.getDialogueManager().hasDialogue() && friend.player.withinDistance(vyvin, 1), "the friend is talking to Sir Vyvin beside him");
            search(k, q, open, 0);
            k.check(!q.vyvinLookingAway(), "Sir Vyvin still faces the room while the friend distracts him");
            itemBox(k, PORTRAIT, "You find a small portrait in here which you take.");
            k.expectItem(PORTRAIT, 1).expectStage(PORTRAIT_NAMED);
            friend.move(2982, 3339, 2);
            // a second search finds only junk
            search(k, q, open, VYVIN_WATCH);
            k.expectMessage("There is just loads of junk in here.").expectItem(PORTRAIT, 1);
            // the portrait lost: he looks at the wall (quick guide, fourth method)
            k.take(PORTRAIT);
            search(k, q, open, VYVIN_WATCH);
            k.check(q.vyvinLookingAway(), "Sir Vyvin looks at the wall");
            itemBox(k, PORTRAIT, "You find a small portrait in here which you take.");
            k.expectItem(PORTRAIT, 1);
            k.object(open, "Shut");
            k.check(k.object(CUPBOARD, CUPBOARD_TILE.getX(), CUPBOARD_TILE.getY(), 2) == cupboard, "Shut restores the map's closed cupboard");
            k.relog();

            // ---- 7. the squire; 8. the portrait to Thurgo ---------------------------------------------------------------------------------
            k.talk(squire, "Chat.").expectTranscript("npc: So how are you doing getting a sword?", "me: I have the picture, I'll just take it to the dwarf now!", "npc: Please hurry!")
                    .expectStage(PORTRAIT_NAMED);
            k.expectFails("stage 6 before the portrait reaches Thurgo", () -> k.expectStage(MATERIALS));
            k.talk(thurgo, "Something else.").expectTranscript("me: About that sword... I have found a picture of the sword I would like you to make.",
                    "box: <p=1>You give the portrait to Thurgo. Thurgo studies the portrait.", "npc: Ok. You'll need to give me some stuff", "me: Ok. I'll go and find them then.")
                    .expectItem(PORTRAIT, 0).expectStage(MATERIALS).expectVar(VARP, MATERIALS);
            k.relog();

            // ---- 9. the materials: none, no blurite, then the Asgarnian Ice Dungeon ---------------------------------------------------------
            k.talk(thurgo, "Something else.").expectTranscript("me: About that sword...", "npc: How are you doing finding those sword materials?", "me: I don't have any of them yet...",
                    "npc: Well, come back when you do. Remember: I need a blurite ore and two iron bars.");
            k.give(IRON_BAR, 2).talk(thurgo, "Something else.").expectLine("I don't have any blurite ore yet...").expectItem(IRON_BAR, 2);
            // round 2: raw clicks from beside Thurgo, through the dungeon and back (the kit's object() would teleport beside each one)
            int toTrapdoor = raw(k, trapdoor, option(k, trapdoor, "Climb-down"), TRAPDOOR, () -> k.p().getY() > 9000, "the router walks from Thurgo to the trapdoor on the hill east of his hut and climbs down", 60);
            k.check(k.p().getPlane() == 0 && k.p().withinDistance(DUNGEON_ARRIVAL, 2), "the trapdoor leads into the Asgarnian Ice Dungeon, at " + k.p());
            Native950Toolbelt.state(k.p()).remove(1265);                                                   // mine with the steel pickaxe (quick guide: steel or better)
            k.level(Skills.MINING, 20).give(STEEL_PICKAXE, 1).mark();
            // the rock is about 100 tiles of cave path from the entrance: the router's object approach gives up after 100 ticks
            // (Native950Interactions.processSkillApproach, Friction 18), so a walking player's single click arrives and does nothing;
            // with run on (the minimap run orb, a real click) one Mine click from the entrance runs the whole route and mines
            k.check(!k.p().getRun(), "the player starts walking");
            settle(k);
            k.button(1465, 15, 1, -1, -1).check(k.p().getRun(), "the run orb 1465:15 turns running on");
            int[] ran = {0};
            raw(k, rock, option(k, rock, "Mine"), 112897, () -> { if (!k.p().withinDistance(rock, 1)) ran[0]++; return k.p().getInventory().containsItem(BLURITE_ORE, 1); },
                    "one Mine click from the dungeon entrance: the router runs to the blurite rock and mines it", 2 * VYVIN_CYCLE + 140);
            k.check(ran[0] < 100, "the run to the rock took " + ran[0] + " ticks (under the router's 100-tick approach limit)")
                    .expectItem(BLURITE_ORE, 1).check(k.p().getSkills().getXp(Skills.MINING) > Skills.getXPForLevel(Skills.MINING, 20), "mining the blurite rock gave Mining XP");
            int toLadder = raw(k, ladderUp, option(k, ladderUp, "Climb-up"), DUNGEON_LADDER, () -> k.p().getY() < 4000, "one Climb-up click from the rock: the router runs back to the entrance ladder and climbs it", 110);
            k.check(toLadder < 100 && k.p().getPlane() == 0 && k.p().withinDistance(TRAPDOOR_TILE, 3), "the ladder leads back up beside the trapdoor, after " + toLadder + " ticks, at " + k.p());
            settle(k);
            k.button(1465, 15, 1, -1, -1).check(!k.p().getRun(), "the run orb turns running off again");
            k.relog();

            // ---- 10. two iron bars needed; the bars through the anvil in Thurgo's hut (the metal bank); then the sword --------------------------
            k.take(IRON_BAR).give(IRON_BAR, 1).talk(thurgo, "Something else.").expectTranscript("me: I don't have enough iron bars...", "npc: Better go get some then, huh?")
                    .expectItem(BLURITE_ORE, 1).expectItem(IRON_BAR, 1);
            // quick guide: "Bars can be withdrawn at the anvil in Thurgo's hut" - through the anvil's Smith interface, raw clicks from beside Thurgo.
            // The two bars go into the metal bank first (the interface's deposit-all), and survive a relog.
            WorldObject anvil = k.object(ANVIL, ANVIL_TILE.getX(), ANVIL_TILE.getY(), 0);
            k.give(IRON_BAR, 1);
            smith(k, anvil);
            k.button(FORGE, FORGE_DEPOSIT_ALL, 1, -1, -1).expectItem(IRON_BAR, 0).expectItem(BLURITE_ORE, 1).check(metal(k, IRON_BAR) == 2, "deposit-all put the 2 iron bars in the metal bank (blurite ore is no metal-bank material)");
            k.relog().check(metal(k, IRON_BAR) == 2, "the metal bank keeps the 2 iron bars across a relog");
            k.talk(thurgo, "Something else.").expectTranscript("me: I don't have enough iron bars...").expectItem(BLURITE_ORE, 1);   // banked bars are not in the backpack
            // the interface's withdraw-all hands out NOTED bars (wiki "Metal bank": "noted versions of all the ores/bars") - Thurgo wants real bars
            smith(k, anvil);
            k.button(FORGE, FORGE_WITHDRAW_ALL, 1, -1, -1).expectItem(IRON_BAR_NOTED, 2).expectItem(IRON_BAR, 0).check(metal(k, IRON_BAR) == 0, "withdraw-all emptied the metal bank");
            k.talk(thurgo, "Something else.").expectTranscript("me: I don't have enough iron bars...").expectItem(IRON_BAR_NOTED, 2).expectItem(BLURITE_ORE, 1).expectStage(MATERIALS);
            smith(k, anvil);
            k.button(FORGE, FORGE_DEPOSIT_ALL, 1, -1, -1).expectItem(IRON_BAR_NOTED, 0).check(metal(k, IRON_BAR) == 2, "the noted bars go back into the metal bank");
            // the wiki's way: right-click the iron bar icon under Core Metals, Withdraw-X, 2
            k.button(FORGE, CORE_METALS, 5, IRON_BAR_SLOT, IRON_BAR).amount(2).expectItem(IRON_BAR, 2).expectItem(IRON_BAR_NOTED, 0)
                    .check(metal(k, IRON_BAR) == 0, "Withdraw-X 2 on the iron bar icon took both bars out of the metal bank, unnoted");
            k.talk(thurgo, "Something else.").expectTranscript("me: I have them right here.",
                    "box: <p=1>You give the blurite ore and two iron bars to Thurgo. Thurgo starts to make the sword. Thurgo hands you a sword.", "me: Thank you very much!",
                    "npc: Just remember to call in with more pie some time!")
                    .expectItem(BLURITE_SWORD, 1).expectItem(BLURITE_ORE, 0).expectItem(IRON_BAR, 0).expectStage(MATERIALS);
            k.replay().expectRejected().expectItem(BLURITE_SWORD, 1);
            k.talk(thurgo, "Something else.").expectTranscript("me: Thanks for all your help in getting it for me!", "npc: No worries mate.");
            k.relog();

            // ---- 11. the sword to the squire: completion with the lamp owed (adds vetoed), then claimed exactly once ----------------------
            k.expectFails("complete before the sword reaches the squire", () -> k.expectStatus(2));
            // the sword leaves the backpack while the squire thanks the player: no hand-over is narrated and nothing changes
            k.open(squire).choose("Chat.").expectTranscript("me: I have retrieved your sword for you.").cont().expectLine("npc: Thank you, thank you, thank you!");
            k.take(BLURITE_SWORD).cont().expectNoDialogue().expectNoLine("You give the sword to the squire.").expectStage(MATERIALS, 0).expectStatus(1);
            k.give(BLURITE_SWORD, 1);
            k.mark();
            k.vetoAdds(() -> k.talk(squire, "Chat."));
            k.expectTranscript("me: I have retrieved your sword for you.", "npc: Thank you, thank you, thank you!", "box: <p=1>You give the sword to the squire.")
                    .expectItem(BLURITE_SWORD, 0).expectItem(LAMP, 0).expectStage(COMPLETE, 0)
                    .expectMessage("You do not have enough room for your reward; it will wait until you make room.");
            k.expectCompleted(qp, "1 Quest Point<br>12,725 Smithing XP lamp<br>Ability to smith blurite items<br>Squire Asrol is holding your Smithing XP lamp: make room, then talk to him.");
            k.check(Native950QuestAcceptanceKit.rewardsOwed(k.p(), KEY), "the lamp is owed");
            k.relog().expectVar(1297, qp + 1).expectStage(COMPLETE, 0);
            k.fill(0).talk(squire, "Chat.").expectMessage("You need 1 free backpack space to collect your reward.").expectItem(LAMP, 0).expectStage(COMPLETE, 0);
            k.unfill().talk(squire, "Chat.").expectTranscript("npc: Hello friend! Many thanks for all your help!");
            itemBox(k, LAMP, "Squire Asrol hands you a Smithing XP lamp.");
            k.expectItem(LAMP, 1).expectStage(COMPLETE, Native950QuestRewards.DELIVERED);
            k.mark().talk(squire, "Chat.").expectLine("Hello friend!").expectNoReward();                        // exactly once
            k.mark().item(LAMP, "Rub").expectItem(LAMP, 0).expectXp(Skills.SMITHING, LAMP_XP).expectMessage("The lamp grants you 12,725 Smithing XP.")
                    .expectStage(COMPLETE, Native950QuestRewards.DELIVERED | LAMP_USED);
            k.relog().mark().talk(squire, "Chat.").expectNoReward().expectItem(LAMP, 0);                        // a rubbed lamp is never replaced
            // a lost, unrubbed lamp is replaced only when owned nowhere
            k.stage(COMPLETE, Native950QuestRewards.DELIVERED).bank(LAMP, 1).mark().talk(squire, "Chat.").expectNoReward().expectOwned(LAMP, 1);
            k.p().getBank().removeItem(k.p().getBank().getItem(LAMP)); k.expectOwned(LAMP, 0);                  // lost from the bank
            k.talk(squire, "Chat.");
            itemBox(k, LAMP, "Squire Asrol hands you a Smithing XP lamp.");
            k.expectItem(LAMP, 1).expectOwned(LAMP, 1);
            k.stage(COMPLETE, Native950QuestRewards.DELIVERED | LAMP_USED).take(LAMP);

            // ---- J: post-quest ----------------------------------------------------------------------------------------------------------------
            k.mark().talk(thurgo, "Something else.").expectTranscript("me: About that sword...", "me: Thanks for all your help in getting it for me!", "npc: No worries mate.").expectNoReward();
            k.open(reldo).expectNoLine("Imcando");
            k.check(!k.menu().contains("What do you know about the Imcando dwarves?"), "Reldo's topic is gone after the quest");
            k.walkAway().expectStatus(2);

            // ---- K: malformed saved rows --------------------------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{8, 0}, new int[]{3, 1}, new int[]{6, 2}, new int[]{7, 1}, new int[]{1, 4});
            k.talk(squire, "Chat.").expectLine("Hello friend!").expectStatus(2);

            // ---- an interrupted handover (the sword left the backpack, the completion did not run): the next Chat completes it ----------
            k.stage(MATERIALS, SWORD_GIVEN).expectStatus(1).expectItem(LAMP, 0).expectItem(BLURITE_SWORD, 0);
            int qpResume = k.questPoints();
            k.talk(thurgo, "Something else.").expectTranscript("me: Thanks for all your help in getting it for me!", "npc: No worries mate.");
            k.open(reldo).dialogue("What do you know about the Imcando dwarves?").expectLine("They REALLY like redberry pie.")
                    .expectStage(MATERIALS, SWORD_GIVEN).expectVar(VARP, MATERIALS).expectStatus(1);                // Reldo never rewinds a handover
            k.talk(squire, "Chat.").expectTranscript("npc: Thank you, thank you, thank you!").expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectItem(LAMP, 1);
            k.expectCompleted(qpResume, "1 Quest Point<br>12,725 Smithing XP lamp<br>Ability to smith blurite items");

            // ---- the cupboard holds the portrait only after the squire named it (stage 5): junk before (stage 4) and after the quest ------
            k.take(LAMP).stage(PICTURE_ASKED, 0).at(2983, 3337, 2);
            WorldObject closed = k.object(CUPBOARD, CUPBOARD_TILE.getX(), CUPBOARD_TILE.getY(), 2);
            k.object(closed, "Open");
            WorldObject reopened = k.object(OPEN_CUPBOARD, CUPBOARD_TILE.getX(), CUPBOARD_TILE.getY(), 2);
            search(k, q, reopened, VYVIN_WATCH);
            k.check(q.vyvinLookingAway(), "Sir Vyvin looks at the wall").expectMessage("There is just loads of junk in here.").expectItem(PORTRAIT, 0).expectStage(PICTURE_ASKED);
            k.stage(COMPLETE, Native950QuestRewards.DELIVERED | LAMP_USED);
            search(k, q, reopened, VYVIN_WATCH);
            k.expectMessage("There is just loads of junk in here.").expectItem(PORTRAIT, 0).expectStage(COMPLETE, Native950QuestRewards.DELIVERED | LAMP_USED);
            k.object(reopened, "Shut");

            // ---- the staircase back down from Sir Vyvin's floor lands at its foot (raw click from the landing) -----------------------------
            k.at(STAIRS_TOP);
            WorldObject stairsDown = k.object(STAIRS_DOWN, 2984, 3338, 2);
            raw(k, stairsDown, 1, STAIRS_DOWN, () -> k.p().getPlane() == 1, "the router climbs the staircase down from the landing");
            k.check(k.p().matches(new WorldTile(2984, 3336, 1)), "the staircase down lands at its foot (2984,3336,1), at " + k.p());

            // ---- live wandering: the world walks Thurgo every tick; he stands still while he talks and wanders again afterwards -----------
            // (the kit's tick() moves no world NPC, so these ticks add the world's own NPC phase: Native950World walks every
            // native NPC after the players, NPC.processNative950Movement)
            int handed = 0, stood = 0, rounds = 30; boolean wandered = false; WorldTile last = new WorldTile(thurgo);
            for (int round = 0; round < rounds; round++) {
                k.stage(PORTRAIT_NAMED, 0);
                if (k.f.amount(PORTRAIT) == 0) k.give(PORTRAIT, 1);
                live(k, thurgo, 8);
                wandered |= !thurgo.matches(last);
                k.open(thurgo).check(q.held(thurgo) && thurgo.getNative950Wander() == 0 && !thurgo.hasWalkSteps(), "Thurgo stops walking when the conversation opens");
                WorldTile at = new WorldTile(thurgo); boolean still = true;
                for (int page = 0; page < 12 && k.conversing(); page++) {
                    live(k, thurgo, 4);
                    still &= thurgo.matches(at);
                    if (!k.conversing()) break;
                    if (k.f.dialogue() == 1188) k.choose("Something else."); else k.cont();
                }
                if (still) stood++;
                if (k.stage() == MATERIALS && k.f.amount(PORTRAIT) == 0) handed++;
                live(k, thurgo, 1);
                k.check(!q.held(thurgo) && thurgo.getNative950Wander() == 5, "Thurgo's wander radius 5 returns when the conversation ends, got " + thurgo.getNative950Wander());
                last = new WorldTile(thurgo);
            }
            k.check(handed == rounds && stood == rounds, "every live portrait conversation reached the hand-over with Thurgo standing still: handed " + handed + "/" + rounds + ", still " + stood + "/" + rounds);
            k.check(wandered, "Thurgo wandered between the conversations");
            // walking away ends the hold as well
            k.stage(PORTRAIT_NAMED, 0).give(PORTRAIT, 1).open(thurgo).check(q.held(thurgo), "held while talking");
            k.walkAway().expectNoDialogue();
            live(k, thurgo, 1);
            k.check(!q.held(thurgo) && thurgo.getNative950Wander() == 5, "walking off releases Thurgo");
            // negative control: why he must stand still - the router closes a conversation whose NPC steps away (nothing is lost)
            k.open(thurgo).expectMenu("Skillcape of Smithing.", "Something else.");
            WorldTile home = new WorldTile(thurgo), off = freeTileTwoAway(k, thurgo);
            thurgo.setLocation(off); World.updateEntityRegion(thurgo);
            live(k, thurgo, 1);
            k.expectFails("the conversation outlives Thurgo stepping away", () -> k.expectMenu("Skillcape of Smithing.", "Something else."));
            k.expectNoDialogue().expectStage(PORTRAIT_NAMED, 0).expectItem(PORTRAIT, 1);
            thurgo.setLocation(home); World.updateEntityRegion(thurgo);
            live(k, thurgo, 1);
            k.check(!q.held(thurgo) && thurgo.getNative950Wander() == 5, "the closed conversation released Thurgo");
            k.take(PORTRAIT).stage(COMPLETE, Native950QuestRewards.DELIVERED | LAMP_USED);

            k.summary("pre-quest lines, the start tree + Not Right Now + Mining 10 gate + Accept, Thurgo silent before Reldo (Giant Dwarf skip), Reldo, the pie (vetoed, then eaten), "
                    + "the picture, the portrait named (Reldo's topic then leaves the stage alone), the castle on foot from Squire Asrol's courtyard by raw clicks the router walks "
                    + "(negative control: with the three ground-floor doors shut the ladder is out of reach; then castle door 2981,3341, doors 2985,3341 and 2991,3341, the ladder, "
                    + "first-floor doors 2991,3341 and 2985,3342, the staircase landing at 2984,3340,2 north of Sir Vyvin's room, his door, a ground click into his room, the cupboard Open), "
                    + "Sir Vyvin's cupboard (searched from beside it: stale form, caught, a second player's own HEY! box two tiles off and beside him is no distraction, "
                    + "a friend's conversation with him is, his look-away, junk, Shut), the portrait to Thurgo, the material branches, a raw click from beside Thurgo walks to the ice dungeon "
                    + "trapdoor (" + toTrapdoor + " ticks) and climbs down, the run orb then one raw Mine click from the entrance runs the cave to the blurite rock (" + ran[0] + " ticks) and mines it, "
                    + "one raw Climb-up click runs back to the ladder and climbs (" + toLadder + " ticks), the iron bars through the anvil in Thurgo's hut (raw Smith clicks; deposit-all "
                    + "into the metal bank, kept across a relog; withdraw-all gives noted bars that Thurgo does not count; Withdraw-X 2 on the Core Metals iron bar icon gives 2 bars), "
                    + "the sword, a sword that left the backpack mid-thanks narrates nothing and changes nothing, completion with the lamp owed then claimed once, "
                    + "lamp rubbed (12,725 Smithing XP) and never replaced, a lost lamp replaced only when owned nowhere, " + qp + " -> " + (qp + 1) + " QP, post-quest lines, 5 malformed rows, "
                    + "an interrupted sword handover resumed (Reldo cannot rewind it), the cupboard empty outside stage 5, the staircase down to its foot, "
                    + rounds + " live-world Thurgo portrait conversations (the world's NPC phase walking him every tick) all handed over with him standing still and wandering again after, "
                    + "a relog after every stage");
        });
    }

    /**
     * The chatbox item box (interface 1189, Native950QuestPresentation.itemDialogue): its text on 1189:3 and the item on
     * RUNCLIENTSCRIPT 3449, then its own Continue 1189:20 as the client sends it. The kit neither records nor answers
     * this box (its transcript reads 1184/1191/1186 only and its cont() answers component 15), so the fixture's cont()
     * - which answers 1189:20 - is used here.
     */
    static void itemBox(Native950QuestAcceptanceKit k, int item, String text) {
        k.check(k.f.dialogue() == 1189, "the item box 1189 is up, got " + k.f.dialogue());
        k.check(text.equals(k.f.text(1189, 3)), "item box text '" + text + "', got '" + k.f.text(1189, 3) + "'");
        int shown = -1;
        for (Native950QuestTestFixture.Frame fr : k.f.frames) if (fr.kind == com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.RUNCLIENTSCRIPT) {
            byte[] b = fr.body; int n = b.length;
            if (n >= 11 && Native950QuestTestFixture.be(b, n - 4) == Native950QuestPresentation.ITEM_BOX_SCRIPT && b[0] == 'i' && b[1] == 'i' && b[2] == 0) shown = Native950QuestTestFixture.be(b, 7);
        }
        k.check(shown == item, "RUNCLIENTSCRIPT 3449 shows item " + item + ", got " + shown);
        k.f.cont();
        k.check(k.f.dialogue() != 1189, "1189:20 answered the item box");
    }

    /**
     * Searches the open cupboard so that the click reaches the router at attention phase {@code clickPhase}: the kit's
     * object() first re-places the player beside the cupboard (a fixed number of ticks from the same world), so that
     * cost is measured and waited out before the real Search.
     */
    static void search(Native950QuestAcceptanceKit k, Native950QTheKnightsSword q, WorldObject open, int clickPhase) {
        long before = q.vyvinClock(); k.f.approach(open); int cost = (int) (q.vyvinClock() - before);
        waitFor(k, () -> q.vyvinPhase() == Math.floorMod(clickPhase - cost, VYVIN_CYCLE));
        k.object(open, "Search");
    }

    /**
     * A raw object click sent from where the player stands, exactly as the client sends it, once the previous move's lock
     * has ended: the router walks the real route and acts; nothing may be refused, and {@code done} must hold within 40 ticks.
     */
    static int raw(Native950QuestAcceptanceKit k, WorldObject o, int option, int clickedId, BooleanSupplier done, String what) { return raw(k, o, option, clickedId, done, what, 40); }

    /** {@link #raw(Native950QuestAcceptanceKit, WorldObject, int, int, BooleanSupplier, String)} with room for a longer walk; returns the ticks it took. */
    static int raw(Native950QuestAcceptanceKit k, WorldObject o, int option, int clickedId, BooleanSupplier done, String what, int maxTicks) {
        settle(k);
        long refused = k.rejections();
        k.f.objectClick(o, option, clickedId);
        int ticks = 0;
        for (; ticks < maxTicks && !done.getAsBoolean(); ticks++) k.tick(1);
        k.check(done.getAsBoolean(), what + " (player at " + k.p() + ", chat " + k.chat() + ")").check(k.rejections() == refused, what + ": the router refused nothing");
        return ticks;
    }

    /**
     * A climb locks the player for wall-clock time (Player.lock(ticks) = ticks x 600 ms) while kit ticks take microseconds,
     * so the previous climb's lock is waited out in real time, ticking, as a client's next click would be.
     */
    static void settle(Native950QuestAcceptanceKit k) {
        for (int i = 0; i < 60 && (k.p().isLocked() || k.p().hasWalkSteps()); i++) { k.tick(1); try { Thread.sleep(50); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
    }

    /** The 1-based cache option carrying this label (the client's own numbering), checked rather than assumed. */
    static int option(Native950QuestAcceptanceKit k, WorldObject o, String label) {
        String[] options = o.getDefinitions().options;
        for (int i = 0; options != null && i < options.length; i++) if (label.equalsIgnoreCase(options[i])) return i + 1;
        k.check(false, "object " + o.getId() + " has no '" + label + "' option");
        return -1;
    }

    /** A closed door opened by a raw Open click sent from where the player stands; the router walks there first. */
    static void openDoor(Native950QuestAcceptanceKit k, int id, int x, int y, int plane, String what) {
        WorldObject shut = k.object(id, x, y, plane);
        raw(k, shut, option(k, shut, "Open"), id, () -> World.getObjectWithType(new WorldTile(x, y, plane), shut.getType()) != shut,
                "the router walks to " + what + " (" + id + " at " + x + "," + y + "," + plane + ") and opens it");
    }

    /** A raw Smith click on the anvil from where the player stands: the router walks there and the Smith interface opens. */
    static void smith(Native950QuestAcceptanceKit k, WorldObject anvil) {
        raw(k, anvil, option(k, anvil, "Smith"), ANVIL, () -> forgeOpen(k), "the router walks to the anvil in Thurgo's hut and Smith opens its interface", 60);
        k.check(k.f.opened(1477, 727, FORGE), "interface 37 is mounted in 1477:727");
    }

    static boolean forgeOpen(Native950QuestAcceptanceKit k) {
        try {
            java.lang.reflect.Field field = Native950Interactions.class.getDeclaredField("forgeUi"); field.setAccessible(true);
            return ((Native950ForgeUi) field.get(k.f.input)).isOpen();
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    static int metal(Native950QuestAcceptanceKit k, int id) { return Native950MetalBank.amount(k.p(), id); }

    /** A second player searches the open cupboard from where it stands while Sir Vyvin watches: its own HEY! box opens and is left open. */
    static void caughtFriend(Native950QuestAcceptanceKit k, Native950QTheKnightsSword q, Native950QuestTestFixture friend, WorldObject open) {
        waitFor(k, () -> q.vyvinPhase() == 0);
        friend.objectClick(open, 1, OPEN_CUPBOARD); friend.run(2);
        k.check(friend.dialogue() == 1184 && friend.text(1184, 10) != null && friend.text(1184, 10).contains("STAY OUT of MY cupboard!"),
                "the friend is caught at the cupboard, got " + friend.dialogue() + " '" + friend.text(1184, 10) + "' at " + friend.player);
        k.check(friend.amount(PORTRAIT) == 0, "the friend found nothing");
    }

    /** One live world tick at a time: the kit's tick in Native950World's phase order, with Thurgo walked after the players as the world walks him. */
    static void live(Native950QuestAcceptanceKit k, NPC thurgo, int ticks) {
        for (int i = 0; i < ticks; i++) k.f.worldTick(() -> { }, thurgo::processNative950Movement);
        k.tick(0);
    }

    /** A free floor tile two tiles from the NPC and at least two from the player (where a wander step could take him). */
    static WorldTile freeTileTwoAway(Native950QuestAcceptanceKit k, NPC n) {
        for (int dx = -2; dx <= 2; dx++) for (int dy = -2; dy <= 2; dy++) {
            WorldTile t = new WorldTile(n.getX() + dx, n.getY() + dy, n.getPlane());
            if (Math.max(Math.abs(dx), Math.abs(dy)) == 2 && World.isFloorFree(t.getPlane(), t.getX(), t.getY()) && !k.p().withinDistance(t, 1)) return t;
        }
        throw new AssertionError("no free tile two tiles from " + n);
    }

    /** Ticks (at most two attention cycles) until the condition holds. */
    static void waitFor(Native950QuestAcceptanceKit k, BooleanSupplier condition) {
        for (int i = 0; i < 2 * VYVIN_CYCLE + 40 && !condition.getAsBoolean(); i++) k.tick(1);
        k.check(condition.getAsBoolean(), "the awaited condition held within " + (2 * VYVIN_CYCLE + 40) + " ticks");
    }
}
