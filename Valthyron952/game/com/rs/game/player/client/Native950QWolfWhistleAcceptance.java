package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.npc.pet.Pet;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Actions;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QWolfWhistle.*;

/**
 * Wolf Whistle start to finish through {@link Native950QuestAcceptanceKit} with real encrypted inputs: the pre-quest
 * well and NPCs, Not Right Now, the requirement gate, Accept, Stikklebrix's body drawn once the quest is in progress,
 * Scalectrix at the well (the first troll scene read slowly past the scene bound) and talked to directly ("All right,
 * wait here"), the well again with a real summoned spirit wolf dismissed through its own menu, the plan, every
 * material (the rare items asked for, lost and asked for again; the drawers upstairs through the real stairs; the pet
 * shop owner; the body on its multiloc) each with a full backpack and lost through the real Destroy then recovered
 * from its source, the quest items used on the quest's NPCs, objects and items, the obelisk's ordinary infusion
 * answering before stage 20 and at stage 20 without all four materials carried (one destroyed, one banked), the pet
 * shop owner and the obelisk left to their ordinary owners outside the quest's claims (Talk-to at 0, 5 and 15 with the
 * meat held; a gold charm on the obelisk and the shared NPCs), the return with three items (the rare items handed
 * over) and with four, the four enchanted items lost and returned at stage 20, the infusion (a veto, then the real one with its sequence 725), the
 * pouch lost/returned/inspected, the familiar and pet refusals, the summoning scene read slowly and interrupted by a
 * relog at stage 32, the rescue resumed through the well, completion, the lamp, the promised gold charms, a vetoed
 * completion owed and claimed through Scalectrix, Bowloftrix's multi-NPC, the troll cave, malformed rows.
 *
 * <p>The kit's {@code dialogue()} stops at the chatbox item box (1189) and its {@code cont()} expects 1189:15; this
 * acceptance continues an item box through the fixture's own encrypted 1189:20 answer and checks the decoded action
 * ({@link #drive}), reporting the kit gap in the quest report.
 */
public final class Native950QWolfWhistleAcceptance {
    static final String REWARD_LINES = "1 Quest Point<br>276 Summoning XP lamp<br>275 gold charms";
    static final int SPIRIT_WOLF_POUCH = 12047;
    /** A slow reader's wait on every scene page: 12 ticks (7.2 s), so a scene of 9 pages or more outlasts the scene bound. */
    static final int SLOW = 12;
    static final List<String> ITEM_BOXES = new ArrayList<>();

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Wolf Whistle", QUEST_KEY, new WorldTile(2930, 3449, 0), k -> {
            Native950QWolfWhistle quest = (Native950QWolfWhistle) Native950QuestRegistry.implementation(QUEST_KEY);
            k.check(quest != null, "Wolf Whistle is registered from Native950QuestModuleTable");
            k.check(!Native950Achievements.complete(k.p(),141), "Wolf Whistle achievement is incomplete before the walkthrough");

            // ---- B: the troll cave rows placed once; the standing Taverley NPCs used, never duplicated -------------------
            WorldTile[] caveTiles = new WorldTile[CAVE_TROLLS.length];
            for (int i = 0; i < caveTiles.length; i++) caveTiles[i] = new WorldTile(CAVE_TROLLS[i][1], CAVE_TROLLS[i][2], 0);
            k.populate(region -> Native950QuestSpawns.ensure(quest, region), CAVE_TROLLS.length, caveTiles);
            k.liveWorld(PIKKUPSTIX_TILE, SCALECTRIX_TILE, PET_SHOP_TILE, BOWLOFTRIX_TILE, BODY_TILE);
            k.expectPlacedOnce(PIKKUPSTIX, PIKKUPSTIX_TILE).expectPlacedOnce(SCALECTRIX, SCALECTRIX_TILE)
                    .expectPlacedOnce(PET_SHOP_OWNER, PET_SHOP_TILE).expectPlacedOnce(BOWLOFTRIX, BOWLOFTRIX_TILE);
            NPC pikk = k.npc(PIKKUPSTIX, PIKKUPSTIX_TILE), scal = k.npc(SCALECTRIX, SCALECTRIX_TILE), pso = k.npc(PET_SHOP_OWNER, PET_SHOP_TILE),
                    bowl = k.npc(BOWLOFTRIX, BOWLOFTRIX_TILE);
            WorldObject well = k.object(WELL, 2879, 3430, 0), body = k.object(BODY, 2857, 3479, 0), drawers = k.object(DRAWERS, 2928, 3451, 1),
                    obelisk = k.object(OBELISK, 2932, 3447, 0), rope = k.object(ROPE, 1438, 4439, 0), shelves = k.object(67497, 2926, 3447, 1),
                    stairsUp = k.object(66637, 2928, 3445, 0), stairsDown = k.object(66638, 2928, 3445, 1);
            int qp = k.questPoints();
            // Pikkupstix's quest topic: "...quest." at 5 and while gathering, "...quest..." when returning with the items and from 20 on
            String asked = "I need to ask you something about the quest.", topic = "I need to ask you something about the quest...";
            int logs = Native950QuestAcceptanceKit.FILLER;

            // ---- C: nothing before the start -------------------------------------------------------------------------------
            k.at(2922, 3447, 0).expectVisible(bowl, false);                       // multi-NPC 15056: Bowloftrix only at 35
            k.mark().talk(scal).expectLine("Oh dear... oh dear...").expectStage(0).expectNoReward();
            k.object(well, "Examine").expectMessage("Looks like this well has been dry for a while, what with all the dusty footprints around the edge.");
            k.object(well, "Enter").expectMessage("I'm sure there is nothing down there. It's just an old, dry well that is making funny echoes.").expectStage(0).expectNoDialogue();
            k.at(2858, 3478, 0).expectForm(body, -1);                                // varbit 12335 unset: the client draws nothing
            k.objectAs(body, 1, BODY_DRAWN).expectRejected().expectStage(0).expectItem(AMULET, 0); // Stikklebrix's body is not drawn before the quest
            k.object(drawers, "Search").expectTranscript("Despite searching, you cannot find anything.").dialogue().expectItem(EMBROIDERED_POUCH, 0);
            petShopOrdinary(k, pso, 0, 0);                                           // the pet shop owner is the quest's only at stage 15 without the meat

