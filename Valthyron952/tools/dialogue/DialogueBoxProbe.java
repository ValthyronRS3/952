package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import java.nio.file.Paths;

/**
 * Prints the 950 cache geometry of the chatbox dialogue text components the transcript pages are
 * written to (1184:10 NPC speech, 1191:10 player speech, 1186:3 message box, 1188 option rows),
 * so the harvester's page-length target rests on the component's own size instead of a guess.
 *
 * Run: t5_probe dialogue tools/dialogue/DialogueBoxProbe.java com.rs.game.player.client.DialogueBoxProbe
 */
public final class DialogueBoxProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[][] want = { { 1184, 4 }, { 1184, 10 }, { 1191, 4 }, { 1191, 10 }, { 1186, 3 },
                { 1188, 1 }, { 1188, 8 }, { 1188, 13 }, { 1188, 28 } };
        for (int[] w : want) {
            IComponentDefinitions[] all = IComponentDefinitions.getInterface(w[0]);
            if (all == null || w[1] >= all.length || all[w[1]] == null) { System.out.println(w[0] + ":" + w[1] + " absent"); continue; }
            IComponentDefinitions c = all[w[1]];
            System.out.println(w[0] + ":" + w[1] + " type=" + c.type + " base=" + c.baseWidth + "x" + c.baseHeight
                    + " size=" + c.width + "x" + c.height + " aspectW/H=" + c.aspectWidthType + "/" + c.aspectHeightType
                    + " pos=" + c.positionX + "," + c.positionY + " font=" + c.fontId + " parent=" + c.parentLayer
                    + " hidden=" + c.hidden + " text='" + c.text + "'");
            // Walk the parent chain (same interface) so a relative size can be resolved by hand.
            int parent = c.parentLayer, hops = 0;
            while (parent != -1 && hops++ < 6) {
                int index = parent & 0xffff;
                if ((parent >>> 16) != w[0] || index >= all.length || all[index] == null) { System.out.println("   parent " + parent + " outside " + w[0]); break; }
                IComponentDefinitions p = all[index];
                System.out.println("   parent " + w[0] + ":" + index + " type=" + p.type + " base=" + p.baseWidth + "x" + p.baseHeight
                        + " size=" + p.width + "x" + p.height + " aspectW/H=" + p.aspectWidthType + "/" + p.aspectHeightType);
                parent = p.parentLayer;
            }
        }
        System.out.println("interface 1184 components=" + IComponentDefinitions.getInterface(1184).length
                + ", 1191=" + IComponentDefinitions.getInterface(1191).length + ", 1186=" + IComponentDefinitions.getInterface(1186).length
                + ", 1188=" + IComponentDefinitions.getInterface(1188).length);
    }
}
