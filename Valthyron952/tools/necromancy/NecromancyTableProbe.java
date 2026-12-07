import com.rs.cache.Cache;
import com.rs.game.player.client.*;
import java.nio.file.Paths;
import java.util.*;

/** Smoke probe: do the Necromancy pins, production readers and data tables load cleanly? */
public final class NecromancyTableProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        System.out.println("upgrades=" + Native950NecromancyAssets.forgeUpgrades().size());
        int shown = 0;
        for (Native950Production.Recipe r : Native950NecromancyAssets.forgeUpgrades())
            if (shown++ < 6 || r.label.contains("Tier 90") || r.label.contains("Deathdealer"))
                System.out.println("  " + r.label + " skill=" + r.skill + " level=" + r.level + " xp=" + r.xp
                        + " in=" + Arrays.toString(r.consumed()) + " out=" + Arrays.toString(r.produced()));
        System.out.println("bars=" + Native950NecromancyAssets.unensouledBars().size());
        for (Native950Production.Recipe r : Native950NecromancyAssets.unensouledBars())
            System.out.println("  " + r.label + " level=" + r.level + " xp=" + r.xp
                    + " necromancy=" + Native950NecromancyAssets.necromancyLevel(r)
                    + " in=" + Arrays.toString(r.consumed()));
        System.out.println("inks=" + Native950NecromancyAssets.inksAndCandles().size());
        for (Native950Production.Recipe r : Native950NecromancyAssets.inksAndCandles())
            System.out.println("  " + r.label + " level=" + r.level + " xp=" + r.xp
                    + " in=" + Arrays.toString(r.consumed()));
        System.out.println("components=" + Native950NecromancyAssets.components().size());
        for (Native950NecromancyAssets.Component c : Native950NecromancyAssets.components())
            System.out.println("  " + c.name + " light=" + c.light + " level=" + c.level + " xp=" + c.xp
                    + " durability=" + c.durability + " inks=" + Arrays.toString(c.inks) + " effect=" + c.effect);
        System.out.println("rituals=" + Native950Rituals.rituals().size());
        for (Native950Rituals.Ritual r : Native950Rituals.rituals())
            System.out.println("  " + r.name + " focus=" + r.focusAmount + "x" + r.focusItem
                    + " out=" + r.outputAmount + "x" + r.outputItem + " souls=" + r.souls
                    + " ecto=" + r.ectoplasm + " xp=" + r.xp + " ticks=" + r.gameTicks
                    + " progress=" + r.progressTicks() + " lights=" + r.lights() + " glyphs=" + r.glyphs);
        System.out.println("spawns=" + Native950Necromancy.spawns().size());
        for (Native950Necromancy.Spawn s : Native950Necromancy.spawns())
            System.out.println("  " + s.npcId + " '" + s.name + "' at " + s.x + "," + s.y + "," + s.plane);
        for (int id : new int[]{30425, 30426}) {
            Native950NpcCombatProfile profile = Native950Necromancy.combatProfile(id);
            System.out.println("troll " + id + " profile=" + (profile == null ? "REFUSED"
                    : profile.name + " hp=" + profile.hp + " atk=" + profile.attackLevel + " def=" + profile.defenceLevel
                    + " maxHit=" + profile.maxHit + " speed=" + profile.attackSpeed + " armour=" + profile.cacheArmour
                    + " accuracy=" + profile.cacheAccuracy + " class=" + profile.combatClass
                    + " weakness=" + profile.weaknessType + " aff=" + Arrays.toString(profile.affinities())));
        }
        Native950Necromancy.verifyCacheBindings();
        Native950Conjures.verifyCacheBindings();
        System.out.println("VERIFY OK");
    }
}
