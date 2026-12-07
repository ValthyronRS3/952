package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import java.util.ArrayList;
import java.util.List;

/**
 * Three statue weapon (RuneScape Wiki, <i>Dungeoneering/Puzzles#Three statue weapon</i>): "This room has 3 statues that
 * represent the combat triangle in it. Two of the statues are armed with a weapon and one of the statues is unarmed. A
 * crumbling wall will appear on one of the edges ... It requires Mining and Crafting ... Mine crumbling wall - receive stone
 * block. Carve stone block - look at the armed statues and carve the weapon that none is using ... a stone sword, stone
 * staff, or stone bow. Arm statue - give the weapon to the statue. If you fail the Crafting check, a 'hilarious accident with
 * the hammer and chisel' will occur and you will sustain some damage." Template column 16: the crumbling wall (7,15) and
 * three statue plinths (2x2 "Statue.", 49653/49654/49655/53993/39902 by theme) at (4,4) (7,10) (10,4) that the original
 * engine replaces with the melee, ranged and magic statues (11036.. unarmed "Arm" / 11045.. armed), one of them unarmed.
 * Mining the wall and carving need the room's Mining and Crafting levels; carving fails one time in four (the original
 * rate) and costs the block. The chisel on the floor was removed from the room (patch notes 11 May 2020): the Daemonheim
 * tool belt carries one.
 */
final class Native950DgPuzzleThreeStatues extends Native950DgPuzzle {
    static final int BLOCK = 17415, SWORD = 17416, BOW = 17418, STAFF = 17420;
    static final int[] WALL = {49647, 49648, 49649, 53991, 39900}, PLINTH = {49653, 49654, 49655, 53993, 39902};
    /** [melee, ranged, magic][theme] (the original tables). */
    static final int[][] EMPTY = {{11036, 11037, 11038, 11037, 11037}, {11039, 11040, 11041, 11040, 11040}, {11042, 11043, 11044, 11043, 11043}};
    static final int[][] ARMED = {{11051, 11052, 11053, 11052, 11052}, {11045, 11046, 11047, 11046, 11046}, {11048, 11049, 11050, 11049, 11049}};
    static final int[] WEAPON = {SWORD, BOW, STAFF};
    static final String[] STYLE = {"melee", "ranged", "magic"}, WEAPON_NAME = {"sword", "bow", "staff"};
    static { for (int id : new int[]{BLOCK, SWORD, BOW, STAFF}) Native950DgPuzzles.ITEMS.add(id); }
    static int[] npcIds() { int[] out = new int[30]; int n = 0; for (int[][] a : new int[][][]{EMPTY, ARMED}) for (int[] g : a) for (int id : g) out[n++] = id; return out; }

    final NPC[] statues = new NPC[3];
    int unarmed = -1;

    Native950DgPuzzleThreeStatues(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order) { super(f, rs, type, order); }

    @Override void open() {
        unarmed = random().nextInt(3);
        List<WorldObject> plinths = new ArrayList<WorldObject>();
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) {
            WorldTile t = f.tile(rs.room, x, y);
            WorldObject o = World.getObjectWithType(t, 10);
            if (o != null && any(PLINTH, o.getId()) && o.getX() == t.getX() && o.getY() == t.getY()) plinths.add(o);
        }
        for (int i = 0; i < plinths.size() && i < 3; i++) {
            WorldObject o = plinths.get(i);
            World.removeObject(o);
            NPC n = NPC.createNative950(i == unarmed ? EMPTY[i][theme] : ARMED[i][theme], new WorldTile(o.getX(), o.getY(), 0), 2);
            World.addNative950Npc(n); World.updateEntityRegion(n); n.enableNative950Movement();
            Native950World.getInstance().nativeNpcs().add(n);
            npcs.add(n); NPCS.put(n, this);
            statues[i] = n;
        }
        if (plinths.size() < 3) solve();
    }
    /** Some templates borrow another theme's plinth or wall (the warped SEN room has the ancient plinths). */
    static boolean any(int[] ids, int id) { for (int x : ids) if (x == id) return true; return false; }
    @Override boolean claimsObject(WorldObject o, int option) { return option == 1 && any(WALL, o.getId()); }
    @Override void object(Player p, WorldObject o, int option) {
        String need = need(p, Skills.MINING, "mine the crumbling wall");
        if (need != null) { p.sendMessage(need); return; }
        if (!p.getInventory().hasFreeSlots()) { p.sendMessage("You need a free backpack slot for the stone block."); return; }
        p.sendMessage("You swing your pickaxe at the crumbling wall.");
        p.setNextAnimation(new Animation(13074)); p.lock(3); // novite pickaxe: the Daemonheim tool belt's
        xp(p, Skills.MINING);
        p.getInventory().addItem(BLOCK, 1);
        p.sendMessage("You mine a stone block from the crumbling wall.");
    }
    @Override boolean claimsItem(Player p, int itemId, String option) { return itemId == BLOCK && option != null && option.startsWith("Carve"); }
    @Override void item(final Player p, final int slot, int itemId, String option) {
        if ("Carve sword".equalsIgnoreCase(option)) carve(p, 0);
        else if ("Carve bow".equalsIgnoreCase(option)) carve(p, 1);
        else if ("Carve staff".equalsIgnoreCase(option)) carve(p, 2);
        else p.getDialogueManager().startDialogue(new Dialogue() {
            @Override public void start() { sendOptionsDialogue("What'd you like to carve?", "Stone sword.", "Stone bow.", "Stone staff."); }
            @Override public void run(int face, int button) {
                end();
                int row = button == OPTION_1 ? 0 : button == OPTION_2 ? 1 : button == OPTION_3 ? 2 : -1;
                if (row >= 0) carve(p, row);
            }
            @Override public void finish() { }
        });
    }
    void carve(Player p, int weapon) {
        if (!p.getInventory().containsItem(BLOCK, 1)) return;
        String need = need(p, Skills.CRAFTING, "carve the stone block");
        if (need != null) { p.sendMessage(need); return; }
        p.sendMessage("You attempt to carve the stone block...");
        p.setNextAnimation(new Animation(13740)); p.lock(2);
        p.getInventory().deleteItem(BLOCK, 1);
        if (random().nextInt(4) == 0) { p.sendMessage("You have a hilarious crafting accident that you'll one day tell your grandchildren about."); Native950DgSkillerEffects.hurt(p, 0.2); return; }
        xp(p, Skills.CRAFTING);
        p.getInventory().addItem(WEAPON[weapon], 1);
        p.sendMessage("You successfully carve the stone block into a weapon.");
    }
    int indexOf(NPC n) { for (int i = 0; i < 3; i++) if (statues[i] == n) return i; return -1; }
    @Override boolean claimsNpc(NPC n, int option) { return option == 1 && indexOf(n) == unarmed && super.claimsNpc(n, option); }
    @Override void npc(Player p, NPC n, int option) {
        if (solved) return;
        int weapon = WEAPON[unarmed];
        if (!p.getInventory().containsItem(weapon, 1)) { p.sendMessage("You do not have the correct weapon to arm the statue with."); return; }
        p.getInventory().deleteItem(weapon, 1);
        p.setNextAnimation(new Animation(9719));
        p.sendMessage("You put the weapon into the statue's hands.");
        statues[unarmed] = replaceNpc(n, ARMED[unarmed][theme]);
        solve();
    }
}
