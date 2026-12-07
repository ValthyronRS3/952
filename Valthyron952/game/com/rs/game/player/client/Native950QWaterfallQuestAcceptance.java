package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;

import static com.rs.game.player.client.Native950QWaterfallQuest.*;

/**
 * Waterfall Quest start to finish through {@link Native950QuestAcceptanceKit}: every Quick-guide step as an encrypted client
 * input in wiki order (Almera, the raft, Hudon from the land mound, the swim downstream, the bookcase and the Book on
 * Baxtorian, the Gnome Village Dungeon's crate, gate and Golrie, Glarial's tombstone with and without combat items, the chest
 * and the coffin, the raft again, the rope on the rock and on the dead tree, the waterfall door with and without the amulet,
 * the dungeon crate and both key doors, 18 runes on six pillars, the amulet on Glarial's statue, the urn on the Chalice of
 * Eternity), varp 2353 on the wire after each, relogs, stale/forged/replayed inputs, the full-backpack refusal and the owed
 * treasure, the completion pipeline, post-quest lines, the other owners of the shared scenery, and malformed rows.
 *
 * <p>Hudon stands on a rock in the river that no walkable tile touches; he is talked to from where the player stands
 * ({@link #talkHere}), which is how the module's approach range ({@code reachesNpc}) is reached through the real router. The
 * raised Chalice of Eternity (plane 1) and Glarial's statue (multiloc 2006 drawn as 98546) are clicked with the ids and tile
 * the client sends ({@link #clickAs}, {@link #useAs}), not with the kit's map-object encoders.
 */
public final class Native950QWaterfallQuestAcceptance {
    static final String REWARD_LINES = "1 Quest Point<br>13,750 Attack XP<br>13,750 Strength XP<br>2 gold bars<br>2 diamonds<br>40 mithril seeds<br>Access to the Waterfall Dungeon";
    static final int BRONZE_SWORD = 1277, LOBSTER = 379, COINS = 995, FIRE_RUNE = 554, DUST_RUNE = 4696, HOLY_SYMBOL = 1718;
    static final WorldTile SHORE = new WorldTile(2512, 3486, 0), CENTRE_STAIRS = new WorldTile(2517, 3429, 0);

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Waterfall Quest", KEY, new WorldTile(2521, 3496, 0), k -> {
            Native950QWaterfallQuest m = (Native950QWaterfallQuest) Native950QuestRegistry.implementation(KEY);
            k.check(m != null, "Waterfall Quest is the registered module for key 50");

            // ---- A/B: Golrie placed once in his cell; Almera, Hudon and Hadley used where the world table stands them ----
            k.populate(r -> Native950QuestSpawns.ensure(m, r), 1, GOLRIE_TILE);
            k.liveWorld(ALMERA_TILE, HUDON_TILE, GOLRIE_TILE, new WorldTile(2516, 3428, 0));
            k.expectPlacedOnce(ALMERA, ALMERA_TILE).expectPlacedOnce(HUDON, HUDON_TILE).expectPlacedOnce(GOLRIE, GOLRIE_TILE).expectPlacedOnce(302, new WorldTile(2516, 3428, 0));
            NPC almera = k.npc(ALMERA, ALMERA_TILE), hudon = k.npc(HUDON, HUDON_TILE), golrie = k.npc(GOLRIE, GOLRIE_TILE), hadley = k.npc(302, 2516, 3428, 0);
            WorldObject raft = k.object(RAFT, 2509, 3493, 0), river = k.object(RIVER, 2512, 3475, 0), rock = k.object(ROCK, 2512, 3468, 0),
                    deadTree = k.object(DEAD_TREE, 2512, 3465, 0), barrel = k.object(BARREL, 2512, 3463, 0), ledgeDoor = k.object(LEDGE_DOOR, 2511, 3464, 0),
                    exitDoor = k.object(DUNGEON_EXIT, 2574, 9860, 0), stairs = k.object(1738, 2517, 3429, 0), bookcase = k.object(BOOKCASE, 2520, 3426, 1),
                    ladderDown = k.object(GNOME_LADDER_DOWN, 2533, 3155, 0), ladderUp = k.object(GNOME_LADDER_UP, 2597, 4435, 0),
                    oldLadderUp = k.object(GNOME_LADDER_UP, 2533, 9555, 0), keyCrate = k.object(KEY_CRATE, 2612, 4445, 0), gate = k.object(CELL_GATE, 2579, 4455, 0),
                    tunnel = k.object(TUNNEL, 2608, 4451, 0), tombstone = k.object(TOMBSTONE, 2558, 3444, 0), tombLadder = k.object(TOMB_LADDER, 2556, 9844, 0),
                    chest = k.object(TOMB_CHEST, 2530, 9844, 0), coffin = k.object(TOMB_COFFIN, 2542, 9811, 0), crate = k.object(DUNGEON_CRATE, 2589, 9888, 0),
                    doorSouth = k.object(CHAMBER_DOOR, 2568, 9893, 0), doorNorth = k.object(CHAMBER_DOOR, 2566, 9901, 0), oldDoor = k.object(CHAMBER_DOOR, 2604, 9900, 0),
                    statue = k.object(STATUE_GLARIAL, 2565, 9916, 0), floor = k.object(CHALICE_FLOOR, 2565, 9911, 0), chalice = k.object(CHALICE, 2565, 9911, 1);
            WorldObject[] pillars = new WorldObject[PILLARS.length];
            for (int i = 0; i < PILLARS.length; i++) pillars[i] = k.object(PILLAR, PILLARS[i].getX(), PILLARS[i].getY(), 0);
            k.check(k.clientForm(statue) == STATUE_GLARIAL_FORM, "the client draws Glarial's statue (98546) for multiloc 2006");
            int qp = k.questPoints();

