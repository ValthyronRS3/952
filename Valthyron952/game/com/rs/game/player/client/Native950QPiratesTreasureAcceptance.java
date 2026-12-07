package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;

import static com.rs.game.player.client.Native950QPiratesTreasure.*;

/**
 * Pirate's Treasure start to finish through {@link Native950QuestAcceptanceKit}, in the wiki Quick guide's order: Frank's
 * offer (Arr!/trade/Not Right Now/requirement gate/Accept), the Tobias ferry, Zembo's store (the rum bought on the shop
 * screen), the banana trees (forms 2073-2078, a stale form, regrowth), Luthas (employment, the customs gossip, no pay
 * for a part-filled crate, the payment into the money pouch), the export crate (rum stashed, packed a banana / all /
 * filled, a second bottle refused), where the rum may and may not go (walks, ladders, the volcano and a lodestone teleport
 * within Karamja keep it; leaving by teleport, a real lodestone included, breaks it; TzHaar
 * destroys it during the quest; the Karamja predicate checked against the map), the customs ferry back,
 * Gerrant's apron, Wydin's job and back-room door (no apron, apron carried, apron worn), the banana crate returning the
 * rum (full backpack: on the floor), Frank's key (veto, lost key replaced onto the floor), Hector's chest, the message,
 * the dig (nothing before the chest; gardener, "attacking me", the kill, completion with a full backpack owed then claimed
 * by digging again), the casket (coins to the pouch, emerald to the floor), post-quest lines (no more smuggling, Pieces of
 * Hate). The wiki's other way past the gardener (walking away) is {@link Native950QPiratesTreasureLeaveAcceptance}.
 */
public final class Native950QPiratesTreasureAcceptance {
    static final int TOBIAS = 376, CUSTOMS = 380;
    /** Passages the rum checks use (object-navigation-950.tsv rows; names checked in islandCheck). */
    static final int KARAMJA_LADDER = 1747, VOLCANO_ROCKS = 492, VOLCANO_ROPE = 1764, TZHAAR_IN = 68134, TZHAAR_OUT = 68135, RIMMINGTON_STAIRS = 71902;
    static final WorldTile TOBIAS_TILE = new WorldTile(3028, 3216, 0), CUSTOMS_TILE = new WorldTile(2953, 3147, 0), START = new WorldTile(3053, 3248, 0);
    static final WorldTile TREE_A = new WorldTile(2924, 3161, 0), TREE_B = new WorldTile(2927, 3161, 0);
    static final String REWARD_LINES_OWED_SUFFIX = "<br>Make room in your backpack, then dig at the X in Falador Park again for the casket.";

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Pirate's Treasure", KEY, START, k -> {
            Native950QPiratesTreasure q = (Native950QPiratesTreasure) Native950QuestRegistry.implementation(KEY);
            // ---- A/B: pins ran in main(); every NPC already stands in the live world, the quest authors none ----------------
            k.populate(q::populateRegion, 0, FRANK_TILE, LUTHAS_TILE, WYDIN_TILE, ZEMBO_TILE);
            k.check(q.spawns().isEmpty(), "the quest authors no NPC row");
            k.liveWorld(FRANK_TILE, TOBIAS_TILE, WYDIN_TILE, GERRANT_APRON, ZEMBO_TILE, LUTHAS_TILE, CUSTOMS_TILE, X_SPOT, CHEST_TILE, TREE_A);
            k.expectPlacedOnce(FRANK, FRANK_TILE).expectPlacedOnce(LUTHAS, LUTHAS_TILE).expectPlacedOnce(WYDIN, WYDIN_TILE).expectPlacedOnce(ZEMBO, ZEMBO_TILE)
                    .expectPlacedOnce(TOBIAS, TOBIAS_TILE).expectPlacedOnce(CUSTOMS, CUSTOMS_TILE);
            NPC frank = k.npc(FRANK, FRANK_TILE), luthas = k.npc(LUTHAS, LUTHAS_TILE), wydin = k.npc(WYDIN, WYDIN_TILE), zembo = k.npc(ZEMBO, ZEMBO_TILE),
                    tobias = k.npc(TOBIAS, TOBIAS_TILE), customs = k.npc(CUSTOMS, CUSTOMS_TILE);
            WorldObject door = k.object(BACK_DOOR, DOOR_OUTSIDE.getX(), DOOR_OUTSIDE.getY(), 0), exportCrate = k.object(LUTHAS_CRATE, 2943, 3151, 0),
                    bananaCrate = k.object(WYDIN_CRATE, 3009, 3207, 0), chest = k.object(HECTOR_CHEST, 3219, 3396, 1);
            islandCheck(k);                                                                            // the Karamja the rum may not leave, on the map

            // ---- C: nothing before the start ----------------------------------------------------------------------------
            k.give(SPADE, 1).mark();
            k.object(exportCrate, "Fill").expectMessage("I don't know what goes in there.").object(exportCrate, "Search").expectMessage("The crate is completely empty.");
            k.object(chest, "Open").expectMessage("The chest is locked.");
            k.at(X_SPOT).item(SPADE, "Dig").expectMessage("It seems a shame to dig up these nice flowers for no reason.");
            doorFromShop(k, door).dialogue().expectTranscript("npc: Hey, you can't go in there. Only employees of the grocery store can go in.", "me: Sorry, I didn't realise.")
                    .expectNoDialogue();
            k.check(k.p().matches(DOOR_OUTSIDE), "the back room stays shut before the quest");
            k.expectStage(0).expectNoReward();

