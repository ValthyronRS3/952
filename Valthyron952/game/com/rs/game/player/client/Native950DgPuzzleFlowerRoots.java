package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.List;

/**
 * Flower roots (RuneScape Wiki, <i>Dungeoneering/Puzzles#Flower roots</i>): "The room contains a big flower which requires
 * Woodcutting to uproot. The vine roots growing from the big flower have smaller flowers ... All the flowers in the room,
 * including the big central flower, change colour periodically ... You will need to cut down the small flowers blocking
 * your way to the central flower. To do so, you will need to click a flower when its colour matches that of the big central
 * flower. In case of mismatch, the game will stop you from cutting the flower down. After reaching the biggest flower,
 * uproot it to unlock the door. All the unchopped flowers will be removed ... The colours rotate through: red, yellow, blue,
 * and purple (in that order). The biggest flower rotates through the colours twice as fast as the roots." Template column 50:
 * the big plant (2x2, "Uproot", 35507..) and four small-plant families ("Chop"), each colour a static and a changing object
 * (the original PLANTS table). Colour changes run every 6 ticks (the big plant) and 12 ticks (the roots), with the
 * changing object shown for 4 ticks. Uprooting and chopping use Woodcutting (the wiki's only skill for the room).
 */
final class Native950DgPuzzleFlowerRoots extends Native950DgPuzzle {
    /** [family: 0 big, 1-4 small][colour: blue, purple, red, yellow][0 static, 1 changing]. */
    static final int[][][] PLANTS = {
            {{35507, 35520}, {35523, 35525}, {35562, 35568}, {35569, 35576}},
            {{35577, 35588}, {35602, 35604}, {35606, 35609}, {35611, 35613}},
            {{35616, 35625}, {35655, 35685}, {35689, 35708}, {35709, 35712}},
            {{35715, 35718}, {35719, 35720}, {35734, 35739}, {35778, 35780}},
            {{35799, 35800}, {35804, 35808}, {35809, 35812}, {35830, 35835}}};
    static final int[] LEAVES = {35838, 35839, 35842, 35847, 35849};
    static final String[] COLOURS = {"blue", "purple", "red", "yellow"};
    static int[] objectIds() {
        int[] out = new int[40]; int n = 0;
        for (int[][] fam : PLANTS) for (int[] c : fam) { out[n++] = c[0]; out[n++] = c[1]; }
        return out;
    }

    static final class Plant { final int family, x, y; int colour; boolean locked; WorldObject object; Plant(int family, int x, int y, int colour) { this.family = family; this.x = x; this.y = y; this.colour = colour; } }
    final List<Plant> plants = new ArrayList<Plant>();
    final List<WorldObject> leaves = new ArrayList<WorldObject>();
    Plant big;
    int clock;
    boolean odd;

    Native950DgPuzzleFlowerRoots(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order) { super(f, rs, type, order); }

    @Override void open() {
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) {
            com.rs.game.WorldTile t = f.tile(rs.room, x, y);
            WorldObject o = World.getObjectWithType(t, 10);
            if (o == null || o.getX() != t.getX() || o.getY() != t.getY()) continue; // a large object is met on every tile it covers: count its anchor once
            for (int l : LEAVES) if (o.getId() == l) leaves.add(o);
            for (int fam = 0; fam < PLANTS.length; fam++) for (int c = 0; c < 4; c++) if (o.getId() == PLANTS[fam][c][0]) {
                Plant p = new Plant(fam, o.getX(), o.getY(), c);
                p.object = o;
                plants.add(p);
                if (fam == 0) big = p;
            }
        }
        if (big == null) throw new IllegalStateException("Flower roots: the big plant is missing");
    }
    Plant plantAt(WorldObject o) { for (Plant p : plants) if (p.x == o.getX() && p.y == o.getY()) return p; return null; }
    @Override boolean claimsObject(WorldObject o, int option) {
        if (option != 1) return false;
        for (int[][] fam : PLANTS) for (int[] c : fam) if (o.getId() == c[0] || o.getId() == c[1]) return plantAt(o) != null;
        return false;
    }
    @Override void object(Player p, WorldObject o, int option) {
        Plant plant = plantAt(o);
        if (plant == null || solved) return;
        if (plant == big) {
            String need = need(p, Skills.WOODCUTTING, "uproot this plant"); // "a big flower which requires Woodcutting to uproot"
            if (need != null) { p.sendMessage(need); return; }
            xp(p, Skills.WOODCUTTING);
            p.lock(2); p.setNextAnimation(new Animation(3685));
            solve();
            clear();
            return;
        }
        if (plant.locked) return;
        if (plant.colour != big.colour) { p.sendMessage("The " + COLOURS[plant.colour] + " plant will not yield while the big plant is " + COLOURS[big.colour] + "."); return; }
        String need = need(p, Skills.WOODCUTTING, "chop down this plant");
        if (need != null) { p.sendMessage(need); return; }
        plant.locked = true;
        p.setNextAnimation(new Animation(13118)); // novite hatchet: the Daemonheim tool belt's
        p.lock(4);
        final Plant chopped = plant; final Player who = p;
        com.rs.game.tasks.WorldTasksManager.schedule(new com.rs.game.tasks.WorldTask() {
            @Override public void run() {
                stop();
                if (f.ended || !plants.contains(chopped)) return;
                xp(who, Skills.WOODCUTTING);
                who.setNextAnimation(new Animation(-1));
                remove(chopped);
            }
        }, 3);
    }
    private void remove(Plant p) {
        plants.remove(p);
        WorldObject live = World.getObjectWithType(new com.rs.game.WorldTile(p.x, p.y, 0), 10);
        if (live != null) World.removeObject(live);
    }
    /** "All the unchopped flowers will be removed and the vines will be lowered". */
    private void clear() {
        for (Plant p : new ArrayList<Plant>(plants)) if (p != big) remove(p);
        for (WorldObject l : leaves) { WorldObject live = World.getObjectWithType(l, 10); if (live != null && live.getId() == l.getId()) World.removeObject(live); }
        leaves.clear();
    }
    @Override void tick() {
        if (solved) return;
        int phase = clock++ % 6;
        if (phase == 0) {
            // colour change: the big plant every time, the roots every other time (twice as slow)
            for (Plant p : plants) if (!p.locked && (p == big || odd)) { p.colour = (p.colour + 1) & 3; show(p, 1); }
            odd = !odd;
        } else if (phase == 4) for (Plant p : plants) if (!p.locked) show(p, 0);
    }
    private void show(Plant p, int state) {
        WorldObject live = World.getObjectWithType(new com.rs.game.WorldTile(p.x, p.y, 0), 10);
        if (live == null) return;
        int id = PLANTS[p.family][p.colour][state];
        if (live.getId() != id) World.spawnObject(new WorldObject(id, live.getType(), live.getRotation(), live));
    }
}
