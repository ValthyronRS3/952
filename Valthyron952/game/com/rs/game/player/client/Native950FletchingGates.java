package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Secondary requirements on 950 Fletching records (params 2641 / 2646).
 *
 * <p>Three of the five pairs the Fletching records use are quest requirements
 * (The Knight's Sword, Big Chompy Bird Hunting, Zogre Flesh Eaters). This engine implements only
 * three quests in total ({@code QuestManager.Quests}), none of them these, so a quest predicate
 * would make the rows permanently unreachable instead of merely gated; they are therefore
 * registered without a gate and listed by {@link #unenforced()} so the report can state it.
 *
 * <p>The one pair that has a route in this port is {@code 2641=62 2646=50}, the Slayer reward that
 * teaches broad arrows and broad-tipped bolts. It is bought from a Slayer master for
 * {@link #BROAD_COST} Slayer points and stored as one persisted bit.
 */
public final class Native950FletchingGates {
    /** Bit 0 of the persisted Fletching unlock mask: broad arrows and broad-tipped bolts. */
    public static final int BROAD_AMMUNITION = 1;
    /** Every bit this build defines; decode masks saved values down to it. Bits 1-6 hold the crystal knife's
     *  charges used (Native950FletchingPerks), so the saved byte format is unchanged. */
    public static final int UNLOCK_MASK = BROAD_AMMUNITION | (0x3F << 1);
    /** Slayer points the retail reward "Broader fletching" costs. */
    public static final int BROAD_COST = 300;

    private static final Map<String, String> UNENFORCED = unenforced0();

    private Native950FletchingGates() { }

    private static Map<String, String> unenforced0() {
        Map<String, String> map = new LinkedHashMap<String, String>();
        map.put("61/8", "The Knight's Sword (blurite crossbows, blurite bolts, jade bolts)");
        map.put("62/44", "Big Chompy Bird Hunting (ogre arrow shafts, flighted/ogre arrows, wolf bone arrowheads)");
        map.put("62/7", "Zogre Flesh Eaters (brutal arrows)");
        map.put("62/6", "Zogre Flesh Eaters (ogre composite bow)");
        // SKILLS15 fletching: Blisterwood and Havensilver records (requirements the port cannot check yet).
        map.put("62/45", "The Branches of Darkmeyer (blisterwood staff, polearm, stakes)");
        map.put("62/135", "The Lord of Vampyrium (blisterwood wand, orb, sickles, stock, stake-thrower crossbow)");
        map.put("62/142", "River of Blood (blisterwood shaft)");
        map.put("62/327", "Liat's havensilver schematic (Havenhythe is not native)");
        return java.util.Collections.unmodifiableMap(map);
    }

    /**
     * Retail requirements this port cannot check, keyed by the record's 2641/2646 pair. A "61/key" pair
     * (quest {@code key} completed) drops out of this list as soon as that quest is implemented natively,
     * because {@link #gate} then enforces it (The Knight's Sword, key 8, since the QUESTS100 pass).
     */
    public static Map<String, String> unenforced() {
        Map<String, String> open = new LinkedHashMap<String, String>();
        for (Map.Entry<String, String> e : UNENFORCED.entrySet()) {
            String[] pair = e.getKey().split("/");
            if ("61".equals(pair[0]) && Native950QuestRegistry.implemented(Integer.parseInt(pair[1]))) continue;
            if ("62".equals(pair[0]) && gate(62, Integer.parseInt(pair[1])) != null) continue; // SKILLS15 fletching: enforced now
            open.put(e.getKey(), e.getValue());
        }
        return java.util.Collections.unmodifiableMap(open);
    }

    /** The refusal supplier for a record's secondary requirement, or null when it is not enforced. */
    static Function<Player, String> gate(int type, int id) {
        // Param 2641 = 61: the record needs quest {@code id} completed (61/8 = The Knight's Sword, which the RS3
        // wiki gives for blurite crossbows and bolts: "Completed The Knight's Sword"). Enforced only for a quest
        // this port implements; an unimplemented quest would make the row permanently unreachable.
        if (type == 61 && Native950QuestRegistry.implemented(id)) {
            final int key = id;
            return new Function<Player, String>() {
                @Override public String apply(Player player) {
                    if (Native950QuestRegistry.status(player, key) == 2) return null;
                    Native950QuestCatalog.Quest quest = Native950QuestCatalog.get(key);
                    return "You need to complete " + (quest == null || quest.name.isEmpty() ? "a quest" : quest.name) + " to make this.";
                }
            };
        }
        if (type == 62 && id == 50) return new Function<Player, String>() {
            @Override public String apply(Player player) {
                return unlocked(player, BROAD_AMMUNITION) ? null
                        : "You need to learn how to fletch broad ammunition. A Slayer master teaches it for "
                        + BROAD_COST + " Slayer points.";
            }
        };
        // SKILLS15 fletching: Black stone arrows - "must first be purchased for 350,000 Dungeoneering tokens from the
        // Daemonheim Rewards shop" (wiki Black stone arrows); the native shop now sells the unlock (feature tag 365).
        if (type == 62 && id == 202) return Native950FletchingSkills15::blackStoneRefusal;
        // SKILLS15 fletching: Blisterwood quest requirements, one predicate each; enforced as soon as the quest is native.
        if (type == 62 && (id == 45 || id == 135 || id == 142)) {
            final int quest = id == 45 ? BRANCHES_OF_DARKMEYER : id == 135 ? LORD_OF_VAMPYRIUM : RIVER_OF_BLOOD;
            final boolean started = id == 142; // Blisterwood shaft: "During River of Blood"
            if (!Native950QuestRegistry.implemented(quest)) return null;
            return new Function<Player, String>() {
                @Override public String apply(Player player) {
                    int status = Native950QuestRegistry.status(player, quest);
                    if (status == 2 || started && status >= 1) return null;
                    Native950QuestCatalog.Quest q = Native950QuestCatalog.get(quest);
                    return "You need to " + (started ? "start " : "complete ") + (q == null || q.name.isEmpty() ? "a quest" : q.name) + " to make this.";
                }
            };
        }
        return null;
    }

    /** SKILLS15 fletching: quest catalogue keys behind the Blisterwood records' requirements 45/135/142. */
    static final int BRANCHES_OF_DARKMEYER = 184, LORD_OF_VAMPYRIUM = 216, RIVER_OF_BLOOD = 220;

    public static boolean unlocked(Player player, int bit) {
        return player != null && (player.getNative950FletchingUnlocks() & bit & UNLOCK_MASK) != 0;
    }

    /** Saved bits for this character; bounded to the bits this build defines. */
    public static int unlocks(Player player) {
        return player == null ? 0 : player.getNative950FletchingUnlocks() & UNLOCK_MASK;
    }

    public static void restore(Player player, int bits) {
        if (player != null) player.setNative950FletchingUnlocks(bits & UNLOCK_MASK);
    }

    /** Slayer-master reward route. Points are spent only after every precondition passes. */
    static String buyBroadAmmunition(Player player, NPC master) {
        if (player == null || !Native950Slayer.nearMaster(player, master)) return "Speak to a Slayer master nearby.";
        if (unlocked(player, BROAD_AMMUNITION)) return "You already know how to fletch broad ammunition.";
        if (!player.getNative950Slayer().spend(BROAD_COST)) return "This reward costs " + BROAD_COST + " Slayer points.";
        player.setNative950FletchingUnlocks(unlocks(player) | BROAD_AMMUNITION);
        return "You learn how to fletch broad arrows and broad-tipped bolts for " + BROAD_COST + " Slayer points.";
    }

    /** Development route for local testing; never spends points and never reaches a real account. */
    static String grantBroadAmmunition(Player player) {
        if (player == null) return "No character.";
        player.setNative950FletchingUnlocks(unlocks(player) | BROAD_AMMUNITION);
        return "Broad ammunition fletching unlocked for this session's character.";
    }
}
