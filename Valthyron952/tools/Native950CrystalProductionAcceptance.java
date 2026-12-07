package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;

/** Real successful production, charge continuity and city-plane boundary checks for crystal tools. */
public final class Native950CrystalProductionAcceptance {
    private static int checks;
    private static void check(boolean ok, String message) { checks++; if (!ok) throw new AssertionError(message); }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(120, TimeUnit.SECONDS);
        System.out.println("PASS: " + checks + " Prifddinas crystal production checks: real procs, 56-use expiry, mixed locations, planes and persisted identity");
    }
    private static void run() throws Exception {
        DoubleSupplier oldKnife = Native950FletchingPerks.random;
        IntSupplier oldChisel = Native950CraftingChisel.rolls;
        try (Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture()) {
            Native950FletchingPerks.random = () -> 0;
            Native950CraftingChisel.rolls = () -> 0;
            Native950Production.Recipe shafts = null;
            for (Native950Production.Recipe r : Native950FletchingRecipes.rows())
                if (r.produced()[0].getId() == 52 && r.usesInput(1511)) shafts = r;
            check(shafts != null, "Cache-backed shaft recipe exists");
            for (boolean knife : new boolean[]{true, false}) {
                f.clear(); f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, null);
                f.level(Skills.FLETCHING, 99); f.level(Skills.CRAFTING, 99);
                f.player.setNative950FletchingUnlocks(1);
                f.player.setLocation(new WorldTile(2200, 3360, 1));
                f.give(knife ? 32635 : 32642, 1);
                Native950Production.Recipe recipe = knife ? shafts : Native950CraftingEquipmentAcceptance.gem(1623);
                f.give(knife ? 1511 : 1623, 1);
                check(knife ? f.player.getActionManager().setAction(new Native950ProductionAction(recipe, 1)) : Native950Crafting.startInventory(f.player, recipe, 1), "Real city production starts: " + knife);
                f.run(8);
                Item active = knife ? Native950FletchingKnife.active(f.player) : Native950CraftingChisel.active(f.player);
                check(active.getCharges() == 5500, "First city proc consumes 100 of 5600: " + knife);
                UUID uuid = Native950ItemState.capture(active).instanceId();
                Item saved = Native950ItemState.decode(Native950ItemState.capture(active).encode()).materialize(active.getId(), 1);
                f.player.getInventory().items.set(f.slot(active.getId()), saved);
                f.player.setLocation(new WorldTile(2200, 3360, 0)); spend(f, knife);
                active = knife ? Native950FletchingKnife.active(f.player) : Native950CraftingChisel.active(f.player);
                check(active.getCharges() == 5300 && uuid.equals(Native950ItemState.capture(active).instanceId()), "Forest plane costs 200 and preserves saved identity: " + knife);
                f.player.setLocation(new WorldTile(2200, 3360, 2)); spend(f, knife);
                active = knife ? Native950FletchingKnife.active(f.player) : Native950CraftingChisel.active(f.player);
                check(active.getCharges() == 5200, "City tower costs 100: " + knife);
                f.clear(); f.give(knife ? 32635 : 32642, 1);
                for (int n = 0; n < 55; n++) spend(f, knife);
                active = knife ? Native950FletchingKnife.active(f.player) : Native950CraftingChisel.active(f.player);
                check(active != null && active.getCharges() == 100 && f.amount(32208) == 0, "55 city procs leave final charge: " + knife);
                spend(f, knife);
                check(f.amount(32208) == 1 && (knife ? Native950FletchingKnife.active(f.player) : Native950CraftingChisel.active(f.player)) == null, "56th city proc returns exactly one seed: " + knife);
            }
            for (WorldTile outside : new WorldTile[]{new WorldTile(2111,3360,1),new WorldTile(2304,3360,1),new WorldTile(2200,3263,1),new WorldTile(2200,3456,1),new WorldTile(2200,3360,0),new WorldTile(2200,3360,3)})
                check(!Native950CrystalTools.inPrifddinas(outside), "Excluded city footprint edge/plane " + outside);
            check(Native950CrystalTools.inPrifddinas(new WorldTile(2112,3264,1)) && Native950CrystalTools.inPrifddinas(new WorldTile(2303,3455,2)), "Documented city footprint inner bounds");
            f.run(2); f.drain();
        } finally { Native950FletchingPerks.random = oldKnife; Native950CraftingChisel.rolls = oldChisel; }
    }
    private static void spend(Native950ProductionUiAcceptance.Fixture f, boolean knife) {
        if (knife) Native950FletchingKnife.spend(f.player); else Native950CraftingChisel.spend(f.player);
    }
}