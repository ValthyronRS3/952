package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;

import static com.rs.game.player.client.Native950QDoricsTaskIV.*;

/**
 * Doric's Task IV end to end: unmet Task III, decline, Accept, burial-set production hook, Suak reward -
 * with a relog after each signature stage.
 */
public final class Native950QDoricsTaskIVAcceptance {
    static final String REWARD = "1,500 Smithing XP<br>4,500 charges on the Gofannon amulet<br>No Quest Points";

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Doric's Task IV (miniquest)", KEY, DORIC_TILE, k -> {
            Native950QDoricsTaskIV q = (Native950QDoricsTaskIV) Native950QuestRegistry.implementation(KEY);
            k.check(q != null, "the real Doric's Task IV module is registered");
            k.liveWorld(DORIC_TILE, SUAK_TILE, BURIAL_ANVIL_TILE);
            NPC doric = k.npc(DORIC, DORIC_TILE), suak = k.npc(SUAK, SUAK_TILE);
            // Burial anvils are multi/rotated in the live map; construct a named Burial Anvil for the smithing hook.
            WorldObject burial = new WorldObject(BURIAL_ANVIL, 10, 0, BURIAL_ANVIL_TILE);

            // ---- unmet Task III (gates Doric's claim) / decline --------------------------------------------
            k.level(Skills.SMITHING, SMITHING_LEVEL);
            k.check(Native950QuestRequirements.refusalFor(k.p(), KEY) != null, "Task III requirement is unmet before meetRequirements");
            k.check(!Native950QuestRegistry.start(k.p(), KEY), "start refuses without Task III");
            k.expectStage(0);

            k.meetRequirements();
            k.talk(doric, "Do you have any more Smithing tasks for me?", "Not Right Now")
                    .expectLine("Oh, well if you change your mind let me know.").expectStage(0);

            // ---- accept ------------------------------------------------------------------------------------
            k.talk(doric, "Do you have any more Smithing tasks for me?", "Accept Quest")
                    .expectLine("I'm glad.")
                    .expectLine("adamant burial armour")
                    .expectLine("Suak")
                    .expectStage(STARTED).expectVarbit(QUEST_VARBIT, STARTED)
                    .expectOwned(TASK_LIST, 1);
            k.relog().expectStage(STARTED).expectVarbit(QUEST_VARBIT, STARTED).expectOwned(TASK_LIST, 1);

            // ---- Suak before the set is made ---------------------------------------------------------------
            k.talk(suak, "Ask about Doric's Tasks", "How can I make burial armour?")
                    .expectLine("You still need to make an adamant burial armour set")
                    .expectLine("burial armour set at burial anvil")
                    .expectLine("Suak does not like the lazy smith.")
                    .expectStage(STARTED);

            // ---- individual burial piece does not count; set does ----------------------------------------
            Native950QDoricsTaskIV.noteSmithed(k.p(), burial, 44993); // adamant burial full helm
            k.check(q.stage(k.p()) == STARTED, "individual burial pieces do not advance the task");
            Native950QDoricsTaskIV.noteSmithed(k.p(), burial, BURIAL_SET);
            k.check(q.stage(k.p()) == READY, "adamant burial set advances to READY");
            k.relog().expectStage(READY).expectVarbit(QUEST_VARBIT, READY);

            // ---- finish with Suak --------------------------------------------------------------------------
            int qp = k.questPoints();
            double before = k.p().getSkills().getXp(Skills.SMITHING);
            k.talk(suak, "Ask about Doric's Tasks")
                    .expectLine("I've made the burial armour set you wanted")
                    .expectLine("honour dead and learn to smith")
                    .expectCompleted(qp, REWARD)
                    .expectStage(COMPLETE).expectVarbit(QUEST_VARBIT, COMPLETE);
            k.check(k.p().getSkills().getXp(Skills.SMITHING) >= before + 1500, "1,500 Smithing XP was granted");
            k.relog().expectStage(COMPLETE).expectVarbit(QUEST_VARBIT, COMPLETE);
        });
    }
}
