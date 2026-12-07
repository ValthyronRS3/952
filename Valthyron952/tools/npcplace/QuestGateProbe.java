import com.rs.cache.Cache;
import com.rs.game.player.client.Native950QuestCatalog;

import java.nio.file.Paths;

/**
 * Whether the 950 cache's own quest catalogue names the quests the Menaphos rows are gated behind,
 * so the phase-2 gating decision can be stated against the catalogue rather than against a guess.
 *
 * <p>Usage: {@code QuestGateProbe <cache> [name fragment...]}
 */
public final class QuestGateProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        System.out.println("catalogue size = " + Native950QuestCatalog.all().size());
        for (int i = 1; i < args.length; i++) {
            String want = args[i].toLowerCase();
            boolean found = false;
            for (Native950QuestCatalog.Quest quest : Native950QuestCatalog.all())
                if (quest.name != null && quest.name.toLowerCase().contains(want)) {
                    System.out.println("  MATCH \"" + args[i] + "\" -> key=" + quest.key + " name=" + quest.name
                            + " points=" + quest.points);
                    found = true;
                }
            if (!found) System.out.println("  no catalogue entry contains \"" + args[i] + "\"");
        }
    }
}
