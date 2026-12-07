package com.rs.game.player.client;

import com.rs.network.protocol.modern950.Native950Packets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Admission policy only; durable island progress belongs to Native950TutorialIsland. */
final class Native950TutorialAdmission {
    static final int START_X = 3800, START_Y = 4259;
    private static final Object HUD = new Object();
    private Native950TutorialAdmission() { }
    private static final class Hud {
        final com.rs.game.player.Player player; final io.netty.channel.Channel channel;
        final Thread owner; final java.util.function.BooleanSupplier restore;
        Hud(com.rs.game.player.Player p, java.util.function.BooleanSupplier r) {
            player=p;channel=p.getRealChannel();owner=Thread.currentThread();restore=r;
        }
    }
    static Object bindHud(com.rs.game.player.Player p, java.util.function.BooleanSupplier restore) {
        Hud token=new Hud(p,restore);p.getTemporaryAttributtes().put(HUD,token);return token;
    }
    static void unbindHud(com.rs.game.player.Player p,Object token) {
        if(token!=null)p.getTemporaryAttributtes().remove(HUD,token);
    }
    static boolean restoreHud(com.rs.game.player.Player p) {
        Object value=p==null?null:p.getTemporaryAttributtes().get(HUD);
        if(!(value instanceof Hud))return false;Hud h=(Hud)value;
        return h.player==p&&h.owner==Thread.currentThread()&&p.getRealChannel()==h.channel
                &&h.channel!=null&&h.channel.isActive()&&h.restore.getAsBoolean();
    }
    /** Remove only the three exact ordinary-world assertions from the authenticated bootstrap.
     * No guessed tutorial values are substituted. Every other packet retains identity and order. */
    static List<Native950Packets.Packet> bootstrap(List<Native950Packets.Packet> original, boolean active) {
        if (!active) return original;
        Native950Packets.Packet[] completed = {
            Native950Packets.varbitSmall(39917, 98), Native950Packets.varbitSmall(49044, 100),
            Native950Packets.varbitSmall(60098, 1)
        };
        List<Native950Packets.Packet> result = new ArrayList<>();
        for (Native950Packets.Packet packet : original) {
            boolean remove = false;
            for (Native950Packets.Packet expected : completed)
                if (packet.type() == expected.type() && Arrays.equals(packet.payload(), expected.payload())) {
                    remove = true; break;
                }
            if (!remove) result.add(packet);
        }
        return result;
    }
}
