package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;

import java.util.function.BiConsumer;

/**
 * SKILLS11P2 herblore acceptance, Flash Powder Factory section ({@link Native950HerbloreFlashFactory}): Brian O'Richard's
 * requirements and Quick start, the arena kit, reagent A/B, a charge machine, the mixer score (100 + charge + apparatus +
 * residue bonuses), the catalyst machine and its cooldown, an obstacle crossing, Abandon -&gt; Brian points (score x 0.1428,
 * cap 180), the reward shop (botanist's outfit) and the mask add-on. Driven through the encrypted router
 * ({@link Native950QuestTestFixture}) on the real 950 map, with pinned rolls.
 */
final class Native950HerbloreSkills11P2Dnd {
    private Native950HerbloreSkills11P2Dnd() { }
    private static BiConsumer<Boolean, String> check;
    private static void check(boolean ok, String why) { check.accept(ok, why); }
    private static Native950BSysDistractions sys;

    static String summary() { return ", Flash Powder Factory (entry, reagents, charge, mixer score, catalyst, obstacle, Brian points, reward shop, mask add-on)"; }

    static void tick(Native950QuestTestFixture f, int n) { for (int i = 0; i < n; i++) { sys.worldTick(); sys.playerTick(f.player); f.run(1); } }

    static int option(int item, String label) {
        String[] ops = ItemDefinitions.getItemDefinitions(item).inventoryOptions;
        for (int i = 0; ops != null && i < ops.length; i++) if (label.equalsIgnoreCase(ops[i])) return i < 3 ? i + 1 : i + 4; // cache op 4/5 = UI option 7/8 (Native950InventoryMenu.ordinaryCacheOption)
        return -1;
    }

