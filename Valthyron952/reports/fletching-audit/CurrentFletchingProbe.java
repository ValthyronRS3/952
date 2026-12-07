package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;

/** Lists every Fletching recipe the current Native950Production registry exposes, with its verification state. */
public final class CurrentFletchingProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int n = 0, unverified = 0;
        for (Native950Production.Recipe r : Native950Production.recipes()) {
            if (r.skill != Skills.FLETCHING) continue;
            StringBuilder sb = new StringBuilder();
            sb.append("CUR '").append(r.label).append("' lvl=").append(r.level).append(" xpBatch=").append(r.xp)
              .append(" anim=").append(r.animation).append(" delay=").append(r.delay).append(" in=[");
            for (Item i : r.consumed()) sb.append(i.getAmount()).append("x").append(i.getId()).append("'").append(Native950Production.name(i.getId())).append("' ");
            sb.append("] out=[");
            for (Item i : r.produced()) sb.append(i.getAmount()).append("x").append(i.getId()).append("'").append(Native950Production.name(i.getId())).append("' ");
            sb.append("] tools=[");
            for (int t : r.tools()) sb.append(t).append(" ");
            boolean v = Native950Production.verified(r);
            sb.append("] verified=").append(v);
            if (!v) unverified++;
            System.out.println(sb);
            n++;
        }
        System.out.println("TOTAL fletching recipes=" + n + " unverified=" + unverified);
    }
}
