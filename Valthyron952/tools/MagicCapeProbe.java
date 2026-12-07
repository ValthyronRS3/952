import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
/** SKILLS11P2 magic: worn-menu params (528-531, 1211) of the Magic capes. */
public class MagicCapeProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int id : new int[] {9762, 9763, 31273, 10644}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            StringBuilder s = new StringBuilder(id + " " + d.getName());
            for (int p : new int[] {528, 529, 530, 531, 1211}) s.append(" | ").append(p).append('=').append(d.clientScriptData == null ? null : d.clientScriptData.get(p));
            System.out.println(s);
        }
    }
}
