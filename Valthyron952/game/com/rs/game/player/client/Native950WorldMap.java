package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.security.MessageDigest;

/** Local world-map adapter. The cache owns pan, zoom, legend and search controls. */
public final class Native950WorldMap {
    public static final String PROPERTY = "valthyron952.worldMap";
    private static final int VIEWPORT_HOST = 32;
    private static final int CONTROLS_HOST = 38;
    private static volatile boolean verified;
    private final Player player;
    private final Channel channel;
    private final Runnable verifier;
    private boolean open;

    Native950WorldMap(Player player, Channel channel) {
        this(player, channel, Native950WorldMap::verify);
    }

    /** Cache verification is injectable only for isolated package-level state tests. */
    Native950WorldMap(Player player, Channel channel, Runnable verifier) {
        this.player = player;
        this.channel = channel;
        this.verifier = java.util.Objects.requireNonNull(verifier, "verifier");
        player.getInterfaceManager().setNative950WorldMap(this);
    }

    /** Shared gameplay cleanup must distinguish the map from the scene at 1477:31. */
    public boolean isOpen() { return open; }

    static boolean isOpenRequest(Native950Actions.InterfaceAction action) {
        return Boolean.parseBoolean(System.getProperty(PROPERTY, "false"))
                && action.interfaceId() == 1465 && action.componentId() == 11 && action.option() == 1;
    }

    boolean handle(Native950Actions.InterfaceAction action) {
        if (isOpenRequest(action)) { open(); return true; }
        if (open && action.interfaceId() == 1422 && action.componentId() == 112 && action.option() == 1) {
            close();
            return true;
        }
        // Unknown controls keep their existing unmatched-pair counter. Some have
        // client hooks, while others need server behavior that is not ported yet.
        return false;
    }

    private void open() {
        if (open) return;
        verifier.run(); // Nothing mutates until the selected cache agrees with the observed files.
        player.resetWalkSteps();
        player.setRouteEvent(null);
        channel.write(Native950Packets.varcLarge(622, player.getTileHash()));
        channel.write(Native950Packets.varcLarge(674, player.getTileHash()));
        // Both map layers must be siblings inside the game-view container.
        // An attachment on 30 covers its static children, including the map's
        // native input-hook layer 37. Leave 30 unattached while the map is open.
        channel.write(Native950Packets.closeSub(1477, 31));
        channel.write(Native950Packets.openSub(1477, VIEWPORT_HOST, 1421, true));
        // Cache script 343 installs wheel and gesture hooks on 37. Keep both
        // attachments permanent/walkable; close() explicitly retires the pair.
        channel.write(Native950Packets.openSub(1477, CONTROLS_HOST, 1422, true));
        player.getInterfaceManager().unregisterNativeOpen(1482);
        player.getInterfaceManager().registerNativeOpen(1421, 1477, VIEWPORT_HOST);
        player.getInterfaceManager().registerNativeOpen(1422, 1477, CONTROLS_HOST);
        open = true;
        System.out.println("[Valthyron952] World map opened for player " + player.getIndex());
    }

    public void close() {
        if (!open) return;
        open = false;
        // The cache's close script restores its HUD flags and removes map input hooks.
        // Any resulting CLOSE_MODAL notification is harmless: state is already closed.
        channel.write(Native950Packets.runClientScript(1898));
        channel.write(Native950Packets.closeSub(1477, CONTROLS_HOST));
        channel.write(Native950Packets.closeSub(1477, VIEWPORT_HOST));
        channel.write(Native950Packets.openSub(1477, 31, 1482, true));
        player.getInterfaceManager().unregisterNativeOpen(1422);
        player.getInterfaceManager().unregisterNativeOpen(1421);
        player.getInterfaceManager().registerNativeOpen(1482, 1477, 31);
        System.out.println("[Valthyron952] World map closed for player " + player.getIndex());
    }

    public static synchronized void verify() {
        if (verified) return;
        if (!Cache.isFlatReadOnly()) throw new IllegalStateException("World map requires the paired flat cache");
        pin(22, 664, 27, "b3f8f050eda8924b756f1f96ab5ed989ef5483ad672c829dc934e21bd1d87866"); // Game View struct 21275.
        pin(3, 1421, 0, "ea9359e9a148f967d2b52c37c0fba5d5b775c67ce7b2138e0c03cd41bfa9ac9f");
        pin(3, 1422, 0, "8d5a306ca26df6419a289cf5d20e3eeb9ab4b8098cff37b89f4cd6905f974dae");
        pin(3, 1422, 112, "5cb7cc13b56f615ae50ac2dde0c984f7cfcdc5041a562ae51c50e58da43cce4b");
        pin(3, 1477, 28, "af6e31a36e133311dfedb970fe23c023efd8635d947d0541f9619c16e866c838");
        pin(3, 1477, 29, "10bfabe94ab85a4f4c00a77955f1c14c56bdf930a3cf61952cc5747a2edb60f9");
        pin(3, 1477, 31, "95548b496c52f2b5a01512d7ffa580d892d0d6759b12f0db62494f14e5dc25c5");
        pin(3, 1477, 32, "5070f781eea67a780bf0ab682a3e74f8f7f61ca3d2c66d96b2b32549f6f9bb5f");
        pin(3, 1477, 38, "53699d5e95a70c77373539c32cf7c27af99bb00b4af0065d1e956f1b557d0477");
        pin(3, 1465, 11, "7c8b227a1ebffc100be5728550972ce77a1add8401f97c63e43b13fa4eb3c45b");
        pin(12, 1369, 0, "e1c0b53b0440ba091353b7493da473f2134d25147ee193d0a3431a9ca0a8bb9b");
        pin(12, 343, 0, "235a15b0ba86ad1aac7eafd288a951daab6a2bafef8893442723943b81ec20a2");
        pin(12, 10420, 0, "11bf251ddafddb3ffa2eca9f8cf339d6462d76a3e2a22d68f0dfe41d7d5ece3b");
        pin(12, 1898, 0, "e5693b5a1011773bc876408008699ce2c9d8a4e5ed630173ffe6e3112197b44e");
        pin(12, 8105, 0, "f1cf5757548ce7a7c19baeda48088f28f3b5fcd3d1eae3933f9acfa00de8fd0b");
        verified = true;
    }

    private static void pin(int index, int group, int file, String expected) {
        try {
            byte[] data = Cache.STORE.getIndexes()[index].getFile(group, file);
            if (data == null) throw new IllegalStateException("Missing map file " + index + "/" + group + "/" + file);
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(data);
            StringBuilder actual = new StringBuilder();
            for (byte b : digest) actual.append(String.format("%02x", b & 255));
            NativeCacheVerification.requireBinding("World-map",
                    index + "/" + group + "/" + file, expected, actual.toString());
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }
}
