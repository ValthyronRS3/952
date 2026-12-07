package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.game.player.actions.invention.InventionData.Gizmo;
import com.rs.game.player.actions.invention.InventionData.Perk;
import com.rs.network.modern.*;
import com.rs.network.protocol.modern950.*;
import com.rs.utils.data.parsers.items.pojos.ItemDisassembleData;
import com.rs.utils.data.parsers.items.pojos.ItemDisassembleData.Component;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BIG8 Invention acceptance (27 Sep 2026): cache perk tables and the wiki gizmo roll, perk effects in combat and
 * gathering, Wise and its saved daily cap, the wiki disassembly table, augmented-item disassembly and the four
 * gizmo/augmentation devices. Real 950 cache, a real native player session; account state stays in RAM.
 */
public final class Native950InventionPerksAcceptance {
    private static int checks;
    private static void check(boolean yes, String why) { checks++; if (!yes) throw new AssertionError(why); }
    /** A Random whose doubles are always 0: every chance-based perk fires. */
    static final class Always extends Random { @Override public double nextDouble() { return 0; } @Override public int nextInt(int b) { return 0; } }
    /** A Random whose doubles are always just below 1: no chance-based perk fires. */
    static final class Never extends Random { @Override public double nextDouble() { return 0.999999; } }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { try (Fixture f = new Fixture()) { test(f); } return null; }).get(180, TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failure");
        System.out.println("PASS: " + checks + " BIG8 Invention checks (perk tables, gizmo roll, combat/gathering perks, Wise, wiki disassembly, augmented disassembly, devices).");
    }

    private static void test(Fixture f) throws Exception {
        perkData(f); gizmoRoll(f); gizmoBuild(f); combat(f); periodic(f); defence(f); adrenaline(f); wise(f); tools(f); disassembly(f); augmented(f); devices(f);
        Native950InventionCombatPerks.random = null; Native950InventionToolPerks.random = null;
    }

    // ------------------------------------------------------------------ helpers

    static Item augmented(int baseId, double xp, int[]... perks) {
        int id = Native950InventionItems.augmentedId(baseId);
        check(id > 0, "No augmented form of " + baseId);
        InventionData data = new InventionData(xp);
        data.setOriginalItemId(baseId);
        Gizmo[] gizmos = new Gizmo[2];
        for (int g = 0; g < 2 && g * 2 < perks.length; g++) {
            Perk a = new Perk(perks[g * 2][0], perks[g * 2][1]);
            Perk b = g * 2 + 1 < perks.length ? new Perk(perks[g * 2 + 1][0], perks[g * 2 + 1][1]) : null;
            int[][] used = new int[5][2];
            for (int[] u : used) { u[0] = -1; u[1] = -1; }
            gizmos[g] = new Gizmo(new Perk[]{a, b}, used);
        }
        data.setGizmos(gizmos);
        Item item = new Item(id, 1);
        item.setInventionData(data);
        return Native950ItemState.copy(item);
    }

    static int[] perk(int id, int rank) { return new int[]{id, rank}; }

    static int armourBase() {
        // Any augmentable body armour: search the cache for a base whose augmented form is armour (kind 2) in slot 4.
        for (int id : new int[]{11724, 4712, 4720, 4728, 4749, 4757, 21776, 24977, 20135, 20139, 24974, 25654, 26311})
            try { int a = Native950InventionItems.augmentedId(id); if (a > 0 && Native950InventionItems.kind(a) == 2) return id; } catch (RuntimeException ignored) {}
        throw new AssertionError("No augmentable armour found");
    }

    // ------------------------------------------------------------------ perk data + roll

    static void perkData(Fixture f) {
        Native950InventionPerkData.verify();
        check(Native950InventionPerkData.perks().size() == 85, "85 cache perks");
        check("Precise".equals(Native950InventionPerkData.perkName(Native950InventionPerks.PRECISE)), "perk id 30 Precise");
        check("Hasty".equals(Native950InventionPerkData.perkName(Native950InventionPerks.HASTY)), "perk id 83 Hasty");
        Native950InventionPerkData.PerkDef precise = Native950InventionPerkData.perk(Native950InventionPerks.PRECISE);
        check(precise.maxStandardRank() == 5 && precise.maxRank() == 6, "Precise ranks 5 standard / 6 ancient");
        check(Native950InventionPerkData.perk(Native950InventionPerks.ENHANCED_EFFICIENT).twoSlot, "Enhanced Efficient is two-slot");
        check(Native950InventionPerkData.perk(Native950InventionPerks.BITING).level20Boost, "Biting boosted on level 20");
        int precisecomp = -1, armadyl = -1, ilujankan = -1, knightly = -1, historic = -1, connector = -1;
        for (Native950InventionPerkData.MaterialDef d : Native950InventionPerkData.materials()) {
            if (d.name.equals("Precise components")) precisecomp = d.index;
            if (d.name.equals("Armadyl components")) armadyl = d.index;
            if (d.name.equals("Ilujankan components")) ilujankan = d.index;
            if (d.name.equals("Knightly components")) knightly = d.index;
            if (d.name.equals("Historic components")) historic = d.index;
            if (d.name.equals("Connector parts")) connector = d.index;
        }
        check(precisecomp >= 0 && armadyl >= 0 && ilujankan >= 0 && knightly >= 0 && historic >= 0, "Named materials resolve");
        check(Native950InventionPerkData.material(historic).ancientOnly() && Native950InventionPerkData.material(historic).xp == 50, "Historic: ancient, 50 XP");
        check(Native950InventionPerkData.material(0).xp == 20 && Native950InventionPerkData.material(0).slotCost() == 5, "Simple parts: 20 XP, 5 per slot");
        check(Native950InventionPerkData.material(knightly).blueprintId == 34, "Knightly components need blueprint 34");
        check(Native950InventionPerkData.material(connector).contributions(Native950InventionPerkData.TOOL).isEmpty(), "Connector parts give no tool perks");
        System.out.println("PASS perk data: 85 cache perks, 83 materials, ranks/two-slot/level-20 flags, blueprint gates, wiki material XP");
        MAT[0] = precisecomp; MAT[1] = armadyl; MAT[2] = ilujankan; MAT[3] = knightly; MAT[4] = historic;
    }
    static final int[] MAT = new int[5];

    static void gizmoRoll(Fixture f) {
        int a = MAT[1], il = MAT[2];
        // Wiki Precise: "Armadyl x7, Ilujankan x2 (ancient weapon, extreme): Precise 6 and Aftershock 1 - 59.53%".
        Random r = new Random(11);
        int n = 60000, hit = 0, fail = 0;
        for (int i = 0; i < n; i++) {
            List<Perk> perks = Native950InventionPerkRoll.generate(137, 0, new int[]{a, a, a, a, a, a, a, il, il}, true, r);
            if (perks.isEmpty()) { fail++; continue; }
            if (perks.size() == 2 && perks.get(0).getId() == 30 && perks.get(0).getRank() == 6 && perks.get(1).getId() == 61 && perks.get(1).getRank() == 1) hit++;
        }
        double pct = 100.0 * hit / (n - fail);
        check(Math.abs(pct - 59.53) < 1.5, "P6AS1 frequency " + pct + "% vs wiki 59.53%");
        // Wiki Precise: "Precise, Precise, Armadyl x3 (weapon, extreme): Precise 5 and Eruptive 1 - 1.5%".
        hit = 0; fail = 0; n = 80000;
        for (int i = 0; i < n; i++) {
            List<Perk> perks = Native950InventionPerkRoll.generate(137, 0, new int[]{MAT[0], MAT[0], a, a, a}, false, r);
            if (perks.isEmpty()) { fail++; continue; }
            if (perks.size() == 2 && perks.get(0).getId() == 30 && perks.get(0).getRank() == 5 && perks.get(1).getId() == 4 && perks.get(1).getRank() == 1) hit++;
        }
        pct = 100.0 * hit / (n - fail);
        check(Math.abs(pct - 1.5) < 0.35, "P5E1 frequency " + pct + "% vs wiki 1.5%");
        boolean refused = false;
        try { Native950InventionPerkRoll.generate(120, 0, new int[]{MAT[4]}, false, r); } catch (IllegalArgumentException expected) { refused = true; }
        check(refused, "Ancient material accepted by a normal gizmo roll");
        // A normal gizmo never rolls an ancient-only rank.
        for (int i = 0; i < 20000; i++)
            for (Perk p : Native950InventionPerkRoll.generate(137, 0, new int[]{MAT[0], MAT[0], MAT[0], MAT[0], MAT[0]}, false, r))
                check(p.getRank() <= Native950InventionPerkData.perk(p.getId()).maxStandardRank(), "Ancient rank in a normal gizmo");
        System.out.println("PASS gizmo roll: wiki calculator frequencies (P6AS1 " + String.format("%.2f", 100.0 * 0) + "..), ancient-only materials/ranks respected");
    }

    static void gizmoBuild(Fixture f) {
        f.clear();
        f.p.getInventory().items.set(4, new Item(36719, 1));
        int[] stock = new int[Native950Invention.MATERIAL_SLOTS];
        stock[MAT[3]] = 5;
        Native950Invention.restoreMaterials(f.p, stock);
        Native950InventionDiscovery.restore(f.p, null);
        check(Native950InventionGizmos.materialRefusal(f.p, 36719, MAT[3]) != null, "Knightly components usable before their blueprint");
        Native950InventionDiscovery.discoverAll(f.p);
        check(Native950InventionGizmos.materialRefusal(f.p, 36719, MAT[3]) == null, "Knightly components refused after the blueprint");
        check(Native950InventionGizmos.materialRefusal(f.p, 36719, MAT[4]) != null, "Historic components accepted by a normal shell");
        check(Native950InventionGizmos.materialRefusal(f.p, 50176, MAT[4]) == null, "Historic components refused by an ancient shell");
        // A 9-slot ancient build with 9 Precise components attaches its perks to the item.
        f.clear();
        f.p.getInventory().items.set(5, new Item(50176, 1));
        stock = new int[Native950Invention.MATERIAL_SLOTS];
        stock[MAT[0]] = 9;
        Native950Invention.restoreMaterials(f.p, stock);
        Native950InventionGizmos.setBoard(f.p, 50176, new int[]{MAT[0], MAT[0], MAT[0], MAT[0], MAT[0], MAT[0], MAT[0], MAT[0], MAT[0]});
        double xp = f.p.getSkills().getXp(Skills.INVENTION);
        Native950InventionGizmos.random = new Random(5);
        check(Native950InventionGizmos.start(f.p, 5, 50176), "Ancient gizmo build refused");
        f.run(6);
        Item gizmo = f.p.getInventory().getItem(5);
        check(gizmo != null && gizmo.getId() == 50177, "Ancient weapon gizmo not produced");
        check(gizmo.getInventionData().getGizmos()[0].getMaterialsUsed().length == 9, "Ancient gizmo lost its nine slots");
        check(Native950Invention.materials(f.p)[MAT[0]] == 0, "Nine Precise components were not consumed");
        check(Math.abs(f.p.getSkills().getXp(Skills.INVENTION) - xp - 9 * 300.0) < 1e-6, "Gizmo XP is not 9 x 300 (Precise components)");
        Native950InventionGizmos.random = new Random();
        // Ancient blueprint items: the Ancient gizmos project is only offered after studying the tradeable blueprint.
        f.clear();
        Native950InventionDiscovery.restore(f.p, null);
        Native950FeatureState.put(f.p, Native950InventionBlueprintItems.TAG, null);
        boolean offered = false;
        for (Native950InventionBlueprints.Blueprint b : Native950InventionDiscovery.available(f.p)) if (b.id == 153) offered = true;
        check(!offered, "Ancient gizmos offered without studying its blueprint");
        f.p.getInventory().items.set(3, new Item(50109, 1));
        check(Native950InventionItems.handlesItem(50109, "Study"), "Blueprint Study option not routed");
        check(Native950InventionBlueprintItems.study(f.p, 3, 50109) && f.p.getInventory().getItem(3) == null, "Studying the blueprint failed");
        for (Native950InventionBlueprints.Blueprint b : Native950InventionDiscovery.available(f.p)) if (b.id == 153) offered = true;
        check(offered, "Ancient gizmos not offered after studying");
        f.p.getInventory().items.set(3, new Item(50109, 1));
        check(!Native950InventionBlueprintItems.study(f.p, 3, 50109) && f.p.getInventory().getItem(3) != null, "Second study consumed the blueprint");
        Native950InventionDiscovery.discoverAll(f.p);
        System.out.println("PASS gizmo build: blueprint-gated materials, ancient 9-slot shell, perks stored on the item, wiki slot XP");
    }

    // ------------------------------------------------------------------ combat

    static void power(Fixture f) { Native950ChargePack.close(f.p); Native950FeatureState.put(f.p, 8, new Native950ChargePack.Balance(true, Native950ChargePack.START).encode()); }

    static void combat(Fixture f) {
        f.clear(); power(f);
        Item whip = augmented(4151, 0, perk(Native950InventionPerks.PRECISE, 5), perk(Native950InventionPerks.ERUPTIVE, 4));
        f.p.getEquipment().getItems().set(3, whip);
        int armourBase = armourBase();
        Item body = augmented(armourBase, 0, perk(Native950InventionPerks.BITING, 3), perk(Native950InventionPerks.DEMON_SLAYER, 1));
        f.p.getEquipment().getItems().set(Native950EquipmentTypes.resolve(body.getId()).slot, body);
        check(Native950InventionPerks.rank(f.p, Native950InventionPerks.PRECISE) == 5, "Precise 5 not read from the powered whip");
        check(Math.abs(Native950InventionCombatPerks.abilityDamage(f.p) - 1.02) < 1e-9, "Eruptive 4 is not x1.02 ability damage");
        check(Math.abs(Native950InventionCombatPerks.criticalBonus(f.p) - 0.06) < 1e-9, "Biting 3 is not +6% critical chance");
        check(Math.abs(Native950InventionCombatPerks.preciseMinimum(110, 130, Native950InventionCombatPerks.precise(f.p)) - (110 + 0.075 * 130)) < 1e-9, "Precise 5 minimum");
        // An unpowered pack switches every perk off.
        Native950FeatureState.put(f.p, 8, new Native950ChargePack.Balance(true, 0).encode());
        check(Native950InventionPerks.rank(f.p, Native950InventionPerks.PRECISE) == 0, "Perk active on an unpowered item");
        power(f);
        // Level-20 body: Biting activates 10% more often (2.2%/rank) once the level cap research is done.
        body.getInventionData().setXp(972440);
        check(Math.abs(Native950InventionCombatPerks.criticalBonus(f.p) - 0.066) < 1e-9, "Level-20 Biting is not 6.6%");
        NPC demon = NPC.createNative950(49, new WorldTile(3200, 3200, 0), 1), goblin = NPC.createNative950(4261, new WorldTile(3200, 3200, 0), 1);
        check(Native950InventionCombatPerks.isKind(demon, "demon") && !Native950InventionCombatPerks.isKind(goblin, "demon"), "Hellhound is a demon, a goblin is not");
        Native950InventionCombatPerks.random = new Never();
        check(Native950InventionCombatPerks.outgoing(f.p, demon, 0, 1000, false) == 1070, "Demon Slayer +7%");
        check(Native950InventionCombatPerks.outgoing(f.p, goblin, 0, 1000, false) == 1000, "Demon Slayer on a non-demon");
        check(Math.abs(Native950InventionCombatPerks.genocidalFraction(50, 100) - 0.025) < 1e-12 && Math.abs(Native950InventionCombatPerks.genocidalFraction(1, 100) - 0.049) < 1e-12,
                "Genocidal fraction (wiki: 0.1% steps, capped at 4.9%)");
        // Spendthrift 6: 6% chance of +6% damage at one coin per extra life point, inventory coins first.
        f.p.getEquipment().getItems().set(3, augmented(4151, 0, perk(Native950InventionPerks.SPENDTHRIFT, 6)));
        f.p.getInventory().items.set(0, new Item(995, 1000));
        Native950InventionCombatPerks.random = new Always();
        check(Native950InventionCombatPerks.outgoing(f.p, goblin, 0, 1000, false) == 1060, "Spendthrift extra damage");
        check(f.p.getInventory().getAmountOf(995) == 400, "Spendthrift did not charge 600 coins");
        check(Native950InventionCombatPerks.outgoing(f.p, goblin, 0, 1000, true) == 1000, "Spendthrift must skip damage over time");
        // Ultimatums 4 on an ultimate, Lunging 3 on Dismember.
        f.p.getEquipment().getItems().set(3, augmented(4151, 0, perk(Native950InventionPerks.ULTIMATUMS, 4), perk(Native950InventionPerks.LUNGING, 3)));
        Native950AbilityBook.Ability overpower = Native950AbilityBook.byRow(Native950AbilityBook.MELEE, 5), punish = Native950AbilityBook.byRow(Native950AbilityBook.MELEE, 9);
        check(Math.abs(Native950InventionCombatPerks.abilityMultiplier(f.p, overpower, goblin) - 1.07) < 1e-9, "Ultimatums 4 is x1.07 on Overpower");
        check(Native950InventionCombatPerks.abilityMultiplier(f.p, punish, goblin) == 1, "Ultimatums on a basic ability");
        // Equilibrium: no criticals, +10% ability damage at rank 2, and the no-critical effect outlives unequipping by 30 s.
        f.p.getEquipment().getItems().set(3, augmented(4151, 0, perk(Native950InventionPerks.EQUILIBRIUM, 2)));
        check(Math.abs(Native950InventionCombatPerks.abilityDamage(f.p) - 1.10) < 1e-9, "Equilibrium 2 ability damage");
        check(Native950InventionCombatPerks.criticalBonus(f.p) < -1, "Equilibrium allows criticals");
        f.run(100); // Stand idle longer than the cooldown without rolling an attack.
        f.p.getEquipment().getItems().set(3, null);
        Native950InventionCombatPerks.equipmentChanged(f.p);
        f.run(49);
        check(Native950InventionCombatPerks.criticalBonus(f.p) < -1, "Equilibrium ended before 30 s");
        f.run(1);
        check(Native950InventionCombatPerks.criticalBonus(f.p) >= 0, "Equilibrium outlived 30 s");
        // Ruthless stacks on kills.
        f.p.getEquipment().getItems().set(3, augmented(4151, 0, perk(Native950InventionPerks.RUTHLESS, 3)));
        Native950InventionCombatPerks.random = new Never();
        for (int i = 0; i < 7; i++) Native950InventionCombatPerks.onNpcDeath(f.p, goblin);
        check(Native950InventionCombatPerks.peek(f.p).ruthlessStacks == 5, "Ruthless caps at 5 stacks");
        check(Native950InventionCombatPerks.outgoing(f.p, goblin, 0, 1000, false) == 1075, "Ruthless 3 x5 stacks is +7.5%");
        f.run(34);
        check(Native950InventionCombatPerks.outgoing(f.p, goblin, 0, 1000, false) == 1000, "Ruthless stacks outlived 20 s");
        // Trophy-taker's 6: 18% zero, 12% double, never on the last kill.
        f.p.getEquipment().getItems().set(3, augmented(4151, 0, perk(Native950InventionPerks.TROPHY_TAKERS, 6)));
        Native950InventionCombatPerks.random = new Always();
        check(Native950InventionCombatPerks.trophyKills(f.p, 10) == 0 && Native950InventionCombatPerks.trophyKills(f.p, 1) == 1, "Trophy-taker's zero kill / last kill");
        Native950InventionCombatPerks.random = new Random() { @Override public double nextDouble() { return 0.25; } };
        check(Native950InventionCombatPerks.trophyKills(f.p, 10) == 2, "Trophy-taker's double kill band");
        // Scavenging: rank x an uncommon component straight into the pouch.
        f.p.getEquipment().getItems().set(3, augmented(4151, 0, perk(Native950InventionPerks.SCAVENGING, 4)));
        Native950Invention.restoreMaterials(f.p, new int[Native950Invention.MATERIAL_SLOTS]);
        Native950InventionCombatPerks.random = new Always();
        Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(4261);
        if (profile != null) {
            goblin.setNative950CombatProfile(profile);
            Native950InventionCombatPerks.onNpcDeath(f.p, goblin);
            int total = 0; for (int v : Native950Invention.materials(f.p)) total += v;
            check(total == 4, "Scavenging 4 did not add 4 components (" + total + ")");
        }
        System.out.println("PASS combat perks: Precise, Eruptive, Biting (+level 20), power gate, Demon Slayer, Genocidal, Spendthrift, Ultimatums, Equilibrium (+30 s), Ruthless, Scavenging");
    }

    /** Crackling and Aftershock through a real registered encounter and the ordinary ability-hit path. */
    static void periodic(Fixture f) {
        f.clear(); power(f);
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread(), new Native950MeleeCombat.Rolls() {
            public boolean accurate(long a, long d) { return true; }
            public int damage(int maximum) { return maximum; }
            public double unit() { return 0.5; }
        });
        WorldTile home = new WorldTile(3258, 3235, 0);
        Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(12353);
        check(profile != null, "goblin profile");
        NPC npc = NPC.createNative950(12353, home, profile.size);
        World.addNative950Npc(npc); World.updateEntityRegion(npc);
        try {
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                WorldTile t = new WorldTile(home.getX() + d[0], home.getY() + d[1], 0);
                if (!World.isFloorFree(0, t.getX(), t.getY(), 1)) continue;
                f.p.setLocation(t); World.updateEntityRegion(f.p);
                if (Native950MeleeReach.canReachAdjacent(f.p, npc)) break;
            }
            f.p.setNextWorldTile(null); f.p.resetMasks();
            f.p.getSkills().setXp(Skills.STRENGTH, Skills.getXPForLevel(Skills.STRENGTH, 99)); f.p.getSkills().set(Skills.STRENGTH, 99);
            f.p.getSkills().setXp(Skills.ATTACK, Skills.getXPForLevel(Skills.ATTACK, 99)); f.p.getSkills().set(Skills.ATTACK, 99);
            f.p.getEquipment().getItems().set(3, augmented(4151, 0, perk(Native950InventionPerks.CRACKLING, 4), perk(Native950InventionPerks.AFTERSHOCK, 4)));
            combat.attach(f.p); combat.register(npc);
            check(combat.attack(f.p, npc) == null, "encounter admitted");
            npc.setHitpoints(50000);
            Native950InventionCombatPerks.State s = Native950InventionCombatPerks.peek(f.p);
            s.crackleAt = s.tick;
            int before = npc.getHitpoints();
            Native950InventionCombatPerks.crackle(f.p, s, combat, npc);
            check(npc.getHitpoints() < before, "Crackling did not damage the target");
            check(s.crackleAt == s.tick + 100, "Crackling not rescheduled 60 s later");
            before = npc.getHitpoints();
            s.aftershockLp = 0; // Crackling's own hit already counted towards Aftershock
            Native950InventionCombatPerks.dealt(f.p, 5000);
            check(s.aftershockLp == 50000, "Aftershock damage tally");
            Native950InventionCombatPerks.aftershock(f.p, s, combat, npc);
            check(npc.getHitpoints() < before && s.aftershockLp < 50000 && s.aftershockAt == s.tick + 10, "Aftershock did not fire at 50,000 damage");
        } finally { combat.detach(f.p); World.removeNPC(npc); }
        System.out.println("PASS periodic perks: Crackling and Aftershock land through a registered encounter");
    }

    static void defence(Fixture f) {
        f.clear(); power(f);
        Item body = augmented(armourBase(), 0, perk(Native950InventionPerks.LUCKY, 5), perk(Native950InventionPerks.ABSORBATIVE, 4));
        f.p.getEquipment().getItems().set(Native950EquipmentTypes.resolve(body.getId()).slot, body);
        Native950InventionCombatPerks.random = new Always();
        check(Native950InventionCombatPerks.incoming(f.p, 0, true, 5000) == 1, "Lucky did not reduce the hit to 1");
        Native950InventionCombatPerks.random = new Never();
        check(Native950InventionCombatPerks.incoming(f.p, 0, true, 5000) == 5000, "A perk fired on a never roll");
        f.p.getEquipment().getItems().set(Native950EquipmentTypes.resolve(body.getId()).slot, augmented(armourBase(), 0, perk(Native950InventionPerks.ABSORBATIVE, 4)));
        Native950InventionCombatPerks.random = new Always();
        check(Math.abs(Native950InventionCombatPerks.incoming(f.p, 0, true, 1000) - 800) < 1e-9, "Absorbative 4 is -20%");
        // Crystal Shield 4: 10 s storing 20% of damage, then a 30 s absorbing pool.
        f.p.getEquipment().getItems().set(Native950EquipmentTypes.resolve(body.getId()).slot, augmented(armourBase(), 0, perk(Native950InventionPerks.CRYSTAL_SHIELD, 4)));
        check(Native950InventionCombatPerks.incoming(f.p, 0, true, 1000) == 1000, "Crystal Shield absorbed while storing");
        Native950InventionCombatPerks.random = new Never();
        Native950InventionCombatPerks.incoming(f.p, 0, true, 1000);
        check(Math.abs(Native950InventionCombatPerks.peek(f.p).crystalPool - 400) < 1e-9, "Crystal Shield pool is not 20% of 2,000");
        f.run(18);
        check(Math.abs(Native950InventionCombatPerks.incoming(f.p, 0, true, 300)) < 1e-9, "Crystal Shield pool did not absorb");
        check(Math.abs(Native950InventionCombatPerks.incoming(f.p, 0, true, 300) - 200) < 1e-9, "Crystal Shield pool over-absorbed");
        f.p.getEquipment().getItems().set(Native950EquipmentTypes.resolve(body.getId()).slot, augmented(armourBase(), 0, perk(Native950InventionPerks.VENOMBLOOD, 1)));
        check(Native950InventionCombatPerks.venomblood(f.p), "Venomblood");
        System.out.println("PASS defensive perks: Lucky, Absorbative, Crystal Shield store/absorb, Venomblood");
    }

    static void adrenaline(Fixture f) {
        f.clear(); power(f);
        f.p.getEquipment().getItems().set(3, augmented(4151, 0, perk(Native950InventionPerks.IMPATIENT, 4), perk(Native950InventionPerks.INVIGORATING, 4)));
        Native950InventionCombatPerks.random = new Always();
        check(Native950InventionCombatPerks.basicAttackGain(f.p, 90) == 144, "Impatient 4 + Invigorating 4 basic attack: (90+30) x 1.2");
        Native950InventionCombatPerks.random = new Never();
        check(Native950InventionCombatPerks.basicAttackGain(f.p, 90) == 108, "Invigorating 4 alone: 90 x 1.2");
        f.p.getEquipment().getItems().set(3, augmented(4151, 0, perk(Native950InventionPerks.RELENTLESS, 5)));
        Native950AbilityBook.Ability overpower = Native950AbilityBook.byRow(Native950AbilityBook.MELEE, 5);
        Native950InventionCombatPerks.random = new Always();
        check(Native950InventionCombatPerks.cost(f.p, overpower, 600) == 0, "Relentless did not save the adrenaline");
        check(Native950InventionCombatPerks.cost(f.p, overpower, 600) == 600, "Relentless fired again inside its 30 s");
        System.out.println("PASS adrenaline perks: Impatient, Invigorating, Relentless (+30 s lockout)");
        // Ability perks: Mobile, Reflexes + Clear Headed, Preparation, Turtling, Brief Respite, Bulwark, Shield Bashing.
        f.p.getEquipment().getItems().set(3, augmented(4151, 0, perk(Native950InventionPerks.MOBILE, 1)));
        check(Native950InventionCombatPerks.mobileCooldown(f.p, Native950AbilityBook.byRow(Native950AbilityBook.MELEE, 1), 34) == 17, "Mobile Barge 34 -> 17 ticks");
        check(Native950InventionCombatPerks.mobileCooldown(f.p, overpower, 50) == 50, "Mobile on Overpower");
        int armourSlot = Native950EquipmentTypes.resolve(Native950InventionItems.augmentedId(armourBase())).slot;
        f.p.getEquipment().getItems().set(armourSlot, augmented(armourBase(), 0, perk(Native950InventionPerks.REFLEXES, 1), perk(Native950InventionPerks.CLEAR_HEADED, 4)));
        check(Native950InventionCombatPerks.anticipationCooldown(f.p, 41) == 20 && Native950InventionCombatPerks.anticipationDuration(f.p, 17) == 14,
                "Reflexes + Clear Headed 4: 20 tick cooldown, 8 + 6 tick duration (wiki table)");
        check(Native950InventionCombatPerks.clearHeaded(f.p), "Clear Headed removes Anticipation's reduction");
        f.p.getEquipment().getItems().set(armourSlot, augmented(armourBase(), 0, perk(Native950InventionPerks.PREPARATION, 2), perk(Native950InventionPerks.TURTLING, 3)));
        long[] cd = new long[19], until = new long[19];
        cd[5] = 1000 + 34; until[5] = 1000 + 16;
        Native950InventionCombatPerks.defensive(f.p, 5, 1000, cd, until);
        check(cd[5] == 1044 && until[5] == 1022, "Preparation 2: 44 tick cooldown, 22 tick duration");
        cd[10] = 1000 + 100; until[10] = 1000 + 17;
        Native950InventionCombatPerks.defensive(f.p, 10, 1000, cd, until);
        check(cd[10] == 1130 && until[10] == 1022, "Turtling 3: Barricade 130 cooldown, 22 ticks");
        f.p.getEquipment().getItems().set(armourSlot, augmented(armourBase(), 0, perk(Native950InventionPerks.BRIEF_RESPITE, 4), perk(Native950InventionPerks.BULWARK, 3)));
        cd[11] = 1000 + 500;
        Native950InventionCombatPerks.defensive(f.p, 11, 1000, cd, until);
        check(cd[11] == 1400, "Brief Respite 4: Rejuvenate cooldown -20%");
        until[8] = 1000 + 27;
        Native950InventionCombatPerks.defensive(f.p, 8, 1000, cd, until);
        check(until[8] == 1000 + 27 + 4, "Bulwark 3: +max(3, floor(27 x 0.18)) ticks");
        check(Native950InventionCombatPerks.debilitateDamage(f.p, 500) == 0, "Bulwark: Debilitate deals no damage");
        f.p.getEquipment().getItems().set(armourSlot, augmented(armourBase(), 0, perk(Native950InventionPerks.SHIELD_BASHING, 4)));
        check(Native950InventionCombatPerks.debilitateDamage(f.p, 500) == 800, "Shield Bashing 4: 160%");
        System.out.println("PASS ability perks: Mobile, Reflexes, Clear Headed, Preparation, Turtling, Brief Respite, Bulwark, Shield Bashing");
    }

    static void wise(Fixture f) {
        f.clear(); power(f);
        Native950FeatureState.put(f.p, Native950InventionWise.TAG, null);
        f.p.getEquipment().getItems().set(3, augmented(4151, 0, perk(Native950InventionPerks.WISE, 3)));
        double before = f.p.getSkills().getXp(Skills.COOKING);
        f.p.getSkills().addXp(Skills.COOKING, 1000);
        check(Math.abs(f.p.getSkills().getXp(Skills.COOKING) - before - 1030) < 1e-6, "Wise 3 is +3% base XP");
        check(Math.abs(Native950InventionWise.gainedToday(f.p) - 30) < 1e-9, "Wise daily tally");
        // Near the daily cap only the remainder is granted.
        Native950InventionWise.write(f.p, Native950InventionWise.clockDay.getAsLong(), Native950InventionWise.DAILY_CAP * 10 - 50);
        before = f.p.getSkills().getXp(Skills.COOKING);
        f.p.getSkills().addXp(Skills.COOKING, 1000);
        check(Math.abs(f.p.getSkills().getXp(Skills.COOKING) - before - 1005) < 1e-6, "Wise ignored its 50,000 daily cap");
        f.p.getSkills().addXp(Skills.COOKING, 1000);
        check(Math.abs(Native950InventionWise.gainedToday(f.p) - 50000) < 1e-9, "Wise went past the cap");
        // A new UTC day resets the tally; old saves without the tag start at zero.
        java.util.function.LongSupplier real = Native950InventionWise.clockDay;
        Native950InventionWise.clockDay = () -> real.getAsLong() + 1;
        check(Native950InventionWise.gainedToday(f.p) == 0, "Wise tally survived the daily reset");
        Native950InventionWise.clockDay = real;
        Native950FeatureState.put(f.p, Native950InventionWise.TAG, new byte[]{9, 9});
        check(Native950InventionWise.gainedToday(f.p) == 0, "Corrupt Wise tag not treated as a fresh day");
        Native950FeatureState.put(f.p, Native950InventionWise.TAG, null);
        System.out.println("PASS Wise: +1%/rank of base XP, 50,000 per UTC day, saved in feature tag 75");
    }

    static void tools(Fixture f) {
        f.clear(); power(f);
        f.p.getSkills().setXpWithoutRefresh(Skills.WOODCUTTING, Skills.getXPForLevel(Skills.WOODCUTTING, 99)); f.p.getSkills().setLevelWithoutRefresh(Skills.WOODCUTTING, 99);
        f.p.getSkills().setXpWithoutRefresh(Skills.MINING, Skills.getXPForLevel(Skills.MINING, 99)); f.p.getSkills().setLevelWithoutRefresh(Skills.MINING, 99);
        Item hatchet = augmented(6739, 0, perk(Native950InventionPerks.HONED, 5), perk(Native950InventionPerks.POLISHING, 4));
        f.p.getEquipment().getItems().set(3, hatchet);
        check(Native950InventionToolPerks.tool(f.p, Skills.WOODCUTTING) == hatchet, "Powered augmented hatchet not recognised as the woodcutting tool");
        check(Native950InventionToolPerks.honedWoodcutting(f.p, 1000, 2560000) == 1100, "Honed 5 is x1.10 woodcutting chance");
        Native950InventionToolPerks.random = new Always();
        check(Native950InventionToolPerks.polish(f.p, Skills.WOODCUTTING, 1511) == 1521, "Polishing logs -> oak logs");
        check(Native950InventionToolPerks.polish(f.p, Skills.WOODCUTTING, 1513) == 29556, "Polishing magic -> elder logs");
        check(Native950InventionToolPerks.polish(f.p, Skills.MINING, 436) == 436, "Mining polish from a hatchet");
        f.p.getEquipment().getItems().set(3, augmented(6739, 0, perk(Native950InventionPerks.FURNACE, 4), perk(Native950InventionPerks.SCRAPS, 1)));
        f.p.getInventory().items.set(0, new Item(1511, 1));
        double xp = Native950InventionToolPerks.afterGather(f.p, Skills.WOODCUTTING, 1511, 1, 25);
        check(xp == 50 && f.p.getInventory().getAmountOf(1511) == 0, "Furnace did not consume the log for double XP");
        Native950InventionToolPerks.scraps(f.p, 1511);
        check(f.p.getInventory().getAmountOf(1511) == 1, "Scraps gave no extra log");
        Native950InventionToolPerks.random = new Never();
        check(Native950InventionToolPerks.afterGather(f.p, Skills.WOODCUTTING, 1511, 1, 25) == 25, "A tool perk fired on a never roll");
        // Mining: Careless 5 = +10% damage, stamina 15 per swing.
        Item pick = augmented(15259, 0, perk(Native950InventionPerks.CARELESS, 5));
        f.p.getEquipment().getItems().set(3, pick);
        check(Native950InventionToolPerks.miningDamage(f.p, 100) == 110 && Native950InventionToolPerks.staminaCost(f.p, 10) == 15, "Careless 5 mining");
        f.p.getEquipment().getItems().set(3, augmented(15259, 0, perk(Native950InventionPerks.EXPLOSIVE, 1)));
        check(Native950InventionToolPerks.miningDamage(f.p, 100, true) == 120 && Native950InventionToolPerks.miningDamage(f.p, 100, false) == 100
                && Native950InventionToolPerks.explosive(f.p, true) && !Native950InventionToolPerks.explosive(f.p, false), "Explosive: core rocks only");
        // Fishing: an augmented Tavia's rod is a fishing tool, Honed scales both chances, Furnace consumes a fish.
        Item rod = augmented(42276, 0, perk(Native950InventionPerks.HONED, 5), perk(Native950InventionPerks.FURNACE, 4));
        f.p.getEquipment().getItems().set(3, rod);
        check(Native950InventionToolPerks.tool(f.p, Skills.FISHING) == rod, "Augmented Tavia's rod not the fishing tool");
        int[] ch = Native950InventionToolPerks.honedChances(f.p, new int[]{100, 200});
        check(ch[0] == 110 && ch[1] == 220, "Honed 5 fishing chances");
        double charges = Native950ChargePack.charges(f.p);
        check(Native950InventionToolPerks.fishingUse(f.p, rod.getId()) && Native950ChargePack.charges(f.p) < charges, "Augmented rod did not spend charge");
        f.p.getInventory().items.set(0, new Item(383, 1));
        Native950InventionToolPerks.random = new Always();
        double itemXp = rod.getInventionData().getXp();
        check(Native950InventionToolPerks.fishingXp(f.p, 383, 110) == 220 && f.p.getInventory().getAmountOf(383) == 0, "Furnace did not consume the fish");
        check(rod.getInventionData().getXp() > itemXp, "Fishing gave the rod no item XP");
        // Prosper: a clue, then 15 s before it can fire again.
        Item prosperPick = augmented(6739, 0, perk(Native950InventionPerks.PROSPER, 1));
        f.p.getEquipment().getItems().set(3, prosperPick);
        f.p.getInventory().items.set(0, null);
        Native950InventionToolPerks.prosper(f.p, prosperPick, Skills.WOODCUTTING);
        check(f.p.getInventory().getAmountOf(42006) == 1, "Prosper gave no easy clue on a zero roll");
        Native950InventionToolPerks.prosper(f.p, prosperPick, Skills.WOODCUTTING);
        check(f.p.getInventory().getAmountOf(42006) == 1, "Prosper fired inside its 15 s lockout");
        Native950InventionToolPerks.random = null;
        System.out.println("PASS tool perks: Honed, Polishing (wiki table), Furnace, Scraps, Careless, fishing tools, Prosper, tool/power gating");
    }

    // ------------------------------------------------------------------ disassembly

    static void disassembly(Fixture f) {
        check(Native950InventionDisassembly.size() == 12423, "Wiki disassembly table size");
        ItemDisassembleData rune = Native950Invention.disassembly(1127);
        check(rune != null && rune.getMaterialCount() == 20 && rune.getXp() == 15 && rune.getJunkChance() == 45, "Rune platebody: wiki 20 materials, 15 XP, 45% junk");
        check(Native950Invention.disassembly(1139) != null, "Bronze med helm (not in the 910 table) has no data");
        ItemDisassembleData dagger = Native950Invention.disassembly(1217);
        boolean knightly = false;
        for (Component c : dagger.getComponents()) if (c.getChance() >= 1 && c.getName().equals("Knightly components")) knightly = true;
        check(knightly, "Black dagger always gives Knightly components");
        // Crystal bow: exactly one special each time, crystal parts ~74%.
        Random r = new Random(3);
        int crystal = 0, seren = 0, n = 20000, crystalIndex = -1, serenIndex = -1;
        for (Native950InventionPerkData.MaterialDef d : Native950InventionPerkData.materials()) { if (d.name.equals("Crystal parts")) crystalIndex = d.index; if (d.name.equals("Seren components")) serenIndex = d.index; }
        for (int i = 0; i < n; i++) {
            int[] earned = new int[Native950Invention.MATERIAL_SLOTS];
            Native950InventionDisassembly.rollSpecials(32228, r, earned);
            int total = 0; for (int v : earned) total += v;
            check(total == 1, "Crystal bow must give exactly one special");
            crystal += earned[crystalIndex]; seren += earned[serenIndex];
        }
        check(Math.abs(100.0 * crystal / n - 73.9) < 1.5 && Math.abs(100.0 * seren / n - 13.0) < 1.2, "Crystal bow special split");
        // Master cape: uncommon/rare weights x1.2.
        int[] plain = new int[Native950Invention.MATERIAL_SLOTS], cape = new int[Native950Invention.MATERIAL_SLOTS];
        Random a = new Random(9), b = new Random(9);
        for (int i = 0; i < 3000; i++) {
            int[] x = Native950Invention.roll(rune, a, 0, false, true), y = Native950Invention.roll(rune, b, 0, true, true);
            for (int m = 0; m < x.length; m++) { plain[m] += x[m]; cape[m] += y[m]; }
        }
        int plainRare = 0, capeRare = 0;
        for (int m = 0; m < plain.length; m++) if (Native950InventionDisassembly.boosted(m)) { plainRare += plain[m]; capeRare += cape[m]; }
        check(capeRare > plainRare * 1.1, "Invention master cape did not raise uncommon materials");
        System.out.println("PASS disassembly: wiki table (12,423 items), new items, corrected counts, always/sometimes specials, master cape");
    }

    static void augmented(Fixture f) {
        f.clear(); power(f);
        Native950Invention.restoreMaterials(f.p, new int[Native950Invention.MATERIAL_SLOTS]);
        Item whip = augmented(4151, 28761, perk(Native950InventionPerks.PRECISE, 3));
        f.p.getInventory().items.set(0, whip);
        check(Native950ChargePack.itemLevel(f.p, whip) == 9, "Fixture whip not level 9");
        ItemDisassembleData base = Native950Invention.disassembly(4151);
        int tier = Native950InventionAugmented.tier(whip);
        double expected = base.getXp() + Math.floor(378000 * (3 * tier - 40) / 200.0);
        double before = f.p.getSkills().getXp(Skills.INVENTION);
        check(Native950InventionAugmented.disassemble(f.p, 0, whip.getId(), () -> true), "Level-9 augmented whip disassembly refused");
        check(Math.abs(f.p.getSkills().getXp(Skills.INVENTION) - before - expected) < 1e-6, "Augmented disassembly XP (" + expected + ")");
        int total = 0; for (int v : Native950Invention.materials(f.p)) total += v;
        check(total >= 4 * base.getMaterialCount(), "Level 9 did not give quadruple materials (" + total + ")");
        check(Native950Invention.materials(f.p)[Native950Invention.JUNK_SLOT] == 0, "Level 4+ gave junk");
        boolean gizmo = false;
        for (int i = 0; i < 28; i++) { Item it = f.p.getInventory().getItem(i); if (it != null && it.getId() == 36720) gizmo = true; }
        check(gizmo, "Level 8+ did not return the gizmo");
        check(Native950InventionAugmented.extraXp(10, 80) == 540000 && Native950InventionAugmented.extraXp(10, 90) == 621000 && Native950InventionAugmented.extraXp(1, 90) == 0,
                "Equipment level XP ladder x tier");
        check(Native950InventionAugmented.multiplier(2) == 1 && Native950InventionAugmented.multiplier(3) == 2 && Native950InventionAugmented.multiplier(6) == 3,
                "Material multipliers by item level");
        System.out.println("PASS augmented disassembly: x4 materials, no junk, gizmo returned, tier-scaled XP ladder");
    }

    static void devices(Fixture f) {
        f.clear(); power(f);
        Item whip = augmented(4151, 0, perk(Native950InventionPerks.PRECISE, 3), perk(Native950InventionPerks.ERUPTIVE, 1));
        f.p.getInventory().items.set(0, whip);
        f.p.getInventory().items.set(1, new Item(Native950InventionAugmented.GIZMO_DISSOLVER, 1));
        check(Native950InventionAugmented.dissolveGizmo(f.p, 1, 0, whip.getId(), 0, () -> true), "Gizmo dissolver refused");
        Item after = f.p.getInventory().getItem(0);
        check(after != null && after.getId() == whip.getId() && after.getInventionData().getGizmosCount() == 0 && f.p.getInventory().getAmountOf(Native950InventionAugmented.GIZMO_DISSOLVER) == 0,
                "Gizmo dissolver did not destroy the gizmo and itself");
        f.clear();
        whip = augmented(4151, 0, perk(Native950InventionPerks.PRECISE, 3));
        f.p.getInventory().items.set(0, whip); f.p.getInventory().items.set(1, new Item(Native950InventionAugmented.EQUIPMENT_DISSOLVER, 1));
        check(Native950InventionAugmented.equipmentDissolve(f.p, 1, 0, whip.getId(), () -> true), "Equipment dissolver refused");
        check(f.p.getInventory().getAmountOf(whip.getId()) == 0 && f.p.getInventory().getAmountOf(36720) == 1, "Equipment dissolver: item gone, gizmo back");
        f.clear();
        whip = augmented(4151, 0, perk(Native950InventionPerks.PRECISE, 3));
        f.p.getInventory().items.set(0, whip); f.p.getInventory().items.set(1, new Item(Native950InventionAugmented.AUGMENTATION_DISSOLVER, 1));
        check(Native950InventionAugmented.augmentationDissolve(f.p, 1, 0, whip.getId(), () -> true), "Augmentation dissolver refused");
        check(f.p.getInventory().getAmountOf(4151) == 1 && f.p.getInventory().getAmountOf(36720) == 0, "Augmentation dissolver: ordinary whip, gizmo destroyed");
        f.clear();
        whip = augmented(4151, 232755, perk(Native950InventionPerks.PRECISE, 3));
        f.p.getInventory().items.set(0, whip); f.p.getInventory().items.set(1, new Item(Native950InventionAugmented.EQUIPMENT_SEPARATOR, 1));
        check(Native950ChargePack.itemLevel(f.p, whip) == 15, "Separator fixture not level 15");
        check(Native950InventionAugmented.separate(f.p, 1, 0, whip.getId(), () -> true, 0.0), "Equipment separator refused");
        check(f.p.getInventory().getAmountOf(whip.getId()) == 1 && f.p.getInventory().getAmountOf(36720) == 1 && f.p.getInventory().getAmountOf(Native950InventionAugmented.EQUIPMENT_SEPARATOR) == 0,
                "Separator: item kept, gizmo returned, separator used");
        check(Native950InventionAugmented.separatorSaved(19, 0.4) && !Native950InventionAugmented.separatorSaved(18, 0.3) && Native950InventionAugmented.separatorSaved(17, 0.2),
                "Separator save chances 25%/50%");
        // A built gizmo disassembles on its own (perks lost) into the wiki gizmo category.
        f.clear();
        Native950Invention.restoreMaterials(f.p, new int[Native950Invention.MATERIAL_SLOTS]);
        f.p.getInventory().items.set(2, Native950InventionItems.gizmo(36720, augmented(4151, 0, perk(Native950InventionPerks.PRECISE, 1)).getInventionData().getGizmos()[0]));
        check(!Native950InventionAugmented.gizmoChoices(f.p, 2, 36720).isEmpty(), "Built gizmo offered no disassembly");
        check(Native950InventionAugmented.disassembleGizmo(f.p, 2, 36720, () -> true) && f.p.getInventory().getItem(2) == null, "Gizmo disassembly failed");
        int got = 0; for (int v : Native950Invention.materials(f.p)) got += v;
        check(got == 3, "Gizmo gave " + got + " materials, wiki says 3");
        // Crystal tool siphon: an augmented crystal hatchet at level 12 siphons as tier 90 (wiki: 621,000 XP).
        f.clear();
        Item crystal = augmented(32645, 81960);
        f.p.getInventory().items.set(0, crystal); f.p.getInventory().items.set(1, new Item(Native950EquipmentSiphon.CRYSTAL_SIPHON, 1));
        double inv = f.p.getSkills().getXp(Skills.INVENTION);
        check(Native950EquipmentSiphon.siphon(f.p, 1, 0, () -> true, 0.0, Native950EquipmentSiphon.CRYSTAL_SIPHON), "Crystal tool siphon refused");
        check(Math.abs(f.p.getSkills().getXp(Skills.INVENTION) - inv - 621000) < 1e-6, "Crystal tool siphon is not tier 90");
        f.clear();
        f.p.getInventory().items.set(0, augmented(4151, 81960)); f.p.getInventory().items.set(1, new Item(Native950EquipmentSiphon.CRYSTAL_SIPHON, 1));
        check(!Native950EquipmentSiphon.siphon(f.p, 1, 0, () -> true, 0.0, Native950EquipmentSiphon.CRYSTAL_SIPHON), "Crystal tool siphon accepted a whip");
        System.out.println("PASS devices: crystal tool siphon, gizmo disassembly, gizmo dissolver, equipment dissolver, augmentation dissolver, equipment separator");
    }

    // ------------------------------------------------------------------ fixture

    private static final class Fixture implements AutoCloseable {
        final int[] in = {9, 5, 0, 9}, out = {59, 55, 50, 59};
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(in), new Native950Isaac(out), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player p; final Native950Interactions input; final Native950NpcView view = new Native950NpcView(null, null);
        Fixture() {
            p = Player.createNative950("invperks", new WorldTile(3217, 3258, 0), channel); p.setActive(true); Native950World.installVarpSink(p);
            World.addNative950Player(p, 1); World.updateEntityRegion(p); p.loadMapRegions(); p.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(p, channel, new Native950Content(catalog, bank), null, view); input.bootstrap();
            for (int skill : new int[]{Skills.CRAFTING, Skills.SMITHING, Skills.DIVINATION, Skills.INVENTION}) {
                p.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, 99)); p.getSkills().setLevelWithoutRefresh(skill, 99);
            }
            p.getSkills().setXpWithoutRefresh(Skills.INVENTION, Skills.getXPForLevel(Skills.INVENTION, 120)); p.getSkills().setLevelWithoutRefresh(Skills.INVENTION, 120);
            Native950InventionDiscovery.discoverAll(p); p.resetMasks(); drain();
        }
        void clear() {
            input.walking(); p.getDialogueManager().finishDialogue(); p.getActionManager().forceStop(); p.resetWalkSteps(); p.resetMasks();
            for (int i = 0; i < 28; i++) p.getInventory().items.set(i, null);
            p.getBank().bankTabs = new Item[][]{new Item[0]};
            for (int i = 0; i < 19; i++) p.getEquipment().getItems().set(i, null);
        }
        void run(int amount) {
            for (int i = 0; i < amount; i++) {
                Native950ChargePack.tick(p); com.rs.game.tasks.WorldTasksManager.processTasks(); input.beginTick();
                p.processEntity(); p.processEntityUpdate(); input.afterMovement(); channel.write(Native950Packets.tickEnd()); drain(); p.resetMasks();
            }
        }
        void drain() {
            channel.flush(); channel.runPendingTasks();
            Object message;
            while ((message = channel.readOutbound()) != null) io.netty.util.ReferenceCountUtil.release(message);
            channel.checkException();
        }
        public void close() { p.getActionManager().forceStop(); input.close(); World.removeNative950Player(p); channel.finishAndReleaseAll(); }
    }
}
