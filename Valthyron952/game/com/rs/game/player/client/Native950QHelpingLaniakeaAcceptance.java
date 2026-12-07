package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;

import static com.rs.game.player.client.Native950QHelpingLaniakea.*;

/**
 * Helping Laniakea end to end through encrypted inputs: decline and Not Right Now, Accept, every gather in the quick
 * guide's order, the archaeologists and the mucky water, the lure and the rod, the catch, the hand-over, then the
 * same ending by using the fugu on Laniakea, with a relog after each signature and a malformed row.
 */
public final class Native950QHelpingLaniakeaAcceptance {
    static final String REWARD = "Totem of Intimidation middle<br>No Quest Points";

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Helping Laniakea (miniquest)", KEY, new WorldTile(5461, 2354, 0), k -> {
            Native950QHelpingLaniakea q = (Native950QHelpingLaniakea) Native950QuestRegistry.implementation(KEY);
            k.check(q != null, "the real Helping Laniakea module is registered");
            k.liveWorld(LANIAKEA_CAMP, LANIAKEA_RUINS, ALPHEUS_TILE, ELIZA_TILE, BIRD_TILE, SPOT_TILE,
                    new WorldTile(CRATE_X, CRATE_Y, 0), new WorldTile(VINES_X, VINES_Y, 0), new WorldTile(ROCK_X, ROCK_Y, 0),
                    new WorldTile(FOLIAGE_X, FOLIAGE_Y, 0), new WorldTile(WATER_X, WATER_Y, 0));
            k.check(q.spawns().size() == 1, "the module authors only the fishing spot");
            NPC laniakea = k.npc(LANIAKEA, LANIAKEA_CAMP), alpheus = k.npc(ALPHEUS, ALPHEUS_TILE), eliza = k.npc(ELIZA, ELIZA_TILE), bird = k.npc(BIRD, BIRD_TILE);
            k.expectPlacedOnce(SPOT, SPOT_TILE);
            NPC spot = k.npc(SPOT, SPOT_TILE);
            WorldObject crate = k.object(CRATE, CRATE_X, CRATE_Y, 0), vines = k.object(VINES, VINES_X, VINES_Y, 0),
                    rock = k.object(ROCK, ROCK_X, ROCK_Y, 0), foliage = k.object(FOLIAGE, FOLIAGE_X, FOLIAGE_Y, 0),
                    water = k.object(WATER, WATER_X, WATER_Y, 0);

            // ---- nothing before the start -------------------------------------------------------------------
            k.npc(bird, "Inspect").dialogue().expectLine("I don't see anything here that could be of any use to me.").expectStage(0);
            k.object(crate, "Search").expectMessage(NOTHING).expectStage(0).expectItem(SPRING, 0);
            k.npc(spot, "Fish").dialogue().expectLine("Something very odd is swimming down there").expectStage(0);
            k.expectForm(water, WATER_PLAIN);
            k.talk(laniakea, POISONS, "I've got things to do.").expectNoDialogue().expectStage(0);
            k.talk(laniakea, POISONS, "I'll help you out.", "Not Right Now").expectLine("Oh, okay then.").expectStage(0);

            // ---- accept --------------------------------------------------------------------------------------
            k.talk(laniakea, POISONS, "I'll help you out.", "Accept Quest")
                    .expectLine("Thank you!").expectLine("Fugu are not easy to find").expectStage(STARTED).expectVarbit(VARBIT, STARTED);
            k.expectForm(water, WATER_WASH);
            k.relog().expectStage(STARTED).expectVarbit(VARBIT, STARTED).expectForm(water, WATER_WASH);
            k.talk(laniakea, POISONS, "Remind me what to do.").expectLine("Fugu are smart fish.").expectStage(STARTED);

            // ---- gather, in the quick guide's order ---------------------------------------------------------
            k.fill(0);
            k.object(crate, "Search").expectMessage(NO_SPACE).expectItem(SPRING, 0);
            k.take(Native950QuestAcceptanceKit.FILLER);
            piece(k, () -> k.object(crate, "Search"), SPRING, "Perfect, a spring.");
            k.object(crate, "Search").dialogue().expectLine("I already have one of these springs").expectItem(SPRING, 1);
            piece(k, () -> k.npc(bird, "Inspect"), FEATHER, "more attractive for the fish");
            piece(k, () -> k.object(rock, "Investigate"), STONE, "strange looking rock");
            piece(k, () -> k.object(vines, "Investigate"), VINE, "pretty strong");
            piece(k, () -> k.object(foliage, "Investigate"), ARBUCK, "one old looking herb");

