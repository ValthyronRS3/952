package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import com.rs.network.protocol.modern950.Native950Actions;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QShieldOfArrav.*;

/**
 * Shield of Arrav start to finish through {@link Native950QuestAcceptanceKit}: every Quick guide step in order through
 * encrypted client inputs (Reldo's chooser and Accept menu, the bookcase, the book's Read, Baraek's bribe, the hideout
 * ladder, the Phoenix door, Straven, Jonny the beard killed by an unboosted level-1 fighter through the native combat
 * owner, his private intel report, Straven's hand-in, the walk through the sanctum's doors to the chest, the stash
 * ladder, the crossbows, Charlie's 10 coins, Katrine, the Black Arm door, the staircase, the cupboard, the shield halves,
 * King Roald paying for the shield), with a relog after every stage, the transcript's other branches (Charlie's 5 + 5
 * and a backpack + pouch split, his Standard dialogue before and after the quest, Baraek's post-bribe menu), refusals,
 * stale and forged input, a full backpack, controller vetoes (a payment kept whole; the reward owed then claimed), the
 * completion pipeline, post-quest allegiance switching, and malformed rows.
 *
 * <p>Item boxes (interface 1189) are continued with the fixture's own {@code cont()} (1189:20) because the kit's
 * {@code cont()} and {@code dialogue()} do not answer them (see the report's Friction section); each item box text
 * (1189:3) is recorded in {@link #BOXES}.
 */
public final class Native950QShieldOfArravAcceptance {
    private static final List<String> BOXES = new ArrayList<>();
    private static final int HIDEOUT_LADDER_DOWN = 24363, HIDEOUT_LADDER_UP = 2405, STASH_LADDER_DOWN = 24362, STAIRCASE_UP = 24356, SANCTUM_DOOR = 24381;
    /** 900-tick kill rounds the level-1 fighter needed, and the kills (reported in the PASS line). */
    private static int killRounds, kills;

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Shield of Arrav", KEY, new WorldTile(3210, 3494, 0), k -> {
            Native950QShieldOfArrav quest = (Native950QShieldOfArrav) Native950QuestRegistry.implementation(KEY);
            // ---- A: pins ran in main(); B: every NPC already stands in the live world, none is authored -----------------------------
            k.check(quest.spawns().isEmpty(), "the module authors no NPC: all eight stand in the live world");
            WorldTile[] tiles = {RELDO_TILE, BARAEK_TILE, STRAVEN_TILE, JONNY_TILE, CHARLIE_TILE, KATRINE_TILE, WEAPONSMASTER_TILE, KING_ROALD_TILE};
            int[] ids = {RELDO, BARAEK, STRAVEN, JONNY, CHARLIE_NPC, KATRINE, WEAPONSMASTER, KING_ROALD};
            k.liveWorld(tiles);
            for (int i = 0; i < ids.length; i++) k.expectPlacedOnce(ids[i], tiles[i]);
            k.liveWorld(tiles);
            for (int i = 0; i < ids.length; i++) k.expectPlacedOnce(ids[i], tiles[i]);
            NPC reldo = k.npc(RELDO, RELDO_TILE), baraek = k.npc(BARAEK, BARAEK_TILE), straven = k.npc(STRAVEN, STRAVEN_TILE), jonny = k.npc(JONNY, JONNY_TILE),
                    charlie = k.npc(CHARLIE_NPC, CHARLIE_TILE), katrine = k.npc(KATRINE, KATRINE_TILE), weaponsmaster = k.npc(WEAPONSMASTER, WEAPONSMASTER_TILE),
                    roald = k.npc(KING_ROALD, KING_ROALD_TILE);
            WorldObject bookcase = k.object(BOOKCASE, 3212, 3493, 0), chest = k.object(CHEST, 3235, 9761, 0), cupboard = k.object(CUPBOARD, 3189, 3385, 1),
                    phoenixDoor = k.object(PHOENIX_DOOR, 3247, 9779, 0), blackArmDoor = k.object(BLACK_ARM_DOOR, 3185, 3388, 0), stashLadder = k.object(STASH_LADDER, 3252, 3384, 0),
                    ladderDown = k.object(HIDEOUT_LADDER_DOWN, 3244, 3383, 0), ladderUp = k.object(HIDEOUT_LADDER_UP, 3244, 9783, 0),
                    stashDown = k.object(STASH_LADDER_DOWN, 3252, 3384, 1), staircase = k.object(STAIRCASE_UP, 3188, 3389, 0);
            // the three ordinary doors between the Phoenix door and the chest (map survey by the round-1 verifier; ObjectNavigation swings them)
            WorldObject[] sanctumDoors = {k.object(SANCTUM_DOOR, 3249, 9774, 0), k.object(SANCTUM_DOOR, 3250, 9770, 0), k.object(SANCTUM_DOOR, 3238, 9767, 0)};
            k.check(Native950World.getInstance().nativeCombat().supports(jonny), "the standing Jonny the beard can be fought (the module's wiki combat row; the data row has attack 0)");
            k.check(!routes(PHOENIX_OUT, PHOENIX_IN) && routes(PHOENIX_IN, new WorldTile(3247, 9775, 0)), "the Phoenix door's wall is what separates Straven's side from the sanctum");
            k.check(!routes(BLACK_ARM_OUT, BLACK_ARM_IN) && routes(BLACK_ARM_IN, new WorldTile(3187, 3390, 0)), "the Black Arm door's wall is what separates Katrine's room from the staircase");
            k.p().setMoneyPouchValue(0);
            int qp = k.questPoints();