            // ---- C: nothing before the start; Hudon is not the quest's yet; the other owners keep their scenery ----------
            k.check(!m.handlesNpc(k.p(), hudon, 1) && !m.reachesNpc(k.p(), hudon, 1), "stage 0: Hudon is not claimed and has no approach range");
            k.at(2519, 3426, 1).object(bookcase, "Search").expectMessage("You search the bookcase...").expectMessage("You find nothing of interest.").expectItem(BOOK, 0).expectStage(0);
            talkOrdinaryHadley(k, hadley);
            settle(k.at(2533, 9556, 0).object(oldLadderUp, "Climb-up"));                    // the stale copy's ladder keeps its navigation row
            k.check(k.p().matches(new WorldTile(2533, 3156, 0)), "the old dungeon copy's ladder still leads to the maze, at " + k.p());

            // ---- D: Almera: decline, the requirement gate, a walked-away answer, then Accept ------------------------------------
            k.at(2521, 3497, 0).talk(almera).expectTranscript("me: Hello.", "npc: Ah, hello there. Nice to see an outsider for a change, are you busy? I have a problem.")
                    .expectMenu("Accept Quest", "Not Right Now");
            k.choose("Not Right Now").dialogue().expectLine("I'm afraid I'm in a rush.").expectLine("Oh okay, never mind.").expectStage(0).expectStatus(0);
            Native950QuestCatalog.Quest def = Native950QuestCatalog.get(KEY); int[] fake = {Skills.COOKING, 99}; def.skills.add(fake);
            try { k.talk(almera, "Accept Quest").expectRequirementRefusal(); } finally { def.skills.remove(fake); }
            k.talk(almera).expectMenu("Accept Quest", "Not Right Now").walkAway().rawChoose(1).expectRejected().expectStage(0);
            k.expectFails("stage 1 before Accept", () -> k.expectStage(STARTED));
            k.talk(almera, "Accept Quest").expectLine("It's my son Hudon").expectLine("You can use the small raft out back if you wish")
                    .expectStage(STARTED).expectStatus(1).expectVar(QUEST_VARP, STARTED);
            k.replay().expectRejected().expectStage(STARTED);
            k.relog();
            k.talk(almera).expectLine("have you seen my boy yet?").expectLine("you can't be too careful these days.").expectStage(STARTED);

            // ---- 1. Hudon: unheard from the bank; the raft; Hudon from the land mound ---------------------------------------------
            k.at(SHORE);
            talkHere(k, hudon).dialogue().expectLine("Hudon can't hear you because of the noise of the waterfall.").expectStage(STARTED);
            settle(k.at(2510, 3493, 0).object(raft, "Board"));
            k.expectChat("You board the small raft.", "and push off down stream.", "The raft is pulled down stream by strong currents.", "You crash into a small land mound.");
            k.check(k.p().matches(MOUND), "the raft crashes on the land mound, at " + k.p());
            k.check(m.reachesNpc(k.p(), hudon, 1) && !Native950NpcReach.canInteract(k.p(), hudon), "Hudon is in range from the mound although no tile touches him");
            k.expectFails("stage 2 before Hudon", () -> k.expectStage(MET_HUDON));
            talkHere(k, hudon); k.cont(); k.cont();                                                     // G: walk off mid-conversation
            k.walkAway().expectNoDialogue().replay().expectRejected().expectStage(STARTED);
            k.at(MOUND);
            talkHere(k, hudon).dialogue().expectTranscript("me: Hello son, are you okay? You need help?", "npc: It looks like you need the help.",
                    "me: Your mum sent me to find you.", "npc: Don't play nice with me, I know you're looking for the treasure too.",
                    "me: Where is this treasure you talk of?", "npc: Just because I'm small doesn't mean I'm dumb! If I told you, you would take it all for yourself.",
                    "me: Maybe I could help.", "npc: I'm fine alone.").expectStage(MET_HUDON).expectVar(QUEST_VARP, MET_HUDON);
            k.relog();
            k.check(k.p().matches(MOUND), "the relog keeps the player on the mound, at " + k.p());
            talkHere(k, hudon).dialogue().expectLine("Not you still, why don't you give up?").expectLine("Neither is life, kid.").expectStage(MET_HUDON);

