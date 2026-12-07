package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * SKILLS15 runecrafting: the backpack and worn item options this pass routes (one router line each in Native950Interactions,
 * marked "SKILLS15 runecrafting"): Runecrafting teleport tablets "Break", talisman "Locate", runic attuner "Teleport",
 * wicked hood "Activate" / "Runecrafting guild teleport" / "Teleport latest", wicked hood teleport token "Consume 1" /
 * "Consume all". Option strings are the cache's own (tools/skills15/RcItemProbe).
 */
public final class Native950RunecraftingSkills15Items {
    private Native950RunecraftingSkills15Items() { }

    public static boolean handles(int itemId, String option) {
        if (option == null) return false;
        return Native950RunecraftingSkills15Travel.handlesTablet(itemId, option) || Native950RunecraftingSkills15Travel.handlesLocate(itemId, option)
            || Native950RunecraftingSkills15Attuner.handlesItem(itemId, option) || Native950RunecraftingSkills15Hood.handlesItem(itemId, option);
    }

    public static boolean item(Player p, int slot, int itemId, String option) {
        if (p == null || !p.isNative950() || option == null) return false;
        if (Native950RunecraftingSkills15Travel.handlesTablet(itemId, option)) return Native950RunecraftingSkills15Travel.breakTablet(p, slot, itemId);
        if (Native950RunecraftingSkills15Travel.handlesLocate(itemId, option)) return Native950RunecraftingSkills15Travel.locate(p, itemId);
        if (Native950RunecraftingSkills15Attuner.handlesItem(itemId, option)) return Native950RunecraftingSkills15Attuner.teleport(p);
        if (Native950RunecraftingSkills15Hood.handlesItem(itemId, option)) return Native950RunecraftingSkills15Hood.item(p, slot, itemId, option);
        return false;
    }

    /** Worn options: attuner "Teleport", hood "Activate" / "Runecrafting guild teleport" / "Teleport latest". */
    public static boolean handlesWorn(int itemId, String option) {
        if (option == null) return false;
        return Native950RunecraftingSkills15Attuner.handlesItem(itemId, option) || Native950RunecraftingSkills15Ethereal.handlesWorn(itemId, option)
            || itemId == Native950RunecraftingSkills15Hood.HOOD && Native950RunecraftingSkills15Hood.handlesItem(itemId, option);
    }

    public static boolean worn(Player p, int itemId, String option) {
        if (p == null || !p.isNative950() || option == null) return false;
        if (Native950RunecraftingSkills15Attuner.handlesItem(itemId, option)) return Native950RunecraftingSkills15Attuner.teleport(p);
        if (Native950RunecraftingSkills15Ethereal.handlesWorn(itemId, option)) return Native950RunecraftingSkills15Ethereal.worn(p, option);
        if (itemId == Native950RunecraftingSkills15Hood.HOOD) return Native950RunecraftingSkills15Hood.item(p, -1, itemId, option);
        return false;
    }
}
