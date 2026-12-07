package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;

import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS15 Smithing (RS3 wiki fetched 4 Oct 2026). Real encrypted object clicks and interface-37 buttons through
 * {@link Native950QuestTestFixture}:
 * <ol>
 *   <li>the Tri-Anvil (Dorgesh-Kaan), Fremennik Anvil and Kethsian anvil are ordinary anvils (wiki Tri-Anvil: "functionally
 *       identical to a standard anvil") - on master they do nothing;</li>
 *   <li>the special products of the Smithing interface: dart tips, blurite (The Knight's Sword gate, native), obsidian armour,
 *       tuned bane (revenant alternatives), spears/hastae on the Barbarian anvil only, and the instant anvil rows (godsword blade,
 *       dragon sq shield, dragonfire shield, spirit shields with 90 Prayer, malevolent armour);</li>
 *   <li>blurite and obsidian bars at a furnace.</li>
 * </ol>
 * Fails on master: none of these rows or stations exist there.
 */
public final class Native950SmithingSkills15Acceptance {
    static int checks;
    static void check(boolean ok, String what) { checks++; if (!ok) throw new AssertionError(what); }

    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int[] inputs = {0};
        Native950World.getInstance().execute(() -> { Native950Smithing.verifyCacheBindings(); inputs[0] = run(); return null; }).get(900, TimeUnit.SECONDS);
        System.out.println("PASS SKILLS15 smithing special products and stations: " + checks + " checks, " + inputs[0] + " encrypted inputs");
        System.exit(0);
    }

    static Native950ForgeUi ui(Native950QuestTestFixture f) throws Exception {
        java.lang.reflect.Field fld = Native950Interactions.class.getDeclaredField("forgeUi"); fld.setAccessible(true); return (Native950ForgeUi) fld.get(f.input);
    }
    static void select(Native950QuestTestFixture f, int id, boolean smelt) throws Exception {
        int[] p = Native950ForgeUi.pathForProduct(id, smelt); check(p != null, "Forge UI path for " + id);
        int[] m = Native950ForgeUi.materialPath(p[0], smelt);
        f.button(37, m[0], 1, m[1], m[2]); f.button(37, p[1], 1, p[2], p[3]);
        check(ui(f).selectedProduct() == id, "Native interface 37 selects product " + id + " (selected " + ui(f).selectedProduct() + ")");
    }
    static void open(Native950QuestTestFixture f, WorldObject o, int option) throws Exception {
        f.input.walking(); f.approach(o); f.run(2); f.objectClick(o, option, o.getId()); f.run(3);
    }
    static WorldObject map(int id, int x, int y, int plane) {
        WorldTile t = new WorldTile(x, y, plane); World.getRegion(t.getRegionId(), true);
        for (int slot = 0; slot < 4; slot++) { WorldObject o = World.getRegion(t.getRegionId()).getObjectWithSlot(plane, x & 63, y & 63, slot); if (o != null && o.getId() == id) return o; }
        throw new AssertionError("Missing map object " + id + " at " + x + "," + y + "," + plane);
    }
    static double rate(Native950QuestTestFixture f) {
        double before = f.player.getSkills().getXp(Skills.SMITHING); f.player.getSkills().addXp(Skills.SMITHING, 100);
        return (f.player.getSkills().getXp(Skills.SMITHING) - before) / 100;
    }
    static void work(Native950QuestTestFixture f, int bound) { while (f.player.getActionManager().hasSkillWorking() && bound-- > 0) f.run(1); check(bound > 0, "Action did not finish"); }
    static boolean near(double a, double b) { return Math.abs(a - b) < 0.05; }

    static int run() throws Exception {
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("smith15", new WorldTile(2709, 5272, 0))) {
            f.level(Skills.SMITHING, 99); f.level(Skills.FIREMAKING, 99); f.level(Skills.PRAYER, 99);
            double rate = rate(f);
            roster();
            WorldObject tri = map(22725, 2710, 5273, 0);
            stations(f, tri);
            dartTips(f, tri, rate);
            blurite(f, tri, rate);
            instant(f, tri, rate);
            bane(f, tri);
            barbarian(f, rate);
            furnace(f, rate);
            return f.inputs;
        }
    }

    /** 43 roster rows validated against the cache; every product and instant row reachable in interface 37. */
    static void roster() {
        check(Native950Smithing.ROW_COUNT == 928 + 43 && Native950Smithing.recipes().size() == 971, "Roster 928 + 43 SKILLS15 rows");
        int[][] rows = {{819, 1, 150, 100, 50}, {824, 50, 2400, 600, 50}, {667, 10, 400, 200, 1}, {9376, 10, 290, 145, 50}, {26140, 80, 35000, 4500, 1},
                {26124, 80, 7000, 900, 1}, {45321, 80, 80000, 8000, 1}, {45342, 80, 40000, 4000, 1}, {1237, 1, 150, 100, 1}, {11377, 50, 2400, 600, 1}};
        for (int[] r : rows) {
            Native950SmithingAssets.Row row = Native950Smithing.row(r[0]);
            check(row != null && row.level == r[1] && row.xp * 10 == r[2] && row.progress == r[3] && row.quantity == r[4], "Row " + r[0] + " level/XP/progress/quantity");
        }
        // wiki Bronze dart tip: "15 Smithing experience, requiring 100 progress to complete, and yielding 50 dart tips"
        check(Native950Smithing.row(819).xp == 15 && Native950Smithing.row(819).progress == 100 && Native950Smithing.row(819).quantity == 50, "Bronze dart tip wiki values");
        // Dart tip levels: wiki "Dart tip" table ("Smithing Level": Bronze 1, Iron 10, Steel 20, Mithril 30, Adamant 40, Rune 50) = cache
        // param 2645; the item pages' "skill1lvl = 20" for bronze/iron is The Tourist Trap's "{{Skillreq|Smithing|20}}" (see
        // Native950SmithingSkills15.questFor). Pinned so a later edit towards the item pages' 20 is a visible decision.
        int[][] dartLevels = {{819, 1}, {820, 10}, {821, 20}, {822, 30}, {823, 40}, {824, 50}};
        for (int[] d : dartLevels)
            check(Native950Smithing.row(d[0]).level == d[1] && com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(d[0]).getCSOpcode(2645, 0) == d[1],
                    "Dart tip " + d[0] + " level " + d[1] + " (wiki Dart tip table = cache param 2645)");
        // wiki Abyssal bane 2h sword: "skill1exp = 8000.0"; Obsidian platebody: "skill1exp = 3500"; Blurite sword: "granting 40 Smithing experience"
        check(Native950Smithing.row(45321).xp == 8000 && Native950Smithing.row(26140).xp == 3500 && Native950Smithing.row(667).xp == 40, "Bane / obsidian / blurite wiki XP");
        for (Native950SmithingAssets.Row row : Native950SmithingAssets.rows()) if (row.gate == Native950SmithingSkills15.GATE)
            check(Native950ForgeUi.pathForProduct(row.id, false) != null, "Interface 37 path for " + row.name);
        for (Native950Production.Recipe r : Native950SmithingSkills15.instantRecipes()) check(Native950ForgeUi.pathForProduct(r.produced()[0].getId(), false) != null, "Interface 37 path for " + r.productName());
        check(Native950SmithingSkills15.instantRecipes().size() == 13, "13 instant anvil rows");
        for (String q : new String[]{"The Tourist Trap", "The Knight's Sword", "The Brink of Extinction", "Tai Bwo Wannai Trio", "Legends' Quest", "Summer's End", "The Fremennik Trials"})
            check(Native950SmithingSkills15.questKey(q) >= 0, "Native quest catalogue names " + q);
        check(Native950SmithingSkills15.questKey("The Tourist Trap") == 108 && Native950SmithingSkills15.questKey("The Brink of Extinction") == 196 && Native950SmithingSkills15.questKey("Tai Bwo Wannai Trio") == 103,
                "Cache requirement values 2647 = quest keys 108/196/103");
    }

    /** Tri-Anvil, Fremennik Anvil and Kethsian anvil are ordinary anvils; the Barbarian anvil serves only spears and hastae. */
    static void stations(Native950QuestTestFixture f, WorldObject tri) throws Exception {
        WorldObject frem = map(113271, 2620, 3663, 0), keth = map(112739, 4001, 5739, 0), barb = map(113269, 2502, 3485, 0);
        WorldObject fremForge = map(113272, 2621, 3664, 0), barbForge = map(113270, 2503, 3486, 0);
        check(Native950Smithing.stationKind(tri) == Native950SmithingAssets.ANVIL && Native950Smithing.stationKind(frem) == Native950SmithingAssets.ANVIL
                && Native950Smithing.stationKind(keth) == Native950SmithingAssets.ANVIL, "Tri-Anvil, Fremennik Anvil and Kethsian anvil are ordinary anvils");
        check(Native950Smithing.forgeKind(fremForge) == Native950SmithingAssets.ANVIL && Native950Smithing.stationKind(barb) == Native950SmithingSkills15.BARBARIAN
                && Native950Smithing.forgeKind(barbForge) == Native950SmithingSkills15.BARBARIAN, "Fremennik forge ordinary, barbarian anvil/forge their own roster");
        f.clearInventory(); for (Item in : Native950Smithing.recipeFor(1205).consumed()) f.give(in.getId(), in.getAmount()); f.give(2347, 1);
        open(f, tri, 4); check(ui(f).isOpen() && f.opened(1477, 727, 37), "Tri-Anvil Open smithing interface opens native 37");
        select(f, 1205, false); f.button(37, 163, 1, -1, -1); f.run(3);
        check(Native950SmithingProject.of(f.player) != null && Native950SmithingProject.of(f.player).productId == 1205, "Bronze dagger project begun at the Tri-Anvil");
        work(f, 200); check(f.amount(1205) == 1, "Bronze dagger finished on the Tri-Anvil");
        f.clearInventory();
        System.out.println("PASS stations: Tri-Anvil/Fremennik/Kethsian ordinary, barbarian anvil+forge distinct; real Tri-Anvil dagger project");
    }

    static void dartTips(Native950QuestTestFixture f, WorldObject tri, double rate) throws Exception {
        f.clearInventory(); f.give(2349, 2); f.give(2347, 1);
        double xp = f.player.getSkills().getXp(Skills.SMITHING);
        open(f, tri, 4); select(f, 819, false); f.button(37, 163, 1, -1, -1); f.run(2); work(f, 200);
        check(f.amount(819) == 50 && f.amount(2349) == 1, "One bronze bar -> 50 bronze dart tips");
        check(near(f.player.getSkills().getXp(Skills.SMITHING) - xp, 15 * rate), "15 XP per 50 dart tips, got " + (f.player.getSkills().getXp(Skills.SMITHING) - xp));
        f.clearInventory();
        System.out.println("PASS dart tips: bronze bar -> 50 tips, 15 XP (The Tourist Trap not native: open)");
    }

    /** The Knight's Sword is native, so blurite smithing is gated by it. */
    static void blurite(Native950QuestTestFixture f, WorldObject tri, double rate) throws Exception {
        check(Native950QuestRegistry.implemented(Native950QTheKnightsSword.KEY), "The Knight's Sword is native");
        Native950QuestProgress.set(f.player, Native950QTheKnightsSword.KEY, 0, 0);
        f.clearInventory(); f.give(9467, 1); f.give(2347, 1);
        check(Native950Smithing.recipeFor(667).refusal(f.player) != null && Native950Smithing.recipeFor(667).refusal(f.player).contains("The Knight's Sword"), "Blurite sword refused before The Knight's Sword");
        open(f, tri, 4); select(f, 667, false); f.button(37, 163, 1, -1, -1); f.run(3);
        check(f.amount(9467) == 1 && Native950SmithingProject.of(f.player) == null, "No blurite project without the quest");
        Native950QuestProgress.set(f.player, Native950QTheKnightsSword.KEY, Native950QTheKnightsSword.COMPLETE, 0);
        check(Native950QuestRegistry.status(f.player, Native950QTheKnightsSword.KEY) == 2, "Quest complete");
        double xp = f.player.getSkills().getXp(Skills.SMITHING);
        open(f, tri, 4); select(f, 667, false); f.button(37, 163, 1, -1, -1); f.run(2); work(f, 200);
        check(f.amount(667) == 1 && f.amount(9467) == 0, "Blurite sword smithed after the quest");
        check(near(f.player.getSkills().getXp(Skills.SMITHING) - xp, 40 * rate), "Blurite sword 40 XP");
        f.clearInventory();
        System.out.println("PASS blurite: gated by the native Knight's Sword, 40 XP after completion");
    }

    static void instant(Native950QuestTestFixture f, WorldObject tri, double rate) throws Exception {
        // Godsword blade: 3 shards, 80 Smithing, 100 XP, 2 ticks (wiki Godsword blade).
        f.clearInventory(); f.give(11710, 1); f.give(11712, 1); f.give(11714, 1); f.give(2347, 1);
        double xp = f.player.getSkills().getXp(Skills.SMITHING);
        open(f, tri, 4); select(f, 11690, false); f.button(37, 163, 1, -1, -1); work(f, 20);
        check(f.amount(11690) == 1 && f.amount(11710) == 0, "Godsword blade from three shards");
        check(near(f.player.getSkills().getXp(Skills.SMITHING) - xp, 100 * rate), "Godsword blade 100 XP");
        // Dragon sq shield: 75 XP (wiki "skill1exp = 75").
        f.clearInventory(); f.give(2366, 1); f.give(2368, 1); f.give(2347, 1); xp = f.player.getSkills().getXp(Skills.SMITHING);
        open(f, tri, 4); select(f, 1187, false); f.button(37, 163, 1, -1, -1); work(f, 30);
        check(f.amount(1187) == 1 && near(f.player.getSkills().getXp(Skills.SMITHING) - xp, 75 * rate), "Dragon sq shield, 75 XP");
        // Dragonfire shield: anti-dragon shield + draconic visage, 2,000 XP.
        f.clearInventory(); f.give(1540, 1); f.give(11286, 1); f.give(2347, 1); xp = f.player.getSkills().getXp(Skills.SMITHING);
        open(f, tri, 4); select(f, 11284, false); f.button(37, 163, 1, -1, -1); work(f, 40);
        check(f.amount(11284) == 1 && near(f.player.getSkills().getXp(Skills.SMITHING) - xp, 2000 * rate), "Dragonfire shield, 2,000 XP");
        // Divine spirit shield: 85 Smithing + 90 Prayer (wiki), 1,800 XP.
        f.clearInventory(); f.give(13736, 1); f.give(13748, 1); f.give(2347, 1); f.level(Skills.PRAYER, 89);
        check(Native950SmithingSkills15.instantRecipes().get(7).refusal(f.player) != null, "89 Prayer refused for the divine spirit shield");
        f.level(Skills.PRAYER, 99); xp = f.player.getSkills().getXp(Skills.SMITHING);
        open(f, tri, 4); select(f, 13740, false); f.button(37, 163, 1, -1, -1); work(f, 40);
        check(f.amount(13740) == 1 && near(f.player.getSkills().getXp(Skills.SMITHING) - xp, 1800 * rate), "Divine spirit shield, 1,800 XP");
        // Malevolent helm: 14 energy + 1 reinforcing plate, 91 Smithing, 500 XP.
        f.clearInventory(); f.give(30027, 14); f.give(30028, 1); xp = f.player.getSkills().getXp(Skills.SMITHING);
        open(f, tri, 4); select(f, 30005, false); f.button(37, 163, 1, -1, -1); work(f, 20);
        check(f.amount(30005) == 1 && f.amount(30027) == 0 && near(f.player.getSkills().getXp(Skills.SMITHING) - xp, 500 * rate), "Malevolent helm, 500 XP");
        f.clearInventory();
        System.out.println("PASS instant anvil rows: godsword blade 100, dragon sq 75, dragonfire 2,000, divine spirit shield 1,800 (90 Prayer), malevolent helm 500");
    }

    /** Revenant bane longsword: the corrupt weapon struct accepts any corrupt Statius/Vesta weapon. */
    static void bane(Native950QuestTestFixture f, WorldObject tri) throws Exception {
        f.clearInventory(); f.give(45096, 1); f.give(13926, 1); f.give(2347, 1);
        Native950Production.Recipe r = Native950Smithing.recipeFor(45384);
        check(r.refusal(f.player) == null, "Corrupt Statius's warhammer stands in for the canonical corrupt Vesta's spear");
        open(f, tri, 4); select(f, 45384, false); f.button(37, 163, 1, -1, -1); f.run(3);
        check(Native950SmithingProject.of(f.player) != null && Native950SmithingProject.of(f.player).productId == 45384 && f.amount(13926) == 0, "Revenant bane longsword project begun (4,000 progress)");
        check(Native950SmithingProject.of(f.player).maximumHeat() == Native950SmithingMetals.unbonusedHeatCap(99, 99), "Tuned bane takes no material heat bonus");
        f.player.getActionManager().forceStop(); f.clearInventory();
        System.out.println("PASS tuned bane: revenant alternatives, no material bonus");
    }

    /** Barbarian anvil: only spears and hastae; bronze bar + logs; barbarian forge heats them. */
    static void barbarian(Native950QuestTestFixture f, double rate) throws Exception {
        WorldObject barb = map(113269, 2502, 3485, 0);
        f.move(2501, 3485, 0); f.run(2);
        List<Native950ProductionMenu.Choice> choices = Native950Smithing.choices(f.player, barb);
        Set<Integer> products = new TreeSet<>(); for (Native950ProductionMenu.Choice c : choices) products.add(c.recipe().produced()[0].getId());
        check(products.size() == 12 && products.contains(1237) && products.contains(11377) && !products.contains(1205), "Barbarian anvil offers exactly the 12 spears/hastae: " + products);
        f.clearInventory(); f.give(2349, 1); f.give(1511, 1); f.give(2347, 1);
        double xp = f.player.getSkills().getXp(Skills.SMITHING);
        open(f, barb, 4); check(ui(f).isOpen(), "Barbarian anvil opens interface 37");
        select(f, 1237, false); f.button(37, 163, 1, -1, -1); f.run(2); work(f, 200);
        check(f.amount(1237) == 1 && f.amount(1511) == 0 && near(f.player.getSkills().getXp(Skills.SMITHING) - xp, 15 * rate), "Bronze spear from bronze bar + logs, 15 XP");
        f.clearInventory();
        System.out.println("PASS barbarian anvil: 12 spear/hasta rows only, bronze spear 15 XP");
    }

    static void furnace(Native950QuestTestFixture f, double rate) throws Exception {
        Native950Production.Recipe blurite = null, obsidian = null;
        for (Native950Production.Recipe r : Native950Smelting.recipes()) { if (r.produced()[0].getId() == 9467) blurite = r; if (r.produced()[0].getId() == 26123) obsidian = r; }
        check(blurite != null && obsidian != null, "Blurite and obsidian bars at the furnace");
        check(blurite.level == 10 && blurite.xp == 2 && obsidian.level == 80 && obsidian.xp == 50, "Wiki: blurite bar 10/2 XP, obsidian bar 80/50 XP");
        check(Native950Smelting.smeltingTicks(9467, 99) == 4 && Native950Smelting.smeltingTicks(26123, 99) == 2, "Wiki ticks: blurite 4, obsidian 2");
        boolean twelve = false; for (Item i : obsidian.consumed()) twelve |= i.getId() == 26122 && i.getAmount() == 12;
        check(twelve, "Obsidian bar from 12 obsidian shards");
        Native950QuestProgress.set(f.player, Native950QTheKnightsSword.KEY, 0, 0);
        f.clearInventory(); f.give(668, 1);
        check(blurite.refusal(f.player) != null, "Blurite bar gated by The Knight's Sword");
        Native950QuestProgress.set(f.player, Native950QTheKnightsSword.KEY, Native950QTheKnightsSword.COMPLETE, 0);
        check(blurite.refusal(f.player) == null, "Blurite bar after the quest");
        f.clearInventory();
        System.out.println("PASS furnace: blurite bar (Knight's Sword) and obsidian bar rows");
    }
}
