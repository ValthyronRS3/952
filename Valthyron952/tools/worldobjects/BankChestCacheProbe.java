import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;

/** Definition census only; no banking behavior is inferred from the object's name alone. */
public final class BankChestCacheProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id=0; id<com.rs.utils.Utils.getObjectDefinitionsSize(); id++) {
            ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
            if (d.name!=null && (d.name.equalsIgnoreCase("Bank chest") || d.name.equalsIgnoreCase("Shantay chest"))) {
                System.out.println(id+"\t"+d.name+"\t"+Arrays.toString(d.options)+"\ttransforms="+Arrays.toString(d.transforms));
                StringBuilder hash=new StringBuilder();
                for(byte b:java.security.MessageDigest.getInstance("SHA-256").digest(Cache.STORE.getIndexes()[16].getFile(id>>>8,id&255))) hash.append(String.format("%02x",b&255));
                System.out.println("object."+id+"="+hash);
            }
        }
        System.exit(0);
    }
}
