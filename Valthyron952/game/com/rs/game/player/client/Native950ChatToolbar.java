package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

/**
 * Per-window chat toolbar under All Chat and the other chat windows.
 * Script 13534 reads these varbits locally. Login sends ResetClientVarcache, which
 * clears them, and the icon click does not tell the server. The saved grid is sent
 * again after that reset. It is not the global delivery filter.
 */
final class Native950ChatToolbar {
    static final int TAG = 244, VERSION = 1, WINDOWS = 8, CATEGORIES = 10, CELLS = WINDOWS * CATEGORIES;
    static final int ON = 0, FRIENDS = 1, OFF = 2, HIDE = 3;
    /** Local icon uses this as the hidden sprite. Zero keeps the normal on/off bit. */
    private static final int LOCAL_HIDDEN = 36983;
    /** Script 11599's local-chat pair. Struct 37632 is enum key 3, pair index 1. */
    private static final int LOCAL = 1;
    private static final int[] KEYS = {18, 19, 20, 21, 22, 23, 25, 46};
    /** interface, toolbar component. Same order as script 11599's eight windows. */
    private static final int[][] PARENTS = {
            {137, 62}, {1467, 180}, {1472, 187}, {1471, 181},
            {1470, 181}, {464, 181}, {1529, 180}, {1317, 59}
    };
    /** enabled varbit, friends-only varbit. -1 has no friends-only bit. Script 11599. */
    private static final int[][][] BITS = {
            {{18797, 18805}, {18800, 18808}, {18801, 18809}, {18802, 18810}, {18803, 18811}, {18804, 18811}, {24578, 24586}, {60414, 60415}, {20828, -1}, {56269, 56278}},
            {{18812, 18820}, {18815, 18823}, {18816, 18824}, {18817, 18825}, {18818, 18826}, {18819, 18826}, {24579, 24587}, {60416, 60417}, {20829, -1}, {56270, 56279}},
            {{18827, 18835}, {18830, 18838}, {18831, 18839}, {18832, 18840}, {18833, 18841}, {18834, 18841}, {24580, 24588}, {60418, 60419}, {20830, -1}, {56271, 56280}},
            {{18842, 18850}, {18845, 18853}, {18846, 18854}, {18847, 18855}, {18848, 18856}, {18849, 18856}, {24581, 24589}, {60420, 60421}, {20831, -1}, {56272, 56281}},
            {{18857, 18865}, {18860, 18868}, {18861, 18869}, {18862, 18870}, {18863, 18871}, {18864, 18871}, {24582, 24590}, {60422, 60423}, {20832, -1}, {56273, 56282}},
            {{20813, 20821}, {20816, 20824}, {20817, 20825}, {20818, 20826}, {20819, 20827}, {20820, 20827}, {24583, 24591}, {60424, 60425}, {20833, -1}, {56274, 56283}},
            {{24563, 24571}, {24566, 24574}, {24567, 24575}, {24568, 24576}, {24569, 24577}, {24570, 24577}, {24585, 24592}, {60426, 60427}, {24593, -1}, {56276, 56285}},
            {{56250, 56258}, {56253, 56261}, {56254, 56262}, {56255, 56263}, {56256, 56264}, {56257, 56264}, {56265, 56266}, {60428, 60429}, {56267, -1}, {56277, 56286}}
    };

    static void login(final Player player, Channel channel) {
        publish(player, channel);
        // The chat panels are built before this burst, and the HUD layout rebuilds them
        // afterwards. Send the saved state again once that rebuild has finished.
        later(player, 1);
        later(player, 8);
    }

    /** Called after the login layout restore, so that rebuild cannot leave the saved icon behind. */
    static void settle(Player player) {
        Channel channel = player.getRealChannel();
        if (channel != null && channel.isActive() && player.isActive()) publish(player, channel);
    }

