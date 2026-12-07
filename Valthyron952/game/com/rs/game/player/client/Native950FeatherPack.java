package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.utils.Utils;

/** Feather pack (43412): Open one pack, or Open-All, into 2,000 feathers each. */
public final class Native950FeatherPack {
    public static final int PACK = 43412;
    public static final int FEATHER = 314;
    public static final int FEATHERS = 2000;

    private Native950FeatherPack() {}

    public static boolean handles(int id, String option) {
        return id == PACK && option != null && (option.equalsIgnoreCase("Open") || option.equalsIgnoreCase("Open-All"));
    }

    public static void open(Player player, int slot, String option) {
        if (player == null || !handles(PACK, option)) return;
        Item selected = player.getInventory().getItem(slot);
        if (selected == null || selected.getId() != PACK || selected.getAmount() < 1) return;
        boolean all = option.equalsIgnoreCase("Open-All");
        int packs = all ? player.getInventory().getAmountOf(PACK) : 1;
        if (packs < 1) return;
        int limit = Integer.MAX_VALUE / FEATHERS;
        if (packs > limit) packs = limit;
        Item[] feathers = new Item[]{new Item(FEATHER, packs * FEATHERS)};
        boolean opened = all
                ? Native950Skilling.exchange(player, new Item[]{new Item(PACK, packs)}, feathers)
                : Native950Skilling.exchangeSlot(player, slot, PACK, 1, feathers);
        if (!opened) {
            player.sendMessage("You do not have enough backpack space to open that.");
            return;
        }
        player.sendMessage(packs == 1
                ? "You open the feather pack and receive 2,000 feathers."
                : "You open " + Utils.getFormattedNumber(packs) + " feather packs and receive " + Utils.getFormattedNumber(packs * FEATHERS) + " feathers.");
    }
}
