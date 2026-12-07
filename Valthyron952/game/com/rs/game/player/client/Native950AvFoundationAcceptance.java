package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAV av-telos: the shared boss AUDIO / HUD / BAR foundation on two real sessions (encrypted transport, real ticks), with
 * every frame each client receives decrypted and decoded here from the 950 parser layouts (not from the encoders):
 * <ul>
 *   <li>AUDIO: {@code Native950BossPresentation.sound/voice} (player and battle forms) write VORBIS_SOUND 54 / VORBIS_SPEECH_SOUND
 *       44 (id, loops 1, delay 0, volume 255, rate 256) only to members of the battle and only for SOUND rows; an unlisted id and a
 *       non-member are counted refusals with no frame;</li>
 *   <li>HUD: {@code Native950BossHud.track} opens the retail bar 1181 in 1477:571 (Boss Health &amp; Activity Progress Bar) after
 *       varp 10946 = the boss struct and varbits 53294/53292 = max/current life points; damage, phase (varp 10949), mode (10950),
 *       counters (10947/10948) and the second bar (53295/53296) are sent as diffs; leaving the arena and closing the battle close
 *       it (IF_CLOSESUB 1477:571, varp 10946 = -1); the non-member never sees it;</li>
 *   <li>BAR: {@code Native950BossPresentation.bar} puts an allow-listed headbar type on the NPC_INFO hitbar list; an unlisted type
 *       is refused.</li>
 * </ul>
 * Fixture rows live in {@code R/bosses/test-boss-av/presentation.tsv}. The same program against master fails at its first AUDIO
 * check (the master presentation refuses every SOUND with "unsupported").
 */
