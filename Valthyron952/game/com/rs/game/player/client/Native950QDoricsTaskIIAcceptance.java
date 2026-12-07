package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;

import static com.rs.game.player.client.Native950QDoricsTaskII.*;

/**
 * Doric's Task II end to end through encrypted inputs: decline, unmet Death Plateau, Accept, smith-count tracking,
 * Denulth refusing bought chainbodies, delivery + Guard cutscene, Doric's lesson, Doric's anvil cannon part,
 * roof Repair, and Denulth's reward - with a relog after each signature stage.
 */
public final class Native950QDoricsTaskIIAcceptance {
    static final String REWARD = "500 Smithing XP<br>1,500 charges on the Gofannon amulet<br>No Quest Points";

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Doric's Task II (miniquest)", KEY, DORIC_TILE, k -> {
            Native950QDoricsTaskII q = (Native950QDoricsTaskII) Native950QuestRegistry.implementation(KEY);
            k.check(q != null, "the real Doric's Task II module is registered");
            k.liveWorld(DORIC_TILE, ANVIL_TILE, DENULTH_TILE, CANNON_TILE);
            NPC doric = k.npc(DORIC, DORIC_TILE), denulth = k.npc(DENULTH, DENULTH_TILE);
            WorldObject anvil = k.object(ANVIL, ANVIL_TILE.getX(), ANVIL_TILE.getY(), 0);
            WorldObject cannon = k.object(CANNON_MULTI, CANNON_TILE.getX(), CANNON_TILE.getY(), CANNON_TILE.getPlane());

            // ---- unmet Death Plateau / decline -------------------------------------------------------------
            k.setPrerequisitesComplete(TASK_I_KEY);
            k.level(Skills.SMITHING, SMITHING_LEVEL);
            k.talk(doric, "Do you have any more Smithing tasks for me?", "Accept Quest").expectRequirementRefusal();

            k.meetRequirements();
            k.talk(doric, "Do you have any more Smithing tasks for me?", "Not Right Now")
                    .expectLine("Oh, well if you change your mind let me know.").expectStage(0);

            // ---- accept ------------------------------------------------------------------------------------
            k.talk(doric, "Do you have any more Smithing tasks for me?", "Accept Quest")
                    .expectLine("That's the attitude to have!")
                    .expectLine("2 steel chainbodies")
                    .expectStage(STARTED).expectVarbit(QUEST_VARBIT, STARTED)
                    .expectOwned(TASK_LIST, 1);
            k.relog().expectStage(STARTED).expectVarbit(QUEST_VARBIT, STARTED).expectOwned(TASK_LIST, 1);

            // ---- bought chainbodies are refused; smithed ones count ----------------------------------------
            k.give(STEEL_CHAINBODY, 2);
            k.talk(denulth, "Ask about Doric's Tasks")
                    .expectLine("What's this? We're fighting trolls here!")
                    .expectLine("steel chainbodies: 2").expectStage(STARTED);

            Native950QDoricsTaskII.noteSmithed(k.p(), anvil, STEEL_CHAINBODY);
            Native950QDoricsTaskII.noteSmithed(k.p(), anvil, STEEL_CHAINBODY);
            k.check(q.smithCount(k.p()) == 2, "two steel chainbodies smithed on the production hook");

            // ---- deliver to Denulth + Guard cutscene -------------------------------------------------------
            k.talk(denulth, "Ask about Doric's Tasks")
                    .expectLine("Perfect!")
                    .expectLine("The trolls took out one of our cannons.")
                    .expectLine("Head back to Doric.")
                    .expectStage(AFTER_CHAINS).expectVarbit(QUEST_VARBIT, AFTER_CHAINS)
                    .expectVarbit(CANNON_VARBIT, 1)
                    .expectOwned(STEEL_CHAINBODY, 0);
            k.relog().expectStage(AFTER_CHAINS).expectVarbit(CANNON_VARBIT, 1);

            // ---- Doric teaches the repair ------------------------------------------------------------------
            k.talk(doric, "Do you have any more Smithing tasks for me?")
                    .expectLine("repair a cannon barrel")
                    .expectLine("Make sure to use my anvil")
                    .expectStage(TAUGHT).expectVarbit(QUEST_VARBIT, TAUGHT);
            k.relog().expectStage(TAUGHT);

            // ---- cannon part at Doric's anvil (inventory bronze bars only) ---------------------------------
            k.object(anvil, "Smith").expectMessage("You need 2 bronze bars");
            k.give(BRONZE_BAR, 2);
            k.object(anvil, "Smith")
                    .expectMessage("You smith a cannon part on Doric's anvil.")
                    .expectStage(HAVE_PART).expectOwned(CANNON_PART, 1).expectOwned(BRONZE_BAR, 0);
            k.object(anvil, "Smith").expectLine("You already have a cannon part.");
            k.relog().expectStage(HAVE_PART).expectOwned(CANNON_PART, 1);

            // ---- repair without the part is refused; then repair the roof cannon ---------------------------
            k.take(CANNON_PART);
            k.object(cannon, "Repair").expectMessage("You don't have the correct parts to repair the cannon.");
            k.give(CANNON_PART, 1);
            k.object(cannon, "Repair")
                    .expectMessage("You fix the cannon using the part you made.")
                    .expectOwned(CANNON_PART, 0)
                    .expectVarbit(CANNON_VARBIT, 0);
            k.check(q.repaired(k.p()), "the roof cannon is marked repaired");
            k.relog().expectStage(HAVE_PART).expectVarbit(CANNON_VARBIT, 0);

            // ---- finish with Denulth -----------------------------------------------------------------------
            int qp = k.questPoints();
            double before = k.p().getSkills().getXp(Skills.SMITHING);
            k.talk(denulth, "Ask about Doric's Tasks")
                    .expectLine("Thank you for your assistance with the trolls.")
                    .expectCompleted(qp, REWARD)
                    .expectStage(COMPLETE).expectVarbit(QUEST_VARBIT, COMPLETE);
            k.check(k.p().getSkills().getXp(Skills.SMITHING) >= before + 500, "500 Smithing XP was granted");
            k.relog().expectStage(COMPLETE).expectVarbit(QUEST_VARBIT, COMPLETE).expectVarbit(CANNON_VARBIT, 0);

            // ---- malformed row -----------------------------------------------------------------------------
            k.stage(STARTED, REPAIRED);
            k.check(!q.valid(k.p()), "REPAIRED before HAVE_PART is not a legal row");
        });
    }
}
