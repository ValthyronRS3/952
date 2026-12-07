package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;

import static com.rs.game.player.client.Native950GertrudesCat.*;

/**
 * Gertrude's Cat start to finish through {@link Native950QuestAcceptanceKit}: every check of the 255-line
 * Native950GertrudesCatAcceptance (population, pre-quest lines, Not Right Now, the requirement gate, accept, both boys,
 * the veto, milk, the doogle bush and sardine, wrong/raw items, the jiggling crate with a stale and a wrong form, lost
 * kittens, the reunion, the presents owed with a full backpack, completion, the lamp, post-quest kittens, malformed
 * rows) plus what the kit adds: wire-model stage checks, exact refusal and achievement lines, per-viewer visibility of
 * the stage-gated Fluffs, relog after every stage with items/XP/QP, walk-away and replayed answers, no second reward.
 */
public final class Native950GertrudesCatKitAcceptance {
    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Gertrude's Cat (kit)", QUEST_KEY, Native950GertrudesCat::verifyCacheBindings, new WorldTile(3152, 3410, 0), k -> {
            // ---- A/B: cache pins ran in main(); the five authored NPCs, placed once --------------------------------------
            k.populate(Native950GertrudesCat::populateRegion, 5, GERTRUDE_TILE, SHILOP_TILE, WILOUGH_TILE, HIDEOUT_TILE, HOME_TILE);
            NPC gertrude = k.npc(GERTRUDE, GERTRUDE_TILE), shilop = k.npc(SHILOP, SHILOP_TILE), wilough = k.npc(WILOUGH, WILOUGH_TILE),
                    hideout = k.npc(FLUFFS, HIDEOUT_TILE), home = k.npc(FLUFFS, HOME_TILE);
            WorldObject[] crates = new WorldObject[CRATES.length];
            for (int i = 0; i < crates.length; i++) crates[i] = k.object(CRATES[i][0], CRATES[i][1], CRATES[i][2], 0);
            WorldObject bush = k.object(DOOGLE_BUSH, 3154, 3398, 0);
            k.setPrerequisitesComplete(Native950CooksAssistant.QUEST_KEY, Native950DruidicRitual.QUEST_KEY, Native950VampyreSlayer.QUEST_KEY);
            int qp = k.questPoints();
            k.check(qp == 8, "staged 8 quest points (Cook's 1, Druidic 4, Vampyre 3), got " + qp).expectVar(1297, 8);

            // ---- C: nothing starts by accident; stage-gated Fluffs are not drawn ------------------------------------------
            k.at(3148, 3409, 0).expectVisible(home, false).at(3187, 3414, 1).expectVisible(hideout, false);
            k.mark().talk(shilop).expectTranscript("me: Hello youngster!", "npc: I don't talk to strange old people.", "me: Whatever.").expectStage(0);
            k.talk(gertrude).expectMenu("Accept Quest", "Not Right Now").choose("Not Right Now").dialogue().expectNoDialogue().expectStage(0).expectNoReward();
            // ---- D: the shared requirement gate, then Accept through the real menu ----------------------------------------
            Native950QuestCatalog.Quest q = Native950QuestCatalog.get(QUEST_KEY); q.skills.add(new int[]{Skills.COOKING, 99});
            try { k.talk(gertrude, "Accept Quest").expectRequirementRefusal(); } finally { q.skills.clear(); }
            k.talk(gertrude).walkAway().rawChoose(1).expectRejected().expectStage(0);                // an answer after walking off is refused
            k.talk(gertrude).rawChoose(3).expectRejected().expectStage(0);                           // an unarmed row does nothing
            k.expectFails("stage 1 before Accept", () -> k.expectStage(STARTED));
            k.choose("Accept Quest").expectStage(STARTED).expectStatus(1);
            k.replay().expectRejected().expectStage(STARTED).dialogue().expectNoDialogue();           // the consumed Accept cannot be replayed
            k.relog();

