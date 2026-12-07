package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.ForceMovement;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Toxin maze (RuneScape Wiki, <i>Dungeoneering/Puzzles#Toxin maze</i>): "A maze with long, tight corridors blocked by magical
 * doors in which the player must reach the centre before poison gas kills them ... Next to the entrance of the room is a
 * switch that must be pulled to progress. When pulled, a countdown starts until a toxin spreads through the room, dealing
 * continuous damage. There is a chest in the centre of the room that will stop the toxin and remove the obstacles, but this is
 * never necessary for reaching the doors. Pedestals scattered around the corridors will impede the player's progress, but they
 * can be mined ... If the player is able to unlock the chest without using up the grace time, they will be rewarded with some
 * items. Upon completion of the puzzle, all obstacles within the maze will disappear ... After a while, the toxin graphic
 * disappears but will continue to deal damage in the room."
 *
 * <p>Template column 20: five rings of "Barrier" walls (49341, Go-through; the entrance barrier 49344 at (8,1) opens with the
 * switch), the switch (6,1), the locked chest (8,8). The original engine's maze: a critical path from the entrance through the
 * rings to the centre, every other corridor ({@link Connector} spot) blocked by a pedestal; the doors unlock when the switch
 * is pulled; 80 ticks of grace, then 10% of life points every five ticks to everyone in the room. Opening the chest in time
 * (Thieving 1, 25.5 experience) stops the toxin, clears the pedestals and pays the level-1 thief's chest (up to 10,000
 * coins, often charms, sometimes a herb); afterwards it is empty.</p>
 */
final class Native950DgPuzzleToxinMaze extends Native950DgPuzzle {
    static final int BARRIER = 49341, ENTRANCE = 49344, TICK_SPEED = 5, TOTAL_TICKS = 80;
    static final int[] SWITCH = {49351, 49352, 49353, 54409, 49353}, SWITCH_DOWN = {49384, 49385, 49386, -1, 49386};
    static final int[] CHEST = {49345, 49346, 49347, 54407, 32462}, CHEST_OPEN = {49348, 49349, 49350, 54408, 32679};
    static final int[][] PEDESTALS = {{49370, 49371, 49372, 49373, 49374}, {49360, 49361, 49362, 49363, 49364},
            {49365, 49366, 49367, 49368, 49369}, {54412, 54413, 54414, 54415, 54416}, {33396, 33397, 33475, 33567, 33569}};
    static final int RUSTY_COINS = 18201;
    static int[] objectIds() {
        List<Integer> ids = new ArrayList<Integer>();
        ids.add(BARRIER); ids.add(ENTRANCE);
        for (int[] a : new int[][]{SWITCH, CHEST}) for (int id : a) ids.add(id);
        for (int[] a : PEDESTALS) for (int id : a) ids.add(id);
        int[] out = new int[ids.size()]; for (int i = 0; i < out.length; i++) out[i] = ids.get(i); return out;
    }

    boolean pulled, expired, chestOpened;
    int clock, pulledAt;
    final List<WorldObject> blockers = new ArrayList<WorldObject>();
    Maze maze;

    Native950DgPuzzleToxinMaze(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order) { super(f, rs, type, order); }

    @Override void open() {
        maze = new Maze(random());
        for (Connector c : maze.connectors) if (c.blocked)
            blockers.add(spawn(PEDESTALS[theme][random().nextInt(PEDESTALS[theme].length)], 10, 0, c.x, c.y));
    }
    boolean pedestal(int id) { for (int x : PEDESTALS[theme]) if (x == id) return true; return false; }

