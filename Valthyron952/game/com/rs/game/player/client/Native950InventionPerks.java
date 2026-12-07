package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.actions.invention.InventionData.Gizmo;
import com.rs.game.player.actions.invention.InventionData.Perk;

/**
 * Which perks a player currently has, and how strongly (wiki Perks: "most perks provide a general effect to the
 * player instead of affecting a specific item. These perks do not stack with themselves, and the gizmo with the
 * highest rank will take priority").
 *
 * <p>A perk counts only on an augmented item that is worn and powered by the charge pack
 * ({@link Native950ChargePack#powered}); a gizmo on an unpowered item does nothing. Perks that "activate 10% more
 * frequently" on a level-20 item (DB column 8, wiki Equipment level#Perk benefits) are reported with that flag so
 * callers can scale their chance by 1.1.
 */
public final class Native950InventionPerks {
    public static final int BITING = 3, ERUPTIVE = 4, HONED = 5, LUCKY = 6, UNDEAD_SLAYER = 7, DRAGON_SLAYER = 8, DEMON_SLAYER = 9,
            LOOTING = 13, ENLIGHTENED = 14, GLOW_WORM = 15, HOARDING = 17, TAUNTING = 18, MOBILE = 20, SCAVENGING = 24,
            TURTLING = 25, BRIEF_RESPITE = 26, WISE = 27, EFFICIENT = 28, ABSORBATIVE = 29, PRECISE = 30, BRASSICAN = 32,
            GENOCIDAL = 34, CRACKLING = 35, IMPATIENT = 36, INVIGORATING = 37, VENOMBLOOD = 38, DEVOTED = 39, SPENDTHRIFT = 40,
            SHIELD_BASHING = 41, ULTIMATUMS = 42, ENERGISING = 44, TROPHY_TAKERS = 45, CLEAR_HEADED = 46, REFLEXES = 47,
            BULWARK = 48, PREPARATION = 49, FURNACE = 52, POLISHING = 53, IMP_SOULED = 55, REFINED = 57, CHARITABLE = 58,
            CAROMING = 60, AFTERSHOCK = 61, LUNGING = 62, PLANTED_FEET = 63, ENHANCED_EFFICIENT = 64, FLANKING = 65,
            ENHANCED_DEVOTED = 66, CRYSTAL_SHIELD = 67, RAPID = 68, TINKER = 69, PYROMANIAC = 70, BREAKDOWN = 71, PROSPER = 72,
            RELENTLESS = 73, RUTHLESS = 74, FORTUNE = 75, EQUILIBRIUM = 76, SCRAPS = 77, CARELESS = 78, EXPLOSIVE = 79,
            OBLIVIOUS = 80, WILD_RUNES = 81, PRESERVATIONIST = 82, HASTY = 83, NATURALIST = 84;
    /** Equipment slots whose augmented items carry gizmos: main hand, body, off hand, legs. */
    static final int[] SLOTS = {3, 4, 5, 7};

    private Native950InventionPerks() {}

    /** The highest rank of {@code perkId} across the player's powered augmented equipment (0 = absent). */
    public static int rank(Player p, int perkId) { return best(p, perkId)[0]; }

    /** True when the highest rank found sits on a level-20 item and the perk is one the level-20 boost helps. */
    public static boolean boosted(Player p, int perkId) { return best(p, perkId)[1] == 1; }

    /** rank x perRank, x1.1 when boosted (wiki: the level-20 boost is multiplicative on the activation chance). */
    public static double chance(Player p, int perkId, double perRank) {
        int[] b = best(p, perkId);
        return b[0] * perRank * (b[1] == 1 ? 1.1 : 1.0);
    }

    static int[] best(Player p, int perkId) {
        int rank = 0, boost = 0;
        if (p == null || !p.isNative950() || p.getEquipment() == null) return new int[]{0, 0};
        for (int slot : SLOTS) {
            Item item = p.getEquipment().getItem(slot);
            int r = rankOn(item, perkId);
            if (r <= 0 || !Native950ChargePack.powered(p, item)) continue;
            int b = level20(p, item, perkId) ? 1 : 0;
            if (r > rank || r == rank && b > boost) { rank = r; boost = b; }
        }
        return new int[]{rank, boost};
    }

    /** The perk's rank installed on one item (any gizmo), 0 when absent. No power check. */
    public static int rankOn(Item item, int perkId) {
        if (item == null || item.getInventionData() == null || item.getInventionData().getGizmos() == null) return 0;
        int rank = 0;
        for (Gizmo g : item.getInventionData().getGizmos()) if (g != null && g.getPerks() != null)
            for (Perk perk : g.getPerks()) if (perk != null && perk.getId() == perkId) rank = Math.max(rank, perk.getRank());
        return rank;
    }

    static boolean level20(Player p, Item item, int perkId) {
        Native950InventionPerkData.PerkDef def = Native950InventionPerkData.perk(perkId);
        return def != null && def.level20Boost && Native950ChargePack.itemLevel(p, item) >= 20;
    }

    static double helpfulTrigger(Player p, Item item, int perkId, double perRank) {
        int rank = rankOn(item, perkId);
        if (rank == 0) return 0;
        double scale = level20(p, item, perkId) ? 1.1 * Native950LeagueRelics.helpfulPerkBoost(p) : 1.0;
        return rank * perRank * scale;
    }

    /** A tool perk on the augmented tool actually in use (equipped main hand), powered. */
    public static int toolRank(Player p, Item tool, int perkId) {
        if (p == null || tool == null || !Native950ChargePack.powered(p, tool)) return 0;
        return rankOn(tool, perkId);
    }

    public static double toolChance(Player p, Item tool, int perkId, double perRank) {
        int rank = toolRank(p, tool, perkId);
        return rank == 0 ? 0 : rank * perRank * (level20(p, tool, perkId) ? 1.1 * Native950LeagueRelics.helpfulPerkBoost(p) : 1.0);
    }

    /** The augmented tool the player is currently wielding (main hand), or null. */
    public static Item wieldedTool(Player p) {
        if (p == null || p.getEquipment() == null) return null;
        Item held = p.getEquipment().getItem(3);
        return held != null && Native950InventionItems.kind(held.getId()) == 3 && Native950ChargePack.universal(held) ? held : null;
    }
}
