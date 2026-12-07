package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.game.player.actions.invention.InventionData.Gizmo;
import com.rs.utils.data.parsers.items.pojos.ItemDisassembleData;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.BooleanSupplier;

/**
 * What happens to an augmented item and its gizmos (RS3 wiki: Disassemble#Augmented items, Equipment level,
 * Gizmo dissolver, Equipment dissolver, Equipment separator, Augmentation dissolver).
 *
 * <ul>
 * <li>Disassembling it destroys the item and its augmentor. Materials are the base item's, x2 from item level 3,
 *     x3 from 6, x4 from 9; never junk from level 4; one extra random uncommon material from level 7. Installed
 *     gizmos come back with a 50% chance from level 2 and always from level 8. Invention XP = the base item's XP
 *     plus 9,000 / 27,000 / 54,000 / 108,000 / 144,000 / 198,000 / 270,000 / 378,000 / 540,000 for levels 2..10+,
 *     scaled by (3 x tier - 40) / 200.</li>
 * <li>Gizmo dissolver: destroys one chosen gizmo; the item keeps its augmentation and XP.</li>
 * <li>Equipment dissolver: destroys the item, returns its gizmos, no XP and no materials.</li>
 * <li>Equipment separator (item level 15+): returns every gizmo, keeps the item; saved 25% of the time from level
 *     17, 50% from level 19.</li>
 * <li>Augmentation dissolver: destroys the augmentor and gizmos, returning the ordinary item (item XP lost).</li>
 * </ul>
 */
public final class Native950InventionAugmented {
    public static final int GIZMO_DISSOLVER = 36726, EQUIPMENT_DISSOLVER = 36728, AUGMENTATION_DISSOLVER = 36961, EQUIPMENT_SEPARATOR = 41079;
    static final int[] DISASSEMBLY_XP = {0, 0, 9000, 27000, 54000, 108000, 144000, 198000, 270000, 378000, 540000};
    static Random random = new Random();

    private Native950InventionAugmented() {}

    public static boolean device(int id) {
        return id == GIZMO_DISSOLVER || id == EQUIPMENT_DISSOLVER || id == AUGMENTATION_DISSOLVER || id == EQUIPMENT_SEPARATOR;
    }

    static boolean augmented(Item item) {
        return item != null && item.getAmount() == 1 && Native950ItemState.supported(item) && item.getInventionData() != null
                && Native950InventionItems.kind(item.getId()) > 0 && Native950InventionItems.validGizmos(item)
                && item.getInventionData().getOriginalItemId() == Native950InventionItems.expectedOriginal(item.getId()); // BIG8P2 invention: devices too
    }

    static int tier(Item item) { return Native950EquipmentSiphon.tier(item); }

    /** Extra Invention XP for disassembling at this item level (wiki Equipment level table x tier factor). */
    static double extraXp(int level, int tier) {
        if (level < 2 || tier < 1 || tier > 120) return 0;
        return Math.floor(DISASSEMBLY_XP[Math.min(10, level)] * (3 * tier - 40) / 200.0);
    }

    static int multiplier(int level) { return level >= 9 ? 4 : level >= 6 ? 3 : level >= 3 ? 2 : 1; }

    static List<Item> gizmos(Item item) {
        List<Item> out = new ArrayList<>();
        InventionData data = item.getInventionData();
        if (data == null || data.getGizmos() == null) return out;
        for (Gizmo g : data.getGizmos()) {
            if (g == null) continue;
            int kind=Native950InventionItems.installedKind(item.getId(),g);
            if(kind<1||kind>3)throw new IllegalArgumentException("Unknown installed gizmo shell");
            boolean ancient = g.getMaterialsUsed() != null && g.getMaterialsUsed().length > Native950InventionGizmos.SLOTS;
            int id = Native950InventionGizmos.GIZMOS[(ancient ? 3 : 0) + (kind - 1)];
            Gizmo copy = Native950ItemState.copy(item).getInventionData().getGizmos()[indexOf(data, g)];
            out.add(Native950InventionItems.gizmo(id, copy));
        }
        return out;
    }

    private static int indexOf(InventionData data, Gizmo g) {
        for (int i = 0; i < data.getGizmos().length; i++) if (data.getGizmos()[i] == g) return i;
        return -1;
    }

    // ------------------------------------------------------------------ disassembly

