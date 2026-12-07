package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QStolenHearts.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Shoreline mercenary fight and Ozan follower. */
final class Native950QStolenHeartsCombat {
    private static final int TAG_OZAN = 14, TAG_MERC0 = 0, TAG_MERC1 = 1, TAG_JOE = 2;
    private static final int MERC_LP = 100;

    private final Native950QStolenHearts q;

    Native950QStolenHeartsCombat(Native950QStolenHearts q) { this.q = q; }

    void talkShore(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        if (!q.at(p, INTERROGATED)) {
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                    say(KELI, "Back off."), END), guard));
            return;
        }
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                say(KELI, "One more step and the prince dies."),
                me("We're not leaving without him."),
                say(KELI, "Then face my thralls!"),
                perform(() -> beginFight(p)), END), guard));
    }

    private void beginFight(Player p) {
        if (!q.advance(p, INTERROGATED, FIGHTING)) return;
        p.sendMessage("Lady Keli flees by water as her mercenaries attack!");
        WorldTile a = new WorldTile(SHORE.getX() - 1, SHORE.getY(), 0);
        WorldTile b = new WorldTile(SHORE.getX() + 1, SHORE.getY(), 0);
        WorldTile c = new WorldTile(SHORE.getX(), SHORE.getY() + 1, 0);
        summon(p, TAG_MERC0, MERC_FIGHT_A, a);
        summon(p, TAG_MERC1, MERC_FIGHT_B, b);
        summon(p, TAG_JOE, JOE_FIGHT, c);
    }

    private void summon(Player p, int tag, int id, WorldTile tile) {
        Native950NpcCombatProfile profile;
        try { profile = Native950QuestKills.bossProfile(id, MERC_LP, 5, 5, 0, 1); }
        catch (RuntimeException e) { profile = Native950QuestKills.catalogProfile(id); }
        Native950QuestKills.summonBoss(p, q, tag, id, tile, profile);
    }

    int damage(Player p, NPC n, int requested, Hit.HitLook look) {
        return requested;
    }

    void onNpcDeath(Player killer, NPC n) {
        if (killer == null || n == null || !q.valid(killer) || !q.at(killer, FIGHTING)) return;
        int id = n.getId();
        if (id != MERC_FIGHT_A && id != MERC_FIGHT_B && id != JOE_FIGHT) return;
        if (!allDead(killer)) return;
        if (!killer.getInventory().hasFreeSlots()) {
            killer.sendMessage("You need space for the ransom note.");
            return;
        }
        killer.getInventory().addItem(new Item(RANSOM, 1));
        killer.sendMessage("You pick up a ransom note.");
        q.advance(killer, FIGHTING, NOTE);
        Native950QuestKills.retire(killer, q, TAG_MERC0);
        Native950QuestKills.retire(killer, q, TAG_MERC1);
        Native950QuestKills.retire(killer, q, TAG_JOE);
    }

    private boolean allDead(Player p) {
        for (int tag : new int[]{TAG_MERC0, TAG_MERC1, TAG_JOE}) {
            NPC n = Native950QuestKills.find(p, q, tag);
            if (n != null && !n.hasFinished() && !n.isDead()) return false;
        }
        return true;
    }

    void ensureFollower(Player p) {
        if (!q.valid(p)) return;
        int s = q.stage(p);
        if (s < CREED || s >= CAUGHT) { clearFollower(p); return; }
        NPC ozan = Native950QuestKills.find(p, q, TAG_OZAN);
        if (ozan == null || ozan.hasFinished()) {
            WorldTile at = beside(p);
            if (at != null) Native950QuestKills.summon(p, q, TAG_OZAN, OZAN_QUEST, at, 0);
        }
    }

    void tickFollower(Player p) {
        if (!q.valid(p)) return;
        int s = q.stage(p);
        if (s < CREED || s >= CAUGHT) { clearFollower(p); return; }
        NPC ozan = Native950QuestKills.find(p, q, TAG_OZAN);
        if (ozan == null || ozan.hasFinished()) {
            if (p.isLocked() || p.getNextWorldTile() != null) return;
            WorldTile at = beside(p);
            if (at != null) Native950QuestKills.summon(p, q, TAG_OZAN, OZAN_QUEST, at, 0);
            return;
        }
        int d = Math.max(Math.abs(ozan.getX() - p.getX()), Math.abs(ozan.getY() - p.getY()));
        if (ozan.getPlane() != p.getPlane() || d > 12) {
            WorldTile at = beside(p);
            if (at != null) { ozan.resetWalkSteps(); ozan.setNextWorldTile(at); }
        } else if (d > 2 && ozan.getNextWorldTile() == null) {
            ozan.resetWalkSteps();
            ozan.calcFollow(p, 2, true, true);
        }
    }

    void clearFollower(Player p) {
        Native950QuestKills.retire(p, q, TAG_OZAN);
    }

    private static WorldTile beside(Player p) {
        for (int[] d : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
            WorldTile t = new WorldTile(p.getX() + d[0], p.getY() + d[1], p.getPlane());
            if (com.rs.game.World.isFloorFree(t.getPlane(), t.getX(), t.getY(), 1)) return t;
        }
        return new WorldTile(p);
    }
}
