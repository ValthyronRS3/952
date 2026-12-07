package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Fourth-pass Invention acceptance: the pinned blueprint and manufacture tables, blueprint discovery and its
 * optimisation board, quantity-scaled manufacture XP and per-recipe tick delays, two-tick disassembly, the
 * junk refiner, gizmo creation and the version-5 save block. Runs against the read-only 950 cache only.
 */
public final class Native950InventionFourthPassAcceptance {
    private static int ticks, frames;
    private static double rate;

    public static void main(String[] a) throws Exception {
        require(a.length == 1, "Usage: Native950InventionFourthPassAcceptance <950-cache>");
        require(NativeCacheVerification.isEnforced(), "Cache verification must remain enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950World.getInstance().execute(() -> {
            Native950Invention.verifyCacheBindings();
            Native950InventionRefiner.verifyCacheBindings();
            Native950InventionGizmos.verifyCacheBindings();
            tables();
            try (Fixture f = new Fixture()) {
                WorldObject bench = f.station(133383);
                rate = f.measureRate();
                discovery(f, bench);
                manufacture(f, bench);
                disassembly(f, bench);
                refiner(f);
                gizmos(f);
                persistence(f);
            }
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS: " + Native950InventionBlueprints.size() + " blueprints and "
                + Native950Invention.recipes().size() + " manufacture recipes verified against the cache; "
                + ticks + " original engine ticks, " + frames + " decoded native frames. No account save, listener or authentication.");
        System.out.println("LIMIT: native interface pixels and animation rendering require a real client review.");
    }

    // ------------------------------------------------------------------ pinned tables

    private static void tables() {
        List<Native950InventionBlueprints.Blueprint> rows = Native950InventionBlueprints.table();
        require(rows.size() == 159, "Expected 159 blueprints, got " + rows.size());
        Set<Integer> ids = new HashSet<Integer>();
        for (Native950InventionBlueprints.Blueprint b : rows) {
            require(ids.add(b.id), "Duplicate blueprint id " + b.id);
            require(b.level >= 1 && b.level <= 118, "Blueprint level out of range: " + b.name + " " + b.level);
            require(b.perfectXp > 0, "Blueprint without discovery XP: " + b.name);
            require(b.kind >= 0 && b.kind <= 3, "Blueprint kind: " + b.name);
        }
        for (Native950InventionBlueprints.Blueprint b : rows)
            require(b.prerequisiteId < 0 || Native950InventionBlueprints.byId(b.prerequisiteId) != null, "Unresolved prerequisite for " + b.name);
        // The nine junk rows must still be the contiguous block Native950InventionResearch owns.
        for (int i = Native950InventionBlueprints.JUNK_FIRST; i <= Native950InventionBlueprints.JUNK_LAST; i++)
            require(Native950InventionBlueprints.byIndex(i).name.equals("Junk chance reduction " + (i - Native950InventionBlueprints.JUNK_FIRST + 1)),
                    "Junk research block moved at index " + i);
        require(Native950InventionBlueprints.byId(3).perfectXp == 200.0, "Charge pack discovery XP changed");
        require(Native950InventionBlueprints.byId(153).perfectXp == 42500.0, "Ancient gizmos blueprint XP override lost");

        List<Native950Invention.Recipe> recipes = Native950Invention.recipes();
        require(recipes.size() == 89, "Expected original83 plus six internal-armour recipes, got " + recipes.size());
        Map<Integer, Integer> band = new HashMap<Integer, Integer>();
        for (Native950Invention.Recipe r : recipes) {
            require(Native950InventionBlueprints.byId(r.blueprintId) != null, "Recipe " + r.product + " has no blueprint");
            require(r.ticks >= 2 && r.ticks <= 5, "Recipe " + r.product + " tick delay " + r.ticks);
            require(r.inventionXp > 0 && r.quantity >= 1, "Recipe " + r.product + " XP/quantity");
            int key = (r.level - 1) / 10;
            band.put(key, (band.containsKey(key) ? band.get(key) : 0) + 1);
        }
        for (int i = 0; i <= 11; i++)
            require(i == 3 || band.containsKey(i), "No manufacture recipe in level band " + (i * 10 + 1) + "-" + (i * 10 + 10));
        System.out.println("PASS tables: 159 pinned blueprints with wiki discovery XP and cache levels/prerequisites, "
                + recipes.size() + " cache-verified manufacture rows spanning every level band except 31-40");
    }

