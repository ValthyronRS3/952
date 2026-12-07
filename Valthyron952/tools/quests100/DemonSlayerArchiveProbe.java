import com.rs.cache.Cache;
import java.nio.file.Paths;

/** Demon Slayer (quests100): index-5 map archive ids and files for the regions the quest relies on. Read-only. */
public class DemonSlayerArchiveProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.cache.filestore.store.Index maps = Cache.STORE.getIndexes()[5];
        for (int region : new int[]{10333, 10589, 12854, 12852}) {
            int rx = region >> 8, ry = region & 255, archive = com.rs.utils.Utils.getMapArchiveId(rx, ry);
            StringBuilder files = new StringBuilder();
            for (int f = 0; f < 8; f++) if (maps.fileExists(archive, f)) files.append(f).append(' ');
            System.out.println("REGION " + region + " (" + rx + "," + ry + ") archive " + archive + " files " + files);
        }
    }
}
