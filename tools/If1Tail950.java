import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.network.io.InputStream;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;

/** Dump the unread tail of IF1 components that stop early, to identify the block. */
public final class If1Tail950 {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int want = a.length > 1 ? Integer.parseInt(a[1]) : 44;
        int shown = 0;
        Map<Integer,Integer> firstByte = new TreeMap<>();
        for (int id = 0; id < 2200 && shown < 6; id++) {
            int size; try { size = Utils.getInterfaceDefinitionsComponentsSize(id); } catch (Throwable t) { continue; }
            for (int c = 0; c < size && shown < 6; c++) {
                byte[] data; try { data = Cache.STORE.getIndexes()[3].getFile(id, c); } catch (Throwable t) { continue; }
                if (data == null || data.length == 0 || data[0] == -1) continue;
                IComponentDefinitions d = new IComponentDefinitions();
                d.ihash = c + (id << 16);
                InputStream in = new InputStream(data);
                try { d.decode(in); } catch (Throwable t) { continue; }
                int rem = in.getRemaining();
                if (rem != want) continue;
                int off = data.length - rem;
                firstByte.merge(data[off] & 255, 1, Integer::sum);
                if (shown < 6) {
                    StringBuilder hex = new StringBuilder();
                    for (int i = off; i < data.length; i++) hex.append(String.format("%02x ", data[i] & 255));
                    System.out.println("iface " + id + " comp " + c + " type=" + d.type + " len=" + data.length
                        + " parsed=" + off + " tail=" + rem);
                    System.out.println("   " + hex.toString().trim());
                    shown++;
                }
            }
        }
        // Wider sweep: what byte starts the tail, across every component with this leftover?
        firstByte.clear();
        int total = 0;
        for (int id = 0; id < 2200; id++) {
            int size; try { size = Utils.getInterfaceDefinitionsComponentsSize(id); } catch (Throwable t) { continue; }
            for (int c = 0; c < size; c++) {
                byte[] data; try { data = Cache.STORE.getIndexes()[3].getFile(id, c); } catch (Throwable t) { continue; }
                if (data == null || data.length == 0 || data[0] == -1) continue;
                IComponentDefinitions d = new IComponentDefinitions();
                d.ihash = c + (id << 16);
                InputStream in = new InputStream(data);
                try { d.decode(in); } catch (Throwable t) { continue; }
                if (in.getRemaining() != want) continue;
                total++;
                firstByte.merge(data[data.length - in.getRemaining()] & 255, 1, Integer::sum);
            }
        }
        System.out.println();
        System.out.println("components with a " + want + "-byte tail: " + total);
        System.out.println("first tail byte histogram: " + firstByte);
    }
}
