import com.rs.cache.Cache;
import com.rs.game.player.client.Native950QuestCatalog;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * Prints the 950 quest catalogue key, definition id, raw-definition SHA-256 and name of every quest
 * whose name contains one of the arguments. The navigation table's {@code quest:} requirement term
 * names a catalogue key, so the key has to be taken from the cache by name, never guessed.
 *
 * Usage: NavigationQuestKeys &lt;cache&gt; [name fragment ...]
 */
public class NavigationQuestKeys {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all()) {
            boolean wanted = args.length < 2;
            for (int i = 1; i < args.length; i++)
                if (q.name.toLowerCase(Locale.ROOT).contains(args[i].toLowerCase(Locale.ROOT))) wanted = true;
            if (!wanted) continue;
            byte[] raw = Cache.STORE.getIndexes()[2].getFile(35, q.id);
            StringBuilder hex = new StringBuilder();
            for (byte b : md.digest(raw)) hex.append(String.format("%02x", b & 255));
            System.out.println("key=" + q.key + " defId=" + q.id + " members=" + q.members
                    + " points=" + q.points + " sha256=" + hex + " name=" + q.name);
        }
    }
}
