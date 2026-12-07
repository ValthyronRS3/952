package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import com.rs.game.player.content.Magic;

/**
 * The standard teleport the D&D hosts, tokens and currencies use (stardust to Wizard Rosalina, the star sprite, the
 * Shooting Star teleport token, ...): the same rise/land sequence and refusals as the native spellbook teleports
 * ({@link Native950MagicTeleports}), with no rune cost.
 */
final class Native950DndTeleport {
    private Native950DndTeleport() { }

    static boolean start(Player p, WorldTile arrival) {
        String refusal = Native950MagicTeleports.refusal(p);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        try { World.getRegion(arrival.getRegionId(), true); } catch (RuntimeException ignored) { }
        p.resetWalkSteps(); p.setRouteEvent(null);
        return p.getActionManager().setAction(new Journey(arrival));
    }

    static final class Journey extends Action {
        final WorldTile arrival; int stage; long ownedLock;
        Journey(WorldTile arrival) { this.arrival = arrival; }
        @Override public boolean start(Player p) {
            if (Native950MagicTeleports.refusal(p) != null || !p.getControlerManager().processMagicTeleport(arrival)) return false;
            if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);
            p.setNextAnimation(new Animation(Native950MagicTeleports.RISE_ANIMATION));
            p.setNextGraphics(new Graphics(Native950MagicTeleports.RISE_GRAPHIC));
            p.lock(Native950MagicTeleports.DEPARTURE_TICKS + 2);
            ownedLock = p.getLockDelay();
            setActionDelay(p, 0);
            return true;
        }
        @Override public boolean process(Player p) { return !p.isDead() && p.isActive() && !p.hasFinished(); }
        @Override public int processWithDelay(Player p) {
            if (stage++ == 0) return Native950MagicTeleports.DEPARTURE_TICKS - 1;
            if (stage == 2) {
                if (!World.isFloorFree(arrival.getPlane(), arrival.getX(), arrival.getY()) || !p.getControlerManager().processMagicTeleport(arrival)) {
                    p.sendMessage("Your teleport fizzles out."); return -1;
                }
                p.setNextWorldTile(new WorldTile(arrival));
                p.getControlerManager().magicTeleported(Magic.MAGIC_TELEPORT);
                p.setNextAnimation(new Animation(Native950MagicTeleports.LAND_ANIMATION));
                p.setNextGraphics(new Graphics(Native950MagicTeleports.LAND_GRAPHIC));
                return 1;
            }
            unlock(p);
            return -1;
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); Native950PlayerEffects.queueClear(p); unlock(p); }
        private void unlock(Player p) { if (ownedLock != 0 && p.getLockDelay() == ownedLock) p.unlock(); ownedLock = 0; }
    }
}