            // ---- C: nothing before the start -------------------------------------------------------------------------------------
            k.mark().open(straven); through(k);
            k.expectTranscript("me: What's through that door?", "Only authorised personnel of the VTAM Corporation");
            k.check(!k.menu().contains("I know who you are!"), "no 'I know who you are!' before Baraek: " + k.menu());
            k.choose("Farewell."); through(k); k.expectNoDialogue().expectStage(0);
            k.object(bookcase, "Search"); through(k); k.expectLine("A large collection of books.").expectItem(BOOK, 0).expectStage(0);
            k.npc(jonny, "Talk to").expectMessage("Jonny the beard is not interested in talking.").expectNoDialogue();
            // Charlie's Standard dialogue before the quest: "(Only before Shield of Arrav) Sorry, I haven't got any money." as a plain row
            k.open(charlie); through(k); k.expectMenu("Who are you?", "What's in it for me?", "Sorry, I haven't got any money.", "Get a job!");
            through(k, "Sorry, I haven't got any money.", "What's in it for me?", "Get a job!");
            k.expectTranscript("npc: Spare some change, guv?", "npc: Thanks anyway.", "Whatever happened to charity?", "npc: You startin'? I hope your nose falls off!")
                    .expectNoDialogue().expectStage(0);
            k.expectNoReward();

            // ---- D: Reldo's chooser, Not Right Now, the requirement gate, a walked-away answer, Accept -----------------------------------
            k.open(reldo).expectMenu("I'm in search of a quest.", "Talk about something else.");
            through(k, "I'm in search of a quest.");
            k.expectLine("Hmmm, I don't...believe there are any here...").expectMenu("Accept Quest", "Not Right Now");
            k.choose("Not Right Now"); through(k);
            k.expectTranscript("me: On second thoughts, I don't want a quest after all.", "You perplex me.").expectStage(0);
            Native950QuestCatalog.Quest def = Native950QuestCatalog.get(KEY); def.skills.add(new int[]{Skills.COOKING, 99});
            try { k.open(reldo); through(k, "I'm in search of a quest.", "Accept Quest"); k.expectRequirementRefusal(); } finally { def.skills.clear(); }
            k.open(reldo); through(k, "I'm in search of a quest."); k.expectMenu("Accept Quest", "Not Right Now");
            k.walkAway().rawChoose(1).expectRejected().expectStage(0);
            k.open(reldo); through(k, "I'm in search of a quest.");
            k.expectFails("stage 1 before Accept", () -> k.expectStage(STARTED));
            k.choose("Accept Quest").expectStage(STARTED).expectStatus(1);
            k.replay().expectRejected().expectStage(STARTED);
            through(k); k.expectTranscript("If you look in a book called 'The Shield of Arrav'", "me: Thank you.");
            k.relog();

            // ---- 1. the book --------------------------------------------------------------------------------------------------------
            k.open(reldo); through(k, "Where is that book...'The Shield of Arrav'?"); k.expectLine("I'm not sure where it is, exactly");
            k.fill(0).object(bookcase, "Search"); through(k);
            k.expectLine("You find a book titled 'The Shield of Arrav', but don't have enough free space to carry it.").expectItem(BOOK, 0);
            k.unfill();
            k.objectAs(bookcase, 1, BOOKCASE).expectRejected().expectItem(BOOK, 0);                    // op1 of the bookcase is empty: forged
            BOXES.clear(); k.object(bookcase, "Search"); through(k);
            k.expectLine("Aha! 'The Shield Of Arrav'!").expectItem(BOOK, 1); expectBox(k, "You take the book from the bookcase.");
            BOXES.clear(); k.object(bookcase, "Search"); through(k);
            expectBox(k, "You already own 'The Shield of Arrav'...the book that was kept here."); k.expectOwned(BOOK, 1);
            k.open(reldo); through(k, "Where is that book...'The Shield of Arrav'?");
            k.expectTranscript("npc: Did you find the book?", "me: Yes.", "npc: Try reading it.", "me: Read 'The Shield of Arrav'. Got it.").expectStage(STARTED);
            k.expectFails("stage 2 before the book is read", () -> k.expectStage(READ_BOOK));
            k.item(BOOK, "Read"); through(k);
            k.expectTranscript("The Shield of Arrav", "a gang of thieves called the Phoenix Gang", "The reward for the return of the shield still stands.",
                    "me: I should show this book to Reldo the Varrock Librarian.").expectStage(READ_BOOK).expectItem(BOOK, 1);
            k.relog();

            // ---- 2. Reldo sends me to Baraek ------------------------------------------------------------------------------------------
            k.open(reldo); through(k, "Do you know where I can find the Phoenix Gang?");
            k.expectTranscript("me: I've read the book.", "npc: No, I don't.", "talk to Baraek, the fur trader", "me: Thanks. I'll try that!").expectStage(TOLD_BARAEK);
            k.open(reldo); through(k, "Do you know where I can find the Phoenix Gang?"); k.expectLine("me: Remind me again where I can find the Phoenix Gang.");
            k.relog();