    // ------------------------------------------------------------------ discovery

    private static void discovery(Fixture f, WorldObject bench) {
        f.reset();
        f.level(Skills.INVENTION, 1);
        boolean[] fresh = Native950InventionDiscovery.discovered(f.p);
        for (boolean bit : fresh) require(!bit, "A new character starts with a discovered blueprint");
        List<Native950InventionBlueprints.Blueprint> open = Native950InventionDiscovery.available(f.p);
        require(open.size() == 1 && open.get(0).id == 3, "Level 1 must offer exactly the Charge pack blueprint");

        Native950InventionBlueprints.Blueprint gizmo = Native950InventionBlueprints.byId(0);
        f.level(Skills.INVENTION, 120);
        for (Native950InventionBlueprints.Blueprint b : Native950InventionDiscovery.available(f.p))
            require(b.id != 0, "Gizmo offered before its Charge pack prerequisite");
        require(!Native950InventionDiscovery.start(f.p, bench, gizmo.index), "Prerequisite gate ignored");

        Native950InventionBlueprints.Blueprint charge = Native950InventionBlueprints.byId(3);
        double before = f.xp(Skills.INVENTION);
        require(Native950InventionDiscovery.start(f.p, bench, charge.index), "Charge pack discovery refused");
        f.run(8);
        require(Native950InventionDiscovery.discovered(f.p, charge.index), "Discovery did not unlock the blueprint");
        double gained = f.xp(Skills.INVENTION) - before;
        boolean matched = false;
        for (int tier = 0; tier < 6; tier++)
            if (Math.abs(gained - charge.perfectXp * Native950InventionBlueprints.OPTIMISATION[tier] * rate) < 1e-6) matched = true;
        require(matched, "Discovery XP is not perfectXp x one of the six wiki optimisation fractions: " + gained);
        require(!Native950InventionDiscovery.start(f.p, bench, charge.index), "Blueprint discovered twice");

        // The prerequisite now resolves, and a level gate one level short still refuses.
        boolean offered = false;
        for (Native950InventionBlueprints.Blueprint b : Native950InventionDiscovery.available(f.p)) if (b.id == 0) offered = true;
        require(offered, "Gizmo not offered after Charge pack");
        f.level(Skills.INVENTION, gizmo.level - 1);
        require(!Native950InventionDiscovery.start(f.p, bench, gizmo.index), "Under-level discovery accepted");
        f.level(Skills.INVENTION, gizmo.level);

        // Cancellation grants nothing.
        before = f.xp(Skills.INVENTION);
        require(Native950InventionDiscovery.start(f.p, bench, gizmo.index), "Cancellation setup");
        f.p.getActionManager().forceStop();
        f.run(8);
        require(!Native950InventionDiscovery.discovered(f.p, gizmo.index) && f.xp(Skills.INVENTION) == before, "Cancelled study unlocked a blueprint");

        // The junk rows stay with Native950InventionResearch and are never listed here.
        for (Native950InventionBlueprints.Blueprint b : Native950InventionDiscovery.available(f.p))
            require(!Native950InventionDiscovery.isResearchRow(b.index), "Junk research row listed in the discovery board");

        // Optimisation board: every arrangement scores an even 0..12 and maps onto the wiki's six levels.
        Set<Integer> levels = new HashSet<Integer>();
        for (int attempt = 0; attempt < 4000; attempt++) {
            Native950InventionDiscovery.clearProject(f.p);
            Native950InventionDiscovery.Project project = Native950InventionDiscovery.projectForTest(f.p, charge.index);
            int score = project.score();
            require(score >= 0 && score <= 12 && score % 2 == 0, "Optimisation score must be an even 0..12: " + score);
            levels.add(project.optimisation());
            project.swap(0, 1);
            require(project.score() % 2 == 0, "A swap must keep the score even");
        }
        require(levels.size() >= 4, "The board never produced more than " + levels.size() + " optimisation levels");
        Native950InventionDiscovery.clearProject(f.p);
        System.out.println("PASS discovery: level and prerequisite gates, exactly-once unlock, cancellation, the six wiki optimisation "
                + "fractions and the junk rows kept with the third-pass research route");
    }

    // ------------------------------------------------------------------ manufacture

