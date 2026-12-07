import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.security.MessageDigest;
/** Audit-only probe 6: object 74862 (fire obelisk placed in the 950 map) name, options and pin hash. */
public class MagicAuditProbe6 {
 static String sha(byte[] b) throws Exception { StringBuilder h=new StringBuilder(); for(byte v:MessageDigest.getInstance("SHA-256").digest(b)) h.append(String.format("%02x",v&255)); return h.toString(); }
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{74862,2153,2151,2152,29415}){
   ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
   byte[] b=Cache.STORE.getIndexes()[16].getFile(id>>>8,id&255);
   System.out.println("object."+id+"="+(b==null?"MISSING":sha(b))+"  name="+d.name+" options="+java.util.Arrays.toString(d.options)+" size="+d.sizeX+"x"+d.sizeY);
  }
 }
}
