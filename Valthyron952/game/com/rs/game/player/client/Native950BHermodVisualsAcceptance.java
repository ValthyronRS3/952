package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * BOSSES10 v-hermod: Hermod's presentation on the encrypted wire. A real session enters the Chamber doorway (encrypted object
 * click + dialogue reply), attacks Hermod (encrypted NPC option) and real ticks run; every frame the server writes is
 * decrypted and the animation / spotanim / map-anim blocks are found with encoders transcribed here (not the server's):
 * <ul>
 *   <li>basic Necromancy attack: sequence 20943 in NPC_INFO on the tick the basic starts, the hit two ticks later (after the
 *       cast's release at 1.73-1.90 t);</li>
 *   <li>Obliterate: 21654 on the wind-up tick with the green-smoke tile graphic 7833 (MAP_ANIM) on the aimed tile, and the
 *       impact tile graphic 7835 on the same tile on the tick the smash lands (the damage tick);</li>
 *   <li>summon: 21652 on the summon tick; every armoured phantom swing carries 37372 on the tick it damages;</li>
 *   <li>death: 21650 on the tick Hermod dies;</li>
 *   <li>no presentation refusal in the battle; the hermodfx preview plays a listed spot on Hermod / the tile and refuses an
 *       unlisted one.</li>
 * </ul>
 * Obligation O': ids, keys and data only; the module is reached through {@code Native950BossRegistry.module("hermod")}.
 * Negative control: on master (first-pass roles basic 20831 / summon 20943, no floor effects, silent phantoms, no preview
 * command) every scenario above except the death and refusal checks fails by name.
 */
public final class Native950BHermodVisualsAcceptance {
    static final String KEY = "hermod";
    static final int HERMOD = 30163, PHANTOM = 30164, DOORWAY = 127142;
    static final int SEQ_BASIC = 20943, SEQ_SMASH = 21654, SEQ_SUMMON = 21652, SEQ_DEATH = 21650, SEQ_PHANTOM = 37372;
    static final int SPOT_SMOKE = 7833, SPOT_IMPACT = 7835, SPOT_PREVIEW = 7836, SPOT_UNLISTED = 7832;
    /** Sequences that must not be the basic: 20831 is the render-4697 idle fidget (first-pass basic), 21653 has no action marker. */
    static final int OLD_BASIC = 20831, NOT_ACTION = 21653;
    static final WorldTile UM = new WorldTile(1081, 1810, 1), DOOR = new WorldTile(861, 1745, 1), BEFORE_DOOR = new WorldTile(864, 1744, 1);
    static int checks;
    static final List<String> failed = new ArrayList<String>();

    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    interface Body { void run() throws Exception; }
    static void scenario(String name, Body body) {
        try { body.run(); System.out.println("ok   " + name); }
        catch (Throwable t) { failed.add(name); System.out.println("FAIL " + name + ": " + t); t.printStackTrace(System.out); }
    }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.3));
            Native950World world = Native950World.getInstance();
            world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-hermod-visuals-"));
            world.execute(() -> { run(world, store); return null; }).get(1200, TimeUnit.SECONDS);
            if (!failed.isEmpty()) { System.out.println("FAIL Native950BHermodVisualsAcceptance: " + failed.size() + " scenario(s) failed: " + failed); System.exit(1); }
            System.out.println("PASS Native950BHermodVisualsAcceptance: " + checks + " checks; basic 20943 (+2 t), Obliterate 21654 + floor 7833/7835 on"
                + " the aimed tile, summon 21652, phantom 37372, death 21650 on their ticks; no presentation refusals; hermodfx preview.");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static Native950BossSeamAcceptance.Client a;
    static Native950BossModule module;
    /** Frames of the last {@link #tick1()}, in wire order. */
    static List<Native950BossSeamAcceptance.Frame> last = new ArrayList<Native950BossSeamAcceptance.Frame>();

    static void run(Native950World world, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        world.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(world, "hermodvis", 1, new int[]{23, 29, 31, 37}, UM, content, store, bank);
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        try {
            prepare(a.player);
            scenario("module registered; every visual id is an allow-listed presentation row", () -> {
                module = Native950BossRegistry.module(KEY);
                check(module != null, "hermod module registered " + Native950BossRegistry.failures());
                module.verifyCacheBindings();
                for (int seq : new int[]{SEQ_BASIC, SEQ_SMASH, SEQ_SUMMON, SEQ_DEATH, SEQ_PHANTOM})
                    check(Native950BossPresentation.allows(KEY, "SEQ", seq), "presentation.tsv lists SEQ " + seq);
                for (int spot : new int[]{SPOT_SMOKE, SPOT_IMPACT, SPOT_PREVIEW})
                    check(Native950BossPresentation.allows(KEY, "SPOT", spot), "presentation.tsv lists SPOT " + spot);
                check(!Native950BossPresentation.allows(KEY, "SEQ", OLD_BASIC), "the idle fidget 20831 is no longer a combat row");
                check(!Native950BossPresentation.allows(KEY, "SPOT", SPOT_UNLISTED), "7832 (Solace's rig) is not Hermod's");
            });
            scenario("enter the Chamber doorway -> Hermod's instance", () -> {
                a.move(BEFORE_DOOR);
                WorldObject door = Native950BossSeamAcceptance.objectAt(DOORWAY, DOOR);
                check(door != null, "Chamber doorway 127142 at 861,1745,1");
                a.object(door, 1, DOORWAY); tick(3);
                if (a.player.getNative950Dialogues().isOpen(1188)) { reply(1188, 8); tick(5); }   // Hermod / Rasial choice
                else tick(5);
                Native950BossInstanceWindowAcceptance.startOpen(a); tick(5);
                Native950BossInstances.Session s = Native950BossInstances.of(a.player);
                check(s != null && KEY.equals(s.key()), "a hermod instance was built");
                check(hermod() != null, "Hermod spawned");
                check(Native950BossHud.shownStruct(a.player) == 47804, "Hermod's retail boss health HUD is visible after entry");
            });
            scenario("basic attack: 20943 on the tick each basic starts, the hit lands two ticks later", () -> {
                NPC h = hermod();
                a.npc(h, 2);
                int basics = 0, landedNext = 0;
                for (int i = 0; i < 80 && step() < 4; i++) {
                    int before = step();
                    tick1();
                    if (step() == before) continue;                          // no action this tick
                    check(animation(SEQ_BASIC), "basic " + step() + " carries sequence 20943 in NPC_INFO on its tick");
                    check(!animation(OLD_BASIC) && !animation(NOT_ACTION), "no idle-fidget 20831 / 21653 on the basic's tick");
                    basics++;
                    int hp = heal(a.player);
                    tick1();
                    boolean early = a.player.getHitpoints() < hp;
                    hp = heal(a.player);
                    tick1();
                    if (!early && a.player.getHitpoints() < hp) landedNext++;
                    heal(a.player);
                }
                check(basics == 4, "the four opening basics were seen: " + basics + " (" + describe() + ")");
                check(landedNext >= 3, "the basic hit lands two ticks after its animation (not before): " + landedNext + "/4");
            });
            scenario("Obliterate: 21654 + smoke 7833 on the aimed tile at wind-up, impact 7835 on the same tile on the damage tick", () -> {
                for (int i = 0; i < 80 && step() < 4; i++) { heal(a.player); tick1(); }     // independent of the basic scenario
                check(step() == 4 && describe().contains("next Obliterate"), "the fifth action is Obliterate: " + describe());
                a.player.resetWalkSteps();
                WorldTile stand = null, smoke = null;
                for (int i = 0; i < 12 && step() < 5; i++) { heal(a.player); stand = new WorldTile(a.player); tick1(); }
                check(step() == 5, "Obliterate launched: " + describe());
                check(animation(SEQ_SMASH), "21654 in NPC_INFO on the wind-up tick");
                smoke = mapAnim(SPOT_SMOKE);
                check(smoke != null, "MAP_ANIM 7833 (green smoke) on the wind-up tick");
                check(mapAnim(SPOT_IMPACT) == null, "no impact graphic at wind-up");
                check(Math.max(Math.abs(smoke.getX() - stand.getX()), Math.abs(smoke.getY() - stand.getY())) <= 1 && smoke.getPlane() == stand.getPlane(),
                    "the smoke is on the aimed tile " + smoke + " (player stood on " + stand + ")");
                WorldTile impact = null; int impactTick = -1, damageTick = -1;
                for (int t = 1; t <= 4; t++) {
                    boolean onAimed = Math.max(Math.abs(a.player.getX() - smoke.getX()), Math.abs(a.player.getY() - smoke.getY())) <= 1;
                    int hp = heal(a.player);
                    tick1();
                    WorldTile m = mapAnim(SPOT_IMPACT);
                    if (m != null && impact == null) { impact = m; impactTick = t; }
                    if (onAimed && a.player.getHitpoints() < hp && damageTick < 0) damageTick = t;
                }
                heal(a.player);
                check(impact != null && impactTick == 3, "MAP_ANIM 7835 three ticks after the wind-up (tick " + impactTick + ")");
                check(impact.getX() == smoke.getX() && impact.getY() == smoke.getY() && impact.getPlane() == smoke.getPlane(), "the impact lands on the smoked tile " + impact + " vs " + smoke);
                if (damageTick > 0) check(damageTick == impactTick, "the smash damages on the impact tick: damage " + damageTick + ", impact " + impactTick);
                check(damageTick > 0, "the player standing in the aimed 3x3 is hit (damage tick " + damageTick + ", player " + new WorldTile(a.player) + ", aimed " + smoke + ")");
            });
            scenario("summon: 21652 on the summon tick; each armoured phantom swing (37372) lands on its tick", () -> {
                boolean summonSeen = false;
                for (int i = 0; i < 120 && step() < 11; i++) {
                    int before = step(); heal(a.player); tick1();
                    if (step() == 11 && before == 10) {
                        summonSeen = animation(SEQ_SUMMON);
                        check(!animation(SEQ_BASIC), "the summon is not the first-pass 20943 (now the basic cast)");
                    }
                }
                check(step() == 11, "reached the summon: " + describe());
                check(summonSeen, "21652 in NPC_INFO on the summon tick");
                check(phantoms().size() == 2, "two armoured phantoms: " + phantoms().size());
                int swings = 0, landed = 0;
                for (int i = 0; i < 40 && swings < 3; i++) {
                    int hp = heal(a.player);
                    tick1();
                    if (animation(SEQ_PHANTOM)) { swings++; if (a.player.getHitpoints() < hp) landed++; }
                }
                heal(a.player);
                check(swings >= 2, "phantom swings carry 37372: " + swings);
                check(landed == swings, "every phantom swing damages on its own tick: " + landed + "/" + swings);
            });
            scenario("death: 21650 on the tick Hermod dies", () -> {
                for (NPC p : phantoms()) { p.setHitpoints(1); Native950World.getInstance().nativeCombat().abilityHit(a.player, p, 100, false, Hit.HitLook.MAGIC_DAMAGE, 3); }
                tick1();
                check(phantoms().isEmpty(), "the phantoms are dead");
                NPC h = hermod();
                heal(a.player);
                h.setHitpoints(1);
                Native950World.getInstance().nativeCombat().abilityHit(a.player, h, 100, false, Hit.HitLook.MAGIC_DAMAGE, 3);
                tick1();
                check(h.isDead(), "Hermod died");
                check(animation(SEQ_DEATH), "21650 in NPC_INFO on the death tick");
            });
            scenario("no presentation refusals in the battle", () -> {
                Native950BossInstances.Session s = Native950BossInstances.of(a.player);
                check(s != null && s.battle() != null, "the instance battle");
                check(Native950BossPresentation.refusals(s.battle()) == 0, "presentation refusals " + Native950BossPresentation.refusalReasons(s.battle()));
            });
            scenario("hermodfx preview: a listed spot on Hermod and on the tile; an unlisted one refused", () -> {
                for (int i = 0; i < 140 && hermod() == null; i++) { heal(a.player); tick1(); }
                NPC h = hermod();
                check(h != null, "Hermod respawned for the preview");
                String reply = Native950BossDevCommand.run(a.player, new String[]{"hermodfx", String.valueOf(SPOT_PREVIEW)});
                check(reply != null && reply.startsWith("Queued spotanim " + SPOT_PREVIEW), "hermodfx queued 7836 on Hermod: " + reply);
                tick1();
                check(spotanim(SPOT_PREVIEW), "NPC_INFO carries spotanim 7836 on Hermod");
                reply = Native950BossDevCommand.run(a.player, new String[]{"hermodfx", String.valueOf(SPOT_SMOKE), "tile"});
                check(reply != null && reply.contains("sent on your tile"), "hermodfx tile: " + reply);
                check(mapAnimNow(SPOT_SMOKE, new WorldTile(a.player)), "MAP_ANIM 7833 on the player's tile");
                reply = Native950BossDevCommand.run(a.player, new String[]{"hermodfx", String.valueOf(SPOT_UNLISTED)});
                check(reply != null && reply.contains("not in Hermod's presentation.tsv"), "unlisted 7832 refused: " + reply);
            });
            a.healthy("hermod visuals");
            scenario("no boss hook failures", () -> check(Native950BossHooks.failures().isEmpty(), "boss hook failures " + Native950BossHooks.failures()));
        } finally {
            world.releaseForTest(a.session); a.released = true;
        }
    }

    // ------------------------------------------------------------------ wire decoding (independent encoders)

    /** One tick; its frames (in wire order) become {@link #last}. */
    static void tick1() {
        a.frames.clear();
        Native950BossSeamAcceptance.tick(1);
        last = new ArrayList<Native950BossSeamAcceptance.Frame>(a.frames);
    }

    /** NPC_INFO animation block as the 950 NPC mask writes it: four smart2or4null ids then delay 0. */
    static byte[] animationBlock(int sequence) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int slot = 0; slot < 4; slot++) {
            if (sequence < 0x7fff) { out.write(sequence >>> 8); out.write(sequence & 255); }
            else { int v = sequence | 0x80000000; out.write(v >>> 24); out.write((v >>> 16) & 255); out.write((v >>> 8) & 255); out.write(v & 255); }
        }
        out.write(0);
        return out.toByteArray();
    }

    /** A spotanim record body for a default Graphics(id): u16 id (+128 on the low byte), height 0, delay 0, rotation 0. */
    static byte[] spotanimRecord(int spot) {
        return new byte[]{(byte) (spot >>> 8), (byte) (spot + 128), 0, 0, 0, 0, (byte) 128};
    }

    static boolean animation(int sequence) { return inNpcInfo(animationBlock(sequence)); }
    static boolean spotanim(int spot) { return inNpcInfo(spotanimRecord(spot)); }

    static boolean inNpcInfo(byte[] needle) {
        for (Native950BossSeamAcceptance.Frame f : last) if (f.kind == ServerPacket.NPC_INFO && contains(f.body, needle)) return true;
        return false;
    }

    /** The tile of a MAP_ANIM of {@code graphic} in {@link #last}, decoded from the zone header that precedes it. */
    static WorldTile mapAnim(int graphic) { return mapAnimIn(last, graphic); }

    static boolean mapAnimNow(int graphic, WorldTile tile) {
        a.frames.clear();
        a.drain();
        WorldTile t = mapAnimIn(new ArrayList<Native950BossSeamAcceptance.Frame>(a.frames), graphic);
        return t != null && t.getX() == tile.getX() && t.getY() == tile.getY() && t.getPlane() == tile.getPlane();
    }

    static WorldTile mapAnimIn(List<Native950BossSeamAcceptance.Frame> frames, int graphic) {
        int zoneX = 0, zoneY = 0, plane = -1;
        for (Native950BossSeamAcceptance.Frame f : frames) {
            if (f.kind == ServerPacket.UPDATE_ZONE_PARTIAL_FOLLOWS) {             // (zoneY, -zoneX, plane + 128)
                zoneY = f.body[0]; zoneX = -f.body[1]; plane = (f.body[2] & 255) - 128;
            } else if (f.kind == ServerPacket.MAP_ANIM && f.body.length >= 3 && plane >= 0) {
                int id = ((f.body[1] & 255) << 8) | (f.body[2] & 255);
                if (id != graphic) continue;
                int offX = (f.body[0] >> 4) & 7, offY = f.body[0] & 7;
                WorldTile loaded = a.player.getLastLoadedMapRegionTile();
                int half = Native950Packets.SCENE_SIZE >> 4;
                int originX = (loaded.getChunkX() - half) << 3, originY = (loaded.getChunkY() - half) << 3;
                return new WorldTile(originX + zoneX * 8 + offX, originY + zoneY * 8 + offY, plane);
            }
        }
        return null;
    }

    static boolean contains(byte[] haystack, byte[] needle) {
        outer:
        for (int i = 0; i + needle.length <= haystack.length; i++) {
            for (int j = 0; j < needle.length; j++) if (haystack[i + j] != needle[j]) continue outer;
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ helpers (framework types only)

    static void prepare(Player p) {
        Native950BKalphiteQueenAcceptance.prepare(p);
        Native950KingBlackDragonAcceptance.level(p, Skills.NECROMANCY, 99);
        Native950KingBlackDragonAcceptance.level(p, Skills.PRAYER, 99);
        p.setHitpoints(p.getMaxHitpoints());
    }

    static int heal(Player p) { p.setHitpoints(p.getMaxHitpoints()); return p.getHitpoints(); }

    static String describe() { return module == null ? "no module" : module.describe(a.player); }

    static int step() {
        Matcher m = Pattern.compile("step (\\d+)").matcher(describe());
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    static NPC hermod() {
        Native950BossInstances.Session s = Native950BossInstances.of(a.player);
        if (s == null || s.battle() == null || s.battle().closed()) return null;
        for (NPC n : s.battle().npcs()) if (n.getId() == HERMOD && !n.isDead() && !n.hasFinished()) return n;
        return null;
    }

    static List<NPC> phantoms() {
        List<NPC> out = new ArrayList<NPC>();
        Native950BossInstances.Session s = Native950BossInstances.of(a.player);
        if (s != null && s.battle() != null) for (NPC n : s.battle().npcs()) if (n.getId() == PHANTOM && !n.isDead()) out.add(n);
        return out;
    }

    static void reply(int iface, int component) {
        io.netty.buffer.ByteBuf buf = io.netty.buffer.Unpooled.buffer(6);
        buf.writeInt((iface << 16) | component); buf.writeByte(255); buf.writeByte(127);
        a.send(101, buf);
    }

    static void tick(int n) { for (int i = 0; i < n; i++) tick1(); }
}
