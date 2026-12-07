package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;

import static com.rs.game.player.client.Native950QHeartstealer.*;

/**
 * Heartstealer world: workshop objects, private gala and basement hubs, bomb crafting clicks.
 */
final class Native950QHeartstealerWorld {
    private final Native950QHeartstealer q;

    Native950QHeartstealerWorld(Native950QHeartstealer q) { this.q = q; }

    static int ensure(int region) {
        int n = 0;
        n += place(region, PARTS, PARTS_TILE, 10, 0);
        n += place(region, CHEESE_CRATE, t(GALA_HUB.getX() - 1, GALA_HUB.getY() - 1, 0), 10, 0);
        n += place(region, GALA_STAIRS_UP, t(GALA_HUB.getX(), GALA_HUB.getY() - 2, 0), 10, 0);
        n += place(region, GALA_STAIRS_DOWN, t(GALA_UPPER.getX(), GALA_UPPER.getY(), 1), 10, 1);
        n += place(region, LEVER_N, t(BASEMENT_HUB.getX() - 2, BASEMENT_HUB.getY(), 0), 10, 0);
        n += place(region, LEVER_E, BASEMENT_HUB, 10, 0);
        n += place(region, LEVER_W, t(BASEMENT_HUB.getX() + 2, BASEMENT_HUB.getY(), 0), 10, 0);
        n += place(region, DISPLAY_OPEN, DISPLAY_TILE, 10, 0);
        n += place(region, HIDE, t(BASEMENT_HUB.getX(), BASEMENT_HUB.getY() - 2, 0), 10, 0);
        return n;
    }

    private static int place(int region, int id, WorldTile tile, int type, int rot) {
        if (tile.getRegionId() != region) return 0;
        World.getRegion(region, true);
        if (World.getObjectWithId(tile, id) != null) return 0;
        World.spawnObject(new WorldObject(id, type, rot, tile.getX(), tile.getY(), tile.getPlane()));
        return 1;
    }

    boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!q.valid(p) || o == null || option < 1) return false;
        int id = o.getId();
        if (q.stage(p) == STARTED && !q.flag(p, BOMBS) && bombObject(o)) return true;
        if (q.stage(p) == STARTED && q.flag(p, ENTERED)) {
            if (id == GALA_STAIRS_DOWN && o.getPlane() == 1) return option == 1;
            if (id == GALA_STAIRS_UP && o.getPlane() == 0) return option == 1;
        }
        if (q.stage(p) == STARTED && q.flag(p, DISTRACT)) {
            if (id == LEVER_N || id == LEVER_E || id == LEVER_W) return option == 1;
            if (id == DISPLAY_OPEN || id == DISPLAY_TAKE) return option == 1;
            if (id == HIDE) return option == 1;
        }
        if (q.stage(p) == STARTED && q.flag(p, ENTERED) && id == CHEESE_CRATE && !q.flag(p, CHEESE))
            return option == 1;
        return false;
    }

    void useObject(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (bombObject(o)) {
            bombClick(p, o);
            return;
        }
        if (id == GALA_STAIRS_DOWN && o.getPlane() == 1) {
            p.sendMessage("A museum guard blocks the stairs. Try the other way.");
            return;
        }
        if (id == GALA_STAIRS_UP && o.getPlane() == 0) {
            p.setNextWorldTile(GALA_UPPER);
            q.placeGalaNpcPublic(p, DWARF, p.getX(), p.getY());
            p.sendMessage("You climb to the upper gallery.");
            return;
        }
        if (id == CHEESE_CRATE) {
            q.addFlag(p, CHEESE);
            p.sendMessage("You find a cheese platter in the crate.");
            q.refreshGuide(p);
            return;
        }
        if (id == HIDE) {
            p.sendMessage("You hide in the crate for a moment.");
            return;
        }
        if (id == LEVER_N || id == LEVER_E || id == LEVER_W) {
            pullLever(p, o);
            return;
        }
        if (id == DISPLAY_OPEN && q.leversDone(p)) {
            World.spawnObject(new WorldObject(DISPLAY_TAKE, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()));
            q.addFlag(p, CASE);
            p.sendMessage("The display case opens.");
            return;
        }
        if (id == DISPLAY_TAKE && q.leversDone(p) && q.flag(p, CASE)) {
            World.spawnObject(new WorldObject(DISPLAY_EMPTY, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()));
            q.talk.rubyReveal(p);
        }
    }

    void pullLever(Player p, WorldObject o) {
        if (!q.at(p, STARTED) || !q.flag(p, DISTRACT) || o == null) return;
        int id = o.getId();
        if (id == LEVER_N) q.addFlag(p, LEV_N);
        else if (id == LEVER_E) q.addFlag(p, LEV_E);
        else if (id == LEVER_W) q.addFlag(p, LEV_W);
        else return;
        p.sendMessage("You pull the lever.");
        q.refreshGuide(p);
    }

    private void bombClick(Player p, WorldObject o) {
        int kind = bombKind(o.getId());
        if (kind < 0) return;
        if (!optObject(o, 1)) {
            morphBomb(p, o, kind);
            return;
        }
        q.bombStep(p, kind);
    }

    private void morphBomb(Player p, WorldObject o, int kind) {
        int active = activeId(kind);
        if (active < 0 || o.getId() == active) {
            q.bombStep(p, kind);
            return;
        }
        World.spawnObject(new WorldObject(active, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()));
        p.sendMessage("You prepare the next step of the smoke bombs.");
        q.bombStep(p, kind);
    }

    private static boolean bombObject(WorldObject o) {
        if (o == null) return false;
        int id = o.getId();
        return (o.matches(WORKBENCH_TILE) && (id == WORKBENCH || id == WORKBENCH_A))
                || (o.matches(PARTS_TILE) && (id == PARTS || id == PARTS_A))
                || (o.matches(FISH_TILE) && (id == FISH || id == FISH_A))
                || (o.matches(POWDER_TILE) && (id == POWDER || id == POWDER_A));
    }

    private static int bombKind(int id) {
        if (id == POWDER || id == POWDER_A) return POWDER;
        if (id == PARTS || id == PARTS_A) return PARTS;
        if (id == WORKBENCH || id == WORKBENCH_A) return WORKBENCH;
        if (id == FISH || id == FISH_A) return FISH;
        return -1;
    }

    private static int activeId(int kind) {
        if (kind == POWDER) return POWDER_A;
        if (kind == PARTS) return PARTS_A;
        if (kind == WORKBENCH) return WORKBENCH_A;
        if (kind == FISH) return FISH_A;
        return -1;
    }

    private static boolean optObject(WorldObject o, int option) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
        if (d.options == null || option < 1 || option > d.options.length) return false;
        String got = d.options[option - 1];
        return got != null && !got.isEmpty();
    }
}