            // ---- 2. swim: washed downstream to the tourist centre ------------------------------------------------------------------
            k.walkTo(2512, 3476);
            clickHere(k, river, 1).expectLine("Aargh!");
            k.dialogue().expectLine("The current was too strong, and you were washed downstream.");
            settle(k);
            k.check(k.p().matches(WASHED_UP), "washed up south of the tourist centre, at " + k.p());
            k.at(2521, 3497, 0).talk(almera).expectLine("I saw Hudon by the river but he refused to come back with me.")
                    .expectLine("Why don't you visit the tourist centre south of the waterfall?");

            // ---- 3. the Book on Baxtorian: upstairs, the southern bookcase on the east wall; Hadley's ordinary talk -----------------
            settle(k.at(2517, 3428, 0).object(stairs, "Climb-up"));
            k.check(k.p().getPlane() == 1, "the tourist centre's staircase leads upstairs, at " + k.p());
            k.object(bookcase, "Search").expectMessage("You search the bookcase...").expectMessage("You find a book named 'Book on Baxtorian'").expectItem(BOOK, 1);
            k.object(bookcase, "Search").expectMessage("You find nothing of interest.").expectItem(BOOK, 1);
            k.expectStage(MET_HUDON);
            k.at(2521, 3497, 0).talk(almera).expectLine("how's your treasure hunt going?").expectLine("But please try not crash it this time!");

            // ---- 4. the Gnome Village Dungeon: the crate needs the book read first ------------------------------------------------
            settle(k.at(2533, 3156, 0).object(ladderDown, "Climb-down"));
            k.check(k.p().matches(GNOME_DUNGEON_LANDING), "the maze ladder leads to the RS3 dungeon (mapID 363), at " + k.p());
            k.object(keyCrate, "Search").expectMessage("You search the crate...").expectMessage("You find nothing of interest.").expectItem(GNOME_KEY, 0);
            k.object(tunnel, "Crawl").expectMessage("You don't want to start crawling around in tunnels unless you know where you're going!");
            k.expectFails("stage 3 before the book is read", () -> k.expectStage(READ_BOOK));
            k.item(BOOK, "Read").expectLine("The missing relics");
            k.dialogue().expectLine("Glarial's pebble, a key which allowed her family to visit her tomb.").expectLine("as my kingdom turns to rust.").expectStage(READ_BOOK).expectVar(QUEST_VARP, READ_BOOK).expectItem(BOOK, 1);
            k.relog();
            openFrom(k, gate, CELL[1]).expectMessage("The gate is locked.");
            k.dialogue().expectTranscript("me: Hello, are you ok?", "npc: It's just those blasted hobgoblins. I locked myself in here for protection. But I've left the key somewhere and now I'm stuck.",
                    "me: OK... I'll have a look for a key.");
            k.check(k.p().matches(CELL[1]), "the locked gate keeps the player outside");
            k.object(keyCrate, "Search").expectMessage("You search the crate...").expectMessage("and find a large key.").expectItem(GNOME_KEY, 1);
            k.object(keyCrate, "Search").expectMessage("You find nothing of interest.").expectItem(GNOME_KEY, 1);
            openFrom(k, gate, CELL[1]).expectMessage("The gate is locked.");
            k.dialogue().expectLine("I found a key.").expectLine("Well don't wait all day, give it a try!");
            k.give(ROPE, 1);
            useHere(k, ROPE, gate).expectMessage("Nothing interesting happens.").expectItem(ROPE, 1);      // any other item (pitfall 8)
            k.take(ROPE);
            useHere(k, GNOME_KEY, gate).expectMessage("The key fits the gate.").expectMessage("You open the gate and walk through.");
            settle(k).check(k.p().matches(CELL[2]), "the key lets the player into Golrie's cell, at " + k.p());
            k.expectFails("stage 4 before Golrie", () -> k.expectStage(PEBBLE));
            k.vetoAdds(() -> k.talk(golrie).expectMessage("Mixed with the junk on the floor you find Glarial's pebble."));
            k.expectStage(READ_BOOK).expectItem(PEBBLE_ITEM, 0).expectItem(GNOME_KEY, 1);           // H: a vetoed hand-over moves nothing
            k.fill(0);                                                                                // the key's slot takes the pebble
            k.check(k.p().getInventory().getFreeSlots() == 0, "backpack full before Golrie");
            k.talk(golrie).expectTranscript("me: Hello, is your name Golrie?", "npc: That's me. I've been stuck in here for weeks, those goblins are trying to steal my family's heirlooms. My granddad gave me all sorts of old junk.",
                    "me: Do you mind if I have a look?", "npc: No, of course not.", "me: Could I take this old pebble?",
                    "npc: Oh that, yes have it, it's just some old elven junk I believe.",
                    "npc: Thanks a lot for the key traveller. I think I'll wait in here until those goblins get bored and leave.", "me: OK... Take care Golrie.")
                    .expectChat("You look amongst the junk on the floor.", "Mixed with the junk on the floor you find Glarial's pebble.", "You give Golrie the key.")
                    .expectStage(PEBBLE).expectVar(QUEST_VARP, PEBBLE).expectItem(PEBBLE_ITEM, 1).expectItem(GNOME_KEY, 0);
            k.unfill();
            k.talk(golrie).expectMessage("You find nothing of interest.").expectItem(PEBBLE_ITEM, 1).expectStage(PEBBLE);
            k.relog();
            openFrom(k, gate, CELL[2]).expectMessage("You open the gate and walk through.");
            settle(k).check(k.p().matches(CELL[1]), "the gate lets the player out of the cell, at " + k.p());
            clickHere(k, gate, 1).expectMessage("Golrie has locked himself in.").expectNoDialogue();
            settle(k.at(2597, 4436, 0).object(ladderUp, "Climb-up"));
            k.check(k.p().matches(GNOME_SURFACE_LANDING), "the dungeon ladder leads back into the maze, at " + k.p());

