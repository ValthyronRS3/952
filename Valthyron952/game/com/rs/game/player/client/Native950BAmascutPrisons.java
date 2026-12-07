package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/**
 * BOSSES10 amascut: phases 2 and 4 (Strategies "Phase 2"/"Phase 4", Enrage Mode "Phase 2"/"Phase 4"). Two gateways, each
 * guarded by a gatekeeper gorilla akh, lead into the prison of one of Tumeken's bau: a chainwarden mage akh, three chains and
 * the echo. Chains that fall must be cleansed at the deity's altar in the main arena; three cleanses free the echo, whose
 * Fragment of Tumeken is carried back and used to empower the altar, staggering Amascut. Both fragments end the phase.
 */
final class Native950BAmascutPrisons {
    static final int APMEKEN = 0, CRONDIS = 1, HET = 2, SCABARAS = 3;
    static final String[] GOD = {"Apmeken", "Crondis", "Het", "Scabaras"};
    /** Plain, corrupted (Cleanse), cleansed (Empower), empowered altar ids per deity (cache names, dossier). */
    static final int[][] ALTARS = {{133709, 133710, 133711, 133712}, {133714, 133715, 133716, 133717}, {133719, 133720, 133721, 133722}, {133724, 133725, 133726, 133727}};
    /** Altar south-west tiles in the south wall (map scan: Crondis 2253, Het 2261, Scabaras 2279, Apmeken 2287; rotation 2). */
    static final int[] ALTAR_X = {2287, 2253, 2261, 2279};
    static final int ALTAR_Y = 1919;
    static final int[] ECHO = {Native950BAmascut.ECHO_APMEKEN, Native950BAmascut.ECHO_CRONDIS, Native950BAmascut.ECHO_HET, Native950BAmascut.ECHO_SCABARAS};
    /**
     * Prison rooms (source coordinates in the x2368-2431 column). The wiki does not say which room belongs to which bau
     * (APPROXIMATED, APX-amascut-prison-rooms): {exitX, exitY, arrivalX, arrivalY, wardenX, wardenY, chain1X, chain1Y, chain2X,
     * chain2Y, chain3X, chain3Y, echoX, echoY, minX, minY, maxX, maxY}.
     */
    static final int[][] ROOMS = {
        /* Apmeken  (room D) */ {2399, 2056, 2399, 2058, 2399, 2063, 2397, 2080, 2399, 2079, 2401, 2080, 2399, 2082, 2383, 2056, 2415, 2082},
        /* Crondis  (room A) */ {2399, 1864, 2399, 1866, 2399, 1875, 2397, 1879, 2399, 1880, 2401, 1879, 2399, 1881, 2388, 1864, 2410, 1881},
        /* Het      (room C) */ {2399, 1992, 2399, 1994, 2399, 2000, 2397, 2024, 2399, 2023, 2401, 2024, 2399, 2026, 2380, 1992, 2418, 2027},
        /* Scabaras (room B) */ {2399, 1925, 2399, 1927, 2399, 1934, 2395, 1951, 2399, 1950, 2403, 1951, 2399, 1952, 2380, 1925, 2418, 1952}};
    /** Gateway 133707 (3x3) south-west tiles in the west and east wall alcoves, the tile in front of each, and the gorilla posts. */
    static final int[][] GATEWAYS = {{2242, 1931, 2246, 1932}, {2298, 1931, 2296, 1932}};
    /** Pyramids (crocodile demons emerge) and the staircase (felines, lightstealers): APPROXIMATED (APX-amascut-spawn-points). */
    static final int[][] PYRAMIDS = {{2250, 1940}, {2292, 1940}};
    static final WorldTile STEPS = new WorldTile(2271, 1944, 0);

    final class Prison {
        final int side, god;
        final int[] room;
        final List<Native950BAmascutAdd> gorillas = new ArrayList<>();
        Native950BAmascutAdd warden;
        final Native950BAmascutAdd[] chains = new Native950BAmascutAdd[3];
        NPC echo;
        int cleanses;
        boolean freed, liberated, delivered;
        Native950BossObjects.Handle gateway, exit, altar;
        long nextHazard;
        boolean hazardWest;
        Prison(int side, int god) { this.side = side; this.god = god; this.room = ROOMS[god]; }
        String echoName() { return "Echo of " + GOD[god]; }
        boolean inside(WorldTile source) { return source != null && source.getX() >= room[14] && source.getX() <= room[16] && source.getY() >= room[15] && source.getY() <= room[17]; }
        boolean gorillasDead() { for (Native950BAmascutAdd g : gorillas) if (!g.dead) return false; return true; }
    }

