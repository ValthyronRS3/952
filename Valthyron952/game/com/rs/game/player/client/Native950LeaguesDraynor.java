package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.actions.divination.DivinationConvert.ConvertMode;
import com.rs.game.player.actions.divination.MemoryInfo;

/**
 * Draynor league tasks whose action already exists.
 *
 * <p>The yellow wizard is not in the native Runespan, so that row stays open.
 */
public final class Native950LeaguesDraynor {
    private static final int PALE_ENERGY = 4653, NED_ROPE = 4651, NECROMANCY = 3287, SHRIMP = 800;
    private static final int FIRE = 4652, TOWER = 798, DEMON = 4650, NATURE = 4656, DUST = 4657;
    private static final int OUTFIT = 4662, POUCH = 4660, DEATH = 4658, PLATFORM = 4659;
    private static final int QUEST = 332;
    private static final int FIRE_ESSLING = 15407, NATURE_ESSHOUND = 15412, DEATH_ESSWRAITH = 15414;
    private static final int TOWER_DEMON = 16207;
    private static final int HAT = 21517, ROBE = 21516, SKIRT = 21518, BOOTS = 21519;

    private Native950LeaguesDraynor() { }

    static boolean hooked(int achievement) {
        switch (achievement) {
            case PALE_ENERGY:
            case NED_ROPE:
            case NECROMANCY:
            case SHRIMP:
            case FIRE:
            case TOWER:
            case DEMON:
            case NATURE:
            case DUST:
            case OUTFIT:
            case POUCH:
            case DEATH:
            case PLATFORM:
                return true;
            default:
                return false;
        }
    }

    /** A pale memory was converted into energy. Experience conversions do not count. */
    static void converted(Player player, MemoryInfo memory, ConvertMode mode) {
        if (memory == MemoryInfo.PALE && mode == ConvertMode.CONVERT_TO_ENERGY) finish(player, PALE_ENERGY);
    }

    /** Wool used on Ned in Draynor. */
    static boolean acceptsWool(NPC npc, int item) { return Native950NedRope.acceptsWool(npc, item); }

    /**
     * Four balls of wool become one rope (no coin fee). Wiki: Ned strands four balls of wool, or
     * sells a rope for 15 coins as a separate offer.
     */
    public static boolean rope(Player player) { return Native950NedRope.makeRope(player); }

    /** A rope Ned made from wool; finishes the Draynor league row once. */
    static void madeRope(Player player) { finish(player, NED_ROPE); }

    /** Necromancy! when that quest is actually complete. */
    static void quest(Player player, int key) { if (key == QUEST) finish(player, NECROMANCY); }

    /** A creature siphon that produced a rune. Nodes and other creatures do not count. */
    static void siphoned(Player player, int npc) {
        if (npc == FIRE_ESSLING) finish(player, FIRE);
        else if (npc == NATURE_ESSHOUND) finish(player, NATURE);
        else if (npc == DEATH_ESSWRAITH) finish(player, DEATH);
    }

    /** The Wizards' Tower beam landing on the roof. */
    static void climbed(Player player, WorldTile arrival) {
        if (arrival != null && arrival.getPlane() == 3 && arrival.getX() == 3102 && arrival.getY() == 3155)
            finish(player, TOWER);
    }

    /** The lesser demon on the first floor of the Wizards' Tower. */
    static void demon(Player player, NPC npc) {
        if (npc != null && npc.getId() == TOWER_DEMON && npc.getPlane() == 1
                && npc.getX() >= 3096 && npc.getX() <= 3124 && npc.getY() >= 3144 && npc.getY() <= 3170)
            finish(player, DEMON);
    }

    /** Rune dust actually taken from a runesphere siphon. */
    static void runeDust(Player player) { finish(player, DUST); }

    /** The four master runecrafter pieces worn together. */
    static void outfit(Player player) {
        if (player == null) return;
        Item hat = player.getEquipment().getItem(Equipment.SLOT_HAT);
        Item robe = player.getEquipment().getItem(Equipment.SLOT_CHEST);
        Item skirt = player.getEquipment().getItem(Equipment.SLOT_LEGS);
        Item boots = player.getEquipment().getItem(Equipment.SLOT_FEET);
        if (hat != null && hat.getId() == HAT && robe != null && robe.getId() == ROBE
                && skirt != null && skirt.getId() == SKIRT && boots != null && boots.getId() == BOOTS)
            finish(player, OUTFIT);
    }

    /** The massive pouch bought from the Runespan shop. */
    static void pouch(Player player) { finish(player, POUCH); }

    /** A crossing that used a greater conjuration platform. */
    static void platform(Player player, Native950Runespan.Platform type) {
        if (type == Native950Runespan.Platform.GREATER_CONJURATION) finish(player, PLATFORM);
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