            // ---- D: Not Right Now, the requirement gate, a walked-away answer, Accept -----------------------------------------
            k.at(2930, 3449, 0).open(pikk).expectMenu("Do you have a quest for me?", Native950QuestHooks.ORDINARY_TOPIC);
            k.dialogue("Do you have a quest for me?", "Not Right Now").expectTranscript("me: Hello there, I'm", "npc: They were over by the old dry well in west Taverley",
                    "me: Well, I think I have more important things to do", "npc: I don't know either. This is a totally unsuitable habitat for them.").expectStage(0);
            Native950QuestCatalog.Quest def = Native950QuestCatalog.get(QUEST_KEY); def.skills.add(new int[]{Skills.SUMMONING, 99});
            try { k.talk(pikk, "Do you have a quest for me?", "Accept Quest").expectRequirementRefusal().expectStage(0); } finally { def.skills.clear(); }
            k.talk(pikk, "Do you have a quest for me?").expectMenu("Accept Quest", "Not Right Now").walkAway().rawChoose(1).expectRejected().expectStage(0);
            k.expectFails("stage 5 before Accept", () -> k.expectStage(STARTED));
            k.talk(pikk, "Do you have a quest for me?", "Accept Quest").expectStage(STARTED).expectStatus(1).expectTranscript("me: All right, I am sure they will be fine.", "npc: Oh, I do hope so!");
            k.replay().expectRejected().expectStage(STARTED);
            k.relog();

            // ---- stage 5: where to go; the body now on the mountain; the well, Scalectrix and the first troll scene ------------
            k.talk(pikk, asked).expectTranscript("npc: Hello there. How's the search going?", "That's where I sent Bowloftrix and Scaletrix.").expectStage(STARTED);
            k.at(2858, 3478, 0).expectForm(body, BODY_DRAWN);                        // wiki: the body appears while the quest is in progress
            k.object(body, "Search").expectTranscript("You rifle the pockets of the dead druid and find nothing.").dialogue().expectItem(AMULET, 0).expectStage(STARTED, 0);
            petShopOrdinary(k, pso, STARTED, 0);                                     // not before Pikkupstix asks for the meat
            k.object(well, "Enter").expectTranscript("npc: Wait! Stop! Don't go near there!");
            k.dialogue().expectMenu("Look, I'll just go and take a look myself.", "All right, wait here. I'll be right back.");
            k.choose("Look, I'll just go and take a look myself.").expectStage(MET_SCALECTRIX);
            k.cont().cont();                                                         // "Look, I'll just go...", "Be careful!", into the well
            k.check(Native950QuestScene.active(k.p()), "the troll scene holds the player (no walking, no world clicks)");
            int read = slowly(k, 40);
            k.check(read > Native950QuestScene.MAX_TICKS, "the troll scene was read for longer than the scene bound: " + read + " ticks");
            k.expectTranscript("You descend into the dry well", "npc: Hur hur hur, more food come to us!", "npc: Or what? Wolf Bones tink",
                    "me: Bowoloftrix! Don't worry", "npc: Please hurry!", "You run back to the rope").expectNoLine("spirit wolf!").expectNoDialogue();
            k.check(!Native950QuestScene.active(k.p()), "the scene ends with the conversation");
            k.expectFails("stage 15 before telling Pikkupstix", () -> k.expectStage(GATHERING));
            // Scalectrix talked to directly at stage 5 (the wiki walkthrough's way), answered "All right, wait here" (rewound to 5 by staging)
            k.stage(STARTED, 0);
            k.talk(scal).expectTranscript("me: Hey, are you Scalectrix; the assistant to Pikkupstix?", "can you let Pikkupstix know what has happened?")
                    .expectNoLine("Wait! Stop!").expectMenu("Look, I'll just go and take a look myself.", "All right, wait here. I'll be right back.");
            k.dialogue("All right, wait here. I'll be right back.").expectTranscript("me: All right. Wait here, I'll be right back.").expectNoDialogue().expectStage(MET_SCALECTRIX, 0);
            k.check(!Native950QuestScene.active(k.p()), "waiting at the well plays no scene");
            k.relog();

