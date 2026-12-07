import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950FletchingRecipes;
import com.rs.game.player.client.Native950Production;
import java.nio.file.Paths;

/** Prints the built 950 Fletching registry so its numbers can be diffed against the cache dump. */
public final class FletchingRegistryProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int total = 0, unverified = 0, fletching = 0;
        for (Native950Production.Recipe r : Native950Production.recipes()) {
            total++;
            if (r.skill != Skills.FLETCHING) continue;
            fletching++;
            boolean ok = Native950Production.verified(r);
            if (!ok) unverified++;
            StringBuilder sb = new StringBuilder();
            sb.append(ok ? "OK  " : "BAD ").append(r.label).append(" lvl=").append(r.level)
              .append(" xp=").append(r.xp).append(" delay=").append(r.delay)
              .append(" anim=").append(r.animation).append(" gated=").append(r.gated()).append(" in=[");
            for (Item i : r.consumed()) sb.append(i.getAmount()).append("x").append(i.getId()).append(' ');
            sb.append("] alt=[");
            for (int id : r.alternativeIds()) sb.append(id).append(' ');
            sb.append("] out=[");
            for (Item i : r.produced()) sb.append(i.getAmount()).append("x").append(i.getId()).append(' ');
            sb.append("] tools=[");
            for (int t : r.tools()) sb.append(t).append(' ');
            sb.append(']');
            System.out.println(sb);
        }
        System.out.println("TOTAL recipes=" + total + " fletching=" + fletching + " unverified=" + unverified
                + " tableRows=" + Native950FletchingRecipes.table().size()
                + " unresolved=" + Native950FletchingRecipes.unresolved());
    }
}
