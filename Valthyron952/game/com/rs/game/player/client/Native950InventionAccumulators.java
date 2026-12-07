package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.concurrent.ConcurrentHashMap;

/**
 * BIG8P2 invention: the mining, fishing and woodcutting accumulators (RS3 wiki pages of each name). Carried in the
 * backpack with a charged charge pack, an accumulator "gains charges whenever the player lands a critical strike whilst
 * Mining" / "whenever the player fails to fish" / "whenever the player fails to woodcut. It gains 1% completion for a
 * failed woodcutting action". The created item becomes the "(active)" one on its first charge and the "(full)" one at
 * 100%, which "can be studied for 2,500 ... experience, which destroys the accumulator". Progress is the active item's
 * charge count.
 *
 * <p>APPROXIMATION: the wiki states 1% per event only for woodcutting; mining and fishing use the same 1%. The native urn auto-teleport setting also controls auto-study.
 */
public final class Native950InventionAccumulators {
    /** {skill, created, active, full}. */
    static final int[][] ROWS = {
            {Skills.MINING, 36376, 36378, 36379}, {Skills.FISHING, 36380, 36382, 36383}, {Skills.WOODCUTTING, 36384, 36386, 36387}};
    public static final double STUDY_XP = 2500;

    private Native950InventionAccumulators() {}

    static int[] row(int id) { for (int[] r : ROWS) if (r[1] == id || r[2] == id || r[3] == id) return r; return null; }

    public static boolean handlesItem(int id, String option) {
        int[] r = row(id);
        return r != null && (id == r[2] && "Check".equalsIgnoreCase(option) || id == r[3] && "Study".equalsIgnoreCase(option));
    }

    public static void item(Player p, int slot, int id, String option) {
        int[] r = row(id);
        Item it = p.getInventory().getItem(slot);
        if (r == null || it == null || it.getId() != id) return;
        if (id == r[2]) { p.sendMessage("Your " + Native950Production.name(r[1]).toLowerCase(java.util.Locale.ROOT) + " is " + it.getCharges() + "% full."); return; }
        if (!Native950Skilling.exchangeSlot(p, slot, id, 1, new Item[0])) return;
        p.getSkills().addXp(r[0], STUDY_XP);
        p.sendMessage("You study the " + Native950Production.name(r[1]).toLowerCase(java.util.Locale.ROOT) + " and gain " + (int) STUDY_XP + " "
                + Skills.SKILL_NAME[r[0]] + " experience.");
    }

    /** A critical mining swing, a failed fishing attempt or a failed woodcutting attempt. */
    public static void event(Player p, int skill) {
        if (p == null || !p.isNative950() || p.hasFinished()) return;
        int[] r = null;
        for (int[] row : ROWS) if (row[0] == skill) r = row;
        if (r == null) return;
        int slot = -1;
        for (int i = 0; i < 28 && slot < 0; i++) { Item it = p.getInventory().getItem(i); if (it != null && (it.getId() == r[2] || it.getId() == r[1])) slot = i; }
        if (slot < 0 || !Native950ChargePack.installed(p) || Native950ChargePack.charges(p) <= 0) return;
        Item it = p.getInventory().getItem(slot);
        int percent = (it.getId() == r[2] ? it.getCharges() : 0) + 1;
        Item next;
        if (percent >= 100) {
            next = new Item(r[3], 1);
            p.sendMessage("Your " + Native950Production.name(r[1]).toLowerCase(java.util.Locale.ROOT) + " is full and ready to be studied.");
        } else { next = new Item(r[2], 1); next.setCharges(percent); next.setAttributes(new ConcurrentHashMap<>()); }
        p.getInventory().items.set(slot, next);
        p.getInventory().refresh(slot);
        if(percent>=100&&Native950DropSocialSettings.enabled(p,41748))item(p,slot,r[3],"Study");
    }
}
