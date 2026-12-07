package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;

/**
 * Ned in Draynor Village: four balls of wool become one rope, or fifteen coins buy one rope.
 * Wiki: Transcript:Ned / Ned (rope maker). The two payments are alternatives, never both.
 */
public final class Native950NedRope {
    public static final int NED = 918, WOOL = 1759, ROPE = 954, COINS = 995;
    public static final int WOOL_COST = 4, COIN_PRICE = 15;
    private static Object verifiedStore;

    private Native950NedRope() { }

    static boolean ned(NPC n) {
        return n != null && n.isNative950() && n.getId() == NED && n.getPlane() == 0
                && n.getX() >= 3094 && n.getX() <= 3106 && n.getY() >= 3251 && n.getY() <= 3263;
    }

    static boolean ready(Player p) { return Native950QuestExchange.ready(p); }

    static boolean near(Player p, NPC n) {
        return ready(p) && ned(n) && World.containsNPC(n) && !n.hasFinished() && !n.isDead() && !n.isCantInteract()
                && p.getPlane() == n.getPlane() && p.withinDistance(n, 2)
                && RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), p.getSize(),
                new EntityStrategy(n), false) == 0 && !RouteFinder.lastIsAlternative();
    }

    /** Wool used on Draynor Ned. */
    public static boolean acceptsWool(NPC npc, int item) { return item == WOOL && ned(npc); }

    /**
     * Four balls of wool for one rope. Used by item-on-NPC, dialogue trades and the Draynor league task.
     * Does not charge coins.
     */
    public static boolean makeRope(Player player) { return makeRope(player, true); }

    /**
     * @param announce when false, the caller (a transcript page) speaks the result; failures still
     *                 return false without a game-message so the transcript refusal can be shown once.
     */
    static boolean makeRope(Player player, boolean announce) {
        if (player == null) return false;
        verifyCacheBindings();
        if (!player.getInventory().containsItem(WOOL, WOOL_COST)) {
            if (announce) player.sendMessage("Ned needs four balls of wool to make a rope.");
            return false;
        }
        if (!Native950Skilling.exchange(player, new Item[]{new Item(WOOL, WOOL_COST)}, new Item[]{new Item(ROPE, 1)})) {
            if (announce) player.sendMessage("You don't have enough inventory space.");
            return false;
        }
        if (announce) player.sendMessage("You hand over 4 balls of wool. Ned gives you a coil of rope.");
        Native950LeaguesDraynor.madeRope(player);
        return true;
    }

    /** Four wool for one rope while standing next to Ned. */
    static boolean makeRope(Player p, NPC n) {
        if (!near(p, n)) return false;
        return makeRope(p, true);
    }

    /** Wool on Ned in Draynor: make a rope when in reach. */
    public static boolean useWool(Player player, NPC npc) {
        if (!acceptsWool(npc, WOOL) || !near(player, npc)) return false;
        return makeRope(player, npc);
    }

    public static synchronized void verifyCacheBindings() {
        if (verifiedStore == Cache.STORE && verifiedStore != null) return;
        NPCDefinitions n = NPCDefinitions.getNPCDefinitions(NED);
        if (n.transformTo != null || !"Ned".equals(n.name) || !"Talk to".equals(n.menuOptions[0]))
            throw new IllegalStateException("Ned NPC changed");
        ItemDefinitions wool = Native950CacheItems.definition(WOOL), rope = Native950CacheItems.definition(ROPE),
                coins = Native950CacheItems.definition(COINS);
        if (!"Ball of wool".equals(wool.getName()) || wool.isNoted() || !"Rope".equals(rope.getName()) || rope.isNoted()
                || !"Coins".equals(coins.getName()))
            throw new IllegalStateException("Ned rope items changed");
        verifiedStore = Cache.STORE;
    }
}
