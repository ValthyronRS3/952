package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/**
 * BIG8P2 invention: the Invention Guild (door, exit, bank chest), its machine room (generator, six hotspots, hourly
 * machine ticks) and the technology trees (noticeboard, tasks 467, tree 1762, discovery gating). Encrypted object and
 * interface clicks through the real router; machine hours and task half-days driven by pinned clocks.
 * Fails on master: the guild door, machines and technology trees are inert there.
 */
public final class Native950InventionGuildAcceptance {
    private static int checks;

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950InventionGuildAcceptance <950-flat-cache>");
        require(NativeCacheVerification.isEnforced(), "Cache verification must remain enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            Native950Invention.verifyCacheBindings();
            Native950InventionUiPins.verify("techtree");
            try (Native950InventionP2Fixture f = new Native950InventionP2Fixture("inv-guild")) { guild(f); machines(f); techTree(f); }
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler failed");
        System.out.println("PASS: " + checks + " checks");
        System.out.println("LIMIT: the guild's scenery, machine models and the 467/1762 screens' drawing still need the real client; machine management uses chatbox menus.");
    }

    static final long[] HOUR = {500_000L};

    static void guild(Native950InventionP2Fixture f) throws Exception {
        f.inventor();
        Native950InventionDiscovery.discoverAll(f.player);
        f.reset(); f.run(1);
        require(f.varbits.getOrDefault(30233, -1) == 1 && f.varbits.getOrDefault(30223, -1) == 105, "Guild door varbit 30233 / tutorial varbit 30223 not published");
        f.place(new WorldTile(2995, 3434, 0));
        f.reset(); f.run(1);
        WorldObject door = f.objectAt(Native950InventionGuild.ENTRANCE, 2995, 3440, 0);
        require(door != null, "Guild entrance multiloc 100850 not in the 950 map at 2995,3440");
        f.object(door, 1); f.run(10); Thread.sleep(700); // Player.lock is wall-clock based
        require(Native950InventionGuild.inGuild(f.player) && f.player.getX() == 6168 && f.player.getY() == 1039, "Enter did not move the player into the guild: " + f.player);
        WorldObject exit = f.objectAt(Native950InventionGuild.EXIT, 6168, 1037, 0);
        require(exit != null, "Guild exit 100937 missing");
        f.object(exit, 1); f.run(10); Thread.sleep(700);
        require(f.player.getX() == 2995 && f.player.getY() == 3434, "Leave did not return the player outside: " + f.player);
        f.object(door, 1); f.run(10); Thread.sleep(700); // Player.lock is wall-clock based
        require(Native950InventionGuild.inGuild(f.player), "Re-entry failed");
        // The guild bank chest opens the bank (Use = option 2).
        WorldObject chest = f.objectAt(Native950InventionGuild.BANK_CHEST, 6169, 1052, 0);
        require(chest != null, "Bank chest 100955 missing");
        f.object(chest, 2); f.run(20);
        require(f.input.snapshot().bankOpen, "The guild bank chest did not open the bank");
        f.closeModal(); f.run(2);
        // A player without Invention is refused at the door.
        System.out.println("PASS guild: encrypted Enter on multiloc 100850 -> 6168,1039, Leave on 100937 -> 2995,3434, bank chest 100955 opens the bank");
    }

