import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.Paths;
import java.util.*;

/** Dumps every 950 production record whose category param 2640 is Fletching (19). */
public final class FletchingProbe {
    static String name(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        return d == null || !d.loaded ? "?" : d.name;
    }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int type = args.length > 1 ? Integer.parseInt(args[1]) : 19;
        int count = 0;
        for (int id = 0; id < 65535; id++) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            if (d == null || !d.loaded) continue;
            if (d.getCSOpcode(2640, 0) != type) continue;
            int output = d.getCSOpcode(2989, id);
            ItemDefinitions reward = ItemDefinitions.getItemDefinitions(output);
            int level = d.getCSOpcode(2645, 0), qty = d.getCSOpcode(2653, 1), xp = d.getCSOpcode(2697, reward.getCSOpcode(2697, -1));
            StringBuilder sb = new StringBuilder();
            sb.append("REC ").append(id).append(" '").append(d.name).append("' -> ").append(output).append(" '").append(reward.name)
              .append("' lvl=").append(level).append(" qty=").append(qty).append(" xp=").append(xp / 10.0)
              .append(" rewardType=").append(reward.getCSOpcode(2696, 0)).append(" sec2641=").append(d.getCSOpcode(2641, 0))
              .append(" sec2698=").append(reward.getCSOpcode(2698, 0));
            sb.append(" in=[");
            for (int i = 0; i < 10; i++) {
                int input = d.getCSOpcode(2655 + i, 0), amount = d.getCSOpcode(2665 + i, 0);
                if (input != 0) sb.append(amount).append("x").append(input).append("'").append(name(input)).append("' ");
            }
            sb.append("] alt=[");
            for (int i = 0; i < 10; i++) {
                int struct = d.getCSOpcode(2675 + i, 0);
                if (struct == 0) continue;
                sb.append("struct").append(struct).append("{");
                RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(struct);
                for (int n = 0; n < 10; n++) {
                    int input = m.getIntValue(2655 + n), amount = m.getIntValue(2665 + n);
                    if (input > 0 && input < 65535) sb.append(amount).append("x").append(input).append("'").append(name(input)).append("' ");
                }
                sb.append("} ");
            }
            sb.append("] tools=[");
            for (int i = 0; i < 3; i++) { int tool = d.getCSOpcode(2650 + i, 0); if (tool > 0) sb.append(tool).append("'").append(name(tool)).append("' "); }
            sb.append("] other=[");
            for (int p = 2640; p < 2700; p++) {
                if (p == 2640 || p == 2645 || p == 2653 || (p >= 2655 && p <= 2684) || (p >= 2650 && p <= 2652)) continue;
                int v = d.getCSOpcode(p, Integer.MIN_VALUE);
                if (v != Integer.MIN_VALUE) sb.append(p).append("=").append(v).append(" ");
            }
            sb.append("] opts=").append(Arrays.toString(d.inventoryOptions)).append(" stack=").append(d.isStackable());
            System.out.println(sb);
            count++;
        }
        System.out.println("TOTAL " + count);
    }
}
