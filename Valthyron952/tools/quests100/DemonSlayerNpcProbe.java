import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;
import java.util.TreeMap;

/**
 * Demon Slayer (quests100): NPC/item definition facts for the ids the quest uses (names, menus, size, level, params,
 * the native combat catalogue's verdict). Read-only.
 * Run: q_probe demon-slayer tools/quests100/DemonSlayerNpcProbe.java DemonSlayerNpcProbe npc 16717 ... | item 2402 ...
 */
public class DemonSlayerNpcProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        boolean items = args.length > 1 && args[1].equals("item");
        for (int i = 2; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            if (items) {
                ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                System.out.println("ITEM " + id + " '" + d.getName() + "' inv=" + Arrays.toString(d.inventoryOptions) + " ground=" + Arrays.toString(d.groundOptions)
                        + " stack=" + d.isStackable() + " params=" + (d.clientScriptData == null ? "{}" : new TreeMap<>(d.clientScriptData)));
                continue;
            }
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            String verdict;
            try {
                com.rs.game.player.client.Native950NpcCombatCatalog.Resolution r = com.rs.game.player.client.Native950NpcCombatCatalog.inspectRunningCache(id);
                verdict = r.profile != null ? "PROFILE lp=" + r.profile : "REFUSED " + r.reason;
            } catch (Throwable t) { verdict = "ERR " + t; }
            System.out.println("NPC " + id + " '" + d.name + "' opts=" + Arrays.toString(d.menuOptions) + " size=" + d.size + " lvl=" + d.combatLevel
                    + " varbit=" + d.varbitId + " transforms=" + Arrays.toString(d.transformTo) + " render=" + d.renderEmote
                    + " params=" + (d.clientScriptData == null ? "{}" : new TreeMap<>(d.clientScriptData)) + "\n    catalog: " + verdict);
        }
    }
}