            // ---- stage 10: Scalectrix waits; the well again with a real spirit wolf; the plan -------------------------------
            k.talk(scal).expectTranscript("npc: So what's the plan?", "me: Hey, you can't rush heroism. I'll be right back.").expectStage(MET_SCALECTRIX);
            k.give(logs, 1).use(logs, scal).tick(2).expectLine("Uh..could you not wave that thing at me, please? It is a little distracting.").dialogue().expectItem(logs, 1);
            k.use(logs, well).tick(1).expectMessage("Nothing interesting happens.").expectNoDialogue().expectItem(logs, 1).expectStage(MET_SCALECTRIX).take(logs);
            k.level(Skills.SUMMONING, 1).give(SPIRIT_WOLF_POUCH, 1).item(SPIRIT_WOLF_POUCH, "Summon").expectItem(SPIRIT_WOLF_POUCH, 0);
            k.check(Native950QWolfWhistle.spiritWolf(k.p()), "a spirit wolf follows the player");
            k.object(well, "Enter");
            drive(k);
            k.expectTranscript("me: Ok, let's try this again!", "me: You know, I remember there being fewer of you", "me: That does it...feel the might of my spirit wolf!",
                    "npc: Lookit! There's a little puppy!", "me: Uh...that's a bit unexpected.").expectStage(MET_SCALECTRIX);
            dismiss(k);                                                              // the wolf put away through its own Interact menu
            k.open(pikk).expectMenu("Bowloftrix has been kidnapped by trolls!", Native950QuestHooks.ORDINARY_TOPIC);
            k.dialogue("Bowloftrix has been kidnapped by trolls!").expectTranscript("npc: Oh no, this is terrible!", "summon...a giant wolpertinger!",
                    "npc: And, of course, I have the last two items here").expectMenu("Ask about the wolf bone amulet.", "Ask about the white hare meat.",
                    "Ask about the embroidered pouch.", "Ask for the rare summoning items.", "I think I had better go.");
            k.expectStage(GATHERING, 0).expectVarbit(BODY_VARBIT, 1);
            k.dialogue("Ask about the embroidered pouch.", "I need to ask about the items that you need.", "Ask about the white hare meat.", "I think I had better go.")
                    .expectTranscript("There's a good chap.", "npc: The pet shop is on the bottom floor", "npc: Well, best of luck in your hunt.").expectNoDialogue();
            k.relog();

            // ---- stage 15: the rare summoning items (no room, then handed over; lost, no room, then handed back) ------------------
            k.open(pikk).expectMenu(asked, Native950QuestHooks.ORDINARY_TOPIC);      // nothing to return yet: the "...quest." label
            k.dialogue(asked).expectMenu("Ask about the wolf bone amulet.", "Ask about the white hare meat.", "Ask about the embroidered pouch.",
                    "Ask for the rare summoning items.", "I think I had better go.");
            k.walkAway().rawChoose(4).expectRejected().expectItem(RARE_ITEMS, 0).expectStage(GATHERING, 0).expectNoDialogue(); // an answer after walking off
            k.fill(0).mark().open(pikk);
            drive(k, asked, "Ask for the rare summoning items.", "I think I had better go.");
            k.expectTranscript("me: Actually, I'll have to come back for it.", "npc: Not that I don't trust you").expectItem(RARE_ITEMS, 0).expectStage(GATHERING, 0).expectNoReward();
            k.unfill().open(pikk);
            drive(k, asked, "Ask for the rare summoning items.", "I think I had better go.");
            expectItemBox(k, "Pikkupstix carefully hands you the grey charm and blessed spirit shard.");
            k.expectItem(RARE_ITEMS, 1).expectStage(GATHERING, RARE_GIVEN).expectTranscript("me: Well, you know, I'm pretty skilled at holding things.");
            k.open(pikk).dialogue(asked).expectMenu("Ask about the wolf bone amulet.", "Ask about the white hare meat.", "Ask about the embroidered pouch.", "I think I had better go.");
            k.dialogue("I think I had better go.");
            destroy(k, RARE_ITEMS);                                                  // lost through the real Destroy
            k.fill(0).open(pikk);
            drive(k, asked, "Ask for the rare summoning items.", "I think I had better go.");
            k.expectTranscript("npc: Yes...", "me: Theoretically, HOW rare and HOW unique were they?", "npc: So, imagine my surprise", "me: Ahaha...funny story...",
                    "npc: If the situation were not so dire I'd be tempted to keep them.", "npc: Well, best of luck in your hunt.").expectItem(RARE_ITEMS, 0).expectStage(GATHERING, RARE_GIVEN);
            k.unfill().open(pikk);
            drive(k, asked, "Ask for the rare summoning items.", "I think I had better go.");
            expectItemBox(k, "Pikkupstix carefully hands you the rare summoning items.");
            k.expectTranscript("npc: Save it. Take them back, and try not to drop them this time.").expectItem(RARE_ITEMS, 1).expectStage(GATHERING, RARE_GIVEN);
            destroy(k, RARE_ITEMS);                                                  // lost again: the return with the other three asks for them (below)

            // ---- the embroidered pouch: up the real stairs, the clutter, the drawers; lost and found again ----------------------
            k.object(stairsUp, "Climb").expectMenu("Climb up", "Climb down", "Cancel").choose("Climb up").tick(3);
            k.check(k.p().getPlane() == 1, "the stairs took the player upstairs, at " + k.p());
            k.object(shelves, "Search").expectTranscript("Despite searching, you cannot find anything.").dialogue();
            k.fill(0).object(drawers, "Search").expectTranscript("You have found the pouch, but you don't have room to take it.").dialogue().expectItem(EMBROIDERED_POUCH, 0);
            k.unfill().object(drawers, "Search");
            drive(k);
            expectItemBox(k, "You have found the embroidered pouch under some socks in this drawer.");
            k.expectItem(EMBROIDERED_POUCH, 1).expectStage(GATHERING, RARE_GIVEN | POUCH_FOUND);
            k.check(quest.journal(k.p()).contains("<str>an embroidered pouch, lost somewhere upstairs in his house</str>")
                    && quest.journal(k.p()).contains("some white hare meat from the pet shop south of his house"), "the journal strikes out what is held: " + quest.journal(k.p()));
            k.object(drawers, "Search").expectTranscript("You rifle through the drawers and find nothing.").dialogue().expectItem(EMBROIDERED_POUCH, 1);
            destroy(k, EMBROIDERED_POUCH);
            k.object(drawers, "Search");
            drive(k);
            expectItemBox(k, "You have found the embroidered pouch under some socks in this drawer.");
            k.expectItem(EMBROIDERED_POUCH, 1).expectStage(GATHERING, RARE_GIVEN | POUCH_FOUND);
            k.object(stairsDown, "Climb").expectMenu("Climb up", "Climb down", "Cancel").choose("Climb down").tick(3);
            k.check(k.p().getPlane() == 0, "the stairs took the player back down, at " + k.p());

