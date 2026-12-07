package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.content.SpiritTree;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * BIG8P2 invention: urn enhancer, auto-sanctifier (bury + bonecrusher), enchanted notepaper, portable fairy ring and
 * spirit tree re-rooter (RS3 wiki pages of those names). Backpack options and item-on-item arrive as encrypted client
 * input through the real router; teleports land through the controller's item-teleport path.
 * Fails on master: none of these devices has a behaviour there.
 */
public final class Native950InventionSupportDevicesAcceptance {
    private static int checks;

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950InventionSupportDevicesAcceptance <950-flat-cache>");
        require(NativeCacheVerification.isEnforced(), "Cache verification must remain enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            try (Native950InventionP2Fixture f = new Native950InventionP2Fixture("inv-support")) {
                f.inventor(); f.level(Skills.PRAYER, 99); f.level(Skills.MINING, 99);
                Native950InventionDiscovery.discoverAll(f.player);
                urn(f); soul(f); sanctifier(f); notepaper(f); herbProtector(f); bomb(f); bankStander(f); accumulators(f); travel(f);
            }
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler failed");
        System.out.println("PASS: " + checks + " checks");
    }

    static void urn(Native950InventionP2Fixture f) {
        f.clearInventory();
        f.give(Native950ChargePack.PACK, 1); f.run(2);
        require(Native950ChargePack.install(f.player, f.slot(Native950ChargePack.PACK)), "Charge pack install failed");
        int full = 20384; // cracked mining urn (full): 87.5 teleport XP
        f.give(full, 1); f.run(2);
        int teleport = f.option(full, "Teleport urn");
        require(teleport > 0, "Urn has no Teleport urn option");
        double xp = f.player.getSkills().getXp(Skills.MINING), charges = Native950ChargePack.charges(f.player);
        f.item(full, teleport); f.run(1);
        require(Math.abs(f.player.getSkills().getXp(Skills.MINING) - xp - 87.5) < 1e-6, "Plain urn teleport XP changed");
        // With the enhancer: +25% for 20 charges.
        f.give(Native950InventionSupportDevices.URN_ENHANCER, 1); f.give(full, 1); f.run(2);
        xp = f.player.getSkills().getXp(Skills.MINING); charges = Native950ChargePack.charges(f.player);
        f.item(full, teleport); f.run(1);
        require(Math.abs(f.player.getSkills().getXp(Skills.MINING) - xp - 87.5 * 1.25) < 1e-6, "Urn enhancer did not add 25%: " + (f.player.getSkills().getXp(Skills.MINING) - xp));
        require(Math.abs(charges - Native950ChargePack.charges(f.player) - 20) < 1e-6, "Urn enhancer did not cost 20 charges: " + (charges - Native950ChargePack.charges(f.player)));
    }

    /** Soul-in-a-box: a distracting soul for one minute (100 charges), +2% pickpocketing within 10 tiles. */
    static void soul(Native950InventionP2Fixture f) {
        f.clearInventory();
        f.give(Native950InventionSupportDevices.SOUL_IN_A_BOX, 1); f.run(2);
        double charges = Native950ChargePack.charges(f.player);
        require(Native950InventionSupportDevices.distractingSoul(f.player) == 0, "A soul before activation");
        f.item(Native950InventionSupportDevices.SOUL_IN_A_BOX, f.option(Native950InventionSupportDevices.SOUL_IN_A_BOX, "Activate")); f.run(1);
        require(Native950InventionSupportDevices.distractingSoul(f.player) == 2.0, "The distracting soul gives no +2% pickpocketing");
        require(Math.abs(charges - Native950ChargePack.charges(f.player) - 100) < 1e-6, "A soul did not cost 1/30 of a divine charge");
        require(f.amount(Native950InventionSupportDevices.SOUL_IN_A_BOX) == 1, "The reusable soul-in-a-box was consumed");
        f.run(Native950InventionSupportDevices.SOUL_TICKS + 2);
        require(Native950InventionSupportDevices.distractingSoul(f.player) == 0, "The distracting soul outlived its minute");
    }

    static void sanctifier(Native950InventionP2Fixture f) throws Exception {
        f.clearInventory();
        f.give(Native950InventionSupportDevices.SANCTIFIER_NEW, 1); f.give(526, 1); f.run(2);
        int bury = f.option(526, "Bury");
        require(bury > 0, "Bones have no Bury option");
        double xp = f.player.getSkills().getXp(Skills.PRAYER);
        f.item(526, bury); f.run(3); Thread.sleep(700); // Player.lock is wall-clock
        require(Math.abs(f.player.getSkills().getXp(Skills.PRAYER) - xp - 4.5 * 3.5) < 1e-6, "Sanctified bury is not 3.5x: " + (f.player.getSkills().getXp(Skills.PRAYER) - xp));
        require(f.amount(Native950InventionSupportDevices.SANCTIFIER) == 1 && f.player.getInventory().getItem(f.slot(Native950InventionSupportDevices.SANCTIFIER)).getCharges() == 49, "The sanctifier did not spend one of 50 charges");
        require(Native950ItemState.supported(f.player.getInventory().getItem(f.slot(Native950InventionSupportDevices.SANCTIFIER))), "Sanctifier charges are not saveable");
        // The bonecrusher's crushed bones are sanctified too.
        f.give(Native950DropCleaners.BONECRUSHER, 1); f.run(1);
        if (Native950DropCleaners.selected(f.player, Native950DropCleaners.Kind.BONE, 0) && Native950DropCleaners.carried(f.player, Native950DropCleaners.Kind.BONE)) {
            xp = f.player.getSkills().getXp(Skills.PRAYER);
            require(Native950DropCleaners.consume(f.player, new Item(526, 2)), "Bonecrusher did not crush bones");
            require(Math.abs(f.player.getSkills().getXp(Skills.PRAYER) - xp - 2 * 4.5 * 3.5) < 1e-6, "Bonecrusher XP not sanctified: " + (f.player.getSkills().getXp(Skills.PRAYER) - xp));
            require(f.player.getInventory().getItem(f.slot(Native950InventionSupportDevices.SANCTIFIER)).getCharges() == 47, "Bonecrusher did not spend a charge per bone");
        }
        // A Dragon Rider amulet cancels it and no charge is used.
        int charges = f.player.getInventory().getItem(f.slot(Native950InventionSupportDevices.SANCTIFIER)).getCharges();
        int amulet = Native950InventionSpringCleaner.itemNamed("Dragon Rider amulet");
        f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, new Item(amulet, 1));
        f.give(526, 1); f.run(2);
        xp = f.player.getSkills().getXp(Skills.PRAYER);
        f.item(526, bury); f.run(3); Thread.sleep(700);
        require(Math.abs(f.player.getSkills().getXp(Skills.PRAYER) - xp - 4.5) < 1e-6, "The bury with a Dragon Rider amulet did not give plain XP: " + (f.player.getSkills().getXp(Skills.PRAYER) - xp));
        require(f.player.getInventory().getItem(f.slot(Native950InventionSupportDevices.SANCTIFIER)).getCharges() == charges, "A Dragon Rider amulet did not cancel the sanctifier");
        f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, null);
        // The last charge: the sanctifier is used up.
        Item last = new Item(Native950InventionSupportDevices.SANCTIFIER, 1); last.setCharges(1); last.setAttributes(new java.util.concurrent.ConcurrentHashMap<>());
        f.player.getInventory().items.set(f.slot(Native950InventionSupportDevices.SANCTIFIER), last);
        Native950InventionSupportDevices.sanctified(f.player, 4.5, false, 1);
        require(f.amount(Native950InventionSupportDevices.SANCTIFIER) == 0, "An empty sanctifier was kept");
    }

    static void notepaper(Native950InventionP2Fixture f) {
        f.clearInventory();
        f.give(1511, 5); f.give(Native950InventionSupportDevices.NOTEPAPER, 3); f.run(2);
        require(f.amount(1511) == 5, "Logs not given");
        f.itemOnItem(1511, Native950InventionSupportDevices.NOTEPAPER); f.run(1);
        int noted = Native950CacheItems.definition(1511).certId;
        require(f.amount(noted) == 3 && f.amount(1511) == 2 && f.amount(Native950InventionSupportDevices.NOTEPAPER) == 0, "Enchanted notepaper did not note 3 logs for 3 sheets: noted " + f.amount(noted) + " logs " + f.amount(1511));
        f.give(Native950InventionSupportDevices.NOTEPAPER, 5); f.run(2);
        f.itemOnItem(Native950InventionSupportDevices.NOTEPAPER, 1511); f.run(1);
        require(f.amount(noted) == 5 && f.amount(1511) == 0 && f.amount(Native950InventionSupportDevices.NOTEPAPER) == 3, "Notepaper on logs did not note the rest");
        f.clearInventory(); f.give(1511, 4); f.give(Native950InventionSupportDevices.MAGIC_NOTEPAPER, 2); f.run(2);
        require(Native950InventionItems.handlesUse(1511, Native950InventionSupportDevices.MAGIC_NOTEPAPER), "Magic notepaper use not routed");
        f.itemOnItem(1511, Native950InventionSupportDevices.MAGIC_NOTEPAPER); f.run(1);
        require(f.amount(noted) == 2 && f.amount(1511) == 2 && f.amount(Native950InventionSupportDevices.MAGIC_NOTEPAPER) == 0,
                "Magic notepaper did not note 2 logs for 2 sheets");
        f.give(Native950InventionSupportDevices.MAGIC_NOTEPAPER, 3); f.run(2);
        f.itemOnItem(Native950InventionSupportDevices.MAGIC_NOTEPAPER, 1511); f.run(1);
        require(f.amount(noted) == 4 && f.amount(1511) == 0 && f.amount(Native950InventionSupportDevices.MAGIC_NOTEPAPER) == 1,
                "Magic notepaper on logs did not note the rest");
    }

    /** A herb protector on a growing herb: the patch is protected (no disease rolls) and the protector is used. */
    static void herbProtector(Native950InventionP2Fixture f) {
        f.clearInventory(); f.level(Skills.FARMING, 99);
        com.rs.game.WorldObject patch = null;
        for (int y = 3255; y < 3290 && patch == null; y++) for (int x = 3205; x < 3250 && patch == null; x++) {
            boolean clear = true;
            for (int dx = -1; dx <= 2; dx++) for (int dy = -1; dy <= 2; dy++) if (!com.rs.game.World.isFloorFree(0, x + dx, y + dy, 1)) clear = false;
            if (clear) { patch = new com.rs.game.WorldObject(8150, 10, 0, x, y, 0); com.rs.game.World.spawnObject(patch); }
        }
        require(patch != null, "No free site for a herb patch");
        f.place(new WorldTile(patch.getX() - 1, patch.getY(), 0));
        Native950Farming.Crop herb = null;
        for (Native950Farming.Crop c : Native950Farming.crops()) if (c.type == Native950FarmingPatches.HERB && c.allows(8150)) { herb = c; break; }
        require(herb != null, "No herb crop for patch 8150");
        long now = System.currentTimeMillis();
        java.util.List<Native950Farming.Plot> rows = new java.util.ArrayList<>();
        rows.add(new Native950Farming.Plot(patch.getId(), patch.getX(), patch.getY(), 0, herb.seed, now, true, 0, 1, 1 << 13, now));
        Native950Farming.restore(f.player, rows); Native950Farming.refresh(f.player);
        f.give(Native950InventionSupportDevices.HERB_PROTECTOR, 1); f.run(1);
        require(Native950Farming.acceptsItem(patch, Native950InventionSupportDevices.HERB_PROTECTOR), "Herb patch does not accept the herb protector");
        require(Native950Farming.use(f.player, patch, Native950InventionSupportDevices.HERB_PROTECTOR), "Herb protector refused");
        require(Native950Farming.snapshot(f.player).get(0).guarded(), "The herb patch was not protected");
        require(f.amount(Native950InventionSupportDevices.HERB_PROTECTOR) == 0, "The herb protector was not used");
        require(Native950InventionSupportDevices.herbProtectorRefusal(Native950FarmingPatches.ALLOTMENT, false, false, false) != null, "A non-herb patch accepted a herb protector");
        com.rs.game.World.removeObject(patch);
    }

    /** Calorie bomb: Fill with five sharks, Deploy heals the user 2,400 wiki LP (240 native, 120% of 2,000); one bomb per two minutes. */
    static void bomb(Native950InventionP2Fixture f) {
        f.clearInventory();
        int shark = Native950InventionSpringCleaner.itemNamed("Shark");
        f.give(Native950InventionSupportDevices.BOMB_EMPTY, 1); f.give(shark, 5); f.run(2);
        f.item(Native950InventionSupportDevices.BOMB_EMPTY, f.option(Native950InventionSupportDevices.BOMB_EMPTY, "Fill")); f.run(1);
        require(f.amount(37404) == 1 && f.amount(shark) == 0, "Fill did not make a shark calorie bomb");
        f.level(Skills.HITPOINTS, 99); f.player.setHitpoints(100);
        f.run(1);
        f.item(37404, f.option(37404, "Deploy")); f.run(1);
        require(f.amount(37404) == 0, "The deployed bomb was not used up");
        require(f.player.getHitpoints() >= 340 && f.player.getHitpoints() <= 340 + 20, "The user was not healed 2,400 (240 native): " + f.player.getHitpoints() + " of " + f.player.getMaxHitpoints());
        f.give(37404, 1); f.run(2);
        f.item(37404, f.option(37404, "Deploy")); f.run(1);
        require(f.amount(37404) == 1, "A second bomb deployed within two minutes");
    }

    /** B.A.N.K. Stander: 300 ticks beside a Varrock West bank booth, then 5 x 25 commons + 4 uncommons (+1% a rare). */
    static void bankStander(Native950InventionP2Fixture f) {
        f.clearInventory();
        WorldTile stand = null;
        for (int x = 3180; x <= 3192 && stand == null; x++) for (int y = 3432; y <= 3446 && stand == null; y++) {
            com.rs.game.Region r = com.rs.game.World.getRegion(((x >> 6) << 8) | (y >> 6), true);
            r.checkLoadMap();
            com.rs.game.WorldObject o = r.getObjectWithSlot(0, x & 63, y & 63, com.rs.game.Region.OBJECT_SLOT_FLOOR);
            if (o == null || o.getDefinitions() == null || !"Bank booth".equalsIgnoreCase(o.getDefinitions().name)) continue;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
                if (com.rs.game.World.isFloorFree(0, x + d[0], y + d[1], 1)) { stand = new WorldTile(x + d[0], y + d[1], 0); break; }
        }
        require(stand != null, "No Varrock West bank booth found");
        // Away from the bank: no progress.
        f.place(new WorldTile(3213, 3428, 0));
        f.give(Native950InventionBankStander.NEW, 1); f.run(40);
        require(f.amount(Native950InventionBankStander.NEW) == 1, "The stander charged away from a bank");
        f.place(stand);
        long before = 0; for (int m : Native950Invention.materials(f.player)) before += m;
        f.run(100);
        Item charging = f.player.getInventory().getItem(f.slot(Native950InventionBankStander.CHARGING));
        require(charging.getCharges() >= 9 && charging.getCharges() <= 10, "3.33% per 10 ticks not applied: " + charging.getCharges());
        f.run(210);
        require(f.amount(Native950InventionBankStander.CHARGING) == 0 && f.amount(Native950InventionBankStander.NEW) == 0, "The stander did not break down at 100%");
        long after = 0; for (int m : Native950Invention.materials(f.player)) after += m;
        require(after - before == 129 || after - before == 130, "Stander materials differ from 5x25 commons + 4 uncommons (+1 rare): " + (after - before));
    }

    /** Accumulators: 1% per event (with a charged pack), full at 100%, "Study" for 2,500 XP destroys it. */
    static void accumulators(Native950InventionP2Fixture f) {
        f.clearInventory(); f.level(Skills.WOODCUTTING, 99);
        f.give(36384, 1); f.run(2);
        Native950InventionAccumulators.event(f.player, Skills.WOODCUTTING);
        require(f.amount(36386) == 1 && f.player.getInventory().getItem(f.slot(36386)).getCharges() == 1, "A failed chop did not start the woodcutting accumulator");
        Native950InventionAccumulators.event(f.player, Skills.FISHING);
        require(f.player.getInventory().getItem(f.slot(36386)).getCharges() == 1, "A fishing event charged the woodcutting accumulator");
        for (int i = 0; i < 99; i++) Native950InventionAccumulators.event(f.player, Skills.WOODCUTTING);
        require(f.amount(36387) == 1 && f.amount(36386) == 0, "The accumulator did not fill at 100%");
        f.run(2);
        double xp = f.player.getSkills().getXp(Skills.WOODCUTTING);
        f.item(36387, f.option(36387, "Study")); f.run(1);
        require(f.amount(36387) == 0 && Math.abs(f.player.getSkills().getXp(Skills.WOODCUTTING) - xp - 2500) < 1e-6, "Study did not give 2,500 XP and destroy the accumulator");
    }

    static void travel(Native950InventionP2Fixture f) throws Exception {
        f.clearInventory();
        // Portable fairy ring: Activate -> 10 charges; a code teleports and spends one.
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON,new Item(772,1));
        f.give(Native950InventionSupportDevices.FAIRY_INACTIVE, 1); f.run(2);
        f.item(Native950InventionSupportDevices.FAIRY_INACTIVE, f.option(Native950InventionSupportDevices.FAIRY_INACTIVE, "Activate")); f.run(1);
        require(f.amount(Native950InventionSupportDevices.FAIRY) == 1, "The portable fairy ring did not activate");
        Item ring = f.player.getInventory().getItem(f.slot(Native950InventionSupportDevices.FAIRY));
        require(ring.getCharges() == 10, "A fresh portable fairy ring does not hold 10 charges");
        f.run(1);
        int teleport = f.option(Native950InventionSupportDevices.FAIRY, "Teleport");
        f.item(Native950InventionSupportDevices.FAIRY, teleport); f.run(1);
        require(Native950InventionScreens.isOpen(f.player,784) && !f.player.getDialogueManager().hasDialogue(), "Teleport did not open the native wheels");
        Native950FairyRingUi.close(f.player);
        String code = "AIQ";
        Native950FairyRings.Node node = Native950FairyRings.NODES.get(code);
        require(Native950InventionSupportDevices.fairyTravel(f.player, f.slot(Native950InventionSupportDevices.FAIRY), code), "Fairy code travel refused");
        f.run(2); Thread.sleep(50);
        require(f.player.matches(node.arrival), "The portable ring did not land at " + code + ": " + f.player);
        require(f.player.getInventory().getItem(f.slot(Native950InventionSupportDevices.FAIRY)).getCharges() == 9, "A teleport did not spend one charge");
        // Teleport to Zanaris (encrypted option) goes to the hub.
        f.item(Native950InventionSupportDevices.FAIRY, f.option(Native950InventionSupportDevices.FAIRY, "Teleport to Zanaris")); f.run(2);
        require(f.player.matches(Native950FairyRings.HUB.arrival), "Teleport to Zanaris did not land at the hub: " + f.player);
        // The last charge crumbles the ring.
        Native950InventionSupportDevices.setCharged(f.player, f.slot(Native950InventionSupportDevices.FAIRY), Native950InventionSupportDevices.FAIRY, 1);
        require(Native950InventionSupportDevices.fairyTravel(f.player, f.slot(Native950InventionSupportDevices.FAIRY), code), "Last-charge travel refused");
        f.run(2);
        require(f.amount(Native950InventionSupportDevices.FAIRY) == 0, "An empty portable fairy ring did not crumble");

        // Spirit tree re-rooter: Activate, Teleport lists the native destinations; travel spends a charge.
        f.give(Native950InventionSupportDevices.ROOTER_INACTIVE, 1); f.run(2);
        f.item(Native950InventionSupportDevices.ROOTER_INACTIVE, f.option(Native950InventionSupportDevices.ROOTER_INACTIVE, "Activate")); f.run(1);
        require(f.amount(Native950InventionSupportDevices.ROOTER) == 1, "The re-rooter did not activate");
        f.run(1);
        f.item(Native950InventionSupportDevices.ROOTER, f.option(Native950InventionSupportDevices.ROOTER, "Teleport")); f.run(1);
        require(Native950InventionScreens.isOpen(f.player,1145), "Re-rooter Teleport did not open its native Spirit Trees map");
        Native950SpiritTreeRooterUi.close(f.player);
        Native950QuestProgress.set(f.player,110,9,0); Native950QuestRegistry.publish(f.player);
        require(!Native950SpiritTrees.destinations().isEmpty(), "No native spirit tree destinations");
        int index = Native950SpiritTrees.destinations().get(0);
        WorldTile to = SpiritTree.teleports()[index];
        require(Native950InventionSupportDevices.rooterTravel(f.player, f.slot(Native950InventionSupportDevices.ROOTER), index), "Re-rooter travel refused");
        f.run(2);
        require(f.player.matches(to), "The re-rooter did not land at " + SpiritTree.names()[index] + ": " + f.player);
        require(f.player.getInventory().getItem(f.slot(Native950InventionSupportDevices.ROOTER)).getCharges() == 9, "A re-rooter teleport did not spend one charge");
    }

    static void require(boolean value, String message) { checks++; if (!value) throw new AssertionError(message); }
}
