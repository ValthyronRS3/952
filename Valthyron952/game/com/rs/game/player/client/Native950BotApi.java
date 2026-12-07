package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.ForceTalk;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.WorldObject;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import com.rs.game.route.strategy.ObjectStrategy;
import com.rs.game.route.strategy.EntityStrategy;
import com.rs.game.route.RouteStrategy;

/** Native gameplay boundary. This object and the Player it exposes belong to the world thread. */
public final class Native950BotApi {
    private final Native950Bots owner;
    private final Native950Bots.Bot bot;
    Native950BotApi(Native950Bots owner, Native950Bots.Bot bot) { this.owner = owner; this.bot = bot; }
    void checkThread() { owner.checkThread(); }
    private void active() {
        checkThread();
        if (!owner.contains(bot)) throw new IllegalStateException("Bot has been removed");
    }
    /** Extension point for existing native skill, inventory, equipment and other content modules. */
    public Player player() {
        checkThread();
        if (!owner.owns(bot)) throw new IllegalStateException("Bot has been removed");
        return bot.player;
    }
    public long id() { checkThread(); return bot.id; }
    public Native950Containers containers() { active(); return bot.containers; }
    public boolean isBusy() {
        Player p = player();
        return !p.isActive() || p.hasFinished() || p.isDead() || p.isLocked()
                || p.isNative950ForceMovementActive() || Native950QuestScene.active(p)
                || Native950BossHooks.walkRefused(p) || p.getRouteEvent() != null
                || p.hasWalkSteps() || p.getActionManager().getAction() != null
                || owner.world().nativeCombat().engagedTarget(p) != null;
    }
    /** Uses native collision and the shared pathfinder. Returns false for an unreachable exact tile. */
    public boolean walkTo(WorldTile tile) {
        active();
        Player p = player();
        if (tile == null || tile.getPlane() != p.getPlane() || !mayAct(p)
                || Math.abs((long) tile.getX() - p.getX()) > 48
                || Math.abs((long) tile.getY() - p.getY()) > 48) return false;
        cancelActions(true);
        int count = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(),
                p.getPlane(), p.getSize(), new FixedTileStrategy(tile.getX(), tile.getY()), false);
        if (count < 0 || RouteFinder.lastIsAlternative()) return false;
        int[] x = RouteFinder.getLastPathBufferX(), y = RouteFinder.getLastPathBufferY();
        for (int i = count - 1; i >= 0; i--) {
            int remaining = 128 - p.getWalkSteps().size();
            if (remaining <= 0 || !p.addWalkSteps(x[i], y[i], remaining, true)) break;
        }
        return p.hasWalkSteps() || p.matches(tile);
    }
    static boolean mayAct(Player p) {
        return p.isActive() && !p.hasFinished() && !p.isDead() && !p.isLocked()
                && !p.isNative950ForceMovementActive() && !Native950QuestScene.active(p)
                && !Native950BossHooks.walkRefused(p);
    }
    /** Routes to a reachable interaction edge of a current native object, within the local 48-tile horizon. */
    public boolean approach(WorldObject object) {
        active();
        return object != null && Native950Mining.current(object)
                && approach(object, new ObjectStrategy(object));
    }
    /** Routes to a live NPC's interaction edge. Re-resolve moving targets before starting an action. */
    public boolean approach(NPC npc) {
        active();
        return npc != null && npc.isNative950() && !npc.hasFinished() && !npc.isDead()
                && World.getNPCs().get(npc.getIndex()) == npc && approach(npc, new EntityStrategy(npc));
    }
    private boolean approach(WorldTile target, RouteStrategy strategy) {
        Player p = player();
        if (!mayAct(p) || p.getPlane() != target.getPlane()
                || Math.abs(p.getX()-target.getX()) > 48 || Math.abs(p.getY()-target.getY()) > 48) return false;
        cancelActions(true);
        int count = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,p.getX(),p.getY(),p.getPlane(),p.getSize(),strategy,false);
        if (count < 0 || RouteFinder.lastIsAlternative()) return false;
        int[] x=RouteFinder.getLastPathBufferX(), y=RouteFinder.getLastPathBufferY();
        for(int i=count-1;i>=0;i--) {
            int remaining=128-p.getWalkSteps().size();
            if(remaining<=0 || !p.addWalkSteps(x[i],y[i],remaining,true)) break;
        }
        return count==0 || p.hasWalkSteps();
    }
    /** Cancels routing, a native skill action and combat without logging the actor out. */
    public void cancelActions() {
        cancelActions(false);
    }
    private void cancelActions(boolean walking) {
        active();
        Player p = player();
        p.setRouteEvent(null);
        p.resetWalkSteps();
        p.getActionManager().forceStop();
        if (walking) owner.world().nativeCombat().walkAway(p);
        else owner.world().nativeCombat().cancelAttack(p);
    }
    /** Native combat performs its own loadout, reach, ownership and target checks. */
    public String attack(NPC target) {
        active();
        Player p = player();
        if (!mayAct(p) || target == null || World.getNPCs().get(target.getIndex()) != target)
            return "Bot or target is unavailable";
        if (!target.canBeAttacked(p) || !p.getControlerManager().processPlayerOption1(target))
            return "Bot cannot attack that target";
        return owner.world().nativeCombat().attack(p, target);
    }
    public void overhead(String text) {
        active();
        Player p = player();
        if (text == null || text.length() > 160 || text.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Overhead text must be at most 160 printable characters");
        p.setNextForceTalk(new ForceTalk(text));
    }
    public boolean say(String text) { return say(text, 0, 0); }
    public boolean say(String text, int colour, int effect) {
        active(); return owner.social().sendPublic(bot.endpoint, colour, effect, text);
    }
    public void animate(int id) { active(); player().setNextAnimation(new Animation(id)); }
    public void face(WorldTile tile) { active(); player().setNextFaceWorldTile(tile); }
    public void refreshAppearance() { active(); player().getAppearence().generateAppearenceData(); }
    public void despawn() { active(); owner.despawn(bot.id); }
}
