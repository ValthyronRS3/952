package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.dialogue.Dialogue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * r6/worldnav: crossings the map places as a single object between two walkable tiles - stiles
 * ({@code Climb over}), the Grand Exchange underwall tunnel ({@code Climb-into}, Agility 21) and the
 * Wilderness wall ({@code Cross}, with the retail warning before entering). Rows come from
 * {@code resources/native950/worldnav-crossings-950.tsv}, generated and collision-checked against the
 * 950 map by {@code tools/worldnav/WorldnavCrossings.java} (both tiles free floor with a free
 * neighbour, the departure tile touching the object); each direction is its own row and the player's
 * own side picks it.
 *
 * <p>Values: RS3 wiki "Agility info" of the stile pages (level 1, 2 experience; the Tree Gnome
 * Stronghold river stile level 61) and of *Underwall tunnel (Grand Exchange)* (level 21, no
 * experience); *Wilderness wall*: crossing presents a warning prompt, whose text, title and buttons
 * are the 950 cache's own (interface 382 components 10, 11, 12 and the title on 15). The sequences are the 910 handlers'
 * for these exact objects (stile 1560, wall 6132, tunnel 2589/2591), pinned, and are not visually
 * verified in the 950 client. The Wilderness wall starts no legacy controller: this port has no PvP.
 */
final class Native950Crossings {
    static final String TABLE = "/native950/worldnav-crossings-950.tsv";
    static final int COLUMNS = 20;
    /** Interface 382 (Wilderness warning) text, verified against the raw component bytes. */
    static final String WARNING_TITLE = "Warning !", ENTER = "Enter Wilderness", STAY = "Don't Enter";
    static final String[] WARNING = {
        "If you proceed, you will enter the Wilderness.",
        "In the Wilderness:",
        "<col=ff0000>Other players can attack you.</col>",
        "If you drop items, other players may take them immediately.",
        "You will leave no gravestone behind if you die.",
        "You can opt-out of PvP by speaking to Vala in Edgeville.",
    };
    private static final Object BUSY = new Object();

    private Native950Crossings() { }

    static final class Row {
        final String kind, name, option, source;
        final int id, type, rotation, x, y, plane, level, startAnim, endAnim, teleportTick;
        final double xp;
        final boolean warn;
        final WorldTile from, to;
        Row(String[] c) {
            kind = c[0]; id = Integer.parseInt(c[1]); name = c[2]; type = Integer.parseInt(c[3]); rotation = Integer.parseInt(c[4]);
            x = Integer.parseInt(c[5]); y = Integer.parseInt(c[6]); plane = Integer.parseInt(c[7]); option = c[8];
            from = new WorldTile(Integer.parseInt(c[9]), Integer.parseInt(c[10]), plane);
            to = new WorldTile(Integer.parseInt(c[11]), Integer.parseInt(c[12]), plane);
            level = Integer.parseInt(c[13]); xp = Double.parseDouble(c[14]); startAnim = Integer.parseInt(c[15]);
            endAnim = Integer.parseInt(c[16]); teleportTick = Integer.parseInt(c[17]); warn = "1".equals(c[18]); source = c[19];
            if (!"STILE".equals(kind) && !"WALL".equals(kind) && !"TUNNEL".equals(kind)) throw new IllegalArgumentException("kind " + kind);
            if (level < 1 || level > 120 || xp < 0 || teleportTick < 1 || teleportTick > 10 || from.matches(to))
                throw new IllegalArgumentException("row " + id + "@" + x + "," + y);
        }
        boolean placed(WorldObject o) {
            return o != null && o.getId() == id && o.getType() == type && o.getRotation() == rotation
                    && o.getX() == x && o.getY() == y && o.getPlane() == plane;
        }
    }

