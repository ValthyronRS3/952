package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * SKILLS11 slayer: assembling Slayer helmets ([[Slayer helmet]] and [[Full slayer helmet]] {{Infobox Recipe}}):
 * use one part on another with every part in the backpack; 55 Crafting (boostable), 0 XP, Smoking Kills, and the
 * "Learn how to craft Slayer helmets" unlock (400 Slayer points, {@link Native950SlayerRewards.Learn#HELM_CRAFTING}).
 * The black mask "must be uncharged" (8921, not the (10)-(1) forms).
 */
public final class Native950SlayerHelmetCrafting {
    private Native950SlayerHelmetCrafting() { }

    static final int SPINY_HELMET = 4551, FACE_MASK = 4164, EARMUFFS = 4166, NOSE_PEG = 4168, BLACK_MASK = 8921,
            SLAYER_HELMET = 13263, HEXCREST = 15488, FOCUS_SIGHT = 15490, FULL_SLAYER_HELMET = 15492;
    static final int[] HELMET_PARTS = {SPINY_HELMET, FACE_MASK, EARMUFFS, NOSE_PEG, BLACK_MASK};
    static final int[] FULL_PARTS = {SLAYER_HELMET, HEXCREST, FOCUS_SIGHT};
    static final String[] HELMET_NAMES = {"Spiny helmet", "Face mask", "Earmuffs", "Nose peg", "Black mask"};
    static final String[] FULL_NAMES = {"Slayer helmet", "Hexcrest", "Focus sight"};
    static final int LEVEL = 55;

    private static boolean in(int[] set, int id) { for (int v : set) if (v == id) return true; return false; }

    public static boolean handlesPair(int a, int b) {
        if (Native950SlayerHelmetFusing.handlesPair(a, b)) return true; // SKILLS11P2 slayer: ring fusing
        return a != b && ((in(HELMET_PARTS, a) && in(HELMET_PARTS, b)) || (in(FULL_PARTS, a) && in(FULL_PARTS, b)));
    }

    /** Assembles the helmet the pair belongs to; returns true when the backpack changed. */
    public static boolean combine(Player player, int a, int b) {
        if (Native950SlayerHelmetFusing.handlesPair(a, b)) return Native950SlayerHelmetFusing.fuse(player, a, b); // SKILLS11P2 slayer
        String refusal = refusal(player, a, b);
        if (refusal != null) { player.sendMessage(refusal); return false; }
        boolean full = in(FULL_PARTS, a);
        int[] parts = full ? FULL_PARTS : HELMET_PARTS;
        for (int id : parts) player.getInventory().deleteItem(id, 1);
        player.getInventory().addItem(full ? FULL_SLAYER_HELMET : SLAYER_HELMET, 1);
        player.sendMessage(full ? "You attach the hexcrest and the focus sight to the Slayer helmet."
                : "You combine the pieces into a Slayer helmet.");
        return true;
    }

    static String refusal(Player player, int a, int b) {
        if (player == null || !handlesPair(a, b)) return "Nothing interesting happens.";
        boolean full = in(FULL_PARTS, a);
        int[] parts = full ? FULL_PARTS : HELMET_PARTS;
        String[] names = full ? FULL_NAMES : HELMET_NAMES;
        for (int i = 0; i < parts.length; i++) {
            ItemDefinitions d = Native950CacheItems.definition(parts[i]);
            if (d == null || !names[i].equals(d.name)) return "Nothing interesting happens.";
        }
        if (!Native950SlayerRewards.learned(player, Native950SlayerRewards.Learn.HELM_CRAFTING))
            return "You need to learn how to craft Slayer helmets from a Slayer master first.";
        if (!Native950SlayerRequirements.questDone(player, "Smoking Kills"))
            return "You need to complete Smoking Kills to craft a Slayer helmet.";
        if (player.getSkills().getLevel(Skills.CRAFTING) < LEVEL)
            return "You need a Crafting level of " + LEVEL + " to craft a Slayer helmet.";
        for (int id : parts)
            if (!player.getInventory().containsItem(id, 1))
                return full ? "You need a Slayer helmet, a hexcrest and a focus sight."
                        : "You need a spiny helmet, a face mask, earmuffs, a nose peg and an uncharged black mask.";
        return null;
    }
}