            // ---- 3. Baraek's bribe: no coins, a veto, a walked-away answer, then 10 coins --------------------------------------------------
            k.open(baraek).expectMenu("Can you tell me where I can find the Phoenix Gang?", "Talk about something else.");
            through(k, "Can you tell me where I can find the Phoenix Gang?");
            k.expectTranscript("npc: Sh sh sh, not so loud!", "me: So DO you know where they are?", "10 gold coins richer")
                    .expectMenu("I haven't got that much.", "Yes. I'd like to be 10 gold coins richer.", "No, I don't like things like bribery.");
            through(k, "I haven't got that much.", "Yes. I'd like to be 10 gold coins richer.", "No, I don't like things like bribery.");
            k.expectTranscript("In that case I wouldn't dare tell you anything", "You're meant to bribe me", "They're involved in much worse than a bit of bribery.");
            k.walkAway().expectNoDialogue().expectStage(TOLD_BARAEK);
            k.give(COINS, 10);
            k.vetoDeletes(() -> { k.open(baraek); through(k, "Can you tell me where I can find the Phoenix Gang?", "Alright. Have 10 gold coins."); });
            k.expectStage(TOLD_BARAEK).expectItem(COINS, 10);                                         // a vetoed payment keeps coins and stage
            k.open(baraek); through(k, "Can you tell me where I can find the Phoenix Gang?"); k.expectMenu("Alright. Have 10 gold coins.", "Yes. I'd like to be 10 gold coins richer.", "No, I don't like things like bribery.");
            k.walkAway().rawChoose(1).expectRejected().expectStage(TOLD_BARAEK).expectItem(COINS, 10);
            k.expectFails("stage 4 before the bribe", () -> k.expectStage(BARAEK_PAID));
            k.open(baraek); through(k, "Can you tell me where I can find the Phoenix Gang?", "Alright. Have 10 gold coins.", "You're really bad at giving directions.");
            k.expectTranscript("me: Alright. Have 10 gold coins.", "enter Varrock through the south gate", "VTAM Corporation", "Charlie the tramp near the Varrock south gate")
                    .expectStage(BARAEK_PAID).expectItem(COINS, 0);
            // {{Tact|continue|postbribe-baraek}}: the complaint leads on to the post-bribe menu, whose first row repeats the directions
            k.expectMenu("Remind me where I can find the Phoenix Gang.", "Can you sell me some furs?", "Farewell.");
            through(k, "Remind me where I can find the Phoenix Gang.", "You're really bad at giving directions.", "Farewell.");
            k.expectTranscript("Charlie the tramp near the Varrock south gate", "npc: To get to the gang hideout, enter Varrock through the south gate.",
                    "me: Seriously...I paid 10 gold coins for that?").expectNoDialogue().expectStage(BARAEK_PAID);
            k.open(baraek).expectMenu("Remind me where I can find the Phoenix Gang.", "Talk about something else."); through(k, "Remind me where I can find the Phoenix Gang.", "Thanks!");
            k.expectLine("VTAM Corporation").expectNoDialogue();
            // the post-bribe menu's "Can you sell me some furs?" (quest=no) is Baraek's ordinary conversation, as "Talk about something else." plays it
            k.open(baraek); through(k, "Remind me where I can find the Phoenix Gang.", "You're really bad at giving directions.", "Can you sell me some furs?");
            k.expectTranscript("me: Can you sell me some furs?", "npc: Yeah, sure. They're 20 gold coins each.").expectStage(BARAEK_PAID);
            if (k.conversing()) k.walkAway();
            k.expectNoDialogue();
            k.relog();

            // ---- 4. the hideout: the ladder, the locked door, Straven's task ------------------------------------------------------------
            unlocked(k.object(ladderDown, "Climb-down")).check(k.p().getY() > 9700 && k.p().getPlane() == 0, "the hideout ladder leads underground, at " + k.p());
            door(k, phoenixDoor, PHOENIX_OUT, new WorldTile(3247, 9781, 0));
            k.expectMessage("This door is securely locked.").check(k.p().matches(PHOENIX_OUT), "the door stays shut: still outside at " + k.p());
            through(k); k.expectStage(BARAEK_PAID);
            k.open(straven); through(k, "Why not?");
            k.expectTranscript("me: What's through that door?", "npc: Sorry. That's classified information.")
                    .expectMenu("I know who you are!", "How do I get a job with the VTAM corporation?", "Why not?", "Farewell.");
            through(k, "I know who you are!", "I'd like to offer you my services.");
            k.expectTranscript("npc: Who are we then?", "the most powerful crime syndicate", "Generally someone has to prove their loyalty", "Jonny the Beard.",
                    "me: I'll get right on it.").expectStage(STRAVEN_TASK);
            k.relog();
            k.open(straven); through(k);
            k.expectTranscript("npc: How's your little mission going?", "me: I haven't managed to find the report yet...", "Not being a member of the Phoenix Gang and all.");
            // the stash ladder refuses a non-member with the Weaponsmaster's line
            k.object(stashLadder, "Climb up"); through(k);
            k.expectLine("Only members of the Phoenix Gang are allowed up here. Find your own weapon stash.").check(k.p().getPlane() == 0, "still on the ground floor");

            // ---- 5. Jonny the beard, killed through the native combat owner; his private intel report ---------------------------------------
            k.npc(jonny, "Talk to").expectMessage("Jonny the beard is not interested in talking.");
            killAtLevel1(k, jonny);                                                           // no boost: the wiki lists no skill requirement
            k.pickup(INTEL_REPORT).expectItem(INTEL_REPORT, 1);
            k.item(INTEL_REPORT, "Read"); through(k); k.expectTranscript("Intelligence Report", "near the digsite").expectItem(INTEL_REPORT, 1);
            // a second Jonny killed while I hold the report drops no second one
            WorldTile spareTile = freeTileNear(JONNY_TILE);
            killAtLevel1(k, k.spawn(JONNY, spareTile.getX(), spareTile.getY(), 0, jonnyProfile()));
            k.check(!k.groundItemPresent(INTEL_REPORT), "no second intel report while I own one").expectOwned(INTEL_REPORT, 1);
            k.relog();
            k.expectFails("stage 6 before Straven reads the report", () -> k.expectStage(PHOENIX));
            BOXES.clear(); k.open(straven); through(k);
            k.expectTranscript("npc: How's your little mission going?", "me: I have the intelligence report!", "npc: Let's see it then.", "npc: Yes. Yes, this is very good.",
                    "I am Straven, one of the gang leaders.", "me: Nice to meet you.", "the inner sanctum of our subterranean hideout");
            expectBox(k, "You hand over the report. The man reads the report.");
            k.expectStage(PHOENIX, 0).expectItem(INTEL_REPORT, 0);
            k.relog();

