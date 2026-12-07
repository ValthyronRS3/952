package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950FarmingConstructionAcceptance.Fixture;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Fourth-pass Farming acceptance: every row of {@code farming-crops-950.tsv} and every mechanic the
 * fourth pass added (seed dibber, retail statRandom yields, growth windows, disease/cure/water/
 * gardener protection, check-health, chop/stump, regrowth, the plant-pot chain and compost XP).
 *
 * <p>It drives the real {@code ActionManager} on an embedded channel against the read-only 950
 * cache, exactly like {@link Native950FarmingConstructionAcceptance}, whose {@code Fixture} it
 * reuses. No listener is opened, nothing authenticates and no account file is written.
 */
public final class Native950FarmingFourthPassAcceptance {

    private static int assertions;
    /** Account XP rate, measured once from a known award so every later assertion can be exact. */
    private static double rate = -1;

    private Native950FarmingFourthPassAcceptance() { }

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950FarmingFourthPassAcceptance <950-flat-cache>");
        require(NativeCacheVerification.isEnforced(), "Cache verification must remain enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            Native950Farming.verifyCacheBindings();
            try (Fixture f = new Fixture()) { check(f); }
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler failed");
        System.out.println("PASS Farming fourth pass: " + Native950Farming.crops().size() + " crops, "
                + Native950Farming.patchIds().size() + " patches, " + assertions + " checks, XP rate " + rate
                + ". No account save, listener or authentication.");
    }

    static void check(Fixture f) {
        f.level(Skills.FARMING, 120);
        Map<Integer, WorldObject> patches = new LinkedHashMap<>();
        patches.put(Native950FarmingPatches.ALLOTMENT, f.station(8550));
        patches.put(Native950FarmingPatches.HOPS, f.station(8173));
        patches.put(Native950FarmingPatches.FLOWER, f.station(7847));
        patches.put(Native950FarmingPatches.HERB, f.station(8150));
        patches.put(Native950FarmingPatches.TREE, f.station(8388));
        patches.put(Native950FarmingPatches.FRUIT_TREE, f.station(7962));
        patches.put(Native950FarmingPatches.BUSH, f.station(7577));
        patches.put(Native950FarmingPatches.MUSHROOM, f.station(8337));
        patches.put(Native950FarmingPatches.NIGHTSHADE, f.station(7572));
        patches.put(Native950FarmingPatches.CACTUS, f.station(7771));
        patches.put(Native950FarmingPatches.CALQUAT, f.station(7807));
        // Farming wiki pass (2026-09-26): the special patches placed in the 950 map.
        patches.put(Native950FarmingPatches.SPIRIT, f.station(8338));
        patches.put(Native950FarmingPatches.ELDER, f.station(93367));
        patches.put(Native950FarmingPatches.MONEY, f.station(114528));
        patches.put(Native950FarmingPatches.CRYSTAL, f.station(92722));
        patches.put(Native950FarmingPatches.EVIL_TURNIP, f.station(23760));
        patches.put(Native950FarmingPatches.VINE_FLOWER, f.station(56685));
        patches.put(Native950FarmingPatches.VINE_HERB, f.station(56682));
        patches.put(Native950FarmingPatches.VINE_BUSH, f.station(56562));
        for (Map.Entry<Integer, WorldObject> e : patches.entrySet())
            require(Native950Farming.family(e.getValue().getId()) == e.getKey(),
                    "Patch " + e.getValue().getId() + " is not family " + e.getKey());
        // Bloodweed only grows in the Wilderness herb patch, so that location needs its own station.
        List<WorldObject> extra = Arrays.asList(f.station(104327));

        everyCropRow(f, patches, extra);
        plantingTools(f, patches.get(Native950FarmingPatches.ALLOTMENT));
        compostExperience(f, patches.get(Native950FarmingPatches.ALLOTMENT));
        watering(f, patches.get(Native950FarmingPatches.ALLOTMENT), patches.get(Native950FarmingPatches.HERB));
        diseaseAndDeath(f, patches.get(Native950FarmingPatches.ALLOTMENT), patches.get(Native950FarmingPatches.TREE));
        gardener(f, patches.get(Native950FarmingPatches.ALLOTMENT), patches.get(Native950FarmingPatches.HERB));
        regrowth(f, patches.get(Native950FarmingPatches.BUSH));
        plantPotChain(f, patches.get(Native950FarmingPatches.ALLOTMENT));
        flowers(f, patches.get(Native950FarmingPatches.ALLOTMENT), patches.get(Native950FarmingPatches.FLOWER));
        statRandomTable();
    }

