package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;

import static com.rs.game.player.client.Native950QPurpleCat.*;
import static com.rs.game.player.client.Native950QPurpleCatBetty.BAT;
import static com.rs.game.player.client.Native950QPurpleCatBetty.BIRD;
import static com.rs.game.player.client.Native950QPurpleCatBetty.HOLD;
import static com.rs.game.player.client.Native950QPurpleCatBetty.RAT;
import static com.rs.game.player.client.Native950QPurpleCatBetty.REPTILE;
import static com.rs.game.player.client.Native950QPurpleCatBetty.SNAIL;
import static com.rs.game.player.client.Native950QPurpleCatBetty.SPIDER;

/**
 * Purple Cat end to end: unmet prereqs, decline, Accept, Lottie slate, wiki menagerie sequence, unguent, Wendy finish,
 * permanent dye - with a relog after each signature stage.
 */
public final class Native950QPurpleCatAcceptance {
    static final String REWARD = "Ability to permanently dye cats purple<br>No Quest Points";
    static final String START_TOPIC = "Have you seen that purple cat wandering around?";
    static final String UNGUENT_TOPIC = "I have some magic unguent for you!";
    static final String LOTTIE_TOPIC = "Ask about magic unguent";
    static final String PURPLE_TOPIC = "Let's talk about purple cats.";
    static final int KITTY = 1555; // white kitten -> purple kitten 14089

    /** Wiki quick-guide move order: each entry is a pen click (pick then place). */
    private static final int[] MOVES = {
            BIRD, HOLD,
            RAT, BIRD,
            REPTILE, RAT,
            SPIDER, REPTILE,
            SNAIL, SPIDER,
            BAT, SNAIL,
            BIRD, BAT,
            SPIDER, BIRD,
            REPTILE, SPIDER,
            RAT, REPTILE,
            BIRD, RAT,
            BAT, BIRD,
            SNAIL, BAT,
            SPIDER, SNAIL,
            BIRD, SPIDER,
            RAT, BIRD,
            REPTILE, RAT,
            SPIDER, REPTILE,
            BIRD, SPIDER,
            HOLD, BIRD
    };

    private static final int[] PEN_OBJ = {
            BAT_PEN_OBJ, SNAIL_PEN_OBJ, BIRD_PEN_OBJ, SPIDER_PEN_OBJ, REPTILE_PEN_OBJ, RAT_PEN_OBJ, HOLD_PEN_OBJ
    };
    /** Live Betty basement pen Move-creature locs (from the 950 map). */
    private static final WorldTile[] PEN_TILE = {
            new WorldTile(3221, 4512, 0), // BAT
            new WorldTile(3221, 4503, 0), // SNAIL
            new WorldTile(3230, 4512, 0), // BIRD
            new WorldTile(3230, 4503, 0), // SPIDER
            new WorldTile(3239, 4503, 0), // REPTILE
            new WorldTile(3239, 4512, 0), // RAT
            new WorldTile(3230, 4522, 0)  // HOLD
    };

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Purple Cat (miniquest)", KEY, WENDY_TILE, k -> {
            Native950QPurpleCat q = (Native950QPurpleCat) Native950QuestRegistry.implementation(KEY);
            k.check(q != null, "the real Purple Cat module is registered");
            k.liveWorld(WENDY_TILE, LOTTIE_TILE, BETTY_DOOR_TILE, BETTY_DOWN, CHEST_TILE,
                    PEN_TILE[0], PEN_TILE[1], PEN_TILE[2], PEN_TILE[3], PEN_TILE[4], PEN_TILE[5], PEN_TILE[6]);
            NPC wendy = k.npc(WENDY, WENDY_TILE), lottie = k.npc(LOTTIE, LOTTIE_TILE);
            WorldObject chest = k.object(CHEST, CHEST_TILE.getX(), CHEST_TILE.getY(), 0);
            WorldObject ladder = k.object(BETTY_LADDER, 3220, 4522, 0);
            WorldObject[] pens = new WorldObject[7];
            for (int i = 0; i < 7; i++)
                pens[i] = k.object(PEN_OBJ[i], PEN_TILE[i].getX(), PEN_TILE[i].getY(), 0);

