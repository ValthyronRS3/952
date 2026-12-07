package com.rs.game.player.client;

import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;

import static com.rs.game.player.client.Native950QVioletIsBlueToo.*;

/**
 * Violet is Blue Too world: portal, house, clue searches, farm chest, wonky trees, lampposts, doors, list, Hal launch.
 */
final class Native950QVioletIsBlueTooWorld {
    private final Native950QVioletIsBlueToo q;

    Native950QVioletIsBlueTooWorld(Native950QVioletIsBlueToo q) { this.q = q; }

    static final int[] MORPH_BASE = {118750, 118752, 118754, 118756};
    static final int[] MORPH_SEARCH = {CHEST, RUG, FIREPLACE, BARREL};
    static final WorldTile[] MORPH_TILE = {CHEST_T, RUG_T, FIRE_T, BARREL_T};

    static final WorldTile[] LAMP_TILE = {
            t(5182, 9788, 0), t(5184, 9788, 0), t(5186, 9788, 0), t(5188, 9788, 0), t(5184, 9770, 0)
    };
    static final WorldTile[] DOOR_TILE = {D0, D1, D2, D3};
    static final int[] DOOR_KNOCK = {118773, 118776, 118779, 118782};
    static final int[] DOOR_DECO = {118774, 118777, 118780, 118783};