            // ---- 6. a member: the door, the chest ---------------------------------------------------------------------------------------
            k.open(straven); through(k, "I've heard you've got some cool treasures in this place.", "Where's the Black Arm Gang hideout?", "Farewell.");
            k.expectTranscript("npc: Greetings, fellow gang member.", "the shield got broken in half", "a red haired tramp, goes by the name of Charlie").expectNoDialogue();
            door(k, phoenixDoor, PHOENIX_OUT, new WorldTile(3247, 9781, 0));
            k.expectMessage("The door automatically opens for you.").check(k.p().matches(PHOENIX_IN), "passed the door to the inner sanctum: " + k.p());
            // the walk to the chest in the south-west corner: three closed doors stand between; each is clicked from where I stand
            WorldTile chestSide = new WorldTile(3235, 9762, 0);
            k.check(!routes(k.p(), chestSide), "the chest is not a straight walk from the Phoenix door while the sanctum doors are shut");
            k.fill(0);
            for (WorldObject d : sanctumDoors) walkClick(k, d, () -> !standing(d), "door " + d.getId() + " at " + d.getX() + "," + d.getY() + " swung open");
            walkClick(k, chest, k::conversing, "walked to the chest and opened it");
            k.check(Native950QuestReach.beside(k.p(), chest), "the player stands beside the chest: " + k.p());
            through(k);
            k.expectTranscript("You search the chest.", "The chest contains half of a shield, but you don't have enough space in your backpack to carry it.").expectItem(RIGHT_HALF, 0);
            k.unfill();
            BOXES.clear(); k.object(chest, "Open"); through(k);
            k.expectLine("You search the chest.").expectItem(RIGHT_HALF, 1); expectBox(k, "You find half of a shield, which you take.");
            k.object(chest, "Open"); through(k);
            k.expectTranscript("You search the chest.", "The chest is empty.", "me: I'm already carrying this half of the shield.").expectOwned(RIGHT_HALF, 1);
            k.relog();
            door(k, phoenixDoor, PHOENIX_IN, new WorldTile(3247, 9777, 0));
            k.check(k.p().matches(PHOENIX_OUT), "back out through the door: " + k.p());
            unlocked(k.object(ladderUp, "Climb-up")).check(k.p().getY() < 9000, "the ladder leads back to Varrock, at " + k.p());

            // ---- 7. the weapon stash: the ladder, two crossbows, the Weaponsmaster ---------------------------------------------------------
            unlocked(k.object(stashLadder, "Climb up")).check(k.p().getPlane() == 1, "a Phoenix member climbs to the weapon stash, at " + k.p());
            k.tick(3).check(routes(k.p(), CROSSBOW_TILES[0]) && routes(k.p(), CROSSBOW_TILES[1]), "both crossbows are a walk away from the ladder top " + k.p());
            k.pickup(CROSSBOW).pickup(CROSSBOW).expectItem(CROSSBOW, 2);
            k.check(!k.groundItemPresent(CROSSBOW), "the stash's two crossbows (world item spawns at the wiki tiles) were taken; the module adds none");
            k.open(weaponsmaster); through(k, "I'm after a weapon or two.");
            k.expectTranscript("me: Hello.", "Hello, fellow Phoenix! What do you seek?", "No problem. Feel free to look around.");
            k.relog();
            unlocked(k.object(stashDown, "Climb-down")).check(k.p().getPlane() == 0, "back down the stash ladder");

            // ---- 8. Charlie (the Quick guide's own options): no coins, then 10 coins -----------------------------------------------------------------
            k.open(charlie); through(k); k.expectMenu("Who are you?", "What's in it for me?", "Do you know where I can find the Black Arm Gang hideout?", "I'm looking for the Phoenix Gang hideout.", "Get a job!");
            k.expectLine("npc: Spare some change, guv?");
            through(k, "Who are you?", "Do you know where I can find the Black Arm Gang hideout?", "That sounds fair. (Pay 10 gold.)");
            k.expectTranscript("Charles E. Trampin'", "I'd be happy to tell you for 10 gold.", "me: Oh, wait.", "npc: Well...no pay, no info.").expectStage(PHOENIX, 0);
            // Katrine is not this quest's before Charlie has told me: she plays her ordinary lines (the router's transcript table)
            k.check(!quest.handlesNpc(k.p(), katrine, 1), "Katrine is not claimed at {6, 0}");
            k.open(katrine); through(k); k.expectTranscript("me: What is this place?", "npc: It's a private business. Can I help you at all?")
                    .expectNoLine("I've heard you're the Black Arm Gang.").check(!k.menu().contains("I've heard you're the Black Arm Gang."), "no Black Arm row before Charlie: " + k.menu());
            if (k.conversing()) k.walkAway();
            k.expectStage(PHOENIX, 0);
            k.give(COINS, 10);
            k.expectFails("Charlie's directions before he is paid", () -> k.expectStage(PHOENIX, CHARLIE));
            k.open(charlie); through(k, "Do you know where I can find the Black Arm Gang hideout?", "That sounds fair. (Pay 10 gold.)");
            k.expectTranscript("npc: Sure, I know everything there is to know about this city.", "have their headquarters down the alleyway to the west of us. Talk to a lady called Katrine. But don't upset her, and tell her I sent you.")
                    .expectNoLine("me: Oh, wait.").expectNoDialogue().expectStage(PHOENIX, CHARLIE).expectItem(COINS, 0);
            k.check(k.p().getMoneyPouchValue() == 0, "the 10 coins came out of the backpack, the pouch is untouched");
            k.relog();
            k.open(charlie); through(k, "Do you know where I can find the Black Arm Gang hideout?", "Get a job!");
            k.expectTranscript("npc: Short memory, eh?", "and tell her I sent you", "npc: You startin'? I hope your nose falls off!");

