package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;

/**
 * Unhappy ghost (RuneScape Wiki, <i>Dungeoneering/Puzzles#Unhappy ghost</i>): "the Ghost's tomb has been ransacked and needs
 * some repairing ... An antique ring is on the ground and needs to be returned to the jewellery box. A broken pot (along the
 * sides of the room) and a damaged pillar require repairing, requiring the same Construction level to repair each. Unlock
 * the coffin (requires Thieving) and bless the remains of the coffin (requires Prayer)." Template column 60 on every
 * theme: damaged pillar (12,14), broken pot (1,12), coffin (7,7), jewellery box (5,1); the antique ring (19879) lies at
 * (5,9) and the ghost (11246) stands at (6,9). Five tasks solve the room.
 */
final class Native950DgPuzzleUnhappyGhost extends Native950DgPuzzle {
    static final int GHOST = 11246, RING = 19879;
    static final int[] COFFIN = {54582, 54571, 40181, 54593, 55465}, COFFIN_OPEN = {54583, 54572, 55451, 54594, 55466},
            COFFIN_BLESSED = {40172, 40175, 55452, 55463, 55467}, BOX = {54587, 54576, 55453, 54598, 55468}, BOX_FULL = {40173, 40180, 55454, 55464, 55469},
            POT = {54588, 54577, 55455, 54599, 55470}, POT_FIXED = {54589, 54578, 55456, 54600, 55471},
            PILLAR = {54591, 54580, 55457, 54602, 55472}, PILLAR_FIXED = {54592, 54581, 55458, 54603, 55473};
    static { Native950DgPuzzles.ITEMS.add(RING); }
    static int[] objectIds() {
        int[] out = new int[25]; int n = 0;
        for (int[] a : new int[][]{COFFIN, COFFIN_OPEN, BOX, POT, PILLAR}) for (int id : a) out[n++] = id;
        return out;
    }

    int stage;
    NPC ghost;
    FloorItem ring;

    Native950DgPuzzleUnhappyGhost(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order) { super(f, rs, type, order); }

    @Override void open() {
        ring = World.addGroundItem(new Item(RING), tile(5, 9), null, false, -1, 2, -1, false);
        if (ring != null) ring.markNative950();
        ghost = spawnNpc(GHOST, 6, 9);
    }
    @Override boolean claimsObject(WorldObject o, int option) {
        int id = o.getId();
        return option == 1 && (id == COFFIN[theme] || id == COFFIN_OPEN[theme] || id == BOX[theme] || id == POT[theme] || id == PILLAR[theme]);
    }
    @Override boolean claimsItemOnObject(WorldObject o, int itemId) { return itemId == RING && o.getId() == BOX[theme]; }
    @Override void itemOnObject(Player p, WorldObject o, int slot, int itemId) { object(p, o, 1); }
    @Override void object(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == PILLAR[theme] || id == POT[theme]) {
            String need = need(p, Skills.CONSTRUCTION, id == PILLAR[theme] ? "repair this pillar" : "repair this pot");
            if (need != null) { p.sendMessage(need); return; }
            xp(p, Skills.CONSTRUCTION);
            p.lock(4); p.setNextAnimation(new Animation(14566));
            replace(o, id == PILLAR[theme] ? PILLAR_FIXED[theme] : POT_FIXED[theme]);
            advance();
        } else if (id == BOX[theme]) {
            if (!p.getInventory().containsItem(RING, 1)) { p.sendMessage("You don't have any jewellery to put in here."); return; }
            p.lock(3); p.setNextAnimation(new Animation(833));
            p.getInventory().deleteItem(RING, 1);
            replace(o, BOX_FULL[theme]);
            advance();
        } else if (id == COFFIN[theme]) {
            String need = need(p, Skills.THIEVING, "unlock this coffin");
            if (need != null) { p.sendMessage(need); return; }
            xp(p, Skills.THIEVING);
            p.lock(3); p.setNextAnimation(new Animation(833));
            replace(o, COFFIN_OPEN[theme]);
            advance();
        } else if (id == COFFIN_OPEN[theme]) {
            String need = need(p, Skills.PRAYER, "bless these remains");
            if (need != null) { p.sendMessage(need); return; }
            xp(p, Skills.PRAYER);
            p.lock(3); p.setNextAnimation(new Animation(833));
            replace(o, COFFIN_BLESSED[theme]);
            advance();
        }
    }
    private void advance() { if (++stage == 5) solve(); }
    @Override void npc(Player p, NPC n, int option) {
        final boolean happy = solved;
        p.getDialogueManager().startDialogue(new Dialogue() {
            @Override public void start() { sendNPCDialogue(GHOST, happy ? NORMAL : SAD, "Woooo wooooo woooooooo wooo"); }
            @Override public void run(int face, int button) { end(); }
            @Override public void finish() { }
        });
    }
    @Override void tick() { if (!solved && ghost != null && random().nextInt(5) == 0) ghost.setNextAnimation(new Animation(860)); }
    @Override void end() {
        super.end();
        if (ring != null) { World.getRegion(ring.getTile().getRegionId()).getGroundItemsSafe().removeIf(x -> x == ring); ring = null; }
    }
}