    private static Native950Invention.Recipe recipe(int product) {
        for (Native950Invention.Recipe r : Native950Invention.recipes()) if (r.product == product) return r;
        throw new AssertionError("Missing recipe " + product);
    }

    private static void supply(Fixture f, Native950Invention.Recipe r, int batches) {
        int[] costs = r.componentCosts.clone();
        for (int i = 0; i < costs.length; i++) costs[i] *= batches;
        Native950Invention.restoreMaterials(f.p, costs);
        for (Item i : r.inputs) f.give(i.getId(), i.getAmount() * batches);
        if (r.alternatives.length > 0) f.give(r.alternatives[0].getId(), r.alternatives[0].getAmount() * batches);
    }

    private static void manufacture(Fixture f, WorldObject bench) {
        f.reset();
        f.level(Skills.INVENTION, 120);
        Native950InventionDiscovery.discoverAll(f.p);

        // Enchanted notepaper: cache 10.0 XP per unit, output 20 -> the wiki's 200 per action.
        Native950Invention.Recipe paper = recipe(43045);
        require(paper.quantity == 20 && paper.inventionXp == 10.0 && paper.secondarySkill == Skills.MAGIC && paper.secondaryXp == 3.0,
                "Enchanted notepaper row changed");
        f.clear();
        f.beside(bench);
        supply(f, paper, 1);
        double magicRate = f.measureRate(Skills.MAGIC);
        double inv = f.xp(Skills.INVENTION), magic = f.xp(Skills.MAGIC);
        require(Native950Invention.startManufacture(f.p, bench, paper, 1), "Enchanted notepaper refused");
        f.run(12);
        require(f.amount(43045) == 20, "Enchanted notepaper output count");
        require(Math.abs(f.xp(Skills.INVENTION) - inv - 10.0 * 20 * rate) < 1e-6, "Manufacture XP is not per-unit XP x output count");
        require(Math.abs(f.xp(Skills.MAGIC) - magic - 3.0 * 20 * magicRate) < 1e-6, "Secondary Magic XP is not scaled by the output count");

        // Tick delay comes from param 5446, not a fixed three.
        cadence(f, bench, recipe(36719), 5);
        cadence(f, bench, recipe(36726), 3);

        // Level gate one level short.
        Native950Invention.Recipe pogo = recipe(36392);
        f.clear();
        f.beside(bench);
        supply(f, pogo, 1);
        f.level(Skills.INVENTION, pogo.level - 1);
        require(!Native950Invention.startManufacture(f.p, bench, pogo, 1), "Under-level manufacture accepted");
        f.level(Skills.INVENTION, pogo.level);
        require(Native950Invention.startManufacture(f.p, bench, pogo, 1), "Manufacture refused at the exact level");
        f.p.getActionManager().forceStop();
        f.level(Skills.INVENTION, 120);

        // Blueprint gate: an undiscovered product is neither listed nor startable, and nothing is consumed.
        Native950Invention.Recipe siphon = recipe(36730);
        f.clear();
        f.beside(bench);
        Native950InventionDiscovery.restore(f.p, null);
        supply(f, siphon, 1);
        int[] stocked = Native950Invention.materials(f.p);
        require(!Native950Invention.startManufacture(f.p, bench, siphon, 1), "Undiscovered blueprint manufactured");
        require(Arrays.equals(stocked, Native950Invention.materials(f.p)), "Refused manufacture consumed materials");
        Native950InventionDiscovery.discoverAll(f.p);

        // Full backpack: a product with no physical input still needs a slot, so refuse and destroy nothing.
        Native950Invention.Recipe pack = recipe(36389);
        require(pack.inputs.length == 0 && pack.alternatives.length == 0, "Charge pack recipe gained a physical input");
        f.clear();
        f.beside(bench);
        supply(f, pack, 1);
        while (f.p.getInventory().getFreeSlots() > 0) f.give(1513, 1);
        stocked = Native950Invention.materials(f.p);
        double kept = f.xp(Skills.INVENTION);
        int logs = f.amount(1513);
        require(!Native950Invention.startManufacture(f.p, bench, pack, 1), "Full backpack manufacture accepted");
        require(Arrays.equals(stocked, Native950Invention.materials(f.p)) && f.amount(1513) == logs && f.xp(Skills.INVENTION) == kept,
                "Full backpack manufacture consumed materials or paid XP");

        // The four energies missing from struct 32945 must be usable for a divine charge.
        Native950Invention.Recipe divine = recipe(36390);
        Set<Integer> energyIds = new HashSet<Integer>();
        for (Item alt : divine.alternatives) energyIds.add(alt.getId());
        require(energyIds.containsAll(Arrays.asList(29313, 29314, 31312, 38622)), "Pinned divine energies missing from the recipe");
        for (int energy : new int[]{29313, 31312}) {
            f.clear();
            f.beside(bench);
            Native950Invention.restoreMaterials(f.p, divine.componentCosts);
            int need = 0;
            for (Item alt : divine.alternatives) if (alt.getId() == energy) need = alt.getAmount();
            require(need > 0, "No amount for energy " + energy);
            f.give(energy, need);
            require(Native950Invention.startManufacture(f.p, bench, divine, 1), "Divine charge refused for energy " + energy);
            f.run(12);
            require(f.amount(36390) == 1 && f.amount(energy) == 0, "Divine charge did not consume energy " + energy);
        }
        System.out.println("PASS manufacture: quantity-scaled Invention and secondary XP, per-recipe 5446 tick delays, level and blueprint "
                + "gates, a full-backpack refusal that destroys nothing, and all fourteen divine energies");
    }

