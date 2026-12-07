package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Before/after wire probe for #11: lands one pinned-maximum hit from each named NPC on a
 * Constitution-99 native player and decodes the displayed life points from the PLAYER_INFO tail
 * with a reader transcribed from the client-derived layout. Uses only APIs present at e92f813 so
 * the same source runs against the baseline and the fixed tree.
 */
public class MaxHitWireProbe {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        final int[] ids = new int[args.length - 1];
        for (int i = 1; i < args.length; i++) ids[i - 1] = Integer.parseInt(args[i]);
        Native950World.getInstance().execute(() -> { for (int id : ids) probe(id); return null; }).get(300, TimeUnit.SECONDS);
    }
    static void probe(int id) {
        World.getRegion(12850, true);
        Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(id);
        if (profile == null) { System.out.println("PROBE " + id + " refused: " + Native950NpcCombatCatalog.inspectRunningCache(id).reason); return; }
        WorldTile home = null;
        for (int x = 3252; x <= 3262 && home == null; x++) for (int y = 3230; y <= 3244 && home == null; y++) {
            WorldTile tile = new WorldTile(x, y, 0);
            if (Native950MeleeReach.clearFootprint(tile, profile.size) && !Native950MeleeReach.contactTiles(tile, profile.size).isEmpty()) home = tile;
        }
        int[] incoming = {9, 5, 0, 2}, outgoing = {59, 55, 50, 52};
        Native950Isaac cipher = new Native950Isaac(outgoing);
        Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        EmbeddedChannel channel = new EmbeddedChannel(transport);
        Native950EntityFrames frames = new Native950EntityFrames();
        Native950NpcViewport view = new Native950NpcViewport();
        Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread(), new Native950MeleeCombat.Rolls() {
            public boolean accurate(long a, long d) { return true; } public int damage(int maximum) { return maximum; } public double unit() { return 1.0; }
        });
        NPC npc = NPC.createNative950Diagnostic(id, home);
        World.addNative950Npc(npc); World.updateEntityRegion(npc); combat.register(npc);
        WorldTile start = Native950MeleeReach.contactTiles(home, profile.size).get(0);
        Player player = Player.createNative950("wire-" + id, start, channel);
        player.setActive(true); player.setRunning(true); player.setXpLocked(true);
        Native950World.installVarpSink(player); World.addNative950Player(player, 1); World.updateEntityRegion(player);
        player.loadMapRegions(); player.setClientHasLoadedMapRegion();
        player.getCombatDefinitions().setAutoRetaliate(false);
        player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1307, 1));
        player.getSkills().setXpWithoutRefresh(Skills.HITPOINTS, Skills.getXPForLevel(Skills.HITPOINTS, 99));
        player.getSkills().setLevelWithoutRefresh(Skills.HITPOINTS, 99);
        player.getAppearence().generateAppearenceData();
        combat.attach(player); player.setHitpoints(player.getMaxHitpoints());
        try {
            Native950World.SceneConfig scene = new Native950World.SceneConfig(start.getX(), start.getY(), 0, 1, 7, 0, 0, 0);
            for (Native950Packets.Packet packet : frames.admit(player, scene, Collections.singletonList(player))) channel.write(packet);
            view.synchronize(player, channel, 7, false, Collections.singletonList(npc)); drain(channel, cipher, null);
            String refusal = combat.attack(player, npc);
            if (refusal != null) { System.out.println("PROBE " + id + " attack refused: " + refusal); return; }
            Hit landed = null; int preX = 0, preY = 0;
            for (int tick = 0; tick < 12 && landed == null; tick++) {
                player.resetMasks(); npc.resetMasks(); preX = player.getX(); preY = player.getY();
                combat.beforeMovement(); player.processMovement(); npc.processNative950Movement(); combat.afterMovement();
                for (Hit hit : player.getNextHits()) if (hit.getSource() == npc && hit.getDamage() > 0) landed = hit;
            }
            if (landed == null) { System.out.println("PROBE " + id + " no hit landed"); return; }
            List<Player> players = Collections.singletonList(player);
            frames.beginFrames(players);
            frames.encode(new Native950Frames.Frame(player, channel, players, Collections.singletonList(npc), null, false, 7, preX, preY, 0));
            view.synchronize(player, channel, 7, false, Collections.singletonList(npc));
            channel.write(Native950Packets.tickEnd());
            List<byte[]> playerInfo = new ArrayList<byte[]>(); drain(channel, cipher, playerInfo);
            byte[] body = playerInfo.get(playerInfo.size() - 1);
            // Transcribed victim hit block: [1+128][smart type 0][smart damage][smart delay 0][-1 bars]... where a
            // smart is one byte below 0x80, else big-endian u16 with bit 15 set. Scan the frame for it.
            int displayed = landed.getDamage() * 10;
            java.io.ByteArrayOutputStream pattern = new java.io.ByteArrayOutputStream();
            pattern.write(129); pattern.write(0);
            if (displayed < 0x80) pattern.write(displayed); else { pattern.write(((displayed | 0x8000) >>> 8) & 255); pattern.write(displayed & 255); }
            pattern.write(0); pattern.write(255);
            byte[] needle = pattern.toByteArray(); int at = -1;
            for (int i = 0; i + needle.length <= body.length && at < 0; i++) { boolean same = true; for (int j = 0; j < needle.length && same; j++) same = body[i + j] == needle[j]; if (same) at = i; }
            int requested = com.rs.game.player.combat.rs2.Rs2CombatFormula.scaleDamageForValthyron(profile.maxHit / 10);
            System.out.println("PROBE " + id + " " + profile.name + ": profile.maxHit=" + profile.maxHit + " (engine units as the loop reads it)"
                    + " classicRollRequested=" + requested + " engineHit=" + landed.getDamage() + " wireDisplayedLP=" + displayed
                    + (at >= 0 ? " found in PLAYER_INFO at offset " + at : " NOT found in PLAYER_INFO") + " playerHP=" + player.getHitpoints() + "/" + player.getMaxHitpoints()
                    + (player.getHitpoints() == 0 ? " (capped at the player's entire life; requested " + requested * 10 + " LP)" : ""));
        } finally {
            combat.detach(player); combat.clear(); frames.release(player); view.close();
            World.removeNative950Player(player); World.removeNative950Npc(npc); channel.finishAndReleaseAll();
        }
    }
    static void drain(EmbeddedChannel channel, Native950Isaac cipher, List<byte[]> playerInfo) {
        channel.flush(); channel.runPendingTasks(); Object message;
        while ((message = channel.readOutbound()) != null) try {
            ByteBuf bytes = (ByteBuf) message;
            while (bytes.isReadable()) {
                int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                ServerPacket kind = null; for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                if (kind == null) throw new AssertionError("Unknown opcode " + opcode);
                int length = kind.size(); if (length == -1) length = bytes.readUnsignedByte(); else if (length == -2) length = bytes.readUnsignedShort();
                byte[] body = new byte[length]; bytes.readBytes(body);
                if (playerInfo != null && kind == ServerPacket.PLAYER_INFO) playerInfo.add(body);
            }
        } finally { ReferenceCountUtil.release(message); }
    }
}
