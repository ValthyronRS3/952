package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/**
 * BOSSES10 amascut: phase 5 (fragments, soul obelisks, "Your light will be snuffed out", Tumeken reformed, the God of
 * Destruction), and the enrage-mode phases 6 (the path of Tumeken, engulfing shadow, Shadows of Amascut, black health bar)
 * and 7 (the throne room: Inner Darkness, Altar Strike, Light Within, the final onslaught).
 */
final class Native950BAmascutFinale {
    // ---- phase 5 geometry (source coordinates; APPROXIMATED placements, see LIMITATIONS.md)
    /** Fragment columns in front of the altars (Apmeken, Crondis, Het, Scabaras); the far ones need one charger, the centre ones two. */
    static final int[] COLUMN = {2288, 2254, 2262, 2280};
    static final boolean[] CENTRE = {false, false, true, true};
    static final int FRAGMENT_Y = 1942, ALTAR_FRONT_Y = 1922, SPLIT_Y = 1932;
    static final WorldTile TUMEKEN_TILE = new WorldTile(2270, 1937, 0);
    static final int[][] OBELISKS = {{2246, 1936}, {2294, 1936}};
    /** Amascut's leap spots around the reformed Tumeken: north, east, south, west (SW tiles of her 3x3). */
    static final int[][] LEAPS = {{2270, 1943}, {2279, 1937}, {2270, 1931}, {2261, 1937}};
    // ---- phase 6
    /** "the platforms above the arena" are not in the paired map: the path-walker climbs the empty Scabaras room (APX-amascut-platforms). */
    static final WorldTile PLATFORM_ARRIVAL = new WorldTile(2399, 1927, 0);
    static final int[][] DEVOURED = {{2399, 1931}, {2399, 1938}, {2399, 1944}, {2399, 1948}};
    static final WorldTile LIGHT_TILE = new WorldTile(2398, 1950, 0);
    // ---- phase 7: throne room interior x2322-2348 y2062-2088 (nine 9x9 segments)
    static final WorldTile THRONE_CENTRE = new WorldTile(2334, 2074, 0), THRONE_TUMEKEN = new WorldTile(2334, 2084, 0);
    static final int THRONE_X = 2322, THRONE_Y = 2062;
    /** Corner segment of each bau's altar (Apmeken NW, Crondis SE, Het SW, Scabaras NE) as {column, row} of the 3x3 grid. */
    static final int[][] CORNER = {{0, 2}, {2, 0}, {0, 0}, {2, 2}};
    static final String[] STAGGER = {"I...", "Impossible.", "This cannot be the end..."};
    static final String[] CALL = {"I am sorry, Apmeken.", "Crondis... It should have never come to this.", "Forgive me, Het.", "Scabaras..."};

    final Native950BAmascutEncounter e;
    Native950BAmascutFinale(Native950BAmascutEncounter e) { this.e = e; }
    long now() { return Native950BossClock.now(); }
    int c(String n) { return Native950BAmascutData.constant(n); }

    // =====================================================================================================================
    // phase 5
    // =====================================================================================================================
    final NPC[] fragments = new NPC[4];
    final int[] charge = new int[4];
    final boolean[] charging = new boolean[4];
    final long[] nextSnuff = new long[4];
    NPC tumeken;
    boolean reformed, assaulting, finalDamage;
    int assaults, godStacks, tumekenLight = 100, felineSets;
    long nextFelineSet, nextSalawa, nextAssault = -1, reachNotice;
    Player chosen, lastChosen, lastInterceptor;
    int leap = -1;

    void beginP5() {
        Native950BAmascutVoice.amascut(e, "NO!");   // BOSSAUTH zamorak: + voice (transcript)
        e.battle.after(3, "Amascut phase five", b -> { if (e.phase == 5 && e.live()) Native950BAmascutVoice.amascut(e, "Tumeken's heart, delivered to me by these mortals"); });
        for (Native950BAmascutAdd a : e.adds(Native950BAmascutAdd.Kind.EXPLOSIVE)) {     // "Any explosive scarabs remaining on the field will automatically flip over"
            if (!a.subdued) e.subdue(a);
            a.fuseAt = Math.min(a.fuseAt, now() + 5);
        }
        for (int[] o : OBELISKS) e.spawnAdd(Native950BAmascutAdd.Kind.OBELISK, new WorldTile(o[0], o[1], 0), -1);
        for (int i = 0; i < 4; i++) { fragments[i] = e.battle.place(Native950BAmascut.FRAGMENT, new WorldTile(COLUMN[i], FRAGMENT_Y, 0)); charge[i] = 0; }
        tumeken = e.battle.place(Native950BAmascut.TUMEKEN_REFORM, TUMEKEN_TILE);
        e.battle.after(5, "Tumeken speaks", b -> { if (tumeken != null && e.phase == 5) Native950BAmascutVoice.npc(e, tumeken, "Unite the last echoes of my power, and I will aid you", -1); });
        felineSets = 0; nextFelineSet = now() + 5; nextSalawa = Long.MAX_VALUE;
        reformed = false; assaulting = false; finalDamage = false; assaults = 0; godStacks = 0; tumekenLight = 100; chosen = null; lastChosen = null; lastInterceptor = null;
        e.fight.setNextAttack(1);
    }

    int charged() { int n = 0; for (int v : charge) if (v >= 100) n++; return n; }

    /** Damage cap: the P4 cap until a fragment is charged, then the "Phase 5 ... fragments" row (normal mode reaches 0 at four). */
    int p5Cap() {
        if (e.enrage == 0) return 0;                                                // normal mode: "Amascut (ending life points) 0"
        int k = charged();
        if (k == 0) return Native950BAmascutData.value("cap4", e.enrage);
        return Native950BAmascutData.value("cap5_" + k, e.enrage);
    }

    void p5Attack() {
        if (!reformed || assaulting) { e.fight.setNextAttack(1); return; }
        e.fight.setNextAttack(1);
    }

    void p5CapReached() { }

    void tick() {
        switch (e.phase) {
            case 5: p5Tick(); break;
            case 6: p6Tick(); break;
            case 7: p7Tick(); break;
            default: break;
        }
    }