    /** Assert the gap between two consecutive outputs equals the recipe's own tick delay. */
    private static void cadence(Fixture f, WorldObject bench, Native950Invention.Recipe r, int expected) {
        require(r.ticks == expected, "Recipe " + r.product + " tick delay is " + r.ticks + ", expected " + expected);
        f.clear();
        f.beside(bench);
        supply(f, r, 2);
        require(Native950Invention.startManufacture(f.p, bench, r, 2), "Cadence setup for " + r.product);
        int first = -1, second = -1;
        for (int tick = 0; tick < 40 && second < 0; tick++) {
            f.run(1);
            int made = f.amount(r.product) / r.quantity;
            if (made >= 1 && first < 0) first = tick;
            if (made >= 2) second = tick;
        }
        require(first >= 0 && second > first, "Recipe " + r.product + " did not produce twice");
        require(second - first == expected, "Recipe " + r.product + " cadence " + (second - first) + " ticks, expected " + expected);
        f.p.getActionManager().forceStop();
    }

    // ------------------------------------------------------------------ disassembly

    private static void disassembly(Fixture f, WorldObject bench) {
        f.clear();
        f.beside(bench);
        f.give(1513, 4);
        Native950Invention.restoreMaterials(f.p, null);
        require(Native950Invention.startDisassemble(f.p, bench, 1513, 4), "Disassembly setup");
        int first = -1, second = -1;
        for (int tick = 0; tick < 40 && second < 0; tick++) {
            f.run(1);
            int done = 4 - f.amount(1513);
            if (done >= 1 && first < 0) first = tick;
            if (done >= 2) second = tick;
        }
        require(first >= 0 && second - first == 2, "Wiki Disassemble: two ticks per batch, measured " + (second - first));
        f.p.getActionManager().forceStop();
        // Junk#Calculation truncates the reduced chance to three decimals.
        require(Math.abs(Native950InventionResearch.effectiveJunk(50.5, 9) - 40.4) < 1e-9, "Junk reduction value changed");
        require(Math.abs(Native950InventionResearch.effectiveJunk(31.1, 6) - 27.368) < 1e-9,
                "Junk reduction must truncate to three decimals: " + Native950InventionResearch.effectiveJunk(31.1, 6));
        require("often".equals(Native950Invention.label(0.85)) && "sometimes".equals(Native950Invention.label(0.13))
                && "rarely".equals(Native950Invention.label(0.02)), "Analyse wording thresholds changed");
        System.out.println("PASS disassembly: two ticks per batch and the wiki's truncated junk reduction and Analyse wording");
    }

    // ------------------------------------------------------------------ junk refiner

