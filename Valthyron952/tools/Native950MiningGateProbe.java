package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;

/**
 * Fourth-pass Mining audit probe (read-only). Usage:
 *   Native950MiningGateProbe <950-flat-cache-directory>
 * Prints, for every item the fourth-pass plan routes through the native backpack menu, whether
 * Native950InventoryMenu.usesOrdinaryOperations admits it (the router rejects special menus before
 * any skill branch runs), its item category, stackability and inventory options; and for every rock
 * object family the plan admits, the definition size/clip so vein (wall) admission can be planned.
 */
public final class Native950MiningGateProbe {
    private static final int[] ITEMS = {
        44779, 44781, 44783, 44785, 44787, 44789, 44791, 44793, 44795, 44797, 57172, // ore boxes
        44816, 44817, 44818, // geodes
        44799, 44801, 44804, 44813, 57174, 59209, // spirits
        32262, 1436, 7936, 3211, 21345, 57175, 59207, 58997, // outputs
        21340, 29522, 46578, 20780, 20786, 45156, 57391, 57195, 14107, 21405, 36537 // pickaxes
    };
    private static final int[] OBJECTS = {
        113146, 112917, 112928, 112943, 112967, 112992, 2491, 16684, 113009, 113010, 113016, 130767, 133400, 112893, 112966, 112998
    };

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        System.out.println("id\tname\tordinaryOps\tcategory\tstackable\tequipSlot\toptions\t6799\t4840");
        for (int id : ITEMS) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println(id + "\t" + d.getName() + "\t" + Native950InventoryMenu.usesOrdinaryOperations(id) + "\t" + d.itemCategory
                    + "\t" + d.isStackable() + "\t" + d.getEquipSlot() + "\t" + Arrays.toString(d.inventoryOptions)
                    + "\t" + d.getCSOpcode(6799) + "\t" + d.getCSOpcode(4840));
        }
        System.out.println();
        System.out.println("objectId\tname\tsizeX\tsizeY\tclipType\toptions\ttransforms\tloaded");
        for (int id : OBJECTS) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println(id + "\t" + d.name + "\t" + d.sizeX + "\t" + d.sizeY + "\t" + d.clipType + "\t" + Arrays.toString(d.options)
                    + "\t" + (d.transforms == null ? "-" : Arrays.toString(d.transforms)) + "\t" + d.loaded);
        }
    }
}