            // ---- 8b. the transcript's other payments, staged back to {6, 0}: 5 from the pouch, the walk-away, 5 from the backpack ---------------------
            k.stage(PHOENIX, 0);
            k.p().setMoneyPouchValue(7);
            k.open(charlie); through(k, "What's in it for me?", "10 gold? That's too much. (Pay 5 gold.)", "You thieving gutter-scum! You'd better watch your back!");
            k.expectTranscript("npc: I know you're looking for the Black Arm Gang.", "me: How do you know that?", "npc: I guess that'll have to do, then.", "npc: Great, thanks.",
                    "me: So where is the hideout, then?", "If you pay me the other 5 gold", "You don't frighten me, pal.")
                    .expectMenu("You thieving gutter-scum! You'd better watch your back!", "I guess I don't have a choice. (Pay 5 gold.)");
            k.check(k.p().getMoneyPouchValue() == 2, "5 coins came out of the money pouch, left " + k.p().getMoneyPouchValue());
            k.walkAway().expectNoDialogue().expectStage(PHOENIX, HALF_PAID);
            k.relog();
            k.give(COINS, 5);
            k.open(charlie); through(k, "Do you know where I can find the Black Arm Gang hideout?", "I guess I don't have a choice. (Pay 5 gold.)");
            k.expectTranscript("npc: If you pay me the other 5 gold, I'll tell you.", "have their headquarters down the alleyway to the west of us")
                    .expectStage(PHOENIX, CHARLIE).expectItem(COINS, 0);
            k.check(k.p().getMoneyPouchValue() == 2, "the second 5 came from the backpack");
            // {{Tact|initial}} after the second five: back to Charlie's first menu
            k.expectMenu("Who are you?", "What's in it for me?", "Do you know where I can find the Black Arm Gang hideout?", "I'm looking for the Phoenix Gang hideout.", "Get a job!");
            through(k, "Get a job!"); k.expectNoDialogue();
            k.relog();
            // ---- 8c. 10 coins split over the backpack (4) and the pouch (6): taken together or not at all ----------------------------------------------
            k.stage(PHOENIX, 0); k.p().setMoneyPouchValue(6); k.give(COINS, 4);
            k.vetoDeletes(() -> { try { k.open(charlie); through(k, "Do you know where I can find the Black Arm Gang hideout?", "That sounds fair. (Pay 10 gold.)"); } catch (Exception e) { throw new AssertionError(e); } });
            k.expectStage(PHOENIX, 0).expectItem(COINS, 4).check(k.p().getMoneyPouchValue() == 6, "a vetoed payment keeps the backpack coins and the pouch");
            k.open(charlie); through(k, "Do you know where I can find the Black Arm Gang hideout?", "That sounds fair. (Pay 10 gold.)");
            k.expectLine("have their headquarters down the alleyway to the west of us").expectStage(PHOENIX, CHARLIE).expectItem(COINS, 0)
                    .check(k.p().getMoneyPouchValue() == 0, "4 from the backpack and 6 from the pouch, left " + k.p().getMoneyPouchValue());
            k.relog();

            // ---- 9. Katrine: the locked door, the task, one crossbow, two crossbows ---------------------------------------------------------
            door(k, blackArmDoor, BLACK_ARM_OUT, new WorldTile(3186, 3387, 0));
            k.expectMessage("The door seems to be locked from the inside.").check(k.p().matches(BLACK_ARM_OUT), "the Black Arm door stays shut");
            through(k);
            k.open(katrine); through(k); k.expectMenu("I've heard you're the Black Arm Gang.", "What sort of business?", "I'm looking for fame and riches.", "Farewell.");
            through(k, "What sort of business?", "I've heard you're the Black Arm Gang.", "I'd rather not reveal my sources.", "I want some hints for becoming a thief.",
                    "I want to become a member of your gang.", "Well, you can give me a try can't you?", "Sounds a little tricky. Got anything easier?");
            k.expectTranscript("me: What is this place?", "A small, family business.", "npc: Who told you that?", "Yes, I can understand that.", "I'm not giving away any of my secrets.",
                    "npc: How unusual.", "npc: I'm not so sure.", "I may have a solution actually.", "Brilliant, eh?", "are you going to go get those crossbows or not?",
                    "anything to offer our gang.").expectStage(PHOENIX, CHARLIE);
            through(k, "No problem. I'll get you two phoenix crossbows.");
            k.expectLine("just next to a temple, due east of here.").expectStage(PHOENIX, CHARLIE | KATRINE_TASK);
            k.relog();
            k.take(CROSSBOW).give(CROSSBOW, 1);                                                        // setup: one crossbow in the backpack
            k.open(katrine); through(k); k.expectTranscript("npc: Have you got those crossbows for me yet?", "me: I have one...", "npc: I need two.").expectItem(CROSSBOW, 1);
            k.give(CROSSBOW, 1);
            k.expectFails("the Black Arm initiation before the crossbows", () -> k.expectStage(PHOENIX, CHARLIE | KATRINE_TASK | BLACK_ARM | CURRENT_BLACK_ARM));
            BOXES.clear(); k.open(katrine); through(k);
            k.expectTranscript("me: Yes, I have.", "You're now a Black Arm Gang member.");
            expectBox(k, "You give the crossbows to Katrine.");
            k.expectStage(PHOENIX, CHARLIE | KATRINE_TASK | BLACK_ARM | CURRENT_BLACK_ARM).expectItem(CROSSBOW, 0);
            k.relog();
            // a member whose current allegiance is the Black Arm Gang is refused at the Phoenix weapon stash, like a stranger
            k.object(stashLadder, "Climb up"); through(k);
            k.expectLine("Only members of the Phoenix Gang are allowed up here. Find your own weapon stash.").check(k.p().getPlane() == 0, "a Black Arm member stays on the ground floor");
            k.check(quest.handlesNpc(k.p(), weaponsmaster, 1), "the Weaponsmaster is the quest's for a Black Arm member");
            k.open(weaponsmaster); through(k); k.expectLine("Only members of the Phoenix Gang are allowed up here. Find your own weapon stash.").expectNoLine("Hello, fellow Phoenix!");
            // ... and at the Phoenix door: the hideout ladder, then the door clicked from Straven's side stays shut for a Black Arm member
            unlocked(k.object(ladderDown, "Climb-down")).check(k.p().getY() > 9700 && k.p().getPlane() == 0, "a Black Arm member climbs down the hideout ladder, at " + k.p());
            door(k, phoenixDoor, PHOENIX_OUT, new WorldTile(3247, 9781, 0));
            k.expectMessage("This door is securely locked.").expectNoChat("The door automatically opens for you.")
                    .check(k.p().matches(PHOENIX_OUT), "the Phoenix door stays shut for a Black Arm member: still outside at " + k.p());
            through(k);
            unlocked(k.object(ladderUp, "Climb-up")).check(k.p().getY() < 9000, "back up the hideout ladder, at " + k.p());

            // ---- 10. the Black Arm hideout: the door, the staircase, the cupboard ---------------------------------------------------------------
            door(k, blackArmDoor, BLACK_ARM_OUT, new WorldTile(3186, 3387, 0));
            k.expectMessage("You hear heavy bolts being drawn back as the door is unlocked.").check(k.p().matches(BLACK_ARM_IN), "through the Black Arm door: " + k.p());
            unlocked(k.object(staircase, "Climb-up")).check(k.p().getPlane() == 1, "up the Black Arm staircase, at " + k.p());
            k.fill(0).object(cupboard, "Open"); through(k);
            k.expectLine("The cupboard contains half of a shield, but you don't have enough space in your backpack to carry it.").expectItem(LEFT_HALF, 0);
            k.unfill();
            BOXES.clear(); k.object(cupboard, "Open"); through(k); expectBox(k, "You find half of a shield, which you take."); k.expectItem(LEFT_HALF, 1);
            k.object(cupboard, "Open"); through(k); k.expectTranscript("The cupboard is bare.", "me: I'm already carrying this half of the shield.").expectOwned(LEFT_HALF, 1);
            k.relog();

