package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;

import java.nio.file.Paths;
import java.util.Arrays;

/** Focused Perils of Ice Mountain scenery / item option probe. */
public class PoimProbe4 {
    static void scan(int x1, int y1, int x2, int y2, int plane, String label) {
        System.out.println("--- " + label + " ---");
        for (int x = x1; x <= x2; x++) for (int y = y1; y <= y2; y++) {
            Region r = World.getRegion(new WorldTile(x, y, plane).getRegionId(), true);
            for (int slot = 0; slot < 4; slot++) {
                WorldObject o = r.getObjectWithSlot(plane, x & 63, y & 63, slot);
                if (o == null) continue;
                ObjectDefinitions d = o.getDefinitions();
                if (d == null) continue;
                String[] opts = d.options;
                boolean interesting = false;
                if (opts != null) for (String op : opts)
                    if (op != null && (op.equalsIgnoreCase("Search") || op.equalsIgnoreCase("Take")
                            || op.equalsIgnoreCase("Water") || op.equalsIgnoreCase("Open")
                            || op.equalsIgnoreCase("Look-inside") || op.toLowerCase().contains("tent")))
                        interesting = true;
                String name = d.name == null ? "" : d.name;
                if (!interesting && !name.toLowerCase().contains("bush") && !name.toLowerCase().contains("rose")
                        && !name.toLowerCase().contains("tent") && !name.toLowerCase().contains("crate")
                        && !name.toLowerCase().contains("dying"))
                    continue;
                System.out.println(o.getId() + " @" + x + "," + y + "," + plane + " name=" + name
                        + " opts=" + Arrays.toString(opts) + " vb=" + d.configFileId);
            }
        }
    }

    static void item(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        System.out.println("item " + id + " name=" + d.getName()
                + " inv=" + Arrays.toString(d.inventoryOptions)
                + " examine=" + d.getExamine()
                + " p58=" + d.getCSOpcode(58) + " p4242=" + d.getCSOpcode(4242, -1)
                + " p22=" + d.getCSOpcode(22) + " p19=" + d.getCSOpcode(19)
                + " p21=" + d.getCSOpcode(21) + " p17=" + d.getCSOpcode(17)
                + " equip=" + d.getEquipSlot());
        // dump common choice-style params for skills Construction(22)/Farming(19)/Hunter(21)/Thieving(17)
        int[] params = {4018,4019,4020,4021,4022,4023,4024,4025,4026,4027,7946,  // combat CHOICE_PARAMS
                4030,4031,4032,4033,4034,4035,4036,4037,4038,4039,4040,4041,4042,4043,4044,4045};
        StringBuilder sb = new StringBuilder("  choice-ish:");
        for (int p : params) {
            int v = d.getCSOpcode(p);
            if (v != 0) sb.append(" ").append(p).append("=").append(v);
        }
        System.out.println(sb);
    }

    static void bushDefs() {
        System.out.println("--- defs named Bush/Dying/Tent with Search/Take/Water ---");
        for (int id = 0; id < 120000; id++) {
            ObjectDefinitions d;
            try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Exception e) { continue; }
            if (d == null || d.name == null || d.name.equals("null")) continue;
            String n = d.name.toLowerCase();
            boolean nameHit = n.equals("bush") || n.contains("dying rose") || n.equals("roses")
                    || n.contains("tent remain") || n.equals("tent") || n.contains("wrecked");
            if (!nameHit) continue;
            System.out.println(id + " name=" + d.name + " opts=" + Arrays.toString(d.options)
                    + " vb=" + d.configFileId + " size=" + d.sizeX + "x" + d.sizeY);
        }
    }

    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        System.out.println("=== items ===");
        for (int id : new int[]{13227, 13228, 13229, 13230, 13231, 13232, 13233, 13234, 41216})
            item(id);
        bushDefs();
        scan(2975, 3415, 3010, 3460, 0, "road south of ice mountain");
        scan(3040, 3495, 3060, 3515, 0, "monastery garden");
        scan(3005, 3488, 3035, 3525, 0, "ice mountain / oracle / black knights");
        scan(2990, 3440, 3010, 3460, 0, "power station surface");
        scan(3025, 9840, 3040, 9860, 0, "mine chest");
    }
}