    final Native950BAmascutEncounter e;
    final List<Prison> prisons = new ArrayList<>();
    int phase;
    long deadline = -1, remaining = -1, staggerUntil = -1, nextFeline, nextScarab, carriedSince = -1;
    boolean capHit, salawaSent;
    Player carrier;
    Prison carried;
    NPC fragment;
    long fragmentUntil = -1;
    // Apmeken's Burden (phase 2)
    Player burden;
    int burdenStacks;
    long burdenNext = -1, burdenEnds = -1;
    final Map<Integer, Native950BossObjects.Handle> altars = new HashMap<>();

    Native950BAmascutPrisons(Native950BAmascutEncounter e) { this.e = e; }

    long now() { return Native950BossClock.now(); }
    int c(String n) { return Native950BAmascutData.constant(n); }

    void begin(int phase) {
        this.phase = phase;
        prisons.clear();
        capHit = false; salawaSent = false; carrier = null; carried = null; staggerUntil = -1;
        deadline = now() + Native950BAmascutData.value("destructionTicks", e.enrage); remaining = -1;
        int west = phase == 2 ? APMEKEN : SCABARAS, east = phase == 2 ? CRONDIS : HET;   // "Echo of Apmeken appears in the western gateway ..."
        prisons.add(new Prison(0, west));
        prisons.add(new Prison(1, east));
        boolean carapace = phase == 4;
        for (Prison p : prisons) {
            int[] g = GATEWAYS[p.side];
            p.gateway = e.battle.placeObject(Native950BAmascut.GATEWAY_ENTER, 10, 0, new WorldTile(g[0], g[1], 0), 0);
            int guards = e.enrage >= 4000 ? 2 : 1;                                   // "At 4,000% enrage, each gate is now protected by two gorilla akhs"
            for (int i = 0; i < guards; i++) {
                Native950BAmascutAdd gorilla = e.spawnAdd(Native950BAmascutAdd.Kind.GORILLA, new WorldTile(g[2], g[3] + (i == 0 ? 0 : 2), 0), p.side);
                gorilla.carapace = carapace;
                if (e.enrage >= 4000 && !e.players().isEmpty()) gorilla.fixate = e.battle.random().pick(e.players());   // "fixate on a player" at 4,000%
                p.gorillas.add(gorilla);
            }
            int[] r = p.room;
            p.exit = e.battle.placeObject(Native950BAmascut.GATEWAY_EXIT, 10, 0, new WorldTile(r[0], r[1], 0), 0);
            p.warden = e.spawnAdd(Native950BAmascutAdd.Kind.CHAINWARDEN, new WorldTile(r[4], r[5], 0), p.side);
            p.warden.carapace = carapace;
            for (int i = 0; i < 3; i++) {
                p.chains[i] = e.spawnAdd(Native950BAmascutAdd.Kind.CHAIN, new WorldTile(r[6 + i * 2], r[7 + i * 2], 0), p.side);
                p.chains[i].carapace = carapace;
            }
            p.echo = e.battle.place(ECHO[p.god], new WorldTile(r[12], r[13], 0));
            setAltar(p.god, 1);                                                     // "the Altar of Crondis and the Altar of Apmeken will also become interactable"
            p.nextHazard = now() + Native950BAmascutData.value("prisonHazardDelay", e.enrage);
        }
        if (phase == 2) {
            crocodiles();
            List<Player> arena = e.fighters();                                    // "cannot activate if no players are in the arena"
            if (!arena.isEmpty()) giveBurden(e.battle.random().pick(arena));
        }
        nextFeline = now() + c("felineInterval");
        nextScarab = phase == 4 ? now() + c("scarabInterval") : Long.MAX_VALUE;
    }

