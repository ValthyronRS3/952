package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.List;

/**
 * SKILLS11 construction: the portable sawmill (item 31043, scenery 89769 "Make Planks"; RS3 wiki "Portable sawmill").
 * "A portable skilling station that acts like a sawmill operator when planted ... It vanishes 5 minutes after being
 * placed. When using the sawmill, players are asked how many logs they would like to convert into planks. The cost for
 * making a plank with the sawmill is 10% lower than the cost from the sawmill operator." The fee table is the wiki's
 * (90 / 225 / 225 / 450 / 450 / ... = 90% of Template:Sawmill facility). The shared portable lifecycle implements the cached Extend existing option.
 */
public final class Native950ConstructionPortableSawmill {
    private Native950ConstructionPortableSawmill() { }

    public static final int ITEM = 31043, OBJECT = 89769;
    static final long LIFE_MS = 5 * 60 * 1000L;

    static boolean isSawmill(WorldObject o) { return o != null && o.getId() == OBJECT; }

    /** Deploys on the player's tile and steps them aside (as the other portable stations do). */
    public static WorldObject deploy(Player p, int slot) {
        if (p == null || slot < 0 || slot >= 28) return null;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != ITEM || !"Portable sawmill".equals(ObjectDefinitions.getObjectDefinitions(OBJECT).name)) return null;
        WorldTile tile = new WorldTile(p);
        if (!World.canMoveNPC(tile.getPlane(), tile.getX(), tile.getY(), 1) || World.getObjectWithSlot(tile, com.rs.game.Region.OBJECT_SLOT_FLOOR) != null
                || World.getObjectWithType(tile, 10) != null) { p.sendMessage("You can't place a portable sawmill here."); return null; }
        if (!Native950Skilling.exchangeSlot(p, slot, ITEM, 1, new Item[0])) return null;
        WorldObject mill = new WorldObject(OBJECT, 10, 0, tile.getX(), tile.getY(), tile.getPlane());
        Native950ProductionPortables.spawn(mill);
        if (!p.addWalkSteps(p.getX() - 1, p.getY(), 1)) if (!p.addWalkSteps(p.getX() + 1, p.getY(), 1)) if (!p.addWalkSteps(p.getX(), p.getY() + 1, 1)) p.addWalkSteps(p.getX(), p.getY() - 1, 1);
        p.sendMessage("You deploy a portable sawmill.");
        return mill;
    }

    /** The operator's conversion rows at 90% of the fee. */
    public static int[] conversion(int log) {
        for (int[] c : Native950PlankSeller.conversions()) if (c[0] == log && log != 58250) return new int[] { c[0], c[1], c[2] * 9 / 10 };
        return null;
    }

    /** Wiki Transcript:Portable sawmill: quantity input, then explicit per-plank price confirmation. */
    public static void open(Player p, WorldObject mill) { Native950ConstructionPortableSawmillUi.open(p, mill); }
    /** A deferred dialogue never discounts planks after its actual station expires or is replaced. */
    static boolean available(Player p, WorldObject mill) {
        return p != null && p.isNative950() && p.isActive() && !p.hasFinished() && !p.isDead()
                && !p.isLocked() && p.getNextWorldTile() == null && isSawmill(mill)
                && p.getPlane() == mill.getPlane() && p.withinDistance(mill, 2)
                && World.getObjectWithType(mill, mill.getType()) == mill;
    }
}