    /** Menu rows for an augmented item dragged onto the component pouch. */
    public static List<Native950ProductionMenu.Choice> disassemblyChoices(Player p, int slot, int id) {
        List<Native950ProductionMenu.Choice> out = new ArrayList<>();
        Item item = p.getInventory().getItem(slot);
        if (!augmented(item) || item.getId() != id) return out;
        int level = Native950ChargePack.itemLevel(p, item);
        ItemDisassembleData base = Native950Invention.disassembly(item.getInventionData().getOriginalItemId());
        if (base == null) { p.sendMessage("The item this was augmented from has no disassembly data."); return out; }
        double xp = base.getXp() + extraXp(level, tier(item));
        p.sendMessage("Level " + level + " augmented item: x" + multiplier(level) + " materials" + (level >= 4 ? ", no junk" : "")
                + (level >= 8 ? ", gizmos returned" : level >= 2 ? ", 50% chance to return gizmos" : ", gizmos destroyed")
                + ", " + (long) xp + " Invention XP.");
        out.add(new Native950ProductionMenu.Choice("Disassemble " + Native950Production.name(id) + " (destroys the augmentor)", () -> {
            if (p.getInventory().getItem(slot) != item) { p.sendMessage("The selected item has changed."); return; }
            disassemble(p, slot, id, () -> p.getInventory().getItem(slot) == item);
        }));
        return out;
    }

    static boolean disassemble(Player p, int slot, int id, BooleanSupplier claim) {
        if(Native950InventionTutorial.active(p)){p.sendMessage("Only Doc's parts can be disassembled during the Invention tutorial.");return false;}
        if (!Native950InventionItems.ready(p) || slot < 0 || slot >= 28 || !claim.getAsBoolean()) return false;
        String why = Native950Invention.requirement(p);
        if (why != null) { p.sendMessage(why); return false; }
        if (Native950InventionDisassembly.restricted(p)) { p.sendMessage("You can't disassemble items here."); return false; } // BIG8P2 invention
        Item item = p.getInventory().getItem(slot);
        if (!augmented(item) || item.getId() != id) return false;
        int original = item.getInventionData().getOriginalItemId(), level = Native950ChargePack.itemLevel(p, item);
        ItemDisassembleData base = Native950Invention.disassembly(original);
        if (base == null) return false;
        int[] add = new int[Native950Invention.MATERIAL_SLOTS];
        int multiplier = multiplier(level);
        for (int i = 0; i < multiplier; i++) {
            int[] one = level >= 4 ? Native950Invention.roll(base, random, 0, false, true)
                    : Native950Invention.roll(base, random, Native950InventionResearch.tier(p), Native950InventionDisassembly.masterCape(p), false);
            for (int m = 0; m < add.length; m++) add[m] += one[m];
            Native950InventionDisassembly.rollSpecials(original, random, add);
        }
        if (level >= 7) {
            List<Native950InventionPerkData.MaterialDef> uncommon = new ArrayList<>();
            for (Native950InventionPerkData.MaterialDef d : Native950InventionPerkData.materials())
                if (d.category == Native950InventionPerkData.CATEGORY_UNCOMMON) uncommon.add(d);
            add[uncommon.get(random.nextInt(uncommon.size())).index]++;
        }
        boolean returnGizmos = level >= 8 || level >= 2 && random.nextBoolean();
        List<Item> outputs = returnGizmos ? gizmos(item) : new ArrayList<Item>();
        double xp = base.getXp() + extraXp(level, tier(item));
        int[] stock = Native950Invention.materials(p);
        if (!Native950InventionItems.exchange(p, new int[]{slot}, new int[]{id}, new int[]{1}, outputs.toArray(new Item[0]),
                () -> claim.getAsBoolean() && java.util.Arrays.equals(stock, Native950Invention.materials(p)))) {
            p.sendMessage("You need backpack space for the returned gizmos.");
            return false;
        }
        int lost = Native950Invention.addCapped(stock, add);
        Native950Invention.restoreMaterials(p, stock);
        if (lost > 0) p.sendMessage(lost + " materials were discarded because those components are at their storage cap.");
        p.getSkills().addXp(Skills.INVENTION, xp);
        Native950SkillingPets.experience(p, Skills.INVENTION, xp);
        p.getInventory().refresh();
        p.sendMessage("You disassemble the " + Native950Production.name(id) + " for " + (long) xp + " Invention XP"
                + (outputs.isEmpty() ? "." : "; its gizmos are returned."));
        return true;
    }

    /** A built gizmo (it carries perk data, so the ordinary batch action refuses it): one disassembly, gizmo destroyed. */
    static boolean gizmoItem(Item item) {
        return item != null && item.getAmount() == 1 && Native950InventionItems.gizmoKind(item.getId()) > 0 && Native950ItemState.supported(item);
    }

