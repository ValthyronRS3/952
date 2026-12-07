package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.ForceTalk;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.actions.divination.MemoryInfo;

/**
 * Varrock league tasks whose action already exists.
 *
 * <p>Zaida does not hand out a free clue, Elsie's dialogue never tells the story, there is no
 * Archaeology tutorial, Dig Site panning does not produce an uncut jade, and the easy and medium
 * sets need every task in those sets. Croesus, TzKal-Zuk, the Zamorakian Undercity floors and a
 * perfect Kerapac kill are not encounters a player can finish here. Those rows stay open.
 */
public final class Native950LeaguesVarrock {
    private static final int WIZARD = 4695, EARTH = 948, DOG = 943, IRON = 937, TEA = 4697, COOKS = 4699;
    private static final int DEMON = 3, BRIGHT = 4701, ESSENCE = 4700, ANIMICA = 4702;
    private static final int LENG = 4705, STAFF = 4704, EK = 4703, BOW = 5073, CAPES = 5075, ZUK_CAPE = 4822;
    private static final int KERAPAC = 2985, TIME_FLIES = 2989, GLACOR = 3027, SNOW = 3036;
    private static final int ZAMORAK = 3128, ZAMORAK_TEN = 3130, ENRAGE_500 = 5074, ENRAGE_1000 = 5076, WRATH = 3145;
    private static final int DEMON_SLAYER = 2, KILLS = 327;
    private static final int TEA_STALL = 635, IRON_ORE = 440, PURE = 7936, DARK_ANIMICA = 44832;

    private Native950LeaguesVarrock() { }

    static boolean hooked(int achievement) {
        switch (achievement) {
            case WIZARD:
            case EARTH:
            case DOG:
            case IRON:
            case TEA:
            case COOKS:
            case DEMON:
            case BRIGHT:
            case ESSENCE:
            case ANIMICA:
            case LENG:
            case STAFF:
            case EK:
            case BOW:
            case CAPES:
            case ZUK_CAPE:
            case KERAPAC:
            case TIME_FLIES:
            case GLACOR:
            case SNOW:
            case ZAMORAK:
            case ZAMORAK_TEN:
            case ENRAGE_500:
            case ENRAGE_1000:
            case WRATH:
                return true;
            default:
                return false;
        }
    }

    /** A dark wizard at the stone circle south of Varrock. */
    static void wizard(Player player, NPC npc) {
        if (npc == null || npc.getPlane() != 0) return;
        int id = npc.getId();
        if ((id == 8871 || id == 8872 || id == 8873 || id == 8874)
                && npc.getX() >= 3218 && npc.getX() <= 3236 && npc.getY() >= 3360 && npc.getY() <= 3380)
            finish(player, WIZARD);
    }

    /** Bones used on one of Varrock's stray dogs. Ashes and dogs in other cities do not count. */
    static boolean acceptsBone(NPC npc, int item) { return dog(npc) && bone(item); }

    static void bone(Player player, NPC npc, int item) {
        if (player == null || !acceptsBone(npc, item) || !player.getInventory().containsItem(item, 1)) return;
        if (!Native950Skilling.exchange(player, new Item[]{new Item(item, 1)}, new Item[0])) return;
        npc.setNextForceTalk(new ForceTalk("Woof woof!"));
        finish(player, DOG);
    }

    /** Iron from the mine south-west of Varrock. */
    static void mined(Player player, WorldObject rock, int item, int quantity) {
        if (rock == null || quantity <= 0) return;
        if (item == IRON_ORE && rock.getPlane() == 0
                && rock.getX() >= 3175 && rock.getX() <= 3188 && rock.getY() >= 3366 && rock.getY() <= 3378)
            finish(player, IRON);
        if (item == PURE) add(player, ESSENCE, quantity);
        if (item == DARK_ANIMICA && rock.getPlane() == 2
                && rock.getX() >= 2870 && rock.getX() <= 2885 && rock.getY() >= 12630 && rock.getY() <= 12650)
            add(player, ANIMICA, quantity);
    }

    /** A cup of tea stolen from the Varrock tea stall. */
    static void tea(Player player, WorldObject stall) {
        if (stall != null && stall.getId() == TEA_STALL && stall.getPlane() == 0
                && stall.getX() == 3269 && stall.getY() == 3410)
            finish(player, TEA);
    }

    /** The player was walked into the Cooks' Guild. */
    static void cooks(Player player) { finish(player, COOKS); }

    /** Demon Slayer, once that quest is actually complete. */
    static void quest(Player player, int key) { if (key == DEMON_SLAYER) finish(player, DEMON); }

    /** One bright memory converted at a rift. Harvesting it is not enough. */
    static void converted(Player player, MemoryInfo memory) {
        if (memory == MemoryInfo.BRIGHT) add(player, BRIGHT, 1);
    }

