package com.rs.game.player.client;

import com.rs.game.ForceTalk;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.IdentityHashMap;
import java.util.Map;

import static com.rs.game.player.client.Native950QDeathPlateau.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Death Plateau: the overlook beyond the cliffside hole. RS3 plays The Map's approach "in an instance with all other NPCs
 * removed" (wiki trivia) and returns the player to the normal game once he is killed; here the overlook is a
 * {@link Native950QuestInstances} copy of the 950 map around the tunnel's surface exit (the ledge and the empty troll
 * camp below it), with The Map as the instance's only NPC. The talking form 15100 becomes the angry form 15101 (the cache's
 * two versions) with a boss profile from the cache's combat params and the wiki's life points and levels.
 *
 * <p>Exits: killing The Map returns the player to the real overlook (the instance's return tile); logout and a teleport
 * release the square through {@link Native950Instances}' own rules (the saved position is the same real tile); the copied
 * cave entrance leads back into the tunnel. A death: the native melee death (The Map's own hits) respawns the player at
 * the hub itself, and the sweep then releases the square; a death by any other lethal path ({@code applyHit} ->
 * {@code Player.sendDeath}: poison and the like) leaves a player inside an instance where they fell
 * ({@code Native950Death.respawnTile} lets instance content place its own deaths), so once they stand up again this
 * encounter sends them to the same hub. Coming back through the hole at stage 50 or 55 builds a new overlook with The
 * Map in the form the stage needs; the angry form attacks the player once they have landed inside.</p>
 */
final class Native950QDeathPlateauEncounter {
    private Native950QDeathPlateauEncounter() { }

    /** One player's live overlook. */
    static final class Encounter {
        final Native950Instances.Instance instance; NPC map; boolean cutscene, camera, provoke, ownerDied; long diedAt = -1;
        Encounter(Native950Instances.Instance instance) { this.instance = instance; }
    }
    private static final Map<Player, Encounter> LIVE = new IdentityHashMap<>();
    private static final Object LINE = new Object();

    /** The overlook square: map chunks 354-357 x 448-453 (2832-2863, 3584-3631), the ledge and the troll camp below it. */
    static final Native950Instances.Template TEMPLATE = new Native950Instances.Template("death-plateau-overlook", OVERLOOK,
            new Native950Instances.Copy(354, 448, 4, 6, 0, 0, 0, 0, 0));

    static Encounter of(Player p) { Encounter e = LIVE.get(p); return e != null && !e.instance.released() ? e : null; }
    static boolean ownMap(Player p, NPC n) { Encounter e = of(p); return e != null && e.map == n && !n.isDead(); }
    static boolean inOwnInstance(Player p, WorldObject o) { Encounter e = of(p); return e != null && e.instance.containsTile(o); }
    static void forget(Player p) {
        Encounter e = LIVE.remove(p);
        if (e != null && e.camera) Native950QuestPresentation.cameraReset(p);
        p.getTemporaryAttributtes().remove(LINE);
    }
    /**
     * The owner died (either lethal path; the hook never moves the player). The encounter stays until the square is
     * released, so a death that leaves them inside is still seen by {@link #tick}.
     */
    static void ownerDied(Player p) {
        p.getTemporaryAttributtes().remove(LINE);
        Encounter e = of(p);
        if (e == null) return;
        if (e.camera) { Native950QuestPresentation.cameraReset(p); e.camera = false; }
        e.cutscene = false; e.provoke = false; e.diedAt = -1; e.ownerDied = true;
    }

    /** The cliffside hole: the overlook (before The Map is dead), else the real ledge by the tunnel's top entrance. */
    static void exitHole(Native950QDeathPlateau q, Player p) {
        int s = q.valid(p) ? q.stage(p) : -1;
        if (s < WALL_MINED || s > MAP_ANGRY) { move(p, OVERLOOK); return; }
        if (Native950Instances.of(p) != null) { p.sendMessage("Nothing interesting happens."); return; }
        // stage 45 -> 50 is written when the cutscene starts (cutscene()), never here: an overlook that cannot be built now
        // leaves the stage at 45, so the next attempt still plays the cutscene and unlocks Tremble
        boolean cutscene = s == WALL_MINED;
        Native950Instances.Instance instance;
        try {
            instance = Native950QuestInstances.enter(p, TEMPLATE, new Native950QuestInstances.Callbacks() {
                @Override public void tick(Native950Instances.Instance i) { Native950QDeathPlateauEncounter.tick(q, i); }
                @Override public void released(Native950Instances.Instance i) { Native950QDeathPlateauEncounter.released(i); }
            });
        } catch (IllegalStateException | IllegalArgumentException full) {
            p.sendMessage("Nothing stirs. Try again in a moment."); return;
        }
        if (instance == null) { p.sendMessage("Nothing stirs. Try again in a moment."); return; }
        instance.setReturnTile(p, OVERLOOK);
        Encounter e = new Encounter(instance);
        e.cutscene = cutscene;
        LIVE.put(p, e);
        e.map = spawnMap(q, p, e, q.stage(p) == MAP_ANGRY);
    }

    private static NPC spawnMap(Native950QDeathPlateau q, Player p, Encounter e, boolean angry) {
        if (!angry) return Native950QuestInstances.spawn(e.instance, THE_MAP, MAP_SPAWN, null);
        NPC map = Native950QuestInstances.spawn(e.instance, THE_MAP_ANGRY, MAP_SPAWN,
                Native950QuestKills.bossProfile(THE_MAP_ANGRY, MAP_LIFE_POINTS, MAP_ATTACK, MAP_DEFENCE, Native950CombatStyles.MELEE, 1));
        if (map != null) {
            map.setNextForceTalk(new ForceTalk("I eat you up!"));
            e.provoke = true; // "The Map attacks the player.": from the instance tick, once the player has landed inside
        }
        return map;
    }
    /** The angry Map attacks once the owner stands inside, alive, with no teleport pending (the combat owner's own guards). */
    private static void provokeWhenReady(Player p, Encounter e) {
        NPC map = e.map;
        if (map == null || map.getId() != THE_MAP_ANGRY || map.isDead() || map.hasFinished()) { e.provoke = false; return; }
        if (!e.instance.containsTile(p) || p.getNextWorldTile() != null || p.hasTeleported() || p.isDead() || p.isLocked()) return;
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        if (combat != null && combat.supports(map) && combat.provoke(p, map) == null) e.provoke = false; // refused: silently tried again next tick
    }

    /** "Prepare to die, troll!" / "Err, I've got to be going now.": The Map turns angry (stage 55) and attacks. */
    static void anger(Native950QDeathPlateau q, Player p) {
        Encounter e = of(p);
        if (e == null || !q.at(p, MET_MAP) || e.map == null || e.map.getId() != THE_MAP) return;
        q.set(p, MAP_ANGRY, q.questFlags(p));
        e.instance.remove(e.map);
        e.map = spawnMap(q, p, e, true);
    }

    /** Kill credit (inside the combat tick: state only). */
    static void died(Native950QDeathPlateau q, Player killer, NPC n) {
        if (n == null || n.getId() != THE_MAP_ANGRY || killer == null) return;
        Encounter e = of(killer);
        if (e == null || e.map != n || !Native950QuestKills.creditOnce(q, killer, n, THE_MAP_ANGRY) || !q.at(killer, MAP_ANGRY)) return;
        q.set(killer, MAP_KILLED, q.questFlags(killer));
        e.diedAt = Native950QuestNpcs.tick();
    }

    /** Per world tick while the overlook stands: the cutscene once the owner has arrived, the return after the kill. */
    static void tick(Native950QDeathPlateau q, Native950Instances.Instance instance) {
        Player p = null;
        for (Map.Entry<Player, Encounter> row : LIVE.entrySet()) if (row.getValue().instance == instance) p = row.getKey();
        if (p == null) return;
        Encounter e = LIVE.get(p);
        if (e.ownerDied) {
            // a death that left the owner inside (applyHit -> sendDeath): once they stand again, the ordinary hub placement
            if (instance.containsTile(p) && !p.isDead() && !p.isLocked() && p.getNextWorldTile() == null && !p.hasTeleported()) {
                e.ownerDied = false;
                p.resetWalkSteps();
                p.setNextWorldTile(Native950Death.hub(p));
            }
            return;
        }
        if (e.provoke) provokeWhenReady(p, e);
        if (e.cutscene && instance.containsTile(p) && p.getNextWorldTile() == null && !p.hasTeleported()) { e.cutscene = false; cutscene(q, p, e); }
        if (e.camera && !Native950QuestScene.active(p) && !(p.getDialogueManager().getDialogue() instanceof Native950QuestScript)) {
            Native950QuestPresentation.cameraReset(p); e.camera = false;
        }
        if (e.diedAt >= 0 && Native950QuestNpcs.tick() - e.diedAt >= 3 && instance.containsTile(p) && p.getNextWorldTile() == null) {
            e.diedAt = -1;
            p.getTemporaryAttributtes().put(LINE, Boolean.TRUE);
            Native950QuestInstances.leave(p); // "automatically returned to the normal version of the game once The Map is killed"
        }
    }
    static void released(Native950Instances.Instance instance) {
        for (Map.Entry<Player, Encounter> row : new java.util.ArrayList<>(LIVE.entrySet()))
            if (row.getValue().instance == instance) { if (row.getValue().camera) Native950QuestPresentation.cameraReset(row.getKey()); LIVE.remove(row.getKey()); }
    }

    /** Back on the real ledge after the kill: the player's own line. Also closes a collapsed-wall form left at 2. */
    static void playerTick(Native950QDeathPlateau q, Player p) {
        if (p.getTemporaryAttributtes().get(LINE) != null) {
            Native950Instances.Instance in = Native950Instances.of(p);
            boolean outside = in == null || !in.containsTile(p) && !in.containsTile(p.getNextWorldTile());
            if (outside && Native950QuestReach.ready(p)) {
                p.getTemporaryAttributtes().remove(LINE);
                if (q.valid(p) && q.stage(p) >= MAP_KILLED && !p.getDialogueManager().hasDialogue())
                    p.getDialogueManager().startDialogue(new Native950QuestScript(
                            () -> steps(me("I think that takes care of him. I'll just take that tunnel or teleport back and speak to Denulth.")), () -> Native950QuestReach.ready(p)));
            }
        }
        if (p.getVarsManager() != null && p.getVarsManager().getBitValue(WALL_VARBIT) == WALL_GAP && !p.getDialogueManager().hasDialogue()) q.cavernOpen(p);
    }

    /**
     * Transcript "Exit cliffside hole": the camera shows Death Plateau, the player's three lines, The Map's "'ullo." and
     * "Uh...", then his conversation menu. Held in the foundation's scene mode (no walking or world clicks) until the menu;
     * the camera is reset at the menu and on every other way out (tick above, release, logout, death).
     */
    private static void cutscene(Native950QDeathPlateau q, Player p, Encounter e) {
        if (!q.at(p, WALL_MINED)) return;
        q.set(p, MET_MAP, q.questFlags(p)); // met The Map: stage 50 and the cutscene together
        Native950QuestPresentation.unlockMusic(p, "Tremble"); // "This track unlocks during Death Plateau."
        Native950QuestScene.begin(p, 60);
        WorldTile plateau = e.instance.tileOf(PLATEAU), eye = e.instance.tileOf(new WorldTile(OVERLOOK.getX(), OVERLOOK.getY() + 3, 0));
        e.camera = plateau != null && eye != null && Native950QuestPresentation.cameraMoveTo(p, eye, 1600, 6, 6) && Native950QuestPresentation.cameraLookAt(p, plateau, 400, 6, 6);
        NPC map = e.map;
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> Native950QuestScript.join(steps(
                me("Will you look at that... Death Plateau!"),
                me("I'm sure we'll be able to ambush the trolls from up here."),
                me("And best of all, those dirty, stupid trolls don't know a thing about it."),
                perform(() -> { if (map != null) { Native950FaceLock.lock(p, map); map.setNextFaceEntity(p); } }),
                say(THE_MAP, "'ullo."),
                me("Uh..."),
                perform(() -> { Native950QuestScene.end(p); if (e.camera) { Native950QuestPresentation.cameraReset(p); e.camera = false; } })),
                Native950QDeathPlateauTalk.mapMenu(q, p)),
                () -> Native950QuestReach.ready(p) && e.instance.containsTile(p) && !e.instance.released()));
    }
}
