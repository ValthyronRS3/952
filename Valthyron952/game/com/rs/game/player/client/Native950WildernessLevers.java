package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import com.rs.game.player.content.Magic;

/**
 * Edgeville wilderness lever (1814 @ 3090,3474). Native Pull previously answered
 * "That object action is not available yet". Pull teleports to 3089,3957 (Mage Arena bank ledge).
 * Uses a native Action rather than {@link Magic#pushLeverTeleport}, which schedules on the legacy
 * WorldTasksManager and never fires on the native tick wheel.
 */
public final class Native950WildernessLevers {
    public static final int LEVER = 1814;
    static final int EDGEVILLE_X = 3090, EDGEVILLE_Y = 3474;
    static final int PULL_ANIMATION = 2140;
    static final WorldTile MAGE_ARENA_BANK = new WorldTile(3089, 3957, 0);

    private Native950WildernessLevers() {}

    public static boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || !p.isNative950() || o == null || option < 1 || option > 5) return false;
        if (o.getId() != LEVER || o.getX() != EDGEVILLE_X || o.getY() != EDGEVILLE_Y || o.getPlane() != 0)
            return false;
        return isPull(o, option);
    }

    /** @return refusal message, or {@code null} once the lever teleport has started */
    public static String useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return "That object action is not available yet";
        String busy = Native950MagicTeleports.refusal(p);
        if (busy != null) return busy;
        World.getRegion(MAGE_ARENA_BANK.getRegionId(), true);
        if (!World.isFloorFree(MAGE_ARENA_BANK.getPlane(), MAGE_ARENA_BANK.getX(), MAGE_ARENA_BANK.getY(), 1))
            return "The arrival is obstructed.";
        if (!p.getControlerManager().processObjectTeleport(MAGE_ARENA_BANK))
            return "You cannot teleport right now.";
        p.resetWalkSteps();
        p.setRouteEvent(null);
        if (!p.getActionManager().setAction(new Pull(p, o))) return "You cannot teleport right now.";
        return null;
    }

    static boolean isPull(WorldObject o, int option) {
        String[] options = o.getDefinitions() == null ? null : o.getDefinitions().options;
        if (options == null || option > options.length) return false;
        String name = options[option - 1];
        return name != null && "Pull".equalsIgnoreCase(name);
    }

    /** Lever pull, then the same object-teleport rise/land as skill portals. */
    static final class Pull extends Action {
        final Player player;
        final WorldObject lever;
        final WorldTile origin, target = MAGE_ARENA_BANK;
        final Object controller, channel;
        int stage;
        long lock;

        Pull(Player p, WorldObject lever) {
            player = p;
            this.lever = lever;
            origin = new WorldTile(p);
            controller = p.getControlerManager().getControler();
            channel = p.getRealChannel();
        }

        boolean current() {
            return player.isActive() && !player.hasFinished() && !player.isDead()
                    && player.getRealChannel() == channel && player.getRealChannel().isActive()
                    && player.getControlerManager().getControler() == controller
                    && origin.matches(player)
                    && acceptsObject(player, lever, 1);
        }

        @Override
        public boolean start(Player p) {
            if (!current() || !p.getControlerManager().processObjectTeleport(target) || !current()) return false;
            if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);
            p.setNextAnimation(new Animation(PULL_ANIMATION));
            p.lock(5);
            lock = p.getLockDelay();
            setActionDelay(p, 0);
            return true;
        }

        @Override
        public boolean process(Player p) {
            return p.isActive() && !p.hasFinished() && !p.isDead();
        }

        @Override
        public int processWithDelay(Player p) {
            if (stage++ == 0) return 1; // hold after the pull
            if (stage == 2) {
                if (!current() || p.getLockDelay() != lock || p.getNextWorldTile() != null || p.hasWalkSteps()
                        || !p.getControlerManager().processObjectTeleport(target) || !current())
                    return -1;
                p.setNextAnimation(new Animation(Native950MagicTeleports.RISE_ANIMATION));
                p.setNextGraphics(new Graphics(Native950MagicTeleports.RISE_GRAPHIC));
                return 2;
            }
            if (stage == 3) {
                if (!current() || p.getLockDelay() != lock || p.getNextWorldTile() != null || p.hasWalkSteps()
                        || !p.getControlerManager().processObjectTeleport(target) || !current())
                    return -1;
                p.setNextWorldTile(new WorldTile(target));
                p.getControlerManager().magicTeleported(Magic.OBJECT_TELEPORT);
                p.setNextAnimation(new Animation(Native950MagicTeleports.LAND_ANIMATION));
                p.setNextGraphics(new Graphics(Native950MagicTeleports.LAND_GRAPHIC));
                return 1;
            }
            unlock(p);
            return -1;
        }

        @Override
        public void stop(Player p) {
            p.setNextAnimation(new Animation(-1));
            Native950PlayerEffects.queueClear(p);
            unlock(p);
        }

        void unlock(Player p) {
            if (lock != 0 && p.getLockDelay() == lock) p.unlock();
            lock = 0;
        }
    }
}