    void p5Tick() {
        long now = now();
        if (felineSets < c("felineSets") && now >= nextFelineSet) {               // "Three sets of Feline guard akhs ... After nine in total spawn, no more will."
            felineSets++; nextFelineSet = now + c("felineSetInterval");
            for (int i = 0; i < 3; i++) e.spawnAdd(Native950BAmascutAdd.Kind.FELINE, Native950BAmascutPrisons.STEPS, -1);
        }
        if (!assaulting) chargeFragments();
        int active = 0; for (boolean b : charging) if (b) active++;
        if (active > 0 && nextSalawa == Long.MAX_VALUE) nextSalawa = now + c("salawaInterval");
        if (now >= nextSalawa && active > 0 && !reformed) {                     // "with the number increasing with how many fragments are being charged"
            nextSalawa = now + Math.max(4, c("salawaInterval") / active);
            spawnSalawa();
        }
        if (active == 0) nextSalawa = Long.MAX_VALUE;
        if (charged() == 4 && !finalDamage) finalDamage = true;
        if (finalDamage && e.fight.lifePoints() > 0 && (now - e.phaseStart) % c("finalInterval") == 0)   // "she will start taking 10,000 damage every two ticks"
            e.fight.damageNpc(e.npc, c("finalDamage"), Hit.HitLook.REGULAR_DAMAGE);
        if (!e.live()) return;                                                     // BOSSES10-VIS: no assault (voice line, sequence) on the killing tick
        if (reformed && !assaulting && assaults < c("godAssaults") && now >= nextAssault) assault();
    }

    /** Players standing in a fragment's column connect the altar's light to it. */
    void chargeFragments() {
        List<Player> ps = e.fighters();
        for (int i = 0; i < 4; i++) {
            boolean south = false, north = false, any = false;
            for (Player p : ps) {
                WorldTile s = e.source(p);
                if (s.getX() != COLUMN[i] || s.getY() < ALTAR_FRONT_Y || s.getY() >= FRAGMENT_Y) continue;
                any = true;
                if (s.getY() <= SPLIT_Y) south = true; else north = true;
            }
            boolean linked = CENTRE[i] ? south && north : any;
            if (CENTRE[i] && any && !linked && now() >= reachNotice) {
                reachNotice = now() + 10;
                for (Player p : ps) if (e.source(p).getX() == COLUMN[i]) p.sendMessage("The power from the altar can't reach the fragment.");
            }
            boolean was = charging[i];
            charging[i] = linked && charge[i] < 100;
            if (charging[i]) {
                charge[i] = Math.min(100, charge[i] + c("chargePerTick"));
                if (!was && now() >= nextSnuff[i]) snuff(i);
            }
            if (charging[i] && now() >= nextSnuff[i]) snuff(i);
        }
    }

    /** "Your light will be snuffed out, once and for all": a strike at each charging fragment's altar; stand in its path to intercept. */
    void snuff(int i) {
        nextSnuff[i] = now() + Native950BAmascutData.A.cooldownTicks("Snuffed light");
        Native950BAmascutVoice.amascut(e, "Your light will be snuffed out, once and for all");
        Native950BAmascutVisuals.animate(e.fight, "boss.snuff");                            // BOSSES10-VIS (projectile: UNBOUND)
        int ep = e.epoch;
        e.battle.after(Native950BAmascutData.A.telegraphTicks("Snuffed light"), "Amascut snuff", b -> {
            if (ep != e.epoch || e.phase != 5 || !e.live()) return;
            Player interceptor = null; int best = Integer.MAX_VALUE;
            List<WorldTile> path = line(new WorldTile(Native950BAmascutEncounter.HOME.getX() + 1, Native950BAmascutEncounter.HOME.getY() - 1, 0), new WorldTile(COLUMN[i], ALTAR_FRONT_Y, 0));
            for (Player p : e.fighters()) {
                WorldTile s = e.source(p);
                for (int n = 0; n < path.size(); n++) if (Native950BAmascutEncounter.same(s, path.get(n)) && n < best) { best = n; interceptor = p; }
            }
            if (interceptor != null) intercept(interceptor, "Snuffed light");
            else {                                                                   // "the entire team will take heavy typeless damage per altar, as well as draining its charge"
                for (Player p : e.fighters()) e.hazard(p, "Altar struck");
                charge[i] = Math.max(0, charge[i] - c("snuffDrain"));
            }
        });
    }

    /** Interceptor: "If the player takes another attack with this debuff, they will be given a full instant kill". */
    void intercept(Player p, String attack) {
        if (Native950BossStatus.stacks(p, "amascut-interceptor") > 0) {
            e.battle.hazardHit(p, Native950BAmascutData.instakill("Interceptor"));
            return;
        }
        e.hazard(p, attack);
        for (Player q : e.players()) if (q != p && Native950BossStatus.stacks(q, "amascut-interceptor") > 0) {
            int left = Native950BossStatus.stacks(q, "amascut-interceptor") - 1;
            Native950BossStatus.clear(q, "amascut-interceptor");
            if (left > 0) Native950BossStatus.apply(q, "amascut-interceptor", left, 100000, new Native950BossStatus.Spec().maxStacks(8));
        }
        int stacks = e.enrage >= 4000 ? Math.max(1, e.players().size() - 1) : 1;      // "max player count -1" at 4,000%
        Native950BossStatus.apply(p, "amascut-interceptor", stacks, 100000, new Native950BossStatus.Spec().maxStacks(8));
    }

    static List<WorldTile> line(WorldTile a, WorldTile b) {
        List<WorldTile> out = new ArrayList<>();
        int x = a.getX(), y = a.getY(), dx = Math.abs(b.getX() - x), dy = -Math.abs(b.getY() - y), sx = x < b.getX() ? 1 : -1, sy = y < b.getY() ? 1 : -1, err = dx + dy;
        while (true) {
            out.add(new WorldTile(x, y, a.getPlane()));
            if (x == b.getX() && y == b.getY()) break;
            int e2 = 2 * err;
            if (e2 >= dy) { err += dy; x += sx; }
            if (e2 <= dx) { err += dx; y += sy; }
        }
        return out;
    }