    void setAltar(int god, int state) {
        Native950BossObjects.Handle h = altars.get(god);
        if (h != null && h.live()) { h.replace(ALTARS[god][state]); return; }
        altars.put(god, e.battle.placeObject(ALTARS[god][state], 10, 2, new WorldTile(ALTAR_X[god], ALTAR_Y, 0), 0));
    }
    int altarState(int god) {
        Native950BossObjects.Handle h = altars.get(god);
        if (h == null || !h.live()) return 0;
        int id = h.object().getId();
        for (int s = 0; s < 4; s++) if (ALTARS[god][s] == id) return s;
        return 0;
    }

    void crocodiles() {
        for (int[] p : PYRAMIDS) e.spawnAdd(Native950BAmascutAdd.Kind.CROCODILE, new WorldTile(p[0], p[1], 0), -1);
        if (e.enrage >= 4000) e.spawnAdd(Native950BAmascutAdd.Kind.CROCODILE, STEPS, -1);  // "the additional one spawning from the southern staircase"
    }

    boolean staggered() { return staggerUntil >= 0 && now() < staggerUntil; }
    boolean wardenAlive(int side) { for (Prison p : prisons) if (p.side == side) return p.warden != null && !p.warden.dead; return false; }

    Prison prison(int side) { for (Prison p : prisons) if (p.side == side) return p; return null; }
    /** Index of the prison the player stands in, else -1. */
    int inPrison(Player p) {
        WorldTile s = e.source(p);
        for (Prison pr : prisons) if (pr.inside(s)) return pr.side;
        if (s != null && Native950BAmascut.PRISONS.contains(s)) for (int god = 0; god < 4; god++) {
            int[] r = ROOMS[god]; if (s.getX() >= r[14] && s.getX() <= r[16] && s.getY() >= r[15] && s.getY() <= r[17]) return 10 + god;
        }
        return -1;
    }
    List<Player> inside(int side) {
        List<Player> out = new ArrayList<>();
        Prison pr = prison(side);
        for (Player p : e.players()) if (pr != null ? pr.inside(e.source(p)) : inPrison(p) == side) out.add(p);
        return out;
    }

    // ------------------------------------------------------------------ tick
    void tick() {
        long now = now();
        if (staggerUntil >= 0 && now >= staggerUntil) recover();
        if (!staggered() && deadline >= 0 && now >= deadline) destruction();
        burdenTick();
        fragmentTick();
        for (Prison p : prisons) {
            if (p.delivered) for (Player q : inside(p.side)) if ((now - e.phaseStart) % c("finalInterval") == 0) e.hazard(q, "Collapsed prison");
            if (e.enrage > 0 && !p.delivered && now >= p.nextHazard) prisonHazard(p);
        }
        if (now >= nextFeline) {                                                   // "continuously spawn" (at most six alive: APX-amascut-feline-interval)
            nextFeline = now + c("felineInterval");
            if (e.adds(Native950BAmascutAdd.Kind.FELINE).size() < 6) e.spawnAdd(Native950BAmascutAdd.Kind.FELINE, STEPS, -1);
        }
        if (now >= nextScarab) { nextScarab = now + c("scarabInterval"); scarab(); }
        if (e.enrage >= 100 && phase == 2 && carrier != null && !salawaSent && carriedSince >= 0 && now - carriedSince >= 20) {
            salawaSent = true;                                                    // "A trio of lightstealer salawa akhs will spawn ... if players take too long"
            for (int i = 0; i < 3; i++) { Native950BAmascutAdd s = e.spawnAdd(Native950BAmascutAdd.Kind.SALAWA, STEPS, -1); s.fixate = carrier; }
        }
        if (e.enrage > 0 && carrier != null && e.inMain(carrier) && (now - carriedSince) % (2 * Native950BAmascutData.value("prisonHazardDelay", e.enrage)) == 0)
            arenaWaves();
    }

