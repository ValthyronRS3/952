package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;

import static com.rs.game.player.client.Native950QMurderMystery.*;

/**
 * Murder Mystery walkthrough through real encrypted client inputs (QUESTS10): every Quick-guide step in order with the
 * murderer pinned to Bob (red thread), then a second investigation with Elizabeth (blue thread) that also covers the owed
 * reward, the lost-evidence branches and the guard's partial-evidence answers. Obligations A-K of QUEST-TESTING-950.
 */
public final class Native950QMurderMysteryAcceptance {
    static final String REWARD_LINES = "3 Quest Points<br>1,406 Crafting XP<br>2,000 coins";

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Murder Mystery", KEY, new WorldTile(2741, 3560, 0), k -> {
            Native950QMurderMystery q = Native950QMurderMystery.module();
            k.check(q != null, "the real Murder Mystery module is registered");
            // ---------------------------------------------------------------- B: population
            WorldTile[] mansion = {GUARD_TILE, FAMILY_TILES[0], SALESMAN_TILE};
            k.populate(r -> Native950QuestSpawns.ensure(q, r), SUSPECTS, FAMILY_TILES);
            k.liveWorld(mansion);
            k.liveWorld(mansion);                                                         // a second drain duplicates nothing
            for (int i = 0; i < SUSPECTS; i++) k.expectPlacedOnce(ANNA_NPC + i, FAMILY_TILES[i]);
            k.expectPlacedOnce(GUARD, GUARD_TILE).expectPlacedOnce(GOSSIP, GOSSIP_TILE).expectPlacedOnce(SALESMAN, SALESMAN_TILE);
            NPC guard = k.npc(GUARD, GUARD_TILE), gossip = k.npc(GOSSIP, GOSSIP_TILE), salesman = k.npc(SALESMAN, SALESMAN_TILE);
            NPC[] family = new NPC[SUSPECTS];
            for (int i = 0; i < SUSPECTS; i++) family[i] = k.npc(ANNA_NPC + i, FAMILY_TILES[i]);
            NPC hobbes = k.npc(HOBBES, 2736, 3575, 0), louisa = k.npc(LOUISA, 2734, 3581, 0), donovan = k.npc(DONOVAN, 2745, 3576, 1),
                    mary = k.npc(MARY, 2736, 3576, 1), pierre = k.npc(PIERRE, 2750, 3576, 0), stanford = k.npc(STANFORD, 2731, 3579, 0);
            for (NPC n : new NPC[]{hobbes, louisa, donovan, mary, pierre, stanford}) k.expectPlacedOnce(n.getId(), n.getRespawnTile());
            k.check(q.visible(k.p(), family[BOB]), "the Sinclairs are drawn while King's Ransom's varbit is 0");
            k.p().getVarsManager().setVarBit(KR_VARBIT, 5);
            k.check(!q.visible(k.p(), family[BOB]), "the King's Ransom multi-NPC table hides the Sinclairs at 1-89");
            k.p().getVarsManager().setVarBit(KR_VARBIT, 90);
            k.check(q.visible(k.p(), family[BOB]), "... and draws them again at 90");
            k.p().getVarsManager().setVarBit(KR_VARBIT, 0);

            WorldObject window = k.object(WINDOW, 2748, 3577, 0), flour = k.object(FLOUR_BARREL, 2733, 3582, 0), sack = k.object(SACKS, 2731, 3582, 0),
                    gate = k.object(GATE_A, 2750, 3578, 0);
            WorldObject[] barrels = new WorldObject[SUSPECTS], sites = new WorldObject[SUSPECTS];
            for (int i = 0; i < SUSPECTS; i++) {
                barrels[i] = k.object(BARRELS[i], BARREL_TILES[i].getX(), BARREL_TILES[i].getY(), BARREL_TILES[i].getPlane());
                sites[i] = k.object(SITES[i], SITE_TILES[i].getX(), SITE_TILES[i].getY(), SITE_TILES[i].getPlane());
            }

