package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.Objects;

/** Shared native player options; bots use the same published-identity gate as human targets. */
final class Native950PlayerOptions {
    static final int FOLLOW = 2, EXAMINE = 5;
    private final Thread owner = Thread.currentThread();
    private final Player player;
    private final Channel channel;
    private final Native950Frames frames;
    private final Runnable cancelOtherActions;

    Native950PlayerOptions(Player player, Channel channel, Native950Frames frames, Runnable cancelOtherActions) {
        this.player = Objects.requireNonNull(player);
        this.channel = Objects.requireNonNull(channel);
        this.frames = Objects.requireNonNull(frames);
        this.cancelOtherActions = Objects.requireNonNull(cancelOtherActions);
    }

    static void advertise(Channel channel) {
        channel.write(Native950Packets.playerOption("Follow", FOLLOW, false, -1));
        channel.write(Native950Packets.playerOption("Examine", EXAMINE, false, -1));
    }

    boolean handle(Native950Actions.PlayerAction action) {
        if (Thread.currentThread() != owner) throw new IllegalStateException("Player options belong to the world thread");
        if (action.option() != FOLLOW && action.option() != EXAMINE) return false;
        Player target = action.index() > 0 && action.index() <= Native950World.MAX_PLAYER_INDEX
                ? World.getPlayers().get(action.index()) : null;
        if (!available(player, target, frames)) { message("That player is no longer available."); return true; }
        if (action.option() == EXAMINE) {
            Native950PlayerExamine.open(player,target);
            return true;
        }
        if (!mayFollow(player)) { message("You cannot follow a player right now."); return true; }
        cancelOtherActions.run();
        if (!available(player, target, frames) || !mayFollow(player)) return true;
        player.setRouteEvent(null);
        player.resetWalkSteps();
        player.getActionManager().setAction(new Follow(player, target, frames));
        return true;
    }

    private void message(String text) { channel.write(Native950Packets.gameMessage(0, text)); }

    void refreshExamine() { Native950PlayerExamine.validate(player,frames); }

    private static boolean mayFollow(Player p) {
        return p.clientHasLoadedMapRegion() && !p.isLocked() && !p.isNative950ForceMovementActive()
                && !Native950QuestScene.active(p) && !Native950BossHooks.walkRefused(p)
                && !Native950BossStatus.timeStopped(p);
    }

    static boolean available(Player player, Player target, Native950Frames frames) {
        return player != null && target != null && player != target && live(player) && live(target)
                && player.getPlane() == target.getPlane() && player.withinDistance(target, 24)
                && frames.canInteract(player, target);
    }
    private static boolean live(Player p) {
        return p.isNative950() && p.isActive() && p.isRunning() && !p.hasFinished() && !p.isDead()
                && p.getIndex() > 0 && p.getIndex() <= Native950World.MAX_PLAYER_INDEX
                && World.getPlayers().get(p.getIndex()) == p
                && p.getRealChannel() != null && p.getRealChannel().isActive();
    }

    /** Re-routes against the exact target each tick; never follows a reused player index. */
    private static final class Follow extends Action {
        private final Player follower, target;
        private final Native950Frames frames;
        private final Channel followerChannel, targetChannel;
        private final Object controller;
        Follow(Player follower, Player target, Native950Frames frames) {
            this.follower = follower; this.target = target; this.frames = frames;
            followerChannel = follower.getRealChannel(); targetChannel = target.getRealChannel();
            controller = follower.getControlerManager().getControler();
        }
        private boolean current(Player p) {
            return p == follower && p.getRealChannel() == followerChannel && target.getRealChannel() == targetChannel
                    && p.getControlerManager().getControler() == controller
                    && available(p, target, frames) && mayFollow(p)
                    && p.getNextWorldTile() == null && target.getNextWorldTile() == null
                    && !p.hasTeleported() && !target.hasTeleported();
        }
        @Override public boolean start(Player p) {
            if (!current(p)) return false;
            p.setNextFaceEntity(target);
            return true;
        }
        @Override public boolean process(Player p) {
            if (!current(p)) return false;
            p.resetWalkSteps();
            int count = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(),
                    p.getPlane(), p.getSize(), new EntityStrategy(target), false);
            if (count < 0 || RouteFinder.lastIsAlternative()) return false;
            int[] x = RouteFinder.getLastPathBufferX(), y = RouteFinder.getLastPathBufferY();
            for (int step = count - 1; step >= 0; step--) {
                int remaining = 48 - p.getWalkSteps().size();
                if (remaining <= 0 || !p.addWalkSteps(x[step], y[step], remaining, true)) break;
            }
            p.setNextFaceEntity(target);
            return true;
        }
        @Override public int processWithDelay(Player p) { return 0; }
        @Override public void stop(Player p) { p.resetWalkSteps(); p.setNextFaceEntity(null); }
    }
}
