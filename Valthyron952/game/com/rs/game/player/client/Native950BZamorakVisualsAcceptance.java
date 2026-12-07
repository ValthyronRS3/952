package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * BOSSES10-VIS zamorak: the visuals of Zamorak, Lord of Chaos read back off the wire. A real session (encrypted client
 * inputs through the real router, the production world tick), and for every wired attack the decrypted frames of the
 * tick it starts must carry: the NPC_INFO sequence block (four smart2or4null slots + delay, encoded here, not by the mask
 * builder), the NPC_INFO / PLAYER_INFO spot-animation records (encoded here from the 950 record layouts) and the
 * MAP_PROJANIM projectiles (graphic, launch and arrival cycles). Landing ticks are checked against the player's life
 * points (hits land on the tick the projectile / barrage arrives).
 *
 * <p>O' rule: only master-present classes and literal cache ids are referenced, so on master this program compiles and
 * every visual check fails (negative control).
 */
public final class Native950BZamorakVisualsAcceptance {
    static int checks;
    static final List<String> failed = new ArrayList<String>();
    static void check(boolean value, String label) { if (!value) throw new AssertionError(label); System.out.println("ok " + (++checks) + " " + label); }
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    interface Body { void run() throws Exception; }
    static void scenario(String name, Body body) {
        System.out.println("== " + name);
        try { body.run(); } catch (Throwable t) { t.printStackTrace(System.out); failed.add(name + ": " + t); }
    }

