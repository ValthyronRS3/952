import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.client.Native950CacheItems;
import java.nio.file.Paths;
import java.security.MessageDigest;

/** Read-only item definition evidence; accepts explicit item IDs from the paired dump. */
public final class CombatEquipment950Probe {
    public static void main(String[] args)throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        System.out.println("id\tslot\tnoted\tname\tsha256");
        for(int i=1;i<args.length;i++) {
            int id=Integer.parseInt(args[i]);ItemDefinitions d=Native950CacheItems.definition(id);
            byte[] raw=Cache.STORE.getIndexes()[19].getFile(id>>>8,id&255);
            StringBuilder hex=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hex.append(String.format("%02x",b&255));
            System.out.println(id+"\t"+d.equipSlot+"\t"+d.isNoted()+"\t"+d.getName()+"\t"+hex);
        }
    }
}