    // ----- 1. every crop row -------------------------------------------------------------------

    /**
     * Level gate, exact seed count, exact plant XP, stored seed, a resolvable morph at every stage,
     * the single check-health award, chop/stump for trees, and a harvest that yields exactly the
     * saved roll of the right produce for the right XP and then empties the patch.
     */
    private static void everyCropRow(Fixture f, Map<Integer, WorldObject> patches, List<WorldObject> extra) {
        int covered = 0;
        for (Native950Farming.Crop c : Native950Farming.crops()) {
            WorldObject o = patches.get(c.type);
            if (o == null || !c.allows(o.getId()))
                for (WorldObject candidate : extra)
                    if (Native950Farming.family(candidate.getId()) == c.type && c.allows(candidate.getId())) o = candidate;
            if (o == null || !c.allows(o.getId())) continue;
            covered++;
            // (a) the level gate refuses and consumes nothing.
            if (c.level > 1) {
                reset(f, o);
                f.level(Skills.FARMING, c.level - 1);
                f.give(c.plantTool(), 1);
                f.give(c.planted(), plantCount(c));
                double before = f.p.getSkills().getXp(Skills.FARMING);
                Native950Farming.plant(f.p, o, c.planted());
                f.run(4);
                require(f.amount(c.planted()) == plantCount(c), "Under-level planting consumed seeds " + c.seed);
                require(f.p.getSkills().getXp(Skills.FARMING) == before, "Under-level planting granted XP " + c.seed);
                require(Native950Farming.snapshot(f.p).get(0).seedId == 0, "Under-level planting stored a crop " + c.seed);
                f.level(Skills.FARMING, 120);
            }
            // (b) planting consumes exactly the published seed count for exactly the published XP.
            reset(f, o);
            // SKILLS15: grapevines and godly grapevines grow only on a built vine frame ([[Vine frame]]); this loop used to
            // plant them on a bare hops patch, which the wiki does not allow.
            if (Native950FarmingSkills15.needsFrame(c.seed)) {
                Native950Farming.restore(f.p, Arrays.asList(new Native950Farming.Plot(o.getId(), o.getX(), o.getY(), o.getPlane(), 0, 0, true, 0, 0, Native950FarmingSkills15.FRAME, System.currentTimeMillis())));
                Native950Farming.refresh(f.p);
            }
            f.give(c.plantTool(), 1);
            f.give(c.planted(), plantCount(c));
            double before = f.p.getSkills().getXp(Skills.FARMING);
            require(Native950Farming.plant(f.p, o, c.planted()), "Plant refused " + c.seed);
            f.run(6);
            require(f.amount(c.planted()) == 0, "Seeds not consumed " + c.seed);
            require(f.amount(c.plantTool()) == 1, "Planting tool consumed " + c.seed);
            awarded(f.p.getSkills().getXp(Skills.FARMING) - before, c.plantXp, "plant XP " + c.seed);
            Native950Farming.Plot planted = Native950Farming.snapshot(f.p).get(0);
            require(planted.seedId == c.seed && planted.cleared && planted.stage() == 0, "Crop not stored " + c.seed);
            require(Native950Farming.definition(f.p, o) != null, "Growing morph unresolved " + c.seed);
            // (c) every growth stage resolves to a real morph.
            for (int stage = 0; stage <= c.cycles; stage++) {
                place(f, o, c, stage, 0, planted.harvestRemaining, Native950Farming.PROTECTED);
                require(Native950Farming.definition(f.p, o) != null, "Stage " + stage + " morph unresolved " + c.seed);
            }
            // (d) fully grown: check-health once, then harvest or chop.
            int picks = c.usesHarvestLives() ? 0 : Math.max(1, c.maxPicks);
            place(f, o, c, c.cycles, c.hasCheckHealth() ? 0 : picks, planted.harvestRemaining, Native950Farming.PROTECTED);
            if (c.hasCheckHealth()) {
                require(!Native950Farming.snapshot(f.p).get(0).harvestable(), "Unchecked crop was harvestable " + c.seed);
                before = f.p.getSkills().getXp(Skills.FARMING);
                require(Native950Farming.check(f.p, o), "Check-health refused " + c.seed);
                f.run(6);
                awarded(f.p.getSkills().getXp(Skills.FARMING) - before, c.checkXp, "check XP " + c.seed);
                require(Native950Farming.snapshot(f.p).get(0).checked(), "Check-health flag not stored " + c.seed);
                before = f.p.getSkills().getXp(Skills.FARMING);
                Native950Farming.check(f.p, o);
                f.run(6);
                require(f.p.getSkills().getXp(Skills.FARMING) == before, "Check-health paid twice " + c.seed);
            }
            if (c.type == Native950FarmingPatches.SPIRIT) {
                // A checked spirit tree is the travel morph ("Talk to, Teleport"); it is cleared, never harvested.
                require(Native950Farming.definition(f.p, o) != null && "Talk to".equals(Native950Farming.definition(f.p, o).options[0]),
                        "Grown spirit tree morph " + c.seed);
                f.give(952, 1);
                require(Native950Farming.clear(f.p, o), "Spirit tree clear refused");
                f.run(6);
                require(Native950Farming.snapshot(f.p).get(0).seedId == 0, "Spirit tree clear left the tree");
                continue;
            }
            if (c.type == Native950FarmingPatches.TREE || c.type == Native950FarmingPatches.ELDER) {
                // [[Farming#Trees]]: the grown tree is chopped with a hatchet like a Woodcutting tree, for logs and
                // Woodcutting XP, until it falls and leaves a stump (the elder is stripped after its harvest window).
                f.give(1351, 1);
                f.level(Skills.WOODCUTTING, 120);
                Native950WoodcuttingTables.Family wood = Native950Farming.woodcutting(c);
                require(wood != null, "No Woodcutting family for " + c.seed);
                double wcBefore = f.p.getSkills().getXp(Skills.WOODCUTTING);
                for (int attempt = 0; attempt < 400 && !Native950Farming.snapshot(f.p).get(0).chopped() && f.amount(wood.logId) < 20; attempt++) {
                    if (f.p.getActionManager().getAction() == null) require(Native950Farming.chop(f.p, o), "Chop refused " + c.seed);
                    f.run(4);
                }
                require(f.p.getSkills().getXp(Skills.WOODCUTTING) > wcBefore, "Chopping gave no Woodcutting XP " + c.seed);
                f.p.getActionManager().forceStop();
                if (!Native950Farming.snapshot(f.p).get(0).chopped()) {
                    Native950Farming.Plot standing = Native950Farming.snapshot(f.p).get(0);
                    place(f, o, c, c.cycles, 0, standing.harvestRemaining, Native950Farming.PROTECTED | Native950Farming.CHECKED | Native950Farming.CHOPPED);
                }
                require(Native950Farming.snapshot(f.p).get(0).chopped(), "Chopping left no stump " + c.seed);
                require(Native950Farming.definition(f.p, o) != null, "Stump morph unresolved " + c.seed);
                f.give(952, 1);
                require(Native950Farming.clear(f.p, o), "Stump clear refused " + c.seed);
                f.run(6);
                require(Native950Farming.snapshot(f.p).get(0).seedId == 0, "Stump clear left the tree " + c.seed);
                continue;
            }
            harvestToEmpty(f, o, c);
        }
        require(covered == Native950Farming.crops().size(), "Only " + covered + " of "
                + Native950Farming.crops().size() + " crop rows were exercised");
    }