            // ---------------------------------------------------------------- C: nothing before the start; the other owners answer
            k.mark();
            k.npc(family[BOB], "Talk to").expectMessage("He is ignoring you.").expectNoDialogue();
            k.npc(family[CAROL], "Talk to").expectMessage("She is ignoring you.");
            k.object(window, "Investigate").expectMessage("You need the guards' permission to do that.").expectNoDialogue();
            k.object(barrels[BOB], "Search").expectMessage("Nothing interesting happens.").expectItem(SILVER_CUP, 0);
            k.object(sack, "Investigate").expectMessage("Nothing interesting happens.").expectItem(FLYPAPER, 0);
            k.check(k.groundItemPresent(DAGGER) && k.groundItemPresent(PUNGENT_POT), "the world item spawns lie in the study");
            k.check(!q.groundVisible(k.p(), k.floorItem(DAGGER)) && !q.groundVisible(k.p(), k.floorItem(PUNGENT_POT)), "... but are not drawn before the start (\"During Murder Mystery\")");
            k.at(2747, 3578, 0).tryPickup(DAGGER).expectItem(DAGGER, 0);
            k.talk(hobbes).expectLine("This is private property! Please leave!");          // the transcript row (Hobbes's own owner)
            k.talk(louisa).expectLine("I'm far too upset to talk to random people right now.");
            k.talk(gossip).expectLine("There's some kind of commotion up at the Sinclair place I hear.");
            k.talk(salesman).expectLine("I'm afraid I'm all sold out of poison at the moment.");
            k.expectStage(0, 0).expectNoReward();

            // ---------------------------------------------------------------- D: decline, unmet requirement, accept
            k.talk(guard, "Not Right Now").expectTranscript("me: What's going on here?", "npc: Oh, it's terrible!", "npc: If you can help us",
                    "menu: Murder Mystery | Accept Quest | Not Right Now", "me: You should do your own dirty work.", "npc: Get lost then").expectStage(0, 0);
            Native950QuestCatalog.Quest def = Native950QuestCatalog.get(KEY);
            int[] fake = {Skills.CRAFTING, 99};
            def.skills.add(fake);
            try { k.talk(guard, "Accept Quest").expectRequirementRefusal(); } finally { def.skills.remove(fake); }
            k.check(def.skills.isEmpty(), "the cache's own (empty) requirement list is restored");
            murdererSource = () -> BOB;
            k.talk(guard, "Accept Quest").expectTranscript("me: Sure, I'll help!", "npc: Thanks a lot!", "me: What should I be doing to help?", "npc: Look around and investigate")
                    .expectStage(STARTED, BOB).expectVar(QUEST_VARP, STARTED);
            k.relog().expectStage(STARTED, BOB);
            k.check(q.journal(k.p()).equals(java.util.Arrays.asList(DESCRIPTION_1, DESCRIPTION_2, DESCRIPTION_3)), "a fresh investigation's journal is the cache description: " + q.journal(k.p()));

            // the guard with no evidence: the accusation tree, nothing changes
            k.talk(guard, "I know who did it!", "It was one of his family!", "It was one of the men...", "I'm certain it was Bob.")
                    .expectTranscript("me: I know who did it!", "npc: Really? That was quick work! Who?", "box: <p=1>You tell the guard who you suspect of the crime.",
                            "npc: Tch. You wouldn't last a day").expectStage(STARTED, BOB);
            k.talk(guard, "How did Lord Sinclair die?").expectLine("Mary, the maid, found the body in the study");
            k.talk(guard, "I know who did it!", "The butler did it!").expectLine("the butler is kind of shifty looking").expectStage(STARTED, BOB);

