package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ThreadLocalRandom;

/**
 * r6/worldnav: flax, cabbage and potato plants picked straight from the map ("Pick").
 *
 * <p>RS3 wiki *Flax (scenery)*: picking grants 1 Farming experience; "There is a 3/16 (18.75%) chance
 * that the flax plant will disappear when picked, after which the plant will respawn after 10 game
 * ticks". *Potato (scenery)*: "A plant respawns in 30 seconds after being picked" (50 ticks).
 * *Cabbage (scenery)* publishes neither experience nor a respawn time, so a cabbage gives no
 * experience and returns after the 910 engine's 13 seconds ({@code content/.../Pickables.java}),
 * i.e. 22 ticks - a stated local value. Neither page gives a seed rate ("Uncommon" only), so no seed
 * is rolled. A picked plant disappears for every player and returns on its own, so nothing is saved
 * (feature tag 26 stays unused). Items: Flax 1779, Cabbage 1965 (Draynor Manor's plant 11494 gives
 * its own Cabbage 1967, RS3 wiki *Cabbage (Draynor Manor)*), Raw potato 1942. Every cache object
 * named Cabbage with a Pick option is included, and a multiloc is picked from the form the player
 * is actually shown (Edgeville Monastery's shells 86687-86691 draw cabbage 86681). The pick
 * sequence 827 is the 910 handler's, pinned, not visually verified in the 950 client.
 */
final class Native950Pickables {
    static final int PICK_SEQUENCE = 827;

    static final class Plant {
        final int[] ids; final int item; final double xp; final int depleteIn16, respawnTicks; final String message;
        Plant(int[] ids, int item, double xp, int depleteIn16, int respawnTicks, String message) {
            this.ids = ids; this.item = item; this.xp = xp; this.depleteIn16 = depleteIn16; this.respawnTicks = respawnTicks; this.message = message;
        }
    }

    static final Plant FLAX = new Plant(new int[] { 2646, 67263, 67264, 67265 }, 1779, 1, 3, 10, "You pick some flax.");
    static final Plant CABBAGE = new Plant(new int[] { 1161, 16530, 22301, 63788, 86681, 106544 }, 1965, 0, 16, 22, "You pick a cabbage.");
    static final Plant MANOR_CABBAGE = new Plant(new int[] { 11494 }, 1967, 0, 16, 22, "You pick a cabbage.");
    static final Plant POTATO = new Plant(new int[] { 312 }, 1942, 0, 16, 50, "You pick a potato.");
    static final Plant[] PLANTS = { FLAX, CABBAGE, MANOR_CABBAGE, POTATO };

    /** 0..15, where a value below the plant's {@code depleteIn16} empties it. Replaceable by the acceptance. */
    static java.util.function.IntSupplier roll = new java.util.function.IntSupplier() {
        public int getAsInt() { return ThreadLocalRandom.current().nextInt(16); }
    };

    private static final Map<String, Object> DEPLETED = new HashMap<String, Object>();

    private Native950Pickables() { }

    static Plant plant(int id) {
        if (id < 0) return null;
        for (Plant plant : PLANTS) for (int known : plant.ids) if (known == id) return plant;
        return null;
    }

    static Plant plant(WorldObject object) {
        if (object == null || object.getType() != 10 && object.getType() != 11) return null;
        return plant(object.getId());
    }

    /**
     * The form this player is shown. A plain plant is itself. A multiloc uses the same index rule
     * as the client: an in-range varbit/varp selects that transform, and a higher value selects the
     * last one. A negative child means the plant is not drawn.
     */
    static int shown(Player player, WorldObject object) {
        if (object == null) return -1;
        ObjectDefinitions definition = object.getDefinitions();
        if (definition == null || definition.transforms == null || definition.transforms.length == 0) return object.getId();
        int value = 0;
        if (player != null && definition.configFileId != -1) value = player.getVarsManager().getBitValue(definition.configFileId);
        else if (player != null && definition.configId != -1) value = player.getVarsManager().getValue(definition.configId);
        int index = value < 0 || value >= definition.transforms.length - 1 ? definition.transforms.length - 1 : value;
        return definition.transforms[index];
    }

