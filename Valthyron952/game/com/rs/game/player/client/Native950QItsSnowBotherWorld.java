package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;

import static com.rs.game.player.client.Native950QItsSnowBother.*;

/**
 * It's Snow Bother world: Christmas Village bench/map/request and authored city sleighs, snow piles and decoration hotspots.
 */
final class Native950QItsSnowBotherWorld {
    private final Native950QItsSnowBother q;

    Native950QItsSnowBotherWorld(Native950QItsSnowBother q) { this.q = q; }

    static int ensure(int region) {
        int n = 0;
        n += place(region, BENCH_OBJ, BENCH_TILE, 10, 0);
        n += place(region, SPIRIT_MAP, MAP_TILE, 10, 0);
        n += place(region, REQUEST_OBJ, REQUEST_TILE, 10, 0);
        for (int c = 0; c < 3; c++) {
            n += place(region, SLEIGH_SEARCH, SLEIGH_TILE[c], 10, 0);
            n += place(region, DECORATIONS, DECO_TILE[c], 10, 0);
            for (WorldTile snow : SNOW_TILE[c])
                n += place(region, SNOW_PILE, snow, 10, 0);
        }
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
        if (!q.valid(p) || o == null || option < 1 || q.stage(p) != STARTED) return false;
        int id = o.getId();
        if (id == SPIRIT_MAP && o.matches(MAP_TILE) && opt(o, option, "Investigate")) return true;
        if (id == BENCH_OBJ && o.matches(BENCH_TILE) && opt(o, option, "Create")) return true;
        if (id == REQUEST_OBJ && o.matches(REQUEST_TILE) && opt(o, option, "Take"))
            return allCitiesDone(q.questFlags(p)) && !q.flag(p, REQUEST);
        if (id == SLEIGH_SEARCH && sleighTile(o) >= 0 && opt(o, option, "Search")) return true;
        if (id == SNOW_PILE && snowTile(o) >= 0 && opt(o, option, "Search")) return true;
        if (id == DECORATIONS && decoTile(o) >= 0 && opt(o, option, "Add")) return true;
        return false;
    }

    void useObject(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == SPIRIT_MAP) {
            q.talk.investigateMap(p);
            return;
        }
        if (id == BENCH_OBJ) {
            q.talk.createBench(p);
            return;
        }
        if (id == REQUEST_OBJ) {
            if (!q.giveSack(p)) p.sendMessage("You need backpack space for Santa's sack.");
            else {
                p.sendMessage("You take Santa's request and receive his present sack.");
                q.refreshGuide(p);
            }
            return;
        }
        if (id == SLEIGH_SEARCH) {
            searchSleigh(p, o);
            return;
        }
        if (id == SNOW_PILE) {
            searchSnow(p, o);
            return;
        }
        if (id == DECORATIONS) {
            addDecorations(p, o);
        }
    }

    private void searchSleigh(Player p, WorldObject o) {
        int city = sleighTile(o);
        if (city < 0 || !q.at(p, STARTED) || !q.flag(p, BENCH)) return;
        int st = cityState(q.questFlags(p), city);
        if (st >= 1) {
            p.sendMessage("You have already searched this sleigh.");
            return;
        }
        int next = withCity(q.questFlags(p), city, 1);
        if (!q.setFlags(p, next)) return;
        p.sendMessage("You search the sleigh and spot where snow has piled up around " + cityLabel(city) + ".");
        q.refreshGuide(p);
    }

    private void searchSnow(Player p, WorldObject o) {
        int city = snowTile(o);
        if (city < 0 || !q.at(p, STARTED) || !q.flag(p, BENCH)) return;
        int st = cityState(q.questFlags(p), city);
        if (st < 1) {
            p.sendMessage("Search the city's sleigh first.");
            return;
        }
        int count = snowCount(q.questFlags(p), city);
        if (count >= 5) {
            p.sendMessage("You have gathered enough snow here.");
            return;
        }
        int nextState = st + 1;
        if (nextState > 6) nextState = 6;
        int next = withCity(q.questFlags(p), city, nextState);
        if (!q.setFlags(p, next)) return;
        p.sendMessage("You dig through the snow pile (" + snowCount(q.questFlags(p), city) + "/5).");
        q.refreshGuide(p);
    }

    private void addDecorations(Player p, WorldObject o) {
        int city = decoTile(o);
        if (city < 0 || !q.at(p, STARTED) || !q.flag(p, BENCH)) return;
        if (snowCount(q.questFlags(p), city) < 5) {
            p.sendMessage("You need more snow from around " + cityLabel(city) + " first.");
            return;
        }
        if (cityDone(q.questFlags(p), city)) {
            p.sendMessage("This city is already decorated.");
            return;
        }
        int next = withCity(q.questFlags(p), city, 7);
        if (!q.setFlags(p, next)) return;
        p.sendMessage("You hang the missing decorations and Christmas spirit flares back to life in " + cityLabel(city) + ".");
        if (allCitiesDone(q.questFlags(p)))
            p.sendMessage("All three cities are ready. Return to the Christmas spirit map in the village.");
        q.refreshGuide(p);
    }

    private static int sleighTile(WorldObject o) {
        for (int c = 0; c < 3; c++)
            if (o.matches(SLEIGH_TILE[c])) return c;
        return -1;
    }

    private static int snowTile(WorldObject o) {
        for (int c = 0; c < 3; c++)
            for (WorldTile t : SNOW_TILE[c])
                if (o.matches(t)) return c;
        return -1;
    }

    private static int decoTile(WorldObject o) {
        for (int c = 0; c < 3; c++)
            if (o.matches(DECO_TILE[c])) return c;
        return -1;
    }

    private static String cityLabel(int c) {
        return c == CITY_FAL ? "Falador" : c == CITY_LUM ? "Lumbridge" : "Varrock";
    }

    private static boolean opt(WorldObject o, int option, String label) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
        if (d.options == null || option < 1 || option > d.options.length) return false;
        String got = d.options[option - 1];
        return got != null && got.equalsIgnoreCase(label);
    }
}
