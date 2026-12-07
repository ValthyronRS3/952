package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH zamorak: the wiki-authenticity checks added on branch b/zamorak for Amascut, the Devourer. Real sessions, encrypted
 * inputs, production ticks; presentation checks decode the frames each client received. Uses only APIs that also exist on
 * master (negative control: run against master's classes it fails by name).
 *
 * <p>Wiki: Transcript:Golden Palace (scenery) (Private encounter / Join / Rejoin); Transcript:Amascut, the Devourer rev 37180346
 * (lines, colours, pop-ups, defeat messages); voice File pages ({{Voice license|...|id=N}}); Amascut's Vision (track 1605).
 */
public final class Native950BAmascutAuthenticityAcceptance {
    static int checks;
    static final List<String> failed = new ArrayList<String>();
    static void check(boolean value, String label) { if (!value) throw new AssertionError(label); System.out.println("ok " + (++checks) + " " + label); }
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static Native950BossSeamAcceptance.Client a, b;
    static void safe(int n) { for (int i = 0; i < n; i++) { heal(a.player); if (b != null) heal(b.player); tick(1); } }
    static void heal(Player p) { if (p != null && !p.isDead()) { p.setHitpoints(50000); p.getPrayer().restorePrayer(990); } }
    interface Body { void run() throws Exception; }
    static void scenario(String name, Body body) {
        System.out.println("== " + name);
        try { body.run(); } catch (Throwable t) { t.printStackTrace(System.out); failed.add(name + ": " + t); }
    }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.seeded(Long.getLong("amascut.seed", 20261004L)));
            Native950World w = Native950World.getInstance();
            w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-amascut-auth-"));
            w.execute(() -> { run(w, store); return null; }).get(1500, TimeUnit.SECONDS);
            if (!failed.isEmpty()) { System.out.println("FAIL Native950BAmascutAuthenticityAcceptance: " + failed.size() + " scenario(s): " + failed); System.exit(1); }
            System.out.println("PASS Native950BAmascutAuthenticityAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }

    static boolean shown(Native950BossSeamAcceptance.Client c, int from, String text) { return Native950BZamorakAuthenticityAcceptance.shown(c, from, text); }
    static boolean script(Native950BossSeamAcceptance.Client c, int from, String text) { return Native950BZamorakAuthenticityAcceptance.script(c, from, text); }
    static List<Integer> voices(Native950BossSeamAcceptance.Client c, int from) { return Native950BZamorakAuthenticityAcceptance.voices(c, from); }
    static void reply(Native950BossSeamAcceptance.Client c, int component) { Native950BAraxxorAcceptance.reply(c, component); }
    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        w.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(w, "amauth-a", 1, new int[]{17, 23, 29, 31}, new WorldTile(3157, 2729, 0), content, store, bank);
        b = new Native950BossSeamAcceptance.Client(w, "amauth-b", 2, new int[]{19, 29, 37, 41}, new WorldTile(3158, 2731, 0), content, store, bank);
        try {
            for (int skill = 0; skill < 25; skill++) { Native950KingBlackDragonAcceptance.level(a.player, skill, 99); Native950KingBlackDragonAcceptance.level(b.player, skill, 99); }
            final Native950BAmascut m = (Native950BAmascut) Native950BossRegistry.module("amascut");
            check(m != null, "Amascut module loaded " + Native950BossRegistry.failures());
            safe(3);
            scenario("Private encounter: Select an Option / Choose difficulty / 720 Choose enrage mode / 1591 (Transcript:Golden Palace)", () -> entry(m));
            scenario("Join and Rejoin texts (Transcript:Golden Palace)", () -> joinRejoin(m));
            scenario("music, intro voice-over, stun-drag colour and pop-up", () -> audio(m));
            scenario("defeat: completion time, overheads, one transcript KC line", () -> defeat(w, m));
            scenario("Divine Protection: arrival line and buff, revive on the spot, Recently Resurrected, Resurrection Sickness", () -> divine(w, m));
            scenario("Corruption on the debuff bar with its stack count", () -> corruption(m));
            scenario("Apmeken's Burden: debuff with countdown and stacks, moving with the burden", () -> burden(m));
            scenario("Blessing of the liberated echo while the fragment follows", () -> blessing(m));
            scenario("Enlightened until phase 6 ends", () -> enlightened(m));
            scenario("Light Within after a correct altar provoke", () -> lightWithin(m));
            scenario("Shadow Tear: one explosion at the end of 9 seconds, damage per stack", () -> shadowTear(m));
            scenario("Lone Soul line at 2,000%", () -> loneSoul(m));
            scenario("transcript pop-ups and lines: burden, chains, fragment, gateway scarab, carapace, scarab throw, shadow stun, shadow call, crocodile", () -> popups(m));
            scenario("hygiene", () -> {
                check(Native950BossHooks.failures().isEmpty(), "no isolated boss hook failures " + Native950BossHooks.failures());
                a.healthy("end"); b.healthy("end");
            });
        } finally {
            w.releaseForTest(a.session); a.released = true;
            w.releaseForTest(b.session); b.released = true;
        }
    }

    static void outside() {
        for (Native950BossSeamAcceptance.Client c : new Native950BossSeamAcceptance.Client[]{a, b})
            if (Native950Instances.of(c.player) != null) { Native950BossInstances.leave(c.player); }
        safe(3);
        a.move(new WorldTile(3157, 2729, 0)); b.move(new WorldTile(3158, 2731, 0)); safe(2);
    }

    static void entry(Native950BAmascut m) {
        outside();
        WorldObject door = Native950BossSeamAcceptance.objectAt(Native950BAmascut.DOOR, Native950BAmascut.DOOR_TILE);
        check(door != null, "Golden Palace doors 133757");
        int mark = a.frames.size();
        a.object(door, 2, Native950BAmascut.DOOR_OPEN); safe(4);
        check(shown(a, mark, "Select an Option") && shown(a, mark, "Start new encounter.") && shown(a, mark, "Join existing encounter."),
            "Private encounter: \"Select an Option\" - \"Start new encounter.\" / \"Join existing encounter.\"");
        mark = a.frames.size();
        reply(a, 8); safe(3);
        check(shown(a, mark, "Choose difficulty.") && shown(a, mark, "Normal mode.") && shown(a, mark, "Enrage mode."), "\"Choose difficulty.\" - \"Normal mode.\" / \"Enrage mode.\"");
        mark = a.frames.size();
        reply(a, 13); safe(3);
        check(Native950OptionSelector.isOpen(a.player) && script(a, mark, "Choose enrage mode."), "Enrage mode opens the SELECT AN OPTION window with \"Choose enrage mode.\"");
        for (String row : new String[]{"100% enrage", "500% enrage", "750% enrage", "1,000% enrage", "2,000% enrage", "4,000% enrage", "Last used enrage"})
            check(script(a, mark, row), "720 row \"" + row + "\"");
        a.clearSaid();
        Native950BZamorakAuthenticityAcceptance.select720(a, 1); safe(3);   // 500%
        check(a.said("<col=ffff00>Your selected enrage is: 500%."), "\"Your selected enrage is: 500%.\" in #FFFF00 " + a.messages());
        check(Native950BossInstanceWindow.isOpen(a.player), "then the instance system interface (1591) opens");
        Native950BossInstanceWindowAcceptance.startOpen(a); safe(6);
        Native950BAmascutEncounter e = m.encounter(a.player);
        check(e != null && e.enrage == 500 && e.battle.hardMode(), "Start builds the 500% enrage encounter");
        outside();
    }

    static void joinRejoin(Native950BAmascut m) {
        outside();
        WorldObject door = Native950BossSeamAcceptance.objectAt(Native950BAmascut.DOOR, Native950BAmascut.DOOR_TILE);
        int mark = b.frames.size();
        b.object(door, 3, Native950BAmascut.DOOR_OPEN); safe(6);
        check(script(b, mark, "Enter the name of a player in a battle you wish to join."), "Join asks \"Enter the name of a player in a battle you wish to join.\" " + b.messages());
        b.text("nobodyhere"); safe(3);
        mark = b.frames.size();
        Native950BossInstances.Session none = Native950BossInstances.owned(b.player.getUsername(), "amascut");
        if (none == null) {
            b.object(door, 4, Native950BAmascut.DOOR_OPEN); safe(3);
            check(shown(b, mark, "You do not have a battle to rejoin."), "Rejoin without a battle: \"You do not have a battle to rejoin.\"");
            b.player.getDialogueManager().finishDialogue();
        }
    }

    static void audio(Native950BAmascut m) {
        outside();
        int mark = a.frames.size();
        m.create(a.player, 0); safe(4);   // fixture (the menus are the entry scenario's)
        Native950BAmascutEncounter e = m.encounter(a.player);
        check(e != null && e.enrage == 0, "fixture: normal encounter");
        Native950RegionMusicCatalog.Track track = new Native950RegionMusicCatalog().lookup(Native950Session.musicRegionId(a.player));
        check(track != null && track.trackId == 1605 && "Amascut's Vision".equals(track.name), "the arena plays Amascut's Vision (track 1605), not silence (" + (track == null ? "none" : track.name) + ")");
        safe(4);
        check(voices(a, mark).contains(58296), "the first intro line \"Destruction. Annihilation. My vision for this world.\" is voiced (58296) " + voices(a, mark));
        // stun drag: the transcript's red line and warning pop-up
        a.move(e.tile(2262, 1932)); safe(3);
        check(e.phase == 1, "fixture: phase 1");
        a.clearSaid();
        mark = a.frames.size();
        e.stunDrag(); safe(2);
        check(a.said("<col=eb2f2f>The strength of the grip holds you in place."), "stun drag line in #EB2F2F " + a.messages());
        check(voices(a, mark).contains(58356), "\"You dare turn your back on me?\" voiced (58356)");
        boolean pop = false;
        for (byte[] body : Native950BZamorakAuthenticityAcceptance.bodies(a, mark, ServerPacket.RUNCLIENTSCRIPT))
            if (Native950BZamorakAuthenticityAcceptance.contains(body, "The strength of the grip holds you in place.") && !Native950BZamorakAuthenticityAcceptance.contains(body, "<col=")) pop = true;
        check(pop, "and the warning pop-up with the same text");
        outside();
    }

    // ---------------------------------------------------------------- buff bar (frames since a mark)
    static boolean toggled(Native950BossSeamAcceptance.Client c, int mark, int struct, int on) { return Native950BZamorakAuthenticityAcceptance.toggled(c, mark, struct, on); }
    static boolean countdown(Native950BossSeamAcceptance.Client c, int mark, int struct, int ticks) { return Native950BZamorakAuthenticityAcceptance.countdown(c, mark, struct, ticks); }
    static Integer varp(Native950BossSeamAcceptance.Client c, int mark, int id) { return Native950BKezalamVisualsAcceptance.varp(Native950BZamorakAuthenticityAcceptance.since(c, mark), id); }
    static Native950BAmascutEncounter fresh(Native950BAmascut m, int mode) {
        outside();
        m.create(a.player, mode); safe(4);
        Native950BAmascutEncounter e = m.encounter(a.player);
        check(e != null && e.enrage == mode, "fixture: a " + (mode == 0 ? "normal" : mode + "% enrage") + " encounter");
        return e;
    }

    /** Transcript:Divine Protection rev 36795597; Recently Resurrected rev 36795594; Resurrection Sickness rev 36795585 (+ its transcript). */
    static void divine(Native950World w, Native950BAmascut m) {
        outside();
        a.clearSaid();
        int mark = a.frames.size();
        m.create(a.player, 0); safe(4);
        Native950BAmascutEncounter e = m.encounter(a.player);
        check(e != null && e.enrage == 0, "fixture: normal encounter");
        check(a.said("<col=00ff00>The gods will protect you from death once."), "arrival: \"The gods will protect you from death once.\" in #00FF00 " + a.messages());
        check(toggled(a, mark, 50063, 1) && Integer.valueOf(1).equals(varp(a, mark, 11774)), "Divine Protection (Infobox Buff 50063) on the bar with one stack (varp 11774 = 1)");
        WorldTile at = e.tile(2250, 1925);
        a.move(at); safe(2);
        a.clearSaid();
        mark = a.frames.size();
        a.player.setHitpoints(10);
        e.battle.hazardHit(a.player, Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Test lethal").hardness(Native950BossAttack.Hardness.SOFT).range(5000, 5000).build());
        tick(1);
        check(!a.player.isDead() && a.player.getHitpoints() == a.player.getMaxHitpoints() && a.player.matches(at),
            "a lethal hit resurrects the player on the spot at full health (master: a death and a respawn) dead=" + a.player.isDead() + " hp=" + a.player.getHitpoints() + " at=" + e.source(a.player));
        check(a.said("<col=00ff00>The gods protect you from death and your divine protection fades."), "\"The gods protect you from death and your divine protection fades.\" in #00FF00 " + a.messages());
        check(script(a, mark, "The gods protect you from death and your divine protection fades."), "and the same line as a pop-up");
        check(toggled(a, mark, 50063, 0) && Integer.valueOf(0).equals(varp(a, mark, 11774)), "Divine Protection leaves the bar");
        check(toggled(a, mark, 50064, 1) && countdown(a, mark, 50064, 5), "Recently Resurrected (50064) with its 5-tick countdown");
        check(toggled(a, mark, 50065, 1) && countdown(a, mark, 50065, 20), "Resurrection Sickness (50065) on the debuff bar with its 20-tick countdown");
        int hp = a.player.getHitpoints();
        e.battle.hazardHit(a.player, Native950BAmascutData.attack("Apmeken's Burden", 1.0)); tick(1);
        check(a.player.getHitpoints() == hp, "Recently Resurrected: Amascut's attacks deal no damage (\"Immunity to damage\") " + (hp - a.player.getHitpoints()));
        int lp = e.fight.lifePoints();
        w.nativeCombat().abilityHit(a.player, e.npc, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1);
        tick(2);
        int dealt = lp - e.fight.lifePoints();
        check(dealt == 2500, "Resurrection Sickness: 75% less damage dealt (a 10,000 LP hit lands as " + dealt + ")");
        mark = a.frames.size();
        safe(3);
        check(toggled(a, mark, 50064, 0), "Recently Resurrected leaves the bar after 5 ticks");
        hp = a.player.getHitpoints();
        e.battle.hazardHit(a.player, Native950BAmascutData.attack("Apmeken's Burden", 1.0)); tick(1);
        check(a.player.getHitpoints() < hp, "after it, Amascut's attacks hurt again");
        a.clearSaid();
        mark = a.frames.size();
        safe(16);
        check(toggled(a, mark, 50065, 0) && a.said("The resurrection sickness passes."), "after 20 ticks: \"The resurrection sickness passes.\" and the debuff leaves the bar " + a.messages());
        outside();
    }

    /** Corruption (status, Amascut) rev 36884229: stacks on the debuff bar (CS2 11077 case 51841 -> varp 12264). */
    static void corruption(Native950BAmascut m) {
        Native950BAmascutEncounter e = fresh(m, 100);
        a.move(e.tile(2250, 1925)); safe(2);
        int mark = a.frames.size();
        e.corrupt(a.player); e.corrupt(a.player); safe(1);
        check(toggled(a, mark, 51841, 1) && Integer.valueOf(2).equals(varp(a, mark, 12264)), "Corruption (Infobox Buff 51841) on the debuff bar with two stacks (varp 12264 = 2)");
        mark = a.frames.size();
        outside();
        check(toggled(a, mark, 51841, 0), "leaving the encounter removes it");
    }

    /** Apmeken's Burden rev 37060404: a timed debuff with stacks; it moves to a player within 1 square, which "will reset the stack counter". */
    static void burden(Native950BAmascut m) {
        Native950BAmascutEncounter e = fresh(m, 0);
        check(Native950BossInstances.join(b.player, "amascut", a.player.getUsername()), "fixture: duo");
        safe(4);
        a.move(e.tile(2250, 1925)); b.move(e.tile(2256, 1925)); safe(2);
        int ma = a.frames.size();
        e.prisons.giveBurden(a.player); safe(1);
        int ticks = Native950BAmascutData.value("burdenTicks", e.enrage);
        check(toggled(a, ma, 51848, 1) && countdown(a, ma, 51848, ticks), "Apmeken's Burden (Infobox Buff 51848) on the debuff bar with its " + ticks + "-tick countdown");
        for (int i = 0; i < 4; i++) { safe(1); e.prisons.burdenTick(); }
        check(e.prisons.burdenStacks >= 1 && Integer.valueOf(e.prisons.burdenStacks).equals(varp(a, ma, 12268)), "its stack count rides varp 12268 (" + e.prisons.burdenStacks + ")");
        int mb = b.frames.size(); ma = a.frames.size();
        b.move(e.tile(2251, 1925));
        for (int i = 0; i < 4 && e.prisons.burden != b.player; i++) { safe(1); e.prisons.burdenTick(); }
        check(e.prisons.burden == b.player, "fixture: the burden passes to the adjacent player");
        safe(1);
        check(toggled(a, ma, 51848, 0) && toggled(b, mb, 51848, 1) && Integer.valueOf(0).equals(varp(b, mb, 12268)), "the entry moves with it, its stack counter reset ("
            + toggled(a, ma, 51848, 0) + "/" + toggled(b, mb, 51848, 1) + "/" + varp(b, mb, 12268) + " mounted=" + Native950BuffBar.shown(b.player, 51848) + ")");
        outside();
    }

    /** Blessing of Apmeken/Crondis (rev 37080448/37080447): 30 seconds while the fragment of Tumeken follows the liberator. */
    static void blessing(Native950BAmascut m) {
        Native950BAmascutEncounter e = fresh(m, 0);
        a.move(e.tile(2262, 1932)); safe(3);
        check(e.phase == 1, "fixture: awake");
        e.toPrisons(2); safe(4);
        check(e.phase == 2 && e.prisons.prisons.size() == 2, "fixture: the phase-2 prisons");
        Native950BAmascutPrisons.Prison pr = e.prisons.prisons.get(0);
        pr.freed = true;
        int mark = a.frames.size();
        e.prisons.liberate(a.player, pr); safe(1);
        int struct = 51842 + pr.god;
        check(e.prisons.carrier == a.player, "fixture: the fragment follows the liberator");
        check(toggled(a, mark, struct, 1) && countdown(a, mark, struct, 50), "Blessing of " + Native950BAmascutPrisons.GOD[pr.god] + " (" + struct + ") with its 30-second countdown");
        mark = a.frames.size();
        e.prisons.dropFragment(); safe(1);
        check(toggled(a, mark, struct, 0), "and it leaves the bar with the fragment");
        outside();
    }

    /** Enlightened (status) rev 36936568: "granted to the player upon interacting with Tumeken's light", "Until the end of phase 6". */
    static void enlightened(Native950BAmascut m) {
        Native950BAmascutEncounter e = fresh(m, 100);
        a.move(e.tile(2262, 1932)); safe(3);
        e.finale.pathwalker = a.player;
        int mark = a.frames.size();
        e.finale.takeLight(a.player); safe(1);
        check(e.finale.lightTaken, "fixture: Tumeken's light taken");
        check(toggled(a, mark, 51846, 1), "Enlightened (Infobox Buff 51846) joins the buff bar");
        mark = a.frames.size();
        e.finale.clearP6(); safe(1);
        check(toggled(a, mark, 51846, 0), "and leaves it when phase 6 ends");
        outside();
    }

    /** Light Within (status) rev 36936572: a correct altar provoke staggers Amascut; 30 seconds. */
    static void lightWithin(Native950BAmascut m) {
        Native950BAmascutEncounter e = fresh(m, 100);
        a.move(e.tile(2262, 1932)); safe(3);
        e.prisons.end(); e.finale.beginP7(); safe(2);
        check(e.phase == 7, "fixture: phase 7, the throne room");
        a.move(e.tile(Native950BAmascutFinale.THRONE_X + 2, Native950BAmascutFinale.THRONE_Y + 2)); safe(1);   // Het's corner
        e.finale.called = Native950BAmascutPrisons.HET; e.finale.callAt = Native950BossClock.now();
        e.lastProvoker = a.player; e.lastProvokeTick = Native950BossClock.now();
        int mark = a.frames.size();
        e.finale.resolveAltar(); safe(1);
        check(toggled(a, mark, 51856, 1) && countdown(a, mark, 51856, 50), "Light Within (Infobox Buff 51856) with its 30-second countdown");
        List<Integer> said = voices(a, mark);
        check(said.contains(58337) || said.contains(58237) || said.contains(58334),
            "the stagger: one of \"I...\" (58337) / \"Impossible.\" (58237) / \"This cannot be the end...\" (58334), voiced " + said);
        outside();
    }

    /** Shadow Tear rev 36936575: "9 seconds", "Gaining further stacks does not refresh the duration", "Deals magic damage per stack at the end of the duration". */
    static void shadowTear(Native950BAmascut m) {
        Native950BAmascutEncounter e = fresh(m, 100);
        a.move(e.tile(2250, 1925)); safe(2);
        NPC t1 = e.battle.place(Native950BAmascut.TEAR, new WorldTile(2251, 1925, 0)), t2 = e.battle.place(Native950BAmascut.TEAR, new WorldTile(2252, 1925, 0));
        e.finale.tears.add(t1); e.finale.tears.add(t2);
        a.player.setHitpoints(a.player.getMaxHitpoints());
        int mark = a.frames.size();
        e.finale.absorb(a.player, t1); e.finale.absorb(a.player, t2);
        int hp = a.player.getHitpoints();
        tick(13);
        check(a.player.getHitpoints() >= hp, "no tear explodes before the 9 seconds end (master: a hit 3 s after each tear) " + (hp - a.player.getHitpoints()));
        check(toggled(a, mark, 51850, 1) && Integer.valueOf(2).equals(varp(a, mark, 12277)), "Shadow Tear (Infobox Buff 51850) on the debuff bar with two stacks (varp 12277 = 2)");
        tick(3);
        int dealt = (hp - a.player.getHitpoints()) * 10;
        check(dealt >= 1500, "one explosion at the end dealing damage per stack (two stacks ~2,200 LP at 100%): " + dealt);
        check(toggled(a, mark, 51850, 0), "and the entry leaves the bar");
        outside();
    }

    /** Transcript:Lone Soul rev 36811757 (#50C332), "As soon as a fight starts at 2000% and higher enrage". */
    static void loneSoul(Native950BAmascut m) {
        Native950BAmascutEncounter e = fresh(m, 2000);
        a.clearSaid();
        a.move(e.tile(2262, 1932)); safe(3);
        check(e.phase == 1, "fixture: the 2,000% fight starts");
        check(a.said("<col=50c332>Amascut is judging your soul. You can't directly benefit from Heal Other, Heal Group, or Intercept."), "Lone Soul: the transcript's line in #50C332 " + a.messages());
        outside();
    }

    /** A RUNCLIENTSCRIPT (the pop-up) since {@code mark} carries the text (chat lines are MESSAGE_GAME frames). */
    static boolean popup(Native950BossSeamAcceptance.Client c, int mark, String text) { return script(c, mark, text); }

    /** Transcript:Amascut, the Devourer rev 37180346: the pop-ups and lines the branch adds in phases 2-7. */
    static void popups(Native950BAmascut m) {
        Native950BAmascutEncounter e = fresh(m, 100);
        a.move(e.tile(2262, 1932)); safe(3);
        check(e.phase == 1, "fixture: awake");
        int mark = a.frames.size();
        e.toPrisons(2); safe(4);
        check(e.phase == 2 && e.prisons.prisons.size() == 2, "fixture: the phase-2 prisons");
        check(popup(a, mark, "Amascut marks you with Apmeken's Burden."), "Apmeken's Burden at the start of phase 2 also raises its pop-up");
        Native950BAmascutPrisons.Prison pr = e.prisons.prisons.get(0), other = e.prisons.prisons.get(1);
        a.clearSaid(); mark = a.frames.size();
        e.prisons.liberate(a.player, pr); safe(1);
        check(a.said("<col=eb2f2f>There are chains keeping the echo imprisoned.") && popup(a, mark, "There are chains keeping the echo imprisoned."), "chained echo: #EB2F2F line and warning pop-up " + a.messages());
        pr.freed = true; other.freed = true;
        e.prisons.liberate(a.player, pr); safe(1);
        check(e.prisons.carrier == a.player, "fixture: a fragment follows");
        mark = a.frames.size();
        e.prisons.liberate(a.player, other); safe(1);
        check(popup(a, mark, "A fragment of Tumeken is following you..."), "a second echo while a fragment follows: the warning pop-up");
        e.prisons.dropFragment(); safe(1);
        for (Native950BAmascutAdd g : pr.gorillas) g.dead = true;
        a.move(e.tile(2250, 1925)); safe(1);
        e.held.put(a.player, Native950BossClock.now() + 30);
        mark = a.frames.size();
        e.prisons.enter(a.player, pr); safe(2);
        check(popup(a, mark, "The Scarab is sucked into portal."), "a held scarab thrown into the gateway: the pop-up");
        a.move(e.tile(2250, 1925)); safe(2);
        Native950BAmascutAdd chain = pr.chains[0];
        check(chain != null && chain.fight != null, "fixture: a chain");
        chain.carapace = true;
        mark = a.frames.size();
        String refusal = chain.attackRequested(chain.fight, a.player); safe(1);
        check(refusal != null && refusal.endsWith("is protected by a rough carapace.") && popup(a, mark, "is protected by a rough carapace."), "a carapace refusal also raises the red pop-up (" + refusal + ")");
        e.held.put(a.player, Native950BossClock.now() + 30);
        a.clearSaid(); mark = a.frames.size();
        refusal = chain.attackRequested(chain.fight, a.player); safe(1);
        check(popup(a, mark, "The explosive scarab cracks open the carapace.") && !a.said("cracks open the carapace"),
            "a thrown scarab: the green pop-up; its chat line is the refusal alone (master printed it twice) " + a.messages());
        Native950BAmascutAdd sh = e.spawnAdd(Native950BAmascutAdd.Kind.SHADOW, new WorldTile(2254, 1925, 0), -1);
        a.clearSaid(); mark = a.frames.size();
        sh.statusApplied(sh.fight, a.player, Native950BossFight.StatusKind.STUN, 3); safe(1);
        check(a.said("Your stun locks the Shadow of Amascut in place.") && voices(a, mark).contains(58153),
            "stunning a shadow clone: \"Your stun locks the Shadow of Amascut in place.\" and Amascut's \"Your companions will betray you... they always do.\" (58153) " + a.messages());
        e.removeAdd(sh);
        e.prisons.end();
        e.phase = 6; e.battle.setPhase(6);
        mark = a.frames.size();
        e.finale.callShadows(); safe(3);
        check(voices(a, mark).contains(58379) && voices(a, mark).contains(58205), "calling the shadows: \"I WILL NOT BE SUBJUGATED BY A MORTAL!\" (58379) then \"FALL TO THE SHADOW\" (58205) " + voices(a, mark));
        outside();
        e = fresh(m, 100);
        a.move(e.tile(2262, 1932)); safe(3);
        Native950BAmascutAdd croc = e.spawnAdd(Native950BAmascutAdd.Kind.CROCODILE, new WorldTile(2263, 1932, 0), -1);
        a.clearSaid();
        int special = Native950BAmascutData.constant("crocodileSpecialEvery");
        for (int tries = 0; tries < 8 && !a.said("drains your adrenaline"); tries++) {
            croc.attacks = special; croc.fight.setTarget(a.player); croc.fight.setNextAttack(0);
            safe(3);
        }
        check(a.said("<col=ff0000>The Modest crocodile demon drains your adrenaline."), "the crocodile's water throw: its line in #FF0000 " + a.messages());
        outside();
    }

    static void defeat(Native950World w, Native950BAmascut m) {
        outside();
        m.create(a.player, 0); safe(4);
        Native950BAmascutEncounter e = m.encounter(a.player);
        check(e != null, "fixture: normal encounter");
        a.move(e.tile(2262, 1932)); safe(3);
        check(e.phase == 1, "fixture: awake");
        e.prisons.end(); e.phase = 5; e.battle.setPhase(5); e.finale.beginP5(); safe(2);
        a.npc(e.npc, 2); safe(2);
        int kc = Native950BossKillCount.kills(a.player, "amascut");
        a.clearSaid();
        int mark = a.frames.size();
        e.npc.setHitpoints(1);
        w.nativeCombat().abilityHit(a.player, e.npc, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1);
        for (int i = 0; i < 12 && !e.complete; i++) safe(1);
        safe(4);
        check(e.complete, "fixture: Amascut kneels in defeat");
        check(Native950BossKillCount.kills(a.player, "amascut") == kc + 1, "fixture: kill credited");
        check(a.said("Completion Time:"), "the transcript's \"Completion Time:\" line " + a.messages());
        check(a.said("You have killed " + (kc + 1) + " Amascut, the Devourer in normal mode."), "the transcript's KC line \"You have killed [number] Amascut, the Devourer in normal mode.\"");
        check(!a.said("kill count is:"), "and no generic \"Your ... kill count is\" line " + a.messages());
        check(voices(a, mark).contains(58202) && voices(a, mark).contains(58321), "\"I WILL NOT BE DENIED.\" (58202) and \"NO!\" (58321) are spoken at the defeat " + voices(a, mark));
        outside();
    }
}
