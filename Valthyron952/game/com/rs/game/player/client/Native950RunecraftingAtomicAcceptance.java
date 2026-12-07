package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Actual-cache conservation checks for failed and successful altar transactions. */
public final class Native950RunecraftingAtomicAcceptance {
    private static int checks;
    private static void require(boolean condition, String detail) {
        checks++;
        if (!condition) throw new AssertionError(detail);
    }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            try (Native950InventionP2Fixture f = new Native950InventionP2Fixture("rc-atomic")) {
                ordinary(f); necrotic(f); soul(f);
            }
            return null;
        }).get(180, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failure");
        System.out.println("PASS: " + checks + " Runecrafting transaction checks; ordinary, necrotic and soul altars.");
    }
    private static void sorcery(Player p) {
        Native950Powerbursts.state(p).until[Native950Powerbursts.Kind.SORCERY.ordinal()] = Native950Powerbursts.now() + 60000;
    }
    private static void setup(Native950InventionP2Fixture f) {
        f.player.getActionManager().forceStop(); f.player.resetWalkSteps(); f.clearInventory(); f.player.resetMasks();
        f.level(Skills.RUNECRAFTING, 110);
    }
    private static void bind(Player p, WorldObject altar) {
        require(Native950Runecrafting.start(p, altar), "Cannot start binding at " + altar.getId());
        Action action = p.getActionManager().getAction();
        require(action != null, "No rune action"); action.processWithDelay(p);
        p.getActionManager().forceStop(); p.resetMasks();
    }
    private static void ordinary(Native950InventionP2Fixture f) {
        f.inventor(); f.level(Skills.RUNECRAFTING, 110);
        Native950InventionDiscovery.discoverAll(f.player);
        Native950InventionDevicesAcceptance.charged(f);
        Item rod = Native950InventionDevicesAcceptance.wield(f, 58898, 58899);
        setup(f);
        WorldObject altar = new WorldObject(2478, 10, 0, f.player.getX() + 1, f.player.getY(), 0);
        World.spawnObject(altar);
        try {
            f.player.getEquipment().getItems().set(Equipment.SLOT_HANDS, new Item(12863, 1));
            int[] progress = Native950RunecraftingProgress.readAll(f.player); progress[7] = 999;
            Native950RunecraftingProgress.write(f.player, progress);
            f.give(1436, 1); f.give(Native950RunecraftingProgress.ELEMENTAL_ANIMA, 1);
            f.player.getInventory().items.set(2, new Item(556, Integer.MAX_VALUE));
            sorcery(f.player);
            double charge = Native950ChargePack.charges(f.player), itemXp = rod.getInventionData().getXp();
            double xp = f.player.getSkills().getXp(Skills.RUNECRAFTING);
            bind(f.player, altar);
            require(f.amount(1436) == 1 && f.amount(556) == Integer.MAX_VALUE, "Overflow consumed essence or changed runes");
            require(f.amount(Native950RunecraftingProgress.ELEMENTAL_ANIMA) == 1, "Overflow consumed anima stone");
            require(Native950RunecraftingProgress.readAll(f.player)[7] == 999 && f.player.getEquipment().getItem(Equipment.SLOT_HANDS) != null,
                    "Overflow used final glove charge");
            require(Native950Powerbursts.active(f.player, Native950Powerbursts.Kind.SORCERY), "Overflow spent sorcery");
            require(charge == Native950ChargePack.charges(f.player) && itemXp == rod.getInventionData().getXp(), "Overflow changed Invention charge/XP");
            require(xp == f.player.getSkills().getXp(Skills.RUNECRAFTING), "Overflow awarded skill XP");
            // A pre-existing stack that fits the ordinary runes but not the anima bonus must also refuse the whole craft.
            f.player.getInventory().items.set(2, new Item(556, Integer.MAX_VALUE - 23));
            bind(f.player, altar);
            require(f.amount(1436) == 1 && f.amount(Native950RunecraftingProgress.ELEMENTAL_ANIMA) == 1, "Bonus overflow only partly committed");
            require(charge == Native950ChargePack.charges(f.player), "Bonus overflow drained rod");
            f.player.getInventory().items.set(2, null);
            bind(f.player, altar);
            require(f.amount(1436) == 0 && f.amount(Native950RunecraftingProgress.ELEMENTAL_ANIMA) == 0, "Successful craft did not consume resources");
            require(f.amount(556) == 25, "Expected 11 x 2 sorcery, crystal +5% floor, +2 anima runes: " + f.amount(556));
            require(f.player.getEquipment().getItem(Equipment.SLOT_HANDS) == null, "Final glove charge did not crumble");
            require(!Native950Powerbursts.active(f.player, Native950Powerbursts.Kind.SORCERY), "Successful craft did not spend sorcery");
            require(charge > Native950ChargePack.charges(f.player) && itemXp < rod.getInventionData().getXp(), "Successful craft did not commit Invention rewards");
            // A preview is inert; committing its successful output once must never award twice.
            Native950InventionSkillDevices.RunecraftPlan plan = Native950InventionSkillDevices.planRunecraft(f.player, new Item[]{new Item(556, 20)}, 100);
            charge = Native950ChargePack.charges(f.player); itemXp = rod.getInventionData().getXp();
            require(charge == Native950ChargePack.charges(f.player) && itemXp == rod.getInventionData().getXp(), "Planning mutated rod");
            plan.completed(f.player); charge = Native950ChargePack.charges(f.player); itemXp = rod.getInventionData().getXp();
            plan.completed(f.player);
            require(charge == Native950ChargePack.charges(f.player) && itemXp == rod.getInventionData().getXp(), "Repeated completion drained or rewarded twice");
        } finally { World.removeObject(altar); f.player.getEquipment().getItems().set(3, null); f.player.getEquipment().getItems().set(Equipment.SLOT_HANDS, null); }
    }
    private static void necrotic(Native950InventionP2Fixture f) {
        setup(f);
        Native950RunecraftingNecrotic.Altar row = Native950RunecraftingNecrotic.Altar.values()[0];
        f.place(row.tile.transform(-1, 0, 0));
        WorldObject altar = new WorldObject(row.objectId, 10, 0, row.tile.getX(), row.tile.getY(), row.tile.getPlane());
        World.spawnObject(altar);
        try {
            f.give(55667, 1); f.give(Native950RunecraftingProgress.NECROTIC_ANIMA, 1);
            f.player.getInventory().items.set(2, new Item(row.rune, Integer.MAX_VALUE)); sorcery(f.player);
            bind(f.player, altar);
            require(f.amount(55667) == 1 && f.amount(Native950RunecraftingProgress.NECROTIC_ANIMA) == 1, "Necrotic overflow consumed resources");
            require(Native950Powerbursts.active(f.player, Native950Powerbursts.Kind.SORCERY), "Necrotic overflow consumed sorcery");
            f.player.getInventory().items.set(2, null); bind(f.player, altar);
            require(f.amount(55667) == 0 && f.amount(Native950RunecraftingProgress.NECROTIC_ANIMA) == 0, "Necrotic success failed to consume inputs");
            require(f.amount(row.rune) == row.output(1, 110) * 2 + 2, "Necrotic output or anima/sorcery stacking");
        } finally { World.removeObject(altar); }
    }
    private static void soul(Native950InventionP2Fixture f) {
        f.place(new com.rs.game.WorldTile(3217, 3258, 0));
        setup(f);
        WorldObject altar = new WorldObject(Native950RunecraftingSoul.ALTAR, 10, 0, f.player.getX() + 1, f.player.getY(), 0);
        World.spawnObject(altar);
        try {
            Native950RunecraftingSoul.restore(f.player, new int[]{0, 5});
            sorcery(f.player);
            f.give(Native950RunecraftingProgress.CATALYTIC_ANIMA, 5);
            f.player.getInventory().items.set(1, new Item(566, Integer.MAX_VALUE - 24));
            double xp = f.player.getSkills().getXp(Skills.RUNECRAFTING);
            require(!Native950RunecraftingSoul.craft(f.player, altar), "Soul bonus overflow accepted");
            require(Arrays.equals(new int[]{0, 5}, Native950RunecraftingSoul.snapshot(f.player)), "Soul overflow spent altar charges");
            require(f.amount(Native950RunecraftingProgress.CATALYTIC_ANIMA) == 5 && xp == f.player.getSkills().getXp(Skills.RUNECRAFTING), "Soul overflow consumed stones/awarded XP");
            require(Native950Powerbursts.active(f.player, Native950Powerbursts.Kind.SORCERY), "Soul overflow consumed sorcery");
            f.player.getInventory().items.set(1, null);
            require(Native950RunecraftingSoul.craft(f.player, altar), "Soul success refused");
            require(f.amount(566) == 34 && f.amount(Native950RunecraftingProgress.CATALYTIC_ANIMA) == 0, "Soul sorcery doubles 12 base runes, not the 10 anima runes");
            require(!Native950Powerbursts.active(f.player, Native950Powerbursts.Kind.SORCERY), "Soul success did not consume sorcery");
            require(Arrays.equals(new int[]{0, 0}, Native950RunecraftingSoul.snapshot(f.player)), "Soul success did not spend charges");
        } finally { World.removeObject(altar); }
    }
}
