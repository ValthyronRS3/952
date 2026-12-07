package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;

import static com.rs.game.player.client.Native950QDoricsTaskIII.*;

/**
 * Doric's Task III end to end through encrypted inputs: decline, unmet Task II, Accept, generals' order,
 * bought weapons refused, smithed +1s accepted, and the generals' reward - with a relog after each
 * signature stage.
 */
public final class Native950QDoricsTaskIIIAcceptance {
    static final String REWARD = "750 Smithing XP<br>2,250 charges on the Gofannon amulet<br>No Quest Points";

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Doric's Task III (miniquest)", KEY, DORIC_TILE, k -> {
            Native950QDoricsTaskIII q = (Native950QDoricsTaskIII) Native950QuestRegistry.implementation(KEY);
            k.check(q != null, "the real Doric's Task III module is registered");
            k.liveWorld(DORIC_TILE, ANVIL_TILE, GENERALS_TILE);
            NPC doric = k.npc(DORIC, DORIC_TILE), bentnoze = k.npc(BENTNOZE, GENERALS_TILE);
            WorldObject anvil = k.object(78040, ANVIL_TILE.getX(), ANVIL_TILE.getY(), 0);

            // ---- unmet Task II (gates Doric's claim) / decline ---------------------------------------------
            // Task III only claims Doric after Task II is complete, so the unmet-prereq case cannot open the
            // quest overview through Talk to; assert the registry refusal instead.
            k.level(Skills.SMITHING, SMITHING_LEVEL);
            k.check(Native950QuestRequirements.refusalFor(k.p(), KEY) != null, "Task II requirement is unmet before meetRequirements");
            k.check(!Native950QuestRegistry.start(k.p(), KEY), "start refuses without Task II");
            k.expectStage(0);

            k.meetRequirements();
            k.talk(doric, "Do you have any more Smithing tasks for me?", "Not Right Now")
                    .expectLine("Oh, well if you change your mind let me know.").expectStage(0);

            // ---- accept ------------------------------------------------------------------------------------
            k.talk(doric, "Do you have any more Smithing tasks for me?", "Accept Quest")
                    .expectLine("Remember - good customer service!")
                    .expectLine("Goblin Village")
                    .expectStage(STARTED).expectVarbit(QUEST_VARBIT, STARTED);
            k.relog().expectStage(STARTED).expectVarbit(QUEST_VARBIT, STARTED);

            // ---- take the order from the generals ----------------------------------------------------------
            k.talk(bentnoze, "Ask about Doric's Tasks", "No.")
                    .expectLine("I hear you wanted some weapons from Doric?")
                    .expectLine("mithril longsword +1")
                    .expectLine("mithril warhammer +1")
                    .expectStage(ORDERED).expectVarbit(QUEST_VARBIT, ORDERED)
                    .expectOwned(TASK_LIST, 1);
            k.relog().expectStage(ORDERED).expectOwned(TASK_LIST, 1);

            // ---- bought weapons are refused; smithed ones count --------------------------------------------
            k.give(LONGSWORD_PLUS, 1);
            k.give(WARHAMMER_PLUS, 1);
            k.talk(bentnoze, "Ask about Doric's Tasks", "No.")
                    .expectLine("These don't look like the ones we wanted.")
                    .expectLine("mithril longsword +1: 1")
                    .expectStage(ORDERED);

            Native950QDoricsTaskIII.noteSmithed(k.p(), anvil, LONGSWORD_PLUS);
            Native950QDoricsTaskIII.noteSmithed(k.p(), anvil, WARHAMMER_PLUS);
            k.check(q.bothSmithed(k.p()), "both +1 weapons flagged on the production hook");

            // ---- deliver and finish ------------------------------------------------------------------------
            int qp = k.questPoints();
            double before = k.p().getSkills().getXp(Skills.SMITHING);
            k.talk(bentnoze, "Ask about Doric's Tasks", "No.")
                    .expectLine("Yes I have them right here.")
                    .expectLine("useless junk as reward")
                    .expectCompleted(qp, REWARD)
                    .expectStage(COMPLETE).expectVarbit(QUEST_VARBIT, COMPLETE)
                    .expectOwned(LONGSWORD_PLUS, 0).expectOwned(WARHAMMER_PLUS, 0).expectOwned(TASK_LIST, 0);
            k.check(k.p().getSkills().getXp(Skills.SMITHING) >= before + 750, "750 Smithing XP was granted");
            k.relog().expectStage(COMPLETE).expectVarbit(QUEST_VARBIT, COMPLETE);

            // ---- malformed row -----------------------------------------------------------------------------
            k.stage(STARTED, LONGSWORD);
            k.check(!q.valid(k.p()), "smith flags before ORDERED are not a legal row");
        });
    }
}
