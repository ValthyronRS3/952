package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;

/**
 * The Runecrafting Guild portal and its pouch keepers (RS3 wiki "Runecrafting Guild", "Wizard Korvak", "Dark mage").
 *
 * Portals: 79518 "Runecrafting Guild portal" on the Wizards' Tower roof (3101,3150,3) and 79603 "Portal" in the guild
 * (1695,5461,2), both [Enter]. Arrivals are verified floor-free tiles beside each portal.
 *
 * Wizard Korvak 8029 [Talk to, null, Trade, Repair-all]: "Korvak sells and repairs pouches for various prices. In addition, he
 * replaces medium pouches for free". Stock is bought through dialogue, one of each type owned at a time: medium free, large
 * 25,000, giant 50,000. Repairs: 9,000 for a large pouch (50 Runecrafting), 12,000 for a giant pouch (75 Runecrafting); the medium
 * pouch is repaired at no charge (he replaces it for free).
 *
 * Dark mage 2262 [Talk to, null, Repair-pouches] at the centre of the Abyss (3039,4834,0): repairs pouches for free and gives back
 * an abyssal book and/or small pouch if lost. The 950 map has no spawn for him, so he is placed when the region loads.
 * APPROXIMATION: the wiki's bank-side repair (degraded pouch items held in the bank) is not done; banked pouches keep their item
 * id until carried to him, though their saved fill counters are restored.
 */
final class Native950RunecraftingGuild {
    static final int ROOF_PORTAL = 79518, GUILD_PORTAL = 79603, KORVAK = 8029, DARK_MAGE = 2262, ABYSSAL_BOOK = 5520;
    static final WorldTile ROOF_PORTAL_TILE = new WorldTile(3101, 3150, 3), GUILD_PORTAL_TILE = new WorldTile(1695, 5461, 2);
    static final WorldTile GUILD_ARRIVAL = new WorldTile(1697, 5464, 2), ROOF_ARRIVAL = new WorldTile(3102, 3152, 3);
    static final WorldTile DARK_MAGE_TILE = new WorldTile(3039, 4834, 0);
    static final int LARGE_PRICE = 25_000, GIANT_PRICE = 50_000, LARGE_REPAIR = 9_000, GIANT_REPAIR = 12_000;

    private Native950RunecraftingGuild() { }

    private static boolean verified(String kind, int id) { return Native950RunecraftingWikiPassAssets.verified(kind, id); }
    private static boolean at(WorldObject o, WorldTile t) { return o != null && o.getX() == t.getX() && o.getY() == t.getY() && o.getPlane() == t.getPlane(); }

    // ---- portals ----

    static boolean handles(WorldObject o, int option) {
        return option == 1 && o != null && (o.getId() == ROOF_PORTAL && at(o, ROOF_PORTAL_TILE) && verified("object", ROOF_PORTAL)
                || o.getId() == GUILD_PORTAL && at(o, GUILD_PORTAL_TILE) && verified("object", GUILD_PORTAL));
    }

