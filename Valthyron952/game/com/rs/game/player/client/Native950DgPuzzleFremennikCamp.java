package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.WorldObject;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;

/**
 * Fremennik camp (RuneScape Wiki, <i>Dungeoneering/Puzzles#Fremennik camp</i>): "There will be a Fremennik scout setting up a
 * new camp for adventurers. Players will receive Fletching experience for stringing the bows, Smithing XP for making
 * battleaxes, and Cooking XP for cooking the fish. A free furnace and permanent fire (tier 1) are also provided in the
 * room." Template column 26 on every theme: crate of raw fish (14,8) "Cook-fish", crate of bars (5,10) "Smith-battleaxes",
 * crate of logs (10,5) "Fletch-bows"; the scout (11001) at (8,5) hands out a hammer and a knife ("Need some tools?") and
 * unlocks the doors when the three crates are done. No room monsters.
 */
final class Native950DgPuzzleFremennikCamp extends Native950DgPuzzle {
    static final int SCOUT = 11001, HAMMER = 17883, KNIFE = 17754, SURFACE_HAMMER = 2347, SURFACE_KNIFE = 946;
    static final int[] RAW_FISH = {49522, 49523, 49524, 49524, 49524}, COOKED_FISH = {49525, 49526, 49527, 49527, 49527};
    static final int[] BARS = {49528, 49529, 49530, 49530, 49530}, AXES = {49531, 49532, 49533, 49533, 49533};
    static final int[] LOGS = {49534, 49535, 49536, 49536, 49536}, BOWS = {49537, 49538, 49539, 49539, 49539};
    static { Native950DgPuzzles.ITEMS.add(HAMMER); Native950DgPuzzles.ITEMS.add(KNIFE); }
    static int[] objectIds() { return new int[]{49522, 49523, 49524, 49528, 49529, 49530, 49534, 49535, 49536}; }

    int stage;
    NPC scout;

    Native950DgPuzzleFremennikCamp(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order) { super(f, rs, type, order); }

    @Override boolean monsters() { return false; }
    @Override void open() { scout = spawnNpc(SCOUT, 8, 5); }
    @Override boolean claimsObject(WorldObject o, int option) {
        int id = o.getId();
        return option == 1 && (id == RAW_FISH[theme] || id == BARS[theme] || id == LOGS[theme]);
    }
    @Override void object(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == RAW_FISH[theme]) {
            String need = need(p, Skills.COOKING, "cook these fish");
            if (need != null) { p.sendMessage(need); return; }
            xp(p, Skills.COOKING);
            replace(o, COOKED_FISH[theme]);
            p.setNextAnimation(new Animation(897));
        } else if (id == BARS[theme]) {
            String need = need(p, Skills.SMITHING, "smith these battle axes");
            if (need != null) { p.sendMessage(need); return; }
            if (!hasTool(p, HAMMER, SURFACE_HAMMER)) { p.sendMessage("You need a hammer to smith battle axes."); return; }
            xp(p, Skills.SMITHING);
            replace(o, AXES[theme]);
            p.setNextAnimation(new Animation(898)); p.setNextGraphics(new Graphics(2123));
        } else if (id == LOGS[theme]) {
            String need = need(p, Skills.FLETCHING, "fletch these bows");
            if (need != null) { p.sendMessage(need); return; }
            if (!hasTool(p, KNIFE, SURFACE_KNIFE)) { p.sendMessage("You need a knife to fletch bows."); return; }
            xp(p, Skills.FLETCHING);
            replace(o, BOWS[theme]);
            p.setNextAnimation(new Animation(1248));
        } else return;
        if (++stage == 3) { solve(); talk(p); }
    }
    @Override String completeMessage() { return null; }
    @Override void npc(Player p, NPC n, int option) { talk(p); }
    private void talk(final Player p) {
        final boolean done = solved;
        p.getDialogueManager().startDialogue(new Dialogue() {
            @Override public void start() {
                sendNPCDialogue(SCOUT, NORMAL, done ? "Wonderful! That was the last of them. As promised, I'll unlock the door for you." : "Need some tools?");
            }
            @Override public void run(int face, int button) {
                end();
                if (done) return;
                if (!hasTool(p, HAMMER, -1) && p.getInventory().hasFreeSlots()) p.getInventory().addItem(HAMMER, 1);
                if (!hasTool(p, KNIFE, -1) && p.getInventory().hasFreeSlots()) p.getInventory().addItem(KNIFE, 1);
            }
            @Override public void finish() { }
        });
    }
}