    void spawnSalawa() {
        Native950BAmascutAdd s = e.spawnAdd(Native950BAmascutAdd.Kind.SALAWA, Native950BAmascutPrisons.STEPS, -1);
        if (reformed) { s.forTumeken = true; return; }
        List<Integer> targets = new ArrayList<>();
        for (int i = 0; i < 4; i++) if (charging[i] || charge[i] > 0) targets.add(i);
        s.fragment = targets.isEmpty() ? e.battle.random().between(0, 3) : targets.get(e.battle.random().between(0, targets.size() - 1));
    }

    WorldTile salawaGoal(Native950BAmascutAdd s) {
        if (s.forTumeken || reformed) return e.tile(TUMEKEN_TILE.getX() + 1, TUMEKEN_TILE.getY() - 1);
        return e.tile(COLUMN[Math.max(0, s.fragment)], FRAGMENT_Y - 1);
    }

    /** Lightstealers walk to their fragment (or, once reformed, Tumeken); attacking them draws their aggression but they never attack. */
    boolean salawaMove(Native950BAmascutAdd s) {
        NPC n = s.npc;
        if (s.dead || n == null || s.sacrificeAt >= 0) return true;
        if (reformed) s.forTumeken = true;
        WorldTile goal = salawaGoal(s);
        if (Native950BAmascutEncounter.distance(n, goal) <= 1) {
            s.sacrificeAt = now() + Native950BAmascutData.A.telegraphTicks("Lightstealer sacrifice");
            if (s.forTumeken) s.sacrificeAt = now() + c("tumekenGuardTicks");
            return true;
        }
        n.addWalkSteps(goal.getX(), goal.getY(), 2, true);
        return true;
    }

    void salawaTick(Native950BAmascutAdd s) {
        if (s.dead || s.sacrificeAt < 0 || now() < s.sacrificeAt) return;
        e.removeAdd(s);
        if (s.forTumeken) { wipe("Tumeken's light was devoured."); return; }   // "they will devour Tumeken's light and wipe the entire team"
        charge[s.fragment] = Math.max(0, charge[s.fragment] - c("salawaDrain"));
        for (Player p : e.fighters()) e.hazard(p, "Lightstealer sacrifice");
    }

    void wipe(String why) {
        for (Player p : e.players()) e.battle.hazardHit(p, Native950BAmascutData.instakill("Devourer's destruction"));
    }

    // ---- obelisks
    boolean obeliskTick(Native950BAmascutAdd o) {
        Native950BossFight f = o.fight;
        if (f == null || o.dead) return false;
        long now = now();
        if (o.inactiveUntil >= 0) {
            if (now < o.inactiveUntil) return false;
            o.inactiveUntil = -1;
            f.setUntargetable(false);
        }
        int heal = e.enrage >= 4000 ? 2 * c("obeliskHeal") : c("obeliskHeal");
        if (f.lifePoints() < f.maxLifePoints()) {
            if (now >= o.nextHeal) { o.nextHeal = now + c("obeliskHealInterval"); f.heal(Math.min(heal, f.maxLifePoints() - f.lifePoints())); }
            return false;
        }
        // "If fully restored, the obelisk will begin emitting rapid magic damage. This will stop when the obelisk is damaged."
        if (now < o.nextBlast) return false;
        int every = e.enrage >= 4000 ? 4 : Native950BAmascutData.A.cooldownTicks("Soul obelisk blast");
        int range = e.enrage >= 4000 ? 40 : c("obeliskRange");
        o.nextBlast = now + every;
        double scale = e.enrage >= 4000 ? 2D : 1D;
        for (Player p : e.fighters()) if (f.distance(p) >= 0 && f.distance(p) <= range) f.hitLater(p, Native950BAmascutData.attack("Soul obelisk blast", scale), 1);
        return false;
    }
    void obeliskDamaged(Native950BAmascutAdd o) { if (o.fight != null) o.nextHeal = now() + c("obeliskHealInterval"); }
    void obeliskDepleted(Native950BAmascutAdd o) {
        o.inactiveUntil = now() + c("obeliskInactiveTicks");
        if (o.fight != null) o.fight.setUntargetable(true);
    }

    // ---- Tumeken reformed and the God of Destruction
    void reform(Player p) {
        int need = e.enrage >= 4000 ? 2 : 1;                                        // "at least two fragments must be charged before reforming Tumeken"
        if (charged() < need) { Native950BossPresentation.say(tumeken, "The fragments aren't ready.", e.battle); return; }
        reformed = true;
        Arrays.fill(charging, false);
        Native950BAmascutVoice.npc(e, tumeken, "A new dawn, " + p.getDisplayName(), Native950BAmascutVoice.A_NEW_DAWN);
        WorldTile at = TUMEKEN_TILE;
        e.battle.remove(tumeken);
        tumeken = e.battle.place(Native950BAmascut.TUMEKEN, at);
        Native950BAmascutVoice.amascut(e, "GET OUT OF MY WAY!");
        nextAssault = now() + 3;
        for (Native950BAmascutAdd s : e.adds(Native950BAmascutAdd.Kind.SALAWA)) { s.forTumeken = true; s.sacrificeAt = -1; }   // "all remaining ... akhs will walk towards his location"
    }

    void assault() {
        assaulting = true;
        List<Player> ps = e.fighters();
        if (ps.isEmpty()) { assaulting = false; nextAssault = now() + 5; return; }
        List<Player> pool = new ArrayList<>(ps);
        if (pool.size() > 1) pool.remove(lastChosen);                              // Tumeken never calls the same player back-to-back
        chosen = e.battle.random().pick(pool);
        lastChosen = chosen;
        Native950BAmascutVoice.npc(e, tumeken, chosen.getDisplayName() + ", shield us from her shadow...", Native950BAmascutVoice.SHIELD_US);
        leap = e.battle.random().between(0, 3);
        e.fight.teleport(e.tile(LEAPS[leap][0], LEAPS[leap][1]));
        e.fight.faceTile(e.tile(TUMEKEN_TILE.getX() + 1, TUMEKEN_TILE.getY() + 1));
        String[] words = {"I AM.", "THE GOD.", "OF.", "DESTRUCTION."};
        Native950BAmascutVoice.amascut(e, words[Math.min(3, assaults)]);
        Native950BAmascutVisuals.animate(e.fight, "boss.assault");                          // BOSSES10-VIS: wind-up, release at 7.1 ticks
        godStacks++;                                                               // "Every assault against Tumeken grants Amascut strength"
        int ep = e.epoch;
        e.battle.after(Native950BAmascutData.A.telegraphTicks("God of Destruction"), "Amascut assault", b -> { if (ep == e.epoch && e.phase == 5) land(); });
    }