            // ---- unmet Swept Away / Gertrude's Cat --------------------------------------------------------
            k.check(Native950QuestRequirements.refusalFor(k.p(), KEY) != null, "prerequisites are unmet before meetRequirements");
            k.check(!Native950QuestRegistry.start(k.p(), KEY), "start refuses without Swept Away and Gertrude's Cat");
            k.expectStage(0);

            k.meetRequirements();
            k.talk(wendy, START_TOPIC, "Hmm, that's nice for you.")
                    .expectLine("not the most useful skill")
                    .expectStage(0);

            // ---- accept ------------------------------------------------------------------------------------
            k.talk(wendy, START_TOPIC, "If I brought you a cat, could you make it purple?", "Accept Quest")
                    .expectLine("Lottie should know")
                    .expectLine("Betty's apprentice")
                    .expectStage(STARTED).expectVarbit(QUEST_VARBIT, STARTED);
            k.relog().expectStage(STARTED).expectVarbit(QUEST_VARBIT, STARTED);

            // ---- Betty basement + Lottie -------------------------------------------------------------------
            // Trapdoor at Betty's shop has no free approach tile in the acceptance fixture; enter the basement
            // the same way Climb-down would, then exercise Lottie / pens / chest / ladder from there.
            k.at(BETTY_DOWN);
            k.talk(lottie, LOTTIE_TOPIC)
                    .expectLine("magic unguent")
                    .expectLine("move every single animal at least once")
                    .expectOwned(SLATE, 1);
            k.relog().expectStage(STARTED).expectOwned(SLATE, 1);

            // ---- wiki menagerie sequence -------------------------------------------------------------------
            for (int pen : MOVES) k.object(pens[pen], "Move-creature");
            k.check(Native950QPurpleCatBetty.readyForChest(k.p()), "wiki sequence solves the menagerie with every animal moved");

            // ---- chest -> unguent ---------------------------------------------------------------------------
            k.object(chest, "Open").expectMessage("The seal releases and the chest opens.");
            WorldObject openChest = k.object(CHEST_OPEN, CHEST_TILE.getX(), CHEST_TILE.getY(), 0);
            k.object(openChest, "Search").expectMessage("magic unguent").expectOwned(UNGUENT, 1);
            k.check(Native950QuestExchange.owns(k.p(), SLATE), "slate is still held before leaving the basement");
            k.object(ladder, "Climb-up").expectMessage("mysterious disappears").expectItem(SLATE, 0).expectOwned(UNGUENT, 1);
            k.relog().expectStage(STARTED).expectOwned(UNGUENT, 1);

            // ---- finish with Wendy -------------------------------------------------------------------------
            int qp = k.questPoints();
            k.at(WENDY_TILE);
            k.talk(wendy, UNGUENT_TOPIC)
                    .expectLine("exactly what I need for my cat enchantments")
                    .expectCompleted(qp, REWARD)
                    .expectStage(COMPLETE).expectVarbit(QUEST_VARBIT, COMPLETE)
                    .expectItem(UNGUENT, 0);
            k.relog().expectStage(COMPLETE).expectVarbit(QUEST_VARBIT, COMPLETE);

            // ---- permanent dye -----------------------------------------------------------------------------
            k.give(KITTY, 1);
            k.use(KITTY, wendy).dialogue("Yes, please make my cat permanently purple.")
                    .expectLine("beautiful colour")
                    .expectItem(KITTY, 0).expectOwned(14089, 1);

            k.talk(wendy, PURPLE_TOPIC, "Can you remove the purple from a cat?")
                    .expectLine("once the spell is cast, it's cast for good");

            k.expectMalformedRows(new int[]{STARTED, 5}, new int[]{3, 0});
            k.summary("decline, Accept, Lottie slate, wiki Betty sequence, unguent, Wendy complete, permanent dye, malformed rows");
        });
    }
}
