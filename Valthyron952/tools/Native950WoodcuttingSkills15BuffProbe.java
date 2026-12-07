package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;

import java.nio.file.Paths;

/** SKILLS15 woodcutting: prints buff structs' name (2794), side (8109), timer (8112), sort keys (8114/8115). Args: <cache> id,id */
public final class Native950WoodcuttingSkills15BuffProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (String s : args[1].split(",")) {
            int id = Integer.parseInt(s.trim());
            RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(id);
            if (m == null || m.getValues() == null) { System.out.println("struct\t" + id + "\tABSENT"); continue; }
            System.out.println("struct\t" + id + "\tname=" + m.getValue(2794) + "\tside=" + m.getValue(8109) + "\ttimer=" + m.getValue(8112)
                    + "\tcat=" + m.getValue(8114) + "\tprio=" + m.getValue(8115) + "\tstack=" + m.getValue(8110));
        }
        System.exit(0);
    }
}
