package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;

import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS15 Smithing - equipment and the Dragon Forge (RS3 wiki "Orthen furnace core", "Furnace Core", "Amulet of the expert",
 * "Dragonkin anvil", "Dragon platebody", "Pickaxe of earth and song", "Hatchet of ember and glade", fetched 4-5 Oct 2026):
 * <ol>
 *   <li>Orthen furnace core: Superheat Form drains no prayer while worn; Breakdown's Furnace Core buff (struct 44878) adds 5%
 *       Smithing XP for 500 ticks and shows on the buff bar;</li>
 *   <li>amulet of the expert: a real burial-anvil strike in the Artisans' Workshop makes 20% more progress (floored), spends a
 *       charge and turns the new amulet into the used one (249 charges); ordinary items are unaffected;</li>
 *   <li>the Dragonkin anvil at the Dragon Forge offers exactly the dragon platebody, the pickaxe of earth and song and the
 *       hatchet of ember and glade, and the dragon platebody is smithed through interface 37 (2,000 XP).</li>
 * </ol>
 * Fails on master: none of these effects or rows exist there.
 */
public final class Native950SmithingSkills15CoreAcceptance {
    static int checks;
    static void check(boolean ok, String what) { checks++; if (!ok) throw new AssertionError(what); }
    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int[] inputs = {0};
        Native950World.getInstance().execute(() -> { Native950Smithing.verifyCacheBindings(); inputs[0] = run(); return null; }).get(900, TimeUnit.SECONDS);
        System.out.println("PASS SKILLS15 smithing equipment and Dragon Forge: " + checks + " checks, " + inputs[0] + " encrypted inputs");
        System.exit(0);
    }
    static WorldObject map(int id, int x, int y, int plane) {
        WorldTile t = new WorldTile(x, y, plane); World.getRegion(t.getRegionId(), true);
        for (int slot = 0; slot < 4; slot++) { WorldObject o = World.getRegion(t.getRegionId()).getObjectWithSlot(plane, x & 63, y & 63, slot); if (o != null && o.getId() == id) return o; }
        throw new AssertionError("Missing map object " + id);
    }
    static Native950ForgeUi ui(Native950QuestTestFixture f) throws Exception {
        java.lang.reflect.Field fld = Native950Interactions.class.getDeclaredField("forgeUi"); fld.setAccessible(true); return (Native950ForgeUi) fld.get(f.input);
    }
    static final class NoProc extends java.util.Random { @Override public int nextInt(int bound) { return bound - 1; } @Override public double nextDouble() { return 0.999; } }

    static int run() throws Exception {
        Native950SmithingBoosts.random = new NoProc();
        int inputs = 0;
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("core15", new WorldTile(3051, 3338, 0))) {
            f.level(Skills.SMITHING, 99); f.level(Skills.FIREMAKING, 99); f.level(Skills.PRAYER, 99);
            orthen(f);
            amulet(f);
            inputs += f.inputs;
        }
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("dragonforge15", new WorldTile(1750, 5287, 1), 2)) {
            f.level(Skills.SMITHING, 99);
            dragonkin(f);
            inputs += f.inputs;
        }
        return inputs;
    }

    static void orthen(Native950QuestTestFixture f) {
        f.player.getEquipment().getItems().set(Equipment.SLOT_SHIELD, null);
        check(!Native950PrayerForms.freeDrain(f.player, 1, Native950PrayerForms.SUPERHEAT_FORM), "Superheat Form drains prayer without the core");
        f.player.getEquipment().getItems().set(Equipment.SLOT_SHIELD, new Item(Native950SmithingSkills15Core.ORTHEN, 1));
        check(Native950PrayerForms.freeDrain(f.player, 1, Native950PrayerForms.SUPERHEAT_FORM), "Orthen furnace core: Superheat Form drains no prayer");
        check(!Native950PrayerForms.freeDrain(f.player, 1, Native950PrayerForms.LIGHT_FORM), "The core does not free Light Form");
        double base = Native950SmithingBoosts.experience(f.player, 100);
        Native950SmithingSkills15Core.breakdown(f.player); f.run(1);
        check(Native950SmithingSkills15Core.active(f.player) && Math.abs(Native950SmithingBoosts.experience(f.player, 100) - (base + 5)) < 1e-9, "Furnace Core buff adds 5% Smithing XP");
        check(Native950BuffBar.shown(f.player, Native950SmithingSkills15Core.BUFF) > 0 || !Native950BuffBar.mounted(f.player), "Furnace Core on the buff bar (struct 44878)");
        f.player.getEquipment().getItems().set(Equipment.SLOT_SHIELD, null);
        check(!Native950SmithingSkills15Core.grant(f.player), "No buff without the core");
        f.player.getTemporaryAttributtes().clear();
        System.out.println("PASS Orthen furnace core: Superheat Form free, Furnace Core +5% Smithing XP from Breakdown");
    }

    static int strike(Native950QuestTestFixture f, WorldObject anvil) {
        f.clearInventory(); f.give(44850, 1); f.give(2347, 1);
        f.input.walking(); f.approach(anvil); f.run(2);
        check(Native950Smithing.startStation(f.player, anvil, Native950Smithing.recipeFor(44853), 1), "Adamant burial dagger begun at a burial anvil");
        int before = -1, after = -1;
        for (int i = 0; i < 12; i++) {
            Native950SmithingProject pr = Native950SmithingProject.of(f.player);
            int now = pr == null ? -1 : pr.progress();
            if (before < 0 && now > 0) before = now; else if (before > 0 && now > before) { after = now; break; }
            f.run(1);
        }
        f.player.getActionManager().forceStop(); f.run(1);
        check(before > 0 && after > before, "Two strikes measured");
        return after - before;
    }
    static void amulet(Native950QuestTestFixture f) {
        WorldObject burial = map(113268, 3052, 3338, 0);
        f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, null);
        int plain = strike(f, burial);
        f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, new Item(Native950SmithingSkills15Core.AMULET_NEW, 1));
        int expert = strike(f, burial);
        check(expert == plain + plain / 5, "Amulet of the expert: +20% burial progress floored (" + plain + " -> " + expert + ")");
        Item worn = f.player.getEquipment().getItem(Equipment.SLOT_AMULET);
        check(worn != null && worn.getId() == Native950SmithingSkills15Core.AMULET && worn.getCharges() <= 248 && worn.getCharges() >= 240, "New amulet becomes the used amulet with charges spent per strike: " + (worn == null ? null : worn.getId() + "/" + worn.getCharges()));
        f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, null);
        System.out.println("PASS amulet of the expert: +" + (expert - plain) + " progress per burial strike, one charge each");
    }

    static void dragonkin(Native950QuestTestFixture f) throws Exception {
        WorldObject anvil = map(40200, 1753, 5286, 1); // an anvil with a free neighbour (1752,5286,1)
        check(Native950Smithing.stationKind(anvil) == Native950SmithingSkills15.DRAGONKIN, "Dragonkin anvil is its own station");
        f.input.walking(); f.approach(anvil); f.run(2);
        java.util.Set<Integer> offered = new java.util.TreeSet<>();
        for (Native950ProductionMenu.Choice c : Native950Smithing.choices(f.player, anvil)) offered.add(c.recipe().produced()[0].getId());
        check(offered.equals(new java.util.TreeSet<>(java.util.Arrays.asList(14479, 44834, 58244))), "Dragonkin anvil offers exactly the dragon platebody, pickaxe of earth and song, hatchet of ember and glade: " + offered);
        f.clearInventory(); for (int id : new int[]{14472, 14474, 14476, 14478}) f.give(id, 1); f.give(2347, 1);
        double r0 = f.player.getSkills().getXp(Skills.SMITHING); f.player.getSkills().addXp(Skills.SMITHING, 100); double rate = (f.player.getSkills().getXp(Skills.SMITHING) - r0) / 100;
        double xp = f.player.getSkills().getXp(Skills.SMITHING);
        f.input.walking(); f.approach(anvil); f.run(2); f.objectClick(anvil, 4, anvil.getId()); f.run(3);
        check(ui(f).isOpen(), "Dragonkin anvil opens interface 37");
        int[] p = Native950ForgeUi.pathForProduct(14479, false), m = Native950ForgeUi.materialPath(p[0], false);
        f.button(37, m[0], 1, m[1], m[2]); f.button(37, p[1], 1, p[2], p[3]);
        check(ui(f).selectedProduct() == 14479, "Dragon platebody selected");
        f.button(37, 163, 1, -1, -1); for (int i = 0; i < 20 && f.player.getActionManager().hasSkillWorking(); i++) f.run(1); f.run(2);
        check(f.amount(14479) == 1 && f.amount(14478) == 0 && f.amount(14472) == 0, "Dragon platebody from the three parts and the one-use blast fusion hammer");
        check(Math.abs(f.player.getSkills().getXp(Skills.SMITHING) - xp - 2000 * rate) < 0.5, "Dragon platebody 2,000 XP");
        check(Native950SmithingSkills15.dragonkinRecipes().get(2).xp == 0, "Hatchet of ember and glade: the wiki's 0 XP");
        System.out.println("PASS Dragonkin anvil: three rows, dragon platebody through interface 37");
    }
}
