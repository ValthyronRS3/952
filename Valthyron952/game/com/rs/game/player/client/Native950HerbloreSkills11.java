package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/**
 * SKILLS11 herblore: the one entry point the shared routers call, so every Herblore hook in a shared file is a single
 * marked line. Backpack: weapon poison "Apply" ({@link Native950WeaponPoison}), barbarian mix "Drink"/"Empty"
 * ({@link Native950HerbloreMixes}). NPCs: decanting ({@link Native950HerbloreDecanting}).
 */
public final class Native950HerbloreSkills11 {
    private Native950HerbloreSkills11() { }

    public static boolean handlesItem(int itemId, String option) {
        if (option == null) return false;
        return Native950WeaponPoison.handles(itemId, option) || Native950HerbloreMixes.handles(itemId, option) || Native950HerbloreBoosts.handlesItem(itemId, option)
                || Native950HerbloreSkills15.handlesItem(itemId, option) // SKILLS15 herblore: dried thistle Grind
                || ("Empty".equalsIgnoreCase(option) && Native950HerbloreMixes.mix(itemId) != null);
    }

    /** Null on success, else the refusal the router shows. */
    public static String item(Player p, int slot, int itemId, String option) {
        if (Native950WeaponPoison.handles(itemId, option)) return Native950WeaponPoison.apply(p, slot, itemId);
        if (Native950HerbloreMixes.handles(itemId, option)) return Native950HerbloreMixes.drink(p, slot, itemId);
        if (Native950HerbloreBoosts.handlesItem(itemId, option)) return Native950HerbloreBoosts.item(p, slot, itemId, option);
        if (Native950HerbloreSkills15.handlesItem(itemId, option)) return Native950HerbloreSkills15.item(p, slot, itemId, option); // SKILLS15 herblore
        if ("Empty".equalsIgnoreCase(option) && Native950HerbloreMixes.mix(itemId) != null)
            // Attack mix: "If the player drinks all doses or empties the potion, it will become a regular empty vial."
            return Native950Skilling.exchangeSlot(p, slot, itemId, 1, new Item[]{new Item(Native950HerbloreMixes.VIAL, 1)}) ? null : "You cannot empty that right now";
        return "Nothing interesting happens.";
    }

    public static boolean handlesNpc(NPC npc, int option) {
        return Native950HerbloreSkills15.handlesNpc(npc, option) // SKILLS15 herblore: Granny Rowan, Zahur's Talk-to
                || Native950HerbloreDecanting.handlesNpc(npc, option);
    }

    public static void interactNpc(Player p, NPC npc, int option, Native950ProductionMenu menu) {
        if (Native950HerbloreSkills15.handlesNpc(npc, option)) { Native950HerbloreSkills15.interactNpc(p, npc, option, menu); return; } // SKILLS15 herblore
        Native950HerbloreDecanting.interact(p, npc, option, menu);
    }

    /** Startup cache verification of everything this pass binds. */
    public static void verifyCacheBindings() {
        Native950HerbloreMixes.verifyCacheBindings();
        Native950HerbloreDecanting.verifyCacheBindings();
        Native950HerbloreBoosts.verifyCacheBindings();
    }
}