    List<WorldTile> assaultLine() {
        List<WorldTile> out = new ArrayList<>();
        int tx = TUMEKEN_TILE.getX(), ty = TUMEKEN_TILE.getY();
        switch (leap) {
            case 0: for (int y = ty + 3; y < LEAPS[0][1]; y++) for (int x = tx; x < tx + 3; x++) out.add(new WorldTile(x, y, 0)); break;
            case 1: for (int x = tx + 3; x < LEAPS[1][0]; x++) for (int y = ty; y < ty + 3; y++) out.add(new WorldTile(x, y, 0)); break;
            case 2: for (int y = LEAPS[2][1] + 3; y < ty; y++) for (int x = tx; x < tx + 3; x++) out.add(new WorldTile(x, y, 0)); break;
            default: for (int x = LEAPS[3][0] + 3; x < tx; x++) for (int y = ty; y < ty + 3; y++) out.add(new WorldTile(x, y, 0)); break;
        }
        return out;
    }
    /** Distance of a line tile from Amascut's leap spot (0 = nearest to her). */
    int fromAmascut(WorldTile t) {
        switch (leap) {
            case 0: return LEAPS[0][1] - t.getY();
            case 1: return LEAPS[1][0] - t.getX();
            case 2: return t.getY() - (LEAPS[2][1] + 2);
            default: return t.getX() - (LEAPS[3][0] + 2);
        }
    }

    void land() {
        assaulting = false;
        assaults++;
        double god = 1D + godStacks * c("godStackPercent") / 100D;
        List<WorldTile> path = assaultLine();
        List<Player> caught = new ArrayList<>();
        for (Player p : e.fighters()) { WorldTile s = e.source(p); for (WorldTile t : path) if (Native950BAmascutEncounter.same(s, t)) { caught.add(p); break; } }
        caught.sort(Comparator.comparingInt(p -> fromAmascut(e.source(p))));
        e.log("assault:" + leap + ":" + (chosen == null ? "-" : chosen.getUsername()) + ":" + caught.size() + ":" + (caught.isEmpty() ? "-" : caught.get(0).getUsername()) + ":" + (lastInterceptor == null ? "-" : lastInterceptor.getUsername()));
        if (caught.isEmpty()) {                                                     // "Tumeken and the team will both take massive, often fatal damage"
            tumekenLight -= 50;
            for (Player p : e.fighters()) e.battle.hazardHit(p, Native950BAmascutData.attack("Unguarded onslaught", god * Native950BAmascutData.enrageDamage(e.enrage)));
            if (tumekenLight <= 0) { wipe("Tumeken's light was dwindled."); return; }
        } else if (caught.get(0) == chosen) {
            if (lastInterceptor == chosen) { e.battle.hazardHit(chosen, Native950BAmascutData.instakill("God of Destruction")); }
            else {
                lastInterceptor = chosen;
                double share = god * Native950BAmascutData.enrageDamage(e.enrage) / caught.size();   // "teammates can stand behind the player to soften the blow"
                for (Player p : caught) e.battle.hazardHit(p, Native950BAmascutData.attack("God of Destruction", share));
            }
        } else {                                                                   // "any player caught in Amascut's onslaught will be stunned and take massive typeless damage"
            for (Player p : caught) {
                if (p == chosen) break;
                e.battle.hazardHit(p, Native950BAmascutData.attack("Misplaced onslaught", god * Native950BAmascutData.enrageDamage(e.enrage)));
                e.fight.stun(p, 5);
            }
            lastInterceptor = caught.get(0);
        }
        e.fight.teleport(e.tile(Native950BAmascutEncounter.HOME));
        if (assaults >= c("godAssaults")) {
            if (e.enrage > 0) { e.battle.after(3, "Amascut phase six", b -> { if (e.phase == 5 && e.live()) beginP6(); }); return; }
        }
        nextAssault = now() + 6;
    }

    // =====================================================================================================================
    // phase 6 (enrage mode)
    // =====================================================================================================================
    Native950BAmascutAdd engulfing;
    NPC path, light;
    Player pathwalker;
    boolean ascended, lightTaken, shadowsCalled, blackWindow;
    long lightDeadline = -1, blackUntil = -1, burstAt = -1;
    double blackBar;
    int devouredKilled, pathSide;
    final List<NPC> tears = new ArrayList<>();
    final Map<NPC, Long> tearExpiry = new IdentityHashMap<>();
    final Map<Player, Integer> tearsAbsorbed = new IdentityHashMap<>();
    /** BOSSAUTH zamorak: the player holding Enlightened (Infobox Buff 51846, "Until the end of phase 6"). */
    Player enlightened;
    final List<Native950BAmascutAdd> devoured = new ArrayList<>();

    void beginP6() {
        clearP5();
        e.epoch++;
        e.phase = 6; e.battle.setPhase(6); e.phaseStart = now();
        Native950BossHud.phase(e.battle, 5);
        Native950BAmascutVoice.amascut(e, "I WILL NOT BE DENIED.");
        e.battle.after(3, "Amascut laughs", b -> { if (e.phase == 6) e.fight.say("Mwahahaha"); });
        engulfing = e.spawnAdd(Native950BAmascutAdd.Kind.ENGULFING, new WorldTile(TUMEKEN_TILE.getX() + 1, TUMEKEN_TILE.getY() + 1, 0), -1);
        blackBar = 0; ascended = false; lightTaken = false; shadowsCalled = false; blackWindow = false; pathwalker = null; devouredKilled = 0;
        tearsAbsorbed.clear();
        pathSide = e.battle.random().between(0, 1);
        int[] o = OBELISKS[pathSide];
        path = e.battle.place(Native950BAmascut.PATH, new WorldTile(o[0], o[1], 0));
        if (e.enrage >= 2000) {                                                     // "At 2,000% enrage and above, he will choose a specific player to follow him"
            List<Player> ps = e.fighters();
            if (!ps.isEmpty()) { pathwalker = e.battle.random().pick(ps); Native950BAmascutVoice.npc(e, path, pathwalker.getDisplayName() + ", come, follow my light...", Native950BAmascutVoice.FOLLOW_MY_LIGHT); }
        }
        e.fight.setNextAttack(3);
    }

