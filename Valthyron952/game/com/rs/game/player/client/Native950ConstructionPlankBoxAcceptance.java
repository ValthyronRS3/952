package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Box-only furniture/refining via actual menus and exact staged source claims. */
public final class Native950ConstructionPlankBoxAcceptance {
    private static int checks;
    private static void check(boolean yes, String why) { checks++; if (!yes) throw new AssertionError(why); }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(180, TimeUnit.SECONDS);
        System.out.println("PASS Construction plank box: " + checks + " checks; box-only furniture and all eleven refined planks, quantity menus, carried-first use, full-bag/stale/controller refusal and saved balances.");
        System.exit(0);
    }
    private static void box(Native950QuestTestFixture f, int plank, int n) {
        if (f.amount(51022) == 0) f.give(51022, 1);
        Native950ConstructionPlankBox.State state = Native950ConstructionPlankBox.state(f.player);
        Arrays.fill(state.held, 0); state.held[Native950ConstructionPlankBox.slot(plank)] = n; Native950ConstructionPlankBox.save(f.player, state);
    }
    private static void tools(Native950QuestTestFixture f, Native950ConstructionTables.Row row) { for (int id : row.recipe.tools()) if (f.amount(id) == 0) f.give(id, 1); }
    private static void run() throws Exception {
        Native950QuestTestFixture f = new Native950QuestTestFixture("plankbox-a", new WorldTile(3217, 3258, 0));
        WorldObject bench = new WorldObject(139147, 10, 0, 3218, 3258, 0), mill = new WorldObject(125052, 10, 0, 3218, 3264, 0);
        World.spawnObject(bench); World.spawnObject(mill);
        try {
            f.level(Skills.CONSTRUCTION, 120);
            Native950ConstructionTables.Row oak = Native950ConstructionTables.row(61977);
            check(oak != null && oak.recipe.consumed().length == 1 && Native950ConstructionMaterials.required(oak) == 8, "Oak larder fixture changed");
            Native950HousingState.EMPTY.withOwned(true).withTutorial(11).commit(f.player);
            box(f, 8778, 25); tools(f, oak); f.approach(bench);
            f.drain(); check(wire(f, 8778) == 25, "Native container895 omitted initial plank balance");
            List<Native950ProductionMenu.Choice> choices = Native950Construction.choices(f.player, bench);
            Native950ProductionMenu.Choice choice = null; for (Native950ProductionMenu.Choice c : choices) if (c.recipe() == oak.recipe) choice = c;
            check(choice != null && Native950ConstructionMaterials.maximum(f.player, oak.recipe) == 3, "Box-only furniture missing from actual station menu/material maximum");
            f.objectClick(bench, 1, bench.getId()); f.run(3);
            Native950ProductionMenu menu = f.player.getInterfaceManager().getNative950ProductionMenu();
            check(f.player.getInterfaceManager().containsInterface(1516), "Encrypted Construct failed to open native furniture interface");
            int key = Native950HousingCatalog.furniture(oak.itemId).key;
            f.button(1516, 25, 1, key, oak.itemId); f.button(1516, 40, 1, 2, -1); f.button(1516, 23, 1, -1, -1);
            f.run(70);
            check(f.amount(oak.itemId) == 3 && Native950ConstructionPlankBox.held(f.player, 8778) == 1 && f.amount(8778) == 0, "Box-only Make all failed exact three-piece exchange");
            check(wire(f, 8778) == 1, "Native plank container did not update after furniture construction");
            f.clearInventory(); box(f, 8778, 8); tools(f, oak); f.give(8778, 2);
            check(new Native950ConstructionAction(oak, 1).complete(f.player) && f.amount(8778) == 0 && Native950ConstructionPlankBox.held(f.player, 8778) == 2, "Backpack planks were not used before box contents");
            f.clearInventory(); box(f, 8778, 8); tools(f, oak);
            while (f.player.getInventory().getFreeSlots() > 0) f.give(2309, 1);
            double xp = f.xp(Skills.CONSTRUCTION);
            check(!new Native950ConstructionAction(oak, 1).complete(f.player) && Native950ConstructionPlankBox.held(f.player, 8778) == 8 && f.xp(Skills.CONSTRUCTION) == xp, "Full backpack spent box planks or XP");
            f.clearInventory(); box(f, 8778, 8); tools(f, oak);
            final Player player = f.player;
            f.player.getControlerManager().startControler(new Controller() { public void start() { } public boolean canAddInventoryItem(int id, int amount) { Native950ConstructionPlankBox.take(player, 8778, 1); return true; } });
            check(!new Native950ConstructionAction(oak, 1).complete(f.player) && f.amount(oak.itemId) == 0 && Native950ConstructionPlankBox.held(f.player, 8778) == 7, "Controller changed box under staged transaction");
            f.player.getControlerManager().forceStop();
            f.clearInventory(); box(f, 8778, 8); tools(f, oak);
            f.player.getControlerManager().startControler(new Controller() { public void start() { } public boolean canAddInventoryItem(int id, int amount) { Native950Skilling.consumeItem(player, 51022, 1); return true; } });
            check(!new Native950ConstructionAction(oak, 1).complete(f.player) && f.amount(oak.itemId) == 0 && Native950ConstructionPlankBox.state(f.player).held[1] == 8, "Removed carried box still funded production");
            f.player.getControlerManager().forceStop();
            f.clearInventory();
            Native950FeatureState.put(f.player, Native950ConstructionProficiency.TAG, new byte[]{1, 1}); Native950ConstructionProficiency.rolls = n -> 0;
            int refined = 0;
            for (Native950ConstructionTables.Row row : Native950ConstructionTables.rows()) if (row.family == Native950ConstructionTables.Family.REFINED) {
                int plank = Native950ConstructionMaterials.plank(row), cost = Native950ConstructionMaterials.required(row);
                check(plank > 0 && cost > 0, "Refined row lacks box plank " + row.itemId);
                f.clearInventory(); box(f, plank, cost * 2); tools(f, row);
                check(Native950ConstructionMaterials.maximum(f.player, row.recipe) == 2 && new Native950ConstructionAction(row, 1).complete(f.player)
                        && f.amount(row.itemId) == 1 && Native950ConstructionPlankBox.held(f.player, plank) == cost, "Box-only refinement/refined scroll exclusion " + row.itemId);
                refined++;
            }
            check(refined == 11, "Expected all eleven refined plank types");
            Native950ConstructionTables.Row normal = null;
            for (Native950ConstructionTables.Row row : Native950ConstructionTables.rows()) if (row.family == Native950ConstructionTables.Family.REFINED && Native950ConstructionMaterials.plank(row) == 960) normal = row;
            f.clearInventory(); int cost = Native950ConstructionMaterials.required(normal); box(f, 960, cost * 2); tools(f, normal); f.approach(mill);
            f.objectClick(mill, 1, mill.getId()); f.run(3);
            menu = f.player.getInterfaceManager().getNative950ProductionMenu();
            check(menu.isNativeOpen() && menu.maximumQuantity() == 2, "Native sawmill Make-X omits stored planks");
            f.response(1370, 30); f.run(15);
            check(f.amount(normal.itemId) == 2 && Native950ConstructionPlankBox.held(f.player, 960) == 0, "Native sawmill Make-X failed boxed-only recipe");
            f.clearInventory(); box(f, 960, cost * 2); tools(f, normal); f.objectClick(mill, 1, mill.getId()); f.run(3);
            Native950Skilling.consumeItem(f.player, 51022, 1); f.response(1370, 30); f.run(10);
            check(f.amount(normal.itemId) == 0 && Native950ConstructionPlankBox.state(f.player).held[0] == cost * 2, "Stale native Make-X spent contents after box removal");
            f.give(51022, 1); f = f.relog("plankbox-b");
            check(Native950ConstructionPlankBox.held(f.player, 960) == cost * 2, "Save/relog lost preserved box balance");
            Native950ConstructionPlankBox.publish(f.player); f.drain(); check(wire(f, 960) == cost * 2, "Login publication lost native stored-material display");
        } finally { f.close(); World.removeObject(bench); World.removeObject(mill); Native950ConstructionProficiency.rolls = n -> java.util.concurrent.ThreadLocalRandom.current().nextInt(n); }
    }
    private static int wire(Native950QuestTestFixture f, int item) {
        int found = -1;
        for (Native950QuestTestFixture.Frame frame : f.frames) {
            byte[] b = frame.body;
            if (frame.kind != com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.UPDATE_INV_FULL || b.length < 5 || ((b[0] & 255) << 8 | (b[1] & 255)) != 895) continue;
            check(b.length == 49 && b[3] == 0 && b[4] == 11, "Wrong native plank-box container shape"); found = 0;
            for (int offset = 5; offset < b.length; offset += 4) if ((((b[offset] & 255) << 16) | ((b[offset + 1] & 255) << 8) | (b[offset + 2] & 255)) - 1 == item) found = b[offset + 3] & 255;
        }
        return found;
    }
}
