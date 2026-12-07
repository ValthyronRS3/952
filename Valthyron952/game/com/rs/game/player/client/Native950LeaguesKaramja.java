package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.actions.divination.DivinationConvert.ConvertMode;
import com.rs.game.player.actions.divination.MemoryInfo;

/**
 * Karamja league tasks whose action already exists.
 *
 * <p>An id belongs in {@link #hooked} only when that action is in this class, or named beside it.
 * Fight Cauldron, the Gemstone Cavern, Herblore Habitat, the Kharazi fairy ring, Luthas' crate,
 * Stiles, the Hardwood Grove gate and the achievement-diary sets stay open: nothing in the game
 * does those yet.
 */
public final class Native950LeaguesKaramja {
    /** Seaweed, lobsters, nature runes, gleaming memories, agility tickets. */
    private static final int COUNT_TAG = 410;
    private static final int SEAWEED = 0, LOBSTERS = 1, NATURE = 2, GLEAMING = 3, TICKETS = 4;
    private static final int BANANA_SEED = 5284;
    private static final int DURADEL = 8466, LAPALOK = 8467;
    private static final int DRAGON_SLAYER = 4;
    private static final int UNCUT_ONYX = 6571;

    private Native950LeaguesKaramja() { }

    static boolean hooked(int achievement) {
        switch (achievement) {
            case 742: case 4611: case 4612: case 772: case 4613: case 4614: case 4615:
            case 745: // ticket claim, Native950AgilityArena
            case 773: // metal dragon, Native950AchievementRegionalKills
            case 4616: case 4617: case 4619: case 4620: case 751: case 4622:
            case 17: case 4623: case 4624: case 4625: case 4626: case 4627: case 4628: case 4629:
            case 4630: case 4631: case 1307: case 4633: case 4637: case 5070: case 380: case 4644:
            case 5071:
                return true;
            default:
                return false;
        }
    }

    /** Seaweed or a pineapple taken off the ground on Karamja. */
    static void picked(Player player, int item, int quantity) {
        if (!here(player) || quantity <= 0) return;
        String called = name(item);
        if (called.equals("seaweed")) count(player, SEAWEED, quantity, 5, 742);
        if (called.equals("pineapple")) finish(player, 4614);
    }

    /** A fish landed while the player is standing on Karamja. */
    static void fished(Player player, int item, int quantity) {
        if (!here(player) || quantity <= 0) return;
        String called = name(item);
        if (item == 3150 || called.equals("raw karambwanji")) finish(player, 4612);
        if (item == 331 || called.equals("raw salmon")) finish(player, 4617);
        if (item == 377 || called.equals("raw lobster")) count(player, LOBSTERS, quantity, 25, 4625);
    }

    /** A kill whose creature was standing on Karamja, including TzHaar City. */
    static void killed(Player player, NPC npc) {
        if (player == null || npc == null || Native950LeagueGates.regionAt(npc.getX(), npc.getY(), npc.getPlane()) != 7)
            return;
        String called = npcName(npc);
        if (called.equals("snake") || called.startsWith("snake ")) finish(player, 4611);
        if (called.startsWith("greater demon")) finish(player, 4613);
        if (called.startsWith("tzhaar")) finish(player, 4623);
    }

    /** Duradel or Lapalok, the Shilo Village masters. */
    static void slayer(Player player, int master) {
        if (master == DURADEL || master == LAPALOK) finish(player, 772);
    }

    /** Nature runes crafted at an altar on Karamja. */
    static void runes(Player player, int item, int quantity) {
        if (item == 561 && here(player)) count(player, NATURE, quantity, 50, 4616);
    }

    /** One gleaming memory converted at a rift on Karamja. */
    static void converted(Player player, MemoryInfo memory, ConvertMode mode) {
        if (memory == MemoryInfo.GLEAMING && mode != null && here(player)) count(player, GLEAMING, 1, 100, 4619);
    }

    /** Drakolith in the Tai Bwo Wannai mine, or an uncut ruby from the Shilo gem rocks. */
    static void mined(Player player, int item, int quantity) {
        if (player == null || quantity <= 0) return;
        String called = name(item);
        if ((called.equals("drakolith") || called.equals("drakolith ore")) && taiBwo(player)) finish(player, 4620);
        if (called.equals("uncut ruby") && shilo(player)) finish(player, 751);
    }

    /** Check-health on a banana tree growing on Karamja. */
    static void checkedTree(Player player, int seed, int x, int y, int plane) {
        if (seed == BANANA_SEED && Native950LeagueGates.regionAt(x, y, plane) == 7) finish(player, 4622);
    }

    /** A pineapple picked from a fruit tree on Karamja. */
    static void harvested(Player player, int item) {
        if (here(player) && name(item).equals("pineapple")) finish(player, 4614);
    }

    /** Dragon Slayer, catalogue key 4. */
    static void quest(Player player, int key) {
        if (key == DRAGON_SLAYER) finish(player, 17);
    }

