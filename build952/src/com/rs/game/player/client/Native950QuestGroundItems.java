package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Player;

/**
 * Per-player quest items on the ground (FRAMEWORK 10; Ernest's oil can, Witch's Potion's rat's tail): an item
 * only its owner sees and can take, which never becomes public and never moves to another player. Take it with
 * the ordinary Take option; a module that must react to the pickup lists the item id and uses
 * {@link Native950QuestModule#canTake} / {@link Native950QuestModule#taken}.
 */
final class Native950QuestGroundItems {
    private Native950QuestGroundItems() { }

    /** Drops {@code amount} of {@code itemId} on {@code tile} for {@code owner} only; null when the world refused it. */
    static FloorItem spawnPrivate(Player owner, int itemId, int amount, WorldTile tile) {
        if (owner == null || tile == null || amount <= 0) return null;
        FloorItem floor = World.addGroundItem(new Item(itemId, amount), new WorldTile(tile), owner, true, Native950Loot.PRIVATE_SECONDS, 2, Native950Loot.PUBLIC_SECONDS, false);
        if (floor != null) floor.setPublicTransferAllowed(false);
        return floor;
    }

    /** The owner's copy of this item already lying on this tile, or null (so a step never drops a second one). */
    static FloorItem lying(Player owner, int itemId, WorldTile tile) {
        if (owner == null || tile == null) return null;
        for (FloorItem f : World.getRegion(tile.getRegionId()).getGroundItemsSafe())
            if (f != null && f.getId() == itemId && f.getTile() != null && f.getTile().matches(tile) && f.hasOwner() && owner.getUsername().equalsIgnoreCase(f.getOwner())) return f;
        return null;
    }

    /** Drops the owner's copy unless one already lies there or they own the item anywhere (backpack, worn, bank). */
    static FloorItem ensurePrivate(Player owner, int itemId, WorldTile tile) {
        if (Native950QuestExchange.owns(owner, itemId)) return null;
        // 952: the Blood Pact cultists' weapons go straight into the backpack when there is room (no hunting for a floor item mid-fight)
        if (com.rs.network.protocol.modern950.Root952.active() && (itemId == 15596 || itemId == 15597 || itemId == 15598 || itemId == 30053)
                && owner.getInventory().hasFreeSlots()) {
            owner.getInventory().addItem(new Item(itemId, 1));
            owner.sendMessage("You pick up " + com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(itemId).getName() + ". Wield it from your backpack.");
            return null;
        }
        FloorItem existing = lying(owner, itemId, tile);
        return existing != null ? existing : spawnPrivate(owner, itemId, 1, tile);
    }
}