            // ---- the white hare meat (then lost and replaced by the pet shop owner) ------------------------------------------------
            k.open(pso).expectMenu("Ask about white hare meat.", "Ask about something else.");
            drive(k, "Ask about white hare meat.");
            expectItemBox(k, "The pet shop owner gives you a portion of white hare meat.");
            k.expectTranscript("me: Hello there, do you sell white hare meat?", "npc: I get it imported from a very reputable trapper in Morytania called Rufus.",
                    "npc: Well if it is an emergency I suppose I can let you have some.").expectItem(HARE_MEAT, 1).expectStage(GATHERING, RARE_GIVEN | POUCH_FOUND | MEAT_GIVEN);
            destroy(k, HARE_MEAT);
            k.fill(0).open(pso);
            drive(k, "Ask about white hare meat.");
            k.expectTranscript("npc: Well I do, but what about the portion I gave you earlier?", "me: I may have accidentally lost it.", "It is looking very full.").expectItem(HARE_MEAT, 0);
            k.unfill().open(pso);
            drive(k, "Ask about white hare meat.");
            k.expectTranscript("npc: I do hope this emergency is cleared up soon.").expectItem(HARE_MEAT, 1);
            k.use(HARE_MEAT, pso).tick(2).expectMessage("Nothing interesting happens.").expectNoDialogue().expectItem(HARE_MEAT, 1); // pitfall 8
            petShopOrdinary(k, pso, GATHERING, RARE_GIVEN | POUCH_FOUND | MEAT_GIVEN); // the meat held: no quest menu at stage 15 either
            k.relog();

            // ---- the ancient wolf bone amulet on Stikklebrix's body (multiloc 67488 -> 28586 for this player only); lost, found again --
            k.at(2858, 3478, 0).expectForm(body, BODY_DRAWN);
            Native950QuestTestFixture stranger = k.viewer("wwstranger", 2859, 3480, 0);
            k.check(!quest.bodyShown(stranger.player) && Native950QuestProgress.stage(stranger.player, QUEST_KEY) == 0, "a stage-0 player beside the body is not shown it");
            k.fill(0).object(body, "Search").expectTranscript("You have found the amulet, but you don't have room to take it.").dialogue().expectItem(AMULET, 0);
            k.unfill().object(body, "Search");
            drive(k);
            expectItemBox(k, "You take the amulet from the sad remains of Stikklebrix.");
            k.expectItem(AMULET, 1).expectStage(GATHERING, GATHER_MASK);
            k.object(body, "Search").expectTranscript("You rifle the pockets of the dead druid and find nothing.").dialogue().expectItem(AMULET, 1);
            destroy(k, AMULET);
            k.object(body, "Search");
            drive(k);
            expectItemBox(k, "You take the amulet from the sad remains of Stikklebrix.");
            k.expectItem(AMULET, 1).expectStage(GATHERING, GATHER_MASK);
            k.object(body, "Examine").expectMessage("He was just two weeks from retirement...");
            k.use(AMULET, body).expectMessage("Nothing interesting happens.").expectNoDialogue().expectItem(AMULET, 1);
            k.use(AMULET, HARE_MEAT).expectMessage("Nothing interesting happens.").expectItem(AMULET, 1).expectItem(HARE_MEAT, 1);
            k.at(2882, 3431, 0).talk(scal).expectTranscript("me: Pikkupstix wants me to summon a giant wolpertinger", "Guthix speed your progress, hero!");
            // the obelisk before the enchantment: the ordinary Summoning obelisk answers, the quest makes nothing
            k.at(2930, 3449, 0).object(obelisk, "Infuse-pouch").expectMessage("You do not have materials for that action.").expectNoLine("giant wolpertinger pouch")
                    .expectItem(WOLPERTINGER_POUCH, 0).expectStage(GATHERING, GATHER_MASK);
            k.dialogue().closeModal();
            k.use(HARE_MEAT, obelisk).expectMessage("Nothing interesting happens.").expectItem(HARE_MEAT, 1).expectItem(WOLPERTINGER_POUCH, 0).expectStage(GATHERING, GATHER_MASK);
            k.use(EMBROIDERED_POUCH, pikk).tick(2).expectMessage("Nothing interesting happens.").expectNoDialogue().expectItem(EMBROIDERED_POUCH, 1);
            k.expectItem(AMULET, 1).expectItem(HARE_MEAT, 1).expectItem(EMBROIDERED_POUCH, 1).expectItem(RARE_ITEMS, 0);
            k.relog();

            // ---- back to Pikkupstix with three items: the rare items handed over (no room first), the enchantment (stage 20) ------
            k.expectFails("stage 20 before Pikkupstix has seen the items", () -> k.expectStage(ENCHANTED));
            k.at(2930, 3449, 0).fill(0).mark().open(pikk).expectMenu(topic, Native950QuestHooks.ORDINARY_TOPIC); // returning: the "...quest..." label
            drive(k, topic, "I think I had better go.");
            k.expectTranscript("npc: How does the hunt?", "me: I have all the items you asked me to get. Can I have the rare summoning items now?",
                    "me: Actually, I'll have to come back for it.", "npc: Well, best of luck in your hunt.").expectItem(RARE_ITEMS, 0).expectStage(GATHERING, GATHER_MASK).expectNoReward();
            k.unfill().open(pikk).expectMenu(topic, Native950QuestHooks.ORDINARY_TOPIC);
            drive(k, topic);
            expectItemBox(k, "Pikkupstix carefully hands you the grey charm and blessed spirit shard.");
            k.expectTranscript("Can I have the rare summoning items now?", "me: Well, you know, I'm pretty skilled at holding things.", "npc: I see what I have heard about you is more than true!",
                    "Pikkupstix casts a spell on you.", "npc: Well, you should come over here and let me inspect your work.").expectStage(ENCHANTED, 0).expectVarbit(BODY_VARBIT, 1);
            for (int id : MATERIALS) k.expectItem(id, 1);
            // the other return, with all four carried (rewound to 15 by staging)
            k.stage(GATHERING, GATHER_MASK).open(pikk).expectMenu(topic, Native950QuestHooks.ORDINARY_TOPIC);
            k.dialogue(topic).expectTranscript("npc: How does the hunt?", "me: I have the items all here!", "Pikkupstix casts a spell on you.").expectNoLine("Can I have the rare")
                    .expectStage(ENCHANTED, 0);
            for (int id : MATERIALS) k.expectItem(id, 1);
            k.relog();

