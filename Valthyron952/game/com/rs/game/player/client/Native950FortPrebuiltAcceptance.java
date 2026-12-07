package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * Fort Forinthry shown fully rebuilt until its quest line exists ({@code valthyron952.fort.prebuilt}, on in
 * Start-950Server.ps1): a fresh player sees and uses every building at tier 3 with all walls, gates, the lodestone and the
 * fort scenery that follows them, nothing extra is saved, wall blueprints are done, a rebuilt tier saves only the player's
 * own tier, and with the switch off the same player sees the fort they built themselves.
 */
public final class Native950FortPrebuiltAcceptance {
    static int checks;
    static void check(boolean b, String text) { checks++; if (!b) throw new AssertionError(text); }
    static int bit(Player p, int varbit) { return p.getVarsManager().getBitValue(varbit); }
    static String drawnName(Player p, WorldObject base) {
        int child = Native950ConstructionFortAmenities.drawn(p, base);
        ObjectDefinitions d = child < 0 ? null : ObjectDefinitions.getObjectDefinitions(child);
        return d == null ? null : d.name;
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("valthyron952.fort.prebuilt", "true");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            try (Native950QuestTestFixture f = new Native950QuestTestFixture("fortprebuilt", new WorldTile(3286, 3553, 0))) { run(f); }
            return null;
        }).get(240, TimeUnit.SECONDS);
        System.out.println("PASS Native950FortPrebuiltAcceptance: " + checks + " checks.");
    }

    static void fresh(Player p) { Native950FeatureState.put(p, Native950ConstructionFort.TAG, null); Native950ConstructionFort.forget(p); }

    static void run(Native950QuestTestFixture f) {
        Player p = f.player;
        check(Native950ConstructionFort.prebuilt(), "the JVM property switches the prebuilt fort on");
        fresh(p);
        Native950ConstructionFort.publish(p);
        Native950ConstructionFort.State s = Native950ConstructionFort.state(p);
        for (Native950ConstructionFort.Site site : Native950ConstructionFort.sites()) {
            int full = site.building() ? 3 : 1;
            check(s.tier(site.key) == full, site.name + " works at its full tier " + full);
            check(bit(p, site.varbit) == full, site.name + " varbit " + site.varbit + " shows tier " + full);
            check(s.stored(site.key) == 0, site.name + " is not saved as the player's own build");
        }
        check(Native950FeatureState.stored(p).get(Native950ConstructionFort.TAG) == null, "the default writes nothing to the save");
        // Scenery that follows the buildings.
        check(bit(p, Native950ConstructionFort.LADDERS) == 1, "wall ladders stand");
        check(bit(p, Native950ConstructionFort.REAR_GATE_LEAVES) == 1, "the rear gate shows closed gates");
        for (int v : Native950ConstructionFort.TROPHY_STANDS) check(bit(p, v) == 1, "Guardhouse trophy stand " + v + " is an empty stand");
        for (int v : Native950ConstructionFort.WALL_SPIKES) check(bit(p, v) == 2, "wall spikes " + v + " stand");
        check(bit(p, Native950ConstructionFort.ELDER_TREE) == 3, "the Grove's elder tree has grown");
        check("Ladder".equals(drawnName(p, Native950ConstructionSkills11P2Acceptance.object(124967, 3275, 3566))), "the west ladder draws a Ladder");
        check("Gates".equals(drawnName(p, Native950ConstructionSkills11P2Acceptance.object(124948, 3285, 3576))), "the rear gate draws Gates");
        check("Wall spikes".equals(drawnName(p, Native950ConstructionSkills11P2Acceptance.object(125367, 3271, 3542))), "the north-west spikes draw Wall spikes");
        check("Trophy stand".equals(drawnName(p, Native950ConstructionSkills11P2Acceptance.object(125339, 3292, 3535))), "the first trophy stand draws a Trophy stand");
        check("Elder tree".equals(drawnName(p, Native950ConstructionSkills11P2Acceptance.object(125533, 3377, 3543))), "the Grove boulder draws the Elder tree");
        // Amenities, benefits and NPCs follow the same tiers.
        Native950ConstructionFortAmenities.publish(p);
        check(bit(p, Native950ConstructionFortAmenities.STORAGE_VARBIT) == 1, "the Workshop's material storage container is there");
        check("Anvil".equals(drawnName(p, Native950ConstructionSkills11P2Acceptance.object(125049, 3280, 3560))), "the Workshop anvil is drawn");
        check(Native950ConstructionFortBenefits.tier(p, "townhall") == 3 && Native950ConstructionFortBenefits.tier(p, "botanist") == 3,
                "Copperpot, Aster and Granny Rowan are shown (Town Hall and Botanist's Workbench built)");
        check(Native950ConstructionFort.multiplier(s) >= 1.15, "the tier 3 Workshop's +15% hotspot experience applies");
        // Blueprints: walls and the lodestone are done; finished building tiers can be rebuilt for experience.
        int walls = 0, buildings = 0;
        for (Native950ConstructionFort.Plan plan : Native950ConstructionFort.listed(p)) {
            if (plan.kind == Native950ConstructionFort.Kind.WALL || plan.kind == Native950ConstructionFort.Kind.MISC) walls++;
            if (plan.kind == Native950ConstructionFort.Kind.BUILDING) buildings++;
        }
        check(walls == 0, "no wall, gate or miscellaneous blueprint is offered (all built)");
        check(buildings == 27, "every building tier is offered as a rebuild (" + buildings + ")");
        Native950ConstructionFort.Plan front = null, workshop1 = Native950ConstructionFort.plan(54419);
        for (Native950ConstructionFort.Plan plan : Native950ConstructionFort.plans()) if (plan.site.equals("frontgate")) front = plan;
        p.getSkills().setXpWithoutRefresh(Skills.CONSTRUCTION, Skills.getXPForLevel(Skills.CONSTRUCTION, 99));
        p.getSkills().setLevelWithoutRefresh(Skills.CONSTRUCTION, 99);
        for (int[] m : front.materials) f.give(m[1], m[2]);
        check(String.valueOf(Native950ConstructionFort.refusal(p, front)).contains("already built"), "the front gate cannot be built again");
        f.clearInventory();
        for (int[] m : workshop1.materials) f.give(m[1], m[2]);
        check(Native950ConstructionFort.start(p, workshop1), "Workshop (Tier 1) starts as a rebuild");
        WorldObject hotspot = Native950ConstructionSkills11P2Acceptance.object(125062, 3284, 3554);
        double xp = p.getSkills().getXp(Skills.CONSTRUCTION);
        int guard = 0;
        while (Native950ConstructionFort.batch(p, hotspot) && guard++ < 1000) { }
        check(s.active() == 0, "the rebuild finishes");
        check(p.getSkills().getXp(Skills.CONSTRUCTION) > xp + workshop1.xp * 0.99, "the rebuild pays its experience");
        check(s.stored("workshop") == 1 && s.tier("workshop") == 3 && bit(p, 52502) == 3,
                "a rebuild saves only the player's own tier (1) while the fort still shows tier 3");
        // Switch off: the same player sees what they built themselves.
        System.setProperty("valthyron952.fort.prebuilt", "false");
        try {
            Native950ConstructionFort.forget(p);
            Native950ConstructionFort.publish(p);
            s = Native950ConstructionFort.state(p);
            check(s.tier("workshop") == 1 && bit(p, 52502) == 1, "without the switch the player's own Workshop tier 1 shows");
            check(s.tier("townhall") == 0 && bit(p, 52505) == 0 && bit(p, 52506) == 0, "without the switch unbuilt sites stay unbuilt");
            check(bit(p, Native950ConstructionFort.LADDERS) == 0 && bit(p, Native950ConstructionFort.REAR_GATE_LEAVES) == 0
                    && bit(p, Native950ConstructionFort.ELDER_TREE) == 0 && bit(p, Native950ConstructionFort.TROPHY_STANDS[0]) == 0
                    && bit(p, Native950ConstructionFort.WALL_SPIKES[0]) == 0, "without the switch the fort scenery is unbuilt too");
        } finally { System.setProperty("valthyron952.fort.prebuilt", "true"); }
    }
}
