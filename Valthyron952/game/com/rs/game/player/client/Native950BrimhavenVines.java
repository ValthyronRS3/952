package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The five Brimhaven Dungeon vines. Chop-down uses a normal tree's success chance and gives no
 * experience. The way further in needs a hatchet and a Woodcutting level. The way back towards
 * the exit can be pushed through by hand, so a boost wearing off cannot trap someone inside.
 */
public final class Native950BrimhavenVines {
    /** Regular-tree chop chance, which these vines use. */
    private static final int TREE_CHANCE = 640000, TREE_RATIO = 31250;
    private static final Object CHOP = new Object();
    /**
     * in is the further-in tile (level and hatchet). out is the tile towards the way back.
     * Cut ids are the paired scenery the vine shows for one tick.
     */
    private static final Vine[] VINES = {
            new Vine(77371, 2690, 9564, 10, 2689, 9564, 2691, 9564, 77372), // northern entrance
            new Vine(77373, 2683, 9569, 27, 2683, 9570, 2683, 9568, 77374), // north-west of the entrance
            new Vine(77375, 2673, 9499, 22, 2674, 9499, 2672, 9499, 77376), // toward the red dragons
            new Vine(77377, 2675, 9479, 34, 2676, 9479, 2674, 9479, 77378), // toward the black demons
            new Vine(77379, 2694, 9482, 34, 2695, 9482, 2693, 9482, 77380)  // toward the black demons
    };

    private Native950BrimhavenVines() { }

    public static boolean accepts(WorldObject object, int option) {
        return vine(object) != null && "Chop-down".equalsIgnoreCase(option(object, option));
    }

    /** A refusal, or null once the chop has started. */
    public static String chop(Player player, WorldObject object) {
        Vine vine = vine(object);
        if (player == null || vine == null || !player.isNative950() || !player.isActive() || player.hasFinished() || player.isDead())
            return "That passage is unavailable.";
        if (player.getTemporaryAttributtes().containsKey(CHOP)) return null;
        boolean inward = headingIn(vine.id, player.getX(), player.getY());
        Native950WoodcuttingTables.Hatchet hatchet = Native950Woodcutting.bestHatchet(player);
        if (inward) {
            if (hatchet == null) return "You need a hatchet to chop down these vines.";
            int level = player.getSkills().getLevel(Skills.WOODCUTTING);
            if (level < vine.level)
                return "You need a Woodcutting level of " + vine.level + " to chop down these vines.";
        }
        int animation = hatchet == null ? -1 : Native950Woodcutting.animation(hatchet);
        player.getTemporaryAttributtes().put(CHOP, Boolean.TRUE);
        if (animation >= 0) player.setNextAnimation(new Animation(animation));
        WorldTasksManager.schedule(new WorldTask() {
            private int waited;

            @Override
            public void run() {
                if (!player.isActive() || player.hasFinished() || player.isDead()
                        || player.getTemporaryAttributtes().get(CHOP) != Boolean.TRUE
                        || player.getPlane() != object.getPlane()
                        || Math.abs(player.getX() - vine.x) > 2 || Math.abs(player.getY() - vine.y) > 2) {
                    stopChop();
                    return;
                }
                if (++waited < (inward ? 4 : 2)) return;
                waited = 0;
                if (inward && !cut(player, hatchet)) {
                    if (animation >= 0) player.setNextAnimation(new Animation(animation));
                    return;
                }
                World.spawnObjectTemporary(new WorldObject(vine.cut, object.getType(), object.getRotation(),
                        vine.x, vine.y, object.getPlane()), 600L);
                player.setNextAnimation(new Animation(-1));
                player.setNextWorldTile(new WorldTile(inward ? vine.inX : vine.outX, inward ? vine.inY : vine.outY, object.getPlane()));
                player.sendMessage("You chop through the vines.");
                stopChop();
            }

            private void stopChop() {
                player.getTemporaryAttributtes().remove(CHOP);
                stop();
            }
        }, 0, 1);
        return null;
    }

    static int level(int id) {
        Vine vine = byId(id);
        return vine == null ? 0 : vine.level;
    }

    /** True when a player standing here is heading further in, so the level and hatchet apply. */
    static boolean headingIn(int id, int x, int y) {
        Vine vine = byId(id);
        if (vine == null) return false;
        long out = (long) (x - vine.outX) * (x - vine.outX) + (long) (y - vine.outY) * (y - vine.outY);
        long in = (long) (x - vine.inX) * (x - vine.inX) + (long) (y - vine.inY) * (y - vine.inY);
        return out <= in;
    }

    private static boolean cut(Player player, Native950WoodcuttingTables.Hatchet hatchet) {
        int level = player.getSkills().getLevel(Skills.WOODCUTTING);
        int chance = Native950WoodcuttingBoosts.roll(player, TREE_CHANCE, TREE_RATIO, hatchet.power(level), level);
        return ThreadLocalRandom.current().nextInt(Native950WoodcuttingRates.DENOMINATOR) <= chance;
    }

    private static Vine vine(WorldObject object) {
        if (object == null || object.getPlane() != 0) return null;
        for (Vine vine : VINES)
            if (vine.id == object.getId() && vine.x == object.getX() && vine.y == object.getY()) return vine;
        return null;
    }

    private static Vine byId(int id) {
        for (Vine vine : VINES) if (vine.id == id) return vine;
        return null;
    }

    private static String option(WorldObject object, int option) {
        ObjectDefinitions definitions = object == null ? null : object.getDefinitions();
        if (definitions == null || definitions.options == null || option < 1 || option > definitions.options.length)
            return "";
        String name = definitions.options[option - 1];
        return name == null ? "" : name;
    }

    private static final class Vine {
        final int id, x, y, level, inX, inY, outX, outY, cut;

        Vine(int id, int x, int y, int level, int inX, int inY, int outX, int outY, int cut) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.level = level;
            this.inX = inX;
            this.inY = inY;
            this.outX = outX;
            this.outY = outY;
            this.cut = cut;
        }
    }
}