            // ---- stage 20: one material lost (the real Destroy): Infuse-pouch reaches the ordinary obelisk, the quest makes nothing -----
            destroy(k, HARE_MEAT);
            ordinaryObelisk(k, obelisk, HARE_MEAT);
            // ---- every enchanted item lost (the real Destroy) comes back from Pikkupstix (no room first) -------------------------------
            for (int id : MATERIALS) if (id != HARE_MEAT) destroy(k, id);
            k.fill(0).open(pikk);
            drive(k, topic, "Discuss the quest");
            k.expectTranscript("me: I lost the amulet.", "npc: You don't have space for it in your backpack.", "me: I put the meat down for a second", "npc: Well it's a good job that I enchanted it.",
                    "npc: You don't have space for it in your backpack.", "me: Oh hey...you remember that pouch I found?", "npc: Yes, I know about it. I have it right here.",
                    "npc: What are you going to do, wear it like a hat?", "me: That enchantment that you cast", "me: Well, I'd best go and bank some items", "me: What do I need to do again?");
            for (int id : MATERIALS) k.expectItem(id, 0);
            k.unfill().open(pikk);
            drive(k, topic, "Discuss the quest");
            k.expectTranscript("npc: I don't know what you were thinking, but try and keep a hold of this one!", "npc: Keep better track of it this time.",
                    "npc: You mean the one my spirit helpers returned to me because you un-found it?", "me: Yeah, that one...",
                    "me: Uh, well I'd best be going now that I got these back...", "npc: I think that about covers it.").expectStage(ENCHANTED, 0);
            for (int id : MATERIALS) k.expectItem(id, 1);
            // one material in the bank (staged: the fixture drives no bank interface): the ordinary obelisk again, and Pikkupstix
            // returns nothing that is owned somewhere
            k.take(HARE_MEAT).bank(HARE_MEAT, 1);
            ordinaryObelisk(k, obelisk, HARE_MEAT);
            k.open(pikk);
            drive(k, topic, "Discuss the quest");
            k.expectTranscript("me: What do I need to do again?", "npc: I think that about covers it.").expectNoLine("I put the meat down").expectNoLine("Keep better track of it")
                    .expectItem(HARE_MEAT, 0).expectBanked(HARE_MEAT, 1).expectStage(ENCHANTED, 0);
            unbank(k, HARE_MEAT);
            // a non-quest item (a gold charm) on the obelisk, the pet shop owner and Pikkupstix stays with its ordinary owner
            k.give(GOLD_CHARM, 1);
            ordinaryUse(k, GOLD_CHARM, obelisk);
            ordinaryUse(k, GOLD_CHARM, pso);
            ordinaryUse(k, GOLD_CHARM, pikk);
            k.take(GOLD_CHARM).expectStage(ENCHANTED, 0);
            for (int id : MATERIALS) k.expectItem(id, 1);
            k.at(2930, 3449, 0);

            // ---- the obelisk: a veto keeps everything; then the giant wolpertinger pouch with the infusion sequence (stage 25) ----------
            List<Integer> sequences = new ArrayList<>();
            WorldTask spy = animationSpy(k, sequences);
            try {
                k.vetoDeletes(() -> k.object(obelisk, "Infuse-pouch"));
                k.expectStage(ENCHANTED, 0).expectItem(WOLPERTINGER_POUCH, 0);
                for (int id : MATERIALS) k.expectItem(id, 1);
                k.check(!sequences.contains(INFUSE_ANIMATION), "a vetoed infusion plays no infusion sequence, got " + sequences);
                k.object(obelisk, "Infuse-pouch");
                k.check(sequences.contains(INFUSE_ANIMATION), "the infusion played sequence 725, the ordinary obelisk infusion's, got " + sequences);
            } finally { spy.stop(); }
            drive(k);
            expectItemBox(k, "You craft the giant wolpertinger pouch. It thrums with barely contained power.");
            k.expectTranscript("me: I should check with Pikkupstix that this is how it is supposed to look.").expectStage(POUCH_MADE, 0).expectItem(WOLPERTINGER_POUCH, 1);
            for (int id : MATERIALS) k.expectItem(id, 0);
            k.object(obelisk, "Infuse-pouch").expectMessage("You do not have materials for that action.").expectNoLine("giant wolpertinger pouch")
                    .expectItem(WOLPERTINGER_POUCH, 1).dialogue();                   // the ordinary obelisk again
            k.closeModal();
            k.use(WOLPERTINGER_POUCH, obelisk).expectMessage("Nothing interesting happens.").expectItem(WOLPERTINGER_POUCH, 1).expectStage(POUCH_MADE, 0);
            k.relog();

            // ---- stage 25: the pouch lost and returned, then inspected (stage 30) ----------------------------------------------------
            destroy(k, WOLPERTINGER_POUCH);
            k.open(pikk);
            drive(k, topic, "I made the giant wolpertinger pouch!");
            k.expectTranscript("me: Well, between here and the obelisk", "npc: WHAT?", "npc: Now, don't lose this one!").expectItem(WOLPERTINGER_POUCH, 1).expectStage(POUCH_MADE, 0);
            k.open(pikk);
            drive(k, topic, "I made the giant wolpertinger pouch!");
            k.expectTranscript("npc: Phenomenal!", "npc: I think you are ready. Take this to Scalectrix.", "npc: But Scalectrix is strong too.").expectStage(POUCH_APPROVED, 0);
            k.relog();

