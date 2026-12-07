package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.utils.Utils;

/**
 * Lumbridge league tasks whose action already exists.
 *
 * <p>An id belongs in {@link #hooked} only when the action that finishes it is in this class,
 * or named in the comment beside it. {@code ;;nxt leagues status} reads that list for the area
 * you are standing in. A task that is not listed stays open until its action is hooked.
 */
public final class Native950LeaguesLumbridge {
    /** Hans's age line, with the four placeholders still in the transcript. */
    private static final String AGE =
            "You've spent x days, x hours, x minutes in the world since you arrived x days ago.";
    /** Giant rats and giant spiders placed by the Lumbridge table, plus the goblin ids from that table. */
    private static final int RAT_A = 20500, RAT_B = 20501, SPIDER = 20499;

    private Native950LeaguesLumbridge() { }

    /** Water, cosmic and Puro-Puro counts. Tag 321 is the league save. */
    private static final int COUNT_TAG = 322;
    private static final int IRON = 440, WATER = 555, COSMIC = 564, BUTTER = 6697, CAKE = 1891;
    private static final int JACQUELYN = 27734, BLOOD_PACT = 170, SHEEP_SHEARER = 263, MAGIC_SEED = 5316;
    private static final int DRAGON_CROSSBOW = 25917;

    /**
     * True when a gameplay action completes this league task.
     * 4649 is the tutorial, finished by claiming the first relic.
     * 811 is a steel bar at the Lumbridge furnace. 816 is rat meat on a fire in the swamp.
     * 828 is a willow at the tree east of the castle ({@link Native950AchievementForestry}).
     * 837 is a mithril platebody on the jailhouse-sewer anvil ({@link Native950AchievementCrafting}).
     * 4670 is Enter Zanaris via Lumbridge Swamp ({@link #zanaris}).
     */
    static boolean hooked(int achievement) {
        switch (achievement) {
            case 4649:
            case 811:
            case 813:
            case 816:
            case 4667:
            case 4668:
            case 4669:
            case 4671:
            case 809:
            case 817:
            case 4676:
            case 4679:
            case 4678:
            case 4681:
            case 4672:
            case 175:
            case 263:
            case 4677:
            case 4680:
            case 828:
            case 837:
            case 4683:
            case 4675:
            case 4685:
            case 4280:
            case 4670:
                return true;
            default:
                return false;
        }
    }

    /** Most-damage credit from the ordinary death receipt. */
    static void killed(Player player, NPC npc) {
        if (npc == null) return;
        award(player, npc.getId(), npc.getX(), npc.getY(), npc.getPlane());
    }

    /**
     * Swamp is the rat-meat fire box (y at most 3198), widened by the 5-tile wander on the
     * Lumbridge rat and spider rows. Town is the goblin and town-spider rows with the same wander.
     * A giant rat beside the castle is outside the swamp, so it does not count.
     */
    static void award(Player player, int npcId, int x, int y, int plane) {
        if (!Native950Leagues.enabled() || player == null || plane != 0 || Native950Instances.of(player) != null) return;
        boolean swamp = x >= 3140 && x <= 3263 && y >= 3138 && y <= 3198;
        boolean town = x >= 3136 && x <= 3268 && y >= 3208 && y <= 3290;
        if (swamp && (npcId == RAT_A || npcId == RAT_B)) Native950AchievementEvents.mark(player, 813, 0);
        if (town && goblin(npcId)) Native950AchievementEvents.mark(player, 4667, 0);
        if ((swamp || town) && npcId == SPIDER) Native950AchievementEvents.mark(player, 4668, 0);
    }

    /** A bucket was actually exchanged for milk. */
    static void milked(Player player) {
        if (Native950Leagues.enabled() && player != null) Native950AchievementEvents.mark(player, 4669, 0);
    }

    /**
     * Hans's age page. The transcript still says "x days"; this fills it from the character's
     * creation time and completes the task when that line is shown.
     */
    public static String age(Player player, NPC npc, String text) {
        return age(player, npc == null ? null : npc.getName(), text);
    }

    static String age(Player player, String name, String text) {
        if (player == null || text == null || !text.contains("x days") || !text.contains("x hours")
                || !text.contains("x minutes") || !text.contains("since you arrived")) return text;
        if (name != null && name.length() > 0 && !name.toLowerCase(java.util.Locale.ROOT).contains("hans")
                && !AGE.equals(text)) return text;
        long created = player.getCreationDate();
        long elapsed = created <= 0 ? 0 : Math.max(0, Utils.currentTimeMillis() - created);
        long minutes = elapsed / 60000L;
        long days = minutes / (60L * 24L);
        long hours = (minutes / 60L) % 24L;
        long mins = minutes % 60L;
        finish(player, 4671);
        return "You've spent " + span(days, "day") + ", " + span(hours, "hour") + ", " + span(mins, "minute")
                + " in the world since you arrived " + span(days, "day") + " ago.";
    }

    /** Iron ore from the mine south-west of Lumbridge Swamp. */
    static void mined(Player player, int ore) {
        if (ore != IRON || player == null || player.getPlane() != 0) return;
        if (player.getX() >= 3110 && player.getX() <= 3175 && player.getY() >= 3130 && player.getY() <= 3175)
            finish(player, 809);
    }