            // ---- 11. King Roald refuses the broken shield; the halves fuse -----------------------------------------------------------------------
            // King Roald is a shared NPC: a quest not started here may add its own topic to his chooser (Priest in Peril's start, "Greet the
            // king.": Transcript:King Roald "Before Priest in Peril", and Transcript:Shield of Arrav's own chooser lists it beside this quest's
            // topic), so this quest's row and the fallback are asserted among the others ...
            k.open(roald).expectMenuIncludes("Talk about the Shield of Arrav.", "Talk about something else.").walkAway().expectNoDialogue().expectStage(PHOENIX);
            // ... and exactly, with Priest in Peril finished (it no longer claims him), so this quest is his only claimant; restored after the step
            k.setPrerequisitesComplete(Native950QPriestInPeril.KEY);
            k.open(roald).expectMenuIncludes("Talk about the Shield of Arrav.", "Talk about something else."); through(k, "Talk about the Shield of Arrav."); // SKILLS15 coordinator: the chooser also lists "Ask about the beacons." (Transcript:King Roald, After All Fired Up)
            k.expectTranscript("me: Your majesty, I have recovered the Shield of Arrav", "I cannot accept it in its current state.").expectStage(PHOENIX).expectItem(RIGHT_HALF, 1);
            k.questRow(Native950QPriestInPeril.KEY, 0, 0).check(Native950QuestRegistry.status(k.p(), Native950QPriestInPeril.KEY) == 0, "Priest in Peril restored to not started");
            BOXES.clear(); k.use(RIGHT_HALF, LEFT_HALF); through(k);
            expectBox(k, "You fuse together the two halves of the Shield of Arrav.");
            k.expectItem(RESTORED_SHIELD, 1).expectItem(RIGHT_HALF, 0).expectItem(LEFT_HALF, 0).expectStage(PHOENIX);
            k.relog();

            // ---- 12. completion (the Quick guide): King Roald takes the shield and pays 1,200 coins in the same exchange -------------------------------
            int done = CHARLIE | KATRINE_TASK | BLACK_ARM | CURRENT_BLACK_ARM;
            k.fill(0);                                                                                   // every slot but the shield's is taken
            long paidFrom = coins(k);
            k.mark();
            BOXES.clear();
            k.open(roald); through(k, "Talk about the Shield of Arrav.");
            k.expectTranscript("me: Your majesty, I have come to claim the reward", "npc: My goodness!", "The museum of Varrock shall proudly display the Shield of Arrav once again.");
            expectBox(k, "You show the re-assembled shield to the king.");
            k.expectStage(COMPLETE, done | Native950QuestRewards.DELIVERED).expectItem(RESTORED_SHIELD, 0).expectItem(COINS, REWARD_COINS);
            k.check(coins(k) - paidFrom == REWARD_COINS, "King Roald paid 1,200 coins with the shield, got " + (coins(k) - paidFrom));
            k.expectNoChat("You do not have enough room").check(!Native950QuestRewards.owed(k.p(), quest), "nothing is owed after the ordinary hand-in");
            k.expectCompleted(qp, "1 Quest Point<br>1,200 coins");
            k.unfill();
            k.relog().expectStage(COMPLETE, done | Native950QuestRewards.DELIVERED).expectVar(1297, qp + 1);
            k.check(!quest.handlesNpc(k.p(), roald, 1), "King Roald has nothing more to say about the shield once he has paid");

            // ---- 12b. the same hand-in when the coins cannot be added (a controller veto; staged back to step 11's row): the shield is taken, the coins owed
            k.stage(PHOENIX, done).take(COINS).give(RESTORED_SHIELD, 1);
            k.check(k.questPoints() == qp && k.status() == 1, "staged back to {6, " + done + "}: in progress, " + qp + " QP");
            k.mark();
            BOXES.clear();
            k.vetoAdds(() -> { try { k.open(roald); through(k, "Talk about the Shield of Arrav."); } catch (Exception e) { throw new AssertionError(e); } });
            k.expectTranscript("me: Your majesty, I have come to claim the reward", "npc: My goodness!", "The museum of Varrock shall proudly display the Shield of Arrav once again.");
            expectBox(k, "You show the re-assembled shield to the king.");
            k.expectMessage("You do not have enough room for your reward; it will wait until you make room.");
            k.expectStage(COMPLETE, done).expectItem(RESTORED_SHIELD, 0).expectItem(COINS, 0);
            k.check(Native950QuestRewards.owed(k.p(), quest), "the 1,200 coins are owed");
            k.expectCompleted(qp, "1 Quest Point<br>1,200 coins<br>King Roald is holding your 1,200 coins: make room, then talk to him.");
            k.relog().expectStage(COMPLETE, done);
            k.fill(0).open(roald); through(k, "Talk about the Shield of Arrav.");                  // a full backpack with no coin stack: still owed
            k.expectMessage("You need 1 free backpack space to collect your reward.").expectStage(COMPLETE, done).unfill();
            long before = coins(k);
            k.mark().open(roald); through(k, "Talk about the Shield of Arrav.");
            k.expectLine("1,200 coins was a fortune in my father's day.").expectStage(COMPLETE, done | Native950QuestRewards.DELIVERED);
            k.check(coins(k) - before == REWARD_COINS, "King Roald paid 1,200 coins, got " + (coins(k) - before));
            k.relog().expectVar(1297, qp + 1).check(k.questPoints() == qp + 1, "one quest point");