    /** Explosive scarabs "appear on top of any NPC, barring Amascut herself". */
    void scarab() {
        List<Native950BAmascutAdd> hosts = new ArrayList<>();
        for (Native950BAmascutAdd a : e.adds) if (!a.dead && a.npc != null && e.inMain(a.npc) && a.kind != Native950BAmascutAdd.Kind.EXPLOSIVE) hosts.add(a);
        if (e.adds(Native950BAmascutAdd.Kind.EXPLOSIVE).size() >= 8) return;
        WorldTile at = hosts.isEmpty() ? STEPS : e.source(hosts.get(e.battle.random().between(0, hosts.size() - 1)).npc);
        e.spawnAdd(Native950BAmascutAdd.Kind.EXPLOSIVE, at, -1);
    }

    /** EM prison hazards: soulfire waves (Crondis P2, Scabaras P4) or Devourer's shockwaves (Apmeken P2, Het P4), alternating halves. */
    void prisonHazard(Prison p) {
        int delay = Native950BAmascutData.value("prisonHazardDelay", e.enrage);
        p.nextHazard = now() + delay * 2L;
        p.hazardWest = !p.hazardWest;
        boolean soulfire = p.god == CRONDIS || p.god == SCABARAS;
        String attack = soulfire ? "Soulfire wave" : "Devourer's shockwave";
        List<WorldTile> tiles = new ArrayList<>();
        int mid = (p.room[14] + p.room[16]) / 2;
        for (int x = p.room[14]; x <= p.room[16]; x++) for (int y = p.room[15] + 3; y <= p.room[17]; y++)
            if (p.hazardWest ? x <= mid : x > mid) tiles.add(e.tile(x, y));
        Native950BossAttack.Builder a = Native950BAmascutData.builder(attack, Native950BAmascutData.enrageDamage(e.enrage)).onLand(l -> {
            if (l.result() != null && l.result().applied()) {
                e.corrupt(l.target());
                if (!soulfire) e.fight.defensiveReset(l.target(), 10);
            }
        });
        e.battle.hazardTiles(tiles, a.build(), delay);
    }

    /** "soulfire waves will endlessly spawn in the main arena until the fragment is delivered" (EM): alternating north/south halves. */
    void arenaWaves() {
        int delay = Native950BAmascutData.value("prisonHazardDelay", e.enrage);
        boolean north = ((now() - carriedSince) / (2L * delay)) % 2 == 0;
        List<WorldTile> tiles = new ArrayList<>();
        for (int x = 2245; x <= 2297; x++) for (int y = 1922; y <= 1943; y++) if (north ? y >= 1933 : y < 1933) tiles.add(e.tile(x, y));
        e.battle.hazardTiles(tiles, Native950BAmascutData.attack("Soulfire wave", Native950BAmascutData.enrageDamage(e.enrage)), delay);
    }

    void destruction() {
        deadline = -1;
        Native950BAmascutVoice.amascut(e, "DESTRUCTION!");   // BOSSAUTH zamorak: + voice (transcript)
        for (Player p : e.players()) e.battle.hazardHit(p, Native950BAmascutData.instakill("Devourer's destruction"));
        deadline = now() + Native950BAmascutData.value("destructionTicks", e.enrage);
    }

