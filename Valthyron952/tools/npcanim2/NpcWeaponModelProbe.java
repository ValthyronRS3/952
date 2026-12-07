package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Stream npcanim2. A creature that carries no parameter 2816 still SHOWS what it is holding: its
 * definition's {@code models} array is the set of models the client builds the creature from, and a
 * wielded weapon is the item's own worn model. This probe builds the reverse index
 * (worn model id -&gt; the items that wear it, with each item's weapon struct from parameter 686) and
 * reports, for every NPC id named on the command line, which of its models is a weapon's worn model
 * and what attack sequence that weapon's struct publishes.
 *
 * Run it first on a creature whose weapon is already known from 2816 (Falador guard 9, sword
 * struct 14923) to show the method reproduces the known answer before it is used on a creature that
 * has no 2816.
 *
 * Usage: NpcWeaponModelProbe &lt;cache&gt; [npcId ...]
 */
public final class NpcWeaponModelProbe {
    private NpcWeaponModelProbe() { }

    static final class Wearer {
        final int itemId; final String name; final Integer struct; final String slot;
        Wearer(int itemId, String name, Integer struct, String slot) {
            this.itemId = itemId; this.name = name; this.struct = struct; this.slot = slot;
        }
        public String toString() { return name + "#" + itemId + "(" + slot + ",struct686=" + struct + ")"; }
    }

    static Integer itemStruct(ItemDefinitions item) {
        Object value = item.clientScriptData == null ? null : item.clientScriptData.get(Integer.valueOf(686));
        return value instanceof Integer ? (Integer) value : null;
    }

    static Integer structParam(int struct, int key) {
        RS3GeneralRequirementMap map;
        try { map = RS3GeneralRequirementMap.getMap(struct); } catch (RuntimeException broken) { return null; }
        if (map == null || map.getValues() == null) return null;
        Object value = map.getValues().get(Long.valueOf(key));
        return value instanceof Integer ? (Integer) value : null;
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Map<Integer, List<Wearer>> byModel = new HashMap<Integer, List<Wearer>>();
        int items = com.rs.utils.Utils.getItemDefinitionsSize();
        int indexed = 0;
        for (int id = 0; id < items; id++) {
            ItemDefinitions item;
            try { item = ItemDefinitions.getItemDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (item == null || item.getName() == null || "null".equals(item.getName())) continue;
            Integer struct = itemStruct(item);
            int[] models = { item.maleEquip1, item.femaleEquip1, item.maleEquip2, item.femaleEquip2 };
            String[] slots = { "maleEquip1", "femaleEquip1", "maleEquip2", "femaleEquip2" };
            for (int s = 0; s < models.length; s++) {
                if (models[s] < 0) continue;
                List<Wearer> list = byModel.get(Integer.valueOf(models[s]));
                if (list == null) { list = new ArrayList<Wearer>(); byModel.put(Integer.valueOf(models[s]), list); }
                if (list.size() < 24) list.add(new Wearer(id, item.getName().trim(), struct, slots[s]));
                indexed++;
            }
        }
        System.out.println("indexed worn-model entries = " + indexed + " over " + byModel.size() + " distinct models");

        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            NPCDefinitions d;
            try { d = NPCDefinitions.getNPCDefinitions(id); } catch (RuntimeException broken) { d = null; }
            if (d == null) { System.out.println("npc " + id + " ABSENT"); continue; }
            System.out.println("=== npc " + id + " \"" + d.name + "\" level=" + d.combatLevel);
            if (d.models == null) { System.out.println("    (no models)"); continue; }
            StringBuilder all = new StringBuilder();
            for (int m : d.models) all.append(m).append(' ');
            System.out.println("    models: " + all);
            for (int m : d.models) {
                List<Wearer> wearers = byModel.get(Integer.valueOf(m));
                if (wearers == null) continue;
                StringBuilder line = new StringBuilder();
                Integer firstStruct = null;
                for (Wearer w : wearers) {
                    line.append(w).append(' ');
                    if (firstStruct == null) firstStruct = w.struct;
                }
                System.out.println("    model " + m + " is worn by: " + line);
                for (Wearer w : wearers) {
                    if (w.struct == null) continue;
                    System.out.println("        -> " + w.name + "#" + w.itemId + " struct " + w.struct
                            + " 2914=" + structParam(w.struct.intValue(), 2914)
                            + " 2917=" + structParam(w.struct.intValue(), 2917));
                    break;
                }
            }
        }
    }
}