            // ---- D: Frank's standard lines, Not Right Now, the requirement gate, Accept --------------------------------------
            k.talk(frank).expectMenu("I'm in search of treasure.", "Arr!", "Do you have anything for trade?")
                    .choose("Arr!").dialogue().expectTranscript("me: Arr!", "npc: Arr!", "npc: Arr, Matey!").expectMenu("I'm in search of treasure.", "Arr!", "Do you have anything for trade?")
                    .choose("Do you have anything for trade?").dialogue().expectLine("Nothin' at the moment, but then again the Customs Agents are on the warpath right now.").expectNoDialogue();
            k.talk(frank, "I'm in search of treasure.").expectLine("I'd like some rum made on Karamja Island. There's no rum like Karamja Rum!")
                    .expectMenu("Accept Quest", "Not Right Now").choose("Not Right Now").dialogue()
                    .expectTranscript("me: Not right now.", "npc: Fair enough. I'll still be here and thirsty whenever you feel like helpin' out.").expectStage(0);
            k.check(!k.transcript().contains("me: Would some Braindeath 'Rum' do?"), "no Braindeath 'Rum' before Rum Deal");
            k.setPrerequisitesComplete(RUM_DEAL);                                                   // the transcript's Rum Deal condition
            k.talk(frank, "I'm in search of treasure.").expectTranscript("me: Would some Braindeath 'Rum' do?", "npc: Gadzooks, that swill! Not a chance! It's Karamja Rum or no deal.")
                    .expectMenu("Accept Quest", "Not Right Now").choose("Not Right Now").dialogue().expectStage(0);
            int qp = k.questPoints();
            Native950QuestCatalog.Quest def = Native950QuestCatalog.get(KEY); def.skills.add(new int[]{Skills.COOKING, 99});
            try { k.talk(frank, "I'm in search of treasure.", "Accept Quest").expectRequirementRefusal(); } finally { def.skills.clear(); }
            k.talk(frank, "I'm in search of treasure.").walkAway().rawChoose(1).expectRejected().expectStage(0);
            k.expectFails("stage 1 before Accept", () -> k.expectStage(STARTED));
            k.talk(frank, "I'm in search of treasure.", "Accept Quest").expectStage(STARTED, 0).expectStatus(1)
                    .expectLine("The Customs office has been clampin' down on the export of spirits.").expectLine("Arr, that's the spirit!");
            k.replay().expectRejected().expectStage(STARTED, 0);
            // a quest just accepted cannot skip to the X (round-2 finding: rum, Luthas, Wydin, Frank's key, the chest and the message come first)
            k.at(X_SPOT).item(SPADE, "Dig").expectMessage("It seems a shame to dig up these nice flowers for no reason.").expectStage(STARTED, 0)
                    .check(Native950QuestKills.find(k.p(), q, GARDENER_TAG) == null, "no gardener rises at stage 1").expectOwned(CASKET, 0);
            k.talk(frank).expectLine("Arr, Matey! Have ye brought some rum for yer ol' mate Frank?").expectMenu("Arr!", "Do you have anything for trade?").choose(2).dialogue();
            k.give(RUM_BANANA, 1).talk(frank).expectChat("Frank happily takes the rum.", "Frank hands you back the rum.").expectLine("Arr - this here rum's got a banana stuck in it!")
                    .choose(2).dialogue().expectItem(RUM_BANANA, 1).expectStage(STARTED, 0).take(RUM_BANANA);
            k.check(q.journal(k.p()).get(0).equals("I have agreed to bring Redbeard Frank some Karamjan rum."), "stage 1 journal: " + q.journal(k.p()));
            k.relog();

            // ---- E1: Captain Tobias, 30 coins to Karamja ---------------------------------------------------------------------
            k.give(COINS, 200).npc(tobias, "Travel (Karamja)").expectMenu("Pay 30 coins", "Cancel").choose("Pay 30 coins").tick(3)
                    .check(k.p().getX() == 2952 && k.p().getY() == 3147, "the ferry landed at Musa Point, at " + k.p()).expectItem(COINS, 170);

            // ---- E2: Zembo's store: one Karamjan rum ------------------------------------------------------------------------
            k.talk(zembo).expectTranscript("npc: Hey, are you wanting to try some of my fine wines and spirits? All brewed locally on Karamja.")
                    .expectMenu("Yes, please.", "No, thank you.").choose("No, thank you.").dialogue().expectNoDialogue();
            k.talk(zembo, "Yes, please.").check(Native950ShopUi.viewing(k.p()) == Native950QPiratesTreasureTalk.store(false), "Yes, please. opens Karamja Wines, Spirits, and Beers");
            k.button(Native950ShopUi.SHOP, Native950ShopUi.BUY_TAB, 1, -1, -1);
            k.button(Native950ShopUi.SHOP, Native950ShopUi.STOCK_GRID, 2, 1, RUM).expectItem(RUM, 1).expectItem(COINS, 140);
            k.button(Native950ShopUi.SHOP, Native950UiFix.SHOP_FRAME_CLOSE, 1, -1, -1).check(Native950ShopUi.viewing(k.p()) == null, "the store closed");

            // ---- E3: bananas from the plantation (five per tree, stale form refused, regrowth) --------------------------------
            WorldObject tree = k.object(TREE_FULL, TREE_A.getX(), TREE_A.getY(), 0);
            k.object(tree, "Pick").expectItem(BANANA, 1).check(treeBananas(tree) == 4, "the tree has 4 bananas left");
            WorldObject form = current(tree);
            k.check(form.getId() == 2074, "the tree is drawn as 2074 (4 fruit), got " + form.getId());
            k.objectAs(form, 1, TREE_FULL).expectRejected().expectItem(BANANA, 1);                  // the stale full-tree form from beside it
            k.object(exportCrate, "Fill").expectMessage("I don't know what goes in there.").expectItem(BANANA, 1);   // not employed yet

            // ---- E4: Luthas: the customs gossip, then employment ----------------------------------------------------------------
            k.talk(luthas).expectTranscript("npc: Hello I'm Luthas, I run the banana plantation here.")
                    .expectMenu("Could you offer me employment on your plantation?", "That customs officer is annoying isn't she?")
                    .choose("That customs officer is annoying isn't she?").dialogue()
                    .expectLine("She doesn't even search my export crates any more. She knows they only contain bananas.").expectStage(STARTED, 0);
            k.talk(luthas, "Could you offer me employment on your plantation?").expectLine("If you could fill it up with bananas, I'll pay you 30 gold.").expectStage(STARTED, EMPLOYED);
            k.talk(luthas).expectMenu("What did I have to do again?", "No, the crate isn't full yet...", "So where are these bananas going to be delivered to?", "That customs officer is annoying isn't she?")
                    .choose("So where are these bananas going to be delivered to?").dialogue().expectLine("I sell them to Wydin who runs a grocery store in Port Sarim.");

