package com.opennxt.model.lobby;

import com.opennxt.OpenNXT;
import com.opennxt.filesystem.Container;
import com.opennxt.filesystem.Filesystem;
import com.rs.network.protocol.modern950.Native950Packets;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 952 replacement for the object of the same name in LobbyPlayer.kt (loaded first from patches952\classes).
 *
 * The 950 version refuses to open the lobby unless interfaces 906/910 and scripts 3059/3060 are byte-identical
 * to the 950 cache, because it then writes to fixed component ids. Cache 2779 has different bytes, so that
 * check threw on every lobby login and the player never got a lobby. Here a difference is reported once and the
 * 950-specific label/tab tweaks are left out; the lobby interface itself is still opened by LobbyPlayer.
 * -Dvalthyron952.lobbyTweaks=true sends the 950 tweaks anyway.
 */
public final class Native950LobbyLayout {
    public static final Native950LobbyLayout INSTANCE = new Native950LobbyLayout();

    private static final Object[][] PINS = {
        { 3, 906, "7c556f0330791a3e697d124a6c51864b71621fbb6892a8d4bebd514f9c0d7a78" },
        { 3, 910, "997e4eb11dbd3949afe3fd24f3abf8e9f48cf362100b151070f4357d41b2dc0f" },
        { 12, 3059, "d99a945a395266eb40fd5ab898cdc73206457adb543b18202615d7bd36830df1" },
        { 12, 3060, "279fe594e06a0e337badc90e7768f6637b50dce26a3aac95bf78b48f88b50a0d" }
    };

    /** Updates tab rows: image, category, title, body, slug, date. Edit freely; the first is featured. */
    private static final Object[][] NEWS = {
        { 16302, 1, "Valthyron 952 Is Live", "The world now runs on the 952 client. Tutorial Island, the ribbon and the lobby tabs are back - log in and take a look.", "valthyron-952-is-live", "07-Dec-2026" },
        { 16301, 12, "Tutorial Island Reopens", "New adventurers start on the island again. Chop, light, fish and cook your way to the mainland with every tutor back at their post.", "tutorial-island-reopens", "07-Dec-2026" },
        { 16293, 1, "This Week In Valthyron: Skilling Fixes", "Woodcutting, Mining, Fishing, Cooking, Firemaking and Smithing all work again on the new client.", "this-week-in-valthyron-skilling-fixes", "06-Dec-2026" },
        { 16282, 12, "Double XP Weekend Coming Soon", "Stock up on supplies. Double XP returns to Valthyron soon - keep an eye on this page for the date.", "double-xp-weekend-coming-soon", "04-Dec-2026" },
        { 16291, 7, "A Message From The Valthyron Team", "Thank you for testing with us. Found something odd? Tell us what you clicked and where you were standing.", "a-message-from-the-valthyron-team", "02-Dec-2026" },
        { 16275, 1, "Boss Week: Bring Your Best Gear", "The bosses of Valthyron are waiting. Gather a team, check your presets and see how far you get.", "boss-week-bring-your-best-gear", "30-Nov-2026" },
        { 16270, 3, "Interface Refresh", "A cleaner default layout: backpack, worn equipment and the activity tracker now open where you expect them.", "interface-refresh", "28-Nov-2026" },
        { 16257, 1, "Lumbridge Swamp Is Safe Again", "Adventurers crossing the swamp no longer lose their connection. The frogs remain a problem.", "lumbridge-swamp-is-safe-again", "25-Nov-2026" }
    };

    private static Filesystem verifiedFilesystem;
    private static boolean matches950;

    private Native950LobbyLayout() { }

    public final List<Native950Packets.Packet> initialization(String name) {
        String displayName = name.replace("<", "").replace(">", "");
        if (displayName.length() > 24) displayName = displayName.substring(0, 24);
        List<Native950Packets.Packet> packets = new ArrayList<Native950Packets.Packet>();
        // The 952 lobby header keeps the 950 positions for the name and status line (seen in the client).
        packets.add(Native950Packets.interfaceText(906, 118, displayName));
        packets.add(Native950Packets.interfaceText(906, 119, "Local server - all content enabled"));
        if (!matches950 && !Boolean.getBoolean("valthyron952.lobbyTweaks")) {
            // Cache 2779: script 3060 only switches to a tab whose host (enum 941: 906:44..49) holds an
            // interface, and nothing is shown until a tab has been selected once. LobbyPlayer has already
            // put 910 (World) in 906:45; the other hosts get the interfaces scripts 3060/3161/4556 name.
            if (!"false".equals(System.getProperty("valthyron952.lobbyTabs"))) {
                packets.add(Native950Packets.openSub(906, 44, 907, true)); // Updates
                packets.add(Native950Packets.openSub(906, 46, 909, true)); // Friends
                packets.add(Native950Packets.openSub(906, 47, 589, true)); // Friends Chat
                packets.add(Native950Packets.openSub(906, 48, 912, true)); // Clan Chat
                packets.add(Native950Packets.openSub(906, 49, 911, true)); // Options
                // Script 10931 fills one row of the Updates tab (907):
                // slot, image, category, -1, title, body, slug, date, featured.
                for (int slot = 0; slot < NEWS.length; slot++) {
                    Object[] n = NEWS[slot];
                    packets.add(Native950Packets.runClientScript(10931, slot, n[0], n[1], -1,
                        n[2], n[3], n[4], n[5], slot == 0 ? 1 : 0));
                }
            }
            packets.add(Native950Packets.runClientScript(3059, 1));
            return packets;
        }
        packets.add(Native950Packets.hideInterface(906, 120, true));
        packets.add(Native950Packets.hideInterface(906, 139, true));
        packets.add(Native950Packets.runClientScript(3059, 1));
        return packets;
    }

    public final synchronized void verifyCache() {
        Filesystem fs = OpenNXT.filesystem;
        if (verifiedFilesystem == fs) return;
        boolean same = true;
        StringBuilder changed = new StringBuilder();
        for (Object[] pin : PINS) {
            int index = (Integer) pin[0];
            int group = (Integer) pin[1];
            ByteBuffer raw = fs.read(index, group);
            if (raw == null) throw new IllegalStateException("Lobby file " + index + "/" + group + " is missing from this cache");
            String actual;
            try {
                byte[] data = Container.Companion.decode(raw).getData();
                StringBuilder hex = new StringBuilder();
                for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) hex.append(String.format("%02x", b & 255));
                actual = hex.toString();
            } catch (Exception failure) {
                throw new IllegalStateException("Lobby file " + index + "/" + group + " could not be read", failure);
            }
            if (!actual.equals(pin[2])) {
                same = false;
                changed.append(' ').append(index).append('/').append(group);
            }
        }
        matches950 = same;
        verifiedFilesystem = fs;
        if (!same) {
            System.out.println("[Valthyron952] Lobby files differ from the 950 pins:" + changed
                + ". Opening the lobby without the 950 label/tab tweaks"
                + (Boolean.getBoolean("valthyron952.lobbyTweaks") ? " (tweaks forced on)." : "."));
        }
    }
}
