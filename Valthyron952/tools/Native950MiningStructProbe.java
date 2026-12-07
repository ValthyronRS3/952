package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;

import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

/** Read-only decode of the structs that 950 mining items reference (param 7800 on ores, 7796/8521 on pickaxes). */
public final class Native950MiningStructProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] oreItems = {436, 438, 440, 442, 444, 447, 449, 451, 453, 44820, 44822, 44824, 44826, 44828, 21778, 44830, 44832,
                57175, 57177, 57179, 57181, 57183, 57185, 57187, 57189, 57191, 57193, 59207, 32262};
        int[] pickItems = {1265, 1267, 45467, 45494, 45521, 45548, 13661, 14107, 15259, 20786, 46578, 46372, 32646, 45154, 29522, 45642, 44834, 57391, 57195, 21340, 16295, 16315};
        System.out.println("== ore structs via item param 7800");
        for (int id : oreItems) dump(id, 7800);
        System.out.println("== pickaxe structs via item param 7796");
        for (int id : pickItems) dump(id, 7796);
        System.out.println("== pickaxe structs via item param 8521");
        for (int id : pickItems) dump(id, 8521);
        System.out.println("== stone spirit param 7797 values");
        for (int id : new int[]{44799, 44800, 44801, 44802, 44803, 44804, 44805, 44806, 44807, 44808, 44809, 44810, 44811, 44812, 44813, 44814, 44815, 57174, 59209})
            System.out.println(id + " " + ItemDefinitions.getItemDefinitions(id).getName() + " 7797=" + ItemDefinitions.getItemDefinitions(id).getCSOpcode(7797, -1));
    }

    private static void dump(int itemId, int param) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(itemId);
        int struct = d.getCSOpcode(param, -1);
        StringBuilder b = new StringBuilder(itemId + " " + d.getName() + " param" + param + "=" + struct + " -> ");
        if (struct > 0) {
            RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(struct);
            if (m == null || m.getValues() == null) b.append("(no struct)");
            else {
                TreeMap<Long, Object> sorted = new TreeMap<>(m.getValues());
                for (Map.Entry<Long, Object> e : sorted.entrySet()) b.append(e.getKey()).append('=').append(e.getValue()).append(' ');
            }
        }
        System.out.println(b.toString().trim());
    }
}
