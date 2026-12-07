import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.player.client.Native950Lumbridge;

import java.nio.file.Paths;
import java.util.List;

/** Loads the shipped Lumbridge overlay against the real 950 cache and checks the hybrid rules. */
public final class LumbridgeOverlayProbe {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950Lumbridge.OVERLAY_PROPERTY, "true");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        List<Native950Lumbridge.Spawn> rows = Native950Lumbridge.spawns();
        System.out.println("rows=" + rows.size() + " regions=" + Native950Lumbridge.regions().size());
        Native950Lumbridge.verifyCacheBindings();
        System.out.println("verifyCacheBindings: PASS");
        int fixed = 0, wander = 0;
        for (Native950Lumbridge.Spawn row : rows) if (row.wander == 0) fixed++; else wander++;
        System.out.println("wander: fixed=" + fixed + " movers=" + wander);
        // suppression: a Lumbridge region drops an old cow by name, the drifted ids by source id,
        // and a region the overlay does not cover drops nothing.
        int region = rows.get(0).regionId();
        System.out.println("spot checks (region " + region + "):");
        check(region, 81, "Cow", true, "old cow id suppressed by name");
        check(region, 46, "Duck", true, "old duck id in covered ids");
        check(region, 12362, "Odd Jackrabbit", true, "drifted cow id suppressed by source id");
        check(region, 494, "Banker", true, "banker replaced by overlay");
        check(region, 8461, "Turael", false, "Turael not in overlay -> old row stays");
        check(9999, 81, "Cow", false, "region not covered -> nothing suppressed");
        boolean anyCow = false;
        for (Native950Lumbridge.Spawn row : rows) if (row.npcId == 81) anyCow = true;
        System.out.println("overlay places Cow 81: " + anyCow);
        System.out.println("ALL CHECKS DONE");
    }

    static void check(int region, int id, String name, boolean expected, String label) {
        boolean got = Native950Lumbridge.suppresses(region, id, name);
        System.out.println((got == expected ? "  OK  " : "  FAIL ") + label + " -> " + got);
        if (got != expected) throw new IllegalStateException("suppression check failed: " + label);
    }
}