            // ---- E5: the rum into the crate, then bananas over it ---------------------------------------------------------------
            k.use(RUM, exportCrate).expectMessage("You stash the rum in the crate.").expectItem(RUM, 0).expectStage(STARTED, EMPLOYED | RUM_STASHED);
            // a second bottle is refused and kept: the crate holds one rum (round-2 finding: without the guard it was swallowed)
            k.give(RUM, 1).use(RUM, exportCrate).expectMessage(NOTHING).expectNoChat("You stash the rum in the crate.").expectItem(RUM, 1)
                    .expectStage(STARTED, EMPLOYED | RUM_STASHED).take(RUM);
            k.object(exportCrate, "Search").expectMessage("There is some rum in here, although no bananas to cover it. It is a little obvious.");
            k.object(exportCrate, "Fill").expectMessage("You pack a banana into the crate.").expectItem(BANANA, 0).expectStage(STARTED, EMPLOYED | RUM_STASHED | 1);
            notPaidYet(k, luthas, EMPLOYED | RUM_STASHED | 1);                                     // one banana is not a full crate
            k.relog();
            // time has passed since the first pick: the tree may have grown its banana back (one per REGROW_TICKS)
            int n = treeBananas(tree);
            k.check(current(tree).getId() == (n == 5 ? TREE_FULL : TREE_FULL + 5 - n), "the tree is drawn for its " + n + " bananas, got " + current(tree).getId());
            for (int i = 0; i < n; i++) k.object(current(tree), "Pick");
            k.expectItem(BANANA, n).check(current(tree).getId() == TREE_EMPTY, "an empty tree is drawn as 2078, got " + current(tree).getId());
            k.object(current(tree), "Search").expectMessage("There are no bananas left on the tree.").expectItem(BANANA, n);
            k.object(exportCrate, "Fill").expectMessage("You pack all your bananas into the crate.").expectItem(BANANA, 0).expectStage(STARTED, EMPLOYED | RUM_STASHED | (1 + n));
            notPaidYet(k, luthas, EMPLOYED | RUM_STASHED | (1 + n));
            k.object(exportCrate, "Search").expectMessage("The crate has " + (1 + n) + " bananas stashed inside. There is also some rum stashed in here too.");
            WorldObject other = k.object(TREE_FULL, TREE_B.getX(), TREE_B.getY(), 0);
            for (int i = 0; i < 9 - n; i++) k.object(current(other), "Pick");
            k.expectItem(BANANA, 9 - n).give(BANANA, 1);
            k.use(BANANA, exportCrate).expectMessage("You fill the crate with bananas.").expectItem(BANANA, 1).expectStage(STARTED, EMPLOYED | RUM_STASHED | 10);
            k.object(exportCrate, "Fill").expectMessage("The crate is already full.").expectItem(BANANA, 1);
            k.object(exportCrate, "Search").expectMessage("The crate is filled with bananas. There is also some rum stashed in here too.");
            int before = treeBananas(tree); k.tick(REGROW_TICKS);
            k.check(before < 5 && treeBananas(tree) == before + 1 && current(tree).getId() == TREE_FULL + 5 - treeBananas(tree),
                    "a picked tree grows one banana back per " + REGROW_TICKS + " ticks: " + before + " -> " + treeBananas(tree) + ", drawn as " + current(tree).getId());

            // ---- E6: the payment goes into the money pouch (wiki "Money pouch"), the crate shipped with the rum ------------------
            // setup: a pouch with room for only 10 coins and a full backpack without coins - the other 20 have nowhere to go,
            // so nothing moves (no partial credit)
            k.take(COINS).take(BANANA).fill(0);
            k.p().setMoneyPouchValue(Integer.MAX_VALUE - 10);
            k.talk(luthas).expectTranscript("me: I've filled a crate with bananas.", "npc: Well done, here's your payment.").expectMessage(NO_ROOM)
                    .expectNoDialogue().expectStage(STARTED, EMPLOYED | RUM_STASHED | 10).expectItem(COINS, 0)
                    .check(k.p().getMoneyPouchValue() == Integer.MAX_VALUE - 10, "the pouch is unchanged, got " + k.p().getMoneyPouchValue());
            k.p().setMoneyPouchValue(0);
            k.unfill().give(COINS, 110).fill(0);                                                   // a full backpack: the pay still arrives, in the pouch
            k.expectFails("the rum shipped before Luthas pays", () -> k.expectStage(STARTED, EMPLOYED | RUM_SHIPPED));
            k.talk(luthas).expectMenu("Will you pay me for another crate full?", "Thank you, I'll be on my way.", "So where are these bananas going to be delivered to?", "That customs officer is annoying isn't she?")
                    .expectItem(COINS, 110).check(k.p().getMoneyPouchValue() == 30, "Luthas' 30 coins went into the money pouch, got " + k.p().getMoneyPouchValue())
                    .expectStage(STARTED, EMPLOYED | RUM_SHIPPED)
                    .choose("Will you pay me for another crate full?").dialogue().expectLine("there is another empty crate in its place.");
            expectPouchShown(k, 30);                                                                // the counter under the backpack shows the pay
            k.expectFails("the client's counter shows 31", () -> expectPouchShown(k, 31));
            k.unfill().object(exportCrate, "Search").expectMessage("The crate is completely empty.");
            k.relog();

            // ---- G: rum that leaves Karamja any other way breaks (the ferry's customs owner confiscates its own) --------------
            k.give(RUM, 1).at(3027, 3218, 0).tick(2).expectItem(RUM, 0).expectMessage("Your Karamjan rum gets broken and spilled.");
            rumStaysOnKaramja(k);