            // ---------------------------------------------------------------- E: the house of crime
            k.object(gate, "Investigate").expectLine("the guard dog starts barking loudly at you");
            k.at(2747, 3578, 0).walkTo(2746, 3577);
            k.check(q.groundVisible(k.p(), k.floorItem(DAGGER)) && q.groundVisible(k.p(), k.floorItem(PUNGENT_POT)), "the dagger and the pungent pot are drawn for the investigator");
            // the default RS3 looting: a Take near two items opens the area-loot window; each row is taken through it
            k.tryPickup(DAGGER).expectOpened(Native950AreaLoot.ROOT, Native950AreaLoot.HOST, Native950AreaLoot.INTERFACE).expectItem(DAGGER, 0);
            lootRow(k, DAGGER).expectLine("This knife doesn't seem sturdy enough to have killed Lord Sinclair.").expectItem(DAGGER, 1);
            k.dialogue();
            lootRow(k, PUNGENT_POT).expectLine("It seems like Lord Sinclair was drinking from this before he died.").expectItem(PUNGENT_POT, 1);
            k.dialogue();
            k.check(!k.groundItemPresent(DAGGER) && !k.groundItemPresent(PUNGENT_POT), "both scene items were taken");
            respawn(k);
            k.check(k.groundItemPresent(DAGGER) && k.groundItemPresent(PUNGENT_POT), "the world spawns put both back after 60 seconds");
            k.tryPickup(DAGGER);
            lootRow(k, DAGGER).expectMessage("I already have the murder weapon.").expectItem(DAGGER, 1);
            lootRow(k, PUNGENT_POT).expectMessage("I already have the poisoned pot.").expectItem(PUNGENT_POT, 1);
            k.check(k.groundItemPresent(DAGGER) && k.groundItemPresent(PUNGENT_POT), "a refused Take leaves both in place");
            // the window: a stale form is refused, the drawn one gives the red thread
            k.objectAs(window, 2, WINDOW_SMASHED_2).expectRejected().expectItem(THREAD_RED, 0);
            k.object(window, "Investigate").expectLine("Some thread seems to have been caught on a loose nail on the window.").expectItem(THREAD_RED, 0);
            k.cont();
            k.expectMessage("You take the thread.").expectItem(THREAD_RED, 1).expectStage(STARTED, BOB | THREAD);
            k.object(window, "Investigate").dialogue().expectLine("You have already taken the thread.").expectItem(THREAD_RED, 1);
            k.object(window, "Break").expectMessage("You don't want to damage evidence!");
            k.relog().expectStage(STARTED, BOB | THREAD);
            // the guard with only the thread goes straight to it
            k.talk(guard, "I know who did it!").expectTranscript("me: I know who did it!", "me: I have proof that it wasn't any of the servants!",
                    "me: All the servants dress in black", "npc: That's some good work there.").expectStage(STARTED, BOB | THREAD);
            // the red thread's suspects: Bob's barrel downstairs, Carol's upstairs (real stairs)
            k.fill(0).object(barrels[BOB], "Search").expectMessage("You don't have enough inventory space.").expectItem(SILVER_CUP, 0).unfill();
            k.object(barrels[BOB], "Search").dialogue().expectLine("There's something shiny hidden at the bottom. You take Bob's silver cup.").expectItem(SILVER_CUP, 1);
            k.object(barrels[BOB], "Search").expectMessage("I already have Bob's cup.").expectItem(SILVER_CUP, 1);
            WorldObject up = k.object(25682, 2736, 3581, 0);
            k.object(up, "Climb-up");
            unlock(k);
            k.check(k.p().getPlane() == 1, "the mansion staircase leads to the bedrooms upstairs");
            k.object(barrels[CAROL], "Search").dialogue().expectLine("You take Carol's silver bottle.").expectItem(SILVER_BOTTLE, 1);
            k.object(barrels[DAVID], "Search").dialogue().expectLine("You take David's silver book.").expectItem(SILVER_BOOK, 1);
            WorldObject down = k.object(25683, 2736, 3581, 1);
            k.object(down, "Climb-down");
            unlock(k);
            k.check(k.p().getPlane() == 0, "back down the stairs");
            k.relog();

