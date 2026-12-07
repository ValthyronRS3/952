package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Earned lap pages, real lectern clicks, native Make-X, atomic recipes, one-time claim and saved refused payouts. */
public final class Native950AgilityCodicesAcceptance {
    private static int checks;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0])); Native950AgilityCodices.verify();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(180, TimeUnit.SECONDS);
        System.out.println("PASS Anachronia codices: " + checks + " checks; guaranteed lap pages, full-bag floor custody, saved refused payouts/search, four real native Make-X products, exact costs/XP, unlocked ability and stale/remote/forged refusal.");
        System.exit(0);
    }
    private static void run() throws Exception {
        Native950QuestTestFixture f = new Native950QuestTestFixture("codex-a", new WorldTile(5440, 2330, 0));
        try {
            f.level(Skills.CRAFTING, 1);
            WorldObject lectern = World.getObjectWithSlot(new WorldTile(5441, 2330, 0), 2);
            check(lectern != null && Native950AgilityCodices.handlesObject(lectern, 1) && Native950AgilityCodices.handlesObject(lectern, 2), "Paired native lectern not routed");
            for (int i = 0; i < 51; i++) Native950AgilityAnachronia.traverse(f.player, i);
            check(f.amount(47925) == 0, "Incomplete lap awarded pages");
            Native950AgilityAnachronia.traverse(f.player, 51);
            check(f.amount(47925) == 10 && Native950AgilityCodices.pendingPages(f.player) == 0, "Full lap did not award exactly ten pages");
            Native950AgilityAnachronia.traverse(f.player, 51);
            check(f.amount(47925) == 10, "Repeating final obstacle duplicated lap pages");
            f.objectClick(lectern, 2, lectern.getId()); f.run(4);
            check(f.amount(47925) == 35 && Native950AgilityCodices.searched(f.player), "Actual Search did not grant one-time 25 pages");
            f.objectClick(lectern, 2, lectern.getId()); f.run(4);
            check(f.amount(47925) == 35, "Repeated Search minted pages");
            f = f.relog("codex-b");
            check(Native950AgilityCodices.searched(f.player), "Full save lost one-time claim");
            f.objectClick(lectern, 2, lectern.getId()); f.run(4);
            check(f.amount(47925) == 35, "Relog allowed repeated Search");
            f.itemOption(f.slot(47925), 1); f.run(2);
            check(!f.player.getInterfaceManager().getNative950ProductionMenu().isOpen() && f.amount(47925) == 35, "Backpack Convert bypassed lectern");

            int[] products = {47926, 47929, 47927, 47930};
            for (int i = 0; i < products.length; i++) {
                f.clearInventory(); int cost = i < 2 ? 500 : 750; f.give(47925, cost);
                double before = f.xp(Skills.CRAFTING);
                f.objectClick(lectern, 1, lectern.getId()); f.run(4);
                Native950ProductionMenu menu = f.player.getInterfaceManager().getNative950ProductionMenu();
                check(menu.isNativeOpen() && menu.currentCategoryId() == 15262, "Lectern did not mount native codex Make-X");
                f.button(1371, 22, 1, 1 + 4 * i, products[i]); f.run(1);
                check(menu.selectedDisplayId() == products[i] && menu.maximumQuantity() == 1, "Native codex selection/cost mismatch");
                f.response(1370, 30); f.run(5);
                check(f.amount(products[i]) == 1 && f.amount(47925) == 0, "Codex transaction used wrong material quantity");
                check(Math.abs(f.xp(Skills.CRAFTING) - before - 10) < 0.00001, "Codex did not award ten Crafting XP");
                if (i == 0) {
                    f.itemOption(f.slot(products[i]), 1); f.run(2);
                    check(Native950AbilityUnlocks.has(f.player, "double_surge") && f.amount(products[i]) == 0, "Earned codex Read did not unlock second Surge");
                }
            }
            f.clearInventory(); f.give(47925, 750); for (int slot = 1; slot < 28; slot++) f.player.getInventory().items.set(slot, new Item(1511));
            double before = f.xp(Skills.CRAFTING);
            f.objectClick(lectern, 1, lectern.getId()); f.run(3); f.response(1370, 30); f.run(4);
            check(f.amount(47925) == 750 && f.amount(47926) == 0 && f.xp(Skills.CRAFTING) == before, "Full inventory lost pages or granted XP");
            f.closeModal(); f.run(1); f.clearInventory(); f.give(47925, 500);
            f.objectClick(lectern, 1, lectern.getId()); f.run(3); f.move(5450, 2330, 0);
            f.response(1370, 30); f.run(4);
            check(f.amount(47925) == 500 && f.amount(47926) == 0, "Remote stale menu converted pages");
            f.closeModal(); f.run(1); f.move(5440, 2330, 0); f.clearInventory();
            for (int slot = 0; slot < 28; slot++) f.player.getInventory().items.set(slot, new Item(1511));
            check(Native950AgilityCodices.completedLap(f.player), "Full-bag lap entitlement refused");
            FloorItem pages = null;
            for (FloorItem item : World.getRegion(f.player.getRegionId()).getGroundItemsSafe())
                if (item.getId() == 47925 && item.getTile().matches(f.player) && Native950GroundItemsView.visibleTo(f.player, item)) pages = item;
            check(pages != null && pages.getAmount() == 10 && Native950AgilityCodices.pendingPages(f.player) == 0, "Full-bag pages not placed at feet");
            Native950AreaLoot.setEnabled(f.player, false); f.player.getInventory().items.set(0, null); f.pickup(pages); f.run(4);
            check(f.amount(47925) == 10, "Earned floor pages cannot be taken");
            f.clearInventory(); f.player.getControlerManager().startControler(new Controller() {
                public void start() { }
                @Override public boolean canAddInventoryItem(int id, int amount) { return id != 47925; }
            });
            check(Native950AgilityCodices.completedLap(f.player) && Native950AgilityCodices.pendingPages(f.player) == 10 && f.amount(47925) == 0, "Controller veto lost earned credit");
            f.player.getControlerManager().forceStop(); f = f.relog("codex-c");
            check(Native950AgilityCodices.pendingPages(f.player) == 10, "Save lost refused page payout");
            check(Native950AgilityCodices.deliverPending(f.player) && f.amount(47925) == 10 && Native950AgilityCodices.pendingPages(f.player) == 0, "Saved payout could not be delivered");
            Native950AgilityCodices.deliverPending(f.player); check(f.amount(47925) == 10, "Payout replay duplicated pages");
            byte[] future = {2, 0, 0, 0, 0, 0}; Native950FeatureState.put(f.player, Native950AgilityCodices.TAG, future);
            check(!Native950AgilityCodices.completedLap(f.player) && !Native950AgilityCodices.search(f.player, lectern)
                    && Arrays.equals(future, Native950FeatureState.stored(f.player).get(Native950AgilityCodices.TAG)), "Future reward state was overwritten");
            check(!Native950AgilityCodices.handlesObject(new WorldObject(113677, 10, 1, 5442, 2330, 0), 1), "Forged lectern placement accepted");
        } finally { f.close(); }
    }
}