    public static List<Native950ProductionMenu.Choice> gizmoChoices(Player p, int slot, int id) {
        List<Native950ProductionMenu.Choice> out = new ArrayList<>();
        Item item = p.getInventory().getItem(slot);
        if (!gizmoItem(item) || item.getId() != id || Native950Invention.disassembly(id) == null) return out;
        out.add(new Native950ProductionMenu.Choice("Disassemble " + Native950Production.name(id) + " (its perks are lost)",
                () -> disassembleGizmo(p, slot, id, () -> p.getInventory().getItem(slot) == item)));
        return out;
    }

    static boolean disassembleGizmo(Player p, int slot, int id, BooleanSupplier claim) {
        if(Native950InventionTutorial.active(p)){p.sendMessage("Only Doc's parts can be disassembled during the Invention tutorial.");return false;}
        if (!Native950InventionItems.ready(p) || !claim.getAsBoolean() || Native950Invention.requirement(p) != null) return false;
        Item item = p.getInventory().getItem(slot);
        ItemDisassembleData data = Native950Invention.disassembly(id);
        if (!gizmoItem(item) || item.getId() != id || data == null) return false;
        int[] add = Native950Invention.roll(data, random, Native950InventionResearch.tier(p), Native950InventionDisassembly.masterCape(p), false);
        int[] stock = Native950Invention.materials(p);
        if (!Native950InventionItems.exchange(p, new int[]{slot}, new int[]{id}, new int[]{1}, new Item[0],
                () -> claim.getAsBoolean() && java.util.Arrays.equals(stock, Native950Invention.materials(p)))) return false;
        Native950Invention.addCapped(stock, add);
        Native950Invention.restoreMaterials(p, stock);
        p.getSkills().addXp(Skills.INVENTION, data.getXp());
        p.getInventory().refresh();
        p.sendMessage("You disassemble the " + Native950Production.name(id) + ".");
        return true;
    }

    // ------------------------------------------------------------------ devices

    /** Device used on an augmented item (either order). */
    public static void use(Player p, int aSlot, int aId, int bSlot, int bId) {
        int deviceSlot = device(aId) ? aSlot : bSlot, targetSlot = deviceSlot == aSlot ? bSlot : aSlot;
        Item device = p.getInventory().getItem(deviceSlot), target = p.getInventory().getItem(targetSlot);
        if (device == null || target == null || !device(device.getId())) return;
        String why = Native950Invention.requirement(p);
        if (why != null) { p.sendMessage(why); return; }
        if (!augmented(target)) { p.sendMessage("You can only use that on augmented equipment."); return; }
        Native950ItemState before = Native950ItemState.capture(target);
        int deviceId = device.getId(), targetId = target.getId(), deviceAmount = device.getAmount();
        BooleanSupplier claim = () -> p.getInventory().getItem(deviceSlot) == device && device.getAmount() == deviceAmount
                && p.getInventory().getItem(targetSlot) == target && Native950ItemState.supported(target)
                && before.equals(Native950ItemState.capture(target));
        int installed = 0;
        for (Gizmo g : target.getInventionData().getGizmos()) if (g != null) installed++;
        final int count = installed;
        switch (deviceId) {
            case GIZMO_DISSOLVER:
                if (count == 0) { p.sendMessage("That item has no gizmos to dissolve."); return; }
                Native950InventionGizmoRemoveUi.open(p,deviceSlot,targetSlot);
                return;
            case EQUIPMENT_DISSOLVER:
                Native950InventionConfirmUi.open(p,deviceSlot,targetSlot,"Dissolve equipment",
                        "You are about to destroy: "+Native950Production.name(targetId)+"<br><br>This will destroy the item and return all installed gizmos.<br><br>This cannot be undone.<br><br>Do you wish to continue?","OK",claim,
                        current -> equipmentDissolve(p,deviceSlot,targetSlot,targetId,current));
                return;
            case AUGMENTATION_DISSOLVER:
                int dissolved=Native950AugmentationDissolver.outputId(target);
                if(dissolved<0){p.sendMessage("You can't remove augmentation from this item.");return;}
                Native950InventionConfirmUi.open(p,deviceSlot,targetSlot,"Remove augmentation",
                        "You are about to remove the augmentation from: "+Native950Production.name(targetId)+"<br><br>This will change into: "+Native950Production.name(dissolved)+".<br><br>The augmentor, installed gizmos and item experience will be lost.<br><br>This cannot be undone.<br><br>Do you wish to continue?","OK",claim,
                        current -> augmentationDissolve(p,deviceSlot,targetSlot,targetId,current));
                return;
            case EQUIPMENT_SEPARATOR:
                if (count == 0) { p.sendMessage("That item has no gizmos to separate."); return; }
                if (Native950ChargePack.itemLevel(p, target) < 15) { p.sendMessage("The item must be level 15 or higher to use an equipment separator."); return; }
                Native950InventionConfirmUi.open(p,deviceSlot,targetSlot,"Separate equipment",
                        "You are about to separate the gizmos from: "+Native950Production.name(targetId)+"<br><br>This will return all installed gizmos. The item will keep its augmentation and experience.<br><br>Do you wish to continue?","OK",claim,
                        current -> separate(p,deviceSlot,targetSlot,targetId,current,random.nextDouble()));
                return;
            default:
        }
    }

