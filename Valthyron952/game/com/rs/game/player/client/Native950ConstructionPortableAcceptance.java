package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.tasks.WorldTasksManager;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual portable sawmill options, shared lifetime, exact token debit and stale plank dialogue safety. */
public final class Native950ConstructionPortableAcceptance {
    private static int checks;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    private static void ticks(int n) { for (int i = 0; i < n; i++) WorldTasksManager.processTasks(); }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(180, TimeUnit.SECONDS);
        System.out.println("PASS portable sawmill: " + checks + " checks; native Deploy/Extend, shared use, original-expiry survival, 60-minute cap, atomic token debit, replacement-safe expiry and expired/remote conversion refusal.");
        System.exit(0);
    }
    private static void free(Native950QuestTestFixture f) {
        for (int y = 3255; y < 3290; y++) for (int x = 3205; x < 3250; x++) {
            boolean valid = true;
            for (int dx = -2; dx <= 2; dx++) for (int dy = -2; dy <= 2; dy++)
                if (!World.isFloorFree(0, x + dx, y + dy, 1) || World.getObjectWithType(new WorldTile(x + dx, y + dy, 0), 10) != null) valid = false;
            if (valid) { f.move(x, y, 0); f.run(2); return; }
        }
        throw new AssertionError("No portable tile");
    }
    private static void run() throws Exception {
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("mill-a", new WorldTile(3217, 3258, 0), 1)) {
            free(f); WorldTile start = new WorldTile(f.player); f.give(31043, 15);
            f.itemOption(f.slot(31043), 1); f.run(5);
            WorldObject mill = World.getObjectWithType(start, 10);
            check(mill != null && mill.getId() == 89769 && f.amount(31043) == 14, "Actual Deploy failed or wrong token debit");
            check(Native950ProductionPortables.remaining(mill) > 490, "Sawmill did not join five-minute lifecycle");
            f.itemOption(f.slot(31043), 2); f.run(2);
            Native950ProductionMenu menu = f.player.getInterfaceManager().getNative950ProductionMenu();
            check(menu.isOpen(), "Actual Extend existing option did not open choices");
            int left = Native950ProductionPortables.remaining(mill);
            f.response(1188, 8); f.run(2);
            check(f.amount(31043) == 13 && Native950ProductionPortables.remaining(mill) >= left + 497, "Extension did not debit exactly one token for five minutes");
            ticks(500);
            check(World.getObjectWithType(mill, 10) == mill && Native950ProductionPortables.remaining(mill) > 480, "Original expiry removed extended sawmill");
            int to500 = Native950ProductionPortables.remaining(mill) - 500;
            if (to500 > 0) ticks(to500);
            int extend = (Native950ProductionPortables.MAXIMUM - Native950ProductionPortables.remaining(mill)) / 500;
            check(Native950ProductionPortables.extend(f.player, mill, f.slot(31043), 31043, extend), "Bulk extension refused");
            check(Native950ProductionPortables.remaining(mill) > 5500 && Native950ProductionPortables.remaining(mill) <= 6000, "Extension exceeded sixty-minute maximum");
            int tokens = f.amount(31043);
            check(!Native950ProductionPortables.extend(f.player, mill, f.slot(31043), 31043, 1) && f.amount(31043) == tokens, "Capped extension consumed a token");
            try (Native950QuestTestFixture other = new Native950QuestTestFixture("mill-b", new WorldTile(f.player), 2)) {
                other.give(1521, 3); other.give(995, 1000);
                other.objectClick(mill, 1, mill.getId()); other.run(3);
                check(Native950ConstructionPortableSawmillUi.pending(other.player), "Other player cannot use native Make Planks quantity");
                Native950ConstructionPortableSawmillUi.count(other.player,3);Native950PofDialogue d=Native950PofDialogue.current(other.player);check(d!=null,"Price confirmation");d.choose(0); other.run(1);
                check(other.amount(8778) == 3 && other.amount(995) == 325 && other.amount(1521) == 0, "Shared sawmill charged wrong discounted fee");
                other.give(1521, 1); other.objectClick(mill, 1, mill.getId()); other.run(3);
                Native950ConstructionPortableSawmillUi.count(other.player,1);d = Native950PofDialogue.current(other.player); check(d != null, "Conversion menu failed");
                World.removeObject(mill); d.choose(0);
                check(other.amount(1521) == 1 && other.amount(995) == 325, "Removed station's stale dialogue consumed logs or coins");
            }
            WorldObject replacement = new WorldObject(89769, 10, 0, start.getX(), start.getY(), start.getPlane());
            Native950ProductionPortables.spawn(replacement); ticks(1);
            check(World.getObjectWithType(replacement, 10) == replacement && Native950ProductionPortables.remaining(replacement) == 499, "Old timer removed replacement sawmill");
            f.give(1521, 1); f.give(995, 225); Native950ConstructionPortableSawmill.open(f.player, replacement);
            Native950ConstructionPortableSawmillUi.count(f.player,1);Native950PofDialogue stale = Native950PofDialogue.current(f.player); check(stale != null, "Replacement sawmill menu missing");
            f.move(start.getX() + 10, start.getY(), start.getPlane()); stale.choose(0);
            check(f.amount(1521) == 1 && f.amount(995) == 225, "Remote deferred conversion used portable discount");
            check(Native950ProductionPortables.remaining(replacement) == 497, "Movement did not advance exactly two sawmill ticks");
            ticks(496); check(World.getObjectWithType(replacement, 10) == replacement, "Replacement expired early");
            ticks(1); check(World.getObjectWithType(replacement, 10) != replacement, "Replacement did not expire after five minutes");
        }
    }
}