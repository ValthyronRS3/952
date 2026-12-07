import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.Arrays;

/** Let Them Eat Pie survey: lists the map objects of a box (id, name, options, type, rotation, multiloc) whose name matches a filter. */
public final class PieObjectScan {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int x0 = Integer.parseInt(args[1]), y0 = Integer.parseInt(args[2]), x1 = Integer.parseInt(args[3]), y1 = Integer.parseInt(args[4]);
        String filter = args.length > 5 ? args[5].toLowerCase() : "";
        for (int x = x0; x <= x1 + 64; x += 64) for (int y = y0; y <= y1 + 64; y += 64) World.getRegion(new WorldTile(Math.min(x, x1), Math.min(y, y1), 0).getRegionId(), true);
        for (int plane = 0; plane <= 3; plane++)
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int slot = 0; slot <= 3; slot++) {
                WorldObject o = World.getObjectWithSlot(new WorldTile(x, y, plane), slot);
                if (o == null) continue;
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                String name = d.name == null ? "null" : d.name;
                String[] ops = d.options == null ? new String[0] : d.options;
                boolean hasOp = false; for (String s : ops) if (s != null && !s.isEmpty() && !"null".equals(s)) hasOp = true;
                String line = o.getId() + "\t" + name + "\t" + x + "," + y + "," + plane + "\ttype=" + o.getType() + " rot=" + o.getRotation() + " size=" + d.sizeX + "x" + d.sizeY
                        + "\tops=" + Arrays.toString(ops) + (d.transforms != null ? "\tmulti varbit=" + d.configFileId + " varp=" + d.configId + " -> " + Arrays.toString(d.transforms) : "");
                if (filter.isEmpty() ? hasOp || d.transforms != null : line.toLowerCase().contains(filter)) System.out.println(line);
            }
        System.exit(0);
    }
}