            // ---- E7: the customs officer's ferry back to Port Sarim (nothing to confiscate; the fare comes out of the pouch) -----
            k.at(2952, 3147, 0).npc(customs, "Travel (Port Sarim)").expectMenu("Pay 30 coins", "Cancel").choose("Pay 30 coins").tick(3)
                    .check(k.p().getX() == 3027 && k.p().getY() == 3216, "the ferry landed at Port Sarim, at " + k.p()).expectItem(COINS, 110)
                    .check(k.p().getMoneyPouchValue() == 0, "the fare was paid from the pouch first");

            // ---- E8: Wydin's job: no apron, the free apron at Gerrant's, hired, the door with the apron carried then worn ---------
            doorFromShop(k, door).expectLine("Hey, you can't go in there.").cont().expectMenu("Well, can I get a job here?", "Sorry, I didn't realise.")
                    .choose("Well, can I get a job here?").dialogue()
                    .expectTranscript("me: Well, can I get a job here?", "npc: Well, you're keen, I'll give you that.", "me: No, I haven't.")
                    .expectLine("I'm sure that I've seen a spare one over in Gerrant's fish store somewhere.").expectStage(STARTED, EMPLOYED | RUM_SHIPPED);
            k.check(k.p().matches(DOOR_OUTSIDE), "still in the shop");
            k.at(3016, 3228, 0).check(k.floorItem(WHITE_APRON).getTile().matches(GERRANT_APRON) && k.floorItem(WHITE_APRON).getOwner() == null,
                    "Gerrant's apron lies on its public world spawn at 3016,3229");
            k.give(WHITE_APRON, 1).tryPickup(WHITE_APRON).expectMessage("You already have one of those.").expectItem(WHITE_APRON, 1);
            k.take(WHITE_APRON).at(3016, 3228, 0).pickup(WHITE_APRON).expectMessage("You take an apron. It feels freshly starched and smells of laundry.");
            k.talk(wydin).expectMenu("Yes please.", "No, thank you.", "What can you recommend?", "Can I get a job here?")
                    .choose("What can you recommend?").dialogue("I don't like the sound of that.").expectLine("It's called a banana.");
            // the Quick guide's order: wear the apron, try the door, "Well, can I get a job here?"
            k.item(WHITE_APRON, "Wear").expectWorn(WHITE_APRON);
            doorFromShop(k, door).expectLine("Hey, you can't go in there.").cont().choose("Well, can I get a job here?").dialogue()
                    .expectTranscript("me: Well, can I get a job here?", "npc: Well, you're keen", "me: Yes, I have one right here.",
                            "npc: Wow - you are well prepared! You're hired. Go through to the back and tidy up for me, please.").expectStage(STARTED, EMPLOYED | RUM_SHIPPED | HIRED);
            k.check(k.p().matches(DOOR_OUTSIDE), "hiring does not move the player");
            k.worn(WHITE_APRON, "Remove").expectNotWorn(WHITE_APRON).expectItem(WHITE_APRON, 1);
            doorFromShop(k, door).expectTranscript("npc: Can you put your white apron on before going in there, please?").dialogue();
            k.check(k.p().matches(DOOR_OUTSIDE), "an apron in the backpack does not open the door");
            k.item(WHITE_APRON, "Wear").expectWorn(WHITE_APRON);
            doorFromShop(k, door).tick(2).check(k.p().matches(DOOR_INSIDE), "hired and wearing the apron: through to the back room, at " + k.p());
            k.relog();

            // ---- E9: the banana crate gives the rum back (full backpack: on the floor) ----------------------------------------------
            k.fill(0).object(bananaCrate, "Search").expectChat("There are a lot of bananas in the crate.", "You find your bottle of rum in amongst the bananas.", "The karamjan rum falls to the floor.")
                    .expectMenu("Yes.", "No.").choose("Yes.").expectMessage(NO_ROOM).expectStage(STARTED, EMPLOYED | HIRED);
            k.unfill().pickup(RUM).expectItem(RUM, 1);
            k.object(bananaCrate, "Search").expectNoChat("You find your bottle of rum").choose("Yes.").expectItem(BANANA, 1);
            k.object(door, "Open").tick(2).check(k.p().matches(DOOR_OUTSIDE), "the back room is left through the same door, at " + k.p());
            k.talk(wydin).expectTranscript("npc: Is it nice and tidy round the back now?").choose("Yes, are you going to pay me yet?").dialogue().expectLine("Umm... No, not yet.");
            k.relog();

            // ---- E10: the rum to Frank for Hector's key (a vetoed hand-over changes nothing) -------------------------------------
            k.vetoDeletes(() -> k.talk(frank));
            k.expectStage(STARTED, EMPLOYED | HIRED).expectItem(RUM, 1).expectItem(CHEST_KEY, 0);
            k.expectFails("stage 2 before the rum reaches Frank", () -> k.expectStage(KEY_GIVEN));
            k.talk(frank).expectTranscript("npc: Arr, Matey!", "npc: Have ye brought some rum from yer ol' mate Frank?", "me: Yes, I've got some.")
                    .expectLine("Hector were killed along with many of the crew").expectFace(1189).expectItem(RUM, 0).expectItem(CHEST_KEY, 1)
                    .respond(1189, 20, -1).dialogue().expectLine("This be Hector's key.").expectMenu("Ok thanks, I'll go and get it.", "So why didn't you ever get it?")
                    .expectStage(KEY_GIVEN, EMPLOYED | HIRED).expectItem(RUM, 0).expectItem(CHEST_KEY, 1)
                    .choose("Ok thanks, I'll go and get it.").dialogue().expectTranscript("me: Ok thanks, I'll go and get it.").expectNoDialogue();
            // the X gives nothing before Hector's chest is opened (wiki: "prior to obtaining the pirate message" only the flowers line)
            k.at(X_SPOT).item(SPADE, "Dig").expectMessage("It seems a shame to dig up these nice flowers for no reason.").expectStage(KEY_GIVEN, EMPLOYED | HIRED)
                    .check(Native950QuestKills.find(k.p(), q, GARDENER_TAG) == null, "no gardener rises before the message is found").expectItem(CASKET, 0);
            // Frank has his first bottle: a second rum can no longer be smuggled (wiki Karamjan rum, "Smuggling Karamjan rum")
            k.give(RUM, 1).use(RUM, exportCrate).expectMessage(NO_NEED_TO_SMUGGLE).expectItem(RUM, 1).expectStage(KEY_GIVEN, EMPLOYED | HIRED).take(RUM);
            k.relog();
            k.take(CHEST_KEY).fill(0);
            k.talk(frank).expectLine("I seem to have lost my chest key...").expectFace(1189).respond(1189, 20, -1).expectMessage("The chest key falls to the floor.")
                    .expectMenu("Arr!", "Do you have anything for trade?").choose(2).dialogue().expectNoDialogue();
            k.unfill().pickup(CHEST_KEY).expectItem(CHEST_KEY, 1);
            k.talk(frank).expectMenu("Arr!", "Do you have anything for trade?").choose(2).dialogue().expectItem(CHEST_KEY, 1);   // no second key while one is held