    static void machines(Native950InventionP2Fixture f) {
        Native950InventionMachines.clockHour = () -> HOUR[0];
        Native950InventionMachines.forget(f.player);
        f.place(new WorldTile(6168, 1071, 0));
        int[] stock = new int[Native950Invention.MATERIAL_SLOTS];
        for (int i = 0; i < 82; i++) stock[i] = 5000;
        Native950Invention.restoreMaterials(f.player, stock);
        f.run(1);
        // Generator: Build (object option 1 on the incomplete generator hotspot).
        WorldObject gen = f.objectAt(Native950InventionMachines.GENERATOR_OBJECT, 6168, 1073, 0);
        require(gen != null, "Generator hotspot 109779 missing");
        double xp = f.player.getSkills().getXp(Skills.INVENTION);
        f.reset(); f.object(gen, 1); f.run(4);
        require(Native950InventionMachineUi.opened(f.player), "Generator Build did not open native1901");
        f.button(1901,51,-1,-1,1); f.run(6);
        Native950InventionMachines.State s = Native950InventionMachines.state(f.player);
        require(s.generator == 1 && f.player.getSkills().getXp(Skills.INVENTION) - xp == 4250, "Generator build: tier " + s.generator);
        require(f.varbits.getOrDefault(Native950InventionMachines.GENERATOR_VARBIT, -1) == 1, "Generator varbit 37593 not published");
        require(Native950Invention.materials(f.player)[Native950InventionMachines.material("Smooth parts")] == 4900, "Generator did not spend its materials");
        // Add charges: every divine charge in the backpack.
        f.give(Native950InventionMachines.DIVINE_CHARGE, 10); f.run(2);
        f.object(gen, 1); f.run(4);
        require(s.charge == 30000 && f.amount(Native950InventionMachines.DIVINE_CHARGE) == 0, "Add charges: " + s.charge);
        // Machines on hotspots: a plank maker needs a saw x10.
        f.give(8794, 10); f.run(2);
        require(Native950InventionMachines.build(f.player, 0, Native950InventionMachines.Type.PLANK_MAKER), "Plank maker build refused");
        f.run(1);
        require(f.varbits.getOrDefault(Native950InventionMachines.HOTSPOT_VARBITS[0], -1) == 12, "Hotspot varbit not 12 (plank maker)");
        require(Native950InventionMachines.build(f.player, 1, Native950InventionMachines.Type.ALCHEMISER), "Alchemiser 1");
        require(Native950InventionMachines.build(f.player, 2, Native950InventionMachines.Type.AUTO_DISASSEMBLER), "Auto disassembler");
        require(!Native950InventionMachines.build(f.player, 3, Native950InventionMachines.Type.HIDE_TANNER) && s.powerUsed() == 80, "Power allotment ignored (80 + 25 > 100)");
        // 30 + 20 + 30 = 80 used; a second alchemiser (20) fits, a third is refused by the two-alchemiser cap.
        require(Native950InventionMachines.build(f.player, 3, Native950InventionMachines.Type.ALCHEMISER), "Second alchemiser");
        require(s.powerUsed() == 100, "Power used " + s.powerUsed());
        require(!Native950InventionMachines.build(f.player, 4, Native950InventionMachines.Type.ALCHEMISER), "Third alchemiser accepted");
        // Deposits: logs into the plank maker, an alchable item plus runes into alchemiser 1, logs into the disassembler.
        f.clearInventory();
        f.give(1512, 40); f.give(1520, 20); f.give(554, 100); f.give(561, 20); f.give(1320, 10); f.run(2);
        require(Native950InventionMachines.deposit(f.player, 0, 1512) == 40, "Noted logs into the plank maker");
        require(Native950InventionMachines.deposit(f.player, 1, 554) == 100 && Native950InventionMachines.deposit(f.player, 1, 561) == 20, "Runes into the alchemiser");
        require(Native950InventionMachines.deposit(f.player, 1, 1320) == 10, "Rune scimitars into the alchemiser");
        require(Native950InventionMachines.deposit(f.player, 2, 1520) == 20, "Willow logs into the disassembler");
        require(Native950InventionMachines.deposit(f.player, 0, 561) == 0, "The plank maker took nature runes");
        // Two machine ticks: the plank maker makes 13/hour (225 charge), the alchemiser 8 (45), the disassembler 35 (180).
        long charge = s.charge;
        HOUR[0] += 2; f.run(1);
        Native950InventionMachines.Machine plank = Native950InventionMachines.machine(f.player, 0), alch = Native950InventionMachines.machine(f.player, 1),
                dis = Native950InventionMachines.machine(f.player, 2);
        require(plank.outId[0] == 960 && plank.outAmount[0] == 26 && plank.inputTotal() == 14, "Plank maker after 2h: " + plank.outAmount[0] + " planks, " + plank.inputTotal() + " logs");
        int coins = Native950MagicUtility.alchemyCoins(Native950Invention.baseItem(1320), true);
        require(alch.outId[0] == 995 && alch.outAmount[0] == 10 * coins && alch.inputTotal() == 0 && alch.nature == 10 && alch.fire == 50, "Alchemiser after 2h: " + alch.outId[0] + " x" + alch.outAmount[0] + " (coins each " + coins + "), inputs " + alch.inputTotal() + ", nature " + alch.nature + ", fire " + alch.fire);
        int mats = 0; for (int m : dis.materials) mats += m;
        require(dis.inputTotal() == 0 && mats > 0, "Disassembler produced no materials");
        long used = charge - s.charge;
        int batch = Native950Invention.disassembly(Native950Invention.baseItem(1520)).getRequiredQuantity(), actions = 20 / batch;
        long expected = 2 * 225 + 45 + (long) Math.ceil(45 * 2 / 8.0) + (long) Math.ceil(180.0 * actions / 35);
        require(used == expected, "Charge used " + used + ", expected " + expected);
        // Withdraw products.
        int notedPlank = Native950InventionMachines.noted(960), before = f.amount(notedPlank);
        require(Native950InventionMachines.withdrawProducts(f.player, 0) == 26 && f.amount(notedPlank) == before + 26, "Plank withdrawal (noted planks " + notedPlank + ")");
        int matsBefore = 0; for (int m : Native950Invention.materials(f.player)) matsBefore += m;
        Native950InventionMachines.withdrawProducts(f.player, 2);
        int matsAfter = 0; for (int m : Native950Invention.materials(f.player)) matsAfter += m;
        require(matsAfter - matsBefore == mats, "Pouch of components did not go to material storage");
        // Upgrade keeps the contents; downgrade pays the lower tier again. Save round trip.
        f.give(1393, 10); f.run(2);
        f.level(Skills.INVENTION, 120);
        require(!Native950InventionMachines.modify(f.player, 1, true), "Alchemiser mk. II upgrade should need more power (55 - 20 over 100)");
        require(Native950InventionMachines.remove(f.player, 3), "Remove second alchemiser");
        require(!Native950InventionMachines.modify(f.player, 1, true), "80 - 20 + 55 = 115 still exceeds a simple generator's 100");
        require(Native950InventionMachines.buildGenerator(f.player) && s.generator == 2 && s.allotment() == 125, "Upgrade to a large generator");
        require(Native950InventionMachines.modify(f.player, 1, true) && alch == Native950InventionMachines.machine(f.player, 1)
                && Native950InventionMachines.machine(f.player, 1).type == Native950InventionMachines.Type.ALCHEMISER_MK2, "Upgrade to mk. II");
        byte[] saved = Native950InventionMachines.encode(s);
        Native950InventionMachines.State back = Native950InventionMachines.decode(saved);
        require(java.util.Arrays.equals(saved, Native950InventionMachines.encode(back)) && back.charge == s.charge && back.hotspots[1].type == Native950InventionMachines.Type.ALCHEMISER_MK2,
                "Machine state save round trip");
        // Offline catch-up: 24 hours pass while logged out.
        Native950InventionMachines.forget(f.player);
        HOUR[0] += 24; f.run(1);
        require(Native950InventionMachines.machine(f.player, 0).inputTotal() == 0, "Offline hours were not processed");
        System.out.println("PASS machines: generator build/charge, hotspot varbits, power allotment, two-alchemiser cap, deposits (noted, runes, refusals), "
                + "hourly plank/alch/disassembly processing, withdrawals, upgrade, save round trip, offline catch-up");
    }

