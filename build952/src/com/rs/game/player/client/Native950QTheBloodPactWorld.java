package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import static com.rs.game.player.client.Native950QTheBloodPact.*;

/**
 * The Blood Pact's world: the catacombs scenery the RS3 server places, the player's private actors (Xenia following below
 * ground, the three cultists), the step triggers ("proceed north", "upon entering the next room", "upon descending the
 * stairs") and every object of the quest dungeon.
 *
 * <p><b>Scenery.</b> The 950 cache map of region 15446 has the doorway in the west wall of Kayle's hall walled up (wall
 * frames 48694/48696, no option) and the gallery corridor open at both ends; the tomb doors 48785/48793 and the spear
 * walls 48792 exist only as definitions, so RS3 places them from its server. They are placed here for everyone, on the
 * wall frames' tiles (type 10, the only shape their models carry) and on the wiki's spear-wall pins: the doors only pass
 * a player whose Kayle is dealt with ({@link Native950QuestDoors}); the winch lowers the spear walls for a minute
 * ({@link #GATE_TICKS}), as a door handler swings a door, and they rise again on the next tick nobody stands on them.
 *
 * <p><b>Private actors</b> (tags 0-3 of this quest, {@link Native950QuestKills#tag}): Xenia 9636 follows the player below
 * ground; Kayle, Caitlin and Reese fight with their cache combat params and the wiki's 750 life points, and are defeated,
 * not killed: a hit never takes the last life point ({@link #damage}); at one life point the kneeling "Talk to" form
 * replaces the fighter on its tile. Everything is summoned again from the saved stage after a relog or a death.
 */
final class Native950QTheBloodPactWorld {
    static final int XENIA_TAG = 0, KAYLE_TAG = 1, CAITLIN_TAG = 2, REESE_TAG = 3;
    /** How long the winch keeps the spear walls down (100 ticks = one minute, the generic door swing). */
    static final int GATE_TICKS = 100;
    /** The wiki infobox life points of all three cultists. */
    static final int CULTIST_LIFE_POINTS = 750;
    private static final Object RUN = new Object();
    private static long gatesUntil;

    private Native950QTheBloodPactWorld() { }

    /** Per-session runtime state (temporary attributes: a relog starts afresh from the saved row). */
    static final class Run {
        boolean scene, finale;
        WorldTile kayleDown, caitlinDown, reeseDown;
        final NPC[] provoked = new NPC[4];
    }
    static Run run(Player p) {
        Object r = p.getTemporaryAttributtes().get(RUN);
        if (r instanceof Run) return (Run) r;
        Run fresh = new Run(); p.getTemporaryAttributtes().put(RUN, fresh); return fresh;
    }
    static Run peek(Player p) { Object r = p == null || p.getTemporaryAttributtes() == null ? null : p.getTemporaryAttributtes().get(RUN); return r instanceof Run ? (Run) r : null; }

    // ================================================================= areas
    static boolean upper(WorldTile t) { return Native950QuestReach.inside(t, 1, 3856, 5525, 3881, 5545); }
    static boolean lower(WorldTile t) { return Native950QuestReach.inside(t, 0, 3856, 5520, 3873, 5546); }
    static boolean dungeon(WorldTile t) { return upper(t) || lower(t); }
    static boolean hall(WorldTile t) { return Native950QuestReach.inside(t, 1, 3873, 5531, 3880, 5544); }
    static boolean galleries(WorldTile t) { return Native950QuestReach.inside(t, 1, 3856, 5527, 3871, 5545); }
    static boolean chamber(WorldTile t) { return Native950QuestReach.inside(t, 0, 3856, 5527, 3873, 5546); }
    static boolean surface(Player p) { return p.getPlane() == 0 && p.withinDistance(XENIA_TILE, 6); }