            // ---- stage 1: the boys ----------------------------------------------------------------------------------------
            k.open(gertrude).expectFace(1191).dialogue().expectLine("Hmmm, strange; he should be in Varrock Marketplace.");
            k.talk(shilop).expectMenu("Tell me sonny, or I will inform your mum you are a pair of criminals.", "What will make you tell me?", "Well never mind, it's Fluffs loss.")
                    .choose("Well never mind, it's Fluffs loss.").dialogue().expectStage(STARTED);
            k.mark().talk(wilough, "What will make you tell me?", "Okay then, I'll pay.").expectMessage("You can not afford that.").expectStage(STARTED).expectNoReward();
            k.give(COINS, 150);
            k.vetoDeletes(() -> k.talk(shilop, "What will make you tell me?", "Okay then, I'll pay."));
            k.expectStage(STARTED).expectItem(COINS, 150);                            // a veto keeps both the coins and the stage
            k.talk(shilop, "What will make you tell me?", "Okay then, I'll pay.").expectLine("You give the lad 100 coins.").expectStage(PAID).expectItem(COINS, 50);
            k.relog().take(COINS);

            // ---- stage 2: Fluffs is drawn for this player only; milk ------------------------------------------------------------
            k.at(3148, 3409, 0).expectVisible(home, false).talk(gertrude).expectNoDialogue();
            k.give(MILK, 1).give(DOOGLE_SARDINE, 1).at(3187, 3413, 1).expectVisible(hideout, true);
            Native950QuestTestFixture stranger = k.viewer("kitstranger", 3187, 3412, 1);
            k.expectNpcVisible(stranger, hideout, false);                             // a stage-0 player beside her does not see her
            k.npc(hideout, "Pick-up").expectMessage("Fluffs hisses but clearly wants something - maybe she is thirsty?").expectStage(PAID, SEEN);
            k.npc(hideout, "Stroke").expectMessage("Perhaps Fluffs wants something - food or drink, maybe?");
            k.use(DOOGLE_SARDINE, hideout).expectMessage("Fluffs doesn't seem to be hungry right now.").expectItem(DOOGLE_SARDINE, 1).dialogue();
            int logs = Native950QuestAcceptanceKit.FILLER;
            k.give(logs, 1).use(logs, hideout).expectMessage("Fluffs regards you with disdain.").expectItem(logs, 1).dialogue().take(logs);
            k.expectFails("stage 3 before the milk", () -> k.expectStage(MILKED));
            k.use(MILK, hideout).expectStage(MILKED).expectItem(MILK, 0).expectItem(BUCKET, 1).dialogue();
            k.relog();

            // ---- stage 3: the doogle sardine --------------------------------------------------------------------------------------
            k.at(3148, 3409, 0).open(gertrude).expectFace(1191).dialogue().expectNoDialogue();
            k.object(bush, "Pick-leaf").expectItem(DOOGLE_LEAVES, 1).expectMessage("You pick some doogle leaves.");
            k.give(RAW_SARDINE, 1).use(DOOGLE_LEAVES, RAW_SARDINE).expectItem(DOOGLE_SARDINE, 2).expectItem(RAW_SARDINE, 0).expectItem(DOOGLE_LEAVES, 0)
                    .expectMessage("You rub the doogle leaves over the sardine.");
            k.give(RAW_SARDINE, 1).at(3187, 3413, 1).use(RAW_SARDINE, hideout).dialogue().expectItem(RAW_SARDINE, 1).expectStage(MILKED);
            k.use(DOOGLE_SARDINE, hideout).dialogue();
            int crate = k.flags() & CRATE_MASK;
            k.expectStage(FED, crate).check(crate >= 1 && crate <= 3, "a crate was chosen: " + crate).expectVarbit(CRATE_VARBIT, crate).expectItem(DOOGLE_SARDINE, 1);
            k.npc(hideout, "Pick-up").expectMessage("Fluffs seems afraid to leave.");
            k.relog().expectVarbit(CRATE_VARBIT, crate);