            // ---- stage 30: where is Scalectrix; the pouch forgotten; the familiar and the pet; the summoning --------------------------
            k.open(pikk);
            drive(k, topic, "Ask where Scalectrix is");
            k.expectTranscript("melty-brain syndrome", "npc: Anyway, is there anything else I can help you with?").expectStage(POUCH_APPROVED);
            destroy(k, WOLPERTINGER_POUCH);
            k.at(2882, 3431, 0).talk(scal).expectTranscript("me: Of course, here it...", "npc: Oh...of course.").expectStage(POUCH_APPROVED);
            k.at(2930, 3449, 0).open(pikk);
            drive(k, topic, "Ask where Scalectrix is");
            k.expectTranscript("me: Mumblemumble...", "npc: And you want me to get it back for you?", "npc: Now, don't lose this one!").expectItem(WOLPERTINGER_POUCH, 1);
            k.level(Skills.SUMMONING, 1).give(SPIRIT_WOLF_POUCH, 1).item(SPIRIT_WOLF_POUCH, "Summon").expectItem(SPIRIT_WOLF_POUCH, 0);
            k.check(Native950QWolfWhistle.follower(k.p()), "a summoned spirit wolf follows the player");
            k.at(2882, 3431, 0).talk(scal).expectTranscript("npc: Wait, wait, we can't do this while you have a follower.", "me: Fair enough. Give me a moment.")
                    .expectStage(POUCH_APPROVED).expectItem(WOLPERTINGER_POUCH, 1);
            dismiss(k);                                                              // Quick guide: dismiss the follower, through its own menu
            // a pet (not a familiar) is a follower too. No native input puts a pet out on this revision (skilling pets are unlocked,
            // never spawned: Native950SkillingPets.inspect), so the legacy Player.pet slot is staged with a bare instance.
            k.p().setPet(bare(Pet.class));
            try {
                k.check(Native950QWolfWhistle.follower(k.p()), "a pet counts as a follower");
                k.at(2882, 3431, 0).talk(scal).expectTranscript("npc: Wait, wait, we can't do this while you have a follower.").expectStage(POUCH_APPROVED).expectItem(WOLPERTINGER_POUCH, 1);
            } finally { k.p().setPet(null); }
            k.check(!Native950QWolfWhistle.follower(k.p()), "no follower now");
            k.level(Skills.SUMMONING, 5);
            k.open(scal);
            for (int i = 0; i < 4; i++) k.cont();                                    // her greeting and the pouch shown, into the well
            k.check(Native950QuestScene.active(k.p()), "the summoning scene holds the player");
            read = slowly(k, 14);                                                    // 6 pages to the summoning, 8 after: past the scene bound
            k.check(read > Native950QuestScene.MAX_TICKS, "the summoning scene was read for longer than the scene bound: " + read + " ticks");
            k.expectStage(TROLLS_ROUTED, 0).expectItem(WOLPERTINGER_POUCH, 0).expectTranscript("You and Scalectrix descend into the dry well",
                    "npc: Yes! Feel the true power of the Druids!", "The giant wolpertinger is summoned.");
            k.check(Native950QuestScene.active(k.p()), "the summoning scene still holds the player");
            k.check(k.p().getSkills().getLevel(Skills.SUMMONING) == 0, "the summoning drained the player's Summoning points, got " + k.p().getSkills().getLevel(Skills.SUMMONING));
            k.relog();                                                               // interrupted at stage 32: nothing is lost
            k.check(!Native950QuestScene.active(k.p()), "a relog ends the scene");
            k.expectStage(TROLLS_ROUTED, 0).expectVarbit(BODY_VARBIT, 1);
            k.expectFails("complete before Bowloftrix is freed", () -> k.expectStage(COMPLETE));
            k.check(!Native950Achievements.complete(k.p(),141), "The interrupted rescue does not award Wolf Whistle");

            // ---- stage 32 -> 35: the rescue resumed through the well (read slowly); completion, the lamp -----------------------------
            k.mark().object(well, "Enter");
            k.check(Native950QuestScene.active(k.p()), "the resumed rescue is a scene");
            read = slowly(k, 20);
            k.check(read > Native950QuestScene.MAX_TICKS, "the rescue was read for longer than the scene bound: " + read + " ticks");
            k.expectTranscript("npc: Thank you both! I was a gonner until you showed up!", "npc: Well he is the one you should really be thanking.",
                    "Bowloftrix runs away.", "npc: Maybe he was in such pain he wanted to get there quickly.");
            k.expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectItem(LAMP, 1).expectVarbit(BODY_VARBIT, 0);
            k.expectCompleted(qp, REWARD_LINES);
            k.check(Native950Achievements.complete(k.p(),141)&&k.p().getVarsManager().getBitValue(12349)==0,
                    "Actual quest completion awards141 through canonical definition324 without the old quest variable");
            k.check(!Native950QuestScene.active(k.p()), "the scene ended before the completion screen");
            k.item(LAMP, "Rub").expectItem(LAMP, 0).expectXp(Skills.SUMMONING, LAMP_XP);
            k.relog().expectVar(1297, qp + Native950QuestCatalog.get(QUEST_KEY).points).expectStage(COMPLETE, Native950QuestRewards.DELIVERED);
            k.check(Native950Achievements.complete(k.p(),141), "Wolf Whistle achievement survives the actual character relog");
            k.at(2858, 3478, 0).expectForm(body, -1);                                // the quest is over: the body is gone again

