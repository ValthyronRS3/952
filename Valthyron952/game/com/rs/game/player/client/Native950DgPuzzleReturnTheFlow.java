package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * Return the flow (RuneScape Wiki, <i>Dungeoneering/Puzzles#Return the flow</i>): "This room contains four pillars, a central
 * fountain, and some debris blocking the liquid's path ... Fix the broken pillars (requires Construction) and mine away the
 * debris (requires Mining). Once all the debris is gone and all pillars are fixed, the fountain will fill and unlock the
 * door ... It is possible to tell which corner of the room has debris/broken pillars by seeing which of the paths are not
 * flowing red." Template column 66: pillars (5,5) (5,10) (10,10) (10,5), the fountain (2x2 pedestal) at (7,7). Each pillar's
 * channel to the fountain is generated with the original engine's FlowBuilder (a random route through a 2 x 3 grid, turned
 * for each quadrant, clockwise or mirrored); a pillar may be broken and the channel's first piece may be rubble.
 */
final class Native950DgPuzzleReturnTheFlow extends Native950DgPuzzle {
    static final int[] PEDESTAL = {54110, 54111, 54112, 54113, 37202}, PEDESTAL_FLOW = {54114, 54115, 54116, 54117, 37203};
    static final int[] PILLAR = {54118, 54119, 54120, 54121, 37204}, PILLAR_BROKEN = {54122, 54123, 54124, 54125, 37207}, PILLAR_REPAIRED = {54126, 54127, 54128, 54129, 37219};
    static final int[] RUBBLE = {54130, 54131, 54132, 54133, 37220}, RUBBLE_CLEARED = {54134, 54135, 54136, 54137, 37229};
    static final int[] RUBBLE_FLOW = {54138, 54139, 54140, 54141, 37232}, RUBBLE_CLEARED_FLOW = {54142, 54143, 54144, 54145, 37249};
    static final int[] STRAIGHT = {54146, 54147, 54148, 54149, 37250}, STRAIGHT_FLOW = {54150, 54151, 54152, 54153, 37251};
    static final int[] CORNER = {54154, 54155, 54156, 54157, 37252}, CORNER_FLOW = {54158, 54159, 54160, 54161, 37253};
    static final int[][] PILLARS = {{5, 5}, {5, 10}, {10, 10}, {10, 5}};
    static int[] objectIds() { int[] out = new int[15]; int n = 0; for (int[] a : new int[][]{PILLAR_BROKEN, RUBBLE, RUBBLE_FLOW}) for (int id : a) out[n++] = id; return out; }

    final Flow[] flows = new Flow[4];
    int tasks;
    private int endY;

    Native950DgPuzzleReturnTheFlow(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order) { super(f, rs, type, order); }

    private boolean coin() { return random().nextBoolean(); }

    @Override void open() {
        endY = 1 + random().nextInt(2);
        for (int x = 5; x <= 10; x++) for (int y = 5; y <= 10; y++) {
            WorldObject o = objectAt(x, y, 10);
            if (o != null && o.getId() == RUBBLE[theme]) World.removeObject(o);
        }
        boolean ccw = coin();
        int ptr = ccw ? 1 : 0;
        for (int i = 0; i < 4; i++) {
            int px = PILLARS[ptr][0], py = PILLARS[ptr][1];
            boolean broken = coin();
            if (broken) tasks++;
            // the pillar faces its channel: the original engine's rotation (roomRotation + 1 + i, or + 3 + i mirrored)
            spawn(broken ? PILLAR_BROKEN[theme] : PILLAR[theme], 10, (ccw ? 1 + i : 3 + i) & 3, px, py);
            Flow flow = new Flow(px, py);
            flow.generate();
            if (ccw) flow.mirror();
            flows[i] = flow;
            Piece node = flow.start;
            boolean dry = broken;
            while (node.next != null) {
                if (i == 1) { int tmp = node.x; node.x = 1 + node.y; node.y = 4 - tmp; }
                else if (i == 2) { node.y = 3 - node.y; node.x = 5 - node.x; }
                else if (i == 3) { int tmp = node.x; node.x = 4 - node.y; node.y = tmp - 1; }
                node.rotation += i;
                piece(node, !dry && !node.blocked);
                if (node.blocked) { spawn(dry ? RUBBLE[theme] : RUBBLE_FLOW[theme], 10, node.rotation & 3, 5 + node.x, 6 + node.y); dry = true; }
                node = node.next;
            }
            ptr = (ptr + 1) & 3;
        }
        if (tasks == 0) finish(); // "very small chance to have it not generate anything at the start"
    }
    private void piece(Piece node, boolean flowing) {
        int id = node.corner ? (flowing ? CORNER_FLOW[theme] : CORNER[theme]) : (flowing ? STRAIGHT_FLOW[theme] : STRAIGHT[theme]);
        spawn(id, 22, node.rotation & 3, 5 + node.x, 6 + node.y);
    }
    private void finish() { spawn(PEDESTAL_FLOW[theme], 10, 0, 7, 7); solve(); }

