package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Paired-cache regression: container exchanges, water-source lifetime/reach and native object input. */
public final class Native950WaterFillingAcceptance {
    public static void main(String[] args) throws Exception {
        try {
            require(args.length >= 1, "Usage: Native950WaterFillingAcceptance <flat cache> [direct-only]");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            Native950World.getInstance().execute(() -> {
                Native950WaterFilling.verifyCacheBindings();
                Native950HerbloreWater.verifyCacheBindings();
                try (Native950ProductionThirdPassAcceptance.Fixture f = new Native950ProductionThirdPassAcceptance.Fixture()) {
                    check(f, args.length < 2);
                }
                return null;
            }).get(120, TimeUnit.SECONDS);
            System.out.println("PASS: water-source utilities; six vessel families, 16 inputs, bounded exchanges, exact timing and cancellation" + (args.length < 2 ? ", encrypted Fill/item-use routes" : " (direct helper checks)"));
            System.exit(0);
        } catch (Throwable failure) {
            failure.printStackTrace();
            System.exit(1);
        }
    }

    private static void check(Native950ProductionThirdPassAcceptance.Fixture f, boolean routes) {
        for (Native950HerbloreWater.Source source : Native950HerbloreWater.sources()) {
            WorldObject object = new WorldObject(source.id, 10, 0, source.x, source.y, 0);
            require(Native950WaterFilling.accepts(object, 1), "Pinned source lost Fill: " + source.id);
            require(!Native950WaterFilling.accepts(object, 0) && !Native950WaterFilling.accepts(object, 2)
                    && !Native950WaterFilling.accepts(object, 6), "Non-Fill option claimed");
        }
        require(Native950WaterFilling.recipe(1935).produced()[0].getId() == 1937, "Jug conversion is reversed");
        for (int id : new int[]{1937, 1929, 227, 5340, 1823, 1936, 1926, 5332, 434, 995})
            require(Native950WaterFilling.recipe(id) == null, "Filled/noted/unrelated item admitted: " + id);
        WorldObject source = f.station(14352);
        require(!Native950HerbloreWater.acceptsItem(source, 1923), "Established automatic bowl route was displaced");
        double cooking = f.xp(Skills.COOKING), farming = f.xp(Skills.FARMING);
        int inputs = 0;
        for (Native950WaterFilling.Vessel vessel : Native950WaterFilling.VESSELS) for (int input : vessel.inputs) {
            f.clear(); f.give(input, 1); f.run(2);
            require(Native950WaterFilling.start(f.player, source, input, 1), "Cannot fill " + input);
            if (vessel.delay > 0) { f.run(vessel.delay); require(f.amount(vessel.output) == 0, "Bowl completed too early"); }
            f.run(1);
            require(f.amount(input) == 0 && f.amount(vessel.output) == 1, "Wrong conversion " + input);
            inputs++;
        }
        require(inputs == 16 && cooking == f.xp(Skills.COOKING) && farming == f.xp(Skills.FARMING), "Wrong family count or filling awards XP");

        f.clear(); f.give(1925, 28); f.run(2);
        require(Native950WaterFilling.start(f.player, source, 1925, 28), "Full inventory cannot refill in place");
        f.run(28); require(f.amount(1929) == 28 && f.amount(1925) == 0, "Make-all bucket transaction failed");
        f.clear(); for (int id : Native950WaterFilling.VESSELS[4].inputs) f.give(id, 1); f.run(2);
        List<Native950ProductionMenu.Choice> choices = Native950WaterFilling.choices(f.player, source, -1);
        require(choices.size() == 1 && choices.get(0).recipe().maximumByMaterials(f.player) == 8, "Mixed can doses do not form one family");
        choices.get(0).start(8); f.run(8); require(f.amount(5340) == 8, "Make-all did not fill mixed can doses");

        f.clear(); f.give(229, 1); f.give(1935, 2); f.run(2);
        choices = Native950HerbloreWater.choices(f.player, source, 1935);
        require(choices.size() == 1 && choices.get(0).recipe().produced()[0].getId() == 1937, "Item use did not retain jug family");
        require(!Native950WaterFilling.start(f.player, source, 1935, 0)
                && !Native950WaterFilling.start(f.player, source, 1935, 10001), "Unbounded quantity");
        WorldTile nearby = new WorldTile(f.player);
        f.moveAway(source);
        choices.get(0).start(2); f.run(4);
        require(f.amount(1935) == 2 && f.amount(1937) == 0, "Stale Make-X works remotely");
        f.player.setLocation(nearby); World.updateEntityRegion(f.player); f.player.resetMasks(); f.run(2);
        require(Native950WaterFilling.start(f.player, source, 1935, 2), "Cannot start source-removal check");
        World.removeObject(source); f.run(3);
        require(f.amount(1935) == 2 && f.amount(1937) == 0, "Removed source still fills containers");
        World.spawnObject(source); f.run(2);
        require(Native950WaterFilling.start(f.player, source, 1935, 2), "Cannot start walking cancellation");
        f.input.walking(); f.run(3);
        require(f.amount(1935) == 2 && f.amount(1937) == 0, "Walking did not cancel filling");

        if (routes) {
            f.clear(); f.give(1925, 2); f.run(2); f.object(source, 1); f.run(4);
            require(f.menu().isOpen(), "Encrypted Fill click did not open production");
            f.choose(0); f.choose(3); f.run(6);
            require(f.amount(1929) == 2 && f.amount(1925) == 0, "Encrypted Fill route did not fill buckets");
            f.clear(); f.give(229, 1); f.give(1935, 2); f.run(2);
            f.useObject(1935, f.slot(1935), (1473 << 16) | 5, source); f.run(4);
            require(f.menu().isOpen(), "Encrypted jug-on-source did not open production");
            f.choose(0); f.choose(3); f.run(6);
            require(f.amount(1937) == 2 && f.amount(229) == 1 && f.amount(227) == 0, "Item-use route filled the wrong family");
        }
    }

    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
