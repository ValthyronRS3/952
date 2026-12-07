package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;

/**
 * Round 5. Identifies the one action bar component the 22 September live capture shows the client
 * sending: {@code Interface action 1430:59 option=1 slot=-1}. The user's report in the same session
 * mentions an auto-retaliate toggle that does nothing, so it matters whether 1430:59 is that toggle
 * or something else. It is not: its own {@code onOp} hook names the component it acts on.
 */
public final class ActionBarToggleProbe {
    private ActionBarToggleProbe() { }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        IComponentDefinitions[] face = IComponentDefinitions.getInterface(1430);
        for (int i : new int[] {6, 55, 56, 57, 58, 59, 60}) {
            IComponentDefinitions c = face[i];
            if (c == null) { System.out.println("1430:" + i + " <absent>"); continue; }
            System.out.println("1430:" + i
                    + " type=" + c.type
                    + " sprite=" + c.graphicId
                    + " ops=" + (c.ops == null ? "-" : Arrays.toString(c.ops))
                    + " onOp=" + (c.onOptHook == null ? "-" : Arrays.toString(c.onOptHook))
                    + " onLoad=" + (c.onLoadHook == null ? "-" : Arrays.toString(c.onLoadHook))
                    + " onVarpTransmit=" + (c.onVarpTransmitHook == null ? "-" : Arrays.toString(c.onVarpTransmitHook))
                    + " varpTransmit=" + (c.varpTransmitList == null ? "-" : Arrays.toString(c.varpTransmitList)));
        }
        System.out.println("hash (1430<<16)|56 = " + ((1430 << 16) | 56)
                + "; (1430<<16)|57 = " + ((1430 << 16) | 57));
    }
}
