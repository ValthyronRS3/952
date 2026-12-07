package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import java.nio.charset.Charset;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH vorago (4 Oct 2026): Vorago authenticity checks against the current RS3 wiki (Vorago 37160761, Vorago/Strategies
 * 37175872, Vorago/Strategies/Hard mode 37175836, Transcript:Vorago 36613804, Scopulus 37144491, Hard mode, Vorago (music
 * track) 36626912). Real sessions, encrypted inputs, real world ticks, RNG pinned (scripted .9).
 *
 * <p>Soft mode: every scenario runs and every failed check is listed, so the same program run against master (negative
 * control) names each inauthentic behaviour. It uses only encounter fields that also exist on master.
 */
public final class Native950BVoragoAuthenticityAcceptance {
    static int checks;
    static final List<String> FAILED = new ArrayList<>();
    static final Charset CP1252 = Charset.forName("windows-1252");
    static void check(boolean ok, String why) { checks++; System.out.println((ok ? "ok " : "FAIL ") + checks + " " + why); if (!ok) FAILED.add(checks + " " + why); }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true"); System.setProperty(Native950World.SPAWNS_PROPERTY, "true"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0])); com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.9));
            Native950World world = Native950World.getInstance(); world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-vorago-auth-"));
            world.execute(() -> { run(world, store); return null; }).get(1500, TimeUnit.SECONDS);
        } catch (Throwable t) { t.printStackTrace(); FAILED.add("aborted: " + t); }
        System.out.println(FAILED.isEmpty() ? "PASS Native950BVoragoAuthenticityAcceptance: " + checks + " checks"
                : "FAIL Native950BVoragoAuthenticityAcceptance: " + FAILED.size() + " of " + checks + " checks failed: " + FAILED);
        System.exit(FAILED.isEmpty() ? 0 : 1);
    }

    // ---------------------------------------------------------------- fixture
    static Native950World world; static Native950BVorago m; static Native950BossSeamAcceptance.Client a, b;
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void safe(int n) { for (int i = 0; i < n; i++) { heal(); tick(1); } }
    static void heal() { for (Native950BossSeamAcceptance.Client c : new Native950BossSeamAcceptance.Client[]{a, b}) if (c != null && !c.player.isDead()) c.player.setHitpoints(50000); }
    static void press(Native950BossSeamAcceptance.Client c, int face, int component) { io.netty.buffer.ByteBuf buf = io.netty.buffer.Unpooled.buffer(6); buf.writeInt((face << 16) | component); buf.writeByte(255); buf.writeByte(127); c.send(101, buf); }
    /** Continues chat heads / boxes; answers each options page with the next 1-based choice; returns every IF_SETTEXT shown. */
    static List<String> walk(Native950BossSeamAcceptance.Client c, int... options) {
        int from = c.frames.size(), next = 0;
        for (int guard = 0; guard < 80; guard++) {
            heal(); tick(1);
            int face = c.player.getNative950Dialogues().isOpen() ? c.player.getNative950Dialogues().interfaceId() : -1;
            if (face == -1) break;
            if (face == 1188) { if (next >= options.length) break; press(c, 1188, 8 + 5 * (options[next++] - 1)); }
            else press(c, face, face == 1186 ? 8 : 15);
        }
        heal(); tick(1);
        List<String> out = new ArrayList<>();
        for (int f = from; f < c.frames.size(); f++) { Native950BossSeamAcceptance.Frame fr = c.frames.get(f);
            if (fr.kind != ServerPacket.IF_SETTEXT || fr.body.length < 5) continue; int end = 4; while (end < fr.body.length && fr.body[end] != 0) end++; out.add(new String(fr.body, 4, end - 4, CP1252)); }
        return out;
    }
    static boolean shows(List<String> texts, String text) { for (String t : texts) if (t.contains(text)) return true; return false; }
    static boolean saidExactly(Native950BossSeamAcceptance.Client c, String text) { for (String s : c.messages()) if (s.equals(text)) return true; return false; }
    /** Runs {@code r} inside the next world tick (battle timeline, after the fighters), then steps one tick. */
    static void inTick(Native950BVoragoEncounter e, Runnable r) { e.battle.after(0, "authenticity", x -> r.run()); heal(); tick(1); }
    static void hold(Native950BVoragoEncounter e) { if (e.fight != null) e.fight.setNextAttack(100000); e.busyUntil = Long.MAX_VALUE; }
    /** Life points lost since the last heal (the engine keeps HP = LP / 10). */
    static int lost(Native950BossSeamAcceptance.Client c) { return (50000 - c.player.getHitpoints()) * 10; }

    static Native950BVoragoEncounter instance(boolean hard, boolean practice, boolean withB) {
        for (Native950BossSeamAcceptance.Client c : new Native950BossSeamAcceptance.Client[]{a, b}) { Native950BVoragoEncounter old = m.encounter(c.player); m.leave(c.player); if (old != null && !old.battle.closed()) old.battle.close(); }
        safe(2);
        if (hard) Native950BVorago.setFlags(a.player, 1, 63);
        Native950BossInstances.Settings s = new Native950BossInstances.Settings(); s.maxPlayers = 50; s.hardMode = hard; s.practice = practice;
        if (Native950BossInstances.create(a.player, m.spec, s) == null) throw new IllegalStateException("instance");
        safe(3);
        Native950BVoragoEncounter e = m.encounter(a.player);
        if (withB) { Native950BossInstances.join(b.player, "vorago", a.player.getUsername()); safe(2); b.move(e.tile(3044, 6129)); }
        a.move(e.tile(3043, 6129)); safe(2);
        return e;
    }
    /** Both (or only a) accept and the fight starts (phase 1, Vorago spawned). */
    static void start(Native950BVoragoEncounter e, boolean withB) {
        for (Native950BossSeamAcceptance.Client c : new Native950BossSeamAcceptance.Client[]{a, b}) if (c != null) Native950BVorago.setFlags(c.player, 0, Native950BVorago.flags(c.player, 0) | 3);
        e.challenge(a.player); if (withB) e.challenge(b.player);
        for (int i = 0; i < 40 && e.fight == null; i++) safe(1);
        safe(2); hold(e);
    }
    /** Jumps to {@code phase} (the encounter's own nextPhase: relocation + configure) with the given weekly rotation. */
    static void phase(Native950BVoragoEncounter e, int phase, int rotation) {
        e.mechanics.clearPhase(); e.rotation = rotation; e.transition = true; e.phase = phase - 1; e.nextPhase(); safe(3); hold(e);
    }

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        world = w;
        Native950BossHooks.preload(); w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0)); w.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(w, "vauth-a", 1, new int[]{17, 23, 29, 31}, Native950BVorago.OUT, content, store, bank);
        b = new Native950BossSeamAcceptance.Client(w, "vauth-b", 2, new int[]{31, 37, 41, 43}, Native950BVorago.OUT, content, store, bank);
        try {
            m = (Native950BVorago) Native950BossRegistry.module("vorago");
            check(m != null, "Vorago module registered");
            m.verifyCacheBindings();
            for (Native950BossSeamAcceptance.Client c : new Native950BossSeamAcceptance.Client[]{a, b}) { for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(c.player, skill, 99); c.player.getCombatDefinitions().setAutoRetaliate(false); }
            String[] names = {"dialogue", "swipe", "explosion", "destroy", "chase", "scopuli", "theEnd", "cloneSkip", "finale", "hardClones", "messages", "cheer", "omens", "music", "pieces", "finaleBoxes", "platform", "exit"};
            for (String scenario : names) {
                System.out.println("== scenario " + scenario);
                try { scenario(scenario); } catch (Throwable t) { t.printStackTrace(System.out); check(false, scenario + " scenario threw " + t); }
            }
        } finally { w.releaseForTest(a.session); a.released = true; w.releaseForTest(b.session); b.released = true; }
    }

    static void scenario(String name) throws Exception {
        switch (name) {
            case "dialogue": dialogue(); break;
            case "swipe": swipe(); break;
            case "explosion": explosion(); break;
            case "destroy": destroy(); break;
            case "chase": chase(); break;
            case "scopuli": scopuli(); break;
            case "theEnd": theEnd(); break;
            case "cloneSkip": cloneSkip(); break;
            case "finale": finale(); break;
            case "hardClones": hardClones(); break;
            case "messages": messages(); break;
            case "cheer": cheer(); break;
            case "omens": omens(); break;
            case "music": music(); break;
            case "pieces": pieces(); break;
            case "finaleBoxes": finaleBoxes(); break;
            case "exit": exitAfterKill(); break;
            case "platform": platform(); break;
            default: throw new IllegalArgumentException(name);
        }
    }

    // ---------------------------------------------------------------- Transcript:Vorago
    static void dialogue() {
        Native950BVorago.setFlags(a.player, 0, 0);
        Native950BVoragoEncounter e = instance(false, false, false);
        a.npc(e.face, 1);
        List<String> first = walk(a, 2, 2);
        check(shows(first, "Welcome, stranger.") && shows(first, "I'm no stranger. Call me " + a.player.getDisplayName() + ".")
                && shows(first, "So be it, " + a.player.getDisplayName() + ". I am the Immoveable. The Enduring. You may call me Vorago."),
                "first meeting: \"Welcome, stranger.\" / \"I'm no stranger. Call me [Player].\" / \"So be it, [Player]. I am the Immoveable...\" (Transcript:Vorago)");
        check(shows(first, "I am waiting.") && shows(first, "Those worthy of facing me in battle.")
                && shows(first, "I offer a fair test to those who wish to challenge me - a test of resilience and resolve.")
                && shows(first, "I won't hold back. Ensure anyone you bring with you has spoken to me about this as well before I take them with us into the borehole."),
                "\"What are you doing here?\" and \"Can I face you?\" lines verbatim");
        check(a.said("<col=00c800>You can now challenge Vorago to fight.") && a.said("<col=dc7800>Only players who have also spoken to Vorago this far will be offered the option to join a fight if you initiate a challenge.")
                && e.challengeAt < 0, "the first \"Can I face you?\" shows the two coloured eligibility messages (no challenge yet)");
        a.clearSaid();
        a.npc(e.face, 1);
        List<String> second = walk(a, 2, 2, 1);
        check(shows(second, a.player.getDisplayName() + " returns.") && shows(second, "So, do we fight?"), "returning player: \"[Player] returns.\" ... \"So, do we fight?\"");
        check(e.challengeAt > 0 && saidExactly(a, "<col=dc7800>Vorago accepts your challenge and begins to charge a massive attack."),
                "\"We fight.\" -> \"Vorago accepts your challenge and begins to charge a massive attack.\" (orange) and the 12 s charge");
        for (int i = 0; i < 40 && e.fight == null; i++) safe(1);
        check(e.fight != null && e.face == null, "the face is gone while Vorago fights (\"If Vorago is not currently fighting players ... his face will be visible\")");
        // the hard-mode greeting (host qualified)
        e = instance(true, false, false);
        a.npc(e.face, 1);
        List<String> hm = walk(a, 1);
        check(shows(hm, a.player.getDisplayName() + ", I'm glad you've come. Now that I've warmed up a bit, how about a real fight?") && shows(hm, "Haven't you had enough?")
                && shows(hm, "Never. I told you before that I am the Enduring. So, do we fight?") && e.challengeAt > 0, "hard mode: the transcript's greeting, then \"We fight.\" challenges");
        for (int i = 0; i < 40 && e.fight == null; i++) safe(1);
        // the whole group dying to the power wave
        e = instance(false, false, false);
        Native950BVorago.setFlags(a.player, 0, 3);
        e.challenge(a.player);
        for (int i = 0; i < 4; i++) safe(1);
        a.player.setHitpoints(1);
        e.begin(); // the 12 s charge ends (the battle script calls this when challengeAt passes; called here to read the queued chat)
        String talk = e.face != null && e.face.getNextForceTalk() != null ? e.face.getNextForceTalk().getText() : null;
        check("...and so another group fails to survive my power.".equals(talk) && e.phase == 0, "everyone dies to the entry blast: \"...and so another group fails to survive my power.\" (was " + talk + ")");
        Native950DeathsOffice.leaveIfInside(a.player); safe(10);
    }

    // ---------------------------------------------------------------- calculations / mechanics
    static void swipe() {
        Native950BVoragoEncounter e = instance(false, false, false); start(e, false);
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.LETHAL);
        try {
            WorldTile s = e.source(e.npc);
            a.move(Native950BossSeamAcceptance.nearestFree(e.tile(s.getX() - 2, s.getY() + 2))); safe(2); hold(e);
            int d2 = e.fight.distance(a.player);
            inTick(e, () -> e.auto(a.player)); int swiped2 = lost(a); heal(); tick(1); swiped2 = Math.max(swiped2, lost(a));
            check(d2 == 2 && swiped2 == 0, "no melee swipe at footprint distance 2 (\"He can only perform this attack if he is within melee distance of his current target\"): distance " + d2 + ", lost " + swiped2);
            safe(6);
            a.move(Native950BossSeamAcceptance.nearestFree(e.tile(s.getX() - 1, s.getY() + 2))); safe(2); hold(e);
            int d1 = e.fight.distance(a.player);
            inTick(e, () -> e.auto(a.player)); int swiped1 = lost(a);
            check(d1 == 1 && swiped1 > 0, "positive control: the swipe still hits at melee distance (lost " + swiped1 + " LP)");
        } finally { world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS); safe(6); }
    }

    static void explosion() {
        Native950BVoragoEncounter e = instance(false, false, true); start(e, true);
        phase(e, 3, 5);
        WorldTile s = e.source(e.npc);
        a.move(Native950BossSeamAcceptance.nearestFree(e.tile(s.getX() - 6, s.getY()))); b.move(Native950BossSeamAcceptance.nearestFree(e.tile(s.getX() - 6, s.getY() + 1))); safe(2); hold(e);
        inTick(e, () -> e.mechanics.tagRed(a.player));
        int la = 0, lb = 0;
        for (int i = 0; i < 3; i++) { heal(); tick(1); la = Math.max(la, lost(a)); lb = Math.max(lb, lost(b)); }
        check(la == 3000 && lb == 3000, "The End's red bomb is an ordinary red bomb: 2,000 + 1,000 per other player within 5 squares, on everyone within 2 (target lost " + la + ", neighbour lost " + lb + ")");
    }

    static void destroy() {
        Native950BVoragoEncounter e = instance(false, false, true); start(e, true);
        phase(e, 2, e.rotation);
        e.pieceB = false; e.destroy = true; e.destroyDamage = 40000; e.endDestroy();
        check(!e.pieceB && e.players().size() == 2, "Destroy phase: 40,000 damage by a duo is not enough (wiki duo: \"50k damage is needed to pass Bring Him Down\")");
        e.destroy = true; e.destroyDamage = 50000; e.endDestroy();
        check(e.pieceB, "Destroy phase: 50,000 by a duo loosens the second piece");
    }

    static void chase() {
        Native950BVoragoEncounter e = instance(false, false, false); start(e, false);
        phase(e, 2, e.rotation);
        WorldTile s = e.source(e.npc);
        a.move(Native950BossSeamAcceptance.nearestFree(e.tile(s.getX() - 8, s.getY() + 2))); safe(2); hold(e);
        int before = e.fight.distance(a.player);
        e.fight.setTarget(a.player);
        inTick(e, () -> e.smashes());
        safe(3);
        int after = e.fight.distance(a.player);
        check(before >= 6 && after < before, "Destroy Tank: \"Vorago will always chase after his target while performing this mechanic\" (distance " + before + " -> " + after + ")");
    }

    static void scopuli() {
        Native950BVoragoEncounter e = instance(true, false, false); start(e, false);
        phase(e, 4, e.rotation);
        Native950BVoragoMechanics.Add[] s = new Native950BVoragoMechanics.Add[3];
        for (Native950BVoragoMechanics.Add x : e.mechanics.adds) if (x.id == 17185 && x.index >= 0 && x.index < 3) s[x.index] = x;
        check(s[0] != null && s[1] != null && s[2] != null, "hard mode phase 4 spawns three Scopuli (south-west, south-east, north)");
        if (s[0] == null || s[1] == null || s[2] == null) return;
        s[0].npc.setHitpoints(10000); s[1].npc.setHitpoints(10000); safe(1);
        int before = s[0].fight.lifePoints();
        s[2].npc.setHitpoints(1); world.nativeCombat().abilityHit(a.player, s[2].npc, 10000, false, Hit.HitLook.RANGE_DAMAGE, 1);
        for (int i = 0; i < 4 && !s[2].dead; i++) safe(1);
        check(s[2].dead && s[0].fight.lifePoints() >= before + 15000 && !s[0].enraged,
                "the north Scopulus dies: the NEXT one anticlockwise (south-west) heals 15,000 and roars, without the enrage (" + before + " -> " + s[0].fight.lifePoints() + ", enraged " + s[0].enraged + ")");
        check(s[1].enraged && s[1].fight.nextAttackTick() - Native950BossClock.now() <= 2,
                "the south-east Scopulus, which drew power from the north one, is enraged (Scopulus page)");
        a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(s[1].npc.getX() - 1, s[1].npc.getY(), s[1].npc.getPlane()))); s[1].fight.setTarget(a.player); safe(1);
        List<Long> swings = new ArrayList<>(); long seen = s[1].fight.nextAttackTick();
        for (int i = 0; i < 16 && swings.size() < 3; i++) { safe(1); long n = s[1].fight.nextAttackTick(); if (n != seen) { swings.add(Native950BossClock.now()); seen = n; } }
        long gap = swings.size() >= 2 ? swings.get(swings.size() - 1) - swings.get(swings.size() - 2) : -1;
        check(gap == 2, "an enraged Scopulus attacks every 2 ticks (\"attack speed increases to 9 (one tick between attacks)\"; \"doubles its attack speed\"): swings " + swings);
        // and the normal-mode pair: the survivor is both healed and enraged, attacking every 2 ticks
        e = instance(false, false, false); start(e, false);
        phase(e, 3, 1);
        Native950BVoragoMechanics.Add p0 = null, p1 = null;
        for (Native950BVoragoMechanics.Add x : e.mechanics.adds) if (x.id == 17185) { if (x.index == 0) p0 = x; else if (x.index == 1) p1 = x; }
        check(p0 != null && p1 != null, "normal Scopulus week: two Scopuli");
        if (p0 == null || p1 == null) return;
        p1.npc.setHitpoints(1); world.nativeCombat().abilityHit(a.player, p1.npc, 10000, false, Hit.HitLook.RANGE_DAMAGE, 1);
        for (int i = 0; i < 4 && !p1.dead; i++) safe(1);
        long wait = p0.fight.nextAttackTick() - Native950BossClock.now();
        check(p1.dead && p0.enraged && wait >= 0 && wait <= 2, "normal mode: the survivor is enraged with its next attack within 2 ticks (was " + wait + ")");
    }

    static void theEnd() {
        Native950BVoragoEncounter e = instance(false, false, false); start(e, false);
        phase(e, 3, 5);
        inTick(e, () -> e.mechanics.theEnd());
        safe(22);
        boolean red = e.mechanics.bombs.containsKey(95042), blue = e.mechanics.bombs.containsKey(95043);
        check(red && !blue && Math.abs(e.mechanics.reduction() - 1D / 3) < 1e-9,
                "The End: the pinned roll puts the red bombs in the second corner (\"either red or blue\") and its damage taken is 1/3 (red " + red + ", blue " + blue + ", reduction " + e.mechanics.reduction() + ")");
        safe(14);
        check(e.mechanics.bombs.containsKey(95043) && Math.abs(e.mechanics.reduction() - 0.5) < 1e-9, "the third corner holds the other type (blue: 1/2)");
        safe(30);
        check(!e.mechanics.purple.isEmpty(), "at the end Vorago activates the vitalis (purple) bomb that was not tagged (ability guide 32140)");
    }

    static void cloneSkip() {
        Native950BVoragoEncounter e = instance(false, false, false); start(e, false);
        phase(e, 4, 0);
        int clone = -1; for (int i = 0; i < e.sequence.length; i++) if (e.sequence[i] == Native950BVoragoEncounter.CLONE) clone = i;
        e.sequenceAt = clone + 1;
        inTick(e, () -> e.mechanics.clones());
        check(e.sequence[e.sequenceAt] != Native950BVoragoEncounter.AUTO, "no one to clone: \"skip the next seven auto-attacks and head straight into the weekly special attack\" (next action " + e.sequence[e.sequenceAt] + ")");
    }

    static void finale() {
        Native950BVoragoEncounter e = instance(false, false, false); start(e, false);
        phase(e, 5, 2);
        e.push = 0;
        inTick(e, () -> e.mechanics.vitalis());
        check(e.push == -1, "Vitalis orb in the final phase: \"Vorago automatically pushes the team one square back when he creates the vitalis orb\" (push " + e.push + ")");
        safe(8); hold(e);
        e.push = -8; e.sequenceAt = 1; // the far west (<= -3 triggers the red bomb); at -8 Vorago pushes no further, so the lone player is not shoved off meanwhile
        inTick(e, () -> e.mechanics.vitalis());
        safe(4);
        long now = Native950BossClock.now();
        e.busyUntil = 0; e.fight.setNextAttack(0);
        safe(1);
        check(e.busyUntil < now + 6, "near the western edge: a red bomb, then \"4 attacks\" before the bleeds (no immediate smash)");
        boolean smashed = false;
        for (int i = 0; i < 4 * 4 + 4 && !smashed; i++) { safe(1); smashed = e.busyUntil > Native950BossClock.now() + 6; }
        check(smashed, "after the 4 attacks the reflect is skipped and the smashes follow");
    }

    static void hardClones() {
        Native950BVoragoEncounter e = instance(true, false, true); start(e, true);
        phase(e, 9, 5);
        int clone = -1, autos = 0; for (int i = 0; i < e.sequence.length; i++) if (e.sequence[i] == Native950BVoragoEncounter.CLONE) clone = i;
        for (int i = clone + 1; i < e.sequence.length && e.sequence[i] == Native950BVoragoEncounter.AUTO; i++) autos++;
        check(autos == 3, "hard mode phase 9: clones, then \"3 attacks or 20 seconds, whatever is longer\" (" + autos + " autos in the rotation)");
        WorldTile s = e.source(e.npc);
        a.move(Native950BossSeamAcceptance.nearestFree(e.tile(s.getX() - 1, s.getY() + 2))); b.move(Native950BossSeamAcceptance.nearestFree(e.tile(s.getX() - 4, s.getY() + 2))); safe(1);
        e.fight.setTarget(a.player); e.sequenceAt = clone; e.busyUntil = 0; e.fight.setNextAttack(0);
        long cloned = -1, special = -1;
        for (int i = 0; i < 70 && special < 0; i++) {
            safe(1);
            if (cloned < 0) for (Native950BVoragoMechanics.Add x : e.mechanics.adds) if (x.id >= 17158 && x.id <= 17160) cloned = Native950BossClock.now();
            if (e.mechanics.endStart >= 0) special = Native950BossClock.now();
        }
        check(cloned > 0 && special > 0 && special - cloned >= 33, "hard mode phase 9: the weekly special waits 20 s after the clones (cloned " + cloned + ", special " + special + ", players " + e.players().size() + ", b distance " + e.fight.distance(b.player) + ")");
    }

    static void messages() {
        Native950BVoragoEncounter e = instance(false, false, true); start(e, true);
        a.clearSaid(); b.clearSaid();
        inTick(e, () -> e.red(a.player));
        check(saidExactly(a, "<col=ff0000>Vorago has sent a bomb after you. Run!"), "red bomb warning in red: \"Vorago has sent a bomb after you. Run!\"");
        safe(6); hold(e); a.clearSaid(); b.clearSaid();
        inTick(e, () -> e.mechanics.green());
        check(saidExactly(a, "<col=ff0000>Vorago has sent a green bomb after you.") || saidExactly(b, "<col=ff0000>Vorago has sent a green bomb after you."),
                "green bomb chat line: \"Vorago has sent a green bomb after you.\" (red; the \"...Run!\" text is the on-screen overlay)");
        safe(20); hold(e); a.clearSaid(); b.clearSaid();
        inTick(e, () -> e.reflect());
        boolean linkA = saidExactly(a, "<col=e12323>Vorago channels incoming damage to you. Beware!"), linkB = saidExactly(b, "<col=e12323>Vorago channels incoming damage to you. Beware!");
        check(linkA || linkB, "linked player: \"Vorago channels incoming damage to you. Beware!\" (#E12323)");
        safe(18);
        check(saidExactly(linkA ? a : b, "<col=00ff00>Vorago releases his mental link on you."), "release: \"Vorago releases his mental link on you.\" (green)");
    }

    static void cheer() {
        Native950BVoragoEncounter e = instance(false, true, true); start(e, true);
        phase(e, 5, e.rotation);
        e.push = 7; a.give(28606, 1);
        e.maul(a.player);
        Animation anim = b.player.getNextAnimation();
        boolean cheered = anim != null && anim.getIds() != null && anim.getIds().length > 0 && anim.getIds()[0] == 862;
        check(e.complete && cheered, "maul: the rest of the team performs the Cheer emote 862 (Vorago Trivia) (complete " + e.complete + ", next sequence " + (anim == null || anim.getIds() == null ? null : Arrays.toString(anim.getIds())) + ")");
        safe(4);
    }

    static void omens() {
        Native950BVoragoEncounter e = instance(true, false, false); start(e, false);
        e.mauler = a.player; e.rotation = 0;
        Map<Player, Integer> damage = new LinkedHashMap<>(); damage.put(a.player, 1000);
        for (int i = 0; i < 5; i++) e.roles.add(new Native950BVoragoRewards.Roles(damage, a.player, new IdentityHashMap<Player, Integer>()));
        a.clearSaid();
        final List<Item> dropped = new ArrayList<>();
        Native950BossLoot.Kit kit = new Native950BossLoot.Kit() {
            public List<Item> roll(String group) { return new ArrayList<>(); }
            public List<Item> roll(String group, double m) { return new ArrayList<>(); }
            public List<Item> rollRow(String group, String row, int n, int d) { return new ArrayList<>(); }
            public List<Item> always(String group) { return new ArrayList<>(); }
            public void dropAt(Player owner, WorldTile tile, List<Item> items) { dropped.addAll(items); }
            public void award(Player p, List<Item> items, Native950BossLoot.Destination d) { dropped.addAll(items); }
            public void awardAt(Player p, WorldTile tile, List<Item> items) { dropped.addAll(items); }
            public boolean owns(Player p, int itemId) { return false; }
            public Native950BossRandom random() { return e.battle.random(); }
            public Map<Player, Integer> ranking() { return damage; }
        };
        Native950BVoragoRewards.allocate(e, kit);
        heal(); tick(1);
        check(saidExactly(a, "<col=a6f9fd>Congratulations, you have unlocked Omens Torso customisation override."),
                "hard-mode Ceiling collapse maul unlocks the Omens Torso: \"Congratulations, you have unlocked [piece] customisation override.\" (#A6F9FD)");
        check(dropped.size() >= 5, "five piles were allocated (" + dropped.size() + " items)");
    }

    /** Wiki Maul of omens / Ancient weapon piece (a): the creation message (#00C800) and the unformed pieces' bleed. */
    static void pieces() {
        Native950BVoragoEncounter e = instance(false, false, false); start(e, false);
        phase(e, 5, 0);
        a.clearSaid();
        a.give(28600, 1);
        int[] lost = new int[4];
        for (int i = 0; i < lost.length; i++) { a.player.setHitpoints(50000); tick(1); lost[i] = lost(a); }
        check(a.said("<col=e12323>The weapon component comes alive and bleeds you whilst it isn't reformed!"), "holding a maul piece in the final phase: \"The weapon component comes alive and bleeds you whilst it isn't reformed!\" (#E12323)");
        boolean everyTick = true; for (int x : lost) everyTick &= x == 100;
        check(everyTick, "the unformed piece bleeds 100 every tick (\"they will be dealt 100 damage every tick\"): " + Arrays.toString(lost));
        a.give(28602, 1); a.give(28604, 1); a.clearSaid();
        a.itemOption(a.slot(28600), 1); safe(2);
        check(a.player.getInventory().containsItem(28606, 1) && a.said("<col=00c800>You have successfully created the Maul of Omens. Wait for the moment of weakness to strike Vorago down!"),
                "Combine: \"You have successfully created the Maul of Omens. Wait for the moment of weakness to strike Vorago down!\" (#00C800)");
    }
    /** Strategies Phase 5: TeamSplit boxes "the west and centre of the strip. The latter ... after Vorago has been pushed far enough east". */
    static void finaleBoxes() {
        Native950BVoragoEncounter e = instance(false, false, false); start(e, false);
        phase(e, 5, 0);
        int[] west = boxes(e, 0);
        check(west[0] >= 3091 && west[1] <= 3098, "final phase TeamSplit with Vorago unpushed: the boxes are at the west end of the strip (x " + west[0] + ".." + west[1] + ")");
        int[] centre = boxes(e, 6);
        check(centre[0] >= 3100 && centre[1] <= 3105, "pushed 6 squares east, the boxes may use the centre of the strip (x " + centre[0] + ".." + centre[1] + ")");
    }
    static int[] boxes(Native950BVoragoEncounter e, int push) {
        e.mechanics.clearPhase(); e.push = push; hold(e);
        inTick(e, () -> e.mechanics.teamSplit());
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (Native950BossObjects.Handle h : e.mechanics.objects) if (h.live() && (h.object().getId() == 88882 || h.object().getId() == 87328)) { int x = e.source(h.object()).getX(); lo = Math.min(lo, x); hi = Math.max(hi, x); }
        safe(16); hold(e);
        return new int[]{lo, hi};
    }
    /** The final strip (x 3091-3114): players shoved past its west end fall (phase 5); phase 11 starts with the team east of Vorago on it. */
    static void platform() {
        Native950BVoragoEncounter e = instance(false, false, false); start(e, false);
        phase(e, 5, 0);
        a.move(e.tile(3091, 5984)); safe(2); hold(e);
        e.push = 0; e.pushBack(); tick(2);
        check(a.player.isDead() || a.player.getHitpoints() <= 0, "a player at the west end pushed back by Vorago falls off the platform (\"he will eventually shove them off, causing a hard instant kill\")");
        for (int i = 0; i < 20; i++) { tick(1); if (!a.player.isDead() && Native950DeathsOffice.leaveIfInside(a.player)) break; }
        safe(4);
        e = instance(true, false, false); start(e, false);
        phase(e, 10, 0);
        a.give(28606, 1); e.push = 7;
        e.maul(a.player); safe(3);
        WorldTile v = e.source(e.npc), p = e.source(a.player);
        check(e.phase == 11 && v.getX() == 3105 && p.getX() >= 3110 && p.getX() <= 3114 && p.getY() >= 5982 && p.getY() <= 5986,
                "hard mode phase 11: \"Vorago will then jump over the team and onto the other side\" - on the strip, the team east of him (Vorago " + v + ", player " + p + ")");
    }
    /** Vorago "Instance information": "After a kill in the instance, all participants in the battle will end up in the regular room, not instanced." */
    static void exitAfterKill() {
        Native950BVoragoEncounter e = instance(false, false, true); start(e, true);
        phase(e, 5, e.rotation);
        e.push = 7; a.give(28606, 1);
        e.maul(a.player); safe(4);
        WorldObject rocks = e.exit == null ? null : e.exit.object();
        if (rocks != null) e.useObject(b.player, rocks, 1);
        safe(3);
        check(rocks != null && b.player.getX() == 3047 && b.player.getY() == 6121 && b.player.getPlane() == 0 && Native950Instances.of(b.player) == null,
                "after a kill in the instance the exit leads to the regular room (\"all participants in the battle will end up in the regular room, not instanced\"): b at "
                        + new WorldTile(b.player) + ", instance " + Native950Instances.of(b.player));
    }
    static void music() {
        check(Arrays.asList(Region.getMusicNames(12383)).contains("Vorago") && Arrays.asList(Region.getMusicNames(12382)).contains("Vorago"),
                "the Borehole fight floors play \"Vorago\" (track 1155: \"When fighting Vorago\")");
        check(Arrays.asList(Region.getMusicNames(23084)).contains("Apex Predator") && Arrays.asList(Region.getMusicNames(22828)).contains("Apex Predator"),
                "the Orthen Oubliette plays \"Apex Predator\" (\"continues to play in Orthen Oubliette afterwards\")");
        Native950BVoragoEncounter e = instance(false, false, false); a.clearSaid(); start(e, false); safe(3);
        check(Native950MusicPlayer.isUnlocked(a.player, 1155), "the fight's regional track is Vorago (track 1155 unlocked by playing it)");
    }
}
