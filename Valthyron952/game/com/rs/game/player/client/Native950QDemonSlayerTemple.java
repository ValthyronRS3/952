package com.rs.game.player.client;

import com.rs.game.ForceTalk;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.rs.game.player.client.Native950QDemonSlayer.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Demon Slayer: the Zamorakian Crypt beneath the Temple of Zamorak (RS3 wiki "Zamorakian Crypt", map square 10589, pinned),
 * entered through trapdoor 82061 as a private instance. Three rooms of Denath's cultists (three each, nine in all) behind
 * the cache's own magical barriers 82063-82065, each barrier dropping when its room is cleared; then the arena with the four
 * Ritual Markings 91691 where Denath summons Delrith (a narrated scene) and Delrith is fought with Silverlight or Darklight:
 * every quarter of his life points he charges "PREPARE TO BE INCINERATED!" and Gideon casts his dome at one marking
 * (clockwise from the south-west one): inside the dome the blast takes 20% of the current life points, outside it leaves 1.
 *
 * <p>Tiles are SOURCE tiles of square 10589 (copied unrotated). Where the wiki gives no position (the cultists, Denath, the
 * Tome, Gideon in each room) free floor in the right room was chosen; Delrith rises where the Tome burns, at the centre of the
 * four markings.
 */
final class Native950QDemonSlayerTemple implements Native950QuestInstances.Callbacks {
    static final WorldTile ENTRY = new WorldTile(2673, 5962, 0), LADDER = new WorldTile(2673, 5961, 0);
    static final Native950Instances.Template TEMPLATE = new Native950Instances.Template("demon-slayer-zamorakian-crypt", ENTRY,
            new Native950Instances.Copy(328, 744, 8, 8, 0, 0, 0, 0, 0));
    /** The three barriers (id, x, y, type 10, rotation) between room 1 -> 2 -> 3 -> the arena. */
    static final int[][] BARRIER_AT = {{BARRIER[0], 2665, 5975, 3}, {BARRIER[1], 2651, 5977, 3}, {BARRIER[2], 2641, 5987, 2}};
    static final int[][][] CULTIST_AT = {{{2672, 5974}, {2676, 5977}, {2670, 5979}}, {{2660, 5972}, {2656, 5976}, {2658, 5980}}, {{2640, 5976}, {2645, 5980}, {2640, 5984}}};
    /** Room boxes {x0, y0, x1, y1}: 1 (the ladder), 2, 3, and the arena. */
    static final int[][] ROOM = {{2666, 5958, 2681, 5983}, {2652, 5966, 2665, 5985}, {2636, 5972, 2651, 5987}}, ARENA = {{2634, 5988, 2651, 6012}};
    /** Gideon in the rooms, by the number of rooms cleared. */
    static final int[][] GIDEON_AT = {{2671, 5964}, {2663, 5976}, {2649, 5978}, {2644, 5985}};
    /** The shielding spots, clockwise from the south-west one (the Ritual Markings of the cache map). */
    static final int[][] SPOTS = {{2637, 5994}, {2637, 6003}, {2646, 6003}, {2646, 5994}};
    static final int[] DELRITH_AT = {2641, 5998}, DENATH_AT = {2641, 6005}, GIDEON_WATCHING = {2643, 5989}, BACK_IN_ROOM = {2642, 5985};
    static final int[][] CHANTING_AT = {{2639, 5998}, {2644, 5998}, {2641, 6001}};
    static final String[] CHANT = {"Carlem...", "Aber...", "Camerinthum...", "Purchai...", "Gabindo..."};
    static final int DELRITH_LIFE_POINTS = 1000;
    static final String FULL_FORCE = "You are hit by the full force of Delrith's attack!", SHIELDED = "Gideon Bede shields you from most of Delrith's attack.";

    enum Phase { ROOMS, SCENE, INTRO, FIGHT, ESCAPING }

    private static final Map<Player, Native950QDemonSlayerTemple> LIVE = new IdentityHashMap<>();

