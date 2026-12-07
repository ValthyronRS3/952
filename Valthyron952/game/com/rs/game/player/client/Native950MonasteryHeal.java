package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/**
 * Abbot Langley and the Edgeville monastery monks. Their transcript already offers
 * "Can you heal me? I'm injured." and answers "Ok." This plays the human prayer
 * sequence on that model and restores the missing life points.
 */
public final class Native950MonasteryHeal {
    /** BAS 4 prayer sequence, the same human frame family as the monk's stand and walk. */
    private static final int PRAYER = 645;
    private static final int LANGLEY = 801, MONK = 7727;

    public static void onSpoken(Player player, NPC npc, String conversation, int node, String text) {
        if (player == null || npc == null || node != 1 || text == null || !"Ok.".equals(text)) return;
        if (!"Abbot Langley".equals(conversation) && !"Monk".equals(conversation)) return;
        if (npc.getId() != LANGLEY && npc.getId() != MONK) return;
        npc.setNextFaceEntity(player);
        int missing = player.getMaxHitpoints() - player.getHitpoints();
        if (missing <= 0) {
            player.sendMessage("You already seem healthy to me.");
            return;
        }
        npc.setNextAnimation(new Animation(PRAYER));
        player.heal(missing, 0, 0, true);
        player.refreshHitPoints();
    }

    private Native950MonasteryHeal() {}
}