    static void acceptance(BiConsumer<Boolean, String> c) throws Exception {
        check = c;
        sys = Native950BSysDistractions.live();
        check(sys != null, "sys:distractions loaded");
        Native950HerbloreFlashFactory ff = Native950HerbloreFlashFactory.live();
        check(ff != null, "Flash Powder Factory is a sys:distractions activity");
        ff.verifyCacheBindings();
        java.util.function.DoubleSupplier live = Native950HerbloreFlashFactory.rolls;
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("herbfpf", new WorldTile(3039, 4967, 0))) {
            Native950HerbloreFlashFactory.rolls = () -> 0.0;
            World.getRegion(Native950HerbloreFlashFactory.BRIAN_TILE.getRegionId(), true);
            World.getRegion(Native950HerbloreFlashFactory.CATALYST_TILE.getRegionId(), true);
            tick(f, 2); f.sync();
            NPC brian = ff.brian;
            check(brian != null && !brian.hasFinished() && brian.getPlane() == 0 && Math.abs(brian.getX() - 3038) <= 2 && Math.abs(brian.getY() - 4968) <= 2, "Brian O'Richard in the Rogues' Den: " + brian);
            check("Quick start".equals(brian.getNative950MenuOption(3)) && "Claim rewards".equals(brian.getNative950MenuOption(4)), "Brian's cache options");
            // Requirements: 75 Thieving, 75 Agility, 50 Herblore.
            f.level(Skills.THIEVING, 74); f.level(Skills.AGILITY, 75); f.level(Skills.HERBLORE, 50);
            f.approachNpc(brian); f.npcClick(brian, 3); tick(f, 2);
            check(Native950HerbloreFlashFactory.game(f.player) == null && f.said("75 Thieving, 75 Agility and 50 Herblore"), "Quick start refused below 75 Thieving: " + f.messages());
            f.level(Skills.THIEVING, 75);
            f.approachNpc(brian); f.npcClick(brian, 3); tick(f, 3);
            Native950HerbloreFlashFactory.Game g = Native950HerbloreFlashFactory.game(f.player);
            check(g != null && Native950HerbloreFlashFactory.inArena(f.player), "Quick start puts the player in the factory: " + f.player);
            check(f.amount(Native950HerbloreFlashFactory.CATALYTIC) == 6 && f.amount(Native950HerbloreFlashFactory.APPARATUS) == 3 && f.amount(Native950HerbloreFlashFactory.EMPTY_A) == 1
                    && f.amount(Native950HerbloreFlashFactory.EMPTY_B) == 1 && f.amount(Native950HerbloreFlashFactory.FUNNEL) == 1, "6 catalytic powder, 3 apparatus, both flasks, the funnel");
            check(g.endTick - g.startTick == 1500, "15-minute game");
            // Reagents: only the active machine fills.
            int[] a = Native950HerbloreFlashFactory.REAGENT_A[g.activeA], inactiveA = Native950HerbloreFlashFactory.REAGENT_A[(g.activeA + 1) % 4];
            WorldObject off = World.getObjectWithType(new WorldTile(inactiveA[2], inactiveA[3], 1), 10);
            f.approach(off); f.objectClick(off, 1, off.getId()); tick(f, 2);
            check(f.amount(Native950HerbloreFlashFactory.FULL_A) == 0 && f.said("isn't active"), "An inactive reagent machine does nothing");
            WorldObject ma = World.getObjectWithType(new WorldTile(a[2], a[3], 1), 10);
            check(ma != null && ma.getId() == a[0], "Reagent machine A multiloc " + a[0]);
            f.approach(ma); f.objectClick(ma, 1, 64638); tick(f, 2);
            check(f.amount(Native950HerbloreFlashFactory.FULL_A) == 1 && f.amount(Native950HerbloreFlashFactory.EMPTY_A) == 0, "Fill flask (a)");
            int[] b = Native950HerbloreFlashFactory.REAGENT_B[g.activeB];
            WorldObject mb = World.getObjectWithType(new WorldTile(b[2], b[3], 1), 10);
            f.approach(mb); f.objectClick(mb, 1, 64640); tick(f, 2);
            check(f.amount(Native950HerbloreFlashFactory.FULL_B) == 1, "Fill flask (b)");
            // Charge machine: +10% for 100 seconds.
            int[] ch = Native950HerbloreFlashFactory.CHARGE[g.charges[0]];
            WorldObject mc = World.getObjectWithType(new WorldTile(ch[2], ch[3], 1), 10);
            f.approach(mc); f.objectClick(mc, 1, 64654); tick(f, 2);
            check(g.chargeUntil[0] > ff.tick && g.chargeUntil[0] - ff.tick <= 166, "Funnel charged for 100 seconds");
            // Mixer: 100 x (1 + 10% charge + 3 x 2.5% apparatus) = 117.
            WorldObject mixer = World.getObjectWithType(new WorldTile(3028, 5014, 1), 10);
            double hx = f.xp(Skills.HERBLORE);
            f.approach(mixer); f.objectClick(mixer, 1, mixer.getId()); tick(f, 2);
            check(g.score == 117 && g.batches == 1, "First batch: 117 points (charge 10% + apparatus 7.5%), got " + g.score);
            check(f.amount(Native950HerbloreFlashFactory.CATALYTIC) == 5 && f.amount(Native950HerbloreFlashFactory.EMPTY_A) == 1 && f.amount(Native950HerbloreFlashFactory.EMPTY_B) == 1, "Powder used, flasks emptied");
            check(f.xp(Skills.HERBLORE) - hx == 50, "APPROX Herblore XP: one per level");
            // Second batch: residue +1%.
            a = Native950HerbloreFlashFactory.REAGENT_A[g.activeA]; b = Native950HerbloreFlashFactory.REAGENT_B[g.activeB];
            ma = World.getObjectWithType(new WorldTile(a[2], a[3], 1), 10); mb = World.getObjectWithType(new WorldTile(b[2], b[3], 1), 10);
            f.approach(ma); f.objectClick(ma, 1, 64638); tick(f, 2); f.approach(mb); f.objectClick(mb, 1, 64640); tick(f, 2);
            f.approach(mixer); f.objectClick(mixer, 1, mixer.getId()); tick(f, 2);
            check(g.score == 117 + 118 && g.batches == 2, "Second batch: residue +1% = 118, score " + g.score);
            // Catalyst machine: two powder, then 1.5 minutes before more.
            WorldObject cat = World.getObjectWithType(Native950HerbloreFlashFactory.CATALYST_TILE, 10);
            check(cat != null && cat.getId() == Native950HerbloreFlashFactory.CATALYST, "Catalyst machine (Unlock) in the centre");
            f.approach(cat); f.objectClick(cat, 1, cat.getId()); tick(f, 2);
            check(f.amount(Native950HerbloreFlashFactory.CATALYTIC) == 6, "Unlock: +2 catalytic powder");
            f.objectClick(cat, 1, cat.getId()); tick(f, 2);
            check(f.amount(Native950HerbloreFlashFactory.CATALYTIC) == 6 && f.said("needs time to refill"), "Catalyst cooldown");
            check(Math.abs(Native950HerbloreFlashFactory.unlockChance(75) - (1 + Math.floor(255 * 74 / 98.0)) / 256.0) < 1e-12 && Native950HerbloreFlashFactory.unlockChance(99) == 1.0, "Wiki Thieving chart (0/255)");
            // An obstacle takes the player to its far side.
            WorldObject obstacle = World.getObjectWithType(new WorldTile(3032, 5028, 1), 10);
            check(obstacle != null && obstacle.getId() == 64672, "Vent chamber at 3032,5028");
            f.approach(obstacle); WorldTile before = new WorldTile(f.player);
            f.objectClick(obstacle, 1, obstacle.getId()); tick(f, 5);
            check(Native950HerbloreFlashFactory.inArena(f.player) && Math.max(Math.abs(f.player.getX() - before.getX()), Math.abs(f.player.getY() - before.getY())) >= 3, "Pass through the vent chamber: " + before + " -> " + f.player);
            // Abandon: game over, Brian points = floor(235 x 0.1428) = 33.
            int op = option(Native950HerbloreFlashFactory.CATALYTIC, "Abandon");
            check(op > 0, "Catalytic powder has the cache Abandon option");
            f.itemOption(f.slot(Native950HerbloreFlashFactory.CATALYTIC), op); tick(f, 3);
            check(Native950HerbloreFlashFactory.game(f.player) == null && !Native950HerbloreFlashFactory.inArena(f.player), "Abandon ends the game: " + f.player + " option " + op + " " + f.messages());
            for (int id : Native950HerbloreFlashFactory.GAME_ITEMS) check(f.amount(id) == 0, "factory item " + id + " removed");
            check(Native950HerbloreFlashFactory.points(f.player) == 33, "235 points x 0.1428 = 33 Brian points, got " + Native950HerbloreFlashFactory.points(f.player));
            // Per-game cap of 180.
            Native950HerbloreFlashFactory.Game big = new Native950HerbloreFlashFactory.Game(); big.score = 2000;
            ff.end(f.player, big, false);
            check(Native950HerbloreFlashFactory.points(f.player) == 33 + 180, "180 Brian points at most per game");
            // Reward shop: the botanist's outfit (Flash Factory Reward Shop prices).
            Native950Dnd.put(f.player, "flash.points", 1200);
            f.clearInventory();
            f.approachNpc(brian); f.npcClick(brian, 4); tick(f, 2);
            f.choose(2); tick(f, 1); f.choose(1); tick(f, 2);
            check(f.amount(25190) == 1 && Native950HerbloreFlashFactory.points(f.player) == 200, "Botanist's mask for 1,000 Brian points through Claim rewards: " + f.messages());
            check(Native950HerbloreFlashFactory.buy(f.player, Native950HerbloreFlashFactory.Offer.BOTANIST_MASK) != null, "A second botanist's mask is refused");
            check(Native950HerbloreFlashFactory.buy(f.player, Native950HerbloreFlashFactory.Offer.ADD_ON) != null && f.amount(34919) == 0, "Not enough points for the add-on");
            Native950Dnd.put(f.player, "flash.points", 1010);
            double th = f.xp(Skills.THIEVING);
            check(Native950HerbloreFlashFactory.buy(f.player, Native950HerbloreFlashFactory.Offer.THIEVING_SMALL) == null && f.xp(Skills.THIEVING) - th == 1750, "1,750 Thieving XP for 10 points");
            check(Native950HerbloreFlashFactory.buy(f.player, Native950HerbloreFlashFactory.Offer.ADD_ON) == null && f.amount(34919) == 1, "Botanist's mask add-on for 1,000 points");
            f.useItemOnItem(34919, 25190); tick(f, 2);
            check(f.amount(Native950HerbloreBoosts.MODIFIED_MASK) == 1 && f.amount(34919) == 0 && f.amount(25190) == 0, "Add-on + botanist's mask -> modified botanist's mask");
        } finally { Native950HerbloreFlashFactory.rolls = live; }
    }
}
