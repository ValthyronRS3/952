package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import java.util.*;

/**
 * Kerapac, the bound (BOSSES10, module 146, key {@code kerapac}): the Colosseum gateway in Senntisten (120046 @ 1664,1307),
 * the instanced colosseum (instance structs 45397 normal / 45398 hard; the 128 x 64 map 256..383 x 128..191), its Exit gate
 * (120047), the per-viewer player clones, the hard-mode tears' "Close" option and the re-armed fight after a kill.
 * Wiki: "Kerapac, the bound" 37182367 (Instance information: access Colosseum gateway, grave "Outside the colosseum", 3
 * players, hard mode available, no non-instanced version), "Colosseum gateway" 37182366, dossier
 * {@code temp/bosses10/status/kerapac-dossier.md}. Tag-40 slots: none (kill counts and records use the framework's own).
 */
final class Native950BKerapac implements Native950BossModule {
    static final String KEY = Native950BKerapacMechanics.KEY;
    static final int GATEWAY = 120046, EXIT_GATE = 120047;
    static final WorldTile GATEWAY_TILE = new WorldTile(1664, 1307, 0), OUTSIDE = new WorldTile(1667, 1310, 0);
    /** Beside the east Exit gate (APPROXIMATED; the wiki does not publish an arrival tile). */
    static final WorldTile ARRIVAL = new WorldTile(365, 159, 0), EXIT_GATE_TILE = new WorldTile(367, 156, 0);
    static final Native950BossAreas.Area ARENA = Native950BossAreas.rect(Native950BKerapacEncounter.MIN_X, Native950BKerapacEncounter.MIN_Y,
            Native950BKerapacEncounter.MAX_X + 3, Native950BKerapacEncounter.MAX_Y, 0);
    final Native950BossEntrances.Entrance[] entrances = {
        new Native950BossEntrances.Entrance(GATEWAY, GATEWAY_TILE, new String[]{"Enter", "Join instance", "Rejoin last instance", "Enter (Non combat)"},
            new Native950BossEntrances.Kind[]{Native950BossEntrances.Kind.START_PRIVATE, Native950BossEntrances.Kind.JOIN_PRIVATE,
                Native950BossEntrances.Kind.REJOIN_PRIVATE, null})};
    final Native950BossInstanceSpec spec;
    final Map<Native950BossBattle, Native950BKerapacEncounter> encounters = new IdentityHashMap<Native950BossBattle, Native950BKerapacEncounter>();
    final Map<NPC, Player> cloneOwners = new IdentityHashMap<NPC, Player>();
    final Map<Native950BossInstances.Session, Long> rearms = new IdentityHashMap<Native950BossInstances.Session, Long>();

    Native950BKerapac() {
        spec = Native950BossInstanceSpec.builder(KEY)
            .template(Native950Instances.Template.timed(KEY, new WorldTile(ARRIVAL.getX() - 256, ARRIVAL.getY() - 128, 0),
                Native950Instances.Copy.extended(32, 16, 16, 8, 0, 0, 0, 0, 0)))
            .arrival(ARRIVAL).exit(OUTSIDE).grave(OUTSIDE).maxPlayers(3).timerMaxPlayers(3)
            .hardMode(true, false).practice(false).spawnSpeeds(false).instanceStruct(45397, 45398)
            .onBuilt(this::start).build();
        Native950BKerapacVisuals.registerPreview(this); // ;;nxt boss kerapacfx ... (live visual checks)
    }

    public String key() { return KEY; }
    public int[] npcIds() { return new int[]{28068, 28069, 28070, 28072, 28073, 28074, 28075, 28076}; }
    public int[] objectIds() { return new int[]{GATEWAY, EXIT_GATE}; }

    /** A fresh fight in the session: Kerapac waits over the drain (dossier section 2). */
    Native950BKerapacEncounter start(Native950BossInstances.Session s) {
        Native950BossBattle b = s.open(ARENA, Native950BossRandom.live());
        Native950BKerapacEncounter e = new Native950BKerapacEncounter(this, b);
        encounters.put(b, e);
        b.setState(e);
        b.setScript(e);
        b.setLootPolicy(Native950BKerapacRewards.policy(e));
        // The echoes, tears and player clones have no drop table on the wiki (tear "experience = 0.0").
        for (int id : new int[]{28070, 28072, 28073, 28074, 28075, 28076}) b.setAddRewards(id, Native950BossBattle.AddRewards.NONE);
        e.arm();
        return e;
    }
    Native950BKerapacEncounter encounter(Player p) {
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        return s != null && KEY.equals(s.key()) && s.battle() != null ? encounters.get(s.battle()) : null;
    }
    /** After a kill (loot time) or when everyone has gone, the colosseum is re-armed for the next attempt. */
    void scheduleRearm(Native950BossBattle b) {
        if (b == null || b.session() == null) return;
        long due = Native950BossClock.now() + Native950BKerapacMechanics.A.constant("rearmTicks");
        Long old = rearms.get(b.session());
        if (old == null || old > due) rearms.put(b.session(), due);
    }
    void ownClone(NPC clone, Player owner) { cloneOwners.put(clone, owner); }

