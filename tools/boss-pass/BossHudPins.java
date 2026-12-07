import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Generates explicitly selected, name-proven HUD manifest rows from the read-only paired cache. */
public final class BossHudPins {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i=2;i<args.length;i++) {
            String[] p=args[i].split(":");
            Path path=Paths.get(args[1],p[0],"presentation.tsv");
            List<String> rows=new ArrayList<>(Files.readAllLines(path,StandardCharsets.UTF_8));
            for(String value:p[1].split(",")) {
                int id=Integer.parseInt(value);
                Object name=RS3GeneralRequirementMap.getMap(id).getValue(8849);
                if(!(name instanceof String))throw new IllegalStateException("Missing HUD name "+id);
                byte[] raw=Cache.STORE.getIndexes()[22].getFile(id>>5,id&31);
                StringBuilder hash=new StringBuilder();
                for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                String prefix="HUD\t"+id+"\t";
                if(rows.stream().anyMatch(r->r.startsWith(prefix)))throw new IllegalStateException("Already pinned "+id);
                rows.add(prefix+hash+"\ta\tCache 2721 struct "+id+" param 8849="+name+"; tools/boss-pass/hud-structs-2721.txt\tBoss pass 2026-09-29: live encounter health on retail bar 1181");
            }
            Files.write(path,rows,StandardCharsets.UTF_8);
        }
        System.exit(0);
    }
}
