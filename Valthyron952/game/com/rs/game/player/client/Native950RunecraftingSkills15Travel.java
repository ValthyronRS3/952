package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import com.rs.game.player.content.Magic;
import com.rs.utils.Utils;
import java.util.function.BooleanSupplier;

/**
 * SKILLS15 runecrafting travel: Runecrafting teleport tablets, talisman Locate, and the shared teleport journey used by the
 * runic attuner and the wicked hood.
 *
 * <ul>
 *   <li>Runecrafting teleport tablets 13598 (guild) and 13599-13611 (RS3 wiki "Runecrafting teleport tablets"): "Breaking a
 *       teleport transports the user outside the corresponding Runecrafting altar, or to the Runecrafting Guild ... A talisman,
 *       tiara, talisman staff, or a suitably imbued wicked hood is still needed to enter the altar after teleporting. No
 *       runecrafting teleport tablet can be used past Level 20 Wilderness." The landing tile is each gateway's own outside
 *       tile; the astral tablet lands at the walk-in astral altar.</li>
 *   <li>Talisman "Locate" (Runecrafting -> Talismans): "an indication of the direction of the mysterious ruins ... The message
 *       is generated in the chatbox." No RS3 transcript exists; the 910 port's text is kept: "The talisman pulls towards
 *       North-east." (APPROX).</li>
 *   <li>Teleport visuals: the standard tablet/teleport rise and land (Native950MagicTeleports 8939/1576 -> 8941/1577,
 *       CACHE-PROVEN ids already used by the house tablet). For the attuner and the hood the wiki shows no own effect: the
 *       same pair is used (INFERRED; preview with ;;item 57519 and its Teleport option).</li>
 * </ul>
 */
final class Native950RunecraftingSkills15Travel {
    private Native950RunecraftingSkills15Travel() { }

    static final int GUILD_TABLET = 13598;
    /** Guild teleport: the guild arrival tile used by the portal (Native950RunecraftingGuild.GUILD_ARRIVAL). */
    static final WorldTile GUILD = new WorldTile(1697, 5464, 2);

    /** Tablet id -> gateway, astral (null gateway) for 13611. */
    static WorldTile tabletDestination(int id) {
        switch (id) {
            case GUILD_TABLET: return new WorldTile(GUILD);
            case 13599: return Native950RunecraftingTravel.Gateway.AIR.outside();
            case 13600: return Native950RunecraftingTravel.Gateway.MIND.outside();
            case 13601: return Native950RunecraftingTravel.Gateway.WATER.outside();
            case 13602: return Native950RunecraftingTravel.Gateway.EARTH.outside();
            case 13603: return Native950RunecraftingTravel.Gateway.FIRE.outside();
            case 13604: return Native950RunecraftingTravel.Gateway.BODY.outside();
            case 13605: return Native950RunecraftingTravel.Gateway.COSMIC.outside();
            case 13606: return Native950RunecraftingTravel.Gateway.CHAOS.outside();
            case 13607: return Native950RunecraftingTravel.Gateway.NATURE.outside();
            case 13608: return Native950RunecraftingTravel.Gateway.LAW.outside();
            case 13609: return Native950RunecraftingTravel.Gateway.DEATH.outside();
            case 13610: return Native950RunecraftingTravel.Gateway.BLOOD.outside();
            case 13611: return new WorldTile(2156, 3863, 0);
            default: return null;
        }
    }

    static boolean handlesTablet(int id, String option) { return tabletDestination(id) != null && "Break".equalsIgnoreCase(option); }

    static String refusal(Player p, boolean tablet) {
        if (p.getTeleBlockDelay() > Utils.currentTimeMillis()) return "A teleblock prevents you from teleporting.";
        if (Native950Wilderness.contains(p) && (p.getY() - 3520) / 8 + 1 > 20) return "You cannot teleport above level 20 Wilderness.";
        if (p.isLocked() || p.hasTeleported() || p.getNextWorldTile() != null) return "Finish your current movement before teleporting.";
        return null;
    }

    static boolean breakTablet(Player p, int slot, int id) {
        Item item = p.getInventory().getItem(slot);
        WorldTile to = tabletDestination(id);
        if (item == null || item.getId() != id || to == null) return false;
        return journey(p, to, () -> Native950Skilling.exchangeSlot(p, slot, id, 1, new Item[0]), true);
    }