    // ------------------------------------------------------------------ Apmeken's Burden
    void giveBurden(Player p) {
        if (burden != null && burden != p) Native950BAmascutStatus.burdenOff(burden);   // BOSSAUTH zamorak: the bar entry moves with the burden
        burden = p; burdenStacks = 0;
        burdenNext = now() + c("burdenInterval");
        burdenEnds = now() + Native950BAmascutData.value("burdenTicks", e.enrage);
        p.sendMessage("<col=ff0000>Amascut marks you with Apmeken's Burden.</col>");
        Native950GatheringPopups.centre(p, "<col=ff0000>Amascut marks you with Apmeken's Burden.</col>", false);   // BOSSAUTH zamorak: transcript pop-up
        Native950BAmascutStatus.burden(p, 0, (int) (burdenEnds - now()));   // BOSSAUTH zamorak: debuff 51848 with its countdown, stacks on varp 12268
    }
    /** BOSSAUTH zamorak: the burden ends (expiry, death, leaving, the eighth stack): its bar entry goes with it. */
    void burdenEnded() { Native950BAmascutStatus.burdenOff(burden); burden = null; }
    void burdenTick() {
        if (burden == null) return;
        if (burden.isDead() || burden.hasFinished() || !e.players().contains(burden) || now() >= burdenEnds) { burdenEnded(); return; }
        if (now() < burdenNext) return;
        for (Player q : e.fighters())                                          // "Can be transferred to another player by standing within 1 square"
            if (q != burden && Native950BAmascutEncounter.distance(q, burden) <= 1) {   // (passes on its 1.8 s pulse: APX-amascut-burden-pass)
                long ends = burdenEnds;
                giveBurden(q); burdenEnds = ends;
                Native950BAmascutStatus.burden(q, 0, (int) (burdenEnds - now()));   // BOSSAUTH zamorak: the transferred burden keeps its timer; "This will reset the stack counter"
                return;
            }
        burdenNext = now() + c("burdenInterval");
        burdenStacks++;
        Native950BAmascutStatus.stacks(burden, Native950BAmascutStatus.VARP_BURDEN, burdenStacks);   // BOSSAUTH zamorak
        if (burdenStacks >= c("burdenMaxStacks")) { Player doomed = burden; burdenEnded(); e.battle.hazardHit(doomed, Native950BAmascutData.instakill("Apmeken's Burden")); return; }
        if (e.status.immune(burden)) return;   // BOSSAUTH zamorak: Recently Resurrected "Immunity to damage"
        Native950BossAttack base = Native950BAmascutData.attack("Apmeken's Burden");
        int lp = base.minLifePoints() + (burdenStacks - 1) * c("burdenGrowth");
        lp = (int) Math.round(lp * Native950BAmascutData.enrageDamage(e.enrage));
        e.battle.hazardHit(burden, Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Apmeken's Burden").hardness(Native950BossAttack.Hardness.SOFT)
            .range(lp, lp).oversized().build());
    }

    // ------------------------------------------------------------------ chains, altars, echoes, fragments
    void chainDowned(Native950BAmascutAdd chain) { }

    void addDied(Native950BAmascutAdd a) { }

    boolean ownsObject(Player p, WorldObject o) {
        if (phase != 2 && phase != 4 || e.phase != phase) return false;
        for (Prison pr : prisons) {
            if (pr.gateway != null && pr.gateway.live() && Native950BAmascutEncounter.same(o, pr.gateway.object())) return true;
            if (pr.exit != null && pr.exit.live() && Native950BAmascutEncounter.same(o, pr.exit.object())) return true;
        }
        for (Native950BossObjects.Handle h : altars.values()) if (h.live() && Native950BAmascutEncounter.same(o, h.object())) {
            int id = o.getId();
            for (int[] ids : ALTARS) if (id == ids[1] || id == ids[2]) return true;
        }
        return false;
    }

    void useObject(Player p, WorldObject o) {
        for (Prison pr : prisons) {
            if (pr.gateway != null && pr.gateway.live() && Native950BAmascutEncounter.same(o, pr.gateway.object())) { enter(p, pr); return; }
            if (pr.exit != null && pr.exit.live() && Native950BAmascutEncounter.same(o, pr.exit.object())) { exit(p, pr); return; }
        }
        for (Map.Entry<Integer, Native950BossObjects.Handle> h : altars.entrySet()) if (h.getValue().live() && Native950BAmascutEncounter.same(o, h.getValue().object())) {
            int god = h.getKey(), state = altarState(god);
            if (state == 1) cleanse(p, god);
            else if (state == 2) empower(p, god);
            return;
        }
    }

    void enter(Player p, Prison pr) {
        if (!e.inMain(p)) return;
        if (pr.delivered) { p.sendMessage("<col=ff0000>The gateway fails to function as the connection has collapsed.</col>"); return; }
        if (!pr.gorillasDead()) { p.sendMessage("<col=ff0000>The gateway is being protected by a gatekeeper.</col>"); return; }
        if (e.held.containsKey(p)) {                                               // "scarabs must be thrown inside of the gateway"
            long fuse = e.held.remove(p);
            p.sendMessage("The Scarab is sucked into portal.");
            Native950GatheringPopups.centre(p, "The Scarab is sucked into portal.", false);   // BOSSAUTH zamorak: transcript pop-up
            Native950BAmascutAdd s = e.spawnAdd(Native950BAmascutAdd.Kind.EXPLOSIVE, new WorldTile(pr.room[2], pr.room[3] + 1, 0), pr.side);
            e.subdue(s); s.fuseAt = fuse;
            return;
        }
        e.fight.relocate(p, e.tile(pr.room[2], pr.room[3]), Native950BossFight.Relocate.TELEPORT);
    }

