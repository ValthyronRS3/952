package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH sanctum: Kezalam, the Wanderer and the Sanctum of Rebirth hub - authenticity acceptance (real encrypted session,
 * real ticks, boss RNG pinned). Music: wiki "Sanctum of Rebirth" rev 37184986 (location music The Sanctum of Rebirth),
 * "Kezalam the Wanderer" rev 36628172 (track 1592, index-40 archive 82882 from the 950 music table); lines:
 * Transcript:Kezalam, the Wanderer rev 36477222. Reads only state master also has: every scenario fails by name there.
 */
public final class Native950BKezalamAuthenticityAcceptance {
    static int checks;
    static final Map<String, String> FAILED = new LinkedHashMap<String, String>();
    static void check(boolean v, String why) { if (!v) throw new AssertionError(why); System.out.println("ok " + (++checks) + " " + why); }
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    interface Body { void run() throws Exception; }
    static void scenario(String name, Body body) {
        System.out.println("== scenario: " + name);
        try { body.run(); System.out.println("ok scenario: " + name); }
        catch (Throwable t) { t.printStackTrace(System.out); FAILED.put(name, String.valueOf(t)); System.out.println("FAIL scenario: " + name + " -> " + t); }
        finally { try { leave(); } catch (Throwable ignored) { } }
    }
    static final int HP = 50000;
    static void safe(int n) { for (int i = 0; i < n; i++) { a.player.setHitpoints(HP); tick(1); } }
    /** MUSIC frames (950 native 107: the index-40 archive as a plain big-endian int first) written since frame {@code from}. */
    static List<Integer> music(int from) {
        List<Integer> out = new ArrayList<Integer>();
        for (int f = from; f < a.frames.size(); f++) {
            Native950BossSeamAcceptance.Frame frame = a.frames.get(f);
            if (frame.kind == ServerPacket.MUSIC && frame.body.length >= 4)
                out.add(((frame.body[0] & 255) << 24) | ((frame.body[1] & 255) << 16) | ((frame.body[2] & 255) << 8) | (frame.body[3] & 255));
        }
        return out;
    }
    /** A headbar in an NPC_INFO hit block since frame {@code from}: {bars=1, id, cycle 0, delay 0, fill+128, no size}; fill -1 = any. */
    static boolean headbar(int from, int bar, int fill) {
        for (int f = from; f < a.frames.size(); f++) {
            Native950BossSeamAcceptance.Frame frame = a.frames.get(f);
            if (frame.kind != ServerPacket.NPC_INFO) continue;
            byte[] b = frame.body;
            for (int i = 0; i + 5 < b.length; i++)
                if (b[i] == 1 && b[i + 1] == (byte) bar && b[i + 2] == 0 && b[i + 3] == 0 && b[i + 5] == 0 && (fill < 0 || b[i + 4] == (byte) (fill + 128))) return true;
        }
        return false;
    }
    static void reply(int component) {
        io.netty.buffer.ByteBuf b = io.netty.buffer.Unpooled.buffer(6);
        b.writeInt((1188 << 16) | component); b.writeByte(255); b.writeByte(127); a.send(101, b);
    }

