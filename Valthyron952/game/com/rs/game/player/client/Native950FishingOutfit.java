package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import io.netty.channel.Channel;

/** Shark head consume/catch selection, on the cache's backpack and worn "Consume options" menus. */
public final class Native950FishingOutfit {
    public static final int TAG = 183;
    private Native950FishingOutfit() { }

    static boolean validSaved(byte[] data) {
        return data != null && data.length == 2 && data[0] == 1 && (data[1] == 0 || data[1] == 1);
    }
    public static boolean consumeSelected(Player p) {
        if (p == null || !p.isNative950()) return false;
        byte[] data = Native950FeatureState.stored(p).get(TAG);
        return validSaved(data) && data[1] == 1;
    }
    static void select(Player p, boolean consume) {
        Native950FeatureState.put(p,TAG,new byte[]{1,(byte)(consume ? 1 : 0)});
    }
    /** The outfit eats ordinary catches only. Waterfall urchins, junk and trophy/bonus items are retained. */
    public static boolean consumes(Player p, int fishId) {
        if (!consumeSelected(p) || Native950FishingBoosts.sharkSet(p) == 0) return false;
        switch (fishId) {
            case 317: case 321: case 327: case 345: case 335: case 331: case 349: case 10138:
            case 13435: case 377: case 359: case 371: case 383: case 19947: case 34727: case 353: case 341:
            case 363: case 7944: case 3150: case 3142: case 15264: case 15270: case 5004:
            case 5001: case 3379: case 2148: case 40287: case 40289: case 40291: case 30076:
            case 11328: case 11330: case 11332: case 37762: case 37764: case 37766: case 37768:
                return true;
            default: return false;
        }
    }
    public static boolean handlesItem(int id, String option) {
        return "Consume options".equalsIgnoreCase(option) && head(id);
    }
    private static boolean head(int id) {
        return (id == 34200 || id == 34205 || id == 34210 || id == 34215) && Native950FishingBoosts.named(id);
    }
    private static Item selected(Player p, int slot, boolean worn) {
        if (p == null || slot < 0) return null;
        return worn ? slot < p.getEquipment().getItems().getSize() ? p.getEquipment().getItem(slot) : null
                : slot < 28 ? p.getInventory().getItem(slot) : null;
    }
    public static void open(Player p, int slot, int id, boolean worn) {
        Item item = selected(p,slot,worn);
        if (p == null || !p.isNative950() || !head(id) || item == null || item.getId() != id) return;
        p.getDialogueManager().startDialogue(new ConsumeDialogue(slot,item,worn));
    }
    private static final class ConsumeDialogue extends Dialogue {
        final int slot; final Item item; final boolean worn;
        Channel owner; Object controller;
        ConsumeDialogue(int slot, Item item, boolean worn) { this.slot=slot;this.item=item;this.worn=worn; }
        @Override public void start() {
            owner=player.getRealChannel();controller=player.getControlerManager().getControler();
            if (!alive()) { closeOwned(); return; }
            sendOptionsDialogue("Consume options", "Consume all caught fish", "Catch all fish");
        }
        private boolean alive() {
            return player.getDialogueManager().getDialogue() == this && player.isActive() && !player.hasFinished()
                    && !player.isDead() && !player.isLocked() && owner == player.getRealChannel()
                    && controller == player.getControlerManager().getControler() && selected(player,slot,worn) == item;
        }
        private void closeOwned() { if (player.getDialogueManager().getDialogue() == this) end(); }
        @Override public void run(int interfaceId, int componentId) {
            if (!alive()) { closeOwned(); return; }
            if (interfaceId != 1188 || (componentId != OPTION_1 && componentId != OPTION_2)) return;
            boolean consume=componentId == OPTION_1;
            select(player,consume);
            player.sendMessage(consume ? "Your shark outfit will consume caught fish while a full matching outfit is worn."
                    : "Your shark outfit will keep caught fish.");
            closeOwned();
        }
        @Override public void finish() { }
    }
}