    /** A teleport with no item cost. */
    static boolean teleport(Player p, WorldTile to) { return journey(p, to, () -> true, false); }
    /** A teleport whose cost is paid by {@code payAtLanding} (false refuses the landing). */
    static boolean teleport(Player p, WorldTile to, BooleanSupplier payAtLanding) { return journey(p, to, payAtLanding, false); }

    private static boolean journey(Player p, WorldTile to, BooleanSupplier pay, boolean tablet) {
        if (p == null || !p.isNative950() || to == null) return false;
        String reason = refusal(p, tablet);
        if (reason != null) { p.sendMessage(reason); return false; }
        World.getRegion(to.getRegionId(), true);
        if (!World.isFloorFree(to.getPlane(), to.getX(), to.getY(), 1)) { p.sendMessage("The teleport cannot reach there right now."); return false; }
        p.resetWalkSteps(); p.setRouteEvent(null);
        return p.getActionManager().setAction(new Journey(to, pay));
    }

    static final class Journey extends Action {
        final WorldTile to; final BooleanSupplier pay; int stage; long ownedLock; Object channel, controller; WorldTile origin;
        Journey(WorldTile to, BooleanSupplier pay) { this.to = new WorldTile(to); this.pay = pay; }
        private boolean same(Player p) {
            return p.isActive() && !p.hasFinished() && !p.isDead() && p.getRealChannel() == channel
                && p.getControlerManager().getControler() == controller && origin.matches(p) && p.getNextWorldTile() == null;
        }
        @Override public boolean start(Player p) {
            channel = p.getRealChannel(); controller = p.getControlerManager().getControler(); origin = new WorldTile(p);
            if (!p.getControlerManager().processItemTeleport(new WorldTile(to)) || !same(p)) return false;
            if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);
            p.setNextAnimation(new Animation(Native950MagicTeleports.RISE_ANIMATION)); p.setNextGraphics(new Graphics(Native950MagicTeleports.RISE_GRAPHIC));
            p.lock(Native950MagicTeleports.DEPARTURE_TICKS + 2); ownedLock = p.getLockDelay(); setActionDelay(p, 0); return true;
        }
        @Override public boolean process(Player p) { return p.isActive() && !p.hasFinished(); }
        @Override public int processWithDelay(Player p) {
            if (stage++ == 0) return Native950MagicTeleports.DEPARTURE_TICKS - 1;
            if (stage == 2) {
                if (!same(p) || p.getLockDelay() != ownedLock || refusalAtLanding(p) || !p.getControlerManager().processItemTeleport(new WorldTile(to))) return -1;
                if (!pay.getAsBoolean()) return -1;
                p.getInventory().refresh(); p.getActionManager().forceStop();
                p.setNextWorldTile(new WorldTile(to)); p.getControlerManager().magicTeleported(Magic.ITEM_TELEPORT);
                p.setNextAnimation(new Animation(Native950MagicTeleports.LAND_ANIMATION)); p.setNextGraphics(new Graphics(Native950MagicTeleports.LAND_GRAPHIC));
                return 1;
            }
            if (ownedLock != 0 && p.getLockDelay() == ownedLock) p.unlock();
            return -1;
        }
        private boolean refusalAtLanding(Player p) { return p.getTeleBlockDelay() > Utils.currentTimeMillis(); }
        @Override public void stop(Player p) { if (ownedLock != 0 && p.getLockDelay() == ownedLock) p.unlock(); ownedLock = 0; }
    }

    // ------------------------------------------------------------------ talisman Locate

    static Native950RunecraftingTravel.Gateway talisman(int itemId) {
        for (Native950RunecraftingTravel.Gateway g : Native950RunecraftingTravel.Gateway.values()) if (g.talisman == itemId) return g;
        return null;
    }

    static boolean handlesLocate(int itemId, String option) { return talisman(itemId) != null && "Locate".equalsIgnoreCase(option); }

    static String locateText(Player p, WorldTile ruins) {
        String x = p.getX() >= ruins.getX() ? "west" : "east";
        String y = p.getY() > ruins.getY() ? "South" : "North";
        return "The talisman pulls towards " + y + "-" + x + ".";
    }

    static boolean locate(Player p, int itemId) {
        Native950RunecraftingTravel.Gateway g = talisman(itemId);
        if (p == null || g == null) return false;
        p.sendMessage(locateText(p, g.ruins()));
        return true;
    }
}