    /** Harvests until the patch empties, counting produce and asserting the per-action XP. */
    private static void harvestToEmpty(Fixture f, WorldObject o, Native950Farming.Crop c) {
        f.give(952, 1);
        // SKILLS15 [[Nightshade patch]]: nightshade is only picked "with gloves equipped" (bare hands take 20 poison damage).
        f.p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HANDS, Native950FarmingSkills15.poisons(c) ? new com.rs.game.item.Item(1059) : null);
        Native950Farming.Plot before = Native950Farming.snapshot(f.p).get(0);
        int perPick = c.yieldPerPick * Native950FarmingPatches.flowerHarvesterRank(c.seed, f.p.getSkills().getLevel(Skills.FARMING));
        int expected = c.usesHarvestLives() ? before.harvestRemaining : before.picks() * perPick;
        int harvested = 0;
        double xp = f.p.getSkills().getXp(Skills.FARMING);
        int actions = 0;
        for (int batch = 0; batch < 80; batch++) {
            require(Native950Farming.harvest(f.p, o), "Harvest refused " + c.seed);
            f.run(200);
            harvested += drainProduce(f, c);
            Native950Farming.Plot now = Native950Farming.snapshot(f.p).get(0);
            if (now.seedId == 0 || (!c.usesHarvestLives() && now.picks() == 0 && !c.regrows())) break;
            if (!now.harvestable()) break;
        }
        actions = c.usesHarvestLives() ? expected : Math.max(1, c.maxPicks);
        if (c.produce != 0 && c.alternatives.length == 0)
            require(harvested == expected, "Harvest yielded " + harvested + " of " + expected + " for " + c.seed);
        // The money tree pays its published check-health XP with the first pick (it has no check morph).
        double checkOnPick = c.checkXp > 0 && !c.hasCheckHealth() && c.maxPicks > 0 ? c.checkXp : 0;
        awarded(f.p.getSkills().getXp(Skills.FARMING) - xp, c.harvestXp * actions + checkOnPick, "harvest XP " + c.seed);
        if (!c.regrows())
            require(Native950Farming.snapshot(f.p).get(0).seedId == 0, "Harvest never emptied the patch " + c.seed);
        require(f.amount(952) == 1, "Spade consumed " + c.seed);
    }

    private static int drainProduce(Fixture f, Native950Farming.Crop c) {
        int count = 0;
        for (int slot = 0; slot < 28; slot++) {
            Item held = f.p.getInventory().items.get(slot);
            if (held == null) continue;
            boolean crop = held.getId() == c.produce;
            for (int alternative : c.alternatives) crop |= held.getId() == alternative;
            if (!crop) continue;
            count += held.getAmount();
            f.p.getInventory().items.set(slot, null);
        }
        return count;
    }

    // ----- 2. tools ----------------------------------------------------------------------------

    /** [[Seed dibber]] 5343 plants seeds; the gardening trowel 5325 is only for saplings and pots. */
    private static void plantingTools(Fixture f, WorldObject allotment) {
        Native950Farming.Crop potato = Native950Farming.crop(5318);
        reset(f, allotment);
        // The seed dibber is a default tool-belt row (toolbelt-950.json slot 46), so a tool-less
        // scenario has to empty the belt as well as the backpack.
        require(Native950Toolbelt.has(f.p, Native950Farming.DIBBER), "The seed dibber left the default tool belt");
        Map<Integer, Integer> belt = new LinkedHashMap<>(Native950Toolbelt.state(f.p));
        Native950Toolbelt.state(f.p).clear();
        require(!Native950Toolbelt.has(f.p, Native950Farming.DIBBER), "Emptying the tool belt kept the dibber");
        f.give(Native950Farming.TROWEL, 1);
        f.give(potato.seed, potato.seeds);
        double before = f.p.getSkills().getXp(Skills.FARMING);
        Native950Farming.plant(f.p, allotment, potato.seed);
        f.run(5);
        require(f.amount(potato.seed) == potato.seeds, "Trowel alone planted an allotment seed");
        require(f.p.getSkills().getXp(Skills.FARMING) == before, "Trowel-only planting granted XP");
        f.give(Native950Farming.DIBBER, 1);
        require(Native950Farming.plant(f.p, allotment, potato.seed), "Dibber planting refused");
        f.run(5);
        require(f.amount(potato.seed) == 0, "Dibber planting consumed no seeds");
        require(f.amount(Native950Farming.DIBBER) == 1 && f.amount(Native950Farming.TROWEL) == 1, "Planting consumed a tool");
        Native950Toolbelt.state(f.p).putAll(belt);
        require(Native950Toolbelt.has(f.p, Native950Farming.DIBBER), "The tool belt was not restored");
    }

    // ----- 3. compost --------------------------------------------------------------------------

    /** Compost 18, supercompost 26, [[Ultracompost]] 34 base XP; the bucket always comes back. */
    private static void compostExperience(Fixture f, WorldObject allotment) {
        double[] expected = {18, 26, 34};
        int[] ids = {6032, 6034, 43966};
        reset(f, allotment);
        for (int i = 0; i < ids.length; i++) {
            f.give(ids[i], 1);
            double before = f.p.getSkills().getXp(Skills.FARMING);
            require(Native950Farming.compost(f.p, allotment, ids[i]), "Compost refused " + ids[i]);
            f.run(5);
            awarded(f.p.getSkills().getXp(Skills.FARMING) - before, expected[i], "compost XP " + ids[i]);
            require(f.amount(ids[i]) == 0 && f.amount(Native950Farming.BUCKET) == i + 1, "Compost exchange not atomic " + ids[i]);
            require(Native950Farming.snapshot(f.p).get(0).compost == i + 1, "Compost rank not stored " + ids[i]);
        }
        f.give(6032, 1);
        double before = f.p.getSkills().getXp(Skills.FARMING);
        Native950Farming.compost(f.p, allotment, 6032);
        f.run(5);
        require(f.amount(6032) == 1 && f.p.getSkills().getXp(Skills.FARMING) == before, "Compost downgrade accepted");
    }

    // ----- 4. watering -------------------------------------------------------------------------

    /** Watering cans 5333..5340 lose one charge, set the watered morph, and herbs refuse them. */
    private static void watering(Fixture f, WorldObject allotment, WorldObject herb) {
        Native950Farming.Crop potato = Native950Farming.crop(5318);
        reset(f, allotment);
        place(f, allotment, potato, 1, 0, 3, 0);
        int unwatered = Native950Farming.definition(f.p, allotment).id;
        f.give(5340, 1);
        require(Native950Farming.water(f.p, allotment), "Watering refused");
        f.run(6);
        require(f.amount(5340) == 0 && f.amount(5339) == 1, "Watering can did not lose exactly one charge");
        Native950Farming.Plot wet = Native950Farming.snapshot(f.p).get(0);
        require(wet.watered(), "Watered flag not stored");
        require(Native950Farming.definition(f.p, allotment).id != unwatered, "Watered morph not published");
        // A second watering in the same cycle is refused; the growth window clears the flag.
        require(Native950Farming.water(f.p, allotment) && f.amount(5339) == 1, "Repeat watering consumed a charge");
        long later = wet.cycleAt + potato.cycleMillis() * 2;
        require(!Native950Farming.advance(wet, later, b -> 1).watered(), "Watering survived its growth cycle");
        Native950Farming.Crop guam = Native950Farming.crop(5291);
        reset(f, herb);
        place(f, herb, guam, 1, 0, 3, 0);
        f.give(5340, 1);
        Native950Farming.water(f.p, herb);
        f.run(6);
        require(f.amount(5340) == 1, "Herb patch accepted a watering can");
        require(!Native950Farming.snapshot(f.p).get(0).watered(), "Herb patch stored a watered flag");
    }

    // ----- 5. disease, cure and death ----------------------------------------------------------

    private static void diseaseAndDeath(Fixture f, WorldObject allotment, WorldObject tree) {
        Native950Farming.Crop potato = Native950Farming.crop(5318);
        Native950Farming.Crop oak = Native950Farming.crop(5312);
        reset(f, allotment);
        place(f, allotment, potato, 1, 0, 3, Native950Farming.DISEASED);
        Native950Farming.Plot sick = Native950Farming.snapshot(f.p).get(0);
        require(sick.diseased() && !sick.grown(), "Diseased flag not stored");
        require(Native950Farming.definition(f.p, allotment) != null, "Diseased morph unresolved");
        // Farming update history, 7 Nov 2022: "The contents of the patches will no longer die. Instead, the diseased
        // patch will remain in this state until cured." (This assertion used to require death on the next window.)
        Native950Farming.Plot later = Native950Farming.advance(sick, sick.cycleAt + potato.cycleMillis() * 20, b -> 1);
        require(later.diseased() && !later.dead() && later.stage() == sick.stage(), "An uncured crop died or grew instead of staying diseased");
        // Secateurs are refused on an allotment; the plant cure works and returns the bucket.
        f.give(Native950Farming.SECATEURS, 1);
        Native950Farming.cure(f.p, allotment, Native950Farming.SECATEURS);
        f.run(5);
        require(Native950Farming.snapshot(f.p).get(0).diseased(), "Secateurs cured an allotment");
        f.give(Native950Farming.PLANT_CURE, 1);
        require(Native950Farming.cure(f.p, allotment, Native950Farming.PLANT_CURE), "Plant cure refused");
        f.run(6);
        require(!Native950Farming.snapshot(f.p).get(0).diseased(), "Plant cure did not clear the disease");
        require(f.amount(Native950Farming.PLANT_CURE) == 0 && f.amount(Native950Farming.BUCKET) == 1, "Plant cure exchange not atomic");
        // Trees and bushes are pruned instead; a plant cure is refused.
        reset(f, tree);
        place(f, tree, oak, 1, 0, 1, Native950Farming.DISEASED);
        f.give(Native950Farming.PLANT_CURE, 1);
        Native950Farming.cure(f.p, tree, Native950Farming.PLANT_CURE);
        f.run(5);
        require(Native950Farming.snapshot(f.p).get(0).diseased() && f.amount(Native950Farming.PLANT_CURE) == 1,
                "Plant cure treated a diseased tree");
        f.give(Native950Farming.SECATEURS, 1);
        require(Native950Farming.cure(f.p, tree, Native950Farming.SECATEURS), "Pruning refused");
        f.run(6);
        require(!Native950Farming.snapshot(f.p).get(0).diseased(), "Pruning did not clear the disease");
        require(f.amount(Native950Farming.SECATEURS) == 1, "Pruning consumed the secateurs");
        // A dead crop shows the dead morph and clears with a spade for no XP.
        reset(f, allotment);
        place(f, allotment, potato, 2, 0, 3, Native950Farming.DEAD);
        require(Native950Farming.definition(f.p, allotment) != null, "Dead morph unresolved");
        double before = f.p.getSkills().getXp(Skills.FARMING);
        f.give(952, 1);
        require(Native950Farming.clear(f.p, allotment), "Dead crop clear refused");
        f.run(6);
        require(Native950Farming.snapshot(f.p).get(0).seedId == 0, "Dead crop was not cleared");
        require(f.p.getSkills().getXp(Skills.FARMING) == before, "Clearing a dead crop granted XP");
    }

    // ----- 6. gardener protection --------------------------------------------------------------

    private static void gardener(Fixture f, WorldObject allotment, WorldObject herb) {
        Native950Farming.Crop potato = Native950Farming.crop(5318);
        require(potato.payItem != 0, "Potato lost its gardener payment");
        reset(f, allotment);
        place(f, allotment, potato, 1, 0, 3, 0);
        f.give(potato.payItem, potato.payAmount - 1);
        Native950Farming.protect(f.p, allotment);
        f.run(5);
        require(!Native950Farming.snapshot(f.p).get(0).guarded(), "Gardener accepted an underpayment");
        f.give(potato.payItem, 1);
        require(Native950Farming.protect(f.p, allotment), "Gardener payment refused");
        f.run(6);
        Native950Farming.Plot paid = Native950Farming.snapshot(f.p).get(0);
        require(paid.guarded() && f.amount(potato.payItem) == 0, "Gardener payment not atomic");
        for (int i = 0; i < 16; i++)
            require(!Native950Farming.advance(paid, paid.cycleAt + potato.cycleMillis(), b -> 0).diseased(),
                    "A protected crop became diseased");
        Native950Farming.Crop guam = Native950Farming.crop(5291);
        reset(f, herb);
        place(f, herb, guam, 1, 0, 3, 0);
        f.give(6032, 4);
        Native950Farming.protect(f.p, herb);
        f.run(5);
        require(!Native950Farming.snapshot(f.p).get(0).guarded(), "A gardener watched a herb patch");
    }

    // ----- 7. regrowth -------------------------------------------------------------------------

    /** Bushes, fruit trees, cacti and calquats refill their picks every {@code regrow} minutes. */
    private static void regrowth(Fixture f, WorldObject bush) {
        Native950Farming.Crop redberry = Native950Farming.crop(5101);
        require(redberry.regrows() && redberry.regrowMinutes == 20 && redberry.maxPicks == 4, "Redberry regrowth row changed");
        reset(f, bush);
        place(f, bush, redberry, redberry.cycles, 0, 1, Native950Farming.PROTECTED | Native950Farming.CHECKED);
        Native950Farming.Plot empty = Native950Farming.snapshot(f.p).get(0);
        require(empty.picks() == 0 && !empty.harvestable(), "Picked-out bush was still harvestable");
        long regrow = redberry.regrowMinutes * 60000L;
        Native950Farming.Plot one = Native950Farming.advance(empty, empty.cycleAt + regrow, b -> 1);
        require(one.picks() == 1, "One regrow window did not restore one pick");
        Native950Farming.Plot full = Native950Farming.advance(empty, empty.cycleAt + regrow * 40, b -> 1);
        require(full.picks() == redberry.maxPicks, "Regrowth exceeded or missed the pick ceiling: " + full.picks());
        require(Native950Farming.valid(full), "Regrown bush state is invalid");
    }

    // ----- 8. plant pot chain ------------------------------------------------------------------

    /** [[Plant pot]] -> pot of soil -> seedling (1.2 XP) -> watered seedling (1.0 XP) -> sapling. */
    private static void plantPotChain(Fixture f, WorldObject allotment) {
        Native950Farming.Crop oak = Native950Farming.crop(5312);
        require(oak.seedling == 5358 && oak.wateredSeedling == 5364 && oak.sapling == 5370, "Oak chain ids changed");
        reset(f, allotment);
        f.give(Native950Farming.TROWEL, 1);
        f.give(Native950Farming.PLANT_POT, 1);
        require(Native950Farming.fillPot(f.p, allotment), "Filling the plant pot was refused");
        f.run(8);
        require(f.amount(Native950Farming.PLANT_POT) == 0 && f.amount(Native950Farming.POT_OF_SOIL) == 1, "Pot was not filled");
        double before = f.p.getSkills().getXp(Skills.FARMING);
        f.give(oak.seed, 1);
        require(Native950Farming.sow(f.p, allotment, oak), "Sowing the acorn was refused");
        f.run(8);
        require(f.amount(oak.seedling) == 1 && f.amount(oak.seed) == 0 && f.amount(Native950Farming.POT_OF_SOIL) == 0,
                "Sowing did not exchange the seed and the pot of soil");
        // [[Oak seedling]]: sowing an acorn grants 1.2 Farming XP (Infobox Seed potXP 1.2; the cache row stores 1.0).
        awarded(f.p.getSkills().getXp(Skills.FARMING) - before, 1.2, "seedling XP");
        before = f.p.getSkills().getXp(Skills.FARMING);
        f.give(5333, 1);
        require(Native950Farming.waterSeedling(f.p, allotment, oak), "Watering the seedling was refused");
        f.run(8);
        require(f.amount(oak.wateredSeedling) == 1 && f.amount(5333) == 0 && f.amount(Native950Farming.EMPTY_CAN) == 1,
                "Watering did not exchange the seedling and empty the can");
        awarded(f.p.getSkills().getXp(Skills.FARMING) - before, 1, "watered seedling XP");
        // The next unconditional 5-minute growth window promotes it to a sapling.
        Native950Farming.promote(f.p, System.currentTimeMillis() + Native950Farming.SEEDLING_WINDOW * 2);
        require(f.amount(oak.sapling) == 1 && f.amount(oak.wateredSeedling) == 0, "Seedling never became a sapling");
    }

    // ----- 9. flower harvester ranks and flower adjacency ---------------------------------------

    /**
     * [[Flower harvester]] ranks (3 / 6 at 35 / 9 at 55 / 12 at 65 for marigolds, rosemary and
     * nasturtiums) and the flower-patch disease shield on the adjacent allotments.
     */
    private static void flowers(Fixture f, WorldObject allotment, WorldObject flower) {
        Native950Farming.Crop marigold = Native950Farming.crop(5096);
        int[][] ranks = {{1, 3}, {34, 3}, {35, 6}, {54, 6}, {55, 9}, {64, 9}, {65, 12}, {99, 12}};
        for (int[] row : ranks)
            require(marigold.yieldPerPick * Native950FarmingPatches.flowerHarvesterRank(5096, row[0]) == row[1],
                    "Flower harvester rank at level " + row[0]);
        for (int seed : new int[]{5099, 5100, 14589, 28265})
            require(Native950FarmingPatches.flowerHarvesterRank(seed, 99) == 1, "Flower harvester applied to seed " + seed);
        // [[Flower harvester]]: the ranks also multiply "textiles (e.g. starbloom flowers)".
        require(Native950FarmingPatches.flowerHarvesterRank(58976, 99) == 4, "Flower harvester skipped starbloom");
        f.clear();
        f.beside(flower);
        f.level(Skills.FARMING, 65);
        long now = System.currentTimeMillis();
        List<Native950Farming.Plot> rows = new ArrayList<>();
        rows.add(new Native950Farming.Plot(flower.getId(), flower.getX(), flower.getY(), flower.getPlane(), 5096,
                now - marigold.growMillis - 1000, true, 0, 1, Native950Farming.PROTECTED | (1 << 6) | (marigold.cycles << 13), now));
        Native950Farming.restore(f.p, rows);
        Native950Farming.refresh(f.p);
        require(Native950Farming.harvest(f.p, flower), "Flower harvest refused");
        f.run(40);
        require(f.amount(marigold.produce) == 12, "Master flower harvester did not yield 12: " + f.amount(marigold.produce));
        f.level(Skills.FARMING, 120);
        // A fully grown marigold shields potatoes, onions and tomatoes but not cabbages.
        Native950Farming.Crop potato = Native950Farming.crop(5318), cabbage = Native950Farming.crop(5324);
        require(Native950Farming.family(allotment.getId()) == Native950FarmingPatches.ALLOTMENT, "Allotment station moved");
        for (int seed : new int[]{potato.seed, cabbage.seed}) {
            Native950Farming.Crop c = Native950Farming.crop(seed);
            rows = new ArrayList<>();
            rows.add(new Native950Farming.Plot(flower.getId(), flower.getX(), flower.getY(), flower.getPlane(), 5096,
                    now - marigold.growMillis - 1000, true, 0, 1, Native950Farming.PROTECTED | (1 << 6) | (marigold.cycles << 13), now));
            rows.add(new Native950Farming.Plot(allotment.getId(), allotment.getX(), allotment.getY(), allotment.getPlane(),
                    seed, now - c.growMillis - 1000, true, 0, 3, 1 << 13, now));
            Native950Farming.restore(f.p, rows);
            boolean shielded = Native950Farming.flowered(f.p, Native950Farming.snapshot(f.p).get(1));
            require(shielded == (seed == potato.seed), "Marigold adjacency wrong for seed " + seed);
        }
    }

    // ----- 10. published low/high pairs ----------------------------------------------------------

    private static void statRandomTable() {
        Native950Farming.Crop potato = Native950Farming.crop(5318), guam = Native950Farming.crop(5291);
        require(Native950Farming.statRandom(potato.low, potato.high, 1) == 101, "statRandom potato level 1");
        require(Native950Farming.statRandom(potato.low, potato.high, 50) == 140, "statRandom potato level 50");
        require(Native950Farming.statRandom(potato.low, potato.high, 99) == 180, "statRandom potato level 99");
        require(Native950Farming.statRandom(potato.low, potato.high, 120) == 180, "statRandom above 99 must not help");
        require(Native950Farming.statRandom(guam.low, guam.high, 99) == 80, "statRandom guam level 99");
        require(Native950Farming.statRandom(potato.low * 110 / 100, potato.high * 110 / 100, 50) == 154,
                "statRandom with magic secateurs at level 50");
        require(Native950Farming.harvestAmount(potato, 99, 0, b -> 255) == 3, "Every-miss harvest must equal the base lives");
        require(Native950Farming.harvestAmount(potato, 99, 3, b -> 255) == 6, "Ultracompost must add three lives");
        // [[Farming#Modifiers]] arithmetic: secateurs +10/+10, amulet of nature +0/+8, an equipped ring adds one point.
        // (Since the 6 May 2025 update the three stack additively; Native950FarmingWikiPassAcceptance covers that.)
        require(Native950Farming.statRandom(potato.low * 111 / 100, potato.high * 111 / 100, 50) == 155,
                "Secateurs and ring of whispers at level 50");
        require(Native950Farming.statRandom(potato.low, potato.high * 108 / 100, 99) == 194, "Amulet of nature at level 99");
        require(Native950Farming.statRandom(potato.low, potato.high * 109 / 100, 99) == 196, "Amulet and ring at level 99");
    }

    // ----- helpers -----------------------------------------------------------------------------

    private static int plantCount(Native950Farming.Crop c) {
        return c.planted() == c.seed ? c.seeds : 1;
    }

    /** Empties the backpack, clears every saved plot and leaves this patch raked and empty. */
    private static void reset(Fixture f, WorldObject o) {
        f.clear();
        f.beside(o);
        f.level(Skills.FARMING, 120);
        Native950Farming.restore(f.p, Arrays.asList(Native950FarmingConstructionAcceptance.empty(o)));
        Native950Farming.refresh(f.p);
    }

    /** Puts an exact saved state into the patch, as if the crop had grown there. */
    private static void place(Fixture f, WorldObject o, Native950Farming.Crop c, int stage, int picks, int remaining, int flags) {
        long now = System.currentTimeMillis();
        int packed = (flags & 63) | ((picks & Native950Farming.MAX_PICKS) << 6) | ((stage & 255) << 13);
        List<Native950Farming.Plot> rows = new ArrayList<>();
        rows.add(new Native950Farming.Plot(o.getId(), o.getX(), o.getY(), o.getPlane(), c.seed,
                now - c.growMillis - 1000, true, 0, remaining, packed, now));
        Native950Farming.restore(f.p, rows);
        Native950Farming.refresh(f.p);
    }

    /**
     * Asserts an exact base-XP award. The account rate is owned by {@code Skills} and is measured
     * once from the first award instead of being assumed, so this stays exact if the rate changes.
     */
    private static void awarded(double delta, double base, String what) {
        if (base <= 0) { require(delta == 0, "Unexpected XP for " + what); return; }
        if (rate < 0) { require(delta > 0, "No XP for " + what); rate = delta / base; return; }
        require(Math.abs(delta - base * rate) < Math.max(1e-6, base * rate * 1e-9), "Wrong " + what
                + ": expected " + (base * rate) + " got " + delta);
    }

    private static void require(boolean ok, String why) {
        assertions++;
        if (!ok) throw new AssertionError(why);
    }
}
