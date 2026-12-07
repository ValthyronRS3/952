import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;

/** Read-only evidence for common water-container conversions in the installed cache. */
public final class WaterUtilityCacheProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] items = {229,227,1923,1921,1925,1929,1935,1937,7728,4458,
                5331,5333,5334,5335,5336,5337,5338,5339,5340,1823,1825,1827,1829,1831};
        for (int id : items) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            byte[] bytes = Cache.STORE.getIndexes()[19].getFile(id >>> 8,id & 255);
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(bytes)) hash.append(String.format("%02x",b & 255));
            System.out.println("ITEM\t"+id+"\t"+d.name+"\tnoted="+d.noted+"\tcategory="+d.getCSOpcode(2640,-1)
                +"\tinput="+d.getCSOpcode(2655,-1)+"\tquantity="+d.getCSOpcode(2665,-1)
                +"\tlevel="+d.getCSOpcode(2645,-1)+"\txp10="+d.getCSOpcode(2697,-1)+"\tsha256="+hash);
        }
        for (int id : new int[]{11661,14352,14353,24161,24214,26945,34496,34547,34579,36781,45299,66664,67063,67270,85042,95604,96497,96498,96499,96500,99779,110282,114248}) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("OBJECT\t"+id+"\t"+d.name+"\t"+Arrays.toString(d.options));
        }
        System.exit(0);
    }
}