    void takePath(Player p) {
        if (ascended || e.phase != 6) return;
        if (pathwalker != null && pathwalker != p) { p.sendMessage("Tumeken's light is calling to someone else."); return; }
        pathwalker = p; ascended = true;
        e.fight.relocate(p, e.tile(PLATFORM_ARRIVAL), Native950BossFight.Relocate.TELEPORT);
        lightDeadline = now() + Native950BAmascutData.value("shadowTimerTicks", e.enrage);
        for (int i = 0; i < 4; i++) {
            Native950BAmascutAdd d = new Native950BAmascutAdd(e, Native950BAmascutAdd.Kind.DEVOURED, -1);
            e.adds.add(d);
            d.npc = e.battle.spawn(i % 2 == 0 ? 22689 : 22690, new WorldTile(DEVOURED[i][0], DEVOURED[i][1], 0), d);
            d.fixate = p;
            devoured.add(d);
        }
    }

    void p6Tick() {
        long now = now();
        if (engulfing != null && !engulfing.dead && engulfing.fight != null)       // "Every tick, Amascut's black bar gains 1% of its current remaining life points"
            blackBar += engulfing.fight.lifePoints() * c("engulfingGrowthPercent") / 100D;
        if (ascended && !lightTaken && lightDeadline >= 0 && now >= lightDeadline) {
            lightDeadline = -1;
            if (pathwalker != null) e.battle.hazardHit(pathwalker, Native950BAmascutData.instakill("Devourer's destruction"));
        }
        for (NPC t : new ArrayList<>(tears)) {
            Long until = tearExpiry.get(t);
            if (until != null && now >= until) {                                   // "If not absorbed, then they will rapidly heal the engulfing shadow"
                tears.remove(t); tearExpiry.remove(t);
                if (Native950BossBattle.of(t) == e.battle) e.battle.remove(t);
                if (engulfing != null && !engulfing.dead && engulfing.fight != null) engulfing.fight.heal(engulfing.fight.maxLifePoints() / 20);
            }
        }
        if (shadowsCalled && !blackWindow) {
            List<Native950BAmascutAdd> shadows = e.adds(Native950BAmascutAdd.Kind.SHADOW);
            boolean allDown = !shadows.isEmpty();
            for (Native950BAmascutAdd s : shadows) if (s.burstAt < 0) allDown = false;
            if (allDown) {                                                          // "their explosive build up targets Amascut instead, staggering her"
                for (Native950BAmascutAdd s : shadows) e.removeAdd(s);
                blackWindow = true; blackUntil = now + c("blackBarWindowTicks");
            } else if (burstAt >= 0 && now >= burstAt) {                           // a green bar filled
                burstAt = -1;
                for (Player p : e.fighters()) {
                    boolean safe = pathwalker != null && Native950BAmascutEncounter.distance(p, pathwalker) <= c("shadowSafeRadius");
                    if (!safe && !e.status.immune(p)) e.battle.hazardHit(p, Native950BAmascutData.attack("Shadow burst"));   // BOSSAUTH zamorak: Recently Resurrected
                }
                for (Native950BAmascutAdd s : shadows) { s.burstAt = -1; if (s.fight != null) { e.setLifePoints(s.fight, s.fight.maxLifePoints()); s.fight.setUntargetable(false); } }
            }
        }
        if (blackWindow && now >= blackUntil && blackBar > 0) {                  // the window closed before the black bar fell: the shadows return (APX-amascut-black-window)
            blackWindow = false; shadowsCalled = false;
            callShadows();
        }
    }

    boolean p6Damageable(Native950BossFight.Incoming hit) {
        if (!blackWindow) return false;
        if (blackBar > 0) { double lp = hit.lifePoints(); blackBar = Math.max(0, blackBar - lp); return false; }
        return true;
    }
    void p6CapReached() { if (e.phase == 6) e.battle.after(1, "Amascut phase seven", b -> { if (e.phase == 6 && e.live()) beginP7(); }); }

    /** P6: Amascut "won't use any special attacks, but she will constantly rotate between auto-attacks and rapid swipes". */
    void p6Attack() {
        Player t = pathwalker != null && e.fighters().contains(pathwalker) ? pathwalker : e.target();
        if (t == null) { e.fight.setNextAttack(1); return; }
        if (e.styleCount >= 3) e.swipes(t); else { e.auto(t, e.style); e.styleCount++; }
        e.fight.setNextAttack(c("autoSpeed"));
    }

    void devouredDied(Native950BAmascutAdd d) {
        devoured.remove(d);
        devouredKilled++;
        if (engulfing != null && !engulfing.dead && engulfing.npc != null)       // "They are spawned every time a devoured ... is killed ..., increasing in quantity"
            for (int i = 0; i < devouredKilled; i++) {
                WorldTile s = e.source(engulfing.npc);
                NPC tear = e.battle.place(Native950BAmascut.TEAR, new WorldTile(s.getX() - 2 + e.battle.random().between(0, 4), s.getY() - 2 + e.battle.random().between(0, 4), 0));
                tears.add(tear); tearExpiry.put(tear, now() + c("tearTicks"));
            }
        if (devoured.isEmpty() && light == null) light = e.battle.place(Native950BAmascut.LIGHT, LIGHT_TILE);
    }

    /**
     * BOSSAUTH zamorak: Shadow Tear (status) rev 36936575 - "1 stack is applied to the player when they absorb an engulfing shadow
     * tear", duration "9 seconds", "Gaining further stacks does not refresh the duration", effects "Deals magic damage per stack
     * at the end of the duration" (master: a separate hit 3 s after every tear, scaled by all tears absorbed so far in the phase).
     */
    void absorb(Player p, NPC tear) {
        if (!tears.remove(tear)) return;
        tearExpiry.remove(tear);
        e.battle.remove(tear);
        int n = tearsAbsorbed.merge(p, 1, Integer::sum);
        Native950BAmascutStatus.tear(p, n);
        if (n > 1) return;                                                          // the running duration is not refreshed
        e.battle.after(c("shadowTearTicks"), "Shadow Tear", b -> {
            Integer stacks = tearsAbsorbed.remove(p);
            Native950BAmascutStatus.tear(p, 0);
            if (stacks == null || stacks <= 0 || p.isDead() || !e.players().contains(p)) return;
            e.battle.hazardHit(p, Native950BAmascutData.attack("Absorbed tear", stacks * Native950BAmascutData.enrageDamage(e.enrage)));
        });
    }