    @Override boolean claimsObject(WorldObject o, int option) {
        int id = o.getId();
        return option == 1 && (id == RUBBLE[theme] || id == RUBBLE_FLOW[theme] || id == PILLAR_BROKEN[theme]);
    }
    @Override void object(Player p, WorldObject o, int option) {
        final int[] at = template(o);
        if (at == null || solved) return;
        final int id = o.getId();
        if (id == RUBBLE[theme] || id == RUBBLE_FLOW[theme]) {
            String need = need(p, Skills.MINING, "mine this rock");
            if (need != null) { p.sendMessage(need); return; }
            p.setNextAnimation(new Animation(13074)); // novite pickaxe: the Daemonheim tool belt's
            p.lock(4);
            final Player who = p; final WorldObject rock = o;
            com.rs.game.tasks.WorldTasksManager.schedule(new com.rs.game.tasks.WorldTask() {
                @Override public void run() {
                    stop();
                    if (f.ended || solved) return;
                    Piece node = find(at[0], at[1]);
                    if (node == null || !node.blocked) return; // two players on the same tick
                    xp(who, Skills.MINING);
                    who.setNextAnimation(new Animation(-1));
                    replace(rock, id == RUBBLE[theme] ? RUBBLE_CLEARED[theme] : RUBBLE_CLEARED_FLOW[theme]);
                    node.blocked = false;
                    advance();
                    if (id == RUBBLE_FLOW[theme]) flow(node);
                }
            }, 3);
        } else if (id == PILLAR_BROKEN[theme]) {
            for (Flow flow : flows) {
                if (flow.pillarX != at[0] || flow.pillarY != at[1]) continue;
                String need = need(p, Skills.CONSTRUCTION, "repair this pillar");
                if (need != null) { p.sendMessage(need); return; }
                xp(p, Skills.CONSTRUCTION);
                p.setNextAnimation(new Animation(14566)); p.lock(2);
                replace(o, PILLAR_REPAIRED[theme]);
                advance();
                flow(flow.start);
                return;
            }
        }
    }
    private void advance() { if (--tasks == 0) finish(); }
    /** The liquid runs from this piece towards the fountain until debris stops it. */
    private void flow(Piece node) {
        while (node.next != null) {
            if (node.corner) piece(node, true);
            else if (!node.blocked) piece(node, true);
            else { spawn(RUBBLE_FLOW[theme], 10, node.rotation & 3, 5 + node.x, 6 + node.y); return; }
            node = node.next;
        }
    }
    private Piece find(int x, int y) {
        for (Flow flow : flows) for (Piece node = flow.start; node.next != null; node = node.next) if (5 + node.x == x && 6 + node.y == y) return node;
        return null;
    }
    /** Remaining debris and broken pillars (acceptance). */
    int remaining() { return tasks; }

    // ------------------------------------------------------------------ the original FlowBuilder
    final class Flow {
        static final int NORTH = 0, EAST = 1, SOUTH = 2, WEST = 3, SIZE_X = 1, SIZE_Y = 2;
        final int pillarX, pillarY;
        Piece start, curr;
        final boolean[][] used = new boolean[2][3];
        boolean hasRock;
        Flow(int x, int y) { pillarX = x; pillarY = y; }
        void generate() {
            start = curr = new Piece(this, 0, 0, false, 0, 0, false);
            while (curr.x != SIZE_X || curr.y != endY) {
                if (coin()) {
                    if (curr.x == SIZE_X && !used[curr.x - 1][curr.y]) { move(WEST); continue; }
                    else if (curr.x == 0 && !used[SIZE_X][curr.y]) { move(EAST); continue; }
                }
                if (curr.y == SIZE_Y) { if (!used[curr.x][curr.y - 1]) move(SOUTH); else move(EAST); }
                else move(NORTH);
            }
            move(EAST);
        }
        void move(int dir) {
            used[curr.x][curr.y] = true;
            if (curr.fromDir == NORTH && dir == NORTH) new Piece(this, curr.x, curr.y + 1, false, 1, dir, coin());
            else if (curr.fromDir == EAST && dir == EAST) new Piece(this, curr.x + 1, curr.y, false, 2, dir, coin());
            else if (curr.fromDir == NORTH && dir == EAST) new Piece(this, curr.x + 1, curr.y, true, 3, dir, false);
            else if (curr.fromDir == SOUTH && dir == EAST) new Piece(this, curr.x + 1, curr.y, true, 2, dir, false);
            else if (curr.fromDir == NORTH && dir == WEST) new Piece(this, curr.x - 1, curr.y, true, 0, dir, false);
            else if (curr.fromDir == EAST && dir == SOUTH) new Piece(this, curr.x, curr.y - 1, true, 0, dir, false);
            else if (curr.fromDir == EAST && dir == NORTH) new Piece(this, curr.x, curr.y + 1, true, 1, dir, false);
            else if (curr.fromDir == WEST && dir == NORTH) new Piece(this, curr.x, curr.y + 1, true, 2, dir, false);
            else throw new IllegalStateException("Return the flow: impossible channel turn");
        }
        void mirror() {
            for (Piece node = start; node.next != null; node = node.next) {
                node.y = SIZE_Y - node.y + 1;
                if (node.corner) node.rotation = 1 - node.rotation;
                else if (node.rotation == 1) node.rotation += 2;
            }
        }
    }
    final class Piece {
        Piece next;
        int rotation, fromDir, x, y;
        boolean blocked, corner;
        Piece(Flow flow, int x, int y, boolean corner, int rotation, int dir, boolean blocked) {
            this.x = x; this.y = y; this.fromDir = dir;
            if (flow.curr != null) {
                flow.curr.corner = corner;
                if (!flow.hasRock) { flow.hasRock = true; flow.curr.blocked = blocked; if (blocked) tasks++; }
                flow.curr.next = this;
                flow.curr.rotation = rotation;
            }
            flow.curr = this;
        }
    }
}
