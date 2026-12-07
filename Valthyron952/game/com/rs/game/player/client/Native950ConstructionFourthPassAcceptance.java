package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Fourth-pass Construction acceptance: every family and mechanic the fourth pass added, driven through
 * the real classes against the read-only 950 cache. No listener, no authentication, no account file.
 *
 * <p>Covered: the 11 plank rows at the Rimmington sawmill (level gate, exact cache XP, 2-tick loop),
 * refined planks / timber frames / stone wall segments at the Fort Forinthry benches, the level-gated
 * build-speed milestones, workbench level caps, nail bending and nail exhaustion, the crystal-saw and
 * sculpting-chisel hidden boost, furniture-plan gating and its save round trip, protean plank
 * conversion, the sawmill-operator and Barlak NPC routes, and cancellation safety.
 */
public final class Native950ConstructionFourthPassAcceptance {
    private static int assertions, ticks;

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            Native950Construction.verifyCacheBindings();
            try (Fixture f = new Fixture()) {
                double rate = rate(f);
                planks(f, rate);
                fortBenches(f, rate);
                speedMilestones(f);
                workbenchCaps(f);
                nails(f, rate);
                boosts(f);
                plans(f);
                planterPlans(f);
                gardenPotPlans(f);
                protean(f, rate);
                plankSellers(f);
                barlak(f, rate);
                materialMenu(f);
                cancellation(f);
            }
            return null;
        }).get(240, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS Construction fourth pass: " + Native950ConstructionTables.rows().size()
                + " table rows (" + Native950Construction.recipes().size() + " furniture), "
                + ticks + " engine ticks, " + assertions + " checks. No account save or network listener.");
    }

    // ---------------------------------------------------------------- experience rate calibration

    /**
     * The account experience multiplier is applied inside {@link Skills}, so every exact-XP assertion
     * below is stated as base XP times the rate this account actually uses. It is measured once from
     * a row whose base XP the cache itself states (Plank 960, param 2697 = 30, i.e. 3.0 XP).
     */
    private static double rate(Fixture f) {
        Native950ConstructionTables.Row plank = row(960);
        WorldObject sawmill = f.station(Native950Sawmill.RIMMINGTON_SAWMILL);
        f.clear(); f.beside(sawmill); f.level(Skills.CONSTRUCTION, 120); f.give(1511, 1);
        double before = f.xp();
        require(Native950Sawmill.start(f.p, sawmill, plank.recipe, 1), "Plank making would not start");
        f.run(6);
        require(f.amount(960) == 1, "Sawmill produced no plank");
        double rate = (f.xp() - before) / plank.xp;
        require(rate > 0, "Plank making awarded no Construction experience");
        return rate;
    }

    // ---------------------------------------------------------------- plank making (B-3)

    private static void planks(Fixture f, double rate) {
        WorldObject sawmill = f.station(Native950Sawmill.RIMMINGTON_SAWMILL);
        require(Native950Sawmill.isStation(sawmill), "Rimmington sawmill is not a station");
        require(Native950Sawmill.handles(sawmill, 1), "Cut plank option not routed");
        require(!Native950Construction.isStation(sawmill), "A sawmill must not offer furniture");
        int rows = 0;
        for (Native950ConstructionTables.Row r : Native950ConstructionTables.rows()) {
            if (r.family != Native950ConstructionTables.Family.PLANK) continue;
            rows++;
            int log = r.recipe.consumed()[0].getId();
            // Under the level: no plank, no experience, and the log is untouched.
            f.clear(); f.beside(sawmill); f.level(Skills.CONSTRUCTION, Math.max(1, r.level - 1)); f.give(log, 1);
            double before = f.xp();
            if (r.level > 1) {
                Native950Sawmill.start(f.p, sawmill, r.recipe, 1);
                f.run(6);
                require(f.amount(r.itemId) == 0 && f.amount(log) == 1 && f.xp() == before,
                        "Under-level plank making produced " + r.name);
            }
            // At the level: exactly one plank per log, the cache's own experience, 2 ticks each.
            f.clear(); f.beside(sawmill); f.level(Skills.CONSTRUCTION, r.level); f.give(log, 3);
            before = f.xp();
            require(Native950Sawmill.start(f.p, sawmill, r.recipe, 3), "Plank start " + r.name);
            int[] completions = f.completions(r.itemId, 3, 30);
            require(f.amount(r.itemId) == 3 && f.amount(log) == 0, "Plank output " + r.name);
            require(exact(f.xp() - before, 3 * r.xp * rate), "Plank XP " + r.name + " expected " + (3 * r.xp));
            require(r.ticks == 2, "Cache tick count for " + r.name + " is " + r.ticks);
            require(period(completions, r.ticks), "Plank loop is not " + r.ticks + " ticks for " + r.name
                    + " " + Arrays.toString(completions));
        }
        require(rows == 11, "Expected the 11 cache plank rows, found " + rows);
        // Cutting without logs must refuse rather than idle.
        f.clear(); f.beside(sawmill);
        require(Native950Sawmill.choices(f.p, sawmill).isEmpty(), "Empty backpack still offered plank recipes");
    }

    // ---------------------------------------------------------------- refined planks, frames, masonry (B-4)

    private static void fortBenches(Fixture f, double rate) {
        WorldObject mill = f.station(Native950Sawmill.FORT_SAWMILL);
        WorldObject bench = f.station(Native950Sawmill.WOODWORKING_BENCH);
        WorldObject cutter = f.station(Native950Sawmill.STONECUTTER);
        require(Native950Sawmill.handles(mill, 1) && Native950Sawmill.handles(bench, 1)
                && Native950Sawmill.handles(cutter, 1), "Fort Forinthry bench options not routed");
        check(f, mill, Native950ConstructionTables.Family.REFINED, rate, 4);
        check(f, bench, Native950ConstructionTables.Family.FRAME, rate, 12);
        check(f, cutter, Native950ConstructionTables.Family.MASONRY, rate, 4);  // wiki ticks, no cache 5446
        // Each bench only processes its own family.
        for (Native950ConstructionTables.Row r : Native950Sawmill.rows(bench))
            require(r.family == Native950ConstructionTables.Family.FRAME, "Woodworking bench offered " + r.name);
        f.clear(); f.beside(bench); f.level(Skills.CONSTRUCTION, 120); f.give(1511, 5);
        require(!Native950Sawmill.start(f.p, bench, row(960).recipe, 1), "Woodworking bench cut a plank");
    }

    private static void check(Fixture f, WorldObject station, Native950ConstructionTables.Family family,
                              double rate, int expectedTicks) {
        int rows = 0;
        for (Native950ConstructionTables.Row r : Native950ConstructionTables.rows()) {
            if (r.family != family) continue;
            rows++;
            require(r.ticks == expectedTicks, family + " tick count for " + r.name + " is " + r.ticks);
            f.clear(); f.beside(station); f.level(Skills.CONSTRUCTION, r.level);
            for (Item i : r.recipe.consumed()) f.give(i.getId(), i.getAmount());
            double before = f.xp();
            require(Native950Sawmill.start(f.p, station, r.recipe, 1), family + " start " + r.name);
            f.run(expectedTicks + 4);
            require(f.amount(r.itemId) >= 1, family + " output " + r.name);
            for (Item i : r.recipe.consumed()) require(f.amount(i.getId()) == 0, family + " input kept " + r.name);
            require(exact(f.xp() - before, r.xp * rate), family + " XP " + r.name + " expected " + r.xp);
        }
        require(rows > 0, "No rows in family " + family);
    }

    // ---------------------------------------------------------------- build speed milestones (B-7)

    private static void speedMilestones(Fixture f) {
        Native950ConstructionTables.Row chair = row(61929);   // Crude wooden chair: Plank x2, 10 ticks
        require(chair.ticks == 10 && chair.plank == 960, "Crude wooden chair is not a 10-tick plank build");
        require(Native950ConstructionTables.delay(chair, 1) == 10, "Level 1 build is not 10 ticks");
        require(Native950ConstructionTables.delay(chair, 19) == 10, "Level 19 build is already faster");
        require(Native950ConstructionTables.delay(chair, 20) == 8, "Level 20 plank build is not 20% faster");
        require(Native950ConstructionTables.delay(chair, 59) == 8, "Level 59 build is already 50% faster");
        require(Native950ConstructionTables.delay(chair, 60) == 5, "Level 60 plank build is not 50% faster");
        Native950ConstructionTables.Row oak = row(61977);     // Oak larder: Oak plank x8
        require(oak.plank == 8778, "Oak larder is not an oak-plank build");
        require(Native950ConstructionTables.delay(oak, 49) == oak.ticks, "Oak milestone fired below level 50");
        require(Native950ConstructionTables.delay(oak, 50) == (int) Math.round(oak.ticks * 0.8), "Oak 20% milestone");
        require(Native950ConstructionTables.delay(oak, 70) == Math.max(1, oak.ticks / 2), "Oak 50% milestone");
        // End to end: the observed loop length must be the milestone value, not the cache base.
        WorldObject bench = f.station(Native950Construction.FURNITURE_WORKBENCH[0]);
        for (int[] scenario : new int[][] { { 1, 10 }, { 20, 8 }, { 60, 5 } }) {
            f.clear(); f.beside(bench); f.level(Skills.CONSTRUCTION, scenario[0]);
            f.give(960, 6); f.give(4824, 60); f.give(2347, 1); f.give(8794, 1);
            require(Native950Construction.start(f.p, bench, chair.recipe, 3), "Chair start at level " + scenario[0]);
            int[] completions = f.completions(chair.itemId, 3, 80);
            require(period(completions, scenario[1]),
                    "Build loop at level " + scenario[0] + " was " + Arrays.toString(completions)
                            + ", expected " + scenario[1] + " ticks");
        }
    }

    // ---------------------------------------------------------------- workbench level caps (B-8)

    private static void workbenchCaps(Fixture f) {
        int[][] stations = { { 138127, 20 }, { 138128, 60 }, { 138129, 120 },
                { Native950Construction.FURNITURE_WORKBENCH[0], 120 } };
        for (int[] station : stations) {
            WorldObject o = f.station(station[0]);
            require(Native950Construction.isStation(o), "Station " + station[0] + " not recognised");
            require(Native950Construction.handles(o, 1), "Station " + station[0] + " option not routed");
            require(Native950Construction.workbenchLimit(o) == station[1],
                    "Station " + station[0] + " cap is " + Native950Construction.workbenchLimit(o));
        }
        WorldObject wooden = f.station(138127);
        Native950ConstructionTables.Row larder = row(61977);  // level 33, above the wooden bench cap of 20
        f.clear(); f.beside(wooden); f.level(Skills.CONSTRUCTION, 120);
        for (Item i : larder.recipe.consumed()) f.give(i.getId(), i.getAmount());
        f.give(2347, 1); f.give(8794, 1);
        double before = f.xp();
        require(!Native950Construction.start(f.p, wooden, larder.recipe, 1), "Wooden workbench ignored its level 20 cap");
        f.run(4);
        require(f.amount(larder.itemId) == 0 && f.xp() == before, "Capped workbench still built and paid out");
        WorldObject reinforced = f.station(138129);
        f.clear(); f.beside(reinforced); f.level(Skills.CONSTRUCTION, 120);
        for (Item i : larder.recipe.consumed()) f.give(i.getId(), i.getAmount());
        f.give(2347, 1); f.give(8794, 1);
        require(Native950Construction.start(f.p, reinforced, larder.recipe, 1), "Reinforced workbench refused level 33");
        f.run(12);
        require(f.amount(larder.itemId) == 1, "Reinforced workbench produced nothing");
        // The pre-rework workbenches keep their historical caps so the third-pass routes still work.
        require(Native950Construction.workbenchLimit(f.station(13704)) == 20, "Legacy workbench 13704 cap changed");
        require(Native950Construction.workbenchLimit(f.station(13708)) == 99, "Legacy workbench 13708 cap changed");
    }

    // ---------------------------------------------------------------- nails (B-6)

    private static void nails(Fixture f, double rate) {
        // The stat_random curve itself: bronze always bends, rune stops bending almost immediately.
        require(Native950ConstructionTables.nailSuccess(1, 4819) == 64, "Bronze nail success at level 1");
        require(Native950ConstructionTables.nailSuccess(99, 4819) == 200, "Bronze nail success at level 99");
        require(Native950ConstructionTables.nailSuccess(1, 1539) == 128, "Steel nail success at level 1");
        require(Native950ConstructionTables.nailSuccess(99, 4824) == 700, "Rune nail success at level 99");
        require(Native950ConstructionTables.nailSuccess(120, 4824) == Native950ConstructionTables.nailSuccess(99, 4824),
                "Nail success must clamp at level 99");
        require(Native950ConstructionTables.nailSuccess(1, 960) == 0, "A plank is not a nail");
        Native950ConstructionTables.Row chair = row(61929);
        require(chair.usesNails() && chair.nailAmount == 2 && chair.nailStruct == 33785, "Chair nail requirement");
        // Lowest grade first: holding every grade, the bronze stack is the one that is drawn.
        WorldObject bench = f.station(Native950Construction.FURNITURE_WORKBENCH[0]);
        f.clear(); f.beside(bench); f.level(Skills.CONSTRUCTION, 1);
        f.give(960, 2); f.give(2347, 1); f.give(8794, 1);
        for (int grade : new int[] { 4819, 1539, 4824 }) f.give(grade, 40);
        double before = f.xp();
        require(Native950Construction.start(f.p, bench, chair.recipe, 1), "Nail build start");
        f.run(14);
        require(f.amount(chair.itemId) == 1, "Nail build produced nothing");
        require(f.amount(4819) < 40, "Retail draws the lowest nail grade first");
        require(f.amount(1539) == 40 && f.amount(4824) == 40, "A higher nail grade was consumed first");
        require(exact(f.xp() - before, chair.xp * rate), "Nail build XP");
        // Bending really happens at level 1 with bronze nails: over many builds more than the
        // nominal two nails per chair are destroyed.
        f.clear(); f.beside(bench); f.level(Skills.CONSTRUCTION, 1);
        f.give(960, 20); f.give(4819, 500); f.give(2347, 1); f.give(8794, 1);
        require(Native950Construction.start(f.p, bench, chair.recipe, 10), "Bulk nail build start");
        f.run(160);
        require(f.amount(chair.itemId) == 10, "Bulk nail build produced " + f.amount(chair.itemId) + " of 10");
        require(f.amount(4819) < 480, "No bronze nail ever bent over ten level-1 builds");
        // Running out of nails stops the action without experience and without a product.
        f.clear(); f.beside(bench); f.level(Skills.CONSTRUCTION, 120);
        f.give(960, 2); f.give(4819, 1); f.give(2347, 1); f.give(8794, 1);
        before = f.xp();
        Native950Construction.start(f.p, bench, chair.recipe, 1);
        f.run(14);
        require(f.amount(chair.itemId) == 0 && f.xp() == before, "One nail short still built the chair");
        require(f.amount(960) == 2 && f.amount(4819) == 1, "A refused nail build consumed materials");
        // Non-plank furniture needs no nails at all (Nails#Construction use).
        Native950ConstructionTables.Row larder = row(61977);
        require(!larder.usesNails(), "Oak larder must not need nails");
    }

    // ---------------------------------------------------------------- crystal saw / chisel boost (B-10)

    private static void boosts(Fixture f) {
        WorldObject bench = f.station(Native950Construction.FURNITURE_WORKBENCH[0]);
        Native950ConstructionTables.Row larder = row(61977);  // level 33
        f.clear(); f.beside(bench); f.level(Skills.CONSTRUCTION, larder.level - 3);
        for (Item i : larder.recipe.consumed()) f.give(i.getId(), i.getAmount());
        f.give(2347, 1); f.give(8794, 1);
        require(Native950ConstructionTables.hiddenBoost(f.p) == 0, "An unboosted builder reported a boost");
        double before = f.xp();
        require(!Native950Construction.start(f.p, bench, larder.recipe, 1), "Built three levels early with no saw");
        f.run(4);
        require(f.amount(larder.itemId) == 0 && f.xp() == before, "Under-level build paid out");
        f.give(Native950ConstructionTables.CRYSTAL_SAW, 1);
        require(Native950ConstructionTables.hiddenBoost(f.p) == 3, "Crystal saw boost is not +3");
        require(Native950Construction.effectiveLevel(f.p) == larder.level, "Boosted level did not reach the recipe");
        require(Native950Construction.start(f.p, bench, larder.recipe, 1), "Crystal saw did not unlock the build");
        f.run(12);
        require(f.amount(larder.itemId) == 1, "Boosted build produced nothing");
        double boosted = f.xp() - before;
        require(boosted > 0, "The boosted build awarded no experience");
        f.clear(); f.beside(bench); f.level(Skills.CONSTRUCTION, larder.level);
        for (Item i : larder.recipe.consumed()) f.give(i.getId(), i.getAmount());
        f.give(2347, 1); f.give(8794, 1);
        double plain = f.xp();
        require(Native950Construction.start(f.p, bench, larder.recipe, 1), "Unboosted build at the real level");
        f.run(12);
        require(exact(f.xp() - plain, boosted), "The crystal saw changed the experience awarded");
        // A sculpting chisel adds one more level on top, and the Prifddinas saw replaces the +3 with +5.
        f.clear(); f.beside(bench); f.level(Skills.CONSTRUCTION, 1);
        f.give(Native950ConstructionTables.CRYSTAL_SAW, 1);
        f.give(Native950ConstructionTables.SCULPTING_CHISEL[0], 1);
        require(Native950ConstructionTables.hiddenBoost(f.p) == 4, "Saw plus chisel is not +4");
        f.clear(); f.beside(bench);
        f.give(Native950ConstructionTables.CRYSTAL_SAW_PRIFDDINAS[0], 1);
        require(Native950ConstructionTables.hiddenBoost(f.p) == 0, "The Prifddinas saw counts only when equipped");
    }

    // ---------------------------------------------------------------- furniture plans (B-13)

    private static void plans(Fixture f) {
        Native950ConstructionTables.Row gated = null;
        for (Native950ConstructionTables.Row r : Native950ConstructionTables.rows())
            if (r.family == Native950ConstructionTables.Family.FURNITURE
                    && !Native950ConstructionTables.plans(r.itemId).isEmpty()) { gated = r; break; }
        require(gated != null, "No plan-gated furniture in the table");
        int plan = Native950ConstructionTables.plans(gated.itemId).iterator().next();
        WorldObject bench = f.station(Native950Construction.FURNITURE_WORKBENCH[0]);
        f.clear(); f.beside(bench); f.level(Skills.CONSTRUCTION, 120);
        Native950ConstructionPlans.restore(f.p, new int[0]);
        for (Item i : gated.recipe.consumed()) f.give(i.getId(), Native950ConstructionTables.isNail(i.getId()) ? 60 : i.getAmount());
        f.give(2347, 1); f.give(8794, 1);
        require(!Native950Construction.unlocked(f.p, gated.itemId), "An unlearned plan was already unlocked");
        require(!Native950Construction.start(f.p, bench, gated.recipe, 1), "Unlearned plan still built " + gated.name);
        for (Native950ProductionMenu.Choice choice : Native950Construction.choices(f.p, bench))
            require(!choice.label.startsWith(gated.name), "A locked plan appeared in the build menu");
        require(Native950Construction.handlesItem(plan, Native950Construction.PLAN_OPTION), "Learn option not routed");
        f.give(plan, 1);
        int slot = -1;
        for (int i = 0; i < 28; i++) {
            Item held = f.p.getInventory().items.get(i);
            if (held != null && held.getId() == plan) slot = i;
        }
        require(slot >= 0, "Plan item was not added");
        Native950Construction.learn(f.p, slot, plan);
        require(Native950ConstructionPlans.learned(f.p, plan), "Learning the plan did not record it");
        require(f.amount(plan) == 0, "Learning the plan did not consume it");
        require(Native950Construction.unlocked(f.p, gated.itemId), "Learned plan did not unlock its furniture");
        require(Native950Construction.start(f.p, bench, gated.recipe, 1), "Learned plan still refused " + gated.name);
        f.run(16);
        require(f.amount(gated.itemId) == 1, "Learned plan produced nothing");
        // Learning twice is refused, and the learned set survives the version-5 save block.
        f.give(plan, 1);
        for (int i = 0; i < 28; i++) {
            Item held = f.p.getInventory().items.get(i);
            if (held != null && held.getId() == plan) slot = i;
        }
        Native950Construction.learn(f.p, slot, plan);
        require(f.amount(plan) == 1, "A duplicate plan was consumed");
        saveRoundTrip(f, plan);
    }

    /** Each Farmers Market plan unlocks its own wooden variant or the stone family. */
    private static void planterPlans(Fixture f) {
        int[] products={62945,62947,62949,62951,62953,62955,62957,62959,62961,62963,62965,62967};
        for(int plan=63131;plan<=63134;plan++) {
            Native950ConstructionPlans.restore(f.p,new int[0]);
            for(int product:products) require(!Native950Construction.unlocked(f.p,product),"Unlearned planter "+product);
            require(Native950ConstructionPlans.learn(f.p,plan),"Plan could not be learned "+plan);
            for(int i=0;i<products.length;i++) {
                int required=i<3?63131+i:63134;
                require(Native950ConstructionTables.plans(products[i]).equals(java.util.Collections.singleton(required)),"Exact planter map "+products[i]);
                require(Native950Construction.unlocked(f.p,products[i])==(plan==required),"Plan unlocked wrong variant "+plan+":"+products[i]);
            }
            saveRoundTrip(f,plan);
        }
        Native950ConstructionPlans.restore(f.p,new int[0]);
    }

    private static void gardenPotPlans(Fixture f) {
        int[] products={62897,62899,62901,62903};
        for(int chosen=0;chosen<4;chosen++) {
            Native950ConstructionPlans.restore(f.p,new int[0]);
            for(int i=0;i<4;i++)require(!Native950Construction.unlocked(f.p,products[i]),"Garden pot requires its plan "+products[i]);
            int plan=63180+chosen;require(Native950ConstructionPlans.learn(f.p,plan),"Garden pot plan registered "+plan);
            for(int i=0;i<4;i++) {
                require(Native950ConstructionTables.plans(products[i]).equals(java.util.Collections.singleton(63180+i)),"Exact Garden pot map "+products[i]);
                require(Native950Construction.unlocked(f.p,products[i])==(chosen==i),"Distinct Garden pot unlock "+products[i]);
            }
            saveRoundTrip(f,plan);
        }
        Native950ConstructionPlans.restore(f.p,new int[0]);
    }

    private static void saveRoundTrip(Fixture f, int plan) {
        try {
            Native950SkillProgress captured = Native950SkillProgress.capture(f.p);
            require(Arrays.binarySearch(captured.constructionPlans(), plan) >= 0, "Plan missing from the save block");
            byte[] bytes = captured.encode();
            Native950SkillProgress decoded = Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes)));
            require(decoded.equals(captured), "Version 5 skill progress did not round trip");
            require(Arrays.equals(decoded.constructionPlans(), captured.constructionPlans()), "Learned plans lost in the save");
            Native950ConstructionPlans.restore(f.p, new int[0]);
            require(!Native950ConstructionPlans.learned(f.p, plan), "Clearing the learned plans failed");
            decoded.restore(f.p);
            require(Native950ConstructionPlans.learned(f.p, plan), "Restore did not bring the plan back");
            // An out-of-order or oversized list is rejected, never silently sorted.
            for (int[] bad : new int[][] { { 5, 5 }, { 9, 4 }, new int[Native950ConstructionPlans.MAX_PLANS + 1] }) {
                try {
                    Native950ConstructionPlans.validateSnapshot(bad);
                    require(false, "Invalid learned-plan snapshot accepted");
                } catch (IllegalArgumentException expected) {
                    assertions++;
                }
            }
        } catch (java.io.IOException e) {
            throw new AssertionError("Skill progress round trip failed", e);
        }
    }

    // ---------------------------------------------------------------- protean planks (B-9)

    private static void protean(Fixture f, double rate) {
        Native950ConstructionTables.Row lowest = null;
        for (Native950ConstructionTables.Row r : Native950ConstructionTables.rows())
            if (r.family == Native950ConstructionTables.Family.PROTEAN
                    && (lowest == null || r.level < lowest.level)) lowest = r;
        require(lowest != null && lowest.level == 1, "No level 1 protean furniture row");
        require(lowest.ticks == 8, "Protean plank is not the wiki's 8 ticks, it is " + lowest.ticks);
        require(lowest.recipe.produced().length == 0, "A protean plank produced an item as well as experience");
        int plank = lowest.recipe.consumed()[0].getId();
        require(Native950Construction.handlesItem(plank, Native950Construction.PROTEAN_OPTION), "Convert option not routed");
        require(!Native950Construction.handlesItem(960, Native950Construction.PROTEAN_OPTION), "An ordinary plank offered Convert");
        f.clear(); f.level(Skills.CONSTRUCTION, 1); f.give(plank, 5);
        Native950HousingState.get(f.p).withOwned(true).withTutorial(11).commit(f.p);
        f.beside(f.station(Native950Construction.FURNITURE_WORKBENCH[0]));
        List<Native950ProductionMenu.Choice> choices = Native950Construction.proteanChoices(f.p, plank);
        require(!choices.isEmpty(), "No protean choices at level 1");
        double before = f.xp();
        choices.get(0).start(1);
        f.run(12);
        require(exact(f.xp() - before, lowest.xp * rate), "Protean XP " + lowest.name + " expected " + lowest.xp);
        require(f.amount(lowest.itemId) == 0, "Protean conversion produced an item");
        require(f.amount(plank) == 4, "Protean conversion consumed the wrong number of planks");
        // Above the player's level the higher bands are not offered at all.
        for (Native950ProductionMenu.Choice choice : choices)
            require(choice.recipe() != null && choice.recipe().level <= 1, "A protean band above the level was offered");
    }

    // ---------------------------------------------------------------- sawmill operators (B-5)

    private static void plankSellers(Fixture f) {
        NPC operator = f.npc(4250);
        require(Native950PlankSeller.handles(operator, 1), "Buy plank option not routed");
        require(!Native950PlankSeller.handles(operator, 3), "Talk to was mistaken for Buy plank");
        int[] conversion = Native950PlankSeller.conversion(1511);
        require(conversion != null && conversion[1] == 960 && conversion[2] == 100, "Logs cost 100 coins per plank");
        // The whole backpack at once, for the fee, with no Construction level and no experience.
        f.clear(); f.level(Skills.CONSTRUCTION, 1); f.give(1511, 26); f.give(995, 5000);
        double before = f.xp();
        require(Native950PlankSeller.convert(f.p, conversion), "Operator refused a full backpack of logs");
        require(f.amount(960) == 26 && f.amount(1511) == 0, "Operator converted " + f.amount(960) + " of 26 logs");
        require(f.amount(995) == 5000 - 2600, "Operator charged " + (5000 - f.amount(995)) + " coins, expected 2600");
        require(f.xp() == before, "Operator plank buying awarded Construction experience");
        // Too few coins converts only what is affordable and keeps the rest of the logs.
        f.clear(); f.give(1511, 10); f.give(995, 350);
        require(Native950PlankSeller.convert(f.p, conversion), "Operator refused a partial conversion");
        require(f.amount(960) == 3 && f.amount(1511) == 7 && f.amount(995) == 50, "Partial conversion accounting");
        // No coins and no logs both refuse without changing anything.
        f.clear(); f.give(1511, 5);
        require(!Native950PlankSeller.convert(f.p, conversion), "Operator converted logs for free");
        require(f.amount(1511) == 5 && f.amount(960) == 0, "A refused conversion still moved items");
        f.clear(); f.give(995, 1000);
        require(!Native950PlankSeller.convert(f.p, conversion), "Operator converted nothing into planks");
        require(f.amount(995) == 1000, "A refused conversion still charged coins");
        // Every cache plank has a fee row, and each one is the wiki's.
        int[][] fees = { { 1511, 100 }, { 1521, 250 }, { 1519, 250 }, { 6333, 500 }, { 1517, 500 },
                { 40285, 500 }, { 6332, 1500 }, { 1515, 2000 }, { 1513, 3500 }, { 29556, 5000 }, { 58250, 6000 } };
        for (int[] fee : fees) {
            int[] row = Native950PlankSeller.conversion(fee[0]);
            require(row != null && row[2] == fee[1], "Fee for log " + fee[0] + " is not " + fee[1]);
        }
        f.remove(operator);
    }

    // ---------------------------------------------------------------- Barlak (B-11)

    private static void barlak(Fixture f, double rate) {
        NPC barlak = f.npc(Native950PlankSeller.BARLAK);
        require(Native950PlankSeller.handles(barlak, 1), "Barlak Talk to not routed");
        int[] longBone = Native950PlankSeller.bone(10976);
        int[] curved = Native950PlankSeller.bone(10977);
        require(longBone != null && longBone[1] == 1000 && longBone[2] == 1550, "Long bone price/XP");
        require(curved != null && curved[1] == 2000 && curved[2] == 2250, "Curved bone price/XP");
        // Below level 30 Barlak buys nothing.
        f.clear(); f.level(Skills.CONSTRUCTION, 29); f.give(10976, 1);
        double before = f.xp();
        require(!Native950PlankSeller.sell(f.p, longBone), "Barlak bought a bone below level 30");
        require(f.amount(10976) == 1 && f.xp() == before, "A refused sale still took the bone");
        require(Native950PlankSeller.choices(f.p, barlak).isEmpty(), "Barlak offered bones below level 30");
        f.level(Skills.CONSTRUCTION, 30);
        before = f.xp();
        require(Native950PlankSeller.sell(f.p, longBone), "Barlak refused a long bone at level 30");
        require(f.amount(10976) == 0 && f.amount(995) == 1000, "Barlak paid " + f.amount(995) + " for a long bone");
        require(exact(f.xp() - before, 1550 * rate), "Long bone Construction XP");
        f.clear(); f.level(Skills.CONSTRUCTION, 30); f.give(10977, 1);
        before = f.xp();
        require(Native950PlankSeller.sell(f.p, curved), "Barlak refused a curved bone");
        require(f.amount(995) == 2000, "Barlak paid " + f.amount(995) + " for a curved bone");
        require(exact(f.xp() - before, 2250 * rate), "Curved bone Construction XP");
        f.remove(barlak);
    }

    // ---------------------------------------------------------------- the two-level material menu (D-6)

    private static void materialMenu(Fixture f) {
        WorldObject bench = f.station(Native950Construction.FURNITURE_WORKBENCH[0]);
        // One material in the backpack: the recipes are offered directly, with no group step.
        f.clear(); f.beside(bench); f.level(Skills.CONSTRUCTION, 120);
        f.give(960, 8); f.give(4824, 60); f.give(2347, 1); f.give(8794, 1);
        List<Native950ProductionMenu.Choice> single = Native950Construction.choices(f.p, bench);
        require(!single.isEmpty(), "One plank type offered no recipes at all");
        for (Native950ProductionMenu.Choice choice : single)
            require(choice.recipe() != null, "A single material group was not opened directly: " + choice.label);
        // Two materials: a group step first, one entry per material, each naming its row count.
        f.give(8778, 8);
        List<Native950ProductionMenu.Choice> groups = Native950Construction.choices(f.p, bench);
        require(groups.size() >= 2, "Two plank types did not produce a material group menu");
        for (Native950ProductionMenu.Choice choice : groups) {
            require(choice.recipe() == null, "A group entry carried a recipe: " + choice.label);
            require(choice.label.endsWith(")"), "A group entry does not state its row count: " + choice.label);
        }
        // An empty backpack offers nothing rather than an unbuildable list.
        f.clear(); f.beside(bench);
        require(Native950Construction.choices(f.p, bench).isEmpty(), "An empty backpack still offered furniture");
        // Out of reach, the menu is empty whatever the backpack holds.
        f.give(960, 8); f.give(4824, 60); f.give(2347, 1); f.give(8794, 1);
        f.p.setLocation(new WorldTile(bench.getX() + 12, bench.getY() + 12, 0));
        World.updateEntityRegion(f.p);
        require(Native950Construction.choices(f.p, bench).isEmpty(), "A distant station still opened its menu");
        f.beside(bench);
    }

    // ---------------------------------------------------------------- cancellation safety

    private static void cancellation(Fixture f) {
        WorldObject bench = f.station(Native950Construction.FURNITURE_WORKBENCH[0]);
        Native950ConstructionTables.Row chair = row(61929);
        f.clear(); f.beside(bench); f.level(Skills.CONSTRUCTION, 1);
        f.give(960, 2); f.give(4824, 60); f.give(2347, 1); f.give(8794, 1);
        double before = f.xp();
        require(Native950Construction.start(f.p, bench, chair.recipe, 1), "Cancellation setup");
        f.p.getActionManager().forceStop();
        f.run(14);
        require(f.amount(chair.itemId) == 0 && f.amount(960) == 2 && f.xp() == before,
                "A cancelled build still consumed planks or paid experience");
        // Walking out of reach must stop the loop with the remaining materials intact.
        require(Native950Construction.start(f.p, bench, chair.recipe, 1), "Distance setup");
        f.p.setLocation(new WorldTile(bench.getX() + 12, bench.getY() + 12, 0));
        World.updateEntityRegion(f.p);
        f.run(14);
        require(f.amount(chair.itemId) == 0 && f.amount(960) == 2 && f.xp() == before,
                "A remote build still produced furniture");
        require(!Native950Construction.inReach(f.p, bench), "A distant station was still in reach");
        f.beside(bench);
        // A stale station object is refused outright.
        WorldObject stale = new WorldObject(Native950Construction.FURNITURE_WORKBENCH[0], 10, 0,
                bench.getX() + 30, bench.getY() + 30, 0);
        require(!Native950Construction.inReach(f.p, stale), "An unspawned station was accepted");
        require(!Native950Construction.start(f.p, stale, chair.recipe, 1), "An unspawned station started a build");
    }

    // ---------------------------------------------------------------- helpers

    private static Native950ConstructionTables.Row row(int itemId) {
        Native950ConstructionTables.Row row = Native950ConstructionTables.row(itemId);
        require(row != null, "Construction table has no row " + itemId);
        return row;
    }

    /** Experience deltas are doubles; compare them at the precision the skill model stores. */
    private static boolean exact(double actual, double expected) {
        return Math.abs(actual - expected) < 0.0001;
    }

    /**
     * Observed loop length for a recipe whose intended cadence is {@code ticks} ticks.
     *
     * <p>MERGE ROUND 2. This used to assert {@code spacing == delay + 1} and record the extra tick
     * as a shared engine overhead "the same for Cooking, Smithing and Fletching". That claim was
     * false: those three already return T-1, and tools/Native950TickConventionProbe measured the
     * convention directly against the real Player.processEntity() loop (return 0 -> gap 1, ...,
     * 5 -> gap 6). Construction now goes through {@link Native950Skilling#cadence} like every other
     * skill, so the observed spacing is the intended cadence itself.</p>
     */
    private static boolean period(int[] completions, int ticks) {
        for (int i = 1; i < completions.length; i++)
            if (completions[i] - completions[i - 1] != Math.max(1, ticks)) return false;
        return true;
    }

    static final class Fixture implements AutoCloseable {
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(new int[] { 9, 5, 0, 3 }),
                new Native950Isaac(new int[] { 59, 55, 50, 53 }), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player p;
        private final List<WorldObject> objects = new ArrayList<WorldObject>();
        private final List<NPC> npcs = new ArrayList<NPC>();

        Fixture() {
            p = Player.createNative950("construction4", new WorldTile(3217, 3258, 0), channel);
            p.setActive(true);
            Native950World.installVarpSink(p);
            World.addNative950Player(p, 1);
            World.updateEntityRegion(p);
            p.loadMapRegions();
            p.setClientHasLoadedMapRegion();
            Native950Skilling.attach(p, new Native950Containers(p, new Native950ItemCatalog(Native950Construction.itemEntries())));
            p.resetMasks();
            drain();
        }

        WorldObject station(int id) {
            for (int y = 3255; y < 3290; y++)
                for (int x = 3205; x < 3250; x++) {
                    WorldObject o = new WorldObject(id, 10, 0, x, y, 0);
                    boolean clear = true;
                    for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++)
                        for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++)
                            if (!World.isFloorFree(0, x + dx, y + dy, 1)) clear = false;
                    if (!clear) continue;
                    World.spawnObject(o);
                    objects.add(o);
                    beside(o);
                    return o;
                }
            throw new AssertionError("No station site " + id);
        }

        NPC npc(int id) {
            for (int y = 3255; y < 3290; y++)
                for (int x = 3205; x < 3250; x++) {
                    if (!World.isFloorFree(0, x, y, 1)) continue;
                    NPC npc = NPC.createNative950(id, new WorldTile(x, y, 0), 1);
                    World.addNative950Npc(npc);
                    World.updateEntityRegion(npc);
                    npcs.add(npc);
                    return npc;
                }
            throw new AssertionError("No NPC site " + id);
        }

        void remove(NPC npc) { npc.finish(); npcs.remove(npc); }

        void beside(WorldObject o) {
            p.resetWalkSteps();
            for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++)
                for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++) {
                    if (!World.isFloorFree(0, o.getX() + dx, o.getY() + dy, 1)) continue;
                    p.setLocation(new WorldTile(o.getX() + dx, o.getY() + dy, 0));
                    World.updateEntityRegion(p);
                    p.resetMasks();
                    if (Native950Mining.current(o) && Native950Mining.inReach(p, o)) return;
                }
            throw new AssertionError("No reachable side " + o.getId());
        }

        void give(int id, int n) { require(Native950Skilling.giveItem(p, id, n), "Give " + id + "x" + n); }

        int amount(int id) { return p.getInventory().items.getNumberOf(id); }

        double xp() { return p.getSkills().getXp(Skills.CONSTRUCTION); }

        void level(int skill, int n) {
            p.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, n));
            p.getSkills().setLevelWithoutRefresh(skill, n);
        }

        void clear() {
            p.getActionManager().forceStop();
            p.resetWalkSteps();
            p.resetMasks();
            for (int i = 0; i < 28; i++) p.getInventory().items.set(i, null);
        }

        void run(int n) {
            for (int i = 0; i < n; i++) {
                ticks++;
                p.processEntity();
                p.processEntityUpdate();
                drain();
                p.resetMasks();
            }
        }

        /** The tick index of each of the first {@code expected} completions of {@code productId}. */
        int[] completions(int productId, int expected, int maxTicks) {
            int[] result = new int[expected];
            int found = 0, held = amount(productId);
            for (int tick = 1; tick <= maxTicks && found < expected; tick++) {
                run(1);
                int now = amount(productId);
                while (now > held && found < expected) { result[found++] = tick; held++; }
            }
            require(found == expected, "Only " + found + " of " + expected + " completions of item " + productId);
            return result;
        }

        void drain() {
            channel.flush();
            channel.runPendingTasks();
            Object message;
            while ((message = channel.readOutbound()) != null) ReferenceCountUtil.release(message);
            channel.checkException();
            require(transport.terminalFailure() == null, "Transport failed");
        }

        public void close() {
            p.getActionManager().forceStop();
            for (WorldObject o : objects) World.removeObject(o);
            for (NPC npc : npcs) npc.finish();
            Native950Skilling.detach(p);
            World.removeNative950Player(p);
            channel.finishAndReleaseAll();
        }
    }

    static void require(boolean ok, String why) {
        assertions++;
        if (!ok) throw new AssertionError(why);
    }

    private Native950ConstructionFourthPassAcceptance() { }
}