            // ---------------------------------------------------------------- E: the evidence (flour, flypaper, prints)
            k.object(flour, "Take From").expectMessage("You need something to put the flour in.").expectItem(POT_OF_FLOUR, 0);
            k.give(EMPTY_POT, 3);
            k.object(flour, "Take From").expectMessage("You take some flour from the barrel. There's still plenty of flour left.").expectItem(POT_OF_FLOUR, 1).expectItem(EMPTY_POT, 2);
            k.use(EMPTY_POT, flour).expectMessage("You take some flour from the barrel.").expectItem(POT_OF_FLOUR, 2);
            k.use(PUNGENT_POT, flour).dialogue().expectLine("You probably shouldn't use evidence from a crime scene to keep flour in.").expectItem(PUNGENT_POT, 1);
            k.object(flour, "Take From").expectItem(POT_OF_FLOUR, 3).expectItem(EMPTY_POT, 0);
            k.object(sack, "Investigate").expectTranscript("box: <p=1>There's some flypaper in there. Should I take it?");
            k.dialogue("No, I don't see any need for it.").expectMessage("You leave the paper in the sack.").expectItem(FLYPAPER, 0);
            for (int i = 1; i <= 3; i++)
                k.object(sack, "Investigate").dialogue("Yes, it might be useful.").expectLine("You take a piece of fly paper. There is still plenty of fly paper left.").expectItem(FLYPAPER, i);
            k.use(FLYPAPER, SILVER_CUP).expectMessage("Nothing interesting happens.").expectItem(FLYPAPER, 3).expectItem(SILVER_CUP, 1);   // not dusted yet
            k.use(POT_OF_FLOUR, DAGGER).expectChat("You sprinkle a small amount of flour on the murder weapon.", "The murder weapon is now coated with a thin layer of flour.")
                    .expectItem(DAGGER_DUSTED, 1).expectItem(DAGGER, 0).expectItem(EMPTY_POT, 1);
            k.use(FLYPAPER, DAGGER_DUSTED).expectChat("You use the flypaper on the floury dagger.", "You have a clean impression of the murderer's finger prints.")
                    .expectItem(UNKNOWN_PRINT, 1).expectItem(DAGGER, 1).expectItem(FLYPAPER, 2);
            k.use(SILVER_CUP, POT_OF_FLOUR).expectChat("You sprinkle the flour on Bob's cup.", "The cup is now coated with a thin layer of flour.").expectItem(SILVER_CUP + 1, 1);
            k.use(POT_OF_FLOUR, PUNGENT_POT).expectChat("You sprinkle a small amount of flour on the strange smelling pot.", "The surface isn't shiny enough to take a fingerprint from.")
                    .expectItem(PUNGENT_POT, 1).expectItem(POT_OF_FLOUR, 0);
            k.use(SILVER_BOTTLE, FLYPAPER).expectMessage("Nothing interesting happens.").expectItem(SILVER_BOTTLE, 1).expectItem(FLYPAPER, 2);   // the bottle is not dusted yet
            k.give(POT_OF_FLOUR, 1);
            k.use(POT_OF_FLOUR, SILVER_BOTTLE).expectChat("You sprinkle the flour on Carol's bottle.", "The bottle is now coated with a thin layer of flour.");
            k.use(FLYPAPER, SILVER_CUP + 1).expectChat("You use the flypaper on the flour covered cup.", "You have a clean impression of Bob's finger prints.")
                    .expectItem(PRINTS[BOB], 1).expectItem(SILVER_CUP, 1);
            k.use(SILVER_BOTTLE + 1, FLYPAPER).expectChat("You use the flypaper on the flour covered bottle.", "You have a clean impression of Carol's finger prints.")
                    .expectItem(PRINTS[CAROL], 1).expectItem(FLYPAPER, 0);
            k.use(PRINTS[CAROL], UNKNOWN_PRINT).dialogue()
                    .expectLine("They don't seem to be the same. I guess that clears Carol of the crime. You destroy the useless fingerprint.").expectItem(PRINTS[CAROL], 0).expectItem(UNKNOWN_PRINT, 1);
            k.expectFails("the killer's print before the matching print is compared", () -> k.expectItem(KILLERS_PRINT, 1));
            k.use(UNKNOWN_PRINT, PRINTS[BOB]).expectMessage("The finger prints are an exact match to Bob's.").expectItem(KILLERS_PRINT, 1).expectItem(UNKNOWN_PRINT, 0)
                    .expectItem(PRINTS[BOB], 1);
            k.relog().expectStage(STARTED, BOB | THREAD);
            // the guard with two pieces offers both
            k.talk(guard, "I know who did it!").expectMenu("I have proof that it wasn't any of the servants.", "I have the finger prints of the culprit.");
            k.dialogue("I have the finger prints of the culprit.").expectLine("I have Bob's finger prints here.").expectLine("we can't arrest someone on just this").expectStage(STARTED, BOB | THREAD);