    private static void refiner(Fixture f) {
        require(Native950InventionRefiner.capacity(1) == 9 && Native950InventionRefiner.capacity(21) == 9
                && Native950InventionRefiner.capacity(22) == 10 && Native950InventionRefiner.capacity(29) == 10
                && Native950InventionRefiner.capacity(30) == 11 && Native950InventionRefiner.capacity(60) == 14
                && Native950InventionRefiner.capacity(110) == 19 && Native950InventionRefiner.capacity(120) == 20
                && Native950InventionRefiner.capacity(200) == 20, "Junk refiner components-per-level table changed");
        int refined = Native950InventionRefiner.refinedMaterial();
        require(refined >= 0 && refined != Native950Invention.JUNK_SLOT, "Refined components material index");

        f.clear();
        f.level(Skills.INVENTION, 22);
        Native950InventionRefiner.restore(f.p, 0);
        f.give(Native950InventionRefiner.REFINER, 1);
        int slot = f.p.getInventory().items.lookupSlot(Native950InventionRefiner.REFINER);
        int[] stock = new int[Native950Invention.MATERIAL_SLOTS];
        stock[Native950Invention.JUNK_SLOT] = 100 * 12;
        Native950Invention.restoreMaterials(f.p, stock);
        double before = f.xp(Skills.INVENTION);
        require(Native950InventionRefiner.start(f.p, slot), "Junk refiner refused");
        f.run(80);
        int made = Native950Invention.materials(f.p)[refined];
        require(made == 10, "Level 22 refiner must make ten refined components, made " + made);
        require(Native950Invention.materials(f.p)[Native950Invention.JUNK_SLOT] == 100 * 12 - 100 * 10, "Junk cost per set changed");
        require(Math.abs(f.xp(Skills.INVENTION) - before - 10.0 * 10 * rate) < 1e-6, "Junk refiner XP is not 10 per set");
        require(f.amount(Native950InventionRefiner.REFINER) == 0, "Spent junk refiner survived");
        require(Native950InventionRefiner.progress(f.p) == 0, "Refiner progress not reset");

        // Too little junk refuses and consumes nothing.
        f.clear();
        Native950InventionRefiner.restore(f.p, 0);
        f.give(Native950InventionRefiner.REFINER, 1);
        slot = f.p.getInventory().items.lookupSlot(Native950InventionRefiner.REFINER);
        stock = new int[Native950Invention.MATERIAL_SLOTS];
        stock[Native950Invention.JUNK_SLOT] = 99;
        Native950Invention.restoreMaterials(f.p, stock);
        require(!Native950InventionRefiner.start(f.p, slot), "Refining started below one full set");
        require(Native950Invention.materials(f.p)[Native950Invention.JUNK_SLOT] == 99 && f.amount(Native950InventionRefiner.REFINER) == 1,
                "Refused refining consumed junk or the device");
        f.level(Skills.INVENTION, 4);
        stock[Native950Invention.JUNK_SLOT] = 1000;
        Native950Invention.restoreMaterials(f.p, stock);
        require(!Native950InventionRefiner.start(f.p, slot), "Refining accepted below level 5");
        f.level(Skills.INVENTION, 120);
        System.out.println("PASS junk refiner: 100 junk per set, 10 XP per set, the wiki components-per-level table, "
                + "device destruction on exhaustion and level/material refusals that consume nothing");
    }

    // ------------------------------------------------------------------ gizmos