            // ---- J: Bowloftrix drawn now; the promised gold charms (full backpack, then collected once) --------------------------------
            k.at(2922, 3447, 0).expectVisible(bowl, true);
            k.expectNpcVisible(stranger, bowl, false);                               // still hidden for a player who has not finished
            k.at(2930, 3449, 0).fill(0).mark().open(pikk);
            drive(k, topic);
            k.expectTranscript("npc: Well done! I heard the news!", "npc: Strange...that's what most people say when I ask them that.")
                    .expectMessage("You need 1 free backpack space to collect your reward.").expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectNoReward();
            k.relog().unfill().open(pikk);
            drive(k, topic);
            k.expectTranscript("npc: Here are the gold charms I promised you.", "me: Thanks!").expectItem(GOLD_CHARM, 275)
                    .expectStage(COMPLETE, CHARMS_GIVEN | Native950QuestRewards.DELIVERED);
            k.mark().talk(pikk).expectLine("Welcome to my humble abode");            // no quest claim left: his own transcript
            k.check(k.menu().contains(topic), "his transcript offers its own post-quest topic: " + k.menu());
            k.dialogue(topic).expectLine("Well done! I heard the news!").expectNoLine("gold charms I promised").expectNoReward();
            k.walkAway().expectNoDialogue().expectStage(COMPLETE, CHARMS_GIVEN | Native950QuestRewards.DELIVERED);
            k.mark().at(2882, 3431, 0).talk(scal).expectLine("It looks like those troll leaders have fled back to the mountain.").expectNoReward();

            // ---- the troll cave (reward: access, mountain trolls) --------------------------------------------------------------------------
            k.object(well, "Enter").tick(2);
            k.check(k.p().getX() == CAVE_ARRIVAL.getX() && k.p().getY() == CAVE_ARRIVAL.getY(), "the well leads into the troll cave, at " + k.p());
            NPC troll = k.npc(15079, 1435, 4449, 0);
            k.giveSkills(Skills.ATTACK, 99, Skills.STRENGTH, 99);                    // the fight is not the point, the cave is
            k.kill(troll);
            k.object(rope, "Climb").tick(2);
            k.check(k.p().getX() == WELL_EXIT.getX() && k.p().getY() == WELL_EXIT.getY(), "the rope leads back up beside the well, at " + k.p());

            // ---- H: a vetoed completion is owed, survives a relog and is claimed once from Pikkupstix (the rescue resumed via Scalectrix) --
            k.stage(TROLLS_ROUTED, 0);                                               // rewind (staging) to the rescue step
            k.at(2882, 3431, 0).mark();
            k.vetoAdds(() -> k.talk(scal));
            k.expectStage(COMPLETE, 0).expectItem(LAMP, 0).expectMessage("You do not have enough room for your reward");
            k.expectTranscript("npc: Thank you both! I was a gonner until you showed up!", "npc: Maybe he was in such pain he wanted to get there quickly.");
            k.expectCompleted(qp, REWARD_LINES + "<br>Make room in your backpack, then collect your reward from Pikkupstix in Taverley.");
            k.relog().expectStage(COMPLETE, 0).at(2930, 3449, 0).mark().open(pikk);
            drive(k, topic);
            k.expectItem(LAMP, 1).expectItem(GOLD_CHARM, 275 * 2).expectStage(COMPLETE, CHARMS_GIVEN | Native950QuestRewards.DELIVERED);
            k.mark().talk(pikk).expectNoReward();                                    // paid exactly once