    static Native950World world;
    static Native950BossSeamAcceptance.Client a;
    static final WorldTile ENTRANCE = new WorldTile(1007, 9632, 0), HUB_EXIT = new WorldTile(1009, 9631, 0);

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(java.nio.file.Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.9));
            world = Native950World.getInstance();
            world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-kezalam-auth-"));
            world.execute(() -> { run(store); return null; }).get(900, TimeUnit.SECONDS);
            if (!FAILED.isEmpty()) { System.out.println("FAIL Native950BKezalamAuthenticityAcceptance: " + FAILED.size() + " scenario(s) " + FAILED.keySet()); System.exit(1); }
            System.out.println("PASS Native950BKezalamAuthenticityAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static void run(Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        world.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(world, "kezauth", 1, new int[]{83, 89, 97, 101}, new WorldTile(1010, 9630, 0), content, store, bank);
        for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(a.player, skill, 99);
        a.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1381));
        a.player.getAppearence().generateAppearenceData();
        a.player.getCombatDefinitions().setAutoRetaliate(false);

        scenario("the Sanctum plaza plays The Sanctum of Rebirth", () -> {
            a.move(new WorldTile(3222, 3218, 0)); safe(3);
            int mark = a.frames.size();
            a.move(HUB_EXIT); safe(3);
            check(music(mark).contains(83051), "arriving at the Sanctum's plaza starts The Sanctum of Rebirth (archive 83051): " + music(mark));
        });

        scenario("Kezalam's area plays Kezalam the Wanderer; her yells reach the chatbox as the transcript gives them", () -> {
            Native950BKezalamEncounter e = enterAndStart();
            check(Native950Session.musicRegionId(a.player) == 21783 && music(0).contains(82882), "Kezalam's arena (source region 21783) plays Kezalam the Wanderer (archive 82882): " + music(0));
            check(a.said("<col=458391>Kezalam, the Wanderer</col><col=99FF99>: Dhaaarken</col>"), "the opening scattered blast's yell: name #458391, line #99FF99");
            check(headbar(0, 7, -1), "her adrenaline bar (headbar 7) is drawn above her");
        });

        scenario("a Divine Protection revive: buff bars, no invented chat line", () -> {
            Native950BKezalamEncounter e = enterAndStart();
            e.next = Long.MAX_VALUE;
            a.clearSaid();
            a.player.setHitpoints(10);
            e.fight.hit(a.player, Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("test lethal").hardness(Native950BossAttack.Hardness.HARD).range(20000, 20000).build());
            safe(1);
            check(!a.player.isDead() && Native950BuffBar.shown(a.player, 50064) >= 0, "the revive shows Recently Resurrected (50064)");
            check(!a.said("Divine Protection resurrects you"), "no chat line on the revive (the wiki has only first-time pop-ups)");
        });

        scenario("Unstable Scarabs charge on blue bars (headbar 49)", () -> {
            Native950BKezalamEncounter e = enterAndStart();
            e.next = Long.MAX_VALUE;
            Native950BossInstances.Session s = Native950BossInstances.of(a.player);
            WorldTile north = s.instance().tileOf(Native950BKezalam.OBELISK_NORTH);
            a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(north.getX(), north.getY() - 3, north.getPlane())));
            int mark = a.frames.size();
            e.scarabs();
            safe(5);
            check(!e.scarabs.isEmpty() && headbar(mark, 49, -1), "2 ticks after spawning the scarabs charge a blue bar (headbar 49)");
        });

        scenario("Moonstone Prison: a blue bar fills above the player over 3 ticks before the trap", () -> {
            Native950BKezalamEncounter e = enterAndStart();
            e.next = Long.MAX_VALUE;
            int mark = a.frames.size();
            e.prison();
            safe(4);
            check(playerBar(mark, 49, 85) && playerBar(mark, 49, 170) && playerBar(mark, 49, 255), "the blue charge headbar 49 over the player fills a third per tick (85, 170, 255)");
        });

        scenario("the siphon's 40-tick obelisk timer temporarily replaces her life points on the HUD", () -> {
            Native950BKezalamEncounter e = enterAndStart();
            e.next = Long.MAX_VALUE;
            e.startSiphon(Native950BossClock.now());
            safe(2);
            Integer cur = Native950BossHud.sentVarbit(a.player, 53295), max = Native950BossHud.sentVarbit(a.player, 53296);
            check(e.siphoning && max != null && max == 40 && cur != null && cur > 0 && cur <= 40, "while she siphons the HUD's second bar (53295/53296, drawn instead of her life points) holds the 40-tick timer (" + secondBar() + ")");
            safe(5);
            Integer later = Native950BossHud.sentVarbit(a.player, 53295);
            check(later != null && later < cur && later > 0, "the timer runs down (" + cur + " -> " + later + ")");
            e.obeliskDestroyed(0);
            safe(2);
            Integer gone = Native950BossHud.sentVarbit(a.player, 53296);
            check(!e.siphoning && (gone == null || gone == 0), "an obelisk falls: the life points come back (" + secondBar() + ")");
        });
    }

    /** A player headbar entry in PLAYER_INFO since frame {@code from}: smart id, cycle 0, delay 0, u8(-fill), no size (u8 0). */
    static boolean playerBar(int from, int bar, int fill) {
        for (int f = from; f < a.frames.size(); f++) {
            Native950BossSeamAcceptance.Frame frame = a.frames.get(f);
            if (frame.kind != ServerPacket.PLAYER_INFO) continue;
            byte[] b = frame.body;
            for (int i = 0; i + 4 < b.length; i++)
                if (b[i] == (byte) bar && b[i + 1] == 0 && b[i + 2] == 0 && b[i + 3] == (byte) (256 - fill) && b[i + 4] == 0) return true;
        }
        return false;
    }

    /** The second HUD bar values this client was sent (varbits 53295/53296), "cur/max", or "none". */
    static String secondBar() { return Native950BossHud.sentVarbit(a.player, 53295) + "/" + Native950BossHud.sentVarbit(a.player, 53296); }

    /** The entrance's "Start a normal mode run.", the Ledge, Kezalam engaged (the opening is the scattered blast). */
    static Native950BKezalamEncounter enterAndStart() {
        a.move(HUB_EXIT); safe(2);
        a.object(Native950BossSeamAcceptance.objectAt(130744, ENTRANCE), 1, 130744); safe(3);
        reply(8); safe(5);
        Native950BossInstances.Session s = Native950BossInstances.of(a.player);
        check(s != null && "kezalam".equals(s.key()), "the entrance starts a run on the platform above Kezalam's arena");
        WorldObject ledge = Native950BossSeamAcceptance.objectAt(130673, s.instance().tileOf(Native950BKezalam.LEDGE_TILE));
        a.clearSaid();
        a.object(ledge, 1, 130673);
        WorldTile landing = s.instance().tileOf(Native950BKezalam.LANDING);
        for (int i = 0; i < 10 && !a.player.matches(landing); i++) safe(1);
        check(a.player.matches(landing), "Jump down lands in the arena");
        safe(2);
        Native950BKezalamEncounter e = ((Native950BKezalam) Native950BossRegistry.module("kezalam")).encounter(a.player);
        NPC k = null; for (NPC n : s.battle().npcs()) if (n.getId() == Native950BKezalam.KEZALAM) k = n;
        a.npc(k, 2);
        for (int i = 0; i < 25 && !"Dhaaarken".equals(e.lastYell); i++) safe(1);
        check(e.started && "Dhaaarken".equals(e.lastYell), "Kezalam opens with the scattered blast");
        world.nativeCombat().stop(a.player);
        return e;
    }
    static void leave() {
        if (a == null || Native950BossInstances.of(a.player) == null) return;
        Native950BossInstances.leave(a.player);
        safe(3);
        // the outside chest must be searched before the next run (the plaza's chest)
        Native950BKezalamSanctum.setFlag(a.player, Native950BKezalamSanctum.FLAG_OUTSIDE_PENDING, false);
        Native950BKezalamSanctum.setRun(a.player, 0, 0);   // each scenario starts a fresh run
    }
}
