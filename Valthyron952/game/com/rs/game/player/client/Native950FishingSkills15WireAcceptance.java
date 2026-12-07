package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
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
 * SKILLS15 fishing, on the wire: one real session admitted by the world (Native950BossSeamAcceptance.Client, every input
 * encrypted, every frame decrypted from the world's own tick) proves the PLAYER_INFO update blocks carry the corrected
 * sequences - the crayfish cage's 10009 (not the lobster pot's 619) and the skillchompa throw 23793 - and that a Deep Sea
 * Fishing spot spawned by the hub module reaches NPC_INFO. Run: q_run fishing com.rs.game.player.client.Native950FishingSkills15WireAcceptance
 */
public final class Native950FishingSkills15WireAcceptance {
    static int checks;
    static void check(boolean ok, String what) { checks++; if (!ok) throw new AssertionError(what); }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true"); System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            Native950World w = Native950World.getInstance(); w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-fishing-wire-"));
            w.execute(() -> { run(w, store); return null; }).get(600, TimeUnit.SECONDS);
            System.out.println("PASS Native950FishingSkills15WireAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static void smart(ByteArrayOutputStream o, int v) { if (v == -1 || v < 0x7FFF) { int x = v == -1 ? 0x7FFF : v; o.write(x >>> 8 & 255); o.write(x & 255); return; } int x = v | 0x80000000; o.write(x >>> 24 & 255); o.write(x >>> 16 & 255); o.write(x >>> 8 & 255); o.write(x & 255); }
    static byte[] seqBlock(int seq) { ByteArrayOutputStream o = new ByteArrayOutputStream(); for (int i = 0; i < 4; i++) smart(o, seq); o.write(0); return o.toByteArray(); }
    static boolean contains(byte[] hay, byte[] needle) { outer: for (int i = 0; i + needle.length <= hay.length; i++) { for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer; return true; } return false; }
    static boolean any(List<Native950BossSeamAcceptance.Frame> fs, ServerPacket kind, byte[] needle) { for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == kind && contains(f.body, needle)) return true; return false; }

    static void level(com.rs.game.player.Player p, int skill, int level) { p.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level)); p.getSkills().setLevelWithoutRefresh(skill, level); }

    static List<Native950BossSeamAcceptance.Frame> fishFor(Native950BossSeamAcceptance.Client c, NPC spot, int option, int ticks) {
        int from = c.frames.size(), caught = c.player.getFishCaught();
        c.npc(spot, option);
        for (int t = 0; t < ticks && c.player.getFishCaught() == caught; t++) Native950BossSeamAcceptance.tick(1);
        Native950BossSeamAcceptance.tick(1);
        c.player.getActionManager().forceStop();
        return new ArrayList<>(c.frames.subList(from, c.frames.size()));
    }

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0)); w.addAuthoredNpc(bank, null, 0);
        WorldTile start = new WorldTile(3221, 3260, 0);
        Native950BossSeamAcceptance.Client c = new Native950BossSeamAcceptance.Client(w, "fishwire", 1, new int[]{31, 37, 41, 43}, start, content, store, bank);
        Native950BossSeamAcceptance.tick(2);
        level(c.player, Skills.FISHING, 99);
        for (int s = 0; s < 28; s++) c.player.getInventory().items.set(s, null);
        c.player.getInventory().items.set(0, new Item(13431, 1));
        c.player.getInventory().refresh();

        // Crayfish cage: 10009 on the wire, never 619.
        NPC cray = NPC.createNative950(6267, new WorldTile(start.getX() + 1, start.getY(), 0), 1);
        World.addNative950Npc(cray); World.updateEntityRegion(cray);
        Native950BossSeamAcceptance.tick(2);
        List<Native950BossSeamAcceptance.Frame> frames = fishFor(c, cray, 1, 30);
        check(c.player.getInventory().containsItem(13435, 1), "a crayfish was caught through the encrypted Cage option");
        check(any(frames, ServerPacket.PLAYER_INFO, seqBlock(10009)), "PLAYER_INFO carries sequence 10009 (crayfish cage)");
        check(!any(frames, ServerPacket.PLAYER_INFO, seqBlock(619)), "PLAYER_INFO no longer carries the lobster pot's 619 for crayfish");

        // Skillchompa: the throw sequence 23793 replaces the cage loop while a chompa is used.
        c.player.getInventory().items.set(1, new Item(31595, 3)); c.player.getInventory().refresh();
        frames = fishFor(c, cray, 1, 30);
        check(any(frames, ServerPacket.PLAYER_INFO, seqBlock(23793)), "PLAYER_INFO carries the skillchompa throw 23793");
        check(c.player.getInventory().getAmountOf(31595) < 3, "a chompa was spent");
        World.removeNative950Npc(cray);

        // A hub spot placed by the Deep Sea Fishing module is drawn (NPC_INFO grows by the spot).
        c.player.setNextWorldTile(new WorldTile(2135, 7106, 0)); Native950BossSeamAcceptance.tick(3);
        Native950BSysDeepSeaFishing module = new Native950BSysDeepSeaFishing();
        int placed = 0; for (int r : new int[]{8302, 8303, 8558, 8559}) placed += module.populateRegion(r);
        int npcFrames = 0, from = c.frames.size();
        Native950BossSeamAcceptance.tick(2);
        for (int i = from; i < c.frames.size(); i++) if (c.frames.get(i).kind == ServerPacket.NPC_INFO && c.frames.get(i).body.length > 8) npcFrames++;
        check(placed >= 30 && npcFrames > 0, "the hub's spots are placed (" + placed + ") and NPC_INFO carries additions near the rowboat");
        c.healthy("after fishing");
    }
}