            // ---- stage 4: the kittens (wrong crate, full backpack, stale form, lost kittens, then the find) --------------------------
            WorldObject jiggling = crates[crate - 1], other = crates[crate % 3];
            k.expectForm(jiggling, JIGGLING_CRATE).expectForm(other, CRATE);          // what the client draws, from the wire varbit
            // a crate this client does not draw jiggling, clicked as jiggling from beside it (objectAs stands where a real click is answered)
            k.objectAs(other, 1, JIGGLING_CRATE).check(k.p().getPlane() == other.getPlane(), "the forged click is sent from the crate's plane")
                    .expectRejected().expectItem(KITTENS, 0).expectStage(FED, crate);
            k.fill(0).object(jiggling, "Search").expectItem(KITTENS, 0)
                    .expectMessage("You find three little kittens but you have no space for them in your backpack.").dialogue().unfill();
            k.objectAs(jiggling, 1, CRATE).expectRejected().expectItem(KITTENS, 0);                 // a stale plain-crate click
            k.object(jiggling, "Search").expectItem(KITTENS, 1).expectMessage("You search the crate.").expectStage(FED, 0).expectForm(jiggling, CRATE).dialogue();
            k.take(KITTENS).at(3187, 3413, 1).npc(hideout, "Pick-up");               // lost kittens run back to a crate
            crate = k.flags() & CRATE_MASK; jiggling = crates[crate - 1];
            k.check(crate >= 1, "the kittens hid again: " + crate).expectForm(jiggling, JIGGLING_CRATE).object(jiggling, "Search").dialogue().expectItem(KITTENS, 1);
            k.at(3187, 3413, 1).npc(hideout, "Pick-up").expectMessage("Fluffs looks pitifully towards your backpack.");
            k.use(KITTENS, hideout).expectStage(REUNITED).expectItem(KITTENS, 0).dialogue().expectNoDialogue();
            k.expectVisible(hideout, false).relog().at(3148, 3409, 0).expectVisible(home, true);

            // ---- stage 5: presents need four spaces; the owed flag survives a relog --------------------------------------------------
            k.fill(3).mark().talk(gertrude).expectStage(REUNITED, PRESENTS_OWED).expectItem(CAKE, 0).expectNoReward();
            k.relog().unfill().mark();
            k.talk(gertrude).expectTranscript("me: Hello again. You said something about presents...", "npc: I have no real material possessions but I do have kittens.", "me: You're going to give me a kitten? Thanks.");
            k.expectStage(COMPLETE, 0).expectItem(LAMP, 1).expectItem(CAKE, 1).expectItem(STEW, 1);
            int kittens = 0; for (int id : PET_KITTENS) kittens += k.f.amount(id);
            k.check(kittens == 1, "exactly one pet kitten of a random colour, got " + kittens);
            k.expectCompleted(qp, "1 Quest Point<br>1,525 Cooking XP lamp<br>Chocolate cake<br>Bowl of stew<br>Kitten(!)<br>Ability to raise cats");
            k.item(LAMP, "Rub").expectItem(LAMP, 0).expectXp(Skills.COOKING, COOKING_XP);
            k.relog().check(k.questPoints() == qp + 1, "QP survive the relog").expectVar(1297, qp + 1);

            // ---- J: post-quest, no second completion; kittens cost 100 coins once the first is gone -------------------------------------
            k.at(3148, 3409, 0).mark().talk(gertrude, "Do you have any more kittens?").expectLine("Aren't you still raising that other kitten?").expectNoReward();
            for (int id : PET_KITTENS) k.take(id);
            k.give(COINS, 100).talk(gertrude, "Do you have any more kittens?", "Accept the offered kitten.").expectLine("Indeed I have.");
            int bought = 0; for (int id : PET_KITTENS) bought += k.f.amount(id);
            k.check(bought == 1, "a second kitten, got " + bought).expectItem(COINS, 0).expectStage(COMPLETE).expectStatus(2);

            // ---- K: malformed saves; a real walk closes an open conversation ------------------------------------------------------------
            k.expectMalformedRows(new int[]{7, 0}, new int[]{6, 1}, new int[]{2, 8}, new int[]{4, 4}, new int[]{5, 4});
            k.at(3148, 3409, 0).talk(gertrude).expectMenu("Do you have any more kittens?", "Can you tell me how to look after my cat?");
            k.walkAway().expectNoDialogue();
            k.summary("pre-quest, Not Right Now, requirement gate, Accept, boys + veto, milk, doogle sardine, jiggling crate (varbit 9677) incl. wrong/stale forms and a full backpack, "
                    + "lost kittens, reunion, presents owed across a relog, " + qp + " -> " + (qp + 1) + " QP, Quest Complete 3, lamp, post-quest kittens, 5 malformed rows");
        });
    }
}
