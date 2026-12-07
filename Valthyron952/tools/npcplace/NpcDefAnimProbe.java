import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.player.client.Native950NpcCombatAnimations;

import java.nio.file.Paths;

/** Dump the opcode-134 animation-like fields and renderEmote of specific NPC definitions. */
public final class NpcDefAnimProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            if (raw == null) { System.out.println(id + " missing"); continue; }
            NPCDefinitions d = NPCDefinitions.decodeStrict947(id, raw, null);
            System.out.println(id + " " + d.name + " size=" + d.size + " level=" + d.combatLevel
                    + " render=" + d.renderEmote
                    + " | f3029=" + d.anInt3029 + "(c" + Native950NpcCombatAnimations.durationCycles(d.anInt3029) + ")"
                    + " f3065=" + d.anInt3065 + "(c" + Native950NpcCombatAnimations.durationCycles(d.anInt3065) + ")"
                    + " f3050=" + d.anInt3050 + "(c" + Native950NpcCombatAnimations.durationCycles(d.anInt3050) + ")"
                    + " f3042=" + d.anInt3042 + "(c" + Native950NpcCombatAnimations.durationCycles(d.anInt3042) + ")"
                    + " extra=" + d.anInt3068);
        }
    }
}