            // ---- I/J: post-quest: no second reward; the allegiance switches both ways; the doors follow it ----------------------------------------
            k.mark();
            k.check(!quest.handlesNpc(k.p(), roald, 1), "King Roald has nothing more to say about the shield");
            k.open(straven); through(k);
            k.expectTranscript("npc: Black Arm dog! How dare you show your face?", "Do you want to join the Phoenix Gang?").expectMenu("No", "Yes");
            through(k, "Yes"); k.expectLine("Welcome back to the most reputable VTAM corporation.").expectStage(COMPLETE, (done & ~CURRENT_BLACK_ARM) | Native950QuestRewards.DELIVERED);
            // the Phoenix door opens again for a completed player whose allegiance is back with the Phoenix Gang
            door(k, phoenixDoor, PHOENIX_OUT, new WorldTile(3247, 9781, 0));
            k.expectMessage("The door automatically opens for you.").check(k.p().matches(PHOENIX_IN), "a post-quest Phoenix passes the Phoenix door: " + k.p());
            door(k, phoenixDoor, PHOENIX_IN, new WorldTile(3247, 9777, 0));
            k.check(k.p().matches(PHOENIX_OUT), "and back out: " + k.p());
            door(k, blackArmDoor, BLACK_ARM_OUT, new WorldTile(3186, 3387, 0));
            k.expectMessage("The door seems to be locked from the inside.").check(k.p().matches(BLACK_ARM_OUT), "a Phoenix is locked out of the Black Arm hideout");
            through(k);
            k.open(katrine); through(k, "No");
            k.expectTranscript("npc: You've got some guts coming here, Phoenix", "Katrine spits.", "npc: Then get lost, Phoenix scum!").expectStage(COMPLETE, (done & ~CURRENT_BLACK_ARM) | Native950QuestRewards.DELIVERED);
            k.open(katrine); through(k, "Yes"); k.expectLine("Welcome back to the Black Arm Gang.").expectStage(COMPLETE, done | Native950QuestRewards.DELIVERED);
            k.open(katrine); through(k, "Who are all those people in there?", "Farewell."); k.expectTranscript("me: Hey.", "npc: Hey.", "npc: Nope.");
            // back with the Black Arm Gang after the quest: the Phoenix door is locked to me again
            unlocked(k.object(ladderDown, "Climb-down")).check(k.p().getY() > 9700 && k.p().getPlane() == 0, "down the hideout ladder, at " + k.p());
            door(k, phoenixDoor, PHOENIX_OUT, new WorldTile(3247, 9781, 0));
            k.expectMessage("This door is securely locked.").expectNoChat("The door automatically opens for you.")
                    .check(k.p().matches(PHOENIX_OUT), "a post-quest Black Arm member is locked out of the Phoenix sanctum: " + k.p());
            through(k);
            unlocked(k.object(ladderUp, "Climb-up")).check(k.p().getY() < 9000, "back up the hideout ladder, at " + k.p());
            k.object(bookcase, "Search"); through(k); k.expectLine("A large collection of books.");
            k.give(RIGHT_HALF, 1).give(LEFT_HALF, 1).use(RIGHT_HALF, LEFT_HALF).expectMessage("Nothing interesting happens.").expectItem(RESTORED_SHIELD, 0);
            k.take(RIGHT_HALF).take(LEFT_HALF);
            // Charlie's Standard dialogue after the quest: the two "(Only after Shield of Arrav)" rows, as plain rows
            k.open(charlie); through(k);
            k.expectMenu("Who are you?", "What's in it for me?", "Do you know where I can find the Black Arm Gang hideout?", "I'm looking for the Phoenix Gang hideout.", "Get a job!");
            through(k, "Do you know where I can find the Black Arm Gang hideout?", "I'm looking for the Phoenix Gang hideout.", "Get a job!");
            k.expectTranscript("npc: Short memory, eh?", "But don't upset her, and don't tell her I sent you.", "npc: Yeah, I heard you talked to Baraek.", "me: VTAM. Got it.",
                    "npc: You startin'? I hope your nose falls off!").expectNoDialogue();
            k.expectNoReward();                                                                         // no second reward, nothing gained post-quest
            WorldTile free = freeTileNear(JONNY_TILE);
            NPC second = k.spawn(JONNY, free.getX(), free.getY(), 0, jonnyProfile());
            killAtLevel1(k, second).check(!k.groundItemPresent(INTEL_REPORT), "after the quest Jonny drops no intel report (his bones and combat XP are ordinary)").expectOwned(INTEL_REPORT, 0);