    private static void later(final Player player, int delay) {
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                stop();
                Channel live = player.getRealChannel();
                if (live != null && live.isActive() && player.isActive()) publish(player, live);
            }
        }, delay);
    }

    static boolean click(Player player, Native950Actions.InterfaceAction action) {
        int window = window(action.interfaceId(), action.componentId());
        int category = action.slot() - 2;
        if (window < 0 || category < 0 || category >= CATEGORIES) return false;
        if (action.option() < 1 || action.option() > 5) return false;
        byte[] modes = modes(Native950FeatureState.stored(player).get(TAG));
        int cell = window * CATEGORIES + category;
        int mode = action.option() == 1 ? (modes[cell] + 1) % 4 : action.option() - 2;
        if (mode < ON || mode > HIDE) return false;
        if (category == LOCAL) {
            // One hide bit covers every window, so the local cells have to agree.
            for (int other = 0; other < WINDOWS; other++) modes[other * CATEGORIES + LOCAL] = (byte) mode;
        } else modes[cell] = (byte) mode;
        Native950FeatureState.put(player, TAG, encode(modes));
        Channel channel = player.getRealChannel();
        if (channel != null) {
            if (category == LOCAL) {
                for (int other = 0; other < WINDOWS; other++)
                    write(player, channel, BITS[other][LOCAL], mode);
                flag(player, channel, LOCAL_HIDDEN, mode == HIDE ? 1 : 0);
                for (int other = 0; other < WINDOWS; other++) redraw(channel, other);
            } else {
                write(player, channel, BITS[window][category], mode);
                redraw(channel, window);
            }
        }
        return true;
    }

    private static void publish(Player player, Channel channel) {
        byte[] modes = modes(Native950FeatureState.stored(player).get(TAG));
        int hidden = 0;
        for (int window = 0; window < WINDOWS; window++)
            for (int category = 0; category < CATEGORIES; category++) {
                int mode = modes[window * CATEGORIES + category];
                write(player, channel, BITS[window][category], mode);
                if (category == LOCAL && mode == HIDE) hidden = 1;
            }
        // Script 13534 paints Hide whenever this bit is 1, ahead of the on/off bit.
        // The value is the bit itself. write() would turn 0 into 1, because 0 is On.
        flag(player, channel, LOCAL_HIDDEN, hidden);
        for (int window = 0; window < WINDOWS; window++) redraw(channel, window);
    }

    /** Script 84 refreshes the chat lines. Script 12431 rebuilds the icon and its hover hooks. */
    private static void redraw(Channel channel, int window) {
        channel.write(Native950Packets.runClientScript(84, KEYS[window]));
        channel.write(Native950Packets.runClientScript(12431, KEYS[window]));
    }

    static byte[] modes(byte[] saved) {
        byte[] modes = new byte[CELLS];
        if (saved == null || saved.length != 1 + CELLS || saved[0] != VERSION) return modes;
        for (int i = 0; i < CELLS; i++) {
            int mode = saved[i + 1] & 255;
            if (mode > HIDE) return new byte[CELLS];
            modes[i] = (byte) mode;
        }
        return modes;
    }

    static byte[] encode(byte[] modes) {
        byte[] out = new byte[1 + CELLS];
        out[0] = VERSION;
        System.arraycopy(modes, 0, out, 1, CELLS);
        return out;
    }

    static int enabledBit(int window, int category) { return BITS[window][category][0]; }

    /** Raw varbit. {@link #write} is for a toolbar mode, where 0 means On and still sends 1. */
    static int hideValue(int hidden) { return hidden == 1 ? 1 : 0; }

    private static void flag(Player player, Channel channel, int id, int value) {
        int bit = hideValue(value);
        player.getVarsManager().setVarBit(id, bit);
        channel.write(Native950Packets.varbitSmall(id, bit));
    }

    private static void write(Player player, Channel channel, int[] pair, int mode) {
        int enabled = mode == OFF ? 0 : 1;
        int friends = mode == FRIENDS ? 1 : 0;
        player.getVarsManager().setVarBit(pair[0], enabled);
        channel.write(Native950Packets.varbitSmall(pair[0], enabled));
        if (pair[1] >= 0) {
            player.getVarsManager().setVarBit(pair[1], friends);
            channel.write(Native950Packets.varbitSmall(pair[1], friends));
        }
    }

    private static int window(int interfaceId, int component) {
        for (int i = 0; i < PARENTS.length; i++)
            if (PARENTS[i][0] == interfaceId && PARENTS[i][1] == component) return i;
        return -1;
    }

    private Native950ChatToolbar() {}
}
