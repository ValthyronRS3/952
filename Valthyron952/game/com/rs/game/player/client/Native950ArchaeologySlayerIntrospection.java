package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;

/**
 * BIG8 PASS 2 Archaeology: [[Slayer Introspection]] relic power (RS3 wiki, fetched 28 Sep 2026): "When requesting a
 * Slayer assignment with this relic power harnessed, the player will be given three options for their assignment - the
 * default amount ..., the minimum amount, and the maximum amount for that assignment." The choice is offered once the
 * master's assignment message is dismissed; closing the box keeps the default amount.
 */
public final class Native950ArchaeologySlayerIntrospection {
    private static final Object KEY = new Object();
    private Native950ArchaeologySlayerIntrospection() { }

    /** Called right after a master or VIP-ticket assignment was set. */
    static void assigned(Player p, Native950Slayer.State state) {
        if (p == null || state == null || !state.hasTask() || !Native950ArchaeologyRelicEffects.slayerIntrospection(p)) return;
        Native950SlayerAssets.Assignment row = Native950SlayerAssets.assignment(state.masterNpcId(), state.categoryId());
        if (row == null || row.minAmount >= row.maxAmount) return;
        p.getTemporaryAttributtes().put(KEY, new int[]{state.categoryId(), state.masterNpcId(), state.remaining(), row.minAmount, row.maxAmount});
    }
    static int[] pending(Player p) { Object v = p == null ? null : p.getTemporaryAttributtes().get(KEY); return v instanceof int[] ? (int[]) v : null; }

    /** From the master dialogue as its last page closes: true when the amount choice took over. */
    public static boolean start(Player p) {
        final int[] offer = pending(p);
        if (offer == null) return false;
        p.getTemporaryAttributtes().remove(KEY);
        p.getDialogueManager().startDialogue(new Dialogue() {
            @Override public void start() {
                sendOptionsDialogue("Slayer Introspection", "Default amount (" + offer[2] + ").", "Minimum amount (" + offer[3] + ").",
                        "Maximum amount (" + offer[4] + ").");
            }
            @Override public void run(int interfaceId, int componentId) {
                end();
                int amount = componentId == OPTION_2 ? offer[3] : componentId == OPTION_3 ? offer[4] : offer[2];
                choose(p, offer, amount);
            }
            @Override public void finish() { }
        });
        return true;
    }
    /** Applies the chosen amount if the task is still the one offered and untouched. */
    static boolean choose(Player p, int[] offer, int amount) {
        Native950Slayer.State s = p.getNative950Slayer();
        if (s == null || s.categoryId() != offer[0] || s.masterNpcId() != offer[1] || s.remaining() != offer[2]) return false;
        s.set(offer[0], offer[1], amount);
        p.sendMessage("Your assignment is now " + amount + " " + Native950Slayer.categoryLabel(offer[0]) + ".");
        return true;
    }
}
