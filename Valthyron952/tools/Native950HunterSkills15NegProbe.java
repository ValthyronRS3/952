package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950HunterCreatures.Trap;
import com.rs.game.player.client.Native950HunterCreatures.TrapDef;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS15 hunter negative control: uses only APIs that exist on master, so it runs against out/base AND the branch and
 * prints each SKILLS15 behaviour as OK/MISSING. Expected: all MISSING on master (Q_OUT=hunter-neg), all OK on b/hunter.
 */
public class Native950HunterSkills15NegProbe {
    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950World.getInstance().execute(() -> {
            Native950QuestTestFixture f = new Native950QuestTestFixture("hunterneg", new WorldTile(2427, 4444, 0));
            try {
                report("penguin area open while Hunt for Red Raktuber is not native", Native950HunterPenguins.unlocked(f.player));
                boolean seq = true;
                for (TrapDef d : Native950HunterCreatures.traps()) if (d.trap == Trap.NET && d.layAnim != 5215) seq = false;
                report("net trap player sequence 5215 (not the young tree's 5267)", seq);
                report("yellow salamander is a net-trap creature", Native950HunterCreatures.forNpc(26576) != null);
                Native950RegionMusicCatalog c = new Native950RegionMusicCatalog();
                Native950RegionMusicCatalog.Track t = c.lookup(new WorldTile(2591, 4318, 0).getRegionId());
                report("Puro-Puro plays Impetuous", t != null && "Impetuous".equals(t.name));
                Region r = World.getRegion(new WorldTile(2427, 4446, 0).getRegionId(), true);
                for (int i = 0; i < 200 && r.getLoadMapStage() != 2; i++) Thread.sleep(50);
                WorldObject circle = null;
                for (WorldObject o : r.getAllObjects()) if (o.getId() == 24991) circle = o;
                f.player.getSkills().setLevelWithoutRefresh(Skills.HUNTER, 99);
                f.approach(circle); f.objectClick(circle, 1, 24991); f.run(6);
                report("Zanaris crop circle Enter reaches Puro-Puro", f.player.getX() >= 2556 && f.player.getX() <= 2628 && f.player.getY() >= 4284);
            } finally { f.close(); }
            return null;
        }).get(600, TimeUnit.SECONDS);
        System.exit(0);
    }
    static void report(String what, boolean ok) { System.out.println((ok ? "OK      " : "MISSING ") + what); }
}