            // ---- 5. Glarial's tomb: no weapons, armour or runes; the chest and the coffin ------------------------------------------
            k.object(tombstone, "Read").expectLine("The grave is covered in elven script.");
            k.dialogue().expectLine("only visitors with peaceful intent can enter.");
            k.give(AIR_RUNE, 6);
            useHere(k.at(2557, 3444, 0), PEBBLE_ITEM, tombstone).expectMessage("You place the pebble in the gravestone's small indent.")
                    .expectMessage("It fits perfectly, but nothing happens.").expectStage(PEBBLE);
            k.check(k.p().matches(TOMBSTONE_EXIT), "runes keep the player out of the tomb");
            k.bank(AIR_RUNE, 6); k.take(AIR_RUNE);
            k.equip(BRONZE_SWORD);
            useHere(k, PEBBLE_ITEM, tombstone).expectMessage("It fits perfectly, but nothing happens.").expectStage(PEBBLE);
            k.worn(BRONZE_SWORD, "Remove").take(BRONZE_SWORD);
            k.check(restricted(1155) && restricted(FIRE_RUNE) && restricted(DUST_RUNE) && !restricted(LOBSTER) && !restricted(COINS) && !restricted(HOLY_SYMBOL)
                    && !restricted(PEBBLE_ITEM) && !restricted(AMULET) && !restricted(ROPE), "armour and runes are refused; food, coins, jewellery and quest items pass");
            k.give(LOBSTER, 1).give(COINS, 100);
            k.expectFails("stage 5 before the tomb", () -> k.expectStage(TOMB));
            useHere(k, PEBBLE_ITEM, tombstone).expectChat("You place the pebble in the gravestone's small indent.", "You hear a loud creak.",
                    "The stone slab slides back revealing a ladder down.", "You climb down to an underground passage.");
            settle(k).expectStage(TOMB).expectVar(QUEST_VARP, TOMB).check(k.p().matches(TOMB_LANDING), "down in Glarial's tomb, at " + k.p());
            k.expectItem(PEBBLE_ITEM, 1).expectItem(LOBSTER, 1);
            k.relog();
            k.object(chest, "Open").expectMessage("You search the chest and find a small amulet.").expectItem(AMULET, 1);
            k.object(chest, "Open").expectMessage("You search the chest but find nothing.").expectItem(AMULET, 1);
            k.object(coffin, "Search").expectChat("You search the coffin", "Inside you find an urn full of ashes.", "You take the urn and close the coffin.").expectItem(URN, 1);
            k.object(coffin, "Search").expectChat("You search the coffin", "You find nothing of interest.", "You close the coffin.").expectItem(URN, 1);
            settle(k.object(tombLadder, "Climb up"));
            k.check(k.p().matches(TOMBSTONE_EXIT), "the tomb's ladder leads up beside the tombstone, at " + k.p());
            k.take(LOBSTER).take(COINS);

