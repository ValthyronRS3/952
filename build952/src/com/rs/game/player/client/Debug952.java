package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.File;
import java.nio.file.Files;
import java.util.List;

/**
 * Development aid for the 952 port: sends the lines of temp/send952.txt to every online player when
 * the file changes, so a client script or var can be tried without a restart. Lines:
 *   script <id> [int | 'text_with_underscores' ...]    varbit <id> <value>    varp <id> <value>
 *   hide <interface> <component> <0|1>    open <parent> <component> <interface>    close <parent> <component>
 *   text <interface> <component> <words...>
 * Off unless -Dvalthyron952.debugSend=true (Start-950Server sets nothing; the default here is on for now).
 */
public final class Debug952 {
    private Debug952() { }
    private static boolean started;
    public static synchronized void start() {
        if (started || !Boolean.parseBoolean(System.getProperty("valthyron952.debugSend", "true"))) return;
        started = true;
        Thread t = new Thread(new Runnable() { public void run() { loop(); } }, "debug952-send");
        t.setDaemon(true); t.start();
    }
    private static void loop() {
        File f = new File(System.getProperty("valthyron952.debugSendFile", "temp/send952.txt")).getAbsoluteFile();
        System.out.println("[Valthyron952] debug send watches " + f); long seen = f.lastModified();
        while (true) {
            try {
                Thread.sleep(500);
                long m = f.lastModified();
                if (m == seen || !f.isFile()) continue;
                seen = m;
                List<String> lines = Files.readAllLines(f.toPath());
                for (Player p : World.getPlayers()) {
                    if (p == null || p.getRealChannel() == null) continue;
                    int n = 0;
                    for (String raw : lines) {
                        String line = raw.trim();
                        if (line.isEmpty() || line.startsWith("#")) continue;
                        Native950Packets.Packet packet = parse(line);
                        if (packet != null) { p.getRealChannel().write(packet); n++; }
                    }
                    p.getRealChannel().flush();
                    System.out.println("[Valthyron952] debug send: " + n + " packet(s) to " + p.getDisplayName());
                }
            } catch (Throwable e) {
                System.out.println("[Valthyron952] debug send failed: " + e);
            }
        }
    }
    private static Native950Packets.Packet parse(String line) {
        String[] a = line.split(" +");
        if (a[0].equals("script")) {
            Object[] args = new Object[a.length - 2];
            for (int i = 2; i < a.length; i++)
                args[i - 2] = a[i].charAt(0) == 39 ? (Object) a[i].substring(1).replace((char) 39, (char) 32).replace((char) 95, (char) 32).trim() : (Object) Integer.valueOf(Integer.parseInt(a[i]));
            return Native950Packets.runClientScript(Integer.parseInt(a[1]), args);
        }
        if (a[0].equals("varbit")) { int id = Integer.parseInt(a[1]), v = Integer.parseInt(a[2]);
            return v >= 0 && v < 256 ? Native950Packets.varbitSmall(id, v) : Native950Packets.varbitLarge(id, v); }
        if (a[0].equals("varp")) return Native950Packets.varp(Integer.parseInt(a[1]), Integer.parseInt(a[2]));
        if (a[0].equals("hide")) return Native950Packets.hideInterface(Integer.parseInt(a[1]), Integer.parseInt(a[2]), a[3].equals("1"));
        if (a[0].equals("open")) return Native950Packets.openSub(Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]), true);
        if (a[0].equals("close")) return Native950Packets.closeSub(Integer.parseInt(a[1]), Integer.parseInt(a[2]));
        if (a[0].equals("text")) return Native950Packets.interfaceText(Integer.parseInt(a[1]), Integer.parseInt(a[2]), line.split(" +", 4)[3]);
        return null;
    }
}