            // ---- K: malformed rows ------------------------------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{36, 0}, new int[]{7, 0}, new int[]{GATHERING, 16}, new int[]{ENCHANTED, 1}, new int[]{COMPLETE, 1}, new int[]{TROLLS_ROUTED, 8});
            k.summary("pre-quest well/body/drawers, Not Right Now, requirement gate, walked-away and replayed answers, Accept, the body drawn from stage 5 "
                    + "(empty before the plan), Scalectrix via the well (first troll scene read past the scene bound) and directly (wait here), the well again with "
                    + "a real spirit wolf dismissed through its own menu, the plan, rare items asked/lost/asked again, pouch/meat/amulet each with a full backpack and "
                    + "lost through the real Destroy then recovered from its source, varbit 12335 body multiloc per viewer, quest items on the quest's NPCs, objects and "
                    + "items, the pet shop owner unclaimed at 0, 5 and 15 with the meat held, the ordinary obelisk answering at 15 and 25, the return with three items (rare items handed over, no room first) and with four, the four "
                    + "enchanted items lost and returned, the ordinary obelisk at 20 with one material destroyed and with one banked (Pikkupstix returning nothing "
                    + "owned), a gold charm on the obelisk, the pet shop owner and Pikkupstix answered by their ordinary owners " + ORDINARY_ANSWERS + ", a vetoed then real infusion with sequence 725, pouch lost/returned/inspected, familiar and pet refusals, the "
                    + "summoning read past the scene bound and interrupted by a relog at 32, the rescue resumed through the well, " + qp + " -> " + (qp + 1)
                    + " QP with Quest Complete, the 276 XP lamp, the promised 275 gold charms (full backpack then once), Bowloftrix per viewer, the troll cave in and out "
                    + "with a troll kill, a vetoed completion (resumed via Scalectrix) owed and claimed once, 6 malformed rows");
        });
    }

    /**
     * Continues every page including the chatbox item box (1189, answered with the fixture's encrypted 1189:20 and the
     * decoded action checked), answering menus with {@code choices} in order; stops at a menu when choices run out.
     */
    static void drive(Native950QuestAcceptanceKit k, Object... choices) {
        int used = 0;
        for (int guard = 0; guard < 300 && k.conversing(); guard++) {
            int face = k.f.dialogue();
            if (face == 1189) { itemBox(k); continue; }
            if (face == 1188) { if (used == choices.length) break; k.choose(choices[used++]); continue; }
            if (face == 1184 || face == 1191 || face == 1186) { k.cont(); continue; }
            break;
        }
        k.check(used == choices.length, "all " + choices.length + " choices were offered, used " + used + " (menu " + k.menu() + ")");
    }
    /**
     * A slow reader in a scene: on each of at most {@code pages} pages waits {@link #SLOW} world ticks, requires the scene
     * still to hold the player, then continues. Returns the ticks spent reading.
     */
    static int slowly(Native950QuestAcceptanceKit k, int pages) {
        int total = 0;
        for (int page = 1; page <= pages && k.conversing(); page++) {
            int face = k.f.dialogue();
            if (face != 1184 && face != 1191 && face != 1186 && face != 1189) break;
            k.tick(SLOW); total += SLOW;
            k.check(Native950QuestScene.active(k.p()), "the scene still holds the player on page " + page + " after " + total + " ticks of reading");
            if (face == 1189) itemBox(k); else k.cont();
        }
        return total;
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
    /**
     * The pet shop owner's Talk-to where the quest does not claim him (any stage but 15, or 15 with the meat owned): the
     * quest's menu does not open and nothing changes. His ordinary Talk-to is the router's legacy NPC route, which
     * answers nothing on this revision (his own dialogue is not ported), so the check is on the quest's absence.
     */
    private static void petShopOrdinary(Native950QuestAcceptanceKit k, NPC pso, int stage, int flags) {
        int meat = k.f.amount(HARE_MEAT);
        k.mark().npc(pso, "Talk to");
        k.check(!(k.f.dialogue() == 1188 && k.menu().contains("Ask about white hare meat.")),
                "the pet shop owner's Talk-to at stage " + stage + " (meat held: " + meat + ") does not open the quest's menu, got " + k.menu() + " on " + k.f.dialogue());
        k.expectNoLine("white hare meat").expectItem(HARE_MEAT, meat).expectStage(stage, flags).expectNoReward();
        if (k.conversing()) k.closeModal();
    }
    /**
     * Infuse-pouch at stage 20 while {@code missing} is not in the backpack: the quest does not claim the obelisk, the
     * ordinary Summoning obelisk answers, nothing is made or consumed.
     */
    private static void ordinaryObelisk(Native950QuestAcceptanceKit k, WorldObject obelisk, int missing) {
        k.at(2930, 3449, 0).object(obelisk, "Infuse-pouch").expectMessage("You do not have materials for that action.").expectNoLine("giant wolpertinger pouch")
                .expectItem(WOLPERTINGER_POUCH, 0).expectItem(missing, 0).expectStage(ENCHANTED, 0);
        for (int id : MATERIALS) if (id != missing) k.expectItem(id, 1);
        k.dialogue().closeModal();
    }
    /**
     * A non-quest item used on a shared NPC or the obelisk: the quest's "Nothing interesting happens." must not answer;
     * the ordinary owner does (today the router's own answer), and the item stays.
     */
    private static void ordinaryUse(Native950QuestAcceptanceKit k, int item, Object target) {
        int before = k.f.amount(item);
        if (target instanceof NPC) k.use(item, (NPC) target); else k.use(item, (WorldObject) target);
        k.tick(2);
        List<String> chat = k.chatSinceStep();
        k.expectNoChat(NOTHING).check(!chat.isEmpty() || k.conversing(), "item " + item + " on " + target + " is answered by its ordinary owner, got nothing")
                .expectItem(item, before);
        ORDINARY_ANSWERS.add(chat.isEmpty() ? "(a conversation)" : chat.get(chat.size() - 1));
        if (k.conversing()) k.closeModal();
    }
    static final List<String> ORDINARY_ANSWERS = new ArrayList<>();
    /** Staging: a banked item back into the backpack (the fixture drives no bank interface). */
    private static void unbank(Native950QuestAcceptanceKit k, int id) {
        com.rs.game.player.Bank bank = k.p().getBank();
        int[] slot = bank.getItemSlotCheckIdOnly(id);
        k.check(slot != null, "item " + id + " is in the bank");
        bank.removeItem(slot, 1, false, com.rs.game.player.Bank.DESTROY_ITEM);
        k.expectBanked(id, 0).give(id, 1).expectItem(id, 1);
    }
    /** The active familiar dismissed through its own Interact option: "Dismiss familiar." then "Yes, dismiss it.". */
    private static void dismiss(Native950QuestAcceptanceKit k) {
        NPC familiar = Native950Familiars.activeNpc(k.p());
        k.check(familiar != null, "a familiar is out");
        k.npc(familiar, "Interact").dialogue("Dismiss familiar.", "Yes, dismiss it.").expectMessage("You dismiss your familiar.").expectNoDialogue();
        k.check(!Native950QWolfWhistle.follower(k.p()), "the familiar is gone after its own Dismiss");
    }
    /**
     * Records every sequence the player is given each tick. The fixture resets the player's masks at the end of each tick
     * and sends no PLAYER_INFO, so a world task (processed after the tick's input, before the reset) reads the mask.
     */
    private static WorldTask animationSpy(Native950QuestAcceptanceKit k, List<Integer> into) {
        WorldTask spy = new WorldTask() {
            @Override public void run() { Animation a = k.p().getNextAnimation(); if (a != null && a.getIds() != null && a.getIds().length > 0) into.add(a.getIds()[0]); }
        };
        WorldTasksManager.schedule(spy, 0, 0);
        return spy;
    }
    /** An instance without running its constructor (staging only: the legacy pet constructor spawns and sends 910 frames). */
    @SuppressWarnings("unchecked")
    private static <T> T bare(Class<T> type) {
        try {
            java.lang.reflect.Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            return (T) ((sun.misc.Unsafe) f.get(null)).allocateInstance(type);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
}