    // ================================================================= scenery
    static void ensureScenery() {
        if (World.getRegions().get(REGION) == null) return;
        place(TOMB_DOOR_HALL, TOMB_DOOR_HALL_TILE, 2);
        place(TOMB_DOOR_GALLERY, TOMB_DOOR_GALLERY_TILE, 0);
        if (gatesOpen()) return;
        for (WorldTile t : SPEAR_WALL_TILES) if (!occupied(t)) place(SPEAR_WALL, t, 1);
    }
    private static void place(int id, WorldTile t, int rotation) {
        WorldObject current = World.getObjectWithSlot(t, Region.OBJECT_SLOTS[10]);
        if (current != null && current.getId() == id) return;
        World.spawnObject(new WorldObject(id, 10, rotation, t.getX(), t.getY(), t.getPlane()));
    }
    static WorldObject spearWall(WorldTile t) { WorldObject o = World.getObjectWithSlot(t, Region.OBJECT_SLOTS[10]); return o != null && o.getId() == SPEAR_WALL ? o : null; }
    static boolean gatesOpen() { return gatesUntil != 0 && Native950QuestNpcs.tick() < gatesUntil; }
    private static boolean occupied(WorldTile t) {
        for (Player p : World.getPlayers()) if (p != null && !p.hasFinished() && p.matches(t)) return true;
        return false;
    }
    /** The winch: both spear walls down for {@link #GATE_TICKS}. */
    static void openGates() {
        gatesUntil = Native950QuestNpcs.tick() + GATE_TICKS;
        for (WorldTile t : SPEAR_WALL_TILES) { WorldObject wall = spearWall(t); if (wall != null) World.removeObject(wall); }
    }
    static void worldTick() { if (gatesUntil != 0 && Native950QuestNpcs.tick() >= gatesUntil) gatesUntil = 0; }
    /** Tooling and tests: the gates' timer (0 = closed). */
    static long gatesUntil() { return gatesUntil; }

    // ================================================================= private actors
    static boolean owns(Native950QTheBloodPact q, Player p, NPC n) {
        if (n == null || Native950QuestNpcs.owner(n) != p) return false;
        for (int tag = XENIA_TAG; tag <= REESE_TAG; tag++) if (Native950QuestKills.find(p, q, tag) == n) return true;
        return false;
    }
    static NPC actor(Native950QTheBloodPact q, Player p, int tag) {
        NPC n = Native950QuestKills.find(p, q, tag);
        return n != null && World.containsNPC(n) && !n.hasFinished() ? n : null;
    }
    /** A cultist's fighting profile: Silverlight's recipe over its own cache params (typed max-hit store, accuracy, armour). */
    static Native950NpcCombatProfile profile(int npcId) {
        switch (npcId) {
            case KAYLE: return Native950QDemonSlayerSilverlight.profile(KAYLE, CULTIST_LIFE_POINTS, 643, 4, Native950CombatStyles.RANGED, 7);
            case CAITLIN: return Native950QDemonSlayerSilverlight.profile(CAITLIN, CULTIST_LIFE_POINTS, 965, 3, Native950CombatStyles.MAGIC, 10);
            case REESE: return Native950QDemonSlayerSilverlight.profile(REESE, CULTIST_LIFE_POINTS, 641, 29, Native950CombatStyles.MELEE, 1);
            default: throw new IllegalArgumentException("not a cultist " + npcId);
        }
    }
    static boolean cultist(int id) { return id == KAYLE || id == CAITLIN || id == REESE; }

    /** A hit never takes a cultist's last life point: at one they are defeated (they kneel), as in the wiki's infoboxes. */
    static int damage(Native950QTheBloodPact q, Player p, NPC n, int requested) {
        if (n == null || !cultist(n.getId()) || !owns(q, p, n)) return requested;
        return Math.max(0, Math.min(requested, n.getHitpoints() - 1));
    }
    static String attackRefusal(Native950QTheBloodPact q, Player p, NPC n) {
        if (n == null || !cultist(n.getId()) || Native950QuestNpcs.owner(n) == null) return null;
        return owns(q, p, n) ? null : "That is not your opponent.";
    }

