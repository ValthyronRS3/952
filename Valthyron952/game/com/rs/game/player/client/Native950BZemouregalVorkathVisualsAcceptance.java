package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.RenderAnimDefinitions;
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
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

/**
 * Zemouregal & Vorkath VISUALS acceptance (bosses10 visuals pass, module 151). Real encrypted input through real sessions and
 * real ticks, boss RNG pinned; every expectation is decoded from the viewer's decrypted frames with independently encoded
 * byte patterns: the NPC_INFO animation block (four smart2or4null slots + delay), the NPC_INFO spotanim record, the
 * PLAYER_INFO spotanim record, MAP_PROJANIM (graphic, end time) and MAP_ANIM (graphic, zone offset). Each attack's sequence
 * must be on the wire on the tick the attack starts (the module's describe() event log names the tick), each impact on the
 * tick its hit lands, each projectile must land by that tick. O' rule: framework classes, ids and data only - on master every
 * scenario fails by name (no roles, no animations).
 */
public final class Native950BZemouregalVorkathVisualsAcceptance {
    static final String KEY = "zemouregal-vorkath";
    static final int VORKATH = 30690, ZEMOUREGAL = 30692, SOFIA = 30648;
    static int checks;
    static final List<String> failed = new ArrayList<String>();
    static Native950BossSeamAcceptance.Client a;

    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); System.out.println("ok " + checks + " " + why); }
    interface Body { void run() throws Exception; }
    static void scenario(String name, Body body) {
        due.clear();
        try { body.run(); System.out.println("PASS scenario: " + name); }
        catch (Throwable t) {
            failed.add(name); System.out.println("FAIL scenario: " + name + " -> " + t); t.printStackTrace(System.out);
            if (a != null) System.out.println("  diag: " + describe(a.player));
        }
    }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true"); System.setProperty(Native950World.SPAWNS_PROPERTY, "true"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.3));
            Native950World world = Native950World.getInstance(); world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-zemouregal-vorkath-visuals-"));
            world.execute(() -> { run(world, store); return null; }).get(1800, TimeUnit.SECONDS);
            if (!failed.isEmpty()) { System.out.println("FAIL Native950BZemouregalVorkathVisualsAcceptance: failed scenarios " + failed); System.exit(1); }
            System.out.println("PASS Native950BZemouregalVorkathVisualsAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    // ------------------------------------------------------------------ roles from the data (presentation.tsv notes)
    static Map<String, Integer> roles() {
        Map<String, Integer> out = new LinkedHashMap<String, Integer>();
        for (Map<String, String> row : Native950BossDataTable.load(KEY, "presentation.tsv")) {
            String note = row.get("note");
            if (note == null || !note.startsWith("role=")) continue;
            out.put(note.substring(5, note.indexOf(';')).trim(), Integer.parseInt(row.get("id")));
        }
        return out;
    }
    static Map<String, Integer> R;
    static int id(String role) { Integer i = R == null ? null : R.get(role); if (i == null) throw new AssertionError("no presentation role " + role); return i; }

    // ------------------------------------------------------------------ independent cache reading: the skeleton a sequence animates
    static int skeleton(int seq) {
        byte[] raw = Cache.STORE.getIndexes()[20].getFile(seq >>> 7, seq & 127);
        AnimationDefinitions d = AnimationDefinitions.decodeStrict947(seq, raw, null);
        if (d.anIntArray2153 != null && d.anIntArray2153.length > 0) {   // legacy frames: index 48, framebase in bytes 1-2
            int frame = d.anIntArray2139[0];
            byte[] f = Cache.STORE.getIndexes()[48].getFile(frame >>> 16, frame & 0xffff);
            return ((f[1] & 255) << 8) | (f[2] & 255);
        }
        byte[] clip = Cache.STORE.getIndexes()[56].getFile(d.modernInt25, 0);   // animaya clip: u8 version, u16 skeleton
        return ((clip[1] & 255) << 8) | (clip[2] & 255);
    }
    static int renderSkeleton(int npcId) {
        int render = NPCDefinitions.getNPCDefinitions(npcId).renderEmote;
        RenderAnimDefinitions bas = RenderAnimDefinitions.decodeStrict947(render, Cache.STORE.getIndexes()[2].getFile(32, render), null);
        int stand = bas.standAnimation >= 0 ? bas.standAnimation : bas.loopAnimations[0];   // weighted idle loops replace the stand on some BAS
        return skeleton(stand);
    }

    // ------------------------------------------------------------------ wire patterns (encoded here, not by the server's writers)
    /** NPC_INFO animation block for {@code new Animation(seq)}: the engine fills all four slots with the id, then delay 0. */
    static byte[] npcAnim(int seq) {
        byte[] id = seq < 0x7FFF ? new byte[]{(byte) (seq >>> 8), (byte) seq} : new byte[]{(byte) ((seq | 0x80000000) >>> 24), (byte) (seq >>> 16), (byte) (seq >>> 8), (byte) seq};
        byte[] out = new byte[id.length * 4 + 1];
        for (int slot = 0; slot < 4; slot++) System.arraycopy(id, 0, out, slot * id.length, id.length);
        out[out.length - 1] = 0;
        return out;
    }
    /** NPC spotanim record after the slot: ushort128 id, packed height/delay 0, rotation 128-0, offsets (1023,1023) middle-high-low. */
    static byte[] npcSpot(int id) { return new byte[]{(byte) (id >>> 8), (byte) (id + 128), 0, 0, 0, 0, (byte) 0x80, (byte) 0xfb, 0x1f, (byte) 0xff}; }
    /** Player spotanim record after the slot: LE ushort low+128, i32le 0, rotation 0, offsets mediumLE 0x1ffbff. */
    static byte[] playerSpot(int id) { return new byte[]{(byte) (id + 128), (byte) (id >>> 8), 0, 0, 0, 0, 0, (byte) 0xff, (byte) 0xfb, 0x1f}; }
    static boolean contains(byte[] body, byte[] pat) {
        outer: for (int i = 0; i + pat.length <= body.length; i++) { for (int j = 0; j < pat.length; j++) if (body[i + j] != pat[j]) continue outer; return true; }
        return false;
    }
    static List<Native950BossSeamAcceptance.Frame> frames(int from) { return new ArrayList<Native950BossSeamAcceptance.Frame>(a.frames.subList(from, a.frames.size())); }
    static boolean any(List<Native950BossSeamAcceptance.Frame> fs, ServerPacket kind, byte[] pat) { for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == kind && contains(f.body, pat)) return true; return false; }
    static boolean npcAnimOn(List<Native950BossSeamAcceptance.Frame> fs, int seq) { return any(fs, ServerPacket.NPC_INFO, npcAnim(seq)); }
    static boolean npcSpotOn(List<Native950BossSeamAcceptance.Frame> fs, int spot) { return any(fs, ServerPacket.NPC_INFO, npcSpot(spot)); }
    static boolean playerSpotOn(List<Native950BossSeamAcceptance.Frame> fs, int spot) { return any(fs, ServerPacket.PLAYER_INFO, playerSpot(spot)); }
    /** MAP_PROJANIM of {@code graphic} whose end time (client cycles) is within ({@code ticks}-1)*30 .. ticks*30. */
    static boolean projectile(List<Native950BossSeamAcceptance.Frame> fs, int graphic, int ticks) {
        for (Native950BossSeamAcceptance.Frame f : fs) {
            if (f.kind != ServerPacket.MAP_PROJANIM) continue;
            int g = ((f.body[6] & 255) << 8) | (f.body[7] & 255), end = ((f.body[12] & 255) << 8) | (f.body[13] & 255);
            if (g == graphic && end <= ticks * 30 && end > (ticks - 1) * 30) return true;
        }
        return false;
    }
    /** MAP_ANIM of {@code graphic} at a tile whose in-zone offset matches one of {@code tiles}. */
    static boolean mapAnim(List<Native950BossSeamAcceptance.Frame> fs, int graphic, List<WorldTile> tiles) {
        for (Native950BossSeamAcceptance.Frame f : fs) {
            if (f.kind != ServerPacket.MAP_ANIM) continue;
            int g = ((f.body[1] & 255) << 8) | (f.body[2] & 255), ox = (f.body[0] >> 4) & 15, oy = f.body[0] & 15;
            if (g != graphic) continue;
            if (tiles == null) return true;
            for (WorldTile t : tiles) if ((t.getX() & 7) == ox && (t.getY() & 7) == oy) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ module state through describe() only (O')
    static String describe(Player p) { Native950BossModule m = Native950BossRegistry.module(KEY); return m == null ? "no module" : m.describe(p); }
    static String field(Player p, String name) { for (String part : describe(p).split(" ")) if (part.startsWith(name + "=")) return part.substring(name.length() + 1); return null; }
    static int intField(Player p, String name) { String v = field(p, name); return v == null ? Integer.MIN_VALUE : Integer.parseInt(v); }
    static List<String> events(Player p) { String v = field(p, "events"); List<String> out = new ArrayList<String>(); if (v != null && !v.isEmpty()) for (String e : v.split(",")) out.add(e); return out; }
    /** Events appended between two snapshots of the bounded log. */
    static List<String> appended(List<String> before, List<String> after) {
        for (int s = 0; s <= before.size(); s++) {
            int overlap = before.size() - s;
            if (overlap > after.size()) continue;
            if (before.subList(s, before.size()).equals(after.subList(0, overlap))) return new ArrayList<String>(after.subList(overlap, after.size()));
        }
        return after;
    }
    static NPC npc(int id) { return Native950BZemouregalVorkathAcceptance.npc(a.player, id); }
    /** Every id the battle queued was on its allow-list (no presentation refusal of any kind). */
    static void noPresentationRefusals() {
        Native950BossInstances.Session s = Native950BossInstances.of(a.player);
        Map<String, Integer> reasons = Native950BossPresentation.refusalReasons(s == null ? null : s.battle());
        List<String> presentation = new ArrayList<String>();
        for (String r : reasons.keySet()) if (r.startsWith("presentation:")) presentation.add(r + "x" + reasons.get(r));
        check(s != null && presentation.isEmpty(), "no presentation refusals in the battle " + presentation);
    }

    // ------------------------------------------------------------------ a tick-by-tick recorder with expectations due later
    static final class Due { final long tick; final String what; final Predicate<List<Native950BossSeamAcceptance.Frame>> test; Due(long t, String w, Predicate<List<Native950BossSeamAcceptance.Frame>> p) { tick = t; what = w; test = p; } }
    static final List<Due> due = new ArrayList<Due>();
    /** The boss clock (Native950BossClock), which every manual tick advances - including the harness's own movement ticks. */
    static long now() { return Native950BossClock.now(); }
    static final Set<String> seen = new LinkedHashSet<String>();
    interface OnEvent { void on(String event, List<Native950BossSeamAcceptance.Frame> frames); }
    /** Ticks up to {@code cap} times (keeping the player alive), reporting each new event with this tick's frames and checking due expectations. */
    static void watch(int cap, OnEvent on, java.util.function.BooleanSupplier done) {
        for (int i = 0; i < cap && !done.getAsBoolean(); i++) {
            a.player.setHitpoints(a.player.getMaxHitpoints());
            List<String> before = events(a.player);
            int mark = a.frames.size();
            Native950BossSeamAcceptance.tick(1);
            List<Native950BossSeamAcceptance.Frame> fs = frames(mark);
            for (String e : appended(before, events(a.player))) { seen.add(e); on.on(e, fs); }
            for (Due d : new ArrayList<Due>(due)) if (d.tick <= now()) {
                due.remove(d);
                boolean ok = d.test.test(fs);
                if (!ok) System.out.println("  tick " + now() + " frames: " + summary(fs) + " player " + new WorldTile(a.player));
                check(ok && d.tick == now(), d.what + (d.tick == now() ? "" : " (tick " + d.tick + " passed unwatched)"));
            }
        }
    }
    static void expectIn(int ticks, String what, Predicate<List<Native950BossSeamAcceptance.Frame>> test) { due.add(new Due(now() + ticks, what, test)); }
    /** MAP_ANIM / MAP_PROJANIM ids with their in-zone offsets (failure evidence). */
    static String summary(List<Native950BossSeamAcceptance.Frame> fs) {
        StringBuilder b = new StringBuilder();
        for (Native950BossSeamAcceptance.Frame f : fs) {
            if (f.kind == ServerPacket.MAP_ANIM) b.append(" anim").append(((f.body[1] & 255) << 8) | (f.body[2] & 255)).append('@').append((f.body[0] >> 4) & 15).append(',').append(f.body[0] & 15);
            else if (f.kind == ServerPacket.MAP_PROJANIM) b.append(" proj").append(((f.body[6] & 255) << 8) | (f.body[7] & 255)).append(" end").append(((f.body[12] & 255) << 8) | (f.body[13] & 255));
        }
        return b.toString();
    }
    static void flushDue(int cap) { for (int i = 0; i < cap && !due.isEmpty(); i++) watch(1, (e, f) -> { }, () -> false); check(due.isEmpty(), "every due visual was checked " + due.size()); }

    static void run(Native950World world, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0)); world.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(world, "zvvisa", 1, new int[]{41, 43, 47, 53}, Native950BZemouregalVorkathAcceptance.TOWN_HALL, content, store, bank);
        try {
            Native950BZemouregalVorkathAcceptance.prepare(a.player);
            scenario("data: every visual role is a verified presentation row on the boss's own skeleton", () -> {
                Native950BossModule m = Native950BossRegistry.module(KEY);
                check(m != null, "module registered");
                m.verifyCacheBindings();
                R = roles();
                String[][] expected = {
                    {"vorkath.auto", "35693"}, {"vorkath.icebreath", "35699"}, {"vorkath.dragonfire", "35696"}, {"vorkath.pools", "35698"}, {"vorkath.turn", "35695"},
                    {"vorkath.takeoff", "35702"}, {"vorkath.barrage", "35700"}, {"vorkath.shotdown", "35701"}, {"vorkath.flee", "35703"},
                    {"zemouregal.necromancy", "35655"}, {"zemouregal.soulsap", "35656"}, {"zemouregal.fod", "35657"}, {"zemouregal.soulstrike", "35658"},
                    {"zemouregal.deathskulls", "35659"}, {"zemouregal.volley", "35660"}, {"zemouregal.bloodsiphon", "35661"},
                    {"giant.attack", "35613"}, {"giant.block", "35618"}, {"giant.death", "35617"}, {"skeleton.death", "35211"}, {"zombie.death", "35251"},
                    {"zemouregal.necromancy.cast", "8067"}, {"zemouregal.necromancy.impact", "7854"}, {"zemouregal.soulstrike.projectile", "8055"},
                    {"zemouregal.deathskulls.projectile", "8081"}, {"zemouregal.bonespikes.burst", "8065"}, {"vorkath.pool.purple.appear", "8093"},
                    {"vorkath.pool.green.appear", "8110"}, {"vorkath.icespikes.first.burst", "8097"}, {"vorkath.icespikes.second.burst", "8101"}};
                for (String[] e : expected) check(R.containsKey(e[0]) && R.get(e[0]) == Integer.parseInt(e[1]), "role " + e[0] + " = " + e[1] + " (" + R.get(e[0]) + ")");
                int vorkath = renderSkeleton(VORKATH), zemouregal = renderSkeleton(ZEMOUREGAL);
                check(vorkath == 5241 && zemouregal == 3185, "render skeletons: Vorkath 5241 (animaya), Zemouregal 3185 (" + vorkath + "/" + zemouregal + ")");
                int[][] families = {{30664, 0}, {30680, 0}, {30678, 0}};
                String[] prefixes = {"giant.", "skeleton.", "zombie."};
                for (Map.Entry<String, Integer> r : R.entrySet()) {
                    String role = r.getKey(); int seq = r.getValue();
                    int npc = role.startsWith("vorkath.") ? VORKATH : role.startsWith("zemouregal.") ? ZEMOUREGAL : -1;
                    for (int i = 0; i < prefixes.length; i++) if (role.startsWith(prefixes[i])) npc = families[i][0];
                    boolean seqRole = role.startsWith("vorkath.") && !role.contains(".pool.") && !role.contains(".icespikes.")
                            || role.startsWith("zemouregal.") && role.indexOf('.') == role.lastIndexOf('.') || npc != VORKATH && npc != ZEMOUREGAL && npc > 0;
                    if (!seqRole || npc < 0) continue;
                    check(skeleton(seq) == renderSkeleton(npc) && Native950NpcCombatAnimations.compatibleWithRender(NPCDefinitions.getNPCDefinitions(npc).renderEmote, seq),
                            role + " (" + seq + ") animates the skeleton of npc " + npc + "'s render (" + skeleton(seq) + ")");
                }
            });
            scenario("hard battle starts; phase 1 on the wire: auto, Necromancy, Soul Sap, Zonal Ice Breath, Bone Spikes, Soul Strike, Volley", () -> {
                Native950BZemouregalVorkathAcceptance.start(a, 3);
                Native950BZemouregalVorkathAcceptance.begin(a);
                check("BOSS".equals(field(a.player, "stage")), "hard mode boss phase " + describe(a.player));
                a.move(Native950BZemouregalVorkathAcceptance.mapped(a.player, 1213, 2186));
                final Set<String> verified = new LinkedHashSet<String>();
                final long[] lastVorkath = {-1};
                final String[] lastVorkathEvent = {null};
                watch(90, (e, fs) -> {
                    if (e.equals("auto") || e.equals("icebreath")) {
                        if (lastVorkathEvent[0] != null && "icebreath".equals(lastVorkathEvent[0]))
                            check(now() - lastVorkath[0] >= 13, "Vorkath's next action waits for the 13-tick Zonal Ice Breath (" + (now() - lastVorkath[0]) + ")");
                        lastVorkath[0] = now(); lastVorkathEvent[0] = e;
                    }
                    switch (e) {
                        case "auto":
                            check(npcAnimOn(fs, id("vorkath.auto")), "tick " + now() + ": Vorkath's auto plays 35693 on the tick it starts"); verified.add(e); break;
                        case "necro":
                            check(npcAnimOn(fs, id("zemouregal.necromancy")) && npcSpotOn(fs, id("zemouregal.necromancy.cast")), "tick " + now() + ": Zemouregal's Necromancy plays 35655 with the cast spot 8067");
                            expectIn(1, "Necromancy impact 7854 on the player on its damage tick", f -> playerSpotOn(f, id("zemouregal.necromancy.impact"))); verified.add(e); break;
                        case "soulsap":
                            check(npcAnimOn(fs, id("zemouregal.soulsap")) && npcSpotOn(fs, id("zemouregal.soulsap.cast")), "tick " + now() + ": Soul Sap plays 35656 with the cast spot 8068");
                            expectIn(1, "Soul Sap impact 8046 on the player on its damage tick", f -> playerSpotOn(f, id("zemouregal.soulsap.impact"))); verified.add(e); break;
                        case "soulstrike":
                            check(npcAnimOn(fs, id("zemouregal.soulstrike")) && npcSpotOn(fs, id("zemouregal.soulstrike.cast")) && projectile(fs, id("zemouregal.soulstrike.projectile"), 1),
                                    "tick " + now() + ": Soul Strike plays 35658, cast 8053, soul projectile 8055 landing within its 1-tick telegraph");
                            expectIn(1, "Soul Strike impact 8054 on its damage tick", f -> playerSpotOn(f, id("zemouregal.soulstrike.impact"))); verified.add(e); break;
                        case "volley":
                            check(npcAnimOn(fs, id("zemouregal.volley")) && projectile(fs, id("zemouregal.volley.projectile"), 1), "tick " + now() + ": Volley of Souls plays 35660 and the first soul 8062 flies");
                            expectIn(1, "Volley impact 8061 on its damage tick", f -> playerSpotOn(f, id("zemouregal.volley.impact"))); verified.add(e); break;
                        case "icebreath": {
                            check(npcAnimOn(fs, id("vorkath.icebreath")), "tick " + now() + ": Zonal Ice Breath plays 35699 on the tick it starts");
                            final List<WorldTile> here = new ArrayList<WorldTile>(); here.add(new WorldTile(a.player));
                            expectIn(3, "first ice spike set marked (8096) under the player 3 ticks into the hover", f -> mapAnim(f, id("vorkath.icespikes.first.warning"), here));
                            expectIn(5, "second ice spike set marked (8103)", f -> mapAnim(f, id("vorkath.icespikes.second.warning"), here));
                            expectIn(6, "first set erupts (8097 + 8098) on its damage tick", f -> mapAnim(f, id("vorkath.icespikes.first.burst"), here) && mapAnim(f, id("vorkath.icespikes.first.shards"), here));
                            expectIn(8, "second set erupts (8101 + 8102)", f -> mapAnim(f, id("vorkath.icespikes.second.burst"), here) && mapAnim(f, id("vorkath.icespikes.second.shards"), here));
                            verified.add(e); break;
                        }
                        case "bonespikes": {
                            final List<WorldTile> here = new ArrayList<WorldTile>(); here.add(new WorldTile(a.player));
                            expectIn(4, "Bone Spikes burst (8065) under the player on the damage tick", f -> mapAnim(f, id("zemouregal.bonespikes.burst"), here)); verified.add(e); break;
                        }
                        default:
                    }
                }, () -> verified.containsAll(java.util.Arrays.asList("auto", "necro", "soulsap", "icebreath", "bonespikes", "soulstrike", "volley")) && due.isEmpty());
                flushDue(10);
                check(verified.containsAll(java.util.Arrays.asList("auto", "necro", "soulsap", "icebreath", "bonespikes", "soulstrike", "volley")), "phase 1 visuals verified: " + verified + " events " + events(a.player));
            });
            scenario("phase 2: Vorkath turns on Zemouregal (35695), the breath reaches him 2 ticks later; pools", () -> {
                NPC v = npc(VORKATH), z = npc(ZEMOUREGAL);
                final int zBefore = z.getHitpoints();
                v.setHitpoints(v.getMaxHitpoints() * 74 / 100);
                final long[] turnAt = {-1}, hitAt = {-1};
                watch(8, (e, fs) -> {
                    if ("phase2".equals(e)) { turnAt[0] = now(); check(npcAnimOn(fs, id("vorkath.turn")), "tick " + now() + ": the turn on Zemouregal plays 35695"); }
                    if ("turn2".equals(e)) hitAt[0] = now();
                }, () -> hitAt[0] >= 0);
                check(turnAt[0] >= 0 && hitAt[0] - turnAt[0] == 2 && zBefore - z.getHitpoints() >= 1000, "Zemouregal takes the 10,000 on the exhale, 2 ticks after the turn (" + (hitAt[0] - turnAt[0]) + " ticks, " + (zBefore - z.getHitpoints()) + " engine)");
                final boolean[] pooled = {false};
                watch(80, (e, fs) -> {
                    if (!"pools".equals(e)) return;
                    pooled[0] = true;
                    check(npcAnimOn(fs, id("vorkath.pools")), "tick " + now() + ": Vorkath spits the pools (35698)");
                    final List<WorldTile> here = new ArrayList<WorldTile>(); here.add(new WorldTile(a.player));
                    expectIn(4, "the purple pools appear (8093) where they land, 4 ticks later", f -> mapAnim(f, id("vorkath.pool.purple.appear"), here));
                    expectIn(4 + 15, "the purple pool is renewed with its loop (8094) when the 450-cycle landing ends", f -> mapAnim(f, id("vorkath.pool.purple.loop"), here));
                }, () -> pooled[0]);
                check(pooled[0], "Vorkath spat pools " + events(a.player));
                flushDue(25);   // standing in the pool is survivable: watch() restores the player's life points every tick
            });
            scenario("phase 3: take-off, hidden in the sky, shot down by the ballista on the return (35701)", () -> {
                NPC v = npc(VORKATH), sofia = npc(SOFIA);
                v.setHitpoints(v.getMaxHitpoints() * 49 / 100);
                final long[] takeoff = {-1};
                watch(40, (e, fs) -> {
                    if ("phase3".equals(e)) check(npcAnimOn(fs, id("vorkath.turn")), "tick " + now() + ": the second turn on Zemouregal (35695)");
                    if ("barrage".equals(e)) { takeoff[0] = now(); check(npcAnimOn(fs, id("vorkath.takeoff")), "tick " + now() + ": Vorkath takes off (35702) for the Ice Barrage"); }
                }, () -> takeoff[0] >= 0);
                check(takeoff[0] >= 0, "two autos then the Ice Barrage " + events(a.player));
                watch(3, (e, fs) -> { }, () -> false);
                check(!Native950BossHooks.visible(a.player, v) && "AWAY".equals(field(a.player, "flight")), "3 ticks later he is out of the arena: not drawn for the viewer " + describe(a.player));
                a.move(Native950BZemouregalVorkathAcceptance.mapped(a.player, 1239, 2172));
                a.npc(sofia, 1); Native950BossSeamAcceptance.tick(2); Native950BZemouregalVorkathAcceptance.reply(a, 8); Native950BossSeamAcceptance.tick(1);
                check(a.said("has prepared the ballista to fire upon Vorkath's return."), "the ballista is prepared");
                a.move(Native950BZemouregalVorkathAcceptance.mapped(a.player, 1213, 2186));
                final long[] back = {-1};
                watch(12, (e, fs) -> {
                    if ("shotdown".equals(e)) { back[0] = now(); check(Native950BossHooks.visible(a.player, v) && npcAnimOn(fs, id("vorkath.shotdown")), "tick " + now() + ": he reappears (drawn again) with the shot-down fall 35701"); }
                }, () -> back[0] >= 0);
                check(back[0] - takeoff[0] == 12, "the return comes 12 ticks after the take-off (" + (back[0] - takeoff[0]) + ")");
                watch(1, (e, fs) -> { }, () -> false);
                check(intField(a.player, "shotDown") == 10000, "the bolt strikes on the impact tick (+1): 10,000 " + describe(a.player));
                watch(4, (e, fs) -> { }, () -> false);
                check("NONE".equals(field(a.player, "flight")) && !"true".equals(field(a.player, "away")), "crash-landed at +5: targetable again " + describe(a.player));
            });
            scenario("phase 3 specials: dragonfire (35696), Finger of Death, Death Skulls, Blood Siphon", () -> {
                final Set<String> verified = new LinkedHashSet<String>();
                watch(160, (e, fs) -> {
                    switch (e) {
                        case "dragonfire": check(npcAnimOn(fs, id("vorkath.dragonfire")), "tick " + now() + ": dragonfire plays 35696"); verified.add(e); break;
                        case "fod": check(npcAnimOn(fs, id("zemouregal.fod")), "tick " + now() + ": Finger of Death plays 35657");
                            expectIn(1, "Finger of Death impact 7862 on its damage tick", f -> playerSpotOn(f, id("zemouregal.fod.impact"))); verified.add(e); break;
                        case "skulls": check(npcAnimOn(fs, id("zemouregal.deathskulls")) && npcSpotOn(fs, id("zemouregal.deathskulls.cast")) && projectile(fs, id("zemouregal.deathskulls.projectile"), 2),
                                "tick " + now() + ": Death Skulls plays 35659, cast 8080, skull 8081 landing within its 2-tick telegraph"); verified.add(e); break;
                        case "siphon": check(npcAnimOn(fs, id("zemouregal.bloodsiphon")) && npcSpotOn(fs, id("zemouregal.bloodsiphon.cast")), "tick " + now() + ": Blood Siphon plays 35661 with 8082"); verified.add(e); break;
                        default:
                    }
                }, () -> verified.containsAll(java.util.Arrays.asList("dragonfire", "fod", "skulls", "siphon")) && due.isEmpty());
                flushDue(5);
                check(verified.containsAll(java.util.Arrays.asList("dragonfire", "fod", "skulls", "siphon")), "phase 3 specials verified " + verified + " " + events(a.player));
            });
            scenario("live check: ;;nxt boss zvvis replays a role and previews a candidate spot", () -> {
                watch(40, (e, fs) -> { }, () -> "NONE".equals(field(a.player, "flight")));
                String listed = Native950BossHooks.devCommand(a.player, new String[]{"zvvis"});
                check(listed != null && listed.contains("vorkath.icebreath") && listed.contains("zemouregal.bonespikes.burst"), "the subcommand lists the roles: " + listed);
                int mark = a.frames.size();
                String played = Native950BossHooks.devCommand(a.player, new String[]{"zvvis", "vorkath.icebreath"});
                String spot = Native950BossHooks.devCommand(a.player, new String[]{"zvvis", "spot", "8089", "me"});
                a.player.setHitpoints(a.player.getMaxHitpoints()); Native950BossSeamAcceptance.tick(1);
                check(played.contains("35699") && npcAnimOn(frames(mark), id("vorkath.icebreath")), "zvvis vorkath.icebreath plays 35699 on the live Vorkath: " + played);
                check(playerSpotOn(frames(mark), 8089), "zvvis spot 8089 me shows the preview-only candidate on the player: " + spot);
                noPresentationRefusals();
            });
            scenario("phase 4: Vorkath takes off at 0 LP (35703) and is gone after the take-off", () -> {
                watch(40, (e, fs) -> { }, () -> "NONE".equals(field(a.player, "flight")));
                NPC v = npc(VORKATH);
                v.setHitpoints(1);
                world.nativeCombat().abilityHit(a.player, v, 100, false, Hit.HitLook.RANGE_DAMAGE, 1);
                final long[] fled = {-1};
                watch(4, (e, fs) -> { if ("flee".equals(e)) { fled[0] = now(); check(npcAnimOn(fs, id("vorkath.flee")), "tick " + now() + ": Vorkath flies off (35703)"); } }, () -> fled[0] >= 0);
                check(fled[0] >= 0, "Vorkath fled " + describe(a.player));
                watch(7, (e, fs) -> { }, () -> false);
                check(npc(VORKATH) != null, "still over the arena during the take-off");
                watch(2, (e, fs) -> { }, () -> false);
                check(npc(VORKATH) == null && intField(a.player, "phase") == 4, "gone once the 8-tick take-off has played " + describe(a.player));
                noPresentationRefusals();
            });
            scenario("normal siege: the undead giant dies with 35617; the unanswered Ice Barrage is cast from the air (35700)", () -> {
                NPC z = npc(ZEMOUREGAL);
                z.setHitpoints(1); world.nativeCombat().abilityHit(a.player, z, 100, false, Hit.HitLook.RANGE_DAMAGE, 1);
                Native950BZemouregalVorkathAcceptance.safe(a.player, 4);
                a.move(Native950BZemouregalVorkathAcceptance.mapped(a.player, 1238, 2165));
                a.object(Native950BZemouregalVorkathAcceptance.gate(a.player), 2, Native950BZemouregalVorkathAcceptance.gate(a.player).getId());
                Native950BZemouregalVorkathAcceptance.safe(a.player, 6);
                // claim the hard casket so the statue lets us start again
                a.clearInventory();
                WorldObject statue = Native950BossSeamAcceptance.objectAt(128574, Native950BZemouregalVorkathAcceptance.STATUE_TILE);
                a.move(Native950BZemouregalVorkathAcceptance.TOWN_HALL); a.object(statue, 4, 128575); Native950BZemouregalVorkathAcceptance.safe(a.player, 3);
                a.clearInventory();
                Native950BZemouregalVorkathAcceptance.start(a, 2);
                Native950BZemouregalVorkathAcceptance.begin(a);
                check("SIEGE".equals(field(a.player, "stage")), "normal mode siege " + describe(a.player));
                NPC giant = npc(30666);
                a.move(Native950BossSeamAcceptance.nearestFree(Native950BZemouregalVorkathAcceptance.mapped(a.player, 1180, 2158)));
                giant.setHitpoints(1);
                int mark = a.frames.size();
                world.nativeCombat().abilityHit(a.player, giant, 100, false, Hit.HitLook.RANGE_DAMAGE, 1);
                Native950BZemouregalVorkathAcceptance.safe(a.player, 2);
                check(npcAnimOn(frames(mark), id("giant.death")), "the undead giant collapses with 35617 when it dies");
                WorldObject west = Native950BossSeamAcceptance.objectAt(128512, Native950BZemouregalVorkathAcceptance.mapped(a.player, 1179, 2157));
                Native950BZemouregalVorkathAcceptance.safe(a.player, 8);
                a.object(west, 1, 128512); Native950BZemouregalVorkathAcceptance.safe(a.player, 4);
                check("BOSS".equals(field(a.player, "stage")), "disrupting the western place of power starts the boss " + describe(a.player));
                a.move(Native950BZemouregalVorkathAcceptance.mapped(a.player, 1213, 2186));
                NPC v = npc(VORKATH);
                v.setHitpoints(v.getMaxHitpoints() * 49 / 100);
                final long[] takeoff = {-1}, cast = {-1};
                watch(60, (e, fs) -> { if ("barrage".equals(e)) takeoff[0] = now(); }, () -> takeoff[0] >= 0);
                check(takeoff[0] >= 0, "phase 3 Ice Barrage " + events(a.player));
                watch(11, (e, fs) -> { }, () -> false);
                check(!Native950BossHooks.visible(a.player, v), "away in the sky: not drawn");
                a.player.setHitpoints(a.player.getMaxHitpoints());
                int returned = a.frames.size(); Native950BossSeamAcceptance.tick(1);
                check(now() - takeoff[0] == 12 && Native950BossHooks.visible(a.player, v) && npcAnimOn(frames(returned), id("vorkath.barrage")),
                        "12 ticks after the take-off he is drawn again, returning with the barrage flight 35700");
                watch(8, (e, fs) -> { if ("icebarrage".equals(e)) cast[0] = now(); }, () -> cast[0] >= 0);
                check(cast[0] - takeoff[0] == 12 + 5, "the unanswered barrage is cast 5 ticks into the return (" + (cast[0] - takeoff[0]) + " ticks after take-off)");
                noPresentationRefusals();
            });
        } finally {
            world.releaseForTest(a.session); a.released = true;
        }
    }
}