            // ---- 6. the raft again; the rope on the rock and the dead tree; the waterfall door ------------------------------------
            k.give(ROPE, 1).give(AIR_RUNE, 6).give(WATER_RUNE, 6).give(EARTH_RUNE, 6);
            settle(k.at(2510, 3493, 0).object(raft, "Board")).check(k.p().matches(MOUND), "the raft again, at " + k.p());
            k.walkTo(MOUND.getX(), MOUND.getY());
            clickHere(k, rock, 1).expectLine("Aargh!");                                                      // "do not click 'swim to rock'"
            k.dialogue().expectLine("washed downstream"); settle(k).check(k.p().matches(WASHED_UP), "swimming to the rock washes the player out, at " + k.p());
            settle(k.at(2510, 3493, 0).object(raft, "Board"));
            k.walkTo(MOUND.getX(), MOUND.getY());
            useHere(k, ROPE, rock); settle(k);
            k.check(k.p().matches(ROCK_ISLAND), "the rope takes the player to the rock island, at " + k.p()).expectItem(ROPE, 1);
            clickHere(k, rock, 1).expectMessage("You don't see that being any help.");
            k.object(deadTree, "Climb").expectChat("You slip and tumble over the water fall.", "You are washed up by the river side.");
            settle(k).check(k.p().matches(WASHED_UP), "climbing the tree without the rope washes the player out, at " + k.p());
            k.at(ROCK_ISLAND);
            useHere(k, ROPE, deadTree).expectChat("You tie the rope to the tree", "and let your self down on to the ledge.");
            settle(k).check(k.p().matches(LEDGE), "the rope lowers the player onto the ledge, at " + k.p());
            k.bank(AMULET, 1); k.take(AMULET);
            clickHere(k, ledgeDoor, 1).expectChat("You peer through the door into a corridor.", "Suddenly the corridor floods...", "flushing you back into the river.",
                    "You tumble over the waterfall...", "and are washed up by the riverside.");
            settle(k).check(k.p().matches(WASHED_UP), "no amulet: the corridor floods, at " + k.p()).expectStage(TOMB);
            unbank(k, AMULET); k.give(AMULET, 1);
            k.at(LEDGE);
            k.expectFails("stage 6 before the waterfall", () -> k.expectStage(DUNGEON));
            clickHere(k, ledgeDoor, 1).expectChat("You peer through the door into a corridor.", "You walk through the door.");
            settle(k).expectStage(DUNGEON).expectVar(QUEST_VARP, DUNGEON).check(k.p().matches(DUNGEON_ENTRY), "inside the waterfall, at " + k.p());
            k.relog();

            // ---- 7. the dungeon crate's key; the two locked doors to the chamber ---------------------------------------------------
            k.object(crate, "Search").expectChat("You search the crate", "and find a large key").expectItem(DUNGEON_KEY, 1);
            k.object(crate, "Search").expectChat("You search the crate", "You find nothing of interest.").expectItem(DUNGEON_KEY, 1);
            openFrom(k, doorSouth, DOOR_SOUTH[1]).expectMessage("The door is locked.");
            k.check(k.p().matches(DOOR_SOUTH[1]), "the first door is locked");
            useHere(k, DUNGEON_KEY, doorSouth).expectMessage("You open the door and walk through.");
            settle(k).check(k.p().matches(DOOR_SOUTH[2]), "the key opens the first door, at " + k.p()).expectStage(DUNGEON);
            k.walkTo(DOOR_NORTH[1].getX(), DOOR_NORTH[1].getY());                                   // the corridor between the doors
            clickHere(k, doorNorth, 1).expectMessage("The door is locked.");
            k.expectFails("stage 7 before the chamber", () -> k.expectStage(CHAMBER));
            useHere(k, DUNGEON_KEY, doorNorth).expectMessage("You open the door and walk through.");
            settle(k).expectStage(CHAMBER).expectVar(QUEST_VARP, CHAMBER).check(k.p().matches(DOOR_NORTH[2]), "inside the chalice chamber, at " + k.p());
            clickHere(k, doorNorth, 1).expectMessage("You open the door and walk through.");
            settle(k).check(k.p().matches(DOOR_NORTH[1]), "the chamber door lets the player back out, at " + k.p());
            useHere(k, DUNGEON_KEY, doorNorth); settle(k).check(k.p().matches(DOOR_NORTH[2]), "and in again with the key").expectStage(CHAMBER);
            settle(k.at(2604, 9899, 0)); clickHere(k, oldDoor, 1).expectMessage("The door is locked.");      // the pre-update chamber stays shut
            k.relog();