    static boolean start(Player p, WorldObject o, int option) {
        if (p == null || !p.isNative950() || !handles(o, option)) return false;
        if (!Native950Runecrafting.stationary(p) || p.getNextWalkDirection() != -1 || p.hasTeleported() || !Native950Mining.current(o) || !Native950Mining.inReach(p, o)) return false;
        boolean inward = o.getId() == ROOF_PORTAL;
        WorldTile arrival = inward ? GUILD_ARRIVAL : ROOF_ARRIVAL; World.getRegion(arrival.getRegionId(), true);
        if (!World.isFloorFree(arrival.getPlane(), arrival.getX(), arrival.getY()) || !p.getControlerManager().processObjectTeleport(arrival)) return false;
        p.getActionManager().forceStop(); if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);
        p.resetWalkSteps(); p.setRouteEvent(null); p.setNextWorldTile(new WorldTile(arrival));
        p.sendMessage(inward ? "You step through the portal into the Runecrafting Guild." : "You step through the portal onto the roof of the Wizards' Tower.");
        return true;
    }

    // ---- Dark mage spawn ----

    static synchronized void populateRegion(int region) {
        if (region != DARK_MAGE_TILE.getRegionId() || !verified("npc", DARK_MAGE)) return;
        for (NPC existing : World.getNPCs()) if (existing != null && existing.getId() == DARK_MAGE && existing.matches(DARK_MAGE_TILE)) return;
        NPC npc = NPC.createNative950(DARK_MAGE, new WorldTile(DARK_MAGE_TILE), 1);
        World.addNative950Npc(npc);
        try { World.updateEntityRegion(npc); } catch (RuntimeException failure) { World.removeNative950Npc(npc); throw failure; }
    }

    // ---- NPCs ----

    /** Korvak's Talk to / Trade / Repair-all and the Dark mage's Talk to. The Dark mage's Repair-pouches stays with the pouch module. */
    static boolean handlesNpc(NPC npc, int option) {
        if (npc == null) return false;
        if (Native950RunecraftingSkills15Rewards.handlesNpc(npc, option)) return true; // SKILLS15 runecrafting: Wizard Elriss (rewards shop 779, omni-talisman)
        if (npc.getId() == KORVAK) return (option == 1 || option == 3 || option == 4) && verified("npc", KORVAK);
        return npc.getId() == DARK_MAGE && option == 1 && verified("npc", DARK_MAGE);
    }

    static boolean interact(Player p, NPC npc, int option) {
        if (p == null || !p.isNative950() || !handlesNpc(npc, option)) return false;
        if (npc.getId() == Native950RunecraftingSkills15Rewards.ELRISS) return Native950RunecraftingSkills15Rewards.interact(p, npc, option); // SKILLS15 runecrafting
        if (npc.getId() == DARK_MAGE) { talkDarkMage(p); return true; }
        if (option == 3) trade(p);
        else if (option == 4) repairAll(p);
        else talkKorvak(p);
        return true;
    }

    /** "Only one pouch of each type may be owned at a time": backpack or bank, either form. */
    static boolean owns(Player p, Native950RunecraftingPouches.Pouch pouch) {
        for (int id : new int[]{pouch.id, pouch.degradedId}) {
            if (p.getInventory().containsItem(id, 1)) return true;
            if (p.getBank() != null && p.getBank().getItem(id) != null) return true;
        }
        return false;
    }

    private static boolean ownsItem(Player p, int id) {
        return p.getInventory().containsItem(id, 1) || p.getBank() != null && p.getBank().getItem(id) != null;
    }

    /** Hands one free item over through the same guarded transaction the paid sales use. */
    private static boolean give(Player p, int itemId) {
        if (Native950Runecrafting.verifiedItem(itemId) == null && !verified("item", itemId)) return false;
        return Native950TravelPayment.pay(p, 0, () -> p.isActive() && !p.hasFinished(), tx -> tx.add(itemId, 1));
    }

    static boolean replaceMedium(Player p) {
        Native950RunecraftingPouches.Pouch medium = Native950RunecraftingPouches.Pouch.MEDIUM;
        if (owns(p, medium)) return false;
        if (p.getInventory().getFreeSlots() < 1) { p.sendMessage("You don't have enough inventory space."); return false; }
        return give(p, medium.id);
    }

    static boolean buy(Player p, Native950RunecraftingPouches.Pouch pouch) {
        int price = pouch == Native950RunecraftingPouches.Pouch.LARGE ? LARGE_PRICE : pouch == Native950RunecraftingPouches.Pouch.GIANT ? GIANT_PRICE : -1;
        if (price < 0 || Native950Runecrafting.verifiedItem(pouch.id) == null) return false;
        if (owns(p, pouch)) { p.sendMessage("You already own a " + pouch.name.toLowerCase() + "."); return false; }
        if (p.getInventory().getFreeSlots() < 1) { p.sendMessage("You don't have enough inventory space."); return false; }
        if (!Native950TravelPayment.pay(p, price, () -> p.isActive() && !p.hasFinished(), tx -> tx.add(pouch.id, 1))) {
            p.sendMessage("You need " + String.format("%,d", price) + " coins to buy a " + pouch.name.toLowerCase() + ".");
            return false;
        }
        return true;
    }

    /** Korvak's fee for the pouches that currently need repairing: large 9,000, giant 12,000, others free. */
    static int repairFee(Player p) {
        int fee = 0;
        if (Native950RunecraftingPouches.needsRepair(p, Native950RunecraftingPouches.Pouch.LARGE)) fee += LARGE_REPAIR;
        if (Native950RunecraftingPouches.needsRepair(p, Native950RunecraftingPouches.Pouch.GIANT)) fee += GIANT_REPAIR;
        return fee;
    }

    static boolean repairAll(Player p) {
        int level = p.getSkills().getLevelForXp(Skills.RUNECRAFTING);
        if (Native950RunecraftingPouches.needsRepair(p, Native950RunecraftingPouches.Pouch.GIANT) && level < 75
                || Native950RunecraftingPouches.needsRepair(p, Native950RunecraftingPouches.Pouch.LARGE) && level < 50) {
            p.sendMessage("You need a higher Runecrafting level before Korvak will repair those pouches.");
            return false;
        }
        int fee = repairFee(p);
        if (fee > 0 && !Native950TravelPayment.pay(p, fee, () -> p.isActive() && !p.hasFinished())) {
            p.sendMessage("Korvak wants " + String.format("%,d", fee) + " coins to repair your pouches.");
            return false;
        }
        Native950RunecraftingPouches.repair(p);
        return true;
    }

    private static void talkKorvak(Player p) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() { stage = 0; sendNPCDialogue(KORVAK, NORMAL, "Yebno! Oh, it's you. Don't sneak up on a wizard like that!"); }
            public void run(int face, int button) {
                if (stage == 0) { stage = 1; sendOptionsDialogue("Choose an option", "I've lost my medium-sized pouch. Could you replace it?",
                        "I'd like to buy a pouch.", "Could you repair my pouches?", "Goodbye."); return; }
                if (stage == 1) {
                    if (face != 1188) { end(); return; }
                    end();
                    if (button == OPTION_1) {
                        if (owns(p, Native950RunecraftingPouches.Pouch.MEDIUM)) p.sendMessage("You already have a medium pouch.");
                        else if (replaceMedium(p)) p.sendMessage("Korvak hands you a medium pouch.");
                    }
                    else if (button == OPTION_2) trade(p);
                    else if (button == OPTION_3) repairAll(p);
                    return;
                }
                end();
            }
            public void finish() { }
        });
    }

    private static void trade(Player p) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() { sendOptionsDialogue("Buy a pouch", "Large pouch (25,000 coins)", "Giant pouch (50,000 coins)", "Nothing, thanks."); }
            public void run(int face, int button) {
                if (face != 1188) { end(); return; }
                end();
                if (button == OPTION_1) buy(p, Native950RunecraftingPouches.Pouch.LARGE);
                else if (button == OPTION_2) buy(p, Native950RunecraftingPouches.Pouch.GIANT);
            }
            public void finish() { }
        });
    }

    private static void talkDarkMage(Player p) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() { stage = 0; sendNPCDialogue(DARK_MAGE, NORMAL, "Quiet! I must concentrate on holding this rift open, or who knows what might happen!"); }
            public void run(int face, int button) {
                if (stage == 0) { stage = 1; sendOptionsDialogue("Choose an option", "I've lost my small pouch.", "I've lost my abyssal book.",
                        "Could you repair my pouches?", "Sorry, I'll leave you alone."); return; }
                if (stage == 1) {
                    if (face != 1188) { end(); return; }
                    end();
                    if (button == OPTION_1) {
                        if (owns(p, Native950RunecraftingPouches.Pouch.SMALL)) p.sendMessage("You already have a small pouch.");
                        else if (p.getInventory().getFreeSlots() < 1) p.sendMessage("You don't have enough inventory space.");
                        else if (give(p, Native950RunecraftingPouches.Pouch.SMALL.id)) p.sendMessage("The dark mage gives you a small pouch.");
                    } else if (button == OPTION_2) {
                        if (ownsItem(p, ABYSSAL_BOOK)) p.sendMessage("You already have an abyssal book.");
                        else if (p.getInventory().getFreeSlots() < 1) p.sendMessage("You don't have enough inventory space.");
                        else if (give(p, ABYSSAL_BOOK)) p.sendMessage("The dark mage gives you an abyssal book.");
                    } else if (button == OPTION_3) Native950RunecraftingPouches.repair(p);
                    return;
                }
                end();
            }
            public void finish() { }
        });
    }
}
