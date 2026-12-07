package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;

import java.nio.file.Paths;

/** SKILLS15 woodcutting: varbit -> base varp and bit range. Args: <cache> id,id */
public final class Native950WoodcuttingSkills15VarbitProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (String s : args[1].split(",")) {
            int id = Integer.parseInt(s.trim());
            VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(id);
            System.out.println("varbit\t" + id + "\t" + (d == null ? "ABSENT" : "base=" + d.baseVar + " start=" + d.startBit + " end=" + d.endBit));
        }
        System.exit(0);
    }
}
