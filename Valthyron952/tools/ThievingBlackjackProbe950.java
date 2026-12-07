import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;

/**
 * Fourth pass: dump the 950 definitions of every wieldable blackjack, so the knock-out binding uses
 * confirmed identities and so any weapon-animation id the definition itself publishes can be used
 * instead of a guessed sequence.
 */
public final class ThievingBlackjackProbe950 {

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] ids = {4599, 4600, 6408, 6410, 6412, 6414, 6416, 6418, 6420, 18644};
        for (int id : ids) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            if (d == null || !d.loaded) { System.out.println(id + "\tMISSING"); continue; }
            System.out.println(id + "\t" + d.name + "\tequip=" + d.getEquipSlot() + "/" + d.getEquipType()
                    + "\toptions=" + Arrays.toString(d.inventoryOptions)
                    + "\tparams=" + (d.clientScriptData == null ? "-" : d.clientScriptData.toString()));
        }
    }
}