            // ---------------------------------------------------------------- E: the poison
            k.talk(gossip, "Who do you think was responsible?").expectTranscript("me: I'm investigating the murder up at the Sinclair place.",
                    "npc: Murder is it?", "me: Who do you think was responsible?", "npc: Well, I guess it could have been an intruder", "npc: Especially as I heard that the poison salesman");
            random = bound -> 0;
            k.talk(gossip, "I am so confused about who did it.").expectLine("He called them 'finger prints'.");
            k.talk(gossip, "What can you tell me about the Sinclairs?", "What can you tell me about his sons?", "Tell me about Bob.").expectLine("I heard Bob is addicted to Tea.");
            k.talk(family[BOB]).expectMenu("Who do you think was responsible?", "Where were you when the murder happened?", "Do you recognise this thread?");
            k.dialogue("Do you recognise this thread?").expectTranscript("me: Do you recognise this thread?", "box: <p=1>You show him the thread you discovered.",
                    "npc: It's some red thread. I suppose you think that's some kind of clue?");
            k.object(sites[BOB], "Investigate").expectMessage("It's a very old beehive.").expectStage(STARTED, BOB | THREAD);
            k.talk(salesman, "Who did you sell Poison to at the house?").expectLine("Anna, Bob, Carol, David, Elizabeth and Frank all bought a bottle!")
                    .expectStage(STARTED, BOB | THREAD | SALESMAN_TOLD);
            k.talk(salesman, "I have this pot I found at the murder scene...").expectLine("that smells exactly like my Patented Multi Purpose Poison");
            k.relog().expectStage(STARTED, BOB | THREAD | SALESMAN_TOLD);
            k.talk(hobbes, "Do you know why so much poison was bought recently?").expectLine("Elizabeth was extremely annoyed by the mosquito nest");
            k.talk(stanford, "Do you know why so much poison was bought recently?").expectLine("Bob mentioned to me the other day he wanted to get rid of the bees");
            // a stale answer from far away changes nothing
            k.open(family[BOB]).walkAway().rawChoose(4).expectRejected().expectStage(STARTED, BOB | THREAD | SALESMAN_TOLD);
            k.talk(family[BOB], "Why'd you buy poison the other day?").expectTranscript("me: Why'd you buy poison the other day?", "npc: What's it to you anyway?",
                    "npc: If you absolutely must know, we had a problem with the beehive").expectStage(STARTED, BOB | THREAD | SALESMAN_TOLD | asked(BOB));
            k.talk(family[CAROL], "Why'd you buy poison the other day?").expectLine("the drain outside was").expectStage(STARTED, BOB | THREAD | SALESMAN_TOLD | asked(BOB) | asked(CAROL));
            k.object(sites[CAROL], "Investigate").dialogue().expectLine("The drain seems to have been recently cleaned.").expectStage(STARTED, BOB | THREAD | SALESMAN_TOLD | asked(BOB) | asked(CAROL));
            k.object(sites[ANNA], "Investigate").expectMessage("It's a heap of compost.");
            int beforeProof = BOB | THREAD | SALESMAN_TOLD | asked(BOB) | asked(CAROL);
            k.expectFails("the poison proof before the beehive is checked", () -> k.expectStage(STARTED, beforeProof | PROOF));
            k.object(sites[BOB], "Investigate").dialogue().expectLine("The beehive buzzes with activity. These bees definitely don't seem poisoned at all.")
                    .expectStage(STARTED, beforeProof | PROOF);
            k.relog().expectStage(STARTED, beforeProof | PROOF);
            k.check(q.journal(k.p()).contains("Bob lied about what the poison was used for.") && q.journal(k.p()).contains("I have conclusive evidence. I should tell a guard who did it.")
                    && q.journal(k.p()).contains("I found some red thread caught on the study window.") && q.journal(k.p()).contains("The prints on the murder weapon match Bob's prints."),
                    "the journal lists the evidence: " + q.journal(k.p()));