    static final List<Row> ROWS;
    private static final Map<Long, List<Row>> BY_TILE = new HashMap<Long, List<Row>>();
    static {
        List<Row> rows = new ArrayList<Row>();
        try (InputStream in = Native950Crossings.class.getResourceAsStream(TABLE)) {
            if (in == null) throw new IllegalStateException("Missing " + TABLE);
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line; int number = 0;
            while ((line = reader.readLine()) != null) {
                number++;
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] c = line.split("\t", -1);
                if (c.length != COLUMNS) throw new IllegalStateException(TABLE + " line " + number + ": " + c.length + " columns");
                Row row = new Row(c);
                rows.add(row);
                long key = key(row.x, row.y, row.plane);
                List<Row> here = BY_TILE.get(key);
                if (here == null) BY_TILE.put(key, here = new ArrayList<Row>());
                here.add(row);
            }
        } catch (IOException | RuntimeException failure) {
            throw new IllegalStateException("Cannot load " + TABLE, failure);
        }
        ROWS = Collections.unmodifiableList(rows);
    }

    private static long key(int x, int y, int plane) { return ((long) plane << 32) | ((long) x << 16) | (y & 0xffffL); }

    /** Cacheless half of {@link #requirePinned}: every identity a row names has a pin. */
    static void requirePinnedKeysOnly(Properties pins) {
        Native950WorldNav.require(pins, "crossings.sha256");
        for (Row row : ROWS) {
            Native950WorldNav.require(pins, "object." + row.id);
            if (row.startAnim != -1) Native950WorldNav.require(pins, "seq." + row.startAnim);
            if (row.endAnim != -1) Native950WorldNav.require(pins, "seq." + row.endAnim);
        }
        for (String key : new String[] { "iface.382.10", "iface.382.11", "iface.382.12", "iface.382.15" }) Native950WorldNav.require(pins, key);
    }

    static void requirePinned(Properties pins) {
        requirePinnedKeysOnly(pins);
        for (Row row : ROWS) {
            com.rs.cache.loaders.ObjectDefinitions d = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(row.id);
            if (d == null || !row.name.equals(d.name) || d.options == null || !row.option.equals(d.options[0]))
                throw new IllegalStateException("Crossing definition changed: " + row.id);
        }
        byte[] text = com.rs.cache.Cache.STORE.getIndexes()[3].getFile(382, 11);
        for (String line : WARNING) if (!Native950WorldNav.carries(text, line)) throw new IllegalStateException("Wilderness warning text changed: " + line);
        if (!Native950WorldNav.carries(com.rs.cache.Cache.STORE.getIndexes()[3].getFile(382, 10), ENTER)
                || !Native950WorldNav.carries(com.rs.cache.Cache.STORE.getIndexes()[3].getFile(382, 12), STAY)
                || !Native950WorldNav.carries(com.rs.cache.Cache.STORE.getIndexes()[3].getFile(382, 15), WARNING_TITLE))
            throw new IllegalStateException("Wilderness warning buttons changed");
    }

    /** Every row for this exact placement whose option is the clicked one. */
    static List<Row> rows(WorldObject object, int option) {
        List<Row> out = new ArrayList<Row>();
        if (object == null || option < 1 || option > 5) return out;
        List<Row> here = BY_TILE.get(key(object.getX(), object.getY(), object.getPlane()));
        if (here == null) return out;
        com.rs.cache.loaders.ObjectDefinitions d = object.getDefinitions();
        String clicked = d == null || d.options == null || option > d.options.length ? null : d.options[option - 1];
        for (Row row : here) if (row.placed(object) && row.option.equalsIgnoreCase(clicked)) out.add(row);
        return out;
    }

    static boolean accepts(WorldObject object, int option) { return !rows(object, option).isEmpty(); }

    /** The direction whose departure tile is nearest the player: the side they are on. */
    static Row select(Player player, WorldObject object, int option) {
        Row best = null; int nearest = Integer.MAX_VALUE;
        for (Row row : rows(object, option)) {
            if (player.getPlane() != row.plane) continue;
            int d = Math.max(Math.abs(player.getX() - row.from.getX()), Math.abs(player.getY() - row.from.getY()));
            if (d < nearest) { best = row; nearest = d; }
        }
        return best;
    }

    static WorldTile approach(Player player, WorldObject object, int option) {
        Row row = select(player, object, option);
        return row == null ? null : new WorldTile(row.from);
    }

    static String use(Player player, WorldObject object, int option) {
        Row row = select(player, object, option);
        if (row == null || !Native950Mining.current(object)) return "That crossing is unavailable";
        if (player.isLocked() || player.getTemporaryAttributtes().get(BUSY) != null) return "You cannot do that right now";
        if (!row.from.matches(player) || player.hasWalkSteps()) return "Stand beside it before crossing";
        if (row.level > 1 && player.getSkills().getLevel(Skills.AGILITY) < row.level)
            return "You need an Agility level of " + row.level + " to use this shortcut";
        if (!World.isFloorFree(row.to.getPlane(), row.to.getX(), row.to.getY(), 1)) return "The other side is blocked";
        if (row.warn) { player.getDialogueManager().startDialogue(new Warning(player, object, row)); return null; }
        return start(player, object, row) ? null : "You cannot do that right now";
    }

    static boolean start(Player player, WorldObject object, Row row) {
        return player.getActionManager().setAction(new Crossing(object, row));
    }

    /** A lock-step crossing on the existing ActionManager: face, animate, move on the row's tick, reward on arrival. */
    static final class Crossing extends Action {
        final WorldObject object; final Row row;
        Object controller; boolean started, moved, done; int ticks;
        Crossing(WorldObject object, Row row) { this.object = object; this.row = row; }

        @Override public boolean start(Player p) {
            if (p.isLocked() || p.isDead() || !p.isActive() || p.hasFinished() || p.hasWalkSteps() || p.getNextWalkDirection() != -1
                    || p.hasTeleported() || p.getNextWorldTile() != null || p.isNative950ForceMovementActive() || p.getNextForceMovement() != null
                    || !row.from.matches(p) || !Native950Mining.current(object)
                    || !World.isFloorFree(row.to.getPlane(), row.to.getX(), row.to.getY(), 1)) return false;
            controller = p.getControlerManager().getControler(); started = true;
            p.getTemporaryAttributtes().put(BUSY, this);
            p.lock(); p.setNextFaceWorldTile(row.to);
            if (row.startAnim != -1 && Native950WorldNav.pinned("seq", row.startAnim)) p.setNextAnimation(new Animation(row.startAnim));
            setActionDelay(p, 0);
            return true;
        }

        @Override public boolean process(Player p) {
            if (!p.isActive() || p.hasFinished() || p.isDead() || ticks > 20 || controller != p.getControlerManager().getControler()) return false;
            if (!moved && !Native950Mining.current(object)) return false;
            return p.getNextWorldTile() == null || moved && row.to.matches(p.getNextWorldTile());
        }

        @Override public int processWithDelay(Player p) {
            ticks++;
            if (!moved) {
                if (ticks < row.teleportTick) return 0;
                if (!World.isFloorFree(row.to.getPlane(), row.to.getX(), row.to.getY(), 1)) { p.sendMessage("The other side is blocked."); return -1; }
                moved = true;
                if (row.endAnim != -1 && Native950WorldNav.pinned("seq", row.endAnim)) p.setNextAnimation(new Animation(row.endAnim));
                p.setNextWorldTile(new WorldTile(row.to));
                return 0;
            }
            if (!row.to.matches(p)) return 0;
            done = true;
            if ("WALL".equals(row.kind)) Native950LeaguesGlobal.wildernessWall(p);
            if (row.xp > 0) p.getSkills().addXp(Skills.AGILITY, row.xp);
            return -1;
        }

        @Override public void stop(Player p) {
            if (!started) return;
            if (p.getTemporaryAttributtes().get(BUSY) == this) p.getTemporaryAttributtes().remove(BUSY);
            if (!done && !moved) p.setNextAnimation(new Animation(-1));
            p.unlock();
        }
    }

    /**
     * The retail warning before entering the Wilderness, in the chatbox: the cache text over two
     * pages, then its own "Enter Wilderness" / "Don't Enter". Every reply re-checks that nothing moved:
     * same channel, controller, tile and object, not locked, and this dialogue still the open one.
     */
    static final class Warning extends Dialogue {
        final Player actor; final WorldObject object; final Row row; final WorldTile origin; final Object controller;
        final io.netty.channel.Channel channel; int page;
        Warning(Player actor, WorldObject object, Row row) {
            this.actor = actor; this.object = object; this.row = row; origin = new WorldTile(actor);
            controller = actor.getControlerManager().getControler(); channel = actor.getRealChannel();
        }
        boolean current() {
            return actor.getRealChannel() == channel && actor.getControlerManager().getControler() == controller && actor.matches(origin)
                    && !actor.isLocked() && Native950Mining.current(object) && actor.getDialogueManager().getDialogue() == this;
        }
        @Override public void start() { sendDialogue(WARNING[0], WARNING[1] + " " + WARNING[2], WARNING[3]); }
        @Override public void run(int interfaceId, int componentId) {
            if (!current()) { end(); return; }
            if (page == 0) { if (interfaceId != 1186 || componentId != 8) return; page = 1; sendDialogue(WARNING[4], WARNING[5]); return; }
            if (page == 1) { if (interfaceId != 1186 || componentId != 8) return; page = 2; sendOptionsDialogue(WARNING_TITLE, ENTER, STAY); return; }
            if (interfaceId != 1188 || componentId != OPTION_1 && componentId != OPTION_2) return;
            end();
            if (componentId != OPTION_1 || actor.getDialogueManager().hasDialogue()) return;
            if (!Native950Crossings.start(actor, object, row)) actor.sendMessage("You cannot do that right now.");
        }
        @Override public void finish() { }
    }
}
