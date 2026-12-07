package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.channel.embedded.EmbeddedChannel;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.charset.Charset;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** 24 Sep live failure: ";;nxt quest" through the real command handler with every landed quest module registered. */
public final class QuestListCommandProbe {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        System.setProperty(Native950DevelopmentCommands.PROPERTY, "true");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            EmbeddedChannel channel = new EmbeddedChannel() {
                @Override protected SocketAddress remoteAddress0() { return new InetSocketAddress("127.0.0.1", 43650); }
            };
            Player p = Player.createNative950("devcmd-probe", new WorldTile(3222, 3218, 0), channel);
            p.setActive(true);
            int registered = Native950QuestRegistry.implementedKeys().size();
            for (String command : new String[]{";;nxt quest", ";;nxt quest nosuchquest", ";;nxt quest 9", ";;nxt quest 84 status"}) {
                Native950DevelopmentCommands.handle(p, channel, command); channel.flush();
                StringBuilder text = new StringBuilder(); int frames = 0;
                Object o;
                while ((o = channel.readOutbound()) != null) {
                    if (!(o instanceof Native950Packets.Packet)) continue;
                    Native950Packets.Packet packet = (Native950Packets.Packet) o;
                    if (packet.type() != ServerPacket.MESSAGE_GAME) continue;
                    byte[] b = packet.payload(); frames++;
                    if (b.length > 255) throw new AssertionError("frame too long " + b.length);
                    text.append(new String(b, 6, b.length - 7, Charset.forName("windows-1252"))).append(" | ");
                }
                if (frames == 0) throw new AssertionError("no reply for " + command);
                if (text.toString().contains("command failed")) throw new AssertionError(text.toString());
                System.out.println(command + " -> " + frames + " line(s): " + text);
                if (command.equals(";;nxt quest"))
                    for (int key : Native950QuestRegistry.implementedKeys())
                        if (!text.toString().contains(" " + key + "=")) throw new AssertionError("key " + key + " missing from the list");
            }
            System.out.println("PASS quest list command: " + registered + " registered quests listed across chat lines, every frame within 255 bytes");
            return null;
        }).get(120, TimeUnit.SECONDS);
        System.exit(0);
    }
}