    final Native950QDemonSlayer q; final Player p; Native950Instances.Instance instance;
    final NPC[][] cultists = new NPC[3][3];
    final Set<NPC> provoked = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
    final List<NPC> corpses = new ArrayList<>();
    final Map<NPC, Long> deadSince = new IdentityHashMap<>();
    final boolean[] open = new boolean[3];
    NPC gideon, delrith, denath; final NPC[] chanting = new NPC[3];
    WorldObject tome, escape;
    Phase phase = Phase.ROOMS; int timer, chant, spot, specialsTriggered, specialsDone, special = -1;
    boolean greeted, barrierPending;
    Native950QuestScript scene;

    private Native950QDemonSlayerTemple(Native950QDemonSlayer q, Player p) { this.q = q; this.p = p; }

    // ================================================================================================ tiles and ownership
    WorldTile tile(int[] xy) { return instance.tileOf(new WorldTile(xy[0], xy[1], 0)); }
    int[] source(WorldTile t) { return Native950QDemonSlayerSilverlight.source(instance, t); }
    static boolean in(int[] s, int[] box) { return s[0] >= box[0] && s[0] <= box[2] && s[1] >= box[1] && s[1] <= box[3]; }
    boolean inside() { return instance != null && !instance.released() && instance.containsTile(p) && Native950Instances.of(p) == instance; }
    static Native950QDemonSlayerTemple of(Player p) { Native950QDemonSlayerTemple c = LIVE.get(p); return c != null && c.inside() ? c : null; }
    static boolean owns(Player p, NPC n) { Native950QDemonSlayerTemple c = of(p); return c != null && c.instance.npcs().contains(n); }
    static boolean inAnyTemple(NPC n) { for (Native950QDemonSlayerTemple c : LIVE.values()) if (c.instance != null && c.instance.npcs().contains(n)) return true; return false; }
    static void forget(Player p) {
        Native950QDemonSlayerTemple c = LIVE.remove(p);
        if (c != null && c.phase != Phase.ROOMS) Native950QuestScene.end(p);
        Native950QDemonSlayer.safeDeath(p);
    }
    /** Released: forget this encounter if it is still the live one; either way the declaration is recomputed (round 2). */
    @Override public void released(Native950Instances.Instance i) { if (LIVE.get(p) == this) forget(p); else Native950QDemonSlayer.safeDeath(p); }

    private NPC spawn(int id, int[] xy, Native950NpcCombatProfile profile) { return Native950QuestInstances.spawn(instance, id, new WorldTile(xy[0], xy[1], 0), profile); }
    private void remove(NPC n) { if (n != null) instance.remove(n); }

    // ================================================================================================ entering and leaving
    static void enter(Native950QDemonSlayer q, Player p) {
        if (!q.at(p, SCROLL_READ)) return;
        Native950Instances.sweep(p);
        if (Native950Instances.of(p) != null) { p.sendMessage("You can't do that right now."); return; }
        forget(p);
        Native950QDemonSlayerTemple c = new Native950QDemonSlayerTemple(q, p);
        c.instance = Native950QuestInstances.enter(p, TEMPLATE, c);
        LIVE.put(p, c);
        Native950QDemonSlayer.safeDeath(p);                                  // "Dying in either crypt is now considered a safe death."
        c.populate();
        q.refreshGuide(p);
    }

    static void climbUp(Native950QDemonSlayer q, Player p) {
        Native950QDemonSlayerTemple c = LIVE.get(p);
        if (c != null && c.inside()) { if (c.phase == Phase.ROOMS) Native950QuestInstances.leave(p); return; }
        if (p.getNextWorldTile() == null) p.setNextWorldTile(new WorldTile(3254, 3387, 0));
    }

