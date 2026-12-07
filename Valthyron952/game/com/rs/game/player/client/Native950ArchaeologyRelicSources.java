package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * BIG8 PASS 2 Archaeology: how relics are made (RS3 wiki relic power pages, "Obtaining", fetched 28 Sep 2026). Pass 1
 * only unlocked relics already carried; the relic items themselves came from nowhere except collection rewards.
 *
 * <p>Combinations (use one on the other): Dharok's Memento = lock of hair + amulet of the forsaken; Tear of Inanna =
 * guardian's tear + expensive spices; Threads of Fate = abyssal thread + giant pouch; Abyssal Gatestone = chaotic
 * gatestone + restored chaos star; Goblin Warpaints = red hand + green skull cave paintings; Helm of Terror = its
 * inside + outside halves; Hand of Glory (Ring of Luck / Wealth / Fortune / Luck of the Dwarves) = any hand of glory +
 * that ring, in that order ("Make sure that you have created Hand of Glory (Ring of Luck) at some point in the past",
 * tracked in tag 80 flag bits 16-18).</p>
 *
 * <p>Hand-ins (use the item on the NPC): a restored aviansie dreamcoat on Armadyl gives the Ring of Solomon; a restored
 * Dominarian device on Reldo the Andvaranaut; King Oberon's moonshroom spores on the Fairy Queen Queen Mab's
 * Moonstone; Koschei's needle on Koschei (Kharshai) Koschei's Death Egg; two restored hellfire katars on Dagon the
 * Gatekeeper the Rings of Razulei. Quest/mystery prerequisites (A Fairy Tale III, Koschei's Troubles, Dagon Bye) stay
 * ungated until they exist natively (standing rule). Seed of the Charyou Tree (inactive) "Activate" while wearing
 * flame gloves with 79 Firemaking.</p>
 */
public final class Native950ArchaeologyRelicSources {
    private Native950ArchaeologyRelicSources() { }
    static final int[][] COMBOS = { // {a, b, result}
            {49620, 39061, 49602}, {61714, 23077, 61713}, {49621, 5514, 49593}, {49621, 5515, 49593}, {49622, 49808, 49597},
            {49624, 49623, 49592}, {49618, 49619, 49605}};
    static final int[] HANDS_OF_GLORY = {49614, 49615, 49616, 49617};
    /** {ring, result, flag bit (created), previous flag bit or -1}. */
    static final int[][] RINGS = {{39818, 49609, 16, -1}, {2572, 49610, 17, 16}, {20653, 49610, 17, 16}, {20655, 49610, 17, 16}, {20657, 49610, 17, 16},
            {20659, 49610, 17, 16}, {41069, 49610, 17, 16}, {39808, 49611, 18, 17}, {44558, 49611, 18, 17}, {39812, 49612, 19, 18}};
    /** {npc name, item, amount, result}. */
    static final Object[][] HAND_INS = {{"Armadyl", 49633, 1, 49603}, {"Reldo", 49752, 1, 49601}, {"Fairy Queen", 49627, 1, 49598},
            {"Koschei the Deathless", 49625, 1, 49596}, {"Kharshai", 49625, 1, 49596}, {"Dagon the Gatekeeper", 49820, 2, 49600}};
    public static final int SEED_INACTIVE = 49626, SEED = 49599;
    static final int[] FLAME_GLOVES = {13660};

    // ------------------------------------------------------------------ combinations
    static int[] combo(int a, int b) { for (int[] c : COMBOS) if (c[0] == a && c[1] == b || c[0] == b && c[1] == a) return c; return null; }
    static int[] ring(int a, int b) {
        boolean hand = false; for (int h : HANDS_OF_GLORY) hand |= h == a || h == b;
        if (!hand) return null;
        for (int[] r : RINGS) if (r[0] == a || r[0] == b) return r;
        return null;
    }
    public static boolean handlesUse(int a, int b) { return combo(a, b) != null || ring(a, b) != null; }
    public static boolean use(Player p, int a, int b) {
        int[] c = combo(a, b);
        if (c != null) return make(p, new Item[]{new Item(c[0], 1), new Item(c[1], 1)}, c[2]);
        int[] r = ring(a, b);
        if (r == null) return false;
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        if (r[3] >= 0 && (s.flags & (1 << r[3])) == 0) { p.sendMessage("You need to have made the previous hand of glory relic first."); return false; }
        int hand = HANDS_OF_GLORY[0] == a || HANDS_OF_GLORY[1] == a || HANDS_OF_GLORY[2] == a || HANDS_OF_GLORY[3] == a ? a : b;
        if (!make(p, new Item[]{new Item(hand, 1), new Item(r[0], 1)}, r[1])) return false;
        s = Native950ArchaeologyState.progress(p); s.flags |= 1 << r[2]; Native950ArchaeologyState.store(p, s);
        return true;
    }
    static boolean make(Player p, Item[] in, int result) {
        if (!Native950Skilling.exchange(p, in, new Item[]{new Item(result, 1)})) { p.sendMessage("Nothing interesting happens."); return false; }
        p.sendMessage("You create " + Native950Production.name(result) + ". Offer it at the mysterious monolith.");
        return true;
    }

    // ------------------------------------------------------------------ hand-ins
    static Object[] handIn(NPC n, int item) {
        String name; try { name = n == null ? null : n.getName(); } catch (RuntimeException unavailable) { return null; }
        if (name == null) return null;
        for (Object[] h : HAND_INS) if (h[0].equals(name.trim()) && (Integer) h[1] == item) return h;
        return null;
    }
    public static boolean acceptsItemOnNpc(NPC n, int item) { return handIn(n, item) != null; }
    public static boolean itemOnNpc(Player p, NPC n, int item) {
        Object[] h = handIn(n, item);
        if (h == null) return false;
        if (Math.abs(p.getX() - n.getX()) > 3 || Math.abs(p.getY() - n.getY()) > 3 || p.getPlane() != n.getPlane()) { p.sendMessage("You need to get closer."); return false; }
        int amount = (Integer) h[2];
        if (!Native950Skilling.exchange(p, new Item[]{new Item(item, amount)}, new Item[]{new Item((Integer) h[3], 1)})) {
            p.sendMessage(amount > 1 ? "You need " + amount + " restored " + Native950Production.name(item) + "s." : "You need room in your backpack."); return false;
        }
        p.sendMessage(h[0] + " takes the " + Native950Production.name(item).toLowerCase(java.util.Locale.ROOT) + " and gives you " + Native950Production.name((Integer) h[3]) + ".");
        return true;
    }

    // ------------------------------------------------------------------ Seed of the Charyou Tree
    public static boolean handlesItem(int item, String option) { return item == SEED_INACTIVE && "Activate".equals(option); }
    public static boolean activateSeed(Player p) {
        int gloves = p.getEquipment().getGlovesId(); boolean flame = false; for (int g : FLAME_GLOVES) flame |= g == gloves;
        if (!flame) { p.sendMessage("The seed needs the heat of flame gloves to wake."); return false; }
        if (p.getSkills().getLevel(Skills.FIREMAKING) < 79) { p.sendMessage("You need a Firemaking level of 79 to activate the seed."); return false; }
        return make(p, new Item[]{new Item(SEED_INACTIVE, 1)}, SEED);
    }
}
