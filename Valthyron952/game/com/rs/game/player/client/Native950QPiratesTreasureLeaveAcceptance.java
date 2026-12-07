package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;

import static com.rs.game.player.client.Native950QPiratesTreasure.*;

/**
 * Pirate's Treasure, the Quick guide's alternative to the fight: "Kill the gardener. Alternatively, leave the site for a
 * while and the gardener will be gone." From the message-read stage (the main acceptance walks every step before it): the
 * dig raises the private gardener, a real walk (encrypted ground clicks) takes the player more than 18 tiles from him, the
 * private-NPC owner ({@link Native950QuestNpcs}) retires him, the walk back and the next dig find the casket - the quest
 * completes without a kill, and no second gardener rises.
 */
public final class Native950QPiratesTreasureLeaveAcceptance {
    static final WorldTile AWAY = new WorldTile(2999, 3360, 0);

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Pirate's Treasure (the gardener left behind)", KEY, X_SPOT, k -> {
            Native950QPiratesTreasure q = (Native950QPiratesTreasure) Native950QuestRegistry.implementation(KEY);
            k.liveWorld(X_SPOT, AWAY);
            k.stage(MESSAGE_READ, EMPLOYED | HIRED).give(MESSAGE, 1);
            Native950World.getInstance().nativeCombat().attach(k.p());
            int qp = k.questPoints();
            k.at(X_SPOT).item(MESSAGE, "Dig").expectStage(MESSAGE_READ, EMPLOYED | HIRED | GARDENER_MET);
            NPC gardener = Native950QuestKills.find(k.p(), q, GARDENER_TAG);
            k.check(gardener != null && gardener.getId() == GARDENER && World.containsNPC(gardener), "the angry gardener rose");
            k.item(MESSAGE, "Dig").expectMessage("I can't dig up anything with him attacking me!").expectItem(CASKET, 0);
            k.expectFails("the gardener still stands at the X", () -> k.check(Native950QuestKills.find(k.p(), q, GARDENER_TAG) == null, "gone"));
            k.walkTo(AWAY.getX(), AWAY.getY()).tick(3);
            k.check(!k.p().withinDistance(X_SPOT, 18), "walked more than 18 tiles from the X, at " + k.p());
            k.check(Native950QuestKills.find(k.p(), q, GARDENER_TAG) == null && !World.containsNPC(gardener), "the gardener is gone once the player left the site");
            k.expectStage(MESSAGE_READ, EMPLOYED | HIRED | GARDENER_MET);
            k.walkTo(X_SPOT.getX(), X_SPOT.getY()).tick(2).check(k.p().matches(X_SPOT), "back at the X, at " + k.p());
            k.mark().item(MESSAGE, "Dig").expectChat("You dig a hole in the ground...", "and find a little chest of treasure.")
                    .expectStage(COMPLETE, EMPLOYED | HIRED | Native950QuestRewards.DELIVERED).expectItem(CASKET, 1);
            k.check(Native950QuestKills.find(k.p(), q, GARDENER_TAG) == null, "no second gardener rises");
            k.expectCompleted(qp, "2 Quest Points<br>" + REWARD_TEXT);
            k.relog().expectVar(1297, qp + 2);
            k.item(MESSAGE, "Dig").expectMessage("You have already found the treasure!").expectItem(CASKET, 1);
            k.summary("the gardener raised, left behind by walking " + (X_SPOT.getY() - AWAY.getY()) + " tiles away (retired, no kill), the walk back, "
                    + "the dig that completes the quest with the casket, " + qp + " -> " + (qp + 2) + " QP, relog");
        });
    }
}