            // ---- K: malformed saved rows ------------------------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{8, 0}, new int[]{3, CHARLIE}, new int[]{PHOENIX, 32}, new int[]{PHOENIX, HALF_PAID | CHARLIE},
                    new int[]{PHOENIX, BLACK_ARM | CHARLIE}, new int[]{COMPLETE, HALF_PAID});
            k.summary("Reldo's chooser + Accept, the bookcase (full backpack, forged op), the book, Baraek's bribe (no coins, veto, walk-away) and post-bribe menu, "
                    + "the hideout ladder, the locked Phoenix door (stranger, and Black Arm member during and after the quest), Straven, Jonny killed " + kills + " times by an unboosted level-1 fighter through native combat ("
                    + killRounds + " x 900-tick rounds) + his private intel report (none while one is owned or after the quest), the member door, the walk through "
                    + "the sanctum's three doors to the chest, the stash ladder gate (stranger and Black Arm member), the two world-spawn crossbows, Charlie's 10 coins "
                    + "(the Quick guide's option), 5+5 (pouch then backpack) and 4+6 split (vetoed, then paid), Charlie's Standard dialogue before and after the quest, "
                    + "Katrine's ordinary lines before Charlie, Katrine, the Black Arm door, staircase and cupboard, the fused shield, King Roald paying 1,200 coins "
                    + "for the shield (backpack full but for its slot) and, staged again, owing them under a veto then paying on a claim, " + qp + " -> " + (qp + 1)
                    + " QP, allegiance switching both ways (both gang doors follow it), a relog after every stage, 6 malformed rows");
        });
    }

    /** Continues every page (item boxes 1189:20 through the fixture), answering menus in order; stops at a menu when the answers run out. */
    static Native950QuestAcceptanceKit through(Native950QuestAcceptanceKit k, Object... choices) {
        int used = 0;
        for (int guard = 0; guard < 300 && k.conversing(); guard++) {
            int face = k.f.dialogue();
            if (face == 1189) { BOXES.add(k.f.text(1189, 3)); k.f.cont(); continue; }
            if (face == 1188) { if (used == choices.length) break; k.choose(choices[used++]); continue; }
            if (face == 1184 || face == 1191 || face == 1186) { k.cont(); continue; }
            break;
        }
        return k.check(used == choices.length, "all " + choices.length + " answers were offered, used " + used + " (menu " + k.menu() + ")");
    }
    /** Player.lock is wall clock (kit gotcha 1): a ladder, staircase or quest door locks the player for 1-2 ticks of real time. */
    static Native950QuestAcceptanceKit unlocked(Native950QuestAcceptanceKit k) throws InterruptedException {
        for (int i = 0; i < 60 && k.p().isLocked(); i++) Thread.sleep(50);
        return k.check(!k.p().isLocked(), "the player's climb/door lock expired").tick(1);
    }
    static void expectBox(Native950QuestAcceptanceKit k, String text) { k.check(BOXES.contains(text), "item box '" + text + "' was shown, got " + BOXES); }
    /**
     * The kit's encrypted Attack and 900-tick combat loop, repeated (at most 4 rounds) until the NPC dies, by an unarmed
     * fighter with no boost: Attack and Strength at their XP levels, and level 1 for the first kill (a fresh character).
     */
    static Native950QuestAcceptanceKit killAtLevel1(Native950QuestAcceptanceKit k, NPC n) {
        com.rs.game.player.Skills s = k.p().getSkills();
        k.check(s.getLevel(Skills.ATTACK) == s.getLevelForXp(Skills.ATTACK) && s.getLevel(Skills.STRENGTH) == s.getLevelForXp(Skills.STRENGTH)
                && k.p().getEquipment().getWeaponId() == -1 && (kills > 0 || s.getLevel(Skills.ATTACK) == 1 && s.getLevel(Skills.STRENGTH) == 1),
                "an unboosted unarmed fighter (attack " + s.getLevel(Skills.ATTACK) + ", strength " + s.getLevel(Skills.STRENGTH) + ", weapon " + k.p().getEquipment().getWeaponId() + ")");
        for (int round = 0; round < 4 && !n.isDead(); round++) {
            killRounds++;
            try { k.kill(n); }
            catch (AssertionError slow) { if (n.isDead() || slow.getMessage() == null || !slow.getMessage().startsWith("encrypted Attack killed")) throw slow; }
        }
        kills++;
        return k.check(n.isDead(), "the level-1 fighter killed NPC " + n.getId() + " within 4 rounds");
    }
    /** The nearest free floor tile (1-4 tiles) around {@code t}. */
    static WorldTile freeTileNear(WorldTile t) {
        for (int r = 1; r <= 4; r++) for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++)
            if (Math.max(Math.abs(dx), Math.abs(dy)) == r && com.rs.game.World.isFloorFree(t.getPlane(), t.getX() + dx, t.getY() + dy, 1)) return new WorldTile(t.getX() + dx, t.getY() + dy, t.getPlane());
        throw new AssertionError("no free tile near " + t);
    }
    /** The closed map object is still on its tile (a door the navigation owner swung open is replaced there). */
    static boolean standing(WorldObject o) {
        WorldTile t = new WorldTile(o.getX(), o.getY(), o.getPlane());
        for (int slot = 0; slot <= 3; slot++) {
            WorldObject r = com.rs.game.World.getObjectWithSlot(t, slot);
            if (r != null && r.getId() == o.getId() && r.getRotation() == o.getRotation() && r.getType() == o.getType()) return true;
        }
        return false;
    }
    /**
     * A click on {@code o} from wherever the player stands (no kit teleport): the encrypted option 1, decoded, then real
     * ticks while the router walks the player there, until {@code done} holds (at most 60 ticks).
     */
    static void walkClick(Native950QuestAcceptanceKit k, WorldObject o, java.util.function.BooleanSupplier done, String what) {
        k.f.objectClick(o, 1, o.getId());
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.ObjectAction && ((Native950Actions.ObjectAction) a).option() == 1 && ((Native950Actions.ObjectAction) a).objectId() == o.getId()
                && ((Native950Actions.ObjectAction) a).x() == o.getX() && ((Native950Actions.ObjectAction) a).y() == o.getY(), "the click decodes as option 1 on " + o + ", got " + a);
        for (int i = 0; i < 60 && !done.getAsBoolean(); i++) k.tick(1);
        k.check(done.getAsBoolean(), what + " (player at " + k.p() + ")");
        try { unlocked(k); } catch (InterruptedException e) { throw new AssertionError(e); }
    }
    static long coins(Native950QuestAcceptanceKit k) { return k.f.amount(COINS) + (long) k.p().getMoneyPouchValue(); }
    /** A direct walk route (no alternative) between two tiles. */
    static boolean routes(WorldTile from, WorldTile to) {
        int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, from.getX(), from.getY(), from.getPlane(), 1, new FixedTileStrategy(to.getX(), to.getY()), false);
        return steps >= 0 && !RouteFinder.lastIsAlternative();
    }
    /**
     * A gang door clicked from the side the player really stands on: a real walk from {@code from} onto {@code side} (a
     * kit step), then the encrypted Open. The kit's {@code object()} would first teleport the player to the first free
     * in-reach tile, which for these doors is on the inner side (see the report's Friction section).
     */
    static void door(Native950QuestAcceptanceKit k, WorldObject door, WorldTile side, WorldTile from) {
        k.at(from).walkTo(side.getX(), side.getY());
        k.f.objectClick(door, 1, door.getId());
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.ObjectAction && ((Native950Actions.ObjectAction) a).option() == 1 && ((Native950Actions.ObjectAction) a).objectId() == door.getId()
                && ((Native950Actions.ObjectAction) a).x() == door.getX() && ((Native950Actions.ObjectAction) a).y() == door.getY(), "the door click decodes as Open on " + door + ", got " + a);
        k.tick(3);
        try { unlocked(k); } catch (InterruptedException e) { throw new AssertionError(e); }
    }
}