    private static WorldTile beside(Player p) {
        for (int[] d : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}, {-1, -1}, {1, 1}, {-1, 1}, {1, -1}}) {
            WorldTile t = new WorldTile(p.getX() + d[0], p.getY() + d[1], p.getPlane());
            if (World.isFloorFree(t.getPlane(), t.getX(), t.getY(), 1) && World.checkWalkStep(p.getPlane(), p.getX(), p.getY(), d[0], d[1], 1)) return t;
        }
        return null;
    }
    /** Xenia below ground: summoned beside the player, follows like a familiar, jumps to them when left behind. */
    static NPC xenia(Native950QTheBloodPact q, Player p) {
        NPC x = actor(q, p, XENIA_TAG);
        if (x == null || x.isDead() || x.getId() != XENIA_BELOW) {
            if (p.getNextWorldTile() != null || p.isLocked()) return null;
            WorldTile at = beside(p);
            if (at == null) return null;
            x = Native950QuestNpcs.summon(p, Native950QuestKills.tag(q, XENIA_TAG), XENIA_BELOW, at, null, 0);
            return x;
        }
        int d = Math.max(Math.abs(x.getX() - p.getX()), Math.abs(x.getY() - p.getY()));
        if (x.getPlane() != p.getPlane() || d > 12) {
            WorldTile at = beside(p);
            if (at != null) { x.resetWalkSteps(); x.setNextWorldTile(at); }
        } else if (d > 2 && x.getNextWorldTile() == null) { x.resetWalkSteps(); x.calcFollow(p, 2, true, true); }
        return x;
    }
    /** Xenia "approaches the player" after a cultist's fate (Transcript): beside them now. */
    static void xeniaApproaches(Native950QTheBloodPact q, Player p) {
        NPC x = actor(q, p, XENIA_TAG);
        WorldTile at = beside(p);
        if (x != null && at != null && x.getPlane() == p.getPlane()) { x.resetWalkSteps(); x.setNextWorldTile(at); }
    }

    /** The fighter of {@code tag}, summoned on {@code home} if absent; provoked once while {@code hostile}. */
    private static NPC fighter(Native950QTheBloodPact q, Player p, Run r, int tag, int id, WorldTile home, boolean hostile) {
        NPC n = actor(q, p, tag);
        if (n != null && n.getId() != id) { Native950QuestKills.retire(p, q, tag); n = null; }
        if (n == null) {
            n = Native950QuestNpcs.summon(p, Native950QuestKills.tag(q, tag), id, home, profile(id), 0);
            r.provoked[tag] = null;
            if (n == null) return null;
        }
        if (hostile && r.provoked[tag] != n && !n.isDead() && p.getNative950Combat() != null
                && Native950World.getInstance().nativeCombat().provoke(p, n) == null) r.provoked[tag] = n;
        return n;
    }
    /** The kneeling "Talk to" form of {@code tag} on the tile the fighter was defeated on (its home after a relog). */
    private static void kneeling(Native950QTheBloodPact q, Player p, int tag, int id, WorldTile tile, WorldTile home) {
        NPC n = actor(q, p, tag);
        if (n != null && n.getId() == id) return;
        if (n != null) Native950QuestKills.retire(p, q, tag);
        WorldTile at = tile != null && World.isFloorFree(tile.getPlane(), tile.getX(), tile.getY(), 1) ? tile : home;
        Native950QuestNpcs.summon(p, Native950QuestKills.tag(q, tag), id, at, null, 0);
    }
    /** At one life point (or dead by any other path) the fighter is defeated: stage forward, kneeling form on its tile. */
    private static void defeat(Native950QTheBloodPact q, Player p, Run r, int tag, int id, int from, int to) {
        NPC n = actor(q, p, tag);
        if (n == null || n.getId() != id || !(n.isDead() || n.getHitpoints() <= 1) || !q.at(p, from)) return;
        WorldTile at = new WorldTile(n);
        Native950QuestKills.retire(p, q, tag);
        r.provoked[tag] = null;
        if (!q.advance(p, from, to, 0)) return;
        if (tag == KAYLE_TAG) r.kayleDown = at; else if (tag == CAITLIN_TAG) r.caitlinDown = at; else r.reeseDown = at;
        kneeling(q, p, tag, id == KAYLE ? KAYLE_DOWN : id == CAITLIN ? CAITLIN_DOWN : REESE_DOWN, at, at);
        if (tag == CAITLIN_TAG) Native950QTheBloodPactTalk.caitlinDefeated(q, p);
    }

    // ================================================================= the per-player tick
    /** Free for a scene: no conversation or scene, not locked or mid-teleport (walking is fine: a scene stops the player). */
    static boolean idle(Player p, Run r) {
        return !r.scene && !p.getDialogueManager().hasDialogue() && !Native950QuestScene.active(p) && !p.isDead() && !p.isLocked()
                && p.getNextWorldTile() == null && p.getRealChannel() != null && p.getRealChannel().isActive();
    }
    static void endScene(Player p) { Run r = peek(p); if (r != null) r.scene = false; Native950QuestScene.end(p); }

    static void tick(Native950QTheBloodPact q, Player p) {
        if (p == null || !p.isNative950() || p.hasFinished() || !p.isActive()) return;
        Run r = peek(p);
        boolean below = p.getRegionId() == REGION;
        if (!below && (r == null || !r.finale)) return;
        if (below) ensureScenery();
        if (r == null) r = run(p);
        if (r.scene && !p.getDialogueManager().hasDialogue()) endScene(p);
        if (!q.valid(p) || p.isDead()) return;
        int s = q.stage(p);
        if (r.finale) {
            if (s != RESCUED) r.finale = false;
            else if (surface(p) && idle(p, r)) { r.finale = false; Native950QTheBloodPactTalk.finale(q, p); }
            return;
        }
        if (s < STARTED || s > REESE_DEAD) return;
        if (s == STARTED) { if (upper(p) && idle(p, r)) Native950QTheBloodPactTalk.entranceScene(q, p); return; }
        if (!dungeon(p)) return;
        defeat(q, p, r, KAYLE_TAG, KAYLE, STRUCK, KAYLE_BEATEN);
        defeat(q, p, r, CAITLIN_TAG, CAITLIN, KAYLE_DONE, CAITLIN_BEATEN);
        defeat(q, p, r, REESE_TAG, REESE, REESE_FIGHT, REESE_BEATEN);
        s = q.stage(p);
        xenia(q, p);
        boolean talking = p.getDialogueManager().hasDialogue();
        if (upper(p)) {
            if (s == ENTERED || s == STRUCK) fighter(q, p, r, KAYLE_TAG, KAYLE, KAYLE_TILE, s == STRUCK && !r.scene);
            else if (s == KAYLE_BEATEN) kneeling(q, p, KAYLE_TAG, KAYLE_DOWN, r.kayleDown, KAYLE_TILE);
            else if (!talking) Native950QuestKills.retire(p, q, KAYLE_TAG);           // his fate is decided: he is gone once the talk ends
            if (s == KAYLE_DONE && galleries(p)) fighter(q, p, r, CAITLIN_TAG, CAITLIN, CAITLIN_TILE, true);   // "Upon entering the next room"
            else if (s == CAITLIN_BEATEN || s == GATES_OPEN) kneeling(q, p, CAITLIN_TAG, CAITLIN_DOWN, r.caitlinDown, CAITLIN_TILE);
            else if (s > GATES_OPEN && !talking) Native950QuestKills.retire(p, q, CAITLIN_TAG);
        } else {
            if (s == REESE_FIGHT) fighter(q, p, r, REESE_TAG, REESE, REESE_TILE, !r.scene);
            else if (s == REESE_BEATEN) kneeling(q, p, REESE_TAG, REESE_DOWN, r.reeseDown, REESE_TILE);
            else if (s > REESE_BEATEN && !talking) Native950QuestKills.retire(p, q, REESE_TAG);
        }
        if (s == ENTERED && hall(p) && idle(p, r)) Native950QTheBloodPactTalk.struck(q, p);
        else if (s == CAITLIN_DONE && chamber(p) && idle(p, r)) Native950QTheBloodPactTalk.reeseIntro(q, p);
    }

    /** Death and logout: the encounter resets (actors retired, scene over); the saved stage summons it again. */
    static void clear(Native950QTheBloodPact q, Player p) {
        if (p == null) return;
        for (int tag = XENIA_TAG; tag <= REESE_TAG; tag++) Native950QuestKills.retire(p, q, tag);
        Run r = peek(p);
        if (r != null) { r.scene = false; r.finale = false; java.util.Arrays.fill(r.provoked, null); }
        Native950QuestScene.end(p);
    }

    // ================================================================= objects
    static void climb(Player p, WorldTile to) { p.useStairs(-1, new WorldTile(to), 0, 1); }

    static void useObject(Native950QTheBloodPact q, Player p, WorldObject o) {
        if (!Native950QuestReach.ready(p)) return;
        int s = q.valid(p) ? q.stage(p) : -1;
        switch (o.getId()) {
            case ENTRANCE:
                if (s == 0) { Native950QTheBloodPactTalk.hey(q, p); return; }
                if (s < 0) { p.sendMessage("Nothing interesting happens."); return; }
                climb(p, ARRIVAL);
                return;
            case EXIT: climb(p, SURFACE); return;
            case INSCRIPTION_MULTI:
                if (s == COMPLETE && drawn(p) == COMPLETE) climb(p, SHORTCUT_DOWN_ARRIVAL);
                else p.sendMessage("Nothing interesting happens.");
                return;
            case WINCH:
                if (s == KAYLE_DONE) {
                    p.sendMessage("You can't operate the winch while you are under attack.");
                    if (com.rs.network.protocol.modern950.Root952.active()) {
                        if (!Native950QuestExchange.owns(p, CHARGEBOW)) Native950QuestGroundItems.ensurePrivate(p, CHARGEBOW, new WorldTile(p));
                        p.sendMessage("Caitlin is across the chasm: wield Kayle's chargebow (or use magic) and attack her from here.");
                    }
                    return;
                }
                if (s >= CAITLIN_BEATEN && s <= REESE_DEAD || s == COMPLETE) {
                    openGates();
                    q.advance(p, CAITLIN_BEATEN, GATES_OPEN, 0);
                    return;
                }
                p.sendMessage("Nothing interesting happens.");
                return;
            case WEST_STAIRS_DOWN: {
                WorldTile to = new WorldTile(3861, o.getY() + 1, 0);
                if (s == CAITLIN_DONE && !Native950QTheBloodPact.carriesStyle(p, Native950CombatStyles.MAGIC, false)) { Native950QTheBloodPactTalk.downstairs(q, p, o, to); return; }
                climb(p, to);
                return;
            }
            case WEST_STAIRS_UP: climb(p, new WorldTile(3861, o.getY() + 1, 1)); return;
            case SHORTCUT_UP: climb(p, SHORTCUT_UP_ARRIVAL); return;
            case TOMB_STAIRS:
                if (s == COMPLETE) climb(p, LOWER_ARRIVAL);
                else p.sendMessage("You should take the prisoner to the surface and speak to Xenia before you venture deeper into the dungeon.");
                return;
            case LOWER_EXIT: climb(p, TOMB_ROOM_FROM_LOWER); return;
            case TOMB_DOOR_HALL: case TOMB_DOOR_GALLERY:
                Native950QuestDoors.pass(p, o, HALL_SIDE, GALLERY_SIDE, pl -> q.valid(pl) && q.stage(pl) >= KAYLE_DONE,
                        "You must deal with the ranger before you advance further into the catacombs.");
                return;
            default: return;
        }
    }

    /** The NPC this definition id is, for verification messages. */
    static String name(int id) { return NPCDefinitions.getNPCDefinitions(id).name; }
}
