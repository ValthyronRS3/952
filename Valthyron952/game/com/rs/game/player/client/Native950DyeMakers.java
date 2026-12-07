package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;

/**
 * The natural dye channel Goblin Diplomacy needs: Aggie's Make-dyes (3 redberries / 2 onions / 2 woad
 * leaves plus 5 coins for one red / yellow / blue dye) and Wyson's woad leaves (15 coins for one, 20
 * for two when haggling, or 25 per leaf through direct Buy). Bounded services on the two NPCs the
 * spawn file already places; not a shop or stock model.
 */
public final class Native950DyeMakers {
    public static final int AGGIE = 922, WYSON = 36, RED_DYE = 1763, YELLOW_DYE = 1765, BLUE_DYE = 1767, REDBERRIES = 1951, ONION = 1957, WOAD = 1793, COINS = 995;
    public static final int DYE_PRICE = 5, WOAD_SINGLE_PRICE = 15, WOAD_PAIR_PRICE = 20, WOAD_BULK_PRICE = 25;
    private static final Object OPENING = new Object();
    private static Object verifiedStore;
    private Native950DyeMakers() { }

    static boolean aggie(NPC n) { return n != null && n.isNative950() && n.getId() == AGGIE && n.getPlane() == 0 && n.getX() >= 3080 && n.getX() <= 3092 && n.getY() >= 3255 && n.getY() <= 3268; }
    static boolean wyson(NPC n) { return n != null && n.isNative950() && n.getId() == WYSON && n.getPlane() == 0 && n.getX() >= 2990 && n.getX() <= 3006 && n.getY() >= 3368 && n.getY() <= 3384; }
    public static boolean handlesNpc(NPC n, int option) {
        if (aggie(n)) return option == 1 && "Talk to".equals(n.getNative950MenuOption(option)) || option == 3 && "Make-dyes".equals(n.getNative950MenuOption(option));
        if (wyson(n)) return option == 1 && "Talk to".equals(n.getNative950MenuOption(option)) || option == 4 && "Buy woad leaves".equals(n.getNative950MenuOption(option));
        return false;
    }
    static boolean ready(Player p) { return Native950QuestExchange.ready(p); }
    static boolean near(Player p, NPC n) {
        return ready(p) && (aggie(n) || wyson(n)) && World.containsNPC(n) && !n.hasFinished() && !n.isDead() && !n.isCantInteract() && p.getPlane() == n.getPlane() && p.withinDistance(n, 2)
                && RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), p.getSize(), new EntityStrategy(n), false) == 0 && !RouteFinder.lastIsAlternative();
    }
    public static void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(n, option) || !near(p, n) || p.getTemporaryAttributtes().containsKey(OPENING)) return;
        verifyCacheBindings();
        Object channel = p.getRealChannel(), controller = p.getControlerManager().getControler(), dialogue = p.getDialogueManager().getDialogue();
        WorldTile origin = new WorldTile(p), target = new WorldTile(n); int id = n.getId();
        p.getTemporaryAttributtes().put(OPENING, Boolean.TRUE);
        try {
            boolean permitted = option == 1 ? p.getControlerManager().processNPCClick1(n) : option == 3 ? p.getControlerManager().processNPCClick3(n) : p.getControlerManager().processNPCClick4(n);
            if (!permitted || !near(p, n) || n.getId() != id || !origin.matches(p) || !target.matches(n) || p.getRealChannel() != channel
                    || p.getControlerManager().getControler() != controller || p.getDialogueManager().getDialogue() != dialogue) return;
            Native950FaceLock.lock(p,n);
            p.getDialogueManager().startDialogue(new Native950DyeMakersDialogue(n, option != 1));
        } finally { p.getTemporaryAttributtes().remove(OPENING); }
    }
    /** Ingredient id and count for a dye, or null when the dye is not one Aggie makes. */
    static int[] ingredient(int dye) { return dye == RED_DYE ? new int[] {REDBERRIES, 3} : dye == YELLOW_DYE ? new int[] {ONION, 2} : dye == BLUE_DYE ? new int[] {WOAD, 2} : null; }
    /** One dye for its ingredients and five backpack coins, atomically. */
    static boolean makeDye(Player p, NPC n, int dye) {
        int[] need = ingredient(dye);
        if (need == null || !near(p, n) || !aggie(n)) return false;
        Item[] consumed = {new Item(need[0], need[1]), new Item(COINS, DYE_PRICE)};
        return Native950QuestExchange.exchange(p, consumed, new Item[] {new Item(dye)}, () -> 0, () -> near(p, n) && aggie(n), () -> { });
    }
    static boolean buyWoad(Player p, NPC n, int leaves) {
        int price = leaves == 2 ? WOAD_PAIR_PRICE : leaves == 1 ? WOAD_SINGLE_PRICE : -1;
        if (price < 0 || !near(p, n) || !wyson(n)) return false;
        return Native950QuestExchange.exchange(p, new Item[] {new Item(COINS, price)}, new Item[] {new Item(WOAD, leaves)}, () -> 0, () -> near(p, n) && wyson(n), () -> { });
    }
    /** Transcript:Wyson the gardener: direct Buy and "Tell me your price" cost 25 coins per leaf. */
    static boolean buyWoadBulk(Player p, NPC n, int leaves) {
        if (leaves < 1 || leaves > Integer.MAX_VALUE / WOAD_BULK_PRICE || !near(p, n) || !wyson(n)) return false;
        return Native950QuestExchange.exchange(p, new Item[] {new Item(COINS, leaves * WOAD_BULK_PRICE)},
                new Item[] {new Item(WOAD, leaves)}, () -> 0, () -> near(p, n) && wyson(n), () -> { });
    }
    static String dyeName(int dye) { return dye == RED_DYE ? "red dye" : dye == YELLOW_DYE ? "yellow dye" : "blue dye"; }
    public static synchronized void verifyCacheBindings() {
        if (verifiedStore == Cache.STORE && verifiedStore != null) return;
        Native950QuestPins.verify();
        NPCDefinitions a = NPCDefinitions.getNPCDefinitions(AGGIE), w = NPCDefinitions.getNPCDefinitions(WYSON);
        if (a.transformTo != null || !"Aggie".equals(a.name) || !"Talk to".equals(a.menuOptions[0]) || !"Make-dyes".equals(a.menuOptions[2])
                || w.transformTo != null || !"Wyson the gardener".equals(w.name) || !"Talk to".equals(w.menuOptions[0]) || !"Buy woad leaves".equals(w.menuOptions[3]))
            throw new IllegalStateException("Dye maker NPC changed");
        int[] items = {RED_DYE, YELLOW_DYE, BLUE_DYE, REDBERRIES, ONION, WOAD, COINS}; String[] names = {"Red dye", "Yellow dye", "Blue dye", "Redberries", "Onion", "Woad leaf", "Coins"};
        for (int i = 0; i < items.length; i++) { ItemDefinitions d = Native950CacheItems.definition(items[i]); if (!names[i].equals(d.getName()) || d.isNoted()) throw new IllegalStateException("Dye ingredient changed " + items[i]); }
        if (!Native950CacheItems.definition(WOAD).isStackable() || Native950CacheItems.definition(REDBERRIES).isStackable() || Native950CacheItems.definition(ONION).isStackable()) throw new IllegalStateException("Dye ingredient stacking changed");
        verifiedStore = Cache.STORE;
    }
}