            // ---- the archaeologists and the water -----------------------------------------------------------
            k.talk(alpheus, ROCK_TOPIC).expectLine("Ooo, what have you got there?").expectLine("old piece of jungle wood")
                    .expectItem(STONE, 0).expectItem(DIRTY, 1).expectStage(STARTED);
            k.talk(eliza, STICK_TOPIC).expectLine("clean up that dirty stick").expectItem(DIRTY, 1);
            k.object(water, "Wash").dialogue().expectLine("Wow, thats one clean stick!").expectItem(DIRTY, 0).expectItem(STICK, 1);
            k.object(water, "Wash").dialogue().expectLine("I don't have anything I can clean in here.").expectItem(STICK, 1);
            k.relog().expectStage(STARTED).expectItem(STICK, 1).expectItem(FEATHER, 1).expectItem(SPRING, 1).expectItem(VINE, 1).expectItem(ARBUCK, 1);

            // ---- the lure and the rod ------------------------------------------------------------------------
            k.use(FEATHER, SPRING).dialogue().expectLine(MISSING).expectItem(LURE, 0).expectItem(FEATHER, 1);
            k.give(MEAT, 1);
            k.use(ARBUCK, MEAT).dialogue().expectLine("that meat smells").expectItem(ARBUCK, 0).expectItem(MEAT, 0).expectItem(HERBY, 1);
            k.use(HERBY, SPRING).dialogue().expectLine("one good looking fishing lure").expectItem(HERBY, 0).expectItem(SPRING, 0).expectItem(FEATHER, 0).expectItem(LURE, 1);
            k.use(STICK, VINE).dialogue().expectLine("Perfect, this rod").expectItem(STICK, 0).expectItem(VINE, 0).expectItem(ROD, 1);
            k.object(crate, "Search").dialogue().expectLine("I made a lure with one of these springs").expectItem(SPRING, 0);

            // ---- the catch and the hand-over ----------------------------------------------------------------
            k.take(ROD);
            k.npc(spot, "Fish").dialogue().expectLine("Something very odd is swimming down there").expectItem(FUGU, 0).expectStage(STARTED);
            k.give(ROD, 1);
            k.npc(spot, "Fish").dialogue().expectLine("I caught that quick").expectItem(FUGU, 1).expectStage(CAUGHT).expectVarbit(VARBIT, CAUGHT);
            k.expectForm(water, WATER_WASH);
            k.npc(spot, "Fish").dialogue().expectLine("I've already caught a Fugu, I don't think I need another.").expectItem(FUGU, 1);
            k.relog().expectStage(CAUGHT).expectItem(FUGU, 1).expectVarbit(VARBIT, CAUGHT);
            int qp = k.questPoints();
            k.talk(laniakea, POISONS).expectLine("Wow, a Fugu").expectLine("totem piece").expectCompleted(qp, REWARD);
            k.expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectVarbit(VARBIT, COMPLETE).expectItem(FUGU, 0).expectItem(TOTEM, 1);
            k.expectForm(water, WATER_PLAIN);
            k.npc(spot, "Fish").dialogue().expectLine("I've already caught a Fugu for Laniakea");
            k.relog().expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectItem(TOTEM, 1);

            // ---- the same ending by using the fugu on her ---------------------------------------------------
            k.stage(CAUGHT, 0).give(FUGU, 1).expectVarbit(VARBIT, CAUGHT);
            k.use(FUGU, laniakea).dialogue().expectLine("Wow, a Fugu").expectCompleted(k.questPoints(), REWARD);
            k.expectItem(FUGU, 0).expectItem(TOTEM, 2).expectStage(COMPLETE, Native950QuestRewards.DELIVERED);

            k.expectMalformedRows(new int[]{STARTED, 5}, new int[]{4, 0});
            k.summary("decline, Not Right Now, Accept, five pieces, Alpheus and Eliza, the mucky water, lure and rod, the catch, both endings, malformed rows");
        });
    }

    /** Take one piece, require the line and the item, then a replay must not give a second, then a relog. */
    private static void piece(Native950QuestAcceptanceKit k, Click click, int item, String line) throws Exception {
        click.run();
        k.dialogue().expectLine(line).expectItem(item, 1).expectStage(STARTED);
        k.replay().expectRejected().expectItem(item, 1);
        k.relog().expectItem(item, 1).expectStage(STARTED);
    }

    private interface Click { void run() throws Exception; }
}