    void takeLight(Player p) {
        if (p != pathwalker || lightTaken || !devoured.isEmpty()) return;
        lightTaken = true; lightDeadline = -1;
        enlightened = p; Native950BAmascutStatus.show(p, Native950BAmascutStatus.ENLIGHTENED, 0);   // BOSSAUTH zamorak: "granted to the player upon interacting with Tumeken's light"
        if (light != null && Native950BossBattle.of(light) == e.battle) e.battle.remove(light);
        light = null;
        e.fight.relocate(p, e.tile(Native950BAmascut.ARRIVAL.getX() + 12, Native950BAmascut.ARRIVAL.getY() + 8), Native950BossFight.Relocate.TELEPORT);
        e.battle.after(3, "Tumeken's light launched", b -> { if (e.phase == 6 && e.live()) callShadows(); });
    }

    /** "FALL TO THE SHADOW": the shadow dissipates into the black bar and a Shadow of Amascut rises for every other player. */
    void callShadows() {
        shadowsCalled = true;
        // BOSSAUTH zamorak: Transcript "Calling shadow clones": "I WILL NOT BE SUBJUGATED BY A MORTAL!" then "FALL TO THE SHADOW" (master said only the second)
        Native950BAmascutVoice.amascut(e, "I WILL NOT BE SUBJUGATED BY A MORTAL!");
        e.battle.after(2, "Amascut calls her shadows", b -> { if (e.phase == 6 && e.live()) Native950BAmascutVoice.amascut(e, "FALL TO THE SHADOW"); });
        if (engulfing != null && !engulfing.dead) {
            if (engulfing.fight != null) blackBar += engulfing.fight.lifePoints();
            e.removeAdd(engulfing);
        }
        engulfing = null;
        if (path != null && Native950BossBattle.of(path) == e.battle) e.battle.remove(path);
        path = null;
        for (NPC t : tears) if (Native950BossBattle.of(t) == e.battle) e.battle.remove(t);
        tears.clear(); tearExpiry.clear();
        int n = 0;
        for (Player p : e.fighters()) {
            if (p == pathwalker || n >= 4) continue;
            WorldTile s = e.source(p);
            Native950BAmascutAdd sh = e.spawnAdd(Native950BAmascutAdd.Kind.SHADOW, new WorldTile(s.getX() + 2, s.getY(), 0), -1);
            sh.fixate = p;
            n++;
        }
        if (n == 0) { blackWindow = true; blackUntil = now() + c("blackBarWindowTicks"); }
    }

    /** Shadows leap at their target (magic AoE), then attack with melee; Shadow Link speeds and strengthens nearby shadows. */
    boolean shadowTick(Native950BAmascutAdd s) {
        Native950BossFight f = s.fight;
        if (f == null || s.burstAt >= 0) return false;
        Player t = s.fixate != null && e.fighters().contains(s.fixate) ? s.fixate : f.target();
        if (t == null) return false;
        if (now() < f.nextAttackTick()) return false;
        int link = 0;
        for (Native950BAmascutAdd o : e.adds(Native950BAmascutAdd.Kind.SHADOW)) if (o != s && o.npc != null && Native950BAmascutEncounter.distance(o.npc, s.npc) <= c("shadowLinkRange")) link++;
        double scale = Native950BAmascutData.enrageDamage(e.enrage) * (1D + 0.1D * link);
        if (!s.leapt) {
            s.leapt = true;
            f.teleport(new WorldTile(t.getX() + 1, t.getY(), t.getPlane()));
            Native950BAmascutVisuals.animate(f, "shadow.leap");                             // BOSSES10-VIS
            for (Player p : e.fighters()) if (Native950BAmascutEncounter.distance(p, t) <= 1) f.hitLater(p, Native950BAmascutData.attack("Shadow leap", scale), 1);
        } else if (f.inMelee(t)) {
            Native950BossAttack.Builder a = Native950BAmascutData.builder("Melee swipe", scale);
            if (e.enrage >= 4000) a.interactions(Native950PlayerDefensives.Interaction.RESONANCE_NONE);
            Native950BAmascutVisuals.animate(f, "shadow.melee");                            // BOSSES10-VIS
            f.hit(t, a.build());
        }
        f.setNextAttack(Math.max(2, 5 - link));
        return false;
    }

    void shadowDown(Native950BAmascutAdd s) {
        if (s.burstAt >= 0) return;
        s.burstAt = now() + c("shadowBarTicks");
        if (s.fight != null) s.fight.setUntargetable(true);
        Native950BAmascutVisuals.animate(s.fight, "shadow.down");                           // BOSSES10-VIS
        if (burstAt < 0) burstAt = s.burstAt;
    }

    // =====================================================================================================================
    // phase 7 (enrage mode): the throne room
    // =====================================================================================================================
    int tumekenLp, autosLeft, called = -1;
    boolean carapace, lightWithin, healing;
    long callAt = -1, onslaughtUntil = -1, nextGlyph, nextTriple, nextShock;
    int scarabsThrown;
    NPC throneTumeken;

    void beginP7() {
        clearP6();
        e.epoch++;
        Native950BAmascutVoice.amascut(e, "YOU ARE NOTHING");
        e.phase = 7; e.battle.setPhase(7); e.phaseStart = now();
        Native950BossHud.phase(e.battle, 6);
        e.fight.setHome(e.tile(THRONE_CENTRE));
        e.fight.teleport(e.tile(THRONE_CENTRE));
        int i = 0;
        for (Player p : e.players()) e.fight.relocate(p, e.tile(THRONE_CENTRE.getX() - 3 + (i++ % 7), THRONE_CENTRE.getY() - 6), Native950BossFight.Relocate.TELEPORT);
        throneTumeken = e.battle.place(Native950BAmascut.TUMEKEN, THRONE_TUMEKEN);
        tumekenLp = c("tumekenLifePoints");
        autosLeft = c("p7OpeningAutos"); called = -1; carapace = false; healing = false; onslaughtUntil = -1;
        e.fight.setNextAttack(3);
    }

