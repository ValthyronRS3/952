package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;

import static com.rs.game.player.client.Native950QOnceUponASlime.*;

/**
 * Once Upon a Slime end to end: decline, accept, Thessalia hat, Peter too big, Eva, SHRINK machine,
 * hat hand-in, poke Queen, cauldron, slime King, finish, Eva override - with relogs after signature stages.
 */
public final class Native950QOnceUponASlimeAcceptance {
    static final String REWARD = "1 Quest Point<br>2,500 Cooking XP lamp<br>Lil Miss Gloop Pet";
    static final String START_TOPIC = "Can you help me with King Slime?";
    static final String THESSALIA_TOPIC = "Ask about a top hat for Peter.";
    static final String EVA_TOPIC = "Peter needs a smaller hat.";
    static final String FINISH_TOPIC = "I've slimed King Slime!";
    static final String OVERRIDE_TOPIC = "Do you have anything for me?";

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Once Upon a Slime", KEY, PETER_TILE, k -> {
            Native950QOnceUponASlime q = (Native950QOnceUponASlime) Native950QuestRegistry.implementation(KEY);
            k.check(q != null, "the real Once Upon a Slime module is registered");
            k.liveWorld(PETER_TILE, KING_TILE, QUEEN_TILE, THESSALIA_TILE, EVA_TILE, MACHINE_TILE, CAULDRON_TILE);
            NPC thessalia = k.npc(THESSALIA, THESSALIA_TILE);
            WorldObject machine = k.object(MACHINE, MACHINE_TILE.getX(), MACHINE_TILE.getY(), 0);
            WorldObject cauldron = k.object(CAULDRON, CAULDRON_TILE.getX(), CAULDRON_TILE.getY(), 0);

            // ---- decline -----------------------------------------------------------------------------------
            NPC peter = k.npc(PETER, PETER_TILE);
            k.talk(peter, START_TOPIC, "No, not right now.")
                    .expectLine("Come back if you change your mind")
                    .expectStage(0);

            // ---- accept ------------------------------------------------------------------------------------
            k.talk(peter, START_TOPIC, "Yes, I'll help.", "Accept Quest")
                    .expectLine("top hat")
                    .expectStage(STARTED).expectVarbit(QUEST_VARBIT, STARTED);
            k.relog().expectStage(STARTED).expectVarbit(QUEST_VARBIT, STARTED);
            q.populateRegion(PETER_TILE.getRegionId());
            peter = k.npc(PETER, PETER_TILE);
            NPC king = k.npc(KING, KING_TILE), queen = k.npc(QUEEN, QUEEN_TILE);

            // ---- Thessalia giant hat -----------------------------------------------------------------------
            k.at(THESSALIA_TILE);
            k.talk(thessalia, THESSALIA_TOPIC)
                    .expectLine("giant top hat")
                    .expectOwned(GIANT_HAT, 1);
            k.relog().expectStage(STARTED).expectOwned(GIANT_HAT, 1);

            // ---- Peter too big -----------------------------------------------------------------------------
            k.at(PETER_TILE);
            k.talk(peter, "Thessalia made this top hat for Peter.").expectLine("enormous").expectStage(STARTED);
            k.check(q.flag(k.p(), TOO_BIG), "Peter marked the hat too big");

            // ---- Thessalia sends to Eva --------------------------------------------------------------------
            k.at(THESSALIA_TILE);
            k.talk(thessalia, "The hat you made is too big.")
                    .expectLine("shrinking machine");

            // ---- Eva ---------------------------------------------------------------------------------------
            q.populateRegion(EVA_TILE.getRegionId());
            k.expectPlacedOnce(EVA_NPC, EVA_TILE);
            k.at(EVA_TILE);
            NPC eva = k.npc(EVA_NPC, EVA_TILE);
            k.npc(eva, "Talk to");
            k.dialogue();
            k.expectLine("SHRINK").expectStage(STARTED);
            k.check(q.flag(k.p(), EVA), "Eva allowed the shrinking machine");
            k.relog().expectStage(STARTED).expectOwned(GIANT_HAT, 1);

            // ---- shrink machine (SHRINK: 1,3,1,2,2,1) ------------------------------------------------------
            k.at(MACHINE_TILE);
            k.object(machine, "Shrink Something")
                    .dialogue("Silver", "Hot", "Red", "Increase", "No", "KSL")
                    .expectOwned(TOP_HAT, 1).expectItem(GIANT_HAT, 0);
            k.check(q.flag(k.p(), SHRUNK), "hat shrunk");
            k.relog().expectStage(STARTED).expectOwned(TOP_HAT, 1);

            // ---- hand hat to Peter -------------------------------------------------------------------------
            k.at(PETER_TILE);
            k.talk(peter, "I have a top hat for you.").expectLine("Queen Slime").expectItem(TOP_HAT, 0);
            k.check(q.flag(k.p(), HAT_GIVEN), "hat given to Peter");

            // ---- poke Queen --------------------------------------------------------------------------------
            k.at(QUEEN_TILE);
            k.npc(queen, "Poke").expectOwned(PINK_GOOP, 1);
            k.check(q.flag(k.p(), POKED), "Queen poked");

            // ---- bucket from Peter -------------------------------------------------------------------------
            k.at(PETER_TILE);
            k.talk(peter, "What should I do about the Queen?").expectLine("purple goop").expectOwned(BUCKET, 1);
            k.check(q.flag(k.p(), HAS_BUCKET), "Peter gave bucket");

            // ---- cauldron ----------------------------------------------------------------------------------
            k.at(CAULDRON_TILE);
            k.use(BUCKET, cauldron).expectOwned(PURPLE_BUCKET, 1).expectItem(BUCKET, 0);
            k.check(q.flag(k.p(), PURPLE), "bucket filled");

            // ---- slime King --------------------------------------------------------------------------------
            k.at(KING_TILE);
            k.use(PURPLE_BUCKET, king).expectItem(PURPLE_BUCKET, 0).expectOwned(PINK_GOOP, 1);
            k.check(q.flag(k.p(), SLIMED), "King slimed");
            k.relog().expectStage(STARTED).expectOwned(PINK_GOOP, 1);

            // ---- finish ------------------------------------------------------------------------------------
            int qp = k.questPoints();
            k.at(PETER_TILE);
            peter = k.npc(PETER, PETER_TILE);
            k.npc(peter, "Talk to");
            k.dialogue();
            k.expectCompleted(qp, REWARD)
                    .expectStage(COMPLETE, DONE_FLAGS | Native950QuestRewards.DELIVERED)
                    .expectVarbit(QUEST_VARBIT, COMPLETE)
                    .expectOwned(COOKING_LAMP, 1).expectOwned(GLOOP_PET, 1).expectOwned(BUCKET, 1);
            k.relog().expectStage(COMPLETE).expectVarbit(QUEST_VARBIT, COMPLETE);

            // ---- Eva override ------------------------------------------------------------------------------
            k.at(EVA_TILE);
            eva = k.npc(EVA_NPC, EVA_TILE);
            k.npc(eva, "Talk to");
            k.dialogue();
            k.expectLine("top hat override").expectOwned(KING_HAT_OVERRIDE, 1);
            k.check(q.flag(k.p(), OVERRIDE), "override claimed");

            k.expectMalformedRows(new int[]{STARTED, GIANT | TOO_BIG}, new int[]{5, 0});
            k.summary("decline, accept, hat, shrink, slime, complete, Eva override, malformed rows");
        });
    }
}