    @Override boolean claimsObject(WorldObject o, int option) {
        int id = o.getId();
        return option == 1 && (id == SWITCH[theme] || id == CHEST[theme] || id == BARRIER || id == ENTRANCE || pedestal(id));
    }
    @Override void object(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == SWITCH[theme]) pull(p, o);
        else if (id == CHEST[theme]) chest(p, o);
        else if (id == ENTRANCE && !pulled) p.sendMessage("The barrier won't let you pass, I wonder what that lever is for...");
        else if (id == BARRIER || id == ENTRANCE) goThrough(p, o);
        else if (pedestal(id)) mine(p, o);
    }
    private void pull(Player p, WorldObject o) {
        if (pulled) { p.sendMessage("The switch has already been pulled."); return; }
        pulled = true; pulledAt = clock;
        if (SWITCH_DOWN[theme] > 0) replace(o, SWITCH_DOWN[theme]);
        p.lock(1);
        p.setNextAnimation(new Animation(832));
        solve(); // the doors unlock at once (original engine)
    }
    @Override String completeMessage() {
        return "You press the switch, and both the chest in the center of the room and the door next to you unlock. A strange ticking sound comes from beneath the floor.";
    }
    /** A barrier wall: step through it to the tile on its other side. */
    private void goThrough(Player p, WorldObject o) {
        int rot = o.getRotation();
        WorldTile out = new WorldTile(o.getX(), o.getY(), o.getPlane());
        WorldTile in = new WorldTile(o.getX() + com.rs.utils.Utils.ROTATION_DIR_X[rot], o.getY() + com.rs.utils.Utils.ROTATION_DIR_Y[rot], o.getPlane());
        WorldTile target = p.matches(out) ? in : p.matches(in) ? out : null;
        if (target == null) { p.sendMessage("You need to stand in front of the barrier."); return; }
        WorldTile from = new WorldTile(p);
        int dx = target.getX() - from.getX(), dy = target.getY() - from.getY();
        p.lock(2);
        p.setNextWorldTile(target);
        p.setNextForceMovement(new ForceMovement(from, 0, target, 1, dx > 0 ? ForceMovement.EAST : dx < 0 ? ForceMovement.WEST : dy > 0 ? ForceMovement.NORTH : ForceMovement.SOUTH));
        p.setNextAnimation(new Animation(9516));
        p.setNextGraphics(new Graphics(2609));
    }
    private void mine(Player p, WorldObject o) {
        p.sendMessage("You swing your pickaxe at the pedestal.");
        p.setNextAnimation(new Animation(13074)); // novite pickaxe: the Daemonheim tool belt's
        p.lock(3);
        World.removeObject(o);
        blockers.removeIf(b -> b.getX() == o.getX() && b.getY() == o.getY());
        p.sendMessage("You break the pedestal apart.");
    }
    private void chest(Player p, WorldObject o) {
        if (!pulled) { p.sendMessage("The chest is locked."); return; }
        if (chestOpened) return;
        chestOpened = true;
        replace(o, CHEST_OPEN[theme]);
        p.setNextAnimation(new Animation(536));
        p.lock(2);
        if (expired) { p.sendMessage("You open the chest, but it appears to be empty."); return; }
        message("The ticking sound from beneath the floor is suddenly silenced.");
        for (WorldObject b : blockers) { WorldObject live = World.getObjectWithType(b, 10); if (live != null && pedestal(live.getId())) World.removeObject(live); }
        blockers.clear();
        Random r = random();
        p.getInventory().addItemDrop(RUSTY_COINS, 1 + r.nextInt(10000));
        if (r.nextInt(2) == 0) p.getInventory().addItemDrop(Native950DgLoot.CHARMS[r.nextInt(Native950DgLoot.CHARMS.length)], 1 + r.nextInt(5));
        if (r.nextInt(3) == 0) p.getInventory().addItemDrop(Native950DgLoot.HERB, 1);
        p.getSkills().addXp(Skills.THIEVING, 25.5);
        p.sendMessage("You open the chest and find some treasure.");
    }

    @Override void tick() {
        clock++;
        if (!pulled || chestOpened && !expired) return;
        int elapsed = clock - pulledAt;
        if (elapsed % TICK_SPEED != 0) return;
        if (elapsed == TOTAL_TICKS) { expired = true; message("A toxin starts to fill the room..."); }
        if (elapsed >= TOTAL_TICKS) for (Player m : inRoom()) { hurt(m, 0.1); m.sendMessage("You take damage from the toxin in the room."); }
    }

    // ------------------------------------------------------------------ the original maze generator (template coordinates)
    static final class Barrier {
        boolean visited; final int layer; final Side outer, inner;
        Barrier(int layer) { this.layer = layer; outer = new Side(this); inner = new Side(this); outer.otherSide = inner; inner.otherSide = outer; }
    }
    static final class Side {
        final Barrier door; Connector leftCon, rightCon; Side otherSide, left, right;
        Side(Barrier door) { this.door = door; }
        int layer() { return door.outer == this ? door.layer : door.layer + 1; }
    }
    static final class Connector {
        final int x, y; boolean critical, blocked; final Side left, right;
        Connector(List<Connector> all, Side left, Side right, int x, int y) {
            this.left = left; this.right = right; this.x = x; this.y = y;
            left.right = right; left.rightCon = this; right.left = left; right.leftCon = this;
            all.add(this);
        }
    }
    /** The maze graph of the original engine: five rings of barriers joined by corridor spots. */
    static final class Maze {
        final List<Connector> connectors = new ArrayList<Connector>();
        final Barrier[][] layers;
        int[] availableDoors;
        final Random random;
        Maze(Random random) {
            this.random = random;
            int[] doorsPerLayer = {6, 3, 3, 2, 2};
            layers = new Barrier[doorsPerLayer.length][];
            for (int i = 0; i < layers.length; i++) { layers[i] = new Barrier[doorsPerLayer[i]]; for (int j = 0; j < layers[i].length; j++) layers[i][j] = new Barrier(i); }
            Side south = new Barrier(0).outer, east = new Barrier(-1).outer, north = layers[0][2].outer, west = new Barrier(-1).outer;
            List<Connector> c = connectors;
            new Connector(c, south, layers[1][0].outer, 9, 2);
            new Connector(c, east, layers[0][1].outer, 14, 9);
            new Connector(c, west, layers[0][4].outer, 1, 5);
            new Connector(c, layers[0][0].outer, east, 14, 5);
            new Connector(c, layers[0][0].inner, layers[1][1].outer, 13, 5);
            new Connector(c, layers[0][1].outer, layers[0][2].outer, 13, 14);
            new Connector(c, layers[0][1].inner, layers[0][2].inner, 12, 13);
            new Connector(c, layers[0][2].outer, layers[0][3].outer, 3, 14);
            new Connector(c, layers[0][2].inner, layers[0][3].inner, 4, 13);
            new Connector(c, layers[0][3].outer, west, 1, 10);
            new Connector(c, layers[0][3].inner, layers[1][2].outer, 2, 10);
            new Connector(c, layers[0][4].outer, layers[0][5].outer, 1, 2);
            new Connector(c, layers[0][4].inner, layers[0][5].inner, 3, 2);
            new Connector(c, layers[0][5].inner, south, 6, 2);
            new Connector(c, layers[1][0].outer, layers[0][0].inner, 12, 2);
            new Connector(c, layers[1][0].inner, layers[1][1].inner, 12, 4);
            new Connector(c, layers[1][1].outer, layers[0][1].inner, 13, 8);
            new Connector(c, layers[1][1].inner, layers[2][1].outer, 12, 11);
            new Connector(c, layers[1][2].outer, layers[0][4].inner, 2, 6);
            new Connector(c, layers[1][2].inner, layers[2][0].outer, 3, 4);
            new Connector(c, layers[2][0].outer, layers[1][0].inner, 7, 3);
            new Connector(c, layers[2][0].inner, layers[3][0].outer, 11, 6);
            new Connector(c, layers[2][1].outer, layers[2][2].outer, 8, 12);
            new Connector(c, layers[2][1].inner, layers[2][2].inner, 7, 11);
            new Connector(c, layers[2][2].outer, layers[1][2].inner, 3, 11);
            new Connector(c, layers[2][2].inner, layers[3][1].outer, 4, 9);
            new Connector(c, layers[3][0].outer, layers[2][1].inner, 11, 10);
            new Connector(c, layers[3][0].inner, layers[4][0].outer, 9, 10);
            new Connector(c, layers[3][1].outer, layers[2][0].inner, 4, 5);
            new Connector(c, layers[3][1].inner, layers[4][1].outer, 6, 5);
            new Connector(c, layers[4][0].outer, layers[3][1].inner, 6, 10);
            new Connector(c, layers[4][1].outer, layers[3][0].inner, 9, 5);
            availableDoors = doorsPerLayer.clone();
            south.door.visited = true;
            generatePath(south, 1, random.nextBoolean());
            if (!north.door.visited) connectExit(north);
            if (!east.door.visited) connectExit(east);
            if (!south.door.visited) connectExit(south);
            if (!west.door.visited) connectExit(west);
            for (Connector x : connectors) if (!x.critical) x.blocked = true;
            layers[4][0].visited = true;
            layers[4][1].visited = true;
            boolean progress = true;
            while (progress) {
                progress = false;
                for (Connector x : connectors) {
                    if (!x.blocked || x.left == null || x.right == null) continue;
                    if (x.left.door.visited ^ x.right.door.visited) {
                        x.blocked = false; x.left.door.visited = true; x.right.door.visited = true; progress = true;
                    }
                }
            }
        }
        boolean generatePath(Side current, int layer, boolean goRight) {
            int choicesDown = 0, choicesUp = 0;
            List<Side> options = new ArrayList<Side>();
            Side next = goRight ? current.right : current.left;
            while (next != null) {
                if (next.door.layer != -1) {
                    if (next.door.visited) break;
                    if (layer > next.door.layer) {
                        choicesDown++;
                        if (availableDoors[next.door.layer] - choicesDown > 0) options.add(next);
                    } else {
                        choicesUp++;
                        options.add(next);
                        if (layer == 4) break;
                        if (availableDoors[next.door.layer] - choicesUp == 0) break;
                    }
                }
                next = goRight ? next.right : next.left;
            }
            if (options.isEmpty()) return false;
            Collections.shuffle(options, random);
            for (Side option : options) {
                next = current;
                do {
                    if (goRight) { next.rightCon.critical = true; next = next.right; } else { next.leftCon.critical = true; next = next.left; }
                    next.door.visited = true;
                    if (next.door.layer != -1) availableDoors[next.door.layer]--;
                } while (next != option);
                if (layer == 4) return true;
                boolean rightFirst = random.nextBoolean();
                int nextLayer = layer + (layer > next.door.layer ? -1 : 1);
                if (generatePath(next.otherSide, nextLayer, rightFirst) || generatePath(next.otherSide, nextLayer, !rightFirst)) return true;
                next = current;
                do {
                    if (goRight) { next.rightCon.critical = false; next = next.right; } else { next.leftCon.critical = false; next = next.left; }
                    next.door.visited = false;
                    if (next.door.layer != -1) availableDoors[next.door.layer]++;
                } while (next != option);
            }
            return false;
        }
        void connectExit(Side curr) {
            while (true) {
                curr.door.visited = true;
                curr.rightCon.critical = true;
                curr = curr.right;
                if (curr.door.visited) break;
                else if (curr.layer() != 1 && curr.otherSide.layer() > curr.layer()) curr = curr.otherSide;
            }
        }
    }

    /** The original engine puts no monsters in the maze. */
    @Override boolean monsters() { return false; }
}
