package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.npc.NPC;

/**
 * Round 7 stream {@code reach}: the one-per-click server log lines for NPC and object clicks, written so
 * a live session can be read without a probe. The 22 September live log said only
 * {@code NPC action index=727 option=1}; naming index 727 took a replay of the whole region drain (it
 * was Grand Exchange clerk 24854, whose option 1 is "Exchange"). Now the line carries the NPC's id,
 * its 950 cache name and the clicked option's label:
 * {@code NPC action index=727 id=24854 name=Grand Exchange clerk option=1 (Exchange)}, and the object
 * line carries the option's label: {@code Object action id=782 option=2 (Bank) tile=3181,3444}.
 * Nothing here decides anything; an index that is not (or no longer) an NPC is logged as such.
 */
public final class Native950InteractionLog {
    private Native950InteractionLog() { }

    public static String npc(int index, int option) {
        StringBuilder line = new StringBuilder("[Valthyron952] NPC action index=").append(index);
        NPC npc = null;
        try { npc = index < 0 ? null : World.getNPCs().get(index); } catch (RuntimeException outOfRange) { npc = null; }
        if (npc == null) return line.append(" id=? (no NPC at that index) option=").append(option).toString();
        line.append(" id=").append(npc.getId()).append(" name=").append(name(npc)).append(" option=").append(option);
        String label = null;
        try { label = npc.isNative950() ? npc.getNative950MenuOption(option) : null; } catch (RuntimeException unavailable) { label = null; }
        return line.append(" (").append(label == null ? option == Native950ActionRouter.NATIVE_NPC_EXAMINE_OPTION ? "Examine" : "no label" : label)
                .append(')').toString();
    }

    public static String object(int id, int option, int x, int y) {
        String label = null;
        try {
            String[] ops = ObjectDefinitions.getObjectDefinitions(id).options;
            label = ops == null || option < 1 || option > ops.length ? null : ops[option - 1];
        } catch (RuntimeException unavailable) { label = null; }
        return "[Valthyron952] Object action id=" + id + " option=" + option + " (" + (option == 6 ? "Examine" : label == null ? "no label" : label)
                + ") tile=" + x + "," + y;
    }

    private static String name(NPC npc) {
        try { String name = npc.getName(); return name == null ? "?" : name; } catch (RuntimeException unavailable) { return "?"; }
    }
}
