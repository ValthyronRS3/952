package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;

/**
 * BIG8 PASS 2 Archaeology: the retail Archaeology journal (interface 685) behind the journal's "Read" (backpack and
 * pocket). RS3 wiki [[Archaeology journal]]: "A list of all mysteries and discovered journals, grouped by culture", the
 * qualification, relic powers and research overview, and artefact notes.
 *
 * <p>The window is display-only: its tabs (6-9, op "View overview" / "View mystery notes" / "View artefact notes" /
 * "View research notes", script 14804) switch client-side (14805 -> 14807/14811, remembering the tab in varps
 * 9309/9310), and every page is drawn from vars this port already keeps current - lore pages 9205/9206/9207/9564/11732
 * and mystery varbits (Native950ArchaeologyMysteries), research 9297-9300/11740/11741 and the expedition varbits
 * (Native950ArchaeologyResearchUi), relic powers 9312/11743/57205/57207+ (Native950ArchaeologyRelicsUi). Opening sends
 * them all again and starts on the overview (9309 = -1: script 14803 then draws tab 0).</p>
 *
 * <p>Also here: the journal's "Information" / "Material storage information" opens the material storage window.
 * LIVE check: 685 is 800 wide with a parent-relative height, mounted like the boss log in the large panel 1477:731.</p>
 */
public final class Native950ArchaeologyJournalUi implements Native950ArchaeologyUi.Screen {
    public static final int FACE = 685, CLOSE = 14, JOURNAL = 49429, VARP_TAB = 9309, VARP_SUB = 9310;
    static final int[] TABS = {6, 7, 8, 9};
    static final Native950ArchaeologyJournalUi INSTANCE = new Native950ArchaeologyJournalUi();

    public int face() { return FACE; }
    public int width() { return 800; }
    public int height() { return 480; }
    public int closeComponent() { return CLOSE; }
    public int host() { return 731; }
    public int wrapper() { return 729; }

    public void publish(Player p, Native950ArchaeologyUi.View v) {
        Native950ArchaeologyRelicsUi.sync(p);
        Native950ArchaeologyResearchUi.sync(p);
        Native950ArchaeologyMysteries.sync(p);
        for (int t : TABS) v.write(Native950Packets.interfaceEvents(FACE, t, -1, -1, 2));
    }
    public boolean button(Player p, Native950ArchaeologyUi.View v, Native950Actions.InterfaceAction a) {
        for (int i = 0; i < TABS.length; i++) if (a.componentId() == TABS[i]) v.tab = i;
        return true;
    }

    /** Journal options this class answers (backpack "Read" / "Information", pocket "Read" / "Material storage information"). */
    public static boolean handles(int itemId, String option) {
        return itemId == JOURNAL && ("Read".equals(option) || "Information".equals(option) || "Material storage information".equals(option));
    }
    public static boolean item(Player p, String option) {
        if ("Read".equals(option)) return open(p);
        Native950ArchaeologyStorageUi.show(p);
        return true;
    }
    public static boolean open(Player p) {
        Native950ArchaeologyUi.View before = Native950ArchaeologyUi.view(p);
        Native950ArchaeologyUi.varp(p, VARP_TAB, -1);
        Native950ArchaeologyUi.varp(p, VARP_SUB, -1);
        boolean ok = Native950ArchaeologyUi.open(p, INSTANCE);
        if (!ok) p.sendMessage("Your journal records " + Native950ArchaeologyMysteries.solvedCount(p) + " of 52 mysteries solved.");
        return ok && Native950ArchaeologyUi.view(p) != before;
    }
}
