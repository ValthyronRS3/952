package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BOSSES10 amascut acceptance: two real sessions (encrypted inputs) enter through the Golden Palace doors, fight the normal
 * mode through all five phases (phase-1 rotation from the wiki, forced phase at 160 ticks, prisons, gorillas, chainwardens,
 * chains, cleanse/backfire, liberate, fragment, empower, carapace and scarab throws, fragments, snuff interception, Tumeken,
 * the God of Destruction, the kill), get five loot piles in the treasure chest, KC and the chest claim; then an enrage-mode
 * instance is driven through phases 6 and 7. Later phases are reached with accelerated LP fixtures (as the Telos acceptance).
 */
public final class Native950BAmascutAcceptance {
    static int checks;
    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); System.out.println("ok " + checks + " " + why); }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true"); System.setProperty(Native950World.SPAWNS_PROPERTY, "true"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            double unit = Double.parseDouble(System.getProperty("amascut.unit", "0.5"));   // a second live seed: -Damascut.unit=0.3
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(unit));
            Native950World w = Native950World.getInstance(); w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-amascut-acceptance-"));
            w.execute(() -> { run(w, store); return null; }).get(1800, TimeUnit.SECONDS);
            System.out.println("PASS Native950BAmascutAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }

    static Native950BossSeamAcceptance.Client a, b;
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void safe(int n) { for (int i = 0; i < n; i++) { heal(a.player); if (b != null) heal(b.player); tick(1); } }
    static void heal(Player p) { if (p != null && !p.isDead()) { p.setHitpoints(50000); p.getPrayer().restorePrayer(990); } }
    static void reply(Native950BossSeamAcceptance.Client c, int component) { Native950BAraxxorAcceptance.reply(c, component); }
    /**
     * BOSSAUTH zamorak: Transcript:Golden Palace (scenery) - "Private encounter" -> "Start new encounter." -> "Choose difficulty."
     * "Normal mode." / "Enrage mode." (720 "Choose enrage mode.", row = the enrage) -> the instance system window -> Start.
     */
    static void privateEncounter(Native950BossSeamAcceptance.Client c, int enrage) {
        WorldObject door = Native950BossSeamAcceptance.objectAt(Native950BAmascut.DOOR, Native950BAmascut.DOOR_TILE);
        c.object(door, 2, Native950BAmascut.DOOR_OPEN); Native950BossSeamAcceptance.tick(4);
        reply(c, 8); Native950BossSeamAcceptance.tick(3);
        if (enrage <= 0) { reply(c, 8); Native950BossSeamAcceptance.tick(3); }
        else {
            reply(c, 13); Native950BossSeamAcceptance.tick(3);
            int row = java.util.Arrays.binarySearch(Native950BAmascut.ENRAGES, enrage);
            Native950BZamorakAuthenticityAcceptance.select720(c, row); Native950BossSeamAcceptance.tick(3);
        }
        Native950BossInstanceWindowAcceptance.startOpen(c); Native950BossSeamAcceptance.tick(6);
    }
    static void prepare(Player p) {
        for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(p, skill, 99);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1277, 1));
        p.getAppearence().generateAppearenceData();
        p.getCombatDefinitions().setAutoRetaliate(false);
        heal(p);
    }
    static WorldObject live(Native950BossObjects.Handle h) { return h == null || !h.live() ? null : h.object(); }
    static void hit(Native950World w, Native950BossSeamAcceptance.Client c, NPC n, int lp) { w.nativeCombat().abilityHit(c.player, n, Math.max(1, lp / 10), false, Hit.HitLook.RANGE_DAMAGE, 1); }
    /** Leaves an NPC one engine HP from death, then hits it. */
    static void finish(Native950World w, Native950BossSeamAcceptance.Client c, NPC n) { n.setHitpoints(1); hit(w, c, n, 1000); tick(1); }
    static void goTo(Native950BossSeamAcceptance.Client c, Native950BAmascutEncounter e, int x, int y) { c.move(e.tile(x, y)); }

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        Native950BAmascut m = (Native950BAmascut) Native950BossRegistry.module("amascut");
        check(m != null, "Amascut module registered " + Native950BossRegistry.failures());
        m.verifyCacheBindings();
        check(true, "profiles, 102 cache pins, presentation rows, loot tables, home and arrival floors verified");
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0)); w.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(w, "amascuta", 1, new int[]{71, 73, 79, 83}, Native950BAmascut.OUTSIDE, content, store, bank);
        b = new Native950BossSeamAcceptance.Client(w, "amascutb", 2, new int[]{11, 13, 17, 19}, new WorldTile(3158, 2730, 0), content, store, bank);
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        try {
            prepare(a.player); prepare(b.player);
            normalMode(w, m);
            enrageMode(w, m);
            check(Native950BossHooks.failures().isEmpty(), "no isolated hook failures " + Native950BossHooks.failures());
            a.healthy("Amascut"); b.healthy("Amascut");
        } finally {
            w.releaseForTest(a.session); a.released = true;
            w.releaseForTest(b.session); b.released = true;
        }
    }

    // =====================================================================================================================
    static void normalMode(Native950World w, Native950BAmascut m) {
        check(Native950BossLairState.value(a.player, Native950BAmascut.DOOR_BIT) == Native950BAmascut.DOOR_VALUE, "login publishes Golden Palace varbit 58246=138 (Eclipse of the Heart treated complete)");
        WorldObject door = Native950BossSeamAcceptance.objectAt(Native950BAmascut.DOOR, Native950BAmascut.DOOR_TILE);
        check(door != null, "Golden Palace doors 133757 at 3153,2726");
        privateEncounter(a, 0); safe(2);   // BOSSAUTH zamorak: the transcript's menus and the 1591 window
        Native950BossInstances.Session s = Native950BossInstances.of(a.player);
        check(s != null && Native950BAmascut.KEY.equals(s.key()) && !s.settings().hardMode, "encrypted Private encounter builds a normal-mode instance");
        Native950BAmascutEncounter e = m.encounter(a.player);
        check(e != null && e.enrage == 0 && e.npc != null && e.npc.getId() == 18879, "Amascut, the Devourer (18879) spawned");
        check(e.fight.maxLifePoints() == 4000000, "normal mode 4,000,000 life points " + e.fight.maxLifePoints());
        check(e.source(a.player).matches(Native950BAmascut.ARRIVAL), "arrival in the south-west of the arena " + e.source(a.player));
        check(e.source(e.npc).matches(Native950BAmascutEncounter.HOME), "Amascut stationary in the arena centre");
        b.object(door, 3, Native950BAmascut.DOOR_OPEN); safe(3);
        b.text("amascuta"); safe(6);
        check(Native950BossInstances.of(b.player) == s, "Join private encounter admits the second player by name");
        // Divine Protection: "players are allowed one safe death per instance in normal mode"
        check(m.safeDeath(b.player) != null && e.tile(Native950BAmascut.ARRIVAL).matches(m.respawnTile(b.player)), "normal mode: the first death is safe and respawns in the arena");
        e.battle.hazardHit(b.player, Native950BAmascutData.instakill("Devourer's destruction"));
        for (int i = 0; i < 20 && (b.player.isDead() || !e.inMain(b.player)); i++) { heal(a.player); tick(1); }
        check(!b.player.isDead() && Native950BossInstances.of(b.player) == s && e.inMain(b.player), "Divine Protection returns the player to the arena " + e.source(b.player));
        check(m.safeDeath(b.player) == null, "the Divine Protection stack is consumed; a second death is unsafe");
        safe(24);
        check(e.introduced && e.phase == 0, "intro lines play; Amascut waits for a player within ten squares");

        // ---------------- phase 1 rotation (wiki "Attack Rotation (per phase)")
        goTo(a, e, 2262, 1932); safe(3);
        check(e.phase == 1 && e.tank == a.player, "the first player within ten squares starts phase 1 as the base tank");
        long start = e.phaseStart;
        for (int i = 0; i < 200 && e.phase == 1; i++) safe(1);
        List<String> h = new ArrayList<>(e.history);
        List<String> expected = Arrays.asList("auto:2", "auto:2", "auto:2", "special:tri", "swipes:2>0", "auto:0", "auto:0", "special:scarab",
            "auto:0", "swipes:0>2", "auto:2", "special:crush", "auto:2", "auto:2", "swipes:2>0", "special:triple", "auto:0", "auto:0", "auto:0",
            "special:tri", "swipes:0>2");
        check(h.size() >= expected.size() && h.subList(0, expected.size()).equals(expected), "phase-1 rotation matches the wiki order " + h);
        String enough = null; for (String x : h) if (x.startsWith("enough:")) enough = x;
        check(enough != null && Integer.parseInt(enough.substring(7)) >= 160, "Amascut forces phase 2 after 160 ticks (" + enough + ")");
        safe(4);
        check(e.phase == 2, "phase 2 begins: " + e.describe());

        // ---------------- Apmeken's Burden: a random arena player, stacks every 1.8 s, passes to a team-mate within one square
        Player marked = e.prisons.burden;
        check(marked != null, "phase 2 marks a player with Apmeken's Burden");
        int stacks0 = e.prisons.burdenStacks; safe(3);
        check(e.prisons.burden == null || e.prisons.burdenStacks > stacks0, "the burden gains a stack every 3 ticks");
        if (e.prisons.burden != null) {
            Native950BossSeamAcceptance.Client holder = e.prisons.burden == a.player ? a : b, other = holder == a ? b : a;
            other.move(new WorldTile(holder.player.getX() + 1, holder.player.getY(), holder.player.getPlane())); safe(3);
            check(e.prisons.burden == other.player && e.prisons.burdenStacks == 0, "standing within one square passes the burden and resets its stacks");
        }
        for (int i = 0; i < 15 && e.prisons.burden != null; i++) safe(1);
        check(e.prisons.burden == null, "the burden ends after 12 ticks in normal mode");
        // ---------------- phase 2: prisons
        prisonPhase(w, e, 2);
        for (int i = 0; i < 60 && e.phase == 2; i++) safe(1);
        check(e.phase == 3, "Amascut recovers from the second stagger and phase 3 resumes the rotation " + e.describe());

        // ---------------- phase 3: cap -> phase 4
        e.npc.setHitpoints(120001);
        goTo(a, e, 2262, 1932); a.npc(e.npc, 2); safe(2);
        hit(w, a, e.npc, 20000); safe(4);
        check(e.phase == 4, "reaching the 1,200,000 cap ends phase 3 " + e.describe());
        check(e.fight.lifePoints() == 1200000, "phase 3 stops exactly at 1,200,000 " + e.fight.lifePoints());

        // ---------------- phase 4: carapace and explosive scarabs
        Native950BAmascutPrisons.Prison west = e.prisons.prison(0);
        Native950BAmascutAdd gorilla = west.gorillas.get(0);
        check(gorilla.carapace && west.warden.carapace && west.chains[0].carapace, "phase-4 gorillas, chainwardens and chains have Carapace");
        goTo(a, e, 2248, 1932); a.clearSaid(); a.npc(gorilla.npc, 2); safe(3);
        check(a.said("protected by a rough carapace"), "attacking a carapace akh refuses with the wiki message " + a.messages());
        Native950BAmascutAdd scarab = e.spawnAdd(Native950BAmascutAdd.Kind.EXPLOSIVE, new WorldTile(2250, 1930, 0), -1); safe(2);
        goTo(a, e, 2251, 1930); a.npc(scarab.npc, 2); safe(2);
        finish(w, a, scarab.npc); safe(1);
        check(scarab.subdued && !scarab.dead, "a killed explosive scarab flips over (subdued) instead of dying fight=" + scarab.fight + " hp=" + scarab.npc.getHitpoints() + " dead=" + scarab.dead + " npcDead=" + scarab.npc.isDead() + " inBattle=" + (Native950BossBattle.of(scarab.npc) == e.battle));
        a.npc(scarab.npc, 1); safe(3);
        check(e.held.containsKey(a.player), "Grab picks the subdued scarab up");
        a.clearSaid(); a.npc(gorilla.npc, 2); safe(3);
        check(!gorilla.carapace && a.said("The explosive scarab cracks open the carapace."), "throwing the scarab cracks the gorilla's carapace");
        prisonPhase(w, e, 4);
        for (int i = 0; i < 60 && e.phase == 4; i++) safe(1);
        check(e.phase == 5, "both phase-4 bau restored: phase 5 " + e.describe());

        // ---------------- phase 5
        safe(4);
        check(e.adds(Native950BAmascutAdd.Kind.OBELISK).size() == 2 && e.finale.tumeken != null, "phase 5: two soul obelisks and Tumeken (Reform)");
        Native950BAmascutAdd obelisk = e.adds(Native950BAmascutAdd.Kind.OBELISK).get(0);
        check(obelisk.fight.lifePoints() <= obelisk.fight.maxLifePoints() / 2 + 3000, "soul obelisks spawn with half health " + obelisk.fight.lifePoints());
        // far fragment (Crondis, column 2254): one charger; the snuff strike targets the altar and the charger intercepts it
        List<WorldTile> strike = Native950BAmascutFinale.line(new WorldTile(Native950BAmascutEncounter.HOME.getX() + 1, Native950BAmascutEncounter.HOME.getY() - 1, 0), new WorldTile(2254, 1922, 0));
        goTo(a, e, 2254, 1922); goTo(b, e, strike.get(3).getX(), strike.get(3).getY());
        boolean intercepted = false; int lightstealers = 0;
        for (int i = 0; i < 120 && e.finale.charge[1] < 100; i++) {
            boolean bMarked = Native950BossStatus.stacks(b.player, "amascut-interceptor") > 0;   // the two players take turns in the strike's path
            WorldTile want = bMarked ? e.tile(2254, 1940) : e.tile(strike.get(3));
            if (!b.player.matches(want)) b.player.setNextWorldTile(want);
            if (bMarked) intercepted = true;
            for (Native950BAmascutAdd ls : e.adds(Native950BAmascutAdd.Kind.SALAWA)) { lightstealers++; e.fight.damageNpc(ls.npc, 100000, Hit.HitLook.REGULAR_DAMAGE); }   // the team kills the lightstealers
            safe(1);
        }
        check(intercepted, "a player standing in the strike's path intercepts it and is marked with Interceptor");
        check(lightstealers > 0, "lightstealer salawa akhs emerge while a fragment charges (" + lightstealers + ")");
        check(e.finale.charge[1] == 100, "standing in the far column charges the Crondis fragment " + Arrays.toString(e.finale.charge));
        check(!a.player.isDead() && !b.player.isDead(), "alternating interceptors survive every strike");
        a.clearSaid();
        goTo(a, e, 2268, 1936); a.npc(e.finale.tumeken, 1); safe(3);
        check(e.finale.reformed, "Reform with one charged fragment");
        for (int i = 0; i < 80 && e.finale.assaults < 4; i++) {
            if (e.finale.chosen != null && e.finale.assaulting) {
                List<WorldTile> line = e.finale.assaultLine();
                Native950BossSeamAcceptance.Client chosen = e.finale.chosen == a.player ? a : b, other = chosen == a ? b : a;
                if (!chosen.player.matches(e.tile(line.get(line.size() / 2)))) chosen.player.setNextWorldTile(e.tile(line.get(line.size() / 2)));
                if (!other.player.matches(e.tile(2250, 1925))) other.player.setNextWorldTile(e.tile(2250, 1925));
            }
            safe(1);
        }
        check(e.finale.assaults == 4 && e.finale.godStacks == 4, "four God of Destruction assaults (I AM. THE GOD. OF. DESTRUCTION.) " + e.describe());
        check(!a.player.isDead() && !b.player.isDead(), "the called players intercept every assault");
        for (int i = 0; i < 4; i++) e.finale.charge[i] = 100;
        safe(2);
        check(e.finale.finalDamage, "after the fourth fragment she takes 10,000 every two ticks");
        int kcA = Native950BossKillCount.kills(a.player, "amascut"), kcB = Native950BossKillCount.kills(b.player, "amascut");
        e.npc.setHitpoints(1500);
        goTo(a, e, 2268, 1928); a.npc(e.npc, 2); safe(2); hit(w, a, e.npc, 1000); hit(w, b, e.npc, 1000);
        for (int i = 0; i < 20 && !e.complete; i++) safe(1);
        check(e.complete && e.kneeling != null && e.kneeling.getId() == 17206, "Amascut kneels in defeat (17206 Talk to / Leave)");
        check(Native950BossKillCount.kills(a.player, "amascut") == kcA + 1 && Native950BossKillCount.kills(b.player, "amascut") == kcB + 1, "both damaging players gain one kill");
        List<Item> la = Native950BossRewardContainers.contents(a.player, "amascut"), lb = Native950BossRewardContainers.contents(b.player, "amascut");
        check(!la.isEmpty() && !lb.isEmpty(), "loot piles are stored in the treasure chest " + la + " / " + lb);
        check(Native950BossLairState.value(a.player, Native950BAmascut.CHEST_BIT) == 1, "the outside chest appears while loot is stored");
        boolean memoirs = false; for (Item i : la) if (i.getId() == 59321) memoirs = true;
        check(memoirs, "first kill: Memoirs of the Devourer is guaranteed");
        WorldObject chest = live(e.chest);
        check(chest != null && chest.getId() == 133750, "Amascut, the Devourer's Treasure appears");
        goTo(a, e, 2275, 1932); a.clearSaid(); a.object(chest, 1, 133750); safe(4);
        check(a.player.getDialogueManager().hasDialogue(), "Search opens the claim choice");
        reply(a, 13); safe(3);
        check(Native950BossRewardContainers.contents(a.player, "amascut").isEmpty() || Native950BossRewardContainers.contents(a.player, "amascut").size() < la.size(), "Send to bank claims the treasure");
        goTo(a, e, 2269, 1932); a.npc(e.kneeling, 3); safe(3); reply(a, 8); safe(4);
        check(Native950BossInstances.of(a.player) == null, "Leave on the kneeling Amascut exits the instance");
        check(a.player.matches(Native950BAmascut.OUTSIDE), "the exit is outside the palace " + a.player);
        Native950BossInstances.leave(b.player); safe(3);
    }

    /** Drives one prison phase: gorillas, gateways, chainwarden, chains, cleanses (plus one backfire), liberate, fragment, empower. */
    static void prisonPhase(Native950World w, Native950BAmascutEncounter e, int phase) {
        safe(2);
        check(e.prisons.prisons.size() == 2, "phase " + phase + ": two prisons");
        for (Native950BAmascutPrisons.Prison pr : new ArrayList<>(e.prisons.prisons)) {
            String god = Native950BAmascutPrisons.GOD[pr.god];
            WorldObject gate = live(pr.gateway);
            check(gate != null, god + " gateway placed");
            int[] g = Native950BAmascutPrisons.GATEWAYS[pr.side];
            for (Native950BAmascutAdd gor : pr.gorillas) {
                if (!gor.dead) {
                    a.clearSaid(); goTo(a, e, g[2], g[3] - 2); a.object(gate, 1, Native950BAmascut.GATEWAY_ENTER); safe(4);
                    check(a.said("The gateway is being protected by a gatekeeper."), god + ": the gatekeeper blocks the gateway " + a.messages());
                    gor.carapace = false;
                    a.npc(gor.npc, 2); safe(1); finish(w, a, gor.npc); safe(2);
                    check(gor.dead, god + ": gatekeeper gorilla akh killed");
                }
            }
            a.object(gate, 1, Native950BAmascut.GATEWAY_ENTER); safe(4);
            check(e.prisons.inPrison(a.player) == pr.side, god + ": Enter moves the player into the prison " + e.source(a.player));
            Native950BAmascutAdd chain0 = pr.chains[0];
            chain0.carapace = false;
            int before = chain0.fight.lifePoints();
            a.npc(chain0.npc, 2); safe(1); hit(w, a, chain0.npc, 5000); safe(1);
            check(chain0.fight.lifePoints() == before, god + ": chains are immune while the chainwarden lives");
            pr.warden.carapace = false;
            a.npc(pr.warden.npc, 2); safe(1); finish(w, a, pr.warden.npc); safe(2);
            check(pr.warden.dead, god + ": chainwarden mage akh killed");
            // a backfire: cleansing with no downed chain hurts the whole team
            WorldObject altar = live(e.prisons.altars.get(pr.god));
            check(altar != null && altar.getId() == Native950BAmascutPrisons.ALTARS[pr.god][1], god + ": altar is corrupted (Cleanse)");
            b.clearSaid(); goTo(b, e, Native950BAmascutPrisons.ALTAR_X[pr.god] + 1, 1922); b.object(altar, 1, altar.getId()); safe(4);
            check(b.said("but it has backfired!"), god + ": cleansing with no downed chain backfires " + b.messages());
            for (int i = 0; i < 3; i++) {
                Native950BAmascutAdd ch = pr.chains[i];
                ch.carapace = false;
                a.npc(ch.npc, 2); safe(1); ch.npc.setHitpoints(1); hit(w, a, ch.npc, 1000); safe(2);
                check(ch.downed && !ch.dead, god + ": chain " + i + " falls but does not disappear");
                b.clearSaid(); b.object(live(e.prisons.altars.get(pr.god)), 1, Native950BAmascutPrisons.ALTARS[pr.god][1]); safe(4);
                check(ch.removed && b.said("has broken a chain that was imprisoning the Echo of " + god + "!"), god + ": cleanse breaks chain " + i + " " + b.messages());
            }
            check(pr.freed && e.prisons.altarState(pr.god) == 2, god + ": three cleanses free the echo; the altar becomes Empower");
            goTo(a, e, pr.room[12], pr.room[13] - 1); a.npc(pr.echo, 1); safe(3);
            check(e.prisons.carrier == a.player && e.prisons.fragment != null, god + ": Liberate - the Fragment of Tumeken follows the player");
            goTo(a, e, pr.room[2], pr.room[3]); a.object(live(pr.exit), 1, Native950BAmascut.GATEWAY_EXIT); safe(4);
            check(e.inMain(a.player), god + ": Exit returns to the main arena");
            a.clearSaid(); goTo(a, e, Native950BAmascutPrisons.ALTAR_X[pr.god] + 1, 1923); a.object(live(e.prisons.altars.get(pr.god)), 1, Native950BAmascutPrisons.ALTARS[pr.god][2]); safe(4);
            check(pr.delivered && e.prisons.altarState(pr.god) == 3, god + ": the fragment empowers the altar carrier=" + e.prisons.carrier + " state=" + e.prisons.altarState(pr.god) + " at=" + e.source(a.player) + " dead=" + a.player.isDead() + " " + a.messages());
            check(e.prisons.staggered() || e.phase != phase, god + ": Amascut is staggered");
            if (e.phase != phase) return;
            a.clearSaid(); a.object(gate, 1, Native950BAmascut.GATEWAY_ENTER); safe(3);
            for (int i = 0; i < 30 && e.prisons.staggered(); i++) safe(1);
        }
    }

    // =====================================================================================================================
    static void enrageMode(Native950World w, Native950BAmascut m) {
        WorldObject door = Native950BossSeamAcceptance.objectAt(Native950BAmascut.DOOR, Native950BAmascut.DOOR_TILE);
        safe(3); a.move(new WorldTile(3157, 2729, 0)); b.move(new WorldTile(3158, 2731, 0)); safe(2);
        a.clearSaid(); privateEncounter(a, 100); safe(2);   // BOSSAUTH zamorak: Enrage mode -> 720 row "100% enrage" -> 1591
        Native950BAmascutEncounter e = m.encounter(a.player);
        check(e != null && e.enrage == 100 && e.battle.hardMode(), "enrage mode 100% instance " + (e == null ? "none" : e.describe()) + " session=" + Native950BossInstances.of(a.player) + " dialogue=" + a.player.getDialogueManager().hasDialogue() + " " + a.messages());
        check(e.fight.maxLifePoints() == 5500000, "100% enrage starts at 5,500,000 " + e.fight.maxLifePoints());

        b.object(door, 3, Native950BAmascut.DOOR_OPEN); safe(6); b.text("amascuta"); safe(6);
        check(Native950BossInstances.of(b.player) == Native950BossInstances.of(a.player), "the second player joins the enrage instance");
        goTo(a, e, 2262, 1932); safe(3);
        check(e.phase == 1, "enrage fight begins");
        // jump to phase 5 end: 4 assaults done -> phase 6
        e.prisons.end();
        e.phase = 5; e.battle.setPhase(5); e.finale.beginP5(); safe(3);
        for (int i = 0; i < 4; i++) e.finale.charge[i] = 100;
        goTo(a, e, 2268, 1936); a.npc(e.finale.tumeken, 1); safe(3);
        check(e.finale.reformed, "EM: Reform");
        for (int i = 0; i < 90 && e.phase == 5; i++) {
            if (e.finale.chosen != null && e.finale.assaulting) {
                List<WorldTile> line = e.finale.assaultLine();
                Native950BossSeamAcceptance.Client chosen = e.finale.chosen == a.player ? a : b, other = chosen == a ? b : a;
                if (!chosen.player.matches(e.tile(line.get(line.size() / 2)))) chosen.player.setNextWorldTile(e.tile(line.get(line.size() / 2)));
                if (!other.player.matches(e.tile(2250, 1925))) other.player.setNextWorldTile(e.tile(2250, 1925));
            }
            safe(1);
        }
        check(e.phase == 6 && e.finale.engulfing != null, "EM: after the fourth assault 'I WILL NOT BE DENIED.' starts phase 6 with the engulfing shadow " + e.describe() + " assaults=" + e.finale.assaults + " bIn=" + (Native950BossInstances.of(b.player) == Native950BossInstances.of(a.player)) + " aDead=" + a.player.isDead() + " bDead=" + b.player.isDead() + " fighters=" + e.fighters().size() + " a@" + e.source(a.player) + " b@" + e.source(b.player) + " inst=" + (Native950Instances.of(a.player) == e.battle.instance()) + " arena=" + e.battle.arena().contains(a.player) + " " + e.history);
        NPC path = e.finale.path;
        check(path != null && path.getId() == 22688, "the path of Tumeken appears");
        goTo(a, e, e.source(path).getX() + 2, e.source(path).getY()); a.npc(path, 1); safe(3);
        check(e.finale.ascended && e.finale.pathwalker == a.player && e.finale.devoured.size() == 4, "Take the path: four devoured akhs guard the platforms");
        for (Native950BAmascutAdd d : new ArrayList<>(e.finale.devoured)) { a.npc(d.npc, 2); safe(1); finish(w, a, d.npc); safe(1); }
        check(e.finale.devoured.isEmpty() && e.finale.light != null, "all four devoured akhs killed: Tumeken's light waits");
        check(!e.finale.tears.isEmpty(), "each devoured death leaks engulfing shadow tears");
        goTo(a, e, 2399, 1949); a.npc(e.finale.light, 1); safe(6);
        check(e.finale.shadowsCalled && e.adds(Native950BAmascutAdd.Kind.SHADOW).size() == 1, "FALL TO THE SHADOW: one Shadow of Amascut for the other player");
        check(e.finale.blackBar > 0, "the engulfing shadow's life points fill the black bar " + (int) e.finale.blackBar);
        for (Native950BAmascutAdd sh : e.adds(Native950BAmascutAdd.Kind.SHADOW)) { b.npc(sh.npc, 2); safe(1); finish(w, b, sh.npc); safe(1); }
        safe(2);
        check(e.finale.blackWindow, "all shadows down: Amascut is staggered and her black bar is exposed");
        e.finale.blackBar = 1;
        a.npc(e.npc, 2); safe(1); hit(w, a, e.npc, 5000); safe(1);
        check(e.finale.blackBar == 0, "damage depletes the black bar first");
        e.npc.setHitpoints(27501); hit(w, a, e.npc, 5000); safe(4);
        check(e.phase == 7, "reaching the phase-6 cap: YOU ARE NOTHING, the throne room " + e.describe());
        check(e.inThrone(a.player) && e.inThrone(b.player) && e.inThrone(e.npc), "the team and Amascut are in the throne room");
        int lp = e.fight.lifePoints();
        a.npc(e.npc, 2); safe(1); hit(w, a, e.npc, 10000); safe(1);
        check(lp - e.fight.lifePoints() <= 1000 + 10, "Inner Darkness reduces damage by 90% " + (lp - e.fight.lifePoints()));
        for (int i = 0; i < 60 && e.finale.called < 0; i++) safe(1);
        check(e.finale.called >= 0, "after her magic autos Amascut calls a bau (" + Native950BAmascutPrisons.GOD[Math.max(0, e.finale.called)] + ")");
        int god = e.finale.called;
        int[] corner = Native950BAmascutFinale.CORNER[god];
        goTo(a, e, Native950BAmascutFinale.THRONE_X + corner[0] * 9 + 4, Native950BAmascutFinale.THRONE_Y + corner[1] * 9 + 4);
        e.lastProvoker = a.player; e.lastProvokeTick = e.now();
        for (int i = 0; i < 10 && e.finale.onslaughtUntil < 0; i++) safe(1);
        check(e.finale.onslaughtUntil > 0 && Native950BossStatus.stacks(b.player, "amascut-light-within") > 0, "provoke from the correct corner: Light Within for the team");
        check(e.finale.tumekenLp == 400000 - 12500, "Tumeken takes only 12,500 " + e.finale.tumekenLp);
        e.finale.carapace = false;
        lp = e.fight.lifePoints(); hit(w, a, e.npc, 10000); safe(1);
        check(lp - e.fight.lifePoints() >= 9000, "Light Within: full damage " + (lp - e.fight.lifePoints()));
        int kc = Native950BossKillCount.hardModeKills(a.player, "amascut");
        e.npc.setHitpoints(100); hit(w, a, e.npc, 5000);
        for (int i = 0; i < 20 && !e.complete; i++) safe(1);
        check(e.complete && Native950BossKillCount.hardModeKills(a.player, "amascut") == kc + 1, "enrage kill counted separately (hard mode KC)");
    }
}