    /** Obsidian weapons and armour, a fire cape, a red topaz machete, or a TokHaar-Kal cape. */
    static void equipped(Player player, int item) {
        if (player == null) return;
        String called = name(item);
        if (called.equals("obsidian cape")) finish(player, 4624);
        if (called.equals("toktz-ket-xil")) finish(player, 4626);
        if (called.equals("tzhaar-ket-om")) finish(player, 4627);
        if (called.equals("toktz-xil-ak")) finish(player, 4628);
        if (called.equals("toktz-xil-ek")) finish(player, 4629);
        if (called.equals("red topaz machete")) finish(player, 4631);
        if (called.equals("fire cape")) finish(player, 4633);
        if (called.startsWith("tokhaar-kal")) finish(player, 5071);
        if (obsidian(player, Equipment.SLOT_HAT, "helm")
                && obsidian(player, Equipment.SLOT_CHEST, "platebody")
                && obsidian(player, Equipment.SLOT_LEGS, "platelegs"))
            finish(player, 4630);
    }

    /** A bolas fletched. */
    static void produced(Player player, int item) {
        if (name(item).equals("bolas")) finish(player, 4637);
    }

    /** Tickets taken from the Brimhaven Agility Arena dispenser. Ten complete the task. */
    static void tickets(Player player, int amount) { count(player, TICKETS, amount, 10, 5070); }

    /** The player has gone through the Brimhaven Dungeon entrance. */
    static void entered(Player player) { finish(player, 4615); }

    /** TzTok-Jad defeated in the Fight Cave. */
    static void jad(Player player) { finish(player, 1307); }

    /** The Fight Kiln cleared. */
    static void kiln(Player player) { finish(player, 380); }

    /** The uncut onyx taken from the Fight Kiln reward. */
    static void kilnOnyx(Player player, int item) {
        if (item == UNCUT_ONYX) finish(player, 4644);
    }

    private static boolean obsidian(Player player, int slot, String piece) {
        Item worn = player.getEquipment().getItem(slot);
        if (worn == null) return false;
        String called = name(worn.getId());
        return called.startsWith("obsidian ") && called.contains(piece);
    }

    private static boolean here(Player player) {
        return player != null && Native950LeagueGates.regionAt(player.getX(), player.getY(), player.getPlane()) == 7;
    }

    /** The drakolith rocks south of Tai Bwo Wannai. Shilo Village is south of this box. */
    private static boolean taiBwo(Player player) {
        return player.getPlane() == 0 && player.getX() >= 2760 && player.getX() <= 2920
                && player.getY() >= 3000 && player.getY() <= 3120;
    }

    /** The gem rocks inside Shilo Village. */
    private static boolean shilo(Player player) {
        return player.getPlane() == 0 && player.getX() >= 2800 && player.getX() <= 2880
                && player.getY() >= 2930 && player.getY() <= 3005;
    }

    private static String name(int id) {
        try {
            ItemDefinitions definition = ItemDefinitions.getItemDefinitions(id);
            return definition == null || definition.getName() == null ? "" : definition.getName().toLowerCase(java.util.Locale.ROOT);
        } catch (RuntimeException missing) { return ""; }
    }

    private static String npcName(NPC npc) {
        try {
            String called = npc.getName();
            return called == null ? "" : called.toLowerCase(java.util.Locale.ROOT);
        } catch (RuntimeException missing) { return ""; }
    }

    private static void finish(Player player, int achievement) {
        if (!Native950Leagues.enabled() || player == null) return;
        try {
            Native950AchievementDefinitions.Definition defined = Native950AchievementDefinitions.get(achievement);
            if (defined != null && !defined.completion.isEmpty()) {
                Native950AchievementEvents.mark(player, achievement, 0);
                return;
            }
        } catch (RuntimeException missing) { }
        if (Native950Leagues.claimAchievement(player, achievement)) Native950Leagues.recount(player);
    }

    private static void count(Player player, int slot, int add, int target, int achievement) {
        if (!Native950Leagues.enabled() || player == null || add <= 0 || slot < 0 || slot > 4) return;
        int[] counts = counts(player);
        if (counts[slot] >= target) return;
        counts[slot] = (int) Math.min(target, (long) counts[slot] + add);
        byte[] raw = new byte[10];
        for (int i = 0; i < counts.length; i++) {
            raw[i * 2] = (byte) (counts[i] >> 8);
            raw[i * 2 + 1] = (byte) counts[i];
        }
        try { Native950FeatureState.put(player, COUNT_TAG, raw); }
        catch (IllegalArgumentException full) { return; }
        Native950Leagues.progressed(player, achievement, counts[slot], target);
        if (counts[slot] >= target) complete(player, achievement, target);
    }

    /**
     * The journal step for these rows is the whole total, so a single mark would store 1 and never claim.
     * Adding the total writes that step. A row with no such step is claimed directly.
     */
    private static void complete(Player player, int achievement, int target) {
        try {
            Native950AchievementDefinitions.Definition defined = Native950AchievementDefinitions.get(achievement);
            if (defined != null && !defined.completion.isEmpty() && defined.completion.get(0).target == target) {
                Native950AchievementEvents.add(player, achievement, 0, target);
                return;
            }
        } catch (RuntimeException missing) { }
        if (Native950Leagues.claimAchievement(player, achievement)) Native950Leagues.recount(player);
    }

    private static int[] counts(Player player) {
        byte[] raw = Native950FeatureState.stored(player).get(COUNT_TAG);
        int[] counts = new int[5];
        if (raw != null && raw.length >= 10)
            for (int i = 0; i < counts.length; i++)
                counts[i] = ((raw[i * 2] & 255) << 8) | (raw[i * 2 + 1] & 255);
        return counts;
    }
}