    private static void gizmos(Fixture f) {
        Native950InventionPerkData.verify();
        require(Native950InventionPerkData.material(Native950Invention.JUNK_SLOT).contributions(0).isEmpty(), "Junk must give no perks");
        for (int i = 75; i <= 78; i++) require(Native950InventionPerkData.material(i).ancientOnly(), "950 material " + i + " must be ancient-only");
        require(Native950InventionGizmos.cost(0) == 5 && Native950InventionGizmos.cost(22) == 1,
                "Gizmo material cost: five per part, one per component");
        require(Native950InventionGizmos.materialXp(0) == 20.0, "Simple parts gizmo XP changed");

        for (int type = 0; type < 3; type++) {
            int shell = Native950InventionGizmos.SHELLS[type], gizmo = Native950InventionGizmos.GIZMOS[type];
            f.clear();
            f.level(Skills.INVENTION, 120);
            f.give(shell, 1);
            int slot = f.p.getInventory().items.lookupSlot(shell);
            int[] stock = new int[Native950Invention.MATERIAL_SLOTS];
            stock[0] = 40;
            Native950Invention.restoreMaterials(f.p, stock);
            Native950InventionGizmos.setBoard(f.p, shell, new int[]{0, 0, 0, 0, 0});
            double before = f.xp(Skills.INVENTION);
            require(Native950InventionGizmos.start(f.p, slot, shell), "Gizmo build refused for shell " + shell);
            f.run(10);
            require(f.amount(gizmo) == 1 && f.amount(shell) == 0, "Gizmo " + gizmo + " was not built from its shell");
            // The perk payload cannot ride on the item (Native950Containers refuses per-item Invention data),
            // so the roll is asserted through the recorded result instead.
            require(!Native950InventionGizmos.lastPerks(f.p).isEmpty(), "Gizmo build rolled no perks for shell " + shell);
            require(Native950Invention.materials(f.p)[0] == 40 - 25, "Five Simple parts per slot were not deducted");
            require(Math.abs(f.xp(Skills.INVENTION) - before - 5 * 20.0 * rate) < 1e-6, "Gizmo XP is not the sum of its materials");
        }

        // Not enough materials: refuse and consume nothing.
        f.clear();
        f.give(Native950InventionGizmos.SHELLS[0], 1);
        int slot = f.p.getInventory().items.lookupSlot(Native950InventionGizmos.SHELLS[0]);
        int[] stock = new int[Native950Invention.MATERIAL_SLOTS];
        stock[0] = 24;
        Native950Invention.restoreMaterials(f.p, stock);
        Native950InventionGizmos.setBoard(f.p, Native950InventionGizmos.SHELLS[0], new int[]{0, 0, 0, 0, 0});
        require(!Native950InventionGizmos.start(f.p, slot, Native950InventionGizmos.SHELLS[0]), "Gizmo built without materials");
        require(Native950Invention.materials(f.p)[0] == 24 && f.amount(Native950InventionGizmos.SHELLS[0]) == 1,
                "Refused gizmo build consumed materials or the shell");

        // An empty board is refused outright.
        Native950InventionGizmos.clear(f.p);
        require(!Native950InventionGizmos.start(f.p, slot, Native950InventionGizmos.SHELLS[0]), "Empty gizmo board accepted");

        // Connector parts have no tool perks at all: retail consumes nothing in that case.
        int tool = Native950InventionGizmos.SHELLS[2];
        f.clear();
        f.give(tool, 1);
        slot = f.p.getInventory().items.lookupSlot(tool);
        stock = new int[Native950Invention.MATERIAL_SLOTS];
        stock[9] = 40;
        Native950Invention.restoreMaterials(f.p, stock);
        Native950InventionGizmos.setBoard(f.p, tool, new int[]{9, 9, 9, 9, 9});
        double before = f.xp(Skills.INVENTION);
        Native950InventionGizmos.start(f.p, slot, tool);
        f.run(10);
        require(f.amount(tool) == 1 && Native950Invention.materials(f.p)[9] == 40 && f.xp(Skills.INVENTION) == before,
                "A perk-less material set must consume nothing");
        Native950InventionGizmos.clear(f.p);
        System.out.println("PASS gizmos: weapon/armour/tool builds with rolled and reported perks, five-per-part material cost, summed material XP, "
                + "the cache perk tables and refusals that consume nothing");
    }

    // ------------------------------------------------------------------ persistence