    static String describe(Gizmo g) {
        List<com.rs.game.player.actions.invention.InventionData.Perk> perks = new ArrayList<>();
        for (com.rs.game.player.actions.invention.InventionData.Perk perk : g.getPerks()) if (perk != null) perks.add(perk);
        String s = Native950InventionGizmos.describe(perks);
        return s.isEmpty() ? "no perks" : s;
    }

    static boolean dissolveGizmo(Player p, int deviceSlot, int targetSlot, int targetId, int index, BooleanSupplier claim) {
        if (!claim.getAsBoolean()) return false;
        Item target = p.getInventory().getItem(targetSlot);
        Item output = Native950ItemState.copy(target);
        output.getInventionData().getGizmos()[index] = null;
        if (!Native950InventionItems.exchange(p, new int[]{targetSlot, deviceSlot}, new int[]{targetId, GIZMO_DISSOLVER}, new int[]{1, 1},
                new Item[]{output}, claim)) return false;
        p.getInventory().refresh();
        p.sendMessage("You dissolve a gizmo from your item.");
        return true;
    }

    static boolean equipmentDissolve(Player p, int deviceSlot, int targetSlot, int targetId, BooleanSupplier claim) {
        if (!claim.getAsBoolean()) return false;
        List<Item> gizmos = gizmos(p.getInventory().getItem(targetSlot));
        if (!Native950InventionItems.exchange(p, new int[]{targetSlot, deviceSlot}, new int[]{targetId, EQUIPMENT_DISSOLVER}, new int[]{1, 1},
                gizmos.toArray(new Item[0]), claim)) { p.sendMessage("You need backpack space for the gizmos."); return false; }
        p.getInventory().refresh();
        p.sendMessage("The item is destroyed and its gizmos are returned.");
        return true;
    }

    static boolean augmentationDissolve(Player p, int deviceSlot, int targetSlot, int targetId, BooleanSupplier claim) {
        if (!claim.getAsBoolean()) return false;
        Item target=p.getInventory().getItem(targetSlot);
        int original=Native950AugmentationDissolver.outputId(target);
        if(original<=0)return false;
        if (!Native950InventionItems.exchange(p, new int[]{targetSlot, deviceSlot}, new int[]{targetId, AUGMENTATION_DISSOLVER}, new int[]{1, 1},
                new Item[]{new Item(original, 1)}, claim)) return false;
        p.getInventory().refresh();
        p.sendMessage("The augmentation dissolves, leaving "+Native950Production.name(original)+".");
        return true;
    }

    /** Wiki: the separator is saved 25% of the time above level 17 and 50% above 19. */
    static boolean separatorSaved(int level, double roll) { return level >= 19 ? roll < 0.5 : level >= 17 && roll < 0.25; }

    static boolean separate(Player p, int deviceSlot, int targetSlot, int targetId, BooleanSupplier claim, double roll) {
        if (!claim.getAsBoolean()) return false;
        Item target = p.getInventory().getItem(targetSlot);
        int level = Native950ChargePack.itemLevel(p, target);
        if (level < 15) return false;
        List<Item> outputs = new ArrayList<>();
        Item bare = Native950ItemState.copy(target);
        java.util.Arrays.fill(bare.getInventionData().getGizmos(), null);
        outputs.add(bare);
        outputs.addAll(gizmos(target));
        boolean saved = separatorSaved(level, roll);
        if (saved) outputs.add(new Item(EQUIPMENT_SEPARATOR, 1));
        if (!Native950InventionItems.exchange(p, new int[]{targetSlot, deviceSlot}, new int[]{targetId, EQUIPMENT_SEPARATOR}, new int[]{1, 1},
                outputs.toArray(new Item[0]), claim)) { p.sendMessage("You need backpack space for the gizmos."); return false; }
        p.getInventory().refresh();
        p.sendMessage("The gizmos are separated from the item." + (saved ? " Your equipment separator was not consumed." : ""));
        return true;
    }
}
