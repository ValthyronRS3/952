package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.game.player.actions.invention.InventionData.Gizmo;
import com.rs.game.player.actions.invention.InventionData.Perk;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * BIG8P2 invention: gizmo bags, the mechanised siphon and the XP Capacitor 5000 (RS3 wiki pages of those names).
 * Backpack options arrive as encrypted client input; item experience runs through the native item-XP owner
 * ({@link Native950InventionExperience#skilling}) with an equipped, charge-pack powered augmented hatchet; the siphon
 * roll is pinned. Fails on master: none of these devices has a behaviour there.
 */
public final class Native950InventionPocketDevicesAcceptance {
    private static int checks;
    static final int HATCHET_BASE = 6739, LEVEL4 = 5176;

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950InventionPocketDevicesAcceptance <950-flat-cache>");
        require(NativeCacheVerification.isEnforced(), "Cache verification must remain enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            try (Native950InventionP2Fixture f = new Native950InventionP2Fixture("inv-pocket")) {
                f.inventor(); f.level(Skills.WOODCUTTING, 99);
                Native950InventionDiscovery.discoverAll(f.player);
                Native950InventionDeviceState.forget(f.player);
                gizmoBag(f); siphon(f); capacitor(f);
            }
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler failed");
        System.out.println("PASS: " + checks + " checks");
        System.out.println("Gizmo Bag and Mechanised Siphon use native1900/1899.");
    }

    static Item builtGizmo(int id, int perk, int rank) {
        return Native950InventionItems.gizmo(id, new Gizmo(new Perk[]{new Perk(perk, rank), null}, new int[][]{{-1, -1}, {-1, -1}, {-1, -1}, {-1, -1}, {-1, -1}}));
    }

    static void gizmoBag(Native950InventionP2Fixture f) {
        Native950InventionDeviceState s = Native950InventionDeviceState.of(f.player);
        f.clearInventory();
        f.give(Native950InventionGizmoBag.SMALL, 1);
        Item a = builtGizmo(36720, Native950InventionPerks.PRECISE, 5), b = builtGizmo(36722, Native950InventionPerks.PRECISE, 3);
        f.player.getInventory().items.set(1, a); f.player.getInventory().items.set(2, b); f.player.getInventory().refresh(); f.run(2);
        Item aCopy = Native950ItemState.copy(a);
        // Use a gizmo on the bag.
        require(Native950InventionItems.handlesUse(36720, Native950InventionGizmoBag.SMALL), "Gizmo on bag not routed");
        Native950InventionItems.use(f.player, 1, 36720, 0, Native950InventionGizmoBag.SMALL);
        require(Native950InventionGizmoBag.stored(f.player) == 1 && f.player.getInventory().getItem(1) == null, "Gizmo not stored in the bag");
        // Open (encrypted backpack option) lists the contents.
        int open = f.option(Native950InventionGizmoBag.SMALL, "Open");
        require(open > 0, "Gizmo bag has no Open option");
        f.item(Native950InventionGizmoBag.SMALL, open); f.run(1);
        Native950ProductionMenu menu = f.player.getInterfaceManager().getNative950ProductionMenu();
        require(Native950InventionGizmoBagUi.opened(f.player), "Open did not mount the native gizmo bag");
        Native950InventionGizmoBagUi.close(f.player);
        require(Native950InventionGizmoBag.depositAll(f.player, Native950InventionGizmoBag.SMALL) == 1 && Native950InventionGizmoBag.stored(f.player) == 2, "Deposit all missed a gizmo");
        // Withdraw restores the exact item state (perks, ranks, UUID).
        require(Native950InventionGizmoBag.withdraw(f.player, 0), "Withdraw failed");
        Item back = null;
        for (int i = 0; i < 28; i++) { Item it = f.player.getInventory().getItem(i); if (it != null && it.getId() == 36720) back = it; }
        require(back != null && Native950ItemState.same(back, aCopy), "Withdrawn gizmo lost its state");
        // Capacity 10 for the small bag; the contents survive a save and an upgrade to the medium bag.
        for (int i = 0; i < 9; i++) { f.player.getInventory().items.set(10 + i, builtGizmo(36724, Native950InventionPerks.PRECISE, 1)); }
        f.player.getInventory().refresh();
        Native950InventionGizmoBag.depositAll(f.player, Native950InventionGizmoBag.SMALL);
        require(Native950InventionGizmoBag.stored(f.player) == 10, "Small bag does not hold 10: " + Native950InventionGizmoBag.stored(f.player));
        require(Native950InventionGizmoBag.capacity(Native950InventionGizmoBag.MEDIUM) == 15 && Native950InventionGizmoBag.capacity(Native950InventionGizmoBag.LARGE) == 20, "Bag capacities differ from the wiki");
        require(slotOf(f, 36724) >= 0, "Deposit all overfilled the small bag");
        require(!Native950InventionGizmoBag.deposit(f.player, Native950InventionGizmoBag.SMALL, slotOf(f, 36724)), "A full small bag accepted an 11th gizmo");
        f.player.getInventory().items.set(slotOf(f,Native950InventionGizmoBag.SMALL),new Item(Native950InventionGizmoBag.MEDIUM));
        require(Native950InventionGizmoBag.deposit(f.player, Native950InventionGizmoBag.MEDIUM, slotOf(f, 36724)), "A medium bag refused its 11th gizmo");
        Native950InventionDeviceState.save(f.player); Native950InventionDeviceState.forget(f.player);
        require(Native950InventionGizmoBag.stored(f.player) == 11, "Bag contents not restored from tag 79");
        while (Native950InventionGizmoBag.stored(f.player) > 0) require(Native950InventionGizmoBag.withdraw(f.player, 0), "Withdraw all failed");
        f.clearInventory();
    }

    static int slotOf(Native950InventionP2Fixture f, int id) {
        for (int i = 0; i < 28; i++) { Item it = f.player.getInventory().getItem(i); if (it != null && it.getId() == id) return i; }
        return -1;
    }

    /** Equip an augmented hatchet with {@code xp} item XP and a powered charge pack. */
    static Item hatchet(Native950InventionP2Fixture f, double xp) {
        if (!Native950ChargePack.installed(f.player)) {
            f.give(Native950ChargePack.PACK, 1); f.run(2);
            require(Native950ChargePack.install(f.player, f.slot(Native950ChargePack.PACK)), "Charge pack install failed");
        }
        int id = Native950InventionItems.augmentedId(HATCHET_BASE);
        Item tool = new Item(id, 1); InventionData data = new InventionData(xp); data.setOriginalItemId(HATCHET_BASE); tool.setInventionData(data);
        f.player.getEquipment().getItems().set(3, tool); f.player.getEquipment().refresh(3);
        require(Native950ChargePack.powered(f.player, tool), "Augmented hatchet not powered");
        return tool;
    }

    static void siphon(Native950InventionP2Fixture f) {
        Native950InventionDeviceState s = Native950InventionDeviceState.of(f.player);
        f.give(Native950InventionMechanisedSiphon.ID, 1);
        f.give(Native950EquipmentSiphon.SIPHON, 3); f.run(2);
        int addAll = f.option(Native950InventionMechanisedSiphon.ID, "Add all Siphons");
        require(addAll > 0, "Mechanised siphon has no Add all Siphons option");
        f.item(Native950InventionMechanisedSiphon.ID, addAll); f.run(1);
        require(s.siphons == 3 && f.amount(Native950EquipmentSiphon.SIPHON) == 0, "Add all Siphons did not store the siphons: " + s.siphons);
        int configure = f.option(Native950InventionMechanisedSiphon.ID, "Configure");
        f.item(Native950InventionMechanisedSiphon.ID, configure); f.run(1);
        Native950ProductionMenu menu = f.player.getInterfaceManager().getNative950ProductionMenu();
        require(Native950InventionSiphonUi.opened(f.player), "Configure did not open native1899"); Native950InventionSiphonUi.close(f.player);
        s.siphonLevel = 4; s.siphonMask = 15;
        Native950InventionMechanisedSiphon.roll = () -> 0.0;
        // Level 3 -> 4 through the real item-XP owner: siphoned in place at exactly the chosen level.
        Item tool = hatchet(f, LEVEL4 - 10);
        require(Native950ChargePack.itemLevel(f.player, tool) == 3, "Hatchet not at level 3");
        double inv = f.player.getSkills().getXp(Skills.INVENTION);
        double expected = Native950EquipmentSiphon.experience(4, Native950EquipmentSiphon.tier(tool));
        require(expected > 0, "Hatchet has no siphon tier");
        Native950InventionExperience.skilling(f.player, tool, Skills.WOODCUTTING, 1000);
        require(tool.getInventionData().getXp() == 0, "The item was not siphoned at level 4: " + tool.getInventionData().getXp());
        require(s.siphons == 2, "A level-4 siphon was not consumed");
        require(Math.abs(f.player.getSkills().getXp(Skills.INVENTION) - inv - expected) < 1e-6, "Siphoned Invention XP differs: " + (f.player.getSkills().getXp(Skills.INVENTION) - inv));
        // Another level: nothing happens.
        s.siphonLevel = 5;
        tool = hatchet(f, LEVEL4 - 10);
        Native950InventionExperience.skilling(f.player, tool, Skills.WOODCUTTING, 1000);
        require(tool.getInventionData().getXp() > LEVEL4 && s.siphons == 2, "A level-4 item was siphoned at a level-5 setting");
        // Tools toggled off: nothing happens.
        s.siphonLevel = 4; s.siphonMask = 15 & ~Native950InventionMechanisedSiphon.TOOL;
        tool = hatchet(f, LEVEL4 - 10);
        Native950InventionExperience.skilling(f.player, tool, Skills.WOODCUTTING, 1000);
        require(tool.getInventionData().getXp() > LEVEL4 && s.siphons == 2, "A tool was siphoned with tools toggled off");
        // Not carried: nothing happens.
        s.siphonMask = 15;
        f.player.getInventory().items.set(slotOf(f, Native950InventionMechanisedSiphon.ID), null);
        tool = hatchet(f, LEVEL4 - 10);
        Native950InventionExperience.skilling(f.player, tool, Skills.WOODCUTTING, 1000);
        require(tool.getInventionData().getXp() > LEVEL4, "The siphon worked without being carried");
        // Worn in the pocket slot it works again; stored siphons come back out.
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_POCKET, new Item(Native950InventionMechanisedSiphon.ID, 1));
        tool = hatchet(f, LEVEL4 - 10);
        Native950InventionExperience.skilling(f.player, tool, Skills.WOODCUTTING, 1000);
        require(tool.getInventionData().getXp() == 0 && s.siphons == 1, "The pocket-slot siphon did not work");
        require(Native950InventionMechanisedSiphon.remove(f.player, false, 50) == 1 && f.amount(Native950EquipmentSiphon.SIPHON) == 1, "Stored siphons not withdrawn");
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_POCKET, null);
        Native950InventionMechanisedSiphon.roll = () -> java.util.concurrent.ThreadLocalRandom.current().nextDouble();
        f.clearInventory();
    }

    static void capacitor(Native950InventionP2Fixture f) {
        f.give(Native950InventionCapacitor.INACTIVE, 1); f.run(2);
        int activate = f.option(Native950InventionCapacitor.INACTIVE, "Activate");
        require(activate > 0, "Capacitor has no Activate option");
        f.item(Native950InventionCapacitor.INACTIVE, activate); f.run(1);
        require(f.amount(Native950InventionCapacitor.CHARGING) == 1 && f.amount(Native950InventionCapacitor.INACTIVE) == 0, "Activate did not start charging");
        // Charging: half the item XP goes into the capacitor.
        Item tool = hatchet(f, 1000);
        Native950InventionExperience.skilling(f.player, tool, Skills.WOODCUTTING, 1000); // 118 item XP earned
        require(Math.abs(tool.getInventionData().getXp() - 1059) < 1e-9, "A charging capacitor did not halve item XP: " + tool.getInventionData().getXp());
        Item cap = f.player.getInventory().getItem(slotOf(f, Native950InventionCapacitor.CHARGING));
        require(cap.getCharges() == 59 && Native950ItemState.supported(cap), "Capacitor charges not stored on the item: " + cap.getCharges());
        // Only one charging capacitor.
        f.give(Native950InventionCapacitor.INACTIVE, 1); f.run(2);
        f.item(Native950InventionCapacitor.INACTIVE, activate); f.run(1);
        require(f.amount(Native950InventionCapacitor.INACTIVE) == 1 && f.amount(Native950InventionCapacitor.CHARGING) == 1, "A second capacitor started charging");
        f.player.getInventory().items.set(slotOf(f, Native950InventionCapacitor.INACTIVE), null);
        // Items at the maximum still fill it; at 100,000 it becomes charged.
        Native950InventionCapacitor.become(f.player, slotOf(f, Native950InventionCapacitor.CHARGING), Native950InventionCapacitor.CHARGING, 99990);
        tool = hatchet(f, 1000000);
        Native950InventionExperience.skilling(f.player, tool, Skills.WOODCUTTING, 1000);
        require(f.amount(Native950InventionCapacitor.CHARGED) == 1 && f.amount(Native950InventionCapacitor.CHARGING) == 0, "A full capacitor did not become charged");
        // Activating the charged capacitor: double item XP until empty; maxed items do not drain it.
        f.item(Native950InventionCapacitor.CHARGED, f.option(Native950InventionCapacitor.CHARGED, "Activate")); f.run(1);
        require(f.amount(Native950InventionCapacitor.USED) == 1, "The charged capacitor did not become used");
        cap = f.player.getInventory().getItem(slotOf(f, Native950InventionCapacitor.USED));
        require(cap.getCharges() == Native950InventionCapacitor.FULL, "A used capacitor does not start with 100,000 charges");
        Native950InventionExperience.skilling(f.player, tool, Skills.WOODCUTTING, 1000);
        require(cap.getCharges() == Native950InventionCapacitor.FULL, "A maxed item drained the capacitor");
        tool = hatchet(f, 1000);
        Native950InventionExperience.skilling(f.player, tool, Skills.WOODCUTTING, 1000);
        cap = f.player.getInventory().getItem(slotOf(f, Native950InventionCapacitor.USED));
        require(Math.abs(tool.getInventionData().getXp() - 1236) < 1e-9 && cap.getCharges() == Native950InventionCapacitor.FULL - 118, "Used capacitor did not double item XP: " + tool.getInventionData().getXp());
        // Empty: destroyed.
        Native950InventionCapacitor.become(f.player, slotOf(f, Native950InventionCapacitor.USED), Native950InventionCapacitor.USED, 50);
        Native950InventionExperience.skilling(f.player, tool, Skills.WOODCUTTING, 1000);
        require(f.amount(Native950InventionCapacitor.USED) == 0 && Math.abs(tool.getInventionData().getXp() - 1236 - 168) < 1e-9, "An emptied capacitor was not destroyed after its last charges");
    }

    static void require(boolean value, String message) { checks++; if (!value) throw new AssertionError(message); }
}