            // ---- E11: Hector's chest upstairs in the Blue Moon Inn, the message -------------------------------------------------
            k.object(chest, "Open").expectChat("You unlock the chest.", "All that's in a chest is a message...", "You take the message from the chest.")
                    .expectItem(CHEST_KEY, 0).expectItem(MESSAGE, 1).expectStage(KEY_GIVEN);
            k.object(chest, "Open").expectMessage("The chest is locked.").expectItem(MESSAGE, 1);
            k.item(MESSAGE, "Read").expectFace(1186).expectLine(MESSAGE_TEXT).dialogue().expectStage(MESSAGE_READ, EMPLOYED | HIRED);
            k.check(q.journal(k.p()).contains("Saradomin faces the X which marks the spot."), "the journal transcribes the message: " + q.journal(k.p()));
            k.relog();

            // ---- E12: Falador Park: the gardener, the kill, the treasure (backpack full: owed, claimed by digging again) -------------
            k.at(X_SPOT.getX() + 3, X_SPOT.getY(), 0).item(MESSAGE, "Dig").expectMessage(NOTHING).expectStage(MESSAGE_READ, EMPLOYED | HIRED);
            Native950World.getInstance().nativeCombat().attach(k.p());
            k.at(X_SPOT).item(MESSAGE, "Dig").expectStage(MESSAGE_READ, EMPLOYED | HIRED | GARDENER_MET);
            NPC gardener = Native950QuestKills.find(k.p(), q, GARDENER_TAG);
            k.check(gardener != null && gardener.getId() == GARDENER, "the angry gardener rose for this player");
            k.check(gardener.getHitpoints() == 15 && gardener.getMaxHitpoints() == 15, "the gardener has the wiki's 150 life points (15 engine), got " + gardener.getHitpoints());
            k.check(gardener.getNextForceTalk() != null && "First moles, now this! Take this, vandal!".equals(gardener.getNextForceTalk().getText()), "the gardener shouts his line");
            k.f.sync(); k.expectVisible(gardener, true);
            Native950QuestTestFixture stranger = k.viewer("ptstranger", X_SPOT.getX(), X_SPOT.getY() + 1, 0);
            k.expectNpcVisible(stranger, gardener, false);
            k.at(X_SPOT).item(MESSAGE, "Dig").expectMessage("I can't dig up anything with him attacking me!").expectItem(CASKET, 0);
            k.giveSkills(Skills.ATTACK, 50, Skills.STRENGTH, 50);                                 // setup: a level-1 fist misses a level-4 gardener for minutes
            k.kill(gardener);
            k.relog().expectStage(MESSAGE_READ, EMPLOYED | HIRED | GARDENER_MET);
            k.fill(0).mark().at(X_SPOT).item(MESSAGE, "Dig").expectChat("You dig a hole in the ground...", "and find a little chest of treasure.")
                    .expectStage(COMPLETE, EMPLOYED | HIRED).expectOwned(CASKET, 0)
                    .expectMessage("You do not have enough room for your reward; it will wait until you make room.")
                    .check(k.groundGainsSinceMark().isEmpty(), "nothing dropped at the player's feet: " + k.groundGainsSinceMark());
            k.expectCompleted(qp, "2 Quest Points<br>One-Eyed Hector's treasure casket (containing 450 coins, an emerald and a gold ring)<br>"
                    + "Ability to work as a menial labourer on a banana plantation (30 coins for each export crate you fill with 10 bananas)" + REWARD_LINES_OWED_SUFFIX);
            k.relog().expectVar(1297, qp + 2);
            k.unfill().at(X_SPOT).item(SPADE, "Dig").expectChat("You dig a hole in the ground...", "and find a little chest of treasure.").expectItem(CASKET, 1)
                    .expectStage(COMPLETE, EMPLOYED | HIRED | Native950QuestRewards.DELIVERED);
            k.item(MESSAGE, "Dig").expectMessage("You have already found the treasure!").expectItem(CASKET, 1);
            k.item(SPADE, "Dig").expectMessage("It seems a shame to dig up these nice flowers for no reason.");
            k.relog();

