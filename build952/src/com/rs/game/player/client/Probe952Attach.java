package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.network.modern.Native950Isaac;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.CompletableFuture;

/** Attaches one player to the world without a client, to find what still refuses on this cache. */
public final class Probe952Attach {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950ItemCatalog items = new Native950ItemCatalog(Arrays.asList(
                new Native950ItemCatalog.Entry(995, "Coins", true, new String[] {"Add to pouch"}),
                new Native950ItemCatalog.Entry(1511, "Logs", false, new String[] {"Craft"}),
                new Native950ItemCatalog.Entry(315, "Shrimps", false, new String[] {"Eat"})));
        int[] deposits = new int[11], withdrawals = new int[11];
        deposits[1] = withdrawals[1] = 1;
        Native950Content content = new Native950Content(items, new Native950Content.BankUi(517, 201, 15, 317, 39,
                deposits, withdrawals, Collections.emptyList(), Collections.emptyList()));
        Native950World world = Native950World.getInstance();
        EmbeddedChannel channel = new EmbeddedChannel();
        Native950Isaac incoming = new Native950Isaac(new int[] {947, 3, 2026, 517});
        Native950Isaac outgoing = new Native950Isaac(new int[] {997, 53, 2076, 567});
        Native950World.SceneConfig scene = new Native950World.SceneConfig(3222, 3222, 0, 1, 7, 0, 0, 0);
        // Optional: <profiles dir> <username> replays a real saved profile (use a COPY of the directory).
        CompletableFuture<Native950Session> attached = args.length > 2
                ? world.attachTutorialAccounts(channel, args[2], incoming, outgoing, new byte[] {0}, scene,
                        Collections.emptyList(), content, new Native950SaveStore(Paths.get(args[1])))
                : world.attach(channel, "probe952", incoming, outgoing, new byte[] {0}, scene, Collections.emptyList(), content);
        long deadline = System.currentTimeMillis() + 240000;
        while (!attached.isDone() && System.currentTimeMillis() < deadline) { channel.runPendingTasks(); Thread.sleep(20); }
        try {
            attached.get(1, java.util.concurrent.TimeUnit.SECONDS);
            for (int i = 0; i < 500; i++) { channel.runPendingTasks(); Thread.sleep(20); if (!channel.isActive()) { System.out.println("CHANNEL CLOSED after " + (i * 20) + " ms"); break; } }
            System.out.println("ATTACH OK outbound=" + channel.outboundMessages().size() + " active=" + channel.isActive());
        } catch (Throwable t) {
            Throwable c = t;
            while (c.getCause() != null && c instanceof java.util.concurrent.ExecutionException) c = c.getCause();
            System.out.println("ATTACH FAILED " + c);
            for (Throwable x = c; x != null; x = x.getCause()) {
                System.out.println(" cause: " + x);
                StackTraceElement[] st = x.getStackTrace();
                for (int i = 0; i < Math.min(14, st.length); i++) System.out.println("    at " + st[i]);
            }
        }
        System.exit(0);
    }
}