public final class Native950AvFoundationAcceptance {
    static int checks;
    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); System.out.println("ok " + checks + " " + why); }
    static final String KEY = "test-boss-av";
    static final int SOUND = 2986, STRUCT = 39639, BAR = 44, GOBLIN = 12353, MOSS_GIANT = 1587;

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true"); System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950World w = Native950World.getInstance(); w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-av-foundation-"));
            w.execute(() -> { run(w, store); return null; }).get(600, TimeUnit.SECONDS);
            System.out.println("PASS Native950AvFoundationAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }

    static Native950BossSeamAcceptance.Client a, b;

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0)); w.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(w, "avfounda", 1, new int[]{11, 13, 17, 19}, new WorldTile(3222, 3218, 0), content, store, bank);
        b = new Native950BossSeamAcceptance.Client(w, "avfoundb", 2, new int[]{23, 29, 31, 37}, new WorldTile(3223, 3219, 0), content, store, bank);
        Native950BossModule module = new Native950BossModule() { public String key() { return KEY; } };
        Native950BossAreas.Area arena = Native950BossAreas.rect(3214, 3210, 3230, 3226, 0);
        Native950BossBattle battle = Native950BossBattle.open(module, null, null, arena, Native950BossRandom.seeded(1));
        try {
            Native950BossPresentation.verify(KEY);
            Native950BossHud.verifyCacheBindings();
            check(true, "fixture rows and the 108 boss HUD pins verify against the 950 cache");
            battle.roster().admit(a.player);
            tick(1);
            audio(battle);
            bar(battle);
            buffAndOverlay(battle);
            hud(battle);
            check(Native950BossHooks.failures().isEmpty(), "no isolated hook failures " + Native950BossHooks.failures());
            a.healthy("AV foundation"); b.healthy("AV foundation");
        } finally {
            battle.close();
            w.releaseForTest(a.session); a.released = true;
            w.releaseForTest(b.session); b.released = true;
        }
    }

    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static int mark(Native950BossSeamAcceptance.Client c) { c.drain(); return c.frames.size(); }
    static List<byte[]> bodies(Native950BossSeamAcceptance.Client c, int from, ServerPacket kind) {
        c.drain(); List<byte[]> out = new ArrayList<>();
        for (int i = from; i < c.frames.size(); i++) if (c.frames.get(i).kind == kind) out.add(c.frames.get(i).body);
        return out;
    }

    // =====================================================================================================================
    static void audio(Native950BossBattle battle) {
        int ra = mark(a), rb = mark(b);
        check(Native950BossPresentation.sound(a.player, SOUND), "sound() to a member of the battle is written");
        List<byte[]> s = bodies(a, ra, ServerPacket.VORBIS_SOUND);
        check(s.size() == 1 && Arrays.equals(sound(s.get(0)), new int[]{SOUND, 1, 0, 255, 256}), "VORBIS_SOUND 54 carries id 2986, loops 1, delay 0, volume 255, rate 256 " + describe(s));
        ra = mark(a);
        check(Native950BossPresentation.voice(a.player, SOUND), "voice() to a member is written");
        List<byte[]> v = bodies(a, ra, ServerPacket.VORBIS_SPEECH_SOUND);
        check(v.size() == 1 && Arrays.equals(voice(v.get(0)), new int[]{SOUND, 1, 0, 255}), "VORBIS_SPEECH_SOUND 44 carries id 2986, loops 1, delay 0, volume 255");
        check(!Native950BossPresentation.sound(b.player, SOUND) && !Native950BossPresentation.voice(b.player, SOUND), "a player outside every battle is refused (no battle scopes the id)");
        check(bodies(b, rb, ServerPacket.VORBIS_SOUND).isEmpty() && bodies(b, rb, ServerPacket.VORBIS_SPEECH_SOUND).isEmpty(), "the outsider receives no sound frame");
        ra = mark(a);
        check(!Native950BossPresentation.sound(a.player, 2987) && count(battle, "presentation:unlisted:SOUND:2987") == 1, "an id with no SOUND row is refused by reason");
        check(bodies(a, ra, ServerPacket.VORBIS_SOUND).isEmpty(), "no frame for the unlisted id");
        ra = mark(a); rb = mark(b);
        check(Native950BossPresentation.sound(battle, SOUND) == 1 && Native950BossPresentation.voice(battle, SOUND) == 1, "battle-wide sound and voice reach exactly the one member");
        check(bodies(a, ra, ServerPacket.VORBIS_SOUND).size() == 1 && bodies(a, ra, ServerPacket.VORBIS_SPEECH_SOUND).size() == 1
                && bodies(b, rb, ServerPacket.VORBIS_SOUND).isEmpty() && bodies(b, rb, ServerPacket.VORBIS_SPEECH_SOUND).isEmpty(), "the member hears both, the outsider neither");
        Native950BossBattle other = Native950BossBattle.open(new Native950BossModule() { public String key() { return "test-boss-world"; } }, null, null, Native950BossAreas.rect(3214, 3210, 3230, 3226, 0), Native950BossRandom.seeded(2));
        try {
            other.roster().admit(b.player);
            check(Native950BossPresentation.sound(other, SOUND) == 0 && count(other, "presentation:unlisted:SOUND:" + SOUND) == 1, "another boss's battle cannot play this boss's allow-listed sound");
        } finally { other.close(); }
    }

    // =====================================================================================================================
    static void bar(Native950BossBattle battle) {
        NPC n = battle.place(GOBLIN, new WorldTile(3220, 3216, 0));
        tick(2);
        int ra = mark(a);
        Native950BossPresentation.bar(n, BAR, 100);
        tick(1);
        check(any(a, ra, ServerPacket.NPC_INFO, new byte[]{1, BAR, 0, 0, (byte) (100 + 128), 0}), "NPC_INFO carries headbar 44 at fill 100 (id, cycle 0, delay 0, percent+128, no size) in the hit block");
        ra = mark(a);
        Native950BossPresentation.bar(n, 45, 64);
        tick(1);
        check(count(battle, "presentation:unlisted:BAR:45") == 1 && !any(a, ra, ServerPacket.NPC_INFO, new byte[]{1, 45, 0, 0, (byte) (64 + 128), 0}), "an unlisted headbar type is refused and not written");
        battle.remove(n);
        tick(1);
    }

    // =====================================================================================================================
    static final int STREAM = 33652, OVERLAY = 1748;
    static void buffAndOverlay(Native950BossBattle battle) {
        Native950BuffBar.attach(a.player); Native950BuffBar.bootstrap(a.player); tick(1);
        check(Native950BuffBar.driven(STREAM) && Native950BuffBar.side(STREAM) == Native950BuffBar.SIDE_DEBUFF && Native950BuffBar.route(STREAM) == Native950BuffBar.ROUTE_NONE,
                "BUFF row 33652 is driven: debuff side (8109 = 1), no countdown (no 8112)");
        int ra = mark(a);
        check(Native950BossPresentation.buff(a.player, STREAM, 0), "buff() on a member");
        check(script(a, ra, 10624, STREAM, 1), "RUNCLIENTSCRIPT 10624(33652, 1) adds the entry");
        check(!Native950BossPresentation.buff(b.player, STREAM, 0) && !Native950BossPresentation.buff(a.player, 33653, 0) && count(battle, "presentation:unlisted:BUFF:33653") == 1,
                "an outsider and an unlisted struct are refused");
        ra = mark(a);
        Native950BossPresentation.clearBuff(a.player, STREAM);
        check(script(a, ra, 10624, STREAM, 0), "clearBuff sends 10624(33652, 0)");
        Native950BossPresentation.buff(a.player, STREAM, 0);
        ra = mark(a);
        Native950BossPresentation.overlay(a.player, OVERLAY, true);
        List<byte[]> opens = bodies(a, ra, ServerPacket.IF_OPENSUB);
        check(opens.size() == 1 && openParent(opens.get(0)) == ((1477 << 16) | 639) && openChild(opens.get(0)) == OVERLAY, "an IFACE row opens in the HUD Overlays slot 1477:639");
        check(Native950BossHud.shownOverlay(a.player) == OVERLAY && a.player.getInterfaceManager().getInterfaceParentId(OVERLAY) == ((1477 << 16) | 639), "the overlay is registered with the interface manager");
        ra = mark(a);
        Native950BossPresentation.overlay(a.player, 1749, true);
        check(bodies(a, ra, ServerPacket.IF_OPENSUB).isEmpty() && count(battle, "presentation:unlisted:IFACE:1749") == 1, "an unlisted interface is refused");
        // leaving the battle (released from the roster) removes the overlay and the buff
        ra = mark(a);
        battle.roster().release(a.player);
        tick(1);
        check(bodies(a, ra, ServerPacket.IF_CLOSESUB).size() == 1 && closeHash(bodies(a, ra, ServerPacket.IF_CLOSESUB).get(0)) == ((1477 << 16) | 639) && script(a, ra, 10624, STREAM, 0),
                "leaving the battle closes the overlay (IF_CLOSESUB 1477:639) and removes the boss buff");
        battle.roster().admit(a.player);
        tick(1);
    }
    static boolean script(Native950BossSeamAcceptance.Client c, int from, int script, int... args) {
        for (byte[] x : bodies(c, from, ServerPacket.RUNCLIENTSCRIPT)) {
            int n = 0; while (x[n] != 0) n++;
            if (n != args.length || be32(x, x.length - 4) != script) continue;
            boolean same = true;
            for (int i = 0; i < n; i++) if (be32(x, n + 1 + 4 * (n - 1 - i)) != args[i]) same = false;
            if (same) return true;
        }
        return false;
    }

    // =====================================================================================================================
    static void hud(Native950BossBattle battle) {
        NPC n = battle.place(MOSS_GIANT, new WorldTile(3220, 3216, 0));
        tick(2);
        int max = n.getMaxHitpoints() * 10;
        int ra = mark(a), rb = mark(b);
        Native950BossHud.track(battle, n, STRUCT);
        tick(1);
        List<byte[]> opens = bodies(a, ra, ServerPacket.IF_OPENSUB);
        check(opens.size() == 1 && openParent(opens.get(0)) == ((1477 << 16) | 571) && openChild(opens.get(0)) == 1181 && opens.get(0)[18] == (byte) 127,
                "IF_OPENSUB mounts 1181 in 1477:571 (Boss Health & Activity Progress Bar), walkable");
        int opened = indexOf(a, ra, ServerPacket.IF_OPENSUB);
        check(varpAt(a, ra, 10946) == STRUCT && lastVarbit(a, ra, 53294) == max && lastVarbit(a, ra, 53292) == max,
                "varp 10946 = struct 39639, varbit 53294 = 53292 = " + max + " life points");
        check(indexOf(a, ra, ServerPacket.VARP_LARGE) < opened && indexOf(a, ra, ServerPacket.VARBIT_LARGE) < opened, "the struct and the numbers precede the open (17548/17544 read them in onLoad)");
        check(hidden(a, ra, 688) == 0 && hidden(a, ra, 571) == 0, "the slot wrapper 1477:688 and attach 1477:571 are shown");
        check(bodies(b, rb, ServerPacket.IF_OPENSUB).isEmpty() && varpAt(b, rb, 10946) == null, "the player outside the battle gets no HUD");
        check(Native950BossHud.shownStruct(a.player) == STRUCT, "the HUD state records the struct");
        ra = mark(a);
        tick(2);
        check(hudVars(a, ra) == 0 && bodies(a, ra, ServerPacket.IF_OPENSUB).isEmpty(), "an unchanged HUD sends nothing on later ticks");
        n.setHitpoints(n.getMaxHitpoints() / 2);
        ra = mark(a);
        tick(1);
        check(lastVarbit(a, ra, 53292) == n.getMaxHitpoints() / 2 * 10 && hudVars(a, ra) == 1, "damage sends only varbit 53292 = " + (n.getMaxHitpoints() / 2 * 10));
        ra = mark(a);
        Native950BossHud.phase(battle, 1); Native950BossHud.mode(battle, 2); Native950BossHud.counters(battle, 7, 3); Native950BossHud.bar(battle, 2, 40, 100);
        tick(1);
        check(varpAt(a, ra, 10949) == 1 && varpAt(a, ra, 10950) == 2, "phase index 1 (\"Phase: 2\") on varp 10949, mode 2 on varp 10950");
        check(varpAt(a, ra, 10947) == 7 && varpAt(a, ra, 10948) == 3, "counters on varps 10947/10948");
        check(lastVarbit(a, ra, 53296) == 100 && lastVarbit(a, ra, 53295) == 40, "second bar 40/100 on varbits 53295/53296");
        Native950BossHud.phaseText(battle, "Phase 3");
        ra = mark(a); tick(1);
        check(varpAt(a, ra, 10949) == 2, "phaseText(\"Phase 3\") is phase index 2");
        // Sequential bosses share a dungeon battle, but must not share their previous health supplier or UI globals.
        Native950BossHud.track(battle, n, 21174);
        Native950BossHud.lifeSource(battle, () -> 123, () -> 456);
        tick(1);
        check(Native950BossHud.shownOverlay(a.player) == 1770, "a custom boss HUD overlay opens");
        NPC next = battle.place(GOBLIN, new WorldTile(3221, 3216, 0));
        Native950BossHud.track(battle, next, STRUCT);
        ra = mark(a); tick(1);
        check(Native950BossHud.shownOverlay(a.player) == -1, "switching to a standard boss closes the previous custom overlay");
        check(lastVarbit(a, ra, 53292) == next.getHitpoints() * 10 && lastVarbit(a, ra, 53294) == next.getMaxHitpoints() * 10,
                "a new tracked NPC does not inherit the previous shared health supplier");
        check(varpAt(a, ra, 10949) == 0 && varpAt(a, ra, 10950) == 0 && varpAt(a, ra, 10947) == 0 && varpAt(a, ra, 10948) == 0,
                "a new boss clears previous phase, mode and counters");
        check(lastVarbit(a, ra, 53295) == 0 && lastVarbit(a, ra, 53296) == 0,
                "a new boss clears the previous secondary health bar");
        Native950BossHud.track(battle, n, STRUCT);
        Native950BossHud.phase(battle, 2);
        tick(1);
        // leaving the arena closes it
        ra = mark(a);
        a.move(new WorldTile(3232, 3218, 0));
        tick(1);
        List<byte[]> closes = bodies(a, ra, ServerPacket.IF_CLOSESUB);
        check(closes.size() == 1 && closeHash(closes.get(0)) == ((1477 << 16) | 571) && varpAt(a, ra, 10946) == -1, "leaving the arena: IF_CLOSESUB 1477:571 and varp 10946 = -1");
        check(Native950BossHud.shownStruct(a.player) == -1, "the HUD state is cleared");
        ra = mark(a);
        a.move(new WorldTile(3222, 3218, 0));
        tick(1);
        check(bodies(a, ra, ServerPacket.IF_OPENSUB).size() == 1 && varpAt(a, ra, 10946) == STRUCT && lastVarbit(a, ra, 53292) == n.getMaxHitpoints() / 2 * 10 && varpAt(a, ra, 10949) == 2,
                "walking back in reopens it with every value resent");
        // a second viewer who joins the battle gets it
        rb = mark(b);
        battle.roster().admit(b.player);
        tick(1);
        check(bodies(b, rb, ServerPacket.IF_OPENSUB).size() == 1 && varpAt(b, rb, 10946) == STRUCT, "a second member admitted to the roster gets the HUD");
        battle.roster().release(b.player);
        rb = mark(b); tick(1);
        check(bodies(b, rb, ServerPacket.IF_CLOSESUB).size() == 1, "released from the roster: closed");
        // untrack and close
        ra = mark(a);
        Native950BossHud.untrack(battle, n);
        tick(1);
        check(bodies(a, ra, ServerPacket.IF_CLOSESUB).size() == 1 && varpAt(a, ra, 10946) == -1, "untrack closes the bar");
        Native950BossHud.track(battle, n, STRUCT);
        tick(1);
        ra = mark(a);
        battle.close();
        tick(1);
        check(bodies(a, ra, ServerPacket.IF_CLOSESUB).size() == 1 && varpAt(a, ra, 10946) == -1, "closing the battle closes the bar");
        int before = count(battle, "presentation:unlisted:HUD:40000");
        Native950BossBattle other = Native950BossBattle.open(new Native950BossModule() { public String key() { return KEY; } }, null, null, Native950BossAreas.rect(3214, 3210, 3230, 3226, 0), Native950BossRandom.seeded(3));
        try {
            NPC m = other.place(GOBLIN, new WorldTile(3221, 3216, 0));
            tick(1);
            Native950BossHud.track(other, m, 40000);
            check(count(other, "presentation:unlisted:HUD:40000") == 1 && Native950BossHud.struct(other) == -1, "a struct with no HUD row is refused");
            Native950BossHud.track(battle, m, STRUCT);
            check(count(battle, "presentation:unlisted:HUD:40000") == before, "an NPC of another battle is not tracked");
        } finally { other.close(); }
    }

    // ------------------------------------------------------------------ decoders (950 parser layouts)
    static int[] sound(byte[] x) { return new int[]{be32(x, 0), x[4] & 255, ((x[5] & 255) << 8) | (x[6] & 255), x[7] & 255, ((x[8] & 255) << 8) | (x[9] & 255)}; }
    static int[] voice(byte[] x) { return new int[]{be32(x, 0), x[4] & 255, ((x[5] & 255) << 8) | (x[6] & 255), x[7] & 255}; }
    static int be32(byte[] x, int o) { return ((x[o] & 255) << 24) | ((x[o + 1] & 255) << 16) | ((x[o + 2] & 255) << 8) | (x[o + 3] & 255); }
    /** IF_OPENSUB (23): b0..3 parent hash plain BE, b16 id+128, b17 id>>>8, b18 128-walkable. */
    static int openParent(byte[] x) { return be32(x, 0); }
    static int openChild(byte[] x) { return ((x[16] - 128) & 255) | ((x[17] & 255) << 8); }
    /** IF_CLOSESUB (4): intv2 b0=h>>>16, b1=h>>>24, b2=h, b3=h>>>8. */
    static int closeHash(byte[] x) { return ((x[1] & 255) << 24) | ((x[0] & 255) << 16) | ((x[3] & 255) << 8) | (x[2] & 255); }
    /** VARP_LARGE (6): id ushortle128 (b0 = id+128, b1 = id>>>8), value intv1 (b2 = v>>>8, b3 = v, b4 = v>>>24, b5 = v>>>16). */
    static int[] varp(byte[] x) { return new int[]{((x[0] - 128) & 255) | ((x[1] & 255) << 8), ((x[4] & 255) << 24) | ((x[5] & 255) << 16) | ((x[2] & 255) << 8) | (x[3] & 255)}; }
    /** VARBIT_LARGE (6): value BE32, then id little-endian. */
    static int[] varbit(byte[] x) { return new int[]{(x[4] & 255) | ((x[5] & 255) << 8), be32(x, 0)}; }
    /** IF_SETHIDE (5): hash intv1 (b0 = h>>>8, b1 = h, b2 = h>>>24, b3 = h>>>16), flag. Returns the last flag for 1477:component or -1. */
    static int hidden(Native950BossSeamAcceptance.Client c, int from, int component) {
        int flag = -1; for (byte[] x : bodies(c, from, ServerPacket.IF_SETHIDE)) {
            int h = ((x[2] & 255) << 24) | ((x[3] & 255) << 16) | ((x[0] & 255) << 8) | (x[1] & 255);
            if (h == ((1477 << 16) | component)) flag = x[4]; }
        return flag;
    }
    static Integer varpAt(Native950BossSeamAcceptance.Client c, int from, int id) {
        Integer v = null; for (byte[] x : bodies(c, from, ServerPacket.VARP_LARGE)) { int[] d = varp(x); if (d[0] == id) v = d[1]; } return v;
    }
    static int lastVarbit(Native950BossSeamAcceptance.Client c, int from, int id) {
        int v = Integer.MIN_VALUE; for (byte[] x : bodies(c, from, ServerPacket.VARBIT_LARGE)) { int[] d = varbit(x); if (d[0] == id) v = d[1]; } return v;
    }
    /** HUD var frames (varps 10937..10950, varbits 53292..53298) since {@code from}. */
    static int hudVars(Native950BossSeamAcceptance.Client c, int from) {
        int n = 0;
        for (byte[] x : bodies(c, from, ServerPacket.VARP_LARGE)) { int id = varp(x)[0]; if (id >= 10937 && id <= 10950) n++; }
        for (byte[] x : bodies(c, from, ServerPacket.VARBIT_LARGE)) { int id = varbit(x)[0]; if (id >= 53292 && id <= 53298) n++; }
        return n;
    }
    static int indexOf(Native950BossSeamAcceptance.Client c, int from, ServerPacket kind) {
        c.drain(); for (int i = from; i < c.frames.size(); i++) if (c.frames.get(i).kind == kind) return i; return Integer.MAX_VALUE;
    }
    static boolean any(Native950BossSeamAcceptance.Client c, int from, ServerPacket kind, byte[] needle) {
        for (byte[] body : bodies(c, from, kind)) if (contains(body, needle)) return true; return false;
    }
    static boolean contains(byte[] hay, byte[] needle) {
        outer: for (int i = 0; i + needle.length <= hay.length; i++) { for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer; return true; }
        return false;
    }
    static int count(Native950BossBattle battle, String reason) { Integer n = Native950BossPresentation.refusalReasons(battle).get(reason); return n == null ? 0 : n; }
    static String describe(List<byte[]> bodies) { StringBuilder s = new StringBuilder("["); for (byte[] x : bodies) s.append(Arrays.toString(x)); return s.append(']').toString(); }
}
