package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * 952 Adventure Guide buttons: Pin Step, Pin Tier / Pin Path and Directions (client script 21440).
 *
 * The buttons are children 0, 1, 2 of 870:25 (Journey) and 1245:17 (Paths detail). Which step is selected is
 * client state; the client reports it in its telemetry packet (952 opcode 104, script 1928): after an 8 byte
 * header come ints sequence, event, guide page (1 Journey, 2 Paths), tier + 1, path id, step id. The last
 * report is kept here for all players alike (a local development server).
 */
public final class Guide952 {
    private static final Properties DATA = load();
    private static final Map<Integer, Map<Integer, Integer>> TIERS = new HashMap<>();
    private static volatile int tier = 0, path = -1, step = -1;
    static {
        for (String k : DATA.stringPropertyNames()) if (k.startsWith("tier.")) {
            Map<Integer, Integer> nodes = new HashMap<>();
            for (String e : DATA.getProperty(k).split(",")) { String[] kv = e.split(":"); if (kv.length == 2) nodes.put(Integer.parseInt(kv[0]), Integer.parseInt(kv[1])); }
            TIERS.put(Integer.parseInt(k.substring(5)), nodes);
        }
    }
    private Guide952() {}

    /** Called for every 952:104 packet. */
    public static void telemetry(byte[] b) {
        try {
            if (b == null || b.length < 32) return;
            int event = i(b, 12), t = i(b, 20) - 1, p = i(b, 24), s = i(b, 28);
            if (event < 11000 || event > 11020) return;
            if (event != 11011 && t >= 0 && t < 64) tier = t;
            if (p != -1) path = p;
            if (s != -1) step = s;
        } catch (RuntimeException ignored) {}
    }
    private static int i(byte[] b, int o) { return (b[o] & 255) << 24 | (b[o + 1] & 255) << 16 | (b[o + 2] & 255) << 8 | (b[o + 3] & 255); }

    /** The quest of the selected step, or -1. */
    static int selectedQuest() { String[] row = DATA.getProperty("step." + step, "").split(",", 4); return row.length < 4 ? -1 : Integer.parseInt(row[2]); }
    /**
     * The round buttons beside the step picture (870:22, script 21438): child 0 is the step's own button
     * ("Open Quest Overview", "Open Skill Guide", ...), 3 is Show on Map, 9 is Search Wiki (the client opens it).
     * @return 1 when the caller should open the quest window, 0 when handled, -1 when not ours.
     */
    static int icon(Player player, Channel channel, Native950Actions.InterfaceAction a) {
        if (a.interfaceId() != 870 || a.componentId() != 22 || a.option() != 1) return -1;
        String[] row = DATA.getProperty("step." + step, "").split(",", 4);
        if (a.slot() == 0) { if (selectedQuest() >= 0) return 1; say(channel, "That guide is not available on this server yet."); return 0; }
        if (a.slot() == 3) {
            int tile = row.length < 4 ? -1 : Integer.parseInt(row[1]);
            if (tile > 0) {
                WorldTile to = new WorldTile((tile >> 14) & 16383, tile & 16383, (tile >> 28) & 3);
                try { Native950QuestPresentation.hintArrow(player, to); } catch (RuntimeException ignored) {}
                say(channel, "That is at " + to.getX() + ", " + to.getY() + ". An arrow marks the spot when you are near.");
            } else say(channel, "This step has no place on the map.");
        }
        return 0;
    }

    /** @param journey true on the Journey page (870), false on Paths (1245). */
    static boolean handle(Player player, Channel channel, Native950Actions.InterfaceAction a, boolean journey) {
        if (a.option() != 1 || a.itemId() != -1) return false;
        if (!(journey && a.interfaceId() == 870 && a.componentId() == 25 || !journey && a.interfaceId() == 1245 && a.componentId() == 17)) return false;
        int s = step; String[] row = DATA.getProperty("step." + s, "").split(",", 4);
        if (a.slot() < 0 || a.slot() > 2) return true;
        if (a.slot() != 1 && (s < 0 || row.length < 4)) { say(channel, "Select a step in the Adventure Guide first."); return true; }
        if (a.slot() == 2) {
            int stepRow = Integer.parseInt(row[0]), tile = Integer.parseInt(row[1]);
            player.getVarsManager().setVar(13774, stepRow); channel.write(Native950Packets.varp(13774, stepRow));
            String name = row[3].isEmpty() ? "that step" : row[3];
            if (tile > 0) {
                WorldTile to = new WorldTile((tile >> 14) & 16383, tile & 16383, (tile >> 28) & 3);
                try { Native950QuestPresentation.hintArrow(player, to); } catch (RuntimeException ignored) {}
                say(channel, "Trail set: " + name + " (" + to.getX() + ", " + to.getY() + ").");
            } else say(channel, "Trail set: " + name + ".");
        } else {
            Native950ActivityTracker tracker = Native950ActivityTracker.of(player);
            if (tracker == null) tracker = new Native950ActivityTracker(player, channel, null);
            int type = a.slot() == 0 ? 13 : journey ? 11 : 12, id = a.slot() == 0 ? s : journey ? tier : path;
            String what = a.slot() == 0 ? "step" : journey ? "tier" : "path";
            if (id < 0) { say(channel, "Select a " + what + " first."); return true; }
            boolean was = tracker.isGuidePinned(type, id);
            if (tracker.toggleGuidePin(type, id)) say(channel, was ? "Unpinned that " + what + " from the Activity Tracker." : "Pinned that " + what + " to the Activity Tracker.");
        }
        redraw(channel, journey, s);
        return true;
    }

    /** Draws the detail panel again so the buttons show their new state. */
    private static void redraw(Channel channel, boolean journey, int s) {
        if (journey) {
            Map<Integer, Integer> nodes = TIERS.get(tier); Integer node = nodes == null ? null : nodes.get(s);
            // 21427(tier, -1, node, -1): what the page scripts 21336/21339 run with the client's own selection.
            if (node != null) channel.write(Native950Packets.runClientScript(21427, tier, -1, node, -1));
        } else {
            channel.write(Native950Packets.runClientScript(21307)); channel.write(Native950Packets.runClientScript(21309));
        }
    }
    private static void say(Channel channel, String text) { channel.write(Native950Packets.gameMessage(0, text)); }
    private static Properties load() {
        Properties p = new Properties();
        try (InputStream in = Guide952.class.getResourceAsStream("/native950/guide-952.properties")) {
            if (in != null) p.load(new InputStreamReader(in, "UTF-8"));
        } catch (Exception e) { System.out.println("[Valthyron952] guide-952.properties: " + e); }
        return p;
    }
}
