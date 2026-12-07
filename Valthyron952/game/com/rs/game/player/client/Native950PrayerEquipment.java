package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Prayer equipment that acts on burials and kills (SKILLS11 prayer pass; RS3 wiki pages fetched 28 Sep 2026).
 *
 * <h2>Dungeoneering bone necklaces</h2>
 * Worn in the neck slot they restore prayer points "when burying certain bones", by hand or through the
 * [[Bonecrusher]] ("The bonecrusher can be used together with the twisted bird necklace, split dragontooth
 * necklace, and demon horn necklace to regain Prayer points"). Per-bone points, quoted from each page:
 * <ul>
 * <li>[[Twisted bird skull necklace]] (19886): 50 for normal, burnt, bat, big, baby dragon, wyvern, dragon,
 *     ourg and frost dragon bones.</li>
 * <li>[[Split dragontooth necklace]] (19887): 50 normal/burnt/bat; 100 big/baby dragon/jogre/wyvern; 100
 *     dragon, dinosaur, dagannoth, ourg, airut, frost dragon, hardened dragon, reinforced dragon and
 *     dragonkin; "0 Prayer points for burying wolf bones".</li>
 * <li>[[Demon horn necklace]] (19888): 50 normal/burnt/bat ("It does not work for wolf bones"); 100
 *     big/baby dragon/jogre/wyvern; 150 dragon, dinosaur, dagannoth, ourg, airut, frost dragon, hardened and
 *     reinforced dragon bones.</li>
 * </ul>
 * "After the quest Pieces of Hate, the holy wrench boosts the amount of prayer restored from the Dungeoneering
 * prayer necklaces by 10% as long as the wrench is either worn or in the inventory." Pieces of Hate is not a
 * native quest, so under the standing rule the gate is coded ({@link #piecesOfHateComplete}) but open.
 * "Manually scattering ashes will not restore prayer points"; the ash and ghost rows belong to the attuned
 * ectoplasmator, which is not built (it needs a charge store).
 *
 * <h2>Dragon Rider amulet</h2>
 * [[Dragon Rider amulet]] (30929): "double experience from burying dragon bones, baby dragon bones, frost
 * dragon bones, hardened dragon bones, reinforced dragon bones, and dragonkin bones. It only works with
 * burial, whether by hand or bonecrusher"; "it cancels the auto-sanctifier and powder of burials effects, and
 * Dragon Rider amulet will take priority."
 *
 * <h2>Ectoplasmator</h2>
 * [[Ectoplasmator]] (25354), carried in the backpack or worn in the pocket slot, "will give Prayer experience
 * after killing most ghosts, similar to the bonecrusher": 4.5 XP for ghosts, ghasts, banshees, tortured
 * souls, the Mort'ton shades and death wings; 15 XP for aberrant spectres, the spiritual mages/rangers/
 * warriors, the Barrows brothers, tormented wraiths, revenants and risen ghosts (wiki "Prayer experience"
 * table). It "does not work with the Dungeoneering prayer necklaces".
 */
public final class Native950PrayerEquipment {
    public static final int TWISTED_BIRD_SKULL_NECKLACE = 19886, SPLIT_DRAGONTOOTH_NECKLACE = 19887,
            DEMON_HORN_NECKLACE = 19888, DRAGON_RIDER_AMULET = 30929, HOLY_WRENCH = 6714, ECTOPLASMATOR = 25354;

    /** Bone ids (the bury rows of prayer-remains-950.tsv, verified by name in dumps/items.txt). */
    static final int BONES = 526, BURNT_BONES = 528, BAT_BONES = 530, BIG_BONES = 532, BABY_DRAGON_BONES = 534,
            DRAGON_BONES = 536, JOGRE_BONES = 3125, OURG_BONES = 4834, OURG_BONES_2 = 14793, DAGANNOTH_BONES = 6729,
            WYVERN_BONES = 6812, FROST_DRAGON_BONES = 18832, AIRUT_BONES = 30209, HARDENED_DRAGON_BONES = 35008,
            REINFORCED_DRAGON_BONES = 35010, DINOSAUR_BONES = 48075, DRAGONKIN_BONES = 51858;

    private static final Map<Integer, Integer> TWISTED = new HashMap<>(), SPLIT = new HashMap<>(), DEMON = new HashMap<>();
    private static final int[] DRAGON_RIDER = {DRAGON_BONES, BABY_DRAGON_BONES, FROST_DRAGON_BONES, HARDENED_DRAGON_BONES,
            REINFORCED_DRAGON_BONES, DRAGONKIN_BONES};

    static {
        for (int id : new int[]{BONES, BURNT_BONES, BAT_BONES, BIG_BONES, BABY_DRAGON_BONES, WYVERN_BONES, DRAGON_BONES,
                OURG_BONES, OURG_BONES_2, FROST_DRAGON_BONES}) TWISTED.put(id, 50);
        for (int id : new int[]{BONES, BURNT_BONES, BAT_BONES}) { SPLIT.put(id, 50); DEMON.put(id, 50); }
        for (int id : new int[]{BIG_BONES, BABY_DRAGON_BONES, JOGRE_BONES, WYVERN_BONES}) { SPLIT.put(id, 100); DEMON.put(id, 100); }
        for (int id : new int[]{DRAGON_BONES, DINOSAUR_BONES, DAGANNOTH_BONES, OURG_BONES, OURG_BONES_2, AIRUT_BONES,
                FROST_DRAGON_BONES, HARDENED_DRAGON_BONES, REINFORCED_DRAGON_BONES}) { SPLIT.put(id, 100); DEMON.put(id, 150); }
        SPLIT.put(DRAGONKIN_BONES, 100); // listed for the split dragontooth necklace only
    }

    private Native950PrayerEquipment() { }

    /** Prayer points one bone restores through {@code necklace}, before the holy wrench; 0 when none. */
    public static int necklacePoints(int necklace, int boneId) {
        Map<Integer, Integer> table = necklace == TWISTED_BIRD_SKULL_NECKLACE ? TWISTED
                : necklace == SPLIT_DRAGONTOOTH_NECKLACE ? SPLIT : necklace == DEMON_HORN_NECKLACE ? DEMON : null;
        Integer points = table == null ? null : table.get(boneId);
        return points == null ? 0 : points;
    }

    /** Standing quest rule: Pieces of Hate is not native, so the wrench's gate is coded but open. */
    static boolean piecesOfHateComplete(Player player) { return true; }

    static boolean holyWrench(Player player) {
        try {
            if (player.getInventory() != null && player.getInventory().containsItem(HOLY_WRENCH, 1)) return true;
            for (Item item : player.getEquipment().getItems().getItems()) if (item != null && item.getId() == HOLY_WRENCH) return true;
        } catch (RuntimeException unavailable) { return false; }
        return false;
    }

    /** Points {@code count} buried bones restore for this player right now (necklace worn, wrench +10%). */
    public static int restoredPoints(Player player, int boneId, int count) {
        if (player == null || player.getEquipment() == null || count < 1) return 0;
        int per = necklacePoints(player.getEquipment().getAmuletId(), boneId);
        if (per <= 0) return 0;
        if (holyWrench(player) && piecesOfHateComplete(player)) per = per * 110 / 100;
        return per * count;
    }

    /** A burial (by hand or bonecrusher): restore the necklace's points. Returns the points restored. */
    public static int buried(Player player, int boneId, int count) {
        int points = restoredPoints(player, boneId, count);
        if (points <= 0 || player.getPrayer() == null) return 0;
        int before = player.getPrayer().getPrayerpoints();
        player.getPrayer().restorePrayer(points);
        return player.getPrayer().getPrayerpoints() - before;
    }

    /** True when a worn Dragon Rider amulet doubles this bone's burial experience. */
    public static boolean dragonRider(Player player, int boneId) {
        if (player == null || player.getEquipment() == null || player.getEquipment().getAmuletId() != DRAGON_RIDER_AMULET) return false;
        for (int id : DRAGON_RIDER) if (id == boneId) return true;
        return false;
    }

    // ------------------------------------------------------------------ ectoplasmator

    private static final String[] GHOSTS_4_5 = {"ghost", "ghast", "banshee", "mighty banshee", "tortured soul",
            "loar shade", "phrin shade", "riyl shade", "asyn shade", "fiyr shade", "death wing"};
    private static final String[] GHOSTS_15 = {"aberrant spectre", "spiritual mage", "spiritual ranger",
            "spiritual warrior", "ahrim the blighted", "dharok the wretched", "guthan the infested", "karil the tainted",
            "torag the corrupted", "verac the defiled", "akrisae the doomed", "linza the disgraced", "tormented wraith",
            "risen ghost"};

    /** Ectoplasmator experience for a creature name, 0 when it is not on the wiki table. */
    public static double ectoplasmatorXp(String npcName) {
        if (npcName == null) return 0;
        String name = npcName.trim().toLowerCase(Locale.ROOT);
        for (String ghost : GHOSTS_4_5) if (ghost.equals(name)) return 4.5;
        for (String ghost : GHOSTS_15) if (ghost.equals(name)) return 15;
        return name.startsWith("revenant ") ? 15 : 0;
    }

    static boolean carriesEctoplasmator(Player player) {
        try {
            if (player.getInventory() != null && player.getInventory().containsItem(ECTOPLASMATOR, 1)) return true;
            Item pocket = player.getEquipment() == null ? null : player.getEquipment().getItem(Equipment.SLOT_POCKET);
            return pocket != null && pocket.getId() == ECTOPLASMATOR;
        } catch (RuntimeException unavailable) { return false; }
    }

    /** A native kill credited to {@code player}: the ectoplasmator's Prayer experience. Returns the XP given. */
    public static double onKill(Player player, NPC npc) {
        if (Native950PrayerAttuned.onKill(player, npc)) return 0; // SKILLS11P2 prayer: a charged attuned ectoplasmator takes the kill
        if (player == null || !player.isNative950() || npc == null || !carriesEctoplasmator(player)) return 0;
        String name;
        try { name = npc.getName(); }
        catch (RuntimeException unavailable) { return 0; }
        double xp = ectoplasmatorXp(name);
        if (xp <= 0) return 0;
        // The wiki quotes no chat line for the ectoplasmator ("no animation or anything similar", like the
        // bonecrusher), so none is invented here.
        player.getSkills().addXp(Skills.PRAYER, xp);
        return xp;
    }
}
