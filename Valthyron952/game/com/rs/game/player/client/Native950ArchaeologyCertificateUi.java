package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;

/**
 * BIG8 PASS 2 Archaeology: the Certificate of Qualification (interface 664, 632x352) shown at each qualification
 * ceremony. The cache attaches no script to its texts, so the server writes them (IF_SETTEXT): 664:10 the rank, 664:8
 * what it opens up - the RS3 wiki's Qualification - Assistant / Associate / Professor / Guildmaster pages ("Completing
 * this achievement rewards the player with ..."). Close is 664:16.
 */
public final class Native950ArchaeologyCertificateUi implements Native950ArchaeologyUi.Screen {
    public static final int FACE = 664, CLOSE = 16, RANK = 10, ACCESS = 8;
    static final String[][] ACCESS_LINES = {null, {"Archaeology journal", "Archaeological soil box", "The Intern tab of the Archaeology Guild Shop", "The title: the Archaeology Intern"},
            {"Research, with the intern assistants", "The Assistant tab of the Archaeology Guild Shop", "Special research: Mysterious Monolith: Existence", "The title: the Archaeology Assistant"},
            {"A research team of 3, with the research assistants", "The Associate tab of the Archaeology Guild Shop", "New special research: Mysterious Monolith: Architecture", "The title: the Archaeology Associate"},
            {"A research team of 4, with the research associates", "The Professor tab of the Archaeology Guild Shop", "New special research: Mysterious Monolith: Symbology", "The title: the Archaeology Professor"},
            {"A research team of 5, with the research professors", "A fourth relic power loadout", "The Guildmaster tab of the Archaeology Guild Shop", "The title: the Archaeology Guildmaster"}};
    final int rank;
    Native950ArchaeologyCertificateUi(int rank) { this.rank = rank; }

    public int face() { return FACE; }
    public int width() { return 632; }
    public int height() { return 352; }
    public int closeComponent() { return CLOSE; }
    public void publish(Player p, Native950ArchaeologyUi.View v) {
        v.write(Native950Packets.interfaceText(FACE, RANK, Native950ArchaeologyGuild.RANKS[rank]));
        v.write(Native950Packets.interfaceText(FACE, ACCESS, text(rank)));
    }
    public boolean button(Player p, Native950ArchaeologyUi.View v, Native950Actions.InterfaceAction a) { return true; }
    /** The qualification achievement structs 12196-12199 carry the retail reward lines (param 6414). */
    static final int QUALIFICATION_STRUCT = 12194, REWARD_TEXT = 6414;
    static String text(int rank) {
        if (rank < 1 || rank >= ACCESS_LINES.length) return "";
        try {
            String retail = com.rs.cache.loaders.GeneralRequirementMap.getMap(QUALIFICATION_STRUCT + rank).getStringValue(REWARD_TEXT);
            if (retail != null && !retail.isEmpty()) return retail;
        } catch (RuntimeException noCache) { }
        StringBuilder b = new StringBuilder();
        for (String line : ACCESS_LINES[rank]) { if (b.length() > 0) b.append("<br>"); b.append("- ").append(line); }
        return b.toString();
    }
    /** Shows the certificate for {@code rank} (no-op without a live native client). */
    public static boolean show(Player p, int rank) { return rank >= 1 && rank <= 5 && Native950ArchaeologyUi.open(p, new Native950ArchaeologyCertificateUi(rank)); }
}