            // ---- I/J: post-quest: Hector's treasure shown to Frank, the casket (emerald to the floor), the plantation job stays ---
            k.use(CASKET, frank).dialogue().expectTranscript("me: I have the treasure, would you like a share?", "npc: No lad, you got it fair and square.",
                    "npc: You enjoy it. It's what Hector would have wanted.").expectItem(CASKET, 1);
            k.mark().talk(frank).expectMenu("Arr!", "Do you have anything for trade?").choose(2).dialogue().expectNoReward();
            // transcript "Without any additional space in backpack", with no coin stack held: the coins go into the pouch, the
            // ring takes the casket's slot, the emerald falls
            long pouch = k.p().getMoneyPouchValue();
            k.take(COINS).fill(0).item(CASKET, "Open").expectChat("You open the casket, and find One-Eyed Hector's treasure.", "The emerald falls to the floor.")
                    .expectItem(CASKET, 0).expectItem(GOLD_RING, 1).expectItem(COINS, 0)
                    .check(k.p().getMoneyPouchValue() == pouch + 450, "the casket's 450 coins went into the money pouch, got " + (k.p().getMoneyPouchValue() - pouch));
            expectPouchShown(k, pouch + 450);
            k.unfill().pickup(EMERALD).expectItem(EMERALD, 1);
            k.at(2940, 3153, 0).talk(luthas).expectTranscript("npc: Have you completed your task yet?").choose("No, the crate isn't full yet...").dialogue();
            k.expectStage(COMPLETE, EMPLOYED | HIRED | Native950QuestRewards.DELIVERED).expectStatus(2);
            k.check(q.journal(k.p()).get(0).equals("<col=ffcc66>QUEST COMPLETE!</col>"), "complete journal: " + q.journal(k.p()));
            // after the quest the crate refuses a rum; TzHaar no longer destroys one (the quest is over) but it is still Karamja
            k.give(RUM, 1).use(RUM, exportCrate).expectMessage(NO_NEED_TO_SMUGGLE).expectItem(RUM, 1).expectStage(COMPLETE, EMPLOYED | HIRED | Native950QuestRewards.DELIVERED);
            passage(k, TZHAAR_IN, 2845, 3171, "Enter").check(tzhaar(k.p().getX(), k.p().getY()), "entered TzHaar, at " + k.p()).expectItem(RUM, 1).expectNoChat(RUM_GONE);
            k.at(3014, 3215, 0).tick(2).expectItem(RUM, 0).expectMessage(RUM_BROKEN);                // a teleport out of TzHaar breaks it
            // Transcript:Redbeard Frank: "Speak about Pieces of Hate" once that quest is complete
            k.setPrerequisitesComplete(PIECES_OF_HATE);                                              // (Frank's two-option menu above had no such row)
            k.talk(frank).expectMenu("Arr!", "Do you have anything for trade?", "Speak about Pieces of Hate").choose("Speak about Pieces of Hate").dialogue()
                    .expectTranscript("npc: Arrr ye really left me out of all that?", "npc: Did ye not be thinking I would have liked to take me knife to Rabid Jack's throat?")
                    .expectMenu("Sorry, I forgot.", "We already had enough people.", "It wasn't my fault!", "Blame Raven").choose("Blame Raven").dialogue()
                    .expectTranscript("npc: What do ye think I am? An idiot? If I blame him he'll put me on his list!", "me: Oh gods!", "npc: I'm too ginger to die!",
                            "npc: Arrr but there be no point in holding a grudge o'er this.", "npc: Was it at least a glorious battle?",
                            "me: It was very strange, there was 'rum' involved and kittens all over the place.", "npc: Kittens?", "me: Yeah I'm not sure I get it either.",
                            "npc: Strange tales indeed.", "npc: Go on, be off with ya. I've got pirating to be doing.", "me: See you around cap'n.").expectNoDialogue();

