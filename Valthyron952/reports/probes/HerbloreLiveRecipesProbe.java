package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.*;

/** Prints every Herblore recipe row the running server would admit today (label, level, xp, inputs, outputs, tools, verified). */
public class HerbloreLiveRecipesProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int total = 0, live = 0;
        for (Native950Production.Recipe r : Native950Production.recipes()) {
            if (r.skill != Skills.HERBLORE) continue;
            total++;
            boolean ok = Native950Production.verified(r);
            if (ok) live++;
            StringBuilder in = new StringBuilder();
            for (Item i : r.consumed()) in.append(i.getAmount()).append('x').append(i.getId()).append('(').append(Native950Production.name(i.getId())).append(") ");
            StringBuilder out = new StringBuilder();
            for (Item i : r.produced()) out.append(i.getAmount()).append('x').append(i.getId()).append('(').append(Native950Production.name(i.getId())).append(") ");
            System.out.println((ok ? "LIVE" : "DEAD") + "\t" + r.label + "\tlevel=" + r.level + "\txp=" + r.xp + "\tanim=" + r.animation + "\tdelay=" + r.delay
                + "\tin=" + in + "\tout=" + out + "\ttools=" + Arrays.toString(r.tools()));
        }
        System.out.println("herblore rows=" + total + " live=" + live);
    }
}
