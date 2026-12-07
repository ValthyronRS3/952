package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Saved scroll unlock, real native Read, atomic furniture retention, contract repair and native Measure HUD. */
public final class Native950ConstructionProficiencyAcceptance {
    private static int checks;
    private static final long[] now = {1800000000000L};
    private static void check(boolean yes, String why) { checks++; if (!yes) throw new AssertionError(why); }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(180, TimeUnit.SECONDS);
        System.out.println("PASS Construction proficiency: " + checks + " checks; native Read, permanent unlock, plank chance boundaries, inventory/box retention, contract repair, Artificer's Measure stacks/timer/save.");
        System.exit(0);
    }
    private static void run() throws Exception {
        Native950ConstructionProficiency.verify(); Native950BuffBar.verifyCacheBindings();
        Native950CraftingPerks.clock = () -> now[0];
        Native950QuestTestFixture f = new Native950QuestTestFixture("proficient-a", new WorldTile(3217, 3258, 0));
        try {
            f.level(Skills.CONSTRUCTION, 59); f.level(Skills.DUNGEONEERING, 60); f.give(31451, 1); f.run(2);
            f.itemOption(f.slot(31451), 1); f.run(2);
            check(!Native950ConstructionProficiency.learned(f.player) && f.amount(31451) == 1, "Low base level consumed scroll");
            f.level(Skills.CONSTRUCTION, 60);
            f.player.getControlerManager().startControler(new Controller() { public void start() { } public boolean canDeleteInventoryItem(int id, int n) { return false; } });
            check(!Native950ConstructionProficiency.read(f.player, f.slot(31451)) && f.amount(31451) == 1, "Controller refusal consumed scroll");
            f.player.getControlerManager().forceStop();
            long rejected = f.input.snapshot().rejectedActions;
            f.itemOption(f.slot(31451), 1); f.run(2);
            check(Native950ConstructionProficiency.learned(f.player) && f.amount(31451) == 0 && f.input.snapshot().rejectedActions == rejected, "Native Read failed permanent unlock");
            f.give(31451, 1); f.itemOption(f.slot(31451), 1); f.run(2);
            check(f.amount(31451) == 1, "Duplicate scroll consumed");
            Native950Dungeoneering.changeTokens(f.player, 50000);
            int tokens = Native950Dungeoneering.tokens(f.player);
            check(Native950DgRewardsShop.buy(f.player, Native950DgRewardsShop.find("Scroll of proficiency")).contains("already unlocked") && Native950Dungeoneering.tokens(f.player) == tokens, "Learned scroll repurchase spent tokens");
            f = f.relog("proficient-b");
            check(Native950ConstructionProficiency.learned(f.player), "Full save/relog lost unlock");
            probability(f.player);
            f.level(Skills.CONSTRUCTION, 99); f.clearInventory();
            Native950BuffBar.attach(f.player); Native950BuffBar.bootstrap(f.player);
            Native950ConstructionTables.Row row = furniture(960, 3);
            Native950ConstructionProficiency.rolls = bound -> 0;
            inputs(f, row, false);
            int required = count(row), before = f.amount(row.plank);
            double xp = f.xp(Skills.CONSTRUCTION);
            check(new Native950ConstructionAction(row, 1).complete(f.player), "Furniture creation failed");
            check(f.amount(row.itemId) == 1 && f.amount(row.plank) == before - required + required / 3 && f.xp(Skills.CONSTRUCTION) > xp, "Furniture retention did not atomically deliver full-XP product and saved planks");
            check(Native950CraftingPerks.stacks(f.player) == 0, "Unworn measure granted stack");
            f.clearInventory(); inputs(f, row, false);
            int refusedPlanks = f.amount(row.plank); double refusedXp = f.xp(Skills.CONSTRUCTION);
            f.player.getControlerManager().startControler(new Controller() { public void start() { } public boolean canAddInventoryItem(int id, int n) { return false; } });
            check(!new Native950ConstructionAction(row, 1).complete(f.player) && f.amount(row.plank) == refusedPlanks && f.amount(row.itemId) == 0 && f.xp(Skills.CONSTRUCTION) == refusedXp, "Refused output consumed materials or granted XP");
            f.player.getControlerManager().forceStop();
            f.clearInventory(); inputs(f, row, true);
            f.player.getEquipment().getItems().set(Equipment.SLOT_SHIELD, new Item(50805));
            Native950ConstructionPlankBox.State box = Native950ConstructionPlankBox.state(f.player); box.held[0] = required; Native950ConstructionPlankBox.save(f.player, box);
            int allBefore = f.amount(960) + Native950ConstructionPlankBox.held(f.player, 960);
            f.frames.clear();
            check(new Native950ConstructionAction(row, 1).complete(f.player), "Mixed backpack/plank-box furniture failed");
            f.drain();
            check(f.amount(960) + Native950ConstructionPlankBox.held(f.player, 960) == allBefore - required + required / 3, "Box-backed saved planks lost or duplicated");
            check(Native950CraftingPerks.stacks(f.player) == 1 && Integer.valueOf(1).equals(f.varbits.get(48179)), "Construction save did not grant native Measure stack");
            check(script(f, 4252, 44879, 500) && Native950BuffBar.route(44879) == Native950BuffBar.ROUTE_DURATION, "Measure lacks native five-minute countdown");
            check(Math.abs(Native950ConstructionOutfit.multiplier(f.player) - 1.005) < 0.000001, "Measure XP not in Construction multiplier");
            for (int i = 0; i < 15; i++) Native950CraftingPerks.savedMaterial(f.player);
            check(Native950CraftingPerks.stacks(f.player) == 10 && Native950CraftingPerks.experienceBonus(f.player, 100) == 5, "Measure stack/XP cap incorrect");
            now[0] += 120000; f = f.relog("proficient-c");
            Native950BuffBar.attach(f.player); Native950BuffBar.bootstrap(f.player); f.frames.clear(); Native950CraftingPerks.pulse(f.player); f.drain();
            check(Native950CraftingPerks.stacks(f.player) == 10 && script(f, 4252, 44879, 300), "Measure save/relog lost stacks or remaining countdown");
            now[0] += 180000; Native950CraftingPerks.pulse(f.player); f.drain();
            check(Native950CraftingPerks.stacks(f.player) == 0 && Native950BuffBar.shown(f.player, 44879) == -1, "Expired Measure buff retained effect/UI");
            contract(f);
            byte[] future = {9, 4, 3}; Native950FeatureState.put(f.player, 189, future); f.clearInventory(); f.give(31451, 1);
            check(!Native950ConstructionProficiency.read(f.player, f.slot(31451)) && f.amount(31451) == 1 && Arrays.equals(future, Native950FeatureState.stored(f.player).get(189)), "Unknown save payload was overwritten");
        } finally { f.close(); Native950CraftingPerks.clock = System::currentTimeMillis; Native950ConstructionProficiency.rolls = bound -> java.util.concurrent.ThreadLocalRandom.current().nextInt(bound); }
    }
    private static void probability(Player p) {
        int[] planks = {960, 8778, 8780, 8782}, basis = {5000, 2500, 2000, 1000};
        for (int i = 0; i < planks.length; i++) {
            final int pass = basis[i] - 1, fail = basis[i];
            Native950ConstructionProficiency.rolls = n -> pass;
            check(Native950ConstructionProficiency.saved(p, planks[i], 8, Native950ConstructionProficiency.probability(planks[i])) == 2, "One roll per full three-plank group " + planks[i]);
            Native950ConstructionProficiency.rolls = n -> fail;
            check(Native950ConstructionProficiency.saved(p, planks[i], 8, Native950ConstructionProficiency.probability(planks[i])) == 0, "Chance boundary " + planks[i]);
        }
        Native950ConstructionProficiency.rolls = n -> 0;
        check(Native950ConstructionProficiency.saved(p, 960, 2, .5) == 0 && Native950ConstructionProficiency.saved(p, 63190, 6, .5) == 0, "Unsupported planks/small recipe saved planks");
        p.getEquipment().getItems().set(Equipment.SLOT_SHIELD, new Item(50805));
        Native950ConstructionProficiency.rolls = n -> 6249;
        check(Native950ConstructionProficiency.saved(p, 960, 3, Native950CraftingPerks.savingChance(p, .5)) == 1, "Measure did not multiply probability by 1.25");
        Native950ConstructionProficiency.rolls = n -> 6250;
        check(Native950ConstructionProficiency.saved(p, 960, 3, Native950CraftingPerks.savingChance(p, .5)) == 0, "Measure probability upper boundary");
        p.getEquipment().getItems().set(Equipment.SLOT_SHIELD, null);
    }
    private static Native950ConstructionTables.Row furniture(int plank, int minimum) {
        for (Native950ConstructionTables.Row r : Native950ConstructionTables.rows()) if (r.family == Native950ConstructionTables.Family.FURNITURE && r.plank == plank && count(r) >= minimum && r.usesNails() && Native950ConstructionTables.plans(r.itemId).isEmpty()) return r;
        throw new AssertionError("No furniture fixture");
    }
    private static int count(Native950ConstructionTables.Row row) { int n = 0; for (Item i : row.recipe.consumed()) if (i.getId() == row.plank) n += i.getAmount(); return n; }
    private static void inputs(Native950QuestTestFixture f, Native950ConstructionTables.Row row, boolean box) {
        f.give(2347, 1); f.give(8794, 1); if (box) f.give(51022, 1);
        for (Item i : row.recipe.consumed()) f.give(i.getId(), i.getId() == row.plank && box ? 1 : Native950ConstructionTables.isNail(i.getId()) ? 100 : i.getAmount());
    }
    private static void contract(Native950QuestTestFixture f) {
        f.clearInventory(); f.level(Skills.CONSTRUCTION, 99); Native950ConstructionProficiency.rolls = n -> 0;
        check(Native950ConstructionContracts.assign(f.player, "aggie"), "Contract assignment failed");
        for (int id : Native950ConstructionContracts.state(f.player).spots()) {
            Native950ConstructionContracts.Spot s = Native950ConstructionContracts.spot(id);
            Native950ConstructionContracts.Furniture piece = Native950ConstructionContracts.FURNITURE.get(s.furniture);
            if (piece.planks < 3) continue;
            f.give(2347, 1); f.give(8794, 1); f.give(8782, piece.planks); f.give(4824, piece.nails);
            for (int[] extra : piece.extras) f.give(extra[0] < 0 ? 2361 : extra[0], extra[1]);
            check(Native950ConstructionContracts.complete(f.player, new WorldObject(id, 10, 0, s.x, s.y, s.plane), Native950ConstructionContracts.TIERS[3], 4824, piece.nails), "Contract repair failed");
            check(f.amount(8782) == piece.planks / 3 && Native950CraftingPerks.stacks(f.player) == 1, "Contract did not save one plank per group / restart expired Measure stack"); return;
        }
        throw new AssertionError("No three-plank contract fixture");
    }
    private static boolean script(Native950QuestTestFixture f, int script, int struct, int count) {
        for (Native950QuestTestFixture.Frame frame : f.frames) { byte[] b = frame.body;
            if (frame.kind == ServerPacket.RUNCLIENTSCRIPT && b.length == 15 && b[0] == 'i' && b[1] == 'i' && b[2] == 0 && Native950QuestTestFixture.be(b, 11) == script && Native950QuestTestFixture.be(b, 7) == struct && Native950QuestTestFixture.be(b, 3) == count) return true;
        } return false;
    }
}
