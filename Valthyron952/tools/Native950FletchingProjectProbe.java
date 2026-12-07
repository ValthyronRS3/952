import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Map;

/** Read-only evidence for unfinished Fletching projects in the paired cache. */
public final class Native950FletchingProjectProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] ids={58111,58064,58066,58067,58068,58069,58070,58072,58046,58048,58049,58050,58051,58052,58054,58055,58057,58058,58059,58060,58061,58063,58250,946,32635,32636};
        for(int id:ids){
            ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
            System.out.println("ITEM "+id+" "+d.name+" options="+java.util.Arrays.toString(d.inventoryOptions));
            for(int p=2600;p<2800;p++){int n=d.getCSOpcode(p,Integer.MIN_VALUE);if(n!=Integer.MIN_VALUE)System.out.print(p+"="+n+" ");}
            System.out.println();
            pin("item",id,19,8);
        }
        for(int id:new int[]{114907,125717,125718,128564,131891,131892,131893}){
            ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("OBJECT "+id+" "+d.name+" options="+java.util.Arrays.toString(d.options));
            pin("object",id,16,8);
        }
        pin("sequence",24939,20,7);
    }
    private static void pin(String kind,int id,int index,int shift)throws Exception{
        byte[] bytes=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));
        StringBuilder hex=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))hex.append(String.format("%02x",b&255));
        System.out.println(kind+"."+id+"="+hex);
    }
}
