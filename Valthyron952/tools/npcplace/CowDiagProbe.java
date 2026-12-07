import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.RenderAnimDefinitions;
import com.rs.game.player.client.Native950NpcCombatAnimations;

import java.nio.file.Paths;
import java.util.Arrays;

/** Cow diagnosis: model ids per cow variant plus the render-animation set's own sequence ids. */
public final class CowDiagProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (String s : args[1].split(",")) {
            int id = Integer.parseInt(s);
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            NPCDefinitions d = NPCDefinitions.decodeStrict947(id, raw, null);
            System.out.println("npc " + id + " " + d.name + " render=" + d.renderEmote
                    + " models=" + Arrays.toString(d.models));
            RenderAnimDefinitions r = RenderAnimDefinitions.getRenderAnimDefinitions(d.renderEmote);
            if (r == null) { System.out.println("   render def missing"); continue; }
            System.out.println("   stand=" + r.standAnimation + "(c" + Native950NpcCombatAnimations.durationCycles(r.standAnimation)
                    + ") moveType1=" + r.moveType1Anim + "(c" + Native950NpcCombatAnimations.durationCycles(r.moveType1Anim)
                    + ") run=" + r.runAnimation + "(c" + Native950NpcCombatAnimations.durationCycles(r.runAnimation) + ")");
            System.out.println("   loopAnimations=" + Arrays.toString(r.loopAnimations));
            System.out.println("   rotate90=" + r.rotate90Animation + " rotate180=" + r.rotate180Animation
                    + " rot90c=" + r.rotate90CounterAnimation + " runRot90=" + r.runRotate90Animation
                    + " runRot90c=" + r.runRotate90CounterAnimation);
            System.out.println("   type1_90=" + r.type1_90 + " type1_180=" + r.type1_180 + " t1_90c=" + r.type1_90_counter);
        }
    }
}