    // ------------------------------------------------------------------ gateway, exit

    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || o == null) return false;
        if (o.getId() == EXIT_GATE) return option == 1 && encounter(p) != null && same(Native950BossAreas.sourceOf(Native950BossInstances.of(p).instance(), o), EXIT_GATE_TILE);
        return Native950BossEntrances.accepts(this, entrances, p, o, option);
    }
    /** The Exit gate is a 3x7 wall on the arena rim: stand on the floor tile west of its middle. */
    public WorldTile approach(Player p, WorldObject o, int option) {
        if (o == null || o.getId() != EXIT_GATE || !acceptsObject(p, o, option)) return null;
        return Native950BossInstances.of(p).instance().tileOf(new WorldTile(EXIT_GATE_TILE.getX() - 1, EXIT_GATE_TILE.getY() + 3, 0));
    }
    public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        if (o.getId() == EXIT_GATE) { Native950BossInstances.leave(p); return; }
        if (option == 1) { chooseMode(p); return; }
        // No requirements: "kill count is not needed as a prerequisite to face Kerapac" (no quest, skill or item gate on the wiki).
        Native950BossEntrances.use(this, entrances, p, o, option, spec, null, null);
    }
    /**
     * "Instance System interface for Kerapac opens": DIALOGUE-UI binds it, the 1591 window with hard mode as its box
     * (struct 45397, hard 45398); the Normal/Hard chat menu remains only when the window cannot be shown.
     */
    void chooseMode(Player p) {
        if (Native950Instances.of(p) != null) { p.sendMessage("Leave your current instance before starting a private boss encounter."); return; }
        if (Native950BossInstanceWindow.open(p, spec, null, settings -> Native950BossInstanceUi.start(p, spec, null, settings))) return;
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() { sendOptionsDialogue("Kerapac, the bound", "Normal mode", "Hard mode", "Cancel"); }
            public void run(int face, int component) {
                end();
                if (component != OPTION_1 && component != OPTION_2) return;
                if (Native950Instances.of(p) != null) return;
                Native950BossInstances.Settings settings = new Native950BossInstances.Settings();
                settings.hardMode = component == OPTION_2;
                Native950BossInstances.create(p, spec, settings);
            }
            public void finish() { }
        });
    }
    static boolean same(WorldTile a, WorldTile b) { return a != null && b != null && a.getX() == b.getX() && a.getY() == b.getY() && a.getPlane() == b.getPlane(); }

    // ------------------------------------------------------------------ NPCs: clones, tears, non-combat echoes

    public boolean visible(Player viewer, NPC n) {
        Player owner = cloneOwners.get(n);
        return owner == null || owner == viewer;
    }
    public boolean handlesNpc(Player p, NPC n, int option) {
        Native950BKerapacEncounter e = encounter(p);
        if (e == null || n == null || Native950BossBattle.of(n) != e.battle) return false;
        if (option == 1 && cloneOwners.get(n) == p) return true;                       // "Enter time thread"
        if (option == 2 && n.getId() == Native950BKerapacEncounter.TEAR && e.battle.fight(n) != null) return true; // hard-mode "Close"
        return false;
    }
    public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        Native950BKerapacEncounter e = encounter(p);
        if (option == 1) { if (e.threads != null) e.threads.enter(p, n); return; }
        String refusal = e.battle.combatOwner().attack(p, n);
        if (refusal != null) p.sendMessage(refusal);
    }
    public String attackRefusal(Player p, NPC n) {
        if (n == null) return null;
        Native950BossBattle b = Native950BossBattle.of(n);
        if (b == null || encounters.get(b) == null) return null;
        if (b.fight(n) == null) return "You can't attack that.";
        return null;
    }

    // ------------------------------------------------------------------ death, lifecycle

    public WorldTile graveTile(Player p) { return encounter(p) == null ? null : new WorldTile(OUTSIDE); }
    public void onLogout(Player p) { Native950BKerapacEncounter e = encounter(p); if (e != null) e.forget(p); }
    public void worldTick() {
        encounters.keySet().removeIf(Native950BossBattle::closed);
        cloneOwners.keySet().removeIf(n -> n.hasFinished() || Native950BossBattle.of(n) == null);
        long now = Native950BossClock.now();
        for (Map.Entry<Native950BossInstances.Session, Long> r : new ArrayList<Map.Entry<Native950BossInstances.Session, Long>>(rearms.entrySet())) {
            if (r.getValue() > now) continue;
            rearms.remove(r.getKey());
            Native950BossInstances.Session s = r.getKey();
            if (s.expired() || s.instance().released()) continue;
            start(s);
        }
    }
    public void worldCleared() { encounters.clear(); cloneOwners.clear(); rearms.clear(); }
    public WorldTile portalDestination() { return new WorldTile(OUTSIDE); }
    public WorldTile devTile() { return new WorldTile(OUTSIDE); }
    public String describe(Player p) { Native950BKerapacEncounter e = encounter(p); return e == null ? "no Kerapac encounter" : e.describe(); }
    public void verifyCacheBindings() {
        Native950QuestPinFile.verify(Native950BossDataTable.path(KEY, "pins.properties"));
        Native950BossProfiles.verify(KEY);
        Native950BossPresentation.verify(KEY);
        Native950BKerapacVisuals.verify();
        Native950BossEntrances.verify(entrances);
        if (!Native950BossAreas.floorFree(new WorldTile(Native950BKerapacEncounter.LANDING[0], Native950BKerapacEncounter.LANDING[1], 0), 3))
            throw new IllegalStateException("Kerapac landing zone blocked");
        if (!Native950BossAreas.floorFree(ARRIVAL, 1)) throw new IllegalStateException("Kerapac arrival blocked");
        Native950BKerapacRewards.TABLES.size();
    }
}
