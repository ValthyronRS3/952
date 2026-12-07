package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;

import static com.rs.game.player.client.Native950QPlagueCity.*;

/**
 * Read-only probe (fix round 1). Earlier segments found the tiles the acceptance's real walks use (ladder 34394 from
 * 2528,3333; Civic Office door 2548 from 2526,3309, staircase 34498 from 2527,3316, Bravek's door from 2532,3315,1; spooky
 * stairs 2522 from 2535,3269 -> 2536,9671 and 2523 from 2536,9671 -> 2536,3271; manhole landing -> 2517,9756 beside Edmond)
 * and that 34499 (2528,3316,1) Climb-down lands on the suit-of-armour tile 2530,3316,0. The segment left here shows the
 * spooky stairs answer the tick AFTER the router's walk arrives (with or without a relog first).
 */
public final class PlagueCityWalkProbe {
    interface Seg { void run() throws Exception; }
    static void seg(Native950QuestAcceptanceKit k, String name, Seg r) {
        try { r.run(); System.out.println("SEG-OK " + name + " | at " + k.p()); }
        catch (Throwable t) { System.out.println("SEG-FAIL " + name + ": " + t + " | at " + k.p()); }
        try { if (k.p().getDialogueManager().hasDialogue()) k.p().getDialogueManager().finishDialogue(); } catch (Throwable ignored) { }
    }
    static void settle(Native950QuestAcceptanceKit k) {
        k.tick(3);
        long wait = k.p().getLockDelay() - com.rs.utils.Utils.currentTimeMillis();
        System.out.println("  lock wait " + wait + " ms");
        if (wait > 0 && wait < 20000) try { Thread.sleep(wait + 50); } catch (InterruptedException e) { }
        k.tick(1);
    }
    static boolean tryWalk(Native950QuestAcceptanceKit k, int x, int y) {
        try { k.walkTo(x, y); System.out.println("  walked to " + x + "," + y); return true; } catch (Throwable t) { System.out.println("  walk " + x + "," + y + " failed: " + t.getMessage()); return false; }
    }
    static void click(Native950QuestAcceptanceKit k, WorldObject o, int option) {
        k.f.objectClick(o, option, o.getId()); k.tick(3); settle(k);
        System.out.println("  after " + o.getId() + " option " + option + ": " + k.p());
    }
    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "PC-walk", KEY, new WorldTile(2567, 3336, 0), k -> {
            Native950QPlagueCity m = (Native950QPlagueCity) Native950QuestRegistry.implementation(KEY);
            k.populate(r -> Native950QuestSpawns.ensure(m, r), 5, JETHICK_TILE, TED_TILE, MARTHA_TILE, SEWER_EDMOND_TILE, ELENA_CELL_TILE);
            k.liveWorld(EDMOND_TILE, JETHICK_TILE, TED_TILE, SEWER_EDMOND_TILE, ELENA_CELL_TILE, CLERK_TILE, BARREL_TILE);

            WorldObject barrel = k.object(BARREL, BARREL_TILE.getX(), BARREL_TILE.getY(), 0), down = k.object(SPOOKY_STAIRS_DOWN, 2536, 3268, 0);
            for (int variant = 0; variant < 4; variant++) {
                final int v = variant;
                seg(k, "stairs down variant " + v, () -> {
                    k.stage(INSIDE, 0);
                    k.take(SMALL_KEY);
                    k.at(2533, 3272, 0);
                    if (v == 1 || v == 3) k.relog();
                    if (v >= 2) { Native950QPlagueCityAcceptance.clickFrom(k, barrel, 1, 2535, 3268); Native950QPlagueCityAcceptance.clickHere(k, barrel, 1); }
                    k.walkTo(2535, 3269);
                    k.f.objectClick(down, 1, SPOOKY_STAIRS_DOWN);
                    for (int i = 0; i < 8; i++) { k.tick(1); System.out.println("  tick " + i + " at " + k.p() + " walk " + k.p().hasWalkSteps() + " route " + (k.p().getRouteEvent() != null) + " locked " + k.p().isLocked() + " action " + k.p().getActionManager().getAction()); }
                    System.out.println("  chat " + k.chatSinceStep());
                });
            }
        });
    }
}