            // ---------------------------------------------------------------- H/I: finishing up
            k.expectFails("completion before the guard is told", () -> k.expectStatus(2));
            int qp = k.questPoints();
            k.mark();
            k.talk(guard, "I know who did it!");
            k.expectTranscript("me: I know who did it!", "me: I have conclusive proof who the killer was.", "npc: You do? That's excellent work.",
                    "box: <p=1>You prove to the guard the thread matches Bob's clothes.", "box: <p=1>You prove to the guard Bob did not use poison on the beehive.",
                    "box: <p=1>You match Bob's finger prints with those on the dagger", "npc: Yes. There's no doubt about it. It must have been Bob who killed his father.",
                    "box: <p=1>You hand over all the evidence.", "npc: Please accept this reward from the family!");
            k.expectCompleted(qp, REWARD_LINES).expectStage(COMPLETE, BOB | Native950QuestRewards.DELIVERED).expectVar(QUEST_VARP, COMPLETE);
            k.expectXp(Skills.CRAFTING, 1406).expectOwned(COINS, 2000);
            k.check(Native950MusicPlayer.isUnlocked(k.p(), Native950QuestPresentation.trackId(MUSIC)), "the reward track Monarch Waltz is unlocked");
            k.check(q.journal(k.p()).get(0).contains("QUEST COMPLETE!") && q.journal(k.p()).size() == 1, "the journal reads complete: " + q.journal(k.p()));
            for (int id = FIRST_QUEST_ITEM; id <= LAST_QUEST_ITEM; id++) k.expectItem(id, 0);
            k.relog().expectVar(1297, qp + 3).expectStatus(2);

            // ---------------------------------------------------------------- I/J: after the quest
            k.mark();
            k.talk(guard).expectTranscript("npc: Excellent work on solving the murder!", "me: Is there anything else I can do?", "npc: Nothing right now, we have it all under control.");
            k.talk(family[BOB]).expectLine("Apparently you aren't as stupid as you look.");
            k.talk(hobbes).expectLine("Thank you for all your help in solving the murder.");
            k.talk(salesman).expectLine("I hear you're pretty smart to have solved the Sinclair Murder!");
            k.object(barrels[FRANK], "Search").expectMessage("Nothing interesting happens.");
            k.expectNoReward();
            k.summary("Bob: crime scene, red thread, Bob/Carol/David barrels via the real stairs, flour + flypaper prints, gossip, salesman, the beehive lie, completion with 2,000 coins + 1,406 Crafting XP");

