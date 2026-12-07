package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import java.util.*;

/**
 * BOSSES10 amascut: the Amascut controller (boss NPC script + battle script). Phase 1/3 attack rotation (Strategies
 * "Attack Rotation (per phase)"), transitions, the scarab summons, and the routing of arena objects and NPC options.
 * Phases 2/4 live in {@link Native950BAmascutPrisons}, phases 5-7 in {@link Native950BAmascutFinale}.
 */
final class Native950BAmascutEncounter implements Native950BossEncounter, Native950BossBattle.Script {
    static final WorldTile HOME = new WorldTile(2270, 1931, 0);            // centre of the arena interior x2245-2297 y1922-1943
    static final int MELEE = Native950CombatStyles.MELEE, RANGED = Native950CombatStyles.RANGED, MAGIC = Native950CombatStyles.MAGIC;
    static final int TRI = 0, SCARAB = 1, CRUSH = 2, TRIPLE = 3;
    static final String[] INTRO = {"Destruction. Annihilation. My vision for this world.", "How close it came to becoming a reality.",
        "Picture the heroes who would have risen against me.", "The challenges would they have overcome.", "And the rewards would they have reaped.",
        "Who among you is worthy of facing a goddess?", "Show me..."};

    final Native950BAmascut owner;
    final Native950BossBattle battle;
    /** 0 = normal mode, else the enrage percent. */
    final int enrage;
    final Native950BAmascutPrisons prisons;
    final Native950BAmascutFinale finale;
    /** BOSSAUTH zamorak: buff-bar entries and the normal-mode Divine Protection rules. */
    final Native950BAmascutStatus status;
    final List<Native950BAmascutAdd> adds = new ArrayList<>();
    final List<WorldTile> cracks = new ArrayList<>();
    /** Divine Protection: the one safe death per instance in normal mode (usernames that used it). */
    final Set<String> resurrected = new HashSet<>();
    /** Explosive scarab held by a player (phase 4/5/7) and the tick it explodes. */
    final Map<Player, Long> held = new IdentityHashMap<>();
    /** Phase-7 provoke record (Threat.provokeRequested is consumed in selectTarget). */
    Player lastProvoker; long lastProvokeTick = -1;

    NPC npc;
    Native950BossFight fight;
    int phase, epoch;
    boolean complete, transition, introduced;
    long phaseStart, busyUntil, introAt = -1;
    int style = MAGIC, styleCount, unitCount, special;
    Player tank;
    final Map<Player, Integer> tankTicks = new IdentityHashMap<>();
    Native950BossObjects.Handle chest;
    NPC kneeling;
    /** The last 200 boss actions ("auto:2", "swipes:2>0", "special:tri") for acceptance checks and ;;nxt describe. */
    final List<String> history = new ArrayList<>();
    void log(String action) { history.add(action); if (history.size() > 200) history.remove(0); }

    Native950BAmascutEncounter(Native950BAmascut owner, Native950BossBattle battle, int enrage) {
        this.owner = owner; this.battle = battle; this.enrage = enrage;
        this.prisons = new Native950BAmascutPrisons(this);
        this.finale = new Native950BAmascutFinale(this);
        this.status = new Native950BAmascutStatus(this);
    }

