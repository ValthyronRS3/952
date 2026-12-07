package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * One Zemouregal & Vorkath instance (wiki "Zemouregal & Vorkath" rev 37182386 and its Strategies rev 37180371): the fort
 * pre-staging area, the siege phase with its three places of power (story/normal), the four boss phases, Vorkath's power
 * meter, Zemouregal's barrier and Empowerment, minions, pools, the ballista and the completion. Every number is an
 * {@code attacks.tsv} row ({@link #A}); tiles are source coordinates of the copied Fort Forinthry vale (x1152-1279,
 * y2112-2239, see the dossier), mapped through the instance by the battle.
 */
final class Native950BZemouregalVorkathFight implements Native950BossBattle.Script {
    enum Mode {
        STORY("story", "Story mode"), NORMAL("normal", "Normal mode"), HARD("hard", "Hard mode");
        final String key, label;
        Mode(String key, String label) { this.key = key; this.label = label; }
    }
    enum Stage { STAGING, SIEGE, BOSS, DONE }

    static final Native950BossAttacks A = Native950BossAttacks.load(Native950BZemouregalVorkath.KEY);
    static final int VORKATH = 30690, ZEMOUREGAL = 30692, HEALER = 30675, SHIELDER = 30676, ZOMBIE = 30677;
    static final int[] COMBAT_MINIONS = {30678, 30679, 30680, 30681, 30682, 30683, 30684, 30685, 30686, 30687, 30688, 30689};
    /** Places of power: object, tile, giant, guard A (x2), guard B (x2). N / NW / W (wiki arena map; APPROXIMATED tiles). */
    static final int[][] PLACES = {
        {128510, 1237, 2210, 30664, 30668, 30670},   // N: skeleton knights + haunting ghosts
        {128511, 1188, 2204, 30665, 30669, 30671},   // NW: phantom sorcerers + skeleton rangers
        {128512, 1179, 2157, 30666, 30667, 30671}};  // W: zombie knights + skeleton rangers
    static final int NORTH = 0, NORTH_WEST = 1, WEST = 2;
    /** The siege horde ("skeleton warriors, skeleton knights, skeleton archers, skeleton rangers, phantom wizards, phantom sorcerers,
     *  zombie warriors, and zombie knights will spawn from active sites to attack the fort"), siege-version ids. */
    static final int[] HORDE = {30649, 30650, 30651, 30652, 30653, 30656, 30657, 30658, 30659, 30660, 30661, 30662};
    /** Where the horde reaches the fort: outside the west wall and the north wall (walkable, checked). */
    static final WorldTile[] WALLS = {new WorldTile(1220, 2150, 0), new WorldTile(1233, 2176, 0)};
    static final WorldTile VORKATH_HOME = new WorldTile(1215, 2189, 0), ZEMOUREGAL_HOME = new WorldTile(1222, 2185, 0);
    static final WorldTile OUTSIDE_GATE = new WorldTile(1238, 2172, 0), SOFIA_POST = new WorldTile(1240, 2172, 0);
    static final WorldTile ZOMBIE_SPAWN = new WorldTile(1233, 2194, 0);
    /** The ground Zemouregal and Vorkath fight on (targets, "every player in the arena"). */
    static final Native950BossAreas.Area BOSS_ARENA = Native950BossAreas.rect(1190, 2169, 1242, 2200, 0);
    /** The fort interior = the pre-staging area (south of the north wall y2168). */
    static final Native950BossAreas.Area FORT = Native950BossAreas.rect(1224, 2114, 1279, 2167, 0);

    /** BOSSAUTH citadel: Transcript "Siege Phase" (story and normal mode only). */
    static final String[] SIEGE_LINES = {"Rise, my loyal ones, and destroy this rathole!", "Make ready to bid this squalid hovel farewell!", "YES, all lesser beings shall quiver in my wrath!"};
    static final String[] BONE_SPIKE_LINES = {"Entomb this weakling upstart!", "I'll make a feast of your blood, and be strengthened!", "No escape, you puny knave!", "Rise, shattered fragments of the Undead.", "Say farewell, little one!"};
    static final String[] TRANSITION_LINES = {"Oh for crying out loud, I'm not the target you dumb beast!", "You dare to resist me, you abomination?", "Obey your master, you dumb puppet."};
    static final String[] BARRAGE_LINES = {"Rise my flying fury, and slay them all!", "Cut them down without mercy!"};
    static final String[] SUMMON_LINES = {"Our fiery prize must be protected at all costs!", "Minions, regain control of this THING immediately!", "HEAL THE DUMB BEAST, QUICKLY!!", "Rally to Vorkath, my mindless minions!"};
    static final String[] POOL_LINES = {"Suffocate this land with bile!", "Spew your venom, my malformed pet!", "Drown in your own gore!"};
    static final String[] SHOT_DOWN_LINES = {"Rise you cursed weakling, I shan't tell you again!", "GET UP! - Why must you test my patience?", "Are you determined to fail?", "Urgh, must I be forever plagued with lesser beings?"};
    static final String[] FLEE_LINES = {"Fly then! I see you're determined to be a failure!", "No? Fine then, run, you loathsome iniquity!"};
    static final String[] KILL_LINES = {"Say hello to Death for me!", "This grubby excuse of a Fort shall fall, just as you have done.", "Death protects you? I meant to have you for my own...", "Death, quite frankly, is too good for you.", "Finally, an end to your meddling."};
    /** BOSSAUTH citadel: Transcript:Zemouregal &amp; Vorkath, "If using Necromancy" (voices 56912 / 56952 / 56960 / 56946 / 56909). */
    static final String[] NECROMANCY_LINES = {"I'll show you what a REAL necromancer can do, charlatan!", "You call yourself a Necromancer? Farcical!", "Your minions are laughable!", "When I strike you down, the power of the First Necromancer shall finally be mine!", "I see I owe you thanks for vanquishing Rasial, he stood in my way for too long!"};

    final Native950BZemouregalVorkath module;
    final Native950BossBattle battle;
    final Mode mode;
    Stage stage = Stage.STAGING;
    int phase, power, scaledPlayers;
    final boolean[] disrupted = new boolean[3];
    final Set<String> eligible = new HashSet<String>();
    NPC vorkath, zemouregal, sofia;
    Native950BZemouregalVorkathVorkath vorkathScript;
    Native950BZemouregalVorkathZemouregal zemouregalScript;
    final Place[] places = new Place[3];
    final Map<String, Integer> empowerment = new HashMap<String, Integer>();
    final List<PoolSet> pools = new ArrayList<PoolSet>();
    final Map<Player, Long> standing = new HashMap<Player, Long>();
    final Map<Player, WorldTile> lastTile = new HashMap<Player, WorldTile>();
    long ballistaReadyAt, nextMinionsAt, lastDecayAt, emptySince = -1, nextHordeAt;
    boolean ballistaPrimed, vorkathGone;
    WorldTile deathTile;
    Native950BossObjects.Handle gateStarted;
    int completions;
    /** A bounded log of mechanic events (tests and the dev describe line). */
    final java.util.ArrayDeque<String> events = new java.util.ArrayDeque<String>();
    void event(String e) { events.addLast(e); while (events.size() > 48) events.removeFirst(); }

    static final class Place {
        final int index; Native950BossObjects.Handle object; NPC giant; final List<NPC> guards = new ArrayList<NPC>();
        Place(int index) { this.index = index; }
    }
    /** One spat set of pools; {@code colour} alternates purple / green ("either in purple or green colours"). */
    static final class PoolSet {
        final List<WorldTile> tiles = new ArrayList<WorldTile>(); final long activeAt; final String colour;
        boolean shown; long nextVisualAt;
        PoolSet(long activeAt, String colour) { this.activeAt = activeAt; this.colour = colour; }
    }
    int poolSets;

    Native950BZemouregalVorkathFight(Native950BZemouregalVorkath module, Native950BossBattle battle, Mode mode) {
        this.module = module; this.battle = battle; this.mode = mode;
    }

    // ------------------------------------------------------------------ helpers
    long now() { return Native950BossClock.now(); }
    int c(String name) { return A.constant(name); }
    WorldTile tile(WorldTile source) { return battle.tile(source); }
    WorldTile source(WorldTile mapped) { return battle.instance() == null ? new WorldTile(mapped) : Native950BossAreas.sourceOf(battle.instance(), mapped); }
    Native950BossAreas.Area bossArena() { return battle.instance() == null ? BOSS_ARENA : BOSS_ARENA.mapped(battle.instance()); }
    Native950BossAreas.Area fort() { return battle.instance() == null ? FORT : FORT.mapped(battle.instance()); }
    boolean hard() { return mode == Mode.HARD; }
    /** Story mode damage (APPROXIMATED from the infobox necromancy maxima 1,400 / 6,500). */
    double storyFactor() { return mode == Mode.STORY ? c("storyDamagePercent") / 100.0 : 1.0; }
    boolean minionsAllowed() { return mode == Mode.HARD || mode == Mode.NORMAL && !disrupted[NORTH]; }
    boolean boneSpikesAllowed() { return mode == Mode.HARD || mode == Mode.NORMAL && !disrupted[NORTH_WEST]; }
    boolean vorkathPresent() { return vorkath != null && !vorkathGone && !vorkath.hasFinished() && !vorkath.isDead(); }
    static String name(Player p) { return p == null || p.getUsername() == null ? "" : p.getUsername().trim().toLowerCase(Locale.ROOT).replace(' ', '_'); }
    boolean eligible(Player p) { return eligible.contains(name(p)); }
    String pick(String[] lines) { return lines[battle.random().between(0, lines.length - 1)]; }

    List<Player> members() {
        List<Player> out = new ArrayList<Player>();
        if (battle.session() == null) return out;
        for (Player p : battle.session().members()) if (p != null && !p.hasFinished() && !p.isDead() && Native950Instances.of(p) == battle.instance()) out.add(p);
        return out;
    }
    /** Every player standing in the boss arena (Vorkath's "hits every player in the arena"). */
    List<Player> arenaPlayers() {
        List<Player> out = new ArrayList<Player>();
        Native950BossAreas.Area area = bossArena();
        for (Player p : members()) if (area.contains(p)) out.add(p);
        return out;
    }
    /** A free source tile of {@code size} at or near {@code around}, searching outwards up to {@code radius}. */
    WorldTile free(WorldTile around, int size, int radius) {
        for (int r = 0; r <= radius; r++) for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
            if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
            WorldTile s = new WorldTile(around.getX() + dx, around.getY() + dy, around.getPlane()), m = tile(s);
            if (m != null && Native950BossAreas.floorFree(m, size)) return s;
        }
        return new WorldTile(around);
    }
    /**
     * BOSSAUTH citadel: Zemouregal's transcript lines (Transcript:Zemouregal & Vorkath rev 36762013) are overhead text and
     * the chat line "Zemouregal: <line>" (#FFFF00 / #99FF99), voiced by the presentation.tsv SOUND row of that line (wiki
     * Bucket sound_id 56894-56960). Other speakers keep the overhead only.
     */
    void say(NPC npc, String text) {
        Native950BossFight f = npc == null ? null : battle.fight(npc);
        if (f != null && npc.getId() == ZEMOUREGAL) { Native950BRasialLines.shout(f, "Zemouregal", Native950BRasialLines.ZEMOUREGAL, text); return; }
        if (f != null) f.say(text); else if (npc != null && !npc.hasFinished()) Native950BossPresentation.say(npc, text, battle);
    }
    /** BOSSAUTH citadel: a Zemouregal line while he is not on the field (the siege): chat line and voice only. */
    void speak(String text) { Native950BRasialLines.speak(battle, "Zemouregal", Native950BRasialLines.ZEMOUREGAL, text); }
    void broadcast(String text) { for (Player p : members()) p.sendMessage(text); }

    // ------------------------------------------------------------------ staging -> siege / boss
    /** "Begin Encounter": everyone in the fort becomes eligible for a chest; hard mode goes straight to the arena. */
    void begin(Player by) {
        if (stage != Stage.STAGING) return;
        swapGate(true);
        Native950BossAreas.Area fortArea = fort();
        for (Player p : members()) if (fortArea.contains(p)) eligible.add(name(p));
        eligible.add(name(by));
        emptySince = -1;
        if (mode == Mode.HARD) {
            for (Player p : members()) if (fortArea.contains(p)) p.setNextWorldTile(tile(OUTSIDE_GATE));
            startBoss();
            return;
        }
        stage = Stage.SIEGE;
        for (int i = 0; i < places.length; i++) places[i] = spawnPlace(i);
        nextHordeAt = now();
        by.setNextWorldTile(tile(OUTSIDE_GATE));
        // BOSSAUTH citadel: Transcript "Siege Phase" lines (the invented march broadcast is gone); when he says them is
        // unpublished - one as the siege begins (APX-zv-lines).
        speak(pick(SIEGE_LINES));
    }

    Place spawnPlace(int index) {
        int[] row = PLACES[index];
        Place place = new Place(index);
        WorldTile at = new WorldTile(row[1], row[2], 0);
        place.object = battle.placeObject(row[0], 10, 0, at, 0);
        place.giant = battle.spawn(row[3], free(new WorldTile(row[1] + 2, row[2], 0), 1, 4), new Native950BZemouregalVorkathMinion(this, Native950BZemouregalVorkathMinion.Role.GIANT, place));
        int[][] offsets = {{-2, 1}, {-2, -1}, {1, 2}, {1, -2}};
        for (int g = 0; g < 4; g++) {
            int id = g < 2 ? row[4] : row[5];
            place.guards.add(battle.spawn(id, free(new WorldTile(row[1] + offsets[g][0], row[2] + offsets[g][1], 0), 1, 4), new Native950BZemouregalVorkathMinion(this, Native950BZemouregalVorkathMinion.Role.GUARD, place)));
        }
        return place;
    }

    Place placeOf(com.rs.game.WorldObject o) {
        for (Place place : places) if (place != null && place.object != null && place.object.live() && place.object.object() == o) return place;
        return null;
    }

    /** "After the guarding undead giant is killed, the player can disrupt the place of power." */
    void disrupt(Player p, Place place) {
        if (stage != Stage.SIEGE || place == null || disrupted[place.index]) return;
        if (place.giant != null && !place.giant.isDead() && !place.giant.hasFinished()) { p.sendMessage("The undead giant still protects this place of power."); return; }
        disrupted[place.index] = true;
        event("disrupt" + place.index);
        if (place.object != null) place.object.remove();
        boolean start = mode == Mode.STORY ? disrupted[0] && disrupted[1] && disrupted[2] : place.index == WEST;
        if (start) startBoss();
    }

    /** The horde spawns from the sites that are still active and marches on the walls; "There is no danger of the fort falling". */
    void horde() {
        if (now() < nextHordeAt) return;
        nextHordeAt = now() + c("hordeIntervalTicks");
        int alive = alive(HORDE).size();
        for (int i = 0; i < places.length && alive < c("hordeMax"); i++) {
            if (places[i] == null || disrupted[i]) continue;
            int id = HORDE[battle.random().between(0, HORDE.length - 1)];
            WorldTile from = free(new WorldTile(PLACES[i][1] + battle.random().between(-3, 3), PLACES[i][2] + battle.random().between(-3, 3), 0), 1, 4);
            WorldTile wall = WALLS[0].getDistance(from) <= WALLS[1].getDistance(from) ? WALLS[0] : WALLS[1];
            Native950BZemouregalVorkathMinion script = new Native950BZemouregalVorkathMinion(this, Native950BZemouregalVorkathMinion.Role.HORDE, null);
            script.goal = tile(wall);
            battle.spawn(id, from, scaled(id, 1), script);
            alive++;
            event("horde:" + id);
        }
    }

    void startBoss() {
        for (NPC n : alive(HORDE)) battle.remove(n);
        stage = Stage.BOSS;
        for (Place place : places) if (place != null) {
            for (NPC guard : place.guards) if (!guard.isDead() && !guard.hasFinished()) battle.remove(guard);
            if (place.giant != null && !place.giant.isDead() && !place.giant.hasFinished()) battle.remove(place.giant);
            if (place.object != null && place.object.live()) place.object.remove();
        }
        phase = 1;
        power = c("powerStart");
        scaledPlayers = Math.max(1, arenaPlayers().size());
        vorkathScript = new Native950BZemouregalVorkathVorkath(this);
        zemouregalScript = new Native950BZemouregalVorkathZemouregal(this);
        vorkath = battle.spawn(VORKATH, VORKATH_HOME, vorkathScript);
        zemouregal = battle.spawn(ZEMOUREGAL, ZEMOUREGAL_HOME, zemouregalScript);
        // 49042's base LP is Zemouregal's 250,000. Its linked Vorkath bar (49043) is
        // kept unbound until the client's dual-bar parameter mapping is verified.
        Native950BossHud.track(battle, zemouregal, 49042);
        Native950BossHud.mode(battle, mode == Mode.STORY ? -1 : hard() ? 2 : 1);
        Native950BossHud.phase(battle, 0);
        // BOSSAUTH citadel: 49042's linked struct 49043 is Vorkath's bar (varps 11535/11536, phase marks 75/50; update 8 Jan
        // 2024 "the phase markers on Vorkath's HP"), and its "Power: n%" counter is the power meter "underneath its health bar".
        Native950BossHud.linked(battle, vorkath);
        showPower();
        nextMinionsAt = now() + c("minionIntervalTicks");
        lastDecayAt = now();
        placeSofia(SOFIA_POST);
    }

    // ------------------------------------------------------------------ scaling (1:1 with the players in the arena)
    int perPlayer(int npcId) {
        int base = npcId == VORKATH ? (mode == Mode.STORY ? c("vorkathStoryLp") : Native950BossProfiles.row(Native950BZemouregalVorkath.KEY, VORKATH).lifePoints)
                : npcId == ZEMOUREGAL ? (mode == Mode.STORY ? c("zemouregalStoryLp") : Native950BossProfiles.row(Native950BZemouregalVorkath.KEY, ZEMOUREGAL).lifePoints)
                : npcId == HEALER || npcId == SHIELDER || npcId == ZOMBIE ? c("supportMinionLp") : isCombatMinion(npcId) ? c("combatMinionLp")
                : Native950BossProfiles.row(Native950BZemouregalVorkath.KEY, npcId).lifePoints;
        return hard() ? base * c("hardModeLifeMultiplier") : base;
    }
    static boolean isCombatMinion(int id) { for (int m : COMBAT_MINIONS) if (m == id) return true; return false; }
    Native950NpcCombatProfile scaled(int npcId, int players) {
        long lp = (long) perPlayer(npcId) * Math.max(1, players);
        Native950BossProfiles.Scale scale = new Native950BossProfiles.Scale();
        if (mode == Mode.STORY && siegeActor(npcId)) {
            // story siege versions: half the life points ("lifepoints1 = 61275 / lifepoints2 = 122550") and ~30 % of the damage
            Native950BossProfiles.Row row = Native950BossProfiles.row(Native950BZemouregalVorkath.KEY, npcId);
            lp = lp * c("storySiegeLifePercent") / 100;
            for (int style = 0; style < 3; style++) if (row.maxLifePoints[style] > 0) scale.maxHit(style, (int) Math.round(row.maxLifePoints[style] * c("storySiegeDamagePermyriad") / 10000.0));
        }
        return Native950BossProfiles.derive(Native950BZemouregalVorkath.KEY, npcId, scale.lifePoints((int) Math.min(Integer.MAX_VALUE, lp)));
    }
    static boolean siegeActor(int id) {
        for (int h : HORDE) if (h == id) return true;
        for (int[] place : PLACES) if (place[3] == id || place[4] == id || place[5] == id) return true;
        return false;
    }
    /** "If more players join in the fight after it's begun, Zemouregal, Vorkath, and all the minions will gain health to compensate." */
    void rescale() {
        int players = arenaPlayers().size();
        if (players <= scaledPlayers) return;
        scaledPlayers = players;
        for (NPC n : battle.npcs()) {
            Native950BossFight f = battle.fight(n);
            if (f == null || n.isDead() || n.hasFinished()) continue;
            if (n.getId() == VORKATH || n.getId() == ZEMOUREGAL || isCombatMinion(n.getId()) || n.getId() == HEALER || n.getId() == SHIELDER || n.getId() == ZOMBIE)
                f.setProfile(scaled(n.getId(), players), true);
        }
    }

    // ------------------------------------------------------------------ battle script
    public void tick(Native950BossBattle b) {
        if (stage == Stage.SIEGE || stage == Stage.BOSS) {
            if (members().isEmpty()) { if (emptySince < 0) emptySince = now(); else if (now() - emptySince >= 10) { reset(); return; } }
            else emptySince = -1;
        }
        if (stage == Stage.SIEGE) { horde(); return; }
        if (stage != Stage.BOSS) return;
        rescale();
        if (minionsAllowed() && now() >= nextMinionsAt && !(vorkathScript != null && vorkathScript.away())) summonMinions(vorkathPresent());
        tickPools();
        decayEmpowerment();
    }

    /** The gate's started form (128390 "Leave Fort / Exit Instance") stands in for 128389 while a battle runs. */
    void swapGate(boolean started) {
        // Overlay the started form in the gate's slot (a region spawn over an original shadows it; removal restores it).
        if (started && gateStarted == null) gateStarted = battle.placeObject(Native950BZemouregalVorkath.GATE_STARTED, 10, 1, Native950BZemouregalVorkath.GATE_TILE, 0);
        else if (!started && gateStarted != null) { gateStarted.remove(); gateStarted = null; }
    }

    /** Everyone left or died: the encounter returns to the fort, ready for the gate again. */
    void reset() {
        Native950BossHud.close(battle);
        clearEmpowermentDisplay();
        swapGate(false);
        for (NPC n : new ArrayList<NPC>(battle.npcs())) if (n != sofia && !n.hasFinished()) battle.remove(n);
        for (Place place : places) if (place != null && place.object != null && place.object.live()) place.object.remove();
        java.util.Arrays.fill(places, null);
        java.util.Arrays.fill(disrupted, false);
        pools.clear(); standing.clear(); lastTile.clear(); empowerment.clear(); eligible.clear();
        vorkath = null; zemouregal = null; vorkathScript = null; zemouregalScript = null; vorkathGone = false; ballistaPrimed = false;
        stage = Stage.STAGING; phase = 0; power = 0; emptySince = -1;
        battle.resetParticipants();
    }

    // ------------------------------------------------------------------ phases and power
    /** Called by Vorkath's script every tick while he is present. */
    void checkPhase() {
        if (!vorkathPresent()) return;
        Native950BossFight f = battle.fight(vorkath);
        if (f == null) return;
        int percent = f.percent();
        if (phase == 1 && percent <= c("phaseTwoPercent")) transition(2);
        else if (phase == 2 && percent <= c("phaseThreePercent")) transition(3);
    }

    void transition(int next) {
        phase = next;
        Native950BossHud.phase(battle, phase - 1);
        // "If Vorkath's power is over 100% (125%), it will be reverted ... at the end of this phase"; each phase +25 %.
        power = phasePower(next, c("powerStart"), c("powerStep"), c("powerPhaseOneCap"), c("powerPhaseTwoCap"));
        showPower();
        vorkathScript.phaseChanged();
        event("phase" + next);
        zemouregalScript.pause(c("transitionPauseTicks"));
        final Native950BossFight vf = battle.fight(vorkath);
        if (vf != null && zemouregal != null && !zemouregal.isDead()) {
            // "Vorkath will turn towards Zemouregal ... by attacking him": the breath (35695) reaches him on its exhale.
            vf.face(zemouregal);
            Native950BZemouregalVorkathVisuals.animate(vf, "vorkath.turn");
            vf.setNextAttack(c("turnTicks"));
            final NPC target = zemouregal;
            battle.after(c("turnHitTicks"), "vorkath turns on zemouregal", b -> {
                if (stage != Stage.BOSS || target.isDead() || target.hasFinished() || vorkathScript == null) return;
                vorkathScript.turning = true;
                try { vf.damageNpc(target, c("turnDamage"), Hit.HitLook.MAGIC_DAMAGE); } finally { vorkathScript.turning = false; }
                event("turn" + next);
            });
        }
        say(zemouregal, pick(TRANSITION_LINES));
    }

    /** Each phase starts at its step (75 / 100 / 125 %); any empowered-zombie surplus is reverted at the phase's end. */
    static int phasePower(int phase, int start, int step, int capAfterOne, int capAfterTwo) {
        return Math.min(start + step * (phase - 1), phase <= 1 ? start : phase == 2 ? capAfterOne : capAfterTwo);
    }

    static int boosted(int power, int amount, int cap) { return Math.min(cap, power + amount); }

    void boostPower(int amount) { power = boosted(power, amount, c("powerCap")); showPower(); }

    /**
     * BOSSAUTH citadel: the boss bar's counter for struct 49042 - CS2 18324 case 49042 runs 17555 ("Power: ", percent flag 1)
     * and 17557 prints varp 10947 * 100 / varp 10948 + "%" - so the meter is published as (power, 100).
     */
    void showPower() { Native950BossHud.counters(battle, power, 100); }

    /**
     * BOSSAUTH citadel: Zemouregal's Empowerment on the player's debuff bar (wiki buff id 49071, "displayedon = Self", stacks; cache
     * struct 49071: 8109 = 1 debuff, 8110 = 1 stacks; CS2 11077 case 49071 reads player varp 11534 for the count).
     */
    static final int EMPOWERMENT_BUFF = 49071, EMPOWERMENT_VARP = 11534;
    void showEmpowerment(Player p) {
        if (p == null || p.hasFinished() || !(battle.roster().contains(p) || battle.participants().containsKey(p))) return;
        int stacks = empowerment(p);
        Native950BossPresentation.var(p, EMPOWERMENT_VARP, Math.max(0, stacks), false);
        if (stacks > 0) Native950BossPresentation.buff(p, EMPOWERMENT_BUFF, 0); else Native950BossPresentation.clearBuff(p, EMPOWERMENT_BUFF);
    }

    /** P3 Vorkath at 0 LP: "it will fly off, leaving Zemouregal alone" and the special minions go with him. */
    void vorkathFlees() {
        if (vorkathGone) return;
        vorkathGone = true;
        phase = 4;
        Native950BossHud.phase(battle, 3);
        event("flee");
        say(zemouregal, pick(FLEE_LINES));
        final NPC leaving = vorkath;
        Native950BossFight vf = leaving == null ? null : battle.fight(leaving);
        if (leaving != null && !leaving.hasFinished()) {
            if (vf != null && (vorkathScript == null || !vorkathScript.hidden())) {
                // The take-off (35703) plays out before he leaves the scene; he cannot be targeted meanwhile.
                vf.setUntargetable(true);
                Native950BZemouregalVorkathVisuals.animate(vf, "vorkath.flee");
                battle.after(c("fleeTicks"), "vorkath flies off", b -> { if (!leaving.hasFinished()) battle.remove(leaving); });
            } else battle.remove(leaving);
        }
        for (NPC n : battle.npcs()) if ((n.getId() == HEALER || n.getId() == SHIELDER || n.getId() == ZOMBIE) && !n.isDead() && !n.hasFinished()) battle.kill(n, true);
        lastDecayAt = now();
    }

    // ------------------------------------------------------------------ Zemouregal's Empowerment (a stacking debuff on the player)
    /** BOSSAUTH citadel: the fight is over (or reset) - Empowerment no longer applies, its debuff entry goes. */
    void clearEmpowermentDisplay() {
        empowerment.clear();
        for (Player p : members()) showEmpowerment(p);
    }
    void empower(Player p) { if (vorkathPresent()) { empowerment.merge(name(p), c("empowermentPercent"), Integer::sum); showEmpowerment(p); } }
    int empowerment(Player p) { Integer n = empowerment.get(name(p)); return n == null ? 0 : n; }
    /** "This decreases when Vorkath is not present in intervals of 5%." */
    void decayEmpowerment() {
        boolean absent = !vorkathPresent() || vorkathScript != null && vorkathScript.away();
        if (!absent) { lastDecayAt = now(); return; }
        if (now() - lastDecayAt < c("empowermentDecayTicks")) return;
        lastDecayAt = now();
        for (Iterator<Map.Entry<String, Integer>> it = empowerment.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<String, Integer> e = it.next(); int left = e.getValue() - c("empowermentDecay");
            if (left <= 0) it.remove(); else e.setValue(left);
        }
        for (Player p : members()) showEmpowerment(p);   // BOSSAUTH citadel: the debuff's stack count follows the decay
    }

    // ------------------------------------------------------------------ minions
    void summonMinions(boolean withSupport) {
        nextMinionsAt = now() + c("minionIntervalTicks");
        int players = Math.max(1, members().size());
        int combatId = COMBAT_MINIONS[battle.random().between(0, COMBAT_MINIONS.length - 1)];
        // "Combat minions will always spawn to the west."
        WorldTile west = free(new WorldTile(VORKATH_HOME.getX() - 10, VORKATH_HOME.getY() + battle.random().between(-3, 3), 0), 1, 5);
        spawnMinion(combatId, west, Native950BZemouregalVorkathMinion.Role.COMBAT, players);
        event("minion:" + combatId);
        if (withSupport) {
            int[] support = {HEALER, ZOMBIE, SHIELDER};
            int id = support[battle.random().between(0, 2)];
            WorldTile at = id == ZOMBIE ? free(ZOMBIE_SPAWN, 1, 4) : free(new WorldTile(VORKATH_HOME.getX() + battle.random().between(-1, 5), VORKATH_HOME.getY() - 1, 0), 1, 4);
            event("support:" + id);
            spawnMinion(id, at, id == HEALER ? Native950BZemouregalVorkathMinion.Role.HEALER : id == ZOMBIE ? Native950BZemouregalVorkathMinion.Role.ZOMBIE : Native950BZemouregalVorkathMinion.Role.SHIELDER, players);
        }
        if (zemouregal != null && !zemouregal.isDead()) say(zemouregal, pick(SUMMON_LINES));
    }
    NPC spawnMinion(int id, WorldTile at, Native950BZemouregalVorkathMinion.Role role, int players) {
        Native950BZemouregalVorkathMinion script = new Native950BZemouregalVorkathMinion(this, role, null);
        script.players = players;
        return battle.spawn(id, at, scaled(id, players), script);
    }
    int shielders() { int n = 0; for (NPC npc : battle.npcs()) if (npc.getId() == SHIELDER && !npc.isDead() && !npc.hasFinished()) n++; return n; }
    List<NPC> alive(int... ids) {
        List<NPC> out = new ArrayList<NPC>();
        for (NPC n : battle.npcs()) if (!n.isDead() && !n.hasFinished()) for (int id : ids) if (n.getId() == id) out.add(n);
        return out;
    }
    List<NPC> combatMinions() { return alive(COMBAT_MINIONS); }

    // ------------------------------------------------------------------ pools
    void addPools(List<WorldTile> tiles) {
        PoolSet set = new PoolSet(now() + c("poolLandTicks"), poolSets++ % 2 == 0 ? "purple" : "green");
        set.tiles.addAll(tiles);
        pools.add(set);
        while (pools.size() > c("poolMaxSets")) poolGone(pools.remove(0)); // "Up to two sets of pools can persist"
    }
    /** A pool set drains away (replaced by a newer set, or the battle ended). */
    void poolGone(PoolSet set) {
        Native950BossFight source = vorkath != null ? battle.fight(vorkath) : zemouregal != null ? battle.fight(zemouregal) : null;
        if (set.shown && source != null) Native950BZemouregalVorkathVisuals.tiles(source, set.tiles, "vorkath.pool." + set.colour + ".vanish");
    }
    void clearPools() { for (PoolSet set : pools) poolGone(set); pools.clear(); }
    /** The pools' ground graphics: they appear when the set lands and are renewed for as long as the set persists. */
    void poolVisuals() {
        Native950BossFight source = vorkath != null ? battle.fight(vorkath) : zemouregal != null ? battle.fight(zemouregal) : null;
        if (source == null) return;
        for (PoolSet set : pools) {
            if (now() < set.activeAt) continue;
            String role = "vorkath.pool." + set.colour + (set.shown ? ".loop" : ".appear");
            if (set.shown && now() < set.nextVisualAt) continue;
            Native950BZemouregalVorkathVisuals.tiles(source, set.tiles, role);
            set.shown = true;
            set.nextVisualAt = now() + Native950BZemouregalVorkathVisuals.spotTicks(role);
        }
    }
    boolean onPool(WorldTile t) {
        for (PoolSet set : pools) if (now() >= set.activeAt) for (WorldTile pool : set.tiles) if (pool.matches(t)) return true;
        return false;
    }
    /** Damage only for players who STOP in a pool (4 Dec 2023: crossing a pool is harmless). */
    void tickPools() {
        poolVisuals();
        for (Player p : members()) {
            WorldTile at = new WorldTile(p), before = lastTile.put(p, at);
            if (before == null || !before.matches(at)) { standing.put(p, now()); continue; }
            if (!onPool(at)) continue;
            Long since = standing.get(p);
            if (since != null && (now() - since) % c("poolCadenceTicks") == 0 && now() > since) { battle.hazardHit(p, A.attack("Poison pool")); event("poolhit"); }
        }
    }

    // ------------------------------------------------------------------ the ballista (extra action button; fallback route: Sofia)
    boolean vorkathAway() { return vorkathScript != null && vorkathScript.away(); }
    /** Vorkath is out of the arena in the sky (Ice Barrage): no viewer sees him until he returns. */
    boolean vorkathHidden(NPC n) { return n != null && n == vorkath && vorkathScript != null && vorkathScript.hidden(); }
    void fireBallista(Player p) {
        if (stage != Stage.BOSS) { p.sendMessage("The ballista can only be fired during the battle with Zemouregal and Vorkath."); return; }
        if (now() < ballistaReadyAt) { p.sendMessage("The guards are still reloading the ballista."); return; }
        ballistaReadyAt = now() + c("ballistaCooldownTicks");
        event("ballista");
        if (vorkathAway()) {
            ballistaPrimed = true;
            broadcast(p.getDisplayName() + " has prepared the ballista to fire upon Vorkath's return.");
            return;
        }
        Native950BossFight source = zemouregal != null ? battle.fight(zemouregal) : null;
        if (source == null && vorkath != null) source = battle.fight(vorkath);
        if (source == null) return;
        for (NPC n : new ArrayList<NPC>(battle.npcs())) {
            if (n == sofia || n.isDead() || n.hasFinished() || battle.fight(n) == null) continue;
            source.damageNpc(n, c("ballistaDamage"), Hit.HitLook.RANGE_DAMAGE);
        }
    }

    // ------------------------------------------------------------------ completion
    void placeSofia(WorldTile at) {
        if (sofia != null && !sofia.hasFinished()) battle.remove(sofia);
        sofia = battle.place(Native950BZemouregalVorkath.SOFIA, at);
    }

    /** "The encounter ends once Zemouregal reaches 0 health, regardless if Vorkath is present in the arena or not." */
    void completed(Player credited) {
        if (stage == Stage.DONE) return;
        stage = Stage.DONE;
        Native950BossHud.close(battle);
        clearEmpowermentDisplay();
        completions++;
        deathTile = zemouregal == null ? SOFIA_POST : source(new WorldTile(zemouregal));
        if (deathTile == null) deathTile = SOFIA_POST;
        clearPools();
        for (NPC n : new ArrayList<NPC>(battle.npcs())) if (n != zemouregal && n != sofia && !n.isDead() && !n.hasFinished()) battle.remove(n);
        List<Player> participants = new ArrayList<Player>(Native950BossLoot.ranking(battle).keySet());
        if (mode == Mode.STORY) Native950BZemouregalVorkathRewards.story(this, participants);
        else {
            Player winner = participants.isEmpty() ? credited : participants.get(0);
            battle.creditKill(null, winner);
        }
        // 8 Jan 2024: "Fixed an issue where players could join another player's instance once the bosses were already defeated."
        if (battle.session() != null) battle.session().settings().maxPlayers = Math.max(1, battle.session().members().size());
        // "Guard captain Sofia will emerge to the south-east, running into the arena on the tile where Zemouregal was defeated."
        placeSofia(free(deathTile, 1, 3));
    }

    String describe() {
        return "stage=" + stage + " mode=" + mode + " phase=" + phase + " power=" + power + " disrupted=" + disrupted[0] + "," + disrupted[1] + "," + disrupted[2]
                + " eligible=" + eligible.size() + " pools=" + pools.size() + " ballistaPrimed=" + ballistaPrimed + " vorkathGone=" + vorkathGone + " away=" + vorkathAway() + " shotDown=" + (vorkathScript == null ? -1 : vorkathScript.shotDownDamage)
                + " souls=" + (zemouregalScript == null ? 0 : zemouregalScript.souls) + " completions=" + completions
                + " flight=" + (vorkathScript == null ? "NONE" : vorkathScript.flight) + " events=" + String.join(",", events);
    }
}