    void populate() {
        int kills = cultistKills(q.questFlags(p)), cleared = kills / 3;
        for (int r = 0; r < 3; r++) {
            if (r < cleared) openBarrier(r);
            int remaining = Math.max(0, Math.min(3, 3 * (r + 1) - kills));
            for (int k = 3 - remaining; k < 3; k++) cultists[r][k] = spawn(CULTIST[k], CULTIST_AT[r][k], cultistProfile(CULTIST[k]));
        }
        gideon = spawn(GIDEON_CRYPT, GIDEON_AT[cleared], null);
    }

    void openBarrier(int r) {
        if (open[r]) return;
        open[r] = true;
        WorldObject b = World.getObjectWithType(tile(new int[]{BARRIER_AT[r][1], BARRIER_AT[r][2]}), 10);
        if (b != null && b.getId() == BARRIER_AT[r][0]) World.removeObject(b);
    }

    // ================================================================================================ Gideon in the rooms
    static void talk(Native950QDemonSlayer q, Player p, NPC n) {
        Native950QDemonSlayerTemple c = of(p);
        if (c == null || n != c.gideon) return;
        Native950FaceLock.lock(p, n);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            int kills = cultistKills(q.questFlags(p));
            List<Step> out = q.lostSilverlight(p, GIDEON_CRYPT, () -> c.inside() && Native950QuestReach.nearNpc(p, n) && q.at(p, SCROLL_READ));
            out.add(say(GIDEON_CRYPT, kills == 3 ? "That takes care of them!<br>Let's move on!" : kills == 6 ? "Is there no end to these extremists?<br>Quickly, we must press on."
                    : kills == CULTISTS ? "That's the last of them.<br>Hurry; find Denath before it's too late!" : "Not now, adventurer!<br>We must stop Denath!"));
            return out;
        }, () -> c.inside() && Native950QuestReach.nearNpc(p, n) && q.valid(p)));
    }

    private void greet() {
        int kills = cultistKills(q.questFlags(p));
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> join(steps(say(GIDEON_CRYPT, kills < CULTISTS
                ? "Take care, hero.<br>This place is likely crawling with Denath's fanatics." : "Take care, hero. I fear our greatest challenge is yet to come.")),
                q.lostSilverlight(p, GIDEON_CRYPT, () -> inside() && q.at(p, SCROLL_READ))), this::inside));
    }

    // ================================================================================================ the cultists
    static void cultistDied(Native950QDemonSlayer q, Player killer, NPC n) {
        Native950QDemonSlayerTemple c = of(killer);
        if (c == null || !c.instance.npcs().contains(n) || !q.at(killer, SCROLL_READ)) return;
        boolean ours = false;
        for (NPC[] room : c.cultists) for (NPC m : room) if (m == n) ours = true;
        int flags = q.questFlags(killer), kills = cultistKills(flags);
        if (!ours || kills >= CULTISTS) return;
        q.set(killer, SCROLL_READ, (flags & ~CULTIST_KILLS) | (kills + 1));
        q.refreshGuide(killer);
        c.corpses.add(n);
        if ((kills + 1) % 3 == 0) c.barrierPending = true; // the room is clear: its barrier disappears (next tick, outside the combat tick)
    }

    private void provokeRoom(int[] s) {
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        for (int r = 0; r < 3; r++) {
            if (!in(s, ROOM[r])) continue;
            for (NPC m : cultists[r])
                if (m != null && !m.isDead() && !m.hasFinished() && !provoked.contains(m) && combat.provoke(p, m) == null) provoked.add(m);
        }
    }

    // ================================================================================================ movement: aggression and the arena
    static void moved(Native950QDemonSlayer q, Player p) {
        Native950QDemonSlayerTemple c = of(p);
        if (c == null) return;
        int[] s = c.source(p);
        c.provokeRoom(s);
        if (c.phase == Phase.ROOMS && in(s, ARENA[0]) && q.at(p, SCROLL_READ) && cultistKills(q.questFlags(p)) == CULTISTS) c.arena();
    }

    /** The player crossed the last barrier: the escape barrier closes behind them, then the summoning (once) or Delrith. */
    private void arena() {
        escape = new WorldObject(ESCAPE_BARRIER, 10, BARRIER_AT[2][3], tile(new int[]{BARRIER_AT[2][1], BARRIER_AT[2][2]}));
        World.spawnObject(escape);
        // Region.spawnObject on a slot whose original was removed restores that original (the third barrier) instead:
        // the second call then lays the escape barrier over it.
        WorldObject now = World.getObjectWithType(escape, 10);
        if (now == null || now.getId() != ESCAPE_BARRIER) World.spawnObject(escape);
        remove(gideon); gideon = null;
        special = -1; specialsTriggered = specialsDone = spot = 0; timer = 0;
        if ((q.questFlags(p) & DENATH_SEEN) == 0) {
            phase = Phase.SCENE;
            Native950QuestScene.begin(p, Native950QuestScene.MAX_TICKS);
            denath = spawn(DENATH, DENATH_AT, null);
            for (int i = 0; i < 3; i++) chanting[i] = spawn(CULTIST_CHANTING[i], CHANTING_AT[i], null);
            tome = new WorldObject(TOME, 10, 0, tile(DELRITH_AT));
            World.spawnObject(tome);
            gideon = spawn(GIDEON_ARENA, GIDEON_WATCHING, null);
            scene = new Native950QuestScript(this::summoning, this::inside);
            p.getDialogueManager().startDialogue(scene);
        } else {
            // wiki "Demon Slayer" (Delrith): "If you run low on health during the fight and have no food, you may restore it
            // by leaving and re-entering the arena." (round 2)
            if (!p.isDead() && p.getHitpoints() < p.getMaxHitpoints()) { p.setHitpoints(p.getMaxHitpoints()); p.refreshHitPoints(); }
            gideon = spawn(GIDEON_ARENA, SPOTS[0], null);
            delrith = spawn(DELRITH, DELRITH_AT, delrithProfile());
            gideon.setNextForceTalk(new ForceTalk("Hero! Slay Delrith, now!"));
            fight();
        }
    }

    /** Transcript "Summoning Delrith" (narrated: the camera and the Tome's burning are not verified on this revision). */
    private List<Step> summoning() {
        return steps(say(DENATH, "Arise, O mighty Delrith.<br>Bring destruction to this soft weak city!"),
                say(GIDEON_ARENA, "Denath!<br>Stop!"),
                say(DENATH, "Well, well! If it isn't Gideon Bede.<br>I'm surprised you had the nerve to pursue me."),
                say(DENATH, "You should have stayed in Edgeville, bookworm!<br>You're already too late. BEHOLD!"),
                say(DENATH, "Diabolica fratri; with cleansing fire, I break the seal that binds thee!"),
                perform(this::burnTome),
                box("Denath destroys the Tome of Demonology."),
                say(GIDEON_ARENA, "No!"),
                say(DENATH, "Hahaha! The demon is unbound! I'd love to stay and witness your annihilation, but I'd best be far away when Delrith incinerates Varrock. Farewell!"),
                perform(this::denathLeaves),
                box("Denath teleports away."),
                say(GIDEON_ARENA, "I hope you brought Silverlight, hero! Steel yourself!"),
                perform(this::intro));
    }
    private void burnTome() { if (tome != null) { World.removeObject(tome); tome = null; } }
    private void denathLeaves() {
        remove(denath); denath = null;
        int flags = q.questFlags(p);
        if (q.at(p, SCROLL_READ) && (flags & DENATH_SEEN) == 0 && cultistKills(flags) == CULTISTS) {
            q.set(p, SCROLL_READ, flags | DENATH_SEEN);
            q.refreshGuide(p);
        }
    }
    private void intro() {
        if (phase != Phase.SCENE) return;
        burnTome(); denathLeaves();
        phase = Phase.INTRO; timer = 0;
        Native950QuestScene.begin(p, Native950QuestScene.MAX_TICKS);
    }

    private void fight() {
        phase = Phase.FIGHT; timer = 0;
        Native950QuestScene.end(p);
        provokeDelrith();
    }

    /** The owner whose Delrith is provoking them right now: his own aggression ignores the weapon gate (see attackRefusal). */
    private static Player provoking; private static NPC provoker;
    static boolean provoking(Player p, NPC n) { return p != null && p == provoking && n == provoker; }
    /** Delrith is aggressive (wiki infobox): he attacks the player whatever they wield; only their own Attack needs Silverlight. */
    private void provokeDelrith() {
        if (delrith == null || delrith.isDead() || delrith.hasFinished()) return;
        provoking = p; provoker = delrith;
        try { Native950World.getInstance().nativeCombat().provoke(p, delrith); }
        finally { provoking = null; provoker = null; }
    }

    // ================================================================================================ Delrith
    /** Damage hook (hot path): notes a crossed quarter of Delrith's life points; the special itself runs on the instance tick. */
    static void beforeDelrithHit(Player p, NPC n, int requested) {
        Native950QDemonSlayerTemple c = of(p);
        if (c == null || n != c.delrith || c.phase != Phase.FIGHT) return;
        int max = Math.max(1, DELRITH_LIFE_POINTS / 10), before = n.getHitpoints(), after = before - Math.min(before, Math.max(0, requested));
        for (int k = c.specialsTriggered + 1; k <= 3; k++) {
            int threshold = max * (4 - k) / 4;
            if (before > threshold && after <= threshold && after > 0) c.specialsTriggered = k;
        }
    }

    static void delrithDied(Native950QDemonSlayer q, Player killer, NPC n) {
        Native950QDemonSlayerTemple c = of(killer);
        if (c == null || n != c.delrith || !q.at(killer, SCROLL_READ) || (q.questFlags(killer) & DENATH_SEEN) == 0) return;
        q.set(killer, DELRITH_SLAIN, 0);
        q.refreshGuide(killer);
        n.setNextForceTalk(new ForceTalk("NOOOOOO!"));
        c.phase = Phase.ESCAPING; c.timer = 0; c.special = -1;
        try { c.instance.setReturnTile(killer, BEFORE_GIDEON); } // a logout now lands in front of Gideon too
        catch (RuntimeException blocked) { System.err.println("[Valthyron952] Demon Slayer: the church return tile was refused: " + blocked); }
    }

    /** The blast: inside Gideon's dome (touching his marking) 20% of the current life points, outside it all but 1. */
    private void blast() {
        boolean shielded = gideon != null && p.getPlane() == gideon.getPlane() && Math.max(Math.abs(p.getX() - gideon.getX()), Math.abs(p.getY() - gideon.getY())) <= 1;
        int hp = p.getHitpoints(), damage = shielded ? hp / 5 : Math.max(0, hp - 1);
        if (damage > 0 && !p.isDead()) {
            p.setHitpoints(hp - damage);
            p.getNextHits().add(new Hit(delrith, damage, Hit.HitLook.MAGIC_DAMAGE, 0));
            p.addHitBars();
            p.refreshHitPoints();
        }
        p.sendMessage(shielded ? SHIELDED : FULL_FORCE);
    }

    private void moveGideon(int to) {
        remove(gideon);
        gideon = spawn(GIDEON_ARENA, SPOTS[to], null);
    }

    static void escape(Native950QDemonSlayer q, Player p, WorldObject barrier) {
        Native950QDemonSlayerTemple c = of(p);
        if (c == null || barrier != c.escape || c.phase == Phase.ESCAPING) return;
        // "Fight with Delrith is interrupted; you return to the previous chamber."
        c.clearArena();
        p.resetWalkSteps();
        if (p.getNextWorldTile() == null) p.setNextWorldTile(c.tile(BACK_IN_ROOM));
        c.gideon = c.spawn(GIDEON_CRYPT, GIDEON_AT[3], null);
    }

    private void clearArena() {
        Native950QuestScene.end(p);
        if (p.getDialogueManager().getDialogue() == scene) p.getDialogueManager().finishDialogue();
        scene = null;
        remove(delrith); remove(gideon); remove(denath); delrith = gideon = denath = null;
        for (int i = 0; i < 3; i++) { remove(chanting[i]); chanting[i] = null; }
        burnTome();
        if (escape != null) {
            World.removeObject(escape);
            escape = null;
            open[2] = false; openBarrier(2);   // the third barrier stays down behind the player
        }
        phase = Phase.ROOMS; special = -1; specialsTriggered = specialsDone = 0;
    }

    private void leave() {
        Native950QuestScene.end(p);
        if (inside() && p.getNextWorldTile() == null) Native950QuestInstances.leave(p);
    }

    // ================================================================================================ the instance tick
    @Override public void tick(Native950Instances.Instance i) {
        Native950QDemonSlayer.safeDeath(p);
        // a forgotten encounter (the owner died in it and waits for the respawn here) does nothing more (round 2): no
        // re-provoked Delrith or cultists, no scene begun again for a dead player
        if (LIVE.get(p) != this || !inside()) return;
        timer++;
        long now = Native950QuestNpcs.tick();
        for (NPC dead : new ArrayList<>(corpses)) {
            Long since = deadSince.get(dead);
            if (since == null) deadSince.put(dead, now);
            else if (now - since >= 6) { corpses.remove(dead); deadSince.remove(dead); remove(dead); }
        }
        if (!greeted) { greeted = true; greet(); }
        if (barrierPending) {
            barrierPending = false;
            int cleared = cultistKills(q.questFlags(p)) / 3;
            for (int r = 0; r < cleared && r < 3; r++) openBarrier(r);
            if (phase == Phase.ROOMS && cleared <= 3) { remove(gideon); gideon = spawn(GIDEON_CRYPT, GIDEON_AT[cleared], null); }
        }
        provokeRoom(source(p));
        switch (phase) {
            case SCENE:
                if (timer % 2 == 0) chant();
                if (p.getDialogueManager().getDialogue() != scene) intro(); // the conversation was closed early: the summoning still happens
                break;
            case INTRO: introTick(); break;
            case FIGHT: fightTick(); break;
            case ESCAPING: escapeTick(); break;
            default:
        }
    }

    private void chant() {
        String word = CHANT[chant++ % CHANT.length];
        for (NPC c : chanting) if (c != null) c.setNextForceTalk(new ForceTalk(word));
    }

    /** Transcript "Summoning Delrith", after the Tome burns: Delrith rises, blasts, Gideon shields; the cultists die. */
    private void introTick() {
        switch (timer) {
            case 1:
                delrith = spawn(DELRITH, DELRITH_AT, delrithProfile());
                if (delrith != null) delrith.setNextForceTalk(new ForceTalk("I'm free!"));
                break;
            case 3: overhead(delrith, "This world will burn!"); break;
            case 5: overhead(delrith, "Starting with you!"); break;
            case 6:
                overhead(gideon, "Saradomin; shield us!");
                p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(box("Delrith fires a spell at you and Gideon Bede. Gideon Bede casts a shield.")), this::inside));
                break;
            case 7:
                overhead(gideon, "Aaaaah!");
                for (int k = 0; k < 3; k++) { remove(chanting[k]); chanting[k] = null; }
                p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(box("Gideon Bede's shield protects you and himself from the spell; the cultists are not shielded and are killed.")), this::inside));
                break;
            case 8: overhead(delrith, "What?"); break;
            case 10: overhead(gideon, "I must rest to shield us again!"); break;
            case 11:
                moveGideon(0);                                            // "Gideon Bede teleports to the southwestern shielding spot."
                overhead(gideon, "Hero! Slay Delrith, now!");
                if (delrith != null) fight(); else leave();
                break;
            default:
                if (timer < 6 && chanting[0] != null && timer % 2 == 0) chant();
        }
    }
    private static void overhead(NPC n, String text) { if (n != null) n.setNextForceTalk(new ForceTalk(text)); }

    private void fightTick() {
        if (delrith == null || delrith.hasFinished()) return;
        if (!delrith.isDead() && !delrith.isNative950CombatEngaged()) provokeDelrith();
        if (special < 0 && specialsDone < specialsTriggered && !delrith.isDead()) special = 0;
        if (special < 0) return;
        switch (special) {
            case 0: overhead(gideon, "He's charging another attack!"); overhead(delrith, "PREPARE TO BE INCINERATED!"); break;
            case 2: overhead(gideon, "Hero, to me!"); break;
            case 5: overhead(gideon, "Saradomin; shield us!"); break;
            case 7: overhead(gideon, "Aaaaah!"); blast(); break;
            case 9:
                specialsDone++;
                if (spot < SPOTS.length - 1) moveGideon(++spot); // "teleports to the next shielding spot directly clockwise"
                special = -1;
                return;
            default:
        }
        special++;
    }

    private void escapeTick() {
        if (timer == 2) {
            Native950QuestScene.begin(p, 20);
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                    say(GIDEON_ARENA, "Delrith is defeated, but this place is coming apart!<br>Let's get out of here!"), perform(this::leave)), this::inside));
        } else if (timer >= 20) leave(); // the conversation was closed: the crypt still collapses
    }

    // ================================================================================================ combat profiles
    /**
     * Delrith: cache params 641 (80 = 8 life points, wiki max_melee 8), 14, 29, 2865, 26, 2848; 1,000 life points, Attack and
     * Defence 1, aggressive (wiki infobox) - {@link Native950QDemonSlayerSilverlight#profile}, not {@code bossProfile}'s store/100.
     */
    static Native950NpcCombatProfile delrithProfile() { return Native950QDemonSlayerSilverlight.profile(DELRITH, DELRITH_LIFE_POINTS, 641, 29, Native950CombatStyles.MELEE, 1); }
    /** Cultists: the magic stores they carry (965 = 8.8 life points, wiki max_magic 8.8; 3 accuracy), 100 life points, aggressive (wiki). */
    static Native950NpcCombatProfile cultistProfile(int id) { return Native950QDemonSlayerSilverlight.profile(id, 100, 965, 3, Native950CombatStyles.MAGIC, 7); }

    static void verifyProfiles() {
        com.rs.cache.loaders.NPCDefinitions d = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(DELRITH);
        if (d.combatLevel != 15 || d.size != 2 || Native950QDemonSlayerSilverlight.param(d, 641) != 80 || Native950QDemonSlayerSilverlight.param(d, 26) != 1)
            throw new IllegalStateException("Delrith 16724 changed");
        Native950NpcCombatProfile d950 = delrithProfile();
        if (Native950CombatUnits.npcMaxHitLifePoints(d950) != 8 || !d950.aggressive || d950.damageType != Native950CombatStyles.MELEE || d950.hp != DELRITH_LIFE_POINTS / 10)
            throw new IllegalStateException("Delrith 16724 no longer hits for 0-8 life points: " + Native950CombatUnits.npcMaxHitLifePoints(d950));
        for (int id : CULTIST) {
            com.rs.cache.loaders.NPCDefinitions c = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id);
            if (c.combatLevel != 1 || Native950QDemonSlayerSilverlight.param(c, 965) != 88 || Native950QDemonSlayerSilverlight.param(c, 26) != 3)
                throw new IllegalStateException("Cultist " + id + " changed");
            Native950NpcCombatProfile cp = cultistProfile(id);
            if (Native950CombatUnits.npcMaxHitLifePoints(cp) != 8 || !cp.aggressive || cp.damageType != Native950CombatStyles.MAGIC)
                throw new IllegalStateException("Cultist " + id + " no longer hits for 0-8 life points");
        }
    }
}