    // ------------------------------------------------------------------ geometry
    WorldTile tile(WorldTile source) { return battle.tile(source); }
    WorldTile tile(int x, int y) { return battle.tile(new WorldTile(x, y, 0)); }
    WorldTile source(WorldTile t) { return battle.instance() == null ? new WorldTile(t) : Native950BossAreas.sourceOf(battle.instance(), t); }
    boolean inMain(WorldTile t) { WorldTile s = t == null ? null : source(t); return s != null && Native950BAmascut.MAIN.contains(s); }
    boolean inThrone(WorldTile t) { WorldTile s = t == null ? null : source(t); return s != null && Native950BAmascut.THRONE.contains(s); }
    static int distance(WorldTile a, WorldTile b) { return a == null || b == null || a.getPlane() != b.getPlane() ? Integer.MAX_VALUE : Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getY() - b.getY())); }
    long now() { return Native950BossClock.now(); }
    int c(String name) { return Native950BAmascutData.constant(name); }
    boolean live() { return !complete && !battle.closed(); }

    /** Alive members inside the instance and the arena (all rooms). */
    List<Player> players() {
        List<Player> ps = new ArrayList<>();
        Collection<Player> members = battle.session() == null ? battle.roster().members() : battle.session().members();
        for (Player p : members)
            if (p != null && !p.isDead() && !p.hasFinished() && battle.arena().contains(p) && (battle.instance() == null || Native950Instances.of(p) == battle.instance())) ps.add(p);
        return ps;
    }
    /** Players in the room Amascut is in (the main arena, or the throne room in phase 7). */
    List<Player> fighters() {
        List<Player> ps = new ArrayList<>();
        for (Player p : players()) if (phase == 7 ? inThrone(p) : inMain(p)) ps.add(p);
        return ps;
    }

    // ------------------------------------------------------------------ damage helpers
    /** Enrage multiplier and, in enrage mode, the Corruption stacks of the victim. */
    double damageScale(Player p) {
        if (status.immune(p)) return 0;   // BOSSAUTH zamorak: Recently Resurrected "Immunity to damage"
        double s = Native950BAmascutData.enrageDamage(enrage);
        if (enrage > 0 && p != null) s *= 1D + Native950BossStatus.stacks(p, "amascut-corruption") * Native950BAmascutData.value("corruptionPercent", enrage) / 100D;
        return s;
    }
    Native950BossAttack scaled(String name, Player victim) {
        Native950BossAttack.Builder b = Native950BAmascutData.builder(name, damageScale(victim));
        if (phase == 7) b.onLand(l -> { if (l.result() != null && l.result().applied()) finale.dealt(l.result().lifePoints()); });   // Healing in Strength
        return b.build();
    }
    void hazard(Player p, String name) { if (p != null) battle.hazardHit(p, scaled(name, p)); }
    void corrupt(Player p) {
        if (enrage <= 0 || p == null) return;
        Native950BossStatus.Effect fx = Native950BossStatus.apply(p, "amascut-corruption", 1, c("corruptionTicks"),
            new Native950BossStatus.Spec().maxStacks(c("corruptionMaxStacks")).refreshOnStack(true));
        if (fx == null) return;
    }
    /** Sets a battle NPC's life points without credit (spawn at half, regeneration); damage goes through its own script. */
    void setLifePoints(Native950BossFight f, int lp) {
        int cur = f.lifePoints();
        if (lp > cur) f.heal(lp - cur);
        else if (lp < cur && fight != null) fight.damageNpc(f.npc(), cur - lp, Hit.HitLook.REGULAR_DAMAGE);
    }

    // ------------------------------------------------------------------ lifecycle
    void initialise() { npc = battle.spawn(Native950BAmascut.AMASCUT, HOME, this); }

    public void attached(Native950BossFight f) {
        fight = f; npc = f.npc();
        f.setRespawn(Native950BossFight.Respawn.NEVER);
        f.setDefences(Native950BossDefences.builder().stunImmune(true).bindImmune(true).poisonImmune(true).build());
        if (enrage > 0)
            f.setProfile(Native950BossProfiles.derive(Native950BAmascut.KEY, Native950BAmascut.AMASCUT,
                new Native950BossProfiles.Scale().lifePoints(Native950BAmascutData.value("start", enrage))), false);
        f.setNextAttack(1);
    }

    public boolean wantsIdleTicks(Native950BossFight f) { return true; }
    public boolean aggressive(Native950BossFight f) { return false; }
    public boolean move(Native950BossFight f) { return true; }              // "Amascut is stationary in the centre of the arena"
    public boolean provokable(Native950BossFight f, Player p) { return true; }

    public String attackRequested(Native950BossFight f, Player p) {
        if (complete) return "Amascut, the Devourer has been defeated.";
        if (phase == 7 && finale.carapace) {
            if (throwScarab(p, null)) return "The explosive scarab cracks open the carapace.";
            Native950GatheringPopups.centre(p, "<col=ff0000>The Amascut, the Devourer is protected by a rough carapace.</col>", false);   // BOSSAUTH zamorak: transcript pop-up (sic)
            return "The Amascut, the Devourer is protected by a rough carapace.";
        }
        return null;
    }

    public Player selectTarget(Native950BossFight f, List<Player> eligible, Player current, Native950BossFight.Threat threat) {
        List<Player> ps = new ArrayList<>(eligible);
        ps.retainAll(fighters());
        for (Player p : ps) if (threat.provokeRequested(p)) { lastProvoker = p; lastProvokeTick = now(); if (phase != 7) tank = p; }
        if (phase == 6 && finale.pathwalker != null && ps.contains(finale.pathwalker)) return finale.pathwalker;
        if (tank != null && ps.contains(tank)) return tank;
        if (phase == 0) return null;
        tank = f.nearest(ps);
        return tank;
    }

    Player target() {
        Player t = fight.target();
        if (t != null && fighters().contains(t)) return t;
        List<Player> ps = fighters();
        if (tank != null && ps.contains(tank)) return tank;
        tank = fight.nearest(ps);
        fight.setTarget(tank);
        return tank;
    }

    /** Wakes on the first player within ten squares or on the first damage. */
    void begin(Player first) {
        if (phase != 0) return;
        phase = 1; battle.setPhase(1); phaseStart = now(); tank = first;
        Native950BossHud.track(battle, npc, 51839);
        Native950BossHud.enrage(battle, enrage);
        Native950BossHud.phase(battle, 0);
        fight.setTarget(first); fight.aggress(first); battle.startClock();
        style = MAGIC; styleCount = 0; unitCount = 0; special = TRI;
        fight.setNextAttack(2);
        if (enrage >= 2000) for (Player p : players()) {                    // Lone Soul (LIMIT: Heal Other/Heal Group/Intercept are not native)
            Native950BossStatus.apply(p, "amascut-lone-soul", 1, 100000, new Native950BossStatus.Spec());
            p.sendMessage("<col=50c332>" + Native950BAmascutStatus.LONE_SOUL + "</col>");   // BOSSAUTH zamorak: Transcript:Lone Soul
        }
    }

    public boolean tick(Native950BossFight f) {
        if (!live()) return false;
        if (phase == 0) {
            for (Player p : fighters()) if (f.distance(p) >= 0 && f.distance(p) <= c("wakeRange")) { begin(p); break; }
            return false;
        }
        Player t = target();
        if (t != null) tankTicks.merge(t, 1, Integer::sum);
        if (transition || now() < busyUntil || now() < f.nextAttackTick()) return false;
        switch (phase) {
            case 1: case 3: rotation(); break;
            case 5: finale.p5Attack(); break;
            case 6: finale.p6Attack(); break;
            case 7: finale.p7Attack(); break;
            default: break;
        }
        return false;
    }

    // ------------------------------------------------------------------ phases 1 and 3
    void rotation() {
        Player t = target();
        if (t == null) { fight.setNextAttack(1); return; }
        if (fight.distance(t) > c("dragRange") || !fight.lineOfSight(t, 64)) { stunDrag(); return; }
        if (unitCount >= 3) { unitCount = 0; special(t); return; }
        if (styleCount >= 3) { swipes(t); unitCount++; fight.setNextAttack(c("autoSpeed")); return; }
        auto(t, style);
        styleCount++; unitCount++;
        fight.setNextAttack(c("autoSpeed"));
    }

    /** Magic: "green orbs ... striking every player"; melee: target + anyone within three tiles, ricochet ranged within ten. */
    void auto(Player t, int s) {
        log("auto:" + s);
        corrupt(t);
        if (s == MAGIC) {
            // BOSSES10-VIS: the left-hand throw (36862 releases at cycle ~54) and one orb per player landing on the damage tick.
            Native950BAmascutVisuals.animate(fight, "boss.auto.magic");
            int ticks = Native950BAmascutData.A.telegraphTicks("Magic orb");
            List<Player> victims = fighters();
            for (Player p : victims) {
                Native950BAmascutVisuals.projectile(fight, p, "boss.auto.magic.proj", ticks, ORB_RELEASE, 90, 30);
                fight.hitLater(p, scaled("Magic orb", p), ticks);
            }
            impact(victims, "boss.auto.magic.impact", ticks);
            return;
        }
        Native950BAmascutVisuals.animate(fight, "boss.auto.melee");                          // BOSSES10-VIS: the right-hand swipe
        fight.face(t);
        Set<Player> hit = new HashSet<>();
        fight.hit(t, scaled("Melee swipe", t)); hit.add(t);
        for (Player p : fighters()) if (!hit.contains(p) && distance(p, t) <= c("meleeSplash")) { fight.hit(p, scaled("Melee swipe", p)); hit.add(p); }
        int spike = Native950BAmascutData.A.telegraphTicks("Ricochet spike");
        for (Player p : fighters()) if (!hit.contains(p) && distance(p, t) <= c("ricochetRange")) {
            Native950BAmascutVisuals.projectile(new WorldTile(t), new WorldTile(p), "boss.ricochet.proj", spike, 0, 30, 30);   // "indicated by a green spike"
            fight.hitLater(p, scaled("Ricochet spike", p), spike);
        }
    }

    /** BOSSES10-VIS: the magic auto's release frame (36862 plays the orb sound 58629 at cycle 54) as the projectile launch delay. */
    static final int ORB_RELEASE = 45;
    /** BOSSES10-VIS: tri-colour and crushing-soul orbs fly for two ticks before their hit. */
    static final int ORB_FLIGHT = 2;

    /** BOSSES10-VIS: an impact graphic on each victim still in the fight on the landing tick (the hit is the attack's own). */
    void impact(Collection<Player> victims, String role, int ticks) {
        if (Native950BAmascutVisuals.id(role) < 0 || victims.isEmpty()) return;
        List<Player> vs = new ArrayList<>(victims);
        int ep = epoch;
        battle.after(ticks, "Amascut impact", b -> {
            if (ep != epoch || !live()) return;
            for (Player p : vs) if (!p.isDead() && fighters().contains(p)) Native950BAmascutVisuals.graphic(fight, p, role);
        });
    }

    Native950BossAttack swipe(int s, Player t) {
        Native950BossAttack base = scaled("Rapid swipe", t);
        Native950BossAttack.Type type = s == MAGIC ? Native950BossAttack.Type.MAGIC : s == RANGED ? Native950BossAttack.Type.RANGED : Native950BossAttack.Type.MELEE;
        return Native950BossAttack.of(type).name("Rapid swipe").range(base.minLifePoints(), base.maxLifePoints()).build();
    }

    /**
     * Rapid swipes: two hits of the current style, then the previous and the next style together; "if the tank has the opposite
     * prayer on for the first attack ... Amascut will stay on the same basic attack type".
     */
    void swipes(Player t) {
        int from = style, to = style == MAGIC ? MELEE : MAGIC;
        boolean stay = Native950CombatPrayer.protecting(t, to);
        int second = stay ? from : to;
        log("swipes:" + from + ">" + second);
        corrupt(t);
        // BOSSES10-VIS: 36864's hit sounds fall at cycles 24 and 52 (the first set, one slash each) and 102 (the second set,
        // "Both of these hit at the same time"), so the four hits land 1, 2 and 3 ticks after the swipe starts.
        Native950BAmascutVisuals.animate(fight, "boss.swipes");
        int ep = epoch;
        swipeHits(1, ep, t, from, -1);
        swipeHits(2, ep, t, from, -1);
        swipeHits(3, ep, t, from, second);
        style = second;
        styleCount = 0;
    }
    private void swipeHits(int at, int ep, Player t, int first, int second) {
        battle.after(at, "Amascut rapid swipes", b -> {
            if (ep != epoch || !live() || !fighters().contains(t)) return;
            fight.hit(t, swipe(first, t));
            if (second >= 0) fight.hit(t, swipe(second, t));
        });
    }

    void special(Player t) {
        if (phase == 3 && enrage > 0) finale.shockwaves(false);               // EM: "Every time Amascut uses a special attack, she will use four sets of Devourer's Shockwaves"
        int s = special;
        special = (special + 1) % 4;
        log("special:" + (s == TRI ? "tri" : s == SCARAB ? "scarab" : s == CRUSH ? "crush" : "triple"));
        switch (s) {
            case TRI: triColour(t); break;
            case SCARAB: scarabs(); break;
            case CRUSH: crushingSoul(t); break;
            default: tripleAttack(t); break;
        }
    }

    /** "Grovel" magic/melee/ranged, "Weak" ranged/magic/melee, "Pathetic" melee/ranged/magic; two ticks apart. */
    void triColour(Player t) {
        int pick = battle.random().between(0, 2);
        String[] lines = {"Grovel", "Weak", "Pathetic"};
        int[][] orders = {{MAGIC, MELEE, RANGED}, {RANGED, MAGIC, MELEE}, {MELEE, RANGED, MAGIC}};
        Native950BAmascutVoice.amascut(this, lines[pick]);   // BOSSAUTH zamorak: + voice (transcript)
        Native950BAmascutVisuals.animate(fight, "boss.tri");                                // BOSSES10-VIS: 36865, hit sounds at 4.5/6.5/8.5 ticks
        int ep = epoch, first = Native950BAmascutData.A.telegraphTicks("Tri-colour orb"), gap = c("triGap");
        for (int i = 0; i < 3; i++) {
            final int s = orders[pick][i];
            final String colour = s == MAGIC ? "magic" : s == RANGED ? "ranged" : "melee";
            battle.after(first + i * gap - ORB_FLIGHT, "Amascut tri-colour orb launch", b -> {   // BOSSES10-VIS: the orb flies for two ticks
                if (ep != epoch || !live()) return;
                Player victim = target();
                if (victim != null) Native950BAmascutVisuals.projectile(fight, victim, "boss.tri.proj." + colour, ORB_FLIGHT, 0, 110, 30);
            });
            battle.after(first + i * gap, "Amascut tri-colour orb", b -> {
                if (ep != epoch || !live()) return;
                Player victim = target();
                if (victim == null) return;
                Native950BossAttack.Type type = s == MAGIC ? Native950BossAttack.Type.MAGIC : s == RANGED ? Native950BossAttack.Type.RANGED : Native950BossAttack.Type.MELEE;
                Native950BossAttack base = scaled("Tri-colour orb", victim);
                Native950BossAttack.Builder a = Native950BossAttack.of(type).name("Tri-colour orb").range(base.minLifePoints(), base.maxLifePoints()).prayer(base.prayer());
                if (enrage >= 500) a.onLand(l -> { if (!Native950CombatPrayer.protecting(l.target(), s)) fight.stun(l.target(), 3); }); // "Beginning at 500% enrage, praying incorrectly will stun the player"
                fight.hit(victim, a.build());
                Native950BAmascutVisuals.graphic(fight, victim, "boss.tri.impact." + colour);     // BOSSES10-VIS
            });
        }
        fight.setNextAttack(Native950BAmascutData.A.cooldownTicks("Tri-colour orb"));
    }

    /** "Tear them apart": cracks that spawn volatile scarabs unless a player stands within the crack's 3x3. */
    void scarabs() {
        Native950BAmascutVoice.amascut(this, "Tear them apart");
        Native950BAmascutVisuals.animate(fight, "boss.scarab");                             // BOSSES10-VIS (crack graphic: UNBOUND)
        int count = Native950BAmascutData.value("scarabsPerPlayer", enrage) * Math.max(1, fighters().size());
        List<WorldTile> free = new ArrayList<>();
        for (int x = 2246; x <= 2296; x++) for (int y = 1923; y <= 1942; y++) {
            if (x >= HOME.getX() - 1 && x <= HOME.getX() + 3 && y >= HOME.getY() - 1 && y <= HOME.getY() + 3) continue;
            free.add(new WorldTile(x, y, 0));
        }
        int ep = epoch, spawnPhase = phase;
        List<WorldTile> mine = new ArrayList<>();
        for (int i = 0; i < count && !free.isEmpty(); i++) {
            WorldTile c = free.remove(battle.random().between(0, free.size() - 1));
            mine.add(c); cracks.add(c);
        }
        battle.after(5, "Amascut scarab cracks", b -> {
            for (WorldTile c : mine) {
                if (!cracks.remove(c)) continue;                                  // stood on, or cleared by a phase change
                if (ep != epoch || phase != spawnPhase || !live()) continue;
                spawnAdd(Native950BAmascutAdd.Kind.VOLATILE, c, -1);
            }
        });
        fight.setNextAttack(Native950BAmascutData.A.cooldownTicks("Magic orb") * 2);
    }

    /** "Bend the knee": the main target and anyone within its 3x3 share the damage. */
    void crushingSoul(Player t) {
        Native950BAmascutVoice.amascut(this, "Bend the knee");
        Native950BAmascutVisuals.animate(fight, "boss.crush");                              // BOSSES10-VIS: 36866, first impact at cycle 130
        int ep = epoch, land = Native950BAmascutData.A.telegraphTicks("Crushing soul");
        battle.after(Math.max(0, land - ORB_FLIGHT), "Amascut crushing soul launch", b -> {     // "a green ... projectile down onto her main target"
            if (ep == epoch && live() && !t.isDead() && fighters().contains(t))
                Native950BAmascutVisuals.projectile(fight, t, "boss.crush.proj", Math.min(ORB_FLIGHT, Math.max(1, land)), 0, 127, 0);
        });
        battle.after(land, "Amascut crushing soul", b -> {
            if (ep != epoch || !live() || t.isDead()) return;
            List<Player> victims = new ArrayList<>();
            for (Player p : fighters()) if (distance(p, t) <= 1) victims.add(p);
            if (!victims.contains(t) && fighters().contains(t)) victims.add(t);
            if (victims.isEmpty()) return;
            for (Player p : victims) Native950BAmascutVisuals.graphic(fight, p, "boss.crush.impact");   // BOSSES10-VIS
            for (Player p : victims) {
                Native950BossAttack.Builder a = Native950BAmascutData.builder("Crushing soul", damageScale(p) / victims.size());
                if (enrage >= 4000) a.bypass(Native950BossAttack.Bypass.IMMORTALITY);   // "Crushing Soul will ignore Immortality at 4,000% enrage"
                fight.hit(p, a.build());
            }
        });
        fight.setNextAttack(Native950BAmascutData.A.cooldownTicks("Crushing soul"));
    }

    void tripleAttack(Player t) {
        int s = battle.random().between(0, 2);
        int[] styles = {MELEE, RANGED, MAGIC};
        String[] lines = {"All strength withers", "I will not suffer this", "Your soul is WEAK"};
        Native950BAmascutVoice.amascut(this, lines[s]);
        // BOSSES10-VIS: 36867 plays its three identical hit sounds at cycles 133/194/256 (4.4, 6.5, 8.5 ticks), so the three
        // hits land two ticks apart (triGap) from the telegraph instead of on consecutive ticks.
        Native950BAmascutVisuals.animate(fight, "boss.triple");
        int ep = epoch, delay = Native950BAmascutData.A.telegraphTicks("Triple attack"), gap = c("triGap");
        for (int i = 0; i < 3; i++) battle.after(delay + i * gap, "Amascut triple attack", b -> {
            if (ep != epoch || !live()) return;
            Player victim = target();
            if (victim == null) return;
            Native950BossAttack base = scaled("Triple attack", victim);
            Native950BossAttack.Type type = styles[s] == MAGIC ? Native950BossAttack.Type.MAGIC : styles[s] == RANGED ? Native950BossAttack.Type.RANGED : Native950BossAttack.Type.MELEE;
            fight.hit(victim, Native950BossAttack.of(type).name("Triple attack").range(base.minLifePoints(), base.maxLifePoints()).prayer(base.prayer()).build());
        });
        fight.setNextAttack(Native950BAmascutData.A.cooldownTicks("Triple attack"));
    }

    /** "You dare turn your back on me?": the team is dragged in front of her, stunned for 5 seconds and hit rapidly; she skips an auto. */
    void stunDrag() {
        log("drag");
        Native950BAmascutVoice.amascut(this, "You dare turn your back on me?");
        // BOSSES10-VIS: the dragged team only has her in view once it stands in front of her, so the sequence starts the next
        // tick, with the first of the rapid hits.
        int ep = epoch;
        battle.after(1, "Amascut stun drag", b -> { if (ep == epoch && live()) Native950BAmascutVisuals.animate(fight, "boss.drag"); });
        int i = 0;
        for (Player p : fighters()) {
            WorldTile front = tile(HOME.getX() + (i++ % 3), HOME.getY() - 2);
            fight.relocate(p, front, Native950BossFight.Relocate.TELEPORT);
            fight.stun(p, c("dragStun"));
            p.sendMessage("<col=eb2f2f>The strength of the grip holds you in place.</col>");   // BOSSAUTH zamorak: transcript colour + warning pop-up
            Native950GatheringPopups.centre(p, "The strength of the grip holds you in place.", true);
            for (int h = 0; h < 4; h++) fight.hitLater(p, scaled("Stun drag", p), 1 + h);
        }
        fight.setNextAttack(c("autoSpeed"));
    }

    // ------------------------------------------------------------------ damage taken and phase caps
    int cap() {
        switch (phase) {
            case 0: case 1: return Native950BAmascutData.value("cap1", enrage);
            case 2: return Native950BAmascutData.value("cap2", enrage);
            case 3: return Native950BAmascutData.value("cap3", enrage);
            case 4: return Native950BAmascutData.value("cap4", enrage);
            case 5: return finale.p5Cap();
            case 6: return Native950BAmascutData.value("cap6", enrage);
            default: return 0;
        }
    }

    public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
        if (complete || transition || now() < immuneUntil) { hit.setLifePoints(0); return; }
        if (hit.source() != null) hit.setLifePoints(hit.lifePoints() * status.output(hit.source()));   // BOSSAUTH zamorak: Resurrection Sickness
        if (phase == 0 && hit.source() != null) begin(hit.source());
        if ((phase == 2 || phase == 4) && !prisons.staggered()) { hit.setLifePoints(0); return; }   // "Amascut will become immune to damage and begin channelling"
        if (phase == 6 && !finale.p6Damageable(hit)) { hit.setLifePoints(0); return; }
        if (phase == 7) finale.p7Incoming(hit);
        int floor = cap();
        double lp = hit.lifePoints();
        if (f.lifePoints() - lp <= floor) {
            lp = Math.max(0, f.lifePoints() - floor);
            hit.setLifePoints(lp);
            if (floor > 0 || phase < 5) capReached();
        }
    }

    public int lethal(Native950BossFight f, Native950BossFight.Incoming hit) {
        if ((phase == 5 && enrage == 0 && finale.p5Cap() == 0) || phase == 7) return 0;    // the killing blow
        return Math.max(1, cap());
    }

    void capReached() {
        switch (phase) {
            case 1: toPrisons(2); break;
            case 3: toPrisons(4); break;
            case 2: case 4: prisons.capReached(); break;
            case 5: finale.p5CapReached(); break;
            case 6: finale.p6CapReached(); break;
            default: break;
        }
    }

    /** "ENOUGH!" then "Bring forth Crondis and Apmeken" / "Scabaras...Het...Bear witness!". */
    void toPrisons(int next) {
        if (transition) return;
        transition = true; epoch++;
        log("enough:" + (now() - phaseStart));
        Native950BAmascutVoice.amascut(this, "ENOUGH!");
        int previous = phase;
        clearCracks();
        if (previous == 1) for (Native950BAmascutAdd a : new ArrayList<>(adds)) if (a.kind == Native950BAmascutAdd.Kind.VOLATILE) removeAdd(a);   // P1 scarabs vanish
        battle.after(2, "Amascut channel", b -> {
            if (!live()) return;
            phase = next; battle.setPhase(next); phaseStart = now(); transition = false;
            Native950BossHud.phase(battle, next - 1);
            Native950BAmascutVoice.amascut(this, next == 2 ? "Bring forth Crondis and Apmeken" : "Scabaras...Het...Bear witness!");
            Native950BAmascutVisuals.animate(fight, "boss.channel");                        // BOSSES10-VIS: "begin channelling"
            prisons.begin(next);
        });
    }

    /** After the second bau is restored: phase 3 (resumes the rotation) or phase 5. */
    void afterPrisons() {
        int next = phase == 2 ? 3 : 5;
        epoch++;
        prisons.end();
        phase = next; battle.setPhase(next); phaseStart = now();
        Native950BossHud.phase(battle, next - 1);
        immuneUntil = now() + 1;                                              // "immune to all incoming damage for 1 tick"
        // "she will begin with her previous auto-attack rotation. However, she will still use three auto-attacks before using a
        // special attack. ... The same special attack order is repeated for this phase."
        if (next == 3) { unitCount = 0; special = TRI; fight.setNextAttack(2); return; }
        finale.beginP5();
    }
    long immuneUntil = -1;

    public void tick(Native950BossBattle b) {
        if (fight == null || battle.closed()) return;
        status.tick();   // BOSSAUTH zamorak: Divine Protection, revive timers, status-effect icons
        long now = now();
        if (!introduced && !players().isEmpty()) { introduced = true; introAt = now; }
        if (introAt >= 0) {
            int line = (int) ((now - introAt) / 3);
            if ((now - introAt) % 3 == 0 && line < INTRO.length && !complete) Native950BAmascutVoice.amascut(this, INTRO[line]);
            if (line >= INTRO.length) introAt = -1;
        }
        if (!pendingProtection.isEmpty()) for (Player p : players()) if (pendingProtection.remove(p.getUsername())) resurrected.add(p.getUsername());
        if (complete) { finale.afterKill(); return; }
        // cracks: "Standing within a 3x3 area of the crack prevents the scarab from spawning" (one tick is enough)
        if (!cracks.isEmpty()) for (Player p : fighters()) cracks.removeIf(c -> distance(source(p), c) <= 1);
        heldScarabs();
        if ((phase == 1 || phase == 3) && !transition && now - phaseStart >= c("phaseTicks")) toPrisons(phase + 1);   // forced phase after 160 ticks
        if (phase == 2 || phase == 4) prisons.tick();
        if (phase >= 5) finale.tick();
    }

    // ------------------------------------------------------------------ adds
    Native950BAmascutAdd spawnAdd(Native950BAmascutAdd.Kind kind, WorldTile source, int prison) {
        Native950BAmascutAdd a = new Native950BAmascutAdd(this, kind, prison);
        adds.add(a);
        a.npc = battle.spawn(Native950BAmascutAdd.npcId(kind), source, a);
        return a;
    }
    void removeAdd(Native950BAmascutAdd a) {
        adds.remove(a);
        a.dead = true;
        if (a.npc != null && Native950BossBattle.of(a.npc) == battle) battle.remove(a.npc);
    }
    void addDied(Native950BAmascutAdd a, Player credited) {
        adds.remove(a);
        prisons.addDied(a);
        finale.addDied(a);
    }
    List<Native950BAmascutAdd> adds(Native950BAmascutAdd.Kind kind) {
        List<Native950BAmascutAdd> out = new ArrayList<>();
        for (Native950BAmascutAdd a : adds) if (a.kind == kind && !a.dead) out.add(a);
        return out;
    }
    void clearCracks() { cracks.clear(); }

    void explode(Native950BAmascutAdd a, String attack) {
        if (a.dead) return;
        boolean prisonScarab = a.prison >= 0;
        removeAdd(a);
        List<Player> victims = prisonScarab ? prisons.inside(a.prison) : fighters();
        for (Player p : victims) {
            Native950BossAttack.Builder hit = Native950BAmascutData.builder(attack, damageScale(p));
            if (enrage >= 4000 && phase == 5) hit.interactions(Native950PlayerDefensives.Interaction.RESONANCE_NONE);   // "the explosive scarabs pierce through barricade"
            battle.hazardHit(p, hit.build());
        }
    }

    /** "Once killed, rather than disappear the scarabs will instead flip over, allowing players to grab them." */
    void subdue(Native950BAmascutAdd a) {
        a.subdued = true;
        Native950BAmascutVisuals.animate(a.fight, "scarab.flip");                           // BOSSES10-VIS: "the scarabs will instead flip over"
        a.fuseAt = now() + Native950BAmascutData.A.telegraphTicks("Explosive scarab explosion");
        if (a.fight != null) a.fight.setUntargetable(false);
    }

    boolean grab(Player p, Native950BAmascutAdd a) {
        if (a == null || !a.subdued || a.dead || held.containsKey(p)) return false;
        long fuse = a.fuseAt;
        removeAdd(a);
        held.put(p, fuse);
        return true;
    }

    /** Throws a held scarab at a carapace target (null = Amascut in phase 7). */
    boolean throwScarab(Player p, Native950BAmascutAdd target) {
        if (!held.containsKey(p)) return false;
        held.remove(p);
        // BOSSAUTH zamorak: the transcript's pop-up ({{Pop-up|...|colour=#00FF00}}); the chat line is the attack refusal the caller
        // returns (master printed it twice: here and as the refusal).
        Native950GatheringPopups.centre(p, "<col=00ff00>The explosive scarab cracks open the carapace.</col>", false);
        if (target == null) finale.scarabOnAmascut();
        else {
            target.carapace = false;
            if (enrage >= 4000 && target.kind == Native950BAmascutAdd.Kind.CHAIN) target.carapaceBackAt = now() + c("scarabCarapace4000");
        }
        return true;
    }

    void heldScarabs() {
        for (Map.Entry<Player, Long> h : new ArrayList<>(held.entrySet())) {
            Player p = h.getKey();
            if (p.isDead() || p.hasFinished() || !players().contains(p)) { held.remove(p); continue; }
            if (now() < h.getValue()) continue;
            held.remove(p);
            List<Player> victims = prisons.inPrison(p) >= 0 ? prisons.inside(prisons.inPrison(p)) : fighters();
            if (inMain(p) && !Native950BAmascut.MAIN.contains(source(p))) victims = Collections.emptyList();
            for (Player q : victims) battle.hazardHit(q, Native950BAmascutData.attack("Explosive scarab explosion", damageScale(q)));
        }
    }

    // ------------------------------------------------------------------ player-facing routing
    boolean ownsObject(Player p, WorldObject o, int op) {
        if (op != 1) return false;
        if (o.getId() == Native950BAmascut.ARENA_CHEST) return chest != null && chest.live() && same(o, chest.object());
        if (complete) return false;
        return prisons.ownsObject(p, o) || finale.ownsObject(p, o);
    }
    void useObject(Player p, WorldObject o, int op) {
        if (o.getId() == Native950BAmascut.ARENA_CHEST) { Native950BAmascutRewards.search(p); return; }
        if (prisons.ownsObject(p, o)) prisons.useObject(p, o);
        else finale.useObject(p, o);
    }
    boolean ownsNpc(Player p, NPC n, int op) {
        if (n == kneeling) return op == 1 || op == 3;
        if (n.getId() == Native950BAmascut.EXPLOSIVE_SCARAB) { for (Native950BAmascutAdd a : adds) if (a.npc == n) return op == 1 && a.subdued; return false; }
        return op == 1 && (prisons.ownsNpc(p, n) || finale.ownsNpc(p, n));
    }
    void interactNpc(Player p, NPC n, int op) {
        if (n == kneeling) { if (op == 3) leave(p); else talk(p); return; }
        if (n.getId() == Native950BAmascut.EXPLOSIVE_SCARAB) {
            for (Native950BAmascutAdd a : new ArrayList<>(adds)) if (a.npc == n) { grab(p, a); return; }
            return;
        }
        if (prisons.ownsNpc(p, n)) prisons.interactNpc(p, n);
        else finale.interactNpc(p, n);
    }
    String moduleAttackRefusal(Player p, NPC n) { return null; }

    void talk(Player p) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            int step;
            public void start() { sendNPCDialogue(Native950BAmascut.DEFEATED, 9827, "Father...Mother..."); }
            public void run(int i, int c) {
                String[] lines = {"No...", "This cannot be the end...", "I..."};
                if (step < lines.length) sendNPCDialogue(Native950BAmascut.DEFEATED, 9827, lines[step++]); else end();
            }
            public void finish() { }
        });
    }

    void leave(Player p) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() { sendOptionsDialogue("Leave encounter?", "Leave.", "Stay."); }
            public void run(int i, int c) { end(); if (c == OPTION_1) { forget(p); Native950BossInstances.leave(p); } }
            public void finish() { }
        });
    }

    void moved(Player p) { prisons.moved(p); finale.moved(p); }
    /** After the native death policy (module onPlayerDeath): the Divine Protection stack is consumed here, once the respawn used it. */
    void died(Player p) {
        if (enrage == 0 && p != null && !resurrected.contains(p.getUsername())) pendingProtection.add(p.getUsername());
        forget(p);
    }
    /** Deaths still waiting for their Divine Protection respawn; consumed once the player stands in the arena again. */
    final Set<String> pendingProtection = new HashSet<>();
    void forget(Player p) {
        held.remove(p);
        status.forget(p);
        prisons.forget(p);
        finale.forget(p);
        if (tank == p) tank = null;
    }
    /** BOSSAUTH zamorak: a member of this battle in the arena, dead or alive (the revive runs while the player is flagged dead). */
    boolean member(Player p) {
        if (p == null || p.hasFinished() || !battle.arena().contains(p)) return false;
        Collection<Player> members = battle.session() == null ? battle.roster().members() : battle.session().members();
        return members.contains(p) && (battle.instance() == null || Native950Instances.of(p) == battle.instance());
    }
    boolean divineProtection(Player p) {
        if (enrage > 0 || p == null || resurrected.contains(p.getUsername()) || complete) return false;
        return true;
    }
    public void playerDied(Native950BossFight f, Player p) {
        Native950BAmascutVoice.amascut(this, battle.random().chance(0.5D) ? "Unworthy!" : "Your souls are mine!");
        forget(p);
    }
    public void left(Native950BossFight f, Player p, Native950BossFight.Leave why) {
        if (why == Native950BossFight.Leave.LEASH) return;
        WorldTile to = p.getNextWorldTile() == null ? p : p.getNextWorldTile();
        if (why == Native950BossFight.Leave.TELEPORT && battle.arena().contains(to)) return;   // moves inside the instance keep carried state
        forget(p);
    }
    public void reset(Native950BossFight f) { if (players().isEmpty() && !complete && phase > 0) battle.close(); }

    // ------------------------------------------------------------------ the kill
    /** "Tumeken imbues his bau with his light, and they cast their chains back at Amascut, who kneels in defeat." */
    public void died(Native950BossFight f, Player credited) {
        if (complete) return;
        complete = true; epoch++;
        Native950BossHud.close(battle);
        clearCracks();
        prisons.end();
        finale.end();
        for (Native950BAmascutAdd a : new ArrayList<>(adds)) removeAdd(a);
        held.clear();
        Player top = credited != null ? credited : f.topDamager();
        // BOSSAUTH zamorak: Transcript "Players defeating Amascut, the Devourer": the completion time (a new record: "Completion Time:
        // [time] - New Personal Record! An improvement of [number] seconds!" in #F8D918), then "I WILL NOT BE DENIED." and "NO!", then
        // the KC line (Native950BAmascut.killCountMessage). Master sent none of these.
        completionTimes();
        Native950BAmascutVoice.amascut(this, "I WILL NOT BE DENIED.");
        battle.creditKill(npc, top);
        WorldTile kneel = phase == 7 ? Native950BAmascutFinale.THRONE_CENTRE : HOME;
        kneeling = battle.place(Native950BAmascut.DEFEATED, kneel);
        final NPC knelt = kneeling;
        battle.after(2, "Amascut defeated", b -> { if (knelt != null && !knelt.hasFinished()) Native950BAmascutVoice.npc(this, knelt, "NO!", Native950BAmascutVoice.AMASCUT.get("NO!")); });
        chest = battle.placeObject(Native950BAmascut.ARENA_CHEST, 10, 0, new WorldTile(kneel.getX() + 4, kneel.getY(), 0), 0);
        for (Player p : players()) Native950BAmascutRewards.refreshChest(p);
    }

    public void closed(Native950BossBattle b) { epoch++; cracks.clear(); held.clear(); prisons.end(); finale.end(); }

    /** BOSSAUTH zamorak: "Completion Time:" (#2DBA14) or the personal-record line (#F8D918), against the kill record before this kill. */
    void completionTimes() {
        long ticks = battle.elapsedTicks();
        boolean hard = enrage > 0;
        for (Player p : players()) {
            long best = Native950BossKillCount.bestTicks(p, Native950BAmascut.KEY, hard);
            if (best >= 0 && ticks < best)
                p.sendMessage("<col=f8d918>Completion Time: " + time(ticks) + " - New Personal Record! An improvement of " + seconds(best - ticks) + " seconds!</col>");
            else p.sendMessage("<col=2dba14>Completion Time:</col> " + time(ticks));
        }
    }
    /** m:ss.t (APPROXIMATED format, the same as Zamorak's; the transcript prints only "[time]"). */
    static String time(long ticks) {
        long ms = Math.max(0, ticks) * 600L;
        return String.format(Locale.ROOT, "%d:%02d.%d", ms / 60000L, (ms / 1000L) % 60L, (ms / 100L) % 10L);
    }
    static String seconds(long ticks) { long tenths = Math.max(0, ticks) * 6L; return tenths % 10 == 0 ? String.valueOf(tenths / 10) : (tenths / 10) + "." + (tenths % 10); }

    static boolean same(WorldTile a, WorldTile b) { return a != null && b != null && a.getX() == b.getX() && a.getY() == b.getY() && a.getPlane() == b.getPlane(); }

    String describe() {
        return "phase " + phase + (enrage > 0 ? " enrage " + enrage + "%" : " normal") + " lp " + (fight == null ? 0 : fight.lifePoints()) + "/" + cap()
            + " style " + style + " units " + unitCount + " special " + special + (transition ? " transition" : "") + (complete ? " complete" : "");
    }
}