            // ---- 8. the runes on the six pillars; the amulet too early floods the cavern ------------------------------------------
            k.at(2565, 9914, 0);
            useAs(k, AMULET, STATUE_GLARIAL_FORM, STATUE_TILE).expectChat("You place the amulet around the neck of the statue.", "You hear the gushing of water...",
                    "Water floods into the cavern!", "You are washed downstream but feel lucky to be alive.", "You still have Glarial's amulet clutched in your hand.");
            settle(k).check(k.p().matches(WASHED_UP), "the early amulet floods the cavern, at " + k.p()).expectItem(AMULET, 1).expectStage(CHAMBER);
            k.at(2563, 9910, 0);
            k.give(FIRE_RUNE, 1).give(DUST_RUNE, 1);
            useHere(k, FIRE_RUNE, pillars[0]).expectMessage("Nothing interesting happens.").expectItem(FIRE_RUNE, 1);
            useHere(k, DUST_RUNE, pillars[0]).expectMessage("Nothing interesting happens.").expectItem(DUST_RUNE, 1);   // combination runes do not work
            k.take(FIRE_RUNE).take(DUST_RUNE);
            k.vetoDeletes(() -> useHere(k, AIR_RUNE, pillars[0]));
            k.expectStage(CHAMBER, 0).expectItem(AIR_RUNE, 6);                                       // H: a vetoed rune moves nothing
            int placed = 0;
            for (int i = 0; i < PILLARS.length; i++) for (int r = 0; r < PILLAR_RUNES.length; r++) {
                useHere(k, PILLAR_RUNES[r], pillars[i]).expectChat("You place the rune on the stand.", "The rune stone disappears in a puff of smoke.");
                placed++;
                if (placed < 18) k.expectStage(CHAMBER, (1 << placed) - 1);
                if (placed == 1) {
                    useHere(k, AIR_RUNE, pillars[0]).expectChat("Nothing interesting happens.", "You remember putting that type of rune there.").expectStage(CHAMBER, 1);
                    k.relog();
                }
                if (placed == 9) k.expectFails("stage 8 after nine runes", () -> k.expectStage(RUNES));
            }
            k.expectStage(RUNES, 0).expectVar(QUEST_VARP, RUNES).expectItem(AIR_RUNE, 0).expectItem(WATER_RUNE, 0).expectItem(EARTH_RUNE, 0);
            k.relog();

            // ---- 9. the treasure without the ashes floods the cavern; the amulet on Glarial's statue ------------------------------
            k.at(2565, 9910, 0);
            clickAs(k, CHALICE, CHALICE_TILE, 1).expectChat("You hear the gushing of water.", "Water floods into the cavern.", "You are washed downstream, but feel lucky to be alive.");
            settle(k).check(k.p().matches(WASHED_UP), "the chalice floods the cavern, at " + k.p()).expectStage(RUNES);
            k.at(2565, 9914, 0);
            k.objectAs(statue, 1, STATUE_GLARIAL_FORM).expectRejected().expectStage(RUNES).expectItem(AMULET, 1);   // G: the statue has no option
            useAs(k, URN, STATUE_GLARIAL_FORM, STATUE_TILE).expectMessage("Nothing interesting happens.").expectItem(URN, 1);
            k.expectFails("stage 9 before the amulet", () -> k.expectStage(STATUE));
            useAs(k, AMULET, STATUE_GLARIAL_FORM, STATUE_TILE).expectChat("You place the amulet around the neck of the statue.", "You hear a loud rumble from beneath...",
                    "The ground raises up before you!").expectStage(STATUE).expectVar(QUEST_VARP, STATUE).expectItem(AMULET, 0);
            k.relog();
            // The Quick guide: taking the chalice now washes the player out and the amulet must be fetched again from the tomb.
            k.at(2565, 9910, 0);
            clickAs(k, CHALICE, CHALICE_TILE, 1).expectMessage("Water floods into the cavern.");
            settle(k).expectStage(RUNES).expectItem(AMULET, 0).expectItem(URN, 1);
            settle(k.at(2531, 9844, 0).object(chest, "Open")).expectMessage("You search the chest and find a small amulet.").expectItem(AMULET, 1);
            k.at(2565, 9914, 0);
            useAs(k, AMULET, STATUE_GLARIAL_FORM, STATUE_TILE).expectStage(STATUE).expectItem(AMULET, 0);