            // ---------------------------------------------------------------- a second player state: Elizabeth (blue), owed reward, lost evidence
            k.stage(0, 0).clearBackpack();
            murdererSource = () -> ELIZABETH;
            k.talk(guard, "Accept Quest").expectStage(STARTED, ELIZABETH);
            murdererSource = () -> 99;                                                      // a later pick never changes this player's murderer
            k.relog().expectStage(STARTED, ELIZABETH);
            k.object(window, "Investigate").dialogue().expectMessage("You take the thread.").expectItem(THREAD_BLUE, 1).expectItem(THREAD_RED, 0);
            k.take(THREAD_BLUE).object(window, "Investigate").dialogue().expectLine("Lucky for you there's some thread left. You should be less careless in future.").expectItem(THREAD_BLUE, 1);
            k.take(THREAD_BLUE).bank(THREAD_BLUE, 1).object(window, "Investigate").dialogue().expectLine("You have already taken the thread.").expectItem(THREAD_BLUE, 0);
            k.give(THREAD_BLUE, 1);                                                           // setup: the banked thread withdrawn again (the bank copy stays)
            k.talk(family[FRANK], "Do you recognise this thread?").expectLine("It kind of looks like the same material as my trousers are made of");
            k.talk(family[BOB], "Do you recognise this thread?").expectLine("It's some thread. Great clue. No, really.");
            k.talk(family[ELIZABETH]).expectMenu("Who do you think was responsible?", "Where were you when the murder happened?", "Do you recognise this thread?");
            k.dialogue("Do you recognise this thread?").expectLine("Looks like Blue thread to me.").expectLine("I suppose it does. So what?");
            k.talk(family[ELIZABETH]).expectMenu("Who do you think was responsible?", "Where were you when the murder happened?", "Do you recognise this thread?");
            k.dialogue("Who do you think was responsible?");
            k.talk(family[ELIZABETH]).check(!k.menu().contains("Why'd you buy poison the other day?"), "no poison question before the salesman's answer");
            k.dialogue("Where were you when the murder happened?").expectLine("I was out.");
            k.talk(salesman, "Who did you sell Poison to at the house?");
            k.talk(family[ELIZABETH], "Why'd you buy poison the other day?").expectLine("There was a nest of mosquitos under the fountain").expectLine("Doesn't everyone?");
            k.object(sites[ELIZABETH], "Investigate").dialogue().expectTranscript("box: <p=1>The fountain is swarming with mosquitos.", "me: I hate mosquitos, they're so annoying!",
                    "box: <p=1>It's certainly clear nobody's used poison here.");
            int ready = ELIZABETH | THREAD | SALESMAN_TOLD | asked(ELIZABETH) | PROOF;
            k.expectStage(STARTED, ready);
            k.talk(guard, "I know who did it!").expectMenu("I have proof that it wasn't any of the servants.", "I have proof one of the family lied about the poison.");
            k.dialogue("I have proof one of the family lied about the poison.").expectTranscript("me: I have proof that Elizabeth is lying about the poison.", "npc: Oh really? How did you get that?",
                    "npc: Hmm. That's some good detective work there.");
            k.object(barrels[ELIZABETH], "Search").dialogue().expectItem(SILVER_NEEDLE, 1);
            k.object(barrels[FRANK], "Search").dialogue().expectItem(SILVER_POT, 1);
            k.use(SILVER_POT, flour).dialogue().expectLine("You probably shouldn't use evidence from a crime scene to keep flour in.");
            k.give(POT_OF_FLOUR, 3).give(FLYPAPER, 3);
            k.at(2747, 3578, 0).tryPickup(DAGGER);
            lootRow(k, DAGGER).expectItem(DAGGER, 1).dialogue().tick(2);                        // the respawned dagger for the second investigation
            int[][] pairs = {{POT_OF_FLOUR, DAGGER}, {FLYPAPER, DAGGER_DUSTED}, {POT_OF_FLOUR, SILVER_NEEDLE}, {FLYPAPER, SILVER_NEEDLE + 1}, {POT_OF_FLOUR, SILVER_POT}, {FLYPAPER, SILVER_POT + 1}};
            for (int[] pair : pairs) k.use(pair[0], pair[1]).tick(1);
            k.expectItem(UNKNOWN_PRINT, 1).expectItem(PRINTS[ELIZABETH], 1).expectItem(PRINTS[FRANK], 1);
            k.use(PRINTS[FRANK], UNKNOWN_PRINT).dialogue().expectLine("I guess that clears Frank of the crime.");
            k.use(PRINTS[ELIZABETH], UNKNOWN_PRINT).expectMessage("The finger prints are an exact match to Elizabeth's.").expectItem(KILLERS_PRINT, 1);
            // H: a controller refuses the reward: the evidence is handed over, the quest completes, the reward is owed
            int qp2 = k.questPoints();
            k.mark();
            k.vetoAdds(() -> k.talk(guard, "I know who did it!"));
            k.expectLine("It must have been Elizabeth who killed her father.").expectCompleted(qp2, REWARD_LINES + "<br>" + q.owedLine(k.p()));
            k.expectStage(COMPLETE, ELIZABETH).expectXp(Skills.CRAFTING, 0).expectOwned(COINS, 0).expectItem(KILLERS_PRINT, 0).expectItem(THREAD_BLUE, 0);
            k.relog().expectStage(COMPLETE, ELIZABETH);
            k.talk(guard).expectLine("Please accept this reward from the family!").expectStage(COMPLETE, ELIZABETH | Native950QuestRewards.DELIVERED)
                    .expectXp(Skills.CRAFTING, 1406).expectOwned(COINS, 2000);
            k.mark().talk(guard).expectLine("Excellent work on solving the murder!").expectNoReward();
            k.summary("Elizabeth: blue thread lost and re-found, fountain lie, partial-evidence answers, a vetoed reward owed then claimed once");