    /** Weapons and capes that were just worn. */
    static void equipped(Player player) {
        if (player == null) return;
        if (weapon(player, "dark shard of leng") || weapon(player, "dark sliver of leng")) finish(player, LENG);
        if (weapon(player, "fractured staff of armadyl")) finish(player, STAFF);
        if (weapon(player, "ek-zekkil")) finish(player, EK);
        if (weapon(player, "bow of the last guardian")) finish(player, BOW);
        if (cape(player, "igneous kal-ket") || cape(player, "igneous kal-xil")
                || cape(player, "igneous kal-mej") || cape(player, "igneous kal-mor"))
            finish(player, CAPES);
        if (cape(player, "igneous kal-zuk")) finish(player, ZUK_CAPE);
    }

    /** A Kerapac kill. Fifty of them finish Time Flies IV. */
    static void kerapac(Player player) {
        claim(player, KERAPAC);
        if (counted(player, 0, 50) >= 50) claim(player, TIME_FLIES);
    }

    /** An Arch-Glacor kill. Twenty-five hard-mode kills finish Snowfall III. */
    static void glacor(Player player, boolean hard) {
        claim(player, GLACOR);
        if (hard) add(player, SNOW, 1);
    }

    /**
     * A Zamorak, Lord of Chaos kill. Enrage tasks count a hard-mode kill at that enrage.
     * Wrath of Chaos is a solo kill at 4,000% or higher.
     */
    static void zamorak(Player player, boolean hard, int enrage, boolean solo) {
        claim(player, ZAMORAK);
        if (counted(player, 1, 10) >= 10) claim(player, ZAMORAK_TEN);
        if (!hard) return;
        if (enrage >= 500) claim(player, ENRAGE_500);
        if (enrage >= 1000) claim(player, ENRAGE_1000);
        if (solo && enrage >= 4000) claim(player, WRATH);
    }

    private static boolean dog(NPC npc) {
        if (npc == null || npc.getPlane() != 0) return false;
        int id = npc.getId();
        return (id == 5917 || id == 20497)
                && npc.getX() >= 3160 && npc.getX() <= 3290 && npc.getY() >= 3375 && npc.getY() <= 3530;
    }

    private static boolean bone(int item) {
        Native950PrayerRemains.Row row = Native950PrayerRemains.verified(item);
        return row != null && !row.ash;
    }

    private static boolean weapon(Player player, String name) {
        Item weapon = player.getEquipment().getItem(Equipment.SLOT_WEAPON);
        return weapon != null && named(weapon.getId(), name);
    }

    private static boolean cape(Player player, String name) {
        Item cape = player.getEquipment().getItem(Equipment.SLOT_CAPE);
        return cape != null && named(cape.getId(), name);
    }

    private static boolean named(int id, String name) {
        String worn = itemName(id);
        return worn.contains(name) && !worn.contains("broken") && !worn.contains("uncharged");
    }

    private static String itemName(int id) {
        try {
            ItemDefinitions definition = ItemDefinitions.getItemDefinitions(id);
            return definition == null || definition.getName() == null ? "" : definition.getName().toLowerCase(java.util.Locale.ROOT);
        } catch (RuntimeException missing) { return ""; }
    }

    /** Kerapac kills in the first pair of bytes, Zamorak kills in the second. Each stops at its task. */
    private static int counted(Player player, int slot, int cap) {
        if (!Native950Leagues.enabled() || player == null) return 0;
        byte[] raw = Native950FeatureState.stored(player).get(KILLS);
        int kerapac = 0, zamorak = 0;
        if (raw != null && raw.length >= 4) {
            kerapac = ((raw[0] & 255) << 8) | (raw[1] & 255);
            zamorak = ((raw[2] & 255) << 8) | (raw[3] & 255);
        }
        int next = slot == 0 ? kerapac : zamorak;
        if (next < cap) next++;
        if (slot == 0) kerapac = next;
        else zamorak = next;
        try {
            Native950FeatureState.put(player, KILLS, new byte[]{
                    (byte) (kerapac >>> 8), (byte) kerapac, (byte) (zamorak >>> 8), (byte) zamorak});
        } catch (IllegalArgumentException full) { }
        return next;
    }

    private static void add(Player player, int achievement, int amount) {
        if (!Native950Leagues.enabled() || player == null || amount <= 0) return;
        try { Native950AchievementEvents.add(player, achievement, 0, amount); }
        catch (RuntimeException ignored) { }
    }

    private static void claim(Player player, int achievement) {
        if (!Native950Leagues.enabled() || player == null) return;
        if (Native950Leagues.claimAchievement(player, achievement)) Native950Leagues.recount(player);
    }

    private static void finish(Player player, int achievement) {
        if (!Native950Leagues.enabled() || player == null) return;
        try {
            Native950AchievementDefinitions.Definition defined = Native950AchievementDefinitions.get(achievement);
            if (defined != null && !defined.completion.isEmpty() && defined.completion.get(0).ids.length == 1) {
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
        claim(player, achievement);
    }
}