            // ---- 10. the urn on the chalice: room first (wiki), then the treasure and the completion ------------------------------
            k.at(2565, 9910, 0);
            k.fill(2);
            useAs(k, URN, CHALICE, CHALICE_TILE).expectMessage("You need 5 free backpack spaces to carry the treasure.").expectStage(STATUE).expectItem(URN, 1);
            k.unfill();
            useAs(k, AMULET + 0, CHALICE, CHALICE_TILE, false);                                       // G: the amulet is gone; nothing to use
            k.mark();
            useAs(k, URN, CHALICE, CHALICE_TILE).expectChat("You carefully pour the ashes into the chalice", "as you remove the Treasure of Baxtorian.", "The chalice remains standing.",
                    "Inside you find a mithril case", "containing 40 seeds,", "two diamonds and two gold bars.");
            k.expectCompleted(qp, REWARD_LINES);
            k.expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectVar(QUEST_VARP, COMPLETE).expectItem(URN, 0).expectItem(URN_EMPTY, 1)
                    .expectItem(GOLD_BAR, 2).expectItem(DIAMOND, 2).expectItem(MITHRIL_SEEDS, 40).expectXp(Skills.ATTACK, 13750).expectXp(Skills.STRENGTH, 13750);
            k.relog().expectVar(1297, qp + def.points);

            // ---- J: post-quest: ashes only, Hudon and Almera, the dungeon still needs the amulet ---------------------------------
            k.mark();
            clickAs(k, CHALICE, CHALICE_TILE, 1).expectMessage("The chalice only contains some old ashes.");
            k.expectNoReward().expectStage(COMPLETE, Native950QuestRewards.DELIVERED);
            k.at(MOUND);
            talkHere(k, hudon).dialogue().expectTranscript("me: Hello again.", "npc: You stole my treasure. I saw you!", "me: I'll make sure it goes to a good cause.", "npc: Hmmmm!");
            k.at(2521, 3497, 0).talk(almera).expectLine("are you enjoying the tranquil scenery of these parts?").expectLine("Good for all of us!");
            k.expectNoReward();
            k.at(LEDGE);
            clickHere(k, barrel, 1).expectChat("You climb in the barrel and start rocking.", "The barrel falls off the ledge.");
            settle(k).check(k.p().matches(WASHED_UP), "the barrel drops the player downstream, at " + k.p());
            settle(k.at(2575, 9861, 0).object(exitDoor, "Open")).expectMessage("You open the door and walk through.").check(k.p().matches(LEDGE), "out onto the ledge, at " + k.p());

            // ---- G/H: a staged second run with locked XP: the ashes go in, the treasure is owed, the chalice hands it over --------
            k.stage(STATUE, 0); k.give(URN, 1);
            k.p().setXpLocked(true);
            k.at(2565, 9910, 0).mark();
            useAs(k, URN, CHALICE, CHALICE_TILE).expectMessage("Your experience is locked").expectStage(COMPLETE, 0).expectItem(GOLD_BAR, 2);
            k.check(Native950QuestRewards.owed(k.p(), m), "the treasure is owed while XP is locked");
            k.relog();
            k.p().setXpLocked(false);
            k.mark();
            clickAs(k, CHALICE, CHALICE_TILE, 1).expectMessage("two diamonds and two gold bars.").expectStage(COMPLETE, Native950QuestRewards.DELIVERED)
                    .expectItem(GOLD_BAR, 4).expectXp(Skills.ATTACK, 13750);
            clickAs(k, CHALICE, CHALICE_TILE, 1).expectMessage("The chalice only contains some old ashes.").expectItem(GOLD_BAR, 4);

            // ---- K: malformed rows -------------------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{CHAMBER, RUNE_BITS}, new int[]{RUNES, 1}, new int[]{COMPLETE + 1, 0}, new int[]{READ_BOOK, 4}, new int[]{CHAMBER, 1 << 18});