            // ---------------------------------------------------------------- K: malformed rows, and the pick is random
            k.expectMalformedRows(new int[]{STARTED, 6}, new int[]{STARTED, BOB | 1 << 13}, new int[]{STARTED, BOB | asked(ANNA)},
                    new int[]{STARTED, BOB | SALESMAN_TOLD | PROOF}, new int[]{STARTED, BOB | HANDED}, new int[]{COMPLETE, 7}, new int[]{0, 1});
            murdererSource = () -> ThreadLocalRandomHolder.next();
            java.util.Set<Integer> seen = new java.util.HashSet<>();
            for (int i = 0; i < 60; i++) { k.stage(0, 0); k.check(q.start(k.p()), "start " + i); seen.add(murdererOf(q.questFlags(k.p()))); }
            k.check(seen.size() >= 4 && java.util.Collections.max(seen) < SUSPECTS, "the default pick is random over the six suspects: " + seen);
            k.summary("malformed rows held; the default murderer pick spans the suspects");
        });
    }
    /** The production default pick, restored for the randomness check. */
    static final class ThreadLocalRandomHolder { static int next() { return java.util.concurrent.ThreadLocalRandom.current().nextInt(SUSPECTS); } }
    /** Clicks the area-loot window's row of {@code itemId} (IF_BUTTON1 on 1622:11 with the row's slot), as the client does. */
    static Native950QuestAcceptanceKit lootRow(Native950QuestAcceptanceKit k, int itemId) {
        java.util.List<com.rs.game.item.floor.FloorItem> rows = window(k).rows();
        int slot = -1;
        for (int i = 0; i < rows.size() && slot < 0; i++) if (rows.get(i).getId() == itemId) slot = i;
        k.check(slot >= 0, "the area-loot window lists " + itemId + ": " + rows);
        return k.button(Native950AreaLoot.INTERFACE, Native950AreaLoot.ITEMS, 1, slot, itemId);
    }
    /** The player's open area-loot window (read only: the rows the client was shown, in slot order). */
    @SuppressWarnings("unchecked")
    static Native950AreaLoot window(Native950QuestAcceptanceKit k) {
        try {
            java.lang.reflect.Field f = Native950AreaLoot.class.getDeclaredField("ACTIVE"); f.setAccessible(true);
            java.lang.ref.WeakReference<Native950AreaLoot> ref = ((java.util.Map<Object, java.lang.ref.WeakReference<Native950AreaLoot>>) f.get(null)).get(k.p());
            Native950AreaLoot w = ref == null ? null : ref.get();
            k.check(w != null && w.isOpen(), "the area-loot window is open");
            return w;
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    /** 101 world ticks of the world item spawns' respawn countdown (Native950World.worldTick runs it; the fixture tick does not). */
    static void respawn(Native950QuestAcceptanceKit k) {
        for (int i = 0; i <= Native950WorldSpawns.RESPAWN_TICKS; i++) { Native950WorldSpawns.worldTick(); k.tick(1); }
    }
    static void unlock(Native950QuestAcceptanceKit k) throws InterruptedException {
        for (int i = 0; i < 60 && k.p().isLocked(); i++) Thread.sleep(50);
        k.tick(3);
        k.check(!k.p().isLocked(), "the movement lock expired");
    }
}