    void exit(Player p, Prison pr) {
        int[] g = GATEWAYS[pr.side];
        e.fight.relocate(p, e.tile(g[2], g[3] - 2), Native950BossFight.Relocate.TELEPORT);
    }

    Prison prisonOf(int god) { for (Prison pr : prisons) if (pr.god == god) return pr; return null; }

    void cleanse(Player p, int god) {
        Prison pr = prisonOf(god);
        if (pr == null || pr.freed) return;
        Native950BAmascutAdd down = null;
        for (Native950BAmascutAdd ch : pr.chains) if (ch != null && ch.downed && !ch.removed) { down = ch; break; }
        if (down == null) {                                                         // "the process will backfire and deal 2,500 damage to the entire team"
            for (Player q : e.players()) {
                q.sendMessage("<col=ff0000>" + p.getDisplayName() + " has attempted to cleanse the corruption imprisoning the Echo of " + GOD[god] + " but it has backfired!</col>");
                e.hazard(q, "Cleanse backfire");
            }
            return;
        }
        down.removed = true;
        e.removeAdd(down);
        pr.cleanses++;
        for (Player q : e.players()) q.sendMessage("<col=00ff00>" + p.getDisplayName() + " has broken a chain that was imprisoning the Echo of " + GOD[god] + "!</col>");
        if (pr.cleanses >= 3) {
            pr.freed = true;
            setAltar(god, 2);
            if (pr.echo != null) Native950BossPresentation.say(pr.echo, "Free me... You may have my blessing.", e.battle);
        }
    }

    boolean ownsNpc(Player p, NPC n) {
        for (Prison pr : prisons) if (n == pr.echo) return true;
        return false;
    }

    void interactNpc(Player p, NPC n) {
        for (Prison pr : prisons) if (n == pr.echo) { liberate(p, pr); return; }
    }

    void liberate(Player p, Prison pr) {
        // BOSSAUTH zamorak: both lines also raise the transcript's warning pop-up
        if (!pr.freed) { p.sendMessage("<col=eb2f2f>There are chains keeping the echo imprisoned.</col>"); Native950GatheringPopups.centre(p, "There are chains keeping the echo imprisoned.", true); return; }
        if (carrier == p) { p.sendMessage("<col=eb2f2f>A fragment of Tumeken is following you...</col>"); Native950GatheringPopups.centre(p, "A fragment of Tumeken is following you...", true); return; }
        if (pr.liberated || carrier != null) return;
        pr.liberated = true;
        carrier = p; carried = pr; carriedSince = now();
        fragmentUntil = now() + c("fragmentFollowTicks");
        // BOSSAUTH zamorak: Blessing of <god> (Infobox Buff 51842-51845): "liberating the echo ... A fragment of Tumeken follows the player", 30 seconds
        Native950BAmascutStatus.show(p, Native950BAmascutStatus.BLESSING[pr.god], c("fragmentFollowTicks"));
        fragment = e.battle.place(Native950BAmascut.FRAGMENT, e.source(p));
        e.fight.lockAbilities(p, Native950BossPlayer.AbilityClass.MOBILITY, c("fragmentFollowTicks"));   // "Movement abilities will be disabled"
        if (phase == 2 && pr.god == CRONDIS) crocodiles();                     // "the second batch whenever Crondis's Fragment of Tumeken is liberated"
    }

    void fragmentTick() {
        if (carrier == null) return;
        if (carrier.isDead() || carrier.hasFinished() || !e.players().contains(carrier) || now() >= fragmentUntil) { dropFragment(); return; }
        if (fragment != null) {
            WorldTile behind = new WorldTile(carrier.getX(), carrier.getY() - 1, carrier.getPlane());
            if (!behind.matches(fragment)) fragment.setNextWorldTile(behind);
        }
    }