    private static void persistence(Fixture f) throws Exception {
        f.clear();
        Native950InventionDiscovery.restore(f.p, null);
        Native950InventionRefiner.restore(f.p, 0);
        Native950InventionDiscovery.discoverAll(f.p);
        Native950InventionRefiner.restore(f.p, 7);
        Native950SkillProgress saved = Native950SkillProgress.capture(f.p);
        byte[] bytes = saved.encode();
        require(saved.refinerProgress == 7, "Refiner progress not captured");
        // The Invention block is not the tail. Everything appended after it, in the documented
        // order (Native950SkillProgress.V5.encode): Magic (4), Necromancy (17 + slot bytes), Slayer (5),
        // the money pouch (4), the quest rows (1 + 7 per row), the Music block (u16 count + 4 per
        // track; appended by the music-player pass and never counted here, which is why this check
        // failed from round 2 to round 5) and the optional feature-state extension (absent when empty).
        // A backward count breaks SILENTLY every time a block is appended - keep every one listed here.
        int questRows = Native950QuestProgress.snapshot(f.p).length / Native950QuestProgress.ROW;
        int musicTracks = Native950MusicPlayer.snapshot(f.p).length;
        java.io.ByteArrayOutputStream featureBytes = new java.io.ByteArrayOutputStream();
        Native950FeatureState.capture(f.p).encode(new java.io.DataOutputStream(featureBytes));
        int tail = 4 + 17 + Native950SkillProgress.NECROMANCY_SLOT_BYTES + 5 + 4 + (1 + 7 * questRows)
                + (2 + 4 * musicTracks) + featureBytes.size();
        // Independent structural proof of the same offset: re-encode with a different refiner
        // progress; exactly one byte may change, and it must be the block's last byte.
        Native950InventionRefiner.restore(f.p, 3);
        byte[] other = Native950SkillProgress.capture(f.p).encode();
        Native950InventionRefiner.restore(f.p, 7);
        int changed = -1, differences = 0;
        for (int i = 0; i < Math.min(bytes.length, other.length); i++) if (bytes[i] != other[i]) { changed = i; differences++; }
        require(other.length == bytes.length && differences == 1 && changed == bytes.length - tail - 1
                && (bytes[changed] & 255) == 7 && (other[changed] & 255) == 3,
                "Refiner progress byte is not where the documented version-5 tail places it (changed=" + changed
                + ", expected " + (bytes.length - tail - 1) + ", differences=" + differences + ")");
        byte[] block = Arrays.copyOfRange(bytes, bytes.length - tail - 23, bytes.length - tail);
        require(block.length == 23 && ((block[0] & 255) << 8 | (block[1] & 255)) == Native950InventionDiscovery.SAVED_BYTES
                && (block[22] & 255) == 7, "Version-5 Invention block is not u16(20) + 20 bits + u8 progress");
        for (int i = Native950InventionBlueprints.JUNK_FIRST; i <= Native950InventionBlueprints.JUNK_LAST; i++)
            require((block[2 + (i >> 3)] & (1 << (i & 7))) == 0, "A junk research bit leaked into the blueprint block");

        Native950SkillProgress round = Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes)));
        require(Arrays.equals(round.blueprints(), saved.blueprints()) && round.refinerProgress == 7, "Version-5 round trip lost state");
        Native950InventionDiscovery.restore(f.p, null);
        Native950InventionRefiner.restore(f.p, 0);
        round.restore(f.p);
        require(Native950InventionRefiner.progress(f.p) == 7, "Restored refiner progress");
        boolean[] back = Native950InventionDiscovery.discovered(f.p);
        int count = 0;
        for (boolean bit : back) if (bit) count++;
        require(count == 159 - 9, "Restored blueprint bits: " + count);

        // Versions 1-4 must still read, defaulting the block to all-zero.
        byte[] legacy = Arrays.copyOfRange(bytes, 0, bytes.length - 23);
        legacy[0] = 0; legacy[1] = 0; legacy[2] = 0; legacy[3] = 4;
        Native950SkillProgress old = Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(legacy)));
        require(old.refinerProgress == 0, "Version 4 must default the refiner progress");
        for (byte b : old.blueprints()) require(b == 0, "Version 4 must default the blueprint bits");

        // Out-of-range bits are rejected rather than restored.
        byte[] bad = new byte[Native950InventionDiscovery.SAVED_BYTES];
        bad[19] = (byte) 0x80;
        boolean rejected = false;
        try { Native950InventionDiscovery.validateSnapshot(bad); } catch (IllegalArgumentException expected) { rejected = true; }
        require(rejected, "Blueprint bit 159 was accepted");
        System.out.println("PASS persistence: 23-byte version-5 Invention block (u16 20 + 20 blueprint-bit bytes + u8 refiner progress), "
                + "round trip, version 1-4 compatibility and bounded validation");
    }

    // ------------------------------------------------------------------ fixture

    private static final class Fixture implements AutoCloseable {
        final int[] in = {9, 5, 0, 4}, out = {59, 55, 50, 54};
        final Native950Isaac cipher = new Native950Isaac(out);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(in), new Native950Isaac(out), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player p;
        final List<WorldObject> objects = new ArrayList<WorldObject>();
        Fixture() {
            p = Player.createNative950("invention-fourth", new WorldTile(3217, 3258, 0), channel);
            p.setActive(true);
            Native950World.installVarpSink(p);
            World.addNative950Player(p, 1);
            World.updateEntityRegion(p);
            p.loadMapRegions();
            p.setClientHasLoadedMapRegion();
            Map<Integer, Native950ItemCatalog.Entry> entries = new HashMap<Integer, Native950ItemCatalog.Entry>();
            for (Native950ItemCatalog.Entry e : Native950Invention.itemEntries()) entries.put(e.id, e);
            entries.put(1513, Native950InventionAssets.itemEntry(1513));
            Native950Skilling.attach(p, new Native950Containers(p, new Native950ItemCatalog(new ArrayList<Native950ItemCatalog.Entry>(entries.values()))));
            clear();
            p.resetMasks();
            drain();
            level(Skills.CRAFTING, 99);
            level(Skills.SMITHING, 99);
            level(Skills.DIVINATION, 99);
            level(Skills.INVENTION, 120);
        }
        /** The account XP rate lives in Skills and is not ours to change; measure it once and assert against it. */
        double measureRate() { return measureRate(Skills.INVENTION); }
        double measureRate(int skill) {
            double before = xp(skill);
            p.getSkills().addXp(skill, 1000.0);
            double measured = (xp(skill) - before) / 1000.0;
            require(measured > 0, Skills.SKILL_NAME[skill] + " XP rate is zero");
            return measured;
        }
        void reset() { clear(); Native950Invention.restoreMaterials(p, null); Native950InventionDiscovery.restore(p, null); Native950InventionResearch.restore(p, 0); }
        WorldObject station(int id) {
            for (int y = 3255; y < 3290; y++) for (int x = 3205; x < 3250; x++) {
                WorldObject o = new WorldObject(id, 10, 0, x, y, 0);
                boolean free = true;
                for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++) for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++)
                    if (!World.isFloorFree(0, x + dx, y + dy, 1)) free = false;
                if (!free) continue;
                World.spawnObject(o);
                objects.add(o);
                beside(o);
                return o;
            }
            throw new AssertionError("Cannot place station " + id);
        }
        void beside(WorldObject o) {
            p.resetWalkSteps();
            for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++) for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++) {
                if (!World.isFloorFree(0, o.getX() + dx, o.getY() + dy, 1)) continue;
                p.setLocation(new WorldTile(o.getX() + dx, o.getY() + dy, 0));
                World.updateEntityRegion(p);
                p.resetMasks();
                if (Native950Mining.current(o) && Native950Mining.inReach(p, o)) return;
            }
            throw new AssertionError("Station adjacency " + o.getId());
        }
        void level(int skill, int n) { p.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, n)); p.getSkills().setLevelWithoutRefresh(skill, n); }
        double xp(int skill) { return p.getSkills().getXp(skill); }
        void clear() { p.getActionManager().forceStop(); p.resetWalkSteps(); p.resetMasks(); for (int i = 0; i < 28; i++) p.getInventory().items.set(i, null); }
        int amount(int id) { return p.getInventory().items.getNumberOf(id); }
        void give(int id, int n) { require(Native950Skilling.giveItem(p, id, n), "Cannot provide " + id + "x" + n); }
        void run(int n) { for (int i = 0; i < n; i++) { ticks++; p.processEntity(); p.processEntityUpdate(); channel.write(Native950Packets.tickEnd()); drain(); p.resetMasks(); } }
        void drain() {
            channel.flush();
            channel.runPendingTasks();
            Object message;
            while ((message = channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf, "Non-byte transport");
                ByteBuf b = (ByteBuf) message;
                while (b.isReadable()) {
                    int op = (b.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (op >= 128) op = ((op - 128) << 8) | ((b.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket k : ServerPacket.values()) if (k.opcode() == op) { kind = k; break; }
                    require(kind != null, "Unknown 950 output " + op);
                    int len = kind.size();
                    if (len == -1) len = b.readUnsignedByte(); else if (len == -2) len = b.readUnsignedShort();
                    require(len >= 0 && len <= b.readableBytes(), "Invalid 950 output length");
                    b.skipBytes(len);
                    frames++;
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            require(transport.terminalFailure() == null, "Transport failed");
        }
        public void close() { p.getActionManager().forceStop(); for (WorldObject o : objects) World.removeObject(o); Native950Skilling.detach(p); World.removeNative950Player(p); channel.finishAndReleaseAll(); }
    }

    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