    /** "Inner Darkness": damage reduced by 90 % unless the attacker has Light Within. */
    void p7Incoming(Native950BossFight.Incoming hit) {
        if (carapace) { hit.setLifePoints(0); return; }
        Player p = hit.source();
        boolean within = p != null && Native950BossStatus.stacks(p, "amascut-light-within") > 0;
        if (!within) hit.setLifePoints(hit.lifePoints() * (100 - c("innerDarkness")) / 100D);
    }

    void p7Attack() {
        Player t = e.target();
        if (t == null) { e.fight.setNextAttack(1); return; }
        if (onslaughtUntil >= 0) { e.fight.setNextAttack(1); return; }
        if (autosLeft > 0) {
            autosLeft--;
            e.auto(t, Native950BAmascutEncounter.MAGIC);
            e.fight.setNextAttack(c("autoSpeed"));
            return;
        }
        if (called < 0) altarStrike();
        e.fight.setNextAttack(1);
    }

    void altarStrike() {
        called = e.battle.random().between(0, 3);
        callAt = now();
        Native950BAmascutVoice.amascut(e, CALL[called]);
        int ep = e.epoch;
        e.battle.after(6, "Amascut altar strike", b -> { if (ep == e.epoch && e.phase == 7 && e.live()) resolveAltar(); });
    }

    boolean inCorner(Player p, int god) {
        WorldTile s = e.source(p);
        int col = (s.getX() - THRONE_X) / 9, row = (s.getY() - THRONE_Y) / 9;
        return s.getX() >= THRONE_X && s.getY() >= THRONE_Y && col == CORNER[god][0] && row == CORNER[god][1];
    }

    void resolveAltar() {
        int god = called;
        Player voker = e.lastProvoker != null && e.lastProvokeTick >= callAt && e.fighters().contains(e.lastProvoker) ? e.lastProvoker : null;
        if (voker != null && inCorner(voker, god)) {
            // "the entire team being granted the Light Within buff for the next thirty seconds ... Tumeken will only take 12,500 damage"
            intercept(voker, "Altar strike");
            // BOSSAUTH zamorak: "Amascut will also briefly stagger" - Transcript "Getting stunned in phase 7": one of "I...", "Impossible.",
            // "This cannot be the end..." (randomly selected, voiced).
            Native950BAmascutVoice.amascut(e, STAGGER[e.battle.random().between(0, STAGGER.length - 1)]);
            for (Player p : e.players()) {
                Native950BossStatus.apply(p, "amascut-light-within", 1, c("lightWithinTicks"), new Native950BossStatus.Spec());
                Native950BAmascutStatus.restart(p, Native950BAmascutStatus.LIGHT_WITHIN, c("lightWithinTicks"));   // BOSSAUTH zamorak: buff 51856, its 30 s countdown
            }
            tumeken(c("tumekenStruck"));
            switch (god) {
                case Native950BAmascutPrisons.APMEKEN: { List<Player> ps = e.fighters(); if (!ps.isEmpty()) e.prisons.giveBurden(e.battle.random().pick(ps)); break; }
                case Native950BAmascutPrisons.SCABARAS:
                    carapace = true; scarabsThrown = 0;
                    for (int i = 0; i < 4; i++) e.spawnAdd(Native950BAmascutAdd.Kind.EXPLOSIVE, new WorldTile(i % 2 == 0 ? THRONE_X + 4 : THRONE_X + 22, i < 2 ? THRONE_Y + 22 : THRONE_Y + 4, 0), -1);
                    break;
                case Native950BAmascutPrisons.CRONDIS:
                    e.spawnAdd(Native950BAmascutAdd.Kind.CROCODILE, new WorldTile(THRONE_X + 22, THRONE_Y + 22, 0), -1);
                    e.spawnAdd(Native950BAmascutAdd.Kind.CROCODILE, new WorldTile(THRONE_X + 4, THRONE_Y + 4, 0), -1);
                    break;
                default: healing = true; break;
            }
            onslaughtUntil = now() + c("lightWithinTicks");
            nextGlyph = now() + 2; nextTriple = now() + 4; nextShock = now() + 6;
        } else {
            // "Amascut will laugh, heal immensely, and spawn multiple engulfing shadow tears ... she will use Crushing Soul"
            e.fight.say("Mwahahaha");
            e.fight.heal(e.fight.maxLifePoints() * c("altarHealPercent") / 100);
            for (Player p : e.fighters()) {
                WorldTile at = new WorldTile(p);
                e.battle.hazardArea(at, 1, Native950BAmascutData.attack("Shadow tear explosion", Native950BAmascutData.enrageDamage(e.enrage)), Native950BAmascutData.A.telegraphTicks("Shadow tear explosion"));
            }
            if (voker == null) tumeken(c("tumekenUnguarded"));
            Player t = e.target();
            if (t != null) e.crushingSoul(t);
            called = -1;
            autosLeft = c("p7RepeatAutos");
        }
    }

    void tumeken(int lp) {
        tumekenLp -= lp;
        if (tumekenLp <= 0) wipe("Tumeken's light was extinguished.");
    }

    void scarabOnAmascut() {
        if (!carapace) return;
        if (++scarabsThrown >= 3) carapace = false;                                  // "three must be thrown at her to remove her immunity"
    }

    void p7Tick() {
        long now = now();
        e.prisons.burdenTick();
        if (onslaughtUntil < 0) return;
        if (now >= onslaughtUntil) {                                                // "she will regain Inner Darkness, use three magic auto-attacks, and repeat"
            onslaughtUntil = -1; called = -1; healing = false; carapace = false;
            autosLeft = c("p7RepeatAutos");
            return;
        }
        if (now >= nextGlyph) { nextGlyph = now + 2L * Native950BAmascutData.value("hieroglyphDelay", e.enrage); hieroglyphs(); }
        if (now >= nextShock) { nextShock = now + 12; shockwaves(true); }
        if (now >= nextTriple) { nextTriple = now + Native950BAmascutData.A.cooldownTicks("Triple attack"); Player t = e.target(); if (t != null) e.tripleAttack(t); }
    }

