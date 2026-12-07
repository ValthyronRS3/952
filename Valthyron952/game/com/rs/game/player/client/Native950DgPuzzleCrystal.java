package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * Crystal puzzle (RuneScape Wiki, <i>Dungeoneering/Puzzles#Crystal puzzle</i>): "This room contains four lodestones: one red,
 * one yellow, one green, and one blue. One or more may already be active. The inactive ones will require varying Magic
 * levels to power up. There is a large crystal in the room, four sets of crystals that light up and turn off in sequence
 * towards the large crystal, and four pressure pads ... If you step onto one of the 4 pressure pads, the corresponding light
 * will stop moving until you step off ... Once all 4 hit the crystal at the same time, the lock will open." Template column
 * 12: pads (2,8) (7,13) (12,8) (7,3) for blue/red/green/yellow, their crystal rows running to the large crystal at (7,8);
 * the lodestones stand at (10,1) (11,2) (12,3) (13,4). A light moves one crystal per tick (the original TileTask).
 */
final class Native950DgPuzzleCrystal extends Native950DgPuzzle {
    static final int[] PLATE_X = {2, 7, 12, 7}, PLATE_Y = {8, 13, 8, 3}, DX = {1, 0, -1, 0}, DY = {0, -1, 0, 1};
    static final int CENTER_X = 7, CENTER_Y = 8, LODESTONE_X = 10, LODESTONE_Y = 1;
    static final int[] LARGE_OFF = {49507, 49508, 49509, 54275, 34866}, LARGE_FLASH = {49510, 49511, 49512, 54276, 35070}, LARGE_ON = {49513, 49514, 49515, 54277, 35231};
    static final int[] TILE_OFF = {49465, 49466, 49467, 54261, 34317};
    static final int[][] TILE_ON = {{49468, 49469, 49470, 54262, 34319}, {49477, 49478, 49479, 54265, 34848}, {49486, 49487, 49488, 54268, 34856}, {49495, 49496, 49497, 54271, 34862}};
    static final int[][] LODESTONE_ON = {{49474, 49475, 49476, 54264, 34847}, {49483, 49484, 49485, 54267, 34855}, {49492, 49493, 49494, 54270, 34861}, {49501, 49502, 49503, 54273, 34864}};
    static final int[][] LODESTONE_OFF = {{49471, 49472, 49473, 54263, 34320}, {49480, 49481, 49482, 54266, 34852}, {49489, 49490, 49491, 54269, 34860}, {49498, 49499, 49500, 54272, 34863}};
    static final String[] COLOURS = {"blue", "red", "green", "yellow"};
    static int[] objectIds() { int[] out = new int[20]; int n = 0; for (int[] a : LODESTONE_OFF) for (int id : a) out[n++] = id; return out; }

    final boolean[] active = new boolean[4];
    final int[][] light = new int[4][2];
    int largeState = -1;

    Native950DgPuzzleCrystal(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order) { super(f, rs, type, order); }

    @Override void open() {
        int activeCount = 0;
        for (int c = 0; c < 4; c++) {
            if (random().nextDouble() > 0.66 && activeCount++ != 3) { reset(c); spawn(LODESTONE_ON[c][theme], 10, 0, LODESTONE_X + c, LODESTONE_Y + c); }
            else spawn(LODESTONE_OFF[c][theme], 10, 0, LODESTONE_X + c, LODESTONE_Y + c);
        }
    }
    @Override boolean claimsObject(WorldObject o, int option) {
        if (option != 1) return false;
        for (int c = 0; c < 4; c++) if (o.getId() == LODESTONE_OFF[c][theme]) return true;
        return false;
    }
    @Override void object(Player p, WorldObject o, int option) {
        for (int c = 0; c < 4; c++) {
            if (o.getId() != LODESTONE_OFF[c][theme] || active[c]) continue;
            String need = need(p, Skills.MAGIC, "power this lodestone");
            if (need != null) { p.sendMessage(need); return; }
            xp(p, Skills.MAGIC);
            p.setNextAnimation(new Animation(833)); p.lock(1);
            reset(c);
            replace(o, LODESTONE_ON[c][theme]);
            p.sendMessage("You reach out and find the lodestone's power source. You spark it into life.");
            return;
        }
    }
    private void reset(int c) {
        active[c] = true;
        light[c][0] = PLATE_X[c] + DX[c]; light[c][1] = PLATE_Y[c] + DY[c];
        spawn(TILE_ON[c][theme], 22, 1, light[c][0], light[c][1]);
    }
    /** A party member stands on this colour's pressure pad. */
    boolean held(int c) { for (com.rs.game.player.Player m : inRoom()) if (at(m, PLATE_X[c], PLATE_Y[c])) return true; return false; }
    @Override void tick() {
        if (solved) return;
        for (int c = 0; c < 4; c++) {
            if (!active[c] || held(c)) continue;
            spawn(TILE_OFF[theme], 22, 1, light[c][0], light[c][1]);
            if (light[c][0] == CENTER_X && light[c][1] == CENTER_Y) reset(c);
            else { light[c][0] += DX[c]; light[c][1] += DY[c]; spawn(TILE_ON[c][theme], 22, 1, light[c][0], light[c][1]); }
        }
        boolean all = true, any = false;
        for (int c = 0; c < 4; c++) { boolean in = active[c] && light[c][0] == CENTER_X && light[c][1] == CENTER_Y; all &= in; any |= in; }
        int state = all ? 2 : any ? 1 : 0;
        if (state != largeState) { largeState = state; spawn(state == 2 ? LARGE_ON[theme] : state == 1 ? LARGE_FLASH[theme] : LARGE_OFF[theme], 10, 1, CENTER_X, CENTER_Y); }
        if (all) solve();
    }
    @Override String completeMessage() { return "You hear a click. All the doors in the room are now unlocked."; }
    /** Ticks until this colour's light next reaches the crystal (0: it is there). */
    int phase(int c) { return active[c] ? Math.abs(CENTER_X - light[c][0]) + Math.abs(CENTER_Y - light[c][1]) : -1; }
}
