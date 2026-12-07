package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;

import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH zamorak: the wiki-authenticity checks added on branch b/zamorak for Zamorak, Lord of Chaos. Real sessions on embedded
 * channels, encrypted inputs, real production ticks; every presentation check decodes the frames the client received.
 * Uses only APIs that also exist on master (negative control: compiled and run against master's classes it fails by name).
 *
 * <p>Wiki: The Zamorakian Undercity/Strategies rev 37163315; Transcript:Zamorak, Lord of Chaos rev 37087418; Transcript:The
 * Zamorakian Undercity (entry/escape menus); Module:Rune pads calculator rev 36010899; Choking / Flames of Zamorak (status) /
 * Inner Chaos (Infobox Buff ids); Holy Zamorak (track 1564); File pages of the voice lines ({{Voice license|...|id=N}}).
 */
public final class Native950BZamorakAuthenticityAcceptance {
    static int checks;
    static final List<String> failed = new ArrayList<String>();
    static final Charset CP1252 = Charset.forName("windows-1252");
    static void check(boolean value, String label) { if (!value) throw new AssertionError(label); System.out.println("ok " + (++checks) + " " + label); }
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void safe(Player p, int n) { Native950BZamorakAcceptance.safe(p, n); }
    static void safe(List<Native950BossSeamAcceptance.Client> cs, int n) { Native950BZamorakAcceptance.safe(cs, n); }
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
            final long seed = Long.getLong("zamorak.seed", 20261004L);
            System.out.println("boss random seed " + seed);
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.seeded(seed));
            Native950World w = Native950World.getInstance();
            w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-zamorak-auth-"));
            w.execute(() -> { run(w, store); return null; }).get(1500, TimeUnit.SECONDS);
            if (!failed.isEmpty()) { System.out.println("FAIL Native950BZamorakAuthenticityAcceptance: " + failed.size() + " scenario(s): " + failed); System.exit(1); }
            System.out.println("PASS Native950BZamorakAuthenticityAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }

    // ================================================================= wire helpers
    static List<byte[]> bodies(Native950BossSeamAcceptance.Client a, int from, ServerPacket kind) {
        List<byte[]> out = new ArrayList<byte[]>();
        for (int i = Math.max(0, from); i < a.frames.size(); i++) if (a.frames.get(i).kind == kind) out.add(a.frames.get(i).body);
        return out;
    }
    static boolean contains(byte[] body, String text) {
        byte[] t = text.getBytes(CP1252);
        outer: for (int i = 0; i + t.length <= body.length; i++) { for (int j = 0; j < t.length; j++) if (body[i + j] != t[j]) continue outer; return true; }
        return false;
    }
    /** Some IF_SETTEXT / RUNCLIENTSCRIPT frame since {@code from} carries {@code text}. */
    static boolean shown(Native950BossSeamAcceptance.Client a, int from, String text) {
        for (ServerPacket k : new ServerPacket[]{ServerPacket.IF_SETTEXT, ServerPacket.RUNCLIENTSCRIPT})
            for (byte[] b : bodies(a, from, k)) if (contains(b, text)) return true;
        return false;
    }
    static boolean script(Native950BossSeamAcceptance.Client a, int from, String text) {
        for (byte[] b : bodies(a, from, ServerPacket.RUNCLIENTSCRIPT)) if (contains(b, text)) return true;
        return false;
    }
    static int be32(byte[] x, int at) { return ((x[at] & 255) << 24) | ((x[at + 1] & 255) << 16) | ((x[at + 2] & 255) << 8) | (x[at + 3] & 255); }
    /** VORBIS_SPEECH_SOUND (44): BE int sound id, loops, BE u16 delay, volume. */
    static List<Integer> voices(Native950BossSeamAcceptance.Client a, int from) {
        List<Integer> out = new ArrayList<Integer>();
        for (byte[] b : bodies(a, from, ServerPacket.VORBIS_SPEECH_SOUND)) out.add(be32(b, 0));
        return out;
    }
    /** RESUME_PAUSEBUTTON on the 720 "Select an option" row (720:1, 20, 23, ...). */
    static void select720(Native950BossSeamAcceptance.Client a, int row) {
        int[] buttons = {1, 20, 23, 26, 29, 32, 35, 38, 41, 44};
        io.netty.buffer.ByteBuf b = io.netty.buffer.Unpooled.buffer(6); b.writeInt((720 << 16) | buttons[row]); b.writeByte(255); b.writeByte(127); a.send(101, b);
    }
    static void reply(Native950BossSeamAcceptance.Client a, int component) { Native950BAraxxorAcceptance.reply(a, component); }

    static Native950BZamorakFight fresh(Native950BZamorak m, Native950BossSeamAcceptance.Client a, Native950BZamorakRules.Mode mode, int enrage) {
        if (Native950Instances.of(a.player) != null) { Native950BossInstances.leave(a.player); safe(a.player, 3); }
        if (!a.player.matches(Native950BZamorak.OUTSIDE)) a.move(Native950BZamorak.OUTSIDE);
        safe(a.player, 3);
        m.start(a.player, mode, enrage);
        safe(a.player, 4);
        Native950BZamorakFight f = m.run(a.player);
        check(f != null && f.mode == mode && f.enrage == (mode == Native950BZamorakRules.Mode.HARD ? enrage : 0), "fixture: a " + mode + " " + enrage + "% encounter for " + a.name);
        return f;
    }

    // ================================================================= scenarios
    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        w.addAuthoredNpc(bank, null, 0);
        final Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(w, "zauth-a", 1, new int[]{19, 29, 31, 37}, Native950BZamorak.OUTSIDE, content, store, bank);
        final Native950BossSeamAcceptance.Client b = new Native950BossSeamAcceptance.Client(w, "zauth-b", 2, new int[]{23, 29, 41, 43}, new WorldTile(1760, 1339, 0), content, store, bank);
        try {
            Native950BZamorakAcceptance.gear(a.player); Native950BZamorakAcceptance.gear(b.player);
            final Native950BZamorak m = Native950BZamorakAcceptance.module();
            scenario("entry menu and the 720 enrage window (Transcript:The Zamorakian Undercity)", () -> entry(m, a));
            scenario("escape asks LEAVE COMPLETELY? (Transcript:The Zamorakian Undercity)", () -> escape(m, a));
            scenario("boss bar: the grey / red secondary bar is HUD bar 3", () -> hud(w, m, a));
            scenario("pad refusal: #EB2F2F and the warning pop-up (Transcript)", () -> warning(w, m, a));
            scenario("music: Holy Zamorak in the crater", () -> music(m, a));
            scenario("voice-over: the engage line and a special in a group (in Infernus too)", () -> voice(w, m, a, b));
            scenario("buff bar: Choking with its stack count", () -> choking(w, m, a));
            scenario("Adrenaline Cage hits only its target", () -> cage(w, m, a, b));
            scenario("buff bar: Sword of Edicts near the sword, the Cage's prayer lock-out with its countdown", () -> swordAndPrayers(w, m, a, b));
            scenario("Decimate needs one stun per player in the arena", () -> decimateCount(w, m, a, b));
            scenario("phase 7: hex/edict stacks reversed (calculator pad[7] = activation index)", () -> phaseSeven(w, m, a));
            scenario("phase 7: the fixated demon's warning pop-up, the charge bar over the life bar", () -> lastStandBars(w, m, a));
            scenario("kill: one KC line, the transcript's", () -> killLine(w, m, a));
            scenario("hygiene", () -> {
                check(Native950BossHooks.failures().isEmpty(), "no isolated boss hook failures " + Native950BossHooks.failures());
                a.healthy("end"); b.healthy("end");
            });
        } finally {
            w.releaseForTest(a.session); a.released = true;
            w.releaseForTest(b.session); b.released = true;
        }
    }

    static void out(Native950BossSeamAcceptance.Client... cs) {
        for (Native950BossSeamAcceptance.Client c : cs) if (Native950Instances.of(c.player) != null) Native950BossInstances.leave(c.player);
        for (Native950BossSeamAcceptance.Client c : cs) { c.player.getDialogueManager().finishDialogue(); if (Native950OptionSelector.isOpen(c.player)) Native950OptionSelector.close(c.player); }
        tick(3);
    }

    static void entry(Native950BZamorak m, Native950BossSeamAcceptance.Client a) {
        out(a);
        if (!a.player.matches(Native950BZamorak.OUTSIDE)) a.move(Native950BZamorak.OUTSIDE);
        safe(a.player, 3);
        WorldObject door = Native950BossSeamAcceptance.objectAt(Native950BZamorak.ENTRANCE, Native950BZamorak.ENTRANCE_TILE);
        check(door != null, "the Zamorakian Undercity entrance 124285");
        int mark = a.frames.size();
        a.object(door, 1, Native950BZamorak.ENTRANCE); safe(a.player, 5);
        check(shown(a, mark, "WOULD YOU LIKE TO ENTER THE ZAMORAKIAN UNDERCITY?"), "Enter shows the transcript's title \"WOULD YOU LIKE TO ENTER THE ZAMORAKIAN UNDERCITY?\"");
        for (String o : new String[]{"Normal mode", "Story mode", "Enrage mode", "Not now"}) check(shown(a, mark, o), "option \"" + o + "\"");
        mark = a.frames.size();
        reply(a, 18); safe(a.player, 3);   // OPTION_3 "Enrage mode"
        check(Native950OptionSelector.isOpen(a.player), "Enrage mode opens the SELECT AN OPTION window (interface 720)");
        check(script(a, mark, "Choose initial enrage."), "subtitle \"Choose initial enrage.\" (transcript)");
        for (String o : new String[]{"0% enrage", "Last used enrage", "Select custom enrage", "Cancel"}) check(script(a, mark, o), "720 row \"" + o + "\"");
        mark = a.frames.size();
        select720(a, 2); safe(a.player, 3);   // "Select custom enrage"
        check(script(a, mark, "Enter the enrage you would like to start at:"), "custom enrage asks \"Enter the enrage you would like to start at:\" (transcript)");
        a.text("100"); safe(a.player, 6);
        Native950BZamorakFight f = m.run(a.player);
        check(f != null && f.mode == Native950BZamorakRules.Mode.HARD && f.enrage == 100, "the typed enrage starts a 100% encounter");
        out(a);
    }

    static void escape(Native950BZamorak m, Native950BossSeamAcceptance.Client a) {
        Native950BZamorakFight f = fresh(m, a, Native950BZamorakRules.Mode.NORMAL, 0);
        WorldObject rift = Native950BossSeamAcceptance.objectAt(Native950BZamorak.RIFT, f.tile(Native950BZamorakArena.RIFT));
        a.move(f.tile(new WorldTile(1536, 1749, 0))); safe(a.player, 2);
        int mark = a.frames.size();
        a.object(rift, 2, Native950BZamorak.RIFT); safe(a.player, 4);
        check(m.run(a.player) == f, "Escape does not leave at once");
        check(shown(a, mark, "LEAVE COMPLETELY?") && shown(a, mark, "Yes, I want to leave the Zamorakian Undercity") && shown(a, mark, "Not yet."), "Escape asks \"LEAVE COMPLETELY?\" (transcript)");
        reply(a, 13); safe(a.player, 3);   // "Not yet."
        check(m.run(a.player) == f, "\"Not yet.\" stays");
        a.object(rift, 2, Native950BZamorak.RIFT); safe(a.player, 4);
        reply(a, 8); safe(a.player, 8);
        check(Native950Instances.of(a.player) == null, "\"Yes, I want to leave the Zamorakian Undercity\" leaves");
        out(a);
    }

    static void hud(Native950World w, Native950BZamorak m, Native950BossSeamAcceptance.Client a) {
        Native950BZamorakFight f = fresh(m, a, Native950BZamorakRules.Mode.NORMAL, 0);
        Native950BZamorakAcceptance.killChannellers(w, f, a);
        f.pauseUntil = Long.MAX_VALUE;
        safe(a.player, 2);
        check(f.bar == Native950BZamorakFight.Bar.GREY, "fixture: grey secondary bar");
        Integer third = Native950BossHud.sentVarbit(a.player, 53298), colour = Native950BossHud.sentVarp(a.player, 10945);
        check(third != null && third == f.shieldMax && Native950BossHud.sentVarbit(a.player, 53297) == f.shieldLp,
            "the grey bar is drawn as HUD bar 3 (varbits 53297/53298 = " + Native950BossHud.sentVarbit(a.player, 53297) + "/" + third + ", shield " + f.shieldLp + "/" + f.shieldMax + ")");
        check(colour != null && colour == 3682352, "grey state: bar-3 colour varp 10945 = 0x383030 (" + colour + ")");
        Native950BZamorakAcceptance.chargePad(f, a, 0);
        safe(a.player, 1);
        check(f.bar == Native950BZamorakFight.Bar.RED && Native950BossHud.sentVarp(a.player, 10945) == -1 && Native950BossHud.sentVarbit(a.player, 53297) == f.shieldLp,
            "red state: struct 46256 colour (varp 10945 = -1), bar 3 keeps the red bar's life points");
        Native950BZamorakAcceptance.breakShield(w, f, a);
        safe(a.player, 1);
        check(Native950BossHud.sentVarbit(a.player, 53298) == 0, "green: bar 3 hidden, the actual health bar returns");
        out(a);
    }

    static void warning(Native950World w, Native950BZamorak m, Native950BossSeamAcceptance.Client a) {
        Native950BZamorakFight f = fresh(m, a, Native950BZamorakRules.Mode.NORMAL, 0);
        Native950BZamorakAcceptance.killChannellers(w, f, a);
        f.pauseUntil = Long.MAX_VALUE;
        Native950BZamorakAcceptance.chargePad(f, a, 0);
        Native950BZamorakAcceptance.breakShield(w, f, a);
        Native950BZamorakAcceptance.downToThreshold(w, f, a);
        a.clearSaid();
        int mark = a.frames.size();
        a.move(f.tile(Native950BZamorakArena.PADS[1])); safe(a.player, 3);
        check(a.said("<col=eb2f2f>" + Native950BZamorakMechanics.BLOCKED), "pad refusal in #EB2F2F (transcript colour) " + a.messages());
        boolean popup = false;
        for (byte[] body : bodies(a, mark, ServerPacket.RUNCLIENTSCRIPT)) if (contains(body, Native950BZamorakMechanics.BLOCKED) && !contains(body, "<col=")) popup = true;
        check(popup, "and the warning pop-up (CS2 1211) with the same text");
        out(a);
    }

    static void music(Native950BZamorak m, Native950BossSeamAcceptance.Client a) {
        fresh(m, a, Native950BZamorakRules.Mode.NORMAL, 0);
        safe(a.player, 2);
        Native950RegionMusicCatalog.Track track = new Native950RegionMusicCatalog().lookup(Native950Session.musicRegionId(a.player));
        check(track != null && track.trackId == 1564 && "Holy Zamorak".equals(track.name), "the crater plays Holy Zamorak (track 1564), not silence (" + (track == null ? "none" : track.name) + ")");
        out(a);
    }

    static void voice(Native950World w, Native950BZamorak m, Native950BossSeamAcceptance.Client a, Native950BossSeamAcceptance.Client b) {
        List<Native950BossSeamAcceptance.Client> both = new ArrayList<Native950BossSeamAcceptance.Client>();
        both.add(a); both.add(b);
        out(b);
        Native950BZamorakFight f = fresh(m, a, Native950BZamorakRules.Mode.NORMAL, 0);
        check(Native950BossInstances.join(b.player, "zamorak", a.player.getUsername()), "fixture: a second player joins before the start");
        safe(both, 4);
        int ma = a.frames.size(), mb = b.frames.size();
        for (NPC c : new ArrayList<NPC>(f.channellers)) { Native950BZamorakAcceptance.hit(w, a, c, 8000); Native950BZamorakAcceptance.hit(w, b, c, 8000); safe(both, 1); }
        safe(both, 4);
        check(f.stage == Native950BZamorakFight.Stage.FIGHT && f.team == 2, "fixture: duo fight");
        check(voices(a, ma).contains(54903) && voices(b, mb).contains(54903), "\"You made it. But this is as far as you go.\" is voiced (54903, wiki File page id) " + voices(a, ma));
        f.pauseUntil = Long.MAX_VALUE;
        // the second player in the crater, the first in Infernus
        a.move(f.tile(Native950BZamorakArena.INFERNUS_ARRIVAL)); b.move(f.tile(new WorldTile(1536, 1734, 0))); safe(both, 2);
        check(f.inInfernus(a.player) && f.inCrater(b.player), "fixture: one player in Infernus, one in the crater");
        ma = a.frames.size(); mb = b.frames.size();
        f.pauseUntil = 0; f.autosToSpecial = 0; f.fight.setNextAttack(0); f.lastSpecial = Native950BZamorakRules.Special.TOMB; f.phase = Math.max(1, f.phase);
        f.bar = Native950BZamorakFight.Bar.RED;
        safe(both, 1);
        f.pauseUntil = Long.MAX_VALUE;
        check(f.lastSpecial == Native950BZamorakRules.Special.DESTRUCTION, "fixture: Rune of Destruction");
        check(voices(b, mb).contains(54885), "\"You're already dead.\" voiced to the crater (54885) " + voices(b, mb));
        check(voices(a, ma).contains(54885), "and, in a group, to the player inside Infernus (patch notes 18 Jul 2022) " + voices(a, ma));
        out(a, b);
    }

    static void choking(Native950World w, Native950BZamorak m, Native950BossSeamAcceptance.Client a) {
        Native950BZamorakFight f = fresh(m, a, Native950BZamorakRules.Mode.NORMAL, 0);
        Native950BZamorakAcceptance.killChannellers(w, f, a);
        f.pauseUntil = Long.MAX_VALUE;
        WorldObject rift = Native950BossSeamAcceptance.objectAt(Native950BZamorak.RIFT, f.tile(Native950BZamorakArena.RIFT));
        a.move(f.tile(new WorldTile(1536, 1749, 0))); safe(a.player, 2);
        int mark = a.frames.size();
        a.object(rift, 1, Native950BZamorak.RIFT); safe(a.player, 6);
        check(f.inInfernus(a.player) && f.mech.chokingStacks(a.player) == 1, "fixture: one Choking stack in Infernus");
        check(Native950BossHud.shownBuffs(a.player).contains(41787) && Native950BuffBar.shown(a.player, 41787) >= 0, "Choking (Infobox Buff 41787) is on the player's bar");
        boolean stacks = false;
        for (byte[] x : bodies(a, mark, ServerPacket.VARBIT_LARGE)) if (((x[4] & 255) | (x[5] & 255) << 8) == 51494 && be32(x, 0) == 1) stacks = true;
        check(stacks, "its stack count rides varbit 51494 (CS2 11077 case 41787) = 1");
        WorldObject portal = Native950BossSeamAcceptance.objectAt(Native950BZamorakFight.PORTAL, f.tile(Native950BZamorakArena.INFERNUS_PORTAL));
        a.object(portal, 1, Native950BZamorakFight.PORTAL); safe(a.player, 8);
        check(f.inCrater(a.player) && Native950BossHud.shownBuffs(a.player).contains(41787), "Choking stays until the player leaves the encounter (wiki duration)");
        out(a);
        check(!Native950BossHud.shownBuffs(a.player).contains(41787), "leaving the encounter removes Choking");
    }

    static Native950BZamorakFight duo(Native950World w, Native950BZamorak m, Native950BossSeamAcceptance.Client a, Native950BossSeamAcceptance.Client b, List<Native950BossSeamAcceptance.Client> both) {
        out(b);
        Native950BZamorakFight f = fresh(m, a, Native950BZamorakRules.Mode.NORMAL, 0);
        check(Native950BossInstances.join(b.player, "zamorak", a.player.getUsername()), "fixture: duo");
        safe(both, 4);
        for (NPC c : new ArrayList<NPC>(f.channellers)) { Native950BZamorakAcceptance.hit(w, a, c, 8000); Native950BZamorakAcceptance.hit(w, b, c, 8000); safe(both, 1); }
        safe(both, 4);
        f.pauseUntil = Long.MAX_VALUE;
        check(f.stage == Native950BZamorakFight.Stage.FIGHT, "fixture: Zamorak engaged");
        return f;
    }

    static void cage(Native950World w, Native950BZamorak m, Native950BossSeamAcceptance.Client a, Native950BossSeamAcceptance.Client b) {
        List<Native950BossSeamAcceptance.Client> both = new ArrayList<Native950BossSeamAcceptance.Client>();
        both.add(a); both.add(b);
        Native950BZamorakFight f = duo(w, m, a, b, both);
        b.move(f.tile(new WorldTile(1540, 1734, 0))); a.move(f.tile(new WorldTile(1532, 1734, 0))); safe(both, 2);
        f.enterGreen();
        f.phase = 2; f.lastSpecial = Native950BZamorakRules.Special.TOMB;
        f.fight.setTarget(a.player);
        a.player.setHitpoints(a.player.getMaxHitpoints()); b.player.setHitpoints(b.player.getMaxHitpoints());
        f.special();
        f.pauseUntil = Long.MAX_VALUE;
        check(f.lastSpecial == Native950BZamorakRules.Special.CAGE, "fixture: Adrenaline Cage on " + a.name);
        a.move(f.tile(new WorldTile(1527, 1734, 0)));   // the target runs out of the circle before the barrage
        int bHp = b.player.getHitpoints(), aHp = a.player.getHitpoints();
        tick(10);
        check(b.player.getHitpoints() == bHp, "the other player takes no Cage hit (master hit everyone when nobody stood in the circle)");
        check(a.player.getHitpoints() < aHp, "the target outside the circle takes the soft typeless hits");
        a.player.setHitpoints(a.player.getMaxHitpoints());
        out(a, b);
    }

    /** The buff-bar toggle 10624(struct, on) / countdown 4252(struct, ticks) / varp writes a client received since {@code mark}. */
    static List<Native950BossSeamAcceptance.Frame> since(Native950BossSeamAcceptance.Client c, int mark) { return new ArrayList<Native950BossSeamAcceptance.Frame>(c.frames.subList(Math.max(0, mark), c.frames.size())); }
    static boolean toggled(Native950BossSeamAcceptance.Client c, int mark, int struct, int on) { return Native950BKezalamVisualsAcceptance.script(since(c, mark), 10624, struct, on); }
    static boolean countdown(Native950BossSeamAcceptance.Client c, int mark, int struct, int ticks) { return Native950BKezalamVisualsAcceptance.script(since(c, mark), 4252, struct, ticks); }

    static void swordAndPrayers(Native950World w, Native950BZamorak m, Native950BossSeamAcceptance.Client a, Native950BossSeamAcceptance.Client b) {
        List<Native950BossSeamAcceptance.Client> both = new ArrayList<Native950BossSeamAcceptance.Client>();
        both.add(a); both.add(b);
        Native950BZamorakFight f = duo(w, m, a, b, both);
        // Sword of Edicts (status) rev 36202230: applied near the sword once the V rune is restored, "Removed upon moving away"
        f.mech.padPhase[Native950BZamorakMechanics.PAD_V] = 1;   // fixture: the fifth rune restored
        a.move(f.tile(Native950BZamorakArena.SWORD.transform(0, 3, 0))); b.move(f.tile(new WorldTile(1540, 1748, 0))); safe(both, 2);
        int mark = a.frames.size();
        a.npc(Native950BZamorakAcceptance.npc(f, Native950BZamorakFight.SWORD), 1); safe(both, 3);
        check(f.mech.swordActive(a.player), "fixture: Check siphons the sword's defensive power");
        check(Native950BossHud.shownBuffs(a.player).contains(41789) && toggled(a, mark, 41789, 1),
            "Sword of Edicts (Infobox Buff 41789) joins the buff bar: RUNCLIENTSCRIPT 10624(41789, 1)");
        mark = a.frames.size();
        a.move(f.tile(new WorldTile(1536, 1748, 0))); safe(both, 2);
        check(!f.mech.swordActive(a.player) && !Native950BossHud.shownBuffs(a.player).contains(41789) && toggled(a, mark, 41789, 0),
            "moving away from the sword removes it (10624(41789, 0))");
        // Adrenaline Cage: "Zamorak will drop the overhead prayers of all players for 3 seconds" -> 37423 with a 5-tick countdown
        a.move(f.tile(new WorldTile(1532, 1734, 0))); b.move(f.tile(new WorldTile(1540, 1734, 0))); safe(both, 2);
        f.enterGreen();
        f.phase = 2; f.lastSpecial = Native950BZamorakRules.Special.TOMB;
        f.fight.setTarget(a.player);
        int ma = a.frames.size(), mb = b.frames.size();
        f.special();
        f.pauseUntil = Long.MAX_VALUE;
        check(f.lastSpecial == Native950BZamorakRules.Special.CAGE, "fixture: Adrenaline Cage");
        safe(both, 1);
        check(toggled(a, ma, 37423, 1) && countdown(a, ma, 37423, 5) && toggled(b, mb, 37423, 1) && countdown(b, mb, 37423, 5),
            "every crater player gets \"You are unable to use overhead protection prayers and deflection curses.\" (37423) with a 5-tick countdown");
        ma = a.frames.size(); mb = b.frames.size();
        safe(both, 6);
        check(toggled(a, ma, 37423, 0) && toggled(b, mb, 37423, 0) && !Native950BossHud.shownBuffs(a.player).contains(37423),
            "the debuff leaves the bar when the lock-out ends");
        out(a, b);
    }

    static void decimateCount(Native950World w, Native950BZamorak m, Native950BossSeamAcceptance.Client a, Native950BossSeamAcceptance.Client b) {
        List<Native950BossSeamAcceptance.Client> both = new ArrayList<Native950BossSeamAcceptance.Client>();
        both.add(a); both.add(b);
        Native950BZamorakFight f = duo(w, m, a, b, both);
        b.move(f.tile(Native950BZamorakArena.INFERNUS_ARRIVAL)); safe(both, 2);
        a.move(f.tile(new WorldTile(1536, 1734, 0))); safe(both, 1);
        f.mech.decimate(false);
        check(f.mech.stunsNeeded == 1, "Decimate needs one stun per player in the arena (1 here, the other is in Infernus): " + f.mech.stunsNeeded);
        f.mech.cancelSpecials();
        out(a, b);
    }

    static Native950BZamorakFight[] lastStand = new Native950BZamorakFight[1];

    static void phaseSeven(Native950World w, Native950BZamorak m, Native950BossSeamAcceptance.Client a) {
        Native950BZamorakFight f = lastStand[0] = fresh(m, a, Native950BZamorakRules.Mode.HARD, 100);
        Native950BZamorakAcceptance.killChannellers(w, f, a);
        f.pauseUntil = Long.MAX_VALUE;
        Native950BZamorakAcceptance.chargePad(f, a, 0);
        for (int pad = 1; pad <= 5; pad++) {
            Native950BZamorakAcceptance.breakShield(w, f, a);
            Native950BZamorakAcceptance.downToThreshold(w, f, a);
            Native950BZamorakAcceptance.killWitch(w, f, a);
            Native950BZamorakAcceptance.chargePad(f, a, pad);
            f.pauseUntil = Long.MAX_VALUE;
        }
        check(f.phase == 6 && f.mech.hexStacks(0) == 6 && f.mech.hexStacks(5) == 1, "phase 6: the first rune has 6 stacks, the sixth 1 (calculator j-i+1)");
        Native950BZamorakAcceptance.breakShield(w, f, a);
        int guard = 0;
        lastStandMark = a.frames.size();
        while (f.stage == Native950BZamorakFight.Stage.FIGHT && guard++ < 20) { Native950BZamorakAcceptance.hit(w, a, f.boss, 32000); safe(a.player, 1); }
        safe(a.player, 3);
        check(f.stage == Native950BZamorakFight.Stage.LAST_STAND, "fixture: the phase-7 last stand");
        for (int pad = 0; pad < 6; pad++)
            check(f.mech.hexStacks(pad) == pad + 1, "phase 7: rune " + Native950BZamorakArena.LETTERS[pad] + " activated " + (pad + 1) + (pad == 0 ? "st" : pad == 1 ? "nd" : pad == 2 ? "rd" : "th")
                + " has " + (pad + 1) + " stack(s) (reversed; calculator pad[7] = i): " + f.mech.hexStacks(pad));
    }

    /** Frames index just before the phase-7 transition (phaseSeven), for the warning pop-up check. */
    static int lastStandMark = -1;

    /**
     * Transcript:Zamorak, Lord of Chaos: the fixated Chaos Demon line (#EB2F2F on master) also raises the warning pop-up; "A red
     * bar showing how much damage Zamorak's charged attack will do also replaces his current life points bar." (HUD bar 3).
     */
    static void lastStandBars(Native950World w, Native950BZamorak m, Native950BossSeamAcceptance.Client a) {
        Native950BZamorakFight f = lastStand[0];
        check(f != null && f.stage == Native950BZamorakFight.Stage.LAST_STAND && lastStandMark >= 0, "fixture: the last stand of the previous scenario");
        boolean pop = false;
        for (byte[] body : bodies(a, lastStandMark, ServerPacket.RUNCLIENTSCRIPT))
            if (contains(body, "A Chaos Demon is fixated on you. Watch out!") && !contains(body, "<col=")) pop = true;
        check(pop, "the last stand's fixated Chaos Demon also raises the transcript's warning pop-up");
        for (int i = 0; i < f.c("autoSpeed") * 2 + 4 && f.mech.last != Native950BZamorakMechanics.Last.CHARGING; i++) safe(a.player, 1);
        check(f.mech.last == Native950BZamorakMechanics.Last.CHARGING, "fixture: Zamorak conjures the world-ending attack");
        safe(a.player, 3);
        Integer max = Native950BossHud.sentVarbit(a.player, 53298), cur = Native950BossHud.sentVarbit(a.player, 53297), colour = Native950BossHud.sentVarp(a.player, 10945);
        check(max != null && max == f.c("phase7ChargeCap") && cur != null && cur > 0 && cur <= f.mech.charge && (colour == null || colour == -1),
            "the charge is HUD bar 3 over the life bar (struct red): " + cur + " / " + max + ", colour override " + colour);
    }

    static void killLine(Native950World w, Native950BZamorak m, Native950BossSeamAcceptance.Client a) {
        Native950BZamorakFight f = lastStand[0];
        check(f != null && f.stage == Native950BZamorakFight.Stage.LAST_STAND && m.run(a.player) == f, "fixture: the last stand of the previous scenario");
        safe(a.player, f.c("autoSpeed") * 2 + 6);
        for (int k = 0; k < f.mech.required.size(); k++) {
            int rune = f.mech.required.get(k), before = f.mech.disruptions[rune], tries = 0;
            while (f.mech.disruptions[rune] == before && tries++ < 6) { Native950BZamorakAcceptance.hit(w, a, f.mech.runes[rune], 13000); safe(a.player, 1); }
        }
        check(f.mech.last == Native950BZamorakMechanics.Last.STUMBLE, "fixture: severed");
        a.clearSaid();
        int guard = 0;
        while (!f.complete() && guard++ < 20) { Native950BZamorakAcceptance.hit(w, a, f.boss, 32000); safe(a.player, 1); }
        safe(a.player, 6);
        check(f.complete(), "fixture: banished");
        check(a.said("Zamorak, Lord of Chaos in solo mode."), "the transcript's KC line");
        check(!a.said("kill count is:"), "and no second, generic \"Your ... kill count is\" line " + a.messages());
        Native950BZamorakRewards.collect(a.player); a.clearInventory();
        out(a);
    }
}