    /** Devourer's Hieroglyphs erupt in most of the nine 9x9 segments after the enrage's delay. */
    void hieroglyphs() {
        int delay = Native950BAmascutData.value("hieroglyphDelay", e.enrage);
        List<Integer> segments = new ArrayList<>();
        for (int i = 0; i < 9; i++) segments.add(i);
        for (int i = segments.size() - 1; i > 0; i--) Collections.swap(segments, i, e.battle.random().between(0, i));
        int erupt = 6;
        List<WorldTile> tiles = new ArrayList<>();
        Set<Integer> hit = new HashSet<>(segments.subList(0, erupt));
        for (int seg : hit) for (int dx = 0; dx < 9; dx++) for (int dy = 0; dy < 9; dy++) tiles.add(e.tile(THRONE_X + (seg % 3) * 9 + dx, THRONE_Y + (seg / 3) * 9 + dy));
        Native950BossAttack.Builder a = Native950BAmascutData.builder("Devourer's hieroglyph", Native950BAmascutData.enrageDamage(e.enrage))
            .onLand(l -> { if (l.result() != null && l.result().applied()) e.fight.defensiveReset(l.target(), 10); });
        e.battle.hazardTiles(tiles, a.build(), delay);
        List<Player> before = e.fighters();
        e.battle.after(delay + 1, "Hieroglyph dodge", b -> {
            for (Player p : before) {
                WorldTile s = e.source(p);
                if (s == null || p.isDead()) continue;
                int seg = ((s.getY() - THRONE_Y) / 9) * 3 + (s.getX() - THRONE_X) / 9;
                if (!hit.contains(seg)) p.sendMessage("<col=00ff00>Avoiding the attack gives you rush of energy, resetting your movement ability cooldowns</col>");
            }
        });
    }

    /** Devourer's Shockwaves (phase 3 specials and phase 7): four sets, one quadrant each, typeless + defensive reset. */
    void shockwaves(boolean throne) {
        int delay = Native950BAmascutData.value("prisonHazardDelay", e.enrage);
        int x0 = throne ? THRONE_X : 2245, y0 = throne ? THRONE_Y : 1922, w = throne ? 27 : 53, h = throne ? 27 : 22;
        for (int q = 0; q < 4; q++) {
            final int quadrant = q;
            e.battle.after(q * 2, "Devourer's shockwaves", b -> {
                if (!e.live()) return;
                List<WorldTile> tiles = new ArrayList<>();
                for (int x = 0; x < w; x++) for (int y = 0; y < h; y++) {
                    boolean east = x >= w / 2, north = y >= h / 2;
                    int qq = north ? (east ? 1 : 0) : (east ? 2 : 3);
                    if (qq == quadrant) tiles.add(e.tile(x0 + x, y0 + y));
                }
                Native950BossAttack.Builder a = Native950BAmascutData.builder("Devourer's shockwave", Native950BAmascutData.enrageDamage(e.enrage))
                    .onLand(l -> { if (l.result() != null && l.result().applied()) { e.fight.defensiveReset(l.target(), 10); e.corrupt(l.target()); } });
                e.battle.hazardTiles(tiles, a.build(), delay);
            });
        }
    }

    /** Healing in Strength: "Damage dealt causes Amascut to heal" (25 %, 100 % at 4,000 % enrage). */
    void dealt(int lp) {
        if (!healing || lp <= 0) return;
        int pct = e.enrage >= 4000 ? 100 : c("healInStrengthPercent");
        e.fight.heal(lp * pct / 100);
    }

    // =====================================================================================================================
    // routing and cleanup
    // =====================================================================================================================
    boolean ownsObject(Player p, WorldObject o) { return false; }
    void useObject(Player p, WorldObject o) { }

    boolean ownsNpc(Player p, NPC n) {
        return n == tumeken && e.phase == 5 && !reformed || n == path && e.phase == 6 || n == light && e.phase == 6 || tears.contains(n);
    }
    void interactNpc(Player p, NPC n) {
        if (n == tumeken) reform(p);
        else if (n == path) takePath(p);
        else if (n == light) takeLight(p);
        else if (tears.contains(n)) absorb(p, n);
    }

    void addDied(Native950BAmascutAdd a) { if (a.kind == Native950BAmascutAdd.Kind.DEVOURED) devouredDied(a); }

    void clearP5() {
        for (int i = 0; i < 4; i++) { if (fragments[i] != null && Native950BossBattle.of(fragments[i]) == e.battle) e.battle.remove(fragments[i]); fragments[i] = null; charging[i] = false; }
        if (tumeken != null && Native950BossBattle.of(tumeken) == e.battle) e.battle.remove(tumeken);
        tumeken = null;
        for (Native950BAmascutAdd a : new ArrayList<>(e.adds)) e.removeAdd(a);
    }
    void clearP6() {
        Native950BAmascutStatus.hide(enlightened, Native950BAmascutStatus.ENLIGHTENED); enlightened = null;   // BOSSAUTH zamorak: "Until the end of phase 6"
        for (Native950BAmascutAdd a : new ArrayList<>(e.adds)) e.removeAdd(a);
        for (NPC t : tears) if (Native950BossBattle.of(t) == e.battle) e.battle.remove(t);
        tears.clear(); tearExpiry.clear(); devoured.clear();
        if (path != null && Native950BossBattle.of(path) == e.battle) e.battle.remove(path);
        if (light != null && Native950BossBattle.of(light) == e.battle) e.battle.remove(light);
        path = null; light = null;
        if (pathwalker != null && !e.inMain(pathwalker) && e.players().contains(pathwalker)) e.fight.relocate(pathwalker, e.tile(Native950BAmascut.ARRIVAL), Native950BossFight.Relocate.TELEPORT);
    }
    void end() {
        if (e.battle.closed()) return;
        clearP5();
        clearP6();
        if (throneTumeken != null && Native950BossBattle.of(throneTumeken) == e.battle && e.complete) { /* Tumeken stays for the ending */ }
    }
    void afterKill() { }
    void moved(Player p) { }
    void forget(Player p) { if (p == pathwalker && !lightTaken) pathwalker = e.enrage >= 2000 ? null : pathwalker; }
}