    /** The click named the cabbage this player can see, while the map still holds the shell. */
    static boolean matches(WorldObject object, int clickedId, Player player) {
        int shown = shown(player, object);
        return shown >= 0 && shown == clickedId && shown != object.getId() && plant(shown) != null;
    }

    static boolean accepts(Player player, WorldObject object, int option) {
        if (object == null || object.getType() != 10 && object.getType() != 11) return false;
        int shown = shown(player, object);
        if (plant(shown) == null) return false;
        String[] options = ObjectDefinitions.getObjectDefinitions(shown).options;
        return options != null && option >= 1 && option <= options.length && "Pick".equalsIgnoreCase(options[option - 1]);
    }

    static void requirePinned(Properties pins) {
        for (Plant plant : PLANTS) {
            for (int id : plant.ids) Native950WorldNav.require(pins, "object." + id);
            Native950WorldNav.require(pins, "item." + plant.item);
        }
        Native950WorldNav.require(pins, "seq." + PICK_SEQUENCE);
    }

    static String use(Player player, WorldObject object, int option) {
        Plant plant = plant(shown(player, object));
        if (plant == null || !Native950Mining.current(object)) return "There is nothing left to pick";
        if (player.getInventory().getFreeSlots() <= 0) return "You don't have enough inventory space";
        return player.getActionManager().setAction(new Pick(object, plant)) ? null : "You cannot do that right now";
    }

    /** One pick: the sequence on the click tick, the item and experience one tick later. */
    static final class Pick extends Action {
        final WorldObject object; final Plant plant; boolean started;
        Pick(WorldObject object, Plant plant) { this.object = object; this.plant = plant; }
        @Override public boolean start(Player p) {
            if (p.isLocked() || !Native950Mining.current(object) || !Native950Mining.inReach(p, object)) return false;
            started = true;
            p.faceObject(object);
            if (Native950WorldNav.pinned("seq", PICK_SEQUENCE)) p.setNextAnimation(new Animation(PICK_SEQUENCE));
            setActionDelay(p, 1);
            return true;
        }
        @Override public boolean process(Player p) {
            return p.isActive() && !p.hasFinished() && !p.isDead() && Native950Mining.current(object) && Native950Mining.inReach(p, object);
        }
        @Override public int processWithDelay(Player p) {
            if (!Native950Mining.current(object)) return -1;
            if (!Native950Skilling.giveItem(p, plant.item, 1)) { p.sendMessage("You don't have enough inventory space."); return -1; }
            Native950AchievementRegionalChains.picked(p,object,plant.item);
            if (plant.item == 1779) Native950LeaguesGlobal.flax(p);
            if (plant.xp > 0) p.getSkills().addXp(Skills.FARMING, plant.xp);
            p.sendMessage(plant.message);
            if (roll.getAsInt() < plant.depleteIn16) deplete(object, plant.respawnTicks);
            return -1;
        }
        @Override public void stop(Player p) { }
    }

    /** Takes the plant off the map for everyone and puts the same placement back after {@code ticks}. */
    static void deplete(final WorldObject object, int ticks) {
        final String key = object.getId() + "/" + object.getX() + "/" + object.getY() + "/" + object.getPlane();
        final Object token = new Object();
        DEPLETED.put(key, token);
        World.removeObject(object);
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                if (DEPLETED.get(key) != token) return;
                DEPLETED.remove(key);
                WorldObject current = World.getRegion(object.getRegionId()).getObjectWithType(object.getPlane(),
                        object.getXInRegion(), object.getYInRegion(), object.getType());
                if (current == null) World.spawnObject(object);
            }
        }, ticks);
    }

    /** Whether this placement is currently picked clean (for the acceptance). */
    static boolean depleted(WorldObject object) {
        return DEPLETED.containsKey(object.getId() + "/" + object.getX() + "/" + object.getY() + "/" + object.getPlane());
    }
}