            k.summary("every Quick-guide step of Waterfall Quest through real inputs from Almera to the Chalice of Eternity, Hudon over the river,"
                    + " Golrie's cell, Glarial's tomb gate on combat items, the rope route, 18 pillar runes, the floods and the owed treasure");
        });
    }

    // ================================================================================================ helpers
    /** Hadley is not claimed: his ordinary transcript (npc-transcripts-950.tsv) still answers. */
    static void talkOrdinaryHadley(Native950QuestAcceptanceKit k, NPC hadley) {
        k.check(!Native950QuestHooks.handlesNpc(k.p(), hadley, 1), "Hadley is not claimed by any quest module");
        k.open(hadley).expectLine("Hello there.");
        while (k.conversing()) { if (k.f.dialogue() == 1188) k.choose(k.menu().size()); else k.cont(); }
    }

    /** Talk-to from the tile the player stands on (a zero-step real walk starts the step), checked as decoded. */
    static Native950QuestAcceptanceKit talkHere(Native950QuestAcceptanceKit k, NPC n) {
        k.walkTo(k.p().getX(), k.p().getY());
        k.f.npcClick(n, 1);
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.NpcAction && ((Native950Actions.NpcAction) a).option() == 1 && ((Native950Actions.NpcAction) a).index() == n.getIndex(),
                "Talk to decodes on NPC index " + n.getIndex());
        return k.tick(3);
    }

    /** A wall door or gate opened from {@code side}: a real walk onto that tile, then the encrypted option there. */
    static Native950QuestAcceptanceKit openFrom(Native950QuestAcceptanceKit k, WorldObject door, WorldTile side) {
        k.at(side).walkTo(side.getX(), side.getY());
        return clickHere(k, door, 1);
    }

    /** The encrypted object option from the player's current tile, checked as decoded, then settled. */
    static Native950QuestAcceptanceKit clickHere(Native950QuestAcceptanceKit k, WorldObject o, int option) {
        k.walkTo(k.p().getX(), k.p().getY());
        return clickAs(k, o.getId(), o, option);
    }
    /** The encrypted option on {@code clickedId} at {@code tile} as the client sends it (the drawn form, the raised chalice). */
    static Native950QuestAcceptanceKit clickAs(Native950QuestAcceptanceKit k, int clickedId, WorldTile tile, int option) {
        k.walkTo(k.p().getX(), k.p().getY());
        return clickAs(k, clickedId, tile, option, true);
    }
    private static Native950QuestAcceptanceKit clickAs(Native950QuestAcceptanceKit k, int clickedId, WorldTile tile, int option, boolean unused) {
        return clickAs(k, clickedId, new WorldObject(clickedId, 10, 0, tile.getX(), tile.getY(), tile.getPlane()), option);
    }
    private static Native950QuestAcceptanceKit clickAs(Native950QuestAcceptanceKit k, int clickedId, WorldObject o, int option) {
        k.f.objectClick(o, option, clickedId);
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.ObjectAction && ((Native950Actions.ObjectAction) a).option() == option && ((Native950Actions.ObjectAction) a).objectId() == clickedId
                && ((Native950Actions.ObjectAction) a).x() == o.getX() && ((Native950Actions.ObjectAction) a).y() == o.getY(), "option " + option + " decodes on " + clickedId + " at " + o);
        return settle(k);
    }

    /** Item-on-object (opcode 90) from the player's current tile on a map object, checked as decoded, then settled. */
    static Native950QuestAcceptanceKit useHere(Native950QuestAcceptanceKit k, int item, WorldObject o) {
        return useAs(k, item, o.getId(), o);
    }
    /** Item-on-object with the id the client draws at {@code tile} (Glarial's statue 98546, the raised chalice 2014). */
    static Native950QuestAcceptanceKit useAs(Native950QuestAcceptanceKit k, int item, int drawnId, WorldTile tile) {
        return useAs(k, item, drawnId, new WorldObject(drawnId, 10, 0, tile.getX(), tile.getY(), tile.getPlane()));
    }
    /** As {@link #useAs(Native950QuestAcceptanceKit, int, int, WorldTile)} for an item the player no longer holds: the client cannot send it. */
    static void useAs(Native950QuestAcceptanceKit k, int item, int drawnId, WorldTile tile, boolean held) {
        k.check(held == (k.p().getInventory().getNumberOf(item) > 0), "item " + item + " held = " + held);
    }
    private static Native950QuestAcceptanceKit useAs(Native950QuestAcceptanceKit k, int item, int drawnId, WorldObject o) {
        k.walkTo(k.p().getX(), k.p().getY());
        k.f.useItemOnObject(item, o);
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.ItemOnObjectAction && ((Native950Actions.ItemOnObjectAction) a).sourceItemId() == item
                && ((Native950Actions.ItemOnObjectAction) a).objectId() == drawnId && ((Native950Actions.ItemOnObjectAction) a).x() == o.getX()
                && ((Native950Actions.ItemOnObjectAction) a).y() == o.getY(), "item " + item + " on object " + drawnId + " at " + o + " decodes");
        return settle(k);
    }

    /**
     * Ticks until the router's walk and any stairs/ladder lock are done ({@code Player.lock(ticks)} is wall-clock while the
     * fixture's ticks run faster), at most ~8 s.
     */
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

    /** Removes one stack of {@code id} from the bank (test setup: the item is withdrawn). */
    static void unbank(Native950QuestAcceptanceKit k, int id) {
        k.p().getBank().removeItem(k.p().getBank().getItemSlotCheckIdOnly(id), 1, true, com.rs.game.player.Bank.DESTROY_ITEM);
        k.tick(1);
    }
}
