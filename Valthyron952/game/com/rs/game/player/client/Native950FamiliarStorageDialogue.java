package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.dialogue.Dialogue;

/** Store/Withdraw on the familiar itself, standing in for the unbound Follower-details inventory. */
public final class Native950FamiliarStorageDialogue extends Dialogue {
    private final NPC expected;
    private boolean choosing;

    /** "Store", "Withdraw" and "Bank" all reach the same carried list; the option only names the interaction. */
    public Native950FamiliarStorageDialogue(NPC npc, String option) { expected = npc; }

    @Override public void start() {
        if (!Native950Familiars.controls(player, expected)) { end(); return; }
        choosing = true;
        sendOptionsDialogue("Your beast of burden (" + Native950FamiliarStorage.used(player) + "/"
                + Native950FamiliarStorage.capacity(player) + ")",
                "Store everything it will carry.", "Take back everything it carries.",
                "Check what it is carrying.", "Close.");
    }

    @Override public void run(int interfaceId, int componentId) {
        if (!choosing || !Native950Familiars.controls(player, expected)) { end(); return; }
        choosing = false;
        end();
        if (componentId == OPTION_1) {
            int moved = Native950FamiliarStorage.storeBackpack(player);
            player.sendMessage(moved == 0 ? "Your familiar could not take anything from your backpack."
                    : "Your familiar takes " + moved + " item" + (moved == 1 ? "" : "s") + " from your backpack.");
        } else if (componentId == OPTION_2) {
            int moved = Native950FamiliarStorage.withdrawAll(player);
            player.sendMessage(moved == 0 ? "Your familiar has nothing your backpack can take."
                    : "You take " + moved + " item" + (moved == 1 ? "" : "s") + " back from your familiar.");
        } else if (componentId == OPTION_3) {
            StringBuilder sb = new StringBuilder("Your familiar carries ");
            if (Native950FamiliarStorage.used(player) == 0) sb.append("nothing.");
            else {
                boolean first = true;
                for (com.rs.game.item.Item item : Native950FamiliarStorage.contents(player)) {
                    if (!first) sb.append(", ");
                    sb.append(item.getAmount()).append(" x ").append(Native950Production.name(item.getId()));
                    first = false;
                }
                sb.append('.');
            }
            player.sendMessage(sb.toString());
        }
    }

    @Override public void finish() { choosing = false; }
}