    void useObject(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == PORTAL_IN) {
            if (q.stage(p) < STARTED) {
                p.sendMessage("Talk to Postie Pete first.");
                return;
            }
            p.setNextWorldTile(SNOW_ENTRY);
            p.sendMessage("You enter the Land of Snow.");
            return;
        }
        if (id == PORTAL_OUT) {
            p.setNextWorldTile(PORTAL_TILE);
            p.sendMessage("You leave the Land of Snow.");
            return;
        }
        if (id == HOUSE_DOOR && option == 1) {
            p.setNextWorldTile(HOUSE_IN);
            p.sendMessage("You enter Violet's house.");
            return;
        }
        if (isClueSearch(p, o, option)) {
            clueSearch(p, clueIndex(o));
            return;
        }
        if (id == LETTERS && (option == 1 || option == 2)) {
            if (!Native950QuestExchange.owns(p, LETTER)) {
                if (!p.getInventory().hasFreeSlots()) { p.sendMessage("You need inventory space."); return; }
                p.getInventory().addItem(new Item(LETTER, 1));
            }
            p.sendMessage("You take Violet's letters.");
            return;
        }
        if (o.matches(OUTSIDE_PEEK) && option == 1) {
            q.addFlag(p, OUTSIDE);
            p.sendMessage("You peek outside at the snow.");
            return;
        }
        if (id == FARM_CHEST && option == 1) {
            p.sendMessage("You open the chest and find festive supplies.");
            q.talk.farmChest(p);
            return;
        }
        if (id == LIST && option == 1) {
            p.sendMessage("You take Santa's naughty-or-nice list.");
            q.advanceTim(p, 7);
            return;
        }
        int wonky = wonkyAt(o);
        if (wonky >= 0) {
            if (wonky == 0 && id == WONKY_FARM && option == 1) {
                p.sendMessage("You inspect the wonky tree on the farm.");
                return;
            }
            if (wonky == 1 && (id == WONKY_TOWN || id == 118765) && option == 1) {
                World.spawnObject(new WorldObject(WONKY_DONE, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()));
                p.sendMessage("You decorate the wonky tree.");
                return;
            }
            if (id == WONKY_DONE && option == 1) {
                q.addFlag(p, ADMIRE);
                p.sendMessage("You admire your handiwork.");
                return;
            }
            return;
        }
        int lamp = lampAt(o);
        if (lamp >= 0 && (option == 1 || (o.getId() == 118729 && option == 1))) {
            int n = lamps(q.questFlags(p));
            if (n <= lamp) {
                q.setFlags(p, withLamps(q.questFlags(p), lamp + 1));
                World.spawnObject(new WorldObject(LAMPPOST_DECO, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()));
                p.sendMessage("You decorate the lamppost (" + (lamp + 1) + "/5).");
            }
            return;
        }
        int door = doorAt(o);
        if (door >= 0) {
            int mask = doors(q.questFlags(p));
            if (id == DOOR_KNOCK[door] && option == 1) {
                World.spawnObject(new WorldObject(DOOR_DECO[door], o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()));
                p.sendMessage("You knock, then hang a wreath.");
                q.setFlags(p, withDoors(q.questFlags(p), mask | (1 << door)));
                return;
            }
            if (id == DOOR_DECO[door] && option == 1 && (mask & (1 << door)) == 0) {
                World.spawnObject(new WorldObject(DOOR_DECO[door], o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()));
                q.setFlags(p, withDoors(q.questFlags(p), mask | (1 << door)));
                p.sendMessage("You decorate the door.");
            }
        }
    }

    void useInventory(Player p, int slot, int id, String option) {
        if (id != HAL_ITEM || !"Launch".equalsIgnoreCase(option)) return;
        if (!p.withinDistance(HILL_LAUNCH, 4)) {
            p.sendMessage("You need to be on the hill south of Yeti Town.");
            return;
        }
        int n = launch(q.questFlags(p));
        if (n >= 3) {
            p.sendMessage("Hal has already flown far enough.");
            return;
        }
        q.setFlags(p, withLaunch(q.questFlags(p), n + 1));
        p.sendMessage("You launch Hal into the air! (" + (n + 1) + "/3)");
        if (n + 1 >= 3) p.sendMessage("Hal soars over Yeti Town.");
    }

    static int ensure(int region) {
        int n = 0;
        n += place(region, WONKY_FARM, WONKY_FARM_T, 10, 1);
        n += place(region, WONKY_TOWN, WONKY_TOWN_T, 10, 1);
        n += place(region, FARM_CHEST, FARM_CHEST_T, 10, 1);
        n += place(region, LIST, LIST_T, 10, 0);
        for (int i = 0; i < LAMP_TILE.length; i++) {
            WorldTile t = LAMP_TILE[i];
            if (t.getRegionId() != region) continue;
            World.getRegion(region, true);
            WorldObject cur = World.getObjectWithId(t, LAMPPOST_DECO);
            if (cur != null) continue;
            if (World.getObjectWithId(t, 118729) == null && World.getObjectWithId(t, LAMPPOST_DECO) == null)
                n += place(region, LAMPPOST_DECO, t, 10, 3);
        }
        for (int i = 0; i < DOOR_TILE.length; i++) {
            WorldTile t = DOOR_TILE[i];
            if (t.getRegionId() != region) continue;
            World.getRegion(region, true);
            if (World.getObjectWithId(t, DOOR_KNOCK[i]) != null || World.getObjectWithId(t, DOOR_DECO[i]) != null) continue;
            n += place(region, DOOR_KNOCK[i], t, 0, 0);
        }
        return n;
    }

    private static int place(int region, int id, WorldTile t, int type, int rot) {
        if (t.getRegionId() != region) return 0;
        World.getRegion(region, true);
        if (World.getObjectWithId(t, id) != null) return 0;
        World.spawnObject(new WorldObject(id, type, rot, t.getX(), t.getY(), t.getPlane()));
        return 1;
    }

    boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!q.valid(p) || o == null || option < 1) return false;
        int id = o.getId(), s = q.stage(p);
        if (id == PORTAL_IN) return s == 0 || s == STARTED || s >= COMPLETE;
        if (id == PORTAL_OUT) return s >= STARTED;
        if (s != STARTED) return s >= COMPLETE && (id == FARM_CHEST || id == LIST);
        if (id == HOUSE_DOOR) return option == 1;
        if (isClueSearch(p, o, option)) return true;
        if (id == LETTERS) return true;
        if (o.matches(OUTSIDE_PEEK)) return true;
        if (id == FARM_CHEST) return option == 1;
        if (id == LIST && tim(q.questFlags(p)) >= 6) return option == 1;
        if (wonkyAt(o) >= 0) return option == 1;
        int la = lampAt(o);
        if (la >= 0 && lamps(q.questFlags(p)) <= la) return option == 1;
        int door = doorAt(o);
        if (door >= 0 && (id == DOOR_KNOCK[door] || id == DOOR_DECO[door])) return option == 1;
        return false;
    }

    private boolean isClueSearch(Player p, WorldObject o, int option) {
        if (q.stage(p) != STARTED || option != 1) return false;
        return clueIndex(o) >= 0 && clue(q.questFlags(p)) < 4;
    }

    private void clueSearch(Player p, int index) {
        int c = clue(q.questFlags(p));
        if (index != c) {
            p.sendMessage("Violet wanted you to search her clues in order.");
            return;
        }
        q.setFlags(p, withClue(q.questFlags(p), c + 1));
        p.sendMessage("You search the " + new String[]{"chest", "rug", "fireplace", "barrel"}[index] + " (" + (c + 1) + "/4).");
        if (c + 1 >= 4) p.sendMessage("Talk to Violet about what you found.");
    }

    static int clueIndex(WorldObject o) {
        if (o == null) return -1;
        for (int i = 0; i < MORPH_TILE.length; i++) {
            if (!o.matches(MORPH_TILE[i])) continue;
            if (o.getId() == MORPH_SEARCH[i] || o.getId() == MORPH_BASE[i]) return i;
            return i;
        }
        return -1;
    }

    static int lampAt(WorldObject o) {
        if (o == null) return -1;
        for (int i = 0; i < LAMP_TILE.length; i++)
            if (o.matches(LAMP_TILE[i]) && (o.getId() == 118729 || o.getId() == LAMPPOST_DECO)) return i;
        return -1;
    }

    static int doorAt(WorldObject o) {
        if (o == null) return -1;
        for (int i = 0; i < DOOR_TILE.length; i++)
            if (o.matches(DOOR_TILE[i]) && (o.getId() == DOOR_KNOCK[i] || o.getId() == DOOR_DECO[i])) return i;
        return -1;
    }

    static int wonkyAt(WorldObject o) {
        if (o == null) return -1;
        if (o.matches(WONKY_FARM_T) && (o.getId() == WONKY_FARM || o.getId() == WONKY_TOWN || o.getId() == WONKY_DONE)) return 0;
        if (o.matches(WONKY_TOWN_T) && (o.getId() == WONKY_TOWN || o.getId() == 118765 || o.getId() == WONKY_DONE)) return 1;
        return -1;
    }

    private static WorldTile t(int x, int y, int p) { return new WorldTile(x, y, p); }
}
