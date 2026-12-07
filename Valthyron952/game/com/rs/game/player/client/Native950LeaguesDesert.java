package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/**
 * Kharidian Desert: General league tasks whose action already exists.
 *
 * <p>An id belongs in {@link #hooked} only when that action is in this class, or named beside it.
 * Carpets (512), Simon pyramid tops (525) and the Pollnivneach spirit kalphite (528) finish through
 * the achievement journal. Heart of Gielinor bosses, Telos, the Magister, Kalphite King, khopesh
 * and rune darts finish through {@link Native950LeaguesGlobal}.
 */
public final class Native950LeaguesDesert {
    private static final int COUNT_TAG = 411;
    private static final int DT_BOSSES = 0;
    private static final int DESERT_TREASURE = 30;
    private static final int ICE_BARRAGE = 14823;
    /** Al Kharid mine gem rocks (mining-rock-map-950.tsv: 3295-3304, 3310-3317). */
    private static final int MINE_X0 = 3290, MINE_Y0 = 3305, MINE_X1 = 3310, MINE_Y1 = 3325;

    private Native950LeaguesDesert() { }

    static boolean hooked(int achievement) {
        switch (achievement) {
            case 512: case 525: case 528: // journal: carpet / Simon / spirit kalphite
            case 4127: case 4128: // gem rock, crocodile
            case 4124: case 4125: case 4126: // Pyramid Plunder rooms 1-3
            case 4136: case 4137: case 4138: // rooms 4-6
            case 4147: case 4148: // rooms 7-8
            case 4130: // Het's Oasis lap
            case 32: // Desert Treasure
            case 1324: case 1327: // Kalphite Queen + Bug Swatter III
            case 5018: case 4131: // Dominion Tower
            case 4139: // drygore
            case 4142: case 4143: case 4144: case 4145: // Heart of Gielinor weapons
            case 4151: // Ice Barrage in the desert
            case 1315: case 1318: // Kalphite King (Global)
            case 1350: case 1401: case 1411: case 1413: case 1415: case 5025: // Magister / Telos
            case 1713: case 1684: case 1688: case 1698: case 1702: case 1728: case 1734:
            case 4501: case 5021: case 5022:
                return true;
            default:
                return false;
        }
    }

    /** A gem delivered from a rock in the Al Kharid mine. */
    static void mined(Player player, WorldObject rock, int item, int quantity) {
        if (player == null || rock == null || quantity <= 0) return;
        if (!Native950AchievementCrafting.area(rock, MINE_X0, MINE_Y0, MINE_X1, MINE_Y1, 0)) return;
        String called = name(item);
        if (called.startsWith("uncut ") || called.equals("lapis lazuli gem"))
            finish(player, 4127);
    }

    /** A crocodile killed in the desert region. */
    static void killed(Player player, NPC npc) {
        if (player == null || npc == null) return;
        if (Native950LeagueGates.regionAt(npc.getX(), npc.getY(), npc.getPlane()) != 3) return;
        String called = npcName(npc);
        if (called.equals("crocodile") || called.startsWith("crocodile ")) finish(player, 4128);
    }

    /** Grand gold chest searched in Pyramid Plunder room N. */
    static void pyramidChest(Player player, int room) {
        if (player == null || room < 1 || room > 8) return;
        int[] ids = {0, 4124, 4125, 4126, 4136, 4137, 4138, 4147, 4148};
        finish(player, ids[room]);
    }

    /** A finished lap of the Het's Oasis agility course. */
    static void hetsLap(Player player) { finish(player, 4130); }

    /** Desert Treasure, catalogue key 30 -> league achievement 32. */
    static void quest(Player player, int key) {
        if (key == DESERT_TREASURE) finish(player, 32);
    }

    /** One Dominion Tower boss kill (hard match / endurance floor). */
    static void dominionBoss(Player player) {
        finish(player, 5018);
        count(player, DT_BOSSES, 1, 100, 4131);
    }

    /** Drygore or Heart of Gielinor weapons. */
    static void equipped(Player player, int item) {
        if (player == null) return;
        String called = name(item);
        if (called.startsWith("drygore ")) finish(player, 4139);
        if (called.equals("dragon rider lance")) finish(player, 4142);
        if (called.equals("wand of the cywir elders") || called.equals("orb of the cywir elders"))
            finish(player, 4143);
        if (called.equals("shadow glaive") || called.equals("off-hand shadow glaive"))
            finish(player, 4144);
        if (called.equals("blade of nymora") || called.equals("blade of avaryss")
                || called.equals("off-hand blade of nymora") || called.equals("off-hand blade of avaryss"))
            finish(player, 4145);
    }

    /** Ice Barrage cast while standing in the surface desert. */
    static void iceBarrage(Player player, Native950Magic.Spell spell) {
        if (player == null || spell == null || spell.struct != ICE_BARRAGE) return;
        if (!Native950AchievementDesertCombat.desert(player)) return;
        finish(player, 4151);
    }

    private static String name(int id) {
        try {
            ItemDefinitions definition = ItemDefinitions.getItemDefinitions(id);
            return definition == null || definition.getName() == null ? ""
                    : definition.getName().toLowerCase(java.util.Locale.ROOT);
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
        if (!Native950Leagues.enabled() || player == null || add <= 0 || slot != DT_BOSSES) return;
        try {
            Native950AchievementDefinitions.Definition defined = Native950AchievementDefinitions.get(achievement);
            if (defined != null && !defined.completion.isEmpty() && defined.completion.get(0).target == target) {
                Native950AchievementEvents.add(player, achievement, 0, add);
                return;
            }
        } catch (RuntimeException missing) { }
        int[] counts = counts(player);
        if (counts[slot] >= target) return;
        counts[slot] = (int) Math.min(target, (long) counts[slot] + add);
        byte[] raw = new byte[2];
        raw[0] = (byte) (counts[slot] >> 8);
        raw[1] = (byte) counts[slot];
        try { Native950FeatureState.put(player, COUNT_TAG, raw); }
        catch (IllegalArgumentException full) { return; }
        Native950Leagues.progressed(player, achievement, counts[slot], target);
        if (counts[slot] >= target) finish(player, achievement);
    }

    private static int[] counts(Player player) {
        byte[] raw = Native950FeatureState.stored(player).get(COUNT_TAG);
        int[] counts = new int[1];
        if (raw != null && raw.length >= 2)
            counts[0] = ((raw[0] & 255) << 8) | (raw[1] & 255);
        return counts;
    }
}