    /** BOSSAUTH zamorak: the carrier's Blessing entry comes off the bar with the fragment. */
    void blessingOff() { if (carrier != null && carried != null) Native950BAmascutStatus.hide(carrier, Native950BAmascutStatus.BLESSING[carried.god]); }

    /** The fragment returns to its echo when the 30 seconds run out or the carrier leaves (APX-amascut-fragment-expiry). */
    void dropFragment() {
        blessingOff();   // BOSSAUTH zamorak
        if (carried != null) carried.liberated = false;
        if (fragment != null && Native950BossBattle.of(fragment) == e.battle) e.battle.remove(fragment);
        fragment = null; carrier = null; carried = null; carriedSince = -1; salawaSent = false;
    }

    void empower(Player p, int god) {
        Prison pr = prisonOf(god);
        if (pr == null || carrier != p || carried != pr) return;
        pr.delivered = true;
        blessingOff();   // BOSSAUTH zamorak: the blessing is spent on the altar
        if (fragment != null && Native950BossBattle.of(fragment) == e.battle) e.battle.remove(fragment);
        fragment = null; carrier = null; carried = null; carriedSince = -1; salawaSent = false;
        setAltar(god, 3);
        if (pr.gateway != null) pr.gateway.remove();
        stagger();
    }

    /** "Using the altar's power on Amascut will briefly stun her, temporarily stopping the destruction sequence". */
    void stagger() {
        Native950BAmascutVoice.amascut(e, "EURGH");
        Native950BAmascutVisuals.animate(e.fight, "boss.stagger");                          // BOSSES10-VIS
        if (deadline >= 0) remaining = Math.max(1, deadline - now());
        deadline = -1;
        staggerUntil = now() + c("staggerTicks");
        if (allDelivered() && capHit) { finish(); }
    }
    boolean allDelivered() { for (Prison p : prisons) if (!p.delivered) return false; return !prisons.isEmpty(); }

    void recover() {
        staggerUntil = -1;
        e.fight.say("Ugh...");
        Native950BAmascutVisuals.animate(e.fight, "boss.recover");                          // BOSSES10-VIS
        if (allDelivered()) { finish(); return; }
        deadline = now() + (remaining > 0 ? remaining : Native950BAmascutData.value("destructionTicks", e.enrage));
        int ep = e.epoch, ph = phase;                                                       // BOSSES10-VIS: back to the channel after the 3-tick recovery
        e.battle.after(RECOVER_TICKS, "Amascut channel resumes", b -> { if (ep == e.epoch && phase == ph && e.phase == ph && !staggered() && e.live()) Native950BAmascutVisuals.animate(e.fight, "boss.channel"); });
    }
    /** BOSSES10-VIS: the recovery sequence (36869) lasts 90 client cycles = 3 ticks. */
    static final int RECOVER_TICKS = 3;

    /** "When phased via health cap, Amascut will be immune to all incoming damage for 1 tick." */
    void capReached() {
        capHit = true;
        if (allDelivered()) finish();
    }

    void finish() {
        if (e.phase != phase) return;
        e.afterPrisons();
    }

    /** Clears the prison contents; P4 explosive scarabs flip over at the start of phase 5 (handled by the finale). */
    void end() {
        for (Prison p : prisons) {
            if (p.gateway != null) p.gateway.remove();
            if (p.exit != null) p.exit.remove();
            if (p.echo != null && Native950BossBattle.of(p.echo) == e.battle) e.battle.remove(p.echo);
            for (Player q : inside(p.side)) exit(q, p);
        }
        for (Native950BAmascutAdd a : new ArrayList<>(e.adds))
            if (a.kind != Native950BAmascutAdd.Kind.EXPLOSIVE && a.kind != Native950BAmascutAdd.Kind.VOLATILE) e.removeAdd(a);
        if (fragment != null && Native950BossBattle.of(fragment) == e.battle) e.battle.remove(fragment);
        blessingOff();   // BOSSAUTH zamorak
        Native950BAmascutStatus.burdenOff(burden);
        fragment = null; carrier = null; carried = null; burden = null; deadline = -1; staggerUntil = -1;
        prisons.clear();
        phase = 0;
    }

    void moved(Player p) { }
    void forget(Player p) { if (carrier == p) dropFragment(); if (burden == p) burdenEnded(); }
}
