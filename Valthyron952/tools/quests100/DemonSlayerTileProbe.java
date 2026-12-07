import com.rs.cache.Cache;
import com.rs.game.World;
import java.nio.file.Paths;

/** Demon Slayer (quests100): isFloorFree for every source tile the quest places something on. Read-only. */
public class DemonSlayerTileProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int r : new int[]{10333, 10589, 12854, 12852}) World.getRegion(r, true);
        String[] rows = args[1].split(";");
        for (String row : rows) {
            String[] xy = row.split(",");
            int x = Integer.parseInt(xy[0].trim()), y = Integer.parseInt(xy[1].trim());
            System.out.println("TILE " + x + "," + y + " free=" + World.isFloorFree(0, x, y) + " free2=" + World.isFloorFree(0, x, y, 2) + " mask=" + Integer.toHexString(World.getMask(0, x, y)));
        }
    }
}