    // ---- ids (literal: the O' rule) ----
    static final int[] RANGED = {34896, 34897, 34898}, MAGIC = {34899, 34900, 34901};
    static final int[] RANGED_HAND = {7711, 7712, 7713}, MAGIC_HAND = {7715, 7716, 7717};
    static final int[] RANGED_RELEASE = {39, 21, 18}, MAGIC_RELEASE = {25, 18, 11};
    static final int SPIKES = 7714, FIREBALL = 7718;

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            final long seed = Long.getLong("zamorak.seed", 20260927L);
            System.out.println("boss random seed " + seed);
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.seeded(seed));
            Native950World w = Native950World.getInstance();
            w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-zamorak-visuals-"));
            w.execute(() -> { run(w, store); return null; }).get(1500, TimeUnit.SECONDS);
            if (!failed.isEmpty()) { System.out.println("FAIL Native950BZamorakVisualsAcceptance: " + failed.size() + " scenario(s): " + failed); System.exit(1); }
            System.out.println("PASS Native950BZamorakVisualsAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        w.addAuthoredNpc(bank, null, 0);
        final Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(w, "zamvis-a", 1, new int[]{17, 31, 43, 59}, Native950BZamorak.OUTSIDE, content, store, bank);
        final Native950BossSeamAcceptance.Client b = new Native950BossSeamAcceptance.Client(w, "zamvis-b", 2, new int[]{19, 37, 47, 61}, new WorldTile(1760, 1339, 0), content, store, bank);
        try {
            Native950BZamorakAcceptance.gear(a.player); Native950BZamorakAcceptance.gear(b.player);
            final Native950BZamorak m = Native950BZamorakAcceptance.module();
            scenario("presentation rows verify against the cache", () -> {
                m.verifyCacheBindings();
                for (int id : new int[]{34895, 34896, 34897, 34898, 34899, 34900, 34901, 34906, 34907, 34909, 34912, 34913, 34914, 34915, 34823, 34824, 34828, 18292})
                    check(Native950BossPresentation.allows("zamorak", "SEQ", id), "sequence " + id + " is an allow-listed, pinned presentation row");
                for (int id : new int[]{7661, 7686, 7696, 7709, 7711, 7712, 7713, 7715, 7716, 7717, 7719, 7720, 7721, 7722, 7723, 7725, 7728, 7729, 7745, 7746, 7747})
                    check(Native950BossPresentation.allows("zamorak", "SPOT", id), "spot animation " + id + " is an allow-listed, pinned presentation row");
                for (int id : new int[]{SPIKES, FIREBALL, 7733, 7735, 7737, 7739, 7741, 7743})
                    check(Native950BossPresentation.allows("zamorak", "PROJ", id), "projectile " + id + " is an allow-listed, pinned presentation row");
                check(Native950BossProfiles.profile("zamorak", 29295).attackAnim == 18269, "channeller 29295 attack 18269 (struct 14938 p2914) in its profile");
                check(!Native950BossPresentation.allows("zamorak", "SEQ", 34902) && !Native950BossPresentation.allows("zamorak", "SPOT", 7730), "unproven candidates stay unlisted (34902, 7730)");
            });
            scenario("channellers: attack 18269 on their swings, block 18292 when hit", () -> channellers(m, a));
            scenario("auto-attacks: cast, hand effect, projectile arriving on the landing tick", () -> autos(m, a));
            scenario("specials: siphon, Flames, Tomb, Cage barrage ticks, Decimate and its release, Rune of Destruction", () -> specials(m, a, b));
            scenario("phase 7: fireballs, charge, rune projectiles, demon, stumble, recover, slam, blasts", () -> lastStand(m, a));
            scenario("defeat: seq 34913 + spot 7745 on the killing tick", () -> defeat(m, a));
            scenario("hygiene", () -> {
                if (Native950Instances.of(a.player) != null) { Native950BossInstances.leave(a.player); safe(a.player, 3); }
                check(Native950BossHooks.failures().isEmpty(), "no isolated boss hook failures " + Native950BossHooks.failures());
                a.healthy("end"); b.healthy("end");
            });
        } finally {
            w.releaseForTest(a.session); a.released = true;
            w.releaseForTest(b.session); b.released = true;
        }
    }

    // ================================================================= wire helpers
    static void safe(Player p, int n) { Native950BZamorakAcceptance.safe(p, n); }

    /** One production tick; returns the frames it produced for the client. */
    static List<Native950BossSeamAcceptance.Frame> step(Native950BossSeamAcceptance.Client a) {
        int from = a.frames.size();
        tick(1);
        return new ArrayList<Native950BossSeamAcceptance.Frame>(a.frames.subList(from, a.frames.size()));
    }

    static List<byte[]> bodies(List<Native950BossSeamAcceptance.Frame> frames, ServerPacket kind) {
        List<byte[]> out = new ArrayList<byte[]>();
        for (Native950BossSeamAcceptance.Frame f : frames) if (f.kind == kind) out.add(f.body);
        return out;
    }

    /** NPC_INFO mask bit 3: four smart2or4null sequence slots (new Animation(id) fills them all) and the delay byte 0. */
    static byte[] sequenceBlock(int sequence) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int slot = 0; slot < 4; slot++) {
            if (sequence < 0x7FFF) { out.write((sequence >>> 8) & 255); out.write(sequence & 255); }
            else { int e = sequence | 0x80000000; out.write((e >>> 24) & 255); out.write((e >>> 16) & 255); out.write((e >>> 8) & 255); out.write(e & 255); }
        }
        out.write(0);
        return out.toByteArray();
    }
    /** NPC_INFO spot-animation record (950 0x1401227B3): slot, ushort128 id, packed height/delay 0, 128-rotation, offsets 0,0. */
    static byte[] npcSpot(int slot, int id) {
        int offsets = 1023 | (1023 << 11);
        return new byte[]{(byte) slot, (byte) (id >>> 8), (byte) (id + 128), 0, 0, 0, 0, (byte) 128, (byte) (offsets >>> 8), (byte) (offsets >>> 16), (byte) offsets};
    }
    /** PLAYER_INFO spot-animation record (950 0x14012C9FE): 128-slot, LE-low+128 id, i32le 0, rotation 0, mediumLE offsets. */
    static byte[] playerSpot(int slot, int id) {
        int offsets = 0x3FF | (0x3FF << 11);
        return new byte[]{(byte) (128 - slot), (byte) (id + 128), (byte) (id >>> 8), 0, 0, 0, 0, 0, (byte) offsets, (byte) (offsets >>> 8), (byte) (offsets >>> 16)};
    }
    static boolean contains(byte[] hay, byte[] needle) {
        if (hay == null || needle.length > hay.length) return false;
        outer:
        for (int i = 0; i + needle.length <= hay.length; i++) { for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer; return true; }
        return false;
    }
    static boolean sequence(List<Native950BossSeamAcceptance.Frame> frames, int seq) {
        byte[] block = sequenceBlock(seq);
        for (byte[] b : bodies(frames, ServerPacket.NPC_INFO)) if (contains(b, block)) return true;
        return false;
    }
    static boolean npcSpot(List<Native950BossSeamAcceptance.Frame> frames, int id) {
        for (byte[] b : bodies(frames, ServerPacket.NPC_INFO)) for (int slot = 0; slot < 4; slot++) if (contains(b, npcSpot(slot, id))) return true;
        return false;
    }
    static boolean playerSpot(List<Native950BossSeamAcceptance.Frame> frames, int id) {
        for (byte[] b : bodies(frames, ServerPacket.PLAYER_INFO)) for (int slot = 0; slot < 4; slot++) if (contains(b, playerSpot(slot, id))) return true;
        return false;
    }
    /** {graphic, startCycle, endCycle} of every MAP_PROJANIM (20 bytes: graphic BE at 6, start/end BE at 10/12). */
    static List<int[]> projectiles(List<Native950BossSeamAcceptance.Frame> frames) {
        List<int[]> out = new ArrayList<int[]>();
        for (byte[] b : bodies(frames, ServerPacket.MAP_PROJANIM))
            out.add(new int[]{((b[6] & 255) << 8) | (b[7] & 255), ((b[10] & 255) << 8) | (b[11] & 255), ((b[12] & 255) << 8) | (b[13] & 255)});
        return out;
    }
    static int[] projectile(List<Native950BossSeamAcceptance.Frame> frames, int graphic) {
        for (int[] p : projectiles(frames)) if (p[0] == graphic) return p;
        return null;
    }
    static int which(List<Native950BossSeamAcceptance.Frame> frames, int[] seqs) {
        for (int i = 0; i < seqs.length; i++) if (sequence(frames, seqs[i])) return i;
        return -1;
    }
    static boolean body(List<Native950BossSeamAcceptance.Frame> frames, int seq, int... spots) {
        if (!sequence(frames, seq)) return false;
        for (int s : spots) if (!npcSpot(frames, s)) return false;
        return true;
    }
    static void heal(Player p) { p.setHitpoints(p.getMaxHitpoints()); }

    // ================================================================= scenarios
    static void channellers(Native950BZamorak m, Native950BossSeamAcceptance.Client a) {
        Native950World w = Native950World.getInstance();
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950BZamorakFight f = Native950BZamorakAcceptance.enter(m, a, 8, null);
        a.move(f.tile(new WorldTile(1541, 1712, 0)));
        boolean attack = false;
        for (int i = 0; i < 24 && !attack; i++) { heal(a.player); attack = sequence(step(a), 18269); }
        check(attack, "a chaos witch channeller swings with 18269 (struct 14938 p2914) on the wire");
        NPC target = null;
        for (NPC c : f.channellers) if (!c.isDead() && Native950BZamorakArena.chebyshev(f.source(a.player), f.source(c)) <= 12) { target = c; break; }
        check(target != null, "a live channeller");
        boolean block = false;
        for (int i = 0; i < 6 && !block; i++) {
            heal(a.player);
            if (target.getNextAnimation() == null) Native950BZamorakAcceptance.hit(w, a, target, 100);
            block = sequence(step(a), 18292);
        }
        check(block, "a hit channeller flinches with 18292 (struct 14938 p2917) on the wire");
        Native950BossInstances.leave(a.player); safe(a.player, 3);
    }

    static void autos(Native950BZamorak m, Native950BossSeamAcceptance.Client a) {
        Native950World w = Native950World.getInstance();
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950BZamorakFight f = Native950BZamorakAcceptance.enter(m, a, 8, null);
        Native950BZamorakAcceptance.killChannellers(w, f, a);
        check(f.boss != null && f.fight != null, "Zamorak engages");
        check(Native950BossHud.struct(f.battle) == 46256, "Zamorak engages with his retail boss health HUD");
        a.move(f.tile(new WorldTile(1536, 1734, 0)));
        safe(a.player, 1);
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.LETHAL);
        boolean[] seen = new boolean[2];
        int guard = 0;
        while ((!seen[0] || !seen[1]) && guard++ < 80) {
            heal(a.player);
            List<Native950BossSeamAcceptance.Frame> t = step(a);
            int magic = which(t, MAGIC), ranged = which(t, RANGED);
            if (magic < 0 && ranged < 0) continue;
            boolean isMagic = magic >= 0;
            int v = isMagic ? magic : ranged;
            int hand = isMagic ? MAGIC_HAND[v] : RANGED_HAND[v], proj = isMagic ? FIREBALL : SPIKES, release = isMagic ? MAGIC_RELEASE[v] : RANGED_RELEASE[v];
            String style = isMagic ? "magic" : "ranged";
            check(v == 1, style + " auto under the grey bar (cadence 4) plays the 90-cycle variant " + (isMagic ? MAGIC[v] : RANGED[v]));
            check(npcSpot(t, hand), style + " auto: hand effect " + hand + " on Zamorak on the cast tick");
            int[] p = projectile(t, proj);
            check(p != null, style + " auto: MAP_PROJANIM " + proj + " launched on the cast tick");
            check(p[1] == release && p[2] <= 59, style + " projectile leaves on the sequence's release frame " + release + " and arrives by cycle " + p[2] + " (<= 2 ticks)");
            int hp0 = a.player.getHitpoints();
            step(a);
            int hp1 = a.player.getHitpoints();
            step(a);
            int hp2 = a.player.getHitpoints();
            check(hp1 == hp0 && hp2 < hp1, style + " hit lands on the projectile's arrival tick (+2): " + hp0 + " -> " + hp1 + " -> " + hp2);
            seen[isMagic ? 0 : 1] = true;
        }
        check(seen[0] && seen[1], "both auto-attack styles observed");
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        // the live-check preview: ";;nxt boss zamorakfx <role>" plays a wired visual through the same facade (no damage)
        f.pauseUntil = Long.MAX_VALUE;
        safe(a.player, 4);
        String said = Native950BossDevCommand.run(a.player, new String[]{"zamorakfx", "flames"});
        check(said != null && said.contains("34910"), "preview command answers: " + said);
        int hp = a.player.getHitpoints();
        check(body(step(a), 34910, 7720, 7686) && a.player.getHitpoints() == hp, "preview 'flames' puts seq 34910 + spots 7720/7686 on the wire and deals no damage");
        said = Native950BossDevCommand.run(a.player, new String[]{"zamorakfx", "spot", "7730"});
        check(!npcSpot(step(a), 7730), "preview refuses an unlisted candidate spot (7730): " + said);
        Native950BossInstances.leave(a.player); safe(a.player, 3);
    }

    /** Fixture: the next Zamorak tick uses the special after {@code last} in {@code phase}. */
    static List<Native950BossSeamAcceptance.Frame> force(Native950BZamorakFight f, Native950BossSeamAcceptance.Client a, int phase, Native950BZamorakRules.Special last, Native950BZamorakRules.Special expect) {
        f.phase = phase; f.lastSpecial = last; f.pauseUntil = 0; f.autosToSpecial = 0; f.fight.setNextAttack(0);
        List<Native950BossSeamAcceptance.Frame> out = new ArrayList<Native950BossSeamAcceptance.Frame>();
        for (int i = 0; i < 3 && f.lastSpecial != expect; i++) { heal(a.player); out = step(a); }
        check(f.lastSpecial == expect, "fixture: Zamorak used " + expect);
        f.pauseUntil = Long.MAX_VALUE;
        return out;
    }

    static void specials(Native950BZamorak m, Native950BossSeamAcceptance.Client a, Native950BossSeamAcceptance.Client b) {
        Native950World w = Native950World.getInstance();
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950BZamorakFight f = Native950BZamorakAcceptance.enter(m, a, 13, "100");
        check(Native950BossInstances.join(b.player, "zamorak", a.player.getUsername()), "a second player joins to watch Zamorak from beside him");
        safe(a.player, 4);
        Native950BZamorakAcceptance.killChannellers(w, f, a);
        f.pauseUntil = Long.MAX_VALUE;
        b.move(f.tile(new WorldTile(1536, 1734, 0)));
        // pad siphon: a charges pad 1 (B) tick by tick; b (within the 15-tile NPC view of Zamorak) reads the wire
        WorldTile pad = Native950BZamorakArena.PADS[0];
        a.move(f.tile(new WorldTile(pad.getX(), pad.getY() - 1, 0)));
        a.walk(f.tile(pad).getX(), f.tile(pad).getY());
        boolean siphon = false;
        for (int i = 0; i < 14 && f.mech.padPhase[0] == 0; i++) { heal(a.player); heal(b.player); List<Native950BossSeamAcceptance.Frame> t = step(b); if (f.mech.padPhase[0] > 0) siphon = body(t, 34895, 7736); }
        check(f.mech.padPhase[0] > 0, "pad B charged");
        check(siphon, "pad charged: Zamorak siphons the rune (seq 34895 + the B symbol one-shot 7736) on that tick");
        Native950BossInstances.leave(b.player); safe(a.player, 3);
        f.mech.padPhase[0] = 0;   // fixture: lift the B hex (Twinshot's +1-tick second hit) so each landing tick below is isolated
        a.move(f.tile(new WorldTile(1536, 1734, 0)));
        safe(a.player, 1);
        // Flames of Zamorak (phase 1 first special)
        List<Native950BossSeamAcceptance.Frame> t = force(f, a, 1, Native950BZamorakRules.Special.DESTRUCTION, Native950BZamorakRules.Special.FLAMES);
        check(body(t, 34910, 7720, 7686), "Flames of Zamorak: seq 34910 (struct 524) + spots 7720/7686 on the cast tick");
        f.mech.flames.clear(); f.mech.flameStacks.clear();
        safe(a.player, 8);
        // Infernal Tomb: body effect + the player's rune symbol (PLAYER_INFO)
        t = force(f, a, 1, Native950BZamorakRules.Special.FLAMES, Native950BZamorakRules.Special.TOMB);
        check(body(t, 34904, 7709), "Infernal Tomb: seq 34904 (struct 3439) + spot 7709 on the cast tick");
        int symbol = f.mech.tombSymbol.get(a.player);
        int[] symbolSpots = {7735, 7737, 7739, 7741, 7733, 7743};
        check(playerSpot(t, symbolSpots[symbol]), "Infernal Tomb: the player's rune symbol " + symbolSpots[symbol] + " in PLAYER_INFO on the cast tick");
        // cancel the drag: the rest of the Tomb is the main acceptance's
        f.epoch++; f.mech.tombActive = false; f.mech.tombSymbol.clear();
        safe(a.player, 6);
        if (f.mech.decimating) { f.mech.cancelSpecials(); safe(a.player, 2); }
        // Adrenaline Cage (phase 2 after the Tomb): barrage on the sequence's barrage frames
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.LETHAL);
        heal(a.player);
        f.phase = 2; f.lastSpecial = Native950BZamorakRules.Special.TOMB; f.pauseUntil = 0; f.autosToSpecial = 0; f.fight.setNextAttack(0);
        t = step(a);
        check(f.lastSpecial == Native950BZamorakRules.Special.CAGE, "fixture: Zamorak used CAGE");
        f.pauseUntil = Long.MAX_VALUE;
        check(body(t, 34905, 7721), "Adrenaline Cage: seq 34905 (struct 3705) + spot 7721 on the cast tick (the red-bar auto keeps the Cage body)");
        int[] hp = new int[10];
        hp[0] = a.player.getHitpoints();
        for (int i = 1; i <= 9; i++) { step(a); hp[i] = a.player.getHitpoints(); }
        StringBuilder trace = new StringBuilder(); for (int v : hp) trace.append(v).append(' ');
        check(hp[5] < hp[4] && hp[6] < hp[5] && hp[8] < hp[7], "Adrenaline Cage barrage lands on ticks 5, 6 and 8 (34905's barrage frames 141/194/235): " + trace);
        check(hp[3] == hp[2] && hp[4] == hp[3] && hp[7] == hp[6] && hp[9] == hp[8], "no barrage hit between the barrage frames: " + trace);
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        heal(a.player);
        safe(a.player, 2);
        // Decimate (phase 3 after the Cage) and its release on a stun past half charge
        t = force(f, a, 3, Native950BZamorakRules.Special.CAGE, Native950BZamorakRules.Special.DECIMATE);
        check(body(t, 34911, 7729, 7728), "Decimate: seq 34911 (struct 3523) + spots 7729/7728 on the cast tick");
        while (f.mech.decimating && f.now() - f.mech.decimateStart < f.c("decimateFullTicks") / 2) safe(a.player, 1);
        check(Native950BossCombat.applyStatus(a.player, f.boss, Native950BossFight.StatusKind.STUN, 3), "Zamorak is stunned while charging");
        boolean released = false;
        for (int i = 0; i < 4 && !released; i++) { heal(a.player); List<Native950BossSeamAcceptance.Frame> r = step(a); if (!f.mech.decimating) released = body(r, 34912, 7696); }
        check(released, "Decimate released (FEEL THE RAGE OF A GOD): seq 34912 + spot 7696 on the launch tick");
        safe(a.player, 4);
        // Rune of Destruction (phase 4 after Decimate)
        t = force(f, a, 4, Native950BZamorakRules.Special.DECIMATE, Native950BZamorakRules.Special.DESTRUCTION);
        check(body(t, 34903, 7719), "Rune of Destruction: seq 34903 (struct 26) + spot 7719 on the cast tick");
        f.mech.rodActive = false;
        Native950BossInstances.leave(a.player); safe(a.player, 3);
    }

    static void lastStand(Native950BZamorak m, Native950BossSeamAcceptance.Client a) {
        Native950World w = Native950World.getInstance();
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950BZamorakFight f = Native950BZamorakAcceptance.enter(m, a, 13, "100");
        Native950BZamorakAcceptance.killChannellers(w, f, a);
        f.pauseUntil = Long.MAX_VALUE;
        a.move(f.tile(new WorldTile(1536, 1734, 0)));
        safe(a.player, 1);
        // fixture: straight to phase 6's green bar; the killing hit starts the last stand
        f.phase = 6; f.enterGreen();
        for (int i = 0; i < 30 && f.stage == Native950BZamorakFight.Stage.FIGHT; i++) { Native950BZamorakAcceptance.hit(w, a, f.boss, 32000); safe(a.player, 1); }
        safe(a.player, 2);
        check(f.stage == Native950BZamorakFight.Stage.LAST_STAND && f.inLastStand(a.player), "100%: the last stand in Infernus");
        NPC demon = null;
        for (NPC n : f.mech.demons) if (!n.isDead()) demon = n;
        check(demon != null, "a fixated Chaos Demon");
        Native950BZamorakAdds.Demon enc = (Native950BZamorakAdds.Demon) f.battle.fight(demon).encounter();
        boolean fireball = false, demonSwing = false, charge = false;
        List<int[]> runeProjectiles = new ArrayList<int[]>();
        int guard = 0;
        while (f.mech.last != Native950BZamorakMechanics.Last.CHARGING || runeProjectiles.size() < f.mech.required.size() || !demonSwing) {
            if (guard++ > 40) break;
            heal(a.player);
            int hits = enc.hits;
            Native950BZamorakMechanics.Last before = f.mech.last;
            List<Native950BossSeamAcceptance.Frame> t = step(a);
            if (sequence(t, 34899) && npcSpot(t, 7715)) { int[] p = projectile(t, FIREBALL); if (p != null && p[1] == 25 && p[2] <= 59) fireball = true; }
            if (enc.hits > hits) { check(sequence(t, 34824), "the Chaos Demon swings with 34824 on the tick its claw lands"); demonSwing = true; }
            if (before != Native950BZamorakMechanics.Last.CHARGING && f.mech.last == Native950BZamorakMechanics.Last.CHARGING) charge = body(t, 34911, 7729, 7728);
            for (int[] p : projectiles(t)) for (int s : new int[]{7733, 7735, 7737, 7739, 7741, 7743}) if (p[0] == s) runeProjectiles.add(p);
        }
        check(fireball, "phase-7 magic attack: seq 34899 + hand 7715 + fireball 7718 (release 25, arriving within 2 ticks)");
        check(charge, "the world-ending charge: seq 34911 + spots 7729/7728 on the tick charging starts");
        check(runeProjectiles.size() >= f.mech.required.size(), "every rune to disrupt flies its symbol to Zamorak (" + runeProjectiles.size() + " MAP_PROJANIM)");
        check(demonSwing, "the fixated demon attacked");
        // demon block and death
        boolean block = false;
        for (int i = 0; i < 6 && !block; i++) {
            heal(a.player);
            int hits = enc.hits;
            if (demon.getNextAnimation() == null && enc.nextSwing > f.now() + 1) Native950BZamorakAcceptance.hit(w, a, demon, 100);
            List<Native950BossSeamAcceptance.Frame> t = step(a);
            if (enc.hits == hits) block = sequence(t, 34823);
        }
        check(block, "a hit Chaos Demon flinches with 34823");
        boolean died = false;
        for (int i = 0; i < 6 && !died; i++) {
            heal(a.player);
            if (!demon.isDead()) w.nativeCombat().abilityHit(a.player, demon, demon.getHitpoints() + 10, false, Hit.HitLook.MAGIC_DAMAGE, 2);
            List<Native950BossSeamAcceptance.Frame> t = step(a);
            if (demon.isDead() || demon.hasFinished()) { died = body(t, 34828, 7661); break; }
        }
        check(died, "the Chaos Demon dies with 34828 + 7661 (Chronozon p2098/p3325, same render 4630)");
        // disrupt the runes in order; the tick the connection is severed Zamorak stumbles
        List<Native950BossSeamAcceptance.Frame> severTick = null;
        for (int k = 0; k < f.mech.required.size(); k++) {
            int rune = f.mech.required.get(k), before = f.mech.disruptions[rune], tries = 0;
            while (f.mech.disruptions[rune] == before && tries++ < 6) {
                heal(a.player);
                Native950BZamorakAcceptance.hit(w, a, f.mech.runes[rune], 30000);
                List<Native950BossSeamAcceptance.Frame> t = step(a);
                if (f.mech.last == Native950BZamorakMechanics.Last.STUMBLE && severTick == null) severTick = t;
            }
        }
        check(f.mech.last == Native950BZamorakMechanics.Last.STUMBLE, "the runes disrupted in order sever the connection");
        check(severTick != null && body(severTick, 34914, 7746), "stumble: seq 34914 + spot 7746 on the sever tick");
        long start = f.mech.stumbleStart;
        int recover = f.c("phase7RecoverTicks"), small = f.c("phase7SmallBlasts");
        boolean recovered = false, slam = false, big = false, end = false;
        int smalls = 0;
        while (f.now() - start < recover + 2 + 2L * small + 3) {
            heal(a.player);
            List<Native950BossSeamAcceptance.Frame> t = step(a);
            long at = f.now() - start;
            if (at == recover - 2 && body(t, 34915, 7747)) recovered = true;
            if (at == recover && body(t, 34910, 7720, 7686)) slam = true;
            if (at == recover + 2 && body(t, 34906, 7722)) big = true;
            if (at > recover + 2 && at <= recover + 2 + 2L * small && body(t, 34907, 7723)) smalls++;
            if (at == recover + 2 + 2L * small + 2 && body(t, 34909, 7725)) end = true;
        }
        check(recovered, "recover: seq 34915 + spot 7747 two ticks before the slam");
        check(slam, "last-stand slam: seq 34910 (struct 3708) + spots 7720/7686");
        check(big, "blast of energy (100%): seq 34906 + spot 7722");
        check(smalls == small, "four blasts of energy: seq 34907 + spot 7723 each (" + smalls + ")");
        check(end, "blasts end: seq 34909 + spot 7725");
        Native950BossInstances.leave(a.player); safe(a.player, 3);
    }

    static void defeat(Native950BZamorak m, Native950BossSeamAcceptance.Client a) {
        Native950World w = Native950World.getInstance();
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950BZamorakFight f = Native950BZamorakAcceptance.enter(m, a, 8, null);
        Native950BZamorakAcceptance.killChannellers(w, f, a);
        f.pauseUntil = Long.MAX_VALUE;
        a.move(f.tile(new WorldTile(1536, 1734, 0)));
        safe(a.player, 1);
        f.phase = 6; f.enterGreen();
        boolean seen = false;
        for (int i = 0; i < 40 && !f.complete(); i++) {
            heal(a.player);
            Native950BZamorakAcceptance.hit(w, a, f.boss, 32000);
            List<Native950BossSeamAcceptance.Frame> t = step(a);
            if (f.complete()) seen = body(t, 34913, 7745);
        }
        check(f.complete(), "phase 6 to zero banishes Zamorak");
        check(seen, "defeat: seq 34913 + spot 7745 on the killing tick");
        safe(a.player, 12);
        Native950BZamorakRewards.collect(a.player);
        a.clearInventory();
        Native950BossInstances.leave(a.player); safe(a.player, 3);
    }
}