    /** Water runes at the Water Altar, and cosmic runes at the cosmic altar. One rune opens 817; fifty opens the batch. */
    static void runes(Player player, int rune, int amount) {
        if (player == null || player.getPlane() != 0 || amount <= 0) return;
        if (rune == WATER && box(player, 3460, 4810, 3510, 4860)) {
            finish(player, 817);
            count(player, 0, amount, 50, 4676);
        }
        if (rune == COSMIC && box(player, 2100, 4800, 2180, 4865)) count(player, 1, amount, 50, 4679);
    }

    /** A pat of butter from the Lumbridge dairy churn. */
    static void butter(Player player, int x, int y, int plane, int product) {
        if (product == BUTTER && plane == 0 && x >= 3210 && x <= 3240 && y >= 3280 && y <= 3310)
            finish(player, 4678);
    }

    /** A cake from the Cook-o-matic range in Lumbridge Castle. */
    static void cake(Player player) { finish(player, 4681); }

    /** A finished task whose master is Jacquelyn. */
    static void slayer(Player player, int master) { if (master == JACQUELYN) finish(player, 4672); }

    /** Blood Pact (quest 170) and Sheep Shearer (quest 263) when the quest is actually complete. */
    static void quest(Player player, int key) {
        if (key == BLOOD_PACT) finish(player, 175);
        if (key == SHEEP_SHEARER) finish(player, 263);
    }

    /** A H.A.M. member's pocket, or a Dorgeshuun lantern taken from a cave goblin. */
    static void stolen(Player player, String key, Item[] loot) {
        if (key == null) return;
        if ("MALE_HAM".equals(key) || "FEMALE_HAM".equals(key)) finish(player, 4677);
        if (!"CAVE_GOBLIN".equals(key) || loot == null) return;
        for (Item item : loot) {
            if (item == null) continue;
            int id = item.getId();
            if (id >= 10960 && id <= 10965) { finish(player, 4680); return; }
        }
    }

    /** Check-health on a magic tree in the Lumbridge patch. */
    static void checkedTree(Player player, int seed, int x, int y, int plane) {
        if (seed == MAGIC_SEED && plane == 0 && x >= 3188 && x <= 3205 && y >= 3222 && y <= 3240)
            finish(player, 4683);
    }

    /** An impling caught inside the Puro-Puro maze. Twenty complete the task. */
    static void impling(Player player) {
        if (player != null && player.getX() >= 2500 && player.getX() <= 2700
                && player.getY() >= 4250 && player.getY() <= 4450)
            count(player, 2, 1, 20, 4675);
    }

    /** The strung dragon crossbow. */
    static void equipped(Player player, int item) { if (item == DRAGON_CROSSBOW) finish(player, 4685); }

    /** Enter Zanaris via the Lumbridge Swamp shed (Dramen/Lunar staff). */
    static void zanaris(Player player) { finish(player, 4670); }

    /** The Home Teleport arrival at the Lumbridge lodestone. */
    static void home(Player player, WorldTile arrival) {
        if (!Native950Leagues.enabled() || player == null || arrival == null) return;
        try {
            for (Native950Lodestones.Destination destination : Native950Lodestones.destinations()) {
                if ("Lumbridge".equals(destination.name) && destination.arrival().matches(arrival)) {
                    finish(player, 4280);
                    return;
                }
            }
        } catch (RuntimeException missing) { }
    }

    private static String span(long n, String unit) { return n + " " + unit + (n == 1 ? "" : "s"); }

    private static boolean box(Player player, int x1, int y1, int x2, int y2) {
        return player.getX() >= x1 && player.getX() <= x2 && player.getY() >= y1 && player.getY() <= y2;
    }

    /** Completes the league task. An achievement-journal row is used when the cache has one. */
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
        if (!Native950Leagues.enabled() || player == null || add <= 0 || slot < 0 || slot > 2) return;
        int[] counts = counts(player);
        if (counts[slot] >= target) return;
        counts[slot] = (int) Math.min(target, (long) counts[slot] + add);
        byte[] raw = new byte[] {
                (byte) (counts[0] >> 8), (byte) counts[0],
                (byte) (counts[1] >> 8), (byte) counts[1],
                (byte) counts[2]};
        try { Native950FeatureState.put(player, COUNT_TAG, raw); }
        catch (IllegalArgumentException full) { return; }
        if (counts[slot] >= target) finish(player, achievement);
    }

    private static int[] counts(Player player) {
        byte[] raw = Native950FeatureState.stored(player).get(COUNT_TAG);
        int[] counts = new int[3];
        if (raw != null && raw.length >= 5) {
            counts[0] = ((raw[0] & 255) << 8) | (raw[1] & 255);
            counts[1] = ((raw[2] & 255) << 8) | (raw[3] & 255);
            counts[2] = raw[4] & 255;
        }
        return counts;
    }

    private static boolean goblin(int id) {
        return id == 11232 || id == 11234 || id == 11236 || id == 11238 || id == 11240
                || id == 12353 || id == 12355 || id == 12357;
    }
}