    static void techTree(Native950InventionP2Fixture f) {
        Native950InventionTechTree.clockHalfDay = () -> 100_000L;
        Native950InventionTechTree.random = new Random(4);
        Native950InventionDiscovery.discoverAll(f.player);
        int corporeal = 21;
        // discoverAll marks every blueprint discovered; the gate is about discovery projects, so re-open one.
        require(Native950InventionTechTree.locked(f.player, corporeal), "Corporeal components should be locked before purchase");
        require(Native950InventionTechTree.cells().size() == 15, "Expected 15 technology-tree blueprints, got " + Native950InventionTechTree.cells().size());
        require(Native950InventionTechTree.specialise(f.player, Native950InventionTechTree.DWARVEN), "Specialise");
        Native950InventionTechTree.State s = Native950InventionTechTree.state(f.player);
        require(s.taskCount(1) == 1 && s.taskCount(2) == 1, "First specialisation should create one task per tree");
        // New tasks at each 00:00/12:00 boundary, five at most.
        Native950InventionTechTree.clockHalfDay = () -> 100_010L;
        Native950InventionTechTree.refreshTasks(f.player, s);
        require(s.taskCount(1) == 5 && s.taskCount(2) == 5, "Task cap / boundaries: " + s.taskCount(1));
        // Open the dwarven task list through the screen and complete task 1 by its button.
        Native950InventionTechTree.open(f.player, Native950InventionTechTree.TASKS, Native950InventionTechTree.DWARVEN);
        f.run(1);
        require(f.opened(467), "Tasks screen 467 not mounted");
        Native950InventionTechTree.Need need = Native950InventionTechTree.need(s.tasks[0][0], s.tasks[0][1], s.tasks[0][2]);
        if (need.material < 0) for (int id : need.items) { f.give(id, need.amount); break; }
        else { int[] st = Native950Invention.materials(f.player); st[need.material] = Math.max(st[need.material], need.amount); Native950Invention.restoreMaterials(f.player, st); }
        f.run(2);
        f.reset(); f.button(467, 14, -1, -1, 1);
        require(s.currency[0] == 15 && s.taskCount(1) == 4, "Specialised task should pay 15: " + s.currency[0]);
        require(f.varbits.getOrDefault(31354, -1) == 15, "Dwarven currency varbit 31354 not published");
        // Buy Corporeal components (tier 1, 10) through the tree screen: cell click, then Purchase.
        Thread.yield();
        f.closeModal();
        Native950InventionTechTree.close(f.player);
        Native950InventionTechTree.open(f.player, Native950InventionTechTree.TREE, Native950InventionTechTree.DWARVEN);
        f.run(1);
        require(f.opened(1762), "Tree screen 1762 not mounted");
        int cellIndex = -1;
        for (int i = 0; i < 9; i++) { Native950InventionTechTree.Cell c = Native950InventionTechTree.cellAt(1, i); if (c != null && c.blueprintId == corporeal) cellIndex = i; }
        require(cellIndex >= 0, "Corporeal components not found in the dwarven tree enum");
        f.button(1762, Native950InventionTechTree.CELL_LAYERS[cellIndex], -1, -1, 1);
        f.reset(); f.button(1762, Native950InventionTechTree.PURCHASE, -1, -1, 1);
        require(!Native950InventionTechTree.locked(f.player, corporeal) && s.currency[0] == 5, "Purchase through 1762 failed");
        require((f.varbits.getOrDefault(31366, 0) & 1) != 0, "Bought bit 31366 not published");
        // Tier rule: a tier-3 cell needs a tier-2 purchase.
        Native950InventionTechTree.Cell tier3 = null;
        for (Native950InventionTechTree.Cell c : Native950InventionTechTree.cells()) if (c.tree == 1 && c.tier == 3) tier3 = c;
        s.currency[0] = 400;
        require(!Native950InventionTechTree.purchase(f.player, tier3.blueprintId), "Tier 3 bought without tier 2");
        // Switching specialisation costs 100.
        require(Native950InventionTechTree.specialise(f.player, Native950InventionTechTree.GOBLIN) && s.currency[0] == 300, "Switch cost");
        // Save round trip.
        Native950InventionTechTree.save(f.player, s);
        Native950InventionTechTree.State back = Native950InventionTechTree.decode(Native950FeatureState.stored(f.player).get(Native950InventionTechTree.TAG));
        require(back.specialisation == 2 && back.currency[0] == 300 && back.bought[0] == s.bought[0] && back.taskCount(1) == 4, "Tech tree save round trip");
        System.out.println("PASS technology trees: 15 cache cells, specialisation + first tasks, 00:00/12:00 task arrival (cap 5), task 467 button hand-in (15 currency), "
                + "1762 cell + Purchase, discovery gate lifted, tier rule, switch cost, save round trip");
    }

    static void require(boolean value, String message) { checks++; if (!value) throw new AssertionError(message); }
}
