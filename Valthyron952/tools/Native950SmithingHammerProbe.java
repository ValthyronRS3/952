import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.security.MessageDigest;
public class Native950SmithingHammerProbe {
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{2347,32640,32641,32208,39652,39653,39654,39655,39656,50158,50159,50160,34280,34281}) {
   ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   System.out.println(id+" "+d.name+" inv="+java.util.Arrays.toString(d.inventoryOptions)+" worn="+java.util.Arrays.toString(d.getEquipmentOptions()));
   for(int p:new int[]{3382,3384,3385,5524,5525,5551,5772})System.out.println(p+"="+d.getCSOpcode(p,-1)); System.out.println("slot="+d.getEquipSlot()+", stack="+d.stackable+", category="+d.itemCategory+", type="+com.rs.game.player.client.Native950EquipmentTypes.resolve(id));
   byte[] raw=Cache.STORE.getIndexes()[19].getFile(id>>>8,id&255);StringBuilder hash=new StringBuilder();
   for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
   System.out.println("item."+id+"="+hash);
  }
 }
}