            // ---- K: malformed saved rows --------------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{COMPLETE + 1, 0}, new int[]{STARTED, EMPLOYED | 11}, new int[]{STARTED, RUM_STASHED}, new int[]{COMPLETE, GARDENER_MET},
                    new int[]{0, EMPLOYED}, new int[]{STARTED, 1 << 9});
            k.summary("the Karamja map (no walk step crosses its edge; caves and TzHaar inside), pre-quest refusals, Frank's Arr!/trade/Not Right Now/requirement gate/Accept, "
                    + "no dig at the X just after Accept, "
                    + "Tobias and customs ferries, Zembo's store, 10 picked bananas (tree forms 2073-2078, stale form, regrowth), Luthas' job, no pay for a part-filled crate, "
                    + "the pay into the money pouch (full pouch + full backpack refused; the client's pouch counter checked on the wire), rum stashed (a second bottle refused and kept) "
                    + "and shipped, the rum breaking off Karamja and kept on it "
                    + "(walks, ladder, the volcano's rocks and rope; teleport from the volcano breaks it, TzHaar destroys it during the quest; real lodestone teleports: "
                    + "Musa Point -> Karamja keeps it, Karamja -> Port Sarim breaks it, Port Sarim -> Falador keeps it), "
                    + "Gerrant's apron, Wydin's job and door (apron carried vs worn), the rum from the banana crate (floor), Frank's key (veto, lost key to the floor), "
                    + "no dig before Hector's chest, no second smuggle after Frank's bottle, Hector's chest, the message read, the private gardener fought, "
                    + "completion owed then claimed by digging, " + qp + " -> " + (qp + 2) + " QP, the casket (coins to the pouch, emerald to the floor), post-quest lines "
                    + "(no smuggling, TzHaar keeps the rum then a teleport breaks it, Pieces of Hate), 6 malformed rows");
        });
    }

    /*
     * Item boxes (1189) are continued with respond(1189, 20, -1): the kit's cont() expects 1189:15 and dialogue() stops at
     * an item box (Native950QuestAcceptanceKit.java:641, :654), while the client and the fixture answer 1189:20.
     */

    /**
     * The money-pouch counter on the wire: the last container-623 UPDATE_INV_FULL the client was sent is exactly
     * {@link Native950MoneyPouchUi#counterPacket}{@code (total)} (sent by {@code Native950Interactions.observeMoneyPouch}).
     */
    static Native950QuestAcceptanceKit expectPouchShown(Native950QuestAcceptanceKit k, long total) {
        k.tick(1);
        byte[] want = Native950MoneyPouchUi.counterPacket(total).payload(), got = null;
        for (int i = k.f.frames.size() - 1; i >= 0 && got == null; i--) {
            Native950QuestTestFixture.Frame fr = k.f.frames.get(i);
            if (fr.kind == com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.UPDATE_INV_FULL && fr.body.length >= 2
                    && ((fr.body[0] & 255) << 8 | (fr.body[1] & 255)) == Native950MoneyPouchUi.CONTAINER) got = fr.body;
        }
        return k.check(java.util.Arrays.equals(want, got), "the client's money-pouch counter (container 623) shows " + total
                + ", last sent " + (got == null ? "nothing" : java.util.Arrays.toString(got)));
    }

    /** Luthas with a crate that is not full yet: his reminder menu, no coins (backpack or pouch), nothing shipped. */
    static void notPaidYet(Native950QuestAcceptanceKit k, NPC luthas, int flags) {
        long money = k.f.amount(COINS) + (long) k.p().getMoneyPouchValue();
        k.talk(luthas).expectTranscript("npc: Have you completed your task yet?")
                .expectMenu("What did I have to do again?", "No, the crate isn't full yet...", "So where are these bananas going to be delivered to?", "That customs officer is annoying isn't she?")
                .choose("No, the crate isn't full yet...").dialogue().expectTranscript("me: No, the crate isn't full yet...", "npc: Well come back when it is.").expectNoDialogue()
                .expectStage(STARTED, flags).check(k.f.amount(COINS) + (long) k.p().getMoneyPouchValue() == money, "Luthas paid nothing for " + bananas(flags) + " banana(s)");
    }

    /**
     * Round-1 verifier findings, through real walks and object clicks: walking and climbing about Karamja keep a Karamjan rum
     * (west Brimhaven, its north shore, the Herblore Habitat, a ladder, the volcano's rocks and rope); under the volcano is
     * Karamja too, so a teleport out of it breaks the rum; entering TzHaar during the quest destroys it; a rum held in
     * Rimmington (off the island) is left alone by walks and stairs.
     */
    static void rumStaysOnKaramja(Native950QuestAcceptanceKit k) {
        k.at(2745, 3176, 0).give(RUM, 1);
        walkKeeping(k, 2738, 3176);                                                              // west of the old x=2740 box edge
        k.at(2741, 3160, 0); walkKeeping(k, 2735, 3160);                                        // Brimhaven's wandering warriors
        k.at(2772, 3222, 0); walkKeeping(k, 2764, 3243);                                        // Brimhaven's north shore
        k.at(2970, 2908, 0); walkKeeping(k, 2971, 2908);                                        // into the Herblore Habitat
        passage(k, KARAMJA_LADDER, 2766, 3121, "Climb-up").check(k.p().getPlane() == 1, "climbed the ladder, at " + k.p()).expectItem(RUM, 1).expectNoChat(RUM_BROKEN);
        passage(k, VOLCANO_ROCKS, 2856, 3168, "Climb-down").check(k.p().getY() > 6400, "under the volcano, at " + k.p()).expectItem(RUM, 1).expectNoChat(RUM_BROKEN);
        passage(k, VOLCANO_ROPE, 2856, 9569, "Climb").check(k.p().getY() < 6400, "up the rope again, at " + k.p()).expectItem(RUM, 1).expectNoChat(RUM_BROKEN);
        passage(k, VOLCANO_ROCKS, 2856, 3168, "Climb-down").check(k.p().getY() > 6400, "under the volcano again, at " + k.p()).expectItem(RUM, 1);
        k.at(3014, 3215, 0).tick(2).expectItem(RUM, 0).expectMessage(RUM_BROKEN);                // teleported out from under the volcano
        k.at(2845, 3173, 0).give(RUM, 1);
        passage(k, TZHAAR_IN, 2845, 3171, "Enter").check(tzhaar(k.p().getX(), k.p().getY()), "entered TzHaar, at " + k.p()).expectItem(RUM, 0).expectMessage(RUM_GONE);
        passage(k, TZHAAR_OUT, 4666, 5057, "Exit").check(karamja(k.p().getX(), k.p().getY(), k.p().getPlane()) && k.p().getY() < 4000, "left TzHaar for the volcano, at " + k.p());
        // real lodestone teleports (Home 1465:34 -> 1092): off the island breaks the rum; the rule is "a jump from Karamja to a
        // tile off it", so a teleport that stays on Karamja (Musa Point -> the Karamja lodestone) and one that starts in Port
        // Sarim (the rum from Wydin's crate) keep it - the documented limitation (round-2 finding)
        k.at(2952, 3147, 0).give(RUM, 1);
        lodestone(k, "Karamja").expectItem(RUM, 1).expectNoChat(RUM_BROKEN);
        lodestone(k, "Port Sarim").expectItem(RUM, 0).expectMessage(RUM_BROKEN);
        k.give(RUM, 1); lodestone(k, "Falador").expectItem(RUM, 1).expectNoChat(RUM_BROKEN).take(RUM);
        k.at(2940, 3212, 0).give(RUM, 1); walkKeeping(k, 2940, 3219);                          // Rimmington, off the island
        passage(k, RIMMINGTON_STAIRS, 2943, 3204, "Climb up").check(k.p().getPlane() == 1, "up Rimmington's stairs, at " + k.p()).expectItem(RUM, 1).expectNoChat(RUM_BROKEN);
        k.take(RUM);
    }
    /** A real lodestone teleport: Home (1465:34) opens the network 1092, the destination's button starts the HomeTeleport. */
    static Native950QuestAcceptanceKit lodestone(Native950QuestAcceptanceKit k, String name) {
        Native950Lodestones.Destination to = null;
        for (Native950Lodestones.Destination d : Native950Lodestones.destinations()) if (d.name.equals(name)) to = d;
        k.check(to != null, "a lodestone named " + name);
        k.button(1465, 34, 1, -1, -1).button(Native950Lodestones.INTERFACE, to.component, 1, -1, -1);
        for (int i = 0; i < 40 && k.p().getActionManager().hasSkillWorking(); i++) k.tick(1);
        return k.tick(2).check(k.p().matches(to.arrival()), "the " + name + " lodestone landed at " + to.arrival() + ", at " + k.p());
    }
    /**
     * A plane-0 passage clicked through the kit, then the wall-clock {@code Player.lock} of {@code useStairs} is waited out
     * (QUEST-TESTING gotcha 1) so the rum rule's player tick has run before anything is asserted.
     */
    static Native950QuestAcceptanceKit passage(Native950QuestAcceptanceKit k, int id, int x, int y, String option) {
        k.object(k.object(id, x, y, 0), option);
        for (int i = 0; i < 60 && k.p().isLocked(); i++) try { Thread.sleep(100); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        return k.check(!k.p().isLocked(), "the " + option + " lock ended").tick(2);
    }
    static void walkKeeping(Native950QuestAcceptanceKit k, int x, int y) {
        k.walkTo(x, y).tick(2).check(k.p().getX() == x && k.p().getY() == y, "walked to " + x + "," + y + ", at " + k.p()).expectItem(RUM, 1).expectNoChat(RUM_BROKEN);
    }

    /** Walkable tiles on Karamja (incl. Crandor) and off it, from the 950 map's walkable components (IslandProbe). */
    static final int[][] ON_KARAMJA = {{2772, 3222}, {2952, 3147}, {2738, 3176}, {2735, 3160}, {2764, 3243}, {2971, 2908}, {2852, 2955}, {2759, 2973}, {2757, 2916},
            {2889, 3090}, {2945, 3034}, {2945, 2887}, {2690, 3204}, {2817, 3078}, {2814, 3266}},
            OFF_KARAMJA = {{2968, 3206}, {2945, 3196}, {2940, 3219}, {2995, 3115}, {3027, 3216}, {2624, 3071}, {2624, 2944}, {2757, 3279}, {2919, 3291}, {3054, 2867}, {2890, 3325}};
    /** Arrival tiles of the passages into Karamja's underground and TzHaar (object-navigation-950.tsv), {x, y, plane}. */
    static final int[][] ARRIVALS = {{2856, 9570, 0}, {2834, 9657, 0}, {2805, 9589, 3}, {2710, 9563, 0}, {4667, 5059, 0}};

    /**
     * {@link Native950QPiratesTreasure#karamja} against the 950 map: no walk step on plane 0 of Karamja and the seas around it
     * (x 2624-3071, y 2816-3391) changes the answer, every tile a player can walk to from the underground and TzHaar arrivals
     * is Karamja, and the named tiles are floor on the side they belong to.
     */
    static void islandCheck(Native950QuestAcceptanceKit k) {
        int x0 = 2624, y0 = 2816, x1 = 3071, y1 = 3391;
        for (int rx = x0 >> 6; rx <= x1 >> 6; rx++) for (int ry = y0 >> 6; ry <= y1 >> 6; ry++) World.getRegion((rx << 8) | ry, true);
        for (int[] b : UNDERGROUND) for (int rx = (b[0] >> 6) - 1; rx <= (b[2] >> 6) + 1; rx++) for (int ry = (b[1] >> 6) - 1; ry <= (b[3] >> 6) + 1; ry++) World.getRegion((rx << 8) | ry, true);
        long steps = 0; int crossings = 0; String first = "";
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) {
            boolean here = karamja(x, y, 0);
            for (int[] e : new int[][]{{1, 0}, {0, 1}}) {
                int nx = x + e[0], ny = y + e[1];
                if (nx > x1 || ny > y1 || !World.checkWalkStep(0, x, y, e[0], e[1], 1) && !World.checkWalkStep(0, nx, ny, -e[0], -e[1], 1)) continue;
                steps++;
                if (here != karamja(nx, ny, 0) && crossings++ == 0) first = x + "," + y + " <-> " + nx + "," + ny;
            }
        }
        k.check(steps > 100000 && crossings == 0, "no walk step crosses Karamja's edge: " + steps + " steps, " + crossings + " crossings " + first);
        for (int[] a : ARRIVALS) {
            java.util.Set<Long> seen = new java.util.HashSet<>(); java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
            q.add(a); seen.add(((long) a[0] << 20) | a[1]); String outside = null;
            while (!q.isEmpty()) {
                int[] t = q.poll();
                if (outside == null && !karamja(t[0], t[1], a[2])) outside = t[0] + "," + t[1];
                for (int[] e : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int nx = t[0] + e[0], ny = t[1] + e[1];
                    if (World.checkWalkStep(a[2], t[0], t[1], e[0], e[1], 1) && seen.add(((long) nx << 20) | ny)) q.add(new int[]{nx, ny});
                }
            }
            k.check(seen.size() > 20 && outside == null, "every tile walkable from the arrival " + a[0] + "," + a[1] + "," + a[2] + " (" + seen.size() + ") is Karamja"
                    + (outside == null ? "" : ", not " + outside));
        }
        for (int[] t : ON_KARAMJA) k.check(World.isFloorFree(0, t[0], t[1], 1) && karamja(t[0], t[1], 0), t[0] + "," + t[1] + " is Karamja floor");
        for (int[] t : OFF_KARAMJA) k.check(World.isFloorFree(0, t[0], t[1], 1) && !karamja(t[0], t[1], 0), t[0] + "," + t[1] + " is floor off Karamja");
        String[][] names = {{"" + KARAMJA_LADDER, "Ladder"}, {"" + VOLCANO_ROCKS, "Rocks"}, {"" + VOLCANO_ROPE, "Climbing rope"}, {"" + TZHAAR_IN, "TzHaar City"},
                {"" + TZHAAR_OUT, "TzHaar City"}, {"" + RIMMINGTON_STAIRS, "Staircase"}};
        for (String[] n : names) k.check(n[1].equals(ObjectDefinitions.getObjectDefinitions(Integer.parseInt(n[0])).name), "object " + n[0] + " is a " + n[1]);
    }

    /** The object standing on {@code o}'s tile in its slot now (a picked tree is a spawned form). */
    static WorldObject current(WorldObject o) { return World.getObjectWithType(new WorldTile(o.getX(), o.getY(), o.getPlane()), o.getType()); }

    /**
     * Wydin's back-room door clicked from the shop side. The kit's object() stands on the first free tile it finds, which
     * for this wall door is inside the back room; so the player walks (a real ground click) to the shop-side tile and the
     * encrypted Open is sent from there, decoded and checked like the kit's own object clicks.
     */
    static Native950QuestAcceptanceKit doorFromShop(Native950QuestAcceptanceKit k, WorldObject door) {
        k.at(3015, 3205, 0).walkTo(DOOR_OUTSIDE.getX(), DOOR_OUTSIDE.getY());
        k.f.objectClick(door, 1, BACK_DOOR);
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.ObjectAction && ((Native950Actions.ObjectAction) a).option() == 1 && ((Native950Actions.ObjectAction) a).objectId() == BACK_DOOR,
                "the door click decodes as Open on " + BACK_DOOR + ", got " + a);
        return k.tick(3);
    }
}
