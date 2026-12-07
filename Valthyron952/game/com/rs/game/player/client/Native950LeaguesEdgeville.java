package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/**
 * Edgeville league tasks whose action already exists.
 *
 * <p>The Stronghold of Player Safety is not in this server, and the Varrock hard and elite
 * sets finish only when every task in those sets is done. Those three rows stay open.
 */
public final class Native950LeaguesEdgeville {
    private static final int MUGGER = 4663, COAL = 4664, SHOP = 974, ELDER = 4665;
    private static final int MUGGER_NPC = 175, OZIACH = 747, OZIACH_SHOP = 2119;
    private static final int ELDER_PARENT = 87522, ELDER_LOG = 29556;

    private Native950LeaguesEdgeville() { }

    static boolean hooked(int achievement) {
        switch (achievement) {
            case MUGGER:
            case COAL:
            case SHOP:
            case ELDER:
                return true;
            default:
                return false;
        }
    }

    /** The mugger who stands by the Edgeville lodestone. The same creature elsewhere does not count. */
    static void mugger(Player player, NPC npc) {
        if (npc != null && npc.getId() == MUGGER_NPC && npc.getPlane() == 0
                && npc.getX() >= 3064 && npc.getX() <= 3082 && npc.getY() >= 3493 && npc.getY() <= 3510)
            finish(player, MUGGER);
    }

    /** Coal from the four rocks in the middle of Barbarian Village. */
    static void coal(Player player, WorldObject rock, int item) {
        if (item != 453 || rock == null || rock.getPlane() != 0) return;
        if (rock.getX() >= 3078 && rock.getX() <= 3085 && rock.getY() >= 3418 && rock.getY() <= 3424)
            finish(player, COAL);
    }

    /** Oziach's Armour was opened. */
    static void shop(Player player, int npcId, int shopId) {
        if (npcId == OZIACH && (shopId == OZIACH_SHOP || shopId == OZIACH_SHOP + Native950ShopRestock.IRONMAN_CLONE_OFFSET))
            finish(player, SHOP);
    }

    /** A log taken from the Edgeville elder tree. */
    static void elder(Player player, WorldObject tree, int log) {
        if (tree == null || log != ELDER_LOG || tree.getPlane() != 0) return;
        if (tree.getId() == ELDER_PARENT || (tree.getX() == 3091 && tree.getY() == 3452))
            finish(player, ELDER);
    }

    private static void finish(Player player, int achievement) {
        if (!Native950Leagues.enabled() || player == null) return;
        try {
            Native950AchievementDefinitions.Definition defined = Native950AchievementDefinitions.get(achievement);
            if (defined != null && !defined.completion.isEmpty()) {
                Native950AchievementDefinitions.Kind kind = defined.completion.get(0).kind;
                if (kind == Native950AchievementDefinitions.Kind.VARP
                        || kind == Native950AchievementDefinitions.Kind.VARBIT
                        || kind == Native950AchievementDefinitions.Kind.VARP_BITS
                        || kind == Native950AchievementDefinitions.Kind.VARBIT_BITS) {
                    Native950AchievementEvents.mark(player, achievement, 0);
                    return;
                }
            }
        } catch (RuntimeException missing) { }
        if (Native950Leagues.claimAchievement(player, achievement)) Native950Leagues.recount(player);
    }
}
