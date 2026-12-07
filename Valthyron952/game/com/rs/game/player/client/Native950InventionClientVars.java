package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

/**
 * BIG8P2 invention: the player variables the 950 client's Invention screens read, kept in step with the server.
 *
 * <ul>
 * <li>Stored material counts: client script 12054 switches on the material's DB id (table 4 column 0) and reads one
 * varp per material ({@link #MATERIAL_VARPS}). The Materials screen (1709), the gizmo board's material list (1712)
 * and its "enough materials" check (12191) all read these.</li>
 * <li>Discovered blueprints: client script 12059 reads bit {@code id % 32} of varp {@link #BLUEPRINT_VARPS}[id / 32]
 * (the cache's own error text names them {@code %invent_blueprint_unlocked_X}). The gizmo board hides materials whose
 * blueprint is not discovered (12057), and the Discovery screen lists blueprints through the same bits.</li>
 * </ul>
 * Only changed values are sent; the per-session copy lives in the player's temporary attributes keyed by channel.
 */
public final class Native950InventionClientVars {
    /** Material DB id -> varp, transcribed from client script 12054's switch table (pinned "vars.12.12054.0"). */
    static final int[] MATERIAL_VARPS = {
            1, 5997, 2, 5998, 3, 5999, 4, 6000, 5, 6001, 6, 6002, 7, 6003, 8, 6004, 9, 6005, 10, 6006, 11, 6007, 12, 6008,
            13, 6009, 14, 6010, 15, 6011, 16, 6012, 17, 6013, 18, 6014, 19, 6015, 20, 6016, 21, 6017, 22, 6018, 23, 6019,
            100, 6020, 101, 6021, 102, 6022, 103, 6023, 104, 6024, 105, 6025, 106, 6064, 107, 6065, 108, 6026, 109, 6027,
            110, 6028, 111, 6029, 112, 6030, 113, 6031, 114, 6032, 115, 6033, 116, 6034, 117, 6035, 118, 6036, 119, 6037,
            120, 6038, 121, 6039, 122, 6040, 123, 6041, 125, 6042, 126, 6043, 127, 6044, 128, 6045, 131, 6046, 132, 6047,
            145, 6062, 129, 6048, 124, 6049, 130, 6050, 133, 6051, 134, 6052, 135, 6053, 136, 6054, 137, 6055, 138, 6056,
            139, 6057, 140, 6058, 142, 6059, 143, 6060, 144, 6061, 146, 6063, 141, 6066, 147, 6215, 148, 6216, 149, 6217,
            150, 6218, 151, 6508, 152, 6509, 153, 9400, 154, 9401, 155, 9402, 156, 9403, 157, 12213, 158, 12214, 159, 12683};
    /** Blueprint id / 32 -> bitset varp, client script 12059 (pinned "vars.12.12059.0"). */
    static final int[] BLUEPRINT_VARPS = {5981, 5982, 5983, 6633, 7249, 12212};
    private static final String KEY = "native950.invention.clientVars";

    private final Channel channel;
    private final int[] materials = new int[Native950Invention.MATERIAL_SLOTS];
    private final boolean[] materialSent = new boolean[Native950Invention.MATERIAL_SLOTS];
    private final int[] blueprints = new int[BLUEPRINT_VARPS.length];
    private final boolean[] blueprintSent = new boolean[BLUEPRINT_VARPS.length];

    private Native950InventionClientVars(Channel channel) { this.channel = channel; }

    /** The varp that carries this material index's stored count, or -1. */
    public static int materialVarp(int materialIndex) {
        Native950InventionPerkData.MaterialDef d = Native950InventionPerkData.material(materialIndex);
        if (d == null) return -1;
        for (int i = 0; i < MATERIAL_VARPS.length; i += 2) if (MATERIAL_VARPS[i] == d.id) return MATERIAL_VARPS[i + 1];
        return -1;
    }

    /** The six bitset words the client reads for discovered blueprints (bit = blueprint id % 32). */
    public static int[] blueprintWords(Player p) {
        int[] words = new int[BLUEPRINT_VARPS.length];
        boolean[] done = Native950InventionDiscovery.discovered(p);
        for (int i = 0; i < done.length; i++) {
            if (!done[i]) continue;
            Native950InventionBlueprints.Blueprint b = Native950InventionBlueprints.byIndex(i);
            if (b == null || b.id < 0 || b.id / 32 >= words.length) continue;
            words[b.id / 32] |= 1 << (b.id % 32);
        }
        return words;
    }

    /** Send every changed Invention varp to this player's live channel now (safe to call every tick). */
    public static void sync(Player p) {
        if (p == null || !p.isNative950() || Cache.STORE == null || !Cache.isFlatReadOnly()) return;
        Channel channel = p.getRealChannel();
        if (channel == null || !channel.isActive()) return;
        Object v = p.getTemporaryAttributtes().get(KEY);
        Native950InventionClientVars state = v instanceof Native950InventionClientVars && ((Native950InventionClientVars) v).channel == channel
                ? (Native950InventionClientVars) v : null;
        if (state == null) {
            Native950InventionUiPins.verify("vars");
            state = new Native950InventionClientVars(channel);
            p.getTemporaryAttributtes().put(KEY, state);
        }
        state.publish(p);
        Native950InventionGuild.publish(p);
        Native950InventionSiphonUi.sync(p);
    }

    private void publish(Player p) {
        int[] stock = Native950Invention.materials(p);
        int count = Native950InventionPerkData.materials().size();
        for (int i = 0; i < count && i < stock.length; i++) {
            if (materialSent[i] && materials[i] == stock[i]) continue;
            int varp = materialVarp(i);
            if (varp < 0) continue;
            // An unsent zero is the client's default: only a real count (or a change back to zero) is written.
            if (!materialSent[i] && stock[i] == 0) { materialSent[i] = true; materials[i] = 0; continue; }
            channel.write(Native950Packets.varp(varp, stock[i]));
            materials[i] = stock[i];
            materialSent[i] = true;
        }
        int[] words = blueprintWords(p);
        for (int i = 0; i < words.length; i++) {
            if (blueprintSent[i] && blueprints[i] == words[i]) continue;
            // A zero still has to be written once. Login used to mark projects discovered, and
            // skipping the default left Discover on "You can't think of anything new".
            channel.write(Native950Packets.varp(BLUEPRINT_VARPS[i], words[i]));
            blueprints[i] = words[i];
            blueprintSent[i] = true;
        }
    }
}
